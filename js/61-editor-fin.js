"use strict";
/* =========================================================================
 * SuRoute · Ascenso financiero › Salud financiera › Estrategias y compromisos
 * Editor de la biblioteca del diagnóstico: estrategias (el plan de acción), compromisos y pruebas de resistencia.
 * Solo la moderación lo ve (la pestaña vive en el panel de Moderación). Se edita una copia de trabajo y se guarda
 * en la tabla fin_contenido; «Restaurar» vuelve a lo precargado en la app. Los textos admiten {variables}.
 * ========================================================================= */
(function () {
  const TIPOS = [["escalones", "Escalones de la rúbrica"], ["estrategias", "Estrategias y compromisos"], ["estres", "Pruebas de resistencia"]];
  const EDF = { tipo: "escalones", lista: null, sucio: false, abierto: null, ocupado: false };
  const F = () => window.finContenido;
  const copia = x => JSON.parse(JSON.stringify(x));
  const cargarLista = () => { EDF.lista = copia(F().lista(EDF.tipo)); EDF.sucio = false; EDF.abierto = null; };
  const nuevoId = () => "x" + Date.now().toString(36) + Math.random().toString(36).slice(2, 5);
  const opts = (pares, v) => pares.map(([k, t]) => `<option value="${esc(String(k))}"${String(k) === String(v) ? " selected" : ""}>${esc(t)}</option>`).join("");
  const campo2 = (et, html, ayuda = "") => `<label class="edf-campo"><span>${et}</span>${html}${ayuda ? `<small>${ayuda}</small>` : ""}</label>`;
  const txt = (i, k, v, filas = 0) => filas ? `<textarea data-edf="${i}|${k}" rows="${filas}">${esc(v ?? "")}</textarea>` : `<input data-edf="${i}|${k}" value="${esc(v ?? "")}">`;

  function formItem(x, i) {
    const f = F(), cuando = Object.entries(f.CUANDO).map(([k, [t]]) => [k, t]);
    const activo = `<label class="edf-activo"><input type="checkbox" data-edf="${i}|activo" ${x.activo !== false ? "checked" : ""}> Activa</label>`;
    let cuerpoF = "";
    if (EDF.tipo === "estrategias") cuerpoF = `
      ${campo2("Título", txt(i, "titulo", x.titulo))}
      <div class="edf-fila">${campo2("Dimensión", `<select data-edf="${i}|dim">${opts(Object.entries(f.DIMS), x.dim)}</select>`)}
        ${campo2("Horizonte", `<select data-edf="${i}|h">${opts([[1, "Este mes"], [3, "3 meses"], [12, "12 meses"]], x.h)}</select>`)}
        ${campo2("Prioridad", `<input type="number" min="0" max="200" data-edf="${i}|prio" value="${Number(x.prio) || 0}">`, "Más alta = sale primero")}</div>
      <fieldset class="edf-niveles"><legend>Para qué nivel de su dimensión en la rúbrica</legend>${f.NIVEL_TXT.map((t, n) => `<label><input type="checkbox" data-edf="${i}|niv${n}" ${(x.niveles || [1, 2, 3]).map(Number).includes(n) ? "checked" : ""}> ${t}</label>`).join("")}</fieldset>
      ${campo2("Condición extra (opcional)", `<select data-edf="${i}|cuando">${opts(cuando, x.cuando)}</select>`, "«Siempre» si basta con el nivel de la rúbrica")}
      ${campo2("Por qué (con sus cifras)", txt(i, "por", x.por, 3))}
      ${campo2("Pasos", `<textarea data-edf="${i}|pasos" rows="5">${esc((x.pasos || []).join("\n"))}</textarea>`, "Un paso por línea")}
      ${campo2("Sabrás que funciona cuando…", txt(i, "mide", x.mide))}
      ${campo2("Fuente", txt(i, "fuente", x.fuente))}
      ${campo2("Su compromiso: me comprometo a…", `<textarea data-edf="${i}|comp_texto" rows="2">${esc(x.compromiso?.texto ?? "")}</textarea>`, "Sale en «Mis compromisos» cuando esta estrategia aparece en el plan")}
      <div class="edf-fila">${campo2("Cada cuánto", `<input data-edf="${i}|comp_frec" value="${esc(x.compromiso?.frec ?? "")}">`)}${campo2("Meta del compromiso", `<input data-edf="${i}|comp_meta" value="${esc(x.compromiso?.meta ?? "")}">`)}</div>`;
    else if (EDF.tipo === "compromisos") cuerpoF = `
      ${campo2("Me comprometo a…", txt(i, "texto", x.texto, 2))}
      <div class="edf-fila">${campo2("Cada cuánto", txt(i, "frec", x.frec))}${campo2("Meta", txt(i, "meta", x.meta))}
        ${campo2("Prioridad", `<input type="number" min="0" max="200" data-edf="${i}|prio" value="${Number(x.prio) || 0}">`)}</div>
      ${campo2("Cuándo aplica", `<select data-edf="${i}|cuando">${opts(cuando, x.cuando)}</select>`)}`;
    else if (EDF.tipo === "escalones") cuerpoF = `
      ${campo2("Título del escalón", txt(i, "titulo", x.titulo))}
      <div class="edf-fila">${campo2("Dimensión de la rúbrica", `<select data-edf="${i}|dim">${opts([...Object.entries(f.DIMS), ["libertad", "La cumbre: libertad financiera"]], x.dim)}</select>`)}
        ${campo2("Lleva al nivel", `<select data-edf="${i}|nivel">${opts([[2, "Frágil"], [1, "Estable"], [0, "Sólida"]], x.nivel)}</select>`, "En la cumbre no cuenta")}</div>
      <div class="edf-fila">${campo2("Qué mide", `<select data-edf="${i}|tipo">${opts(Object.entries(f.TIPOS_ESCALON), x.tipo)}</select>`)}
        ${campo2("Valor", `<input type="number" min="0" step="0.5" data-edf="${i}|valor" value="${Number(x.valor) || 0}">`, "Meses, porcentaje, años o pesos según lo que mide. Para que coincida con la rúbrica, usa sus mismos cortes")}</div>
      ${campo2("Nota (opcional)", txt(i, "nota", x.nota, 2), "Un consejo corto que se muestra bajo el escalón")}`;
    else cuerpoF = `
      ${campo2("Título del escenario", txt(i, "titulo", x.titulo))}
      <div class="edf-fila">${campo2("Tipo de prueba", `<select data-edf="${i}|tipo">${opts(Object.entries(f.TIPOS_ESTRES), x.tipo)}</select>`)}
        ${campo2("Valor", `<input type="number" min="0" max="100" step="0.5" data-edf="${i}|valor" value="${Number(x.valor) || 0}">`, "Porcentaje, puntos o meses según el tipo")}</div>`;
    const titulo = x.titulo || x.texto || "(sin texto)", chips = EDF.tipo === "estrategias" ? `<small>${esc(f.DIMS[x.dim] || "")} · ${(x.niveles || [1, 2, 3]).map(n => f.NIVEL_TXT[n]).join(", ")} · ${({ 1: "este mes", 3: "3 meses", 12: "12 meses" })[x.h] || ""} · prioridad ${x.prio || 0}</small>`
      : EDF.tipo === "compromisos" ? `<small>prioridad ${x.prio || 0} · ${esc(f.CUANDO[x.cuando]?.[0] || "")}</small>`
      : EDF.tipo === "escalones" ? `<small>${esc(x.dim === "libertad" ? "La cumbre" : (f.DIMS[x.dim] || "") + " → " + (f.NIVEL_TXT[x.nivel] || ""))} · ${esc(f.TIPOS_ESCALON[x.tipo] || "")}</small>` : `<small>${esc(f.TIPOS_ESTRES[x.tipo] || "")}</small>`;
    return `<details class="edf-item${x.activo === false ? " inactivo" : ""}" ${EDF.abierto === i ? "open" : ""} data-edf-i="${i}">
      <summary><span><b>${esc(titulo)}</b>${chips}</span>${x.activo === false ? `<em>Inactiva</em>` : ""}${ic("abajo")}</summary>
      <div class="edf-form">${activo}${cuerpoF}
        <div class="botones"><button class="btn mini" data-acc="edfDuplicar" data-arg="${i}">${ic("copiar")} Duplicar</button><button class="btn mini peligro" data-acc="edfQuitar" data-arg="${i}">${ic("borrar")} Eliminar</button></div></div></details>`;
  }

  window.vistaContenidoFin = () => {
    const f = F(); if (!f) return hoja(`<p>No se pudo cargar la biblioteca.</p>`);
    if (!EDF.lista) cargarLista();
    const pers = f.personalizado(EDF.tipo);
    const vars = Object.entries(f.VARS).map(([k, [t]]) => `<li><code>{${k}}</code><span>${esc(t)}</span></li>`).join("");
    return hoja(`<p class="suave" style="margin-top:0">Lo que edites aquí cambia el diagnóstico de todas las personas: sus escalones y su plan de acción, todo atado a la rúbrica de evaluación: cada escalón es un criterio para subir de nivel en una dimensión y cada estrategia se elige por el nivel de su dimensión (y trae su compromiso). Además, cada elemento aparece solo cuando se cumple su condición «Cuándo aplica».</p>
      <div class="mod-tabs" role="tablist">${TIPOS.map(([k, t]) => `<button role="tab" aria-selected="${EDF.tipo === k}" data-acc="edfTipo" data-arg="${k}">${t}</button>`).join("")}</div>
      <div class="edf-barra"><span class="edf-estado ${pers ? "pers" : ""}">${pers ? "Personalizado" : "Predeterminado"} · ${EDF.lista.length} ${EDF.lista.length === 1 ? "elemento" : "elementos"}${EDF.sucio ? " · <b>cambios sin guardar</b>" : ""}</span>
        <button class="btn mini" data-acc="edfAgregar">${ic("mas")} Agregar</button>
        <button class="btn mini" data-acc="edfRestaurar" ${pers || EDF.sucio ? "" : "disabled"}>Restaurar lo predeterminado</button>
        <button class="btn mini lleno" data-acc="edfGuardar" ${EDF.sucio && !EDF.ocupado ? "" : "disabled"}>${EDF.ocupado ? "Guardando…" : "Guardar cambios"}</button></div>
      ${EDF.tipo !== "estres" && EDF.tipo !== "escalones" ? `<details class="edf-vars"><summary>Variables que puedes usar en los textos</summary><p class="suave">Escríbelas entre llaves; se reemplazan con las cifras de cada persona.</p><ul>${vars}</ul></details>` : ""}
      <div class="edf-lista">${EDF.lista.map(formItem).join("")}</div>
      <p class="suave" style="font-size:12.5px">Después de guardar, mira el resultado en Ascenso financiero › Salud financiera › Diagnóstico, o descarga el análisis en PDF.</p>`, "edf");
  };

  /* Su propia pantalla dentro de Ascenso financiero (junto al diagnóstico que alimenta); solo la ve la moderación */
  DET["finanzas.contenido"] = () => {
    if (window.finBloqueado?.()) return pantallaBloqueo();
    const ok = typeof MOD !== "undefined" && MOD.soy;
    return cab(av(ic("editar"), "var(--burdeos)"), "Estrategias, compromisos y escalones", "Ascenso financiero · contenido del diagnóstico", ojoAsc()) + cuerpo(
      migasAsc([["Balance general", "b"], ["Salud financiera", "salud"], ["Estrategias, compromisos y escalones", ""]]) +
      (ok ? vistaContenidoFin() : hoja(`<p>Esta sección es solo para el equipo de SuRoute.</p>`)), "max-width:860px");
  };
  /** El botón que abre el editor, en el diagnóstico (solo para la moderación). */
  /** El mismo botón, pero abre directo la pestaña de escalones (va junto a «Escalones hacia la libertad»). */
  window.botonEditarEscalones = () => typeof MOD !== "undefined" && MOD.soy ? `<button class="btn mini" data-acc="edfAbrirEscalones">${ic("editar")} Editar escalones</button>` : "";
  window.botonEditarContenido = () => { if (typeof MOD !== "undefined" && MOD.soy === null && Store.nube) comprobarModeracion().then(() => { if (MOD.soy && estado.sel === "salud") pintarDetalle(); });
    return typeof MOD !== "undefined" && MOD.soy ? `<button class="btn mini" data-sel="contenido">${ic("editar")} Editar estrategias, compromisos y escalones</button>` : ""; };
  // Cambios en los campos: van a la copia de trabajo sin repintar (para no perder el foco)
  const alCambiar = e => {
    const el = e.target.closest?.("[data-edf]"); if (!el || !EDF.lista) return;
    const [i, k] = el.dataset.edf.split("|"), x = EDF.lista[Number(i)]; if (!x) return;
    if (/^niv\d$/.test(k)) { const n = Number(k[3]), set = new Set((x.niveles || [1, 2, 3]).map(Number)); el.checked ? set.add(n) : set.delete(n); x.niveles = [...set].sort(); }
    else if (k.startsWith("comp_")) { x.compromiso = { texto: "", frec: "", meta: "", ...(x.compromiso || {}) }; x.compromiso[k.slice(5)] = el.value; }
    else x[k] = k === "activo" ? el.checked : k === "pasos" ? el.value.split("\n").map(t => t.trim()).filter(Boolean) : ["h", "prio", "valor", "nivel"].includes(k) ? Number(el.value) : el.value;
    EDF.abierto = Number(i);
    if (!EDF.sucio) { EDF.sucio = true; const b = document.querySelector('[data-acc="edfGuardar"]'); if (b) b.disabled = false; const r = document.querySelector('[data-acc="edfRestaurar"]'); if (r) r.disabled = false;
      const s = document.querySelector(".edf-estado"); if (s && !s.innerHTML.includes("sin guardar")) s.insertAdjacentHTML("beforeend", " · <b>cambios sin guardar</b>"); }
  };
  document.addEventListener("input", alCambiar); document.addEventListener("change", alCambiar);
  document.addEventListener("toggle", e => { const d = e.target; if (d.matches?.(".edf-item") && d.open) EDF.abierto = Number(d.dataset.edfI); }, true);

  const confirmarSalir = () => !EDF.sucio || confirm("Tienes cambios sin guardar. ¿Descartarlos?");
  Object.assign(ACC, {
    edfAbrirEscalones() { EDF.tipo = "escalones"; cargarLista(); ir("finanzas", "contenido"); },
    edfTipo(_, k) { if (k === EDF.tipo || !confirmarSalir()) return; EDF.tipo = k; cargarLista(); pintarDetalle(); },
    edfAgregar() {
      const base = EDF.tipo === "estrategias" ? { dim: "gastar", h: 1, prio: 50, cuando: "siempre", niveles: [1, 2, 3], titulo: "Nueva estrategia", fuente: "", por: "", pasos: [], mide: "", compromiso: { texto: "", frec: "Cada mes", meta: "" } }
        : EDF.tipo === "compromisos" ? { prio: 50, cuando: "siempre", texto: "Nuevo compromiso", frec: "Cada mes", meta: "" } : EDF.tipo === "escalones" ? { dim: "ahorrar", nivel: 1, tipo: "ahorro", valor: 10, nota: "", titulo: "Nuevo escalón" } : { tipo: "baja_ingreso", valor: 10, titulo: "Nuevo escenario" };
      EDF.lista.unshift({ id: nuevoId(), activo: true, ...base }); EDF.abierto = 0; EDF.sucio = true; pintarDetalle();
    },
    edfDuplicar(_, i) { const x = EDF.lista[Number(i)]; if (!x) return; EDF.lista.splice(Number(i) + 1, 0, { ...copia(x), id: nuevoId(), titulo: x.titulo ? x.titulo + " (copia)" : x.titulo }); EDF.abierto = Number(i) + 1; EDF.sucio = true; pintarDetalle(); },
    edfQuitar(_, i) { const x = EDF.lista[Number(i)]; if (!x || !confirm(`¿Eliminar «${x.titulo || x.texto}»?`)) return; EDF.lista.splice(Number(i), 1); EDF.abierto = null; EDF.sucio = true; pintarDetalle(); },
    async edfGuardar() {
      if (!EDF.sucio || EDF.ocupado) return; EDF.ocupado = true; pintarDetalle();
      try { await finContenidoGuardar(EDF.tipo, EDF.lista); EDF.sucio = false; toast("Contenido financiero guardado: ya lo ven todas las personas"); }
      catch (e) { console.error(e); toast("No se pudo guardar. ¿Ejecutaste supabase/2026-12-04-fin-contenido.sql? Revisa tu conexión."); }
      finally { EDF.ocupado = false; pintarDetalle(); }
    },
    async edfRestaurar() {
      if (!confirm("¿Volver al contenido predeterminado? Se pierde lo personalizado de esta sección.")) return;
      try { if (F().personalizado(EDF.tipo)) await finContenidoGuardar(EDF.tipo, null); cargarLista(); toast("Restaurado lo predeterminado"); }
      catch (e) { console.error(e); toast("No se pudo restaurar. Revisa tu conexión."); }
      pintarDetalle();
    },
  });
  addEventListener("beforeunload", e => { if (EDF.sucio) { e.preventDefault(); e.returnValue = ""; } });
})();
