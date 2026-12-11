package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.TopesPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Topes del mes: las mismas reglas que la web (web/js/71b-topes.js). */
class TopesPlanTest {
    private val hoy = LocalDate.of(2026, 12, 11)
    private val dias = listOf("2026-09", "2026-10", "2026-11").flatMap { ym ->
        listOf("$ym-02" to Mov("i$ym", "ing", 6_000_000.0, "trabajo"), "$ym-03" to Mov("h$ym", "gas", 1_500_000.0, "hogar"),
            "$ym-08" to Mov("a$ym", "gas", 900_000.0, "alimentacion"))
    }.groupBy({ it.first }, { it.second }) + mapOf(
        "2026-12-02" to listOf(Mov("i12", "ing", 6_000_000.0, "trabajo"), Mov("h12", "gas", 1_500_000.0, "hogar")),
        "2026-12-05" to listOf(Mov("a12", "gas", 1_100_000.0, "alimentacion")),
        "2026-12-20" to listOf(Mov("p12", "gas", 200_000.0, "alimentacion").apply { prog = true }))

    @Test
    fun proyeccionYLoQueQuedaPorAsignar() {
        val r = TopesPlan.de(dias, listOf("trabajo"), listOf("hogar", "alimentacion", "diversion"), mapOf("gas:alimentacion" to 1_000_000.0, "aho:emergencia" to 500_000.0), hoy)
        assertEquals(6_000_000.0, r.recibes, 0.01)                       // sin meta: el promedio de los 3 meses anteriores
        val hogar = r.filas.first { it.c == "hogar" }; val ali = r.filas.first { it.c == "alimentacion" }
        assertEquals(1_500_000.0, hogar.proy, 0.01)                      // ya pagó su promedio: no se duplica
        assertEquals(1_300_000.0, ali.proy, 0.01)                        // lo que lleva + lo programado
        assertTrue(ali.pasa); assertFalse(hogar.pasa)
        assertFalse(r.filas.any { it.c == "diversion" })                 // sin datos ni tope: no aparece
        assertEquals(6_000_000.0 - 1_000_000.0 - 500_000.0, r.queda, 0.01)
    }

    @Test
    fun laMetaDeIngresosMandaSobreElPromedio() {
        val r = TopesPlan.de(dias, listOf("trabajo"), listOf("hogar"), mapOf("ing:trabajo" to 7_000_000.0), hoy)
        assertEquals(7_000_000.0, r.recibes, 0.01)
    }

    @Test
    fun laPrimaNoCuentaComoSueldo() {
        val conPrima = dias + mapOf("2026-12-02" to listOf(Mov("i12", "ing", 6_000_000.0, "trabajo"), Mov("p12", "ing", 3_000_000.0, "extra"), Mov("h12", "gas", 1_500_000.0, "hogar")))
        val r = TopesPlan.de(conPrima, listOf("trabajo", "extra"), listOf("hogar"), mapOf("gas:hogar" to 7_000_000.0), hoy)
        assertEquals(6_000_000.0, r.recibes, 0.01)
        assertEquals(3_000_000.0, r.extraMes, 0.01)
        assertEquals(1_000_000.0, r.exceso, 0.01)                          // los topes pasan el ingreso normal
        // Sin marcarla: un salario muy por encima del promedio pregunta si es una prima
        val sinMarcar = dias + mapOf("2026-12-02" to listOf(Mov("i12", "ing", 9_000_000.0, "trabajo")))
        assertEquals(3_000_000.0, TopesPlan.de(sinMarcar, listOf("trabajo", "extra"), listOf("hogar"), emptyMap(), hoy).posibleExtra, 0.01)
    }
}
