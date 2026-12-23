"use strict";
/* ======================================================================
 * ¿De quién son estas finanzas? Solo yo, en pareja o en familia. Igual que Android (Ambito.kt) e iPhone (AmbitoVista.swift).
 * Una persona anota por todos y marca de quién es cada movimiento (campo «q» del movimiento y del fijo: "yo", el id de
 * una persona o vacío = de todos). Los indicadores, el diagnóstico y el informe se calculan sobre el total, como siempre.
 * Se guarda en "fin#ambito" { modo: "personal" | "pareja" | "familia", miembros: [{ id, n }] }. Las personas no se
 * borran al volver a «Solo yo»: solo se ocultan.
 * ====================================================================== */
(() => {
  const T = () => window.AMBITO || {};
  const CLAVE = "fin#ambito", MODOS = ["personal", "pareja", "familia"];
  const fmt = (s, o) => String(s || "").replace(/\{(\w+)\}/g, (_, k) => o[k] ?? "");
  const leer = () => { try { const d = JSON.parse(respuesta(CLAVE) || "{}") || {};
    return { modo: MODOS.includes(d.modo) ? d.modo : "personal", miembros: Array.isArray(d.miembros) ? d.miembros.filter(x => x && x.id && x.n).map(x => ({ id: String(x.id), n: String(x.n).slice(0, 40) })) : [] }; }
    catch { return { modo: "personal", miembros: [] }; } };
  const guardar = d => responder(ASC.WB, CLAVE, JSON.stringify(d));

  window.ambitoDatos = leer;
  /** ¿Las cuentas son solo de una persona? (también si eligió pareja o familia pero aún no agregó a nadie) */
  const personal = () => { const d = leer(); return d.modo === "personal" || !d.miembros.length; };
  window.ambitoPersonal = personal;
  /** Las personas visibles: «Yo» y las agregadas (en pareja, solo una más). */
  const personas = (d = leer()) => [{ id: "yo", n: T().yo || "Yo" }, ...(d.modo === "pareja" ? d.miembros.slice(0, 1) : d.miembros)];
  window.ambitoPersonas = () => personal() ? [] : personas();
  /** El nombre de quien es un movimiento ("" = de todos). */
  window.ambitoNombre = q => !q ? T().hogar || "De todos" : personas().find(x => x.id === q)?.n || T().hogar || "De todos";
  /** Los textos de las bandas: «hogar sano» cuando son cuentas de varios; «finanzas sanas» cuando son solo de una persona. */
  window.ambitoTexto = s => personal() ? (T().pares || []).reduce((a, [h, p]) => a.split(h).join(p), String(s ?? "")) : String(s ?? "");
  /** Las opciones de «¿De quién?» para un select. */
  window.ambitoOpciones = sel => [["", T().hogar || "De todos"], ...personas().map(x => [x.id, x.n])]
    .map(([v, n]) => `<option value="${esc(v)}" ${v === (sel || "") ? "selected" : ""}>${esc(n)}</option>`).join("");

  /** Lo que entró y salió a nombre de cada uno en un mes "2026-12" (lo programado no cuenta). */
  function reparto(ym) {
    const filas = [{ id: "", n: T().hogar || "De todos" }, ...personas()].map(x => ({ ...x, ing: 0, sal: 0 }));
    const de = q => filas.find(x => x.id === (q || "")) || filas[0];
    (window.diasConMovs ? diasConMovs() : []).filter(f => f.startsWith(ym)).forEach(f => movsDe(f).forEach(x => {
      if (x.prog) return; const m = Number(x.m) || 0, p = de(x.q); if (x.t === "ing") p.ing += m; else p.sal += m; }));
    return filas.filter(x => x.id === "" ? x.ing || x.sal : true);
  }
  window.ambitoReparto = reparto;
  const tablaReparto = ym => { const t = T(), l = reparto(ym);
    return l.some(x => x.ing || x.sal) ? `<table class="amb-rep"><thead><tr><th></th><th class="num">${esc(t.entro)}</th><th class="num">${esc(t.salio)}</th></tr></thead><tbody>${l.map(x =>
      `<tr><th scope="row">${esc(x.n)}</th><td class="num">${plata(Math.round(x.ing))}</td><td class="num">${plata(Math.round(x.sal))}</td></tr>`).join("")}</tbody></table>`
      : `<p class="suave" style="margin:0">${esc(t.sinMovs)}</p>`; };

  /** Para el informe en PDF: de quién son las cuentas y el reparto del periodo ("2026-12", "2026" o una función que elige los días). */
  window.ambitoInforme = prefijo => {
    if (personal()) return ""; const t = T(), d = leer(), i = MODOS.indexOf(d.modo);
    const l = (() => { const filas = [{ id: "", n: t.hogar }, ...personas()].map(x => ({ ...x, ing: 0, sal: 0 }));
      diasConMovs().filter(typeof prefijo === "function" ? prefijo : f => f.startsWith(prefijo || "")).forEach(f => movsDe(f).forEach(x => { if (x.prog) return; const p = filas.find(y => y.id === (x.q || "")) || filas[0], m = Number(x.m) || 0; if (x.t === "ing") p.ing += m; else p.sal += m; }));
      return filas.filter(x => x.ing || x.sal); })();
    return `<div class="amb-inf"><p>${esc(fmt(t.informe[i], { n: personas().map(x => x.n).join(", ") }))}</p>${l.length ? `<table class="amb-rep"><thead><tr><th>${esc(t.quien)}</th><th class="num">${esc(t.entro)}</th><th class="num">${esc(t.salio)}</th></tr></thead><tbody>${l.map(x =>
      `<tr><td>${esc(x.n)}</td><td class="num">${plata(Math.round(x.ing))}</td><td class="num">${plata(Math.round(x.sal))}</td></tr>`).join("")}</tbody></table>` : ""}</div>`;
  };

  DET["finanzas.ambito"] = () => {
    const t = T(); if (!t.t) return cab(av(ic("personas"), "var(--ok)"), "¿De quién son estas finanzas?", "") + cuerpo(hoja(`<p class="vacio-mini">Cargando…</p>`));
    const d = leer(), ym = iso(hoyFecha()).slice(0, 7), lleno = d.modo === "pareja" && d.miembros.length >= 1;
    const modos = `<div class="amb-modos" role="radiogroup" aria-label="${esc(t.t)}">${MODOS.map((k, i) => `<label class="amb-modo${d.modo === k ? " si" : ""}"><input type="radio" name="ambModo" ${d.modo === k ? "checked" : ""} data-acc-change="ambModo" data-arg="${k}">
      <span><b>${esc(t.modos[i])}</b><small>${esc(t.modosD[i])}</small></span></label>`).join("")}</div>`;
    const lista = personas(d).map(x => `<li><span class="amb-ini" aria-hidden="true">${esc(x.n.slice(0, 1).toUpperCase())}</span><span>${esc(x.n)}</span>${x.id === "yo" ? "" :
      `<button type="button" class="rb" data-acc="ambQuitar" data-arg="${esc(x.id)}" aria-label="${esc(fmt(t.quitar, { n: x.n }))}" title="${esc(fmt(t.quitar, { n: x.n }))}">${ic("borrar")}</button>`}</li>`).join("");
    const grupo = d.modo === "personal" ? "" : hoja(`<h3 style="margin-top:0">${esc(t.miembrosT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.miembrosD)}</p>
        <ul class="amb-lista">${lista}</ul>
        ${lleno ? `<p class="suave" style="margin:8px 0 0;font-size:13px">${esc(t.pareja1)}</p>` : `<form class="amb-nuevo" data-form="ambNuevo"><label class="campo"><span class="oculto">${esc(t.nombre)}</span><input name="nombre" maxlength="40" autocomplete="off" placeholder="${esc(t.nombre)}" required></label><button class="btn lleno" type="submit">${ic("mas")}<span>${esc(t.agregar)}</span></button></form>`}
        <p class="esc-ver" style="margin:12px 0 0">${esc(t.nota)}</p>`) +
      (d.miembros.length ? hoja(`<h3 style="margin-top:0">${esc(t.repartoT)}</h3><p class="suave" style="margin:0 0 10px">${esc(t.repartoD)}</p>${tablaReparto(ym)}`) : "");
    return cab(av(ic("personas"), "var(--ok)"), esc(t.t), esc(t.d)) + cuerpo(hoja(modos) + grupo, "max-width:760px");
  };

  const cambiar = f => { const d = leer(); f(d); guardar(d); };
  Object.assign(ACC, {
    ambModo(el, k) { if (!el.checked) return; cambiar(d => { d.modo = k; }); pintarDetalle(); },
    ambQuitar(_, id) { cambiar(d => { d.miembros = d.miembros.filter(x => x.id !== id); }); pintarDetalle(); },
    /** «¿De quién?» de un movimiento ya anotado (fecha|id). En un fijo, cambia el fijo (los meses que vienen) y no solo este día. */
    ascQuien(el, arg) {
      const [f, id] = arg.split("|"), x = movsDe(f).find(y => y.id === id);
      if (x?.virtual && x.fx && window.fijosDatos) { const l = fijosDatos(); const fj = l.find(y => y.id === x.fx); if (fj) { if (el.value) fj.q = el.value; else delete fj.q; guardarFijos(l); } }
      else cambiarMov(arg, y => { if (el.value) y.q = el.value; else delete y.q; });
      pintarDetalle();
    },
    ascQuienNuevo(el) { estado.ascQuien = el.value; },
  });
  window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
    ambNuevo(form, datos) { const n = String(datos.get("nombre") || "").trim().slice(0, 40); if (!n) return;
      cambiar(d => { if (d.modo === "pareja" && d.miembros.length >= 1) return; d.miembros.push({ id: "p" + nuevoId(), n }); }); pintarDetalle();
      setTimeout(() => document.querySelector('.amb-nuevo [name="nombre"]')?.focus(), 50); },
  });
  window.ambitoResumen = () => { const t = T(), d = leer(), i = MODOS.indexOf(d.modo);
    return personal() ? t.resumen?.[0] || "Solo yo" : fmt(t.resumen[i], { n: personas(d).map(x => x.n).join(", ") }); };
})();
