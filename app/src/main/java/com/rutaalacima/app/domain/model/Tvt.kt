package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Motor transversal de fases: la Teoría del Viaje Transformativo en Brújula, Mi ruta y Mi día
 * (igual que la web, web/js/74-tvt.js, e iPhone, Tvt.swift; ver docs/ARQUITECTURA_TRANSVERSAL_TVT.md).
 * Las 7 fases oficiales; cada fase tiene una evidencia. El sistema SUGIERE la primera fase sin evidencia y la persona la
 * confirma, la cambia o vuelve a una anterior. Se guarda en la respuesta "tvt#<ámbito>" del libro "metas":
 * { f: fase confirmada 0–6, h: [{f, d}] historial, a: aprendizajes, mt: mantenimiento, o: obstáculos, x: próxima acción }.
 * La fase es cualitativa: el avance (%) y el estado de las tareas siguen siendo indicadores aparte.
 */
object Tvt {
    const val WB = "metas"
    fun clave(amb: String) = "tvt#$amb"
    fun ambMeta(id: Long) = "meta:$id"
    /** La expedición del año (o de la Brújula general con anio = null). */
    fun ambAnio(anio: Int?) = "anio:" + (anio?.toString() ?: "general")

    @Serializable data class Paso(val f: Int, val d: String)
    @Serializable
    data class Datos(val f: Int? = null, val h: List<Paso> = emptyList(), val a: String = "", val mt: String = "", val o: String = "", val x: String = "") {
        val confirmada get() = f?.takeIf { it in 0..6 }
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; explicitNulls = false }
    fun leer(v: String?): Datos = if (v.isNullOrBlank()) Datos() else runCatching { json.decodeFromString(Datos.serializer(), v) }.getOrDefault(Datos())
    fun escribir(d: Datos): String = if (d == Datos()) "" else json.encodeToString(Datos.serializer(), d)

    /** Confirmar una fase (o null para volver a la sugerida); el historial guarda cada entrada con su fecha. */
    fun poner(d: Datos, f: Int?, hoy: String): Datos {
        if (f == null) return d.copy(f = null)
        val h = if (d.h.lastOrNull()?.f == f) d.h else (d.h + Paso(f, hoy)).takeLast(40)
        return d.copy(f = f, h = h)
    }

    /** Una evidencia: si se cumple y el código del texto (con su número, si lo lleva). */
    data class Ev(val ok: Boolean, val t: String, val n: Int = 0)
    data class Estado(val ev: List<Ev>, val sugerida: Int, val actual: Int, val confirmada: Boolean, val d: Datos)

    fun estado(ev: List<Ev>, d: Datos): Estado {
        val i = ev.indexOfFirst { !it.ok }
        val sug = if (i < 0) 6 else i
        val conf = d.confirmada
        return Estado(ev, sug, conf ?: sug, conf != null, d)
    }

    /** Una meta del año en Mi ruta (el proyecto). pct: avance 0–100; plan: pasos del plan (total, hechos); hijos: metas del mes. */
    fun evMeta(titulo: String, preparado: Boolean, estado: String, pct: Int, planTotal: Int, planHechos: Int, proximaAccion: String, hijos: Int, d: Datos): List<Ev> {
        val tituloOk = titulo.isNotBlank() && titulo != "Nueva meta"
        val inicio = (estado.isNotBlank() && estado != "NO_INICIADA") || hijos > 0 || planHechos > 0
        val hayPlan = planTotal > 0 || proximaAccion.isNotBlank()
        val avance = pct > 0 || planHechos > 0
        val cumplida = estado == "CUMPLIDA" || pct >= 100
        return listOf(
            Ev(tituloOk, if (tituloOk) "m1_ok" else "m1_no"),
            Ev(preparado, if (preparado) "m2_ok" else "m2_no"),
            Ev(hayPlan && inicio, if (!hayPlan) "m3_no" else if (inicio) "m3_ok" else "m3_med"),
            Ev(avance, if (avance) "m4_ok" else "m4_no", pct),
            Ev(cumplida, if (cumplida) "m5_ok" else "m5_no"),
            Ev(d.a.isNotBlank(), if (d.a.isNotBlank()) "a_ok" else "a_no"),
            Ev(d.mt.isNotBlank(), if (d.mt.isNotBlank()) "mt_ok" else "mt_no"),
        )
    }

    /** La expedición del año: la Brújula completa (campamentos con nombre, pasos escritos y ganados, campamentos conquistados). */
    fun evAnio(cumbre: Boolean, nombrados: Int, escritos: Int, hechos: Int, conquistados: Int, d: Datos): List<Ev> = listOf(
        Ev(cumbre, if (cumbre) "y1_ok" else "y1_no"),
        Ev(nombrados >= 6, "y2", nombrados),
        Ev(escritos >= 16, if (escritos >= 16) "y3" else "y3_no", escritos),
        Ev(hechos >= 1, if (hechos >= 1) "y4_ok" else "y4_no", hechos),
        Ev(conquistados >= 1, if (conquistados >= 1) "y5_ok" else "y5_no", conquistados),
        Ev(d.a.isNotBlank(), if (d.a.isNotBlank()) "y6_ok" else "y6_no"),
        Ev(d.mt.isNotBlank(), if (d.mt.isNotBlank()) "y7_ok" else "y7_no"),
    )

    /** La jornada en Mi día: sale de lo que ya se escribe en el día; no se guarda nada aparte. */
    fun evDia(intencion: String, topEscrita: Boolean, actividades: Int, actHechas: Int, habitos: Int, topHechas: Int,
              victorias: String, reflexion: String, mananaEscrita: Boolean): List<Ev> = listOf(
        Ev(intencion.isNotBlank(), "qd1"),
        Ev(topEscrita, "qd2"),
        Ev(actividades > 0 || habitos > 0 || topHechas > 0, "qd3"),
        Ev(actHechas > 0 || habitos > 0 || topHechas > 0, "qd4"),
        Ev(victorias.isNotBlank() || topHechas >= 3, "qd5"),
        Ev(reflexion.isNotBlank(), "qd6"),
        Ev(mananaEscrita, "qd7"),
    )

    /** Los tres momentos de la jornada: Apertura (1–2), Ejecución (3–5) y Cierre (6–7). */
    val MOMENTOS = listOf(listOf(0, 1), listOf(2, 3, 4), listOf(5, 6))
    fun momento(fase: Int) = MOMENTOS.indexOfFirst { fase in it }
}
