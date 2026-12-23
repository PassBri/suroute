package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Hitos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los hitos financieros en Mi cuaderno: solo los marcados y logrados, y nunca con montos ni notas. */
class HitosCuadernoTest {
    private fun h(id: String, t: String, ok: Boolean = true, cu: Int? = 1) = Hitos.Hito(id, t, "ahorro", "2026-05-0" + id, ok, 5_000_000.0, "nota privada", cu = cu)

    @Test fun quitaLosMontosDelNombre() {
        CASOS.forEach { (antes, despues) -> assertEquals(antes, despues, Hitos.sinMontos(antes)) }
    }

    @Test fun soloLosMarcadosYLogrados() {
        val v = Hitos.coronados(listOf(h("1", "Pagué la deuda de \$3.000.000"), h("2", "Sin marcar", cu = null), h("3", "Planeado", ok = false), h("4", "\$5.000.000"))) { "Ahorro" }
        assertTrue(v.contains("Pagué la deuda")); assertTrue(v.contains("\"Ahorro\""))
        listOf("000", "nota", "Sin marcar", "Planeado").forEach { assertFalse(it, v.contains(it)) }
        assertEquals("", Hitos.coronados(listOf(h("2", "Sin marcar", cu = null))) { "" })
    }

    companion object {
        /** Los mismos casos se prueban en la web. */
        val CASOS = listOf("Ahorré \$5.000.000" to "Ahorré", "Terminé de pagar la deuda" to "Terminé de pagar la deuda", "Ahorré 5 millones de pesos para la casa" to "Ahorré para la casa",
            "Fondo de 2000 dólares" to "Fondo", "Fondo de 3 meses" to "Fondo de 3 meses", "Viaje a Cartagena 2026" to "Viaje a Cartagena 2026", "Pagué 12000000 del crédito" to "Pagué del crédito",
            "USD 1,500 invertidos" to "invertidos", "Corrí mil kilómetros" to "Corrí mil kilómetros", "\$ 800 mil" to "")
    }
}
