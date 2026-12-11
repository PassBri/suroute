package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Tvt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvtTest {
    @Test fun metaNuevaSugiereOrientacionYAvanza() {
        val d = Tvt.Datos()
        assertEquals(0, Tvt.estado(Tvt.evMeta("", false, "NO_INICIADA", 0, 0, 0, "", 0, d), d).sugerida)
        assertEquals(1, Tvt.estado(Tvt.evMeta("Correr 10 km", false, "NO_INICIADA", 0, 0, 0, "", 0, d), d).sugerida)
        // Con plan pero sin iniciar sigue en Travesía
        assertEquals(2, Tvt.estado(Tvt.evMeta("Correr 10 km", true, "NO_INICIADA", 0, 3, 0, "", 0, d), d).sugerida)
        // Un paso del plan hecho ya es avance: Culminación es lo que falta
        assertEquals(4, Tvt.estado(Tvt.evMeta("Correr 10 km", true, "NO_INICIADA", 0, 3, 1, "", 0, d), d).sugerida)
        assertEquals(5, Tvt.estado(Tvt.evMeta("Correr 10 km", true, "CUMPLIDA", 100, 3, 3, "", 0, d), d).sugerida)
        val todo = d.copy(a = "Constancia", mt = "Correr 2 veces por semana")
        assertEquals(6, Tvt.estado(Tvt.evMeta("Correr 10 km", true, "CUMPLIDA", 100, 3, 3, "", 0, todo), todo).sugerida)
    }

    @Test fun laConfirmadaMandaYElHistorialNoRepite() {
        var d = Tvt.poner(Tvt.Datos(), 2, "2026-12-01")
        d = Tvt.poner(d, 2, "2026-12-02")
        d = Tvt.poner(d, 1, "2026-12-05")
        assertEquals(listOf(2, 1), d.h.map { it.f })
        val e = Tvt.estado(Tvt.evAnio(true, 8, 64, 64, 8, Tvt.Datos()), d)
        assertEquals(1, e.actual); assertEquals(5, e.sugerida); assertTrue(e.confirmada)
        val suelta = Tvt.poner(d, null, "2026-12-06")
        assertFalse(Tvt.estado(Tvt.evAnio(true, 8, 64, 64, 8, Tvt.Datos()), suelta).confirmada)
        assertEquals(2, suelta.h.size)
    }

    @Test fun seLeeLoQueEscribeLaWeb() {
        val d = Tvt.leer("""{"f":3,"h":[{"f":2,"d":"2026-12-01"},{"f":3,"d":"2026-12-11"}],"a":"aprendí","otro":1}""")
        assertEquals(3, d.f); assertEquals("aprendí", d.a); assertEquals(2, d.h.size)
        assertEquals("", Tvt.escribir(Tvt.Datos()))
        assertEquals(d, Tvt.leer(Tvt.escribir(d)))
        assertEquals(Tvt.Datos(), Tvt.leer("no es json"))
    }

    @Test fun laJornadaVaPorMomentos() {
        val ev = Tvt.evDia("Servir", true, 3, 0, 0, 0, "", "", false)
        val e = Tvt.estado(ev, Tvt.Datos())
        assertEquals(3, e.sugerida)
        assertEquals(1, Tvt.momento(e.actual))
        assertEquals(0, Tvt.momento(0)); assertEquals(2, Tvt.momento(6))
    }
}
