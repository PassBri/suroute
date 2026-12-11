package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Plan de recuperación de 90 días (igual que la web, web/js/71-plan90.js, e iPhone). Se arma con lo que ya encontró
 * el Ascenso financiero: las fugas, las deudas y el fondo de emergencia, en tres etapas de 30 días:
 * estabilizar, fortalecer y crecer. Al empezar se guarda una foto en "fin#plan90" con datos, no textos (cada
 * plataforma los escribe en su idioma). Pasa a Mi ruta y a la Brújula solo si la persona lo confirma.
 */
object Plan90 {
    const val CLAVE = "fin#plan90"

    /** e: etapa (1 a 3); k: tipo de acción; n: nombre; c: bolsillo; m: monto al mes; x, y: cifras de apoyo. */
    @Serializable
    data class Accion(val id: String, val e: Int, val k: String, val n: String = "", val c: String = "", val m: Double = 0.0, val x: Double = 0.0, val y: Double = 0.0)
    @Serializable
    data class Ruta(val meta: Long? = null)
    @Serializable
    data class Datos(val inicio: String, val acciones: List<Accion>, val h: Map<String, Boolean> = emptyMap(), val ruta: Ruta? = null)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    fun leer(v: String?): Datos? = if (v.isNullOrBlank()) null else runCatching { json.decodeFromString(Datos.serializer(), v) }.getOrNull()
    fun escribir(d: Datos?): String = if (d == null) "" else json.encodeToString(Datos.serializer(), d)

    /** Lo que vuelve a trabajar cada mes: lo que se recupera de las fugas (lo de la etapa 2 es a dónde va ese dinero). */
    fun impacto(xs: List<Accion>): Double = xs.filter { it.k.startsWith("f_") }.sumOf { it.m }
    fun hechas(d: Datos) = d.acciones.count { d.h[it.id] == true }
    fun dia(d: Datos, hoy: LocalDate): Int = runCatching { (java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(d.inicio), hoy) + 1).toInt().coerceIn(1, 90) }.getOrDefault(1)
    fun fecha(inicio: String, e: Int): LocalDate = runCatching { LocalDate.parse(inicio).plusDays(30L * e) }.getOrDefault(LocalDate.now())
    fun alternar(d: Datos, id: String): Datos = d.copy(h = if (d.h[id] == true) d.h - id else d.h + (id to true))

    private fun r(v: Double) = Math.round(v).toDouble()

    fun armar(f: Fugas.Resultado, s: Salud.Resultado, deudas: List<Deudas.Hoy>, metodo: String, extra: Double, topes: Map<String, Double>, pctPagate: Int): List<Accion> {
        val out = mutableListOf<Accion>()
        fun add(e: Int, k: String, n: String = "", c: String = "", m: Double = 0.0, x: Double = 0.0, y: Double = 0.0) {
            out += Accion("$e:$k:${n.ifEmpty { c }}", e, k, n, c, m, x, y)
        }
        val ingMes = f.ingMes
        val fijos = if (s.meses > 0) s.fijos / s.meses else 0.0
        val fondo = s.indicadores.firstOrNull { it.clave == "fondo" }?.valor
        val vivas = deudas.filter { it.actual > 0 }
        val plan = Deudas.plan(deudas, metodo, extra)
        // Etapa 1: estabilizar
        f.hallazgos.filter { !it.unaVez && !it.aparte }.take(3).forEach { h ->
            val t = h.tipo.name.lowercase()
            add(1, "f_$t", n = if (h.tipo in setOf(Fugas.Tipo.INTERES, Fugas.Tipo.SUSCRIPCION, Fugas.Tipo.RECURRENTE)) h.nombre else "", c = h.cat, m = r(h.mensual),
                x = if (h.tipo == Fugas.Tipo.TOPE) r(h.ref) else 0.0)
        }
        val dup = f.hallazgos.filter { it.unaVez }
        if (dup.isNotEmpty()) add(1, "dup", m = r(dup.sumOf { it.mensual }), x = dup.size.toDouble())
        if (topes.keys.none { it.startsWith("gas:") }) add(1, "topes")
        // Etapa 2: fortalecer, con lo que se recupera
        val rec = out.filter { it.k.startsWith("f_") }.sumOf { it.m }
        var paraFondo = 0.0
        if (fondo == null || fondo < 1) {
            paraFondo = if (rec > 0) r(rec / (if (vivas.isNotEmpty()) 2 else 1)) else r(ingMes * 0.05)
            if (paraFondo > 0) add(2, "fondo1", m = paraFondo, x = r(fijos))
        }
        if (vivas.isNotEmpty()) {
            if (plan.meses == null) add(2, "reneg")
            else {
                val mas = maxOf(0.0, rec - paraFondo)
                if (mas > 0) {
                    val con = Deudas.plan(deudas, metodo, extra + mas)
                    val foco = vivas.minBy { plan.fin[it.deuda.id] ?: Int.MAX_VALUE }
                    add(2, "abono", n = foco.deuda.nombre, m = mas, x = con.meses?.let { maxOf(0, plan.meses - it).toDouble() } ?: 0.0, y = r(maxOf(0.0, plan.interes - con.interes)))
                }
            }
        }
        // Etapa 3: crecer
        if (ingMes > 0) add(3, "pagate", m = r(ingMes * pctPagate / 100), x = pctPagate.toDouble())
        if (fondo != null && fondo >= 3 && vivas.isEmpty()) add(3, "invertir", m = r(maxOf(rec, ingMes * 0.05)))
        else if (fijos > 0) add(3, "fondo3", x = r(fijos * 3))
        add(3, "medir", x = (s.isf ?: 0).toDouble())
        return out
    }
}
