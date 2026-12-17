"use strict";
/* ======================================================================
 * La montaña del desarrollo financiero (libro Ascenso financiero): los 8 niveles, ¿dónde estás?
 * Igual que Android (MontanaFin.kt) e iPhone (MontanaFin.swift). Todo por reglas fijas, sin IA.
 *  · El nivel se mide con las cifras del hogar, no con el oficio: el Índice de Salud Financiera SuRoute y los
 *    10 indicadores del libro Cima financiera, con el ingreso prudente.
 *  · Los criterios de entrada de cada nivel son los del capítulo 3 y 4 del libro. Los niveles 7 y 8 piden algo que
 *    las cifras no ven (tres fuentes de renta independientes; plan de legado y acompañar a otros): la persona lo marca.
 *  · Se sostiene dos trimestres: se guarda el nivel de cada trimestre en "fin#niveles" { "2026-T4": 3, … }.
 *    Bajar es inmediato; subir se confirma cuando el trimestre anterior también lo cumplía.
 *  · El rol económico (cómo entran tus ingresos) es la segunda dimensión del mapa: cualquier rol cabe en cualquier nivel.
 * ====================================================================== */
const MONTANA = [
  // [nivel, desarrollo financiero, lugar en la montaña, rol con que se ilustra, sentido del tramo]
  [1, "Vulnerabilidad", "El valle", "Desempleado", "Reinicio financiero"],
  [2, "Estabilización", "Base de la montaña", "Empleado", "Estabilidad"],
  [3, "Consolidación", "Puntos de observación", "Estratega", "Ampliar la comprensión del dinero"],
  [4, "Crecimiento", "Primer campamento", "Emprendedor", "Primeros pasos hacia la independencia"],
  [5, "Expansión", "Campamento avanzado", "Empresario", "Creación de sistemas de riqueza"],
  [6, "Autonomía financiera", "Cima", "Inversionista", "Dinero que trabaja por ti"],
  [7, "Diversificación", "Cumbre personal", "Diversificador", "Afianzar y ampliar el patrimonio"],
  [8, "Trascendencia", "Cordillera", "Mentor", "Impacto y legado financiero"],
];
window.MONTANA = MONTANA;
const MONTANA_CLAVE = "fin#niveles", MONTANA_DECL = "fin#montana";
const leerJson = (k, def) => { try { return JSON.parse(respuesta(k) || "") || def; } catch { return def; } };
const trimestreDe = (d = hoyFecha()) => `${d.getFullYear()}-T${Math.floor(d.getMonth() / 3) + 1}`;
const trimestreAnterior = t => { const [a, q] = t.split("-T").map(Number); return q > 1 ? `${a}-T${q - 1}` : `${a - 1}-T4`; };

/** Los criterios de entrada de cada nivel (2 a 8), cada uno [texto, se cumple]. El nivel 1 es no cumplir los mínimos del 2. */
function criteriosMontana(r) {
  const I = k => r.indLibro.find(x => x.k === k) || {}, v = k => I(k).v, col = k => I(k).color;
  const isf = r.isf ?? 0, cob = v("cobertura") ?? 0, carga = v("carga") ?? 0, costo = v("costo") ?? 0, aut = v("autonomia") ?? 0;
  const patSinBienes = (r.neto ?? 0) - (r.bienesUso || 0), meses12 = (r.gastosMin || 0) * 12;
  const gastosTot = r.s?.gas ? r.s.gas / (r.nMeses || 1) : 0, pasivoM = (r.s?.cat?.["ing:pasivo"] || 0) / (r.nMeses || 1);
  const decl = leerJson(MONTANA_DECL, {});
  const registroAlDia = (() => { const ym = iso(hoyFecha()).slice(0, 7); return diasConMovs().some(f => f.startsWith(ym)); })();
  const noRojo = k => col(k) && col(k) !== "rojo";
  return {
    2: [["Índice SuRoute de 40 o más", isf >= 40], ["El mes cierra en cero o más (margen sin rojo)", noRojo("margen")], ["Ahorro deliberado del 1 % o más", noRojo("ahorro")],
      ["Cuotas de hasta el 35 % del ingreso", noRojo("carga")], ["Ninguna deuda sobre la usura ni préstamos informales", noRojo("costo") || costo === 0]],
    3: [["Índice de 55 o más, sin rojo en margen, costo de la deuda ni cobertura", isf >= 55 && !r.alarmas.length], ["Al menos un mes de gastos mínimos disponible", cob >= 1],
      ["Todas las deudas al 20 % E.A. o menos", col("costo") === "verde"], ["Patrimonio neto de cero o más", (r.neto ?? 0) >= 0], ["Registro de gastos al día este mes", registroAlDia]],
    4: [["Índice de 70 o más, en verde y sin tope por alarma", isf >= 70 && r.banda === "verde"], ["Tres meses o más de cobertura", cob >= 3], ["Cuotas de hasta el 20 % del ingreso", carga <= 0.2],
      ["Patrimonio positivo aun sin bienes de uso", col("patrimonio") === "verde"], ["Ahorro del 10 % o más", col("ahorro") === "verde"], ["Algo de lo que tienes ya deja rendimiento", aut > 0]],
    5: [["Índice de 80 o más", isf >= 80], ["Seis meses o más de cobertura", cob >= 6], ["Cuotas de hasta el 20 % del ingreso", carga <= 0.2],
      ["Patrimonio sin bienes de uso de 12 meses de gastos mínimos", meses12 > 0 && patSinBienes >= meses12], ["Tus activos pagan el 25 % de tus gastos mínimos", aut >= 0.25],
      ["Activos productivos del 20 % o más", col("productivos") === "verde"]],
    6: [["Índice de 90 o más", isf >= 90], ["Seis meses o más de cobertura", cob >= 6], ["Cuotas de hasta el 10 % del ingreso", carga <= 0.1],
      ["Patrimonio sin bienes de uso de 12 meses de gastos mínimos", meses12 > 0 && patSinBienes >= meses12], ["Tus activos pagan el 100 % de tus gastos mínimos", aut >= 1]],
    7: [["Todo lo del nivel 6", null], ["Tus activos pagan el 100 % de tus gastos totales", gastosTot > 0 && pasivoM >= gastosTot],
      ["Tres fuentes independientes de renta, ninguna con más de la mitad (lo marcas tú)", !!decl.fuentes3]],
    8: [["Índice de 90 o más, sostenido dos años", isf >= 90], ["Seis meses o más de cobertura", cob >= 6], ["Tus activos pagan el 100 % de tus gastos mínimos", aut >= 1],
      ["Plan de legado al día y acompañas a otros (lo marcas tú)", !!decl.legado]],
  };
}
/** El nivel de este periodo según los criterios (sin la regla de los dos trimestres). */
function nivelCalculado(r) {
  const c = criteriosMontana(r), ok = n => c[n].every(([, si]) => si !== false);
  let n = 1;
  for (const k of [2, 3, 4, 5, 6]) { if (ok(k)) n = k; else break; }
  if (n === 6 && ok(7)) n = 7;
  if (n >= 6 && ok(8)) {
    // Trascendencia: Índice de 90 sostenido ocho trimestres
    const h = leerJson(MONTANA_CLAVE, {}); let t = trimestreDe(), seguidos = 0;
    for (let i = 0; i < 8; i++) { t = trimestreAnterior(t); if ((h[t] || 0) >= 6) seguidos++; else break; }
    if (seguidos >= 7) n = 8;
  }
  return n;
}
/** El nivel que eligió la persona (1 a 8) o null si deja que lo calcule SuRoute. */
const NIVEL_ELEGIDO = "fin#nivel-elegido";
function nivelElegido() { const v = Number(respuesta(NIVEL_ELEGIDO)); return v >= 1 && v <= 8 ? v : null; }
/** El nivel con la regla de los dos trimestres; guarda el de este trimestre. */
function nivelMontana(r) {
  if (r?.isf == null || !r.indLibro) return null;
  const calc = nivelCalculado(r), t = trimestreDe(), h = leerJson(MONTANA_CLAVE, {});
  if (h[t] !== calc) { h[t] = calc; responder("finanzas", MONTANA_CLAVE, JSON.stringify(h)); }
  const prev = h[trimestreAnterior(t)];
  // Bajar es inmediato; subir se confirma cuando el trimestre anterior también lo cumplía
  const sugerido = prev == null ? calc : Math.min(calc, prev);
  // Lo que la persona elige manda: el cálculo queda como sugerencia (igual que Android y el iPhone)
  const elegido = nivelElegido(), n = elegido || sugerido;
  const confirmado = !!elegido || calc === 1 || (prev != null && prev >= calc);
  const c = criteriosMontana(r), sig = Math.min(8, n + 1);
  return { n, calc, sugerido, elegido, confirmado, sig, faltan: n < 8 ? c[sig].filter(([, si]) => si === false).map(([t]) => t) : [], criterios: c[sig] || [], datos: MONTANA[n - 1] };
}
window.nivelMontana = nivelMontana;

/** Los roles económicos: cómo entran tus ingresos (la segunda dimensión del mapa). */
function rolesDe(r) {
  const c = r.s?.cat || {}, tot = r.s?.ing || 0; if (!tot) return ["Sin ingresos registrados"];
  const p = k => (c["ing:" + k] || 0) / tot, out = [];
  if (p("trabajo") >= 0.1) out.push("Empleado");
  if (p("honorarios") >= 0.1) out.push("Independiente");
  if (p("negocio") + p("ventas") >= 0.1) out.push((r.actNeg || 0) > 0 ? "Empresario" : "Emprendedor");
  if (p("pasivo") >= 0.1) out.push("Inversionista");
  return out.length ? out : ["Ingresos mixtos"];
}
window.rolesMontana = rolesDe;

/** La tarjeta «Tu lugar en la montaña» (Salud financiera). */
window.montanaNivelHtml = r => {
  const m = nivelMontana(r); if (!m) return "";
  const [n, nombre, lugar, rol, sentido] = m.datos, sig = MONTANA[m.sig - 1];
  const decl = leerJson(MONTANA_DECL, {});
  // Escalón tipo «stepper» de Material: número, lugar en la montaña y, debajo, el rol con que el libro ilustra cada nivel
  // Cada nivel se puede tocar para decir «aquí estoy yo»
  const pasos = MONTANA.map(([k, nom, lug, rolK]) => `<li class="${k === n ? "aqui" : k < n ? "hecho" : ""}${k === m.sugerido && m.elegido && k !== n ? " sug" : ""}" ${k === n ? 'aria-current="step"' : ""}><button class="mt-elegir" data-acc="montanaElegir" data-arg="${k}" aria-pressed="${k === n}" aria-label="Estoy en el nivel ${k}: ${esc(nom)}, ${esc(lug)}, ${esc(rolK)}"><i>${k < n ? ic("check") : k}</i><span>${esc(lug)}</span><em>${esc(rolK)}</em></button></li>`).join("");
  return `<section class="sal-card mt-card" id="montana-nivel">
    <div class="mt-cab"><div><small>Tu lugar en la montaña</small><h3>Nivel ${n} · ${esc(nombre)}</h3><p class="suave">${esc(lugar)} · ${esc(sentido)}. Se ilustra con el ${esc(rol.toLowerCase())}, pero cualquier rol cabe en cualquier nivel.</p></div>
      <span class="mt-chip ${m.confirmado ? "" : "prov"}">${m.elegido ? "Elegido por ti" : m.confirmado ? "Confirmado" : "Por confirmar"}</span></div>
    <ol class="mt-escala" aria-label="Los ocho niveles: toca el tuyo">${pasos}</ol>
    <p class="suave mt-nota">${m.elegido ? `Tú elegiste el nivel ${n}. Según tus datos serías el nivel ${m.sugerido} (${esc(MONTANA[m.sugerido - 1][1])}). <button class="btn mini" data-acc="montanaElegir" data-arg="">Usar el de mis datos</button>`
      : `Tu nivel sale de tus datos. Si sientes que estás en otro, toca ese nivel: el que elijas manda.`}</p>
    <p class="mt-roles">Tus roles hoy: <b>${rolesDe(r).map(esc).join(" + ")}</b></p>
    ${!m.elegido && m.calc > n ? `<p class="suave mt-nota">Este trimestre ya cumples los criterios del nivel ${m.calc} (${esc(MONTANA[m.calc - 1][1])}). El libro pide sostenerlos dos trimestres seguidos: si el próximo los sigues cumpliendo, subes.</p>`
      : !m.elegido && !m.confirmado ? `<p class="suave mt-nota">El libro pide sostener los criterios dos trimestres seguidos. Si el próximo trimestre sigues cumpliéndolos, este nivel queda confirmado.</p>` : ""}
    ${n < 8 ? `<h4>Para llegar al nivel ${m.sig}: ${esc(sig[1])} (${esc(sig[2].toLowerCase())})</h4>
      <ul class="mt-crit">${m.criterios.map(([t, si]) => `<li class="${si === false ? "falta" : "ok"}">${si === false ? `<i class="mt-o" aria-hidden="true"></i>` : ic("check")}<span>${esc(t)}</span></li>`).join("")}</ul>` : `<p>Estás en la cordillera: tu tarea es acompañar a quien viene detrás.</p>`}
    ${n >= 6 ? `<div class="mt-decl"><label><input type="checkbox" data-acc-change="montanaDecl" data-arg="fuentes3" ${decl.fuentes3 ? "checked" : ""}> Tengo tres fuentes independientes de renta y ninguna pasa de la mitad</label>
      <label><input type="checkbox" data-acc-change="montanaDecl" data-arg="legado" ${decl.legado ? "checked" : ""}> Mi plan de legado está al día y acompaño a otros</label></div>` : ""}
    <p class="suave mt-ref">Los niveles describen dónde estás en la montaña, no cuánto vales. Modelo del libro Ascenso financiero, medido con tu Índice SuRoute.</p>
  </section>`;
};
ACC.montanaElegir = async (_, k) => { await responder("finanzas", NIVEL_ELEGIDO, k ? String(k) : ""); pintarDetalle(); };
ACC.montanaDecl = (el, k) => { const d = leerJson(MONTANA_DECL, {}); d[k] = !!el.checked; responder("finanzas", MONTANA_DECL, JSON.stringify(d)); pintarDetalle(); };

/** El nivel en el informe PDF. */
window.montanaInformeNivel = r => {
  const m = nivelMontana(r); if (!m) return "";
  const [n, nombre, lugar, , sentido] = m.datos;
  return `<h3 class="sub-h">Tu lugar en la montaña: nivel ${n} · ${esc(nombre)}</h3>
    <p class="isf-f">${esc(lugar)} · ${esc(sentido)}. ${m.elegido ? "Nivel elegido por ti." : m.confirmado ? "Confirmado con dos trimestres." : "Por confirmar: el libro pide sostener los criterios dos trimestres seguidos."} Tus roles: ${rolesDe(r).map(esc).join(" + ")}.</p>
    ${n < 8 ? `<p class="isf-f"><b>Para llegar al nivel ${m.sig} (${esc(MONTANA[m.sig - 1][1])}):</b> ${m.criterios.map(([t, si]) => `${si === false ? "☐" : "☑"} ${esc(t)}`).join(" · ")}</p>` : ""}`;
};
