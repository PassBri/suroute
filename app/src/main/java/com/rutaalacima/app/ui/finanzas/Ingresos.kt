package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.ui.components.RutaCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Tu camino de ingresos (libro Camino financiero). Igual que la web (81-ingresos.js) e iPhone (IngresosVista.swift).
 * Reglas fijas, sin IA: el valor de tu hora (ingreso de trabajo al mes ÷ horas al mes), el inventario de habilidades,
 * el mapa de ingresos, los tres caminos para un micronegocio y el plan de 90 días para aumentar los ingresos.
 * "fin#ingresos" { horas, meta, inv: [[3], [3], [3]], tipo (0–2 o -1), idea, plan: [índices] }.
 */
object Ingresos {
    const val CLAVE = "fin#ingresos"
    class Tx(val o: JsonObject) {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        fun ll(k: String): List<List<String>> = (o[k] as? JsonArray)?.map { a -> a.jsonArray.map { it.jsonPrimitive.content } }.orEmpty()
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("ingresos/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }
    data class Datos(val horas: Double = 48.0, val meta: Double = 0.0, val inv: List<List<String>> = emptyList(), val tipo: Int = -1, val idea: String = "", val plan: List<Int> = emptyList())
    fun leer(resp: Map<String, String>): Datos = runCatching {
        val o = Json.parseToJsonElement(resp[CLAVE] ?: "{}").jsonObject
        Datos(o["horas"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0 } ?: 48.0, o["meta"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            (o["inv"] as? JsonArray)?.map { a -> a.jsonArray.map { it.jsonPrimitive.content } }.orEmpty(),
            o["tipo"]?.jsonPrimitive?.intOrNull ?: -1, o["idea"]?.jsonPrimitive?.content ?: "", (o["plan"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.intOrNull }.orEmpty())
    }.getOrDefault(Datos())
    fun escribir(d: Datos): String = buildJsonObject {
        put("horas", d.horas); put("meta", d.meta)
        putJsonArray("inv") { d.inv.forEach { g -> addJsonArray { g.forEach { add(it) } } } }
        put("tipo", d.tipo); put("idea", d.idea); putJsonArray("plan") { d.plan.sorted().forEach { add(it) } }
    }.toString()
    data class Fuente(val c: String, val m: Double)
    data class Estado(val d: Datos, val cats: List<Fuente>, val total: Double, val trabajo: Double, val horasMes: Double, val vh: Double)
    fun estado(libro: Libro): Estado {
        val d = leer(libro.respuestas); val r = libro.salud(null); val n = r.meses.coerceAtLeast(1)
        val cats = r.suma.categorias.filter { it.key.first == Cuentas.Tipo.ING && it.value > 0 }.map { Fuente(it.key.second, it.value / n) }.sortedByDescending { it.m }
        val total = cats.sumOf { it.m }; val trabajo = cats.filter { it.c != "pasivo" }.sumOf { it.m }
        val horasMes = d.horas * 52 / 12; val vh = if (horasMes > 0 && trabajo > 0) trabajo / horasMes else 0.0
        return Estado(d, cats, total, trabajo, horasMes, vh)
    }
}

@Composable
fun IngresosPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Ingresos.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    val e = Ingresos.estado(libro); val d = e.d
    fun fmt(s: String, vararg v: Pair<String, Any>) = v.fold(s) { a, (k, x) -> a.replace("{$k}", x.toString()) }
    fun p(v: Double) = plata(v.roundToLong().toDouble())
    fun guardar(nuevo: Ingresos.Datos) = vm.ponerFin(Ingresos.CLAVE, Ingresos.escribir(nuevo))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(t.s("t"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
            Text(t.s("d"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        // El valor de tu hora
        RutaCard {
            Text(t.s("vhT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("vhD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            var horas by rememberSaveable { mutableStateOf(Cuentas.numero(d.horas)) }
            var meta by rememberSaveable { mutableStateOf(if (d.meta > 0) Cuentas.numero(d.meta) else "") }
            OutlinedTextField(horas, { horas = it; it.replace(",", ".").toDoubleOrNull()?.takeIf { v -> v in 1.0..120.0 }?.let { v -> guardar(d.copy(horas = v)) } },
                label = { Text(t.s("vhHoras")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedTextField(meta, { meta = it; guardar(d.copy(meta = kotlin.math.abs(Finanzas.monto(it)))) },
                label = { Text(t.s("vhMeta")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            if (e.trabajo > 0) {
                Text(fmt(t.s("vhIng"), "x" to p(e.trabajo)), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                Text(fmt(t.s("vhRes"), "v" to p(e.vh)), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
                if (d.meta > 0 && e.horasMes > 0) {
                    val m = d.meta * e.horasMes
                    Text(fmt(t.s("vhMetaRes"), "v" to p(d.meta), "m" to p(m), "d" to p((m - e.trabajo).coerceAtLeast(0.0))), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    Text(t.s("vhPor"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            } else Text(t.s("vhSin"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
        // Tu mapa de ingresos
        RutaCard {
            Text(t.s("mapaT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("mapaD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            if (e.cats.isEmpty()) Text(t.s("mapaSin"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            e.cats.forEach { x ->
                val pct = x.m / e.total
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(nombreCategoria(Cuentas.Tipo.ING, x.c), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(t.s(if (x.c == "pasivo") "pasivo" else "activo"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(cs.surfaceVariant)) {
                            Box(Modifier.fillMaxWidth(pct.toFloat().coerceIn(0.03f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (x.c == "pasivo") Color(0xFF2F7D4F) else MaterialTheme.colorScheme.tertiary))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(p(x.m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${(pct * 100).roundToInt()} %", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            if (e.cats.isNotEmpty() && e.cats.first().m / e.total >= 0.9) Text(t.s("mapaUna"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = cs.primary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
        }
        // Inventario de habilidades
        RutaCard {
            Text(t.s("invT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("invD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            val pre = t.ll("preguntas")
            t.l("grupos").forEachIndexed { i, g ->
                Text(g, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 12.dp))
                pre.getOrElse(i) { emptyList() }.forEachIndexed { j, q ->
                    var v by rememberSaveable(i, j) { mutableStateOf(d.inv.getOrNull(i)?.getOrNull(j) ?: "") }
                    OutlinedTextField(v, { v = it.take(300)
                        val inv = List(3) { a -> List(3) { b -> if (a == i && b == j) v.trim() else d.inv.getOrNull(a)?.getOrNull(b) ?: "" } }
                        guardar(d.copy(inv = inv)) }, label = { Text(q) }, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
            }
        }
        // Tres caminos para un micronegocio
        RutaCard {
            Text(t.s("negT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("negD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            t.ll("neg").forEachIndexed { i, (n, q, ej) ->
                OutlinedCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).selectable(d.tipo == i, role = Role.RadioButton) { guardar(d.copy(tipo = if (d.tipo == i) -1 else i)) }) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                        RadioButton(d.tipo == i, null); Spacer(Modifier.width(6.dp))
                        Column {
                            Text(n, style = MaterialTheme.typography.titleSmall)
                            Text(q, style = MaterialTheme.typography.bodySmall)
                            Text(ej, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            var idea by rememberSaveable { mutableStateOf(d.idea) }
            OutlinedTextField(idea, { idea = it.take(300) }, label = { Text(t.s("idea")) }, placeholder = { Text(t.s("ideaPh")) }, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedButton(onClick = { guardar(d.copy(idea = idea.trim())) }, enabled = idea.trim() != d.idea, modifier = Modifier.padding(top = 6.dp)) { Text(t.s("guardar")) }
        }
        // Plan para aumentar tus ingresos
        RutaCard {
            Text(t.s("planT"), style = MaterialTheme.typography.titleMedium)
            Text(fmt(t.s("hechos"), "n" to d.plan.size) + " · " + t.s("planD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            val pasos = t.l("pasos")
            t.l("fases").forEachIndexed { f, nombre ->
                Text(nombre, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 12.dp))
                (f * 3 until f * 3 + 3).forEach { k ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(k in d.plan, role = Role.Checkbox) { si ->
                        guardar(d.copy(plan = d.plan.filter { it != k } + if (si) listOf(k) else emptyList())) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(k in d.plan, null); Spacer(Modifier.width(6.dp)); Text(pasos.getOrElse(k) { "" }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(t.s("ref"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
    }
}
