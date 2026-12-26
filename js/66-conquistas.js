"use strict";
/* ======================================================================
 * Inventario de cimas conquistadas (Brújula): los logros personales, profesionales, relacionales
 * o espirituales, con su evidencia, los obstáculos, lo aprendido, quién contribuyó y qué conservar.
 * «Lo que me sirve de nuevo» compara las experiencias: las capacidades y estrategias que se repiten,
 * los apoyos, y un repaso para cuando aparece una dificultad nueva.
 * Cada cima es una respuesta del cuaderno «conquistas» con clave conq#<id> y su valor en JSON,
 * igual que en Android y en iPhone, así el inventario es el mismo en todas partes.
 * ====================================================================== */
const CONQ = {
  WB: "conquistas",
  AMBITOS: [["PERSONAL", "Personal"], ["PROFESIONAL", "Profesional"], ["RELACIONAL", "Relacional"], ["ESPIRITUAL", "Espiritual"]],
  CAMPOS: [
    ["ev", "Evidencia", "¿Qué muestra que lo lograste? Un título, una foto, un registro, una carta…"],
    ["ob", "Obstáculos que afrontaste", "¿Qué se puso difícil en el camino?"],
    ["ap", "Lo que aprendiste", "¿Qué sabes hoy que no sabías antes?"],
    ["qu", "Quién contribuyó", "Personas que te acompañaron (sepáralas con comas)"],
    ["co", "Qué quieres conservar", "Un hábito, una actitud, una relación…"],
    ["es", "Capacidades y estrategias", "Sepáralas con comas: constancia, pedir ayuda, dividir en pasos…"],
  ],
};
/** Todas las cimas, de la más reciente a la más antigua. */
function conquistas() {
  return Store.lista("respuesta").filter(r => r.clave.startsWith("conq#") && r.valor).map(r => {
    try { return { id: r.clave.slice(5), ...JSON.parse(r.valor) }; } catch { return null; }
  }).filter(x => x && x.t).sort((a, b) => (Number(b.an) || 0) - (Number(a.an) || 0) || (b.c || 0) - (a.c || 0));
}
const conqNombreAmbito = a => (CONQ.AMBITOS.find(x => x[0] === a) || [, ""])[1];
/** Separa una lista escrita a mano ("constancia, pedir ayuda; madrugar") en sus partes. */
const conqPartes = t => String(t || "").split(/[,;\n]+/).map(s => s.trim()).filter(Boolean);
const conqNorma = s => s.toLowerCase().normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/\s+/g, " ");
/** Cuenta cuántas cimas comparten cada capacidad (o cada apoyo): [{ t, n, cimas }], de la más repetida a la menos. */
function conqContar(lista, campo) {
  const m = new Map();
  lista.forEach(c => new Set(conqPartes(c[campo]).map(conqNorma)).forEach(k => {
    const t = conqPartes(c[campo]).find(p => conqNorma(p) === k);
    const e = m.get(k) || { t, n: 0, cimas: [] }; e.n++; e.cimas.push(c.t); m.set(k, e);
  }));
  return [...m.values()].sort((a, b) => b.n - a.n || a.t.localeCompare(b.t, "es"));
}

function conquistasHtml() {
  const todas = conquistas(), vista = estado.cqVista || "lista", edit = estado.cqEdit;
  const intro = `<p class="cq-intro">Anota tus logros personales, profesionales, relacionales o espirituales. Cuando aparezcan nuevas dificultades, vuelve aquí para recordar cómo actuaste, qué apoyos encontraste y qué estrategias podrías adaptar: es una fuente de confianza fundada en lo vivido.</p>`;
  if (edit) return `<div class="cq">${conqFormHtml(edit === "nuevo" ? null : todas.find(c => c.id === edit))}</div>`;
  const pestanas = `<div class="cq-tabs" role="tablist" aria-label="Inventario">${[["lista", `Mis cimas${todas.length ? ` · ${todas.length}` : ""}`], ["comparar", "Lo que me sirve de nuevo"]].map(([v, t]) =>
    `<button type="button" role="tab" data-acc="cqVista" data-arg="${v}" aria-selected="${vista === v}">${t}</button>`).join("")}</div>`;
  const nueva = `<button type="button" class="btn lleno cq-nueva" data-acc="cqEditar" data-arg="nuevo">${ic("mas")} Anotar una cima conquistada</button>`;
  if (!todas.length) return `<div class="cq">${intro}
    <div class="cq-vacio"><span class="cq-vacio-ic" aria-hidden="true">${ic("bandera")}</span>
      <p><b>Tu inventario está esperando su primera bandera.</b> Piensa en algo que lograste y que te costó: terminar tus estudios, sanar una relación, salir de una deuda, sostener un hábito, atravesar una pérdida.</p></div>${nueva}</div>`;
  return `<div class="cq">${intro}${pestanas}${vista === "comparar" ? conqCompararHtml(todas) : conqListaHtml(todas) + nueva}</div>`;
}

function conqListaHtml(todas) {
  const f = estado.cqFiltro || "";
  const cuenta = a => todas.filter(c => c.a === a).length;
  const filtros = `<div class="chips cq-filtros" role="group" aria-label="Filtrar por ámbito"><button type="button" class="chip" data-acc="cqFiltro" data-arg="" aria-pressed="${!f}">Todas</button>${
    CONQ.AMBITOS.filter(([a]) => cuenta(a)).map(([a, n]) => `<button type="button" class="chip" data-acc="cqFiltro" data-arg="${a}" aria-pressed="${f === a}">${n} · ${cuenta(a)}</button>`).join("")}</div>`;
  const ab = estado.cqAbierta, borrar = estado.cqBorrar;
  const lista = todas.filter(c => !f || c.a === f).map(c => `<details class="cq-cima"${ab === c.id ? " open" : ""} data-cq="${esc(c.id)}">
      <summary><span class="cq-bandera" aria-hidden="true">${ic("bandera")}</span><span class="cq-tit"><b>${esc(c.t)}</b><small>${[conqNombreAmbito(c.a), c.an].filter(Boolean).map(esc).join(" · ")}</small></span>${ic("abajo")}</summary>
      <dl>${CONQ.CAMPOS.filter(([k]) => String(c[k] || "").trim()).map(([k, n]) => `<div><dt>${n}</dt><dd>${esc(c[k])}</dd></div>`).join("") || `<p class="suave">Todavía no escribiste los detalles de esta cima.</p>`}</dl>
      <div class="botones">${borrar === c.id
        ? `<span class="cq-seguro">¿Borrar esta cima?</span><button type="button" class="btn mini peligro" data-acc="cqBorrar" data-arg="${esc(c.id)}|si">Sí, borrar</button><button type="button" class="btn mini" data-acc="cqBorrar" data-arg="">No</button>`
        : `<button type="button" class="btn mini" data-acc="cqEditar" data-arg="${esc(c.id)}">${ic("editar")} Editar</button><button type="button" class="btn mini" data-acc="cqBorrar" data-arg="${esc(c.id)}">${ic("borrar")} Borrar</button>`}</div></details>`).join("");
  return filtros + `<div class="cq-lista">${lista}</div>`;
}

function conqCompararHtml(todas) {
  const caps = conqContar(todas, "es"), apoyos = conqContar(todas, "qu");
  const fila = e => `<li${e.n > 1 ? ` class="cq-repite"` : ""}><span>${esc(mayus(e.t))}</span><small title="${esc(e.cimas.join(" · "))}">${e.n} ${e.n === 1 ? "cima" : "cimas"}</small></li>`;
  const bloque = (t, sub, lista, vacio) => `<section class="cq-bloque"><h4>${t}</h4><p class="suave">${sub}</p>${lista.length ? `<ul class="cq-cuenta">${lista.slice(0, 12).map(fila).join("")}</ul>` : `<p class="suave cq-nota">${vacio}</p>`}</section>`;
  const repaso = todas.filter(c => c.ob || c.ap || c.es || c.qu).map(c => `<li><b>${esc(c.t)}</b>${c.an ? ` <small>${esc(c.an)}</small>` : ""}
      ${c.ob ? `<p><span>Lo difícil</span>${esc(c.ob)}</p>` : ""}${c.es ? `<p><span>Cómo actuaste</span>${esc(c.es)}</p>` : ""}
      ${c.qu ? `<p><span>Quién te apoyó</span>${esc(c.qu)}</p>` : ""}${c.ap ? `<p><span>Lo que aprendiste</span>${esc(c.ap)}</p>` : ""}</li>`).join("");
  return `${todas.length < 2 ? `<p class="cq-aviso">Con dos o más cimas anotadas verás qué se repite entre ellas.</p>` : ""}
    ${bloque("Capacidades y estrategias que se repiten", "Lo que te ha funcionado más de una vez, en distintas montañas.", caps, "Escribe en cada cima las capacidades y estrategias que usaste.")}
    ${bloque("Quiénes te han acompañado", "Tu campamento base: las personas a las que puedes volver.", apoyos, "Escribe en cada cima quién contribuyó.")}
    <section class="cq-bloque cq-dificultad"><h4>Ante una nueva dificultad</h4>
      <ol class="cq-preguntas"><li>¿Qué cima se parece más a lo que vives hoy?</li><li>¿Qué hiciste entonces y quién te apoyó?</li><li>¿Qué parte de esa estrategia sirve aquí y qué tendrías que cambiar?</li></ol>
      <p class="cq-nota">Cada situación es distinta: no copies la estrategia, adáptala. Lo que vale es la confianza de saber que ya subiste antes.</p>
      ${repaso ? `<ul class="cq-repaso">${repaso}</ul>` : ""}</section>`;
}

function conqFormHtml(c) {
  // Si la Brújula se redibuja mientras escribes (un cambio desde el teléfono), se conserva lo escrito
  const b = estado.cqBorrador?.id === (c?.id || "") ? estado.cqBorrador.v : null;
  const v = k => esc(b ? b[k] || "" : c?.[k] || ""), amb = b ? b.a || "" : c?.a || "";
  return `<form class="cq-form" data-cq-id="${esc(c?.id || "")}" onsubmit="return false">
    <h4>${c ? "Editar la cima" : "Nueva cima conquistada"}</h4>
    <label class="cq-campo"><small>¿Qué lograste?</small><input name="t" type="text" maxlength="140" value="${v("t")}" placeholder="Terminé mi carrera, salí de mi deuda, volví a correr…" required></label>
    <div class="cq-dos"><fieldset class="cq-campo"><legend><small>Ámbito</small></legend><span class="chips">${CONQ.AMBITOS.map(([a, n]) =>
      `<label class="chip cq-amb"><input type="radio" name="a" value="${a}" ${amb === a ? "checked" : ""}><span>${n}</span></label>`).join("")}</span></fieldset>
    <label class="cq-campo cq-anio"><small>Año</small><input name="an" type="text" inputmode="numeric" maxlength="4" pattern="[0-9]{4}" value="${v("an")}" placeholder="${new Date().getFullYear()}"></label></div>
    ${CONQ.CAMPOS.map(([k, n, ph]) => `<label class="cq-campo"><small>${n}</small><textarea name="${k}" rows="2" placeholder="${ph}">${v(k)}</textarea></label>`).join("")}
    <div class="botones"><button type="button" class="btn lleno" data-acc="cqGuardar">Guardar mi cima</button><button type="button" class="btn" data-acc="cqEditar" data-arg="">Cancelar</button></div></form>`;
}

/** Redibuja solo el cajón (sin perder el lugar de la página) */
function repintarConquistas() {
  const c = document.querySelector('.md-cajon[data-cajon="conquistas"] .cq'); if (!c) return;
  const t = document.createElement("div"); t.innerHTML = conquistasHtml(); c.replaceWith(t.firstElementChild);
}
window.conquistasHtml = conquistasHtml;

ACC.cqVista = (_, v) => { estado.cqVista = v; repintarConquistas(); };
ACC.cqFiltro = (_, a) => { estado.cqFiltro = a; repintarConquistas(); };
ACC.cqEditar = (_, id) => {
  estado.cqEdit = id || null; estado.cqBorrar = null; estado.cqBorrador = null; repintarConquistas();
  if (id) requestAnimationFrame(() => document.querySelector('.cq-form [name="t"]')?.focus());
};
ACC.cqGuardar = () => {
  const f = document.querySelector(".cq-form"); if (!f) return;
  const val = n => (f.elements[n]?.value || "").trim();
  const t = val("t"); if (!t) { f.elements.t.focus(); toast("Escribe qué lograste."); return; }
  const an = val("an"); if (an && !/^\d{4}$/.test(an)) { f.elements.an.focus(); toast("Escribe el año con cuatro cifras."); return; }
  const id = f.dataset.cqId || String(Date.now()), antes = conquistas().find(c => c.id === id);
  const o = { t, a: f.querySelector('[name="a"]:checked')?.value || "", an, c: antes?.c || Date.now() };
  CONQ.CAMPOS.forEach(([k]) => { const x = val(k); if (x) o[k] = x; });
  estado.cqEdit = null; estado.cqBorrador = null; estado.cqAbierta = id; estado.cqVista = "lista";
  responder(CONQ.WB, "conq#" + id, JSON.stringify(o));
  repintarConquistas();
  toast(antes ? "Cima actualizada." : "Cima conquistada anotada. ¡Bien subido!");
};
ACC.cqBorrar = (_, a) => {
  const [id, si] = String(a || "").split("|");
  if (!si) { estado.cqBorrar = id || null; repintarConquistas(); return; }
  const clave = "conq#" + id, valor = respuesta(clave);
  estado.cqBorrar = null; responder(CONQ.WB, clave, ""); repintarConquistas();
  toast("Borraste la cima.", { accion: "Deshacer", alHacer: () => { responder(CONQ.WB, clave, valor); repintarConquistas(); } });
};
/* Lo que se va escribiendo en el formulario queda en un borrador (no se guarda hasta «Guardar mi cima») */
document.addEventListener("input", e => {
  const f = e.target.closest?.(".cq-form"); if (!f) return;
  const v = {}; ["t", "an", ...CONQ.CAMPOS.map(x => x[0])].forEach(n => { v[n] = f.elements[n]?.value || ""; });
  v.a = f.querySelector('[name="a"]:checked')?.value || "";
  estado.cqBorrador = { id: f.dataset.cqId || "", v };
}, true);
document.addEventListener("change", e => { if (e.target.closest?.(".cq-form")) e.target.dispatchEvent(new Event("input", { bubbles: true })); }, true);
/* La cima abierta se recuerda aunque el cajón se redibuje */
document.addEventListener("toggle", e => { const d = e.target; if (d.classList?.contains("cq-cima")) { if (d.open) estado.cqAbierta = d.dataset.cq; else if (estado.cqAbierta === d.dataset.cq) estado.cqAbierta = null; } }, true);
/** Abre el inventario desde cualquier parte (la Brújula vive en Mi ruta › vida). */
ACC.abrirConquistas = () => {
  estado.mdCajon = "conquistas";
  if (!(estado.sec === "ruta" && estado.sel === "vida")) ir("ruta", "vida");
  requestAnimationFrame(() => {
    document.querySelectorAll(".md-cajon").forEach(c => c.classList.toggle("abierto", c.dataset.cajon === "conquistas"));
    document.querySelectorAll(".md-riel-cajon").forEach(b => b.setAttribute("aria-pressed", String(b.dataset.arg === "conquistas")));
    if (innerWidth <= 700) document.querySelector('.md-cajon[data-cajon="conquistas"]')?.scrollIntoView({ block: "start" });
  });
};
