package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.Fugas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Detector de fugas: las mismas reglas que la web (web/js/69-fugas.js). */
class FugasTest {
    private val hoy = LocalDate.of(2026, 12, 20)

    private fun mes(ym: String, extra: List<Mov> = emptyList()): Map<String, List<Mov>> {
        val d = mutableMapOf<String, MutableList<Mov>>()
        fun add(f: String, x: Mov) { d.getOrPut("$ym-$f") { mutableListOf() } += x }
        add("01", Mov("i$ym", "ing", 3_000_000.0, "trabajo"))
        add("03", Mov("n$ym", "gas", 44_900.0, "suscripciones", "Netflix"))
        add("05", Mov("gy$ym", "gas", 89_900.0, "diversion", "Gimnasio"))
        add("06", Mov("cm$ym", "gas", 15_900.0, "otro", "Cuota de manejo"))
        add("07", Mov("s$ym", "gas", 180_000.0, "salud", "Médico"))
        (1..8).forEach { k -> add("%02d".format(9 + k), Mov("t$ym$k", "gas", 6_500.0, "hormiga", "")) }
        add("10", Mov("dv$ym", "gas", 150_000.0, "diversion", "Cine"))
        extra.forEach { add("15", it) }
        return d
    }

    private val dias = mes("2026-10") + mes("2026-11") + mes("2026-12", listOf(
        Mov("dv2", "gas", 270_000.0, "diversion", "Concierto"),
        Mov("gyd", "gas", 89_900.0, "diversion", "Gimnasio"), Mov("gyd2", "gas", 89_900.0, "diversion", "Gimnasio")))
    private val tarjeta = Deudas.Hoy(Deudas.Deuda("t1", "Tarjeta", 3_000_000.0, tasa = 28.0), 0.0)

    @Test
    fun encuentraLasFugasYNoMarcaLaSalud() {
        val r = Fugas.de(dias, emptyMap(), mapOf("gas:diversion" to 300_000.0), listOf(tarjeta), hoy)
        val tipos = r.hallazgos.map { it.tipo }.toSet()
        assertTrue(Fugas.Tipo.SUSCRIPCION in tipos)
        assertTrue(Fugas.Tipo.HORMIGA in tipos)
        assertTrue(Fugas.Tipo.COMISION in tipos)
        assertTrue(Fugas.Tipo.TOPE in tipos)
        assertTrue(Fugas.Tipo.DUPLICADO in tipos)
        assertTrue(Fugas.Tipo.INTERES in tipos)
        assertFalse(r.hallazgos.any { it.cat == "salud" || it.nombre == "Médico" })
        // Los intereses usan la tasa efectiva anual: 3.000.000 × ((1,28)^(1/12) − 1) ≈ 62.354
        assertEquals(62_354.0, r.hallazgos.first { it.tipo == Fugas.Tipo.INTERES }.mensual, 2.0)
        // El duplicado se recupera una sola vez y no entra en el total del mes
        val dup = r.hallazgos.first { it.tipo == Fugas.Tipo.DUPLICADO }
        assertTrue(dup.unaVez)
        // Topes, intereses y estilo de vida van aparte: no suman al total de fugas
        assertEquals(r.hallazgos.filter { !it.unaVez && !it.aparte }.sumOf { it.mensual }, r.mensual, 0.01)
        // El tope ya superado no se cuenta otra vez como alza
        assertFalse(r.hallazgos.any { it.tipo == Fugas.Tipo.ALZA && it.cat == "diversion" })
    }

    @Test
    fun loEsencialYObligatorioNoEsFuga() {
        fun tres(id: String, m: Double, c: String, n: String) = listOf("2026-10", "2026-11", "2026-12").associate { ym -> "$ym-05" to listOf(Mov("$id$ym", "gas", m, c, n)) }
        val esenciales = listOf(tres("a", 1_457_000.0, "otro", "Apto girasol"), tres("m", 1_400_000.0, "otro", "Mercado"), tres("ma", 750_000.0, "otro", "Mensualidad mamá"),
            tres("r", 900_000.0, "otro", "Retefuente"), tres("f", 145_000.0, "otro", "Aporte Empleado Fondo Solidaridad"), tres("s", 69_568.0, "otro", "081 SEGUROS BOLIVAR"),
            tres("fu", 29_000.0, "otro", "037 FUNERALES LOS OLIVOS"), tres("i", 72_000.0, "otro", "Internet"), tres("fi", 50_000.0, "otro", "007 FINANCIERA COMULTRASAN"))
        val dias = esenciales.fold(tres("n", 44_900.0, "otro", "Netflix")) { acc, m -> (acc.keys + m.keys).associateWith { (acc[it].orEmpty() + m[it].orEmpty()) } }
        val r = Fugas.de(dias, emptyMap(), emptyMap(), emptyList(), hoy)
        assertEquals(listOf("Netflix"), r.hallazgos.filter { !it.aparte }.map { it.nombre })
        assertEquals(44_900.0, r.mensual, 0.01)
    }

    @Test
    fun laPersonaDecideQueEsFuga() {
        fun tres(id: String, m: Double, c: String, n: String) = listOf("2026-10", "2026-11", "2026-12").associate { ym -> "$ym-05" to listOf(Mov("$id$ym", "gas", m, c, n)) }
        val dias = (tres("n", 44_900.0, "otro", "Netflix").keys).associateWith { k -> tres("n", 44_900.0, "otro", "Netflix")[k]!! + tres("i", 72_000.0, "otro", "Internet")[k]!! }
        // Sin marcas: Internet es esencial y va aparte, pero aparece para que la persona decida
        val r0 = Fugas.de(dias, emptyMap(), emptyMap(), emptyList(), hoy)
        assertEquals(listOf("Internet"), r0.hallazgos.filter { it.aparte }.map { it.nombre })
        // La persona marca Internet como fuga y Netflix como no fuga
        val r = Fugas.de(dias, emptyMap(), emptyMap(), emptyList(), hoy, mapOf("r:internet" to true, "r:netflix" to false))
        assertEquals(listOf("Internet"), r.hallazgos.filter { it.esFuga }.map { it.nombre })
        assertEquals(72_000.0, r.mensual, 0.01)
        assertEquals(mapOf("r:netflix" to false), Fugas.leerMarcas(Fugas.escribirMarcas(mapOf("r:netflix" to false))))
    }

    @Test
    fun sinMovimientosNoHayFugas() {
        val r = Fugas.de(emptyMap(), emptyMap(), emptyMap(), emptyList(), hoy)
        assertEquals(0, r.meses)
        assertTrue(r.hallazgos.isEmpty())
    }

    @Test
    fun elPlanTomaLasTresQueMasPesan() {
        val r = Fugas.de(dias, emptyMap(), mapOf("gas:diversion" to 300_000.0), listOf(tarjeta), hoy)
        val plan = Fugas.plan30(r.hallazgos)
        assertEquals(3, plan.size)
        assertFalse(plan.any { it.unaVez })
    }
}
