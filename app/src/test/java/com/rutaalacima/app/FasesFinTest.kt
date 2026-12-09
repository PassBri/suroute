package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.FasesFin
import com.rutaalacima.app.domain.model.MetasFin
import com.rutaalacima.app.domain.model.Salud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Las siete fases del Viaje Transformativo en Ascenso financiero (las mismas reglas que la web). */
class FasesFinTest {
    private val hoy = LocalDate.of(2026, 12, 9)
    private val dias = listOf("2026-10-05", "2026-11-05", "2026-12-05").associateWith {
        listOf(Mov("i$it", "ing", 4_000_000.0, "trabajo"), Mov("g$it", "gas", 2_500_000.0, "hogar"), Mov("a$it", "aho", 500_000.0, "emergencia"),
            Mov("d$it", "gas", 300_000.0, "deudas", d = "t1"))
    }
    private val deudasDatos = Deudas.Datos(lista = listOf(Deudas.Deuda("t1", "Tarjeta", 3_000_000.0, 28.0, 300_000.0)))
    private val deudas = Deudas.hoy(deudasDatos, dias, hoy.toString())
    private val metas = MetasFin.hoy(listOf(MetasFin.Meta("m1", "viaje", "Viaje", 400_000.0, inicial = 500_000.0, creada = "2026-12")), dias, hoy)
    private val salud = Salud.de(dias, null, deudas, emptyList(), anioActual = 2026, metas = metas)
    private val meses = dias.keys.map { it.take(7) }.toSet()

    @Test fun sinDatosEmpiezaEnOrientacion() {
        val f = FasesFin.de(FasesFin.Datos(), null, emptyList(), emptyMap(), emptyList(), emptySet(), hoy)
        assertEquals(0, f.actual)
        assertTrue(f.ev.none { it.ok })
    }

    @Test fun conDatosLlegaAContemplacion() {
        val f = FasesFin.de(FasesFin.Datos(), salud, metas, emptyMap(), deudas, meses, hoy)
        assertEquals(listOf(true, true, true, true, true, false, false), f.ev.map { it.ok })
        assertEquals(5, f.actual)
        assertEquals(900_000.0, f.ev[3].bajo, 0.5)
    }

    @Test fun cerrarElCicloPideAvanceNuevo() {
        val f = FasesFin.de(FasesFin.Datos(), salud, metas, emptyMap(), deudas, meses, hoy)
        val d2 = FasesFin.descender(FasesFin.contemplar(FasesFin.Datos(), "Aprendí a pagar primero la tarjeta", hoy), f.foto, hoy)
        assertEquals(2, d2.ciclo)
        assertEquals("Aprendí a pagar primero la tarjeta", d2.historia.single().cont?.t)
        val g = FasesFin.de(d2, salud, metas, emptyMap(), deudas, meses, hoy)
        assertTrue(g.ev[0].ok)               // el diagnóstico sigue vigente
        assertFalse(g.ev[1].ok)              // hace falta una meta nueva
        assertFalse(g.ev[3].ok && g.ev[3].bajo > 0)   // la deuda no ha bajado desde la foto
        assertFalse(g.ev[4].ok)              // la meta ya lograda no cuenta otra vez
        assertEquals(1, g.actual)
    }
}
