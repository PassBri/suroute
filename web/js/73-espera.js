/* ==========================================================================
 * Lista de espera (regla de oro contra las compras emocionales; igual que Android, Espera.kt, e iPhone).
 * Lo que quieres comprar y no estaba en el plan va aquí con su precio. Después de la espera (24 h, 48 h o 7 días)
 * decides: «Lo compro» lo anota como gasto de hoy en su bolsillo; «Ya no lo quiero» cuenta como dinero que no se fue.
 * Respuesta "fin#espera": [{ id, n, m, c, t (cuándo se anotó, ms), h (horas de espera), e ("" | "si" | "no"), d (cuándo se decidió) }].
 * ========================================================================== */
(() => {
  const CLAVE = "fin#espera";
  const ESPERAS = [[24, "24 horas"], [48, "48 horas"], [168, "7 días"]];
  const leer = () => { try { const l = JSON.parse(respuesta(CLAVE) || "[]"); return Array.isArray(l) ? l.filter(x => x && x.id && x.n) : []; } catch { return []; } };
  const guardar = l => responder(ASC.WB, CLAVE, l.length ? JSON.stringify(l.slice(-200)) : "");
  const lista = (x, ahora = Date.now()) => ahora >= x.t + x.h * 36e5;
  function esperaFin() {
    const l = leer(), ahora = Date.now(), vivas = l.filter(x => !x.e);
    return { vivas, listas: vivas.filter(x => lista(x, ahora)).length, evitado: l.filter(x => x.e === "no").reduce((a, x) => a + (Number(x.m) || 0), 0), l };
  }
  window.esperaFin = esperaFin;
  const cuando = t => new Date(t).toLocaleString("es", { weekday: "long", day: "numeric", month: "long", hour: "numeric", minute: "2-digit" });

  DET["finanzas.espera"] = () => {
    const r = esperaFin(), hechas = r.l.filter(x => x.e).slice(-8).reverse();
    return cab(av(ic("reloj") || ic("pausa") || ic("bolsa"), "var(--oro)"), "Lista de espera", "Regla de oro: espera antes de comprar") + cuerpo(
      hoja(`<p style="margin:0 0 6px">¿Quieres algo que no estaba en tu plan? Anótalo aquí y espera. Si después de la espera todavía lo quieres y te alcanza, cómpralo sin culpa. Casi siempre el antojo se pasa.</p>
        ${r.evitado ? `<p class="esp-evitado"><b>${plata(Math.round(r.evitado))}</b> que no se fueron en compras por impulso.</p>` : ""}
        <form class="asc-nuevo" data-form="esperaNueva"><div class="asc-fila-nueva">
          <label class="campo"><span>¿Qué quieres comprar?</span><input name="texto" maxlength="80" placeholder="Unos tenis" required></label>
          <label class="campo"><span>¿Cuánto cuesta?</span><input name="monto" inputmode="decimal" placeholder="${plata(180000)}" required></label>
          <label class="campo"><span>Bolsillo</span><select name="cat">${opcionesBolsillo("gas", "compras")}</select></label>
          <label class="campo"><span>Espera</span><select name="h">${ESPERAS.map(([h, n]) => `<option value="${h}" ${h === 48 ? "selected" : ""}>${n}</option>`).join("")}</select></label>
          <button class="btn lleno" type="submit">Poner en espera</button></div></form>`) +
      (r.vivas.length ? hoja(`<h3 style="margin-top:0">En espera</h3><ul class="esp-lista">${r.vivas.slice().sort((a, b) => (a.t + a.h * 36e5) - (b.t + b.h * 36e5)).map(x => { const ok = lista(x);
        return `<li class="${ok ? "lista" : ""}"><div><b>${esc(x.n)}</b><small>${plata(Number(x.m) || 0)} · ${esc(catDe("gas", x.c)?.[1] || "")}</small>
          <small>${ok ? "Ya pasó la espera: ¿todavía lo quieres?" : `Puedes decidir desde el ${cuando(x.t + x.h * 36e5)}`}</small></div>
          <div class="esp-acc">${ok ? `<button class="btn mini lleno" data-acc="esperaDecidir" data-arg="${x.id}|si">Lo compro</button>` : ""}
            <button class="btn mini" data-acc="esperaDecidir" data-arg="${x.id}|no">Ya no lo quiero</button></div></li>`; }).join("")}</ul>`) : "") +
      (hechas.length ? hoja(`<h3 style="margin-top:0">Lo que decidiste</h3><ul class="esp-lista hechas">${hechas.map(x => `<li><div><b>${esc(x.n)}</b><small>${plata(Number(x.m) || 0)} · ${x.e === "si" ? "Lo compraste" : "No lo compraste"}</small></div></li>`).join("")}</ul>`) : ""),
      "max-width:760px");
  };

  window.FORMULARIOS = Object.assign(window.FORMULARIOS || {}, {
    esperaNueva(form, datos, texto) {
      const m = Math.abs(montoFin(datos.get("monto"))); if (!texto || !m) { toast("Escribe qué y cuánto cuesta"); return; }
      const h = Number(datos.get("h")) || 48, l = leer();
      l.push({ id: "e" + nuevoId(), n: texto.slice(0, 80), m, c: String(datos.get("cat") || "compras"), t: Date.now(), h, e: "" });
      guardar(l); toast(`En espera. Decides el ${cuando(Date.now() + h * 36e5)}`); pintarDetalle();
    },
  });
  Object.assign(ACC, {
    esperaDecidir(_, arg) {
      const [id, e] = arg.split("|"), l = leer(), x = l.find(y => y.id === id); if (!x) return;
      x.e = e; x.d = Date.now(); guardar(l);
      if (e === "si") { const f = iso(hoyFecha()); guardarMovs(f, [...movsGuardados(f), { id: "m" + nuevoId(), t: "gas", m: Number(x.m) || 0, c: x.c || "compras", n: x.n }]); toast(`Anotado hoy en ${catDe("gas", x.c)?.[1] || "tus gastos"}`); }
      else toast(`${plata(Number(x.m) || 0)} que no se fueron`);
      pintarDetalle();
    },
  });
})();
