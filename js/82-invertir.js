"use strict";
/* ======================================================================
 * Inversiones accesibles (libro Cima financiera, «Plan de acción para inversiones accesibles»). Igual que Android
 * (Invertir.kt) e iPhone (InvertirVista.swift). Reglas fijas, sin IA. Educación financiera, no asesoría: no se nombran
 * marcas ni plataformas.
 *  · ¿Listo para invertir?: fondo de 3 meses o más (cobertura), deudas sanas (costo de la deuda en verde) y margen sin rojo.
 *  · Presupuesto: % del ingreso prudente (50/30/20 → 20 % por defecto) y una proyección de ejemplo a 5 años.
 *  · Perfil de riesgo: 4 preguntas (0–2 cada una). Suma ≤ 2 conservador, ≤ 5 moderado, si no arriesgado; si el dinero
 *    se necesita en menos de un año, conservador. Las opciones que se muestran son las de riesgo ≤ al perfil.
 *  · Plan de seis meses del libro (3 fases, 12 pasos). Se guarda en "fin#invertir" { pct, tasa, perfil: [4], plan: [] }.
 * ====================================================================== */
(() => {
  const T = () => window.INVERTIR || {};
  const CLAVE = "fin#invertir";
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const leer = () => { try { const d = JSON.parse(respuesta(CLAVE) || "{}") || {};
    return { pct: Number(d.pct) > 0 ? Number(d.pct) : 20, tasa: Number.isFinite(Number(d.tasa)) && d.tasa !== undefined ? Number(d.tasa) : 8, perfil: Array.isArray(d.perfil) ? d.perfil : [-1, -1, -1, -1], plan: Array.isArray(d.plan) ? d.plan : [] }; }
    catch { return { pct: 20, tasa: 8, perfil: [-1, -1, -1, -1], plan: [] }; } };
  const guardar = d => responder(ASC.WB, CLAVE, JSON.stringify(d));

  /** El perfil (0 conservador, 1 moderado, 2 arriesgado) o null si falta alguna respuesta. */
  function perfilDe(p) {
    if (!Array.isArray(p) || p.length < 4 || p.some(x => !(x >= 0))) return null;
    if (p[0] === 0) return 0;
    const s = p.reduce((a, b) => a + b, 0);
    return s <= 2 ? 0 : s <= 5 ? 1 : 2;
  }
  window.perfilInversion = perfilDe;

  function invertirFin() {
    const d = leer(), r = window.saludDe ? saludDe("") : null, hay = !!(r && r.s?.ing > 0);
    const ind = k => r?.indLibro?.find(x => x.k === k) || {};
    const listo = hay ? [(ind("cobertura").v ?? 0) >= 3, ind("costo").color === "verde", ind("margen").color != null && ind("margen").color !== "rojo"] : null;
    const ing = r?.ingPrudente || 0, monto = ing * d.pct / 100, rm = Math.pow(1 + d.tasa / 100, 1 / 12) - 1;
    const f5 = monto > 0 ? (rm > 0 ? monto * (Math.pow(1 + rm, 60) - 1) / rm : monto * 60) : 0;
    return { d, hay, listo, ing, monto, f5, aportado: monto * 60, ahorroHoy: ind("ahorro").v, perfil: perfilDe(d.perfil) };
  }
  window.invertirFin = invertirFin;

  DET["finanzas.invertir"] = () => {
    const t = T(); if (!t.t) return cab(av(ic("crecer"), "var(--oro)"), "Inversiones accesibles", "") + cuerpo(hoja(`<p class="vacio-mini">Cargando…</p>`));
    const e = invertirFin(), d = e.d;
    const listo = e.listo == null ? `<p class="suave" style="margin:0">${esc(t.sinDatos)}</p>`
      : `<ul class="mt-crit">${t.chk.map((c, i) => `<li class="${e.listo[i] ? "ok" : "falta"}">${e.listo[i] ? ic("check") : `<i class="mt-o" aria-hidden="true"></i>`}<span>${esc(c)}</span></li>`).join("")}</ul>
        <p class="esc-ver ${e.listo.every(Boolean) ? "" : "alerta"}">${esc(e.listo.every(Boolean) ? t.listoSi : t.listoNo)}</p>`;
    const preg = t.preg.map((q, i) => `<fieldset class="intel-q"><legend><span>${i + 1}</span>${esc(q)}</legend>${t.ops[i].map((o, j) =>
      `<label><input type="radio" name="perf${i}" ${d.perfil[i] === j ? "checked" : ""} data-acc-change="invPerfil" data-arg="${i}|${j}"> ${esc(o)}</label>`).join("")}</fieldset>`).join("");
    const p = e.perfil;
    const perfil = p == null ? "" : `<div class="inv-perfil"><b>${esc(t.perfiles[p])}</b><p>${esc(t.perfilD[p])}</p>${d.perfil[0] === 0 && d.perfil.reduce((a, b) => a + b, 0) > 2 ? `<p class="suave" style="font-size:13px">${esc(t.corto)}</p>` : ""}</div>
      <h4 class="esc-capa">${esc(t.opcT)}</h4><ul class="esc-riesgos">${t.opciones.filter(([, r]) => r <= p).map(([n, r]) => `<li><span class="sem sem-${["verde", "amarillo", "rojo"][r]}">${esc(t.riesgo[r])}</span><div><b>${esc(n)}</b></div></li>`).join("")}</ul>`;
    let pasos = "", k = 0;
    t.fases.forEach(f => { pasos += `<h4 class="esc-capa">${esc(f)}</h4><ul class="esc-aux">`;
      for (let j = 0; j < 4; j++, k++) pasos += `<li><label><input type="checkbox" data-acc-change="invPaso" data-arg="${k}" ${d.plan.includes(k) ? "checked" : ""}> ${esc(t.pasos[k])}</label></li>`;
      pasos += "</ul>"; });
    return cab(av(ic("crecer"), "var(--oro)"), esc(t.t), esc(t.d)) + cuerpo(
      hoja(`<p class="esc-ver" style="margin:0">${esc(t.aviso)}</p>`) +
      hoja(`<h3 style="margin-top:0">${esc(t.listoT)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.listoD)}</p>${listo}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.presT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.presD)}</p>
        <div class="intel-campos"><label class="campo"><span>${esc(t.pct)}</span><input inputmode="decimal" value="${d.pct}" data-acc-change="invNum" data-arg="pct"></label>
          <label class="campo"><span>${esc(t.tasa)}</span><input inputmode="decimal" value="${d.tasa}" data-acc-change="invNum" data-arg="tasa"></label></div>
        ${e.ing > 0 ? `<p class="ing-hora" style="margin-top:10px">${esc(fmt(t.presRes, { m: plata(Math.round(e.monto)) }))}</p>
          ${e.ahorroHoy != null ? `<p class="suave" style="margin:4px 0 0;font-size:13px">${esc(fmt(t.presHoy, { p: Math.round(e.ahorroHoy * 100) }))}</p>` : ""}
          ${e.f5 > 0 ? `<p style="margin:8px 0 0">${esc(fmt(t.proy, { f: plata(Math.round(e.f5)), a: plata(Math.round(e.aportado)) }))}</p>` : ""}` : `<p class="suave" style="margin:10px 0 0">${esc(t.sinDatos)}</p>`}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.perfT)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.perfD)}</p>${preg}${perfil}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.planT)} <small class="suave" style="font-weight:400">${esc(fmt(t.hechos, { n: d.plan.length }))}</small></h3><p class="suave" style="margin:0">${esc(t.planD)}</p>${pasos}
        <p class="suave intel-nota">${esc(t.ref)}</p>`),
      "max-width:760px");
  };

  const cambiar = f => { const d = leer(); f(d); guardar(d); };
  Object.assign(ACC, {
    invPerfil(_, arg) { const [i, j] = arg.split("|").map(Number); cambiar(d => { while (d.perfil.length < 4) d.perfil.push(-1); d.perfil[i] = j; }); pintarDetalle(); },
    invNum(el, k) { const v = Number(String(el.value).replace(",", ".")); if (!Number.isFinite(v)) return;
      cambiar(d => { d[k] = k === "pct" ? Math.min(100, Math.max(1, v)) : Math.min(100, Math.max(0, v)); }); pintarDetalle(); },
    invPaso(el, arg) { const k = Number(arg); cambiar(d => { d.plan = d.plan.filter(x => x !== k); if (el.checked) d.plan.push(k); d.plan.sort((a, b) => a - b); }); },
  });
  window.invertirResumen = () => { const e = invertirFin(), t = T(); return e.perfil != null ? fmt(t.resumen, { p: t.perfiles[e.perfil], n: e.d.plan.length }) : t.resumenSin; };
})();
