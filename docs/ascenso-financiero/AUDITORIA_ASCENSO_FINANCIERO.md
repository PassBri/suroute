# Auditoría de Ascenso Financiero — SuRoute

Fecha: 8 de diciembre de 2026 · Alcance: web (`web/`), Android (`app/`) e iPhone (`ios/`) · Estado: **solo lectura, sin cambios en el código**.

## 1. Cómo está construido hoy

| Pieza | Web | Android | iPhone |
|---|---|---|---|
| Registro (libro de cuentas, bolsos y mochilas) | `18-ascenso.js` | `ui/finanzas/RegistroCuentas.kt`, `domain/model/Cuentas.kt` | `RegistroFinVista.swift` |
| Salud financiera e ISF | `19-cuentas-mas.js` | `domain/model/SaludFinanciera.kt` (objeto `Salud`) | `Datos/DiagnosticoFin.swift`, `SaludFinVista.swift` |
| Deudas (métodos y plan mes a mes) | `19-cuentas-mas.js` | `SaludFinanciera.kt` (objeto `Deudas`) | `DeudaPlanVista.swift` |
| Plan de pagos de un crédito | `65-deudas-plan.js` | `ui/finanzas/DeudaPlan.kt` | `DeudaPlanVista.swift` |
| Diagnóstico por rúbrica (4 dimensiones) | `59-diagnostico.js` | `domain/model/DiagnosticoFin.kt` | `Datos/DiagnosticoFin.swift` |
| Estrategias, compromisos y prueba de resistencia | `60-estrategias.js`, `61-editor-fin.js` | `DiagnosticoFin.kt`, `DiagnosticoUi.kt` | `DiagnosticoVista.swift` |
| Metas de ahorro y fondo de emergencia | `19-cuentas-mas.js` | `ui/finanzas/MetasFinScreen.kt` | `FinanzasMasVista.swift` |
| Topes del mes y ajustes de gasto | `46-barra-finanzas.js` | `TopesMes.kt`, `AjustarGastos.kt` | `TopesMesVista.swift`, `AjustarGastosVista.swift` |
| Mi negocio | `58-negocio.js` | `NegocioUi.kt`, `domain/model/Negocio.kt` | `NegocioVista.swift` |
| Informe PDF | `19-cuentas-mas.js` | `InformeFinanciero.kt` | `Datos/InformeFin.swift` |
| Planes y precios | `14-plan.js`, `14b-precios.js` | `ui/plan/*`, `assets/planes/precios.json` | `CuentaVista.swift` |

**Datos.** Todo vive en respuestas del cuaderno `finanzas`: los movimientos por día, `fin#deudas`, `fin#activos`, metas, topes, etc. Se sincronizan con Supabase y cada cuenta solo ve las suyas.

**Arquitectura.** Los tres clientes reimplementan las mismas fórmulas, cada uno en su lenguaje: JS, Kotlin y Swift. No hay un motor compartido; la paridad se mantiene a mano.

**Pruebas.** Android tiene pruebas unitarias de dominio: `SaludFinancieraTest`, `PlanPagosTest`, `DiagnosticoTest`, `CuentasTest`, `FinanzasTest` y `AscensoTest`. La web y el iPhone no tienen pruebas automáticas de las fórmulas.

**Planes y acceso.** Los precios coinciden con los del encargo: Cima y Ascenso cuestan $19.900 al mes o $149.000 al año, Expedición $29.900 o $219.000 y el Diagnóstico $49.900. Hoy no hay restricciones de acceso por plan en el código, así que el acceso sigue abierto, como pide el encargo.

## 2. Hallazgos que afectan cifras (prioridad alta)

| # | Hallazgo | Dónde | Efecto |
|---|---|---|---|
| H1 | **La tasa se toma como nominal.** A la persona se le pide «Interés anual %», que en Colombia es efectivo anual (E.A.). El motor la divide entre 12 (`tasa/100/12`). El plan de pagos de `65-deudas-plan.js` sí la convierte bien: `(1+EA)^(1/12)−1`. | `19-cuentas-mas.js:103,119,1014`, `59-diagnostico.js:191-194`, `60-estrategias.js:204`; Android `SaludFinanciera.kt:51,57,63,101`, `DiagnosticoFin.kt:203,265`; iPhone, igual | Con 28 % E.A., el interés mensual sale 2,33 % en lugar de 2,08 %. Los intereses quedan **≈12 % sobrestimados**, y también las fechas de liquidación, el orden de la avalancha y la prueba de «suben las tasas». Además, los dos motores de la app no coinciden entre sí. |
| H2 | **El patrimonio puede contar dos veces el ahorro.** Activos = activos declarados + todo el ahorro e inversión anotados en el libro (`construido`). Si la persona declara su cuenta de ahorros o su CDT y además anota sus aportes, el dinero cuenta dos veces. Tampoco se restan los retiros de ahorro. | `19-cuentas-mas.js:190`; `SaludFinanciera.kt:207` | Infla el patrimonio neto, el endeudamiento, el «patrimonio ÷ ingresos» y el ISF. |
| H3 | **Los pagos de deuda se cuentan como gasto de consumo.** La categoría «Deudas» entra completa en el gasto, capital incluido, aunque el movimiento ya guarda qué parte fue a capital (`cap`). | `18-ascenso.js` (`gas:deudas`), relación gasto/ingreso | Sube la relación gasto/ingreso y baja el ISF de quien está pagando capital, es decir, construyendo patrimonio. |
| H4 | **No hay forma de anotar el desembolso de un crédito** sin que cuente como ingreso: solo existe «Otro ingreso». Tampoco se marca un ingreso extraordinario (prima, venta de un bien) frente a uno recurrente. | Categorías de ingreso en `18-ascenso.js:18` y su copia en las apps | Un préstamo recibido mejora el flujo y el ISF de ese periodo. Los ingresos puntuales se promedian como si fueran recurrentes. |
| H5 | **Los promedios ocultan los meses malos.** El ISF y los indicadores usan el promedio mensual del periodo. Un mes en rojo no se ve si los otros compensan. | `Salud.de` / `salud()` | Se puede dar un diagnóstico «Estable» a alguien con problemas de liquidez en meses concretos. |
| H6 | **No hay indicador de calidad ni de completitud de los datos.** El ISF sale con un número exacto aunque falten meses, haya gastos sin categoría, no haya activos declarados o una deuda no tenga tasa. | Todo el módulo | Da una precisión que no existe. Falta un diagnóstico «provisional». |
| H7 | **Dos escalas conviven.** El ISF (fórmula con pesos, de 0 a 100) y la rúbrica de las 4 dimensiones del diagnóstico usan los mismos nombres de nivel (Sólida, Estable, Frágil, Vulnerable), pero salen de cálculos distintos y su relación no está documentada. | `19-cuentas-mas.js:234` / `59-diagnostico.js:21` | Una persona puede ver «Estable» en un lugar y «Frágil» en otro sin saber por qué. |
| H8 | **Las fases del método no coinciden en todo el código.** `01-base.js` tiene las 7 fases oficiales. `11-mandala.js` usa 8 («Cima» y «Legado», sin «Culminación»). | `web/js/11-mandala.js:16` | Contradice el modelo oficial de 7 fases. |
| H9 | Hay un comentario desactualizado: en Android, `Salud` documenta la escala 80/50/20 (Excelente, Buena…), pero el código y los textos usan 80/60/40 (Sólida, Estable…). | `SaludFinanciera.kt` | No cambia las cifras, pero confunde a quien mantenga el código. |

Ya estaban corregidos y se conservan: la frase «sale más de lo que entra» solo aparece con flujo negativo; el fondo de emergencia real, el efectivo disponible y lo comprometido están separados; y la fórmula del ISF con sus pesos se publica en el informe.

## 3. Estado de lo que pide el encargo

Leyenda: ✅ implementada correctamente · 🟡 parcial · 🔴 con errores · ⚪ no implementada · 🔧 requiere optimización.

| Módulo | Estado | Qué hay hoy | Qué falta |
|---|---|---|---|
| 5.1 Mapa de afluentes | ⚪ | Ingresos activos y pasivos por categoría; la relación «pasivos ÷ ingresos». | Fuentes como entidad propia; dependencia de cada fuente; índice de concentración (HHI); variabilidad; fuentes potenciales frente a confirmadas; estrategia a 12 meses. |
| 5.2 Motor de deudas | 🔴🟡 | Avalancha, bola de nieve, flujo, híbrido, mi orden y solo mínimos; abono extra; plan mes a mes; tabla de amortización del crédito con seguro; cuotas pagadas y faltantes. | Corregir la tasa (H1); simulador de consolidación, compra de cartera y refinanciación; comparación lado a lado con el costo total y el ahorro; tasa nominal o E.A. según el producto. |
| 5.3 Detector de fugas | ⚪ | Categorías «Gastos hormiga» y «Suscripciones», topes del mes, mochila amarilla. | Motor que encuentre recurrentes, repetidos, duplicados, alzas anormales, comisiones e intereses; ahorro estimado al mes y al año; plan de 30 días. |
| 5.4 Ascenso profesional | ⚪ | Algunas estrategias generales de ingresos. | Perfil, brechas, plan de 90 días por tipo de trabajador, respetando las escalas legales (por ejemplo, docentes del Estado). |
| 5.5 Reservas y ahorro | 🟡 | Metas de ahorro (con tipo «fondo de emergencia»); fondo real, efectivo y comprometido separados; indicador de meses de fondo. | Escalones (inicial, 3 y 6 meses, gastos anuales previsibles); escenarios conservador, moderado y acelerado; cesantías como activo aparte; aporte diario, semanal, quincenal o mensual. |
| 5.6 Explorador de oportunidades | ⚪ | «Mi negocio» registra un negocio que ya existe. | Matriz de varios criterios con pesos ajustables; comparar hasta 10 ideas; plan de validación de 30 días. |
| 6.1 Decisión de compra | ⚪ | — | — |
| 6.2 Simulador de créditos | 🟡 | Plan de pagos de un crédito con E.A. y seguro. | Comparar varias ofertas con su costo total. |
| 6.3 Proyección patrimonial | ⚪ | — | — |
| 6.4 Jubilación | ⚪ | Menciones en textos. | — |
| 6.5 Prueba de resistencia | ✅🔧 | 5 escenarios editables (sin ingresos, bajan los ingresos, suben los gastos, suben las tasas, gasto imprevisto). | El de «suben las tasas» hereda el error H1; falta «pierdo una fuente de ingreso». |
| 6.6 Libertad financiera | 🟡 | Índice «ingresos pasivos ÷ gastos». | Patrimonio productivo necesario, horizontes, niveles parcial, independencia y sostenibilidad. |
| 6.7 Calendario financiero | 🟡 | Días de corte y de pago de cada deuda, ingresos fijos, avisos de trámites. | Una vista única de vencimientos, cuotas y aportes. |
| 6.8 Hábitos financieros | 🟡 | `HabitosFin.kt` y los compromisos del diagnóstico. | — |
| 7 Plan de 90 días | 🟡 | Estrategias con compromisos de 30 y 90 días, escalones de la rúbrica y plan de acción. | Las tres etapas (estabilizar, fortalecer, crecer) con objetivo, indicador, fecha, impacto en pesos y evidencia; vínculo con Mi ruta y la Brújula con confirmación. |
| 8 ISF | ✅🔧 | Fórmula publicada (11 partes con peso), 4 niveles, 4 dimensiones en la rúbrica. | H5, H6 y H7; documentar fuentes y umbrales; aclarar que no está validado científicamente. |
| 9 Correcciones obligatorias | — | Las numeradas 1 y 2 ya están corregidas. | Las 3, 4, 7, 10, 12, 13 y 15 quedan abiertas (H2 a H6). |
| 10 Asistente financiero | 🟡 | Coach de IA general en la app. | Contexto financiero calculado por el motor, sin que la IA haga cuentas. |
| 11 Brújula y Mi ruta | 🟡 | Las metas financieras existen aparte. | Crear la meta o la jornada en la Brújula a partir del diagnóstico, siempre con confirmación. |
| 13 Panel principal | 🟡 | Panel de Ascenso con ISF, patrimonio y mochilas. | Ordenarlo por las 5 preguntas. |
| 14 Informes PDF | ✅🔧 | Informe editorial con ISF, fórmula, deudas, rúbrica y estrategias. | Resumen ejecutivo de una página, calidad de datos, comparación de periodos, informes por módulo. |
| 15 Permisos por plan | ⚪ | Acceso abierto, sin control central. | Un solo mapa de qué incluye cada plan, todavía sin activar. |
| 16 Seguridad | 🟡 | RLS por cuenta en Supabase, solo la llave anónima en el cliente, eliminación de cuenta, aviso de privacidad. | Registro de auditoría; exportación de datos financieros; revisar qué se envía al proveedor de IA. |

## 4. Riesgos de cambiar

- **Cambiar fórmulas cambia los números que la gente ya vio.** Corregir H1 y H2 moverá el ISF y las fechas de liquidación. Hace falta avisarlo («Ajustamos el cálculo de intereses…») y comparar el antes y el después.
- **Paridad en tres lenguajes.** Cada fórmula vive tres veces. Toda corrección debe llevar la misma prueba con los mismos números en Kotlin y, ojalá, también en JS y Swift.
- **Tamaño.** El encargo completo equivale a varios meses de trabajo. Hacerlo de una vez rompería la regla de «cambios pequeños, verificables y reversibles».

## 5. Lo que necesito que Brian decida

1. **La tasa (H1).** ¿El dato que escribe la persona es siempre E.A.? Recomiendo que sí, que por defecto sea E.A. y que se muestre «% E.A.». Como opción, «mensual vencida» para créditos que la informan así.
2. **El patrimonio (H2).** ¿Los activos declarados reemplazan al ahorro anotado o se suman? Recomiendo que, cuando existe un activo declarado de ahorro o inversión, mande su saldo y el «construido» solo cuente lo no declarado. En la pantalla se vería «tu cuenta dice X».
3. **El alcance de la primera entrega.** Recomiendo la Etapa 1 (correcciones H1 a H9) y, después, el detector de fugas y el comparador de deudas. Ver `PLAN_IMPLEMENTACION.md`.
