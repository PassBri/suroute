package com.rutaalacima.app.ui.plan

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/* Planes y servicios de referencia (todavía no se cobra), igual que la web (14b-precios.js).
 * El catálogo y sus textos en 12 idiomas están en assets/planes/precios.json. */

private class Oferta(val id: String, val grupo: String, val plan: String, val periodo: String, val precio: Double, val destacado: Boolean,
                     val nombre: String, val lema: String, val duracion: String, val incluye: List<String>)
private class Catalogo(val items: List<Oferta>, val ui: Map<String, String>) { fun t(k: String) = ui[k] ?: k }

private fun cargar(ctx: Context): Catalogo? = runCatching {
    val o = JSONObject(ctx.assets.open("planes/precios.json").bufferedReader().use { it.readText() })
    val textos = o.getJSONObject("textos"); val idioma = Locale.getDefault().language.let { if (textos.has(it)) it else "es" }
    val tx = textos.getJSONObject(idioma); val uiJ = tx.getJSONObject("ui"); val itJ = tx.getJSONObject("items")
    val ui = uiJ.keys().asSequence().associateWith { uiJ.getString(it) }
    val arr = o.getJSONArray("items")
    Catalogo((0 until arr.length()).map { k -> val x = arr.getJSONObject(k); val t = itJ.optJSONObject(x.getString("id"))
        Oferta(x.getString("id"), x.getString("grupo"), x.getString("plan"), x.getString("periodo"), x.getDouble("precio"), x.optBoolean("destacado"),
            t?.optString("nombre").orEmpty(), t?.optString("lema").orEmpty(), t?.optString("duracion").orEmpty(),
            t?.optJSONArray("incluye")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()) }, ui)
}.getOrNull()

private fun pesos(v: Double) = "$" + NumberFormat.getIntegerInstance(Locale("es", "CO")).format(v.roundToInt())
private fun llenar(t: String, vararg p: Pair<String, String>) = p.fold(t) { a, (k, v) -> a.replace("{$k}", v) }

@Composable
fun PreciosPlan() {
    val ctx = LocalContext.current
    val c = remember { cargar(ctx) } ?: return
    var anual by rememberSaveable { mutableStateOf(false) }
    val xs = c.items
    fun de(plan: String, periodo: String) = xs.firstOrNull { it.plan == plan && it.periodo == periodo }
    val ahorroMax = listOf("cima", "ascenso", "expedicion").maxOf { p -> val m = de(p, "mes"); val a = de(p, "anio")
        if (m != null && a != null) ((m.precio * 12 - a.precio) / (m.precio * 12) * 100).roundToInt() else 0 }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(c.t("planes"), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
        Text(c.t("planes_d"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(!anual, { anual = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(c.t("mensual")) }
            SegmentedButton(anual, { anual = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(c.t("anual") + " · " + llenar(c.t("ahorra_hasta"), "p" to "$ahorroMax")) }
        }
        // Gratis para siempre
        xs.firstOrNull { it.id == "base" }?.let { b ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Terrain, null, tint = MaterialTheme.colorScheme.secondary)
                    Column(Modifier.weight(1f)) { Text(c.t("gratis_t"), style = MaterialTheme.typography.titleSmall)
                        Text(b.incluye.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("$0", fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        listOf("cima" to "l_cima", "ascenso" to "l_ascenso", "expedicion" to "l_expedicion").forEach { (plan, linea) ->
            val m = de(plan, "mes"); val a = de(plan, "anio"); val u = de(plan, "unico"); val ref = m ?: a ?: return@forEach
            val p = if (anual && a != null) a else ref; val ahorro = if (m != null && a != null) m.precio * 12 - a.precio else 0.0
            val nota = when {
                p.periodo == "anio" && ahorro > 0 -> llenar(c.t("equivale"), "v" to pesos(p.precio / 12), "a" to pesos(ahorro), "p" to "${(ahorro / (m!!.precio * 12) * 100).roundToInt()}")
                !anual && a != null && ahorro > 0 -> llenar(c.t("o_anual"), "v" to pesos(a.precio), "a" to pesos(ahorro))
                else -> ""
            }
            val sep = if (plan == "expedicion" && m != null) { val cm = de("cima", "mes"); val am = de("ascenso", "mes"); if (cm != null && am != null) cm.precio + am.precio - m.precio else 0.0 } else 0.0
            TarjetaOferta(c.t(linea), ref.nombre, ref.lema, pesos(p.precio), c.t(if (p.periodo == "anio") "al_anio" else "al_mes"), nota,
                if (sep > 0) llenar(c.t("separados"), "v" to pesos(sep)) else "", ref.incluye, if (ref.destacado) c.t("mejor") else "", c.t("prox"),
                u?.let { Triple(it.nombre, it.incluye.firstOrNull().orEmpty(), pesos(it.precio)) })
        }
        Spacer(Modifier.height(6.dp))
        Text(c.t("uno"), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
        Text(c.t("uno_d"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        xs.filter { it.grupo == "servicio" }.forEach { x ->
            TarjetaOferta(x.duracion, x.nombre, "", pesos(x.precio), c.t("pago_unico"), "", "", x.incluye, if (x.destacado) c.t("recomendado") else "", c.t("prox"), null)
        }
        Spacer(Modifier.height(6.dp))
        Text(c.t("grupo"), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
        Text(c.t("grupo_d"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            xs.filter { it.grupo == "grupal" }.forEachIndexed { k, x ->
                if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(x.nombre, style = MaterialTheme.typography.titleSmall)
                        Text(x.duracion, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(x.incluye.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(pesos(x.precio), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        MuestrasInformes()
        Text(c.t("pie") + " " + androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.plan_alcance), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        val abrir = androidx.compose.ui.platform.LocalUriHandler.current
        androidx.compose.material3.TextButton({ runCatching { abrir.openUri(com.rutaalacima.app.ui.legal.Legal.url(com.rutaalacima.app.ui.legal.Legal.Doc.CUMBRE)) } }, Modifier.fillMaxWidth()) {
            Text(androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.legal_cumbre)) }
    }
}

/** Muestras de los informes en PDF (datos ficticios): lo que de verdad recibe quien toma un plan. Al tocar una se ve en grande. */
@Composable
private fun MuestrasInformes() {
    val xs = listOf(com.rutaalacima.app.R.drawable.muestra_fin_resumen to com.rutaalacima.app.R.string.plan_mu_1, com.rutaalacima.app.R.drawable.muestra_fin_plan to com.rutaalacima.app.R.string.plan_mu_2,
        com.rutaalacima.app.R.drawable.muestra_fin_montana to com.rutaalacima.app.R.string.plan_mu_3, com.rutaalacima.app.R.drawable.muestra_bru_resumen to com.rutaalacima.app.R.string.plan_mu_4,
        com.rutaalacima.app.R.drawable.muestra_bru_mis9 to com.rutaalacima.app.R.string.plan_mu_5)
    var abierta by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.plan_mu_t), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
        Text(androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.plan_mu_d), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(xs.size) { i -> val (img, t) = xs[i]
                Card(onClick = { abierta = i }, Modifier.width(170.dp), shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(img), androidx.compose.ui.res.stringResource(t),
                        Modifier.fillMaxWidth().height(240.dp).background(Color.White), contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = androidx.compose.ui.Alignment.TopCenter)
                    Text(androidx.compose.ui.res.stringResource(t), Modifier.padding(10.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Text(androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.plan_mu_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    abierta?.let { i -> val (img, t) = xs[i]
        androidx.compose.ui.window.Dialog(onDismissRequest = { abierta = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.padding(12.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(androidx.compose.ui.res.stringResource(t), Modifier.weight(1f), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        androidx.compose.material3.IconButton({ abierta = null }) { Icon(Icons.Filled.Close, androidx.compose.ui.res.stringResource(com.rutaalacima.app.R.string.audio_cerrar_corto)) }
                    }
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(img), androidx.compose.ui.res.stringResource(t), Modifier.fillMaxWidth().background(Color.White), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
                    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.TextButton({ abierta = (i + xs.size - 1) % xs.size }) { Text("‹") }
                        Text("${i + 1} / ${xs.size}", style = MaterialTheme.typography.labelMedium)
                        androidx.compose.material3.TextButton({ abierta = (i + 1) % xs.size }) { Text("›") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaOferta(linea: String, nombre: String, lema: String, precio: String, periodo: String, nota: String, separados: String,
                          incluye: List<String>, chip: String, prox: String, unico: Triple<String, String, String>?) {
    val destacada = chip.isNotEmpty()
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (destacada) 2.dp else 1.dp, if (destacada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (destacada) Text(chip, Modifier.background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
                color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
            if (linea.isNotEmpty()) Text(linea, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(nombre, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (lema.isNotEmpty()) Text(lema, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(precio, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text(periodo, Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (nota.isNotEmpty()) Text(nota, style = MaterialTheme.typography.labelMedium, color = Color(0xFF2E7D52))
            if (separados.isNotEmpty()) Text(separados, Modifier.padding(top = 4.dp).background(Color(0x1A2E7D52), RoundedCornerShape(10.dp)).padding(8.dp), style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            incluye.forEach { t -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary); Text(t, style = MaterialTheme.typography.bodyMedium) } }
            unico?.let { (n, d, v) -> Surface(Modifier.padding(top = 8.dp).fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(n, style = MaterialTheme.typography.labelLarge); Text(d, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Spacer(Modifier.width(8.dp)); Text(v, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) } } }
            FilledTonalButton({}, Modifier.fillMaxWidth().padding(top = 10.dp), enabled = false) { Text(prox) }
        }
    }
}
