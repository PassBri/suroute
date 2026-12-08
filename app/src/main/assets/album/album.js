/* =====================================================================================
 * Álbum de SuRoute: el mismo motor para la web, Android (WebView) e iPhone (WKWebView).
 * Arma las páginas de 21 × 21 cm con cuatro diseños (ANTIGUO, BLANCO, PASTEL, EXPEDICION):
 *   portada · apertura del año · los recuerdos (plantillas según cuántas fotos haya) · cada viaje
 *   como una Expedición (la ruta de sus campamentos y sus datos, como el «Travel Book» de Polarsteps)
 *   · la carta de cierre · la contraportada.
 * Modos: "revista" (vista previa pasando páginas a doble hoja) e "imprimir" (una página por hoja, para el PDF).
 * datos = { diseno, titulo, subtitulo, frase, carta, firma, idioma, tx:{…textos…},
 *           recuerdos:[{ id, fecha:"aaaa-mm-dd", fin?, ocasion?, titulo?, nota?, lugar?, viaje?, fotos:[{ src, w, h }] }] }
 * ===================================================================================== */
(function (raiz) {
  "use strict";
  var DISENOS = ["ANTIGUO", "BLANCO", "PASTEL", "EXPEDICION"];
  var FORMATOS = { CUADRADO: { ancho: 210, alto: 210 }, VERTICAL: { ancho: 210, alto: 280 } };
  function formato(d) { return FORMATOS[d.formato] ? d.formato : "CUADRADO"; }
  var PPP_MIN = 200; // por debajo de 200 puntos por pulgada la foto impresa ya se ve suave
  function esc(s) { return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function txt(d, k, def) { return (d.tx && d.tx[k]) || def; }
  function fecha(d, iso, conAnio) {
    if (!iso) return "";
    var p = iso.split("-"), f = new Date(+p[0], +p[1] - 1, +p[2] || 1);
    try { return f.toLocaleDateString(d.idioma || "es", conAnio ? { day: "numeric", month: "long", year: "numeric" } : { day: "numeric", month: "long" }); } catch (e) { return iso; }
  }
  function rango(d, r) { return r.fin && r.fin !== r.fecha ? fecha(d, r.fecha) + " – " + fecha(d, r.fin) : fecha(d, r.fecha); }
  function ocasion(d, r) { return r.ocasion && d.tx && d.tx.ocasiones ? d.tx.ocasiones[r.ocasion] || "" : ""; }
  function pie(d, r) { return [r.titulo || ocasion(d, r), rango(d, r), r.lugar].filter(Boolean).map(esc).join(" · "); }
  function dias(a, b) { var x = new Date(a), y = new Date(b || a); return Math.max(1, Math.round((y - x) / 864e5) + 1); }

  /* ---------- Las piezas de cada página ---------- */
  var MARCA = '<svg class="marca-sr" viewBox="0 0 100 100" aria-hidden="true"><path d="M41.45 85.53A38 38 0 1 1 58.55 85.53" fill="none" stroke="var(--lacre)" stroke-width="2.7"/><circle cx="50" cy="86.50" r="3.7" fill="var(--lacre)"/></svg>';
  var MONTANA = '<svg class="medallon" viewBox="0 0 200 200" aria-hidden="true"><defs><clipPath id="albclip"><circle cx="100" cy="96" r="70"/></clipPath></defs><circle cx="100" cy="96" r="70" fill="var(--hoja-clara)"/><g clip-path="url(#albclip)"><path d="M26 140 L72 84 L90 104 L118 66 L176 140 L176 200 L26 200Z" fill="var(--monte)"/><path d="M110 77 L118 66 L126 78 Z" fill="var(--hoja-clara)"/><circle cx="142" cy="70" r="9" fill="var(--sol)"/><rect x="0" y="140" width="200" height="60" fill="var(--hoja-clara)" opacity=".55"/></g><path d="M82.9 171.06 A76 76 0 1 1 117.1 171.06" fill="none" stroke="var(--lacre)" stroke-width="2.4"/><circle cx="100" cy="173" r="5.2" fill="var(--lacre)"/></svg>';
  function foto(f, clase) {
    if (!f) return "";
    // El encuadre: el punto que la persona eligió (fx, fy en %) queda a la vista cuando la foto se recorta
    var pos = f.fx != null || f.fy != null ? ' style="object-position:' + Math.max(0, Math.min(100, +f.fx || 50)) + "% " + Math.max(0, Math.min(100, +f.fy || 50)) + '%"' : "";
    return '<div class="ft ' + (clase || "") + '"><img src="' + esc(f.src) + '" alt="" decoding="sync"' + pos + "></div>";
  }
  function pag(tipo, cuerpo, extra) { return { tipo: tipo, html: '<section class="pg pg-' + tipo + (extra ? " " + extra : "") + '">' + cuerpo + "</section>" }; }
  function nota(r) { return r.nota ? '<p class="nota">' + esc(r.nota) + "</p>" : ""; }

  /* ---------- Plantillas de recuerdo ---------- */
  function paginasRecuerdo(d, r, n) {
    var fs = r.fotos || [], out = [], cab = '<p class="pie">' + pie(d, r) + "</p>";
    if (!fs.length) { if (r.titulo || r.nota) out.push(pag("cita", '<div class="cita-c"><p class="cita-t">' + esc(r.nota || r.titulo) + '</p><p class="pie">' + pie(d, r) + "</p></div>")); return out; }
    var buena = function (f) { return Math.max(f.w || 0, f.h || 0) >= 1650; };
    if (r.ly === "COMPLETA" || r.ly === "UNA") {
      fs.forEach(function (f, k) {
        out.push(r.ly === "COMPLETA"
          ? pag("completa", foto(f, "sangre") + (k ? "" : '<div class="pie-sobre">' + pie(d, r) + "</div>"))
          : pag("una", foto(f, "marco") + '<div class="texto">' + (k ? "" : cab + nota(r)) + "</div>"));
      });
      if (r.ly === "COMPLETA" && r.nota) out.push(pag("cita", '<div class="cita-c"><p class="cita-t">' + esc(r.nota) + '</p><p class="pie">' + pie(d, r) + "</p></div>"));
      return out;
    }
    if (fs.length === 1) {
      out.push(buena(fs[0]) && n % 3 === 0 && !r.nota
        ? pag("completa", foto(fs[0], "sangre") + '<div class="pie-sobre">' + pie(d, r) + "</div>")
        : pag("una", foto(fs[0], "marco") + '<div class="texto">' + cab + nota(r) + "</div>"));
      return out;
    }
    if (fs.length === 2) { out.push(pag("dos", foto(fs[0], "a") + foto(fs[1], "b") + '<div class="texto">' + nota(r) + cab + "</div>")); return out; }
    if (fs.length === 3) { out.push(pag("tres", foto(fs[0], "a") + foto(fs[1], "b") + foto(fs[2], "c") + '<div class="texto">' + cab + nota(r) + "</div>")); return out; }
    for (var i = 0; i < fs.length; i += 4) {
      var g = fs.slice(i, i + 4);
      if (g.length < 4 && i > 0) { var resto = { fotos: g, fecha: r.fecha }; out = out.concat(paginasRecuerdo(d, resto, 1)); break; }
      out.push(pag("cuatro", g.map(function (f, k) { return foto(f, "c" + k); }).join("") + (i === 0 ? '<div class="texto">' + cab + (r.nota ? '<p class="nota corta">' + esc(r.nota) + "</p>" : "") + "</div>" : "")));
    }
    return out;
  }

  /* ---------- Una Expedición: la ruta de sus campamentos y sus datos ---------- */
  function aperturaViaje(d, nombre, rs, cinta) {
    var lugares = [], fotos = 0, ini = rs[0].fecha, fin = rs[0].fin || rs[0].fecha;
    rs.forEach(function (r) { if (r.lugar && lugares.indexOf(r.lugar) < 0) lugares.push(r.lugar); fotos += (r.fotos || []).length; if (r.fecha < ini) ini = r.fecha; var f = r.fin || r.fecha; if (f > fin) fin = f; });
    var pts = lugares.length ? lugares : [nombre], n = pts.length, camino = "", marcas = "";
    pts.forEach(function (l, i) {
      var t = n === 1 ? 0.5 : i / (n - 1), x = 24 + t * 152, y = 150 - t * 96 + (i % 2 ? 14 : -6);
      camino += (i ? " L" : "M") + x.toFixed(1) + " " + y.toFixed(1);
      marcas += '<circle cx="' + x.toFixed(1) + '" cy="' + y.toFixed(1) + '" r="' + (i === n - 1 ? 4.5 : 3.2) + '" fill="' + (i === n - 1 ? "var(--lacre)" : "var(--oro)") + '"/><text x="' + x.toFixed(1) + '" y="' + (y + (i % 2 ? 14 : -9)).toFixed(1) + '" text-anchor="middle">' + esc(l) + "</text>";
    });
    var portada = (rs.filter(function (r) { return (r.fotos || []).length; })[0] || {}).fotos;
    return pag("viaje", '<p class="cinta">' + esc(cinta || txt(d, "expedicion", "Expedición")) + '</p><h2>' + esc(nombre) + '</h2><p class="pie">' + esc(fecha(d, ini) + (fin !== ini ? " – " + fecha(d, fin, true) : "")) + "</p>" +
      '<svg class="ruta" viewBox="0 0 200 190" aria-hidden="true"><path d="' + camino + '" fill="none" stroke="var(--lacre)" stroke-width="1.6" stroke-dasharray="3 4" stroke-linecap="round"/>' + marcas + "</svg>" +
      '<div class="datos"><div><b>' + (cinta ? rs.length : dias(ini, fin)) + "</b><span>" + esc(cinta ? txt(d, "recuerdos", "recuerdos") : txt(d, "dias", "días")) + "</span></div><div><b>" + lugares.length + "</b><span>" + esc(txt(d, "lugares", "lugares")) + "</span></div><div><b>" + fotos + "</b><span>" + esc(txt(d, "fotos", "fotos")) + "</span></div></div>" +
      (portada ? foto(portada[0], "viaje-ft") : ""));
  }

  /** Por fecha y, si la persona los acomodó a mano, en su orden. Lo que no está en su orden (algo nuevo) entra junto a lo de su misma fecha. */
  function ordenar(items, orden, fechaDe) {
    var base = items.slice().sort(function (a, b) { var x = fechaDe(a), y = fechaDe(b); return x < y ? -1 : x > y ? 1 : 0; });
    if (!orden || !orden.length) return base;
    var pos = {}; orden.forEach(function (id, i) { pos[id] = i; });
    var dentro = base.filter(function (x) { return pos[x.id] != null; }).sort(function (a, b) { return pos[a.id] - pos[b.id]; });
    base.forEach(function (x) {
      if (pos[x.id] != null) return;
      var i = 0; for (var j = dentro.length - 1; j >= 0; j--) if (fechaDe(dentro[j]) <= fechaDe(x)) { i = j + 1; break; }
      dentro.splice(i, 0, x);
    });
    return dentro;
  }

  /** Todas las páginas, en orden (con pareja: el total siempre es par, como un libro). */
  function paginas(d) {
    var rs = ordenar(d.recuerdos || [], d.orden, function (r) { return r.fecha; });
    var nFotos = 0, viajes = {}, nViajes = 0;
    rs.forEach(function (r) { nFotos += (r.fotos || []).length; if (r.viaje) { if (!viajes[r.viaje]) { viajes[r.viaje] = []; nViajes++; } viajes[r.viaje].push(r); } });
    var out = [];
    out.push(d.portadaFoto
      ? pag("portada", foto(d.portadaFoto, "tapa") + '<div class="banda">' + MARCA + '<h1>' + esc(d.titulo) + "</h1>" + (d.subtitulo ? '<p class="sub">' + esc(d.subtitulo) + "</p>" : "") + "</div>", "con-foto")
      : pag("portada", MONTANA + '<h1>' + esc(d.titulo) + "</h1>" + (d.subtitulo ? '<p class="sub">' + esc(d.subtitulo) + "</p>" : "")));
    out.push(pag("apertura", '<p class="anio">' + esc(d.subtitulo || "") + '</p><i class="filete"></i>' + (d.frase ? '<p class="frase">' + esc(d.frase) + "</p>" : "") +
      '<p class="cuenta">' + [rs.length + " " + txt(d, "recuerdos", "recuerdos"), nViajes ? nViajes + " " + txt(d, nViajes === 1 ? "viaje" : "viajes", nViajes === 1 ? "viaje" : "viajes") : "", nFotos + " " + txt(d, "fotos", "fotos")].filter(Boolean).map(esc).join(" · ") + "</p>"));
    var todos = rs.filter(function (r) { return r.lugar; }).map(function (r) { return r.lugar; }).filter(function (l, i, a) { return a.indexOf(l) === i; });
    if (!d.soloViaje && todos.length >= 2) out.push(aperturaViaje(d, txt(d, "anioLugares", "Tu año en lugares"), rs, txt(d, "resumen", "Resumen")));
    var hechos = {}, n = 0;
    rs.forEach(function (r) {
      if (r.viaje) {
        if (hechos[r.viaje]) return; hechos[r.viaje] = 1;
        out.push(aperturaViaje(d, r.viaje, viajes[r.viaje]));
        viajes[r.viaje].forEach(function (x) { out = out.concat(paginasRecuerdo(d, x, n++)); });
      } else out = out.concat(paginasRecuerdo(d, r, n++));
    });
    if (d.carta) out.push(pag("carta", '<div class="carta-c"><p class="carta-t">' + esc(d.carta).replace(/\n/g, "<br>") + "</p>" + (d.firma ? '<p class="firma">' + esc(d.firma) + "</p>" : "") + "</div>" + MARCA));
    if ((out.length + 1) % 2) out.push(pag("blanca", '<p class="mano">' + esc(txt(d, "aMano", "Para escribir a mano")) + "</p>"));
    out.forEach(function (p, i) { if (/^(una|dos|tres|cuatro|cita|viaje|carta|blanca)$/.test(p.tipo)) p.html = p.html.replace(/<\/section>$/, '<span class="folio">' + (i + 1) + "</span></section>"); });
    out.push(pag("contra", (d.logo ? '<img class="logo-sr" src="' + esc(d.logo) + '" alt="SuRoute">' : MARCA) + '<p class="lema">' + esc(txt(d, "lema", "Tu vida es la montaña. Cada día es un paso.")) + '</p><p class="marca">' + esc(d.logo ? txt(d, "metodo", "Método Ruta a la Cima") : txt(d, "marca", "SuRoute · Ruta a la Cima")) + "</p>"));
    return out;
  }

  /** Las fotos que se verán suaves al imprimir, con la página donde quedan. */
  function calidad(d) {
    var v = formato(d) === "VERTICAL", avisos = [], mm = { completa: v ? 280 : 210, una: v ? 200 : 160, dos: v ? 174 : 170, tres: v ? 174 : 170, cuatro: v ? 116 : 92, viaje: v ? 118 : 84 };
    paginas(d).forEach(function (p, i) {
      var srcs = p.html.match(/src="([^"]+)"/g) || [];
      srcs.forEach(function (s, k) {
        var src = s.slice(5, -1).replace(/&amp;/g, "&"), f = null;
        (d.recuerdos || []).some(function (r) { return (r.fotos || []).some(function (x) { if (x.src === src) { f = x; f._r = r; return true; } return false; }); });
        if (!f || !f.w) return;
        var lado = (mm[p.tipo] || 100) * (k > 0 && (p.tipo === "dos" || p.tipo === "tres") ? 0.5 : 1);
        var necesita = Math.round(lado / 25.4 * PPP_MIN);
        if (Math.max(f.w, f.h) < necesita) avisos.push({ pagina: i + 1, recuerdo: f._r.id, titulo: f._r.titulo || fecha(d, f._r.fecha), px: Math.max(f.w, f.h), necesita: necesita });
      });
    });
    return avisos;
  }

  /* ---------- Estilo: las cuatro identidades sobre la misma retícula ---------- */
  var CSS = [
    "@import url('https://fonts.googleapis.com/css2?family=Roboto+Serif:ital,opsz,wght@0,8..144,300..600;1,8..144,300..500&family=Roboto:wght@400;500&display=swap');",
    ".alb{--papel:#F5EFE3;--hoja-clara:#FBF7EE;--tinta:#2B2622;--suave:#6B5F52;--lacre:#8A2E1D;--oro:#C9973B;--filete:#C9B997;--monte:#7A8A7A;--sol:#E9D9A8;--ftbg:#E4DCCB;--serif:'Roboto Serif',Georgia,serif;--sans:Roboto,'Helvetica Neue',Arial,sans-serif;--titulo:var(--serif);--radio:0;--marco:0}",
    ".alb.BLANCO{--papel:#FFFFFF;--hoja-clara:#F6F6F4;--tinta:#1E1E1E;--suave:#6E6E6E;--filete:#DADADA;--monte:#8A9A9A;--ftbg:#EEEEEE;--titulo:var(--sans)}",
    ".alb.PASTEL{--papel:#FBF3EE;--hoja-clara:#FFF9F5;--tinta:#5A4444;--suave:#8C7474;--lacre:#B76E6E;--oro:#D9A86C;--filete:#E6CFCB;--monte:#B9CDB8;--sol:#F3D9A4;--ftbg:#F1E2DC;--radio:5mm}",
    ".alb.EXPEDICION{--papel:#EADCC4;--hoja-clara:#F3E9D6;--tinta:#2E1E12;--suave:#6A513A;--lacre:#8A2E1D;--oro:#A9792C;--filete:#BFA27A;--monte:#8C7A5A;--ftbg:#D8C6A6;--marco:2.4mm}",
    ".alb .pg{position:relative;width:210mm;height:var(--alto,210mm);box-sizing:border-box;overflow:hidden;background:var(--papel);color:var(--tinta);font-family:var(--serif);-webkit-print-color-adjust:exact;print-color-adjust:exact}",
    ".alb .ft{position:absolute;overflow:hidden;background:var(--ftbg);border-radius:var(--radio);box-sizing:border-box;border:var(--marco) solid #FBF8F1}",
    ".alb .ft img{width:100%;height:100%;object-fit:cover;display:block}",
    ".alb.EXPEDICION .ft{box-shadow:0 .6mm 1.6mm rgba(60,40,20,.25)}.alb.EXPEDICION .ft.a{transform:rotate(-1.6deg)}.alb.EXPEDICION .ft.b,.alb.EXPEDICION .ft.c1{transform:rotate(1.8deg)}",
    ".alb .pie{font-family:var(--sans);font-size:2.6mm;color:var(--suave);margin:0;letter-spacing:.16em;text-transform:uppercase;font-weight:500}",
    ".alb .folio{position:absolute;left:0;right:0;bottom:7mm;text-align:center;font-family:var(--sans);font-size:2.4mm;letter-spacing:.2em;color:var(--suave);font-variant-numeric:tabular-nums}",
    ".alb .marca-sr{position:absolute;width:11mm;height:11mm}.alb .logo-sr{width:58mm;height:auto;margin-bottom:9mm}",
    ".alb .nota{font-style:italic;font-size:4.3mm;line-height:1.5;margin:0 0 3mm;color:var(--tinta)}",
    
    ".alb .pg-portada{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;background:var(--papel)}",
    ".alb .pg-portada .medallon{width:112mm;height:112mm;margin-bottom:6mm}",
    ".alb .pg-portada h1{font-family:var(--titulo);font-weight:300;font-size:9.6mm;line-height:1.15;margin:0 18mm;letter-spacing:.01em}",
    ".alb .pg-portada .sub{font-family:var(--sans);font-size:2.8mm;letter-spacing:.28em;text-transform:uppercase;color:var(--suave);margin:4mm 0 0}",
    ".alb.BLANCO .pg-portada h1{font-weight:500;letter-spacing:-.01em}",
    ".alb .pg-portada.con-foto{justify-content:flex-end}.alb .pg-portada .tapa{left:0;top:0;width:210mm;height:150mm;border:0;border-radius:0}",
    ".alb .pg-portada .banda{position:relative;height:60mm;width:100%;display:flex;flex-direction:column;align-items:center;justify-content:center}.alb .pg-portada .banda .marca-sr{position:static;width:10mm;height:10mm;margin:0 0 1mm}.alb .pg-portada .banda h1{font-size:8.4mm;margin-top:2mm}",
    ".alb .pg-apertura{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:0 26mm}",
    ".alb .pg-apertura .anio{font-family:var(--titulo);font-size:24mm;line-height:1;margin:0;color:var(--lacre);font-weight:300}",
    ".alb .filete{display:block;width:24mm;height:.4mm;background:var(--oro);margin:7mm 0}",
    ".alb .pg-apertura .frase{font-style:italic;font-size:6mm;line-height:1.4;margin:0 0 10mm}",
    ".alb .pg-apertura .cuenta{font-family:var(--sans);font-size:3.2mm;color:var(--suave);margin:0;letter-spacing:.04em}",
    ".alb .sangre{inset:0;border:0;border-radius:0}",
    ".alb .pie-sobre{position:absolute;left:12mm;bottom:10mm;right:12mm;color:#FFFDF7;font-style:italic;font-size:4.6mm;text-shadow:0 .3mm 1.6mm rgba(0,0,0,.45)}",
    ".alb .pg-una .marco{left:20mm;top:18mm;width:170mm;height:124mm}.alb .pg-una .texto{position:absolute;left:20mm;right:20mm;top:152mm}",
    ".alb .pg-dos .a{left:18mm;top:16mm;width:174mm;height:100mm}.alb .pg-dos .b{left:18mm;top:122mm;width:80mm;height:68mm}.alb .pg-dos .texto{position:absolute;left:106mm;right:18mm;top:124mm;bottom:20mm;display:flex;flex-direction:column;justify-content:space-between}",
    ".alb .pg-tres .a{left:18mm;top:16mm;width:174mm;height:96mm}.alb .pg-tres .b{left:18mm;top:118mm;width:84mm;height:60mm}.alb .pg-tres .c{left:108mm;top:118mm;width:84mm;height:60mm}.alb .pg-tres .texto{position:absolute;left:18mm;right:18mm;top:184mm}",
    ".alb .pg-tres .texto .nota{display:none}",
    ".alb .pg-cuatro .c0{left:16mm;top:14mm;width:87mm;height:80mm}.alb .pg-cuatro .c1{left:107mm;top:14mm;width:87mm;height:80mm}.alb .pg-cuatro .c2{left:16mm;top:98mm;width:87mm;height:80mm}.alb .pg-cuatro .c3{left:107mm;top:98mm;width:87mm;height:80mm}.alb .pg-cuatro .texto{position:absolute;left:16mm;right:16mm;top:183mm}.alb .nota.corta{font-size:3.6mm;margin:1.5mm 0 0;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}",
    ".alb .pg-cita{display:flex;align-items:center;justify-content:center;padding:0 30mm;text-align:center}.alb .cita-t{font-style:italic;font-size:7.4mm;line-height:1.4;margin:0 0 8mm}",
    ".alb .pg-viaje{padding:16mm 18mm}.alb .pg-viaje .cinta{font-family:var(--sans);font-size:3mm;letter-spacing:.18em;text-transform:uppercase;color:var(--lacre);margin:0 0 2mm}",
    ".alb .pg-viaje h2{font-family:var(--titulo);font-weight:400;font-size:10mm;margin:0 0 2mm;line-height:1.1}",
    ".alb .pg-viaje .ruta{position:absolute;left:14mm;top:52mm;width:110mm;height:104mm;font-family:var(--sans);font-size:5.4px;fill:var(--suave)}",
    ".alb .pg-viaje .viaje-ft{right:18mm;top:58mm;width:62mm;height:84mm}",
    ".alb .pg-viaje .datos{position:absolute;left:18mm;right:18mm;bottom:16mm;display:grid;grid-template-columns:repeat(3,1fr);border-top:.3mm solid var(--filete);padding-top:5mm}",
    ".alb .pg-viaje .datos b{display:block;font-family:var(--titulo);font-weight:400;font-size:9mm;color:var(--lacre);font-variant-numeric:tabular-nums}.alb .pg-viaje .datos span{font-family:var(--sans);font-size:3mm;color:var(--suave)}",
    ".alb .pg-carta{padding:30mm 28mm}.alb .carta-t{font-style:italic;font-size:5.2mm;line-height:1.7;margin:0}.alb .firma{text-align:right;font-size:4.6mm;margin:10mm 0 0}.alb .pg-carta .marca-sr{right:24mm;bottom:22mm}",
    ".alb.VERTICAL{--alto:280mm}",
    ".alb.VERTICAL .pg-portada .tapa{height:205mm}.alb.VERTICAL .pg-portada .banda{height:75mm}.alb.VERTICAL .pg-portada .medallon{width:120mm;height:120mm}",
    ".alb.VERTICAL .pg-una .marco{top:18mm;height:200mm}.alb.VERTICAL .pg-una .texto{top:228mm}",
    ".alb.VERTICAL .pg-dos .a{height:140mm}.alb.VERTICAL .pg-dos .b{top:162mm;height:96mm}.alb.VERTICAL .pg-dos .texto{top:164mm;bottom:24mm}",
    ".alb.VERTICAL .pg-tres .a{height:140mm}.alb.VERTICAL .pg-tres .b,.alb.VERTICAL .pg-tres .c{top:162mm;height:92mm}.alb.VERTICAL .pg-tres .texto{top:262mm}",
    ".alb.VERTICAL .pg-cuatro .c0,.alb.VERTICAL .pg-cuatro .c1{height:116mm}.alb.VERTICAL .pg-cuatro .c2,.alb.VERTICAL .pg-cuatro .c3{top:134mm;height:116mm}.alb.VERTICAL .pg-cuatro .texto{top:256mm}",
    ".alb.VERTICAL .pg-viaje .ruta{top:60mm;height:130mm}.alb.VERTICAL .pg-viaje .viaje-ft{top:66mm;height:118mm}",
    ".alb.VERTICAL .pg-carta{padding:40mm 28mm}",
    ".alb .pg-blanca .mano{position:absolute;left:24mm;top:22mm;font-family:var(--sans);font-size:3mm;color:var(--suave);margin:0}",
    ".alb .pg-blanca::after{content:'';position:absolute;left:24mm;right:24mm;top:34mm;bottom:24mm;background:repeating-linear-gradient(to bottom,transparent 0,transparent 11.6mm,var(--filete) 11.6mm,var(--filete) 12mm)}",
    ".alb .pg-contra{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}.alb .pg-contra .marca-sr{position:static;width:16mm;height:16mm;margin-bottom:8mm}",
    ".alb .pg-contra .lema{font-style:italic;font-size:4.8mm;margin:0 30mm 4mm}.alb .pg-contra .marca{font-family:var(--sans);font-size:3mm;letter-spacing:.12em;color:var(--suave);margin:0}"
  ].join("\n");

  var CSS_IMPRIMIR = "html,body{margin:0;padding:0;background:#fff}.alb .pg{page-break-after:always;break-after:page}.alb .pg:last-child{page-break-after:auto;break-after:auto}";
  var CSS_REVISTA = [
    "html,body{margin:0;height:100%;background:#2A2623;overflow:hidden;font-family:Roboto,Arial,sans-serif}",
    ".rv{position:fixed;inset:0;display:flex;flex-direction:column}",
    ".rv-escena{flex:1;display:flex;align-items:center;justify-content:center;min-height:0;padding-top:calc(56px + env(safe-area-inset-top))}",
    ".rv-libro{display:flex;transform-origin:center;transition:transform .45s cubic-bezier(.2,0,0,1),opacity .3s}",
    ".rv-libro .pg{box-shadow:0 2px 6px rgba(0,0,0,.35)}",
    ".rv-libro.doble .pg:first-child{box-shadow:inset -14mm 0 18mm -16mm rgba(0,0,0,.28),0 2px 6px rgba(0,0,0,.35)}",
    ".rv-libro.doble .pg:last-child{box-shadow:inset 14mm 0 18mm -16mm rgba(0,0,0,.28),0 2px 6px rgba(0,0,0,.35)}",
    ".rv-libro.sale{opacity:0}",
    ".rv-barra{display:flex;align-items:center;justify-content:center;gap:14px;padding:10px 16px calc(12px + env(safe-area-inset-bottom));color:#EFE6D3;font-size:14px}",
    ".rv-barra button{min-width:48px;min-height:48px;border-radius:24px;border:1px solid rgba(239,230,211,.35);background:transparent;color:#EFE6D3;font-size:22px;cursor:pointer}",
    ".rv-barra button:disabled{opacity:.3;cursor:default}",
    ".rv-cuenta{min-width:150px;text-align:center;font-variant-numeric:tabular-nums}",
    "@media (prefers-reduced-motion:reduce){.rv-libro{transition:none}}"
  ].join("\n");

  function cuerpo(d) { return paginas(d).map(function (p) { return p.html; }).join(""); }
  function claseDiseno(d) { return (DISENOS.indexOf(d.diseno) >= 0 ? d.diseno : "ANTIGUO") + " " + formato(d); }

  /** El visor de revista: doble página en pantallas anchas, una sola en el teléfono; flechas, teclado y deslizar. */
  function guionRevista(d) {
    return "(function(){var ps=[].slice.call(document.querySelectorAll('.alb .pg')),lib=document.querySelector('.rv-libro'),cu=document.querySelector('.rv-cuenta'),an=document.querySelector('.rv-ant'),si=document.querySelector('.rv-sig'),esc=document.querySelector('.rv-escena');" +
      "var tx=" + JSON.stringify({ pag: txt(d, "pagina", "Página"), pags: txt(d, "paginas", "Páginas"), de: txt(d, "de", "de") }) + ";" +
      "ps.forEach(function(p){p.remove()});var i=0;function doble(){return innerWidth>=760&&innerWidth>innerHeight*1.15}" +
      "function grupos(){var g=[];if(!doble()){ps.forEach(function(p,k){g.push([k])});return g}g.push([0]);for(var k=1;k<ps.length-1;k+=2)g.push([k,k+1].filter(function(x){return x<ps.length-1}));g.push([ps.length-1]);return g}" +
      "function pintar(){var g=grupos();if(i>=g.length)i=g.length-1;var s=g[i];lib.innerHTML='';s.forEach(function(k){lib.appendChild(ps[k])});lib.className='rv-libro'+(s.length>1?' doble':'');" +
      "var w=esc.clientWidth-24,h=esc.clientHeight-24,pw=793.7,ph=" + (FORMATOS[formato(d)].alto / 25.4 * 96).toFixed(1) + ",z=Math.min(w/(pw*s.length),h/ph);lib.style.transform='scale('+z+')';lib.style.margin=(-(ph-ph*z)/2)+'px '+(-(pw*s.length-pw*s.length*z)/2)+'px';" +
      "cu.textContent=s.length>1?tx.pags+' '+(s[0]+1)+'–'+(s[1]+1)+' '+tx.de+' '+ps.length:tx.pag+' '+(s[0]+1)+' '+tx.de+' '+ps.length;an.disabled=i===0;si.disabled=i===g.length-1}" +
      "function ir(n){var g=grupos();var j=Math.max(0,Math.min(g.length-1,i+n));if(j===i)return;lib.classList.add('sale');setTimeout(function(){i=j;pintar()},matchMedia('(prefers-reduced-motion:reduce)').matches?0:160)}" +
      "an.onclick=function(){ir(-1)};si.onclick=function(){ir(1)};addEventListener('keydown',function(e){if(e.key==='ArrowRight')ir(1);if(e.key==='ArrowLeft')ir(-1)});" +
      "var x0=null;esc.addEventListener('touchstart',function(e){x0=e.touches[0].clientX},{passive:true});esc.addEventListener('touchend',function(e){if(x0===null)return;var dx=e.changedTouches[0].clientX-x0;if(Math.abs(dx)>40)ir(dx<0?1:-1);x0=null});" +
      "addEventListener('resize',pintar);pintar()})();";
  }

  /** El documento completo: "imprimir" (para el PDF) o "revista" (vista previa). */
  function documento(d, modo) {
    var c = claseDiseno(d), revista = modo === "revista";
    return '<!doctype html><html lang="' + esc(d.idioma || "es") + '"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>' + esc(d.titulo) + "</title><style>" + CSS + "\n" + (revista ? CSS_REVISTA : "@page{size:210mm " + FORMATOS[formato(d)].alto + "mm;margin:0}" + CSS_IMPRIMIR) + "</style></head><body>" +
      (revista
        ? '<div class="rv alb ' + c + '"><div class="rv-escena"><div class="rv-libro"></div></div><div class="rv-barra"><button class="rv-ant" aria-label="' + esc(txt(d, "anterior", "Anterior")) + '">‹</button><span class="rv-cuenta" aria-live="polite"></span><button class="rv-sig" aria-label="' + esc(txt(d, "siguiente", "Siguiente")) + '">›</button></div>' + cuerpo(d) + "</div><script>" + guionRevista(d) + "<\/script>"
        : '<div class="alb ' + c + '">' + cuerpo(d) + "</div>") +
      "</body></html>";
  }

  raiz.AlbumSR = { DISENOS: DISENOS, FORMATOS: FORMATOS, paginas: paginas, ordenar: ordenar, calidad: calidad, documento: documento, css: CSS, version: 1 };
})(typeof window !== "undefined" ? window : this);
