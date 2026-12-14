package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.domain.model.IndLibro
import com.rutaalacima.app.ui.components.RutaCard
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Semáforo de crédito (libro Cargas financieras), dentro de «Salir de deudas». Igual que la web (80-cargas.js) e iPhone
 * (CargasVista.swift). Reglas fijas, sin IA; completa el plan de deudas sin cambiarlo:
 *  · el color de cada deuda por su tasa E.A. (verde hasta 20 %, amarillo hasta la usura, rojo sobre la usura), su tipo y
 *    sus meses de cuota (saldo ÷ mínimo, el índice del método Cash Flow);
 *  · la regla del 30 % aplicada a deudas con el ingreso prudente (cuánto extra cabe) y las 5 señales de sobreendeudamiento.
 */
object Cargas {
    class Tx(val o: JsonObject) {
        fun s(k: String) = (o[k] as? JsonPrimitive)?.content ?: k
        fun l(k: String) = (o[k] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
    }
    private var cache: Pair<String, Tx>? = null
    fun textos(ctx: Context): Tx {
        val idioma = Locale.getDefault().language.let { if (it in listOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")) it else "es" }
        cache?.let { if (it.first == idioma) return it.second }
        fun leer(l: String) = Json.parseToJsonElement(ctx.assets.open("cargas/$l.json").bufferedReader().use { it.readText() }).jsonObject
        return Tx(runCatching { leer(idioma) }.getOrElse { leer("es") }).also { cache = idioma to it }
    }
    /** El color de una deuda por su tasa efectiva anual ("" si no tiene tasa). */
    fun color(tasa: Double) = when { tasa <= 0 -> ""; tasa <= 20 -> "verde"; tasa <= IndLibro.USURA_EA -> "amarillo"; else -> "rojo" }
}

private fun colorSem(c: String) = when (c) { "verde" -> Color(0xFF2F7D4F); "amarillo" -> Color(0xFFC98A12); "rojo" -> Color(0xFFB3261E); else -> Color(0xFF8A8A8A) }

@Composable
fun SemaforoCredito(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val t = remember { Cargas.textos(ctx) }
    val cs = MaterialTheme.colorScheme
    fun fmt(s: String, vararg v: Pair<String, Any>) = v.fold(s) { a, (k, x) -> a.replace("{$k}", x.toString()) }
    fun p(v: Double) = plata(v.roundToLong().toDouble())
    val nf = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
    val vivas = libro.deudas.filter { it.actual > 0 }
    RutaCard {
        Text(t.s("t"), style = MaterialTheme.typography.titleMedium)
        Text(t.s("d"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        vivas.sortedByDescending { it.deuda.tasa }.forEach { x ->
            val c = Cargas.color(x.deuda.tasa); val mn = x.deuda.minimo
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Row(Modifier.clip(RoundedCornerShape(50)).background(cs.surfaceVariant).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colorSem(c))); Spacer(Modifier.width(4.dp))
                    Text(if (c.isEmpty()) t.s("sinTasa") else t.s(c), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(x.deuda.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    val partes = listOfNotNull(
                        x.deuda.tasa.takeIf { it > 0 }?.let { "${nf.format(it)} % E.A." },
                        t.s(if (x.deuda.tipo == "buena") "buena" else "mala"),
                        if (mn > 0) fmt(t.s("cfi"), "n" to nf.format(x.actual / mn)) else null)
                    Text(partes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
        if (vivas.isNotEmpty()) Text(t.s("cfiNota"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        // La regla del 30 %
        Text(t.s("reglaT"), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
        val ing = libro.salud(null).ingPrudente
        val tope = ing * 0.3; val minimos = vivas.sumOf { it.deuda.minimo }; val extra = (tope - minimos).coerceAtLeast(0.0)
        if (ing <= 0) Text(t.s("reglaSin"), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        else {
            Text(fmt(t.s("reglaD"), "x" to p(tope)), style = MaterialTheme.typography.bodyMedium)
            if (minimos > tope) Text(fmt(t.s("reglaPasa"), "m" to p(minimos)), style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(top = 4.dp))
            else {
                Text(fmt(t.s("reglaOk"), "m" to p(minimos), "e" to p(extra)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                val e = extra.roundToLong().toDouble()
                if (e >= 1000 && kotlin.math.abs(libro.deudasDatos.extra - e) > 1)
                    OutlinedButton(onClick = { vm.deudaExtra(e) }, modifier = Modifier.padding(top = 6.dp)) { Text(fmt(t.s("reglaUsar"), "e" to p(e))) }
            }
        }
        // Señales de sobreendeudamiento (no se guardan)
        Text(t.s("senT"), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), modifier = Modifier.padding(top = 14.dp))
        Text(t.s("senD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        val sen = remember { mutableStateListOf<Int>() }
        t.l("senales").forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(i in sen, role = Role.Checkbox) { if (it) sen += i else sen -= i }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(i in sen, null); Spacer(Modifier.width(6.dp)); Text(s, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(if (sen.isEmpty()) t.s("senOk") else fmt(t.s("senAlerta"), "n" to sen.size), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            color = if (sen.isEmpty()) cs.onSurface else cs.primary,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(10.dp))
        Text(t.s("ref"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
    }
}
