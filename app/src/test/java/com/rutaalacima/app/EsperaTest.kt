package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Espera
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lista de espera: las mismas reglas que la web (web/js/73-espera.js). */
class EsperaTest {
    @Test
    fun seDecideDespuesDeLaEspera() {
        val ahora = 1_800_000_000_000L
        val x = Espera.Item("e1", "Tenis", 180_000.0, t = ahora - 47 * 3_600_000L, h = 48)
        assertFalse(x.lista(ahora))
        assertTrue(x.lista(ahora + 3_600_000L))
        val l = Espera.decidir(listOf(x, Espera.Item("e2", "Audífonos", 250_000.0, t = ahora)), "e2", "no", ahora)
        assertEquals(250_000.0, Espera.evitado(l), 0.01)
        assertEquals(1, Espera.vivas(l).size)
        assertEquals(l, Espera.leer(Espera.escribir(l)))
    }
}
