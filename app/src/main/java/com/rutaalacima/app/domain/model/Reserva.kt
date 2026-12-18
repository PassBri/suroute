package com.rutaalacima.app.domain.model

import java.time.LocalDate

/**
 * Reserva del año: lo que ya sabes que viene (igual que la web, RESERVA_CATS y mensualReserva en 63-bolsos.js, y el iPhone, Reserva.swift).
 * Cada gasto previsto tiene cuánto cuesta, cada cuánto se paga y lo que ya lleva apartado. La cuota del mes es lo que falta
 * (contado con lo que había al empezar el mes) dividido entre los meses que quedan hasta el pago, contando este. Sin IA.
 */
object Reserva {
    /** Una categoría: su clave, su ícono (Material), el bolsillo de gasto donde se anota el pago y cada cuánto se paga cada concepto común. */
    data class Cat(val k: String, val icono: String, val gasto: String, val cadas: List<Int>)

    val CATS = listOf(
        Cat("vehiculo", "directions_car", "transporte", listOf(12, 12, 12, 12, 6)),
        Cat("casa", "home", "hogar", listOf(12, 12, 12, 12)),
        Cat("educacion", "school", "educacion", listOf(6, 12, 12)),
        Cat("salud", "medical_services", "salud", listOf(6, 12, 12, 12)),
        Cat("impuestos", "account_balance", "otro", listOf(12, 12, 12, 12)),
        Cat("fechas", "celebration", "familia", listOf(12, 12, 12, 12)),
        Cat("vacaciones", "flight", "diversion", listOf(12, 12)),
        Cat("mascotas", "pets", "familia", listOf(12, 3)),
        Cat("tecnologia", "phone_iphone", "compras", listOf(12, 12, 12)),
        Cat("suscripciones", "subscriptions", "suscripciones", listOf(12, 12, 12)),
        Cat("imprevistos", "savings", "otro", listOf(0, 0)),
    )
    val CADAS = listOf(12, 6, 3, 1, 0)
    fun cat(k: String) = CATS.firstOrNull { it.k == k } ?: CATS.last()

    /** La categoría de un gasto viejo (sin categoría), por su nombre. */
    fun catPorNombre(n: String): String {
        val t = n.lowercase()
        return when {
            Regex("soat|tecno|carro|moto|veh|llanta").containsMatchIn(t) -> "vehiculo"
            Regex("predial|casa|hogar|arriendo|administra").containsMatchIn(t) -> "casa"
            Regex("matr|colegio|universidad|semestre|útiles|utiles").containsMatchIn(t) -> "educacion"
            Regex("salud|odonto|lentes|prepagada").containsMatchIn(t) -> "salud"
            Regex("renta|impuesto|pasaporte|licencia").containsMatchIn(t) -> "impuestos"
            Regex("navidad|regalo|cumple").containsMatchIn(t) -> "fechas"
            Regex("vacacion|viaje").containsMatchIn(t) -> "vacaciones"
            else -> "imprevistos"
        }
    }
    fun ym(hoy: LocalDate = LocalDate.now()) = "%04d-%02d".format(hoy.year, hoy.monthValue)
    /** Meses que faltan para el próximo pago (0 = este mes); null si es sin fecha. */
    fun falta(x: Cuentas.Anual, hoy: LocalDate = LocalDate.now()): Int? {
        if (x.cada == 0) return null
        val pagado = x.pg == ym(hoy)
        for (k in (if (pagado) 1 else 0)..12) { val mm = (hoy.monthValue - 1 + k) % 12 + 1; if (Math.floorMod(mm - x.mes, x.cada) == 0) return k }
        return 12
    }
    /** El mes del próximo pago (1–12), o null si es sin fecha. */
    fun mesPago(x: Cuentas.Anual, hoy: LocalDate = LocalDate.now()) = falta(x, hoy)?.let { (hoy.monthValue - 1 + it) % 12 + 1 }
    /** Lo ya apartado este mes. */
    fun esteMes(x: Cuentas.Anual, hoy: LocalDate = LocalDate.now()) = if (x.mm == ym(hoy)) x.mv else 0.0
    /** La cuota de este mes para tenerlo completo cuando llegue. */
    fun mensual(x: Cuentas.Anual, hoy: LocalDate = LocalDate.now()): Double {
        val resta = maxOf(0.0, x.m - (x.ah - esteMes(x, hoy))); if (resta <= 0) return 0.0
        if (x.ap > 0) return minOf(x.ap, resta)
        if (x.cada == 0) return minOf(resta, x.m / 12)
        val f = falta(x, hoy) ?: 0
        return resta / maxOf(1, if (x.pg == ym(hoy)) f else f + 1)
    }
    fun cuota(l: List<Cuentas.Anual>, hoy: LocalDate = LocalDate.now()) = Math.round(l.sumOf { mensual(it, hoy) } * 100) / 100.0
    /** Apartar (suma a lo apartado y a lo de este mes) o pagar (resta de lo apartado; el próximo pago se cuenta desde este mes). */
    fun mover(x: Cuentas.Anual, monto: Double, pagar: Boolean, hoy: LocalDate = LocalDate.now()): Cuentas.Anual =
        if (pagar) x.copy(ah = maxOf(0.0, x.ah - monto), pg = ym(hoy), mm = "", mv = 0.0,
            m = if (x.cada > 0) Math.round(monto * 100) / 100.0 else x.m, mes = if (x.cada > 0) hoy.monthValue else x.mes)
        else x.copy(ah = x.ah + monto, mm = ym(hoy), mv = esteMes(x, hoy) + monto)
}
