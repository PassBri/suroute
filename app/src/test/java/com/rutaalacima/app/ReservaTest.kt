package com.rutaalacima.app

import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Reserva
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Las mismas cuentas que la web (mensualReserva en 63-bolsos.js). */
class ReservaTest {
    private val dic = LocalDate.of(2026, 12, 17)

    @Test fun laCuotaLlegaATiempo() {
        val soat = Cuentas.Anual("a1", "SOAT", 1_200_000.0, 3)
        assertEquals(3, Reserva.falta(soat, dic))
        assertEquals(300_000.0, Reserva.mensual(soat, dic), 0.01)          // diciembre, enero, febrero y marzo
        val predial = Cuentas.Anual("a2", "Predial", 900_000.0, 6, "casa")
        assertEquals(900_000.0 / 7, Reserva.mensual(predial, dic), 0.01)
    }

    @Test fun loApartadoEsteMesNoCambiaLaCuota() {
        val soat = Reserva.mover(Cuentas.Anual("a1", "SOAT", 1_200_000.0, 3), 300_000.0, pagar = false, hoy = dic)
        assertEquals(300_000.0, soat.ah, 0.01)
        assertEquals(300_000.0, Reserva.mensual(soat, dic), 0.01)
        assertEquals(300_000.0, Reserva.mensual(soat, dic.plusMonths(1)), 0.01)          // enero: 900.000 en 3 meses, la cuota no cambia
    }

    @Test fun alPagarSeCuentaDesdeEseMes() {
        val pagado = Reserva.mover(Cuentas.Anual("a1", "SOAT", 1_200_000.0, 3, ah = 1_200_000.0), 1_250_000.0, pagar = true, hoy = dic)
        assertEquals(0.0, pagado.ah, 0.01)
        assertEquals(12, pagado.mes)
        assertEquals(12, Reserva.falta(pagado, dic))
        assertEquals(1_250_000.0 / 12, Reserva.mensual(pagado, dic), 0.01)
    }

    @Test fun losImprevistosVanConAporteFijo() {
        val x = Cuentas.Anual("a3", "Imprevistos", 2_000_000.0, 12, "imprevistos", cada = 0, ap = 150_000.0)
        assertEquals(null, Reserva.falta(x, dic))
        assertEquals(150_000.0, Reserva.mensual(x, dic), 0.01)
    }
}
