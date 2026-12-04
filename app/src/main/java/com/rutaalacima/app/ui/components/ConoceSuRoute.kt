package com.rutaalacima.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R

/** La presentación de SuRoute en la web (la misma portada para quien llega por primera vez). */
const val URL_CONOCE = "https://suroute.com/conoce.html"

/**
 * «¿Primera vez en SuRoute?»: una senda que se traza hasta la cumbre (el símbolo) y lleva a «Conoce SuRoute»
 * en la web. Igual que la tarjeta del acceso de SuRoute Web y la del iPhone. Respeta «Quitar animaciones».
 */
@Composable
fun ConoceSuRouteCard(modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sinMovimiento = remember {
        runCatching { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
    val trazo = remember { Animatable(if (sinMovimiento) 1f else 0f) }
    LaunchedEffect(Unit) { if (!sinMovimiento) trazo.animateTo(1f, tween(1600, delayMillis = 400, easing = CubicBezierEasing(.2f, 0f, 0f, 1f))) }
    val burdeos = MaterialTheme.colorScheme.primary
    val base = MaterialTheme.colorScheme.onSurface.copy(alpha = .18f)
    val oro = MaterialTheme.colorScheme.secondary
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, oro.copy(alpha = .4f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = oro.copy(alpha = .12f), modifier = Modifier.size(width = 84.dp, height = 52.dp).clip(RoundedCornerShape(14.dp))) {
                    Canvas(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
                        // La misma senda de la web, en un lienzo de 132×80
                        val sx = size.width / 132f; val sy = size.height / 80f
                        fun p(x: Float, y: Float) = Offset(x * sx, (y + 8f) * sy)
                        val puntos = listOf(p(4f, 66f), p(26f, 50f), p(40f, 57f), p(64f, 30f), p(78f, 41f), p(104f, 18f))
                        val cresta = Path().apply { moveTo(puntos[0].x, puntos[0].y); puntos.drop(1).forEach { lineTo(it.x, it.y) }; val f = p(128f, 66f); lineTo(f.x, f.y) }
                        val senda = Path().apply { moveTo(puntos[0].x, puntos[0].y); puntos.drop(1).forEach { lineTo(it.x, it.y) } }
                        drawPath(cresta, base, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        val m = PathMeasure().apply { setPath(senda, false) }
                        val parcial = Path(); m.getSegment(0f, m.length * trazo.value, parcial, true)
                        drawPath(parcial, burdeos, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        if (trazo.value > .98f) {
                            // El símbolo en la cumbre: el círculo abierto al sur y su punto
                            val c = p(104f, 4.6f); val r = 7.4f * sx
                            drawArc(burdeos, startAngle = 117f, sweepAngle = 306f, useCenter = false, topLeft = Offset(c.x - r, c.y - r),
                                size = androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                            drawCircle(burdeos, 1.6f * sx, p(104f, 11.6f))
                        }
                    }
                }
                androidx.compose.foundation.layout.Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.conoce_primera), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.marca_frase) + " " + stringResource(R.string.conoce_txt),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FilledTonalButton(onClick = { runCatching { uri.openUri(URL_CONOCE) } }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.conoce_boton))
                androidx.compose.foundation.layout.Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
            }
        }
    }
}
