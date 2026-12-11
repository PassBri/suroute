package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Info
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

/**
 * En la vista del año: un mapa de calor (igual que la web, topesMesMapa en 64-habitos.js). Cada bolsillo es una fila con
 * su tope; cada mes, una casilla cuyo color dice cómo le fue frente al tope; a la derecha, el promedio al mes y la
 * diferencia con el tope. Los que más se pasan van primero. El nombre queda fijo y los meses se desplazan.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun TopesMesCard(libro: Libro, meses: List<String>, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val d = remember(libro, meses) { topesMes(ctx, libro, meses) } ?: return
    var ajustar by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val varios = d.ms.map { it.year }.distinct().size > 1
    val verde = Color(0xFF3E7A5A); val oro = Color(0xFFC9973B); val burdeos = cs.primary
    fun promDe(f: TopeMesFila) = f.v.count { it > 0 }.let { m -> if (m == 0) 0.0 else f.tot / m }
    fun colorDe(v: Double, tope: Double): Color = when {
        v <= 0 -> Color.Transparent; tope <= 0 -> cs.surfaceContainerHigh
        v <= tope -> verde.copy(alpha = 0.20f); v <= tope * 1.2 -> oro.copy(alpha = 0.32f); else -> burdeos.copy(alpha = 0.24f)
    }
    val filas = d.filas.sortedWith(compareByDescending<TopeMesFila> { it.tope > 0 }.thenByDescending { if (it.tope > 0) promDe(it) - it.tope else Double.NEGATIVE_INFINITY }.thenByDescending { it.tot })
    val seVan = d.conTope.count { promDe(it) > it.tope }
    val siempre = d.filas.filter { f -> f.tope > 0 && f.v.count { it > 0 } >= 2 && f.v.filter { it > 0 }.all { it > f.tope } }.map { "«${it.nom}»" }
    val promTot = d.tot / d.n
    RutaCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tm_t), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            FilledTonalButton({ ajustar = true }) { Icon(Icons.Filled.Tune, null, Modifier.padding(end = 6.dp)); Text(stringResource(R.string.aj_btn)) }
        }
        // Lo esencial en una línea y la leyenda
        androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val st = MaterialTheme.typography.bodySmall
            if (d.conTope.isNotEmpty()) {
                Text(stringResource(R.string.tmm_con, d.conTope.size, d.filas.size), style = st, color = cs.onSurfaceVariant)
                Text(stringResource(R.string.tmm_sevan, seVan), style = st, color = cs.onSurfaceVariant)
                Text(stringResource(R.string.tmm_meses, d.pasados), style = st, color = cs.onSurfaceVariant)
            } else Text(stringResource(R.string.tm_sin_topes), style = st, color = cs.onSurfaceVariant)
            Text(stringResource(R.string.tmm_gastas, plata(Math.round(promTot).toDouble())), style = st, fontWeight = FontWeight.SemiBold)
        }
        androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 8.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(R.string.tmm_ok to verde.copy(alpha = 0.20f), R.string.tmm_cerca to oro.copy(alpha = 0.32f), R.string.tmm_pasa to burdeos.copy(alpha = 0.24f), R.string.tmm_sin to cs.surfaceContainerHigh).forEach { (t, c) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.size(12.dp).background(c, RoundedCornerShape(3.dp))); Spacer(Modifier.width(5.dp))
                    Text(stringResource(t), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        }
        val alto = 40.dp; val anchoNom = 112.dp; val anchoMes = 54.dp
        @Composable fun Nombre(nom: String, sub: String, negrita: Boolean = false) = Column(Modifier.width(anchoNom).height(alto), verticalArrangement = Arrangement.Center) {
            Text(nom, style = MaterialTheme.typography.bodyMedium, fontWeight = if (negrita) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
        @Composable fun Casilla(v: Double, tope: Double, desc: String) {
            val vacia = v <= 0
            androidx.compose.foundation.layout.Box(Modifier.padding(2.dp).width(anchoMes - 4.dp).height(alto - 4.dp).clip(RoundedCornerShape(8.dp)).background(colorDe(v, tope))
                .then(if (vacia) Modifier.border(1.dp, cs.outlineVariant, RoundedCornerShape(8.dp)) else Modifier).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
                if (!vacia) Text(plataCorta(v), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        @Composable fun Fin(prom: Double, tope: Double) = Row(Modifier.width(130.dp).height(alto).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(plataCorta(prom), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (tope > 0) { val r = prom - tope
                val (t, c) = when { abs(r) < 1000 -> stringResource(R.string.tm_justo) to verde; r > 0 -> "+" + plataCorta(r) to burdeos; else -> "−" + plataCorta(-r) to verde }
                Text(t, Modifier.background(c.copy(alpha = 0.14f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = c)
            } else Text(stringResource(R.string.tm_sin), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        Row {
            // Columna fija: el nombre y el tope de cada bolsillo
            Column(Modifier.width(anchoNom)) {
                Text(stringResource(R.string.hb_c_bolsillo), Modifier.height(24.dp), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                filas.forEach { Nombre(it.nom, if (it.tope > 0) stringResource(R.string.tmm_tope, plataCorta(it.tope)) else stringResource(R.string.tmm_sin)) }
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = cs.outlineVariant)
                Nombre(stringResource(R.string.cu_total), if (d.topeMes > 0) stringResource(R.string.tmm_topes, plataCorta(d.topeMes)) else stringResource(R.string.tmm_sin), negrita = true)
            }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row(Modifier.height(24.dp)) { d.ms.forEach { Text(mesCorto(it, varios), Modifier.width(anchoMes), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center) }
                    Text(stringResource(R.string.tmm_al_mes), Modifier.width(130.dp).padding(start = 8.dp), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant) }
                filas.forEach { x -> Row { x.v.forEachIndexed { i, v -> Casilla(v, x.tope, "${x.nom}, ${mesCorto(d.ms[i], varios)}: ${plata(v)}" + if (x.tope > 0 && v > x.tope) " · " + stringResource(R.string.tm_pasa, plata(v - x.tope)) else "") }
                    Fin(promDe(x), x.tope) } }
                HorizontalDivider(Modifier.width(anchoMes * d.n + 130.dp).padding(vertical = 4.dp), color = cs.outlineVariant)
                val todos = d.conTope.size == d.filas.size
                Row { d.porMes.forEachIndexed { i, v -> Casilla(v, if (todos) d.topeMes else 0.0, "${stringResource(R.string.cu_total)}, ${mesCorto(d.ms[i], varios)}: ${plata(v)}") }
                    Fin(promTot, if (todos) d.topeMes else 0.0) }
            }
        }
        if (siempre.isNotEmpty()) Row(Modifier.padding(top = 10.dp).fillMaxWidth().background(cs.tertiaryContainer.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Info, null, Modifier.size(18.dp), tint = cs.primary)
            Text(stringResource(R.string.tmm_siempre, siempre.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
        }
    }
    if (ajustar) AjustarGastosDialogo(libro, plata, vm) { ajustar = false }
}
