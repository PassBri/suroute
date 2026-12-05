package com.rutaalacima.app.ui.finanzas

import android.content.Context
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Mochila
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* Costo de vida y hábitos para el PDF del análisis (igual que la web, 64-habitos.js, y el iPhone, Habitos.swift):
 * costo de vida, cómo dividir los gastos, en qué se gasta de más, plan de 4 semanas, hábitos y consejos.
 * Todo sale de lo anotado día a día, de los topes de la montaña y de los gastos del año. */

/** Lo sano de cada bolsillo de gasto, como parte del ingreso (los mismos del diagnóstico). */
private val SANO = mapOf("hogar" to .35, "alimentacion" to .15, "transporte" to .15, "salud" to .1, "educacion" to .15, "familia" to .1, "deudas" to .3,
    "diversion" to .1, "compras" to .05, "suscripciones" to .03, "hormiga" to .03, "otro" to .1)

fun habitosInformeHtml(ctx: Context, libro: Libro, meses: List<String>, plata: (Double) -> String): String {
    fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    fun g(id: Int, vararg a: Any) = esc(ctx.getString(id, *a))
    fun nom(c: String) = if (c.startsWith("u_")) libro.propias["gas"]?.firstOrNull { it.c == c }?.n ?: c
        else ctx.resources.getIdentifier("cu_cat_gas_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }
    fun red(v: Double) = Math.round(v / 100) * 100.0
    fun pct(v: Double) = (v * 100).roundToInt()
    val hoy = LocalDate.now().toString()
    val dias = libro.dias.filterKeys { f -> f <= hoy && meses.any { f.startsWith(it) } }.filterValues { it.isNotEmpty() }
    val n = max(1, dias.keys.map { it.take(7) }.distinct().size)          // por mes: solo los meses con algo anotado
    val s = Cuentas.sumar(dias.values.flatten(), libro.propias)
    val ing = s.ing / n; val verde = (s.mochilas[Mochila.VERDE] ?: 0.0) / n; val amarilla = (s.mochilas[Mochila.AMARILLA] ?: 0.0) / n
    val reserva = libro.cuotaReserva; val basico = verde; val completo = verde + amarilla; val real = completo + reserva
    val fondo = libro.total.categorias[Tipo.AHO to "emergencia"] ?: 0.0
    if (ing == 0.0 && completo == 0.0) return "<p class=\"vacio\">${g(R.string.hb_vacio)}</p>"
    val construye = if (ing > 0) (s.aho + s.inv) / n / ing else 0.0
    val deudas = (s.categorias[Tipo.GAS to "deudas"] ?: 0.0) / n
    val mesesFondo = if (basico > 0) fondo / basico else 0.0
    data class Fila(val nom: String, val real: Double, val sano: Double, val exceso: Double, val sugerido: Double)
    val filas = Cuentas.categorias(Tipo.GAS, libro.propias, conQuitados = true).map { (c, _) ->
        val r = (s.categorias[Tipo.GAS to c] ?: 0.0) / n; val sano = SANO[c] ?: .1; val lim = sano * ing
        Fila(nom(c), r, sano, if (ing > 0) max(0.0, r - lim) else 0.0, if (ing > 0) (Math.round(min(if (r > 0) r else lim, lim) / 1000) * 1000.0).takeIf { it > 0 } ?: lim else libro.topes["gas:$c"] ?: 0.0)
    }.filter { it.real > 0 }
    val sb = StringBuilder()
    sb.append("<h3 class=\"hb-h\">${g(R.string.hb_costo_t)}</h3><div class=\"hb-kpis\">")
    listOf(R.string.hb_basico to basico, R.string.hb_completo to completo, R.string.hb_anual to reserva).forEach { (id, v) -> sb.append("<div><span>${g(id)}</span><b>${esc(plata(v))}</b></div>") }
    sb.append("<div class=\"real\"><span>${g(R.string.hb_real)}</span><b>${esc(plata(real))}</b>${if (ing > 0) "<small>${g(R.string.hb_pct, pct(real / ing))}</small>" else ""}</div></div>")
    sb.append("<p class=\"hb-nota\">${g(R.string.hb_fondo, "%.1f".format(mesesFondo))}</p>")
    // Consejos
    val k = mutableListOf<String>()
    if (ing > 0 && real > ing) k += g(R.string.hb_k_deficit, plata(real - ing))
    if (ing > 0 && verde / ing > .5) k += g(R.string.hb_k_verde, pct(verde / ing))
    if (ing > 0 && amarilla / ing > .3) k += g(R.string.hb_k_amarilla, pct(amarilla / ing))
    if (ing > 0 && construye < .2) k += g(R.string.hb_k_construye, pct(construye), plata(red(max(0.0, .2 - construye) * ing)))
    if (basico > 0 && mesesFondo < 3) k += g(R.string.hb_k_fondo, plata(3 * basico - fondo))
    if (ing > 0 && deudas / ing > .3) k += g(R.string.hb_k_deudas, pct(deudas / ing))
    if (libro.topes.keys.none { it.startsWith("gas:") }) k += g(R.string.hb_k_topes)
    if (k.isEmpty()) k += g(R.string.hb_k_bien)
    sb.append("<h3 class=\"hb-h\">${g(R.string.hb_consejos_t)}</h3><ul class=\"hb-l\">${k.joinToString("") { "<li>$it</li>" }}</ul>")
    if (ing > 0) {
        sb.append("<h3 class=\"hb-h\">${g(R.string.hb_div_t)}</h3><p class=\"hb-nota\">${g(R.string.hb_div_d)}</p><table class=\"hb-t\"><thead><tr><th>${g(R.string.hb_c_bolsillo)}</th>" +
            listOf(R.string.hb_c_real, R.string.hb_c_pct, R.string.hb_c_sano, R.string.hb_c_tope).joinToString("") { "<th class=\"n\">${g(it)}</th>" } + "</tr></thead><tbody>")
        filas.sortedByDescending { it.real }.forEach { x -> sb.append("<tr class=\"${if (x.exceso > 0) "alto" else ""}\"><td>${esc(x.nom)}</td><td class=\"n\">${esc(plata(x.real))}</td><td class=\"n\">${pct(x.real / ing)} %</td><td class=\"n\">${pct(x.sano)} %</td><td class=\"n\"><b>${esc(plata(x.sugerido))}</b></td></tr>") }
        sb.append("</tbody></table>")
        val demas = filas.filter { it.exceso > 0 }.sortedByDescending { it.exceso }
        sb.append("<h3 class=\"hb-h\">${g(R.string.hb_demas_t)}</h3>")
        sb.append(if (demas.isEmpty()) "<p>${g(R.string.hb_demas_no)}</p>" else "<ul class=\"hb-l\">${demas.joinToString("") { "<li>${g(R.string.hb_demas_item, it.nom, plata(it.exceso), plata(it.exceso * 12))}</li>" }}</ul>")
        if (demas.isNotEmpty()) {
            fun sem(v: Double) = red(v / 4.33)
            sb.append("<h3 class=\"hb-h\">${g(R.string.hb_plan_t)}</h3><div class=\"hb-planes\">")
            demas.take(3).forEach { x -> val meta = max(x.sano * ing, x.real * .75)
                sb.append("<div class=\"hb-plan\"><h4>${esc(x.nom)}</h4><ol><li>${g(R.string.hb_sem1, plata(sem(x.real)))}</li><li>${g(R.string.hb_sem2, plata(red(sem(x.real) * .9)))}</li>" +
                    "<li>${g(R.string.hb_sem3, plata(red(sem(x.real) * .8)))}</li><li>${g(R.string.hb_sem4, plata(sem(meta)), plata(red(meta)))}</li></ol></div>") }
            sb.append("</div>")
        }
    }
    sb.append("<h3 class=\"hb-h\">${g(R.string.hb_habitos_t)}</h3><ul class=\"hb-l\"><li>${g(R.string.hb_h_pagate, plata(red(max(ing * .2, ing * construye))))}</li><li>${g(R.string.hb_h_72)}</li><li>${g(R.string.hb_h_revision)}</li>" +
        "<li>${if (libro.anuales.isNotEmpty()) g(R.string.hb_h_anuales, plata(reserva)) else g(R.string.hb_h_sin_anuales)}</li></ul>")
    return sb.toString()
}
