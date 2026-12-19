package com.rutaalacima.app.ui.finanzas

import com.rutaalacima.app.ui.components.TapasInforme
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.DiagnosticoFin
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.MetasFin
import com.rutaalacima.app.domain.model.Negocio
import com.rutaalacima.app.domain.model.Salud
import com.rutaalacima.app.domain.model.IndLibro
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Análisis financiero en PDF (igual que informeFinanciero en la web): se elige el periodo (últimos 12 meses o
 * un año) y las secciones; se arma como página con el mismo estilo de la web y se abre el diálogo de impresión
 * del sistema, donde se elige «Guardar como PDF». Los textos están en assets/informe/<idioma>.json y el estilo
 * en assets/informe/estilo.css (los usa también el iPhone).
 */
object InformeFinanciero {
    /** Las partes del informe y sus capítulos, en el orden en que se leen (igual que la web y el iPhone). */
    val PARTES = listOf(listOf("resumen", "balance", "meses", "grafica", "recortes", "dias", "montana"), listOf("salud", "indicadores", "diagnostico"),
        listOf("patrimonio", "deudas", "fijos", "negocio"), listOf("habitos", "plan", "metas", "hitos"))
    val SECCIONES = PARTES.flatten() - "plan" - "indicadores"   // el plan sale del análisis (se elige con «diagnostico»); el resumen ejecutivo es un PDF aparte
    private val IDIOMAS = setOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")
    private const val PREFS = "informe_fin"

    /** Textos del informe en el idioma del teléfono (español si no hay). */
    class Tx(private val o: JsonObject) {
        fun t(k: String, vararg v: Pair<String, Any>): String {
            var s = o[k]?.jsonPrimitive?.content ?: k
            v.forEach { (a, b) -> s = s.replace("{$a}", b.toString()) }
            return s
        }
        private fun de(g: String, k: String, v: Array<out Pair<String, Any>>): String {
            var s = o[g]?.jsonObject?.get(k)?.jsonPrimitive?.content ?: k
            v.forEach { (a, b) -> s = s.replace("{$a}", b.toString()) }
            return s
        }
        /** Textos del Índice SuRoute del libro y de la montaña de 8 niveles. */
        fun mt(k: String, vararg v: Pair<String, Any>) = de("mt", k, v)
        fun mtTexto(k: String) = de("mt", k, emptyArray())
        /** Textos de la gráfica del ascenso (indicadores y cifras de analista). */
        fun gr(k: String, vararg v: Pair<String, Any>) = de("gr", k, v)
        /** Textos del balance: mochilas y «¿A dónde fue tu dinero?». */
        fun asc(k: String, vararg v: Pair<String, Any>) = de("asc", k, v)
        /** Textos del día impreso (Mi ruta). */
        fun dia(k: String, vararg v: Pair<String, Any>) = de("dia", k, v)
        /** Textos del Registro impreso. */
        fun reg(k: String, vararg v: Pair<String, Any>) = de("reg", k, v)
        /** Textos de las portadas y contraportadas de los informes. */
        fun tapa(k: String, vararg v: Pair<String, Any>) = de("tapa", k, v)
        /** Textos del informe de la Brújula. */
        fun bru(k: String, vararg v: Pair<String, Any>) = de("bru", k, v)
        /** Textos de «Firmas y nombre» de los informes. */
        fun fir(k: String, vararg v: Pair<String, Any>) = de("fir", k, v)
        /** Textos del resumen ejecutivo, el dinero a la mano, la fórmula del ISF y las recomendaciones con cifras. */
        fun ej(k: String, vararg v: Pair<String, Any>) = de("ej", k, v)
        /** Textos de «¿Dónde recortar?». */
        fun rc(k: String, vararg v: Pair<String, Any>) = de("rc", k, v)
        fun sec(k: String): Pair<String, String> = o["secs"]?.jsonObject?.get(k)?.jsonArray?.let { it[0].jsonPrimitive.content to it[1].jsonPrimitive.content } ?: (k to "")
    }
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in IDIOMAS) it else "es" }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("informe/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") })
    }

    /** Las secciones de la última descarga (todas la primera vez). */
    fun elegidas(ctx: Context): Set<String> {
        val pr = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val vistas = pr.getString("vistas", null)?.split(",")?.toSet() ?: SECCIONES.toSet()
        // Una sección nueva (que la persona aún no ha visto en la lista) llega marcada, igual que la web
        return pr.getString("secs", null)?.split(",")?.filter { it in SECCIONES }?.toSet()?.takeIf { it.isNotEmpty() }?.plus(SECCIONES.filter { it !in vistas }) ?: SECCIONES.toSet()
    }
    fun recordar(ctx: Context, s: Set<String>) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("secs", s.joinToString(",")).putString("vistas", SECCIONES.joinToString(",")).apply()

    private fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun pct(v: Double) = NumberFormat.getNumberInstance(Locale.getDefault()).apply { maximumFractionDigits = 1 }.format(v * 100) + " %"
    private fun num(v: Double) = NumberFormat.getNumberInstance(Locale.getDefault()).apply { maximumFractionDigits = 2 }.format(v)
    private fun s(ctx: Context, n: String) = ctx.resources.getIdentifier(n, "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else n }
    private fun mayus(t: String) = t.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    private fun nomMes(ym: String) = runCatching { YearMonth.parse(ym).let { mayus(it.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())) + " " + it.year } }.getOrDefault(ym)
    private fun mesCorto(ym: String) = runCatching { mayus(YearMonth.parse(ym).month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault()).trimEnd('.')) }.getOrDefault(ym)
    private fun mesesDespues(n: Int): String = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()).format(YearMonth.now().plusMonths(n.toLong()))
    private fun fechaLarga(f: String) = runCatching { LocalDate.parse(f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }.getOrDefault(f)
    private val RC_COLORES = listOf("#7A2E1F", "#2F5D7C", "#B07D2B", "#3E7A5A", "#6A4A7E", "#C0663A", "#4F6D7A", "#9AA0A6")
    private fun gastosCat(libro: Libro, ym: String): Map<String, Double> =
        libro.suma("$ym-").categorias.filter { it.key.first == Cuentas.Tipo.GAS && it.value > 0 }.mapKeys { it.key.second }

    /** «¿Dónde recortar?» del informe: el mismo HTML que recortesInforme en la web y en el iPhone. */
    internal fun recortesHtml(tx: Tx, libro: Libro, meses: List<String>, plata: (Double) -> String, nomCat: (Cuentas.Tipo, String) -> String, esc: (String) -> String): String {
        class M(val ym: String, val c: Map<String, Double>) { val total = c.values.sum() }
        val mm = meses.map { M(it, gastosCat(libro, it)) }
        val foco = mm.lastOrNull { it.total > 0 } ?: return ""
        val previos = (1..12).asSequence().map { YearMonth.parse(foco.ym).minusMonths(it.toLong()).toString() }.map { gastosCat(libro, it) }.filter { it.isNotEmpty() }.take(3).toList()
        val tot = mutableMapOf<String, Double>(); mm.forEach { x -> x.c.forEach { (k, v) -> tot[k] = (tot[k] ?: 0.0) + v } }
        data class C(val k: String, val n: String, val v: Double, val este: Double, val prom: Double?, val serie: List<Double>) { val dif get() = prom?.let { este - it } }
        val cats = tot.entries.sortedByDescending { it.value }.map { (k, v) ->
            C(k, nomCat(Cuentas.Tipo.GAS, k), v, foco.c[k] ?: 0.0, if (previos.isEmpty()) null else previos.sumOf { it[k] ?: 0.0 } / previos.size, mm.map { it.c[k] ?: 0.0 }) }
        val sub = cats.filter { c -> val d = c.dif; d != null && d > 0 && d >= max(1.0, (c.prom ?: 0.0) * 0.1) }.sortedByDescending { it.dif }.take(3)
        val m = nomMes(foco.ym)
        fun unir(xs: List<String>) = if (xs.size <= 1) xs.joinToString("") else tx.rc("y", "a" to xs.dropLast(1).joinToString(", "), "b" to xs.last())
        val h = StringBuilder()
        h.append("<p class=\"rc-i\">${esc(when (previos.size) { 0 -> tx.rc("intro0", "m" to m); 1 -> tx.rc("intro1", "m" to m); else -> tx.rc("introN", "m" to m, "n" to previos.size) } + " " + tx.rc("barras"))}</p>")
        if (previos.isNotEmpty() && sub.isNotEmpty())
            h.append("<div class=\"rc-c\"><p><b>${esc(tx.rc("mas", "m" to m, "c" to unir(sub.map { it.n })))}</b></p><p>${esc(tx.rc(if (sub.size > 1) "vuelve" else "vuelve1", "v" to plata(Math.round(sub.sumOf { it.dif ?: 0.0 }).toDouble())))}</p></div>")
        else h.append("<p class=\"rc-n\">${esc(if (previos.isNotEmpty()) tx.rc("bien", "m" to m) else tx.rc("sinPrev", "m" to m))}</p>")
        fun cambio(c: C): String { val d = c.dif ?: return "—"; val p = c.prom ?: 0.0
            if (abs(d) < max(1.0, p * 0.05)) return "<small>${esc(tx.rc("igual"))}</small>"
            return "<span class=\"${if (d > 0) "rc-sube" else "rc-baja"}\">${if (d > 0) "▲" else "▼"} ${plata(abs(d))}${if (p > 0) " (${if (d > 0) "+" else "−"}${Math.round(abs(d) / p * 100)} %)" else ""}</span>" }
        fun mini(c: C): String { val mx = max(1.0, c.serie.max())
            return "<span class=\"rc-mini\">" + c.serie.mapIndexed { i, v -> "<i class=\"${if (mm[i].ym == foco.ym) "f" else ""}\" style=\"height:${if (v > 0) Math.round(max(8.0, v / mx * 100)) else 0}%\"></i>" }.joinToString("") + "</span>" }
        h.append("<table class=\"rc-t\"><thead><tr><th>${esc(tx.rc("cCat"))}</th><th class=\"n\">${esc(m)}</th><th class=\"n\">${esc(tx.rc("cProm"))}</th><th class=\"n\">${esc(tx.rc("cCambio"))}</th><th class=\"rc-mm\">${esc(tx.rc("cMeses"))}</th></tr></thead><tbody>")
        cats.take(12).forEach { c -> h.append("<tr><th>${esc(c.n)}<br><small>${esc(tx.rc("periodo", "v" to plata(c.v)))}</small></th><td class=\"n\">${plata(c.este)}</td><td class=\"n\">${c.prom?.let { plata(Math.round(it).toDouble()) } ?: "—"}</td><td class=\"n\">${cambio(c)}</td><td class=\"rc-mm\">${mini(c)}</td></tr>") }
        h.append("</tbody></table>")
        if (cats.size > 12) h.append("<p class=\"rc-ayuda\">${esc(tx.rc("masCats", "n" to cats.size - 12))}</p>")
        val top = cats.take(7).map { it.k }; fun idx(k: String) = top.indexOf(k).let { if (it < 0) 7 else it }
        val maxMes = max(1.0, mm.maxOf { it.total }); val variosAnios = meses.map { it.take(4) }.distinct().size > 1
        h.append("<div class=\"rc-anio\"><h3 class=\"sub-h\">${esc(tx.rc("franja"))}</h3><p class=\"rc-ayuda\">${esc(tx.rc("franjaAyuda"))}</p><div class=\"rc-fr\">")
        mm.forEach { x ->
            h.append("<div class=\"rc-m${if (x.ym == foco.ym) " f" else ""}\"><span>${esc(mesCorto(x.ym))}${if (variosAnios) " " + x.ym.substring(2, 4) else ""}</span><span class=\"rc-b\">")
            if (x.total > 0) h.append("<span style=\"width:${"%.1f".format(Locale.US, max(4.0, x.total / maxMes * 100))}%\">" +
                x.c.entries.sortedBy { idx(it.key) }.joinToString("") { "<i style=\"flex:${Math.round(it.value)};background:${RC_COLORES[idx(it.key)]}\"></i>" } + "</span>")
            h.append("</span><b>${if (x.total > 0) corto(x.total) else "—"}</b></div>")
        }
        h.append("</div><div class=\"leyenda rc-ley\">")
        cats.take(7).forEachIndexed { i, c -> h.append("<span><i style=\"background:${RC_COLORES[i]}\"></i>${esc(c.n)}</span>") }
        if (cats.size > 7) h.append("<span><i style=\"background:${RC_COLORES[7]}\"></i>${esc(tx.rc("otras"))}</span>")
        return h.append("</div></div>").toString()
    }

    private fun corto(v: Double): String {
        val a = abs(v); val nf = { x: Double, d: Int -> NumberFormat.getNumberInstance(Locale.getDefault()).apply { maximumFractionDigits = d }.format(x) }
        return (if (v < 0) "−" else "") + when { a >= 1e6 -> nf(a / 1e6, 1) + " M"; a >= 1e3 -> nf(a / 1e3, 0) + " k"; else -> nf(a, 0) }
    }

    /** Una de las tres prioridades del resumen ejecutivo. */
    private data class Prio(val dim: String, val nivel: String, val t: String, val dato: String, val como: String)

    /** Lo que el catálogo marca como activo (assets/planes/precios.json), para el resumen ejecutivo: «Nombre precio cuándo · lema». */
    private fun planesActivos(ctx: Context, tx: Tx): List<String> = runCatching {
        val o = Json.parseToJsonElement(ctx.assets.open("planes/precios.json").bufferedReader().use { it.readText() }).jsonObject
        val lang = Locale.getDefault().language
        val trad = (o["textos"]?.jsonObject?.get(lang) ?: o["textos"]?.jsonObject?.get("es"))?.jsonObject?.get("items")?.jsonObject
        (o["items"]?.jsonArray ?: return emptyList()).map { it.jsonObject }.filter { it["activo"]?.jsonPrimitive?.content == "true" && (it["precio"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0) > 0 }.take(4).map { x ->
            val id = x["id"]?.jsonPrimitive?.content.orEmpty(); val t = trad?.get(id)?.jsonObject
            val nombre = t?.get("nombre")?.jsonPrimitive?.content ?: x["nombre"]?.jsonPrimitive?.content.orEmpty()
            val lema = t?.get("lema")?.jsonPrimitive?.content ?: x["lema"]?.jsonPrimitive?.content.orEmpty()
            val precio = "$" + NumberFormat.getNumberInstance(Locale("es", "CO")).format(x["precio"]!!.jsonPrimitive.content.toDouble())
            val cuando = when (x["periodo"]?.jsonPrimitive?.content) { "mes" -> tx.ej("mes"); "anio" -> tx.ej("anio"); else -> tx.ej("unico") }
            "<b>${esc(nombre)}</b> $precio ${esc(cuando)}" + if (lema.isNotBlank()) " · <small>${esc(lema)}</small>" else ""
        }
    }.getOrDefault(emptyList())

    /** Un texto del grupo «mt» (Índice SuRoute del libro y montaña de 8 niveles), en el idioma de la persona. */
    fun mt(ctx: Context, k: String): String = textos(ctx).mtTexto(k)

    /** La frase del nivel con su razón real (igual que la web): nunca dice «sale más de lo que entra» si el flujo es positivo. */
    fun nivelDesc(ctx: Context, r: Salud.Resultado): String? {
        val n = r.nivel ?: return null
        val v = r.indicadores.associate { it.clave to it.valor }; val flujo = v["flujo"] ?: 0.0
        fun razon() = ctx.getString(when {
            flujo < 0 -> R.string.cu_nv_def
            (v["dti"] ?: 0.0) > 0.4 || (v["endeuda"]?.takeIf { it.isFinite() } ?: 0.0) > 0.5 -> R.string.cu_nv_deuda
            (v["fondo"] ?: 0.0) < 1 -> R.string.cu_nv_sinfondo
            else -> R.string.cu_nv_margen })
        return when (n) {
            Salud.Nivel.EXCELENTE -> ctx.getString(R.string.cu_nivel_excelente_d)
            Salud.Nivel.BUENA -> ctx.getString(R.string.cu_nivel_buena_d)
            Salud.Nivel.MODERADA -> if (r.topeAlarma) mt(ctx, "bt_tope").replace("{n}", "${r.isf}").replace("{x}", r.alarmas.joinToString(" · ") { mt(ctx, "i_$it").lowercase() })
                else if (flujo < 0) razon() + " " + ctx.getString(R.string.cu_nv_imprevisto) else Ambito.txt(ctx, R.string.cu_nivel_moderada_d)
            Salud.Nivel.RIESGO -> razon() + " " + ctx.getString(R.string.cu_nv_empieza)
        }
    }

    /** Qué hacer con un indicador por mejorar, con las cifras de la persona y según su estado (no un consejo general). */
    private fun recomienda(ctx: Context, tx: Tx, x: Salud.Indicador, r: Salud.Resultado, plata: (Double) -> String, nomCat: (Cuentas.Tipo, String) -> String, moch: (String) -> Cuentas.Mochila?): String {
        val n = r.meses.toDouble(); val ing = r.suma.ing / n
        fun pl(v: Double) = plata(Math.round(v).toDouble())
        fun pc(v: Double) = "${Math.round(v * 100)} %"
        val v = r.indicadores.associate { it.clave to it.valor }
        val gas = r.suma.categorias.filterKeys { it.first == Cuentas.Tipo.GAS }
        val amar = gas.filterKeys { moch(it.second) != Cuentas.Mochila.VERDE }.maxByOrNull { it.value }
        val verde = gas.filterKeys { moch(it.second) == Cuentas.Mochila.VERDE }.maxByOrNull { it.value }
        val a = amar?.let { tx.ej("amarTop", "c" to esc(nomCat(Cuentas.Tipo.GAS, it.key.second)), "v" to pl(it.value / n)) } ?: tx.ej("amarNada")
        val flujo = v["flujo"] ?: 0.0; val libre = ing * flujo; val construye = (r.suma.aho + r.suma.inv) / n
        return when (x.clave) {
            "flujo" -> if (flujo < 0) tx.ej("flujoNeg", "v" to pl(-libre), "a" to a) else tx.ej("flujoPos", "v" to pl(libre), "f" to pl(maxOf(0.0, 0.2 * ing - libre)), "a" to a)
            "liquidez" -> (v["liquidez"] ?: 0.0).let { l -> if (l < 1) tx.ej("liqNeg", "x" to num(l), "v" to pl(-libre), "a" to a)
                else tx.ej("liqPos", "x" to num(l), "v" to pl(maxOf(0.0, ing - ing / 1.2 - libre)), "a" to a) }
            "ahorro" -> tx.ej("ahorro", "v" to pl(r.suma.aho / n), "d" to pl(ing * 0.1))
            "construye" -> tx.ej("construye", "v" to pl(construye), "m" to pl(ing * 0.2), "p" to pl(ing * 0.01))
            "dti" -> tx.ej("dti", "p" to pc(v["dti"] ?: 0.0), "v" to pl(r.deudaMes))
            "gasto" -> tx.ej("gasto", "v" to pl(r.suma.gas / n), "p" to pc(v["gasto"] ?: 0.0),
                "f" to (verde?.let { tx.ej("gastoFijo", "c" to esc(nomCat(Cuentas.Tipo.GAS, it.key.second)), "v" to pl(it.value / n)) } ?: ""), "a" to a)
            "fondo" -> { val fx = r.fijos / n; val f3 = maxOf(0.0, 3 * fx - r.fondoReal)
                tx.ej("fondoR", "v" to pl(r.fondoReal), "m" to pl(3 * fx), "f" to pl(f3)) +
                    if (r.libreCaja > 0) tx.ej("fondoCaja", "v" to pl(r.libreCaja), "p" to "${minOf(100, Math.round((r.libreCaja + r.fondoReal) / (3 * fx).coerceAtLeast(1.0) * 100).toInt())} %")
                    else tx.ej("fondoMes", "v" to pl(f3 / 12)) }
            "endeuda" -> tx.ej("endeuda", "p" to (v["endeuda"]?.takeIf { it.isFinite() }?.let { pc(it) } ?: "100 %+"), "v" to pl(r.pasivos))
            "pasivos" -> tx.ej("pasivos", "v" to pl(ing * 0.05))
            "libertad" -> tx.ej("libertad", "p" to pc(v["libertad"] ?: 0.0))
            "buenas" -> tx.ej("buenas")
            "netoing" -> tx.ej("netoing", "n" to num(v["netoing"] ?: 0.0), "v" to pl(construye))
            "liqcorr" -> tx.ej("liqcorr", "n" to num(v["liqcorr"] ?: 0.0))
            else -> esc(s(ctx, "cu_ind_${x.clave}_d"))
        }
    }

    private fun valor(ctx: Context, i: Salud.Indicador) = when (i.clave) {
        "liquidez", "libertad", "netoing", "liqcorr", "rotneg" -> num(i.valor)
        "fondo" -> ctx.getString(R.string.cu_meses_x, num(i.valor))
        "endeuda" -> if (i.valor.isInfinite()) ctx.getString(R.string.cu_sin_activos) else pct(i.valor)
        else -> pct(i.valor)
    }
    private fun meta(ctx: Context, k: String) = when (k) {
        "flujo", "construye", "pasivos" -> "20 %"; "ahorro" -> "10 %"; "dti" -> "30 %"; "gasto" -> "70 %"; "endeuda" -> "30 %"; "buenas" -> "50 %"; "rendact" -> "4 %"
        "liquidez" -> num(1.2); "libertad", "liqcorr", "rotneg" -> num(1.0); "fondo" -> ctx.getString(R.string.cu_meses_x, "3–6"); "netoing" -> ctx.getString(R.string.cu_meta_anio); else -> ""
    }

    /** Las siete fases del Viaje Transformativo en tus finanzas: en qué fase vas y cuáles tienen ya su evidencia (igual que la web). */
    private fun faseFinHtml(ctx: Context, libro: Libro): String = runCatching {
        val f = libro.fases(); val t = com.rutaalacima.app.ui.ruta.TvtInforme
        t.bloque(ctx, ctx.getString(com.rutaalacima.app.R.string.tvt_inf_fin, f.ciclo), t.que(ctx, "fin"), f.ev.map { it.ok to "" }, f.actual, false)
    }.getOrDefault("")

    /** La versión esencial (unas 8 páginas): lo que se lee y se usa, sin repetir lo mismo en varias secciones (igual que la web y el iPhone). */
    val SEC_ESENCIAL = setOf("resumen", "meses", "recortes", "indicadores", "patrimonio", "deudas", "plan")
    fun html(ctx: Context, libro: Libro, anio: Int?, secs: Set<String>, titular: String = "", elegidos: List<String>? = null, resumen: Boolean = false, esencial: Boolean = false): String {
        val tx = textos(ctx); val si = { k: String -> if (esencial) k in SEC_ESENCIAL else k in secs }
        val plata: (Double) -> String = { Cuentas.formato(it, libro.moneda) }
        val sel = elegidos?.distinct()?.sorted()?.takeIf { it.isNotEmpty() }   // los meses que la persona eligió
        val r = libro.salud(anio, sel?.toSet())
        val d = libro.deudasDatos; val lista = libro.deudas; val plan = Deudas.plan(lista, d.metodo, d.extra)
        val hoy = LocalDate.now(); val ymHoy = YearMonth.from(hoy).toString()
        val conMovs = libro.dias.keys.filter { libro.dias[it].orEmpty().isNotEmpty() && it <= hoy.toString() }.sorted()
        val meses = if (sel != null) sel else if (anio != null) (1..12).map { "%d-%02d".format(anio, it) }.filter { it <= ymHoy }
            else conMovs.map { it.take(7) }.distinct().takeLast(12)
        val periodo = when { sel != null -> if (sel.size == 1) nomMes(sel[0]) else if (sel.size <= 3) sel.joinToString(" · ") { nomMes(it) } else "${nomMes(sel.first())} – ${nomMes(sel.last())} · " + tx.t("mesesN", "n" to sel.size)
            anio != null -> tx.t("anio", "a" to anio); meses.isEmpty() -> tx.t("sinMovs")
            else -> "${nomMes(meses.first())} – ${nomMes(meses.last())} · " + if (meses.size == 1) tx.t("mes1") else tx.t("mesesN", "n" to meses.size) }
        val fecha = hoy.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
        val est = mapOf(Salud.Estado.OK to Triple(ctx.getString(R.string.cu_est_ok), "#1E7B4A", "#E3F2E9"), Salud.Estado.MEDIO to Triple(ctx.getString(R.string.cu_est_medio), "#8A5A00", "#FBEFD8"),
            Salud.Estado.BAJO to Triple(ctx.getString(R.string.cu_est_bajo), "#B3261E", "#FBE4E2"), Salud.Estado.NA to Triple("—", "#5A666B", "#EEF1F2"))
        fun pill(e: Salud.Estado, txt: String? = null) = est.getValue(e).let { "<span class=\"pill\" style=\"color:${it.second};background:${it.third}\">${esc(txt ?: it.first)}</span>" }
        val nivelColor = r.isf?.let { if (it >= 80) "#1E7B4A" else if (it >= 60) "#2E7D52" else if (it >= 40) "#B7791F" else "#B3261E" } ?: "#5A666B"
        val nivel = r.nivel?.let {
            when (it) { Salud.Nivel.EXCELENTE -> R.string.cu_nivel_excelente to R.string.cu_nivel_excelente_d; Salud.Nivel.BUENA -> R.string.cu_nivel_buena to R.string.cu_nivel_buena_d
                Salud.Nivel.MODERADA -> R.string.cu_nivel_moderada to R.string.cu_nivel_moderada_d; Salud.Nivel.RIESGO -> R.string.cu_nivel_riesgo to R.string.cu_nivel_riesgo_d }
        }
        val nomInd = { k: String -> s(ctx, "cu_ind_$k") }
        val buenos = r.indicadores.filter { it.estado == Salud.Estado.OK }
        val malos = r.indicadores.filter { it.estado == Salud.Estado.BAJO || it.estado == Salud.Estado.MEDIO }.sortedBy { if (it.estado == Salud.Estado.BAJO) 0 else 1 }
        val vivas = lista.filter { it.actual > 0 }
        fun nomCat(t: Cuentas.Tipo, c: String) = if (c.startsWith("u_")) libro.propias[t.codigo]?.firstOrNull { it.c == c }?.n ?: c else s(ctx, "cu_cat_${t.codigo}_$c").let { if (it.startsWith("cu_cat_")) c else it }
        fun h2(t: String) = "<h2><span>§N§</span>${esc(t)}</h2>"  // se numera al final, en el orden de las partes
        fun tabla(cab: List<String>, filas: List<String>, cls: String = "") =
            "<table class=\"$cls\"><thead><tr>${cab.mapIndexed { i, c -> "<th${if (i > 0) " class=\"n\"" else ""}>${esc(c)}</th>" }.joinToString("")}</tr></thead><tbody>${filas.joinToString("")}</tbody></table>"
        fun tr(cels: List<String>, cls: String = "") = "<tr class=\"$cls\">${cels.mapIndexed { i, c -> if (i > 0) "<td class=\"n\">$c</td>" else "<th>$c</th>" }.joinToString("")}</tr>"
        fun neg(v: Double) = "<span class=\"${if (v < 0) "neg" else ""}\">${plata(v)}</span>"
        val mochDe: (String) -> Cuentas.Mochila? = { c -> Cuentas.categorias(Cuentas.Tipo.GAS, libro.propias, conQuitados = true).firstOrNull { it.first == c }?.second }
        fun n2(v: Double) = num(v)
        // Tu dinero a la mano: tres cosas distintas que antes se sumaban (igual que la web)
        val fondoMeses = r.indicadores.firstOrNull { it.clave == "fondo" }?.valor
        val caja = if (r.fijos > 0 || r.efectivo > 0) "<div class=\"kpis caja3\"><div class=\"kpi\"><span>${esc(tx.ej("efectivo"))}</span><b>${plata(Math.round(r.efectivo).toDouble())}</b><small>${esc(tx.ej("efectivoD"))}</small></div>" +
            "<div class=\"kpi\"><span>${esc(tx.ej("comp"))}</span><b>${plata(Math.round(r.comprometido).toDouble())}</b><small>${esc(tx.ej("compD"))}</small></div>" +
            "<div class=\"kpi\"><span>${esc(tx.ej("fondo"))}</span><b class=\"${if ((fondoMeses ?: 0.0) < 1) "neg" else ""}\">${plata(Math.round(r.fondoReal).toDouble())}</b><small>${fondoMeses?.let { esc(tx.ej("fondoD", "n" to n2(it))) } ?: "—"}</small></div></div>" else ""
        // La fórmula del ISF publicada: el promedio de las cuatro dimensiones, y debajo los indicadores que ubican cada una
        /* Los índices publicados (igual que la web): el Índice de Salud Financiera SuRoute del libro Cima financiera, el de Ascenso
         * (los mismos 10, continuos), la rúbrica de 5 dimensiones y el lugar en la montaña de 8 niveles. */
        fun formulaIsf(dims: List<DiagnosticoFin.Dim>?): String {
            val isfV = r.isf ?: return ""
            fun m(k: String) = tx.mt(k)
            fun sem(c: String?) = if (c == null) "—" else "<span class=\"sem sem-$c\">${esc(m("sem_$c"))}</span>"
            val banda = Ambito.txt(ctx, when (r.nivel) { Salud.Nivel.EXCELENTE -> R.string.cu_nivel_excelente; Salud.Nivel.MODERADA -> R.string.cu_nivel_moderada; else -> R.string.cu_nivel_riesgo })
            val validos = r.indLibro.filter { it.color != null }
            val pct: (Double) -> String = { v -> n2(v * 100) + " %" }
            var h = "<h3 class=\"sub-h\">${esc(m("isfLibT").replace("{n}", "$isfV").replace("{b}", banda))}</h3>" +
                "<p class=\"isf-f\">${esc(Ambito.txt(ctx, m("isfLibF")).replace("{p}", plata(Math.round(r.ingPrudente).toDouble())))}${if (validos.size < 10) " " + esc(m("isfLibParcial").replace("{n}", "${validos.size}")) else ""}</p>" +
                tabla(listOf(tx.ej("colInd"), m("colFormula"), m("colValor"), m("colSem"), tx.ej("colPts")),
                    r.indLibro.map { x -> tr(listOf(esc(m("i_${x.k}")), "<small class=\"fx\">${esc(m("f_${x.k}"))}<br>${esc(m("c_${x.k}").replace("{u}", n2(IndLibro.USURA_EA)))}</small>",
                        esc(valorLibro(ctx, x, pct)), sem(x.color), if (x.color != null) "${x.pts}" else "—")) } + tr(listOf(esc(tx.ej("tuIndice")), "", "", esc(banda), "$isfV"), "total"))
            // Los diez signos vitales en gráfica (como en la pantalla): cada barra es el camino al verde; la línea, el inicio del amarillo
            h += "<!--isf-fin-->"
            h += "<h3 class=\"sub-h\">${esc(m("grafInfT"))}</h3><p class=\"isf-f\">${esc(m("grafD"))}</p><div class=\"ind-graf\">" +
                r.indLibro.mapIndexed { i, x ->
                    val camino = Math.round(x.cont * 100)
                    val txt = listOfNotNull(if (x.color != null) valorLibro(ctx, x, pct) else null, metaLibro(ctx, IndLibro.DEFS[i]), if (x.color != null) m("camino").replace("{n}", "$camino") else null).joinToString(" · ")
                    "<div class=\"ind-f\"><div class=\"ind-t\"><b>${esc(m("i_${x.k}"))}</b>${if (x.color != null) sem(x.color) else esc(m("sinDatos"))}</div>" +
                        "<div class=\"ind-riel\"><i class=\"ind-${x.color ?: "na"}\" style=\"width:${if (x.color != null) maxOf(2L, camino) else 0}%\"></i><em></em></div><small>${esc(txt)}</small></div>"
                }.joinToString("") + "</div>"
            r.ascenso?.let { asc ->
                h += "<h3 class=\"sub-h\">${esc(tx.ej("ascT", "n" to asc))}</h3><p class=\"isf-f\">${esc(m("ascF"))}</p>" +
                    tabla(listOf(tx.ej("colInd"), m("colSem"), m("colCamino")), validos.map { x -> tr(listOf(esc(m("i_${x.k}")), sem(x.color), "${Math.round(x.cont * 100)} %")) } +
                        tr(listOf(esc(tx.ej("ascNom")), "", "$asc %"), "total"))
            }
            val ds = dims?.takeIf { it.isNotEmpty() }
            if (ds != null && r.rubrica != null) {
                val nivelDe = { p: Int -> tx.ej("nv" + when { p >= 80 -> 0; p >= 60 -> 1; p >= 40 -> 2; else -> 3 }) }
                h += "<h3 class=\"sub-h\">${esc(m("rubT").replace("{n}", "${r.rubrica}").replace("{b}", nivelDe(r.rubrica)))}</h3><p class=\"isf-f\">${esc(m("rubF"))}</p>" +
                    tabla(listOf(tx.ej("colDim"), tx.ej("colNivel"), tx.ej("colPts")),
                        ds.map { d -> tr(listOf(esc(d.t), esc(tx.ej("nv${d.idx}")), "${d.p}")) } + tr(listOf(esc(m("tuRubrica")), esc(nivelDe(r.rubrica)), "${r.rubrica}"), "total"))
            }
            if (anio == null && sel == null) h += MontanaFin.informe(ctx, r, libro.respuestas, libro.dias.keys.any { it.startsWith(YearMonth.now().toString()) })
            return h
        }

        var sb = StringBuilder()
        val css = runCatching { ctx.assets.open("informe/estilo.css").bufferedReader().use { it.readText() } }.getOrDefault("")
        val rtl = Locale.getDefault().language == "ar"
        sb.append("<!doctype html><html lang=\"${Locale.getDefault().language}\"${if (rtl) " dir=\"rtl\"" else ""}><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><style>$css</style></head><body><div class=\"doc\">")
        sb.append("<div class=\"cuerpo\">")
        val doc = sb; val trozos = mutableMapOf<String, StringBuilder>()   // cada capítulo se arma aparte y luego va en su parte

        // Resumen
        sb = StringBuilder().also { trozos["resumen"] = it }
        if (si("resumen")) {
            val L = 2 * Math.PI * 52
            sb.append("<div class=\"resumen\"><svg viewBox=\"0 0 120 120\" class=\"anillo\"><circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"#EEF1F2\" stroke-width=\"12\"/>")
            sb.append("<circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"$nivelColor\" stroke-width=\"12\" stroke-linecap=\"round\" stroke-dasharray=\"${L * (r.isf ?: 0) / 100} $L\" transform=\"rotate(-90 60 60)\"/>")
            sb.append("<text x=\"60\" y=\"62\" text-anchor=\"middle\" class=\"anillo-n\">${r.isf ?: "—"}</text><text x=\"60\" y=\"82\" text-anchor=\"middle\" class=\"anillo-t\">ISF %</text></svg><div>")
            if (nivel != null) sb.append("<span class=\"nivel\" style=\"background:$nivelColor\">${esc(Ambito.txt(ctx, nivel.first))}</span><p style=\"margin:8px 0 0\">${esc(nivelDesc(ctx, r) ?: "")}</p>")
            else sb.append("<p class=\"sub\">${esc(tx.t("anota"))}</p>")
            sb.append("<div class=\"kpis\"><div class=\"kpi\"><span>${esc(tx.t("ingresos"))}</span><b>${plata(r.suma.ing)}</b></div><div class=\"kpi\"><span>${esc(tx.t("egresos"))}</span><b>${plata(r.egresos)}</b></div>")
            sb.append("<div class=\"kpi\"><span>${esc(tx.t("flujo"))}</span><b>${neg(r.flujoNeto)}</b></div><div class=\"kpi\"><span>${esc(tx.t("neto"))}</span><b>${neg(r.neto)}</b></div></div></div></div>")
            val claves = listOfNotNull(
                buenos.takeIf { it.isNotEmpty() }?.let { b -> "<b>${esc(tx.t("fortaleza"))}</b> " + b.take(2).joinToString(tx.t("y")) { "${esc(nomInd(it.clave).lowercase())} (${esc(valor(ctx, it))})" } + "." },
                malos.firstOrNull()?.let { "<b>${esc(tx.t("prioridad"))}</b> ${esc(nomInd(it.clave).lowercase())} (${esc(valor(ctx, it))}, ${esc(tx.t("metaDe", "m" to meta(ctx, it.clave)))})." }
                    ?: "<b>${esc(tx.t("todoMeta"))}</b> ${esc(tx.t("todoMetaTxt"))}",
                "<b>${esc(tx.t("deudasLbl"))}</b> " + esc(if (vivas.isEmpty()) tx.t("deudasSin") else plan.meses?.let { tx.t("deudasLibre", "v" to plata(r.pasivos), "f" to mesesDespues(it)) } ?: tx.t("deudasNoBaja")),
            )
            sb.append("<div class=\"claves\">${claves.joinToString("") { "<p>$it</p>" }}</div>")
            if (!esencial) sb.append(faseFinHtml(ctx, libro))
        }

        // Balance general y en qué se va el dinero
        sb = StringBuilder().also { trozos["balance"] = it }
        if (si("balance")) {
            val m = r.meses.coerceAtLeast(1)
            sb.append(h2(if (anio != null) tx.t("balanceDe", "a" to anio) else tx.t("balance")))
            val filas = listOf(Triple(R.string.cu_c_ing_act, r.ingActivos, false), Triple(R.string.cu_c_ing_pas, r.ingPasivos, false), Triple(R.string.cu_c_ing_tot, r.suma.ing, true),
                Triple(R.string.cu_c_fijos, r.fijos, false), Triple(R.string.cu_c_variables, r.variables, false), Triple(R.string.cu_aho, r.suma.aho, false), Triple(R.string.cu_inv, r.suma.inv, false),
                Triple(R.string.cu_c_egresos, r.egresos, true), Triple(R.string.cu_c_flujo, r.flujoNeto, true))
                .map { (t, v, tot) -> tr(listOf(esc(ctx.getString(t)), plata(Math.round(v / m).toDouble()), plata(v)), if (tot) "total" else "") } +
                tr(listOf(esc(tx.t("cuotasMes")), plata(Math.round(r.deudaMes).toDouble()), ""))
            sb.append(tabla(listOf(tx.t("concepto"), tx.t("promMes"), tx.t("totalN", "n" to if (r.meses == 1) tx.t("mes1") else tx.t("mesesN", "n" to r.meses))), filas))
            val gastos = r.suma.categorias.filterKeys { it.first == Cuentas.Tipo.GAS }.entries.sortedByDescending { it.value }
            val totGas = gastos.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
            if (gastos.isNotEmpty()) {
                sb.append(h2(tx.t("enQue")))
                sb.append(tabla(listOf(tx.t("categoria"), tx.t("total"), tx.t("pctGasto"), ""), gastos.take(12).map { (k, v) -> val p = v / totGas * 100
                    tr(listOf(esc(nomCat(k.first, k.second)), plata(v), "${Math.round(p)} %", "<div class=\"barra\"><i style=\"width:${max(2.0, p)}%\"></i></div>")) }))
            }
        }

        // Mes a mes y gráfica
        data class MM(val ym: String, val ing: Double, val gas: Double, val aho: Double, val inv: Double, val gen: Double, val disp: Double, val saldo: Double) { val egr get() = gas + aho + inv + gen }
        var saldo = if (meses.isEmpty()) 0.0 else Cuentas.sumar(conMovs.filter { it < meses.first() + "-01" }.flatMap { libro.dias[it].orEmpty() }, libro.propias).disponible
        val mm = meses.map { ym -> val t = libro.suma("$ym-"); saldo += t.disponible; MM(ym, t.ing, t.gas, t.aho, t.inv, t.gen, t.disponible, saldo) }
        sb = StringBuilder().also { trozos["meses"] = it }
        val unMes = sel != null && sel.size == 1 && si("dias")   // en un solo mes, el día a día reemplaza «Mes a mes» y su gráfica
        if (si("meses") && mm.isNotEmpty() && !unMes) {
            sb.append(h2(tx.t("mesAMes")))
            val filas = mm.map { x -> tr(listOf(esc(nomMes(x.ym)), plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen), neg(x.disp), neg(x.saldo))) } +
                tr(listOf(esc(tx.t("total")), plata(mm.sumOf { it.ing }), plata(mm.sumOf { it.gas }), plata(mm.sumOf { it.aho }), plata(mm.sumOf { it.inv }), plata(mm.sumOf { it.gen }), plata(mm.sumOf { it.disp }), ""), "total")
            sb.append(tabla(listOf(tx.t("cMes"), tx.t("ingresos"), tx.t("cGastos"), tx.t("cAhorro"), tx.t("cInversion"), tx.t("cDar"), tx.t("cLibre"), tx.t("cSaldo")), filas, "meses"))
        }
        sb = StringBuilder().also { trozos["grafica"] = it }
        if (si("grafica") && mm.isNotEmpty() && !unMes) {
            sb.append(h2(tx.t("grafica")))
            val tope = max(1.0, mm.maxOf { max(it.ing, it.egr) }); val W = 680.0; val H = 150.0; val T = 30.0
            val bw = min(20.0, (W - 60) / mm.size / 2.6); fun colX(i: Int) = 40 + (i + .5) * (W - 60) / mm.size
            val sLo = min(0.0, mm.minOf { it.saldo }); val sHi = max(1.0, mm.maxOf { it.saldo }); val SH = 70.0
            fun sy(v: Double) = T + H + 40 + (sHi - v) / (if (sHi - sLo == 0.0) 1.0 else sHi - sLo) * SH
            fun f(v: Double) = "%.1f".format(Locale.US, v)
            val g = StringBuilder("<svg viewBox=\"0 0 ${f(W)} ${f(T + H + 40 + SH + 26)}\" class=\"graf\">")
            listOf(0.0, .5, 1.0).forEach { k -> g.append("<line x1=\"40\" x2=\"${f(W - 20)}\" y1=\"${f(T + (1 - k) * H)}\" y2=\"${f(T + (1 - k) * H)}\" stroke=\"#EEF1F2\"/><text x=\"34\" y=\"${f(T + (1 - k) * H + 4)}\" text-anchor=\"end\" class=\"eje\">${corto(tope * k)}</text>") }
            mm.forEachIndexed { i, x -> val cx = colX(i); val h1 = x.ing / tope * H; val h2v = x.egr / tope * H
                g.append("<rect x=\"${f(cx - bw - 1)}\" y=\"${f(T + H - h1)}\" width=\"${f(bw)}\" height=\"${f(h1)}\" rx=\"3\" fill=\"#3E5868\"/><rect x=\"${f(cx + 1)}\" y=\"${f(T + H - h2v)}\" width=\"${f(bw)}\" height=\"${f(h2v)}\" rx=\"3\" fill=\"#C9AE84\"/>")
                if (mm.size <= 12 && (x.ing != 0.0 || x.egr != 0.0)) g.append("<text x=\"${f(cx)}\" y=\"${f(T + H - max(h1, h2v) - 16)}\" text-anchor=\"middle\" class=\"val\">${corto(x.ing)}</text><text x=\"${f(cx)}\" y=\"${f(T + H - max(h1, h2v) - 5)}\" text-anchor=\"middle\" class=\"val sal\">${corto(x.egr)}</text>")
                g.append("<text x=\"${f(cx)}\" y=\"${f(T + H + 16)}\" text-anchor=\"middle\" class=\"eje\">${esc(mesCorto(x.ym))}</text>") }
            g.append("<text x=\"40\" y=\"${f(T + H + 34)}\" class=\"eje\" style=\"font-weight:600\">${esc(tx.t("saldoAcum"))}</text>")
            if (sLo < 0) g.append("<line x1=\"40\" x2=\"${f(W - 20)}\" y1=\"${f(sy(0.0))}\" y2=\"${f(sy(0.0))}\" stroke=\"#DCE2E4\" stroke-dasharray=\"3 3\"/>")
            g.append("<polyline fill=\"none\" stroke=\"#6B2A1A\" stroke-width=\"2.2\" stroke-linejoin=\"round\" points=\"${mm.indices.joinToString(" ") { "${f(colX(it))},${f(sy(mm[it].saldo))}" }}\"/>")
            mm.forEachIndexed { i, x -> g.append("<circle cx=\"${f(colX(i))}\" cy=\"${f(sy(x.saldo))}\" r=\"3\" fill=\"#6B2A1A\"/>")
                if (mm.size <= 12) g.append("<text x=\"${f(colX(i))}\" y=\"${f(sy(x.saldo) - 7)}\" text-anchor=\"middle\" class=\"val\">${corto(x.saldo)}</text>") }
            g.append("</svg><div class=\"leyenda\"><span><i style=\"background:#3E5868\"></i>${esc(tx.t("legEntro"))}</span><span><i style=\"background:#C9AE84\"></i>${esc(tx.t("legSalio"))}</span><span><i style=\"background:#6B2A1A\"></i>${esc(tx.t("saldoAcum"))}</span></div>")
            sb.append(g)
        }

        // La montaña financiera: los cinco bolsos y sus bolsillos frente a topes y metas
        // Día a día (al elegir meses): el presupuesto, cada día con sus sumas y cada movimiento (igual que la web)
        // ¿Dónde recortar? (igual que recortesInforme en la web): las categorías de gasto en los meses del informe,
        // el último mes con gastos frente al promedio de los 3 meses anteriores con gastos y el año en una franja
        sb = StringBuilder().also { trozos["recortes"] = it }
        if (si("recortes")) recortesHtml(tx, libro, meses, plata, ::nomCat, esc = ::esc).takeIf { it.isNotEmpty() }?.let { sb.append(h2(tx.rc("titulo"))).append(it) }
        sb = StringBuilder().also { trozos["dias"] = it }
        if (si("dias") && sel != null && sel.size <= 3) sel.forEach { ym ->
            val nom = nomMes(ym); val ds = conMovs.filter { it.startsWith(ym) }
            sb.append(h2(tx.t("diaDe", "m" to nom)))
            if (ds.isEmpty()) { sb.append("<p class=\"vacio\">${esc(tx.t("sinMovsDe", "m" to nom))}</p>"); return@forEach }
            val tm = libro.suma("$ym-")
            val pres = com.rutaalacima.app.domain.model.Finanzas.monto(libro.presupuesto(YearMonth.parse(ym))).let { kotlin.math.abs(it) }
            if (pres > 0) sb.append("<p>${esc(tx.t("presTxt", "p" to plata(pres), "g" to plata(tm.gas), "pc" to Math.round(tm.gas / pres * 100)))}</p>")
            val filas = ds.map { f -> val x = Cuentas.sumar(libro.dias[f].orEmpty(), libro.propias); val d = LocalDate.parse(f)
                tr(listOf("${d.dayOfMonth} · ${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())}", plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen), neg(x.disponible))) } +
                tr(listOf(esc(tx.t("total")), plata(tm.ing), plata(tm.gas), plata(tm.aho), plata(tm.inv), plata(tm.gen), plata(tm.disponible)), "total")
            sb.append(tabla(listOf(tx.t("cDia"), tx.t("ingresos"), tx.t("cGastos"), tx.t("cAhorro"), tx.t("cInversion"), tx.t("cDar"), tx.t("cDisp")), filas, "meses"))
            sb.append("<h3 class=\"sub-h\">${esc(tx.t("cadaMov"))}</h3><table class=\"movs-dia\"><thead><tr><th>${esc(tx.t("cDia"))}</th><th>${esc(tx.t("cTipo"))}</th><th>${esc(tx.t("cBolsillo"))}</th><th>${esc(tx.t("concepto"))}</th><th class=\"n\">${esc(tx.t("cMonto"))}</th></tr></thead><tbody>")
            ds.forEach { f -> libro.dias[f].orEmpty().forEach { x -> val t = Cuentas.Tipo.de(x.t)
                sb.append("<tr><th>${f.takeLast(2).toInt()}</th><td>${esc(s(ctx, "cu_${t.codigo}1").let { if (it.startsWith("cu_")) s(ctx, "cu_${t.codigo}") else it })}</td><td>${esc(nomCat(t, x.c))}</td><td>${esc(x.n)}${if (x.fx != null) " <small class=\"sub\">· ${esc(tx.t("fijoTag"))}</small>" else ""}${if (!Ambito.actual.personal) " <small class=\"sub\">· ${esc(Ambito.nombre(ctx, x.q))}</small>" else ""}</td><td class=\"n\">${if (t == Cuentas.Tipo.ING) "+ " else "− "}${plata(x.m)}</td></tr>") } }
            sb.append("</tbody></table>")
        }
        sb = StringBuilder().also { trozos["montana"] = it }
        if (si("montana")) { sb.append(h2(tx.t("montana"))); sb.append(montanaInformeHtml(ctx, libro, meses, plata)) }
        // Costo de vida, cómo dividir los gastos, en qué se gasta de más, plan de 4 semanas, hábitos y consejos
        sb = StringBuilder().also { trozos["habitos"] = it }
        if (si("habitos")) { sb.append(h2(tx.t("habitos"))); sb.append(habitosInformeHtml(ctx, libro, meses, plata)) }

        // Tarjetas de salud y qué hacer
        sb = StringBuilder().also { trozos["salud"] = it }
        // El análisis (rúbrica y plan) se calcula una vez: lo usan el resumen ejecutivo y la fórmula del ISF
        val dtx0 = if (resumen || si("salud")) textosDx(ctx) else null
        val dx0 = dtx0?.let { diagnosticoDe(ctx, it, r, libro, anio, plata) }
        if (si("salud")) {
            sb.append(h2(tx.t("salud"))).append(caja)
            val col = mapOf(Salud.Estado.OK to "#1E7B4A", Salud.Estado.MEDIO to "#B7791F", Salud.Estado.BAJO to "#B3261E", Salud.Estado.NA to "#5A666B")
            val ind = r.indicadores.associateBy { it.clave }
            listOf(R.string.cu_g_flujo to listOf("flujo", "liquidez", "gasto"), R.string.cu_g_futuro to listOf("ahorro", "construye", "fondo"),
                R.string.cu_g_deudas to listOf("dti", "endeuda", "liqcorr", "buenas"), R.string.cu_g_libertad to listOf("pasivos", "libertad", "rendact", "netoing")).forEach { (g, ks) ->
                val xs = ks.mapNotNull { ind[it] }; if (xs.isEmpty()) return@forEach
                sb.append("<div class=\"grupo\">${esc(ctx.getString(g))}</div><div class=\"tarjetas\">")
                xs.forEach { x -> val v = valor(ctx, x); val calc = calcIndicador(x.clave, r, plata)
                    sb.append("<div class=\"tj\"><header><b>${esc(nomInd(x.clave))}</b>${if (x.estado != Salud.Estado.NA) pill(x.estado) else ""}</header><div class=\"v\" style=\"color:${col[x.estado]}\">${esc(v)}</div>")
                    sb.append("<p>${esc(s(ctx, "cu_ind_${x.clave}_d"))}</p>")
                    meta(ctx, x.clave).takeIf { it.isNotEmpty() }?.let { sb.append("<small><b>${esc(tx.t("meta"))}</b> ${esc(it)}</small>") }
                    calc?.let { sb.append("<p><small>${esc(it)} = ${esc(v)}</small></p>") }
                    sb.append("</div>") }
                sb.append("</div>")
            }
            sb.append(Ambito.informeHtml(ctx, libro, { it.take(7) in meses }, plata, ::esc))   // en pareja o en familia: de quién es cada parte
            sb.append(formulaIsf(dx0?.dims))
            sb.append(h2(tx.t("queHacer")))
            if (malos.isEmpty()) sb.append("<p>${esc(tx.t("todosMeta"))}</p>")
            else sb.append("<ol class=\"acciones-lista\">" + malos.joinToString("") { x -> "<li><div><b>${esc(nomInd(x.clave))}</b> · ${esc(valor(ctx, x))} ${pill(x.estado)}<br>${recomienda(ctx, tx, x, r, plata, ::nomCat, mochDe)}</div></li>" } + "</ol>")
        }

        // Cuentas fijas
        sb = StringBuilder().also { trozos["fijos"] = it }
        if (si("fijos")) {
            sb.append(h2(tx.t("fijos")))
            val fx = libro.fijos.filter { it.hasta.isEmpty() || it.hasta >= ymHoy }
            if (fx.isEmpty()) sb.clear()   // sin cuentas fijas, el capítulo no sale
            else {
                val nT = { t: String -> s(ctx, "cu_${t}1").let { if (it.startsWith("cu_")) s(ctx, "cu_$t") else it } }
                val filas = fx.sortedWith(compareBy({ it.t }, { it.dia })).map { x -> val cat = nomCat(Cuentas.Tipo.de(x.t), x.c)
                    tr(listOf("${esc(x.n.ifBlank { cat })}<br><small>${esc(cat)}</small>", esc(nT(x.t)), esc(tx.t("diaN", "n" to x.dia)), esc(nomMes(x.desde)), plata(x.m))) } +
                    fx.map { it.t }.distinct().map { t -> tr(listOf(esc(tx.t("totalFijos", "t" to nT(t).lowercase())), "", "", "", plata(fx.filter { it.t == t }.sumOf { it.m })), "total") }
                sb.append(tabla(listOf(tx.t("cCuenta"), tx.t("cTipo"), tx.t("cDia"), tx.t("cDesde"), tx.t("cMontoMes")), filas))
            }
        }

        // Metas
        sb = StringBuilder().also { trozos["metas"] = it }
        if (si("metas") && libro.metas.isNotEmpty()) {
            val dtx = textosDx(ctx)
            fun estadoMeta(e: MetasFin.Estado) = dtx?.obj("metasEstado")?.get(when (e) { MetasFin.Estado.LOGRADA -> "lograda"; MetasFin.Estado.A_TIEMPO -> "atiempo"; MetasFin.Estado.ATRASADA -> "atrasada"; MetasFin.Estado.VENCIDA -> "vencida"; MetasFin.Estado.SIN_FECHA -> "sinfecha" })?.jsonPrimitive?.content ?: e.name
            fun estMeta(e: MetasFin.Estado) = when (e) { MetasFin.Estado.LOGRADA, MetasFin.Estado.A_TIEMPO -> Salud.Estado.OK; MetasFin.Estado.ATRASADA -> Salud.Estado.MEDIO; MetasFin.Estado.VENCIDA -> Salud.Estado.BAJO; else -> Salud.Estado.NA }
            sb.append(h2(tx.t("metas")))
            sb.append(tabla(listOf(tx.t("cMeta"), tx.t("cLlevas"), tx.t("cMeta"), tx.t("cParaCuando"), tx.t("cAporta"), tx.t("cEstado")), libro.metas.map { x ->
                tr(listOf("${esc(x.meta.nombre)}<div class=\"barra\" style=\"margin-top:6px\"><i style=\"width:${max(2.0, x.pct * 100)}%;background:#1E7B4A\"></i></div>",
                    "${plata(x.ahorrado)}<br><small>${Math.round(x.pct * 100)} %</small>", plata(x.meta.objetivo), x.meta.fecha.takeIf { it.length >= 7 }?.let { esc(nomMes(it.take(7))) } ?: "—",
                    if (x.aporteMes > 0) plata(Math.ceil(x.aporteMes)) else "—", pill(estMeta(x.estado), estadoMeta(x.estado)))) }))
        }

        // Hitos
        sb = StringBuilder().also { trozos["hitos"] = it }
        if (si("hitos")) {
            sb.append(h2(tx.t("hitos")))
            val desde = meses.firstOrNull()?.let { "$it-01" } ?: "0000"
            val hs = libro.hitos.filter { if (anio != null) it.f.startsWith("$anio") else it.f >= desde || !it.ok }.sortedBy { it.f }
            if (hs.isEmpty()) sb.clear()   // sin hitos en el periodo, el capítulo no sale
            else hs.forEach { h -> sb.append("<div class=\"hit\"><i style=\"background:${if (h.ok) "#1E7B4A" else "#86683A"}\">${if (h.ok) "✓" else "◷"}</i><div><b>${esc(h.t)}</b><br><small>${esc(tx.t(if (h.ok) "logrado" else "planeado", "f" to fechaLarga(h.f)))}${h.n?.takeIf { it.isNotBlank() }?.let { " · " + esc(it) } ?: ""}</small></div><span class=\"n\">${h.m?.let { plata(it) } ?: ""}</span></div>") }
        }

        // Deudas
        sb = StringBuilder().also { trozos["deudas"] = it }
        if (si("deudas")) {
            sb.append(h2(tx.t("deudas")))
            if (lista.isEmpty()) sb.append("<p>${esc(tx.t("sinDeudasReg"))}</p>")
            else {
                val metodo = textosDx(ctx)?.obj("metodos")?.get(d.metodo)?.jsonPrimitive?.content ?: d.metodo
                sb.append("<p>${esc(tx.t("metodo", "m" to metodo))}${if (d.extra > 0) esc(tx.t("conExtra", "v" to plata(d.extra))) else ""}. ")
                sb.append(esc(if (vivas.isEmpty()) tx.t("sinDeudas") else plan.meses?.let { tx.t("planLibre", "f" to mesesDespues(it), "v" to plata(Math.round(plan.interes).toDouble())) } ?: tx.t("noBaja")) + "</p>")
                lista.forEach { h -> val x = h.deuda; val a = h.avance; val fin = plan.fin[x.id]
                    sb.append("<div class=\"deuda\"><header><b>${esc(x.nombre)}</b><small>${esc(tx.t(if (x.tipo == "buena") "buena" else "mala"))} · ${esc(tx.t("interes", "t" to num(x.tasa)))}</small></header><div class=\"mini\">")
                    sb.append("<div><span>${esc(tx.t("debesHoy"))}</span><b>${plata(h.actual)}</b></div><div><span>${esc(tx.t("cuota"))}</span><b>${plata(x.minimo)}</b></div>")
                    sb.append("<div><span>${esc(tx.t("cuotas"))}</span><b>${a?.let { esc(tx.t("kDeN", "k" to it.k, "n" to it.n)) } ?: "—"}</b></div>")
                    sb.append("<div><span>${esc(tx.t(if (h.actual > 0) "libreEn" else "estado"))}</span><b>${esc(if (h.actual > 0) (fin?.let { mesesDespues(it) } ?: tx.t("sinFecha")) else tx.t("pagada"))}</b></div></div>")
                    if (a != null) { sb.append("<div class=\"barra\"><i style=\"width:${if (a.n > 0) a.k * 100.0 / a.n else 0.0}%;background:#1E7B4A\"></i></div>")
                        if (x.minimo > 0) sb.append("<p>${esc(tx.t("hasPagado", "t" to plata(Math.round(a.pagadoTotal).toDouble()), "c" to plata(Math.round(a.capital).toDouble()), "i" to plata(Math.round(a.intereses).toDouble())))}${if (a.faltan > 0) esc(tx.t("faltan", "n" to a.faltan, "f" to mesesDespues(a.faltan))) else ""}</p>") }
                    sb.append("</div>") }
            }
        }

        // Activos, pasivos y patrimonio
        sb = StringBuilder().also { trozos["patrimonio"] = it }
        if (si("patrimonio")) {
            val led = libro.total.construido
            sb.append(h2(tx.t("patrimonio")))
            sb.append("<div class=\"kpis\" style=\"margin:0 0 12px\"><div class=\"kpi\"><span>${esc(tx.t("activos"))}</span><b>${plata(r.activos)}</b></div><div class=\"kpi\"><span>${esc(tx.t("pasivos"))}</span><b>${plata(r.pasivos)}</b></div>")
            sb.append("<div class=\"kpi\"><span>${esc(tx.t("neto"))}</span><b>${neg(r.neto)}</b></div><div class=\"kpi\"><span>${esc(tx.t("debesDe"))}</span><b>${if (r.activos > 0) "${Math.round(r.pasivos / r.activos * 100)} %" else "—"}</b></div></div><div class=\"dos\"><div>")
            sb.append(tabla(listOf(tx.t("loTienes"), tx.t("valorHoy")), libro.activos.map { a -> tr(listOf("${esc(a.nombre)}<br><small>${esc(s(ctx, "cu_act_${a.tipo}"))}</small>", plata(a.valor))) } +
                tr(listOf("${esc(tx.t("libro"))}<br><small>${esc(tx.t(if (com.rutaalacima.app.domain.model.Patrimonio.libroSuma(libro.activos)) "seSuma" else "noSeSuma"))}</small>", plata(led))) + tr(listOf(esc(tx.t("activosTot")), plata(r.activos)), "total")))
            sb.append("</div><div>")
            sb.append(tabla(listOf(tx.t("loDebes"), tx.t("saldoHoy")), (if (lista.isEmpty()) listOf(tr(listOf(esc(tx.t("sinDeudasFila")), ""))) else lista.map { h -> tr(listOf("${esc(h.deuda.nombre)}<br><small>${esc(tx.t(if (h.deuda.tipo == "buena") "buena" else "mala"))}</small>", plata(h.actual))) }) +
                tr(listOf(esc(tx.t("pasivosTot")), plata(r.pasivos)), "total") + tr(listOf(esc(tx.t("neto")), neg(r.neto)), "total")))
            sb.append("</div></div>")
        }

        // Negocio
        sb = StringBuilder().also { trozos["negocio"] = it }
        if (si("negocio")) {
            sb.append(h2(tx.t("negocio")))
            val ns = Negocio.lista(libro.respuestas)
            if (ns.isEmpty()) sb.clear()   // sin negocio, el capítulo no sale
            ns.forEach { n ->
                val c = Negocio.cifras(meses.flatMap { Negocio.movs(libro.respuestas, n.id, it) }); val b = Negocio.bal(libro.respuestas, n.id)
                val act = b.a.sumOf { it.m }; val pas = b.p.sumOf { it.m }; val margen = if (c.ven > 0) c.util / c.ven else null
                if (c.ven == 0.0 && c.cos == 0.0 && c.gas == 0.0 && c.inv == 0.0 && c.pag == 0.0 && act == 0.0 && pas == 0.0) {   // sin movimientos: una línea, no una tabla en ceros
                    sb.append("<div class=\"neg-c\"><h3>${esc(n.n)}</h3>${n.g?.takeIf { it.isNotBlank() }?.let { "<small>${esc(it)}</small>" } ?: ""}<p class=\"rc-ayuda\" style=\"margin:6px 0 0\">${esc(tx.t("negSinMovs"))}</p></div>"); return@forEach }
                sb.append("<div class=\"neg-c\"><h3>${esc(n.n)}</h3>${n.g?.takeIf { it.isNotBlank() }?.let { "<small>${esc(it)}</small>" } ?: ""}<div class=\"kpis\">")
                sb.append("<div class=\"kpi\"><span>${esc(tx.t("ventas"))}</span><b>${plata(c.ven)}</b></div><div class=\"kpi\"><span>${esc(tx.t("utilBruta"))}</span><b>${plata(c.bruta)}</b></div>")
                sb.append("<div class=\"kpi\"><span>${esc(tx.t("utilOper"))}</span><b>${neg(c.util)}</b></div><div class=\"kpi\"><span>${esc(tx.t("margen"))}</span><b>${margen?.let { "${Math.round(it * 100)} %" } ?: "—"}</b></div></div>")
                sb.append(tabla(listOf(tx.t("concepto"), tx.t("cPeriodo")), listOf(tr(listOf(esc(tx.t("ventas")), plata(c.ven))), tr(listOf(esc(tx.t("costos")), plata(c.cos))), tr(listOf(esc(tx.t("gastosOp")), plata(c.gas))),
                    tr(listOf(esc(tx.t("inversion")), plata(c.inv))), tr(listOf(esc(tx.t("pagoTi")), plata(c.pag))), tr(listOf(esc(tx.t("caja")), neg(c.caja)), "total"),
                    tr(listOf(esc(tx.t("actNeg")), plata(act))), tr(listOf(esc(tx.t("pasNeg")), plata(pas))), tr(listOf(esc(tx.t("patNeg")), plata(act - pas)), "total"))))
                sb.append("</div>")
            }
        }

        // Diagnóstico
        sb = StringBuilder().also { trozos["diagnostico"] = it }
        if (si("diagnostico")) {
            val dtx = textosDx(ctx)
            val dx = dtx?.let { diagnosticoDe(ctx, it, r, libro, anio, plata) }
            if (dtx != null && dx != null) {
                // La lectura va aquí; lo que cuestan las deudas, el plan con los compromisos y el glosario van a sus capítulos
                sb.append("<div class=\"dx-salto\"></div>").append(h2(tx.t("analisis"))).append(diagnosticoHtml(ctx, dtx, dx, r, plata, listOf("salud", "rubrica", "saludB", "salud2")))
                trozos["deudas"]?.let { if (it.isNotBlank()) it.append(diagnosticoHtml(ctx, dtx, dx, r, plata, listOf("deudas"))) }
                diagnosticoHtml(ctx, dtx, dx, r, plata, listOf("plan", "compromisos")).takeIf { it.isNotBlank() }?.let { trozos["plan"] = StringBuilder(h2(tx.t("planComp"))).append(it) }
                diagnosticoHtml(ctx, dtx, dx, r, plata, listOf("glosario")).takeIf { it.isNotBlank() }?.let { trozos["anexo"] = StringBuilder(h2(tx.t("anexo"))).append(it) }
            }
        }
        // Esencial: los diez indicadores en una tabla y la rúbrica de las cinco dimensiones (sin repetirlos en gráficas y tarjetas)
        if (esencial) {
            val dtxI = textosDx(ctx); val dxI = dtxI?.let { diagnosticoDe(ctx, it, r, libro, anio, plata) }
            val x = formulaIsf(dxI?.dims).substringBefore("<!--isf-fin-->") + (if (dtxI != null && dxI != null) diagnosticoHtml(ctx, dtxI, dxI, r, plata, listOf("rubrica")) else "")
            if (x.isNotBlank()) trozos["indicadores"] = StringBuilder(h2(tx.t("indTit"))).append(x)
        }
        // Esencial: un solo plan. Las tres prioridades, en orden, y los compromisos para firmar
        if (esencial) trozos["plan"] = StringBuilder(h2(tx.t("planCorto"))).apply {
            if (malos.isEmpty()) append("<p>${esc(tx.t("todosMeta"))}</p>")
            else append("<p class=\"dx-ayuda\">${esc(tx.t("planIntro"))}</p><ol class=\"acciones-lista\">" + malos.take(3).joinToString("") { x -> "<li><div><b>${esc(nomInd(x.clave))}</b> · ${esc(valor(ctx, x))} ${pill(x.estado)}<br>${recomienda(ctx, tx, x, r, plata, ::nomCat, mochDe)}</div></li>" } + "</ol>")
            val dtx = textosDx(ctx); val dx = dtx?.let { diagnosticoDe(ctx, it, r, libro, anio, plata) }
            if (dtx != null && dx != null) append(diagnosticoHtml(ctx, dtx, dx, r, plata, listOf("compromisos")))
        }
        // Resumen ejecutivo: una página para ver en menos de un minuto dónde estás y tus tres prioridades (igual que la web)
        val ejecutivo = if (!resumen || r.isf == null || nivel == null) "" else buildString {
            val niv = dtx0?.lista("niveles").orEmpty(); val prios = mutableListOf<Prio>(); val isfV = r.isf ?: 0
            val estrategias = dx0?.plan.orEmpty().flatMap { it.second }
            dx0?.escGrupos.orEmpty().forEach { g -> if (prios.size >= 3) return@forEach; val x = g.pasos.firstOrNull()?.second?.firstOrNull { !it.ok } ?: return@forEach
                val estr = estrategias.firstOrNull { it.k == g.k }
                prios += Prio(g.t, niv.getOrElse(g.idx) { "" }, x.t, listOf(x.mes, x.cap).filter { it.isNotBlank() }.joinToString(" · "), estr?.let { e -> e.compromiso.ifBlank { e.titulo } }.orEmpty()) }
            malos.forEach { x -> if (prios.size < 3) prios += Prio(nomInd(x.clave), est.getValue(x.estado).first, "${nomInd(x.clave)}: ${valor(ctx, x)}", tx.t("metaDe", "m" to meta(ctx, x.clave)), recomienda(ctx, tx, x, r, plata, ::nomCat, mochDe)) }
            val L = 2 * Math.PI * 52
            append("<section class=\"ej\"><h2 class=\"ej-tit\">${esc(tx.ej("tit"))}<small>${esc(tx.ej("sub"))}</small></h2><div class=\"ej-cab\"><div><svg viewBox=\"0 0 120 120\" class=\"anillo\"><circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"#EEF1F2\" stroke-width=\"12\"/>")
            append("<circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"$nivelColor\" stroke-width=\"12\" stroke-linecap=\"round\" stroke-dasharray=\"${L * isfV / 100} $L\" transform=\"rotate(-90 60 60)\"/>")
            append("<text x=\"60\" y=\"62\" text-anchor=\"middle\" class=\"anillo-n\">$isfV</text><text x=\"60\" y=\"82\" text-anchor=\"middle\" class=\"anillo-t\">ISF %</text></svg></div><div>")
            append("<span class=\"nivel\" style=\"background:$nivelColor\">${esc(nivel?.let { Ambito.txt(ctx, it.first) } ?: "")}</span><p>${esc(nivelDesc(ctx, r) ?: "")}</p><div class=\"kpis ej-neto\">")
            append("<div class=\"kpi\"><span>${esc(tx.ej("neto"))}</span><b>${neg(Math.round(r.neto).toDouble())}</b></div><div class=\"kpi\"><span>${esc(tx.ej("periodo"))}</span><b>${esc(if (r.meses == 1) tx.ej("unMes") else tx.ej("nMeses", "n" to r.meses))}</b></div>")
            append("</div></div></div>")
            // Tus indicadores: valor, meta y estado de cada uno (las cifras mes a mes van en la página 2)
            append(faseFinHtml(ctx, libro))
            append("<h3 class=\"ej-h\">${esc(tx.ej("inds"))} <small>${esc(tx.ej("indsSub"))}</small></h3><div class=\"ej-inds\">")
            r.indicadores.filter { it.clave !in Salud.NEGOCIO }.forEach { x -> val mt = meta(ctx, x.clave)
                append("<div class=\"ej-ind ej-${when (x.estado) { Salud.Estado.OK -> "ok"; Salud.Estado.MEDIO -> "medio"; Salud.Estado.BAJO -> "bajo"; else -> "na" }}\"><span>${esc(nomInd(x.clave))}</span><b>${esc(valor(ctx, x))}</b><small>${if (mt.isNotEmpty()) esc(tx.t("metaDe", "m" to mt)) else "&nbsp;"}</small>${if (x.estado != Salud.Estado.NA) pill(x.estado) else ""}</div>") }
            append("</div>").append(caja).append("<h3 class=\"ej-h\">${esc(tx.ej("prio"))}</h3>")
            if (prios.isEmpty()) append("<p>${esc(tx.ej("todo"))}</p>")
            else append("<ol class=\"ej-prio\">" + prios.joinToString("") { p -> "<li><div><small>${esc(p.dim)} · ${esc(p.nivel)}</small><b>${esc(p.t)}</b>${if (p.dato.isNotBlank()) "<span>${esc(p.dato)}</span>" else ""}${if (p.como.isNotBlank()) "<em>${if (p.como.contains('<')) p.como else esc(p.como)}</em>" else ""}</div></li>" } + "</ol>")
            dx0?.revision?.takeIf { it.isNotBlank() }?.let { append("<p class=\"ej-bien\"><b>${esc(tx.ej("rev"))}</b> ${esc(it)}. ${esc(tx.ej("revSig"))}</p>") }
            planesActivos(ctx, tx).takeIf { it.isNotEmpty() }?.let { pa -> append("<div class=\"ej-planes\"><b>${esc(tx.ej("planes"))}</b>" + pa.joinToString("") { "<span>$it</span>" } + "</div>") }
            append("</section><div class=\"ej-fin\"></div>")
        }
        // El resumen ejecutivo es un PDF aparte (dos páginas): el resumen y las finanzas del periodo mes a mes
        if (resumen) {
            val ti = mm.sumOf { it.ing }; val lib = mm.sumOf { it.disp }
            fun pcI(v: Double) = "${Math.round(v / ti.coerceAtLeast(1.0) * 100)} %"
            val tablaMeses = if (mm.isEmpty()) "" else "<h2 class=\"ej-tit\">${esc(tx.ej("mesTit"))}<small>${esc(periodo)} · ${esc(tx.ej("mesSub"))}</small></h2>" +
                tabla(listOf(tx.ej("colMes"), tx.ej("cIng"), tx.ej("cGas"), tx.ej("cAho"), tx.ej("cInv"), tx.ej("cGen"), tx.ej("cLib")),
                    mm.map { x -> tr(listOf(esc(nomMes(x.ym)), plata(x.ing), plata(x.gas), plata(x.aho), plata(x.inv), plata(x.gen), neg(x.disp))) } +
                        tr(listOf(esc(tx.ej("total")), plata(ti), plata(mm.sumOf { it.gas }), plata(mm.sumOf { it.aho }), plata(mm.sumOf { it.inv }), plata(mm.sumOf { it.gen }), neg(lib)), "total") +
                        tr(listOf(esc(tx.ej("promedio")), plata(Math.round(ti / mm.size).toDouble()), plata(Math.round(mm.sumOf { it.gas } / mm.size).toDouble()), plata(Math.round(mm.sumOf { it.aho } / mm.size).toDouble()),
                            plata(Math.round(mm.sumOf { it.inv } / mm.size).toDouble()), plata(Math.round(mm.sumOf { it.gen } / mm.size).toDouble()), neg(Math.round(lib / mm.size).toDouble()))) +
                        tr(listOf(esc(tx.ej("pctIng")), "100 %", pcI(mm.sumOf { it.gas }), pcI(mm.sumOf { it.aho }), pcI(mm.sumOf { it.inv }), pcI(mm.sumOf { it.gen }), pcI(lib))), "meses")
            return doc.toString() + ejecutivo + tablaMeses +
                "<p class=\"nota\">${esc(tx.ej("pieFin", "n" to titular.ifBlank { "—" }, "p" to periodo, "f" to fecha))}</p></div></div></body></html>"
        }
        sb = doc
        // Las cuatro partes del informe, en orden lógico: dónde estás, qué tan sano estás, lo que tienes y debes, hacia dónde vas
        var nParte = 0
        PARTES.forEachIndexed { i, ks -> val hay = ks.mapNotNull { trozos[it]?.toString()?.takeIf { t -> t.isNotBlank() } }
            if (hay.isNotEmpty()) { sb.append("<div class=\"parte\"><span>${esc(ctx.getString(R.string.inf_parte, ++nParte))}</span><b>${esc(ctx.getString(listOf(R.string.inf_parte_1, R.string.inf_parte_2, R.string.inf_parte_3, R.string.inf_parte_4)[i]))}</b></div>"); hay.forEach { sb.append(it) } } }
        trozos["anexo"]?.let { sb.append(it) }   // el anexo (glosario y cómo se calcula), después de las cuatro partes
        var nH = 0
        val numerado = Regex("§N§").replace(sb.toString()) { "%02d".format(++nH) }
        sb.clear(); sb.append(numerado)
        sb.append("<p class=\"nota\">${esc(tx.t("pie"))}</p></div></div></body></html>")
        val nivelTxt = nivel?.let { Ambito.txt(ctx, it.first) to (nivelDesc(ctx, r) ?: Ambito.txt(ctx, it.second)) }
        val por = TapasInforme.Portada(tx.tapa("ascenso"), tx.tapa("infFin"), tx.tapa("tituloFin"), periodo,
            nivelTxt?.let { tx.tapa("tuNivel", "n" to it.first) } ?: tx.tapa("partida"), esc(nivelTxt?.second ?: tx.tapa("partidaTxt")),
            listOf(tx.tapa("titular") to titular.ifBlank { "—" }, tx.tapa("emitido") to fecha, tx.tapa("isf") to (r.isf?.let { "$it %" } ?: "—"), tx.tapa("patrimonio") to plata(r.neto)))
        return TapasInforme.envolver(ctx, sb.toString(), TapasInforme.Tema.VERDE, "SuRoute · ${tx.tapa("ascenso")} · $periodo", tx.t("titulo"), por, TapasInforme.contraFin(tx, tx.tapa("msjFin")),
            TapasInforme.seccionFirmas(ctx, "fin", "${tx.t("titulo")} · $periodo", fecha, TapasInforme.Tema.VERDE.tf))
    }

    /** El diagnóstico en HTML para el PDF (las mismas clases dx-* de la web). */
    private fun diagnosticoHtml(ctx: Context, tx: DiagnosticoFin.Textos, d: DiagnosticoFin.Resultado, r: Salud.Resultado, plata: (Double) -> String, tramos: List<String>): String {
        val niv = listOf("solida", "estable", "fragil", "vulnerable"); val niveles = tx.lista("niveles")
        fun u(k: String) = esc(tx.ui(k))
        fun sem(e: Salud.Estado) = when (e) { Salud.Estado.OK -> "<span class=\"dx-sem dx-s-ok\">✓</span>"; Salud.Estado.MEDIO -> "<span class=\"dx-sem dx-s-medio\">!</span>"; else -> "<span class=\"dx-sem dx-s-bajo\">✕</span>" }
        fun pc(v: Double) = "${Math.round(v * 100)} %"
        val h = "h3"; val sb = StringBuilder("⟦salud⟧")   // por tramos, como la web: cada uno va a su capítulo del informe
        // Un solo número grande (el Índice SuRoute, en la portada); aquí se nombra y se explica por qué la rúbrica es otro
        val mtx = { k: String -> InformeFinanciero.mt(ctx, k) }
        val frase = r.isf?.let { i -> (if (r.ascenso != null) mtx("isfFrase") else mtx("isfFraseSin")).replace("{i}", "$i").replace("{b}", mtx("b_${r.banda}").lowercase()).replace("{a}", "${r.ascenso ?: 0}") + " " } ?: ""
        sb.append("<div class=\"dx-resumen dx-resumen-sola\"><p>${esc(frase + d.resumen)}</p>" +
            (if (r.isf != null && r.rubrica != null) "<p class=\"dx-ayuda dx-dos-num\"><b>${esc(mtx("dosNumT"))}</b> ${esc(mtx("dosNum").replace("{i}", "${r.isf}").replace("{r}", "${r.rubrica}"))}</p>" else "") + "</div>")
        sb.append("⟦rubrica⟧<$h>${u("hDims")}</$h><div class=\"dx-dims\">")
        d.dims.forEach { x -> sb.append("<div class=\"dx-dim\"><div><b>${esc(x.t)}</b><span class=\"dx-nv dx-${niv[x.idx]}\">${esc(niveles[x.idx])}</span></div><div class=\"dx-riel\"><i class=\"dx-${niv[x.idx]}\" style=\"width:${x.p}%\"></i></div><small>${x.p} / 100</small></div>") }
        sb.append("</div><$h>${u("hRubrica")}</$h><p class=\"dx-ayuda\">${u("ayudaRubrica")}</p><div class=\"dx-rub\"><div class=\"dx-rub-f dx-rub-cab\"><span></span>")
        listOf("80–100", "60–79", "40–59", "0–39").forEachIndexed { i, rg -> sb.append("<span>${esc(niveles[i])}<small>$rg</small></span>") }
        sb.append("</div>")
        d.dims.forEach { x -> sb.append("<div class=\"dx-rub-f\"><span><b>${esc(x.t)}</b><small>${esc(x.q)}</small><em>${x.p} / 100</em></span>")
            x.desc.forEachIndexed { i, t -> sb.append("<span class=\"${if (i == x.idx) "aqui dx-${niv[i]}" else ""}\">${esc(t)}${if (i == x.idx) "<i>${u("estasAqui")}</i>" else ""}</span>") }
            sb.append("</div>") }
        sb.append("</div>⟦saludB⟧<$h>${u("hEtapa")}</$h><p class=\"dx-ayuda\">${u("ayudaEtapa")}</p><ol class=\"dx-etapas\">")
        d.etapas.forEachIndexed { i, e -> sb.append("<li class=\"${if (e.hecha) "hecha" else ""}${if (e.ahora) " ahora" else ""}\"><span>${if (e.hecha) "✓" else "${i + 1}"}</span><div><b>${esc(e.t)}</b><small>${esc(e.a)}</small></div>${if (e.ahora) "<em>${u("estasAqui")}</em>" else ""}</li>") }
        sb.append("</ol><$h>${u("hPorDim")}</$h>")
        d.porDim.forEach { (t, x) -> sb.append("<div class=\"dx-par\"><b>${esc(t)}.</b> ${esc(x)}</div>") }
        val ind = r.indicadores.associateBy { it.clave }
        val fort = d.fortalezas.mapNotNull { k -> ind[k]?.let { "${esc(s(ctx, "cu_ind_$k"))}: ${esc(valor(ctx, it))}" } }
        sb.append("<div class=\"dx-dos\">")
        if (fort.isNotEmpty()) sb.append("<div class=\"dx-lista ok\"><h5>${u("hBien")}</h5><ul>${fort.joinToString("") { "<li>$it</li>" }}</ul></div>")
        if (d.alertas.isNotEmpty()) sb.append("<div class=\"dx-lista bajo\"><h5>${u("hAlertas")}</h5><ul>${d.alertas.joinToString("") { "<li>${esc(it)}</li>" }}</ul></div>")
        sb.append("</div><$h>${u("hMochilas")}</$h><p class=\"dx-ayuda\">${u("ayudaMochilas")}</p><div class=\"dx-moch\">")
        d.mochilas.forEach { m -> sb.append("<div class=\"dx-m\"><div><b>${esc(m.nombre)}</b>${sem(if (m.ok) Salud.Estado.OK else Salud.Estado.MEDIO)}</div><div class=\"dx-m-riel\"><i class=\"m-${m.k}\" style=\"width:${"%.1f".format(Locale.US, min(100.0, m.v * 100))}%\"></i><em style=\"left:${m.ideal * 100}%\"></em></div><small>${esc(m.txt)}</small></div>") }
        sb.append("</div>")
        sb.append("⟦dinero⟧")
        if (d.cats.isNotEmpty()) {
            sb.append("<$h>${u("hCats")}</$h><p class=\"dx-ayuda\">${u("ayudaCats")}</p><div class=\"dx-tabla\"><table><thead><tr><th>${u("colCategoria")}</th><th class=\"n\">${u("colMes")}</th><th class=\"n\">${u("colPctIng")}</th><th>${u("colLectura")}</th></tr></thead><tbody>")
            d.cats.forEach { c -> sb.append("<tr class=\"${if (c.alto) "alto" else ""}\"><th>${esc(c.nombre)}</th><td class=\"n\">${plata(Math.round(c.mes).toDouble())}</td><td class=\"n\">${pc(c.pctIng)}${c.tope?.let { "<small>${esc(tx.ui("tope").replace("{v}", pc(it)))}</small>" } ?: ""}</td><td>${sem(if (c.alto) Salud.Estado.MEDIO else Salud.Estado.OK)} ${esc(c.txt)}</td></tr>") }
            sb.append("</tbody></table></div>")
        }
        sb.append("⟦salud2⟧<$h>${u("hTendencia")}</$h>")
        if (d.tendencia != null) { sb.append("<div class=\"dx-kpis\">")
            d.tendencia.forEach { t -> val v = t.v; sb.append("<div><span>${esc(t.nombre)}</span><b class=\"${if (v == null) "" else if ((v >= 0) == t.subeBien) "dx-up" else "dx-down"}\">${if (v == null) "—" else (if (v >= 0) "+" else "−") + pc(abs(v))}</b><small>${u("tendSub")}</small></div>") }
            sb.append("</div>") } else sb.append("<p class=\"dx-ayuda\">${u("tendFalta")}</p>")
        if (d.estabilidad.isNotBlank()) sb.append("<div class=\"dx-par\">${esc(d.estabilidad)}</div>")
        sb.append("<$h>${u("hEstres")}</$h><p class=\"dx-ayuda\">${u("ayudaEstres")}</p><div class=\"dx-estres\">")
        d.estres.forEach { e -> sb.append("<div>${sem(e.estado)}<span><b>${esc(e.titulo)}</b><small>${esc(e.txt)}</small></span></div>") }
        sb.append("</div>")
        sb.append("⟦deudas⟧")
        d.deudas?.let { di ->
            sb.append("<$h>${u("hDeudas")}</$h><div class=\"dx-kpis\"><div><span>${u("deudaTotal")}</span><b>${plata(Math.round(di.total).toDouble())}</b></div><div><span>${u("deudaInt")}</span><b>${plata(Math.round(di.intMes).toDouble())}</b><small>${esc(tx.ui("deudaIntPct").replace("{v}", pc(di.intPct)))}</small></div>")
            sb.append("<div><span>${u("deudaCara")}</span><b>${esc(di.cara ?: "—")}</b><small>${if (di.cara != null) esc(tx.ui("anual").replace("{v}", num(di.caraTasa))) else ""}</small></div></div>")
            sb.append("<div class=\"dx-tabla\"><table><thead><tr><th>${u("colDeuda")}</th><th>${u("colTipo")}</th><th class=\"n\">${u("colDebes")}</th><th class=\"n\">${u("colTasa")}</th><th class=\"n\">${u("colCuota")}</th><th class=\"n\">${u("colIntMes")}</th><th class=\"n\">${u("colLibre")}</th></tr></thead><tbody>")
            di.filas.forEach { x -> sb.append("<tr><th>${esc(x.nombre)}</th><td>${u(if (x.buena) "buena" else "consumo")}</td><td class=\"n\">${plata(Math.round(x.saldo).toDouble())}</td><td class=\"n\">${if (x.tasa > 0) "${num(x.tasa)} %" else u("sinDato")}</td><td class=\"n\">${if (x.cuota > 0) plata(Math.round(x.cuota).toDouble()) else "—"}</td><td class=\"n\">${if (x.tasa > 0) plata(Math.round(x.intMes).toDouble()) else "—"}</td><td class=\"n\">${esc(x.libreEn ?: "—")}</td></tr>") }
            sb.append("</tbody></table></div><p class=\"dx-ayuda\">${esc(di.nota)}</p>")
        }
        sb.append("⟦metas⟧")
        if (d.metas.isNotEmpty()) {
            sb.append("<$h>${u("hMetas")}</$h><div class=\"dx-tabla\"><table><thead><tr><th>${u("colMeta")}</th><th class=\"n\">${u("colAvance")}</th><th class=\"n\">${u("colAporte")}</th><th>${u("colEstado")}</th></tr></thead><tbody>")
            d.metas.forEach { m -> sb.append("<tr><th>${esc(m.nombre)}</th><td class=\"n\">${pc(m.avance)}</td><td class=\"n\">${esc(m.aporte)}</td><td>${esc(m.estado)}</td></tr>") }
            sb.append("</tbody></table></div>"); if (d.metasNota.isNotBlank()) sb.append("<p class=\"dx-ayuda\">${esc(d.metasNota)}</p>")
        }
        // Escalones de la rúbrica (igual que la web): por dimensión, el nivel siguiente; en el PDF no van los de después
        val NV = listOf("solida", "estable", "fragil", "vulnerable"); val NT = tx.lista("niveles")
        val primero = (d.escGrupos.flatMap { g -> g.pasos.flatMap { it.second } } + d.cumbre).firstOrNull { !it.ok }
        fun item(x: DiagnosticoFin.Escalon, i: Int) = "<li class=\"${if (x.ok) "ok" else if (x === primero) "ahora" else ""}\"><span class=\"dx-n\">${if (x.ok) "✓" else "${i + 1}"}</span><div><b>${esc(x.t)}</b><span>${esc(x.mes)}</span>" +
            (if (x.cap.isNotEmpty()) "<small>${esc(x.cap)}</small>" else "") + (if (x.ritmo.isNotEmpty()) "<small class=\"dx-t\">${esc(x.ritmo)}</small>" else "") + (if (x.plan.isNotEmpty()) "<small class=\"dx-t\">${esc(x.plan)}</small>" else "") + (if (x.nota.isNotEmpty()) "<small>${esc(x.nota)}</small>" else "") +
            "</div>${if (x.ok) "<em>✓ ${u("cumplido")}</em>" else if (x === primero) "<em>${u("eAhora")}</em>" else ""}</li>"
        sb.append("⟦plan⟧<$h>${u("hRubEsc")}</$h><p class=\"dx-ayuda\">${esc(d.rubAyuda)}</p><div class=\"dx-res\">")
        d.escGrupos.forEach { g -> sb.append("<section class=\"dx-re\"><header><b>${esc(g.t)}</b><span class=\"dx-nv dx-${NV.getOrElse(g.idx) { "na" }}\">${esc(NT.getOrElse(g.idx) { "" })}</span><small>${g.p} / 100</small></header>")
            if (g.pasos.isEmpty()) sb.append("<p class=\"dx-ayuda\">✓ ${u("yaSolida")}</p>")
            else g.pasos.first().let { (n, xs) -> sb.append("<h6>${esc(u("paraLlegar").replace("{n}", NT.getOrElse(n) { "" }))}</h6><ol class=\"dx-escalera\">${xs.mapIndexed { i, x -> item(x, i) }.joinToString("")}</ol>") }
            sb.append("</section>") }
        if (d.cumbre.isNotEmpty()) sb.append("<section class=\"dx-re\"><header><b>${u("cumbreT")}</b></header><p class=\"dx-ayuda\">${esc(d.cumbreAyuda)}</p><ol class=\"dx-escalera\">${d.cumbre.mapIndexed { i, x -> item(x, i) }.joinToString("")}</ol></section>")
        sb.append("</div><$h>${u("hPlan")}</$h><p class=\"dx-ayuda\">${u("ayudaPlan2")}</p>")
        d.plan.forEach { (hz, xs) -> sb.append("<div class=\"dx-hz\"><h5>${esc(hz)}</h5>")
            xs.forEach { x -> sb.append("<article class=\"dx-est\"><header><b>${esc(x.titulo)}</b><span class=\"dx-dimchip\">${esc(x.rub.ifBlank { x.dim })}</span></header><p class=\"dx-por\">${esc(x.por)}</p><ol class=\"dx-pasos\">${x.pasos.joinToString("") { "<li><span class=\"dx-caja\"></span>${esc(it)}</li>" }}</ol>")
                sb.append("<p class=\"dx-mide\"><b>${u("funciona")}</b> ${esc(x.mide)}</p>" + (if (x.compromiso.isNotBlank()) "<p class=\"dx-mide\"><b>${u("tuCompromiso")}</b> ${esc(x.compromiso)}</p>" else "") + "<p class=\"dx-fuente\">${u("fuente")} ${esc(x.fuente)}</p></article>") }
            sb.append("</div>") }
        sb.append("<h5 class=\"dx-sub\">${u("hEscenarios")}</h5><div class=\"dx-tabla\"><table><thead><tr><th>${u("colDentro")}</th><th class=\"n\">${u("colIgual")}</th><th class=\"n\">${u("colPlan")}</th><th class=\"n\">${u("colDif")}</th></tr></thead><tbody>")
        sb.append("<tr><th>${u("hoy")}</th><td class=\"n\">${plata(Math.round(d.netoHoy).toDouble())}</td><td class=\"n\">${plata(Math.round(d.netoHoy).toDouble())}</td><td class=\"n\">—</td></tr>")
        d.escenarios.forEach { x -> sb.append("<tr><th>${esc(x.nombre)}</th><td class=\"n\">${plata(Math.round(x.igual).toDouble())}</td><td class=\"n\"><b>${plata(Math.round(x.plan).toDouble())}</b></td><td class=\"n dx-up\">+ ${plata(Math.round(x.plan - x.igual).toDouble())}</td></tr>") }
        sb.append("</tbody></table></div><p class=\"dx-ayuda\">${u("ayudaEscenarios")}</p>")
        sb.append("⟦compromisos⟧<$h>${u("hComp")}</$h><p class=\"dx-ayuda\">${u("ayudaComp")}</p><div class=\"dx-tabla\"><table><thead><tr><th>#</th><th>${u("colComp")}</th><th>${u("colFrec")}</th><th>${u("colMetaC")}</th><th>${u("colOk")}</th></tr></thead><tbody>")
        d.compromisos.forEachIndexed { i, c -> sb.append("<tr><td>${i + 1}</td><td>${esc(c.texto)}</td><td>${esc(c.frec)}</td><td>${esc(c.meta)}</td><td><span class=\"dx-caja\"></span></td></tr>") }
        sb.append("</tbody></table></div><div class=\"dx-firmas\"><div><span></span><small>${u("firma")}</small></div><div><span></span><small>${u("fecha")}</small></div><div><span>${esc(d.revision)}</span><small>${u("revision")}</small></div></div>")
        sb.append("⟦glosario⟧<div class=\"dx-conf\">${esc(d.confianza)}</div><$h>${u("hGlosario")}</$h><dl class=\"dx-glos\">${d.glosario.joinToString("") { (t, x) -> "<div><dt>${esc(t)}</dt><dd>${esc(x)}</dd></div>" }}</dl>")
        sb.append("<p class=\"dx-metodo\">${esc(d.metodo)}</p>")
        val partes = sb.split(Regex("⟦(\\w+)⟧")); val claves = Regex("⟦(\\w+)⟧").findAll(sb).map { it.groupValues[1] }.toList()
        val seg = mutableMapOf<String, String>(); claves.forEachIndexed { i, k -> seg[k] = (seg[k] ?: "") + partes[i + 1] }
        val html = tramos.joinToString("") { seg[it] ?: "" }
        return if (html.isBlank()) "" else "<div class=\"dx dx-pdf\">$html</div>"
    }

    /** El Registro del periodo (año, mes, semana, día o todo) listo para «Guardar como PDF»: resumen por tipo,
     *  en qué se fue por categoría y cada movimiento día por día (en el año y en «Todo», agrupado por mes). Igual que la web. */
    fun registroHtml(ctx: Context, libro: Libro, e: EscalaReg, f: LocalDate, cat: String? = null, titular: String = ""): String {
        val tx = textos(ctx); val plata: (Double) -> String = { Cuentas.formato(it, libro.moneda) }
        val (ini, fin) = rangoReg(e, f)
        val filtro = cat?.split(":")?.takeIf { it.size == 2 }
        val fechas = (libro.dias.keys + libro.programados.keys).filter { it >= ini.toString() && it <= fin.toString() }.distinct().sorted()
        val porDia = fechas.map { d -> d to libro.movs(d).filter { filtro == null || (it.t == filtro[0] && it.c == filtro[1]) } }.filter { it.second.isNotEmpty() }
        val todos = porDia.flatMap { it.second }; val sm = Cuentas.sumar(todos.filter { !it.prog }, libro.propias)
        val col = mapOf("ing" to "#2F6B4A", "gas" to "#6B2A1A", "aho" to "#2F5D7C", "inv" to "#6A4A7E", "gen" to "#A0522D")
        val tipos = Cuentas.Tipo.entries.filter { it != Cuentas.Tipo.GEN || sm.gen > 0 }
        fun nTipo(t: Cuentas.Tipo) = s(ctx, "cu_${t.codigo}")
        fun nTipo1(t: Cuentas.Tipo) = s(ctx, "cu_${t.codigo}1").let { if (it.startsWith("cu_")) nTipo(t) else it }
        fun nomCat(t: Cuentas.Tipo, c: String) = if (c.startsWith("u_")) libro.propias[t.codigo]?.firstOrNull { it.c == c }?.n ?: c else s(ctx, "cu_cat_${t.codigo}_$c").let { if (it.startsWith("cu_cat_")) c else it }
        val titulo = when (e) {
            EscalaReg.TODO -> tx.reg("todo"); EscalaReg.ANIO -> "${f.year}"; EscalaReg.MES -> nomMes(YearMonth.from(f).toString())
            EscalaReg.SEMANA -> "${ini.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))} – ${fin.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}"
            EscalaReg.DIA -> mayus(f.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)))
        } + (filtro?.let { " · " + nomCat(Cuentas.Tipo.de(it[0]), it[1]) } ?: "")
        val sb = StringBuilder()
        sb.append("<h2>${esc(tx.reg("resumen"))}</h2><div class=\"sumas\">")
        tipos.forEach { t -> sb.append("<div style=\"--c:${col[t.codigo]}\"><i></i><span>${esc(nTipo(t))}</span><b>${plata(sm.de(t))}</b></div>") }
        sb.append("<div class=\"total\"><span>${esc(tx.reg("totalDisp"))}</span><b>${plata(sm.disponible)}</b></div></div>")
        val porCat = tipos.mapNotNull { t ->
            val m = todos.filter { it.t == t.codigo && !it.prog }.groupBy { nomCat(t, it.c) }.mapValues { (_, v) -> v.sumOf { it.m } }.entries.sortedByDescending { it.value }
            if (m.isEmpty()) null else { val tot = sm.de(t)
                "<div class=\"cat\" style=\"--c:${col[t.codigo]}\"><h3><i></i>${esc(nTipo(t))} <span>${plata(tot)}</span></h3><table>" + m.joinToString("") { (c, v) -> val p = if (tot > 0) Math.round(v / tot * 100) else 0
                    "<tr><td>${esc(c)}</td><td class=\"b\"><span class=\"bar\"><i style=\"width:$p%\"></i></span></td><td class=\"n\">${plata(v)}</td><td class=\"n p\">$p %</td></tr>" } + "</table></div>" }
        }
        if (porCat.isNotEmpty()) sb.append("<h2>${esc(tx.reg("enQue"))}</h2><div class=\"cats\">${porCat.joinToString("")}</div>")
        fun filaMov(y: Cuentas.Mov): String { val t = Cuentas.Tipo.de(y.t); val catN = nomCat(t, y.c); val nota = y.n.trim(); val tit = if (nota.isNotEmpty()) nota else catN
            val signo = when (t) { Cuentas.Tipo.ING -> "+ "; Cuentas.Tipo.GAS, Cuentas.Tipo.GEN -> "− "; else -> "" }
            return "<tr class=\"${if (y.prog) "prog" else ""}\"><td class=\"t\"><i style=\"background:${col[t.codigo]}\"></i>${esc(nTipo1(t))}</td><td>${esc(tit)}${if (tit != catN) "<small>${esc(catN)}</small>" else ""}${if (y.fx != null) "<small>${esc(tx.reg("cadaMes"))}</small>" else ""}</td><td class=\"n\" style=\"color:${if (t == Cuentas.Tipo.GAS || t == Cuentas.Tipo.GEN) "#1D2427" else col[t.codigo]}\">$signo${plata(y.m)}</td></tr>" }
        fun bloqueDia(d: String, xs: List<Cuentas.Mov>): String { val sd = Cuentas.sumar(xs.filter { !it.prog }, libro.propias)
            return "<section class=\"dia\"><h3>${esc(mayus(LocalDate.parse(d).format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))))}<span class=\"${if (sd.disponible < 0) "neg" else ""}\">${if (sd.disponible >= 0) "+ " else "− "}${plata(abs(sd.disponible))}</span></h3><table>${xs.joinToString("") { filaMov(it) }}</table></section>" }
        sb.append("<h2>${esc(tx.reg("movXmov"))}</h2>")
        if (porDia.isEmpty()) sb.append("<p class=\"vacio\">${esc(tx.reg("vacio"))}</p>")
        else if (e == EscalaReg.ANIO || e == EscalaReg.TODO) porDia.groupBy { it.first.take(7) }.forEach { (ym, ds) -> val s2 = Cuentas.sumar(ds.flatMap { it.second }.filter { !it.prog }, libro.propias)
            sb.append("<h2 class=\"mes\">${esc(nomMes(ym))}<span>${esc(tx.reg("entroSalio", "i" to plata(s2.ing), "s" to plata(s2.gas + s2.aho + s2.inv + s2.gen), "q" to plata(s2.disponible)))}</span></h2>")
            ds.forEach { (d, xs) -> sb.append(bloqueDia(d, xs)) } }
        else porDia.forEach { (d, xs) -> sb.append(bloqueDia(d, xs)) }
        sb.append("<p class=\"pie\">${esc(tx.reg("generado", "f" to LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))))}</p>")
        val css = "*{box-sizing:border-box}body{font:13px/1.5 Roboto,system-ui,sans-serif;color:#1D2427;margin:0;-webkit-print-color-adjust:exact;print-color-adjust:exact}" +
            ".banda{background:#1D4535;color:#EEF5F0;padding:18px 28px;display:flex;justify-content:space-between;align-items:center}.banda b{font:600 20px Georgia,serif}.banda span{font-size:12px;letter-spacing:.06em;text-transform:uppercase;opacity:.85;text-align:right}" +
            ".cuerpo{padding:18px 28px}h1{font:600 26px Georgia,serif;margin:0 0 2px;color:#1D4535}.sub{color:#5A666B;margin:0 0 12px}" +
            "h2{font:600 18px/1.3 Georgia,serif;color:#1D4535;margin:22px 0 10px;padding-bottom:6px;border-bottom:.5px solid #CFE0D6;display:flex;align-items:baseline;gap:12px}h2 span{margin-left:auto;font:400 12px Roboto,sans-serif;color:#5A666B}" +
            ".sumas{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}.sumas div{border:.5px solid #D9E3DD;border-radius:12px;padding:10px 12px;display:grid;grid-template-columns:auto 1fr;column-gap:8px;align-items:center}" +
            ".sumas i{grid-row:span 2;width:10px;height:10px;border-radius:50%;background:var(--c)}.sumas span{font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:#5A666B}.sumas b{font:600 16px Georgia,serif}" +
            ".sumas .total{grid-column:1/-1;background:#EEF5F0;border-color:#BFD7C8;grid-template-columns:1fr auto}.sumas .total span{font-size:12px;color:#1D4535;font-weight:600}.sumas .total b{font-size:20px;color:#1D4535;grid-row:1}" +
            ".cats{display:grid;grid-template-columns:1fr 1fr;gap:6px 24px}.cat{break-inside:avoid}.cat h3{display:flex;align-items:center;gap:8px;font:600 14px Roboto,sans-serif;margin:10px 0 4px}.cat h3 i{width:9px;height:9px;border-radius:50%;background:var(--c)}.cat h3 span{margin-left:auto}" +
            "table{width:100%;border-collapse:collapse}td{padding:5px 6px;border-bottom:.5px solid #EEF1F0;vertical-align:top;font-size:12.5px}td.n{text-align:right;white-space:nowrap;font-weight:600}td.p{color:#5A666B;font-weight:400;width:44px}" +
            "td.b{width:34%}.bar{display:block;height:5px;border-radius:3px;background:#EEF1F0;overflow:hidden;margin-top:6px}.bar i{display:block;height:100%;background:var(--c)}" +
            "td small{display:block;color:#5A666B;font-size:11px}td.t{width:96px;color:#5A666B;font-size:11.5px;white-space:nowrap}td.t i{display:inline-block;width:8px;height:8px;border-radius:50%;margin-right:6px}" +
            "tr.prog td{opacity:.55}.dia{break-inside:avoid;margin:0 0 12px}.dia h3{display:flex;justify-content:space-between;font:600 13.5px Roboto,sans-serif;margin:0 0 4px;padding:6px 8px;background:#F4F8F5;border-radius:8px}" +
            ".dia h3 span{color:#1D4535}.dia h3 span.neg{color:#B3261E}h2.mes{break-after:avoid}.vacio{color:#5A666B;font-style:italic}.pie{margin-top:28px;color:#5A666B;font-size:11.5px}@page{size:A4;margin:12mm 10mm 14mm}"
        val tituloTapa = tx.reg(when (e) { EscalaReg.ANIO -> "anio"; EscalaReg.MES -> "mes"; EscalaReg.SEMANA -> "semana"; EscalaReg.DIA -> "dia"; EscalaReg.TODO -> "todo" })
        val rtl = Locale.getDefault().language == "ar"
        val html = "<!doctype html><html lang=\"${Locale.getDefault().language}\"${if (rtl) " dir=\"rtl\"" else ""}><head><meta charset=\"utf-8\"><style>$css</style></head><body>" +
            "<div class=\"cuerpo\"><h1>${esc(tituloTapa)}</h1><p class=\"sub\">${esc(titulo)} · ${esc(tx.reg("nMovs", "n" to todos.size))}</p>$sb</div></body></html>"
        val tituloT = tx.tapa(when (e) { EscalaReg.TODO -> "regTodo"; EscalaReg.ANIO -> "regAnio"; EscalaReg.MES -> "regMes"; EscalaReg.SEMANA -> "regSemana"; else -> "regDia" })
        val por = TapasInforme.Portada(tx.tapa("ascenso"), tx.tapa("regMov"), tituloT, titulo, tx.tapa("dispPeriodo"), esc("${plata(sm.disponible)} · ${tx.reg("nMovs", "n" to todos.size)}"),
            listOf(tx.tapa("titular") to titular.ifBlank { "—" }, tx.tapa("periodo") to titulo, tx.tapa("ingresos") to plata(sm.ing), tx.tapa("gastos") to plata(sm.gas), tx.tapa("ahoInv") to plata(sm.aho + sm.inv)))
        return TapasInforme.envolver(ctx, html, TapasInforme.Tema.VERDE, "SuRoute · ${tx.tapa("ascenso")} · $titulo", tx.tapa("regMov"), por, TapasInforme.contraFin(tx, tx.tapa("msjReg")),
            TapasInforme.seccionFirmas(ctx, "fin", "${tx.tapa("regMov")} · $titulo", TapasInforme.hoyLargo(), TapasInforme.Tema.VERDE.tf))
    }
    fun imprimirRegistro(ctx: Context, libro: Libro, e: EscalaReg, f: LocalDate, cat: String? = null) =
        TapasInforme.imprimir(ctx, "SuRoute-registro-$f") { p -> registroHtml(ctx, libro, e, f, cat, p.nombre) }

    /** Abre el diálogo de impresión del sistema con el análisis (ahí se elige «Guardar como PDF»). */
    fun imprimir(ctx: Context, libro: Libro, anio: Int? = null, secs: Set<String> = SECCIONES.toSet(), meses: List<String>? = null, resumen: Boolean = false, esencial: Boolean = false) =
        TapasInforme.imprimir(ctx, if (resumen) "SuRoute-resumen-financiero-${LocalDate.now()}" else "SuRoute-analisis-${LocalDate.now()}") { p -> html(ctx, libro, anio, secs, p.nombre, meses, resumen, esencial) }
    /** La versión elegida la última vez: la esencial por defecto. */
    fun esencialElegida(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("ver", "esencial") != "completo"
    fun recordarVersion(ctx: Context, esencial: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("ver", if (esencial) "esencial" else "completo").apply()
}

/** Tarjeta flotante al descargar: el periodo y qué secciones lleva el análisis (se recuerda la última elección). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoInforme(libro: Libro, onCerrar: () -> Unit, onListo: () -> Unit, mesInicial: String? = null) {
    val ctx = LocalContext.current
    val tx = remember { InformeFinanciero.textos(ctx) }
    var anio by remember { mutableStateOf<Int?>(null) }
    // «Elegir meses»: uno, varios o los que quiera (llega con el mes que se estaba viendo)
    var porMeses by remember { mutableStateOf(mesInicial != null) }
    var elegidos by remember { mutableStateOf(listOfNotNull(mesInicial).toSet()) }
    val ymHoy = remember { YearMonth.now().toString() }
    val conDatos = remember(libro) { libro.dias.filterValues { it.isNotEmpty() }.keys.map { it.take(7) }.toSet() }
    var secs by remember { mutableStateOf(InformeFinanciero.elegidas(ctx)) }
    var esencial by remember { mutableStateOf(InformeFinanciero.esencialElegida(ctx)) }
    val anios = remember(libro) { libro.anios.sortedDescending() }
    AlertDialog(onDismissRequest = onCerrar,
        title = { Text(tx.t("dlgTitulo")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tx.t("dlgAyuda"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(tx.t("verTit"), Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(esencial, { esencial = true; InformeFinanciero.recordarVersion(ctx, true) }, { Text(tx.t("verEsencial")) })
                    FilterChip(!esencial, { esencial = false; InformeFinanciero.recordarVersion(ctx, false) }, { Text(tx.t("verCompleto")) })
                }
                if (esencial) Text(tx.t("verNota"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(tx.t("periodo"), Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(anio == null && !porMeses, { anio = null; porMeses = false }, { Text(tx.t("ultimos12")) })
                    anios.forEach { a -> FilterChip(anio == a && !porMeses, { anio = a; porMeses = false }, { Text(tx.t("anio", "a" to a)) }) }
                    FilterChip(porMeses, { porMeses = true; anio = null }, { Text(ctx.getString(R.string.inf_elegir_meses)) }, leadingIcon = { Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp)) })
                }
                if (porMeses) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ctx.getString(R.string.inf_meses), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        TextButton({ elegidos = setOf(ymHoy) }) { Text(ctx.getString(R.string.inf_este_mes)) }
                        TextButton({ elegidos = emptySet() }) { Text(tx.t("nada")) }
                    }
                    anios.forEach { a ->
                        Text("$a", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..12).map { "%d-%02d".format(a, it) }.forEach { ym -> val on = ym in elegidos
                                FilterChip(on, { elegidos = if (on) elegidos - ym else elegidos + ym }, enabled = ym <= ymHoy,
                                    label = { Text(YearMonth.parse(ym).month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault()) + if (ym in conDatos) " •" else "") }) }
                        }
                    }
                    Text(ctx.getString(R.string.inf_meses_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!esencial) Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tx.t("contenido"), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton({ secs = InformeFinanciero.SECCIONES.toSet() }) { Text(tx.t("todo")) }
                    TextButton({ secs = emptySet() }) { Text(tx.t("nada")) }
                }
                // El resumen ejecutivo es un PDF aparte de dos páginas: el resumen y las finanzas mes a mes
                androidx.compose.material3.OutlinedButton(onClick = { InformeFinanciero.imprimir(ctx, libro, anio, emptySet(), if (porMeses) elegidos.sorted() else null, resumen = true); onListo(); onCerrar() },
                    enabled = !porMeses || elegidos.isNotEmpty(), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text(" " + tx.ej("resumen2")) }
                // Agrupadas por las cuatro partes del informe, en el orden en que se imprimen
                if (!esencial) InformeFinanciero.PARTES.forEachIndexed { i, ks -> Text(ctx.getString(R.string.inf_parte, i + 1) + " · " + ctx.getString(listOf(R.string.inf_parte_1, R.string.inf_parte_2, R.string.inf_parte_3, R.string.inf_parte_4)[i]),
                    Modifier.padding(top = 10.dp, bottom = 2.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                ks.filter { it in InformeFinanciero.SECCIONES }.forEach { k ->
                    val (t, ay) = tx.sec(k); val on = k in secs
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Checkbox) { secs = if (on) secs - k else secs + k }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, null)
                        Column(Modifier.padding(start = 8.dp).weight(1f)) {
                            Text(t, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(ay, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } }
                if (esencial) Unit
                else if (secs.isEmpty() && porMeses && elegidos.isNotEmpty()) Text(ctx.getString(R.string.inf_solo_mes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else if (secs.isEmpty()) Text(tx.t("eligeUna"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                com.rutaalacima.app.ui.components.BotonFirmas("fin", conTexto = true)
            }
        },
        confirmButton = {
            // Con meses elegidos y nada marcado, se descarga lo esencial del mes: resumen, balance y el día a día
            val efectivas = if (secs.isEmpty() && porMeses && elegidos.isNotEmpty()) setOf("resumen", "balance", "dias") else secs
            Button(enabled = (esencial || efectivas.isNotEmpty()) && (!porMeses || elegidos.isNotEmpty()), onClick = {
                if (!esencial && secs.isNotEmpty()) InformeFinanciero.recordar(ctx, secs)
                InformeFinanciero.imprimir(ctx, libro, anio, efectivas, if (porMeses) elegidos.sorted() else null, esencial = esencial); onListo(); onCerrar()
            }) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text(" " + tx.t("descargar") + if (esencial) "" else " (" + tx.t("nDeM", "n" to secs.size, "m" to InformeFinanciero.SECCIONES.size) + ")") }
        },
        dismissButton = { TextButton(onCerrar) { Text(tx.t("cancelar")) } })
}
