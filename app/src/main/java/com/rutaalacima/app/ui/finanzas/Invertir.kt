package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.rutaalacima.app.ui.components.RutaCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Inversiones accesibles (libro Cima financiera, «Plan de acción para inversiones accesibles»). Igual que la web
 * (82-invertir.js) e iPhone (InvertirVista.swift). Reglas fijas, sin IA; educación, no asesoría (sin marcas):
 *  · ¿listo para invertir? (fondo ≥ 3 meses, costo de la deuda en verde, margen sin rojo);
 *  · presupuesto (% del ingreso prudente, 20 % por defecto) y proyección de ejemplo a 5 años;
 *  · perfil de riesgo con 4 preguntas (suma ≤ 2 conservador, ≤ 5 moderado, si no arriesgado; menos de un año → conservador);
 *  · plan de seis meses (3 fases, 12 pasos). "fin#invertir" { pct, tasa, perfil: [4], plan: [] }.
 */
object Invertir {
    const val CLAVE = "fin#invertir"
    class Tx(val o: JsonObject) {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        fun ll(k: String): List<List<String>> = (o[k] as? JsonArray)?.map { a -> a.jsonArray.map { it.jsonPrimitive.content } }.orEmpty()
        val opciones: List<Pair<String, Int>> get() = (o["opciones"] as? JsonArray)?.map { it.jsonArray.let { a -> a[0].jsonPrimitive.content to a[1].jsonPrimitive.int } }.orEmpty()
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("invertir/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }
    data class Datos(val pct: Double = 20.0, val tasa: Double = 8.0, val perfil: List<Int> = listOf(-1, -1, -1, -1), val plan: List<Int> = emptyList())
    fun leer(resp: Map<String, String>): Datos = runCatching {
        val o = Json.parseToJsonElement(resp[CLAVE] ?: "{}").jsonObject
        Datos(o["pct"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0 } ?: 20.0, o["tasa"]?.jsonPrimitive?.doubleOrNull ?: 8.0,
            (o["perfil"] as? JsonArray)?.map { it.jsonPrimitive.intOrNull ?: -1 }?.let { (it + List(4) { -1 }).take(4) } ?: listOf(-1, -1, -1, -1),
            (o["plan"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.intOrNull }.orEmpty())
    }.getOrDefault(Datos())
    fun escribir(d: Datos) = buildJsonObject {
        put("pct", d.pct); put("tasa", d.tasa); putJsonArray("perfil") { d.perfil.forEach { add(it) } }; putJsonArray("plan") { d.plan.sorted().forEach { add(it) } }
    }.toString()
    /** 0 conservador, 1 moderado, 2 arriesgado; null si falta una respuesta. */
    fun perfil(p: List<Int>): Int? {
        if (p.size < 4 || p.any { it < 0 }) return null
        if (p[0] == 0) return 0
        val s = p.sum(); return if (s <= 2) 0 else if (s <= 5) 1 else 2
    }
}

@Composable
fun InvertirPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Invertir.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    val d = Invertir.leer(libro.respuestas)
    val r = libro.salud(null); val hay = r.suma.ing > 0
    fun ind(k: String) = r.indLibro.firstOrNull { it.k == k }
    fun fmt(s: String, vararg v: Pair<String, Any>) = v.fold(s) { a, (k, x) -> a.replace("{$k}", x.toString()) }
    fun p(v: Double) = plata(v.roundToLong().toDouble())
    fun guardar(n: Invertir.Datos) = vm.ponerFin(Invertir.CLAVE, Invertir.escribir(n))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(t.s("t"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
            Text(t.s("d"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            Text(t.s("aviso"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
        }
        // ¿Listo para invertir?
        RutaCard {
            Text(t.s("listoT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("listoD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            if (!hay) Text(t.s("sinDatos"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) else {
                val listo = listOf((ind("cobertura")?.v ?: 0.0) >= 3, ind("costo")?.color == "verde", ind("margen")?.color.let { it != null && it != "rojo" })
                t.l("chk").forEachIndexed { i, c ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        if (listo.getOrElse(i) { false }) Icon(Icons.Filled.Check, null, tint = Color(0xFF2F7D4F), modifier = Modifier.size(16.dp))
                        else Box(Modifier.padding(top = 2.dp).size(14.dp).border(1.5.dp, cs.onSurfaceVariant, CircleShape))
                        Spacer(Modifier.width(8.dp)); Text(c, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(t.s(if (listo.all { it }) "listoSi" else "listoNo"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = if (listo.all { it }) cs.onSurface else cs.primary,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
            }
        }
        // Presupuesto de inversión
        RutaCard {
            Text(t.s("presT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("presD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            var pct by rememberSaveable { mutableStateOf(Cuentas.numero(d.pct)) }
            var tasa by rememberSaveable { mutableStateOf(Cuentas.numero(d.tasa)) }
            OutlinedTextField(pct, { pct = it; it.replace(",", ".").toDoubleOrNull()?.let { v -> guardar(d.copy(pct = v.coerceIn(1.0, 100.0))) } }, label = { Text(t.s("pct")) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedTextField(tasa, { tasa = it; it.replace(",", ".").toDoubleOrNull()?.let { v -> guardar(d.copy(tasa = v.coerceIn(0.0, 100.0))) } }, label = { Text(t.s("tasa")) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            val ing = r.ingPrudente
            if (ing > 0) {
                val monto = ing * d.pct / 100; val rm = (1 + d.tasa / 100).pow(1.0 / 12) - 1
                val f5 = if (rm > 0) monto * ((1 + rm).pow(60) - 1) / rm else monto * 60
                Text(fmt(t.s("presRes"), "m" to p(monto)), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary, modifier = Modifier.padding(top = 10.dp))
                ind("ahorro")?.v?.let { Text(fmt(t.s("presHoy"), "p" to (it * 100).roundToInt()), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                if (f5 > 0) Text(fmt(t.s("proy"), "f" to p(f5), "a" to p(monto * 60)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            } else Text(t.s("sinDatos"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
        // Perfil de riesgo
        RutaCard {
            Text(t.s("perfT"), style = MaterialTheme.typography.titleMedium)
            Text(t.s("perfD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            val ops = t.ll("ops")
            t.l("preg").forEachIndexed { i, q ->
                Text("${i + 1}. $q", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                ops.getOrElse(i) { emptyList() }.forEachIndexed { j, o ->
                    val sel = d.perfil.getOrNull(i) == j
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).background(if (sel) cs.surfaceVariant else Color.Transparent)
                        .selectable(sel, role = Role.RadioButton) { guardar(d.copy(perfil = d.perfil.toMutableList().also { it[i] = j })) }.padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) { RadioButton(sel, null); Spacer(Modifier.width(6.dp)); Text(o, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            Invertir.perfil(d.perfil)?.let { pf ->
                Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(12.dp)) {
                    Text(t.l("perfiles").getOrElse(pf) { "" }, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif), color = cs.primary)
                    Text(t.l("perfilD").getOrElse(pf) { "" }, style = MaterialTheme.typography.bodyMedium)
                    if (d.perfil[0] == 0 && d.perfil.sum() > 2) Text(t.s("corto"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                Text(t.s("opcT"), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                val riesgo = t.l("riesgo")
                t.opciones.filter { it.second <= pf }.forEach { (n, rr) ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.clip(RoundedCornerShape(50)).background(cs.surfaceVariant).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(listOf(Color(0xFF2F7D4F), Color(0xFFC98A12), Color(0xFFB3261E))[rr])); Spacer(Modifier.width(4.dp))
                            Text(riesgo.getOrElse(rr) { "" }, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(8.dp)); Text(n, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        // Plan de seis meses
        RutaCard {
            Text(t.s("planT"), style = MaterialTheme.typography.titleMedium)
            Text(fmt(t.s("hechos"), "n" to d.plan.size) + " · " + t.s("planD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            val pasos = t.l("pasos")
            t.l("fases").forEachIndexed { f, nombre ->
                Text(nombre, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 12.dp))
                (f * 4 until f * 4 + 4).forEach { k ->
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
