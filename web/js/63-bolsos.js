"use strict";
/* ======================================================================
 * La montaña financiera (igual que BolsosFin.kt en Android y Bolsos.swift en iPhone).
 *   Montaña  → el mes completo.
 *   Bolsos   → Ingresos (la base), Gastos, Ahorro, Inversión y Dar (la cumbre).
 *   Bolsillos→ las categorías de cada bolso, con tope (gastos) o meta (ingresos, ahorro, inversión y dar).
 *   Conceptos→ el detalle de cada movimiento (SOAT, cambio de aceite…), en su nota.
 * Respuestas del workbook "finanzas":
 *   fin#topes     → { "gas:hogar": 1500000, "aho:emergencia": 200000, … }   tope o meta de cada mes
 *   fin#quitados  → { gas: ["suscripciones"], … }                            bolsillos eliminados (se pueden recuperar)
 * Las tres mochilas (50/30/20) siguen igual: los bolsillos de gasto llevan su color.
 * ====================================================================== */
const BOLSOS = [
  // [tipo, nombre, papel en la montaña, explicación corta]
  ["gen", "Dar", "La cumbre · compartir", "Lo que das a otros. Llegar arriba tiene sentido cuando se comparte."],
  ["inv", "Inversión", "Crecer", "Lo que pone a trabajar tu dinero y tus capacidades."],
  ["aho", "Ahorro", "Protegerse", "Tu refugio: emergencias, la reserva del año y tus metas."],
  ["gas", "Gastos", "Sostenerse", "Lo que te mantiene en pie cada mes. Cada bolsillo con su tope."],
  ["ing", "Ingresos", "La base · lo que entra", "Lo que alimenta el ascenso. Aquí no hay tope: hay meta."],
];

function bolsillosQuitados(t) { try { const q = JSON.parse(respuesta("fin#quitados") || "{}") || {}; return Array.isArray(q[t]) ? q[t] : []; } catch { return []; } }
function guardarQuitados(t, l) {
  let q; try { q = JSON.parse(respuesta("fin#quitados") || "{}") || {}; } catch { q = {}; }
  if (l.length) q[t] = l; else delete q[t];
  responder(ASC.WB, "fin#quitados", Object.keys(q).length ? JSON.stringify(q) : "");
}
function topesFin() { try { return JSON.parse(respuesta("fin#topes") || "{}") || {}; } catch { return {}; } }
function ponerTope(k, v) {
  const tp = topesFin(); if (v > 0) tp[k] = Math.round(v * 100) / 100; else delete tp[k];
  responder(ASC.WB, "fin#topes", Object.keys(tp).length ? JSON.stringify(tp) : "");
}
/* Gastos de una vez al año (fin#anuales: [{ id, n, m, mes }]): SOAT, tecnomecánica, matrícula, predial…
 * Se dividen en 12: esa cuota es la meta sugerida del bolsillo «Reserva del año» (si la persona no puso otra). */
function anualesFin() { try { const l = JSON.parse(respuesta("fin#anuales") || "[]"); return Array.isArray(l) ? l.filter(x => x && x.n && Number(x.m) > 0) : []; } catch { return []; } }
const guardarAnuales = l => responder(ASC.WB, "fin#anuales", l.length ? JSON.stringify(l) : "");
const cuotaReserva = () => Math.round(anualesFin().reduce((a, x) => a + Number(x.m), 0) / 12 * 100) / 100;
function anualesHtml() {
  const l = anualesFin(), mesHoy = hoyFecha().getMonth() + 1, total = l.reduce((a, x) => a + Number(x.m), 0);
  const falta = mes => (mes - mesHoy + 12) % 12;
  const filas = [...l].sort((a, b) => falta(a.mes) - falta(b.mes)).map(x => { const f = falta(x.mes);
    return `<li><div><b>${esc(x.n)}</b><small>${f === 0 ? "Se paga este mes" : `Se paga en ${MESES[x.mes - 1].toLowerCase()} · faltan ${f} ${f === 1 ? "mes" : "meses"}`}</small></div>
      <div class="bl-cifra"><b>${plata(Number(x.m))}</b><small>aparta ${plata(Number(x.m) / 12)} al mes</small></div>
      <button type="button" class="rb" data-acc="bolAnualQuitar" data-arg="${esc(x.id)}" aria-label="Quitar ${esc(x.n)}" title="Quitar">${ic("borrar")}</button></li>`; }).join("");
  return `<div class="bol-anu"><h4>Gastos de una vez al año</h4>
    <p class="suave">SOAT, tecnomecánica, matrícula, predial… La app los divide en 12 y te dice cuánto apartar cada mes en la Reserva del año. Así, cuando llegan, la plata ya está.</p>
    ${l.length ? `<ul>${filas}</ul><p class="bol-anu-tot">Al año: <b>${plata(total)}</b> · aparta <b>${plata(total / 12)}</b> cada mes en la Reserva del año</p>` : ""}
    <form class="bol-anu-form" data-form="bolAnual">
      <label><span class="oculto">¿Qué es?</span><input name="n" maxlength="40" required placeholder="SOAT, matrícula, predial…"></label>
      <label><span class="oculto">Cuánto cuesta al año</span><input name="m" inputmode="decimal" autocomplete="off" required placeholder="Valor al año"></label>
      <label><span class="oculto">Mes en que se paga</span><select name="mes">${MESES.map((n, i) => `<option value="${i + 1}"${i + 1 === mesHoy ? " selected" : ""}>${n}</option>`).join("")}</select></label>
      <button class="btn mini lleno" type="submit">${ic("mas")} Agregar gasto del año</button></form></div>`;
}

window.bolsillosQuitados = bolsillosQuitados; window.guardarQuitados = guardarQuitados;

/** El semáforo de un bolsillo: gastos frente a su tope; los demás, avance hacia su meta. */
function estadoBolsillo(t, v, tope) {
  if (!tope) return { pct: 0, clase: "sin" };
  const p = v / tope;
  if (t !== "gas") return { pct: Math.min(1, p), clase: p >= 1 ? "logrado" : "avance" };
  return { pct: Math.min(1, p), clase: p > 1 ? "pasado" : p >= 0.8 ? "cerca" : "bien" };
}

/** «¿Me alcanza?»: lo que queda en el bolsillo después de anotar un gasto (para el aviso). */
window.meAlcanza = function (ym, t, c) {
  const tope = topesFin()[t + ":" + c]; if (!tope || t !== "gas") return null;
  const v = totalesDe(ym).cat[t + ":" + c] || 0, n = catDe(t, c)?.[1] || "este bolsillo", queda = tope - v;
  if (queda < 0) return `${n} pasó su tope por ${plata(-queda)}. Para seguir, pasa plata de un bolsillo amarillo o espera al próximo mes.`;
  if (queda <= tope * 0.2) return `Ojo: en ${n} te quedan ${plata(queda)} de ${plata(tope)} este mes.`;
  return `Anotado. En ${n} te quedan ${plata(queda)} de ${plata(tope)}.`;
};

/** La hoja del mes: la montaña con sus cinco bolsos y los bolsillos de cada uno. */
window.bolsosHoja = function (ym, s, meses = 1, enAnio = false) {
  // En el año (meses > 1) los topes y metas del mes se multiplican por los meses que van; se editan en cada mes
  const anual = enAnio, tp = Object.fromEntries(Object.entries(topesFin()).map(([k, v]) => [k, v * meses])), abiertos = estado.bolsosAbiertos || (estado.bolsosAbiertos = { gas: true });
  const porque = `<details class="bol-info"${estado.bolInfo ? " open" : ""}><summary>${ic("cumbre")}<span>¿Por qué una montaña?</span></summary>
    <p>Tu dinero sube como tú: por etapas. El orden de la montaña es la ruta de madurez financiera.</p>
    <ol class="bol-ruta"><li><b>Ingresos, la base.</b> Lo que entra alimenta todo el ascenso.</li>
      <li><b>Gastos: sostenerse.</b> Primero vivir bien, sin pasarte de cada tope.</li>
      <li><b>Ahorro: protegerse.</b> Un refugio para las emergencias y los pagos de cada año.</li>
      <li><b>Inversión: crecer.</b> Poner a trabajar tu dinero y tus capacidades.</li>
      <li><b>Dar: la cumbre.</b> Compartir lo logrado. Es la misma Trascendencia de tu Brújula: subir tiene sentido cuando llevas a otros contigo.</li></ol>
    <p class="suave">Cada bolso tiene bolsillos. Los de gastos llevan un <b>tope</b> (lo máximo del mes) y los demás una <b>meta</b>. En la nota de cada movimiento escribe el concepto: SOAT, cambio de aceite, matrícula…</p></details>`;
  const bolso = ([t, nombre, papel]) => {
    const cats = categorias(t), total = s[t] || 0, abierto = !!abiertos[t];
    const suma = cats.reduce((a, [c]) => a + (tp[t + ":" + c] || (t + ":" + c === "aho:reserva" ? cuotaReserva() * meses : 0)), 0), esTope = t === "gas";
    const filas = cats.map(([c, n, mo]) => {
      const k = t + ":" + c, v = s.cat[k] || 0, auto = k === "aho:reserva" ? cuotaReserva() * meses : 0, tope = tp[k] || auto, e = estadoBolsillo(t, v, tope), otro = c === "otro";
      return `<li class="bolsillo ${e.clase}">
        <div class="bl-nom">${mo ? `<i class="m-${mo}" title="Mochila ${mo}"></i>` : ""}<span>${esc(n)}</span></div>
        <div class="bl-cifra"><b>${plata(v)}</b>${tope ? `<small>de ${plata(tope)}</small>` : ""}</div>
        ${anual ? "" : `<label class="bl-tope"><span class="oculto">${esTope ? "Tope" : "Meta"} de ${esc(n)} cada mes</span><input type="text" inputmode="decimal" autocomplete="off" placeholder="${auto && !tp[k] ? numAsc(auto) : esTope ? "Tope" : "Meta"}"
          value="${tp[k] ? numAsc(tp[k]) : ""}" data-acc-change="bolTope" data-arg="${k}"></label>`}
        ${anual ? "" : `<span class="bl-acc"><button type="button" class="rb" data-acc="bolDuplicar" data-arg="${k}" aria-label="Duplicar ${esc(n)}" title="Duplicar">${ic("copiar")}</button>
          ${otro ? "" : `<button type="button" class="rb" data-acc="bolEliminar" data-arg="${k}" aria-label="Eliminar ${esc(n)}" title="Eliminar">${ic("borrar")}</button>`}</span>`}
        ${tope ? `<span class="bl-barra" role="img" aria-label="${Math.round(v / tope * 100)} % ${esTope ? "del tope" : "de la meta"}"><i style="width:${(e.pct * 100).toFixed(1)}%"></i></span>` : ""}</li>`;
    }).join("");
    const quitados = bolsillosQuitados(t);
    return `<section class="bolso b-${t}${abierto ? " abierto" : ""}">
      <button type="button" class="bol-cab" data-acc="bolAbrir" data-arg="${t}" aria-expanded="${abierto}">
        <span class="bol-nom"><b>${nombre}</b><small>${papel}</small></span>
        <span class="bol-tot"><b>${plata(total)}</b>${suma ? `<small>${esTope ? "tope" : "meta"} ${plata(suma)}</small>` : ""}</span>${ic(abierto ? "arriba" : "abajo")}</button>
      ${abierto ? `<ul class="bol-lista${anual ? " anual" : ""}">${filas}</ul>${t === "aho" && !anual ? anualesHtml() : ""}${anual ? "" : `
        <div class="bol-pie"><button type="button" class="btn mini" data-acc="ascCrearCat" data-arg="${t}">${ic("mas")} Agregar bolsillo</button>
          ${quitados.length ? `<button type="button" class="btn mini texto" data-acc="bolRecuperar" data-arg="${t}">${ic("deshacer")} Recuperar eliminados (${quitados.length})</button>` : ""}</div>`}` : ""}
    </section>`;
  };
  return hoja(`<div class="moch-cab"><h3 style="margin:0">Tu montaña financiera</h3></div>
    <p class="suave" style="margin:4px 0 10px">${anual ? `Tu año en cinco bolsos, con lo que anotaste día a día. Los topes y metas son los de cada mes por ${meses} ${meses === 1 ? "mes" : "meses"}; se cambian en cada mes.` : "Cinco bolsos, de la base a la cumbre. Ponle tope a cada bolsillo de gastos y meta a los demás: así sabes si te alcanza antes de gastar."}</p>
    ${porque}<div class="bol-monte">${BOLSOS.map(bolso).join("")}</div>`, "bolsos-hoja");
};

Object.assign(ACC, {
  bolAbrir(_, t) { const a = estado.bolsosAbiertos || (estado.bolsosAbiertos = {}); a[t] = !a[t]; pintarDetalle(); },
  bolTope(el, k) {
    const v = Math.abs(montoFin(el.value)); ponerTope(k, v);
    const [t, c] = k.split(":"); toast(v ? `${catDe(t, c)?.[1]}: ${t === "gas" ? "tope" : "meta"} de ${plata(v)} cada mes` : `${catDe(t, c)?.[1]} quedó sin ${t === "gas" ? "tope" : "meta"}`);
  },
  bolDuplicar(_, k) {
    const [t, c] = k.split(":"), x = catDe(t, c); if (!x) return;
    let n = `${x[1]} (copia)`, i = 2; while (categorias(t, true).some(y => y[1] === n)) n = `${x[1]} (copia ${i++})`;
    const nuevo = crearCategoria(t, n, x[2]); if (!nuevo) return;
    const tope = topesFin()[k]; if (tope) ponerTope(t + ":" + nuevo, tope);
    toast(`Bolsillo “${n}” creado`);
  },
  bolEliminar(_, k) {
    const [t, c] = k.split(":"), n = catDe(t, c)?.[1] || c, l = bolsillosQuitados(t);
    if (c === "otro" || l.includes(c)) return;
    guardarQuitados(t, [...l, c]);
    toast(`Eliminaste “${n}”. Lo que ya anotaste sigue guardado.`, { accion: "Deshacer", alHacer: () => guardarQuitados(t, bolsillosQuitados(t).filter(y => y !== c)) });
  },
  bolAnualQuitar(_, id) {
    const l = anualesFin(), x = l.find(y => y.id === id); if (!x) return;
    guardarAnuales(l.filter(y => y.id !== id));
    toast(`Quitaste “${x.n}”`, { accion: "Deshacer", alHacer: () => guardarAnuales([...anualesFin(), x]) });
  },
  bolRecuperar(_, t) {
    const l = bolsillosQuitados(t); if (!l.length) return;
    guardarQuitados(t, []); toast(l.length === 1 ? `Recuperaste “${catDe(t, l[0])?.[1] || l[0]}”` : `Recuperaste ${l.length} bolsillos`);
  },
});

window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  bolAnual(form, datos) {
    const n = String(datos.get("n") || "").trim().slice(0, 40), m = Math.abs(montoFin(datos.get("m"))), mes = Math.min(12, Math.max(1, Number(datos.get("mes")) || 1));
    if (!n) { form.querySelector('[name="n"]').focus(); return; }
    if (!m) { toast("Escribe cuánto cuesta al año"); form.querySelector('[name="m"]').focus(); return; }
    guardarAnuales([...anualesFin(), { id: "a" + nuevoId(), n, m: Math.round(m * 100) / 100, mes }]);
    toast(`${n}: aparta ${plata(m / 12)} cada mes en la Reserva del año`);
  },
});
