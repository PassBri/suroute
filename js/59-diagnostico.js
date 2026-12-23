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
  // Bajo el 1 % se muestra un decimal (0,2 %): así «das el 0 %» no contradice el monto que sí das
  const P = v => { const x = (v || 0) * 100; return (x !== 0 && Math.abs(x) < 1 ? x.toLocaleString("es-CO", { maximumFractionDigits: 1 }) : Math.round(x)) + " %"; };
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
    ["dar", "Dar con propósito", "¿Compartes parte de lo que recibes sin descuadrar tu mes?", [
      "Das el 5 % o más de lo que entra, con un plan, y aun así te queda margen.",
      "Das con regularidad, entre el 1 % y el 5 %, sin descuadrar tu mes.",
      "Todavía no das o das muy poco (menos del 1 %): aún no hay un espacio para dar en tu presupuesto.",
      "Das más de lo que puedes: el mes cierra en déficit y la generosidad se paga con ahorro o con deuda."]],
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

  /** Las cinco dimensiones de la rúbrica. El Índice de Salud Financiera es su promedio, así el número, el nivel
   *  y la casilla «Estás aquí» siempre dicen lo mismo (saludDe lo llama; el diagnóstico lo reutiliza). */
  window.dimsSalud = (r, s, deudasT, actual) => {
    const n = r.nMeses || 1;
    const verde = s.mochila.verde / s.ing, amarilla = s.mochila.amarilla / s.ing, roja = (s.aho + s.inv) / s.ing;
    const deudas = (deudasT || []).filter(x => x.actual > 0), malas = deudas.filter(x => x.tipo !== "buena");
    const metas = actual && window.metasFinHoy ? metasFinHoy() : [];
    const genR = (s.gen || 0) / s.ing, metaDar = metas.some(m => typeof claseMeta === "function" && claseMeta(m.tipo) === "gen");
    const penal = Math.max(0, verde - 0.5) + Math.max(0, amarilla - 0.3) + Math.max(0, 0.2 - roja);
    const pMetas = metas.length ? metas.filter(m => m.estado === "lograda" || m.estado === "atiempo").length / metas.length : null;
    // Puntaje de cada dimensión: el promedio de sus indicadores llevados a 0–1 (las mismas metas que el ISF)
    const pts = {
      gastar: prom([lin(r.flujo, 0, 0.2), lin(r.liquidez, 1, 1.2), lin(r.gastoIng, 1, 0.7), lin(penal, 0.3, 0)]),
      ahorrar: prom([lin(r.tasaAhorro, 0, 0.1), lin(r.tasaConstruye, 0, 0.2), lin(r.fondo ?? 0, 0, 3)]),
      deber: prom([deudas.length ? lin(r.dti, 0.5, 0.2) : 1, r.endeuda == null ? null : lin(r.endeuda, 1, 0.3), r.liqCorr == null ? null : lin(r.liqCorr, 0.5, 1), r.buenasRatio == null ? null : lin(r.buenasRatio, 0, 0.5)]),
      crecer: prom([lin(r.pasivosRatio, 0, 0.2), lin(r.libertad, 0, 1), r.netoIng == null ? null : lin(r.netoIng, 0, 1), pMetas]),
      // Dar: qué parte de lo que entra compartes (meta 10 %) y si tienes una meta de «Dar»
      dar: prom([lin(genR, 0, 0.1), metaDar ? 1 : 0]),
    };
    /* El nivel de cada dimensión sale de los mismos criterios que describe su casilla en la rúbrica (0 Sólida … 3 Vulnerable),
     * así lo que se lee coincide con los datos. El puntaje solo ubica a la persona dentro de la franja de su nivel. */
    const fl = r.flujo ?? 0, gi = r.gastoIng ?? 1, cons = r.tasaConstruye ?? 0, fo = r.fondo ?? 0, dti = r.dti ?? 0, en = r.endeuda ?? 0, ni = r.netoIng, pa = r.pasivosRatio ?? 0;
    const metasBien = metas.filter(m => m.estado === "lograda" || m.estado === "atiempo").length;
    const nivelK = {
      gastar: fl < 0 ? 3 : gi > 0.85 || fl < 0.05 ? 2 : gi <= 0.7 && fl >= 0.1 && penal <= 0.05 ? 0 : 1,
      ahorrar: cons >= 0.2 && fo >= 3 ? 0 : cons >= 0.1 && fo >= 1 ? 1 : cons > 0.005 || fo >= 1 ? 2 : 3,
      deber: !deudas.length ? 0 : dti > 0.4 || en > 1 ? 3 : dti > 0.3 || en > 0.5 ? 2 : malas.length || en > 0.3 ? 1 : 0,
      crecer: ni == null ? (r.neto > 0 ? 2 : 3) : ni >= 1 && pa >= 0.1 ? 0 : ni >= 0.5 && (pa > 0 || (metas.length && metasBien * 2 >= metas.length)) ? 1 : r.neto > 0 || metas.length ? 2 : 3,
      // Dar con déficit no es sostenible; no dar no es vulnerabilidad, es que aún no hay espacio
      dar: genR > 0.0005 && (r.flujo ?? 0) < 0 ? 3 : genR >= 0.05 ? 0 : genR >= 0.01 ? 1 : 2,
    };
    const BANDA = [[80, 100], [60, 79], [40, 59], [0, 39]];
    return DIMS.map(([k, t, q, desc]) => { const idx = nivelK[k], [lo, hi] = BANDA[idx], f = pts[k] ?? 0.5;
      const p = Math.round(lo + Math.max(0, Math.min(1, f)) * (hi - lo)); return { k, t, q, desc, p, nivel: NIVELES[idx], idx }; });
  };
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
    // Las cinco dimensiones: las mismas que dan el Índice de Salud Financiera (su promedio), calculadas una sola vez
    const dims = r.dims || dimsSalud(r, s, actual ? deudasHoy() : [], actual);
    const fl = r.flujo ?? 0, gi = r.gastoIng ?? 1, cons = r.tasaConstruye ?? 0, fo = r.fondo ?? 0, dti = r.dti ?? 0, en = r.endeuda ?? 0, ni = r.netoIng, pa = r.pasivosRatio ?? 0;
    const metasBien = metas.filter(m => m.estado === "lograda" || m.estado === "atiempo").length, pMetas = metas.length ? metasBien / metas.length : null;
    const penal = Math.max(0, verde - 0.5) + Math.max(0, amarilla - 0.3) + Math.max(0, 0.2 - roja);
    // La etapa: el primer campamento que no se cumple
    const cumple = [r.flujo != null && r.flujo >= 0, (r.fondo ?? 0) >= 1, malas.length === 0, (r.fondo ?? 0) >= 3, (r.tasaConstruye ?? 0) >= 0.2,
      (r.netoIng ?? 0) >= 1 && (r.endeuda ?? 0) <= 0.3, (r.pasivosRatio ?? 0) >= 0.2, (r.libertad ?? 0) >= 1];
    // Lo que la persona elige manda; lo calculado queda como sugerencia (igual que Android y el iPhone)
    const etapaSug = cumple.findIndex(x => !x), eleg = respuesta("fin#etapa-elegida"), etapaEleg = eleg !== "" && Number(eleg) >= 0 && Number(eleg) <= 7 ? Number(eleg) : null;
    const etapa = etapaEleg ?? etapaSug, enCumbre = etapa < 0;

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
      dar: (s.gen || 0) > 0 ? `Das el ${P((s.gen || 0) / s.ing)} de lo que entra (${plata(Math.round(genM))} al mes).${(r.flujo ?? 0) < 0 ? " Pero tu mes cierra en déficit: primero equilibra; la generosidad que dura empieza cuando te sobra." : ((s.gen || 0) / s.ing < 0.01 ? " Es un comienzo: llegar al 1 % de lo que entra, sin descuadrar tu mes, te sube de nivel en esta dimensión." : " Es una forma sana de compartir lo que construyes.")}`
        : "Aún no hay un espacio para dar en tu presupuesto. Cuando tu mes tenga margen, empieza con el 1 % y súbelo poco a poco; puedes crear una meta de «Dar» en Metas financieras.",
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

    // El anillo del diagnóstico es el de la rúbrica (coincide con cada «Estás aquí»); el Índice SuRoute va en la frase
    const isf = r.rubrica ?? r.isf, nivelG = nivelDe(isf);
    const fuerte = [...dims].filter(d => d.p != null).sort((a, b) => b.p - a.p)[0], debil = [...dims].filter(d => d.p != null).sort((a, b) => a.p - b.p)[0];
    const resumen = `Tu rúbrica da ${isf} de 100: ${nivelG ? `finanzas ${({ solida: "sólidas", estable: "estables", fragil: "frágiles", vulnerable: "vulnerables" })[nivelG[0]]}` : ""}. ${({
      solida: "Tienes una base firme: gastas con medida, te pagas primero y tu patrimonio crece. El reto ahora es que tu dinero trabaje más que tú.",
      estable: "Vas bien encaminado: cubres tus gastos y construyes algo cada mes, pero hay puntos que, si se descuidan, pueden frenar tu ascenso.",
      fragil: "Te sostienes, pero con poco margen: un imprevisto podría desbalancearte. Con unos pocos ajustes puedes pasar a una base estable.",
      vulnerable: "Tus finanzas necesitan atención ahora: hoy es más fácil retroceder que avanzar. La buena noticia es que el primer paso es claro y está a tu alcance.",
    })[nivelG?.[0]] || ""} Tu punto más fuerte es «${fuerte.t}» y el que más te frena es «${debil.t}». ${enCumbre ? "Ya llegaste a la cumbre: tus ingresos pasivos pagan tu vida." : `Estás en el campamento ${etapa + 1} de 8: ${ETAPAS[etapa][0].toLowerCase()}.`}`;

    /* ---------- Análisis a fondo ---------- */
    const lm = (r.mesesLista || []).map(ym => ({ ym, t: totalesDe(ym + "-") })).filter(x => x.t.n);
    const nomM = ym => `${MESES[Number(ym.slice(5)) - 1]} ${ym.slice(0, 4)}`;
    // Confiabilidad: cuántos días del periodo tienen algo anotado
    const diasPer = (() => { const ds = diasConMovs(); const ms = new Set(r.mesesLista || []); return ds.filter(f => ms.has(f.slice(0, 7))).length; })();
    const diasTot = (r.mesesLista || []).reduce((a, ym) => { const [y, m] = ym.split("-").map(Number); return a + new Date(y, m, 0).getDate(); }, 0) || 1;
    const conf = { meses: lm.length, dias: diasPer, pct: diasPer / diasTot, nivel: lm.length >= 6 && diasPer / diasTot >= 0.3 ? "alta" : lm.length >= 3 ? "media" : "baja" };
    // Tendencia: los últimos 3 meses frente a los 3 anteriores
    const tramo = xs => xs.length ? { ing: xs.reduce((a, x) => a + x.t.ing, 0) / xs.length, gas: xs.reduce((a, x) => a + x.t.gas, 0) / xs.length, con: xs.reduce((a, x) => a + x.t.aho + x.t.inv, 0) / xs.length } : null;
    // El mes en curso aún no termina: la tendencia, el mejor y el peor mes y la estabilidad se miden con los meses cerrados
    const ymHoyDx = iso(hoyFecha()).slice(0, 7), lmC = lm.length > 1 && lm.at(-1).ym === ymHoyDx ? lm.slice(0, -1) : lm;
    const rec = tramo(lmC.slice(-3)), ant = lmC.length >= 6 ? tramo(lmC.slice(-6, -3)) : null;
    const cambio = (a, b) => b ? (a - b) / b : null;
    const tendencia = rec && ant ? { ing: cambio(rec.ing, ant.ing), gas: cambio(rec.gas, ant.gas), con: cambio(rec.con, ant.con) } : null;
    const mejor = lmC.length ? lmC.reduce((m, x) => x.t.disp > m.t.disp ? x : m) : null, peor = lmC.length ? lmC.reduce((m, x) => x.t.disp < m.t.disp ? x : m) : null;
    // Estabilidad del ingreso y de cuántas fuentes depende
    const cvDe = vs => { if (vs.length < 2) return null; const m = vs.reduce((a, v) => a + v, 0) / vs.length; return m ? Math.sqrt(vs.reduce((a, v) => a + (v - m) ** 2, 0) / vs.length) / m : null; };
    const cvIng = cvDe(lmC.map(x => x.t.ing)), cvGas = cvDe(lmC.map(x => x.t.gas));
    const fuentes = Object.entries(s.cat).filter(([k, v]) => k.startsWith("ing:") && v > 0).sort((a, b) => b[1] - a[1]).map(([k, v]) => [catDe("ing", k.slice(4))?.[1] || k.slice(4), v / s.ing]);
    // Las tres mochilas frente al 50/30/20, con cuánto ajustar al mes
    const mochilas = [["verde", "Mochila verde · lo esencial", verde, 0.5, true], ["amarilla", "Mochila amarilla · gastos variables", amarilla, 0.3, true], ["roja", "Mochila roja · tu futuro", roja, 0.2, false]]
      .map(([k, t, v, ideal, tope]) => ({ k, t, v, ideal, ajuste: (tope ? Math.max(0, v - ideal) : Math.max(0, ideal - v)) * ingM, ok: tope ? v <= ideal + 0.02 : v >= ideal - 0.02, tope }));
    // Categorías de gasto: cuánto pesan sobre el ingreso y qué decir de cada una
    const TOPES = { hogar: [0.35, "El hogar (vivienda y servicios) no debería pasar del 35 % de tus ingresos. Si se pasa, revisa arriendo, administración, planes de internet y celular o compartir gastos."],
      alimentacion: [0.15, "La comida de la casa suele quedar entre el 10 y el 15 %. Planear el menú y hacer lista de mercado baja este rubro."],
      transporte: [0.15, "El transporte sano está por debajo del 15 %. Mira seguros, combustible, parqueaderos o alternativas como compartir viaje. Aparta cada mes lo del SOAT y la tecnomecánica."],
      salud: [0.1, "La salud es prioridad; si pesa mucho, revisa si te conviene un seguro o plan complementario."],
      educacion: [0.15, "La educación de la familia es esencial; aparta cada mes la matrícula y los útiles para que no descuadren el mes en que llegan."],
      familia: [0.1, "Hijos, mascotas y cuidado personal: ponle un tope mensual para que no crezca sin darte cuenta."],
      deudas: [0.3, "Los pagos de deuda por encima del 30 % de tu ingreso frenan todo lo demás. Prioriza cerrar las de consumo."],
      diversion: [0.1, "La diversión por encima del 10 % merece un tope mensual: salidas y restaurantes con un presupuesto fijo."],
      compras: [0.05, "Las compras personales por encima del 5 % sugieren compras impulsivas: espera 72 horas antes de comprar."],
      suscripciones: [0.03, "Revisa cada suscripción: cancela las que no usaste el último mes."],
      hormiga: [0.03, "Los gastos hormiga parecen pequeños pero suman: anótalos una semana y ponles tope."],
      otro: [0.1, "Mucho dinero en «Otro gasto» impide analizar: clasifica mejor esos movimientos."] };
    const cats = Object.entries(s.cat).filter(([k, v]) => k.startsWith("gas:") && v > 0).sort((a, b) => b[1] - a[1]).slice(0, 8).map(([k, v]) => {
      const c = k.slice(4), pi = v / s.ing, tp = TOPES[c]; return { n: catDe("gas", c)?.[1] || c, m: M(v), pi, pg: v / (s.gas || 1), alto: tp ? pi > tp[0] : false, tope: tp?.[0], txt: tp?.[1] || "" }; });
    // Deudas: lo que cuestan en intereses y la más cara
    const intMes = deudas.reduce((a, x) => a + x.actual * tasaMes(x.tasa), 0), cara = deudas.filter(x => Number(x.tasa) > 0).sort((a, b) => b.tasa - a.tasa)[0];
    // Cada deuda con su costo: interés del mes (saldo × tasa ÷ 12) y cuándo queda libre según el plan
    const filasDeuda = deudas.map(x => ({ nombre: x.nombre, buena: x.tipo === "buena", saldo: x.actual, tasa: Number(x.tasa) || 0, cuota: Number(x.minimo) || 0,
      intM: x.actual * tasaMes(x.tasa), fin: plan?.fin?.[x.id] })).sort((a, b) => b.tasa - a.tasa || b.saldo - a.saldo);
    const sinTasa = filasDeuda.filter(x => !x.tasa).map(x => x.nombre);
    const deudaInfo = deudas.length ? { total: r.pasivos, intMes, intIng: intMes / ingM, cara, malas: malas.length, plan, filas: filasDeuda, sinTasa } : null;
    // Metas: si el aporte que piden cabe en tu margen. Una meta con la fecha encima o vencida pide todo de una vez: no es realista y no se suma
    const margen = Math.max(0, ingM - gasM - genM - ahoM - invM) + ahoM;
    metas.forEach(m => { m.irreal = m.estado !== "lograda" && (m.estado === "vencida" || (m.aporteMes || 0) > Math.max(margen, ingM * 0.3)); });
    const aporteMetas = metas.filter(m => m.estado !== "lograda" && !m.irreal).reduce((a, m) => a + (m.aporteMes || 0), 0);
    const fecha = dias => { const d = hoyFecha(); d.setDate(d.getDate() + dias); return `${d.getDate()} de ${MESES[d.getMonth()]} de ${d.getFullYear()}`; };
    const revision = fecha(30);

    // Las cifras de la persona para la biblioteca de estrategias, compromisos y pruebas de resistencia (editable en Moderación)
    const vidaM = gasM + genM, ordenPlan = deudas.filter(x => plan?.fin?.[x.id]).sort((a, b) => plan.fin[a.id] - plan.fin[b.id]);
    // La deuda que recibe el dinero extra: la primera según el método elegido, entre TODAS las deudas, igual que el plan de pagos
    const objetivo = (() => { if (!plan || !deudas.length) return null; const xs = deudas.map((x, k) => ({ x, b: x.actual, r: (Number(x.tasa) || 0) / 1200, min: Number(x.minimo) || 0, k })), ex = Number(dd.extra) || 0;
      const ord = { avalancha: (a, b) => b.r - a.r || a.b - b.b, bola: (a, b) => a.b - b.b, flujo: (a, b) => (a.min > 0 ? a.b / a.min : Infinity) - (b.min > 0 ? b.b / b.min : Infinity) || b.r - a.r,
        hibrido: (a, b) => { const q = d => d.b <= 3 * (d.min + Math.max(0, ex)); return (q(b) - q(a)) || (q(a) ? a.b - b.b : b.r - a.r || a.b - b.b); }, propio: (a, b) => a.k - b.k }[dd.metodo] || ((a, b) => b.r - a.r);
      return xs.sort(ord)[0]?.x || null; })();
    const c = { niv: Object.fromEntries(dims.map(x => [x.k, x.idx])), pdim: Object.fromEntries(dims.map(x => [x.k, x.p])), ingM, gastoIng: r.gastoIng ?? 0, deficitM, amarilla, excesoAm, excesoVe, vivienda: (s.cat["gas:hogar"] || 0) / s.ing,
      hormiga, hormigaM: M(s.cat["gas:hormiga"] || 0), suscM: M(s.cat["gas:suscripciones"] || 0), cons: r.tasaConstruye ?? 0, construyeM, fondo: r.fondo ?? 0, fijosM, emergencia, caja: Math.max(0, r.libreCaja || 0), falta1, falta3,
      malas: malas.length, nDeudas: deudas.length, deudaTotal: r.pasivos || 0, libreEn: plan?.meses ? mesesDespues(plan.meses) : null, metodo: dd.metodo, objetivo: objetivo?.nombre, extra: Number(dd.extra) || 0,
      dti: r.dti ?? 0, endeuda: Number.isFinite(r.endeuda) ? r.endeuda ?? 0 : 1, cara: cara?.nombre, tasaCara: Number(cara?.tasa) || 0,
      primeraLibre: ordenPlan[0]?.nombre ?? null, cuotaLibre: Number(ordenPlan[0]?.minimo) || 0,
      nMetas: metas.length, metasMal: metas.filter(m => m.estado === "atrasada" || m.estado === "vencida").length, metasIrreales: metas.some(m => m.irreal), aporteMetas, margen,
      pasivos: r.pasivosRatio ?? 0, vidaM, nFuentes: fuentes.length, cvIng: cvIng ?? 0, revision, en15: fecha(15) };
    const estres = window.estresFin ? estresFin(c) : [];
    const estrategias = window.estrategiasFin ? estrategiasFin(c) : [];
    const compromisos = window.compromisosFin ? compromisosFin(c) : [];

    // Tu ruta en el tiempo: hitos con fecha (fondo, cada deuda, metas, el 20 %) y el patrimonio en dos escenarios
    const hitos = [];
    if (falta1 > 0 && ahoM > 0) hitos.push([Math.ceil(falta1 / ahoM), "Primer colchón: un mes de gastos fijos guardado", "ahorrar"]);
    if (falta3 > 0 && ahoM > 0) hitos.push([Math.ceil(falta3 / ahoM), "Fondo de emergencia de 3 meses completo", "ahorrar"]);
    ordenPlan.forEach(x => hitos.push([plan.fin[x.id], `Terminas de pagar «${esc(x.nombre)}»${Number(x.minimo) ? `: se liberan ${plata(Math.round(Number(x.minimo)))} al mes` : ""}`, "deber"]));
    if (plan?.meses && deudas.length > 1) hitos.push([plan.meses, "Libre de todas tus deudas", "deber"]);
    metas.filter(m => m.estado !== "lograda" && m.llegaEn).forEach(m => hitos.push([m.llegaEn, `Logras tu meta «${esc(m.nombre)}» a tu ritmo actual`, "crecer"]));
    if ((r.tasaConstruye ?? 0) < 0.2) hitos.push([Math.ceil((0.2 - (r.tasaConstruye ?? 0)) * 100), "Llegas al 20 % para tu futuro, subiendo un punto de ahorro cada mes", "ahorrar"]);
    hitos.sort((a, b) => a[0] - b[0]);
    const amort = a => deudas.reduce((t, x) => { const cuota = Number(x.minimo) || 0, cap = Math.max(0, cuota - x.actual * (Number(x.tasa) || 0) / 1200); return t + Math.min(x.actual, cap * 12 * a); }, 0);
    const igual = a => r.neto + construyeM * 12 * a + amort(a);
    const conPlan = a => { let extraA = 0; for (let m = 1; m <= 12 * a; m++) extraA += Math.min(faltaConstr, ingM * 0.01 * m);
      const liberadas = ordenPlan.reduce((t, x) => t + (Number(x.minimo) || 0) * Math.max(0, 12 * a - plan.fin[x.id]), 0); return igual(a) + extraA + liberadas; };
    const escenarios = [1, 3, 5].map(a => ({ a, igual: igual(a), plan: conPlan(a) }));
    const pasivoM = M(s.cat["ing:pasivo"] || 0);
    // Escalones hacia la libertad: primero lo que se logra en meses (colchón, salir de deudas, un primer ingreso pasivo) y luego
    // los porcentajes de tu vida. El costo de vida no cuenta las cuotas de deuda (se acaban). Cada escalón dice en cuánto se llega a tu
    // ritmo y con el 20 %, suponiendo que lo invertido rinde un 4 % al año por encima de la inflación (sin rendimiento, sería más lento).
    const cuotasM = M(s.cat["gas:deudas"] || 0), vidaLib = Math.max(0, vidaM - cuotasM) || vidaM;
    const capHoy = pasivoM * 12 / 0.04, aPlan = Math.max(construyeM, 0.2 * ingM);
    const mesesA = (obj, aporte) => { if (capHoy >= obj) return 0; if (aporte <= 0) return Infinity; let c = capHoy, n = 0; while (c < obj && n < 600) { c = c * (1 + 0.04 / 12) + aporte; n++; } return c >= obj ? n : Infinity; };
    const cuando = n => n === 0 ? "ya" : !Number.isFinite(n) ? "más de 50 años" : n < 24 ? `en ${n} ${n === 1 ? "mes" : "meses"}` : `en ${Math.round(n / 12)} años`;
    const mil = v => Math.max(10000, Math.round(v / 10000) * 10000), N1d = x => (x || 0).toLocaleString("es", { maximumFractionDigits: 1 });
    // El catálogo de escalones (editable en Moderación, tabla fin_contenido): solo los que corresponden a tu puntaje de salud financiera
    const totalDeudas = deudas.reduce((a, x) => a + x.actual, 0), nivTxt = nivelG?.[1] || "";
    const escPasivo = (t, mes) => { const cap = mes * 12 / 0.04, nR = mesesA(cap, construyeM), nP = mesesA(cap, aPlan);
      return { t, mes: `Ingreso pasivo de ${plata(Math.round(mes))} al mes`, cap: `Requiere unos ${plata(Math.round(cap))} invertidos (regla del 4 %)`,
        ritmo: pasivoM >= mes ? "" : construyeM > 0 ? `A tu ritmo (${plata(Math.round(construyeM))} al mes): ${cuando(nR)}` : "Hoy no apartas para invertir",
        plan: pasivoM >= mes || aPlan <= construyeM ? "" : `Con el 20 % de tu ingreso (${plata(Math.round(aPlan))} al mes): ${cuando(nP)}`, ok: vidaLib > 0 && pasivoM >= mes }; };
    const escalon = x => { const v = Number(x.valor) || 0, t = esc(x.titulo || "");
      switch (x.tipo) {
        case "sin_deficit": return { t, mes: deficitM > 0 ? `Hoy salen ${plata(Math.round(deficitM))} más de lo que entra cada mes` : "Entra más de lo que sale", cap: "",
          ritmo: deficitM > 0 ? "Recorta ese valor, empezando por la mochila amarilla" : "", plan: "", ok: deficitM <= 0 };
        case "fondo": { if (!(fijosM > 0) || v <= 0) return null; const obj = v * fijosM, falta = Math.max(0, obj - emergencia);
          return { t, mes: `${v} ${v === 1 ? "mes" : "meses"} de lo básico: ${plata(Math.round(obj))}`, cap: emergencia > 0 ? `Hoy tienes ${plata(Math.round(emergencia))}` : "Aún no tienes fondo guardado",
            ritmo: falta <= 0 ? "" : ahoM > 0 ? `A tu ritmo (${plata(Math.round(ahoM))} al mes de ahorro): ${cuando(Math.ceil(falta / ahoM))}` : "Hoy no apartas ahorro: empieza con poco, cada mes", plan: "", ok: falta <= 0 }; }
        case "ahorro": return { t, mes: `Apartar ${plata(Math.round(ingM * v / 100))} al mes para ahorro e inversión`, cap: `Hoy apartas el ${P(cons)} (${plata(Math.round(construyeM))})`,
          ritmo: cons * 100 >= v ? "" : `Subiendo un punto por mes: ${cuando(Math.ceil(v - cons * 100))}`, plan: "", ok: cons * 100 >= v - 0.01 };
        case "deudas_consumo": return malas.length ? { t, mes: `Se liberan ${plata(Math.round(malas.reduce((a, x) => a + (Number(x.minimo) || 0), 0)))} al mes en cuotas`, cap: `Debes ${plata(Math.round(malas.reduce((a, x) => a + x.actual, 0)))}`,
          ritmo: plan?.meses ? `Con tu plan de pagos: ${cuando(plan.meses)}` : "Arma tu plan en Salir de deudas para ver la fecha", plan: "", ok: false } : { t, mes: "No tienes deudas de consumo", cap: "", ritmo: "", plan: "", ok: true };
        case "deudas_todas": return deudas.length ? { t, mes: `Se liberan ${plata(Math.round(deudas.reduce((a, x) => a + (Number(x.minimo) || 0), 0)))} al mes en cuotas`, cap: `Debes ${plata(Math.round(totalDeudas))}`,
          ritmo: plan?.meses ? `Con tu plan de pagos: ${cuando(plan.meses)}` : "Arma tu plan en Salir de deudas para ver la fecha", plan: "", ok: false } : { t, mes: "No tienes deudas", cap: "", ritmo: "", plan: "", ok: true };
        case "gasto_max": { const ok = gi <= v / 100; return { t, mes: `Hoy tus gastos son el ${P(gi)} de lo que entra`, cap: `Meta: ${v} % o menos${ok ? "" : ` · baja ${plata(Math.round((gi - v / 100) * ingM))} al mes`}`, ritmo: "", plan: "", ok }; }
        case "flujo_min": { const ok = fl >= v / 100; return { t, mes: `Hoy te queda libre el ${P(Math.max(0, fl))} de lo que entra`, cap: `Meta: ${v} % o más${ok ? "" : ` · te faltan ${plata(Math.round((v / 100 - fl) * ingM))} al mes`}`, ritmo: "", plan: "", ok }; }
        case "mochilas": return { t, mes: `Verde ${P(verde)} · amarilla ${P(amarilla)} · roja ${P(roja)}`, cap: "Ideal: verde hasta 50 %, amarilla hasta 30 % y roja desde 20 %", ritmo: "", plan: "", ok: penal <= 0.05 };
        case "ahorro_o_fondo": return { t, mes: `Hoy apartas el ${P(cons)} y tu fondo cubre ${N1d(fo)} ${fo === 1 ? "mes" : "meses"}`, cap: "Meta: apartar algo cada mes o tener un mes de fondo", ritmo: "", plan: "", ok: cons > 0.005 || fo >= 1 };
        case "cuotas_max": return deudas.length ? { t, mes: `Tus cuotas son el ${P(dti)} de tu ingreso`, cap: `Meta: ${v} % o menos`, ritmo: "", plan: "", ok: dti <= v / 100 } : { t, mes: "No tienes deudas", cap: "", ritmo: "", plan: "", ok: true };
        case "endeuda_max": return deudas.length ? { t, mes: Number.isFinite(en) ? `Debes el ${P(en)} de lo que tienes` : "Debes más de lo que tienes", cap: `Meta: ${v} % o menos`, ritmo: "", plan: "", ok: en <= v / 100 } : { t, mes: "No tienes deudas", cap: "", ritmo: "", plan: "", ok: true };
        case "neto_pos": return { t, mes: `Tu patrimonio neto: ${plata(Math.round(r.neto))}`, cap: "Meta: por encima de cero", ritmo: "", plan: "", ok: r.neto > 0 };
        case "patrimonio_anios": { const ok = (ni ?? 0) >= v, falta = v * ingM * 12 - r.neto, sube = construyeM + amort(1) / 12;
          return { t, mes: `Tu patrimonio equivale a ${N1d(ni ?? 0)} años de ingresos`, cap: `Meta: ${N1d(v)} ${v === 1 ? "año" : "años"} (${plata(Math.round(v * ingM * 12))})`,
            ritmo: ok ? "" : sube > 0 ? `A tu ritmo (ahorro, inversión y lo que bajan tus deudas): ${cuando(Math.ceil(falta / sube))}` : "Hoy tu patrimonio no está creciendo", plan: "", ok }; }
        case "pasivo_o_metas": return { t, mes: `Ingresos pasivos: ${P(pa)} · metas al día: ${metasBien} de ${metas.length}`, cap: "Meta: un primer ingreso pasivo o la mitad de tus metas al día", ritmo: "", plan: "", ok: pa > 0 || (metas.length > 0 && metasBien * 2 >= metas.length) };
        case "pasivos_pct": return v > 0 && ingM > 0 ? escPasivo(t, ingM * v / 100) : null;
        case "pasivo_vida": return vidaLib > 0 && v > 0 ? escPasivo(t, v < 5 ? mil(vidaLib * v / 100) : vidaLib * v / 100) : null;
        case "pasivo_monto": return v > 0 ? escPasivo(t, v) : null;
        default: return null;
      } };
    // Los escalones de cada dimensión: los criterios de los niveles que le faltan, de la dimensión más débil a la más fuerte; al final, la cumbre
    const cat = (window.finContenido?.lista("escalones") || []).filter(x => x.activo !== false && x.dim);
    const hacer = x => { const e = escalon(x); if (e && x.nota) e.nota = esc(x.nota); return e; };
    const escalones = [...dims].sort((a, b) => b.idx - a.idx || a.p - b.p).map(d => ({ k: d.k, t: d.t, idx: d.idx, p: d.p,
      pasos: d.idx === 0 ? [] : Array.from({ length: d.idx }, (_, j) => d.idx - 1 - j).map(n => ({ nivel: n, items: cat.filter(x => x.dim === d.k && Number(x.nivel) === n).map(hacer).filter(Boolean) })).filter(x => x.items.length) }));
    const cumbre = cat.filter(x => x.dim === "libertad").map(hacer).filter(Boolean);
    const ruta = { hitos: hitos.slice(0, 10), escenarios, escalones, cumbre, pasivoM, vidaM: vidaLib, isf, nivTxt };
    const extra = { conf, tendencia, mejor, peor, nomM, cvIng, cvGas, fuentes, mochilas, cats, estres, deudaInfo, metas, margen, aporteMetas, revision, compromisos, estrategias, ruta };

    return { r, dims, etapa, etapaSug, etapaEleg, enCumbre, cumple, resumen, fortalezas, alertas, txt, plan: { ya, tres, anio }, numLibertad, proy, proy20, construyeM, ingM, nivelG, isf, extra };
  }
  window.diagnosticoFin = diagnostico;
  window.NIVELES_DX = NIVELES; window.ETAPAS_DX = ETAPAS;

  /** El diagnóstico en HTML (en la pantalla y en el PDF usan las mismas clases dx-). */
  /* El análisis se arma por tramos: en la pantalla van todos seguidos; en el PDF cada tramo va al capítulo que le toca
   * (salud: lectura del estado · deudas: lo que cuestan · plan y compromisos: hacia dónde vas · glosario: anexo al final).
   * «dinero» y «metas» ya están en sus capítulos del informe, así que el PDF no los repite. */
  const TRAMOS_DX = ["salud", "rubrica", "saludB", "dinero", "salud2", "deudas", "metas", "plan", "compromisos", "glosario"];
  window.diagnosticoHtml = (pref = "", { pdf = false, tramos = null } = {}) => {
    const d = diagnostico(pref); if (!d) return "";
    const chip = idx => `<span class="dx-nv dx-${NIVELES[idx][0]}">${NIVELES[idx][1]}</span>`;
    const rubrica = `<div class="dx-rub" role="table" aria-label="Rúbrica de salud financiera">
      <div class="dx-rub-f dx-rub-cab" role="row"><span role="columnheader">Dimensión</span>${NIVELES.map(n => `<span role="columnheader">${n[1]}<small>${n[2] ? n[2] + "–" + (n[2] === 80 ? 100 : n[2] + 19) : "0–39"}</small></span>`).join("")}</div>
      ${d.dims.map(x => `<div class="dx-rub-f" role="row"><span role="rowheader"><b>${x.t}</b><small>${x.q}</small>${x.p != null ? `<em>${x.p} / 100</em>` : ""}</span>${x.desc.map((t, i) => `<span role="cell" class="${x.idx === i ? "aqui dx-" + NIVELES[i][0] : ""}">${t}${x.idx === i ? `<i>Estás aquí</i>` : ""}</span>`).join("")}</div>`).join("")}</div>`;
    const barras = `<div class="dx-dims">${d.dims.map(x => `<div class="dx-dim"><div><b>${x.t}</b>${x.idx != null ? chip(x.idx) : ""}</div><div class="dx-riel"><i class="dx-${x.nivel?.[0] || "na"}" style="width:${x.p ?? 0}%"></i></div><small>${x.p ?? "—"} / 100</small></div>`).join("")}</div>`;
    // Cada campamento se puede tocar para decir «aquí voy yo»
    const sugTxt = d.etapaSug < 0 ? "la cumbre" : `el campamento ${d.etapaSug + 1}`;
    const etapas = `<ol class="dx-etapas">${ETAPAS.map(([t, a], i) => { const fila = `<span>${d.cumple[i] ? "✓" : i + 1}</span><div><b>${t}</b><small>${a}</small></div>${i === d.etapa ? `<em>Estás aquí</em>` : d.etapaEleg != null && i === d.etapaSug ? `<em class="sug">Según tus datos</em>` : ""}`;
      return `<li class="${d.cumple[i] ? "hecha" : ""}${i === d.etapa ? " ahora" : ""}">${pdf ? fila : `<button class="dx-etapa-btn" data-acc="etapaElegir" data-arg="${i}" aria-pressed="${i === d.etapa}" aria-label="Voy en la etapa ${i + 1}: ${esc(t)}">${fila}</button>`}</li>`; }).join("")}</ol>
      ${pdf ? "" : `<p class="dx-ayuda">${d.etapaEleg != null ? `Tú elegiste la etapa ${d.etapaEleg + 1}. Según tus datos irías en ${sugTxt}. <button class="btn mini" data-acc="etapaElegir" data-arg="">Usar la de mis datos</button>` : "Tu etapa sale de tus datos. Si sientes que vas en otra, tócala: la que elijas manda."}</p>`}`;
    const lista = (t, xs, cls) => xs.length ? `<div class="dx-lista ${cls}"><h5>${t}</h5><ul>${xs.map(x => `<li>${x}</li>`).join("")}</ul></div>` : "";
    const h = pdf ? "h3" : "h4";
    const full = `⟦salud⟧
      <div class="dx-resumen dx-resumen-sola"><p>${d.r.isf != null ? `Tu Índice de Salud Financiera SuRoute es <b>${d.r.isf} de 100 (${esc(d.r.nivel[0].toLowerCase())})</b>${d.r.ascenso != null ? ` y tu Índice de Ascenso, <b>${d.r.ascenso} %</b> del camino al verde` : ""}. ` : ""}${d.resumen}</p>
        ${d.r.isf != null && d.r.rubrica != null ? `<p class="dx-ayuda dx-dos-num"><b>¿Por qué dos números?</b> Tu Índice SuRoute (${d.r.isf}) mide tus diez signos vitales contra las metas del libro Cima financiera. Tu rúbrica (${d.r.rubrica}) ubica cada una de tus cinco dimensiones en un nivel para armar tu plan. Miden cosas distintas; por eso pueden no coincidir.</p>` : ""}</div>
⟦rubrica⟧
      <${h}>Tus cinco dimensiones</${h}>${barras}
      <${h}>Rúbrica de evaluación</${h}><p class="dx-ayuda">Cada fila es una dimensión de tus finanzas y cada columna un nivel. La casilla marcada es donde estás hoy según tus datos.</p>${rubrica}
⟦saludB⟧
      <${h}>Tu etapa del ascenso</${h}><p class="dx-ayuda">Ocho campamentos en orden. Se sube uno a la vez: saltarse uno suele hacer resbalar.</p>${etapas}
      <${h}>Diagnóstico por dimensión</${h}>${d.dims.map(x => `<div class="dx-par"><b>${x.t}${x.idx != null ? " · " + NIVELES[x.idx][1] : ""}.</b> ${d.txt[x.k]}</div>`).join("")}
      <div class="dx-dos">${lista("Lo que va bien", d.fortalezas, "ok")}${lista("Alertas", d.alertas, "bajo")}</div>
      ${(() => { const e = d.extra, sem = k => `<span class="dx-sem dx-s-${k}">${k === "ok" ? "✓" : k === "medio" ? "!" : "✕"}</span>`, pc = v => v == null ? "—" : (v >= 0 ? "+" : "−") + Math.abs(Math.round(v * 100)) + " %";
        const tend = e.tendencia ? `<div class="dx-kpis">${[["Ingresos", e.tendencia.ing, true], ["Gastos", e.tendencia.gas, false], ["Ahorro + inversión", e.tendencia.con, true]].map(([t, v, subeBien]) => `<div><span>${t}</span><b class="${v == null ? "" : (v >= 0) === subeBien ? "dx-up" : "dx-down"}">${pc(v)}</b><small>últimos 3 meses frente a los 3 anteriores</small></div>`).join("")}</div>` : `<p class="dx-ayuda">Con 6 meses o más de registro verás aquí si tus ingresos, gastos y ahorro van subiendo o bajando.</p>`;
        return `
      <${h}>Tus tres mochilas frente al 50/30/20</${h}><p class="dx-ayuda">La regla 50/30/20: la mitad para lo esencial, un 30 % para gustos y gastos variables y al menos un 20 % para tu futuro.</p>
      <div class="dx-moch">${e.mochilas.map(m => `<div class="dx-m"><div><b>${m.t}</b>${sem(m.ok ? "ok" : "medio")}</div>
        <div class="dx-m-riel"><i class="m-${m.k}" style="width:${Math.min(100, m.v * 100).toFixed(1)}%"></i><em style="left:${m.ideal * 100}%"></em></div>
        <small>${P(m.v)} de tus ingresos · ideal ${m.tope ? "hasta" : "desde"} ${P(m.ideal)}${!m.ok && m.ajuste > 1 ? ` · ${m.tope ? "baja" : "sube"} ${plata(Math.round(m.ajuste))} al mes` : ""}</small></div>`).join("")}</div>
⟦dinero⟧      <${h}>En qué se va tu dinero</${h}><p class="dx-ayuda">Tus mayores gastos, cuánto pesan sobre tus ingresos y qué conviene revisar.</p>
      <div class="dx-tabla"><table><thead><tr><th>Categoría</th><th class="n">Al mes</th><th class="n">% del ingreso</th><th>Lectura</th></tr></thead><tbody>${e.cats.map(c => `<tr class="${c.alto ? "alto" : ""}"><th>${esc(c.n)}</th><td class="n">${plata(Math.round(c.m))}</td><td class="n">${P(c.pi)}${c.tope ? `<small>tope ${P(c.tope)}</small>` : ""}</td><td>${c.alto ? sem("medio") + " " + c.txt : sem("ok") + " Dentro de lo sano."}</td></tr>`).join("")}</tbody></table></div>
⟦salud2⟧      <${h}>Tendencia y estabilidad</${h}>${tend}
      <div class="dx-par">${[
        e.mejor && e.peor && e.mejor !== e.peor ? `Tu mejor mes fue <b>${e.nomM(e.mejor.ym)}</b> (te quedaron ${plata(Math.round(e.mejor.t.disp))}) y el más difícil <b>${e.nomM(e.peor.ym)}</b> (${e.peor.t.disp < 0 ? "faltaron " + plata(Math.round(-e.peor.t.disp)) : "te quedaron " + plata(Math.round(e.peor.t.disp))}).` : "",
        e.cvIng != null ? `Tus ingresos son ${e.cvIng < 0.1 ? "muy estables" : e.cvIng < 0.25 ? "algo variables" : "muy variables"} (cambian ${P(e.cvIng)} de un mes a otro)${e.cvIng >= 0.25 ? ": con ingresos así, conviene un fondo de emergencia de 6 meses y presupuestar con tu mes más bajo" : ""}.` : "",
        e.cvGas != null ? `Tus gastos ${e.cvGas < 0.1 ? "se mantienen parejos" : e.cvGas < 0.25 ? "varían un poco" : "cambian mucho"} de mes a mes (${P(e.cvGas)}).` : "",
        e.fuentes.length ? `${e.fuentes.length === 1 ? `Todo tu ingreso viene de una sola fuente (${esc(e.fuentes[0][0])}): si falla, se detiene todo.` : `Tu ingreso viene de ${e.fuentes.length} fuentes; la principal (${esc(e.fuentes[0][0])}) aporta el ${P(e.fuentes[0][1])}${e.fuentes[0][1] > 0.8 ? ", así que aún dependes mucho de ella" : ""}.`}` : "",
      ].filter(Boolean).join(" ")}</div>
      <${h}>Pruebas de resistencia</${h}><p class="dx-ayuda">Qué pasaría con tus finanzas si algo cambia. Así se ve qué tan preparado estás.</p>
      <div class="dx-estres">${e.estres.map(([t, x, k]) => `<div>${sem(k)}<span><b>${t}</b><small>${x}</small></span></div>`).join("")}</div>
⟦deudas⟧      ${e.deudaInfo ? `<${h}>Lo que te cuestan tus deudas</${h}><div class="dx-kpis"><div><span>Debes en total</span><b>${plata(Math.round(e.deudaInfo.total))}</b></div><div><span>Intereses al mes (aprox.)</span><b>${plata(Math.round(e.deudaInfo.intMes))}</b><small>${P(e.deudaInfo.intIng)} de tu ingreso</small></div><div><span>Tu deuda más cara</span><b>${e.deudaInfo.cara ? esc(e.deudaInfo.cara.nombre) : "—"}</b><small>${e.deudaInfo.cara ? numPct(e.deudaInfo.cara.tasa) + " % anual" : ""}</small></div></div>
        <div class="dx-tabla"><table><thead><tr><th>Deuda</th><th>Tipo</th><th class="n">Debes hoy</th><th class="n">Interés anual</th><th class="n">Cuota</th><th class="n">Intereses al mes</th><th class="n">Libre en</th></tr></thead><tbody>
          ${e.deudaInfo.filas.map(x => `<tr><th>${esc(x.nombre)}</th><td>${x.buena ? "Buena · produce" : "Mala · solo cuesta"}</td><td class="n">${plata(Math.round(x.saldo))}</td><td class="n">${x.tasa ? numPct(x.tasa) + " %" : "sin dato"}</td><td class="n">${x.cuota ? plata(Math.round(x.cuota)) : "—"}</td><td class="n">${x.tasa ? plata(Math.round(x.intM)) : "—"}</td><td class="n">${x.fin ? mesesDespues(x.fin) : "—"}</td></tr>`).join("")}</tbody></table></div>
        <p class="dx-ayuda">Cada mes pagas unos ${plata(Math.round(e.deudaInfo.intMes))} solo en intereses: dinero que no construye nada. ${e.deudaInfo.cara ? `Cada peso extra que abones a «${esc(e.deudaInfo.cara.nombre)}» te ahorra el ${numPct(e.deudaInfo.cara.tasa)} % anual.` : ""}${e.deudaInfo.sinTasa.length ? ` Para calcular bien los intereses, anota la tasa de ${e.deudaInfo.sinTasa.map(n => "«" + esc(n) + "»").join(" y ")} en Salir de deudas.` : ""}</p>` : ""}
⟦metas⟧      ${e.metas.length ? `<${h}>Tus metas financieras</${h}><div class="dx-tabla"><table><thead><tr><th>Meta</th><th class="n">Avance</th><th class="n">Aporte que pide</th><th>Estado</th></tr></thead><tbody>${e.metas.map(m => `<tr><th>${esc(m.nombre)}</th><td class="n">${Math.round(m.pct * 100)} %</td><td class="n">${m.irreal ? "—" : m.aporteMes ? plata(Math.ceil(m.aporteMes)) + "/mes" : "—"}</td><td>${m.irreal ? "Fecha irreal: ponle una nueva" : ({ lograda: "¡Lograda!", atiempo: "Vas a tiempo", atrasada: "Atrasada", vencida: "Se pasó la fecha", sinfecha: "Sin fecha" })[m.estado]}</td></tr>`).join("")}</tbody></table></div>
        <p class="dx-ayuda">${e.metas.some(m => m.irreal) ? "Las metas con fecha irreal piden todo de una vez y no se cuentan: muévelas a una fecha alcanzable. " : ""}${e.aporteMetas ? (e.aporteMetas <= e.margen ? `Tus metas piden ${plata(Math.round(e.aporteMetas))} al mes y tu margen (ahorro + lo libre) es de ${plata(Math.round(e.margen))}: caben.` : `Tus metas piden ${plata(Math.round(e.aporteMetas))} al mes, pero tu margen es de ${plata(Math.round(e.margen))}: ajusta fechas o prioriza una.`) : ""}</p>` : ""}`; })()}
⟦plan⟧      ${(() => { const e = d.extra, H = { 1: "Este mes", 3: "En los próximos 3 meses", 12: "En los próximos 12 meses" };
        // Cada paso se marca al hacerlo (se guarda en fin#planpasos); el compromiso se acepta con un toque y la estrategia lleva a su herramienta
        const pp = window.planPasos?.() || {}, todasEst = e.estrategias.flatMap(([, xs]) => xs);
        const nPasos = todasEst.reduce((a, x) => a + x.pasos.length, 0), nHechos = todasEst.reduce((a, x) => a + x.pasos.filter((_, i) => (pp[x.id] || []).includes(i)).length, 0);
        const IR = { gastar: ["topes", "Programar mis topes"], ahorrar: ["metasfin", "Ir a mis metas"], deber: ["deudas", "Ir a Salir de deudas"], crecer: ["metasfin", "Ir a mis metas"], dar: ["metasfin", "Crear una meta de Dar"] };
        const fechaC = f => deIso(f).toLocaleDateString("es", { day: "numeric", month: "short" });
        const HC = { 1: "Este mes", 3: "En 3 meses", 12: "En 12 meses" };
        const tarjeta = (x, hz) => { const hechos = pp[x.id] || [], n = x.pasos.filter((_, i) => hechos.includes(i)).length, lista = n === x.pasos.length && n > 0, comp = pp["c:" + x.id], ir = IR[x.dim];
          return `<article class="dx-est${lista ? " lista" : ""}">
          <header><b>${esc(x.titulo)}</b><span class="dx-hzchip dx-hz${hz}">${HC[hz]}</span></header>
          <p class="dx-por">${x.por}</p>
          ${pdf ? "" : `<div class="dx-avance" aria-hidden="true"><span class="dx-avance-riel"><i style="width:${x.pasos.length ? n / x.pasos.length * 100 : 0}%"></i></span><small>${lista ? "¡Hecha! Todos los pasos listos" : `${n} de ${x.pasos.length} pasos`}</small></div>`}
          <ol class="dx-pasos">${x.pasos.map((p, i) => pdf ? `<li><span class="dx-caja${hechos.includes(i) ? " si" : ""}"></span>${p}</li>`
            : `<li><label class="dx-paso"><input type="checkbox" data-acc-change="planPaso" data-arg="${esc(x.id)}|${i}" ${hechos.includes(i) ? "checked" : ""}><span>${p}</span></label></li>`).join("")}</ol>
          <p class="dx-mide"><b>Sabrás que funciona cuando:</b> ${x.mide}</p>${x.compromiso?.texto ? `<p class="dx-mide"><b>Tu compromiso:</b> ${esc(x.compromiso.texto)}${comp ? ` <span class="dx-comp-ok">✓ Te comprometiste el ${fechaC(comp)}</span>` : ""}</p>` : ""}
          ${pdf ? "" : `<div class="dx-est-acc">${x.compromiso?.texto ? `<button class="btn mini${comp ? "" : " lleno"}" data-acc="planComp" data-arg="${esc(x.id)}">${comp ? "Quitar mi compromiso" : "Me comprometo"}</button>` : ""}${ir ? `<button class="btn mini" data-sel="${ir[0]}">${ir[1]}</button>` : ""}</div>`}
          <p class="dx-fuente">Fuente: ${esc(x.fuente)}</p></article>`; };
        // Ordenadas según la rúbrica: por dimensión, de la más débil a la más fuerte (como los escalones); dentro, de lo de este mes a lo del año
        const NVp = ["solida", "estable", "fragil", "vulnerable"], NTp = ["Sólida", "Estable", "Frágil", "Vulnerable"];
        const conHz = e.estrategias.flatMap(([hz, xs]) => xs.map(x => [hz, x]));
        const ordenDims = e.ruta.escalones.map(g => g.k).concat([...new Set(conHz.map(([, x]) => x.dim))].filter(k => !e.ruta.escalones.some(g => g.k === k)));
        const plan = ordenDims.map(k => { const xs = conHz.filter(([, x]) => x.dim === k).sort((a, b) => a[0] - b[0]); if (!xs.length) return "";
          const g = e.ruta.escalones.find(y => y.k === k), nombre = g?.t || window.finContenido?.DIMS[k] || k;
          return `<section class="dx-pdim"><header><b>${esc(nombre)}</b>${g ? `<span class="dx-nv dx-${NVp[g.idx]}">${NTp[g.idx]}</span><small>${g.p} / 100${g.idx ? ` · meta: ${NTp[g.idx - 1]}` : " · mantente"}</small>` : ""}</header>
            ${xs.map(([hz, x]) => tarjeta(x, hz)).join("")}</section>`; }).join("");
        const r2 = e.ruta, NV = ["solida", "estable", "fragil", "vulnerable"], NT = ["Sólida", "Estable", "Frágil", "Vulnerable"];
        // El escalón de ahora: el primero que falta en la dimensión más débil
        const primero = r2.escalones.flatMap(g => g.pasos.flatMap(p => p.items)).find(x => !x.ok) || r2.cumbre.find(x => !x.ok);
        const item = (x, i) => `<li class="${x.ok ? "ok" : x === primero ? "ahora" : ""}"><span class="dx-n">${x.ok ? "✓" : i + 1}</span><div><b>${x.t}</b><span>${x.mes}</span>${x.cap ? `<small>${x.cap}</small>` : ""}${x.ritmo ? `<small class="dx-t">${x.ritmo}</small>` : ""}${x.plan ? `<small class="dx-t">${x.plan}</small>` : ""}${x.nota ? `<small>${x.nota}</small>` : ""}</div>${x.ok ? "<em>✓ Cumplido</em>" : x === primero ? "<em>Tu escalón de ahora</em>" : ""}</li>`;
        const grupos = r2.escalones.map(g => `<section class="dx-re"><header><b>${g.t}</b><span class="dx-nv dx-${NV[g.idx]}">${NT[g.idx]}</span><small>${g.p} / 100</small></header>
          ${g.idx === 0 ? `<p class="dx-ayuda">✓ Ya estás en Sólida en esta dimensión: mantén lo que haces.</p>` : g.pasos.map((p, j) => { const h6 = `<h6>Para llegar a ${NT[p.nivel]}</h6><ol class="dx-escalera">${p.items.map(item).join("")}</ol>`;
            // El nivel siguiente se ve completo; los de después, plegados (y fuera del PDF), para no abrumar
            return j === 0 ? h6 : pdf ? "" : `<details class="dx-mas"><summary>Después: para llegar a ${NT[p.nivel]}</summary>${h6}</details>`; }).join("")}</section>`).join("");
        const cumbre = r2.cumbre.length ? `<section class="dx-re"><header><b>La cumbre: libertad financiera</b></header><p class="dx-ayuda">Hoy tus ingresos pasivos son ${plata(Math.round(r2.pasivoM))} al mes${r2.vidaM ? ` (${P(Math.min(1, r2.pasivoM / r2.vidaM))} de tu costo de vida sin cuotas de deuda)` : ""}. Los tiempos suponen que lo invertido rinde un 4 % al año por encima de la inflación.</p><ol class="dx-escalera">${r2.cumbre.map(item).join("")}</ol></section>` : "";
        return `<${h}>Tus escalones según la rúbrica ${pdf ? "" : window.botonEditarEscalones?.() || ""}</${h}><p class="dx-ayuda">Cada escalón es un criterio de la rúbrica de evaluación: cuando cumples los de un nivel, esa dimensión sube. Empiezan por tu dimensión más débil. Tu puntaje hoy: <b>${r2.isf} de 100${r2.nivTxt ? ` (${r2.nivTxt})` : ""}</b>.</p>
      <div class="dx-res">${grupos}${cumbre}</div>
      <${h}>Plan de acción: tus estrategias</${h}><p class="dx-ayuda">Ordenadas como la rúbrica: cada dimensión con su nivel de hoy, empezando por la más débil, y dentro de ella lo de este mes primero. ${pdf ? "Cada una trae sus pasos, cómo saber que funciona y su compromiso." : "Marca cada paso cuando lo hagas: tu avance se guarda y sale en el informe. Con «Me comprometo» aceptas el compromiso, y el botón de al lado te lleva a la herramienta para hacerlo."}</p>
      ${nPasos ? `<div class="dx-plan-res"><b>${nHechos} de ${nPasos}</b><span>pasos hechos</span><span class="dx-avance-riel"><i style="width:${nHechos / nPasos * 100}%"></i></span></div>` : ""}${plan}
      <h5 class="dx-sub">Tu patrimonio neto: si sigues igual o si sigues el plan</h5>
      <div class="dx-tabla"><table><thead><tr><th>Dentro de</th><th class="n">Si sigues igual</th><th class="n">Si sigues el plan</th><th class="n">Diferencia</th></tr></thead><tbody>
        <tr><th>Hoy</th><td class="n">${plata(Math.round(d.r.neto))}</td><td class="n">${plata(Math.round(d.r.neto))}</td><td class="n">—</td></tr>
        ${r2.escenarios.map(x => `<tr><th>${x.a} ${x.a === 1 ? "año" : "años"}</th><td class="n">${plata(Math.round(x.igual))}</td><td class="n"><b>${plata(Math.round(x.plan))}</b></td><td class="n dx-up">+ ${plata(Math.round(x.plan - x.igual))}</td></tr>`).join("")}</tbody></table></div>
      <p class="dx-ayuda">«Si sigues igual»: lo que ya ahorras e inviertes más lo que bajan tus deudas con cada cuota. «Si sigues el plan»: además subes un punto de ahorro cada mes hasta el 20 % y, al terminar cada deuda, llevas su cuota al ahorro. No cuenta rendimientos ni inflación.</p>`; })()}

⟦compromisos⟧      ${(() => { const e = d.extra; return `<${h}>Mis compromisos</${h}><p class="dx-ayuda">Compromisos elegidos según tu evaluación: concretos, medibles y con fecha. Lo que se escribe y se firma, se cumple más.</p>
      <div class="dx-tabla"><table class="dx-comp-t"><thead><tr><th>#</th><th>Me comprometo a…</th><th>Cada cuánto</th><th>Meta</th><th>Cumplido</th></tr></thead><tbody>${e.compromisos.map((x, i) => `<tr><td>${i + 1}</td><td>${x.texto}</td><td>${esc(x.frec)}</td><td>${x.meta}</td><td><span class="dx-caja"></span></td></tr>`).join("")}</tbody></table></div>
      <div class="dx-firmas"><div><span></span><small>Mi firma</small></div><div><span></span><small>Fecha</small></div><div><span>${e.revision}</span><small>Próxima revisión</small></div></div>
⟦glosario⟧      <div class="dx-conf dx-c-${e.conf.nivel}"><b>Confiabilidad del análisis: ${e.conf.nivel}.</b> Se basa en ${e.conf.meses} ${e.conf.meses === 1 ? "mes" : "meses"} con movimientos y en ${e.conf.dias} días con algo anotado (${P(e.conf.pct)} de los días). ${e.conf.nivel === "alta" ? "Tus datos alcanzan para un diagnóstico sólido." : "Mientras más días registres, más exacto será este análisis."}</div>
      <${h}>Glosario</${h}><dl class="dx-glos">${[["Flujo neto", "Lo que queda libre de lo que entra después de todo lo que sale."], ["Patrimonio neto", "Lo que tienes menos lo que debes."], ["Fondo de emergencia", "Dinero a la mano solo para imprevistos: de 3 a 6 meses de gastos fijos."],
        ["Ingreso pasivo", "El que llega sin cambiar tu tiempo por él: rentas, intereses, dividendos."], ["Deuda buena y mala", "Buena: produce o te hace crecer (negocio, estudio, vivienda). Mala: consumo que solo cuesta intereses."], ["Regla 50/30/20", "50 % para lo esencial, 30 % para gastos variables y 20 % para tu futuro."],
        ["Pagarse primero", "Apartar el ahorro el día que te pagan, antes de gastar."], ["Regla del 4 %", "Si retiras cada año el 4 % de tu dinero invertido, en la mayoría de escenarios históricos alcanza para toda la vida."]].map(([t, x]) => `<div><dt>${t}</dt><dd>${x}</dd></div>`).join("")}</dl>`; })()}
      <p class="dx-metodo"><b>Cómo se calcula.</b> Cada dimensión se ubica en la rúbrica con los mismos criterios que describe su casilla (por ejemplo, gastos sobre ingresos, déficit, meses de fondo, cuotas de deuda, patrimonio frente a ingresos). El puntaje de 0 a 100 indica dónde estás dentro de ese nivel, según qué tan cerca están tus indicadores de su meta. Los niveles siguen los cortes de la FinHealth Network (80 y 40) con un nivel intermedio en 60. Referentes: regla 50/30/20 (Elizabeth Warren), fondo de emergencia de 3 a 6 meses, deuda ÷ ingreso por debajo del 36 % (CFPB), regla del 4 % (William Bengen) y el método Ruta a la Cima del libro Cima financiera.</p>
    `;
    const seg = {}, partes = full.split(/⟦(\w+)⟧/);
    for (let j = 1; j < partes.length; j += 2) seg[partes[j]] = (seg[partes[j]] || "") + partes[j + 1];
    const html = (tramos || TRAMOS_DX).map(k => seg[k] || "").join("");
    return html.trim() ? `<div class="dx${pdf ? " dx-pdf" : ""}">${html}</div>` : "";
  };
})();

/* ---------- Plan de acción interactivo: pasos hechos y compromisos aceptados (fin#planpasos, igual en Android e iPhone) ---------- */
window.planPasos = () => { try { return JSON.parse(respuesta("fin#planpasos") || "{}") || {}; } catch { return {}; } };
const guardarPlanPasos = o => responder(ASC.WB, "fin#planpasos", Object.keys(o).length ? JSON.stringify(o) : "");
Object.assign(ACC, {
  planPaso(el, arg) {
    const [id, i] = arg.split("|"), o = planPasos(), xs = new Set(o[id] || []);
    if (el.checked) xs.add(Number(i)); else xs.delete(Number(i));
    if (xs.size) o[id] = [...xs].sort((a, b) => a - b); else delete o[id];
    guardarPlanPasos(o); if (el.checked) toast("Paso hecho. ¡Un paso más hacia la cumbre!"); pintarDetalle();
  },
  planComp(_, id) {
    const o = planPasos(), k = "c:" + id;
    if (o[k]) delete o[k]; else o[k] = iso(hoyFecha());
    guardarPlanPasos(o); toast(o[k] ? "Compromiso aceptado: lo verás marcado aquí y en tu informe" : "Quitaste tu compromiso"); pintarDetalle();
  },
});

ACC.etapaElegir = async (_, i) => { await responder("finanzas", "fin#etapa-elegida", i === "" || i == null ? "" : String(i)); pintarDetalle(); };
