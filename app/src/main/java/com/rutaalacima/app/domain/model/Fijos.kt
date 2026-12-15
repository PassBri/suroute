package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

/**
 * Movimientos fijos, igual que la web (web/js/20-fijos.js): un gasto, ingreso, ahorro o inversión que se
 * repite cada mes el mismo día (arriendo, salario, internet…). Se guardan en "fin#fijos" del workbook "finanzas".
 * Cada mes aparecen solos en su día (sin pasar de hoy). Si se cambian en un día, ese mes queda como movimiento
 * propio (fx = id del fijo); si se quitan de un día, ese mes se salta; si se cambia el monto, rige desde este mes.
 */
object Fijos {
    const val CLAVE = "fin#fijos"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class Fijo(val id: String, val t: String, val m: Double, val c: String = "otro", val n: String = "", val dia: Int = 1,
                    val desde: String, val hasta: String = "", val saltar: List<String> = emptyList(),
                    /** La deuda que paga cada mes (Salir de deudas), si es una cuota. */
                    val d: String? = null,
                    /** De quién es (cuentas en pareja o en familia): "yo", el id de una persona o null = de todos. */
                    val q: String? = null)

    private val ser = ListSerializer(Fijo.serializer())
    fun leer(v: String?): List<Fijo> = if (v.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString(ser, v) }.getOrDefault(emptyList())
            .filter { it.m > 0 && Cuentas.Tipo.entries.any { t -> t.codigo == it.t } && Regex("\\d{4}-\\d{2}").matches(it.desde) }
            .map { if (Cuentas.norm(it.t, it.c) != it.c) it.copy(c = Cuentas.norm(it.t, it.c)) else it }
    fun escribir(l: List<Fijo>): String = if (l.isEmpty()) "" else json.encodeToString(ser, l)

    /** El día del fijo en ese mes (el 31 cae el último día de los meses cortos). */
    fun fecha(x: Fijo, ym: YearMonth): LocalDate = ym.atDay(x.dia.coerceIn(1, ym.lengthOfMonth()))
    fun activoEn(x: Fijo, ym: String) = ym >= x.desde && (x.hasta.isEmpty() || ym <= x.hasta) && ym !in x.saltar
    /** Cuánto suma un fijo en los meses [yms] (con [hastaHoy], solo los días que ya llegaron: lo que se anotó solo). */
    fun enMeses(x: Fijo, yms: List<String>, hoy: LocalDate, hastaHoy: Boolean = true): Double =
        yms.count { ym -> activoEn(x, ym) && (!hastaHoy || !fecha(x, YearMonth.parse(ym)).isAfter(hoy)) } * x.m
    /** Los fijos de gasto por bolsillo en esos meses: la parte del bolsillo que no se recorta en el plan del informe. */
    fun porBolsillo(l: List<Fijo>, yms: List<String>, hoy: LocalDate): Map<String, Double> =
        l.filter { it.t == "gas" }.groupBy { it.c }.mapValues { (_, xs) -> xs.sumOf { enMeses(it, yms, hoy) } }
    fun mesesDelAnio(a: Int) = (1..12).map { "%d-%02d".format(a, it) }

    /** Los movimientos virtuales de los fijos, por fecha: hasta hoy, o con [programados] hasta diciembre de este año
     *  (los de días que aún no llegan quedan marcados como programados: no cuentan en las sumas). */
    fun virtuales(l: List<Fijo>, hoy: LocalDate, programados: Boolean = false): Map<String, List<Cuentas.Mov>> {
        val r = mutableMapOf<String, MutableList<Cuentas.Mov>>()
        val tope = if (programados) YearMonth.of(hoy.year, 12) else YearMonth.from(hoy)
        l.forEach { x ->
            var ym = runCatching { YearMonth.parse(x.desde) }.getOrNull() ?: return@forEach
            val fin = if (x.hasta.isNotEmpty()) minOf(runCatching { YearMonth.parse(x.hasta) }.getOrDefault(tope), tope) else tope
            var n = 0
            while (ym <= fin && n++ < 600) {
                val f = fecha(x, ym)
                if (activoEn(x, ym.toString()) && (programados || !f.isAfter(hoy)))
                    r.getOrPut(f.toString()) { mutableListOf() } += Cuentas.Mov("fx-${x.id}", x.t, x.m, x.c, x.n, d = x.d, fx = x.id, q = x.q).also { it.virtual = true; it.prog = f.isAfter(hoy) }
                ym = ym.plusMonths(1)
            }
        }
        return r
    }

    /** Los fijos programados de los días que aún no llegan (hasta diciembre), sin los que ya se cambiaron a mano. */
    fun programados(dias: Map<String, List<Cuentas.Mov>>, l: List<Fijo>, hoy: LocalDate): Map<String, List<Cuentas.Mov>> =
        virtuales(l, hoy, programados = true).filterKeys { it > hoy.toString() }
            .mapValues { (f, vs) -> vs.filter { v -> dias[f].orEmpty().none { it.fx == v.fx } } }.filterValues { it.isNotEmpty() }

    /** Marcar «se repite cada mes» en un movimiento ya anotado el día [f]: nace un fijo desde ese mes. */
    fun desdeMovimiento(x: Cuentas.Mov, f: LocalDate, id: String): Fijo =
        Fijo(id, x.t, x.m, x.c, x.n, f.dayOfMonth, YearMonth.from(f).toString())

    /** Desmarcarlo en el mes [ym]: deja de repetirse desde el mes siguiente (si nació ese mes, desaparece). */
    fun dejarDesde(l: List<Fijo>, id: String, ym: YearMonth): List<Fijo> =
        l.mapNotNull { if (it.id != id) it else if (it.desde >= ym.toString()) null else it.copy(hasta = ym.minusMonths(1).toString()) }

    /** Une los fijos con lo guardado: el fijo no aparece el día que ya se cambió a mano (mismo fx). */
    fun unir(dias: Map<String, List<Cuentas.Mov>>, l: List<Fijo>, hoy: LocalDate): Map<String, List<Cuentas.Mov>> {
        if (l.isEmpty()) return dias
        val r = dias.toMutableMap()
        virtuales(l, hoy).forEach { (f, vs) ->
            val g = r[f].orEmpty()
            val nuevos = vs.filter { v -> g.none { it.fx == v.fx } }
            if (nuevos.isNotEmpty()) r[f] = nuevos + g
        }
        return r
    }

    /** Cambiar el monto: si el fijo ya corría en meses pasados, esos quedan con el monto de antes. */
    fun cambiarMonto(l: List<Fijo>, id: String, v: Double, hoy: LocalDate, nuevoId: String): List<Fijo> {
        val x = l.firstOrNull { it.id == id } ?: return l
        val hoyYm = YearMonth.from(hoy).toString()
        if (x.desde >= hoyYm) return l.map { if (it.id == id) it.copy(m = v) else it }
        val viejo = x.copy(hasta = YearMonth.from(hoy).minusMonths(1).toString(), saltar = x.saltar.filter { it < hoyYm })
        val nuevo = x.copy(id = nuevoId, m = v, desde = hoyYm, saltar = x.saltar.filter { it >= hoyYm })
        return l.flatMap { if (it.id == id) listOf(viejo, nuevo) else listOf(it) }   // queda en su mismo lugar de la lista
    }

    /** Dejar de repetir: este mes cuenta, los siguientes no. */
    fun parar(l: List<Fijo>, id: String, hoy: LocalDate): List<Fijo> {
        val hoyYm = YearMonth.from(hoy).toString()
        return l.mapNotNull { if (it.id != id) it else if (it.desde > hoyYm) null else it.copy(hasta = hoyYm) }
    }

    /** Fijos que no aparecen en [ym] porque empiezan después o se saltaron ese mes (igual que la web). */
    fun ausentes(l: List<Fijo>, ym: String): List<Fijo> {
        fun clave(x: Fijo) = "${x.t}|${x.n.ifBlank { x.c }.trim().lowercase()}"
        val yaEstan = l.filter { activoEn(it, ym) }.map(::clave).toSet()
        // Un fijo que ya se paró o se reemplazó (tiene «hasta») no se trae hacia atrás; tampoco uno igual a otro que ya está ese mes
        return l.filter { if (it.desde > ym) it.hasta.isEmpty() else ym in it.saltar && (it.hasta.isEmpty() || it.hasta >= ym) }
            .sortedByDescending { it.desde }
            .distinctBy(::clave).filter { clave(it) !in yaEstan }
    }

    /** Trae esos fijos a [ym]: solo ese mes; los meses intermedios quedan saltados, sin cambios. */
    fun traerA(l: List<Fijo>, ym: YearMonth): List<Fijo> {
        val k = ym.toString(); val ids = ausentes(l, k).map { it.id }.toSet()
        return l.map { x ->
            if (x.id !in ids) x
            else {
                val entre = if (x.desde > k) generateSequence(ym.plusMonths(1)) { it.plusMonths(1) }.takeWhile { it.toString() < x.desde }.take(600).map { it.toString() }.toList() else emptyList()
                x.copy(desde = minOf(x.desde, k), saltar = (x.saltar + entre).distinct() - k)
            }
        }
    }

    /** Los fijos activos en [ym] que repiten concepto (el mismo sueldo dos veces se contaría doble). */
    fun repetidos(l: List<Fijo>, ym: String): Set<String> {
        fun clave(x: Fijo) = "${x.t}|${x.n.ifBlank { x.c }.trim().lowercase()}"
        return l.filter { activoEn(it, ym) }.groupBy(::clave).values.filter { it.size > 1 }.flatten().map { it.id }.toSet()
    }

    /** Quitar un fijo repetido desde [ym]: si nació ese mes o después, desaparece; si no, termina el mes anterior. */
    fun quitarDesde(l: List<Fijo>, id: String, ym: YearMonth): List<Fijo> =
        l.mapNotNull { if (it.id != id) it else if (it.desde >= ym.toString()) null else it.copy(hasta = ym.minusMonths(1).toString()) }

    fun saltar(l: List<Fijo>, id: String, ym: String, si: Boolean): List<Fijo> =
        l.map { if (it.id != id) it else it.copy(saltar = if (si) (it.saltar + ym).distinct() else it.saltar - ym) }
}
