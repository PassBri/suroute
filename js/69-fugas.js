/* ==========================================================================
 * Detector de fugas: dónde se escapa el dinero, con lo que la persona ya anotó (los últimos 3 meses).
 * Las mismas reglas en Android (Fugas.kt) e iPhone (Fugas.swift). Solo es fuga lo que se puede recortar:
 * nada de la mochila verde (hogar, mercado, transporte, salud, educación, familia, deudas) ni lo que por su nombre es
 * esencial u obligatorio (arriendo, mercado, servicios, impuestos y retenciones, aportes, seguros, cuotas de créditos…).
 * Topes, intereses y estilo de vida van aparte: son cifras para decidir, no fugas, y no suman al total.
 *
 *  · Recurrentes: el mismo gasto (por nombre) una o dos veces al mes, en 2 o más meses, con un monto parecido (±20 %).
 *  · Hormiga: muchos gastos pequeños (6 o más al mes de menos del 1 % del ingreso, o los de la categoría «Gastos hormiga»).
 *  · Posibles duplicados: mismo día, mismo monto y misma categoría o nombre.
 *  · Alzas: una categoría variable que este mes va 30 % por encima de su promedio de los 2 meses anteriores.
 *  · Topes superados: el gasto del mes pasó el tope que la persona se puso.
 *  · Comisiones: cuota de manejo, 4×1000 (GMF), comisiones bancarias.
 *  · Intereses: lo que se paga cada mes por las deudas (con la tasa E.A. convertida a mensual).
 * Cada hallazgo: cuánto al mes y al año, prioridad y qué tan seguro es el análisis.
 * ========================================================================== */
(() => {
  const NO_FUGA = new Set(["salud", "educacion"]);
  const COMISION = /comisi|cuota de manejo|4 ?x ?1000|gmf|gravamen|manejo de tarjeta/i;
  /** Lo que por su nombre es esencial u obligatorio: nunca es fuga (aunque esté en un bolsillo variable). */
  const ESENCIAL = /arriendo|alquiler|\bapto\b|apartamento|vivienda|hipoteca|administraci|mercado|supermercado|\bmama\b|\bpapa\b|mensualidad|aporte|fondo|pension|\beps\b|salud|medic|seguro|poliza|funera|exequi|previsi|impuesto|retefuente|retencion|predial|\bdian\b|colegio|universidad|matricula|credito|prestamo|libranza|financiera|cuota|\bagua\b|\bluz\b|energia|\bgas\b|internet|telefon|acueducto|servicio/;
  const APARTE = new Set(["tope", "interes", "estilo"]);
  const norm = s => String(s || "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/\s+/g, " ").trim();
  const mesesAtras = (k, hoy = hoyFecha()) => iso(new Date(hoy.getFullYear(), hoy.getMonth() - k, 1)).slice(0, 7);

  function fugasFin(hoy = hoyFecha()) {
    const meses = [2, 1, 0].map(k => mesesAtras(k, hoy)), mesHoy = meses[2];
    const dias = diasConMovs().filter(f => meses.includes(f.slice(0, 7)) && f <= iso(hoy));
    const movs = dias.flatMap(f => movsDe(f).filter(x => !x.prog).map(x => ({ ...x, f, ym: f.slice(0, 7) })));
    const gastos = movs.filter(x => x.t === "gas" && x.m > 0 && !NO_FUGA.has(x.c) && x.c !== "deudas");
    const ingMes = (() => { const xs = meses.map(m => movs.filter(x => x.t === "ing" && x.ym === m).reduce((a, x) => a + x.m, 0)).filter(Boolean); return xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : 0; })();
    const nombreCat = c => catDe("gas", c)?.[1] || c;
    const esencial = (...ts) => ts.some(t => ESENCIAL.test(norm(t)));
    // Lo que se puede recortar: fuera de la mochila verde y sin nombre de algo esencial u obligatorio
    const recortable = x => mochilaDe({ t: "gas", c: x.c }) !== "verde" && !esencial(x.n, nombreCat(x.c));
    const out = [];
    const nuevo = (tipo, titulo, detalle, mensual, confianza, extra = {}) => out.push({ tipo, titulo, detalle, mensual: Math.round(mensual), anual: Math.round(mensual * 12), confianza, ...extra });

    const usados = new Set(), marcar = xs => xs.forEach(x => usados.add(x.id + x.f));
    const umbral = ingMes ? ingMes * 0.01 : 20000;

    // 1. Comisiones bancarias (cuota de manejo, 4×1000)
    const com = gastos.filter(x => COMISION.test(x.n || ""));
    if (com.length) { marcar(com); nuevo("comision", "Comisiones y cuotas de manejo", "Cuota de manejo, 4×1000 y comisiones bancarias.", com.reduce((a, x) => a + x.m, 0) / new Set(com.map(x => x.ym)).size, "alta", { k: "c" }); }

    // 2. Hormiga: lo que la persona anotó como «hormiga» siempre cuenta; si no, 4 o más gastos pequeños en un mes
    //    (un hábito semanal) de la mochila amarilla
    const hormiga = gastos.filter(x => !usados.has(x.id + x.f) && !x.fx && (x.c === "hormiga" || x.m <= umbral) && recortable(x));
    const conHormiga = meses.map(m => hormiga.filter(x => x.ym === m)).filter(xs => xs.length >= 4 || xs.some(x => x.c === "hormiga"));
    if (conHormiga.length) {
      conHormiga.forEach(marcar);
      const prom = conHormiga.reduce((a, xs) => a + xs.reduce((b, x) => b + x.m, 0), 0) / conHormiga.length;
      const veces = Math.round(conHormiga.reduce((a, xs) => a + xs.length, 0) / conHormiga.length);
      nuevo("hormiga", "Gastos hormiga", `${veces} gastos al mes de hasta ${plata(Math.round(umbral))} cada uno.`, prom, conHormiga.length >= 2 ? "alta" : "media", { k: "h" });
    }

    // 3. Recurrentes y suscripciones: el mismo gasto (por nombre, o «Suscripciones» sin nombre) una o dos veces al mes, en 2 o más meses, con monto parecido
    const grupos = new Map();
    // (también lo esencial, como excluido: la persona decide en la lista si es fuga)
    gastos.filter(x => !usados.has(x.id + x.f)).forEach(x => { const k = norm(x.n) ? "n:" + norm(x.n) : x.c === "suscripciones" ? "cat:suscripciones" : null; if (k) grupos.set(k, [...(grupos.get(k) || []), x]); });
    grupos.forEach(xs => {
      const conMes = meses.map(m => xs.filter(x => x.ym === m)).filter(v => v.length);
      if (conMes.length < 2 || conMes.some(v => v.length > 2)) return;
      // Un posible duplicado del mismo día no cambia el monto del mes
      const porMes = conMes.map(v => { const u = new Map(); v.forEach(x => u.set(`${x.f}|${x.m}`, x.m)); return [...u.values()].reduce((a, b) => a + b, 0); });
      const prom = porMes.reduce((a, b) => a + b, 0) / porMes.length;
      if (!porMes.every(v => Math.abs(v - prom) <= prom * 0.2)) return;
      marcar(xs);
      const sus = xs.some(x => x.c === "suscripciones" || x.fx);
      nuevo(sus ? "suscripcion" : "recurrente", xs[0].n || nombreCat(xs[0].c), `En ${porMes.length} de los últimos 3 meses.`, prom, porMes.length === 3 ? "alta" : "media", { cat: xs[0].c, k: "r:" + (norm(xs[0].n || "") || xs[0].c), excluido: !xs.some(recortable) });
    });

    // 4. Posibles duplicados: mismo día, mismo monto y mismo nombre o categoría (se recupera una sola vez)
    const vistos = new Map();
    movs.filter(x => x.t === "gas" && !x.fx).forEach(x => { const k = `${x.f}|${x.m}|${norm(x.n) || x.c}`; vistos.set(k, [...(vistos.get(k) || []), x]); });
    vistos.forEach(xs => { if (xs.length > 1) nuevo("duplicado", `Posible duplicado: ${xs[0].n || nombreCat(xs[0].c)}`, `El ${deIso(xs[0].f).toLocaleDateString("es", { day: "numeric", month: "long" })} aparece ${xs.length} veces el mismo gasto de ${plata(xs[0].m)}. Si fue un error, bórralo.`, xs[0].m * (xs.length - 1), "baja", { unaVez: true, fecha: xs[0].f, k: `d:${xs[0].f}:${norm(xs[0].n || "") || xs[0].c}` }); });

    // 5. Topes superados este mes y 6. alzas frente a los 2 meses anteriores (sin lo ya contado arriba)
    const libres = gastos.filter(x => !usados.has(x.id + x.f));
    const porCat = (c, m, xs = gastos) => xs.filter(x => x.c === c && x.ym === m).reduce((a, x) => a + x.m, 0);
    const topes = window.topesFin ? topesFin() : {}, conTope = new Set();
    Object.entries(topes).filter(([k]) => k.startsWith("gas:")).map(([k, t]) => [k.slice(4), t]).forEach(([c, t]) => { const ahora = porCat(c, mesHoy), tope = Number(t) || 0; if (tope > 0 && ahora > tope) { conTope.add(c); nuevo("tope", `Pasaste el tope de ${nombreCat(c)}`, `Tope ${plata(tope)}, llevas ${plata(Math.round(ahora))}.`, ahora - tope, "alta", { cat: c, k: "t:" + c }); } });
    [...new Set(libres.map(x => x.c))].filter(c => !conTope.has(c) && mochilaDe({ t: "gas", c }) !== "verde" && !esencial(nombreCat(c))).forEach(c => {
      const ahora = porCat(c, mesHoy, libres), antes = [porCat(c, meses[0], libres), porCat(c, meses[1], libres)].filter(Boolean);
      if (!antes.length) return;
      const prom = antes.reduce((a, b) => a + b, 0) / antes.length, dif = ahora - prom;
      if (ahora > prom * 1.3 && dif >= Math.max(umbral * 2, 30000)) nuevo("alza", `${nombreCat(c)} subió este mes`, `Llevas ${plata(Math.round(ahora))} y tu promedio es ${plata(Math.round(prom))}.`, dif, antes.length === 2 ? "media" : "baja", { cat: c, k: "a:" + c });
    });

    // 7. Estilo de vida: el gasto del último mes completo creció mucho más que el ingreso frente al mes anterior
    const gMes = m => gastos.filter(x => x.ym === m).reduce((a, x) => a + x.m, 0), iMes = m => movs.filter(x => x.t === "ing" && x.ym === m).reduce((a, x) => a + x.m, 0);
    { const g0 = gMes(meses[0]), g1 = gMes(meses[1]), i0 = iMes(meses[0]), i1 = iMes(meses[1]);
      if (g0 > 0 && g1 > g0 * 1.15 && i0 > 0 && (g1 / g0 - 1) > (i1 / i0 - 1) + 0.1 && g1 - g0 >= Math.max(umbral * 3, 50000))
        nuevo("estilo", "Tu estilo de vida está subiendo", `El mes pasado gastaste ${plata(Math.round(g1))}, ${Math.round((g1 / g0 - 1) * 100)} % más que el anterior.`, g1 - g0, "baja", { x: Math.round((g1 / g0 - 1) * 100), g: Math.round(g1), k: "e" }); }

    // Intereses de las deudas
    const deudas = window.deudasHoy ? deudasHoy().filter(x => x.actual > 0 && Number(x.tasa) > 0) : [];
    deudas.forEach(x => { const i = x.actual * tasaMes(x.tasa); if (i >= 1000) nuevo("interes", `Intereses de ${x.nombre}`, `Al ${Number(x.tasa)} % E.A.: unos ${plata(Math.round(i))} al mes en intereses.`, i, "alta", { deuda: x.id, k: "i:" + x.id }); });

    // Prioridad: por el peso al año frente al ingreso del año
    const base = ingMes * 12 || 1;
    out.forEach(x => { if (x.unaVez) x.anual = x.mensual; const p = x.anual / base; x.prioridad = x.tipo === "duplicado" ? "media" : p >= 0.03 ? "alta" : p >= 0.01 ? "media" : "baja"; });
    const orden = { alta: 0, media: 1, baja: 2 };
    out.sort((a, b) => orden[a.prioridad] - orden[b.prioridad] || b.anual - a.anual);
    // Qué cuenta como fuga: lo que la persona marcó en la lista manda sobre la regla
    const marcas = marcasFugas();
    out.forEach(x => { x.esFuga = typeof marcas[x.k] === "boolean" ? marcas[x.k] : !x.excluido && !APARTE.has(x.tipo); x.aparte = !x.esFuga; });
    const recuperable = out.filter(x => !x.unaVez && !x.aparte).reduce((a, x) => a + x.mensual, 0);
    return { hallazgos: out, mensual: recuperable, anual: recuperable * 12, ingMes, meses: new Set(movs.map(x => x.ym)).size };
  }
  window.fugasFin = fugasFin;
  /** La lista de chequeo: la persona marca qué es fuga y qué no (fin#fugasmarca), y eso manda sobre la regla. */
  function marcasFugas() { try { return JSON.parse(respuesta("fin#fugasmarca") || "{}") || {}; } catch { return {}; } }
  ACC.fugaMarcar = (el, k) => { const m = marcasFugas(); m[k] = !!el.checked; responder(ASC.WB, "fin#fugasmarca", JSON.stringify(m)); };

  const TIPO = { suscripcion: ["Suscripción", "repetir"], recurrente: ["Recurrente", "repetir"], hormiga: ["Hormiga", "bolsa"], duplicado: ["Duplicado", "copiar"], alza: ["Alza", "crecer"], tope: ["Tope", "balanza"], comision: ["Comisión", "recibo"], interes: ["Intereses", "deuda"], estilo: ["Estilo de vida", "crecer"] };
  const PRIO = { alta: "Prioridad alta", media: "Prioridad media", baja: "Prioridad baja" };
  const CONF = { alta: "análisis confiable", media: "análisis probable", baja: "revísalo tú" };

  /** Plan de 30 días: las tres fugas que más pesan, una por semana, y la cuarta semana para medir. */
  function plan30(h) {
    const top = h.filter(x => !x.unaVez && !x.aparte).slice(0, 3);
    if (!top.length) return [];
    const accion = x => ({ suscripcion: `Cancela o cambia «${x.titulo}» por un plan más barato`, recurrente: `Decide si «${x.titulo}» sigue valiendo lo que cuesta`, hormiga: "Ponle a los gastos hormiga un tope semanal y anótalos el mismo día", alza: `Vuelve a tu promedio en ${x.titulo.replace(/ subió este mes$/, "")}`, tope: `No gastes más en ${x.titulo.replace(/^Pasaste el tope de /, "")} hasta fin de mes`, comision: "Pide a tu banco una cuenta sin cuota de manejo o marca una exenta del 4×1000", interes: `Abona a capital en ${x.titulo.replace(/^Intereses de /, "")} o pide una compra de cartera`, estilo: "Vuelve al gasto del mes anterior: decide qué de lo nuevo sí vale la pena" }[x.tipo]);
    return [...top.map((x, i) => ({ semana: i + 1, que: accion(x), ahorro: x.mensual })), { semana: top.length + 1, que: "Compara este mes con el anterior: cuánto recuperaste de verdad", ahorro: 0 }];
  }

  DET["finanzas.fugas"] = () => {
    const r = fugasFin(), h = r.hallazgos;
    const vacio = r.meses === 0 ? "Anota tus gastos de este mes y el detector empieza a buscar dónde se escapa tu dinero."
      : !h.length ? `Revisé ${r.meses} ${r.meses === 1 ? "mes" : "meses"} y no encontré fugas. Sigue anotando con el nombre de cada gasto: así el detector ve mejor lo que se repite.` : "";
    const fugas = h.filter(x => !x.aparte), aparte = h.filter(x => x.aparte), plan = plan30(h);
    const lista = xs => `<ul class="fugas">${xs.map(x => `<li class="fuga ${x.aparte ? "baja" : x.prioridad}"><label class="fuga-check" title="Es fuga"><input type="checkbox" ${x.esFuga ? "checked" : ""} data-acc-change="fugaMarcar" data-arg="${esc(x.k)}" aria-label="Es fuga: ${esc(x.titulo)}"></label>
          <div><b>${esc(x.titulo)}</b><p>${esc(x.detalle)}</p>${x.aparte ? "" : `<small>${TIPO[x.tipo][0]} · ${PRIO[x.prioridad]} · ${CONF[x.confianza]}</small>`}</div>
          <div class="fuga-v"><b>${plata(x.mensual)}</b><small>${x.unaVez ? "una vez" : `${plata(x.anual)} al año`}</small></div></li>`).join("")}</ul>`;
    return cab(av(ic("buscar"), "var(--oro)"), "Detector de fugas", r.mensual > 0 ? `Fugas: ${plata(Math.round(r.mensual))} al mes` : "Dónde se escapa tu dinero") + cuerpo(
      (vacio ? hoja(`<p class="vacio-mini" style="margin:0">${vacio}</p>`) :
      hoja((r.mensual > 0 ? `<div class="fuga-resumen"><div><b>${plata(Math.round(r.mensual))}</b><span>al mes</span></div><div><b>${plata(Math.round(r.anual))}</b><span>al año</span></div></div>`
          : `<p style="margin:0;font-weight:600">No encontré fugas en lo que se puede recortar.</p>`) +
        `<p class="suave" style="margin:10px 0 0;font-size:13px">Con lo que anotaste en los últimos ${r.meses} ${r.meses === 1 ? "mes" : "meses"}. Solo cuento gastos que se pueden recortar: no cuento vivienda, mercado, servicios, salud, educación, familia, impuestos, aportes, seguros ni cuotas de deudas.</p>`) +
      (fugas.length ? hoja(`<h3 style="margin-top:0">Lo que encontré</h3><p class="suave" style="margin:0 0 6px;font-size:13px">Quita la marca si alguno no es una fuga para ti.</p>${lista(fugas)}`) : "") +
      (aparte.length ? hoja(`<h3 style="margin-top:0">Para tener en cuenta</h3><p class="suave" style="margin:0 0 6px;font-size:13px">No cuentan como fuga. Marca la casilla si alguno sí lo es: tú decides.</p>${lista(aparte)}${aparte.some(x => x.tipo === "tope") ? `<div class="botones"><button type="button" class="btn mini" data-sel="topes">${ic("balanza")} Programar mis topes</button></div>` : ""}`) : "") +
      (plan.length ? hoja(`<h3 style="margin-top:0">Tu plan de 30 días</h3><ol class="fuga-plan">${plan.map(p => `<li><span>Semana ${p.semana}</span><div>${esc(p.que)}${p.ahorro ? `<small>Recuperas unos ${plata(Math.round(p.ahorro))} al mes</small>` : ""}</div></li>`).join("")}</ol>`) : "")),
      "max-width:760px");
  };
})();
