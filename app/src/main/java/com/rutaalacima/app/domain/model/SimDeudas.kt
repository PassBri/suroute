package com.rutaalacima.app.domain.model

/**
 * Salir de deudas: comparador de métodos y simulador «¿Y si…?» (igual que la web, web/js/70-deudas-sim.js, e iPhone).
 * Simular no guarda nada. En las simulaciones lo que la persona paga cada mes no baja: si una deuda se cierra
 * o la cuota nueva es menor, la diferencia pasa a las demás deudas.
 */
object SimDeudas {
    /** La cuota que se libera en los primeros 12 meses: los mínimos de las deudas que ya terminaste. */
    fun libera12(p: Deudas.Plan, lista: List<Deudas.Hoy>): Double =
        lista.filter { it.actual > 0 && (p.fin[it.deuda.id] ?: Int.MAX_VALUE) <= 12 }.sumOf { it.deuda.minimo }

    /** Un abono único hoy a una deuda (prima, cesantías…). */
    fun abono(lista: List<Deudas.Hoy>, metodo: String, extra: Double, id: String, monto: Double): Deudas.Plan {
        val x = lista.firstOrNull { it.deuda.id == id } ?: return Deudas.plan(lista, metodo, extra)
        val abona = monto.coerceIn(0.0, x.actual)
        val queda = x.actual - abona
        val nueva = lista.map { if (it.deuda.id == id) it.copy(pagado = it.pagado + abona) else it }
        return Deudas.plan(nueva, metodo, extra + if (queda <= 0.005) x.deuda.minimo else 0.0)
    }

    data class Cartera(val plan: Deudas.Plan, val cuota: Double, val antes: Double, val saldo: Double)

    /** Compra de cartera o refinanciación: unir [ids] en una deuda nueva con otra tasa E.A., plazo y costo de entrada. */
    fun cartera(lista: List<Deudas.Hoy>, metodo: String, extra: Double, ids: Set<String>, tasa: Double, plazo: Int, costo: Double): Cartera {
        val unir = lista.filter { it.deuda.id in ids && it.actual > 0 }
        val saldo = unir.sumOf { it.actual } + costo
        val cuota = Deudas.cuotaPara(saldo, plazo, tasa) ?: 0.0
        val antes = unir.sumOf { it.deuda.minimo }
        val nueva = Deudas.Hoy(Deudas.Deuda("_cartera", "", saldo, tasa, cuota), 0.0)
        val plan = Deudas.plan(lista.filter { it.deuda.id !in ids } + nueva, metodo, (extra + antes - cuota).coerceAtLeast(0.0))
        return Cartera(plan, cuota, antes, saldo)
    }
}
