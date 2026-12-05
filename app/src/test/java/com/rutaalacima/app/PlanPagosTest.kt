package com.rutaalacima.app

import com.rutaalacima.app.ui.finanzas.PlanPagos
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PlanPagosTest {
    @Test fun leeLasFilasDeUnPlanDeBanco() {
        // El mismo formato de los planes de pagos de las financieras: cuota, fecha, tasa, capital, intereses, mora, cuota, saldo, seguro, otros, pago
        val l = PlanPagos.deTexto(listOf("Plan de pagos", "1 2025-01-08 - 12,00 % 1.000.000 500.000 0 1.500.000 49.000.000 20.000 0 1.520.000",
            "2 2025-02-08 - 12,00 % 1.010.000 490.000 0 1.500.000 47.990.000 19.600 400 1.520.000", "Capital 50.000.000"))
        assertEquals(2, l.size)
        assertEquals(1_000_000.0, l[0].cap, 0.0); assertEquals(500_000.0, l[0].int, 0.0); assertEquals(49_000_000.0, l[0].saldo, 0.0)
        assertEquals(1_520_000.0, l[0].pago, 0.0); assertEquals(20_000.0, l[0].seg, 0.0); assertEquals("2025-02-08", l[1].f)
    }
    @Test fun generaUnaAmortizacionFrancesa() {
        val l = PlanPagos.generar(12_000_000.0, 0.0, 12, LocalDate.parse("2026-01-15"), 0.0)
        assertEquals(12, l.size); assertEquals(1_000_000.0, l[0].pago, 0.0); assertEquals(0.0, l.last().saldo, 0.0); assertEquals("2026-12-15", l.last().f)
    }
}
