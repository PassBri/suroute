"use strict";
/* ======================================================================
 * Salir de deudas: las gráficas (igual que Android, DeudasGraficas.kt, e iPhone, DeudasGraficasVista.swift).
 * - Tu salida: una dona con lo que debes de cada deuda y cuatro cifras (ya pagaste, libre en, pagas al mes, te ahorras).
 * - Así baja tu deuda: cada deuda apilada con su color, mes a mes, frente a pagar solo los mínimos (punteada).
 *   Al pasar el dedo o el puntero se ve cuánto debes de cada una ese mes.
 * - Lo que tus deudas le hacen a tu salud financiera: cada indicador hoy y libre de deudas, en barras.
 * El color de cada deuda sigue a la deuda (su lugar en tu lista), nunca a su orden de pago.
 * ====================================================================== */
const N_COLORES_DEUDA = 6;
function colorDeuda(id) { const i = deudasDatos().lista.findIndex(x => x.id === id); return `var(--dd-${(i < 0 ? 0 : i) % N_COLORES_DEUDA})`; }
window.colorDeuda = colorDeuda;
const mesCortoDg = k => { const d = new Date(); d.setDate(1); d.setMonth(d.getMonth() + k); return `${MES_C[d.getMonth()]} ${String(d.getFullYear()).slice(2)}`; };

/** La dona: un arco por deuda, con un hueco de papel entre arcos. */
function donaDeudas(vivas, total) {
  const R = 52, C = 2 * Math.PI * R, gap = vivas.length > 1 ? 3 : 0; let ac = 0;
  const arcos = vivas.map(x => { const f = x.actual / total, largo = Math.max(0, f * C - gap), o = -ac; ac += f * C;
    return `<circle r="${R}" cx="64" cy="64" style="stroke:${colorDeuda(x.id)};stroke-dasharray:${largo.toFixed(2)} ${C.toFixed(2)};stroke-dashoffset:${o.toFixed(2)}"><title>${esc(x.nombre)}: ${plata(x.actual)}</title></circle>`; }).join("");
  return `<svg viewBox="0 0 128 128" class="dh-anillo" aria-hidden="true"><circle r="${R}" cx="64" cy="64" class="pista"/><g transform="rotate(-90 64 64)">${arcos}</g></svg>`;
}

window.heroDeudas = function (lista, plan, base, fechaFin, duracion) {
  const vivas = lista.filter(x => x.actual > 0).sort((a, b) => b.actual - a.actual), total = vivas.reduce((a, x) => a + x.actual, 0), pagado = lista.reduce((a, x) => a + x.pagado, 0);
  const camino = pagado + total ? pagado / (pagado + total) : 0;
  const alMes = vivas.reduce((a, x) => a + (plan.pago1?.[x.id] || 0), 0), minimos = vivas.reduce((a, x) => a + (Number(x.minimo) || 0), 0);
  const ahorro = plan.meses && base.meses ? Math.max(0, base.interes - plan.interes) : null;
  const tile = (ic_, t, v, sub, extra = "") => `<div class="dh-kpi"><span class="dh-kpi-t">${ic(ic_)}${t}</span><b>${v}</b>${extra}<small>${sub}</small></div>`;
  if (!total) return hoja(`<div class="dh-libre">${ic("check", "i grande")}<div><h3>¡Estás libre de deudas!</h3><p class="suave">Pagaste ${plata(pagado)}. Lo que pagabas cada mes ahora puede ir a tu ahorro y a tus metas.</p></div></div>`);
  return `<section class="hoja dh" aria-label="Tu salida de deudas">
    <div class="dh-izq">
      <div class="dh-dona">${donaDeudas(vivas, total)}<div class="dh-centro"><span>Debes hoy</span><b>${plataCorta(total)}</b><small>${vivas.length} ${vivas.length === 1 ? "deuda" : "deudas"}</small></div></div>
      <ul class="dh-ley">${vivas.map(x => `<li><i style="background:${colorDeuda(x.id)}"></i><span>${esc(x.nombre)}</span><b>${plata(x.actual)}</b><small>${Math.round(x.actual / total * 100)} %</small></li>`).join("")}</ul>
    </div>
    <div class="dh-kpis">
      ${tile("check", "Ya pagaste", plata(pagado), `${Math.round(camino * 100)} % del camino recorrido`, `<span class="dh-barra" role="progressbar" aria-valuenow="${Math.round(camino * 100)}" aria-valuemin="0" aria-valuemax="100"><i style="width:${Math.max(camino ? 2 : 0, camino * 100)}%"></i></span>`)}
      ${tile("bandera", "Libre de deudas", plan.meses ? fechaFin(plan.meses) : "Sin fecha", plan.meses ? `en ${duracion(plan.meses)}` : "Con estos pagos la deuda no baja")}
      ${tile("plata", "Pagas al mes", plata(Math.round(alMes)), alMes - minimos > 0.5 ? `mínimos ${plataCorta(minimos)} + extra ${plataCorta(alMes - minimos)}` : "solo los mínimos")}
      ${tile("crecer", "Te ahorras", ahorro != null ? plata(Math.round(ahorro)) : "—", ahorro != null ? `en intereses y ${duracion(base.meses - plan.meses)} antes que con solo mínimos` : "Pagando solo mínimos la deuda no se acaba")}
    </div></section>`;
};

/** Cada indicador hoy (con deudas) y libre de deudas, en dos barras. */
window.saludBarrasDeudas = function (hoyS, sinS) {
  const pct = v => v == null || !Number.isFinite(v) ? null : v;
  const filas = [
    ["Deuda ÷ ingreso (cuotas)", pct(hoyS.dti), pct(sinS.dti) ?? 0, v => Math.round(v * 100) + " %", "Lo sano: menos de 30 %"],
    ["Índice de endeudamiento", pct(hoyS.endeuda), pct(sinS.endeuda) ?? 0, v => Math.round(v * 100) + " %", Number.isFinite(hoyS.endeuda) ? "Lo que debes frente a lo que tienes" : "Anota tus activos en Patrimonio"],
    ["Cuotas de deuda al mes", hoyS.deudaMes, 0, v => plata(Math.round(v)), ""],
    ["Patrimonio neto", hoyS.neto, sinS.neto, v => plata(Math.round(v)), ""],
  ];
  return `<div class="sb">${filas.map(([t, a, b, f, nota]) => { const m = Math.max(Math.abs(a ?? 0), Math.abs(b ?? 0), 1e-9);
    const barra = (v, cl, et) => `<div class="sb-fila ${cl}${v != null && v < 0 ? " neg" : ""}"><span>${et}</span><span class="sb-pista"><i style="width:${v == null ? 0 : Math.max(v ? 1.5 : 0, Math.abs(v) / m * 100)}%"></i></span><b>${v == null ? "—" : f(v)}</b></div>`;
    return `<div class="sb-ind"><div class="sb-t">${t}${nota ? `<small>${nota}</small>` : ""}</div>${barra(a, "hoy", "Hoy")}${barra(b, "libre", "Libre")}</div>`; }).join("")}</div>`;
};

/** Pasos bonitos para el eje: 1, 2, 2,5 o 5 por potencia de 10. */
function pasoEje(max, n = 4) { const p = Math.pow(10, Math.floor(Math.log10(max / n))), r = max / n / p; return (r <= 1 ? 1 : r <= 2 ? 2 : r <= 2.5 ? 2.5 : r <= 5 ? 5 : 10) * p; }

window.graficaDeudasApilada = function (plan, base, vivas) {
  const nP = plan.serie.length, n = Math.max(nP, Math.min(base.serie.length, nP * 2.2 | 0, 120));
  const maxV = Math.max(...plan.serie, ...base.serie.slice(0, n), 1), paso = pasoEje(maxV), alto = Math.ceil(maxV / paso) * paso;
  const W = 720, H = 280, L = 58, R = 12, T = 14, B = 30, x = k => L + k / Math.max(1, n - 1) * (W - L - R), y = v => T + (1 - v / alto) * (H - T - B);
  // Abajo la que más tarda; arriba la primera que se paga (la capa de arriba es la que se va primero)
  const capas = vivas.slice().sort((a, b) => (plan.fin[b.id] || 1e9) - (plan.fin[a.id] || 1e9));
  const acum = Array.from({ length: nP }, () => 0), bandas = capas.map(d => { const s = plan.serieDe?.[d.id] || [];
    const abajo = acum.slice(), arriba = acum.map((v, k) => v + (s[k] || 0)); arriba.forEach((v, k) => { acum[k] = v; }); return { d, abajo, arriba }; });
  const pathBanda = ({ abajo, arriba }) => arriba.map((v, k) => `${k ? "L" : "M"}${x(k).toFixed(1)} ${y(v).toFixed(1)}`).join("") + abajo.map((v, k) => [k, v]).reverse().map(([k, v]) => `L${x(k).toFixed(1)} ${y(v).toFixed(1)}`).join("") + "Z";
  const lineaBase = base.serie.slice(0, n).map((v, k) => `${k ? "L" : "M"}${x(k).toFixed(1)} ${y(v).toFixed(1)}`).join("");
  const rejilla = Array.from({ length: Math.round(alto / paso) + 1 }, (_, i) => i * paso).map(v => `<line class="rej" x1="${L}" x2="${W - R}" y1="${y(v).toFixed(1)}" y2="${y(v).toFixed(1)}"/><text class="ey" x="${L - 8}" y="${(y(v) + 4).toFixed(1)}" text-anchor="end">${v ? plataCorta(v) : "0"}</text>`).join("");
  // Marcas del eje x: cada enero si el plan pasa de 18 meses; si no, cada 3 meses
  const hoyM = new Date().getMonth(), marcas = [];
  for (let k = 0; k < n; k++) { const m = (hoyM + k) % 12; if (k === 0 || (n > 18 ? m === 0 : k % 3 === 0)) marcas.push(k); }
  const ex = marcas.filter((k, i) => !i || x(k) - x(marcas[i - 1]) > 34).map(k => `<text class="ex" x="${x(k).toFixed(1)}" y="${H - 10}" text-anchor="${k ? "middle" : "start"}">${k === 0 ? "Hoy" : n > 18 ? String(new Date(new Date().getFullYear(), hoyM + k, 1).getFullYear()) : mesCortoDg(k)}</text>`).join("");
  const hitos = capas.filter(d => plan.fin[d.id]).map(d => { const k = plan.fin[d.id];
    return `<g class="dg-hito"><line x1="${x(k).toFixed(1)}" x2="${x(k).toFixed(1)}" y1="${y(plan.serie[k] || 0).toFixed(1)}" y2="${H - B}"/><circle cx="${x(k).toFixed(1)}" cy="${y(plan.serie[k] || 0).toFixed(1)}" r="5" style="fill:${colorDeuda(d.id)}"/><title>${esc(d.nombre)}: pagada en ${mesesDespues(k)}</title></g>`; }).join("");
  const datos = { n, nP, L, R, W, hoyM, deudas: capas.map(d => ({ id: d.id, n: d.nombre, c: colorDeuda(d.id), s: (plan.serieDe?.[d.id] || []).map(Math.round) })), base: base.serie.slice(0, n).map(Math.round) };
  return `<figure class="dg2" data-dg='${esc(JSON.stringify(datos))}'>
    <figcaption class="dg2-cab"><b>Así baja tu deuda</b><span>${plan.meses ? `De ${plata(Math.round(plan.serie[0]))} a cero en ${mesesDespues(plan.meses)}` : ""}</span></figcaption>
    <div class="dg2-lienzo"><svg viewBox="0 0 ${W} ${H}" role="img" aria-label="Tu deuda baja de ${plata(Math.round(plan.serie[0]))} a cero en ${plan.meses || "—"} meses; con solo mínimos tardarías ${base.meses || "más de 50 años"}">
      ${rejilla}${bandas.map(b => `<path class="banda" d="${pathBanda(b)}" style="fill:${colorDeuda(b.d.id)}"><title>${esc(b.d.nombre)}</title></path>`).join("")}
      <path class="dg-base" d="${lineaBase}"/>${hitos}<line class="eje" x1="${L}" x2="${W - R}" y1="${H - B}" y2="${H - B}"/>${ex}
      <line class="dg-cursor" x1="0" x2="0" y1="${T}" y2="${H - B}" style="opacity:0"/><rect class="dg-toque" x="${L}" y="${T}" width="${W - L - R}" height="${H - T - B}"/></svg>
      <div class="dg2-tip" role="status" hidden></div></div>
    <ul class="dg2-ley">${capas.map(d => `<li><i style="background:${colorDeuda(d.id)}"></i>${esc(d.nombre)}${plan.fin[d.id] ? `<small>${mesCortoDg(plan.fin[d.id])}</small>` : ""}</li>`).join("")}<li class="b"><i></i>Solo mínimos</li></ul></figure>`;
};

/* El cursor: al mover el puntero o el dedo sobre la gráfica, el mes y lo que debes de cada deuda ese mes */
(() => {
  const mover = e => {
    const svg = e.target.closest?.(".dg2 svg"); if (!svg) return;
    const fig = svg.closest(".dg2"), d = JSON.parse(fig.dataset.dg), r = svg.getBoundingClientRect(), esc_ = r.width / d.W;
    const k = Math.max(0, Math.min(d.n - 1, Math.round(((e.clientX - r.left) / esc_ - d.L) / (d.W - d.L - d.R) * (d.n - 1))));
    const xx = d.L + k / Math.max(1, d.n - 1) * (d.W - d.L - d.R), cur = svg.querySelector(".dg-cursor");
    cur.setAttribute("x1", xx); cur.setAttribute("x2", xx); cur.style.opacity = 1;
    const filas = d.deudas.map(y => [y, y.s[k] || 0]).filter(([, v]) => v > 0), tot = filas.reduce((a, [, v]) => a + v, 0);
    const tip = fig.querySelector(".dg2-tip"), f = new Date(); f.setDate(1); f.setMonth(f.getMonth() + k);
    tip.innerHTML = `<b>${k ? `${MESES[f.getMonth()]} ${f.getFullYear()}` : "Hoy"}</b>${k < d.nP ? (filas.length ? filas.map(([y, v]) => `<span><i style="background:${y.c}"></i>${esc(y.n)}<em>${plata(v)}</em></span>`).join("") + `<span class="t">Debes<em>${plata(tot)}</em></span>` : `<span class="t">Libre de deudas</span>`) : `<span class="t">Libre de deudas</span>`}${d.base[k] != null ? `<span class="b">Solo mínimos<em>${plata(d.base[k])}</em></span>` : ""}`;
    tip.hidden = false; const px = xx * esc_, ancho = tip.offsetWidth;
    tip.style.left = Math.max(0, Math.min(r.width - ancho, px > r.width / 2 ? px - ancho - 12 : px + 12)) + "px";
  };
  const salir = e => { const fig = e.target.closest?.(".dg2"); if (!fig) return; fig.querySelector(".dg2-tip").hidden = true; fig.querySelector(".dg-cursor").style.opacity = 0; };
  document.addEventListener("pointermove", mover, { passive: true });
  document.addEventListener("pointerdown", mover, { passive: true });
  document.addEventListener("pointerout", e => { if (e.target.classList?.contains("dg-toque")) salir(e); }, { passive: true });
})();
