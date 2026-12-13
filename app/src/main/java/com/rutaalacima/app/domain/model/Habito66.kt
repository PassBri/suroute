package com.rutaalacima.app.domain.model

import java.time.LocalDate

/**
 * El camino de 66 días (igual que la web, 75-habito66.js, e iPhone, Habito66.swift).
 * Base: Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W. y Wardle, J. (2010). How are habits formed: Modelling habit
 * formation in the real world. European Journal of Social Psychology, 40(6), 998–1009. Mediana de 66 días para que una
 * conducta diaria se vuelva automática (entre 18 y 254); fallar un día no cambió el resultado. Por eso se cuentan los días
 * cumplidos, sin rachas que se rompan. Todo por reglas fijas, sin IA.
 */
object Habito66 {
    const val DIAS = 66
    /** Desde qué día empieza cada etapa: Sendero, Ladera, Cresta y Cumbre. */
    val ETAPAS = listOf(0, 21, 44, 66)

    data class Camino(val n: Int, val etapa: Int, val falta: Int, val pct: Float)

    fun camino(dias: Collection<LocalDate>): Camino {
        val n = dias.toSet().size
        val e = ETAPAS.indexOfLast { n >= it }.coerceAtLeast(0)
        return Camino(n, e, (DIAS - n).coerceAtLeast(0), (n.toFloat() / DIAS).coerceAtMost(1f))
    }

    /** Los días (del último año) en que cada hábito de Vida saludable se cumplió del todo. */
    fun cumplidosBien(dias: Map<LocalDate, Bienestar.Dia>, agua: Map<LocalDate, Int>, hoy: LocalDate): Map<String, Camino> {
        val r = Bienestar.PILARES.associateWith { mutableListOf<LocalDate>() }
        for (i in 0 until 366) {
            val f = hoy.minusDays(i.toLong())
            val d = dias[f]; val a = agua[f] ?: 0
            if (d == null && a == 0) continue
            val p = Bienestar.pilares(d ?: Bienestar.Dia(), a)
            for ((k, l) in r) if ((p[k] ?: -1.0) >= 0.99) l.add(f)
        }
        return r.mapValues { camino(it.value) }
    }

    // ------------------------------------------------------------ El frasco
    const val FRASCO_META = "frasco66"
    const val FRASCO_CLAVE = "fin#frasco"
    val FRASCO_MONTOS = listOf(1000.0, 2000.0, 5000.0, 10000.0, 20000.0)

    fun frascoMonto(v: String?): Double = v?.let { Regex("\"m\"\\s*:\\s*([0-9.]+)").find(it)?.groupValues?.get(1)?.toDoubleOrNull() } ?: 0.0
    fun frascoEscribir(m: Double, antes: String?): String {
        val inicio = antes?.let { Regex("\"inicio\"\\s*:\\s*\"([0-9-]+)\"").find(it)?.groupValues?.get(1) } ?: LocalDate.now().toString()
        return "{\"m\":${m.toLong()},\"inicio\":\"$inicio\"}"
    }

    data class Frasco(val camino: Camino, val total: Double, val hoy: Boolean, val ultimos: List<Pair<LocalDate, Boolean>>)

    /** Lo que hay en el frasco: los ahorros con la marca del frasco hasta hoy. */
    fun frasco(dias: Map<String, List<Cuentas.Mov>>, hoy: LocalDate): Frasco {
        val porDia = mutableMapOf<LocalDate, Double>()
        for ((f, xs) in dias) {
            val d = runCatching { LocalDate.parse(f) }.getOrNull() ?: continue
            if (d.isAfter(hoy)) continue
            val m = xs.filter { it.meta == FRASCO_META && it.t == "aho" }.sumOf { it.m }
            if (m > 0) porDia[d] = m
        }
        return Frasco(camino(porDia.keys), porDia.values.sum(), porDia.containsKey(hoy),
            (13 downTo 0).map { hoy.minusDays(it.toLong()) }.map { it to porDia.containsKey(it) })
    }
}
