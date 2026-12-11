package com.rutaalacima.app.domain.model

import java.text.Normalizer
import java.time.LocalDate

/**
 * Detector de fugas: dónde se escapa el dinero con lo que la persona ya anotó en los últimos 3 meses.
 * Las mismas reglas que la web (web/js/69-fugas.js) y el iPhone (Fugas.swift). Solo es fuga lo que se puede recortar:
 * nada de la mochila verde (hogar, mercado, transporte, salud, educación, familia, deudas) ni lo que por su nombre es
 * esencial u obligatorio (arriendo, mercado, servicios, impuestos y retenciones, aportes, seguros, cuotas de créditos…).
 * Topes, intereses y estilo de vida van aparte: son cifras para decidir, no fugas, y no suman al total.
 */
object Fugas {
    enum class Tipo { COMISION, HORMIGA, SUSCRIPCION, RECURRENTE, DUPLICADO, TOPE, ALZA, INTERES, ESTILO }

    /**
     * Un hallazgo. [nombre]: el concepto anotado (vacío si no hay); [cat]: el bolsillo; [veces]: cuántas veces
     * (hormiga al mes, meses de un recurrente, repeticiones de un duplicado); [ref] y [ahora]: el tope o el
     * promedio y lo que va del mes; [tasa]: la E.A. de una deuda.
     */
    data class Hallazgo(
        val tipo: Tipo, val nombre: String, val cat: String, val mensual: Double, val confianza: String,
        val unaVez: Boolean = false, val fecha: String? = null, val veces: Int = 0,
        val ref: Double = 0.0, val ahora: Double = 0.0, val tasa: Double = 0.0, val deuda: String? = null,
    ) {
        var prioridad: String = "baja"; internal set
        val anual get() = if (unaVez) mensual else mensual * 12
        /** Un pago que se repite pero que por su nombre o su bolsillo es esencial u obligatorio (arriendo, mercado…). */
        var excluido: Boolean = false; internal set
        /** Si cuenta como fuga: lo que la persona marcó en la lista o, si no marcó nada, la regla (topes, intereses,
         *  estilo de vida y lo esencial no cuentan). Lo que no es fuga va aparte y no suma al total. */
        var esFuga: Boolean = true; internal set
        val aparte get() = !esFuga
        /** La llave con que se guarda lo que la persona marcó (igual en la web y el iPhone). */
        val clave get() = when (tipo) {
            Tipo.SUSCRIPCION, Tipo.RECURRENTE -> "r:" + norm(nombre).ifEmpty { cat }
            Tipo.TOPE -> "t:$cat"; Tipo.ALZA -> "a:$cat"; Tipo.INTERES -> "i:" + (deuda ?: norm(nombre))
            Tipo.HORMIGA -> "h"; Tipo.COMISION -> "c"; Tipo.ESTILO -> "e"
            Tipo.DUPLICADO -> "d:$fecha:" + norm(nombre).ifEmpty { cat }
        }
    }

    /** Lo que la persona marcó como fuga (true) o como no fuga (false), por la llave de cada hallazgo (fin#fugasmarca). */
    fun leerMarcas(v: String?): Map<String, Boolean> = if (v.isNullOrBlank()) emptyMap() else runCatching {
        kotlinx.serialization.json.Json.decodeFromString(kotlinx.serialization.serializer<Map<String, Boolean>>(), v)
    }.getOrDefault(emptyMap())
    fun escribirMarcas(m: Map<String, Boolean>): String = if (m.isEmpty()) "" else kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.serializer<Map<String, Boolean>>(), m)

    data class Resultado(val hallazgos: List<Hallazgo>, val mensual: Double, val ingMes: Double, val meses: Int, val umbral: Double) {
        val anual get() = mensual * 12
    }

    private val NO_FUGA = setOf("salud", "educacion", "deudas")
    /** Lo que por su nombre es esencial u obligatorio: nunca es fuga (aunque esté en un bolsillo variable). */
    val ESENCIAL = Regex("arriendo|alquiler|\\bapto\\b|apartamento|vivienda|hipoteca|administraci|mercado|supermercado|\\bmama\\b|\\bpapa\\b|mensualidad|aporte|fondo|pension|\\beps\\b|" +
        "salud|medic|seguro|poliza|funera|exequi|previsi|impuesto|retefuente|retencion|predial|\\bdian\\b|colegio|universidad|matricula|pension|" +
        "credito|prestamo|libranza|financiera|cuota|\\bagua\\b|\\bluz\\b|energia|\\bgas\\b|internet|telefon|acueducto|servicio")
    fun esencial(vararg textos: String) = textos.any { ESENCIAL.containsMatchIn(norm(it)) }
    private val COMISION = Regex("comisi|cuota de manejo|4 ?x ?1000|gmf|gravamen|manejo de tarjeta", RegexOption.IGNORE_CASE)
    fun norm(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase().replace(Regex("\\s+"), " ").trim()

    private data class G(val x: Cuentas.Mov, val f: String) { val ym = f.take(7); val llave = x.id + f }

    fun de(dias: Map<String, List<Cuentas.Mov>>, propias: Map<String, List<Cuentas.Propia>>, topes: Map<String, Double>,
           deudas: List<Deudas.Hoy>, hoy: LocalDate = LocalDate.now(), marcas: Map<String, Boolean> = emptyMap()): Resultado {
        val meses = listOf(2L, 1L, 0L).map { hoy.withDayOfMonth(1).minusMonths(it).toString().take(7) }
        val mesHoy = meses[2]; val hoyS = hoy.toString()
        val movs = dias.filterKeys { it.take(7) in meses && it <= hoyS }.flatMap { (f, xs) -> xs.filter { !it.prog }.map { G(it, f) } }
        val gastos = movs.filter { it.x.t == "gas" && it.x.m > 0 && it.x.c !in NO_FUGA }
        val ingMes = meses.map { m -> movs.filter { it.x.t == "ing" && it.ym == m }.sumOf { it.x.m } }.filter { it > 0 }.let { if (it.isEmpty()) 0.0 else it.average() }
        val verde = { c: String -> Cuentas.mochila(Cuentas.Mov("", "gas", 0.0, c), propias) == Cuentas.Mochila.VERDE }
        val nomCat = { c: String -> propias["gas"]?.firstOrNull { it.c == c }?.n ?: c }
        // Lo que se puede recortar: fuera de la mochila verde y sin nombre de algo esencial u obligatorio
        val recortable = { g: G -> !verde(g.x.c) && !esencial(g.x.n, nomCat(g.x.c)) }
        val out = mutableListOf<Hallazgo>()
        val usados = mutableSetOf<String>()
        val umbral = if (ingMes > 0) ingMes * 0.01 else 20000.0

        // 1. Comisiones bancarias (cuota de manejo, 4×1000)
        val com = gastos.filter { COMISION.containsMatchIn(it.x.n) }
        if (com.isNotEmpty()) { com.forEach { usados += it.llave }; out += Hallazgo(Tipo.COMISION, "", "", com.sumOf { it.x.m } / com.map { it.ym }.toSet().size, "alta") }

        // 2. Hormiga: lo anotado como «hormiga» siempre cuenta; si no, 4 o más gastos pequeños en un mes (un hábito semanal), fuera de lo esencial
        val hormiga = gastos.filter { it.llave !in usados && it.x.fx == null && (it.x.c == "hormiga" || it.x.m <= umbral) && recortable(it) }
        val conHormiga = meses.map { m -> hormiga.filter { it.ym == m } }.filter { xs -> xs.size >= 4 || xs.any { it.x.c == "hormiga" } }
        if (conHormiga.isNotEmpty()) {
            conHormiga.flatten().forEach { usados += it.llave }
            out += Hallazgo(Tipo.HORMIGA, "", "hormiga", conHormiga.map { xs -> xs.sumOf { it.x.m } }.average(), if (conHormiga.size >= 2) "alta" else "media",
                veces = Math.round(conHormiga.map { it.size }.average()).toInt(), ref = umbral)
        }

        // 3. Recurrentes y suscripciones: el mismo gasto 1 o 2 veces al mes, en 2 o más meses, con monto parecido (±20 %)
        val grupos = linkedMapOf<String, MutableList<G>>()
        // (también lo esencial, marcado como excluido: la persona puede decidir en la lista que sí es fuga)
        gastos.filter { it.llave !in usados }.forEach { g ->
            val k = norm(g.x.n).takeIf { it.isNotEmpty() }?.let { "n:$it" } ?: if (g.x.c == "suscripciones") "cat:suscripciones" else null
            if (k != null) grupos.getOrPut(k) { mutableListOf() } += g
        }
        grupos.values.forEach { xs ->
            val conMes = meses.map { m -> xs.filter { it.ym == m } }.filter { it.isNotEmpty() }
            if (conMes.size < 2 || conMes.any { it.size > 2 }) return@forEach
            // Un posible duplicado del mismo día no cambia el monto del mes
            val porMes = conMes.map { v -> v.associateBy({ "${it.f}|${it.x.m}" }, { it.x.m }).values.sum() }
            val prom = porMes.average()
            if (!porMes.all { kotlin.math.abs(it - prom) <= prom * 0.2 }) return@forEach
            xs.forEach { usados += it.llave }
            val sus = xs.any { it.x.c == "suscripciones" || it.x.fx != null }
            out += Hallazgo(if (sus) Tipo.SUSCRIPCION else Tipo.RECURRENTE, xs[0].x.n.trim(), xs[0].x.c, prom, if (porMes.size == 3) "alta" else "media", veces = porMes.size)
                .also { h -> h.excluido = xs.none { recortable(it) } }
        }

        // 4. Posibles duplicados: mismo día, mismo monto y mismo nombre o bolsillo (se recupera una sola vez)
        val vistos = linkedMapOf<String, MutableList<G>>()
        movs.filter { it.x.t == "gas" && it.x.fx == null }.forEach { g -> vistos.getOrPut("${g.f}|${g.x.m}|${norm(g.x.n).ifEmpty { g.x.c }}") { mutableListOf() } += g }
        vistos.values.filter { it.size > 1 }.forEach { xs ->
            out += Hallazgo(Tipo.DUPLICADO, xs[0].x.n.trim(), xs[0].x.c, xs[0].x.m * (xs.size - 1), "baja", unaVez = true, fecha = xs[0].f, veces = xs.size, ref = xs[0].x.m)
        }

        // 5. Topes superados este mes y 6. alzas frente a los 2 meses anteriores (sin lo ya contado)
        val libres = gastos.filter { it.llave !in usados }
        fun porCat(c: String, m: String, xs: List<G> = gastos) = xs.filter { it.x.c == c && it.ym == m }.sumOf { it.x.m }
        val conTope = mutableSetOf<String>()
        topes.filterKeys { it.startsWith("gas:") }.forEach { (k, tope) ->
            val c = k.removePrefix("gas:"); val ahora = porCat(c, mesHoy)
            if (tope > 0 && ahora > tope) { conTope += c; out += Hallazgo(Tipo.TOPE, "", c, ahora - tope, "alta", ref = tope, ahora = ahora) }
        }
        libres.map { it.x.c }.distinct().filter { it !in conTope && !verde(it) && !esencial(nomCat(it)) }.forEach { c ->
            val ahora = porCat(c, mesHoy, libres)
            val antes = listOf(porCat(c, meses[0], libres), porCat(c, meses[1], libres)).filter { it > 0 }
            if (antes.isEmpty()) return@forEach
            val prom = antes.average(); val dif = ahora - prom
            if (ahora > prom * 1.3 && dif >= maxOf(umbral * 2, 30000.0)) out += Hallazgo(Tipo.ALZA, "", c, dif, if (antes.size == 2) "media" else "baja", ref = prom, ahora = ahora)
        }

        // 7. Estilo de vida: el gasto del último mes completo creció mucho más que el ingreso frente al mes anterior
        run {
            fun gMes(m: String) = gastos.filter { it.ym == m }.sumOf { it.x.m }
            fun iMes(m: String) = movs.filter { it.x.t == "ing" && it.ym == m }.sumOf { it.x.m }
            val g0 = gMes(meses[0]); val g1 = gMes(meses[1]); val i0 = iMes(meses[0]); val i1 = iMes(meses[1])
            if (g0 > 0 && g1 > g0 * 1.15 && i0 > 0 && (g1 / g0 - 1) > (i1 / i0 - 1) + 0.1 && g1 - g0 >= maxOf(umbral * 3, 50000.0))
                out += Hallazgo(Tipo.ESTILO, "", "", g1 - g0, "baja", veces = Math.round((g1 / g0 - 1) * 100).toInt(), ahora = g1)
        }

        // Intereses de las deudas (la tasa E.A. convertida a mensual)
        deudas.filter { it.actual > 0 && it.deuda.tasa > 0 }.forEach { d ->
            val i = d.actual * Deudas.tasaMes(d.deuda.tasa)
            if (i >= 1000) out += Hallazgo(Tipo.INTERES, d.deuda.nombre, "", i, "alta", tasa = d.deuda.tasa, deuda = d.deuda.id)
        }

        // Qué cuenta como fuga: lo que la persona marcó manda sobre la regla
        out.forEach { x -> x.esFuga = marcas[x.clave] ?: (!x.excluido && x.tipo != Tipo.TOPE && x.tipo != Tipo.INTERES && x.tipo != Tipo.ESTILO) }

        // Prioridad: el peso al año frente al ingreso del año
        val base = (ingMes * 12).takeIf { it > 0 } ?: 1.0
        out.forEach { x -> val p = x.anual / base; x.prioridad = if (x.tipo == Tipo.DUPLICADO) "media" else if (p >= 0.03) "alta" else if (p >= 0.01) "media" else "baja" }
        val orden = mapOf("alta" to 0, "media" to 1, "baja" to 2)
        val lista = out.sortedWith(compareBy<Hallazgo> { orden[it.prioridad] }.thenByDescending { it.anual })
        val nMeses = movs.map { it.ym }.toSet().size
        return Resultado(lista, lista.filter { !it.unaVez && !it.aparte }.sumOf { it.mensual }, ingMes, nMeses, umbral)
    }

    /** Plan de 30 días: las tres fugas que más pesan, una por semana; la semana siguiente, medir. */
    fun plan30(h: List<Hallazgo>): List<Hallazgo> = h.filter { !it.unaVez && !it.aparte }.take(3)
}
