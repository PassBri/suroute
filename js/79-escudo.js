"use strict";
/* ======================================================================
 * Escudo de protección financiera. Igual que Android (Escudo.kt) e iPhone (EscudoVista.swift). Reglas fijas, sin IA.
 * Libros: Ascenso financiero («Protección financiera» y «Prevención de estafas») y Cima financiera («Primeros auxilios»).
 *  · Tu escudo: 14 protecciones en 5 capas. Tres se miden con las cifras (fondo ≥ 3 meses, cuotas ≤ 30 %, nada sobre la
 *    usura); las demás las marca la persona (sí, no, no aplica). Porcentaje = sí ÷ las que aplican («en camino» vale ½).
 *  · Mapa de riesgos, plan de continuidad (meses que aguanta con el presupuesto de supervivencia y su plan B),
 *    detector de estafas (7 señales del libro) y primeros auxilios (plan de 4 semanas del libro).
 *  · Se guarda en "fin#escudo" { items: { clave: "si" | "no" | "na" }, planB } y "fin#auxilios" [índices hechos].
 * ====================================================================== */
(() => {
  const T = () => window.ESCUDO || {};
  const CLAVE = "fin#escudo", AUX = "fin#auxilios";
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const leerJ = (k, def) => { try { return JSON.parse(respuesta(k) || "") ?? def; } catch { return def; } };
  const datos = () => { const d = leerJ(CLAVE, {}); return { items: d.items || {}, planB: d.planB || "" }; };
  const guardar = d => responder(ASC.WB, CLAVE, JSON.stringify(d));

  /** El estado de cada protección, los riesgos y la continuidad, con las cifras de los últimos 12 meses. */
  function escudoFin() {
    const t = T(), d = datos(), r = window.saludDe ? saludDe("") : null, hay = !!(r && r.s?.ing > 0);
    const ind = k => r?.indLibro?.find(x => x.k === k) || {};
    const cob = ind("cobertura").v, carga = ind("carga").v, costo = ind("costo").color, margen = ind("margen").color;
    const auto = {
      fondo: !hay || cob == null ? null : cob >= 3 ? "si" : cob >= 1 ? "parcial" : "no",
      carga: !hay || carga == null ? null : carga <= 0.3 ? "si" : "no",
      usura: !hay || !costo ? null : costo !== "rojo" ? "si" : "no",
    };
    const items = (t.lista || []).map(([k, capa, esAuto, puedeNa]) => ({ k, capa, esAuto, puedeNa, v: esAuto ? auto[k] : d.items[k] || "" }));
    const cuentan = items.filter(x => x.v !== "na" && !(x.esAuto && x.v == null));
    const pts = cuentan.reduce((a, x) => a + (x.v === "si" ? 1 : x.v === "parcial" ? 0.5 : 0), 0);
    const pct = cuentan.length ? Math.round(pts / cuentan.length * 100) : 0;
    // Riesgos
    const v = k => items.find(x => x.k === k)?.v;
    const cats = Object.entries(r?.s?.cat || {}).filter(([k]) => k.startsWith("ing:")).map(([, m]) => m);
    const mayor = hay && cats.length ? Math.max(...cats) / r.s.ing : 0;
    const R = [];
    if (hay && cob != null && cob < 1) R.push(["sinfondo", "alto"]);
    if (margen === "rojo") R.push(["deficit", "alto"]);
    if (costo === "rojo") R.push(["usura", "alto"]);
    if (carga != null && carga > 0.35) R.push(["carga", "alto"]); else if (carga != null && carga > 0.3) R.push(["carga", "medio"]);
    if (mayor >= 0.9) R.push(["unafuente", "medio"]);
    if (v("salud") === "no") R.push(["salud", "alto"]);
    if (v("vida") === "no") R.push(["vida", "medio"]);
    if (v("bienes") === "no") R.push(["bienes", "medio"]);
    if (["dospasos", "alertas", "claves"].some(k => v(k) === "no")) R.push(["digital", "medio"]);
    const riesgos = [...R.filter(x => x[1] === "alto"), ...R.filter(x => x[1] === "medio")];
    const crisis = riesgos.some(([k]) => k === "deficit" || k === "sinfondo");
    return { items, pct, cuentan: cuentan.length, riesgos, hay, cob, gastosMin: r?.gastosMin || 0, planB: d.planB, crisis };
  }
  window.escudoFin = escudoFin;

  function senalesHtml(t) {
    const marcadas = estado.escudoSen || [];
    const n = marcadas.length;
    const veredicto = n === 0 ? t.estOk : n === 1 ? t.estUna : fmt(t.estAlerta, { n });
    return `<div class="esc-sen">${t.senales.map((s, i) => `<label><input type="checkbox" data-acc-change="escudoSenal" data-arg="${i}" ${marcadas.includes(i) ? "checked" : ""}> ${esc(s)}</label>`).join("")}</div>
      <p class="esc-ver ${n ? "alerta" : ""}" id="esc-veredicto" aria-live="polite">${esc(veredicto)}</p>`;
  }

  DET["finanzas.escudo"] = () => {
    const t = T(); if (!t.items) return cab(av(ic("escudo"), "var(--oro)"), "Escudo de protección", "") + cuerpo(hoja(`<p class="vacio-mini">Cargando…</p>`));
    const e = escudoFin(), hechos = leerJ(AUX, []);
    const banda = e.pct < 40 ? t.b0 : e.pct < 75 ? t.b1 : t.b2;
    const estadoTxt = x => x.v === "si" ? t.si : x.v === "parcial" ? t.parcial : x.v === "no" ? t.no : x.v === "na" ? t.na : "";
    const fila = x => {
      const [tit, por] = t.items[x.k];
      const ctrl = x.esAuto
        ? `<span class="esc-auto ${x.v || "nd"}">${x.v == null ? esc(t.sinDatos) : `${esc(estadoTxt(x))} · ${esc(t.auto)}`}</span>`
        : `<div class="segmentos esc-seg" role="group" aria-label="${esc(tit)}">${[["si", t.si], ["no", t.no], ...(x.puedeNa ? [["na", t.na]] : [])].map(([k, n]) =>
            `<button type="button" data-acc="escudoMarcar" data-arg="${x.k}|${k}" aria-pressed="${x.v === k}">${esc(n)}</button>`).join("")}</div>`;
      return `<li class="esc-item ${x.v || "nd"}"><div><b>${esc(tit)}</b><small>${esc(por)}</small></div>${ctrl}</li>`;
    };
    const capas = (t.orden || []).map(c => `<h4 class="esc-capa">${esc(t.capas[c])}</h4><ul class="esc-lista">${e.items.filter(x => x.capa === c).map(fila).join("")}</ul>`).join("");
    const meses = e.cob == null ? "" : e.cob < 1 ? t.menosMes : fmt(t.meses, { n: e.cob.toLocaleString("es-CO", { maximumFractionDigits: 1 }) });
    let semanas = "", i = 0;
    [4, 4, 4].forEach((n, s) => { semanas += `<h4 class="esc-capa">${esc(t.semanas[s])}</h4><ul class="esc-aux">`;
      for (let j = 0; j < n; j++, i++) semanas += `<li><label><input type="checkbox" data-acc-change="escudoAux" data-arg="${i}" ${hechos.includes(i) ? "checked" : ""}> ${esc(t.aux[i])}</label></li>`;
      semanas += "</ul>"; });
    return cab(av(ic("escudo"), "var(--oro)"), esc(t.t), esc(t.d)) + cuerpo(
      hoja(`<div class="esc-cab"><div class="intel-aro" style="--p:${e.pct / 100}"><b>${e.pct}</b><small>%</small></div>
          <div><h3 style="margin:0">${esc(t.escT)}</h3><p class="intel-banda" style="margin:4px 0">${esc(banda)}</p><p class="suave" style="margin:0;font-size:13px">${esc(t.escD)}</p></div></div>${capas}
          <p class="suave intel-nota">${esc(t.ref)}</p>`) +
      hoja(`<h3 style="margin-top:0">${esc(t.mapaT)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.mapaD)}</p>${e.riesgos.length
        ? `<ul class="esc-riesgos">${e.riesgos.map(([k, n]) => `<li class="${n}"><span class="sem sem-${n === "alto" ? "rojo" : "amarillo"}">${esc(t[n])}</span><div><b>${esc(t.riesgos[k][0])}</b><small>${esc(t.riesgos[k][1])}</small></div></li>`).join("")}</ul>`
        : `<p style="margin:0">${esc(t.sinRiesgos)}</p>`}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.contT)}</h3><p style="margin:0 0 10px">${e.hay && e.cob != null ? esc(fmt(t.contD, { m: meses, g: plata(Math.round(e.gastosMin)) })) : esc(t.contSin)}</p>
        <form data-form="escudoPlanB"><label class="campo"><span>${esc(t.planB)}</span><textarea name="texto" rows="2" maxlength="400" placeholder="${esc(t.planBPh)}">${esc(e.planB)}</textarea></label>
        <div class="botones"><button class="btn" type="submit">${esc(t.guardar)}</button></div></form>`) +
      hoja(`<h3 style="margin-top:0">${esc(t.estT)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.estD)}</p><div id="esc-senales">${senalesHtml(t)}</div>`) +
      hoja(`<details class="esc-auxd"${e.crisis ? " open" : ""}><summary><h3 style="display:inline;margin:0">${esc(t.auxT)}</h3> <small class="suave">${esc(fmt(t.auxHechos, { n: hechos.length }))}</small></summary>
        <p class="suave" style="margin:8px 0">${esc(t.auxD)}</p>${semanas}<p class="suave intel-nota">${esc(t.auxNota)} ${esc(t.auxRef)}</p></details>`),
      "max-width:760px");
  };

  window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
    escudoPlanB(form, datos_, texto) { const d = datos(); d.planB = texto.slice(0, 400); guardar(d); toast(T().guardar + " ✓"); },
  });
  Object.assign(ACC, {
    escudoMarcar(_, arg) { const [k, v] = arg.split("|"), d = datos(); d.items[k] = d.items[k] === v ? "" : v; if (!d.items[k]) delete d.items[k]; guardar(d); pintarDetalle(); },
    escudoAux(el, arg) { const i = Number(arg), l = leerJ(AUX, []).filter(x => x !== i); if (el.checked) l.push(i); responder(ASC.WB, AUX, JSON.stringify(l.sort((a, b) => a - b))); },
    escudoSenal(el, arg) { const i = Number(arg), l = (estado.escudoSen || []).filter(x => x !== i); if (el.checked) l.push(i); estado.escudoSen = l;
      const c = document.getElementById("esc-senales"); if (c) { c.innerHTML = senalesHtml(T()); c.querySelector(`input[data-arg="${i}"]`)?.focus(); } },
  });
  window.escudoResumen = () => { const e = escudoFin(); return e.cuentan ? fmt(T().resumen, { n: e.pct }) : T().resumenSin; };
})();
