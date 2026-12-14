"use strict";
/* ======================================================================
 * Cuándo y dónde: intenciones de implementación (igual que Android, SiEntonces.kt, e iPhone, SiEntonces.swift).
 * Base: Gollwitzer, P. M. (1999). Implementation intentions: Strong effects of simple plans. American Psychologist,
 * 54(7), 493–503. Decir de antemano «cuando pase X, en tal lugar, haré Y» sube mucho la probabilidad de actuar:
 * 3 de cada 4 frente a 1 de cada 3 (Gollwitzer y Brandstätter, 1997); 100 % frente a 53 % en el autoexamen de mamas
 * (Orbell, Hodgkins y Sheeran, 1997). Todo con ejemplos ya escritos, sin IA.
 * Tres lugares, con las mismas claves en las tres plataformas (workbook "sie"; el paso de la Brújula en "mandala"):
 *   · Hoy:     sie#dia#AAAA-MM-DD
 *   · Brújula: mandala#<campamento>#<paso>#sie
 *   · Año:     sie#anio#AAAA
 * Cada plan guarda cinco campos de texto: <base>#c (cuando), #d (dónde), #h (entonces), #si y #en (si algo se cruza).
 * ====================================================================== */
const SIE_REF = "Gollwitzer, P. M. (1999). Implementation intentions: Strong effects of simple plans. American Psychologist, 54(7), 493–503.";
const SIE_TXT = "El psicólogo Peter Gollwitzer (Universidad de Konstanz) llamó a esto intenciones de implementación: decidir de antemano cuándo, dónde y qué vas a hacer. En uno de sus estudios, de quienes solo tenían la intención cumplió 1 de cada 3; con el plan «cuando pase X, haré Y», 3 de cada 4. En otro, el 100 % de las mujeres que precisaron cuándo y dónde se harían el autoexamen de mamas lo hizo, frente al 53 % de las que no lo precisaron. La situación se vuelve la señal y la acción sale casi sola.";
/** Ejemplos ya escritos: [cuando, dónde, entonces] */
const SIE_EJ = {
  dia: [["termine de desayunar", "la mesa de la cocina", "escribiré mis tres prioridades del día"],
    ["llegue al trabajo", "mi escritorio, antes de abrir el correo", "haré primero la tarea más difícil"],
    ["termine de almorzar", "la calle, cerca de donde esté", "caminaré 15 minutos"],
    ["sean las 9 de la noche", "mi habitación", "dejaré el celular cargando afuera y leeré 10 páginas"]],
  anio: [["llegue el primer domingo de cada mes", "mi escritorio", "revisaré mi Brújula y elegiré las metas del mes"],
    ["reciba mi sueldo", "la app de mi banco", "pasaré a mi ahorro una parte antes de gastar"],
    ["termine cada trimestre", "un café tranquilo", "evaluaré cómo voy y ajustaré la ruta"],
    ["cumpla años", "un lugar que me inspire", "escribiré la carta a mi yo del próximo año"]],
  CON: ["sea domingo por la tarde", "la sala, con mi familia", "le preguntaré a cada uno cómo le fue en la semana"],
  TRA: ["termine mi jornada del viernes", "mi escritorio", "escribiré una página de lo que quiero dejarles a otros"],
  VAL: ["sea lunes a las 7 de la mañana", "mi escritorio", "trabajaré 45 minutos en mi proyecto antes de cualquier otra cosa"],
  EVO: ["suene la alarma", "al lado de la cama", "me pondré la ropa de ejercicio y saldré a caminar"],
  VOZ: ["termine una reunión", "mi silla, antes de levantarme", "anotaré la idea que me callé y cuándo la diré"],
  CAM: ["llegue a casa", "la entrada", "dejaré llaves, billetera y celular en su lugar"],
  VOL: ["sienta ganas de dejarlo", "donde esté", "haré solo cinco minutos más"],
  MAE: ["termine de cenar", "la mesa del comedor", "estudiaré 25 minutos con el celular en otra habitación"],
};
/** Si algo se cruza: [si, entonces] */
const SIE_OBS = [["me dé pereza", "haré solo cinco minutos"], ["se me haga tarde", "haré la versión corta"],
  ["alguien me interrumpa", "anotaré dónde iba y volveré apenas termine"]];
const SIE_CAMPOS = ["c", "d", "h", "si", "en"];
const sieLeer = base => Object.fromEntries(SIE_CAMPOS.map(k => [k, respuesta(`${base}#${k}`).trim()]));
/** La frase del plan: «Cuando…, en…, …» (y «Si…, entonces…») */
/* Si la persona ya escribió la palabra que pone la plantilla («Cuando…», «en…», «Entonces…»), no se repite. */
const sieSin = (t, ...ps) => { let x = String(t || "").trim(); for (const p of ps) { const m = x.match(new RegExp(`^${p}(?![a-záéíóúñü])[\\s,:]*`, "i")); if (m && m[0].length < x.length) { x = x.slice(m[0].length); break; } } return x; };
/* El lugar que ya trae su preposición («del SENA», «al lado de la cama») va sin «en». */
const SIE_PREP = /^(del|de|al|a|junto|cerca|frente|dentro|fuera|afuera|sobre|bajo|entre|desde|antes|después|despues|donde|camino)(?![a-záéíóúñü])/i;
function sieFrase(v0) {
  const v = { c: sieSin(v0.c, "cuando"), d: sieSin(v0.d, "en"), h: sieSin(v0.h, "entonces"), si: sieSin(v0.si, "si"), en: sieSin(v0.en, "entonces") };
  const lugar = !v.d ? "" : SIE_PREP.test(v.d) ? `, ${v.d}` : `, en ${v.d}`;
  const a = v.c && v.h ? `Cuando ${v.c}${lugar}, ${v.h}.` : "";
  const b = v.si && v.en ? `Si ${v.si}, entonces ${v.en}.` : "";
  return [a, b].filter(Boolean);
}
/** El plan en los informes (PDF), con estilos en línea; vacío si no hay plan. */
window.sieInforme = (base, titulo) => {
  const fr = sieFrase(sieLeer(base)); if (!fr.length) return "";
  return `<div style="margin:10px 0;padding:10px 12px;border-radius:8px;background:#F6EEDC;break-inside:avoid"><div style="font:700 11px/1.3 Roboto,sans-serif;color:#86683A;margin-bottom:4px">${esc(titulo)}</div>${fr.map(x => `<div style="font:14px/1.45 Georgia,serif;color:#2B2522">${esc(x)}</div>`).join("")}</div>`;
};
/** Una línea corta para las tablas (los pasos de la Brújula). */
window.sieLinea = base => { const fr = sieFrase(sieLeer(base)); return fr.length ? `<small style="display:block;margin-top:2px;color:#86683A;font-style:italic">${esc(fr.join(" "))}</small>` : ""; };
/** Tu año en el informe: la palabra, los anhelos, la cita fija y la carta (igual que el informe de la Brújula). */
window.anioVidaInforme = a => {
  const carta = respuesta(`vida#${a}#carta`).trim(), palabra = respuesta(`vida#${a}#palabra`).trim();
  const anhelos = respuesta(`vida#${a}#anhelos`).split("\n").map(x => x.trim()).filter(Boolean), cita = sieInforme(`sie#anio#${a}`, `Mi cita fija de ${a} · cuándo y dónde`);
  if (!carta && !palabra && !anhelos.length && !cita) return "";
  const et = t => `<small style="display:block;font:600 11px Roboto,sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#86683A;margin:12px 0 4px">${t}</small>`;
  return `<h2>Tu ${a}</h2>${palabra ? et("Mi palabra del año") + `<p style="font:600 20px/1.3 Georgia,serif;color:#6B2A1A;margin:0">${esc(palabra)}</p>` : ""}
    ${anhelos.length ? et("Mis anhelos") + `<ul style="margin:0;padding-left:18px">${anhelos.map(x => `<li>${esc(x)}</li>`).join("")}</ul>` : ""}${cita}
    ${carta ? et(`Mi carta de ${a}`) + `<div style="padding:18px 22px;border-radius:10px;background:#FBF8F2;border:1px solid #E8DCC4;font:400 14px/1.7 Georgia,serif">${carta.split(/\n+/).map(x => x.trim()).filter(Boolean).map(x => `<p style="margin:0 0 9px">${esc(x)}</p>`).join("")}</div>` : ""}`;
};
window.sieFrase = sieFrase;

/** El plan con sus campos, la frase, los ejemplos y por qué funciona.
 *  wb: el workbook; base: la clave; ejs: ejemplos [[c,d,h]]; t y d: título y descripción. */
function sieHtml(wb, base, ejs, t, d) {
  const v = sieLeer(base), fr = sieFrase(v), lleno = fr.length > 0;
  const inp = (k, etq, ph) => `<label class="sie-c"><span>${etq}</span><input data-resp="${wb}|${base}#${k}" value="${esc(v[k])}" placeholder="${esc(ph)}" autocomplete="off" enterkeyhint="next"></label>`;
  const e0 = ejs[0];
  return `<section class="sie" data-sie="${esc(base)}">
    <div class="sie-cab">${ic("reloj")}<div><h3>${t}</h3><p class="suave">${d}</p></div></div>
    <p class="sie-frase${lleno ? "" : " vacia"}" aria-live="polite">${lleno ? fr.map(esc).join("<br>") : "Cuando pase algo concreto, en un lugar concreto, haré algo concreto."}</p>
    <div class="sie-campos">${inp("c", "Cuando", e0[0])}${inp("d", "En", e0[1])}${inp("h", "Entonces", e0[2])}</div>
    <div class="sie-ej"><small>Toca un ejemplo y ajústalo a tu vida</small><div class="chips">${ejs.map((e, i) => `<button class="chip" data-acc="sieEjemplo" data-arg="${wb}|${esc(base)}|${i}">${esc(e[2][0].toUpperCase() + e[2].slice(1))}</button>`).join("")}</div></div>
    <details class="sie-mas"${v.si || v.en ? " open" : ""}><summary>Si algo se cruza</summary>
      <div class="sie-campos dos">${inp("si", "Si", SIE_OBS[0][0])}${inp("en", "Entonces", SIE_OBS[0][1])}</div>
      <div class="chips">${SIE_OBS.map((o, i) => `<button class="chip" data-acc="sieObstaculo" data-arg="${wb}|${esc(base)}|${i}">Si ${esc(o[0])}…</button>`).join("")}</div></details>
    <details class="sie-mas"><summary>¿Por qué funciona?</summary><p class="sie-ref">${SIE_TXT}<br><span>${SIE_REF}</span></p></details>
  </section>`;
}
/* Mientras escribe, la frase se arma sola */
document.addEventListener("input", e => {
  const s = e.target.closest?.(".sie"); if (!s) return;
  const v = Object.fromEntries(SIE_CAMPOS.map(k => [k, (s.querySelector(`[data-resp$="#${k}"]`)?.value || "").trim()]));
  const p = s.querySelector(".sie-frase"), fr = sieFrase(v);
  p.classList.toggle("vacia", !fr.length); p.innerHTML = fr.length ? fr.map(esc).join("<br>") : "Cuando pase algo concreto, en un lugar concreto, haré algo concreto.";
});
const sieEjsDe = base => base.startsWith("sie#dia#") ? SIE_EJ.dia : base.startsWith("sie#anio#") ? SIE_EJ.anio : null;
Object.assign(ACC, {
  async sieEjemplo(_, arg) {
    const [wb, base, i] = arg.split("|"), ejs = sieEjsDe(base) || [SIE_EJ[estado.sieCod] || SIE_EJ.VOL, ...SIE_EJ.dia.slice(0, 2)], e = ejs[Number(i)]; if (!e) return;
    for (const [k, x] of [["c", e[0]], ["d", e[1]], ["h", e[2]]]) await responder(wb, `${base}#${k}`, x);
    toast("Listo: ajústalo con tus palabras"); pintarDetalle();
  },
  async sieObstaculo(_, arg) {
    const [wb, base, i] = arg.split("|"), o = SIE_OBS[Number(i)]; if (!o) return;
    await responder(wb, `${base}#si`, o[0]); await responder(wb, `${base}#en`, o[1]); pintarDetalle();
  },
});

/* ---------- Los tres lugares ---------- */
window.sieDia = fecha => hoja(sieHtml("sie", `sie#dia#${fecha}`, SIE_EJ.dia, "Cuándo y dónde, hoy",
  "Elige el momento y el lugar de lo más importante de hoy. Una intención suelta se olvida; una con cita se cumple."), "sie-hoja");
window.sieAnio = a => hoja(sieHtml("sie", `sie#anio#${a}`, SIE_EJ.anio, `Tu cita fija de ${a}`,
  "Ponle un momento y un lugar a tu año: cuándo vas a revisar tu ruta y avanzar, pase lo que pase."), "sie-hoja");
/** En el panel de un paso de la Brújula: el ejemplo de su campamento primero. */
window.siePaso = (c, n, cod) => {
  estado.sieCod = cod;
  return sieHtml("mandala", `${Mandala.clave(c.id, n)}#sie`, [SIE_EJ[cod] || SIE_EJ.VOL, ...SIE_EJ.dia.slice(0, 2)], "¿Cuándo y dónde darás este paso?",
    "Escríbelo como una cita contigo: el momento, el lugar y lo que harás.");
};
