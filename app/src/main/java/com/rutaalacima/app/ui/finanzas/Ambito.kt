package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import com.rutaalacima.app.util.hoy
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToLong

/**
 * ¿De quién son estas finanzas? Solo yo, en pareja o en familia. Igual que la web (83-ambito.js) e iPhone (AmbitoVista.swift).
 * Una persona anota por todos y marca de quién es cada movimiento (Mov.q y Fijo.q: "yo", el id de una persona o null = de
 * todos). Los indicadores, el diagnóstico y el informe se calculan sobre el total, como siempre.
 * "fin#ambito" { modo: "personal" | "pareja" | "familia", miembros: [{ id, n }] }. Las personas no se borran al volver a
 * «Solo yo»: solo se ocultan. Con cuentas de una sola persona, las bandas dicen «finanzas sanas» en vez de «hogar sano».
 */
object Ambito {
    const val CLAVE = "fin#ambito"
    val MODOS = listOf("personal", "pareja", "familia")
    class Tx(val o: JsonObject) {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        val pares: List<Pair<String, String>> get() = (o["pares"] as? JsonArray)?.map { it.jsonArray.let { a -> a[0].jsonPrimitive.content to a[1].jsonPrimitive.content } }.orEmpty()
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("ambito/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }
    data class Miembro(val id: String, val n: String)
    data class Datos(val modo: String = "personal", val miembros: List<Miembro> = emptyList()) {
        /** Solo de una persona (también si eligió pareja o familia y aún no agregó a nadie). */
        val personal get() = modo == "personal" || miembros.isEmpty()
        /** Las agregadas que se ven: en pareja, solo una. */
        val visibles get() = if (modo == "pareja") miembros.take(1) else miembros
    }
    /** El de la última lectura del libro (lo pone CuentasViewModel): decide los textos de las bandas en todas partes. */
    @Volatile var actual = Datos()
    fun leer(resp: Map<String, String>): Datos = runCatching {
        val o = Json.parseToJsonElement(resp[CLAVE] ?: "{}").jsonObject
        Datos(o["modo"]?.jsonPrimitive?.content?.takeIf { it in MODOS } ?: "personal",
            (o["miembros"] as? JsonArray)?.mapNotNull { e -> val x = e.jsonObject; val id = x["id"]?.jsonPrimitive?.content; val n = x["n"]?.jsonPrimitive?.content
                if (id.isNullOrBlank() || n.isNullOrBlank()) null else Miembro(id, n.take(40)) }.orEmpty())
    }.getOrDefault(Datos())
    fun escribir(d: Datos) = buildJsonObject {
        put("modo", d.modo); putJsonArray("miembros") { d.miembros.forEach { m -> addJsonObject { put("id", m.id); put("n", m.n) } } }
    }.toString()
    /** «Yo» y las personas visibles (vacío si las cuentas son solo de una persona): (id, nombre). */
    fun personas(ctx: Context, resp: Map<String, String>): List<Pair<String, String>> = leer(resp).let { d ->
        if (d.personal) emptyList() else listOf("yo" to textos(ctx).s("yo")) + d.visibles.map { it.id to it.n } }
    /** El nombre de quien es un movimiento (null o vacío = de todos). */
    fun nombre(ctx: Context, q: String?, d: Datos = actual): String {
        val t = textos(ctx)
        return when { q.isNullOrEmpty() -> t.s("hogar"); q == "yo" -> t.s("yo"); else -> d.visibles.firstOrNull { it.id == q }?.n ?: t.s("hogar") }
    }
    /** Los textos de las bandas: «hogar sano» con cuentas de varios; «finanzas sanas» con cuentas de una persona. */
    fun txt(ctx: Context, s: String): String = if (actual.personal) textos(ctx).pares.fold(s) { a, (h, p) -> a.replace(h, p) } else s
    fun txt(ctx: Context, id: Int): String = txt(ctx, ctx.getString(id))
    /** Lo que entró y salió a nombre de cada uno en esos días: (nombre, entró, salió). «De todos» solo si tiene algo. */
    fun reparto(ctx: Context, libro: Libro, dia: (String) -> Boolean): List<Triple<String, Double, Double>> {
        val d = leer(libro.respuestas); if (d.personal) return emptyList()
        val ids = listOf("") + "yo" + d.visibles.map { it.id }
        val ing = DoubleArray(ids.size); val sal = DoubleArray(ids.size)
        libro.dias.filterKeys(dia).values.flatten().filter { !it.prog }.forEach { x ->
            val i = ids.indexOf(x.q.orEmpty()).takeIf { it >= 0 } ?: 0
            if (x.t == "ing") ing[i] += x.m else sal[i] += x.m
        }
        return ids.indices.filter { it > 0 || ing[it] != 0.0 || sal[it] != 0.0 }.map { Triple(nombre(ctx, ids[it], d), ing[it], sal[it]) }
    }
    /** Para el informe en PDF: de quién son las cuentas y el reparto del periodo. */
    fun informeHtml(ctx: Context, libro: Libro, dia: (String) -> Boolean, plata: (Double) -> String, esc: (String) -> String): String {
        val d = leer(libro.respuestas); if (d.personal) return ""
        val t = textos(ctx); val i = MODOS.indexOf(d.modo)
        val nombres = (listOf(t.s("yo")) + d.visibles.map { it.n }).joinToString(", ")
        val l = reparto(ctx, libro, dia).filter { it.second != 0.0 || it.third != 0.0 }
        fun p(v: Double) = plata(v.roundToLong().toDouble())
        return "<div class=\"amb-inf\"><p>${esc(t.l("informe").getOrElse(i) { "" }.replace("{n}", nombres))}</p>" +
            (if (l.isEmpty()) "" else "<table class=\"amb-rep\"><thead><tr><th>${esc(t.s("quien"))}</th><th class=\"num\">${esc(t.s("entro"))}</th><th class=\"num\">${esc(t.s("salio"))}</th></tr></thead><tbody>" +
                l.joinToString("") { "<tr><td>${esc(it.first)}</td><td class=\"num\">${p(it.second)}</td><td class=\"num\">${p(it.third)}</td></tr>" } + "</tbody></table>") + "</div>"
    }
    fun resumen(ctx: Context, resp: Map<String, String>): String {
        val t = textos(ctx); val d = leer(resp)
        return if (d.personal) t.l("resumen").firstOrNull().orEmpty()
        else t.l("resumen").getOrElse(MODOS.indexOf(d.modo)) { "" }.replace("{n}", (listOf(t.s("yo")) + d.visibles.map { it.n }).joinToString(", "))
    }
}

/** «¿De quién?»: De todos, Yo y cada persona, en chips que se deslizan si no caben. */
@Composable
fun QuienChips(personas: List<Pair<String, String>>, actual: String, modifier: Modifier = Modifier, onElegir: (String) -> Unit) {
    val ctx = LocalContext.current; val t = remember { Ambito.textos(ctx) }
    Column(modifier) {
        Text(t.s("quien"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("" to t.s("hogar")) + personas).forEach { (id, n) -> FilterChip(selected = actual == id, onClick = { onElegir(id) }, label = { Text(n, maxLines = 1) }) }
        }
    }
}

@Composable
fun AmbitoPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Ambito.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    val d = Ambito.leer(libro.respuestas)
    fun guardar(n: Ambito.Datos) = vm.ponerFin(Ambito.CLAVE, Ambito.escribir(n))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        com.rutaalacima.app.ui.components.RutaCard {
            Text(t.s("t"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = cs.primary)
            Text(t.s("d"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            val modos = t.l("modos"); val desc = t.l("modosD")
            Ambito.MODOS.forEachIndexed { i, k ->
                val sel = d.modo == k
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                    .border(1.dp, if (sel) cs.primary else cs.outlineVariant, RoundedCornerShape(14.dp))
                    .background(if (sel) cs.secondaryContainer.copy(alpha = .45f) else Color.Transparent)
                    .selectable(sel, role = Role.RadioButton) { guardar(d.copy(modo = k)) }.heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(sel, null); Spacer(Modifier.width(8.dp))
                    Column { Text(modos.getOrElse(i) { k }, style = MaterialTheme.typography.titleSmall); Text(desc.getOrElse(i) { "" }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
            }
        }
        if (d.modo != "personal") {
            com.rutaalacima.app.ui.components.RutaCard {
                Text(t.s("miembrosT"), style = MaterialTheme.typography.titleMedium)
                Text(t.s("miembrosD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                (listOf(Ambito.Miembro("yo", t.s("yo"))) + d.visibles).forEachIndexed { i, m ->
                    if (i > 0) HorizontalDivider(color = cs.outlineVariant)
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(cs.surfaceVariant), contentAlignment = Alignment.Center) {
                            Text(m.n.take(1).uppercase(), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), color = cs.primary, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.width(10.dp)); Text(m.n, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (m.id != "yo") IconButton({ guardar(d.copy(miembros = d.miembros.filter { it.id != m.id })) }) {
                            Icon(Icons.Filled.Delete, t.s("quitar").replace("{n}", m.n), tint = cs.onSurfaceVariant)
                        }
                    }
                }
                if (d.modo == "pareja" && d.miembros.isNotEmpty()) Text(t.s("pareja1"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                else {
                    var nombre by rememberSaveable { mutableStateOf("") }
                    val agregar = { val n = nombre.trim().take(40); if (n.isNotEmpty()) { guardar(d.copy(miembros = d.miembros + Ambito.Miembro("p" + System.currentTimeMillis(), n))); nombre = "" } }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(nombre, { nombre = it.take(40) }, placeholder = { Text(t.s("nombre")) }, singleLine = true, modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { agregar() }))
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(onClick = agregar, enabled = nombre.isNotBlank(), modifier = Modifier.size(52.dp)) { Icon(Icons.Filled.Add, t.s("agregar")) }
                    }
                }
                Text(t.s("nota"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
            }
            if (d.miembros.isNotEmpty()) com.rutaalacima.app.ui.components.RutaCard {
                Text(t.s("repartoT"), style = MaterialTheme.typography.titleMedium)
                Text(t.s("repartoD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                val ym = YearMonth.from(hoy()).toString()
                val l = Ambito.reparto(ctx, libro) { it.startsWith(ym) }
                if (l.none { it.second != 0.0 || it.third != 0.0 }) Text(t.s("sinMovs"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                else {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Spacer(Modifier.weight(1.2f))
                        Text(t.s("entro"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.End)
                        Text(t.s("salio"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.End)
                    }
                    l.forEach { (n, i, s) ->
                        HorizontalDivider(color = cs.outlineVariant)
                        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(n, Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(plata(i.roundToLong().toDouble()), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                            Text(plata(s.roundToLong().toDouble()), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                        }
                    }
                }
            }
        }
    }
}
