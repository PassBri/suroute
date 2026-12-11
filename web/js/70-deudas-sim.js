/* ==========================================================================
 * Salir de deudas: comparador de métodos y simulador «¿Y si…?». Igual que Android (SimDeudas.kt) e iPhone.
 *  · Comparador: cada método lado a lado — cuándo quedas libre, cuánto pagas en intereses, cuánto ahorras frente
 *    a pagar solo los mínimos y cuánta cuota liberas en los primeros 12 meses.
 *  · Abono extra: un pago único a una deuda hoy (prima, cesantías…): cuántos meses e intereses te ahorra.
 *  · Compra de cartera o refinanciación: unir una o varias deudas en una nueva con otra tasa (E.A.), otro plazo
 *    y un costo de entrada; muestra la cuota nueva y si de verdad pagas menos en total.
 * No guarda nada: simular no cambia tu plan.
 * ========================================================================== */
(() => {
  const SIM = { tipo: "abono", id: "", monto: 0, ids: [], tasa: 0, plazo: 0, costo: 0 };

  /** Cuota fija para pagar un saldo en n meses a una tasa E.A. */
  function cuotaPara(saldo, n, ea) { const r = tasaMes(ea); return n > 0 ? (r > 0 ? saldo * r / (1 - Math.pow(1 + r, -n)) : saldo / n) : 0; }
  /** Cuota que se libera en los primeros 12 meses: los mínimos de las deudas que ya terminaste. */
  const libera12 = (p, lista) => lista.filter(x => x.actual > 0 && p.fin[x.id] && p.fin[x.id] <= 12).reduce((a, x) => a + (Number(x.minimo) || 0), 0);

  /** Lo que pagas cada mes no baja: si el abono cierra la deuda, su cuota pasa a las demás. */
  function abono(lista, metodo, extra, id, monto) {
    const x = lista.find(y => y.id === id), queda = Math.max(0, (x?.actual || 0) - monto);
    return planDeudas(lista.map(y => y.id === id ? { ...y, actual: queda } : y), metodo, extra + (queda <= 0.005 ? Number(x?.minimo) || 0 : 0));
  }
  function cartera(lista, metodo, extra, ids, tasa, plazo, costo) {
    const unir = lista.filter(x => ids.includes(x.id) && x.actual > 0);
    const saldo = unir.reduce((a, x) => a + x.actual, 0) + costo, cuota = cuotaPara(saldo, plazo, tasa);
    const nueva = { id: "_cartera", nombre: "Compra de cartera", actual: saldo, tasa, minimo: cuota };
    // Lo que pagas cada mes no baja: si la cuota nueva es menor que los mínimos de antes, la diferencia va a las demás
    const antes = unir.reduce((a, x) => a + (Number(x.minimo) || 0), 0);
    return { plan: planDeudas([...lista.filter(x => !ids.includes(x.id)), nueva], metodo, Math.max(0, extra + antes - cuota)), cuota, antes, saldo };
  }
  window.simDeudas = { cuotaPara, abono, cartera, libera12 };

  window.deudaSimHtml = (lista, d, planes, base, fechaFin, duracion) => {
    const vivas = lista.filter(x => x.actual > 0); if (!vivas.length) return "";
    const actual = planes[d.metodo], nombreM = m => (METODOS_DEUDA.find(x => x[0] === m) || [])[1] || m;
    const filas = [...METODOS_DEUDA.map(([m]) => [m, nombreM(m), planes[m]]), ["minimos", "Solo los mínimos", base]];
    const ahorro = p => p.meses && base.meses != null ? Math.max(0, base.interes - p.interes) : p.meses && base.meses == null ? null : 0;
    const comparador = `<h3 style="margin:0 0 4px">Compara los métodos</h3>
      <p class="suave" style="margin:0 0 10px">Con tus deudas de hoy y ${d.extra ? `tus ${plata(d.extra)} extra al mes` : "sin pago extra"}. La fila marcada es tu método.</p>
      <div class="asc-tabla"><table class="comp-deudas"><thead><tr><th>Método</th><th class="num">Libre en</th><th class="num">Intereses</th><th class="num">Ahorro frente a mínimos</th><th class="num">Cuota liberada en 12 meses</th></tr></thead><tbody>
      ${filas.map(([m, n, p]) => { const a = ahorro(p); return `<tr class="${m === d.metodo ? "sel" : ""}"><th scope="row">${esc(n)}${m === d.metodo ? ` ${ic("check")}` : ""}</th>
        <td class="num">${p.meses ? `${fechaFin(p.meses)}<small>${duracion(p.meses)}</small>` : "Sin fecha"}</td>
        <td class="num">${p.meses ? plata(Math.round(p.interes)) : "—"}</td>
        <td class="num">${m === "minimos" ? "—" : a == null ? "Sí terminas" : plata(Math.round(a))}</td>
        <td class="num">${p.meses ? plata(Math.round(libera12(p, lista))) : "—"}</td></tr>`; }).join("")}
      </tbody></table></div>`;

    // Simulador
    if (!vivas.some(x => x.id === SIM.id)) SIM.id = vivas.slice().sort((a, b) => (Number(b.tasa) || 0) - (Number(a.tasa) || 0))[0].id;
    SIM.ids = SIM.ids.filter(id => vivas.some(x => x.id === id));
    const pest = [["abono", "Abono extra"], ["cartera", "Compra de cartera"]];
    let cuerpo = "", res = "";
    const cmp = (p, costo = 0) => {
      if (!p.meses) return `<p class="neg"><b>Así la deuda no baja:</b> la cuota no alcanza para los intereses.</p>`;
      if (!actual.meses) return `<p><b>Quedas libre en ${fechaFin(p.meses)}</b> (${duracion(p.meses)}), con ${plata(Math.round(p.interes))} en intereses. Hoy, con tu plan, la deuda no baja.</p>`;
      const dm = actual.meses - p.meses, di = actual.interes - p.interes - costo;
      return `<div class="sim-res"><div><span>Quedas libre</span><b>${fechaFin(p.meses)}</b><small class="${dm > 0 ? "ok" : dm < 0 ? "neg" : ""}">${dm > 0 ? `${duracion(dm)} antes` : dm < 0 ? `${duracion(-dm)} después` : "el mismo mes"}</small></div>
        <div><span>Intereses${costo ? " y costos" : ""}</span><b>${plata(Math.round(p.interes + costo))}</b><small class="${di > 0.5 ? "ok" : di < -0.5 ? "neg" : ""}">${di > 0.5 ? `ahorras ${plata(Math.round(di))}` : di < -0.5 ? `pagas ${plata(Math.round(-di))} más` : "lo mismo"}</small></div></div>`;
    };
    if (SIM.tipo === "abono") {
      const x = vivas.find(y => y.id === SIM.id), monto = Math.min(SIM.monto, x.actual);
      cuerpo = `<div class="sim-campos"><label class="campo"><span>¿A qué deuda?</span><select data-acc-change="deudaSim" data-arg="id">${vivas.map(y => `<option value="${y.id}" ${y.id === SIM.id ? "selected" : ""}>${esc(y.nombre)} · ${plata(y.actual)}</option>`).join("")}</select></label>
        <label class="campo"><span>Abono único hoy</span><input inputmode="decimal" value="${SIM.monto ? esc(numAsc(SIM.monto)) : ""}" placeholder="${plata(500000)}" data-acc-change="deudaSim" data-arg="monto"></label></div>`;
      res = monto > 0 ? cmp(abono(lista, d.metodo, d.extra, SIM.id, monto)) + `<p class="suave" style="font-size:13px;margin:8px 0 0">Un abono a capital baja el saldo de inmediato: pídele al banco que reduzca el plazo, no la cuota, para ahorrar más intereses.</p>`
        : `<p class="suave" style="margin:0">Escribe cuánto podrías abonar (una prima, cesantías, un ingreso extra) y verás cuánto te ahorra.</p>`;
    } else {
      cuerpo = `<fieldset class="sim-unir"><legend>Deudas que unes</legend>${vivas.map(y => `<label><input type="checkbox" ${SIM.ids.includes(y.id) ? "checked" : ""} data-acc-change="deudaSim" data-arg="ids|${y.id}"> ${esc(y.nombre)} <small>${plata(y.actual)} · ${Number(y.tasa) || 0} % E.A.</small></label>`).join("")}</fieldset>
        <div class="sim-campos"><label class="campo"><span>Tasa nueva % (E.A.)</span><input inputmode="decimal" value="${SIM.tasa || ""}" placeholder="18" data-acc-change="deudaSim" data-arg="tasa"></label>
        <label class="campo"><span>Plazo en meses</span><input inputmode="numeric" value="${SIM.plazo || ""}" placeholder="36" data-acc-change="deudaSim" data-arg="plazo"></label>
        <label class="campo"><span>Costos de entrada</span><input inputmode="decimal" value="${SIM.costo ? esc(numAsc(SIM.costo)) : ""}" placeholder="${plata(0)}" data-acc-change="deudaSim" data-arg="costo"></label></div>`;
      if (SIM.ids.length && SIM.tasa > 0 && SIM.plazo > 0) {
        const c = cartera(lista, d.metodo, d.extra, SIM.ids, SIM.tasa, SIM.plazo, SIM.costo);
        const dc = c.antes - c.cuota;
        res = `<p style="margin:0 0 8px">Debes ${plata(Math.round(c.saldo))} en una sola deuda con cuota de <b>${plata(Math.round(c.cuota))}</b> al mes${c.antes ? ` (hoy pagas ${plata(Math.round(c.antes))} de mínimos: ${dc > 0.5 ? `${plata(Math.round(dc))} menos al mes` : dc < -0.5 ? `${plata(Math.round(-dc))} más al mes` : "lo mismo"})` : ""}.</p>`
          + cmp(c.plan, 0) + `<p class="suave" style="font-size:13px;margin:8px 0 0">Conviene si la tasa es más baja <i>y</i> el total que pagas baja. Un plazo largo baja la cuota pero puede subir los intereses: compara antes de firmar y no vuelvas a usar las tarjetas que cierras.</p>`;
      } else res = `<p class="suave" style="margin:0">Marca las deudas que unirías y escribe la tasa y el plazo que te ofrecen.</p>`;
    }
    const simulador = `<h3 style="margin:0 0 4px">¿Y si…?</h3><p class="suave" style="margin:0 0 10px">Simula antes de decidir. Nada de esto cambia tu plan.</p>
      <div class="sim-pest" role="tablist">${pest.map(([k, n]) => `<button type="button" role="tab" aria-selected="${SIM.tipo === k}" class="${SIM.tipo === k ? "sel" : ""}" data-acc="deudaSimTipo" data-arg="${k}">${n}</button>`).join("")}</div>
      ${cuerpo}<div class="sim-salida" aria-live="polite">${res}</div>`;
    return hoja(comparador) + hoja(simulador);
  };

  Object.assign(ACC, {
    deudaSimTipo(el, k) { SIM.tipo = k; pintarDetalle(); },
    deudaSim(el, arg) {
      if (arg.startsWith("ids|")) { const id = arg.slice(4); SIM.ids = el.checked ? [...new Set([...SIM.ids, id])] : SIM.ids.filter(x => x !== id); }
      else if (arg === "id") SIM.id = el.value;
      else if (arg === "plazo") SIM.plazo = Math.round(Math.abs(montoFin(el.value)));
      else SIM[arg] = Math.abs(montoFin(el.value));
      pintarDetalle();
    },
  });
})();
