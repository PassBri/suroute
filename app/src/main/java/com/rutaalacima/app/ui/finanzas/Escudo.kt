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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.ui.components.RutaCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Escudo de protección financiera. Igual que la web (79-escudo.js) e iPhone (EscudoVista.swift). Reglas fijas, sin IA.
 * Libros: Ascenso financiero («Protección financiera», «Prevención de estafas») y Cima financiera («Primeros auxilios»).
 *  · 14 protecciones en 5 capas; tres se miden con las cifras (fondo ≥ 3 meses, cuotas ≤ 30 %, nada sobre la usura).
 *  · Mapa de riesgos, continuidad de ingresos con plan B, detector de estafas y primeros auxilios (plan de 4 semanas).
 *  · "fin#escudo" { items: { clave: "si" | "no" | "na" }, planB } y "fin#auxilios" [índices hechos].
 */
object Escudo {
    const val CLAVE = "fin#escudo"; const val AUX = "fin#auxilios"

    class Tx(val o: JsonObject) {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        fun par(g: String, k: String): Pair<String, String> = o[g]?.jsonObject?.get(k)?.jsonArray?.let { it[0].jsonPrimitive.content to it[1].jsonPrimitive.content } ?: (k to "")
        fun capa(k: String) = o["capas"]?.jsonObject?.get(k)?.jsonPrimitive?.content ?: k
        data class Def(val k: String, val capa: String, val auto: Boolean, val puedeNa: Boolean)
        val lista: List<Def> get() = o["lista"]!!.jsonArray.map { it.jsonArray.let { a -> Def(a[0].jsonPrimitive.content, a[1].jsonPrimitive.content, a[2].jsonPrimitive.boolean, a[3].jsonPrimitive.boolean) } }
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("escudo/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }

    fun marcas(resp: Map<String, String>): Map<String, String> = runCatching {
        Json.parseToJsonElement(resp[CLAVE] ?: "{}").jsonObject["items"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty()
    }.getOrDefault(emptyMap())
    fun planB(resp: Map<String, String>): String = runCatching { Json.parseToJsonElement(resp[CLAVE] ?: "{}").jsonObject["planB"]?.jsonPrimitive?.content ?: "" }.getOrDefault("")
    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
    fun escribir(items: Map<String, String>, planB: String) =
        "{\"items\":{" + items.entries.sortedBy { it.key }.joinToString(",") { "${q(it.key)}:${q(it.value)}" } + "},\"planB\":${q(planB)}}"
    fun auxilios(resp: Map<String, String>): List<Int> = runCatching { Json.parseToJsonElement(resp[AUX] ?: "[]").jsonArray.map { it.jsonPrimitive.int } }.getOrDefault(emptyList())

    data class Item(val k: String, val capa: String, val auto: Boolean, val puedeNa: Boolean, val v: String?)
    data class Estado(val items: List<Item>, val pct: Int, val cuentan: Int, val riesgos: List<Pair<String, String>>, val hay: Boolean, val cob: Double?, val gastosMin: Double, val crisis: Boolean)

    fun estado(libro: Libro, t: Tx): Estado {
        val r = libro.salud(null); val hay = r.suma.ing > 0
        fun ind(k: String) = r.indLibro.firstOrNull { it.k == k }
        val cob = ind("cobertura")?.v; val carga = ind("carga")?.v; val costo = ind("costo")?.color; val margen = ind("margen")?.color
        val auto = mapOf(
            "fondo" to if (!hay || cob == null) null else if (cob >= 3) "si" else if (cob >= 1) "parcial" else "no",
            "carga" to if (!hay || carga == null) null else if (carga <= 0.3) "si" else "no",
            "usura" to if (!hay || costo == null) null else if (costo != "rojo") "si" else "no")
        val m = marcas(libro.respuestas)
        val items = t.lista.map { d -> Item(d.k, d.capa, d.auto, d.puedeNa, if (d.auto) auto[d.k] else m[d.k] ?: "") }
        val cuentan = items.filter { it.v != "na" && !(it.auto && it.v == null) }
        val pts = cuentan.sumOf { when (it.v) { "si" -> 1.0; "parcial" -> 0.5; else -> 0.0 } }
        val pct = if (cuentan.isEmpty()) 0 else (pts / cuentan.size * 100).roundToInt()
        fun v(k: String) = items.firstOrNull { it.k == k }?.v
        val ings = r.suma.categorias.filterKeys { it.first == Cuentas.Tipo.ING }.values
        val mayor = if (hay && ings.isNotEmpty()) ings.max() / r.suma.ing else 0.0
        val R = mutableListOf<Pair<String, String>>()
        if (hay && cob != null && cob < 1) R += "sinfondo" to "alto"
        if (margen == "rojo") R += "deficit" to "alto"
        if (costo == "rojo") R += "usura" to "alto"
        if (carga != null && carga > 0.35) R += "carga" to "alto" else if (carga != null && carga > 0.3) R += "carga" to "medio"
        if (mayor >= 0.9) R += "unafuente" to "medio"
        if (v("salud") == "no") R += "salud" to "alto"
        if (v("vida") == "no") R += "vida" to "medio"
        if (v("bienes") == "no") R += "bienes" to "medio"
        if (listOf("dospasos", "alertas", "claves").any { v(it) == "no" }) R += "digital" to "medio"
        val riesgos = R.filter { it.second == "alto" } + R.filter { it.second == "medio" }
        return Estado(items, pct, cuentan.size, riesgos, hay, cob, r.gastosMin, riesgos.any { it.first == "deficit" || it.first == "sinfondo" })
    }
}

private val VERDE_E = Color(0xFF2F7D4F); private val AMBAR_E = Color(0xFF9A6A0E); private val ROJO_E = Color(0xFFB3261E)

@Composable
fun EscudoPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Escudo.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    val e = Escudo.estado(libro, t)
    val marcas = Escudo.marcas(libro.respuestas)
    fun fmt(s: String, vararg v: Pair<String, Any>) = v.fold(s) { a, (k, x) -> a.replace("{$k}", x.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(t.s("t"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
            Text(t.s("d"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        // Tu escudo
        RutaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { e.pct / 100f }, modifier = Modifier.size(80.dp), color = MaterialTheme.colorScheme.tertiary, trackColor = cs.surfaceVariant, strokeWidth = 7.dp)
                    Text("${e.pct} %", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.primary)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(t.s("escT"), style = MaterialTheme.typography.titleMedium)
                    Text(t.s(when { e.pct < 40 -> "b0"; e.pct < 75 -> "b1"; else -> "b2" }), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                    Text(t.s("escD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
            t.l("orden").forEach { capa ->
                Text(t.capa(capa), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
                e.items.filter { it.capa == capa }.forEach { x ->
                    val (tit, por) = t.par("items", x.k)
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .5f)).padding(10.dp)) {
                        Text(tit, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(por, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        if (x.auto) {
                            val (txt, col) = when (x.v) { null -> t.s("sinDatos") to cs.onSurfaceVariant; "si" -> t.s("si") + " · " + t.s("auto") to VERDE_E
                                "parcial" -> t.s("parcial") + " · " + t.s("auto") to AMBAR_E; else -> t.s("no") + " · " + t.s("auto") to ROJO_E }
                            Text(txt, style = MaterialTheme.typography.labelMedium, color = col, modifier = Modifier.padding(top = 6.dp))
                        } else Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (listOf("si", "no") + if (x.puedeNa) listOf("na") else emptyList()).forEach { op ->
                                FilterChip(x.v == op, onClick = {
                                    val nuevo = marcas.toMutableMap(); if (x.v == op) nuevo.remove(x.k) else nuevo[x.k] = op
                                    vm.ponerFin(Escudo.CLAVE, Escudo.escribir(nuevo, Escudo.planB(libro.respuestas)))
                                }, label = { Text(t.s(op)) })
                            }
                        }
                    }
                }
            }
            Text(t.s("ref"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
        // Mapa de riesgos
        RutaCard {
            Text(t.s("mapaT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("mapaD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
            if (e.riesgos.isEmpty()) Text(t.s("sinRiesgos"), style = MaterialTheme.typography.bodyMedium)
            e.riesgos.forEach { (k, n) ->
                val (tit, acc) = t.par("riesgos", k)
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Row(Modifier.clip(RoundedCornerShape(50)).background(cs.surfaceVariant).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (n == "alto") ROJO_E else Color(0xFFC98A12))); Spacer(Modifier.width(4.dp))
                        Text(t.s(n), style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column { Text(tit, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold); Text(acc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
            }
        }
        // Continuidad de ingresos
        RutaCard {
            Text(t.s("contT"), style = MaterialTheme.typography.titleMedium)
            val meses = e.cob?.let { if (it < 1) t.s("menosMes") else fmt(t.s("meses"), "n" to NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(it)) }
            Text(if (e.hay && meses != null) fmt(t.s("contD"), "m" to meses, "g" to plata(e.gastosMin.roundToInt().toDouble())) else t.s("contSin"),
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            var plan by rememberSaveable { mutableStateOf(Escudo.planB(libro.respuestas)) }
            OutlinedTextField(plan, { plan = it.take(400) }, label = { Text(t.s("planB")) }, placeholder = { Text(t.s("planBPh")) }, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            OutlinedButton(onClick = { vm.ponerFin(Escudo.CLAVE, Escudo.escribir(marcas, plan.trim())) }, enabled = plan.trim() != Escudo.planB(libro.respuestas), modifier = Modifier.padding(top = 8.dp)) { Text(t.s("guardar")) }
        }
        // ¿Es una estafa?
        RutaCard {
            Text(t.s("estT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("estD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
            val sen = remember { mutableStateListOf<Int>() }
            t.l("senales").forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(i in sen, role = Role.Checkbox) { if (it) sen += i else sen -= i }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(i in sen, null); Spacer(Modifier.width(6.dp)); Text(s, style = MaterialTheme.typography.bodyMedium)
                }
            }
            val n = sen.size
            Text(when (n) { 0 -> t.s("estOk"); 1 -> t.s("estUna"); else -> fmt(t.s("estAlerta"), "n" to n) }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                color = if (n > 0) cs.primary else cs.onSurface, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
        }
        // Primeros auxilios financieros
        RutaCard {
            val hechos = Escudo.auxilios(libro.respuestas)
            var abierto by rememberSaveable { mutableStateOf(e.crisis) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { abierto = !abierto }, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.s("auxT"), style = MaterialTheme.typography.titleMedium)
                    Text(fmt(t.s("auxHechos"), "n" to hechos.size), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Icon(if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
            if (abierto) {
                Text(t.s("auxD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                val aux = t.l("aux"); val sem = t.l("semanas")
                sem.forEachIndexed { s, nombre ->
                    Text(nombre, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
                    (s * 4 until s * 4 + 4).forEach { i ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(i in hechos, role = Role.Checkbox) { si ->
                            vm.ponerFin(Escudo.AUX, (hechos.filter { it != i } + if (si) listOf(i) else emptyList()).sorted().joinToString(",", "[", "]"))
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(i in hechos, null); Spacer(Modifier.width(6.dp)); Text(aux.getOrElse(i) { "" }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Text(t.s("auxNota") + " " + t.s("auxRef"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}
