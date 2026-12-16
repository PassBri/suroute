"use strict";
/* Plan de acción de cada meta del año (igual que PlanMeta en la app): los pasos que quieras, cada uno con su casilla.
 * Se guarda como respuesta "plan:a:<id>" (libro "metas") con [{t, h}], así viaja igual entre la web y la app. */
const PlanMeta = {
  clave: id => `plan:a:${id}`,
  /** Cada paso: {t, h, s}. «s» es la sub-meta a la que pertenece (su número de línea en las sub-metas); sin «s», de toda la meta. */
  leer(id) {
    try { const v = JSON.parse(respuesta(this.clave(id)) || "[]"); return Array.isArray(v) ? v.filter(x => x && typeof x.t === "string").map(x => ({ t: x.t, h: !!x.h, ...(Number.isInteger(x.s) ? { s: x.s } : {}) })) : []; }
    catch { return []; }
  },
  guardar(id, ps) { return responder("metas", this.clave(id), ps.length ? JSON.stringify(ps.map(x => ({ t: x.t, h: !!x.h, ...(Number.isInteger(x.s) ? { s: x.s } : {}) }))) : ""); },
  /** Al quitar la sub-meta i (y correrse las de abajo), sus pasos quedan para toda la meta y los de abajo suben un número. */
  async quitarSub(id, i) {
    const ps = this.leer(id); if (!ps.some(x => Number.isInteger(x.s) && x.s >= i)) return;
    ps.forEach(x => { if (x.s === i) delete x.s; else if (x.s > i) x.s--; });
    await this.guardar(id, ps);
  },
};
window.PlanMeta = PlanMeta;
// Si una sub-meta sale de la lista (sin Brújula, o desde la 9), los pasos de su plan no se cruzan con otra
if (window.Sincro) {
  const ponerLineaBase = Sincro.ponerLinea.bind(Sincro);
  Sincro.ponerLinea = async function (tipo, id, i, texto) {
    const antes = tipo === "meta_anio" ? Sincro.lineas(Store.get(tipo, id)?.subMetas).length : 0;
    await ponerLineaBase(tipo, id, i, texto);
    if (tipo === "meta_anio" && Sincro.lineas(Store.get(tipo, id)?.subMetas).length < antes) await PlanMeta.quitarSub(Number(id), i);
  };
}

/** El plan de acción de una meta del año: un plan por cada sub-meta (y, aparte, los pasos de toda la meta). */
function planMetaHtml(m, suelto = false) {
  const ps = PlanMeta.leer(m.id), hechos = ps.filter(x => x.h).length;
  const subs = (window.Sincro ? Sincro.lineas(m.subMetas) : String(m.subMetas || "").split("\n").map(x => x.trim())).map((t, i) => [i, t]).filter(([, t]) => t);
  const valido = s => Number.isInteger(s) && subs.some(([i]) => i === s);
  const opciones = s => subs.length ? `<select class="pm-mover" data-acc-change="planMetaMover" aria-label="Sub-meta de este paso" title="¿De qué sub-meta es este paso?">
      <option value="">Toda la meta</option>${subs.map(([i, t]) => `<option value="${i}" ${s === i ? "selected" : ""}>${i + 1}. ${esc(t.length > 38 ? t.slice(0, 37) + "…" : t)}</option>`).join("")}</select>` : "";
  const fila = (x, k) => `<div class="sm-fila${x.h ? " ganada" : ""}">
      <button class="sm-check" data-acc="planMetaHecho" data-arg="${m.id}|${k}" aria-pressed="${x.h}" aria-label="${x.h ? "Desmarcar" : "Marcar hecho"}: ${esc(x.t)}">${ic("check")}</button>
      <input class="sm-texto" value="${esc(x.t)}" data-acc-change="planMetaEditar" data-arg="${m.id}|${k}" aria-label="Paso del plan" maxlength="200">
      ${opciones(valido(x.s) ? x.s : null).replace('data-acc-change="planMetaMover"', `data-acc-change="planMetaMover" data-arg="${m.id}|${k}"`)}
      <button class="sm-quitar" data-acc="planMetaQuitar" data-arg="${m.id}|${k}" aria-label="Quitar: ${esc(x.t)}" title="Quitar">${ic("cerrar")}</button></div>`;
  const nueva = (s, ph) => `<form class="sm-nueva" data-form="planMetaNuevo" data-arg="${m.id}|${s ?? ""}"><input name="texto" placeholder="${esc(ph)}" aria-label="${esc(ph)}" autocomplete="off" maxlength="200">
      <button class="btn mini" aria-label="Agregar paso">${ic("mas")} Agregar</button></form>`;
  const grupo = (titulo, lista, s, ph, num) => {
    const h = lista.filter(([x]) => x.h).length;
    return `<section class="pm-grupo">${titulo ? `<div class="pm-sub"><span class="pm-num">${num ?? ""}</span><b>${esc(titulo)}</b><small>${lista.length ? `${h} de ${lista.length}` : "Sin pasos"}</small></div>` : ""}
      ${lista.length ? `<div class="pm-barra fina" role="img" aria-label="${h} de ${lista.length} pasos hechos"><i style="width:${Math.round(h * 100 / lista.length)}%"></i></div>` : ""}
      <div class="sm">${lista.map(([x, k]) => fila(x, k)).join("")}${nueva(s, ph)}</div></section>`;
  };
  const conIndice = ps.map((x, k) => [x, k]);
  let cuerpoP;
  if (!subs.length) cuerpoP = `<div class="sm">${conIndice.map(([x, k]) => fila(x, k)).join("") || `<p class="suave sm-vacio">Sin pasos todavía. Agrega los que necesites para lograr esta meta (o escribe primero sus sub-metas: cada una tendrá su plan).</p>`}${nueva(null, "Nuevo paso del plan")}</div>`;
  else {
    const generales = conIndice.filter(([x]) => !valido(x.s));
    cuerpoP = `<p class="suave pm-ayuda">Cada sub-meta tiene su propio plan. Escribe los pasos que la cumplen.</p>` +
      subs.map(([i, t]) => grupo(t, conIndice.filter(([x]) => x.s === i), i, `Nuevo paso para «${t.length > 40 ? t.slice(0, 39) + "…" : t}»`, i + 1)).join("") +
      (generales.length ? grupo("Para toda la meta", generales, null, "Nuevo paso para toda la meta", "·") + `<p class="suave pm-ayuda">Estos pasos aún no tienen sub-meta: elige la suya en cada uno.</p>` : "");
  }
  return (suelto ? (h => `<div class="pm-suelto">${h}</div>`) : hoja)(`<div class="cab-lista-btn"><div class="etiqueta">Plan de acción${ps.length ? ` · ${hechos} de ${ps.length}` : ""}</div></div>
    ${ps.length ? `<div class="pm-barra" role="img" aria-label="${hechos} de ${ps.length} pasos hechos"><i style="width:${Math.round(hechos * 100 / ps.length)}%"></i></div>` : ""}
    ${cuerpoP}`);
}
window.planMetaHtml = planMetaHtml;

const planCambiar = async (id, f) => { const ps = PlanMeta.leer(id); f(ps); await PlanMeta.guardar(id, ps); pintarDetalle(); };
ACC.planMetaHecho = (_, arg) => { const [id, i] = arg.split("|"); planCambiar(id, ps => { if (ps[i]) ps[i].h = !ps[i].h; }); };
ACC.planMetaQuitar = (_, arg) => { const [id, i] = arg.split("|"); planCambiar(id, ps => ps.splice(Number(i), 1)); };
ACC.planMetaEditar = (el, arg) => {
  const [id, i] = arg.split("|"), t = el.value.trim();
  planCambiar(id, ps => { if (!ps[i]) return; if (t) ps[i].t = t; else ps.splice(Number(i), 1); });
};
ACC.planMetaMover = (el, arg) => { const [id, i] = arg.split("|"); planCambiar(id, ps => { if (!ps[i]) return; if (el.value === "") delete ps[i].s; else ps[i].s = Number(el.value); }); };
(window.FORMULARIOS ||= {}).planMetaNuevo = async (f, _d, texto) => {
  if (!texto) return;
  const [id, s] = f.dataset.arg.split("|");
  await planCambiar(id, ps => ps.push({ t: texto.slice(0, 200), h: false, ...(s !== "" && s != null ? { s: Number(s) } : {}) }));
  requestAnimationFrame(() => document.querySelector(`form[data-form="planMetaNuevo"][data-arg="${id}|${s ?? ""}"] input`)?.focus());
};

/* Orden de mayor a menor: propósitos (Brújula general) → metas del año (Brújula del año) → metas del mes (las del año que
 * se trabajan ese mes) → acciones del día (cada una aporta a una de esas metas). Igual que la app. */
function focoMes(a, m) {
  const delMes = metasDelMes(a, m), anuales = Store.lista("meta_anio").filter(x => x.anio === a).sort((x, y) => (x.prioridad || "B").localeCompare(y.prioridad || "B") || x.id - y.id);
  const elegidas = anuales.filter(x => delMes.some(y => y.metaAnualId === x.id)).length;
  const fila = x => {
    const mm = delMes.find(y => y.metaAnualId === x.id), eje = ejeEfectivo("meta_anio", x);
    return `<div class="foco${mm ? " sel" : ""}"><label class="foco-cab"><input type="checkbox" data-acc-change="focoMes" data-arg="${a}|${m}|${x.id}" ${mm ? "checked" : ""}>
        <i class="eje-punto" style="background:${COLOR_EJE[eje] || "#7A4A6B"}" title="${esc(NOMBRE_EJE[eje] || "Confluencia")}"></i><span>${esc(x.titulo)}</span></label>
      ${mm ? `<button class="pct" data-ir="metas" data-arg="m:${mm.id}" title="Abrir la meta del mes">${pctTxt(avanceMetaMes(mm))}</button>` : `<button class="suave foco-ir" data-ir="metas" data-arg="a:${x.id}">Ver</button>`}</div>
      ${mm ? tiraDias(mm) : ""}`;
  };
  return hoja(`<div class="cab-lista-btn"><div class="etiqueta">¿Qué metas de ${a} trabajo en ${MESES[m - 1]}?${anuales.length ? ` · ${elegidas} de ${anuales.length}` : ""}</div></div>
    <p class="suave" style="margin:2px 0 10px">Marca las metas del año que trabajarás este mes. En cada día, tus acciones aportan a una de ellas y los días se marcan aquí.</p>
    ${anuales.map(fila).join("") || `<p class="suave" style="margin:0">Aún no hay metas de ${a}. Nacen de tu Brújula de ${a}.</p>
      <p style="margin:8px 0 0"><button class="btn mini" data-acc="abrirBrujulaAnio" data-arg="${a}">${ic("brujula")} Brújula de ${a}</button></p>`}`);
}
window.focoMes = focoMes;

ACC.focoMes = async (el, arg) => {
  const [a, m, id] = arg.split("|").map(Number), mm = metasDelMes(a, m).find(y => y.metaAnualId === id), x = Store.get("meta_anio", id);
  if (el.checked) {
    if (!mm && x) await Store.guardar("meta_mes", { id: nuevoId(), anio: a, mes: m, orden: metasDelMes(a, m).length, texto: x.titulo, dias: "", cumplida: false, metaAnualId: id, eje: null, indicador: "", objetivoDias: 20 });
  } else if (mm) {
    if (numeros(mm.dias).length && !el.dataset.seguro) {
      el.checked = true; el.dataset.seguro = "1";
      toast(`“${x?.titulo || mm.texto}” ya tiene ${numeros(mm.dias).length} días marcados este mes. Desmárcala otra vez para quitarla.`);
      setTimeout(() => { delete el.dataset.seguro; }, 6000);
      return;
    }
    await Store.borrar("meta_mes", mm.id);
  }
  pintarDetalle(); pintarLista();
};

/** Lo que aporta una acción del día: las metas del año escogidas para el mes (con el nombre de su meta del año). */
function opcionesAporte(ms, actual) {
  const nombre = x => Store.get("meta_anio", x.metaAnualId)?.titulo || x.texto;
  return `<option value="">Aporta a…</option>${ms.map(x => `<option value="${x.id}" ${String(x.id) === String(actual) ? "selected" : ""}>${esc(nombre(x))}</option>`).join("")}`;
}
window.opcionesAporte = opcionesAporte;

/* Una sola vez: las metas del mes sueltas (sin meta del año) eran de prueba y salen. */
async function limpiarMesSueltas() {
  if (respuesta("migra#mes-sueltas")) return;
  const anuales = new Set(Store.lista("meta_anio").map(x => x.id));
  for (const x of Store.lista("meta_mes")) if (x.metaAnualId == null || !anuales.has(x.metaAnualId)) await Store.borrar("meta_mes", x.id);
  await responder("migra", "migra#mes-sueltas", "1");
}
window.limpiarMesSueltas = limpiarMesSueltas;

/* Metas vive dentro de Mi ruta: propósitos arriba, cada año con sus metas, el mes con su foco y el día con sus acciones.
 * Los enlaces de siempre (ir("metas", …)) llegan a Mi ruta: p: propósito, a: meta del año → ma:, m: meta del mes → mm:. */
DET["ruta.p"] = arg => DET["metas.p"](arg);
DET["ruta.ma"] = arg => DET["metas.a"](arg);
DET["ruta.mm"] = arg => DET["metas.m"](arg);
DET["ruta.nuevo"] = () => DET["metas.nuevo"]();
const irSinMetas = ir;
ir = function (sec, sel = null, ...rest) {
  if (sec === "metas") {
    const [t, ...r] = String(sel ?? "").split(":"), id = r.join(":");
    const nuevo = sel == null ? null : t === "p" ? "p:" + id : t === "a" ? "ma:" + id : t === "m" ? "mm:" + id : sel;
    irSinMetas("ruta", nuevo, ...rest);
    if (sel == null) { estado.filtro = "prop"; pintarLista(); }
    return;
  }
  return irSinMetas(sec, sel, ...rest);
};
