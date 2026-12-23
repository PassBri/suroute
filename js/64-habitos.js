"use strict";
/* ======================================================================
 * Costo de vida y hábitos (para el PDF del análisis; igual que HabitosFin.kt en Android y Habitos.swift en iPhone).
 * Todo sale de lo anotado día a día, de los topes de la montaña y de los gastos del año:
 *   · tu costo de vida (básico, completo y con los gastos del año) y cuántos meses te cubre el fondo de emergencia;
 *   · cómo dividir tus gastos: cada bolsillo frente a lo sano para tu ingreso y el tope sugerido;
 *   · en qué gastas de más (al mes y al año);
 *   · un plan de 4 semanas para ajustar los bolsillos que más se pasan, hábitos que sostienen y consejos para ti.
 * ====================================================================== */

/** Las cifras del periodo: por mes, para cualquier informe. */
function habitosDatos(meses) {
  const hoyI = iso(hoyFecha()), dias = diasConMovs().filter(f => f <= hoyI && meses.some(m => f.startsWith(m)));
  const n = Math.max(1, new Set(dias.map(f => f.slice(0, 7))).size);   // por mes: solo los meses con algo anotado
  const s = sumar(dias.flatMap(movsDe));
  const ing = s.ing / n, verde = s.mochila.verde / n, amarilla = s.mochila.amarilla / n, reserva = cuotaReserva();
  const fondo = sumar(diasConMovs().filter(f => f <= hoyI).flatMap(movsDe)).cat["aho:emergencia"] || 0;
  // Cómo dividir (con las cifras reales del periodo, no con promedios): lo esencial (mochila verde) debe caber en el 50 % de lo que
  // entró y lo variable (amarilla) en el 30 %. Como el ingreso cambia cada mes, cada tope es una parte de lo que entra.
  // Si una mochila se pasa, el tope baja a cada uno de sus bolsillos en la misma proporción; si cabe, el tope es lo que ya gastas.
  const mil = v => Math.round(v / 1000) * 1000, ingT = s.ing;
  // La parte de cada bolsillo que viene de tus cuentas fijas (lo que se anotó solo cada mes) no se recorta
  const fxB = window.fijosPorBolsillo ? fijosPorBolsillo([...new Set(meses)]) : {};
  const base = categorias("gas", true).map(([c, nom]) => { const real = Math.round(s.cat["gas:" + c] || 0); return { c, nom, real, fijoP: Math.min(real, Math.round(fxB[c] || 0)), moch: catDe("gas", c)?.[2] || "amarilla" }; }).filter(x => x.real > 0);
  const grupos = [["verde", 0.5], ["amarilla", 0.3]].map(([m, cuota]) => {
    const xs = base.filter(x => (x.moch === "verde") === (m === "verde")), real = xs.reduce((a, x) => a + x.real, 0), limite = cuota * ingT;
    // Los bolsillos marcados «fijo cada mes» (por defecto las deudas) no se recortan: el ajuste se reparte entre los demás
    const fijos = fijosBolFin(), fijo = xs.reduce((a, x) => a + (fijos.includes("gas:" + x.c) ? x.real : x.fijoP), 0);
    const f = ingT && real > limite ? Math.max(0, limite - fijo) / Math.max(1, real - fijo) : 1;
    xs.forEach(x => { x.fija = fijos.includes("gas:" + x.c); x.tope = !ingT || x.fija || x.fijoP >= x.real ? x.real : x.fijoP + mil((x.real - x.fijoP) * Math.max(f, 0.5)); if (x.fijoP >= x.real) x.fija = true; x.exceso = Math.max(0, x.real - x.tope); x.pct = ingT ? x.real / ingT : 0; x.pTope = ingT ? x.tope / ingT : 0; });
    // (en un plan no se recorta más de la mitad de un bolsillo)
    const topes = xs.reduce((a, x) => a + x.tope, 0);
    return { m, cuota, real, limite, topes, filas: xs.sort((p, q) => q.real - p.real) };
  });
  const filas = grupos.flatMap(g => g.filas);
  return { n, ing, ingT, verde, amarilla, reserva, fondo, filas, grupos, construye: ing ? (s.aho + s.inv) / n / ing : 0, deudas: (s.cat["gas:deudas"] || 0) / n,
    basico: verde, completo: verde + amarilla, real: verde + amarilla + reserva, anuales: anualesFin(), conTopes: Object.keys(topesFin()).some(k => k.startsWith("gas:")) };
}

window.habitosInforme = function (meses) {
  const d = habitosDatos(meses), P = v => Math.round(v * 100) + " %";
  if (!d.ing && !d.completo) return `<p class="vacio">Anota tus ingresos y gastos de cada día para ver tu costo de vida y tu plan de hábitos.</p>`;
  const mesesFondo = d.basico ? d.fondo / d.basico : 0;
  const costo = `<h3 class="hb-h">Tu costo de vida</h3><p class="hb-nota">Promedio al mes del periodo (meses con datos: ${d.n}).</p>
    <div class="hb-kpis"><div><span>Básico (lo esencial)</span><b>${plata(Math.round(d.basico))}</b></div><div><span>Completo (esencial + variable)</span><b>${plata(Math.round(d.completo))}</b></div>
      <div><span>Gastos de una vez al año</span><b>${plata(Math.round(d.reserva))}</b><small>SOAT, matrícula, predial… divididos en 12</small></div><div class="real"><span>Costo de vida real</span><b>${plata(Math.round(d.real))}</b>${d.ing ? `<small>Es el ${P(d.real / d.ing)} de lo que entra</small>` : ""}</div></div>
    <p class="hb-nota">Tu fondo de emergencia cubre <b>${(Math.round(mesesFondo * 10) / 10).toLocaleString(ascLocale)} meses</b> de lo esencial (meta: de 3 a 6).</p>`;
  const division = d.ingT ? `<h3 class="hb-h">Cómo dividir tus gastos</h3><p class="hb-nota">Con lo que anotaste en el periodo del informe (meses con datos: ${d.n}). Como tu ingreso cambia cada mes, cada tope es una parte de lo que entra. Lo esencial debe caber en el 50 % de lo que entra y lo variable en el 30 % (el 20 % restante es para tu futuro). Si una mochila se pasa, su tope baja a cada bolsillo en la misma proporción; tus cuentas fijas y los bolsillos marcados «fijo cada mes» (con el pin en tu montaña) no se recortan.</p>
    <table class="hb-t"><thead><tr><th>Bolsillo</th><th class="n">En el periodo</th><th class="n">De lo que entró</th><th class="n">Tope sugerido</th><th class="n">Ajuste</th></tr></thead>
    ${d.grupos.filter(g => g.filas.length).map(g => { const pasa = g.real > g.limite;
      return `<tbody><tr class="hb-g"><th>${g.m === "verde" ? "Lo esencial · mochila verde" : "Lo variable · mochila amarilla"} <small>ideal hasta ${P(g.cuota)}</small></th><td class="n">${plata(g.real)}</td><td class="n ${pasa ? "mal" : ""}">${P(g.real / d.ingT)}</td><td class="n">${plata(g.topes)}</td><td class="n ${pasa ? "mal" : "bien"}">${pasa ? "baja " + plata(g.real - g.topes) : "va bien"}</td></tr>
        ${pasa && g.topes > g.limite + 1000 ? `<tr class="hb-nota-f"><td colspan="5">Con tus fijos esta mochila no alcanza a bajar al ${P(g.cuota)}: revisa uno de ellos (arriendo, plan de celular, una deuda).</td></tr>` : ""}
        ${g.filas.map(x => `<tr><td>${esc(x.nom)}${x.fijoP && !x.fija ? `<small class="suave"> · fijos ${plata(x.fijoP)}</small>` : ""}</td><td class="n">${plata(x.real)}</td><td class="n">${P(x.pct)}</td><td class="n"><b>${plata(x.tope)}</b> <small class="suave">${P(x.pTope)}</small></td><td class="n ${x.exceso >= 1000 ? "mal" : "suave"}">${x.fija ? "fijo cada mes" : x.exceso >= 1000 ? "baja " + plata(x.exceso) : "—"}</td></tr>`).join("")}</tbody>`; }).join("")}</table>` : "";
  const demas = d.filas.filter(x => x.exceso >= 1000).sort((a, b) => b.exceso - a.exceso);
  const enDemas = d.ingT ? `<h3 class="hb-h">En qué gastas de más</h3>${demas.length ? `<ul class="hb-l">${demas.map(x => `<li><b>${esc(x.nom)}</b>: se llevó el ${P(x.pct)} de lo que entró (${plata(x.real)}). Con un tope del ${P(x.pTope)} habría sido ${plata(x.tope)}: ${plata(x.exceso)} de más en el periodo.</li>`).join("")}</ul>` : `<p>Tus dos mochilas caben en lo sano. ¡Bien!</p>`}` : "";
  // Plan de 4 semanas: solo para gastos variables (mochila amarilla) que se pasan; lo esencial se ajusta renegociando, no semana a semana.
  // Las cifras semanales salen del promedio de los meses con datos.
  const sem = v => Math.round(v / d.n / 4.33 / 100) * 100, red = v => Math.round(v / 100) * 100;
  const plan = demas.filter(x => x.moch !== "verde").slice(0, 3).map(x => { const meta = x.tope;
    return `<div class="hb-plan"><h4>${esc(x.nom)}</h4><ol>
      <li><b>Semana 1 · Observa:</b> anota cada gasto de ${esc(x.nom.toLowerCase())} sin cambiar nada (unos ${plata(sem(x.real))} por semana).</li>
      <li><b>Semana 2 · Baja 10 %:</b> no pases de ${plata(red(sem(x.real) * 0.9))}.</li>
      <li><b>Semana 3 · Baja 20 %:</b> no pases de ${plata(red(sem(x.real) * 0.8))}.</li>
      <li><b>Semana 4 · Fija tu tope:</b> ${plata(sem(meta))} por semana, ${plata(red(meta / d.n))} al mes.</li></ol></div>`; }).join("");
  const pp = pctPagate() / 100, faltaConstruir = Math.max(0, 0.2 - d.construye) * d.ing;
  const habitos = `<h3 class="hb-h">Hábitos que te sostienen</h3><ul class="hb-l">
    <li><b>Págate primero:</b> el día que recibes tu ingreso aparta ${plata(red(d.ing * pp))} para ahorro e inversión.</li>
    <li><b>Regla de las 72 horas:</b> espera tres días antes de cualquier compra que no sea esencial.</li>
    <li><b>Revisión del domingo:</b> 10 minutos para mirar tu montaña y ajustar los topes de la semana.</li>
    <li>${d.anuales.length ? `<b>Gastos del año:</b> aparta ${plata(d.reserva)} al mes en la Reserva del año.` : `<b>Gastos del año:</b> registra el SOAT, la matrícula o el predial para que no te tomen por sorpresa.`}</li></ul>`;
  const k = [];
  if (d.ing && d.real > d.ing) k.push(`Tu vida cuesta ${plata(Math.round(d.real - d.ing))} más de lo que entra cada mes. Empieza por la mochila amarilla y por un fijo que puedas negociar.`);
  if (d.ing && d.verde / d.ing > 0.5) k.push(`Lo esencial se lleva el ${P(d.verde / d.ing)} (sano: hasta 50 %). Renegocia un fijo: arriendo, plan de celular o una deuda.`);
  if (d.ing && d.amarilla / d.ing > 0.3) k.push(`Lo variable se lleva el ${P(d.amarilla / d.ing)} (sano: hasta 30 %). Pon topes a Diversión, Compras y Gastos hormiga.`);
  if (d.ing && d.construye < 0.2) k.push(`Construyes el ${P(d.construye)} de lo que entra (meta: 20 %). Aparta ${plata(red(faltaConstruir))} más cada mes.`);
  if (d.basico && mesesFondo < 3) k.push(`Llena tu fondo de emergencia: te faltan ${plata(Math.round(3 * d.basico - d.fondo))} para cubrir 3 meses de lo esencial.`);
  if (d.ing && d.deudas / d.ing > 0.3) k.push(`Las deudas se llevan el ${P(d.deudas / d.ing)} (sano: hasta 30 %). Revisa tu plan en Salir de deudas.`);
  if (!d.conTopes) k.push("Ponle tope a cada bolsillo de gastos: así sabes si te alcanza antes de gastar.");
  if (!k.length) k.push("Vas muy bien: mantén tus topes y sube tu inversión poco a poco.");
  const consejos = `<h3 class="hb-h">Consejos para ti</h3><ul class="hb-l">${k.map(x => `<li>${x}</li>`).join("")}</ul>`;
  const tm = topesMesTabla(meses, true);
  return costo + consejos + division + (tm ? `<h3 class="hb-h">Tus topes mes a mes</h3>${tm}` : "") + enDemas + (plan ? `<h3 class="hb-h">Plan de 4 semanas para ajustar tus hábitos</h3><p class="hb-nota">Para tus gastos variables que se pasan, con tu promedio al mes (meses con datos: ${d.n}). Lo esencial (arriendo, salud, impuestos) se ajusta renegociando, no semana a semana.</p><div class="hb-planes">${plan}</div>` : "") + habitos;
};
window.cssHabitosInforme = `.hb-h{font:600 15px "Roboto Serif",Georgia,serif;color:#1D4535;margin:18px 0 8px;break-after:avoid}
  .hb-kpis{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.hb-kpis div{border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px;display:grid;gap:2px}
  .hb-kpis span{font-size:11.5px;color:#5A666B}.hb-kpis b{font:600 16px Roboto,sans-serif;font-variant-numeric:tabular-nums}.hb-kpis small{font-size:11.5px;color:#5A666B}
  .hb-kpis .real{background:#F3EDE0;border-color:#C9AE84}.hb-nota{margin:8px 0;color:#3A4448}
  .hb-t{width:100%;border-collapse:collapse;font-size:12.5px}.hb-t th{text-align:left;font-weight:600;color:#5A666B;border-bottom:1px solid #DCE2E4;padding:5px 6px}
  .hb-t td{padding:5px 6px;border-bottom:1px solid #EEF1F2}.hb-t .n{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}.hb-t td.mal{color:#B3261E;font-weight:600}.hb-t td.bien{color:#2E7D52}.hb-t td.suave{color:#8A9498}.hb-t .hb-g th,.hb-t .hb-g td{padding-top:12px;border-bottom:1px solid #CFC6B4;font-weight:600}.hb-t .hb-g th{font:600 13px "Roboto Serif",Georgia,serif}.hb-t .hb-g small{font:400 11px Roboto,sans-serif;color:#5A666B;margin-left:6px}.hb-t tbody tr:not(.hb-g) td:first-child{padding-left:18px}.hb-t tr.hb-nota-f td{color:#8A5A12;font-size:12px;background:#FBF6EC}
  .hb-l{margin:0;padding-left:20px;display:grid;gap:5px}.hb-planes{display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px}
  .hb-plan{break-inside:avoid;border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px}.hb-plan h4{margin:0 0 4px;font:600 14px "Roboto Serif",Georgia,serif}.hb-plan ol{margin:0;padding-left:18px;display:grid;gap:4px;font-size:12.5px}
  @media (max-width:640px){.hb-kpis{grid-template-columns:1fr 1fr}}`;

/* ----------------------------------------------------------------------
 * Tus topes mes a mes (igual que TopesMes.kt en Android y TopesMesVista.swift en iPhone):
 * cada bolsillo de gastos en una fila, sus meses en columnas y su tope al lado. El tope es el de cada mes (Ajusta tus gastos);
 * el del periodo es ese tope por los meses que ya pasaron. Lo que pasó el tope se marca con ▲ (no solo con color).
 * ---------------------------------------------------------------------- */
function topesMesDatos(meses) {
  const hoyYm = iso(hoyFecha()).slice(0, 7);
  const ms = [...new Set(meses)].sort().filter(m => m <= hoyYm).slice(-12);
  const tp = topesFin(), sumas = ms.map(m => totalesDe(m + "-"));
  const filas = categorias("gas", true).map(([c, nom]) => {
    const v = sumas.map(s => Math.round(s.cat["gas:" + c] || 0)), tope = tp["gas:" + c] || 0, tot = v.reduce((a, x) => a + x, 0);
    return { c, nom, v, tope, tot, topeT: tope * ms.length };
  }).filter(x => x.tot || x.tope).sort((a, b) => b.tot - a.tot);
  const conTope = filas.filter(x => x.tope);
  return { ms, filas, n: ms.length, conTope: conTope.length,
    porMes: ms.map((_, i) => filas.reduce((a, x) => a + x.v[i], 0)), topeMes: conTope.reduce((a, x) => a + x.tope, 0),
    tot: filas.reduce((a, x) => a + x.tot, 0), topeT: conTope.reduce((a, x) => a + x.topeT, 0), totConTope: conTope.reduce((a, x) => a + x.tot, 0) };
}
/** La tabla: en la pantalla del año (con desplazamiento) o en el PDF (cifras cortas para que quepan 12 meses). */
function topesMesTabla(meses, pdf = false) {
  const d = topesMesDatos(meses), $ = plataCorta;   // cifras cortas para que quepan los 12 meses sin desplazarse
  if (!d.n || !d.filas.length) return "";
  const MC = ["Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"];
  const cab = m => `${MC[Number(m.slice(5)) - 1]}${d.ms.some(x => x.slice(0, 4) !== d.ms[0].slice(0, 4)) ? " " + m.slice(2, 4) : ""}`;
  const celda = (v, tope) => { const pasa = tope && v > tope; return `<td class="n${pasa ? " mal" : v ? "" : " suave"}"${pasa ? ` title="Pasó el tope por ${plata(v - tope)}"` : v ? ` title="${plata(v)}"` : ""}>${v ? $(v) + (pasa ? "▲" : "") : "—"}</td>`; };
  const dif = (tope, tot, n) => { if (!tope) return `<td class="n suave">sin tope</td>`; const x = tope * n - tot;
    return `<td class="n ${x < 0 ? "mal" : "bien"}" title="Tope de ${n} ${n === 1 ? "mes" : "meses"}: ${plata(tope * n)} · gastaste ${plata(tot)}">${Math.abs(x) < 1000 ? "justo" : x < 0 ? "▲ " + $(-x) + " más" : $(x) + " menos"}</td>`; };
  const pasados = d.filas.reduce((a, x) => a + (x.tope ? x.v.filter(v => v > x.tope).length : 0), 0);
  // Bolsillos que pasaron el tope en todos los meses con datos: casi siempre son cuotas fijas con un tope más bajo que la cuota
  const siempre = d.filas.filter(x => x.tope && x.v.filter(Boolean).length >= 2 && x.v.filter(Boolean).every(v => v > x.tope)).map(x => "«" + esc(x.nom) + "»");
  const que = `<p class="${pdf ? "hb-nota" : "tm-que"}"><b>Cómo leerla:</b> el tope es lo máximo que te propones gastar al mes en cada bolsillo (lo pones en «Ajustar mis gastos» o en cada bolsillo de tu montaña del mes). Cada casilla es lo que gastaste ese mes: en rojo y con ▲ si pasó el tope. La diferencia compara lo que gastaste en los ${d.n} ${d.n === 1 ? "mes" : "meses"} con el tope por ${d.n}.</p>`;
  const nota = d.conTope ? `${pasados ? `Marcados con ▲: ${pasados} ${pasados === 1 ? "vez" : "veces"} que un bolsillo pasó su tope.` : "Ningún bolsillo pasó su tope."}${siempre.length ? ` ${siempre.join(", ")} ${siempre.length === 1 ? "pasó su tope todos los meses" : "pasaron su tope todos los meses"}: si es una cuota fija (una deuda, el arriendo), sube su tope a la cuota o márcalo como fijo con el pin en tu montaña del mes.` : ""}`
    : "Todavía no tienes topes: con «Ajustar mis gastos», en tu montaña del mes, los pones de una vez y aquí verás cada mes frente a su tope.";
  return `${que}<div class="${pdf ? "tm-pdf" : "asc-tabla tm-tabla"}"><table class="tm-t"><thead><tr><th>Bolsillo</th><th class="n">Tope/mes</th>${d.ms.map(m => `<th class="n">${cab(m)}</th>`).join("")}<th class="n">Total</th><th class="n">Diferencia</th></tr></thead>
    <tbody>${d.filas.map(x => `<tr><th scope="row" title="${esc(x.nom)}"><span class="tm-nom">${esc(x.nom)}</span></th><td class="n">${x.tope ? $(x.tope) : "—"}</td>${x.v.map(v => celda(v, x.tope)).join("")}<td class="n"><b>${$(x.tot)}</b></td>${dif(x.tope, x.tot, d.n)}</tr>`).join("")}</tbody>
    <tfoot><tr><th scope="row">Total</th><td class="n">${d.topeMes ? $(d.topeMes) : "—"}</td>${d.porMes.map(v => celda(v, d.conTope === d.filas.length ? d.topeMes : 0)).join("")}<td class="n"><b>${$(d.tot)}</b></td>${d.conTope ? dif(d.topeMes, d.totConTope, d.n) : `<td class="n"></td>`}</tr></tfoot></table></div>
    <p class="${pdf ? "hb-nota" : "suave tm-nota"}">${nota}${d.conTope && d.conTope < d.filas.length ? " La diferencia total cuenta solo los bolsillos con tope." : ""}</p>`;
}
/**
 * En la pantalla: un mapa de calor. Cada bolsillo es una fila con su tope; cada mes, una casilla cuyo color dice cómo le fue
 * frente al tope (dentro, hasta 20 % encima o más del 20 % encima; gris si no tiene tope) y su cifra corta adentro. A la
 * derecha, el promedio al mes y la diferencia con el tope. Arriba, lo esencial en una línea y la leyenda. Los que más se
 * pasan van primero. El PDF sigue usando la tabla (topesMesTabla con pdf = true).
 */
function topesMesMapa(meses) {
  const d = topesMesDatos(meses), $ = plataCorta;
  if (!d.n || !d.filas.length) return "";
  const MC = ["Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"];
  const varios = d.ms.some(x => x.slice(0, 4) !== d.ms[0].slice(0, 4));
  const cab = m => `${MC[Number(m.slice(5)) - 1]}${varios ? " " + m.slice(2, 4) : ""}`;
  const nivel = (v, tope) => !v ? "vacio" : !tope ? "sin" : v <= tope ? "ok" : v <= tope * 1.2 ? "cerca" : "pasa";
  const NOM = { ok: "dentro del tope", cerca: "hasta 20 % encima del tope", pasa: "más del 20 % encima del tope", sin: "sin tope" };
  const casilla = (v, tope, m, nom) => { const k = nivel(v, tope);
    const t = k === "vacio" ? `${nom}, ${cab(m)}: sin gastos` : `${nom}, ${cab(m)}: ${plata(v)}${tope ? ` · ${NOM[k]}${v > tope ? ` por ${plata(v - tope)}` : ""}` : ""}`;
    return `<span class="tmm-c tmm-${k}" title="${esc(t)}" aria-label="${esc(t)}">${v ? $(v) : ""}</span>`; };
  const dif = x => { if (!x.tope) return `<span class="tmm-dif sin">sin tope</span>`;
    const prom = promDe(x), r = prom - x.tope;
    return Math.abs(r) < 1000 ? `<span class="tmm-dif ok">justo</span>` : r > 0 ? `<span class="tmm-dif pasa" title="En promedio gastas ${plata(Math.round(r))} más que tu tope cada mes">+${$(Math.round(r))}</span>` : `<span class="tmm-dif ok" title="En promedio gastas ${plata(Math.round(-r))} menos que tu tope cada mes">−${$(Math.round(-r))}</span>`; };
  // El promedio al mes de cada bolsillo cuenta solo los meses en que tuvo gastos (un bolsillo nuevo no se diluye)
  const promDe = x => { const m = x.v ? x.v.filter(Boolean).length : d.n; return m ? x.tot / m : 0; };
  // Los que más se pasan primero; después los que cumplen; al final los que no tienen tope
  const exceso = x => x.tope ? promDe(x) - x.tope : -Infinity;
  const filas = d.filas.slice().sort((a, b) => (b.tope ? 1 : 0) - (a.tope ? 1 : 0) || exceso(b) - exceso(a) || b.tot - a.tot);
  const pasados = d.filas.reduce((a, x) => a + (x.tope ? x.v.filter(v => v > x.tope).length : 0), 0);
  const seVan = d.filas.filter(x => x.tope && promDe(x) > x.tope).length;
  const siempre = d.filas.filter(x => x.tope && x.v.filter(Boolean).length >= 2 && x.v.filter(Boolean).every(v => v > x.tope)).map(x => "«" + esc(x.nom) + "»");
  const promTot = d.tot / d.n;
  const fila = (nom, tope, v, prom, difHtml, total, sub) => `<div class="tmm-fila${total ? " tmm-total" : ""}" role="row">
      <div class="tmm-nom" role="rowheader"><b title="${esc(nom)}">${esc(nom)}</b><small>${sub || (tope ? `Tope ${$(tope)}` : "Sin tope")}</small></div>
      ${v.map((x, i) => casilla(x, tope, d.ms[i], nom)).join("")}
      <div class="tmm-fin" role="cell"><b>${$(Math.round(prom))}</b>${difHtml}</div></div>`;
  return `<p class="tmm-resumen">${d.conTope ? `<span><b>${d.conTope}</b> de ${d.filas.length} bolsillos con tope</span><span><b>${seVan}</b> ${seVan === 1 ? "se pasa" : "se pasan"} en promedio</span><span><b>${pasados}</b> ${pasados === 1 ? "mes pasado" : "meses pasados"} de tope</span>` : `<span>Aún no tienes topes: con «Ajustar mis gastos» los pones de una vez.</span>`}<span>Gastas <b>${plata(Math.round(promTot))}</b> al mes${d.topeMes ? ` · topes ${plata(d.topeMes)}` : ""}</span></p>
    <div class="tmm-leyenda" aria-hidden="true"><span><i class="tmm-ok"></i>Dentro del tope</span><span><i class="tmm-cerca"></i>Hasta 20 % encima</span><span><i class="tmm-pasa"></i>Más del 20 % encima</span><span><i class="tmm-sin"></i>Sin tope</span></div>
    <div class="tmm-scroll"><div class="tmm" role="table" aria-label="Tus topes mes a mes" style="--n:${d.n}">
      <div class="tmm-fila tmm-cab" role="row"><span class="tmm-nom" role="columnheader">Bolsillo</span>${d.ms.map(m => `<span role="columnheader">${cab(m)}</span>`).join("")}<span class="tmm-fin" role="columnheader">Al mes · vs tope</span></div>
      ${filas.map(x => fila(x.nom, x.tope, x.v, promDe(x), dif(x))).join("")}
      ${fila("Total", d.conTope === d.filas.length ? d.topeMes : 0, d.porMes, promTot, d.conTope === d.filas.length ? dif({ tope: d.topeMes, tot: d.tot }) : "", true, d.topeMes ? `Topes ${$(d.topeMes)}` : "Sin topes")}
    </div></div>
    ${siempre.length ? `<p class="tmm-tip">${ic("info")}<span>${siempre.join(", ")} ${siempre.length === 1 ? "pasó su tope todos los meses" : "pasaron su tope todos los meses"}. Si es una cuota fija (una deuda, el arriendo), sube su tope a la cuota o márcalo como fijo con el pin en tu montaña del mes.</span></p>` : ""}`;
}
window.topesMesHoja = (meses, titulo) => { const t = topesMesMapa(meses); return t ? hoja(`<div class="cab-lista-btn"><h3 style="margin:0">${titulo}</h3><button type="button" class="btn mini" data-acc="bolAjustar">${ic("grafica")} Ajustar mis gastos</button></div>${t}`) : ""; };
window.cssTopesMes = `.tm-t{width:100%;border-collapse:collapse;font-size:9px;font-variant-numeric:tabular-nums}.tm-t th,.tm-t td{padding:4px 2px;border-bottom:1px solid #EEF1F2;white-space:nowrap}
  .tm-t thead th{color:#5A666B;font-weight:600;border-bottom:1px solid #DCE2E4}.tm-t th{text-align:left}.tm-t tbody th{font-weight:500;white-space:normal;min-width:70px;max-width:110px}.tm-t .n{text-align:right}.tm-t td.mal{color:#B3261E;font-weight:600}.tm-t td.bien{color:#2E7D52}.tm-t td.suave{color:#8A9498}
  .tm-t tfoot th,.tm-t tfoot td{border-top:1px solid #CFC6B4;border-bottom:0;font-weight:600;padding-top:6px}.tm-pdf{break-inside:avoid}`;
