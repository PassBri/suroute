"use strict";
/* ======================================================================
 * Movimientos fijos (igual que la app, domain/model/Fijos.kt).
 * Un gasto, ingreso, ahorro o inversión que se repite cada mes el mismo día: arriendo, salario,
 * internet, el aporte al fondo… Se guardan en "fin#fijos" (workbook "finanzas"):
 *   [{ id, t, m, c, n, dia, desde: "aaaa-mm", hasta: "aaaa-mm" | "", saltar: ["aaaa-mm"] }]
 * Cada mes aparecen solos en su día (sin pasar de hoy), sin escribirlos de nuevo.
 * · Si cambias uno en un día, ese mes queda como movimiento propio (con fx = id del fijo).
 * · Si lo quitas de un día, ese mes se salta.
 * · Si cambias el monto del fijo, rige desde este mes; los meses anteriores quedan como estaban.
 * ====================================================================== */
const FIJOS = "fin#fijos";
function fijosDatos() {
  try { const v = JSON.parse(respuesta(FIJOS) || "[]"); return Array.isArray(v) ? v.filter(x => x && ASC.CAT[x.t] && Number(x.m) > 0 && /^\d{4}-\d{2}$/.test(x.desde || "")) : []; } catch { return []; }
}
const guardarFijos = l => responder(ASC.WB, FIJOS, l.length ? JSON.stringify(l) : "");
const ymMas = (ym, k) => { const [a, m] = ym.split("-").map(Number), d = new Date(a, m - 1 + k, 1); return ymDe(d.getFullYear(), d.getMonth() + 1); };
const diasDelMes = ym => { const [a, m] = ym.split("-").map(Number); return new Date(a, m, 0).getDate(); };
/** El día del fijo en ese mes (el 31 cae el último día de los meses cortos). */
const fechaFijo = (x, ym) => `${ym}-${String(Math.min(Number(x.dia) || 1, diasDelMes(ym))).padStart(2, "0")}`;
const activoEn = (x, ym) => ym >= x.desde && (!x.hasta || ym <= x.hasta) && !(x.saltar || []).includes(ym);

/** Cuánto suma un fijo en los meses [yms] hasta hoy (lo que ya se anotó solo en el registro). */
window.fijoEnMeses = (x, yms, hastaHoy = true) => { const hoyI = iso(hoyFecha()); return yms.filter(ym => activoEn(x, ym) && (!hastaHoy || fechaFijo(x, ym) <= hoyI)).length * Number(x.m); };
/** Los fijos de gasto por bolsillo en esos meses: la parte del bolsillo que no se recorta en el plan del informe. */
window.fijosPorBolsillo = yms => fijosDatos().filter(x => x.t === "gas").reduce((m, x) => (m[x.c] = (m[x.c] || 0) + fijoEnMeses(x, yms), m), {});
const mesesDelAnio = a => [...Array(12).keys()].map(i => `${a}-${String(i + 1).padStart(2, "0")}`);
/** Los fijos que caen ese día (como movimientos virtuales). Los de días que aún no llegan quedan
 *  «programados»: se ven y se pueden cambiar, pero no cuentan en las sumas hasta que llega su día. */
window.fijosEn = f => {
  const ym = f.slice(0, 7), prog = f > iso(hoyFecha());
  return fijosDatos().filter(x => activoEn(x, ym) && fechaFijo(x, ym) === f)
    .map(x => ({ id: "fx-" + x.id, t: x.t, m: Number(x.m), c: x.c, n: x.n || "", fx: x.id, virtual: true, ...(x.d ? { d: x.d } : {}), ...(x.q ? { q: x.q } : {}), ...(prog ? { prog: true } : {}) }));
};
/** Las fechas en que aparece algún fijo: hasta hoy, o con [programados] hasta diciembre de este año. */
window.fechasFijos = (programados = false) => {
  const hoyI = iso(hoyFecha()), hoyYm = hoyI.slice(0, 7), tope = programados ? hoyI.slice(0, 4) + "-12" : hoyYm, r = [];
  fijosDatos().forEach(x => {
    const fin = x.hasta && x.hasta < tope ? x.hasta : tope;
    for (let ym = x.desde, n = 0; ym <= fin && n < 600; ym = ymMas(ym, 1), n++) { if (!activoEn(x, ym)) continue; const f = fechaFijo(x, ym); if (programados || f <= hoyI) r.push(f); }
  });
  return r;
};
/** Marcar o desmarcar «se repite cada mes» en un movimiento ya anotado. */
window.repetirMov = (f, x, si) => {
  const ym = f.slice(0, 7), dia = Number(f.slice(8)), l = fijosDatos();
  if (si) {
    const nuevo = { id: "f" + nuevoId(), t: x.t, m: Number(x.m), c: x.c || "otro", n: x.n || "", dia, desde: ym, hasta: "", saltar: [] };
    guardarFijos([...l, nuevo]);
    guardarMovs(f, movsGuardados(f).filter(y => y.id !== x.id));          // este mes lo pone el fijo
    return nuevo.id;
  }
  const fx = l.find(y => y.id === x.fx); if (!fx) return;
  // Deja de repetirse desde el mes siguiente; este mes queda como movimiento propio
  if (x.virtual) guardarMovs(f, [...movsGuardados(f), { id: "m" + nuevoId(), t: x.t, m: x.m, c: x.c, n: x.n }]);
  else guardarMovs(f, movsGuardados(f).map(y => y.id === x.id ? (({ fx: _, ...r }) => r)(y) : y));
  if (fx.desde >= ym) l.splice(l.indexOf(fx), 1); else fx.hasta = ymMas(ym, -1);
  if (fx.desde < ym) { fx.hasta = ymMas(ym, -1); }
  guardarFijos(l);
};
/** Al quitar un movimiento que vino de un fijo: ese mes se salta. */
window.saltarFijo = (fx, ym, si = true) => {
  const l = fijosDatos(), x = l.find(y => y.id === fx); if (!x) return;
  x.saltar = si ? [...new Set([...(x.saltar || []), ym])] : (x.saltar || []).filter(y => y !== ym);
  guardarFijos(l);
};

/** La hoja de los fijos: qué se repite, cuánto, qué día; se edita aquí y rige desde este mes. */
function fijosHoja(ym) {
  const hoyYm = iso(hoyFecha()).slice(0, 7), base = ym || hoyYm;
  const l = fijosDatos().filter(x => (!x.hasta || x.hasta >= base) && x.desde <= (ym ? ym : "9999-12"));
  const totalT = t => l.filter(x => x.t === t).reduce((a, x) => a + Number(x.m), 0);
  // Fijos repetidos: el mismo concepto dos veces en el mes (por ejemplo, el sueldo) se cuenta doble
  const clave = x => `${x.t}|${(x.n || x.c || "").trim().toLowerCase()}`, activos = l.filter(x => activoEn(x, base));
  const veces = activos.reduce((m, x) => m.set(clave(x), (m.get(clave(x)) || 0) + 1), new Map()), repetido = x => activoEn(x, base) && veces.get(clave(x)) > 1;
  const nRep = [...veces.values()].filter(v => v > 1).length, mesN = MESES[Number(base.slice(5)) - 1];
  return hoja(`<div class="cab-lista-btn"><h3 style="margin:0">${ic("repetir")} Fijos de cada mes</h3><span class="suave" style="font-size:13px">Aparecen solos cada mes en su día</span></div>
    ${l.length ? `<ul class="fx-enlaces"><li>${ic("calendario")}<span><b>Día a día:</b> cada fijo se anota solo en su día del registro; no lo escribas de nuevo.</span></li>
      <li>${ic("grafica")}<span><b>Mes y año:</b> cuentan en el balance, en tu montaña (en su bolsillo) y en el informe; la columna «En el año» es lo que suman en ${base.slice(0, 4)}.</span></li>
      <li>${ic("pin")}<span><b>Tu plan:</b> en «Cómo dividir tus gastos» la parte fija de cada bolsillo no se recorta; el ajuste va a lo que sí puedes cambiar.</span></li></ul>` : ""}
    ${ym ? avisoFijosAntes(ym) : ""}
    ${nRep ? `<div class="fijos-antes fijos-rep">${ic("info")}<p>${nRep === 1 ? "Un fijo está repetido" : `${nRep} fijos están repetidos`} en ${mesN} y se ${nRep === 1 ? "cuenta" : "cuentan"} dos veces. Quita el que sobra con ${ic("borrar")}: deja de contar desde ${mesN}, los meses anteriores no cambian.</p></div>` : ""}
    ${l.length ? `<div class="asc-tabla"><table class="asc-movs asc-fijos"><thead><tr><th>Tipo</th><th>Concepto</th><th>Día</th><th class="num">Monto</th><th>Este mes</th><th class="num">En el año</th><th><span class="oculto">Dejar de repetir</span></th></tr></thead><tbody>
      ${l.map(x => `<tr class="t-${x.t}"><td><span class="pildora t-${x.t}">${ASC.TIPOS.find(y => y[0] === x.t)[2]}</span></td>
        <td><input value="${esc(x.n || catDe(x.t, x.c)?.[1] || "")}" data-acc-change="fijoNota" data-arg="${x.id}" maxlength="120" aria-label="Concepto"><small class="suave">${esc(catDe(x.t, x.c)?.[1] || "")} · desde ${mesCorto(x.desde)}${x.hasta ? ` hasta ${mesCorto(x.hasta)}` : ""}${repetido(x) ? ` · <b class="rep-marca">repetido</b>` : ""}</small></td>
        <td><input class="num" type="number" min="1" max="31" value="${x.dia}" data-acc-change="fijoDia" data-arg="${x.id}" aria-label="Día del mes" style="width:64px"></td>
        <td class="num"><input class="num" inputmode="decimal" value="${esc(numAsc(Number(x.m)))}" data-acc-change="fijoMonto" data-arg="${x.id}" aria-label="Monto (rige desde este mes)"></td>
        <td>${activoEn(x, base) ? (fechaFijo(x, base) <= iso(hoyFecha()) ? `<span class="fx-ok">${ic("check")} Anotado el ${Number(fechaFijo(x, base).slice(8))}</span>` : `<span class="suave">Llega el ${Number(fechaFijo(x, base).slice(8))}</span>`) : `<span class="suave">No aplica</span>`}</td>
        <td class="num">${plata(fijoEnMeses(x, mesesDelAnio(base.slice(0, 4)), false))}</td>
        <td class="acc-mov">${repetido(x) ? `<button class="rb rep-quitar" data-acc="fijoQuitarDesde" data-arg="${x.id}|${base}" aria-label="Quitar este fijo repetido desde ${mesN}" title="Repetido: quitarlo desde ${mesN}">${ic("borrar")}</button>` : ""}<button class="rb" data-acc="fijoParar" data-arg="${x.id}" aria-label="Dejar de repetir" title="Dejar de repetir">${ic("cerrar")}</button></td></tr>`).join("")}
      </tbody><tfoot><tr><th colspan="3" scope="row">Cada mes · en el año</th><td class="num">${["ing", "gas", "aho", "inv", "gen"].filter(t => totalT(t)).map(t => `<span class="pildora t-${t}">${plata(totalT(t))}</span>`).join(" ")}</td><td></td><td class="num">${["ing", "gas", "aho", "inv", "gen"].filter(t => totalT(t)).map(t => `<span class="pildora t-${t}">${plata(l.filter(x => x.t === t).reduce((a, x) => a + fijoEnMeses(x, mesesDelAnio(base.slice(0, 4)), false), 0))}</span>`).join(" ")}</td><td></td></tr></tfoot></table></div>
      <p class="suave" style="margin:8px 0 0;font-size:13px">Si cambias el monto, rige desde este mes. Para cambiar solo un mes, edítalo en su día.</p>`
    : `<p class="suave" style="margin:6px 0 0">¿Pagas arriendo, internet o recibes un salario fijo? Al anotarlo en un día marca <b>Se repite cada mes</b> y aparecerá solo cada mes, sin volver a escribirlo.</p>`}`);
}
/** Fijos que no aparecen en [ym] porque empiezan después o se saltaron ese mes: se pueden traer
 *  para registrar ese mes con la misma base (por ejemplo, octubre con los fijos creados en noviembre). */
const fijosAusentes = ym => {
  const l = fijosDatos(), clave = x => `${x.t}|${(x.n || x.c || "").trim().toLowerCase()}`;
  const yaEstan = new Set(l.filter(x => activoEn(x, ym)).map(clave)), vistos = new Set();
  // Un fijo que ya se paró o se reemplazó (tiene «hasta») no se trae hacia atrás; tampoco uno igual a otro que ya está ese mes
  return l.filter(x => (x.desde > ym ? !x.hasta : (x.saltar || []).includes(ym) && (!x.hasta || x.hasta >= ym)))
    .sort((a, b) => b.desde.localeCompare(a.desde))
    .filter(x => { const k = clave(x); if (yaEstan.has(k) || vistos.has(k)) return false; vistos.add(k); return true; });
};
window.fijosAusentes = fijosAusentes;
/** Aviso con el botón para aplicar los fijos en [ym] (solo en meses que ya llegaron). */
window.avisoFijosAntes = ym => {
  const l = fijosAusentes(ym); if (!l.length || ym > iso(hoyFecha()).slice(0, 7)) return "";
  const nombres = l.slice(0, 3).map(x => x.n || catDe(x.t, x.c)?.[1] || "").filter(Boolean).join(", ") + (l.length > 3 ? "…" : ""), mes = MESES[Number(ym.slice(5)) - 1], uno = l.length === 1;
  return `<div class="fijos-antes">${ic("repetir")}<p>${uno ? "Tu fijo" : `Tus ${l.length} fijos`} (${esc(nombres)}) ${uno ? "no aparece" : "no aparecen"} en ${mes}. ¿También ${uno ? "aplicaba" : "aplicaban"} este mes?</p>
    <button class="btn mini lleno" data-acc="fijosDesde" data-arg="${ym}">${uno ? "Usar mi fijo" : "Usar mis fijos"} en ${mes}</button></div>`;
};
/** Los meses entre [a] (sin incluir) y [b] (sin incluir): quedan saltados para no cambiarlos al traer un fijo hacia atrás. */
const mesesIntermedios = (a, b) => { const r = []; for (let ym = ymMas(a, 1), n = 0; ym < b && n < 600; ym = ymMas(ym, 1), n++) r.push(ym); return r; };
const mesCorto = ym => `${MES_C[Number(ym.slice(5)) - 1]} ${ym.slice(0, 4)}`;
window.fijosHoja = fijosHoja;

Object.assign(ACC, {
  /** Trae a [ym] los fijos que no aparecían (solo ese mes: los meses intermedios no cambian): aparecen solos en ese mes y en los siguientes (se puede deshacer). */
  fijosDesde(el, ym) {
    const l = fijosDatos(), ids = new Set(fijosAusentes(ym).map(x => x.id)); if (!ids.size) return;
    l.forEach(x => { if (!ids.has(x.id)) return; if (x.desde > ym) { x.saltar = [...(x.saltar || []), ...mesesIntermedios(ym, x.desde)]; x.desde = ym; } x.saltar = (x.saltar || []).filter(y => y !== ym); });
    guardarFijos(l); toast(`Listo: tus fijos ya cuentan en ${MESES[Number(ym.slice(5)) - 1]}. Si alguno no aplicaba, quítalo en su día.`); pintarDetalle();
  },
  fijoNota(el, id) { const l = fijosDatos(), x = l.find(y => y.id === id); if (!x) return; x.n = el.value.trim(); guardarFijos(l); },
  fijoDia(el, id) { const l = fijosDatos(), x = l.find(y => y.id === id), d = Math.round(Number(el.value)); if (!x || !(d >= 1 && d <= 31)) { pintarDetalle(); return; } x.dia = d; guardarFijos(l); toast(`Ahora cae el día ${d} de cada mes`); },
  fijoMonto(el, id) {
    const v = Math.abs(montoFin(el.value)), l = fijosDatos(), x = l.find(y => y.id === id); if (!x) return;
    if (!v) { toast("Escribe un monto mayor que cero"); pintarDetalle(); return; }
    const hoyYm = iso(hoyFecha()).slice(0, 7);
    if (x.desde >= hoyYm) x.m = v;
    else {                                              // los meses pasados quedan con el monto de antes
      const nuevo = { ...x, id: "f" + nuevoId(), m: v, desde: hoyYm, saltar: (x.saltar || []).filter(y => y >= hoyYm) };
      x.hasta = ymMas(hoyYm, -1); x.saltar = (x.saltar || []).filter(y => y < hoyYm); l.splice(l.indexOf(x) + 1, 0, nuevo);   // queda en su mismo lugar de la lista
      const f = fechaFijo(x, hoyYm), xs = movsGuardados(f);  // si este mes ya se había cambiado a mano, sigue enlazado
      if (xs.some(y => y.fx === x.id)) guardarMovs(f, xs.map(y => y.fx === x.id ? { ...y, fx: nuevo.id } : y));
    }
    guardarFijos(l); toast(`Desde ${MESES[Number(hoyYm.slice(5)) - 1]}: ${plata(v)} cada mes`);
  },
  /** Quita un fijo repetido desde [ym]: si nació ese mes o después, desaparece; si no, termina el mes anterior. */
  fijoQuitarDesde(_, arg) {
    const [id, ym] = arg.split("|"), l = fijosDatos(), x = l.find(y => y.id === id); if (!x) return;
    const antes = JSON.stringify(l);
    if (x.desde >= ym) l.splice(l.indexOf(x), 1); else x.hasta = ymMas(ym, -1);
    guardarFijos(l); pintarDetalle();
    toast(`Fijo repetido quitado desde ${MESES[Number(ym.slice(5)) - 1]}`, { accion: "Deshacer", alHacer: () => { guardarFijos(JSON.parse(antes)); pintarDetalle(); } });
  },
  fijoParar(_, id) {
    const l = fijosDatos(), x = l.find(y => y.id === id); if (!x) return;
    const antes = { ...x }, hoyYm = iso(hoyFecha()).slice(0, 7);
    if (x.desde > hoyYm) l.splice(l.indexOf(x), 1); else x.hasta = hoyYm;
    guardarFijos(l);
    toast("Ya no se repite desde el próximo mes", { accion: "Deshacer", alHacer: () => { const m = fijosDatos().filter(y => y.id !== id); guardarFijos([...m, antes]); } });
  },
});
