package com.rutaalacima.app.domain.model

/**
 * Tu sistema de reparto (igual que la web, 71b-topes.js, e iPhone, TopesPlan.swift): cinco formas de repartir lo que
 * recibes entre las tres mochilas, según la situación de la persona. Todo por reglas fijas, sin IA. Se guarda en fin#sistema.
 */
object SistemaReparto {
    const val CLAVE = "fin#sistema"
    /** [clave, verde (necesidades), amarilla (gustos), roja (ahorro, inversión y abonos extra)] */
    data class Sistema(val k: String, val verde: Double, val amarilla: Double, val roja: Double) {
        val reparto get() = "${Math.round(verde * 100)}/${Math.round(amarilla * 100)}/${Math.round(roja * 100)}"
    }
    val TODOS = listOf(Sistema("rescate", 0.8, 0.05, 0.15), Sistema("arranque", 0.7, 0.2, 0.1), Sistema("equilibrio", 0.5, 0.3, 0.2),
        Sistema("acelerador", 0.5, 0.2, 0.3), Sistema("libertad", 0.4, 0.1, 0.5))
    /** El motivo de la sugerencia: "deficit", "cara", "fondo" (con los meses), "fijos", "deudas", "libre" o "acel". */
    data class Sugerencia(val k: String, val porque: String, val meses: Double = 0.0)
    /**
     * Rescate si sale más de lo que entra o hay deudas de consumo con interés del 20 % o más; Arranque si el fondo cubre
     * menos de 3 meses o lo necesario pasa del 60 %; Equilibrio si quedan deudas de consumo; Libertad con fondo de 6 meses
     * y necesidades bajo el 40 %; si no, Acelerador.
     */
    fun sugerido(recibes: Double, proyGastos: Double, verde: Double, fondoMeses: Double, deudasMalas: Int, deudaCara: Boolean): Sugerencia = when {
        recibes > 0 && (proyGastos > recibes || deudaCara) -> Sugerencia("rescate", if (proyGastos > recibes) "deficit" else "cara")
        fondoMeses < 3 || (recibes > 0 && verde / recibes > 0.6) -> Sugerencia("arranque", if (fondoMeses < 3) "fondo" else "fijos", fondoMeses)
        deudasMalas > 0 -> Sugerencia("equilibrio", "deudas")
        fondoMeses >= 6 && recibes > 0 && verde / recibes < 0.4 -> Sugerencia("libertad", "libre")
        else -> Sugerencia("acelerador", "acel")
    }
    fun de(k: String?) = TODOS.firstOrNull { it.k == k }
    /** El tope de cada bolsillo: el total de su mochila repartido según su peso (proyección o promedio), en miles. */
    fun repartir(total: Double, pesos: Map<String, Double>): Map<String, Double> {
        val base = pesos.values.sumOf { it.coerceAtLeast(1.0) }
        return pesos.mapValues { (_, p) -> Math.round(total * p.coerceAtLeast(1.0) / base / 1000.0) * 1000.0 }
    }
}
