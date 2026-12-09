package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

/**
 * Ascenso financiero en las siete fases del Viaje Transformativo (Método Ruta a la Cima), igual que la web
 * (web/js/68-fases-fin.js) e iPhone: Orientación → Preparación → Travesía → Ascenso → Culminación → Contemplación → Descenso.
 * Las cinco primeras se cumplen con lo que la persona ya anotó; Contemplación y Descenso las cierra ella.
 * Desde el segundo ciclo, cada fase pide avance nuevo frente a la foto tomada al cerrar el anterior.
 * Se guarda en "fin#fases".
 */
object FasesFin {
    const val CLAVE = "fin#fases"
    val CODIGOS = listOf("ORIENTACION", "PREPARACION", "TRAVESIA", "ASCENSO", "CULMINACION", "CONTEMPLACION", "DESCENSO")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable data class Cont(val f: String = "", val t: String = "")
    @Serializable data class Desc(val f: String = "")
    @Serializable data class Foto(val deuda: Double = 0.0, val logradas: List<String> = emptyList(), val pagadas: List<String> = emptyList(), val metas: List<String>? = null)
    @Serializable data class Hecho(val ciclo: Int = 1, val cont: Cont? = null, val desc: Desc = Desc())
    @Serializable data class Datos(val ciclo: Int = 1, val desde: String = "", val base: Foto? = null, val cont: Cont? = null, val historia: List<Hecho> = emptyList())

    fun leer(v: String?): Datos = if (v.isNullOrBlank()) Datos() else runCatching { json.decodeFromString(Datos.serializer(), v) }.getOrDefault(Datos())
    fun escribir(d: Datos): String = json.encodeToString(Datos.serializer(), d)

    /** La evidencia de una fase: si se cumple y los datos que la sostienen (la pantalla arma el texto). */
    data class Evidencia(val ok: Boolean, val isf: Int? = null, val nivel: Salud.Nivel? = null, val topes: Int = 0, val metas: Int = 0, val meses: Int = 0,
                         val bajo: Double = 0.0, val construye: Double? = null, val logros: List<String> = emptyList(), val texto: String = "")
    data class Estado(val ciclo: Int, val ev: List<Evidencia>, val actual: Int, val historia: List<Hecho>, val foto: Foto)

    fun de(d: Datos, salud: Salud.Resultado?, metas: List<MetasFin.Hoy>, topes: Map<String, Double>, deudas: List<Deudas.Hoy>,
           mesesConMovs: Set<String>, hoy: LocalDate = LocalDate.now()): Estado {
        val ymDesde = d.desde.take(7)
        // Las metas de este ciclo: las que no existían al cerrar el anterior
        val delCiclo = if (d.desde.isEmpty()) metas else d.base?.metas?.toSet()?.let { ya -> metas.filter { it.meta.id !in ya } } ?: metas.filter { it.meta.creada > ymDesde }
        val nTopes = topes.values.count { it > 0 }
        val ultimos = (0..2).map { YearMonth.from(hoy).minusMonths(it.toLong()).toString() }
        val activos = ultimos.count { it in mesesConMovs && it >= ymDesde }
        val debe = deudas.sumOf { it.actual }
        val bajo = if (d.desde.isNotEmpty()) maxOf(0.0, (d.base?.deuda ?: 0.0) - debe) else deudas.sumOf { maxOf(0.0, it.deuda.saldo - it.actual) }
        val construye = salud?.indicadores?.firstOrNull { it.clave == "construye" }?.valor
        val yaL = d.base?.logradas.orEmpty().toSet(); val yaP = d.base?.pagadas.orEmpty().toSet()
        val logradas = metas.filter { it.estado == MetasFin.Estado.LOGRADA && it.meta.id !in yaL }.map { it.meta.nombre }
        val pagadas = deudas.filter { it.deuda.saldo > 0 && it.actual <= 0.5 && it.deuda.id !in yaP }.map { it.deuda.nombre }
        val ev = listOf(
            Evidencia(salud?.isf != null, isf = salud?.isf, nivel = salud?.nivel),
            Evidencia(if (d.desde.isNotEmpty()) delCiclo.isNotEmpty() else nTopes > 0 || metas.isNotEmpty(), topes = nTopes, metas = delCiclo.size),
            Evidencia(activos >= 2, meses = activos),
            Evidencia(bajo > 0 || (construye != null && construye >= 0.1), bajo = bajo, construye = construye),
            Evidencia(logradas.isNotEmpty() || pagadas.isNotEmpty(), logros = logradas + pagadas),
            Evidencia(!d.cont?.f.isNullOrEmpty(), texto = d.cont?.t.orEmpty()),
            Evidencia(false),
        )
        val actual = ev.indexOfFirst { !it.ok }.let { if (it < 0) 6 else it }
        val foto = Foto(debe, metas.filter { it.estado == MetasFin.Estado.LOGRADA }.map { it.meta.id }, deudas.filter { it.actual <= 0.5 }.map { it.deuda.id }, metas.map { it.meta.id })
        return Estado(d.ciclo, ev, actual, d.historia, foto)
    }

    /** Guardar lo aprendido (Contemplación). */
    fun contemplar(d: Datos, t: String, hoy: LocalDate = LocalDate.now()) = d.copy(cont = Cont(hoy.toString(), t.trim().take(500)))
    /** Cerrar el ciclo (Descenso): queda en la historia y el siguiente se mide desde la foto de hoy. */
    fun descender(d: Datos, foto: Foto, hoy: LocalDate = LocalDate.now()) =
        Datos(ciclo = d.ciclo + 1, desde = hoy.toString(), base = foto, historia = d.historia + Hecho(d.ciclo, d.cont, Desc(hoy.toString())))
}
