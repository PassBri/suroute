"use strict";
/* ======================================================================
 * Mis frases: una bitácora con estilo de mapa de orientación (igual en Android y iPhone).
 * - Dos colecciones de 365 frases: «Del camino» (los libros de Ruta a la Cima) y «Financieras»
 *   (la serie Ascenso financiero, assets/frases-fin).
 * - Sin candados: la frase del camino se lee abriendo su sobre; la financiera, lanzando la moneda.
 *   Cualquier día hasta hoy se puede abrir; los días por venir esperan su fecha.
 * - Cada mes es un recorrido de orientación: la salida (triángulo), un punto de control por día
 *   (relleno si ya se abrió) y la meta (doble círculo) el último día.
 * Abiertas: las del camino en Store «frases» (como siempre); las financieras en la respuesta
 * «frasefin#<año>» (días 0–364 separados por coma), así viajan igual que en las apps.
 * ====================================================================== */
/** La moneda de SuRoute: oro viejo con canto estriado, una corona de puntos y la cordillera con su sendero
 *  que sube a la cumbre, donde ondea la bandera burdeos (igual en Android y iPhone). */
const monedaSvg = () => `<svg viewBox="0 0 100 100" aria-hidden="true">
  <defs><radialGradient id="mnO" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#F6E3B4"/><stop offset=".55" stop-color="#D2A24A"/><stop offset="1" stop-color="#8F6A27"/></radialGradient>
    <radialGradient id="mnC" cx=".4" cy=".32" r=".75"><stop offset="0" stop-color="#EBCB86"/><stop offset=".7" stop-color="#C08F38"/><stop offset="1" stop-color="#A27629"/></radialGradient>
    <linearGradient id="mnM" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F3DDA6"/><stop offset=".45" stop-color="#B98632"/><stop offset="1" stop-color="#7A5719"/></linearGradient></defs>
  <circle cx="50" cy="50" r="49" fill="url(#mnO)"/>
  <circle cx="50" cy="50" r="46.4" fill="none" stroke="#7A5719" stroke-opacity=".55" stroke-width="3" stroke-dasharray=".9 1.5"/>
  <circle cx="50" cy="50" r="42" fill="url(#mnC)" stroke="#FFF3D1" stroke-opacity=".55" stroke-width=".8"/>
  <circle cx="50" cy="50" r="42.8" fill="none" stroke="#6E4E16" stroke-opacity=".45" stroke-width=".8"/>
  <circle cx="50" cy="50" r="37.5" fill="none" stroke="#7A5719" stroke-opacity=".6" stroke-width="1.6" stroke-linecap="round" stroke-dasharray="0 4.2"/>
  <path d="M20 68 L36 47 L43 54 L55 33 L80 68 Z" fill="#6E4E16" opacity=".35" transform="translate(.8 1.2)"/>
  <path d="M20 68 L36 47 L43 54 L55 33 L80 68 Z" fill="url(#mnM)"/>
  <path d="M55 33 L49.5 42.5 L53 41 L55 44 L57.5 40.5 L61 43 Z" fill="#FFF3D1" opacity=".75"/>
  <path d="M30 66 Q42 63 40 58 T50 51 T54 41" fill="none" stroke="#FFF3D1" stroke-opacity=".8" stroke-width="1.3" stroke-linecap="round" stroke-dasharray="1.6 2.2"/>
  <path d="M55 33 V21.5" stroke="#5A3F12" stroke-width="1.3" stroke-linecap="round"/>
  <path d="M55.6 21.6 L64.5 24.6 L55.6 27.8 Z" fill="#8A2E1D"/>
  <path d="M20 68 H80" stroke="#6E4E16" stroke-opacity=".5" stroke-width=".9"/>
  <text x="50" y="79.5" text-anchor="middle" font-family="Roboto Serif, Georgia, serif" font-size="11" font-weight="700" fill="#5A3F12">$</text>
  <ellipse cx="38" cy="26" rx="16" ry="7" fill="#fff" opacity=".1" transform="rotate(-28 38 26)"/>
</svg>`;
window.monedaSvg = monedaSvg;
const FF365 = { lista: null, cargando: false };
async function cargarFrasesFin() {
  if (FF365.lista || FF365.cargando) return; FF365.cargando = true;
  try { FF365.lista = await Contenido.json("frases-fin/es.json"); } catch { FF365.lista = []; }
  FF365.cargando = false; pintarLista(); pintarDetalle();
}
const abiertasFin = anio => new Set((respuesta("frasefin#" + anio) || "").split(",").map(Number).filter(n => Number.isInteger(n) && n >= 0 && n <= 364));
const tipoFrase = () => estado.fraseTipo === "fin" ? "fin" : "ruta";
const abiertasDe = (tipo, anio) => tipo === "fin" ? abiertasFin(anio) : abiertas(anio);
const fraseDe = (tipo, d) => (tipo === "fin" ? FF365.lista : Contenido.frases)?.[fraseIndice(d)];
function abrirFraseDia(tipo, d) {
  const anio = d.getFullYear(), i = fraseIndice(d);
  if (tipo === "fin") responder("frases", "frasefin#" + anio, [...abiertasFin(anio), i].sort((x, y) => x - y).join(","));
  else Store.guardar("frases", { dias: [...new Set([...abiertas(anio), i])].sort((x, y) => x - y) }, String(anio));
}

/* ----------------------------------------------------------------------
 * Un mapa del mundo por mes (assets/mapas-mundo/mapas.json, el mismo de Android y el iPhone): cada mes se sube una
 * montaña distinta, del Aconcagua al Ritacuba Blanco. El recorrido serpentea desde abajo y la meta (el último día)
 * queda en la cumbre. Son mapas de orientación inspirados en cada montaña, no cartografía real.
 * ---------------------------------------------------------------------- */
const MM = { lista: null, cargando: false, cache: {} };
async function cargarMapasMundo() {
  if (MM.lista || MM.cargando) return; MM.cargando = true;
  try { MM.lista = (await Contenido.json("mapas-mundo/mapas.json")).mapas; } catch { MM.lista = []; }
  MM.cargando = false; pintarLista(); pintarDetalle();
}
const mapaDelMes = mes => MM.lista?.[mes] || null;
/** El fondo (papel, campo abierto, vegetación, agua, glaciares y curvas de nivel) y la forma del sendero de un mapa. */
function mapaMundo(mes) {
  if (MM.cache[mes]) return MM.cache[mes];
  const m = mapaDelMes(mes); if (!m) return null;
  const W = 1200, H = 800, P = 10, i = mes, f1 = n => Math.round(n * 10) / 10;
  const altura = (x, y) => { let h = 0; for (const [cx, cy, a, s] of m.cerros) h += a * Math.exp(-((x - cx) ** 2 + (y - cy) ** 2) / (2 * s * s));
    return h + .045 * Math.sin(x * .012 + 1.3 + i) * Math.cos(y * .015 + .4 + i * .7) + .03 * Math.sin((x + y) * .02 + 2.1 + i * 1.3) + .02 * Math.cos(x * .031 - y * .011 + i); };
  const cols = W / P + 1, filas = H / P + 1, g = new Float32Array(cols * filas);
  for (let j = 0; j < filas; j++) for (let k = 0; k < cols; k++) g[j * cols + k] = altura(k * P, j * P);
  let normal = "", indice = "";
  for (let k = 1; k <= 22; k++) {
    const lv = .03 + k * .045; let d = "";
    for (let j = 0; j < filas - 1; j++) for (let q = 0; q < cols - 1; q++) {
      const A = g[j * cols + q], B = g[j * cols + q + 1], C = g[(j + 1) * cols + q + 1], D = g[(j + 1) * cols + q];
      const caso = (A > lv ? 8 : 0) | (B > lv ? 4 : 0) | (C > lv ? 2 : 0) | (D > lv ? 1 : 0); if (caso === 0 || caso === 15) continue;
      const x = q * P, y = j * P, t = (u, v) => (lv - u) / (v - u);
      const arr = [x + P * t(A, B), y], der = [x + P, y + P * t(B, C)], abj = [x + P * t(D, C), y + P], izq = [x, y + P * t(A, D)];
      const tr = { 1: [[izq, abj]], 2: [[abj, der]], 3: [[izq, der]], 4: [[arr, der]], 5: [[izq, arr], [abj, der]], 6: [[arr, abj]], 7: [[izq, arr]],
        8: [[izq, arr]], 9: [[arr, abj]], 10: [[izq, abj], [arr, der]], 11: [[arr, der]], 12: [[izq, der]], 13: [[abj, der]], 14: [[izq, abj]] }[caso];
      for (const [u, v] of tr) d += `M${f1(u[0])} ${f1(u[1])}L${f1(v[0])} ${f1(v[1])}`;
    }
    if ((k + 1) % 5 === 0) indice += d; else normal += d;
  }
  const mancha = ([cx, cy, r, f]) => { const pts = [];
    for (let k = 0; k < 28; k++) { const a = k / 28 * Math.PI * 2, rr = r * (1 + .2 * Math.sin(3 * a + f) + .1 * Math.sin(5 * a + f * 2.3)); pts.push([cx + rr * Math.cos(a), cy + rr * .8 * Math.sin(a)]); }
    const md = (p, q) => [(p[0] + q[0]) / 2, (p[1] + q[1]) / 2]; let d = `M${md(pts[27], pts[0]).map(f1).join(" ")}`;
    pts.forEach((p, k) => { const q = md(p, pts[(k + 1) % 28]); d += `Q${f1(p[0])} ${f1(p[1])} ${f1(q[0])} ${f1(q[1])}`; }); return d + "Z"; };
  // El mar a un lado (norte u oeste), con la costa ondulada
  let mar = "";
  if (m.mar) { const [lado, an] = m.mar, pts = [];
    if (lado === "n") { for (let x = 0; x <= W; x += 40) pts.push([x, an + 14 * Math.sin(x * .012 + i)]); mar = `M0 0H${W}` + pts.reverse().map(([x, y]) => `L${x} ${f1(y)}`).join("") + "Z"; }
    else { for (let y = 0; y <= H; y += 40) pts.push([an + 14 * Math.sin(y * .015 + i), y]); mar = `M0 0` + pts.map(([x, y]) => `L${f1(x)} ${y}`).join("") + `L0 ${H}Z`; } }
  const rio = m.rio?.length > 1 ? m.rio.reduce((d, p, k, l) => k === 0 ? `M${p[0]} ${p[1]}` : k === l.length - 1 ? d + `L${p[0]} ${p[1]}` : d + `Q${p[0]} ${p[1]} ${(p[0] + l[k + 1][0]) / 2} ${(p[1] + l[k + 1][1]) / 2}`, "") : "";
  const fondo = `<rect class="om-fondo" width="${W}" height="${H}"/>${m.abierto.map(x => `<path class="om-abierto" d="${mancha(x)}"/>`).join("")}${m.veg.map(x => `<path class="om-veg" d="${mancha(x)}"/>`).join("")}
    ${mar ? `<path class="om-agua om-mar" d="${mar}"/>` : ""}${rio ? `<path class="om-rio" d="${rio}"/>` : ""}${m.agua.map(x => `<path class="om-agua" d="${mancha(x)}"/>`).join("")}
    ${(m.glaciar || []).map(x => `<path class="om-glaciar" d="${mancha(x)}"/>`).join("")}<path class="om-curva" d="${normal}"/><path class="om-curva om-indice" d="${indice}"/>`;
  MM.cache[mes] = { fondo, m };
  return MM.cache[mes];
}
/** El recorrido de orientación del mes (igual en Android y el iPhone): la salida abajo, [n − 2] controles sueltos por el
 *  terreno (separados entre sí) y la meta en la cumbre. El orden une cada control con el más cercano y luego deshace los
 *  cruces (2-opt), así los tramos cambian de dirección y de largo como en un mapa de verdad. Con una semilla fija por mes,
 *  cada día queda siempre en el mismo sitio. Devuelve los puntos y dónde va cada número (al lado del círculo, fuera de las líneas). */
function recorridoMes(mes, n) {
  const clave = mes + ":" + n; MM.rec ??= {}; if (MM.rec[clave]) return MM.rec[clave];
  const m = mapaDelMes(mes); if (!m) return null;
  let sem = (mes + 1) * 7919 + n * 31 >>> 0;
  const azar = () => (sem = (Math.imul(sem, 1664525) + 1013904223) >>> 0) / 4294967296;
  const izq = m.mar?.[0] === "o" ? m.mar[1] + 70 : 90, arr = m.mar?.[0] === "n" ? m.mar[1] + 70 : 90;
  const meta = [m.cerros[0][0], m.cerros[0][1]], salida = [Math.round(160 + azar() * 880), 715];
  const pts = [salida, meta], dist = (p, q) => Math.hypot(p[0] - q[0], p[1] - q[1]);
  let dmin = 150, intentos = 0;
  while (pts.length < n && intentos < 20000) {
    intentos++; const p = [Math.round(izq + azar() * (1110 - izq)), Math.round(arr + azar() * (735 - arr))];
    if (pts.every(q => dist(p, q) >= dmin)) pts.push(p);
    if (intentos % 1500 === 0) dmin *= .92;
  }
  // Orden: del más cercano al más cercano desde la salida, y la meta al final
  const sueltos = pts.slice(2), ruta = [salida];
  while (sueltos.length) { const u = ruta[ruta.length - 1]; let k = 0; sueltos.forEach((q, i) => { if (dist(u, q) < dist(u, sueltos[k])) k = i; }); ruta.push(sueltos.splice(k, 1)[0]); }
  ruta.push(meta);
  // Sin cruces: 2-opt con la salida y la meta fijas
  for (let vuelta = 0, mejoro = true; mejoro && vuelta < 60; vuelta++) {
    mejoro = false;
    for (let i = 1; i < ruta.length - 2; i++) for (let j = i + 1; j < ruta.length - 1; j++)
      if (dist(ruta[i - 1], ruta[i]) + dist(ruta[j], ruta[j + 1]) > dist(ruta[i - 1], ruta[j]) + dist(ruta[i], ruta[j + 1]) + .01) { ruta.splice(i, j - i + 1, ...ruta.slice(i, j + 1).reverse()); mejoro = true; }
  }
  // El número de cada control, del lado contrario a sus dos tramos
  const etq = ruta.map((p, k) => {
    const v = [0, 0];
    for (const q of [ruta[k - 1], ruta[k + 1]]) if (q) { const L = dist(p, q) || 1; v[0] += (q[0] - p[0]) / L; v[1] += (q[1] - p[1]) / L; }
    let dx = -v[0], dy = -v[1], L = Math.hypot(dx, dy); if (L < .3) { dx = v[1] || 1; dy = -v[0]; L = Math.hypot(dx, dy) || 1; }
    return [Math.round(Math.min(1170, Math.max(30, p[0] + dx / L * 62))), Math.round(Math.min(785, Math.max(40, p[1] + dy / L * 62 + 12)))];
  });
  return (MM.rec[clave] = { pts: ruta, etq });
}
/** El mapa del mes: el mapa del mundo de ese mes y el recorrido con un control por día. [sel]: el día elegido. */
function mapaBitacora(tipo, anio, mes, sel = "") {
  const mm = mapaMundo(mes);
  if (!mm) { cargarMapasMundo(); return `<div class="bt-cargando cargando-marca" aria-hidden="true"></div>`; }
  const hoy = hoyFecha(), dias = new Date(anio, mes + 1, 0).getDate(), ab = abiertasDe(tipo, anio), rec = recorridoMes(mes, dias), pts = rec.pts;
  let lineas = "", ctrls = "";
  for (let k = 0; k < dias - 1; k++) {
    const [x1, y1] = pts[k], [x2, y2] = pts[k + 1], L = Math.hypot(x2 - x1, y2 - y1) || 1, ux = (x2 - x1) / L, uy = (y2 - y1) / L, r = 40;
    if (L > 2 * r) lineas += `M${x1 + ux * r} ${y1 + uy * r}L${x2 - ux * r} ${y2 - uy * r}`;
  }
  for (let k = 0; k < dias; k++) {
    const d = new Date(anio, mes, k + 1), [x, y] = pts[k], i = fraseIndice(d), abierta = ab.has(i), futuro = d > hoy, esHoy = d.getTime() === hoy.getTime(), elegido = iso(d) === sel;
    const forma = k === 0 ? `<path d="M${x} ${y - 40}L${x + 35} ${y + 20}L${x - 35} ${y + 20}Z"/>`
      : k === dias - 1 ? `<circle cx="${x}" cy="${y}" r="26"/><circle cx="${x}" cy="${y}" r="38"/>` : `<circle cx="${x}" cy="${y}" r="32"/>`;
    ctrls += `<a class="bt-ctrl${abierta ? " abierta" : ""}${futuro ? " futuro" : ""}${esHoy ? " hoy" : ""}${elegido ? " elegido" : ""}" ${futuro ? "" : `data-sel="f:${iso(d)}" tabindex="0" role="button"`}
      aria-label="${d.getDate()} de ${MESES[mes]}${abierta ? ", abierta" : futuro ? ", aún no llega" : ", por abrir"}">${elegido ? `<circle class="bt-anillo" cx="${x}" cy="${y}" r="50"/>` : ""}${forma}<text x="${rec.etq[k][0]}" y="${rec.etq[k][1]}">${k + 1}</text></a>`;
  }
  return `<svg class="mapa-orientacion bitacora" viewBox="0 0 1200 800" preserveAspectRatio="xMidYMid meet" role="img" aria-label="Bitácora de ${MESES[mes]} ${anio}: ${esc(mm.m.es)}">
    ${mm.fondo}<g class="bt-ruta"><path d="${lineas}"/>${ctrls}</g></svg>`;
}
/** El mes que se ve en la bitácora y lo abierto en él. */
function bitacoraMes(tipo) {
  const hoy = hoyFecha(), [a, m] = (estado.btMes || iso(hoy).slice(0, 7)).split("-").map(Number), anio = a, mes = m - 1;
  const ab = abiertasDe(tipo, anio), dias = new Date(anio, mes + 1, 0).getDate();
  const hechas = Array.from({ length: dias }, (_, k) => new Date(anio, mes, k + 1)).filter(d => ab.has(fraseIndice(d)));
  const llegaron = Math.min(dias, Math.max(0, Math.floor((hoy - new Date(anio, mes, 1)) / 864e5) + 1));
  return { hoy, anio, mes, dias, hechas, llegaron, esMesHoy: anio === hoy.getFullYear() && mes === hoy.getMonth() };
}
/** La cabecera del mes (con flechas) y el avance: lo comparten la lista y el panel del mapa. */
function bitacoraCab(tipo, b) {
  const mm = mapaDelMes(b.mes);
  return `<div class="bt-cab"><button class="rb" data-acc="btMes" data-arg="-1" aria-label="Mes anterior">${ic("izq")}</button>
      <div><b>${mayus(MESES[b.mes])} ${b.anio}</b><small>${mm ? esc(mm.es.split(" · ")[0]) + " · " : ""}${b.hechas.length} de ${b.dias} ${tipo === "fin" ? "monedas" : "sobres"}</small></div>
      <button class="rb" data-acc="btMes" data-arg="1" aria-label="Mes siguiente" ${b.esMesHoy ? "disabled" : ""}>${ic("der")}</button></div>
    <div class="bt-avance" role="progressbar" aria-label="Frases abiertas del mes" aria-valuemin="0" aria-valuemax="${b.dias}" aria-valuenow="${b.hechas.length}"><span style="width:${(b.hechas.length / b.dias * 100).toFixed(1)}%"></span></div>`;
}
const btAyuda = tipo => `${tipo === "fin" ? "Cada punto de control es un día: lanza su moneda para leer la frase financiera." : "Cada punto de control es un día: abre su sobre para leer la frase."} Los rellenos ya los leíste; los punteados aún no llegan.`;

LISTAS.frases = function () {
  const tipo = tipoFrase();
  let h = cabLista("Mis frases", { buscar: false }) + `<div class="bt-seg" role="group" aria-label="Colección">${[["ruta", "Del camino"], ["fin", "Financieras"]].map(([k, n]) =>
    `<button type="button" data-acc="fraseTipo" data-arg="${k}" aria-pressed="${tipo === k}">${tipo === k ? ic("check") : ""}${n}</button>`).join("")}</div>`;
  if (!Contenido.frases) { Contenido.cargarFrases(); return h + `<p class="vacio-mini cargando-marca">Cargando…</p>`; }
  if (tipo === "fin" && !FF365.lista) { cargarFrasesFin(); return h + `<p class="vacio-mini cargando-marca">Cargando…</p>`; }
  if (!MM.lista) cargarMapasMundo();
  const b = bitacoraMes(tipo), sel = String(estado.sel || "").startsWith("f:") ? estado.sel.slice(2) : "";
  // En el computador el mapa va grande en el panel derecho; en el teléfono se queda aquí
  h += `<div class="items bt-items"><div class="bt-movil">${bitacoraCab(tipo, b)}<div class="bt-mapa ${tipo}">${mapaBitacora(tipo, b.anio, b.mes, sel)}</div>
    ${mapaDelMes(b.mes) ? `<p class="bt-lugar">${ic("brujula")} ${esc(mapaDelMes(b.mes).es)} · ${numAsc(mapaDelMes(b.mes).alt)} m</p>` : ""}<p class="bt-ayuda">${btAyuda(tipo)}</p></div>`;
  if (!b.hechas.length) h += `<p class="vacio-mini">Aún no has abierto frases este mes. Toca un punto del mapa para empezar.</p>`;
  else {
    h += `<h3 class="bt-sub">Leídas este mes</h3><div class="bt-leidas">`;
    for (const d of [...b.hechas].reverse()) {
      const fr = fraseDe(tipo, d); if (!fr) continue;
      h += item("f:" + iso(d), av(String(d.getDate()), tipo === "fin" ? "#1D4535" : "var(--burdeos)"), `Día ${diaDelAnio(d) + 1}`, `${d.getDate()} ${MES_C[d.getMonth()]}`, esc(fr.t));
    }
    h += `</div>`;
  }
  return h + btCumbresAnio(tipo, b) + `</div>`;
};
/** Las cumbres del año: cada mes es una montaña; se ve cuántas frases se abrieron y se cambia de mes con un toque. */
function btCumbresAnio(tipo, b) {
  if (!MM.lista?.length) return "";
  const hasta = b.anio === b.hoy.getFullYear() ? b.hoy.getMonth() : 11, ab = abiertasDe(tipo, b.anio);
  const filas = Array.from({ length: hasta + 1 }, (_, m) => {
    const dias = new Date(b.anio, m + 1, 0).getDate(), n = Array.from({ length: dias }, (_, k) => new Date(b.anio, m, k + 1)).filter(d => ab.has(fraseIndice(d))).length, mm = MM.lista[m];
    return `<li><button type="button" data-acc="btIr" data-arg="${b.anio}-${String(m + 1).padStart(2, "0")}" ${m === b.mes ? 'aria-current="true"' : ""}>
      <span class="bt-ic${n === dias ? " cima" : ""}">${ic(n === dias ? "bandera" : "cumbre")}</span><span><b>${mayus(MESES[m])} · ${esc(mm.es.split(" · ")[0])}</b><small>${esc(mm.es.split(" · ").slice(1).join(" · "))}</small></span><em>${n}/${dias}</em></button></li>`;
  }).reverse().join("");
  return `<h3 class="bt-sub">Tus cumbres de ${b.anio}</h3><ul class="bt-cumbres">${filas}</ul>`;
}
ACC.btIr = (_, ym) => { estado.btMes = ym; pintarLista(); pintarDetalle(); };
ACC.fraseTipo = (_, k) => { estado.fraseTipo = k; pintarDetalle(); pintarLista(); };
ACC.btMes = (_, n) => {
  const hoy = hoyFecha(), [a, m] = (estado.btMes || iso(hoy).slice(0, 7)).split("-").map(Number), d = new Date(a, m - 1 + Number(n), 1);
  estado.btMes = d > hoy ? iso(hoy).slice(0, 7) : iso(d).slice(0, 7); pintarLista(); pintarDetalle();
};

/** La tarjeta de la frase de un día: el sobre (del camino) o la moneda (financiera). */
function tarjetaFrase(tipo, fecha) {
  const d = deIso(fecha), hoy = hoyFecha(), futuro = d > hoy;
  const abierta = abiertasDe(tipo, d.getFullYear()).has(fraseIndice(d)), fr = fraseDe(tipo, d) || { t: "", libro: "" };
  const texto = `<p class="cita aparece">“${esc(fr.t)}”</p><p class="cita-libro aparece">${esc(fr.libro)}</p>`;
  return tipo === "fin"
    ? `<div class="hoja moneda-frase ${abierta ? "abierta" : ""}" id="tarjetaFrase"><div class="etiqueta">Frase financiera · ${fechaLarga(d)}</div>
        <div class="moneda" aria-hidden="true">${monedaSvg()}</div>
        <div id="contenidoFrase">${abierta ? texto : futuro ? `<p class="suave" style="margin-top:16px">Esta moneda se lanza el ${fechaLarga(d)}.</p>`
          : `<p class="suave" style="margin:16px auto;max-width:36ch">Cada día una frase de la serie Ascenso financiero. Lanza la moneda y léela.</p><button class="btn lleno" data-acc="lanzarMoneda" data-arg="${fecha}">${ic("finanzas")} Lanzar la moneda</button>`}</div></div>`
    : `<div class="hoja sobre-frase ${abierta ? "abierto" : ""}" id="tarjetaFrase"><div class="etiqueta">Frase del día · ${fechaLarga(d)}</div>
        <div class="sobre" aria-hidden="true"><span class="sobre-cuerpo"></span><span class="sobre-solapa"></span><img class="sobre-sello" src="sello.png" alt="" width="64" height="64" decoding="async"></div>
        <div id="contenidoFrase">${abierta ? texto : futuro ? `<p class="suave" style="margin-top:16px">Este sobre llega el ${fechaLarga(d)}.</p>`
          : `<p class="suave" style="margin:16px auto;max-width:36ch">Cada día te espera una frase de los libros en su sobre. Ábrelo y léela.</p><button class="btn lleno" data-acc="abrirSobre" data-arg="${fecha}">${ic("frases")} Abrir el sobre</button>`}</div></div>`;
}
DET["frases.f"] = fecha => {
  const tipo = tipoFrase();
  if (!Contenido.frases) { Contenido.cargarFrases(); return vacio(); }
  if (tipo === "fin" && !FF365.lista) { cargarFrasesFin(); return vacio(); }
  const d = deIso(fecha), hoy = hoyFecha(), esHoy = d.getTime() === hoy.getTime();
  const b = bitacoraMes(tipo), mm = mapaDelMes(b.mes);
  const titulo = esHoy ? (tipo === "fin" ? "Frase financiera de hoy" : "Frase de hoy") : `Día ${diaDelAnio(d) + 1} del año`;
  // El mapa del mes ocupa el panel; la frase del día elegido va a su lado (o debajo, si no cabe)
  return cab(av(String(d.getDate()), tipo === "fin" ? "#1D4535" : "var(--burdeos)"), titulo, fechaLarga(d)) + cuerpo(`<div class="bt-panel">
    <section class="hoja bt-mapa-g" aria-label="Mapa del mes">
      ${bitacoraCab(tipo, b)}
      <div class="bt-mapa ${tipo}">${mapaBitacora(tipo, b.anio, b.mes, fecha)}</div>
      <div class="bt-pie">${mm ? `<p class="bt-lugar">${ic("brujula")} <span><b>${esc(mm.es.split(" · ")[0])}</b> · ${esc(mm.es.split(" · ").slice(1).join(" · "))} · ${numAsc(mm.alt)} m</span></p>` : ""}
        <ul class="bt-leyenda" aria-label="Leyenda"><li><i class="ab"></i>Leída</li><li><i class="po"></i>Por abrir</li><li><i class="fu"></i>Aún no llega</li><li><i class="me"></i>Meta en la cumbre</li></ul></div>
    </section>
    <div class="bt-frase">${tarjetaFrase(tipo, fecha)}</div></div>`, "max-width:1180px");
};
function revelarFrase(el, fecha, tipo, clase) {
  const d = deIso(fecha); el.disabled = true; navigator.vibrate?.(10);
  const t = $("tarjetaFrase"); t?.classList.add(clase);
  const fin = () => { abrirFraseDia(tipo, d); pintarLista(); pintarDetalle(); };
  setTimeout(fin, matchMedia("(prefers-reduced-motion: reduce)").matches ? 0 : 700);
}
ACC.abrirSobre = (el, fecha) => revelarFrase(el, fecha, "ruta", "abriendo");
ACC.lanzarMoneda = (el, fecha) => revelarFrase(el, fecha, "fin", "girando");
// La de antes (romper el sello) sigue funcionando: ahora abre el sobre
ACC.romper = ACC.abrirSobre;
Object.assign(window, { cargarFrasesFin, abiertasFin, FF365, cargarMapasMundo, MM });
