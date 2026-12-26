/* La meta del año en tarjetas (Material 3): la meta, sus sub-metas (cada una con su plan de acción), el seguimiento y los
 * meses, una debajo de otra para registrar sin buscar pestañas. Mismos campos y mismos datos que antes: nada se pierde. */
(() => {
  const corto = s => s.replace(" · campamento de tu Brújula", "");
  DET["metas.a"] = arg => {
    const m = Store.get("meta_anio", arg); if (!m) return vacio();
    const c = cascada(), k = String(m.id);
    const hijos = c.mensuales.filter(x => x.metaAnualId === m.id).sort((x, y) => x.anio - y.anio || x.mes - y.mes);
    const ps = PlanMeta.leer(m.id);
    const avance = hijos.length
      ? `<p class="suave mc-auto">Avance automático: <b>${pctTxt(c.nodoAnio(m))}</b>, el promedio de sus metas del mes.</p>`
      : `<div class="rango"><input type="range" min="0" max="100" step="5" value="${m.avance || 0}" ${bind("meta_anio", k, "avance", "num")} aria-label="Avance manual"><b>${m.avance || 0}%</b></div>`;
    const seg = `<div class="mc-seg">${campo("Indicador", txt("meta_anio", k, "indicador", m.indicador, "¿Qué medirás?"))}
          ${campo("Próxima acción", txt("meta_anio", k, "proximaAccion", m.proximaAccion))}
          ${campo("Evidencia observable", area("meta_anio", k, "observable", m.observable, "¿Cómo sabrás que la lograste?"))}
          ${campo("Obstáculo", area("meta_anio", k, "obstaculo", m.obstaculo))}</div>`;
    const meses = `<div class="mc-c-cab"><h3>${ic("calendario")} Meses <small>${hijos.length || ""}</small></h3>
          <button class="btn mini oro" data-acc="nuevaMetaMes" data-arg="${iso(hoyFecha()).slice(0, 7)}|${m.id}">${ic("mas")} Trabajarla este mes</button></div>
          ${hijos.map(x => `<div class="meta-fila"><div class="arriba"><button style="text-align:left" data-sel="m:${x.id}">${mayus(MESES[x.mes - 1])} ${x.anio} · ${esc(x.texto)}</button><span class="pct">${pctTxt(avanceMetaMes(x))}</span></div></div>`).join("") || `<p class="suave mc-c-vacio">Aún no la trabajas en ningún mes.</p>`}`;
    const detalles = estado.mcDetalles;
    return cab(av(pctTxt(c.nodoAnio(m)), COLOR_EJE[m.eje] || "var(--oro)"), esc(m.titulo), `Meta de ${m.anio}`,
      `<button class="btn mini peligro" data-acc="borrar" data-arg="meta_anio|${k}">${ic("borrar")} Borrar</button>`) + cuerpo(
      (window.franjaCampamento ? franjaCampamento("meta_anio", m) : "") +
      // 1. La meta: lo esencial a la vista; el resto, en «Más datos»
      hoja(`<div class="mc-c-cab"><h3>${ic("bandera")} La meta</h3></div>
        <div class="mc-grid">
          <div class="mc-meta">${campo("Meta", txt("meta_anio", k, "titulo", m.titulo))}</div>
          <div class="mc-apodo">${typeof campoApodo === "function" ? campoApodo("a", k).replace(/placeholder="[^"]*"/, 'placeholder="Ej. Operación Fénix"') : ""}</div>
          <div class="mc-fechas">${window.fechasHtml ? fechasHtml("meta_anio", m) : ""}</div>
          <div class="mc-avance">${hijos.length ? "" : `<span class="mc-etq">Avance</span>`}${avance}</div>
        </div>
        <button class="mc-mas" data-acc="mcDetalles" aria-expanded="${!!detalles}">${ic(detalles ? "arriba" : "abajo")} ${detalles ? "Menos datos" : "Más datos: año, propósito, campamento, prioridad, estado y decisión"}</button>
        ${detalles ? `<div class="mc-grid mc-grid-mas">
          ${campo("Año", `<input type="number" min="1900" max="2200" ${bind("meta_anio", k, "anio", "num")} value="${m.anio}">`)}
          ${campo("Propósito", sel("meta_anio", k, "propositoId", m.propositoId ?? "", [["", "Sin propósito"], ...c.props.map(p => [p.id, p.titulo])], "numNulo"))}
          ${campo("Campamento", sel("meta_anio", k, "eje", m.eje || "", opcionesEje.map(([v, n]) => [v, corto(n)]), "nulo"))}
          ${campo("Prioridad", sel("meta_anio", k, "prioridad", m.prioridad || "B", PRIORIDADES.map(x => [x, PRIORIDAD_NOMBRE[x]])))}
          ${campo("Estado", sel("meta_anio", k, "estado", m.estado || "NO_INICIADA", ESTADOS))}
          ${campo("Decisión", sel("meta_anio", k, "decision", m.decision || "CONTINUAR", DECISIONES))}</div>` : ""}`, "mc-hoja mc-c") +
      // 2. Las sub-metas, cada una en su tarjeta con su propio plan de acción
      hoja(subMetasTarjetas(m, ps), "mc-hoja mc-c") +
      // 3. Seguimiento y 4. Meses
      hoja(`<div class="mc-c-cab"><h3>${ic("grafica")} Seguimiento</h3></div>${seg}`, "mc-hoja mc-c") +
      hoja(meses, "mc-hoja mc-c") +
      (window.deTuMochila ? `<details class="mc-mochila"><summary>${ic("lista")} Ideas: bancos de metas, indicadores y plantillas</summary>${deTuMochila()}</details>` : ""), "max-width:1100px;gap:12px");
  };

  /** Las sub-metas en tarjetas: ganada, texto, fechas y, al tocar «Plan de acción», sus pasos para registrarlos ahí mismo. */
  function subMetasTarjetas(m, ps) {
    const ls = Sincro.lineas(m.subMetas), c = Sincro.casillaDe("meta_anio", m), abierta = estado.smAbierta;
    const conIndice = ps.map((x, k) => [x, k]);
    const subs = ls.map((t, i) => [i, t]).filter(([, t]) => t), valido = s => Number.isInteger(s) && subs.some(([i]) => i === s);
    const ganadas = subs.filter(([i]) => SubGanadas.es(m, c, i)).length;
    const paso = (x, k) => `<div class="sm-fila${x.h ? " ganada" : ""}">
        <button class="sm-check" data-acc="planMetaHecho" data-arg="${m.id}|${k}" aria-pressed="${x.h}" aria-label="${x.h ? "Desmarcar" : "Marcar hecho"}: ${esc(x.t)}">${ic("check")}</button>
        <input class="sm-texto" value="${esc(x.t)}" data-acc-change="planMetaEditar" data-arg="${m.id}|${k}" aria-label="Paso del plan" maxlength="200">
        <button class="sm-quitar" data-acc="planMetaQuitar" data-arg="${m.id}|${k}" aria-label="Quitar: ${esc(x.t)}" title="Quitar">${ic("cerrar")}</button></div>`;
    const nuevoPaso = (s, ph) => `<form class="sm-nueva" data-form="planMetaNuevo" data-arg="${m.id}|${s ?? ""}"><input name="texto" placeholder="${esc(ph)}" aria-label="${esc(ph)}" autocomplete="off" maxlength="200">
        <button class="btn mini" aria-label="Agregar paso">${ic("mas")} Agregar</button></form>`;
    // El plan en un chip a la derecha de la fila: «Plan 1/3 ▾» (al tocarlo se abren sus pasos debajo)
    const chipPlan = (clave, lista) => {
      const h = lista.filter(([x]) => x.h).length, n = lista.length, abierto = abierta === clave;
      return `<button class="smc-chip${abierto ? " abierto" : ""}${n && h === n ? " listo" : ""}" data-acc="smAbrir" data-arg="${clave}" aria-expanded="${abierto}" aria-label="Plan de acción: ${n ? `${h} de ${n} pasos hechos` : "sin pasos"}">
          ${ic("lista")}<span>Plan</span>${n ? `<b>${h}/${n}</b>` : ""}${ic(abierto ? "arriba" : "abajo")}</button>`;
    };
    const tarjeta = ([i, t]) => {
      const ganado = SubGanadas.es(m, c, i), lista = conIndice.filter(([p]) => p.s === i), abierto = abierta === String(i);
      const x = c && i < Sincro.PASOS ? MetodoCima.leer(c.id, i) : null, js = x && !ganado && x.jornadas.length ? `${x.jornadas.length}/${x.req || MetodoCima.INICIAL}` : "";
      return `<article class="smc${ganado ? " ganada" : ""}${abierto ? " abierta" : ""}">
        <div class="smc-cab">
          <button class="smc-num" data-acc="smGanada" data-arg="${m.id}|${i}" aria-pressed="${ganado}" aria-label="${ganado ? "Quitar ganada" : "Marcar ganada"}: ${esc(t)}" title="${ganado ? "Ganada · toca para quitarla" : "Toca para marcarla ganada"}">${ganado ? ic("check") : i + 1}</button>
          <textarea class="sm-texto smc-texto" rows="1" data-acc-change="subMetaEditar" data-arg="meta_anio|${m.id}|${i}" aria-label="Sub-meta ${i + 1}" maxlength="160">${esc(t)}</textarea>
          ${js ? `<small class="smc-js" title="Jornadas de la Brújula">${js}</small>` : ""}
          ${chipPlan(String(i), lista)}
          ${window.fechaSubBtn ? fechaSubBtn("meta_anio", m, i, t) : ""}
          <button class="sm-quitar" data-acc="subMetaQuitar" data-arg="meta_anio|${m.id}|${i}" aria-label="Quitar: ${esc(t)}" title="Quitar sub-meta">${ic("cerrar")}</button>
        </div>
        ${window.fechaSubPanel ? fechaSubPanel("meta_anio", m, i) : ""}
        ${abierto ? `<div class="smc-pasos sm">${lista.map(([p, k]) => paso(p, k)).join("")}${nuevoPaso(i, `Nuevo paso para «${t.length > 40 ? t.slice(0, 39) + "…" : t}»`)}</div>` : ""}
      </article>`;
    };
    const generales = conIndice.filter(([x]) => !valido(x.s)), abiertoG = abierta === "g";
    return `<div class="mc-c-cab"><h3>${ic("brujula")} Sub-metas <small>${subs.length ? `${ganadas} de ${subs.length} ganadas` : ""}</small></h3></div>
      <div class="smc-lista">${subs.map(tarjeta).join("") || `<p class="suave mc-c-vacio">Escribe la primera sub-meta: cada una tendrá su propio plan de acción.</p>`}</div>
      <form class="sm-nueva smc-nueva" data-form="subMetaNueva" data-arg="meta_anio|${m.id}"><input name="texto" placeholder="Nueva sub-meta" aria-label="Nueva sub-meta" autocomplete="off" maxlength="160">
        <button class="btn mini oro" aria-label="Agregar sub-meta">${ic("mas")} Agregar sub-meta</button></form>
      ${generales.length || !subs.length ? `<article class="smc smc-general${abiertoG ? " abierta" : ""}">
        <div class="smc-cab"><span class="smc-num vacio" aria-hidden="true">·</span><b class="smc-texto">Para toda la meta</b>${chipPlan("g", generales)}</div>
        ${abiertoG ? `<div class="smc-pasos sm">${generales.map(([p, k]) => paso(p, k).replace('</div>', "") + (subs.length ? `<select class="pm-mover" data-acc-change="planMetaMover" data-arg="${m.id}|${k}" aria-label="Pasar a una sub-meta"><option value="">Toda la meta</option>${subs.map(([i, t]) => `<option value="${i}">${i + 1}. ${esc(t.length > 38 ? t.slice(0, 37) + "…" : t)}</option>`).join("")}</select>` : "") + "</div>").join("")}${nuevoPaso(null, "Nuevo paso para toda la meta")}</div>` : ""}
      </article>` : ""}
      ${c ? `<p class="suave sm-nota">${ic("brujula")} Sincronizadas con ${esc(Mandala.nombre(m.eje || "CON"))} en tu Brújula de ${m.anio}.</p>` : ""}`;
  }
  /** Ganada: las 8 primeras son los pasos de la Brújula (#hecho); las que pasan de 8, o sin Brújula, se guardan aparte
   *  en «ganadas:a:<id>» del libro metas. Así todas se marcan igual: el número se vuelve ✓. */
  const SubGanadas = window.SubGanadas = {
    clave: id => `ganadas:a:${id}`,
    lista(id) { return String(respuesta(this.clave(id)) || "").split(",").filter(Boolean).map(Number); },
    es(m, c, i) { return c && i < Sincro.PASOS ? MetodoCima.leer(c.id, i).cumplido : this.lista(m.id).includes(i); },
    async poner(id, l) { await responder("metas", this.clave(id), [...new Set(l)].sort((a, b) => a - b).join(",")); },
  };
  ACC.smGanada = async (el, arg) => {
    const [id, i] = arg.split("|").map(Number), m = Store.get("meta_anio", id); if (!m) return;
    const c = Sincro.casillaDe("meta_anio", m);
    if (c && i < Sincro.PASOS) return ACC.mdGanado(el, `${c.id}|${i}`);
    const l = SubGanadas.lista(id); await SubGanadas.poner(id, l.includes(i) ? l.filter(x => x !== i) : [...l, i]); pintarDetalle();
  };
  // Al quitar una sub-meta, las ganadas de abajo suben un número (igual que su plan y sus fechas)
  if (window.Sincro) {
    const base = Sincro.ponerLinea.bind(Sincro);
    Sincro.ponerLinea = async function (tipo, id, i, texto) {
      const antes = Sincro.lineas(Store.get(tipo, id)?.subMetas).length;
      await base(tipo, id, i, texto);
      if (tipo !== "meta_anio" || Sincro.lineas(Store.get(tipo, id)?.subMetas).length >= antes) return;
      const l = SubGanadas.lista(id); if (l.length) await SubGanadas.poner(id, l.filter(x => x !== i).map(x => x > i ? x - 1 : x));
    };
  }
  ACC.smAbrir = (_, k) => { estado.smAbierta = estado.smAbierta === k ? null : k; pintarDetalle(); };
  ACC.mcDetalles = () => { estado.mcDetalles = !estado.mcDetalles; pintarDetalle(); };
  ACC.metaTab = (_, id) => { estado.metaTab = id; pintarDetalle(); };
})();

/* Las sub-metas largas se leen completas: el texto pasa a la línea siguiente en vez de cortarse (sobre todo en el teléfono).
 * Enter guarda (no agrega un salto de línea) y el alto se ajusta al texto. */
(() => {
  const ajustar = t => { t.style.height = "auto"; t.style.height = t.scrollHeight + "px"; };
  document.addEventListener("input", e => { if (e.target.matches?.("textarea.smc-texto")) ajustar(e.target); });
  document.addEventListener("keydown", e => { if (e.key === "Enter" && e.target.matches?.("textarea.smc-texto")) { e.preventDefault(); e.target.blur(); } });
  const todos = () => document.querySelectorAll("textarea.smc-texto").forEach(ajustar);
  new MutationObserver(() => requestAnimationFrame(todos)).observe(document.documentElement, { childList: true, subtree: true });
  addEventListener("resize", todos);
})();
