"use strict";
/* ======================================================================
 * Tu camino de ingresos (libro Camino financiero). Igual que Android (Ingresos.kt) e iPhone (IngresosVista.swift).
 * Reglas fijas, sin IA.
 *  · El valor de tu hora: ingreso de trabajo al mes (últimos 12 meses, sin lo pasivo) ÷ horas al mes (horas a la
 *    semana × 52 ÷ 12). Con el valor que quieres: cuánto ganarías al mes y la diferencia.
 *  · Inventario de habilidades (las 9 preguntas del libro), mapa de ingresos por categoría (activo o pasivo),
 *    los tres caminos para un micronegocio con tu idea y el plan de 90 días para aumentar tus ingresos.
 *  · Se guarda en "fin#ingresos" { horas, meta, inv: [[3], [3], [3]], tipo (0–2 o -1), idea, plan: [índices] }.
 * ====================================================================== */
(() => {
  const T = () => window.INGRESOS || {};
  const CLAVE = "fin#ingresos";
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const leer = () => { try { const d = JSON.parse(respuesta(CLAVE) || "{}") || {}; return { horas: Number(d.horas) || 48, meta: Number(d.meta) || 0, inv: Array.isArray(d.inv) ? d.inv : [], tipo: Number.isInteger(d.tipo) ? d.tipo : -1, idea: d.idea || "", plan: Array.isArray(d.plan) ? d.plan : [] }; } catch { return { horas: 48, meta: 0, inv: [], tipo: -1, idea: "", plan: [] }; } };
  const guardar = d => responder(ASC.WB, CLAVE, JSON.stringify(d));

  /** El valor de la hora y las fuentes de ingreso, con los últimos 12 meses. */
  function ingresosFin() {
    const d = leer(), r = window.saludDe ? saludDe("") : null, n = r?.nMeses || 1;
    const cats = Object.entries(r?.s?.cat || {}).filter(([k, v]) => k.startsWith("ing:") && v > 0).map(([k, v]) => ({ c: k.slice(4), m: v / n })).sort((a, b) => b.m - a.m);
    const total = cats.reduce((a, x) => a + x.m, 0), trabajo = cats.filter(x => x.c !== "pasivo").reduce((a, x) => a + x.m, 0);
    const horasMes = d.horas * 52 / 12, vh = horasMes > 0 && trabajo > 0 ? trabajo / horasMes : 0;
    return { d, cats, total, trabajo, horasMes, vh };
  }
  window.ingresosFin = ingresosFin;

  function metaHtml(t, e) {
    if (!(e.d.meta > 0 && e.horasMes > 0)) return "";
    const m = e.d.meta * e.horasMes;
    return `<p style="margin:8px 0 4px"><b>${esc(fmt(t.vhMetaRes, { v: plata(Math.round(e.d.meta)), m: plata(Math.round(m)), d: plata(Math.round(Math.max(0, m - e.trabajo))) }))}</b></p><p class="suave" style="margin:0;font-size:13px">${esc(t.vhPor)}</p>`;
  }

  DET["finanzas.ingresos"] = () => {
    const t = T(); if (!t.t) return cab(av(ic("crecer"), "var(--oro)"), "Tu camino de ingresos", "") + cuerpo(hoja(`<p class="vacio-mini">Cargando…</p>`));
    const e = ingresosFin(), d = e.d;
    const inv = t.grupos.map((g, i) => `<h4 class="esc-capa">${esc(g)}</h4>${t.preguntas[i].map((q, j) =>
      `<label class="campo"><span>${esc(q)}</span><textarea rows="2" maxlength="300" data-acc-change="ingInv" data-arg="${i}|${j}">${esc(d.inv[i]?.[j] || "")}</textarea></label>`).join("")}`).join("");
    const nombreCat = c => (typeof catDe === "function" ? catDe("ing", c)?.[1] : "") || c;
    const mapa = !e.cats.length ? `<p class="suave" style="margin:0">${esc(t.mapaSin)}</p>`
      : `<ul class="ing-mapa">${e.cats.map(x => `<li><div><b>${esc(nombreCat(x.c))}</b><small>${esc(x.c === "pasivo" ? t.pasivo : t.activo)}</small></div><span class="ing-barra"><i style="width:${Math.max(3, x.m / e.total * 100)}%" class="${x.c === "pasivo" ? "pas" : ""}"></i></span><b class="ing-v">${plata(Math.round(x.m))}<small>${Math.round(x.m / e.total * 100)} %</small></b></li>`).join("")}</ul>
        ${e.cats[0].m / e.total >= 0.9 ? `<p class="esc-ver alerta">${esc(t.mapaUna)}</p>` : ""}`;
    let pasos = "", k = 0;
    t.fases.forEach((f, i) => { pasos += `<h4 class="esc-capa">${esc(f)}</h4><ul class="esc-aux">`;
      for (let j = 0; j < 3; j++, k++) pasos += `<li><label><input type="checkbox" data-acc-change="ingPaso" data-arg="${k}" ${d.plan.includes(k) ? "checked" : ""}> ${esc(t.pasos[k])}</label></li>`;
      pasos += "</ul>"; });
    return cab(av(ic("crecer"), "var(--oro)"), esc(t.t), esc(t.d)) + cuerpo(
      hoja(`<h3 style="margin-top:0">${esc(t.vhT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.vhD)}</p>
        <div class="intel-campos"><label class="campo"><span>${esc(t.vhHoras)}</span><input inputmode="decimal" value="${d.horas}" data-acc-change="ingHoras"></label>
          <label class="campo"><span>${esc(t.vhMeta)}</span><input inputmode="numeric" value="${d.meta ? esc(plata(d.meta)) : ""}" placeholder="${plata(25000)}" data-acc-change="ingMeta"></label></div>
        ${e.trabajo > 0 ? `<p class="suave" style="margin:10px 0 4px;font-size:13px">${esc(fmt(t.vhIng, { x: plata(Math.round(e.trabajo)) }))}</p><p class="ing-hora">${esc(fmt(t.vhRes, { v: plata(Math.round(e.vh)) }))}</p>${metaHtml(t, e)}`
          : `<p class="suave" style="margin:10px 0 0">${esc(t.vhSin)}</p>`}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.mapaT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.mapaD)}</p>${mapa}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.invT)}</h3><p class="suave" style="margin:0">${esc(t.invD)}</p>${inv}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.negT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.negD)}</p>
        <div class="ing-neg" role="radiogroup" aria-label="${esc(t.negT)}">${t.neg.map(([n, q, ej], i) => `<button type="button" role="radio" aria-checked="${d.tipo === i}" class="metodo-deuda" data-acc="ingTipo" data-arg="${i}">
          <span class="md-cab"><b>${esc(n)}</b>${d.tipo === i ? ic("check") : ""}</span><span class="md-idea">${esc(q)}</span><span class="md-res">${esc(ej)}</span></button>`).join("")}</div>
        <label class="campo" style="margin-top:12px"><span>${esc(t.idea)}</span><textarea rows="2" maxlength="300" placeholder="${esc(t.ideaPh)}" data-acc-change="ingIdea">${esc(d.idea)}</textarea></label>`) +
      hoja(`<h3 style="margin-top:0">${esc(t.planT)} <small class="suave" style="font-weight:400">${esc(fmt(t.hechos, { n: d.plan.length }))}</small></h3><p class="suave" style="margin:0">${esc(t.planD)}</p>${pasos}
        <p class="suave intel-nota">${esc(t.ref)}</p>`),
      "max-width:760px");
  };

  const cambiar = f => { const d = leer(); f(d); guardar(d); };
  Object.assign(ACC, {
    ingHoras(el) { const v = Math.min(120, Math.max(1, Number(String(el.value).replace(",", ".")) || 48)); cambiar(d => { d.horas = v; }); pintarDetalle(); },
    ingMeta(el) { const v = Math.abs(montoFin(el.value)); cambiar(d => { d.meta = v; }); pintarDetalle(); },
    ingInv(el, arg) { const [i, j] = arg.split("|").map(Number); cambiar(d => { while (d.inv.length < 3) d.inv.push([]); d.inv[i][j] = el.value.trim().slice(0, 300); }); },
    ingTipo(_, v) { cambiar(d => { d.tipo = d.tipo === Number(v) ? -1 : Number(v); }); pintarDetalle(); },
    ingIdea(el) { cambiar(d => { d.idea = el.value.trim().slice(0, 300); }); toast(T().guardado); },
    ingPaso(el, arg) { const k = Number(arg); cambiar(d => { d.plan = d.plan.filter(x => x !== k); if (el.checked) d.plan.push(k); d.plan.sort((a, b) => a - b); }); },
  });
  window.ingresosResumen = () => { const e = ingresosFin(); return e.vh > 0 ? fmt(T().resumen, { v: plata(Math.round(e.vh)) }) : T().resumenSin; };
})();
