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
    // Cómo dividir (igual que la web): lo esencial cabe en el 50 % de lo que entra y lo variable en el 30 %. Si una mochila se pasa,
    // el tope baja a cada bolsillo en la misma proporción; los bolsillos «fijo cada mes» (por defecto las deudas) no se recortan.
    class Fila(val c: String, val nom: String, val real: Double, val verde: Boolean, var fija: Boolean, val fijoP: Double) { var tope = 0.0; val exceso get() = max(0.0, real - tope) }
    fun mil(v: Double) = Math.round(v / 1000) * 1000.0
    val ingT = s.ing   // cifras reales del periodo, no promedios: el ingreso cambia cada mes y cada tope es una parte de lo que entra
    // La parte de cada bolsillo que viene de las cuentas fijas (lo que se anotó solo cada mes) no se recorta
    val fxB = com.rutaalacima.app.domain.model.Fijos.porBolsillo(libro.fijos, meses.distinct(), LocalDate.now())
    val base = Cuentas.categorias(Tipo.GAS, libro.propias, conQuitados = true).map { (c, mo) -> val r = Math.round(s.categorias[Tipo.GAS to c] ?: 0.0).toDouble()
        Fila(c, nom(c), r, mo == Mochila.VERDE, "gas:$c" in libro.fijosBol, min(r, Math.round(fxB[c] ?: 0.0).toDouble())) }.filter { it.real > 0 }
    data class Grupo(val verde: Boolean, val cuota: Double, val real: Double, val limite: Double, val filas: List<Fila>) { val topes get() = filas.sumOf { it.tope } }
    val grupos = listOf(true to .5, false to .3).map { (v, cuota) ->
        val xs = base.filter { it.verde == v }; val real = xs.sumOf { it.real }; val limite = cuota * ingT; val fijo = xs.sumOf { if (it.fija) it.real else it.fijoP }
        val f = if (ingT > 0 && real > limite) max(0.0, limite - fijo) / max(1.0, real - fijo) else 1.0
        xs.forEach { if (it.fijoP >= it.real) it.fija = true; it.tope = if (ingT == 0.0 || it.fija) it.real else it.fijoP + mil((it.real - it.fijoP) * max(f, .5)) }   // en un plan no se recorta más de la mitad de un bolsillo
        Grupo(v, cuota, real, limite, xs.sortedByDescending { it.real })
    }
    val filas = grupos.flatMap { it.filas }
    val sb = StringBuilder()
    sb.append("<h3 class=\"hb-h\">${g(R.string.hb_costo_t)}</h3><p class=\"hb-nota\">${g(R.string.hb_costo_base, n)}</p><div class=\"hb-kpis\">")
    listOf(R.string.hb_basico to basico, R.string.hb_completo to completo, R.string.hb_anual to reserva).forEach { (id, v) -> sb.append("<div><span>${g(id)}</span><b>${esc(plata(Math.round(v).toDouble()))}</b>${if (id == R.string.hb_anual) "<small>${g(R.string.hb_anual_d)}</small>" else ""}</div>") }
    sb.append("<div class=\"real\"><span>${g(R.string.hb_real)}</span><b>${esc(plata(Math.round(real).toDouble()))}</b>${if (ing > 0) "<small>${g(R.string.hb_pct, pct(real / ing))}</small>" else ""}</div></div>")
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
    if (ingT > 0) {
        sb.append("<h3 class=\"hb-h\">${g(R.string.hb_div_t)}</h3><p class=\"hb-nota\">${g(R.string.hb_div_base, n)} ${g(R.string.hb_div_d)}</p><table class=\"hb-t\"><thead><tr><th>${g(R.string.hb_c_bolsillo)}</th>" +
            listOf(R.string.hb_c_real, R.string.hb_c_pct, R.string.hb_c_tope, R.string.hb_c_ajuste).joinToString("") { "<th class=\"n\">${g(it)}</th>" } + "</tr></thead>")
        grupos.filter { it.filas.isNotEmpty() }.forEach { gr -> val pasa = gr.real > gr.limite
            sb.append("<tbody><tr class=\"hb-g\"><th>${g(if (gr.verde) R.string.hb_g_verde else R.string.hb_g_amarilla)} <small>${g(R.string.hb_ideal, pct(gr.cuota))}</small></th><td class=\"n\">${esc(plata(gr.real))}</td><td class=\"n ${if (pasa) "mal" else ""}\">${pct(gr.real / ingT)} %</td>" +
                "<td class=\"n\">${esc(plata(gr.topes))}</td><td class=\"n ${if (pasa) "mal" else "bien"}\">${if (pasa) g(R.string.hb_baja, plata(gr.real - gr.topes)) else g(R.string.hb_va_bien)}</td></tr>" +
                (if (pasa && gr.topes > gr.limite + 1000) "<tr class=\"hb-nota-f\"><td colspan=\"5\">${g(R.string.hb_g_nota, pct(gr.cuota))}</td></tr>" else ""))
            gr.filas.forEach { x -> sb.append("<tr><td>${esc(x.nom)}${if (x.fijoP > 0 && !x.fija) "<small class=\"suave\"> · ${g(R.string.hb_fijos_p, plata(x.fijoP))}</small>" else ""}</td><td class=\"n\">${esc(plata(x.real))}</td><td class=\"n\">${pct(x.real / ingT)} %</td><td class=\"n\"><b>${esc(plata(x.tope))}</b> <small class=\"suave\">${pct(x.tope / ingT)} %</small></td>" +
                "<td class=\"n ${if (x.exceso >= 1000) "mal" else "suave"}\">${if (x.fija) g(R.string.hb_cuota_fija) else if (x.exceso >= 1000) g(R.string.hb_baja, plata(x.exceso)) else "—"}</td></tr>") }
            sb.append("</tbody>")
        }
        sb.append("</table>")
        sb.append(topesMesHtml(ctx, libro, meses))   // tus topes mes a mes (igual que la web)
        val demas = filas.filter { it.exceso >= 1000 }.sortedByDescending { it.exceso }
        sb.append("<h3 class=\"hb-h\">${g(R.string.hb_demas_t)}</h3>")
        sb.append(if (demas.isEmpty()) "<p>${g(R.string.hb_demas_no)}</p>" else "<ul class=\"hb-l\">${demas.joinToString("") { "<li>${g(R.string.hb_demas_item, it.nom, pct(it.real / ingT), plata(it.real), pct(it.tope / ingT), plata(it.tope), plata(it.exceso))}</li>" }}</ul>")
        // Plan de 4 semanas: solo gastos variables (mochila amarilla) que se pasan; lo esencial se ajusta renegociando
        val variables = demas.filter { !it.verde }
        if (variables.isNotEmpty()) {
            fun sem(v: Double) = red(v / n / 4.33)   // semanas del promedio de los meses con datos
            sb.append("<h3 class=\"hb-h\">${g(R.string.hb_plan_t)}</h3><p class=\"hb-nota\">${g(R.string.hb_plan_d, n)}</p><div class=\"hb-planes\">")
            variables.take(3).forEach { x -> val meta = x.tope
                sb.append("<div class=\"hb-plan\"><h4>${esc(x.nom)}</h4><ol><li>${g(R.string.hb_sem1, plata(sem(x.real)))}</li><li>${g(R.string.hb_sem2, plata(red(sem(x.real) * .9)))}</li>" +
                    "<li>${g(R.string.hb_sem3, plata(red(sem(x.real) * .8)))}</li><li>${g(R.string.hb_sem4, plata(sem(meta)), plata(red(meta / n)))}</li></ol></div>") }
            sb.append("</div>")
        }
    }
    sb.append("<h3 class=\"hb-h\">${g(R.string.hb_habitos_t)}</h3><ul class=\"hb-l\"><li>${g(R.string.hb_h_pagate, plata(red(ing * libro.pctPagate / 100)))}</li><li>${g(R.string.hb_h_72)}</li><li>${g(R.string.hb_h_revision)}</li>" +
        "<li>${if (libro.anuales.isNotEmpty()) g(R.string.hb_h_anuales, plata(reserva)) else g(R.string.hb_h_sin_anuales)}</li></ul>")
    return sb.toString()
}
