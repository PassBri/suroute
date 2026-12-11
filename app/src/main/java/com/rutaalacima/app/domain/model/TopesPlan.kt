package com.rutaalacima.app.domain.model

import java.time.LocalDate

/**
 * Topes del mes (fase 2, Preparación): programar el tope de cada bolsillo con lo que la persona recibe y la proyección
 * de sus gastos. Las mismas reglas que la web (web/js/71b-topes.js) y el iPhone (TopesPlan.swift).
 *  · Lo que recibes: la meta de ingresos del mes ("ing:*" en los topes) o, si no hay, el promedio de los 3 meses anteriores.
 *  · Proyección de cada bolsillo: lo que llevas más lo programado (fijos de los días que vienen) o, si es mayor, tu promedio.
 *  · Queda por asignar = lo que recibes − topes de gastos − metas de ahorro, inversión y dar (base cero).
 *  · Las primas (bolsillo «extra») no cuentan como sueldo: van aparte. Si el ingreso normal sube mucho sin marcar, se
 *    pregunta si es una prima. Si los topes pasan lo que se recibe en un mes normal, se avisa con los que más pesan.
 */
object TopesPlan {
    /** El bolsillo de ingreso de las primas y demás ingresos extraordinarios. */
    const val EXTRA = "extra"
    data class Ing(val c: String, val meta: Double, val prom: Double, val va: Double)
    data class Fila(val c: String, val va: Double, val programado: Double, val prom: Double, val proy: Double, val tope: Double) {
        val pasa get() = tope > 0 && proy > tope
    }
    data class Resultado(val ym: String, val dia: Int, val diasMes: Int, val ingresos: List<Ing>, val metaIng: Double, val promIng: Double, val recibes: Double,
                         val filas: List<Fila>, val topes: Double, val metas: Double, val proyGastos: Double, val meses: Int,
                         val extraMes: Double = 0.0, val posibleExtra: Double = 0.0) {
        val queda get() = recibes - topes - metas
        val libre get() = recibes - proyGastos - metas
        /** Lo que los topes pasan de lo que se recibe en un mes normal (0 si no lo pasan). */
        val exceso get() = if (recibes > 0 && topes > recibes) topes - recibes else 0.0
        val pesados get() = filas.filter { it.tope > 0 }.sortedByDescending { it.tope }.take(3)
    }

    fun de(dias: Map<String, List<Cuentas.Mov>>, catsIng: List<String>, catsGas: List<String>, topes: Map<String, Double>, hoy: LocalDate = LocalDate.now()): Resultado {
        val ym = hoy.toString().take(7); val hoyS = hoy.toString()
        val previos = listOf(3L, 2L, 1L).map { hoy.withDayOfMonth(1).minusMonths(it).toString().take(7) }
        fun del(pref: String, filtro: (String) -> Boolean = { true }) = dias.filterKeys { it.startsWith(pref) && filtro(it) }.values.flatten()
        fun suma(xs: List<Cuentas.Mov>, t: String, c: String? = null) = xs.filter { it.t == t && (c == null || it.c == c) }.sumOf { it.m }
        val llevas = del(ym) { it <= hoyS }.filter { !it.prog }; val vienen = del(ym) { it > hoyS }
        val ant = previos.map { del(it) }.filter { it.isNotEmpty() }
        fun prom(t: String, c: String) = if (ant.isEmpty()) 0.0 else ant.sumOf { suma(it, t, c) } / ant.size
        val ingresos = catsIng.filter { it != EXTRA }.map { c -> Ing(c, topes["ing:$c"] ?: 0.0, Math.round(prom("ing", c)).toDouble(), suma(llevas, "ing", c)) }
        val metaIng = ingresos.sumOf { it.meta }; val promIng = ingresos.sumOf { it.prom }
        val extraMes = suma(llevas, "ing", EXTRA); val vaNormal = ingresos.sumOf { it.va }
        val recibes = metaIng.takeIf { it > 0 } ?: promIng.takeIf { it > 0 } ?: vaNormal
        val posibleExtra = if (extraMes == 0.0 && promIng > 0 && vaNormal > promIng * 1.3) Math.round(vaNormal - promIng).toDouble() else 0.0
        val filas = catsGas.map { c ->
            val va = suma(llevas, "gas", c); val prog = suma(vienen, "gas", c); val p = prom("gas", c)
            Fila(c, Math.round(va).toDouble(), Math.round(prog).toDouble(), Math.round(p).toDouble(), Math.round(maxOf(va + prog, p)).toDouble(), topes["gas:$c"] ?: 0.0)
        }.filter { it.va > 0 || it.prom > 0 || it.tope > 0 || it.programado > 0 }
        val metas = topes.filterKeys { k -> listOf("aho:", "inv:", "gen:").any { k.startsWith(it) } }.values.sum()
        return Resultado(ym, hoy.dayOfMonth, hoy.lengthOfMonth(), ingresos, metaIng, promIng, recibes, filas, filas.sumOf { it.tope }, metas, filas.sumOf { it.proy }, ant.size,
            Math.round(extraMes).toDouble(), posibleExtra)
    }
}
