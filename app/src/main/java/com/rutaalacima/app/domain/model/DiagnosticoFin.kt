package com.rutaalacima.app.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Diagnóstico de salud financiera automático (igual que web/js/59-diagnostico.js y 60-estrategias.js).
 * Con los datos de la persona arma: rúbrica de 4 dimensiones × 4 niveles, etapa del ascenso (8 campamentos),
 * diagnóstico escrito por dimensión, alertas, las tres mochilas frente al 50/30/20, categorías con topes, tendencia
 * y estabilidad, pruebas de resistencia, costo de las deudas, metas, plan de acción con estrategias, ruta en el
 * tiempo (hitos, patrimonio en dos escenarios, escalones de libertad), compromisos, confiabilidad y glosario.
 * Los textos vienen de assets/diagnostico/<idioma>.json (los mismos para iPhone); {variables} se llenan aquí.
 */
object DiagnosticoFin {
    /** Textos del diagnóstico en un idioma. [lib] reemplaza estrategias/compromisos/estres si la moderación los editó. */
    class Textos(private val o: JsonObject) {
        fun s(vararg ruta: String): String { var e: JsonElement? = o; ruta.forEach { k -> e = (e as? JsonObject)?.get(k) }; return (e as? JsonPrimitive)?.contentOrNull ?: ruta.last() }
        fun ui(k: String) = s("ui", k)
        fun lista(k: String): List<String> = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        fun obj(k: String): JsonObject? = o[k] as? JsonObject
        fun arr(k: String): JsonArray = (o[k] as? JsonArray) ?: JsonArray(emptyList())
        fun con(k: String, v: JsonArray) = Textos(JsonObject(o + (k to v)))
        companion object { fun de(texto: String) = Textos(Json.parseToJsonElement(texto).jsonObject) }
    }

    data class Dim(val k: String, val t: String, val q: String, val desc: List<String>, val p: Int, val idx: Int)
    data class Etapa(val t: String, val a: String, val hecha: Boolean, val ahora: Boolean, val sugerida: Boolean = false)
    data class Moch(val k: String, val nombre: String, val v: Double, val ideal: Double, val ok: Boolean, val txt: String)
    data class Cat(val nombre: String, val mes: Double, val pctIng: Double, val tope: Double?, val alto: Boolean, val txt: String)
    data class Tend(val nombre: String, val v: Double?, val subeBien: Boolean)
    data class Estres(val titulo: String, val txt: String, val estado: Salud.Estado)
    data class FilaDeuda(val nombre: String, val buena: Boolean, val saldo: Double, val tasa: Double, val cuota: Double, val intMes: Double, val libreEn: String?)
    data class InfoDeudas(val total: Double, val intMes: Double, val intPct: Double, val cara: String?, val caraTasa: Double, val filas: List<FilaDeuda>, val nota: String)
    data class FilaMeta(val nombre: String, val avance: Double, val aporte: String, val estado: String)
    data class Estrategia(val titulo: String, val dim: String, val por: String, val pasos: List<String>, val mide: String, val fuente: String, val rub: String = "", val compromiso: String = "", val k: String = "", val id: String = "")
    /** Los escalones de una dimensión de la rúbrica: su nivel hoy y los criterios de cada nivel que le falta. */
    data class GrupoEsc(val t: String, val idx: Int, val p: Int, val pasos: List<Pair<Int, List<Escalon>>>, val k: String = "")
    data class Hito(val fecha: String, val txt: String, val cuando: String)
    data class Escenario(val nombre: String, val igual: Double, val plan: Double)
    data class Escalon(val t: String, val mes: String, val cap: String, val ok: Boolean, val ritmo: String = "", val plan: String = "", val nota: String = "")
    data class Compromiso(val texto: String, val frec: String, val meta: String)
    data class Resultado(
        val isf: Int, val nivel: Int, val resumen: String, val dims: List<Dim>, val etapas: List<Etapa>, val porDim: List<Pair<String, String>>,
        /** Claves de los indicadores en meta (la pantalla pone su nombre). */
        val fortalezas: List<String>, val alertas: List<String>, val mochilas: List<Moch>, val cats: List<Cat>, val tendencia: List<Tend>?, val estabilidad: String,
        val estres: List<Estres>, val deudas: InfoDeudas?, val metas: List<FilaMeta>, val metasNota: String, val plan: List<Pair<String, List<Estrategia>>>,
        val hitos: List<Hito>, val netoHoy: Double, val escenarios: List<Escenario>, val escalonesAyuda: String, val escalones: List<Escalon>,
        val compromisos: List<Compromiso>, val revision: String, val confianza: String, val glosario: List<Pair<String, String>>, val metodo: String,
        val escGrupos: List<GrupoEsc> = emptyList(), val cumbre: List<Escalon> = emptyList(), val rubAyuda: String = "", val cumbreAyuda: String = "",
    )

    private fun lin(v: Double?, malo: Double, bueno: Double): Double? = when {
        v == null || v.isNaN() -> null
        v.isInfinite() -> if (bueno > malo) 1.0 else 0.0
        else -> ((v - malo) / (bueno - malo)).coerceIn(0.0, 1.0)
    }
    private fun prom(xs: List<Double?>): Double? = xs.filterNotNull().takeIf { it.isNotEmpty() }?.average()
    private fun llenar(t: String, vars: Map<String, String>) = Regex("\\{(\\w+)\\}").replace(t) { vars[it.groupValues[1]] ?: it.value }

    /**
     * @param r la salud del periodo; @param meses los meses del periodo ("aaaa-mm") con su suma; @param todos todas las sumas por día
     * (para saber qué días tienen algo anotado); @param plata da formato a la plata; @param mesTxt "marzo de 2028" dentro de k meses;
     * @param fechaTxt la fecha dentro de n días; @param nombreCat nombre de una categoría (tipo, código).
     */
    /** Las cinco dimensiones de la rúbrica como (puntos, nivel 0 Sólida … 3 Vulnerable), en orden gastar, ahorrar, deber, crecer y dar.
     *  El Índice de Salud Financiera es su promedio (Salud.de lo llama), así el número, el nivel y cada «Estás aquí» dicen lo mismo. */
    fun dimsP(r: Salud.Resultado, deudas: List<Deudas.Hoy>, metas: List<MetasFin.Hoy>): List<Pair<Int, Int>> {
        val s = r.suma; if (s.ing <= 0) return emptyList()
        fun ind(k: String) = r.indicadores.firstOrNull { it.clave == k }?.valor
        val verde = (s.mochilas[Cuentas.Mochila.VERDE] ?: 0.0) / s.ing; val amarilla = (s.mochilas[Cuentas.Mochila.AMARILLA] ?: 0.0) / s.ing; val roja = (s.aho + s.inv) / s.ing
        val fondo = ind("fondo"); val flujo = ind("flujo"); val liquidez = ind("liquidez"); val gastoIng = ind("gasto"); val tasaAhorro = ind("ahorro"); val cons = ind("construye") ?: 0.0
        val dti = ind("dti") ?: 0.0; val endeuda = ind("endeuda"); val liqCorr = ind("liqcorr"); val buenas = ind("buenas"); val pasivos = ind("pasivos") ?: 0.0
        val libertad = ind("libertad"); val netoIng = ind("netoing")
        val vivas = deudas.filter { it.actual > 0 }; val malas = vivas.filter { it.deuda.tipo != "buena" }
        val estados = metas.map { it.estado }
        val genR = s.gen / s.ing; val metaDar = metas.any { MetasFin.clase(it.meta.tipo) == "gen" }
        val penal = maxOf(0.0, verde - 0.5) + maxOf(0.0, amarilla - 0.3) + maxOf(0.0, 0.2 - roja)
        val pMetas = if (metas.isNotEmpty()) estados.count { it == MetasFin.Estado.LOGRADA || it == MetasFin.Estado.A_TIEMPO }.toDouble() / metas.size else null
        val pts = mapOf(
            "gastar" to prom(listOf(lin(flujo, 0.0, 0.2), lin(liquidez, 1.0, 1.2), lin(gastoIng, 1.0, 0.7), lin(penal, 0.3, 0.0))),
            "ahorrar" to prom(listOf(lin(tasaAhorro, 0.0, 0.1), lin(cons, 0.0, 0.2), lin(fondo ?: 0.0, 0.0, 3.0))),
            "deber" to prom(listOf(if (vivas.isNotEmpty()) lin(dti, 0.5, 0.2) else 1.0, endeuda?.let { lin(it, 1.0, 0.3) }, liqCorr?.let { lin(it, 0.5, 1.0) }, buenas?.let { lin(it, 0.0, 0.5) })),
            "crecer" to prom(listOf(lin(pasivos, 0.0, 0.2), lin(libertad, 0.0, 1.0), netoIng?.let { lin(it, 0.0, 1.0) }, pMetas)),
            // Dar: qué parte de lo que entra compartes (meta 10 %) y si tienes una meta de «Dar»
            "dar" to prom(listOf(lin(genR, 0.0, 0.1), if (metaDar) 1.0 else 0.0)),
        )
        // El nivel de cada dimensión: los mismos criterios que describe su casilla de la rúbrica (0 Sólida … 3 Vulnerable)
        val fl = flujo ?: 0.0; val gi = gastoIng ?: 1.0; val fo = fondo ?: 0.0; val en = endeuda?.takeIf { it.isFinite() } ?: if (endeuda?.isInfinite() == true) 2.0 else 0.0
        val metasBien = estados.count { it == MetasFin.Estado.LOGRADA || it == MetasFin.Estado.A_TIEMPO }
        val nivelK = mapOf(
            "gastar" to when { fl < 0 -> 3; gi > 0.85 || fl < 0.05 -> 2; gi <= 0.7 && fl >= 0.1 && penal <= 0.05 -> 0; else -> 1 },
            "ahorrar" to when { cons >= 0.2 && fo >= 3 -> 0; cons >= 0.1 && fo >= 1 -> 1; cons > 0.005 || fo >= 1 -> 2; else -> 3 },
            "deber" to when { vivas.isEmpty() -> 0; dti > 0.4 || en > 1 -> 3; dti > 0.3 || en > 0.5 -> 2; malas.isNotEmpty() || en > 0.3 -> 1; else -> 0 },
            "crecer" to when { netoIng == null -> if (r.neto > 0) 2 else 3; netoIng >= 1 && pasivos >= 0.1 -> 0
                netoIng >= 0.5 && (pasivos > 0 || (metas.isNotEmpty() && metasBien * 2 >= metas.size)) -> 1; r.neto > 0 || metas.isNotEmpty() -> 2; else -> 3 },
            // Dar con déficit no es sostenible; no dar no es vulnerabilidad, es que aún no hay espacio
            "dar" to when { genR > 0.0005 && fl < 0 -> 3; genR >= 0.05 -> 0; genR >= 0.01 -> 1; else -> 2 },
        )
        val banda = listOf(80 to 100, 60 to 79, 40 to 59, 0 to 39)
        return listOf("gastar", "ahorrar", "deber", "crecer", "dar").map { k ->
            val idx = nivelK.getValue(k); val (lo, hi) = banda[idx]; val f = (pts[k] ?: 0.5).coerceIn(0.0, 1.0)
            (lo + f * (hi - lo)).roundToInt() to idx
        }
    }

    fun de(
        tx: Textos, r: Salud.Resultado, meses: List<Pair<String, Cuentas.Suma>>, diasConAlgo: Int, diasPeriodo: Int,
        deudas: List<com.rutaalacima.app.domain.model.Deudas.Hoy>, deudasDatos: com.rutaalacima.app.domain.model.Deudas.Datos, metas: List<MetasFin.Hoy>,
        plata: (Double) -> String, mesTxt: (Int) -> String, fechaTxt: (Int) -> String, nombreCat: (Cuentas.Tipo, String) -> String,
        /** La etapa que eligió la persona (0 a 7); manda sobre la calculada (igual que la web y el iPhone). */
        etapaElegida: Int? = null,
    ): Resultado? {
        // El anillo del diagnóstico es el de la rúbrica (coincide con cada «Estás aquí»); el Índice SuRoute va aparte
        val s = r.suma; val isf = r.rubrica ?: r.isf ?: return null; if (s.n == 0 || s.ing <= 0) return null
        val n = r.meses.coerceAtLeast(1).toDouble(); fun M(v: Double) = v / n
        // Bajo el 1 % se muestra un decimal (0,2 %): así «das el 0 %» no contradice el monto que sí das
        fun P(v: Double?): String { val x = (v ?: 0.0) * 100
            return if (x != 0.0 && kotlin.math.abs(x) < 1) java.text.NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(x) + " %" else "${x.roundToInt()} %" }
        fun N1(v: Double) = if (abs(v - v.roundToInt()) < 0.05) "${v.roundToInt()}" else String.format(java.util.Locale.getDefault(), "%.1f", v)
        fun ind(k: String) = r.indicadores.firstOrNull { it.clave == k }?.valor
        val ingM = M(s.ing); val gasM = M(s.gas); val ahoM = M(s.aho); val invM = M(s.inv); val genM = M(s.gen); val construyeM = ahoM + invM
        val verde = (s.mochilas[Cuentas.Mochila.VERDE] ?: 0.0) / s.ing; val amarilla = (s.mochilas[Cuentas.Mochila.AMARILLA] ?: 0.0) / s.ing; val roja = (s.aho + s.inv) / s.ing
        val fijosM = M(r.fijos); val fondo = ind("fondo"); val emergencia = (fondo ?: 0.0) * fijosM
        val flujo = ind("flujo"); val liquidez = ind("liquidez"); val gastoIng = ind("gasto"); val tasaAhorro = ind("ahorro"); val cons = ind("construye") ?: 0.0
        val dti = ind("dti") ?: 0.0; val endeuda = ind("endeuda"); val liqCorr = ind("liqcorr"); val buenas = ind("buenas"); val pasivos = ind("pasivos") ?: 0.0
        val libertad = ind("libertad"); val netoIng = ind("netoing")
        val vivas = deudas.filter { it.actual > 0 }; val malas = vivas.filter { it.deuda.tipo != "buena" }
        val estados = metas.map { it.estado }
        val penal = maxOf(0.0, verde - 0.5) + maxOf(0.0, amarilla - 0.3) + maxOf(0.0, 0.2 - roja)
        val pMetas = if (metas.isNotEmpty()) estados.count { it == MetasFin.Estado.LOGRADA || it == MetasFin.Estado.A_TIEMPO }.toDouble() / metas.size else null
        // Las cuatro dimensiones: las mismas que dan el Índice de Salud Financiera (su promedio), calculadas en Salud.de
        val dp = r.dimsP ?: dimsP(r, deudas, metas)
        val dims = listOf("gastar", "ahorrar", "deber", "crecer", "dar").mapIndexed { n, k ->
            val (p, idx) = dp[n]
            val d = tx.obj("dims")!![k]!!.jsonObject
            Dim(k, d["t"]!!.jsonPrimitive.content, d["q"]!!.jsonPrimitive.content, d["desc"]!!.jsonArray.map { it.jsonPrimitive.content }, p, idx)
        }
        val fl = flujo ?: 0.0; val fo = fondo ?: 0.0; val en = endeuda?.takeIf { it.isFinite() } ?: if (endeuda?.isInfinite() == true) 2.0 else 0.0
        val gi = gastoIng ?: 1.0
        val metasBien = estados.count { it == MetasFin.Estado.LOGRADA || it == MetasFin.Estado.A_TIEMPO }
        val nivelK = dims.associate { it.k to it.idx }
        // Etapa: el primer campamento que no se cumple
        val cumple = listOf(flujo != null && flujo >= 0, fo >= 1, malas.isEmpty(), fo >= 3, cons >= 0.2, (netoIng ?: 0.0) >= 1 && en <= 0.3, pasivos >= 0.2, (libertad ?: 0.0) >= 1)
        val etapaSug = cumple.indexOfFirst { !it }
        val etapa = etapaElegida?.takeIf { it in 0..7 } ?: etapaSug
        val etapasTx = tx.arr("etapas").map { it.jsonArray.map { x -> x.jsonPrimitive.content } }
        val etapas = etapasTx.mapIndexed { i, (t, a) -> Etapa(t, a, cumple[i], i == etapa, etapaElegida != null && i == etapaSug && i != etapa) }

        val faltaConstr = maxOf(0.0, 0.2 * ingM - construyeM); val deficitM = maxOf(0.0, -(ingM - gasM - ahoM - invM - genM))
        val falta1 = maxOf(0.0, fijosM - emergencia); val falta3 = maxOf(0.0, 3 * fijosM - emergencia)
        val excesoAm = maxOf(0.0, amarilla - 0.3) * ingM; val excesoVe = maxOf(0.0, verde - 0.5) * ingM
        fun cat(t: Cuentas.Tipo, c: String) = s.categorias[t to c] ?: 0.0
        val hormiga = cat(Cuentas.Tipo.GAS, "hormiga") / (if (s.gas > 0) s.gas else 1.0)
        val gastosCat = s.categorias.filter { it.key.first == Cuentas.Tipo.GAS && it.value > 0 }.entries.sortedByDescending { it.value }
        val mesesDef = meses.count { it.second.disponible < 0 }
        val plan = if (vivas.isNotEmpty()) com.rutaalacima.app.domain.model.Deudas.plan(vivas, deudasDatos.metodo, deudasDatos.extra) else null
        val metodoTx = tx.s("metodos", deudasDatos.metodo)

        // Lo que va bien y las alertas
        val fortalezas = r.indicadores.filter { it.estado == Salud.Estado.OK && it.clave !in Salud.NEGOCIO }.map { it.clave }
        val alertas = buildList {
            if (deficitM > 0) add(llenar(tx.ui("alDeficit"), mapOf("v" to plata(deficitM))))
            if (mesesDef > 1) add(llenar(tx.ui("alMesesRojo"), mapOf("n" to "$mesesDef", "total" to "${meses.size}")))
            if (fo < 1) add(tx.ui("alFondo"))
            if (dti > 0.4) add(llenar(tx.ui("alDti"), mapOf("v" to P(dti))))
            if (malas.isNotEmpty()) add(llenar(tx.ui("alConsumo"), mapOf("n" to "${malas.size}", "v" to plata(malas.sumOf { it.actual }))))
            if (amarilla > 0.35) add(llenar(tx.ui("alAmarilla"), mapOf("v" to P(amarilla))))
            if (hormiga > 0.08) add(llenar(tx.ui("alHormiga"), mapOf("v" to P(hormiga))))
            if (endeuda != null && endeuda > 0.5) add(llenar(tx.ui("alEndeuda"), mapOf("v" to if (endeuda.isFinite()) P(endeuda) else "100 %")))
        }
        // Un párrafo por dimensión
        val top = gastosCat.firstOrNull()
        val txt = mapOf(
            "gastar" to listOfNotNull(
                if (deficitM > 0) llenar(tx.ui("gastarDeficit"), mapOf("v" to plata(deficitM))) else llenar(tx.ui("gastarLibre"), mapOf("v" to P(maxOf(0.0, fl)))),
                llenar(tx.ui("gastar"), mapOf("gasto" to P(gastoIng), "verde" to P(verde), "amarilla" to P(amarilla), "roja" to P(roja))),
                top?.let { llenar(tx.ui("gastarTop"), mapOf("cat" to nombreCat(Cuentas.Tipo.GAS, it.key.second), "v" to P(it.value / s.gas))) }).joinToString(" "),
            "ahorrar" to llenar(tx.ui("ahorrar"), mapOf("ahorro" to P(tasaAhorro), "construye" to P(cons))) + " " +
                (fondo?.let { llenar(tx.ui("ahorrarFondo"), mapOf("v" to N1(it))) } ?: tx.ui("ahorrarSinFondo")),
            "deber" to if (vivas.isNotEmpty()) llenar(tx.ui("deber"), mapOf("total" to plata(r.pasivos), "n" to "${vivas.size}",
                    "consumo" to if (malas.isNotEmpty()) llenar(tx.ui("deberConsumo"), mapOf("n" to "${malas.size}")) else "",
                    "dti" to P(dti), "endeuda" to if (endeuda?.isFinite() == true) P(endeuda) else "100 %")) + " " +
                (plan?.meses?.let { llenar(tx.ui("deberPlan"), mapOf("metodo" to metodoTx, "fecha" to mesTxt(it))) } ?: tx.ui("deberNoPlan"))
                else tx.ui("deberSin"),
            "crecer" to llenar(tx.ui("crecer"), mapOf("neto" to plata(r.neto), "anios" to N1(netoIng ?: 0.0), "pasivos" to P(pasivos), "libertad" to P(minOf(1.0, libertad ?: 0.0)))) + " " +
                (if (metas.isNotEmpty()) llenar(tx.ui("crecerMetas"), mapOf("n" to "${metas.size}", "ok" to "$metasBien")) else tx.ui("crecerSinMetas")),
            "dar" to (if (s.gen > 0) llenar(tx.ui("dar"), mapOf("p" to P(s.gen / s.ing), "m" to plata(Math.round(genM).toDouble()))) + " " + tx.ui(if ((flujo ?: 0.0) < 0) "darDeficit" else if (s.gen / s.ing < 0.01) "darPoco" else "darBien")
                else tx.ui("darNo")),
        )
        val niveles = tx.lista("niveles"); val plural = tx.lista("nivelesPlural")
        val nivelG = when { isf >= 80 -> 0; isf >= 60 -> 1; isf >= 40 -> 2; else -> 3 }
        val fuerte = dims.maxBy { it.p }; val debil = dims.minBy { it.p }
        val resumen = llenar(tx.ui("resumen"), mapOf("isf" to "$isf", "nivel" to plural[nivelG], "texto" to tx.lista("resumenNivel")[nivelG],
            "fuerte" to fuerte.t, "debil" to debil.t, "etapa" to if (etapa < 0) tx.ui("cumbreTxt") else llenar(tx.ui("etapaTxt"), mapOf("n" to "${etapa + 1}", "nombre" to etapas[etapa].t.lowercase()))))
        val porDim = dims.map { "${it.t} · ${niveles[it.idx]}." to txt.getValue(it.k) }

        // Análisis a fondo: tendencia, estabilidad, fuentes
        fun tramo(xs: List<Cuentas.Suma>) = if (xs.isEmpty()) null else Triple(xs.sumOf { it.ing } / xs.size, xs.sumOf { it.gas } / xs.size, xs.sumOf { it.construido } / xs.size)
        // El mes en curso aún no termina: la tendencia, el mejor y el peor mes y la estabilidad se miden con los meses cerrados (igual que la web)
        val lm0 = meses.filter { it.second.n > 0 }; val ymHoyDx = java.time.YearMonth.now().toString()
        val lm = if (lm0.size > 1 && lm0.last().first == ymHoyDx) lm0.dropLast(1) else lm0
        val rec = tramo(lm.takeLast(3).map { it.second }); val ant = if (lm.size >= 6) tramo(lm.dropLast(3).takeLast(3).map { it.second }) else null
        fun cambio(a: Double, b: Double) = if (b != 0.0) (a - b) / b else null
        val tendencia = if (rec != null && ant != null) listOf(Tend(tx.ui("tendIng"), cambio(rec.first, ant.first), true), Tend(tx.ui("tendGas"), cambio(rec.second, ant.second), false),
            Tend(tx.ui("tendCon"), cambio(rec.third, ant.third), true)) else null
        fun cv(vs: List<Double>): Double? { if (vs.size < 2) return null; val m = vs.average(); return if (m != 0.0) sqrt(vs.sumOf { (it - m) * (it - m) } / vs.size) / m else null }
        val cvIng = cv(lm.map { it.second.ing }); val cvGas = cv(lm.map { it.second.gas })
        val fuentes = s.categorias.filter { it.key.first == Cuentas.Tipo.ING && it.value > 0 }.entries.sortedByDescending { it.value }.map { nombreCat(Cuentas.Tipo.ING, it.key.second) to it.value / s.ing }
        fun nomMes(ym: String) = runCatching { java.time.YearMonth.parse(ym).let { y -> java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.getDefault()).format(y) } }.getOrDefault(ym)
        val mejor = lm.maxByOrNull { it.second.disponible }; val peor = lm.minByOrNull { it.second.disponible }
        val estabilidad = buildList {
            if (mejor != null && peor != null && mejor != peor) add(llenar(tx.ui("mejorPeor"), mapOf("mejor" to nomMes(mejor.first), "v1" to plata(mejor.second.disponible), "peor" to nomMes(peor.first),
                "v2" to if (peor.second.disponible < 0) llenar(tx.ui("faltaron"), mapOf("v" to plata(-peor.second.disponible))) else llenar(tx.ui("quedaron"), mapOf("v" to plata(peor.second.disponible))))))
            cvIng?.let { add(llenar(tx.ui("ingTxt"), mapOf("e" to tx.ui(if (it < 0.1) "ingMuyEstables" else if (it < 0.25) "ingAlgoVariables" else "ingMuyVariables"), "v" to P(it))) + if (it >= 0.25) " " + tx.ui("ingConsejo") else "") }
            cvGas?.let { add(llenar(tx.ui("gasTxt"), mapOf("e" to tx.ui(if (it < 0.1) "gasParejos" else if (it < 0.25) "gasPoco" else "gasMucho"), "v" to P(it)))) }
            if (fuentes.size == 1) add(llenar(tx.ui("fuenteUna"), mapOf("f" to fuentes[0].first)))
            else if (fuentes.size > 1) add(llenar(tx.ui("fuenteVarias"), mapOf("n" to "${fuentes.size}", "f" to fuentes[0].first, "v" to P(fuentes[0].second))) + if (fuentes[0].second > 0.8) " " + tx.ui("fuenteDepende") else "")
        }.joinToString(" ")
        // Mochilas frente al 50/30/20
        val mochilas = listOf(Triple("verde", verde, 0.5), Triple("amarilla", amarilla, 0.3), Triple("roja", roja, 0.2)).map { (k, v, ideal) ->
            val tope = k != "roja"; val ok = if (tope) v <= ideal + 0.02 else v >= ideal - 0.02; val ajuste = (if (tope) maxOf(0.0, v - ideal) else maxOf(0.0, ideal - v)) * ingM
            Moch(k, tx.ui(when (k) { "verde" -> "mochVerde"; "amarilla" -> "mochAmarilla"; else -> "mochRoja" }), v, ideal, ok,
                llenar(tx.ui(if (tope) "mochTxtHasta" else "mochTxtDesde"), mapOf("v" to P(v), "ideal" to P(ideal))) + if (!ok && ajuste > 1) llenar(tx.ui(if (tope) "mochBaja" else "mochSube"), mapOf("v" to plata(ajuste))) else "")
        }
        val topes = mapOf("hogar" to 0.35, "alimentacion" to 0.15, "transporte" to 0.15, "salud" to 0.1, "educacion" to 0.15, "familia" to 0.1, "deudas" to 0.3,
            "diversion" to 0.1, "compras" to 0.05, "suscripciones" to 0.03, "hormiga" to 0.03, "otro" to 0.1)
        val cats = gastosCat.take(8).map { (k, v) -> val c = k.second; val pi = v / s.ing; val tp = topes[c]
            Cat(nombreCat(Cuentas.Tipo.GAS, c), M(v), pi, tp, tp != null && pi > tp, if (tp != null && pi > tp) tx.s("topes", c) else tx.ui("sano")) }

        // Deudas
        val intMes = vivas.sumOf { it.actual * Deudas.tasaMes(it.deuda.tasa) }; val cara = vivas.filter { it.deuda.tasa > 0 }.maxByOrNull { it.deuda.tasa }
        val filas = vivas.map { FilaDeuda(it.deuda.nombre, it.deuda.tipo == "buena", it.actual, it.deuda.tasa, it.deuda.minimo, it.actual * it.deuda.tasa / 1200, plan?.fin?.get(it.deuda.id)?.let(mesTxt)) }
            .sortedWith(compareByDescending<FilaDeuda> { it.tasa }.thenByDescending { it.saldo })
        val sinTasa = filas.filter { it.tasa == 0.0 }.map { "«${it.nombre}»" }
        val deudasInfo = if (vivas.isNotEmpty()) InfoDeudas(r.pasivos, intMes, intMes / ingM, cara?.deuda?.nombre, cara?.deuda?.tasa ?: 0.0, filas,
            listOfNotNull(llenar(tx.ui("deudaTxt"), mapOf("v" to plata(intMes))), cara?.let { llenar(tx.ui("deudaCaraTxt"), mapOf("d" to it.deuda.nombre, "t" to N1(it.deuda.tasa))) },
                if (sinTasa.isNotEmpty()) llenar(tx.ui("deudaSinTasa"), mapOf("d" to sinTasa.joinToString(", "))) else null).joinToString(" ")) else null
        // Metas: las de fecha irreal no se suman
        val margen = maxOf(0.0, ingM - gasM - genM - ahoM - invM) + ahoM
        val irreal = metas.associateWith { it.estado != MetasFin.Estado.LOGRADA && (it.estado == MetasFin.Estado.VENCIDA || it.aporteMes > maxOf(margen, ingM * 0.3)) }
        val aporteMetas = metas.filter { it.estado != MetasFin.Estado.LOGRADA && irreal[it] != true }.sumOf { it.aporteMes }
        val estadoMeta = { m: MetasFin.Hoy -> tx.s("metasEstado", if (irreal[m] == true) "irreal" else when (m.estado) { MetasFin.Estado.LOGRADA -> "lograda"; MetasFin.Estado.A_TIEMPO -> "atiempo"
            MetasFin.Estado.ATRASADA -> "atrasada"; MetasFin.Estado.VENCIDA -> "vencida"; MetasFin.Estado.SIN_FECHA -> "sinfecha" }) }
        val filasMeta = metas.map { FilaMeta(it.meta.nombre, it.pct, if (irreal[it] == true || it.aporteMes <= 0) "—" else llenar(tx.ui("porMes"), mapOf("v" to plata(ceil(it.aporteMes)))), estadoMeta(it)) }
        val metasNota = listOfNotNull(if (irreal.values.any { it }) tx.ui("metasIrreal") else null,
            if (aporteMetas > 0) llenar(tx.ui(if (aporteMetas <= margen) "metasCaben" else "metasNoCaben"), mapOf("a" to plata(aporteMetas), "m" to plata(margen))) else null).joinToString(" ")

        // Cifras para la biblioteca de estrategias, compromisos y pruebas de resistencia
        val ordenPlan = vivas.filter { plan?.fin?.get(it.deuda.id) != null }.sortedBy { plan!!.fin[it.deuda.id]!! }
        val objetivo = objetivoDeuda(vivas, deudasDatos)
        val vidaM = gasM + genM
        val metasMal = estados.count { it == MetasFin.Estado.ATRASADA || it == MetasFin.Estado.VENCIDA }
        val c = mapOf<String, Double>("ingM" to ingM, "gastoIng" to (gastoIng ?: 0.0), "deficitM" to deficitM, "amarilla" to amarilla, "excesoAm" to excesoAm, "excesoVe" to excesoVe,
            "vivienda" to cat(Cuentas.Tipo.GAS, "hogar") / s.ing, "hormiga" to hormiga, "hormigaM" to M(cat(Cuentas.Tipo.GAS, "hormiga")), "suscM" to M(cat(Cuentas.Tipo.GAS, "suscripciones")),
            "cons" to cons, "construyeM" to construyeM, "fondo" to fo, "fijosM" to fijosM, "emergencia" to emergencia, "falta1" to falta1, "falta3" to falta3,
            "malas" to malas.size.toDouble(), "nDeudas" to vivas.size.toDouble(), "deudaTotal" to r.pasivos, "extra" to deudasDatos.extra, "dti" to dti,
            "endeuda" to (endeuda?.takeIf { it.isFinite() } ?: 1.0), "tasaCara" to (cara?.deuda?.tasa ?: 0.0), "cuotaLibre" to (ordenPlan.firstOrNull()?.deuda?.minimo ?: 0.0),
            "nMetas" to metas.size.toDouble(), "metasMal" to metasMal.toDouble(), "metasIrreales" to if (irreal.values.any { it }) 1.0 else 0.0, "aporteMetas" to aporteMetas, "margen" to margen,
            "pasivos" to pasivos, "vidaM" to vidaM, "nFuentes" to fuentes.size.toDouble(), "cvIng" to (cvIng ?: 0.0),
            "nivGastar" to nivelK.getValue("gastar").toDouble(), "nivAhorrar" to nivelK.getValue("ahorrar").toDouble(), "nivDeber" to nivelK.getValue("deber").toDouble(), "libreEn" to (plan?.meses?.toDouble() ?: -1.0),
            "primeraLibre" to if (ordenPlan.isNotEmpty()) 1.0 else 0.0)
        val revision = fechaTxt(30)
        val vars = variables(c, plata, N1 = ::n1, P = { P(it) }, textos = mapOf("libreEn" to (plan?.meses?.let(mesTxt) ?: "—"), "metodo" to metodoLargo(deudasDatos.metodo, tx),
            "objetivo" to (objetivo?.deuda?.nombre ?: "—"), "cara" to (cara?.deuda?.nombre ?: "—"), "primeraLibre" to (ordenPlan.firstOrNull()?.deuda?.nombre ?: "—"),
            "revision" to revision, "en15" to fechaTxt(15)))
        // Estrategias elegidas por la rúbrica (igual que la web): sirven al nivel en que está su dimensión, de la dimensión más débil a la más fuerte
        val pDim = dims.associate { it.k to it.p }
        val nivelesTx = tx.lista("niveles")
        fun sirve(e: JsonObject): Boolean { val ns = (e["niveles"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.doubleOrNull?.toInt() }.orEmpty()
            return e.bool("activo") != false && aplica(e.str("cuando"), c) && (ns.isEmpty() || nivelK[e.str("dim")] in ns) }
        val estrategias = tx.arr("estrategias").map { it.jsonObject }.filter(::sirve)
            .sortedWith(compareByDescending<JsonObject> { nivelK[it.str("dim")] ?: 0 }.thenBy { pDim[it.str("dim")] ?: 0 }.thenByDescending { it.num("prio") })
        fun rub(e: JsonObject): String { val n = nivelK[e.str("dim")] ?: return ""; val d = tx.s("dimsCorto", e.str("dim"))
            return if (n == 0) llenar(tx.ui("rubMant"), mapOf("d" to d)) else llenar(tx.ui("rubDe"), mapOf("d" to d, "a" to nivelesTx.getOrElse(n) { "" }, "b" to nivelesTx.getOrElse(n - 1) { "" })) }
        fun comp(e: JsonObject) = (e["compromiso"] as? JsonObject)?.str("texto")?.let { llenar(it, vars) }.orEmpty()
        val hz = mapOf(1 to tx.ui("hz1"), 3 to tx.ui("hz3"), 12 to tx.ui("hz12"))
        val elegidas = listOf(1, 3, 12).associateWith { h -> estrategias.filter { it.num("h").toInt() == h }.take(3) }
        val planAccion = listOf(1, 3, 12).map { h -> hz.getValue(h) to elegidas.getValue(h).map { e ->
            Estrategia(e.str("titulo"), tx.s("dimsCorto", e.str("dim")), llenar(e.str("por"), vars), (e["pasos"] as? JsonArray)?.map { llenar(it.jsonPrimitive.content, vars) }.orEmpty(),
                llenar(e.str("mide"), vars), e.str("fuente"), rub(e), comp(e), e.str("dim"), e.str("id")) } }.filter { it.second.isNotEmpty() }
        // Los compromisos salen de las estrategias elegidas (cada una trae el suyo); siempre cierra la revisión
        val vistas = elegidas.values.flatten().toSet()
        val conComp = estrategias.filter { it in vistas && it["compromiso"] is JsonObject }.take(5).toMutableList()
        tx.arr("estrategias").map { it.jsonObject }.firstOrNull { it.str("id") == "revision" && it["compromiso"] is JsonObject }?.let { if (it !in conComp) conComp += it }
        val compromisos = conComp.map { e -> val k = e["compromiso"]!!.jsonObject; Compromiso(llenar(k.str("texto"), vars), k.str("frec"), llenar(k.str("meta"), vars)) }
        val estres = tx.arr("estres").map { it.jsonObject }.filter { it.bool("activo") != false && (it.str("tipo") != "sube_tasa" || vivas.isNotEmpty()) }.map { e ->
            val v = e.num("valor"); val t = e.str("titulo")
            when (e.str("tipo")) {
                "sin_ingreso" -> { val m = if (vidaM > 0) emergencia / vidaM else 0.0; Estres(t, llenar(tx.ui("esSin"), mapOf("v" to plata(emergencia), "m" to N1(m))) + (if (r.libreCaja > 0 && vidaM > 0) " " + llenar(tx.ui("esSinCaja"), mapOf("v" to plata(r.libreCaja), "m" to N1((emergencia + r.libreCaja) / vidaM))) else ""), if (m >= 3) Salud.Estado.OK else if (m >= 1) Salud.Estado.MEDIO else Salud.Estado.BAJO) }
                "baja_ingreso" -> { val f = (1 - v / 100) * ingM - vidaM - construyeM; Estres(t, if (f >= 0) llenar(tx.ui("esBajaOk"), mapOf("v" to plata(f))) else llenar(tx.ui("esBajaMal"), mapOf("v" to plata(-f))),
                    if (f >= 0) Salud.Estado.OK else if ((1 - v / 100) * ingM - vidaM >= 0) Salud.Estado.MEDIO else Salud.Estado.BAJO) }
                "sube_gasto" -> { val f = ingM - vidaM * (1 + v / 100) - construyeM; Estres(t, if (f >= 0) llenar(tx.ui("esSubeOk"), mapOf("v" to plata(f))) else llenar(tx.ui("esSubeMal"), mapOf("v" to plata(-f))), if (f >= 0) Salud.Estado.OK else Salud.Estado.BAJO) }
                "sube_tasa" -> { val m = r.pasivos * v / 100 / 12; Estres(t, llenar(tx.ui("esTasa"), mapOf("v" to plata(m), "p" to P(m / ingM))), if (m / ingM < 0.03) Salud.Estado.OK else Salud.Estado.MEDIO) }
                else -> { val g = fijosM * (if (v > 0) v else 1.0); Estres(t, if (emergencia >= g) llenar(tx.ui("esImpreOk"), mapOf("v" to plata(g))) else llenar(tx.ui("esImpreMal"), mapOf("v" to plata(g - emergencia))), if (emergencia >= g) Salud.Estado.OK else Salud.Estado.BAJO) }
            }
        }
        // Ruta en el tiempo
        fun cuando(k: Int) = when { k <= 1 -> tx.ui("enEsteMes"); k < 24 -> llenar(tx.ui("enMeses"), mapOf("n" to "$k")); else -> llenar(tx.ui("enAnios"), mapOf("n" to N1(k / 12.0))) }
        val hitosL = buildList {
            if (falta1 > 0 && ahoM > 0) add(ceil(falta1 / ahoM).toInt() to tx.ui("hitoColchon"))
            if (falta3 > 0 && ahoM > 0) add(ceil(falta3 / ahoM).toInt() to tx.ui("hitoFondo3"))
            ordenPlan.forEach { x -> add(plan!!.fin[x.deuda.id]!! to llenar(tx.ui("hitoDeuda"), mapOf("d" to x.deuda.nombre)) + if (x.deuda.minimo > 0) llenar(tx.ui("hitoLibera"), mapOf("v" to plata(x.deuda.minimo))) else "") }
            if (plan?.meses != null && vivas.size > 1) add(plan.meses to tx.ui("hitoLibre"))
            metas.filter { it.estado != MetasFin.Estado.LOGRADA && it.llegaEn != null }.forEach { add(it.llegaEn!! to llenar(tx.ui("hitoMeta"), mapOf("m" to it.meta.nombre))) }
            if (cons < 0.2) add(ceil((0.2 - cons) * 100).toInt() to tx.ui("hito20"))
        }.sortedBy { it.first }.take(10).map { (k, t) -> Hito(mesTxt(k), t, cuando(k)) }
        fun amort(a: Int) = vivas.sumOf { x -> val cap = maxOf(0.0, x.deuda.minimo - x.actual * x.deuda.tasa / 1200); minOf(x.actual, cap * 12 * a) }
        fun igual(a: Int) = r.neto + construyeM * 12 * a + amort(a)
        fun conPlan(a: Int): Double { var ex = 0.0; for (m in 1..12 * a) ex += minOf(faltaConstr, ingM * 0.01 * m)
            val lib = ordenPlan.sumOf { it.deuda.minimo * maxOf(0, 12 * a - plan!!.fin[it.deuda.id]!!) }; return igual(a) + ex + lib }
        val escenarios = listOf(1, 3, 5).map { a -> Escenario(if (a == 1) tx.ui("unAnio") else llenar(tx.ui("nAnios"), mapOf("n" to "$a")), igual(a), conPlan(a)) }
        val pasivoM = M(cat(Cuentas.Tipo.ING, "pasivo"))
        // Escalones hacia la libertad (igual que la web): primero lo que se logra en meses (colchón, salir de deudas, un primer ingreso
        // pasivo) y luego los porcentajes de tu vida. El costo de vida no cuenta las cuotas de deuda (se acaban). Cada escalón dice en
        // cuánto se llega a tu ritmo y con el 20 %, suponiendo que lo invertido rinde un 4 % al año por encima de la inflación.
        val cuotasM = M(cat(Cuentas.Tipo.GAS, "deudas")); val vidaLib = maxOf(0.0, vidaM - cuotasM).takeIf { it > 0 } ?: vidaM
        val capHoy = pasivoM * 12 / 0.04; val aPlan = maxOf(construyeM, 0.2 * ingM)
        fun mesesA(obj: Double, aporte: Double): Int? { if (capHoy >= obj) return 0; if (aporte <= 0) return null
            var c = capHoy; var k = 0; while (c < obj && k < 600) { c = c * (1 + 0.04 / 12) + aporte; k++ }; return if (c >= obj) k else null }
        fun cuandoE(k: Int?) = when { k == 0 -> tx.ui("eYa"); k == null -> tx.ui("eLejos"); k == 1 -> tx.ui("eMes1"); k < 24 -> llenar(tx.ui("eMeses"), mapOf("n" to "$k"))
            else -> llenar(tx.ui("eAnios"), mapOf("n" to "${Math.round(k / 12.0)}")) }
        fun mil(v: Double) = maxOf(10000.0, Math.round(v / 10000) * 10000.0)
        // El catálogo de escalones (assets/diagnostico, el mismo de la web): solo los que corresponden a tu puntaje de salud financiera
        fun pasivo(t: String, mes: Double): Escalon { val cap = mes * 12 / 0.04; val ok = pasivoM >= mes
            return Escalon(t, llenar(tx.ui("escMes"), mapOf("v" to plata(mes))), llenar(tx.ui("escCap"), mapOf("v" to plata(cap))), vidaLib > 0 && ok,
                if (ok) "" else if (construyeM > 0) llenar(tx.ui("eRitmo"), mapOf("a" to plata(construyeM), "t" to cuandoE(mesesA(cap, construyeM)))) else tx.ui("eSinInv"),
                if (ok || aPlan <= construyeM) "" else llenar(tx.ui("ePlan"), mapOf("a" to plata(aPlan), "t" to cuandoE(mesesA(cap, aPlan))))) }
        fun deudasE(t: String, xs: List<com.rutaalacima.app.domain.model.Deudas.Hoy>, no: String) = if (xs.isEmpty()) Escalon(t, tx.ui(no), "", true)
            else Escalon(t, llenar(tx.ui("eDeuMes"), mapOf("v" to plata(xs.sumOf { it.deuda.minimo }))), llenar(tx.ui("eDeuDebes"), mapOf("v" to plata(xs.sumOf { it.actual }))), false,
                plan?.meses?.let { llenar(tx.ui("eDeuPlan"), mapOf("t" to cuandoE(it))) } ?: tx.ui("eDeuSinPlan"))
        val metasBienN = estados.count { it == MetasFin.Estado.LOGRADA || it == MetasFin.Estado.A_TIEMPO }
        fun escalon(x: JsonObject): Escalon? {
            val v = x.num("valor"); val t = x.str("titulo"); val sinD = Escalon(t, tx.ui("eTodNo"), "", true)
            return when (x.str("tipo")) {
                "sin_deficit" -> Escalon(t, if (deficitM > 0) llenar(tx.ui("eDefMes"), mapOf("v" to plata(deficitM))) else tx.ui("eDefOk"), "", deficitM <= 0, if (deficitM > 0) tx.ui("eDefRitmo") else "")
                "gasto_max" -> { val ok = gi <= v / 100; Escalon(t, llenar(tx.ui("eGasMes"), mapOf("p" to P(gi))), llenar(tx.ui("eMetaMenos"), mapOf("m" to N1(v))) + if (ok) "" else " · " + llenar(tx.ui("eBaja"), mapOf("v" to plata((gi - v / 100) * ingM))), ok) }
                "flujo_min" -> { val ok = fl >= v / 100; Escalon(t, llenar(tx.ui("eFluMes"), mapOf("p" to P(maxOf(0.0, fl)))), llenar(tx.ui("eMetaMas"), mapOf("m" to N1(v))) + if (ok) "" else " · " + llenar(tx.ui("eFalta"), mapOf("v" to plata((v / 100 - fl) * ingM))), ok) }
                "mochilas" -> Escalon(t, llenar(tx.ui("eMochMes"), mapOf("a" to P(verde), "b" to P(amarilla), "c" to P(roja))), tx.ui("eMochCap"), penal <= 0.05)
                "ahorro_o_fondo" -> Escalon(t, llenar(tx.ui("eAoFMes"), mapOf("p" to P(cons), "n" to N1(fo))), tx.ui("eAoFCap"), cons > 0.005 || fo >= 1)
                "cuotas_max" -> if (vivas.isEmpty()) sinD else Escalon(t, llenar(tx.ui("eCuoMes"), mapOf("p" to P(dti))), llenar(tx.ui("eMetaMenos"), mapOf("m" to N1(v))), dti <= v / 100)
                "endeuda_max" -> if (vivas.isEmpty()) sinD else Escalon(t, if (endeuda?.isFinite() == true) llenar(tx.ui("eEndMes"), mapOf("p" to P(en))) else tx.ui("eEndMas"), llenar(tx.ui("eMetaMenos"), mapOf("m" to N1(v))), en <= v / 100)
                "neto_pos" -> Escalon(t, llenar(tx.ui("eNetoMes"), mapOf("v" to plata(r.neto))), tx.ui("eNetoCap"), r.neto > 0)
                "patrimonio_anios" -> { val ok = (netoIng ?: 0.0) >= v; val falta = v * ingM * 12 - r.neto; val sube = construyeM + amort(1) / 12
                    Escalon(t, llenar(tx.ui("ePatMes"), mapOf("n" to N1(netoIng ?: 0.0))), llenar(tx.ui("ePatCap"), mapOf("n" to N1(v), "v" to plata(v * ingM * 12))), ok,
                        if (ok) "" else if (sube > 0) llenar(tx.ui("ePatRitmo"), mapOf("t" to cuandoE(ceil(falta / sube).toInt()))) else tx.ui("ePatQuieto")) }
                "pasivo_o_metas" -> Escalon(t, llenar(tx.ui("ePasMetMes"), mapOf("p" to P(pasivos), "a" to "$metasBienN", "b" to "${metas.size}")), tx.ui("ePasMetCap"), pasivos > 0 || (metas.isNotEmpty() && metasBienN * 2 >= metas.size))
                "pasivos_pct" -> if (v > 0 && ingM > 0) pasivo(t, ingM * v / 100) else null
                "fondo" -> if (fijosM <= 0 || v <= 0) null else { val obj = v * fijosM; val falta = maxOf(0.0, obj - emergencia)
                    Escalon(t, if (v == 1.0) llenar(tx.ui("eFonMes1"), mapOf("v" to plata(obj))) else llenar(tx.ui("eFonMes"), mapOf("n" to N1(v), "v" to plata(obj))),
                        if (emergencia > 0) llenar(tx.ui("eColHoy"), mapOf("v" to plata(emergencia))) else tx.ui("eColNada"), falta <= 0,
                        if (falta <= 0) "" else if (ahoM > 0) llenar(tx.ui("eColRitmo"), mapOf("a" to plata(ahoM), "t" to cuandoE(ceil(falta / ahoM).toInt()))) else tx.ui("eSinAhorro")) }
                "ahorro" -> Escalon(t, llenar(tx.ui("eAhoMes"), mapOf("v" to plata(ingM * v / 100))), llenar(tx.ui("eAhoHoy"), mapOf("p" to P(cons), "v" to plata(construyeM))), cons * 100 >= v - 0.01,
                    if (cons * 100 >= v) "" else llenar(tx.ui("eAhoRitmo"), mapOf("t" to cuandoE(ceil(v - cons * 100).toInt()))))
                "deudas_consumo" -> deudasE(t, malas, "eDeuNo")
                "deudas_todas" -> deudasE(t, vivas, "eTodNo")
                "pasivo_vida" -> if (vidaLib > 0 && v > 0) pasivo(t, if (v < 5) mil(vidaLib * v / 100) else vidaLib * v / 100) else null
                "pasivo_monto" -> if (v > 0) pasivo(t, v) else null
                else -> null
            }?.let { e -> x.str("nota").takeIf { it.isNotBlank() }?.let { e.copy(nota = it) } ?: e }
        }
        val catEsc = tx.arr("escalones").map { it.jsonObject }.filter { it.bool("activo") != false && it.str("dim").isNotEmpty() }
        val escGrupos = dims.sortedWith(compareByDescending<Dim> { it.idx }.thenBy { it.p }).map { d ->
            GrupoEsc(d.t, d.idx, d.p, if (d.idx == 0) emptyList() else (d.idx - 1 downTo 0).map { n -> n to catEsc.filter { it.str("dim") == d.k && it.num("nivel").toInt() == n }.mapNotNull(::escalon) }.filter { it.second.isNotEmpty() }, d.k)
        }
        val cumbre = catEsc.filter { it.str("dim") == "libertad" }.mapNotNull(::escalon)
        val escalones = cumbre
        val rubAyuda = llenar(tx.ui("ayudaRubEsc"), mapOf("isf" to "$isf", "nivel" to nivelesTx.getOrElse(nivelG) { "" }))
        val cumbreAyuda = llenar(tx.ui("cumbreAyuda"), mapOf("v" to plata(pasivoM), "p" to P(if (vidaLib > 0) minOf(1.0, pasivoM / vidaLib) else 0.0)))
        val escAyuda = llenar(tx.ui("ayudaEscalones2"), mapOf("v" to plata(pasivoM), "p" to P(if (vidaLib > 0) minOf(1.0, pasivoM / vidaLib) else 0.0), "c" to plata(vidaLib))) + "\n\n" +
            llenar(tx.ui("ayudaPuntaje"), mapOf("isf" to "$isf", "nivel" to tx.lista("niveles").getOrElse(nivelG) { "" }))
        // Confiabilidad
        val pct = diasConAlgo.toDouble() / diasPeriodo.coerceAtLeast(1)
        val conf = when { lm0.size >= 6 && pct >= 0.3 -> "confAlta"; lm0.size >= 3 -> "confMedia"; else -> "confBaja" }
        val confianza = llenar(tx.ui("conf"), mapOf("n" to tx.ui(conf))) + " " + llenar(tx.ui("confTxt"), mapOf("m" to "${lm0.size}", "d" to "$diasConAlgo", "p" to P(pct))) + " " + tx.ui(if (conf == "confAlta") "confBien" else "confMas")
        val glosario = tx.arr("glosario").map { it.jsonArray.let { a -> a[0].jsonPrimitive.content to a[1].jsonPrimitive.content } }
        return Resultado(isf, nivelG, resumen, dims, etapas, porDim, fortalezas, alertas, mochilas, cats, tendencia, estabilidad, estres, deudasInfo, filasMeta, metasNota, planAccion,
            hitosL, r.neto, escenarios, escAyuda, escalones, compromisos, revision, confianza, glosario, tx.ui("metodo"), escGrupos, cumbre, rubAyuda, cumbreAyuda)
    }

    private fun n1(v: Double) = if (abs(v - v.roundToInt()) < 0.05) "${v.roundToInt()}" else String.format(java.util.Locale.getDefault(), "%.1f", v)
    private fun metodoLargo(m: String, tx: Textos) = tx.s("metodosLargo", m).takeIf { it != m } ?: tx.s("metodos", m)
    private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull ?: 0.0
    private fun JsonObject.bool(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull()

    /** La deuda que recibe el dinero extra: la primera según el método, entre todas (igual que el plan de pagos). */
    fun objetivoDeuda(vivas: List<com.rutaalacima.app.domain.model.Deudas.Hoy>, d: com.rutaalacima.app.domain.model.Deudas.Datos): com.rutaalacima.app.domain.model.Deudas.Hoy? {
        if (vivas.isEmpty()) return null
        val ex = maxOf(0.0, d.extra); fun rapida(x: com.rutaalacima.app.domain.model.Deudas.Hoy) = x.actual <= 3 * (x.deuda.minimo + ex)
        val orden: Comparator<com.rutaalacima.app.domain.model.Deudas.Hoy> = when (d.metodo) {
            "bola" -> compareBy { it.actual }
            "flujo" -> compareBy<com.rutaalacima.app.domain.model.Deudas.Hoy> { if (it.deuda.minimo > 0) it.actual / it.deuda.minimo else Double.MAX_VALUE }.thenByDescending { it.deuda.tasa }
            "hibrido" -> compareByDescending<com.rutaalacima.app.domain.model.Deudas.Hoy> { rapida(it) }.thenBy { if (rapida(it)) it.actual else 0.0 }.thenByDescending { if (rapida(it)) 0.0 else it.deuda.tasa }.thenBy { it.actual }
            "propio" -> compareBy { vivas.indexOf(it) }
            else -> compareByDescending<com.rutaalacima.app.domain.model.Deudas.Hoy> { it.deuda.tasa }.thenBy { it.actual }
        }
        return vivas.sortedWith(orden).first()
    }

    /** Las condiciones «cuándo aplica» (las mismas claves que la web). */
    fun aplica(k: String, c: Map<String, Double>): Boolean { fun v(x: String) = c[x] ?: 0.0
        return when (k) {
            "siempre" -> true; "deficit" -> v("deficitM") > 0; "gastar_fragil" -> v("nivGastar") >= 2; "gastar_no_solida" -> v("nivGastar") >= 1; "gastar_bien" -> v("nivGastar") <= 1
            "amarilla_alta" -> v("excesoAm") > 0; "hormiga" -> v("hormiga") > 0.03 || v("suscM") > 0; "fijos_altos" -> v("excesoVe") > 0 || v("vivienda") > 0.35
            "ahorro_bajo" -> v("cons") < 0.2; "ahorro_en_camino" -> v("cons") > 0 && v("cons") < 0.2; "fondo_bajo" -> v("fondo") < 3; "fondo_sobra" -> v("fondo") > 6
            "ahorrar_fragil" -> v("nivAhorrar") >= 2; "ahorrar_o_gastar" -> v("nivAhorrar") >= 1 || v("nivGastar") >= 1; "deudas_consumo" -> v("malas") > 0
            "deber_fragil" -> v("nivDeber") >= 2 || v("malas") > 0; "deuda_cara" -> v("dti") > 0.3 || v("tasaCara") > 20; "tiene_deudas" -> v("nDeudas") > 0
            "deuda_liberada" -> v("primeraLibre") > 0; "deuda_grande" -> v("deudaTotal") > v("ingM") * 12
            "metas_revisar" -> v("nMetas") == 0.0 || v("metasMal") > 0 || v("metasIrreales") > 0; "sin_pasivos" -> v("pasivos") < 0.05
            "listo_invertir" -> v("fondo") >= 3 && v("cons") >= 0.1; "una_fuente" -> v("nFuentes") <= 1 || v("cvIng") > 0.25
            else -> false
        }
    }

    /** Las {variables} de los textos de la biblioteca (las mismas de la web). */
    private fun variables(c: Map<String, Double>, plata: (Double) -> String, N1: (Double) -> String, P: (Double) -> String, textos: Map<String, String>): Map<String, String> {
        fun v(x: String) = c[x] ?: 0.0
        return mapOf("ingreso" to plata(v("ingM")), "gasto_pct" to P(v("gastoIng")), "deficit" to plata(v("deficitM")), "verde_ideal" to plata(v("ingM") * 0.5), "amarilla_ideal" to plata(v("ingM") * 0.3),
            "roja_ideal" to plata(v("ingM") * 0.2), "amarilla_pct" to P(v("amarilla")), "exceso_amarilla" to plata(v("excesoAm")), "tope_semanal" to plata(v("ingM") * 0.3 / 4.3),
            "exceso_verde" to plata(v("excesoVe")), "vivienda_pct" to P(v("vivienda")), "hormiga_mes" to plata(v("hormigaM")), "suscripciones_mes" to plata(v("suscM")), "tope_hormiga" to plata(v("ingM") * 0.03),
            "valor_hora" to plata(v("ingM") / 192), "ahorro_pct" to P(v("cons")), "aporte_inicial" to plata(maxOf(v("construyeM"), v("ingM") * 0.1)), "aporte_10" to plata(v("ingM") * 0.1),
            "meses_al_20" to "${maxOf(0, ceil((0.2 - v("cons")) * 100).toInt())}", "fondo_meses" to N1(v("fondo")), "gasto_fijo_mes" to plata(v("fijosM")), "fondo_3" to plata(v("fijosM") * 3),
            "fondo_6" to plata(v("fijosM") * 6), "falta_1mes" to plata(v("falta1")), "falta_3meses" to plata(v("falta3")), "aporte_fondo" to plata(maxOf(v("falta3") / 12, v("ingM") * 0.05)),
            "excedente_fondo" to plata(v("emergencia") - v("fijosM") * 6), "deudas_consumo" to "${v("malas").toInt()}", "deuda_total" to plata(v("deudaTotal")), "libre_en" to textos.getValue("libreEn"),
            "metodo" to textos.getValue("metodo"), "deuda_objetivo" to textos.getValue("objetivo"), "abono_extra" to plata(if (v("extra") > 0) v("extra") else v("ingM") * 0.05),
            "dti_pct" to P(v("dti")), "endeuda_pct" to P(v("endeuda")), "deuda_cara" to textos.getValue("cara"), "tasa_cara" to "${N1(v("tasaCara"))} %",
            "deuda_liberada" to textos.getValue("primeraLibre"), "cuota_liberada" to plata(v("cuotaLibre")), "metas_atrasadas" to "${v("metasMal").toInt()}", "aporte_metas" to plata(v("aporteMetas")),
            "margen" to plata(v("margen")), "pasivo_10" to plata(v("vidaM") * 0.1), "revision" to textos.getValue("revision"), "fecha_15" to textos.getValue("en15"))
    }
}
