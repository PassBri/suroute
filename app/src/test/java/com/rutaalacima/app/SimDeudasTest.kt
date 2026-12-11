package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.SimDeudas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comparador y simulador de deudas: las mismas reglas que la web (web/js/70-deudas-sim.js). */
class SimDeudasTest {
    private fun h(id: String, saldo: Double, tasa: Double, min: Double) = Deudas.Hoy(Deudas.Deuda(id, id, saldo, tasa, min), 0.0)
    private val l = listOf(h("tarjeta", 3_000_000.0, 28.0, 150_000.0), h("libre", 8_000_000.0, 22.0, 320_000.0), h("celular", 900_000.0, 30.0, 90_000.0))

    @Test
    fun unAbonoNuncaAlargaElPlan() {
        val hoy = Deudas.plan(l, "avalancha", 200_000.0)
        // El abono cierra el celular: su cuota sigue trabajando para las demás
        val sim = SimDeudas.abono(l, "avalancha", 200_000.0, "celular", 1_000_000.0)
        assertTrue(sim.meses!! <= hoy.meses!!)
        assertTrue(sim.interes < hoy.interes)
    }

    @Test
    fun laCompraDeCarteraAMenorTasaAhorra() {
        val hoy = Deudas.plan(l, "avalancha", 200_000.0)
        val r = SimDeudas.cartera(l, "avalancha", 200_000.0, setOf("tarjeta", "celular"), 18.0, 24, 50_000.0)
        assertEquals(3_950_000.0, r.saldo, 0.5)
        assertEquals(240_000.0, r.antes, 0.5)
        assertTrue(r.cuota in 190_000.0..200_000.0)
        assertTrue(r.plan.interes < hoy.interes)
    }

    @Test
    fun liberaLosMinimosDeLoQueTerminaEnUnAnio() {
        val p = Deudas.plan(l, "avalancha", 200_000.0)
        assertEquals(240_000.0, SimDeudas.libera12(p, l), 0.5)
    }
}
