"use strict";
/* =========================================================================
 * SuRoute · Planes y servicios (precios). Todavía no se cobra: es la oferta de referencia.
 * - Plan Cumbre (Perfil) muestra toda la oferta con «Próximamente».
 * - La página de entrada muestra solo lo que la moderación marque como «Visible en la entrada».
 * - La moderación activa o desactiva cada opción y cambia nombre y precio; se guarda en la tabla pública
 *   fin_contenido (clave «precios»), la misma del diagnóstico. Sin nada guardado, rige lo de aquí.
 * Igual que PreciosPlan.kt (Android) y PreciosVista.swift (iPhone), que leen assets/planes/precios.json.
 * ========================================================================= */
(function () {
  // grupo: suscripcion | servicio | grupal · plan: la tarjeta a la que pertenece · periodo: gratis | mes | anio | unico
  const i = (id, grupo, plan, periodo, precio, nombre, incluye, extra = {}) => ({ id, grupo, plan, periodo, precio, nombre, incluye, activo: false, ...extra });
  const BASE = [
    i("base", "suscripcion", "base", "gratis", 0, "Base", ["Brújula del año", "Mi ruta", "Campamentos básicos", "Comunidad y mensajes"]),
    i("cima-mes", "suscripcion", "cima", "mes", 19900, "Cima", ["Brújula 1·9·81 de varios años", "Todos los campamentos", "Comunidad y cordadas", "Aprende: guías y lecciones", "Informe de tu Brújula en PDF", "Informe de cada día en PDF"], { lema: "Planea tu vida a varios años" }),
    i("cima-anio", "suscripcion", "cima", "anio", 149000, "Cima anual", []),
    i("diag", "suscripcion", "ascenso", "unico", 49900, "Diagnóstico financiero", ["Tu informe completo de salud financiera en PDF, una vez"]),
    i("asc-mes", "suscripcion", "ascenso", "mes", 19900, "Ascenso", ["Informe de salud financiera actualizado cada mes", "Seguimiento de tus topes, deudas y metas", "Alertas cuando un gasto se pasa de su tope", "Análisis financiero completo en PDF, cada mes", "Registro de tus cuentas día a día en PDF"], { lema: "Ordena tu dinero y síguelo cada mes" }),
    i("asc-anio", "suscripcion", "ascenso", "anio", 149000, "Ascenso anual", []),
    i("exp-mes", "suscripcion", "expedicion", "mes", 29900, "Expedición", ["Todo lo de Cima", "Todo lo de Ascenso", "Todos los informes en PDF: Brújula, análisis financiero y cada día"], { lema: "Tu vida y tu dinero en una sola ruta", destacado: true }),
    i("exp-anio", "suscripcion", "expedicion", "anio", 219000, "Expedición anual", []),
    i("s-esencial", "servicio", "s-esencial", "unico", 300000, "Esencial", ["Armamos juntos tu Brújula de la Cima", "Tu plan de acción para los próximos 90 días", "1 mes de Cima incluido"], { duracion: "Sesión de 90 min" }),
    i("s-integral", "servicio", "s-integral", "unico", 600000, "Integral", ["Todo lo del Esencial", "Tu informe de Ascenso Financiero, explicado", "1 sesión de seguimiento", "1 mes de Expedición incluido"], { duracion: "Sesión de 2 horas", destacado: true }),
    i("s-acomp", "servicio", "s-acomp", "unico", 1500000, "Acompañamiento", ["3 sesiones uno a uno", "Seguimiento por WhatsApp durante el mes", "Tu informe de Ascenso Financiero", "3 meses de Expedición incluidos"], { duracion: "Un mes completo" }),
    i("g-master", "grupal", "g-master", "unico", 100000, "Masterclass en línea", ["Introducción al método Ruta a la Cima", "Recorrido guiado por SuRoute"], { duracion: "1 hora" }),
    i("g-taller", "grupal", "g-taller", "unico", 150000, "Taller en vivo", ["Sales con tu Brújula lista", "1 mes de Cima incluido"], { duracion: "3 horas · de 6 a 10 personas" }),
    i("g-seguim", "grupal", "g-seguim", "unico", 150000, "Sesión de seguimiento", ["Revisamos tu avance", "Ajustamos tu ruta"], { duracion: "60 min" }),
  ];
  const LINEAS = { cima: ["Brújula", "Tu vida"], ascenso: ["Ascenso Financiero", "Tu dinero"], expedicion: ["Expedición", "Tu vida y tu dinero"] };
  const lista = () => { const g = window.finContenido?.lista?.("precios"); return Array.isArray(g) && g.length ? g : BASE; };
  const pesos = v => "$" + Math.round(v).toLocaleString("es-CO");
  /** El mensaje de la oferta: un servicio con valor propio, no una donación (igual que la app). */
  const INTRO = "Comienza gratis y descubre todo lo que puedes alcanzar con el Método Ruta a la Cima. Cuando estés preparado para dar el siguiente paso, accede a herramientas avanzadas de planificación personal, análisis financiero, informes personalizados y acompañamiento para transformar tus propósitos en resultados.";
  const PR = { periodo: "mes", edicion: null, sucio: false, ocupado: false };

  /** La oferta en HTML. [soloActivos]: la página de entrada (solo lo visible). [moderar]: interruptores para la moderación. */
  function preciosHtml({ soloActivos = false } = {}) {
    const xs = lista().filter(x => !soloActivos || x.activo);
    if (!xs.length) return "";
    const de = id => xs.find(x => x.id === id), anual = PR.periodo === "anio";
    // Suscripciones: una tarjeta por línea con su precio mensual o anual y el ahorro calculado
    const tarjetas = ["cima", "ascenso", "expedicion"].map(plan => {
      const m = xs.find(x => x.plan === plan && x.periodo === "mes"), a = xs.find(x => x.plan === plan && x.periodo === "anio"), u = xs.find(x => x.plan === plan && x.periodo === "unico");
      const base = m || a; if (!base && !u) return "";
      const p = anual && a ? a : m || a, ahorro = m && a ? m.precio * 12 - a.precio : 0;
      const sep = plan === "expedicion" && m ? (() => { const c = lista().find(x => x.id === "cima-mes"), s = lista().find(x => x.id === "asc-mes"); return c && s ? c.precio + s.precio - m.precio : 0; })() : 0;
      const ref = base || u, incl = (ref.incluye || []).map(t => `<li>${ic("check")}<span>${esc(t)}</span></li>`).join("");
      return `<article class="pr-card${ref.destacado ? " destacado" : ""}">
        ${ref.destacado ? `<span class="pr-chip">Mejor valor</span>` : ""}
        <p class="pr-linea">${esc(LINEAS[plan][0])} · ${esc(LINEAS[plan][1])}</p>
        <h4>${esc(ref.nombre)}</h4>${ref.lema ? `<p class="pr-lema">${esc(ref.lema)}</p>` : ""}
        ${p ? `<p class="pr-precio"><b>${pesos(p.precio)}</b><span>${p.periodo === "anio" ? "al año" : "al mes"}</span></p>
          <p class="pr-ahorro">${p.periodo === "anio" && ahorro > 0 ? `Equivale a ${pesos(p.precio / 12)} al mes · ahorras ${pesos(ahorro)} (${Math.round(ahorro / (m.precio * 12) * 100)} %)`
            : !anual && a && ahorro > 0 ? `o ${pesos(a.precio)} al año y ahorras ${pesos(ahorro)}` : anual && !a ? "Solo mensual" : "&nbsp;"}</p>` : ""}
        ${sep > 0 ? `<p class="pr-nota">${ic("check")} Pagas ${pesos(sep)} menos al mes que Cima y Ascenso por separado</p>` : ""}
        <ul class="pr-incluye">${incl}</ul>
        ${u ? `<div class="pr-unico"><span><b>${esc(u.nombre)}</b><small>${esc((u.incluye || [])[0] || "")}</small></span><b>${pesos(u.precio)}</b></div>` : ""}
        <button class="btn ${ref.destacado ? "lleno" : "tonal"} pr-cta" type="button" disabled>Próximamente</button></article>`;
    }).join("");
    const gratis = de("base");
    const servicio = x => `<article class="pr-card pr-serv${x.destacado ? " destacado" : ""}">${x.destacado ? `<span class="pr-chip">Recomendado</span>` : ""}
        <p class="pr-linea">${esc(x.duracion || "")}</p><h4>${esc(x.nombre)}</h4>
        <p class="pr-precio"><b>${pesos(x.precio)}</b><span>pago único</span></p>
        <ul class="pr-incluye">${(x.incluye || []).map(t => `<li>${ic("check")}<span>${esc(t)}</span></li>`).join("")}</ul>
        <button class="btn ${x.destacado ? "lleno" : "tonal"} pr-cta" type="button" disabled>Próximamente</button></article>`;
    const servicios = xs.filter(x => x.grupo === "servicio"), grupales = xs.filter(x => x.grupo === "grupal");
    const haySus = tarjetas.trim() || gratis;
    const hayAnual = xs.some(x => x.periodo === "anio");
    return `<div class="pr">
      ${haySus ? `<section class="pr-sec" aria-labelledby="prSus"><div class="pr-cab"><div><h3 id="prSus">Planes</h3><p>Suscripción mensual o anual, a tu ritmo.</p></div>
        ${hayAnual ? `<div class="pr-seg" role="group" aria-label="Forma de pago"><button type="button" data-acc="prPeriodo" data-arg="mes" aria-pressed="${!anual}">Mensual</button><button type="button" data-acc="prPeriodo" data-arg="anio" aria-pressed="${anual}">Anual <em>ahorra hasta ${ahorroMax(xs)} %</em></button></div>` : ""}</div>
        ${gratis ? `<div class="pr-gratis">${ic("cima")}<div><b>Empieza gratis, para siempre</b><span>${(gratis.incluye || []).map(esc).join(" · ")}</span></div><b class="pr-cero">$0</b></div>` : ""}
        ${tarjetas.trim() ? `<div class="pr-grid">${tarjetas}</div>` : ""}</section>` : ""}
      ${servicios.length ? `<section class="pr-sec" aria-labelledby="prSer"><div class="pr-cab"><div><h3 id="prSer">Acompañamiento uno a uno</h3><p>Pago único. Armamos tu ruta contigo, paso a paso.</p></div></div>
        <div class="pr-grid">${servicios.map(servicio).join("")}</div></section>` : ""}
      ${grupales.length ? `<section class="pr-sec" aria-labelledby="prGru"><div class="pr-cab"><div><h3 id="prGru">En grupo y sesiones sueltas</h3><p>Para conocer el método o ajustar el rumbo.</p></div></div>
        <ul class="pr-lista">${grupales.map(x => `<li><div><b>${esc(x.nombre)}</b><small>${esc(x.duracion || "")}</small><span>${(x.incluye || []).map(esc).join(" · ")}</span></div><b>${pesos(x.precio)}</b></li>`).join("")}</ul></section>` : ""}
      ${muestrasHtml()}
      <p class="pr-pie">Precios en pesos colombianos. Lo esencial del método (guías, ejes, metas, hábitos, comunidad y tus datos) nunca se cobra.
        El análisis financiero es educación financiera, no asesoría profesional. Lee las <a href="condiciones-cumbre.html" target="_blank" rel="noopener">condiciones del Plan Cumbre</a> y la <a href="privacidad.html#plan-cumbre" target="_blank" rel="noopener">política de privacidad</a>.</p></div>`;
  }
  /** Muestras de los informes en PDF (con datos ficticios): lo que de verdad recibe quien toma un plan. */
  const MUESTRAS = [["fin-resumen", "Resumen ejecutivo financiero", "Tu índice, tu dinero en cifras y tus tres prioridades en una página"],
    ["fin-plan", "Escalones y plan de acción", "Los criterios de la rúbrica que te faltan, con tus cifras y su compromiso"],
    ["fin-montana", "Balance y montaña financiera", "Mes a mes, tu saldo y cada bolsillo frente a su tope"],
    ["bru-resumen", "Resumen de tu Brújula", "Tu cumbre, tus 8 campamentos y tus tres próximos pasos"],
    ["bru-mis9", "Tu Brújula 1·9·81", "La cumbre y sus campamentos con su avance"]];
  const muestrasHtml = () => `<section class="pr-sec pr-muestras" aria-labelledby="prMue"><div class="pr-cab"><div><h3 id="prMue">Mira lo que recibes</h3><p>Páginas reales de los informes en PDF, con datos de ejemplo. Toca una para verla en grande.</p></div></div>
    <div class="pr-mu-fila">${MUESTRAS.map(([k, t, d]) => `<button type="button" class="pr-mu" data-acc="prMuestra" data-arg="${k}" aria-label="Ver la muestra: ${esc(t)}">
      <img src="muestras/${k}.webp" alt="" loading="lazy" decoding="async" width="430" height="608"><b>${esc(t)}</b><small>${esc(d)}</small></button>`).join("")}</div>
    <p class="pr-nota-mu">Ejemplo con datos ficticios. Cada informe se arma con tus propias cifras y tu propia Brújula.</p></section>`;
  const ahorroMax = xs => Math.max(0, ...["cima", "ascenso", "expedicion"].map(p => { const m = xs.find(x => x.plan === p && x.periodo === "mes"), a = xs.find(x => x.plan === p && x.periodo === "anio");
    return m && a ? Math.round((m.precio * 12 - a.precio) / (m.precio * 12) * 100) : 0; }));

  /** Solo la moderación: activar o desactivar cada opción en la página de entrada y cambiar nombre y precio. */
  function moderarHtml() {
    if (typeof MOD === "undefined" || !MOD.soy) return "";
    if (!PR.edicion) PR.edicion = JSON.parse(JSON.stringify(lista()));
    const G = { suscripcion: "Planes", servicio: "Uno a uno", grupal: "En grupo" }, P = { gratis: "gratis", mes: "al mes", anio: "al año", unico: "pago único" };
    const n = PR.edicion.filter(x => x.activo).length;
    return hoja(`<div class="pr-mod-cab"><div><h3>Administrar precios <small>solo moderación</small></h3><p class="suave">Activa lo que quieras mostrar en la página de entrada. Hoy se ven ${n} de ${PR.edicion.length}.</p></div>
        <div class="botones"><button class="btn mini" data-acc="prRestaurar">Restaurar</button><button class="btn mini lleno" data-acc="prGuardar" ${PR.sucio && !PR.ocupado ? "" : "disabled"}>${PR.ocupado ? "Guardando…" : "Guardar"}</button></div></div>
      <div class="pr-mod">${PR.edicion.map((x, k) => `<div class="pr-mod-fila"><label class="interruptor"><input type="checkbox" role="switch" data-pr="${k}|activo" ${x.activo ? "checked" : ""} aria-label="Visible en la entrada: ${esc(x.nombre)}"></label>
        <input class="pr-mod-n" data-pr="${k}|nombre" value="${esc(x.nombre)}" aria-label="Nombre">
        <span class="pr-mod-g">${G[x.grupo] || ""} · ${P[x.periodo] || ""}</span>
        <input class="pr-mod-p" data-pr="${k}|precio" inputmode="numeric" value="${Math.round(x.precio).toLocaleString("es-CO")}" aria-label="Precio de ${esc(x.nombre)}"></div>`).join("")}</div>`, "pr-mod-hoja");
  }
  const alCambiar = e => {
    const el = e.target.closest?.("[data-pr]"); if (!el || !PR.edicion) return;
    const [k, c] = el.dataset.pr.split("|"), x = PR.edicion[Number(k)]; if (!x) return;
    x[c] = c === "activo" ? el.checked : c === "precio" ? Number(String(el.value).replace(/\D/g, "")) || 0 : el.value;
    PR.sucio = true; const b = document.querySelector('[data-acc="prGuardar"]'); if (b) b.disabled = false;
  };
  document.addEventListener("input", alCambiar); document.addEventListener("change", alCambiar);
  Object.assign(ACC, {
    /** Una muestra en grande, en un diálogo que se cierra con la tecla Esc, tocando fuera o con la X. */
    prMuestra(_, k) {
      const i = MUESTRAS.findIndex(x => x[0] === k); if (i < 0) return;
      document.getElementById("dlgMuestra")?.remove();
      const d = document.createElement("dialog"); d.id = "dlgMuestra"; d.className = "pr-mu-dlg";
      const pintar = j => { const [kk, t, ds] = MUESTRAS[j]; d.dataset.i = j;
        d.innerHTML = `<div class="pr-mu-dlg-cab"><div><b>${esc(t)}</b><small>${esc(ds)} · datos de ejemplo</small></div><button type="button" class="rb" data-cerrar aria-label="Cerrar">${ic("cerrar")}</button></div>
          <img src="muestras/${kk}.webp" alt="${esc(t)}: página de muestra del informe en PDF">
          <div class="pr-mu-dlg-pie"><button type="button" class="btn tonal" data-paso="-1">Anterior</button><span>${j + 1} de ${MUESTRAS.length}</span><button type="button" class="btn tonal" data-paso="1">Siguiente</button></div>`; };
      pintar(i); document.body.append(d); d.showModal();
      d.addEventListener("click", e => { if (e.target === d || e.target.closest("[data-cerrar]")) d.close();
        const b = e.target.closest("[data-paso]"); if (b) pintar((Number(d.dataset.i) + Number(b.dataset.paso) + MUESTRAS.length) % MUESTRAS.length); });
      d.addEventListener("close", () => d.remove());
    },
    prPeriodo(_, p) { PR.periodo = p; document.querySelectorAll(".pr-zona").forEach(z => { z.innerHTML = preciosHtml({ soloActivos: z.dataset.solo === "1" }); }); },
    async prGuardar() {
      if (!PR.sucio || PR.ocupado) return; PR.ocupado = true; pintarDetalle();
      try { await finContenidoGuardar("precios", PR.edicion); PR.sucio = false; toast("Precios guardados: la página de entrada ya muestra lo activo"); }
      catch (e) { console.error(e); toast("No se pudo guardar. Revisa tu conexión."); }
      finally { PR.ocupado = false; pintarDetalle(); }
    },
    async prRestaurar() {
      if (!confirm("¿Volver a los precios predeterminados? Todo queda inactivo en la página de entrada.")) return;
      try { if (window.finContenido?.personalizado("precios")) await finContenidoGuardar("precios", null); PR.edicion = null; PR.sucio = false; toast("Precios restaurados"); } catch (e) { console.error(e); toast("No se pudo restaurar."); }
      pintarDetalle();
    },
  });
  /** Para la página de entrada: carga lo guardado y pinta solo lo activo (si no hay nada activo, la sección no aparece). */
  window.preciosEntrada = async cont => {
    if (!cont) return;
    const pintar = () => { const h = preciosHtml({ soloActivos: true }); cont.hidden = !h; cont.innerHTML = h ? `<div class="pr-entrada-cab"><h2>Tu cumbre. Tu camino. Tu próximo nivel.</h2><p>${INTRO}</p><p class="pr-lema-fin">Toda gran expedición comienza con un primer paso.</p></div><div class="pr-zona" data-solo="1">${h}</div>` : ""; };
    // La página de entrada está fuera del detalle: sus botones (periodo y muestras) se atienden aquí
    cont.onclick = e => { const t = e.target.closest("button[data-acc]"); if (t && !t.disabled) { e.preventDefault(); ACC[t.dataset.acc]?.(t, t.dataset.arg || ""); } };
    pintar(); try { await window.finContenidoCargar?.(); } catch { /* sin conexión */ } pintar();
  };
  window.preciosPlanHtml = () => `<div class="pr-zona" data-solo="0">${preciosHtml()}</div>` + moderarHtml();
  window.PRECIOS_BASE = BASE;
  window.PRECIOS_INTRO = INTRO;
  /** Lo que la moderación marcó como visible, para el resumen ejecutivo del informe: [nombre, precio, cuándo se paga, lema]. */
  window.preciosActivos = () => lista().filter(x => x.activo && x.precio > 0).map(x => [x.nombre, pesos(x.precio), x.periodo === "mes" ? "al mes" : x.periodo === "anio" ? "al año" : "pago único", x.lema || (x.incluye || [])[0] || ""]);
})();
