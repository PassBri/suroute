package com.rutaalacima.app.ui.habito66

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Habito66
import com.rutaalacima.app.ui.components.RutaCard

private fun str(ctx: android.content.Context, n: String) = ctx.resources.getIdentifier(n, "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else n }

@Composable
fun colorEtapa(e: Int): Color = when (e) {
    1 -> Color(0xFFB07A1A); 2 -> MaterialTheme.colorScheme.primary; 3 -> Color(0xFF3F7A4A); else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** La barra del camino con las marcas de las etapas (día 21 y 44). */
@Composable
fun Barra66(c: Habito66.Camino, color: Color, modifier: Modifier = Modifier) {
    val fondo = MaterialTheme.colorScheme.surfaceVariant; val marca = MaterialTheme.colorScheme.outline
    val desc = stringResource(R.string.h66_de, minOf(c.n, Habito66.DIAS))
    Canvas(modifier.height(10.dp).semantics { contentDescription = desc }) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(fondo, cornerRadius = r)
        if (c.pct > 0) drawRoundRect(color, size = Size(size.width * c.pct, size.height), cornerRadius = r)
        listOf(21, 44).forEach { d ->
            val x = size.width * d / Habito66.DIAS
            drawLine(if (c.n >= d) Color.White.copy(alpha = .85f) else marca, Offset(x, 1f), Offset(x, size.height - 1f), strokeWidth = 2.dp.toPx())
        }
    }
}

@Composable
private fun NotaLally() {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f)).padding(12.dp)) {
        Text(stringResource(R.string.h66_porque), style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.h66_lally), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        Text(stringResource(R.string.h66_ref), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Vida saludable: el camino de 66 días de cada hábito. */
@Composable
fun Camino66Card(caminos: Map<String, Habito66.Camino>, orden: List<String>) {
    val ctx = LocalContext.current
    RutaCard {
        Text(stringResource(R.string.h66_t), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.h66_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        orden.forEach { k ->
            val c = caminos[k] ?: Habito66.camino(emptyList())
            Column(Modifier.padding(top = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(str(ctx, "bi_pil_$k"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.h66_de, minOf(c.n, Habito66.DIAS)), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text(str(ctx, "h66_e${c.etapa}"), style = MaterialTheme.typography.labelMedium, color = colorEtapa(c.etapa))
                }
                Barra66(c, Color(0xFF3F7A4A), Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
        // Las cuatro etapas
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Habito66.ETAPAS.forEachIndexed { i, d ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Column(Modifier.width(96.dp)) {
                        Text(str(ctx, "h66_e$i"), style = MaterialTheme.typography.labelLarge, color = colorEtapa(i))
                        Text(if (i == 3) stringResource(R.string.h66_dia66) else stringResource(R.string.h66_rango, maxOf(d, 1), Habito66.ETAPAS[i + 1] - 1),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(str(ctx, "h66_e${i}_d"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
            }
        }
        NotaLally()
    }
}

/** El frasco dibujado: se llena de oro con los días cumplidos. */
@Composable
private fun FrascoDibujo(pct: Float, modifier: Modifier = Modifier) {
    val vidrio = MaterialTheme.colorScheme.outline; val tapa = MaterialTheme.colorScheme.onSurfaceVariant
    val oro = Color(0xFFD9A93F); val moneda = Color(0xFFB8862B)
    Canvas(modifier) {
        val w = size.width; val h = size.height; val sx = w / 100f; val sy = h / 124f
        drawRoundRect(tapa, Offset(30 * sx, 8 * sy), Size(40 * sx, 14 * sy), CornerRadius(4 * sx))
        val cuerpo = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(18 * sx, 26 * sy, 82 * sx, 118 * sy, CornerRadius(8 * sx))) }
        clipPath(cuerpo) {
            val alto = 92 * sy * pct.coerceIn(0f, 1f)
            drawRect(oro, Offset(0f, 118 * sy - alto), Size(w, alto))
            if (alto > 6 * sy) for (i in 0 until minOf(9, Math.ceil((alto / sy) / 12.0).toInt()))
                drawOval(moneda, Offset((30 + (i * 17) % 42 - 9) * sx, (116 - i * 10 - 3.4f) * sy), Size(18 * sx, 6.8f * sy))
        }
        drawPath(cuerpo, vidrio, style = Stroke(2.dp.toPx()))
        drawLine(Color.White.copy(alpha = .5f), Offset(26 * sx, 40 * sy), Offset(26 * sx, 100 * sy), strokeWidth = 3.dp.toPx())
    }
}

/** Metas financieras: el frasco, 66 días echando una moneda pequeña. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FrascoCard(fr: Habito66.Frasco, monto: Double, plata: (Double) -> String, onMonto: (Double) -> Unit, onEchar: () -> Unit) {
    val ctx = LocalContext.current
    val c = fr.camino
    var cambiar by remember { mutableStateOf(false) }
    RutaCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(contentAlignment = Alignment.BottomCenter) {
                FrascoDibujo(c.pct, Modifier.width(74.dp).height(92.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.fr_t), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (monto > 0 || c.n > 0) Text(str(ctx, "h66_e${c.etapa}"), style = MaterialTheme.typography.labelMedium, color = colorEtapa(c.etapa))
                }
                if (monto <= 0 && c.n == 0) {
                    Text(stringResource(R.string.fr_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                } else {
                    Text(stringResource(R.string.h66_de, minOf(c.n, Habito66.DIAS)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                    Text(if (c.n >= Habito66.DIAS) stringResource(R.string.fr_logrado, plata(fr.total))
                         else str(ctx, "h66_e${c.etapa}_d") + " " + stringResource(R.string.fr_faltan, c.falta),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (monto <= 0 && c.n == 0) {
            Text(stringResource(R.string.fr_cuanto), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Habito66.FRASCO_MONTOS.forEach { v -> FilterChip(false, { onMonto(v) }, { Text(plata(v)) }) }
            }
        } else {
            Barra66(c, Color(0xFFC9962E), Modifier.fillMaxWidth().padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                listOf(plata(fr.total) to R.string.fr_en, plata(monto) to R.string.fr_cada, plata(monto * (Habito66.DIAS - c.n).coerceAtLeast(0) + fr.total) to R.string.fr_al66).forEach { (v, et) ->
                    Column(Modifier.weight(1f)) {
                        Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(et), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fr.ultimos.forEach { (_, si) ->
                    Box(Modifier.size(12.dp).clip(CircleShape).background(if (si) Color(0xFFC9962E) else MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            if (fr.hoy) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Check, null, tint = Color(0xFF3F7A4A)); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.fr_hoy_ok), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF3F7A4A))
            } else if (monto > 0) Button(onClick = onEchar, modifier = Modifier.padding(top = 12.dp)) {
                Icon(Icons.Filled.Savings, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.fr_echar, plata(monto)))
            }
            TextButton(onClick = { cambiar = !cambiar }) { Text(stringResource(R.string.fr_cambiar)) }
            if (cambiar) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Habito66.FRASCO_MONTOS.forEach { v -> FilterChip(v == monto, { onMonto(v); cambiar = false }, { Text(plata(v)) }) }
            }
        }
        NotaLally()
    }
}
