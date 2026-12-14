package com.rutaalacima.app.ui.sie

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.ui.components.rutaViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Cuándo y dónde: intenciones de implementación (igual que la web, 76-si-entonces.js, e iPhone, SiEntonces.swift).
 * Gollwitzer, P. M. (1999). Implementation intentions: Strong effects of simple plans. American Psychologist, 54(7), 493–503.
 * Claves: sie#dia#AAAA-MM-DD y sie#anio#AAAA (workbook "sie"); el paso de la Brújula en mandala#<id>#<paso>#sie ("mandala").
 * Cada plan: <base>#c (cuando), #d (dónde), #h (entonces), #si y #en (si algo se cruza). Ejemplos ya escritos, sin IA.
 */
object SiEntonces {
    const val WB = "sie"
    val CAMPOS = listOf("c", "d", "h", "si", "en")
    fun dia(f: java.time.LocalDate) = "sie#dia#$f"
    fun anio(a: Int) = "sie#anio#$a"
    fun paso(casillaId: Long, p: Int) = "mandala#$casillaId#$p#sie"
    val EJ_DIA = (0..3).map { "sie_ej_dia_$it" }
    val EJ_ANIO = (0..3).map { "sie_ej_anio_$it" }
    /** El ejemplo de cada campamento de la Brújula primero, y dos del día. */
    fun ejPaso(cod: String) = listOf("sie_ej_${cod.lowercase()}".takeIf { cod.isNotBlank() } ?: "sie_ej_vol") + EJ_DIA.take(2)

    /** Quita la palabra que ya pone la plantilla («Cuando», «Entonces», «Si», «en») si la persona la escribió. */
    private fun sin(t: String, vararg palabras: String): String {
        var x = t.trim()
        for (p in palabras.filter { it.isNotBlank() }) if (x.length > p.length && x.startsWith(p, ignoreCase = true) && !x[p.length].isLetter()) { x = x.substring(p.length).trimStart(' ', ',', ':'); break }
        return x
    }
    /** El lugar ya trae su preposición («del SENA», «al lado de la cama»): no se le antepone «en». */
    private val PREP = Regex("^(del|de|al|a|junto|cerca|frente|dentro|fuera|afuera|sobre|bajo|entre|desde|antes|después|despues|donde|camino)\\b", RegexOption.IGNORE_CASE)
    /** Las frases del plan con la plantilla del idioma (iguales en la pantalla y en los informes). */
    fun frasesTexto(ctx: android.content.Context, v: Map<String, String>): List<String> {
        val es = ctx.resources.configuration.locales[0].language == "es"
        val c = sin(v["c"].orEmpty(), ctx.getString(R.string.sie_cuando)); var d = sin(v["d"].orEmpty(), if (es) "en" else "")
        val h = sin(v["h"].orEmpty(), ctx.getString(R.string.sie_entonces)); val si = sin(v["si"].orEmpty(), ctx.getString(R.string.sie_si))
        val en = sin(v["en"].orEmpty(), ctx.getString(R.string.sie_entonces))
        val a = if (c.isNotEmpty() && h.isNotEmpty()) when {
            d.isEmpty() -> ctx.getString(R.string.sie_frase2, c, h)
            es && PREP.containsMatchIn(d) -> ctx.getString(R.string.sie_frase2, c, "$d, $h")
            else -> ctx.getString(R.string.sie_frase, c, d, h)
        } else null
        val b = if (si.isNotEmpty() && en.isNotEmpty()) ctx.getString(R.string.sie_frase_si, si, en) else null
        return listOfNotNull(a, b)
    }
    fun leer(r: Map<String, String>, base: String) = CAMPOS.associateWith { r["$base#$it"].orEmpty() }
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    /** El plan en los informes (PDF), con estilos en línea: vacío si no hay plan. */
    fun informe(ctx: android.content.Context, r: Map<String, String>, base: String, titulo: String): String {
        val fr = frasesTexto(ctx, leer(r, base)); if (fr.isEmpty()) return ""
        return "<div style=\"margin:10px 0;padding:10px 12px;border-radius:8px;background:#F6EEDC;border-left:0;break-inside:avoid\">" +
            "<div style=\"font:700 11px/1.3 sans-serif;color:#86683A;margin-bottom:4px\">${esc(titulo)}</div>" +
            fr.joinToString("") { "<div style=\"font:14px/1.45 Georgia,serif;color:#2B2522\">${esc(it)}</div>" } + "</div>"
    }
    /** Tu año en el informe: la palabra, los anhelos, la cita fija y la carta (igual que la web). */
    fun anioVida(ctx: android.content.Context, a: Int, vida: Map<String, String>, sie: Map<String, String>): String {
        val carta = vida["vida#$a#carta"].orEmpty().trim(); val palabra = vida["vida#$a#palabra"].orEmpty().trim()
        val anhelos = vida["vida#$a#anhelos"].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val cita = informe(ctx, sie, anio(a), ctx.getString(R.string.sie_inf_anio, a))
        if (carta.isEmpty() && palabra.isEmpty() && anhelos.isEmpty() && cita.isEmpty()) return ""
        fun et(t: String) = "<small style=\"display:block;font:600 11px sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#86683A;margin:12px 0 4px\">${esc(t)}</small>"
        return "<h2>${esc(ctx.getString(R.string.inf_tu_anio, a))}</h2>" +
            (if (palabra.isNotEmpty()) et(ctx.getString(R.string.inf_palabra)) + "<p style=\"font:600 20px/1.3 Georgia,serif;color:#6B2A1A;margin:0\">${esc(palabra)}</p>" else "") +
            (if (anhelos.isNotEmpty()) et(ctx.getString(R.string.inf_anhelos)) + "<ul style=\"margin:0;padding-left:18px\">" + anhelos.joinToString("") { "<li>${esc(it)}</li>" } + "</ul>" else "") +
            cita +
            (if (carta.isNotEmpty()) et(ctx.getString(R.string.inf_carta, a)) + "<div style=\"padding:18px 22px;border-radius:10px;background:#FBF8F2;border:1px solid #E8DCC4;font:400 14px/1.7 Georgia,serif\">" +
                carta.split(Regex("\n+")).map { it.trim() }.filter { it.isNotEmpty() }.joinToString("") { "<p style=\"margin:0 0 9px\">${esc(it)}</p>" } + "</div>" else "")
    }
    /** Una línea corta para las tablas (los pasos de la Brújula). */
    fun linea(ctx: android.content.Context, r: Map<String, String>, base: String): String {
        val fr = frasesTexto(ctx, leer(r, base)); if (fr.isEmpty()) return ""
        return "<small style=\"display:block;margin-top:2px;color:#86683A;font-style:italic\">${esc(fr.joinToString(" "))}</small>"
    }
}

class SieViewModel(private val c: AppContainer, private val wb: String) : ViewModel() {
    val r: StateFlow<Map<String, String>> = c.respuestas.observar(wb).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    fun guardar(k: String, v: String) = viewModelScope.launch { c.respuestas.guardar(wb, k, if (v.isBlank()) "" else v) }
}

private fun texto(ctx: android.content.Context, n: String) = ctx.resources.getIdentifier(n, "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else "" }

/** La frase del plan, armada con la plantilla del idioma. */
@Composable
private fun frases(v: Map<String, String>): List<String> = SiEntonces.frasesTexto(LocalContext.current, v)

/** El plan «cuando… en… entonces…», con ejemplos ya escritos y el porqué (Gollwitzer). [enTarjeta] = false para meterlo en un diálogo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiEntoncesCard(wb: String, base: String, ejemplos: List<String>, titulo: String, descripcion: String, enTarjeta: Boolean = true, modifier: Modifier = Modifier) {
    val vm = rutaViewModel(key = "sie-$wb") { SieViewModel(it, wb) }
    val r by vm.r.collectAsState()
    val ctx = LocalContext.current
    val local = remember(base) { mutableStateMapOf<String, String>() }
    val v = SiEntonces.CAMPOS.associateWith { local[it] ?: r["$base#$it"].orEmpty() }
    val poner: (String, String) -> Unit = { k, x -> local[k] = x; vm.guardar("$base#$k", x) }
    var obst by remember(base) { mutableStateOf(false) }
    var porque by remember { mutableStateOf(false) }
    val ejs = ejemplos.map { texto(ctx, it).split("~") }.filter { it.size == 3 }
    val e0 = ejs.firstOrNull() ?: listOf("", "", "")
    val listo = stringResource(R.string.sie_listo)
    val contenido: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Schedule, null, tint = Color(0xFF86683A), modifier = Modifier.size(22.dp).padding(top = 2.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val fr = frases(v)
            val forma = RoundedCornerShape(12.dp)
            Text(if (fr.isEmpty()) stringResource(R.string.sie_vacia) else fr.joinToString("\n"),
                Modifier.fillMaxWidth().clip(forma)
                    .then(if (fr.isEmpty()) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma) else Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .55f)))
                    .padding(12.dp),
                style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Serif,
                fontStyle = if (fr.isEmpty()) FontStyle.Italic else FontStyle.Normal,
                color = if (fr.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
            OutlinedTextField(v["c"]!!, { poner("c", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sie_cuando)) }, placeholder = { Text(e0[0]) }, singleLine = true)
            OutlinedTextField(v["d"]!!, { poner("d", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sie_donde)) }, placeholder = { Text(e0[1]) }, singleLine = true)
            OutlinedTextField(v["h"]!!, { poner("h", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sie_entonces)) }, placeholder = { Text(e0[2]) })
            Text(stringResource(R.string.sie_toca), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ejs.forEach { e ->
                    AssistChip(onClick = { poner("c", e[0]); poner("d", e[1]); poner("h", e[2]); android.widget.Toast.makeText(ctx, listo, android.widget.Toast.LENGTH_SHORT).show() },
                        label = { Text(e[2].replaceFirstChar { it.uppercase() }, maxLines = 2) })
                }
            }
            Desplegable(stringResource(R.string.sie_obst), obst || v["si"]!!.isNotBlank()) { obst = !obst }
            AnimatedVisibility(obst || v["si"]!!.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val o = (0..2).map { texto(ctx, "sie_obs_$it").split("~") }.filter { it.size == 2 }
                    OutlinedTextField(v["si"]!!, { poner("si", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sie_si)) }, placeholder = { Text(o.firstOrNull()?.get(0).orEmpty()) }, singleLine = true)
                    OutlinedTextField(v["en"]!!, { poner("en", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.sie_entonces)) }, placeholder = { Text(o.firstOrNull()?.get(1).orEmpty()) })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        o.forEach { x -> AssistChip(onClick = { poner("si", x[0]); poner("en", x[1]) }, label = { Text(stringResource(R.string.sie_si) + " " + x[0] + "…") }) }
                    }
                }
            }
            Desplegable(stringResource(R.string.sie_porque), porque) { porque = !porque }
            AnimatedVisibility(porque) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.sie_txt), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.sie_ref), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (enTarjeta) RutaCard(modifier) { contenido() }
    else Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f)).padding(12.dp)) { contenido() }
}

@Composable
private fun Desplegable(t: String, abierto: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Icon(if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
    }
}

/** Atajos para los tres lugares. */
@Composable
fun SiEntoncesDia(f: java.time.LocalDate) =
    SiEntoncesCard(SiEntonces.WB, SiEntonces.dia(f), SiEntonces.EJ_DIA, stringResource(R.string.sie_dia_t), stringResource(R.string.sie_dia_d))
@Composable
fun SiEntoncesAnio(a: Int) =
    SiEntoncesCard(SiEntonces.WB, SiEntonces.anio(a), SiEntonces.EJ_ANIO, stringResource(R.string.sie_anio_t, a), stringResource(R.string.sie_anio_d))
@Composable
fun SiEntoncesPaso(casillaId: Long, paso: Int, cod: String) =
    SiEntoncesCard(com.rutaalacima.app.domain.model.Mandala.WORKBOOK, SiEntonces.paso(casillaId, paso), SiEntonces.ejPaso(cod),
        stringResource(R.string.sie_paso_t), stringResource(R.string.sie_paso_d), enTarjeta = false)
