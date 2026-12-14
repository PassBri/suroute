package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.domain.model.IndLibro
import com.rutaalacima.app.ui.components.RutaCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Inteligencia financiera (colección Ruta a la Cima Financiera). Igual que la web (78-inteligencia.js) e iPhone
 * (InteligenciaVista.swift). Reglas fijas, sin IA. Textos: assets/intel/<idioma>.json (tools/intel_textos.py).
 *  · La prueba de Base financiera: 9 preguntas de lo que sabes y 3 de lo que haces. Cada intento va en "fin#prueba":
 *    [{ f, k ("inicial" | "final"), p, sabes, haces, resp: [9 índices (-1 = «No sé»), 3 hábitos (1 sí, 0 no)] }].
 *  · Calculadoras para decidir y la ruta de lectura de los libros.
 */
object Intel {
    const val CLAVE = "fin#prueba"
    data class Intento(val f: String, val k: String, val p: Int, val sabes: Int, val haces: Int, val resp: List<Int>)

    /** Los textos del idioma del teléfono (o el español). */
    class Tx(val o: JsonObject) {
        fun s(k: String) = o[k]?.jsonPrimitive?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        val q get() = l("q"); val x get() = l("x"); val h get() = l("h")
        val o2: List<List<String>> get() = o["o"]!!.jsonArray.map { a -> a.jsonArray.map { it.jsonPrimitive.content } }
        val ok: List<Int> get() = o["ok"]!!.jsonArray.map { it.jsonPrimitive.int }
        val ref: List<Pair<String, String>> get() = o["ref"]!!.jsonArray.map { it.jsonArray.let { a -> a[0].jsonPrimitive.content to a[1].jsonPrimitive.content } }
        fun ruta(k: String): List<Pair<String, String>> = o["ruta"]?.jsonObject?.get(k)?.jsonArray?.map { it.jsonArray.let { a -> a[0].jsonPrimitive.content to a[1].jsonPrimitive.content } }.orEmpty()
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("intel/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }

    fun leer(resp: Map<String, String>): List<Intento> = runCatching {
        Json.parseToJsonElement(resp[CLAVE] ?: "[]").jsonArray.map { e -> val o = e.jsonObject
            Intento(o["f"]!!.jsonPrimitive.content, o["k"]?.jsonPrimitive?.content ?: "", o["p"]!!.jsonPrimitive.int, o["sabes"]!!.jsonPrimitive.int,
                o["haces"]!!.jsonPrimitive.int, o["resp"]!!.jsonArray.map { it.jsonPrimitive.int }) }
    }.getOrDefault(emptyList())
    fun escribir(l: List<Intento>) = l.takeLast(24).joinToString(",", "[", "]") {
        "{\"f\":\"${it.f}\",\"k\":\"${it.k}\",\"sabes\":${it.sabes},\"haces\":${it.haces},\"p\":${it.p},\"resp\":${it.resp.joinToString(",", "[", "]")}}" }

    /** Califica: 9 de conocimiento (índice o -1) y 3 hábitos (1 sí, 0 no). */
    fun calificar(resp: List<Int>, ok: List<Int>): Triple<Int, Int, Int> {
        val sabes = ok.indices.count { resp.getOrNull(it) == ok[it] }
        val haces = (9..11).count { resp.getOrNull(it) == 1 }
        return Triple(sabes, haces, sabes + haces)
    }

    /** La tasa mensual que hace que `cuota` durante `n` meses pague `monto` (bisección). */
    fun tasaMensual(monto: Double, cuota: Double, n: Int): Double {
        if (monto <= 0 || cuota <= 0 || n <= 0 || cuota * n <= monto) return 0.0
        fun vp(i: Double) = cuota * (1 - (1 + i).pow(-n)) / i
        var lo = 1e-9; var hi = 1.0
        while (vp(hi) > monto && hi < 100) hi *= 2
        repeat(200) { val m = (lo + hi) / 2; if (vp(m) > monto) lo = m else hi = m }
        return (lo + hi) / 2
    }
    fun ea(m: Double) = (1 + m).pow(12) - 1

    data class Lectura(val libro: String, val sec: String, val por: String)
    /** La ruta de lectura: por la dimensión más débil, el nivel en la montaña y la última prueba (sin repetir secciones). */
    fun ruta(ctx: Context, libro: Libro, t: Tx): List<Lectura> {
        val out = mutableListOf<Lectura>(); val vistos = mutableSetOf<String>()
        fun add(refs: List<Pair<String, String>>, por: String) = refs.forEach { (l, s) -> if (vistos.add(s)) out += Lectura(l, s, por) }
        val r = libro.salud(null)
        val dp = r.dimsP
        if (!dp.isNullOrEmpty() && r.suma.ing > 0) {
            val claves = listOf("gastar", "ahorrar", "deber", "crecer", "dar")
            val i = dp.indices.minBy { dp[it].first }; val k = claves[i]
            val nombre = textosDx(ctx)?.s("dims", k, "t") ?: k
            add(t.ruta(k), t.s("rDim").replace("{d}", nombre))
        }
        val registro = libro.dias.keys.any { it.startsWith(java.time.YearMonth.now().toString()) }
        MontanaFin.calcular(r, libro.respuestas, registro)?.let { m ->
            val clave = when { m.n >= 6 -> "n6"; m.n >= 4 -> "n4"; else -> "n${m.n}" }
            add(t.ruta(clave), t.s("rNivel").replace("{n}", "${m.n} · ${InformeFinanciero.mt(ctx, "n${m.n}")}"))
        }
        leer(libro.respuestas).lastOrNull()?.let { u ->
            t.ok.forEachIndexed { i, c -> if (u.resp.getOrNull(i) != c) add(listOf(t.ref[i]), t.s("rPrueba").replace("{n}", "${i + 1}")) }
            (0..2).forEach { j -> if (u.resp.getOrNull(9 + j) == 0) add(t.ruta("h$j"), t.s("rHab").replace("{h}", t.h[j])) }
        }
        return out
    }
}

private val VERDE_I = Color(0xFF2F7D4F); private val AMARILLO_I = Color(0xFFC98A12); private val ROJO_I = Color(0xFFB3261E)
private fun nf(d: Int) = NumberFormat.getNumberInstance(Locale.getDefault()).apply { maximumFractionDigits = d; minimumFractionDigits = 0 }
private fun pct(v: Double, d: Int = 1) = nf(d).format(v * 100)

@Composable
fun IntelPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Intel.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(t.s("t"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
            Text(t.s("d"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        RutaCard { Prueba(libro, t, vm) }
        RutaCard { Calculadoras(t, plata) }
        RutaCard {
            Text(t.s("rT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("rD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
            val ruta = remember(libro) { Intel.ruta(ctx, libro, t) }
            if (ruta.isEmpty()) Text(t.s("rVacio"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            ruta.forEachIndexed { i, x ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(24.dp))
                    Column {
                        Text("«${x.sec}»", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(x.libro, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                        Text(x.por, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun Prueba(libro: Libro, t: Intel.Tx, vm: CuentasViewModel) {
    val cs = MaterialTheme.colorScheme
    val l = Intel.leer(libro.respuestas); val u = l.lastOrNull()
    var haciendo by rememberSaveable { mutableStateOf(false) }
    val resp = remember { mutableStateMapOf<Int, Int>() }
    Text(t.s("pt"), style = MaterialTheme.typography.titleMedium)
    Text(t.s("pd"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
    if (haciendo || u == null) {
        val ops = t.o2
        Text(t.s("p1"), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 6.dp))
        t.q.forEachIndexed { i, q -> Pregunta(i, q, ops[i].mapIndexed { j, o -> j to o } + (-1 to t.s("nose")), resp[i]) { resp[i] = it } }
        Text(t.s("p2"), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 14.dp))
        t.h.forEachIndexed { j, q -> Pregunta(9 + j, q, listOf(1 to t.s("si"), 0 to t.s("no")), resp[9 + j]) { resp[9 + j] = it } }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (u != null) OutlinedButton(onClick = { haciendo = false; resp.clear() }) { Text(stringResource(R.string.cancelar)) }
            Button(onClick = {
                val lista = (0 until 12).map { resp[it] ?: -1 }
                val (sabes, haces, p) = Intel.calificar(lista, t.ok)
                vm.ponerFin(Intel.CLAVE, Intel.escribir(l + Intel.Intento(LocalDate.now().toString(), if (l.isEmpty()) "inicial" else "final", p, sabes, haces, lista)))
                haciendo = false; resp.clear()
            }, enabled = resp.size == 12) { Text(t.s("calificar")) }
        }
    } else {
        val primera = l.first()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { u.p / 12f }, modifier = Modifier.size(84.dp), color = MaterialTheme.colorScheme.tertiary, trackColor = cs.surfaceVariant, strokeWidth = 7.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${u.p}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.primary)
                    Text("/ 12", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(t.s(when { u.p <= 5 -> "b0"; u.p <= 9 -> "b1"; else -> "b2" }), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(t.s("sabes").replace("{n}", "${u.sabes}") + " · " + t.s("haces").replace("{n}", "${u.haces}"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                if (l.size > 1) { val d = u.p - primera.p
                    Text(when { d > 0 -> t.s("avance").replace("{n}", "$d"); d < 0 -> t.s("bajo").replace("{n}", "${-d}"); else -> t.s("igual") }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                val fecha = runCatching { LocalDate.parse(u.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }.getOrDefault(u.f)
                Text(t.s(if (u.k == "inicial") "inicial" else "final") + " · " + fecha, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        val ops = t.o2
        t.ok.forEachIndexed { i, c -> if (u.resp.getOrNull(i) != c) Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp)) {
            Text("${i + 1}. ${t.q[i]}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(t.s("incorrecta").replace("{r}", ops[i][c]), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = cs.primary, modifier = Modifier.padding(top = 3.dp))
            Text("${t.x[i]} — ${t.ref[i].first}: «${t.ref[i].second}»", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
        } }
        OutlinedButton(onClick = { haciendo = true }, modifier = Modifier.padding(top = 12.dp)) { Text(t.s("repetir")) }
    }
    Text(t.s("nota"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun Pregunta(i: Int, q: String, opciones: List<Pair<Int, String>>, sel: Int?, onSel: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(cs.surfaceVariant), contentAlignment = Alignment.Center) {
            Text("${i + 1}", style = MaterialTheme.typography.labelSmall) }
        Spacer(Modifier.width(8.dp))
        Text(q, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
    opciones.forEach { (v, txt) ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
            .background(if (sel == v) cs.surfaceVariant else Color.Transparent)
            .selectable(sel == v, role = Role.RadioButton) { onSel(v) }.padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(sel == v, null)
            Spacer(Modifier.width(6.dp))
            Text(txt, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Una calculadora: sus campos (clave del texto, ¿es plata?, valor de ejemplo) y su resultado. */
private class Calc(val titulo: String, val campos: List<Triple<String, Boolean, String>>, val res: (List<Double>) -> Pair<String, Pair<String, Color>?>?)

@Composable
private fun Calculadoras(t: Intel.Tx, plata: (Double) -> String) {
    val cs = MaterialTheme.colorScheme
    val usura = IndLibro.USURA_EA
    fun p(v: Double) = plata(v.roundToLong().toDouble())
    val calcs = listOf(
        Calc("hT", listOf(Triple("hPrecio", true, "350000"), Triple("hIng", true, "2000000"), Triple("hHoras", false, "48"))) { (precio, ing, horas) ->
            val vh = ing / (horas * 52 / 12); if (!(vh > 0 && precio > 0)) null
            else { val h = precio / vh; t.s("hRes").replace("{h}", nf(1).format(h)).replace("{d}", nf(1).format(h / 8)) to (t.s("hNota").replace("{v}", p(vh)) to cs.onSurfaceVariant) } },
        Calc("cT", listOf(Triple("cMonto", true, "1000000"), Triple("cCuota", true, "105000"), Triple("cN", false, "12"))) { (monto, cuota, n) ->
            if (!(monto > 0 && cuota > 0 && n > 0)) null else {
                val m = Intel.tasaMensual(monto, cuota, n.toInt()); val e = Intel.ea(m); val tot = cuota * n.toInt()
                val juicio = when { e * 100 > usura -> t.s("cUsura").replace("{u}", nf(2).format(usura)) to ROJO_I; e > 0.2 -> t.s("cCaro") to AMARILLO_I; else -> t.s("cOk") to VERDE_I }
                t.s("cRes").replace("{m}", pct(m, 2)).replace("{ea}", pct(e)).replace("{tot}", p(tot)).replace("{int}", p(tot - monto)) to juicio } },
        Calc("iT", listOf(Triple("iInicial", true, "500000"), Triple("iMensual", true, "200000"), Triple("iTasa", false, "10"), Triple("iAnios", false, "10"))) { (ini, men, tasa, anios) ->
            val n = (anios * 12).toInt(); if (n <= 0 || ini + men <= 0) null else {
                val r = (1 + tasa / 100).pow(1.0 / 12) - 1; val g = (1 + r).pow(n)
                val f = ini * g + (if (r != 0.0) men * (g - 1) / r else men * n); val a = ini + men * n
                t.s("iRes").replace("{f}", p(f)).replace("{a}", p(a)).replace("{i}", p(f - a)) to null } },
        Calc("fT", listOf(Triple("fMonto", true, "1000000"), Triple("fInfl", false, "5"), Triple("fAnios", false, "10"))) { (monto, infl, anios) ->
            if (!(monto > 0 && anios > 0)) null else { val g = (1 + infl / 100).pow(anios)
                t.s("fRes").replace("{n}", nf(0).format(anios)).replace("{m}", p(monto)).replace("{r}", p(monto / g)).replace("{x}", p(monto * g)) to null } },
        Calc("kT", listOf(Triple("kPrecio", true, "1200000"), Triple("kCuota", true, "120000"), Triple("kN", false, "12"))) { (precio, cuota, n) ->
            if (!(precio > 0 && cuota > 0 && n > 0)) null else { val tot = cuota * n.toInt(); val s = tot - precio
                if (s <= 0.5) t.s("kIgual") to null
                else t.s("kRes").replace("{tot}", p(tot)).replace("{s}", p(s)).replace("{p}", pct(s / precio, 0)).replace("{ea}", pct(Intel.ea(Intel.tasaMensual(precio, cuota, n.toInt())))) to null } },
    )
    Text(t.s("ct"), style = MaterialTheme.typography.titleMedium)
    Text(t.s("cd"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
    var abierta by rememberSaveable { mutableStateOf("hT") }
    val valores = remember { mutableStateMapOf<String, String>() }
    calcs.forEach { c ->
        HorizontalDivider(color = cs.outlineVariant)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { abierta = if (abierta == c.titulo) "" else c.titulo }, verticalAlignment = Alignment.CenterVertically) {
            Text(t.s(c.titulo), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(if (abierta == c.titulo) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
        }
        if (abierta == c.titulo) {
            c.campos.forEach { (k, esPlata, ej) ->
                val v = valores[k] ?: ej
                OutlinedTextField(v, { valores[k] = it }, label = { Text(t.s(k)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (esPlata) KeyboardType.Number else KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
            val nums = c.campos.map { (k, esPlata, ej) -> val s = valores[k] ?: ej; if (esPlata) kotlin.math.abs(Finanzas.monto(s)) else s.replace(",", ".").toDoubleOrNull() ?: 0.0 }
            c.res(nums)?.let { (txt, nota) ->
                Text(txt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                nota?.let { (n, col) -> Row(Modifier.padding(top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (col != cs.onSurfaceVariant) { Box(Modifier.size(8.dp).clip(CircleShape).background(col)); Spacer(Modifier.width(6.dp)) }
                    Text(n, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) } }
            }
            Spacer(Modifier.padding(bottom = 6.dp))
        }
    }
}
