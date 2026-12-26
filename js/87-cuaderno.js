"use strict";
/* =====================================================================================
 * Mi cuaderno: hojear página por página el día a día, el mes, el año y el Álbum.
 * El libro lo dibuja el motor compartido (assets/cuaderno/cuaderno.js, el mismo de Android y el iPhone);
 * aquí solo se reúnen los datos que ya existen, sin copiarlos ni moverlos de lugar:
 *  · el día: Victorias, Aprendizaje y Gratitud del cierre del día («agenda») y los recuerdos de esa fecha
 *  · el mes: metas y balance («meta_mes», «mes») · el año: el balance anual («balance») · las fotos: el Álbum
 * Hay un cuaderno por año (con la Brújula de ese año al lado) y cada tapa tiene su color («cuaderno#tapas»).
 * Se puede pegar (Ctrl+V) o arrastrar una imagen sobre el cuaderno: entra al Álbum como recuerdo privado de ese día.
 * ===================================================================================== */
(() => {
  const VERSION = (document.currentScript?.src.match(/\?v=[^&]+/) || [""])[0];
  let motor = null, libro = null;
  const poner = (etq, attrs) => new Promise((ok, mal) => { const e = Object.assign(document.createElement(etq), attrs, { onload: ok, onerror: mal }); document.head.append(e); });
  /** El motor y sus estilos se cargan la primera vez que se abre: no pesan en el arranque de la web. */
  const cargar = () => motor ||= Promise.all([
    poner("link", { rel: "stylesheet", href: `assets/cuaderno/cuaderno.css${VERSION}` }),
    poner("script", { src: `assets/cuaderno/textos.js${VERSION}` }),
    poner("script", { src: `assets/cuaderno/cuaderno.js${VERSION}` }),
  ]).catch(e => { motor = null; throw e; });

  /** La Brújula de 9 cuadros de un año, o la general (null). Con la misma cuenta de avance que la Brújula. */
  function brujula(anio) {
    const antes = estado.brujulaAnio;
    try {
      estado.brujulaAnio = anio; const d = Mandala.datos();
      return { anio, cumbre: d.cumbre || perfil().cumbreFrase ? d.titulo : "", foto: fotoDePublicacion(d.cumbre?.publicacionId) || "", camps: Mandala.CAMPAMENTOS_FIJOS.map((cod, i) => ({ n: Mandala.nombre(cod), t: d.camps[i] ? mdNombre(d.camps[i]) : "", p: d.camps[i] ? mdPct(d, i) : 0 })) };
    } finally { estado.brujulaAnio = antes; }
  }
  /** Las publicaciones propias con foto, igual que entran en el Álbum del año: respetan lo que allí se sacó y sus textos. */
  function publicaciones() {
    const cfgs = {};
    return (estado.misPosts || []).map(p => {
      const d = new Date(p.creadoEn), alc = String(p.anio ?? d.getFullYear()), c = cfgs[alc] ||= Album.cfg(alc), id = "post:" + p.id, tx = (c.txt || {})[id] || {}, fuera = new Set(c.exf || []);
      if (c.pub === false || (c.ex || []).includes(id)) return null;
      const fotos = Album.fotosPost(p).filter(u => !fuera.has(u)).map(r => ({ r })).concat(((c.pfa || {})[id] || []).filter(f => !fuera.has(f.r))).map(f => ({ ...((c.edp || {})[f.r] || {}), ...f }));
      return fotos.length ? { id, f: String(d.getFullYear()) === alc ? iso(d) : `${alc}-01-01`, t: tx.t ?? p.metaTitulo ?? "", n: tx.n ?? p.texto ?? "", fotos } : null;
    }).filter(Boolean);
  }
  function datos() {
    const dias = {}, meses = {}, anios = {};
    Store.lista("agenda").forEach(a => { if (a.victorias || a.aprendizaje || a.gratitud) dias[a.fecha] = { v: a.victorias || "", a: a.aprendizaje || "", g: a.gratitud || "" }; });
    // La agenda de cada día: lo que se anotó en «Tu día» (intención, las 3 cumbres, actividades por hora, hábitos, energía y clima)
    const fechasAg = new Set([...Store.lista("agenda").map(x => x.fecha), ...Store.lista("checklist").map(x => x.fecha)]);
    Store.lista("respuesta").forEach(r => { const m = /^(?:dia#(\d{4}-\d\d-\d\d)#top|bien#(\d{4}-\d\d-\d\d))$/.exec(r.clave || ""); if (m) fechasAg.add(m[1] || m[2]); });
    const totalHab = habitos().length;
    fechasAg.forEach(f => {
      if (!/^\d{4}-\d\d-\d\d$/.test(f || "")) return;
      const ag = Store.get("agenda", f) || {}, b = bienDia(f), cl = b.clima && CLIMAS[b.clima];
      const top = topDe(f).filter(x => x?.t).map(x => ({ t: x.t, h: !!x.hecho }));
      const act = Object.entries(horarioDe(ag)).filter(([, t]) => String(t || "").trim()).sort((x, y) => (Number(x[0]) + 20) % 24 - (Number(y[0]) + 20) % 24)
        .map(([h, t]) => [`${String(h).padStart(2, "0")}:00`, String(t).trim(), respuesta(`dia#${f}#${h}#hecho`) === "1"]);
      const x = { i: (ag.intencion || "").trim(), top, act, hab: { n: marcadosDe(f).size, de: totalHab }, en: Number(ag.energia) || 0, cl: cl ? cl.n : "", cc: cl ? cl.c : "" };
      if (x.i || top.length || act.length || x.hab.n || x.en || x.cl) (dias[f] ||= { v: "", a: "", g: "" }).ag = x;
    });
    Store.lista("mes").forEach(m => { meses[m.clave] = { logros: m.logros || "", agradecido: m.agradecido || "" }; });
    Store.lista("meta_mes").sort((x, y) => (x.orden || 0) - (y.orden || 0) || x.id - y.id).forEach(m => {
      const k = `${m.anio}-${String(m.mes).padStart(2, "0")}`; ((meses[k] ||= {}).metas ||= []).push({ t: m.texto, p: avanceMetaMes(m), m: m.metaAnualId ?? null, d: numeros(m.dias) });
    });
    Store.lista("balance").forEach(b => { anios[b.anio] = { mejor: b.loMejor || "", sigue: b.objetivosProximo || "" }; });
    // Las metas del año con la cumbre a la que aportan: así cada mes y cada día saben hacia dónde suben
    const metas = Store.lista("meta_anio").map(m => ({ id: m.id, a: m.anio, t: m.titulo, av: (m.avance || 0) / 100, c: Store.get("proposito", m.propositoId)?.titulo || "" }));
    return { metas, nombre: perfil().nombre || "", brujulas: Object.fromEntries([null, ...aniosBrujula()].map(a => [a ?? "", brujula(a)])), hoy: iso(hoyFecha()), dias, meses, anios, recuerdos: [...Album.recuerdos(), ...publicaciones()] };
  }
  const oscuro = () => { const t = document.documentElement.dataset.theme; return t ? t === "dark" : matchMedia("(prefers-color-scheme: dark)").matches; };

  ACC.cuaderno = async (_, dia, album) => {
    if (libro) return;
    try { await cargar(); } catch { toast("No se pudo abrir el cuaderno. Revisa tu conexión e inténtalo de nuevo."); return; }
    if (libro) return;
    const alCerrarse = id => document.getElementById(id)?.addEventListener("close", () => setTimeout(() => libro?.datos(datos()), 60));
    if (!estado.misPosts) cargarMisPosts().then(() => libro?.datos(datos()));
    libro = CuadernoSR.abrir({
      datos: datos(), dia: /^\d{4}-\d\d-\d\d$/.test(dia || "") ? dia : "", idioma: "es", noche: oscuro(), letra: respuesta("cuaderno#letra"),
      // El Álbum del año, con las páginas tal como se diseñaron; «Hojear» lo abre directo aquí
      album: a => Album.datosAlbum(a), ...(!album ? {} : /^\d{4}$/.test(album) ? { vista: "album", anio: album } : { vista: "album", suelto: album }),
      tapas: respuesta("cuaderno#tapas"), alTapa: v => { responder("cuaderno", "cuaderno#tapas", v); },
      hoja: respuesta("cuaderno#hoja"), alHoja: k => { responder("cuaderno", "cuaderno#hoja", k); }, nombre: respuesta("cuaderno#nombre"), alNombre: v => { responder("cuaderno", "cuaderno#nombre", v); },
      // Lo que se edita en la página: un recuerdo cambia de verdad; de una publicación, solo su texto en el Álbum
      alCambiar: async (id, o, a) => { if (id.startsWith("post:")) await Album.guardarCfg(a, { txt: { ...(Album.cfg(a).txt || {}), [id]: { t: o.t, n: o.n } } }); else await Album.ponerRecuerdo(id, o); libro?.datos(datos()); },
      alSacar: async (k, v, a) => { await Album.guardarCfg(a, { [k]: [...new Set([...(Album.cfg(a)[k] || []), v])] }); libro?.datos(datos()); toast("Quedó fuera del álbum. Puedes volver a incluirlo en «Contenido»."); },
      alCrear: async (f, o) => { await responder("album", "alb#" + nuevoId(), JSON.stringify({ c: Date.now(), f, n: o.n, fotos: [] })); libro?.datos(datos()); },
      alLetra: k => { responder("cuaderno", "cuaderno#letra", k); },
      foto: async r => (await Album.urlsDe([r]))[0],
      alGuardar: (f, o) => { Store.cambiar("agenda", f, { victorias: o.v, aprendizaje: o.a, gratitud: o.g }, BASES.agenda(f)); },
      alFoto: f => { ACC.albNuevo(null, f); alCerrarse("dlgAlb"); },
      // El mismo editor y la misma revista del Álbum, encima del cuaderno
alAcomodar: async (id, o, a) => { await Album.acomodar(a, id, o); libro?.datos(datos()); },
      agregaPost: true, alAgregar: (id, i, a) => Album.agregarFotos(a, id, i, () => libro?.datos(datos())),
      alDatos: id => { ACC.albEditar(null, id); alCerrarse("dlgAlb"); },
      alRevista: a => ACC.albRevista(null, a),
      alEditar: (id, f, k, a) => Album.encuadrar(a, id, k, () => libro?.datos(datos())),
      alArchivos: async (f, archivos) => {
        const fotos = []; for (const a of archivos) try { fotos.push(await Album.subirFoto(a)); } catch { /* se avisa abajo */ }
        if (fotos.length) { await responder("album", "alb#" + nuevoId(), JSON.stringify({ c: Date.now(), f, fotos })); libro?.datos(datos()); }
        toast(fotos.length === archivos.length ? "Foto guardada en tu álbum. Solo tú la ves." : "Alguna imagen no se pudo leer. Prueba con una foto JPG o PNG.");
      },
      // Lo propio de cada página (letra y notas): respuestas del cuaderno, las mismas en la web y en los teléfonos
      ajustes: Object.fromEntries(Store.lista("respuesta").filter(r => String(r.clave).startsWith("cuaderno#")).map(r => [r.clave.slice(9), r.valor || ""])),
      alAjuste: (k, v) => { responder("cuaderno", "cuaderno#" + k, v); },
      // La agenda cambiada desde el cuaderno (el lápiz): lo mismo que se escribe en «Tu día»
      alAgenda: (f, o) => {
        Store.cambiar("agenda", f, { intencion: o.i || "", horario: JSON.stringify(Object.fromEntries(Object.entries(o.act || {}).map(([h, x]) => [h, x[0]]))) }, BASES.agenda(f));
        const antes = topDe(f); guardarTop(f, (o.top || []).map((q, i) => ({ t: q.t, hecho: q.h, meta: antes[i]?.t === q.t ? antes[i].meta : "" })));
        for (let h = 0; h < 24; h++) { const x = o.act?.[h], v = x && x[1] ? "1" : "", ya = respuesta(`dia#${f}#${h}#hecho`) === "1" ? "1" : ""; if (v !== ya) responder("dia", `dia#${f}#${h}#hecho`, v); }
      },
      alMes: (k, o) => { Store.cambiar("mes", k, o, BASES.mes(k)); },
      alAnio: (a, o) => { Store.cambiar("balance", a, { ...("mejor" in o ? { loMejor: o.mejor } : {}), ...("sigue" in o ? { objetivosProximo: o.sigue } : {}) }, BASES.balance(a)); },
      // La portada del Álbum es la misma de «Armar mi álbum»: título, subtítulo y foto
      alPortada: async (a, o) => { await Album.guardarCfg(a, o); libro?.datos(datos()); },
      // El mismo informe de la Brújula (la de ese año, o la general), sin salir del cuaderno
      alInforme: async (a, r) => { const antes = estado.brujulaAnio; estado.brujulaAnio = a ? Number(a) : null; try { await ACC.informeBrujula(null, r ? "resumen" : ""); } finally { estado.brujulaAnio = antes; } },
      alBrujula: a => { libro?.cerrar(); ACC.abrirBrujulaAnio(null, a); },
      alAlbum: a => { libro?.cerrar(); ir("ruta", "album:" + a); },
      alCerrar: () => { libro = null; suelto = ""; pintarDetalle(); },
    });
  };

  /** «Hojear» cualquier álbum lo abre aquí: el de un año, dentro de su cuaderno; el de un viaje o un tema, como un libro suelto. */
  let suelto = "";
  ACC.albRevista = (_, alc) => {
    alc = String(alc || "");
    if (libro && !suelto && /^\d{4}$/.test(alc)) return libro.album(alc);
    if (libro) { if (alc === suelto) return; libro.cerrar(); }
    suelto = /^\d{4}$/.test(alc) ? "" : alc; return ACC.cuaderno(null, "", alc);
  };

  /* Entradas: la primera fila de Mi ruta, y en cada día junto a «Recuerdo» */
  P.cuaderno = "M18 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM6 4h1.5v16H6V4zm12 16H9V4h9v16zM11 7h5v1.6h-5zm0 3.2h5v1.6h-5z";
  { const base = LISTAS.ruta; LISTAS.ruta = (...a) => {
      const h = base(...a); if (estado.filtro !== "todo") return h;
      return h.replace('<div class="items">', `<div class="items"><button class="item" data-acc="cuaderno">${av(ic("cuaderno"), "var(--burdeos)")}<span class="txt"><span class="t1"><span>Mi cuaderno</span></span><span class="t2"><span>Hojea tu día, tu mes, tu año y tu álbum</span></span></span></button>`);
    }; }
  for (const k of ["ruta.d", "hoy.d"]) {
    const base = DET[k]; if (!base) continue;
    // «Ver mi agenda»: el primero de la fila; abre el cuaderno en la agenda de ese día (lo anotado aquí, escrito en el papel)
    DET[k] = arg => { const h = base(arg); return arg > iso(hoyFecha()) ? h : h.replace(/(<nav[^>]*>)/, `$1<button type="button" class="chip" data-acc="cuaderno" data-arg="${esc(arg)}">${ic("cuaderno")}Ver mi agenda</button>`); };
  }
})();
