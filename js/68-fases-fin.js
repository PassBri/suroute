/* ==========================================================================
 * Ascenso financiero en las siete fases del Viaje Transformativo (Método Ruta a la Cima)
 *
 * Orientación → Preparación → Travesía → Ascenso → Culminación → Contemplación → Descenso.
 * Cada fase usa una herramienta que ya existe y se da por cumplida con los datos que la persona ya anotó
 * (no se inventa nada). Contemplación y Descenso las cierra la persona: escribe lo que aprendió y
 * consolida el ciclo, y empieza otro. Las mismas reglas están en Android (FasesFin.kt) e iPhone (FasesFin.swift).
 *
 * Se guarda en "fin#fases": { ciclo, desde, base: { deuda, logradas, pagadas }, cont: { f, t }, historia: [{ ciclo, cont, desc }] }.
 * Desde el segundo ciclo, cada fase pide avance nuevo frente a la foto que se tomó al cerrar el anterior (base).
 * ========================================================================== */
(() => {
  const CLAVE = "fin#fases";
  /** Las siete fases oficiales: [código, nombre, qué es en tus finanzas, a dónde lleva] */
  const FASES = [
    ["ORIENTACION", "Orientación", "Diagnóstico de tu situación financiera.", "salud"],
    ["PREPARACION", "Preparación", "Presupuesto, prioridades y estrategia.", "metasfin"],
    ["TRAVESIA", "Travesía", "Ejecución: anotas y cumples lo planeado.", "hoy"],
    ["ASCENSO", "Ascenso", "Reducción de deuda y crecimiento del ahorro.", "deudas"],
    ["CULMINACION", "Culminación", "Conquista de tus metas financieras.", "metasfin"],
    ["CONTEMPLACION", "Contemplación", "Evaluación de resultados y aprendizajes.", "contemplar"],
    ["DESCENSO", "Descenso", "Consolidas lo logrado y preparas el siguiente ciclo.", "descender"],
  ];
  /** Las herramientas de Ascenso financiero que trabajan cada fase (igual que en las apps): [destino, nombre, ícono].
   *  La primera de cada fase es la principal (la que mueve su evidencia): va resaltada y no se repite. */
  const HERRAMIENTAS = [
    [["salud", "Ver mi diagnóstico", "salud"], ["intel", "Inteligencia financiera", "aprende"], ["ambito", "¿De quién son estas finanzas?", "personas"]],
    [["topes", "Topes del mes", "balanza"], ["metasfin", "Metas financieras", "alcancia"], ["mes", "Presupuesto del mes", "calendario"], ["fijos", "Cuentas fijas", "repetir"], ["fugas", "Detector de fugas", "buscar"], ["escudo", "Escudo de protección", "escudo"]],
    [["hoy", "Anotar hoy", "mas"], ["espera", "Lista de espera", "reloj"]],
    [["deudas", "Mi plan de deudas", "deuda"], ["plan90", "Plan de 90 días", "ruta"], ["patrimonio", "Patrimonio", "flechasVert"], ["ingresos", "Tu camino de ingresos", "crecer"], ["invertir", "Inversiones accesibles", "grafica"]],
    [["metasfin", "Metas logradas", "alcancia"], ["hitos", "Mis hitos", "bandera"]],
    [["grafica", "Gráfica del ascenso", "grafica"], ["salud", "Diagnóstico de hoy", "salud"]],
    [["plan90", "Plan del próximo ciclo", "ruta"]],
  ];
  const datos = () => { try { return JSON.parse(respuesta(CLAVE) || "{}") || {}; } catch { return {}; } };
  const guardar = d => responder(ASC.WB, CLAVE, JSON.stringify(d));

  /** El estado de cada fase, con la evidencia que la sostiene. */
  function fasesFin() {
    const d = datos(), ciclo = Number(d.ciclo) || 1, desde = d.desde || "", base = d.base || {}, ymDesde = desde.slice(0, 7);
    const sf = window.saludDe ? saludDe("") : null;
    const todas = window.metasFinHoy ? metasFinHoy() : [];
    // Las metas de este ciclo: las que no existían al cerrar el anterior
    const metas = !desde ? todas : Array.isArray(base.metas) ? todas.filter(x => !base.metas.includes(x.id)) : todas.filter(x => (x.creada || "") > ymDesde);
    const topes = Object.values(window.topesFin ? topesFin() : {}).filter(v => Number(v) > 0).length;
    const deudas = window.deudasHoy ? deudasHoy() : [];
    const meses = new Set(diasConMovs().map(f => f.slice(0, 7)));
    const hoy = hoyFecha(), ultimos = [0, 1, 2].map(k => { const x = new Date(hoy.getFullYear(), hoy.getMonth() - k, 1); return iso(x).slice(0, 7); });
    const activos = ultimos.filter(m => meses.has(m) && m >= ymDesde).length;
    const debe = deudas.reduce((a, x) => a + x.actual, 0);
    const bajo = desde ? Math.max(0, (Number(base.deuda) || 0) - debe) : deudas.reduce((a, x) => a + Math.max(0, (Number(x.saldo) || 0) - x.actual), 0);
    const tasa = sf?.tasaConstruye ?? null;
    const yaL = new Set(base.logradas || []), yaP = new Set(base.pagadas || []);
    const logradas = todas.filter(x => x.estado === "lograda" && !yaL.has(x.id)).map(x => x.nombre);
    const pagadas = deudas.filter(x => (Number(x.saldo) || 0) > 0 && x.actual <= 0.5 && !yaP.has(x.id)).map(x => x.nombre);
    const P = v => Math.round(v * 100) + " %";
    const ev = [
      sf?.isf != null ? { ok: true, t: `Tu Índice de Salud Financiera: ${sf.isf} %, ${sf.nivel[0]}.` } : { ok: false, t: "Anota al menos un mes de ingresos y gastos para tu diagnóstico." },
      (desde ? metas.length : topes || metas.length) ? { ok: true, t: [topes ? `${topes} ${topes === 1 ? "tope" : "topes"} del mes` : "", metas.length ? `${metas.length} ${metas.length === 1 ? "meta financiera" : "metas financieras"}` : ""].filter(Boolean).join(" y ") + "." }
        : { ok: false, t: desde ? "Para este ciclo, crea una meta financiera nueva: tu próxima cima." : "Ponle topes a tu mes o crea una meta financiera: así decides a dónde va tu dinero." },
      activos >= 2 ? { ok: true, t: `Anotaste tus cuentas en ${activos} de los últimos 3 meses.` } : { ok: false, t: `Anotaste en ${activos} de los últimos 3 meses. La travesía se cumple con constancia: dos meses seguidos.` },
      bajo > 0 || (tasa != null && tasa >= 0.1) ? { ok: true, t: [bajo > 0 ? `Has bajado ${plata(Math.round(bajo))} de deuda` : "", tasa != null && tasa >= 0.1 ? `construyes el ${P(tasa)} de lo que entra` : ""].filter(Boolean).join(" y ") + "." }
        : { ok: false, t: tasa != null ? `Construyes el ${P(tasa)} de lo que entra. El ascenso empieza al bajar tu deuda o al llegar al 10 %.` : "El ascenso empieza al bajar tu deuda o al construir el 10 % de lo que entra." },
      logradas.length || pagadas.length ? { ok: true, t: "Conquistaste: " + [...logradas, ...pagadas.map(n => `${n} (pagada)`)].join(", ") + "." }
        : { ok: false, t: "Se cumple al lograr una meta financiera o pagar por completo una deuda." },
      d.cont?.f ? { ok: true, t: `«${d.cont.t}»` } : { ok: false, t: "Mira lo que lograste y escribe lo que aprendiste en este ciclo." },
      d.desc?.f ? { ok: true, t: "Ciclo cerrado." } : { ok: false, t: "Consolida lo logrado y empieza tu siguiente ciclo." },
    ];
    const actual = ev.findIndex(x => !x.ok);
    return { ciclo, ev, actual: actual < 0 ? 6 : actual, historia: d.historia || [], foto: { deuda: debe, logradas: todas.filter(x => x.estado === "lograda").map(x => x.id), pagadas: deudas.filter(x => x.actual <= 0.5).map(x => x.id), metas: todas.map(x => x.id) } };
  }
  window.fasesFin = fasesFin;
  window.FASES_FIN_QUE = FASES.map(x => x[2]);   // qué es cada fase en tus finanzas (para los informes)

  DET["finanzas.fases"] = () => {
    const f = fasesFin(), F = FASES[f.actual];
    return cab(av(ic("bandera"), "var(--ok)"), "Tu expedición financiera", `Ciclo ${f.ciclo} · fase ${f.actual + 1} de 7: ${F[1]}`) + cuerpo(
      hoja(`<p class="suave" style="margin:0 0 14px">Tus finanzas recorren las siete fases del Método Ruta a la Cima. Cada fase se cumple con lo que ya anotas; no hay que llenar nada aparte.</p>
        <ol class="fin-fases">${FASES.map(([k, n, que, ir], i) => { const e = f.ev[i], est = e.ok ? "hecha" : i === f.actual ? "ahora" : "luego";
          // Una sola fila por fase: la acción principal resaltada (en la fase de ahora, llena con su color) y sus herramientas, sin repetir
          const ahora = i === f.actual, destino = sel => sel === "hoy" ? "d:" + iso(hoyFecha()) : sel === "mes" ? "m:" + iso(hoyFecha()).slice(0, 7) : sel;
          const chip = (attr, icono, nom, principal) => `<button type="button" class="ff-herr${principal ? " ff-prin" : ""}${principal && ahora ? " ff-ahora" : ""}" ${attr}>${ic(icono) || ""}<span>${nom}</span></button>`;
          const accion = ir === "contemplar" ? chip('data-acc="finContemplar"', "editar", e.ok ? "Editar lo que aprendí" : "Escribir lo que aprendí", true)
            : ir === "descender" && ahora ? chip('data-acc="finDescender"', "bandera", `Cerrar el ciclo ${f.ciclo} y empezar otro`, true) : "";
          const hs = HERRAMIENTAS[i].map(([sel, nom, icono], k) => chip(`data-sel="${destino(sel)}"`, icono, nom, !accion && k === 0)).join("");
          return `<li class="fin-fase ${est}" aria-current="${ahora ? "step" : "false"}"><span class="num" aria-hidden="true">${e.ok ? ic("check") : i + 1}</span>
            <div><b>${n}</b><span class="que">${que}</span><p class="ev">${esc(e.t)}</p><div class="ff-herrs" role="group" aria-label="Herramientas de ${n}">${accion}${hs}</div></div></li>`; }).join("")}</ol>`) +
      (f.historia.length ? hoja(`<h3 style="margin-top:0">Ciclos anteriores</h3>${f.historia.slice().reverse().map(h => `<div class="fin-ciclo"><b>Ciclo ${h.ciclo}</b> · cerrado el ${esc(deIso(h.desc.f).toLocaleDateString("es", { day: "numeric", month: "long", year: "numeric" }))}${h.cont?.t ? `<p>«${esc(h.cont.t)}»</p>` : ""}</div>`).join("")}`) : ""),
      "max-width:760px");
  };

  ACC.finContemplar = () => {
    const d = datos();
    const dlg = document.createElement("dialog"); dlg.className = "dlg-inf";
    dlg.innerHTML = `<form method="dialog"><h3>Contemplación</h3><p class="suave">Desde la cima se ve el camino entero. ¿Qué aprendiste en este ciclo sobre tu dinero?</p>
      <label class="campo"><span>Lo que aprendí</span><textarea name="t" rows="4" maxlength="500" required placeholder="Que el gasto hormiga se me iba en domicilios; que pagar primero la tarjeta me liberó 300.000 al mes…">${esc(d.cont?.t || "")}</textarea></label>
      <div class="botones"><button class="btn" value="cancelar" formnovalidate>Cancelar</button><button class="btn lleno" value="ok">Guardar</button></div></form>`;
    dlg.querySelector("form").addEventListener("submit", e => { if (e.submitter?.value !== "ok") return; const t = new FormData(e.target).get("t").trim(); if (!t) return;
      guardar({ ...datos(), cont: { f: iso(hoyFecha()), t } }); toast("Guardado: tu contemplación"); pintarDetalle(); pintarLista(); });
    dlg.addEventListener("close", () => dlg.remove()); document.body.append(dlg); dlg.showModal();
  };
  ACC.finDescender = () => {
    const d = datos(), ciclo = Number(d.ciclo) || 1;
    if (!confirm(`¿Cerrar el ciclo ${ciclo}? Lo que lograste queda guardado y empiezas el ciclo ${ciclo + 1} desde la Orientación. Tus cuentas, deudas y metas no cambian.`)) return;
    const hoyI = iso(hoyFecha()), hecho = { ciclo, cont: d.cont || null, desc: { f: hoyI } };
    // La foto de hoy: desde aquí se mide el avance del ciclo nuevo
    guardar({ ciclo: ciclo + 1, desde: hoyI, base: fasesFin().foto, historia: [...(d.historia || []), hecho] });
    toast(`Ciclo ${ciclo} cerrado. Empieza tu ciclo ${ciclo + 1}.`); pintarDetalle(); pintarLista();
  };
})();
