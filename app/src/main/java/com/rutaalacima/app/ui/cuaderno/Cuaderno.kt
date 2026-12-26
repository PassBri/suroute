package com.rutaalacima.app.ui.cuaderno

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.data.local.diasMarcados
import com.rutaalacima.app.domain.model.Mandala
import com.rutaalacima.app.domain.model.MetodoCima
import com.rutaalacima.app.ui.album.AlbumViewModel
import com.rutaalacima.app.ui.album.DialogoEncuadre
import com.rutaalacima.app.ui.album.PagAlb
import com.rutaalacima.app.ui.album.HojaRecuerdo
import com.rutaalacima.app.ui.album.Recuerdo
import com.rutaalacima.app.ui.album.recuerdoNuevo
import com.rutaalacima.app.ui.components.rutaViewModel
import com.rutaalacima.app.ui.ruta.avanceCamp
import com.rutaalacima.app.ui.vision.nombreCodigo
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.rutaalacima.app.data.local.ids
import com.rutaalacima.app.ui.planner.conHora
import com.rutaalacima.app.ui.planner.horarioMapa
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/*
 * Mi cuaderno (igual que la web, web/js/87-cuaderno.js, y el iPhone, MiCuadernoVista.swift): hojear página por página el
 * día a día, el mes, el año y el Álbum. El libro lo dibuja el motor compartido (assets/cuaderno/cuaderno.js) en un WebView;
 * aquí se le pasan los datos que ya existen y se guarda lo que se escribe en el mismo lugar de siempre (el cierre del día).
 */
class CuadernoViewModel(private val c: AppContainer) : ViewModel() {
    private fun dao() = c.db.sincroniaDao()
    /** Los datos del cuaderno, con las mismas claves de la web. */
    suspend fun datos(ctx: Context, recuerdos: List<Recuerdo>, nombres: List<String>, fotos: Map<String, String>): JsonObject {
        val cumbres = dao().propositos().associate { it.id to it.titulo }
        val dao = dao()
        val agendas = dao.agenda("")
        val dias = agendas.filter { it.victorias.isNotBlank() || it.aprendizaje.isNotBlank() || it.gratitud.isNotBlank() }
        val ags = agendaDeCadaDia(ctx, agendas)
        val meses = dao.meses().associateBy { it.clave }
        val metas = dao.metasMensuales().sortedWith(compareBy({ it.orden }, { it.id })).groupBy { "%04d-%02d".format(java.util.Locale.ROOT, it.anio, it.mes) }
        return buildJsonObject {
            put("hoy", LocalDate.now().toString())
            put("dias", buildJsonObject {
                (dias.map { it.fecha } + ags.keys).distinct().forEach { f -> val d = dias.firstOrNull { it.fecha == f }
                    put(f, buildJsonObject { put("v", d?.victorias.orEmpty()); put("a", d?.aprendizaje.orEmpty()); put("g", d?.gratitud.orEmpty()); ags[f]?.let { put("ag", it) } }) }
            })
            put("meses", buildJsonObject {
                (meses.keys + metas.keys).forEach { k -> put(k, buildJsonObject {
                    put("logros", meses[k]?.logros.orEmpty()); put("agradecido", meses[k]?.agradecido.orEmpty())
                    put("metas", JsonArray(metas[k].orEmpty().map { m -> buildJsonObject {
                        put("t", m.texto); put("p", if (m.cumplida) 1f else (m.diasMarcados().size / m.objetivoDias.coerceAtLeast(1).toFloat()).coerceAtMost(1f))
                        put("m", m.metaAnualId?.toString()); put("d", JsonArray(m.diasMarcados().map { JsonPrimitive(it) }))
                    } }))
                }) }
            })
            put("anios", buildJsonObject { dao.balances().forEach { b -> put("${b.anio}", buildJsonObject { put("mejor", b.loMejor); put("sigue", b.objetivosProximo) }) } })
            put("recuerdos", JsonArray(recuerdosJson(recuerdos)))
            // Las metas del año con la cumbre a la que aportan: así cada mes y cada día saben hacia dónde suben
            put("metas", JsonArray(dao.metasAnuales().map { m -> buildJsonObject {
                put("id", "${m.id}"); put("a", m.anio); put("t", m.titulo); put("av", m.avance / 100f); put("c", m.propositoId?.let { cumbres[it] }.orEmpty())
            } }))
            put("brujulas", brujulas(nombres, fotos)); put("nombre", c.perfil.perfil.first().nombre)
        }
    }
    /** La Brújula de 9 cuadros de cada año que la tenga, y la general («»). */
    private suspend fun brujulas(nombres: List<String>, fotos: Map<String, String>): JsonObject {
        val anios = c.db.visionDao().todas().mapNotNull { Mandala.anioDeOrigen(it.origen) }.distinct()
        return JsonObject((listOf<Int?>(null) + anios).associate { (it?.toString() ?: "") to brujula(nombres, it, fotos) })
    }
    /** La de un año, con la misma cuenta de avance que Mi ruta. */
    private suspend fun brujula(nombres: List<String>, anio: Int?, fotos: Map<String, String>): JsonObject {
        val todas = c.db.visionDao().todas()
        val (cumbre, camps) = Mandala.repartir(todas.filter { Mandala.anioDeOrigen(it.origen) == anio }, { it.origen }, { it.eje })
        val mandala = c.respuestas.cargar(Mandala.WORKBOOK); val vision = c.respuestas.cargar("vision")
        val dif = MetodoCima.calcular(MetodoCima.pasosDe(camps.map { it?.id }, mandala), LocalDate.now()).dificultad
        val frase = cumbre?.let { it.afirmacion.ifBlank { it.titulo } }.orEmpty().ifBlank { c.perfil.perfil.first().cumbreFrase }
        return buildJsonObject {
            if (anio != null) put("anio", anio)
            put("cumbre", frase.trim()); put("foto", cumbre?.publicacionId?.let { fotos[it] }.orEmpty())
            put("camps", JsonArray(Mandala.CAMPAMENTOS_FIJOS.mapIndexed { i, _ -> buildJsonObject {
                val k = camps.getOrNull(i)
                put("n", nombres[i]); put("t", k?.let { it.afirmacion.ifBlank { it.titulo } }.orEmpty().trim())
                put("p", k?.let { Math.round(avanceCamp(it.id, mandala, vision, dif) * 100) } ?: 0)
            } }))
        }
    }
    private fun recuerdosJson(l: List<Recuerdo>) = l.map { r -> JsonObject(Json.parseToJsonElement(r.json()).jsonObject + ("id" to JsonPrimitive(r.id))) }
    /** El tipo de letra elegido: una respuesta («cuaderno#letra»), así es el mismo en la web y en los teléfonos. */
    suspend fun letra(): String = c.respuestas.observar("cuaderno").first()["cuaderno#letra"].orEmpty()
    /** El color de la tapa de cada año («2026:azul,2025:verde»). */
    suspend fun tapas(): String = c.respuestas.observar("cuaderno").first()["cuaderno#tapas"].orEmpty()
    fun guardarTapas(v: String) = viewModelScope.launch { c.respuestas.guardar("cuaderno", "cuaderno#tapas", v) }
    /** El tipo de hoja y el nombre de la tapa, también como respuestas. */
    suspend fun ajuste(k: String): String = c.respuestas.observar("cuaderno").first()["cuaderno#$k"].orEmpty()
    fun guardarAjuste(k: String, v: String) = viewModelScope.launch { c.respuestas.guardar("cuaderno", "cuaderno#$k", v) }
    /** Lo propio de cada página (su letra y su nota): todas las respuestas «cuaderno#…», sin el prefijo. */
    suspend fun ajustes(): Map<String, String> = c.respuestas.cargar("cuaderno").mapKeys { it.key.removePrefix("cuaderno#") }
    /** El balance del mes y del año, el mismo que se escribe en Mi ruta. */
    /** La agenda cambiada desde el cuaderno (el lápiz): lo mismo que se escribe en «Tu día» (igual que la web y el iPhone). */
    fun guardarAgenda(fecha: String, o: JsonObject) = viewModelScope.launch {
        val f = runCatching { java.time.LocalDate.parse(fecha) }.getOrNull() ?: return@launch
        val resp = dao().respuestas().associate { it.clave to it.valor }
        var ag = c.agenda.dia(f)
        o["i"]?.jsonPrimitive?.contentOrNull?.let { ag = ag.copy(intencion = it.take(200)) }
        (o["act"] as? JsonObject)?.let { act ->
            val nuevo = act.entries.mapNotNull { (h, v) -> h.toIntOrNull()?.let { it to ((v as? JsonArray)?.getOrNull(0)?.jsonPrimitive?.contentOrNull.orEmpty().take(200)) } }.toMap()
            (ag.horarioMapa().keys + nuevo.keys).forEach { h -> ag = ag.conHora(h, nuevo[h].orEmpty()) }
            for (h in 0..23) {
                val si = (act[h.toString()] as? JsonArray)?.getOrNull(1)?.jsonPrimitive?.booleanOrNull == true
                if (si != (resp["dia#$fecha#$h#hecho"] == "1")) c.respuestas.guardar(com.rutaalacima.app.ui.planner.WB_DIA, "dia#$fecha#$h#hecho", if (si) "1" else "")
            }
        }
        (o["top"] as? JsonArray)?.let { top ->
            val antes = com.rutaalacima.app.ui.planner.leerTops(resp["dia#$fecha#top"])
            val l = top.mapIndexedNotNull { i, x -> (x as? JsonObject)?.let { q ->
                val t = q["t"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().take(160)
                if (t.isEmpty()) null else com.rutaalacima.app.ui.planner.TopDia(t, antes.getOrNull(i)?.takeIf { it.t == t }?.meta.orEmpty(), q["h"]?.jsonPrimitive?.booleanOrNull == true) } }
            c.respuestas.guardar(com.rutaalacima.app.ui.planner.WB_DIA, "dia#$fecha#top", if (l.isEmpty()) "" else Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(com.rutaalacima.app.ui.planner.TopDia.serializer()), l))
            ag = ag.copy(prioridad = l.firstOrNull()?.t.orEmpty())
        }
        c.agenda.guardar(ag)
    }
    fun guardarMes(clave: String, o: JsonObject) = viewModelScope.launch {
        val (a, m) = clave.split("-").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 } ?: return@launch
        val x = c.planAnual.mes(a, m); fun t(k: String, y: String) = o[k]?.jsonPrimitive?.contentOrNull ?: y
        c.planAnual.guardarMes(x.copy(logros = t("logros", x.logros), agradecido = t("agradecido", x.agradecido)))
    }
    fun guardarAnio(anio: Int, o: JsonObject) = viewModelScope.launch {
        val x = c.planificador.balance(anio).first() ?: com.rutaalacima.app.data.local.BalanceAnualEntity(anio); fun t(k: String, y: String) = o[k]?.jsonPrimitive?.contentOrNull ?: y
        c.planificador.guardarBalance(x.copy(loMejor = t("mejor", x.loMejor), objetivosProximo = t("sigue", x.objetivosProximo)))
    }
    fun guardarLetra(k: String) = viewModelScope.launch { c.respuestas.guardar("cuaderno", "cuaderno#letra", k) }
    /** La agenda de cada día (igual que la web): lo anotado en «Tu día» — intención, las 3 cumbres, actividades por hora, hábitos, energía y clima. */
    private suspend fun agendaDeCadaDia(ctx: Context, agendas: List<com.rutaalacima.app.data.local.AgendaDiaEntity>): Map<String, JsonObject> {
        val dao = dao(); val resp = dao.respuestas().associate { it.clave to it.valor }
        val checks = dao.checklist("").associate { it.fecha to it.ids().size }
        val porFecha = agendas.associateBy { it.fecha }
        val fechas = (porFecha.keys + checks.keys + resp.keys.mapNotNull { Regex("^(?:dia#(\\d{4}-\\d\\d-\\d\\d)#top|bien#(\\d{4}-\\d\\d-\\d\\d))$").find(it)?.groupValues?.drop(1)?.firstOrNull { g -> g.isNotEmpty() } }).toSet()
        val total = com.rutaalacima.app.domain.model.ChecklistDiario.TOTAL
        val colores = mapOf("sol" to "#E8A317", "tormenta" to "#E0662A", "niebla" to "#7A8896", "valle" to "#3E8A5A")
        val out = mutableMapOf<String, JsonObject>()
        fechas.filter { Regex("^\\d{4}-\\d\\d-\\d\\d$").matches(it) }.forEach { f ->
            val ag = porFecha[f]
            val tops = com.rutaalacima.app.ui.planner.leerTops(resp["dia#$f#top"]).filter { it.t.isNotBlank() }.take(3)
            val acts = (ag?.horarioMapa() ?: emptyMap()).filterValues { it.isNotBlank() }.toList().sortedBy { (it.first + 20) % 24 }
            val clima = com.rutaalacima.app.domain.model.Bienestar.leer(resp["bien#$f"]).clima
            val climaN = clima?.let { k -> ctx.resources.getIdentifier("bi_clima_$k", "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } }.orEmpty()
            val n = checks[f] ?: 0; val en = ag?.energia ?: 0; val int = ag?.intencion.orEmpty().trim()
            if (int.isEmpty() && tops.isEmpty() && acts.isEmpty() && n == 0 && en == 0 && climaN.isEmpty()) return@forEach
            out[f] = buildJsonObject {
                put("i", int)
                put("top", JsonArray(tops.map { t -> buildJsonObject { put("t", t.t); put("h", t.hecho) } }))
                put("act", JsonArray(acts.map { (h, t) -> JsonArray(listOf(JsonPrimitive("%02d:00".format(java.util.Locale.ROOT, h)), JsonPrimitive(t.trim()), JsonPrimitive(resp["dia#$f#$h#hecho"] == "1"))) }))
                put("hab", buildJsonObject { put("n", n); put("de", total) })
                put("en", en); put("cl", climaN); put("cc", clima?.let { colores[it] }.orEmpty())
            }
        }
        return out
    }

    fun guardar(fecha: String, victorias: String, aprendizaje: String, gratitud: String) = viewModelScope.launch {
        val f = runCatching { LocalDate.parse(fecha) }.getOrNull() ?: return@launch
        c.agenda.guardar(c.agenda.dia(f).copy(victorias = victorias, aprendizaje = aprendizaje, gratitud = gratitud))
    }
}

/** Los textos del Álbum que se escriben desde sus páginas. */
private val PORTADA = setOf("d", "ti", "su", "tapa", "ct", "fr", "ca", "fi", "mano", "lema", "exp", "res", "lug")

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CuadernoScreen(onBack: () -> Unit, onArmar: (String) -> Unit, onBrujula: () -> Unit, albumDe: String = "", dia: String = "") {
    val vm = rutaViewModel { CuadernoViewModel(it) }
    val album = rutaViewModel { AlbumViewModel(it) }
    val privados by album.recuerdos.collectAsStateWithLifecycle()
    val posts by album.posts.collectAsStateWithLifecycle()
    val cfgs by album.cfgs.collectAsStateWithLifecycle()
    // Los recuerdos y las publicaciones propias con foto, igual que entran en el Álbum del año (respetan lo que allí se sacó)
    val recuerdos = remember(privados, posts, cfgs) { privados + posts.mapNotNull { p ->
        val alc = p.anio.toString(); val cf = cfgs[alc] ?: JsonObject(emptyMap()); val id = "post:${p.id}"
        fun lista(k: String) = (cf[k] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
        if (cf["pub"]?.jsonPrimitive?.booleanOrNull == false || id in lista("ex")) return@mapNotNull null
        val r = album.recuerdoPost(alc, p); val tx = (cf["txt"] as? JsonObject)?.get(id) as? JsonObject; val fuera = lista("exf")
        val fotos = r.fotos.filter { it.r !in fuera }
        if (fotos.isEmpty()) null else r.copy(id = id, f = if (r.f.startsWith(alc)) r.f else "$alc-01-01", t = tx?.get("t")?.jsonPrimitive?.contentOrNull ?: p.metaTitulo, n = tx?.get("n")?.jsonPrimitive?.contentOrNull ?: p.texto, fotos = fotos)
    } }
    var recorte by remember { mutableStateOf<Triple<Recuerdo, Int, String>?>(null) }
    val alcance = rememberCoroutineScope()
    var nuevo by remember { mutableStateOf<Recuerdo?>(null) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var lista by remember { mutableStateOf(false) }
    var abierto by remember { mutableStateOf(false) }
    val noche = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val idioma = LocalConfiguration.current.locales[0].language
    val volver by rememberUpdatedState(onBack)
    val armar by rememberUpdatedState(onArmar)
    val brujula by rememberUpdatedState(onBrujula)
    val nombres = Mandala.CAMPAMENTOS_FIJOS.map { nombreCodigo(it) }
    val ctxC = androidx.compose.ui.platform.LocalContext.current

    // Se abre cuando la página está lista, y se vuelve a pintar (sin perder la página) cuando cambia un recuerdo
    LaunchedEffect(lista, recuerdos, posts, cfgs) {
        val w = web ?: return@LaunchedEffect
        if (!lista) return@LaunchedEffect
        val d = vm.datos(ctxC, recuerdos, nombres, posts.associate { it.id to it.foto })
        if (abierto) w.evaluateJavascript("window.CUADERNO&&CUADERNO.datos($d)", null)
        else {
            val letra = vm.letra(); val tapas = vm.tapas(); val hoja = vm.ajuste("hoja"); val nombreTapa = vm.ajuste("nombre"); val ajustes = vm.ajustes()
            abierto = true
            w.evaluateJavascript("CuadernoSR.app(${buildJsonObject { put("datos", d); put("idioma", idioma); put("noche", noche); put("letra", letra); put("tapas", tapas); put("hoja", hoja); put("nombre", nombreTapa)
                put("ajustes", JsonObject(ajustes.mapValues { JsonPrimitive(it.value) }))
                put("album", true); if (dia.isNotBlank()) put("dia", dia); if (albumDe.isNotBlank()) { put("vista", "album"); put(if (AlbumViewModel.esAnio(albumDe)) "anio" else "suelto", albumDe) } }})", null)
        }
    }
    Box(Modifier.fillMaxSize().background(if (noche) Color(0xFF14191D) else Color(0xFFD3D9D9)).systemBarsPadding().imePadding()) {
        AndroidView({ cx ->
            WebView(cx).apply {
                settings.javaScriptEnabled = true; settings.allowFileAccess = true
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                addJavascriptInterface(object {
                    @JavascriptInterface fun mensaje(json: String) {
                        val o = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return
                        fun s(k: String) = o[k]?.jsonPrimitive?.contentOrNull.orEmpty()
                        post {
                            when (s("que")) {
                                "foto" -> alcance.launch {
                                    val u = album.asegurar(s("r"))?.let { Uri.fromFile(it).toString() }.orEmpty()
                                    evaluateJavascript("window.CUADERNO&&CUADERNO.foto(${JsonPrimitive(s("r"))},${JsonPrimitive(u)})", null)
                                }
                                "guardar" -> vm.guardar(s("f"), s("v"), s("a"), s("g"))
                                "letra" -> vm.guardarLetra(s("v"))
                                "hoja", "nombre" -> vm.guardarAjuste(s("que"), s("v"))
                                "cambiar" -> album.cambiar(s("id"), s("t"), s("n"), s("f"), s("a"))
                                "sacar" -> if (s("k") == "ex" || s("k") == "exf") album.alternar(s("a"), s("k"), s("v"))
                                "crear" -> album.guardar(recuerdoNuevo(runCatching { LocalDate.parse(s("f")) }.getOrDefault(LocalDate.now())).copy(n = s("n")), null)
                                "ajuste" -> vm.guardarAjuste(s("k"), s("v"))
                                "agenda" -> (o["o"] as? JsonObject)?.let { vm.guardarAgenda(s("f"), it) }
                                "mes" -> (o["o"] as? JsonObject)?.let { vm.guardarMes(s("f"), it) }
                                "anio" -> (o["o"] as? JsonObject)?.let { x -> s("f").toIntOrNull()?.let { vm.guardarAnio(it, x) } }
                                "tapas" -> vm.guardarTapas(s("v"))
                                // Las páginas del Álbum de ese año, tal como se diseñaron: el cuaderno las hojea como suyas
                                "albumDatos" -> alcance.launch {
                                    val d = runCatching { album.datos(cx, s("f")) }.getOrDefault("null")
                                    evaluateJavascript("window.CUADERNO&&CUADERNO.albumDatos(${JsonPrimitive(s("f"))},$d)", null)
                                }
                                "editar" -> album.fuente(s("a"), s("id"))?.let { r -> val k = r.fotos.indexOfFirst { it.r == s("k") }; if (k >= 0) recorte = Triple(r, k, s("a")) }
                                "datos" -> album.recuerdos.value.firstOrNull { it.id == s("id") }?.let { nuevo = it }
                                // Cómo van las fotos de una página: sus páginas (pg) y su diseño propio (dz)
                                "acomodar" -> (o["o"] as? JsonObject)?.let { x -> album.fuente(s("f"), s("id"))?.let { r ->
                                    album.guardarFuente(s("f"), r.copy(pg = if ("pg" in x) PagAlb.de(x["pg"]) else r.pg, ly = if ("pg" in x) "" else r.ly, dz = x["dz"]?.jsonPrimitive?.contentOrNull ?: r.dz), r)
                                } }
                                "nueva" -> nuevo = recuerdoNuevo(runCatching { LocalDate.parse(s("f")) }.getOrDefault(LocalDate.now()))
                                "imprimir" -> ImpresoraCuaderno.imprimir(cx, s("h"), s("n"))
                                // La portada del Álbum es la misma de «Armar mi álbum»: título, subtítulo y foto
                                "portada" -> (o["o"] as? JsonObject)?.let { x -> album.ponerCfgs(s("f"), JsonObject(x.filterKeys { it in PORTADA })) }
                                "informe" -> alcance.launch { com.rutaalacima.app.ui.vision.InformeBrujula.descargar(cx, s("f").toIntOrNull(), s("r").isNotEmpty(), nombres) }
                                "album" -> armar(s("f"))
                                "brujula" -> brujula()
                                "cerrar" -> volver()
                            }
                        }
                    }
                }, "SuRouteApp")
                webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView, url: String?) { lista = true } }
                loadUrl("file:///android_asset/cuaderno/index.html"); web = this
            }
        }, Modifier.fillMaxSize(), onRelease = { web = null; it.destroy() })
    }
    nuevo?.let { HojaRecuerdo(album, it) { nuevo = null } }
    // Recortar y ajustar una foto, encima del libro: la de un recuerdo o la de una publicación (solo en su Álbum)
    recorte?.let { (r, k, alc) -> r.fotos.getOrNull(k)?.let { f ->
        DialogoEncuadre(album, f, onListo = { x -> album.guardarFuente(alc, r.copy(fotos = r.fotos.toMutableList().also { it[k] = x }), r); recorte = null }, onCancelar = { recorte = null })
    } }
}

/** El diálogo de impresión del sistema (una impresora o «Guardar como PDF»), en A5: el documento lo arma el motor. */
private object ImpresoraCuaderno {
    private var enUso: WebView? = null   // el diálogo lo necesita vivo hasta terminar
    @SuppressLint("SetJavaScriptEnabled")
    fun imprimir(ctx: Context, html: String, nombre: String) {
        enUso?.destroy()
        val w = WebView(ctx).apply { settings.javaScriptEnabled = true; settings.allowFileAccess = true }; enUso = w
        fun mirar(veces: Int) {
            if (enUso !== w) return
            w.evaluateJavascript("window.LISTO===true") { r ->
                if (r != "true" && veces < 100) w.postDelayed({ mirar(veces + 1) }, 300)
                else (ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager).print(nombre, w.createPrintDocumentAdapter(nombre),
                    PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A5).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build())
            }
        }
        w.webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView, url: String?) { mirar(0) } }
        w.loadDataWithBaseURL("file:///android_asset/cuaderno/", html, "text/html", "utf-8", null)
    }
}

/** La entrada al cuaderno desde Mi ruta. */
@Composable
fun FilaCuaderno(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.AutoStories, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.cuaderno_titulo), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.cuaderno_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
