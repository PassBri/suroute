# Plan de implementación — Ascenso Financiero

Reglas para todo el plan:
- No se quita ni se rompe nada de lo que ya existe; solo se mejora.
- Cada cambio es pequeño, va en la web, Android e iPhone a la vez, lleva su prueba y se compila antes de seguir.
- Toda fórmula nueva se escribe igual en los tres lenguajes y se prueba con los mismos números.

## Etapa 1. Estabilizar las cifras (sin funciones nuevas)

| Paso | Qué | Hallazgo | Estado |
|---|---|---|---|
| 1.1 | La tasa de las deudas se toma como **E.A.** y se convierte a mensual con `(1+EA)^(1/12)−1` en todos los motores: plan mes a mes, avance del crédito, cuotas restantes, diagnóstico y prueba de resistencia. La etiqueta pasa a decir «% E.A.». | H1 | Hecho |
| 1.2 | Patrimonio sin doble conteo: el saldo de un activo declarado de ahorro o inversión manda sobre el ahorro anotado. | H2 | Espera la decisión de Brian |
| 1.3 | El capital de las deudas no cuenta como gasto de consumo en la relación gasto/ingreso. | H3 | Pendiente |
| 1.4 | Categorías de ingreso «Desembolso de crédito» (no cuenta como ingreso) y «Extraordinario» (no se promedia como recurrente). | H4 | Pendiente |
| 1.5 | Aviso del peor mes cuando el promedio oculta un mes en rojo. | H5 | Pendiente |
| 1.6 | Indicador de calidad de los datos y diagnóstico «provisional» cuando faltan datos. | H6 | Pendiente |
| 1.7 | Explicar cómo se relacionan el ISF y la rúbrica de las 4 dimensiones. | H7 | Pendiente |
| 1.8 | Corregir el comentario del ISF en Android. Las fases de la mándala quedan **sin tocar** hasta que Brian lo decida: es otra parte de la app. | H8, H9 | H9 hecho |

## Etapa 2. Las tres herramientas prioritarias

1. **Detector de fugas.** ✅ Hecho en web, Android e iPhone (`69-fugas.js`, `Fugas.kt`, `Fugas.swift`). Encuentra recurrentes y suscripciones, gastos hormiga, compras repetidas, posibles duplicados, alzas anormales frente al promedio, comisiones e intereses. Para cada uno da el ahorro al mes y al año, la prioridad y la confianza del análisis. No marca como fuga la salud, la educación, la inversión ni el ahorro. Incluye un plan de 30 días.
2. **Comparador de deudas.** ✅ Hecho en web, Android e iPhone (`70-deudas-sim.js`, `SimDeudas.kt`, `SimDeudas.swift`). La compra de cartera y la refinanciación son el mismo simulador (unir una o varias deudas con otra tasa, plazo y costo). En las simulaciones el pago mensual no baja: lo que se libera pasa a las demás deudas. Muestra lado a lado avalancha, bola de nieve, híbrido, flujo y solo mínimos, con el costo total, la fecha de liberación, el ahorro y el flujo que se libera. Incluye simuladores de abono extra, compra de cartera y refinanciación.
3. **Plan de recuperación de 90 días.** ✅ Hecho en web, Android e iPhone (`71-plan90.js`, `Plan90.kt`, `Plan90.swift`). Al confirmar crea una meta del año en el eje Valor (sub-metas = pasos del campamento Valor si está libre, y plan de acción) y una meta por cada uno de los 3 meses. Tres etapas (estabilizar, fortalecer y crecer) armadas con los hallazgos anteriores. Cada acción lleva objetivo, indicador, fecha e impacto en pesos. Se pasa a la Brújula y a Mi ruta solo cuando la persona lo confirma.

## Etapa 3. Crecer

Mapa de afluentes (con el índice de concentración de ingresos), sistema de reservas por escalones con sus escenarios, explorador de oportunidades, ascenso profesional, proyección patrimonial y libertad financiera.

## Etapa 4. Integración e inteligencia

Coach financiero que solo interpreta las cifras calculadas por el motor, panel ordenado por las 5 preguntas, mejoras del informe PDF (resumen ejecutivo y calidad de datos) y permisos por plan centralizados, todavía sin activar.

## Entregables pendientes

Con cada etapa se irán sumando: `FORMULAS_E_INDICADORES.md`, `MODELO_DE_DATOS.md`, `PLAN_DE_PRUEBAS.md`, `SEGURIDAD_Y_PRIVACIDAD.md`, `CHANGELOG.md` y `ESTADO_IMPLEMENTACION.md`.

## Agregado el 10 de diciembre de 2026 (a partir de los videos que compartió Brian)

- **Las siete fases a la vista en cada herramienta.** ✅ Una cinta arriba de Salud (Orientación), Fugas y Metas (Preparación), Lista de espera (Travesía), Deudas y Plan de 90 días (Ascenso). Muestra la fase de la persona y la de la herramienta, y abre «Tu expedición financiera». Archivos: `72-cinta-fases.js`, `CintaFases` en `FasesFinUi.kt` y `CintaFasesVista` en `FasesFinVista.swift`.
- **Presupuesto base cero (método de los sobres).** ✅ En la montaña del mes se ve lo que queda por asignar, que debe llegar a $0. Lo que entra es la meta de ingresos o lo que ya entró; lo asignado son los topes y las metas. Los bolsillos con tope ya funcionaban como sobres.
- **Lista de espera (regla de oro contra las compras emocionales).** ✅ Se elige una espera de 24 h, 48 h o 7 días. Si después la persona dice «Lo compro», se anota como gasto de hoy; si dice «Ya no lo quiero», cuenta como dinero que no se fue. Se guarda en `fin#espera` (`73-espera.js`, `Espera.kt` y `Espera.swift`).
- **Alerta de estilo de vida.** ✅ Es un hallazgo del detector de fugas: aparece cuando el gasto del último mes completo creció un 15 % o más y al menos 10 puntos más que el ingreso.
