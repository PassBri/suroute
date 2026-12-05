"use strict";
/* ======================================================================
 * Costo de vida y hábitos (para el PDF del análisis; igual que HabitosFin.kt en Android y Habitos.swift en iPhone).
 * Todo sale de lo anotado día a día, de los topes de la montaña y de los gastos del año:
 *   · tu costo de vida (básico, completo y con los gastos del año) y cuántos meses te cubre el fondo de emergencia;
 *   · cómo dividir tus gastos: cada bolsillo frente a lo sano para tu ingreso y el tope sugerido;
 *   · en qué gastas de más (al mes y al año);
 *   · un plan de 4 semanas para ajustar los bolsillos que más se pasan, hábitos que sostienen y consejos para ti.
 * ====================================================================== */
/** Lo sano de cada bolsillo de gasto, como parte del ingreso (los mismos del diagnóstico). */
const SANO_GASTO = { hogar: 0.35, alimentacion: 0.15, transporte: 0.15, salud: 0.1, educacion: 0.15, familia: 0.1, deudas: 0.3, diversion: 0.1, compras: 0.05, suscripciones: 0.03, hormiga: 0.03, otro: 0.1 };

/** Las cifras del periodo: por mes, para cualquier informe. */
function habitosDatos(meses) {
  const hoyI = iso(hoyFecha()), dias = diasConMovs().filter(f => f <= hoyI && meses.some(m => f.startsWith(m)));
  const n = Math.max(1, new Set(dias.map(f => f.slice(0, 7))).size);   // por mes: solo los meses con algo anotado
  const s = sumar(dias.flatMap(movsDe));
  const ing = s.ing / n, verde = s.mochila.verde / n, amarilla = s.mochila.amarilla / n, reserva = cuotaReserva();
  const fondo = sumar(diasConMovs().filter(f => f <= hoyI).flatMap(movsDe)).cat["aho:emergencia"] || 0;
  const filas = categorias("gas", true).map(([c, nom]) => {
    const real = (s.cat["gas:" + c] || 0) / n, sano = SANO_GASTO[c] ?? 0.1, limite = sano * ing, tope = topesFin()["gas:" + c] || 0;
    return { c, nom, real, pct: ing ? real / ing : 0, sano, exceso: ing ? Math.max(0, real - limite) : 0, tope,
      sugerido: ing ? Math.round(Math.min(real || limite, limite) / 1000) * 1000 || Math.round(limite) : tope };
  }).filter(x => x.real > 0 || x.tope > 0);
  return { n, ing, verde, amarilla, reserva, fondo, filas, construye: ing ? (s.aho + s.inv) / n / ing : 0, deudas: (s.cat["gas:deudas"] || 0) / n,
    basico: verde, completo: verde + amarilla, real: verde + amarilla + reserva, anuales: anualesFin(), conTopes: Object.keys(topesFin()).some(k => k.startsWith("gas:")) };
}

window.habitosInforme = function (meses) {
  const d = habitosDatos(meses), P = v => Math.round(v * 100) + " %";
  if (!d.ing && !d.completo) return `<p class="vacio">Anota tus ingresos y gastos de cada día para ver tu costo de vida y tu plan de hábitos.</p>`;
  const mesesFondo = d.basico ? d.fondo / d.basico : 0;
  const costo = `<h3 class="hb-h">Tu costo de vida</h3>
    <div class="hb-kpis"><div><span>Básico (lo esencial)</span><b>${plata(d.basico)}</b></div><div><span>Completo (esencial + variable)</span><b>${plata(d.completo)}</b></div>
      <div><span>Gastos del año, por mes</span><b>${plata(d.reserva)}</b></div><div class="real"><span>Costo de vida real</span><b>${plata(d.real)}</b>${d.ing ? `<small>Es el ${P(d.real / d.ing)} de lo que entra</small>` : ""}</div></div>
    <p class="hb-nota">Tu fondo de emergencia cubre <b>${(Math.round(mesesFondo * 10) / 10).toLocaleString(ascLocale)} meses</b> de lo esencial (meta: de 3 a 6).</p>`;
  const division = d.ing ? `<h3 class="hb-h">Cómo dividir tus gastos</h3><p class="hb-nota">Cada bolsillo frente a lo sano para tu ingreso, y el tope que te sugerimos.</p>
    <table class="hb-t"><thead><tr><th>Bolsillo</th><th class="n">Al mes</th><th class="n">De tu ingreso</th><th class="n">Sano</th><th class="n">Tope sugerido</th></tr></thead><tbody>
    ${d.filas.sort((a, b) => b.real - a.real).map(x => `<tr class="${x.exceso > 0 ? "alto" : ""}"><td>${esc(x.nom)}</td><td class="n">${plata(x.real)}</td><td class="n">${P(x.pct)}</td><td class="n">${P(x.sano)}</td><td class="n"><b>${plata(x.sugerido)}</b></td></tr>`).join("")}</tbody></table>` : "";
  const demas = d.filas.filter(x => x.exceso > 0).sort((a, b) => b.exceso - a.exceso);
  const enDemas = d.ing ? `<h3 class="hb-h">En qué gastas de más</h3>${demas.length ? `<ul class="hb-l">${demas.map(x => `<li><b>${esc(x.nom)}</b>: ${plata(x.exceso)} de más al mes (${plata(x.exceso * 12)} al año).</li>`).join("")}</ul>` : `<p>Ningún bolsillo pasa de lo sano. ¡Bien!</p>`}` : "";
  // Plan de 4 semanas para los (hasta) tres bolsillos que más se pasan
  const sem = v => Math.round(v / 4.33 / 100) * 100, red = v => Math.round(v / 100) * 100;
  const plan = demas.slice(0, 3).map(x => { const meta = Math.max(x.sano * d.ing, x.real * 0.75);
    return `<div class="hb-plan"><h4>${esc(x.nom)}</h4><ol>
      <li><b>Semana 1 · Observa:</b> anota cada gasto de ${esc(x.nom.toLowerCase())} sin cambiar nada (unos ${plata(sem(x.real))} por semana).</li>
      <li><b>Semana 2 · Baja 10 %:</b> no pases de ${plata(red(sem(x.real) * 0.9))}.</li>
      <li><b>Semana 3 · Baja 20 %:</b> no pases de ${plata(red(sem(x.real) * 0.8))}.</li>
      <li><b>Semana 4 · Fija tu tope:</b> ${plata(sem(meta))} por semana, ${plata(red(meta))} al mes.</li></ol></div>`; }).join("");
  const faltaConstruir = Math.max(0, 0.2 - d.construye) * d.ing;
  const habitos = `<h3 class="hb-h">Hábitos que te sostienen</h3><ul class="hb-l">
    <li><b>Págate primero:</b> el día que recibes tu ingreso aparta ${plata(red(Math.max(d.ing * 0.2, d.ing * d.construye)))} para ahorro e inversión.</li>
    <li><b>Regla de las 72 horas:</b> espera tres días antes de cualquier compra que no sea esencial.</li>
    <li><b>Revisión del domingo:</b> 10 minutos para mirar tu montaña y ajustar los topes de la semana.</li>
    <li>${d.anuales.length ? `<b>Gastos del año:</b> aparta ${plata(d.reserva)} al mes en la Reserva del año.` : `<b>Gastos del año:</b> registra el SOAT, la matrícula o el predial para que no te tomen por sorpresa.`}</li></ul>`;
  const k = [];
  if (d.ing && d.real > d.ing) k.push(`Tu vida cuesta ${plata(d.real - d.ing)} más de lo que entra cada mes. Empieza por la mochila amarilla y por un fijo que puedas negociar.`);
  if (d.ing && d.verde / d.ing > 0.5) k.push(`Lo esencial se lleva el ${P(d.verde / d.ing)} (sano: hasta 50 %). Renegocia un fijo: arriendo, plan de celular o una deuda.`);
  if (d.ing && d.amarilla / d.ing > 0.3) k.push(`Lo variable se lleva el ${P(d.amarilla / d.ing)} (sano: hasta 30 %). Pon topes a Diversión, Compras y Gastos hormiga.`);
  if (d.ing && d.construye < 0.2) k.push(`Construyes el ${P(d.construye)} de lo que entra (meta: 20 %). Aparta ${plata(red(faltaConstruir))} más cada mes.`);
  if (d.basico && mesesFondo < 3) k.push(`Llena tu fondo de emergencia: te faltan ${plata(3 * d.basico - d.fondo)} para cubrir 3 meses de lo esencial.`);
  if (d.ing && d.deudas / d.ing > 0.3) k.push(`Las deudas se llevan el ${P(d.deudas / d.ing)} (sano: hasta 30 %). Revisa tu plan en Salir de deudas.`);
  if (!d.conTopes) k.push("Ponle tope a cada bolsillo de gastos: así sabes si te alcanza antes de gastar.");
  if (!k.length) k.push("Vas muy bien: mantén tus topes y sube tu inversión poco a poco.");
  const consejos = `<h3 class="hb-h">Consejos para ti</h3><ul class="hb-l">${k.map(x => `<li>${x}</li>`).join("")}</ul>`;
  return costo + consejos + division + enDemas + (plan ? `<h3 class="hb-h">Plan de 4 semanas para ajustar tus hábitos</h3><div class="hb-planes">${plan}</div>` : "") + habitos;
};
window.cssHabitosInforme = `.hb-h{font:600 15px "Roboto Serif",Georgia,serif;color:#1D4535;margin:18px 0 8px;break-after:avoid}
  .hb-kpis{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.hb-kpis div{border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px;display:grid;gap:2px}
  .hb-kpis span{font-size:11.5px;color:#5A666B}.hb-kpis b{font:600 16px Roboto,sans-serif;font-variant-numeric:tabular-nums}.hb-kpis small{font-size:11.5px;color:#5A666B}
  .hb-kpis .real{background:#F3EDE0;border-color:#C9AE84}.hb-nota{margin:8px 0;color:#3A4448}
  .hb-t{width:100%;border-collapse:collapse;font-size:12.5px}.hb-t th{text-align:left;font-weight:600;color:#5A666B;border-bottom:1px solid #DCE2E4;padding:5px 6px}
  .hb-t td{padding:5px 6px;border-bottom:1px solid #EEF1F2}.hb-t .n{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}.hb-t tr.alto td{color:#B3261E}
  .hb-l{margin:0;padding-left:20px;display:grid;gap:5px}.hb-planes{display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px}
  .hb-plan{break-inside:avoid;border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px}.hb-plan h4{margin:0 0 4px;font:600 14px "Roboto Serif",Georgia,serif}.hb-plan ol{margin:0;padding-left:18px;display:grid;gap:4px;font-size:12.5px}
  @media (max-width:640px){.hb-kpis{grid-template-columns:1fr 1fr}}`;
