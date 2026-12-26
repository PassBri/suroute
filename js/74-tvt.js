"use strict";
/* ==========================================================================
 * Motor transversal de fases: la Teoría del Viaje Transformativo en toda SuRoute (ver docs/ARQUITECTURA_TRANSVERSAL_TVT.md).
 * Las mismas 7 fases oficiales (Orientación, Preparación, Travesía, Ascenso, Culminación, Contemplación, Descenso) para:
 *   · la expedición del año en la Brújula ("anio:<año>"),
 *   · cada campamento de la Brújula del año ("camp:<año>:<COD>"),
 *   · cada meta del año en Mi ruta, el proyecto ("meta:<id>"),
 *   · cada jornada en Mi día (sin guardar nada: sale de lo que la persona ya escribe en su día).
 * Ascenso financiero usa las mismas fases con su propio registro (fin#fases, 68-fases-fin.js).
 *
 * Cada fase tiene un criterio de transición con evidencia (no un porcentaje). El sistema SUGIERE la fase; la persona la
 * confirma, la cambia o vuelve a una anterior. Se guarda en la respuesta "tvt#<ámbito>" (libro "metas", viaja a las apps):
 *   { f: fase confirmada (0–6, sin ella manda la sugerida), h: [{ f, d }] historial con fecha de entrada,
 *     a: aprendizajes, mt: mantenimiento (cómo se sostiene lo logrado), o: obstáculos, x: próxima acción }
 * En las metas del año, obstáculo y próxima acción ya existen en la meta: no se duplican aquí.
 * El avance (%) y el estado de las tareas siguen siendo indicadores aparte: la fase es cualitativa.
 * Igual que Android (Tvt.kt) e iPhone (Tvt.swift).
 * ========================================================================== */
const TVT = (() => {
  const FASES = ["Orientación", "Preparación", "Travesía", "Ascenso", "Culminación", "Contemplación", "Descenso"];
  /** Qué significa cada fase en cada nivel (la tabla de la arquitectura 2027). */
  const QUE = {
    brujula: ["Definir la cumbre y el propósito.", "Evaluar los ejes, recursos y capacidades.", "Definir campamentos y pasos.", "Medir el avance hacia la cumbre.",
      "Conquistar pasos, campamentos y cumbre.", "Evaluar la transformación personal.", "Integrar logros y preparar un nuevo ciclo."],
    ruta: ["Identificar el destino y las prioridades.", "Organizar recursos, sistemas y métodos.", "Construir el plan de acción y comenzar el recorrido.",
      "Ejecutar el proyecto y superar obstáculos.", "Verificar resultados y cerrar el proyecto.", "Analizar resultados y aprendizajes.", "Consolidar resultados y ajustar sistemas."],
    dia: ["Intención del día.", "Las 3 cumbres de hoy.", "Iniciar las actividades.", "Cumplir tareas, hábitos y compromisos.", "Reconocer las conquistas del día.",
      "Reflexionar sobre la jornada.", "Cerrar y preparar el siguiente día."],
  };
  const leer = amb => { try { return JSON.parse(respuesta("tvt#" + amb) || "{}") || {}; } catch { return {}; } };
  const guardar = (amb, d) => responder("metas", "tvt#" + amb, Object.keys(d).length ? JSON.stringify(d) : "");

  /** La fase sugerida es la primera cuya evidencia falta; la confirmada por la persona manda. */
  function estadoDe(amb, ev) {
    const d = amb ? leer(amb) : {}, i = ev.findIndex(x => !x.ok), sugerida = i < 0 ? 6 : i;
    const conf = Number.isInteger(d.f) && d.f >= 0 && d.f <= 6 ? d.f : null;
    return { amb, ev, sugerida, actual: conf ?? sugerida, confirmada: conf != null, d, historia: Array.isArray(d.h) ? d.h : [] };
  }
  function poner(amb, f) {
    const d = leer(amb), h = Array.isArray(d.h) ? d.h : [];
    if (f == null) delete d.f; else d.f = f;
    if (f != null && h[h.length - 1]?.f !== f) h.push({ f, d: iso(hoyFecha()) });
    d.h = h.slice(-40); guardar(amb, d);
  }
  const E = (ok, t) => ({ ok: !!ok, t });

  /* ---------- Evidencias (los criterios de transición) ---------- */
  /** Una meta del año en Mi ruta: un proyecto. */
  function evMeta(m) {
    const d = leer("meta:" + m.id), plan = window.PlanMeta ? PlanMeta.leer(m.id) : [], hijos = Store.lista("meta_mes").filter(x => x.metaAnualId === m.id);
    const pct = (cascada().nodoAnio(m) || 0) * 100, pasoHecho = plan.some(x => x.h), titulo = (m.titulo || "").trim() && m.titulo !== "Nueva meta";
    const prep = (m.indicador || m.observable || m.obstaculo || m.subMetas || "").trim();
    const inicio = m.estado && m.estado !== "NO_INICIADA" || hijos.length || pasoHecho;
    return [
      E(titulo, titulo ? "Destino definido." : "Escribe la meta: a dónde quieres llegar."),
      E(prep, prep ? "Indicador, sub-metas u obstáculos identificados." : "Define cómo medirla, sus sub-metas o sus obstáculos."),
      E((plan.length || (m.proximaAccion || "").trim()) && inicio, plan.length || (m.proximaAccion || "").trim() ? (inicio ? "Plan de acción y recorrido iniciado." : "Ya hay plan: márcala iniciada o da el primer paso.") : "Arma su plan de acción."),
      E(pct > 0 || pasoHecho, pct > 0 || pasoHecho ? `Avance de ${Math.round(pct)} %.` : "Aún no hay avance registrado."),
      E(m.estado === "CUMPLIDA" || pct >= 100, m.estado === "CUMPLIDA" || pct >= 100 ? "Resultado alcanzado." : "Se cumple al alcanzar el resultado."),
      E((d.a || "").trim(), (d.a || "").trim() ? "Aprendizajes registrados." : "Escribe lo que aprendiste."),
      E((d.mt || "").trim(), (d.mt || "").trim() ? "Mantenimiento definido." : "Define cómo sostendrás lo logrado."),
    ];
  }
  /** Un campamento de la Brújula del año: sus 8 pasos. */
  const clave = a => a || "general";
  function evCamp(a, i, c) {
    const cod = Mandala.CAMPAMENTOS_FIJOS[i], d = leer(`camp:${clave(a)}:${cod}`);
    const pasos = [0, 1, 2, 3, 4, 5, 6, 7].map(p => ({ t: respuesta(Mandala.clave(c.id, p)).trim(), ok: MetodoCima.leer(c.id, p).cumplido }));
    const escritos = pasos.filter(x => x.t).length, hechos = pasos.filter(x => x.ok).length, nombre = (window.mdNombre ? mdNombre(c) : c.afirmacion || "").trim();
    return [
      E(nombre, nombre ? "Campamento con nombre." : "Ponle nombre al campamento."),
      E(escritos >= 1, escritos ? `${escritos} de 8 pasos escritos.` : "Escribe sus pasos."),
      E(escritos >= 4 && (hechos >= 1 || Sincro.objetivo(a, cod)), escritos >= 4 ? "Pasos definidos y camino iniciado." : `Define al menos 4 pasos (llevas ${escritos}).`),
      E(hechos >= 1, hechos ? `${hechos} de 8 pasos ganados.` : "Gana el primer paso."),
      E(hechos >= 8 || mdPctCamp(c, i, mdDificultad([c])) >= 100, hechos >= 8 ? "Campamento conquistado." : `Se conquista con los 8 pasos (llevas ${hechos}).`),
      E((d.a || "").trim(), (d.a || "").trim() ? "Aprendizajes registrados." : "Escribe lo que aprendiste en este campamento."),
      E((d.mt || "").trim(), (d.mt || "").trim() ? "Mantenimiento definido." : "Define cómo sostendrás lo logrado."),
    ];
  }
  /** La expedición del año: la Brújula completa. */
  function evAnio(a) {
    const d = leer("anio:" + clave(a)), cs = casillasDe(a), { cumbre, camps } = Mandala.repartir(cs);
    const nombrados = camps.filter(Boolean).length;
    let escritos = 0, hechos = 0, conquistados = 0;
    camps.forEach(c => { if (!c) return; let h = 0; for (let p = 0; p < 8; p++) { if (respuesta(Mandala.clave(c.id, p)).trim()) escritos++; if (MetodoCima.leer(c.id, p).cumplido) { hechos++; h++; } } if (h >= 8) conquistados++; });
    const cumbreOk = ((cumbre?.afirmacion || cumbre?.titulo || "").trim());
    return [
      E(cumbreOk, cumbreOk ? "Cumbre del año definida." : "Escribe la cumbre del año."),
      E(nombrados >= 6, `${nombrados} de 8 campamentos con nombre.`),
      E(escritos >= 16, `${escritos} de 64 pasos escritos${escritos >= 16 ? "" : " (desde 16 empieza la travesía)"}.`),
      E(hechos >= 1, hechos ? `${hechos} de 64 pasos ganados.` : "Gana el primer paso del año."),
      E(conquistados >= 1, conquistados ? `${conquistados} ${conquistados === 1 ? "campamento conquistado" : "campamentos conquistados"}.` : "Se cumple al conquistar un campamento completo."),
      E((d.a || "").trim(), (d.a || "").trim() ? "Transformación evaluada." : "Escribe en quién te estás convirtiendo este año."),
      E((d.mt || "").trim(), (d.mt || "").trim() ? "Logros integrados y próximo ciclo preparado." : "Integra lo logrado y prepara el siguiente ciclo."),
    ];
  }
  /** La jornada en Mi día: sale de lo que ya se escribe en el día (no se guarda nada aparte). */
  function evDia(fecha) {
    const ag = Store.get("agenda", fecha) || {}, top = window.topDe ? topDe(fecha) : [], man = window.topDe ? topDe(sumarDias(fecha, 1)) : [];
    let hor = {}; try { hor = JSON.parse(ag.horario || "{}") || {}; } catch { /* sin horario */ }
    const acts = Object.keys(hor).filter(h => (hor[h] || "").trim()), actHechas = acts.filter(h => respuesta(`dia#${fecha}#${h}#hecho`) === "1");
    const habs = marcadosDe(fecha).size, topHechas = top.filter(x => x?.hecho && x?.t).length;
    return [
      E((ag.intencion || "").trim(), "Intención del día."),
      E(top.some(x => (x?.t || "").trim()), "Las 3 cumbres de hoy."),
      E(acts.length || habs || topHechas, "Actividades en marcha."),
      E(actHechas.length || habs || topHechas, "Tareas, hábitos o cumbres cumplidas."),
      E((ag.victorias || "").trim() || (topHechas >= 3), "Conquistas reconocidas."),
      E((ag.aprendizaje || ag.gratitud || "").trim(), "Reflexión de la jornada."),
      E(man.some(x => (x?.t || "").trim()), "Cumbres de mañana escritas."),
    ];
  }

  /* ---------- Vistas ---------- */
  /** Las 7 fases en una línea: hechas, la de ahora y la sugerida (si la persona eligió otra). */
  const linea = e => `<span class="tvt-linea" aria-hidden="true">${FASES.map((_, i) => `<i class="${e.ev[i].ok ? "ok" : ""}${i === e.actual ? " ahora" : ""}${e.confirmada && i === e.sugerida && i !== e.actual ? " sug" : ""}"></i>`).join("")}</span>`;
  const chip = e => `<span class="tvt-chip" title="Fase ${e.actual + 1} de 7: ${FASES[e.actual]}${e.confirmada ? " (confirmada)" : " (sugerida)"}">${linea(e)}<b>${e.actual + 1} · ${FASES[e.actual]}</b></span>`;
  /**
   * El panel de fase de un ámbito: la fase de ahora, la sugerida con su evidencia, elegir otra (o volver atrás),
   * aprendizajes y mantenimiento, y el historial. nivel: "brujula" | "ruta". extra: obstáculos y próxima acción.
   */
  function panel(e, nivel, titulo, { extra = false } = {}) {
    const d = e.d, amb = esc(e.amb);
    return `<details class="tvt-panel"${estado.tvtAbierto === e.amb ? " open" : ""} data-tvt="${amb}"><summary data-acc="tvtAbrir" data-arg="${amb}">
        <span class="tvt-sum"><small>${esc(titulo)}</small><b>Fase ${e.actual + 1} de 7 · ${FASES[e.actual]}</b><span>${esc(QUE[nivel][e.actual])}</span></span>${linea(e)}</summary>
      <ol class="tvt-fases">${FASES.map((n, i) => `<li class="${e.ev[i].ok ? "ok" : ""}${i === e.actual ? " ahora" : ""}"><span class="n">${e.ev[i].ok ? ic("check") : i + 1}</span>
        <div><b>${n}</b><small>${esc(QUE[nivel][i])}</small><small class="ev">${esc(e.ev[i].t)}</small></div></li>`).join("")}</ol>
      <div class="tvt-elegir">
        <p class="suave">${e.confirmada ? (e.sugerida === e.actual ? "Confirmaste esta fase." : `Elegiste esta fase. Por la evidencia, el sistema sugiere ${FASES[e.sugerida]}.`) : `Fase sugerida por la evidencia. Confírmala o elige otra: el viaje no siempre es lineal.`}</p>
        <label class="campo"><span>Mi fase</span><select data-acc-change="tvtFase" data-arg="${amb}">${FASES.map((n, i) => `<option value="${i}" ${i === e.actual ? "selected" : ""}>${i + 1}. ${n}</option>`).join("")}</select></label>
        <div class="botones">${!e.confirmada ? `<button class="btn mini lleno" data-acc="tvtConfirmar" data-arg="${amb}|${e.sugerida}">Confirmar ${FASES[e.sugerida]}</button>` : e.sugerida !== e.actual ? `<button class="btn mini" data-acc="tvtConfirmar" data-arg="${amb}|-1">Usar la sugerida</button>` : ""}</div>
      </div>
      <div class="tvt-textos">
        ${extra ? `<label class="campo"><span>Obstáculos</span><textarea rows="2" maxlength="600" data-acc-change="tvtTexto" data-arg="${amb}|o" placeholder="¿Qué te frena?">${esc(d.o || "")}</textarea></label>
        <label class="campo"><span>Próxima acción</span><input maxlength="200" data-acc-change="tvtTexto" data-arg="${amb}|x" value="${esc(d.x || "")}" placeholder="El siguiente paso concreto"></label>` : ""}
        <label class="campo"><span>Aprendizajes (Contemplación)</span><textarea rows="2" maxlength="800" data-acc-change="tvtTexto" data-arg="${amb}|a" placeholder="¿Qué aprendiste? ¿En quién te estás convirtiendo?">${esc(d.a || "")}</textarea></label>
        <label class="campo"><span>Mantenimiento (Descenso)</span><textarea rows="2" maxlength="800" data-acc-change="tvtTexto" data-arg="${amb}|mt" placeholder="¿Cómo sostendrás lo logrado?">${esc(d.mt || "")}</textarea></label>
      </div>
      ${e.historia.length ? `<p class="tvt-hist"><small>Tu recorrido: ${e.historia.map(h => `${FASES[h.f]} (${deIso(h.d).toLocaleDateString("es", { day: "numeric", month: "short" })})`).join(" → ")}</small></p>` : ""}
    </details>`;
  }
  /** Mi día: la jornada del senderista en tres momentos (apertura, ejecución y cierre) con sus 7 fases. */
  function jornada(fecha) {
    const e = estadoDe(null, evDia(fecha)), M = [["Apertura", [0, 1], "plan"], ["Ejecución", [2, 3, 4], "acts"], ["Cierre", [5, 6], "cierre"]];
    const momento = M.findIndex(([, fs]) => fs.includes(e.actual));
    return `<div class="tvt-jornada" role="group" aria-label="La jornada del senderista: fase ${e.actual + 1} de 7, ${FASES[e.actual]}">
      ${M.map(([n, fs, sec], k) => `<button type="button" class="tvt-mom${k === momento ? " ahora" : ""}" data-acc="irSecDia" data-arg="${sec}"><b>${n}</b>
        <span>${fs.map(i => `<i class="${e.ev[i].ok ? "ok" : ""}${i === e.actual ? " ahora" : ""}" title="${FASES[i]}: ${esc(QUE.dia[i])}"></i>`).join("")}</span>
        <small>${fs.map(i => FASES[i]).join(" · ")}</small></button>`).join("")}
      <p class="tvt-jor-txt"><b>${FASES[e.actual]}:</b> ${esc(QUE.dia[e.actual])}</p></div>`;
  }
  /* ---------- En los informes PDF (estilos en línea: sirven en cualquier informe y al imprimir) ---------- */
  const COLORES = ["#2F6F7A", "#4A5E7A", "#3E7A5A", "#8F6214", "#8E3B26", "#6A4A7E", "#5A666B"];
  const fechaCorta = d => { try { return deIso(d).toLocaleDateString("es", { day: "numeric", month: "short", year: "numeric" }); } catch { return d; } };
  /** El chip de fase para una tabla o una cabecera: número y nombre con su color. */
  const chipInforme = e => `<span style="display:inline-block;white-space:nowrap;font:700 11px/1.6 Roboto,sans-serif;color:${COLORES[e.actual]};border:1px solid ${COLORES[e.actual]};border-radius:999px;padding:0 8px;background:#fff">${e.actual + 1} · ${FASES[e.actual]}</span>`;
  /** Las 7 fases en una fila: hechas llenas, la de ahora resaltada y con su nombre. */
  const filaInforme = (e, chico) => `<div style="display:grid;grid-template-columns:repeat(7,1fr);gap:4px;margin:8px 0 4px">${FASES.map((n, i) => {
    const c = COLORES[i], ahora = i === e.actual, ok = e.ev[i]?.ok;
    return `<div style="text-align:center;min-width:0"><i style="display:block;height:${ahora ? 10 : 7}px;border-radius:5px;border:1.5px solid ${c};background:${ok || ahora ? c : "#fff"};${ahora ? `box-shadow:0 0 0 2px #fff,0 0 0 3.5px ${c}` : ""}"></i>
      <small style="display:block;margin-top:4px;font:${ahora ? 700 : 400} ${chico ? 8.5 : 9.5}px/1.2 Roboto,sans-serif;color:${ahora ? c : "#5A666B"};overflow-wrap:anywhere">${i + 1}. ${n}</small></div>`; }).join("")}</div>`;
  /**
   * El bloque de fase de un informe: la fase de ahora, qué significa, las 7 fases, su evidencia y lo que la persona escribió.
   * que: los significados por fase (o el nivel "brujula" | "ruta" | "dia").
   */
  function informe(e, que, titulo, { evidencia = true } = {}) {
    const Q = Array.isArray(que) ? que : QUE[que], c = COLORES[e.actual], d = e.d || {};
    const txt = (t, v) => (v || "").trim() ? `<p style="margin:6px 0 0;font-size:12px"><b style="color:#5A666B">${t}:</b> ${esc(v)}</p>` : "";
    return `<section style="break-inside:avoid;margin:14px 0;padding:14px 16px;border:1px solid ${c}55;border-left:4px solid ${c};border-radius:12px;background:${c}0D;-webkit-print-color-adjust:exact;print-color-adjust:exact">
      <div style="display:flex;justify-content:space-between;align-items:baseline;gap:12px;flex-wrap:wrap"><b style="font:600 15px/1.3 'Roboto Serif',Georgia,serif;color:#1D2427">${esc(titulo)}</b>
        <span style="font:700 13px Roboto,sans-serif;color:${c}">Fase ${e.actual + 1} de 7 · ${FASES[e.actual]}${e.confirmada === false ? " (sugerida)" : ""}</span></div>
      <p style="margin:3px 0 0;font-size:12.5px;color:#3A4448">${esc(Q?.[e.actual] || "")}</p>
      ${filaInforme(e)}
      ${evidencia ? `<ul style="list-style:none;margin:8px 0 0;padding:0;columns:2;column-gap:18px;font-size:11.5px">${e.ev.map((x, i) => `<li style="break-inside:avoid;margin:0 0 3px;color:${x.ok ? "#1D2427" : "#5A666B"}"><b style="color:${COLORES[i]}">${x.ok ? "✓" : "○"} ${FASES[i]}:</b> ${esc(x.t)}</li>`).join("")}</ul>` : ""}
      ${txt("Obstáculos", d.o)}${txt("Próxima acción", d.x)}${txt("Aprendizajes", d.a)}${txt("Mantenimiento", d.mt)}
      ${(e.historia || []).length ? `<p style="margin:6px 0 0;font-size:11px;color:#5A666B">Recorrido: ${e.historia.map(h => `${FASES[h.f]} (${fechaCorta(h.d)})`).join(" → ")}</p>` : ""}</section>`;
  }
  /** La jornada del senderista en el informe del día: una fila compacta con los tres momentos. */
  function jornadaInforme(fecha) {
    const e = estadoDe(null, evDia(fecha)), M = [["Apertura", [0, 1]], ["Ejecución", [2, 3, 4]], ["Cierre", [5, 6]]];
    return `<div style="display:flex;align-items:center;gap:10px;margin:6px 0 2px;font:11px Roboto,sans-serif;color:#5A666B;-webkit-print-color-adjust:exact;print-color-adjust:exact">
      <b style="color:${COLORES[e.actual]};white-space:nowrap">Jornada · ${e.actual + 1}. ${FASES[e.actual]}</b>
      ${M.map(([n, fs]) => `<span style="display:inline-flex;align-items:center;gap:3px;white-space:nowrap">${n} ${fs.map(i => `<i style="display:inline-block;width:${i === e.actual ? 14 : 8}px;height:8px;border-radius:4px;border:1px solid ${COLORES[i]};background:${e.ev[i].ok || i === e.actual ? COLORES[i] : "#fff"}"></i>`).join("")}</span>`).join("")}
      <span style="flex:1;text-align:right">${esc(QUE.dia[e.actual])}</span></div>`;
  }
  /** La expedición del año en un informe (vacío si no hay Brújula). */
  const informeAnio = a => casillasDe(a).length ? informe(estadoDe("anio:" + clave(a), evAnio(a)), "brujula", a ? `Tu expedición ${a}` : "Tu expedición") : "";

  /** La expedición del año (o de la Brújula general, a = null). */
  const panelAnio = a => casillasDe(a).length ? panel(estadoDe("anio:" + clave(a), evAnio(a)), "brujula", a ? `Tu expedición ${a}` : "Tu expedición", { extra: true }) : "";
  const estadoCamp = (a, i, c) => estadoDe(`camp:${clave(a)}:${Mandala.CAMPAMENTOS_FIJOS[i]}`, evCamp(a, i, c));
  return { FASES, QUE, COLORES, leer, guardar, estado: estadoDe, poner, evMeta, evCamp, evAnio, evDia, linea, chip, panel, jornada, panelAnio, estadoCamp, clave, informe, chipInforme, filaInforme, jornadaInforme, informeAnio };
})();
window.TVT = TVT;

/* ---------- Dónde se ve ---------- */
(() => {
  // Mi ruta: la meta del año (el proyecto) con su fase, arriba de todo
  const metaA = DET["metas.a"];
  if (metaA) DET["metas.a"] = arg => {
    const h = metaA(arg), m = Store.get("meta_anio", arg); if (!m) return h;
    const e = TVT.estado("meta:" + m.id, TVT.evMeta(m)), marca = '<div class="ancho" style="gap:18px;', i = h.indexOf(marca); if (i < 0) return h;
    const j = h.indexOf(">", i) + 1;
    return h.slice(0, j) + TVT.panel(e, "ruta", "Fase de este proyecto") + h.slice(j);
  };
  // Brújula del año: la fase de la expedición y la de cada campamento
  const baseAnio = window.brujulaDelAnio;
  if (baseAnio) window.brujulaDelAnio = a => {
    const h = baseAnio(a), i = h.indexOf('<p class="suave ba-intro">');
    return i < 0 ? h : h.slice(0, i) + TVT.panelAnio(a) + h.slice(i);
  };
  const baseCamp = window.tarjetaCampamentoBA;
  if (baseCamp) window.tarjetaCampamentoBA = (c, i, a, dif, editable) => {
    const h = baseCamp(c, i, a, dif, editable); if (!c) return h;
    const e = TVT.estadoCamp(a, i, c), k = h.indexOf("</header>");
    return k < 0 ? h : h.slice(0, k + 9) + `<button type="button" class="tvt-camp" data-acc="tvtCamp" data-arg="${a}|${i}" title="Fase de este campamento: toca para verla o cambiarla">${TVT.chip(e)}</button>` +
      (estado.tvtCamp === `${a}|${i}` ? `<div class="tvt-camp-panel">${TVT.panel(e, "brujula", "Fase de este campamento", { extra: true })}</div>` : "") + h.slice(k + 9);
  };
  // Mi día: la jornada del senderista antes del índice de secciones
  const baseDia = window.detDia;
  if (baseDia) window.detDia = fecha => {
    const h = baseDia(fecha), i = h.indexOf('<nav class="dia-indice"');
    return i < 0 ? h : h.slice(0, i) + TVT.jornada(fecha) + h.slice(i);
  };
  const diaR = DET["ruta.d"], diaH = DET["hoy.d"];
  if (diaR) DET["ruta.d"] = arg => window.detDia(arg);
  if (diaH) DET["hoy.d"] = arg => window.detDia(arg);

  Object.assign(ACC, {
    tvtAbrir(_, amb) { setTimeout(() => { const d = document.querySelector(`details[data-tvt="${CSS.escape(amb)}"]`); estado.tvtAbierto = d?.open ? amb : null; }, 0); },
    tvtFase(el, amb) { TVT.poner(amb, Number(el.value)); estado.tvtAbierto = amb; toast(`Fase: ${TVT.FASES[Number(el.value)]}`); pintarDetalle(); },
    tvtConfirmar(_, arg) { const [amb, f] = arg.split("|"); TVT.poner(amb, Number(f) < 0 ? null : Number(f)); estado.tvtAbierto = amb; pintarDetalle(); },
    tvtTexto(el, arg) { const [amb, k] = arg.split("|"), d = TVT.leer(amb), v = el.value.trim(); if (v) d[k] = v; else delete d[k]; TVT.guardar(amb, d); estado.tvtAbierto = amb; },
    tvtCamp(_, arg) { estado.tvtCamp = estado.tvtCamp === arg ? null : arg; pintarDetalle(); },
  });
})();
