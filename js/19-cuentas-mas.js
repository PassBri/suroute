/** Un porcentaje con coma decimal y hasta 2 decimales: 17,26 (no 17.26). */
const numPct = v => Number(v).toLocaleString("es-CO", { maximumFractionDigits: 2 });
window.numPct = numPct;
"use strict";
/** «Hogar sano» cuando las cuentas son de varios; «finanzas sanas» cuando son solo de una persona (83-ambito.js). */
const ambT = s => window.ambitoTexto ? ambitoTexto(s) : s;
/* ======================================================================
 * Ascenso financiero, segunda parte (igual que en la app, domain/model/Cuentas.kt y Deudas.kt):
 * categorías propias, salud financiera, salir de deudas, privacidad con capas de seguridad y recibos.
 * Todo se guarda como respuestas del workbook "finanzas":
 *   fin#cats        → { ing|gas|aho|inv: [{ c, n, mo }] }   categorías creadas por la persona
 *   fin#mochilas    → { categoría: "verde"|"amarilla" }     gastos que la persona pasó a otra mochila
 *   fin#deudas      → { metodo: "avalancha"|"bola", extra, lista: [{ id, nombre, saldo, tasa, minimo }] }
 *   fin#visibilidad → "privada" (por defecto) | "publica"
 *   fin#bloqueo     → "1" si el módulo se abre con PIN (web) o huella/rostro (app)
 *   fin#pin         → "sal.hash" (PBKDF2-SHA256) del PIN de la web
 *   fin#ocultar     → "1" oculta los montos fuera del módulo (Hoy, planificador, Mi ruta)
 * Los recibos van en cada movimiento (r: [{ id, nom, tipo, ruta }]) y el archivo en el depósito privado
 * "recibos" (carpeta de la cuenta, enlaces temporales); sin cuenta en la nube, en este navegador.
 * ====================================================================== */

/* ---------- Categorías propias ---------- */
/** La tasa que escribe la persona es efectiva anual (E.A., como la informan los bancos en Colombia): su equivalente mensual. */
function tasaMes(ea) { const t = Number(ea) || 0; return t > 0 ? Math.pow(1 + t / 100, 1 / 12) - 1 : 0; }
/** El ahorro y la inversión anotados en el libro cuentan como activo solo si la persona no escribió ya el saldo de sus
 *  cuentas e inversiones en Activos (si lo escribió, manda ese saldo: así no se cuenta dos veces). Igual en Android e iPhone. */
function ledgerSuma(activos) { return !(activos || []).some(x => (x.tipo === "liquidez" || x.tipo === "inversion") && (Number(x.valor) || 0) > 0); }
function catsPropias() { try { return JSON.parse(respuesta("fin#cats") || "{}") || {}; } catch { return {}; } }
/** Las categorías de un tipo: las de siempre (sin "otro") + las propias + "otro" al final. */
function categorias(t, conQuitadas = false) {
  const base = ASC.CAT[t], otro = base.find(x => x[0] === "otro"), fuera = conQuitadas ? [] : bolsillosQuitados(t);
  const propias = (catsPropias()[t] || []).map(x => [x.c, x.n, t === "gas" ? (x.mo || "amarilla") : undefined]);
  const todas = [...base.filter(x => x[0] !== "otro"), ...propias, otro].filter(x => !fuera.includes(x[0]));
  if (t !== "gas") return todas;
  // La mochila de cada gasto la puede cambiar la persona (fin#mochilas: { categoría: "verde" | "amarilla" })
  const mo = mochilasPropias();
  return todas.map(x => mo[x[0]] ? [x[0], x[1], mo[x[0]]] : x);
}

function mochilasPropias() { try { return JSON.parse(respuesta("fin#mochilas") || "{}") || {}; } catch { return {}; } }
/** Pasar una categoría de gasto a otra mochila (verde o amarilla). Volver a la de siempre la quita de la lista. */
function moverCategoria(c, mochila) {
  const mo = mochilasPropias(), base = ASC.CAT.gas.find(x => x[0] === c)?.[2], propia = (catsPropias().gas || []).find(x => x.c === c);
  const deSiempre = base || propia?.mo || "amarilla";
  if (mochila === deSiempre) delete mo[c]; else mo[c] = mochila === "verde" ? "verde" : "amarilla";
  responder(ASC.WB, "fin#mochilas", Object.keys(mo).length ? JSON.stringify(mo) : "");
}
ACC.ascMochila = async (el, c) => { moverCategoria(c, el.value); const n = categorias("gas").find(x => x[0] === c)?.[1] || "La categoría";
  toast(`${n} ahora va en la mochila ${el.value}`); estado.mochAbierta = el.value; pintarDetalle(); };
ACC.ascMochAbrir = (_, k) => { estado.mochAbierta = estado.mochAbierta === k ? null : k; pintarDetalle(); };
function crearCategoria(t, nombre, mochila) {
  const n = String(nombre || "").trim().slice(0, 40); if (!n) return null;
  const c = "u_" + n.toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/[^a-z0-9]+/g, "_").replace(/^_|_$/g, "").slice(0, 24);
  const todas = catsPropias(); todas[t] = todas[t] || [];
  if (window.bolsillosQuitados?.(t).includes(c)) window.guardarQuitados?.(t, bolsillosQuitados(t).filter(y => y !== c));   // volver a crear uno eliminado lo recupera
  if (!categorias(t, true).some(x => x[0] === c)) todas[t].push({ c, n, ...(t === "gas" ? { mo: mochila === "verde" ? "verde" : "amarilla" } : {}) });
  responder(ASC.WB, "fin#cats", JSON.stringify(todas));
  return c;
}

/* ---------- Deudas: salir con un método (libro 3, Cargas financieras). Igual que Deudas.kt en la app ---------- */
/** [clave, nombre, idea en una línea, cómo ordena] */
const METODOS_DEUDA = [
  ["avalancha", "Avalancha", "Primero la de interés más alto: pagas menos intereses en total."],
  ["bola", "Bola de nieve", "Primero la más pequeña: victorias rápidas que te mantienen en el camino."],
  ["flujo", "Flujo de caja", "Primero la que libera más cuota por cada peso que pagas (saldo ÷ mínimo): respiras antes cada mes."],
  ["hibrido", "Híbrido", "Primero las que puedes cerrar en 3 meses o menos; después, avalancha."],
  ["propio", "Mi orden", "Tú decides el orden con las flechas: por ejemplo, la que más te pesa."],
];
function deudasDatos() {
  try { const d = JSON.parse(respuesta("fin#deudas") || "{}"); return { metodo: METODOS_DEUDA.some(m => m[0] === d.metodo) ? d.metodo : "avalancha", extra: Number(d.extra) || 0, lista: Array.isArray(d.lista) ? d.lista : [] }; }
  catch { return { metodo: "avalancha", extra: 0, lista: [] }; }
}
const guardarDeudas = d => responder(ASC.WB, "fin#deudas", d.lista.length || d.extra ? JSON.stringify(d) : "");
/* ---------- Pagos de cada deuda ----------
 * Un movimiento del libro paga una deuda cuando la nombra (d): los anotados con «Pagar», los que la persona
 * marca en el día o en «Tus pagos de deudas» y los fijos marcados (cada mes). El saldo de una deuda es el de
 * la fecha en que se anotó o se corrigió (desde): solo los pagos posteriores lo bajan, así los pagos viejos que
 * ya estaban descontados en el extracto no se restan dos veces. Su cuota, si no se escribió, es lo que se le
 * pagó el último mes con pagos anotados. */
function pagosDeDeudas() {
  const hoyI = iso(hoyFecha()), r = [];
  diasConMovs().forEach(f => { if (f <= hoyI) movsDe(f).forEach(x => { if (x.t === "gas" && !x.prog) r.push([f, x]); }); });
  return r;
}
const tsMov = x => Number(String(x.id || "").replace(/\D/g, "")) || 0;
const cuentaParaSaldo = (deuda, f, x) => !deuda.desde || f > deuda.desde || (f === deuda.desde && tsMov(x) > (Number(deuda.desdeT) || 0));
function pagadoDe(id, pagos = pagosDeDeudas()) {
  const deuda = deudasDatos().lista.find(y => y.id === id) || {};
  // Lo que baja el saldo: lo que fue a capital (cap) si se anotó; si no, todo el pago
  return pagos.reduce((s, [f, x]) => s + (x.d === id && cuentaParaSaldo(deuda, f, x) ? Number(x.cap ?? x.m) || 0 : 0), 0);
}
function cuotaVinculada(id, pagos = pagosDeDeudas()) {
  const porMes = {}; pagos.forEach(([f, x]) => { if (x.d === id) porMes[f.slice(0, 7)] = (porMes[f.slice(0, 7)] || 0) + (Number(x.m) || 0); });
  const ult = Object.keys(porMes).sort().at(-1); return ult ? porMes[ult] : 0;
}
const saldoHoy = (x, pagos) => Math.max(0, (Number(x.saldo) || 0) - pagadoDe(x.id, pagos));
function deudasHoy() {
  const pagos = pagosDeDeudas();
  return deudasDatos().lista.map(x => { const propio = Number(x.minimo) || 0, cuota = propio ? 0 : cuotaVinculada(x.id, pagos);
    const h = { ...x, minimoPropio: propio, minimo: propio || cuota, cuotaAuto: !propio && cuota > 0, pagado: pagadoDe(x.id, pagos), actual: saldoHoy(x, pagos),
      nPagos: pagos.filter(([, y]) => y.d === x.id).length };
    h.avance = avanceCredito(h, pagos); return h; });
}
/**
 * El avance de un crédito por cuotas: cuántas lleva (las que escribió la persona más los meses con pagos anotados
 * después), cuántas faltan y en qué mes termina, y de lo pagado cuánto fue a capital y cuánto a intereses.
 * El monto prestado, si no se escribió, sale de la cuota, la tasa y el número de cuotas (amortización francesa).
 */
function avanceCredito(x, pagos) {
  const n = Math.round(Number(x.cuotas) || 0); if (!n) return null;
  const meses = new Set(pagos.filter(([f, y]) => y.d === x.id && !y.ab && (!x.pagadasF || f > x.pagadasF || (f === x.pagadasF && tsMov(y) > (Number(x.pagadasT) || 0)))).map(([f]) => f.slice(0, 7)));
  const k = Math.min(n, Math.round(Number(x.pagadas) || 0) + meses.size), c = Number(x.minimo) || 0, r = tasaMes(x.tasa);
  const prestado = Number(x.prestado) || (c ? (r ? c * (1 - Math.pow(1 + r, -n)) / r : c * n) : 0);
  // Capital pagado: con el monto prestado escrito, lo prestado menos lo que se debe hoy; si es estimado, la tabla de amortización
  const saldoK = r ? prestado * Math.pow(1 + r, k) - c * (Math.pow(1 + r, k) - 1) / r : prestado - c * k;
  const pagadoTotal = k * c, capital = prestado ? Math.min(pagadoTotal, Math.max(0, prestado - (Number(x.prestado) ? x.actual : saldoK))) : 0, intereses = Math.max(0, pagadoTotal - capital);
  const faltan = n - k, d = new Date(); d.setDate(1); d.setMonth(d.getMonth() + faltan);
  return { n, k, faltan, fin: `${MESES[d.getMonth()]} de ${d.getFullYear()}`, pagadoTotal, capital, intereses, prestado, estimado: !Number(x.prestado) };
}
/** El saldo de hoy pasa a ser el punto de partida: los pagos de antes ya no lo vuelven a bajar. */
function fijarSaldo(x, v = saldoHoy(x)) { x.saldo = Math.max(0, v); x.desde = iso(hoyFecha()); x.desdeT = nuevoId(); }

/**
 * El plan mes a mes: cada deuda suma su interés, se pagan los mínimos y todo lo que sobra (el extra y
 * los mínimos de las deudas ya pagadas) va a la deuda elegida por el método. Igual que Deudas.plan en la app.
 */
function planDeudas(lista, metodo, extra) {
  const ds = lista.filter(x => x.actual > 0.005).map((x, k) => ({ id: x.id, b: x.actual, r: tasaMes(x.tasa), min: Number(x.minimo) || 0, fin: 0, k }));
  const minimos = metodo === "minimos", total = () => ds.reduce((a, d) => a + Math.max(0, d.b), 0);
  const ordenar = {
    avalancha: (a, b) => b.r - a.r || a.b - b.b,
    bola: (a, b) => a.b - b.b,
    flujo: (a, b) => (a.min > 0 ? a.b / a.min : Infinity) - (b.min > 0 ? b.b / b.min : Infinity) || b.r - a.r,
    hibrido: (a, b) => { const q = d => d.b <= 3 * (d.min + Math.max(0, extra)); return (q(b) - q(a)) || (q(a) ? a.b - b.b : b.r - a.r || a.b - b.b); },
    propio: (a, b) => a.k - b.k,
  }[metodo] || ((a, b) => b.r - a.r);
  let mes = 0, interes = 0; const serie = [total()], pago1 = {}, intDe = {}, pagos = [];
  const serieDe = Object.fromEntries(ds.map(d => [d.id, [d.b]]));   // lo que se debe de cada deuda al final de cada mes (para la gráfica apilada)
  while (ds.some(d => d.b > 0.005) && mes < 600) {
    mes++;
    const intMes = {};
    ds.forEach(d => { if (d.b > 0.005) { const i = d.b * d.r; d.b += i; interes += i; intDe[d.id] = (intDe[d.id] || 0) + i; intMes[d.id] = i; } });
    const prev = Object.fromEntries(ds.map(d => [d.id, d.b]));
    const antes = mes === 1 ? Object.fromEntries(ds.map(d => [d.id, d.b])) : null;
    // Solo mínimos: cada deuda paga su cuota y nada más; con un método, lo que sobra rueda a la siguiente
    let bolsa = minimos ? 0 : Math.max(0, extra);
    ds.forEach(d => { if (d.b > 0.005) { const p = Math.min(d.min, d.b); d.b -= p; if (!minimos) bolsa += d.min - p; } else if (!minimos) bolsa += d.min; });
    for (const d of ds.filter(d => d.b > 0.005).sort(ordenar)) { if (bolsa <= 0.005) break; const p = Math.min(bolsa, d.b); d.b -= p; bolsa -= p; }
    if (antes) ds.forEach(d => { pago1[d.id] = antes[d.id] - d.b; });
    // Lo que recibe cada deuda este mes (para el calendario mes a mes), con su interés ya sumado
    if (mes <= 120) pagos.push({ por: Object.fromEntries(ds.map(d => [d.id, Math.max(0, (prev[d.id] ?? 0) - d.b)])), int: intMes, saldo: total() });
    ds.forEach(d => { if (d.b <= 0.005 && !d.fin) d.fin = mes; });
    serie.push(total());
    ds.forEach(d => serieDe[d.id].push(Math.max(0, d.b)));
  }
  const libre = !ds.some(d => d.b > 0.005);
  return { meses: libre ? mes : null, interes, serie, serieDe, pago1, intDe, pagos, fin: Object.fromEntries(ds.map(d => [d.id, d.fin || null])) };
}
const mesesDespues = n => { const d = new Date(); d.setDate(1); d.setMonth(d.getMonth() + n); return `${MESES[d.getMonth()]} de ${d.getFullYear()}`; };

/* ---------- Patrimonio: activos que la persona declara (casa, carro, cuentas…) ---------- */
const TIPOS_ACTIVO = [["liquidez", "Efectivo y cuentas"], ["inversion", "Inversiones"], ["bienes", "Bienes (casa, carro, terreno)"], ["negocio", "Negocio"], ["otro", "Otro"]];
function activosDatos() { try { const l = JSON.parse(respuesta("fin#activos") || "[]"); return Array.isArray(l) ? l : []; } catch { return []; } }
const guardarActivos = l => responder(ASC.WB, "fin#activos", l.length ? JSON.stringify(l) : "");

/** Escala de cada indicador para su barra: hasta dónde llega, la meta (línea) y si es mejor más alto o más bajo. */
const ESCALAS = {
  "Porcentaje de flujo neto": { max: 0.4, meta: 0.2, alto: true, metaTxt: "20 %" }, "Índice de liquidez": { max: 2, meta: 1.2, alto: true, metaTxt: "1,2" },
  "Tasa de ahorro": { max: 0.3, meta: 0.1, alto: true, metaTxt: "10 %" }, "Ahorro + inversión ÷ ingresos": { max: 0.4, meta: 0.2, alto: true, metaTxt: "20 %" },
  "Deuda ÷ ingreso (DTI)": { max: 0.6, meta: 0.3, alto: false, metaTxt: "30 %" }, "Relación gasto ÷ ingreso": { max: 1.2, meta: 0.7, alto: false, metaTxt: "70 %" },
  "Fondo de emergencia": { max: 12, meta: 3, meta2: 6, alto: true, metaTxt: "3 a 6 meses" }, "Índice de endeudamiento": { max: 1, meta: 0.3, alto: false, metaTxt: "30 %" },
  "Ingresos pasivos ÷ ingresos": { max: 0.5, meta: 0.2, alto: true, metaTxt: "20 %" }, "Índice de libertad financiera": { max: 1.2, meta: 1, alto: true, metaTxt: "1" },
  "Pasivos buenos ÷ pasivos": { max: 1, meta: 0.5, alto: true, metaTxt: "50 %" }, "Liquidez corriente": { max: 3, meta: 1, alto: true, metaTxt: "1" },
  "Rendimiento de tus activos": { max: 0.1, meta: 0.04, alto: true, metaTxt: "4 %" }, "Rotación de activos del negocio": { max: 3, meta: 1, alto: true, metaTxt: "1" }, "Patrimonio neto ÷ ingresos anuales": { max: 5, meta: 1, alto: true, metaTxt: "1 año" },
};
/* ---------- Salud financiera: el estado de cuentas de la persona y su índice (ISF) ---------- */
/**
 * Indicadores de un periodo ("" = los últimos 12 meses con movimientos; "2026-" = ese año), en promedio mensual:
 * ingresos activos y pasivos, gastos fijos (mochila verde) y variables (amarilla), ahorro, inversión,
 * flujo neto, liquidez, tasa de ahorro, deuda/ingreso (DTI), gasto/ingreso, activos, pasivos, patrimonio,
 * libertad financiera y el Índice de Salud Financiera. Igual que Salud.de en la app.
 */
/** La tasa de usura de referencia para créditos de consumo (efectivo anual), la del libro Cima financiera: diciembre de 2026. */
const USURA_EA = 29.27;
/** Los 10 indicadores del libro Cima financiera, con sus cortes de semáforo (verde 10 puntos, amarillo 5, rojo 0).
 *  Cada uno: k, n (nombre), v (valor), color, pts, cont (0 a 1: qué tan cerca está del verde, para el Índice de Ascenso), meta y cómo se lee. */
const IND_LIBRO = [
  // [clave, nombre, mayor es mejor, inicio del amarillo, inicio del verde, cómo se muestra, fórmula, cortes]
  ["margen", "Margen después de ahorrar", true, 0, 0.05, "pct", "(ingreso prudente − gastos totales con el ahorro) ÷ ingreso prudente", "verde 5 % o más · amarillo 0 a 5 % · rojo negativo"],
  ["ahorro", "Tasa de ahorro", true, 0.01, 0.10, "pct", "ahorro e inversión deliberados ÷ ingreso prudente", "verde 10 % o más · amarillo 1 a 10 % · rojo menos de 1 %"],
  ["carga", "Carga de deuda", false, 0.35, 0.20, "pct", "cuotas de deuda ÷ ingreso prudente", "verde hasta 20 % · amarillo hasta 35 % · rojo más de 35 %"],
  ["costo", "Costo de la deuda", false, USURA_EA, 20, "ea", "tasa efectiva anual de tu deuda más cara", `verde hasta 20 % E.A. o sin deudas · amarillo hasta la usura (${numPct(USURA_EA)} %) · rojo sobre la usura o informal`],
  ["endeuda", "Endeudamiento", false, 0.50, 0.30, "pct", "pasivos ÷ activos", "verde menos de 30 % · amarillo 30 a 50 % · rojo más de 50 %"],
  ["patrimonio", "Patrimonio neto", true, 1, 2, "pat", "activos − pasivos, y la prueba sin bienes de uso", "verde positivo aun sin bienes de uso · amarillo positivo solo con ellos · rojo negativo"],
  ["cobertura", "Cobertura de emergencia", true, 1, 3, "meses", "dinero disponible ÷ gastos mínimos (fijos y cuotas)", "verde 3 meses o más · amarillo 1 a 3 · rojo menos de 1"],
  ["vivienda", "Peso de la vivienda", false, 0.40, 0.30, "pct", "hogar (arriendo o cuota y servicios) ÷ ingreso prudente", "verde hasta 30 % · amarillo hasta 40 % · rojo más de 40 %"],
  ["productivos", "Activos productivos", true, 0.05, 0.20, "pct", "activos que generan ingreso ÷ activos totales", "verde 20 % o más · amarillo 5 a 20 % · rojo menos de 5 %"],
  ["autonomia", "Indicador de autonomía", true, 0, 0.10, "pct", "ingresos de tus activos ÷ gastos mínimos", "verde 10 % o más · amarillo 0 a 10 % · rojo negativo"],
];
function indicadoresLibro(val) {
  return IND_LIBRO.map(([k, n, mayor, a, V, fmt, formula, cortes]) => {
    const v = val[k];
    if (v == null || Number.isNaN(v)) return { k, n, v: null, color: null, pts: 0, cont: 0, fmt, formula, cortes };
    const x = v === Infinity ? (mayor ? 1e9 : 1e9) : v;
    const color = mayor ? (x >= V ? "verde" : x >= a ? "amarillo" : "rojo") : (x <= V ? "verde" : x <= a ? "amarillo" : "rojo");
    // Ascenso: 100 en el verde; del inicio del amarillo al verde, de 50 a 100; por debajo del amarillo baja hasta 0 en la misma distancia
    const span = Math.abs(V - a) || 1, d = mayor ? x - a : a - x;
    const cont = color === "verde" ? 1 : color === "amarillo" ? 0.5 + 0.5 * Math.min(1, d / span) : Math.max(0, 0.5 * (1 + d / span)) * (x === 1e9 ? 0 : 1);
    return { k, n, v, color, pts: color === "verde" ? 10 : color === "amarillo" ? 5 : 0, cont, fmt, formula, cortes };
  });
}
window.indicadoresLibro = indicadoresLibro; window.IND_LIBRO = IND_LIBRO;
/** Cómo se muestra el valor de un indicador del libro. */
function valorLibro(x) {
  if (x.v == null) return "—";
  if (x.v === Infinity) return "sin activos";
  if (x.fmt === "pct") return (x.v * 100).toLocaleString("es", { maximumFractionDigits: 1 }) + " %";
  if (x.fmt === "ea") return x.v ? x.v.toLocaleString("es", { maximumFractionDigits: 2 }) + " % E.A." : "sin deudas con interés";
  if (x.fmt === "meses") return x.v.toLocaleString("es", { maximumFractionDigits: 1 }) + " meses";
  return x.v === 2 ? "positivo sin bienes de uso" : x.v === 1 ? "positivo con bienes de uso" : "negativo";
}
window.valorLibro = valorLibro;
const SEMAFORO = { verde: "Verde", amarillo: "Amarillo", rojo: "Rojo" };
/** La meta (el inicio del verde) de un indicador del libro, en palabras. */
function metaLibro(def) {
  const [, , mayor, , V, fmt] = def;
  if (fmt === "pat") return "Meta: positivo sin bienes de uso";
  const v = fmt === "pct" ? (V * 100).toLocaleString("es") + " %" : fmt === "ea" ? V + " % E.A." : V + " meses";
  return mayor ? `Meta: ${v} o más` : `Meta: hasta ${v}`;
}
/** Los diez signos vitales en una gráfica de barras: cada barra es qué tan cerca está ese indicador del verde (0 a 100 %),
 *  con su color de semáforo escrito, la marca del inicio del amarillo (50 %), su valor y su meta. Sirve en pantalla y en el PDF. */
function graficaIndicadores(r) {
  return `<div class="ind-graf" role="list" aria-label="Tus diez signos vitales">${r.indLibro.map((x, i) => `<div class="ind-f" role="listitem">
      <div class="ind-t"><b>${esc(x.n)}</b><span class="sem sem-${x.color || "na"}">${x.color ? SEMAFORO[x.color] : "Sin datos"}</span></div>
      <div class="ind-riel" aria-hidden="true"><i class="ind-${x.color || "na"}" style="width:${x.color ? Math.max(2, Math.round(x.cont * 100)) : 0}%"></i><em></em></div>
      <small>${x.color ? `${esc(valorLibro(x))} · ` : ""}${esc(metaLibro(IND_LIBRO[i]))}${x.color ? ` · ${Math.round(x.cont * 100)} % del camino al verde` : ""}</small></div>`).join("")}</div>`;
}
window.graficaIndicadores = graficaIndicadores;
/** Los índices en el informe: el ISF SuRoute (Cima financiera), el Índice de Ascenso, la rúbrica y el nivel en la montaña. */
function indicesInforme(r, tabla, tr) {
  const ok = r.indLibro.filter(x => x.color);
  let h = `<h3 class="sub-h">Tu Índice de Salud Financiera SuRoute: ${r.isf} de 100 · ${r.nivel[0]}</h3>
    <p class="isf-f">Los diez indicadores del libro Cima financiera, con el ingreso prudente (${plata(Math.round(r.ingPrudente))} al mes: el piso de lo que entra). Cada uno en verde vale 10 puntos; en amarillo, 5; en rojo, 0. Bandas: verde de 70 a 100 (${ambT("hogar sano")}), amarillo de 40 a 65 (alerta) y rojo de 0 a 35 (alarma). Regla de las tres alarmas: si el margen, el costo de la deuda o la cobertura de emergencia están en rojo, el Índice no se lee en verde.${ok.length < 10 ? ` En este periodo se pudieron medir ${ok.length} de 10; el total se lleva a 100.` : ""}</p>
    ${tabla(["Indicador", "Fórmula", "Tu valor", "Semáforo", "Puntos"], [...r.indLibro.map(x => tr([x.n, `<small class="fx">${x.formula}<br>${x.cortes}</small>`, valorLibro(x), x.color ? `<span class="sem sem-${x.color}">${SEMAFORO[x.color]}</span>` : "—", x.color ? x.pts : "—"])),
      tr(["Tu Índice", "", "", r.nivel[0], String(r.isf)], "total")])}
<!--isf-fin-->
    <h3 class="sub-h">Tus diez signos vitales en gráfica</h3>
    <p class="isf-f">Cada barra muestra qué tan cerca está ese indicador del verde. La línea marca dónde empieza el amarillo.</p>${graficaIndicadores(r)}`;
  if (r.ascenso != null) h += `<h3 class="sub-h">Tu Índice de Ascenso: ${r.ascenso} %</h3>
    <p class="isf-f">Los mismos diez indicadores, pero cada uno cuenta de 0 a 100 según qué tan cerca está del verde (en el inicio del amarillo vale 50). El Índice SuRoute sube por saltos de 5 puntos; el de Ascenso se mueve con cada mejora pequeña, así ves el avance antes de cambiar de color.</p>
    ${tabla(["Indicador", "Semáforo", "Camino al verde"], [...ok.map(x => tr([x.n, SEMAFORO[x.color], Math.round(x.cont * 100) + " %"])), tr(["Tu Índice de Ascenso", "", r.ascenso + " %"], "total")])}`;
  if (r.dims?.length) h += `<h3 class="sub-h">Tu rúbrica: ${r.rubrica} de 100 · ${r.nivelRubrica}</h3>
    <p class="isf-f">Las cinco dimensiones del diagnóstico (gastar, ahorrar, deber, crecer y dar). Cada una se ubica en su nivel con los criterios de su casilla, y su puntaje dice en qué punto de ese nivel estás. Es la que arma tu plan de acción.</p>
    ${tabla(["Dimensión", "Nivel", "Puntos"], [...r.dims.map(d => tr([d.t, d.nivel[1], d.p])), tr(["Tu rúbrica (promedio)", r.nivelRubrica, String(r.rubrica)], "total")])}`;
  if (window.montanaInformeNivel) h += montanaInformeNivel(r);
  return h;
}
const nivelIsfTxt = p => p == null ? "" : p >= 80 ? "Sólida" : p >= 60 ? "Estable" : p >= 40 ? "Frágil" : "Vulnerable";
function saludDe(pref, { sinDeudas = false } = {}) {
  const dias = diasConMovs();
  let rango;
  const sel = !pref && window.mesesInforme?.length ? window.mesesInforme : null;   // meses elegidos al descargar el informe
  if (pref) rango = dias.filter(f => f.startsWith(pref));
  else if (sel) rango = dias.filter(f => sel.includes(f.slice(0, 7)));
  else {
    // Los últimos 12 meses, con el mes en curso: lo que ya entró este mes (una prima de diciembre, por ejemplo) cuenta.
    // El piso de ingresos (ingreso prudente) sí se mide solo con los meses cerrados (abajo).
    const todos = [...new Set(dias.map(f => f.slice(0, 7)))].sort(), ymHoy = iso(hoyFecha()).slice(0, 7);
    const meses = todos.filter(m => m <= ymHoy).slice(-12); rango = dias.filter(f => meses.includes(f.slice(0, 7)));
  }
  const s = sumar(rango.flatMap(movsDe)), nMeses = Math.max(1, new Set(rango.map(f => f.slice(0, 7))).size), mes = v => v / nMeses;
  const corte = pref ? pref.slice(0, 4) + "-12-31" : sel ? sel.at(-1) + "-31" : "9999-12-31", hasta = sumar(dias.filter(f => f <= corte).flatMap(movsDe));
  const actual = sel ? sel.some(y => y.startsWith(String(new Date().getFullYear()))) : !pref || pref.startsWith(String(new Date().getFullYear()));
  const pasivoIng = s.cat["ing:pasivo"] || 0, ingAct = s.ing - pasivoIng;
  // Sin deudas: no hay saldo ni cuotas, y lo que hoy se va en pagos de deuda queda libre
  const pagosDeuda = sinDeudas ? (s.cat["gas:deudas"] || 0) : 0;
  const fijos = s.mochila.verde, variables = s.mochila.amarilla, gastos = s.gas - pagosDeuda, egresos = s.gas + s.aho + s.inv + (s.gen || 0) - pagosDeuda;
  const deudas = actual && !sinDeudas ? deudasHoy() : [], pasivos = deudas.reduce((a, x) => a + x.actual, 0), buenas = deudas.filter(x => x.tipo === "buena").reduce((a, x) => a + x.actual, 0);
  // Cuotas de deuda al mes: lo que de verdad se paga (pagos anotados en «Pago de deudas»), o las cuotas mínimas si son más
  const deudaMes = sinDeudas ? 0 : Math.max(deudas.filter(x => x.actual > 0).reduce((a, x) => a + (Number(x.minimo) || 0), 0), mes(s.cat["gas:deudas"] || 0));
  const declarados = actual ? activosDatos().reduce((a, x) => a + (Number(x.valor) || 0), 0) : 0;
  // Lo construido en el libro (ahorro + inversión) nunca resta activos: un retiro sin ahorro previo no deja activos negativos
  const libroSuma = !actual || ledgerSuma(activosDatos()), construidoLib = Math.max(0, hasta.construido), activos = declarados + (libroSuma ? construidoLib : 0), neto = activos - pasivos;
  // Fondo de emergencia: el ahorro de «Emergencia» más el efectivo y las cuentas declarados en Activos
  const liquidos = actual ? activosDatos().filter(x => x.tipo === "liquidez").reduce((a, x) => a + (Number(x.valor) || 0), 0) : 0;
  // Tres cosas distintas (antes se sumaban y el fondo parecía lleno aunque la meta estuviera en cero):
  //  · Fondo de emergencia real: el ahorro de «Emergencia» más lo que llevas en tus metas de tipo «Fondo de emergencia».
  //  · Efectivo disponible: el efectivo y las cuentas declarados en Activos.
  //  · Comprometido: lo de ese efectivo que ya tiene destino (tus otras metas, y los fijos y las cuotas del próximo mes).
  const mf = actual && typeof metasFinHoy === "function" ? metasFinHoy() : [], apM = mf.length && typeof aportesMetas === "function" ? aportesMetas() : {};
  const enMetasEmerg = mf.filter(m => m.tipo === "emergencia").reduce((a, m) => a + (Number(m.inicial) || 0) + (apM[m.id] || []).filter(([, x]) => !(x.t === "aho" && x.c === "emergencia")).reduce((b, [, x]) => b + (Number(x.m) || 0), 0), 0);
  const fondoReal = Math.max(0, (hasta.cat["aho:emergencia"] || 0) + enMetasEmerg);
  const enOtrasMetas = mf.filter(m => m.tipo !== "emergencia" && m.estado !== "lograda").reduce((a, m) => a + m.ahorrado, 0);
  const comprometido = Math.min(liquidos, enOtrasMetas + mes(fijos) + (actual ? deudas.filter(x => x.actual > 0).reduce((a, x) => a + (Number(x.minimo) || 0), 0) : 0));
  const emergencia = fondoReal + liquidos, fondo = mes(fijos) > 0 ? fondoReal / mes(fijos) : null;
  // Liquidez corriente (personal): lo que tienes a mano ÷ lo que debes pagar en los próximos 12 meses
  const pasCorr = deudas.filter(x => x.actual > 0).reduce((a, x) => a + Math.min(x.actual, (Number(x.minimo) || 0) * 12), 0);
  // Tu negocio (aparte de lo personal): ventas (ingresos «Negocio» y «Ventas») y lo que vale el negocio (Activos de tipo «Negocio»)
  const ventas = (s.cat["ing:negocio"] || 0) + (s.cat["ing:ventas"] || 0);
  const actNeg = actual ? activosDatos().filter(x => x.tipo === "negocio").reduce((a, x) => a + (Number(x.valor) || 0), 0) : 0;
  const r = {
    nMeses, s, activos, declarados, pasivos, neto, deudaMes, fondoReal, efectivo: liquidos, comprometido, libreCaja: Math.max(0, liquidos - comprometido), fijosMes: mes(fijos), mesesLista: [...new Set(rango.map(f => f.slice(0, 7)))].sort(),
    filas: [["Ingresos activos (trabajo, negocio, ventas)", ingAct], ["Ingresos pasivos (rentas, intereses)", pasivoIng], ["Ingresos totales", s.ing, true],
      ["Gastos fijos (mochila verde)", fijos], ["Gastos variables (mochila amarilla)", variables], ["Ahorro", s.aho], ["Inversión", s.inv], ["Dar", s.gen || 0], ["Egresos totales", egresos, true],
      ["Flujo de efectivo neto", s.ing - egresos, true]],
    // Flujo neto y liquidez como la hoja de Brian (y la app): sobre los egresos totales, ahorro e inversión incluidos
    flujo: s.ing > 0 ? (s.ing - egresos) / s.ing : null, liquidez: egresos > 0 ? s.ing / egresos : null,
    tasaAhorro: s.ing > 0 ? s.aho / s.ing : null, tasaConstruye: s.ing > 0 ? s.construido / s.ing : null,
    dti: s.ing > 0 ? mes(s.ing) && deudaMes / mes(s.ing) : null, gastoIng: s.ing > 0 ? gastos / s.ing : null,
    pasivosRatio: s.ing > 0 ? pasivoIng / s.ing : null, buenasRatio: pasivos > 0 ? buenas / pasivos : null,
    endeuda: actual ? (pasivos === 0 ? 0 : activos > 0 ? pasivos / activos : Infinity) : null,
    libertad: gastos > 0 ? pasivoIng / gastos : null, netoIng: actual && s.ing > 0 ? neto / (mes(s.ing) * 12) : null, fondo,
    liqCorr: actual && pasCorr > 0 ? emergencia / pasCorr : null, rendAct: actual && activos > 0 ? mes(pasivoIng) * 12 / activos : null,
    ventasNeg: ventas, actNeg, rotNeg: actNeg > 0 && ventas > 0 ? mes(ventas) * 12 / actNeg : null, pesoNeg: s.ing > 0 && ventas > 0 ? ventas / s.ing : null,
  };
  // El Índice de Ascenso de antes (11 indicadores con peso) queda como referencia interna: lin y partes siguen sirviendo a la rúbrica
  const lin = (v, malo, bueno) => v == null || !Number.isFinite(v) ? (v === Infinity ? (bueno > malo ? 1 : 0) : null) : Math.max(0, Math.min(1, (v - malo) / (bueno - malo)));
  /* ---------- Los 10 indicadores del libro Cima financiera (capítulos 7 y 8) ----------
   * Con el ingreso prudente: el piso de lo que entra (el peor mes con ingresos de los meses medidos; con menos de 3 meses, el promedio).
   * Gastos mínimos: los fijos (mochila verde) con las cuotas de deuda completas. */
  const ingMeses = {}; rango.forEach(f => { const ym = f.slice(0, 7); ingMeses[ym] = (ingMeses[ym] || 0) + movsDe(f).filter(x => x.t === "ing" && !x.prog).reduce((a, x) => a + (Number(x.m) || 0), 0); });
  // El mes en curso no cuenta para el piso: a mitad de mes aún no ha entrado todo
  const ymHoyP = iso(hoyFecha()).slice(0, 7), ingPos = Object.entries(ingMeses).filter(([m, v]) => v > 0 && m < ymHoyP).map(([, v]) => v), ingM = mes(s.ing);
  const ingP = ingPos.length >= 3 ? Math.min(ingM, ...ingPos) : ingM;
  const cuotasMin = deudas.filter(x => x.actual > 0).reduce((a, x) => a + (Number(x.minimo) || 0), 0);
  const gastosMin = Math.max(mes(fijos), mes(fijos) - mes(s.cat["gas:deudas"] || 0) + cuotasMin);
  const bienesUso = actual ? activosDatos().filter(x => x.tipo === "bienes").reduce((a, x) => a + (Number(x.valor) || 0), 0) : 0;
  const productivos = actual ? activosDatos().filter(x => x.tipo === "inversion" || x.tipo === "negocio").reduce((a, x) => a + (Number(x.valor) || 0), 0) + (libroSuma ? Math.max(0, hasta.inv || 0) : 0) : 0;
  const vivas = deudas.filter(x => x.actual > 0), tasaMax = vivas.length ? Math.max(...vivas.map(x => Number(x.tasa) || 0)) : 0;
  const disponible = fondoReal + Math.max(0, liquidos - comprometido);
  r.ingPrudente = ingP; r.gastosMin = gastosMin; r.bienesUso = bienesUso; r.productivos = productivos; r.tasaMax = tasaMax;
  r.indLibro = indicadoresLibro({
    margen: ingP > 0 ? (ingP - mes(egresos)) / ingP : null,
    ahorro: ingP > 0 ? mes(s.aho + s.inv) / ingP : null,
    carga: ingP > 0 ? (sinDeudas ? 0 : deudaMes) / ingP : null,
    costo: actual ? (vivas.length ? tasaMax : 0) : null,
    endeuda: actual ? (pasivos === 0 ? 0 : activos > 0 ? pasivos / activos : Infinity) : null,
    patrimonio: actual ? (neto - bienesUso > 0 ? 2 : neto > 0 ? 1 : 0) : null,
    cobertura: gastosMin > 0 ? disponible / gastosMin : null,
    vivienda: ingP > 0 ? mes(s.cat["gas:hogar"] || 0) / ingP : null,
    productivos: actual ? (activos > 0 ? productivos / activos : 0) : null,
    autonomia: gastosMin > 0 ? mes(pasivoIng) / gastosMin : null,
  });
  const valid = r.indLibro.filter(x => x.color);
  // Índice de Salud Financiera SuRoute: verde 10, amarillo 5, rojo 0; con menos de 10 medibles se lleva a 100
  r.isf = valid.length && s.ing > 0 ? Math.round(valid.reduce((a, x) => a + x.pts, 0) / (valid.length * 10) * 100 / 5) * 5 : null;
  // Índice de Ascenso: los mismos 10 indicadores, pero cada uno puntúa de 0 a 100 según qué tan cerca está del verde
  r.ascenso = valid.length && s.ing > 0 ? Math.round(valid.reduce((a, x) => a + x.cont, 0) / valid.length * 100) : null;
  r.isfIndicadores = r.ascenso;   // nombre anterior (compatibilidad)
  // La regla de las tres alarmas: margen, costo de la deuda o cobertura en rojo no dejan leer el Índice en verde
  r.alarmas = r.indLibro.filter(x => ["margen", "costo", "cobertura"].includes(x.k) && x.color === "rojo").map(x => x.n);
  r.banda = r.isf == null ? null : r.isf >= 70 && !r.alarmas.length ? "verde" : r.isf >= 40 || r.isf >= 70 ? "amarillo" : "rojo";
  r.topeAlarma = r.isf != null && r.isf >= 70 && r.alarmas.length > 0;
  /* La rúbrica de cinco dimensiones (gastar, ahorrar, deber, crecer y dar) es el diagnóstico que arma el plan:
   * su promedio es el puntaje de la rúbrica, y su nivel (Sólida, Estable, Frágil, Vulnerable) coincide con cada «Estás aquí». */
  r.dims = s.ing > 0 && window.dimsSalud ? dimsSalud(r, s, deudas, actual) : null;
  r.rubrica = r.dims?.length ? Math.round(r.dims.reduce((a, d) => a + d.p, 0) / r.dims.length) : null;
  // La frase de la banda dice la razón real
  const porQue = (r.flujo ?? 0) < 0 ? "Sale más de lo que entra: cubres la diferencia con ahorro o con deuda."
    : (r.dti ?? 0) > 0.35 || tasaMax > USURA_EA ? "Las deudas pesan mucho o cuestan demasiado frente a lo que ganas."
    : (r.indLibro.find(x => x.k === "cobertura")?.v ?? 0) < 1 ? "Te alcanza, pero casi sin margen y sin un fondo que te respalde."
    : "Te alcanza, pero con poco margen para ahorrar e invertir.";
  r.nivel = r.isf == null ? null : r.banda === "verde" ? [ambT("Hogar sano"), "La mayoría de tus signos vitales está en verde y nada en alarma.", "ok"]
    : r.banda === "amarillo" ? ["Alerta", r.topeAlarma ? `Sumas ${r.isf}, pero tener en rojo ${r.alarmas.join(" y ").toLowerCase()} no te deja leerlo en verde: ese signo va primero.` : ambT("Hay varias cosas que corregir, pero tu hogar todavía tiene margen para hacerlo con orden. ") + porQue, "medio"]
    : ["Alarma", "Varios signos fallan a la vez. " + porQue + " Empieza por lo que más pesa: tu plan de acción te dice por dónde.", "bajo"];
  r.nivelRubrica = r.rubrica == null ? null : r.rubrica >= 80 ? "Sólida" : r.rubrica >= 60 ? "Estable" : r.rubrica >= 40 ? "Frágil" : "Vulnerable";
  const pct = v => (v * 100).toLocaleString(ascLocale, { maximumFractionDigits: 1 }) + " %", num = v => v.toLocaleString(ascLocale, { maximumFractionDigits: 2 });
  // La fórmula con tus propias cifras (promedio al mes o saldo de hoy), para ver de dónde sale cada número
  const M = v => plata(Math.round(v / nMeses)), T = v => plata(Math.round(v)), gen = s.gen || 0;
  const calc = {
    "Porcentaje de flujo neto": `(${M(s.ing)} − ${M(egresos)}) ÷ ${M(s.ing)}`,
    "Índice de liquidez": `${M(s.ing)} ÷ ${M(egresos)}`,
    "Tasa de ahorro": `${M(s.aho)} ÷ ${M(s.ing)}`,
    "Ahorro + inversión ÷ ingresos": `(${M(s.aho)} + ${M(s.inv)}) ÷ ${M(s.ing)}`,
    "Deuda ÷ ingreso (DTI)": `${T(deudaMes)} ÷ ${M(s.ing)}`,
    "Relación gasto ÷ ingreso": `${M(gastos)} ÷ ${M(s.ing)}`,
    "Fondo de emergencia": `${T(fondoReal)} ÷ ${M(fijos)}`,
    "Índice de endeudamiento": `${T(pasivos)} ÷ (${T(declarados)} + ${T(libroSuma ? construidoLib : 0)})`,
    "Ingresos pasivos ÷ ingresos": `${M(pasivoIng)} ÷ ${M(s.ing)}`,
    "Índice de libertad financiera": `${M(pasivoIng)} ÷ ${M(gastos)}`,
    "Pasivos buenos ÷ pasivos": `${T(buenas)} ÷ ${T(pasivos)}`,
    "Patrimonio neto ÷ ingresos anuales": `(${T(activos)} − ${T(pasivos)}) ÷ (${M(s.ing)} × 12)`,
    "Liquidez corriente": `${T(emergencia)} ÷ ${T(pasCorr)}`,
    "Rendimiento de tus activos": `(${M(pasivoIng)} × 12) ÷ ${T(activos)}`,
    "Rotación de activos del negocio": `(${M(ventas)} × 12) ÷ ${T(actNeg)}`,
    "Peso del negocio en tus ingresos": `${M(ventas)} ÷ ${M(s.ing)}`,
  };
  const est = (v, ok, medio, menor = false) => v == null ? "na" : menor ? (v <= ok ? "ok" : v <= medio ? "medio" : "bajo") : (v >= ok ? "ok" : v >= medio ? "medio" : "bajo");
  r.ind = [
    ["Porcentaje de flujo neto", r.flujo, pct, est(r.flujo, 0.2, 0), "Lo que queda libre de cada peso que entra. Ideal: 20 % o más."],
    ["Índice de liquidez", r.liquidez, num, est(r.liquidez, 1.2, 1), "Ingresos ÷ egresos. Por encima de 1 cubres todo lo que sale."],
    ["Tasa de ahorro", r.tasaAhorro, pct, est(r.tasaAhorro, 0.1, 0.05), "Ahorro ÷ ingresos."],
    ["Ahorro + inversión ÷ ingresos", r.tasaConstruye, pct, est(r.tasaConstruye, 0.2, 0.1), "Regla 80/20: al menos el 20 % para tu futuro (mochila roja)."],
    ["Deuda ÷ ingreso (DTI)", r.dti, pct, est(r.dti, 0.3, 0.4, true), "Cuotas mensuales de deuda ÷ ingreso mensual. Ideal: menos del 30 %."],
    ["Relación gasto ÷ ingreso", r.gastoIng, pct, est(r.gastoIng, 0.7, 0.9, true), "Gastos fijos y variables ÷ ingresos."],
    ["Fondo de emergencia", r.fondo, v => num(v) + " meses", est(r.fondo, 3, 1), "Meses de gastos fijos que cubre tu fondo de emergencia real (el ahorro de «Emergencia» y tus metas de fondo). El efectivo de tus cuentas se cuenta aparte. Ideal: de 3 a 6."],
    ["Índice de endeudamiento", r.endeuda, v => Number.isFinite(v) ? pct(v) : "Sin activos", est(r.endeuda, 0.3, 0.5, true), "Pasivos ÷ activos. Menos del 30 %: óptimo; más del 50 %: riesgo alto."],
    ["Ingresos pasivos ÷ ingresos", r.pasivosRatio, pct, est(r.pasivosRatio, 0.2, 0.05), "Qué parte de tu dinero llega sin tu tiempo."],
    ["Índice de libertad financiera", r.libertad, num, est(r.libertad, 1, 0.25), "Ingresos pasivos ÷ gastos. En 1, tus rentas pagan tu vida."],
    ["Pasivos buenos ÷ pasivos", r.buenasRatio, pct, est(r.buenasRatio, 0.5, 0.25), "Deudas que producen (negocio, estudio, vivienda) frente a las que solo cuestan."],
    ["Patrimonio neto ÷ ingresos anuales", r.netoIng, num, est(r.netoIng, 1, 0.3), "Cuántos años de ingresos tienes construidos."],
    ["Liquidez corriente", r.liqCorr, num, est(r.liqCorr, 1, 0.5), "Efectivo, cuentas y fondo de emergencia ÷ lo que debes pagar en los próximos 12 meses. En 1 o más, cubres tus deudas cortas con lo que tienes a mano."],
    ["Rendimiento de tus activos", r.rendAct, pct, est(r.rendAct, 0.04, 0.02), "Ingresos pasivos del año ÷ todo lo que tienes. Muestra si tu patrimonio trabaja o está quieto. Ideal: 4 % o más."],
    // Tu negocio: no cuentan en el ISF (que mide tus finanzas personales)
    ["Rotación de activos del negocio", r.rotNeg, num, est(r.rotNeg, 1, 0.5), "Ventas del año ÷ lo que vale tu negocio (Activos de tipo «Negocio»). Cuánto vende con lo que tiene. Ideal: 1 o más.", true],
    ["Peso del negocio en tus ingresos", r.pesoNeg, pct, "na", "Qué parte de lo que entra viene de tu negocio o de tus ventas.", true],
  ].filter(x => x[1] != null).map(([nombre, v, f, estado, ayuda, negocio]) => ({ nombre, valor: f(v), v, estado, ayuda, negocio: !!negocio, calc: calc[nombre] || "", ...(ESCALAS[nombre] || {}) }));
  return r;
}
/* Gráficos de la salud financiera (mismos colores y formas que la app):
 * · cada peso que entra: barra 100 % apilada (fijos, variables, ahorro, inversión, libre)
 * · indicadores: medidores con la meta marcada y el estado con ícono y palabra (nunca solo color)
 * · lo que tienes y lo que debes: dos barras en la misma escala
 * · mes a mes: flujo neto % y ahorro + inversión % con la meta del 20 % (crucero y lectura al pasar)
 * La tabla del estado de cuentas queda a un toque, para leer las cifras exactas. */
const EST_SALUD = { ok: ["Bien", "✓"], medio: ["Atención", "!"], bajo: ["Por mejorar", "✕"], na: ["", ""] };
const pctT = v => Math.round(v * 100) + " %";
function barraPeso(r) {
  const s = r.s; if (!(s.ing > 0)) return "";
  const libre = s.ing - s.gas - s.aho - s.inv - (s.gen || 0);
  const partes = [["fijos", "Gastos fijos", s.mochila.verde], ["variables", "Gastos variables", s.mochila.amarilla + Math.max(0, s.gas - s.mochila.verde - s.mochila.amarilla)],
    ["ahorro", "Ahorro", s.aho], ["inversion", "Inversión", s.inv], ["generosidad", "Dar", s.gen || 0], ["libre", libre >= 0 ? "Libre" : "Déficit", Math.abs(libre)]].filter(x => x[2] > 0);
  const base = Math.max(s.ing, s.gas + s.aho + s.inv + (s.gen || 0));
  return `<figure class="viz peso-viz"><figcaption><b>¿Qué haces con cada peso que entra?</b><span>Promedio al mes · toca una franja para ver el detalle</span></figcaption>
    <div class="peso-barra" role="img" aria-label="${partes.map(([, n, v]) => `${n} ${pctT(v / s.ing)}`).join(", ")}">${partes.map(([k, n, v]) =>
      `<span class="seg-${k}" style="flex:${v / base}" tabindex="0" data-tip="${esc(n)}|${pctT(v / s.ing)} de lo que entra|${plata(Math.round(v / r.nMeses))} al mes"></span>`).join("")}</div>
    ${libre < 0 ? `<p class="peso-aviso">✕ Sale más de lo que entra: ${plata(Math.round(-libre / r.nMeses))} al mes de déficit.</p>` : ""}
    <ul class="peso-filas">${partes.map(([k, n, v]) => `<li><i class="seg-${k}"></i><span class="pf-n">${n}</span>
      <span class="pf-pista" aria-hidden="true"><em class="seg-${k}" style="width:${Math.min(100, v / s.ing * 100).toFixed(1)}%"></em></span>
      <b>${pctT(v / s.ing)}</b><small>${plata(Math.round(v / r.nMeses))}<span>/mes</span></small></li>`).join("")}</ul></figure>`;
}
function medidor(x) {
  const cab = `<header class="med-cab"><b>${x.nombre}</b>${chipEst(x.estado)}</header><div class="med-val">${x.valor}</div>`;
  if (x.max == null || !Number.isFinite(x.v)) return `<article class="med e-${x.estado}">${cab}<p class="med-ayuda">${x.ayuda}</p>${fichaSalud(x)}</article>`;
  const p = v => Math.max(0, Math.min(100, v / x.max * 100)), meta = p(x.meta), meta2 = x.meta2 ? p(x.meta2) : null;
  // La zona buena del riel: a la derecha de la meta si más es mejor, a la izquierda si menos es mejor
  const zona = x.alto ? `left:${meta}%;right:${meta2 != null ? 100 - meta2 : 0}%` : `left:0;right:${100 - meta}%`;
  return `<article class="med e-${x.estado}">${cab}
    <div class="med-riel" role="img" aria-label="${esc(x.nombre)}: ${esc(x.valor)}; meta ${esc(x.metaTxt)}; ${EST_SALUD[x.estado][0]}"><span class="med-zona" style="${zona}"></span><span class="med-fill" style="width:${p(x.v)}%"></span>
      <span class="med-meta" style="left:${meta}%"></span>${meta2 != null ? `<span class="med-meta" style="left:${meta2}%"></span>` : ""}${x.v > x.max ? `<span class="med-mas" aria-hidden="true">›</span>` : ""}</div>
    <p class="med-ayuda">${x.ayuda}</p><p class="med-metatxt">Meta: ${x.metaTxt}</p>${fichaSalud(x)}</article>`;
}
/* Ficha de cada indicador: qué es, para qué sirve, su fórmula y la rúbrica con la que se califica.
 * Los rangos de la rúbrica son los mismos que deciden el estado (Bien, Atención, Por mejorar) en la web y en las apps. */
const FICHAS_SALUD = {
  "Porcentaje de flujo neto": { que: "La parte de cada peso que entra que queda libre después de todo lo que sale: gastos, ahorro, inversión y lo que das.",
    para: "Es tu colchón del mes: el dinero sin asignar que te protege de un imprevisto o te deja adelantar una meta.",
    formula: "(Ingresos − Egresos totales) ÷ Ingresos × 100", rub: [["ok", "20 % o más", "Te queda un buen margen libre cada mes."], ["medio", "De 0 a 20 %", "Alcanzas, pero con poco margen libre."], ["bajo", "Menos de 0 %", "Sale más de lo que entra: estás en déficit."]],
    nota: "Egresos totales = gastos + ahorro + inversión + dar. Lo que ya pasaste a ahorro e inversión se mide aparte en «Ahorro + inversión ÷ ingresos»." },
  "Índice de liquidez": { que: "Cuántas veces tus ingresos cubren todo lo que sale en el mes.",
    para: "Es el flujo neto visto como «veces»: 1,2 significa que entra un 20 % más de lo que sale.",
    formula: "Ingresos ÷ Egresos totales", rub: [["ok", "1,2 o más", "Cubres todo lo que sale y te sobra."], ["medio", "De 1 a 1,2", "Cubres lo justo; cualquier imprevisto te desbalancea."], ["bajo", "Menos de 1", "Sale más de lo que entra."]] },
  "Relación gasto ÷ ingreso": { que: "Qué parte de tus ingresos se va en gastos (fijos, variables y pagos de deudas).",
    para: "Muestra cuánto pesa tu estilo de vida. Bajarla es la forma más rápida de liberar dinero para tu futuro.",
    formula: "Gastos ÷ Ingresos × 100", rub: [["ok", "70 % o menos", "Tu estilo de vida deja espacio para ahorrar e invertir."], ["medio", "Del 70 al 90 %", "Gastas casi todo lo que entra."], ["bajo", "Más del 90 %", "Tus gastos se comen tus ingresos."]] },
  "Tasa de ahorro": { que: "Qué parte de tus ingresos guardas como ahorro (sin contar la inversión).",
    para: "El ahorro es tu colchón y la base para tus metas. Mide el hábito de pagarte primero.",
    formula: "Ahorro ÷ Ingresos × 100", rub: [["ok", "10 % o más", "Tienes el hábito de ahorro instalado."], ["medio", "Del 5 al 10 %", "Ahorras, pero aún poco."], ["bajo", "Menos del 5 %", "Casi no queda nada guardado."]] },
  "Ahorro + inversión ÷ ingresos": { que: "Qué parte de tus ingresos se vuelve patrimonio: lo que ahorras más lo que inviertes (tu mochila roja).",
    para: "Es el indicador central del libro Cima financiera: la regla 50/30/20 pide al menos el 20 % para tu futuro.",
    formula: "(Ahorro + Inversión) ÷ Ingresos × 100", rub: [["ok", "20 % o más", "Cumples la regla 50/30/20: tu patrimonio crece."], ["medio", "Del 10 al 20 %", "Vas en camino; sube un poco cada mes."], ["bajo", "Menos del 10 %", "Tu futuro recibe muy poco de lo que ganas."]] },
  "Fondo de emergencia": { que: "Cuántos meses de gastos fijos podrías cubrir con tu dinero a la mano si dejaras de recibir ingresos.",
    para: "Te protege de un despido, una enfermedad o un daño sin tener que endeudarte.",
    formula: "(Ahorro en «Emergencia» + lo que llevas en tus metas «Fondo de emergencia») ÷ Gastos fijos al mes (mochila verde)",
    rub: [["ok", "3 meses o más", "Estás protegido; lo ideal es de 3 a 6 meses. Si pasas de 6, considera invertir el excedente."], ["medio", "De 1 a 3 meses", "Tienes un colchón, pero corto."], ["bajo", "Menos de 1 mes", "Un imprevisto te obligaría a endeudarte."]],
    nota: "El efectivo y las cuentas de Activos no se cuentan aquí: pueden estar comprometidos con tus fijos, tus cuotas o tus otras metas. Si parte de ese efectivo es tu fondo, créale la meta «Fondo de emergencia» con ese valor como lo que ya tienes." },
  "Deuda ÷ ingreso (DTI)": { que: "Qué parte de tu ingreso mensual se va en cuotas de deudas.",
    para: "Es lo primero que mira un banco antes de prestarte. Mide cuánto de tu mes ya está comprometido.",
    formula: "Cuotas de deuda al mes ÷ Ingreso mensual × 100",
    rub: [["ok", "30 % o menos", "Tus deudas están bajo control."], ["medio", "Del 30 al 40 %", "Tus deudas empiezan a apretar."], ["bajo", "Más del 40 %", "Sobreendeudamiento: la mayoría de bancos no te prestaría más."]],
    nota: "La cuota es lo mayor entre la suma de cuotas mínimas de tus deudas y lo que de verdad pagas en «Pago de deudas»." },
  "Índice de endeudamiento": { que: "Qué parte de lo que tienes se debe.",
    para: "Muestra cuánto de tu patrimonio es realmente tuyo y cuánto es del banco.",
    formula: "Pasivos ÷ Activos × 100",
    rub: [["ok", "30 % o menos", "Óptimo: casi todo lo que tienes es tuyo."], ["medio", "Del 30 al 50 %", "Cuidado: una parte grande de lo que tienes se debe."], ["bajo", "Más del 50 %", "Riesgo alto: debes más de la mitad de lo que tienes."]],
    nota: "Activos = lo que declaraste en Activos y pasivos + todo lo que has ahorrado e invertido aquí. Si ya declaraste esos ahorros en Activos, se cuentan dos veces: deja solo uno." },
  "Liquidez corriente": { que: "Si con el dinero que tienes a la mano alcanzas a pagar lo que debes en los próximos 12 meses.",
    para: "Mide tu capacidad de responder por tus deudas de corto plazo sin vender nada ni pedir otro préstamo.",
    formula: "(Fondo de emergencia + Efectivo y cuentas) ÷ Deudas a pagar en 12 meses",
    rub: [["ok", "1 o más", "Cubres tus deudas del año con lo que tienes a mano."], ["medio", "De 0,5 a 1", "Cubres parte; dependes de tus ingresos para el resto."], ["bajo", "Menos de 0,5", "Tus deudas cortas superan con mucho tu liquidez."]],
    nota: "Deudas a pagar en 12 meses = cuota mínima × 12 de cada deuda, sin pasar de su saldo." },
  "Pasivos buenos ÷ pasivos": { que: "Qué parte de tus deudas es «buena»: la que produce o te hace crecer (negocio, estudio, vivienda).",
    para: "No toda deuda es igual. Las buenas generan valor; las malas (consumo, tarjetas) solo cuestan intereses.",
    formula: "Deudas buenas ÷ Total de deudas × 100",
    rub: [["ok", "50 % o más", "La mayoría de tus deudas trabaja para ti."], ["medio", "Del 25 al 50 %", "Pesan más las deudas de consumo: págalas primero."], ["bajo", "Menos del 25 %", "Casi todas tus deudas son de consumo."]],
    nota: "El tipo de cada deuda (buena o mala) lo eliges en Salir de deudas." },
  "Ingresos pasivos ÷ ingresos": { que: "Qué parte de tu dinero llega sin que cambies tu tiempo por él (rentas, intereses, dividendos, regalías).",
    para: "Mide cuánto has avanzado hacia ingresos que no dependen de que trabajes cada día.",
    formula: "Ingresos de la categoría «Ingreso pasivo» ÷ Ingresos × 100",
    rub: [["ok", "20 % o más", "Tu dinero ya trabaja para ti en buena parte."], ["medio", "Del 5 al 20 %", "Tienes una fuente pasiva en marcha."], ["bajo", "Menos del 5 %", "Todo depende de tu trabajo. Es normal al empezar."]],
    nota: "Solo cuentan los ingresos anotados en la categoría «Ingreso pasivo»." },
  "Índice de libertad financiera": { que: "Cuánto de tu costo de vida pagan tus ingresos pasivos.",
    para: "Es la cumbre de las finanzas personales: en 1, podrías vivir sin trabajar.",
    formula: "Ingresos pasivos ÷ Gastos",
    rub: [["ok", "1 o más", "Libertad financiera: tus rentas pagan tu vida."], ["medio", "De 0,25 a 1", "Tus rentas ya pagan una parte importante de tu vida."], ["bajo", "Menos de 0,25", "Aún dependes casi del todo de tu trabajo."]] },
  "Rendimiento de tus activos": { que: "Cuánto te producen al año tus activos en ingresos pasivos, frente a lo que valen.",
    para: "Muestra si tu patrimonio trabaja o está quieto (el ROA de tus finanzas personales).",
    formula: "Ingresos pasivos del año ÷ Activos × 100",
    rub: [["ok", "4 % o más", "Tu patrimonio trabaja: rinde por encima de la tasa de retiro segura."], ["medio", "Del 2 al 4 %", "Rinde, pero poco."], ["bajo", "Menos del 2 %", "Tu patrimonio está quieto."]],
    nota: "No incluye la valorización (que una casa o una acción suba de precio), solo lo que te paga." },
  "Patrimonio neto ÷ ingresos anuales": { que: "Cuántos años de ingresos tienes construidos como patrimonio.",
    para: "Mide lo acumulado, no el mes a mes: lo que queda de todo lo que has ganado.",
    formula: "(Activos − Pasivos) ÷ Ingresos de un año",
    rub: [["ok", "1 o más", "Has construido al menos un año de ingresos."], ["medio", "De 0,3 a 1", "Tienes una base que va creciendo."], ["bajo", "Menos de 0,3", "Todavía has construido poco frente a lo que ganas."]] },
  "Rotación de activos del negocio": { que: "Cuánto vende tu negocio al año por cada peso que vale.",
    para: "Mide si tu negocio aprovecha lo que tiene para vender.",
    formula: "Ventas del año ÷ Valor del negocio (Activos de tipo «Negocio»)",
    rub: [["ok", "1 o más", "Tu negocio vende al menos lo que vale cada año."], ["medio", "De 0,5 a 1", "Vende, pero tiene capacidad sin usar."], ["bajo", "Menos de 0,5", "Mucho capital para lo que vende."]] },
  "Peso del negocio en tus ingresos": { que: "Qué parte de lo que entra viene de tu negocio o tus ventas.",
    para: "Muestra cuánto depende tu vida de tu negocio. Es informativo: no se califica.", formula: "Ingresos de «Negocio» y «Ventas» ÷ Ingresos × 100", rub: [] },
};
/** El desplegable de la ficha: qué es, para qué sirve, la fórmula con tus cifras y la rúbrica con «estás aquí». */
function fichaSalud(x) {
  const f = FICHAS_SALUD[x.nombre]; if (!f) return "";
  return `<details class="med-info"><summary>${ic("info")}<span>Qué es, fórmula y rúbrica</span>${ic("abajo")}</summary>
    <p><b>Qué es.</b> ${f.que}</p><p><b>Para qué sirve.</b> ${f.para}</p>
    <div class="med-form"><span>Fórmula</span><code>${f.formula}</code>${x.calc ? `<span>Con tus cifras</span><code>${x.calc} = <b>${x.valor}</b></code>` : ""}</div>
    ${f.rub.length ? `<p class="med-rub-t">Rúbrica</p><ul class="med-rub">${f.rub.map(([e, rango, t]) => `<li class="${e === x.estado ? "aqui" : ""}"><div>${chipEst(e)}<b>${rango}</b>${e === x.estado ? `<em>Estás aquí</em>` : ""}</div><span>${t}</span></li>`).join("")}</ul>` : ""}
    ${f.nota ? `<p class="med-nota">${f.nota}</p>` : ""}</details>`;
}
const chipEst = e => e === "na" ? "" : `<span class="chip-est e-${e}"><i aria-hidden="true">${EST_SALUD[e][1]}</i>${EST_SALUD[e][0]}</span>`;
function balanceBarras(r) {
  if (!r.activos && !r.pasivos) return "";
  const max = Math.max(r.activos, r.pasivos, 1);
  return `<figure class="viz"><figcaption>Lo que tienes y lo que debes</figcaption>
    <div class="bal-fila"><span>Activos</span><div class="bal-riel"><i class="bal-act" style="width:${(r.activos / max * 100).toFixed(1)}%"></i></div><b>${plata(r.activos)}</b></div>
    <div class="bal-fila"><span>Pasivos</span><div class="bal-riel"><i class="bal-pas" style="width:${(r.pasivos / max * 100).toFixed(1)}%"></i></div><b>${plata(r.pasivos)}</b></div>
    <p class="bal-neto">Patrimonio neto <b class="${r.neto < 0 ? "neg" : ""}">${plata(r.neto)}</b>${r.activos > 0 ? ` · debes ${pctT(r.pasivos / r.activos)} de lo que tienes` : ""}</p></figure>`;
}
/** Línea mes a mes: % de flujo neto y % de ahorro + inversión, con la meta del 20 % punteada. */
function lineaMeses(pref, r) {
  const ms = r.mesesLista; if (ms.length < 2) return "";
  const datos = ms.map(m => { const s = sumar(diasConMovs().filter(f => f.startsWith(m)).flatMap(movsDe)); return { m, f: s.ing > 0 ? (s.ing - s.gas - s.aho - s.inv - (s.gen || 0)) / s.ing : null, c: s.ing > 0 ? (s.aho + s.inv) / s.ing : null }; });
  const vals = datos.flatMap(d => [d.f, d.c]).filter(v => v != null);
  const lo = Math.min(0, ...vals), hi = Math.max(0.3, ...vals), W = 600, H = 180, L = 36, R = 8, T = 10, B = 24;
  const x = i => L + i * (W - L - R) / (datos.length - 1), y = v => T + (hi - v) / (hi - lo) * (H - T - B);
  const camino = k => { let d = "", abierto = false; datos.forEach((p, i) => { if (p[k] == null) { abierto = false; return; } d += `${abierto ? "L" : "M"}${x(i).toFixed(1)},${y(p[k]).toFixed(1)}`; abierto = true; }); return d; };
  const ticks = [lo, 0, 0.2, hi].filter((v, i, a) => a.indexOf(v) === i && v >= lo && v <= hi);
  const etq = m => MES_C[Number(m.slice(5)) - 1] + (pref ? "" : " " + m.slice(2, 4));
  return `<figure class="viz linea-meses" data-puntos='${JSON.stringify(datos.map((d, i) => ({ x: x(i) / W, m: mayus(MESES[Number(d.m.slice(5)) - 1]) + " " + d.m.slice(0, 4), f: d.f == null ? "—" : pctT(d.f), c: d.c == null ? "—" : pctT(d.c) })))}'>
    <figcaption>Mes a mes</figcaption>
    <ul class="ley-lineas"><li><i class="ln-flujo"></i>Flujo neto</li><li><i class="ln-construye"></i>Ahorro + inversión</li><li><i class="ln-meta"></i>Meta 20 %</li></ul>
    <div class="lm-caja"><svg viewBox="0 0 ${W} ${H}" preserveAspectRatio="none" role="img" aria-label="Flujo neto y ahorro más inversión por mes">
      ${ticks.map(v => `<line class="lm-grid" x1="${L}" x2="${W - R}" y1="${y(v)}" y2="${y(v)}"/>`).join("")}
      <line class="lm-meta" x1="${L}" x2="${W - R}" y1="${y(0.2)}" y2="${y(0.2)}"/>
      <path class="lm-flujo" d="${camino("f")}"/><path class="lm-construye" d="${camino("c")}"/>
      ${datos.map((p, i) => (p.f != null ? `<circle class="lm-p-flujo" cx="${x(i)}" cy="${y(p.f)}" r="3.5"/>` : "") + (p.c != null ? `<circle class="lm-p-construye" cx="${x(i)}" cy="${y(p.c)}" r="3.5"/>` : "")).join("")}
      <line class="lm-cruz" x1="0" x2="0" y1="${T}" y2="${H - B}" hidden/></svg>
      <div class="lm-ejes">${ticks.map(v => `<span style="top:${(y(v) / H * 100).toFixed(1)}%">${pctT(v)}</span>`).join("")}</div>
      <div class="lm-meses">${datos.map((d, i) => `<span style="left:${(x(i) / W * 100).toFixed(1)}%">${etq(d.m)}</span>`).join("")}</div>
      <div class="lm-tip" hidden></div></div></figure>`;
}
/** Los indicadores, agrupados como se leen: el flujo del mes, el futuro, las deudas y la libertad. */
const GRUPOS_SALUD = [
  ["Tu flujo de dinero", "plata", ["Porcentaje de flujo neto", "Índice de liquidez", "Relación gasto ÷ ingreso"]],
  ["Construir tu futuro", "metas", ["Tasa de ahorro", "Ahorro + inversión ÷ ingresos", "Fondo de emergencia"]],
  ["Deudas", "deuda", ["Deuda ÷ ingreso (DTI)", "Índice de endeudamiento", "Liquidez corriente", "Pasivos buenos ÷ pasivos"]],
  ["Libertad y patrimonio", "cima", ["Ingresos pasivos ÷ ingresos", "Índice de libertad financiera", "Rendimiento de tus activos", "Patrimonio neto ÷ ingresos anuales"]],
];
function saludHoja(pref) {
  const r = saludDe(pref);
  if (!r.s.n) return "";
  const periodo = pref ? `en ${pref.slice(0, 4)}` : "en tus últimos 12 meses", actual = !pref || pref.startsWith(String(new Date().getFullYear()));
  const m = v => plata(Math.round(v / r.nMeses));
  const cuenta = e => r.ind.filter(x => x.estado === e && !x.negocio).length;
  // El color de la tarjeta sigue la banda del Índice SuRoute: verde, amarillo o rojo
  const nivelK = r.isf == null ? "" : r.banda === "verde" ? "excelente" : r.banda === "amarillo" ? "moderada" : "riesgo";
  const usados = new Set();
  const grupos = GRUPOS_SALUD.map(([t, icono, nombres]) => {
    const xs = nombres.map(n => r.ind.find(x => x.nombre === n)).filter(Boolean); xs.forEach(x => usados.add(x));
    return xs.length ? `<section class="sal-grupo"><h4>${ic(icono)}${t}</h4><div class="sal-inds">${xs.map(medidor).join("")}</div></section>` : "";
  }).join("");
  const otros = r.ind.filter(x => !usados.has(x) && !x.negocio);
  // Tu negocio, aparte de lo personal (no cuenta en el ISF)
  const neg = r.ind.filter(x => x.negocio);
  const negocio = r.ventasNeg > 0 || r.actNeg > 0 ? `<h3 class="sal-ambito">${ic("bolsa")} Tu negocio <small>aparte de tus finanzas personales · no cuenta en tu ISF</small></h3>
    <section class="sal-grupo"><div class="sal-inds">${neg.map(medidor).join("")}</div>
      <p class="suave sal-nota">${r.actNeg ? "" : "Anota tu negocio en <button class=\"enlace\" data-sel=\"patrimonio\">Activos</button> (tipo «Negocio») para ver su rotación. "}Las ventas son tus ingresos de «Negocio» y «Ventas». Para ver su rentabilidad, su punto de equilibrio y su balance, lleva sus cuentas en <button class=\"enlace\" data-sel=\"negocio\">Mi negocio</button>.</p></section>` : "";
  return `<section class="sal-hero niv-${nivelK}">
      <div class="cab-lista-btn sal-hero-cab"><h3>Cómo está tu salud financiera</h3>${publicaFin() ? `<button class="btn mini tonal" data-acc="ascCompartir" data-arg="${pref}">${ic("publicar")} Compartir mi avance</button>` : ""}</div>
      ${r.isf != null ? `<div class="salud-cab"><div class="salud-anillo" style="--p:${r.isf}" role="img" aria-label="Índice de Salud Financiera ${r.isf} %"><b>${r.isf}</b><small>de 100</small></div>
        <div class="salud-nivel"><span class="sal-nivel-chip">${r.nivel[0]}</span><p class="sal-nivel-txt">${r.nivel[1]}</p>
          <div class="isf-escala" aria-label="Bandas del Índice SuRoute">${[["Alarma", 0, 40, "rojo"], ["Alerta", 40, 70, "amarillo"], [ambT("Hogar sano"), 70, 100, "verde"]].map(([n, a, b, k]) => `<span class="${r.banda === k ? "aqui" : ""}" style="flex:${b - a}">${n}</span>`).join("")}<i style="left:${r.isf}%"></i></div>
          <p class="suave sal-periodo">Índice de Salud Financiera SuRoute ${periodo}: los diez indicadores del libro Cima financiera.</p>
          ${r.isfIndicadores != null ? `<div class="asc-idx" title="Qué tan cerca estás de las metas ideales de tus indicadores. Mide contra lo ideal, no contra tu nivel."><span>Índice de Ascenso</span><span class="asc-bar"><i style="width:${r.isfIndicadores}%"></i></span><b>${r.isfIndicadores} %</b><small>del camino a las metas ideales</small></div>` : ""}
          <div class="sal-resumen">${[["ok", "en meta"], ["medio", "en atención"], ["bajo", "por mejorar"]].filter(([e]) => cuenta(e)).map(([e, t]) => `<span class="sal-cuenta e-${e}"><i aria-hidden="true">${EST_SALUD[e][1]}</i><b>${cuenta(e)}</b> ${t}</span>`).join("")}</div></div></div>` : ""}
    </section>
    ${r.isf != null ? `<section class="sal-card"><h4 class="ind-h">Tus diez signos vitales</h4><p class="suave ind-ayuda">Los diez indicadores que forman tu Índice SuRoute. Cada barra muestra qué tan cerca está del verde; la línea marca dónde empieza el amarillo.</p>${graficaIndicadores(r)}</section>` : ""}
    ${!pref && window.montanaNivelHtml ? montanaNivelHtml(r) : ""}
    <section class="sal-card">${barraPeso(r)}</section>
    <h3 class="sal-ambito">${ic("perfil")} Tus finanzas personales</h3>
    ${grupos}${otros.length ? `<section class="sal-grupo"><h4>${ic("salud")}Otros</h4><div class="sal-inds">${otros.map(medidor).join("")}</div></section>` : ""}
    ${(() => { const dx = window.diagnosticoHtml?.(pref); return dx ? `<h3 class="sal-ambito" id="diagnostico">${ic("evaluacion")} Diagnóstico de tu salud financiera <small>se escribe solo con tus datos · cambia cuando cambian tus cifras</small>${window.botonEditarContenido?.() || ""}</h3><section class="sal-card">${dx}</section>` : ""; })()}
    ${negocio}
    ${actual && (r.activos || r.pasivos) ? `<section class="sal-card">${balanceBarras(r)}</section>` : ""}
    ${(() => { const l = lineaMeses(pref, r); return l ? `<section class="sal-card">${l}</section>` : ""; })()}
    <section class="sal-card"><details class="salud-detalle"><summary>Ver el estado de cuentas en cifras</summary>
    <div class="asc-tabla"><table class="salud-tabla"><thead><tr><th>Concepto</th><th class="num">Promedio mensual (${r.nMeses} ${r.nMeses === 1 ? "mes" : "meses"})</th><th class="num">${pref ? "Total " + pref.slice(0, 4) : `Total (${r.nMeses} ${r.nMeses === 1 ? "mes" : "meses"})`}</th></tr></thead><tbody>
      ${r.filas.map(([n, v, fuerte]) => `<tr class="${fuerte ? "fuerte" : ""}"><th scope="row">${n}</th><td class="num${v < 0 ? " neg" : ""}">${m(v)}</td><td class="num${v < 0 ? " neg" : ""}">${plata(v)}</td></tr>`).join("")}
      <tr><th scope="row">Cuotas de deuda al mes</th><td class="num">${plata(r.deudaMes)}</td><td class="num"></td></tr>
      ${actual ? `<tr class="fuerte"><th scope="row">Activos totales</th><td class="num"></td><td class="num">${plata(r.activos)}</td></tr>
      <tr><th scope="row">Pasivos totales</th><td class="num"></td><td class="num">${plata(r.pasivos)}</td></tr>
      <tr class="fuerte"><th scope="row">Patrimonio neto</th><td class="num"></td><td class="num${r.neto < 0 ? " neg" : ""}">${plata(r.neto)}</td></tr>` : ""}
    </tbody></table></div></details></section>`;
}
/* Resumen de una línea en el balance y en el año: la salud completa vive en su propia pantalla */
function saludResumen(pref) {
  const r = saludDe(pref); if (r.isf == null) return "";
  const a = pref ? pref.slice(0, 4) : "";
  return `<button class="salud-enlace" data-sel="salud${a ? ":" + a : ""}">${av(ic("salud"), "var(--ok)")}<span><b>Salud financiera${a ? " de " + a : ""}: ${r.isf} % · ${r.nivel[0]}</b><small>${r.ind.filter(x => x.estado === "ok").length} de ${r.ind.filter(x => x.estado !== "na").length} indicadores en meta · ver gráficos</small></span>${ic("der")}</button>`;
}
/* ---------- Pantalla: salud financiera ---------- */
DET["finanzas.salud"] = arg => {
  if (finBloqueado()) return pantallaBloqueo();
  const hoyA = new Date().getFullYear(), a = Number(arg) || null;
  const anios = [...new Set([...diasConMovs().map(f => Number(f.slice(0, 4))), hoyA])].sort((x, y) => y - x);
  const chips = `<div class="chips salud-periodos" aria-label="Periodo">${[["salud", "Últimos 12 meses", !a], ...anios.map(y => ["salud:" + y, String(y), a === y])]
    .map(([sel, t, on]) => `<button class="chip" aria-pressed="${on}" data-sel="${sel}">${t}</button>`).join("")}</div>`;
  const cuerpoS = saludHoja(a ? a + "-" : "") || hoja(`<p class="suave" style="margin:0">Aún no hay movimientos ${a ? "en " + a : ""} para medir tu salud financiera. Anota lo que entra y sale y aquí verás tus indicadores.</p><div class="botones" style="margin-top:12px"><button class="btn lleno" data-sel="d:${iso(hoyFecha())}">Registrar hoy</button></div>`);
  return cab(av(ic("salud"), "var(--ok)"), "Salud financiera", "Ascenso financiero · tus indicadores", ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], ["Salud financiera", ""]]) + chips + cuerpoS +
    `<div class="botones" style="margin-top:4px"><button class="btn mini" data-sel="patrimonio">${ic("flechasVert")} Activos y pasivos</button><button class="btn mini" data-sel="deudas">${ic("deuda")} Salir de deudas</button></div>`, "max-width:980px");
};
/* Lectura al pasar: el segmento o el mes bajo el puntero (también con el teclado en los segmentos) */
(() => {
  let tip = null;
  const mostrar = (el, x, y) => {
    const [a, b, c] = el.dataset.tip.split("|");
    tip ||= Object.assign(document.createElement("div"), { className: "viz-tip", role: "tooltip" });
    tip.replaceChildren(...[[b, "strong"], [a, "span"], [c, "small"]].map(([t, tag]) => Object.assign(document.createElement(tag), { textContent: t })));
    document.body.append(tip); tip.style.left = Math.min(innerWidth - 180, x + 12) + "px"; tip.style.top = (y - 56) + "px";
  };
  document.addEventListener("pointermove", e => {
    const seg = e.target.closest?.(".peso-barra [data-tip]");
    if (seg) mostrar(seg, e.clientX, e.clientY); else tip?.remove();
    const fig = e.target.closest?.(".linea-meses .lm-caja");
    document.querySelectorAll(".linea-meses").forEach(f => { if (!fig || !f.contains(fig)) { f.querySelector(".lm-tip").hidden = true; f.querySelector(".lm-cruz").setAttribute("hidden", ""); } });
    if (!fig) return;
    const f = fig.closest(".linea-meses"), pts = JSON.parse(f.dataset.puntos), rc = fig.getBoundingClientRect(), fx = (e.clientX - rc.left) / rc.width;
    const p = pts.reduce((a, b) => Math.abs(b.x - fx) < Math.abs(a.x - fx) ? b : a);
    const cruz = f.querySelector(".lm-cruz"); cruz.removeAttribute("hidden"); cruz.setAttribute("x1", p.x * 600); cruz.setAttribute("x2", p.x * 600);
    const t = f.querySelector(".lm-tip"); t.hidden = false; t.style.left = `min(calc(${(p.x * 100).toFixed(1)}% + 10px), calc(100% - 170px))`;
    t.replaceChildren(Object.assign(document.createElement("b"), { textContent: p.m }),
      ...[["ln-flujo", p.f, "Flujo neto"], ["ln-construye", p.c, "Ahorro + inversión"]].map(([k, v, n]) => { const d = document.createElement("div"); d.append(Object.assign(document.createElement("i"), { className: k }), Object.assign(document.createElement("strong"), { textContent: v }), Object.assign(document.createElement("span"), { textContent: n })); return d; }));
  });
  document.addEventListener("focusin", e => { const seg = e.target.closest?.(".peso-barra [data-tip]"); if (seg) { const r = seg.getBoundingClientRect(); mostrar(seg, r.left, r.top); } });
  document.addEventListener("focusout", () => tip?.remove());
})();

/* ---------- Pantalla: patrimonio (activos y pasivos) ---------- */
const TIPOS_PASIVO = [["mala", "Mala (solo cuesta)"], ["buena", "Buena (produce)"]];
/** Una fila editable como las del día: asa para ordenar, campos que se cambian ahí mismo, documentos y quitar. */
function filaPatrimonio(dest, x, n, tipos, valor, acc) {
  return `<tr data-mov="${esc(x.id)}"><td class="asa-col">${n > 1 ? `<button type="button" class="asc-asa" data-mover-mov="${esc(x.id)}" data-orden="${dest}" aria-label="Arrastrar para cambiar el orden (o usa las flechas)" title="Arrastrar para cambiar el orden">${ic("arrastrar")}</button>` : ""}</td>
    <td><input value="${esc(x.nombre)}" maxlength="60" data-acc-change="${acc}" data-arg="${x.id}|nombre" aria-label="Nombre"></td>
    <td><select data-acc-change="${acc}" data-arg="${x.id}|tipo" aria-label="Tipo">${tipos.map(([k, t]) => `<option value="${k}" ${k === x.tipo ? "selected" : ""}>${t}</option>`).join("")}</select></td>
    <td class="num"><input class="num" inputmode="decimal" value="${esc(numAsc(valor))}" data-acc-change="${acc}" data-arg="${x.id}|valor" aria-label="Valor de ${esc(x.nombre)}"></td>
    <td class="acc-mov"><button class="rb${x.r?.length ? " con" : ""}" data-acc="patAdjuntos" data-arg="${dest === "activos" ? "act" : "deu"}:${x.id}" aria-label="Documentos (${x.r?.length || 0})" title="Documentos">${ic("adjunto")}${x.r?.length ? `<small>${x.r.length}</small>` : ""}</button><button class="rb" data-acc="${dest === "activos" ? "activoQuitar" : "deudaQuitar"}" data-arg="${x.id}" aria-label="Quitar ${esc(x.nombre)}">${ic("borrar")}</button></td></tr>`;
}
/** El nombre y el valor de un activo o pasivo nuevo. Si se escribieron al revés (el número en el nombre
 *  y el texto en el valor), se acomodan solos; si falta algo, se dice qué. */
function nombreYValor(nombre, valor, que) {
  const esNum = t => /\d/.test(t || "") && /^[\s$\d.,']+$/.test(t || "");
  nombre = String(nombre || "").trim(); valor = String(valor || "").trim();
  if (!esNum(valor) && esNum(nombre)) [nombre, valor] = [valor, nombre];
  const v = Math.abs(montoFin(valor));
  if (!nombre) toast(`Escribe el nombre del ${que}`);
  else if (!v) toast(`Escribe ${que === "activo" ? "su valor" : "su saldo"} en números (ejemplo: 50.000.000)`);
  return [nombre, v];
}
const formPatrimonio = (form, nombre, ph, tipos) => `<form class="asc-nuevo" data-form="${form}" style="margin-top:12px"><div class="asc-fila-nueva">
  <label class="campo"><span>${nombre}</span><input name="texto" maxlength="60" autocomplete="off" placeholder="${ph}" required></label>
  <label class="campo"><span>Tipo</span><select name="tipo">${tipos.map(([k, n]) => `<option value="${k}">${n}</option>`).join("")}</select></label>
  <label class="campo"><span>${form === "activoNuevo" ? "Valor hoy" : "Saldo hoy"}</span><input name="valor" inputmode="decimal" autocomplete="off" placeholder="${plata(0)}" required></label>
  <button class="btn lleno" type="submit">Agregar</button></div></form>`;
DET["finanzas.patrimonio"] = () => {
  if (finBloqueado()) return pantallaBloqueo();
  const l = activosDatos(), led = sumar(diasConMovs().flatMap(movsDe)).construido, deudas = deudasHoy(), suma = ledgerSuma(l);
  const act = l.reduce((a, x) => a + (Number(x.valor) || 0), 0) + (suma ? led : 0), pas = deudas.reduce((a, x) => a + x.actual, 0);
  const cabeza = (n, v) => `<thead><tr><th class="asa-col"><span class="oculto">Ordenar</span></th><th>${n}</th><th>Tipo</th><th class="num">${v}</th><th><span class="oculto">Documentos y quitar</span></th></tr></thead>`;
  return cab(av(ic("flechasVert"), "var(--ok)"), "Activos y pasivos", "Ascenso financiero · tu patrimonio neto", ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], ["Activos y pasivos", ""]]) +
    `<div class="asc-cifras"><div class="asc-cifra c-ing"><span>Activos totales</span><b>${plata(act)}</b></div><div class="asc-cifra c-gas"><span>Pasivos totales</span><b>${plata(pas)}</b></div><div class="asc-cifra c-disp"><span>Patrimonio neto</span><b class="${act - pas < 0 ? "neg" : ""}">${plata(act - pas)}</b></div></div>` +
    hoja(`<h3 style="margin:0 0 4px">Lo que tienes</h3><p class="suave" style="margin:0 0 10px">Un activo pone dinero en tu bolsillo o guarda valor: cuentas, inversiones, tu casa, tu negocio. Escribe su valor de hoy.</p>
      ${formPatrimonio("activoNuevo", "Activo", "Casa, carro, cuenta de ahorros…", TIPOS_ACTIVO)}
      <div class="asc-tabla" style="margin-top:14px"><table class="asc-movs asc-pat">${cabeza("Activo", "Valor hoy")}<tbody>
        ${l.map(x => filaPatrimonio("activos", x, l.length, TIPOS_ACTIVO, Number(x.valor) || 0, "activoCampo")).join("")}
        <tr class="fija"><td></td><th scope="row" class="pat-nom">Ahorro e inversión del libro de cuentas</th><td class="suave">${suma ? "Se suma solo" : "No se suma: ya escribiste el saldo de tus cuentas e inversiones"}</td><td class="num"${suma ? "" : ' style="text-decoration:line-through;opacity:.6"'}>${plata(led)}</td><td></td></tr>
      </tbody><tfoot><tr><th colspan="3" scope="row">Activos totales</th><td class="num">${plata(act)}</td><td></td></tr></tfoot></table></div>`) +
    hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Lo que debes</h3><button class="btn mini" data-sel="deudas">${ic("deuda")} Salir de deudas</button></div>
      <p class="suave" style="margin:4px 0 10px">Una deuda buena produce (negocio, estudio, vivienda); una mala solo cuesta. La tasa y la cuota mínima se completan en Salir de deudas.</p>
      ${formPatrimonio("pasivoNuevo", "Pasivo", "Tarjeta, crédito de libranza, préstamo…", TIPOS_PASIVO)}
      ${deudas.length ? `<div class="asc-tabla" style="margin-top:14px"><table class="asc-movs asc-pat">${cabeza("Pasivo", "Saldo hoy")}<tbody>
        ${deudas.map(x => filaPatrimonio("deudas", x, deudas.length, TIPOS_PASIVO, x.actual, "pasivoCampo")).join("")}
      </tbody><tfoot><tr><th colspan="3" scope="row">Pasivos totales</th><td class="num">${plata(pas)}</td><td></td></tr></tfoot></table></div>`
        : `<p class="suave" style="margin:12px 0 0">Sin deudas anotadas.</p>`}`), "max-width:980px");
};
/** Guarda el orden que la persona eligió al arrastrar: los de un día, los activos o los pasivos. */
window.guardarOrden = function (dest, ids) {
  if (dest.startsWith("dia:")) return guardarOrdenDia(dest.slice(4), ids);
  const pos = new Map(ids.map((id, i) => [id, i])), ord = l => [...l].sort((a, b) => (pos.get(a.id) ?? 1e6) - (pos.get(b.id) ?? 1e6));
  if (dest === "activos") guardarActivos(ord(activosDatos()));
  else if (dest === "deudas") { const d = deudasDatos(); d.lista = ord(d.lista); guardarDeudas(d); }
};
Object.assign(ACC, {
  activoCampo(el, arg) {
    const [id, k] = arg.split("|"), l = activosDatos(), x = l.find(y => y.id === id); if (!x) return;
    if (k === "valor") { const v = Math.abs(montoFin(el.value)); if (!v) { toast("Escribe un valor mayor que cero"); pintarDetalle(); return; } x.valor = v; }
    else if (k === "nombre") { if (!el.value.trim()) { pintarDetalle(); return; } x.nombre = el.value.trim().slice(0, 60); }
    else x.tipo = el.value;
    guardarActivos(l);
  },
  activoQuitar(_, id) { const l = activosDatos(), x = l.find(y => y.id === id); guardarActivos(l.filter(y => y.id !== id)); if (x) toast(`${x.nombre} quitado`, { accion: "Deshacer", alHacer: () => guardarActivos([...activosDatos(), x]) }); },
  /** El saldo de hoy es lo que se debía menos lo pagado: al cambiarlo se ajusta lo que se debía. */
  pasivoCampo(el, arg) {
    const [id, k] = arg.split("|"), d = deudasDatos(), x = d.lista.find(y => y.id === id); if (!x) return;
    if (k === "valor") fijarSaldo(x, Math.abs(montoFin(el.value)));
    else if (k === "nombre") { if (!el.value.trim()) { pintarDetalle(); return; } x.nombre = el.value.trim().slice(0, 60); }
    else x.tipo = el.value === "buena" ? "buena" : "mala";
    guardarDeudas(d);
  },
  patAdjuntos(_, clave) { abrirRecibos(clave); },
});
window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  activoNuevo(form, datos, texto0) {
    const [texto, v] = nombreYValor(texto0, datos.get("valor"), "activo"); if (!texto || !v) return;
    guardarActivos([...activosDatos(), { id: "a" + nuevoId(), nombre: texto.slice(0, 60), tipo: datos.get("tipo") || "otro", valor: v }]); form.reset(); toast("Activo agregado"); pintarDetalle();
    setTimeout(() => document.querySelector('[data-form="activoNuevo"] [name="texto"]')?.focus(), 50);
  },
  pasivoNuevo(form, datos, texto0) {
    const [texto, saldo] = nombreYValor(texto0, datos.get("valor"), "pasivo"); if (!texto || !saldo) return;
    const d = deudasDatos(); d.lista.push({ id: "d" + nuevoId(), nombre: texto.slice(0, 60), saldo, tasa: 0, minimo: 0, tipo: datos.get("tipo") === "buena" ? "buena" : "mala", desde: iso(hoyFecha()), desdeT: nuevoId() });
    guardarDeudas(d); form.reset(); toast("Pasivo agregado: completa su tasa y cuota en Salir de deudas"); pintarDetalle();
    setTimeout(() => document.querySelector('[data-form="pasivoNuevo"] [name="texto"]')?.focus(), 50);
  },
});

/* ---------- Privacidad y capas de seguridad ---------- */
const publicaFin = () => respuesta("fin#visibilidad") === "publica";
const bloqueoFin = () => respuesta("fin#bloqueo") === "1" && !!respuesta("fin#pin");
const ocultarFuera = () => !publicaFin() && respuesta("fin#ocultar") === "1";
/** Fuera del módulo, los montos se ocultan si así lo eligió la persona. */
window.plataFuera = v => ocultarFuera() ? "•••••" : plata(v);
async function hashPin(pin, sal) {
  const enc = new TextEncoder(), clave = await crypto.subtle.importKey("raw", enc.encode(pin), "PBKDF2", false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt: enc.encode(sal), iterations: 120000 }, clave, 256);
  return [...new Uint8Array(bits)].map(b => b.toString(16).padStart(2, "0")).join("");
}
/** Minutos sin uso tras los que el módulo se vuelve a cerrar (1, 5 o 15; por defecto 5). */
const finMinutos = () => [1, 5, 15].includes(Number(respuesta("fin#cierre"))) ? Number(respuesta("fin#cierre")) : 5;
const finBloqueado = () => (window.FINC?.activo() && !FINC.dek) || (bloqueoFin() && !(estado.ascAbierto && Date.now() - estado.ascAbierto < finMinutos() * 60 * 1000));
/* El momento del último uso del módulo se guarda en la sesión de esta pestaña: así sobrevive a que el teléfono
   recargue la página al volver de otra app, y el módulo solo se cierra cuando de verdad pasaron los minutos elegidos. */
(() => {
  const K = "suroute-fin-abierto"; let v = 0;
  try { v = Number(sessionStorage.getItem(K)) || 0; } catch {}
  Object.defineProperty(estado, "ascAbierto", { configurable: true, enumerable: true, get: () => v,
    set: x => { v = Number(x) || 0; try { v ? sessionStorage.setItem(K, String(v)) : sessionStorage.removeItem(K); } catch {} } });
})();
/** Cerrar el módulo también olvida la llave del cifrado. */
const finCerrar = () => { estado.ascAbierto = 0; window.FINC?.cerrar(); };
/* Cada toque o tecla dentro del módulo cuenta como uso; al pasar el tiempo sin uso, se cierra solo */
["pointerdown", "keydown"].forEach(t => document.addEventListener(t, () => { if (estado.sec === "finanzas" && estado.ascAbierto && !finBloqueado()) estado.ascAbierto = Date.now(); }, true));
setInterval(() => { if (bloqueoFin() && estado.ascAbierto && Date.now() - estado.ascAbierto >= finMinutos() * 60 * 1000) { finCerrar(); if (estado.sec === "finanzas") { pintarLista(); pintarDetalle(); } } }, 10000);
/* Intentos: tras 5 PIN errados, una espera que crece (30 s, 1 min, 5 min, 15 min) y que sobrevive a recargar la página */
const FIN_ESPERAS = [30, 60, 300, 900];
const finIntentos = () => { try { return JSON.parse(localStorage.getItem("suroute-fin-intentos") || "{}"); } catch { return {}; } };
const guardarIntentos = o => { try { localStorage.setItem("suroute-fin-intentos", JSON.stringify(o)); } catch {} };
const finEspera = () => Math.max(0, (finIntentos().hasta || 0) - Date.now());
/* Passkey: abrir con la huella, el rostro o Windows Hello de este aparato (WebAuthn). La credencial vive en el aparato. */
const b64u = b => btoa(String.fromCharCode(...new Uint8Array(b))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const desdeB64u = t => Uint8Array.from(atob(t.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((t.length + 3) % 4)), c => c.charCodeAt(0));
const passkeyId = () => { try { return localStorage.getItem("suroute-fin-passkey") || ""; } catch { return ""; } };
const passkeyPosible = () => !!window.PublicKeyCredential && !!navigator.credentials?.create && isSecureContext;
async function crearPasskey() {
  const cred = await navigator.credentials.create({ publicKey: {
    rp: { name: "SuRoute" }, challenge: crypto.getRandomValues(new Uint8Array(32)),
    user: { id: crypto.getRandomValues(new Uint8Array(16)), name: "Ascenso financiero", displayName: "Ascenso financiero · SuRoute" },
    pubKeyCredParams: [{ type: "public-key", alg: -7 }, { type: "public-key", alg: -257 }],
    authenticatorSelection: { authenticatorAttachment: "platform", userVerification: "required", residentKey: "discouraged" }, timeout: 60000 } });
  try { localStorage.setItem("suroute-fin-passkey", b64u(cred.rawId)); } catch {}
}
async function usarPasskey() {
  await navigator.credentials.get({ publicKey: { challenge: crypto.getRandomValues(new Uint8Array(32)), userVerification: "required", timeout: 60000,
    allowCredentials: [{ type: "public-key", id: desdeB64u(passkeyId()) }] } });
}
// Al salir de la pestaña o de la app ya no se cierra al instante: al volver, se cierra solo si pasaron los minutos elegidos sin uso
document.addEventListener("visibilitychange", () => { if (!document.hidden && bloqueoFin() && estado.ascAbierto && Date.now() - estado.ascAbierto >= finMinutos() * 60 * 1000) {
  finCerrar(); if (estado.sec === "finanzas") { pintarLista(); pintarDetalle(); } } });
function pantallaBloqueo() {
  if (estado.finPideCodigo && window.pantallaCodigo) return pantallaCodigo();
  // En pantallas táctiles se usa el teclado de la pantalla (no sale el del sistema encima); en computador se escribe directo
  const tactil = matchMedia("(pointer: coarse)").matches;
  const espera = finEspera(), teclas = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "borrar", "0", "ok"];
  // El libro de cuentas sellado sobre un mapa de orientación: el recorrido termina en la cumbre
  return cab(av(ic("candado"), "var(--ok)"), "Ascenso financiero", "Privado · bloqueado") + `<div class="det-cuerpo bloqueo-escena">
    <div class="bloqueo-mapa">${window.mapaOrientacion ? mapaOrientacion() : ""}</div>
    <div class="pin-hoja">
      <div class="pin-sello">${ic("candado")}</div>
      <h2>Tus finanzas están protegidas</h2>
      <p class="suave">${passkeyId() ? "Ábrelas con tu huella o rostro, o con tu PIN." : "Escribe tu PIN para abrir el libro de cuentas."} Se vuelve a cerrar tras ${finMinutos()} ${finMinutos() === 1 ? "minuto" : "minutos"} sin uso o al salir.</p>
      ${passkeyId() && passkeyPosible() ? `<button class="btn lleno pin-huella" data-acc="ascPasskey">${ic("huella")} Abrir con huella o rostro</button>` : ""}
      <form data-form="ascPin" class="pin-form">
        <label class="pin-puntos" aria-label="${largoPin() ? `PIN de ${largoPin()} números` : "PIN de 4 a 6 números"}" data-largo="${largoPin() || ""}">
          <input name="texto" type="password" inputmode="${tactil ? "none" : "numeric"}" autocomplete="off" maxlength="6" pattern="[0-9]{4,6}" data-pin required ${espera ? "disabled" : tactil ? "" : "autofocus"}>
          ${[0, 1, 2, 3, 4, 5].map(i => `<i class="${i >= (largoPin() || 4) ? "opc" : ""}"></i>`).join("")}
        </label>
        <div class="pin-teclado" role="group" aria-label="Teclado del PIN">${teclas.map(k => k === "ok"
          ? `<button type="submit" class="pin-ok" aria-label="Abrir" ${espera ? "disabled" : ""}>${ic("check")}</button>`
          : k === "borrar" ? `<button type="button" class="pin-t pin-borrar" data-pin-tecla="borrar" aria-label="Borrar" ${espera ? "disabled" : ""}>${ic("izq")}</button>`
          : `<button type="button" class="pin-t" data-pin-tecla="${k}" ${espera ? "disabled" : ""}>${k}</button>`).join("")}</div>
      </form>
      ${espera ? `<p class="pin-espera">Demasiados intentos. Espera ${espera > 90000 ? Math.ceil(espera / 60000) + " minutos" : Math.ceil(espera / 1000) + " segundos"}.</p>` : ""}
      ${Store.nube?.sb ? `<button class="btn texto pin-tel" data-acc="finAprobarQR">${ic("telefono")} Aprobar con mi teléfono</button>` : ""}
    </div></div>`;
}
/** Los puntos del PIN siguen a lo que se escribe (teclado del aparato o el de la pantalla). */
/** Cuántos números tiene el PIN (se guarda junto al hash: "sal.hash.largo"); 0 si es un PIN viejo sin ese dato. */
const largoPin = () => Number((respuesta("fin#pin") || "").split(".")[2]) || 0;
/** Los puntos siguen a lo que se escribe: tantos como números tiene el PIN (o los escritos, mínimo 4, en un PIN viejo).
 *  Al completar el último número se abre solo, sin tocar ✓ (cuenta como un intento normal). */
const pintarPuntosPin = inp => {
  const n = inp.value.length, L = Number(inp.parentElement.dataset.largo) || 0;
  inp.parentElement.querySelectorAll("i").forEach((p, i) => { p.classList.toggle("lleno", i < n); p.classList.toggle("ver", i < (L || Math.max(4, n))); });
  if (L && n === L && !inp.form.dataset.enviando) { inp.form.dataset.enviando = "1"; setTimeout(() => inp.form.requestSubmit(), 120); }
};
document.addEventListener("input", e => { if (e.target.matches?.("[data-pin]")) { e.target.value = e.target.value.replace(/\D/g, "").slice(0, 6); pintarPuntosPin(e.target); } });
document.addEventListener("click", e => {
  const t = e.target.closest?.("[data-pin-tecla]"); if (!t) return;
  const inp = t.closest("form").querySelector("[data-pin]"), k = t.dataset.pinTecla;
  inp.value = k === "borrar" ? inp.value.slice(0, -1) : (inp.value + k).slice(0, 6); pintarPuntosPin(inp);
  navigator.vibrate?.(8);
});
function privacidadHoja() {
  const pub = publicaFin();
  return hoja(`<h3 id="fin-privacidad" style="margin:0 0 4px">Privacidad</h3><p class="suave" style="margin:0 0 10px">Tus cuentas son tuyas. Elige si son solo para ti o si quieres compartir tu avance (solo porcentajes, nunca montos).</p>
    <div class="seg" role="radiogroup" aria-label="Privacidad" style="grid-template-columns:1fr 1fr;max-width:420px"><button type="button" role="radio" aria-checked="${!pub}" class="seg-b t-gas" data-acc="ascVisibilidad" data-arg="privada">Privada</button><button type="button" role="radio" aria-checked="${pub}" class="seg-b t-ing" data-acc="ascVisibilidad" data-arg="publica">Pública</button></div>
    ${pub ? `<p class="suave" style="margin:12px 0 0">Puedes compartir tu salud financiera y tu avance contra las deudas en la comunidad. Los montos, los recibos y los movimientos siguen siendo privados.</p>`
      : `<div class="capas"><div class="capa">${ic("check")}<span><b>Solo tu cuenta</b><small>Nadie más puede leer tus movimientos: la base de datos solo los entrega a tu sesión.</small></span></div>
        <div class="capa">${ic("candado")}<span><b>Bloqueo con PIN</b><small>${bloqueoFin() ? `Activo: el módulo pide tu PIN y se cierra tras ${finMinutos()} ${finMinutos() === 1 ? "minuto" : "minutos"} sin uso, o cuando lo bloqueas tú. En la app se abre con tu huella o rostro.` : "Pide un PIN para abrir este módulo en la web (en la app, tu huella o rostro)."}</small></span>
          ${bloqueoFin() ? `<button class="btn mini" data-acc="ascQuitarPin">Quitar</button>` : `<button class="btn mini lleno" data-acc="ascPonerPin">Activar</button>`}</div>
        ${bloqueoFin() ? `<div class="capa">${ic("reloj")}<span><b>Se cierra solo</b><small>Tras estos minutos sin usar el módulo, aunque salgas a otra pestaña o app y vuelvas.</small></span>
          <span class="seg cierre-min" role="radiogroup" aria-label="Minutos sin uso">${[1, 5, 15].map(m => `<button type="button" role="radio" class="seg-b" aria-checked="${finMinutos() === m}" data-acc="ascCierre" data-arg="${m}">${m} min</button>`).join("")}</span></div>
        ${passkeyPosible() ? `<div class="capa">${ic("huella")}<span><b>Huella, rostro o Windows Hello</b><small>${passkeyId() ? "Activo en este aparato: abres sin escribir el PIN." : "Abre el módulo con el desbloqueo de este aparato, sin escribir el PIN. El PIN queda de respaldo."}</small></span>
          ${passkeyId() ? `<button class="btn mini" data-acc="ascPasskeyQuitar">Quitar</button>` : `<button class="btn mini lleno" data-acc="ascPasskeyCrear">Activar</button>`}</div>` : ""}` : ""}
        <div class="capa">${ic("escudo")}<span><b>Cifrado de extremo a extremo</b><small>${window.FINC?.activo() ? "Activo: tus montos se cifran en tu aparato antes de guardarse. Nadie más puede leerlos. Guarda tu código de recuperación de 12 palabras." : bloqueoFin() ? "Cifra tus montos en tu aparato con una llave que solo tú tienes, con un código de recuperación de 12 palabras." : "Activa primero el bloqueo con PIN para poder cifrar tus finanzas."}</small></span>
          ${window.FINC?.activo() ? `<button class="btn mini" data-acc="finCifradoQuitar">Quitar</button>` : bloqueoFin() ? `<button class="btn mini lleno" data-acc="finCifradoActivar">Activar</button>` : ""}</div>
        <div class="capa">${ic("ojo")}<span><b>Ocultar montos fuera del módulo</b><small>En Hoy, el planificador y Mi ruta verás ••••• en vez de cifras.</small></span><input type="checkbox" data-acc-change="ascOcultar" ${respuesta("fin#ocultar") === "1" ? "checked" : ""} aria-label="Ocultar montos fuera del módulo"></div>
        <div class="capa">${ic("adjunto")}<span><b>Recibos en un archivo privado</b><small>Tus fotos y PDF se guardan en una carpeta solo tuya y se abren con enlaces que vencen en minutos.</small></span></div></div>`}`);
}

/* ---------- Recibos (fotos y PDF) ---------- */
const IDB = {
  db: null,
  abrir() { return this.db ||= new Promise((ok, mal) => { const r = indexedDB.open("rutacima-recibos", 1); r.onupgradeneeded = () => r.result.createObjectStore("archivos"); r.onsuccess = () => ok(r.result); r.onerror = () => mal(r.error); }); },
  async poner(k, v) { const db = await this.abrir(); return new Promise((ok, mal) => { const t = db.transaction("archivos", "readwrite"); t.objectStore("archivos").put(v, k); t.oncomplete = ok; t.onerror = () => mal(t.error); }); },
  async leer(k) { const db = await this.abrir(); return new Promise((ok, mal) => { const q = db.transaction("archivos").objectStore("archivos").get(k); q.onsuccess = () => ok(q.result); q.onerror = () => mal(q.error); }); },
  async quitar(k) { const db = await this.abrir(); return new Promise(ok => { const t = db.transaction("archivos", "readwrite"); t.objectStore("archivos").delete(k); t.oncomplete = ok; t.onerror = ok; }); },
};
/** Las fotos grandes se reducen (2000 px, JPEG) para que el recibo se lea bien y pese poco. */
async function prepararArchivo(f) {
  if (!f.type.startsWith("image/") || f.type === "image/gif") return f;
  try {
    const img = await createImageBitmap(f), k = Math.min(1, 2000 / Math.max(img.width, img.height));
    if (k === 1 && f.size < 1.5e6) return f;
    const c = document.createElement("canvas"); c.width = Math.round(img.width * k); c.height = Math.round(img.height * k);
    c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
    const b = await new Promise(ok => c.toBlob(ok, "image/jpeg", 0.85));
    return new File([b], f.name.replace(/\.\w+$/, "") + ".jpg", { type: "image/jpeg" });
  } catch { return f; }
}
/** Dónde se guardan los adjuntos: un movimiento del día ("mov:fecha|id"), un activo ("act:id") o un pasivo ("deu:id"). */
function adjuntoDe(clave) {
  const [k, resto] = [clave.slice(0, 3), clave.slice(4)];
  if (k === "act") return { x: () => activosDatos().find(y => y.id === resto), sub: x => `${esc(x.nombre)} · ${plata(Number(x.valor) || 0)}`, titulo: "Documentos",
    cambiar: fn => { const l = activosDatos(), y = l.find(z => z.id === resto); if (y) { fn(y); guardarActivos(l); } } };
  if (k === "deu") return { x: () => deudasHoy().find(y => y.id === resto), sub: x => `${esc(x.nombre)} · ${plata(x.actual)}`, titulo: "Documentos",
    cambiar: fn => { const d = deudasDatos(), y = d.lista.find(z => z.id === resto); if (y) { fn(y); guardarDeudas(d); } } };
  const [fecha, id] = resto.split("|");
  return { x: () => movsDe(fecha).find(y => y.id === id), sub: x => `${esc(x.n || catDe(x.t, x.c)?.[1] || "")} · ${plata(x.m)}`, titulo: "Recibos", cambiar: fn => cambiarMov(resto, fn) };
}
async function subirRecibo(clave, archivo) {
  if (!/^image\/|application\/pdf/.test(archivo.type)) { toast("Solo fotos o PDF"); return; }
  if (archivo.size > 15e6) { toast("El archivo pesa más de 15 MB"); return; }
  const f = await prepararArchivo(archivo), id = "r" + nuevoId(), ext = f.type === "application/pdf" ? "pdf" : (f.type.split("/")[1] || "jpg").replace("jpeg", "jpg");
  let ruta;
  if (Store.nube) {
    ruta = `${Store.nube.dueno}/${id}.${ext}`;
    const up = await Store.nube.sb.storage.from("recibos").upload(ruta, f, { contentType: f.type, upsert: false });
    if (up.error) { errorNube(up.error); return; }
  } else { ruta = `local:${id}.${ext}`; await IDB.poner(ruta, f); }
  adjuntoDe(clave).cambiar(x => { x.r = [...(x.r || []), { id, nom: String(archivo.name || "recibo").slice(0, 80), tipo: f.type, ruta }]; });
  toast("Archivo guardado");
}
async function urlRecibo(r) {
  if (r.ruta.startsWith("local:")) { const b = await IDB.leer(r.ruta); return b ? URL.createObjectURL(b) : null; }
  if (!Store.nube) return null;
  const { data, error } = await Store.nube.sb.storage.from("recibos").createSignedUrl(r.ruta, 600);
  if (error) { errorNube(error); return null; }
  return data.signedUrl;
}
async function abrirRecibos(clave) {
  const o = adjuntoDe(clave), x = o.x(); if (!x) return;
  const rs = x.r || [];
  const v = ventanaCuenta(`<h3 style="margin-top:0">${o.titulo}</h3><p class="suave" style="margin-top:0">${o.sub(x)}</p>
    <div class="recibos">${rs.map(r => `<div class="recibo" data-ruta="${esc(r.ruta)}"><span class="recibo-vista">${r.tipo === "application/pdf" ? ic("pdf") : ic("foto")}</span><span class="recibo-nom">${esc(r.nom)}</span>
      <button class="btn mini" data-ver="${esc(r.id)}">Ver</button><button class="rb" data-quitar="${esc(r.id)}" aria-label="Quitar ${esc(r.nom)}">${ic("borrar")}</button></div>`).join("") || `<p class="suave">${o.titulo === "Recibos" ? "Aún no hay recibos. Agrega la foto de la factura o el PDF para tener todo a mano." : "Aún no hay documentos. Agrega la escritura, el extracto o el contrato para tener todo a mano."}</p>`}</div>
    <label class="btn lleno" style="display:inline-flex;gap:6px;align-items:center;cursor:pointer">${ic("adjunto")} Agregar foto o PDF<input type="file" accept="image/*,application/pdf" capture="environment" hidden></label>
    <p class="suave" style="font-size:12.5px">${Store.nube ? "Se guardan en tu carpeta privada; solo tú puedes abrirlos." : "En la demostración se guardan solo en este navegador."}</p>
    <div class="botones"><button class="btn" type="button" data-cerrar>Listo</button></div>`, v => {
    v.querySelector("[data-cerrar]").onclick = () => v.remove();
    v.querySelector("input[type=file]").onchange = async e => { const a = e.target.files?.[0]; if (!a) return; e.target.closest("label").classList.add("cargando"); await subirRecibo(clave, a); v.remove(); abrirRecibos(clave); };
    v.querySelectorAll("[data-ver]").forEach(b => b.onclick = async () => {
      const r = rs.find(y => y.id === b.dataset.ver), url = r && await urlRecibo(r); if (!url) { toast("No se pudo abrir el archivo"); return; }
      const fila = b.closest(".recibo"); fila.querySelector(".recibo-vista").innerHTML = r.tipo === "application/pdf" ? ic("pdf") : `<img src="${url}" alt="${esc(r.nom)}">`;
      window.open(url, "_blank", "noopener");
    });
    v.querySelectorAll("[data-quitar]").forEach(b => b.onclick = async () => {
      const r = rs.find(y => y.id === b.dataset.quitar); if (!r) return;
      o.cambiar(y => { y.r = (y.r || []).filter(z => z.id !== r.id); });
      if (r.ruta.startsWith("local:")) IDB.quitar(r.ruta); else Store.nube?.sb.storage.from("recibos").remove([r.ruta]);
      toast("Archivo quitado"); v.remove(); abrirRecibos(clave);
    });
  });
}

/* ---------- Pantalla: salir de deudas ---------- */
/** Medidor semicircular de Material 3 para el Índice de Salud Financiera (0 a 100). */
function medidorIsf(v, etiqueta, tono) {
  const a = Math.max(0, Math.min(100, v ?? 0)) / 100, L = Math.PI * 52;
  return `<figure class="isf-medidor ${tono}"><svg viewBox="0 0 120 70" aria-hidden="true"><path class="pista" d="M8 64a52 52 0 0 1 104 0"/>
    <path class="valor" d="M8 64a52 52 0 0 1 104 0" style="stroke-dasharray:${L * a} ${L}"/></svg>
    <b>${v == null ? "—" : v}</b><figcaption>${etiqueta}</figcaption></figure>`;
}
/** Así baja tu deuda: el método elegido (área) frente a pagar solo los mínimos (línea punteada), con cada deuda cerrada marcada. */
function graficaDeudas(plan, base, lista) {
  const n = Math.max(plan.serie.length, Math.min(base.serie.length, plan.serie.length * 2.2 | 0, 120)), alto = Math.max(...plan.serie, ...base.serie.slice(0, n), 1);
  const W = 640, H = 200, x = k => 8 + k / Math.max(1, n - 1) * (W - 16), y = v => 14 + (1 - v / alto) * (H - 40);
  const linea = s => s.slice(0, n).map((v, k) => `${k ? "L" : "M"}${x(k).toFixed(1)} ${y(v).toFixed(1)}`).join("");
  const area = linea(plan.serie) + `L${x(plan.serie.length - 1).toFixed(1)} ${H - 26}L${x(0)} ${H - 26}Z`;
  const hitos = lista.filter(d => plan.fin[d.id]).map(d => { const k = plan.fin[d.id]; return `<g class="hito"><circle cx="${x(k).toFixed(1)}" cy="${y(plan.serie[k] || 0).toFixed(1)}" r="5"/><title>${esc(d.nombre)}: pagada en ${mesesDespues(k)}</title></g>`; }).join("");
  const marcas = [0, Math.round((n - 1) / 2), n - 1].map(k => `<text x="${x(k).toFixed(1)}" y="${H - 8}" text-anchor="${k === 0 ? "start" : k === n - 1 ? "end" : "middle"}">${k === 0 ? "Hoy" : MES_C[(new Date().getMonth() + k) % 12] + " " + String(new Date(new Date().getFullYear(), new Date().getMonth() + k, 1).getFullYear()).slice(2)}</text>`).join("");
  return `<figure class="deuda-grafica"><svg viewBox="0 0 ${W} ${H}" role="img" aria-label="Tu deuda baja de ${plata(alto)} a cero en ${plan.meses || "—"} meses; con solo mínimos tardarías ${base.meses || "más de 50 años"}">
    <defs><linearGradient id="dg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="var(--burdeos)" stop-opacity=".32"/><stop offset="1" stop-color="var(--burdeos)" stop-opacity=".03"/></linearGradient></defs>
    <line class="eje" x1="8" x2="${W - 8}" y1="${H - 26}" y2="${H - 26}"/>
    <path class="base" d="${linea(base.serie)}"/><path class="area" d="${area}" fill="url(#dg)"/><path class="linea" d="${linea(plan.serie)}"/>${hitos}${marcas}
    <text class="tope" x="${W - 8}" y="${y(alto) - 2}" text-anchor="end">${plata(Math.round(alto))}</text></svg>
    <figcaption><span><i class="ley-metodo"></i>Tu método</span><span><i class="ley-base"></i>Solo mínimos</span><span><i class="ley-hito"></i>Deuda pagada</span></figcaption></figure>`;
}
/**
 * Así se aplica el método: el orden en que atacas tus deudas (y por qué), qué pagas este mes a cada una
 * y el calendario mes a mes con lo que recibe cada deuda y lo que debes al final de cada mes.
 */
function aplicarMetodo(d, plan, vivas, fechaFin) {
  const nombre = (METODOS_DEUDA.find(m => m[0] === d.metodo) || [])[1] || "";
  const porque = x => { const t = Number(x.tasa) || 0, mn = Number(x.minimo) || 0;
    return { avalancha: `${t.toLocaleString(ascLocale)} % de interés`, bola: `saldo de ${plata(x.actual)}`,
      flujo: mn ? `${(x.actual / mn).toLocaleString(ascLocale, { maximumFractionDigits: 1 })} meses de cuota (saldo ÷ mínimo)` : "sin mínimo",
      hibrido: x.actual <= 3 * (mn + d.extra) ? "se cierra en 3 meses o menos" : `${t.toLocaleString(ascLocale)} % de interés`, propio: "tu orden" }[d.metodo] || ""; };
  const orden = vivas.slice().sort((a, b) => (plan.fin[a.id] || 1e9) - (plan.fin[b.id] || 1e9));
  const mes1 = plan.pagos[0]?.por || {}, foco = orden.find(x => (mes1[x.id] || 0) > (Number(x.minimo) || 0) + 0.5);
  const totalMes = orden.reduce((a, x) => a + (mes1[x.id] || 0), 0);
  const filas = plan.pagos.slice(0, Math.min(plan.pagos.length, estado.deudasTodo ? 120 : 12));
  const corto = s => s.length > 14 ? s.slice(0, 13) + "…" : s;
  return hoja(`<h3 style="margin:0 0 4px">Así se aplica ${esc(nombre)}</h3>
    <p class="suave" style="margin:0 0 12px">Pagas el mínimo de todas y lo extra va a una sola. Cuando esa termina, todo lo que le pagabas pasa a la siguiente: la bola crece.</p>
    <h4 class="sub-h">El orden de ataque</h4>
    <ol class="ataque">${orden.map((x, i) => `<li><span class="orden dc" style="--dc:${colorDeuda(x.id)}">${i + 1}</span><div><b>${esc(x.nombre)}</b><small>${porque(x)} · la eliminas en ${fechaFin(plan.fin[x.id])}</small></div></li>`).join("")}</ol>
    <h4 class="sub-h">Este mes pagas así</h4>
    <div class="este-mes">${orden.map(x => { const v = mes1[x.id] || 0, extra = v - (Number(x.minimo) || 0) > 0.5;
      return `<div class="${extra ? "foco" : ""}"><span>${esc(x.nombre)}${extra ? ` <i>Recibe el extra</i>` : ""}</span><b>${plata(Math.round(v))}</b></div>`; }).join("")}
      <div class="total"><span>Total del mes</span><b>${plata(Math.round(totalMes))}</b></div></div>
    ${foco ? `<p class="suave" style="margin:8px 0 0;font-size:13px">Todo lo que puedes pagar de más va a <b>${esc(foco.nombre)}</b>; a las demás, solo su mínimo.</p>` : ""}
    <details class="calendario-deudas"${estado.deudasCal ? " open" : ""}><summary data-acc="deudasCal">Mes a mes: qué recibe cada deuda</summary>
      <div class="asc-tabla"><table><thead><tr><th>Mes</th>${orden.map(x => `<th class="num" title="${esc(x.nombre)}">${esc(corto(x.nombre))}</th>`).join("")}<th class="num">Debes al final</th></tr></thead><tbody>
      ${(() => { const n = {}; orden.forEach(x => { n[x.id] = x.avance ? x.avance.k : 0; });   // el número de cada cuota sigue desde las ya pagadas
        return filas.map((f, k) => `<tr><th scope="row">${fechaFin(k + 1)}</th>${orden.map(x => { const v = f.por[x.id] || 0, fin = plan.fin[x.id] === k + 1, extra = v - (Number(x.minimo) || 0) > 0.5;
          if (v > 0.5) n[x.id]++;
          const i = Math.min(v, f.int?.[x.id] || 0), cap = Math.max(0, v - i);
          return `<td class="num${fin ? " fin" : extra ? " extra" : ""}">${v > 0.5 ? `<b>${plata(Math.round(v))}${fin ? " ✓" : ""}</b><small class="cal-cuota">Cuota ${n[x.id]}${x.avance ? ` de ${x.avance.n}` : ""}</small><small class="cal-det">Capital ${plata(Math.round(cap))}</small><small class="cal-det">Interés ${plata(Math.round(i))}</small>` : "—"}</td>`; }).join("")}<td class="num">${plata(Math.round(f.saldo))}</td></tr>`).join(""); })()}
      </tbody></table></div>
      ${plan.pagos.length > 12 ? `<button class="btn mini" data-acc="deudasTodo">${estado.deudasTodo ? "Ver solo 12 meses" : `Ver los ${Math.min(plan.pagos.length, 120)} meses`}</button>` : ""}
      <p class="suave" style="font-size:12.5px;margin:8px 0 0"><span class="ley-extra"></span> recibe el extra · ✓ la eliminas ese mes</p></details>`);
}
DET["finanzas.deudas"] = () => {
  if (finBloqueado()) return pantallaBloqueo();
  const d = deudasDatos(), lista = deudasHoy(), total = lista.reduce((a, x) => a + x.actual, 0), pagado = lista.reduce((a, x) => a + x.pagado, 0);
  const vivas = lista.filter(x => x.actual > 0);
  const planes = Object.fromEntries(METODOS_DEUDA.map(([m]) => [m, planDeudas(lista, m, d.extra)]));
  const plan = planes[d.metodo], base = planDeudas(lista, "minimos", 0);
  const conFecha = METODOS_DEUDA.filter(([m]) => planes[m].meses);
  const masRapido = conFecha.length ? Math.min(...conFecha.map(([m]) => planes[m].meses)) : null, menosInteres = conFecha.length ? Math.min(...conFecha.map(([m]) => planes[m].interes)) : null;
  const orden = vivas.slice().sort((a, b) => (plan.fin[a.id] || 1e9) - (plan.fin[b.id] || 1e9));
  const fechaFin = k => MES_C[(new Date().getMonth() + k) % 12] + " " + new Date(new Date().getFullYear(), new Date().getMonth() + k, 1).getFullYear();
  const duracion = k => k == null ? "Sin fecha" : k < 12 ? `${k} ${k === 1 ? "mes" : "meses"}` : `${Math.floor(k / 12)} ${k < 24 ? "año" : "años"}${k % 12 ? ` y ${k % 12} m` : ""}`;
  // Efecto de las deudas en la salud financiera: el índice hoy y el mismo cálculo sin deudas
  const hoyS = saludDe(""), sinS = saludDe("", { sinDeudas: true });
  const pts = hoyS.isf != null && sinS.isf != null ? sinS.isf - hoyS.isf : null;
  const pctF = v => v == null || !Number.isFinite(v) ? "—" : Math.round(v * 100) + " %";
  const efecto = !lista.length ? "" : hoja(`<h3 style="margin:0 0 4px">Lo que tus deudas le hacen a tu salud financiera</h3>
    ${hoyS.isf == null ? `<p class="suave" style="margin:0">Anota tus ingresos del mes en Hoy y aquí verás cuántos puntos te quitan tus deudas.</p>` : `
    <p class="suave" style="margin:0 0 12px">${pts > 0 ? `Hoy te quitan <b>${pts} ${pts === 1 ? "punto" : "puntos"}</b> del Índice de Salud Financiera. Cada deuda que cierras te los va devolviendo.` : "Tus deudas casi no pesan en tu salud financiera. Sigue así."}</p>
    <div class="isf-par">${medidorIsf(hoyS.isf, "Hoy, con tus deudas", hoyS.nivel?.[2] || "medio")}<span class="isf-flecha" aria-hidden="true">${ic("derecha")}</span>${medidorIsf(sinS.isf, `Libre de deudas${plan.meses ? ` · ${fechaFin(plan.meses)}` : ""}`, "ok")}</div>
    ${saludBarrasDeudas(hoyS, sinS)}`}`);
  return cab(av(ic("deuda"), "var(--ok)"), "Salir de deudas", "Ascenso financiero · tu plan para quedar libre", ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], ["Salir de deudas", ""]]) +
    (lista.length ? heroDeudas(lista, plan, base, fechaFin, duracion) : "") +
    efecto +
    hoja(`<h3 style="margin:0 0 4px">Elige tu método</h3><p class="suave" style="margin:0 0 12px">Del libro Cargas financieras: paga el mínimo en todas y pon todo lo extra en una sola. Cuando la terminas, su cuota pasa a la siguiente.</p>
      ${campo("¿Cuánto más puedes pagar cada mes, además de los mínimos?", `<input type="text" inputmode="decimal" value="${d.extra ? esc(numAsc(d.extra)) : ""}" placeholder="${plata(0)}" data-acc-change="deudaExtra">`)}
      <div class="metodos-deuda" role="radiogroup" aria-label="Método para salir de deudas">${METODOS_DEUDA.map(([m, nombre, idea]) => { const p = planes[m], sel = d.metodo === m;
        const sellos = vivas.length && p.meses ? [p.meses === masRapido ? "Más rápido" : "", Math.abs(p.interes - menosInteres) < 1 ? "Menos intereses" : ""].filter(Boolean) : [];
        return `<button type="button" role="radio" aria-checked="${sel}" class="metodo-deuda" data-acc="deudaMetodo" data-arg="${m}">
          <span class="md-cab"><b>${nombre}</b>${sel ? ic("check") : ""}</span><span class="md-idea">${idea}</span>
          ${vivas.length ? `<span class="md-res">${p.meses ? `<b>${duracion(p.meses)}</b> · ${plata(Math.round(p.interes))} en intereses` : "La deuda no baja"}</span>` : ""}
          ${sellos.length ? `<span class="md-sellos">${sellos.map(t => `<i>${t}</i>`).join("")}</span>` : ""}</button>`; }).join("")}</div>
      ${vivas.length ? `<div class="plan-deudas">${plan.meses ? `<p><b>Quedas libre en ${mesesDespues(plan.meses)}</b> y pagas cerca de ${plata(Math.round(plan.interes))} en intereses.</p>
          ${base.meses == null || base.meses > plan.meses ? `<p class="suave">Pagando solo los mínimos ${base.meses ? `tardarías ${duracion(base.meses)} y pagarías ${plata(Math.round(base.interes))}` : "la deuda no se acabaría"}: con tu método ${base.meses ? `ahorras <b>${plata(Math.round(base.interes - plan.interes))}</b> y <b>${duracion(base.meses - plan.meses)}</b>` : "sí sales"}.</p>` : ""}`
        : `<p class="neg"><b>Con estos pagos la deuda no baja:</b> los intereses son mayores que los mínimos. Sube el pago extra o renegocia la tasa.</p>`}</div>
        ${plan.meses ? graficaDeudasApilada(plan, base, vivas) : ""}` : ""}`) +
    (window.deudaSimHtml?.(lista, d, planes, base, fechaFin, duracion) || "") +
    (vivas.length && plan.meses ? aplicarMetodo(d, plan, vivas, fechaFin) : "") +
    hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Tus deudas</h3>${d.metodo === "propio" ? `<span class="suave" style="font-size:13px">Ordénalas con las flechas</span>` : ""}</div>
      ${lista.length ? `<div class="deudas-tarjetas">${lista.map((x, k) => { const i = orden.indexOf(x), fin = plan.fin[x.id], ancho = plan.meses && fin ? fin / plan.meses * 100 : 0;
          // Impacto: esta deuda pagando solo su mínimo frente a lo que le toca con tu método
          const sola = x.actual > 0 ? planDeudas([x], "minimos", 0) : null, pagoMes = plan.pago1?.[x.id] || 0, extraMes = Math.max(0, pagoMes - (Number(x.minimo) || 0));
          const ahorroInt = sola && fin ? Math.max(0, sola.interes - (plan.intDe?.[x.id] || 0)) : 0, mesesAntes = sola && fin && sola.meses != null ? sola.meses - fin : 0;
          const impacto = !sola || !fin ? "" : sola.meses == null ? `Con solo su mínimo nunca la terminarías: con tu plan sí.`
            : mesesAntes > 0 ? `<b>${duracion(mesesAntes)} antes</b> y <b>${plata(Math.round(ahorroInt))}</b> menos en intereses que pagando solo su mínimo.` : `Pagando su mínimo termina en ${duracion(sola.meses)}.`;
          return `<article class="deuda-t${x.actual <= 0 ? " pagada" : ""}">
            <header>${i >= 0 ? `<span class="orden dc" style="--dc:${colorDeuda(x.id)}">${i + 1}</span>` : `<span class="orden ok">${ic("check")}</span>`}<div class="dt-nombre"><input class="dt-nombre-in" value="${esc(x.nombre)}" maxlength="60" data-acc-change="pasivoCampo" data-arg="${x.id}|nombre" aria-label="Nombre de la deuda" title="Toca para cambiar el nombre">
                <span class="dt-sub"><select data-acc-change="pasivoCampo" data-arg="${x.id}|tipo" aria-label="Tipo de deuda"><option value="mala" ${x.tipo !== "buena" ? "selected" : ""}>Mala · solo cuesta</option><option value="buena" ${x.tipo === "buena" ? "selected" : ""}>Buena · produce</option></select>${x.nPagos ? `<small>${x.nPagos} ${x.nPagos === 1 ? "pago anotado" : "pagos anotados"}</small>` : ""}${window.chipDeuda ? chipDeuda(x) : ""}</span></div>
              <div class="dt-saldo"><span>Debes hoy</span><b>${plata(x.actual)}</b></div></header>
            <div class="barra-deuda" title="Pagado ${plata(x.pagado)}" style="--dc:${colorDeuda(x.id)}"><i style="width:${x.saldo ? Math.min(100, x.pagado / x.saldo * 100) : 100}%"></i></div>
            ${x.actual > 0 ? `<div class="dt-plan"><div><span>Pagas al mes</span><b>${plata(Math.round(pagoMes))}</b>${extraMes > 0.5 ? `<small>mínimo ${plata(Number(x.minimo) || 0)} + ${plata(Math.round(extraMes))} extra</small>` : `<small>${x.cuotaAuto ? "su cuota (de tus pagos anotados)" : "su mínimo"}</small>`}</div>
              <div><span>La eliminas en</span><b>${fin ? fechaFin(fin) : "Sin fecha"}</b>${fin ? `<span class="linea-tiempo"><i style="width:${Math.max(4, ancho)}%"></i></span>` : ""}</div></div>
              ${impacto ? `<p class="dt-impacto">${ic("grafica")}<span>${impacto}</span></p>` : ""}` : `<p class="dt-impacto">${ic("check")}<span>Pagada. Su cuota ya trabaja para las demás.</span></p>`}
            ${x.avance ? `<div class="dt-cuotas"><div class="dt-cuotas-cab"><b>Cuota ${x.avance.k} de ${x.avance.n}</b><span>${x.avance.faltan ? `faltan ${x.avance.faltan} · terminas en ${x.avance.fin}` : "¡todas pagadas!"}</span></div>
              <span class="linea-tiempo"><i style="width:${Math.max(3, x.avance.k / x.avance.n * 100)}%"></i></span>
              ${x.minimo ? `<p>Has pagado <b>${plata(Math.round(x.avance.pagadoTotal))}</b>: ${plata(Math.round(x.avance.capital))} a capital y ${plata(Math.round(x.avance.intereses))} a intereses. Debes <b>${plata(x.actual)}</b>.${x.avance.estimado ? ` <small>Prestado estimado: ${plata(Math.round(x.avance.prestado))} (con la cuota, la tasa y el plazo).</small>` : ""}</p>` : `<p class="suave">Escribe la cuota para ver cuánto va a capital y cuánto a intereses.</p>`}</div>`
              : x.actual > 0 ? `<p class="suave dt-sin-cuotas">Escribe cuántas cuotas tiene el crédito y cuántas llevas para ver cuántas te faltan y cuánto has pagado a capital e intereses.</p>` : ""}
            ${window.deudaMasHtml?.(x) || ""}
            <div class="dt-campos"><label><span>Debes hoy</span><input class="num" inputmode="decimal" value="${esc(numAsc(x.actual))}" data-acc-change="pasivoCampo" data-arg="${x.id}|valor" aria-label="Lo que debes hoy de ${esc(x.nombre)}" style="width:130px"></label><label><span>Interés anual</span><span class="dt-input"><input class="num" inputmode="decimal" value="${esc(numAsc(Number(x.tasa) || 0))}" data-acc-change="deudaCampo" data-arg="${x.id}|tasa" aria-label="Interés anual de ${esc(x.nombre)}"> %</span></label>
              <label><span>Pago mínimo</span><input class="num" inputmode="decimal" value="${x.minimoPropio ? esc(numAsc(x.minimoPropio)) : ""}" placeholder="${x.cuotaAuto ? esc(numAsc(x.minimo)) : "0"}" data-acc-change="deudaCampo" data-arg="${x.id}|minimo" aria-label="Pago mínimo de ${esc(x.nombre)}"></label>
              <label><span>N.º de cuotas</span><input class="num" inputmode="numeric" value="${x.cuotas ? esc(String(x.cuotas)) : ""}" placeholder="—" data-acc-change="deudaCampo" data-arg="${x.id}|cuotas" aria-label="Número de cuotas del crédito ${esc(x.nombre)}"></label>
              <label><span>Pagadas hoy</span><input class="num" inputmode="numeric" value="${x.avance ? esc(String(x.avance.k)) : x.pagadas ? esc(String(x.pagadas)) : ""}" placeholder="—" data-acc-change="deudaCampo" data-arg="${x.id}|pagadas" aria-label="Cuotas pagadas hasta hoy de ${esc(x.nombre)}"></label>
              <label><span>Monto prestado</span><input class="num" inputmode="decimal" value="${x.prestado ? esc(numAsc(x.prestado)) : ""}" placeholder="opcional" data-acc-change="deudaCampo" data-arg="${x.id}|prestado" aria-label="Monto prestado de ${esc(x.nombre)}"></label>
              <div class="dt-acciones">${d.metodo === "propio" ? `<button class="rb" data-acc="deudaMover" data-arg="${x.id}|-1" ${k ? "" : "disabled"} aria-label="Subir ${esc(x.nombre)}">${ic("arriba")}</button><button class="rb" data-acc="deudaMover" data-arg="${x.id}|1" ${k < lista.length - 1 ? "" : "disabled"} aria-label="Bajar ${esc(x.nombre)}">${ic("abajo")}</button>` : ""}<button class="rb" data-acc="deudaQuitar" data-arg="${x.id}" aria-label="Quitar ${esc(x.nombre)}">${ic("borrar")}</button>${x.actual > 0 ? `<button class="btn lleno" data-acc="deudaPagar" data-arg="${x.id}">Pagar</button>` : ""}</div></div>
          </article>`; }).join("")}</div>` : `<p class="suave">Anota cada deuda con lo que debes hoy, su interés anual y su pago mínimo. El plan se arma solo.</p>`}
      <form class="asc-nuevo" data-form="deudaNueva" style="margin-top:14px"><div class="asc-fila-nueva deuda-nueva">
        <label class="campo"><span>Deuda</span><input name="texto" maxlength="60" placeholder="Tarjeta de crédito" required></label>
        <label class="campo"><span>Debes hoy</span><input name="saldo" inputmode="decimal" placeholder="${plata(1000000)}" required></label>
        <label class="campo"><span>Interés anual % (E.A.)</span><input name="tasa" inputmode="decimal" placeholder="28"></label>
        <label class="campo"><span>Pago mínimo</span><input name="minimo" inputmode="decimal" placeholder="${plata(80000)}"></label>
        <label class="campo"><span>Tipo</span><select name="tipo"><option value="mala">Mala · solo cuesta</option><option value="buena">Buena · produce (negocio, estudio, vivienda)</option></select></label>
        <button class="btn lleno" type="submit">Agregar</button></div></form>`) +
    (lista.length ? pagosDeudasHoja(lista) : "") +
    `<p class="suave" style="font-size:13px">Cada pago se anota en el libro de cuentas de hoy como gasto en "Pago de deudas" y baja el saldo. Lee más en la guía <button class="enlace" data-acc="aprendeFinanzas">Cargas financieras</button>.</p>`, "max-width:980px");
};

/* ---------- Tus pagos de deudas: identificar a qué deuda va cada cuota anotada en el libro ---------- */
const normPago = t => String(t || "").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/\s+/g, " ").trim();
/** Los pagos agrupados: un fijo (todos sus meses) o un mismo concepto. Solo los de la categoría «Pago de deudas»
 *  o los que ya nombran una deuda. */
function gruposPagos() {
  const g = new Map();
  pagosDeDeudas().forEach(([f, x]) => {
    if (x.c !== "deudas" && !x.d) return;
    const k = x.fx ? "fx:" + x.fx : "n:" + normPago(x.n);
    const e = g.get(k) || { k, nombre: x.n || "Pago de deudas", n: 0, ultimo: 0, fecha: "", ds: new Set(), fijo: !!x.fx };
    e.n++; if (f >= e.fecha) { e.fecha = f; e.ultimo = Number(x.m) || 0; } e.ds.add(x.d || ""); g.set(k, e);
  });
  return [...g.values()].sort((a, b) => b.fecha.localeCompare(a.fecha));
}
/** La deuda que más se parece al concepto (solo si hay una sola que coincide). */
function deudaSugerida(nombre, lista) {
  const comunes = new Set(["libranza", "credito", "tarjeta", "banco", "pago", "cuota", "prestamo", "de", "del", "la", "el", "tc", "sa", "s.a."]);
  const pal = t => normPago(t).split(/[^a-z0-9]+/).filter(w => w.length > 2 && !comunes.has(w));
  const n = new Set(pal(nombre)), c = lista.filter(x => pal(x.nombre).some(w => n.has(w)));
  return c.length === 1 ? c[0].id : "";
}
function pagosDeudasHoja(lista) {
  const gs = gruposPagos(); if (!gs.length) return "";
  const sin = gs.filter(e => e.ds.has("")).length;
  return hoja(`<h3 style="margin:0 0 4px">Tus pagos de deudas</h3>
    <p class="suave" style="margin:0 0 10px">Las cuotas que anotas en el libro (categoría «Pago de deudas»). Dile a cada una qué deuda paga: así su cuota entra al plan y los pagos de ahora en adelante bajan lo que debes.${sin ? ` <b>${sin} ${sin === 1 ? "sin identificar" : "sin identificar"}.</b>` : ""}</p>
    <div class="asc-tabla"><table class="pagos-deudas"><thead><tr><th>Concepto</th><th class="num">Pagos</th><th class="num">Último</th><th>¿Qué deuda paga?</th></tr></thead><tbody>
      ${gs.map(e => { const actual = e.ds.size === 1 ? [...e.ds][0] : "", sug = actual ? "" : deudaSugerida(e.nombre, lista);
        return `<tr class="${actual ? "" : "sin-deuda"}"><th scope="row">${esc(e.nombre)}${e.fijo ? ` <span class="pildora">Cada mes</span>` : ""}</th><td class="num">${e.n}</td><td class="num">${plata(e.ultimo)}</td>
          <td><select data-acc-change="deudaVincular" data-arg="${esc(e.k)}" aria-label="Deuda que paga ${esc(e.nombre)}"><option value="">${e.ds.size > 1 ? "Varias…" : "Sin identificar"}</option>${lista.map(x => `<option value="${x.id}" ${actual === x.id ? "selected" : ""}>${esc(x.nombre)}${sug === x.id ? " (sugerida)" : ""}</option>`).join("")}</select></td></tr>`; }).join("")}
    </tbody></table></div>`);
}
/** Asigna una deuda a todos los pagos de un grupo (y al fijo, para los meses que vienen). */
function vincularPagos(k, idDeuda) {
  const d = deudasDatos(), deuda = d.lista.find(x => x.id === idDeuda);
  if (deuda && !deuda.desde) { fijarSaldo(deuda); guardarDeudas(d); }      // lo que debe hoy queda como punto de partida
  let n = 0;
  if (k.startsWith("fx:")) {
    const fx = k.slice(3), l = fijosDatos(), fijo = l.find(x => x.id === fx);
    if (fijo) { if (idDeuda) fijo.d = idDeuda; else delete fijo.d; guardarFijos(l); }
  }
  diasConMovs(true).forEach(f => {
    const xs = movsGuardados(f); let cambio = false;
    xs.forEach(x => { const es = k.startsWith("fx:") ? x.fx === k.slice(3) : (x.c === "deudas" || x.d) && "n:" + normPago(x.n) === k;
      if (es) { if (idDeuda) x.d = idDeuda; else delete x.d; cambio = true; n++; } });
    if (cambio) guardarMovs(f, xs);
  });
  return n;
}

/* ---------- Acciones ---------- */
Object.assign(ACC, {
  deudaVincular(el, k) {
    const id = el.value, nombre = deudasDatos().lista.find(x => x.id === id)?.nombre;
    vincularPagos(k, id);
    const c = id ? cuotaVinculada(id) : 0;
    toast(id ? `Estos pagos van a ${nombre}${c ? `: su cuota al mes queda en ${plata(c)}` : ""}` : "Pagos sin deuda asignada");
    pintarDetalle();
  },
  deudaMetodo(_, m) { const d = deudasDatos(); d.metodo = m; guardarDeudas(d); },
  deudasCal(el) { setTimeout(() => { estado.deudasCal = el.closest("details")?.open; }, 0); },
  deudasTodo() { estado.deudasTodo = !estado.deudasTodo; estado.deudasCal = true; pintarDetalle(); },
  deudaMover(_, arg) { const [id, s] = arg.split("|"), d = deudasDatos(), k = d.lista.findIndex(y => y.id === id), j = k + Number(s);
    if (k < 0 || j < 0 || j >= d.lista.length) return; [d.lista[k], d.lista[j]] = [d.lista[j], d.lista[k]]; guardarDeudas(d); },
  deudaExtra(el) { const d = deudasDatos(); d.extra = Math.abs(montoFin(el.value)); guardarDeudas(d); },
  deudaCampo(el, arg) { const [id, k] = arg.split("|"), d = deudasDatos(), x = d.lista.find(y => y.id === id); if (!x) return;
    if (k === "producto") x[k] = el.value === "tarjeta" ? "tarjeta" : "cuota";
    else if (k === "corte" || k === "pagoDia") { const v = Math.round(Math.abs(montoFin(el.value))); if (v >= 1 && v <= 31) x[k] = v; else delete x[k]; }
    else x[k] = k === "cuotas" || k === "pagadas" ? Math.round(Math.abs(montoFin(el.value))) : Math.abs(montoFin(el.value));
    if (k === "pagadas") { x.pagadasF = iso(hoyFecha()); x.pagadasT = nuevoId(); }      // las de hoy en adelante se suman solas con los pagos anotados
    guardarDeudas(d); },
  deudaQuitar(_, id) { const d = deudasDatos(), x = d.lista.find(y => y.id === id); if (!x) return; d.lista = d.lista.filter(y => y.id !== id); guardarDeudas(d);
    toast(`${x.nombre} quitada`, { accion: "Deshacer", alHacer: () => { const e = deudasDatos(); e.lista.push(x); guardarDeudas(e); } }); },
  /** Pagar una deuda con las opciones de los bancos: la cuota (o pago mínimo), el pago total, un abono
   *  extraordinario a capital que reduce el plazo o la cuota, u otro valor. */
  deudaPagar(_, id) {
    const x = deudasHoy().find(y => y.id === id); if (!x) return;
    const r = tasaMes(x.tasa), interes = Math.round(x.actual * r), c = Number(x.minimo) || 0;
    const nResto = (B, cuota) => !cuota ? null : r ? (cuota <= B * r ? null : Math.ceil(-Math.log(1 - B * r / cuota) / Math.log(1 + r))) : Math.ceil(B / cuota);
    const cuotaPara = (B, n) => !n ? null : r ? B * r / (1 - Math.pow(1 + r, -n)) : B / n;
    // Las cuotas que faltan según el saldo, la cuota y la tasa (así el antes y el después se comparan igual)
    const restan = nResto(x.actual, c) ?? (x.avance ? x.avance.faltan : null);
    const opciones = [
      ["cuota", c ? "Cuota del mes o pago mínimo" : "Pago del mes", c ? `${plata(c)}${r ? ` · unos ${plata(interes)} van a intereses` : ""}` : "Escribe el valor"],
      ["abono-plazo", "Abono a capital · reducir el plazo", "Pagas la misma cuota y terminas antes"],
      ["abono-cuota", "Abono a capital · reducir la cuota", "Terminas en la misma fecha con una cuota menor"],
      ["total", "Pago total", `Cancelas la deuda: ${plata(x.actual)}`],
    ];
    const v = ventanaCuenta(`<h3 style="margin-top:0">Pagar ${esc(x.nombre)}</h3><p class="suave" style="margin-top:0">Debes hoy ${plata(x.actual)}${c ? ` · cuota ${plata(c)}` : ""}${restan ? ` · con esta cuota te faltan unas ${restan} ${restan === 1 ? "cuota" : "cuotas"}` : ""}. El pago se anota en tu libro de cuentas de hoy.</p>
      <form class="form" id="pagoDeuda"><div class="pago-opciones" role="radiogroup" aria-label="Tipo de pago">${opciones.map(([k, t, d], i) => `<label class="pago-op"><input type="radio" name="tipo" value="${k}" ${i === 0 ? "checked" : ""}><span><b>${t}</b><small>${d}</small></span></label>`).join("")}</div>
      ${campo("Monto del pago", `<input name="monto" inputmode="decimal" value="${esc(numAsc(Math.min(x.actual, c || x.actual)))}" required>`)}
      <p class="pago-efecto suave"></p>
      ${r ? "" : `<p class="suave" style="font-size:12.5px">Escribe el interés anual de esta deuda para ver cuánto va a capital y cuánto a intereses.</p>`}
      <div class="botones"><button class="btn" type="button" data-cerrar>Cancelar</button><button class="btn lleno" type="submit">Pagar</button></div></form>`, v => {
      const form = v.querySelector("#pagoDeuda"), monto = form.querySelector('[name="monto"]'), efecto = v.querySelector(".pago-efecto");
      const tipo = () => form.querySelector('[name="tipo"]:checked').value;
      const calcular = () => {
        const t = tipo(), m = Math.min(x.actual + interes, Math.abs(montoFin(monto.value)));
        const abono = t.startsWith("abono") || t === "total", cap = Math.min(x.actual, abono ? m : Math.max(0, m - interes)), B = x.actual - cap;
        let txt = "", cambios = {};
        if (!m) txt = "";
        else if (B <= 0.5) txt = `<b>Con este pago la deuda queda en $0.</b>`;
        else if (t === "abono-plazo") { const n2 = nResto(B, c); txt = n2 != null && restan ? `Debes ${plata(B)}. Con la misma cuota terminas <b>${Math.max(0, restan - n2)} ${restan - n2 === 1 ? "cuota" : "cuotas"} antes</b>: te quedan ${n2}.` : `Debes ${plata(B)}. Todo el abono va a capital.`; cambios = { plazo: n2 }; }
        else if (t === "abono-cuota") { const c2 = cuotaPara(B, restan); txt = c2 ? `Debes ${plata(B)}. Tu cuota baja de ${plata(c)} a <b>${plata(Math.round(c2))}</b> y terminas en la misma fecha.` : `Debes ${plata(B)}. Escribe la cuota y el número de cuotas para calcular la nueva cuota.`; cambios = { cuota: c2 }; }
        else txt = `${r ? `De este pago, unos ${plata(Math.min(m, interes))} van a intereses y ${plata(cap)} a capital. ` : ""}Quedas debiendo ${plata(B)}.`;
        efecto.innerHTML = txt; return { t, m, cap, B, cambios };
      };
      form.querySelectorAll('[name="tipo"]').forEach(i => i.onchange = () => {
        const t = tipo(); if (t === "total") monto.value = numAsc(x.actual); else if (t === "cuota") monto.value = numAsc(Math.min(x.actual, c || x.actual)); else { monto.value = ""; monto.focus(); }
        calcular();
      });
      monto.oninput = calcular; calcular();
      v.querySelector("[data-cerrar]").onclick = () => v.remove();
      form.onsubmit = e => {
        e.preventDefault(); const { t, m, cap, B, cambios } = calcular(); if (!m) return;
        const f = iso(hoyFecha()), ab = t === "abono-plazo" ? "plazo" : t === "abono-cuota" ? "cuota" : t === "total" ? "total" : "";
        const nombre = (t.startsWith("abono") ? "Abono a capital " : "Pago ") + x.nombre;
        guardarMovs(f, [...movsGuardados(f), { id: "m" + nuevoId(), t: "gas", m, c: "deudas", n: nombre, d: x.id, cap: Math.round(cap), ...(ab ? { ab } : {}) }]);
        // Lo que cambia en el crédito: la cuota nueva o el número de cuotas
        const d = deudasDatos(), dx = d.lista.find(y => y.id === id);
        if (dx && t === "abono-cuota" && cambios.cuota) dx.minimo = Math.round(cambios.cuota);
        if (dx && t === "abono-plazo" && cambios.plazo != null && x.avance && restan) dx.cuotas = Math.max(x.avance.k, x.avance.n - (restan - cambios.plazo));
        if (dx && (t === "abono-cuota" || t === "abono-plazo")) guardarDeudas(d);
        v.remove(); toast(B <= 0.5 ? `¡${x.nombre} quedó pagada!` : t === "abono-cuota" && cambios.cuota ? `Abono anotado: tu cuota nueva es ${plata(Math.round(cambios.cuota))}` : t === "abono-plazo" && cambios.plazo != null ? `Abono anotado: te quedan ${cambios.plazo} cuotas` : `Pago de ${plata(m)} anotado`);
      };
    });
  },
  ascVisibilidad(_, v) { responder(ASC.WB, "fin#visibilidad", v === "publica" ? "publica" : ""); toast(v === "publica" ? "Podrás compartir tu avance, sin montos" : "Tus finanzas son privadas"); },
  ascOcultar(el) { responder(ASC.WB, "fin#ocultar", el.checked ? "1" : ""); },
  ascQuitarPin() { if (finBloqueado()) return; if (window.FINC?.activo()) { toast("Primero quita el cifrado de extremo a extremo"); return; } responder(ASC.WB, "fin#bloqueo", ""); responder(ASC.WB, "fin#pin", ""); toast("Bloqueo quitado"); },
  ascCierre(_, m) { responder(ASC.WB, "fin#cierre", String(m)); estado.ascAbierto = Date.now(); toast(`Se cerrará tras ${m} ${m === "1" ? "minuto" : "minutos"} sin uso`); },
  async ascPasskeyCrear() {
    try { await crearPasskey(); toast("Listo: abre tus finanzas con tu huella o rostro"); pintarDetalle(); }
    catch (e) { if (e?.name !== "NotAllowedError") toast("Este aparato no permitió crear la llave. Sigue usando tu PIN."); }
  },
  ascPasskeyQuitar() { try { localStorage.removeItem("suroute-fin-passkey"); } catch {} toast("Huella quitada en este aparato"); pintarDetalle(); },
  async ascPasskey() {
    try {
      await usarPasskey(); guardarIntentos({});
      let abierta = true; try { abierta = await (window.finAbrirConAparato?.() ?? true); } catch { abierta = false; }
      if (!abierta) { toast("Esta vez escribe tu PIN: este aparato aún no guarda tu llave"); return; }
      estado.ascAbierto = Date.now(); pintarLista(); pintarDetalle();
    }
    catch (e) { if (e?.name !== "NotAllowedError") toast("No se pudo usar la huella. Escribe tu PIN."); }
  },
  ascPonerPin() {
    const v = ventanaCuenta(`<h3 style="margin-top:0">Crea tu PIN</h3><p class="suave">De 4 a 6 números. Lo pedirá este módulo en la web; en la app se abre con tu huella o rostro.</p>
      <form class="form" id="nuevoPin">${campo("PIN", `<input name="a" type="password" inputmode="numeric" pattern="[0-9]{4,6}" maxlength="6" required autocomplete="new-password">`)}${campo("Repite el PIN", `<input name="b" type="password" inputmode="numeric" pattern="[0-9]{4,6}" maxlength="6" required autocomplete="new-password">`)}
      <div class="botones"><button class="btn" type="button" data-cerrar>Cancelar</button><button class="btn lleno" type="submit">Activar</button></div></form>`, v => {
      v.querySelector("[data-cerrar]").onclick = () => v.remove();
      v.querySelector("#nuevoPin").onsubmit = async e => {
        e.preventDefault(); const d = new FormData(e.target), a = String(d.get("a")), b = String(d.get("b"));
        if (a !== b) { toast("Los PIN no coinciden"); return; }
        const sal = [...crypto.getRandomValues(new Uint8Array(12))].map(x => x.toString(16).padStart(2, "0")).join("");
        responder(ASC.WB, "fin#pin", sal + "." + await hashPin(a, sal) + "." + a.length); responder(ASC.WB, "fin#bloqueo", "1");
        estado.ascAbierto = Date.now(); v.remove(); toast("Bloqueo activado");
      };
    });
  },
  ascCompartir(_, pref) {
    const r = saludDe(pref || ""), dd = deudasHoy(), d = deudasDatos(), plan = planDeudas(dd, d.metodo, d.extra);
    const lineas = [r.isf != null ? `Mi Índice de Salud Financiera${pref ? " en " + pref.slice(0, 4) : ""}: ${r.isf} % (${r.nivel[0]}).` : "",
      ...r.ind.filter(x => /flujo neto|Ahorro \+ inversión|Fondo de emergencia|libertad/.test(x.nombre)).map(x => `${x.nombre}: ${x.valor}`),
      dd.length ? (dd.every(x => x.actual <= 0) ? "¡Salí de todas mis deudas!" : plan.meses ? `Saldré de mis deudas en ${plan.meses} meses con el método ${d.metodo === "bola" ? "bola de nieve" : "avalancha"}.` : "") : ""].filter(Boolean);
    estado.borradorPost = lineas.join("\n") + "\n#AscensoFinanciero"; ir("comunidad", "publicar");
  },
  ascCrearCat(_, t) {
    const tipo = ASC.CAT[t] ? t : "gas";
    const v = ventanaCuenta(`<h3 style="margin-top:0">Nuevo bolsillo</h3><form class="form" id="nuevaCat">
      ${campo("Bolso", `<select name="t">${ASC.TIPOS.map(([k, , u]) => `<option value="${k}" ${k === tipo ? "selected" : ""}>${u}</option>`).join("")}</select>`)}
      ${campo("Nombre", `<input name="n" maxlength="40" required placeholder="Mascotas, Gimnasio, Regalos…">`)}
      <div class="campo" data-solo-gasto><span>Mochila</span><select name="mo"><option value="verde">Verde · lo esencial</option><option value="amarilla" selected>Amarilla · gastos variables</option></select></div>
      <div class="botones"><button class="btn" type="button" data-cerrar>Cancelar</button><button class="btn lleno" type="submit">Crear</button></div></form>`, v => {
      const sel = v.querySelector("[name=t]"), mo = v.querySelector("[data-solo-gasto]"); const ver = () => { mo.hidden = sel.value !== "gas"; }; sel.onchange = ver; ver();
      v.querySelector("[data-cerrar]").onclick = () => v.remove();
      v.querySelector("#nuevaCat").onsubmit = e => {
        e.preventDefault(); const d = new FormData(e.target), c = crearCategoria(d.get("t"), d.get("n"), d.get("mo"));
        if (!c) return; v.remove(); estado.ascTipo = d.get("t"); estado.ascCatNueva = c; toast(`Bolsillo “${String(d.get("n")).trim()}” creado`);
      };
    });
  },
  ascRecibos(_, arg) {
    const [f, id] = arg.split("|"), x = movsDe(f).find(y => y.id === id);
    // Un fijo del mes pasa a ser movimiento propio de ese mes para poder llevar su recibo
    if (x?.virtual) { const propio = cambiarMov(arg, () => {}); if (propio) return abrirRecibos(`mov:${f}|${propio.id}`); }
    abrirRecibos("mov:" + arg);
  },
});
window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  async ascPin(form, datos, texto) {
    const [sal, h] = respuesta("fin#pin").split(".");
    if (finEspera()) { pintarDetalle(); return; }
    if (await hashPin(texto, sal) === h) {
      guardarIntentos({});
      if (!largoPin()) responder(ASC.WB, "fin#pin", `${sal}.${h}.${texto.length}`);   // un PIN viejo aprende su largo
      let abierta = true; try { abierta = await (window.finAbrirConPin?.(texto) ?? true); } catch { abierta = false; }
      if (!abierta) { estado.finPinPendiente = texto; estado.finPideCodigo = true; pintarDetalle(); return; }
      estado.ascAbierto = Date.now(); pintarLista(); pintarDetalle(); return;
    }
    const o = finIntentos(); o.n = (o.n || 0) + 1;
    if (o.n >= 5) { const seg = FIN_ESPERAS[Math.min(o.nivel || 0, FIN_ESPERAS.length - 1)]; o.hasta = Date.now() + seg * 1000; o.nivel = (o.nivel || 0) + 1; o.n = 0; setTimeout(() => pintarDetalle(), seg * 1000 + 100); }
    guardarIntentos(o); toast("PIN incorrecto"); pintarDetalle();
  },
  deudaNueva(form, datos, texto) {
    const saldo = Math.abs(montoFin(datos.get("saldo"))); if (!texto || !saldo) { toast("Escribe el nombre y lo que debes"); return; }
    const d = deudasDatos(); d.lista.push({ id: "d" + nuevoId(), nombre: texto.slice(0, 60), saldo, tasa: Math.abs(montoFin(datos.get("tasa"))), minimo: Math.abs(montoFin(datos.get("minimo"))), tipo: datos.get("tipo") === "buena" ? "buena" : "mala", desde: iso(hoyFecha()), desdeT: nuevoId() });
    guardarDeudas(d); form.reset(); toast("Deuda agregada al plan");
  },
});

/** En el balance: cuánto debes y cuándo quedas libre, con el acceso al plan. */
/** En el Balance general: el nivel de endeudamiento (pasivos ÷ activos) y la carga de cuotas (DTI) con sus medidores. */
function endeudamientoResumen() {
  const r = saludDe(""); if (r.endeuda == null || (!r.activos && !r.pasivos)) return "";
  const xs = r.ind.filter(x => x.nombre === "Índice de endeudamiento" || x.nombre === "Deuda ÷ ingreso (DTI)");
  if (!xs.length) return "";
  return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">${ic("deuda")} Nivel de endeudamiento</h3><button class="btn mini" data-sel="salud">${ic("salud")} Salud financiera</button></div>
    <p class="suave endeuda-linea">Debes <b>${plata(r.pasivos)}</b> y tienes <b>${plata(r.activos)}</b>${r.deudaMes ? ` · cuotas de <b>${plata(r.deudaMes)}</b> al mes` : ""}</p>
    <div class="sal-inds">${xs.map(medidor).join("")}</div>`, "endeuda-hoja");
}
function deudasResumen() {
  const lista = deudasHoy(), d = deudasDatos();
  if (!lista.length) return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Salir de deudas</h3><button class="btn mini lleno" data-sel="deudas">${ic("mas")} Armar mi plan</button></div><p class="suave" style="margin:8px 0 0">Anota tus deudas y elige avalancha o bola de nieve: verás el mes en que quedas libre.</p>`);
  const debe = lista.reduce((a, x) => a + x.actual, 0), plan = planDeudas(lista, d.metodo, d.extra);
  return `<button class="hoja asc-sube" data-sel="deudas"><span>Salir de deudas · ${d.metodo === "bola" ? "bola de nieve" : "avalancha"}</span><b class="${debe > 0 ? "" : "ok"}">${debe > 0 ? `Debes ${plata(debe)}` : "¡Sin deudas!"}</b><small>${debe > 0 ? (plan.meses ? `Quedas libre en ${mesesDespues(plan.meses)}` : "Con estos pagos la deuda no baja: revisa tu plan") : "Todas tus deudas están pagadas"}</small>${ic("der")}</button>`;
}
window.finBloqueado = finBloqueado; window.ocultarFuera = ocultarFuera;

window.saludDe = saludDe;

/* ---------- Análisis financiero completo: un informe para descargar (PDF desde «Imprimir») ----------
 * Junta todo: resumen, Índice de Salud Financiera e indicadores con su meta, estado de cuentas, en qué se va
 * el dinero, activos y pasivos, cada deuda (cuotas, capital e intereses), el plan para salir de deudas y
 * recomendaciones según los indicadores que están por mejorar. Se arma en una página aparte lista para guardar. */
/** Qué hacer con cada indicador que está por mejorar, con TUS cifras y según su estado (no un consejo general). */
function recomienda(x, r) {
  const n = r.nMeses || 1, s = r.s, M = v => plata(Math.round(v / n)), ing = s.ing / n;
  const amar = Object.entries(s.cat).filter(([k]) => k.startsWith("gas:") && (catDe("gas", k.slice(4))?.[2] || "amarilla") === "amarilla").sort((a, b) => b[1] - a[1])[0];
  const verdeTop = Object.entries(s.cat).filter(([k]) => k.startsWith("gas:") && catDe("gas", k.slice(4))?.[2] === "verde").sort((a, b) => b[1] - a[1])[0];
  const nom = k => esc(catDe("gas", k.slice(4))?.[1] || k.slice(4));
  const amarTxt = amar ? `tu mayor gasto variable es ${nom(amar[0])} (${M(amar[1])} al mes)` : "revisa tus gastos variables";
  const libre = ing * (r.flujo ?? 0), falta20 = Math.max(0, 0.2 * ing - libre), construye = (s.aho + s.inv) / n;
  switch (x.nombre) {
    case "Porcentaje de flujo neto": return (r.flujo ?? 0) < 0
      ? `Cada mes salen ${plata(Math.round(-libre))} más de lo que entra. Recorta ese valor primero: ${amarTxt}.`
      : `Te quedan libres ${plata(Math.round(libre))} al mes. Para llegar al 20 % te faltan ${plata(Math.round(falta20))}: ${amarTxt}; un tope ahí es el camino más corto.`;
    case "Índice de liquidez": return (r.liquidez ?? 0) < 1
      ? `Sale más de lo que entra: por cada peso que sale entran ${num2(r.liquidez)}. Antes de ahorrar más, cierra el hueco de ${plata(Math.round(-libre))} al mes; ${amarTxt}.`
      : `Cubres todo lo que sale, pero justo: por cada peso que sale entran ${num2(r.liquidez)}. Un margen de 1,2 serían unos ${plata(Math.round(Math.max(0, ing - ing / 1.2 - libre)))} más libres al mes; ${amarTxt}.`;
    case "Tasa de ahorro": return `Hoy ahorras ${M(s.aho)} al mes. Págate primero: el día que te pagan aparta ${plata(Math.round(ing * 0.1))} (el 10 %) antes de gastar.`;
    case "Ahorro + inversión ÷ ingresos": return `Construyes ${plata(Math.round(construye))} al mes; el 20 % serían ${plata(Math.round(ing * 0.2))}. Sube un punto cada mes (unos ${plata(Math.round(ing * 0.01))}) hasta llegar.`;
    case "Deuda ÷ ingreso (DTI)": return `Tus cuotas se llevan el ${Math.round((r.dti ?? 0) * 100)} % de tu ingreso (${plata(Math.round(r.deudaMes))} al mes). No tomes deudas nuevas y, con tu plan de Salir de deudas, lleva cada cuota que termines a la siguiente.`;
    case "Relación gasto ÷ ingreso": return `Tus gastos son ${M(s.gas)} al mes, el ${Math.round((r.gastoIng ?? 0) * 100)} % de lo que entra. ${verdeTop ? `Tu fijo más grande es ${nom(verdeTop[0])} (${M(verdeTop[1])}): mira si se puede renegociar.` : ""} Y ${amarTxt}.`;
    case "Fondo de emergencia": { const fx = r.fijosMes || 0, f3 = Math.max(0, 3 * fx - (r.fondoReal || 0));
      return `Tu fondo real es ${plata(Math.round(r.fondoReal || 0))}; 3 meses de tus fijos son ${plata(Math.round(3 * fx))}, te faltan ${plata(Math.round(f3))}.`
        + (r.libreCaja > 0 ? ` En tus cuentas tienes ${plata(Math.round(r.libreCaja))} sin destino: si los apartas como fondo (meta «Fondo de emergencia»), cubres ${Math.min(100, Math.round((r.libreCaja + (r.fondoReal || 0)) / (3 * fx || 1) * 100))} % de esa meta hoy mismo.` : ` Con ${plata(Math.round(f3 / 12))} al mes lo completas en un año.`); }
    case "Índice de endeudamiento": return `Debes el ${Number.isFinite(r.endeuda) ? Math.round(r.endeuda * 100) + " %" : "más"} de lo que tienes (${plata(r.pasivos)}). Baja primero las deudas que solo cuestan y no compres a crédito hasta estar por debajo del 50 %.`;
    case "Ingresos pasivos ÷ ingresos": return `Hoy no llega casi nada sin tu tiempo. Un primer paso: que ${plata(Math.round(ing * 0.05))} al mes (el 5 %) llegue de rentas, intereses o un negocio.`;
    case "Índice de libertad financiera": return `Tus ingresos pasivos cubren el ${Math.round((r.libertad ?? 0) * 100)} % de tus gastos. Cada ingreso pasivo nuevo sube este número.`;
    case "Pasivos buenos ÷ pasivos": return `La mayoría de lo que debes es deuda que solo cuesta. Ciérrala primero; las buenas son las que producen (negocio, estudio, vivienda).`;
    case "Patrimonio neto ÷ ingresos anuales": return `Tu patrimonio equivale a ${num2(r.netoIng ?? 0)} años de ingresos. Cada peso que pasa a ahorro, inversión o a bajar deudas lo sube; a tu ritmo construyes ${plata(Math.round(construye))} al mes.`;
    case "Liquidez corriente": return `Lo que tienes a mano cubre ${num2(r.liqCorr ?? 0)} veces lo que debes pagar en 12 meses. Junta efectivo antes de abonar extra a una deuda.`;
    default: return x.ayuda;
  }
}
const num2 = v => (v ?? 0).toLocaleString(ascLocale, { maximumFractionDigits: 2 });
/* Lo que puede llevar el informe: la persona elige desde una sección hasta todas (tarjeta flotante al descargar) */
const SECCIONES_INFORME = [
  ["resumen", "Resumen e índice de salud", "Tu ISF, las cifras clave y lo más importante"],
  ["balance", "Balance general del periodo", "Estado de cuentas y en qué se va tu dinero"],
  ["meses", "Mes a mes", "Ingresos, gastos, ahorro, inversión y saldo de cada mes"],
  ["grafica", "Gráfica del balance general", "Entró, salió y tu saldo acumulado"],
  ["recortes", "¿Dónde recortar?", "Cada categoría de gasto mes a mes frente a tu promedio, cuánto liberas y el año en una franja"],
  ["dias", "Día a día y cada movimiento", "Al elegir meses: el presupuesto, cada día con sus sumas y cada movimiento"],
  ["montana", "Tu montaña financiera", "Los cinco bolsos y cada bolsillo frente a su tope o su meta"],
  ["salud", "Tarjetas de salud financiera", "Cada indicador con su meta, su estado y qué hacer"],
  ["diagnostico", "Análisis de salud financiera", "Rúbrica, etapa del ascenso, diagnóstico y plan de acción con tus cifras"],
  ["patrimonio", "Activos, pasivos y patrimonio", "Lo que tienes, lo que debes y tu patrimonio neto"],
  ["deudas", "Deudas", "Tu plan para salir de deudas, deuda por deuda"],
  ["fijos", "Mis cuentas fijas", "Lo que se repite cada mes"],
  ["negocio", "Mi negocio", "Ventas, utilidad y balance de cada negocio"],
  ["habitos", "Costo de vida y hábitos", "Cuánto cuesta tu vida, cómo dividir tus gastos, en qué gastas de más y un plan de 4 semanas"],
  ["metas", "Metas financieras", "Cuánto llevas y cuánto falta"],
  ["hitos", "Mis hitos", "Lo que lograste y lo que planeas"],
];
/* El informe se lee como un ascenso, en cuatro partes:
 *   1. Dónde estás: el resumen con tu índice, el balance, mes a mes, la gráfica y tu montaña (la foto de hoy).
 *   2. Qué tan sano estás: las tarjetas de cada indicador y enseguida el análisis (rúbrica, etapa y diagnóstico).
 *   3. Lo que tienes y lo que debes: patrimonio, deudas, cuentas fijas y negocio.
 *   4. Hacia dónde vas: costo de vida y hábitos, tu plan de acción con tus compromisos, metas e hitos.
 *   Al final, el anexo (glosario y cómo se calcula) y las firmas.
 * Primero el dato, luego el juicio, después la estructura y al final el plan. */
const PARTES_INFORME = [["Dónde estás", ["resumen", "balance", "meses", "grafica", "recortes", "dias", "montana"]], ["Qué tan sano estás", ["salud", "indicadores", "diagnostico"]],
  ["Lo que tienes y lo que debes", ["patrimonio", "deudas", "fijos", "negocio"]], ["Hacia dónde vas", ["habitos", "plan", "metas", "hitos"]]];
/* Paginación dinámica (también la usan los informes de las apps): un bloque que pide «no partir» pero mide más de
 * media página deja la hoja anterior medio vacía; a esos se les deja partir, y el título de cada capítulo sigue pegado
 * a lo que viene después. Corre al abrir el informe y justo antes de imprimir. */
const paginacionDinamica = `(function(){var A=1040;function ajustar(){document.querySelectorAll("body *").forEach(function(e){var c=getComputedStyle(e);
if((c.breakInside==="avoid"||c.pageBreakInside==="avoid")&&e.getBoundingClientRect().height>A*0.45){e.style.breakInside="auto";e.style.pageBreakInside="auto";}});}
if(document.readyState!=="loading")ajustar();else document.addEventListener("DOMContentLoaded",ajustar);addEventListener("beforeprint",ajustar);})();`;
window.paginacionDinamica = paginacionDinamica;
/** Arma los capítulos en ese orden, con la portadilla de cada parte solo si la parte trae algo. */
function partesInforme(bloque, h2) {
  let n = 0;
  return PARTES_INFORME.map(([t, ks]) => {
    // se arman en orden; la portadilla se pone antes del primer capítulo con contenido
    let html = "", puesta = false;
    ks.forEach(k => { const x = (bloque[k]?.() || "").trim(); if (!x) return;
      if (!puesta) { puesta = true; html += `<div class="parte"><span>Parte ${++n}</span><b>${t}</b></div>`; }
      html += x; });
    return html;
  }).join("");
}
/** El análisis financiero en HTML listo para «Guardar como PDF». opc.pref: "" (últimos 12 meses) o "aaaa-"; opc.sec: las secciones elegidas. */
function informeFinanciero(opc = {}) {
  const oculto = estado.ascOculto; estado.ascOculto = false;
  // opc.meses: los meses que la persona eligió ("aaaa-mm"); todo el informe se calcula solo con ellos
  window.mesesInforme = opc.meses?.length ? [...new Set(opc.meses)].sort() : null;
  try {
    // La versión esencial (unas 8 páginas): lo que se lee y se usa, sin repetir lo mismo en varias secciones
    const esencial = !!opc.esencial, SEC_ESENCIAL = ["resumen", "meses", "recortes", "indicadores", "patrimonio", "deudas", "plan"];
    const pref = opc.pref || "", si = k => esencial ? SEC_ESENCIAL.includes(k) : !opc.sec || opc.sec.includes(k);
    const r = saludDe(pref), dd = deudasDatos(), lista = deudasHoy(), plan = planDeudas(lista, dd.metodo, dd.extra), act = activosDatos();
    const led = sumar(diasConMovs().flatMap(movsDe)).construido, hoyD = hoyFecha(), ymHoy = iso(hoyD).slice(0, 7);
    // Los meses del informe: los últimos 12 con movimientos, o los del año elegido (hasta el mes actual)
    const meses = window.mesesInforme ? window.mesesInforme : pref ? Array.from({ length: 12 }, (_, k) => `${pref}${String(k + 1).padStart(2, "0")}`).filter(m => m <= ymHoy) : (r.mesesLista || []);
    const nomMes = ym => `${MESES[Number(ym.slice(5, 7)) - 1]} ${ym.slice(0, 4)}`;
    const periodo = window.mesesInforme ? (meses.length === 1 ? mayus(nomMes(meses[0])) : meses.length <= 3 ? meses.map(m => mayus(nomMes(m))).join(" · ") : `${meses.length} meses elegidos · ${mayus(nomMes(meses[0]))} – ${nomMes(meses.at(-1))}`) : pref ? `Año ${pref.slice(0, 4)}` : meses.length ? `${mayus(nomMes(meses[0]))} – ${nomMes(meses.at(-1))} · ${meses.length} ${meses.length === 1 ? "mes" : "meses"}` : "Sin movimientos";
    const fecha = hoyD.toLocaleDateString("es", { day: "numeric", month: "long", year: "numeric" });
    const EST = { ok: ["Bien", "#1E7B4A", "#E3F2E9"], medio: ["Atención", "#8A5A00", "#FBEFD8"], bajo: ["Por mejorar", "#B3261E", "#FBE4E2"], na: ["—", "#5A666B", "#EEF1F2"] };
    const pill = e => `<span class="pill" style="color:${EST[e][1]};background:${EST[e][2]}">${EST[e][0]}</span>`;
    const flujo = r.filas.at(-1)[1], egresos = r.s.ing - flujo;
    const nivelColor = r.isf == null ? "#5A666B" : r.isf >= 80 ? "#1E7B4A" : r.isf >= 60 ? "#2E7D52" : r.isf >= 40 ? "#B7791F" : "#B3261E";
    const L = 2 * Math.PI * 52, anillo = `<svg viewBox="0 0 120 120" class="anillo"><circle cx="60" cy="60" r="52" fill="none" stroke="#EEF1F2" stroke-width="12"/>
      <circle cx="60" cy="60" r="52" fill="none" stroke="${nivelColor}" stroke-width="12" stroke-linecap="round" stroke-dasharray="${L * (r.isf || 0) / 100} ${L}" transform="rotate(-90 60 60)"/>
      <text x="60" y="62" text-anchor="middle" class="anillo-n">${r.isf ?? "—"}</text><text x="60" y="82" text-anchor="middle" class="anillo-t">ISF %</text></svg>`;
    const porNombre = Object.fromEntries(r.ind.map(x => [x.nombre, x]));
    const buenos = r.ind.filter(x => x.estado === "ok"), malos = r.ind.filter(x => x.estado === "bajo" || x.estado === "medio").sort((a, b) => (a.estado === "bajo" ? 0 : 1) - (b.estado === "bajo" ? 0 : 1));
    const vivas = lista.filter(x => x.actual > 0);
    const claves = [
      buenos.length ? `<b>Fortaleza:</b> ${buenos.slice(0, 2).map(x => `${x.nombre.toLowerCase()} (${x.valor})`).join(" y ")}.` : "",
      malos.length ? `<b>Prioridad:</b> ${malos[0].nombre.toLowerCase()} (${malos[0].valor}, meta ${malos[0].metaTxt || "—"}).` : "<b>Todo en meta:</b> sigue así y sube tu inversión.",
      vivas.length ? (plan.meses ? `<b>Deudas:</b> debes ${plata(r.pasivos)}; con tu plan quedas libre en ${mesesDespues(plan.meses)}.` : `<b>Deudas:</b> con los pagos actuales la deuda no baja.`) : "<b>Deudas:</b> no tienes deudas activas.",
    ].filter(Boolean);
    // Mes a mes: ingresos y egresos (barras), lo que quedó libre y el saldo acumulado (línea)
    let saldo = meses.length ? sumar(diasConMovs().filter(f => f < meses[0]).flatMap(movsDe)).disp : 0;
    const mm = meses.map(ym => { const t = totalesDe(ym + "-"); saldo += t.disp; return { ym, ing: t.ing, gas: t.gas, aho: t.aho, inv: t.inv, gen: t.gen || 0, egr: t.gas + t.aho + t.inv + (t.gen || 0), disp: t.disp, saldo }; });
    // Gráfica del balance: barras de lo que entró y salió (escala de la izquierda) y el saldo acumulado (línea, su propia franja abajo)
    const corto = v => { const a = Math.abs(v), n = (x, d) => x.toLocaleString("es", { maximumFractionDigits: d }); return (v < 0 ? "−" : "") + (a >= 1e6 ? n(a / 1e6, 1) + " M" : a >= 1e3 ? n(a / 1e3, 0) + " k" : n(a, 0)); };
    const tope = Math.max(1, ...mm.map(x => Math.max(x.ing, x.egr))), W = 680, H = 150, T = 30, bw = Math.min(20, (W - 60) / Math.max(1, mm.length) / 2.6), colX = i => 40 + (i + .5) * (W - 60) / mm.length;
    const sLo = Math.min(0, ...mm.map(x => x.saldo)), sHi = Math.max(1, ...mm.map(x => x.saldo)), SH = 70, sy = v => T + H + 40 + (sHi - v) / (sHi - sLo || 1) * SH;
    const barras = mm.length ? `<svg viewBox="0 0 ${W} ${T + H + 40 + SH + 26}" class="graf">${[0, .5, 1].map(f => `<line x1="40" x2="${W - 20}" y1="${T + (1 - f) * H}" y2="${T + (1 - f) * H}" stroke="#EEF1F2"/><text x="34" y="${T + (1 - f) * H + 4}" text-anchor="end" class="eje">${corto(tope * f)}</text>`).join("")}
      ${mm.map((x, i) => { const cx = colX(i), h1 = x.ing / tope * H, h2 = x.egr / tope * H;
        return `<rect x="${cx - bw - 1}" y="${T + H - h1}" width="${bw}" height="${h1}" rx="3" fill="#3E5868"/><rect x="${cx + 1}" y="${T + H - h2}" width="${bw}" height="${h2}" rx="3" fill="#C9AE84"/>
          ${mm.length <= 12 && (x.ing || x.egr) ? `<text x="${cx}" y="${T + H - Math.max(h1, h2) - 16}" text-anchor="middle" class="val">${corto(x.ing)}</text><text x="${cx}" y="${T + H - Math.max(h1, h2) - 5}" text-anchor="middle" class="val sal">${corto(x.egr)}</text>` : ""}
          <text x="${cx}" y="${T + H + 16}" text-anchor="middle" class="eje">${MES_C[Number(x.ym.slice(5, 7)) - 1]}</text>`; }).join("")}
      <text x="40" y="${T + H + 34}" class="eje" style="font-weight:600">Saldo acumulado</text>
      ${sLo < 0 ? `<line x1="40" x2="${W - 20}" y1="${sy(0)}" y2="${sy(0)}" stroke="#DCE2E4" stroke-dasharray="3 3"/>` : ""}
      <polyline fill="none" stroke="#6B2A1A" stroke-width="2.2" stroke-linejoin="round" points="${mm.map((x, i) => `${colX(i).toFixed(1)},${sy(x.saldo).toFixed(1)}`).join(" ")}"/>
      ${mm.map((x, i) => `<circle cx="${colX(i)}" cy="${sy(x.saldo)}" r="3" fill="#6B2A1A"/>${mm.length <= 12 ? `<text x="${colX(i)}" y="${sy(x.saldo) - 7}" text-anchor="middle" class="val">${corto(x.saldo)}</text>` : ""}`).join("")}</svg>
      <div class="leyenda"><span><i style="background:#3E5868"></i>Entró</span><span><i style="background:#C9AE84"></i>Salió (gastos, ahorro, inversión y dar)</span><span><i style="background:#6B2A1A"></i>Saldo acumulado</span></div>` : "";
    const cats = Object.entries(r.s.cat).filter(([k]) => k.startsWith("gas:")).sort((a, b) => b[1] - a[1]), totGas = cats.reduce((a, [, v]) => a + v, 0) || 1;
    const metodo = (METODOS_DEUDA.find(m => m[0] === dd.metodo) || [])[1] || dd.metodo;
    const nombre = esc(window.nombreInforme ? nombreInforme() : perfil()?.nombre || "");
    const logo = new URL("iconos/logo-horizontal-crema.svg", location.href).href, simbolo = new URL("iconos/simbolo.svg", location.href).href;
    let sec = 0; const h2 = t => `<h2><span>${String(++sec).padStart(2, "0")}</span>${t}</h2>`;
    const tabla = (cab, filas, cls = "") => `<table class="${cls}"><thead><tr>${cab.map((c, i) => `<th${i ? ' class="n"' : ""}>${c}</th>`).join("")}</tr></thead><tbody>${filas.join("")}</tbody></table>`;
    const tr = (cels, cls = "") => `<tr class="${cls}">${cels.map((c, i) => i ? `<td class="n">${c}</td>` : `<th>${c}</th>`).join("")}</tr>`;
    const css = `@import url("https://fonts.googleapis.com/css2?family=Roboto+Serif:opsz,wght@8..144,500;8..144,600&family=Roboto:wght@400;500;700&display=swap");
      *{box-sizing:border-box}body{font:13.5px/1.55 Roboto,system-ui,sans-serif;color:#1D2427;margin:0;background:#E6EAEC;-webkit-print-color-adjust:exact;print-color-adjust:exact}
      .doc{max-width:900px;margin:24px auto;background:#fff;border-radius:14px;overflow:hidden;box-shadow:0 10px 40px -12px rgb(0 0 0/.25)}
      .banda{background:#6B2A1A;color:#F3EDE0;padding:22px 44px;display:flex;align-items:center;justify-content:space-between}
      .banda img{height:46px}.banda .meta{text-align:right;font-size:12px;letter-spacing:.06em;text-transform:uppercase;opacity:.85}
      .portada{padding:30px 44px 8px;display:grid;grid-template-columns:1fr auto;gap:8px 24px;align-items:end;border-bottom:1px solid #DCE2E4}
      h1{font:600 30px/1.15 "Roboto Serif",Georgia,serif;margin:0;color:#1D2427}.sub{color:#5A666B;margin:6px 0 18px}
      .cuerpo{padding:8px 44px 36px}
      h2{display:flex;align-items:baseline;gap:12px;font:600 19px "Roboto Serif",Georgia,serif;color:#6B2A1A;margin:34px 0 12px;break-after:avoid}
      h2 span{font:500 12px Roboto,sans-serif;color:#86683A;letter-spacing:.1em}
      .resumen{display:grid;grid-template-columns:180px 1fr;gap:24px;align-items:center;margin-top:22px}
      .anillo{width:170px;height:170px}.anillo-n{font:600 34px "Roboto Serif",Georgia,serif;fill:#1D2427}.anillo-t{font:500 11px Roboto,sans-serif;fill:#5A666B;letter-spacing:.08em}
      .nivel{display:inline-block;padding:4px 12px;border-radius:999px;color:#fff;font-weight:700;font-size:13px}
      .kpis{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin-top:14px}.kpi{border-radius:10px;background:#F5F7F8;padding:10px 12px}
      .kpi span{display:block;font-size:11.5px;color:#5A666B}.kpi b{font-size:17px;font-variant-numeric:tabular-nums}
      .claves{margin:18px 0 0;padding:14px 18px;border-left:3px solid #86683A;background:#FBF8F2;border-radius:0 10px 10px 0}.claves p{margin:4px 0}
      .sub-h{font:600 14px "Roboto Serif",Georgia,serif;color:#1D4535;margin:16px 0 6px}table.movs-dia td,table.movs-dia th{padding:5px 6px;font-size:12px;text-align:left}table.movs-dia .n{text-align:right}table.movs-dia tbody th{width:44px}
      .parte{display:flex;align-items:baseline;gap:12px;margin:34px 0 4px;padding-bottom:8px;border-bottom:2px solid #C9AE84;break-after:avoid}.parte:first-child{margin-top:6px}
      .parte span{font:600 11px Roboto,sans-serif;letter-spacing:.12em;text-transform:uppercase;color:#6B2A1A}.parte b{font:600 22px "Roboto Serif",Georgia,serif;color:#1D4535}
      .grupo{margin:14px 0 6px;font:600 12px Roboto,sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#5A666B}
      table{width:100%;border-collapse:collapse;font-variant-numeric:tabular-nums;break-inside:avoid}th,td{padding:8px 10px;border-bottom:1px solid #EEF1F2;text-align:left;vertical-align:top}
      thead th{font:500 11.5px Roboto,sans-serif;color:#5A666B;text-transform:uppercase;letter-spacing:.05em;border-bottom:1px solid #DCE2E4}
      .n{text-align:right;white-space:nowrap}table.ind{table-layout:fixed}table.ind th:nth-child(2),table.ind td:nth-child(2){width:96px}table.ind th:nth-child(3),table.ind td:nth-child(3){width:96px}table.ind th:nth-child(4),table.ind td:nth-child(4){width:120px}tr.total th,tr.total td{font-weight:700;background:#F5F7F8}
      td.ayuda,small{color:#5A666B;font-size:12px;font-weight:400}.pill{display:inline-block;padding:2px 10px;border-radius:999px;font-size:12px;font-weight:700;white-space:nowrap}
      .neg{color:#B3261E}.acciones-lista{counter-reset:a;display:grid;gap:8px;padding:0;margin:0;list-style:none}
      .acciones-lista li{counter-increment:a;display:grid;grid-template-columns:28px 1fr;gap:10px;padding:10px 12px;border:1px solid #EEF1F2;border-radius:10px;break-inside:avoid}
      .acciones-lista li::before{content:counter(a);width:28px;height:28px;border-radius:50%;background:#6B2A1A;color:#fff;display:grid;place-items:center;font-weight:700;font-size:13px}
      .graf{width:100%;height:auto}.eje{font:11px Roboto,sans-serif;fill:#5A666B}.val{font:600 8.5px Roboto,sans-serif;fill:#3E5868}.val.sal{fill:#8A6D3B;font-weight:500}
      .tarjetas{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin:6px 0 4px}.tj{border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px;break-inside:avoid;display:grid;gap:4px;align-content:start}
      .tj header{display:flex;justify-content:space-between;gap:8px;align-items:flex-start}.tj header b{font-size:12.5px;font-weight:600}.tj .v{font:600 20px "Roboto Serif",Georgia,serif}
      .tj .riel{position:relative;height:7px;border-radius:4px;background:#EEF1F2}.tj .riel i{position:absolute;left:0;top:0;bottom:0;border-radius:4px}.tj .riel em{position:absolute;top:-3px;bottom:-3px;width:2px;background:#1D2427}
      .tj p{margin:0;font-size:11.5px;color:#5A666B;line-height:1.4}table.meses th,table.meses td{padding:7px 6px;font-size:12px}table.meses tbody th{white-space:nowrap}.grupo{break-after:avoid}.tarjetas+.grupo{margin-top:16px}.tj small{font-size:11px}
      .hit{display:grid;grid-template-columns:22px 1fr auto;gap:10px;padding:8px 0;border-bottom:1px solid #EEF1F2;break-inside:avoid}.hit i{width:22px;height:22px;border-radius:50%;display:grid;place-items:center;font-style:normal;font-size:12px;color:#fff}
      .dx-salto{height:0}.dx h3{font:600 15px "Roboto Serif",Georgia,serif;color:#1D4535;margin:22px 0 8px;break-after:avoid}
      .dx-resumen{display:grid;grid-template-columns:110px 1fr;gap:18px;align-items:center;padding:14px 16px;border-radius:12px;background:#F5F7F8}.dx-resumen p{margin:0;font-size:13.5px;line-height:1.6}
      .dx-resumen-sola{display:block}.dx-dos-num{margin:8px 0 0}.dx-isf{display:grid;place-items:center;text-align:center;width:104px;height:104px;border-radius:50%;border:8px solid;align-content:center}.dx-isf b{font:600 30px/1 "Roboto Serif",Georgia,serif}.dx-isf small{font-size:10px;color:#5A666B}.dx-isf span{font-size:11px;font-weight:700}
      .dx-isf.dx-solida{border-color:#1E7B4A}.dx-isf.dx-estable{border-color:#5E9C6E}.dx-isf.dx-fragil{border-color:#B7791F}.dx-isf.dx-vulnerable{border-color:#B3261E}
      .dx-dims{display:grid;grid-template-columns:1fr 1fr;gap:8px 20px}.dx-dim{display:grid;gap:3px;break-inside:avoid}.dx-dim>div:first-child{display:flex;justify-content:space-between;gap:8px;align-items:center;font-size:12.5px}.dx-dim small{font-size:11px;color:#5A666B}
      .dx-riel{height:8px;border-radius:4px;background:#EEF1F2}.dx-riel i{display:block;height:100%;border-radius:4px}
      i.dx-solida{background:#1E7B4A}i.dx-estable{background:#5E9C6E}i.dx-fragil{background:#B7791F}i.dx-vulnerable{background:#B3261E}
      .dx-nv{display:inline-block;padding:1px 8px;border-radius:999px;font-size:10.5px;font-weight:700;color:#fff}.dx-nv.dx-solida{background:#1E7B4A}.dx-nv.dx-estable{background:#5E9C6E}.dx-nv.dx-fragil{background:#B7791F}.dx-nv.dx-vulnerable{background:#B3261E}
      .dx-ayuda{font-size:12px;color:#5A666B;margin:0 0 8px;break-after:avoid}
      .dx-rub{display:grid;border:1px solid #DCE2E4;border-radius:10px;overflow:hidden;font-size:11px;line-height:1.4}.dx-rub-f{display:grid;grid-template-columns:1.1fr repeat(4,1fr);break-inside:avoid}
      .dx-rub-f>span{padding:7px 8px;border-top:1px solid #EEF1F2;border-left:1px solid #EEF1F2;position:relative}.dx-rub-f>span:first-child{border-left:0}
      .dx-rub-cab>span{border-top:0;background:#F5F7F8;font-weight:700;font-size:10.5px;text-transform:uppercase;letter-spacing:.04em;color:#5A666B}.dx-rub-cab small{display:block;font-weight:400;text-transform:none}
      .dx-rub-f>span:first-child b{display:block;font-size:11.5px}.dx-rub-f>span:first-child small{display:block;color:#5A666B}.dx-rub-f>span:first-child em{font-style:normal;font-weight:700;color:#1D4535}
      .dx-rub-f>span.aqui{background:#FBF1DC;font-weight:600;box-shadow:inset 0 0 0 2px #B08A3E}.dx-rub-f>span.aqui i{display:block;margin-top:4px;font-style:normal;font-size:10px;font-weight:700;color:#6B2A1A}
      .dx-etapas{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:1fr 1fr;gap:6px 16px}.dx-etapas li{display:grid;grid-template-columns:24px 1fr auto;gap:8px;align-items:center;padding:6px 8px;border-radius:8px;border:1px solid #EEF1F2;break-inside:avoid;font-size:12px}
      .dx-etapas li>span{width:24px;height:24px;border-radius:50%;display:grid;place-items:center;font-weight:700;font-size:11px;background:#EEF1F2;color:#5A666B}.dx-etapas li.hecha>span{background:#1E7B4A;color:#fff}.dx-etapas li.ahora{border-color:#B08A3E;background:#FBF1DC}.dx-etapas li.ahora>span{background:#6B2A1A;color:#fff}
      .dx-etapas small{display:block;color:#5A666B;font-size:11px}.dx-etapas em{font-style:normal;font-size:10px;font-weight:700;color:#6B2A1A}
      .dx-par{margin:0 0 8px;font-size:12.5px;line-height:1.6;break-inside:avoid}.dx-dos{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin-top:10px}
      .dx-lista{padding:10px 14px;border-radius:10px;break-inside:avoid}.dx-lista.ok{background:#E3F2E9}.dx-lista.bajo{background:#FBE4E2}.dx-lista h5{margin:0 0 4px;font-size:12px;text-transform:uppercase;letter-spacing:.05em}.dx-lista ul{margin:0;padding-left:18px;font-size:12px}
      .dx-plan{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}.dx-plan>div{border:1px solid #DCE2E4;border-radius:10px;padding:10px 12px;break-inside:avoid}.dx-plan h5{margin:0 0 6px;font:600 13px "Roboto Serif",Georgia,serif;color:#6B2A1A}.dx-plan ol{margin:0;padding-left:18px;font-size:12px;display:grid;gap:6px}
      .dx-proy{display:grid;grid-template-columns:repeat(4,1fr);gap:8px;margin-bottom:6px}.dx-proy div{background:#F5F7F8;border-radius:10px;padding:8px 10px}.dx-proy span{display:block;font-size:11px;color:#5A666B}.dx-proy b{font-size:14px}
      .dx-sem{display:inline-grid;place-items:center;width:16px;height:16px;border-radius:50%;font-size:9px;font-weight:700;color:#fff;vertical-align:-3px}.dx-s-ok{background:#1E7B4A}.dx-s-medio{background:#B7791F}.dx-s-bajo{background:#B3261E}
      .dx-kpis{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin:0 0 8px}.dx-kpis>div{background:#F5F7F8;border-radius:10px;padding:8px 10px}.dx-kpis span,.dx-kpis small{display:block;font-size:11px;color:#5A666B}.dx-kpis b{font-size:15px}.dx-up{color:#1E7B4A}.dx-down{color:#B3261E}
      .dx-moch{display:grid;gap:8px}.dx-m{display:grid;gap:3px;break-inside:avoid}.dx-m>div:first-child{display:flex;justify-content:space-between;font-size:12.5px}.dx-m small{font-size:11px;color:#5A666B}
      .dx-m-riel{position:relative;height:8px;border-radius:4px;background:#EEF1F2}.dx-m-riel i{display:block;height:100%;border-radius:4px}.dx-m-riel i.m-verde{background:#5E9C6E}.dx-m-riel i.m-amarilla{background:#C9A24A}.dx-m-riel i.m-roja{background:#6B2A1A}.dx-m-riel em{position:absolute;top:-3px;bottom:-3px;width:2px;background:#1D2427}
      .dx-tabla table{font-size:11.5px}.dx-tabla th,.dx-tabla td{padding:6px 6px}.dx-tabla .n small{display:block;font-size:10px;color:#5A666B}.dx-tabla tr.alto{background:#FBF3E3}
      .dx-estres{display:grid;grid-template-columns:1fr 1fr;gap:8px}.dx-estres>div{display:flex;gap:8px;padding:8px 10px;border:1px solid #DCE2E4;border-radius:10px;break-inside:avoid;font-size:12px}.dx-estres small{display:block;color:#5A666B}
      .dx-comp{list-style:none;padding:0;margin:0;display:grid;gap:6px}.dx-comp li{display:flex;gap:10px;padding:8px 10px;border:1px dashed #C9C2B8;border-radius:10px;font-size:12.5px;break-inside:avoid}.dx-caja{width:14px;height:14px;border:1.5px solid #5A666B;border-radius:3px;flex:none;margin-top:2px}.dx-caja.si{background:#3E7A5A;border-color:#3E7A5A}
      .dx-rev{font-size:12.5px}.dx-conf{padding:8px 12px;border-radius:10px;background:#F5F7F8;font-size:11.5px}
      .dx-glos{display:grid;grid-template-columns:1fr 1fr;gap:6px 18px;margin:0}.dx-glos div{break-inside:avoid}.dx-glos dt{font-weight:700;font-size:12px}.dx-glos dd{margin:0;font-size:11.5px;color:#5A666B}
      .dx-hz{break-inside:auto}.dx-hz>h5{margin:6px 0 6px;font:600 13px "Roboto Serif",Georgia,serif;color:#6B2A1A}
      .dx-pdim{border:1px solid #DCE2E4;border-radius:12px;padding:10px;margin-bottom:10px;break-inside:auto}.dx-pdim>header+*{break-before:avoid}.dx-pdim>header{break-after:avoid;display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:6px}.dx-pdim>header b{flex:1;font-size:13.5px}.dx-pdim>header small{color:#5A666B;font-size:11px}.dx-hzchip{font-size:10px;font-weight:600;padding:1px 8px;border-radius:99px;background:#F1ECE4;color:#6B2A1A}.dx-hz12{color:#5A666B}
      .dx-est{border:1px solid #DCE2E4;border-radius:10px;padding:10px 12px;margin-bottom:8px;break-inside:avoid;font-size:12px}.dx-est header{display:flex;justify-content:space-between;gap:8px}.dx-est header b{font-size:13px}
      .dx-dimchip{font-size:10px;padding:1px 8px;border-radius:999px;background:#F5F7F8;color:#5A666B;white-space:nowrap}.dx-por{margin:4px 0}.dx-pasos{list-style:none;margin:4px 0;padding:0;display:grid;gap:3px}.dx-pasos li{display:flex;gap:6px}
      .dx-mide,.dx-fuente{margin:3px 0 0;font-size:11px}.dx-fuente{color:#5A666B}
      .dx-ruta{list-style:none;margin:0 0 8px;padding:0 0 0 16px;border-left:2px solid #D8C49B;display:grid;gap:6px;font-size:12px}.dx-ruta li{position:relative;break-inside:avoid}.dx-ruta li:before{content:"";position:absolute;left:-21px;top:3px;width:8px;height:8px;border-radius:50%;background:#6B2A1A}
      .dx-ruta time{display:block;font-size:11px;font-weight:700;color:#6B2A1A}.dx-ruta small{display:block;color:#5A666B;font-size:10.5px}.dx-sub{margin:12px 0 6px;font-size:12.5px;break-after:avoid}
      .dx-escalera{list-style:none;margin:0;padding:0;display:grid;gap:6px}.dx-escalera li{display:grid;grid-template-columns:26px 1fr auto;gap:10px;align-items:start;padding:8px 10px;border:1px solid #DCE2E4;border-radius:10px;break-inside:avoid;font-size:12px}.dx-escalera li>div>span,.dx-escalera li>div>small{display:block}.dx-escalera b{font-size:12.5px}.dx-escalera small{color:#5A666B;font-size:11px}.dx-escalera small.dx-t{color:#1D4535}.dx-escalera .dx-n{width:26px;height:26px;border-radius:50%;display:grid;place-items:center;font-weight:700;font-size:12px;background:#EEF1F2;color:#5A666B}.dx-escalera li.ok{background:#E3F2E9;border-color:#BFDCCB}.dx-escalera li.ok .dx-n{background:#1E7B4A;color:#fff}.dx-escalera li.ahora{border-color:#B08A3E;background:#FBF1DC}.dx-escalera li.ahora .dx-n{background:#6B2A1A;color:#fff}.dx-escalera em{font-style:normal;font-size:10.5px;font-weight:700;color:#6B2A1A;white-space:nowrap}.dx-escalera li.ok em{color:#1E7B4A}
      .ej{break-inside:avoid}.ej-tit{font:600 24px "Roboto Serif",Georgia,serif;color:#1D4535;margin:0 0 14px}.ej-tit small{display:block;font:400 12.5px Roboto,sans-serif;color:#5A666B;margin-top:2px}.ej-cab{display:grid;grid-template-columns:150px 1fr;gap:18px;align-items:center}.ej-cab p{margin:8px 0 10px;font-size:13.5px;line-height:1.55}.ej-cab .kpis{margin:0}
      .caja3{grid-template-columns:repeat(3,1fr)!important;margin:12px 0}.caja3 small{display:block;font-size:10.5px;color:#5A666B;margin-top:2px}
      .ej-h{font:600 17px "Roboto Serif",Georgia,serif;color:#1D4535;margin:16px 0 8px}.ej-prio{list-style:none;counter-reset:p;margin:0;padding:0;display:grid;gap:8px}
      .ej-prio li{counter-increment:p;display:grid;grid-template-columns:30px 1fr;gap:10px;padding:10px 12px;border:1px solid #DCE2E4;border-radius:12px;break-inside:avoid}
      .ej-prio li:before{content:counter(p);width:28px;height:28px;border-radius:50%;display:grid;place-items:center;background:#6B2A1A;color:#fff;font:600 14px "Roboto Serif",Georgia,serif}
      .ej-prio small{display:block;font-size:10.5px;text-transform:uppercase;letter-spacing:.05em;color:#5A666B}.ej-prio b{display:block;font-size:14px;margin:1px 0}.ej-prio span{display:block;font-size:12px}.ej-prio em{display:block;font-style:normal;font-size:12px;color:#1D4535;margin-top:4px}
      .ej-bien{font-size:12.5px;margin:10px 0 0}.ej-planes{margin-top:14px;padding:10px 12px;border-radius:12px;background:#FBF1DC;display:grid;gap:3px;font-size:12px}.ej-planes>b{font:600 13px "Roboto Serif",Georgia,serif;color:#6B2A1A}
      .ej-inds{display:grid;grid-template-columns:repeat(4,1fr);gap:6px}.ej-ind{position:relative;padding:6px 8px 6px 10px;border-radius:8px;background:#F5F7F8;border-left:3px solid #C9C2B8;font-size:10.5px;line-height:1.3;break-inside:avoid}
      .ej-ind span{display:block;color:#5A666B;padding-right:52px;min-height:2.6em}.ej-ind b{display:block;font-size:14px;margin-top:1px}.ej-ind small{display:block;color:#5A666B;font-size:9.5px}.ej-ind .pill{position:absolute;top:5px;right:5px;font-size:8.5px;padding:1px 6px}
      .ej .caja3{margin:8px 0}.ej .caja3 .kpi{padding:5px 10px}.ej .caja3 .kpi b{font-size:13px}.ej .caja3 small{font-size:9.5px}
      .ej .ej-h{margin:12px 0 6px}.ej .ej-prio{gap:6px}.ej .ej-prio li{padding:7px 10px}.ej .ej-prio b{font-size:13px}.ej .ej-prio span,.ej .ej-prio em{font-size:11px}
      .ej .anillo{width:120px;height:120px}.ej-cab{grid-template-columns:130px 1fr!important}.ej-tit{margin-bottom:8px!important}
      .ej-ok{border-color:#1E7B4A}.ej-medio{border-color:#B7791F}.ej-bajo{border-color:#B3261E}
      .ej-cifras{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.ej-cf{padding:8px 10px;border-radius:10px;background:#F5F7F8;border-left:3px solid #C9C2B8}.ej-cf span{display:block;font-size:11px;color:#5A666B}.ej-cf b{font-size:15px}.ej-cf small{display:block;font-size:10.5px;color:#5A666B}
      .ej-ing{border-color:#3E5868}.ej-gas{border-color:#C9A24A}.ej-aho{border-color:#1E7B4A}.ej-inv{border-color:#2E7D52}.ej-gen{border-color:#86683A}.ej-lib{border-color:#6B2A1A}.ej-h small{font:400 11px Roboto,sans-serif;color:#5A666B;margin-left:6px}.ej-neto{grid-template-columns:1fr 1fr!important}
      .ej-fin{break-after:page}.amb-inf{margin:4px 0 12px;padding:10px 12px;border-radius:10px;background:#F5F7F8;font-size:12.5px;break-inside:avoid}.amb-inf p{margin:0 0 6px}.amb-rep{width:100%;border-collapse:collapse;font-size:12px}.amb-rep th,.amb-rep td{padding:4px 6px;border-bottom:1px solid #DCE2E4;text-align:left}.amb-rep .num{text-align:right}.isf-f{font-size:11.5px;color:#5A666B;margin:4px 0 8px}td.n .fx,td .fx{display:block;white-space:normal;text-align:left;min-width:200px;max-width:300px}.sem{display:inline-flex;align-items:center;gap:4px;font-size:11px;white-space:nowrap}.sem::before{content:"";width:8px;height:8px;border-radius:50%;background:#8C7F75}.sem-verde::before{background:#2F7D4F}.sem-amarillo::before{background:#C98A12}.sem-rojo::before{background:#B3261E}.ind-graf{display:grid;grid-template-columns:1fr 1fr;gap:10px 22px;margin:6px 0 12px;break-inside:avoid}.ind-f{break-inside:avoid}.ind-t{display:flex;justify-content:space-between;gap:8px;font-size:12px}.ind-riel{position:relative;height:9px;border-radius:5px;background:#E6E1D8;margin:4px 0 3px;-webkit-print-color-adjust:exact;print-color-adjust:exact}.ind-riel i{display:block;height:100%;border-radius:5px;-webkit-print-color-adjust:exact;print-color-adjust:exact}.ind-riel em{position:absolute;left:50%;top:-2px;bottom:-2px;width:2px;background:#5A666B}.ind-verde{background:#2F7D4F}.ind-amarillo{background:#C98A12}.ind-rojo{background:#B3261E}.ind-f small{font-size:10.5px;color:#5A666B}
      .dx-res{display:grid;gap:10px}.dx-re{border:1px solid #DCE2E4;border-radius:12px;padding:10px 12px;break-inside:avoid}.dx-re header{display:flex;align-items:center;gap:8px;margin-bottom:6px}.dx-re header b{font:600 13.5px "Roboto Serif",Georgia,serif;flex:1}.dx-re header small{color:#5A666B;font-size:11px}.dx-re h6{margin:8px 0 4px;font-size:11px;text-transform:uppercase;letter-spacing:.05em;color:#6B2A1A}
      .dx-escalones{display:grid;grid-template-columns:repeat(4,1fr);gap:8px;align-items:end;break-inside:avoid}.dx-escalones>div{border:1px solid #DCE2E4;border-radius:10px;padding:8px;font-size:11px}.dx-escalones>div:nth-child(2){min-height:90px}.dx-escalones>div:nth-child(3){min-height:105px}.dx-escalones>div:nth-child(4){min-height:120px}
      .dx-escalones b{display:block;font-size:12px}.dx-escalones span,.dx-escalones small{display:block}.dx-escalones small{color:#5A666B;font-size:10px}.dx-escalones .ok{background:#E3F2E9}.dx-escalones em{font-style:normal;font-weight:700;color:#1E7B4A}
      .dx-firmas{display:grid;grid-template-columns:repeat(3,1fr);gap:24px;margin:26px 0 8px;break-inside:avoid}.dx-firmas div{display:grid;gap:3px}.dx-firmas span{min-height:28px;border-bottom:1px solid #1D2427;font-size:12px;display:flex;align-items:flex-end}.dx-firmas small{font-size:10.5px;color:#5A666B}
      .dx-metodo{font-size:11px;color:#5A666B;border-top:1px solid #DCE2E4;padding-top:8px;margin-top:12px}
      .neg-c{border:1px solid #DCE2E4;border-radius:12px;padding:14px 16px;margin:10px 0;break-inside:avoid}.neg-c h3{margin:0 0 2px;font:600 16px "Roboto Serif",Georgia,serif}.leyenda{display:flex;gap:18px;font-size:12px;color:#5A666B;margin:4px 0 10px}.leyenda i{display:inline-block;width:10px;height:10px;border-radius:2px;margin-right:6px}
      .barra{height:8px;border-radius:4px;background:#EEF1F2;overflow:hidden;min-width:120px}.barra i{display:block;height:100%;border-radius:4px;background:#3E5868}
      .dos{display:grid;grid-template-columns:1fr 1fr;gap:20px}
      .deuda{border:1px solid #DCE2E4;border-radius:12px;padding:14px 16px;margin:10px 0;break-inside:avoid}.deuda header{display:flex;justify-content:space-between;gap:12px;align-items:baseline}
      .deuda header b{font-size:15px}.deuda .mini{display:grid;grid-template-columns:repeat(4,1fr);gap:8px;margin:10px 0}.deuda .mini div{background:#F5F7F8;border-radius:8px;padding:8px 10px}
      .deuda .mini span{display:block;font-size:11px;color:#5A666B}.deuda .mini b{font-size:14px}.deuda p{margin:6px 0 0;font-size:12.5px}
      .nota{margin-top:30px;padding-top:12px;border-top:1px solid #DCE2E4;font-size:11.5px;color:#5A666B;display:flex;gap:10px;align-items:center}.nota img{width:20px;height:20px;opacity:.7}
      .barra-acc{position:sticky;top:0;z-index:2;display:flex;gap:8px;justify-content:center;padding:12px;background:#E6EAEC}
      .barra-acc button{font:500 14px Roboto,sans-serif;padding:10px 20px;border-radius:999px;border:0;background:#6B2A1A;color:#fff;cursor:pointer}.barra-acc button.sec{background:#fff;color:#6B2A1A}
      /* Paginación dinámica: los bloques grandes pueden partirse (sus filas siguen enteras) */
      .dx-re,.deuda,.neg-c,.dx-rub,.dx-hz,.tarjetas{break-inside:auto}.dx-re header,.dx-re h6,.deuda header,.neg-c h3{break-after:avoid}
      ${window.cssTapas ? cssTapas("verde") : ""}${window.cssFirmas ? cssFirmas("#1D4535") : ""}.tapa h1{font-size:58px}.cuerpo{padding-top:24px}
      @media (max-width:700px){.tarjetas{grid-template-columns:1fr 1fr}.banda,.portada,.cuerpo{padding-left:18px;padding-right:18px}.resumen{grid-template-columns:1fr}.kpis{grid-template-columns:1fr 1fr}.dos{grid-template-columns:1fr}.deuda .mini{grid-template-columns:1fr 1fr}}
      @media print{${window.paginaInforme ? paginaInforme("SuRoute · Ascenso financiero · " + fecha, "Análisis financiero", "#1D4535") : "@page{size:A4;margin:12mm 0 14mm}"}
        body{background:#fff}.doc{margin:0;max-width:none;border-radius:0;box-shadow:none;overflow:visible}.barra-acc{display:none}
        .cuerpo{padding:0}h2{break-after:avoid}table,.claves{break-inside:auto}tr{break-inside:avoid}
        .resumen{grid-template-columns:150px 1fr}.anillo{width:140px;height:140px}.kpis{grid-template-columns:1fr 1fr}.kpi b{font-size:15px}.deuda .mini b{font-size:13px}}`;
    const COLE = { ok: "#1E7B4A", medio: "#B7791F", bajo: "#B3261E", na: "#5A666B" };
    const tarjeta = x => { const p = v => Math.max(0, Math.min(100, v / x.max * 100)), riel = x.max != null && Number.isFinite(x.v)
        ? `<div class="riel"><i style="width:${p(x.v)}%;background:${COLE[x.estado]}"></i><em style="left:${p(x.meta)}%"></em></div>` : "";
      return `<div class="tj"><header><b>${x.nombre}</b>${x.estado !== "na" ? pill(x.estado) : ""}</header><div class="v" style="color:${COLE[x.estado]}">${x.valor}</div>${riel}
        <p>${x.ayuda}</p>${x.metaTxt ? `<small><b>Meta:</b> ${x.metaTxt}</small>` : ""}${x.calc ? `<p><small>${x.calc} = ${x.valor}</small></p>` : ""}</div>`; };
    const grupos = GRUPOS_SALUD.map(([t, , nombres]) => { const xs = nombres.map(n => porNombre[n]).filter(Boolean); return !xs.length ? "" :
      `<div class="grupo">${t}</div><div class="tarjetas">${xs.map(tarjeta).join("")}</div>`; }).join("");
    // Las siete fases del Viaje Transformativo en tus finanzas: en qué fase vas y la evidencia de cada una
    const faseFinInf = () => { if (!window.TVT || !window.fasesFin) return ""; const f = fasesFin();
      return TVT.informe({ ev: f.ev, actual: f.actual, historia: [] }, window.FASES_FIN_QUE || "ruta", `Tu expedición financiera · ciclo ${f.ciclo}`); };
    const bloque = {};  // cada capítulo se arma cuando le toca, para que la numeración siga el orden lógico
    bloque.resumen = () => `${si("resumen") ? `<div class="resumen">${anillo}<div>${r.nivel ? `<span class="nivel" style="background:${nivelColor}">${r.nivel[0]}</span><p style="margin:8px 0 0">${r.nivel[1]}</p>` : `<p class="sub">Anota tus ingresos para calcular el índice.</p>`}
          <div class="kpis"><div class="kpi"><span>Ingresos</span><b>${plata(r.s.ing)}</b></div><div class="kpi"><span>Egresos</span><b>${plata(egresos)}</b></div>
            <div class="kpi"><span>Flujo neto</span><b class="${flujo < 0 ? "neg" : ""}">${plata(flujo)}</b></div><div class="kpi"><span>Patrimonio neto</span><b class="${r.neto < 0 ? "neg" : ""}">${plata(r.neto)}</b></div></div></div></div>
        <div class="claves">${claves.map(c => `<p>${c}</p>`).join("")}</div>${esencial ? "" : faseFinInf()}` : ""}`;
    bloque.balance = () => `${si("balance") ? `${h2("Balance general" + (pref ? " de " + pref.slice(0, 4) : ""))}` + `${tabla(["Concepto", `Promedio mensual`, `Total (${r.nMeses} ${r.nMeses === 1 ? "mes" : "meses"})`], [...r.filas.map(([n, v, f]) => tr([n, plata(Math.round(v / (r.nMeses || 1))), plata(v)], f ? "total" : "")), tr(["Cuotas de deuda al mes", plata(Math.round(r.deudaMes)), ""])])}` + `${cats.length ? h2("En qué se va tu dinero") + tabla(["Categoría", "Total", "% del gasto", ""], cats.slice(0, 12).map(([k, v]) => { const [t, c] = k.split(":"), p = v / totGas * 100;
          return tr([esc(catDe(t, c)?.[1] || c), plata(v), Math.round(p) + " %", `<div class="barra"><i style="width:${Math.max(2, p)}%"></i></div>`]); })) : ""}` : ""}`;
    bloque.meses = () => `${si("meses") && mm.length && !(window.mesesInforme && meses.length === 1 && si("dias")) ? h2("Mes a mes") + tabla(["Mes", "Ingresos", "Gastos", "Ahorro", "Inversión", "Dar", "Libre", "Saldo acumulado"], [...mm.map(x => tr([mayus(nomMes(x.ym)), plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen), `<span class="${x.disp < 0 ? "neg" : ""}">${plata(x.disp)}</span>`, `<span class="${x.saldo < 0 ? "neg" : ""}">${plata(x.saldo)}</span>`])),
          tr(["Total", ...["ing", "gas", "aho", "inv", "gen", "disp"].map(k => plata(mm.reduce((a, x) => a + x[k], 0))), ""], "total")], "meses") : ""}`;
    const unMes = window.mesesInforme && meses.length === 1 && si("dias");
    bloque.grafica = () => `${si("grafica") && mm.length && !unMes ? h2("Gráfica del balance general") + barras : ""}`;
    // Día a día (al elegir meses): lo mismo que la pantalla del mes — el presupuesto, cada día con sus sumas y cada movimiento
    bloque.dias = () => { if (!si("dias")) return "";
      if (!window.mesesInforme || meses.length > 3) return "";   // con el año o 12 meses sería demasiado largo
      const nT = t => ASC.TIPOS.find(x => x[0] === t)?.[2] || t, sig = t => t === "ing" ? "+ " : "− ";
      return meses.map(ym => {
        const dias = diasConMovs().filter(f => f.startsWith(ym) && f <= iso(hoyFecha())).sort(), t = sumar(dias.flatMap(movsDe));
        const pres = Math.abs(montoFin(respuesta(claveFinPresupuesto(ym)) || "")), nom = mayus(nomMes(ym));
        if (!dias.length) return h2(`Día a día de ${nom}`) + `<p class="vacio">Sin movimientos en ${nom}.</p>`;
        const presTxt = pres ? `<p><b>Presupuesto de gastos:</b> ${plata(pres)}. Gastaste ${plata(t.gas)} (${Math.round(t.gas / pres * 100)} %)${t.gas > pres ? `: te pasaste ${plata(t.gas - pres)}.` : `: te quedan ${plata(pres - t.gas)}.`}</p>` : "";
        const porDia = tabla(["Día", "Ingresos", "Gastos", "Ahorro", "Inversión", "Dar", "Disponible"], [...dias.map(f => { const x = sumar(movsDe(f)), d = deIso(f);
          return tr([`${d.getDate()} · ${d.toLocaleDateString("es", { weekday: "short" })}`, plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen || 0), `<span class="${x.disp < 0 ? "neg" : ""}">${plata(x.disp)}</span>`]); }),
          tr(["Total", plata(t.ing), plata(t.gas), plata(t.aho), plata(t.inv), plata(t.gen || 0), plata(t.disp)], "total")], "meses");
        const movs = `<table class="movs-dia"><thead><tr><th>Día</th><th>Tipo</th><th>Bolsillo</th><th>Concepto</th><th class="n">Monto</th></tr></thead><tbody>${dias.flatMap(f => movsDe(f).map(x => `<tr><th>${Number(f.slice(8))}</th><td>${nT(x.t)}</td><td>${esc(catDe(x.t, x.c)?.[1] || "")}</td><td>${esc(x.n || "")}${x.fx ? ' <small class="sub">· fijo</small>' : ""}${window.ambitoPersonal?.() === false ? ` <small class="sub">· ${esc(ambitoNombre(x.q))}</small>` : ""}</td><td class="n">${sig(x.t)}${plata(Number(x.m))}</td></tr>`)).join("")}</tbody></table>`;
        return h2(`Día a día de ${nom}`) + presTxt + porDia + `<h3 class="sub-h">Cada movimiento</h3>` + movs;
      }).join(""); };
    bloque.recortes = () => { if (!si("recortes") || !window.recortesInforme) return ""; const x = recortesInforme(meses, { plata, esc, corto }); return x ? h2("¿Dónde recortar?") + x : ""; };
    bloque.montana = () => `${si("montana") && window.montanaInforme ? `${h2("Tu montaña financiera")}${montanaInforme(meses)}` : ""}`;
    bloque.habitos = () => `${si("habitos") && window.habitosInforme ? `${h2("Costo de vida y hábitos")}${habitosInforme(meses)}` : ""}`;
    // Tu dinero a la mano: tres cosas distintas que antes se sumaban
    const caja = r.fijosMes > 0 || r.efectivo > 0 ? `<div class="kpis caja3"><div class="kpi"><span>Efectivo disponible</span><b>${plata(Math.round(r.efectivo || 0))}</b><small>Efectivo y cuentas en Activos</small></div>
      <div class="kpi"><span>Comprometido</span><b>${plata(Math.round(r.comprometido || 0))}</b><small>Otras metas, fijos y cuotas del próximo mes</small></div>
      <div class="kpi"><span>Fondo de emergencia real</span><b class="${(r.fondo ?? 0) < 1 ? "neg" : ""}">${plata(Math.round(r.fondoReal || 0))}</b><small>${r.fondo == null ? "—" : `${num2(r.fondo)} meses de tus fijos`}</small></div></div>` : "";
    // Los índices publicados: el Índice de Salud Financiera SuRoute del libro, el de Ascenso, la rúbrica y el nivel en la montaña
    const formulaIsf = (window.ambitoInforme ? ambitoInforme(f => pref ? f.startsWith(pref) : !meses?.length || meses.includes(f.slice(0, 7))) : "") + (r.isf != null ? indicesInforme(r, tabla, tr) : "");
    // Resumen ejecutivo: una página para ver en menos de un minuto dónde estás y tus tres prioridades
    bloque.ejecutivo = () => { if (!opc.resumen || r.isf == null) return "";
      const d = window.diagnosticoFin ? diagnosticoFin(pref) : null, e = d?.extra, prios = [];
      (e?.ruta?.escalones || []).forEach(g => { if (prios.length >= 3) return; const x = g.pasos[0]?.items.find(y => !y.ok); if (!x) return;
        const est = e.estrategias.flatMap(([, xs]) => xs).find(y => y.dim === g.k);
        prios.push({ dim: g.t, nivel: ["Sólida", "Estable", "Frágil", "Vulnerable"][g.idx], t: x.t, dato: x.mes, meta: x.cap, como: est?.compromiso?.texto || est?.titulo || "" }); });
      malos.forEach(x => { if (prios.length < 3 && !prios.some(p => p.t === x.nombre)) prios.push({ dim: x.nombre, nivel: EST[x.estado][0], t: x.nombre + ": " + x.valor, dato: "", meta: x.metaTxt ? "Meta: " + x.metaTxt : "", como: recomienda(x, r) }); });
      const pa = window.preciosActivos ? preciosActivos().slice(0, 4) : [];
      return `<section class="ej"><h2 class="ej-tit">Resumen ejecutivo <small>Dónde estás y qué hacer primero, en un minuto</small></h2><div class="ej-cab"><div>${anillo}</div><div><span class="nivel" style="background:${nivelColor}">${r.nivel[0]}</span><p>${r.nivel[1]}</p>
          <div class="kpis ej-neto"><div class="kpi"><span>Patrimonio neto</span><b class="${r.neto < 0 ? "neg" : ""}">${plata(r.neto)}</b></div><div class="kpi"><span>Periodo</span><b>${r.nMeses} ${r.nMeses === 1 ? "mes" : "meses"}</b></div></div></div></div>
        ${faseFinInf()}
        <h3 class="ej-h">Tus indicadores <small>valor · meta · estado</small></h3>
        <div class="ej-inds">${r.ind.filter(x => !x.negocio).map(x => `<div class="ej-ind ej-${x.estado}"><span>${x.nombre}</span><b>${x.valor}</b><small>${x.metaTxt ? "Meta: " + x.metaTxt : "&nbsp;"}</small>${x.estado !== "na" ? pill(x.estado) : ""}</div>`).join("")}</div>
        ${caja}
        <h3 class="ej-h">Tus tres prioridades</h3>
        ${prios.length ? `<ol class="ej-prio">${prios.map(p => `<li><div><small>${esc(p.dim)} · ${esc(p.nivel)}</small><b>${p.t}</b>${p.dato ? `<span>${p.dato}${p.meta ? ` · ${p.meta}` : ""}</span>` : p.meta ? `<span>${p.meta}</span>` : ""}${p.como ? `<em>${p.como}</em>` : ""}</div></li>`).join("")}</ol>` : `<p>Todo está en su meta: mantén lo que haces y sube tu inversión poco a poco.</p>`}
        ${e?.revision ? `<p class="ej-bien"><b>Próxima revisión:</b> ${e.revision}. Tus finanzas mes a mes están en la página siguiente.</p>` : ""}
        ${pa.length ? `<div class="ej-planes"><b>Si quieres acompañamiento</b>${pa.map(([n, p, c, l]) => `<span><b>${esc(n)}</b> ${p} ${c}${l ? ` · <small>${esc(l)}</small>` : ""}</span>`).join("")}</div>` : ""}
      </section>`; };
    bloque.salud = () => `${si("salud") ? `${h2("Salud financiera")}${caja}${grupos}${formulaIsf}
        ${h2("Qué hacer ahora")}${malos.length ? `<ol class="acciones-lista">${malos.map(x => `<li><div><b>${x.nombre}</b> · ${x.valor} ${pill(x.estado)}<br>${recomienda(x, r)}</div></li>`).join("")}</ol>` : `<p>Todos tus indicadores están en su meta. Sigue igual y sube tu inversión.</p>`}` : ""}`;
    bloque.fijos = () => `${si("fijos") ? (() => { const fx = fijosDatos().filter(x => !x.hasta || x.hasta >= ymHoy); if (!fx.length) return "";   // sin cuentas fijas, el capítulo no sale
          const nT = t => ASC.TIPOS.find(y => y[0] === t)?.[2] || t, tot = t => fx.filter(x => x.t === t).reduce((a, x) => a + Number(x.m), 0);
          return h2("Mis cuentas fijas") + tabla(["Cuenta", "Tipo", "Día", "Desde", "Monto al mes"], [...fx.sort((a, b) => a.t.localeCompare(b.t) || (a.dia - b.dia)).map(x => tr([`${esc(x.n || catDe(x.t, x.c)?.[1] || "")}<br><small>${esc(catDe(x.t, x.c)?.[1] || "")}</small>`, nT(x.t), "Día " + x.dia, nombreYm(x.desde), plata(Number(x.m))])),
            ...ASC.TIPOS.filter(([t]) => tot(t)).map(([t, n]) => tr([`Total ${n.toLowerCase()} fijos`, "", "", "", plata(tot(t))], "total"))]); })() : ""}`;
    bloque.metas = () => `${si("metas") ? `${(() => { const ms = window.metasFinHoy ? metasFinHoy() : []; if (!ms.length) return "";
          const EST = { lograda: "¡Lograda!", atiempo: "Vas a tiempo", atrasada: "Atrasada", vencida: "Se pasó la fecha", sinfecha: "Sin fecha" };
          return h2("Tus metas financieras") + tabla(["Meta", "Llevas", "Meta", "Para cuándo", "Aporta al mes", "Estado"], ms.map(x => tr([`${esc(x.nombre)}<br><small>${tipoMeta(x.tipo)[1]}</small><div class="barra" style="margin-top:6px"><i style="width:${Math.max(2, x.pct * 100)}%;background:#1E7B4A"></i></div>`,
            `${plata(x.ahorrado)}<br><small>${Math.round(x.pct * 100)} %</small>`, plata(x.objetivo), x.fecha ? nombreYm(x.fecha) : "—", x.aporteMes ? plata(Math.ceil(x.aporteMes)) : "—", pill(x.estado === "lograda" || x.estado === "atiempo" ? "ok" : x.estado === "atrasada" ? "medio" : x.estado === "vencida" ? "bajo" : "na").replace(/>[^<]*</, `>${EST[x.estado]}<`)]))); })()}` : ""}`;
    bloque.hitos = () => `${si("hitos") ? (() => { const hs = (window.hitosDatos ? hitosDatos() : []).filter(h => pref ? h.f.startsWith(pref.slice(0, 4)) : h.f >= meses[0] + "-01" || !h.ok).sort((a, b) => a.f.localeCompare(b.f));
          if (!hs.length) return "";   // sin hitos en el periodo, el capítulo no sale
          const fL = f => { const d = deIso(f); return `${d.getDate()} de ${MESES[d.getMonth()]} de ${d.getFullYear()}`; };
          return h2("Mis hitos") + hs.map(h => `<div class="hit"><i style="background:${h.ok ? "#1E7B4A" : "#86683A"}">${h.ok ? "✓" : "◷"}</i><div><b>${esc(h.t)}</b><br><small>${h.ok ? "Logrado el " : "Planeado para el "}${fL(h.f)}${h.n ? " · " + esc(h.n) : ""}</small></div><span class="n">${h.m ? plata(Number(h.m)) : ""}</span></div>`).join(""); })() : ""}`;
    bloque.deudas = () => `${si("deudas") ? (lista.length ? "" : h2("Tus deudas") + `<p>No tienes deudas registradas.</p>`) + `${lista.length ? h2("Tus deudas") + `<p>Método <b>${metodo}</b>${dd.extra ? ` con ${plata(dd.extra)} extra al mes` : ""}. ${vivas.length ? (plan.meses ? `Quedas libre en <b>${mesesDespues(plan.meses)}</b> y pagas cerca de <b>${plata(Math.round(plan.interes))}</b> en intereses.` : "Con estos pagos la deuda no baja: sube el pago o renegocia la tasa.") : "¡Sin deudas!"}</p>` +
          lista.map(x => { const a = x.avance, fin = plan.fin[x.id];
            return `<div class="deuda"><header><b>${esc(x.nombre)}</b><small>${x.tipo === "buena" ? "Buena · produce" : "Mala · solo cuesta"} · interés ${numPct(Number(x.tasa) || 0)} % E.A.</small></header>
              <div class="mini"><div><span>Debes hoy</span><b>${plata(x.actual)}</b></div><div><span>Cuota</span><b>${plata(x.minimo || 0)}</b></div>
                <div><span>Cuotas</span><b>${a ? `${a.k} de ${a.n}` : "—"}</b></div><div><span>${x.actual > 0 ? "Libre con tu plan" : "Estado"}</span><b>${x.actual > 0 ? (fin ? mesesDespues(fin) : "Sin fecha") : "Pagada"}</b></div></div>
              ${a ? `<div class="barra"><i style="width:${a.k / a.n * 100}%;background:#1E7B4A"></i></div>${x.minimo ? `<p>Has pagado <b>${plata(Math.round(a.pagadoTotal))}</b>: ${plata(Math.round(a.capital))} a capital y ${plata(Math.round(a.intereses))} a intereses${a.faltan ? `. Faltan ${a.faltan} cuotas: sin abonos extra terminas en ${a.fin}` : ""}.${a.estimado ? ` <small>Prestado estimado: ${plata(Math.round(a.prestado))}.</small>` : ""}</p>` : ""}` : ""}</div>`; }).join("") : ""}` : ""}`;
    bloque.patrimonio = () => `${si("patrimonio") ? `${h2("Activos, pasivos y patrimonio")}<div class="kpis" style="margin:0 0 12px"><div class="kpi"><span>Activos</span><b>${plata(r.activos)}</b></div><div class="kpi"><span>Pasivos</span><b>${plata(r.pasivos)}</b></div><div class="kpi"><span>Patrimonio neto</span><b class="${r.neto < 0 ? "neg" : ""}">${plata(r.neto)}</b></div><div class="kpi"><span>Debes de lo que tienes</span><b>${r.activos > 0 ? Math.round(r.pasivos / r.activos * 100) + " %" : "—"}</b></div></div><div class="dos"><div>${tabla(["Lo que tienes", "Valor hoy"], [...act.map(x => tr([`${esc(x.nombre)}<br><small>${(TIPOS_ACTIVO.find(t => t[0] === x.tipo) || [, ""])[1]}</small>`, plata(Number(x.valor) || 0)])), tr(["Ahorro e inversión del libro<br><small>Se suma solo</small>", plata(led)]), tr(["Activos totales", plata(r.activos)], "total")])}</div>
          <div>${tabla(["Lo que debes", "Saldo hoy"], [...(lista.length ? lista.map(x => tr([`${esc(x.nombre)}<br><small>${x.tipo === "buena" ? "Buena · produce" : "Mala · solo cuesta"}</small>`, plata(x.actual)])) : [tr(["Sin deudas", ""])]), tr(["Pasivos totales", plata(r.pasivos)], "total"), tr(["Patrimonio neto", `<span class="${r.neto < 0 ? "neg" : ""}">${plata(r.neto)}</span>`], "total")])}</div></div>` : ""}`;
    bloque.negocio = () => `${si("negocio") ? (() => { const ns = window.negociosInforme ? negociosInforme(meses) : []; if (!ns.length) return "";   // sin negocio, el capítulo no sale
          return h2("Mi negocio") + ns.map(n => { const s = n.s, margen = s.ven ? s.util / s.ven : null;
            if (!s.ven && !s.cos && !s.gas && !s.inv && !s.pag && !n.activos && !n.pasivos) return `<div class="neg-c"><h3>${esc(n.nombre)}</h3>${n.giro ? `<small>${esc(n.giro)}</small>` : ""}<p class="rc-ayuda" style="margin:6px 0 0">Sin movimientos de este negocio en el periodo. Anota sus ventas y costos en Mi negocio para ver aquí su utilidad y su flujo de caja.</p></div>`;
            return `<div class="neg-c"><h3>${esc(n.nombre)}</h3>${n.giro ? `<small>${esc(n.giro)}</small>` : ""}
              <div class="kpis"><div class="kpi"><span>Ventas</span><b>${plata(s.ven)}</b></div><div class="kpi"><span>Utilidad bruta</span><b>${plata(s.bruta)}</b></div><div class="kpi"><span>Utilidad operativa</span><b class="${s.util < 0 ? "neg" : ""}">${plata(s.util)}</b></div><div class="kpi"><span>Margen</span><b>${margen == null ? "—" : Math.round(margen * 100) + " %"}</b></div></div>
              ${tabla(["Concepto", "Periodo"], [tr(["Ventas", plata(s.ven)]), tr(["Costos de lo vendido", plata(s.cos)]), tr(["Gastos de operación", plata(s.gas)]), tr(["Inversión", plata(s.inv)]), tr(["Pago a ti", plata(s.pag)]), tr(["Flujo de caja", `<span class="${s.caja < 0 ? "neg" : ""}">${plata(s.caja)}</span>`], "total"),
                tr(["Activos del negocio", plata(n.activos)]), tr(["Pasivos del negocio", plata(n.pasivos)]), tr(["Patrimonio del negocio", plata(n.activos - n.pasivos)], "total")])}</div>`; }).join(""); })() : ""}`;
    // El análisis va por tramos: la lectura en «Qué tan sano estás», lo que cuestan las deudas en «Tus deudas», el plan en «Hacia dónde vas» y el glosario al final
    const dxT = tramos => window.diagnosticoHtml?.(pref, { pdf: true, tramos }) || "";
    bloque.diagnostico = () => si("diagnostico") ? (x => x ? `<div class="dx-salto"></div>${h2("Análisis de tu salud financiera")}${x}` : "")(dxT(["salud", "rubrica", "saludB", "salud2"])) : "";
    const deudasBase = bloque.deudas;
    bloque.deudas = () => { const b = deudasBase(); return b.trim() && si("diagnostico") ? b + dxT(["deudas"]) : b; };
    // Esencial: los diez indicadores en una tabla y la rúbrica de las cinco dimensiones (sin repetirlos en gráficas y tarjetas)
    bloque.indicadores = () => esencial ? (x => x.trim() ? h2("Tus indicadores y tu rúbrica") + x : "")((r.isf != null ? indicesInforme(r, tabla, tr).split("<!--isf-fin-->")[0] : "") + dxT(["rubrica"])) : "";
    bloque.plan = () => esencial
      // Esencial: un solo plan. Las tres prioridades, en orden, y los compromisos para firmar
      ? h2("Tu plan") + (malos.length ? `<p class="dx-ayuda">Lo primero, en orden. Cuando cumplas una, pasa a la siguiente.</p><ol class="acciones-lista">${malos.slice(0, 3).map(x => `<li><div><b>${x.nombre}</b> · ${x.valor} ${pill(x.estado)}<br>${recomienda(x, r)}</div></li>`).join("")}</ol>` : `<p>Todos tus indicadores están en su meta: sigue así y sube tu inversión.</p>`) + dxT(["compromisos"])
      : si("diagnostico") ? (x => x ? `${h2("Tu plan y tus compromisos")}${x}` : "")(dxT(["plan", "compromisos"])) : "";
    if (opc.resumen) {
      const tot = k => mm.reduce((a, x) => a + x[k], 0), lib = x => x.ing - x.gas - x.aho - x.inv - x.gen;
      const tablaMeses = mm.length ? `<h2 class="ej-tit" style="margin-top:0">Tus finanzas mes a mes<small>${esc(periodo)} · lo que entró y a dónde fue cada mes</small></h2>`
        + tabla(["Mes", "Ingresos", "Gastos", "Ahorro", "Inversión", "Dar", "Libre"], [...mm.map(x => tr([mayus(nomMes(x.ym)), plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen), `<span class="${lib(x) < 0 ? "neg" : ""}">${plata(lib(x))}</span>`])),
          tr(["Total", plata(tot("ing")), plata(tot("gas")), plata(tot("aho")), plata(tot("inv")), plata(tot("gen")), plata(tot("ing") - tot("gas") - tot("aho") - tot("inv") - tot("gen"))], "total"),
          tr(["Promedio al mes", ...["ing", "gas", "aho", "inv", "gen"].map(k => plata(Math.round(tot(k) / mm.length))), plata(Math.round((tot("ing") - tot("gas") - tot("aho") - tot("inv") - tot("gen")) / mm.length))]),
          tr(["% de lo que entra", "100 %", ...["gas", "aho", "inv", "gen"].map(k => Math.round(tot(k) / (tot("ing") || 1) * 100) + " %"), Math.round((tot("ing") - tot("gas") - tot("aho") - tot("inv") - tot("gen")) / (tot("ing") || 1) * 100) + " %"])], "meses") : "";
      return `<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>Resumen ejecutivo financiero · SuRoute · ${iso(hoyD)}</title><style>${css}</style></head><body>
        <div class="barra-acc"><button onclick="print()">Guardar como PDF o imprimir</button><button class="sec" onclick="close()">Cerrar</button></div>
        <div class="doc"><div class="cuerpo">${bloque.ejecutivo()}${tablaMeses}
        <p class="nota">Resumen ejecutivo de ${nombre || "tu análisis financiero"} · ${esc(periodo)} · ${fecha}. El análisis completo trae cada indicador, la rúbrica, tus deudas y tu plan de acción. Es educación financiera, no asesoría profesional.</p></div></div>
        <script>${paginacionDinamica}</script></body></html>`;
    }
    const html = `<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
      <title>Análisis financiero · SuRoute · ${iso(hoyD)}</title><style>${css}${window.cssMontanaInforme || ""}${window.cssHabitosInforme || ""}${window.cssTopesMes || ""}${window.cssRecortesInforme || ""}</style></head><body>
      <div class="barra-acc"><button onclick="print()">Guardar como PDF o imprimir</button><button class="sec" onclick="close()">Cerrar</button></div>
      <div class="doc">
      ${window.htmlTapa ? htmlTapa({ logo, lado: "Ascenso financiero", sobre: "Informe de Ascenso financiero", titulo: "Análisis<br>financiero", anio: periodo,
        citaTit: r.nivel ? "Tu nivel: " + r.nivel[0] : "Tu punto de partida", cita: r.nivel ? r.nivel[1] : "Anota tus ingresos y gastos para calcular tu índice de salud financiera.",
        ficha: [["Titular", nombre || "—"], ["Emitido", fecha], ["Índice ISF", r.isf == null ? "—" : r.isf + " %"], ["Patrimonio neto", plata(r.neto)]] })
        : `<div class="banda"><img src="${logo}" alt="SuRoute · Summit Route"><div class="meta">Análisis financiero<br>${fecha}</div></div>`}
      <div class="cuerpo">
        ${partesInforme(bloque, h2)}
        ${si("diagnostico") ? (x => x ? `${h2("Anexo: cómo leer este informe")}${x}` : "")(dxT(["glosario"])) : ""}
        ${window.controlFirmas ? `<section class="firmas-sec">${h2("Mis firmas")}${controlFirmas("fin", "Análisis financiero · " + periodo, fecha, "#1D4535")}</section>` : ""}
      </div>
      ${window.htmlContra ? htmlContra({ logo, sobre: "Sigue subiendo", lema: "Cada peso es un paso.<br>Tu libertad financiera<br>es una cumbre.",
        msj: "Estos números no te definen: te orientan. Revísalos cada mes, paga primero a tu futuro, sal de las deudas que solo cuestan y deja que tu dinero trabaje para tus sueños. La libertad financiera no llega de un salto; se construye con decisiones pequeñas, repetidas con constancia.",
        firma: "Nos vemos en la cumbre." }) : ""}
      </div><script>${paginacionDinamica}</script></body></html>`;
    return html;
  } finally { estado.ascOculto = oculto; window.mesesInforme = null; }
}
/* Tarjeta flotante al descargar: el periodo y qué secciones lleva el informe (se recuerda la última elección) */
const CLAVE_INF_SEC = "suroute-informe-fin";
/* La versión del informe: la esencial por defecto; se recuerda la última elegida */
const CLAVE_INF_VER = "suroute-informe-ver";
const verInforme = () => { try { return localStorage.getItem(CLAVE_INF_VER) === "completo" ? "completo" : "esencial"; } catch { return "esencial"; } };
/* Lo elegido se recuerda; una sección nueva (que la persona aún no ha visto en la lista) llega marcada */
const secInforme = () => { try { const v = JSON.parse(localStorage.getItem(CLAVE_INF_SEC) || "null"), todas = SECCIONES_INFORME.map(x => x[0]);
  if (v && Array.isArray(v.sec) && v.sec.length) return [...v.sec, ...todas.filter(k => !(v.vistas || []).includes(k))];
  if (Array.isArray(v) && v.length) { const w = v.includes("montana") ? v : [...v, "montana", "habitos"]; return w.includes("dias") ? w : [...w, "dias"]; }
} catch { /* sin almacenamiento */ } return SECCIONES_INFORME.map(x => x[0]); };
function abrirInformeFin(opc) {
  let html;
  try { html = informeFinanciero(opc); }
  catch (e) {   // si algo de los datos rompe el informe, se dice (y se reporta) en vez de no hacer nada
    console.error(e); setTimeout(() => { throw e; });
    toast(`No se pudo armar el informe (${String(e?.message || e).slice(0, 80)}). Prueba con «Todo» o con otro periodo y cuéntanos.`); return;
  }
  const w = window.open("", "_blank");
  if (!w) {   // si el navegador bloquea la ventana, se descarga el archivo
    const a = Object.assign(document.createElement("a"), { href: URL.createObjectURL(new Blob([html], { type: "text/html" })), download: `analisis-financiero-${iso(hoyFecha())}.html` });
    a.click(); toast("Análisis descargado: ábrelo y elige «Guardar como PDF»"); return;
  }
  w.document.open(); w.document.write(html); w.document.close();
  toast("Análisis listo: usa «Guardar como PDF» para descargarlo");
}
Object.assign(ACC, {
  ascInforme(_, arg) {
    document.getElementById("dlgInfFin")?.remove();
    const opc = arg && /^\d{4}-\d{2}$/.test(arg) ? { meses: [arg] } : null;   // desde un mes: llega con ese mes elegido
    const elegidas = secInforme(), hoyA = new Date().getFullYear(), ymHoyD = iso(hoyFecha()).slice(0, 7), conDatos = new Set(diasConMovs().map(f => f.slice(0, 7)));
    const anios = [...new Set([...diasConMovs().map(f => Number(f.slice(0, 4))), hoyA])].sort((a, b) => b - a);
    const d = document.createElement("dialog"); d.id = "dlgInfFin"; d.className = "dlg-inf dlg-inf-fin";
    d.innerHTML = `<form method="dialog"><div class="dif-cab"><h3>Descargar el análisis financiero</h3><button type="button" class="rb" data-cerrar aria-label="Cerrar">${ic("cerrar")}</button></div>
      <p class="suave">Elige el periodo y lo que quieres que lleve. Se abre listo para «Guardar como PDF».</p>
      <fieldset class="dif-periodo dif-version"><legend>Versión</legend>${[["esencial", "Esencial · unas 8 páginas"], ["completo", "Completo · con cada indicador y el análisis"]].map(([v, t]) => `<label class="dif-chip"><input type="radio" name="ver" value="${v}" ${verInforme() === v ? "checked" : ""}><span>${t}</span></label>`).join("")}
        <p class="suave dif-nota-ver">La esencial trae tu índice, mes a mes, dónde recortar, tus indicadores y tu rúbrica, lo que tienes y lo que debes, tus deudas y tu plan con tus compromisos.</p></fieldset>
      <fieldset class="dif-periodo"><legend>Periodo</legend>${[["", "Últimos 12 meses"], ...anios.map(a => [a + "-", "Año " + a]), ["meses", "Elegir meses"]].map(([v, t], i) => `<label class="dif-chip"><input type="radio" name="pref" value="${v}" ${(opc?.meses ? v === "meses" : !i) ? "checked" : ""}><span>${v === "meses" ? ic("calendario") : ""}${t}</span></label>`).join("")}</fieldset>
      <fieldset class="dif-meses" ${opc?.meses ? "" : "hidden"}><legend>Meses <span><button type="button" class="enlace" data-mes-hoy>Este mes</button> · <button type="button" class="enlace" data-mes-nada>Ninguno</button></span></legend>
        ${anios.map(a => `<p class="dif-anio">${a}</p><div class="dif-mes-grid">${MESES.map((m, k) => { const ym = `${a}-${String(k + 1).padStart(2, "0")}`, hay = conDatos.has(ym), fut = ym > ymHoyD;
          return `<label class="dif-mes${hay ? " hay" : ""}"><input type="checkbox" name="mes" value="${ym}" ${fut ? "disabled" : ""} ${opc?.meses?.includes(ym) ? "checked" : ""}><span>${MES_C[k]}</span></label>`; }).join("")}</div>`).join("")}
        <p class="suave dif-nota-mes">Los meses con punto tienen movimientos anotados.</p></fieldset>
      <fieldset class="dif-secs"><legend>Contenido <span><button type="button" class="enlace" data-todas="1">Todo</button> · <button type="button" class="enlace" data-todas="0">Quitar todo</button></span></legend>
        ${PARTES_INFORME.map(([pt, ks], n) => `<p class="dif-parte"><span>Parte ${n + 1}</span>${pt}</p>` + SECCIONES_INFORME.filter(x => ks.includes(x[0])).map(([k, t, ay]) => `<label class="dif-sec"><input type="checkbox" name="sec" value="${k}" ${elegidas.includes(k) ? "checked" : ""}><span><b>${t}</b><small>${ay}</small></span></label>`).join("")).join("")}</fieldset>
      <p class="dif-firmas"><button type="button" class="enlace" data-firmas>${ic("editar")} Firmas y nombre del titular</button></p>
      <p class="dif-aviso" role="status" hidden></p><div class="botones"><button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn tonal" value="resumen" type="submit" title="Dos páginas: tu índice, tus cifras, tus tres prioridades y tus finanzas mes a mes">${ic("descargar")} Solo el resumen ejecutivo</button><button class="btn lleno" value="ok" type="submit" autofocus>${ic("descargar")} Descargar <span class="dif-n"></span></button></div></form>`;
    document.body.append(d); d.showModal();
    const cajas = [...d.querySelectorAll("[name=sec]")], n = d.querySelector(".dif-n"), aviso = d.querySelector(".dif-aviso");
    // El botón se apaga y dice por qué cuando falta algo: una sección de contenido o, al elegir meses, un mes
    const btnOk = d.querySelector("button[value=ok]"), esVer = () => d.querySelector("[name=ver]:checked")?.value === "esencial", fsSecs = d.querySelector(".dif-secs");
    const contar = () => {
      const k = cajas.filter(c => c.checked).length, porMes = d.querySelector("[name=pref]:checked")?.value === "meses", nm = d.querySelectorAll("[name=mes]:checked").length;
      n.textContent = `(${k} de ${cajas.length})`;
      // Con meses elegidos y nada marcado, se descarga lo esencial del mes: resumen, balance y el día a día con cada movimiento
      const soloMes = !k && porMes && nm > 0;
      const falta = porMes && !nm ? "Elige al menos un mes." : !k && !soloMes ? "Marca al menos una sección del contenido (o toca «Todo»)." : "";
      // Si lleva solo una parte, se dice cuál, para que nadie espere el informe completo
      const pocas = !falta && k <= 3 && k < cajas.length ? `Solo llevará: ${cajas.filter(c => c.checked).map(c => c.closest("label").querySelector("b").textContent).join(", ")}. Toca «Todo» en Contenido para el informe completo.` : "";
      const infoMes = soloMes ? "Sin secciones marcadas: llevará el resumen, el balance y el día a día con cada movimiento de los meses elegidos." : "";
      aviso.textContent = falta || infoMes || pocas; aviso.hidden = !(falta || infoMes || pocas); aviso.classList.toggle("info", !falta); btnOk.disabled = !!falta;
      n.textContent = soloMes ? "(el mes)" : `(${k} de ${cajas.length})`;
      // En la esencial las secciones ya están elegidas: la lista se esconde y solo cuenta el periodo
      fsSecs.hidden = esVer(); if (esVer()) { n.textContent = ""; const f2 = porMes && !nm ? "Elige al menos un mes." : ""; aviso.textContent = f2; aviso.hidden = !f2; aviso.classList.remove("info"); btnOk.disabled = !!f2; }
    };
    cajas.forEach(c => c.addEventListener("change", contar));
    d.querySelectorAll("[name=ver]").forEach(r => r.addEventListener("change", () => { try { localStorage.setItem(CLAVE_INF_VER, r.value); } catch { /* sin almacenamiento */ } contar(); }));
    // Elegir meses: se muestran al escoger esa opción; «Este mes» marca el actual
    const fsMeses = d.querySelector(".dif-meses"), meses = [...d.querySelectorAll("[name=mes]")];
    d.querySelectorAll("[name=pref]").forEach(r => r.addEventListener("change", () => { fsMeses.hidden = r.value !== "meses" || !r.checked;
      if (!fsMeses.hidden && !meses.some(c => c.checked)) meses.forEach(c => { c.checked = c.value === ymHoyD; });   // arranca con este mes
      contar(); }));
    meses.forEach(c => c.addEventListener("change", contar));
    d.querySelector("[data-mes-hoy]").onclick = () => { meses.forEach(c => { c.checked = c.value === ymHoyD; }); contar(); };
    d.querySelector("[data-mes-nada]").onclick = () => { meses.forEach(c => { c.checked = false; }); contar(); };
    contar();
    d.querySelectorAll("[data-todas]").forEach(b => b.onclick = () => { cajas.forEach(c => { c.checked = b.dataset.todas === "1"; }); contar(); });
    d.querySelector("[data-cerrar]").onclick = () => d.close("cancelar");
    d.querySelector("[data-firmas]").onclick = () => { d.close("cancelar"); ACC.firmasInforme(null, "fin"); };
    d.querySelector("form").addEventListener("submit", e => {
      if (e.submitter?.value === "resumen") {   // el resumen ejecutivo es un PDF aparte: no depende de las secciones marcadas
        const pr = d.querySelector("[name=pref]:checked")?.value || "", ms = meses.filter(c => c.checked).map(c => c.value);
        if (pr === "meses" && !ms.length) { e.preventDefault(); toast("Elige al menos un mes"); return; }
        abrirInformeFin(pr === "meses" ? { meses: ms, resumen: true } : { pref: pr, resumen: true }); return;
      }
      if (e.submitter?.value !== "ok") return;
      if (esVer()) { const pr = d.querySelector("[name=pref]:checked")?.value || "", ms = meses.filter(c => c.checked).map(c => c.value);
        if (pr === "meses" && !ms.length) { e.preventDefault(); toast("Elige al menos un mes"); return; }
        abrirInformeFin(pr === "meses" ? { meses: ms, esencial: true } : { pref: pr, esencial: true }); return; }
      const marcadas = cajas.filter(c => c.checked).map(c => c.value), porMesE = d.querySelector("[name=pref]:checked")?.value === "meses";
      const sec = marcadas.length ? marcadas : porMesE ? ["resumen", "balance", "dias"] : [];
      if (!sec.length) { e.preventDefault(); aviso.hidden = false; return; }
      if (marcadas.length) try { localStorage.setItem(CLAVE_INF_SEC, JSON.stringify({ sec, vistas: SECCIONES_INFORME.map(x => x[0]) })); } catch { /* sin almacenamiento */ }
      const pref = d.querySelector("[name=pref]:checked")?.value || "";
      if (pref === "meses") { const ms = meses.filter(c => c.checked).map(c => c.value); if (!ms.length) { e.preventDefault(); toast("Elige al menos un mes"); return; } abrirInformeFin({ meses: ms, sec }); return; }
      abrirInformeFin({ pref, sec });
    });
    d.addEventListener("close", () => d.remove());
  },
});

/* Candado del encabezado: con PIN, cierra el módulo y lleva a Hoy; sin PIN, lleva a crearlo (Privacidad, en el Balance general) */
ACC.ascBloquearSalir = () => { finCerrar(); toast("Ascenso financiero bloqueado"); ir("hoy"); };
ACC.ascProteger = el => {
  if (ACC.ascPonerPin) return ACC.ascPonerPin(el);   // crea el PIN ahí mismo; luego el candado sirve para bloquear y salir
  ir("finanzas", "b"); setTimeout(() => document.getElementById("fin-privacidad")?.scrollIntoView({ block: "start" }), 120);
};

/* ---------- Registro: todo lo anotado, movimiento por movimiento, por año, mes, semana o día ----------
 * Cada tipo se distingue con su ícono y un color suave; arriba van las sumas de cada tipo y el total.
 * Tocar un movimiento abre su día para corregirlo. Dirección "r:<escala>,<aaaa-mm-dd>". */
const REG_ESC = [["todo", "Todo"], ["anio", "Año"], ["mes", "Mes"], ["semana", "Semana"], ["dia", "Día"]];
const REG_IC = { ing: "plata", gas: "bolsa", aho: "alcancia", inv: "crecer", gen: "bienestar" };
function regRango(esc, f) {
  const d = deIso(f), a = d.getFullYear(), m = d.getMonth();
  if (esc === "dia") return [f, f];
  if (esc === "todo") { const ds = diasConMovs(true); return [ds[0] || f, ds.at(-1) || f]; }
  if (esc === "semana") { const lun = sumarDias(f, -((d.getDay() + 6) % 7)); return [lun, sumarDias(lun, 6)]; }
  if (esc === "anio") return [`${a}-01-01`, `${a}-12-31`];
  return [iso(new Date(a, m, 1)), iso(new Date(a, m + 1, 0))];
}
function regMover(esc, f, n) {
  const d = deIso(f);
  if (esc === "dia") return sumarDias(f, n);
  if (esc === "todo") return f;
  if (esc === "semana") return sumarDias(f, 7 * n);
  if (esc === "anio") return `${d.getFullYear() + n}-01-01`;
  return iso(new Date(d.getFullYear(), d.getMonth() + n, 1));
}
function regTitulo(esc, f) {
  const d = deIso(f), [ini, fin] = regRango(esc, f);
  if (esc === "anio") return String(d.getFullYear());
  if (esc === "todo") return "Todo tu registro";
  if (esc === "mes") return `${mayus(MESES[d.getMonth()])} ${d.getFullYear()}`;
  if (esc === "dia") return mayus(d.toLocaleDateString("es", { weekday: "long", day: "numeric", month: "long" })) + ` ${d.getFullYear()}`;
  const a = deIso(ini), b = deIso(fin);
  return `Semana del ${a.getDate()}${a.getMonth() !== b.getMonth() ? " de " + MESES[a.getMonth()] : ""} al ${b.getDate()} de ${MESES[b.getMonth()]}`;
}
const regSigno = t => t === "ing" ? "+ " : t === "gas" || t === "gen" ? "− " : "";   // ahorro e inversión no se pierden: van a tu patrimonio
DET["finanzas.r"] = arg => {
  if (window.finBloqueado?.()) return pantallaBloqueo();
  const [e0, f0, cat0] = String(arg || "").split(","), escala = REG_ESC.some(x => x[0] === e0) ? e0 : "mes", f = /^\d{4}-\d{2}-\d{2}$/.test(f0 || "") ? f0 : iso(hoyFecha());
  const [ini, fin] = regRango(escala, f), hoyI = iso(hoyFecha());
  // Los días del periodo con algo anotado (los del año salen de la lista de días con movimientos)
  const dias = escala === "anio" || escala === "todo" ? diasConMovs(true).filter(x => x >= ini && x <= fin)
    : (() => { const xs = []; for (let x = ini; x <= fin; x = sumarDias(x, 1)) xs.push(x); return xs; })();
  const porDia = dias.map(x => [x, movsDe(x)]).filter(([, xs]) => xs.length);
  const todos = porDia.flatMap(([, xs]) => xs), s = sumar(todos);
  // Filtro por categoría (viene de «¿A dónde fue tu dinero?»): "r:<escala>,<fecha>,<tipo>:<categoría>"
  const [ct, cc] = /^[a-z]+:[^,]+$/.test(cat0 || "") ? cat0.split(":") : [], conCat = !!(ct && ASC.CAT[ct]), cs = conCat ? "," + cat0 : "";
  const nomCat = conCat ? (catDe(ct, cc)?.[1] || cc) : "";
  const filtro = !conCat && estado.regTipo && ASC.CAT[estado.regTipo] ? estado.regTipo : null, viejos = !!estado.regViejos;
  const pasa = y => conCat ? y.t === ct && (catDe(y.t, y.c)?.[0] || y.c) === cc : filtro ? y.t === filtro : true;
  const sumaVis = xs => xs.filter(y => !y.prog).reduce((a, y) => a + (Number(y.m) || 0), 0);
  const visibles = porDia.map(([x, xs]) => [x, xs.filter(pasa)]).filter(([, xs]) => xs.length);
  if (!viejos) visibles.reverse();
  const tipos = ASC.TIPOS.filter(([k]) => k !== "gen" || s.gen);   // «Dar» solo si se usó
  const tarjeta = ([k, n]) => `<button class="reg-suma t-${k}${filtro === k ? " activa" : ""}" data-acc="regTipo" data-arg="${k}" aria-pressed="${filtro === k}" title="Mostrar solo ${n.toLowerCase()}">
      <span class="reg-ic">${ic(REG_IC[k])}</span><small>${n}</small><b>${plata(s[k])}</b></button>`;
  const fila = (x, y) => {
    const cat = catDe(y.t, y.c)?.[1] || "", nota = (y.n || "").trim(), tit = nota && nota !== "Registro del día" ? nota : cat;
    const extra = [tit !== cat ? cat : "", y.fx ? "Cada mes" : "", y.prog ? "Programado" : ""].filter(Boolean).join(" · ");
    return `<li><button class="reg-mov t-${y.t}${y.prog ? " prog" : ""}" data-sel="d:${x}" title="Abrir el ${deIso(x).getDate()} de ${MESES[deIso(x).getMonth()]} para corregirlo">
      <span class="reg-ic">${ic(REG_IC[y.t])}</span><span class="reg-txt"><b>${esc(tit || ASC.TIPOS.find(t => t[0] === y.t)[2])}</b>${extra ? `<small>${esc(extra)}</small>` : ""}</span>
      <span class="reg-monto">${regSigno(y.t)}${plata(Number(y.m) || 0)}</span></button></li>`;
  };
  const grupoDia = ([x, xs]) => {
    const d = deIso(x), sd = sumar(xs.filter(y => !y.prog));
    return `<section class="reg-dia${x === hoyI ? " hoy" : ""}"><header><span>${mayus(d.toLocaleDateString("es", { weekday: "long" }))} <b>${d.getDate()}</b>${escala !== "dia" && escala !== "mes" ? ` de ${MESES[d.getMonth()]}` : ""}${x === hoyI ? ` <em>Hoy</em>` : ""}</span>
      <small class="${!filtro && !conCat && sd.disp < 0 ? "neg" : ""}">${conCat ? plata(sumaVis(xs)) : filtro ? plata(sd[filtro]) : (sd.disp >= 0 ? "+ " : "− ") + plata(Math.abs(sd.disp))}</small></header><ul>${xs.map(y => fila(x, y)).join("")}</ul></section>`;
  };
  // En el año, los días van dentro de su mes (con el total del mes)
  let lista = "";
  if (escala === "anio" || escala === "todo") {
    const meses = [...new Set(visibles.map(([x]) => x.slice(0, 7)))];
    lista = meses.map(ym => { const ds = visibles.filter(([x]) => x.startsWith(ym)), sm = sumar(ds.flatMap(([, xs]) => xs));
      return `<details class="reg-mes" ${ym === hoyI.slice(0, 7) || meses.length <= 2 ? "open" : ""}><summary><b>${mayus(MESES[Number(ym.slice(5)) - 1])}${escala === "todo" ? " " + ym.slice(0, 4) : ""}</b><span>${ds.reduce((n, [, xs]) => n + xs.length, 0)} movimientos</span>
        <small class="${!filtro && !conCat && sm.disp < 0 ? "neg" : ""}">${conCat ? plata(sumaVis(ds.flatMap(([, xs]) => xs))) : filtro ? plata(sm[filtro]) : (sm.disp >= 0 ? "+ " : "− ") + plata(Math.abs(sm.disp))}</small></summary>${ds.map(grupoDia).join("")}</details>`; }).join("");
  } else lista = visibles.map(grupoDia).join("");
  const n = visibles.reduce((k, [, xs]) => k + xs.length, 0);
  const vacio = `<div class="reg-vacio">${ic("lista")}<p>${conCat ? `No hay movimientos de ${esc(nomCat)} en este periodo.` : filtro ? `No hay ${ASC.TIPOS.find(t => t[0] === filtro)[1].toLowerCase()} en este periodo.` : "Aún no hay nada anotado en este periodo."}</p>
    ${escala === "dia" || (hoyI >= ini && hoyI <= fin) ? `<button class="btn lleno" data-sel="d:${escala === "dia" ? f : hoyI}">${ic("mas")} Anotar un movimiento</button>` : ""}</div>`;
  return cab(avAsc(), "Registro", "Ascenso financiero · todo lo que anotaste", (escala === "todo" ? "" : navPeriodo(`r:${escala},${regMover(escala, f, -1)}${cs}`, `r:${escala},${regMover(escala, f, 1)}${cs}`, regTitulo(escala, f))) + ojoAsc()) + cuerpo(
    migasAsc([["Balance general", "b"], ["Registro", ""]]) +
    `<div class="reg">
      <div class="reg-barra"><div class="seg reg-escala" role="radiogroup" aria-label="Ver por">${REG_ESC.map(([k, t]) => `<button type="button" role="radio" aria-checked="${escala === k}" class="seg-b" data-sel="r:${k},${f}${cs}">${t}</button>`).join("")}</div>
        <div class="reg-periodo"><b>${regTitulo(escala, f)}</b>${hoyI < ini || hoyI > fin ? `<button class="btn mini" data-sel="r:${escala},${hoyI}${cs}">Hoy</button>` : ""}
          <button class="btn mini" data-acc="regImprimir" data-arg="${escala},${f}" title="Descargar este periodo (PDF)">${ic("descargar")} Descargar</button></div></div>
      <div class="reg-sumas">${tipos.map(tarjeta).join("")}
        <div class="reg-suma total${!filtro && s.disp < 0 ? " neg" : ""}"><span class="reg-ic">${ic("balanza")}</span><small>Total disponible</small><b>${plata(s.disp)}</b></div></div>
      <div class="reg-cab"><span>${conCat ? `Solo ${esc(nomCat)}: <b>${plata(sumaVis(visibles.flatMap(([, xs]) => xs)))}</b> en ${n} ${n === 1 ? "movimiento" : "movimientos"} · <button class="enlace" data-sel="r:${escala},${f}">ver todo</button>` : filtro ? `Solo ${ASC.TIPOS.find(t => t[0] === filtro)[1].toLowerCase()} · <button class="enlace" data-acc="regTipo" data-arg="">ver todo</button>` : `${n} ${n === 1 ? "movimiento" : "movimientos"}`}</span>
        <button class="enlace" data-acc="regOrden">${viejos ? "Primero lo más antiguo" : "Primero lo más reciente"}</button></div>
      ${lista || vacio}
    </div>`, "max-width:760px");
};
ACC.regTipo = (_, k) => {
  estado.regTipo = estado.regTipo === k || !k ? null : k;
  const [e, f, c] = String(estado.sel || "").slice(2).split(",");     // con una categoría abierta, la tarjeta del tipo la cambia por el tipo entero
  if (c) { estado.regTipo = k || null; elegir(`r:${e},${f}`); } else pintarDetalle();
};
ACC.regOrden = () => { estado.regViejos = !estado.regViejos; pintarDetalle(); };
/** El botón que abre el registro desde cualquier vista de Ascenso financiero. */
window.regBoton = (esc = "mes", f = iso(hoyFecha())) => `<button class="rb" data-sel="r:${esc},${f}" aria-label="Registro: todo lo anotado" title="Registro: todo lo anotado">${ic("lista")}</button>`;

/* ---------- Imprimir el registro del periodo (año, mes, semana o día) con las portadas verdes ---------- */
function registroImprimible(escala, f) {
  const [ini, fin] = regRango(escala, f), titulo = regTitulo(escala, f);
  const dias = escala === "anio" || escala === "todo" ? diasConMovs(true).filter(x => x >= ini && x <= fin)
    : (() => { const xs = []; for (let x = ini; x <= fin; x = sumarDias(x, 1)) xs.push(x); return xs; })();
  const porDia = dias.map(x => [x, movsDe(x)]).filter(([, xs]) => xs.length), todos = porDia.flatMap(([, xs]) => xs), s = sumar(todos);
  const p = perfil(), hoyT = hoyFecha().toLocaleDateString("es", { day: "numeric", month: "long", year: "numeric" });
  const COL = { ing: "#2F6B4A", gas: "#6B2A1A", aho: "#2F5D7C", inv: "#6A4A7E", gen: "#A0522D" };
  const nTipo = t => ASC.TIPOS.find(x => x[0] === t)?.[1] || t, signo = t => t === "ing" ? "+ " : t === "gas" || t === "gen" ? "− " : "";
  const tipos = ASC.TIPOS.filter(([k]) => k !== "gen" || s.gen);
  const resumen = `<div class="sumas">${tipos.map(([k, n]) => `<div style="--c:${COL[k]}"><i></i><span>${n}</span><b>${plata(s[k])}</b></div>`).join("")}
    <div class="total"><span>Total disponible</span><b>${plata(s.disp)}</b></div></div>`;
  // En qué se fue: cada tipo por categoría, de mayor a menor
  const porCat = tipos.map(([k, n]) => { const m = {}; todos.filter(y => y.t === k).forEach(y => { const c = catDe(k, y.c)?.[1] || "Otro"; m[c] = (m[c] || 0) + (Number(y.m) || 0); });
    const xs = Object.entries(m).sort((a, b) => b[1] - a[1]); if (!xs.length) return "";
    return `<div class="cat" style="--c:${COL[k]}"><h3><i></i>${n} <span>${plata(s[k])}</span></h3><table>${xs.map(([c, v]) => `<tr><td>${esc(c)}</td><td class="b"><span class="bar"><i style="width:${s[k] ? Math.round(v / s[k] * 100) : 0}%"></i></span></td><td class="n">${plata(v)}</td><td class="n p">${s[k] ? Math.round(v / s[k] * 100) : 0} %</td></tr>`).join("")}</table></div>`; }).join("");
  const filaMov = y => { const cat = catDe(y.t, y.c)?.[1] || "", nota = (y.n || "").trim(), tit = nota && nota !== "Registro del día" ? nota : cat;
    return `<tr class="${y.prog ? "prog" : ""}"><td class="t"><i style="background:${COL[y.t]}"></i>${nTipo(y.t).replace(/s$/, "")}</td><td>${esc(tit)}${tit !== cat ? `<small>${esc(cat)}</small>` : ""}${y.fx ? `<small>Cada mes</small>` : ""}</td><td class="n" style="color:${y.t === "gas" || y.t === "gen" ? "#1D2427" : COL[y.t]}">${signo(y.t)}${plata(Number(y.m) || 0)}</td></tr>`; };
  const bloqueDia = ([x, xs]) => { const d = deIso(x), sd = sumar(xs.filter(y => !y.prog));
    return `<section class="dia"><h3>${mayus(d.toLocaleDateString("es", { weekday: "long", day: "numeric", month: "long" }))}<span class="${sd.disp < 0 ? "neg" : ""}">${sd.disp >= 0 ? "+ " : "− "}${plata(Math.abs(sd.disp))}</span></h3><table>${xs.map(filaMov).join("")}</table></section>`; };
  let lista = "";
  if (escala === "anio" || escala === "todo") lista = [...new Set(porDia.map(([x]) => x.slice(0, 7)))].map(ym => { const ds = porDia.filter(([x]) => x.startsWith(ym)), sm = sumar(ds.flatMap(([, xs]) => xs));
    return `<h2 class="mes">${mayus(MESES[Number(ym.slice(5)) - 1])}${escala === "todo" ? " " + ym.slice(0, 4) : ""}<span>Entró ${plata(sm.ing)} · salió ${plata(sm.gas + sm.aho + sm.inv + sm.gen)} · quedó ${plata(sm.disp)}</span></h2>${ds.map(bloqueDia).join("")}`; }).join("");
  else lista = porDia.map(bloqueDia).join("");
  const css = `h2{font:600 19px/1.3 "Roboto Serif",Georgia,serif;color:#1D4535;margin:26px 0 10px;padding-bottom:6px;border-bottom:.5px solid #CFE0D6;display:flex;align-items:baseline;gap:12px}
    h2 span{margin-left:auto;font:400 12px Roboto,sans-serif;color:#5A666B}h2:first-child{margin-top:0}
    .sumas{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}.sumas div{border:.5px solid #D9E3DD;border-radius:12px;padding:10px 12px;display:grid;grid-template-columns:auto 1fr;column-gap:8px;align-items:center}
    .sumas i{grid-row:span 2;width:10px;height:10px;border-radius:50%;background:var(--c)}.sumas span{font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:#5A666B}.sumas b{font:600 16px "Roboto Serif",Georgia,serif;font-variant-numeric:tabular-nums}
    .sumas .total{grid-column:1/-1;background:#EEF5F0;border-color:#BFD7C8;grid-template-columns:1fr auto}.sumas .total span{font-size:12px;color:#1D4535;font-weight:600}.sumas .total b{font-size:20px;color:#1D4535;grid-row:1}
    .cats{display:grid;grid-template-columns:1fr 1fr;gap:6px 24px}.cat{break-inside:avoid}.cat h3{display:flex;align-items:center;gap:8px;font:600 14px Roboto,sans-serif;margin:10px 0 4px}.cat h3 i{width:9px;height:9px;border-radius:50%;background:var(--c)}.cat h3 span{margin-left:auto;font-weight:600;font-variant-numeric:tabular-nums}
    table{width:100%;border-collapse:collapse}td{padding:5px 6px;border-bottom:.5px solid #EEF1F0;vertical-align:top;font-size:12.5px}td.n{text-align:right;white-space:nowrap;font-variant-numeric:tabular-nums;font-weight:600}td.p{color:#5A666B;font-weight:400;width:44px}
    td.b{width:34%}.bar{display:block;height:5px;border-radius:3px;background:#EEF1F0;overflow:hidden;margin-top:6px}.bar i{display:block;height:100%;background:var(--c)}
    td small{display:block;color:#5A666B;font-size:11px}td.t{width:96px;color:#5A666B;font-size:11.5px;white-space:nowrap}td.t i{display:inline-block;width:8px;height:8px;border-radius:50%;margin-right:6px;vertical-align:1px}
    tr.prog td{opacity:.55}.dia{break-inside:avoid;margin:0 0 12px}.dia h3{display:flex;justify-content:space-between;font:600 13.5px Roboto,sans-serif;margin:0 0 4px;padding:6px 8px;background:#F4F8F5;border-radius:8px}
    .dia h3 span{font-variant-numeric:tabular-nums;color:#1D4535}.dia h3 span.neg{color:#B3261E}h2.mes{break-after:avoid}.vacio{color:#5A666B;font-style:italic}
    .pie{margin-top:28px;color:#5A666B;font-size:11.5px}`;
  return docConTapas({ tema: "verde", titulo: `Registro · ${titulo}`, cabIzq: `SuRoute · Ascenso financiero · ${titulo}`, cabDer: "Registro de movimientos",
    tapa: { lado: "Ascenso financiero", sobre: "Registro de movimientos", titulo: escala === "todo" ? "Todo mi<br>registro" : escala === "anio" ? "Mi año<br>financiero" : escala === "mes" ? "Mi mes<br>financiero" : escala === "semana" ? "Mi semana<br>financiera" : "Mi día<br>financiero",
      anio: esc(titulo), citaTit: "Total disponible del periodo", cita: `${plata(s.disp)} · ${todos.length} ${todos.length === 1 ? "movimiento" : "movimientos"}`,
      ficha: [["Titular", esc(p.nombre || "—")], ["Periodo", esc(titulo)], ["Ingresos", plata(s.ing)], ["Gastos", plata(s.gas)], ["Ahorro e inversión", plata(s.aho + s.inv)]] },
    contra: { sobre: "Sigue subiendo", lema: "Cada peso es un paso.<br>Tu libertad financiera<br>es una cumbre.",
      msj: "Lo que se anota se puede mirar, y lo que se mira se puede cambiar. Revisa en qué se fue tu dinero, celebra lo que ahorraste e invertiste y elige un solo ajuste para el próximo periodo.",
      firma: "Nos vemos en la cumbre." },
    css: css + (window.cssFirmas ? cssFirmas("#1D4535") : ""), cuerpo: `<h2>Resumen</h2>${resumen}${porCat ? `<h2>En qué se fue</h2><div class="cats">${porCat}</div>` : ""}
      <h2>Movimiento por movimiento</h2>${lista || `<p class="vacio">No hay nada anotado en este periodo.</p>`}
      ${window.controlFirmas ? `<section class="firmas-sec"><h2>Mis firmas</h2>${controlFirmas("fin", "Registro · " + titulo, hoyT, "#1D4535")}</section>` : ""}
      <p class="pie">Generado el ${hoyT} con tus datos de SuRoute. Es privado: compártelo solo si quieres.</p>` });
}
window.registroImprimible = registroImprimible;
ACC.regImprimir = (_, arg) => {
  const [e, f] = String(arg).split(","), html = registroImprimible(e, f), w = window.open("", "_blank");
  if (!w) { const a = Object.assign(document.createElement("a"), { href: URL.createObjectURL(new Blob([html], { type: "text/html" })), download: `registro-${f}.html` }); a.click(); toast("Descargado: ábrelo y elige «Guardar como PDF»"); return; }
  w.document.open(); w.document.write(html); w.document.close(); toast("Listo: elige «Guardar como PDF»");
};
