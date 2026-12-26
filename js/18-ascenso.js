"use strict";
/* ======================================================================
 * Ascenso financiero (igual que en la app, domain/model/Ascenso.kt).
 * Un libro de cuentas que sube y baja: balance general → año → mes → día, y del día al balance.
 * Cada día guarda sus movimientos en la respuesta "fin#mov#<aaaa-mm-dd>" (workbook "finanzas") como JSON:
 *   [{ id, t: "ing"|"gas"|"aho"|"inv", m: monto, c: categoría, n: concepto }]
 * Los gastos se reparten en las tres mochilas del libro Cima financiera: verde (lo esencial, ~50 %),
 * amarilla (gastos variables, ~30 %) y roja (ahorro e inversión en tu futuro, ≥ 20 %).
 * Los montos del control financiero de antes (agenda.ingresos…) se suman como movimientos del día.
 * ====================================================================== */

const ASC = {
  WB: "finanzas",
  TIPOS: [["ing", "Ingresos", "Ingreso"], ["gas", "Gastos", "Gasto"], ["aho", "Ahorro", "Ahorro"], ["inv", "Inversión", "Inversión"], ["gen", "Dar", "Dar"]],
  /** Categorías por tipo: [código, nombre, mochila] (la mochila solo aplica a gastos; ahorro e inversión son la roja). */
  CAT: {
    // Los bolsillos de cada bolso de la montaña (igual en Android e iPhone). Los gastos llevan su mochila: verde (esencial) o amarilla (variable).
    ing: [["trabajo", "Trabajo o salario"], ["negocio", "Negocio"], ["ventas", "Ventas"], ["honorarios", "Honorarios"], ["pasivo", "Ingreso pasivo"], ["extra", "Prima o extraordinario"], ["otro", "Otro ingreso"]],
    gas: [["hogar", "Hogar", "verde"], ["alimentacion", "Alimentación", "verde"], ["transporte", "Transporte", "verde"], ["salud", "Salud", "verde"],
      ["educacion", "Educación de la familia", "verde"], ["familia", "Familia y cuidado", "verde"], ["deudas", "Deudas", "verde"],
      ["diversion", "Diversión", "amarilla"], ["compras", "Compras personales", "amarilla"], ["suscripciones", "Suscripciones", "amarilla"], ["hormiga", "Gastos hormiga", "amarilla"], ["otro", "Otro gasto", "amarilla"]],
    aho: [["emergencia", "Fondo de emergencia"], ["reserva", "Reserva del año"], ["meta", "Metas"], ["retiro", "Retiro"], ["otro", "Otro ahorro"]],
    gen: [["familia", "Familia"], ["persona", "Personas"], ["causa", "Causas y fundaciones"], ["fe", "Fe (diezmo u ofrenda)"], ["comunidad", "Comunidad"], ["otro", "Otra ayuda"]],
    inv: [["educacion", "Tu formación"], ["negocio", "Tu negocio"], ["herramientas", "Herramientas de trabajo"], ["fondos", "Fondos y acciones"], ["inmuebles", "Bienes raíces"], ["otro", "Otra inversión"]],
  },
  /** Los bolsillos de antes que se unieron en uno nuevo: lo anotado con ellos pasa solo a su bolsillo. */
  ALIAS: { gas: { vivienda: "hogar", servicios: "hogar", entretenimiento: "diversion", restaurantes: "diversion", ropa: "compras" } },
  MOCHILAS: [["verde", "Mochila verde", "Lo esencial", 0.5], ["amarilla", "Mochila amarilla", "Gastos variables", 0.3], ["roja", "Mochila roja", "Ahorro e inversión", 0.2]],
  /** Moneda por país y, si no se sabe el país, por idioma (los 12 de la app). */
  POR_PAIS: { CO: "COP", MX: "MXN", AR: "ARS", CL: "CLP", PE: "PEN", EC: "USD", VE: "VES", BO: "BOB", PY: "PYG", UY: "UYU", GT: "GTQ", CR: "CRC", DO: "DOP", PA: "USD", SV: "USD", HN: "HNL",
    NI: "NIO", CU: "CUP", PR: "USD", ES: "EUR", US: "USD", CA: "CAD", GB: "GBP", AU: "AUD", BR: "BRL", PT: "EUR", FR: "EUR", BE: "EUR", CH: "CHF", DE: "EUR", AT: "EUR", IT: "EUR",
    CN: "CNY", TW: "TWD", HK: "HKD", JP: "JPY", KR: "KRW", SA: "SAR", AE: "AED", EG: "EGP", MA: "MAD", IN: "INR", RU: "RUB" },
  POR_IDIOMA: { es: "COP", en: "USD", pt: "BRL", fr: "EUR", de: "EUR", it: "EUR", zh: "CNY", ja: "JPY", ko: "KRW", ar: "SAR", hi: "INR", ru: "RUB" },
  MONEDAS: ["COP", "USD", "EUR", "MXN", "ARS", "CLP", "PEN", "BOB", "PYG", "UYU", "VES", "GTQ", "CRC", "DOP", "HNL", "NIO", "BRL", "CAD", "GBP", "CHF", "AUD", "CNY", "JPY", "KRW", "INR", "RUB", "SAR", "AED", "EGP", "MAD"],
};
const claveMov = f => `fin#mov#${f}`;
/** El idioma y país del navegador, limpio ("es-CO"); si no se puede leer, español de Colombia. */
const ascLocale = (() => { try { return Intl.getCanonicalLocales(String(navigator.language || "").split(/[@_.]/)[0].replace("_", "-"))[0] || "es-CO"; } catch { return "es-CO"; } })();

/** Moneda elegida o la de tu país e idioma. */
function ascMoneda() {
  const m = respuesta("fin#moneda"); if (m) return m;
  const [idioma, pais] = ascLocale.split("-");
  return ASC.POR_PAIS[(pais || "").toUpperCase()] || ASC.POR_IDIOMA[idioma] || "USD";
}
/** "$ 1.250.000", "US$ 12,50", "1.234,50 €"… en el idioma del navegador; sin decimales si el monto es entero. */
function plata(v, { signo = false } = {}) {
  if (estado.ascOculto) return "•••••";               // montos ocultos (botón del ojo), por ejemplo en un lugar público
  // Las monedas sin centavos (peso colombiano, chileno, yen…) siempre sin decimales, igual que el iPhone
  const entero = Math.abs(v % 1) < 0.005 || ["COP", "CLP", "PYG", "JPY", "KRW", "VES"].includes(ascMoneda());
  let s;
  try { s = new Intl.NumberFormat(ascLocale, { style: "currency", currency: ascMoneda(), minimumFractionDigits: entero ? 0 : 2, maximumFractionDigits: entero ? 0 : 2 }).format(v); }
  catch { s = fmtFin(v); }
  return signo && v > 0 ? "+" + s : s;
}
/** Cifra corta para rotular gráficas: "3,2 M", "850 k", "12 k", "900"; sin símbolo, con el separador del idioma. */
function plataCorta(v) {
  if (estado.ascOculto) return "•••";
  const a = Math.abs(v), n = (x, d) => new Intl.NumberFormat(ascLocale, { maximumFractionDigits: d }).format(x);
  const t = a >= 1e9 ? n(a / 1e9, a >= 1e10 ? 0 : 1) + " B" : a >= 1e6 ? n(a / 1e6, a >= 1e7 ? 0 : 1) + " M" : a >= 1e3 ? n(a / 1e3, a >= 1e4 ? 0 : 1) + " k" : n(a, 0);
  return (v < 0 ? "−" : "") + t;
}
/** El número sin símbolo, con los separadores de tu idioma (para editar en la tabla). */
const numAsc = v => estado.ascOculto ? "•••••" : new Intl.NumberFormat(ascLocale, { maximumFractionDigits: 2 }).format(v);
/* Con los montos ocultos (el ojo), los campos de cifras se ven con puntos y no se pueden cambiar hasta mostrarlos */
document.addEventListener("focusin", e => {
  const i = e.target; if (!estado.ascOculto || !i.matches?.("input") || !String(i.value).includes("•")) return;
  i.readOnly = true; toast("Toca el ojo para mostrar los montos y poder cambiarlos");
});
document.addEventListener("change", e => { if (estado.ascOculto && String(e.target.value || "").includes("•")) e.stopImmediatePropagation(); }, true);
const nombreMoneda = c => { try { return new Intl.DisplayNames([ascLocale], { type: "currency" }).of(c); } catch { return c; } };

/** Movimientos guardados de un día. */
const normCat = (t, c) => ASC.ALIAS[t]?.[c] || c;
function movsGuardados(f) { try { const v = JSON.parse(respuesta(claveMov(f)) || "[]"); return Array.isArray(v) ? v.filter(x => x && ASC.CAT[x.t] && Number.isFinite(Number(x.m))).map(x => ({ ...x, c: normCat(x.t, x.c) })) : []; } catch { return []; } }
/** Los del día con los montos del control financiero de antes (se muestran como movimientos y se pueden editar). */
function movsDe(f) {
  const ag = Store.get("agenda", f) || {}, viejos = [["ingresos", "ing", "otro"], ["gastos", "gas", "otro"], ["ahorro", "aho", "otro"], ["inversion", "inv", "otro"]]
    .map(([k, t, c]) => ({ id: "ag-" + k, t, c, m: Math.abs(montoFin(ag[k])), n: "Registro del día", ag: k })).filter(x => x.m);
  const g = movsGuardados(f), fijos = (window.fijosEn?.(f) || []).filter(v => !g.some(y => y.fx === v.fx));   // los fijos del mes que no se cambiaron a mano
  const futuro = f > iso(hoyFecha());
  const todos = [...viejos, ...fijos.map(x => ({ ...x, c: normCat(x.t, x.c) })), ...g.map(y => futuro ? { ...y, prog: true } : y)];   // lo de un día que aún no llega (un fijo o algo anotado por adelantado): programado, cuenta cuando llegue
  return ordenDia(f, todos);
}
/** El orden que eligió la persona para las filas del día (se arrastran con el asa). Los fijos se ubican
 *  por su fijo, así un fijo cambiado ese mes conserva su lugar; lo nuevo va al final. */
const claveOrden = f => `fin#orden#${f}`;
const llaveOrden = x => x.fx ? "fx:" + x.fx : x.id;
function ordenDia(f, xs) {
  let o; try { o = JSON.parse(respuesta(claveOrden(f)) || "[]"); } catch { o = []; }
  if (!Array.isArray(o) || !o.length) return xs;
  const pos = new Map(o.map((k, i) => [k, i]));
  return xs.map((x, i) => [x, pos.has(llaveOrden(x)) ? pos.get(llaveOrden(x)) : 1e6 + i]).sort((a, b) => a[1] - b[1]).map(a => a[0]);
}
function guardarOrdenDia(f, ids) {
  const xs = movsDe(f), por = new Map(xs.map(x => [x.id, x]));
  responder(ASC.WB, claveOrden(f), JSON.stringify(ids.map(id => por.get(id)).filter(Boolean).map(llaveOrden)));
}
function guardarMovs(f, xs) {
  const l = xs.filter(x => !x.ag && !x.virtual).map(({ id, t, m, c, n, r, d, fx, cap, ab, meta, q, pv }) => ({ id, t, m: Math.round(Number(m) * 100) / 100, c, n: String(n || "").slice(0, 120), ...(r?.length ? { r } : {}), ...(d ? { d } : {}), ...(fx ? { fx } : {}),
    ...(cap != null ? { cap: Math.round(Number(cap) * 100) / 100 } : {}), ...(ab ? { ab } : {}), ...(meta ? { meta } : {}), ...(q ? { q } : {}), ...(pv ? { pv } : {}) }));   // pv: el gasto previsto de la Reserva del año   // q: de quién es (Solo yo, en pareja o en familia); meta: la meta financiera a la que va; cap: lo que bajó la deuda; ab: abono a capital
  return responder(ASC.WB, claveMov(f), l.length ? JSON.stringify(l) : "");
}
const catDe = (t, c) => (window.categorias ? categorias(t, true) : ASC.CAT[t] || []).find(x => x[0] === normCat(t, c)) || ASC.CAT[t]?.at(-1);
const mochilaDe = x => x.t === "gas" ? (catDe("gas", x.c)?.[2] || "amarilla") : x.t === "aho" || x.t === "inv" ? "roja" : null;

/** Suma de movimientos: totales por tipo, por mochila y por categoría. */
function sumar(movs) {
  const s = { ing: 0, gas: 0, aho: 0, inv: 0, gen: 0, n: 0, mochila: { verde: 0, amarilla: 0, roja: 0 }, cat: {} };
  movs.forEach(x => {
    if (x.prog) return;                                  // programado: cuenta cuando llegue su día
    const m = Number(x.m) || 0; s[x.t] = (s[x.t] || 0) + m; s.n++;
    const mo = mochilaDe(x); if (mo) s.mochila[mo] += m;
    const k = x.t + ":" + x.c; s.cat[k] = (s.cat[k] || 0) + m;
  });
  s.disp = s.ing - s.gas - s.aho - s.inv - s.gen;  // lo que queda libre (la generosidad también sale)
  s.construido = s.aho + s.inv;                    // lo que suma a tu patrimonio
  s.tasa = s.ing > 0 ? Math.min(1, Math.max(0, s.construido / s.ing)) : null;
  return s;
}
/** Todos los días con movimientos (de la respuesta o del control de antes). */
function diasConMovs(programados = false) {
  const set = new Set();
  Store.lista("respuesta").forEach(r => { if (r.clave.startsWith("fin#mov#") && r.valor) set.add(r.clave.slice(8)); });
  Store.lista("agenda").forEach(a => { if (a.fecha && ["ingresos", "gastos", "ahorro", "inversion"].some(k => montoFin(a[k]))) set.add(a.fecha); });
  (window.fechasFijos?.(programados) || []).forEach(f => set.add(f));
  return [...set].filter(f => /^\d{4}-\d{2}-\d{2}$/.test(f)).sort();
}
const totalesDe = pref => sumar(diasConMovs().filter(f => f.startsWith(pref)).flatMap(movsDe));

/* ---------- Piezas visuales ---------- */
const COL = [["ing", "Ingresos"], ["gas", "Gastos"], ["aho", "Ahorro"], ["inv", "Inversión"], ["gen", "Dar"], ["disp", "Disponible"]];
const celda = (v, k) => `<td class="num${k === "disp" && v < 0 ? " neg" : ""}${!v ? " cero" : ""}">${v ? plata(v) : "—"}</td>`;
/** Tabla tipo hoja de cálculo: una fila por periodo (toca para bajar), acumulado que sube y fila de totales. */
function tablaPeriodos(filas, etqCol, total) {
  let acum = 0;
  return `<div class="asc-tabla"><table><thead><tr><th>${etqCol}</th>${COL.map(([, t]) => `<th class="num">${t}</th>`).join("")}<th class="num">Acumulado</th></tr></thead><tbody>
    ${filas.map(({ etq, sel, s, actual }) => { acum += s.disp;
      return `<tr class="${actual ? "actual" : ""}${s.n ? "" : " vacia"}" data-sel="${sel}" tabindex="0" role="link" aria-label="Abrir ${esc(etq)}"><th scope="row">${esc(etq)}</th>${COL.map(([k]) => celda(s[k], k)).join("")}<td class="num acum${acum < 0 ? " neg" : ""}">${s.n || acum ? plata(acum) : "—"}</td></tr>`; }).join("")}
    </tbody><tfoot><tr><th scope="row">Total</th>${COL.map(([k]) => celda(total[k], k)).join("")}<td class="num"></td></tr></tfoot></table></div>`;
}
/** Las cuatro cifras de un periodo y lo disponible. */
function cifras(s) {
  return `<div class="asc-cifras">${COL.map(([k, t]) => `<div class="asc-cifra c-${k}"><span>${t}</span><b class="${k === "disp" && s.disp < 0 ? "neg" : ""}">${plata(s[k])}</b></div>`).join("")}</div>`;
}
/** Las categorías de una mochila con lo que llevan en el periodo (las de gasto se pueden mover; las de ahorro e inversión no). */
function mochCats(s, k) {
  if (k === "roja") return ["aho", "inv"].flatMap(t => (window.categorias ? categorias(t, true) : ASC.CAT[t]).map(x => ({ c: x[0], n: x[1], v: s.cat[t + ":" + x[0]] || 0, mover: false })))
    .filter(x => x.v).sort((a, b) => b.v - a.v);
  return (window.categorias ? categorias("gas", true) : ASC.CAT.gas).filter(x => (x[2] || "amarilla") === k).map(x => ({ c: x[0], n: x[1], v: s.cat["gas:" + x[0]] || 0, mover: true }))
    .sort((a, b) => b.v - a.v);
}
/** Las tres mochilas: cuánto pesa cada una frente a lo que entró, y la referencia 50/30/20. */
function mochilas(s) {
  const base = s.ing || (s.mochila.verde + s.mochila.amarilla + s.mochila.roja) || 1;
  const cats = window.categorias ? categorias("gas") : ASC.CAT.gas;
  const EXPL = {
    verde: ["Lo que necesitas para vivir, aunque no quieras pagarlo: techo, comida, servicios, transporte, salud y las cuotas de tus deudas. Si pesa más de la mitad de lo que entra, tu vida cuesta más de lo que te permite tu ingreso: busca bajar un fijo (arriendo, plan, deuda) antes que recortar lo pequeño.",
      "Aunque se llame «esencial», revísala cada año: los fijos se negocian."],
    amarilla: ["Lo que eliges y podrías recortar si hiciera falta: salidas, restaurantes, compras, suscripciones, gustos y los gastos hormiga. No es malo usarla: es la parte de tu dinero que te da alegría. Lo que importa es que no se coma la mochila roja.",
      "Si un mes se pasa, baja primero los gastos hormiga y las suscripciones que no usas."],
    roja: ["Lo que pagas a tu futuro: ahorro, fondo de emergencia, inversiones y lo que construye patrimonio. Es la única mochila donde más es mejor: al menos el 20 % de lo que entra. Págate primero: sepárala apenas recibas tu ingreso, no con lo que sobre.",
      "Llena primero tu fondo de emergencia (de 3 a 6 meses de gastos) y luego invierte."],
  };
  const info = `<details class="moch-info"${estado.mochInfo ? " open" : ""}><summary aria-label="¿Qué significa cada mochila?" title="¿Qué significa cada mochila?">${ic("ayuda")}<span>¿Qué es cada mochila?</span></summary>
    <div class="moch-expl">${ASC.MOCHILAS.map(([k, n, d, ideal]) => { const cs = mochCats(s, k).map(x => `${x.n}${x.v ? ` <b>${plata(x.v)}</b>` : ""}`);
      return `<div class="moch-x"><i class="m-${k}"></i><div><h4>${n} <small>${d} · ideal ${k === "roja" ? "al menos " : "cerca del "}${Math.round(ideal * 100)} %</small></h4>
        <p>${EXPL[k][0]}</p><p class="consejo">${ic("info")} ${EXPL[k][1]}</p>${cs.length ? `<p class="cats"><b>Va aquí:</b> ${cs.join(" · ")}</p>` : ""}</div></div>`; }).join("")}
      <p class="suave moch-nota">Cada categoría de gasto pertenece a una mochila. Toca una mochila (abajo) para ver sus categorías con sus montos y pasar una categoría a la otra mochila si para ti es esencial o variable. El ingreso que no gastas ni ahorras queda libre (la parte gris de la barra).</p></div></details>`;
  return hoja(`<div class="moch-cab"><h3 style="margin:0">Tus tres mochilas</h3>${info}</div><p class="suave" style="margin:4px 0 12px">Del libro Cima financiera: lo esencial cerca del 50 %, lo variable cerca del 30 % y al menos el 20 % para tu futuro.</p>
    <div class="moch-barra" role="img" aria-label="${ASC.MOCHILAS.map(([k, n]) => `${n}: ${Math.round(s.mochila[k] / base * 100)} %`).join(", ")}">${ASC.MOCHILAS.map(([k]) => `<i class="m-${k}" style="flex:${s.mochila[k] || 0}"></i>`).join("")}${s.ing > s.gas + s.construido ? `<i class="m-libre" style="flex:${s.ing - s.gas - s.construido}"></i>` : ""}</div>
    <div class="moch-filas">${ASC.MOCHILAS.map(([k, n, d, ideal]) => { const p = s.mochila[k] / base, bien = k === "roja" ? p >= ideal : p <= ideal + 0.05, abierta = estado.mochAbierta === k;
      const cs = mochCats(s, k), tot = s.mochila[k] || 0;
      return `<div class="moch-g${abierta ? " abierta" : ""}"><button type="button" class="moch" data-acc="ascMochAbrir" data-arg="${k}" aria-expanded="${abierta}"><i class="m-${k}"></i><span><b>${n}</b><small>${d} · ideal ${k === "roja" ? "≥ " : "≈ "}${Math.round(ideal * 100)} %</small></span><span class="num">${plata(s.mochila[k])}</span><span class="num ${s.ing ? (bien ? "ok" : "alerta") : ""}">${s.ing ? Math.round(p * 100) + " %" : "—"}</span>${ic(abierta ? "arriba" : "abajo")}</button>
        ${abierta ? `<div class="moch-cats">${cs.length ? cs.map(x => `<div class="moch-cat${x.v ? "" : " cero"}"><span class="nom">${esc(x.n)}</span><span class="bar"><i class="m-${k}" style="width:${tot ? Math.round(x.v / tot * 100) : 0}%"></i></span><span class="num">${plata(x.v)}</span><span class="num p">${tot ? Math.round(x.v / tot * 100) : 0} %</span>
          ${x.mover ? `<select data-acc-change="ascMochila" data-arg="${x.c}" aria-label="Mochila de ${esc(x.n)}" title="Pasar a otra mochila"><option value="verde"${k === "verde" ? " selected" : ""}>Verde</option><option value="amarilla"${k === "amarilla" ? " selected" : ""}>Amarilla</option></select>` : `<span class="fija" title="El ahorro y la inversión siempre van en la mochila roja">Fija</span>`}</div>`).join("")
          : `<p class="suave" style="margin:0">Aún no hay categorías en esta mochila.</p>`}
          <p class="suave moch-tip">${k === "roja" ? "El ahorro y la inversión siempre van aquí: es lo que le pagas a tu futuro." : "¿Una categoría no es lo que dice? Cámbiala de mochila con el selector: tus cifras se recalculan al instante."}</p></div>` : ""}</div>`; }).join("")}</div>`);
}
/** En qué se fue el dinero: todas las categorías de mayor a menor. Sale de lo que anotas cada día (el Registro):
 * cada fila abre sus movimientos. Las 7 mayores llevan color propio en la dona; el resto se ve al abrir «Otras».
 * Las categorías que creaste y aún no tienen movimientos aparecen al final, para que sepas que existen. */
function porCategoria(s) {
  // Por la categoría real: un movimiento con una categoría que ya no existe cae en «Otro» de su tipo
  const m = {};
  Object.entries(s.cat).forEach(([k, v]) => { const [t, c] = k.split(":"); if (t === "ing" || !(v > 0)) return; const kk = t + ":" + (catDe(t, c)?.[0] || c); m[kk] = (m[kk] || 0) + v; });
  const l = Object.entries(m).sort((a, b) => b[1] - a[1]);
  const hoyI = iso(hoyFecha()), [escR, fR] = estado.sel === "b" ? ["todo", hoyI] : regDesdeSel();
  const cab = `<div class="cab-lista-btn"><h3 style="margin:0">¿A dónde fue tu dinero?</h3><button class="btn mini" data-acc="ascCrearCat" data-arg="gas">${ic("mas")} Agregar bolsillo</button></div>`;
  const usadas = new Set(l.map(([k]) => k));
  const sinMovs = ["gas", "aho", "inv", "gen"].flatMap(t => (catsPropias()[t] || []).map(x => [t + ":" + x.c, x.n])).filter(([k]) => !usadas.has(k));
  const pieVacias = sinMovs.length ? `<p class="cat-vacias">${ic("info")}<span>Sin movimientos todavía: <b>${sinMovs.map(([, n]) => esc(n)).join(", ")}</b>. Anota un gasto con esa categoría y aparecerá aquí. <button class="enlace" data-sel="d:${hoyI}">Anotar hoy</button></span></p>` : "";
  if (!l.length) return hoja(cab + `<p class="suave" style="margin:8px 0 0">Cuando anotes gastos verás aquí en qué se van. Crea tus propias categorías: Mamá, Mascotas, Gimnasio, Regalos…</p>` + pieVacias);
  const total = l.reduce((a, x) => a + x[1], 0), pct = v => Math.round(v / total * 100);
  const nom = k => { const [t, c] = k.split(":"); return catDe(t, c)?.[1] || c; };
  const pildora = k => { const t = k.split(":")[0]; return t !== "gas" ? ` <small class="pildora t-${t}">${ASC.TIPOS.find(y => y[0] === t)?.[2] || ""}</small>` : ""; };
  const fila = ([k, v], color) => `<li><button type="button" class="cat-fila" data-sel="r:${escR},${fR},${k}" title="Ver los movimientos de ${esc(nom(k))}"><i class="d-${color}"></i><span>${esc(nom(k))}${pildora(k)}</span><b>${plata(v)}</b><small>${pct(v)} %</small></button></li>`;
  // Hasta 7 categorías con color propio (siempre en el mismo orden de colores); el resto suma en «Otras»
  const top = l.length > 8 ? l.slice(0, 7) : l, resto = l.length > 8 ? l.slice(7) : [], vResto = resto.reduce((a, x) => a + x[1], 0);
  const partes = [...top.map(([k, v], i) => [`c${i + 1}`, nom(k), v]), ...(resto.length ? [["c8", `Otras (${resto.length})`, vResto]] : [])];
  const abierta = !!estado.catOtrasAbierta;
  return hoja(`<div class="dona-marco">${cab}<p class="suave" style="margin:2px 0 0;font-size:13px">Salieron ${plata(total)} entre gastos, ahorro, inversión y dar. Sale de lo que anotas cada día: toca una categoría para ver sus movimientos.</p>
    ${donaSvg(partes, total, `<b class="dona-monto">${plata(total)}</b><span>salió</span>`)}
    <ul class="dona-ley cat-ley">${top.map((x, i) => fila(x, `c${i + 1}`)).join("")}
      ${resto.length ? `<li><button type="button" class="cat-fila cat-otras" data-acc="ascCatOtras" aria-expanded="${abierta}"><i class="d-c8"></i><span>Otras (${resto.length}) ${ic(abierta ? "arriba" : "abajo")}</span><b>${plata(vResto)}</b><small>${pct(vResto)} %</small></button></li>
        ${abierta ? resto.map(x => fila(x, "c8").replace("<li>", `<li class="cat-sub">`)).join("") : ""}` : ""}</ul></div>
    ${pieVacias}</div>`);
}
ACC.ascCatOtras = () => { estado.catOtrasAbierta = !estado.catOtrasAbierta; pintarDetalle(); };

/*
 * ¿Dónde recortar? Los gastos de todos los meses del año, para decidir dónde gastar menos y ahorrar más
 * (igual que Recortes.kt en Android y RecortesVista.swift en iPhone). Solo gastos: el ahorro, la inversión y lo que das no se recortan.
 *  1. Cómo cambió: cada categoría con sus 12 meses en barras, el mes elegido frente al promedio de los tres anteriores
 *     y cuánto ahorrarías al mes volviendo a ese promedio en las que más subieron.
 *  2. El año en una franja: una barra por mes partida por categorías (los mismos colores en todo el año).
 * Todo con reglas, sin IA, con lo que la persona anota.
 */
function datosRecortes(a, mFoco) {
  const hoy = hoyFecha(), ultimo = a < hoy.getFullYear() ? 12 : a > hoy.getFullYear() ? 0 : hoy.getMonth() + 1;
  const meses = [...Array(12).keys()].map(i => { const s = totalesDe(ymDe(a, i + 1) + "-"), c = {};
    Object.entries(s.cat).forEach(([k, v]) => { const [t, cc] = k.split(":"); if (t !== "gas" || !(v > 0)) return; const kk = catDe(t, cc)?.[0] || cc; c[kk] = (c[kk] || 0) + v; });
    return { m: i + 1, c, total: Object.values(c).reduce((x, y) => x + y, 0) }; });
  const conDatos = meses.filter(x => x.total > 0 && x.m <= Math.max(ultimo, 1));
  if (!conDatos.length) return null;
  const foco = mFoco && meses[mFoco - 1].total > 0 ? mFoco : (mFoco || conDatos.at(-1).m);
  const previos = meses.filter(x => x.m < foco && x.total > 0).slice(-3);
  const anual = {}; meses.forEach(x => Object.entries(x.c).forEach(([k, v]) => { anual[k] = (anual[k] || 0) + v; }));
  const orden = Object.entries(anual).sort((x, y) => y[1] - x[1]).map(([k]) => k);
  const cats = orden.map(k => {
    const prom = previos.length ? previos.reduce((x, y) => x + (y.c[k] || 0), 0) / previos.length : null, este = meses[foco - 1].c[k] || 0;
    return { k, nombre: catDe("gas", k)?.[1] || k, serie: meses.map(x => x.c[k] || 0), anual: anual[k], este, prom, dif: prom == null ? null : este - prom };
  });
  return { a, foco, ultimo, meses, previos, cats };
}
function recortesHoja(a, mFoco) {
  const d = datosRecortes(a, mFoco);
  const titulo = `<div class="cab-lista-btn"><h3 style="margin:0">¿Dónde recortar?</h3><span class="suave" style="font-size:13px">Tus gastos de ${a}, mes a mes</span></div>`;
  if (!d) return hoja(`${titulo}<p class="suave" style="margin:8px 0 0">Cuando anotes gastos de varios meses verás aquí en qué categorías se te está yendo más plata y dónde puedes recortar.</p>`);
  const nm = MESES[d.foco - 1];
  // Las que más subieron frente al promedio: lo que ahorrarías al mes volviendo a ese promedio
  const subieron = d.cats.filter(c => c.dif != null && c.dif > 0 && c.dif >= Math.max(1, c.prom * 0.1)).sort((x, y) => y.dif - x.dif).slice(0, 3);
  const ahorro = subieron.reduce((x, c) => x + c.dif, 0);
  const consejo = !d.previos.length ? `<p class="rc-nota">${ic("info")}<span>Con un mes más de gastos anotados podrás comparar ${nm} con tu promedio.</span></p>`
    : subieron.length ? `<div class="rc-consejo"><b>En ${nm} gastaste más de lo normal en ${subieron.map(c => esc(c.nombre)).join(", ").replace(/, ([^,]*)$/, " y $1")}.</b>
        <span>Si el próximo mes vuelves a tu promedio en ${subieron.length > 1 ? "esas categorías" : "esa categoría"}, te quedan <b>${plata(Math.round(ahorro))}</b> para ahorrar o invertir.</span></div>`
    : `<p class="rc-nota rc-bien">${ic("check")}<span>En ${nm} ninguna categoría se pasó de tu promedio. Vas bien: lo que sobre, págalo primero a tu ahorro.</span></p>`;
  // Cada categoría en su propia escala: se ve si sube o baja mes a mes, aunque sea pequeña
  const barras = c => { const mx = Math.max(...c.serie, 1);
    return `<span class="rc-mini" aria-hidden="true">${c.serie.map((v, i) => `<i class="${i + 1 === d.foco ? "rc-f" : i + 1 > Math.max(d.ultimo, d.foco) ? "rc-x" : ""}" style="height:${v ? Math.max(8, v / mx * 100) : 0}%" title="${mayus(MESES[i])}: ${plata(v)}"></i>`).join("")}</span>`; };
  const cambio = c => c.dif == null ? `<small class="rc-dif">—</small>` : Math.abs(c.dif) < Math.max(1, (c.prom || 0) * 0.05) ? `<small class="rc-dif igual">igual que tu promedio</small>`
    : `<small class="rc-dif ${c.dif > 0 ? "sube" : "baja"}">${c.dif > 0 ? "▲" : "▼"} ${plata(Math.abs(c.dif))}${c.prom ? ` (${c.dif > 0 ? "+" : "−"}${Math.round(Math.abs(c.dif) / c.prom * 100)} %)` : ""}</small>`;
  const filas = d.cats.slice(0, 12).map(c => `<li><button type="button" class="rc-fila" data-sel="r:mes,${ymDe(a, d.foco)}-01,gas:${esc(c.k)}" title="Ver los gastos de ${esc(c.nombre)} en ${nm}">
      <span class="rc-n">${esc(c.nombre)}<small>${plata(c.anual)} en el año</small></span>${barras(c)}<span class="rc-v"><b>${plata(c.este)}</b>${cambio(c)}</span></button></li>`).join("");
  // El año en una franja: los mismos colores para cada categoría en todos los meses (7 con color, el resto en «Otras»)
  const top = d.cats.slice(0, 7).map(c => c.k), color = k => top.includes(k) ? `c${top.indexOf(k) + 1}` : "c8";
  const maxMes = Math.max(...d.meses.map(x => x.total), 1);
  const franja = d.meses.map(x => {
    const partes = Object.entries(x.c).sort((p, q) => color(p[0]).localeCompare(color(q[0]))), etq = mayus(MESES[x.m - 1]);
    return `<li class="${x.m === d.foco ? "rc-act" : ""}"><button type="button" class="rc-mes" data-sel="m:${ymDe(a, x.m)}" ${x.total ? "" : "disabled"} title="${x.total ? `Ver ${etq}` : `Sin gastos en ${etq}`}">
      <span class="rc-mes-n">${MES_C[x.m - 1]}</span>
      <span class="rc-barra" style="width:${x.total ? Math.max(4, x.total / maxMes * 100) : 0}%" role="img" aria-label="${esc(etq)}: ${x.total ? partes.map(([k, v]) => `${catDe("gas", k)?.[1] || k} ${Math.round(v / x.total * 100)} %`).join(", ") : "sin gastos"}">
        ${partes.map(([k, v]) => `<i class="d-${color(k)}" style="flex:${v}" title="${esc(catDe("gas", k)?.[1] || k)}: ${plata(v)} (${Math.round(v / x.total * 100)} %)"></i>`).join("")}</span>
      <b class="rc-mes-t">${x.total ? plataCorta(x.total) : "—"}</b></button></li>`; }).join("");
  const ley = d.cats.slice(0, 7).map((c, i) => `<span><i class="d-c${i + 1}"></i>${esc(c.nombre)}</span>`).join("") + (d.cats.length > 7 ? `<span><i class="d-c8"></i>Otras</span>` : "");
  return hoja(`${titulo}
    <p class="suave" style="margin:4px 0 0;font-size:13px">${d.previos.length ? `${mayus(nm)} frente a tu promedio de ${d.previos.length === 1 ? "el mes anterior" : `los ${d.previos.length} meses anteriores`}.` : `Gastos de ${nm}.`} Toca una categoría para ver sus movimientos.</p>
    ${consejo}
    <ul class="rc-lista">${filas}</ul>
    ${d.cats.length > 12 ? `<p class="suave" style="font-size:12.5px;margin:6px 0 0">Categorías pequeñas que no salen aquí: ${d.cats.length - 12}.</p>` : ""}
    <h4 class="rc-sub">El año en una franja</h4>
    <p class="suave" style="margin:0 0 8px;font-size:13px">Cada barra es un mes: su largo es lo que gastaste y sus colores, en qué. Toca un mes para abrirlo.</p>
    <ul class="rc-franja">${franja}</ul><p class="rc-ley">${ley}</p>`);
}
/** Un porcentaje de una fracción: bajo el 1 % con un decimal («0,2 %»), así un monto real no aparece como «0 %». */
function pctCorto(f) { const x = (f || 0) * 100; return (x !== 0 && Math.abs(x) < 1 ? x.toLocaleString("es-CO", { maximumFractionDigits: 1 }) : Math.round(x)) + " %"; }
window.pctCorto = pctCorto;
window.recortesHoja = recortesHoja;
/* «¿Dónde recortar?» en el informe (igual en Android e iPhone): las categorías de gasto en los meses del informe,
 * el último mes con gastos frente al promedio de los 3 meses anteriores con gastos, y el año en una franja. */
const RC_COLORES = ["#7A2E1F", "#2F5D7C", "#B07D2B", "#3E7A5A", "#6A4A7E", "#C0663A", "#4F6D7A", "#9AA0A6"];
function gastosCatDe(ym) {
  const c = {};
  Object.entries(totalesDe(ym + "-").cat).forEach(([k, v]) => { const [t, cc] = k.split(":"); if (t !== "gas" || !(v > 0)) return; const kk = catDe(t, cc)?.[0] || cc; c[kk] = (c[kk] || 0) + v; });
  return c;
}
window.recortesInforme = function (meses, { plata, esc, corto }) {
  const mm = meses.map(ym => { const c = gastosCatDe(ym); return { ym, c, total: Object.values(c).reduce((x, y) => x + y, 0) }; });
  const focoM = [...mm].reverse().find(x => x.total > 0);
  if (!focoM) return "";
  const nomMes = ym => `${mayus(MESES[Number(ym.slice(5, 7)) - 1])} ${ym.slice(0, 4)}`;
  // los 3 meses anteriores con gastos (aunque no estén en el informe), hasta un año atrás
  const previos = []; for (let i = 1; i <= 12 && previos.length < 3; i++) { const d = new Date(Number(focoM.ym.slice(0, 4)), Number(focoM.ym.slice(5, 7)) - 1 - i, 1), ym = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`, c = gastosCatDe(ym);
    if (Object.keys(c).length) previos.push(c); }
  const tot = {}; mm.forEach(x => Object.entries(x.c).forEach(([k, v]) => { tot[k] = (tot[k] || 0) + v; }));
  const cats = Object.entries(tot).sort((a, b) => b[1] - a[1]).map(([k, v]) => { const prom = previos.length ? previos.reduce((a, c) => a + (c[k] || 0), 0) / previos.length : null, este = focoM.c[k] || 0;
    return { k, n: catDe("gas", k)?.[1] || k, v, este, prom, dif: prom == null ? null : este - prom, serie: mm.map(x => x.c[k] || 0) }; });
  const sub = cats.filter(c => c.dif != null && c.dif > 0 && c.dif >= Math.max(1, c.prom * 0.1)).sort((a, b) => b.dif - a.dif).slice(0, 3);
  const m = nomMes(focoM.ym), unir = xs => xs.length <= 1 ? xs.join("") : `${xs.slice(0, -1).join(", ")} y ${xs.at(-1)}`;
  const intro = (previos.length === 0 ? `${m}.` : previos.length === 1 ? `${m} frente a tu promedio del mes anterior.` : `${m} frente a tu promedio de los ${previos.length} meses anteriores.`) + " Las barras muestran cada categoría en los meses de este informe.";
  const consejo = previos.length && sub.length ? `<div class="rc-c"><p><b>${esc(m)}: gastaste más de lo normal en ${esc(unir(sub.map(c => c.n)))}.</b></p><p>Si el próximo mes vuelves a tu promedio en ${sub.length > 1 ? "esas categorías" : "esa categoría"}, te quedan ${plata(Math.round(sub.reduce((a, c) => a + c.dif, 0)))} para ahorrar o invertir.</p></div>`
    : `<p class="rc-n">${esc(previos.length ? `${m}: ninguna categoría se pasó de tu promedio. Vas bien: lo que sobre, págalo primero a tu ahorro.` : `${m} es el primer mes con gastos anotados; con un mes más podrás compararlo con tu promedio.`)}</p>`;
  const cambio = c => { if (c.dif == null) return "—"; if (Math.abs(c.dif) < Math.max(1, c.prom * 0.05)) return `<small>igual que tu promedio</small>`;
    return `<span class="${c.dif > 0 ? "rc-sube" : "rc-baja"}">${c.dif > 0 ? "▲" : "▼"} ${plata(Math.abs(c.dif))}${c.prom > 0 ? ` (${c.dif > 0 ? "+" : "−"}${Math.round(Math.abs(c.dif) / c.prom * 100)} %)` : ""}</span>`; };
  const mini = c => { const mx = Math.max(1, ...c.serie); return `<span class="rc-mini">${c.serie.map((v, i) => `<i class="${mm[i].ym === focoM.ym ? "f" : ""}" style="height:${v ? Math.max(8, v / mx * 100).toFixed(0) : 0}%"></i>`).join("")}</span>`; };
  const filas = cats.slice(0, 12).map(c => `<tr><th>${esc(c.n)}<br><small>${plata(c.v)} en el periodo</small></th><td class="n">${plata(c.este)}</td><td class="n">${c.prom == null ? "—" : plata(Math.round(c.prom))}</td><td class="n">${cambio(c)}</td><td class="rc-mm">${mini(c)}</td></tr>`).join("");
  const tabla = `<table class="rc-t"><thead><tr><th>Categoría</th><th class="n">${esc(m)}</th><th class="n">Promedio</th><th class="n">Cambio</th><th class="rc-mm">Mes a mes</th></tr></thead><tbody>${filas}</tbody></table>` +
    (cats.length > 12 ? `<p class="rc-ayuda">Categorías pequeñas que no salen aquí: ${cats.length - 12}.</p>` : "");
  const top = cats.slice(0, 7).map(c => c.k), idx = k => { const i = top.indexOf(k); return i < 0 ? 7 : i; }, maxMes = Math.max(1, ...mm.map(x => x.total));
  const franja = `<div class="rc-fr">${mm.map(x => `<div class="rc-m${x.ym === focoM.ym ? " f" : ""}"><span>${MES_C[Number(x.ym.slice(5, 7)) - 1]}${meses.some(y => y.slice(0, 4) !== x.ym.slice(0, 4)) ? " " + x.ym.slice(2, 4) : ""}</span><span class="rc-b">${x.total ? `<span style="width:${Math.max(4, x.total / maxMes * 100).toFixed(1)}%">${Object.entries(x.c).sort((a, b) => idx(a[0]) - idx(b[0])).map(([k, v]) => `<i style="flex:${v.toFixed(0)};background:${RC_COLORES[idx(k)]}"></i>`).join("")}</span>` : ""}</span><b>${x.total ? corto(x.total) : "—"}</b></div>`).join("")}</div>`;
  const ley = `<div class="leyenda rc-ley">${cats.slice(0, 7).map((c, i) => `<span><i style="background:${RC_COLORES[i]}"></i>${esc(c.n)}</span>`).join("")}${cats.length > 7 ? `<span><i style="background:${RC_COLORES[7]}"></i>Otras</span>` : ""}</div>`;
  return `<p class="rc-i">${esc(intro)}</p>${consejo}${tabla}<div class="rc-anio"><h3 class="sub-h">El año en una franja</h3><p class="rc-ayuda">Cada barra es un mes: su largo es lo que gastaste y sus colores, en qué.</p>${franja}${ley}</div>`;
};
window.cssRecortesInforme = `.rc-i{margin:0 0 10px;color:#5A666B;font-size:12.5px}.rc-c{padding:12px 16px;border-radius:10px;background:#FBF1DC;margin:0 0 10px;break-inside:avoid}.rc-c p{margin:2px 0}.rc-n{padding:10px 14px;border-radius:10px;background:#F5F7F8;margin:0 0 10px;font-size:12.5px}table.rc-t th,table.rc-t td{padding:6px 6px;font-size:12px;vertical-align:middle}table.rc-t td.rc-mm,table.rc-t th.rc-mm{width:132px}.rc-sube{color:#A3361F;font-weight:700}.rc-baja{color:#1E7B4A}.rc-mini{display:flex;align-items:flex-end;gap:2px;height:22px;width:124px}.rc-mini i{flex:1;min-width:3px;background:#C9CED1;border-radius:2px 2px 0 0}.rc-mini i.f{background:#6B2A1A}.rc-fr{display:grid;gap:3px;margin:6px 0 8px;break-inside:avoid}.rc-m{display:grid;grid-template-columns:52px 1fr 70px;gap:8px;align-items:center;padding:3px 6px;border-radius:6px;font-size:12px;break-inside:avoid}.rc-m.f{background:#FBF1DC;font-weight:700}.rc-m b{text-align:right;font-variant-numeric:tabular-nums}.rc-b>span{display:flex;gap:2px;height:14px;border-radius:4px;overflow:hidden}.rc-b i{display:block;height:100%}.rc-ayuda{font-size:12px;color:#5A666B;margin:0 0 6px}.rc-ley{flex-wrap:wrap;gap:6px 16px}.rc-anio{break-inside:avoid}`;
/** La dona (SVG): porciones [clase, nombre, valor] sobre [total], con el texto del centro. Abre .dona-caja; quien la usa pone la leyenda y cierra. */
/** El porcentaje de cada porción escrito sobre el anillo (solo si cabe: 7 % o más). */
function donaRotulos(partes, total, R) {
  let ac = 0;
  return partes.filter(x => x[2] > 0).map(([k, , v]) => {
    const f = v / total, med = (ac + f / 2) * 2 * Math.PI - Math.PI / 2; ac += f;
    if (f < 0.07) return "";
    return `<text class="dona-rot r-${k}" x="${(60 + R * Math.cos(med)).toFixed(1)}" y="${(60 + R * Math.sin(med)).toFixed(1)}" text-anchor="middle" dominant-baseline="central">${Math.round(f * 100)}%</text>`;
  }).join("");
}
function donaSvg(partes, total, centro) {
  const R = 46, C = 2 * Math.PI * R, vis = partes.filter(x => x[2] > 0), hueco = vis.length > 1 ? 1.2 : 0; let ac = 0;
  const arcos = vis.map(([k, n, v]) => { const largo = v / total * C, d = `<circle class="dona-p d-${k}" cx="60" cy="60" r="${R}" stroke-dasharray="${Math.max(0.1, largo - hueco).toFixed(2)} ${C.toFixed(2)}" stroke-dashoffset="${(-ac).toFixed(2)}"><title>${esc(n)}: ${plata(v)} (${Math.round(v / total * 100)} %)</title></circle>`; ac += largo; return d; }).join("");
  return `<div class="dona-caja"><figure class="dona" role="img" aria-label="${esc(vis.map(([, n, v]) => `${n} ${Math.round(v / total * 100)} %`).join(", "))}">
      <svg viewBox="0 0 120 120" aria-hidden="true"><circle class="dona-fondo" cx="60" cy="60" r="${R}"></circle><g transform="rotate(-90 60 60)">${arcos}</g>${donaRotulos(vis, total, R)}</svg>
      <figcaption>${centro}</figcaption></figure>`;
}
/* ---------- Balance general en gráficas ----------
 * Una dona responde «¿qué hiciste con lo que entró?» (gastos, ahorro, inversión, dar y lo que queda),
 * con el porcentaje que construiste en el centro. Cada porción lleva su nombre y su cifra al lado:
 * el color nunca es la única pista. */
function donaDestino(t, titulo = "¿Qué hiciste con lo que entró?") {
  const partes = [["gas", "Gastos", t.gas], ["aho", "Ahorro", t.aho], ["inv", "Inversión", t.inv], ["gen", "Dar", t.gen]];
  if (t.disp > 0) partes.push(["libre", "Disponible", t.disp]);
  const total = partes.reduce((a, x) => a + x[2], 0); if (!total) return "";
  const R = 46, C = 2 * Math.PI * R, hueco = partes.filter(x => x[2] > 0).length > 1 ? 1.2 : 0; let ac = 0;
  const arcos = partes.filter(x => x[2] > 0).map(([k, n, v]) => { const largo = v / total * C, d = `<circle class="dona-p d-${k}" cx="60" cy="60" r="${R}" stroke-dasharray="${Math.max(0.1, largo - hueco).toFixed(2)} ${C.toFixed(2)}" stroke-dashoffset="${(-ac).toFixed(2)}"><title>${n}: ${plata(v)} (${Math.round(v / total * 100)} %)</title></circle>`; ac += largo; return d; }).join("");
  const pct = t.ing ? Math.round(t.construido / t.ing * 100) : null, base = t.ing || total;
  return hoja(`<div class="dona-marco"><h3 style="margin:0">${titulo}</h3><p class="suave" style="margin:2px 0 0;font-size:13px">De ${plata(t.ing)} que entraron</p>
    <div class="dona-caja"><figure class="dona" role="img" aria-label="${partes.map(([, n, v]) => `${n} ${Math.round(v / base * 100)} %`).join(", ")}">
      <svg viewBox="0 0 120 120" aria-hidden="true"><circle class="dona-fondo" cx="60" cy="60" r="${R}"></circle><g transform="rotate(-90 60 60)">${arcos}</g>${donaRotulos(partes, total, R)}</svg>
      <figcaption>${pct != null ? `<b>${pct} %</b><span>construido</span>` : `<b>—</b><span>sin ingresos</span>`}</figcaption></figure>
      <ul class="dona-ley">${partes.map(([k, n, v]) => `<li><i class="d-${k}"></i><span>${n}</span><b>${plata(v)}</b><small>${Math.round(v / base * 100)} %</small></li>`).join("")}
        ${t.disp < 0 ? `<li class="falta"><i></i><span>Te faltó</span><b>${plata(-t.disp)}</b><small>salió más de lo que entró</small></li>` : ""}</ul></div>
    <p class="asc-pie">Construido = ahorro + inversión. La meta del libro Cima financiera es al menos el 20 %.</p></div>`);
}
/* ---------- Ordenar las tarjetas del balance a gusto ----------
 * Cada tarjeta lleva un asa arriba al centro: se arrastra (ratón o dedo) o, con el teclado, se mueve con las flechas.
 * El orden se guarda en "fin#orden-balance" del libro de finanzas, así viaja igual a la app y se puede deshacer. */
const CLAVE_ORDEN_BAL = "fin#orden-balance";
const ordenBalance = () => { try { const v = JSON.parse(respuesta(CLAVE_ORDEN_BAL) || "[]"); return Array.isArray(v) ? v : []; } catch { return []; } };
function seccionesBalance(l) {
  const orden = ordenBalance(), pos = k => { const i = orden.indexOf(k); return i < 0 ? 1000 + l.findIndex(x => x[0] === k) : i; };
  const vis = l.filter(x => x[2]).sort((a, b) => pos(a[0]) - pos(b[0]));
  return `<div class="bal-lista">${vis.map(([k, n, html]) => `<section class="bal-sec" data-bal="${k}">
      <button type="button" class="bal-asa" data-bal-asa="${k}" aria-label="Mover «${esc(n)}»: arrástrala o usa las flechas arriba y abajo" title="Arrastra para cambiar el orden"><span></span></button>${html}</section>`).join("")}</div>
    ${orden.length ? `<p class="bal-reset"><button class="enlace" data-acc="balOrdenReset">Volver al orden original</button></p>` : ""}`;
}
const guardarOrdenBalance = () => { const ks = [...document.querySelectorAll(".bal-lista > .bal-sec")].map(x => x.dataset.bal); responder(ASC.WB, CLAVE_ORDEN_BAL, JSON.stringify(ks)); };
ACC.balOrdenReset = () => { responder(ASC.WB, CLAVE_ORDEN_BAL, ""); toast("Orden original del balance"); pintarDetalle(); };
document.addEventListener("pointerdown", e => {
  const asa = e.target.closest?.("[data-bal-asa]"); if (!asa || e.button > 0) return;
  const sec = asa.closest(".bal-sec"), lista = sec.parentElement, caja = sec.closest(".det-cuerpo"); e.preventDefault();
  const y0 = e.clientY, top0 = sec.getBoundingClientRect().top; let tr = 0, movido = false, yAhora = y0, auto = 0;
  sec.classList.add("arrastrando");
  const ubicar = () => {
    // Cambia de lugar al cruzar la mitad de la tarjeta vecina, y la tarjeta sigue al dedo
    const prev = sec.previousElementSibling, next = sec.nextElementSibling;
    if (next) { const r = next.getBoundingClientRect(); if (yAhora > r.top + r.height / 2) lista.insertBefore(next, sec); }
    if (prev) { const r = prev.getBoundingClientRect(); if (yAhora < r.top + r.height / 2) lista.insertBefore(sec, prev); }
    const base = sec.getBoundingClientRect().top - tr; tr = top0 + (yAhora - y0) - base; sec.style.transform = `translateY(${tr}px)`;
  };
  const rodar = () => {   // cerca del borde, la página se desplaza sola
    const r = caja?.getBoundingClientRect(); if (!r) return;
    const v = yAhora < r.top + 70 ? -14 : yAhora > r.bottom - 70 ? 14 : 0;
    if (v) { caja.scrollTop += v; ubicar(); } auto = requestAnimationFrame(rodar);
  };
  auto = requestAnimationFrame(rodar);
  const mover = ev => { yAhora = ev.clientY; if (Math.abs(yAhora - y0) > 4) movido = true; ubicar(); };
  const soltar = () => {
    cancelAnimationFrame(auto);
    removeEventListener("pointermove", mover); removeEventListener("pointerup", soltar); removeEventListener("pointercancel", soltar);
    sec.classList.remove("arrastrando"); sec.style.transform = "";
    if (movido) { guardarOrdenBalance(); toast("Orden del balance guardado"); }
  };
  // En la ventana (no en el asa): al mover la tarjeta en la página el navegador suelta la captura del puntero
  addEventListener("pointermove", mover); addEventListener("pointerup", soltar); addEventListener("pointercancel", soltar);
});
document.addEventListener("keydown", e => {
  const asa = e.target.closest?.("[data-bal-asa]"); if (!asa || !["ArrowUp", "ArrowDown"].includes(e.key)) return;
  e.preventDefault(); const sec = asa.closest(".bal-sec"), lista = sec.parentElement;
  if (e.key === "ArrowUp" && sec.previousElementSibling) lista.insertBefore(sec, sec.previousElementSibling);
  else if (e.key === "ArrowDown" && sec.nextElementSibling) lista.insertBefore(sec.nextElementSibling, sec);
  else return;
  asa.focus(); guardarOrdenBalance();
});
/** Los últimos 12 meses en barras (entró y salió), cada mes se abre con un toque. */
function ultimos12() {
  const hoyYm = iso(hoyFecha()).slice(0, 7);
  return [...Array(12).keys()].map(i => { const ym = ymMas(hoyYm, i - 11), [a, m] = ym.split("-").map(Number);
    return { etq: `${mayus(MESES[m - 1])} ${a}`, corto: MES_C[m - 1], sel: "m:" + ym, s: totalesDe(ym + "-"), actual: ym === hoyYm }; });
}
/** Los fijos, resumidos: cuánto entra y sale fijo cada mes y los más pesados; el detalle vive en «Mis cuentas fijas». */
function fijosResumen() {
  if (!window.fijosDatos) return "";
  const hoyYm = iso(hoyFecha()).slice(0, 7), l = fijosDatos().filter(x => activoEn(x, hoyYm));
  if (!l.length) return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">${ic("repetir")} Fijos de cada mes</h3><button class="btn mini" data-sel="fijos">Ver</button></div>
    <p class="suave" style="margin:6px 0 0">¿Pagas arriendo o recibes un salario? Al anotarlo en un día marca <b>Cada mes</b> y aparecerá solo cada mes.</p>`);
  const suma = t => l.filter(x => x.t === t).reduce((a, x) => a + Number(x.m), 0), ent = suma("ing"), sal = ["gas", "aho", "inv", "gen"].map(t => [t, suma(t)]);
  const salT = sal.reduce((a, x) => a + x[1], 0), queda = ent - salT, escala = Math.max(ent, salT) || 1;
  const clave = x => `${x.t}|${(x.n || x.c || "").trim().toLowerCase()}`, veces = l.reduce((m, x) => m.set(clave(x), (m.get(clave(x)) || 0) + 1), new Map());
  const nRep = [...veces.values()].filter(v => v > 1).length;
  const orden = ["ing", "gas", "aho", "inv", "gen"], top = [...l].sort((a, b) => orden.indexOf(a.t) - orden.indexOf(b.t) || b.m - a.m);   // todos: primero lo que entra, luego lo más pesado
  return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">${ic("repetir")} Fijos de cada mes</h3><button class="btn mini" data-sel="fijos">Ver y editar (${l.length})</button></div>
    ${nRep ? `<div class="fijos-antes fijos-rep">${ic("info")}<p>${nRep === 1 ? "Un fijo está repetido" : `${nRep} fijos están repetidos`} y se cuenta${nRep === 1 ? "" : "n"} dos veces. Ábrelos en «Ver y editar».</p></div>` : ""}
    <div class="fijos-res">
      <div><span>Entra cada mes</span><b class="t-ing">${plata(ent)}</b></div>
      <div><span>Sale cada mes</span><b class="t-gas">${plata(salT)}</b></div>
      <div><span>${queda >= 0 ? "Te queda" : "Te falta"}</span><b class="${queda < 0 ? "neg" : ""}">${plata(Math.abs(queda))}</b></div>
    </div>
    <div class="fijos-barra" role="img" aria-label="${sal.filter(x => x[1]).map(([t, v]) => `${ASC.TIPOS.find(y => y[0] === t)[2]} ${plata(v)}`).join(", ")}${queda > 0 ? `, queda ${plata(queda)}` : ""}">${sal.filter(x => x[1]).map(([t, v]) => `<i class="b-${t}" style="width:${(v / escala * 100).toFixed(2)}%" title="${ASC.TIPOS.find(y => y[0] === t)[2]}: ${plata(v)}"></i>`).join("")}${queda > 0 ? `<i class="libre" style="width:${(queda / escala * 100).toFixed(2)}%" title="Te queda ${plata(queda)}"></i>` : ""}</div>
    ${top.length ? `<ul class="fijos-top">${top.map(x => `<li><span class="pildora t-${x.t}">${ASC.TIPOS.find(y => y[0] === x.t)[2]}</span><span>${esc(x.n || catDe(x.t, x.c)?.[1] || "")}</span><small>día ${x.dia}</small><b>${plata(Number(x.m))}</b></li>`).join("")}</ul>` : ""}`);
}
/** Barras de ingresos y gastos por periodo (a escala, con su valor al pasar). */
function grafica(filas) {
  const max = Math.max(1, ...filas.flatMap(x => [x.s.ing, x.s.gas + x.s.aho + x.s.inv + x.s.gen]));
  if (!filas.some(x => x.s.n)) return "";
  const W = 100 / filas.length, rotula = filas.length <= 12 && !estado.ascOculto;
  return `<div class="asc-graf${rotula ? " con-datos" : ""}" role="img" aria-label="Ingresos y salidas por periodo">${filas.map(x => {
    const sal = x.s.gas + x.s.aho + x.s.inv + x.s.gen, hi = x.s.ing / max * 100, hs = sal / max * 100;
    const datos = rotula && (x.s.ing || sal) ? `<span class="asc-val" style="bottom:${Math.max(hi, hs).toFixed(1)}%">${x.s.ing ? `<b class="v-ing">${plataCorta(x.s.ing)}</b>` : ""}${sal ? `<b class="v-gas">${plataCorta(sal)}</b>` : ""}</span>` : "";
    return `<button class="asc-col" data-sel="${x.sel}" style="width:${W}%" title="${esc(x.etq)}: entró ${plata(x.s.ing)}, salió ${plata(sal)}">
      <span class="pila">${datos}<i class="b-ing" style="height:${hi.toFixed(1)}%"></i><i class="b-gas" style="height:${hs.toFixed(1)}%"></i></span><small>${esc(x.corto)}</small></button>`;
  }).join("")}</div>
    <p class="asc-ley"><span><i class="b-ing"></i>Entró</span><span><i class="b-gas"></i>Salió (gastos, ahorro e inversión)</span></p>`;
}
/** Migas de pan: siempre se puede subir al balance o bajar al día. */
function migasAsc(partes) {
  return `<nav class="migas" aria-label="Dónde estás">${partes.map(([t, sel], i) => i < partes.length - 1 ? `<button data-sel="${sel}">${esc(t)}</button> › ` : `<span>${esc(t)}</span>`).join("")}</nav>`;
}
/** ‹ › del periodo: van en la cabecera, junto al título (que ya dice la fecha), para no gastar una fila entera. */
const navPeriodo = (antes, despues, etq) => `<span class="asc-nav-cab" role="group" aria-label="Cambiar de periodo · ${esc(etq)}"><button class="rb" data-sel="${antes}" aria-label="Anterior" title="Anterior">${ic("izq")}</button><button class="rb" data-sel="${despues}" aria-label="Siguiente" title="Siguiente">${ic("der")}</button></span>`;
/** Desde la vista abierta, el registro del mismo periodo: el año, el mes o el día que estás mirando. */
const regDesdeSel = () => { const [t, a] = String(estado.sel || "").split(":"), hoy = iso(hoyFecha());
  return t === "a" ? ["anio", `${a}-01-01`] : t === "m" ? ["mes", `${a}-01`] : t === "d" ? ["dia", a] : ["mes", hoy]; };
const avAsc = () => av(ic("finanzas"), "var(--ok)");
const ymDe = (a, m) => `${a}-${String(m).padStart(2, "0")}`;

/* ---------- Pantallas ---------- */
/* ---------- Deshacer y rehacer en Ascenso financiero ----------
 * Cada cambio del libro (movimientos, fijos, deudas, activos, categorías…) guarda cómo estaba antes.
 * Los cambios hechos casi a la vez (un mismo clic) son un solo paso. Se recuerdan los últimos 60 en
 * este navegador, así se puede volver atrás aunque el aviso de «Deshacer» ya se haya ido. */
const HIST = { atras: [], adelante: [], aplicando: false, ultimo: 0 };
try { const h = JSON.parse(localStorage.getItem("suroute-fin-hist") || "{}"); HIST.atras = h.atras || []; HIST.adelante = h.adelante || []; } catch {}
const guardarHist = () => { try { localStorage.setItem("suroute-fin-hist", JSON.stringify({ atras: HIST.atras.slice(-60), adelante: HIST.adelante.slice(-60) })); } catch {} };
{
  const base = responder;
  responder = function (wb, clave, valor) {
    if (wb === ASC.WB && String(clave).startsWith("fin#") && !HIST.aplicando && clave !== "fin#pin" && clave !== "fin#bloqueo") {
      const antes = respuesta(clave) || "", despues = valor ? String(valor) : "";
      if (antes !== despues) {
        const ahora = Date.now(), paso = HIST.atras.at(-1);
        if (paso && ahora - HIST.ultimo < 600) { if (!paso.c.some(x => x.k === clave)) paso.c.push({ k: clave, a: antes }); }
        else HIST.atras.push({ t: ahora, c: [{ k: clave, a: antes }] });
        HIST.ultimo = ahora; HIST.adelante = []; if (HIST.atras.length > 60) HIST.atras.shift(); guardarHist();
      }
    }
    return base.apply(this, arguments);
  };
}
const queCambio = paso => { const k = paso.c.map(x => x.k);
  return k.some(x => x === "fin#deudas") ? "deudas" : k.some(x => x === "fin#activos") ? "activos" : k.some(x => x === "fin#fijos") ? "fijos" : k.some(x => x.startsWith("fin#mov#")) ? "movimientos" : "cambio"; };
function moverHist(desde, hacia, nombre) {
  const paso = desde.pop(); if (!paso) { toast(nombre === "deshacer" ? "No hay nada para deshacer" : "No hay nada para rehacer"); return; }
  HIST.aplicando = true;
  const inverso = { t: Date.now(), c: paso.c.map(x => ({ k: x.k, a: respuesta(x.k) || "" })) };
  try { [...paso.c].reverse().forEach(x => responder(ASC.WB, x.k, x.a)); } finally { HIST.aplicando = false; }
  hacia.push(inverso); guardarHist();
  toast(`${nombre === "deshacer" ? "Deshecho" : "Rehecho"}: ${queCambio(paso)}`); pintarDetalle(); pintarLista();
}
Object.assign(ACC, { ascDeshacer() { moverHist(HIST.atras, HIST.adelante, "deshacer"); }, ascRehacer() { moverHist(HIST.adelante, HIST.atras, "rehacer"); } });
document.addEventListener("keydown", e => {
  if (estado.sec !== "finanzas" || !(e.ctrlKey || e.metaKey) || e.key.toLowerCase() !== "z" || e.target.closest?.("input, textarea, select, [contenteditable]")) return;
  e.preventDefault(); e.shiftKey ? ACC.ascRehacer() : ACC.ascDeshacer();
});
const histAsc = () => `<button class="rb" data-acc="ascDeshacer" ${HIST.atras.length ? "" : "disabled"} aria-label="Deshacer el último cambio" title="Deshacer el último cambio (Ctrl+Z)">${ic("deshacer")}</button><button class="rb" data-acc="ascRehacer" ${HIST.adelante.length ? "" : "disabled"} aria-label="Rehacer" title="Rehacer (Ctrl+Shift+Z)">${ic("rehacer")}</button>`;
const ojoAsc = () => (estado.sel?.startsWith?.("r:") ? "" : (window.regBoton?.(...regDesdeSel()) || "") +
    `<button class="rb" data-acc="regImprimir" data-arg="${regDesdeSel().join(",")}" aria-label="Descargar este periodo" title="Descargar este periodo (PDF)">${ic("descargar")}</button>`) + histAsc() + (typeof bloqueoFin === "function" ? (bloqueoFin()
    ? `<button class="rb" data-acc="ascBloquearSalir" aria-label="Bloquear y salir" title="Bloquear y salir">${ic("candado")}</button>`
    : `<button class="rb" data-acc="ascProteger" aria-label="Proteger con PIN" title="Proteger con PIN">${ic("candado")}</button>`) : "") + `<button class="rb" data-acc="ascInforme" data-arg="${String(estado.sel || "").startsWith("m:") ? estado.sel.slice(2) : ""}" aria-label="Descargar el análisis (todo el periodo o los meses que elijas)" title="Descargar el análisis: un mes, varios o el año">${ic("descargar")}</button><button class="rb" data-acc="ascOjo" aria-label="${estado.ascOculto ? "Mostrar montos" : "Ocultar montos"}" title="${estado.ascOculto ? "Mostrar montos" : "Ocultar montos"}">${ic(estado.ascOculto ? "ojoNo" : "ojo")}</button>`;
DET["finanzas.b"] = () => {
  if (window.finBloqueado?.()) return pantallaBloqueo();
  const dias = diasConMovs(), hoyA = new Date().getFullYear();
  const anios = [...new Set([...dias.map(f => Number(f.slice(0, 4))), hoyA])].sort();
  const filas = anios.map(a => ({ etq: String(a), corto: String(a), sel: "a:" + a, s: totalesDe(a + "-"), actual: a === hoyA }));
  const t = sumar(dias.flatMap(movsDe));
  return cab(avAsc(), "Ascenso financiero", "Balance general · todos tus años", ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"]]) +
    (t.n ? "" : `<div class="aviso">${ic("finanzas")} Empieza por hoy: anota lo que entró y salió. Cada día suma al mes, cada mes al año y cada año a este balance.<button class="btn lleno" data-sel="d:${iso(hoyFecha())}" style="margin-left:auto">Registrar hoy</button></div>`) +
    seccionesBalance([
      ["registro", "Registro", `<button class="hoja asc-sube reg-entrada" data-sel="r:mes,${iso(hoyFecha())}"><span>Registro</span><b>Todo lo que anotaste, movimiento por movimiento</b><small>Por año, mes, semana o día · con las sumas de ingresos, gastos, ahorro e inversión</small>${ic("der")}</button>`],
      ["cifras", "Las cifras", cifras(t)],
      ["dona", "¿Qué hiciste con lo que entró?", donaDestino(t)],
      ["meses", "Tus últimos 12 meses", hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Tus últimos 12 meses</h3><span class="gr-cab-der"><span class="suave" style="font-size:13px">Toca un mes para abrirlo</span><button class="btn mini gr-ampliar" data-acc="grAmpliar" data-arg="meses" title="Ampliar la gráfica con indicadores de analista">${ic("pantallaCompleta")} Ampliar</button></span></div>${grafica(ultimos12()) || `<p class="suave">Cuando anotes movimientos verás aquí cada mes.</p>`}`)],
      ["grafica", "Gráfica del ascenso", window.graficaAcceso?.() || ""],
      ["anios", "Año por año", hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Año por año</h3><span class="gr-cab-der"><span class="suave" style="font-size:13px">Toca un año para ver sus meses</span><button class="btn mini gr-ampliar" data-acc="grAmpliar" data-arg="anios" title="Ampliar la gráfica con indicadores de analista">${ic("pantallaCompleta")} Ampliar</button></span></div>${anios.length > 1 ? grafica(filas) : ""}${tablaPeriodos(filas, "Año", t)}
      <p class="asc-pie">Patrimonio construido: <b>${plata(t.construido)}</b> en ahorro e inversión${t.tasa != null ? ` · ${Math.round(t.tasa * 100)} % de todo lo que entró` : ""}.</p>`)],
      ["salud", "Salud financiera", saludResumen("")],
      ["endeuda", "Nivel de endeudamiento", endeudamientoResumen()],
      ["deudas", "Salir de deudas", deudasResumen()],
      ["hitos", "Recuerdo de un hito", window.hitosRecuerdo?.() || ""],
      ["fijos", "Fijos de cada mes", fijosResumen()],
      ["mochilas", "Tus tres mochilas", mochilas(t)],
      ["categorias", "¿A dónde fue tu dinero?", porCategoria(t)],
      ["recortes", "¿Dónde recortar?", recortesHoja(hoyFecha().getFullYear())],
      ["privacidad", "Privacidad", privacidadHoja()],
      ["moneda", "Moneda", monedaHoja()],
    ]), "max-width:980px");
};
DET["finanzas.a"] = arg => {
  if (window.finBloqueado?.()) return pantallaBloqueo();
  const a = Number(arg) || new Date().getFullYear(), hoy = hoyFecha();
  const filas = [...Array(12).keys()].map(i => ({ etq: mayus(MESES[i]), corto: MES_C[i], sel: "m:" + ymDe(a, i + 1), s: totalesDe(ymDe(a, i + 1) + "-"), actual: a === hoy.getFullYear() && i === hoy.getMonth() }));
  const t = totalesDe(a + "-");
  return cab(avAsc(), String(a), "Ascenso financiero · el año mes a mes", navPeriodo("a:" + (a - 1), "a:" + (a + 1), String(a)) + ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], [String(a), ""]]) + cifras(t) +
    hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Mes a mes</h3><span class="suave" style="font-size:13px">Toca un mes para ver sus días</span></div>${grafica(filas)}${tablaPeriodos(filas, "Mes", t)}`) +
    (window.topesMesHoja?.(filas.map(f => f.sel.slice(2)), "Tus topes mes a mes") || "") +
    (window.hitosHoja?.(String(a), `Hitos de ${a}`) || "") + saludResumen(a + "-") + (window.bolsosHoja?.(String(a), t, a < hoy.getFullYear() ? 12 : a > hoy.getFullYear() ? 12 : hoy.getMonth() + 1, true) || "") + mochilas(t) + porCategoria(t) + recortesHoja(a), "max-width:980px");
};
DET["finanzas.m"] = arg => {
  if (window.finBloqueado?.()) return pantallaBloqueo();
  const [a, m] = arg.split("-").map(Number), ym = ymDe(a, m), hoyI = iso(hoyFecha());
  const dias = new Set(diasConMovs(true).filter(f => f.startsWith(ym)));
  if (hoyI.startsWith(ym)) dias.add(hoyI);
  const filas = [...dias].sort().map(f => { const d = deIso(f); return { etq: `${d.getDate()} · ${d.toLocaleDateString("es", { weekday: "short" })}`, corto: String(d.getDate()), sel: "d:" + f, s: sumar(movsDe(f)), actual: f === hoyI }; });
  const t = totalesDe(ym + "-"), pres = Math.abs(montoFin(respuesta(claveFinPresupuesto(ym)))), uso = pres ? t.gas / pres : null;
  const ant = m === 1 ? ymDe(a - 1, 12) : ymDe(a, m - 1), sig = m === 12 ? ymDe(a + 1, 1) : ymDe(a, m + 1);
  return cab(avAsc(), `${mayus(MESES[m - 1])} ${a}`, "Ascenso financiero · el mes día a día", navPeriodo("m:" + ant, "m:" + sig, `${mayus(MESES[m - 1])} ${a}`) + ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], [String(a), "a:" + a], [mayus(MESES[m - 1]), ""]]) + cifras(t) +
    hoja(`<h3 style="margin:0 0 8px">Presupuesto de gastos</h3>${campo("Lo máximo que quieres gastar este mes", `<input type="text" inputmode="decimal" data-resp="${FIN_WB}|${claveFinPresupuesto(ym)}" value="${esc(respuesta(claveFinPresupuesto(ym)))}" placeholder="Ej. ${plata(1500000)}">`)}
      ${uso != null ? `<div class="fin-pres"><div class="barra"><i style="width:${Math.min(100, uso * 100)}%;${uso > 1 ? "background:var(--peligro, #B3261E)" : ""}"></i></div><span class="suave">Gastaste ${plata(t.gas)} de ${plata(pres)}${uso > 1 ? " · te pasaste " + plata(t.gas - pres) : " · te quedan " + plata(pres - t.gas)}</span></div>` : ""}`) +
    `<button class="hoja asc-sube reg-entrada" data-sel="r:mes,${ym}-01"><span>Registro de ${MESES[m - 1]}</span><b>Ver cada movimiento, día por día</b><small>Entró ${plata(t.ing)} · gastos ${plata(t.gas)} · ahorro ${plata(t.aho)} · inversión ${plata(t.inv)}</small>${ic("der")}</button>` +
    hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Día a día</h3><span class="botones-mini">${movsPropiosMes(ant).length ? `<button class="btn mini" data-acc="ascTraerMes" data-arg="${ym}" title="Copia los movimientos de ${MESES[(m + 10) % 12]} al mismo día de ${MESES[m - 1]}; los fijos ya se repiten solos">${ic("copiar")} Traer de ${MESES[(m + 10) % 12]}</button>` : ""}${movsPropiosMes(ym).length ? `<button class="btn mini" data-acc="ascDuplicarMes" data-arg="${ym}" title="Copia los movimientos de ${MESES[m - 1]} al mismo día de ${MESES[m % 12]}; los fijos ya se repiten solos">${ic("copiar")} Duplicar al mes siguiente</button>` : ""}<button class="btn mini lleno" data-sel="d:${hoyI.startsWith(ym) ? hoyI : ym + "-01"}">${ic("mas")} Registrar</button></span></div>
      ${filas.length ? grafica(filas) + tablaPeriodos(filas, "Día", t) : `<p class="suave">Aún no hay movimientos en ${MESES[m - 1]}.</p>`}`) +
    (window.hitosHoja?.(ym, `Hitos de ${MESES[m - 1]}`) || "") + fijosHoja(ym) + (window.bolsosHoja?.(ym, t) || "") + mochilas(t) + porCategoria(t) + recortesHoja(a, m), "max-width:980px");
};
/** Lo disponible del mes hasta ese día (lo que entró en el mes menos lo que salió hasta ese día): un gasto del día no se mira solo. */
const dispHasta = f => sumar(diasConMovs().filter(d => d.startsWith(f.slice(0, 7)) && d <= f).flatMap(movsDe));
DET["finanzas.d"] = f => {
  if (window.finBloqueado?.()) return pantallaBloqueo();
  const d = deIso(f), a = d.getFullYear(), m = d.getMonth() + 1, ym = ymDe(a, m), movs = movsDe(f), s = sumar(movs), mes = totalesDe(ym + "-");
  const quienes = window.ambitoPersonas ? ambitoPersonas() : [];   // en pareja o en familia: ¿de quién es cada movimiento?
  const tipo = estado.ascTipo || "gas", deudasLista = window.deudasDatos ? deudasDatos().lista : [], metasLista = window.metasFinDatos ? metasFinDatos() : [];
  // Las metas a las que puede ir un movimiento: ahorro → ahorrar, inversión → invertir, Dar → dar, un gasto en Deudas → pagar una deuda
  const claseMov = x => x.t === "aho" ? "aho" : x.t === "inv" ? "inv" : x.t === "gen" ? "gen" : x.t === "ing" ? "gan" : x.t === "gas" && (x.c === "deudas" || x.d) ? "deu" : "";
  const metasDe = x => { const c = claseMov(x); return c ? metasLista.filter(m => (typeof claseMeta === "function" ? claseMeta(m.tipo) : "aho") === c || m.id === x.meta) : []; };
  const opc = t => window.opcionesBolsillo ? opcionesBolsillo(t, estado.ascCatNueva, true) : categorias(t).map(([c, n]) => `<option value="${c}" ${c === estado.ascCatNueva ? "selected" : ""}>${esc(n)}</option>`).join("");
  const sugeridos = window.conceptosDe ? conceptosDe(tipo, estado.ascCatNueva && categorias(tipo).some(x => x[0] === estado.ascCatNueva) ? estado.ascCatNueva : categorias(tipo)[0]?.[0]) : [];
  return cab(avAsc(), `${d.getDate()} de ${MESES[m - 1]}`, mayus(d.toLocaleDateString("es", { weekday: "long" })) + ` · ${a}`, navPeriodo("d:" + sumarDias(f, -1), "d:" + sumarDias(f, 1), `${d.getDate()} ${MES_C[m - 1]} ${a}`) + ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], [String(a), "a:" + a], [mayus(MESES[m - 1]), "m:" + ym], [String(d.getDate()), ""]]) +
    hoja(`${window.pagateAhoraHtml?.(f) || ""}<form class="asc-nuevo asc-compacto" data-form="ascMov" data-arg="${f}">
        <div class="seg" role="radiogroup" aria-label="Tipo de movimiento">${ASC.TIPOS.map(([k, , u]) => `<button type="button" role="radio" aria-checked="${tipo === k}" class="seg-b t-${k}" data-acc="ascTipo" data-arg="${k}"><i class="pt" aria-hidden="true"></i>${u}</button>`).join("")}</div>
        <div class="asc-fila-nueva">
          <label class="campo"><span>Monto</span><input name="monto" inputmode="decimal" autocomplete="off" placeholder="${plata(0)}" required aria-label="Monto"></label>
          <label class="campo"><span>Bolsillo <button type="button" class="enlace" data-acc="ascCrearCat" data-arg="${tipo}">+ Nuevo</button></span><select name="cat" data-acc-change="ascCatElegida">${opc(tipo)}</select></label>
          <label class="campo"><span>Concepto</span><input name="texto" maxlength="120" autocomplete="off" list="conceptosBol" placeholder="${{ ing: "Pago de la quincena", gas: "Mercado de la semana", aho: "Aporte al fondo", inv: "Curso de finanzas", gen: "Mercado para la señora Rosa" }[tipo]}"></label>
          ${quienes.length ? `<label class="campo asc-quien"><span>${esc(window.AMBITO?.quien || "¿De quién?")}</span><select name="quien" data-acc-change="ascQuienNuevo">${ambitoOpciones(estado.ascQuien)}</select></label>` : ""}
          <label class="asc-repite rep-tog" title="Se repite cada mes el día ${d.getDate()} (arriendo, salario, internet…)"><input type="checkbox" name="repite" aria-label="Se repite cada mes el día ${d.getDate()}">${ic("repetir")}<span class="rep-txt">Cada mes</span></label>
          <button class="btn lleno asc-agregar" type="submit" aria-label="Agregar">${ic("mas")}<span>Agregar</span></button>
        </div>${tipo === "aho" ? `<p class="res-info" id="resInfo"></p>` : ""}<datalist id="conceptosBol">${sugeridos.map(x => `<option value="${esc(x)}"></option>`).join("")}</datalist></form>
      <div class="asc-tabla"><table class="asc-movs"><thead><tr><th class="asa-col"><span class="oculto">Ordenar</span></th><th>Bolso</th><th>Bolsillo</th><th>Concepto</th><th class="num">Monto</th><th class="cada-mes" title="Se repite cada mes">${ic("repetir")}<span class="oculto">Se repite cada mes</span></th><th><span class="oculto">Recibos y quitar</span></th></tr></thead><tbody>
        ${movs.length ? movs.map(x => `<tr class="t-${x.t}${x.prog ? " prog" : ""}" data-mov="${esc(x.id)}"><td class="asa-col">${movs.length > 1 ? `<button type="button" class="asc-asa" data-mover-mov="${esc(x.id)}" data-dia="${f}" aria-label="Arrastrar para cambiar el orden (o usa las flechas)" title="Arrastrar para cambiar el orden">${ic("arrastrar")}</button>` : ""}</td><td><span class="pildora t-${x.t}">${ASC.TIPOS.find(y => y[0] === x.t)[2]}</span></td>
          <td><select data-acc-change="ascCat" data-arg="${f}|${x.id}" aria-label="Bolsillo">${[...categorias(x.t), ...(categorias(x.t).some(y => y[0] === x.c) ? [] : [catDe(x.t, x.c)])].map(([c, n]) => `<option value="${c}" ${c === x.c ? "selected" : ""}>${esc(n)}</option>`).join("")}</select></td>
          <td><input value="${esc(x.n || "")}" data-acc-change="ascNota" data-arg="${f}|${x.id}" maxlength="120" placeholder="Concepto" aria-label="Concepto">${x.t === "gas" && (x.c === "deudas" || x.d) && !x.ag && deudasLista.length ? `<select class="paga-deuda${x.d ? "" : " sin"}" data-acc-change="ascDeudaDe" data-arg="${f}|${x.id}" aria-label="Deuda que paga"><option value="">¿Qué deuda paga?</option>${deudasLista.map(y => `<option value="${y.id}" ${x.d === y.id ? "selected" : ""}>Paga: ${esc(y.nombre)}</option>`).join("")}</select>` : ""}${!x.ag && metasDe(x).length ? `<select class="paga-deuda${x.meta ? "" : " sin"}" data-acc-change="ascMetaDe" data-arg="${f}|${x.id}" aria-label="Meta financiera"><option value="">¿Para qué meta?</option>${metasDe(x).map(y => `<option value="${y.id}" ${x.meta === y.id ? "selected" : ""}>Meta: ${esc(y.nombre)}</option>`).join("")}</select>` : ""}${quienes.length && !x.ag ? `<select class="paga-deuda quien${x.q ? "" : " sin"}" data-acc-change="ascQuien" data-arg="${f}|${x.id}" aria-label="${esc(window.AMBITO?.quien || "¿De quién?")}">${ambitoOpciones(x.q)}</select>` : ""}</td>
          <td class="num"> <input class="num" inputmode="decimal" value="${esc(numAsc(x.m))}" data-acc-change="ascMonto" data-arg="${f}|${x.id}" aria-label="Monto"></td>
          <td class="cada-mes">${x.ag ? "" : `<label class="rep-tog" title="${x.prog ? "Programado: cuenta el día que llegue" : `Se repite cada mes el día ${d.getDate()}`}"><input type="checkbox" ${x.fx ? "checked" : ""} data-acc-change="ascRepite" data-arg="${f}|${x.id}" aria-label="Se repite cada mes el día ${d.getDate()}${x.prog ? " · programado: cuenta el día que llegue" : ""}">${ic("repetir")}</label>`}</td>
          <td class="acc-mov">${x.ag ? "" : `<button class="rb${x.r?.length ? " con" : ""}" data-acc="ascRecibos" data-arg="${f}|${x.id}" aria-label="Recibos (${x.r?.length || 0})" title="Recibos">${ic("adjunto")}${x.r?.length ? `<small>${x.r.length}</small>` : ""}</button>`}${`<button class="rb" data-acc="ascDuplicar" data-arg="${f}|${x.id}" aria-label="Duplicar al mes siguiente" title="Duplicar al mes siguiente">${ic("copiar")}</button>`}<button class="rb" data-acc="ascBorrar" data-arg="${f}|${x.id}" aria-label="Quitar este movimiento">${ic("borrar")}</button></td></tr>`).join("")
          : `<tr><td colspan="7" class="suave" style="padding:14px">Aún no hay movimientos este día. Anota el primero arriba: el monto y su categoría bastan.${window.avisoFijosAntes ? avisoFijosAntes(ym) : ""}</td></tr>`}
      </tbody>${movs.length ? `<tfoot>${(() => { const ac = dispHasta(f), sale = s.gas + s.aho + s.inv + s.gen; return `${sale > 0 ? `<tr class="t-dia"><th colspan="4" scope="row">Salió este día</th><td class="num">${plata(sale)}</td><td></td><td></td></tr>` : ""}
        <tr><th colspan="4" scope="row">Disponible del mes a este día <small class="suave">entró ${plata(ac.ing)} en ${MESES[m - 1]}</small></th><td class="num ${ac.disp < 0 ? "neg" : ""}">${plata(ac.disp)}</td><td></td><td></td></tr>`; })()}</tfoot>` : ""}</table></div>`) +
    (window.hitosHoja?.(f, "Hitos de este día") || window.hitoBoton?.(f) || "") +
    cifras({ ...s, disp: dispHasta(f).disp }) +
    `<button class="hoja asc-sube" data-sel="m:${ym}"><span>Así va ${MESES[m - 1]}</span><b class="${mes.disp < 0 ? "neg" : ""}">${plata(mes.disp)} disponible</b><small>Entró ${plata(mes.ing)} · salió ${plata(mes.gas + mes.aho + mes.inv + mes.gen)}</small>${ic("der")}</button>`, "max-width:980px");
};
/** La moneda en la que llevas tus cuentas. */
function monedaHoja() {
  const actual = ascMoneda();
  return hoja(`<h3 style="margin:0 0 4px">Moneda</h3><p class="suave" style="margin:0 0 10px">Se elige según tu país e idioma. Cámbiala si llevas tus cuentas en otra.</p>
    <select data-acc-change="ascMonedaElegir" aria-label="Moneda">${[...new Set([actual, ...ASC.MONEDAS])].map(c => `<option value="${c}" ${c === actual ? "selected" : ""}>${c} · ${esc(nombreMoneda(c))}</option>`).join("")}</select>`);
}

/* ---------- Lista ---------- */
LISTAS.finanzas = () => {
  if (window.finBloqueado?.()) return cabLista("Ascenso financiero", { buscar: false }) + `<div class="items">${item("b", av(ic("candado"), "var(--ok)"), "Privado", "", "Abre el libro con tu PIN")}</div>`;
  const hoyI = iso(hoyFecha()), ym = hoyI.slice(0, 7), a = new Date().getFullYear(), hoyS = sumar(movsDe(hoyI)), mesS = totalesDe(ym + "-");
  const anios = [...new Set([...diasConMovs().map(f => Number(f.slice(0, 4))), a])].sort((x, y) => y - x);
  let h = cabLista("Ascenso financiero", { buscar: false }) + `<div class="items">`;
  h += item("d:" + hoyI, av(hoyFecha().getDate(), "var(--ok)"), "Hoy", "", hoyS.n ? `${hoyS.n} ${hoyS.n === 1 ? "movimiento" : "movimientos"} · ${plata(dispHasta(hoyI).disp)} del mes` : "Anota lo que entró y salió");
  h += item("m:" + ym, av(MES_C[hoyFecha().getMonth()], "var(--ok)"), mayus(MESES[hoyFecha().getMonth()]), "", `${plata(mesS.disp)} disponible`);
  h += item("b", av(ic("plata"), "var(--ok)"), "Balance general", "", `Todos tus años · ${plata(sumar(diasConMovs().flatMap(movsDe)).construido)} construidos`);
  if (window.plan90Fin) { const p9 = plan90Fin(); const n = p9 ? p9.acciones.filter(a => p9.h?.[a.id]).length : 0;
    h += item("plan90", av(ic("ruta"), "var(--burdeos)"), "Plan de 90 días", "", p9 ? `${n} de ${p9.acciones.length} acciones hechas` : "Estabilizar, fortalecer y crecer"); }
  if (window.esperaFin) { const es = esperaFin();
    h += item("espera", av(ic("bolsa"), "var(--oro)"), "Lista de espera", "", es.listas ? `${es.listas} ${es.listas === 1 ? "lista" : "listas"} para decidir` : es.vivas.length ? `${es.vivas.length} en espera` : "Antes de comprar por impulso, espera"); }
  if (window.fugasFin) { const fg = fugasFin(); if (fg.meses) h += item("fugas", av(ic("buscar"), "var(--oro)"), "Detector de fugas", "", fg.mensual > 0 ? `Fugas: ${plata(Math.round(fg.mensual))} al mes` : "Sin fugas a la vista"); }
  if (window.fasesFin) { const ff = fasesFin(); h += item("fases", av(ic("bandera"), "var(--ok)"), "Tu expedición financiera", "", `Ciclo ${ff.ciclo} · fase ${ff.actual + 1} de 7: ${["Orientación", "Preparación", "Travesía", "Ascenso", "Culminación", "Contemplación", "Descenso"][ff.actual]}`); }
  if (window.ambitoResumen) h += item("ambito", av(ic("personas"), "var(--ok)"), window.AMBITO?.t || "¿De quién son estas finanzas?", "", ambitoResumen());
  if (window.ingresosResumen) h += item("ingresos", av(ic("crecer"), "var(--oro)"), "Tu camino de ingresos", "", ingresosResumen());
  if (window.invertirResumen) h += item("invertir", av(ic("grafica"), "var(--oro)"), "Inversiones accesibles", "", invertirResumen());
  if (window.escudoResumen) h += item("escudo", av(ic("escudo"), "var(--oro)"), "Escudo de protección", "", escudoResumen());
  if (window.intelResumen) h += item("intel", av(ic("aprende"), "var(--oro)"), "Inteligencia financiera", "", intelResumen());
  const sf = window.saludDe ? saludDe("") : null;
  h += item("grafica", av(ic("grafica"), "var(--ok)"), "Gráfica del ascenso", "", "Velas, barras y líneas por días, meses o años");
  h += item("salud", av(ic("salud"), "var(--ok)"), "Salud financiera", "", sf?.isf != null ? `ISF ${sf.isf} % · ${sf.nivel[0]}` : "Tus indicadores, mes a mes");
  const dd = window.deudasHoy ? deudasHoy() : [], debe = dd.reduce((a, x) => a + x.actual, 0);
  h += item("deudas", av(ic("deuda"), "var(--ok)"), "Salir de deudas", "", dd.length ? (debe > 0 ? `Debes ${plata(debe)} · ${dd.filter(x => x.actual > 0).length} por pagar` : "¡Sin deudas!") : "Tu plan con avalancha o bola de nieve");
  h += item("patrimonio", av(ic("flechasVert"), "var(--ok)"), "Activos y pasivos", "", "Tu patrimonio neto");
  if (window.metasFinResumen) { const mr = metasFinResumen(); h += item("metasfin", av(ic("alcancia"), "var(--ok)"), "Metas financieras", "", mr.n ? `${mr.n} ${mr.n === 1 ? "meta" : "metas"} · ${Math.round(mr.pct * 100)} % del total` : "Lo que quieres lograr con tu dinero"); }
  h += grupo("Años");
  anios.forEach(y => { const s = totalesDe(y + "-"); h += item("a:" + y, av(String(y).slice(2), "var(--ok)"), String(y), "", s.n ? `Entró ${plata(s.ing)} · ${plata(s.disp)} libre` : "Sin movimientos"); });
  h += grupo("Aprende");
  h += `<button class="item" data-acc="aprendeFinanzas">${av(ic("aprende"), "var(--burdeos)")}<span class="txt"><span class="t1"><span>Inteligencia financiera</span></span><span class="t2"><span>7 guías: de la base al ascenso</span></span></span></button>`;
  return h + `</div>`;
};

/* ---------- Acciones ---------- */
function cambiarMov(arg, cambio) {
  const [f, id] = arg.split("|"), xs = movsDe(f), x = xs.find(y => y.id === id); if (!x) return;
  if (x.ag) { Store.cambiar("agenda", f, { [x.ag]: "" }, BASES.agenda(f)); x.id = "m" + nuevoId(); delete x.ag; }   // pasa al libro de cuentas
  if (x.virtual) { x.id = "m" + nuevoId(); delete x.virtual; }                                                  // un fijo cambiado solo este mes
  cambio(x); guardarMovs(f, xs.filter(y => (!y.ag && !y.virtual) || y === x));
  return x;
}
window.cambiarMov = cambiarMov;
/** Para deshacer una duplicación: lo guardado del libro (días y fijos) antes de copiar. */
const respuestas2 = () => { const r = { [FIJOS]: respuesta(FIJOS) }; diasConMovs().forEach(f => { r[claveMov(f)] = respuesta(claveMov(f)); }); return r; };
function restaurar2(antes) {
  diasConMovs().forEach(f => { if (!(claveMov(f) in antes) && respuesta(claveMov(f))) responder(ASC.WB, claveMov(f), ""); });
  Object.entries(antes).forEach(([k, v]) => { if (respuesta(k) !== (v || "")) responder(ASC.WB, k, v || ""); });
  pintarDetalle();
}
/** El mismo día del mes siguiente (o su último día, si ese mes es más corto). */
function diaMesSiguiente(f) {
  const a = Number(f.slice(0, 4)), m = Number(f.slice(5, 7)), d = Number(f.slice(8)), a2 = m === 12 ? a + 1 : a, m2 = m === 12 ? 1 : m + 1;
  return `${ymDe(a2, m2)}-${String(Math.min(d, new Date(a2, m2, 0).getDate())).padStart(2, "0")}`;
}
/** Todos los movimientos del mes, en orden: los anotados, los fijos (también los programados) y los del registro de antes. */
function movsPropiosMes(ym) {
  const n = new Date(Number(ym.slice(0, 4)), Number(ym.slice(5, 7)), 0).getDate(), r = [];
  for (let d = 1; d <= n; d++) { const f = `${ym}-${String(d).padStart(2, "0")}`; movsDe(f).forEach(x => r.push([f, x])); }
  return r;
}
const copiaMov = x => ({ id: "m" + nuevoId(), t: x.t, m: x.m, c: x.c, n: x.n || "" });
/** Copia un movimiento al mismo día del mes siguiente. Un fijo no se duplica: su fila del mes siguiente
 *  queda igual a la de este mes (monto, categoría y concepto). Devuelve [fecha, "nuevo" | "igual"]. */
function duplicarUno(f, x, masivo = false) {
  const fijo = x.fx && fijosDatos().find(y => y.id === x.fx), ym2 = ymMas(f.slice(0, 7), 1);
  if (masivo) {
    // Al copiar un mes entero: un fijo que ya terminó (se paró o se reemplazó) no revive como movimiento suelto,
    // y no se copia algo que el mes siguiente ya tiene con el mismo concepto (por ejemplo, el sueldo de su fijo nuevo)
    if (x.fx && !(fijo && ym2 >= fijo.desde && (!fijo.hasta || ym2 <= fijo.hasta))) return [diaMesSiguiente(f), "omitido"];
    const concepto = (x.n || "").trim().toLowerCase();
    if (!x.fx && concepto && movsPropiosMes(ym2).some(([, y]) => y.t === x.t && (y.n || "").trim().toLowerCase() === concepto)) return [diaMesSiguiente(f), "igual"];
  }
  if (fijo && ym2 >= fijo.desde && (!fijo.hasta || ym2 <= fijo.hasta)) {
    const g = fechaFijo(fijo, ym2), ya = movsDe(g).find(y => y.fx === x.fx);
    if (ya && mismoMov(ya, x)) return [g, "igual"];
    if ((fijo.saltar || []).includes(ym2)) saltarFijo(x.fx, ym2, false);       // si ese mes se había quitado, vuelve
    const iguales = Number(x.m) === Number(fijo.m) && x.c === fijo.c && (x.n || "") === (fijo.n || "");
    const otros = movsGuardados(g).filter(y => y.fx !== x.fx);
    guardarMovs(g, iguales ? otros : [...otros, { ...copiaMov(x), fx: x.fx }]);   // igual al fijo: basta con el fijo
    return [g, "nuevo"];
  }
  const g = diaMesSiguiente(f), ya = movsGuardados(g);
  if (ya.some(y => mismoMov(x, y))) return [g, "igual"];
  guardarMovs(g, [...ya, copiaMov(x)]);
  return [g, "nuevo"];
}
const mismoMov = (a, b) => a.t === b.t && Number(a.m) === Number(b.m) && a.c === b.c && (a.n || "") === (b.n || "");
Object.assign(ACC, {
  ascOjo() { estado.ascOculto = !estado.ascOculto; pintarDetalle(); pintarLista(); },
  aprendeFinanzas() { ir("aprende"); estado.filtro = "finanzas"; pintarLista(); },
  /** Al elegir el bolsillo, el campo Concepto sugiere al escribir lo que ya se usó en él (lista del navegador, sin botones que carguen la página). */
  ascCatElegida(el) {
    // Reserva del año: un gasto previsto (pv:) llena el monto que toca este mes; uno común que aún no está (pvn:) se prevé ahí mismo
    if (el.value.startsWith("pvn:")) { const antes = estado.ascCatNueva; ACC.resDiaNuevo(el, el.value.slice(4), antes); return; }
    if (el.value.startsWith("pv:")) { window.elegirReservaDia?.(el.value.slice(3)); return; }
    const ri = el.form.querySelector("#resInfo"); if (ri) ri.innerHTML = "";
    estado.ascCatNueva = el.value; const f = el.form, l = window.conceptosDe ? conceptosDe(estado.ascTipo || "gas", el.value) : [];
    const dl = f.querySelector("#conceptosBol"); if (dl) dl.innerHTML = l.map(x => `<option value="${esc(x)}"></option>`).join("");
  },
  ascConcepto(el, txt) { const i = el.closest("form")?.querySelector('[name="texto"]'); if (i) { i.value = txt; i.focus(); } },
  ascTipo(_, t) { estado.ascTipo = t; pintarDetalle(); document.querySelector('.asc-nuevo [name="monto"]')?.focus(); },
  ascCat(el, arg) { cambiarMov(arg, x => { x.c = el.value; }); },
  /** Marca qué deuda paga este movimiento (si es un fijo, también en los demás meses). */
  ascDeudaDe(el, arg) {
    const [f, id] = arg.split("|"), x = movsDe(f).find(y => y.id === id); if (!x) return;
    if (x.fx) vincularPagos("fx:" + x.fx, el.value); else { const dd = deudasDatos(), deuda = dd.lista.find(y => y.id === el.value); if (deuda && !deuda.desde) { fijarSaldo(deuda); guardarDeudas(dd); } cambiarMov(arg, y => { if (el.value) y.d = el.value; else delete y.d; }); }
    toast(el.value ? `Pago de ${deudasDatos().lista.find(y => y.id === el.value)?.nombre}${x.fx ? " (cada mes)" : ""}` : "Sin deuda asignada"); pintarDetalle();
  },
  ascNota(el, arg) { cambiarMov(arg, x => { x.n = el.value.trim(); }); },
  ascRepite(el, arg) {
    const [f, id] = arg.split("|"), x = movsDe(f).find(y => y.id === id), dia = Number(f.slice(8)); if (!x) return;
    if (x.ag) { el.checked = false; return; }
    if (el.checked) { repetirMov(f, x, true); toast(`Se repite cada mes el día ${dia}: aparece en los demás meses y puedes cambiarlo en cualquiera`); }
    else { repetirMov(f, x, false); toast("Ya no se repite desde el próximo mes; este mes queda anotado"); }
    pintarDetalle();
  },
  ascMonto(el, arg) { const v = Math.abs(montoFin(el.value)); if (!v) { toast("Escribe un monto mayor que cero"); pintarDetalle(); return; } cambiarMov(arg, x => { x.m = v; }); },
  ascBorrar(_, arg) {
    const [f, id] = arg.split("|"), xs = movsDe(f), x = xs.find(y => y.id === id); if (!x) return;
    if (x.ag) Store.cambiar("agenda", f, { [x.ag]: "" }, BASES.agenda(f));
    else if (!x.virtual) guardarMovs(f, xs.filter(y => y.id !== id));
    if (x.fx) saltarFijo(x.fx, f.slice(0, 7));          // un fijo quitado: este mes no se cobra
    toast(x.fx ? "Quitado solo este mes; sigue fijo los demás" : "Movimiento quitado", { accion: "Deshacer", alHacer: () => {
      if (x.fx) saltarFijo(x.fx, f.slice(0, 7), false);
      if (x.ag) Store.cambiar("agenda", f, { [x.ag]: String(x.m) }, BASES.agenda(f)); else if (!x.virtual) guardarMovs(f, [...movsGuardados(f), x]); } });
  },
  ascDuplicar(_, arg) {
    const [f, id] = arg.split("|"), x = movsDe(f).find(y => y.id === id); if (!x) return;
    const antes = respuestas2(), [g, r] = duplicarUno(f, x), dg = deIso(g);
    toast(r === "igual" ? `Ya estaba igual el ${dg.getDate()} de ${MESES[dg.getMonth()]}` : `Copiado al ${dg.getDate()} de ${MESES[dg.getMonth()]}`,
      r === "igual" ? { accion: "Ver", alHacer: () => elegir("d:" + g) } : { accion: "Deshacer", alHacer: () => restaurar2(antes) });
    pintarDetalle();
  },
  ascDuplicarMes(_, ym) {
    const antes = respuestas2(); let nuevos = 0, iguales = 0;
    movsPropiosMes(ym).forEach(([f, x]) => { const [, r] = duplicarUno(f, x, true); if (r === "nuevo") nuevos++; else if (r === "igual") iguales++; });
    const m2 = MESES[Number(ym.slice(5, 7)) % 12];
    if (!nuevos) { toast(`Todo ya estaba igual en ${m2}`); return; }
    toast(`Copiados a ${m2}: ${nuevos} ${nuevos === 1 ? "movimiento" : "movimientos"}${iguales ? ` (${iguales} ya estaban)` : ""}`, { accion: "Deshacer", alHacer: () => restaurar2(antes) });
    pintarDetalle();
  },
  /** Trae a [ym] los movimientos del mes anterior, cada uno en su mismo día (igual que «Duplicar al mes siguiente» desde ese mes). */
  ascTraerMes(el, ym) { ACC.ascDuplicarMes(el, ymMas(ym, -1)); },
  ascMonedaElegir(el) { responder(ASC.WB, "fin#moneda", el.value); toast(`Tus cuentas quedan en ${nombreMoneda(el.value)}`); },
});
window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  ascMov(form, datos, texto) {
    const f = form.dataset.arg, m = Math.abs(montoFin(datos.get("monto")));
    if (!m) { toast("Escribe el monto"); form.querySelector('[name="monto"]').focus(); return; }
    const t = estado.ascTipo || "gas", q = window.ambitoPersonal?.() === false ? String(datos.get("quien") || "") : "";
    // Un gasto de la Reserva del año elegido en el selector: el bolsillo es la Reserva y el ahorro suma a lo apartado
    const catSel = String(datos.get("cat") || ""), pv = t === "aho" && catSel.startsWith("pv:") ? catSel.slice(3) : "";
    if (pv || catSel.startsWith("pvn:")) datos.set("cat", "reserva");
    if (datos.get("repite")) {                          // fijo: aparece solo cada mes en este día
      const l = fijosDatos(); l.push({ id: "f" + nuevoId(), t, m, c: datos.get("cat") || "otro", n: texto, dia: Number(f.slice(8)), desde: f.slice(0, 7), hasta: "", saltar: [], ...(q ? { q } : {}) });
      guardarFijos(l); form.reset(); toast(`Quedó fijo: ${plata(m)} cada mes el día ${Number(f.slice(8))}`);
    } else {
      guardarMovs(f, [...movsGuardados(f), { id: "m" + nuevoId(), t, m, c: datos.get("cat") || "otro", n: texto, ...(q ? { q } : {}), ...(pv ? { pv } : {}) }]);
      if (pv) window.reservaAbono?.(pv, m, f);
      // Págate primero: el día que entra la plata, antes de gastar, se ofrece apartar tu parte con un toque
      if (t === "ing" && window.pagateAhoraHtml) { estado.pagateAhora = { f, m }; setTimeout(() => { pintarDetalle(); document.querySelector('[data-acc="pagateApartar"]')?.focus(); }, 0); }
      form.reset(); toast(window.meAlcanza?.(f.slice(0, 7), t, datos.get("cat") || "otro") || `${ASC.TIPOS.find(y => y[0] === t)[2]} de ${plata(m)} anotado`); }
    setTimeout(() => document.querySelector('.asc-nuevo [name="monto"]')?.focus(), 50);
  },
});

/* La tabla se abre con Enter igual que con un clic (como una hoja de cálculo) */
document.addEventListener("keydown", e => { if (e.key === "Enter" && e.target.matches?.(".asc-tabla tr[data-sel]")) { e.preventDefault(); e.target.click(); } });

/** Para el día (Hoy) y el balance del mes: un resumen que lleva al módulo. */
window.ascResumenDia = function (f) {
  const movs = movsDe(f), s = sumar(movs), plata = window.plataFuera || globalThis.plata;
  return `<section class="hoja sec-dia" id="sd-finanzas" data-sd="finanzas">` + cabSec("finanzas", "Control financiero", "Lo que entró y salió hoy.", `<button class="btn mini" data-ir="finanzas" data-arg="d:${f}">${movs.length ? "Ver y anotar" : "Anotar"}</button>`) + (`
    ${movs.length ? `<div class="asc-mini">${movs.slice(0, 5).map(x => `<span class="pildora t-${x.t}">${ASC.TIPOS.find(y => y[0] === x.t)[2]}</span><span>${esc(x.n || catDe(x.t, x.c)?.[1] || "")}</span><span class="num">${plata(x.m)}</span>`).join("")}</div>
      <p class="fin-libre">Disponible hoy <b class="${s.disp < 0 ? "neg" : ""}">${plata(s.disp)}</b></p>` : `<p class="suave" style="margin:0">Anota lo que entró y salió hoy. En Ascenso financiero se suma al mes, al año y a tu balance general.</p>`}`) + `</section>`;
};
window.ascResumenMes = function (a, m) {
  const ym = ymDe(a, m), t = totalesDe(ym + "-");
  if (window.ocultarFuera?.()) return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Finanzas del mes</h3><button class="btn mini" data-ir="finanzas" data-arg="m:${ym}">${ic("finanzas")} Abrir</button></div><p class="suave" style="margin:6px 0 0">Tus montos están ocultos. Ábrelas en Ascenso financiero.</p>`);
  return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Finanzas del mes</h3><button class="btn mini" data-ir="finanzas" data-arg="m:${ym}">${ic("finanzas")} Abrir</button></div>
    ${t.n ? cifras(t) + (t.tasa != null ? `<p class="fin-libre">Ahorro e inversión: <b>${Math.round(t.tasa * 100)} %</b> de lo que entró</p>` : "") : `<p class="suave" style="margin:6px 0 0">Aún no hay movimientos en ${MESES[m - 1]}.</p>`}`);
};


/* ---------- Ordenar las filas del día: arrastrar el asa (mouse o dedo) o con las flechas del teclado ---------- */
{
  let arr = null;
  const filas = tb => [...tb.querySelectorAll("tr[data-mov]")];   // los de un día, los activos o los pasivos
  document.addEventListener("pointerdown", e => {
    const asa = e.target.closest?.(".asc-asa"); if (!asa || e.button > 0) return;
    const tr = asa.closest("tr"), tb = tr.parentElement;
    e.preventDefault(); asa.setPointerCapture?.(e.pointerId);
    arr = { asa, tr, tb, f: asa.dataset.orden || "dia:" + asa.dataset.dia, y0: e.clientY, antes: filas(tb).map(x => x.dataset.mov).join() };
    tr.classList.add("arrastrando"); document.body.classList.add("ordenando");
  });
  document.addEventListener("pointermove", e => {
    if (!arr) return;
    const { tr, tb } = arr;
    tr.style.transform = `translateY(${e.clientY - arr.y0}px)`;
    // Cuando el centro pasa sobre otra fila, la fila se mueve ahí y las demás se apartan
    const otras = filas(tb).filter(x => x !== tr);
    const destino = otras.find(x => { const r = x.getBoundingClientRect(); return e.clientY > r.top && e.clientY < r.bottom; });
    if (!destino) return;
    const r = destino.getBoundingClientRect(), antesDe = e.clientY < r.top + r.height / 2;
    const ref = antesDe ? destino : destino.nextElementSibling;
    if (ref === tr || (ref && ref.previousElementSibling === tr && !antesDe)) return;
    const top0 = tr.getBoundingClientRect().top;
    tb.insertBefore(tr, ref);
    arr.y0 += tr.getBoundingClientRect().top - top0;
    tr.style.transform = `translateY(${e.clientY - arr.y0}px)`;
  });
  const soltar = () => {
    if (!arr) return;
    const { tr, tb, f, antes } = arr; arr = null;
    tr.style.transform = ""; tr.classList.remove("arrastrando"); document.body.classList.remove("ordenando");
    const ids = filas(tb).map(x => x.dataset.mov);
    if (ids.join() !== antes) guardarOrden(f, ids);
  };
  document.addEventListener("pointerup", soltar); document.addEventListener("pointercancel", soltar);
  document.addEventListener("keydown", e => {
    const asa = e.target.closest?.(".asc-asa"); if (!asa || e.target !== asa) return;
    const paso = { ArrowUp: -1, ArrowDown: 1 }[e.key]; if (!paso) return;
    e.preventDefault();
    const tb = asa.closest("tbody"), ids = filas(tb).map(x => x.dataset.mov), i = ids.indexOf(asa.dataset.moverMov), j = i + paso;
    if (j < 0 || j >= ids.length) return;
    [ids[i], ids[j]] = [ids[j], ids[i]]; guardarOrden(asa.dataset.orden || "dia:" + asa.dataset.dia, ids);
    requestAnimationFrame(() => document.querySelector(`.asc-asa[data-mover-mov="${CSS.escape(ids[j])}"]`)?.focus());
  });
}
