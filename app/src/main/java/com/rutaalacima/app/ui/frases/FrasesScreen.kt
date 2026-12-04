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
import androidx.compose.material3.FilterChip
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
import com.rutaalacima.app.ui.components.MapaOrientacion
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

/** Los puntos de control del mes: un recorrido que sube en zigzag de la salida (abajo) a la meta. */
private fun puntos(n: Int): List<Offset> = (0 until n).map { i ->
    val t = if (n == 1) 0f else i / (n - 1f); val fila = i / 6; val col = i % 6; val ida = fila % 2 == 0
    Offset(150f + (if (ida) col else 5 - col) * 180f + 22f * sin(i * 1.7f), 730f - fila * 118f - 14f * cos(i * 1.3f) - t * 6f)
}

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!fin, { fin = false }, { Text(stringResource(R.string.fr_camino)) })
                    FilterChip(fin, { fin = true }, { Text(stringResource(R.string.fr_fin)) })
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
            }
            item {
                // El mapa del mes: curvas de nivel y el recorrido (salida, un control por día y meta)
                val pts = remember(dias) { puntos(dias) }
                Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))) {
                    MapaOrientacion(Modifier.fillMaxSize(), conRuta = false)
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
                                for (k in 0 until dias - 1) {
                                    val a = pts[k]; val b = pts[k + 1]; val l = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
                                    val u = Offset((b.x - a.x) / l, (b.y - a.y) / l)
                                    drawLine(mag.copy(alpha = .85f), a + u * 46f, b - u * 46f, 5f)
                                }
                                val pinta = android.graphics.Paint().apply {
                                    color = android.graphics.Color.argb(255, (mag.red * 255).toInt(), (mag.green * 255).toInt(), (mag.blue * 255).toInt())
                                    textSize = 44f; isFakeBoldText = true; isAntiAlias = true
                                }
                                for (k in 0 until dias) {
                                    val d = mes.atDay(k + 1); val p = pts[k]; val leida = FrasesDelDia.indice(d) in abiertas
                                    val futuro = d.isAfter(hoy); val esHoy = d == hoy
                                    val trazo = Stroke(if (esHoy) 10f else 6f, pathEffect = if (futuro) PathEffect.dashPathEffect(floatArrayOf(10f, 9f)) else null)
                                    val c = if (futuro) mag.copy(alpha = .5f) else mag
                                    val fondo = if (oscuro) Color(0x9914191C) else Color(0x99FBF8EF)
                                    when (k) {
                                        0 -> { val tri = Path().apply { moveTo(p.x, p.y - 44); lineTo(p.x + 38, p.y + 22); lineTo(p.x - 38, p.y + 22); close() }
                                            drawPath(tri, if (leida) c else fondo); drawPath(tri, c, style = trazo) }
                                        dias - 1 -> { drawCircle(if (leida) c else fondo, 30f, p); drawCircle(c, 30f, p, style = trazo); drawCircle(c, 42f, p, style = trazo) }
                                        else -> { drawCircle(if (leida) c else fondo, 36f, p); drawCircle(c, 36f, p, style = trazo) }
                                    }
                                    pinta.alpha = if (futuro) 128 else 255
                                    drawContext.canvas.nativeCanvas.drawText("${k + 1}", p.x + 40f, p.y - 34f, pinta)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text(stringResource(if (fin) R.string.fr_ayuda_fin else R.string.fr_ayuda_camino), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
    Canvas(Modifier.size(width = 168.dp, height = 108.dp)) {
        val w = size.width; val h = size.height; val rr = 10.dp.toPx()
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFF7EFDD), Color(0xFFEADBBC))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(rr))
        drawPath(Path().apply { moveTo(0f, h * .36f); lineTo(w / 2, h * .78f); lineTo(w, h * .36f); lineTo(w, h); lineTo(0f, h); close() }, Color(0xFFE6D4B0))
        // La solapa: de triángulo hacia abajo (cerrado) a triángulo hacia arriba (abierto)
        val pico = h * .64f * (1 - 2 * p)
        drawPath(Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2, pico); close() }, if (p < .5f) Color(0xFFE2CFA8) else Color(0xFFD9C397))
        if (p < .5f) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFA3412B), Color(0xFF6B2A1A)), center = Offset(w / 2 - 4, pico * .58f - 4), radius = 18.dp.toPx()),
                15.dp.toPx() * (1 - p * 2), Offset(w / 2, pico * .58f))
        }
    }
}

/** La moneda dorada con el signo de pesos; gira sobre sí misma al lanzarla (p: 0 → 1). */
@Composable
private fun Moneda(p: Float) {
    Box(Modifier.size(104.dp).graphicsLayer { rotationY = p * 1080f; translationY = -46.dp.toPx() * (4 * p * (1 - p)); cameraDistance = 12 * density }
        .clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFF0D9A6), Color(0xFFC9973B), Color(0xFF8F6A27)), center = Offset(110f, 90f), radius = 260f)),
        contentAlignment = Alignment.Center) {
        Text("$", fontSize = 46.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A3F12))
    }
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
        Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFFF0D9A6), Color(0xFFC9973B), Color(0xFF8F6A27)))), contentAlignment = Alignment.Center) {
            Text("$", fontWeight = FontWeight.Bold, color = Color(0xFF5A3F12))
        }
        Text(stringResource(R.string.fr_fin_hoy), style = MaterialTheme.typography.bodySmall)
    }
    if (hoja) HojaFrase(true, hoy, f, leida, onAbrir = { vm.abrir(true, hoy) }) { hoja = false }
}
