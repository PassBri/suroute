package com.rutaalacima.app.ui.finanzas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.R
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import com.rutaalacima.app.domain.model.DiagnosticoFin
import com.rutaalacima.app.domain.model.Salud
import com.rutaalacima.app.ui.components.RutaCard
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/* ======================================================================
 * Diagnóstico de salud financiera y fichas de los indicadores (igual que la web).
 * Los textos están en assets/diagnostico/<idioma>.json (los usa también el iPhone).
 * ====================================================================== */

private val IDIOMAS_DX = setOf("es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru")

/** Los textos del diagnóstico en el idioma del teléfono (español si no hay). */
@Composable
fun rememberTextosDx(): DiagnosticoFin.Textos? {
    val ctx = LocalContext.current
    val idioma = Locale.getDefault().language
    return remember(idioma) { textosDx(ctx) }
}

/** Los textos del diagnóstico fuera de Compose (para el PDF). */
fun textosDx(ctx: android.content.Context): DiagnosticoFin.Textos? {
    val idioma = Locale.getDefault().language.let { if (it in IDIOMAS_DX) it else "es" }
    return runCatching { DiagnosticoFin.Textos.de(ctx.assets.open("diagnostico/$idioma.json").bufferedReader().use { it.readText() }) }
        .recoverCatching { DiagnosticoFin.Textos.de(ctx.assets.open("diagnostico/es.json").bufferedReader().use { it.readText() }) }.getOrNull()
}

/** El diagnóstico del periodo (año o últimos 12 meses), igual para la pantalla y el PDF. */
fun diagnosticoDe(ctx: android.content.Context, tx: DiagnosticoFin.Textos, r: Salud.Resultado, libro: Libro, anio: Int?, plata: (Double) -> String): DiagnosticoFin.Resultado? {
    val fechas = libro.dias.keys.sorted()
    val rango = if (anio != null) fechas.filter { it.startsWith("$anio-") } else { val ms = fechas.map { it.take(7) }.distinct().takeLast(12).toSet(); fechas.filter { it.take(7) in ms } }
    val meses = rango.map { it.take(7) }.distinct().sorted().map { ym -> ym to Cuentas.sumar(rango.filter { it.startsWith(ym) }.flatMap { libro.dias[it].orEmpty() }, libro.propias) }
    val diasPeriodo = meses.sumOf { runCatching { YearMonth.parse(it.first).lengthOfMonth() }.getOrDefault(30) }
    val conAlgo = rango.count { libro.dias[it].orEmpty().isNotEmpty() }
    val fmtMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()); val fmtDia = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
    fun nombreCat(t: Cuentas.Tipo, c: String): String {
        if (c.startsWith("u_")) libro.propias[t.codigo]?.firstOrNull { it.c == c }?.let { return it.n }
        val id = ctx.resources.getIdentifier("cu_cat_${t.codigo}_$c", "string", ctx.packageName); return if (id != 0) ctx.getString(id) else c
    }
    return DiagnosticoFin.de(tx, r, meses, conAlgo, diasPeriodo, libro.deudas, libro.deudasDatos, if (r.actual) libro.metas else emptyList(), plata,
        mesTxt = { k -> fmtMes.format(YearMonth.now().plusMonths(k.toLong())) }, fechaTxt = { n -> fmtDia.format(LocalDate.now().plusDays(n.toLong())) }, nombreCat = ::nombreCat,
        etapaElegida = libro.respuestas[ETAPA_ELEGIDA]?.trim()?.toIntOrNull()?.takeIf { it in 0..7 })
}

/** La etapa del ascenso que eligió la persona (0 a 7), igual que la web y el iPhone. */
const val ETAPA_ELEGIDA = "fin#etapa-elegida"

private fun colorNivel(i: Int) = when (i) { 0 -> ST_OK; 1 -> Color(0xFF5E9C6E); 2 -> ST_MEDIO; else -> ST_BAJO }
private fun colorEst(e: Salud.Estado) = when (e) { Salud.Estado.OK -> ST_OK; Salud.Estado.MEDIO -> ST_MEDIO; Salud.Estado.BAJO -> ST_BAJO; Salud.Estado.NA -> Color.Gray }
private fun pct(v: Double) = "${Math.round(v * 100)} %"

/** La fórmula de un indicador con las cifras de la persona (promedio al mes), cuando se puede armar con lo que hay. */
internal fun calcIndicador(k: String, r: Salud.Resultado, plata: (Double) -> String): String? {
    val s = r.suma; fun m(v: Double) = plata(r.mensual(v))
    val fondo = r.indicadores.firstOrNull { it.clave == "fondo" }?.valor
    return when (k) {
        "flujo" -> "(${m(s.ing)} − ${m(r.egresos)}) ÷ ${m(s.ing)}"
        "liquidez" -> "${m(s.ing)} ÷ ${m(r.egresos)}"
        "ahorro" -> "${m(s.aho)} ÷ ${m(s.ing)}"
        "construye" -> "(${m(s.aho)} + ${m(s.inv)}) ÷ ${m(s.ing)}"
        "gasto" -> "${m(s.gas)} ÷ ${m(s.ing)}"
        "dti" -> "${plata(r.deudaMes)} ÷ ${m(s.ing)}"
        "fondo" -> fondo?.let { "${plata(it * r.mensual(r.fijos))} ÷ ${m(r.fijos)}" }
        "endeuda" -> if (r.activos > 0) "${plata(r.pasivos)} ÷ ${plata(r.activos)}" else null
        "pasivos" -> "${m(r.ingPasivos)} ÷ ${m(s.ing)}"
        "libertad" -> "${m(r.ingPasivos)} ÷ ${m(s.gas)}"
        "netoing" -> "(${plata(r.activos)} − ${plata(r.pasivos)}) ÷ (${m(s.ing)} × 12)"
        "rendact" -> if (r.activos > 0) "(${m(r.ingPasivos)} × 12) ÷ ${plata(r.activos)}" else null
        else -> null
    }
}

/** Debajo de cada medidor: qué es, para qué sirve, la fórmula con tus cifras y la rúbrica con «estás aquí». */
@Composable
fun FichaIndicador(i: Salud.Indicador, valor: String, r: Salud.Resultado, plata: (Double) -> String) {
    val tx = rememberTextosDx() ?: return
    val f = tx.obj("fichas")?.get(i.clave)?.jsonObject ?: return
    var abierta by rememberSaveable(i.clave) { mutableStateOf(false) }
    HorizontalDivider(Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(role = Role.Button, onClickLabel = tx.ui("fichaBtn")) { abierta = !abierta },
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp))
        Text(tx.ui("fichaBtn"), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Icon(if (abierta) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    AnimatedVisibility(abierta) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            fun t(k: String) = f[k]?.jsonPrimitive?.content.orEmpty()
            Parrafo(tx.ui("fQue"), t("que")); Parrafo(tx.ui("fPara"), t("para"))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)) {
                Text(tx.ui("fFormula").uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(t("formula"), style = MaterialTheme.typography.bodyMedium)
                calcIndicador(i.clave, r, plata)?.let {
                    Text(tx.ui("fCifras").uppercase(), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$it = $valor", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
            val rub = f["rub"]?.jsonArray.orEmpty()
            if (rub.isNotEmpty()) {
                Text(tx.ui("fRubrica").uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                rub.forEach { fila ->
                    val a = fila.jsonArray; val e = when (a[0].jsonPrimitive.content) { "ok" -> Salud.Estado.OK; "medio" -> Salud.Estado.MEDIO; else -> Salud.Estado.BAJO }
                    val aqui = e == i.estado
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (aqui) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                        .border(1.dp, if (aqui) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChipEstado(e); Spacer(Modifier.width(8.dp))
                            Text(a[1].jsonPrimitive.content, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (aqui) EstasAqui(tx.ui("estasAqui"))
                        }
                        Text(a[2].jsonPrimitive.content, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
                            color = if (aqui) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            f["nota"]?.jsonPrimitive?.content?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable private fun Parrafo(t: String, x: String) = Text(androidx.compose.ui.text.buildAnnotatedString {
    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold)); append("$t "); pop(); append(x) }, style = MaterialTheme.typography.bodyMedium)

@Composable private fun EstasAqui(t: String) = Text(t, Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)

@Composable private fun Subtitulo(t: String, ayuda: String? = null) {
    Text(t, Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif), fontWeight = FontWeight.SemiBold)
    if (ayuda != null) Text(ayuda, Modifier.padding(top = 2.dp, bottom = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun Caja(fondo: Color = Color.Transparent, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(fondo)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)

@Composable private fun Marca(e: Salud.Estado) = Box(Modifier.size(20.dp).clip(CircleShape).background(colorEst(e)), contentAlignment = Alignment.Center) {
    Text(when (e) { Salud.Estado.OK -> "✓"; Salud.Estado.MEDIO -> "!"; else -> "✕" }, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold) }

/** Una dimensión de la rúbrica: el nivel siguiente a la vista; los de después, plegados. */
@Composable private fun EscGrupo(g: DiagnosticoFin.GrupoEsc, niveles: List<String>, tx: DiagnosticoFin.Textos) {
    var mas by rememberSaveable(g.t) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(g.t, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text("${niveles.getOrElse(g.idx) { "" }} · ${g.p}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (g.pasos.isEmpty()) { Text(tx.ui("yaSolida"), style = MaterialTheme.typography.bodySmall, color = ST_OK); return }
    g.pasos.forEachIndexed { i, (n, items) ->
        if (i == 0 || mas) {
            Text((if (i == 0) tx.ui("paraLlegar") else tx.ui("despues")).replace("{n}", niveles.getOrElse(n) { "" }), Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            items.forEach { EscItem(it, tx) }
        }
    }
    if (g.pasos.size > 1) Row(Modifier.clickable { mas = !mas }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (mas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
        Text((if (mas) "" else tx.ui("despues").replace("{n}", g.pasos.drop(1).joinToString(" · ") { niveles.getOrElse(it.first) { "" } })), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable private fun EscItem(e: DiagnosticoFin.Escalon, tx: DiagnosticoFin.Textos) = Caja(if (e.ok) ST_OK.copy(alpha = 0.1f) else Color.Transparent) {
    Text("${if (e.ok) "✓ " else ""}${e.t}" + if (e.ok) " · " + tx.ui("cumplido") else "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    Text(e.mes, style = MaterialTheme.typography.bodySmall)
    if (e.cap.isNotEmpty()) Text(e.cap, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (e.ritmo.isNotEmpty()) Text(e.ritmo, style = MaterialTheme.typography.labelMedium)
    if (e.plan.isNotEmpty()) Text(e.plan, style = MaterialTheme.typography.labelMedium, color = ST_OK)
    if (e.nota.isNotEmpty()) Text(e.nota, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun Paso(t: String) = Row(verticalAlignment = Alignment.Top) {
    Icon(Icons.Filled.CheckBoxOutlineBlank, null, Modifier.size(18.dp).padding(top = 2.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(8.dp))
    Text(t, style = MaterialTheme.typography.bodyMedium) }

/** El diagnóstico completo, debajo de los indicadores de salud financiera. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticoCard(r: Salud.Resultado, libro: Libro, anio: Int?, plata: (Double) -> String, onPlan: (String) -> Unit = {}, irDim: ((String) -> Unit)? = null) {
    val tx = rememberTextosDx() ?: return
    val ctx = LocalContext.current
    val d = remember(libro, anio, tx) { diagnosticoDe(ctx, tx, r, libro, anio, plata) } ?: return
    val niveles = tx.lista("niveles")
    Column(Modifier.padding(start = 4.dp, top = 14.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Assessment, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp))
            Text(tx.ui("titulo"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), fontWeight = FontWeight.SemiBold)
        }
        Text(tx.ui("subtitulo"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    RutaCard {
        // Resumen
        // Un solo número grande en la pantalla (el Índice SuRoute, arriba); aquí se nombra y se explica por qué la rúbrica es otro
        val isfR = r.isf
        val mt = { k: String -> InformeFinanciero.mt(ctx, k) }
        val frase = if (isfR == null) "" else (if (r.ascenso != null) mt("isfFrase") else mt("isfFraseSin")).replace("{i}", "$isfR")
            .replace("{b}", mt("b_${r.banda}").lowercase()).replace("{a}", "${r.ascenso ?: 0}") + " "
        Text(frase + d.resumen, style = MaterialTheme.typography.bodyMedium)
        if (isfR != null && r.rubrica != null) Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f)).padding(10.dp)) {
            Text(mt("dosNumT"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(mt("dosNum").replace("{i}", "$isfR").replace("{r}", "${r.rubrica}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Dimensiones
        Subtitulo(tx.ui("hDims"))
        d.dims.forEach { x ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(x.t, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(niveles[x.idx], color = colorNivel(x.idx), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(progress = { x.p / 100f }, Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp).clip(RoundedCornerShape(4.dp)), color = colorNivel(x.idx),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            Text("${x.p} / 100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Rúbrica: cada dimensión con la casilla donde está; las otras se ven al abrirla
        Subtitulo(tx.ui("hRubrica"), tx.ui("ayudaRubrica"))
        d.dims.forEach { x ->
            var todas by rememberSaveable(x.k) { mutableStateOf(false) }
            Caja {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { todas = !todas }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(x.t, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(x.q, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(if (todas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                }
                x.desc.forEachIndexed { i, t ->
                    if (i == x.idx || todas) Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (i == x.idx) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f) else Color.Transparent).padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(niveles[i], Modifier.weight(1f), color = colorNivel(i), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (i == x.idx) EstasAqui(tx.ui("estasAqui"))
                        }
                        Text(t, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        // Etapa del ascenso
        Subtitulo(tx.ui("hEtapa"), tx.ui("ayudaEtapa"))
        val vmEtapa = com.rutaalacima.app.ui.components.rutaViewModel { CuentasViewModel(it) }
        d.etapas.forEachIndexed { i, e ->
            // Cada campamento se toca para decir «aquí voy yo»: la que elija la persona manda
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).clickable { vmEtapa.ponerFin(ETAPA_ELEGIDA, "$i") }
                .background(if (e.ahora) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f) else Color.Transparent).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (e.hecha) ST_OK else if (e.ahora) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                    if (e.hecha) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = Color.White)
                    else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = if (e.ahora) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(e.t, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text(e.a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (e.ahora) EstasAqui(tx.ui("estasAqui"))
                else if (e.sugerida) Text(tx.ui("etapaSegun"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val elegida = vmEtapa.libro.value.respuestas[ETAPA_ELEGIDA]?.trim()?.toIntOrNull()?.takeIf { it in 0..7 }
        val sug = d.etapas.indexOfFirst { it.sugerida }.takeIf { it >= 0 } ?: elegida ?: 0
        if (elegida != null) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tx.ui("etapaEligio").replace("{n}", "${elegida + 1}").replace("{x}", tx.ui("etapaCampN").replace("{n}", "${sug + 1}")),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = { vmEtapa.ponerFin(ETAPA_ELEGIDA, "") }) { Text(tx.ui("etapaUsar")) }
        } else Text(tx.ui("etapaToca"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        // Diagnóstico por dimensión
        Subtitulo(tx.ui("hPorDim"))
        d.porDim.forEach { (t, x) -> Parrafo(t, x); Spacer(Modifier.height(6.dp)) }
        if (d.fortalezas.isNotEmpty()) Caja(ST_OK.copy(alpha = 0.08f)) {
            Text(tx.ui("hBien"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val ind = r.indicadores.associateBy { it.clave }
            d.fortalezas.forEach { k -> ind[k]?.let { Text("• ${nombreInd(k)}: ${valorIndicador(it)}", style = MaterialTheme.typography.bodySmall) } }
        }
        if (d.alertas.isNotEmpty()) Caja(ST_BAJO.copy(alpha = 0.07f)) {
            Text(tx.ui("hAlertas"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            d.alertas.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
    RutaCard {
        // Mochilas
        Subtitulo(tx.ui("hMochilas"), tx.ui("ayudaMochilas"))
        d.mochilas.forEach { m ->
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(m.nombre, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); Marca(if (m.ok) Salud.Estado.OK else Salud.Estado.MEDIO) }
            val cm = colorMochila(when (m.k) { "verde" -> Cuentas.Mochila.VERDE; "amarilla" -> Cuentas.Mochila.AMARILLA; else -> Cuentas.Mochila.ROJA })
            Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                Box(Modifier.fillMaxWidth(m.v.toFloat().coerceIn(0.01f, 1f)).height(10.dp).clip(RoundedCornerShape(5.dp)).background(cm))
            }
            Text(m.txt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Categorías
        if (d.cats.isNotEmpty()) {
            Subtitulo(tx.ui("hCats"), tx.ui("ayudaCats"))
            d.cats.forEach { c ->
                Caja(if (c.alto) ST_MEDIO.copy(alpha = 0.08f) else Color.Transparent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.nombre, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("${plata(c.mes)} · ${pct(c.pctIng)}", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.Top) { Marca(if (c.alto) Salud.Estado.MEDIO else Salud.Estado.OK); Spacer(Modifier.width(8.dp))
                        Text(c.txt + (c.tope?.let { "  (" + tx.ui("tope").replace("{v}", pct(it)) + ")" } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        // Tendencia y estabilidad
        Subtitulo(tx.ui("hTendencia"))
        if (d.tendencia != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.tendencia.forEach { t ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)) {
                    Text(t.nombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val v = t.v; Text(if (v == null) "—" else (if (v >= 0) "+" else "−") + pct(kotlin.math.abs(v)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        color = if (v == null) MaterialTheme.colorScheme.onSurface else if ((v >= 0) == t.subeBien) ST_OK else ST_BAJO)
                }
            }
        } else Text(tx.ui("tendFalta"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (d.tendencia != null) Text(tx.ui("tendSub"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (d.estabilidad.isNotBlank()) Text(d.estabilidad, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
        // Pruebas de resistencia
        Subtitulo(tx.ui("hEstres"), tx.ui("ayudaEstres"))
        d.estres.forEach { e -> Caja { Row(verticalAlignment = Alignment.Top) { Marca(e.estado); Spacer(Modifier.width(10.dp))
            Column { Text(e.titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text(e.txt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } } }
        // Deudas
        d.deudas?.let { di ->
            Subtitulo(tx.ui("hDeudas"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tx.ui("deudaTotal") to plata(di.total), tx.ui("deudaInt") to plata(di.intMes)).forEach { (t, v) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)) {
                        Text(t, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                }
            }
            di.filas.forEach { f -> Caja {
                Row { Text(f.nombre, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text(tx.ui(if (f.buena) "buena" else "consumo"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text("${tx.ui("colDebes")}: ${plata(f.saldo)} · ${tx.ui("colTasa")}: ${if (f.tasa > 0) "${f.tasa} %" else tx.ui("sinDato")}", style = MaterialTheme.typography.bodySmall)
                Text("${tx.ui("colCuota")}: ${if (f.cuota > 0) plata(f.cuota) else "—"} · ${tx.ui("colIntMes")}: ${if (f.tasa > 0) plata(f.intMes) else "—"} · ${tx.ui("colLibre")}: ${f.libreEn ?: "—"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
            Text(di.nota, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Metas
        if (d.metas.isNotEmpty()) {
            Subtitulo(tx.ui("hMetas"))
            d.metas.forEach { m -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(m.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text(m.estado, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Column(horizontalAlignment = Alignment.End) { Text(pct(m.avance), style = MaterialTheme.typography.labelLarge); Text(m.aporte, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } }
            if (d.metasNota.isNotBlank()) Text(d.metasNota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    RutaCard {
        // Los escalones salen de la rúbrica: por dimensión, de la más débil a la más fuerte (igual que la web)
        Subtitulo(tx.ui("hRubEsc"), d.rubAyuda)
        val niveles = tx.lista("niveles")
        d.escGrupos.forEach { g -> EscGrupo(g, niveles, tx) }
        if (d.cumbre.isNotEmpty()) {
            Text(tx.ui("cumbreT"), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(d.cumbreAyuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            d.cumbre.forEach { EscItem(it, tx) }
        }
        // Plan de acción: estrategias elegidas por el nivel de su dimensión, cada una con su compromiso
        // Plan interactivo (igual que la web): cada paso se marca al hacerlo y el compromiso se acepta con un toque (fin#planpasos)
        val pp = remember(libro.respuestas["fin#planpasos"]) { PlanPasos.leer(libro.respuestas["fin#planpasos"]) }
        Subtitulo(tx.ui("hPlan"), stringResource(R.string.plan_ayuda))
        val todasEst = d.plan.flatMap { it.second }
        val nPasos = todasEst.sumOf { it.pasos.size }; val nHechos = todasEst.sumOf { e -> e.pasos.indices.count { it in pp.pasos(e.id) } }
        if (nPasos > 0) Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.plan_hechos, nHechos, nPasos), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(12.dp))
            LinearProgressIndicator(progress = { nHechos / nPasos.toFloat() }, Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)), color = ST_OK, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, drawStopIndicator = {}, gapSize = 0.dp)
        }
        val ctxPlan = LocalContext.current
        // Ordenadas como la rúbrica: por dimensión, de la más débil a la más fuerte (como los escalones); dentro, lo de este mes primero
        val conHz = d.plan.flatMap { (hz, xs) -> xs.map { hz to it } }
        val ordenDims = d.escGrupos.map { it.k } + conHz.map { it.second.k }.distinct().filter { k -> d.escGrupos.none { it.k == k } }
        val nivelesPlan = tx.lista("niveles")
        ordenDims.forEach { kDim ->
            val xs = conHz.filter { it.second.k == kDim }
            if (xs.isEmpty()) return@forEach
            val g = d.escGrupos.firstOrNull { it.k == kDim }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(g?.t ?: xs.first().second.dim, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                g?.let { Text("${nivelesPlan.getOrElse(it.idx) { "" }} · ${it.p} / 100", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            xs.forEach { (hz, e) -> Caja {
                val hechos = pp.pasos(e.id); val n = e.pasos.indices.count { it in hechos }; val lista = n > 0 && n == e.pasos.size
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(hz, Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(e.por, style = MaterialTheme.typography.bodyMedium)
                if (e.id.isNotBlank() && e.pasos.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(progress = { n / e.pasos.size.toFloat() }, Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)), color = ST_OK, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, drawStopIndicator = {}, gapSize = 0.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(if (lista) stringResource(R.string.plan_hecha) else stringResource(R.string.plan_pasos_de, n, e.pasos.size), style = MaterialTheme.typography.labelSmall, color = if (lista) ST_OK else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                e.pasos.forEachIndexed { i, t ->
                    if (e.id.isBlank()) Paso(t)
                    else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).toggleable(i in hechos, role = Role.Checkbox) { si ->
                        onPlan(pp.conPaso(e.id, i, si)); if (si) com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctxPlan.getString(R.string.plan_hecho_toast)) }.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                        Checkbox(i in hechos, null, colors = CheckboxDefaults.colors(checkedColor = ST_OK))
                        Text(t, Modifier.padding(top = 12.dp).weight(1f), style = MaterialTheme.typography.bodyMedium, color = if (i in hechos) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (i in hechos) TextDecoration.LineThrough else null)
                    }
                }
                Parrafo(tx.ui("funciona"), e.mide)
                if (e.compromiso.isNotBlank()) {
                    Parrafo(tx.ui("tuCompromiso"), e.compromiso)
                    pp.comp(e.id)?.let { f -> Text("✓ " + stringResource(R.string.plan_comp_ok, runCatching { java.time.LocalDate.parse(f).format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.getDefault())) }.getOrDefault(f)),
                        style = MaterialTheme.typography.labelMedium, color = ST_OK, fontWeight = FontWeight.SemiBold) }
                }
                if (e.id.isNotBlank()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e.compromiso.isNotBlank()) {
                        val ya = pp.comp(e.id) != null
                        if (ya) OutlinedButton(onClick = { onPlan(pp.conComp(e.id, null)) }) { Text(stringResource(R.string.plan_quitar_comp)) }
                        else Button(onClick = { onPlan(pp.conComp(e.id, java.time.LocalDate.now().toString())) }) { Text(stringResource(R.string.plan_comprometo)) }
                    }
                    irDim?.let { ir -> OutlinedButton(onClick = { ir(e.k) }) { Text(stringResource(when (e.k) { "gastar" -> R.string.plan_ir_topes; "deber" -> R.string.plan_ir_deudas; else -> R.string.plan_ir_metas })) } }
                }
                Text("${tx.ui("fuente")} ${e.fuente}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
        Text(tx.ui("hEscenarios"), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.padding(top = 6.dp)) { listOf(tx.ui("colDentro"), tx.ui("colIgual"), tx.ui("colPlan")).forEachIndexed { i, t ->
            Text(t, Modifier.weight(if (i == 0) 0.8f else 1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        (listOf(DiagnosticoFin.Escenario(tx.ui("hoy"), d.netoHoy, d.netoHoy)) + d.escenarios).forEach { e -> Row(Modifier.padding(vertical = 3.dp)) {
            Text(e.nombre, Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(plata(e.igual), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Text(plata(e.plan), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = ST_OK) } }
        Text(tx.ui("ayudaEscenarios"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Compromisos
        Subtitulo(tx.ui("hComp"), tx.ui("ayudaComp"))
        d.compromisos.forEachIndexed { i, c -> Caja {
            Row(verticalAlignment = Alignment.Top) { Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold); Spacer(Modifier.width(8.dp)); Text(c.texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Filled.CheckBoxOutlineBlank, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text("${tx.ui("colFrec")}: ${c.frec} · ${tx.ui("colMetaC")}: ${c.meta}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        Text("${tx.ui("revision")}: ${d.revision}", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(d.confianza, Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp), style = MaterialTheme.typography.bodySmall)
        // Glosario y método
        Subtitulo(tx.ui("hGlosario"))
        d.glosario.forEach { (t, x) -> Parrafo("$t.", x); Spacer(Modifier.height(4.dp)) }
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Text(d.metodo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun nombreInd(k: String): String {
    val ctx = LocalContext.current
    val id = ctx.resources.getIdentifier("cu_ind_$k", "string", ctx.packageName); return if (id != 0) ctx.getString(id) else k
}

/** Pasos hechos y compromisos aceptados del plan de acción: {"<estrategia>": [pasos], "c:<estrategia>": "aaaa-mm-dd"} (igual que la web). */
class PlanPasos(private val o: Map<String, kotlinx.serialization.json.JsonElement>) {
    fun pasos(id: String): Set<Int> = (o[id] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() }?.toSet().orEmpty()
    fun comp(id: String): String? = (o["c:$id"] as? kotlinx.serialization.json.JsonPrimitive)?.content
    private fun texto(m: Map<String, kotlinx.serialization.json.JsonElement>) = if (m.isEmpty()) "" else kotlinx.serialization.json.JsonObject(m).toString()
    fun conPaso(id: String, i: Int, si: Boolean): String {
        val xs = pasos(id).toMutableSet().apply { if (si) add(i) else remove(i) }.sorted()
        val m = o.toMutableMap(); if (xs.isEmpty()) m.remove(id) else m[id] = kotlinx.serialization.json.JsonArray(xs.map { kotlinx.serialization.json.JsonPrimitive(it) }); return texto(m)
    }
    fun conComp(id: String, fecha: String?): String { val m = o.toMutableMap(); if (fecha == null) m.remove("c:$id") else m["c:$id"] = kotlinx.serialization.json.JsonPrimitive(fecha); return texto(m) }
    companion object {
        fun leer(v: String?): PlanPasos = PlanPasos(runCatching { kotlinx.serialization.json.Json.parseToJsonElement(v.orEmpty()) as kotlinx.serialization.json.JsonObject }.getOrNull() ?: emptyMap())
    }
}
