package com.rutaalacima.app.ui.frases

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/* Un mapa del mundo por mes (igual que la web, 62-bitacora-frases.js, y el iPhone, MapasMundo.swift): cada mes se sube
 * una montaña distinta (assets/mapas-mundo/mapas.json). El recorrido serpentea desde abajo y la meta, el último día,
 * queda en la cumbre. Son mapas de orientación inspirados en cada montaña, no cartografía real. */

class MapaMundo(val c: String, val alt: Int, val fondo: Fondo, val meta: Offset, val mar: Pair<String, Float>?) {
    class Fondo(val abierto: List<Path>, val veg: List<Path>, val agua: List<Path>, val glaciar: List<Path>, val mar: Path?, val rio: Path?, val curvas: Path, val indice: Path)
}

object MapasMundo {
    const val W = 1200f; const val H = 800f; private const val PASO = 10
    private var datos: JSONArray? = null
    private val cache = HashMap<Int, MapaMundo>()

    private fun lista(ctx: Context): JSONArray = datos ?: runCatching {
        JSONObject(ctx.assets.open("mapas-mundo/mapas.json").bufferedReader().use { it.readText() }).getJSONArray("mapas")
    }.getOrDefault(JSONArray()).also { datos = it }

    private fun JSONArray.filas(): List<FloatArray> = (0 until length()).map { i -> getJSONArray(i).let { a -> FloatArray(a.length()) { a.getDouble(it).toFloat() } } }
    private fun JSONObject.filas(k: String) = optJSONArray(k)?.filas() ?: emptyList()

    private fun mancha(m: FloatArray): Path {
        val (cx, cy, r, f) = m
        val pts = (0 until 28).map { k -> val a = k / 28.0 * PI * 2; val rr = r * (1 + .2 * sin(3 * a + f) + .1 * sin(5 * a + f * 2.3))
            Offset((cx + rr * cos(a)).toFloat(), (cy + rr * .8 * sin(a)).toFloat()) }
        fun md(p: Offset, q: Offset) = Offset((p.x + q.x) / 2, (p.y + q.y) / 2)
        return Path().apply { val ini = md(pts[27], pts[0]); moveTo(ini.x, ini.y)
            pts.forEachIndexed { k, p -> val q = md(p, pts[(k + 1) % 28]); quadraticTo(p.x, p.y, q.x, q.y) }; close() }
    }

    /** El mapa del mes [mes] (0 = enero), o null si no hay datos. */
    fun de(ctx: Context, mes: Int): MapaMundo? {
        cache[mes]?.let { return it }
        val m = lista(ctx).optJSONObject(mes) ?: return null
        val cerros = m.filas("cerros"); if (cerros.isEmpty()) return null
        val i = mes.toDouble()
        fun altura(x: Double, y: Double): Double {
            var h = 0.0
            for (c in cerros) h += c[2] * exp(-((x - c[0]) * (x - c[0]) + (y - c[1]) * (y - c[1])) / (2.0 * c[3] * c[3]))
            return h + .045 * sin(x * .012 + 1.3 + i) * cos(y * .015 + .4 + i * .7) + .03 * sin((x + y) * .02 + 2.1 + i * 1.3) + .02 * cos(x * .031 - y * .011 + i)
        }
        val cols = (W / PASO).toInt() + 1; val filas = (H / PASO).toInt() + 1
        val g = DoubleArray(cols * filas) { altura((it % cols) * PASO.toDouble(), (it / cols) * PASO.toDouble()) }
        val normal = Path(); val indice = Path()
        for (k in 1..22) {
            val lv = .03 + k * .045; val p = if ((k + 1) % 5 == 0) indice else normal
            for (j in 0 until filas - 1) for (q in 0 until cols - 1) {
                val a = g[j * cols + q]; val b = g[j * cols + q + 1]; val c = g[(j + 1) * cols + q + 1]; val d = g[(j + 1) * cols + q]
                val caso = (if (a > lv) 8 else 0) or (if (b > lv) 4 else 0) or (if (c > lv) 2 else 0) or (if (d > lv) 1 else 0)
                if (caso == 0 || caso == 15) continue
                val x = q * PASO.toFloat(); val y = j * PASO.toFloat()
                fun t(u: Double, v: Double) = ((lv - u) / (v - u)).toFloat()
                val arr = Offset(x + PASO * t(a, b), y); val der = Offset(x + PASO, y + PASO * t(b, c))
                val abj = Offset(x + PASO * t(d, c), y + PASO); val izq = Offset(x, y + PASO * t(a, d))
                val tramos = when (caso) { 1, 14 -> listOf(izq to abj); 2, 13 -> listOf(abj to der); 3, 12 -> listOf(izq to der); 4, 11 -> listOf(arr to der)
                    5 -> listOf(izq to arr, abj to der); 6, 9 -> listOf(arr to abj); 7, 8 -> listOf(izq to arr); 10 -> listOf(izq to abj, arr to der); else -> emptyList() }
                for ((u, v) in tramos) { p.moveTo(u.x, u.y); p.lineTo(v.x, v.y) }
            }
        }
        // El mar a un lado (norte u oeste), con la costa ondulada
        val marJ = m.optJSONArray("mar")
        val mar = marJ?.let { val lado = it.getString(0); val an = it.getDouble(1).toFloat()
            Path().apply {
                if (lado == "n") { moveTo(0f, 0f); lineTo(W, 0f); var x = W; while (x >= 0f) { lineTo(x, (an + 14 * sin(x * .012 + i)).toFloat()); x -= 40f } }
                else { moveTo(0f, 0f); var y = 0f; while (y <= H) { lineTo((an + 14 * sin(y * .015 + i)).toFloat(), y); y += 40f }; lineTo(0f, H) }
                close()
            } }
        val rioP = m.filas("rio")
        val rio = if (rioP.size > 1) Path().apply { moveTo(rioP[0][0], rioP[0][1])
            for (k in 1 until rioP.size) { val p = rioP[k]; if (k == rioP.size - 1) lineTo(p[0], p[1]) else quadraticTo(p[0], p[1], (p[0] + rioP[k + 1][0]) / 2, (p[1] + rioP[k + 1][1]) / 2) } } else null
        val fondo = MapaMundo.Fondo(m.filas("abierto").map(::mancha), m.filas("veg").map(::mancha), m.filas("agua").map(::mancha), m.filas("glaciar").map(::mancha), mar, rio, normal, indice)
        val marInfo = marJ?.let { it.getString(0) to it.getDouble(1).toFloat() }
        return MapaMundo(m.getString("c"), m.optInt("alt"), fondo, Offset(cerros[0][0], cerros[0][1]), marInfo).also { cache[mes] = it }
    }

    /** El recorrido de orientación del mes (igual que la web): la salida abajo, [n] − 2 controles sueltos por el terreno y la
     *  meta en la cumbre; el orden une cada control con el más cercano y luego deshace los cruces (2-opt). Con una semilla fija
     *  por mes, cada día queda siempre en el mismo sitio. Devuelve los puntos y dónde va cada número. */
    class Recorrido(val pts: List<Offset>, val etq: List<Offset>)
    private val recCache = HashMap<String, Recorrido>()
    fun recorrido(mapa: MapaMundo, mes: Int, n: Int): Recorrido = recCache.getOrPut("$mes:$n") {
        var sem = ((mes + 1) * 7919L + n * 31L) and 0xFFFFFFFFL
        fun azar(): Double { sem = (sem * 1664525L + 1013904223L) and 0xFFFFFFFFL; return sem / 4294967296.0 }
        val izq = if (mapa.mar?.first == "o") mapa.mar.second + 70f else 90f; val arr = if (mapa.mar?.first == "n") mapa.mar.second + 70f else 90f
        val meta = mapa.meta; val salida = Offset(Math.round(160 + azar() * 880).toFloat(), 715f)
        val pts = mutableListOf(salida, meta)
        fun dist(p: Offset, q: Offset) = hypot(p.x - q.x, p.y - q.y)
        var dmin = 150f; var intentos = 0
        while (pts.size < n && intentos < 20000) {
            intentos++
            val p = Offset(Math.round(izq + azar() * (1110 - izq)).toFloat(), Math.round(arr + azar() * (735 - arr)).toFloat())
            if (pts.all { dist(p, it) >= dmin }) pts += p
            if (intentos % 1500 == 0) dmin *= .92f
        }
        val sueltos = pts.drop(2).toMutableList(); val ruta = mutableListOf(salida)
        while (sueltos.isNotEmpty()) { val u = ruta.last(); var k = 0; sueltos.forEachIndexed { i, q -> if (dist(u, q) < dist(u, sueltos[k])) k = i }; ruta += sueltos.removeAt(k) }
        ruta += meta
        var vuelta = 0; var mejoro = true
        while (mejoro && vuelta < 60) {
            mejoro = false; vuelta++
            for (i in 1 until ruta.size - 2) for (j in i + 1 until ruta.size - 1)
                if (dist(ruta[i - 1], ruta[i]) + dist(ruta[j], ruta[j + 1]) > dist(ruta[i - 1], ruta[j]) + dist(ruta[i], ruta[j + 1]) + .01f) {
                    val tramo = ruta.subList(i, j + 1).reversed(); for (t in tramo.indices) ruta[i + t] = tramo[t]; mejoro = true }
        }
        val etq = ruta.mapIndexed { k, p ->
            var vx = 0f; var vy = 0f
            for (q in listOfNotNull(ruta.getOrNull(k - 1), ruta.getOrNull(k + 1))) { val l = dist(p, q).takeIf { it > 0 } ?: 1f; vx += (q.x - p.x) / l; vy += (q.y - p.y) / l }
            var dx = -vx; var dy = -vy; var l = hypot(dx, dy)
            if (l < .3f) { dx = if (vy != 0f) vy else 1f; dy = -vx; l = hypot(dx, dy).takeIf { it > 0 } ?: 1f }
            Offset(Math.round((p.x + dx / l * 62).coerceIn(30f, 1170f)).toFloat(), Math.round((p.y + dy / l * 62 + 12).coerceIn(40f, 785f)).toFloat())
        }
        Recorrido(ruta, etq)
    }
}

/** El fondo del mapa del mes: papel, campo abierto, vegetación, mar, río, lagos, glaciares y curvas de nivel. */
@Composable
fun MapaMundoFondo(mes: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val mapa = remember(mes) { MapasMundo.de(ctx, mes) }
    val oscuro = MaterialTheme.colorScheme.background.luminance() < .5f
    Canvas(modifier) {
        val e = max(size.width / MapasMundo.W, size.height / MapasMundo.H)
        translate((size.width - MapasMundo.W * e) / 2, (size.height - MapasMundo.H * e) / 2) {
            scale(e, e, pivot = Offset.Zero) {
                drawRect(if (oscuro) Color(0xFF14191C) else Color(0xFFFBF8EF), size = androidx.compose.ui.geometry.Size(MapasMundo.W, MapasMundo.H))
                val f = mapa?.fondo ?: return@scale
                val aguaC = if (oscuro) Color(0xFF173A50) else Color(0xFFA9D7EF); val aguaT = if (oscuro) Color(0xFF4F9DCC) else Color(0xFF2D7FB8)
                f.abierto.forEach { drawPath(it, if (oscuro) Color(0x804A3F22) else Color(0xBFF6DE9B)) }
                f.veg.forEach { drawPath(it, if (oscuro) Color(0x9923402A) else Color(0xD9C9E3B4)) }
                f.mar?.let { drawPath(it, aguaC); drawPath(it, aguaT, style = Stroke(3f)) }
                f.rio?.let { drawPath(it, aguaT.copy(alpha = .8f), style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                f.agua.forEach { drawPath(it, aguaC); drawPath(it, aguaT, style = Stroke(2.4f)) }
                f.glaciar.forEach { drawPath(it, if (oscuro) Color(0xE62A343A) else Color(0xF2EAF4FA))
                    drawPath(it, if (oscuro) Color(0xFF6E9BB6) else Color(0xFF6FA6C8), style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))) }
                val cafe = if (oscuro) Color(0x80B9773F) else Color(0xBFC0742F)
                drawPath(f.curvas, cafe, style = Stroke(1.3f, cap = StrokeCap.Round))
                drawPath(f.indice, cafe.copy(alpha = if (oscuro) .55f else .85f), style = Stroke(2.6f, cap = StrokeCap.Round))
            }
        }
    }
}
