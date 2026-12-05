package com.rutaalacima.app.ui.frases

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.FraseLibro
import com.rutaalacima.app.domain.model.FrasesDelDia
import com.rutaalacima.app.ui.components.rutaViewModel
import com.rutaalacima.app.ui.theme.EstiloCita
import com.rutaalacima.app.ui.theme.fondoPapel
import com.rutaalacima.app.util.formatoFecha
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Mis frases: una bitácora con estilo de mapa de orientación (igual que la web y el iPhone).
 * Dos colecciones de 365: «Del camino» (los libros; se abre el sobre) y «Financieras» (la serie Ascenso financiero,
 * assets/frases-fin; se lanza la moneda). Sin candados: cualquier día hasta hoy se puede abrir.
 * Abiertas: las del camino en FrasesRepository (como siempre); las financieras en la respuesta «frasefin#<año>».
 */
class FrasesViewModel(private val c: AppContainer) : ViewModel() {
    var camino by mutableStateOf<List<FraseLibro>>(emptyList()); private set
    var fin by mutableStateOf<List<FraseLibro>>(emptyList()); private set
    val desbloqueadas: StateFlow<Set<Int>> = c.frases.desbloqueadas
    val respuestas: StateFlow<Map<String, String>> = c.respuestas.observar("frases").stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    var version by mutableStateOf(0); private set
    init {
        viewModelScope.launch { camino = c.frases.todas() }
        viewModelScope.launch {
            fin = withContext(Dispatchers.IO) {
                val idioma = Locale.getDefault().language.let { if (it in setOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
                runCatching { c.contexto.assets.open("frases-fin/$idioma.json").bufferedReader().use { it.readText() } }
                    .mapCatching { Json { ignoreUnknownKeys = true }.decodeFromString(ListSerializer(FraseLibro.serializer()), it) }.getOrDefault(emptyList())
            }
        }
    }
    fun abiertasCamino(anio: Int): Set<Int> = if (anio == LocalDate.now().year) desbloqueadas.value else c.frases.abiertasDe(anio)
    fun abiertasFin(anio: Int, r: Map<String, String>): Set<Int> = r["frasefin#$anio"].orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..364 }.toSet()
    fun abrir(fin: Boolean, f: LocalDate) {
        if (fin) viewModelScope.launch {
            val s = abiertasFin(f.year, respuestas.value) + FrasesDelDia.indice(f)
            c.respuestas.guardar("frases", "frasefin#${f.year}", s.sorted().joinToString(","))
        } else { c.frases.desbloquear(f); version++ }
    }
}

private val MAGENTA = Color(0xFFB5307E)
private val MAGENTA_OSC = Color(0xFFE07AB8)
private val VERDE = Color(0xFF1D4535)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrasesScreen(onBack: () -> Unit, onAlto: () -> Unit = {}, financieras: Boolean = false) {
    val vm = rutaViewModel { FrasesViewModel(it) }
    val abiertasHoy by vm.desbloqueadas.collectAsStateWithLifecycle()
    val r by vm.respuestas.collectAsStateWithLifecycle()
    var fin by rememberSaveable { mutableStateOf(financieras) }
    var mesTxt by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var abierto by remember { mutableStateOf<LocalDate?>(null) }
    val mes = YearMonth.parse(mesTxt); val hoy = LocalDate.now()
    val abiertas = remember(fin, mesTxt, abiertasHoy, r, vm.version) { if (fin) vm.abiertasFin(mes.year, r) else vm.abiertasCamino(mes.year) }
    val abiertasAnio = abiertas   // las abiertas son de todo el año del mes que se ve
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val lista = if (fin) vm.fin else vm.camino
    val dias = mes.lengthOfMonth()
    val leidas = (1..dias).map { mes.atDay(it) }.filter { FrasesDelDia.indice(it) in abiertas }
    val oscuro = MaterialTheme.colorScheme.background.luminance() < .5f
    val mag = if (oscuro) MAGENTA_OSC else MAGENTA
    Scaffold(
        modifier = Modifier.fondoPapel(), containerColor = Color.Transparent,
        topBar = {
            TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.mis_frases)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.volver)) } })
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { com.rutaalacima.app.ui.alto.AltoInvitacion(onAbrir = onAlto) }
            item {
                // Selector de colección: botón segmentado de Material 3
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(!fin, { fin = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.fr_camino)) }
                    SegmentedButton(fin, { fin = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.fr_fin)) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { mesTxt = mes.minusMonths(1).toString() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.fr_mes_ant)) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mes.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy")).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(if (fin) R.string.fr_bit_fin else R.string.fr_bit_camino, leidas.size, dias), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { mesTxt = mes.plusMonths(1).toString() }, enabled = mes < YearMonth.now()) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.fr_mes_sig))
                    }
                }
                // Avance del mes: indicador lineal de Material 3
                LinearProgressIndicator({ leidas.size / dias.toFloat() }, Modifier.fillMaxWidth().padding(top = 4.dp), color = mag, trackColor = MaterialTheme.colorScheme.outlineVariant, drawStopIndicator = {})
            }
            item {
                // El mapa del mes: curvas de nivel y el recorrido (salida, un control por día y meta)
                // Cada mes, una montaña del mundo (assets/mapas-mundo, la misma de la web y el iPhone)
                val mapa = remember(mes.monthValue) { MapasMundo.de(ctx, mes.monthValue - 1) }
                val rec = remember(dias, mes.monthValue) { mapa?.let { MapasMundo.recorrido(it, mes.monthValue - 1, dias) } }
                val pts = rec?.pts ?: emptyList()
                Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))) {
                    MapaMundoFondo(mes.monthValue - 1, Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize().pointerInput(mesTxt, fin) {
                        detectTapGestures { p ->
                            val e = max(size.width / 1200f, size.height / 800f); val ox = (size.width - 1200f * e) / 2; val oy = (size.height - 800f * e) / 2
                            val q = Offset((p.x - ox) / e, (p.y - oy) / e)
                            pts.indices.minByOrNull { hypot(pts[it].x - q.x, pts[it].y - q.y) }?.let { k ->
                                val d = mes.atDay(k + 1)
                                if (hypot(pts[k].x - q.x, pts[k].y - q.y) < 70f && !d.isAfter(hoy)) abierto = d
                            }
                        }
                    }) {
                        val e = max(size.width / 1200f, size.height / 800f)
                        translate((size.width - 1200f * e) / 2, (size.height - 800f * e) / 2) {
                            scale(e, e, pivot = Offset.Zero) {
                                if (pts.size < dias) return@scale
                                for (k in 0 until dias - 1) {
                                    val a = pts[k]; val b = pts[k + 1]; val l = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
                                    val u = Offset((b.x - a.x) / l, (b.y - a.y) / l)
                                    if (l > 80f) drawLine(mag.copy(alpha = .85f), a + u * 40f, b - u * 40f, 5f)
                                }
                                val pinta = android.graphics.Paint().apply {
                                    color = android.graphics.Color.argb(255, (mag.red * 255).toInt(), (mag.green * 255).toInt(), (mag.blue * 255).toInt())
                                    textSize = 36f; isFakeBoldText = true; isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER
                                }
                                for (k in 0 until dias) {
                                    val d = mes.atDay(k + 1); val p = pts[k]; val leida = FrasesDelDia.indice(d) in abiertas
                                    val futuro = d.isAfter(hoy); val esHoy = d == hoy
                                    val trazo = Stroke(if (esHoy) 10f else 6f, pathEffect = if (futuro) PathEffect.dashPathEffect(floatArrayOf(10f, 9f)) else null)
                                    val c = if (futuro) mag.copy(alpha = .5f) else mag
                                    val fondo = if (oscuro) Color(0x9914191C) else Color(0x99FBF8EF)
                                    when (k) {
                                        0 -> { val tri = Path().apply { moveTo(p.x, p.y - 40); lineTo(p.x + 35, p.y + 20); lineTo(p.x - 35, p.y + 20); close() }
                                            drawPath(tri, if (leida) c else fondo); drawPath(tri, c, style = trazo) }
                                        dias - 1 -> { drawCircle(if (leida) c else fondo, 26f, p); drawCircle(c, 26f, p, style = trazo); drawCircle(c, 38f, p, style = trazo) }
                                        else -> { drawCircle(if (leida) c else fondo, 32f, p); drawCircle(c, 32f, p, style = trazo) }
                                    }
                                    pinta.alpha = if (futuro) 128 else 255
                                    val et = rec?.etq?.getOrNull(k) ?: Offset(p.x, p.y - 46f)
                                    drawContext.canvas.nativeCanvas.drawText("${k + 1}", et.x, et.y, pinta)
                                }
                            }
                        }
                    }
                }
            }
            item {
                // La montaña del mes
                MapasMundo.de(ctx, mes.monthValue - 1)?.let { m ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Explore, null, Modifier.size(18.dp), tint = mag)
                        Text(stringResource(R.string.fr_lugar, nombreMontana(ctx, m.c), java.text.NumberFormat.getIntegerInstance().format(m.alt)),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(stringResource(if (fin) R.string.fr_ayuda_fin else R.string.fr_ayuda_camino), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (leidas.isNotEmpty()) item { Text(stringResource(R.string.fr_leidas_t), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(leidas.reversed(), key = { "$fin$it" }) { d ->
                val f = lista.getOrNull(FrasesDelDia.indice(d)) ?: return@items
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (fin) VERDE else MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text("${d.dayOfMonth}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(formatoFecha(d), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text("“${f.t}”", style = EstiloCita, color = MaterialTheme.colorScheme.onSurface)
                        Text("— ${f.libro}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // Las cumbres del año: cada mes es una montaña; con un toque se va a ese mes
            item { Text(stringResource(R.string.fr_cumbres_t, mes.year), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            val hasta = if (mes.year == hoy.year) hoy.monthValue else 12
            items((hasta downTo 1).toList(), key = { "cumbre-$it" }) { m ->
                val ym = YearMonth.of(mes.year, m); val ab = abiertasAnio; val total = ym.lengthOfMonth()
                val n = (1..total).count { FrasesDelDia.indice(ym.atDay(it)) in ab }
                val mm = MapasMundo.de(ctx, m - 1)
                ListItem(
                    headlineContent = { Text(ym.atDay(1).format(DateTimeFormatter.ofPattern("LLLL")).replaceFirstChar { it.uppercase() } + (mm?.let { " · " + nombreMontana(ctx, it.c).substringBefore(" · ") } ?: "")) },
                    supportingContent = { mm?.let { Text(nombreMontana(ctx, it.c).substringAfter(" · ", ""), maxLines = 1) } },
                    leadingContent = { Box(Modifier.size(40.dp).clip(CircleShape).background(if (n == total) mag else MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                        Icon(if (n == total) Icons.Filled.Flag else Icons.Filled.Landscape, null, tint = if (n == total) Color.White else mag) } },
                    trailingContent = { Text("$n/$total", style = MaterialTheme.typography.labelLarge) },
                    colors = ListItemDefaults.colors(containerColor = if (ym == mes) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { mesTxt = ym.toString() })
            }
        }
    }
    abierto?.let { d -> HojaFrase(fin, d, lista.getOrNull(FrasesDelDia.indice(d)), FrasesDelDia.indice(d) in abiertas, onAbrir = { vm.abrir(fin, d) }) { abierto = null } }
}

/** La hoja de un día: el sobre (del camino) o la moneda (financiera); al abrirlo, la frase. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaFrase(fin: Boolean, d: LocalDate, f: FraseLibro?, yaAbierta: Boolean, onAbrir: () -> Unit, onCerrar: () -> Unit) {
    var leida by remember(d, fin) { mutableStateOf(yaAbierta) }
    val anim = remember(d, fin) { Animatable(if (yaAbierta) 1f else 0f) }
    val alcance = rememberCoroutineScope(); val haptico = LocalHapticFeedback.current
    ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(if (fin) R.string.fr_frase_fin else R.string.fr_frase_dia), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatoFecha(d), style = MaterialTheme.typography.titleMedium)
            if (fin) Moneda(anim.value) else Sobre(anim.value)
            if (leida && f != null) {
                Text("“${f.t}”", style = EstiloCita, textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { alpha = anim.value })
                Text("— ${f.libro}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(if (fin) R.string.fr_moneda_txt else R.string.fr_sobre_txt), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Button(onClick = {
                    haptico.performHapticFeedback(HapticFeedbackType.LongPress); onAbrir(); leida = true
                    alcance.launch { anim.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
                }, colors = if (fin) ButtonDefaults.buttonColors(containerColor = VERDE) else ButtonDefaults.buttonColors()) {
                    Text(stringResource(if (fin) R.string.fr_lanzar else R.string.fr_abrir_sobre))
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** El sobre color papel con su lacre burdeos; la solapa se levanta al abrirlo (p: 0 cerrado → 1 abierto). */
@Composable
private fun Sobre(p: Float) {
    // El sobre marfil con el sello de lacre de SuRoute en la punta de la solapa (igual que la web y el iPhone); al abrirlo, el sello se parte y cae
    val sello = androidx.compose.ui.res.painterResource(R.drawable.logo_sello)
    Box(Modifier.size(width = 168.dp, height = 108.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val rr = 10.dp.toPx()
            drawRoundRect(Brush.radialGradient(listOf(Color(0xFFFBF5E8), Color(0xFFEFE2C5), Color(0xFFE6D5B2)), center = Offset(w * .3f, h * .2f), radius = w),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(rr))
            drawPath(Path().apply { moveTo(0f, h * .36f); lineTo(w / 2, h * .78f); lineTo(w, h * .36f); lineTo(w, h); lineTo(0f, h); close() },
                Brush.linearGradient(listOf(Color(0xFFE3D0A8), Color(0xFFF2E6CC)), start = Offset(0f, h), end = Offset(w, h * .4f)))
            // La solapa: de triángulo hacia abajo (cerrado) a triángulo hacia arriba (abierto), con su sombra
            val pico = h * .62f * (1 - 2 * p)
            val solapa = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2, pico); close() }
            translate(0f, 3.dp.toPx()) { drawPath(solapa, Color(0x33503812)) }
            drawPath(solapa, Brush.verticalGradient(listOf(Color(0xFFF4EAD3), if (p < .5f) Color(0xFFE5D3AC) else Color(0xFFD9C397)), endY = maxOf(1f, kotlin.math.abs(pico))))
        }
        if (p < 1f) androidx.compose.foundation.Image(sello, null, Modifier.align(Alignment.TopCenter).padding(top = 34.dp).size(56.dp)
            .graphicsLayer { alpha = 1f - minOf(1f, p * 1.6f); translationY = 14.dp.toPx() * p; rotationZ = -14f * p; scaleX = 1f - .3f * p; scaleY = 1f - .3f * p; shadowElevation = 6.dp.toPx(); shape = CircleShape; clip = false })
    }
}

/** La moneda de SuRoute (igual que la web y el iPhone): oro viejo con canto estriado, corona de puntos y la cordillera
 *  con su sendero hasta la cumbre, donde ondea la bandera burdeos. Gira sobre sí misma al lanzarla (p: 0 → 1). */
@Composable
private fun Moneda(p: Float) {
    Canvas(Modifier.size(125.dp).graphicsLayer { rotationY = p * 1080f; translationY = -46.dp.toPx() * (4 * p * (1 - p)); cameraDistance = 12 * density }) {
        dibujarMoneda()
    }
}

/** Dibuja la moneda en un espacio de 100 × 100 (como el SVG de la web), escalado al tamaño del lienzo. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.dibujarMoneda() {
    val k = size.minDimension / 100f
    fun o(x: Float, y: Float) = Offset(x * k, y * k)
    fun ruta(vararg xy: Float) = Path().apply { moveTo(xy[0] * k, xy[1] * k); var i = 2; while (i < xy.size) { lineTo(xy[i] * k, xy[i + 1] * k); i += 2 }; close() }
    val c = o(50f, 50f)
    // Sombra suave, como una moneda sobre la mesa
    drawCircle(Color(0x33000000), 48.5f * k, o(50f, 53f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF6E3B4), Color(0xFFD2A24A), Color(0xFF8F6A27)), center = o(36f, 30f), radius = 80f * k), 49f * k, c)
    // El canto estriado
    drawCircle(Color(0x8C7A5719), 46.4f * k, c, style = Stroke(3f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(.9f * k, 1.5f * k))))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFEBCB86), Color(0xFFC08F38), Color(0xFFA27629)), center = o(40f, 32f), radius = 75f * k), 42f * k, c)
    drawCircle(Color(0x8CFFF3D1), 42f * k, c, style = Stroke(.8f * k))
    drawCircle(Color(0x736E4E16), 42.8f * k, c, style = Stroke(.8f * k))
    // La corona de puntos
    drawCircle(Color(0x997A5719), 37.5f * k, c, style = Stroke(1.6f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0f, 4.2f * k))))
    // La cordillera en relieve, con nieve en la cumbre
    val monte = floatArrayOf(20f, 68f, 36f, 47f, 43f, 54f, 55f, 33f, 80f, 68f)
    drawPath(ruta(*monte.mapIndexed { i, v -> v + if (i % 2 == 0) .8f else 1.2f }.toFloatArray()), Color(0x596E4E16))
    drawPath(ruta(*monte), Brush.linearGradient(listOf(Color(0xFFF3DDA6), Color(0xFFB98632), Color(0xFF7A5719)), start = o(20f, 33f), end = o(80f, 68f)))
    drawPath(ruta(55f, 33f, 49.5f, 42.5f, 53f, 41f, 55f, 44f, 57.5f, 40.5f, 61f, 43f), Color(0xBFFFF3D1))
    // El sendero punteado que sube
    drawPath(Path().apply { moveTo(30f * k, 66f * k); quadraticTo(42f * k, 63f * k, 40f * k, 58f * k); quadraticTo(38f * k, 53f * k, 50f * k, 51f * k); quadraticTo(62f * k, 49f * k, 54f * k, 41f * k) },
        Color(0xCCFFF3D1), style = Stroke(1.3f * k, cap = androidx.compose.ui.graphics.StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.6f * k, 2.2f * k))))
    // La bandera burdeos en la cumbre
    drawLine(Color(0xFF5A3F12), o(55f, 33f), o(55f, 21.5f), 1.3f * k, androidx.compose.ui.graphics.StrokeCap.Round)
    drawPath(ruta(55.6f, 21.6f, 64.5f, 24.6f, 55.6f, 27.8f), Color(0xFF8A2E1D))
    drawLine(Color(0x806E4E16), o(20f, 68f), o(80f, 68f), .9f * k)
    // El signo de pesos, acuñado debajo
    val ps = 11f * k
    drawContext.canvas.nativeCanvas.drawText("$", 50f * k, 79.5f * k, android.graphics.Paint().apply {
        isAntiAlias = true; textSize = ps; color = 0xFF5A3F12.toInt(); textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
    })
}

/** En «Así va el mes» de Ascenso financiero: la frase financiera de hoy; si aún no la lee, la moneda para lanzarla. */
@Composable
fun FraseFinancieraHoy() {
    val vm = rutaViewModel { FrasesViewModel(it) }
    val r by vm.respuestas.collectAsStateWithLifecycle()
    val hoy = LocalDate.now(); val i = FrasesDelDia.indice(hoy)
    val leida = i in vm.abiertasFin(hoy.year, r); val f = vm.fin.getOrNull(i)
    var hoja by remember { mutableStateOf(false) }
    if (leida && f != null) Text(f.t, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif))
    else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        .pointerInput(Unit) { detectTapGestures { hoja = true } }.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(Modifier.size(41.dp)) { dibujarMoneda() }
        Text(stringResource(R.string.fr_fin_hoy), style = MaterialTheme.typography.bodySmall)
    }
    if (hoja) HojaFrase(true, hoy, f, leida, onAbrir = { vm.abrir(true, hoy) }) { hoja = false }
}

/** El nombre y el lugar de la montaña del mes, en el idioma de la app (mm_<clave>). */
internal fun nombreMontana(ctx: android.content.Context, c: String): String =
    ctx.resources.getIdentifier("mm_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }
