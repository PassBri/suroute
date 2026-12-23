"use strict";
/* =====================================================================================
 * Álbum (Mi ruta › cada año): recuerdos por fecha, viajes como Expediciones y el álbum impreso.
 * La estructura sigue la de los libros de viaje (portada con foto, título interior, mapa y datos, una sección por
 * parada con la combinación de fotos que se elija, mínimo 5 fotos para imprimir), con la identidad de SuRoute.
 *  · Los recuerdos son PRIVADOS: respuestas del cuaderno "album" (alb#<id>, JSON) y sus fotos en el depósito
 *    privado "album" (<cuenta>/alb-…jpg, enlaces firmados). Sin cuenta, en este navegador.
 *  · El álbum de un año (o de un viaje) junta esos recuerdos y, si se quiere, las publicaciones del año.
 *  · El mismo motor (assets/album/album.js) arma la vista previa tipo revista y el PDF en la web y en las apps.
 *  · «Pedir impreso» registra el pedido (pedidos_album); la moderación lo cotiza y lo manda a la imprenta.
 * ===================================================================================== */
(function () {
  const WB = "album", MIN_FOTOS = 5;
  const OCASIONES = [["", "Sin tema"], ["CUMPLE", "Cumpleaños"], ["COLEGIO", "Colegio"], ["PRIMERA", "Primera vez"], ["LOGRO", "Logro"], ["FAMILIA", "Familia"], ["CELEBRACION", "Celebración"], ["VIAJE", "Viaje"], ["PROPOSITO", "Propósito"], ["META", "Meta"], ["CUMBRE", "Mi cumbre"], ["IDEA", "Ideas"], ["LUGAR", "Lugares"], ["OTRO", "Otro momento"]];
  const DISENOS = [["ANTIGUO", "Antiguo", "Marfil, letra de carta y el arco de SuRoute"], ["BLANCO", "Blanco", "Tipo galería: la foto es protagonista"], ["PASTEL", "Pastel", "Suave, para bebés e infancia"], ["EXPEDICION", "Expedición", "Papel kraft y ruta: para viajes"], ["NAVIDAD", "Navidad", "Pino, oro y estrellas: el álbum del año en diciembre"], ["GRADO", "Grado", "Azul noche y laurel dorado: para graduaciones"], ["BEBE", "Bebé", "Aguamarina, nubes y bordes suaves: su primer año"], ["SANTANDER", "Santander", "Piedra, teja y cañón del Chicamocha"]];
  const LAYOUTS = [["AUTO", "Automática (según las fotos)"], ["COMPLETA", "Cada foto a página completa"], ["UNA", "Una foto por página"], ["LADO", "Foto a un lado y el texto al otro"], ["MARCO", "Foto con marco blanco, como en galería"], ["MOSAICO", "Mosaico: hasta cuatro fotos por página"]];
  const EDICIONES = [["ESENCIAL", "Esencial", "Tapa blanda y papel mate.", ["MATE"]], ["CUMBRE", "Cumbre", "Tapa dura; papel mate o brillante.", ["MATE", "BRILLANTE"]], ["LEGADO", "Legado", "Papel fotográfico o de algodón, tapa de lino con dorado, sello de cera y caja.", ["FOTOGRAFICO", "ALGODON"]]];
  const PAPELES = { MATE: "Mate", BRILLANTE: "Brillante", FOTOGRAFICO: "Fotográfico perlado", ALGODON: "Algodón texturizado" };
  const leer = k => { try { return JSON.parse(respuesta(k) || "null"); } catch { return null; } };

  /* La columna derecha (Tu álbum, vista previa, pedirlo, compartir) se queda a la vista y se desplaza sola cuando no cabe:
     su alto es lo que de verdad se ve, hasta el borde del primer contenedor que recorta (el panel o la ventana). */
  function altoColDer() {
    document.querySelectorAll(".alb-col-der").forEach(col => {
      let arriba = 0, abajo = window.innerHeight;
      for (let el = col.parentElement; el && el !== document.documentElement; el = el.parentElement) {
        const cs = getComputedStyle(el);
        if (/(auto|scroll|hidden|clip)/.test(cs.overflowY)) { const b = el.getBoundingClientRect(); abajo = Math.min(abajo, b.bottom); arriba = Math.max(arriba, b.top); }
      }
      col.style.setProperty("--alb-der-alto", Math.max(320, abajo - Math.max(arriba, 0) - 24) + "px");
    });
  }
  window.addEventListener("resize", altoColDer);

  /* ---------- Datos ---------- */
  function recuerdos() {
    return Store.lista("respuesta").filter(r => r.clave.startsWith("alb#") && r.valor).map(r => { try { return { id: r.clave.slice(4), ...JSON.parse(r.valor) }; } catch { return null; } })
      .filter(x => x && x.f).sort((a, b) => (a.f < b.f ? 1 : a.f > b.f ? -1 : 0));
  }
  const esAnio = alc => /^\d{4}$/.test(alc), esTema = alc => alc.startsWith("t:");
  function delAlcance(alc) {
    if (alc.startsWith("v:")) return recuerdos().filter(r => r.v === alc.slice(2));
    if (esTema(alc)) {
      const c = cfg(alc);
      return recuerdos().filter(r => (!c.oc || r.o === c.oc) && (!c.vi || r.v === c.vi) && (!c.ad || r.f.slice(0, 4) >= String(c.ad)) && (!c.ah || r.f.slice(0, 4) <= String(c.ah))
        && (!c.per || String(r.p || "").split(",").map(x => x.trim()).includes(c.per)));
    }
    return recuerdos().filter(r => r.f.slice(0, 4) === alc);
  }
  /** El nombre de un álbum: el año, el viaje o el tema que le puso la persona */
  const nombreAlc = alc => alc.startsWith("v:") ? alc.slice(2) : esTema(alc) ? (cfg(alc).nombre || "Álbum") : `Álbum ${alc}`;
  const temas = () => Store.lista("respuesta").filter(r => r.clave.startsWith("albcfg#t:") && r.valor).map(r => r.clave.slice(7)).filter(alc => cfg(alc).nombre);
  const rangoAnios = rs => { const as = rs.map(r => r.f.slice(0, 4)).sort(); return as.length ? (as[0] === as[as.length - 1] ? as[0] : `${as[0]} – ${as[as.length - 1]}`) : ""; };
  const cfg = alc => leer("albcfg#" + alc) || {};
  const guardarCfg = (alc, cambios) => responder(WB, "albcfg#" + alc, JSON.stringify({ ...cfg(alc), ...cambios }));
  const viajes = () => [...new Set(recuerdos().map(r => r.v).filter(Boolean))];
  const personas = () => [...new Set(recuerdos().flatMap(r => String(r.p || "").split(",").map(s => s.trim())).filter(Boolean))];
  const fotosPost = x => [...(x.foto ? [x.foto] : []), ...(x.media || []).filter(m => m?.u && m.t !== "vid" && m.u !== x.foto).map(m => m.u)];
  const postsDe = a => (estado.misPosts || []).filter(p => (p.anio ?? new Date(p.creadoEn).getFullYear()) === Number(a));

  /* ---------- Fotos: depósito privado (enlaces firmados) o este navegador ---------- */
  const URLS = new Map();
  async function urlsDe(rutas) {
    // Las fotos de las publicaciones ya son enlaces: se usan tal cual
    rutas.forEach(r => { if (r && /^(https?:|data:|blob:)/.test(r) && !URLS.has(r)) URLS.set(r, r); });
    const faltan = [...new Set(rutas)].filter(r => r && !URLS.has(r));
    const locales = faltan.filter(r => r.startsWith("local:")), nube = faltan.filter(r => !r.startsWith("local:"));
    for (const r of locales) { const b = await IDB.leer(r).catch(() => null); URLS.set(r, b ? URL.createObjectURL(b) : ""); }
    if (nube.length && Store.nube) {
      const { data } = await Store.nube.sb.storage.from("album").createSignedUrls(nube, 3600);
      (data || []).forEach(x => URLS.set(x.path, x.signedUrl || ""));
    }
    return rutas.map(r => URLS.get(r) || "");
  }
  /** Las miniaturas se pintan con data-alb-ruta y se llenan solas cuando llega su enlace */
  function hidratar(raiz = document) {
    const imgs = [...raiz.querySelectorAll("img[data-alb-ruta]:not([src])")]; if (!imgs.length) return;
    urlsDe(imgs.map(i => i.dataset.albRuta)).then(us => imgs.forEach((i, k) => { if (us[k]) i.src = us[k]; }));
  }
  new MutationObserver(() => hidratar()).observe(document.documentElement, { childList: true, subtree: true });

  /** Reduce la foto a 2400 px por el lado largo (suficiente para 21 cm a 290 ppp) y la guarda en JPG */
  async function prepararFoto(archivo) {
    const bmp = await createImageBitmap(archivo).catch(() => null);
    if (!bmp) throw new Error("formato");
    const k = Math.min(1, 2400 / Math.max(bmp.width, bmp.height)), w = Math.round(bmp.width * k), h = Math.round(bmp.height * k);
    const c = Object.assign(document.createElement("canvas"), { width: w, height: h }); c.getContext("2d").drawImage(bmp, 0, 0, w, h);
    const blob = await new Promise(ok => c.toBlob(ok, "image/jpeg", 0.86));
    return { blob, w, h };
  }
  async function subirFoto(archivo) {
    const { blob, w, h } = await prepararFoto(archivo), id = "alb-" + nuevoId();
    if (Store.nube) {
      const ruta = `${Store.nube.dueno}/${id}.jpg`;
      const up = await Store.nube.sb.storage.from("album").upload(ruta, blob, { contentType: "image/jpeg", upsert: false });
      if (!up.error) { URLS.set(ruta, URL.createObjectURL(blob)); return { r: ruta, w, h }; }
      console.warn("álbum: sin depósito en la nube, se guarda en este navegador", up.error);
    }
    const ruta = `local:${id}.jpg`; await IDB.poner(ruta, blob); URLS.set(ruta, URL.createObjectURL(blob));
    return { r: ruta, w, h };
  }
  function quitarArchivo(ruta) {
    if (!ruta) return;
    if (ruta.startsWith("local:")) IDB.quitar?.(ruta); else Store.nube?.sb.storage.from("album").remove([ruta]);
  }

  /* ---------- Agregar o editar un recuerdo ---------- */
  function dialogoRecuerdo(r) {
    document.getElementById("dlgAlb")?.remove();
    const nuevo = !r.id, fotos = [...(r.fotos || [])], subidas = [];
    const d = document.createElement("dialog"); d.id = "dlgAlb"; d.className = "dlg-inf dlg-alb";
    const lista = (id, xs) => `<datalist id="${id}">${xs.map(x => `<option value="${esc(x)}">`).join("")}</datalist>`;
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>${nuevo ? "Nuevo recuerdo" : "Editar recuerdo"}</h3>
      <p class="suave">Solo tú lo ves. Entra en el álbum de su año${r.v ? " y en el de su viaje" : ""}.</p>
      ${campo("¿Qué pasó?", `<input name="t" maxlength="120" value="${esc(r.t || "")}" placeholder="Su primer día de colegio">`)}
      <div class="form-2">${campo("Fecha", `<input type="date" name="f" value="${esc(r.f || iso(hoyFecha()))}" required>`)}${campo("Hasta (si duró varios días)", `<input type="date" name="h" value="${esc(r.h || "")}">`)}</div>
      <div class="form-2">${campo("Tema", `<select name="o">${OCASIONES.map(([k, n]) => `<option value="${k}" ${r.o === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}${campo("Lugar", `<input name="l" maxlength="60" value="${esc(r.l || "")}" placeholder="Barichara">`)}</div>
      <div class="form-2">${campo("Viaje (opcional)", `<input name="v" list="albViajes" maxlength="80" value="${esc(r.v || "")}" placeholder="Viaje a Barichara">`)}${campo("¿De quién es?", `<input name="p" list="albPersonas" maxlength="80" value="${esc(r.p || "")}" placeholder="Tomás">`)}</div>
      ${lista("albViajes", viajes())}${lista("albPersonas", personas())}
      ${campo("Nota", `<textarea name="n" rows="3" maxlength="600" placeholder="Lo que quieres recordar de ese momento">${esc(r.n || "")}</textarea>`)}
      ${campo("Video o audio (opcional)", `<input name="m" type="text" inputmode="url" autocapitalize="none" autocorrect="off" maxlength="400" value="${esc(r.m || "")}" placeholder="https://youtu.be/…">`)}
      <p class="suave alb-ayuda-qr">Pega el enlace de un video o una nota de voz (YouTube, Google Fotos, Drive…). En el álbum impreso sale un código QR para verlo con el celular. Asegúrate de que el enlace se pueda abrir sin tu cuenta.</p>
      <div class="alb-fotos-cab"><b>Fotos</b><span class="suave">La primera es la principal. Toca una para hacerla principal.</span></div>
      <div class="alb-fotos"></div>
      <div class="alb-subir-fila"><label class="btn alb-subir">${ic("foto")} Galería<input type="file" accept="image/*" multiple hidden></label>
        <label class="btn alb-subir">${ic("anadir")} Tomar foto<input type="file" accept="image/*" capture="environment" hidden></label></div>
      <div class="form-2">${campo("Cómo van las fotos en sus páginas", `<select name="ly">${LAYOUTS.map(([k, n]) => `<option value="${k}" ${(r.ly || "AUTO") === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}
      ${campo("Diseño de sus páginas", `<select name="dz"><option value="">Igual que el álbum</option>${DISENOS.map(([k, n]) => `<option value="${k}" ${r.dz === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}</div>
      <p class="alb-error" role="alert"></p>
      <div class="botones">${nuevo ? "" : `<button class="btn peligro" value="borrar" type="submit" style="margin-right:auto">${ic("borrar")} Borrar</button>`}<button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn lleno" value="ok" type="submit">Guardar</button></div></form>`;
    const caja = d.querySelector(".alb-fotos"), error = d.querySelector(".alb-error");
    const pintarFotos = () => {
      caja.innerHTML = fotos.map((f, i) => `<div class="alb-mini${i === 0 ? " principal" : ""}"><button type="button" data-principal="${i}" aria-label="${i === 0 ? "Foto principal" : "Hacer principal"}"><img data-alb-ruta="${esc(f.r)}" alt=""></button>
        <button type="button" class="alb-mini-x" data-quitar="${i}" aria-label="Quitar foto">${ic("cerrar")}</button>
        <button type="button" class="alb-mini-enc" data-encuadre="${i}" aria-label="Editar la foto" title="Editar foto">${ic("editar")}<span>Editar</span></button>${Math.max(f.w, f.h) < 1200 ? `<span class="alb-baja" title="Se verá suave si se imprime grande">Baja</span>` : ""}</div>`).join("") || `<p class="suave" style="margin:0">Aún no hay fotos.</p>`;
      hidratar(caja);
    };
    caja.addEventListener("click", e => {
      const p = e.target.closest("[data-principal]"), q = e.target.closest("[data-quitar]"), en = e.target.closest("[data-encuadre]");
      if (en) { const i = Number(en.dataset.encuadre); encuadre(fotos[i], x => { fotos[i] = x; pintarFotos(); }); return; }
      if (q) { const [f] = fotos.splice(Number(q.dataset.quitar), 1); if (subidas.includes(f.r)) quitarArchivo(f.r); pintarFotos(); }
      else if (p && Number(p.dataset.principal) > 0) { fotos.unshift(...fotos.splice(Number(p.dataset.principal), 1)); pintarFotos(); }
    });
    d.querySelectorAll("input[type=file]").forEach(entrada => entrada.addEventListener("change", async e => {
      const fs = [...e.target.files]; e.target.value = ""; if (!fs.length) return;
      const boton = e.target.closest(".alb-subir"); boton.classList.add("cargando"); error.textContent = "";
      for (const f of fs) {
        try { const x = await subirFoto(f); fotos.push(x); subidas.push(x.r); pintarFotos(); }
        catch { error.textContent = `«${f.name}» no se pudo leer. Prueba con una foto JPG o PNG.`; }
      }
      boton.classList.remove("cargando");
    }));
    d.addEventListener("close", () => {
      const v = d.returnValue, fd = new FormData(d.querySelector("form"));
      if (v === "ok") {
        const o = { c: r.c || Date.now() };
        ["t", "f", "h", "o", "l", "v", "p", "n", "ly", "m", "dz"].forEach(k => { const x = String(fd.get(k) || "").trim(); if (x && !(k === "ly" && x === "AUTO")) o[k] = x; });
        if (o.m && !/^https?:\/\//i.test(o.m)) o.m = "https://" + o.m;
        if (o.h && o.h < o.f) [o.f, o.h] = [o.h, o.f];
        if (o.h === o.f) delete o.h;
        o.fotos = fotos;
        responder(WB, "alb#" + (r.id || nuevoId()), JSON.stringify(o));
        (r.fotos || []).filter(f => !fotos.some(x => x.r === f.r)).forEach(f => quitarArchivo(f.r));
        toast(nuevo ? "Recuerdo guardado en tu álbum" : "Recuerdo actualizado"); pintarDetalle();
      } else if (v === "borrar") {
        const clave = "alb#" + r.id, antes = respuesta(clave);
        responder(WB, clave, ""); pintarDetalle();
        toast("Borraste el recuerdo", { accion: "Deshacer", alHacer: () => { responder(WB, clave, antes); pintarDetalle(); } });
      } else subidas.forEach(quitarArchivo);
      d.remove();
    });
    // Guardar sin título ni fotos no tiene sentido: se avisa en vez de cerrar
    d.querySelector('button[value="ok"]').addEventListener("click", e => {
      const t = d.querySelector('[name="t"]').value.trim(), n = d.querySelector('[name="n"]').value.trim();
      if (!t && !n && !fotos.length) { e.preventDefault(); error.textContent = "Escribe qué pasó o agrega al menos una foto."; }
    });
    document.body.append(d); pintarFotos(); d.showModal();
  }
  /** Lo que el motor necesita de la edición de una foto (igual que en las apps). */
  const CAMPOS_ED = ["fx", "fy", "z", "vo", "fl", "br", "ct", "sa", "ca"];
  function edicion(f) { const o = {}; CAMPOS_ED.forEach(k => { if (f[k] != null && f[k] !== "" && f[k] !== 0 && f[k] !== false) o[k] = f[k]; }); if (f.fx === 0) o.fx = 0; if (f.fy === 0) o.fy = 0; return o; }
  const NOMBRES_FILTRO = [["", "Original"], ["pelicula", "Película"], ["calido", "Cálido"], ["fresco", "Fresco"], ["suave", "Suave"], ["vivo", "Vivo"], ["byn", "Blanco y negro"], ["sepia", "Sepia"], ["noche", "Noche"]];
  const AJUSTES = [["br", "Brillo"], ["ct", "Contraste"], ["sa", "Saturación"], ["ca", "Calidez"]];
  /**
   * El editor de cada foto: el encuadre (tocar o arrastrar la parte más importante), acercar, voltear, un filtro y
   * los ajustes de brillo, contraste, saturación y calidez. Se ve en vivo en los tres recortes del álbum. La foto
   * original no cambia: el motor aplica la edición al armar la vista previa y el PDF.
   */
  const MEJORAR = { br: 6, ct: 12, sa: 14, ca: 4 };
  function encuadre(f, listo) {
    const e = { fx: f.fx ?? 50, fy: f.fy ?? 50, z: f.z || 100, vo: !!f.vo, fl: f.fl || "", br: f.br || 0, ct: f.ct || 0, sa: f.sa || 0, ca: f.ca || 0 };
    const d = document.createElement("dialog"); d.className = "dlg-inf dlg-alb dlg-enc dlg-ed";
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>Editar foto</h3>
      <div class="ed-cuerpo"><div class="ed-lienzo">
        <div class="enc-foto"><span class="enc-marco"><img data-alb-ruta="${esc(f.r)}" alt="Foto para editar" draggable="false"><i class="enc-punto"></i></span></div>
        <p class="suave ed-ayuda">Toca o arrastra sobre la parte más importante (una cara, por ejemplo): queda a la vista en cualquier recorte.</p>
        <div class="enc-vistas"><span><i class="ven"><img data-alb-ruta="${esc(f.r)}" alt=""></i><small>Cuadrada</small></span><span class="ancha"><i class="ven"><img data-alb-ruta="${esc(f.r)}" alt=""></i><small>Horizontal</small></span><span class="alta"><i class="ven"><img data-alb-ruta="${esc(f.r)}" alt=""></i><small>Vertical</small></span></div>
      </div><div class="ed-panel">
        <div class="ed-fila"><label class="ed-rango"><span>Acercar <output data-o="z"></output></span><input type="range" min="100" max="300" step="5" data-k="z" value="${e.z}"></label>
          <button type="button" class="btn mini" data-voltear aria-pressed="${e.vo}">${ic("repetir") || ""} Voltear</button>
          <button type="button" class="btn mini" data-mejorar title="Un poco más de luz, contraste y color">${ic("tema")} Mejorar</button></div>
        <h4>Filtro</h4><div class="ed-filtros" role="radiogroup" aria-label="Filtro">${NOMBRES_FILTRO.map(([k, n]) => `<button type="button" role="radio" aria-checked="${e.fl === k}" data-fl="${k}"><img data-alb-ruta="${esc(f.r)}" alt=""><span>${n}</span></button>`).join("")}</div>
        <h4>Ajustes</h4>${AJUSTES.map(([k, n]) => `<label class="ed-rango"><span>${n} <output data-o="${k}"></output></span><input type="range" min="-50" max="50" step="1" data-k="${k}" value="${e[k]}"></label>`).join("")}
      </div></div>
      <div class="botones"><button class="btn" value="original" type="submit" style="margin-right:auto">Volver al original</button><button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn lleno" value="ok" type="submit">Listo</button></div></form>`;
    const caja = d.querySelector(".enc-marco"), punto = d.querySelector(".enc-punto");
    const pintar = () => {
      const st = window.AlbumSR ? AlbumSR.estiloFoto({ ...e, fx: e.fx, fy: e.fy }) : `object-position:${e.fx}% ${e.fy}%`;
      punto.style.left = e.fx + "%"; punto.style.top = e.fy + "%";
      d.querySelectorAll(".enc-vistas img").forEach(i => { i.style.cssText = st + ";object-position:" + e.fx + "% " + e.fy + "%"; });
      const fl = window.AlbumSR ? AlbumSR.filtroFoto(e) : ""; caja.querySelector("img").style.filter = fl; caja.querySelector("img").style.transform = e.vo ? "scaleX(-1)" : "";
      d.querySelectorAll("[data-fl]").forEach(b => { b.setAttribute("aria-checked", b.dataset.fl === e.fl); b.querySelector("img").style.filter = window.AlbumSR ? AlbumSR.filtroFoto({ fl: b.dataset.fl }) : ""; });
      d.querySelectorAll("[data-o]").forEach(o => { const v = e[o.dataset.o]; o.textContent = o.dataset.o === "z" ? v + " %" : (v > 0 ? "+" : "") + v; });
      d.querySelector("[data-voltear]").setAttribute("aria-pressed", e.vo);
    };
    const mover = ev => { const r = caja.querySelector("img").getBoundingClientRect(); let x = Math.max(0, Math.min(1, (ev.clientX - r.left) / r.width)); if (e.vo) x = 1 - x; e.fx = Math.round(x * 100); e.fy = Math.round(Math.max(0, Math.min(1, (ev.clientY - r.top) / r.height)) * 100); pintar(); };
    caja.addEventListener("pointerdown", ev => { caja.setPointerCapture(ev.pointerId); mover(ev); });
    caja.addEventListener("pointermove", ev => { if (ev.buttons) mover(ev); });
    d.addEventListener("input", ev => { const k = ev.target.dataset?.k; if (k) { e[k] = Number(ev.target.value); pintar(); } });
    d.addEventListener("click", ev => {
      const b = ev.target.closest("[data-fl]"); if (b) { e.fl = b.dataset.fl; pintar(); return; }
      if (ev.target.closest("[data-voltear]")) { e.vo = !e.vo; pintar(); }
      // Mejorar: el mismo ajuste en la web y en las apps (un poco más de luz, contraste, color y calidez)
      if (ev.target.closest("[data-mejorar]")) { Object.assign(e, MEJORAR); d.querySelectorAll("[data-k]").forEach(i => { i.value = e[i.dataset.k]; }); pintar(); }
    });
    d.addEventListener("close", () => {
      if (d.returnValue === "ok") { const x = { ...f }; CAMPOS_ED.forEach(k => delete x[k]); Object.assign(x, edicion(e)); if (e.fx === 50 && e.fy === 50) { delete x.fx; delete x.fy; } listo(x); }
      else if (d.returnValue === "original") { const x = { ...f }; CAMPOS_ED.forEach(k => delete x[k]); listo(x); }
      d.remove();
    });
    document.body.append(d); pintar(); hidratar(d); d.showModal();
  }

  /* ---------- Importar varias fotos de una vez: la fecha y el lugar salen de la foto (EXIF) ---------- */
  /** Lee la fecha en que se tomó la foto y su GPS (si la cámara los guardó). Solo JPEG; si no hay, la fecha del archivo. */
  async function exifDe(archivo) {
    const out = { f: iso(new Date(archivo.lastModified || Date.now())), lat: null, lon: null, deArchivo: true };
    try {
      const b = new DataView(await archivo.slice(0, 256 * 1024).arrayBuffer());
      if (b.getUint16(0) !== 0xFFD8) return out;
      let o = 2;
      while (o + 4 < b.byteLength) {
        const m = b.getUint16(o), largo = b.getUint16(o + 2);
        if (m === 0xFFE1 && b.getUint32(o + 4) === 0x45786966) { leerTiff(b, o + 10, out); break; }
        if ((m & 0xFF00) !== 0xFF00) break;
        o += 2 + largo;
      }
    } catch { /* foto sin EXIF legible: queda la fecha del archivo */ }
    return out;
  }
  function leerTiff(b, t, out) {
    const le = b.getUint16(t) === 0x4949, u16 = o => b.getUint16(o, le), u32 = o => b.getUint32(o, le);
    const ifd = o => { const n = u16(o), m = {}; for (let i = 0; i < n; i++) { const e = o + 2 + i * 12; m[u16(e)] = { tipo: u16(e + 2), n: u32(e + 4), v: e + 8 }; } return m; };
    const texto = x => { const o = x.n > 4 ? t + u32(x.v) : x.v; let s = ""; for (let i = 0; i < x.n - 1; i++) s += String.fromCharCode(b.getUint8(o + i)); return s; };
    const racional = (x, i) => { const o = t + u32(x.v) + i * 8, d = u32(o + 4); return d ? u32(o) / d : 0; };
    const grados = x => racional(x, 0) + racional(x, 1) / 60 + racional(x, 2) / 3600;
    const cero = ifd(t + u32(t + 4));
    if (cero[0x8769]) {
      const ex = ifd(t + u32(cero[0x8769].v)), x = ex[0x9003] || ex[0x9004] || cero[0x0132];
      const m = x && /^(\d{4}):(\d\d):(\d\d)/.exec(texto(x));
      if (m && m[1] > "1900") { out.f = `${m[1]}-${m[2]}-${m[3]}`; out.deArchivo = false; }
    }
    if (cero[0x8825]) {
      const g = ifd(t + u32(cero[0x8825].v));
      if (g[2] && g[4]) {
        let lat = grados(g[2]), lon = grados(g[4]);
        if (g[1] && String.fromCharCode(b.getUint8(g[1].v)) === "S") lat = -lat;
        if (g[3] && String.fromCharCode(b.getUint8(g[3].v)) === "W") lon = -lon;
        if (lat || lon) { out.lat = lat; out.lon = lon; }
      }
    }
  }
  /** El nombre del lugar a partir del GPS (OpenStreetMap). Solo se envían las coordenadas, nunca la foto. */
  const LUGARES = new Map();
  async function lugarDe(lat, lon) {
    const k = `${lat.toFixed(2)},${lon.toFixed(2)}`;
    if (LUGARES.has(k)) return LUGARES.get(k);
    const p = fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=10&accept-language=es&lat=${lat.toFixed(4)}&lon=${lon.toFixed(4)}`)
      .then(r => r.ok ? r.json() : null).then(j => { const a = j?.address || {}; return a.city || a.town || a.village || a.municipality || a.county || a.state || ""; }).catch(() => "");
    LUGARES.set(k, p); return p;
  }
  /** Elegir muchas fotos, verlas agrupadas por día y crear un recuerdo por día */
  ACC.albImportar = (_, alc) => {
    const ent = Object.assign(document.createElement("input"), { type: "file", accept: "image/*", multiple: true });
    ent.addEventListener("change", () => { const fs = [...ent.files]; if (fs.length) dialogoImportar(fs, String(alc || "")); });
    ent.click();
  };
  async function dialogoImportar(archivos, alc) {
    document.getElementById("dlgImp")?.remove();
    const pre = { v: alc.startsWith("v:") ? alc.slice(2) : "", o: "" };
    if (esTema(alc)) { const c = cfg(alc); pre.o = c.oc || ""; pre.v = c.vi || ""; }
    const d = document.createElement("dialog"); d.id = "dlgImp"; d.className = "dlg-inf dlg-alb dlg-imp";
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>Importar fotos</h3><p class="suave">Leyendo la fecha y el lugar de ${archivos.length} ${archivos.length === 1 ? "foto" : "fotos"}…</p><div class="imp-grupos"></div>
      <div class="botones"><button class="btn" value="cancelar" type="submit">Cancelar</button></div></form>`;
    document.body.appendChild(d); d.showModal();
    const datos = await Promise.all(archivos.map(async a => ({ a, ...(await exifDe(a)), url: URL.createObjectURL(a) })));
    const grupos = new Map(); datos.sort((x, y) => (x.f < y.f ? -1 : x.f > y.f ? 1 : 0)).forEach(x => { if (!grupos.has(x.f)) grupos.set(x.f, []); grupos.get(x.f).push(x); });
    const gs = [...grupos].map(([f, xs]) => ({ f, xs, l: "", t: "", si: true, gps: xs.find(x => x.lat != null) }));
    const sinFecha = datos.filter(x => x.deArchivo).length;
    const form = d.querySelector("form");
    form.innerHTML = `<h3>Importar fotos</h3>
      <p class="suave">${datos.length} ${datos.length === 1 ? "foto" : "fotos"} en ${gs.length} ${gs.length === 1 ? "día" : "días"}. Se crea un recuerdo por día; revisa el título y el lugar.${sinFecha ? ` ${sinFecha === 1 ? "Una foto no traía" : `${sinFecha} fotos no traían`} su fecha: se usó la del archivo.` : ""}</p>
      <div class="form-2">${campo("Viaje (opcional, para todos)", `<input name="v" list="albViajesI" maxlength="80" value="${esc(pre.v)}" placeholder="Viaje a México">`)}${campo("Tema (para todos)", `<select name="o">${OCASIONES.map(([k, n]) => `<option value="${k}" ${pre.o === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}</div>
      <datalist id="albViajesI">${viajes().map(x => `<option value="${esc(x)}">`).join("")}</datalist>
      <div class="imp-grupos">${gs.map((g, i) => `<div class="imp-grupo" data-i="${i}">
        <label class="check"><input type="checkbox" data-imp-si checked><span><b>${esc(deIso(g.f).toLocaleDateString("es", { weekday: "short", day: "numeric", month: "long", year: "numeric" }))}</b><small>${g.xs.length} ${g.xs.length === 1 ? "foto" : "fotos"}</small></span></label>
        <div class="form-2">${campo("¿Qué pasó?", `<input data-imp-t maxlength="120" placeholder="Un día en…">`)}${campo("Lugar", `<input data-imp-l maxlength="60" placeholder="${g.gps ? "Buscando…" : "Barichara"}">`)}</div>
        <div class="imp-fotos">${g.xs.slice(0, 12).map(x => `<img src="${x.url}" alt="" loading="lazy">`).join("")}${g.xs.length > 12 ? `<span>+${g.xs.length - 12}</span>` : ""}</div></div>`).join("")}</div>
      ${gs.some(g => g.gps) ? `<p class="suave" style="font-size:12.5px">El lugar se busca con las coordenadas de la foto en OpenStreetMap; la foto no sale de tu equipo.</p>` : ""}
      <p class="alb-error" role="alert"></p>
      <div class="botones"><button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn lleno" value="ok" type="submit">${ic("foto")} Crear ${gs.length} ${gs.length === 1 ? "recuerdo" : "recuerdos"}</button></div>`;
    // El lugar de cada día, de a uno (OpenStreetMap pide no más de una consulta por segundo)
    (async () => {
      for (const [i, g] of gs.entries()) {
        if (!g.gps || !d.open) continue;
        const nombre = await lugarDe(g.gps.lat, g.gps.lon);
        const campoL = d.querySelector(`.imp-grupo[data-i="${i}"] [data-imp-l]`);
        if (campoL) { if (!campoL.value && nombre) campoL.value = nombre; campoL.placeholder = "Barichara"; }
        await new Promise(ok => setTimeout(ok, 1100));
      }
    })();
    form.addEventListener("submit", async e => {
      if (e.submitter?.value !== "ok") return;
      e.preventDefault();
      const boton = e.submitter, error = d.querySelector(".alb-error"), v = form.elements.v.value.trim(), o = form.elements.o.value;
      const elegidos = gs.map((g, i) => ({ g, el: d.querySelector(`.imp-grupo[data-i="${i}"]`) })).filter(x => x.el.querySelector("[data-imp-si]").checked);
      if (!elegidos.length) { error.textContent = "Marca al menos un día."; return; }
      boton.disabled = true; let hechas = 0, fallidas = 0; const total = elegidos.reduce((n, x) => n + x.g.xs.length, 0);
      for (const { g, el } of elegidos) {
        const fotos = [];
        for (const x of g.xs) {
          boton.textContent = `Subiendo ${++hechas} de ${total}…`;
          try { fotos.push(await subirFoto(x.a)); } catch { fallidas++; }
        }
        if (!fotos.length) continue;
        const r = { f: g.f, c: Date.now(), fotos }, t = el.querySelector("[data-imp-t]").value.trim(), l = el.querySelector("[data-imp-l]").value.trim();
        if (t) r.t = t; if (l) r.l = l; if (v) r.v = v; if (o) r.o = o;
        responder(WB, "alb#" + nuevoId(), JSON.stringify(r));
        await new Promise(ok => setTimeout(ok, 2));
      }
      datos.forEach(x => URL.revokeObjectURL(x.url));
      d.close(); d.remove(); pintarDetalle();
      toast(`Listo: ${elegidos.length} ${elegidos.length === 1 ? "recuerdo" : "recuerdos"} con ${total - fallidas} fotos${fallidas ? ` (${fallidas} no se pudieron leer)` : ""}`);
    });
    d.addEventListener("close", () => { if (d.returnValue !== "ok") { datos.forEach(x => URL.revokeObjectURL(x.url)); d.remove(); } });
  }


  /* ---------- Volver: las pantallas del álbum van una dentro de otra (año › Mis álbumes › álbum),
   * así que llevan siempre su flecha, también en computador, y regresan a la pantalla de donde se vino. ---------- */
  const esAlb = x => x === "albumes" || /^(album|aportar):/.test(String(x || ""));
  const PILA = [];
  {
    const elegirAntes = elegir;
    elegir = sel => {
      const antes = estado.sel;
      if (esAlb(sel) && sel !== antes) {
        const i = PILA.indexOf(sel);
        if (i >= 0) PILA.length = i; else if (antes != null) PILA.push(antes);
      } else if (!esAlb(sel)) PILA.length = 0;
      elegirAntes(sel);
    };
  }
  ACC.albVolver = () => { const x = PILA.pop(); if (x == null) ACC.volver(); else { PILA.push(x); elegir(x); } };
  /** El encabezado con la flecha de volver siempre visible */
  const cabAlb = (...a) => cab(...a).replace('class="rb volver" data-acc="volver"', 'class="rb volver siempre" data-acc="albVolver"');
  /* ---------- Avisos a tiempo: el álbum de diciembre, antes de un cumpleaños y al volver de un viaje ----------
   * Las mismas reglas en Android (notificación) e iPhone (notificación programada). En la web se ven en Mi ruta. */
  const avisosApagados = () => respuesta("alb-avisos") === "no";
  function avisosAlbum(hoy = hoyFecha()) {
    if (avisosApagados()) return [];
    const rs = recuerdos(), out = [], y = hoy.getFullYear(), hoyIso = iso(hoy), dias = (a, b) => Math.round((deIso(b) - deIso(a)) / 86400000);
    const fotosDe = xs => xs.reduce((n, r) => n + (r.fotos || []).length, 0);
    const delAnio = rs.filter(r => r.f.slice(0, 4) === String(y));
    if (hoy.getMonth() === 11 && fotosDe(delAnio) >= MIN_FOTOS)
      out.push({ k: `dic-${y}`, ic: "foto", t: `Tu álbum ${y} ya está listo para armar`, x: `${delAnio.length} recuerdos y ${fotosDe(delAnio)} fotos de este año. Un buen regalo para diciembre.`, sel: `album:${y}`, b: "Armar mi álbum" });
    const cumple = {};
    rs.filter(r => r.o === "CUMPLE").forEach(r => String(r.p || "").split(",").map(x => x.trim()).filter(Boolean).forEach(p => { if (!cumple[p] || r.f > cumple[p]) cumple[p] = r.f; }));
    Object.entries(cumple).forEach(([p, f]) => {
      let prox = `${y}${f.slice(4)}`; if (prox < hoyIso) prox = `${y + 1}${f.slice(4)}`;
      const n = dias(hoyIso, prox);
      if (n >= 0 && n <= 7) out.push({ k: `cum-${p}-${prox.slice(0, 4)}`, ic: "foto", t: n ? `El cumpleaños de ${p} es en ${n} ${n === 1 ? "día" : "días"}` : `Hoy es el cumpleaños de ${p}`, x: "Ten la cámara lista: el recuerdo de este año completa su álbum.", acc: "albNuevo", arg: prox, b: "Agregar recuerdo" });
    });
    viajes().forEach(v => {
      const xs = rs.filter(r => r.v === v), fin = xs.map(r => r.h || r.f).sort().pop(), n = fin ? dias(fin, hoyIso) : -1;
      if (n >= 2 && n <= 10 && fotosDe(xs)) out.push({ k: `via-${v}`, ic: "avion", t: `De regreso: ${v}`, x: `Su álbum tiene ${fotosDe(xs)} fotos. Ármalo ahora que el viaje está fresco.`, sel: `album:v:${v}`, b: "Armar su álbum" });
    });
    return out.filter(a => respuesta("alb-visto#" + a.k) !== "1");
  }
  function avisosHtml() {
    return avisosAlbum().map(a => `<div class="alb-aviso" role="status"><span class="alb-aviso-ic">${ic(a.ic)}</span><div><b>${esc(a.t)}</b><p>${esc(a.x)}</p>
      <div class="alb-aviso-bt">${a.sel ? `<button class="btn mini lleno" data-sel="${esc(a.sel)}">${esc(a.b)}</button>` : `<button class="btn mini lleno" data-acc="${a.acc}" data-arg="${esc(a.arg)}">${esc(a.b)}</button>`}<button class="btn mini" data-acc="albAvisoVisto" data-arg="${esc(a.k)}">Ahora no</button></div></div></div>`).join("");
  }
  ACC.albAvisoVisto = (_, k) => { responder(WB, "alb-visto#" + k, "1"); pintarDetalle(); };
  ACC.albAvisos = el => { responder(WB, "alb-avisos", el.checked ? "" : "no"); pintarDetalle(); };
  ACC.albNuevo = (_, fecha) => dialogoRecuerdo({ f: /^\d{4}-\d\d-\d\d$/.test(fecha || "") ? fecha : iso(hoyFecha()) });
  ACC.albEditar = (_, id) => { const r = recuerdos().find(x => x.id === id); if (r) dialogoRecuerdo(r); };
  /** El editor de fotos directo desde Contenido: encuadre, zoom, voltear, filtros y luz; se guarda en su recuerdo. */
  ACC.albEditarFoto = (_, arg) => {
    const [id, ruta] = String(arg).split("|"), r = recuerdos().find(x => x.id === id), i = (r?.fotos || []).findIndex(f => f.r === ruta);
    if (i < 0) return;
    encuadre(r.fotos[i], x => { const fotos = r.fotos.slice(); fotos[i] = x; const { id: _id, ...o } = r; responder(WB, "alb#" + id, JSON.stringify({ ...o, fotos })); toast("Foto editada"); });
  };

  /* ---------- En el año (Mi ruta › año › Álbum) ---------- */
  function tiraPrivada(rs) {
    return `<div class="album album-tira alb-tira">${rs.map(r => `<button class="recuerdo alb-rec" data-acc="albEditar" data-arg="${esc(r.id)}">${r.fotos?.[0] ? `<img data-alb-ruta="${esc(r.fotos[0].r)}" alt="">` : ""}
      <span><b>${esc(r.t || OCASIONES.find(o => o[0] === r.o)?.[1] || "Recuerdo")}</b>${esc(deIso(r.f).toLocaleDateString("es", { day: "numeric", month: "short" }))}${r.v ? ` · ${esc(r.v)}` : ""}</span>
      ${r.fotos?.length > 1 ? `<i class="alb-n">${r.fotos.length}</i>` : ""}</button>`).join("")}</div>`;
  }
  if (typeof albumAnio === "function") {
    const base = albumAnio;
    albumAnio = (a, metas) => {
      const rs = delAlcance(String(a)), vs = [...new Set(rs.map(r => r.v).filter(Boolean))];
      const bloque = (a === hoyFecha().getFullYear() ? avisosHtml() : "") + `<div class="alb-acciones"><button class="btn lleno" data-acc="albNuevo" data-arg="${a === hoyFecha().getFullYear() ? iso(hoyFecha()) : `${a}-01-01`}">${ic("mas")} Agregar recuerdo</button><button class="btn" data-acc="albImportar" data-arg="${a}">${ic("cuadricula")} Importar varias fotos</button>
          <button class="btn" data-sel="album:${a}">${ic("foto")} Armar mi álbum ${a}</button><button class="btn" data-sel="albumes">${ic("cuadricula")} Mis álbumes</button>${vs.map(v => `<button class="btn" data-sel="album:v:${esc(v)}">${ic("avion")} ${esc(v)}</button>`).join("")}</div>
        ${rs.length ? `<p class="alb-sub">${ic("candado")} Recuerdos del álbum · solo tú los ves</p>${tiraPrivada(rs)}<p class="alb-sub">Tus publicaciones de ${a}</p>` : ""}`;
      return base(a, metas).replace(/(<p class="suave" style="margin:6px 0 12px">[^<]*<\/p>)/, `$1${bloque}`)
        .replace("Todavía no hay recuerdos de este año. Regístralos desde la app.", "Todavía no hay publicaciones de este año.");
    };
  }
  /* Mi vida en años: los años con recuerdos del álbum llevan una marca (y la cuenta va en las fichas) */
  { const base = DET["ruta.puntos"] || DET.puntos; if (base) DET["ruta.puntos"] = (...a) => {
      const anios = new Set(recuerdos().map(r => r.f.slice(0, 4)));
      let h = base(...a); if (!anios.size) return h;
      h = h.replace(/<button class="pv ([^"]*)" data-sel="a:(\d{4})"([^>]*)>/g, (m, cls, an, resto) => anios.has(an) ? `<button class="pv ${cls} con-album" data-sel="a:${an}"${resto.replace(/aria-label="([^"]*)"/, (x, l) => `aria-label="${l}, con recuerdos"`)}>` : m);
      return h.replace('<span role="listitem" class="pv-chip"><i class="ley-meta"></i>', `<span role="listitem" class="pv-chip"><i class="ley-album"></i><b>${anios.size}</b> con recuerdos</span><span role="listitem" class="pv-chip"><i class="ley-meta"></i>`);
    }; }
  /* En cada día: «Recuerdo» junto a las secciones del día */
  for (const k of ["ruta.d", "hoy.d"]) {
    const base = DET[k]; if (!base) continue;
    DET[k] = arg => base(arg).replace("</nav>", `<button type="button" class="chip" data-acc="albNuevo" data-arg="${esc(arg)}">${ic("foto")}Recuerdo</button></nav>`);
  }

  /* ---------- Mis álbumes ---------- */
  function criterioTxt(c) {
    const oc = OCASIONES.find(o => o[0] === c.oc)?.[1];
    const partes = [oc ? `${oc}` : "Todos los recuerdos", c.per ? `de ${c.per}` : "", c.vi ? `del viaje «${c.vi}»` : "",
      c.ad && c.ah ? `de ${c.ad} a ${c.ah}` : c.ad ? `desde ${c.ad}` : c.ah ? `hasta ${c.ah}` : "de todos los años"].filter(Boolean);
    return partes.join(" ");
  }
  DET["ruta.albumes"] = () => {
    const todos = recuerdos(), anios = [...new Set(todos.map(r => r.f.slice(0, 4)))].sort().reverse(), vs = viajes(), ts = temas();
    const fila = (alc, icono, titulo, sub) => `<button class="alb-fila" data-sel="album:${esc(alc)}"><span class="alb-fila-ic">${ic(icono)}</span><span><b>${esc(titulo)}</b><small>${esc(sub)}</small></span>${ic("der")}</button>`;
    const cuenta = rs => `${rs.length} ${rs.length === 1 ? "recuerdo" : "recuerdos"} · ${rs.reduce((s, r) => s + (r.fotos || []).length, 0)} fotos`;
    return cabAlb(av(ic("cuadricula"), "var(--burdeos)"), "Mis álbumes", "Por tema, por viaje o por año") + cuerpo(
      avisosHtml() +
      hoja(`<div class="cab-lista-btn"><h3 class="alb-h" style="margin:0">Por tema</h3><button class="btn mini oro" data-acc="albTema" data-arg="">${ic("mas")} Crear álbum</button></div>
        <p class="suave" style="margin:6px 0 10px;font-size:13px">Un álbum que junta recuerdos de varios años: los cumpleaños de Miguel de 0 a 23 años, tu cumbre, tus metas, lugares, ideas…</p>
        ${ts.length ? ts.map(alc => fila(alc, "cuadricula", cfg(alc).nombre, `${criterioTxt(cfg(alc))} · ${cuenta(delAlcance(alc))}`)).join("") : `<p class="vacio-mini">Aún no has creado álbumes por tema.</p>`}`) +
      (() => { if (Store.nube && COMP.mios == null) cargarMios(); const ms = Array.isArray(COMP.mios) ? COMP.mios : []; return ms.length ? hoja(`<h3 class="alb-h">Compartidos conmigo</h3>${ms.map(x => `<button class="alb-fila" data-sel="aportar:${esc(x.id)}"><span class="alb-fila-ic">${ic("compartir")}</span><span><b>${esc(x.nombre)}</b><small>El álbum de ${esc(x.dueno)}${x.activo ? "" : " · enlace apagado"}</small></span>${ic("der")}</button>`).join("")}`) : ""; })() +
      hoja(`<h3 class="alb-h">Viajes</h3>${vs.length ? vs.map(v => fila("v:" + v, "avion", v, `${rangoAnios(delAlcance("v:" + v))} · ${cuenta(delAlcance("v:" + v))}`)).join("") : `<p class="vacio-mini">Cuando un recuerdo tenga «Viaje», aparece aquí su álbum.</p>`}`) +
      hoja(`<h3 class="alb-h">Por año</h3>${anios.length ? anios.map(a => fila(a, "foto", `Álbum ${a}`, cuenta(delAlcance(a)))).join("") : `<p class="vacio-mini">Aún no hay recuerdos.</p>`}
        <div class="alb-acciones-mini"><button class="btn mini" data-acc="albNuevo" data-arg="${iso(hoyFecha())}">${ic("mas")} Agregar recuerdo</button><button class="btn mini" data-acc="albImportar" data-arg="">${ic("cuadricula")} Importar varias fotos</button></div>`) +
      hoja(`<label class="check"><input type="checkbox" data-acc-change="albAvisos" ${avisosApagados() ? "" : "checked"}><span><b>Avisos del álbum</b><small style="display:block;color:var(--tinta-suave);font-size:12.5px">En diciembre, cuando tu álbum del año está listo; una semana antes de un cumpleaños, y al volver de un viaje.</small></span></label>`), "max-width:860px");
  };
  /** Crear (o cambiar) un álbum por tema: su nombre y qué recuerdos reúne */
  ACC.albTema = (_, alc) => {
    const nuevo = !alc, c = nuevo ? {} : cfg(alc);
    document.getElementById("dlgTema")?.remove();
    const d = document.createElement("dialog"); d.id = "dlgTema"; d.className = "dlg-inf dlg-alb";
    const lista = (id, xs) => `<datalist id="${id}">${xs.map(x => `<option value="${esc(x)}">`).join("")}</datalist>`;
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>${nuevo ? "Nuevo álbum por tema" : "Cambiar el álbum"}</h3>
      <p class="suave">Elige qué recuerdos reúne. Puedes dejar en blanco lo que no importe.</p>
      <div class="chips alb-ideas">${[["Cumpleaños de…", "CUMPLE"], ["Un viaje", "VIAJE"], ["Mi cumbre", "CUMBRE"], ["Mis propósitos", "PROPOSITO"], ["Mis metas", "META"], ["Lugares", "LUGAR"], ["Ideas", "IDEA"], ["La familia", "FAMILIA"], ["Primeras veces", "PRIMERA"], ["Logros", "LOGRO"]].map(([n, o]) => `<button type="button" class="chip" data-idea="${o}">${n}</button>`).join("")}</div>
      ${campo("Nombre del álbum", `<input name="nombre" maxlength="80" required value="${esc(c.nombre || "")}" placeholder="Cumpleaños de Miguel">`)}
      <div class="form-2">${campo("Tema", `<select name="oc"><option value="">Todos</option>${OCASIONES.filter(o => o[0]).map(([k, n]) => `<option value="${k}" ${c.oc === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}
        ${campo("De quién", `<input name="per" list="albTP" maxlength="80" value="${esc(c.per || "")}" placeholder="Miguel">`)}</div>
      ${campo("Viaje", `<input name="vi" list="albTV" maxlength="80" value="${esc(c.vi || "")}" placeholder="Viaje a México">`)}
      <div class="form-2">${campo("Desde el año", `<input name="ad" type="number" inputmode="numeric" min="1900" max="2200" value="${esc(c.ad || "")}" placeholder="2003">`)}${campo("Hasta el año", `<input name="ah" type="number" inputmode="numeric" min="1900" max="2200" value="${esc(c.ah || "")}" placeholder="${hoyFecha().getFullYear()}">`)}</div>
      ${lista("albTP", personas())}${lista("albTV", viajes())}
      <p class="alb-error" role="alert"></p>
      <div class="botones">${nuevo ? "" : `<button class="btn peligro" value="borrar" type="submit" formnovalidate style="margin-right:auto">${ic("borrar")} Quitar álbum</button>`}<button class="btn" value="cancelar" type="submit" formnovalidate>Cancelar</button><button class="btn lleno" value="ok" type="submit">${nuevo ? "Crear álbum" : "Guardar"}</button></div></form>`;
    d.querySelector(".alb-ideas").addEventListener("click", e => { const b = e.target.closest("[data-idea]"); if (!b) return; d.querySelector('[name="oc"]').value = b.dataset.idea; const n = d.querySelector('[name="nombre"]'); if (!n.value) { n.value = b.textContent.replace("…", " "); n.focus(); } });
    d.addEventListener("close", () => {
      const fd = new FormData(d.querySelector("form")), v = d.returnValue;
      if (v === "ok") {
        const id = nuevo ? "t:" + nuevoId() : alc, x = {};
        ["nombre", "oc", "per", "vi", "ad", "ah"].forEach(k => { x[k] = String(fd.get(k) || "").trim(); });
        guardarCfg(id, x); toast(nuevo ? "Álbum creado" : "Álbum actualizado"); ir("ruta", "album:" + id);
      } else if (v === "borrar") {
        const antes = respuesta("albcfg#" + alc); responder(WB, "albcfg#" + alc, ""); ir("ruta", "albumes");
        toast("Quitaste el álbum (tus recuerdos siguen ahí)", { accion: "Deshacer", alHacer: () => { responder(WB, "albcfg#" + alc, antes); ir("ruta", "album:" + alc); } });
      }
      d.remove();
    });
    document.body.append(d); d.showModal();
  };
  /* Entrada en Mi ruta (debajo de «Libro de cumbres») */
  { const base = LISTAS.ruta; LISTAS.ruta = (...a) => {
      const h = base(...a); if (estado.filtro !== "todo") return h;
      const n = recuerdos().length + temas().length;
      return h.replace('<div class="items">', `<div class="items">${item("albumes", av(ic("cuadricula"), "var(--burdeos)"), "Mis álbumes", "", "Por tema, por viaje o por año", n ? `<span class="badge suave">${recuerdos().length}</span>` : "")}`);
    }; }

  /* ---------- Armar el álbum ---------- */
  let LOGO = null;
  /** El logo de SuRoute (assets/album/logo.svg, el mismo de las apps) como dato, para que viaje dentro del PDF */
  async function logoSR() {
    if (LOGO !== null) return LOGO;
    try { const t = await (await fetch("assets/album/logo.svg")).text(); LOGO = "data:image/svg+xml;base64," + btoa(unescape(encodeURIComponent(t))); } catch { LOGO = ""; }
    return LOGO;
  }
  const FORMATOS = [["CUADRADO", "Cuadrado", "21 × 21 cm · el clásico"], ["VERTICAL", "Vertical", "21 × 28 cm · para fotos del celular tomadas de pie"]];
  /** Los datos que recibe el motor: recuerdos del alcance (y publicaciones del año, si se quiere) con sus enlaces */
  async function datosAlbum(alc) {
    const c = cfg(alc), p = perfil(), esViaje = alc.startsWith("v:"), tema = esTema(alc);
    const ex = new Set(c.ex || []), exf = new Set(c.exf || []), enRango = f => (!c.de || f >= c.de) && (!c.a || f <= c.a);
    let rs = delAlcance(alc).filter(r => !ex.has(r.id) && enRango(r.f));
    if (c.per) rs = rs.filter(r => String(r.p || "").split(",").map(s => s.trim()).includes(c.per));
    const rutas = rs.flatMap(r => (r.fotos || []).map(f => f.r)).concat(c.tapa && !/^https?:/.test(c.tapa) ? [c.tapa] : []), us = await urlsDe(rutas), u = {};
    rutas.forEach((r, i) => { u[r] = us[i]; });
    const lista = rs.map(r => ({ id: r.id, fecha: r.f, fin: r.h, ocasion: r.o, titulo: r.t, nota: r.n, lugar: r.l, viaje: esViaje ? null : r.v, ly: r.ly, media: r.m, diseno: r.dz, pg: r.pg,
      fotos: (r.fotos || []).filter(f => u[f.r] && !exf.has(f.r)).map(f => ({ ...edicion(f), k: f.r, src: u[f.r], w: f.w, h: f.h })) }));
    const aps = aportesDe(alc).filter(x => !ex.has(x.id) && enRango(x.f));
    if (aps.length) {
      const ru = aps.flatMap(x => x.fotos.map(f => f.r)), uu = await urlsDe(ru);
      ru.forEach((r, i) => { u[r] = uu[i]; });
      aps.forEach(x => lista.push({ id: x.id, fecha: x.f, titulo: x.t, nota: x.n, lugar: x.l, fotos: x.fotos.filter(f => u[f.r] && !exf.has(f.r)).map(f => ({ src: u[f.r], w: f.w, h: f.h })) }));
    }
    if (esAnio(alc) && c.pub !== false) {
      if (!estado.misPosts && typeof cargarMisPosts === "function") await cargarMisPosts();
      for (const x of postsDe(alc)) {
        if (ex.has("post:" + x.id) || !enRango(iso(new Date(x.creadoEn)))) continue;
        const pid = "post:" + x.id, edp = c.edp || {}, extra = ((c.pfa || {})[pid] || []).filter(f => !exf.has(f.r));
        const srcs = fotosPost(x).filter(u => !exf.has(u));
        if (!srcs.length && !extra.length && !x.texto) continue;
        const fotos = await Promise.all(srcs.slice(0, 12).map(src => new Promise(ok => { const i = new Image(); i.onload = () => ok({ ...edicion(edp[src] || {}), k: src, src, w: i.naturalWidth, h: i.naturalHeight }); i.onerror = () => ok(null); i.src = src; })));
        // Las fotos agregadas a esta publicación solo en el álbum
        const ue = extra.length ? await urlsDe(extra.map(f => f.r)) : [];
        extra.forEach((f, i) => { if (ue[i]) fotos.push({ ...edicion(edp[f.r] || {}), k: f.r, src: ue[i], w: f.w, h: f.h }); });
        const tx = (c.txt || {})[pid] || {};
        lista.push({ id: pid, fecha: iso(new Date(x.creadoEn)), titulo: tx.t ?? x.metaTitulo ?? "", nota: tx.n ?? x.texto ?? "", fotos: fotos.filter(Boolean), pg: (c.pgp || {})[pid] });
      }
    }
    const nombre = (c.per || p.nombre || "").split(" ")[0];
    // La foto puede ser de un recuerdo o de una publicación propia
    const tapa = (c.tapa && !/^https?:/.test(c.tapa) && u[c.tapa] ? (() => { const r = rs.flatMap(x => x.fotos || []).find(f => f.r === c.tapa); return { ...edicion(r || {}), src: u[c.tapa], w: r?.w, h: r?.h }; })() : null) || (c.tapa && lista.flatMap(x => x.fotos).find(f => f.k === c.tapa)) || null;
    return {
      diseno: c.d || (esViaje ? "EXPEDICION" : "ANTIGUO"), formato: c.fo || "CUADRADO", logo: await logoSR(), idioma: "es", soloViaje: esViaje, portadaFoto: tapa,
      titulo: c.ti || (esViaje || tema ? nombreAlc(alc) : nombre ? `El ascenso de ${nombre}` : `Mi ascenso ${alc}`),
      // Los mismos materiales de «Mi cuaderno»: su cuero (con el color de tapa de ese año), su papel y su letra
      alc, mat: "assets/cuaderno/", tapas: respuesta("cuaderno#tapas"), letra: respuesta("cuaderno#letra"), letras: respuesta("cuaderno#letras"), color: c.ct || "", noche: (t => t ? t === "dark" : matchMedia("(prefers-color-scheme: dark)").matches)(document.documentElement.dataset.theme),
      subtitulo: c.su || (esViaje || tema ? rangoAnios(rs) : alc), frase: c.fr || "", carta: c.ca || "", firma: c.fi || "",
      tx: { ocasiones: Object.fromEntries(OCASIONES.filter(o => o[0])), expedicion: c.exp || "Expedición", resumen: c.res || "Resumen", anioLugares: c.lug || (esViaje || tema ? nombreAlc(alc) : `${alc} en lugares`), dias: "días", lugares: "lugares", fotos: "fotos", recuerdos: "recuerdos", viaje: "viaje", viajes: "viajes",
        aMano: c.mano || "Para escribir a mano", qr: "Escanéalo para verlo y oírlo", lema: c.lema || "Tu vida es la montaña. Cada día es un paso.", marca: "SuRoute · Ruta a la Cima", metodo: "Método Ruta a la Cima", pagina: "Página", paginas: "Páginas", de: "de", anterior: "Anterior", siguiente: "Siguiente" },
      recuerdos: lista, orden: c.ord || []
    };
  }

  DET["ruta.album"] = arg => {
    const alc = String(arg || hoyFecha().getFullYear()), c = cfg(alc), esViaje = alc.startsWith("v:"), tema = esTema(alc), rs = delAlcance(alc), anio = esAnio(alc) ? alc : (rs[0]?.f || "").slice(0, 4);
    const nFotos = rs.reduce((s, r) => s + (r.fotos || []).length, 0), nPosts = !esAnio(alc) || c.pub === false ? 0 : postsDe(alc).length;
    const dis = c.d || (esViaje ? "EXPEDICION" : "ANTIGUO"), pers = personas(), est = estado.albArmar || {};
    const fotosTapa = rs.flatMap(r => r.fotos || []).slice(0, 24);
    return cabAlb(av(ic(esViaje ? "avion" : tema ? "cuadricula" : "foto"), "var(--burdeos)"), nombreAlc(alc), "Arma, mira y pide tu álbum impreso",
        tema ? `<button class="rb" data-acc="albTema" data-arg="${esc(alc)}" aria-label="Cambiar qué reúne este álbum" title="Cambiar qué reúne este álbum">${ic("editar")}</button>` : "") + cuerpo(
      `<div class="migas"><button data-sel="albumes">Mis álbumes</button> › ${esAnio(alc) ? `<button data-sel="a:${anio}">${anio}</button> › ` : ""}<span>${esc(nombreAlc(alc))}</span></div>` +
      (tema ? `<p class="alb-criterio">${ic("info")} ${esc(criterioTxt(c))}</p>` : "") +
      `<div class="alb-armar"><div class="alb-col">` +
      hoja(`<h3 class="alb-h">Formato</h3><div class="alb-formatos" role="radiogroup" aria-label="Formato del álbum">${FORMATOS.map(([k, n, x]) =>
        `<button role="radio" aria-checked="${(c.fo || "CUADRADO") === k}" class="alb-fo alb-fo-${k}" data-acc="albCfg" data-arg="${esc(alc)}|fo|${k}"><i aria-hidden="true"></i><span><b>${n}</b><small>${x}</small></span></button>`).join("")}</div>`) +
      hoja(`<h3 class="alb-h">Diseño</h3><div class="alb-disenos" role="radiogroup" aria-label="Diseño del álbum">${DISENOS.map(([k, n, s]) =>
        `<button role="radio" aria-checked="${dis === k}" class="alb-dis alb-dis-${k}" data-acc="albCfg" data-arg="${esc(alc)}|d|${k}"><span class="alb-dis-tapa" aria-hidden="true"><i></i></span><b>${n}</b><small>${s}</small></button>`).join("")}</div>`) +
      hoja(`<h3 class="alb-h">Portada y textos</h3><div class="form">
        ${campo("Título", `<input data-alb-cfg="${esc(alc)}|ti" maxlength="80" value="${esc(c.ti || "")}" placeholder="${esc(esViaje || tema ? nombreAlc(alc) : "El ascenso de Tomás")}">`)}
        ${campo("Subtítulo de la portada", `<input data-alb-cfg="${esc(alc)}|su" maxlength="60" value="${esc(c.su || "")}" placeholder="${esc(esAnio(alc) ? alc : rangoAnios(rs))}">`)}
        ${campo(esViaje ? "Frase del viaje" : "La frase del año", `<input data-alb-cfg="${esc(alc)}|fr" maxlength="120" value="${esc(c.fr || "")}" placeholder="${esViaje ? "El viaje en que caminamos el Camino Real" : "El año en que aprendió a montar bicicleta"}">`)}
        ${campo("Carta de cierre", `<textarea data-alb-cfg="${esc(alc)}|ca" rows="4" maxlength="1500" placeholder="Querido Tomás: este año subiste más alto de lo que creías…">${esc(c.ca || "")}</textarea>`)}
        ${campo("Firma", `<input data-alb-cfg="${esc(alc)}|fi" maxlength="60" value="${esc(c.fi || "")}" placeholder="Papá y mamá">`)}</div>
        <details class="alb-mas"><summary>Más textos del álbum</summary><div class="form">
          ${campo("Lema de la contraportada", `<input data-alb-cfg="${esc(alc)}|lema" maxlength="120" value="${esc(c.lema || "")}" placeholder="Tu vida es la montaña. Cada día es un paso.">`)}
          ${campo("Página para escribir a mano", `<input data-alb-cfg="${esc(alc)}|mano" maxlength="60" value="${esc(c.mano || "")}" placeholder="Para escribir a mano">`)}
          ${campo("Encabezado de cada viaje", `<input data-alb-cfg="${esc(alc)}|exp" maxlength="40" value="${esc(c.exp || "")}" placeholder="Expedición">`)}
          ${campo("Encabezado del resumen", `<input data-alb-cfg="${esc(alc)}|res" maxlength="40" value="${esc(c.res || "")}" placeholder="Resumen">`)}
          ${campo("Título del resumen", `<input data-alb-cfg="${esc(alc)}|lug" maxlength="80" value="${esc(c.lug || "")}" placeholder="${esc(esAnio(alc) ? `${alc} en lugares` : nombreAlc(alc))}">`)}
        </div><p class="suave" style="font-size:12.5px;margin:8px 0 0">Los textos de cada recuerdo se cambian con «Editar» en Contenido.</p></details>
        ${fotosTapa.length ? `<p class="alb-sub">Foto de portada</p><div class="alb-tapas"><button class="alb-tapa${!c.tapa ? " sel" : ""}" data-acc="albCfg" data-arg="${esc(alc)}|tapa|" aria-pressed="${!c.tapa}">${ic("cumbre")}<span>Montaña</span></button>${fotosTapa.map(f =>
          `<button class="alb-tapa${c.tapa === f.r ? " sel" : ""}" data-acc="albCfg" data-arg="${esc(alc)}|tapa|${esc(f.r)}" aria-pressed="${c.tapa === f.r}" aria-label="Usar esta foto en la portada"><img data-alb-ruta="${esc(f.r)}" alt=""></button>`).join("")}</div>` : ""}`) +
      hoja(`<h3 class="alb-h">Qué entra</h3>
        ${!esAnio(alc) ? "" : `<label class="check"><input type="checkbox" data-acc-change="albPub" data-arg="${esc(alc)}" ${c.pub !== false ? "checked" : ""}><span>Incluir mis publicaciones de ${esc(alc)} con fotos o texto</span></label>`}
        ${pers.length ? `<p class="alb-sub">Solo los recuerdos de</p><div class="chips"><button class="chip" data-acc="albCfg" data-arg="${esc(alc)}|per|" aria-pressed="${!c.per}">Todos</button>${pers.map(x => `<button class="chip" data-acc="albCfg" data-arg="${esc(alc)}|per|${esc(x)}" aria-pressed="${c.per === x}">${esc(x)}</button>`).join("")}</div>` : ""}
        <p class="alb-sub">Solo estas fechas (opcional)</p>
        <div class="form-2">${campo("Desde", `<input type="date" data-alb-cfg="${esc(alc)}|de" value="${esc(c.de || "")}">`)}${campo("Hasta", `<input type="date" data-alb-cfg="${esc(alc)}|a" value="${esc(c.a || "")}">`)}</div>
        <p class="suave" style="margin:10px 0 0">${rs.length} ${rs.length === 1 ? "recuerdo" : "recuerdos"} · ${nFotos} fotos${nPosts ? ` · ${nPosts} publicaciones` : ""}</p>
        <div class="alb-acciones-mini"><button class="btn mini" data-acc="albNuevo" data-arg="${esc(rs[0]?.f || (anio ? anio + "-01-01" : ""))}">${ic("mas")} Agregar recuerdo</button><button class="btn mini" data-acc="albImportar" data-arg="${esc(alc)}">${ic("cuadricula")} Importar varias fotos</button></div>`) +
      contenidoHtml(alc, c, rs, !esAnio(alc)) +
      `</div><div class="alb-col alb-col-der">` +
      hoja(`<h3 class="alb-h">Tu álbum</h3><div class="alb-resumen" data-alb-resumen="${esc(alc)}"><p class="suave">Contando páginas…</p></div>
        <div class="alb-botones"><button class="btn lleno" data-acc="albEditor" data-arg="${esc(alc)}">${ic("editar")} Ver y editar páginas</button><button class="btn" data-acc="albRevista" data-arg="${esc(alc)}">${ic("ojo")} Hojear</button></div>
        <div class="alb-camino"><b>Imprímelo tú</b><p class="suave">Descarga el PDF a tamaño real y llévalo a la imprenta que quieras, o imprímelo en casa. En el diálogo elige «Guardar como PDF».</p>
          <button class="btn" data-acc="albPdf" data-arg="${esc(alc)}">${ic("descargar")} Descargar PDF</button></div>
        <div class="alb-camino"><b>Pídelo impreso</b><p class="suave">Nosotros lo imprimimos con papel de álbum y te lo enviamos. Tú eliges la edición y el papel.</p>
          <button class="btn oro" data-acc="albPedir" data-arg="${esc(alc)}">${ic("imprimir")} Pedir impreso</button></div>`) +
      compartidoHtml(alc) +
      (est.pedidos ? hoja(`<h3 class="alb-h">Mis pedidos</h3>${est.pedidos.length ? est.pedidos.map(p => `<div class="alb-pedido"><b>${esc(p.titulo)}</b><span>${esc(EDICIONES.find(e => e[0] === p.edicion)?.[1] || p.edicion)} · ${p.copias} ${p.copias === 1 ? "copia" : "copias"} · ${esc(ESTADO_PEDIDO[p.estado] || p.estado)}${p.precio ? ` · ${pesos(p.precio)}` : ""}</span>${p.pago_url && p.estado === "COTIZADO" ? `<a class="btn mini oro" href="${esc(p.pago_url)}" target="_blank" rel="noopener">${ic("candado")} Pagar ${p.precio ? pesos(p.precio) : ""}</a>` : ""}</div>`).join("") : `<p class="suave">Aún no has pedido álbumes.</p>`}`) : "") +
      `</div></div>`, "max-width:1180px");
  };
  /** El editor del contenido: cada recuerdo (y publicación) con su casilla y sus fotos; tocar una foto la saca o la vuelve a meter */
  function contenidoHtml(alc, c, rs, esViaje) {
    const ex = new Set(c.ex || []), exf = new Set(c.exf || []);
    const items = rs.map(r => ({ id: r.id, f: r.f, t: r.t || OCASIONES.find(o => o[0] === r.o)?.[1] || "Recuerdo", sub: [r.l, r.v].filter(Boolean).join(" · "), fotos: (r.fotos || []).map(f => ({ k: f.r, img: `<img data-alb-ruta="${esc(f.r)}" alt="">` })), editable: true }));
    if (!esViaje && c.pub !== false) postsDe(alc).forEach(x => { const tx = (c.txt || {})["post:" + x.id] || {}; items.push({ id: "post:" + x.id, f: iso(new Date(x.creadoEn)), t: tx.t || x.metaTitulo || (x.texto || "").slice(0, 60) || "Publicación", sub: "Publicación", post: true, fotos: fotosPost(x).map(u => ({ k: u, img: `<img src="${esc(u)}" alt="" loading="lazy">` })) }); });
    aportesDe(alc).forEach(x => items.push({ id: x.id, f: x.f, t: x.t || "Aporte", sub: x.autor ? `Aporte de ${x.autor}` : "Tu aporte", fotos: x.fotos.map(f => ({ k: f.r, img: `<img data-alb-ruta="${esc(f.r)}" alt="">` })) }));
    const orden = window.AlbumSR.ordenar(items, c.ord, x => x.f);
    if (!orden.length) return "";
    const ids = orden.map(x => x.id).join(",");
    return hoja(`<div class="alb-cont-cab"><h3 class="alb-h">Contenido</h3>${(c.ord || []).length ? `<button class="btn mini" data-acc="albOrdenFecha" data-arg="${esc(alc)}">${ic("calendario")} Ordenar por fecha</button>` : ""}</div>
      <p class="suave" style="margin:-6px 0 10px;font-size:13px">Marca qué entra en el álbum. Toca una foto para sacarla o volver a meterla. Con las flechas cambias el orden de las páginas.</p>
      <div class="alb-cont" data-alb-ids="${esc(ids)}">${orden.map((x, i) => { const fuera = ex.has(x.id); return `<div class="alb-item${fuera ? " fuera" : ""}">
        <div class="alb-item-cab"><span class="alb-orden"><button class="btn mini ico" data-acc="albMover" data-arg="${esc(alc)}|-1|${esc(x.id)}" aria-label="Subir" ${i ? "" : "disabled"}>${ic("arriba")}</button><button class="btn mini ico" data-acc="albMover" data-arg="${esc(alc)}|1|${esc(x.id)}" aria-label="Bajar" ${i < orden.length - 1 ? "" : "disabled"}>${ic("abajo")}</button></span><label class="check"><input type="checkbox" data-acc-change="albIncluir" data-arg="${esc(alc)}|${esc(x.id)}" ${fuera ? "" : "checked"}><span><b>${esc(x.t)}</b><small>${esc(deIso(x.f).toLocaleDateString("es", { day: "numeric", month: "short", year: "numeric" }))}${x.sub ? " · " + esc(x.sub) : ""}</small></span></label>
        ${x.editable ? `<button class="btn mini" data-acc="albEditar" data-arg="${esc(x.id)}">${ic("editar")} Editar</button>` : x.post ? `<button class="btn mini" data-acc="albTxtPost" data-arg="${esc(alc)}|${esc(x.id)}">${ic("editar")} Editar</button>` : ""}</div>
        ${x.fotos.length && !fuera ? `<div class="alb-item-fotos">${x.fotos.map(f => `<span class="alb-ft-caja"><button class="alb-ft${exf.has(f.k) ? " fuera" : ""}" data-acc="albFoto" data-arg="${esc(alc)}|${esc(f.k)}" aria-pressed="${!exf.has(f.k)}" aria-label="${exf.has(f.k) ? "Volver a meter esta foto" : "Sacar esta foto del álbum"}" title="${exf.has(f.k) ? "Volver a meter esta foto" : "Sacar esta foto del álbum"}">${f.img}${exf.has(f.k) ? ic("ojoNo") : ""}</button>${x.editable && !exf.has(f.k) ? `<button type="button" class="alb-ft-ed" data-acc="albEditarFoto" data-arg="${esc(x.id)}|${esc(f.k)}" aria-label="Editar esta foto: encuadre, zoom, filtros y luz" title="Editar foto">${ic("editar")}<span>Editar foto</span></button>` : ""}</span>`).join("")}</div>` : ""}</div>`; }).join("")}</div>`);
  }
  const ESTADO_PEDIDO = { NUEVO: "Recibido", COTIZADO: "Cotizado", PAGADO: "Pagado", EN_IMPRENTA: "En la imprenta", ENVIADO: "Enviado", ENTREGADO: "Entregado", CANCELADO: "Cancelado" };

  /* El resumen (páginas y avisos de calidad) se calcula con el motor después de pintar */
  async function pintarResumen() {
    altoColDer();
    const caja = document.querySelector("[data-alb-resumen]"); if (!caja || !window.AlbumSR) return;
    const alc = caja.dataset.albResumen, d = await datosAlbum(alc);
    if (!document.body.contains(caja)) return;
    const pags = AlbumSR.paginas(d), avisos = AlbumSR.calidad(d), nF = d.recuerdos.reduce((s, r) => s + r.fotos.length, 0);
    estado.albUltimo = { alc, paginas: pags.length, fotos: nF, formato: d.formato };
    caja.innerHTML = `<div class="alb-cifras"><div><b>${pags.length}</b><span>páginas</span></div><div><b>${nF}</b><span>fotos</span></div><div><b>${d.formato === "VERTICAL" ? "21 × 28" : "21 × 21"}</b><span>cm</span></div></div>
      ${nF < MIN_FOTOS ? `<p class="alb-aviso">${ic("info")} Agrega al menos ${MIN_FOTOS} fotos para poder pedirlo impreso (llevas ${nF}).</p>` : ""}
      ${avisos.length ? `<details class="alb-calidad"><summary>${ic("info")} ${avisos.length} ${avisos.length === 1 ? "foto se verá suave" : "fotos se verán suaves"} al imprimir</summary><ul>${avisos.map(a => `<li>Página ${a.pagina} · ${esc(a.titulo || "")}: ${a.px} px, necesita ${a.necesita} px. ${String(a.recuerdo).startsWith("post:") ? "" : `<button class="btn mini" data-acc="albEditar" data-arg="${esc(a.recuerdo)}">Cambiar</button>`}</li>`).join("")}</ul><p class="suave">Usa la foto original (no la de WhatsApp) o elige «Una foto por página» con otra combinación.</p></details>` : `<p class="alb-ok">${ic("check")} Todas las fotos tienen calidad para imprimir.</p>`}`;
  }
  { const base = pintarDetalle; pintarDetalle = (...a) => { const r = base(...a); if (String(estado.sel || "").startsWith("album:")) { const alc = String(estado.sel).slice(6); if (Store.nube && !COMP.porAlc[alc]) cargarCompartido(alc); pintarResumen(); if (!estado.albArmar?.pedidos && Store.nube) cargarPedidos(); } return r; }; }

  ACC.albCfg = (_, arg) => { const [alc, k, ...v] = String(arg).split("|"); guardarCfg(alc, { [k]: v.join("|") }); pintarDetalle(); };
  /** El título y el texto con que entra una publicación en este álbum (la publicación no cambia) */
  ACC.albTxtPost = (_, arg) => {
    const [alc, ...r] = String(arg).split("|"), id = r.join("|"), x = postsDe(alc).find(p => "post:" + p.id === id); if (!x) return;
    const c = cfg(alc), tx = (c.txt || {})[id] || {};
    document.getElementById("dlgTxt")?.remove();
    const d = document.createElement("dialog"); d.id = "dlgTxt"; d.className = "dlg-inf dlg-alb";
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>Textos en el álbum</h3><p class="suave">Solo cambian en este álbum; tu publicación queda igual.</p>
      ${campo("Título", `<input name="t" maxlength="120" value="${esc(tx.t ?? x.metaTitulo ?? "")}">`)}
      ${campo("Texto", `<textarea name="n" rows="4" maxlength="600">${esc(tx.n ?? x.texto ?? "")}</textarea>`)}
      <div class="botones"><button class="btn" value="original" type="submit" style="margin-right:auto">Volver al original</button><button class="btn" value="cancelar" type="submit">Cancelar</button><button class="btn lleno" value="ok" type="submit">Guardar</button></div></form>`;
    d.addEventListener("close", () => {
      const fd = new FormData(d.querySelector("form")), txt = { ...(cfg(alc).txt || {}) };
      if (d.returnValue === "ok") txt[id] = { t: String(fd.get("t")).trim(), n: String(fd.get("n")).trim() };
      else if (d.returnValue === "original") delete txt[id]; else { d.remove(); return; }
      guardarCfg(alc, { txt }); pintarDetalle(); d.remove();
    });
    document.body.append(d); d.showModal();
  };
  const alternar = (xs, v) => xs.includes(v) ? xs.filter(x => x !== v) : [...xs, v];
  ACC.albIncluir = (el, arg) => { const [alc, ...r] = String(arg).split("|"), id = r.join("|"); guardarCfg(alc, { ex: alternar(cfg(alc).ex || [], id) }); pintarDetalle(); };
  /** Mover un recuerdo una posición; desde ahí el álbum sigue el orden de la persona */
  ACC.albMover = (el, arg) => {
    const [alc, dir, ...r] = String(arg).split("|"), id = r.join("|");
    const ids = (el.closest("[data-alb-ids]")?.dataset.albIds || "").split(",").filter(Boolean);
    const i = ids.indexOf(id), j = i + Number(dir);
    if (i < 0 || j < 0 || j >= ids.length) return;
    [ids[i], ids[j]] = [ids[j], ids[i]];
    guardarCfg(alc, { ord: ids }); pintarDetalle();
  };
  ACC.albOrdenFecha = (_, alc) => { guardarCfg(alc, { ord: [] }); pintarDetalle(); };
  ACC.albFoto = (_, arg) => { const [alc, ...r] = String(arg).split("|"), k = r.join("|"); guardarCfg(alc, { exf: alternar(cfg(alc).exf || [], k) }); pintarDetalle(); };
  ACC.albPub = (el, alc) => { guardarCfg(alc, { pub: el.checked }); pintarDetalle(); };
  document.addEventListener("change", e => {
    const x = e.target.closest?.("[data-alb-cfg]"); if (!x) return;
    const [alc, k] = x.dataset.albCfg.split("|"); guardarCfg(alc, { [k]: x.value.trim() }); pintarResumen();
  });

  /* ---------- Vista previa tipo revista y PDF ---------- */
  ACC.albRevista = async (_, alc) => {
    toast("Armando la vista previa…");
    const doc = AlbumSR.documento(await datosAlbum(alc), "revista");
    document.getElementById("albVisor")?.remove();
    const v = document.createElement("dialog"); v.id = "albVisor"; v.className = "alb-visor";
    v.innerHTML = `<button class="alb-visor-x" aria-label="Cerrar la vista previa">${ic("cerrar")}</button><iframe title="Vista previa del álbum"></iframe>`;
    document.body.append(v); v.querySelector("iframe").srcdoc = doc; v.showModal();
    v.querySelector(".alb-visor-x").onclick = () => v.close(); v.addEventListener("close", () => v.remove());
  };
  ACC.albPdf = async (_, alc) => {
    toast("Preparando el PDF…");
    const d = await datosAlbum(alc), html = AlbumSR.documento(d, "imprimir");
    const f = Object.assign(document.createElement("iframe"), { title: "Álbum para imprimir" });
    f.style.cssText = "position:fixed;right:0;bottom:0;width:1px;height:1px;border:0;opacity:0";
    document.body.append(f); f.srcdoc = html;
    f.onload = async () => {
      const imgs = [...f.contentDocument.images]; await Promise.all(imgs.map(i => i.complete ? 0 : new Promise(ok => { i.onload = i.onerror = ok; })));
      f.contentDocument.title = (d.titulo || "album").replace(/[\\/:*?"<>|]/g, "");
      f.contentWindow.focus(); f.contentWindow.print(); setTimeout(() => f.remove(), 60000);
    };
  };

  /* ---------- Vista previa y edición: todas las páginas a la vista; tocar una abre sus textos, su ubicación y su diseño ---------- */
  const ED = { alc: "", sel: null };
  /** Guarda un campo de un recuerdo (alb#id) sin abrir el formulario */
  function ponerRecuerdo(id, cambio) {
    const r = recuerdos().find(x => x.id === id); if (!r) return;
    const { id: _id, ...o } = r, n = { ...o, ...cambio };
    Object.keys(cambio).forEach(k => { if (n[k] === "" || n[k] == null || (k === "ly" && n[k] === "AUTO")) delete n[k]; });
    return responder(WB, "alb#" + id, JSON.stringify(n));
  }
  /** Lo que se arma a mano en el editor: un recuerdo o una publicación del año. Las publicaciones no se tocan: sus páginas
   *  (pgp), la edición de sus fotos (edp) y las fotos agregadas en el álbum (pfa) quedan en la configuración del álbum. */
  function fuente(id, alc = ED.alc) {
    if (!String(id).startsWith("post:")) return recuerdos().find(x => x.id === id);
    const c = cfg(alc), x = postsDe(alc).find(p => "post:" + p.id === id); if (!x) return null;
    const edp = c.edp || {}, extra = (c.pfa || {})[id] || [];
    return { id, post: true, fotos: [...fotosPost(x).map(u => ({ r: u })), ...extra].map(f => ({ ...f, ...(edp[f.r] || {}) })), pg: (c.pgp || {})[id] };
  }
  function ponerFuente(id, cambio) {
    if (!String(id).startsWith("post:")) return ponerRecuerdo(id, cambio);
    const c = cfg(ED.alc), x = postsDe(ED.alc).find(p => "post:" + p.id === id), urls = x ? fotosPost(x) : [], out = {};
    if ("pg" in cambio) { const m = { ...(c.pgp || {}) }; if (cambio.pg && cambio.pg.length) m[id] = cambio.pg; else delete m[id]; out.pgp = m; }
    if (cambio.fotos) {
      const edp = { ...(c.edp || {}) };
      cambio.fotos.forEach(f => { const e = edicion(f); if (Object.keys(e).length) edp[f.r] = e; else delete edp[f.r]; });
      out.edp = edp;
      out.pfa = { ...(c.pfa || {}), [id]: cambio.fotos.filter(f => !urls.includes(f.r)).map(f => ({ r: f.r, w: f.w, h: f.h })) };
    }
    guardarCfg(ED.alc, out);
  }
  /* ---------- Las páginas de un recuerdo, armadas a mano: diseño de cada página, qué fotos lleva, en qué orden y de qué tamaño ---------- */
  const DIS_PAG = [["UNA", "Una foto", 1], ["VERTICAL", "Una alta", 1], ["COMPLETA", "Página completa", 1], ["MARCO", "Con marco", 1], ["DOS", "Dos fotos", 2], ["TRES", "Tres fotos", 3], ["CUATRO", "Cuatro fotos", 4], ["SEIS", "Seis fotos", 6]];
  const cupoDe = ly => (DIS_PAG.find(x => x[0] === ly) || DIS_PAG[0])[2];
  /** El dibujo de cada diseño (cuadritos), para elegirlo de un vistazo. */
  const MINI = { UNA: [[0, 0, 24, 15]], VERTICAL: [[0, 0, 14, 24]], COMPLETA: [[0, 0, 24, 24]], MARCO: [[4, 3, 16, 14]], DOS: [[0, 0, 24, 13], [13, 15, 11, 9]],
    TRES: [[2, 6, 20, 9], [2, 16, 9.5, 7], [12.5, 16, 9.5, 7]], CUATRO: [[2, 6, 9.5, 8], [12.5, 6, 9.5, 8], [2, 15.5, 9.5, 8], [12.5, 15.5, 9.5, 8]],
    SEIS: [[2, 3, 9.5, 6], [12.5, 3, 9.5, 6], [2, 10, 9.5, 6], [12.5, 10, 9.5, 6], [2, 17, 9.5, 6], [12.5, 17, 9.5, 6]] };
  const mini = ly => `<svg viewBox="0 0 24 24" aria-hidden="true"><rect x=".5" y=".5" width="23" height="23" rx="2" class="mp"/>${MINI[ly].map(([x, y, w, h]) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="1"/>`).join("")}</svg>`;
  /** Las páginas como están ahora: las armadas a mano o, si no, una propuesta a partir de cómo las arma el álbum solo. */
  function paginasDe(r, exf = new Set()) {
    const fs = (r.fotos || []).filter(f => !exf.has(f.r)).map(f => f.r);
    if (r.pg?.length) return r.pg.map(p => ({ ...extrasPag(p), ly: p.ly || "UNA", f: (p.f || []).filter(k => fs.includes(k)), t: p.t || 100 }));
    const una = { COMPLETA: "COMPLETA", UNA: "UNA", MARCO: "MARCO", LADO: "VERTICAL" }[r.ly];
    if (una) return fs.map(k => ({ ly: una, f: [k], t: 100 }));
    const out = []; for (let i = 0; i < fs.length; i += 4) { const g = fs.slice(i, i + 4); out.push({ ly: ["UNA", "DOS", "TRES", "CUATRO"][g.length - 1], f: g, t: 100 }); }
    return out.length ? out : [{ ly: "UNA", f: [], t: 100 }];
  }
  /** Lo que una página lleva además de sus fotos: fondo, estilo de las fotos, inclinadas, texto y adorno (igual que las apps). */
  const extrasPag = p => { const o = {}; ["fo", "es", "tx", "ad"].forEach(k => { if (p[k]) o[k] = p[k]; }); if (p.in) o.in = 1; return o; };
  const FONDOS_PAG = [["", "Del álbum", "var(--hoja)"], ["blanco", "Blanco", "#FFFFFF"], ["crema", "Crema", "#F6EEDC"], ["kraft", "Kraft", "#CDB38E"], ["salvia", "Salvia", "#DCE3D3"], ["cielo", "Cielo", "#DCE7EE"], ["rosa", "Rosa", "#F4E1DC"], ["noche", "Noche", "#22201E"], ["lacre", "Lacre", "#7A2A1C"]];
  const ESTILOS_PAG = [["", "Del álbum"], ["borde", "Borde blanco"], ["polaroid", "Polaroid"], ["redonda", "Redondeadas"], ["sombra", "Con sombra"], ["esquinas", "Esquineros"], ["cinta", "Con cinta"]];
  const ADORNOS_PAG = [["", "Ninguno"], ["sello", "Sello"], ["montana", "Montaña"], ["brujula", "Brújula"], ["ramita", "Ramita"], ["sol", "Sol"], ["corazon", "Corazón"]];
  function extrasPanel(p, pi) {
    const abierto = ED.pbAbierto === pi;
    return `<details class="pb-extra"${abierto ? " open" : ""} data-pb-det="${pi}"><summary>${ic("editar")} Fondo, estilo, texto y adorno</summary>
      <p class="pb-et">Fondo</p><div class="pb-fondos" role="radiogroup" aria-label="Fondo de la página ${pi + 1}">${FONDOS_PAG.map(([k, n, c]) => `<button type="button" role="radio" aria-checked="${(p.fo || "") === k}" data-pb="fo" data-arg="${pi}|${k}" title="${n}" aria-label="${n}"><i style="background:${c}"></i></button>`).join("")}</div>
      <p class="pb-et">Estilo de las fotos</p><div class="pb-chips" role="radiogroup" aria-label="Estilo de las fotos">${ESTILOS_PAG.map(([k, n]) => `<button type="button" role="radio" aria-checked="${(p.es || "") === k}" data-pb="es" data-arg="${pi}|${k}">${n}</button>`).join("")}</div>
      <label class="pb-inc"><input type="checkbox" data-pb-in="${pi}"${p.in ? " checked" : ""}> Fotos inclinadas, como pegadas a mano</label>
      <label class="pb-texto"><span>Texto de la página</span><input data-pb-tx="${pi}" maxlength="160" value="${esc(p.tx || "")}" placeholder="Una frase para esta página"></label>
      <p class="pb-et">Adorno</p><div class="pb-adornos" role="radiogroup" aria-label="Adorno de la página">${ADORNOS_PAG.map(([k, n]) => `<button type="button" role="radio" aria-checked="${(p.ad || "") === k}" data-pb="ad" data-arg="${pi}|${k}" title="${n}" aria-label="${n}">${k && window.AlbumSR?.adornos?.[k] ? `<span class="alb-adorno-mini">${AlbumSR.adornos[k]}</span>` : `<span>${n}</span>`}</button>`).join("")}</div>
      <button type="button" class="btn mini" data-pb="todas" data-arg="${pi}">${ic("copiar")} Usar este fondo y estilo en todas</button>
    </details>`;
  }
  function paginasPanel(r, exf) {
    const ps = paginasDe(r, exf), puestas = new Set(ps.flatMap(p => p.f)), sueltas = (r.fotos || []).filter(f => !exf.has(f.r) && !puestas.has(f.r));
    const k = ED.sel?.r === r.id ? ED.sel.k ?? null : null;
    const foto = (ruta, j, pi, p) => `<div class="pb-ft"><img data-alb-ruta="${esc(ruta)}" alt="">
        <div class="pb-ft-acc">
          <button type="button" data-pb="izq" data-arg="${pi}|${j}" ${j ? "" : "disabled"} aria-label="Mover antes">${ic("izquierda")}</button>
          <button type="button" data-pb="der" data-arg="${pi}|${j}" ${j < p.f.length - 1 ? "" : "disabled"} aria-label="Mover después">${ic("derecha")}</button>
          <button type="button" data-pb="arr" data-arg="${pi}|${j}" ${pi ? "" : "disabled"} aria-label="Pasar a la página anterior">${ic("arriba")}</button>
          <button type="button" data-pb="aba" data-arg="${pi}|${j}" aria-label="Pasar a la página siguiente">${ic("abajo")}</button>
          <button type="button" data-ed-enc="${esc(ruta)}" aria-label="Recortar y ajustar">${ic("editar")}</button>
          <button type="button" data-pb="fuera" data-arg="${pi}|${j}" aria-label="Quitar de la página">${ic("cerrar")}</button>
        </div></div>`;
    return `<p class="alb-sub">${r.post ? "Páginas de esta publicación" : "Páginas de este recuerdo"}</p>
      <p class="suave pb-ayuda">Elige el diseño de cada página, qué fotos lleva y de qué tamaño. Con las flechas mueves una foto dentro de la página o a otra; con el lápiz la recortas.</p>
      ${(ED.hist || []).some(h => h.id === r.id) ? `<button type="button" class="btn mini pb-deshacer" data-pb="deshacer">${ic("deshacer")} Deshacer</button>` : ""}
      <div class="pb">${ps.map((p, pi) => { const cupo = cupoDe(p.ly), sobran = p.f.length > cupo;
        return `<section class="pb-pag${k === pi ? " sel" : ""}">
          <header><b>Página ${pi + 1}</b><small>${p.f.length} de ${cupo} ${cupo === 1 ? "foto" : "fotos"}</small>
            <span class="pb-pag-acc"><button type="button" data-pb="psube" data-arg="${pi}" ${pi ? "" : "disabled"} aria-label="Subir esta página">${ic("arriba")}</button><button type="button" data-pb="pbaja" data-arg="${pi}" ${pi < ps.length - 1 ? "" : "disabled"} aria-label="Bajar esta página">${ic("abajo")}</button><button type="button" data-pb="pquita" data-arg="${pi}" aria-label="Quitar esta página (sus fotos quedan sueltas)">${ic("borrar")}</button></span></header>
          <div class="pb-dis" role="radiogroup" aria-label="Diseño de la página ${pi + 1}">${DIS_PAG.map(([ly, n]) => `<button type="button" role="radio" aria-checked="${p.ly === ly}" data-pb="ly" data-arg="${pi}|${ly}" title="${n}" aria-label="${n}">${mini(ly)}</button>`).join("")}</div>
          <div class="pb-fts">${p.f.map((ruta, j) => foto(ruta, j, pi, p)).join("")}
            ${p.f.length < cupo ? `<button type="button" class="pb-mas" data-pb="mas" data-arg="${pi}">${ic("mas")}<span>Agregar foto</span></button>` : ""}</div>
          ${sobran ? `<p class="pb-aviso">Este diseño lleva ${cupo}: las demás no salen. Cambia a uno con más fotos o pásalas a otra página.</p>` : ""}
          ${extrasPanel(p, pi)}
          ${p.f.length ? `<label class="pb-tam"><span>Tamaño de las fotos</span><input type="range" min="60" max="100" step="5" value="${p.t}" data-pb-tam="${pi}"><output>${p.t} %</output></label>` : ""}
        </section>`; }).join("")}</div>
      <button type="button" class="btn mini" data-pb="pnueva">${ic("mas")} Página nueva</button>
      ${sueltas.length ? `<p class="alb-sub">Fotos sin página · tócala para ponerla en la página ${k != null && k < ps.length ? k + 1 : ps.length}</p>
        <div class="pb-sueltas">${sueltas.map(f => `<button type="button" data-pb="poner" data-arg="${esc(f.r)}" aria-label="Poner esta foto en una página"><img data-alb-ruta="${esc(f.r)}" alt=""></button>`).join("")}</div>` : ""}
      ${r.pg?.length ? `<button type="button" class="btn mini pb-auto" data-pb="auto">${ic("repetir")} Que el álbum las arme solo</button>` : ""}
      <input type="file" accept="image/*" multiple hidden data-pb-archivo>
      ${(r.fotos || []).some(f => exf.has(f.r)) ? `<p class="alb-sub">Fotos fuera del álbum</p><div class="alb-item-fotos">${r.fotos.filter(f => exf.has(f.r)).map(f => `<button class="alb-ft fuera" data-ed-foto="${esc(f.r)}" aria-pressed="false" aria-label="Volver a meter esta foto"><img data-alb-ruta="${esc(f.r)}" alt="">${ic("ojoNo")}</button>`).join("")}</div>` : ""}`;
  }
  /** Cambia las páginas del recuerdo seleccionado y guarda. */
  function cambiarPaginas(r, fn, extra = {}) {
    const exf = new Set(cfg(ED.alc).exf || []), ps = paginasDe(r, exf).map(p => ({ ...p, f: [...p.f] }));
    fn(ps);
    // Las páginas vacías salen (menos la que se acaba de crear, para llenarla)
    const limpio = ps.filter((p, i) => p.f.length || i === ps.length - 1 || ps.length === 1).map(p => ({ ly: p.ly, f: p.f, ...(p.t && p.t < 100 ? { t: p.t } : {}), ...extrasPag(p) }));
    // Deshacer: se guarda cómo estaban las páginas antes de este cambio
    ED.hist = [...(ED.hist || []), { id: r.id, pg: r.pg?.length ? JSON.parse(JSON.stringify(r.pg)) : "" }].slice(-30);
    ponerFuente(r.id, { ...extra, pg: limpio });
  }
  function panelEditor() {
    const alc = ED.alc, c = cfg(alc), s = ED.sel, cd = (k, ph = "", max = 120) => `<input data-ed-cfg="${k}" maxlength="${max}" value="${esc(c[k] || "")}" placeholder="${esc(ph)}">`;
    const dis = c.d || (alc.startsWith("v:") ? "EXPEDICION" : "ANTIGUO");
    const pie = `<p class="suave alb-ed-pie">Los cambios se guardan solos y la página se actualiza.</p>`;
    if (!s) return `<div class="alb-ed-vacio">${ic("editar", "i grande")}<h3>Toca una página</h3><p class="suave">Verás todas las páginas de tu álbum. Toca una para cambiar su título, la ubicación, el texto, cómo van las fotos o su diseño.</p></div>`;
    const cab = t => `<p class="alb-ed-pag">Página ${s.i + 1}</p><h3>${t}</h3>`;
    if (s.tipo === "portada" || s.tipo === "apertura") {
      const fotos = delAlcance(alc).flatMap(r => r.fotos || []).slice(0, 30);
      return cab(s.tipo === "portada" ? "Portada" : "Apertura") + `<div class="form">
        ${campo("Título", cd("ti", nombreAlc(alc), 80))}${campo("Subtítulo", cd("su", esAnio(alc) ? alc : "", 60))}${campo("La frase", cd("fr", "El año en que…"))}</div>
        ${fotos.length ? `<p class="alb-sub">Foto de portada</p><div class="alb-tapas"><button class="alb-tapa${!c.tapa ? " sel" : ""}" data-ed-tapa="" aria-pressed="${!c.tapa}">${ic("cumbre")}<span>Montaña</span></button>${fotos.map(f => `<button class="alb-tapa${c.tapa === f.r ? " sel" : ""}" data-ed-tapa="${esc(f.r)}" aria-pressed="${c.tapa === f.r}" aria-label="Usar esta foto en la portada"><img data-alb-ruta="${esc(f.r)}" alt=""></button>`).join("")}</div>` : ""}` + pie;
    }
    if (s.tipo === "carta" || s.tipo === "blanca") return cab(s.tipo === "carta" ? "Carta de cierre" : "Página para escribir a mano") + `<div class="form">
      ${campo("Carta de cierre", `<textarea data-ed-cfg="ca" rows="7" maxlength="1500" placeholder="Querido Tomás: este año subiste más alto de lo que creías…">${esc(c.ca || "")}</textarea>`)}${campo("Firma", cd("fi", "Papá y mamá", 60))}${campo("Texto de la página a mano", cd("mano", "Para escribir a mano", 60))}</div>` + pie;
    if (s.tipo === "contra") return cab("Contraportada") + `<div class="form">${campo("Lema", cd("lema", "Tu vida es la montaña. Cada día es un paso."))}</div>` + pie;
    if (s.tipo === "viaje") return cab("Apertura de viaje") + `<div class="form">${campo("Encabezado de cada viaje", cd("exp", "Expedición", 40))}${campo("Encabezado del resumen", cd("res", "Resumen", 40))}${campo("Título del resumen", cd("lug", esAnio(alc) ? `${alc} en lugares` : nombreAlc(alc), 80))}</div>
      <p class="suave" style="font-size:13px">El nombre del viaje y sus lugares salen de tus recuerdos: cámbialos tocando sus páginas.</p>` + pie;
    if (s.r.startsWith("post:")) {
      const x = postsDe(alc).find(p => "post:" + p.id === s.r), tx = (c.txt || {})[s.r] || {};
      const fp = fuente(s.r);
      return cab("Publicación") + `<div class="form">${campo("Título", `<input data-ed-post="t" maxlength="120" value="${esc(tx.t ?? x?.metaTitulo ?? "")}">`)}${campo("Texto", `<textarea data-ed-post="n" rows="5" maxlength="600">${esc(tx.n ?? x?.texto ?? "")}</textarea>`)}</div>
        <p class="suave" style="font-size:13px">Solo cambia en este álbum; tu publicación queda igual.</p>
        ${fp ? paginasPanel(fp, new Set(c.exf || [])) : ""}
        <div class="alb-ed-acc"><button class="btn mini" data-ed-quitar="${esc(s.r)}">${ic("ojoNo")} Sacar del álbum</button></div>` + pie;
    }
    const r = recuerdos().find(x => x.id === s.r);
    if (!r) return cab("Aporte") + `<p class="suave">Esta página es un aporte del álbum compartido: sus textos los cambia quien lo subió.</p><button class="btn mini" data-ed-quitar="${esc(s.r)}">${ic("ojoNo")} Sacar del álbum</button>`;
    const exf = new Set(c.exf || []), lugares = [...new Set(recuerdos().map(x => x.l).filter(Boolean))];
    return cab(esc(r.t || OCASIONES.find(o => o[0] === r.o)?.[1] || "Recuerdo")) + `<div class="form">
      ${campo("Título", `<input data-ed-r="t" maxlength="120" value="${esc(r.t || "")}" placeholder="Qué pasó">`)}
      <div class="form-2">${campo("Ubicación", `<input data-ed-r="l" list="albEdLug" maxlength="120" value="${esc(r.l || "")}" placeholder="Barichara, Santander">`)}${campo("Fecha", `<input type="date" data-ed-r="f" value="${esc(r.f || "")}">`)}</div>
      <datalist id="albEdLug">${lugares.map(x => `<option value="${esc(x)}">`).join("")}</datalist>
      ${campo("Texto", `<textarea data-ed-r="n" rows="4" maxlength="1500" placeholder="Lo que quieres recordar">${esc(r.n || "")}</textarea>`)}
      ${r.pg?.length ? "" : campo("Cómo van las fotos", `<select data-ed-r="ly">${LAYOUTS.map(([k, n]) => `<option value="${k}" ${(r.ly || "AUTO") === k ? "selected" : ""}>${n}</option>`).join("")}</select>`)}</div>
      ${paginasPanel(r, exf)}
      <p class="alb-sub">Diseño de estas páginas</p>
      <div class="alb-ed-dis" role="radiogroup" aria-label="Diseño de estas páginas"><button role="radio" aria-checked="${!r.dz}" class="alb-ed-d" data-ed-dz="">Igual que el álbum</button>${DISENOS.map(([k, n]) => `<button role="radio" aria-checked="${r.dz === k}" class="alb-ed-d alb-dis-${k}" data-ed-dz="${k}"><i aria-hidden="true"></i>${n}</button>`).join("")}</div>
      <div class="alb-ed-acc"><button class="btn mini" data-ed-quitar="${esc(r.id)}">${ic("ojoNo")} Sacar del álbum</button><button class="btn mini" data-ed-todo="${esc(r.id)}">${ic("editar")} Más (personas, fotos, enlace)</button></div>` + pie;
  }
  async function pintarEditor(conservar = true) {
    const v = document.getElementById("albEd"); if (!v) return;
    const f = v.querySelector("iframe"), y = conservar ? f.contentWindow?.scrollY || 0 : 0, alc = ED.alc, c = cfg(alc);
    v.querySelector(".alb-ed-lado").innerHTML = panelEditor();
    v.querySelector(".alb-ed-dis-global").value = c.d || (alc.startsWith("v:") ? "EXPEDICION" : "ANTIGUO");
    v.querySelectorAll("[data-ed-fo]").forEach(b => b.setAttribute("aria-checked", String((c.fo || "CUADRADO") === b.dataset.edFo)));
    const d = await datosAlbum(alc), doc = AlbumSR.documento(d, "editor");
    v.querySelector(".alb-ed-cuenta").textContent = `${AlbumSR.paginas(d).length} páginas`;
    f.onload = () => { try { f.contentWindow.scrollTo(0, y); if (ED.sel) f.contentWindow.elegirPagina?.(ED.sel.i); f.contentWindow.scrollTo(0, y); } catch {} };
    f.srcdoc = doc;
  }
  let edTimer = 0; const edLuego = () => { clearTimeout(edTimer); edTimer = setTimeout(() => pintarEditor(), 250); };
  ACC.albEditor = (_, alc) => {
    ED.alc = alc; ED.sel = null;
    document.getElementById("albEd")?.remove();
    const v = document.createElement("dialog"); v.id = "albEd"; v.className = "alb-ed";
    v.innerHTML = `<header class="alb-ed-cab"><button class="rb" data-ed-cerrar aria-label="Cerrar">${ic("cerrar")}</button><div class="alb-ed-tit"><b>${esc(nombreAlc(alc))}</b><span class="alb-ed-cuenta"></span></div>
        <div class="alb-ed-herr"><div class="alb-ed-seg" role="radiogroup" aria-label="Formato">${FORMATOS.map(([k, n]) => `<button role="radio" data-ed-fo="${k}">${n}</button>`).join("")}</div>
        <label class="alb-ed-sel"><span>Diseño del álbum</span><select class="alb-ed-dis-global">${DISENOS.map(([k, n]) => `<option value="${k}">${n}</option>`).join("")}</select></label>
        <button class="btn mini" data-ed-revista>${ic("ojo")} Hojear como revista</button></div></header>
      <div class="alb-ed-cuerpo"><iframe title="Todas las páginas del álbum"></iframe><aside class="alb-ed-lado" aria-live="polite"></aside></div>`;
    document.body.append(v); v.showModal();
    v.addEventListener("close", () => { v.remove(); window.removeEventListener("message", oir); pintarDetalle(); });
    const oir = e => { if (e.data?.alb !== "pagina" || e.source !== v.querySelector("iframe").contentWindow) return; ED.sel = e.data; v.querySelector(".alb-ed-lado").innerHTML = panelEditor(); v.querySelector(".alb-ed-lado").scrollTop = 0; v.classList.add("con-sel"); };
    window.addEventListener("message", oir);
    v.addEventListener("click", e => {
      const t = e.target.closest("button"); if (!t) return;
      const s = ED.sel;
      if (t.hasAttribute("data-ed-cerrar")) v.close();
      else if (t.hasAttribute("data-ed-revista")) ACC.albRevista(null, alc);
      else if (t.dataset.edFo) { guardarCfg(alc, { fo: t.dataset.edFo }); pintarEditor(false); }
      else if (t.dataset.edTapa != null) { guardarCfg(alc, { tapa: t.dataset.edTapa }); pintarEditor(); }
      else if (t.dataset.edDz != null && s) { ponerRecuerdo(s.r, { dz: t.dataset.edDz }); pintarEditor(); }
      else if (t.dataset.edFoto) { guardarCfg(alc, { exf: alternar(cfg(alc).exf || [], t.dataset.edFoto) }); pintarEditor(); }
      else if (t.dataset.edEnc && s) { const r = fuente(s.r), i = (r?.fotos || []).findIndex(f => f.r === t.dataset.edEnc); if (i >= 0) encuadre(r.fotos[i], x => { const fotos = r.fotos.slice(); fotos[i] = x; ponerFuente(r.id, { fotos }); toast("Foto editada"); pintarEditor(); }); }
      else if (t.dataset.pb && s) {
        const r = fuente(s.r); if (!r) return;
        const [a1, a2] = String(t.dataset.arg || "").split("|"), pi = Number(a1), j = Number(a2), op = t.dataset.pb;
        if (op === "mas") { ED.pagMas = pi; v.querySelector("[data-pb-archivo]")?.click(); return; }
        if (op === "auto") { ED.hist = [...(ED.hist || []), { id: r.id, pg: r.pg?.length ? JSON.parse(JSON.stringify(r.pg)) : "" }].slice(-30); ponerFuente(r.id, { pg: "" }); pintarEditor(); return; }
        if (op === "deshacer") {
          const i = (ED.hist || []).map(h => h.id).lastIndexOf(r.id); if (i < 0) return;
          const [h] = ED.hist.splice(i, 1); ponerFuente(r.id, { pg: h.pg }); toast("Cambio deshecho"); pintarEditor(); return;
        }
        if (["fo", "es", "ad", "todas"].includes(op)) ED.pbAbierto = pi;
        cambiarPaginas(r, ps => {
          const p = ps[pi];
          if (op === "ly") p.ly = a2;
          else if (op === "izq" && j > 0) [p.f[j - 1], p.f[j]] = [p.f[j], p.f[j - 1]];
          else if (op === "der" && j < p.f.length - 1) [p.f[j + 1], p.f[j]] = [p.f[j], p.f[j + 1]];
          else if (op === "arr" && pi > 0) { const [x] = p.f.splice(j, 1); ps[pi - 1].f.push(x); }
          else if (op === "aba") { const [x] = p.f.splice(j, 1); if (!ps[pi + 1]) ps.push({ ly: "UNA", f: [], t: 100 }); ps[pi + 1].f.unshift(x); if (ps[pi + 1].f.length > cupoDe(ps[pi + 1].ly)) ps[pi + 1].ly = ["UNA", "DOS", "TRES", "CUATRO", "SEIS", "SEIS"][Math.min(5, ps[pi + 1].f.length - 1)]; }
          else if (op === "fuera") p.f.splice(j, 1);
          else if (op === "psube" && pi > 0) [ps[pi - 1], ps[pi]] = [ps[pi], ps[pi - 1]];
          else if (op === "pbaja" && pi < ps.length - 1) [ps[pi + 1], ps[pi]] = [ps[pi], ps[pi + 1]];
          else if (op === "pquita") ps.splice(pi, 1);
          else if (op === "pnueva") ps.push({ ly: "UNA", f: [], t: 100 });
          else if (op === "fo" || op === "es" || op === "ad") { if (a2) p[op] = a2; else delete p[op]; }
          else if (op === "todas") ps.forEach(q => { ["fo", "es", "in"].forEach(k => { if (p[k]) q[k] = p[k]; else delete q[k]; }); });
          else if (op === "poner") {
            const destino = s.k != null && s.k < ps.length ? s.k : ps.length - 1, q = ps[destino] || (ps[0] = { ly: "UNA", f: [], t: 100 });
            q.f.push(t.dataset.arg); if (q.f.length > cupoDe(q.ly)) q.ly = ["UNA", "DOS", "TRES", "CUATRO", "SEIS", "SEIS"][Math.min(5, q.f.length - 1)];
          }
        });
        v.querySelector(".alb-ed-lado").innerHTML = panelEditor(); hidratar(v.querySelector(".alb-ed-lado")); edLuego();
      }
      else if (t.dataset.edQuitar) { const id = t.dataset.edQuitar; guardarCfg(alc, { ex: alternar(cfg(alc).ex || [], id) }); ED.sel = null; v.classList.remove("con-sel"); toast("Lo sacaste del álbum", { accion: "Deshacer", alHacer: () => { guardarCfg(alc, { ex: (cfg(alc).ex || []).filter(x => x !== id) }); pintarEditor(); } }); pintarEditor(); }
      else if (t.dataset.edTodo) { const r = recuerdos().find(x => x.id === t.dataset.edTodo); if (r) { dialogoRecuerdo(r); const mo = new MutationObserver(() => { if (!document.querySelector("dialog.dlg-alb:not(.alb-ed)")) { mo.disconnect(); pintarEditor(); } }); setTimeout(() => mo.observe(document.body, { childList: true }), 50); } }
    });
    v.addEventListener("input", e => { const t = e.target; if (t.dataset.pbTam != null) { const o = t.parentElement.querySelector("output"); if (o) o.textContent = t.value + " %"; } });
    v.addEventListener("change", e => {
      const t = e.target, s = ED.sel;
      if (t.classList.contains("alb-ed-dis-global")) { guardarCfg(alc, { d: t.value }); pintarEditor(); return; }
      if ((t.dataset.pbIn != null || t.dataset.pbTx != null) && s) {
        const r = fuente(s.r); if (!r) return; const pi = Number(t.dataset.pbIn ?? t.dataset.pbTx); ED.pbAbierto = pi;
        cambiarPaginas(r, ps => { const p = ps[pi]; if (!p) return; if (t.dataset.pbIn != null) { if (t.checked) p.in = 1; else delete p.in; } else { const v = t.value.trim().slice(0, 160); if (v) p.tx = v; else delete p.tx; } });
        v.querySelector(".alb-ed-lado").innerHTML = panelEditor(); hidratar(v.querySelector(".alb-ed-lado")); edLuego(); return;
      }
      if (t.dataset.pbTam != null && s) { const r = fuente(s.r); if (r) { cambiarPaginas(r, ps => { ps[Number(t.dataset.pbTam)].t = Number(t.value); }); edLuego(); } return; }
      if (t.hasAttribute("data-pb-archivo") && s) {
        const r = fuente(s.r), archivos = [...(t.files || [])]; t.value = ""; if (!r || !archivos.length) return;
        toast(archivos.length > 1 ? `Subiendo ${archivos.length} fotos…` : "Subiendo la foto…");
        (async () => {
          const nuevas = [];
          for (const a of archivos) { try { nuevas.push(await subirFoto(a)); } catch { toast("No se pudo leer una de las fotos"); } }
          if (!nuevas.length) return;
          // Las fotos nuevas y su página van en un solo guardado
          const actual = fuente(r.id) || r, fotos = [...(actual.fotos || []), ...nuevas], pi = ED.pagMas ?? 0;
          cambiarPaginas({ ...actual, fotos }, ps => { const q = ps[pi] || ps[ps.length - 1]; nuevas.forEach(n => q.f.push(n.r)); if (q.f.length > cupoDe(q.ly)) q.ly = ["UNA", "DOS", "TRES", "CUATRO", "SEIS", "SEIS"][Math.min(5, q.f.length - 1)]; }, { fotos });
          toast(nuevas.length > 1 ? "Fotos agregadas" : "Foto agregada"); pintarEditor();
        })();
        return;
      }
      if (t.dataset.edCfg) { guardarCfg(alc, { [t.dataset.edCfg]: t.value.trim() }); edLuego(); }
      else if (t.dataset.edR && s) { const k = t.dataset.edR, val = t.value.trim(); if (k === "f" && !/^\d{4}-\d\d-\d\d$/.test(val)) return; ponerRecuerdo(s.r, { [k]: val }); edLuego(); }
      else if (t.dataset.edPost && s) { const txt = { ...(cfg(alc).txt || {}) }, x = postsDe(alc).find(p => "post:" + p.id === s.r); txt[s.r] = { t: (txt[s.r]?.t ?? x?.metaTitulo ?? ""), n: (txt[s.r]?.n ?? x?.texto ?? ""), [t.dataset.edPost]: t.value.trim() }; guardarCfg(alc, { txt }); edLuego(); }
    });
    pintarEditor(false);
  };

  /* ---------- Precio del álbum impreso (la tabla la llena la moderación con la cotización de la imprenta) ---------- */
  let PRECIOS = null;
  async function cargarPrecios() {
    if (PRECIOS || !Store.nube) return PRECIOS;
    const { data, error } = await Store.nube.sb.from("precios_album").select("*");
    PRECIOS = error ? [] : (data || []); return PRECIOS;
  }
  /** Total estimado con el descuento por copias, o null si aún no hay precio */
  function precioAlbum(edicion, formato, paginas, copias) {
    const x = (PRECIOS || []).find(p => p.edicion === edicion && p.formato === formato);
    if (!x || !x.precio_base) return null;
    const una = x.precio_base + Math.max(0, paginas - x.paginas_base) * (x.precio_pagina || 0);
    const desc = copias >= 3 ? 0.15 : copias === 2 ? 0.10 : 0;
    return { total: Math.round(una + una * (copias - 1) * (1 - desc) + (x.envio || 0)), una, envio: x.envio || 0 };
  }
  const pesos = n => "$" + Number(n).toLocaleString("es-CO");

  /* ---------- Pedir el álbum impreso ---------- */
  async function cargarPedidos() {
    estado.albArmar = { ...(estado.albArmar || {}), pedidos: [] };
    let { data, error } = await Store.nube.sb.from("pedidos_album").select("titulo,edicion,copias,estado,creado,precio,pago_url").eq("user_id", Store.nube.dueno).order("creado", { ascending: false }).limit(20);
    if (error) ({ data } = await Store.nube.sb.from("pedidos_album").select("titulo,edicion,copias,estado,creado").eq("user_id", Store.nube.dueno).order("creado", { ascending: false }).limit(20));
    estado.albArmar.pedidos = data || []; if (String(estado.sel || "").startsWith("album:") && data?.length) pintarDetalle();
  }
  ACC.albPedir = async (_, alc) => {
    const u = estado.albUltimo?.alc === alc ? estado.albUltimo : null;
    if (u && u.fotos < MIN_FOTOS) { toast(`Agrega al menos ${MIN_FOTOS} fotos para pedirlo impreso`); return; }
    if (!Store.nube) { toast("Para pedir el álbum impreso entra con tu cuenta"); return; }
    document.getElementById("dlgPedido")?.remove();
    const p = perfil(), d = document.createElement("dialog"); d.id = "dlgPedido"; d.className = "dlg-inf dlg-alb";
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>Pedir mi álbum impreso</h3>
      <p class="suave">${u ? `${u.paginas} páginas · ${u.formato === "VERTICAL" ? "21 × 28" : "21 × 21"} cm. ` : ""}Te escribiremos por WhatsApp para confirmar el precio, el pago y el envío. <b>Hoy no se cobra nada.</b></p>
      <div class="alb-ediciones" role="radiogroup" aria-label="Edición">${EDICIONES.map(([k, n, s], i) => `<label class="alb-ed"><input type="radio" name="edicion" value="${k}" ${i === 1 ? "checked" : ""}><span><b>${n}</b><small>${s}</small></span></label>`).join("")}</div>
      <div class="form-2">${campo("Papel", `<select name="papel"></select>`)}${campo("Copias", `<input type="number" name="copias" min="1" max="20" value="1" inputmode="numeric">`)}</div>
      <p class="alb-desc suave">Desde 2 copias del mismo álbum, 10 % menos por copia; desde 3, 15 % menos.</p>
      <div class="alb-precio" aria-live="polite"></div>
      <div class="form-2">${campo("Nombre", `<input name="nombre" autocomplete="name" maxlength="120" value="${esc(p.nombre || "")}" required>`)}${campo("WhatsApp", `<input name="telefono" type="tel" autocomplete="tel" inputmode="tel" maxlength="30" required>`)}</div>
      ${campo("Ciudad", `<input name="ciudad" autocomplete="address-level2" maxlength="80" required placeholder="Bucaramanga">`)}
      ${campo("Notas (opcional)", `<textarea name="notas" rows="2" maxlength="600" placeholder="Para regalo, una fecha especial…"></textarea>`)}
      <label class="check"><input type="checkbox" name="acepto" required><span>Acepto las <a href="condiciones-cumbre.html#album" target="_blank" rel="noopener">condiciones del álbum impreso</a>.</span></label>
      <p class="alb-error" role="alert"></p>
      <div class="botones"><button class="btn" value="cancelar" type="submit" formnovalidate>Cancelar</button><button class="btn lleno" value="ok" type="submit">Enviar pedido</button></div></form>`;
    const sel = d.querySelector('[name="papel"]'), papeles = () => {
      const ed = EDICIONES.find(e => e[0] === d.querySelector('[name="edicion"]:checked').value);
      sel.innerHTML = ed[3].map(k => `<option value="${k}">${PAPELES[k]}</option>`).join("");
    };
    const caja = d.querySelector(".alb-precio"), precio = () => {
      const ed = d.querySelector('[name="edicion"]:checked').value, n = Math.min(20, Math.max(1, Number(d.querySelector('[name="copias"]').value) || 1));
      const x = precioAlbum(ed, cfg(alc).fo || "CUADRADO", Math.max(2, u?.paginas || 2), n);
      caja.innerHTML = x ? `<b>${pesos(x.total)}</b><span>Precio estimado${n > 1 ? ` por ${n} copias` : ""}, IVA incluido${x.envio ? ` y envío (${pesos(x.envio)})` : ""}. Te lo confirmamos antes de cobrar.</span>` : `<b>Precio por confirmar</b><span>Te lo enviamos por WhatsApp antes de cobrar nada.</span>`;
    };
    d.addEventListener("change", e => { if (e.target.name === "edicion") papeles(); precio(); });
    d.addEventListener("input", e => { if (e.target.name === "copias") precio(); });
    papeles(); cargarPrecios().then(precio); precio();
    d.querySelector("form").addEventListener("submit", async e => {
      if (e.submitter?.value !== "ok") return;
      e.preventDefault();
      const fd = new FormData(e.target), err = d.querySelector(".alb-error"), c = cfg(alc);
      const fila = { user_id: Store.nube.dueno, titulo: (c.ti || nombreAlc(alc)).slice(0, 140), alcance: alc.slice(0, 140), diseno: c.d || (alc.startsWith("v:") ? "EXPEDICION" : "ANTIGUO"),
        formato: c.fo || "CUADRADO", edicion: fd.get("edicion"), papel: fd.get("papel"), paginas: Math.max(2, u?.paginas || 2), copias: Math.min(20, Math.max(1, Number(fd.get("copias")) || 1)),
        nombre: String(fd.get("nombre")).trim(), telefono: String(fd.get("telefono")).trim(), ciudad: String(fd.get("ciudad")).trim(), notas: String(fd.get("notas") || "").trim() || null };
      if (fila.telefono.replace(/\D/g, "").length < 7) { err.textContent = "Escribe un número de WhatsApp válido."; return; }
      const { error } = await Store.nube.sb.from("pedidos_album").insert(fila);
      if (error) { err.textContent = "No se pudo enviar el pedido. Revisa tu conexión e inténtalo otra vez."; console.warn(error); return; }
      d.close(); toast("Pedido recibido. Te escribiremos por WhatsApp."); cargarPedidos();
    });
    d.addEventListener("close", () => d.remove());
    document.body.append(d); d.showModal();
  };

  /* ---------- Álbum compartido: la familia aporta fotos con un enlace privado ---------- */
  const SITIO = "https://suroute.com/";
  const COMP = { porAlc: {}, mios: null };
  const enlaceAlbum = t => `${SITIO}?album=${t}`;
  const nombrePersona = id => COMP.gente?.[id] || "Alguien";
  /** El álbum compartido de este alcance (si existe), quién aporta y sus aportes */
  async function cargarCompartido(alc) {
    if (!Store.nube || COMP.porAlc[alc]?.cargando) return;
    COMP.porAlc[alc] = { cargando: true };
    const sb = Store.nube.sb;
    const { data: fila } = await sb.from("albumes_compartidos").select("id,nombre,token,activo").eq("dueno", Store.nube.dueno).eq("alcance", alc).maybeSingle();
    let gente = [], aportes = [];
    if (fila) {
      const [g, a] = await Promise.all([sb.rpc("aportantes_album", { p: fila.id }), sb.from("album_aportes").select("*").eq("album_id", fila.id).order("fecha")]);
      gente = g.data || []; aportes = a.data || [];
      COMP.gente = { ...(COMP.gente || {}), ...Object.fromEntries(gente.map(x => [x.user_id, x.nombre])) };
    }
    COMP.porAlc[alc] = { fila, gente, aportes };
    if (estado.sel === "album:" + alc) pintarDetalle();
  }
  /** Los aportes de la familia, como recuerdos para el editor y el motor */
  const aportesDe = alc => (COMP.porAlc[alc]?.aportes || []).map(x => ({ id: "ap:" + x.id, f: x.fecha, t: x.titulo || "", n: x.nota || "", l: x.lugar || "", fotos: x.fotos || [], autor: x.autor === Store.nube?.dueno ? "" : nombrePersona(x.autor) }));
  function compartidoHtml(alc) {
    if (!Store.nube) return hoja(`<h3 class="alb-h">Álbum compartido</h3><p class="suave">Entra con tu cuenta para invitar a tu familia a aportar fotos a este álbum.</p>`);
    const x = COMP.porAlc[alc];
    if (!x || x.cargando) return hoja(`<h3 class="alb-h">Álbum compartido</h3><p class="suave">Cargando…</p>`);
    if (!x.fila) return hoja(`<h3 class="alb-h">Álbum compartido</h3><p class="suave">Invita a la abuela, los tíos o los amigos del viaje a sumar sus fotos. Con el enlace, cada quien aporta desde su cuenta; tú decides qué entra.</p>
      <button class="btn" data-acc="albCompCrear" data-arg="${esc(alc)}">${ic("compartir")} Crear enlace para la familia</button>`);
    const f = x.fila, url = enlaceAlbum(f.token);
    return hoja(`<h3 class="alb-h">Álbum compartido</h3>
      ${f.activo ? `<p class="suave">Quien abra este enlace con su cuenta podrá aportar fotos. Solo tú ves todo y eliges qué entra.</p>
        <div class="alb-enlace"><input readonly value="${esc(url)}" aria-label="Enlace del álbum compartido" onfocus="this.select()"><button class="btn mini" data-acc="albCompCopiar" data-arg="${esc(url)}">${ic("copiar")} Copiar</button></div>
        <div class="alb-acciones-mini"><a class="btn mini" href="https://wa.me/?text=${encodeURIComponent(`Ayúdame a armar el álbum «${f.nombre}»: sube tus fotos aquí ${url}`)}" target="_blank" rel="noopener">${ic("compartir")} Enviar por WhatsApp</a>
          <button class="btn mini" data-acc="albCompActivo" data-arg="${esc(alc)}|0">${ic("candado")} Apagar el enlace</button></div>`
        : `<p class="suave">El enlace está apagado: nadie más puede aportar. Lo ya aportado sigue aquí.</p><button class="btn mini" data-acc="albCompActivo" data-arg="${esc(alc)}|1">${ic("compartir")} Encender el enlace</button>`}
      <p class="alb-sub">${x.gente.length ? `Aportan (${x.gente.length})` : "Aún nadie se ha unido"}</p>
      ${x.gente.map(g => `<div class="alb-pedido"><b>${esc(g.nombre)}</b><span>${(x.aportes.filter(a => a.autor === g.user_id).length)} aportes <button class="btn mini" data-acc="albCompQuitar" data-arg="${esc(alc)}|${esc(g.user_id)}" aria-label="Quitar a ${esc(g.nombre)}">Quitar</button></span></div>`).join("")}`);
  }
  ACC.albCompCrear = async (_, alc) => {
    const { error } = await Store.nube.sb.from("albumes_compartidos").insert({ dueno: Store.nube.dueno, alcance: alc, nombre: (cfg(alc).ti || nombreAlc(alc)).slice(0, 120) });
    if (error) { toast("No se pudo crear el enlace. ¿Ya se ejecutó la actualización del álbum compartido en Supabase?"); console.warn(error); return; }
    delete COMP.porAlc[alc]; cargarCompartido(alc);
  };
  ACC.albCompCopiar = async (_, url) => { try { await navigator.clipboard.writeText(url); toast("Enlace copiado"); } catch { toast("Selecciona el enlace y cópialo"); } };
  ACC.albCompActivo = async (_, arg) => {
    const [alc, si] = String(arg).split("|"), f = COMP.porAlc[alc]?.fila; if (!f) return;
    await Store.nube.sb.from("albumes_compartidos").update({ activo: si === "1" }).eq("id", f.id);
    delete COMP.porAlc[alc]; cargarCompartido(alc);
  };
  ACC.albCompQuitar = async (_, arg) => {
    const [alc, uid] = String(arg).split("|"), f = COMP.porAlc[alc]?.fila; if (!f) return;
    await Store.nube.sb.from("album_aportantes").delete().eq("album_id", f.id).eq("user_id", uid);
    toast("Ya no podrá aportar. Lo que aportó sigue en tu álbum hasta que lo saques."); delete COMP.porAlc[alc]; cargarCompartido(alc);
  };

  /* Quien recibe el enlace (?album=…): se une al entrar con su cuenta y llega a la pantalla para aportar */
  {
    const tk = (new URLSearchParams(location.search).get("album") || "").replace(/[^a-f0-9]/gi, "").slice(0, 80);
    if (tk) { try { localStorage.setItem("suroute-album", tk); } catch { /* sin almacenamiento */ } const q = new URLSearchParams(location.search); q.delete("album"); history.replaceState(null, "", location.pathname + (q.toString() ? "?" + q : "") + location.hash); }
    const vigilar = setInterval(async () => {
      if (document.getElementById("pantallaApp")?.hidden !== false) return;
      let pend = null; try { pend = localStorage.getItem("suroute-album"); } catch { /* sin almacenamiento */ }
      if (!pend) { clearInterval(vigilar); return; }
      if (!Store.nube) { clearInterval(vigilar); toast("Para aportar fotos al álbum, entra con tu cuenta de SuRoute y vuelve a abrir el enlace."); return; }
      clearInterval(vigilar);
      const { data, error } = await Store.nube.sb.rpc("unirse_album", { p_token: pend });
      try { localStorage.removeItem("suroute-album"); } catch { /* sin almacenamiento */ }
      if (error || !data) { toast(error?.message?.includes("activo") ? "Este enlace del álbum ya no está activo" : "No se pudo abrir el álbum compartido"); return; }
      COMP.mios = null;
      if (data.mio) { toast("Este es tu propio álbum compartido"); return; }
      ir("ruta", "aportar:" + data.id);
    }, 800);
  }
  async function cargarMios() {
    if (!Store.nube) { COMP.mios = []; return; }
    COMP.mios = "cargando";
    const { data } = await Store.nube.sb.rpc("mis_albumes_compartidos");
    COMP.mios = data || [];
    if (["albumes"].includes(estado.sel) || String(estado.sel || "").startsWith("aportar:")) pintarDetalle();
  }
  const COMPA = {};
  async function cargarAportes(id) {
    COMPA[id] = { cargando: true };
    const { data } = await Store.nube.sb.from("album_aportes").select("*").eq("album_id", id).eq("autor", Store.nube.dueno).order("fecha");
    COMPA[id] = { aportes: data || [] };
    if (estado.sel === "aportar:" + id) pintarDetalle();
  }
  DET["ruta.aportar"] = id => {
    if (!Store.nube) return cabAlb(av(ic("compartir"), "var(--burdeos)"), "Álbum compartido", "") + cuerpo(hoja(`<p class="suave">Entra con tu cuenta para aportar fotos.</p>`), "max-width:720px");
    if (COMP.mios == null) cargarMios();
    if (!COMPA[id]) cargarAportes(id);
    const alb = Array.isArray(COMP.mios) ? COMP.mios.find(x => x.id === id) : null, mis = COMPA[id]?.aportes;
    return cabAlb(av(ic("compartir"), "var(--burdeos)"), alb ? alb.nombre : "Álbum compartido", alb ? `El álbum de ${alb.dueno}` : "Cargando…") + cuerpo(
      `<div class="migas"><button data-sel="albumes">Mis álbumes</button> › <span>${esc(alb?.nombre || "Álbum compartido")}</span></div>` +
      (alb && !alb.activo ? hoja(`<p class="suave">${esc(alb.dueno)} apagó el enlace de este álbum: ya no se pueden sumar fotos.</p>`) :
      hoja(`<h3 class="alb-h">Tus aportes</h3><p class="suave" style="margin:-6px 0 10px">Lo que subas aquí lo ven solo tú y ${esc(alb?.dueno || "quien creó el álbum")}, que decide qué entra en el álbum.</p>
        ${!mis ? `<p class="suave">Cargando…</p>` : mis.length ? `<div class="alb-cont">${mis.map(x => `<div class="alb-item"><div class="alb-item-cab"><span><b>${esc(x.titulo || "Recuerdo")}</b><small> ${esc(deIso(x.fecha).toLocaleDateString("es", { day: "numeric", month: "short", year: "numeric" }))}${x.lugar ? " · " + esc(x.lugar) : ""}</small></span>
          <button class="btn mini" data-acc="albAporteBorrar" data-arg="${esc(id)}|${esc(x.id)}">${ic("borrar")} Quitar</button></div>
          <div class="alb-item-fotos">${(x.fotos || []).map(f => `<span class="alb-ft"><img data-alb-ruta="${esc(f.r)}" alt=""></span>`).join("")}</div></div>`).join("")}</div>` : `<p class="vacio-mini">Aún no has aportado. Sube las fotos que tengas de esos momentos.</p>`}
        <div class="alb-acciones-mini"><button class="btn lleno" data-acc="albAportar" data-arg="${esc(id)}">${ic("mas")} Aportar un recuerdo</button></div>`)) +
      `<p class="suave" style="font-size:13px;margin:12px 4px">Puedes salir de este álbum cuando quieras: <button class="enlace" data-acc="albSalir" data-arg="${esc(id)}">dejar de aportar</button>.</p>`, "max-width:720px");
  };
  ACC.albAportar = (_, id) => {
    document.getElementById("dlgAporte")?.remove();
    const d = document.createElement("dialog"); d.id = "dlgAporte"; d.className = "dlg-inf dlg-alb"; const fotos = [];
    d.innerHTML = `<form method="dialog" class="alb-form"><h3>Aportar un recuerdo</h3>
      ${campo("¿Qué pasó?", `<input name="t" maxlength="120" placeholder="Su primer cumpleaños">`)}
      <div class="form-2">${campo("Fecha", `<input type="date" name="f" value="${iso(hoyFecha())}" required>`)}${campo("Lugar", `<input name="l" maxlength="60" placeholder="Barichara">`)}</div>
      ${campo("Nota", `<textarea name="n" rows="2" maxlength="600" placeholder="Lo que quieres que recuerde"></textarea>`)}
      <div class="alb-fotos"></div>
      <div class="alb-subir-fila"><label class="btn alb-subir">${ic("foto")} Elegir fotos<input type="file" accept="image/*" multiple hidden></label></div>
      <p class="alb-error" role="alert"></p>
      <div class="botones"><button class="btn" value="cancelar" type="submit" formnovalidate>Cancelar</button><button class="btn lleno" value="ok" type="submit">Enviar</button></div></form>`;
    const caja = d.querySelector(".alb-fotos"), err = d.querySelector(".alb-error");
    const pintar = () => { caja.innerHTML = fotos.map(f => `<div class="alb-mini"><img data-alb-ruta="${esc(f.r)}" alt=""></div>`).join(""); hidratar(caja); };
    d.querySelector("input[type=file]").addEventListener("change", async e => {
      const fs = [...e.target.files]; e.target.value = ""; const b = e.target.closest(".alb-subir"); b.classList.add("cargando"); err.textContent = "";
      for (const f of fs.slice(0, 20 - fotos.length)) {
        try {
          const { blob, w, h } = await prepararFoto(f), ruta = `compartido/${id}/${Store.nube.dueno}/alb-${nuevoId()}.jpg`;
          const up = await Store.nube.sb.storage.from("album").upload(ruta, blob, { contentType: "image/jpeg" });
          if (up.error) throw up.error;
          URLS.set(ruta, URL.createObjectURL(blob)); fotos.push({ r: ruta, w, h }); pintar();
        } catch (x) { console.warn(x); err.textContent = `«${f.name}» no se pudo subir.`; }
      }
      b.classList.remove("cargando");
    });
    d.querySelector("form").addEventListener("submit", async e => {
      if (e.submitter?.value !== "ok") return;
      e.preventDefault();
      const fd = new FormData(e.target);
      if (!fotos.length) { err.textContent = "Elige al menos una foto."; return; }
      const { error } = await Store.nube.sb.from("album_aportes").insert({ album_id: id, autor: Store.nube.dueno, fecha: fd.get("f"), titulo: String(fd.get("t") || "").trim() || null, lugar: String(fd.get("l") || "").trim() || null, nota: String(fd.get("n") || "").trim() || null, fotos });
      if (error) { err.textContent = "No se pudo enviar. Revisa tu conexión e inténtalo otra vez."; console.warn(error); return; }
      d.close(); toast("¡Gracias! Tu aporte llegó al álbum."); cargarAportes(id);
    });
    d.addEventListener("close", () => { if (d.returnValue !== "ok") fotos.forEach(f => Store.nube.sb.storage.from("album").remove([f.r])); d.remove(); });
    document.body.append(d); d.showModal();
  };
  ACC.albAporteBorrar = async (_, arg) => {
    const [id, ap] = String(arg).split("|"), x = COMPA[id]?.aportes?.find(a => a.id === ap); if (!x) return;
    await Store.nube.sb.from("album_aportes").delete().eq("id", ap);
    if (x.fotos?.length) Store.nube.sb.storage.from("album").remove(x.fotos.map(f => f.r));
    toast("Quitaste tu aporte"); cargarAportes(id);
  };
  ACC.albSalir = async (_, id) => {
    await Store.nube.sb.from("album_aportantes").delete().eq("album_id", id).eq("user_id", Store.nube.dueno);
    COMP.mios = null; toast("Saliste del álbum compartido"); ir("ruta", "albumes");
  };
  /* Pegar (Ctrl+V) o arrastrar fotos sobre el Álbum: se abre «Importar varias fotos» con ellas, que propone la fecha de cada una */
  const traer = (e, lista) => {
    const fs = [...(lista || [])].filter(f => f.type.startsWith("image/")), sel = String(estado.sel || "");
    if (!fs.length || document.querySelector("dialog[open],.cu") || e.target.closest?.("input,textarea,[contenteditable]") || estado.sec !== "ruta" || !(sel === "albumes" || sel.startsWith("album:"))) return;
    e.preventDefault(); dialogoImportar(fs, sel.startsWith("album:") ? sel.slice(6) : "");
  };
  addEventListener("paste", e => traer(e, e.clipboardData?.files));
  addEventListener("dragover", e => { if (estado.sec === "ruta" && /^album/.test(String(estado.sel || "")) && [...(e.dataTransfer?.types || [])].includes("Files")) e.preventDefault(); });
  addEventListener("drop", e => traer(e, e.dataTransfer?.files));
  window.Album = { ponerRecuerdo, guardarCfg, recuerdos, datosAlbum, urlsDe, subirFoto, cfg, fotosPost };
})();
