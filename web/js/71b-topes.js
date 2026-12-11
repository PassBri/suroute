"use strict";
/* ==========================================================================
 * Topes del mes (fase 2, Preparación): programar el tope de cada bolsillo con lo que la persona recibe y la proyección
 * de sus gastos. Igual que Android (TopesPlan.kt) e iPhone (TopesPlan.swift).
 *  · Lo que recibes: la meta de ingresos del mes (fin#topes "ing:*") o, si no hay, el promedio de los 3 meses anteriores.
 *  · Proyección de cada bolsillo: lo que llevas este mes más lo programado (cuentas fijas de los días que vienen) o,
 *    si es mayor, tu promedio de los 3 meses anteriores.
 *  · Tope: el de la persona (se edita aquí mismo, fin#topes "gas:*"). Si la proyección pasa el tope, se marca con ▲.
 *  · Al pie: lo que recibes − topes de gastos − metas de ahorro, inversión y dar = lo que queda por asignar (base cero),
 *    y lo que quedaría libre si el mes cierra como va.
 * ========================================================================== */
(() => {
  const ymDe = d => iso(d).slice(0, 7);
  function topesPlan(hoy = hoyFecha()) {
    const ym = ymDe(hoy), hoyS = iso(hoy), dia = hoy.getDate(), diasMes = new Date(hoy.getFullYear(), hoy.getMonth() + 1, 0).getDate();
    const previos = [3, 2, 1].map(k => ymDe(new Date(hoy.getFullYear(), hoy.getMonth() - k, 1)));
    const todos = diasConMovs(true);
    const del = (pref, filtro = () => true) => todos.filter(f => f.startsWith(pref) && filtro(f)).flatMap(f => movsDe(f).map(x => ({ ...x, f })));
    const suma = (xs, t, c) => xs.filter(x => x.t === t && (c == null || x.c === c)).reduce((a, x) => a + (Number(x.m) || 0), 0);
    const llevas = del(ym, f => f <= hoyS).filter(x => !x.prog), vienen = del(ym, f => f > hoyS);
    const ant = previos.map(m => del(m)), conDatos = ant.filter(xs => xs.length);
    const prom = (t, c) => conDatos.length ? conDatos.reduce((a, xs) => a + suma(xs, t, c), 0) / conDatos.length : 0;
    const tp = topesFin();
    // Lo que recibes
    const ingCats = categorias("ing").map(([c, n]) => ({ c, n, meta: Number(tp["ing:" + c]) || 0, prom: Math.round(prom("ing", c)), va: suma(llevas, "ing", c) }));
    const metaIng = ingCats.reduce((a, x) => a + x.meta, 0), promIng = ingCats.reduce((a, x) => a + x.prom, 0);
    const recibes = metaIng || promIng || suma(llevas, "ing");
    // Cada bolsillo de gastos con su proyección
    const filas = categorias("gas").map(([c, n, mo]) => {
      const va = suma(llevas, "gas", c), programado = suma(vienen, "gas", c), p = prom("gas", c);
      const proy = Math.round(Math.max(va + programado, p)), tope = Number(tp["gas:" + c]) || 0;
      return { c, n, mo, va: Math.round(va), programado: Math.round(programado), prom: Math.round(p), proy, tope, pasa: tope > 0 && proy > tope };
    }).filter(x => x.va || x.prom || x.tope || x.programado);
    const topes = filas.reduce((a, x) => a + x.tope, 0);
    const metas = Object.entries(tp).filter(([k]) => /^(aho|inv|gen):/.test(k)).reduce((a, [, v]) => a + (Number(v) || 0), 0);
    const proyGastos = filas.reduce((a, x) => a + x.proy, 0);
    return { ym, dia, diasMes, ingCats, metaIng, promIng, recibes, filas, topes, metas, queda: recibes - topes - metas, proyGastos, libre: recibes - proyGastos - metas, meses: conDatos.length };
  }
  window.topesPlan = topesPlan;

  DET["finanzas.topes"] = () => {
    const r = topesPlan(), sinTope = r.filas.filter(x => !x.tope).length, pasan = r.filas.filter(x => x.pasa);
    const num = v => v ? numAsc(v) : "";
    const ing = r.ingCats.filter(x => x.meta || x.prom || x.va).map(x => `<li class="tp-fila"><span class="tp-nom">${esc(x.n)}</span>
        <span class="tp-dato"><small>Promedio</small><b>${plata(x.prom)}</b></span><span class="tp-dato"><small>Este mes</small><b>${plata(Math.round(x.va))}</b></span>
        <label class="tp-in"><small>Esperas recibir</small><input type="text" inputmode="decimal" autocomplete="off" value="${num(x.meta)}" placeholder="${num(x.prom) || "0"}" data-acc-change="bolTope" data-arg="ing:${esc(x.c)}" aria-label="Lo que esperas recibir de ${esc(x.n)} cada mes"></label></li>`).join("");
    const gas = r.filas.map(x => `<li class="tp-fila${x.pasa ? " pasa" : ""}"><span class="tp-nom">${esc(x.n)}${x.mo ? `<i class="m-${x.mo}" title="Mochila ${x.mo}"></i>` : ""}</span>
        <span class="tp-dato"><small>Promedio</small><b>${plata(x.prom)}</b></span><span class="tp-dato"><small>Llevas</small><b>${plata(x.va)}</b></span>
        <span class="tp-dato tp-p"><small>Proyección</small><b>${x.pasa ? "▲ " : ""}${plata(x.proy)}</b></span>
        <label class="tp-in"><small>Tope</small><input type="text" inputmode="decimal" autocomplete="off" value="${num(x.tope)}" placeholder="${num(x.proy) || "Tope"}" data-acc-change="bolTope" data-arg="gas:${esc(x.c)}" aria-label="Tope de ${esc(x.n)} cada mes"></label></li>`).join("");
    const cuadra = Math.abs(r.queda) < Math.max(1000, r.recibes * 0.005);
    return cab(av(ic("balanza"), "var(--fase-2)"), "Topes del mes", `Lo que recibes y lo que vas a gastar · ${mayus(MESES[Number(r.ym.slice(5)) - 1])}`) + cuerpo(
      hoja(`<div class="tp-res">
          <div><small>Recibes</small><b>${plata(Math.round(r.recibes))}</b><span>${r.metaIng ? "tu meta del mes" : r.promIng ? `promedio de ${r.meses} ${r.meses === 1 ? "mes" : "meses"}` : "lo que ha entrado"}</span></div>
          <div><small>Topes de gastos</small><b>${plata(Math.round(r.topes))}</b><span>${sinTope ? `${sinTope} ${sinTope === 1 ? "bolsillo" : "bolsillos"} sin tope` : "todos con tope"}</span></div>
          <div><small>Ahorro, inversión y dar</small><b>${plata(Math.round(r.metas))}</b><span>tus metas del mes</span></div>
          <div class="${cuadra ? "ok" : r.queda < 0 ? "neg" : ""}"><small>Queda por asignar</small><b>${plata(Math.round(r.queda))}</b><span>${cuadra ? "cada peso tiene destino" : r.queda < 0 ? "asignaste más de lo que recibes" : "ponle destino"}</span></div></div>
        <p class="tp-proy">Si el mes cierra como va (día ${r.dia} de ${r.diasMes}): gastos de <b>${plata(Math.round(r.proyGastos))}</b> y te quedarían <b class="${r.libre < 0 ? "neg" : ""}">${plata(Math.round(r.libre))}</b> después de tus metas.${pasan.length ? ` ${pasan.length} ${pasan.length === 1 ? "bolsillo se pasaría" : "bolsillos se pasarían"} de su tope (▲).` : ""}</p>
        <div class="botones"><button type="button" class="btn mini lleno" data-acc="bolAjustar">${ic("grafica")} Sugerir topes con mi historial</button></div>`) +
      (ing ? hoja(`<h3 style="margin-top:0">Lo que recibes</h3><ul class="tp-lista">${ing}</ul>`) : "") +
      hoja(`<h3 style="margin-top:0">Tus bolsillos de gastos</h3>
        <p class="suave" style="margin:0 0 8px;font-size:13px">Proyección = lo que llevas más lo programado o, si es mayor, tu promedio de los 3 meses anteriores. Escribe el tope de cada bolsillo: se guarda solo.</p>
        ${gas ? `<ul class="tp-lista">${gas}</ul>` : `<p class="vacio-mini">Anota tus gastos y aquí verás cada bolsillo con su proyección.</p>`}`),
      "max-width:860px");
  };
})();
