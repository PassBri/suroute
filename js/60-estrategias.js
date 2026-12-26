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
  const DIMS = { gastar: "Gastar con equilibrio", ahorrar: "Ahorrar y protegerte", deber: "Deber con inteligencia", crecer: "Planear y crecer", dar: "Dar con propósito" };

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
      ["Programa una transferencia automática el mismo día que te pagan: empieza con {aporte_inicial}.", "Llévala a una cuenta separada, sin tarjeta, para que no sea fácil gastarla.", "Vive con lo que queda; ajusta la mochila amarilla, no tu ahorro.", "Cada mes sube esa transferencia un 1 % de tu ingreso: llegas al 20 % ({roja_ideal} al mes) en {meses_al_20} meses.", "Cada vez que recibas un aumento, la mitad va a ahorro e inversión."], "Ahorro + inversión: primero 10 %, luego 20 % de tus ingresos."),
    s("fondo", "ahorrar", 3, 88, "fondo_bajo", "Fondo de emergencia por escalones", "CFPB · estrategias para el ahorro de emergencia", "Tu fondo cubre {fondo_meses} meses de gastos fijos; para llegar a 3 te faltan {falta_3meses}.",
      ["Escalón 1: un mes de gastos fijos ({gasto_fijo_mes}). Escalón 2: tres meses ({fondo_3}). Escalón 3: seis meses ({fondo_6}).", "Guárdalo en una cuenta de ahorro aparte, que puedas sacar en un día pero no con la tarjeta del diario.", "Úsalo solo para emergencias reales: salud, pérdida de ingreso, daños urgentes. Si lo usas, repónlo primero.", "Lleva ahí primas, bonificaciones y devoluciones de impuestos."], "Fondo de emergencia de 3 meses o más."),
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
  /** Escalones: cada uno es un criterio de la rúbrica. «dim» es la dimensión y «nivel» el nivel al que lleva (2 Frágil, 1 Estable, 0 Sólida);
   *  «libertad» son los campamentos finales. Se muestran los de los niveles que le faltan a cada dimensión, empezando por la más débil.
   *  El tipo decide la cifra que se mide (los mismos cortes con que el diagnóstico ubica cada dimensión en la rúbrica). */
  const TIPOS_ESCALON = { sin_deficit: "Que no salga más de lo que entra", gasto_max: "Gastos ÷ ingreso hasta… (%)", flujo_min: "Lo que queda libre, desde… (%)", mochilas: "Las tres mochilas en su ideal (50/30/20)",
    ahorro_o_fondo: "Empezar a ahorrar o tener un mes de fondo", ahorro: "Ahorro + inversión desde… (%)", fondo: "Fondo de emergencia de… (meses)",
    cuotas_max: "Cuotas ÷ ingreso hasta… (%)", endeuda_max: "Lo que debes ÷ lo que tienes, hasta… (%)", deudas_consumo: "Sin deudas de consumo", deudas_todas: "Sin ninguna deuda",
    neto_pos: "Patrimonio neto por encima de cero", patrimonio_anios: "Patrimonio de… años de ingresos", pasivo_o_metas: "Un ingreso pasivo o la mitad de las metas al día",
    pasivos_pct: "Ingresos pasivos ÷ ingresos desde… (%)", pasivo_vida: "Ingreso pasivo del… (% de tu costo de vida)", pasivo_monto: "Ingreso pasivo de… (pesos al mes)" };
  const g = (id, dim, nivel, tipo, valor, titulo) => ({ id, dim, nivel, tipo, valor, titulo, nota: "", activo: true });
  const ESCALONES = [
    g("e-g2", "gastar", 2, "sin_deficit", 0, "Que no salga más de lo que entra"),
    g("e-g1a", "gastar", 1, "gasto_max", 85, "Gasta hasta el 85 % de lo que entra"), g("e-g1b", "gastar", 1, "flujo_min", 5, "Que te quede libre al menos el 5 %"),
    g("e-g0a", "gastar", 0, "gasto_max", 70, "Gasta hasta el 70 % de lo que entra"), g("e-g0b", "gastar", 0, "flujo_min", 10, "Que te quede libre el 10 % o más"), g("e-g0c", "gastar", 0, "mochilas", 0, "Tus tres mochilas en su ideal (50/30/20)"),
    g("e-a2", "ahorrar", 2, "ahorro_o_fondo", 0, "Empieza a apartar algo cada mes"),
    g("e-a1a", "ahorrar", 1, "ahorro", 10, "Aparta el 10 % de lo que entra"), g("e-a1b", "ahorrar", 1, "fondo", 1, "Colchón de 1 mes"),
    g("e-a0a", "ahorrar", 0, "ahorro", 20, "Aparta el 20 % de lo que entra"), g("e-a0b", "ahorrar", 0, "fondo", 3, "Fondo de emergencia de 3 meses"),
    g("e-d2a", "deber", 2, "cuotas_max", 40, "Cuotas hasta el 40 % de tu ingreso"), g("e-d2b", "deber", 2, "endeuda_max", 100, "Que debas menos de lo que tienes"),
    g("e-d1a", "deber", 1, "cuotas_max", 30, "Cuotas hasta el 30 % de tu ingreso"), g("e-d1b", "deber", 1, "endeuda_max", 50, "Que debas hasta la mitad de lo que tienes"),
    g("e-d0a", "deber", 0, "deudas_consumo", 0, "Libre de deudas de consumo"), g("e-d0b", "deber", 0, "endeuda_max", 30, "Que debas hasta el 30 % de lo que tienes"),
    g("e-c2", "crecer", 2, "neto_pos", 0, "Patrimonio por encima de cero"),
    g("e-c1a", "crecer", 1, "patrimonio_anios", 0.5, "Patrimonio de medio año de ingresos"), g("e-c1b", "crecer", 1, "pasivo_o_metas", 0, "Un primer ingreso pasivo o tus metas al día"),
    g("e-c0a", "crecer", 0, "patrimonio_anios", 1, "Patrimonio de un año de ingresos"), g("e-c0b", "crecer", 0, "pasivos_pct", 10, "Que el 10 % de tus ingresos llegue sin tu tiempo"),
    g("e-l1", "libertad", 0, "pasivos_pct", 20, "Dinero que trabaja: el 20 % de tus ingresos sin tu tiempo"), g("e-l2", "libertad", 0, "pasivo_vida", 100, "Cumbre: tus rentas pagan tu vida"),
  ];
  /** Cada estrategia apunta a los niveles de su dimensión en la rúbrica donde sirve (3 Vulnerable … 0 Sólida) y trae su compromiso. */
  const NIV = { deficit: [3], "base-cero": [2, 3], kakebo: [1, 2], amarilla: [1, 2, 3], hormiga: [1, 2, 3], fijos: [1, 2, 3], horas: [1, 2], consciente: [0], pagate: [1, 2, 3], fondo: [1, 2, 3],
    previsibles: [1, 2], "52semanas": [2, 3], excedente: [0, 1, 2, 3], "metodo-deuda": [1, 2, 3], congela: [2, 3], renegocia: [1, 2, 3], capital: [1, 2], "cuota-liberada": [0, 1, 2, 3],
    smart: [1, 2, 3], pasivo: [1, 2], invierte: [0, 1], fuentes: [1, 2, 3], seguros: [0, 1, 2, 3], revision: [0, 1, 2, 3] };
  const COMP_DE = { deficit: "c-deficit", congela: "c-deudas-nuevas", fondo: "c-fondo", "metodo-deuda": "c-abono", pagate: "c-pagate", amarilla: "c-amarilla", renegocia: "c-banco",
    "base-cero": "c-registro", smart: "c-metas", hormiga: "c-hormiga", pasivo: "c-aprender", revision: "c-revision" };
  ESTRATEGIAS.forEach(x => { x.niveles = NIV[x.id] || [1, 2, 3]; const k2 = COMPROMISOS.find(y => y.id === COMP_DE[x.id]); x.compromiso = k2 ? { texto: k2.texto, frec: k2.frec, meta: k2.meta } : null; });
  const BASE = { estrategias: ESTRATEGIAS, estres: ESTRES, escalones: ESCALONES };

  /* ---------- Lo guardado por la moderación (tabla fin_contenido) ---------- */
  const CACHE = "suroute-fin-contenido";
  let guardado = (() => { try { return JSON.parse(localStorage.getItem(CACHE) || "{}") || {}; } catch { return {}; } })();
  const lista = k => Array.isArray(guardado[k]) && guardado[k].length ? guardado[k] : BASE[k];
  window.finContenido = { BASE, VARS, CUANDO, DIMS, TIPOS_ESTRES, TIPOS_ESCALON, NIVEL_TXT: ["Sólida", "Estable", "Frágil", "Vulnerable"], lista, personalizado: k => Array.isArray(guardado[k]) && guardado[k].length > 0 };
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
  const NIVEL_TXT = ["Sólida", "Estable", "Frágil", "Vulnerable"];
  /** Si la estrategia sirve para el nivel en que está su dimensión (y su condición extra se cumple). */
  const sirve = (x, c) => aplica(x, c) && (!Array.isArray(x.niveles) || !x.niveles.length || x.niveles.map(Number).includes(c.niv?.[x.dim]));
  /** Primero la dimensión más débil de la rúbrica (nivel más bajo y menor puntaje), luego la prioridad. */
  const orden = c => (a, b) => (c.niv?.[b.dim] ?? 0) - (c.niv?.[a.dim] ?? 0) || (c.pdim?.[a.dim] ?? 0) - (c.pdim?.[b.dim] ?? 0) || (b.prio || 0) - (a.prio || 0);
  const elegidas = c => lista("estrategias").filter(x => sirve(x, c)).sort(orden(c));
  window.estrategiasFin = c => {
    const xs = elegidas(c).map(x => { const n = c.niv?.[x.dim]; return { ...x, por: llenar(x.por, c), pasos: (x.pasos || []).map(p => llenar(p, c)), mide: llenar(x.mide, c), compromiso: x.compromiso?.texto ? { ...x.compromiso, texto: llenar(x.compromiso.texto, c), meta: llenar(x.compromiso.meta, c) } : null,
      rub: n == null ? "" : n === 0 ? `${DIMS[x.dim]} · para mantenerte en Sólida` : `${DIMS[x.dim]} · de ${NIVEL_TXT[n]} a ${NIVEL_TXT[n - 1]}` }; });
    return [1, 3, 12].map(h => [h, xs.filter(x => Number(x.h) === h).slice(0, 3)]);
  };
  /** Los compromisos salen de las estrategias elegidas (cada una trae el suyo), en el mismo orden de la rúbrica. */
  window.compromisosFin = c => {
    const visibles = new Set(window.estrategiasFin(c).flatMap(([, xs]) => xs.map(x => x.id)));
    const xs = elegidas(c).filter(x => visibles.has(x.id) && x.compromiso?.texto);
    const rev = lista("estrategias").find(x => x.id === "revision" && x.compromiso?.texto && aplica(x, c));
    const out = xs.slice(0, 5); if (rev && !out.includes(rev)) out.push(rev);
    return out.map(x => ({ texto: llenar(x.compromiso.texto, c), frec: x.compromiso.frec, meta: llenar(x.compromiso.meta, c) }));
  };
  /** Cada escenario: [título, qué pasaría, estado ok | medio | bajo]. */
  window.estresFin = c => lista("estres").filter(x => x.activo !== false && (x.tipo !== "sube_tasa" || c.nDeudas > 0)).map(x => {
    const v = Number(x.valor) || 0, libre = f => f >= 0;
    if (x.tipo === "sin_ingreso") { const m = c.vidaM > 0 ? c.emergencia / c.vidaM : 0; const mc = c.vidaM > 0 ? (c.emergencia + (c.caja || 0)) / c.vidaM : 0; return [x.titulo, `Con lo que tienes a la mano (${$(c.emergencia)}) cubrirías ${N1(m)} ${m === 1 ? "mes" : "meses"} de todos tus gastos.${c.caja > 0 ? ` Sumando el dinero sin destino de tus cuentas (${$(c.caja)}), llegarías a ${N1(mc)} meses.` : ""}`, m >= 3 ? "ok" : m >= 1 ? "medio" : "bajo"]; }
    if (x.tipo === "baja_ingreso") { const f = (1 - v / 100) * c.ingM - c.vidaM - c.construyeM; return [x.titulo, libre(f) ? `Seguirías cubriendo todo y te quedarían ${$(f)} al mes.` : `Te faltarían ${$(-f)} al mes: tendrías que recortar ahorro o gastos.`, libre(f) ? "ok" : (1 - v / 100) * c.ingM - c.vidaM >= 0 ? "medio" : "bajo"]; }
    if (x.tipo === "sube_gasto") { const f = c.ingM - c.vidaM * (1 + v / 100) - c.construyeM; return [x.titulo, libre(f) ? `Lo absorberías: te quedarían ${$(f)} libres al mes.` : `Entrarías en déficit de ${$(-f)} al mes.`, libre(f) ? "ok" : "bajo"]; }
    if (x.tipo === "sube_tasa") { const m = c.deudaTotal * v / 100 / 12; return [x.titulo, `Tus intereses subirían cerca de ${$(m)} al mes (${P(m / (c.ingM || 1))} de tu ingreso).`, m / (c.ingM || 1) < 0.03 ? "ok" : "medio"]; }
    if (x.tipo === "gasto_imprevisto") { const g = c.fijosM * (v || 1); return [x.titulo, c.emergencia >= g ? `Lo pagarías con tu fondo (${$(g)}) sin endeudarte.` : `Te faltarían ${$(g - c.emergencia)}: tendrías que endeudarte.`, c.emergencia >= g ? "ok" : "bajo"]; }
    return [x.titulo, "", "medio"];
  });
})();
