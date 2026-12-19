"use strict";
/* ======================================================================
 * Inteligencia financiera (colección Ruta a la Cima Financiera). Igual que Android (Inteligencia.kt) e iPhone
 * (InteligenciaVista.swift). Todo por reglas fijas, sin IA. Los textos salen de tools/intel_textos.py (window.INTEL).
 *  · La prueba de Base financiera: 9 preguntas de lo que sabes y 3 de lo que haces. Se guarda cada intento en
 *    "fin#prueba": [{ f (fecha), k ("inicial" | "final"), p (puntaje de 12), sabes, haces, resp: [índices…, h1, h2, h3] }].
 *    En las de conocimiento, la respuesta -1 es «No sé». En los hábitos, 1 = sí y 0 = no.
 *  · Calculadoras para decidir: horas de trabajo, costo real de un crédito (frente a la usura), interés compuesto,
 *    inflación y contado frente a cuotas (con la tasa implícita).
 *  · La ruta de lectura: secciones de los libros según la dimensión más débil, el nivel en la montaña y la prueba.
 * ====================================================================== */
(() => {
  const T = () => window.INTEL || {};
  const CLAVE = "fin#prueba";
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const leer = () => { try { const l = JSON.parse(respuesta(CLAVE) || "[]"); return Array.isArray(l) ? l : []; } catch { return []; } };
  const guardar = l => responder(ASC.WB, CLAVE, JSON.stringify(l.slice(-24)));
  const usura = () => typeof USURA_EA !== "undefined" ? USURA_EA : 29.27;
  const pct = (v, d = 1) => (Math.round(v * 100 * 10 ** d) / 10 ** d).toLocaleString("es-CO", { maximumFractionDigits: d });
  const num = v => { const s = String(v ?? "").trim(); if (!s) return 0; return window.montoFin ? Math.abs(montoFin(s)) : Number(s.replace(/\./g, "").replace(",", ".")) || 0; };
  const dec = v => Number(String(v ?? "").replace(",", ".")) || 0;

  /** Califica una lista de respuestas: 9 de conocimiento (índice o -1) y 3 hábitos (1 sí, 0 no). */
  function calificar(resp) {
    const ok = T().ok || [];
    const sabes = ok.reduce((a, c, i) => a + (resp[i] === c ? 1 : 0), 0);
    const haces = [9, 10, 11].reduce((a, i) => a + (resp[i] === 1 ? 1 : 0), 0);
    return { sabes, haces, p: sabes + haces };
  }
  window.intelCalificar = calificar;

  /** La tasa mensual que hace que `cuota` durante `n` meses pague `monto` (bisección). */
  function tasaMensual(monto, cuota, n) {
    if (!(monto > 0 && cuota > 0 && n > 0) || cuota * n <= monto) return 0;
    const vp = i => cuota * (1 - Math.pow(1 + i, -n)) / i;
    let lo = 1e-9, hi = 1;
    while (vp(hi) > monto && hi < 100) hi *= 2;
    for (let k = 0; k < 200; k++) { const m = (lo + hi) / 2; if (vp(m) > monto) lo = m; else hi = m; }
    return (lo + hi) / 2;
  }
  window.intelTasaMensual = tasaMensual;
  const ea = m => Math.pow(1 + m, 12) - 1;

  /** Cada calculadora: sus campos [clave, etiqueta, tipo, valor de ejemplo] y su resultado. */
  const CALC = {
    h: { campos: [["precio", "hPrecio", "plata", 350000], ["ing", "hIng", "plata", 2000000], ["horas", "hHoras", "n", 48]],
      res(v, t) { const vh = v.ing / (v.horas * 52 / 12); if (!(vh > 0 && v.precio > 0)) return "";
        const h = v.precio / vh; return `<b>${fmt(t.hRes, { h: h.toLocaleString("es-CO", { maximumFractionDigits: 1 }), d: (h / 8).toLocaleString("es-CO", { maximumFractionDigits: 1 }) })}</b><small>${fmt(t.hNota, { v: plata(Math.round(vh)) })}</small>`; } },
    c: { campos: [["monto", "cMonto", "plata", 1000000], ["cuota", "cCuota", "plata", 105000], ["n", "cN", "n", 12]],
      res(v, t) { if (!(v.monto > 0 && v.cuota > 0 && v.n > 0)) return "";
        const m = tasaMensual(v.monto, v.cuota, v.n), e = ea(m), tot = v.cuota * v.n;
        const juicio = e * 100 > usura() ? ["rojo", fmt(t.cUsura, { u: usura().toLocaleString("es-CO") })] : e > 0.2 ? ["amarillo", t.cCaro] : ["verde", t.cOk];
        return `<b>${fmt(t.cRes, { m: pct(m, 2), ea: pct(e), tot: plata(Math.round(tot)), int: plata(Math.round(tot - v.monto)) })}</b><small class="sem sem-${juicio[0]}">${esc(juicio[1])}</small>`; } },
    i: { campos: [["ini", "iInicial", "plata", 500000], ["men", "iMensual", "plata", 200000], ["tasa", "iTasa", "d", 10], ["anios", "iAnios", "n", 10]],
      res(v, t) { const N = Math.round(v.anios * 12); if (!(N > 0) || !(v.ini + v.men > 0)) return "";
        const r = Math.pow(1 + v.tasa / 100, 1 / 12) - 1, g = Math.pow(1 + r, N);
        const f = v.ini * g + (r ? v.men * (g - 1) / r : v.men * N), a = v.ini + v.men * N;
        return `<b>${fmt(t.iRes, { f: plata(Math.round(f)), a: plata(Math.round(a)), i: plata(Math.round(f - a)) })}</b>`; } },
    f: { campos: [["monto", "fMonto", "plata", 1000000], ["infl", "fInfl", "d", 5], ["anios", "fAnios", "n", 10]],
      res(v, t) { if (!(v.monto > 0 && v.anios > 0)) return ""; const g = Math.pow(1 + v.infl / 100, v.anios);
        return `<b>${fmt(t.fRes, { n: v.anios, m: plata(Math.round(v.monto)), r: plata(Math.round(v.monto / g)), x: plata(Math.round(v.monto * g)) })}</b>`; } },
    k: { campos: [["precio", "kPrecio", "plata", 1200000], ["cuota", "kCuota", "plata", 120000], ["n", "kN", "n", 12]],
      res(v, t) { if (!(v.precio > 0 && v.cuota > 0 && v.n > 0)) return ""; const tot = v.cuota * v.n, s = tot - v.precio;
        if (s <= 0.5) return `<b>${esc(t.kIgual)}</b>`;
        return `<b>${fmt(t.kRes, { tot: plata(Math.round(tot)), s: plata(Math.round(s)), p: pct(s / v.precio, 0), ea: pct(ea(tasaMensual(v.precio, v.cuota, v.n))) })}</b>`; } },
  };
  const TITULO = { h: "hT", c: "cT", i: "iT", f: "fT", k: "kT" };
  const calcValores = k => {
    const guardado = (estado.intelCalc ||= {})[k] ||= {};
    return Object.fromEntries(CALC[k].campos.map(([c, , tipo, ej]) => { const s = guardado[c] ?? String(ej); return [c, tipo === "plata" ? num(s) : tipo === "d" ? dec(s) : Math.round(dec(s))]; }));
  };
  ACC.intelCalc = (el, arg) => {
    const [k, c] = arg.split("|"); ((estado.intelCalc ||= {})[k] ||= {})[c] = el.value;
    const out = document.getElementById("intel-res-" + k); if (out) out.innerHTML = CALC[k].res(calcValores(k), T());
  };
  function calculadoras(t) {
    return Object.entries(CALC).map(([k, c]) => {
      const g = (estado.intelCalc || {})[k] || {};
      return `<details class="intel-calc"${k === "h" ? " open" : ""}><summary>${esc(t[TITULO[k]])}</summary><div class="intel-campos">${c.campos.map(([cl, et, tipo, ej]) =>
        `<label class="campo"><span>${esc(t[et])}</span><input inputmode="${tipo === "d" ? "decimal" : "numeric"}" value="${esc(g[cl] ?? (tipo === "plata" ? plata(ej) : String(ej)))}" data-acc-input="intelCalc" data-arg="${k}|${cl}"></label>`).join("")}</div>
        <p class="intel-res" id="intel-res-${k}" aria-live="polite">${c.res(calcValores(k), t)}</p></details>`;
    }).join("");
  }

  /** La ruta de lectura: [{ libro, sec, por }] sin repetir secciones. */
  function rutaLectura() {
    const t = T(), R = t.ruta || {}, out = [], vistos = new Set();
    const add = (refs, por) => (refs || []).forEach(([libro, sec]) => { if (vistos.has(sec)) return; vistos.add(sec); out.push({ libro, sec, por }); });
    const r = window.saludDe ? saludDe("") : null;
    if (r?.dims?.length && r.s?.ing > 0) {
      const d = r.dims.slice().sort((a, b) => a.p - b.p)[0];
      add(R[d.k], fmt(t.rDim, { d: d.t }));
    }
    const m = r && window.nivelMontana ? nivelMontana(r) : null;
    if (m) add(R[m.n >= 6 ? "n6" : m.n >= 4 ? "n4" : "n" + m.n], fmt(t.rNivel, { n: `${m.n} · ${MONTANA[m.n - 1][1]}` }));
    const u = leer().slice(-1)[0];
    if (u?.resp) {
      (t.ok || []).forEach((c, i) => { if (u.resp[i] !== c) add([t.ref[i]], fmt(t.rPrueba, { n: i + 1 })); });
      [0, 1, 2].forEach(j => { if (u.resp[9 + j] === 0) add(R["h" + j], fmt(t.rHab, { h: t.h[j] })); });
    }
    return out;
  }
  window.intelRuta = rutaLectura;

  function prueba(t) {
    const l = leer(), u = l.slice(-1)[0], primera = l[0], haciendo = estado.intelHaciendo || !u;
    if (haciendo) {
      const preg = (i, q, ops) => `<fieldset class="intel-q"><legend><span>${i + 1}</span>${esc(q)}</legend>${ops.map(([v, txt]) =>
        `<label><input type="radio" name="q${i}" value="${v}" required> ${esc(txt)}</label>`).join("")}</fieldset>`;
      return `<form class="intel-prueba" data-form="intelPrueba">
        <h4>${esc(t.p1)}</h4>${t.q.map((q, i) => preg(i, q, [...t.o[i].map((o, j) => [j, o]), [-1, t.nose]])).join("")}
        <h4>${esc(t.p2)}</h4>${t.h.map((q, j) => preg(9 + j, q, [[1, t.si], [0, t.no]])).join("")}
        <div class="botones">${u ? `<button type="button" class="btn" data-acc="intelCancelar">Cancelar</button>` : ""}<button class="btn lleno" type="submit">${esc(t.calificar)}</button></div></form>`;
    }
    const banda = u.p <= 5 ? t.b0 : u.p <= 9 ? t.b1 : t.b2, dif = l.length > 1 ? u.p - primera.p : null;
    const mal = (t.ok || []).map((c, i) => [c, i]).filter(([c, i]) => u.resp[i] !== c);
    return `<div class="intel-puntaje"><div class="intel-aro" style="--p:${u.p / 12}"><b>${u.p}</b><small>/ 12</small></div>
        <div><p class="intel-banda">${esc(banda)}</p><p class="suave">${esc(fmt(t.sabes, { n: u.sabes }))} · ${esc(fmt(t.haces, { n: u.haces }))}</p>
        ${dif == null ? "" : `<p class="suave">${esc(dif > 0 ? fmt(t.avance, { n: dif }) : dif < 0 ? fmt(t.bajo, { n: -dif }) : t.igual)}</p>`}
        <p class="suave intel-fecha">${esc(u.k === "inicial" ? t.inicial : t.final)} · ${esc(fechaLarga(new Date(u.f + "T12:00")))}</p></div></div>
      ${mal.length ? `<ul class="intel-mal">${mal.map(([c, i]) => `<li><b>${i + 1}. ${esc(t.q[i])}</b><span>${esc(fmt(t.incorrecta, { r: t.o[i][c] }))}</span><small>${esc(t.x[i])} — ${esc(t.ref[i][0])}: «${esc(t.ref[i][1])}»</small></li>`).join("")}</ul>` : ""}
      <div class="botones"><button type="button" class="btn" data-acc="intelRepetir">${esc(t.repetir)}</button></div>`;
  }

  DET["finanzas.intel"] = () => {
    const t = T(); if (!t.q) return cab(av(ic("aprende"), "var(--oro)"), "Inteligencia financiera", "") + cuerpo(hoja(`<p class="vacio-mini">Cargando…</p>`));
    const ruta = rutaLectura();
    return cab(av(ic("aprende"), "var(--oro)"), esc(t.t), esc(t.d)) + cuerpo(
      hoja(`<h3 style="margin-top:0">${esc(t.pt)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.pd)}</p>${prueba(t)}<p class="suave intel-nota">${esc(t.nota)}</p>`) +
      hoja(`<h3 style="margin-top:0">${esc(t.ct)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.cd)}</p>${calculadoras(t)}`) +
      hoja(`<h3 style="margin-top:0">${esc(t.rT)}</h3><p class="suave" style="margin:0 0 8px">${esc(t.rD)}</p>${ruta.length
        ? `<ol class="intel-ruta">${ruta.map(x => `<li><b>«${esc(x.sec)}»</b><span>${esc(x.libro)}</span><small>${esc(x.por)}</small></li>`).join("")}</ol>`
        : `<p class="vacio-mini" style="margin:0">${esc(t.rVacio)}</p>`}`),
      "max-width:760px");
  };

  window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
    intelPrueba(form, datos) {
      const resp = Array.from({ length: 12 }, (_, i) => { const v = datos.get("q" + i); return v == null ? -1 : Number(v); });
      const c = calificar(resp), l = leer();
      l.push({ f: iso(hoyFecha()), k: l.length ? "final" : "inicial", ...c, resp });
      guardar(l); estado.intelHaciendo = false; pintarDetalle();
    },
  });
  Object.assign(ACC, {
    intelRepetir() { estado.intelHaciendo = true; pintarDetalle(); },
    intelCancelar() { estado.intelHaciendo = false; pintarDetalle(); },
  });
  /** Resumen para la lista del Ascenso financiero. */
  window.intelResumen = () => { const u = leer().slice(-1)[0]; return u ? `Base financiera: ${u.p} de 12` : "Prueba, calculadoras y tu ruta de lectura"; };
})();
