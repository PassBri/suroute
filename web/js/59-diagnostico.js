"use strict";
/* =========================================================================
 * SuRoute · Diagnóstico de salud financiera (automático)
 * Con los datos de la persona arma un análisis completo, en lenguaje sencillo, para quien no sabe de finanzas:
 *  1. Rúbrica de 4 dimensiones × 4 niveles (como una rúbrica de aula), con la casilla donde está la persona.
 *     Las dimensiones siguen los pilares de la FinHealth Network (gastar, ahorrar, pedir prestado, planear),
 *     adaptados al método Ruta a la Cima.
 *  2. La etapa del ascenso: 8 campamentos en orden (de salir del déficit a la libertad financiera); la primera
 *     que no se cumple es la que toca ahora.
 *  3. El diagnóstico escrito: un resumen, lo que va bien, las alertas, un párrafo por dimensión y un plan de acción
 *     con cifras propias (cuánto apartar, en cuántos meses, cuánto se libera), más una proyección y el número de libertad.
 * Lo usan la pantalla de Salud financiera (debajo de los indicadores) y el PDF del análisis financiero (al final).
 * Referentes: FinHealth Network (pilares y niveles 80/40), regla 50/30/20 (E. Warren, All Your Worth), fondo de
 * emergencia de 3 a 6 meses, deuda ÷ ingreso de 36 % a 43 % (CFPB), regla del 4 % (W. Bengen, estudio Trinity)
 * y el libro Cima financiera (mochilas verde, amarilla y roja).
 * ========================================================================= */
(function () {
  const lin = (v, malo, bueno) => v == null || Number.isNaN(v) ? null : v === Infinity ? (bueno > malo ? 1 : 0) : Math.max(0, Math.min(1, (v - malo) / (bueno - malo)));
  const prom = xs => { const l = xs.filter(v => v != null); return l.length ? l.reduce((a, v) => a + v, 0) / l.length : null; };
  const P = v => Math.round(v * 100) + " %";
  const NIVELES = [["solida", "Sólida", 80, "ok"], ["estable", "Estable", 60, "ok"], ["fragil", "Frágil", 40, "medio"], ["vulnerable", "Vulnerable", 0, "bajo"]];
  const nivelDe = p => p == null ? null : NIVELES.find(n => p >= n[2]);

  /** La rúbrica: qué describe cada nivel en cada dimensión (de Sólida a Vulnerable). */
  const DIMS = [
    ["gastar", "Gastar con equilibrio", "¿Tu estilo de vida cabe en tus ingresos?", [
      "Entra más de lo que sale con margen: tus gastos se quedan cerca del 70 % de tus ingresos y respetas el 50/30/20.",
      "Cubres todo lo que sale y te queda algo libre, aunque alguna mochila se pasa de su ideal.",
      "Llegas justo a fin de mes: casi todo lo que entra se va en gastos.",
      "Sale más de lo que entra: estás en déficit y cubres la diferencia con ahorro o con deuda."]],
    ["ahorrar", "Ahorrar y protegerte", "¿Te pagas primero y tienes un colchón?", [
      "Separas el 20 % o más para tu futuro y tu fondo de emergencia cubre 3 meses o más.",
      "Ahorras con constancia y tienes un colchón, pero aún no llegas al 20 % o a los 3 meses.",
      "Ahorras poco o de vez en cuando; un imprevisto te pondría en aprietos.",
      "No queda nada para tu futuro ni para emergencias."]],
    ["deber", "Deber con inteligencia", "¿Tus deudas están bajo control?", [
      "No tienes deudas, o son pocas, productivas y cuestan menos del 30 % de tu ingreso.",
      "Tus cuotas son manejables, aunque hay deudas de consumo que conviene cerrar.",
      "Tus deudas aprietan: cuotas altas o deudas grandes frente a lo que tienes.",
      "Sobreendeudamiento: las cuotas pasan del 40 % del ingreso o debes más de lo que tienes."]],
    ["crecer", "Planear y crecer", "¿Tu patrimonio crece y trabaja para ti?", [
      "Tu patrimonio supera un año de ingresos y tienes ingresos que no dependen de tu tiempo.",
      "Tu patrimonio crece y tienes metas en marcha; los ingresos pasivos apenas empiezan.",
      "Has construido poco patrimonio y casi todo depende de tu trabajo.",
      "Aún no hay patrimonio ni un plan para hacerlo crecer."]],
  ];
  /** Los 8 campamentos del ascenso financiero, en orden. */
  const ETAPAS = [
    ["Equilibrio", "Que no salga más de lo que entra."],
    ["Primer colchón", "Un mes de gastos fijos guardado para emergencias."],
    ["Fuera de deudas malas", "Cerrar las deudas de consumo que solo cuestan."],
    ["Fondo completo", "De 3 a 6 meses de gastos fijos a la mano."],
    ["Pagarte primero", "El 20 % de lo que entra va a ahorro e inversión."],
    ["Patrimonio sólido", "Un año de ingresos construido y poca deuda."],
    ["Dinero que trabaja", "El 20 % de tus ingresos llega sin tu tiempo."],
    ["Cumbre: libertad financiera", "Tus ingresos pasivos pagan tu vida."],
  ];

  /** Todo el diagnóstico de un periodo ("" = últimos 12 meses, "aaaa-" = ese año). */
  function diagnostico(pref = "") {
    const r = saludDe(pref); if (!r.s.n || !(r.s.ing > 0)) return null;
    const s = r.s, n = r.nMeses || 1, M = v => v / n;
    const ingM = M(s.ing), gasM = M(s.gas), ahoM = M(s.aho), invM = M(s.inv), genM = M(s.gen || 0), construyeM = ahoM + invM;
    const verde = s.mochila.verde / s.ing, amarilla = s.mochila.amarilla / s.ing, roja = (s.aho + s.inv) / s.ing;
    const fijosM = M(s.mochila.verde), emergencia = r.fondo != null ? r.fondo * fijosM : 0;
    const actual = !pref || pref.startsWith(String(new Date().getFullYear()));
    const deudas = actual ? deudasHoy().filter(x => x.actual > 0) : [], malas = deudas.filter(x => x.tipo !== "buena");
    const metas = actual && window.metasFinHoy ? metasFinHoy() : [];
    const penal = Math.max(0, verde - 0.5) + Math.max(0, amarilla - 0.3) + Math.max(0, 0.2 - roja);
    const pMetas = metas.length ? metas.filter(m => m.estado === "lograda" || m.estado === "atiempo").length / metas.length : null;
    // Puntaje de cada dimensión: el promedio de sus indicadores llevados a 0–1 (las mismas metas que el ISF)
    const pts = {
      gastar: prom([lin(r.flujo, 0, 0.2), lin(r.liquidez, 1, 1.2), lin(r.gastoIng, 1, 0.7), lin(penal, 0.3, 0)]),
      ahorrar: prom([lin(r.tasaAhorro, 0, 0.1), lin(r.tasaConstruye, 0, 0.2), lin(r.fondo ?? 0, 0, 3)]),
      deber: prom([deudas.length ? lin(r.dti, 0.5, 0.2) : 1, r.endeuda == null ? null : lin(r.endeuda, 1, 0.3), r.liqCorr == null ? null : lin(r.liqCorr, 0.5, 1), r.buenasRatio == null ? null : lin(r.buenasRatio, 0, 0.5)]),
      crecer: prom([lin(r.pasivosRatio, 0, 0.2), lin(r.libertad, 0, 1), r.netoIng == null ? null : lin(r.netoIng, 0, 1), pMetas]),
    };
    const dims = DIMS.map(([k, t, q, desc]) => { const p = pts[k] == null ? null : Math.round(pts[k] * 100), nv = nivelDe(p); return { k, t, q, desc, p, nivel: nv, idx: nv ? NIVELES.indexOf(nv) : null }; });
    // La etapa: el primer campamento que no se cumple
    const cumple = [r.flujo != null && r.flujo >= 0, (r.fondo ?? 0) >= 1, malas.length === 0, (r.fondo ?? 0) >= 3, (r.tasaConstruye ?? 0) >= 0.2,
      (r.netoIng ?? 0) >= 1 && (r.endeuda ?? 0) <= 0.3, (r.pasivosRatio ?? 0) >= 0.2, (r.libertad ?? 0) >= 1];
    const etapa = cumple.findIndex(x => !x), enCumbre = etapa < 0;

    // Cifras concretas para el plan
    const faltaConstr = Math.max(0, 0.2 * ingM - construyeM), deficitM = Math.max(0, -(ingM - gasM - ahoM - invM - genM));
    const falta1 = Math.max(0, fijosM - emergencia), falta3 = Math.max(0, 3 * fijosM - emergencia), falta6 = Math.max(0, 6 * fijosM - emergencia);
    const excesoAm = Math.max(0, amarilla - 0.3) * ingM, excesoVe = Math.max(0, verde - 0.5) * ingM;
    const hormiga = (s.cat["gas:hormiga"] || 0) / (s.gas || 1);
    const topCat = Object.entries(s.cat).filter(([k]) => k.startsWith("gas:")).sort((a, b) => b[1] - a[1])[0];
    const mesesDef = (r.mesesLista || []).filter(ym => totalesDe(ym + "-").disp < 0).length;
    const dd = typeof deudasDatos === "function" ? deudasDatos() : { metodo: "bola", extra: 0 }, plan = deudas.length && typeof planDeudas === "function" ? planDeudas(deudas, dd.metodo, dd.extra) : null;
    const numLibertad = gasM * 12 / 0.04;   // regla del 4 %: el capital que paga tu vida sin agotarse
    const proy = a => r.neto + construyeM * 12 * a, proy20 = a => r.neto + Math.max(construyeM, 0.2 * ingM) * 12 * a;
    const meses = (falta, aporte) => aporte > 0 ? Math.ceil(falta / aporte) : null;
    const plazo = k => k == null ? "" : k <= 1 ? "en un mes" : k < 24 ? `en ${k} meses` : `en unos ${Math.round(k / 12)} años`;

    // Lo que va bien y lo que preocupa (por indicador)
    const fortalezas = r.ind.filter(x => x.estado === "ok" && !x.negocio).map(x => `${x.nombre}: ${x.valor}`);
    const alertas = [];
    if (deficitM > 0) alertas.push(`Sale más de lo que entra: en promedio te faltan ${plata(Math.round(deficitM))} al mes.`);
    if (mesesDef > 1) alertas.push(`${mesesDef} de ${r.mesesLista.length} meses cerraron en rojo.`);
    if ((r.fondo ?? 0) < 1) alertas.push("No tienes ni un mes de gastos fijos guardado para emergencias.");
    if ((r.dti ?? 0) > 0.4) alertas.push(`Tus cuotas de deuda se llevan el ${P(r.dti)} de tu ingreso (el límite sano es 30 %).`);
    if (malas.length) alertas.push(`Tienes ${malas.length} ${malas.length === 1 ? "deuda de consumo" : "deudas de consumo"} por ${plata(Math.round(malas.reduce((a, x) => a + x.actual, 0)))}.`);
    if (amarilla > 0.35) alertas.push(`Los gastos variables (mochila amarilla) llegan al ${P(amarilla)} de tus ingresos; el ideal es 30 %.`);
    if (hormiga > 0.08) alertas.push(`Los gastos hormiga son el ${P(hormiga)} de tus gastos.`);
    if (r.endeuda != null && r.endeuda > 0.5) alertas.push(`Debes el ${Number.isFinite(r.endeuda) ? P(r.endeuda) : "100 %"} de lo que tienes.`);

    // Un párrafo por dimensión, con sus cifras
    const txt = {
      gastar: `${deficitM > 0 ? `Cada mes salen en promedio ${plata(Math.round(deficitM))} más de lo que entra.` : `De cada peso que entra te quedan ${P(Math.max(0, r.flujo))} libres después de todo lo que sale.`} Tus gastos son el ${P(r.gastoIng ?? 0)} de tus ingresos (sano: 70 % o menos). En tus tres mochilas: verde ${P(verde)} (ideal 50 %), amarilla ${P(amarilla)} (ideal 30 %) y roja ${P(roja)} (ideal 20 % o más).${topCat ? ` Tu mayor gasto es ${esc(catDe("gas", topCat[0].slice(4))?.[1] || "otro")}: el ${P(topCat[1] / (s.gas || 1))} de lo que gastas.` : ""}`,
      ahorrar: `Ahorras el ${P(r.tasaAhorro ?? 0)} y, sumando la inversión, el ${P(r.tasaConstruye ?? 0)} de lo que entra (meta: 20 %). ${r.fondo != null ? `Tu fondo de emergencia cubre ${r.fondo.toLocaleString("es", { maximumFractionDigits: 1 })} ${r.fondo === 1 ? "mes" : "meses"} de gastos fijos (meta: de 3 a 6).` : "Aún no se puede medir tu fondo de emergencia: anota tus gastos fijos (mochila verde)."}`,
      deber: deudas.length ? `Debes ${plata(Math.round(r.pasivos))} en ${deudas.length} ${deudas.length === 1 ? "deuda" : "deudas"}${malas.length ? `, ${malas.length} de consumo` : ""}. Tus cuotas son el ${P(r.dti ?? 0)} de tu ingreso${r.endeuda != null && Number.isFinite(r.endeuda) ? ` y debes el ${P(r.endeuda)} de lo que tienes` : ""}.${plan?.meses ? ` Con tu plan (${dd.metodo === "avalancha" ? "avalancha" : dd.metodo === "bola" ? "bola de nieve" : dd.metodo}) quedas libre en ${mesesDespues(plan.meses)}.` : " Con los pagos de hoy la deuda no baja: hay que subir el pago o renegociar."}` : "No tienes deudas activas: es una de las mejores bases para crecer. Si algún día te endeudas, que sea para algo que produzca (negocio, estudio, vivienda).",
      crecer: `Tu patrimonio neto es de ${plata(Math.round(r.neto))}${r.netoIng != null ? `, el equivalente a ${r.netoIng.toLocaleString("es", { maximumFractionDigits: 1 })} ${r.netoIng === 1 ? "año" : "años"} de ingresos` : ""}. Tus ingresos pasivos son el ${P(r.pasivosRatio ?? 0)} de lo que entra y pagan el ${P(Math.min(1, r.libertad ?? 0))} de tu costo de vida.${metas.length ? ` Tienes ${metas.length} ${metas.length === 1 ? "meta financiera" : "metas financieras"}; ${metas.filter(m => m.estado === "lograda" || m.estado === "atiempo").length} van a tiempo o están logradas.` : " Aún no tienes metas financieras con fecha: escribir una es el primer paso para que el ahorro tenga destino."}`,
    };

    // Plan de acción: lo urgente (30 días), lo importante (3 meses) y lo que construye (12 meses)
    const ya = [], tres = [], anio = [];
    if (deficitM > 0) ya.push(`Cierra el déficit: necesitas bajar ${plata(Math.round(deficitM))} al mes. Empieza por la mochila amarilla${excesoAm ? `, que se pasa en ${plata(Math.round(excesoAm))}` : ""}.`);
    if (falta1 > 0) ya.push(`Arma tu primer colchón: te faltan ${plata(Math.round(falta1))} para cubrir un mes de gastos fijos. Abre una cuenta aparte solo para eso.`);
    if ((r.dti ?? 0) > 0.4) ya.push("No tomes deudas nuevas y llama a tu banco para renegociar tasa o plazo de la deuda más cara.");
    if (hormiga > 0.08) ya.push(`Ponle tope a los gastos hormiga: hoy son ${plata(Math.round(M(s.cat["gas:hormiga"] || 0)))} al mes.`);
    if (!ya.length) ya.push("Programa el ahorro el mismo día que te pagan (págate primero) para que no dependa de lo que sobre.");
    if (malas.length) tres.push(`Ataca tus deudas de consumo con el método ${dd.metodo === "avalancha" ? "avalancha (primero la de mayor interés)" : "bola de nieve (primero la más pequeña)"}${dd.extra ? ` y tus ${plata(dd.extra)} extra al mes` : "; cada peso extra que pongas acorta el camino"}.`);
    if (falta3 > 0) { const k = meses(falta3, ahoM); tres.push(`Completa 3 meses de fondo de emergencia: faltan ${plata(Math.round(falta3))}${k ? `; a tu ritmo de ahorro lo logras ${plazo(k)}` : ""}.`); }
    if (excesoVe > 0) tres.push(`Revisa los gastos fijos (mochila verde): están ${plata(Math.round(excesoVe))} por encima del 50 %. Renegocia planes, seguros y servicios.`);
    if (excesoAm > 0 && deficitM <= 0) tres.push(`Baja los gastos variables al 30 %: así liberas ${plata(Math.round(excesoAm))} al mes para tu futuro.`);
    if (faltaConstr > 0) anio.push(`Lleva tu ahorro + inversión al 20 %: aparta ${plata(Math.round(faltaConstr))} más al mes (hoy apartas ${plata(Math.round(construyeM))}).`);
    if (falta6 > 0 && falta3 <= 0) anio.push(`Lleva el fondo de emergencia a 6 meses: faltan ${plata(Math.round(falta6))}.`);
    if ((r.pasivosRatio ?? 0) < 0.2) anio.push("Empieza una fuente de ingreso pasivo: rentas, dividendos, intereses o un negocio que no dependa de tu tiempo.");
    if (!metas.length) anio.push("Escribe al menos una meta financiera con monto y fecha en «Metas financieras».");
    if (!anio.length) anio.push("Sube tu inversión y diversifica: ya tienes la base para que tu dinero trabaje más.");

    const isf = r.isf, nivelG = nivelDe(isf);
    const fuerte = [...dims].filter(d => d.p != null).sort((a, b) => b.p - a.p)[0], debil = [...dims].filter(d => d.p != null).sort((a, b) => a.p - b.p)[0];
    const resumen = `Tu Índice de Salud Financiera es ${isf} de 100: ${nivelG ? `finanzas ${({ solida: "sólidas", estable: "estables", fragil: "frágiles", vulnerable: "vulnerables" })[nivelG[0]]}` : ""}. ${({
      solida: "Tienes una base firme: gastas con medida, te pagas primero y tu patrimonio crece. El reto ahora es que tu dinero trabaje más que tú.",
      estable: "Vas bien encaminado: cubres tus gastos y construyes algo cada mes, pero hay puntos que, si se descuidan, pueden frenar tu ascenso.",
      fragil: "Te sostienes, pero con poco margen: un imprevisto podría desbalancearte. Con unos pocos ajustes puedes pasar a una base estable.",
      vulnerable: "Tus finanzas necesitan atención ahora: hoy es más fácil retroceder que avanzar. La buena noticia es que el primer paso es claro y está a tu alcance.",
    })[nivelG?.[0]] || ""} Tu punto más fuerte es «${fuerte.t}» y el que más te frena es «${debil.t}». ${enCumbre ? "Ya llegaste a la cumbre: tus ingresos pasivos pagan tu vida." : `Estás en el campamento ${etapa + 1} de 8: ${ETAPAS[etapa][0].toLowerCase()}.`}`;

    return { r, dims, etapa, enCumbre, cumple, resumen, fortalezas, alertas, txt, plan: { ya, tres, anio }, numLibertad, proy, proy20, construyeM, ingM, nivelG, isf };
  }
  window.diagnosticoFin = diagnostico;
  window.NIVELES_DX = NIVELES; window.ETAPAS_DX = ETAPAS;

  /** El diagnóstico en HTML (en la pantalla y en el PDF usan las mismas clases dx-). */
  window.diagnosticoHtml = (pref = "", { pdf = false } = {}) => {
    const d = diagnostico(pref); if (!d) return "";
    const chip = idx => `<span class="dx-nv dx-${NIVELES[idx][0]}">${NIVELES[idx][1]}</span>`;
    const rubrica = `<div class="dx-rub" role="table" aria-label="Rúbrica de salud financiera">
      <div class="dx-rub-f dx-rub-cab" role="row"><span role="columnheader">Dimensión</span>${NIVELES.map(n => `<span role="columnheader">${n[1]}<small>${n[2] ? n[2] + "–" + (n[2] === 80 ? 100 : n[2] + 19) : "0–39"}</small></span>`).join("")}</div>
      ${d.dims.map(x => `<div class="dx-rub-f" role="row"><span role="rowheader"><b>${x.t}</b><small>${x.q}</small>${x.p != null ? `<em>${x.p} / 100</em>` : ""}</span>${x.desc.map((t, i) => `<span role="cell" class="${x.idx === i ? "aqui dx-" + NIVELES[i][0] : ""}">${t}${x.idx === i ? `<i>Estás aquí</i>` : ""}</span>`).join("")}</div>`).join("")}</div>`;
    const barras = `<div class="dx-dims">${d.dims.map(x => `<div class="dx-dim"><div><b>${x.t}</b>${x.idx != null ? chip(x.idx) : ""}</div><div class="dx-riel"><i class="dx-${x.nivel?.[0] || "na"}" style="width:${x.p ?? 0}%"></i></div><small>${x.p ?? "—"} / 100</small></div>`).join("")}</div>`;
    const etapas = `<ol class="dx-etapas">${ETAPAS.map(([t, a], i) => `<li class="${d.cumple[i] ? "hecha" : ""}${i === d.etapa ? " ahora" : ""}"><span>${d.cumple[i] ? "✓" : i + 1}</span><div><b>${t}</b><small>${a}</small></div>${i === d.etapa ? `<em>Estás aquí</em>` : ""}</li>`).join("")}</ol>`;
    const lista = (t, xs, cls) => xs.length ? `<div class="dx-lista ${cls}"><h5>${t}</h5><ul>${xs.map(x => `<li>${x}</li>`).join("")}</ul></div>` : "";
    const h = pdf ? "h3" : "h4";
    return `<div class="dx${pdf ? " dx-pdf" : ""}">
      <div class="dx-resumen"><div class="dx-isf dx-${d.nivelG?.[0] || "na"}"><b>${d.isf}</b><small>de 100</small><span>${d.nivelG?.[1] || ""}</span></div><p>${d.resumen}</p></div>
      <${h}>Tus cuatro dimensiones</${h}>${barras}
      <${h}>Rúbrica de evaluación</${h}><p class="dx-ayuda">Cada fila es una dimensión de tus finanzas y cada columna un nivel. La casilla marcada es donde estás hoy según tus datos.</p>${rubrica}
      <${h}>Tu etapa del ascenso</${h}><p class="dx-ayuda">Ocho campamentos en orden. Se sube uno a la vez: saltarse uno suele hacer resbalar.</p>${etapas}
      <${h}>Diagnóstico por dimensión</${h}>${d.dims.map(x => `<div class="dx-par"><b>${x.t}${x.idx != null ? " · " + NIVELES[x.idx][1] : ""}.</b> ${d.txt[x.k]}</div>`).join("")}
      <div class="dx-dos">${lista("Lo que va bien", d.fortalezas, "ok")}${lista("Alertas", d.alertas, "bajo")}</div>
      <${h}>Plan de acción</${h}><div class="dx-plan">${[["Este mes", d.plan.ya], ["En 3 meses", d.plan.tres], ["En 12 meses", d.plan.anio]].filter(([, xs]) => xs.length).map(([t, xs]) => `<div><h5>${t}</h5><ol>${xs.map(x => `<li>${x}</li>`).join("")}</ol></div>`).join("")}</div>
      <${h}>Hacia dónde vas</${h}><div class="dx-proy">
        <div><span>Tu patrimonio en 12 meses, a este ritmo</span><b>${plata(Math.round(d.proy(1)))}</b></div>
        <div><span>En 5 años, a este ritmo</span><b>${plata(Math.round(d.proy(5)))}</b></div>
        <div><span>En 5 años, apartando el 20 %</span><b>${plata(Math.round(d.proy20(5)))}</b></div>
        <div><span>Tu número de libertad financiera</span><b>${plata(Math.round(d.numLibertad))}</b></div></div>
      <p class="dx-ayuda">Las proyecciones no cuentan rendimientos ni inflación. El número de libertad es el capital que, retirando el 4 % al año, pagaría tus gastos actuales (regla del 4 %).</p>
      <p class="dx-metodo"><b>Cómo se calcula.</b> Cada dimensión promedia sus indicadores, llevados de 0 a 100 con las mismas metas del Índice de Salud Financiera. Los niveles siguen los cortes de la FinHealth Network (80 y 40) con un nivel intermedio en 60. Referentes: regla 50/30/20 (Elizabeth Warren), fondo de emergencia de 3 a 6 meses, deuda ÷ ingreso por debajo del 36 % (CFPB), regla del 4 % (William Bengen) y el método Ruta a la Cima del libro Cima financiera.</p>
    </div>`;
  };
})();
