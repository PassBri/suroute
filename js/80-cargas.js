"use strict";
/* ======================================================================
 * Semáforo de crédito (libro Cargas financieras), dentro de «Salir de deudas». Igual que Android (Cargas.kt) e
 * iPhone (CargasVista.swift). Reglas fijas, sin IA. No reemplaza nada del plan de deudas: lo completa.
 *  · Cada deuda con su color por la tasa E.A. (verde hasta 20 %, amarillo hasta la usura, rojo sobre la usura; los
 *    mismos cortes del indicador «Costo de la deuda» del libro Cima financiera), su tipo (buena o mala) y sus
 *    meses de cuota (saldo ÷ mínimo: el índice del método Cash Flow).
 *  · La regla del 30 % aplicada a deudas (método 50/30/20 del libro), con el ingreso prudente: cuánto extra cabe.
 *  · Las 5 señales de sobreendeudamiento del libro (no se guardan).
 * ====================================================================== */
(() => {
  const T = () => window.CARGAS || {};
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const usura = () => typeof USURA_EA !== "undefined" ? USURA_EA : 29.27;
  /** El color de una deuda por su tasa efectiva anual. */
  const colorTasa = t => !(Number(t) > 0) ? "" : Number(t) <= 20 ? "verde" : Number(t) <= usura() ? "amarillo" : "rojo";
  window.colorTasaDeuda = colorTasa;

  /** La regla del 30 %: tope, mínimos de hoy y el extra que cabe. */
  function regla30(vivas) {
    const r = window.saludDe ? saludDe("") : null, ing = r?.ingPrudente || 0;
    const minimos = vivas.reduce((a, x) => a + (Number(x.minimo) || 0), 0);
    return { ing, tope: ing * 0.3, minimos, extra: Math.max(0, ing * 0.3 - minimos) };
  }
  window.regla30Deudas = regla30;

  function senalesHtml(t) {
    const m = estado.cargasSen || [], n = m.length;
    return `${t.senales.map((s, i) => `<label><input type="checkbox" data-acc-change="cargasSenal" data-arg="${i}" ${m.includes(i) ? "checked" : ""}> ${esc(s)}</label>`).join("")}
      <p class="esc-ver ${n ? "alerta" : ""}" aria-live="polite">${esc(n ? fmt(t.senAlerta, { n }) : t.senOk)}</p>`;
  }

  function semaforoHtml() {
    const t = T(); if (!t.t || !window.deudasHoy) return "";
    const vivas = deudasHoy().filter(x => x.actual > 0), d = deudasDatos();
    const filas = vivas.slice().sort((a, b) => (Number(b.tasa) || 0) - (Number(a.tasa) || 0)).map(x => {
      const c = colorTasa(x.tasa), mn = Number(x.minimo) || 0, cfi = mn > 0 ? x.actual / mn : null;
      return `<li><span class="sem ${c ? "sem-" + c : "sem-na"}">${esc(c ? t[c] : t.sinTasa)}</span><div><b>${esc(x.nombre)}</b>
        <small>${Number(x.tasa) > 0 ? `${Number(x.tasa).toLocaleString("es-CO")} % E.A. · ` : ""}${esc(x.tipo === "buena" ? t.buena : t.mala)}${cfi != null ? ` · ${esc(fmt(t.cfi, { n: cfi.toLocaleString("es-CO", { maximumFractionDigits: 1 }) }))}` : ""}</small></div></li>`;
    }).join("");
    const g = regla30(vivas);
    const regla = !(g.ing > 0) ? `<p class="suave" style="margin:0">${esc(t.reglaSin)}</p>`
      : `<p style="margin:0 0 6px">${esc(fmt(t.reglaD, { x: plata(Math.round(g.tope)) }))}</p>` + (g.minimos > g.tope
        ? `<p class="neg" style="margin:0">${esc(fmt(t.reglaPasa, { m: plata(Math.round(g.minimos)) }))}</p>`
        : `<p style="margin:0">${esc(fmt(t.reglaOk, { m: plata(Math.round(g.minimos)), e: plata(Math.round(g.extra)) }))}</p>
           ${g.extra >= 1000 && Math.abs((d.extra || 0) - Math.round(g.extra)) > 1 ? `<div class="botones"><button type="button" class="btn mini" data-acc="cargasExtra" data-arg="${Math.round(g.extra)}">${esc(fmt(t.reglaUsar, { e: plata(Math.round(g.extra)) }))}</button></div>` : ""}`);
    return hoja(`<h3 style="margin:0 0 4px">${esc(t.t)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.d)}</p>
      ${filas ? `<ul class="esc-riesgos car-lista">${filas}</ul><p class="suave" style="font-size:12.5px;margin:8px 0 0">${esc(t.cfiNota)}</p>` : ""}
      <h4 class="esc-capa">${esc(t.reglaT)}</h4>${regla}
      <h4 class="esc-capa">${esc(t.senT)}</h4><p class="suave" style="margin:0 0 4px;font-size:13px">${esc(t.senD)}</p><div class="esc-sen" id="car-senales">${senalesHtml(t)}</div>
      <p class="suave intel-nota">${esc(t.ref)}</p>`);
  }

  // Se agrega a «Salir de deudas», antes de la nota final (sin tocar el resto de la pantalla)
  const orig = DET["finanzas.deudas"];
  if (orig) DET["finanzas.deudas"] = (...a) => {
    const h = orig(...a), marca = '<p class="suave" style="font-size:13px">Cada pago';
    const i = h.lastIndexOf(marca); if (i < 0 || (window.finBloqueado && finBloqueado())) return h;
    return h.slice(0, i) + semaforoHtml() + h.slice(i);
  };

  Object.assign(ACC, {
    cargasExtra(_, v) { const d = deudasDatos(); d.extra = Number(v) || 0; guardarDeudas(d); pintarDetalle(); },
    cargasSenal(el, arg) { const i = Number(arg), l = (estado.cargasSen || []).filter(x => x !== i); if (el.checked) l.push(i); estado.cargasSen = l;
      const c = document.getElementById("car-senales"); if (c) { c.innerHTML = senalesHtml(T()); c.querySelector(`input[data-arg="${i}"]`)?.focus(); } },
  });
})();
