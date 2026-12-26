/* =====================================================================================
 * Mi cuaderno: el día a día, el mes, el año y el Álbum como un cuaderno que se hojea página por página.
 * Un solo motor para la web (web/js/87-cuaderno.js), Android (ui/cuaderno) y el iPhone (MiCuadernoVista).
 * No guarda nada: muestra lo que ya está en SuRoute y avisa a quien lo abrió cuando se escribe o se agrega una foto.
 *
 *   const c = CuadernoSR.abrir({ datos, idioma, noche, foto, alGuardar, alFoto, alArchivos, alCerrar });
 *   c.datos(nuevos)          vuelve a pintar sin perder la página
 * Cerrado, el cuaderno muestra al lado la Brújula de 9 cuadros: la cumbre y sus 8 campamentos (alBrujula la abre).
 * Hay un cuaderno por año: cerrado, abajo queda el estante con todos (y «+» para abrir el de un año anterior). Cada uno
 * tiene su color de tapa: tapas = "2026:azul,2025:verde", y alTapa(tapas) avisa cuando se cambia.
 * La primera sección es Mi cumbre: la frase y la foto, las metas del año que la sostienen, el ascenso y lo ya coronado. Cada
 * mes y cada día dicen a qué meta y a qué cumbre aportan (meta del mes → meta del año → cumbre).
 * El Álbum son las páginas del Álbum del año tal como se diseñaron (assets/album/album.js): album(anio) entrega sus datos. Así
 * se hojea dentro del cuaderno, con todas sus funciones. Se abre directo ahí con vista: "album" y anio.
 * Se edita en la misma página: tocar una foto la levanta y ahí se escribe su título y su nota, se cambia el día o se saca del
 * Álbum (alCambiar, alSacar); «+ nota» donde falta; y la última página espera el próximo recuerdo (alFoto, alCrear). Lo que se
 * pega o se arrastra sobre el Álbum entra en su propio día. hoja: rayas, puntos, cuadros o lisa (alHoja); nombre: el de la tapa.
 * Se escribe en todas las páginas: el balance del mes y del año (alMes, alAnio), una nota propia en las que se llenan solas y los
 * textos del Álbum (alPortada). La letra se elige para todo, para un libro o para una página. Lo propio de cada página se guarda con
 * alAjuste(clave, valor) y vuelve en ajustes. suelto: el Álbum de un viaje o de un tema, solo, sin cuaderno alrededor.
 * El Álbum tiene su propia tapa en el estante: color, título, subtítulo y foto (alPortada(anio, { ti, su, tapa })).
 * En el Álbum, «Armar mi álbum» lleva a los diseños, el PDF y el pedido impreso (alAlbum).
 * datos = { hoy, dias: { "2026-12-22": { v, a, g } }, recuerdos: [{ id, f, t, n, fotos: [{ r, w, h }] }],
 *           meses: { "2026-12": { logros, agradecido, metas: [{ t, p, m: id de su meta del año, d: [días con paso] }] } }, anios: { 2026: { mejor, sigue } },
 *           metas: [{ id, a: año, t, av: avance escrito a mano 0–1, c: la cumbre a la que aporta }] (las del año),
 *           nombre: el de la persona, que va grabado en la tapa,
 *           brujulas: { "2026": { anio, cumbre, foto, camps: [{ n: nombre del campamento, t: su frase, p: 0–100 }] (los 8, en el orden fijo) }, "": la general } }
 * ===================================================================================== */
(function (raiz) {
  "use strict";
  var LOGO = '<svg viewBox="0 0 100 100" aria-hidden="true"><path d="M41.45 85.53A38 38 0 1 1 58.55 85.53" fill="none" stroke="currentColor" stroke-width="2.7"/><circle cx="50" cy="86.5" r="3.7" fill="currentColor"/></svg>';
  var PICO = '<svg viewBox="0 0 20 14" aria-hidden="true"><path d="M1 13 7.6 2.6 11 8l2-2.8L19 13z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>';
  function ico(d) { return '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="' + d + '"/></svg>'; }
  var I = { x: ico("M19 6.4 17.6 5 12 10.6 6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12z"), izq: ico("M15.4 7.4 14 6l-6 6 6 6 1.4-1.4L10.8 12z"), der: ico("M10 6 8.6 7.4 13.2 12l-4.6 4.6L10 18l6-6z"),
    pluma: ico("M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM5.92 19H5v-.92l9.06-9.06.92.92L5.92 19zM20.71 5.63l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83a1 1 0 0 0 0-1.41z"),
    libro: ico("M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c.1.05.15.05.25.1C2.6 20.1 4.55 19.5 6.5 19.5c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zM11 18.4c-1.4-.6-3-.9-4.5-.9-1.2 0-2.4.15-3.5.5V7c1.1-.35 2.3-.5 3.5-.5 1.7 0 3.15.35 4.5 1zm10-.4c-1.1-.35-2.3-.5-3.5-.5-1.5 0-3.1.3-4.5.9V7.5c1.35-.65 2.8-1 4.5-1 1.2 0 2.4.15 3.5.5z"),
    hojas: ico("M3 3h8v8H3V3zm2 2v4h4V5H5zm8-2h8v8h-8V3zm2 2v4h4V5h-4zM3 13h8v8H3v-8zm2 2v4h4v-4H5zm8-2h8v8h-8v-8zm2 2v4h4v-4h-4z"),
    baja: ico("M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z"),
    imp: ico("M19 8h-1V3H6v5H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zM8 5h8v3H8V5zm8 14H8v-5h8v5zm4-4h-2v-3H6v3H4v-4c0-.55.45-1 1-1h14c.55 0 1 .45 1 1v4z"),
    color: ico("M12 3a9 9 0 0 0 0 18c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16a5 5 0 0 0 5-5c0-4.42-4.03-8-9-8zm-5.5 9a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3-4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm5 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3 4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"),
    foto: ico("M19 5v14H5V5h14m0-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm-4.86 8.86-3 3.87L9 13.14 6 17h12l-3.86-5.14z") };
  function esc(s) { return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) { return "&#" + c.charCodeAt(0) + ";"; }); }
  function dos(n) { return (n < 10 ? "0" : "") + n; }
  function deIso(f) { var p = f.split("-"); return new Date(+p[0], +p[1] - 1, +p[2] || 1); }
  function el(cls, html, padre) { var e = document.createElement("div"); e.className = cls; if (html) e.innerHTML = html; if (padre) padre.appendChild(e); return e; }
  function may(s) { return s.charAt(0).toUpperCase() + s.slice(1); }

  function abrir(op) {
    var lang = op.idioma || "es", T = (raiz.CUADERNO_TEXTOS || {}), tx = function (k) { return (T[k] && (T[k][lang] || T[k].es)) || k; };
    var quieto = raiz.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
    function fmt(d, o) { try { return new Intl.DateTimeFormat(lang, o).format(d); } catch (e) { return d.toDateString(); } }
    var D, vista = op.dia ? "dia" : op.vista || "cumbre", pos = { cumbre: 0, dia: 0, mes: 0, anio: 0, album: 0 }, P = [], cache = {}, extra = {}, urls = {}, nuevo = null, cerrado = true, aire = null, W, H, u, una, sx;

    var HOJAS = ["rayas", "puntos", "cuadros", "lisa"], papel = HOJAS.indexOf(op.hoja) >= 0 ? op.hoja : "", nomTapa = String(op.nombre || "").trim(), cayo = null, SU = String(op.suelto || "");
    /* coronados: los hitos de Ascenso financiero que la persona quiso ver aquí, [{ id, t, f }]: sin montos y sin leer sus finanzas. */
    /* Lo que se guarda por página: ajustes = { "letras": JSON con la letra de un libro o de una página, "nota:mes1:2026-12": texto } */
    var AJ = op.ajustes || {}, LT = {}, HJ = {}, NO = {}; try { HJ = JSON.parse(AJ.hojas || "{}") || {}; } catch (e) { HJ = {}; } try { LT = JSON.parse(AJ.letras || "{}") || {}; } catch (e) { LT = {}; } var COR = []; try { COR = JSON.parse(AJ.coronados || "[]") || []; } catch (e) { COR = []; } COR = COR.filter(function (h) { return h && h.t && /^\d{4}-\d\d-\d\d$/.test(h.f || ""); }).sort(function (a, b) { return a.f < b.f ? 1 : -1; }); Object.keys(AJ).forEach(function (k) { if (k.indexOf("nota:") === 0) NO[k.slice(5)] = AJ[k]; });
    var STK = {}; Object.keys(AJ).forEach(function (k) { if (k.indexOf("stk:") === 0) { try { var l = JSON.parse(AJ[k] || "[]"); if (Array.isArray(l) && l.length) STK[k.slice(4)] = l; } catch (e) { /* uno dañado no tumba el cuaderno */ } } });
    /* ---------- Un cuaderno por año, cada uno con su tapa ---------- */
    var TAPAS = ["burdeos", "azul", "verde", "grafito", "miel", "ciruela"], tapas = {}, anioC = SU ? SU : op.anio ? String(op.anio) : (op.dia && op.dia <= op.datos.hoy ? op.dia : op.datos.hoy).slice(0, 4), masViejo = null;
    String(op.tapas || "").split(",").forEach(function (q) { var p = q.split(":"); if (/^\d{4}a?$/.test(p[0]) && TAPAS.indexOf(p[1]) >= 0) tapas[p[0]] = p[1]; });
    function colorDe(a) { return tapas[a] || TAPAS[(((a - 2026) % 6) + 6) % 6]; }
    /** Lo grabado en la tapa: el nombre de la persona y el año. */
    function rotulo(a) { var n = nomTapa || D.nombre; return (n ? '<span class="cu-de" dir="auto"' + (n.length > 22 ? ' style="--n:' + Math.max(.68, 22 / n.length).toFixed(2) + '"' : "") + ">" + esc(n) + "</span>" : "") + '<span class="cu-anio">' + a + "</span>"; }
    /* ---------- El Álbum es otro libro del estante, con su propia tapa ----------
     * El color va con los demás («2026a:verde»; si no se elige, el del cuaderno de ese año). El título, el subtítulo y la foto son los
     * de la portada del Álbum (los mismos de «Armar mi álbum»): los trae album(anio) y los guarda alPortada(anio, { ti, su, tapa }). */
    function colorAlb(a) { if (SU) return raiz.AlbumSR.color((AL[SU] && AL[SU].d) || { alc: SU }); return tapas[a + "a"] || colorDe(a); }
    function colorLibro() { return vista === "album" ? colorAlb(anioC) : colorDe(anioC); }
    function hayAlbum(a) { return conAlbum() && D.recuerdos.some(function (q) { return q.f.slice(0, 4) === a; }); }
    /** Lo que lleva la portada de un Álbum: su título, su subtítulo y su foto. */
    function deAlbum(x, a) {
      var d = x && x.d, f = d && d.portadaFoto, k = null; if (f) (d.recuerdos || []).forEach(function (q) { (q.fotos || []).forEach(function (g) { if (g.src === f.src) k = g; }); });
      return { ti: d ? d.titulo || "" : tx("album"), su: d ? d.subtitulo || "" : a, f: f ? { src: f.src, w: f.w || (k && k.w) || 4, h: f.h || (k && k.h) || 3, k: k && k.k, vo: f.vo, fil: raiz.AlbumSR.filtroFoto(f) } : null };
    }
    /** La portada grabada en el cuero: la foto entera en su ventana (sin foto queda el logo), el título y el subtítulo. */
    function rotuloAlbum(p) {
      var z = "", k; if (p.f) { k = Math.min(72 / p.f.w, 74 / p.f.h); z = '<span class="cu-vent" style="--w:' + (p.f.w * k).toFixed(1) + ";--h:" + (p.f.h * k).toFixed(1) + '"><img alt="" src="' + esc(p.f.src) + '" style="filter:' + esc(p.f.fil || "none") + (p.f.vo ? ";transform:scaleX(-1)" : "") + '"></span>'; }
      return z + '<span class="cu-de" dir="auto" style="--n:' + (p.ti.length > 44 ? .72 : p.ti.length > 20 ? .86 : 1) + '">' + esc(p.ti) + '</span><span class="cu-anio" dir="auto">' + esc(p.su) + "</span>";
    }
    function hoyC() { return SU ? D.hoy : anioC === D.hoy.slice(0, 4) ? D.hoy : anioC + "-12-31"; }   // el día de referencia del cuaderno abierto

    /* ---------- Armazón ---------- */
    var LETRAS = { pluma: 27, cursiva: 26, clara: 29, lapiz: 36, imprenta: 32, maquina: 25, marcador: 24, elegante: 34 }, letra = LETRAS[op.letra] ? op.letra : "pluma";   // y cuántas letras caben en un renglón
    var R = el("cu cu-raiz l-" + letra + (op.noche ? " noche" : "") + (SU ? " suelto" : ""));
    R.setAttribute("role", "dialog"); R.setAttribute("aria-modal", "true"); R.setAttribute("aria-label", tx("titulo")); R.lang = lang; R.tabIndex = -1;
    var libro = el("cu-libro cerrado", "", R), base = el("cu-base", "", libro), ci = el("cu-canto i", "", libro), cd = el("cu-canto d", "", libro);
    var tabs = el("cu-tabs", ["cumbre", "dia", "mes", "anio", "album"].map(function (v) { return '<button type="button" role="tab" data-v="' + v + '">' + esc(tx(v === "cumbre" ? "tcumbre" : v)) + "</button>"; }).join(""), libro); tabs.setAttribute("role", "tablist");
    var cinta = document.createElement("button"); cinta.type = "button"; cinta.className = "cu-cinta"; cinta.title = tx("hoy"); cinta.setAttribute("aria-label", tx("hoy")); libro.appendChild(cinta);
    var hojas = el("cu-hojas", "", libro), hi = el("cu-hueco i", "", hojas), hd = el("cu-hueco d", "", hojas);
    var A = el("cu-aire", '<div class="cu-actual"><div></div></div><div class="cu-somb"><b></b></div><div class="cu-vuelta"><div></div></div><div class="cu-luz"><b></b></div>', hojas);
    var aAct = A.children[0], aSom = A.children[1], aVue = A.children[2], aLuz = A.children[3];
    var tapa = el("cu-tapa", '<div class="fr"><span class="cu-anio"></span></div><div class="at"></div>', libro); tapa.tabIndex = 0; tapa.setAttribute("role", "button"); tapa.setAttribute("aria-label", tx("abrir"));
    var bru = document.createElement("button"); bru.type = "button"; bru.className = "cu-bru"; R.appendChild(bru);
    var est = el("cu-est", "", R); est.setAttribute("role", "group"); est.setAttribute("aria-label", tx("estante"));
    var pie = el("cu-pie", '<button type="button" data-paso="-1" aria-label="' + esc(tx("anterior")) + '">' + I.izq + '</button><span dir="auto" aria-live="polite"></span><button type="button" data-paso="1" aria-label="' + esc(tx("siguiente")) + '">' + I.der + '</button><button type="button" class="cu-ah" data-diseno aria-label="' + esc(tx("edpag")) + '" title="' + esc(tx("edpag")) + '">' + I.hojas + '</button><button type="button" class="cu-ah" data-pfoto aria-label="' + esc(tx("foto")) + '" title="' + esc(tx("foto")) + '">' + I.foto + "</button>", R);
    var x = document.createElement("button"); x.type = "button"; x.className = "cu-x cu-cie"; R.appendChild(x);
    var im = document.createElement("button"); im.type = "button"; im.className = "cu-x cu-imp"; im.title = tx("descargar"); im.setAttribute("aria-label", tx("descargar")); im.innerHTML = I.baja; R.appendChild(im);
    if (!/^(zh|ja|ko|ar|hi|ru)/.test(lang)) { var aa = document.createElement("button"); aa.type = "button"; aa.className = "cu-x cu-aa"; aa.title = tx("letra"); aa.setAttribute("aria-label", tx("letra")); aa.textContent = "Aa"; R.appendChild(aa); }
    var stb = document.createElement("button"); stb.type = "button"; stb.className = "cu-x cu-stb"; stb.title = tx("stickers"); stb.setAttribute("aria-label", tx("stickers")); stb.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 3h10l6 6v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm9 1.5V8a2 2 0 0 0 2 2h3.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/><circle cx="9" cy="10" r="1.3" fill="currentColor"/><circle cx="14" cy="13" r="1.3" fill="currentColor"/><path d="M8 15.5c1.6 1.6 4.4 1.6 6 0" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>'; if (op.alAjuste) R.appendChild(stb);
    var co = document.createElement("button"); co.type = "button"; co.className = "cu-x cu-col"; co.title = tx("color"); co.setAttribute("aria-label", tx("color")); co.innerHTML = I.color + "<span>" + esc(tx("color")) + "</span>"; R.appendChild(co);

    /* ---------- Fotos ---------- */
    function url(r) { return urls[r] || (urls[r] = Promise.resolve(op.foto ? op.foto(r) : r).catch(function () { return ""; })); }
    function foto(r, f, w, h, cae) { return '<button type="button" class="ft' + (cae ? " cae" : "") + '" data-foto="' + esc(r.id) + "|" + r.fotos.indexOf(f) + '" aria-label="' + esc(r.t || tx("foto1")) + '" style="width:calc(var(--u)*' + w.toFixed(1) + ");height:calc(var(--u)*" + h.toFixed(1) + ')"><span class="im"><img alt="" data-r="' + esc(f.r) + '"' + ajuste(f) + '></span><i></i><i></i><i></i><i></i></button>'; }
    /** Medidas de la copia (con su marco) para que quepa en w × h sin deformar ni recortar de más. */
    function caber(f, w, h) { var k = Math.max(.62, Math.min(1.9, (f.w || 4) / (f.h || 3))), a = Math.min(w, h * k); return [a, a / k]; }
    /** La edición de la foto hecha en el Álbum (encuadre, acercar, voltear, filtro y luz), con el mismo cálculo de su motor. */
    function ajuste(f) { var S = raiz.AlbumSR; if (!S) return ""; var st = S.estiloFoto(f); return st ? ' style="' + esc(st) + '"' : ""; }
    var med = {}, medir2 = 0;   // las fotos de las publicaciones no traen medidas: se toman al cargar y se vuelve a acomodar una vez
    function hidratar(e) { [].forEach.call(e.querySelectorAll("img[data-r]"), function (im) { var r = im.dataset.r; url(r).then(function (s) { if (!s) return; im.onload = function () { if (med[r] || !falta(r)) return; med[r] = [im.naturalWidth, im.naturalHeight]; clearTimeout(medir2); medir2 = setTimeout(function esperar() { if (aire || toma || R.querySelector(".cu-velo")) { medir2 = setTimeout(esperar, 400); return; } refrescar(); }, 200); }; im.src = s; }); }); }
    function falta(r) { return D.recuerdos.some(function (q) { return (q.fotos || []).some(function (f) { return f.r === r && !f.w; }); }); }
    function conMedidas() { D.recuerdos.forEach(function (q) { (q.fotos || []).forEach(function (f) { if (!f.w && med[f.r]) { f.w = med[f.r][0]; f.h = med[f.r][1]; } }); }); }

    /* ---------- El Álbum del año, con sus páginas diseñadas ---------- */
    var AL = {}, MMPX = 96 / 25.4;
    function conAlbum() { return op.album && raiz.AlbumSR && raiz.AlbumSR.materiales; }
    /** Pide los datos del Álbum de ese año (una vez; de nuevo si cambió algo) y pinta cuando no hay una hoja en el aire. */
    function pedirAlbum() {
      var a = anioC, x = AL[a]; if (!conAlbum() || (x && !x.viejo)) return; x = AL[a] = x || {}; x.viejo = false; x.pide = (x.pide || 0) + 1; var yo = x.pide;
      Promise.resolve(op.album(a)).then(function (d) { return d && raiz.AlbumSR.medir(d); }).then(function (d) { if (yo !== x.pide) return; x.d = d || null; if (d) conLetras(d); x.ps = d && (d.recuerdos || []).length ? raiz.AlbumSR.paginas(d) : []; x.hoja = null; }, function () { x.ps = x.ps || []; }).then(function esperar() { if (yo !== x.pide || a !== anioC || !R.isConnected) return; if (aire || toma || R.querySelector(".cu-velo")) return setTimeout(esperar, 250); refrescar();
        // Lo recién agregado: el cuaderno va a su página y la foto cae en su sitio
        if (cayo && vista === "album" && !cerrado) { var q = P.album.filter(function (p) { return p.t === "hoja" && x.ps[p.n].html.indexOf('data-r="' + esc(cayo) + '"') >= 0; })[0]; if (q) ir("album", q.k); setTimeout(function () { cayo = null; }, 1200); }
      });
    }
    /* ---------- La letra: general, de un libro o de una sola página ---------- */
    function conLetras(d) { d.letra = letra; d.letras = JSON.stringify(LT); d.hoja = papel; d.hojas = JSON.stringify(HJ); return d; }
    function libroC(alb) { return (alb ? "a:" : "l:") + anioC; }
    function clavePag(p) { if (!p) return ""; if (p.t === "hoja") { var x = AL[anioC]; return "p:" + libroC(true) + ":" + ((x && x.ps && x.ps[p.n]) || {}).clave; } return "p:" + p.t + ":" + (p.k || anioC); }
    /** El tipo de hoja de una página: el suyo, el de su libro o el general. Si nunca se eligió, el día lleva rayas y lo demás va liso. */
    function hojaDe(p) { return HJ[clavePag(p)] || HJ[libroC(vista === "album")] || papel || (p && p.t === "dia" ? "rayas" : ""); }
    /** El día dibuja la hoja en sus renglones (h-); las demás páginas, en todo el papel (hx-), también las del Álbum. */
    function claseHoja(p) { var h = hojaDe(p); if (p && p.t === "hoja") return h && ((AL[anioC].ps[p.n] || {}).tipo !== "blanca") ? " hx-" + h : ""; return !p || !h ? "" : p.t === "dia" ? " h-" + h : (imprimiendo ? " h-" + h : "") + " hx-" + h; }
    function letraDe(p) { return LT[clavePag(p)] || LT[libroC(vista === "album")] || letra; }
    /* ---------- Una nota propia en las páginas que se llenan solas (calendario, año, cumbre, portadilla) ---------- */
    var NOTA = { cumbre1: 3, cumbre2: 3, cumbre3: 4, cumbre4: 3, mes1: 3, anio1: 2, portada: 5, guarda: 3 };
    function claveNota(p) { return p.t + ":" + (p.k || anioC); }
    function cuerpoDe(p) {
      var h = G[p.t](p), l = NOTA[p.t], n, b = ""; if (l && !(SU && p.t !== "guarda")) { n = (NO[claveNota(p)] || "").trim(); if (n) h += imprimiendo ? renglones([["", n]]) : mano(n, l, "nl"); if (!imprimiendo && op.alAjuste) b = '<button type="button" data-nota="' + esc(claveNota(p)) + '">' + I.pluma + esc(tx("escribir")) + "</button>"; }
      if (!imprimiendo && ((p.t === "mes2" && op.alMes) || (p.t === "anio2" && op.alAnio))) b = '<button type="button" data-campos="' + p.t + "|" + p.k + '">' + I.pluma + esc(tx("escribir")) + "</button>";
      var fin = !b ? h : h.indexOf('<div class="pg-pie">') >= 0 ? h.replace('<div class="pg-pie">', '<div class="pg-pie">' + b) : h + '<div class="pg-pie">' + b + "</div>";
      return fin + capaStk(p);
    }
    /* ---------- Stickers: propios del método, para pegar, mover, girar, agrandar y quitar en cualquier página ---------- */
    var STK_ARTE = {"montana": "<path d=\"M6 82 38 30l14 20 12-16 30 48z\" fill=\"#2F5D7C\"/><path d=\"M38 30l-9 15 6-2 5 5 5-6z\" fill=\"#fff\"/><path d=\"M64 34l-7 9 5-1 3 4 4-4z\" fill=\"#fff\"/><path d=\"M6 82h88\" stroke=\"#3E7A5A\" stroke-width=\"6\" stroke-linecap=\"round\"/>", "bandera": "<path d=\"M8 86 50 26l42 60z\" fill=\"#6B7680\"/><path d=\"M50 26l-10 15 6-3 4 5 5-5 5 3z\" fill=\"#fff\"/><path d=\"M50 28V6\" stroke=\"#26324A\" stroke-width=\"3.5\" stroke-linecap=\"round\"/><path d=\"M51 7h26l-6 7 6 7H51z\" fill=\"#7A2E1F\"/>", "brujula": "<circle cx=\"50\" cy=\"50\" r=\"40\" fill=\"#F3E3C3\" stroke=\"#C9962F\" stroke-width=\"6\"/><path d=\"M50 16 59 50H41z\" fill=\"#7A2E1F\"/><path d=\"M50 84 41 50h18z\" fill=\"#6B7680\"/><circle cx=\"50\" cy=\"50\" r=\"5\" fill=\"#26324A\"/>", "mochila": "<rect x=\"22\" y=\"26\" width=\"56\" height=\"62\" rx=\"16\" fill=\"#3E7A5A\"/><path d=\"M36 26c0-14 28-14 28 0\" fill=\"none\" stroke=\"#26324A\" stroke-width=\"5\"/><rect x=\"32\" y=\"56\" width=\"36\" height=\"22\" rx=\"6\" fill=\"#2E5E45\"/><rect x=\"44\" y=\"40\" width=\"12\" height=\"7\" rx=\"3\" fill=\"#C9962F\"/>", "carpa": "<path d=\"M50 14 8 86h84z\" fill=\"#C9962F\"/><path d=\"M50 14 36 86h28z\" fill=\"#7A2E1F\"/><path d=\"M50 50 42 86h16z\" fill=\"#26324A\"/><path d=\"M4 86h92\" stroke=\"#3E7A5A\" stroke-width=\"5\" stroke-linecap=\"round\"/>", "sol": "<g stroke=\"#C9962F\" stroke-width=\"7\" stroke-linecap=\"round\"><path d=\"M50 6v12M50 82v12M6 50h12M82 50h12M19 19l8 8M73 73l8 8M81 19l-8 8M27 73l-8 8\"/></g><circle cx=\"50\" cy=\"50\" r=\"22\" fill=\"#E8A317\"/>", "luna": "<path d=\"M64 10a40 40 0 1 0 26 58A32 32 0 0 1 64 10z\" fill=\"#E9D79A\"/><circle cx=\"44\" cy=\"44\" r=\"5\" fill=\"#D6C27F\"/><circle cx=\"36\" cy=\"66\" r=\"4\" fill=\"#D6C27F\"/>", "estrella": "<path d=\"M50 6l12 28 30 3-23 20 7 30-26-16-26 16 7-30L8 37l30-3z\" fill=\"#C9962F\"/>", "corazon": "<path d=\"M50 88S8 62 8 34a20 20 0 0 1 42-8 20 20 0 0 1 42 8c0 28-42 54-42 54z\" fill=\"#D98C7A\"/>", "hoja": "<path d=\"M14 86C10 40 40 10 88 12c2 48-30 78-74 74z\" fill=\"#3E7A5A\"/><path d=\"M14 86 70 30\" stroke=\"#2E5E45\" stroke-width=\"4\" stroke-linecap=\"round\"/>", "cafe": "<path d=\"M18 36h52v28a22 22 0 0 1-22 22h-8a22 22 0 0 1-22-22z\" fill=\"#7A2E1F\"/><path d=\"M70 42h6a10 10 0 0 1 0 20h-6\" fill=\"none\" stroke=\"#7A2E1F\" stroke-width=\"6\"/><path d=\"M32 12c-4 6 4 10 0 16M46 12c-4 6 4 10 0 16\" stroke=\"#6B7680\" stroke-width=\"4\" stroke-linecap=\"round\" fill=\"none\"/>", "libro": "<path d=\"M50 24C40 16 22 16 8 20v58c14-4 32-4 42 4z\" fill=\"#2F5D7C\"/><path d=\"M50 24c10-8 28-8 42-4v58c-14-4-32-4-42 4z\" fill=\"#3F739A\"/><path d=\"M50 24v58\" stroke=\"#F3E3C3\" stroke-width=\"3\"/>", "fuego": "<path d=\"M50 8c4 18 26 26 26 50a26 26 0 0 1-52 0c0-14 8-20 12-30 4 10 8 12 10 12 2-12 0-20 4-32z\" fill=\"#E0662A\"/><path d=\"M50 50c2 10 12 12 12 22a12 12 0 0 1-24 0c0-8 8-12 12-22z\" fill=\"#F2B33D\"/><path d=\"M22 90h56\" stroke=\"#7A2E1F\" stroke-width=\"6\" stroke-linecap=\"round\"/>", "nube": "<path d=\"M28 76a18 18 0 0 1 0-36 24 24 0 0 1 46-4 20 20 0 0 1-2 40z\" fill=\"#fff\" stroke=\"#8FB8D6\" stroke-width=\"5\"/>", "rayo": "<path d=\"M58 6 20 56h24l-8 38 40-52H52z\" fill=\"#E8A317\"/>", "trofeo": "<path d=\"M30 14h40v22a20 20 0 0 1-40 0z\" fill=\"#C9962F\"/><path d=\"M30 20H16c0 14 8 20 16 20M70 20h14c0 14-8 20-16 20\" fill=\"none\" stroke=\"#C9962F\" stroke-width=\"5\"/><rect x=\"44\" y=\"56\" width=\"12\" height=\"14\" fill=\"#C9962F\"/><rect x=\"30\" y=\"70\" width=\"40\" height=\"12\" rx=\"3\" fill=\"#7A2E1F\"/>", "listo": "<circle cx=\"50\" cy=\"50\" r=\"40\" fill=\"#3E7A5A\"/><path d=\"M30 52l13 13 27-30\" fill=\"none\" stroke=\"#fff\" stroke-width=\"9\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>", "flor": "<g fill=\"#D98C7A\"><circle cx=\"50\" cy=\"26\" r=\"15\"/><circle cx=\"74\" cy=\"44\" r=\"15\"/><circle cx=\"65\" cy=\"72\" r=\"15\"/><circle cx=\"35\" cy=\"72\" r=\"15\"/><circle cx=\"26\" cy=\"44\" r=\"15\"/></g><circle cx=\"50\" cy=\"52\" r=\"12\" fill=\"#C9962F\"/>", "huella": "<ellipse cx=\"44\" cy=\"62\" rx=\"16\" ry=\"24\" fill=\"#26324A\"/><circle cx=\"34\" cy=\"26\" r=\"6\" fill=\"#26324A\"/><circle cx=\"48\" cy=\"22\" r=\"6\" fill=\"#26324A\"/><circle cx=\"61\" cy=\"27\" r=\"5.5\" fill=\"#26324A\"/><circle cx=\"70\" cy=\"37\" r=\"5\" fill=\"#26324A\"/>"};
    var STK_TXT = { logre: "st_logre", paso: "st_paso", cumbre: "st_cumbre" }, STK_L = Object.keys(STK_ARTE).concat(Object.keys(STK_TXT));
    function stkArte(id) { return STK_TXT[id] ? '<span class="stk-t stk-' + id + '">' + esc(tx(STK_TXT[id])) + "</span>" : STK_ARTE[id] ? '<svg viewBox="0 0 100 100" aria-hidden="true">' + STK_ARTE[id] + "</svg>" : ""; }
    function stkClave(p) { return p ? clavePag(p) + (p.n ? ":" + p.n : "") : ""; }
    function puedeStk(p) { return !!(p && op.alAjuste && p.t !== "hoja" && p.t !== "album"); }
    function capaStk(p) {
      var l = STK[stkClave(p)]; if (!l || !l.length || !puedeStk(p)) return "";
      return '<div class="stk-capa">' + l.map(function (q, i) { return STK_L.indexOf(q.s) < 0 ? "" : '<i class="stk" data-stki="' + i + '" role="img" aria-label="' + esc(tx("stickers")) + '" style="left:' + (+q.x || 50) + "%;top:" + (+q.y || 50) + "%;--r:" + (+q.r || 0) + "deg;--e:" + (+q.e || 1) + '">' + stkArte(q.s) + "</i>"; }).join("") + "</div>";
    }
    /** El estilo del Álbum vive aparte (en la sombra de cada hoja), para que no se mezcle con el del cuaderno. */
    function hojaEstilo(x) {
      if (x.hoja) return x.hoja; var t = raiz.AlbumSR.css.replace(/@import url\([^)]*\);/, "") + raiz.AlbumSR.materiales(x.d, false) + ".alb .pg{background:none!important}.alb .hoja-t{display:none}.alb{width:210mm;transform-origin:0 0;--papel:#F5EFE3}.alb .ft img{pointer-events:auto;cursor:zoom-in}.alb .meta,.alb .pie{font-size:4.2mm}.alb .folio{display:none}.alb .tit,.alb .nota,.alb .cita-t,.alb .mas-nota{cursor:text}.alb .mas-nota{font-family:var(--sans);font-size:4.4mm;color:var(--lacre);margin:3mm 0 0;padding:2mm 0;width:fit-content}.alb .ficha.centro .mas-nota{margin-inline:auto}.alb .pg-apertura .cuenta{font-size:4.4mm}";
      try { x.hoja = new CSSStyleSheet(); x.hoja.replaceSync(t); } catch (e) { x.hoja = t; } return x.hoja;
    }
    function montarHoja(e) {
      var h = e.querySelector(".hoja-alb"); if (!h) return; var x = AL[anioC], p = x.ps[+h.dataset.n], s = h.attachShadow({ mode: "open" }), est2 = hojaEstilo(x), alto = raiz.AlbumSR.alto(x.d) * MMPX, ancho = 210 * MMPX;
      var ky = alto > ancho * 1.2 ? H / alto : W / ancho, y = alto > ancho * 1.2 ? 0 : (H - alto * ky) / 2;
      s.innerHTML = (typeof est2 === "string" ? "<style>" + est2 + "</style>" : "") + '<div class="alb ' + raiz.AlbumSR.clase(x.d) + '" style="transform:translateY(' + y + "px) scale(" + W / ancho + "," + ky + ')">' + p.html + "</div>"; if (typeof est2 !== "string") s.adoptedStyleSheets = [est2];
      var sec = s.querySelector(".pg[data-r]"), fi = sec && sec.querySelector(".ficha:not(.oculta)"); if (fi && op.alCambiar && !fi.querySelector(".nota")) fi.insertAdjacentHTML("beforeend", '<p class="mas-nota" role="button">' + esc(tx("notap")) + "</p>");
      // Cómo van las fotos de esta página se cambia aquí mismo
      if (op.alAcomodar && sec && !/^ap/.test(sec.getAttribute("data-r")) && sec.querySelector(".ft")) e.insertAdjacentHTML("beforeend", '<button type="button" class="cu-acom" data-acom="' + esc(sec.getAttribute("data-r")) + '" data-k="' + (sec.getAttribute("data-k") || 0) + '" title="' + esc(tx("acomodar")) + '" aria-label="' + esc(tx("acomodar")) + '">' + I.hojas + "</button>");
      sec = s.querySelector(".pg-portada"); if (sec) { sec.style.cursor = "pointer"; sec.insertAdjacentHTML("beforeend", '<p class="mas-nota" role="button" style="position:absolute;left:0;right:0;' + (/con-foto/.test(sec.className) ? "top:7mm;background:var(--hoja-clara)" : "bottom:12mm") + ';margin:0 auto;padding:3mm 7mm;border:.4mm solid var(--oro);border-radius:9mm;font-size:6mm;line-height:1.2;z-index:4">' + esc(tx("ptit")) + "</p>"); } if (op.alPortada && (sec = s.querySelector(".pg-apertura,.pg-carta,.pg-blanca,.pg-contra,.pg-viaje"))) { sec.style.cursor = "pointer"; sec.insertAdjacentHTML("beforeend", '<p class="mas-nota" role="button" style="position:absolute;right:12mm;bottom:9mm;margin:0;padding:2.6mm 6mm;border:.4mm solid var(--oro);border-radius:9mm;background:var(--hoja-clara);font-size:5.4mm;line-height:1.2;z-index:4">' + esc(tx("escribir")) + "</p>"); } sec = s.querySelector(".pg[data-r]");
      if (cayo && sec && sec.getAttribute("data-r") === String(cayo) && !quieto) [].forEach.call(sec.querySelectorAll(".ft"), function (z, i) { z.animate([{ translate: "0 -120mm", rotate: "9deg", scale: 1.35, opacity: 0 }, { opacity: 1, offset: .35 }, { translate: "0 0", rotate: "0deg", scale: 1, opacity: 1 }], { duration: 520, delay: 560 + i * 110, easing: "cubic-bezier(.2,.7,.3,1)", fill: "backwards" }); });
      // El papel de toda la hoja toma el color del diseño (o el fondo que se eligió para esa página)
      requestAnimationFrame(function poner(n) { var g = s.querySelector(".pg"); if (!g) return; var c = getComputedStyle(g).getPropertyValue("--papel").trim(); if (!c && n > 0) return; e.style.backgroundColor = c || ""; if (/ fo-|BLANCO/.test(g.className) || (/BLANCO/.test(raiz.AlbumSR.clase(x.d)) && !/ANTIGUO|PASTEL|EXPEDICION|NAVIDAD|GRADO|BEBE|SANTANDER/.test(g.className))) e.style.backgroundImage = "none"; });
    }
    /** Lo que se tocó en una hoja del Álbum: su recuerdo y, si fue una foto, cuál. */
    function tocada(e) {
      var z = e.composedPath && e.composedPath()[0]; if (!z || !z.closest || !z.getRootNode().host) return null; var g = z.closest(".pg"), id = g && g.getAttribute("data-r"); if (!id) return null;
      var im = z.tagName === "IMG" ? z : null, texto = z.closest(".tit,.nota,.cita-t,.mas-nota"); if (!im && !(texto && op.alCambiar)) return null;
      var da = (AL[anioC].d.recuerdos || []).filter(function (q) { return String(q.id) === id; })[0], q = D.recuerdos.filter(function (y) { return String(y.id) === id; })[0]; if (!da) return null; if (/^ap/.test(id) && !q) return null;
      if (!im) im = g.querySelector(".ft img"); var f = im && (da.fotos || []).filter(function (y) { return y.src === im.getAttribute("src"); })[0], n = f && q ? q.fotos.findIndex(function (y) { return y.r === f.k; }) : -1;
      return { r: q || { id: id, f: da.fecha, t: da.titulo || "", n: da.nota || "", fotos: [] }, i: n, de: im && n >= 0 ? im : z, texto: !!texto };
    }

    /* ---------- Páginas ---------- */
    var REC;   // recuerdos por fecha
    function listas() {
      conMedidas();
      REC = {}; D.recuerdos.forEach(function (r) { if (r.f) (REC[r.f] = REC[r.f] || []).push(r); });
      var hoy = hoyC(), fs = {}, k, deEste = function (f) { return !SU && f.slice(0, 4) === anioC; }; if (hoy === D.hoy) fs[hoy] = 1; for (k in extra) fs[k] = 1;
      for (k in D.dias) if (escrito(k) || tieneAg(k)) fs[k] = 1; for (k in REC) fs[k] = 1;
      var dias = Object.keys(fs).filter(function (f) { return f <= hoy && deEste(f); }).sort(); if (!dias.length) dias = [hoy];
      var ms = [], m, M1 = +hoy.slice(5, 7);
      for (m = 1; m <= M1; m++) ms.push(anioC + "-" + dos(m));
      var as = [anioC];
      var fotos = []; Object.keys(REC).filter(deEste).sort().forEach(function (f) { REC[f].forEach(function (r) { (r.fotos || []).forEach(function (p) { fotos.push([r, p]); }); }); });
      var alb = [{ t: "guarda" }]; for (k = 0; k < fotos.length; k += 2) alb.push({ t: "album", x: fotos.slice(k, k + 2) }); if (!fotos.length) alb.push({ t: "sinfotos" });
      var x = AL[anioC]; if (conAlbum() && !(x && x.ps && !x.ps.length)) alb = [alb[0]].concat(x && x.ps ? x.ps.map(function (_, i) { return { t: "hoja", n: i, k: anioC + "-a" + i }; }).concat(!SU && (op.alFoto || op.alCrear) ? [{ t: "mas", k: anioC + "-mas" }] : []) : [{ t: "espera" }]);
      var par = function (t) { return function (l, c) { l.push({ t: t + 1, k: c }, { t: t + 2, k: c }); return l; }; };
      /* La agenda de cada día (lo que se anotó en «Tu día») va antes de su página: en el libro abierto, la agenda a la izquierda
       * y el día a la derecha. Se arma desde el final para que hoy quede a la derecha; si hace falta, una hoja en blanco. */
      var pd = []; dias.slice().reverse().forEach(function (f) {
        if (tieneAg(f)) {
          var nAg = planAg(f).pags.length;   // un día muy lleno trae hojas de continuación
          if (!una && (pd.length + nAg) % 2 === 0) pd.push({ t: "blanca", k: "b" + f });   // la primera hoja de la agenda, a la izquierda
          pd.push({ t: "dia", k: f }); for (var q = nAg - 1; q >= 0; q--) pd.push({ t: "agd", k: f, n: q });
        }
        else pd.push({ t: "dia", k: f });
      }); pd.reverse(); if (!una && pd.length % 2) pd.unshift({ t: "portada" });   // así la página de hoy queda a la derecha
      var an = delAnio(), cu = [{ t: "cumbre1" }]; for (k = 0; k === 0 || k < an.length; k += 7) cu.push({ t: "cumbre2", x: an.slice(k, k + 7), n: k }); cu.push({ t: "cumbre3" }, { t: "cumbre4" }); cu.forEach(function (p, i) { p.k = anioC + "-c" + i; });
      return { cumbre: cu, dia: pd, mes: ms.reduce(par("mes"), []), anio: as.reduce(par("anio"), []), album: alb };
    }
    /* El hilo: meta del mes → meta del año → cumbre */
    function anual(id) { return id == null || id === "" ? null : D.metas.filter(function (m) { return String(m.id) === String(id); })[0] || null; }
    function mensuales(a) { var l = []; Object.keys(D.meses).sort().forEach(function (k) { if (k.slice(0, 4) === a) (D.meses[k].metas || []).forEach(function (m) { l.push({ k: k, m: m }); }); }); return l; }
    /** Avance de una meta del año: el promedio de sus metas del mes; si no tiene, el que se escribió. */
    function avance(m) { var h = []; Object.keys(D.meses).forEach(function (k) { (D.meses[k].metas || []).forEach(function (q) { if (q.m != null && String(q.m) === String(m.id)) h.push(q.p || 0); }); }); return h.length ? h.reduce(function (a, b) { return a + b; }, 0) / h.length : m.av || 0; }
    function coronados() { return COR.filter(function (h) { return h.f.slice(0, 4) === anioC; }); }
    function delAnio() { return D.metas.filter(function (m) { return String(m.a) === anioC; }); }
    function hilo(m) { var a = anual(m.m); return a ? [a.t, a.c].filter(Boolean) : []; }
    function sube(l) { return l.length ? '<small class="sube" dir="auto">' + PICO + "<span>" + esc(l.join(" · ")) + "</span></small>" : ""; }
    function barra(v) { return '<i style="--p:' + v + '%"></i>'; }
    function escrito(f) { var d = D.dias[f]; return !!(d && (d.v || d.a || d.g)); }
    /** Si ese día tiene agenda: intención, cumbres, actividades, hábitos, energía o clima anotados en «Tu día». */
    /* Cómo se reparte la agenda de un día en sus hojas. Renglones que caben (medidos en el teléfono, la tableta y el computador):
     * 11 con el pie de hábitos, energía y clima, 12 sin él. Si lo anotado no cabe: 1) una columna con letra y renglones más
     * chicos (hasta el 60 %); 2) dos columnas, las primeras horas a la izquierda; 3) las actividades que sobran siguen en otra hoja. */
    function encaje(fijo, cab, n) {
      var R2 = Math.ceil(n / 2);
      if (fijo + n <= cab) return { g: 1, cols: 1, n: n };
      if (cab / (fijo + n) >= 0.6) return { g: cab / (fijo + n), cols: 1, n: n };
      if (fijo + R2 <= cab) return { g: 1, cols: 2, n: n };
      if (cab / (fijo + R2) >= 0.6) return { g: cab / (fijo + R2), cols: 2, n: n };
      return { g: 0.6, cols: 2, n: Math.max(2, 2 * Math.floor(cab / 0.6 + 0.001 - fijo)) };
    }
    function planAg(f) {
      var a = (D.dias[f] || {}).ag || {}, p = { t: "agd", k: f }, pie = [];
      var top = (a.top || []).filter(function (q) { return q && q.t; }).slice(0, 3), act = (a.act || []).filter(function (q) { return q && q[1]; });
      if (a.hab && a.hab.de) pie.push("<span><b>" + esc(tx("habitos")) + "</b>" + esc(tx("nde").replace("{n}", a.hab.n || 0).replace("{m}", a.hab.de)) + barra(Math.round((a.hab.n || 0) / a.hab.de * 100)) + "</span>");
      if (a.en) pie.push("<span><b>" + esc(tx("energia")) + '</b><em class="ag-en" aria-label="' + a.en + ' / 5">' + [1, 2, 3, 4, 5].map(function (n) { return n <= a.en ? "●" : "○"; }).join("") + "</em></span>");
      if (a.cl) pie.push("<span><b>" + esc(tx("clima")) + '</b><i class="ag-cl" style="background:' + esc(a.cc || "#7A8896") + '"></i>' + esc(a.cl) + "</span>");
      var li = a.i ? (a.i.length > LETRAS[letraDe(p)] * 1.2 ? 2 : 1) : 0, fijo = (a.i ? li + 1 : 0) + (top.length ? top.length + 1 : 0) + (act.length ? 1 : 0);
      var nota = (NO["agd:" + f] || "").trim(), lnN = nota ? Math.min(3, Math.ceil(nota.length / (LETRAS[letraDe(p)] * 1.15)) || 1) : 0;   // su nota propia, debajo de la agenda
      var e = encaje(fijo, (pie.length ? 11 : 12) - 0.4 - (lnN ? lnN + 0.6 : 0), act.length), pags = [{ g: e.g, cols: e.cols, desde: 0, n: Math.min(e.n, act.length) }], hecho = pags[0].n;
      while (hecho < act.length && pags.length < 20) { var c = encaje(1, 12 - 0.4, act.length - hecho); pags.push({ g: c.g, cols: c.cols, desde: hecho, n: Math.min(c.n, act.length - hecho) }); hecho += pags[pags.length - 1].n; }
      return { li: li, top: top, act: act, pie: pie, pags: pags, nota: nota, lnN: lnN };
    }
    function tieneAg(f) { var a = D.dias[f] && D.dias[f].ag; return !!(a && (a.i || (a.top && a.top.length) || (a.act && a.act.length) || (a.hab && a.hab.n) || a.en || a.cl)); }
    function mano(t, l, cls) { return '<p dir="auto" class="mano ' + (cls || "") + '" style="--l:' + l + '">' + esc(String(t).trim()) + "</p>"; }
    var imprimiendo = false;
    function renglones(s) { return '<div class="rayas">' + s.map(function (q) { return (q[0] ? "<h4>" + esc(q[0]) + "</h4>" : "") + mano(q[1], 999); }).join("") + "</div>"; }
    var G = {
      cumbre1: function () {
        var b = brujula() || {}, c = (b.cumbre || "").trim(), g = c.length > 130 ? 6.6 : c.length > 70 ? 7.8 : 9.4;
        return "<h2>" + esc(tx("cumbre")) + " <small>" + anioC + '</small></h2><div class="cim' + (b.foto ? "" : " sola") + '">' + (c ? '<p dir="auto" class="mano" style="--g:' + g + '">' + esc(c) + "</p>" : '<p dir="auto" class="lapiz">' + esc(tx("sincumbre")) + "</p>") + (b.foto ? '<span class="ft"><span class="im"><img alt="" data-r="' + esc(b.foto) + '"></span><i></i><i></i><i></i><i></i></span>' : "") + "</div>" +
          (op.alBrujula && !imprimiendo ? '<div class="pg-pie"><button type="button" data-brujula>' + PICO + esc(tx("abrirb")) + "</button></div>" : "");
      },
      cumbre2: function (p) {
        var h = "<h3>" + esc(tx("sostienen")) + "</h3>"; if (!p.x.length) return h + '<p dir="auto" class="lapiz">' + esc(tx("sinmetas")) + "</p>";
        return h + p.x.map(function (m) { var v = Math.round(Math.min(1, avance(m)) * 100); return '<div class="mt"><div><span dir="auto">' + esc(m.t) + "</span><span>" + v + " %</span></div>" + sube(m.c ? [m.c] : []) + barra(v) + "</div>"; }).join("");
      },
      /* El ascenso: la altura es el avance del año, y la forma la dan los pasos de cada mes */
      cumbre3: function () {
        var ms = mensuales(anioC), an = delAnio(), porMes = [], total = 0, i, m = +hoyC().slice(5, 7); for (i = 0; i < 12; i++) porMes[i] = 0;
        ms.forEach(function (q) { var n = (q.m.d || []).length; porMes[+q.k.slice(5) - 1] += n; total += n; });
        var vs = an.length ? an.map(avance) : ms.map(function (q) { return q.m.p || 0; }), P1 = vs.length ? Math.min(1, vs.reduce(function (a, b) { return a + b; }, 0) / vs.length) : 0, hechas = ms.filter(function (q) { return q.m.p >= 1; }).length;
        var h = "<h3>" + esc(tx("ascenso")) + '</h3><div class="cif"><span><b>' + total + "</b>" + esc(tx("pasosd")) + "</span><span><b>" + hechas + " / " + ms.length + "</b>" + esc(tx("metasc")) + "</span></div>";
        if (!total) return h + '<p dir="auto" class="lapiz">' + esc(tx("sinpasos")) + "</p>";
        var X = function (j) { return 4 + j * 7.6; }, Y = function (v) { return 62 - v * 52; }, s = 0, pts = [[X(0), Y(0)]]; for (i = 0; i < m; i++) { s += porMes[i]; pts.push([X(i + 1), Y(P1 * s / total)]); }
        var u1 = pts[pts.length - 1], lin = pts.map(function (q) { return q[0].toFixed(1) + " " + q[1].toFixed(1); }).join("L"), fin = [X(12), Y(1)], pc = Math.round(P1 * 100);
        return h + '<svg class="asc" viewBox="0 0 100 72" role="img" aria-label="' + esc(tx("ascenso") + ": " + pc + " %") + '"><path d="M4 10H96" class="r"/><text x="4" y="8">100 %</text><path d="M' + lin + "L" + u1[0].toFixed(1) + ' 62L4 62Z" class="a"/>' + (P1 < 1 && m < 12 ? '<path d="M' + u1.join(" ") + "L" + fin.join(" ") + '" class="r"/>' : "") + '<path d="M4 62H96" class="s"/><path d="M' + lin + '" class="l"/><path d="M' + u1[0] + " " + u1[1] + "v-8l" + (u1[0] > 85 ? -6 : 6) + ' 2.4-' + (u1[0] > 85 ? -6 : 6) + ' 2.4" class="b"/><text x="' + (u1[0] > 85 ? u1[0] - 8 : u1[0] + 8) + '" y="' + (u1[1] - 4) + '" class="v" text-anchor="' + (u1[0] > 85 ? "end" : "start") + '">' + pc + " %</text>" +
          porMes.map(function (_, j) { return '<text x="' + (X(j) + 3.8) + '" y="69" text-anchor="middle">' + esc(fmt(new Date(+anioC, j, 1), { month: "narrow" })) + "</text>"; }).join("") + '</svg><p class="nota">' + esc(tx("ascensod")) + "</p>";
      },
      cumbre4: function (p) {
        var l = delAnio().filter(function (m) { return avance(m) >= 1; }).map(function (m) { return [m.t, anioC]; }).concat(coronados().map(function (h) { return [h.t, fmt(deIso(h.f), { day: "numeric", month: "long" })]; })).concat(mensuales(anioC).filter(function (q) { return q.m.p >= 1; }).map(function (q) { return [q.m.t, may(fmt(deIso(q.k + "-01"), { month: "long" }))]; }).reverse());
        var r = D.recuerdos.filter(function (q) { return (q.f || "").slice(0, 4) === anioC && (q.o === "CUMBRE" || q.o === "LOGRO") && q.fotos && q.fotos.length; }).pop(), n = 0, cab = (r ? 58 : 96) + ((NO[claveNota(p)] || "").trim() ? 0 : 13), h = "<h3>" + esc(tx("coronado")) + "</h3>";
        if (r) { var c = caber(r.fotos[0], 66, 42); h += '<div class="fts" style="margin-top:' + "calc(var(--u)*2)" + '">' + foto(r, r.fotos[0], c[0], c[1]) + "</div>"; }
        if (!l.length) return h + (r ? "" : '<p dir="auto" class="lapiz">' + esc(tx("sincoronar")) + "</p>");
        // Un logro se lee completo: si es largo ocupa varios renglones, con la fecha debajo
        while (n < l.length) { var lar = l[n][0].length; cab -= lar > 15 ? Math.min(5, Math.ceil(lar / 25)) * 7.6 + 7 : 9.6; if (cab < 0 && n) break; n++; }
        return h + '<ul class="cor">' + l.slice(0, n).map(function (q) { var larga = q[0].length > 15; return "<li" + (larga ? ' class="larga"' : "") + ">" + PICO + mano(q[0], larga ? 5 : 1) + "<small>" + esc(q[1]) + "</small></li>"; }).join("") + "</ul>" + (l.length > n ? '<p class="nota">+ ' + (l.length - n) + "</p>" : "");
      },
      dia: function (p) {
        var f = p.k, d = deIso(f), x = D.dias[f] || {}, rs = REC[f] || [], ft = []; rs.forEach(function (r) { (r.fotos || []).forEach(function (q) { ft.push([r, q]); }); });
        var h = '<div class="dia-c"><b>' + d.getDate() + "</b><span>" + esc(may(fmt(d, { weekday: "long" }))) + "<small>" + esc(may(fmt(d, { month: "long", year: "numeric" }))) + "</small></span></div>", n = 12, pasos = ((D.meses[f.slice(0, 7)] || {}).metas || []).filter(function (m) { return (m.d || []).indexOf(d.getDate()) >= 0; }), tit = rs.filter(function (r) { return r.t || r.n; }).map(function (r) { return [r.t, r.n].filter(Boolean).join(". "); }).join("\n");
        var s = [["", x.v], ["", tit], [tx("aprendizaje"), x.a], [tx("gratitud"), x.g]].filter(function (q) { return q[1] && String(q[1]).trim(); }), cu = s.filter(function (q) { return q[0]; }).length;
        var pide = s.map(function (q) { return String(q[1]).split("\n").reduce(function (t, r) { return t + Math.max(1, Math.ceil(r.length / (/[\u3000-\u9fff\uac00-\ud7af]/.test(r) ? 16 : LETRAS[letraDe(p)]))); }, 0); }), largo = pide.reduce(function (a, b) { return a + b; }, cu);
        if (ft.length) {
          var c1 = caber(ft[0][1], ft.length > 1 ? 44 : 60, largo > 4 ? 34 : 44), fila = foto(ft[0][0], ft[0][1], c1[0], c1[1], nuevo === ft[0][0].id);
          if (ft.length > 1) { var c2 = caber(ft[1][1], 33, 32); fila += foto(ft[1][0], ft[1][1], c2[0], c2[1], nuevo === ft[1][0].id); }
          h += '<div class="fts">' + fila + "</div>"; n = largo > 4 ? 7 : 6;
        }
        // A qué meta y a qué cumbre aportó este día
        if (pasos.length) { h += '<div class="hilos">' + pasos.slice(0, 2).map(function (m, i) { var a = anual(m.m); return sube([m.t, a && (a.c || a.t)].concat(i && pasos.length > 2 ? ["+" + (pasos.length - 2)] : []).filter(Boolean)); }).join("") + "</div>"; n -= 1; }
        // Los renglones que hay se reparten: a cada texto lo que pide, y si no alcanza se recorta el más largo (completo en «Escribir»)
        if (imprimiendo) pide = pide.map(function () { return 999; });
        else while (pide.reduce(function (a, b) { return a + b; }, cu) > n && Math.max.apply(0, pide) > 1) pide[pide.indexOf(Math.max.apply(0, pide))]--;
        h += '<div class="rayas">' + (s.length ? s.map(function (q, i) { return (q[0] ? "<h4>" + esc(q[0]) + "</h4>" : "") + mano(q[1], pide[i], nuevo === f ? "tinta" : ""); }).join("") : '<button type="button" dir="auto" class="lapiz" data-escribir="' + f + '">' + esc(tx(f === D.hoy ? "paso" : "pasoantes")) + "</button>") + "</div>";
        return h + '<div class="pg-pie"><span><button type="button" data-escribir="' + f + '">' + I.pluma + esc(tx("escribir")) + "</button>" + (op.alFoto ? '<button type="button" data-nueva="' + f + '">' + I.foto + esc(tx("foto")) + "</button>" : "") + "</span></div>";
      },
      /* La agenda del día: lo que se anotó en «Tu día», escrito en el papel. Solo se lee; se cambia en «Tu día». */
      agd: function (p) {
        var f = p.k, d = deIso(f), a = (D.dias[f] || {}).ag || {}, pl = planAg(f), pg = pl.pags[p.n || 0] || pl.pags[0], sig = (p.n || 0) > 0;
        var h = '<div class="dia-c"><b>' + d.getDate() + "</b><span>" + esc(may(fmt(d, { weekday: "long" }))) + "<small>" + esc(tx("agenda")) + (sig ? " · " + esc(tx("continua")) : "") + " · " + esc(fmt(d, { month: "long", year: "numeric" })) + "</small></span></div>";
        h += '<div class="ag" style="--g:' + pg.g.toFixed(3) + ";--gf:" + Math.max(0.74, pg.g).toFixed(3) + '">';
        if (!sig && a.i) h += "<h4>" + esc(tx("intencion")) + "</h4>" + mano(a.i, pl.li);
        if (!sig && pl.top.length) h += "<h4>" + esc(tx("cumbresdia")) + '</h4><ol class="ag-top">' + pl.top.map(function (q, i) { return '<li class="' + (q.h ? "si" : "") + '"><i>' + (q.h ? "✓" : i + 1) + '</i><span dir="auto">' + esc(q.t) + "</span></li>"; }).join("") + "</ol>";
        var xs = pl.act.slice(pg.desde, pg.desde + pg.n);
        if (xs.length) h += "<h4>" + esc(tx("actividades")) + (sig ? " · " + esc(tx("continua")) : "") + '</h4><ul class="ag-act' + (pg.cols === 2 ? " dos" : "") + '"' + (pg.cols === 2 ? ' style="--filas:' + Math.ceil(xs.length / 2) + '"' : "") + ">" + xs.map(function (q) { return '<li class="' + (q[2] ? "si" : "") + '"><time>' + esc(q[0]) + '</time><span dir="auto">' + esc(q[1]) + "</span>" + (q[2] ? "<i>✓</i>" : "") + "</li>"; }).join("") + "</ul>";
        h += "</div>" + (!sig && pl.nota ? '<div class="ag-nota">' + mano(pl.nota, pl.lnN, "nl") + "</div>" : "") + (!sig && pl.pie.length ? '<div class="ag-pie">' + pl.pie.join("") + "</div>" : "");
        // El lápiz: cambiar la agenda (y escribir una nota) sin salir del cuaderno; lo mismo queda en «Tu día»
        return h + (!imprimiendo && op.alAgenda ? '<div class="pg-pie"><span><button type="button" data-agenda="' + f + '">' + I.pluma + esc(tx("escribir")) + "</button></span></div>" : "");
      },
      blanca: function () { return '<div class="rayas"></div>'; },
      mes1: function (p) {
        var a = +p.k.slice(0, 4), m = +p.k.slice(5), n = new Date(a, m, 0).getDate(), ini = (new Date(a, m - 1, 1).getDay() + 6) % 7, h = "", i;
        for (i = 0; i < 7; i++) h += "<span>" + esc(fmt(new Date(2024, 0, 1 + i), { weekday: "narrow" })) + "</span>";
        for (i = 0; i < ini; i++) h += "<em></em>";
        for (i = 1; i <= n; i++) { var f = p.k + "-" + dos(i), e = escrito(f) || tieneAg(f), r = REC[f]; h += f > D.hoy ? "<em>" + i + "</em>" : '<button type="button" data-dia="' + f + '" class="' + (e || r ? "" : "v") + (r ? " f" : "") + '" style="' + (e || r || f === D.hoy ? "" : "text-decoration:none;color:#75665A") + '" aria-label="' + esc(fmt(deIso(f), { day: "numeric", month: "long" })) + (e || r ? ", " + esc(tx("escrito")) : "") + '">' + i + "</button>"; }
        var ft = []; D.recuerdos.forEach(function (r) { if ((r.f || "").slice(0, 7) === p.k && r.fotos && r.fotos[0]) ft.push(r); }); ft = ft.slice(0, 3);
        return "<h2>" + esc(may(fmt(new Date(a, m - 1, 1), { month: "long" }))) + " <small>" + a + '</small></h2><div class="cal">' + h + "</div>" + (ft.length && ini + n <= 35 && !(NO["mes1:" + p.k] || "").trim() ? '<div class="fts">' + ft.map(function (r) { return foto(r, r.fotos[0], 24, 20); }).join("") + "</div>" : "");
      },
      mes2: function (p) {
        var x = D.meses[p.k] || {}, ms = (x.metas || []).slice(0, 5), h = "";
        if (ms.length) h += "<h3>" + esc(tx("metas")) + "</h3>" + ms.map(function (q) { var v = q.p == null ? null : Math.round(Math.max(0, Math.min(1, q.p)) * 100); return '<div class="mt"><div><span>' + esc(q.t) + "</span>" + (v == null ? "" : "<span>" + v + " %</span>") + "</div>" + sube(hilo(q)) + (v == null ? "" : barra(v)) + "</div>"; }).join("");
        var s = [[tx("logros"), x.logros], [tx("agradecido"), x.agradecido]].filter(function (q) { return q[1] && q[1].trim(); }), l = Math.max(2, Math.floor((13 - ms.reduce(function (s, q) { return s + (hilo(q).length ? 1.75 : 1.25); }, 0)) / Math.max(1, s.length)) - 1);
        if (imprimiendo) return h + (s.length ? renglones(s) : "");
        if (!ms.length && !s.length) return '<p dir="auto" class="lapiz">' + esc(tx("vaciomes")) + "</p>";
        return h + s.map(function (q) { return "<h3>" + esc(q[0]) + "</h3>" + mano(q[1], l); }).join("");
      },
      anio1: function (p) {
        var h = "";
        for (var m = 1; m <= 12; m++) { var ym = p.k + "-" + dos(m), n = new Date(+p.k, m, 0).getDate(), ini = (new Date(+p.k, m - 1, 1).getDay() + 6) % 7, s = "", i;
          for (i = 0; i < ini; i++) s += '<s class="v"></s>'; for (i = 1; i <= n; i++) { var f = ym + "-" + dos(i); s += escrito(f) || REC[f] ? '<s class="si"></s>' : "<s></s>"; }
          h += '<button type="button" data-mes="' + ym + '"' + (P.mes.some(function (q) { return q.k === ym; }) ? "" : " disabled") + ">" + esc(may(fmt(new Date(+p.k, m - 1, 1), { month: "long" }))) + "<p>" + s + "</p></button>"; }
        return "<h2>" + p.k + '</h2><div class="mns">' + h + "</div>";
      },
      anio2: function (p) {
        var x = D.anios[p.k] || {}, nd = P.dia.filter(function (q) { return q.k && q.k.slice(0, 4) === p.k && (escrito(q.k) || REC[q.k]); }).length, ft = D.recuerdos.filter(function (r) { return (r.f || "").slice(0, 4) === p.k && r.fotos && r.fotos.length; }), nf = ft.reduce(function (s, r) { return s + r.fotos.length; }, 0);
        var h = '<div class="cif"><span><b>' + nd + "</b>" + esc(tx("ndias")) + "</span><span><b>" + nf + "</b>" + esc(tx("nfotos")) + "</span></div>";
        if (ft.length) { var r = ft.filter(function (q) { return q.o === "CUMBRE" || q.o === "LOGRO"; }).pop() || ft[ft.length - 1], c = caber(r.fotos[0], 70, 40); h += '<div class="fts" style="margin-top:0">' + foto(r, r.fotos[0], c[0], c[1]) + "</div>"; }
        var s = [[tx("mejor"), x.mejor], [tx("sigue"), x.sigue]].filter(function (q) { return q[1] && q[1].trim(); });
        if (imprimiendo) return h + (s.length ? renglones(s) : "");
        return h + (s.length ? s.map(function (q) { return "<h3>" + esc(q[0]) + "</h3>" + mano(q[1], ft.length ? 2 : 4); }).join("") : '<p dir="auto" class="lapiz">' + esc(tx("vacioanio")) + "</p>");
      },
      hoja: function (p) { return '<div class="hoja-alb" data-n="' + p.n + '"></div>'; },
      mas: function () { return '<div class="mas"><h3>' + esc(tx("masrec")) + "</h3>" + (op.alFoto ? '<button type="button" class="arm" data-mas="foto">' + esc(tx("agfoto")) + "</button>" : "") + (op.alCrear ? '<button type="button" class="arm" data-mas="texto">' + esc(tx("esrec")) + "</button>" : "") + (op.alPortada && AL[anioC] && AL[anioC].d && !AL[anioC].d.carta ? '<button type="button" class="arm" data-carta>' + esc(tx("carta")) + "</button>" : "") + "</div>"; },
      espera: function () { return '<p dir="auto" class="lapiz" role="status">' + esc(tx("preparando")) + "</p>"; },
      portada: function () { return LOGO + "<h2>" + esc(tx("titulo")) + "<br><small>" + (D.nombre ? esc(D.nombre) + "<br>" : "") + anioC + "</small></h2>"; },
      guarda: function () { var b = anioC, q = SU && AL[SU] && AL[SU].d; return LOGO + "<h2>" + esc(tx("album")) + "<br><small>" + (D.nombre ? esc(D.nombre) + "<br>" : "") + esc(SU ? (q && q.titulo) || "" : b) + "</small></h2>" + (op.alAlbum ? '<span class="arms">' + (conAlbum() ? "" : '<button type="button" class="arm" data-revista="' + b + '">' + esc(tx("revista")) + "</button>") + '<button type="button" class="arm" data-diseno>' + esc(tx("edpag")) + '</button><button type="button" class="arm" data-armar>' + esc(tx("armar")) + "</button></span>" : ""); },
      sinfotos: function () { return '<p dir="auto" class="lapiz">' + esc(tx("sinfotos")) + "</p>" + (op.alCrear ? G.mas() : op.alFoto ? '<div class="pg-pie"><button type="button" data-nueva="' + hoyC() + '">' + I.foto + esc(tx("foto")) + "</button></div>" : ""); },
      album: function (p) { return p.x.map(function (q) { var c = caber(q[1], 80, p.x.length > 1 ? 40 : 78); return "<figure>" + foto(q[0], q[1], c[0], c[1]) + "<figcaption>" + (q[0].t || q[0].n ? mano(q[0].t || q[0].n, 1) : "") + "<small>" + esc(fmt(deIso(q[0].f), { day: "numeric", month: "long", year: "numeric" })) + "</small></figcaption></figure>"; }).join("") + (op.alAlbum && !imprimiendo ? '<div class="pg-pie"><span><button type="button" data-diseno>' + I.hojas + esc(tx("edpag")) + '</button><button type="button" data-revista="' + p.x[0][0].f.slice(0, 4) + '">' + I.libro + esc(tx("revistac")) + "</button></span></div>" : ""); }
    };
    function pagina(i, lado) {
      var L = P[vista], p = L[i], k = vista + i; if (cache[k]) { cache[k].className = cache[k].className.replace(/^pg [di]/, "pg " + lado); return cache[k]; }
      var e = el("pg " + lado + (p ? ({ album: " alb-p", guarda: " guarda", hoja: " hj-alb", portada: " guarda" }[p.t] || "") + " l-" + letraDe(p) + claseHoja(p) : ""), p ? cuerpoDe(p) : ""); if (p && p.t === "hoja") montarHoja(e); hidratar(e); e.dataset.pi = i; return (cache[k] = e);
    }
    function reverso() { return el("pg i"); }

    /* ---------- Medidas ---------- */
    function medir() {
      var aw = R.clientWidth, ah = R.clientHeight; una = aw < 760 || aw < ah * .95;
      var alto = ah - (una ? 158 : 162), ancho = una ? aw - 30 : (aw - 90) / 2; W = Math.floor(Math.min(ancho, alto / 1.36)); H = Math.floor(W * 1.36); u = W / 100; sx = una ? 0 : W;
      R.style.setProperty("--u", u + "px"); var tot = una ? W : 2 * W;
      libro.style.cssText = "width:" + tot + "px;height:" + H + "px;left:" + (aw - tot) / 2 + "px;top:" + Math.round((ah - H) / 2 + (una ? 8 : 6)) + "px";
      hojas.className = "cu-hojas" + (una ? " una" : ""); hi.style.cssText = una ? "display:none" : "left:0;width:" + W + "px"; hd.style.cssText = "left:" + sx + "px;width:" + W + "px";
      base.style.inset = -1.5 * u + "px " + -2.2 * u + "px " + -1.5 * u + "px " + (una ? -.8 : -2.2) * u + "px"; tabs.style.left = sx + 5 * u + "px"; tabs.style.right = "auto"; cinta.style.left = (una ? 10 : 97) * u + "px";
      tapa.style.cssText = "left:" + sx + "px;top:" + -1.5 * u + "px;width:" + 102.2 * u + "px;height:" + (H + 3 * u) + "px"; portada();
    }
    function portada() {
      libro.classList.toggle("cerrado", cerrado); tapa.style.transform = cerrado ? "" : "rotateY(-180deg)"; tapa.style.visibility = ""; libro.style.transform = cerrado && !una ? "translateX(" + -W / 2 + "px)" : "";
      base.style.left = (cerrado && !una ? W : una ? -.8 * u : -2.2 * u) + "px";
      var esA = vista === "album", nomB = tx(esA ? "ptit" : "color"); base.className = "cu-base t-" + colorLibro(); tapa.querySelector(".fr").className = "fr t-" + colorLibro() + (esA ? " alb" : ""); tapa.querySelector(".fr").innerHTML = esA ? rotuloAlbum(deAlbum(AL[anioC], anioC)) : rotulo(anioC); tapa.setAttribute("aria-label", tx(esA ? "abrira" : "abrir"));
      co.title = nomB; co.setAttribute("aria-label", nomB); co.lastChild.textContent = nomB; R.classList.toggle("shut", cerrado); x.innerHTML = (cerrado ? I.x : I.libro) + "<span>" + esc(tx(cerrado ? "salir" : "cerrar")) + "</span>"; x.setAttribute("aria-label", tx(cerrado ? "salir" : "cerrarc")); x.title = tx(cerrado ? "salir" : "cerrarc"); bru.hidden = !brujula(); if (cerrado) acomodar();
    }
    /** Cerrado: el cuaderno a un lado y la Brújula al otro (en el teléfono, arriba y abajo). */
    function acomodar() {
      var aw = R.clientWidth, ah = R.clientHeight - est.offsetHeight, L0 = libro.offsetLeft, T0 = libro.offsetTop, B, k, bx, by, lx, ly;
      if (una) { B = brujula() ? Math.min(aw - 32, ah * .5, 460) : 0; var libre = ah - B - 88; k = Math.min(1, libre / (H + 4 * u), .8); lx = (aw - 101 * u * k) / 2; ly = 60 + (libre - H * k) / 2; bx = (aw - B) / 2; by = ah - B - 12; }
      else { var sep = Math.max(36, aw * .045); B = brujula() ? Math.min(H, ah - 88, aw - 80 - sep - W * .72) : 0; if (!B) sep = 0; k = Math.min(1, (aw - 72 - sep - B) / (102.2 * u), (ah - 88) / (H + 3 * u)); var tot = 102.2 * u * k + sep + B; lx = (aw - tot) / 2; ly = (ah - H * k) / 2 + 20; bx = lx + 102.2 * u * k + sep; by = (ah - B) / 2 + 20; }
      libro.style.transformOrigin = "0 0"; libro.style.transform = "translate(" + (lx - L0 - sx * k) + "px," + (ly - T0) + "px) scale(" + k + ")"; bru.style.cssText = "left:" + bx + "px;top:" + by + "px;width:" + B + "px;height:" + B + "px;--b:" + B / 100 + "px";
    }
    var COL = ["#7A4A6B", "#6B2A1A", "#6B5530", "#3F7A4A", "#2F6F7A", "#4A5E7A", "#8E3B26", "#5C4A8A"];   // CON, TRA, VAL, EVO, VOZ, CAM, VOL, MAE
    function brujula() { return SU ? null : D.brujulas[anioC] || D.brujulas[""] || null; }
    /** El estante: los cuadernos de cada año, del más antiguo al de hoy. */
    function pintarEstante() {
      if (SU) return;
      var as = aniosConAlgo(); if (as.indexOf(anioC) < 0) as.push(anioC); for (var a = +as.slice().sort()[0] - 1; masViejo && a >= masViejo; a--) as.push(String(a)); as.sort(); var otro = +as[0] - 1;
      est.innerHTML = '<div><button type="button" class="mas" data-otro="' + otro + '" aria-label="' + esc(tx("otroanio") + ": " + otro) + '" title="' + esc(tx("otroanio")) + '"><b>+</b><span>' + otro + "</span></button>" + as.map(function (a) { return '<button type="button" class="t-' + colorDe(a) + '" data-cuaderno="' + a + '" aria-label="' + esc(tx("titulo") + " " + a) + '"' + (a === anioC && vista !== "album" ? ' aria-current="true"' : "") + "><span>" + a + "</span></button>" + (hayAlbum(a) ? '<button type="button" class="ea t-' + colorAlb(a) + '" data-album="' + a + '" title="' + esc(tx("album") + " " + a) + '" aria-label="' + esc(tx("album") + " " + a) + '"' + (a === anioC && vista === "album" ? ' aria-current="true"' : "") + ">" + I.foto + "<span>" + a + "</span></button>" : ""); }).join("") + "</div>";
      var y = est.querySelector("[aria-current]"); if (!y) return; est.scrollLeft = y.offsetLeft - (est.clientWidth - y.offsetWidth) / 2;
    }
    /** Saca del estante el cuaderno de otro año. */
    function cambiarAnio(a) {
      if (aire || a === anioC) return; anioC = a; cache = {}; P = listas(); vista = "cumbre"; pos = { cumbre: 0, dia: P.dia.length - 1, mes: P.mes.length - 2, anio: 0, album: 0 }; pintarBrujula(); pintarEstante(); portada(); if (!cerrado) tapa.style.visibility = "hidden"; pintar();
      llegar();
    }
    /** El libro recién sacado del estante sube a su lugar. */
    function llegar() {
      if (cerrado && !quieto && tapa.animate) [tapa, base, hojas].forEach(function (z) { z.animate([{ translate: "0 " + 9 * u + "px", opacity: 0 }, { translate: "0 0", opacity: 1 }], { duration: 420, easing: "cubic-bezier(.2,0,0,1)" }); });
    }
    /** Pone sobre la mesa el Álbum de un año, o el cuaderno, sin abrirlo. */
    function sacarLibro(a, alb) {
      if (aire) return; if (a !== anioC) cambiarAnio(a); else if ((vista === "album") === alb) return abrirTapa();
      vista = alb ? "album" : "cumbre"; cache = {}; pintar(); pintarEstante(); portada(); llegar();
    }
    /** La portada del Álbum: título, subtítulo, foto y color, viendo cómo queda. */
    function elegirPortada() {
      var a = anioC, x = AL[a], p = deAlbum(x, a), antes = { ti: p.ti, su: p.su, k: p.f ? p.f.k || "?" : "", c: colorAlb(a) }, editable = !!(op.alPortada && x && x.d), fs = [], ya = {};
      if (editable) (x.d.recuerdos || []).forEach(function (q) { (q.fotos || []).forEach(function (f) { if (f.k && !ya[f.k]) { ya[f.k] = 1; fs.push(f); } }); });
      var v = velo('<form class="cu-nota cu-port" tabindex="-1" role="dialog" aria-label="' + esc(tx("ptit")) + '"><h2>' + esc(tx("ptit")) + '</h2><div class="vis"><span class="mini"></span></div>' +
        (editable ? "<label>" + esc(tx("titulot")) + '<input name="ti" maxlength="60" autocomplete="off" value="' + esc(p.ti) + '"></label><label>' + esc(tx("subt")) + '<input name="su" maxlength="60" autocomplete="off" value="' + esc(p.su) + '"></label><p class="et">' + esc(tx("pfoto")) + '</p><fieldset class="pfs"><label><input type="radio" name="f" value=""' + (antes.k ? "" : " checked") + '><i class="lg" title="' + esc(tx("sinf")) + '"><b></b></i><span class="ocu">' + esc(tx("sinf")) + "</span></label>" +
          fs.map(function (f, i) { return '<label><input type="radio" name="f" value="' + i + '"' + (f.k === antes.k ? " checked" : "") + '><i><img alt="" loading="lazy" src="' + esc(f.src) + '"></i><span class="ocu">' + esc(tx("foto") + " " + (i + 1)) + "</span></label>"; }).join("") + "</fieldset>" : "") +
        '<p class="et">' + esc(tx("color")) + '</p><fieldset class="cols">' + TAPAS.map(function (c) { return '<label><input type="radio" name="c" value="' + c + '"' + (c === antes.c ? " checked" : "") + '><i class="t-' + c + '"></i><span>' + esc(tx("c_" + c)) + "</span></label>"; }).join("") + '</fieldset><div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "form");
      var F = v.querySelector("form"), mini = v.querySelector(".mini"), ver = function () {
        var f = F.elements.f && F.elements.f.value !== "" ? fs[+F.elements.f.value] : null; if (editable) { p.ti = F.elements.ti.value.trim(); p.su = F.elements.su.value.trim(); if (F.dataset.foto) p.f = f ? { src: f.src, w: f.w || 4, h: f.h || 3, k: f.k, vo: f.vo, fil: raiz.AlbumSR.filtroFoto(f) } : null; }
        mini.className = "mini t-" + F.elements.c.value; mini.innerHTML = rotuloAlbum(p); };
      ver(); F.oninput = function (e) { if (e.target.name === "f") F.dataset.foto = "1"; ver(); }; v.querySelector(".no").onclick = v.cerrar;
      F.onsubmit = function (e) {
        e.preventDefault(); var o = {}, c = F.elements.c.value, k = F.dataset.foto ? (p.f ? p.f.k : "") : antes.k; if (editable) { if (p.ti !== antes.ti) o.ti = p.ti; if (p.su !== antes.su) o.su = p.su; if (k !== antes.k) o.tapa = k; }
        if (c !== antes.c) { if (SU) { o.ct = c; if (x && x.d) x.d.color = c; } else { tapas[a + "a"] = c; if (x && x.d) x.d.tapas = tapasTexto(); if (op.alTapa) op.alTapa(tapasTexto()); } }
        // Se ve de una vez; los datos guardados llegan después
        if (Object.keys(o).length) { if (o.ti) x.d.titulo = o.ti; if (o.su) x.d.subtitulo = o.su; if ("tapa" in o) x.d.portadaFoto = o.tapa ? fs.filter(function (f) { return f.k === o.tapa; })[0] : null; rehacer(x); op.alPortada(a, o); }
        v.cerrar(); cache = {}; refrescar(); portada(); if (!cerrado) tapa.style.visibility = "hidden";
      };
    }
    function tapasTexto() { return Object.keys(tapas).sort().map(function (a) { return a + ":" + tapas[a]; }).join(","); }
    function elegirColor() {
      if (vista === "album") return elegirPortada();
      var antes = tapas[anioC], antesN = nomTapa, guardada = false, pon = function (c) { if (c) tapas[anioC] = c; else delete tapas[anioC]; pintarEstante(); portada(); if (!cerrado) tapa.style.visibility = "hidden"; };
      var v = velo('<form class="cu-nota" role="dialog" aria-label="' + esc(tx("color")) + '"><h2>' + esc(tx("color")) + "</h2><p>" + esc(tx("titulo")) + " " + anioC + '</p><fieldset class="cols">' + TAPAS.map(function (c) { return '<label><input type="radio" name="c" value="' + c + '"' + (c === colorDe(anioC) ? " checked" : "") + '><i class="t-' + c + '"></i><span>' + esc(tx("c_" + c)) + "</span></label>"; }).join("") + "</fieldset>" + (op.alNombre ? "<label>" + esc(tx("nombret")) + '<input name="nom" maxlength="40" autocomplete="off" value="' + esc(nomTapa || D.nombre) + '"></label>' : "") + '<div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "input:checked");
      var quitar = v.cerrar, nm = v.querySelector("[name=nom]"); v.cerrar = function () { quitar(); if (!guardada) { nomTapa = antesN; pon(antes); } }; if (nm) nm.oninput = function () { nomTapa = nm.value.trim() === D.nombre ? "" : nm.value.trim(); portada(); if (!cerrado) tapa.style.visibility = "hidden"; };
      v.querySelector("form").onchange = function (e) { if (e.target.name === "c") pon(e.target.value); }; v.querySelector(".no").onclick = v.cerrar;
      v.querySelector("form").onsubmit = function (e) { e.preventDefault(); guardada = true; pon(v.querySelector("input:checked").value); if (op.alNombre && nomTapa !== antesN) op.alNombre(nomTapa); if (op.alTapa) op.alTapa(tapasTexto()); v.cerrar(); };
    }
    function pintarBrujula() {
      var b = brujula(); if (!b) return; b.cumbre = b.cumbre || ""; var cs = (b.camps || []).map(function (c, i) { return '<span class="c" style="--c:' + COL[i] + '"><small>' + esc(c.n) + '</small><b dir="auto" class="mano">' + esc(c.t || "") + "</b>" + (c.t ? '<i style="--p:' + Math.round(c.p || 0) + '%"></i><em>' + Math.round(c.p || 0) + " %</em>" : "") + "</span>"; });
      cs.splice(4, 0, '<span class="c cum"><small>' + esc(tx("cumbre")) + '</small><b dir="auto" class="mano" style="--k:' + (b.cumbre.length > 90 ? .62 : b.cumbre.length > 55 ? .74 : b.cumbre.length > 32 ? .88 : 1.05) + ";--l:" + (b.cumbre.length > 55 ? 7 : 5) + '">' + esc(b.cumbre || tx("sincumbre")) + "</b></span>");
      bru.innerHTML = cs.join(""); bru.setAttribute("aria-label", tx("abrirb") + (b.cumbre ? ": " + b.cumbre : "")); bru.title = tx("abrirb");
    }
    function pintar() {
      var L = P[vista], i = pos[vista]; i = Math.max(0, Math.min(i, L.length - 1)); if (!una) i -= i % 2; pos[vista] = i;
      hd.replaceChildren(pagina(una ? i : i + 1, "d")); if (!una) hi.replaceChildren(pagina(i, "i")); base.className = "cu-base t-" + colorLibro(); mandos(); if (vista === "album") pedirAlbum();
    }
    function mandos() {
      var L = P[vista], i = pos[vista], p = L[i], q = L[una ? i : Math.min(i + 1, L.length - 1)], n = una ? 1 : 2, t = "";
      if (vista === "cumbre") t = tx("cumbre") + " · " + anioC; else if (vista === "dia") { if (q !== p && p.k) t = fmt(deIso(p.k), { day: "numeric", month: "short" }) + " – " + fmt(deIso(q.k), { day: "numeric", month: "short", year: "numeric" }); else t = fmt(deIso(q.k), { day: "numeric", month: "long", year: "numeric" }); }
      else if (vista === "mes") t = may(fmt(deIso(p.k), { month: "long", year: "numeric" })); else if (vista === "anio") t = p.k; else t = (Math.floor(i / n) + 1) + " / " + Math.ceil(L.length / n);
      pie.children[1].textContent = t; pie.classList.toggle("alb", vista === "album"); pie.children[0].disabled = i <= 0; pie.children[2].disabled = i + n >= L.length;
      var v = L.length > n ? i / (L.length - n) : .5; ci.style.width = una ? 0 : (.5 + 1.1 * v) * u + "px"; cd.style.width = (.5 + 1.1 * (1 - v)) * u + "px";
      [].forEach.call(tabs.children, function (b) { b.setAttribute("aria-selected", b.dataset.v === vista); });
    }
    function cerrarTapa() { if (cerrado || aire) return; tapa.style.visibility = ""; void tapa.offsetWidth; cerrado = true; pintarBrujula(); pintarEstante(); portada(); x.focus({ preventScroll: true }); }
    function abrirTapa() { if (!cerrado) return; cerrado = false; portada(); setTimeout(function () { if (!cerrado) tapa.style.visibility = "hidden"; }, quieto ? 0 : 960); R.focus({ preventScroll: true }); }

    /* ---------- Pasar la página: el papel se dobla de verdad ----------
     * La punta tomada (C) va a donde está el dedo (Q). El doblez es la línea que queda justo en medio de las dos: lo que
     * está del lado de C se refleja sobre ella y muestra el revés de la hoja, que es la página que sigue. */
    function cortar(pol, n, k, s) {
      var o = []; pol.forEach(function (a, i) { var b = pol[(i + 1) % pol.length], fa = s * (a[0] * n[0] + a[1] * n[1] - k), fb = s * (b[0] * n[0] + b[1] * n[1] - k);
        if (fa >= 0) o.push(a); if ((fa >= 0) !== (fb >= 0)) { var t = fa / (fa - fb); o.push([a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t]); } }); return o;
    }
    function css(p) { return p.length < 3 ? "polygon(0 0,0 0,0 0)" : "polygon(" + p.map(function (q) { return q[0].toFixed(1) + "px " + q[1].toFixed(1) + "px"; }).join() + ")"; }
    function doblar() {
      var a = aire, s = a.dir, q = a.q, cv = a.cv, r;
      [[cv, W], [H - cv, Math.hypot(W, H)]].forEach(function (z) { var du = q[0], dv = q[1] - z[0]; r = Math.hypot(du, dv); if (r > z[1]) { q[0] = du * z[1] / r; q[1] = z[0] + dv * z[1] / r; } });   // el papel no estira
      var c = [sx + s * W, cv], p = [sx + s * q[0], q[1]], dx = p[0] - c[0], dy = p[1] - c[1], d = Math.hypot(dx, dy), hay = d > 1;
      aVue.style.visibility = aSom.style.visibility = aLuz.style.visibility = hay ? "" : "hidden"; if (!hay) { aAct.style.clipPath = ""; return; }
      var n = [dx / d, dy / d], m = [(c[0] + p[0]) / 2, (c[1] + p[1]) / 2], k = m[0] * n[0] + m[1] * n[1], x2 = sx + s * W, hoja = [[sx, 0], [x2, 0], [x2, H], [sx, H]];
      var queda = cortar(hoja, n, k, 1), alza = cortar(hoja, n, k, -1), cae = alza.map(function (z) { var e = 2 * (z[0] * n[0] + z[1] * n[1] - k); return [z[0] - e * n[0], z[1] - e * n[1]]; });
      aAct.style.clipPath = css(queda); aSom.style.clipPath = css(alza); aLuz.style.clipPath = css(cae); aVue.style.clipPath = css(alza.map(function (z) { return [2 * sx - z[0], z[1]]; }));
      var xx = 1 - 2 * n[0] * n[0], xy = -2 * n[0] * n[1], yy = 1 - 2 * n[1] * n[1];
      aVue.style.transform = "matrix(" + [-xx, -xy, xy, yy, xx * 2 * sx + 2 * k * n[0], xy * 2 * sx + 2 * k * n[1]].join() + ")";
      var av = (W - q[0]) / (2 * W), fz = Math.min(1, d / (W * .2)) * Math.min(1, (1 - av) / .12), lg = 2 * (W + H), an = Math.atan2(n[1], n[0]), hondo = 1; cae.forEach(function (z) { hondo = Math.max(hondo, z[0] * n[0] + z[1] * n[1] - k); });
      [[aLuz, hondo, an], [aSom, Math.min(W * .4, d * .3 + W * .03), an + Math.PI]].forEach(function (z) { z[0].firstChild.style.cssText = "left:" + m[0] + "px;top:" + (m[1] - lg / 2) + "px;width:" + z[1] + "px;height:" + lg + "px;transform:rotate(" + z[2] + "rad)"; z[0].style.opacity = fz; });
    }
    /** Levanta una hoja. En el teléfono se ve una sola página: volver es desdoblar la anterior desde el lomo. */
    function levantar(dir, cv, destino) {
      if (aire || cerrado) return null; var n = una ? 1 : 2, i = pos[vista], j = destino == null ? i + dir * n : destino; if (j < 0 || j >= P[vista].length || j === i) return null; if (!una) j -= j % 2;
      var a = aire = { cv: cv, j: j, vuelve: una && dir < 0 }, act, rev, deb;
      if (una) { a.dir = 1; act = a.vuelve ? pagina(j, "d") : hd.firstChild; deb = a.vuelve ? hd.firstChild : pagina(j, "d"); rev = reverso(); a.q = a.vuelve ? [-W, cv] : [W, cv]; hd.replaceChildren(deb); }
      else { a.dir = dir; act = (dir > 0 ? hd : hi).firstChild; deb = pagina(dir > 0 ? j + 1 : j, dir > 0 ? "d" : "i"); rev = pagina(dir > 0 ? j : j + 1, dir > 0 ? "i" : "d"); a.q = [W, cv]; (dir > 0 ? hd : hi).replaceChildren(deb); }
      var d1 = aAct.firstChild, d2 = aVue.firstChild; d1.style.cssText = "left:" + (a.dir > 0 ? sx : 0) + "px;width:" + W + "px"; d2.style.cssText = "left:" + (a.dir > 0 ? sx - W : sx) + "px;width:" + W + "px"; d1.replaceChildren(act); d2.replaceChildren(rev);
      A.classList.add("si"); doblar(); return a;
    }
    function soltar(pasa, ms, alto) {
      var a = aire; if (!a) return Promise.resolve(); a.suelta = true; var de = a.q.slice(), fin = (a.vuelve ? !pasa : pasa) ? -W : W, sg = a.cv > H / 2 ? -1 : 1;
      return new Promise(function (ok) {
        var t0 = performance.now(); (function paso(t) { var e = quieto ? 1 : Math.min(1, Math.max(0, (t - t0) / ms)), s = e < .5 ? 2 * e * e : 1 - Math.pow(-2 * e + 2, 2) / 2;
          a.q = [de[0] + (fin - de[0]) * s, de[1] + (a.cv - de[1]) * s + sg * Math.sin(Math.PI * s) * H * alto]; doblar(); if (e < 1) return requestAnimationFrame(paso);
          A.classList.remove("si"); aire = null; if (pasa) pos[vista] = a.j; pintar(); podar(); ok(); })(t0);
      });
    }
    function podar() { var i = pos[vista]; Object.keys(cache).forEach(function (k) { var m = /^([a-z]+)(\d+)$/.exec(k); if (m[1] !== vista || Math.abs(m[2] - i) > 6) delete cache[k]; }); }
    function pasar(dir, destino) { if (!levantar(dir, H, destino)) return; soltar(true, 760, .13); }
    function ir(v, clave) {
      if (aire) return; if (clave && clave.slice(0, 4) !== anioC) { cambiarAnio(clave.slice(0, 4)); pos[v] = Math.max(0, P[v].findIndex(function (p) { return p.k === clave; })); vista = v; cache = {}; return pintar(); }
      var L = P[v], j = clave == null ? pos[v] : L.findIndex(function (p) { return p.k === clave; }); if (j < 0) j = 0; if (!una) j -= j % 2;
      if (v === vista) { if (j !== pos[v]) pasar(j > pos[v] ? 1 : -1, j); return; }
      // Cambiar de pestaña también es pasar hojas: se arma la nueva sección debajo y gira una sola
      var orden = ["cumbre", "dia", "mes", "anio", "album"], dir = orden.indexOf(v) > orden.indexOf(vista) ? 1 : -1, viejas = [hi.firstChild, hd.firstChild]; vista = v; pos[v] = j; cache = {}; pintar(); if (quieto) return;
      var nI = hi.firstChild, nD = hd.firstChild, a = aire = { cv: H, j: j, vuelve: una && dir < 0, dir: una ? 1 : dir }, act, rev;
      if (una) { act = a.vuelve ? nD : viejas[1]; rev = reverso(); hd.replaceChildren(a.vuelve ? viejas[1] : nD); a.q = [a.vuelve ? -W : W, H]; } else if (dir > 0) { act = viejas[1]; rev = nI; hi.replaceChildren(viejas[0]); a.q = [W, H]; } else { act = viejas[0]; rev = nD; hd.replaceChildren(viejas[1]); a.q = [W, H]; }
      aAct.firstChild.style.cssText = "left:" + (a.dir > 0 ? sx : 0) + "px;width:" + W + "px"; aVue.firstChild.style.cssText = "left:" + (a.dir > 0 ? sx - W : sx) + "px;width:" + W + "px"; aAct.firstChild.replaceChildren(act); aVue.firstChild.replaceChildren(rev); A.classList.add("si"); doblar(); soltar(true, 760, .13);
    }

    /* ---------- Stickers: elegir, pegar donde se toque, mover, girar, agrandar y quitar ---------- */
    var pegando = "", selStk = null, mueve = null;
    function elegirSticker() {
      var v = velo('<form class="cu-nota cu-stk" role="dialog" aria-label="' + esc(tx("stickers")) + '"><h2>' + esc(tx("stickers")) + "</h2><p>" + esc(tx("stpega")) + '</p><span class="stk-caja">' + STK_L.map(function (id) { return '<button type="button" data-stk="' + id + '" aria-label="' + esc(STK_TXT[id] ? tx(STK_TXT[id]) : tx("stickers") + " " + id) + '">' + stkArte(id) + "</button>"; }).join("") + '</span><div><button type="button" class="no">' + esc(tx("cancelar")) + "</button></div></form>", "button[data-stk]");
      v.querySelector(".no").onclick = v.cerrar;
      v.querySelector(".stk-caja").onclick = function (e) { var b = e.target.closest("[data-stk]"); if (!b) return; pegando = b.dataset.stk; v.cerrar(); R.classList.add("pegando"); pie.querySelector("span").textContent = tx("stpega"); };
    }
    function paginaDe(el) { var g = el && el.closest(".pg"); return g && g.dataset.pi != null ? [g, P[vista][+g.dataset.pi]] : [null, null]; }
    function guardarStk(k) { var l = STK[k] || []; if (!l.length) delete STK[k]; op.alAjuste("stk:" + k, l.length ? JSON.stringify(l) : ""); }
    function quitarSel() { if (selStk) { selStk.classList.remove("sel"); var m = R.querySelector(".stk-menu"); if (m) m.remove(); } selStk = null; }
    function menuStk(i) {
      quitarSel(); selStk = i; i.classList.add("sel");
      var m = document.createElement("span"); m.className = "stk-menu"; m.innerHTML = [["rot", "↻", tx("girar")], ["mas", "+", tx("masgrande")], ["menos", "−", tx("maschico")], ["fuera", "×", tx("quitar")]].map(function (q) { return '<button type="button" data-sa="' + q[0] + '" aria-label="' + esc(q[2]) + '" title="' + esc(q[2]) + '">' + q[1] + "</button>"; }).join("");
      m.style.left = Math.max(24, Math.min(76, parseFloat(i.style.left) || 50)) + "%"; m.style.top = "calc(" + i.style.top + " + " + (i.offsetHeight * (parseFloat(i.style.getPropertyValue("--e")) || 1) / 2 + 8) + "px)"; i.parentNode.appendChild(m);
    }
    function accionStk(b) {
      if (!b || !selStk) return; var pg = paginaDe(selStk), k = stkClave(pg[1]), l = STK[k] || [], q = l[+selStk.dataset.stki]; if (!q) return;
      var a = b.dataset.sa; if (a === "fuera") l.splice(+selStk.dataset.stki, 1); else if (a === "rot") q.r = ((+q.r || 0) + 15) % 360; else q.e = Math.max(0.5, Math.min(2.4, (+q.e || 1) * (a === "mas" ? 1.18 : 1 / 1.18)));
      q.e = q.e && Math.round(q.e * 100) / 100; STK[k] = l; guardarStk(k); var ii = +selStk.dataset.stki; selStk = null; refrescar();
      if (a !== "fuera") { var n = R.querySelector('.pg[data-pi="' + pos[vista] + '"] .stk[data-stki="' + ii + '"], .pg .stk[data-stki="' + ii + '"]'); var gg = n && paginaDe(n); if (n && gg[1] && stkClave(gg[1]) === k) menuStk(n); }
    }
    // Antes que el gesto de pasar la página: pegar donde se toque, o tomar un sticker para moverlo
    R.addEventListener("pointerdown", function (e) {
      if (e.button) return;
      if (pegando) {
        var pg = paginaDe(e.target); e.stopPropagation(); e.preventDefault(); var id = pegando; pegando = ""; R.classList.remove("pegando");
        if (!pg[0] || !puedeStk(pg[1])) { refrescar(); return; } var r = pg[0].getBoundingClientRect(), k = stkClave(pg[1]);
        (STK[k] = STK[k] || []).push({ s: id, x: Math.round((e.clientX - r.left) / r.width * 1000) / 10, y: Math.round((e.clientY - r.top) / r.height * 1000) / 10, r: Math.round(Math.random() * 16 - 8), e: 1 });
        guardarStk(k); refrescar(); return;
      }
      var i = e.target.closest(".stk"); if (!i || e.target.closest(".stk-menu")) return;
      e.stopPropagation(); e.preventDefault(); var g = paginaDe(i)[0]; if (!g) return;
      mueve = { i: i, id: e.pointerId, x: e.clientX, y: e.clientY, r: g.getBoundingClientRect(), x0: parseFloat(i.style.left), y0: parseFloat(i.style.top), ok: false };
      try { i.setPointerCapture(e.pointerId); } catch (x) { /* sin captura */ }
    }, true);
    R.addEventListener("pointermove", function (e) {
      if (!mueve || e.pointerId !== mueve.id) return; var dx = e.clientX - mueve.x, dy = e.clientY - mueve.y; if (!mueve.ok && Math.abs(dx) + Math.abs(dy) < 5) return;
      if (!mueve.ok) { mueve.ok = true; quitarSel(); } e.stopPropagation();
      mueve.i.style.left = Math.max(0, Math.min(100, mueve.x0 + dx / mueve.r.width * 100)) + "%"; mueve.i.style.top = Math.max(0, Math.min(100, mueve.y0 + dy / mueve.r.height * 100)) + "%";
    }, true);
    function soltarStk(e) {
      if (!mueve || e.pointerId !== mueve.id) return; var m = mueve; mueve = null; e.stopPropagation(); R.dataset.arrastre = "1"; setTimeout(function () { delete R.dataset.arrastre; }, 0);
      if (!m.ok) return menuStk(m.i);
      var pg = paginaDe(m.i), k = stkClave(pg[1]), q = (STK[k] || [])[+m.i.dataset.stki]; if (!q) return;
      q.x = Math.round(parseFloat(m.i.style.left) * 10) / 10; q.y = Math.round(parseFloat(m.i.style.top) * 10) / 10; guardarStk(k); cache = {};
    }
    R.addEventListener("pointerup", soltarStk, true); R.addEventListener("pointercancel", soltarStk, true);

    /* ---------- Dedo, ratón y teclado ---------- */
    var toma = null;
    hojas.addEventListener("pointerdown", function (e) { if (e.button || aire || cerrado) return; toma = { x: e.clientX, y: e.clientY, id: e.pointerId, t: e.timeStamp }; });
    R.addEventListener("pointermove", function (e) {
      if (!toma || e.pointerId !== toma.id) return; var dx = e.clientX - toma.x, dy = e.clientY - toma.y;
      if (!toma.a) { if (Math.abs(dx) < 8 || Math.abs(dx) < Math.abs(dy)) return; var r = hojas.getBoundingClientRect(), y = toma.y - r.top; toma.a = levantar(dx < 0 ? 1 : -1, y > H * .4 ? H : 0); if (!toma.a) { toma = null; return; } toma.q = toma.a.q.slice(); try { R.setPointerCapture(e.pointerId); } catch (z) { /* sin captura también funciona */ } }
      var k = una ? 1.7 : 1.25; toma.a.q = [toma.q[0] + toma.a.dir * dx * k, toma.a.cv + dy * .8 - (toma.a.cv ? 1 : -1) * Math.min(H * .1, Math.abs(dx) * .25)]; doblar();
    });
    function fin(e) { var t = toma; toma = null; if (!t || !t.a) return; R.dataset.arrastre = "1"; setTimeout(function () { delete R.dataset.arrastre; }, 0); var dx = e.clientX - t.x, rapido = Math.abs(dx) / Math.max(1, e.timeStamp - t.t) > .45, av = Math.abs(t.a.q[0] - t.q[0]) / (2 * W); soltar(e.type === "pointerup" && (rapido || av > .33), 380, .02); }
    R.addEventListener("pointerup", fin); R.addEventListener("pointercancel", fin);
    R.addEventListener("click", function (e) {
      if (R.dataset.arrastre) return; var c = function (s) { return e.target.closest(s); }, b;
      if (c(".cu-velo")) return; if (c(".cu-stb")) return elegirSticker(); if (c(".stk-menu")) return accionStk(e.target.closest("[data-sa]")); if (selStk && !c(".stk")) quitarSel();
      if (c(".cu-imp")) return elegirImpresion(); if (c(".cu-aa")) return elegirLetra(); if (c(".cu-col")) return elegirColor(); if ((b = c("[data-cuaderno]"))) return sacarLibro(b.dataset.cuaderno, false); if ((b = c("[data-album]"))) return sacarLibro(b.dataset.album, true); if ((b = c("[data-otro]"))) { masViejo = +b.dataset.otro; return cambiarAnio(b.dataset.otro); }
      if ((b = c("[data-agenda]"))) return escribirAgenda(b.dataset.agenda);
      if ((b = c("[data-nota]"))) return escribirNota(b.dataset.nota); if ((b = c("[data-campos]"))) return escribirCampos.apply(null, b.dataset.campos.split("|")); if (c("[data-carta]")) return escribirAlbum("carta"); if ((b = c("[data-acom]"))) return elegirAcomodo(b.dataset.acom, +b.dataset.k); if (c("[data-diseno]")) return elegirDiseno(); if (c("[data-pfoto]")) return op.alFoto && op.alFoto(hoyC()); if (c(".hoja-alb")) { b = e.composedPath && e.composedPath()[0]; if (b && b.closest && b.closest(".pg-portada")) return elegirPortada(); if (b && b.closest && op.alPortada && !b.closest("[data-r]")) { b = b.closest(".pg"); b = b && (/pg-(apertura|carta|blanca|contra|viaje)/.exec(b.className) || [])[1]; return b && CAMPOS[b] ? escribirAlbum(b) : undefined; } b = tocada(e); return b ? grande(b.r, b.i, b.de, b.texto) : undefined; } if (c("[data-mas]")) return c("[data-mas]").dataset.mas === "foto" ? op.alFoto(hoyC()) : escribirRecuerdo(); if (c(".cu-x")) return cerrado ? cerrar() : cerrarTapa(); if (c(".cu-bru") || c("[data-brujula]")) return op.alBrujula && op.alBrujula(brujula().anio || null); if (c(".cu-tapa")) return abrirTapa(); if (e.target === R && !cerrado) return cerrarTapa(); if (c(".cu-cinta")) return ir("dia", D.hoy);
      if ((b = c("[data-paso]"))) return pasar(+b.dataset.paso); if ((b = c("[data-v]"))) return ir(b.dataset.v); if ((b = c("[data-escribir]"))) return escribir(b.dataset.escribir);
      if ((b = c("[data-revista]"))) return op.alRevista(b.dataset.revista); if (c("[data-armar]")) { return op.alAlbum(anioC); } if ((b = c("[data-nueva]"))) return op.alFoto(b.dataset.nueva); if ((b = c("[data-foto]"))) { var dk = deClave(b.dataset.foto); return grande(dk[0], dk[1], b); } if ((b = c("[data-mes]"))) return ir("mes", b.dataset.mes);
      if ((b = c("[data-dia]"))) { var f = b.dataset.dia; if (!P.dia.some(function (p) { return p.k === f; })) { var ahora = P.dia[pos.dia]; extra[f] = 1; P = listas(); pos.dia = Math.max(0, P.dia.findIndex(function (p) { return ahora && p.k === ahora.k; })); } ir("dia", f); }
    });
    function teclas(e) {
      if (!R.isConnected || e.defaultPrevented) return; var v = R.querySelector(".cu-velo"); if (document.querySelector("dialog[open]")) return;
      if (e.key === "Escape") { e.preventDefault(); e.stopPropagation(); v ? v.cerrar() : cerrado ? cerrar() : cerrarTapa(); } else if (v) return; else if (cerrado && (e.key === "Enter" || e.key === " ") && !(document.activeElement && document.activeElement.closest(".cu-bru,.cu-x,.cu-est"))) { e.preventDefault(); abrirTapa(); }
      else if (e.key === "ArrowRight" || e.key === "ArrowLeft") { e.preventDefault(); e.stopPropagation(); cerrado ? abrirTapa() : pasar(e.key === "ArrowRight" ? 1 : -1); }
      else if (e.key === "Tab") { var fs = [].filter.call(R.querySelectorAll("button:not(:disabled),input,textarea,select,[tabindex='0']"), function (z) { return z.offsetParent && getComputedStyle(z).visibility !== "hidden"; }), a = document.activeElement; if (e.shiftKey ? a === fs[0] || a === R : a === fs[fs.length - 1]) { e.preventDefault(); fs[e.shiftKey ? fs.length - 1 : 0].focus(); } }
    }
    addEventListener("keydown", teclas, true);

    /* ---------- Escribir, ver una foto, pegar y arrastrar ---------- */
    function velo(html, foco) { var v = el("cu-velo", html, R), antes = document.activeElement; v.cerrar = function () { v.remove(); (antes && antes.isConnected ? antes : R).focus({ preventScroll: true }); }; v.addEventListener("pointerdown", function (e) { v.fuera = e.target === v; }); v.addEventListener("click", function (e) { if (e.target === v && v.fuera && !v.querySelector("textarea")) v.cerrar(); }); var f = v.querySelector(foco); if (f) f.focus(); return v; }
    function escribir(f) {
      var d = D.dias[f] || {}, cs = [["v", "victorias", 3], ["a", "aprendizaje", 1], ["g", "gratitud", 1]];
      var v = velo('<form class="cu-nota" role="dialog" aria-label="' + esc(tx("escribir")) + '"><h2>' + esc(tx(f === D.hoy ? "paso" : "pasoantes")) + "</h2><p>" + esc(may(fmt(deIso(f), { weekday: "long", day: "numeric", month: "long", year: "numeric" }))) + "</p>" + cs.map(function (c) { return "<label>" + esc(tx(c[1])) + '<textarea name="' + c[0] + '" rows="' + c[2] + '" maxlength="2000">' + esc(d[c[0]] || "") + "</textarea></label>"; }).join("") + '<div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "textarea");
      v.querySelector(".no").onclick = v.cerrar;
      v.querySelector("form").onsubmit = function (e) { e.preventDefault(); var o = {}; cs.forEach(function (c) { o[c[0]] = v.querySelector("[name=" + c[0] + "]").value.trim(); }); v.cerrar(); D.dias[f] = Object.assign({}, D.dias[f], o); nuevo = f; if (op.alGuardar) op.alGuardar(f, o); refrescar(); setTimeout(function () { nuevo = null; }, 1100); };
    }
    /** Una foto en grande: vuela desde su lugar en la página y se edita ahí mismo. Enter o tocar afuera guarda; Escape deja todo como estaba. */
    function grande(r, i, de, alTexto) {
      var f = r.fotos && r.fotos[i], edita = !!op.alCambiar, post = /^post:/.test(String(r.id)), a = SU || r.f.slice(0, 4);
      var v = velo('<form class="cu-gran' + (f ? "" : " sin") + '" role="dialog" aria-label="' + esc(r.t || tx("foto1")) + '">' + (f ? '<img alt="' + esc(r.t || "") + '" data-r="' + esc(f.r) + '"' + (raiz.AlbumSR ? ' style="filter:' + esc(raiz.AlbumSR.filtroFoto(f) || "none") + (f.vo ? ";transform:scaleX(-1)" : "") + '"' : "") + ">" : "") +
        (edita ? '<input name="t" maxlength="120" autocomplete="off" placeholder="' + esc(tx("titulor")) + '" aria-label="' + esc(tx("titulor")) + '" value="' + esc(r.t) + '"><textarea name="n" rows="2" maxlength="2000" placeholder="' + esc(tx("escribenota")) + '" aria-label="' + esc(tx("escribenota")) + '">' + esc(r.n) + '</textarea><div class="cu-grb">' + (post ? "<span>" + esc(fmt(deIso(r.f), { day: "numeric", month: "long", year: "numeric" })) + "</span>" : '<input type="date" name="f" required max="' + D.hoy + '" value="' + r.f + '" aria-label="' + esc(tx("dia")) + '">') +
          (f && op.alEditar ? '<button type="button" class="edi">' + esc(tx("encuadre")) + "</button>" : "") + (op.alSacar ? '<button type="button" class="sac">' + esc(tx("sacar")) + "</button>" : "") + '<button class="ok">' + esc(tx("guardar")) + '</button></div><p class="cu-grq" hidden role="alert"><span>' + esc(tx("sacarq")) + '</span> <button type="button" class="si">' + esc(tx("si")) + '</button><button type="button" class="nono">' + esc(tx("no")) + "</button></p>"
          : "<p>" + esc([r.t, r.n].filter(Boolean).join(". ")) + "<br>" + esc(fmt(deIso(r.f), { day: "numeric", month: "long", year: "numeric" })) + "</p>") + "</form>", alTexto ? "textarea" : ".nada");
      hidratar(v); var F = v.querySelector("form"), quitar = v.cerrar, ido = false, caja = de && de.isConnected && de.getBoundingClientRect(), im = F.querySelector("img");
      if (!alTexto) { F.tabIndex = -1; F.focus({ preventScroll: true }); }
      function vuelo(vuelta) {   // de su lugar en la página al centro, y de regreso
        if (quieto || !caja || !caja.width || !F.animate) return null; var b = F.getBoundingClientRect(), m = im && im.offsetWidth ? caja.width / im.offsetWidth : Math.min(1, caja.width / b.width), x0 = caja.left + caja.width / 2 - (b.left + b.width / 2), y0 = caja.top + caja.height / 2 - (b.top + (im ? im.offsetTop + im.offsetHeight / 2 : b.height / 2)) - (im ? 0 : 0), k = [{ transform: "translate(" + x0 + "px," + y0 + "px) scale(" + m + ")", transformOrigin: im ? "50% " + (im.offsetTop + im.offsetHeight / 2) + "px" : "50% 50%", opacity: .2 }, { transform: "none", transformOrigin: im ? "50% " + (im.offsetTop + im.offsetHeight / 2) + "px" : "50% 50%", opacity: 1 }];
        return F.animate(vuelta ? k.reverse() : k, { duration: vuelta ? 260 : 420, easing: vuelta ? "cubic-bezier(.4,0,1,1)" : "cubic-bezier(.2,.9,.25,1.06)", fill: vuelta ? "forwards" : "none" });
      }
      if (im && !im.complete) im.addEventListener("load", function () { vuelo(); }, { once: true }); else if (im && !im.getAttribute("src")) im.addEventListener("load", function () { vuelo(); }, { once: true }); else vuelo();
      function irse(luego) { if (ido) return; ido = true; var an = vuelo(true), listo = function () { quitar(); if (luego) luego(); }; if (an) an.onfinish = listo; else listo(); }
      function guardar(luego) {
        if (!edita) return irse(luego); var o = { t: F.elements.t.value.trim(), n: F.elements.n.value.trim(), f: F.elements.f && F.elements.f.value && F.elements.f.value <= D.hoy ? F.elements.f.value : r.f }, cambio = o.t !== (r.t || "").trim() || o.n !== (r.n || "").trim() || o.f !== r.f;
        irse(function () { if (cambio) { r.t = o.t; r.n = o.n; r.f = o.f; op.alCambiar(String(r.id), o, a); } if (luego) luego(); else if (cambio) refrescar(); });
      }
      v.cerrar = function () { irse(); };
      v.onclick = function (e) { if (e.target === v && v.fuera) guardar(); else if (!edita && !e.target.closest("button")) irse(); };
      F.onsubmit = function (e) { e.preventDefault(); guardar(); };
      if (!edita) return; F.elements.n.addEventListener("keydown", function (e) { if (e.key === "Enter" && !e.shiftKey && !e.isComposing) { e.preventDefault(); guardar(); } });
      var ed = v.querySelector(".edi"), sa = v.querySelector(".sac"), qu = v.querySelector(".cu-grq"), ba = v.querySelector(".cu-grb"); if (ed) ed.onclick = function () { guardar(function () { op.alEditar(String(r.id), r.f, f.r, a); }); };
      if (sa) { sa.onclick = function () { ba.hidden = true; qu.hidden = false; qu.querySelector(".nono").focus(); }; qu.querySelector(".nono").onclick = function () { qu.hidden = true; ba.hidden = false; sa.focus(); };
        qu.querySelector(".si").onclick = function () {   // se desprende y cae
          ido = true; var fin = function () { quitar(); var una1 = !f || (r.fotos || []).length < 2; op.alSacar(una1 ? "ex" : "exf", una1 ? String(r.id) : f.r, a); };
          if (quieto || !F.animate) return fin(); F.animate([{ transform: "none", opacity: 1 }, { transform: "translate(-30px,50vh) rotate(-14deg)", opacity: 0 }], { duration: 360, easing: "cubic-bezier(.5,0,1,1)", fill: "forwards" }).onfinish = fin; }; }
    }
    function deClave(k) { var i = k.lastIndexOf("|"); return [D.recuerdos.find(function (q) { return String(q.id) === k.slice(0, i); }), +k.slice(i + 1)]; }
    /** Un recuerdo solo con palabras: también cuenta. */
    /** Un cuadro para escribir varios textos. cs = [[nombre, rótulo, valor, renglones, máximo]]; al guardar llegan solo los que cambiaron. */
    function escribirTextos(titulo, sub, cs, listo) {
      var v = velo('<form class="cu-nota l-' + letraDe(P[vista][pos[vista]]) + '" role="dialog" aria-label="' + esc(titulo) + '"><h2>' + esc(titulo) + "</h2>" + (sub ? "<p>" + esc(sub) + "</p>" : "") + cs.map(function (c) { return "<label>" + esc(c[1]) + '<textarea dir="auto" name="' + c[0] + '" rows="' + c[3] + '" maxlength="' + c[4] + '">' + esc(c[2] || "") + "</textarea></label>"; }).join("") + '<div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "textarea");
      v.querySelector(".no").onclick = v.cerrar;
      v.querySelector("form").onsubmit = function (e) { e.preventDefault(); var o = {}, F = e.target; cs.forEach(function (c) { var t = F.elements[c[0]].value.trim(); if (t !== String(c[2] || "").trim()) o[c[0]] = t; }); v.cerrar(); if (Object.keys(o).length) { listo(o); refrescar(); } };
    }
    /** La agenda de un día, para cambiarla desde el cuaderno: intención, las 3 cumbres, actividades por hora (con su ✓) y una nota.
     *  Al guardar va a «Tu día» (op.alAgenda) y la nota, a las notas del cuaderno (op.alAjuste). */
    function escribirAgenda(f) {
      var a = (D.dias[f] = D.dias[f] || { v: "", a: "", g: "" }).ag = (D.dias[f].ag || {}), top = (a.top || []).slice(0, 3), act = (a.act || []).slice(), clN = "agd:" + f;
      var horas = []; for (var i = 0; i < 24; i++) horas.push((i + 4) % 24);
      function sel(h) { return '<select name="h" aria-label="' + esc(tx("hora")) + '">' + horas.map(function (x) { return '<option value="' + x + '"' + (x === h ? " selected" : "") + ">" + dos(x) + ":00</option>"; }).join("") + "</select>"; }
      function fila(h, t, x) { return '<span class="ag-ed ag-ea">' + sel(h) + '<input name="a" dir="auto" maxlength="200" autocomplete="off" value="' + esc(t || "") + '" aria-label="' + esc(tx("actividades")) + '"><input type="checkbox" name="x"' + (x ? " checked" : "") + ' aria-label="' + esc(tx("hecha")) + '"><button type="button" class="qu" aria-label="' + esc(tx("quitar")) + '">×</button></span>'; }
      var html = '<form class="cu-nota cu-agenda l-' + letraDe({ t: "agd", k: f }) + '" role="dialog" aria-label="' + esc(tx("agenda")) + '"><h2>' + esc(tx("agenda")) + "</h2><p>" + esc(may(fmt(deIso(f), { weekday: "long", day: "numeric", month: "long" }))) + "</p>" +
        "<label>" + esc(tx("intencion")) + '<input name="i" dir="auto" maxlength="200" autocomplete="off" value="' + esc(a.i || "") + '"></label>' +
        "<fieldset><legend>" + esc(tx("cumbresdia")) + "</legend>" + [0, 1, 2].map(function (k) { var q = top[k] || {}; return '<span class="ag-ed"><input type="checkbox" name="th' + k + '"' + (q.h ? " checked" : "") + ' aria-label="' + esc(tx("hecha")) + '"><input name="t' + k + '" dir="auto" maxlength="160" autocomplete="off" value="' + esc(q.t || "") + '" aria-label="' + esc(tx("cumbresdia")) + " " + (k + 1) + '"></span>'; }).join("") + "</fieldset>" +
        "<fieldset><legend>" + esc(tx("actividades")) + '</legend><span class="ag-lista">' + act.map(function (q) { return fila(+String(q[0]).slice(0, 2), q[1], q[2]); }).join("") + '</span><button type="button" class="ag-mas-b">+ ' + esc(tx("agregaract")) + "</button></fieldset>" +
        "<label>" + esc(tx("tunota")) + '<textarea dir="auto" name="n" rows="2" maxlength="300">' + esc(NO[clN] || "") + "</textarea></label>" +
        '<div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>";
      var v = velo(html, "input"), F = v.querySelector("form"), L = F.querySelector(".ag-lista");
      v.querySelector(".no").onclick = v.cerrar;
      L.onclick = function (e) { var q = e.target.closest(".qu"); if (q) q.parentNode.remove(); };
      F.querySelector(".ag-mas-b").onclick = function () {   // la siguiente hora libre después de la última
        var us = [].map.call(L.querySelectorAll("select"), function (x) { return +x.value; }), ult = us.length ? us[us.length - 1] : 3, h = (ult + 1) % 24, n = 0;
        while (us.indexOf(h) >= 0 && n++ < 24) h = (h + 1) % 24;
        L.insertAdjacentHTML("beforeend", fila(h, "", false)); var ins = L.lastChild.querySelector("input[name=a]"); ins.focus();
      };
      F.onsubmit = function (e) {
        e.preventDefault();
        var top2 = [0, 1, 2].map(function (k) { return { t: F.elements["t" + k].value.trim(), h: F.elements["th" + k].checked }; });
        var hor = {}; [].forEach.call(L.querySelectorAll(".ag-ea"), function (r) { var h = +r.querySelector("select").value, t = r.querySelector("input[name=a]").value.trim(), x = r.querySelector("input[name=x]").checked;
          if (!t) return; if (hor[h]) { hor[h][0] += " · " + t; hor[h][1] = hor[h][1] && x; } else hor[h] = [t, x]; });
        var o = { i: F.elements.i.value.trim(), top: top2, act: hor }, n = F.elements.n.value.trim();
        v.cerrar();
        a.i = o.i; a.top = top2.filter(function (q) { return q.t; });
        a.act = Object.keys(hor).map(Number).sort(function (x, y) { return (x + 20) % 24 - (y + 20) % 24; }).map(function (h) { return [dos(h) + ":00", hor[h][0], hor[h][1]]; });
        op.alAgenda(f, o);
        if (n !== (NO[clN] || "").trim()) { NO[clN] = n; if (op.alAjuste) op.alAjuste("nota:" + clN, n); }
        refrescar();
      };
    }
    function escribirNota(k) { escribirTextos(tx("escribir"), "", [["n", tx("tunota"), NO[k], 4, 600]], function (o) { NO[k] = o.n; op.alAjuste("nota:" + k, o.n); }); }
    /** El balance del mes y del año: lo mismo que se escribe en Mi ruta. */
    function escribirCampos(t, k) {
      if (t === "mes2") { var m = D.meses[k] = D.meses[k] || {}; return escribirTextos(may(fmt(deIso(k + "-01"), { month: "long", year: "numeric" })), "", [["logros", tx("logros"), m.logros, 3, 2000], ["agradecido", tx("agradecido"), m.agradecido, 3, 2000]], function (o) { Object.assign(m, o); op.alMes(k, o); }); }
      var a = D.anios[k] = D.anios[k] || {}; escribirTextos(k, "", [["mejor", tx("mejor"), a.mejor, 3, 2000], ["sigue", tx("sigue"), a.sigue, 3, 2000]], function (o) { Object.assign(a, o); op.alAnio(k, o); });
    }
    /** Las páginas del Álbum que no son de un recuerdo: su frase, la carta, la página en blanco, el lema y los encabezados de viaje. */
    var CAMPOS = { apertura: ["fr", "su"], carta: ["ca", "fi"], blanca: ["mano"], contra: ["lema"], viaje: ["exp", "res", "lug"] }, EN = { fr: "frase", su: "subtitulo", ca: "carta", fi: "firma", mano: "aMano", lema: "lema", exp: "expedicion", res: "resumen", lug: "anioLugares" }, LARGO = { ca: [7, 1500], mano: [6, 600], fr: [2, 120], lema: [2, 120], su: [1, 60], fi: [1, 60], exp: [1, 40], res: [1, 40], lug: [1, 80] };
    function escribirAlbum(t) {
      var x = AL[anioC], d = x && x.d; if (!d) return; d.tx = d.tx || {}; var a = anioC, en = function (k) { return EN[k] in d.tx || /^(mano|lema|exp|res|lug)$/.test(k) ? d.tx : d; };
      escribirTextos(tx(t === "carta" ? "carta" : "escribir"), "", CAMPOS[t].map(function (k) { return [k, tx("f_" + k), en(k)[EN[k]], LARGO[k][0], LARGO[k][1]]; }), function (o) { Object.keys(o).forEach(function (k) { en(k)[EN[k]] = o[k]; }); rehacer(x); op.alPortada(a, o); });
    }
    /* ---------- El diseño, sin salir del libro ---------- */
    var DISENO = { ANTIGUO: "#EFE6D3", BLANCO: "#FFFFFF", PASTEL: "#F4E4E1", EXPEDICION: "#CDB38E", NAVIDAD: "#2F5A44", GRADO: "#1C2541", BEBE: "#DDEBE7", SANTANDER: "#E4D6BF" };
    /** Páginas pequeñas de verdad (las mismas del libro), para ver cómo va quedando. */
    function tira(en, x, ps, sel) {
      var ancho = 210 * MMPX, W1 = 104, k = W1 / ancho, alto = raiz.AlbumSR.alto(x.d) * MMPX * k, est1 = hojaEstilo(x); en.replaceChildren();
      ps.forEach(function (p, i) {
        var b = document.createElement("button"); b.type = "button"; b.className = "mp-pg"; b.dataset.pgi = i; b.setAttribute("aria-pressed", i === sel); b.setAttribute("aria-label", tx("pagina") + " " + (i + 1)); b.style.cssText = "width:" + W1 + "px;height:" + alto + "px"; en.appendChild(b);
        var h = el("", "", b), s = h.attachShadow({ mode: "open" }); s.innerHTML = (typeof est1 === "string" ? "<style>" + est1 + "</style>" : "") + '<div class="alb ' + raiz.AlbumSR.clase(x.d) + '" style="pointer-events:none;transform:scale(' + k + ')">' + p.html + "</div>"; if (typeof est1 !== "string") s.adoptedStyleSheets = [est1];
        var g = s.querySelector(".pg"), q = g && getComputedStyle(g).getPropertyValue("--papel").trim(); if (q) b.style.backgroundColor = q;
      });
      var y = en.children[sel]; if (y) en.scrollLeft = y.offsetLeft - (en.clientWidth - W1) / 2;
    }
    function tarjetas(nombre, l, actual, texto, color) { return '<fieldset class="tjs">' + l.map(function (k) { return '<label><input type="radio" name="' + nombre + '" value="' + k + '"' + (k === actual ? " checked" : "") + '><i style="background:' + color(k) + '"></i><span>' + esc(texto(k)) + "</span></label>"; }).join("") + "</fieldset>"; }
    /** El diseño de todo el Álbum. */
    function elegirDiseno() {
      var a = anioC, x = AL[a], d = x && x.d; if (!d || !op.alPortada) return; var antes = { d: d.diseno }, guardada = false;
      var v = velo('<form class="cu-nota cu-port" tabindex="-1" role="dialog" aria-label="' + esc(tx("edpag")) + '"><h2>' + esc(tx("edpag")) + '</h2><div class="vis"><div class="tira"></div></div><p class="et">' + esc(tx("diseno")) + "</p>" +
        tarjetas("d", Object.keys(DISENO), antes.d, function (k) { return tx("d_" + k); }, function (k) { return DISENO[k]; }) + '<div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "form");
      var F = v.querySelector("form"), quitar = v.cerrar, ver = function () { rehacer(x); tira(v.querySelector(".tira"), x, x.ps.slice(0, 8), -1); };
      v.cerrar = function () { quitar(); if (!guardada) { d.diseno = antes.d; } rehacer(x); refrescar(); };
      ver(); F.onchange = function () { d.diseno = F.elements.d.value; ver(); }; v.querySelector(".no").onclick = v.cerrar;
      F.onsubmit = function (e) { e.preventDefault(); guardada = true; var o = {}; if (d.diseno !== antes.d) o.d = d.diseno; v.cerrar(); if (Object.keys(o).length) op.alPortada(a, o); };
    }
    /* Cómo va cada página de un recuerdo: su combinación, qué fotos lleva y en qué orden, su tamaño, el fondo, el estilo y el adorno.
     * Las mismas claves de siempre: pg = [{ ly, f: [fotos], t: 60–100, fo, es, in, tx, ad }]; sin pg, el Álbum las arma solo. */
    var CUPO = { UNA: 1, VERTICAL: 1, COMPLETA: 1, MARCO: 1, DOS: 2, TRES: 3, CUATRO: 4, SEIS: 6 }, FONDO = { "": "#F5EFE3", blanco: "#FFFFFF", crema: "#F6EEDC", kraft: "#CDB38E", salvia: "#DCE3D3", cielo: "#DCE7EE", rosa: "#F4E1DC", noche: "#22201E", lacre: "#7A2A1C" },
      ESTILO = ["", "borde", "polaroid", "redonda", "sombra", "esquinas", "cinta"], ADORNO = ["", "sello", "montana", "brujula", "ramita", "sol", "corazon"],
      DIBUJO = { UNA: [[0, 0, 24, 15]], VERTICAL: [[0, 0, 14, 24]], COMPLETA: [[0, 0, 24, 24]], MARCO: [[4, 3, 16, 14]], DOS: [[0, 0, 24, 13], [13, 15, 11, 9]], TRES: [[2, 6, 20, 9], [2, 16, 9.5, 7], [12.5, 16, 9.5, 7]], CUATRO: [[2, 6, 9.5, 8], [12.5, 6, 9.5, 8], [2, 15.5, 9.5, 8], [12.5, 15.5, 9.5, 8]], SEIS: [[2, 3, 9.5, 6], [12.5, 3, 9.5, 6], [2, 10, 9.5, 6], [12.5, 10, 9.5, 6], [2, 17, 9.5, 6], [12.5, 17, 9.5, 6]] };
    function paraN(n) { return n <= 1 ? "UNA" : n === 2 ? "DOS" : n === 3 ? "TRES" : n === 4 ? "CUATRO" : "SEIS"; }
    function propuesta(r) {
      var fs = (r.fotos || []).map(function (f) { return f.k; }).filter(Boolean), una1 = { COMPLETA: "COMPLETA", UNA: "UNA", MARCO: "MARCO", LADO: "VERTICAL" }[r.ly], o = [], i;
      if (r.pg && r.pg.length) return r.pg.map(function (p) { p = Object.assign({}, p, { f: (p.f || []).filter(function (k) { return fs.indexOf(k) >= 0; }), t: p.t || 100 }); if (!CUPO[p.ly]) p.ly = "UNA"; return p; });
      if (una1) return fs.map(function (k) { return { ly: una1, f: [k], t: 100 }; });
      for (i = 0; i < fs.length; i += 4) { var g = fs.slice(i, i + 4); o.push({ ly: paraN(g.length), f: g, t: 100 }); } return o;
    }
    function elegirAcomodo(id, k0) {
      var a = anioC, x = AL[a], r = x && x.d && (x.d.recuerdos || []).filter(function (q) { return String(q.id) === id; })[0]; if (!r || !op.alAcomodar) return;
      var post = /^post:/.test(id), antes = { pg: r.pg, ly: r.ly, dz: r.diseno }, S = { ps: propuesta(r), i: 0, j: -1, auto: !(r.pg && r.pg.length), toc: false }, guardada = false, porK = {}; (r.fotos || []).forEach(function (f) { if (f.k) porK[f.k] = f; }); if (!S.ps.length) return; S.i = Math.min(Math.max(0, k0 || 0), S.ps.length - 1);
      var v = velo('<form class="cu-nota cu-port cu-aco" tabindex="-1" role="dialog" aria-label="' + esc(tx("acomodar")) + '"><h2>' + esc(tx("acomodar")) + '</h2><div class="vis"><div class="tira"></div></div><div class="cuer"></div><div class="fin">' + (op.alDatos && !post ? '<button type="button" class="dat">' + esc(tx("masdatos")) + "</button>" : "") + '<button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "form");
      var F = v.querySelector("form"), Q = v.querySelector(".cuer"), quitar = v.cerrar;
      var limpias = function () { return S.ps.filter(function (p) { return p.f.length; }).map(function (p) { var o = { ly: p.ly, f: p.f }; if (p.t < 100) o.t = p.t; ["fo", "es", "tx", "ad"].forEach(function (z) { if (p[z]) o[z] = p[z]; }); if (p.in) o.in = 1; return o; }); };
      var ver = function () { if (S.toc) { r.pg = S.auto ? [] : limpias(); if (S.auto) r.ly = ""; } rehacer(x); var mias = x.ps.filter(function (p) { return p.html.indexOf('data-r="' + esc(id) + '"') >= 0; }), n = -1; S.ps.slice(0, S.i + 1).forEach(function (p) { if (p.f.length) n++; }); tira(v.querySelector(".tira"), x, mias, S.ps[S.i] && S.ps[S.i].f.length ? n : -1); };
      var opc = function (nombre, l, actual, pinta) { return '<fieldset class="' + nombre + '">' + l.map(function (z) { return '<label title="' + esc(tx(nombre + "_" + (z || "no"))) + '"><input type="radio" name="' + nombre + '" value="' + z + '"' + (z === actual ? " checked" : "") + ">" + pinta(z) + '<span class="' + (nombre === "a_ly" || nombre === "a_fo" ? "ocu" : "") + '">' + esc(tx(nombre + "_" + (z || "no"))) + "</span></label>"; }).join("") + "</fieldset>"; };
      var pinta = function () {
        var p = S.ps[S.i], puestas = {}, abierto = Q.querySelector("details") && Q.querySelector("details").open; S.ps.forEach(function (q) { q.f.forEach(function (z) { puestas[z] = 1; }); }); var sueltas = Object.keys(porK).filter(function (z) { return !puestas[z]; }), mia = S.j >= 0 && S.j < p.f.length, b = function (q, t, no) { return '<button type="button" data-q="' + q + '"' + (no ? " disabled" : "") + ">" + esc(tx(t)) + "</button>"; };
        Q.innerHTML = '<div class="pgs">' + S.ps.map(function (_, i) { return '<button type="button" data-pag="' + i + '" aria-pressed="' + (i === S.i) + '">' + esc(tx("pagina")) + " " + (i + 1) + "</button>"; }).join("") + '<button type="button" data-q="nueva">+</button></div><p class="et">' + esc(tx("a_comb")) + "</p>" + opc("a_ly", Object.keys(CUPO), p.ly, function (z) { return '<svg viewBox="0 0 24 24" aria-hidden="true">' + DIBUJO[z].map(function (q) { return '<rect x="' + q[0] + '" y="' + q[1] + '" width="' + q[2] + '" height="' + q[3] + '" rx="1"/>'; }).join("") + "</svg>"; }) +
          '<p class="et">' + esc(tx("a_fotos")) + '</p><div class="fos">' + p.f.map(function (z, j) { return '<button type="button" data-j="' + j + '" aria-pressed="' + (j === S.j) + '"' + (j >= CUPO[p.ly] ? ' class="sobra"' : "") + '><img alt="' + esc(tx("foto") + " " + (j + 1)) + '" src="' + esc(porK[z].src) + '"></button>'; }).join("") + (op.alAgregar && (!post || op.agregaPost) ? '<button type="button" class="mas1" data-q="agregar" aria-label="' + esc(tx("agfoto")) + '" title="' + esc(tx("agfoto")) + '">+</button>' : "") + "</div>" +
          (p.f.length > CUPO[p.ly] ? '<p class="nt">' + esc(tx("a_sobran").replace("%1$d", CUPO[p.ly])) + "</p>" : "") + (mia ? '<div class="qs">' + b("antes", "a_antes", !S.j) + b("despues", "a_despues", S.j >= p.f.length - 1) + b("arriba", "a_arriba", !S.i) + b("abajo", "a_abajo") + (op.alEditar ? b("recortar", "a_recortar") : "") + b("fuera", "a_fuera") + "</div>" : "") +
          (sueltas.length ? '<p class="et">' + esc(tx("a_sueltas").replace("%1$d", S.i + 1)) + '</p><div class="fos">' + sueltas.map(function (z) { return '<button type="button" data-suelta="' + esc(z) + '"><img alt="" src="' + esc(porK[z].src) + '"></button>'; }).join("") + "</div>" : "") +
          '<label class="ran"><span>' + esc(tx("a_tam")) + '</span><input type="range" name="t" min="60" max="100" step="5" value="' + p.t + '"><output>' + p.t + " %</output></label><details" + (abierto ? " open" : "") + "><summary>" + esc(tx("a_extra")) + '</summary><p class="et">' + esc(tx("a_fondo")) + "</p>" + opc("a_fo", Object.keys(FONDO), p.fo || "", function (z) { return '<i style="background:' + FONDO[z] + '"></i>'; }) + '<p class="et">' + esc(tx("a_estilo")) + "</p>" + opc("a_es", ESTILO, p.es || "", function () { return ""; }) + '<label class="op"><input type="checkbox" name="in"' + (p.in ? " checked" : "") + ">" + esc(tx("a_inc")) + "</label><label>" + esc(tx("a_texto")) + '<input name="tx" maxlength="160" autocomplete="off" value="' + esc(p.tx || "") + '"></label><p class="et">' + esc(tx("a_adorno")) + "</p>" + opc("a_ad", ADORNO, p.ad || "", function () { return ""; }) + (S.ps.length > 1 ? '<div class="qs">' + b("todas", "a_todas") + "</div>" : "") + "</details>" +
          (post ? "" : '<p class="et">' + esc(tx("a_dz")) + '</p><select name="dz"><option value="">' + esc(tx("a_igual")) + "</option>" + Object.keys(DISENO).map(function (z) { return '<option value="' + z + '"' + (r.diseno === z ? " selected" : "") + ">" + esc(tx("d_" + z)) + "</option>"; }).join("") + "</select>") +
          '<div class="qs">' + b("sube", "a_sube", !S.i) + b("baja", "a_baja", S.i >= S.ps.length - 1) + b("quita", "a_quita", S.ps.length < 2) + b("auto", "a_auto", S.auto) + "</div>";
      };
      var hecho = function () { S.toc = true; S.auto = false; pinta(); ver(); }, crece = function (p) { if (p.f.length > CUPO[p.ly]) p.ly = paraN(p.f.length); };
      var guardar = function (luego) { guardada = true; var o = {}; if (S.toc) o.pg = S.auto ? [] : limpias(); if ((r.diseno || "") !== (antes.dz || "")) o.dz = r.diseno || ""; v.cerrar(); if (Object.keys(o).length) op.alAcomodar(id, o, a); if (luego) setTimeout(luego, 60); };
      v.cerrar = function () { quitar(); if (!guardada) { r.pg = antes.pg; r.ly = antes.ly; r.diseno = antes.dz; } rehacer(x); refrescar(); };
      pinta(); ver();
      F.addEventListener("click", function (e) {
        var t = e.target.closest("button"); if (!t) return; var p = S.ps[S.i], q = t.dataset.q, z;
        if (t.dataset.pgi) { z = -1; S.ps.some(function (y, i) { if (y.f.length) z++; if (z === +t.dataset.pgi) { S.i = i; return true; } }); S.j = -1; pinta(); return ver(); }
        if (t.dataset.pag) { S.i = +t.dataset.pag; S.j = -1; pinta(); return ver(); }
        if (t.dataset.j) { S.j = S.j === +t.dataset.j ? -1 : +t.dataset.j; return pinta(); }
        if (t.dataset.suelta) { p.f.push(t.dataset.suelta); crece(p); return hecho(); }
        if (t.classList.contains("no")) return v.cerrar(); if (t.classList.contains("dat")) return guardar(function () { op.alDatos(id); });
        if (!q) return;
        if (q === "agregar") return guardar(function () { op.alAgregar(id, S.i, a); });
        if (q === "recortar") { z = p.f[S.j]; return guardar(function () { op.alEditar(id, r.fecha, z, a); }); }
        if (q === "nueva") { S.ps.push({ ly: "UNA", f: [], t: 100 }); S.i = S.ps.length - 1; S.j = -1; pinta(); return ver(); }
        if (q === "auto") { r.pg = []; r.ly = ""; S.ps = propuesta(r); S.i = 0; S.j = -1; S.toc = S.auto = true; pinta(); return ver(); }
        if (q === "antes") { p.f.splice(S.j - 1, 0, p.f.splice(S.j, 1)[0]); S.j--; } else if (q === "despues") { p.f.splice(S.j + 1, 0, p.f.splice(S.j, 1)[0]); S.j++; }
        else if (q === "arriba" || q === "abajo") { z = S.i + (q === "abajo" ? 1 : -1); if (!S.ps[z]) S.ps.push({ ly: "UNA", f: [], t: 100 }); S.ps[z].f[q === "abajo" ? "unshift" : "push"](p.f.splice(S.j, 1)[0]); crece(S.ps[z]); S.j = -1; }
        else if (q === "fuera") { p.f.splice(S.j, 1); S.j = -1; } else if (q === "quita") { S.ps.splice(S.i, 1); S.i = Math.max(0, S.i - 1); S.j = -1; }
        else if (q === "sube" || q === "baja") { z = S.i + (q === "baja" ? 1 : -1); S.ps.splice(z, 0, S.ps.splice(S.i, 1)[0]); S.i = z; }
        else if (q === "todas") S.ps.forEach(function (y) { ["fo", "es", "in"].forEach(function (m) { if (p[m]) y[m] = p[m]; else delete y[m]; }); });
        hecho();
      });
      F.addEventListener("input", function (e) { if (e.target.name === "t") e.target.nextElementSibling.textContent = e.target.value + " %"; });
      F.addEventListener("change", function (e) {
        var n = e.target.name, z = e.target.value, p = S.ps[S.i], m = { a_fo: "fo", a_es: "es", a_ad: "ad", tx: "tx" }[n];
        if (n === "dz") { r.diseno = z; return ver(); } if (n === "a_ly") p.ly = z; else if (n === "t") p.t = +z; else if (n === "in") { if (e.target.checked) p.in = 1; else delete p.in; } else if (m) { z = z.trim(); if (z) p[m] = z; else delete p[m]; } else return; hecho();
      });
      F.onsubmit = function (e) { e.preventDefault(); guardar(); };
    }
    function rehacer(x) { if (!x || !x.d) return; conLetras(x.d); x.ps = (x.d.recuerdos || []).length ? raiz.AlbumSR.paginas(x.d) : []; x.hoja = null; }
    function escribirRecuerdo() {
      var v = velo('<form class="cu-nota" role="dialog" aria-label="' + esc(tx("esrec")) + '"><h2>' + esc(tx("esrec")) + '</h2><label>' + esc(tx("dia")) + '<input type="date" name="f" required max="' + D.hoy + '" value="' + hoyC() + '"></label><label>' + esc(tx("escribenota")) + '<textarea name="n" rows="4" maxlength="2000" required></textarea></label><div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", "textarea");
      v.querySelector(".no").onclick = v.cerrar; v.querySelector("form").onsubmit = function (e) { e.preventDefault(); var n = e.target.elements.n.value.trim(), f = e.target.elements.f.value; if (!n || !f || f > D.hoy) return; v.cerrar(); op.alCrear(f, { t: "", n: n }); };
    }
    /** El día de una imagen: el que trae su nombre (2026-11-23) o, si no, el del archivo. */
    function tomada(z) {
      var m = /(20\d\d)[-_.]?(0[1-9]|1[0-2])[-_.]?(0[1-9]|[12]\d|3[01])/.exec(z.name || ""), f = m ? m[1] + "-" + m[2] + "-" + m[3] : ""; if (!f && z.lastModified) { var d = new Date(z.lastModified); f = d.getFullYear() + "-" + dos(d.getMonth() + 1) + "-" + dos(d.getDate()); } return f && f <= D.hoy ? f : D.hoy;
    }
    function diaVisible() { return vista === "dia" && P.dia[pos.dia] && !cerrado ? (una ? P.dia[pos.dia].k : (P.dia[pos.dia + 1] || P.dia[pos.dia]).k) : hoyC(); }
    function archivos(l, e) { var fs = [].filter.call(l || [], function (f) { return /^image\//.test(f.type); }); if (!fs.length || !op.alArchivos || R.querySelector(".cu-velo") || document.querySelector("dialog[open]")) return; e.preventDefault(); if (vista !== "album" || cerrado) return op.alArchivos(diaVisible(), fs);
      // Sobre el Álbum, cada imagen entra en su propio día
      var por = {}; fs.forEach(function (z) { var f = tomada(z); (por[f] = por[f] || []).push(z); }); Object.keys(por).sort().reduce(function (p, f) { return p.then(function () { return op.alArchivos(f, por[f]); }); }, Promise.resolve()); }
    function pegar(e) { archivos(e.clipboardData && e.clipboardData.files, e); }
    addEventListener("paste", pegar); R.addEventListener("dragover", function (e) { if (op.alArchivos) e.preventDefault(); }); R.addEventListener("drop", function (e) { e.preventDefault(); archivos(e.dataTransfer.files, e); });

    function ponerLetra() { R.className = R.className.replace(/ l-[a-z]+/, " l-" + letra); Object.keys(AL).forEach(function (a) { rehacer(AL[a]); }); refrescar(); }
    /** Cómo se llama una página, para elegirle la letra. */
    function nombrePag(p, lado) {
      var t = tx("estapag"); if (!una) t += " (" + tx(lado) + ")"; if (p.t === "dia") t += ": " + fmt(deIso(p.k), { day: "numeric", month: "long" }); return t;
    }
    function elegirLetra() {
      var antes = letra, antesLT = JSON.stringify(LT), antesH = papel, antesHJ = JSON.stringify(HJ), guardada = false, alb = vista === "album", L = P[vista], i = pos[vista], ps = una ? [[L[i], ""]] : [[L[i], "izqa"], [L[i + 1], "dera"]];
      var op1 = [["*", tx("letodo")]]; if (op.alAjuste) { op1.push([libroC(alb), tx(alb ? "leal" : "lecu") + (SU ? "" : " " + anioC)]); ps.forEach(function (q) { if (q[0] && !/^(mas|espera|sinfotos)$/.test(q[0].t)) op1.push([clavePag(q[0]), nombrePag(q[0], q[1])]); }); }
      var actual = function (a) { return a === "*" ? letra : LT[a] || (a.indexOf("p:") === 0 && LT[libroC(alb)]) || letra; };
      var hojaEn = function (a) { return (a === "*" ? "" : HJ[a] || (a.indexOf("p:") === 0 && HJ[libroC(alb)])) || papel || (a.indexOf("p:dia:") === 0 || (a === "*" && !alb) || a.indexOf("l:") === 0 ? "rayas" : "lisa"); };
      var v = velo('<form class="cu-nota" role="dialog" aria-label="' + esc(tx("letrahoja")) + '"><h2>' + esc(tx("letrahoja")) + "</h2>" + (op1.length > 1 ? '<label class="en">' + esc(tx("lepara")) + '<select name="a">' + op1.map(function (o) { return '<option value="' + esc(o[0]) + '">' + esc(o[1]) + "</option>"; }).join("") + "</select></label>" : "") + Object.keys(LETRAS).map(function (k) { return '<label class="lt l-' + k + '"><input type="radio" name="l" value="' + k + '"' + (k === letra ? " checked" : "") + "><span>" + esc(tx("l_" + k)) + "</span><b>" + esc(tx("ejemplo")) + "</b></label>"; }).join("") + '<h2 class="hj-t">' + esc(tx("hojat")) + '</h2><fieldset class="hjs">' + HOJAS.map(function (k) { return '<label><input type="radio" name="h" value="' + k + '"' + (k === hojaEn("*") ? " checked" : "") + '><i class="h-' + k + '"><b class="rayas"></b></i><span>' + esc(tx("h_" + k)) + "</span></label>"; }).join("") + '</fieldset><div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("guardar")) + "</button></div></form>", op1.length > 1 ? "select" : "input:checked");
      var F = v.querySelector("form"), quitar = v.cerrar, en = function () { return F.elements.a ? F.elements.a.value : "*"; };
      v.cerrar = function () { quitar(); if (guardada) return; if (letra !== antes || papel !== antesH || JSON.stringify(LT) !== antesLT || JSON.stringify(HJ) !== antesHJ) { letra = antes; papel = antesH; LT = JSON.parse(antesLT); HJ = JSON.parse(antesHJ); ponerLetra(); } };
      F.onchange = function (e) {
                if (e.target.name === "a") { F.elements.l.value = actual(en()); F.elements.h.value = hojaEn(en()); return; }
        var k = e.target.value, a = en();
        if (e.target.name === "h") {   // la hoja se elige igual que la letra: para todo, para un libro o para una página
          if (a === "*") { papel = k; HJ = {}; } else if (a.indexOf("p:") === 0 && HJ[libroC(alb)] === k) delete HJ[a]; else HJ[a] = k;
          return ponerLetra();
        }
        if (a === "*") { letra = k; LT = {}; }   // para todo es para todo: se olvidan las de cada libro y cada página
        else if (a.indexOf("p:") === 0) { if (k === (LT[libroC(alb)] || letra)) delete LT[a]; else LT[a] = k; }
        else { if (k === letra) delete LT[a]; else LT[a] = k; }
        ponerLetra();
      };
      v.querySelector(".no").onclick = v.cerrar;
      F.onsubmit = function (e) { e.preventDefault(); guardada = true; if (op.alLetra && letra !== antes) op.alLetra(letra); if (op.alAjuste && JSON.stringify(LT) !== antesLT) op.alAjuste("letras", Object.keys(LT).length ? JSON.stringify(LT) : ""); if (op.alAjuste && JSON.stringify(HJ) !== antesHJ) op.alAjuste("hojas", Object.keys(HJ).length ? JSON.stringify(HJ) : ""); if (op.alHoja && papel !== antesH) op.alHoja(papel); v.cerrar(); };
    }

    /* ---------- Descargar ----------
     * Un solo lugar con dos caminos: «Mi cuaderno» (para guardar) y «Informe de mi cumbre» (para revisar y mostrar: el informe de la
     * Brújula que arma cada plataforma, por alInforme). El Ascenso financiero no sale en ninguno de los dos.
     * Un documento A5 (una página del cuaderno por hoja) con lo que se elija de un año. Al imprimir no se recorta nada: si un
     * texto no cabe, sigue en otra hoja; como todo va sobre los mismos renglones, nunca se parte una línea por la mitad. */
    function aniosConAlgo() { var o = {}; Object.keys(D.dias).forEach(function (f) { if (escrito(f)) o[f.slice(0, 4)] = 1; }); D.recuerdos.forEach(function (q) { if (q.f <= D.hoy) o[q.f.slice(0, 4)] = 1; }); COR.forEach(function (h) { if (h.f <= D.hoy) o[h.f.slice(0, 4)] = 1; }); Object.keys(D.meses).concat(Object.keys(D.anios)).forEach(function (k) { if (k.slice(0, 4) <= D.hoy.slice(0, 4)) o[k.slice(0, 4)] = 1; }); o[D.hoy.slice(0, 4)] = 1; return Object.keys(o).sort().reverse(); }
    function elegirImpresion() {
      var as = SU ? [SU] : aniosConAlgo(), sel = as.indexOf(anioC) >= 0 ? anioC : as[0];
      var cam = function (k, si) { return '<label class="cam"><input type="radio" name="que" value="' + k + '"' + (si ? " checked" : "") + "><span><b>" + esc(tx("d_" + k)) + "</b>" + esc(tx("d_" + k + "d")) + "</span></label>"; };
      var v = velo('<form class="cu-nota" role="dialog" aria-label="' + esc(tx("descargar")) + '"><h2>' + esc(tx("descargar")) + "</h2>" + (op.alInforme && !SU ? '<div class="cams">' + cam("cuaderno", 1) + cam("informe") + "</div>" : "") + "<label>" + esc(tx("anio")) + '<select name="a">' + as.map(function (a) { return "<option" + (a === sel ? " selected" : "") + ">" + a + "</option>"; }).join("") + "</select></label><fieldset data-si=\"cuaderno\">" +
        [["portada", 1], ["cumbre", 1], ["anio", 1], ["mes", 1], ["dia", 1], ["album", 1], ["fondo", 1]].filter(function (c) { return !SU || /portada|album|fondo/.test(c[0]); }).map(function (c) { return '<label class="op"><input type="checkbox" name="' + c[0] + '" checked>' + esc(tx(c[0])) + "</label>"; }).join("") + '</fieldset><fieldset data-si="informe" hidden>' + ["completo", "resumen"].map(function (k, i) { return '<label class="op"><input type="radio" name="tam" value="' + k + '"' + (i ? "" : " checked") + ">" + esc(tx("d_" + k)) + "</label>"; }).join("") + '</fieldset><p class="nt" data-si="cuaderno">' + esc(tx("impd")) + '</p><p class="err" role="alert"></p><div><button type="button" class="no">' + esc(tx("cancelar")) + '</button><button class="ok">' + esc(tx("descargar")) + "</button></div></form>", op.alInforme && !SU ? "[name=que]" : "select");
      v.querySelector("form").onchange = function (e) { v.querySelector(".err").textContent = ""; if (e.target.name === "que") [].forEach.call(v.querySelectorAll("[data-si]"), function (z) { z.hidden = z.getAttribute("data-si") !== e.target.value; }); };
      v.querySelector(".no").onclick = v.cerrar;
      v.querySelector("form").onsubmit = function (e) {
        e.preventDefault(); var q = {}, f = e.target;
        // El informe es el de la Brújula de ese año; si ese año no tiene, el de la general
        if (op.alInforme && !SU && f.elements.que.value === "informe") { var an = f.elements.a.value, tiene = function (b) { return b && ((b.cumbre || "").trim() || (b.camps || []).some(function (z) { return (z.t || "").trim(); })); }; if (!tiene(D.brujulas[an])) an = ""; if (!an && !tiene(D.brujulas[""])) { v.querySelector(".err").textContent = tx("d_sin"); return; } op.alInforme(an, f.elements.tam.value === "resumen"); v.cerrar(); return; }
        ["portada", "cumbre", "anio", "mes", "dia", "album", "fondo"].forEach(function (k) { q[k] = !!(f.elements[k] && f.elements[k].checked); });
        var ok = v.querySelector(".ok"); ok.disabled = true; ok.textContent = tx("preparando");
        documento(f.elements.a.value, q).then(function (h) { if (!h) { ok.disabled = false; ok.textContent = tx("descargar"); v.querySelector(".err").textContent = tx("impnada"); return; } var n = SU ? tx("album") + " " + ((AL[SU] && AL[SU].d && AL[SU].d.titulo) || "") : tx("titulo") + " " + f.elements.a.value; return Promise.resolve((op.alImprimir || imprimirWeb)(h, n)).then(v.cerrar); });
      };
    }
    /** El Álbum de un año con las páginas que se diseñaron (o null si no hay o no se pudo leer). */
    function albumDe(a) {
      var x = AL[a]; if (!conAlbum()) return Promise.resolve(null); if (x && x.d && x.ps && !x.viejo) return Promise.resolve(x.ps.length ? x : null);
      return Promise.resolve(op.album(a)).then(function (d) { return d && raiz.AlbumSR.medir(d); }).then(function (d) { if (d) conLetras(d); return d && (d.recuerdos || []).length ? { d: d, ps: raiz.AlbumSR.paginas(d) } : null; }).catch(function () { return null; });
    }
    function documento(a, q) { return (q.album ? albumDe(a) : Promise.resolve(null)).then(function (x) { return armarDoc(a, q, x); }); }
    function armarDoc(a, q, alb) {
      var sombra = "";
      var hs = [], pon = function (t, p, cls) { p = Object.assign({ t: t }, p); vista = t === "album" ? "album" : "mes"; hs.push('<section class="pg ' + (hs.length % 2 ? "i" : "d") + " " + (cls || "") + " l-" + letraDe(p) + claseHoja(p) + '">' + cuerpoDe(p) + "</section>"); }, de = function (l) { return l.filter(function (p) { return p.k && p.k.slice(0, 4) === a && (p.t !== "dia" || escrito(p.k) || REC[p.k]); }); }, antesC = anioC, dias, LC, n = 0, vistaA = vista; anioC = a; LC = listas(); dias = de(LC.dia); imprimiendo = true;
      try {
        if (q.portada && !SU) { hs.push('<section class="pg tapa t-' + colorDe(a) + '">' + rotulo(a) + "</section>"); }
        if (q.cumbre) { var mz = mensuales(a), hay4 = { cumbre1: ((brujula() || {}).cumbre || "").trim(), cumbre2: delAnio().length, cumbre3: mz.some(function (z) { return (z.m.d || []).length; }), cumbre4: coronados().length || delAnio().some(function (z) { return avance(z) >= 1; }) || mz.some(function (z) { return z.m.p >= 1; }) }; LC.cumbre.forEach(function (p) { if (hay4[p.t]) { pon(p.t, p); n++; } }); }
        if (q.anio) { pon("anio1", { k: a }); pon("anio2", { k: a }); n++; }
        for (var m = 1; m <= 12; m++) { var k = a + "-" + dos(m), x = D.meses[k] || {}, ds = dias.filter(function (p) { return p.k.slice(0, 7) === k; }), hay = (x.metas || []).length || (x.logros || "").trim() || (x.agradecido || "").trim();
          if (q.mes && k <= D.hoy.slice(0, 7) && (ds.length || hay)) { pon("mes1", { k: k }); if (hay) pon("mes2", { k: k }); n++; } if (q.dia) ds.forEach(function (p) { pon("dia", p); n++; }); }
        if (alb) {
          if (q.portada) hs.push('<section class="pg tapa alb t-' + colorAlb(a) + '">' + rotuloAlbum(deAlbum(alb, a)) + "</section>");
          // Las hojas del Álbum tal como se diseñaron: cada una en su sombra (la monta «seguir») para no mezclar los dos estilos
          var alto = raiz.AlbumSR.alto(alb.d), vert = alto > 252, ky = vert ? 210 / alto : 148 / 210; if (NO["guarda:" + a]) pon("guarda", {});
          sombra = (raiz.AlbumSR.css.replace(/@import url\([^)]*\);/, "") + raiz.AlbumSR.materiales(alb.d, false)).replace(/url\((?!["'#]|[a-z]+:)([^)]+)\)/g, function (_, u) { return "url(" + new URL(u, document.baseURI).href + ")"; }) + ".alb .pg{background:none!important}.alb .hoja-t{display:none}.alb{width:210mm;transform-origin:0 0;--papel:#F5EFE3;transform:translateY(" + (vert ? 0 : (210 - alto * ky) / 2) + "mm) scale(" + 148 / 210 + "," + ky + ")}.alb .meta,.alb .pie{font-size:4.2mm}.alb .folio{display:none}";
          alb.ps.forEach(function (p) { var hj = HJ["p:a:" + a + ":" + p.clave] || HJ["a:" + a] || papel; hs.push('<section class="pg hj-alb ' + (hs.length % 2 ? "i" : "d") + (hj && p.tipo !== "blanca" ? " hx-" + hj : "") + '"><div class="hoja-alb"></div><template class="hoja-t"><div class="alb ' + raiz.AlbumSR.clase(alb.d) + '">' + p.html + "</div></template></section>"); n++; });
        } else if (q.album) { var fs = []; D.recuerdos.slice().sort(function (y, z) { return y.f < z.f ? -1 : 1; }).forEach(function (p) { if (p.f.slice(0, 4) === a) (p.fotos || []).forEach(function (f) { fs.push([p, f]); }); }); for (var i = 0; i < fs.length; i += 2) { pon("album", { x: fs.slice(i, i + 2) }, "alb-p"); n++; } }
      } finally { imprimiendo = false; vista = vistaA; anioC = antesC; listas(); }
      if (!n) return Promise.resolve("");
      var t = document.createElement("template"); t.innerHTML = hs.join(""); var ims = [].slice.call(t.content.querySelectorAll("img[data-r]"));
      return Promise.all(ims.map(function (z) { return url(z.dataset.r).then(function (s) { if (s) z.setAttribute("src", s); else z.closest(".ft").style.visibility = "hidden"; }); })).then(function () {
        var c = document.createElement("div"); c.appendChild(t.content); var css = (document.querySelector('link[href*="cuaderno.css"]') || {}).href || "cuaderno.css", dir = new URL(".", css).href;
        return '<!doctype html><html lang="' + esc(lang) + '"><head><meta charset="utf-8"><base href="' + esc(dir) + '"><title>' + esc(tx("titulo") + " " + a) + '</title><link rel="stylesheet" href="' + esc(css) + '"><style>@page{size:148mm 210mm;margin:0}html,body{margin:0;background:#fff}.cu.papel{position:static;inset:auto;overflow:visible;background:none;--u:1.48mm;-webkit-print-color-adjust:exact;print-color-adjust:exact}.cu.papel .pg{position:relative;inset:auto;width:148mm;height:209.9mm;border-radius:0;break-after:page;page-break-after:always;break-inside:avoid;padding-bottom:calc(var(--u)*9)}.cu.papel .pg:last-child{break-after:auto;page-break-after:auto}.papel .pg::after,.papel .pg-pie{display:none}.papel .mano{display:block;position:relative;-webkit-line-clamp:none}.papel .rayas{height:0;flex:none;flex-grow:0}.papel .rayas{background:none;position:relative}.papel .rayas u{position:absolute;left:0;right:0;height:.22mm;background:#DDD0B8}.cu.papel .tapa{background-position:center;background-size:cover;padding:0}.papel .h-lisa .rayas u{display:none}.papel .h-puntos .rayas u{height:0;background:none;border-top:.45mm dotted #C4B391}.papel .rayas s{position:absolute;top:0;bottom:0;width:.2mm;background:#DDD0B8}.papel .cal button,.papel .mns button{color:inherit}.papel .sigue{margin-top:0}.cu.papel .hj-alb{padding:0}' + "" + (q.fondo ? "" : ".cu.papel .pg:not(.tapa){background:#fff}") + "</style></head><body><div data-l=\"" + Object.keys([letra].concat(Object.keys(LT).map(function (k) { return LT[k]; })).reduce(function (o, k) { if (k !== "imprenta") o[k] = 1; return o; }, {})).join(",") + "\" class=\"cu papel l-" + letra + "\">" + c.innerHTML + "</div>" + (sombra ? '<template id="alb-css"><style>' + sombra + "</style></template>" : "") + "<script>(" + seguir.toString() + ")()<\/script></body></html>";
      });
    }
    /** Va dentro del documento: cuando cargan letras y fotos, ajusta los renglones a líneas enteras y pasa a otra hoja lo que no cupo. */
    function seguir() {
      var est = document.getElementById("alb-css"), dentro = [];
      [].forEach.call(document.querySelectorAll(".hoja-t"), function (t) {
        var h = t.previousElementSibling, s = h.attachShadow({ mode: "open" }), g, c; s.appendChild(est.content.cloneNode(true)); s.appendChild(t.content); t.remove(); dentro = dentro.concat([].slice.call(s.querySelectorAll("img")));
        g = s.querySelector(".pg"); c = g && getComputedStyle(g).getPropertyValue("--papel").trim(); if (c) h.parentNode.style.backgroundColor = c; if (g && (/ fo-|BLANCO/.test(g.className) || /BLANCO/.test(s.querySelector(".alb").className))) h.parentNode.style.backgroundImage = "none";
      });
      var fin = function () {
        var U = document.querySelector(".pg").getBoundingClientRect().width / 100, L = 7.6 * U;
        [].slice.call(document.querySelectorAll(".pg .rayas")).forEach(function (c) {
          var pg = c.closest(".pg"), alto = function (g, q) { return Math.max(1, Math.floor((g.getBoundingClientRect().bottom - 9 * U - q.getBoundingClientRect().top) / L + .02)); }, n = alto(pg, c), total = Math.round(c.scrollHeight / L), d = document.createElement("div"); while (c.firstChild) d.appendChild(c.firstChild); c.appendChild(d); total = Math.ceil(d.getBoundingClientRect().height / L - .05); 
          // Un título nunca queda solo al pie: pasa a la hoja siguiente con su texto
          var tits = [].map.call(d.querySelectorAll("h4"), function (h) { return Math.round((h.getBoundingClientRect().top - d.getBoundingClientRect().top) / L); }), cabe = function (desde, m) { return m > 1 && desde + m < total && tits.indexOf(desde + m - 1) >= 0 ? m - 1 : m; };
          n = cabe(0, n); c.style.height = n * L + "px";
          var hecho = n, tras = pg, cab = pg.querySelector(".dia-c,h2");
          while (hecho < total) { var o = document.createElement("section"); o.className = pg.className; if (cab) o.appendChild(cab.cloneNode(true)); var q = c.cloneNode(true); if (!cab) q.classList.add("sigue"); o.appendChild(q); tras.after(o); var m = cabe(hecho, alto(o, q)); q.style.height = m * L + "px"; q.style.clipPath = "inset(" + .13 * L + "px 0 0 0)"; q.querySelector("div").style.marginTop = -hecho * L + "px"; hecho += m; tras = o; }
        });
        // Los renglones, como líneas de verdad: nítidos en papel y en cualquier visor de PDF
        [].forEach.call(document.querySelectorAll(".pg .rayas"), function (c) { for (var k = 1, t = Math.round(c.getBoundingClientRect().height / L); k <= t; k++) { var u = document.createElement("u"); u.style.top = "calc(" + k + " * 7.6 * var(--u) - .22mm)"; c.insertBefore(u, c.firstChild); } if (c.closest(".h-cuadros")) for (var j = 1, w = Math.floor(c.getBoundingClientRect().width / L); j <= w; j++) { var z = document.createElement("s"); z.style.left = "calc(" + j + " * 7.6 * var(--u))"; c.insertBefore(z, c.firstChild); } });
        window.LISTO = true;
      };
      Promise.all([document.fonts ? Promise.all(document.querySelector("[data-l]").dataset.l.split(",").filter(Boolean).map(function (l) { return document.fonts.load("20px '" + l.charAt(0).toUpperCase() + l.slice(1) + " SR'"); })).then(function () { return document.fonts.ready; }) : 0].concat([].slice.call(document.images).concat(dentro).map(function (i) { return i.complete ? 0 : new Promise(function (ok) { i.onload = i.onerror = ok; }); }))).then(fin, fin);
    }
    function imprimirWeb(html, nombre) {
      return new Promise(function (ok) {
        var f = document.createElement("iframe"); f.title = nombre; f.style.cssText = "position:fixed;right:0;bottom:0;width:600px;height:800px;border:0;opacity:0;pointer-events:none;z-index:-1"; document.body.appendChild(f); f.srcdoc = html; var t0 = Date.now();
        (function mirar() { var w = f.contentWindow; if (!(w && w.LISTO) && Date.now() - t0 < 30000) return setTimeout(mirar, 120); var antes = document.title; document.title = nombre; w.focus(); w.print(); document.title = antes; setTimeout(function () { f.remove(); }, 60000); ok(); })();
      });
    }

    /* ---------- Vida ---------- */
    function normal(d) { return { hoy: d.hoy, dias: d.dias || {}, recuerdos: (d.recuerdos || []).filter(function (r) { return /^\d{4}-\d\d-\d\d$/.test(r.f || ""); }), meses: d.meses || {}, anios: d.anios || {}, brujulas: d.brujulas || {}, metas: d.metas || [], nombre: String(d.nombre || "").trim() }; }
    function refrescar() { var p = P[vista][pos[vista]], k = p && (p.k || (P[vista][pos[vista] + 1] || {}).k); cache = {}; P = listas(); pintarBrujula(); if (cerrado) { pintarEstante(); portada(); } if (k) pos[vista] = Math.max(0, P[vista].findIndex(function (q) { return q.k === k; })); pintar(); }
    function poner(d) { if (aire) return setTimeout(function () { poner(d); }, 200); var ya = {}; D.recuerdos.forEach(function (r) { ya[r.id] = 1; }); D = normal(d); Object.keys(AL).forEach(function (a) { AL[a].viejo = true; }); var n = D.recuerdos.filter(function (r) { return !ya[r.id] && r.fotos && r.fotos.length; })[0]; nuevo = n ? n.id : null; if (vista === "album" && !cerrado) { var w = D.recuerdos.filter(function (r) { return !ya[r.id] && !/^post:/.test(String(r.id)); })[0]; if (w) cayo = String(w.id); } refrescar(); if (n && vista === "dia" && !cerrado) ir("dia", n.f); setTimeout(function () { nuevo = null; }, 900); }
    function cerrar() { removeEventListener("keydown", teclas, true); removeEventListener("paste", pegar); removeEventListener("resize", ajustar); R.remove(); if (op.alCerrar) op.alCerrar(); }
    function ajustar() { if (aire) { A.classList.remove("si"); aire = null; toma = null; } medir(); if (!cerrado) tapa.style.visibility = "hidden"; refrescar(); }
    D = normal(op.datos); if (op.dia && op.dia <= D.hoy) extra[op.dia] = 1; (op.en || document.body).appendChild(R); pintarEstante(); medir(); P = listas(); pos.dia = P.dia.findIndex(function (p) { return p.k === (op.dia && op.dia <= D.hoy ? op.dia : D.hoy); }); pos.mes = P.mes.length - 2; 
    pintar(); pintarBrujula(); addEventListener("resize", ajustar); R.focus({ preventScroll: true });
    if (op.abierto) { cerrado = false; portada(); tapa.style.visibility = "hidden"; } else if (op.dia || op.vista) setTimeout(abrirTapa, quieto ? 0 : 700);
    /** Va al Álbum de un año, esté el cuaderno abierto o cerrado; n: a cuál de sus páginas. */
    function irAlbum(a, n) { if (aire) return setTimeout(function () { irAlbum(a, n); }, 200); if (a && a !== anioC) cambiarAnio(a); if (cerrado) { vista = "album"; cache = {}; pintar(); pintarEstante(); portada(); abrirTapa(); } else if (n == null) ir("album"); else if (vista === "album") { var j = P.album.findIndex(function (p) { return p.t === "hoja" && p.n === n; }); if (j >= 0) { if (!una) j -= j % 2; if (j !== pos.album) pasar(j > pos.album ? 1 : -1, j); } } }
    return { album: irAlbum, datos: poner, ir: ir, cerrar: cerrar, abrir: abrirTapa, fijar: function (d, q) { var a = levantar(d, H); if (a) { a.q = [q[0] * W, q[1] * H]; doblar(); } } };
  }

  /* En las apps: la página index.html abre el cuaderno y habla con Kotlin o Swift por mensajes. */
  function app(d) {
    var avisar = function (o) { var s = JSON.stringify(o); if (raiz.SuRouteApp) raiz.SuRouteApp.mensaje(s); else if (raiz.webkit && webkit.messageHandlers && webkit.messageHandlers.suroute) webkit.messageHandlers.suroute.postMessage(s); }, espera = {};
    raiz.CUADERNO = abrir({ suelto: d.suelto, ajustes: d.ajustes, alAjuste: function (k, v) { avisar({ que: "ajuste", k: k, v: v }); }, alAgenda: function (f, o) { avisar({ que: "agenda", f: f, o: o }); }, alMes: function (f, o) { avisar({ que: "mes", f: f, o: o }); }, alAnio: function (f, o) { avisar({ que: "anio", f: f, o: o }); }, hoja: d.hoja, nombre: d.nombre, alHoja: function (v) { avisar({ que: "hoja", v: v }); }, alNombre: function (v) { avisar({ que: "nombre", v: v }); }, alCambiar: function (id, o, a) { avisar({ que: "cambiar", id: id, t: o.t, n: o.n, f: o.f, a: a }); }, alSacar: function (k, v, a) { avisar({ que: "sacar", k: k, v: v, a: a }); }, alCrear: function (f, o) { avisar({ que: "crear", f: f, t: o.t, n: o.n }); }, datos: d.datos, dia: d.dia, idioma: d.idioma, noche: d.noche, letra: d.letra, alLetra: function (k) { avisar({ que: "letra", v: k }); }, tapas: d.tapas, alTapa: function (v) { avisar({ que: "tapas", v: v }); }, foto: function (r) { return /^https?:/.test(r) ? r : new Promise(function (ok) { espera[r] = ok; avisar({ que: "foto", r: r }); }); },
      alGuardar: function (f, o) { avisar({ que: "guardar", f: f, v: o.v, a: o.a, g: o.g }); }, alFoto: function (f) { avisar({ que: "nueva", f: f }); }, alImprimir: function (h, n) { avisar({ que: "imprimir", h: h, n: n }); }, alPortada: function (a, o) { avisar({ que: "portada", f: a, o: o }); }, alInforme: function (a, r) { avisar({ que: "informe", f: a, r: r ? "1" : "" }); }, alBrujula: function (a) { avisar({ que: "brujula", f: a ? String(a) : "" }); }, alAcomodar: function (id, o, a) { avisar({ que: "acomodar", id: id, o: o, f: a }); }, alDatos: function (id) { avisar({ que: "datos", id: id }); }, alRevista: function (a) { avisar({ que: "revista", f: a }); }, alEditar: function (id, f, k, a) { avisar({ que: "editar", id: id, f: f, k: k, a: a }); }, alAlbum: function (a) { avisar({ que: "album", f: a }); }, vista: d.vista, anio: d.anio, album: d.album ? function (a) { return new Promise(function (ok) { var k = "alb:" + a, ya = espera[k]; espera[k] = ya ? function (x) { ya(x); ok(x); } : ok; avisar({ que: "albumDatos", f: a }); }); } : null, alCerrar: function () { avisar({ que: "cerrar" }); } });
    raiz.CUADERNO.albumDatos = function (a, x) { if (espera["alb:" + a]) { espera["alb:" + a](x); delete espera["alb:" + a]; } };
    raiz.CUADERNO.foto = function (r, u) { if (espera[r]) { espera[r](u); delete espera[r]; } };
  }
  raiz.CuadernoSR = { abrir: abrir, app: app };
})(window);
