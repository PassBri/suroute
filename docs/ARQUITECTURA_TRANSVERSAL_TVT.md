# Arquitectura transversal de la Teoría del Viaje Transformativo (TVT) en SuRoute

> Una teoría, siete fases, seis ejes, ocho campamentos, una brújula, una ruta y una jornada a la vez.

Este documento explica cómo se integran las siete fases oficiales del Viaje Transformativo en toda SuRoute. No son un módulo aparte: son el ciclo transversal que recorre la Brújula, Mi ruta, Mi día y Ascenso financiero. El documento sigue la propuesta *SuRoute: Arquitectura integral del Viaje Transformativo (2027)* y describe lo que ya está construido en web, Android e iPhone.

## 1. Conceptos que no se mezclan

| Elemento | Pregunta | Dónde vive |
|---|---|---|
| Propósito | ¿Para qué vivo? | Brújula general (propósitos) |
| Cumbre | ¿Qué quiero conquistar? | Centro de la Brújula (general o del año) |
| Ejes (6) | ¿Qué debo desarrollar en mí? | Voluntad, Maestría, Voz, Valor, Evolución, Trascendencia |
| Campamentos (8) | ¿En qué ámbitos debo trabajar? | Los 6 ejes, más Confluencia y Campamento Base (que no son ejes) |
| Brújula 1·9·81 | ¿Hacia dónde voy? | 1 cumbre, 8 campamentos, 64 pasos y 81 casillas visibles |
| Mi ruta | ¿Cómo voy a llegar? | Metas del año (proyectos), metas del mes y planes de acción |
| Mi día | ¿Qué debo hacer hoy? | Intención, las 3 cumbres de hoy, actividades, hábitos y cierre |
| Fases (7) | ¿En qué momento del viaje estoy? | El motor transversal de fases |
| Evidencias | ¿Cómo demuestro mi avance? | Pasos ganados, fotos del Kit de Evidencias, movimientos financieros |
| Contemplación | ¿En quién me estoy convirtiendo? | Aprendizajes de cada ámbito |

Tres indicadores se mantienen separados y nunca se sustituyen entre sí:

1. **Estado de ejecución de una tarea:** hecha o no hecha.
2. **Porcentaje de progreso de una meta:** cuantitativo, como el que ya calculan la cascada y la Brújula.
3. **Fase metodológica:** cualitativa. Se determina por evidencias y la persona la confirma.

Completar una tarea **no** equivale automáticamente a conquistar una meta.

## 2. Las siete fases en cada nivel

| Fase | Brújula (estratégico) | Mi ruta (táctico) | Mi día (operativo) | Ascenso financiero |
|---|---|---|---|---|
| 1. Orientación | Definir la cumbre y el propósito | Identificar el destino y las prioridades | Intención del día | Diagnóstico (ISF) |
| 2. Preparación | Evaluar ejes, recursos y capacidades | Organizar recursos, sistemas y métodos | Las 3 cumbres de hoy | Presupuesto base cero, topes, cuentas fijas, metas, detector de fugas |
| 3. Travesía | Definir campamentos y pasos | Construir el plan de acción y comenzar | Iniciar las actividades | Anotar cada día y lista de espera |
| 4. Ascenso | Medir el avance hacia la cumbre | Ejecutar y superar obstáculos | Cumplir tareas, hábitos y compromisos | Salir de deudas, plan de 90 días y patrimonio |
| 5. Culminación | Conquistar pasos, campamentos y cumbre | Verificar resultados y cerrar el proyecto | Reconocer las conquistas del día | Metas logradas e hitos |
| 6. Contemplación | Evaluar la transformación personal | Analizar resultados y aprendizajes | Reflexionar sobre la jornada | Gráfica del ascenso, informe y lo aprendido |
| 7. Descenso | Integrar logros y preparar un nuevo ciclo | Consolidar resultados y ajustar sistemas | Cerrar y preparar el día siguiente | Cerrar el ciclo y planear el siguiente |

Además, los 8 pasos de cada campamento ya recorren las 7 fases (`Mandala.FASES`): el octavo cierra el Descenso con el legado. La estructura 1·9·81 no cambia.

## 3. El motor transversal de fases

**Archivos:**
- web: `web/js/74-tvt.js` (objeto `TVT`);
- Android: `domain/model/Tvt.kt`;
- iPhone: `Datos/Tvt.swift`.

Ascenso financiero conserva su propio registro de ciclos (`fin#fases`, en `68-fases-fin.js`, `FasesFin.kt` y `FasesFinVista.swift`), pero usa las mismas siete fases y los mismos colores.

### 3.1 Ámbitos

Cada ámbito avanza por su cuenta. Nada obliga a todos los campamentos o proyectos a estar en la misma fase: se puede estar culminando un libro mientras se prepara un emprendimiento.

| Ámbito | Clave | Qué es |
|---|---|---|
| Expedición | `anio:<año>` o `anio:general` | La Brújula del año (o la general) completa |
| Campamento | `camp:<año\|general>:<COD>` | Un campamento de esa Brújula (COD = CON, TRA, VAL, EVO, VOZ, CAM, VOL, MAE) |
| Proyecto | `meta:<id>` | Una meta del año en Mi ruta |
| Jornada | — | Un día en Mi día; no guarda nada porque sale de lo que ya se escribe |

### 3.2 Datos guardados

Cada ámbito se guarda en la respuesta `tvt#<ámbito>`, en el libro `metas`, que viaja entre web y apps:

```json
{ "f": 3,                       // fase confirmada por la persona (0–6); sin ella manda la sugerida
  "h": [{ "f": 2, "d": "2026-12-01" }, { "f": 3, "d": "2026-12-11" }],   // historial con fecha de entrada
  "a": "aprendizajes (Contemplación)", "mt": "mantenimiento (Descenso)",
  "o": "obstáculos", "x": "próxima acción" }   // o y x solo en expedición y campamento
```

En las metas del año, el obstáculo y la próxima acción ya existen en la meta (`obstaculo` y `proximaAccion`), así que no se duplican.

### 3.3 Criterios de transición

Una fase se cumple con evidencia, nunca solo con un porcentaje. La **fase sugerida** es la primera cuya evidencia falta. La persona puede:

- confirmarla;
- elegir otra, incluida una anterior (el viaje no es estrictamente lineal);
- volver a la sugerida.

| Fase | Proyecto (meta del año) | Campamento | Expedición del año | Jornada |
|---|---|---|---|---|
| Orientación | Meta escrita | Campamento con nombre | Cumbre escrita | Intención escrita |
| Preparación | Indicador, sub-metas, evidencia u obstáculo | 1 o más pasos escritos | 6 o más campamentos con nombre | Una de las 3 cumbres de hoy escrita |
| Travesía | Plan de acción o próxima acción, y recorrido iniciado (estado, meta del mes o paso hecho) | 4 o más pasos escritos y camino iniciado | 16 o más pasos escritos | Actividades, hábitos o cumbres en marcha |
| Ascenso | Avance mayor que 0 o un paso del plan hecho | 1 o más pasos ganados | 1 o más pasos ganados | Algo cumplido |
| Culminación | Estado «Cumplida» o 100 % | 8 de 8 pasos (o 100 %) | Un campamento conquistado | Victorias o las 3 cumbres hechas |
| Contemplación | Aprendizajes escritos | Aprendizajes escritos | Transformación evaluada | Aprendizaje o gratitud |
| Descenso | Mantenimiento definido | Mantenimiento definido | Logros integrados y próximo ciclo | Cumbres de mañana escritas |

## 4. Integración visual

Cada fase tiene un número y un color, los mismos en web, Android e iPhone (tokens `--fase-1` a `--fase-7`, `colorFase()` y `Tema.fase()`). Hay una variante para el modo oscuro.

| Fase | Claro | Oscuro |
|---|---|---|
| 1 Orientación | `#2F6F7A` | `#7FC1CB` |
| 2 Preparación | `#4A5E7A` | `#9EB2CF` |
| 3 Travesía | `#3E7A5A` | `#8CC7A2` |
| 4 Ascenso | `#8F6214` | `#E2B66A` |
| 5 Culminación | `#8E3B26` | `#E8A493` |
| 6 Contemplación | `#6A4A7E` | `#C9AEDB` |
| 7 Descenso | `#5A666B` | `#A9B4B9` |

Dónde se ven las fases:

- **Ascenso financiero:**
  - El riel (web y Android) y las entradas (iPhone) agrupan las herramientas por fase, con su número y su color. La fase en la que va la persona se resalta.
  - Cada herramienta lleva una **cinta de fases** que dice en qué fase va la persona y a qué fase pertenece esa herramienta.
  - «Tu expedición financiera» muestra las 7 fases con su evidencia y las herramientas de cada una.
- **Brújula general y del año:** el panel «Tu expedición» muestra la fase, la evidencia, la opción de confirmar o cambiar la fase, los obstáculos, la próxima acción, los aprendizajes, el mantenimiento y el historial.
- **Campamentos** (en Mi ruta del año y en la edición de la Brújula): cada tarjeta lleva un chip con su fase. Al tocarlo se abre su panel.
- **Mi ruta:** cada meta del año (proyecto) muestra arriba el panel «Fase de este proyecto».
- **Mi día:** «La jornada del senderista» agrupa las 7 fases en tres momentos (Apertura, Ejecución y Cierre). Al tocar un momento se va a su sección. No hay que llenar formularios nuevos.

## 5. Relación entre fases y ejes

Los ejes no son fases: una persona puede desarrollar su Maestría durante la Preparación, el Ascenso o el Descenso. La matriz de relevancia entre fases y ejes de la propuesta 2027 queda como guía de diseño y de contenidos. **No** se usa para restringir los ejes que la persona trabaja, ni se presenta como escala validada científicamente.

## 6. Principios de la integración

- **Unidad metodológica:** una sola teoría y las mismas siete fases en todos los módulos, sin fases financieras distintas.
- **Trazabilidad:** propósito → cumbre → eje → campamento → paso → Mi ruta → Mi día → evidencia.
- **Integración:** lo que se marca en Mi día cuenta en Mi ruta, y Mi ruta mueve la Brújula, sin duplicar registros.
- **Multiescalaridad:** año, trimestre, mes, semana y día con el mismo método.
- **Adaptabilidad:** la persona confirma, cambia o devuelve su fase.
- **Simplicidad:** no hay formularios obligatorios; casi todo sale de lo que ya se anota.

## 7. Estado y siguientes pasos

| Pieza | Web | Android | iPhone |
|---|---|---|---|
| Fases en Ascenso financiero (riel, cintas, expedición y colores) | ✅ | ✅ | ✅ |
| Motor transversal (evidencias, confirmación e historial) | ✅ | ✅ | ✅ |
| Brújula: expedición y campamentos | ✅ | ✅ (expedición del año en Mi ruta) | ✅ (expedición del año en Mi ruta) |
| Mi ruta: fase de cada proyecto | ✅ | ✅ | ✅ |
| Mi día: la jornada del senderista | ✅ | ✅ | ✅ |
| Filtro de Mi ruta por fase y proyectos estancados (más de 60 días en la misma fase) | Pendiente | Pendiente | Pendiente |
| Fase, evolución, aprendizajes y obstáculos en los informes PDF de Brújula, Mi ruta y Mi día | Pendiente | Pendiente | Pendiente |

**Condiciones que se respetaron:**
- No se borró ninguna función.
- La estructura 1·9·81 está intacta.
- Los datos nuevos son aditivos (`tvt#…`) y no tocan los existentes; borrar la clave devuelve todo al estado anterior.
- Las pruebas automatizadas viven en `app/src/test/.../TvtTest.kt`.
