"use strict";
/* ======================================================================
 * Biblioteca SuRoute: libros, guías, bonos y planificadores, con muestra gratis, lectura privada y PDF para descargar.
 * Igual que Android (Biblioteca.kt) e iPhone (BibliotecaVista.swift). SQL: supabase/2026-12-16-biblioteca.sql.
 *
 *  · Catálogo: la tabla «obras» (la edita Brian desde el panel). Si no hay nube, el índice que trae la app.
 *  · Lectura completa: depósito privado «biblioteca» › obras/<id>.json, solo si public.puede_leer() lo permite
 *    (mientras la tienda esté «abierta», cualquiera con cuenta). Se guarda en el teléfono para leer sin conexión.
 *  · Muestra gratis: muestras/<id>.json (la primera sección). Sin cuenta o sin compra, se lee la muestra.
 *  · Descargar: pdf/<id>.pdf con un enlace firmado que vence en minutos.
 *  · Transición: mientras Brian no suba el paquete, se lee lo que trae la app (assets/content).
 *  · Panel (solo moderación): catálogo, PDF, texto desde Word (.docx) y editor del texto en la app.
 * ====================================================================== */
(() => {
  const BUCKET = "biblioteca", CACHE = "suroute-biblioteca";
  const COLS = [["lecturas", "Libros"], ["finanzas", "Ascenso financiero"], ["ruta", "Guías de tu ruta"], ["herramientas", "Herramientas"], ["bonos", "Bonos"], ["planificadores", "Planificadores para imprimir"], ["facilitador", "Facilitadores"]];
  const COL = Object.fromEntries(COLS);
  const CON_ID = ["prompt", "scale", "check", "choice", "inputTable"];
  const BIB = window.BIB = { acceso: undefined, enNube: false, tienda: true, ed: null, ocupado: "" };
  const sb = () => Store.nube?.sb;
  const ficha = id => (Contenido.indice || []).find(x => x.id === id);
  const moderador = () => typeof MOD !== "undefined" && MOD.soy === true;
  const desdeFila = o => ({ id: o.id, title: o.titulo, subtitle: o.subtitulo, category: o.coleccion, order: o.orden, kind: o.tipo, descripcion: o.descripcion, precio: o.precio_cop,
    gratis: o.gratis, publicada: o.publicada, version: o.version, sections: o.secciones, inputs: o.campos, mb: o.mb, pdf: o.pdf, lectura: o.lectura, actualizada: o.actualizada });
  const norm = s => String(s || "").normalize("NFKD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
  const campos = bl => bl.flatMap(b => b.type === "callout" ? campos(b.blocks || []) : CON_ID.includes(b.type) ? [b] : []);
  const plataCOP = v => v == null ? "" : "$" + Number(v).toLocaleString("es-CO");

  /** ¿Lee la obra completa? null = sin biblioteca en la nube todavía (se usa lo que trae la app). */
  BIB.puede = id => BIB.acceso === null ? ficha(id)?.enApp !== false : !!(BIB.acceso?.has(id) || ficha(id)?.gratis);

  async function cacheLeer(k) { try { const c = await caches.open(CACHE); const r = await c.match("/bib/" + k); return r ? r.json() : null; } catch { return null; } }
  async function cacheGuardar(k, j) { try { const c = await caches.open(CACHE); await c.put("/bib/" + k, new Response(JSON.stringify(j), { headers: { "Content-Type": "application/json" } })); } catch { /* sin caché */ } }

  async function cargarAcceso() {
    if (!sb()) { BIB.acceso = null; return; }
    try {
      const [{ data, error }, t] = await Promise.all([sb().rpc("mis_obras"), sb().from("tienda").select("abierta").eq("id", 1).maybeSingle()]);
      if (error) throw error;
      BIB.acceso = new Set((data || []).map(x => typeof x === "string" ? x : Object.values(x)[0]));
      BIB.tienda = t?.data?.abierta !== false;
    } catch { BIB.acceso = null; }
  }

  // ---------------------------------------------------------------- catálogo y lectura (reemplazan los de 03-detalle)
  Contenido.cargarIndice = async function () {
    if (this._i && this._bib) return; this._i = true; this._bib = true; this._conNube = !!sb();
    let local = []; try { local = await this.json("content/index.json"); } catch { local = window.RUTACIMA_INDICE || []; }
    let nube = null;
    if (sb()) { try { const { data, error } = await sb().from("obras").select("*"); if (!error && data?.length) nube = data.map(desdeFila); } catch { /* sin tabla aún */ } }
    const m = new Map(local.map(x => [x.id, x])); (nube || []).forEach(x => m.set(x.id, { ...(m.get(x.id) || {}), ...x }));
    BIB.enNube = !!nube;
    this.indice = [...m.values()].sort((a, b) => (a.order ?? 99) - (b.order ?? 99));
    await cargarAcceso();
    if (sb() && typeof comprobarModeracion === "function") comprobarModeracion().then(() => { if (moderador() && estado.sec === "aprende") pintarLista(); });
    if (estado.sec === "aprende") { pintarLista(); pintarDetalle(); }
  };
  /** La cuenta se conecta después de arrancar: entonces se vuelve a pedir el catálogo (con la nube y los accesos). */
  BIB.revisar = () => { if (Contenido._bib && sb() && !Contenido._conNube && Contenido._i) { Contenido._i = false; Contenido.guias = {}; Object.keys(Contenido).filter(k => k.startsWith("_g")).forEach(k => delete Contenido[k]); Contenido.cargarIndice(); } };
  Contenido.guia = async function (id) {
    BIB.revisar();
    if (this.guias[id] || this["_g" + id]) return this.guias[id];
    this["_g" + id] = true;
    if (!this.indice) await this.cargarIndice();
    this.guias[id] = await BIB.leer(id);
    if (estado.sel === "wb:" + id) pintarDetalle();
    return this.guias[id];
  };
  BIB.leer = async id => {
    const x = ficha(id);
    const completa = async () => {
      if (BIB.acceso && BIB.puede(id) && sb()) {
        const k = `${id}-${x?.version || 0}`, c = await cacheLeer(k); if (c) return c;
        const { data, error } = await sb().storage.from(BUCKET).download(`obras/${id}.json`);
        if (!error && data) { const j = JSON.parse(await data.text()); cacheGuardar(k, j); return j; }
      }
      if (BIB.puede(id)) { try { return await Contenido.json(`content/${id}.json`); } catch { /* no viene en la app */ } }
      return null;
    };
    const g = await completa().catch(() => null);
    const datos = x ? { title: x.title, subtitle: x.subtitle, category: x.category } : {};
    if (g?.sections?.length) return { ...g, ...datos };
    let m = null;
    if (sb()) { try { const { data } = await sb().storage.from(BUCKET).download(`muestras/${id}.json`); if (data) m = JSON.parse(await data.text()); } catch { /* sin muestra en la nube */ } }
    if (!m) { try { m = await Contenido.json(`content/muestras/${id}.json`); } catch { /* sin muestra */ } }
    return { ...(m || { id, sections: [] }), ...datos, muestra: true };
  };
  BIB.descargar = async id => {
    const x = ficha(id);
    if (!sb()) return toast("Inicia sesión para descargar");
    if (!BIB.puede(id)) return toast("Esta obra aún no está en tu biblioteca");
    try {
      const nombre = (x?.title || id).replace(/[\\/:*?"<>|¿?]/g, "").trim() + ".pdf";
      const { data, error } = await sb().storage.from(BUCKET).createSignedUrl(`pdf/${id}.pdf`, 600, { download: nombre });
      if (error) throw error;
      const a = document.createElement("a"); a.href = data.signedUrl; a.rel = "noopener"; document.body.append(a); a.click(); a.remove();
    } catch { toast("No se pudo descargar el PDF. Intenta de nuevo."); }
  };

  /** Lo que va en el lector, debajo de la sección: descargar el PDF o el candado de la muestra. */
  window.bibExtra = (id, g, i) => {
    const x = ficha(id) || {}, secs = g.sections || [], ultima = i >= secs.length - 1;
    const bajar = x.pdf && BIB.puede(id) && sb() ? `<button class="btn" data-acc="bibDescargar" data-arg="${esc(id)}">${ic("descargar")} Descargar PDF</button>` : "";
    const editar = moderador() ? `<button class="btn" data-sel="bibobra:${esc(id)}">${ic("editar")} Editar esta obra</button>` : "";
    let candado = "";
    if (g.muestra && ultima) {
      const total = g.total || x.sections || secs.length;
      candado = hoja(`<div class="bib-candado">${ic("candado")}<div><h3>Hasta aquí llega la muestra gratis</h3>
        <p>Leíste ${secs.length} de ${total} secciones de <b>${esc(x.title || g.title || "")}</b>.${x.precio ? ` Precio: <b>${plataCOP(x.precio)}</b>.` : ""}</p>
        <p class="suave">${!sb() ? "Inicia sesión o crea tu cuenta para leerla completa." : BIB.tienda ? "Vuelve a abrirla en un momento: tu acceso se está actualizando." : "Muy pronto podrás comprarla aquí y leerla completa en la web, Android e iPhone."}</p></div></div>`);
    }
    return (bajar || editar ? `<div class="botones bib-acciones">${bajar}${editar}</div>` : "") + candado;
  };

  /** Ficha de una obra para imprimir (planificadores): no se lee en la app, se descarga. */
  const lectorBase = DET["aprende.wb"];
  DET["aprende.wb"] = id => {
    const x = ficha(id);
    if (x?.kind !== "imprimible") return lectorBase(id);
    const puede = BIB.puede(id) && sb();
    return cab(av(ic("pdf"), "var(--oro)"), esc(x.title), esc(x.subtitle || "")) + cuerpo(
      `<div class="arte-cabecera" aria-hidden="true">${window.Arte ? Arte.cordillera(id, null, { bandera: true }) : ""}</div>` +
      hoja(`${x.descripcion ? `<p>${esc(x.descripcion)}</p>` : `<p>Para imprimir en tamaño carta (21,59 × 27,94 cm) y llenar a mano, al ritmo de tu ascenso.</p>`}
        <p class="suave">${x.pdf ? `PDF${x.mb ? ` · ${String(x.mb).replace(".", ",")} MB` : ""}` : "El PDF se está preparando."}${x.precio ? ` · ${plataCOP(x.precio)}` : ""}</p>
        <div class="botones">${x.pdf ? (puede ? `<button class="btn lleno" data-acc="bibDescargar" data-arg="${esc(id)}">${ic("descargar")} Descargar para imprimir</button>`
          : `<span class="bib-chip">${ic("candado")} ${sb() ? "Muy pronto podrás comprarlo aquí" : "Inicia sesión para descargarlo"}</span>`) : ""}
          ${moderador() ? `<button class="btn" data-sel="bibobra:${esc(id)}">${ic("editar")} Editar</button>` : ""}</div>`), "max-width:860px");
  };

  /** La etiqueta de la lista: muestra, PDF o para imprimir. */
  // La web arranca antes de cargar este archivo: se vuelve a pedir el catálogo, ahora con la nube y los accesos
  Contenido.cargarIndice();
  window.bibEtiqueta = x => x.kind === "imprimible" ? "Para imprimir" : BIB.puede(x.id) ? (x.pdf ? "PDF" : "") : "Muestra";
  window.BIB_COLS = COLS;

  // ---------------------------------------------------------------- panel de la biblioteca (moderación)
  const estadoOb = x => `${x.lectura !== false && x.kind !== "imprimible" ? `<span class="bib-ok">${ic("check")} Lectura</span>` : ""}<span class="${x.pdf ? "bib-ok" : "bib-falta"}">${ic(x.pdf ? "check" : "pdf")} ${x.pdf ? "PDF" : "Sin PDF"}</span>${x.publicada === false ? `<span class="bib-falta">Oculta</span>` : ""}`;
  DET["aprende.bibpanel"] = () => {
    if (!moderador()) { if (sb() && typeof comprobarModeracion === "function") comprobarModeracion().then(() => moderador() && pintarDetalle()); return cab(av(ic("aprende"), "var(--burdeos)"), "Panel de la biblioteca", "") + cuerpo(hoja(`<p>Esta sección es solo para el equipo de SuRoute.</p>`)); }
    const l = Contenido.indice || [];
    const filas = COLS.map(([c, n]) => { const xs = l.filter(x => x.category === c); return xs.length ? `<h3 class="bib-h">${esc(n)}</h3><ul class="bib-panel">${xs.map(x => `<li><button type="button" data-sel="bibobra:${esc(x.id)}">
      <span><b>${esc(x.title)}</b><small>${esc(x.subtitle || "")}${x.version ? ` · versión ${x.version}` : ""}${x.precio ? ` · ${plataCOP(x.precio)}` : ""}</small></span><span class="bib-est">${estadoOb(x)}</span></button></li>`).join("")}</ul>` : ""; }).join("");
    return cab(av(ic("aprende"), "var(--burdeos)"), "Panel de la biblioteca", "Sube, actualiza y edita tus libros, guías y planificadores") + cuerpo(
      (BIB.enNube ? "" : hoja(`<p class="bib-aviso">${ic("info")} <span>La biblioteca aún no está en Supabase. Corre <b>supabase/2026-12-16-biblioteca.sql</b> en el editor SQL y vuelve a abrir esta página; después sube el paquete.</span></p>`)) +
      hoja(`<h3 style="margin-top:0">Acceso</h3>
        <label class="opcion"><input type="checkbox" data-acc-change="bibTienda" ${BIB.tienda ? "checked" : ""}> Acceso abierto: cualquiera con cuenta lee y descarga todo</label>
        <p class="suave" style="margin:6px 0 0">Déjalo así hasta activar la pasarela de pago. Al quitarlo, cada persona ve la muestra gratis y lo que haya comprado.</p>`) +
      hoja(`<h3 style="margin-top:0">Subir varias a la vez</h3>
        <p class="suave" style="margin:0 0 8px">Elige los archivos del paquete: <b>index.json</b> (el catálogo), las obras (<b>&lt;id&gt;.json</b>) y los PDF (<b>&lt;id&gt;.pdf</b>). Se reemplazan los que ya estén.</p>
        <label class="btn lleno bib-subir">${ic("nube")} Elegir archivos<input type="file" multiple accept=".json,.pdf,application/json,application/pdf" data-acc-change="bibPaquete" hidden></label>
        <p class="suave bib-progreso" aria-live="polite">${esc(BIB.ocupado)}</p>`) +
      hoja(`<div class="cab-lista-btn"><h3 style="margin:0">Obras</h3><button class="btn mini" data-acc="bibNueva">${ic("mas")} Nueva obra</button></div>${filas}`), "max-width:880px");
  };

  DET["aprende.bibobra"] = id => {
    const x = ficha(id);
    if (!moderador() || !x) return DET["aprende.bibpanel"]();
    const sel = COLS.map(([k, n]) => `<option value="${k}" ${k === x.category ? "selected" : ""}>${esc(n)}</option>`).join("");
    const migas = `<nav class="migas"><button data-sel="bibpanel">Panel de la biblioteca</button> › <span>${esc(x.title)}</span></nav>`;
    return cab(av(ic("editar"), "var(--burdeos)"), esc(x.title), "Editar la obra") + cuerpo(migas +
      hoja(`<form class="form" data-form="bibFicha" data-arg="${esc(id)}">
        <label class="campo"><span>Título</span><input name="titulo" maxlength="160" value="${esc(x.title)}" required></label>
        <label class="campo"><span>Subtítulo</span><input name="subtitulo" maxlength="240" value="${esc(x.subtitle || "")}"></label>
        <div class="bib-fila"><label class="campo"><span>Colección</span><select name="coleccion">${sel}</select></label>
          <label class="campo"><span>Orden</span><input name="orden" type="number" inputmode="numeric" value="${Number(x.order) || 100}"></label>
          <label class="campo"><span>Precio (COP)</span><input name="precio" inputmode="numeric" placeholder="Sin precio aún" value="${x.precio ?? ""}"></label></div>
        <label class="campo"><span>Descripción para la ficha</span><textarea name="descripcion" rows="4" maxlength="2000">${esc(x.descripcion || "")}</textarea></label>
        <label class="opcion"><input type="checkbox" name="gratis" ${x.gratis ? "checked" : ""}> Gratis completa (no solo la muestra)</label>
        <label class="opcion"><input type="checkbox" name="publicada" ${x.publicada !== false ? "checked" : ""}> Publicada (si la quitas, solo la ve la moderación)</label>
        <div class="botones"><button class="btn lleno">Guardar la ficha</button></div></form>`) +
      hoja(`<h3 style="margin-top:0">PDF para descargar ${x.pdf ? `<span class="bib-ok">${ic("check")} subido</span>` : `<span class="bib-falta">pendiente</span>`}</h3>
        <p class="suave" style="margin:0 0 8px">Expórtalo desde Word (Archivo › Guardar como › PDF) para que las portadas queden igual. Hasta 50 MB.</p>
        <div class="botones"><label class="btn lleno bib-subir">${ic("nube")} ${x.pdf ? "Reemplazar el PDF" : "Subir el PDF"}<input type="file" accept="application/pdf,.pdf" data-acc-change="bibPdf" data-arg="${esc(id)}" hidden></label>
          ${x.pdf ? `<button class="btn" data-acc="bibDescargar" data-arg="${esc(id)}">${ic("descargar")} Descargar</button>` : ""}</div>`) +
      (x.kind === "imprimible" ? "" : hoja(`<h3 style="margin-top:0">Texto para leer en la app ${x.version ? `<small class="suave">versión ${x.version}</small>` : ""}</h3>
        <p class="suave" style="margin:0 0 8px">Sube el Word (.docx) con los cambios: los títulos de nivel 1 se vuelven las secciones. Lo que la gente ya escribió en los campos se conserva. En las guías con campos para escribir, mejor edítalo aquí mismo.</p>
        <div class="botones"><label class="btn lleno bib-subir">${ic("nube")} Actualizar desde Word<input type="file" accept=".docx,application/vnd.openxmlformats-officedocument.wordprocessingml.document" data-acc-change="bibDocx" data-arg="${esc(id)}" hidden></label>
          <button class="btn" data-sel="bibtexto:${esc(id)}">${ic("editar")} Editar el texto aquí</button>
          <button class="btn" data-sel="wb:${esc(id)}">${ic("ojo")} Ver como lector</button></div>`)) +
      `<p class="suave bib-progreso" aria-live="polite">${esc(BIB.ocupado)}</p>`, "max-width:880px");
  };

  // Editor del texto en la app: una copia de trabajo; «Guardar» la sube como nueva versión
  const TIPOS_B = { heading: "Subtítulo", paragraph: "Párrafo", bullet: "Viñeta", quote: "Cita", prompt: "Pregunta para escribir", check: "Casilla", scale: "Escala 1 a 10", choice: "Opción", inputTable: "Tabla para llenar", table: "Tabla", callout: "Recuadro", image: "Imagen" };
  const textoDe = b => b.type === "heading" || b.type === "paragraph" || b.type === "bullet" || b.type === "quote" ? b.text : b.label ?? "";
  DET["aprende.bibtexto"] = id => {
    const x = ficha(id);
    if (!moderador() || !x) return DET["aprende.bibpanel"]();
    if (!BIB.ed || BIB.ed.id !== id) {
      BIB.ed = { id, obra: null, sec: 0, sucio: false };
      BIB.leer(id).then(g => { if (BIB.ed?.id === id) { BIB.ed.obra = JSON.parse(JSON.stringify(g)); pintarDetalle(); } });
    }
    const E = BIB.ed, g = E.obra;
    const migas = `<nav class="migas"><button data-sel="bibpanel">Panel</button> › <button data-sel="bibobra:${esc(id)}">${esc(x.title)}</button> › <span>Texto</span></nav>`;
    if (!g) return cab(av(ic("editar"), "var(--burdeos)"), esc(x.title), "Cargando…") + cuerpo(migas);
    if (g.muestra) return cab(av(ic("editar"), "var(--burdeos)"), esc(x.title), "Editar el texto") + cuerpo(migas + hoja(`<p>Solo está la muestra de esta obra. Sube primero el paquete o el Word completo.</p>`));
    const secs = g.sections, i = Math.min(E.sec, secs.length - 1), s = secs[i];
    const bloqueEd = (b, k) => {
      const editable = ["heading", "paragraph", "bullet", "quote", "prompt", "check", "scale", "choice"].includes(b.type);
      return `<li class="bib-b"><div class="bib-b-cab"><small>${esc(TIPOS_B[b.type] || b.type)}</small><span>
        <button type="button" class="rb" data-acc="bibMover" data-arg="${k}|-1" aria-label="Subir" ${k === 0 ? "disabled" : ""}>${ic("arriba")}</button>
        <button type="button" class="rb" data-acc="bibMover" data-arg="${k}|1" aria-label="Bajar" ${k === s.blocks.length - 1 ? "disabled" : ""}>${ic("abajo")}</button>
        <button type="button" class="rb" data-acc="bibQuitarB" data-arg="${k}" aria-label="Quitar">${ic("borrar")}</button></span></div>
        ${editable ? `<textarea rows="${Math.min(10, Math.max(2, Math.ceil(String(textoDe(b)).length / 90)))}" data-acc-change="bibTexto" data-arg="${k}">${esc(textoDe(b))}</textarea>${b.type === "choice" ? `<input value="${esc((b.options || []).join(" / "))}" data-acc-change="bibOpciones" data-arg="${k}" aria-label="Opciones separadas por /">` : ""}`
          : `<p class="suave" style="margin:0">${esc(b.type === "table" || b.type === "inputTable" ? (b.headers || []).join(" · ") : b.type === "callout" ? (b.blocks || []).map(textoDe).join(" ").slice(0, 160) : "")}</p>`}</li>`;
    };
    return cab(av(ic("editar"), "var(--burdeos)"), esc(x.title), "Editar el texto de la app") + cuerpo(migas +
      `<div class="tabs">${secs.map((y, k) => `<button data-acc="bibSec" data-arg="${k}" aria-pressed="${k === i}">${esc(y.title || `Sección ${k + 1}`)}</button>`).join("")}</div>` +
      hoja(`<label class="campo"><span>Título de la sección</span><input value="${esc(s.title || "")}" data-acc-change="bibTituloSec"></label>
        <ol class="bib-bloques">${s.blocks.map(bloqueEd).join("")}</ol>
        <div class="botones bib-agregar">${[["paragraph", "Párrafo"], ["heading", "Subtítulo"], ["bullet", "Viñeta"], ["prompt", "Pregunta para escribir"], ["check", "Casilla"]].map(([t, n]) => `<button type="button" class="btn mini" data-acc="bibAgregarB" data-arg="${t}">${ic("mas")} ${n}</button>`).join("")}</div>`) +
      `<div class="botones" style="justify-content:space-between"><span><button class="btn" data-acc="bibAgregarSec">${ic("mas")} Nueva sección</button>
        <button class="btn" data-acc="bibQuitarSec" ${secs.length <= 1 ? "disabled" : ""}>${ic("borrar")} Quitar esta sección</button></span>
        <button class="btn lleno" data-acc="bibGuardarTexto" ${E.sucio ? "" : "disabled"}>Guardar versión ${(x.version || 1) + 1}</button></div>
        <p class="suave bib-progreso" aria-live="polite">${E.sucio ? "Cambios sin guardar." : ""} ${esc(BIB.ocupado)}</p>`, "max-width:880px");
  };

  // ---------------------------------------------------------------- subir y guardar
  // La muestra gratis: las primeras secciones hasta unas 6.000 letras, como mucho 3, nunca la obra entera (igual que tools/obras.py)
  const muestraDe = d => { const s = d.sections || []; let tomar = 0, letras = 0;
    while (tomar < s.length && tomar < 3 && letras < 6000) { letras += (s[tomar].blocks || []).reduce((a, b) => a + String(b.text || b.label || "").length, 0); tomar++; }
    tomar = Math.min(tomar, Math.max(1, Math.ceil(s.length / 3)));   // como mucho un tercio de las secciones
    if (s.length === 1) return { ...d, sections: [{ ...s[0], blocks: (s[0].blocks || []).slice(0, Math.max(3, Math.floor((s[0].blocks || []).length / 3))) }], muestra: true, total: 1 };
    return { ...d, sections: s.slice(0, tomar), muestra: true, total: s.length }; };
  const contar = d => (d.sections || []).reduce((a, s) => a + campos(s.blocks || []).length, 0);
  const progreso = t => { BIB.ocupado = t; document.querySelectorAll(".bib-progreso").forEach(p => { p.textContent = t; }); };
  async function subir(ruta, cuerpoB, tipo) {
    const { error } = await sb().storage.from(BUCKET).upload(ruta, cuerpoB, { upsert: true, contentType: tipo, cacheControl: "60" });
    if (error) throw error;
  }
  /** Sube la obra (lectura + muestra) como nueva versión y actualiza su ficha. */
  async function guardarObra(id, d) {
    const x = ficha(id) || {}, version = (Number(x.version) || 1) + (x.version ? 1 : 0);
    const obra = { ...d, id, version };
    delete obra.muestra; delete obra.total;
    await subir(`obras/${id}.json`, new Blob([JSON.stringify(obra)], { type: "application/json" }), "application/json");
    await subir(`muestras/${id}.json`, new Blob([JSON.stringify(muestraDe(obra))], { type: "application/json" }), "application/json");
    const fila = { id, titulo: x.title || d.title || id, subtitulo: x.subtitle || d.subtitle || "", coleccion: x.category || d.category || "lecturas", orden: x.order ?? 100, tipo: "obra",
      version, secciones: obra.sections.length, campos: contar(obra), lectura: true, actualizada: new Date().toISOString() };
    const { error } = await sb().from("obras").upsert(fila);
    if (error) throw error;
    Object.assign(x, { version, sections: fila.secciones, inputs: fila.campos, lectura: true });
    delete Contenido.guias[id]; delete Contenido["_g" + id];
  }

  /** Word (.docx) → la obra: títulos 1 = secciones; 2 y 3 = subtítulos; viñetas, citas, tablas y negritas. */
  async function desdeWord(id, archivo) {
    if (!window.mammoth) await new Promise((ok, mal) => { const s = document.createElement("script"); s.src = "js/vendor/mammoth.browser.min.js"; s.onload = ok; s.onerror = mal; document.head.append(s); });
    const { value } = await mammoth.convertToHtml({ arrayBuffer: await archivo.arrayBuffer() });
    const doc = new DOMParser().parseFromString(`<body>${value}</body>`, "text/html");
    const md = el => { let t = ""; el.childNodes.forEach(n => { if (n.nodeType === 3) t += n.textContent; else if (/^(STRONG|B)$/.test(n.nodeName)) { const x = n.textContent; t += x.trim() ? x.replace(/^(\s*)(.*?)(\s*)$/s, "$1**$2**$3") : x; } else if (n.nodeName === "BR") t += " "; else if (n.nodeName !== "IMG") t += md(n); }); return t; };
    const limpio = t => { t = t.replace(/\s+/g, " ").trim(); return /^\*\*[^*]+\*\*$/.test(t) ? t.slice(2, -2) : t; };
    const hay1 = !!doc.querySelector("h1"), secs = []; let cur = { title: "Inicio", blocks: [] };
    const nueva = t => { if (cur.blocks.length || cur.title !== "Inicio") secs.push(cur); cur = { title: t, blocks: [] }; };
    for (const el of doc.body.children) {
      const t = limpio(md(el)), tag = el.nodeName;
      if (tag === "H1" || (!hay1 && tag === "H2")) { if (t) nueva(t); continue; }
      if (/^H[2-6]$/.test(tag)) { if (t) cur.blocks.push({ type: "heading", level: tag === "H2" ? 2 : 3, text: t.replace(/\*\*/g, "") }); continue; }
      if (tag === "UL" || tag === "OL") { el.querySelectorAll(":scope > li").forEach(li => { const x = limpio(md(li)); if (x) cur.blocks.push({ type: "bullet", text: x, mark: "•" }); }); continue; }
      if (tag === "TABLE") { const filas = [...el.querySelectorAll("tr")].map(tr => [...tr.children].map(td => limpio(td.textContent))); if (filas.length) cur.blocks.push({ type: "table", headers: filas[0], rows: filas.slice(1) }); continue; }
      if (tag === "BLOCKQUOTE") { if (t) cur.blocks.push({ type: "quote", text: t.replace(/\*\*/g, "") }); continue; }
      if (!t) continue;
      const letras = t.replace(/\*/g, "").replace(/[^A-Za-zÁÉÍÓÚÑáéíóúñ]/g, "");
      if (t.length < 70 && letras.length >= 3 && letras === letras.toUpperCase()) cur.blocks.push({ type: "heading", level: 2, text: t.replace(/\*\*/g, "") });
      else cur.blocks.push({ type: "paragraph", text: t });
    }
    if (cur.blocks.length) secs.push(cur);
    // La tabla de contenido del Word no hace falta: la app tiene sus pestañas
    for (let k = secs.length - 1; k >= 0; k--) if (["contenido", "indice", "tabla de contenido", "tabla de contenidos"].includes(norm(secs[k].title))) secs.splice(k, 1);
    const vieja = await BIB.leer(id).catch(() => null);
    const viejas = vieja && !vieja.muestra ? vieja.sections : [];
    // «Tu práctica» de la versión anterior se conserva si el Word no la trae (con sus campos y sus ids)
    const prac = viejas.find(s => norm(s.title) === "tu practica");
    if (prac && !secs.some(s => norm(s.title) === "tu practica")) secs.push(JSON.parse(JSON.stringify(prac)));
    // Cada sección conserva el id de la que tenía el mismo título
    const libres = new Map(); viejas.forEach(s => { const k = norm(s.title); libres.set(k, [...(libres.get(k) || []), s.id]); });
    const usados = new Set(); let n = 0;
    secs.forEach(s => { const l = libres.get(norm(s.title)); if (s.id) usados.add(s.id); else if (l?.length) { s.id = l.shift(); usados.add(s.id); } });
    const antes = new Set(viejas.map(s => s.id));
    secs.forEach(s => { if (!s.id) { do { n++; s.id = `${id}.w${n}`; } while (antes.has(s.id) || usados.has(s.id)); usados.add(s.id); } });
    const x = ficha(id) || {};
    return { id, title: x.title || id, subtitle: x.subtitle || "", category: x.category || "lecturas", order: x.order, kind: "obra", sections: secs.map(s => ({ id: s.id, title: s.title, blocks: s.blocks })) };
  }

  BIB.desdeWord = desdeWord;   // también para probarlo sin subir nada
  const nuevoIdBloque = () => `${BIB.ed.id}.e${Date.now().toString(36)}${Math.random().toString(36).slice(2, 5)}`;
  const marcarSucio = () => { if (!BIB.ed.sucio) { BIB.ed.sucio = true; const b = document.querySelector('[data-acc="bibGuardarTexto"]'); if (b) b.disabled = false; const p = document.querySelector(".bib-progreso"); if (p) p.textContent = "Cambios sin guardar."; } };
  const secEd = () => BIB.ed.obra.sections[Math.min(BIB.ed.sec, BIB.ed.obra.sections.length - 1)];
  Object.assign(ACC, {
    bibDescargar(_, id) { BIB.descargar(id); },
    async bibTienda(el) {
      const { error } = await sb().from("tienda").update({ abierta: el.checked }).eq("id", 1);
      if (error) { el.checked = !el.checked; return toast("No se pudo cambiar el acceso"); }
      BIB.tienda = el.checked; await cargarAcceso(); toast(el.checked ? "Acceso abierto para todos los que tienen cuenta" : "Ahora cada persona ve la muestra y lo que compró");
    },
    async bibPaquete(el) {
      const archivos = [...el.files]; el.value = ""; if (!archivos.length) return;
      let hechos = 0, fallos = [];
      try {
        const idx = archivos.find(f => f.name === "index.json");
        if (idx) {
          progreso("Subiendo el catálogo…");
          const l = JSON.parse(await idx.text());
          const filas = l.map(x => ({ id: x.id, titulo: x.title, subtitulo: x.subtitle || "", coleccion: x.category, orden: x.order ?? 100, tipo: x.kind || "obra",
            secciones: x.sections || 0, campos: x.inputs || 0, mb: x.mb ?? null, pdf: !!x.pdf, lectura: x.lectura !== false }));
          const { error } = await sb().from("obras").upsert(filas); if (error) throw error;
          hechos++;
        }
        for (const f of archivos.filter(f => f !== idx)) {
          const m = f.name.match(/^([a-z0-9_]{2,40})\.(json|pdf)$/); if (!m) { fallos.push(f.name); continue; }
          const [, id, ext] = m;
          progreso(`Subiendo ${f.name} (${hechos + 1} de ${archivos.length})…`);
          try {
            if (ext === "pdf") {
              await subir(`pdf/${id}.pdf`, f, "application/pdf");
              await sb().from("obras").update({ pdf: true, mb: Math.round(f.size / 1e5) / 10, actualizada: new Date().toISOString() }).eq("id", id);
            } else {
              const d = JSON.parse(await f.text());
              await subir(`obras/${id}.json`, new Blob([JSON.stringify(d)], { type: "application/json" }), "application/json");
              await subir(`muestras/${id}.json`, new Blob([JSON.stringify(muestraDe(d))], { type: "application/json" }), "application/json");
              await sb().from("obras").update({ version: d.version || 1, secciones: d.sections.length, campos: contar(d), lectura: true }).eq("id", id);
            }
            hechos++;
          } catch (e) { console.error(e); fallos.push(f.name); }
        }
        progreso(`Listo: ${hechos} archivo${hechos === 1 ? "" : "s"} subido${hechos === 1 ? "" : "s"}.${fallos.length ? ` No se pudieron subir: ${fallos.join(", ")}.` : ""}`);
      } catch (e) { console.error(e); progreso("No se pudo subir el paquete: " + (e.message || e)); }
      Contenido._i = false; Contenido.guias = {}; Object.keys(Contenido).filter(k => k.startsWith("_g")).forEach(k => delete Contenido[k]);
      await Contenido.cargarIndice(); pintarDetalle();
    },
    async bibPdf(el, id) {
      const f = el.files[0]; el.value = ""; if (!f) return;
      if (f.size > 50e6) return toast("El PDF pasa de 50 MB: comprímelo al exportarlo desde Word");
      try { progreso("Subiendo el PDF…"); await subir(`pdf/${id}.pdf`, f, "application/pdf");
        const mb = Math.round(f.size / 1e5) / 10; const { error } = await sb().from("obras").update({ pdf: true, mb, actualizada: new Date().toISOString() }).eq("id", id); if (error) throw error;
        Object.assign(ficha(id), { pdf: true, mb }); progreso("PDF subido."); toast("PDF subido");
      } catch (e) { console.error(e); progreso("No se pudo subir el PDF: " + (e.message || e)); }
      pintarDetalle();
    },
    async bibDocx(el, id) {
      const f = el.files[0]; el.value = ""; if (!f) return;
      try { progreso("Leyendo el Word…"); const d = await desdeWord(id, f);
        if (!d.sections.length) throw new Error("el Word no tiene texto");
        progreso(`Subiendo ${d.sections.length} secciones…`); await guardarObra(id, d);
        progreso(`Listo: versión ${ficha(id).version} con ${d.sections.length} secciones.`); toast("Texto actualizado");
      } catch (e) { console.error(e); progreso("No se pudo actualizar desde el Word: " + (e.message || e)); }
      pintarDetalle();
    },
    bibNueva() {
      abrirHoja(`<div class="hoja-cab"><h3>Nueva obra</h3></div>
        <form class="form" data-form="bibNueva"><label class="campo"><span>Título</span><input name="titulo" maxlength="160" required></label>
        <label class="campo"><span>Colección</span><select name="coleccion">${COLS.map(([k, n]) => `<option value="${k}">${esc(n)}</option>`).join("")}</select></label>
        <label class="opcion"><input type="checkbox" name="imprimible"> Es para imprimir (solo PDF)</label>
        <div class="botones"><button type="button" class="btn" data-cerrar-hoja>Cancelar</button><button class="btn lleno">Crear</button></div></form>`);
    },
    bibSec(_, k) { BIB.ed.sec = Number(k); pintarDetalle(); },
    bibTituloSec(el) { secEd().title = el.value.trim(); marcarSucio(); },
    bibTexto(el, k) { const b = secEd().blocks[Number(k)]; if (!b) return; const v = el.value.trim();
      if (["heading", "paragraph", "bullet", "quote"].includes(b.type)) b.text = v; else b.label = v; marcarSucio(); },
    bibOpciones(el, k) { const b = secEd().blocks[Number(k)]; if (b) { b.options = el.value.split("/").map(x => x.trim()).filter(Boolean); marcarSucio(); } },
    bibMover(_, arg) { const [k, d] = arg.split("|").map(Number), l = secEd().blocks; const j = k + d; if (j < 0 || j >= l.length) return; [l[k], l[j]] = [l[j], l[k]]; BIB.ed.sucio = true; pintarDetalle(); },
    bibQuitarB(_, k) { secEd().blocks.splice(Number(k), 1); BIB.ed.sucio = true; pintarDetalle(); },
    bibAgregarB(_, t) { const b = t === "heading" ? { type: t, level: 2, text: "" } : t === "prompt" || t === "check" ? { type: t, id: nuevoIdBloque(), label: "" } : { type: t, text: "", ...(t === "bullet" ? { mark: "•" } : {}) };
      secEd().blocks.push(b); BIB.ed.sucio = true; pintarDetalle(); setTimeout(() => { const l = document.querySelectorAll(".bib-bloques textarea"); l[l.length - 1]?.focus(); }, 30); },
    bibAgregarSec() { const s = BIB.ed.obra.sections, ids = new Set(s.map(x => x.id)); let n = s.length, nid; do { nid = `${BIB.ed.id}.e${n++}`; } while (ids.has(nid));
      s.splice(BIB.ed.sec + 1, 0, { id: nid, title: "Nueva sección", blocks: [] }); BIB.ed.sec++; BIB.ed.sucio = true; pintarDetalle(); },
    bibQuitarSec() { const s = BIB.ed.obra.sections; if (s.length <= 1) return; s.splice(BIB.ed.sec, 1); BIB.ed.sec = Math.max(0, BIB.ed.sec - 1); BIB.ed.sucio = true; pintarDetalle(); },
    async bibGuardarTexto() {
      const E = BIB.ed; if (!E?.obra) return;
      try { progreso("Guardando…"); await guardarObra(E.id, E.obra); E.sucio = false; progreso(`Guardada la versión ${ficha(E.id).version}.`); toast("Obra guardada"); }
      catch (e) { console.error(e); progreso("No se pudo guardar: " + (e.message || e)); }
      pintarDetalle();
    },
  });
  window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
    async bibFicha(form, datos) {
      const id = form.dataset.arg, x = ficha(id); if (!x) return;
      const precio = String(datos.get("precio") || "").replace(/\D/g, "");
      const fila = { id, titulo: String(datos.get("titulo")).trim(), subtitulo: String(datos.get("subtitulo") || "").trim(), coleccion: datos.get("coleccion"), orden: Number(datos.get("orden")) || 100,
        descripcion: String(datos.get("descripcion") || "").trim(), precio_cop: precio ? Number(precio) : null, gratis: !!datos.get("gratis"), publicada: !!datos.get("publicada"),
        tipo: x.kind || "obra", actualizada: new Date().toISOString() };
      const { error } = await sb().from("obras").upsert(fila);
      if (error) return toast("No se pudo guardar: " + error.message);
      Object.assign(x, desdeFila({ ...fila, version: x.version, secciones: x.sections, campos: x.inputs, mb: x.mb, pdf: x.pdf, lectura: x.lectura }));
      Contenido.indice.sort((a, b) => (a.order ?? 99) - (b.order ?? 99));
      await cargarAcceso(); toast("Ficha guardada"); pintarLista(); pintarDetalle();
    },
    async bibNueva(form, datos) {
      const titulo = String(datos.get("titulo") || "").trim(); if (!titulo) return;
      let id = norm(titulo).replace(/ /g, "_").slice(0, 36) || "obra"; while (ficha(id)) id += "_2";
      const imprimible = !!datos.get("imprimible");
      const fila = { id, titulo, subtitulo: "", coleccion: datos.get("coleccion"), orden: 100, tipo: imprimible ? "imprimible" : "obra", lectura: !imprimible, publicada: false };
      const { error } = await sb().from("obras").insert(fila);
      if (error) return toast("No se pudo crear: " + error.message);
      Contenido.indice.push(desdeFila({ ...fila, version: 1, secciones: 0, campos: 0, pdf: false, gratis: false, descripcion: "" }));
      cerrarHoja?.(); estado.sel = "bibobra:" + id; toast("Obra creada (oculta hasta que la publiques)"); pintarLista(); pintarDetalle();
    },
  });
})();
