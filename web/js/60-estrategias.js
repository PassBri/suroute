"use strict";
/* =========================================================================
 * SuRoute · Biblioteca de estrategias, compromisos y pruebas de resistencia
 * Todo es contenido (datos), no código: textos con {variables} que se llenan con las cifras de cada persona,
 * y una condición «cuándo aplica» elegida de una lista. Así el equipo de moderación puede editarlo, agregar o
 * quitar desde el panel de Ascenso financiero › Salud financiera › Estrategias y compromisos, sin tocar la app. Lo editado se guarda en la tabla
 * pública fin_contenido (la lee todo el mundo, solo la moderación escribe); si no hay nada guardado, rige lo de aquí.
 * Fuentes de lo precargado: CFPB «Your Money, Your Goals», Dave Ramsey (presupuesto base cero, bola de nieve),
 * método avalancha, George S. Clason («El hombre más rico de Babilonia»), Hani Motoko (Kakebo), Vicki Robin
 * («La bolsa o la vida»), Ramit Sethi (gasto consciente, automatizar), Thaler y Benartzi («Ahorra más mañana»),
 * Elizabeth Warren (50/30/20), Robert Kiyosaki, la Superintendencia Financiera de Colombia y el método Ruta a la Cima.
 * ========================================================================= */
(function () {
  const $ = v => plata(Math.round(v || 0)), P = v => Math.round((v || 0) * 100) + " %", N1 = v => (v || 0).toLocaleString("es", { maximumFractionDigits: 1 });

  /** Las variables que se pueden usar en los textos: {clave} → valor con las cifras de la persona. */
  const VARS = {
    ingreso: ["Ingreso al mes", c => $(c.ingM)], gasto_pct: ["Gasto ÷ ingreso", c => P(c.gastoIng)], deficit: ["Lo que falta al mes (déficit)", c => $(c.deficitM)],
    verde_ideal: ["50 % del ingreso", c => $(c.ingM * 0.5)], amarilla_ideal: ["30 % del ingreso", c => $(c.ingM * 0.3)], roja_ideal: ["20 % del ingreso", c => $(c.ingM * 0.2)],
    amarilla_pct: ["Mochila amarilla %", c => P(c.amarilla)], exceso_amarilla: ["Lo que se pasa la amarilla", c => $(c.excesoAm)], tope_semanal: ["Tope semanal de gastos variables", c => $(c.ingM * 0.3 / 4.3)],
    exceso_verde: ["Lo que se pasa la verde", c => $(c.excesoVe)], vivienda_pct: ["Hogar ÷ ingreso", c => P(c.vivienda)], hormiga_mes: ["Gastos hormiga al mes", c => $(c.hormigaM)],
    suscripciones_mes: ["Suscripciones al mes", c => $(c.suscM)], tope_hormiga: ["3 % del ingreso", c => $(c.ingM * 0.03)], valor_hora: ["Valor de una hora de trabajo", c => $(c.ingM / 192)],
    ahorro_pct: ["Ahorro + inversión %", c => P(c.cons)], aporte_inicial: ["Aporte sugerido (10 % o más)", c => $(Math.max(c.construyeM, c.ingM * 0.1))],
    aporte_10: ["10 % del ingreso", c => $(c.ingM * 0.1)], meses_al_20: ["Meses para llegar al 20 % subiendo 1 punto", c => String(Math.max(0, Math.ceil((0.2 - c.cons) * 100)))],
    fondo_meses: ["Meses que cubre el fondo", c => N1(c.fondo)], gasto_fijo_mes: ["Gastos fijos al mes", c => $(c.fijosM)], fondo_3: ["3 meses de gastos fijos", c => $(c.fijosM * 3)],
    fondo_6: ["6 meses de gastos fijos", c => $(c.fijosM * 6)], falta_1mes: ["Lo que falta para 1 mes de fondo", c => $(c.falta1)], falta_3meses: ["Lo que falta para 3 meses de fondo", c => $(c.falta3)],
    aporte_fondo: ["Aporte mensual sugerido al fondo", c => $(Math.max(c.falta3 / 12, c.ingM * 0.05))], excedente_fondo: ["Lo que pasa de 6 meses de fondo", c => $(c.emergencia - c.fijosM * 6)],
    deudas_consumo: ["Número de deudas de consumo", c => String(c.malas)], deuda_total: ["Total de deudas", c => $(c.deudaTotal)], libre_en: ["Mes en que quedas libre de deudas", c => c.libreEn || "sin fecha"],
    metodo: ["Método de pago de deudas", c => ({ avalancha: "avalancha (primero la de mayor interés)", bola: "bola de nieve (primero la más pequeña)", flujo: "flujo de caja (primero la que libera más cuota)", hibrido: "híbrido (primero las que cierras en 3 meses, luego avalancha)", propio: "de tu propio orden" })[c.metodo] || "avalancha (primero la de mayor interés)"],
    deuda_objetivo: ["Deuda a la que va el extra", c => c.objetivo || "tu deuda objetivo"], abono_extra: ["Abono extra al mes", c => $(c.extra || c.ingM * 0.05)],
    dti_pct: ["Cuotas ÷ ingreso", c => P(c.dti)], endeuda_pct: ["Lo que debes ÷ lo que tienes", c => P(c.endeuda)], deuda_cara: ["Deuda más cara", c => c.cara || "—"], tasa_cara: ["Tasa de la deuda más cara", c => (c.tasaCara || 0) + " %"],
    deuda_liberada: ["Primera deuda que terminas", c => c.primeraLibre || "—"], cuota_liberada: ["Cuota que se libera", c => $(c.cuotaLibre)],
    metas_atrasadas: ["Metas atrasadas", c => String(c.metasMal)], aporte_metas: ["Aporte que piden tus metas", c => $(c.aporteMetas)], margen: ["Tu margen al mes", c => $(c.margen)],
    pasivo_10: ["Ingreso pasivo para el 10 % de tu vida", c => $(c.vidaM * 0.1)], revision: ["Fecha de la próxima revisión", c => c.revision], fecha_15: ["Fecha en 15 días", c => c.en15],
  };
  /** Las condiciones «cuándo aplica». */
  const CUANDO = {
    siempre: ["Siempre", () => true], deficit: ["Hay déficit (sale más de lo que entra)", c => c.deficitM > 0],
    gastar_fragil: ["Gastar: Frágil o Vulnerable", c => c.niv.gastar >= 2], gastar_no_solida: ["Gastar: no es Sólida", c => c.niv.gastar >= 1], gastar_bien: ["Gastar: Sólida o Estable", c => c.niv.gastar <= 1],
    amarilla_alta: ["Mochila amarilla sobre el 30 %", c => c.excesoAm > 0], hormiga: ["Gastos hormiga o suscripciones", c => c.hormiga > 0.03 || c.suscM > 0],
    fijos_altos: ["Gastos fijos o vivienda altos", c => c.excesoVe > 0 || c.vivienda > 0.35], ahorro_bajo: ["Ahorro + inversión bajo el 20 %", c => c.cons < 0.2],
    ahorro_en_camino: ["Ahorra algo, pero menos del 20 %", c => c.cons > 0 && c.cons < 0.2], fondo_bajo: ["Fondo de emergencia bajo 3 meses", c => c.fondo < 3],
    fondo_sobra: ["Fondo de emergencia sobre 6 meses", c => c.fondo > 6], ahorrar_fragil: ["Ahorrar: Frágil o Vulnerable", c => c.niv.ahorrar >= 2],
    ahorrar_o_gastar: ["Ahorrar o Gastar no son Sólidas", c => c.niv.ahorrar >= 1 || c.niv.gastar >= 1], deudas_consumo: ["Tiene deudas de consumo", c => c.malas > 0],
    deber_fragil: ["Deber: Frágil o Vulnerable, o deudas de consumo", c => c.niv.deber >= 2 || c.malas > 0], deuda_cara: ["Cuotas sobre 30 % o tasa sobre 20 %", c => c.dti > 0.3 || c.tasaCara > 20],
    tiene_deudas: ["Tiene deudas", c => c.nDeudas > 0], deuda_liberada: ["Va a terminar una deuda", c => c.primeraLibre != null], deuda_grande: ["Deudas mayores a un año de ingresos", c => c.deudaTotal > c.ingM * 12],
    metas_revisar: ["Sin metas, o metas atrasadas o irreales", c => !c.nMetas || c.metasMal > 0 || c.metasIrreales], sin_pasivos: ["Ingresos pasivos bajo el 5 %", c => c.pasivos < 0.05],
    listo_invertir: ["Fondo de 3 meses y ahorro del 10 % o más", c => c.fondo >= 3 && c.cons >= 0.1], una_fuente: ["Una sola fuente de ingreso o ingresos variables", c => c.nFuentes <= 1 || c.cvIng > 0.25],
  };
  const DIMS = { gastar: "Gastar con equilibrio", ahorrar: "Ahorrar y protegerte", deber: "Deber con inteligencia", crecer: "Planear y crecer" };

  /* ---------- Lo precargado ---------- */
  const s = (id, dim, h, prio, cuando, titulo, fuente, por, pasos, mide) => ({ id, dim, h, prio, cuando, titulo, fuente, por, pasos, mide, activo: true });
  const ESTRATEGIAS = [
    s("deficit", "gastar", 1, 100, "deficit", "Plan de choque contra el déficit", "CFPB · Your Money, Your Goals", "Cada mes salen {deficit} más de lo que entra. Mientras eso siga, cualquier ahorro se pierde y la deuda crece.",
      ["Haz la lista de todo lo que gastaste el último mes y marca lo que no era esencial.", "Recorta al menos {deficit} al mes, empezando por la mochila amarilla.", "Pausa 30 días las compras que no sean comida, vivienda, salud o transporte.", "Busca un ingreso extra temporal: horas adicionales, vender lo que no usas o un servicio que sepas hacer."], "Ningún mes en rojo durante los próximos 3 meses."),
    s("base-cero", "gastar", 1, 90, "gastar_fragil", "Presupuesto base cero", "Dave Ramsey · presupuesto base cero", "Hoy tus gastos son el {gasto_pct} de lo que entra. Si cada peso tiene destino antes de que empiece el mes, deja de «desaparecer».",
      ["Antes del día 1, reparte tu ingreso ({ingreso}): verde {verde_ideal}, amarilla {amarilla_ideal} y roja {roja_ideal}.", "Ingreso menos todo lo asignado debe dar cero: si sobra, va a la mochila roja.", "Anota cada gasto el mismo día en SuRoute.", "Cada domingo compara lo gastado con lo asignado y ajusta la semana siguiente."], "Gasto ÷ ingreso por debajo del 85 % en 3 meses y del 70 % en un año."),
    s("kakebo", "gastar", 1, 55, "gastar_no_solida", "Método Kakebo: cuatro preguntas cada mes", "Hani Motoko · Kakebo (1904)", "Tus gastos variables son el {amarilla_pct} de tus ingresos. El Kakebo funciona porque obliga a decidir antes de gastar.",
      ["Al empezar el mes responde: ¿cuánto dinero tengo?, ¿cuánto quiero ahorrar?, ¿cuánto voy a gastar? y ¿cómo puedo mejorar?", "Separa tus gastos en cuatro grupos: supervivencia, ocio, cultura y extras.", "Al cerrar el mes, compara y escribe una sola mejora para el siguiente."], "La mochila amarilla baja hacia el 30 %."),
    s("amarilla", "gastar", 3, 80, "amarilla_alta", "Lleva la mochila amarilla al 30 %", "Elizabeth Warren · regla 50/30/20", "Tus gastos variables llegan al {amarilla_pct}; bajarlos al 30 % libera {exceso_amarilla} al mes para tu futuro.",
      ["Ponte un tope semanal de {tope_semanal} para gastos variables.", "Pásalo a una cuenta o tarjeta débito aparte: cuando se acaba, se acaba.", "Regla de las 72 horas: si una compra no estaba planeada, espera tres días.", "Lleva lo liberado ({exceso_amarilla}) directo a ahorro o a tu deuda más cara."], "Mochila amarilla en 30 % o menos."),
    s("hormiga", "gastar", 1, 50, "hormiga", "Caza de gastos hormiga y suscripciones", "Guías de educación financiera de la banca colombiana", "Los gastos pequeños suman: {hormiga_mes} al mes en gastos hormiga y {suscripciones_mes} en suscripciones.",
      ["Revisa tu extracto y haz la lista de todas tus suscripciones.", "Cancela las que no usaste el último mes.", "Ponle un tope diario a cafés, domicilios y antojos.", "Anota los gastos hormiga una semana completa: verlos es la mitad del cambio."], "Gastos hormiga por debajo del 3 % de tus ingresos."),
    s("fijos", "gastar", 3, 60, "fijos_altos", "Renegocia tus gastos fijos", "CFPB · Your Money, Your Goals", "Tus gastos fijos pasan del 50 % en {exceso_verde} y la vivienda se lleva el {vivienda_pct} de tus ingresos (sano: hasta 30 %).",
      ["Pide tres cotizaciones de tus seguros y de tus planes de celular e internet.", "Llama a cada proveedor y pide un mejor precio o un plan menor.", "Si la vivienda pasa del 30 %, evalúa compartir gastos o mudarte al terminar el contrato.", "Lo que ahorres, prográmalo de inmediato a la mochila roja."], "Mochila verde en 50 % o menos."),
    s("horas", "gastar", 3, 35, "gastar_no_solida", "Mide tus compras en horas de vida", "Vicki Robin · La bolsa o la vida", "Cada compra cuesta horas de tu vida. Con tus ingresos, una hora de trabajo vale cerca de {valor_hora}.",
      ["Calcula tu valor hora real: lo que ganas al mes ({ingreso}) entre las horas que trabajas y te desplazas.", "Antes de cada compra mayor, tradúcela a horas: ¿vale tantas horas de tu vida?", "Al final del mes, mira qué gastos te dieron alegría y cuáles no."], "Menos compras impulsivas y gasto ÷ ingreso a la baja."),
    s("consciente", "gastar", 12, 30, "gastar_bien", "Gasto consciente", "Ramit Sethi · I Will Teach You to Be Rich", "Ya cubres tus gastos con margen. El siguiente nivel es gastar sin culpa en lo que amas y recortar sin piedad lo que no te importa.",
      ["Elige dos o tres cosas en las que te encanta gastar y dales presupuesto propio.", "Recorta a fondo lo que no te da alegría.", "Automatiza: pago de cuentas, ahorro e inversión el mismo día del sueldo."], "Sigues por debajo del 70 % de gasto ÷ ingreso."),
    s("pagate", "ahorrar", 1, 85, "ahorro_bajo", "Págate primero", "George S. Clason · El hombre más rico de Babilonia", "Hoy apartas el {ahorro_pct} de lo que entra. El ahorro que depende de «lo que sobre» casi nunca llega.",
      ["Programa una transferencia automática el mismo día que te pagan: empieza con {aporte_inicial}.", "Llévala a una cuenta separada, sin tarjeta, para que no sea fácil gastarla.", "Vive con lo que queda; ajusta la mochila amarilla, no tu ahorro."], "Ahorro + inversión: primero 10 %, luego 20 % de tus ingresos."),
    s("fondo", "ahorrar", 3, 88, "fondo_bajo", "Fondo de emergencia por escalones", "CFPB · estrategias para el ahorro de emergencia", "Tu fondo cubre {fondo_meses} meses de gastos fijos; para llegar a 3 te faltan {falta_3meses}.",
      ["Escalón 1: un mes de gastos fijos ({gasto_fijo_mes}). Escalón 2: tres meses ({fondo_3}). Escalón 3: seis meses ({fondo_6}).", "Guárdalo en una cuenta de ahorro aparte, que puedas sacar en un día pero no con la tarjeta del diario.", "Úsalo solo para emergencias reales: salud, pérdida de ingreso, daños urgentes. Si lo usas, repónlo primero.", "Lleva ahí primas, bonificaciones y devoluciones de impuestos."], "Fondo de emergencia de 3 meses o más."),
    s("escalonado", "ahorrar", 12, 60, "ahorro_en_camino", "Ahorro escalonado: sube un punto cada mes", "Richard Thaler y Shlomo Benartzi · Ahorra más mañana", "Pasar de {ahorro_pct} a 20 % de golpe es difícil; subir un punto por mes casi no se siente. Llegarías en {meses_al_20} meses.",
      ["Cada mes sube en un 1 % de tu ingreso la transferencia automática de ahorro.", "Cada vez que recibas un aumento, la mitad va a ahorro e inversión.", "Meta: {roja_ideal} al mes (20 %)."], "Ahorro + inversión sube un punto por mes."),
    s("previsibles", "ahorrar", 3, 40, "ahorrar_o_gastar", "Bolsillos para los gastos que sí sabes que vienen", "Fondos por objetivo (sinking funds)", "Muchas «emergencias» no lo son: matrícula, SOAT, impuestos, vacaciones, regalos de diciembre. Si los ahorras de a poco, no rompen el mes.",
      ["Haz la lista de los gastos grandes del año y cuánto cuesta cada uno.", "Divide cada valor entre los meses que faltan y apártalo cada mes.", "Crea una meta financiera por cada uno en SuRoute para ver su avance."], "Ningún gasto previsible pagado con deuda o con el fondo de emergencia."),
    s("52semanas", "ahorrar", 12, 30, "ahorrar_fragil", "Reto de las 52 semanas", "Reto popular de ahorro", "Un reto sencillo para crear el hábito: cada semana ahorras un poco más que la anterior.",
      ["Elige un valor base pequeño y ahórralo la semana 1; la semana 2 el doble, y así hasta la 52.", "Si una semana no puedes, hazla al revés: empieza por las cifras grandes cuando tengas prima.", "Lleva el dinero a una meta financiera para ver cómo crece."], "52 semanas sin saltarte ninguna."),
    s("excedente", "ahorrar", 3, 50, "fondo_sobra", "Pon a trabajar el excedente del fondo", "Ramit Sethi · automatizar e invertir", "Tu fondo cubre {fondo_meses} meses: lo que pasa de 6 ({excedente_fondo}) pierde valor quieto.",
      ["Deja 6 meses de gastos fijos a la mano.", "El resto llévalo a una inversión acorde a tu plazo: CDT, fondo de inversión colectiva o acciones diversificadas.", "Si tienes deudas caras, abónalo primero a la de mayor interés."], "Ingreso pasivo y rendimiento de tus activos al alza."),
    s("metodo-deuda", "deber", 3, 90, "deudas_consumo", "Sal de deudas con método", "Dave Ramsey · bola de nieve / método avalancha", "Tienes {deudas_consumo} deudas de consumo. Con tu plan actual quedas libre en {libre_en}.",
      ["Paga la cuota mínima de todas y pon todo el dinero extra en una sola con el método {metodo}: hoy es «{deuda_objetivo}».", "Cuando termines una, suma su cuota a la siguiente: así la bola crece sola.", "Define un abono extra fijo al mes en «Salir de deudas» ({abono_extra}): cada peso extra acorta el camino."], "Deudas de consumo en cero y la fecha de libertad cada vez más cerca."),
    s("congela", "deber", 1, 80, "deber_fragil", "Congela las deudas nuevas", "CFPB · Your Money, Your Goals", "Tus cuotas son el {dti_pct} de tu ingreso y debes el {endeuda_pct} de lo que tienes. Ninguna salida funciona si siguen entrando deudas.",
      ["Guarda las tarjetas de crédito y quítalas de las apps de compra.", "Nada a cuotas que no produzca ingresos o valor (negocio, estudio, vivienda).", "Si te ofrecen un crédito, espera 30 días antes de decidir."], "Cero deudas nuevas de consumo en 90 días."),
    s("renegocia", "deber", 1, 78, "deuda_cara", "Renegocia tasa o plazo", "Superintendencia Financiera de Colombia · derechos del consumidor financiero", "Tu deuda más cara («{deuda_cara}») cobra {tasa_cara} anual y tus cuotas se llevan el {dti_pct} de tu ingreso.",
      ["Llama a tu banco y pide una tasa menor: menciona tu buen historial de pagos.", "Cotiza una compra de cartera en otras dos entidades y compara el costo total, no solo la cuota.", "Si no alcanzas a pagar, pide un acuerdo de pago antes de atrasarte."], "Cuotas de deuda por debajo del 30 % de tu ingreso."),
    s("capital", "deber", 12, 45, "tiene_deudas", "Abonos a capital que acortan el plazo", "Amortización de créditos (sistema francés)", "Cada abono extra a capital ahorra todos los intereses que ese dinero habría generado hasta el final del crédito.",
      ["Cuando hagas un abono extra, pide que reduzca el plazo, no la cuota: ahorras más intereses.", "Lleva primas, bonificaciones y devoluciones de impuestos a capital.", "Anota cada abono en «Salir de deudas» para ver cómo se mueve tu fecha de libertad."], "Fecha de fin de cada crédito cada vez más cerca."),
    s("cuota-liberada", "deber", 12, 40, "deuda_liberada", "Que la cuota liberada no desaparezca", "Dave Ramsey · bola de nieve", "Cuando termines de pagar «{deuda_liberada}», se liberan {cuota_liberada} al mes. Si no le das destino, se gastan sin darte cuenta.",
      ["Ese mismo mes, programa la cuota liberada a la siguiente deuda o a tu ahorro.", "Celébralo con algo pequeño: es un campamento ganado.", "Actualiza tu presupuesto para que esa plata ya tenga dueño."], "La cuota liberada pasa completa a deuda o ahorro."),
    s("smart", "crecer", 1, 65, "metas_revisar", "Metas con número y fecha", "Metas SMART · método Ruta a la Cima", "Tus metas piden {aporte_metas} al mes y tu margen es de {margen}; {metas_atrasadas} van atrasadas. Sin metas realistas, el ahorro no tiene destino.",
      ["Escribe cada meta con monto, fecha y aporte mensual en «Metas financieras».", "Ordénalas: primero emergencia, luego deudas, luego sueños.", "Si el aporte no cabe en tu margen, mueve la fecha o divide la meta en etapas."], "Todas tus metas «a tiempo»."),
    s("pasivo", "crecer", 12, 45, "sin_pasivos", "Tu primer ingreso pasivo", "Robert Kiyosaki · Padre rico, padre pobre", "Hoy casi todo tu ingreso depende de tu tiempo. Que tus rentas paguen el 10 % de tu vida significa {pasivo_10} al mes.",
      ["Elige una fuente: intereses de un CDT o fondo, arriendo de un espacio, dividendos o un producto que se venda sin ti.", "Empieza pequeño y anota ese ingreso en la categoría «Ingreso pasivo».", "Reinvierte lo que te dé hasta que crezca."], "Ingresos pasivos ÷ ingresos por encima del 5 %, luego del 20 %."),
    s("invierte", "crecer", 12, 50, "listo_invertir", "Invierte con constancia", "Inversión periódica (costo promedio) · Ramit Sethi", "Ya tienes colchón y hábito de ahorro: el paso siguiente es que el tiempo trabaje a tu favor.",
      ["Programa un aporte mensual fijo a inversión (por ejemplo {aporte_10}).", "Elige instrumentos diversificados y de bajo costo, acordes a tu plazo.", "Revisa una vez por trimestre y no vendas por miedo."], "Rendimiento de tus activos e ingreso pasivo al alza."),
    s("fuentes", "crecer", 12, 40, "una_fuente", "Diversifica tus fuentes de ingreso", "Educación financiera · gestión del riesgo", "Depender de una sola fuente, o de ingresos que cambian mucho, hace frágil todo lo demás.",
      ["Identifica una habilidad que otros pagarían: clases, asesorías, un oficio.", "Prueba una segunda fuente pequeña durante 3 meses.", "Con ingresos variables, presupuesta con tu mes más bajo y ahorra lo de los meses altos."], "Dos o más fuentes de ingreso."),
    s("seguros", "crecer", 12, 35, "deuda_grande", "Protege lo que construyes", "Planeación financiera · gestión de riesgos", "Tus deudas ({deuda_total}) superan un año de ingresos: si algo te pasa, tu familia quedaría con ellas.",
      ["Revisa que tus créditos tengan seguro de vida deudor.", "Evalúa un seguro de vida si alguien depende de tus ingresos.", "Deja claro quién y cómo accede a tus cuentas en una emergencia."], "Deudas grandes cubiertas por un seguro."),
    s("revision", "crecer", 1, 20, "siempre", "Cita mensual con tu dinero", "Método Ruta a la Cima · revisión mensual", "Lo que se revisa, mejora. Treinta minutos al mes bastan para no perder el rumbo.",
      ["Elige un día fijo al mes (por ejemplo, el primer domingo).", "Descarga este análisis y compáralo con el anterior.", "Escribe un logro y un ajuste para el mes siguiente."], "Un análisis revisado cada mes."),
  ];
  const k = (id, prio, cuando, texto, frec, meta) => ({ id, prio, cuando, texto, frec, meta, activo: true });
  const COMPROMISOS = [
    k("c-deficit", 100, "deficit", "Recortaré {deficit} al mes hasta que ningún mes cierre en rojo.", "Cada mes", "0 meses en rojo"),
    k("c-deudas-nuevas", 90, "deudas_consumo", "No usaré tarjetas de crédito ni compraré a cuotas durante los próximos 90 días.", "90 días", "0 deudas nuevas"),
    k("c-fondo", 88, "fondo_bajo", "Aportaré {aporte_fondo} al mes a mi fondo de emergencia hasta completar 3 meses ({fondo_3}).", "Cada mes", "Fondo ≥ 3 meses"),
    k("c-abono", 86, "deudas_consumo", "Abonaré {abono_extra} extra al mes a «{deuda_objetivo}».", "Cada mes", "Fecha de libertad más cerca"),
    k("c-pagate", 85, "ahorro_bajo", "Programaré una transferencia automática de {aporte_inicial} el día que me paguen.", "Cada mes", "Ahorro + inversión ≥ 20 %"),
    k("c-amarilla", 80, "amarilla_alta", "No gastaré más de {tope_semanal} por semana en gastos variables.", "Cada semana", "Mochila amarilla ≤ 30 %"),
    k("c-banco", 75, "deuda_cara", "Llamaré a mi banco antes del {fecha_15} para pedir mejor tasa o plazo.", "Una vez", "Cuota o tasa menor"),
    k("c-registro", 70, "gastar_no_solida", "Anotaré todos mis movimientos el mismo día, durante 30 días seguidos.", "Cada día", "30 de 30 días"),
    k("c-metas", 65, "metas_revisar", "Revisaré mis metas y les pondré monto y fecha realistas antes del {fecha_15}.", "Una vez", "Metas a tiempo"),
    k("c-hormiga", 50, "hormiga", "Pondré un tope de {tope_hormiga} al mes a los gastos hormiga y cancelaré las suscripciones que no use.", "Cada mes", "Hormiga ≤ 3 %"),
    k("c-aprender", 40, "sin_pasivos", "Dedicaré una hora a la semana a aprender a invertir (un libro, un curso, un asesor).", "Cada semana", "Primer ingreso pasivo"),
    k("c-revision", 30, "siempre", "Revisaré este análisis el {revision} y compararé mis cifras.", "Cada mes", "Un análisis al mes"),
  ];
  /** Pruebas de resistencia: el tipo decide el cálculo; el valor es el porcentaje o los puntos del escenario. */
  const TIPOS_ESTRES = { sin_ingreso: "Dejar de recibir ingresos", baja_ingreso: "Los ingresos bajan un…", sube_gasto: "Los gastos suben un…", sube_tasa: "Las tasas de interés suben (puntos)", gasto_imprevisto: "Un gasto imprevisto de… (meses de gastos fijos)" };
  const e = (id, tipo, valor, titulo) => ({ id, tipo, valor, titulo, activo: true });
  const ESTRES = [e("e1", "sin_ingreso", 0, "Si dejaras de recibir ingresos"), e("e2", "baja_ingreso", 20, "Si tus ingresos bajaran un 20 %"), e("e3", "sube_gasto", 10, "Si tus gastos subieran un 10 %"),
    e("e4", "sube_tasa", 5, "Si las tasas de interés subieran 5 puntos"), e("e5", "gasto_imprevisto", 1, "Si te llegara un gasto imprevisto de un mes de gastos fijos")];
  /** Escalones hacia la libertad financiera: cada uno aparece solo si el puntaje de salud financiera (0–100) está entre «desde» y «hasta».
   *  El tipo decide el cálculo (qué se mide, cuánto falta y en cuánto tiempo se llega); el valor es meses, porcentaje o pesos según el tipo. */
  const TIPOS_ESCALON = { sin_deficit: "Cubrir los gastos sin déficit", fondo: "Fondo de emergencia de… (meses)", ahorro: "Ahorro + inversión del… (%)", deudas_consumo: "Libre de deudas de consumo",
    deudas_todas: "Libre de todas las deudas", pasivo_vida: "Ingreso pasivo del… (% de tu costo de vida)", pasivo_monto: "Ingreso pasivo de… (pesos al mes)" };
  const g = (id, titulo, tipo, valor, desde, hasta) => ({ id, titulo, tipo, valor, desde, hasta, nota: "", activo: true });
  const ESCALONES = [
    g("g-deficit", "Cubre tus gastos sin déficit", "sin_deficit", 0, 0, 59), g("g-fondo1", "Colchón de 1 mes", "fondo", 1, 0, 59), g("g-aho5", "Aparta el 5 % de lo que entra", "ahorro", 5, 0, 49),
    g("g-aho10", "Aparta el 10 % de lo que entra", "ahorro", 10, 0, 69), g("g-fondo3", "Colchón de emergencia de 3 meses", "fondo", 3, 0, 79), g("g-consumo", "Libre de deudas de consumo", "deudas_consumo", 0, 0, 100),
    g("g-aho20", "Aparta el 20 % de lo que entra", "ahorro", 20, 30, 100), g("g-pasivo1", "Tu primer ingreso pasivo", "pasivo_vida", 2, 30, 100), g("g-fondo6", "Fondo de 6 meses", "fondo", 6, 50, 100),
    g("g-vida10", "10 % de tu vida", "pasivo_vida", 10, 40, 100), g("g-todas", "Libre de todas tus deudas", "deudas_todas", 0, 60, 100), g("g-vida25", "25 % de tu vida", "pasivo_vida", 25, 50, 100),
    g("g-aho30", "Aparta el 30 % de lo que entra", "ahorro", 30, 70, 100), g("g-vida50", "50 % de tu vida", "pasivo_vida", 50, 70, 100), g("g-vida75", "75 % de tu vida", "pasivo_vida", 75, 80, 100),
    g("g-libertad", "Libertad: 100 % de tu vida", "pasivo_vida", 100, 60, 100),
  ];
  const BASE = { estrategias: ESTRATEGIAS, compromisos: COMPROMISOS, estres: ESTRES, escalones: ESCALONES };

  /* ---------- Lo guardado por la moderación (tabla fin_contenido) ---------- */
  const CACHE = "suroute-fin-contenido";
  let guardado = (() => { try { return JSON.parse(localStorage.getItem(CACHE) || "{}") || {}; } catch { return {}; } })();
  const lista = k => Array.isArray(guardado[k]) && guardado[k].length ? guardado[k] : BASE[k];
  window.finContenido = { BASE, VARS, CUANDO, DIMS, TIPOS_ESTRES, TIPOS_ESCALON, lista, personalizado: k => Array.isArray(guardado[k]) && guardado[k].length > 0 };
  async function cargar() {
    try { const sb = Store?.nube?.sb; if (!sb) return; const { data, error } = await sb.from("fin_contenido").select("clave, valor"); if (error || !data) return;
      guardado = Object.fromEntries(data.map(x => [x.clave, x.valor])); try { localStorage.setItem(CACHE, JSON.stringify(guardado)); } catch { /* sin almacenamiento */ } } catch { /* sin conexión: queda lo que había */ }
  }
  window.finContenidoCargar = cargar;
  window.finContenidoGuardar = async (clave, valor) => {
    const sb = Store?.nube?.sb; if (!sb) throw new Error("Sin conexión con la nube");
    const { error } = valor == null ? await sb.from("fin_contenido").delete().eq("clave", clave) : await sb.from("fin_contenido").upsert({ clave, valor, actualizado: new Date().toISOString() });
    if (error) throw error;
    if (valor == null) delete guardado[clave]; else guardado[clave] = valor;
    try { localStorage.setItem(CACHE, JSON.stringify(guardado)); } catch { /* sin almacenamiento */ }
  };
  setTimeout(cargar, 2500);

  /* ---------- Aplicar a las cifras de una persona ---------- */
  const llenar = (t, c) => String(t || "").replace(/\{(\w+)\}/g, (m, v) => VARS[v] ? (() => { try { return VARS[v][1](c); } catch { return ""; } })() : m);
  const aplica = (x, c) => { if (x.activo === false) return false; const f = CUANDO[x.cuando]?.[1]; try { return f ? f(c) : false; } catch { return false; } };
  window.estrategiasFin = c => {
    const xs = lista("estrategias").filter(x => aplica(x, c)).map(x => ({ ...x, por: llenar(x.por, c), pasos: (x.pasos || []).map(p => llenar(p, c)), mide: llenar(x.mide, c) }))
      .sort((a, b) => (b.prio || 0) - (a.prio || 0));
    return [1, 3, 12].map(h => [h, xs.filter(x => Number(x.h) === h).slice(0, 3)]);
  };
  window.compromisosFin = c => lista("compromisos").filter(x => aplica(x, c)).sort((a, b) => (b.prio || 0) - (a.prio || 0)).slice(0, 5).map(x => ({ texto: llenar(x.texto, c), frec: x.frec, meta: llenar(x.meta, c) }));
  /** Cada escenario: [título, qué pasaría, estado ok | medio | bajo]. */
  window.estresFin = c => lista("estres").filter(x => x.activo !== false && (x.tipo !== "sube_tasa" || c.nDeudas > 0)).map(x => {
    const v = Number(x.valor) || 0, libre = f => f >= 0;
    if (x.tipo === "sin_ingreso") { const m = c.vidaM > 0 ? c.emergencia / c.vidaM : 0; return [x.titulo, `Con lo que tienes a la mano (${$(c.emergencia)}) cubrirías ${N1(m)} ${m === 1 ? "mes" : "meses"} de todos tus gastos.`, m >= 3 ? "ok" : m >= 1 ? "medio" : "bajo"]; }
    if (x.tipo === "baja_ingreso") { const f = (1 - v / 100) * c.ingM - c.vidaM - c.construyeM; return [x.titulo, libre(f) ? `Seguirías cubriendo todo y te quedarían ${$(f)} al mes.` : `Te faltarían ${$(-f)} al mes: tendrías que recortar ahorro o gastos.`, libre(f) ? "ok" : (1 - v / 100) * c.ingM - c.vidaM >= 0 ? "medio" : "bajo"]; }
    if (x.tipo === "sube_gasto") { const f = c.ingM - c.vidaM * (1 + v / 100) - c.construyeM; return [x.titulo, libre(f) ? `Lo absorberías: te quedarían ${$(f)} libres al mes.` : `Entrarías en déficit de ${$(-f)} al mes.`, libre(f) ? "ok" : "bajo"]; }
    if (x.tipo === "sube_tasa") { const m = c.deudaTotal * v / 100 / 12; return [x.titulo, `Tus intereses subirían cerca de ${$(m)} al mes (${P(m / (c.ingM || 1))} de tu ingreso).`, m / (c.ingM || 1) < 0.03 ? "ok" : "medio"]; }
    if (x.tipo === "gasto_imprevisto") { const g = c.fijosM * (v || 1); return [x.titulo, c.emergencia >= g ? `Lo pagarías con tu fondo (${$(g)}) sin endeudarte.` : `Te faltarían ${$(g - c.emergencia)}: tendrías que endeudarte.`, c.emergencia >= g ? "ok" : "bajo"]; }
    return [x.titulo, "", "medio"];
  });
})();
