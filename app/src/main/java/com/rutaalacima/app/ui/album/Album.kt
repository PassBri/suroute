package com.rutaalacima.app.ui.album

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flip
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedCard
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.data.social.Post
import com.rutaalacima.app.ui.components.rutaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Álbum (igual que la web, web/js/67-album.js, y el iPhone): recuerdos privados por fecha y viaje, armar el álbum
 * del año o de un viaje (formato, diseño, portada, textos y qué entra, hasta foto por foto), la vista previa tipo
 * revista, el PDF a tamaño real y el pedido impreso. Las páginas las arma el mismo motor de la web
 * (assets/album/album.js) dentro de un WebView, así el álbum es idéntico en todas partes.
 * Datos: respuestas del cuaderno "album" (alb#<id> y albcfg#<alcance>, en JSON); fotos en el depósito privado
 * "album" (<cuenta>/alb-…jpg) o, sin cuenta, en el teléfono ("local:alb-…jpg").
 */

/**
 * Una foto del álbum; fx y fy (0–100) son el punto que queda a la vista al recortarla (el encuadre). Su edición, igual
 * que la web: z, acercar (100–300 %); vo, volteada; fl, el filtro; br, ct, sa y ca, brillo, contraste, saturación y
 * calidez (−50 a 50). La foto original no cambia: el motor del álbum aplica la edición.
 */
data class FotoAlb(val r: String, val w: Int, val h: Int, val fx: Int? = null, val fy: Int? = null,
                   val z: Int = 100, val vo: Boolean = false, val fl: String = "", val br: Int = 0, val ct: Int = 0, val sa: Int = 0, val ca: Int = 0) {
    /** Los campos de la edición que no están en su valor de siempre (para el JSON del recuerdo y del motor). */
    fun edicion(o: kotlinx.serialization.json.JsonObjectBuilder) {
        fx?.let { o.put("fx", it) }; fy?.let { o.put("fy", it) }
        if (z > 100) o.put("z", z); if (vo) o.put("vo", true); if (fl.isNotEmpty()) o.put("fl", fl)
        listOf("br" to br, "ct" to ct, "sa" to sa, "ca" to ca).forEach { (k, v) -> if (v != 0) o.put(k, v) }
    }
    val editada get() = z > 100 || vo || fl.isNotEmpty() || br != 0 || ct != 0 || sa != 0 || ca != 0
    fun sinEdicion() = copy(fx = null, fy = null, z = 100, vo = false, fl = "", br = 0, ct = 0, sa = 0, ca = 0)
    companion object {
        fun de(it: JsonObject): FotoAlb? {
            fun i(k: String) = it[k]?.jsonPrimitive?.intOrNull
            return FotoAlb(it["r"]?.jsonPrimitive?.contentOrNull ?: return null, i("w") ?: 0, i("h") ?: 0, i("fx"), i("fy"),
                (i("z") ?: 100).coerceIn(100, 300), it["vo"]?.jsonPrimitive?.booleanOrNull == true, it["fl"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                (i("br") ?: 0).coerceIn(-50, 50), (i("ct") ?: 0).coerceIn(-50, 50), (i("sa") ?: 0).coerceIn(-50, 50), (i("ca") ?: 0).coerceIn(-50, 50))
        }
    }
}
/** Una página armada a mano: su diseño (UNA, VERTICAL, COMPLETA, MARCO, DOS, TRES, CUATRO, SEIS), sus fotos y su tamaño (60–100 %). */
data class PagAlb(val ly: String = "UNA", val f: List<String> = emptyList(), val t: Int = 100,
                  /** Fondo, estilo de las fotos, inclinadas, texto y adorno de la página (las mismas claves que la web: fo, es, in, tx, ad). */
                  val fo: String = "", val es: String = "", val inc: Boolean = false, val tx: String = "", val ad: String = "") {
    companion object {
        val CUPO = linkedMapOf("UNA" to 1, "VERTICAL" to 1, "COMPLETA" to 1, "MARCO" to 1, "DOS" to 2, "TRES" to 3, "CUATRO" to 4, "SEIS" to 6)
        val FONDOS = listOf("" to 0xFFF5EFE3, "blanco" to 0xFFFFFFFF, "crema" to 0xFFF6EEDC, "kraft" to 0xFFCDB38E, "salvia" to 0xFFDCE3D3,
            "cielo" to 0xFFDCE7EE, "rosa" to 0xFFF4E1DC, "noche" to 0xFF22201E, "lacre" to 0xFF7A2A1C)
        val ESTILOS = listOf("", "borde", "polaroid", "redonda", "sombra", "esquinas", "cinta")
        val ADORNOS = listOf("", "sello", "montana", "brujula", "ramita", "sol", "corazon")
        fun cupo(ly: String) = CUPO[ly] ?: 1
        /** El diseño que alcanza para [n] fotos. */
        fun paraN(n: Int) = when { n <= 1 -> "UNA"; n == 2 -> "DOS"; n == 3 -> "TRES"; n == 4 -> "CUATRO"; else -> "SEIS" }
        fun de(e: kotlinx.serialization.json.JsonElement?): List<PagAlb> = (e as? JsonArray)?.mapNotNull { x ->
            (x as? JsonObject)?.let { o -> fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull ?: ""
                PagAlb(o["ly"]?.jsonPrimitive?.contentOrNull ?: "UNA",
                (o["f"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(), o["t"]?.jsonPrimitive?.intOrNull ?: 100,
                s("fo"), s("es"), (o["in"]?.jsonPrimitive?.intOrNull ?: 0) != 0 || o["in"]?.jsonPrimitive?.contentOrNull == "true", s("tx"), s("ad")) }
        } ?: emptyList()
        fun json(l: List<PagAlb>) = buildJsonArray { l.forEach { p -> add(buildJsonObject { put("ly", p.ly); put("f", buildJsonArray { p.f.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }); if (p.t < 100) put("t", p.t)
            if (p.fo.isNotEmpty()) put("fo", p.fo); if (p.es.isNotEmpty()) put("es", p.es); if (p.inc) put("in", 1); if (p.tx.isNotEmpty()) put("tx", p.tx); if (p.ad.isNotEmpty()) put("ad", p.ad) }) } }
    }
}

data class Recuerdo(
    val id: String, val f: String, val h: String = "", val o: String = "", val t: String = "", val l: String = "",
    val v: String = "", val p: String = "", val n: String = "", val ly: String = "", val c: Long = 0, val fotos: List<FotoAlb> = emptyList(),
    /** Enlace a un video o una nota de voz: en el álbum impreso sale como código QR */
    val m: String = "",
    /** Diseño propio de las páginas de este recuerdo (vacío: el del álbum) */
    val dz: String = "",
    /** Páginas armadas a mano (igual que la web): diseño, fotos (sus rutas, en orden) y tamaño de las fotos. Vacío: el álbum las arma. */
    val pg: List<PagAlb> = emptyList(),
) {
    fun json(): String = buildJsonObject {
        put("f", f); put("c", c)
        listOf("h" to h, "o" to o, "t" to t, "l" to l, "v" to v, "p" to p, "n" to n, "ly" to ly, "m" to m, "dz" to dz).forEach { (k, x) -> if (x.isNotBlank() && !(k == "ly" && x == "AUTO")) put(k, x.trim()) }
        put("fotos", buildJsonArray { fotos.forEach { add(buildJsonObject { put("r", it.r); put("w", it.w); put("h", it.h); it.edicion(this) }) } })
        if (pg.isNotEmpty()) put("pg", PagAlb.json(pg))
    }.toString()
    val personas get() = p.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    companion object {
        fun de(id: String, valor: String): Recuerdo? = runCatching {
            val o = Json.parseToJsonElement(valor).jsonObject
            fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
            val fotos = (o["fotos"] as? JsonArray)?.mapNotNull { e -> (e as? JsonObject)?.let { FotoAlb.de(it) } } ?: emptyList()
            Recuerdo(id, s("f"), s("h"), s("o"), s("t"), s("l"), s("v"), s("p"), s("n"), s("ly"), o["c"]?.jsonPrimitive?.longOrNull ?: 0, fotos, s("m"), s("dz"), PagAlb.de(o["pg"]))
        }.getOrNull()?.takeIf { it.f.isNotBlank() }
    }
}

val OCASIONES = listOf("" to R.string.alb_oc_ninguna, "CUMPLE" to R.string.alb_oc_cumple, "COLEGIO" to R.string.alb_oc_colegio, "PRIMERA" to R.string.alb_oc_primera,
    "LOGRO" to R.string.alb_oc_logro, "FAMILIA" to R.string.alb_oc_familia, "CELEBRACION" to R.string.alb_oc_celebracion, "VIAJE" to R.string.alb_oc_viaje,
    "PROPOSITO" to R.string.alb_oc_proposito, "META" to R.string.alb_oc_meta, "CUMBRE" to R.string.alb_oc_cumbre, "IDEA" to R.string.alb_oc_idea, "LUGAR" to R.string.alb_oc_lugar, "OTRO" to R.string.alb_oc_otro)
internal val LAYOUTS = listOf("AUTO" to R.string.alb_ly_auto, "COMPLETA" to R.string.alb_ly_completa, "UNA" to R.string.alb_ly_una,
    "LADO" to R.string.alb_ly_lado, "MARCO" to R.string.alb_ly_marco, "MOSAICO" to R.string.alb_ly_mosaico)
internal val DISENOS = listOf(Triple("ANTIGUO", R.string.alb_d_antiguo, R.string.alb_d_antiguo_d), Triple("BLANCO", R.string.alb_d_blanco, R.string.alb_d_blanco_d),
    Triple("PASTEL", R.string.alb_d_pastel, R.string.alb_d_pastel_d), Triple("EXPEDICION", R.string.alb_d_expedicion, R.string.alb_d_expedicion_d),
    Triple("NAVIDAD", R.string.alb_d_navidad, R.string.alb_d_navidad_d), Triple("GRADO", R.string.alb_d_grado, R.string.alb_d_grado_d),
    Triple("BEBE", R.string.alb_d_bebe, R.string.alb_d_bebe_d), Triple("SANTANDER", R.string.alb_d_santander, R.string.alb_d_santander_d))
private val FONDO_DISENO = mapOf("ANTIGUO" to Color(0xFFEFE6D3), "BLANCO" to Color.White, "PASTEL" to Color(0xFFF4E4E1), "EXPEDICION" to Color(0xFFC9A97C),
    "NAVIDAD" to Color(0xFF2F5A44), "GRADO" to Color(0xFF1C2541), "BEBE" to Color(0xFFDDEBE7), "SANTANDER" to Color(0xFFD9A47F))
private val EDICIONES = listOf(Triple("ESENCIAL", R.string.alb_ed_esencial, R.string.alb_ed_esencial_d) to listOf("MATE"),
    Triple("CUMBRE", R.string.alb_ed_cumbre, R.string.alb_ed_cumbre_d) to listOf("MATE", "BRILLANTE"),
    Triple("LEGADO", R.string.alb_ed_legado, R.string.alb_ed_legado_d) to listOf("FOTOGRAFICO", "ALGODON"))
private val PAPELES = mapOf("MATE" to R.string.alb_pa_mate, "BRILLANTE" to R.string.alb_pa_brillante, "FOTOGRAFICO" to R.string.alb_pa_foto, "ALGODON" to R.string.alb_pa_algodon)
private val ESTADOS = mapOf("NUEVO" to R.string.alb_est_NUEVO, "COTIZADO" to R.string.alb_est_COTIZADO, "PAGADO" to R.string.alb_est_PAGADO,
    "EN_IMPRENTA" to R.string.alb_est_EN_IMPRENTA, "ENVIADO" to R.string.alb_est_ENVIADO, "ENTREGADO" to R.string.alb_est_ENTREGADO, "CANCELADO" to R.string.alb_est_CANCELADO)
const val MIN_FOTOS = 5

class AlbumViewModel(private val c: AppContainer) : ViewModel() {
    private val respuestas = c.respuestas.observar(WB).stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val recuerdos: StateFlow<List<Recuerdo>> = respuestas.map { m ->
        m.filterKeys { it.startsWith("alb#") }.mapNotNull { (k, v) -> if (v.isBlank()) null else Recuerdo.de(k.removePrefix("alb#"), v) }.sortedByDescending { it.f }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val cfgs: StateFlow<Map<String, JsonObject>> = respuestas.map { m ->
        m.filterKeys { it.startsWith("albcfg#") }.mapNotNull { (k, v) -> runCatching { k.removePrefix("albcfg#") to Json.parseToJsonElement(v).jsonObject }.getOrNull() }.toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val posts: StateFlow<List<Post>> = c.social.misPublicaciones.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val nombre: StateFlow<String> = c.perfil.perfil.map { it.nombre }.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val pedidos = MutableStateFlow<List<JsonObject>?>(null)
    /** Los avisos de hoy (diciembre, cumpleaños, viajes), los mismos que llegan como notificación */
    val avisosCrudos: StateFlow<Map<String, String>> get() = respuestas
    fun avisoVisto(k: String) = viewModelScope.launch { c.respuestas.guardar(WB, "alb-visto#$k", "1") }
    fun avisosActivos(si: Boolean) = viewModelScope.launch { c.respuestas.guardar(WB, "alb-avisos", if (si) "" else "no") }

    /* ---------- Álbum compartido: la familia aporta fotos con un enlace privado ---------- */
    data class Compartido(val fila: JsonObject?, val gente: List<JsonObject>, val aportes: List<JsonObject>)
    val compartidos = MutableStateFlow<Map<String, Compartido>>(emptyMap())
    val mios = MutableStateFlow<List<JsonObject>?>(null)
    val misAportes = MutableStateFlow<Map<String, List<JsonObject>>>(emptyMap())
    private val yoId get() = c.supabase.sesion.value?.userId
    private fun JsonObject.t(k: String) = this[k]?.jsonPrimitive?.contentOrNull.orEmpty()
    fun cargarCompartido(alc: String) = viewModelScope.launch {
        val yo = yoId ?: return@launch
        runCatching {
            val fila = c.supabase.select("albumes_compartidos", "select=id,nombre,token,activo&dueno=eq.$yo&alcance=eq.${Uri.encode(alc)}").jsonArray.firstOrNull()?.jsonObject
            val gente = fila?.let { c.supabase.rpc("aportantes_album", buildJsonObject { put("p", it.t("id")) }).jsonArray.map { x -> x.jsonObject } }.orEmpty()
            val aportes = fila?.let { c.supabase.select("album_aportes", "select=*&album_id=eq.${it.t("id")}&order=fecha").jsonArray.map { x -> x.jsonObject } }.orEmpty()
            compartidos.value = compartidos.value + (alc to Compartido(fila, gente, aportes))
        }
    }
    fun crearCompartido(ctx: Context, alc: String) = viewModelScope.launch {
        val yo = yoId ?: return@launch
        runCatching { c.supabase.insert("albumes_compartidos", buildJsonObject { put("dueno", yo); put("alcance", alc); put("nombre", cfg(alc)["ti"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: nombre(ctx, alc)) }, devolver = false) }
        cargarCompartido(alc)
    }
    fun activoCompartido(alc: String, si: Boolean) = viewModelScope.launch {
        val id = compartidos.value[alc]?.fila?.t("id") ?: return@launch
        runCatching { c.supabase.actualizar("albumes_compartidos", "id=eq.$id", buildJsonObject { put("activo", si) }) }; cargarCompartido(alc)
    }
    fun quitarAportante(alc: String, uid: String) = viewModelScope.launch {
        val id = compartidos.value[alc]?.fila?.t("id") ?: return@launch
        runCatching { c.supabase.delete("album_aportantes", "album_id=eq.$id&user_id=eq.$uid") }; cargarCompartido(alc)
    }
    /** Los aportes de la familia, como recuerdos (con id "ap:…" y quién lo aportó en p) */
    fun aportesDe(alc: String): List<Recuerdo> {
        val x = compartidos.value[alc] ?: return emptyList()
        val nombres = x.gente.associate { it.t("user_id") to it.t("nombre") }
        return x.aportes.map { a ->
            Recuerdo(id = "ap:${a.t("id")}", f = a.t("fecha"), t = a.t("titulo"), n = a.t("nota"), l = a.t("lugar"), p = if (a.t("autor") == yoId) "" else nombres[a.t("autor")] ?: "",
                fotos = (a["fotos"] as? JsonArray)?.mapNotNull { f -> (f as? JsonObject)?.let { FotoAlb(it.t("r"), it["w"]?.jsonPrimitive?.intOrNull ?: 0, it["h"]?.jsonPrimitive?.intOrNull ?: 0) } }.orEmpty())
        }
    }
    fun cargarMios() = viewModelScope.launch {
        if (!conCuenta) { mios.value = emptyList(); return@launch }
        mios.value = runCatching { c.supabase.rpc("mis_albumes_compartidos").jsonArray.map { it.jsonObject } }.getOrNull() ?: emptyList()
    }
    /** Pegar el enlace que te mandaron: quedas como aportante. Devuelve el id del álbum o un mensaje de error */
    suspend fun unirse(enlace: String): Result<String> = runCatching {
        val tk = Regex("""album=([a-fA-F0-9]{20,80})""").find(enlace)?.groupValues?.get(1) ?: enlace.trim().takeIf { Regex("""^[a-fA-F0-9]{20,80}$""").matches(it) } ?: error("enlace")
        val r = c.supabase.rpc("unirse_album", buildJsonObject { put("p_token", tk) }).jsonObject
        cargarMios(); r.t("id")
    }
    fun cargarMisAportes(id: String) = viewModelScope.launch {
        val yo = yoId ?: return@launch
        misAportes.value = misAportes.value + (id to (runCatching { c.supabase.select("album_aportes", "select=*&album_id=eq.$id&autor=eq.$yo&order=fecha").jsonArray.map { it.jsonObject } }.getOrNull() ?: emptyList()))
    }
    suspend fun aportar(id: String, f: String, t: String, l: String, n: String, uris: List<Uri>): Boolean {
        val yo = yoId ?: return false
        val fotos = uris.mapNotNull { subirFoto(it, "compartido/$id/$yo") }
        if (fotos.isEmpty()) return false
        val ok = runCatching {
            c.supabase.insert("album_aportes", buildJsonObject {
                put("album_id", id); put("autor", yo); put("fecha", f); if (t.isNotBlank()) put("titulo", t); if (l.isNotBlank()) put("lugar", l); if (n.isNotBlank()) put("nota", n)
                put("fotos", buildJsonArray { fotos.forEach { add(buildJsonObject { put("r", it.r); put("w", it.w); put("h", it.h) }) } })
            }, devolver = false)
        }.isSuccess
        cargarMisAportes(id); return ok
    }
    fun borrarAporte(id: String, a: JsonObject) = viewModelScope.launch {
        runCatching { c.supabase.delete("album_aportes", "id=eq.${a.t("id")}") }
        (a["fotos"] as? JsonArray)?.forEach { f -> runCatching { c.supabase.borrarArchivo("album", (f as JsonObject).t("r")) } }
        cargarMisAportes(id)
    }
    fun salir(id: String) = viewModelScope.launch { yoId?.let { yo -> runCatching { c.supabase.delete("album_aportantes", "album_id=eq.$id&user_id=eq.$yo") } }; cargarMios() }
    val conCuenta get() = c.supabase.sesion.value != null && c.supabase.configurado

    /** Un álbum es de un año ("2026"), de un viaje ("v:Nombre") o de un tema ("t:<id>", con sus filtros: tema, persona, viaje y años) */
    fun delAlcance(alc: String, todos: List<Recuerdo> = recuerdos.value, cf: Map<String, JsonObject> = cfgs.value): List<Recuerdo> = when {
        alc.startsWith("v:") -> todos.filter { it.v == alc.removePrefix("v:") }
        alc.startsWith("t:") -> {
            val c = cf[alc] ?: JsonObject(emptyMap()); fun s(k: String) = c[k]?.jsonPrimitive?.contentOrNull.orEmpty()
            todos.filter { r -> (s("oc").isBlank() || r.o == s("oc")) && (s("vi").isBlank() || r.v == s("vi")) && (s("ad").isBlank() || r.f.take(4) >= s("ad")) &&
                (s("ah").isBlank() || r.f.take(4) <= s("ah")) && (s("per").isBlank() || s("per") in r.personas) }
        }
        else -> todos.filter { it.f.take(4) == alc }
    }
    fun postsDe(alc: String) = if (!esAnio(alc)) emptyList() else posts.value.filter { it.anio.toString() == alc }
    /** Las fotos de una publicación (la principal y las demás, sin videos), igual que la web. */
    fun fotosPost(p: Post): List<String> = (listOfNotNull(p.foto.takeIf { it.isNotBlank() }) + p.media.filter { !it.esVideo && it.url != p.foto }.map { it.url }).distinct()
    /**
     * Una publicación como si fuera un recuerdo, para armar sus páginas (igual que la web): sus páginas (pgp), la edición de
     * sus fotos (edp) y las fotos agregadas solo en el álbum (pfa) viven en la configuración del álbum; la publicación no cambia.
     */
    fun recuerdoPost(alc: String, p: Post): Recuerdo {
        val cf = cfg(alc); val id = "post:${p.id}"
        val edp = cf["edp"] as? JsonObject
        fun conEdicion(base: JsonObject): FotoAlb? { val r = base["r"]?.jsonPrimitive?.contentOrNull ?: return null
            return FotoAlb.de(JsonObject(((edp?.get(r) as? JsonObject) ?: JsonObject(emptyMap())) + base)) }
        val extra = ((cf["pfa"] as? JsonObject)?.get(id) as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
        val fotos = fotosPost(p).mapNotNull { conEdicion(buildJsonObject { put("r", it) }) } + extra.mapNotNull { conEdicion(it) }
        return Recuerdo(id, Instant.ofEpochMilli(p.creadoEn).atZone(ZoneId.systemDefault()).toLocalDate().toString(), t = p.metaTitulo, n = p.texto, fotos = fotos,
            pg = PagAlb.de((cf["pgp"] as? JsonObject)?.get(id)))
    }
    fun guardarPost(alc: String, p: Post, r: Recuerdo) {
        val cf = cfg(alc); val id = r.id; val urls = fotosPost(p).toSet()
        val pgp = ((cf["pgp"] as? JsonObject) ?: JsonObject(emptyMap())).toMutableMap()
        if (r.pg.isEmpty()) pgp.remove(id) else pgp[id] = PagAlb.json(r.pg)
        val edp = ((cf["edp"] as? JsonObject) ?: JsonObject(emptyMap())).toMutableMap()
        r.fotos.forEach { f -> val e = buildJsonObject { f.edicion(this) }; if (e.isEmpty()) edp.remove(f.r) else edp[f.r] = e }
        val pfa = ((cf["pfa"] as? JsonObject) ?: JsonObject(emptyMap())).toMutableMap()
        pfa[id] = buildJsonArray { r.fotos.filter { it.r !in urls }.forEach { f -> add(buildJsonObject { put("r", f.r); put("w", f.w); put("h", f.h) }) } }
        viewModelScope.launch { c.respuestas.guardar(WB, "albcfg#$alc", JsonObject(cf + mapOf("pgp" to JsonObject(pgp), "edp" to JsonObject(edp), "pfa" to JsonObject(pfa))).toString()) }
    }
    fun nombre(ctx: Context, alc: String) = when {
        alc.startsWith("v:") -> alc.removePrefix("v:")
        alc.startsWith("t:") -> cfg(alc)["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { ctx.getString(R.string.alb_mis) }
        else -> ctx.getString(R.string.alb_armar_t, alc)
    }
    fun temas() = cfgs.value.filter { (k, v) -> k.startsWith("t:") && v["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty().isNotBlank() }.keys.sorted()
    fun crearTema(datos: Map<String, String>, alc: String?): String {
        val id = alc ?: "t:${System.currentTimeMillis()}"
        viewModelScope.launch { c.respuestas.guardar(WB, "albcfg#$id", JsonObject(cfg(id) + datos.mapValues { JsonPrimitive(it.value.trim()) }).toString()) }
        return id
    }
    fun quitarTema(alc: String) = viewModelScope.launch { c.respuestas.guardar(WB, "albcfg#$alc", "") }
    fun cfg(alc: String) = cfgs.value[alc] ?: JsonObject(emptyMap())
    fun ponerCfg(alc: String, k: String, v: JsonElement) = viewModelScope.launch {
        c.respuestas.guardar(WB, "albcfg#$alc", JsonObject(cfg(alc) + (k to v)).toString())
    }
    /** Varios ajustes de una vez (la portada: título, subtítulo y foto), sin que uno pise al otro. */
    fun ponerCfgs(alc: String, cambios: JsonObject) = viewModelScope.launch { c.respuestas.guardar(WB, "albcfg#$alc", JsonObject(cfg(alc) + cambios).toString()) }
    fun alternar(alc: String, k: String, valor: String) {
        val xs = cfg(alc)[k]?.let { e -> (e as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } }.orEmpty()
        ponerCfg(alc, k, JsonArray((if (valor in xs) xs - valor else xs + valor).map { JsonPrimitive(it) }))
    }
    /** Lo que se edita en la página del cuaderno: un recuerdo cambia de verdad; de una publicación, solo su texto en el Álbum. */
    fun cambiar(id: String, t: String, n: String, f: String, alc: String) {
        if (id.startsWith("post:")) {
            val txt = (cfg(alc)["txt"] as? JsonObject) ?: JsonObject(emptyMap())
            ponerCfg(alc, "txt", JsonObject(txt + (id to buildJsonObject { put("t", t); put("n", n) })))
        } else recuerdos.value.firstOrNull { it.id == id }?.let { guardar(it.copy(t = t, n = n, f = f), it) }
    }
    fun guardar(r: Recuerdo, antes: Recuerdo?) = viewModelScope.launch {
        c.respuestas.guardar(WB, "alb#${r.id}", r.json())
        antes?.fotos?.filter { f -> r.fotos.none { it.r == f.r } }?.forEach { quitarArchivo(it.r) }
    }
    fun borrar(r: Recuerdo) = viewModelScope.launch { c.respuestas.guardar(WB, "alb#${r.id}", ""); r.fotos.forEach { quitarArchivo(it.r) } }

    /* ---------- Fotos ---------- */
    private val dirLocal get() = File(c.contexto.filesDir, "album").apply { mkdirs() }
    private val dirCache get() = File(c.contexto.cacheDir, "album").apply { mkdirs() }
    fun archivo(ruta: String): File = if (ruta.startsWith("local:")) File(dirLocal, ruta.removePrefix("local:")) else File(dirCache, ruta.substringAfterLast('/'))
    /** El archivo de la foto en el teléfono (si es de la nube, se baja una vez y queda guardado) */
    suspend fun asegurar(ruta: String): File? = withContext(Dispatchers.IO) {
        val f = archivo(ruta)
        if (f.exists()) return@withContext f
        if (ruta.startsWith("local:") || !c.supabase.configurado) return@withContext null
        runCatching { f.writeBytes(c.supabase.descargarPrivado("album", ruta)); f }.getOrNull()
    }
    /** Reduce la foto a 2400 px por el lado largo (21 cm a 290 ppp), respeta la orientación y la guarda en JPG */
    suspend fun subirFoto(uri: Uri, carpeta: String? = null): FotoAlb? = withContext(Dispatchers.IO) {
        runCatching {
            val cr = c.contexto.contentResolver
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var m = 1; while (max(o.outWidth, o.outHeight) / (m * 2) >= 2400) m *= 2
            var b = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = m }) } ?: return@runCatching null
            val giro = cr.openInputStream(uri)?.use { androidx.exifinterface.media.ExifInterface(it).rotationDegrees } ?: 0
            if (giro != 0) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(giro.toFloat()) }, true)
            val k = minOf(1f, 2400f / max(b.width, b.height))
            if (k < 1f) b = Bitmap.createScaledBitmap(b, (b.width * k).roundToInt(), (b.height * k).roundToInt(), true)
            val bytes = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 86, it) }.toByteArray()
            val id = "alb-${System.currentTimeMillis()}"
            val sesion = c.supabase.sesion.value
            val destino = "${carpeta ?: sesion?.userId}/$id.jpg"
            val ruta = if (sesion != null && c.supabase.configurado && runCatching { c.supabase.subirPrivado("album", destino, bytes, "image/jpeg") }.isSuccess) destino else if (carpeta != null) return@runCatching null else "local:$id.jpg"
            archivo(ruta).writeBytes(bytes)
            FotoAlb(ruta, b.width, b.height)
        }.getOrNull()
    }
    /** La fecha en que se tomó la foto y su GPS, si la cámara los guardó (si no, la fecha del archivo) */
    data class DatoFoto(val uri: Uri, val f: String, val lat: Double?, val lon: Double?, val deArchivo: Boolean)
    suspend fun leerFoto(uri: Uri): DatoFoto = withContext(Dispatchers.IO) {
        val cr = c.contexto.contentResolver
        val exif = runCatching { cr.openInputStream(uri)?.use { androidx.exifinterface.media.ExifInterface(it) } }.getOrNull()
        val texto = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME)
        val f = texto?.let { Regex("""^(\d{4}):(\d\d):(\d\d)""").find(it) }?.destructured?.let { (a, m, d) -> if (a > "1900") "$a-$m-$d" else null }
        val ll = exif?.latLong
        val tomada = f ?: runCatching {
            cr.query(uri, arrayOf(android.provider.MediaStore.MediaColumns.DATE_TAKEN), null, null, null)?.use { q -> if (q.moveToFirst() && !q.isNull(0)) q.getLong(0).takeIf { it > 0 } else null }
        }.getOrNull()?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString() }
        DatoFoto(uri, tomada ?: LocalDate.now().toString(), ll?.getOrNull(0), ll?.getOrNull(1), f == null)
    }
    /** El nombre del lugar a partir del GPS (con el servicio de lugares del teléfono). Solo se usan las coordenadas, nunca la foto. */
    @Suppress("DEPRECATION")
    suspend fun lugar(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        runCatching {
            if (!android.location.Geocoder.isPresent()) return@runCatching ""
            val a = android.location.Geocoder(c.contexto).getFromLocation(lat, lon, 1)?.firstOrNull() ?: return@runCatching ""
            a.locality ?: a.subAdminArea ?: a.adminArea ?: ""
        }.getOrDefault("")
    }
    fun quitarArchivo(ruta: String) {
        viewModelScope.launch(Dispatchers.IO) {
            archivo(ruta).delete()
            if (!ruta.startsWith("local:")) runCatching { c.supabase.borrarArchivo("album", ruta) }
        }
    }

    /* ---------- Los datos para el motor ---------- */
    suspend fun datos(ctx: Context, alc: String): String {
        val cuaderno = c.respuestas.observar("cuaderno").first()
        val cf = cfg(alc); val esViaje = alc.startsWith("v:")
        fun s(k: String) = cf[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        fun lista(k: String) = (cf[k] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty().toSet()
        val ex = lista("ex"); val exf = lista("exf"); val de = s("de"); val a = s("a"); val per = s("per")
        fun enRango(f: String) = (de.isBlank() || f >= de) && (a.isBlank() || f <= a)
        val rs = delAlcance(alc).filter { it.id !in ex && enRango(it.f) && (per.isBlank() || per in it.personas) }
        val todosLosArchivos = rs.flatMap { it.fotos }.associate { it.r to asegurar(it.r) }
        val lista = buildJsonArray {
            rs.forEach { r ->
                add(buildJsonObject {
                    put("id", r.id); put("fecha", r.f); if (r.h.isNotBlank()) put("fin", r.h); put("ocasion", r.o); put("titulo", r.t); put("nota", r.n); put("lugar", r.l)
                    if (!esViaje && r.v.isNotBlank()) put("viaje", r.v); if (r.ly.isNotBlank()) put("ly", r.ly); if (r.m.isNotBlank()) put("media", r.m); if (r.dz.isNotBlank()) put("diseno", r.dz)
                    if (r.pg.isNotEmpty()) put("pg", PagAlb.json(r.pg))
                    put("fotos", buildJsonArray { r.fotos.filter { it.r !in exf }.forEach { f -> todosLosArchivos[f.r]?.let { add(buildJsonObject { put("k", f.r); put("src", Uri.fromFile(it).toString()); put("w", f.w); put("h", f.h); f.edicion(this) }) } } })
                })
            }
            aportesDe(alc).filter { it.id !in ex && enRango(it.f) }.forEach { r ->
                add(buildJsonObject {
                    put("id", r.id); put("fecha", r.f); put("titulo", r.t); put("nota", r.n); put("lugar", r.l)
                    put("fotos", buildJsonArray { r.fotos.filter { it.r !in exf }.forEach { f -> asegurar(f.r)?.let { add(buildJsonObject { put("src", Uri.fromFile(it).toString()); put("w", f.w); put("h", f.h) }) } } })
                })
            }
            if (esAnio(alc) && cf["pub"]?.jsonPrimitive?.booleanOrNull != false) postsDe(alc).forEach { p ->
                val f = Instant.ofEpochMilli(p.creadoEn).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                val rp = recuerdoPost(alc, p)
                if ("post:${p.id}" in ex || !enRango(f) || (rp.fotos.isEmpty() && p.texto.isBlank())) return@forEach
                val propio = (cf["txt"] as? JsonObject)?.get("post:${p.id}") as? JsonObject
                val urls = fotosPost(p).toSet()
                val fotosJson = rp.fotos.filter { it.r !in exf }.mapNotNull { f ->
                    val src = if (f.r in urls) f.r else asegurar(f.r)?.let { Uri.fromFile(it).toString() } ?: return@mapNotNull null
                    buildJsonObject { put("k", f.r); put("src", src); if (f.w > 0) { put("w", f.w); put("h", f.h) }; f.edicion(this) }
                }
                add(buildJsonObject {
                    put("id", "post:${p.id}"); put("fecha", f)
                    put("titulo", propio?.get("t")?.jsonPrimitive?.contentOrNull ?: p.metaTitulo); put("nota", propio?.get("n")?.jsonPrimitive?.contentOrNull ?: p.texto)
                    put("fotos", JsonArray(fotosJson))
                    if (rp.pg.isNotEmpty()) put("pg", PagAlb.json(rp.pg))
                })
            }
        }
        val tapa = s("tapa").takeIf { it.isNotBlank() }?.let { r -> asegurar(r)?.let { file -> rs.flatMap { it.fotos }.firstOrNull { it.r == r }?.let { f -> buildJsonObject { put("src", Uri.fromFile(file).toString()); put("w", f.w); put("h", f.h); f.edicion(this) } } } }
            // o una foto de una publicación propia
            ?: s("tapa").takeIf { it.isNotBlank() }?.let { r -> lista.flatMap { (it.jsonObject["fotos"] as? JsonArray).orEmpty() }.firstOrNull { it.jsonObject["k"]?.jsonPrimitive?.contentOrNull == r } }
        val nom = per.ifBlank { nombre.value }.substringBefore(' ')
        val tx = buildJsonObject {
            put("ocasiones", buildJsonObject { OCASIONES.filter { it.first.isNotBlank() }.forEach { (k, id) -> put(k, ctx.getString(id)) } })
            listOf("expedicion" to R.string.alb_tx_expedicion, "resumen" to R.string.alb_tx_resumen, "dias" to R.string.alb_tx_dias, "lugares" to R.string.alb_tx_lugares,
                "fotos" to R.string.alb_fotos_n, "recuerdos" to R.string.alb_tx_recuerdos, "viaje" to R.string.alb_tx_viaje, "viajes" to R.string.alb_tx_viajes, "aMano" to R.string.alb_tx_mano,
                "lema" to R.string.alb_tx_lema, "metodo" to R.string.alb_tx_metodo, "pagina" to R.string.alb_tx_pagina, "paginas" to R.string.alb_tx_paginas, "de" to R.string.alb_tx_de,
                "anterior" to R.string.alb_tx_anterior, "siguiente" to R.string.alb_tx_siguiente, "qr" to R.string.alb_tx_qr).forEach { (k, id) -> put(k, ctx.getString(id)) }
            put("anioLugares", s("lug").ifBlank { if (!esAnio(alc)) nombre(ctx, alc) else ctx.getString(R.string.alb_tx_lugares_anio, alc) })
            // Los textos fijos del álbum también se pueden cambiar
            listOf("lema" to "lema", "aMano" to "mano", "expedicion" to "exp", "resumen" to "res").forEach { (k, c) -> if (s(c).isNotBlank()) put(k, s(c)) }
        }
        val logo = runCatching { "data:image/svg+xml;base64," + Base64.encodeToString(ctx.assets.open("album/logo.svg").use { it.readBytes() }, Base64.NO_WRAP) }.getOrDefault("")
        return buildJsonObject {
            put("diseno", s("d").ifBlank { if (esViaje) "EXPEDICION" else "ANTIGUO" }); put("formato", s("fo").ifBlank { "CUADRADO" }); put("logo", logo)
            put("idioma", ctx.resources.configuration.locales[0].toLanguageTag()); put("soloViaje", esViaje)
            put("portadaFoto", tapa ?: JsonNull)
            put("titulo", s("ti").ifBlank { if (!esAnio(alc)) nombre(ctx, alc) else if (nom.isNotBlank()) ctx.getString(R.string.alb_titulo_def, nom) else ctx.getString(R.string.alb_titulo_mio, alc) })
            // Los mismos materiales de «Mi cuaderno»: su cuero (con el color de tapa de ese año), su papel y su letra
            put("alc", alc); put("tapas", cuaderno["cuaderno#tapas"].orEmpty()); put("letra", cuaderno["cuaderno#letra"].orEmpty()); put("letras", cuaderno["cuaderno#letras"].orEmpty()); put("color", s("ct"))
            put("subtitulo", s("su").ifBlank { if (!esAnio(alc)) rangoAnios(rs) else alc })
            put("frase", s("fr")); put("carta", s("ca")); put("firma", s("fi")); put("tx", tx); put("recuerdos", lista); put("orden", cf["ord"] as? JsonArray ?: JsonArray(emptyList()))
        }.toString()
    }

    /* ---------- Pedido impreso ---------- */
    suspend fun pedir(fila: JsonObject): Boolean = runCatching {
        val uid = c.supabase.sesion.value?.userId ?: return false
        c.supabase.insert("pedidos_album", JsonObject(fila + ("user_id" to JsonPrimitive(uid))), devolver = false); true
    }.getOrDefault(false).also { if (it) cargarPedidos() }
    fun cargarPedidos() = viewModelScope.launch {
        val uid = c.supabase.sesion.value?.userId ?: return@launch
        pedidos.value = runCatching { c.supabase.select("pedidos_album", "select=titulo,edicion,copias,estado,creado,precio,pago_url&user_id=eq.$uid&order=creado.desc&limit=20").jsonArray.map { it.jsonObject } }.getOrNull()
            ?: runCatching { c.supabase.select("pedidos_album", "select=titulo,edicion,copias,estado,creado&user_id=eq.$uid&order=creado.desc&limit=20").jsonArray.map { it.jsonObject } }.getOrNull() ?: emptyList()
    }
    /** La tabla de precios del álbum impreso (la llena la moderación con la cotización de la imprenta) */
    val precios = MutableStateFlow<List<JsonObject>>(emptyList())
    fun cargarPrecios() = viewModelScope.launch {
        if (!c.supabase.configurado) return@launch
        precios.value = runCatching { c.supabase.select("precios_album", "select=*").jsonArray.map { it.jsonObject } }.getOrNull() ?: emptyList()
    }
    /** Total estimado (con descuento por copias y envío), o null si aún no hay precio. Igual que la web. */
    fun precio(edicion: String, formato: String, paginas: Int, copias: Int): Pair<Long, Long>? {
        val x = precios.value.firstOrNull { it["edicion"]?.jsonPrimitive?.contentOrNull == edicion && it["formato"]?.jsonPrimitive?.contentOrNull == formato } ?: return null
        val base = x["precio_base"]?.jsonPrimitive?.longOrNull ?: return null
        val una = base + maxOf(0, paginas - (x["paginas_base"]?.jsonPrimitive?.intOrNull ?: 24)) * (x["precio_pagina"]?.jsonPrimitive?.longOrNull ?: 0L)
        val desc = if (copias >= 3) .15 else if (copias == 2) .10 else 0.0
        val envio = x["envio"]?.jsonPrimitive?.longOrNull ?: 0L
        return Math.round(una + una * (copias - 1) * (1 - desc) + envio) to envio
    }
    companion object {
        const val WB = "album"
        fun esAnio(alc: String) = alc.length == 4 && alc.all(Char::isDigit)
        /** Por fecha y, si la persona los acomodó a mano, en su orden; lo nuevo entra junto a lo de su misma fecha (igual que el motor) */
        fun <T> ordenar(items: List<T>, orden: List<String>, id: (T) -> String, fecha: (T) -> String): List<T> {
            val base = items.sortedBy(fecha)
            if (orden.isEmpty()) return base
            val pos = orden.withIndex().associate { it.value to it.index }
            val dentro = base.filter { id(it) in pos }.sortedBy { pos[id(it)] }.toMutableList()
            base.filter { id(it) !in pos }.forEach { x -> dentro.add(dentro.indexOfLast { fecha(it) <= fecha(x) } + 1, x) }
            return dentro
        }
        fun rangoAnios(rs: List<Recuerdo>): String { val a = rs.map { it.f.take(4) }.sorted(); return if (a.isEmpty()) "" else if (a.first() == a.last()) a.first() else "${a.first()} – ${a.last()}" }
    }
}

/* ======================================================================== El motor (assets/album/album.js) */
object MotorAlbum {
    data class Resultado(val html: String, val paginas: Int, val avisos: Int)
    /** Arma el documento con el motor compartido: «revista» (vista previa) o «imprimir» (PDF) */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun armar(ctx: Context, datos: String, modo: String): Resultado? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val w = WebView(ctx); w.settings.javaScriptEnabled = true; w.settings.allowFileAccess = true
            val shell = """<!doctype html><html><head><meta charset="utf-8"><script src="file:///android_asset/album/album.js"></script></head><body><script>
                var d=$datos;AlbumSR.medir(d).then(function(){window.R=JSON.stringify({h:AlbumSR.documento(d,'$modo'),p:AlbumSR.paginas(d).length,a:AlbumSR.calidad(d).length})});</script></body></html>"""
            w.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    // Primero se miden las fotos de las publicaciones: el resultado llega cuando terminan de cargar
                    fun mirar(veces: Int): Unit = view.evaluateJavascript("window.R") { r ->
                        if ((r == null || r == "null") && veces < 120 && cont.isActive) { view.postDelayed({ mirar(veces + 1) }, 120); return@evaluateJavascript }
                        val o = runCatching { Json.parseToJsonElement(Json.parseToJsonElement(r).jsonPrimitive.content).jsonObject }.getOrNull()
                        if (cont.isActive) cont.resume(o?.let { Resultado(it["h"]!!.jsonPrimitive.content, it["p"]!!.jsonPrimitive.intOrNull ?: 0, it["a"]!!.jsonPrimitive.intOrNull ?: 0) })
                        view.destroy()
                    }
                    mirar(0)
                }
            }
            w.loadDataWithBaseURL("file:///android_asset/album/", shell, "text/html", "utf-8", null)
        }
    }
    @SuppressLint("SetJavaScriptEnabled")
    fun vista(ctx: Context): WebView = WebView(ctx).apply {
        settings.javaScriptEnabled = true; settings.allowFileAccess = true; settings.loadWithOverviewMode = true
        setBackgroundColor(android.graphics.Color.rgb(42, 38, 35))
    }
    private var imprimiendo: WebView? = null
    /** Abre el diálogo de impresión del sistema (Guardar como PDF o una impresora) con el tamaño real del álbum */
    fun imprimir(ctx: Context, html: String, nombre: String, vertical: Boolean) {
        val w = vista(ctx); imprimiendo = w
        w.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                view.postDelayed({
                    val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    val tam = if (vertical) PrintAttributes.MediaSize("suroute_21x28", "21 × 28 cm", 8268, 11024) else PrintAttributes.MediaSize("suroute_21x21", "21 × 21 cm", 8268, 8268)
                    pm.print(nombre, view.createPrintDocumentAdapter(nombre), PrintAttributes.Builder().setMediaSize(tam).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
                }, 600)
            }
        }
        w.loadDataWithBaseURL("file:///android_asset/album/", html, "text/html", "utf-8", null)
    }
}

/* ======================================================================== Piezas */
@Composable
fun FotoAlbum(vm: AlbumViewModel, ruta: String, modifier: Modifier = Modifier) {
    val archivo by produceState<File?>(null, ruta) { value = vm.asegurar(ruta) }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        archivo?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoFecha(etiqueta: String, valor: String, modifier: Modifier = Modifier, onCambio: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(valor.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) }.orEmpty(), {}, readOnly = true,
            label = { Text(etiqueta) }, trailingIcon = { Icon(Icons.Filled.CalendarMonth, null) }, modifier = Modifier.fillMaxWidth())
        Box(Modifier.matchParentSize().clickable { abierto = true })
    }
    if (abierto) {
        val st = rememberDatePickerState(initialSelectedDateMillis = valor.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() })
        DatePickerDialog(onDismissRequest = { abierto = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { onCambio(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }; abierto = false }) { Text("OK") } },
            dismissButton = { Row { if (valor.isNotBlank()) TextButton(onClick = { onCambio(""); abierto = false }) { Text(stringResource(R.string.borrar)) }; TextButton(onClick = { abierto = false }) { Text(stringResource(R.string.cancelar)) } } }) {
            DatePicker(st)
        }
    }
}

/* ======================================================================== Agregar o editar un recuerdo */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaRecuerdo(vm: AlbumViewModel, inicial: Recuerdo, onCerrar: () -> Unit) {
    val ctx = LocalContext.current; val alcance = rememberCoroutineScope()
    val nuevo = vm.recuerdos.value.none { it.id == inicial.id }
    var r by remember { mutableStateOf(inicial) }
    val fotos = remember { mutableStateListOf<FotoAlb>().apply { addAll(inicial.fotos) } }
    val subidas = remember { mutableListOf<String>() }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var borrarSeguro by remember { mutableStateOf(false) }
    var encuadrar by remember { mutableStateOf<Int?>(null) }
    fun agregar(uris: List<Uri>) {
        if (uris.isEmpty()) return
        cargando = true; error = null
        alcance.launch { uris.forEach { u -> vm.subirFoto(u)?.let { fotos.add(it); subidas.add(it.r) } ?: run { error = R.string.alb_foto_error } }; cargando = false }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { agregar(it) }
    var fotoCamara by remember { mutableStateOf<Uri?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) fotoCamara?.let { agregar(listOf(it)) } }
    fun abrirCamara() {
        val f = File(File(ctx.cacheDir, "camara").apply { mkdirs() }, "foto-${System.currentTimeMillis()}.jpg")
        val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.archivos", f); fotoCamara = u; camara.launch(u)
    }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { si -> if (si) abrirCamara() }
    // Al cancelar se borran las fotos que se subieron en esta edición y no se guardaron
    val cerrar: () -> Unit = { subidas.filter { s -> inicial.fotos.none { it.r == s } }.forEach { vm.quitarArchivo(it) }; onCerrar() }
    ModalBottomSheet(onDismissRequest = cerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(if (nuevo) R.string.alb_nuevo_t else R.string.alb_editar_t), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.alb_privado), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(r.t, { r = r.copy(t = it.take(120)); error = null }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_que)) }, placeholder = { Text(stringResource(R.string.alb_que_ph)) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoFecha(stringResource(R.string.alb_fecha), r.f, Modifier.weight(1f)) { if (it.isNotBlank()) r = r.copy(f = it) }
                CampoFecha(stringResource(R.string.alb_hasta), r.h, Modifier.weight(1f)) { r = r.copy(h = it) }
            }
            Text(stringResource(R.string.alb_ocasion), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { OCASIONES.forEach { (k, n) -> FilterChip(r.o == k, { r = r.copy(o = k) }, { Text(stringResource(n)) }) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(r.l, { r = r.copy(l = it.take(60)) }, Modifier.weight(1f), label = { Text(stringResource(R.string.alb_lugar)) }, placeholder = { Text(stringResource(R.string.alb_lugar_ph)) }, singleLine = true)
                OutlinedTextField(r.p, { r = r.copy(p = it.take(80)) }, Modifier.weight(1f), label = { Text(stringResource(R.string.alb_quien)) }, placeholder = { Text(stringResource(R.string.alb_quien_ph)) }, singleLine = true)
            }
            OutlinedTextField(r.v, { r = r.copy(v = it.take(80)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_viaje)) }, placeholder = { Text(stringResource(R.string.alb_viaje_ph)) }, singleLine = true)
            val viajes = vm.recuerdos.value.map { it.v }.filter { it.isNotBlank() && it != r.v }.distinct()
            if (viajes.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { viajes.forEach { v -> FilterChip(false, { r = r.copy(v = v) }, { Text(v) }, leadingIcon = { Icon(Icons.Filled.Flight, null, Modifier.size(16.dp)) }) } }
            OutlinedTextField(r.n, { r = r.copy(n = it.take(600)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_nota)) }, placeholder = { Text(stringResource(R.string.alb_nota_ph)) }, minLines = 3)
            OutlinedTextField(r.m, { r = r.copy(m = it.trim().take(400)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_media)) }, placeholder = { Text("https://youtu.be/…") }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri),
                supportingText = { Text(stringResource(R.string.alb_media_d)) })
            Text(stringResource(R.string.alb_fotos), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.alb_fotos_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fotos.toList(), key = { it.r }) { f ->
                    val i = fotos.indexOf(f)
                    Box(Modifier.size(88.dp).clip(RoundedCornerShape(10.dp)).then(if (i == 0) Modifier.border(2.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(10.dp)) else Modifier)
                        .clickable { if (i > 0) { fotos.removeAt(i); fotos.add(0, f) } }) {
                        FotoAlbum(vm, f.r, Modifier.fillMaxSize())
                        IconButton(onClick = { encuadrar = i }, modifier = Modifier.align(Alignment.TopStart).size(32.dp).padding(2.dp).clip(CircleShape).background(Color.Black.copy(alpha = .5f))) {
                            Icon(Icons.Filled.CropFree, stringResource(R.string.alb_encuadre), tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { fotos.remove(f); if (f.r in subidas) vm.quitarArchivo(f.r) }, modifier = Modifier.align(Alignment.TopEnd).size(32.dp).padding(2.dp).clip(CircleShape).background(Color.Black.copy(alpha = .5f))) {
                            Icon(Icons.Filled.Close, stringResource(R.string.borrar), tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        if (max(f.w, f.h) < 1200) Text(stringResource(R.string.alb_baja), Modifier.align(Alignment.BottomStart).padding(4.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp),
                            color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !cargando) {
                    Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_galeria))
                }
                OutlinedButton(onClick = { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) abrirCamara() else permiso.launch(Manifest.permission.CAMERA) }, enabled = !cargando) {
                    Icon(Icons.Filled.PhotoCamera, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_camara))
                }
                if (cargando) androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
            Text(stringResource(R.string.alb_combinacion), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { LAYOUTS.forEach { (k, n) -> FilterChip((r.ly.ifBlank { "AUTO" }) == k, { r = r.copy(ly = k) }, { Text(stringResource(n)) }) } }
            // El diseño de las páginas de este recuerdo (colores y letra), si quiere uno distinto al del álbum
            Text(stringResource(R.string.alb_dz), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(r.dz.isBlank(), { r = r.copy(dz = "") }, { Text(stringResource(R.string.alb_dz_igual)) })
                DISENOS.forEach { (k, n, _) -> FilterChip(r.dz == k, { r = r.copy(dz = k) }, { Text(stringResource(n)) }, leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(FONDO_DISENO[k] ?: Color.White).border(.5.dp, Color.Black.copy(alpha = .2f), CircleShape)) }) }
            }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!nuevo) TextButton(onClick = { borrarSeguro = true }) { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.borrar)) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = cerrar) { Text(stringResource(R.string.cancelar)) }
                Button(onClick = {
                    if (r.t.isBlank() && r.n.isBlank() && fotos.isEmpty()) { error = R.string.alb_falta; return@Button }
                    var x = r.copy(fotos = fotos.toList(), c = if (r.c == 0L) System.currentTimeMillis() else r.c)
                    if (x.m.isNotBlank() && !x.m.startsWith("http", ignoreCase = true)) x = x.copy(m = "https://" + x.m)
                    if (x.h.isNotBlank() && x.h < x.f) x = x.copy(f = x.h, h = x.f)
                    if (x.h == x.f) x = x.copy(h = "")
                    vm.guardar(x, if (nuevo) null else inicial); onCerrar()
                }, enabled = !cargando) { Text(stringResource(R.string.alb_guardar)) }
            }
        }
    }
    encuadrar?.let { i -> fotos.getOrNull(i)?.let { f -> DialogoEncuadre(vm, f, onListo = { x -> if (i < fotos.size) fotos[i] = x; encuadrar = null }, onCancelar = { encuadrar = null }) } }
    if (borrarSeguro) AlertDialog(onDismissRequest = { borrarSeguro = false }, title = { Text(stringResource(R.string.alb_borrar)) },
        confirmButton = { TextButton(onClick = { vm.borrar(inicial); borrarSeguro = false; onCerrar() }) { Text(stringResource(R.string.borrar)) } },
        dismissButton = { TextButton(onClick = { borrarSeguro = false }) { Text(stringResource(R.string.cancelar)) } })
}

/** El botón «Recuerdo» de cada día: abre un recuerdo nuevo con la fecha de ese día */
@Composable
fun BotonRecuerdoDia(fecha: LocalDate) {
    val vm = rutaViewModel { AlbumViewModel(it) }
    var editar by remember { mutableStateOf<Recuerdo?>(null) }
    val todos by vm.recuerdos.collectAsStateWithLifecycle()
    val delDia = todos.filter { it.f == fecha.toString() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { editar = recuerdoNuevo(fecha) }) { Icon(Icons.Filled.PhotoCamera, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_nuevo)) }
        delDia.forEach { r -> r.fotos.firstOrNull()?.let { f -> FotoAlbum(vm, f.r, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).clickable { editar = r }) } }
    }
    editar?.let { HojaRecuerdo(vm, it) { editar = null } }
}

fun recuerdoNuevo(fecha: LocalDate = LocalDate.now()) = Recuerdo(id = System.currentTimeMillis().toString(), f = fecha.toString())

/** Lo que el álbum del año agrega arriba: agregar recuerdo, armar el álbum, sus viajes y los recuerdos privados. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccionesAlbumAnio(anio: Int, onArmar: (String) -> Unit) {
    val vm = rutaViewModel { AlbumViewModel(it) }
    val todos by vm.recuerdos.collectAsStateWithLifecycle()
    val rs = remember(todos, anio) { vm.delAlcance(anio.toString(), todos) }
    var editar by remember { mutableStateOf<Recuerdo?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (anio == LocalDate.now().year) AvisosAlbumTarjetas(vm, onArmar) { editar = recuerdoNuevo() }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { editar = recuerdoNuevo(if (anio == LocalDate.now().year) LocalDate.now() else LocalDate.of(anio, 1, 1)) }) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_nuevo))
            }
            BotonImportar(anio.toString())
            OutlinedButton(onClick = { onArmar(anio.toString()) }) { Icon(Icons.Outlined.AutoStories, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_armar, anio)) }
            OutlinedButton(onClick = { onArmar("") }) { Icon(Icons.Outlined.AutoStories, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_mis)) }
            rs.map { it.v }.filter { it.isNotBlank() }.distinct().forEach { v -> OutlinedButton(onClick = { onArmar("v:$v") }) { Icon(Icons.Filled.Flight, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(v) } }
        }
        if (rs.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.alb_privados), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rs, key = { it.id }) { r ->
                    Column(Modifier.width(120.dp).clip(RoundedCornerShape(12.dp)).clickable { editar = r }) {
                        r.fotos.firstOrNull()?.let { FotoAlbum(vm, it.r, Modifier.fillMaxWidth().aspectRatio(4f / 5f).clip(RoundedCornerShape(12.dp))) }
                            ?: Box(Modifier.fillMaxWidth().aspectRatio(4f / 5f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                        Text(r.t.ifBlank { stringResource(OCASIONES.firstOrNull { it.first == r.o }?.second ?: R.string.alb_oc_otro) }, style = MaterialTheme.typography.labelLarge, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                        Text(LocalDate.parse(r.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    editar?.let { HojaRecuerdo(vm, it) { editar = null } }
}

/* ======================================================================== Armar el álbum */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArmarAlbumScreen(alc: String, onBack: () -> Unit, onCuaderno: (String) -> Unit) {
    // El Álbum de un año se hojea dentro de «Mi cuaderno», con todas sus funciones; el de un viaje o un tema, en su visor
    val enCuaderno = true   // el de un año, dentro de su cuaderno; el de un viaje o un tema, como un libro suelto
    val ctx = LocalContext.current; val alcance = rememberCoroutineScope()
    val vm = rutaViewModel { AlbumViewModel(it) }
    val todos by vm.recuerdos.collectAsStateWithLifecycle()
    val cfgs by vm.cfgs.collectAsStateWithLifecycle()
    val posts by vm.posts.collectAsStateWithLifecycle()
    val pedidos by vm.pedidos.collectAsStateWithLifecycle()
    val comps by vm.compartidos.collectAsStateWithLifecycle()
    LaunchedEffect(alc) { vm.cargarCompartido(alc) }
    val aps = remember(comps, alc) { vm.aportesDe(alc) }
    val cf = cfgs[alc] ?: JsonObject(emptyMap())
    fun s(k: String) = cf[k]?.jsonPrimitive?.contentOrNull.orEmpty()
    fun lista(k: String) = (cf[k] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty().toSet()
    val esViaje = alc.startsWith("v:")
    val rs = remember(todos, cfgs, alc) { vm.delAlcance(alc, todos, cfgs) }
    val esAnio = AlbumViewModel.esAnio(alc)
    var cambiarTema by remember { mutableStateOf(false) }
    var textosPost by remember { mutableStateOf<Post?>(null) }
    val ps = remember(posts, alc) { vm.postsDe(alc) }
    val anio = if (esAnio) alc else rs.lastOrNull()?.f?.take(4).orEmpty()
    val diseno = s("d").ifBlank { if (esViaje) "EXPEDICION" else "ANTIGUO" }
    val formato = s("fo").ifBlank { "CUADRADO" }
    var resumen by remember { mutableStateOf<MotorAlbum.Resultado?>(null) }
    var nFotos by remember { mutableStateOf(0) }
    var visor by remember { mutableStateOf<String?>(null) }
    var editorPaginas by remember { mutableStateOf(false) }
    var pedir by remember { mutableStateOf(false) }
    var editar by remember { mutableStateOf<Recuerdo?>(null) }
    /** El editor de fotos directo desde Contenido (recuerdo y número de foto), igual que la web. */
    var editarFoto by remember { mutableStateOf<Pair<Recuerdo, Int>?>(null) }
    var preparando by remember { mutableStateOf(false) }
    // El resumen (páginas y fotos suaves) se recalcula con el motor cuando cambia lo que entra
    LaunchedEffect(cf, todos, posts, comps) {
        delay(400)
        val d = vm.datos(ctx, alc)
        nFotos = runCatching { Json.parseToJsonElement(d).jsonObject["recuerdos"]!!.jsonArray.sumOf { it.jsonObject["fotos"]!!.jsonArray.size } }.getOrDefault(0)
        resumen = MotorAlbum.armar(ctx, d, "revista")
    }
    LaunchedEffect(Unit) { if (vm.conCuenta) vm.cargarPedidos() }
    Scaffold(topBar = {
        TopAppBar(title = { Column { Text(vm.nombre(ctx, alc)); Text(stringResource(R.string.alb_armar_sub), style = MaterialTheme.typography.bodySmall) } },
            actions = { if (alc.startsWith("t:")) IconButton(onClick = { cambiarTema = true }) { Icon(Icons.Outlined.Edit, stringResource(R.string.alb_tema_editar)) } },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.volver)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
    }) { pad ->
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Tu álbum: cifras, calidad y los dos caminos para imprimir
            item {
                Tarjeta(stringResource(R.string.alb_tu_album)) {
                    Row(Modifier.fillMaxWidth()) {
                        Cifra("${resumen?.paginas ?: "…"}", stringResource(R.string.alb_paginas), Modifier.weight(1f))
                        Cifra("$nFotos", stringResource(R.string.alb_fotos_n), Modifier.weight(1f))
                        Cifra(if (formato == "VERTICAL") "21 × 28" else "21 × 21", "cm", Modifier.weight(1f))
                    }
                    if (nFotos < MIN_FOTOS) Aviso(stringResource(R.string.alb_min_fotos, MIN_FOTOS, nFotos))
                    resumen?.let { if (it.avisos > 0) { Aviso(stringResource(R.string.alb_calidad_mal, it.avisos)); Text(stringResource(R.string.alb_calidad_ayuda), style = MaterialTheme.typography.bodySmall) } else Text("✓ " + stringResource(R.string.alb_calidad_ok), style = MaterialTheme.typography.bodySmall) }
                    Button(onClick = { editorPaginas = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.alb_ed_btn))
                    }
                    OutlinedButton(onClick = { if (enCuaderno) onCuaderno(alc) else alcance.launch { preparando = true; visor = MotorAlbum.armar(ctx, vm.datos(ctx, alc), "revista")?.html; preparando = false } }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !preparando) {
                        Icon(Icons.Outlined.AutoStories, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(if (preparando) R.string.alb_preparando else R.string.alb_vista))
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Text(stringResource(R.string.alb_tu_t), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.alb_tu_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { alcance.launch { MotorAlbum.armar(ctx, vm.datos(ctx, alc), "imprimir")?.let { MotorAlbum.imprimir(ctx, it.html, vm.nombre(ctx, alc), formato == "VERTICAL") } } },
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.alb_pdf)) }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Text(stringResource(R.string.alb_pide_t), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.alb_pide_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilledTonalButton(onClick = {
                        when { nFotos < MIN_FOTOS -> android.widget.Toast.makeText(ctx, ctx.getString(R.string.alb_min_fotos, MIN_FOTOS, nFotos), android.widget.Toast.LENGTH_LONG).show()
                            !vm.conCuenta -> android.widget.Toast.makeText(ctx, R.string.alb_pedido_cuenta, android.widget.Toast.LENGTH_LONG).show()
                            else -> pedir = true }
                    }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Icon(Icons.Filled.Print, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.alb_pedir)) }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_formato)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(Triple("CUADRADO", R.string.alb_fo_cuadrado, R.string.alb_fo_cuadrado_d), Triple("VERTICAL", R.string.alb_fo_vertical, R.string.alb_fo_vertical_d)).forEach { (k, n, d) ->
                            Opcion(formato == k, Modifier.weight(1f), { vm.ponerCfg(alc, "fo", JsonPrimitive(k)) }) {
                                Box(Modifier.size(if (k == "VERTICAL") 27.dp else 34.dp, if (k == "VERTICAL") 36.dp else 34.dp).border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(3.dp)))
                                Text(stringResource(n), style = MaterialTheme.typography.titleSmall); Text(stringResource(d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_diseno)) {
                    DISENOS.chunked(2).forEach { fila ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            fila.forEach { (k, n, d) ->
                                Opcion(diseno == k, Modifier.weight(1f), { vm.ponerCfg(alc, "d", JsonPrimitive(k)) }) {
                                    Box(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(4.dp)).background(FONDO_DISENO[k] ?: Color.White).border(.5.dp, Color.Black.copy(alpha = .08f), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Landscape, null, tint = Color(0xFF7A8A7A))
                                    }
                                    Text(stringResource(n), style = MaterialTheme.typography.titleSmall); Text(stringResource(d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                    }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_portada)) {
                    CampoCfg(vm, alc, "ti", s("ti"), stringResource(R.string.alb_titulo), if (!esAnio) vm.nombre(ctx, alc) else stringResource(R.string.alb_titulo_def, "Tomás"))
                    CampoCfg(vm, alc, "su", s("su"), stringResource(R.string.alb_subtitulo), if (esAnio) alc else AlbumViewModel.rangoAnios(rs))
                    CampoCfg(vm, alc, "fr", s("fr"), stringResource(if (esViaje) R.string.alb_frase_viaje else R.string.alb_frase_anio), "")
                    CampoCfg(vm, alc, "ca", s("ca"), stringResource(R.string.alb_carta), stringResource(R.string.alb_carta_ph), lineas = 4)
                    CampoCfg(vm, alc, "fi", s("fi"), stringResource(R.string.alb_firma), stringResource(R.string.alb_firma_ph))
                    var mas by rememberSaveable { mutableStateOf(false) }
                    TextButton(onClick = { mas = !mas }) { Text(stringResource(R.string.alb_mas_textos)) }
                    if (mas) {
                        CampoCfg(vm, alc, "lema", s("lema"), stringResource(R.string.alb_lema), stringResource(R.string.alb_tx_lema))
                        CampoCfg(vm, alc, "mano", s("mano"), stringResource(R.string.alb_mano), stringResource(R.string.alb_tx_mano))
                        CampoCfg(vm, alc, "exp", s("exp"), stringResource(R.string.alb_enc_viaje), stringResource(R.string.alb_tx_expedicion))
                        CampoCfg(vm, alc, "res", s("res"), stringResource(R.string.alb_enc_resumen), stringResource(R.string.alb_tx_resumen))
                        CampoCfg(vm, alc, "lug", s("lug"), stringResource(R.string.alb_tit_resumen), if (esAnio) stringResource(R.string.alb_tx_lugares_anio, alc) else vm.nombre(ctx, alc))
                        Text(stringResource(R.string.alb_mas_textos_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val fotosTapa = rs.flatMap { it.fotos }.take(24)
                    if (fotosTapa.isNotEmpty()) {
                        Text(stringResource(R.string.alb_foto_portada), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { Seleccionable(s("tapa").isBlank(), { vm.ponerCfg(alc, "tapa", JsonPrimitive("")) }) { Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) { Icon(Icons.Outlined.Landscape, null); Text(stringResource(R.string.alb_montana), style = MaterialTheme.typography.labelSmall) } } }
                            items(fotosTapa, key = { "t" + it.r }) { f -> Seleccionable(s("tapa") == f.r, { vm.ponerCfg(alc, "tapa", JsonPrimitive(f.r)) }) { FotoAlbum(vm, f.r, Modifier.fillMaxSize()) } }
                        }
                    }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_entra)) {
                    if (esAnio) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.alb_incluir_pub, alc), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(cf["pub"]?.jsonPrimitive?.booleanOrNull != false, { vm.ponerCfg(alc, "pub", JsonPrimitive(it)) })
                    }
                    val pers = todos.flatMap { it.personas }.distinct()
                    if (pers.isNotEmpty()) {
                        Text(stringResource(R.string.alb_solo_de), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(s("per").isBlank(), { vm.ponerCfg(alc, "per", JsonPrimitive("")) }, { Text(stringResource(R.string.alb_todos)) })
                            pers.forEach { x -> FilterChip(s("per") == x, { vm.ponerCfg(alc, "per", JsonPrimitive(x)) }, { Text(x) }) }
                        }
                    }
                    Text(stringResource(R.string.alb_fechas), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoFecha(stringResource(R.string.alb_desde), s("de"), Modifier.weight(1f)) { vm.ponerCfg(alc, "de", JsonPrimitive(it)) }
                        CampoFecha(stringResource(R.string.alb_hasta_f), s("a"), Modifier.weight(1f)) { vm.ponerCfg(alc, "a", JsonPrimitive(it)) }
                    }
                    Text(stringResource(R.string.alb_cuenta, rs.size, rs.sumOf { it.fotos.size }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { editar = recuerdoNuevo(rs.firstOrNull()?.f?.let(LocalDate::parse) ?: anio.toIntOrNull()?.let { LocalDate.of(it, 1, 1) } ?: LocalDate.now()).copy(v = if (esViaje) alc.removePrefix("v:") else "") }) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_nuevo))
                    }
                    BotonImportar(alc, chico = true)
                }
            }
            // El contenido: cada recuerdo (y publicación) con su casilla; tocar una foto la saca o la vuelve a meter
            item {
                val ex = lista("ex"); val exf = lista("exf")
                val pubs = if (!esAnio || cf["pub"]?.jsonPrimitive?.booleanOrNull == false) emptyList() else ps
                if (rs.isNotEmpty() || pubs.isNotEmpty() || aps.isNotEmpty()) Tarjeta(stringResource(R.string.alb_contenido)) {
                    Text(stringResource(R.string.alb_contenido_d) + " " + stringResource(R.string.alb_orden_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // Recuerdos y publicaciones juntos, en el orden de las páginas
                    val entradas = (rs + aps).map { r -> r.id to r.f } + pubs.map { p -> "post:${p.id}" to Instant.ofEpochMilli(p.creadoEn).atZone(ZoneId.systemDefault()).toLocalDate().toString() }
                    val orden = lista("ord").toList()
                    val ids = AlbumViewModel.ordenar(entradas, orden, { it.first }, { it.second }).map { it.first }
                    if (orden.isNotEmpty()) TextButton(onClick = { vm.ponerCfg(alc, "ord", JsonArray(emptyList())) }) {
                        Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_orden_fecha))
                    }
                    fun mover(i: Int, d: Int) { val l = ids.toMutableList(); java.util.Collections.swap(l, i, i + d); vm.ponerCfg(alc, "ord", JsonArray(l.map { JsonPrimitive(it) })) }
                    ids.forEachIndexed { i, id ->
                        val subir = if (i > 0) ({ mover(i, -1) }) else null
                        val bajar = if (i < ids.size - 1) ({ mover(i, 1) }) else null
                        aps.firstOrNull { it.id == id }?.let { r ->
                            ItemContenido(r.id in ex, r.t.ifBlank { stringResource(R.string.alb_aporte) },
                                listOf(LocalDate.parse(r.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), if (r.p.isBlank()) stringResource(R.string.alb_tu_aporte) else stringResource(R.string.alb_aporte_de, r.p)).joinToString(" · "),
                                onIncluir = { vm.alternar(alc, "ex", r.id) }, onEditar = null, onSubir = subir, onBajar = bajar) {
                                r.fotos.forEach { f -> MiniFoto(f.r in exf, { vm.alternar(alc, "exf", f.r) }) { FotoAlbum(vm, f.r, Modifier.fillMaxSize()) } }
                            }
                        } ?: rs.firstOrNull { it.id == id }?.let { r ->
                            ItemContenido(r.id in ex, r.t.ifBlank { stringResource(OCASIONES.firstOrNull { it.first == r.o }?.second ?: R.string.alb_oc_otro) },
                                listOf(LocalDate.parse(r.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)), r.l, r.v).filter { it.isNotBlank() }.joinToString(" · "),
                                onIncluir = { vm.alternar(alc, "ex", r.id) }, onEditar = { editar = r }, onSubir = subir, onBajar = bajar) {
                                r.fotos.forEachIndexed { k, f ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        MiniFoto(f.r in exf, { vm.alternar(alc, "exf", f.r) }) { FotoAlbum(vm, f.r, Modifier.fillMaxSize()) }
                                        if (f.r !in exf) TextButton(onClick = { editarFoto = r to k }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                            Icon(Icons.Outlined.Edit, null, Modifier.size(14.dp)); Spacer(Modifier.width(3.dp)); Text(stringResource(R.string.ef_editar), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        } ?: pubs.firstOrNull { "post:${it.id}" == id }?.let { p ->
                            val propio = (cf["txt"] as? JsonObject)?.get("post:${p.id}") as? JsonObject
                            ItemContenido("post:${p.id}" in ex, (propio?.get("t")?.jsonPrimitive?.contentOrNull ?: p.metaTitulo).ifBlank { p.texto.take(60) }.ifBlank { stringResource(R.string.alb_publicacion) },
                                stringResource(R.string.alb_publicacion), onIncluir = { vm.alternar(alc, "ex", "post:${p.id}") }, onEditar = { textosPost = p }, onSubir = subir, onBajar = bajar) {
                                if (p.foto.isNotBlank()) MiniFoto(p.foto in exf, { vm.alternar(alc, "exf", p.foto) }) { AsyncImage(p.foto, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            }
                        }
                    }
                }
            }
            item { TarjetaCompartido(vm, alc, comps[alc]) }
            pedidos?.takeIf { it.isNotEmpty() }?.let { lista ->
                item {
                    Tarjeta(stringResource(R.string.alb_mis_pedidos)) {
                        lista.forEach { p ->
                            fun t(k: String) = p[k]?.jsonPrimitive?.contentOrNull.orEmpty()
                            Text(t("titulo"), style = MaterialTheme.typography.titleSmall)
                            Text("${EDICIONES.firstOrNull { it.first.first == t("edicion") }?.let { stringResource(it.first.second) } ?: t("edicion")} · ${t("copias")} · ${ESTADOS[t("estado")]?.let { stringResource(it) } ?: t("estado")}" +
                                (t("precio").toLongOrNull()?.let { " · " + pesos(it) } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (t("estado") == "COTIZADO" && t("pago_url").startsWith("https://")) {
                                Button(onClick = { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(t("pago_url")))) } }) {
                                    Icon(Icons.Filled.Lock, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_pagar) + (t("precio").toLongOrNull()?.let { " " + pesos(it) } ?: ""))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (editorPaginas) EditorPaginas(vm, alc, onHojear = { a -> if (enCuaderno) { editorPaginas = false; onCuaderno(a) } else alcance.launch { visor = MotorAlbum.armar(ctx, vm.datos(ctx, a), "revista")?.html } }) { editorPaginas = false }
    visor?.let { html -> VisorRevista(html) { visor = null } }
    if (pedir) HojaPedido(vm, alc, cf, resumen?.paginas ?: 2, formato) { pedir = false }
    editar?.let { HojaRecuerdo(vm, it) { editar = null } }
    editarFoto?.let { (r, k) -> r.fotos.getOrNull(k)?.let { f ->
        DialogoEncuadre(vm, f, onListo = { x -> vm.guardar(r.copy(fotos = r.fotos.toMutableList().also { it[k] = x }), r); editarFoto = null }, onCancelar = { editarFoto = null })
    } }
    textosPost?.let { p ->
        val propio = (cf["txt"] as? JsonObject)?.get("post:${p.id}") as? JsonObject
        var t by remember(p.id) { mutableStateOf(propio?.get("t")?.jsonPrimitive?.contentOrNull ?: p.metaTitulo) }
        var n by remember(p.id) { mutableStateOf(propio?.get("n")?.jsonPrimitive?.contentOrNull ?: p.texto) }
        val todosTxt = (cf["txt"] as? JsonObject) ?: JsonObject(emptyMap())
        AlertDialog(onDismissRequest = { textosPost = null }, title = { Text(stringResource(R.string.alb_txt_post_t)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.alb_txt_post_d), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(t, { t = it.take(120) }, label = { Text(stringResource(R.string.alb_titulo)) })
                OutlinedTextField(n, { n = it.take(600) }, label = { Text(stringResource(R.string.alb_texto)) }, minLines = 3)
            } },
            confirmButton = { TextButton(onClick = { vm.ponerCfg(alc, "txt", JsonObject(todosTxt + ("post:${p.id}" to buildJsonObject { put("t", t.trim()); put("n", n.trim()) }))); textosPost = null }) { Text(stringResource(R.string.alb_guardar)) } },
            dismissButton = { Row {
                TextButton(onClick = { vm.ponerCfg(alc, "txt", JsonObject(todosTxt - "post:${p.id}")); textosPost = null }) { Text(stringResource(R.string.alb_original)) }
                TextButton(onClick = { textosPost = null }) { Text(stringResource(R.string.cancelar)) }
            } })
    }
    if (cambiarTema) HojaTema(vm, alc, onListo = { cambiarTema = false }, onQuitado = { cambiarTema = false; onBack() })
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium); contenido()
    }
}
@Composable
private fun Cifra(valor: String, etiqueta: String, modifier: Modifier) {
    Column(modifier) { Text(valor, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary); Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}
@Composable
private fun Aviso(texto: String) {
    Row(verticalAlignment = Alignment.Top) { Icon(Icons.Outlined.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(6.dp)); Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
}
@Composable
private fun Opcion(sel: Boolean, modifier: Modifier, onClick: () -> Unit, contenido: @Composable () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { contenido() }
}
@Composable
private fun Seleccionable(sel: Boolean, onClick: () -> Unit, contenido: @Composable () -> Unit) {
    Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)).clickable(onClick = onClick)) { contenido() }
}
@Composable
private fun MiniFoto(fuera: Boolean, onClick: () -> Unit, contenido: @Composable () -> Unit) {
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxSize().alpha(if (fuera) .3f else 1f)) { contenido() }
        if (fuera) Icon(Icons.Filled.VisibilityOff, null, Modifier.align(Alignment.Center))
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemContenido(fuera: Boolean, titulo: String, sub: String, onIncluir: () -> Unit, onEditar: (() -> Unit)?,
                          onSubir: (() -> Unit)? = null, onBajar: (() -> Unit)? = null, fotos: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Flechas para cambiar el orden de las páginas
            Column {
                IconButton(onClick = { onSubir?.invoke() }, enabled = onSubir != null, modifier = Modifier.size(36.dp, 28.dp)) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.alb_subir)) }
                IconButton(onClick = { onBajar?.invoke() }, enabled = onBajar != null, modifier = Modifier.size(36.dp, 28.dp)) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.alb_bajar)) }
            }
            Checkbox(!fuera, { onIncluir() })
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, textDecoration = if (fuera) TextDecoration.LineThrough else null,
                    color = if (fuera) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            onEditar?.let { IconButton(onClick = it) { Icon(Icons.Outlined.Edit, stringResource(R.string.alb_editar)) } }
        }
        if (!fuera) FlowRow(Modifier.padding(start = 48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { fotos() }
    }
}
/** Un campo de la portada que se guarda solo, un momento después de dejar de escribir */
@Composable
private fun CampoCfg(vm: AlbumViewModel, alc: String, k: String, valor: String, etiqueta: String, ejemplo: String, lineas: Int = 1) {
    var texto by rememberSaveable(alc, k) { mutableStateOf(valor) }
    LaunchedEffect(texto) { if (texto != valor) { delay(700); vm.ponerCfg(alc, k, JsonPrimitive(texto.trim())) } }
    OutlinedTextField(texto, { texto = it.take(if (k == "ca") 1500 else 120) }, Modifier.fillMaxWidth(), label = { Text(etiqueta) },
        placeholder = { if (ejemplo.isNotBlank()) Text(ejemplo) }, minLines = lineas, singleLine = lineas == 1)
}

/* ======================================================================== Vista previa tipo revista */
@Composable
fun VisorRevista(html: String, onCerrar: () -> Unit) {
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF2A2623))) {
            AndroidView({ c -> MotorAlbum.vista(c).also { it.webViewClient = WebViewClient(); it.loadDataWithBaseURL("file:///android_asset/album/", html, "text/html", "utf-8", null) } },
                Modifier.fillMaxSize(), onRelease = { it.destroy() })
            IconButton(onClick = onCerrar, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp).size(48.dp).clip(CircleShape).background(Color(0xB32A2623))) {
                Icon(Icons.Filled.Close, stringResource(R.string.alb_cerrar), tint = Color(0xFFEFE6D3))
            }
        }
    }
}

/* ======================================================================== Pedir impreso */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaPedido(vm: AlbumViewModel, alc: String, cf: JsonObject, paginas: Int, formato: String, onCerrar: () -> Unit) {
    val ctx = LocalContext.current; val alcance = rememberCoroutineScope()
    var edicion by remember { mutableStateOf("CUMBRE") }
    var papel by remember { mutableStateOf("MATE") }
    var copias by remember { mutableStateOf("1") }
    var nombre by remember { mutableStateOf(vm.nombre.value) }
    var tel by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var acepto by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val precios by vm.precios.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargarPrecios() }
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.alb_pedir_t), style = MaterialTheme.typography.titleLarge)
            Text("$paginas ${stringResource(R.string.alb_paginas)} · ${if (formato == "VERTICAL") "21 × 28" else "21 × 21"} cm. " + stringResource(R.string.alb_pedir_d), style = MaterialTheme.typography.bodySmall)
            EDICIONES.forEach { (e, papeles) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, if (edicion == e.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { edicion = e.first; if (papel !in papeles) papel = papeles.first() }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(edicion == e.first, { edicion = e.first; if (papel !in papeles) papel = papeles.first() })
                    Column { Text(stringResource(e.second), style = MaterialTheme.typography.titleSmall); Text(stringResource(e.third), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Text(stringResource(R.string.alb_papel), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { EDICIONES.first { it.first.first == edicion }.second.forEach { k -> FilterChip(papel == k, { papel = k }, { Text(stringResource(PAPELES.getValue(k))) }) } }
            OutlinedTextField(copias, { copias = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.alb_copias)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            Text(stringResource(R.string.alb_descuento), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // El precio estimado (o «por confirmar» mientras no haya cotización)
            val n = (copias.toIntOrNull() ?: 1).coerceIn(1, 20)
            val pr = remember(precios, edicion, n) { vm.precio(edicion, formato, paginas.coerceAtLeast(2), n) }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(pr?.let { pesos(it.first) } ?: stringResource(R.string.alb_precio_confirmar), style = MaterialTheme.typography.titleMedium)
                    Text(if (pr == null) stringResource(R.string.alb_precio_confirmar_d) else stringResource(R.string.alb_precio_estimado, n) + if (pr.second > 0) " " + stringResource(R.string.alb_precio_envio, pesos(pr.second)) else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedTextField(nombre, { nombre = it.take(120) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_nombre)) }, singleLine = true)
            OutlinedTextField(tel, { tel = it.take(30); error = null }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_whatsapp)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
            OutlinedTextField(ciudad, { ciudad = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_ciudad)) }, singleLine = true)
            OutlinedTextField(notas, { notas = it.take(600) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_notas)) }, minLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(acepto, { acepto = it }); Text(stringResource(R.string.alb_acepto), style = MaterialTheme.typography.bodyMedium) }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancelar)) }
                Button(enabled = acepto && !enviando && nombre.isNotBlank() && ciudad.isNotBlank(), onClick = {
                    if (tel.filter(Char::isDigit).length < 7) { error = R.string.alb_tel_error; return@Button }
                    enviando = true
                    alcance.launch {
                        val esViaje = alc.startsWith("v:")
                        val fila = buildJsonObject {
                            put("titulo", (cf["ti"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: vm.nombre(ctx, alc)).take(140)); put("alcance", alc.take(140))
                            put("diseno", cf["d"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: if (esViaje) "EXPEDICION" else "ANTIGUO"); put("formato", formato)
                            put("edicion", edicion); put("papel", papel); put("paginas", paginas.coerceAtLeast(2)); put("copias", (copias.toIntOrNull() ?: 1).coerceIn(1, 20))
                            put("nombre", nombre.trim()); put("telefono", tel.trim()); put("ciudad", ciudad.trim()); if (notas.isNotBlank()) put("notas", notas.trim())
                        }
                        val ok = vm.pedir(fila); enviando = false
                        if (ok) { android.widget.Toast.makeText(ctx, R.string.alb_pedido_ok, android.widget.Toast.LENGTH_LONG).show(); onCerrar() } else error = R.string.alb_pedido_error
                    }
                }) { Text(stringResource(R.string.alb_enviar)) }
            }
        }
    }
}

/* ======================================================================== Mis álbumes */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisAlbumesScreen(onAbrir: (String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val vm = rutaViewModel { AlbumViewModel(it) }
    val todos by vm.recuerdos.collectAsStateWithLifecycle()
    val cfgs by vm.cfgs.collectAsStateWithLifecycle()
    var crear by remember { mutableStateOf(false) }
    var nuevo by remember { mutableStateOf<Recuerdo?>(null) }
    val mios by vm.mios.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargarMios() }
    var aportar by remember { mutableStateOf<JsonObject?>(null) }
    var unirse by remember { mutableStateOf(false) }
    @Composable fun Fila(alc: String, icono: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, sub: String) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).clickable { onAbrir(alc) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) { Icon(icono, null, tint = MaterialTheme.colorScheme.primary) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(titulo, style = MaterialTheme.typography.titleSmall); Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    fun cuenta(rs: List<Recuerdo>) = ctx.getString(R.string.alb_cuenta, rs.size, rs.sumOf { it.fotos.size })
    Scaffold(topBar = {
        TopAppBar(title = { Column { Text(stringResource(R.string.alb_mis)); Text(stringResource(R.string.alb_mis_sub), style = MaterialTheme.typography.bodySmall) } },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.volver)) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent))
    }) { pad ->
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { AvisosAlbumTarjetas(vm, onAbrir) { nuevo = recuerdoNuevo() } }
            item {
                Tarjeta(stringResource(R.string.alb_por_tema)) {
                    Text(stringResource(R.string.alb_por_tema_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val ts = cfgs.filter { (k, v) -> k.startsWith("t:") && v["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty().isNotBlank() }.keys.sorted()
                    if (ts.isEmpty()) Text(stringResource(R.string.alb_sin_temas), style = MaterialTheme.typography.bodySmall)
                    ts.forEach { alc -> Fila(alc, Icons.Outlined.AutoStories, vm.nombre(ctx, alc), cuenta(vm.delAlcance(alc, todos, cfgs))) }
                    FilledTonalButton(onClick = { crear = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_crear)) }
                }
            }
            if (vm.conCuenta) item {
                Tarjeta(stringResource(R.string.alb_compartidos_conmigo)) {
                    val ms = mios.orEmpty()
                    if (ms.isEmpty()) Text(stringResource(R.string.alb_compartidos_vacio), style = MaterialTheme.typography.bodySmall)
                    ms.forEach { x ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).clickable { aportar = x }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Share, null, tint = MaterialTheme.colorScheme.primary) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(x["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty(), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.alb_album_de, x["dueno"]?.jsonPrimitive?.contentOrNull.orEmpty()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    TextButton(onClick = { unirse = true }) { Icon(Icons.Filled.Link, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_unirme)) }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_viajes)) {
                    val vs = todos.map { it.v }.filter { it.isNotBlank() }.distinct()
                    if (vs.isEmpty()) Text(stringResource(R.string.alb_sin_viajes), style = MaterialTheme.typography.bodySmall)
                    vs.forEach { v -> val rs = vm.delAlcance("v:$v", todos, cfgs); Fila("v:$v", Icons.Filled.Flight, v, "${AlbumViewModel.rangoAnios(rs)} · ${cuenta(rs)}") }
                }
            }
            item {
                Tarjeta(stringResource(R.string.alb_por_anio)) {
                    todos.map { it.f.take(4) }.distinct().sortedDescending().forEach { a -> Fila(a, Icons.Outlined.Landscape, stringResource(R.string.alb_armar_t, a), cuenta(vm.delAlcance(a, todos, cfgs))) }
                    OutlinedButton(onClick = { nuevo = recuerdoNuevo() }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_nuevo)) }
                    BotonImportar("", chico = true)
                }
            }
            item {
                val m by vm.avisosCrudos.collectAsStateWithLifecycle()
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.alb_avisos), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.alb_avisos_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(m["alb-avisos"] != "no", { vm.avisosActivos(it) })
                }
            }
        }
    }
    if (crear) HojaTema(vm, null, onListo = { id -> crear = false; if (id != null) onAbrir(id) }, onQuitado = { crear = false })
    aportar?.let { x -> HojaAportes(vm, x) { aportar = null } }
    if (unirse) DialogoUnirse(vm, onListo = { id -> unirse = false; id?.let { i -> vm.mios.value?.firstOrNull { it["id"]?.jsonPrimitive?.contentOrNull == i }?.let { aportar = it } } }, onCancelar = { unirse = false })
    nuevo?.let { HojaRecuerdo(vm, it) { nuevo = null } }
}

/** Crear (o cambiar) un álbum por tema: su nombre y qué recuerdos reúne */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaTema(vm: AlbumViewModel, alc: String?, onListo: (String?) -> Unit, onQuitado: () -> Unit) {
    val c = alc?.let { vm.cfg(it) } ?: JsonObject(emptyMap())
    fun s(k: String) = c[k]?.jsonPrimitive?.contentOrNull.orEmpty()
    var nombre by remember { mutableStateOf(s("nombre")) }
    var oc by remember { mutableStateOf(s("oc")) }
    var per by remember { mutableStateOf(s("per")) }
    var vi by remember { mutableStateOf(s("vi")) }
    var ad by remember { mutableStateOf(s("ad")) }
    var ah by remember { mutableStateOf(s("ah")) }
    val todos = vm.recuerdos.value
    ModalBottomSheet(onDismissRequest = { onListo(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(if (alc == null) R.string.alb_tema_nuevo else R.string.alb_tema_editar), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.alb_tema_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(nombre, { nombre = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_tema_nombre)) }, placeholder = { Text(stringResource(R.string.alb_tema_nombre_ph)) }, singleLine = true)
            Text(stringResource(R.string.alb_ocasion), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(oc.isBlank(), { oc = "" }, { Text(stringResource(R.string.alb_todos)) })
                OCASIONES.filter { it.first.isNotBlank() }.forEach { (k, n) -> FilterChip(oc == k, { oc = k }, { Text(stringResource(n)) }) }
            }
            OutlinedTextField(per, { per = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_quien)) }, placeholder = { Text(stringResource(R.string.alb_quien_ph)) }, singleLine = true)
            val ps = todos.flatMap { it.personas }.distinct().filter { it != per }
            if (ps.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { ps.forEach { x -> FilterChip(false, { per = x }, { Text(x) }) } }
            OutlinedTextField(vi, { vi = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_viaje)) }, placeholder = { Text(stringResource(R.string.alb_viaje_ph)) }, singleLine = true)
            val vs = todos.map { it.v }.filter { it.isNotBlank() && it != vi }.distinct()
            if (vs.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { vs.forEach { x -> FilterChip(false, { vi = x }, { Text(x) }) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(ad, { ad = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), label = { Text(stringResource(R.string.alb_anio_desde)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(ah, { ah = it.filter(Char::isDigit).take(4) }, Modifier.weight(1f), label = { Text(stringResource(R.string.alb_anio_hasta)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (alc != null) TextButton(onClick = { vm.quitarTema(alc); onQuitado() }) { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.alb_quitar)) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onListo(null) }) { Text(stringResource(R.string.cancelar)) }
                Button(enabled = nombre.isNotBlank(), onClick = { onListo(vm.crearTema(mapOf("nombre" to nombre, "oc" to oc, "per" to per, "vi" to vi, "ad" to ad, "ah" to ah), alc)) }) {
                    Text(stringResource(if (alc == null) R.string.alb_crear else R.string.alb_guardar))
                }
            }
        }
    }
}

/* ======================================================================== Editor de fotos */
/** Los filtros del editor (los mismos nombres que el motor del álbum, assets/album/album.js). */
val FILTROS_ALB = listOf("", "pelicula", "calido", "fresco", "suave", "vivo", "byn", "sepia", "noche")

/**
 * La edición como matriz de color, para ver la foto como saldrá en el álbum (el motor usa los mismos filtros de CSS).
 * Cada paso es una matriz 4×5 de Android: brillo, contraste, saturación, sepia y un toque frío o cálido.
 */
fun matrizEdicion(f: FotoAlb): androidx.compose.ui.graphics.ColorMatrix {
    val m = androidx.compose.ui.graphics.ColorMatrix()
    fun por(o: FloatArray) { m.timesAssign(androidx.compose.ui.graphics.ColorMatrix(o)) }
    fun brillo(b: Float) = por(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
    fun contraste(c: Float) { val t = 127.5f * (1 - c); por(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)) }
    fun saturar(s: Float) { m.timesAssign(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(s) }) }
    fun sepia(a: Float) { val k = 1 - a; por(floatArrayOf(.393f * a + k, .769f * a, .189f * a, 0f, 0f, .349f * a, .686f * a + k, .168f * a, 0f, 0f, .272f * a, .534f * a, .131f * a + k, 0f, 0f, 0f, 0f, 0f, 1f, 0f)) }
    fun frio(a: Float) = por(floatArrayOf(1 - a * .5f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1 + a * .6f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
    when (f.fl) {
        "pelicula" -> { contraste(1.06f); saturar(.82f); sepia(.14f); brillo(1.02f) }
        "byn" -> { saturar(0f); contraste(1.12f) }
        "calido" -> { sepia(.22f); saturar(1.12f); brillo(1.02f) }
        "fresco" -> { saturar(.9f); frio(.1f); brillo(1.04f) }
        "suave" -> { contraste(.88f); brillo(1.07f); saturar(.88f) }
        "vivo" -> { saturar(1.3f); contraste(1.08f) }
        "sepia" -> { sepia(.75f); contraste(.95f); brillo(1.02f) }
        "noche" -> { saturar(.65f); contraste(1.15f); brillo(.92f) }
    }
    if (f.br != 0) brillo(1 + f.br / 100f)
    if (f.ct != 0) contraste(1 + f.ct / 100f)
    if (f.sa != 0) saturar(1 + f.sa / 100f)
    if (f.ca > 0) { sepia(f.ca / 160f); saturar(1 + f.ca / 300f) }
    if (f.ca < 0) frio(-f.ca / 100f)
    return m
}

/** Una foto recortada como en el álbum: el encuadre, acercar alrededor del punto importante y voltear. */
@Composable
fun FotoEditada(archivo: File?, f: FotoAlb, modifier: Modifier = Modifier) {
    val fx = (f.fx ?: 50) / 100f; val fy = (f.fy ?: 50) / 100f; val z = f.z / 100f
    Box(modifier.clip(RoundedCornerShape(6.dp))) {
        archivo?.let {
            AsyncImage(it, null, Modifier.fillMaxSize().graphicsLayer {
                scaleX = z * (if (f.vo) -1 else 1); scaleY = z
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (f.vo) 1 - fx else fx, fy)
            }, contentScale = ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(fx * 2 - 1, fy * 2 - 1),
                colorFilter = if (f.editada) androidx.compose.ui.graphics.ColorFilter.colorMatrix(matrizEdicion(f)) else null)
        }
    }
}

/**
 * El editor de cada foto (igual que la web): tocar o arrastrar la parte más importante, acercar, voltear, un filtro y los
 * ajustes de brillo, contraste, saturación y calidez. Las vistas muestran cómo se recorta en el álbum.
 */
@Composable
fun DialogoEncuadre(vm: AlbumViewModel, f: FotoAlb, onListo: (FotoAlb) -> Unit, onCancelar: () -> Unit) {
    var e by remember { mutableStateOf(f.copy(fx = f.fx ?: 50, fy = f.fy ?: 50)) }
    val archivo by produceState<File?>(null, f.r) { value = vm.asegurar(f.r) }
    val cs = MaterialTheme.colorScheme
    AlertDialog(onDismissRequest = onCancelar, title = { Text(stringResource(R.string.alb_ed_t)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val prop = if (f.w > 0 && f.h > 0) f.w.toFloat() / f.h else 1f
                Box(Modifier.fillMaxWidth().heightIn(max = 300.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.aspectRatio(prop, matchHeightConstraintsFirst = prop < 1f).clip(RoundedCornerShape(8.dp))
                        .pointerInput(e.vo) {
                            fun poner(o: androidx.compose.ui.geometry.Offset) {
                                var x = (o.x / size.width).coerceIn(0f, 1f); if (e.vo) x = 1 - x
                                e = e.copy(fx = (x * 100).roundToInt(), fy = (o.y / size.height * 100).roundToInt().coerceIn(0, 100))
                            }
                            awaitEachGesture { val d = awaitFirstDown(); poner(d.position); do { val ev = awaitPointerEvent(); ev.changes.firstOrNull()?.let { if (it.pressed) { poner(it.position); it.consume() } } } while (ev.changes.any { it.pressed }) }
                        }) {
                        archivo?.let { AsyncImage(it, null, Modifier.fillMaxSize().graphicsLayer { scaleX = if (e.vo) -1f else 1f }, contentScale = ContentScale.Fit,
                            colorFilter = if (e.editada) androidx.compose.ui.graphics.ColorFilter.colorMatrix(matrizEdicion(e)) else null) }
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                            val px = (e.fx ?: 50) / 100f
                            Box(Modifier.offset(x = maxWidth * (if (e.vo) 1 - px else px) - 16.dp, y = maxHeight * ((e.fy ?: 50) / 100f) - 16.dp).size(32.dp).clip(CircleShape)
                                .border(3.dp, Color.White, CircleShape).border(5.dp, cs.primary.copy(alpha = .6f), CircleShape))
                        }
                    }
                }
                Text(stringResource(R.string.alb_ed_d), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    listOf(1f, 1.5f, .75f).forEach { r -> FotoEditada(archivo, e, Modifier.height(60.dp).aspectRatio(r).background(cs.surfaceVariant)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.alb_ed_acercar) + " ${e.z} %", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(110.dp))
                    androidx.compose.material3.Slider(e.z.toFloat(), { e = e.copy(z = (it / 5).roundToInt() * 5) }, valueRange = 100f..300f, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(e.vo, { e = e.copy(vo = !e.vo) }, label = { Text(stringResource(R.string.alb_ed_voltear)) },
                        leadingIcon = { Icon(Icons.Filled.Flip, null, Modifier.size(18.dp)) })
                    // Mejorar: el mismo ajuste que la web (un poco más de luz, contraste, color y calidez)
                    androidx.compose.material3.AssistChip({ e = e.copy(br = 6, ct = 12, sa = 14, ca = 4) }, label = { Text(stringResource(R.string.alb_ed_mejorar)) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp)) })
                }
                Text(stringResource(R.string.alb_ed_filtro), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FILTROS_ALB.forEach { k ->
                        val sel = e.fl == k
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clip(RoundedCornerShape(10.dp)).clickable { e = e.copy(fl = k) }
                            .semantics { selected = sel; role = androidx.compose.ui.semantics.Role.RadioButton }) {
                            FotoEditada(archivo, FotoAlb(f.r, f.w, f.h, e.fx, e.fy, fl = k), Modifier.size(64.dp).border(2.dp, if (sel) cs.primary else Color.Transparent, RoundedCornerShape(6.dp)))
                            val ctx = LocalContext.current
                            Text(stringResource(ctx.resources.getIdentifier("alb_fl_$k", "string", ctx.packageName).takeIf { it != 0 } ?: R.string.alb_fl_),
                                style = MaterialTheme.typography.labelSmall, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                        }
                    }
                }
                Text(stringResource(R.string.alb_ed_ajustes), style = MaterialTheme.typography.titleSmall)
                listOf(R.string.alb_ed_brillo to e.br, R.string.alb_ed_contraste to e.ct, R.string.alb_ed_saturacion to e.sa, R.string.alb_ed_calidez to e.ca).forEachIndexed { i, (t, v) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(t) + " " + (if (v > 0) "+$v" else "$v"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(110.dp))
                        androidx.compose.material3.Slider(v.toFloat(), { n -> val x = n.roundToInt(); e = when (i) { 0 -> e.copy(br = x); 1 -> e.copy(ct = x); 2 -> e.copy(sa = x); else -> e.copy(ca = x) } },
                            valueRange = -50f..50f, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onListo(if (e.fx == 50 && e.fy == 50) e.copy(fx = null, fy = null) else e) }) { Text(stringResource(R.string.alb_listo)) } },
        dismissButton = { Row {
            TextButton(onClick = { onListo(f.sinEdicion()) }) { Text(stringResource(R.string.alb_ed_original)) }
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
        } })
}

/* ======================================================================== Importar varias fotos */
/** Botón que abre la galería, agrupa las fotos por día (fecha de la foto) y crea un recuerdo por día */
@Composable
fun BotonImportar(alc: String, chico: Boolean = false) {
    val vm = rutaViewModel { AlbumViewModel(it) }
    var elegidas by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(100)) { elegidas = it }
    val abrir = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    if (chico) TextButton(onClick = abrir) { Icon(Icons.Outlined.Collections, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_importar)) }
    else OutlinedButton(onClick = abrir) { Icon(Icons.Outlined.Collections, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_importar)) }
    if (elegidas.isNotEmpty()) HojaImportar(vm, elegidas, alc) { elegidas = emptyList() }
}

private class GrupoImp(val f: String, val fotos: List<AlbumViewModel.DatoFoto>) {
    var si by mutableStateOf(true); var t by mutableStateOf(""); var l by mutableStateOf("")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HojaImportar(vm: AlbumViewModel, uris: List<Uri>, alc: String, onCerrar: () -> Unit) {
    val ctx = LocalContext.current; val alcance = rememberCoroutineScope()
    val pre = remember(alc) { vm.cfg(alc) }
    var v by remember { mutableStateOf(if (alc.startsWith("v:")) alc.removePrefix("v:") else if (alc.startsWith("t:")) pre["vi"]?.jsonPrimitive?.contentOrNull.orEmpty() else "") }
    var o by remember { mutableStateOf(if (alc.startsWith("t:")) pre["oc"]?.jsonPrimitive?.contentOrNull.orEmpty() else "") }
    var grupos by remember { mutableStateOf<List<GrupoImp>?>(null) }
    var progreso by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val sinFecha = grupos?.sumOf { g -> g.fotos.count { it.deArchivo } } ?: 0
    LaunchedEffect(uris) {
        val datos = uris.map { vm.leerFoto(it) }
        val gs = datos.groupBy { it.f }.toSortedMap().map { (f, xs) -> GrupoImp(f, xs) }
        grupos = gs
        gs.forEach { g -> g.fotos.firstOrNull { it.lat != null && it.lon != null }?.let { x -> val n = vm.lugar(x.lat!!, x.lon!!); if (g.l.isBlank()) g.l = n } }
    }
    ModalBottomSheet(onDismissRequest = { if (progreso == null) onCerrar() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.alb_importar_t), style = MaterialTheme.typography.titleLarge)
            val gs = grupos
            if (gs == null) {
                Row(verticalAlignment = Alignment.CenterVertically) { androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.alb_importar_leyendo, uris.size)) }
                return@Column
            }
            Text(stringResource(R.string.alb_importar_d, uris.size, gs.size) + if (sinFecha > 0) " " + stringResource(R.string.alb_importar_sin_fecha, sinFecha) else "",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(v, { v = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_importar_viaje)) }, placeholder = { Text(stringResource(R.string.alb_viaje_ph)) }, singleLine = true)
            Text(stringResource(R.string.alb_importar_tema), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { OCASIONES.forEach { (k, n) -> FilterChip(o == k, { o = k }, { Text(stringResource(n)) }) } }
            gs.forEach { g ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(g.si, { g.si = it })
                            Column {
                                Text(LocalDate.parse(g.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.alb_importar_n, g.fotos.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (g.si) {
                            OutlinedTextField(g.t, { g.t = it.take(120) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_que)) }, singleLine = true)
                            OutlinedTextField(g.l, { g.l = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_lugar)) }, placeholder = { Text(stringResource(R.string.alb_lugar_ph)) }, singleLine = true)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(g.fotos, key = { it.uri.toString() }) { x -> AsyncImage(x.uri, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }
                            }
                        }
                    }
                }
            }
            if (gs.any { g -> g.fotos.any { it.lat != null } }) Text(stringResource(R.string.alb_importar_gps), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            progreso?.let { (a, b) -> LinearProgressIndicator(progress = { a / b.toFloat() }, modifier = Modifier.fillMaxWidth()); Text(stringResource(R.string.alb_importar_subiendo, a, b), style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onCerrar, enabled = progreso == null) { Text(stringResource(R.string.cancelar)) }
                val elegidos = gs.filter { it.si }
                Button(onClick = {
                    val total = elegidos.sumOf { it.fotos.size }; progreso = 0 to total
                    alcance.launch {
                        var hechas = 0; var fallidas = 0
                        elegidos.forEach { g ->
                            val fotos = g.fotos.mapNotNull { x -> vm.subirFoto(x.uri).also { hechas++; progreso = hechas to total; if (it == null) fallidas++ } }
                            if (fotos.isNotEmpty()) {
                                vm.guardar(recuerdoNuevo(LocalDate.parse(g.f)).copy(id = "${System.currentTimeMillis()}${(100..999).random()}", t = g.t.trim(), l = g.l.trim(), v = v.trim(), o = o, fotos = fotos, c = System.currentTimeMillis()), null)
                            }
                        }
                        android.widget.Toast.makeText(ctx, ctx.getString(R.string.alb_importar_listo, elegidos.size, total - fallidas), android.widget.Toast.LENGTH_LONG).show()
                        progreso = null; onCerrar()
                    }
                }, enabled = progreso == null && elegidos.isNotEmpty()) { Text(stringResource(R.string.alb_importar_crear, elegidos.size)) }
            }
        }
    }
}

/* ======================================================================== Álbum compartido */
/** En el armador: crear el enlace privado para la familia, compartirlo, apagarlo y ver quién aporta */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaCompartido(vm: AlbumViewModel, alc: String, x: AlbumViewModel.Compartido?) {
    val ctx = LocalContext.current
    Tarjeta(stringResource(R.string.alb_compartido)) {
        when {
            !vm.conCuenta -> Text(stringResource(R.string.alb_compartido_cuenta), style = MaterialTheme.typography.bodySmall)
            x == null -> Text(stringResource(R.string.alb_cargando), style = MaterialTheme.typography.bodySmall)
            x.fila == null -> {
                Text(stringResource(R.string.alb_compartido_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { vm.crearCompartido(ctx, alc) }) { Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_compartido_crear)) }
            }
            else -> {
                val f = x.fila; val activo = f["activo"]?.jsonPrimitive?.booleanOrNull != false
                val url = "https://suroute.com/?album=" + f["token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val nombre = f["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (activo) {
                    Text(stringResource(R.string.alb_compartido_activo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(android.content.Intent.EXTRA_TEXT, ctx.getString(R.string.alb_compartido_msj, nombre, url)), null))
                        }) { Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_compartido_enviar)) }
                        OutlinedButton(onClick = { vm.activoCompartido(alc, false) }) { Icon(Icons.Filled.Lock, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_compartido_apagar)) }
                    }
                } else {
                    Text(stringResource(R.string.alb_compartido_apagado), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { vm.activoCompartido(alc, true) }) { Text(stringResource(R.string.alb_compartido_encender)) }
                }
                Text(if (x.gente.isEmpty()) stringResource(R.string.alb_compartido_nadie) else stringResource(R.string.alb_compartido_aportan, x.gente.size), style = MaterialTheme.typography.labelLarge)
                x.gente.forEach { g ->
                    val uid = g["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(g["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.alb_n_aportes, x.aportes.count { it["autor"]?.jsonPrimitive?.contentOrNull == uid }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { vm.quitarAportante(alc, uid) }) { Text(stringResource(R.string.alb_quitar)) }
                    }
                }
            }
        }
    }
}

/** Pegar el enlace que te mandaron para aportar a un álbum */
@Composable
private fun DialogoUnirse(vm: AlbumViewModel, onListo: (String?) -> Unit, onCancelar: () -> Unit) {
    val alcance = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onCancelar, title = { Text(stringResource(R.string.alb_unirme)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.alb_unirme_d), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(texto, { texto = it; error = false }, Modifier.fillMaxWidth(), placeholder = { Text("https://suroute.com/?album=…") }, singleLine = true, isError = error)
            if (error) Text(stringResource(R.string.alb_unirme_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { TextButton(onClick = { alcance.launch { vm.unirse(texto).onSuccess { onListo(it) }.onFailure { error = true } } }) { Text(stringResource(R.string.alb_listo)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } })
}

/** Lo que aporto a un álbum ajeno: mis aportes y el botón para sumar uno */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HojaAportes(vm: AlbumViewModel, alb: JsonObject, onCerrar: () -> Unit) {
    val ctx = LocalContext.current; val alcance = rememberCoroutineScope()
    val id = alb["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val dueno = alb["dueno"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val activo = alb["activo"]?.jsonPrimitive?.booleanOrNull != false
    val todos by vm.misAportes.collectAsStateWithLifecycle()
    LaunchedEffect(id) { vm.cargarMisAportes(id) }
    var nuevo by remember { mutableStateOf(false) }
    var t by remember { mutableStateOf("") }; var l by remember { mutableStateOf("") }; var n by remember { mutableStateOf("") }
    var f by remember { mutableStateOf(LocalDate.now().toString()) }
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var enviando by remember { mutableStateOf(false) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { if (it.isNotEmpty()) uris = it }
    ModalBottomSheet(onDismissRequest = { if (!enviando) onCerrar() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(alb["nombre"]?.jsonPrimitive?.contentOrNull.orEmpty(), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.alb_aportes_d, dueno), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val mis = todos[id]
            if (mis == null) Text(stringResource(R.string.alb_cargando), style = MaterialTheme.typography.bodySmall)
            else if (mis.isEmpty() && !nuevo) Text(stringResource(R.string.alb_aportes_vacio), style = MaterialTheme.typography.bodySmall)
            mis?.forEach { a ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(a["titulo"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: stringResource(R.string.alb_aporte), style = MaterialTheme.typography.titleSmall)
                        Text(LocalDate.parse(a["fecha"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) + " · " +
                            stringResource(R.string.alb_importar_n, (a["fotos"] as? JsonArray)?.size ?: 0), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { vm.borrarAporte(id, a) }) { Text(stringResource(R.string.alb_quitar)) }
                }
            }
            if (!activo) Text(stringResource(R.string.alb_aportes_apagado, dueno), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            else if (!nuevo) Button(onClick = { nuevo = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_aportar)) }
            else {
                OutlinedTextField(t, { t = it.take(120) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_que)) }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoFecha(stringResource(R.string.alb_fecha), f, Modifier.weight(1f)) { if (it.isNotBlank()) f = it }
                    OutlinedTextField(l, { l = it.take(60) }, Modifier.weight(1f), label = { Text(stringResource(R.string.alb_lugar)) }, singleLine = true)
                }
                OutlinedTextField(n, { n = it.take(600) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.alb_nota)) }, minLines = 2)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(uris, key = { it.toString() }) { u -> AsyncImage(u, null, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) } }
                OutlinedButton(onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !enviando) {
                    Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.alb_galeria))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    if (enviando) androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    TextButton(onClick = { nuevo = false; uris = emptyList() }, enabled = !enviando) { Text(stringResource(R.string.cancelar)) }
                    Button(onClick = {
                        enviando = true
                        alcance.launch {
                            val ok = vm.aportar(id, f, t.trim(), l.trim(), n.trim(), uris); enviando = false
                            android.widget.Toast.makeText(ctx, ctx.getString(if (ok) R.string.alb_aporte_ok else R.string.alb_aporte_error), android.widget.Toast.LENGTH_LONG).show()
                            if (ok) { nuevo = false; t = ""; l = ""; n = ""; uris = emptyList() }
                        }
                    }, enabled = !enviando && uris.isNotEmpty()) { Text(stringResource(R.string.alb_enviar)) }
                }
            }
            TextButton(onClick = { vm.salir(id); onCerrar() }) { Text(stringResource(R.string.alb_salir), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/* ======================================================================== Avisos a tiempo */
/** Los avisos del álbum dentro de la app (los mismos de la notificación), con «Ahora no» */
@Composable
fun AvisosAlbumTarjetas(vm: AlbumViewModel, onArmar: (String) -> Unit, onNuevo: (String) -> Unit) {
    val ctx = LocalContext.current
    val m by vm.avisosCrudos.collectAsStateWithLifecycle()
    val avs = remember(m) { com.rutaalacima.app.notificaciones.AvisosAlbum.calcular(ctx, m) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        avs.forEach { a ->
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = .55f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(a.titulo, style = MaterialTheme.typography.titleSmall)
                    Text(a.texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val (txt, accion) = when {
                            a.k.startsWith("dic-") -> R.string.alb_av_armar to { onArmar(a.k.removePrefix("dic-")) }
                            a.k.startsWith("via-") -> R.string.alb_av_armar to { onArmar("v:" + a.k.removePrefix("via-")) }
                            else -> R.string.alb_nuevo to { onNuevo(LocalDate.now().toString()) }
                        }
                        Button(onClick = accion) { Text(stringResource(txt)) }
                        TextButton(onClick = { vm.avisoVisto(a.k) }) { Text(stringResource(R.string.alb_av_ahora_no)) }
                    }
                }
            }
        }
    }
}

/** Pesos colombianos sin decimales: $213.000 */
fun pesos(n: Long): String = "$" + java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("es-CO")).format(n)
