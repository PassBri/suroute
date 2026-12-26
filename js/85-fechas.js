"use strict";
/* Fechas de inicio y fin de la cumbre (propósito), de cada meta del año y de cada sub-meta (igual que la app Android y la de iPhone).
 * · Cumbre y meta: campos fechaInicio / fechaFin del documento, en milisegundos UTC (los mismos que ya usa Android).
 * · Sub-metas: respuesta "fechas:<p|a>:<id>" del libro "metas" con {"<línea>": {"i": "AAAA-MM-DD", "f": "AAAA-MM-DD"}}. */
const Fechas = {
  WB: "metas",
  letra: tipo => tipo === "proposito" ? "p" : "a",
  clave(tipo, id) { return `fechas:${this.letra(tipo)}:${id}`; },
  /** ms UTC ⇄ "AAAA-MM-DD" */
  aIso: ms => (ms == null || ms === "" || isNaN(Number(ms))) ? "" : new Date(Number(ms)).toISOString().slice(0, 10),
  deIso: s => /^\d{4}-\d{2}-\d{2}$/.test(s || "") ? Date.UTC(+s.slice(0, 4), +s.slice(5, 7) - 1, +s.slice(8, 10)) : null,
  corto(iso, conAnio) {
    if (!iso) return "";
    const [a, m, d] = iso.split("-").map(Number);
    return `${d} ${MES_C[m - 1]}${conAnio ? ` ${a}` : ""}`;
  },
  /** "3 feb – 30 abr 2027" (el año solo cuando hace falta) */
  rango(i, f) {
    if (!i && !f) return "";
    const ai = i && i.slice(0, 4), af = f && f.slice(0, 4), mismo = ai && af && ai === af;
    if (i && f) return `${this.corto(i, !mismo)} – ${this.corto(f, true)}`;
    return i ? `Desde ${this.corto(i, true)}` : `Hasta ${this.corto(f, true)}`;
  },
  /** Las fechas sugeridas al abrir sin fechas: el año de la meta o los años de la cumbre. */
  sugerido(tipo, o) {
    if (tipo === "meta_anio") return [`${o.anio}-01-01`, `${o.anio}-12-31`];
    const r = typeof aniosDeCumbre === "function" ? aniosDeCumbre(o) : { ini: new Date().getFullYear(), fin: new Date().getFullYear() + (o.horizonte || 5) - 1 };
    return [`${r.ini}-01-01`, `${r.fin}-12-31`];
  },
  subs(tipo, id) {
    try { const v = JSON.parse(respuesta(this.clave(tipo, id)) || "{}"); return v && typeof v === "object" && !Array.isArray(v) ? v : {}; }
    catch { return {}; }
  },
  guardarSubs(tipo, id, v) {
    const limpio = {};
    for (const [k, x] of Object.entries(v)) if (x && (x.i || x.f)) limpio[k] = { ...(x.i ? { i: x.i } : {}), ...(x.f ? { f: x.f } : {}) };
    return responder(this.WB, this.clave(tipo, id), Object.keys(limpio).length ? JSON.stringify(limpio) : "");
  },
  /** Al quitar la sub-meta i (y subir las de abajo), sus fechas se van y las de abajo suben un número. */
  async quitarSub(tipo, id, i) {
    const v = this.subs(tipo, id); if (!Object.keys(v).some(k => Number(k) >= i)) return;
    const nuevo = {};
    for (const [k, x] of Object.entries(v)) { const n = Number(k); if (n < i) nuevo[n] = x; else if (n > i) nuevo[n - 1] = x; }
    await this.guardarSubs(tipo, id, nuevo);
  },
};
window.Fechas = Fechas;

if (window.Sincro) {
  const base = Sincro.ponerLinea.bind(Sincro);
  Sincro.ponerLinea = async function (tipo, id, i, texto) {
    const campo = tipo === "meta_anio" ? "subMetas" : "metasEspecificas";
    const antes = Sincro.lineas(Store.get(tipo, id)?.[campo]).length;
    await base(tipo, id, i, texto);
    if (Sincro.lineas(Store.get(tipo, id)?.[campo]).length < antes) await Fechas.quitarSub(tipo, Number(id), i);
  };
}

/** El panel abierto (uno a la vez): "tipo|id" para la cumbre o la meta, "tipo|id|línea" para una sub-meta. */
const fechasAbierto = () => estado.fechasAbierto || "";

function panelFechas(arg, i, f, sug) {
  return `<div class="fx-panel" role="group" aria-label="Fechas de inicio y fin">
    <label class="fx-campo"><span>Inicio</span><input type="date" value="${i || ""}" max="${f || ""}" data-acc-change="fechaPoner" data-arg="${arg}|i"></label>
    <label class="fx-campo"><span>Fin</span><input type="date" value="${f || ""}" min="${i || ""}" data-acc-change="fechaPoner" data-arg="${arg}|f"></label>
    <div class="fx-acc">${!i && !f ? `<button class="btn mini" data-acc="fechaSugerida" data-arg="${arg}|${sug[0]}|${sug[1]}">${ic("calendario")} Usar ${esc(Fechas.rango(sug[0], sug[1]))}</button>` : ""}
      ${i || f ? `<button class="btn mini" data-acc="fechaQuitar" data-arg="${arg}">Quitar fechas</button>` : ""}
      <button class="btn mini oro" data-acc="fechaAbrir" data-arg="">Listo</button></div>
  </div>`;
}

/** El ícono de fechas de la cumbre o de la meta, con su rango; al tocarlo se abren inicio y fin. */
window.fechasHtml = function (tipo, o) {
  const arg = `${tipo}|${o.id}`, i = Fechas.aIso(o.fechaInicio), f = Fechas.aIso(o.fechaFin), abierto = fechasAbierto() === arg;
  const txt = Fechas.rango(i, f);
  return `<div class="fx${abierto ? " abierto" : ""}">
    <button class="fx-chip${txt ? " con" : ""}" data-acc="fechaAbrir" data-arg="${arg}" aria-expanded="${abierto}" title="Fechas de inicio y fin">
      ${ic("calendario")}<span>${txt ? esc(txt) : "Inicio y fin"}</span></button>
    ${abierto ? panelFechas(arg, i, f, Fechas.sugerido(tipo, o)) : ""}</div>`;
};

/** El ícono de fechas de una sub-meta (va en su fila) y, debajo de la fila, su panel cuando está abierto. */
window.fechaSubBtn = function (tipo, o, n, texto) {
  const x = Fechas.subs(tipo, o.id)[n] || {}, txt = Fechas.rango(x.i, x.f), arg = `${tipo}|${o.id}|${n}`;
  return `<button class="sm-fecha${txt ? " con" : ""}" data-acc="fechaAbrir" data-arg="${arg}" aria-expanded="${fechasAbierto() === arg}" aria-label="Fechas de: ${esc(texto)}${txt ? ` (${esc(txt)})` : ""}" title="${txt ? esc(txt) : "Poner inicio y fin"}">${ic("calendario")}${txt ? `<small>${esc(txt)}</small>` : ""}</button>`;
};
window.fechaSubPanel = function (tipo, o, n) {
  const arg = `${tipo}|${o.id}|${n}`; if (fechasAbierto() !== arg) return "";
  const x = Fechas.subs(tipo, o.id)[n] || {};
  // Sugerencia: dentro de las fechas de su meta (o del año de la meta)
  const padre = [Fechas.aIso(o.fechaInicio), Fechas.aIso(o.fechaFin)], sug = Fechas.sugerido(tipo, o);
  return `<div class="sm-fx">${panelFechas(arg, x.i, x.f, [padre[0] || sug[0], padre[1] || sug[1]])}</div>`;
};

async function ponerFechas(arg, i, f) {
  const [tipo, id, n] = arg.split("|");
  if (i && f && f < i) { toast("El fin va después del inicio"); pintarDetalle(); return; }
  if (n === undefined) {
    const o = Store.get(tipo, id); if (!o) return;
    await Store.guardar(tipo, { ...o, fechaInicio: Fechas.deIso(i), fechaFin: Fechas.deIso(f) });
  } else {
    const v = Fechas.subs(tipo, id); v[n] = { i, f };
    await Fechas.guardarSubs(tipo, id, v);
  }
  pintarDetalle(); pintarLista();
}
function fechasDe(arg) {
  const [tipo, id, n] = arg.split("|");
  if (n === undefined) { const o = Store.get(tipo, id) || {}; return [Fechas.aIso(o.fechaInicio), Fechas.aIso(o.fechaFin)]; }
  const x = Fechas.subs(tipo, id)[n] || {}; return [x.i || "", x.f || ""];
}
ACC.fechaAbrir = (_, arg) => { estado.fechasAbierto = fechasAbierto() === arg ? "" : arg; pintarDetalle(); };
ACC.fechaPoner = (el, arg) => {
  const k = arg.slice(-1), base = arg.slice(0, -2), [i, f] = fechasDe(base);
  ponerFechas(base, k === "i" ? el.value : i, k === "f" ? el.value : f);
};
ACC.fechaSugerida = (_, arg) => { const p = arg.split("|"), f = p.pop(), i = p.pop(); ponerFechas(p.join("|"), i, f); };
ACC.fechaQuitar = (_, arg) => { estado.fechasAbierto = ""; ponerFechas(arg, "", ""); };
