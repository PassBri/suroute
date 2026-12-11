/* ==========================================================================
 * Plan de recuperación de 90 días (igual que Android, Plan90.kt, e iPhone, Plan90.swift).
 * Se arma con lo que ya encontró el Ascenso financiero: las fugas, las deudas y el fondo de emergencia.
 *   Etapa 1 · Estabilizar (días 1–30): cerrar las fugas que más pesan, revisar duplicados, ponerle topes al mes.
 *   Etapa 2 · Fortalecer (días 31–60): lo recuperado va al fondo de emergencia y a la deuda que manda el método.
 *   Etapa 3 · Crecer (días 61–90): págate primero, lleva el fondo a 3 meses o empieza a invertir, y mide el avance.
 * Cada acción lleva objetivo, indicador, fecha e impacto en dinero. Al empezar se guarda una foto del plan en
 * "fin#plan90" ({ inicio, acciones: [{ id, e, k, n, c, m, x, y }], h: { id: true }, ruta: { meta } }) con datos, no
 * textos: cada plataforma los escribe en su idioma. Pasa a Mi ruta y a la Brújula solo si la persona lo confirma.
 * ========================================================================== */
(() => {
  const CLAVE = "fin#plan90";
  const leer = () => { try { const d = JSON.parse(respuesta(CLAVE) || "null"); return d && Array.isArray(d.acciones) ? d : null; } catch { return null; } };
  const guardar = d => responder(ASC.WB, CLAVE, d ? JSON.stringify(d) : "");
  const R = v => Math.round(v);

  /** Las acciones con los datos de hoy. k: el tipo de acción; n: nombre; c: bolsillo; m: monto al mes; x, y: cifras de apoyo. */
  function armar() {
    const f = window.fugasFin ? fugasFin() : { hallazgos: [], mensual: 0, ingMes: 0 }, s = saludDe("");
    const dd = deudasDatos(), lista = deudasHoy(), vivas = lista.filter(x => x.actual > 0), plan = planDeudas(lista, dd.metodo, dd.extra);
    const ingMes = f.ingMes || 0, fijos = s.fijosMes || 0, fondo = s.fondo;
    const out = [], add = (e, k, extra = {}) => out.push({ id: `${e}:${k}:${extra.n || extra.c || ""}`, e, k, ...extra });
    // Etapa 1: estabilizar
    f.hallazgos.filter(x => !x.unaVez && !x.aparte).slice(0, 3).forEach(x => add(1, "f_" + x.tipo, { n: x.tipo === "interes" ? x.titulo.replace(/^Intereses de /, "") : x.tipo === "suscripcion" || x.tipo === "recurrente" ? x.titulo : "", c: x.cat || "", m: R(x.mensual), x: R(x.tipo === "tope" ? Number(topesFin()["gas:" + x.cat]) || 0 : 0) }));
    const dup = f.hallazgos.filter(x => x.unaVez); if (dup.length) add(1, "dup", { m: R(dup.reduce((a, x) => a + x.mensual, 0)), x: dup.length });
    if (!Object.keys(topesFin()).some(k => k.startsWith("gas:"))) add(1, "topes");
    // Etapa 2: fortalecer, con lo que se recupera
    const rec = out.filter(a => a.k.startsWith("f_")).reduce((a, x) => a + x.m, 0);
    let paraFondo = 0;
    if (fondo == null || fondo < 1) { paraFondo = rec > 0 ? R(rec / (vivas.length ? 2 : 1)) : R(ingMes * 0.05); if (paraFondo > 0) add(2, "fondo1", { m: paraFondo, x: R(fijos) }); }
    if (vivas.length) {
      if (!plan.meses) add(2, "reneg");
      else {
        const extra = Math.max(0, rec - paraFondo);
        if (extra > 0) {
          const con = planDeudas(lista, dd.metodo, dd.extra + extra), foco = vivas.slice().sort((a, b) => (plan.fin[a.id] || 1e9) - (plan.fin[b.id] || 1e9))[0];
          add(2, "abono", { n: foco.nombre, m: extra, x: con.meses ? Math.max(0, plan.meses - con.meses) : 0, y: R(Math.max(0, plan.interes - con.interes)) });
        }
      }
    }
    // Etapa 3: crecer
    const pct = Number(respuesta("fin#pagate")) || 10;
    if (ingMes > 0) add(3, "pagate", { m: R(ingMes * pct / 100), x: pct });
    if (fondo != null && fondo >= 3 && !vivas.length) add(3, "invertir", { m: R(Math.max(rec, ingMes * 0.05)) });
    else if (fijos > 0) add(3, "fondo3", { m: 0, x: R(fijos * 3) });
    add(3, "medir", { x: s.isf ?? 0 });
    return out;
  }

  /** El texto de cada acción: título, objetivo e indicador. */
  function texto(a) {   // a puede venir de la app: sin nombre, se usa el del bolsillo
    const nc = a.c ? (catDe("gas", a.c)?.[1] || a.c) : "";
    if (!a.n && (a.k === "f_suscripcion" || a.k === "f_recurrente")) a = { ...a, n: nc };
    return ({
      f_suscripcion: [`Cancela o cambia «${a.n}» por un plan más barato`, `Recuperar ${plata(a.m)} al mes`, `«${a.n}» cancelado o más barato`],
      f_recurrente: [`Decide si «${a.n}» sigue valiendo lo que cuesta`, `Recuperar ${plata(a.m)} al mes`, `«${a.n}» cancelado o más barato`],
      f_hormiga: ["Ponle a los gastos hormiga un tope semanal y anótalos el mismo día", `Recuperar ${plata(a.m)} al mes`, `Gastos hormiga del mes por debajo de ${plata(a.m)}`],
      f_alza: [`Vuelve a tu promedio en ${nc}`, `Recuperar ${plata(a.m)} al mes`, `${nc} del mes en tu promedio`],
      f_tope: [`No gastes más en ${nc} hasta fin de mes`, `Recuperar ${plata(a.m)} al mes`, `${nc} del mes por debajo de ${plata(a.x)}`],
      f_comision: ["Pide a tu banco una cuenta sin cuota de manejo", `Recuperar ${plata(a.m)} al mes`, "Comisiones del mes en cero"],
      f_estilo: ["Vuelve al gasto del mes anterior: decide qué de lo nuevo sí vale la pena", `Recuperar ${plata(a.m)} al mes`, "Gasto del mes igual o menor que el del mes anterior"],
      f_interes: [`Abona a capital en ${a.n} o pide una compra de cartera`, `Pagar ${plata(a.m)} menos de intereses al mes`, `Saldo de ${a.n} más bajo cada mes`],
      dup: ["Revisa y borra los posibles duplicados", `Recuperar ${plata(a.m)} una vez`, `${a.x} ${a.x === 1 ? "gasto revisado" : "gastos revisados"}`],
      topes: ["Ponle tope a tus gastos variables (mochila amarilla)", "Decidir antes de gastar", "Topes puestos en tus bolsillos amarillos"],
      fondo1: [`Aparta ${plata(a.m)} al mes para tu fondo de emergencia`, "Tener un respaldo para los imprevistos", `Fondo de emergencia de al menos 1 mes de gastos fijos${a.x ? ` (${plata(a.x)})` : ""}`],
      reneg: ["Renegocia tus deudas: tus pagos no alcanzan para los intereses", "Que la deuda empiece a bajar", "Saldo total de deudas más bajo que el mes anterior"],
      abono: [`Abona ${plata(a.m)} extra al mes a ${a.n}`, a.x ? `Quedar libre ${a.x} ${a.x === 1 ? "mes" : "meses"} antes` : "Bajar la deuda más rápido", a.y ? `${plata(a.y)} menos en intereses` : "Saldo más bajo cada mes"],
      pagate: [`Aparta el ${a.x} % de lo que entra el día que te pagan`, `Construir ${plata(a.m)} al mes`, `Ahorro e inversión de al menos el ${a.x} % de tus ingresos`],
      fondo3: ["Lleva tu fondo de emergencia a 3 meses", "Estar cubierto si algo falla", `Fondo de emergencia de ${plata(a.x)}`],
      invertir: [`Invierte ${plata(a.m)} al mes`, "Que tu dinero trabaje para ti", "Inversión anotada cada mes"],
      medir: ["Mide tu avance: vuelve a sacar tu diagnóstico", a.x ? `Subir tu Índice de Salud Financiera desde ${a.x} %` : "Tener tu Índice de Salud Financiera", "Diagnóstico de este mes frente al de hace 90 días"],
    })[a.k] || [a.k, "", ""];
  }
  const ETAPAS = [["Estabilizar", "Días 1 a 30", "Cierra las fugas que más pesan y ordena el mes."], ["Fortalecer", "Días 31 a 60", "Lo que recuperas va a tu respaldo y a tus deudas."], ["Crecer", "Días 61 a 90", "Págate primero y mide cuánto subiste."]];
  const fechaDe = (inicio, e) => { const d = deIso(inicio); d.setDate(d.getDate() + 30 * e); return d; };
  /** Lo que vuelve a trabajar cada mes: lo que se recupera de las fugas (lo de la etapa 2 es a dónde va ese dinero). */
  const impactoMes = xs => xs.filter(a => a.k.startsWith("f_")).reduce((a, x) => a + (x.m || 0), 0);

  window.plan90Fin = () => leer();
  DET["finanzas.plan90"] = () => {
    const d = leer(), vista = d ? d.acciones : armar(), inicio = d?.inicio || iso(hoyFecha());
    const hechas = d ? vista.filter(a => d.h?.[a.id]).length : 0;
    const dia = d ? Math.min(90, Math.max(1, Math.floor((hoyFecha() - deIso(d.inicio)) / 864e5) + 1)) : 0;
    const imp = impactoMes(vista);
    const enRuta = d?.ruta?.meta != null && Store.get("meta_anio", d.ruta.meta);
    const cabeza = d
      ? hoja(`<div class="p90-cab"><div><b>Día ${dia} de 90</b><span>${hechas} de ${vista.length} acciones hechas</span></div><div><b>${plata(imp)}</b><span>al mes cuando todo esté hecho</span></div></div>
          <div class="pm-barra" role="img" aria-label="${hechas} de ${vista.length} acciones hechas"><i style="width:${vista.length ? R(hechas * 100 / vista.length) : 0}%"></i></div>
          <div class="p90-botones">${enRuta ? `<button class="btn mini" data-ir="metas" data-arg="a:${d.ruta.meta}">${ic("ruta") || ""} Ver en Mi ruta</button>` : `<button class="btn mini lleno" data-acc="plan90Ruta">Llevar a Mi ruta y Brújula</button>`}
            <button class="btn mini" data-acc="plan90Nuevo">Armarlo de nuevo</button></div>`)
      : hoja(`<p style="margin:0 0 8px">Con lo que ya anotaste, este es tu plan para los próximos 90 días${imp ? `: <b>${plata(imp)} al mes</b> que vuelven a trabajar para ti` : ""}.</p>
          <p class="suave" style="margin:0 0 12px;font-size:13px">Sale de tu detector de fugas, tus deudas y tu fondo de emergencia. Al empezar se guarda tal cual y vas marcando lo que cumples.</p>
          <button class="btn lleno" data-acc="plan90Empezar">Empezar mi plan de 90 días</button>`);
    const etapas = ETAPAS.map(([n, cuando, idea], i) => { const xs = vista.filter(a => a.e === i + 1); if (!xs.length) return "";
      const fecha = fechaDe(inicio, i + 1).toLocaleDateString("es", { day: "numeric", month: "long" });
      return hoja(`<h3 style="margin:0 0 2px">${i + 1}. ${n}</h3><p class="suave" style="margin:0 0 10px;font-size:13px">${cuando} · hasta el ${fecha}. ${idea}</p>
        <ul class="p90">${xs.map(a => { const [t, o, ind] = texto(a), h = !!d?.h?.[a.id];
          return `<li class="${h ? "hecha" : ""}">${d ? `<button class="sm-check" data-acc="plan90Hecho" data-arg="${esc(a.id)}" aria-pressed="${h}" aria-label="${h ? "Desmarcar" : "Marcar hecha"}: ${esc(t)}">${ic("check")}</button>` : `<span class="p90-punto" aria-hidden="true"></span>`}
            <div><b>${esc(t)}</b><small><span>Objetivo: ${esc(o)}</span><span>Indicador: ${esc(ind)}</span></small></div>
            ${a.m && a.k !== "medir" && a.k !== "fondo3" ? `<span class="p90-m">${plata(a.m)}<small>${a.k === "dup" ? "una vez" : "al mes"}</small></span>` : ""}</li>`; }).join("")}</ul>`); }).join("");
    return cab(av(ic("ruta") || ic("grafica"), "var(--burdeos)"), "Plan de 90 días", d ? `Empezó el ${deIso(d.inicio).toLocaleDateString("es", { day: "numeric", month: "long" })}` : "Tu recuperación en tres etapas") +
      cuerpo(cabeza + etapas, "max-width:760px");
  };

  /** Mi ruta y Brújula: una meta del año (eje Valor) con las acciones como sub-metas y como plan, y una meta por cada mes. */
  async function llevarARuta(d) {
    const hoy = hoyFecha(), anio = hoy.getFullYear(), id = nuevoId();
    const titulos = d.acciones.map(a => texto(a)[0]);
    await Store.guardar("meta_anio", { id, anio, propositoId: null, titulo: "Plan de recuperación financiera de 90 días", subMetas: titulos.slice(0, 8).join("\n"), decision: "CONTINUAR", prioridad: "A", avance: 0, estado: "INICIADA", obstaculo: "", proximaAccion: titulos[0] || "", eje: "VAL", indicador: `${plata(impactoMes(d.acciones))} al mes recuperados`, observable: "" });
    await PlanMeta.guardar(id, titulos.map((t, i) => ({ t, h: !!d.h?.[d.acciones[i].id] })));
    for (let i = 0; i < 3; i++) {
      const f = new Date(hoy.getFullYear(), hoy.getMonth() + i, 1), a = f.getFullYear(), m = f.getMonth() + 1;
      await Store.guardar("meta_mes", { id: nuevoId() + i, anio: a, mes: m, orden: metasDelMes(a, m).length, texto: `${ETAPAS[i][0]}: ${ETAPAS[i][2].replace(/\.$/, "").toLowerCase()}`, dias: "", cumplida: false, metaAnualId: id, eje: "VAL", indicador: "", objetivoDias: 20 });
    }
    d.ruta = { meta: id }; guardar(d);
    return id;
  }

  Object.assign(ACC, {
    plan90Empezar() { guardar({ inicio: iso(hoyFecha()), acciones: armar(), h: {} }); pintarDetalle(); toast("Tu plan de 90 días empezó hoy"); },
    plan90Nuevo() { if (!confirm("¿Armar el plan de nuevo con tus datos de hoy? Empieza otra vez desde el día 1 y se borra lo que marcaste.")) return; const d = leer(); guardar({ inicio: iso(hoyFecha()), acciones: armar(), h: {}, ruta: d?.ruta }); pintarDetalle(); },
    plan90Hecho(el, id) { const d = leer(); if (!d) return; d.h = d.h || {}; if (d.h[id]) delete d.h[id]; else d.h[id] = true; guardar(d);
      // Si ya está en Mi ruta, el paso del plan se marca igual
      if (d.ruta?.meta != null) { const i = d.acciones.findIndex(a => a.id === id), ps = PlanMeta.leer(d.ruta.meta); if (ps[i]) { ps[i].h = !!d.h[id]; PlanMeta.guardar(d.ruta.meta, ps); } }
      pintarDetalle(); },
    async plan90Ruta() {
      const d = leer(); if (!d) return;
      if (!confirm(`Se crea en Mi ruta la meta del año «Plan de recuperación financiera de 90 días» (eje Valor) con tus ${d.acciones.length} acciones como plan, y una meta para cada uno de los próximos 3 meses. Si tu Brújula del año tiene libre el campamento Valor, sus pasos se llenan con estas acciones. ¿Seguimos?`)) return;
      const id = await llevarARuta(d); toast("Listo: tu plan está en Mi ruta"); ir("metas", "a:" + id);
    },
  });
})();
