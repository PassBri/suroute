package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.Fugas
import com.rutaalacima.app.domain.model.Plan90
import com.rutaalacima.app.domain.model.Salud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Plan de recuperación de 90 días: las mismas reglas que la web (web/js/71-plan90.js). */
class Plan90Test {
    private val hoy = LocalDate.of(2026, 12, 20)
    private val dias = listOf("2026-10", "2026-11", "2026-12").flatMap { ym ->
        listOf("$ym-01" to Mov("i$ym", "ing", 3_000_000.0, "trabajo"), "$ym-02" to Mov("h$ym", "gas", 1_200_000.0, "hogar"),
            "$ym-03" to Mov("n$ym", "gas", 44_900.0, "suscripciones", "Netflix"), "$ym-06" to Mov("cm$ym", "gas", 15_900.0, "otro", "Cuota de manejo"))
    }.groupBy({ it.first }, { it.second })
    private val tarjeta = listOf(Deudas.Hoy(Deudas.Deuda("t1", "Tarjeta", 3_000_000.0, 28.0, 150_000.0), 0.0))

    private fun armar(): List<Plan90.Accion> {
        val f = Fugas.de(dias, emptyMap(), emptyMap(), tarjeta, hoy)
        return Plan90.armar(f, Salud.de(dias, null, tarjeta, emptyList()), tarjeta, "avalancha", 0.0, emptyMap(), 10)
    }

    @Test
    fun tresEtapasYElImpactoSonLasFugas() {
        val xs = armar()
        assertEquals(setOf(1, 2, 3), xs.map { it.e }.toSet())
        assertTrue(xs.any { it.k == "topes" })                 // sin topes: la primera etapa los pide
        assertTrue(xs.last().k == "medir")
        // Lo que se recupera es solo lo de las fugas; la etapa 2 dice a dónde va ese dinero
        assertEquals(xs.filter { it.k.startsWith("f_") }.sumOf { it.m }, Plan90.impacto(xs), 0.01)
        // Los ids no se repiten (así se marcan las acciones)
        assertEquals(xs.size, xs.map { it.id }.toSet().size)
    }

    @Test
    fun seGuardaYSeLeeIgual() {
        val d = Plan90.Datos("2026-12-20", armar())
        val m = Plan90.alternar(d, d.acciones.first().id)
        val leido = Plan90.leer(Plan90.escribir(m))!!
        assertEquals(1, Plan90.hechas(leido))
        assertEquals(d.acciones, leido.acciones)
        assertEquals(1, Plan90.dia(d, hoy))
    }
}
