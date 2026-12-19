"use strict";
/* ======================================================================
 * Más de cada deuda (igual que DeudaPlan.kt en Android y DeudaPlan.swift en iPhone):
 *   · El mejor día del mes para pagar: con el día de corte y el de pago de la tarjeta, o el vencimiento de la cuota,
 *     frente al día en que te llega el ingreso.
 *   · El saldo día a día: cada vez que miras el extracto anotas lo que debes; se ve cómo baja.
 *   · El plan de pagos: se sube el PDF del banco (se lee solo) o se genera con el monto, la tasa y el plazo; se edita.
 * Todo vive dentro de la deuda en fin#deudas: producto ("tarjeta"|"cuota"), corte, pagoDia,
 *   hist: [{ f, s, n }], plan: [{ n, f, cap, int, seg, pago, saldo }].
 * ====================================================================== */
const PDFJS = "https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js";

/** El día del mes en que suele llegar el ingreso: el de los ingresos fijos o el más repetido en los últimos 90 días. */
function diaDeIngreso() {
  const fx = (window.fijosDatos?.() || []).filter(x => x.t === "ing" && x.dia);
  const cuenta = {}; const sumar1 = d => { cuenta[d] = (cuenta[d] || 0) + 1; };
  fx.forEach(x => sumar1(Number(x.dia)));
  if (!fx.length) { const desde = iso(new Date(Date.now() - 90 * 864e5)); diasConMovs().filter(f => f >= desde).forEach(f => { if (movsDe(f).some(y => y.t === "ing" && !y.prog)) sumar1(Number(f.slice(8))); }); }
  const l = Object.entries(cuenta).sort((a, b) => b[1] - a[1]);
  return l.length ? Number(l[0][0]) : null;
}
/** La próxima fecha (desde hoy) de un día del mes, ajustada a los meses cortos. */
function proximoDia(dia) {
  const h = hoyFecha(), f = (a, m) => new Date(a, m, Math.min(dia, new Date(a, m + 1, 0).getDate()));
  let d = f(h.getFullYear(), h.getMonth()); if (d < new Date(h.getFullYear(), h.getMonth(), h.getDate())) d = f(h.getFullYear(), h.getMonth() + 1);
  return d;
}
const fechaCorta = d => d.toLocaleDateString(ascLocale, { day: "numeric", month: "long" });

/** El mejor día para pagar, en palabras. */
function mejorDiaHtml(x) {
  const ing = diaDeIngreso(), tarjeta = x.producto === "tarjeta", P = Number(x.pagoDia) || 0, C = Number(x.corte) || 0;
  const campos = `<div class="dp-campos">
    <label><span>Tipo</span><select data-acc-change="deudaCampo" data-arg="${x.id}|producto"><option value="cuota"${!tarjeta ? " selected" : ""}>Crédito por cuotas</option><option value="tarjeta"${tarjeta ? " selected" : ""}>Tarjeta de crédito</option></select></label>
    ${tarjeta ? `<label><span>Día de corte</span><input class="num" inputmode="numeric" value="${C || ""}" placeholder="—" data-acc-change="deudaCampo" data-arg="${x.id}|corte"></label>` : ""}
    <label><span>${tarjeta ? "Fecha límite de pago" : "Día de vencimiento"}</span><input class="num" inputmode="numeric" value="${P || ""}" placeholder="—" data-acc-change="deudaCampo" data-arg="${x.id}|pagoDia"></label></div>`;
  if (!P) return campos + `<p class="suave">Escribe el día ${tarjeta ? "límite de pago y el de corte" : "de vencimiento de la cuota"} (está en tu extracto) y te digo cuál es el mejor día para pagar.</p>`;
  const prox = proximoDia(P), dias = Math.round((prox - new Date(hoyFecha().toDateString())) / 864e5);
  const l = [];
  if (ing == null) l.push(`Paga a más tardar el día <b>${P}</b>. Cuando anotes tus ingresos te diré qué día te queda mejor según tu pago.`);
  else if (ing <= P) l.push(`<b>Mejor día: entre el ${ing} y el ${P}.</b> Tu ingreso llega el ${ing}: paga apenas lo recibas y antes del vencimiento, así nunca caes en mora.`);
  else l.push(`<b>Tu ingreso (día ${ing}) llega después del pago (día ${P}).</b> Aparta la cuota del ingreso anterior o pide al banco mover la fecha de pago al día ${Math.min(28, ing + 2)}.`);
  if (tarjeta && C) l.push(`<b>Para comprar:</b> el día ${C % 31 + 1}, justo después del corte. Así tienes casi dos meses para pagar y, si pagas el total antes del día ${P}, no pagas intereses.`);
  if (tarjeta) l.push("Paga el total, no el mínimo: el mínimo se va casi todo en intereses.");
  else l.push("Pagar unos días antes no baja la cuota, pero evita la mora. Un abono extra a capital sí baja los intereses: hazlo justo después de tu ingreso.");
  return campos + `<div class="dp-mejor"><p class="dp-prox">Próximo pago: <b>${fechaCorta(prox)}</b> · ${dias === 0 ? "es hoy" : dias === 1 ? "mañana" : `en ${dias} días`}</p><ul>${l.map(t => `<li>${t}</li>`).join("")}</ul></div>`;
}

/** Cómo ha cambiado lo que debes: la línea y la lista, con un formulario para anotar el saldo de hoy (o de otro día). */
function historialHtml(x) {
  const h = (Array.isArray(x.hist) ? x.hist : []).slice().sort((a, b) => a.f < b.f ? -1 : 1);
  let linea = "";
  if (h.length > 1) {
    const max = Math.max(...h.map(y => y.s)), min = Math.min(...h.map(y => y.s)), W = 300, H = 70, sx = i => 6 + i * (W - 12) / (h.length - 1), sy = v => 8 + (max - v) / ((max - min) || 1) * (H - 16);
    linea = `<svg viewBox="0 0 ${W} ${H}" class="dp-linea" role="img" aria-label="El saldo bajó de ${plata(h[0].s)} a ${plata(h.at(-1).s)}"><polyline fill="none" stroke="var(--burdeos)" stroke-width="2" stroke-linejoin="round" points="${h.map((y, i) => `${sx(i).toFixed(1)},${sy(y.s).toFixed(1)}`).join(" ")}"/>${h.map((y, i) => `<circle cx="${sx(i).toFixed(1)}" cy="${sy(y.s).toFixed(1)}" r="2.6" fill="var(--burdeos)"/>`).join("")}</svg>`;
  }
  const baja = h.length > 1 ? h[0].s - h.at(-1).s : 0;
  return `${linea}${h.length > 1 ? `<p class="suave">${baja >= 0 ? `Desde el ${fechaCorta(new Date(h[0].f + "T12:00"))} bajó <b>${plata(baja)}</b>.` : `Desde el ${fechaCorta(new Date(h[0].f + "T12:00"))} subió <b>${plata(-baja)}</b>: revisa intereses o compras nuevas.`}</p>` : ""}
    ${h.length ? `<ul class="dp-hist">${h.slice().reverse().slice(0, 8).map(y => `<li><span>${fechaCorta(new Date(y.f + "T12:00"))}${y.n ? ` · ${esc(y.n)}` : ""}</span><b>${plata(y.s)}</b><button type="button" class="rb" data-acc="deudaHistQuitar" data-arg="${x.id}|${y.f}|${y.s}" aria-label="Quitar">${ic("borrar")}</button></li>`).join("")}</ul>` : `<p class="suave">Cada vez que mires tu extracto, anota lo que debes. Verás cómo baja tu deuda.</p>`}
    <form class="dp-form" data-form="deudaHist" data-arg="${x.id}"><input type="date" name="f" value="${iso(hoyFecha())}" aria-label="Fecha"><input name="s" inputmode="decimal" placeholder="Lo que debes" aria-label="Lo que debes" required><input name="n" maxlength="40" placeholder="Nota (opcional)" aria-label="Nota"><button class="btn mini">${ic("mas")} Anotar</button></form>`;
}

/** Amortización francesa: cuota fija, interés sobre el saldo; la tasa es efectiva anual (EA). */
function generarPlan(monto, ea, n, primera, seguro) {
  const i = Math.pow(1 + ea / 100, 1 / 12) - 1, cuota = i ? monto * i / (1 - Math.pow(1 + i, -n)) : monto / n;
  const [a, m, d] = primera.split("-").map(Number); let saldo = monto; const l = [];
  for (let k = 1; k <= n; k++) {
    const int = saldo * i, cap = k === n ? saldo : cuota - int; saldo = Math.max(0, saldo - cap);
    const f = new Date(a, m - 1 + k - 1, Math.min(d, new Date(a, m + k - 1, 0).getDate()));
    l.push({ n: k, f: iso(f), cap: Math.round(cap), int: Math.round(int), seg: Math.round(seguro || 0), pago: Math.round(cap + int + (seguro || 0)), saldo: Math.round(saldo) });
  }
  return l;
}
/** Lee el texto de un PDF de plan de pagos: cada fila con número de cuota, fecha y montos. */
async function leerPlanPdf(archivo) {
  if (!window.pdfjsLib) await new Promise((ok, mal) => { const s = Object.assign(document.createElement("script"), { src: PDFJS, onload: ok, onerror: mal }); document.head.append(s); });
  pdfjsLib.GlobalWorkerOptions.workerSrc = PDFJS.replace("pdf.min.js", "pdf.worker.min.js");
  const doc = await pdfjsLib.getDocument({ data: await archivo.arrayBuffer() }).promise, lineas = [];
  for (let p = 1; p <= doc.numPages; p++) {
    const items = (await (await doc.getPage(p)).getTextContent()).items, filas = {};
    items.forEach(t => { const y = Math.round(t.transform[5] / 3); (filas[y] = filas[y] || []).push([t.transform[4], t.str]); });
    Object.keys(filas).sort((a, b) => b - a).forEach(y => lineas.push(filas[y].sort((a, b) => a[0] - b[0]).map(z => z[1]).join(" ").replace(/\s+/g, " ").trim()));
  }
  return planDeTexto(lineas);
}
/** De líneas de texto a filas del plan. Busca en cada línea: cuota, fecha y montos; capital + interés = cuota; el saldo es el mayor. */
function planDeTexto(lineas) {
  const num = t => Number(String(t).replace(/\./g, "").replace(",", "."));
  const l = [];
  lineas.forEach(s => {
    const m = s.match(/^(\d{1,3})\s+(\d{4}-\d{2}-\d{2}|\d{1,2}\/\d{1,2}\/\d{4})\b(.*)$/); if (!m) return;
    const resto = m[3].replace(/\d+(?:[.,]\d+)?\s*%/g, " "), nums = (resto.match(/\d{1,3}(?:\.\d{3})+(?:,\d+)?|\d+(?:,\d+)?/g) || []).map(num);
    if (nums.length < 3) return;
    const f = m[2].includes("/") ? m[2].split("/").reverse().map(z => z.padStart(2, "0")).join("-") : m[2];
    let cap = 0, int = 0, cuota = 0;
    for (let a = 0; a < nums.length && !cuota; a++) for (let b = a + 1; b < nums.length && !cuota; b++) for (let c = b + 1; c < nums.length; c++)
      if (nums[a] > 0 && nums[b] > 0 && Math.abs(nums[a] + nums[b] - nums[c]) <= 3) { cap = nums[a]; int = nums[b]; cuota = nums[c]; break; }
    const saldo = Math.max(...nums), pago = nums.at(-1);
    l.push({ n: Number(m[1]), f, cap, int, seg: cuota && pago > cuota ? pago - cuota : 0, pago: pago || cuota, saldo: saldo === pago ? 0 : saldo });
  });
  return l.filter((y, i, a) => a.findIndex(z => z.n === y.n) === i).sort((a, b) => a.n - b.n);
}

/** El plan de pagos: resumen, tabla editable y las dos formas de tenerlo (subir el PDF o generarlo). */
function planHtml(x) {
  const pl = Array.isArray(x.plan) ? x.plan : [], hoyI = iso(hoyFecha());
  const gen = `<details class="dp-gen"${pl.length ? "" : " open"}><summary>${pl.length ? "Volver a generar o subir otro plan" : "Tener mi plan de pagos"}</summary>
    <label class="btn mini dp-subir">${ic("pdf")} Subir el PDF del banco<input type="file" accept="application/pdf" hidden data-acc-change="deudaPlanPdf" data-arg="${x.id}"></label>
    <p class="suave">O genéralo con los datos de tu crédito:</p>
    <form class="dp-form gen" data-form="deudaPlanGen" data-arg="${x.id}">
      <label><span>Monto prestado</span><input name="m" inputmode="decimal" value="${x.prestado ? esc(numAsc(x.prestado)) : ""}" required></label>
      <label><span>Tasa EA %</span><input name="ea" inputmode="decimal" value="${x.tasa ? esc(String(x.tasa)) : ""}" required></label>
      <label><span>Cuotas</span><input name="n" inputmode="numeric" value="${x.cuotas || ""}" required></label>
      <label><span>Primera cuota</span><input type="date" name="f" value="${hoyI}" required></label>
      <label><span>Seguro al mes</span><input name="seg" inputmode="decimal" placeholder="opcional"></label>
      <button class="btn mini lleno">${ic("mas")} Generar plan</button></form></details>`;
  if (!pl.length) return gen;
  const k = pl.filter(y => y.f <= hoyI).length, sig = pl.find(y => y.f > hoyI), tot = c => pl.reduce((a, y) => a + (Number(y[c]) || 0), 0);
  const filas = pl.map((y, i) => `<tr class="${y.f <= hoyI ? "hecha" : ""}${sig && y.n === sig.n ? " sig" : ""}"><td>${y.n}</td>
      ${["f", "cap", "int", "seg", "pago", "saldo"].map(c => `<td class="${c === "f" ? "" : "n"}"><input ${c === "f" ? 'type="date"' : 'inputmode="decimal"'} value="${c === "f" ? y.f : esc(numAsc(Number(y[c]) || 0))}" data-acc-change="deudaPlanCelda" data-arg="${x.id}|${i}|${c}" aria-label="${c} de la cuota ${y.n}"></td>`).join("")}</tr>`).join("");
  return `<div class="dp-res"><div><span>Cuotas</span><b>${k} de ${pl.length}</b></div><div><span>Próxima</span><b>${sig ? `${plata(sig.pago)} · ${fechaCorta(new Date(sig.f + "T12:00"))}` : "—"}</b></div>
      <div><span>Saldo según el plan</span><b>${plata(k ? pl[k - 1].saldo : pl[0].saldo + pl[0].cap)}</b></div><div><span>Intereses del crédito</span><b>${plata(tot("int"))}</b></div></div>
    <div class="dp-tabla"><table><thead><tr><th>#</th><th>Fecha</th><th class="n">Capital</th><th class="n">Interés</th><th class="n">Seguro</th><th class="n">Pago</th><th class="n">Saldo</th></tr></thead><tbody>${filas}</tbody></table></div>
    <div class="dp-pie"><button type="button" class="btn mini" data-acc="deudaPlanUsar" data-arg="${x.id}">${ic("check")} Usar el plan en la deuda</button>
      <button type="button" class="btn mini texto" data-acc="deudaPlanQuitar" data-arg="${x.id}">${ic("borrar")} Quitar el plan</button></div>${gen}`;
}

/** Lo que se agrega a la tarjeta de cada deuda: tres pestañas que se abren al tocarlas. */
window.deudaMasHtml = function (x) {
  const ab = (estado.deudaMas || {})[x.id];
  const tab = (k, t) => `<button type="button" class="dp-tab${ab === k ? " activa" : ""}" data-acc="deudaMasAbrir" data-arg="${x.id}|${k}" aria-expanded="${ab === k}">${t}</button>`;
  return `<div class="dp"><div class="dp-tabs">${tab("dia", "Mejor día para pagar")}${tab("hist", "Saldo día a día")}${tab("plan", "Plan de pagos")}</div>
    ${ab === "dia" ? `<div class="dp-cuerpo">${mejorDiaHtml(x)}</div>` : ab === "hist" ? `<div class="dp-cuerpo">${historialHtml(x)}</div>` : ab === "plan" ? `<div class="dp-cuerpo">${planHtml(x)}</div>` : ""}</div>`;
};

const conDeuda = (id, f) => { const d = deudasDatos(), x = d.lista.find(y => y.id === id); if (!x) return; if (f(x, d) !== false) guardarDeudas(d); };
Object.assign(ACC, {
  deudaMasAbrir(_, arg) { const [id, k] = arg.split("|"), m = estado.deudaMas || (estado.deudaMas = {}); m[id] = m[id] === k ? null : k; pintarDetalle(); },
  deudaHistQuitar(_, arg) { const [id, f, s] = arg.split("|"); conDeuda(id, x => { x.hist = (x.hist || []).filter(y => !(y.f === f && String(y.s) === s)); }); },
  async deudaPlanPdf(el, id) {
    const a = el.files?.[0]; if (!a) return;
    toast("Leyendo el plan de pagos…");
    try {
      const pl = await leerPlanPdf(a);
      if (pl.length < 2) { toast("No pude leer las cuotas de ese PDF. Genera el plan con los datos del crédito y edítalo."); return; }
      conDeuda(id, x => { x.plan = pl; }); toast(`Plan leído: ${pl.length} cuotas. Revisa que todo esté bien.`);
    } catch (e) { console.error(e); toast("No pude abrir ese PDF. Si tiene clave, ábrelo y guárdalo sin clave, o genera el plan."); }
  },
  deudaPlanCelda(el, arg) {
    const [id, i, c] = arg.split("|");
    conDeuda(id, x => { const y = x.plan?.[Number(i)]; if (!y) return false; if (c === "f") y.f = el.value; else y[c] = Math.abs(montoFin(el.value)); });
  },
  deudaPlanUsar(_, id) {
    conDeuda(id, x => { const pl = x.plan || [], hoyI = iso(hoyFecha()), k = pl.filter(y => y.f <= hoyI).length; if (!pl.length) return false;
      x.cuotas = pl.length; x.prestado = pl[0].saldo + pl[0].cap; x.minimo = pl.find(y => y.f > hoyI)?.pago || pl.at(-1).pago; x.pagadas = k; x.pagadasF = hoyI; x.pagadasT = Date.now();
      fijarSaldo(x, k ? pl[k - 1].saldo : x.prestado); if (!x.pagoDia) x.pagoDia = Number(pl[0].f.slice(8)); });
    toast("Listo: la deuda usa las cuotas, la cuota y el saldo del plan");
  },
  deudaPlanQuitar(_, id) {
    const d = deudasDatos(), x = d.lista.find(y => y.id === id), viejo = x?.plan; if (!viejo) return;
    conDeuda(id, y => { delete y.plan; });
    toast("Quitaste el plan de pagos", { accion: "Deshacer", alHacer: () => conDeuda(id, y => { y.plan = viejo; }) });
  },
});
window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  deudaHist(form, datos) {
    const id = form.dataset.arg, f = datos.get("f") || iso(hoyFecha()), s = Math.abs(montoFin(datos.get("s")));
    if (!s && s !== 0) return;
    conDeuda(id, x => { x.hist = [...(x.hist || []).filter(y => y.f !== f), { f, s, ...(datos.get("n") ? { n: String(datos.get("n")).slice(0, 40) } : {}) }];
      if (f === iso(hoyFecha())) fijarSaldo(x, s); });
    toast(`Anotado: debes ${plata(s)}`);
  },
  deudaPlanGen(form, datos) {
    const m = Math.abs(montoFin(datos.get("m"))), ea = Math.abs(Number(String(datos.get("ea") || "").replace(",", ".").replace(/[^\d.]/g, "")) || 0), n = Math.round(Math.abs(montoFin(datos.get("n")))), f = datos.get("f"), seg = Math.abs(montoFin(datos.get("seg")));
    if (!m || !n || !f) { toast("Escribe el monto, la tasa, las cuotas y la fecha de la primera cuota"); return; }
    conDeuda(form.dataset.arg, x => { x.plan = generarPlan(m, ea, Math.min(n, 480), f, seg); });
    toast(`Plan generado: ${n} cuotas. Puedes editar cualquier cifra.`);
  },
});
