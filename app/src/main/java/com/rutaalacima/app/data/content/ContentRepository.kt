package com.rutaalacima.app.data.content

import android.content.Context
import com.rutaalacima.app.data.remote.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File

/**
 * La biblioteca: libros, guías, bonos y planificadores. Igual que la web (84-biblioteca.js) e iPhone (Biblioteca.swift).
 *
 *  · Catálogo: la tabla «obras» de Supabase (la edita Brian desde el panel de la web); sin nube, assets/content/index.json.
 *  · Obra completa: depósito privado «biblioteca» › obras/<id>.json, solo si public.puede_leer() lo permite (mientras la
 *    tienda esté abierta, cualquiera con cuenta). Se guarda en el teléfono para leer sin conexión.
 *  · Muestra gratis: muestras/<id>.json (o assets/content/muestras). Sin cuenta o sin compra, se lee la muestra.
 *  · PDF para descargar o imprimir: pdf/<id>.pdf.
 *  · Transición: mientras el paquete no esté en el depósito, se lee lo que trae la app (assets/content/<id>.json).
 */
class ContentRepository(private val context: Context, private val supabase: SupabaseClient? = null) {

    private val cache = mutableMapOf<String, Workbook>()
    private var index: List<WorkbookSummary>? = null
    /** Las obras que esta cuenta lee completas; null = la biblioteca aún no está en la nube (se usa lo de la app). */
    private var acceso: Set<String>? = null
    private var de: String? = "-"   // la cuenta con la que se armó el catálogo
    private val mutex = Mutex()
    private val carpeta get() = File(context.filesDir, "biblioteca").apply { mkdirs() }

    private fun local(ruta: String): String? = runCatching { context.assets.open(ruta).bufferedReader().use { it.readText() } }.getOrNull()
    private fun cuenta() = supabase?.takeIf { it.configurado }?.sesion?.value?.userId

    /** Si cambió la cuenta (entró, salió u otra), se vuelve a armar el catálogo y los permisos. */
    private fun revisarCuenta() {
        val c = cuenta()
        if (c != de) { index = null; cache.clear(); acceso = null; de = c }
    }

    suspend fun index(): List<WorkbookSummary> = mutex.withLock {
        revisarCuenta()
        index ?: withContext(Dispatchers.IO) {
            val base = local("content/index.json")?.let { ContentJson.decodeFromString<List<WorkbookSummary>>(it) }.orEmpty()
            val sb = supabase?.takeIf { it.configurado }
            var lista = base
            if (sb != null) {
                runCatching {
                    val filas = sb.select("obras", "select=*") as JsonArray
                    val nube = filas.map { desdeFila(it.jsonObject) }
                    if (nube.isNotEmpty()) {
                        val m = base.associateBy { it.id }.toMutableMap()
                        nube.forEach { n -> m[n.id] = n.copy(enApp = m[n.id]?.enApp ?: false) }
                        lista = m.values.toList()
                    }
                }
                acceso = if (cuenta() == null) null else runCatching {
                    (sb.rpc("mis_obras") as JsonArray).map { e -> (e as? JsonPrimitive)?.content ?: e.jsonObject.values.first().jsonPrimitive.content }.toSet()
                }.getOrNull()
            }
            lista.filter { it.publicada }.sortedBy { it.order }
        }.also { index = it }
    }

    private fun desdeFila(o: JsonObject): WorkbookSummary {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
        fun p(k: String) = o[k] as? JsonPrimitive
        return WorkbookSummary(
            id = s("id").orEmpty(), title = s("titulo").orEmpty(), subtitle = s("subtitulo").orEmpty(), category = s("coleccion") ?: "lecturas",
            order = p("orden")?.intOrNull ?: 100, sections = p("secciones")?.intOrNull ?: 0, inputs = p("campos")?.intOrNull ?: 0,
            kind = s("tipo") ?: "obra", descripcion = s("descripcion"), precio = p("precio_cop")?.longOrNull, gratis = p("gratis")?.booleanOrNull ?: false,
            publicada = p("publicada")?.booleanOrNull ?: true, version = p("version")?.intOrNull ?: 1, mb = p("mb")?.doubleOrNull, pdf = p("pdf")?.booleanOrNull ?: false,
        )
    }

    fun resumen(id: String): WorkbookSummary? = index?.firstOrNull { it.id == id }

    /** ¿Lee la obra completa? Sin biblioteca en la nube, lo que traiga la app. */
    fun puede(id: String): Boolean {
        val x = resumen(id)
        val a = acceso ?: return x?.enApp != false
        return id in a || x?.gratis == true
    }
    val conCuenta: Boolean get() = cuenta() != null

    suspend fun workbook(id: String): Workbook {
        index()
        return mutex.withLock {
            cache[id] ?: withContext(Dispatchers.IO) { leer(id) }.also { cache[id] = it }
        }
    }

    private suspend fun leer(id: String): Workbook {
        val x = resumen(id)
        val sb = supabase?.takeIf { it.configurado }
        val nombre = { w: Workbook -> if (x == null) w else w.copy(title = x.title, subtitle = x.subtitle, category = x.category) }
        if (puede(id)) {
            // 1. La copia guardada de esta versión, 2. el depósito privado, 3. lo que trae la app
            val guardada = File(carpeta, "$id-${x?.version ?: 1}.json")
            if (acceso != null && sb != null) {
                runCatching { if (guardada.exists()) return nombre(ContentJson.decodeFromString<Workbook>(guardada.readText())) }
                runCatching {
                    val t = sb.descargarPrivado("biblioteca", "obras/$id.json").decodeToString()
                    val w = ContentJson.decodeFromString<Workbook>(t)
                    carpeta.listFiles()?.filter { it.name.startsWith("$id-") }?.forEach { it.delete() }
                    guardada.writeText(t)
                    return nombre(w)
                }
            }
            local("content/$id.json")?.let { t -> runCatching { return nombre(ContentJson.decodeFromString<Workbook>(t)) } }
        }
        // La muestra gratis
        val m = sb?.let { runCatching { it.descargarPrivado("biblioteca", "muestras/$id.json").decodeToString() }.getOrNull() } ?: local("content/muestras/$id.json")
        val w = m?.let { runCatching { ContentJson.decodeFromString<Workbook>(it) }.getOrNull() } ?: Workbook(id = id, title = x?.title ?: id)
        return nombre(w).copy(muestra = true, total = maxOf(w.total, x?.sections ?: 0))
    }

    /** Descarga el PDF de la obra y devuelve el archivo (para abrirlo o compartirlo). */
    suspend fun pdf(id: String): File = withContext(Dispatchers.IO) {
        val sb = supabase?.takeIf { it.configurado } ?: throw IllegalStateException("sin cuenta")
        val x = resumen(id)
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val nombre = (x?.title ?: id).replace(Regex("[\\\\/:*?\"<>|¿]"), "").trim().ifEmpty { id } + ".pdf"
        File(dir, nombre).apply { writeBytes(sb.descargarPrivado("biblioteca", "pdf/$id.pdf")) }
    }

    companion object {
        // Identificadores de workbooks usados por pantallas nativas.
        const val KIT = "kit"
        const val NIEBLA = "niebla"
        const val CIERRE_MENSUAL = "bono_cierre"
        const val DESCUBRE = "descubre"
        const val SEIS_EJES = "seis_ejes"
        const val DIAGNOSTICO = "diagnostico"
        const val PORTALES = "portales"
    }
}
