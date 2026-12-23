/* ==========================================================================
 * Las siete fases a la vista en cada herramienta de Ascenso financiero (igual que Android e iPhone).
 * Arriba de cada pantalla, una cinta con las 7 fases: las cumplidas, la de ahora y la fase a la que pertenece
 * esa herramienta. Tocarla abre «Tu expedición financiera». Así la persona ve en qué parte del viaje está.
 * ========================================================================== */
(() => {
  const NOMBRES = ["Orientación", "Preparación", "Travesía", "Ascenso", "Culminación", "Contemplación", "Descenso"];
  /** La fase de cada herramienta. */
  const DE = { "finanzas.salud": 0, "finanzas.intel": 0, "finanzas.ambito": 0, "finanzas.escudo": 1, "finanzas.ingresos": 3, "finanzas.invertir": 3, "finanzas.fugas": 1, "finanzas.topes": 1, "finanzas.metasfin": 1, "finanzas.deudas": 3, "finanzas.plan90": 3, "finanzas.espera": 2,
    "finanzas.fijos": 1, "finanzas.m": 1, "finanzas.d": 2, "finanzas.patrimonio": 3, "finanzas.hitos": 4, "finanzas.grafica": 5 };

  function cintaFases(fase) {
    if (!window.fasesFin) return "";
    const f = fasesFin(), aqui = fase === f.actual;
    return `<button type="button" class="cinta-fases" data-sel="fases" aria-label="Tu expedición financiera: fase ${f.actual + 1} de 7, ${NOMBRES[f.actual]}. Esta herramienta es de la fase ${NOMBRES[fase]}.">
      <span class="cf-puntos" aria-hidden="true">${NOMBRES.map((_, i) => `<i class="${f.ev[i].ok ? "ok" : ""}${i === f.actual ? " ahora" : ""}${i === fase ? " esta" : ""}"></i>`).join("")}</span>
      <span class="cf-txt"><b>Fase ${f.actual + 1} de 7 · ${NOMBRES[f.actual]}</b><small>${aqui ? "Esta herramienta es la de tu fase de ahora" : `Esta herramienta es de la fase ${fase + 1}, ${NOMBRES[fase]}`}</small></span>${ic("der")}</button>`;
  }
  window.cintaFases = cintaFases;

  Object.entries(DE).forEach(([k, fase]) => {
    const orig = DET[k]; if (!orig) return;
    DET[k] = (...a) => {
      const h = orig(...a), marca = '<div class="ancho" style="gap:18px;';
      const i = h.indexOf(marca); if (i < 0) return h;
      const j = h.indexOf(">", i) + 1;
      return h.slice(0, j) + cintaFases(fase) + h.slice(j);
    };
  });
})();
