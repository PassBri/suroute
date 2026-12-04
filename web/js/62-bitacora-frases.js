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

/** Los puntos de control del mes: un recorrido que sube en zigzag de la salida (abajo a la izquierda) a la meta. */
function puntosRecorrido(n) {
  const pts = [];
  for (let i = 0; i < n; i++) {
    const t = n === 1 ? 0 : i / (n - 1), fila = Math.floor(i / 6), col = i % 6, ida = fila % 2 === 0;
    const x = 150 + (ida ? col : 5 - col) * 180 + 22 * Math.sin(i * 1.7), y = 730 - fila * 118 - 14 * Math.cos(i * 1.3) - t * 6;
    pts.push([Math.round(x), Math.round(y)]);
  }
  return pts;
}
/** El mapa del mes: curvas de nivel de fondo y el recorrido con un control por día. */
function mapaBitacora(tipo, anio, mes) {
  const hoy = hoyFecha(), dias = new Date(anio, mes + 1, 0).getDate(), ab = abiertasDe(tipo, anio), pts = puntosRecorrido(dias);
  const fondo = window.mapaOrientacion ? mapaOrientacion(false).replace(/<svg[^>]*>/, "").replace("</svg>", "") : "";
  let lineas = "", ctrls = "";
  for (let k = 0; k < dias - 1; k++) {
    const [x1, y1] = pts[k], [x2, y2] = pts[k + 1], L = Math.hypot(x2 - x1, y2 - y1) || 1, ux = (x2 - x1) / L, uy = (y2 - y1) / L, r = 46;
    lineas += `M${x1 + ux * r} ${y1 + uy * r}L${x2 - ux * r} ${y2 - uy * r}`;
  }
  for (let k = 0; k < dias; k++) {
    const d = new Date(anio, mes, k + 1), [x, y] = pts[k], i = fraseIndice(d), abierta = ab.has(i), futuro = d > hoy, esHoy = d.getTime() === hoy.getTime();
    const forma = k === 0 ? `<path d="M${x} ${y - 44}L${x + 38} ${y + 22}L${x - 38} ${y + 22}Z"/>`
      : k === dias - 1 ? `<circle cx="${x}" cy="${y}" r="30"/><circle cx="${x}" cy="${y}" r="42"/>` : `<circle cx="${x}" cy="${y}" r="36"/>`;
    ctrls += `<a class="bt-ctrl${abierta ? " abierta" : ""}${futuro ? " futuro" : ""}${esHoy ? " hoy" : ""}" ${futuro ? "" : `data-sel="f:${iso(d)}" tabindex="0" role="button"`}
      aria-label="${d.getDate()} de ${MESES[mes]}${abierta ? ", abierta" : futuro ? ", aún no llega" : ", por abrir"}">${forma}<text x="${x + 40}" y="${y - 34}">${k + 1}</text></a>`;
  }
  return `<svg class="mapa-orientacion bitacora" viewBox="0 0 1200 800" preserveAspectRatio="xMidYMid meet" role="img" aria-label="Bitácora de ${MESES[mes]} ${anio}">
    ${fondo}<g class="bt-ruta"><path d="${lineas}"/>${ctrls}</g></svg>`;
}

LISTAS.frases = function () {
  const tipo = tipoFrase();
  let h = cabLista("Mis frases", { buscar: false }) + `<div class="chips bt-chips">${[["ruta", "Del camino"], ["fin", "Financieras"]].map(([k, n]) =>
    `<button class="chip" data-acc="fraseTipo" data-arg="${k}" aria-pressed="${tipo === k}">${n}</button>`).join("")}</div>`;
  if (!Contenido.frases) { Contenido.cargarFrases(); return h + `<p class="vacio-mini cargando-marca">Cargando…</p>`; }
  if (tipo === "fin" && !FF365.lista) { cargarFrasesFin(); return h + `<p class="vacio-mini cargando-marca">Cargando…</p>`; }
  const hoy = hoyFecha(), [a, m] = (estado.btMes || iso(hoy).slice(0, 7)).split("-").map(Number), anio = a, mes = m - 1;
  const ab = abiertasDe(tipo, anio), dias = new Date(anio, mes + 1, 0).getDate();
  const hechas = Array.from({ length: dias }, (_, k) => new Date(anio, mes, k + 1)).filter(d => ab.has(fraseIndice(d)));
  const esMesHoy = anio === hoy.getFullYear() && mes === hoy.getMonth();
  h += `<div class="bt-cab"><button class="rb" data-acc="btMes" data-arg="-1" aria-label="Mes anterior">${ic("izq")}</button>
      <div><b>${mayus(MESES[mes])} ${anio}</b><small>${tipo === "fin" ? "Bitácora financiera" : "Bitácora del camino"} · ${hechas.length} de ${dias} abiertas</small></div>
      <button class="rb" data-acc="btMes" data-arg="1" aria-label="Mes siguiente" ${esMesHoy ? "disabled" : ""}>${ic("der")}</button></div>
    <div class="bt-mapa ${tipo}">${mapaBitacora(tipo, anio, mes)}</div>
    <p class="bt-ayuda">${tipo === "fin" ? "Cada punto de control es un día: lanza su moneda para leer la frase financiera." : "Cada punto de control es un día: abre su sobre para leer la frase."} Los rellenos ya los leíste; los punteados aún no llegan.</p><div class="items">`;
  for (const d of hechas.reverse()) {
    const fr = fraseDe(tipo, d); if (!fr) continue;
    h += item("f:" + iso(d), av(String(d.getDate()), tipo === "fin" ? "#1D4535" : "var(--burdeos)"), `Día ${diaDelAnio(d) + 1}`, `${d.getDate()} ${MES_C[d.getMonth()]}`, esc(fr.t));
  }
  return h + `</div>`;
};
ACC.fraseTipo = (_, k) => { estado.fraseTipo = k; if (String(estado.sel).startsWith("f:")) pintarDetalle(); pintarLista(); };
ACC.btMes = (_, n) => {
  const hoy = hoyFecha(), [a, m] = (estado.btMes || iso(hoy).slice(0, 7)).split("-").map(Number), d = new Date(a, m - 1 + Number(n), 1);
  estado.btMes = d > hoy ? iso(hoy).slice(0, 7) : iso(d).slice(0, 7); pintarLista();
};

DET["frases.f"] = fecha => {
  const tipo = tipoFrase();
  if (!Contenido.frases) { Contenido.cargarFrases(); return vacio(); }
  if (tipo === "fin" && !FF365.lista) { cargarFrasesFin(); return vacio(); }
  const d = deIso(fecha), hoy = hoyFecha(), esHoy = d.getTime() === hoy.getTime(), futuro = d > hoy;
  const abierta = abiertasDe(tipo, d.getFullYear()).has(fraseIndice(d)), fr = fraseDe(tipo, d) || { t: "", libro: "" };
  const titulo = esHoy ? (tipo === "fin" ? "Frase financiera de hoy" : "Frase de hoy") : `Día ${diaDelAnio(d) + 1} del año`;
  const texto = `<p class="cita aparece">“${esc(fr.t)}”</p><p class="cita-libro aparece">${esc(fr.libro)}</p>`;
  const tarjeta = tipo === "fin"
    ? `<div class="hoja moneda-frase ${abierta ? "abierta" : ""}" id="tarjetaFrase"><div class="etiqueta">Frase financiera</div>
        <div class="moneda" aria-hidden="true">${monedaSvg()}</div>
        <div id="contenidoFrase">${abierta ? texto : futuro ? `<p class="suave" style="margin-top:16px">Esta moneda se lanza el ${fechaLarga(d)}.</p>`
          : `<p class="suave" style="margin:16px auto;max-width:36ch">Cada día una frase de la serie Ascenso financiero. Lanza la moneda y léela.</p><button class="btn lleno" data-acc="lanzarMoneda" data-arg="${fecha}">${ic("finanzas")} Lanzar la moneda</button>`}</div></div>`
    : `<div class="hoja sobre-frase ${abierta ? "abierto" : ""}" id="tarjetaFrase"><div class="etiqueta">Frase del día</div>
        <div class="sobre" aria-hidden="true"><span class="sobre-solapa"></span><span class="sobre-cuerpo"></span></div>
        <div id="contenidoFrase">${abierta ? texto : futuro ? `<p class="suave" style="margin-top:16px">Este sobre llega el ${fechaLarga(d)}.</p>`
          : `<p class="suave" style="margin:16px auto;max-width:36ch">Cada día te espera una frase de los libros en su sobre. Ábrelo y léela.</p><button class="btn lleno" data-acc="abrirSobre" data-arg="${fecha}">${ic("frases")} Abrir el sobre</button>`}</div></div>`;
  return cab(av(String(d.getDate()), tipo === "fin" ? "#1D4535" : "var(--burdeos)"), titulo, fechaLarga(d)) + cuerpo(tarjeta, "max-width:640px");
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
Object.assign(window, { cargarFrasesFin, abiertasFin, FF365 });
