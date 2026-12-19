/*
 * Momentos de la ruta: tres animaciones cortas que celebran un paso real (igual que Momentos.kt en Android y Momentos.swift en iPhone).
 *  · Bandera: al cumplir una meta del año o del mes, o lograr una casilla de la Brújula, se planta la bandera en la cumbre.
 *  · Moneda: al apartar en «Págate primero» (o en la Reserva del año), una moneda dorada cae al bolsillo.
 *  · Sello: al marcar el día completo (todos los hábitos), el sello de lacre se estampa.
 * Duran menos de dos segundos, no tapan nada que se pueda tocar y con «Reducir movimiento» solo aparecen y se van.
 */
const Momentos = (() => {
  let activo = null;
  const reducido = () => matchMedia("(prefers-reduced-motion: reduce)").matches;
  const vibrar = p => { try { navigator.vibrate?.(p); } catch {} };
  function mostrar(clase, html, texto, ms) {
    activo?.remove();
    const d = document.createElement("div");
    d.className = `momento ${clase}${reducido() ? " quieto" : ""}`; d.setAttribute("role", "status"); d.setAttribute("aria-live", "polite");
    d.innerHTML = `<div class="mo-escena" aria-hidden="true">${html}</div><p class="mo-texto">${texto}</p>`;
    document.body.appendChild(d); activo = d;
    setTimeout(() => d.classList.add("sale"), ms - 380);
    setTimeout(() => { d.remove(); if (activo === d) activo = null; }, ms);
  }
  const MONTE = `<svg class="mo-monte" viewBox="0 0 200 140"><path class="mo-lejos" d="M0 140 L46 82 L74 104 L104 70 L140 112 L170 90 L200 120 L200 140Z"/><path class="mo-cerro" d="M18 140 L100 30 L182 140Z"/><path class="mo-nieve" d="M100 30 L86 49 L94 47 L100 55 L106 46 L114 49Z"/><path class="mo-senda" d="M62 140 L84 118 L72 100 L96 82 L88 62 L100 34" pathLength="1"/></svg>`;
  const BANDERA = `<svg class="mo-bandera" viewBox="0 0 40 60"><path class="mo-asta" d="M6 58 V4"/><path class="mo-tela" d="M7 5 h26 l-7 8 7 8 h-26z"/></svg>`;
  return {
    bandera(titulo) {
      vibrar([10, 60, 22]);
      mostrar("mo-cumbre", `${MONTE}${BANDERA}`, `<b>¡Cumbre!</b>${titulo ? `<span>${esc(titulo)}</span>` : ""}`, 2300);
    },
    moneda(monto, desde) {
      vibrar([8, 120, 14]);
      const r = desde?.getBoundingClientRect?.(), x = r ? r.left + r.width / 2 : innerWidth / 2, y = r ? r.top : innerHeight / 2;
      mostrar("mo-ahorro", `<span class="mo-moneda" style="--x:${x}px;--y:${y}px">$</span><svg class="mo-bolsillo" viewBox="0 0 120 110"><path class="mo-bol-fondo" d="M14 20 h92 v44 a46 46 0 0 1 -92 0z"/><path class="mo-bol-boca" d="M14 20 h92"/><path class="mo-bol-costura" d="M24 30 h72 v32 a36 36 0 0 1 -72 0z"/></svg>`,
        `<b>Te pagaste primero</b>${monto ? `<span>${plata(monto)} a tu bolsillo</span>` : ""}`, 2100);
      // La moneda termina en la boca del bolsillo, donde quiera que haya quedado en la pantalla
      const bol = activo?.querySelector(".mo-bolsillo"), mon = activo?.querySelector(".mo-moneda");
      if (bol && mon) { const b = bol.getBoundingClientRect(); mon.style.setProperty("--tx", b.left + b.width / 2 + "px"); mon.style.setProperty("--ty", b.top + 22 + "px"); }
    },
    sello() {
      vibrar([0, 380, 18, 40, 10]);
      mostrar("mo-sello", `<span class="mo-mancha"></span><img class="mo-lacre" src="sello.png" alt="">`, `<b>Día completo</b><span>Un paso más hacia tu cumbre</span>`, 2100);
    },
  };
})();
window.Momentos = Momentos;

/* Bandera: una meta del año o del mes que pasa a cumplida (por estado o al llegar al 100 %) */
(() => {
  const cumplida = m => !!m && (m.estado === "CUMPLIDA" || Number(m.avance) >= 100);
  const guardar = Store.guardar.bind(Store);
  Store.guardar = function (tipo, obj, ...resto) {
    if ((tipo === "meta_anio" || tipo === "meta_mes") && obj) {
      const clave = resto.length ? resto[0] : (CLAVE[tipo] || (() => ""))(obj), antes = this.get(tipo, clave);
      if (antes && !cumplida(antes) && cumplida(obj)) setTimeout(() => Momentos.bandera(obj.titulo), 60);
    }
    return guardar(tipo, obj, ...resto);
  };
})();
