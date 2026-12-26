"use strict";
/* ======================================================================
 * El camino de 66 días (igual que Android, Habito66.kt, e iPhone, Habito66.swift).
 * Base: Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W. y Wardle, J. (2010). How are habits formed: Modelling habit
 * formation in the real world. European Journal of Social Psychology, 40(6), 998–1009. En su estudio con 96 personas, una
 * conducta diaria tardó en promedio (mediana) 66 días en volverse automática, entre 18 y 254 según la persona y el hábito;
 * fallar un día no cambió el resultado. Por eso aquí se cuentan los días cumplidos, sin rachas que se rompan.
 * Dos usos, todo por reglas fijas (sin IA):
 *   · Vida saludable: cada uno de los seis hábitos lleva su camino de 66 días.
 *   · El frasco (Metas financieras): un ahorro diario pequeño y fijo; 66 días echando la moneda vuelven el ahorro costumbre.
 * ====================================================================== */
const H66 = 66;
/** Las cuatro etapas del camino: [desde el día, nombre, lo que pasa] */
const ETAPAS66 = [[0, "Sendero", "Cada día lo decides tú: aquí la disciplina pesa más que las ganas."], [21, "Ladera", "Ya cuesta menos: tu cabeza empieza a esperarlo."],
  [44, "Cresta", "Casi sale solo: no sueltes ahora."], [66, "Cumbre", "Ya es parte de ti: lo haces sin pensarlo."]];
const LALLY_REF = "Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W. y Wardle, J. (2010). How are habits formed: Modelling habit formation in the real world. European Journal of Social Psychology, 40(6), 998–1009.";
const LALLY_TXT = "Según Phillippa Lally y su equipo (University College London), una conducta diaria tarda en promedio 66 días en volverse automática: a unas personas les tomó 18 días y a otras 254. Fallar un día no borró el avance. Por eso aquí cuentan los días cumplidos, no las rachas.";

/** El avance de un hábito: días cumplidos (sin importar si fueron seguidos), etapa y lo que falta */
function camino66(diasCumplidos) {
  const dias = [...new Set(diasCumplidos)].sort(), n = dias.length, e = ETAPAS66.reduce((a, x, i) => n >= x[0] ? i : a, 0);
  return { n, etapa: e, falta: Math.max(0, H66 - n), desde: dias[0] || null, pct: Math.min(1, n / H66) };
}
window.camino66 = camino66;
/** La barra del camino, con las marcas de las etapas */
function barra66(c, color = "var(--ok)") {
  return `<span class="c66-barra" style="--c66:${color}" role="progressbar" aria-valuemin="0" aria-valuemax="${H66}" aria-valuenow="${Math.min(c.n, H66)}" aria-label="${c.n} de ${H66} días">
    <i style="width:${c.pct * 100}%"></i>${[21, 44].map(d => `<em style="left:${d / H66 * 100}%" class="${c.n >= d ? "ok" : ""}"></em>`).join("")}</span>`;
}
const nota66 = () => `<p class="c66-ref"><b>¿Por qué 66 días?</b> ${LALLY_TXT}<br><span>${LALLY_REF}</span></p>`;

/* ---------- 1. Vida saludable: el camino de cada hábito ---------- */
/** Los días en que cada hábito se cumplió del todo (último año) */
function diasCumplidosBien() {
  const r = Object.fromEntries(SALUD_PILARES.map(([k]) => [k, []]));
  for (const f of diasAtras(366)) { const p = pilaresDia(f); for (const k in r) if (p[k] != null && p[k] >= .99) r[k].push(f); }
  return r;
}
window.camino66Bien = function () {
  const d = diasCumplidosBien();
  return hoja(`<h3 style="margin:0">Tu camino de 66 días</h3><p class="suave" style="margin:4px 0 12px">Cada día que cumples un hábito es un paso. No tienen que ser seguidos: un día flojo no te devuelve al inicio.</p>
    <div class="c66-lista">${SALUD_PILARES.map(([k, n]) => { const c = camino66(d[k]), et = ETAPAS66[c.etapa];
      return `<div class="c66-fila"><span class="c66-nom">${n}</span>${barra66(c)}<span class="c66-dato"><b>${Math.min(c.n, H66)} de ${H66}</b><small class="c66-et e${c.etapa}">${et[1]}</small></span></div>`; }).join("")}</div>
    <div class="c66-etapas">${ETAPAS66.map(([d, n, t], i) => `<div><b class="c66-et e${i}">${n}</b><small>${i === 3 ? "Día 66" : `Día ${d || 1} a ${ETAPAS66[i + 1][0] - 1}`}</small><span>${t}</span></div>`).join("")}</div>
    ${nota66()}`);
};

/* ---------- 2. El frasco: reto de 66 días de ahorro diario ---------- */
const FRASCO_META = "frasco66";
const FRASCO_MONTOS = [1000, 2000, 5000, 10000, 20000];
function frascoCfg() { try { return JSON.parse(respuesta("fin#frasco") || "{}") || {}; } catch { return {}; } }
/** Los días con moneda y lo que hay en el frasco (lo anotado como ahorro con la marca del frasco) */
function frascoDatos() {
  const hoyI = iso(hoyFecha()), dias = [], porDia = {};
  for (const f of diasConMovs()) { if (f > hoyI) continue; const m = movsDe(f).filter(x => x.meta === FRASCO_META && x.t === "aho").reduce((a, x) => a + (Number(x.m) || 0), 0); if (m > 0) { dias.push(f); porDia[f] = m; } }
  return { ...camino66(dias), total: Object.values(porDia).reduce((a, v) => a + v, 0), hoy: !!porDia[hoyI], ultimos: diasAtras(14).reverse().map(f => [f, !!porDia[f]]) };
}
window.frascoDatos = frascoDatos;
/** El frasco dibujado: se llena con los días cumplidos */
function frascoSvg(pct) {
  const h = Math.round(92 * Math.min(1, pct)), y = 112 - h;
  return `<svg viewBox="0 0 100 124" class="fr-svg" aria-hidden="true"><defs><clipPath id="frClip"><path d="M18 34 Q18 26 26 26 H74 Q82 26 82 34 V110 Q82 118 74 118 H26 Q18 118 18 110 Z"/></clipPath></defs>
    <rect x="30" y="8" width="40" height="14" rx="4" class="fr-tapa"/><path d="M18 34 Q18 26 26 26 H74 Q82 26 82 34 V110 Q82 118 74 118 H26 Q18 118 18 110 Z" class="fr-vidrio"/>
    <g clip-path="url(#frClip)"><rect x="10" y="${y}" width="80" height="${h + 8}" class="fr-oro"/>${h > 6 ? Array.from({ length: Math.min(9, Math.ceil(h / 12)) }, (_, i) => `<ellipse cx="${30 + (i * 17) % 42}" cy="${116 - i * 10}" rx="9" ry="3.4" class="fr-moneda"/>`).join("") : ""}</g>
    <path d="M26 40 V100" class="fr-brillo"/></svg>`;
}
window.frascoHtml = function () {
  const c = frascoCfg(), d = frascoDatos(), monto = Number(c.m) || 0, et = ETAPAS66[d.etapa];
  if (!monto && !d.n) return hoja(`<div class="fr"><div class="fr-dib">${frascoSvg(0)}</div><div class="fr-txt"><h3 style="margin:0">El frasco: 66 días de ahorro</h3>
      <p class="suave" style="margin:4px 0 10px">Una moneda pequeña cada día. No se trata del monto: se trata de que ahorrar se vuelva costumbre. En 66 días ya no tendrás que pensarlo.</p>
      <p style="margin:0 0 8px;font-size:13.5px"><b>¿Cuánto vas a echar cada día?</b></p>
      <div class="chips">${FRASCO_MONTOS.map(v => `<button class="chip" data-acc="frascoMonto" data-arg="${v}">${plata(v)}</button>`).join("")}</div></div></div>${nota66()}`);
  return hoja(`<div class="fr"><div class="fr-dib">${frascoSvg(d.pct)}<b>${Math.min(d.n, H66)}<small>de ${H66}</small></b></div><div class="fr-txt">
      <div class="cab-lista-btn"><h3 style="margin:0">El frasco: 66 días de ahorro</h3><span class="c66-et e${d.etapa}">${et[1]}</span></div>
      <p class="suave" style="margin:4px 0 8px">${d.n >= H66 ? `¡Lo lograste! Ahorrar ya es parte de ti. Tienes ${plata(d.total)} en el frasco: llévalo a una meta y sigue con una moneda más grande.` : `${et[2]} Te faltan ${d.falta} ${d.falta === 1 ? "día" : "días"}.`}</p>
      ${barra66(d, "var(--oro)")}
      <div class="fr-cifras"><span><b>${plata(d.total)}</b><small>en el frasco</small></span><span><b>${plata(monto)}</b><small>cada día</small></span><span><b>${plata(monto * Math.max(0, H66 - d.n) + d.total)}</b><small>al día 66</small></span></div>
      <div class="fr-dias" aria-label="Los últimos 14 días">${d.ultimos.map(([f, si]) => `<i class="${si ? "si" : ""}" title="${Number(f.slice(8))} ${MES_C[Number(f.slice(5, 7)) - 1]}${si ? " · moneda" : ""}"></i>`).join("")}</div>
      <div class="botones">${d.hoy ? `<span class="fr-ok">${ic("check")} Hoy ya echaste tu moneda</span>` : `<button class="btn lleno" data-acc="frascoEchar">${ic("alcancia")} Echar la moneda de hoy · ${plata(monto)}</button>`}
        <details class="fr-mas"><summary>Cambiar la moneda</summary><div class="chips">${FRASCO_MONTOS.map(v => `<button class="chip" aria-pressed="${v === monto}" data-acc="frascoMonto" data-arg="${v}">${plata(v)}</button>`).join("")}</div></details></div>
    </div></div>${nota66()}`);
};
Object.assign(ACC, {
  frascoMonto(_, v) { const c = frascoCfg(); c.m = Number(v); if (!c.inicio) c.inicio = iso(hoyFecha()); responder(ASC.WB, "fin#frasco", JSON.stringify(c)); toast(`Tu moneda diaria: ${plata(Number(v))}`); pintarDetalle(); },
  frascoEchar() {
    const c = frascoCfg(), m = Number(c.m) || 0, f = iso(hoyFecha()); if (!m) return;
    guardarMovs(f, [...movsGuardados(f), { id: "m" + nuevoId(), t: "aho", m, c: "otro", n: "El frasco · 66 días", meta: FRASCO_META }]);
    const d = frascoDatos(); toast(d.n >= H66 ? "¡Día 66! Ahorrar ya es parte de ti" : d.n === 21 || d.n === 44 ? `¡Llegaste a la ${ETAPAS66[d.etapa][1].toLowerCase()}! Día ${d.n} de 66` : `Moneda en el frasco · día ${d.n} de 66`);
    pintarDetalle(); if (typeof pintarLista === "function") pintarLista();
  },
});
