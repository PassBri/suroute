package com.rutaalacima.app.ui.ruta

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Tvt
import com.rutaalacima.app.ui.finanzas.colorFase
import com.rutaalacima.app.ui.finanzas.nombreFase

/** Qué significa cada fase en cada nivel ("brujula", "ruta" o "dia"). */
@Composable
internal fun queTvt(nivel: String, i: Int): String = stringResource(queIds(nivel)[i.coerceIn(0, 6)])

/** El texto de una evidencia (su código en Tvt.Ev). */
@Composable
private fun textoEv(e: Tvt.Ev): String = textoEv(androidx.compose.ui.platform.LocalContext.current, e)

/** El mismo texto fuera de Compose (los informes PDF). */
internal fun textoEv(ctx: android.content.Context, e: Tvt.Ev): String {
    if (e.t.startsWith("qd")) return ctx.getString(queIds("dia")[(e.t.drop(2).toIntOrNull() ?: 1) - 1])
    val id = when (e.t) {
        "m1_ok" -> R.string.tvt_m1_ok; "m1_no" -> R.string.tvt_m1_no; "m2_ok" -> R.string.tvt_m2_ok; "m2_no" -> R.string.tvt_m2_no
        "m3_ok" -> R.string.tvt_m3_ok; "m3_med" -> R.string.tvt_m3_med; "m3_no" -> R.string.tvt_m3_no
        "m4_ok" -> R.string.tvt_m4_ok; "m4_no" -> R.string.tvt_m4_no; "m5_ok" -> R.string.tvt_m5_ok; "m5_no" -> R.string.tvt_m5_no
        "a_ok" -> R.string.tvt_a_ok; "a_no" -> R.string.tvt_a_no; "mt_ok" -> R.string.tvt_mt_ok; "mt_no" -> R.string.tvt_mt_no
        "y1_ok" -> R.string.tvt_y1_ok; "y1_no" -> R.string.tvt_y1_no; "y2" -> R.string.tvt_y2; "y3" -> R.string.tvt_y3; "y3_no" -> R.string.tvt_y3_no
        "y4_ok" -> R.string.tvt_y4_ok; "y4_no" -> R.string.tvt_y4_no; "y5_ok" -> R.string.tvt_y5_ok; "y5_no" -> R.string.tvt_y5_no
        "y6_ok" -> R.string.tvt_y6_ok; "y6_no" -> R.string.tvt_y6_no; "y7_ok" -> R.string.tvt_y7_ok; else -> R.string.tvt_y7_no
    }
    return if (e.t in setOf("m4_ok", "y2", "y3", "y3_no", "y4_ok", "y5_ok")) ctx.getString(id, e.n) else ctx.getString(id)
}

/** Los textos de qué significa cada fase en un nivel ("brujula", "ruta" o "dia"). */
internal fun queIds(nivel: String): List<Int> = when (nivel) {
    "brujula" -> listOf(R.string.tvt_qb1, R.string.tvt_qb2, R.string.tvt_qb3, R.string.tvt_qb4, R.string.tvt_qb5, R.string.tvt_qb6, R.string.tvt_qb7)
    "ruta" -> listOf(R.string.tvt_qr1, R.string.tvt_qr2, R.string.tvt_qr3, R.string.tvt_qr4, R.string.tvt_qr5, R.string.tvt_qr6, R.string.tvt_qr7)
    else -> listOf(R.string.tvt_qd1, R.string.tvt_qd2, R.string.tvt_qd3, R.string.tvt_qd4, R.string.tvt_qd5, R.string.tvt_qd6, R.string.tvt_qd7)
}

/** Las 7 fases en una línea: hechas, la de ahora (más larga) y el resto. */
@Composable
internal fun LineaTvt(e: Tvt.Estado, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        (0..6).forEach { i ->
            val c = colorFase(i)
            Box(Modifier.width(if (i == e.actual) 18.dp else 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp))
                .background(if (e.ev[i].ok || i == e.actual) c else Color.Transparent).border(1.dp, c, RoundedCornerShape(4.dp)))
        }
    }
}

/**
 * El panel de fase de un ámbito (igual que la web): la fase de ahora con su significado, las 7 fases con su evidencia,
 * confirmar la sugerida o elegir otra (también volver atrás), aprendizajes y mantenimiento, y el historial.
 * extra: obstáculos y próxima acción (la expedición del año; en las metas ya están en la meta).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PanelTvt(e: Tvt.Estado, nivel: String, titulo: String, extra: Boolean = false,
                      onPoner: (Int?) -> Unit, onTexto: (String, String) -> Unit) {
    var abierto by rememberSaveable(titulo) { mutableStateOf(false) }
    val color = colorFase(e.actual)
    val nombre = nombreFase(e.actual)
    Surface(shape = RoundedCornerShape(16.dp), color = color.copy(alpha = .07f), border = BorderStroke(1.dp, color.copy(alpha = .35f)),
        modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { abierto = !abierto }, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.tvt_fase_de, e.actual + 1, nombre), style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
                    Text(queTvt(nivel, e.actual), style = MaterialTheme.typography.bodySmall)
                    LineaTvt(e, Modifier.padding(top = 4.dp))
                }
                Icon(if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = color)
            }
            if (!abierto) return@Column
            (0..6).forEach { i ->
                val c = colorFase(i); val ok = e.ev[i].ok
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (i == e.actual) c.copy(alpha = .10f) else Color.Transparent).padding(6.dp)) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(if (ok) c else Color.Transparent).border(1.5.dp, c, CircleShape), contentAlignment = Alignment.Center) {
                        if (ok) Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.surface)
                        else Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = c, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(nombreFase(i), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(queTvt(nivel, i), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(textoEv(e.ev[i]), style = MaterialTheme.typography.bodySmall, color = if (ok) c else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(when {
                !e.confirmada -> stringResource(R.string.tvt_sugerida)
                e.sugerida == e.actual -> stringResource(R.string.tvt_confirmada)
                else -> stringResource(R.string.tvt_elegida, nombreFase(e.sugerida))
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.tvt_mi_fase), style = MaterialTheme.typography.labelLarge)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..6).forEach { i ->
                    FilterChip(selected = i == e.actual && e.confirmada, onClick = { onPoner(i) }, label = { Text("${i + 1}. ${nombreFase(i)}") })
                }
            }
            if (!e.confirmada) FilledTonalButton(onClick = { onPoner(e.sugerida) }) { Text(stringResource(R.string.tvt_confirmar, nombreFase(e.sugerida))) }
            else if (e.sugerida != e.actual) TextButton(onClick = { onPoner(null) }) { Text(stringResource(R.string.tvt_usar_sug)) }
            if (extra) {
                CampoTvt(stringResource(R.string.tvt_obst), stringResource(R.string.tvt_obst_ph), e.d.o, 600) { onTexto("o", it) }
                CampoTvt(stringResource(R.string.tvt_prox), stringResource(R.string.tvt_prox_ph), e.d.x, 200, unaLinea = true) { onTexto("x", it) }
            }
            CampoTvt(stringResource(R.string.tvt_apr), stringResource(R.string.tvt_apr_ph), e.d.a, 800) { onTexto("a", it) }
            CampoTvt(stringResource(R.string.tvt_mant), stringResource(R.string.tvt_mant_ph), e.d.mt, 800) { onTexto("mt", it) }
            if (e.d.h.isNotEmpty()) {
                val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM")
                val camino = e.d.h.map { "${nombreFase(it.f)} (${runCatching { java.time.LocalDate.parse(it.d).format(fmt) }.getOrDefault(it.d)})" }.joinToString(" → ")
                Text(stringResource(R.string.tvt_recorrido, camino), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Un texto del panel que se guarda al salir del campo (sin saltos del cursor). */
@Composable
private fun CampoTvt(etiqueta: String, ayuda: String, valor: String, max: Int, unaLinea: Boolean = false, onGuardar: (String) -> Unit) {
    var t by remember(valor) { mutableStateOf(valor) }
    OutlinedTextField(t, { t = it.take(max) }, Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused && t.trim() != valor) onGuardar(t.trim()) },
        label = { Text(etiqueta) }, placeholder = { Text(ayuda) }, singleLine = unaLinea, minLines = if (unaLinea) 1 else 2)
}

/** Mi día: la jornada del senderista en tres momentos (Apertura, Ejecución y Cierre) con sus 7 fases. */
@Composable
internal fun JornadaTvt(e: Tvt.Estado) {
    val momentos = listOf(R.string.tvt_apertura, R.string.tvt_ejecucion, R.string.tvt_cierre)
    val ahora = Tvt.momento(e.actual)
    val desc = stringResource(R.string.tvt_jornada) + ": " + stringResource(R.string.tvt_fase_de, e.actual + 1, nombreFase(e.actual))
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = desc }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tvt.MOMENTOS.forEachIndexed { k, fs ->
                val c = colorFase(if (k == ahora) e.actual else fs.first())
                Surface(shape = RoundedCornerShape(12.dp), color = if (k == ahora) c.copy(alpha = .12f) else Color.Transparent,
                    border = BorderStroke(1.dp, if (k == ahora) c else MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(momentos[k]), style = MaterialTheme.typography.labelMedium, fontWeight = if (k == ahora) FontWeight.Bold else FontWeight.Normal)
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            fs.forEach { i -> val ci = colorFase(i)
                                Box(Modifier.width(if (i == e.actual) 16.dp else 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (e.ev[i].ok || i == e.actual) ci else Color.Transparent).border(1.dp, ci, RoundedCornerShape(4.dp))) }
                        }
                    }
                }
            }
        }
        Text(nombreFase(e.actual) + ": " + queTvt("dia", e.actual), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
