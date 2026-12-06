package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.ui.components.RutaCard
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/* «Tus topes mes a mes» (igual que la web, topesMesTabla en 64-habitos.js, y el iPhone, TopesMesVista.swift):
 * cada bolsillo de gastos en una fila, sus meses en columnas y su tope al lado. El tope es el de cada mes (Ajusta tus gastos);
 * el del periodo es ese tope por los meses que ya pasaron. Lo que pasó el tope se marca con ▲ (no solo con color). */

data class TopeMesFila(val c: String, val nom: String, val v: List<Double>, val tope: Double) {
    val tot get() = v.sum()
    fun topeT(n: Int) = tope * n
}
data class TopesMes(val ms: List<YearMonth>, val filas: List<TopeMesFila>) {
    val n get() = ms.size
    val conTope get() = filas.filter { it.tope > 0 }
    val porMes get() = ms.indices.map { i -> filas.sumOf { it.v[i] } }
    val topeMes get() = conTope.sumOf { it.tope }
    val tot get() = filas.sumOf { it.tot }
    val topeT get() = topeMes * n
    val totConTope get() = conTope.sumOf { it.tot }
    val pasados get() = filas.sumOf { f -> if (f.tope > 0) f.v.count { it > f.tope } else 0 }
}

fun topesMes(ctx: Context, libro: Libro, meses: List<String>): TopesMes? {
    val hoyYm = YearMonth.now()
    val ms = meses.distinct().mapNotNull { runCatching { YearMonth.parse(it) }.getOrNull() }.filter { it <= hoyYm }.sorted().takeLast(12)
    if (ms.isEmpty()) return null
    val sumas = ms.map { libro.suma("$it-") }
    fun nom(c: String) = if (c.startsWith("u_")) libro.propias["gas"]?.firstOrNull { it.c == c }?.n ?: c
        else ctx.resources.getIdentifier("cu_cat_gas_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }
    val filas = Cuentas.categorias(Tipo.GAS, libro.propias, conQuitados = true).map { (c, _) ->
        TopeMesFila(c, nom(c), sumas.map { Math.round(it.categorias[Tipo.GAS to c] ?: 0.0).toDouble() }, libro.topes["gas:$c"] ?: 0.0)
    }.filter { it.tot > 0 || it.tope > 0 }.sortedByDescending { it.tot }
    return if (filas.isEmpty()) null else TopesMes(ms, filas)
}

/** Cifra corta: «1,2 M», «548 k». */
fun plataCorta(v: Double): String {
    val a = abs(v); val nf = NumberFormat.getNumberInstance(Locale.getDefault())
    fun n(x: Double, d: Int) = nf.apply { maximumFractionDigits = d; minimumFractionDigits = 0 }.format(x)
    val t = if (a >= 1e9) n(a / 1e9, if (a >= 1e10) 0 else 1) + " B" else if (a >= 1e6) n(a / 1e6, if (a >= 1e7) 0 else 1) + " M" else if (a >= 1e3) n(a / 1e3, if (a >= 1e4) 0 else 1) + " k" else n(a, 0)
    return (if (v < 0) "−" else "") + t
}

private fun mesCorto(ym: YearMonth, varios: Boolean) = ym.month.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault()).trimEnd('.')
    .replaceFirstChar { it.titlecase(Locale.getDefault()) } + if (varios) " " + ym.year.toString().takeLast(2) else ""

/** La nota bajo la tabla. */
private fun notaTopes(ctx: Context, d: TopesMes): String =
    if (d.conTope.isEmpty()) ctx.getString(R.string.tm_sin_topes)
    else ctx.getString(R.string.tm_nota, d.n) + " " + (if (d.pasados > 0) ctx.getString(R.string.tm_pasados, d.pasados) else ctx.getString(R.string.tm_ninguno)) +
        if (d.conTope.size < d.filas.size) " " + ctx.getString(R.string.tm_parcial) else ""

private fun difTexto(ctx: Context, tope: Double, tot: Double, f: (Double) -> String): Pair<String, Int> {
    if (tope <= 0) return ctx.getString(R.string.tm_sin) to 0
    val x = tope - tot
    return if (abs(x) < 1000) ctx.getString(R.string.tm_justo) to 1 else if (x < 0) ctx.getString(R.string.tm_mas, f(-x)) to -1 else ctx.getString(R.string.tm_menos, f(x)) to 1
}

/** Para el informe PDF (cifras cortas para que quepan los 12 meses). */
fun topesMesHtml(ctx: Context, libro: Libro, meses: List<String>): String {
    val d = topesMes(ctx, libro, meses) ?: return ""
    fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    val varios = d.ms.map { it.year }.distinct().size > 1
    fun celda(v: Double, tope: Double) = if (tope > 0 && v > tope) "<td class=\"n mal\">${esc(plataCorta(v))} ▲</td>" else if (v > 0) "<td class=\"n\">${esc(plataCorta(v))}</td>" else "<td class=\"n suave\">—</td>"
    fun dif(tope: Double, tot: Double) = difTexto(ctx, tope, tot, ::plataCorta).let { (t, k) -> "<td class=\"n ${when (k) { -1 -> "mal"; 1 -> "bien"; else -> "suave" }}\">${esc(t)}</td>" }
    val sb = StringBuilder("<h3 class=\"hb-h\">${esc(ctx.getString(R.string.tm_t))}</h3><p class=\"hb-nota\">${esc(ctx.getString(R.string.tm_que))}</p><div class=\"tm-pdf\"><table class=\"tm-t\"><thead><tr><th>${esc(ctx.getString(R.string.hb_c_bolsillo))}</th><th class=\"n\">${esc(ctx.getString(R.string.tm_c_tope))}</th>")
    d.ms.forEach { sb.append("<th class=\"n\">${esc(mesCorto(it, varios))}</th>") }
    sb.append("<th class=\"n\">${esc(ctx.getString(R.string.cu_total))}</th><th class=\"n\">${esc(ctx.getString(R.string.tm_c_tope_t))}</th><th class=\"n\">${esc(ctx.getString(R.string.tm_c_dif))}</th></tr></thead><tbody>")
    d.filas.forEach { x -> sb.append("<tr><th scope=\"row\">${esc(x.nom)}</th><td class=\"n\">${if (x.tope > 0) esc(plataCorta(x.tope)) else "—"}</td>${x.v.joinToString("") { celda(it, x.tope) }}<td class=\"n\"><b>${esc(plataCorta(x.tot))}</b></td><td class=\"n\">${if (x.tope > 0) esc(plataCorta(x.topeT(d.n))) else "—"}</td>${dif(x.tope, x.tot)}</tr>") }
    val todosConTope = d.conTope.size == d.filas.size
    sb.append("</tbody><tfoot><tr><th scope=\"row\">${esc(ctx.getString(R.string.cu_total))}</th><td class=\"n\">${if (d.topeMes > 0) esc(plataCorta(d.topeMes)) else "—"}</td>${d.porMes.joinToString("") { celda(it, if (todosConTope) d.topeMes else 0.0) }}" +
        "<td class=\"n\"><b>${esc(plataCorta(d.tot))}</b></td><td class=\"n\">${if (d.topeT > 0) esc(plataCorta(d.topeT)) else "—"}</td>${if (d.conTope.isNotEmpty()) dif(d.topeT, d.totConTope) else "<td class=\"n\"></td>"}</tr></tfoot></table></div>")
    sb.append("<p class=\"hb-nota\">${esc(notaTopes(ctx, d))}</p>")
    return sb.toString()
}

/** En la vista del año: la tabla con desplazamiento lateral y el nombre del bolsillo fijo a la izquierda. */
@Composable
fun TopesMesCard(libro: Libro, meses: List<String>, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val d = remember(libro, meses) { topesMes(ctx, libro, meses) } ?: return
    var ajustar by remember { mutableStateOf(false) }
    val varios = d.ms.map { it.year }.distinct().size > 1
    val mal = MaterialTheme.colorScheme.error; val suave = MaterialTheme.colorScheme.onSurfaceVariant; val bien = Color(0xFF3F7A4A)
    val alto = 40.dp
    val todosConTope = d.conTope.size == d.filas.size
    RutaCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tm_t), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            FilledTonalButton({ ajustar = true }) { Icon(Icons.Filled.Tune, null, Modifier.padding(end = 6.dp)); Text(stringResource(R.string.aj_btn)) }
        }
        Text(stringResource(R.string.tm_que), Modifier.padding(top = 8.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)).padding(10.dp),
            style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        @Composable fun Celda(t: String, w: Dp, color: Color = Color.Unspecified, negrita: Boolean = false, fin: Boolean = true, desc: String? = null) =
            Text(t, (if (desc != null) Modifier.semantics { contentDescription = desc } else Modifier).width(w).height(alto).padding(horizontal = 6.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall, color = color, fontWeight = if (negrita) FontWeight.SemiBold else null, textAlign = if (fin) TextAlign.End else TextAlign.Start,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        @Composable fun Mes(v: Double, tope: Double) { val pasa = tope > 0 && v > tope
            Celda(if (v > 0) plataCorta(v) + if (pasa) " ▲" else "" else "—", 72.dp, if (pasa) mal else if (v > 0) Color.Unspecified else suave, pasa,
                desc = if (pasa) stringResource(R.string.tm_pasa, plata(v - tope)) else null) }
        @Composable fun Dif(tope: Double, tot: Double) { val (t, k) = difTexto(ctx, tope, tot, plata); Celda(t, 150.dp, when (k) { -1 -> mal; 1 -> bien; else -> suave }, k == -1) }
        Row {
            // Columna fija: el nombre de cada bolsillo
            Column(Modifier.width(118.dp)) {
                Celda(stringResource(R.string.hb_c_bolsillo), 118.dp, suave, fin = false)
                d.filas.forEach { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant); Celda(it.nom, 118.dp, fin = false) }
                HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant); Celda(stringResource(R.string.cu_total), 118.dp, negrita = true, fin = false)
            }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row { Celda(stringResource(R.string.tm_c_tope), 104.dp, suave); d.ms.forEach { Celda(mesCorto(it, varios), 72.dp, suave) }
                    Celda(stringResource(R.string.cu_total), 104.dp, suave); Celda(stringResource(R.string.tm_c_tope_t), 120.dp, suave); Celda(stringResource(R.string.tm_c_dif), 150.dp, suave) }
                d.filas.forEach { x -> HorizontalDivider(Modifier.width(104.dp + 72.dp * d.n + 374.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row { Celda(if (x.tope > 0) plata(x.tope) else "—", 104.dp, if (x.tope > 0) Color.Unspecified else suave); x.v.forEach { Mes(it, x.tope) }
                        Celda(plata(x.tot), 104.dp, negrita = true); Celda(if (x.tope > 0) plata(x.topeT(d.n)) else "—", 120.dp, if (x.tope > 0) Color.Unspecified else suave); Dif(x.tope, x.tot) } }
                HorizontalDivider(Modifier.width(104.dp + 72.dp * d.n + 374.dp), thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row { Celda(if (d.topeMes > 0) plata(d.topeMes) else "—", 104.dp, negrita = true); d.porMes.forEach { Mes(it, if (todosConTope) d.topeMes else 0.0) }
                    Celda(plata(d.tot), 104.dp, negrita = true); Celda(if (d.topeT > 0) plata(d.topeT) else "—", 120.dp, negrita = true)
                    if (d.conTope.isNotEmpty()) Dif(d.topeT, d.totConTope) else Spacer(Modifier.width(150.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(notaTopes(ctx, d), style = MaterialTheme.typography.bodySmall, color = suave)
    }
    if (ajustar) AjustarGastosDialogo(libro, plata, vm) { ajustar = false }
}
