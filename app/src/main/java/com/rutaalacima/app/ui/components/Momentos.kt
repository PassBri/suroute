package com.rutaalacima.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Momentos de la ruta (igual que 86-momentos.js en la web y Momentos.swift en iPhone): la moneda dorada que cae al bolsillo
 * al apartar en «Págate primero» y el sello de lacre que se estampa al completar el día. La bandera en la cumbre al cumplir
 * una meta es CelebracionCumbre. Duran menos de dos segundos, no se tocan y con las animaciones apagadas solo aparecen.
 */
object Momentos {
    sealed interface M { val t: Long }
    data class Moneda(val monto: String, override val t: Long = System.currentTimeMillis()) : M
    data class Sello(override val t: Long = System.currentTimeMillis()) : M
    val actual = MutableStateFlow<M?>(null)
    fun moneda(monto: String) { actual.value = Moneda(monto) }
    fun sello() { actual.value = Sello() }
}

@Composable
fun CapaMomentos() {
    val m by Momentos.actual.collectAsState()
    val x = m ?: return
    // Un momento viejo (por ejemplo, el día se completó desde el widget con la app cerrada) no se muestra al volver
    if (System.currentTimeMillis() - x.t > 4000) { LaunchedEffect(x) { Momentos.actual.value = null }; return }
    val ctx = LocalContext.current
    val quieto = remember { runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false) }
    val fin = { if (Momentos.actual.value == x) Momentos.actual.value = null }
    when (x) {
        is Momentos.Moneda -> MonedaAlBolsillo(x, quieto, fin)
        is Momentos.Sello -> SelloDeLacre(x, quieto, fin)
    }
}

@Composable
private fun Fondo(alfa: Float, contenido: @Composable () -> Unit) {
    val hoja = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = alfa }
        .background(Brush.radialGradient(0f to hoja.copy(alpha = .97f), .45f to hoja.copy(alpha = .8f), 1f to hoja.copy(alpha = 0f))),
        contentAlignment = Alignment.Center) { contenido() }
}

@Composable
private fun MonedaAlBolsillo(x: Momentos.Moneda, quieto: Boolean, fin: () -> Unit) {
    val haptico = LocalHapticFeedback.current
    val entrada = remember(x) { Animatable(0f) }
    val vuelo = remember(x) { Animatable(if (quieto) 1f else 0f) }
    val texto = remember(x) { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(x) {
        haptico.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        coroutineScope {
            listOf(async { entrada.animateTo(1f, tween(260)) },
                async { if (!quieto) { vuelo.animateTo(1f, tween(1050, easing = FastOutSlowInEasing)) }; haptico.performHapticFeedback(HapticFeedbackType.LongPress) },
                async { delay(if (quieto) 0 else 1000); texto.animateTo(1f, tween(380)) }).awaitAll()
        }
        delay(900); entrada.animateTo(0f, tween(360)); fin()
    }
    val oro = Color(0xFFC9973B); val oroClaro = Color(0xFFF8E3A0)
    Fondo(entrada.value) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Canvas(Modifier.size(220.dp, 200.dp)) {
                val w = size.width; val h = size.height
                // El bolsillo (abajo, al centro)
                val bw = w * 0.5f; val bx = (w - bw) / 2; val by = h * 0.5f; val bh = h * 0.48f
                val bolsillo = Path().apply { moveTo(bx, by); lineTo(bx + bw, by); lineTo(bx + bw, by + bh * 0.45f)
                    quadraticTo(bx + bw, by + bh, bx + bw / 2, by + bh); quadraticTo(bx, by + bh, bx, by + bh * 0.45f); close() }
                drawPath(bolsillo, oro.copy(alpha = .22f)); drawPath(bolsillo, oro, style = Stroke(width = 5f))
                drawLine(oro.copy(red = .55f, green = .42f, blue = .2f), Offset(bx, by), Offset(bx + bw, by), strokeWidth = 10f, cap = StrokeCap.Round)
                // La moneda: sube desde abajo, pasa por encima y cae en la boca del bolsillo
                val p = vuelo.value
                if (p < 0.99f) {
                    val inicio = Offset(w * 0.85f, h * 0.95f); val arriba = Offset(w * 0.5f, -h * 0.25f); val boca = Offset(w * 0.5f, by + 14f)
                    val u = 1 - p
                    val c = Offset(u * u * inicio.x + 2 * u * p * arriba.x + p * p * boca.x, u * u * inicio.y + 2 * u * p * arriba.y + p * p * boca.y)
                    val r = w * 0.085f * (if (p > 0.85f) 1f - (p - 0.85f) * 3f else 1f)
                    drawCircle(Brush.radialGradient(listOf(oroClaro, oro), center = c - Offset(r * .3f, r * .3f), radius = r * 1.3f), r, c)
                    drawCircle(Color.White.copy(alpha = .4f), r * .82f, c, style = Stroke(width = 3f))
                    drawContext.canvas.nativeCanvas.drawText("$", c.x, c.y + r * .36f, android.graphics.Paint().apply {
                        color = android.graphics.Color.rgb(58, 42, 8); textAlign = android.graphics.Paint.Align.CENTER; textSize = r * 1.05f; isFakeBoldText = true; isAntiAlias = true })
                }
            }
            Column(Modifier.graphicsLayer { alpha = texto.value; translationY = (1 - texto.value) * 16f }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.mo_moneda_t), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                if (x.monto.isNotEmpty()) Text(stringResource(R.string.mo_moneda_s, x.monto), style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SelloDeLacre(x: Momentos.Sello, quieto: Boolean, fin: () -> Unit) {
    val haptico = LocalHapticFeedback.current
    val entrada = remember(x) { Animatable(0f) }
    val golpe = remember(x) { Animatable(if (quieto) 1f else 0f) }
    val mancha = remember(x) { Animatable(0f) }
    val texto = remember(x) { Animatable(if (quieto) 1f else 0f) }
    LaunchedEffect(x) {
        coroutineScope {
            listOf(async { entrada.animateTo(1f, tween(240)) },
                async { if (!quieto) golpe.animateTo(1f, tween(480, easing = FastOutSlowInEasing)); haptico.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!quieto) mancha.animateTo(1f, tween(500)) },
                async { delay(if (quieto) 0 else 560); texto.animateTo(1f, tween(380)) }).awaitAll()
        }
        delay(900); entrada.animateTo(0f, tween(360)); fin()
    }
    val lacre = Color(0xFF7A2A1C)
    Fondo(entrada.value) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
                if (mancha.value in 0.01f..0.99f) Canvas(Modifier.size(170.dp)) {
                    drawCircle(lacre.copy(alpha = .28f * (1 - mancha.value)), radius = size.minDimension * (.3f + .25f * mancha.value))
                }
                // El sello baja grande e inclinado y se estampa
                val g = golpe.value
                val escala = if (g < 0.75f) 1.9f - 0.94f * (g / 0.75f) else 0.96f + 0.04f * ((g - 0.75f) / 0.25f)
                Image(painterResource(R.drawable.logo_sello), null, Modifier.size(140.dp).graphicsLayer {
                    scaleX = escala; scaleY = escala; rotationZ = -14f * (1 - g).coerceIn(0f, 1f); alpha = (g * 2.5f).coerceIn(0f, 1f) })
            }
            Column(Modifier.graphicsLayer { alpha = texto.value; translationY = (1 - texto.value) * 16f }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.mo_sello_t), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                Text(stringResource(R.string.mo_sello_s), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}
