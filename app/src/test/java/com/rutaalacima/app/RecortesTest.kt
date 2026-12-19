package com.rutaalacima.app

import com.rutaalacima.app.ui.finanzas.Recortes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Las mismas cuentas que la web (datosRecortes en 18-ascenso.js). */
class RecortesTest {
    private val hoy = LocalDate.of(2026, 12, 19)

    @Test fun sinGastosNoHayDatos() { assertNull(Recortes.de(2026, hoy) { emptyMap() }) }

    @Test fun comparaConLosTresMesesAnteriores() {
        val d = Recortes.de(2026, hoy, 12) { m ->
            mapOf("comida" to 500.0 + if (m == 12) 300.0 else 0.0, "ocio" to if (m == 12) 100.0 else 100.0, "salud" to if (m == 1) 900.0 else 0.0)
        }!!
        assertEquals(12, d.foco); assertEquals(3, d.previos)
        val comida = d.cats.first { it.k == "comida" }
        assertEquals(500.0, comida.prom!!, 0.01); assertEquals(300.0, comida.dif!!, 0.01)
        assertEquals(listOf("comida"), d.subieron.map { it.k })   // ocio quedó igual y salud bajó
        assertEquals(300.0, d.ahorro, 0.01)
        assertEquals(12, comida.serie.size)
    }

    @Test fun sinMesElegidoTomaElUltimoConGastos() {
        val d = Recortes.de(2026, hoy) { m -> if (m <= 4) mapOf("comida" to 100.0) else emptyMap() }!!
        assertEquals(4, d.foco)
        assertEquals(3, d.previos)
    }
}
