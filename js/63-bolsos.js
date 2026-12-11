"use strict";
/* ======================================================================
 * La montaña financiera (igual que BolsosFin.kt en Android y Bolsos.swift en iPhone).
 *   Montaña  → el mes completo.
 *   Bolsos   → Ingresos (la base), Gastos, Ahorro, Inversión y Dar (la cumbre).
 *   Bolsillos→ las categorías de cada bolso, con tope (gastos) o meta (ingresos, ahorro, inversión y dar).
 *   Conceptos→ el detalle de cada movimiento (SOAT, cambio de aceite…), en su nota.
 * Respuestas del workbook "finanzas":
 *   fin#topes     → { "gas:hogar": 1500000, "aho:emergencia": 200000, … }   tope o meta de cada mes
 *   fin#quitados  → { gas: ["suscripciones"], … }                            bolsillos eliminados (se pueden recuperar)
 * Las tres mochilas (50/30/20) siguen igual: los bolsillos de gasto llevan su color.
 * ====================================================================== */
const BOLSOS = [
  // [tipo, nombre, papel en la montaña, explicación corta]
  ["gen", "Dar", "La cumbre · compartir", "Lo que das a otros. Llegar arriba tiene sentido cuando se comparte."],
  ["inv", "Inversión", "Crecer", "Lo que pone a trabajar tu dinero y tus capacidades."],
  ["aho", "Ahorro", "Protegerse", "Tu refugio: emergencias, la reserva del año y tus metas."],
  ["gas", "Gastos", "Sostenerse", "Lo que te mantiene en pie cada mes. Cada bolsillo con su tope."],
  ["ing", "Ingresos", "La base · lo que entra", "Lo que alimenta el ascenso. Aquí no hay tope: hay meta."],
];

function bolsillosQuitados(t) { try { const q = JSON.parse(respuesta("fin#quitados") || "{}") || {}; return Array.isArray(q[t]) ? q[t] : []; } catch { return []; } }
function guardarQuitados(t, l) {
  let q; try { q = JSON.parse(respuesta("fin#quitados") || "{}") || {}; } catch { q = {}; }
  if (l.length) q[t] = l; else delete q[t];
  responder(ASC.WB, "fin#quitados", Object.keys(q).length ? JSON.stringify(q) : "");
}
/** Bolsillos de gasto marcados «fijo cada mes» (fin#fijosbol: ["gas:hogar", …]). Sin elegir, las deudas son fijas.
 *  En «Cómo dividir tus gastos» del informe no se recortan: el ajuste se reparte entre los demás. */
function fijosBolFin() { try { const v = JSON.parse(respuesta("fin#fijosbol") || "null"); return Array.isArray(v) ? v : ["gas:deudas"]; } catch { return ["gas:deudas"]; } }
window.fijosBolFin = fijosBolFin;
function topesFin() { try { return JSON.parse(respuesta("fin#topes") || "{}") || {}; } catch { return {}; } }
function ponerTope(k, v) {
  const tp = topesFin(); if (v > 0) tp[k] = Math.round(v * 100) / 100; else delete tp[k];
  responder(ASC.WB, "fin#topes", Object.keys(tp).length ? JSON.stringify(tp) : "");
}
/* Gastos de una vez al año (fin#anuales: [{ id, n, m, mes }]): SOAT, tecnomecánica, matrícula, predial…
 * Se dividen en 12: esa cuota es la meta sugerida del bolsillo «Reserva del año» (si la persona no puso otra). */
function anualesFin() { try { const l = JSON.parse(respuesta("fin#anuales") || "[]"); return Array.isArray(l) ? l.filter(x => x && x.n && Number(x.m) > 0) : []; } catch { return []; } }
const guardarAnuales = l => responder(ASC.WB, "fin#anuales", l.length ? JSON.stringify(l) : "");
const cuotaReserva = () => Math.round(anualesFin().reduce((a, x) => a + Number(x.m), 0) / 12 * 100) / 100;
function anualesHtml() {
  const l = anualesFin(), mesHoy = hoyFecha().getMonth() + 1, total = l.reduce((a, x) => a + Number(x.m), 0);
  const falta = mes => (mes - mesHoy + 12) % 12;
  const filas = [...l].sort((a, b) => falta(a.mes) - falta(b.mes)).map(x => { const f = falta(x.mes);
    return `<li><div><b>${esc(x.n)}</b><small>${f === 0 ? "Se paga este mes" : `Se paga en ${MESES[x.mes - 1].toLowerCase()} · faltan ${f} ${f === 1 ? "mes" : "meses"}`}</small></div>
      <div class="bl-cifra"><b>${plata(Number(x.m))}</b><small>aparta ${plata(Number(x.m) / 12)} al mes</small></div>
      <button type="button" class="rb" data-acc="bolAnualQuitar" data-arg="${esc(x.id)}" aria-label="Quitar ${esc(x.n)}" title="Quitar">${ic("borrar")}</button></li>`; }).join("");
  return `<div class="bol-anu"><h4>Gastos de una vez al año</h4>
    <p class="suave">SOAT, tecnomecánica, matrícula, predial… La app los divide en 12 y te dice cuánto apartar cada mes en la Reserva del año. Así, cuando llegan, la plata ya está.</p>
    ${l.length ? `<ul>${filas}</ul><p class="bol-anu-tot">Al año: <b>${plata(total)}</b> · aparta <b>${plata(total / 12)}</b> cada mes en la Reserva del año</p>` : ""}
    <form class="bol-anu-form" data-form="bolAnual">
      <label><span class="oculto">¿Qué es?</span><input name="n" maxlength="40" required placeholder="SOAT, matrícula, predial…"></label>
      <label><span class="oculto">Cuánto cuesta al año</span><input name="m" inputmode="decimal" autocomplete="off" required placeholder="Valor al año"></label>
      <label><span class="oculto">Mes en que se paga</span><select name="mes">${MESES.map((n, i) => `<option value="${i + 1}"${i + 1 === mesHoy ? " selected" : ""}>${n}</option>`).join("")}</select></label>
      <button class="btn mini lleno" type="submit">${ic("mas")} Agregar gasto del año</button></form></div>`;
}

/* ---------- Color e ícono de cada bolsillo (fin#estilos: { "gas:hogar": { ic, co } }) ----------
 * Íconos de Material (Material Symbols); los mismos nombres en Android (Icons.Filled) e iPhone (SF Symbols equivalentes). */
const ICONOS_BOL = "account_balance,bolt,build,celebration,child_care,church,coffee,credit_card,directions_bus,directions_car,family_restroom,favorite,fitness_center,flight,home,local_gas_station,medical_services,more_horiz,payments,pets,phone_iphone,receipt_long,restaurant,savings,school,shopping_bag,shopping_cart,sports_esports,store,subscriptions,trending_up,volunteer_activism,water_drop,wifi,work".split(",");
const COLORES_BOL = ["#6B2A1A", "#A0522D", "#86683A", "#6B7A2F", "#4C7A5A", "#2F6B4A", "#2F5D7C", "#3E5868", "#6A4A7E", "#9C4A6B"];
const ICONO_BASE = { "ing:trabajo": "work", "ing:negocio": "store", "ing:ventas": "payments", "ing:honorarios": "receipt_long", "ing:pasivo": "trending_up", "ing:extra": "celebration",
  "gas:hogar": "home", "gas:alimentacion": "shopping_cart", "gas:transporte": "directions_car", "gas:salud": "medical_services", "gas:educacion": "school", "gas:familia": "family_restroom",
  "gas:deudas": "credit_card", "gas:diversion": "celebration", "gas:compras": "shopping_bag", "gas:suscripciones": "subscriptions", "gas:hormiga": "coffee",
  "aho:emergencia": "savings", "aho:reserva": "receipt_long", "aho:meta": "flight", "aho:retiro": "account_balance",
  "inv:educacion": "school", "inv:negocio": "store", "inv:herramientas": "build", "inv:fondos": "trending_up", "inv:inmuebles": "home",
  "gen:familia": "family_restroom", "gen:persona": "volunteer_activism", "gen:causa": "favorite", "gen:fe": "church", "gen:comunidad": "volunteer_activism" };
const COLOR_TIPO = { ing: "#2F6B4A", gas: "#6B2A1A", aho: "#2F5D7C", inv: "#6A4A7E", gen: "#A0522D" };
function estilosBol() { try { return JSON.parse(respuesta("fin#estilos") || "{}") || {}; } catch { return {}; } }
function estiloBol(t, c) { const e = estilosBol()[t + ":" + c] || {}; return { ic: ICONOS_BOL.includes(e.ic) ? e.ic : ICONO_BASE[t + ":" + c] || "more_horiz", co: COLORES_BOL.includes(e.co) ? e.co : COLOR_TIPO[t] || "#5A666B" }; }
function ponerEstiloBol(k, cambio) {
  const todos = estilosBol(), e = { ...(todos[k] || {}), ...cambio }; Object.keys(e).forEach(x => e[x] == null && delete e[x]);
  if (Object.keys(e).length) todos[k] = e; else delete todos[k];
  responder(ASC.WB, "fin#estilos", Object.keys(todos).length ? JSON.stringify(todos) : "");
}
const chipBol = (t, c, extra = "") => { const e = estiloBol(t, c); return `<span class="bl-ic" style="--c:${e.co}" aria-hidden="true"${extra}><span class="msr">${e.ic}</span></span>`; };
window.chipBol = chipBol; window.estiloBol = estiloBol;
/** La ventana para elegir el color y el ícono de un bolsillo. */
function elegirEstiloBol(k) {
  const [t, c] = k.split(":"), n = catDe(t, c)?.[1] || c;
  document.getElementById("dlgEstilo")?.remove();
  const d = document.createElement("dialog"); d.id = "dlgEstilo"; d.className = "dlg-estilo";
  const pinta = () => { const e = estiloBol(t, c);
    d.innerHTML = `<div class="de-cab"><span class="bl-ic grande" style="--c:${e.co}"><span class="msr">${e.ic}</span></span><h3>${esc(n)}</h3><button type="button" class="rb" data-cerrar aria-label="Cerrar">${ic("cerrar")}</button></div>
      <p class="de-t">Color</p><div class="de-colores" role="radiogroup" aria-label="Color">${COLORES_BOL.map(co => `<button type="button" role="radio" aria-checked="${co === e.co}" aria-label="Color ${co}" data-co="${co}" style="--c:${co}"></button>`).join("")}</div>
      <p class="de-t">Ícono</p><div class="de-iconos" role="radiogroup" aria-label="Ícono">${ICONOS_BOL.map(x => `<button type="button" role="radio" aria-checked="${x === e.ic}" aria-label="${x.replace(/_/g, " ")}" data-ic="${x}" style="--c:${e.co}"><span class="msr">${x}</span></button>`).join("")}</div>
      <div class="botones"><button type="button" class="btn texto" data-base>Como venía</button><button type="button" class="btn lleno" data-cerrar>Listo</button></div>`; };
  pinta();
  d.addEventListener("click", ev => {
    const b = ev.target.closest("button"); if (!b) { if (ev.target === d) d.close(); return; }
    if (b.hasAttribute("data-cerrar")) { d.close(); return; }
    if (b.dataset.co) ponerEstiloBol(k, { co: b.dataset.co }); else if (b.dataset.ic) ponerEstiloBol(k, { ic: b.dataset.ic }); else if (b.hasAttribute("data-base")) ponerEstiloBol(k, { ic: null, co: null });
    pinta();
  });
  d.addEventListener("close", () => { d.remove(); pintarDetalle(); });
  document.body.append(d); d.showModal();
}

/** Las opciones del selector de bolsillos: los gastos agrupados por mochila (lo esencial y lo variable). */
window.opcionesBolsillo = function (t, sel) {
  const op = ([c, n]) => `<option value="${c}" ${c === sel ? "selected" : ""}>${esc(n)}</option>`, cats = categorias(t);
  if (t !== "gas") return cats.map(op).join("");
  const otro = cats.filter(x => x[0] === "otro"), resto = cats.filter(x => x[0] !== "otro");
  return `<optgroup label="Lo esencial · mochila verde">${resto.filter(x => x[2] === "verde").map(op).join("")}</optgroup>
    <optgroup label="Lo variable · mochila amarilla">${[...resto.filter(x => x[2] !== "verde"), ...otro].map(op).join("")}</optgroup>`;
};
/** Los conceptos que ya se usaron en un bolsillo (los más repetidos primero), para sugerirlos al anotar. */
window.conceptosDe = function (t, c) {
  const cuenta = {};
  diasConMovs().slice(-400).forEach(f => movsDe(f).forEach(x => { if (x.t === t && x.c === c) { const n = String(x.n || "").trim(); if (n && n !== "Registro del día") cuenta[n] = (cuenta[n] || 0) + 1; } }));
  return Object.entries(cuenta).sort((a, b) => b[1] - a[1]).slice(0, 12).map(x => x[0]);
};

window.bolsillosQuitados = bolsillosQuitados; window.guardarQuitados = guardarQuitados;

/** «Págate primero»: la parte de lo que entra que va primero a ahorro e inversión (fin#pagate, del 5 % al 30 %; 10 % si no se elige). */
const pctPagate = () => { const v = Number(respuesta("fin#pagate")); return v >= 1 && v <= 50 ? v : 10; };
function pagateHtml(s, anual) {
  const p = pctPagate(), ing = s.ing || 0, hecho = (s.aho || 0) + (s.inv || 0), R = v => Math.round(v);
  const meta = R(ing * p / 100), lleva = ing ? hecho / ing * 100 : 0;
  const pctTxt = v => v.toLocaleString(ascLocale, { maximumFractionDigits: 1 });
  const escala = [5, 10, 15, 20].map(v => { const m = R(ing * v / 100), ok = ing && hecho >= m;
    return `<li class="${ok ? "ok" : ""}${v === p ? " tuyo" : ""}"><b>${v} %</b><span>${plata(m)}</span>${ok ? ic("check") : ""}</li>`; }).join("");
  return `<div class="bol-pagate${meta && hecho >= meta ? " listo" : ""}"><div class="bp-cab"><b>Págate primero</b>
      ${anual ? `<span>Tu meta: ${p} %</span>` : `<label class="bp-sel"><span>Tu meta</span><select data-acc-change="bolPagate" aria-label="Porcentaje para pagarte primero">${[5, 10, 15, 20, 25, 30].map(v => `<option value="${v}"${v === p ? " selected" : ""}>${v} %</option>`).join("")}</select></label>`}</div>
    <p>Antes de gastar, separa una parte de lo que entra para tu ahorro e inversión. Empieza con el 5 % y sube hasta el 20 % o más.</p>
    ${ing ? `<p class="bp-dato">Entraron <b>${plata(R(ing))}</b>. Llevas <b>${plata(R(hecho))}</b> en ahorro e inversión: el <b>${pctTxt(lleva)} %</b> de lo que entró.</p>
      <ul class="bp-escala">${escala}</ul>
      <span class="bl-barra"><i style="width:${Math.min(100, meta ? hecho / meta * 100 : 0).toFixed(1)}%"></i></span>
      <small>${hecho >= meta ? `Tu meta del ${p} % son ${plata(meta)}: ¡ya la cumpliste!` : `Tu meta del ${p} % son ${plata(meta)}. Te faltan <b>${plata(meta - R(hecho))}</b>.`}</small>` : `<small>Cuando anotes tus ingresos verás cuánto te toca separar.</small>`}</div>`;
}
window.pctPagate = pctPagate;

/** El semáforo de un bolsillo: gastos frente a su tope; los demás, avance hacia su meta. */
function estadoBolsillo(t, v, tope) {
  if (!tope) return { pct: 0, clase: "sin" };
  const p = v / tope;
  if (t !== "gas") return { pct: Math.min(1, p), clase: p >= 1 ? "logrado" : "avance" };
  return { pct: Math.min(1, p), clase: p > 1 ? "pasado" : p >= 0.8 ? "cerca" : "bien" };
}

/** «¿Me alcanza?»: lo que queda en el bolsillo después de anotar un gasto (para el aviso). */
window.meAlcanza = function (ym, t, c) {
  const tope = topesFin()[t + ":" + c]; if (!tope || t !== "gas") return null;
  const v = totalesDe(ym).cat[t + ":" + c] || 0, n = catDe(t, c)?.[1] || "este bolsillo", queda = tope - v;
  if (queda < 0) return `${n} pasó su tope por ${plata(-queda)}. Para seguir, pasa plata de un bolsillo amarillo o espera al próximo mes.`;
  if (queda <= tope * 0.2) return `Ojo: en ${n} te quedan ${plata(queda)} de ${plata(tope)} este mes.`;
  return `Anotado. En ${n} te quedan ${plata(queda)} de ${plata(tope)}.`;
};

/**
 * Presupuesto base cero (el método de los sobres): todo lo que entra en el mes recibe un destino. Lo que entra es la
 * meta de ingresos del mes o, si no hay, lo que ya entró; lo asignado son los topes de gastos y las metas de ahorro,
 * inversión y dar. «Queda por asignar» debe llegar a cero. Igual que Android (BolsosFin.kt) e iPhone.
 */
function baseCero(s, tp) {
  const metaIng = Object.entries(tp).filter(([k]) => k.startsWith("ing:")).reduce((a, [, v]) => a + (Number(v) || 0), 0);
  const ingreso = metaIng || s.ing || 0;
  const reserva = tp["aho:reserva"] ? 0 : cuotaReserva();
  const asignado = Object.entries(tp).filter(([k]) => /^(gas|aho|inv|gen):/.test(k)).reduce((a, [, v]) => a + (Number(v) || 0), 0) + reserva;
  return { ingreso, asignado, queda: ingreso - asignado, deMeta: !!metaIng };
}
window.baseCero = baseCero;
function baseCeroHtml(s, tp) {
  const b = baseCero(s, tp); if (!b.ingreso || !b.asignado) return "";
  const cero = Math.abs(b.queda) < Math.max(1000, b.ingreso * 0.005), pct = Math.min(100, b.asignado / b.ingreso * 100);
  const txt = cero ? "Cada peso de este mes ya sabe a dónde va. Cuando un sobre se vacía, ese gasto se acabó hasta el próximo mes."
    : b.queda > 0 ? `Te quedan <b>${plata(Math.round(b.queda))}</b> sin destino: ponles tope o meta en un bolsillo (ahorro, deudas o una meta) para que no se escapen.`
    : `Asignaste <b>${plata(Math.round(-b.queda))}</b> más de lo que entra: baja un tope o una meta hasta llegar a cero.`;
  return `<div class="base-cero ${cero ? "ok" : b.queda > 0 ? "falta" : "pasa"}"><div class="bc-cab"><span>Presupuesto base cero</span><b>${cero ? "Queda $0" : `Queda por asignar ${plata(Math.round(b.queda))}`}</b></div>
    <span class="bl-barra" role="img" aria-label="${Math.round(pct)} % de lo que entra tiene destino"><i style="width:${pct.toFixed(1)}%"></i></span>
    <p><small>${b.deMeta ? "Lo que esperas recibir" : "Lo que entró"}: ${plata(Math.round(b.ingreso))} · Con destino: ${plata(Math.round(b.asignado))}</small><br>${txt}</p></div>`;
}

/** La hoja del mes: la montaña con sus cinco bolsos y los bolsillos de cada uno. */
window.bolsosHoja = function (ym, s, meses = 1, enAnio = false) {
  // En el año (meses > 1) los topes y metas del mes se multiplican por los meses que van; se editan en cada mes
  const anual = enAnio, tp = Object.fromEntries(Object.entries(topesFin()).map(([k, v]) => [k, v * meses])), abiertos = estado.bolsosAbiertos || (estado.bolsosAbiertos = { gas: true });
  const porque = `<details class="bol-info"${estado.bolInfo ? " open" : ""}><summary>${ic("cumbre")}<span>¿Por qué una montaña?</span></summary>
    <p>Tu dinero sube como tú: por etapas. El orden de la montaña es la ruta de madurez financiera.</p>
    <ol class="bol-ruta"><li><b>Ingresos, la base.</b> Lo que entra alimenta todo el ascenso.</li>
      <li><b>Gastos: sostenerse.</b> Primero vivir bien, sin pasarte de cada tope.</li>
      <li><b>Ahorro: protegerse.</b> Un refugio para las emergencias y los pagos de cada año.</li>
      <li><b>Inversión: crecer.</b> Poner a trabajar tu dinero y tus capacidades.</li>
      <li><b>Dar: la cumbre.</b> Compartir lo logrado. Es la misma Trascendencia de tu Brújula: subir tiene sentido cuando llevas a otros contigo.</li></ol>
    <p class="suave">Cada bolso tiene bolsillos. Los de gastos llevan un <b>tope</b> (lo máximo del mes) y los demás una <b>meta</b>. En la nota de cada movimiento escribe el concepto: SOAT, cambio de aceite, matrícula…</p></details>`;
  const bolso = ([t, nombre, papel]) => {
    const cats = categorias(t), total = s[t] || 0, abierto = !!abiertos[t];
    const suma = cats.reduce((a, [c]) => a + (tp[t + ":" + c] || (t + ":" + c === "aho:reserva" ? cuotaReserva() * meses : 0)), 0), esTope = t === "gas";
    const filas = cats.map(([c, n, mo]) => {
      const k = t + ":" + c, v = s.cat[k] || 0, auto = k === "aho:reserva" ? cuotaReserva() * meses : 0, tope = tp[k] || auto, e = estadoBolsillo(t, v, tope), otro = c === "otro";
      return `<li class="bolsillo ${e.clase}">
        <div class="bl-nom">${anual ? chipBol(t, c) : `<button type="button" class="bl-ic-b" data-acc="bolEstilo" data-arg="${k}" aria-label="Color e ícono de ${esc(n)}" title="Cambiar color e ícono">${chipBol(t, c)}</button>`}<span>${esc(n)}</span>${mo ? `<i class="m-${mo}" title="Mochila ${mo}"></i>` : ""}</div>
        <div class="bl-cifra"><b>${plata(v)}</b>${tope ? `<small>de ${plata(tope)}</small>` : ""}</div>
        ${anual ? "" : `<label class="bl-tope"><span class="oculto">${esTope ? "Tope" : "Meta"} de ${esc(n)} cada mes</span><input type="text" inputmode="decimal" autocomplete="off" placeholder="${auto && !tp[k] ? numAsc(auto) : esTope ? "Tope" : "Meta"}"
          value="${tp[k] ? numAsc(tp[k]) : ""}" data-acc-change="bolTope" data-arg="${k}"></label>`}
        ${anual ? "" : `<span class="bl-acc">${esTope ? (f => `<button type="button" class="rb bl-fijo${f ? " on" : ""}" data-acc="bolFijo" data-arg="${k}" aria-pressed="${f}" aria-label="${esc(n)}: fijo cada mes" title="${f ? "Fijo cada mes (no se recorta en el plan)" : "Marcar como fijo cada mes"}">${ic("pin")}</button>`)(fijosBolFin().includes(k)) : ""}<button type="button" class="rb" data-acc="bolDuplicar" data-arg="${k}" aria-label="Duplicar ${esc(n)}" title="Duplicar">${ic("copiar")}</button>
          ${otro ? "" : `<button type="button" class="rb" data-acc="bolEliminar" data-arg="${k}" aria-label="Eliminar ${esc(n)}" title="Eliminar">${ic("borrar")}</button>`}</span>`}
        ${tope ? `<span class="bl-barra" role="img" aria-label="${Math.round(v / tope * 100)} % ${esTope ? "del tope" : "de la meta"}"><i style="width:${(e.pct * 100).toFixed(1)}%"></i></span>` : ""}</li>`;
    }).join("");
    const quitados = bolsillosQuitados(t);
    return `<section class="bolso b-${t}${abierto ? " abierto" : ""}">
      <button type="button" class="bol-cab" data-acc="bolAbrir" data-arg="${t}" aria-expanded="${abierto}">
        <span class="bol-nom"><b>${nombre}</b><small>${papel}</small></span>
        <span class="bol-tot"><b>${plata(total)}</b>${suma ? `<small>${esTope ? "tope" : "meta"} ${plata(suma)}</small>` : ""}</span>${ic(abierto ? "arriba" : "abajo")}</button>
      ${abierto ? `<ul class="bol-lista${anual ? " anual" : ""}">${filas}</ul>${t === "aho" && !anual ? anualesHtml() : ""}${anual ? "" : `
        <div class="bol-pie">${esTope ? `<button type="button" class="btn mini lleno" data-acc="bolAjustar">${ic("grafica")} Ajustar mis gastos</button>` : ""}<button type="button" class="btn mini" data-acc="ascCrearCat" data-arg="${t}">${ic("mas")} Agregar bolsillo</button>
          ${quitados.length ? `<button type="button" class="btn mini texto" data-acc="bolRecuperar" data-arg="${t}">${ic("deshacer")} Recuperar eliminados (${quitados.length})</button>` : ""}</div>`}` : ""}
    </section>`;
  };
  return hoja(`<div class="moch-cab"><h3 style="margin:0">Tu montaña financiera</h3></div>
    <p class="suave" style="margin:4px 0 10px">${anual ? `Tu año en cinco bolsos, con lo que anotaste día a día. Los topes y metas son los de cada mes por ${meses} ${meses === 1 ? "mes" : "meses"}; se cambian en cada mes.` : "Cinco bolsos, de la base a la cumbre. Ponle tope a cada bolsillo de gastos y meta a los demás: así sabes si te alcanza antes de gastar."}</p>
    ${porque}${pagateHtml(s, anual)}${anual ? "" : baseCeroHtml(s, tp)}<div class="bol-monte">${BOLSOS.map(bolso).join("")}</div>`, "bolsos-hoja");
};

Object.assign(ACC, {
  bolPagate(el) { responder(ASC.WB, "fin#pagate", String(Number(el.value) || 10)); toast(`Te pagas primero el ${el.value} % de lo que entra`); },
  bolEstilo(_, k) { elegirEstiloBol(k); },
  /* Ajustar mis gastos: la misma división del informe («Cómo dividir tus gastos») convertida en topes del mes.
   * Con los últimos 12 meses: lo esencial hasta el 50 % de lo que entra, lo variable hasta el 30 %, los fijos sin recortar.
   * Se marca para aplicar lo que no tiene tope; un tope que la persona ya puso solo cambia si ella lo marca. */
  bolAjustar() {
    document.getElementById("dlgAjustar")?.remove();
    const ymH = iso(hoyFecha()).slice(0, 7), ms = Array.from({ length: 12 }, (_, i) => { const d = new Date(Number(ymH.slice(0, 4)), Number(ymH.slice(5)) - 1 - i, 1); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`; }).reverse();
    const dd = habitosDatos(ms), tp = topesFin(), mil = v => Math.round(v / 1000) * 1000;
    // Lo fijo se toma de las cuentas fijas de este mes (un fijo nuevo no se diluye en el promedio); lo variable, del promedio recortado
    const fijoMes = c => fijosDatos().filter(f => f.t === "gas" && f.c === c).reduce((a, f) => a + fijoEnMeses(f, [ymH], false), 0);
    const filas = dd.ingT ? dd.grupos.flatMap(g => g.filas.map(x => { const fm = fijoMes(x.c), prom = Math.round(x.real / dd.n);
      const variable = Math.max(0, x.tope - x.fijoP) / dd.n, sug = x.fija && !x.fijoP ? Math.max(prom, fm) : fm + variable;
      return { ...x, verde: g.m === "verde", prom, sug: Math.max(1000, mil(sug)), act: tp["gas:" + x.c] || 0 }; })) : [];
    const GR = [["verde", "Lo esencial · hasta 50 %", 0.5], ["amarilla", "Lo variable · hasta 30 %", 0.3]];
    const lim = cuota => Math.round(cuota * dd.ingT / dd.n / 1000) * 1000;
    const d = document.createElement("dialog"); d.id = "dlgAjustar"; d.className = "dlg-inf dlg-ajustar";
    // Cada tope sugerido es editable: al cambiarlo se marca para aplicar y se recalculan las sumas y la diferencia
    const fila = x => `<tr><td><label><input type="checkbox" name="aj" value="${esc(x.c)}" ${x.act ? "" : "checked"}><span>${esc(x.nom)}${x.fija ? ' <small class="suave">· fijo</small>' : ""}</span></label></td>
      <td class="n">${plata(x.prom)}</td><td class="n"><input class="aj-in" type="text" inputmode="numeric" autocomplete="off" data-c="${esc(x.c)}" data-m="${x.verde ? "verde" : "amarilla"}" value="${numAsc(x.sug)}" aria-label="Tope de ${esc(x.nom)} al mes"></td>
      <td class="n ${x.act && x.act !== x.sug ? "" : "suave"}">${x.act ? plata(x.act) : "sin tope"}</td></tr>`;
    d.innerHTML = `<form method="dialog"><div class="dif-cab"><h3>Ajusta tus gastos</h3><button type="button" class="rb" data-cerrar aria-label="Cerrar">${ic("cerrar")}</button></div>
      ${filas.length ? `<p class="suave">Topes del mes para cada bolsillo, con tu promedio de ${dd.n} ${dd.n === 1 ? "mes" : "meses"} con datos: lo esencial hasta el 50 % de lo que entra y lo variable hasta el 30 %. Tus cuentas fijas y los bolsillos con pin no se recortan. Puedes cambiar cualquier tope antes de aplicarlo.</p>
      <table class="aj-t"><thead><tr><th>Bolsillo</th><th class="n">Promedio al mes</th><th class="n">Tope sugerido</th><th class="n">Tope actual</th></tr></thead>
        ${GR.map(([m, t, cuota]) => { const xs = filas.filter(x => x.verde === (m === "verde")); if (!xs.length) return "";
          return `<tbody><tr class="aj-g"><th colspan="4">${t}<small class="aj-suma" data-suma="${m}"></small></th></tr>${xs.map(fila).join("")}
            <tr class="aj-aviso" data-aviso="${m}" hidden><td colspan="4">Con tus fijos esta mochila no alcanza a bajar al ${Math.round(cuota * 100)} %: revisa uno de ellos (arriendo, plan de celular, una deuda).</td></tr></tbody>`; }).join("")}
        <tfoot><tr class="aj-tot"><th>Total al mes</th><td class="n">${plata(filas.reduce((a, x) => a + x.prom, 0))}</td><td class="n"><b data-tot></b></td><td class="n"></td></tr>
          <tr class="aj-dif"><td colspan="4" data-dif></td></tr></tfoot></table>
      <p class="suave aj-nota">Se marcan los bolsillos sin tope y los que cambies. Un tope que ya pusiste solo cambia si lo marcas. Luego, al anotar un gasto, «¿me alcanza?» te avisa con estos topes.</p>
      <div class="botones"><button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn lleno" value="ok" type="submit">Aplicar <span class="aj-n"></span></button></div>`
      : `<p>Anota al menos un mes de ingresos y gastos para sugerirte topes.</p><div class="botones"><button class="btn lleno" value="cancelar" type="submit">Entendido</button></div>`}</form>`;
    document.body.append(d); d.showModal();
    d.querySelector("[data-cerrar]").onclick = () => d.close();
    const cajas = [...d.querySelectorAll("[name=aj]")], ins = [...d.querySelectorAll(".aj-in")], n = d.querySelector(".aj-n"), bt = d.querySelector("button[value=ok]");
    const valor = c => Math.abs(montoFin(ins.find(i => i.dataset.c === c)?.value || "")) || 0;
    const recalcular = () => {
      for (const [m, , cuota] of GR) { const el = d.querySelector(`[data-suma="${m}"]`); if (!el) continue;
        const xs = filas.filter(x => x.verde === (m === "verde")), suma = xs.reduce((a, x) => a + valor(x.c), 0), l = lim(cuota);
        el.textContent = `Gastas ${plata(xs.reduce((a, x) => a + x.prom, 0))} · topes ${plata(suma)} de ${plata(l)} posibles al mes`;
        el.classList.toggle("mal", suma > l + 1000); d.querySelector(`[data-aviso="${m}"]`).hidden = suma <= l + 1000; }
      const p = filas.reduce((a, x) => a + x.prom, 0), sg = filas.reduce((a, x) => a + valor(x.c), 0), dif = p - sg, tot = d.querySelector("[data-tot]"), df = d.querySelector("[data-dif]");
      if (tot) tot.textContent = plata(sg);
      if (df) df.innerHTML = Math.abs(dif) < 1000 ? "Los topes son casi lo mismo que gastas hoy." : dif > 0 ? `Con estos topes gastarías <b>${plata(dif)} menos al mes</b> que hoy: es lo que liberas para ahorro, deudas o inversión.` : `Los topes suman <b>${plata(-dif)} más al mes</b> que tu promedio${filas.some(x => x.fija) ? ", sobre todo por tus cuentas fijas" : ""}.`;
      const k = cajas.filter(c => c.checked).length; if (n) n.textContent = `${k} ${k === 1 ? "tope" : "topes"}`; if (bt) bt.disabled = !k;
    };
    ins.forEach(i => { i.addEventListener("input", () => { const c = cajas.find(x => x.value === i.dataset.c); if (c) c.checked = true; recalcular(); });
      i.addEventListener("change", () => { const v = Math.abs(montoFin(i.value)); if (v) i.value = numAsc(v); }); });
    cajas.forEach(c => c.addEventListener("change", recalcular)); recalcular();
    d.querySelector("form").addEventListener("submit", e => {
      if (e.submitter?.value !== "ok") return;
      const l = cajas.filter(c => c.checked && valor(c.value) > 0); l.forEach(c => ponerTope("gas:" + c.value, valor(c.value)));
      toast(`Listo: ${l.length} ${l.length === 1 ? "tope aplicado" : "topes aplicados"}. «¿Me alcanza?» te avisará al anotar.`); pintarDetalle();
    });
    d.addEventListener("close", () => d.remove());
  },
  bolFijo(_, k) {
    const l = fijosBolFin(), on = !l.includes(k), n = catDe(...k.split(":"))?.[1] || k;
    responder(ASC.WB, "fin#fijosbol", JSON.stringify(on ? [...l, k] : l.filter(x => x !== k)));
    toast(on ? `${n}: fijo cada mes. En tu plan no se recorta.` : `${n} ya no es fijo`);
  },
  bolAbrir(_, t) { const a = estado.bolsosAbiertos || (estado.bolsosAbiertos = {}); a[t] = !a[t]; pintarDetalle(); },
  bolTope(el, k) {
    const v = Math.abs(montoFin(el.value)); ponerTope(k, v);
    const [t, c] = k.split(":"); toast(v ? `${catDe(t, c)?.[1]}: ${t === "gas" ? "tope" : "meta"} de ${plata(v)} cada mes` : `${catDe(t, c)?.[1]} quedó sin ${t === "gas" ? "tope" : "meta"}`);
  },
  bolDuplicar(_, k) {
    const [t, c] = k.split(":"), x = catDe(t, c); if (!x) return;
    let n = `${x[1]} (copia)`, i = 2; while (categorias(t, true).some(y => y[1] === n)) n = `${x[1]} (copia ${i++})`;
    const nuevo = crearCategoria(t, n, x[2]); if (!nuevo) return;
    const tope = topesFin()[k]; if (tope) ponerTope(t + ":" + nuevo, tope);
    toast(`Bolsillo “${n}” creado`);
  },
  bolEliminar(_, k) {
    const [t, c] = k.split(":"), n = catDe(t, c)?.[1] || c, l = bolsillosQuitados(t);
    if (c === "otro" || l.includes(c)) return;
    guardarQuitados(t, [...l, c]);
    toast(`Eliminaste “${n}”. Lo que ya anotaste sigue guardado.`, { accion: "Deshacer", alHacer: () => guardarQuitados(t, bolsillosQuitados(t).filter(y => y !== c)) });
  },
  bolAnualQuitar(_, id) {
    const l = anualesFin(), x = l.find(y => y.id === id); if (!x) return;
    guardarAnuales(l.filter(y => y.id !== id));
    toast(`Quitaste “${x.n}”`, { accion: "Deshacer", alHacer: () => guardarAnuales([...anualesFin(), x]) });
  },
  bolRecuperar(_, t) {
    const l = bolsillosQuitados(t); if (!l.length) return;
    guardarQuitados(t, []); toast(l.length === 1 ? `Recuperaste “${catDe(t, l[0])?.[1] || l[0]}”` : `Recuperaste ${l.length} bolsillos`);
  },
});

window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
  bolAnual(form, datos) {
    const n = String(datos.get("n") || "").trim().slice(0, 40), m = Math.abs(montoFin(datos.get("m"))), mes = Math.min(12, Math.max(1, Number(datos.get("mes")) || 1));
    if (!n) { form.querySelector('[name="n"]').focus(); return; }
    if (!m) { toast("Escribe cuánto cuesta al año"); form.querySelector('[name="m"]').focus(); return; }
    guardarAnuales([...anualesFin(), { id: "a" + nuevoId(), n, m: Math.round(m * 100) / 100, mes }]);
    toast(`${n}: aparta ${plata(m / 12)} cada mes en la Reserva del año`);
  },
});

/* ---------- La montaña en el PDF (análisis financiero) ----------
 * Un dibujo de la montaña con lo de cada bolso y, al lado, cada bolsillo frente a su tope o su meta del periodo
 * (los del mes por los meses del informe). Usa lo que se anotó día a día: nada se llena dos veces. */
/** La montaña del informe: una cordillera plana en grises, con su cara de luz y su cara de sombra, y un sendero burdeos que sube
 *  por cinco campamentos (de la base, Ingresos, a la cumbre, Dar) hasta la bandera. Igual en Android e iPhone
 *  (assets/informe/montana.svg se genera desde aquí). bolsos: [{t, nombre, v, color}] en el orden de BOLSOS (cumbre primero). */
function svgMontana(bolsos, ing) {
  // Campamentos de arriba abajo: Dar (cumbre), Inversión, Ahorro, Gastos, Ingresos
  const paradas = [[330, 46], [352, 120], [290, 184], [372, 244], [300, 300]];
  const fmtP = v => ing > 0 ? Math.round(v / ing * 100) + " % de lo que entra" : "";
  const sendero = "M262 330 " + paradas.slice().reverse().map(([x, y]) => `L${x} ${y}`).join(" ");
  return `<svg viewBox="0 0 720 344" class="mt-svg" role="img" aria-label="Tu montaña financiera: de la base, Ingresos, a la cumbre, Dar">
    <path d="M30 330 L160 176 L206 214 L250 168 L330 330 Z" fill="#E6E8E9"/><path d="M364 330 L450 204 L486 230 L524 172 L566 240 L574 330 Z" fill="#E6E8E9"/>
    <path d="M250 168 L232 196 L262 190 Z" fill="#F4F5F5"/><path d="M524 172 L510 196 L536 192 Z" fill="#F4F5F5"/>
    <path d="M88 330 L214 226 L256 262 L300 330 Z" fill="#CDD1D3"/><path d="M400 330 L466 266 L532 330 Z" fill="#CDD1D3"/>
    <path d="M140 330 L330 40 L318 330 Z" fill="#A3AAAE"/><path d="M330 40 L520 330 L318 330 Z" fill="#7A8287"/>
    <path d="M330 40 L262 144 L300 150 L276 214 L318 206 Z" fill="#B8BEC1"/><path d="M330 40 L372 150 L346 158 L392 236 L360 230 L330 40 Z" fill="#6C7479"/>
    <path d="M330 40 L318 70 L326 66 L332 76 L338 64 L344 70 Z" fill="#FFFFFF" opacity=".9"/>
    <line x1="20" x2="560" y1="330.5" y2="330.5" stroke="#CFC6B4" stroke-width="1"/>
    <path d="${sendero}" fill="none" stroke="#8A2E1D" stroke-width="2.2" stroke-dasharray="6 5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M330 41 V14" stroke="#3A3530" stroke-width="1.6" stroke-linecap="round"/><path d="M331 14 h20 l-6 6 6 6 h-20 z" fill="#8A2E1D"/>
    ${bolsos.map((b, i) => { const [x, y] = paradas[i], p = b.t === "ing" ? "la base de todo" : fmtP(b.v);
      return `<path d="M${x + 9} ${y} H568" stroke="#B9C0C3" stroke-width=".8" stroke-dasharray="2 3"/><circle cx="${x}" cy="${y}" r="6" fill="#FFFFFF" stroke="${b.color}" stroke-width="3"/>
        <text x="580" y="${y - 7}" class="mt-n">${esc(b.nombre)}</text><text x="580" y="${y + 12}" class="mt-v">${plata(b.v)}</text>
        <text x="580" y="${y + 26}" class="mt-p">${p}</text>`; }).join("")}
  </svg>`;
}
window.montanaInforme = function (meses) {
  const n = Math.max(1, meses.length);
  const s = sumar(diasConMovs().filter(f => meses.some(m => f.startsWith(m))).flatMap(movsDe));
  const tp = topesFin(), reserva = cuotaReserva();
  const topeDe = (t, c) => (tp[t + ":" + c] || (t === "aho" && c === "reserva" ? reserva : 0)) * n;
  const COL = { ing: "#2E5E47", gas: "#7E3B2B", aho: "#3E6680", inv: "#6B587F", gen: "#B07A4A" };
  const svg = svgMontana(BOLSOS.map(([t, nombre]) => ({ t, nombre, v: s[t] || 0, color: COL[t] })), s.ing || 0);
  const pct = (v, t) => t ? Math.round(v / t * 100) : null;
  // Una sola tabla, en el orden de la montaña (de la base a la cumbre): cada bolso con su total y debajo sus bolsillos
  const ingT = s.ing || 0, deIng = v => ingT ? Math.round(v / ingT * 100) + " %" : "";
  const bloques = BOLSOS.slice().reverse().map(([t, nombre, papel]) => {
    const filas = categorias(t, true).map(([c, nm]) => ({ nm, v: s.cat[t + ":" + c] || 0, tope: topeDe(t, c) })).filter(z => z.v || z.tope).sort((a, b) => b.v - a.v);
    if (!filas.length) return "";
    const esG = t === "gas";
    return `<tbody class="mt-grupo"><tr class="mt-g"><th><i style="background:${COL[t]}"></i>${nombre} <small>${papel}</small></th><td class="n">${plata(s[t] || 0)}</td><td class="n">${t === "ing" ? "" : deIng(s[t] || 0)}</td><td></td><td></td></tr>
      ${filas.map(z => { const p = pct(z.v, z.tope), mal = esG && p != null && p > 100, ojo = esG && p != null && p >= 80 && p <= 100;
        return `<tr><td>${esc(z.nm)}</td><td class="n">${plata(z.v)}</td><td class="n suave">${deIng(z.v)}</td><td class="n suave">${z.tope ? `${esG ? "tope" : "meta"} ${plata(z.tope)}` : ""}</td>
          <td class="mt-bar">${p != null ? `<span><i style="width:${Math.min(100, p)}%;background:${mal ? "#B3261E" : ojo ? "#B7791F" : esG ? "#4C7A5A" : "#86683A"}"></i></span><em class="${mal ? "mal" : ""}">${p} %</em>` : ""}</td></tr>`; }).join("")}</tbody>`;
  }).join("");
  const tablaBolsos = bloques ? `<table class="mt-tabla"><thead><tr><th>Bolso y bolsillo</th><th class="n">Monto</th><th class="n">De lo que entra</th><th class="n">Tope o meta</th><th>Avance</th></tr></thead>${bloques}</table>` : "";
  const an = anualesFin();
  const anuales = an.length ? `<div class="mt-anu"><h4>Gastos de una vez al año</h4><p>Al año suman <b>${plata(an.reduce((a, z) => a + z.m, 0))}</b>: apartar <b>${plata(reserva)}</b> cada mes en la Reserva del año.</p>
    <table class="mt-t"><tbody>${an.map(z => `<tr><td>${esc(z.n)}</td><td class="suave">${MESES[z.mes - 1]}</td><td class="n">${plata(z.m)}</td><td class="n">${plata(z.m / 12)} al mes</td></tr>`).join("")}</tbody></table></div>` : "";
  return `<p>Tu dinero sube por etapas: <b>Ingresos</b> es la base, <b>Gastos</b> te sostiene, el <b>Ahorro</b> te protege, la <b>Inversión</b> te hace crecer y <b>Dar</b> es la cumbre: compartir lo logrado. Cada bolsillo se compara con su tope (gastos) o su meta${n > 1 ? `, por ${n} meses` : ""}.</p>
    ${pagateHtml(s, true)}${svg}${tablaBolsos || `<p class="vacio">Aún no hay movimientos en este periodo.</p>`}${anuales}`;
};
window.cssMontanaInforme = `.mt-svg{display:block;width:100%;max-width:720px;height:auto;margin:6px auto 16px;break-inside:avoid}
  .mt-n{font:600 10.5px Roboto,sans-serif;letter-spacing:.12em;text-transform:uppercase;fill:#6A7478}.mt-v{font:500 16px "Roboto Serif",Georgia,serif;fill:#1D2427;font-variant-numeric:tabular-nums}.mt-p{font:400 10.5px Roboto,sans-serif;fill:#8A9498}
  .mt-tabla{width:100%;border-collapse:collapse;font-size:12.5px;margin:0 0 6px}.mt-tabla thead th{text-align:left;font:600 11px Roboto,sans-serif;letter-spacing:.06em;text-transform:uppercase;color:#6A7478;border-bottom:1.5px solid #CFC6B4;padding:6px}
  .mt-tabla td,.mt-tabla th{padding:5px 6px}.mt-tabla .n{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}.mt-tabla .suave{color:#5A666B}
  .mt-grupo{break-inside:avoid}.mt-grupo tr:not(.mt-g) td{border-bottom:1px solid #EEF1F2}.mt-grupo tr:not(.mt-g) td:first-child{padding-left:24px}
  .mt-g th,.mt-g td{padding-top:14px;border-bottom:1px solid #DCE2E4;font-weight:600}.mt-g th{font:600 14px "Roboto Serif",Georgia,serif;text-align:left;white-space:nowrap}
  .mt-g i{display:inline-block;width:10px;height:10px;border-radius:50%;margin-right:8px}.mt-g small{font:400 11.5px Roboto,sans-serif;color:#5A666B;margin-left:4px}
  .mt-bolso{break-inside:avoid;margin:0 0 12px}.mt-bolso h4{display:flex;align-items:center;gap:8px;margin:0 0 4px;font:600 14px "Roboto Serif",Georgia,serif}
  .mt-bolso h4 i{width:10px;height:10px;border-radius:50%}.mt-bolso h4 small{font:400 11.5px Roboto,sans-serif;color:#5A666B}.mt-bolso h4 b{margin-left:auto;font:600 13px Roboto,sans-serif}
  .mt-t{width:100%;border-collapse:collapse;font-size:12.5px}.mt-t td{padding:4px 6px;border-bottom:1px solid #EEF1F2}.mt-t .n{text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap}.mt-t .suave{color:#5A666B}
  .mt-bar{width:140px;white-space:nowrap}.mt-bar span{display:inline-block;width:72px;height:6px;border-radius:9px;background:#EEF1F2;vertical-align:middle;overflow:hidden}.mt-bar i{display:block;height:100%}
  .mt-bar em{font-style:normal;font-size:11.5px;margin-left:6px;color:#5A666B}.mt-bar em.mal{color:#B3261E;font-weight:600}
  .mt-anu{break-inside:avoid;margin-top:10px;padding:12px 14px;border-radius:12px;background:#FBF6EC}.mt-anu h4{margin:0 0 4px;font:600 14px "Roboto Serif",Georgia,serif}.mt-anu p{margin:0 0 6px}
  .bol-pagate{break-inside:avoid;margin:0 0 14px;padding:12px 14px;border-radius:12px;border:1px solid #DCCBA8;background:#FBF6EC;display:grid;gap:5px}
  .bol-pagate .bp-cab{display:flex;justify-content:space-between;font:600 14px "Roboto Serif",Georgia,serif}.bol-pagate p{margin:0;color:#5A666B;font-size:12.5px}
  .bp-escala{list-style:none;margin:2px 0;padding:0;display:grid;grid-template-columns:repeat(4,1fr);gap:6px}.bp-escala li{border:1px solid #DCCBA8;border-radius:10px;padding:5px 8px;display:grid;font-size:12px;background:#fff}
  .bp-escala li b{font-size:12.5px}.bp-escala li.tuyo{border-color:#86683A;box-shadow:0 0 0 1px #86683A}.bp-escala li.ok{background:#E3F2E9}.bp-escala svg{display:none}.bp-dato{color:#1D2427!important}
  .bol-pagate .bl-barra{display:block;height:6px;border-radius:9px;background:#EEF1F2;overflow:hidden}.bol-pagate .bl-barra i{display:block;height:100%;background:#86683A}.bol-pagate small{font-size:12px}
  @media (max-width:640px){.mt-tabla th:nth-child(3),.mt-tabla td:nth-child(3){display:none}}`;
