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
        assertEquals(r.hallazgos.filter { !it.unaVez }.sumOf { it.mensual }, r.mensual, 0.01)
        // El tope ya superado no se cuenta otra vez como alza
        assertFalse(r.hallazgos.any { it.tipo == Fugas.Tipo.ALZA && it.cat == "diversion" })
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
