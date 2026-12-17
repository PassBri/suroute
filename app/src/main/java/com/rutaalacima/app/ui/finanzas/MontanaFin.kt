package com.rutaalacima.app.ui.finanzas

import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.clickable
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.BoxWithConstraints
import kotlin.math.roundToInt
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.IndLibro
import com.rutaalacima.app.domain.model.Salud
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.ui.components.rutaViewModel
import java.time.LocalDate

/**
 * La montaña del desarrollo financiero (libro Ascenso financiero): los 8 niveles, ¿dónde estás? Igual que la web
 * (77-montana-fin.js) e iPhone (MontanaFin.swift). Reglas fijas, sin IA:
 *  · El nivel se mide con el Índice de Salud Financiera SuRoute y los 10 indicadores del libro Cima financiera.
 *  · Se sostiene dos trimestres: "fin#niveles" { "2026-T4": 3, … }. Bajar es inmediato; subir se confirma con el trimestre anterior.
 *  · Los niveles 7 y 8 piden algo que las cifras no ven: la persona lo marca en "fin#montana" { fuentes3, legado }.
 */
object MontanaFin {
    const val CLAVE = "fin#niveles"; const val DECL = "fin#montana"
    private fun mapa(v: String?): Map<String, Any> = runCatching {
        kotlinx.serialization.json.Json.parseToJsonElement(v ?: "{}").let { it as kotlinx.serialization.json.JsonObject }
            .mapValues { (_, x) -> (x as kotlinx.serialization.json.JsonPrimitive).let { p -> p.content.toIntOrNull() ?: p.content.toBooleanStrictOrNull() ?: p.content } }
    }.getOrDefault(emptyMap())
    fun historia(resp: Map<String, String>): Map<String, Int> = mapa(resp[CLAVE]).mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()
    fun declarado(resp: Map<String, String>, k: String) = mapa(resp[DECL])[k] == true
    fun escribirHistoria(h: Map<String, Int>) = "{" + h.entries.sortedBy { it.key }.joinToString(",") { "\"${it.key}\":${it.value}" } + "}"
    fun escribirDecl(resp: Map<String, String>, k: String, v: Boolean): String {
        val m = mapOf("fuentes3" to declarado(resp, "fuentes3"), "legado" to declarado(resp, "legado")) + (k to v)
        return "{" + m.entries.joinToString(",") { "\"${it.key}\":${it.value}" } + "}"
    }
    fun trimestre(d: LocalDate = LocalDate.now()) = "${d.year}-T${(d.monthValue - 1) / 3 + 1}"
    fun anterior(t: String): String { val (a, q) = t.split("-T").map { it.toInt() }; return if (q > 1) "$a-T${q - 1}" else "${a - 1}-T4" }

    /** Los criterios de entrada de los niveles 2 a 8: (clave del texto, se cumple; null = solo informativo). */
    fun criterios(r: Salud.Resultado, resp: Map<String, String>, registroAlDia: Boolean): Map<Int, List<Pair<String, Boolean?>>> {
        fun ind(k: String) = r.indLibro.firstOrNull { it.k == k }
        fun v(k: String) = ind(k)?.v ?: 0.0
        fun col(k: String) = ind(k)?.color
        fun noRojo(k: String) = col(k) != null && col(k) != "rojo"
        val isf = r.isf ?: 0; val cob = v("cobertura"); val carga = v("carga"); val aut = v("autonomia")
        val patSin = r.neto - r.bienesUso; val m12 = r.gastosMin * 12
        val gastosTot = r.suma.gas / r.meses; val pasivoM = r.ingPasivos / r.meses
        return mapOf(
            2 to listOf("c2a" to (isf >= 40), "c2b" to noRojo("margen"), "c2c" to noRojo("ahorro"), "c2d" to noRojo("carga"), "c2e" to (noRojo("costo") || v("costo") == 0.0)),
            3 to listOf("c3a" to (isf >= 55 && r.alarmas.isEmpty()), "c3b" to (cob >= 1), "c3c" to (col("costo") == "verde"), "c3d" to (r.neto >= 0), "c3e" to registroAlDia),
            4 to listOf("c4a" to (isf >= 70 && r.banda == "verde"), "c4b" to (cob >= 3), "c4c" to (carga <= 0.2), "c4d" to (col("patrimonio") == "verde"), "c4e" to (col("ahorro") == "verde"), "c4f" to (aut > 0)),
            5 to listOf("c5a" to (isf >= 80), "c5b" to (cob >= 6), "c5c" to (carga <= 0.2), "c5d" to (m12 > 0 && patSin >= m12), "c5e" to (aut >= 0.25), "c5f" to (col("productivos") == "verde")),
            6 to listOf("c6a" to (isf >= 90), "c6b" to (cob >= 6), "c6c" to (carga <= 0.1), "c6d" to (m12 > 0 && patSin >= m12), "c6e" to (aut >= 1)),
            7 to listOf("c7a" to null, "c7b" to (gastosTot > 0 && pasivoM >= gastosTot), "c7c" to declarado(resp, "fuentes3")),
            8 to listOf("c8a" to (isf >= 90), "c8b" to (cob >= 6), "c8c" to (aut >= 1), "c8d" to declarado(resp, "legado")),
        )
    }
    data class Nivel(val n: Int, val calc: Int, val confirmado: Boolean, val sig: Int, val criterios: List<Pair<String, Boolean?>>,
                     /** El que sale de los datos y, si la persona eligió uno, ese (manda sobre el calculado). */
                     val sugerido: Int = n, val elegido: Int? = null)
    /** El nivel que eligió la persona (igual que la web y el iPhone). */
    const val ELEGIDO = "fin#nivel-elegido"
    fun elegido(resp: Map<String, String>): Int? = resp[ELEGIDO]?.trim()?.toIntOrNull()?.takeIf { it in 1..8 }
    fun calcular(r: Salud.Resultado, resp: Map<String, String>, registroAlDia: Boolean): Nivel? {
        if (r.isf == null || r.indLibro.isEmpty()) return null
        val c = criterios(r, resp, registroAlDia); fun ok(n: Int) = c.getValue(n).all { it.second != false }
        var calc = 1
        for (k in 2..6) { if (ok(k)) calc = k else break }
        if (calc == 6 && ok(7)) calc = 7
        if (calc >= 6 && ok(8)) {
            // Trascendencia: Índice de 90 sostenido ocho trimestres
            val h = historia(resp); var t = trimestre(); var seguidos = 0
            for (i in 0 until 8) { t = anterior(t); if ((h[t] ?: 0) >= 6) seguidos++ else break }
            if (seguidos >= 7) calc = 8
        }
        val prev = historia(resp)[anterior(trimestre())]
        val sugerido = if (prev == null) calc else minOf(calc, prev)
        val eleg = elegido(resp); val n = eleg ?: sugerido
        val sig = minOf(8, n + 1)
        return Nivel(n, calc, eleg != null || calc == 1 || (prev != null && prev >= calc), sig, if (n < 8) c.getValue(sig) else emptyList(), sugerido, eleg)
    }
    /** Los roles económicos: cómo entran tus ingresos (la segunda dimensión del mapa). */
    fun roles(r: Salud.Resultado): List<String> {
        val tot = r.suma.ing; if (tot <= 0) return listOf("rolSin")
        fun p(k: String) = (r.suma.categorias[Cuentas.Tipo.ING to k] ?: 0.0) / tot
        val out = mutableListOf<String>()
        if (p("trabajo") >= 0.1) out += "rolEmp"
        if (p("honorarios") >= 0.1) out += "rolInd"
        if (p("negocio") + p("ventas") >= 0.1) out += "rolEmpr"
        if (p("pasivo") >= 0.1) out += "rolInv"
        return out.ifEmpty { listOf("rolMixto") }
    }
    /** El nivel en el informe PDF. */
    fun informe(ctx: Context, r: Salud.Resultado, resp: Map<String, String>, registroAlDia: Boolean): String {
        val m = calcular(r, resp, registroAlDia) ?: return ""
        fun t(k: String) = InformeFinanciero.mt(ctx, k)
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val sig = m.sig
        return "<h3 class=\"sub-h\">${esc(t("mtInfT").replace("{n}", "${m.n}").replace("{x}", t("n${m.n}")))}</h3>" +
            "<p class=\"isf-f\">${esc(t("l${m.n}"))} · ${esc(t("s${m.n}"))}. ${esc(t(if (m.elegido != null) "mtInfElegido" else if (m.confirmado) "mtInfConf" else "mtInfProv"))} " +
            esc(t("mtRoles").replace("{x}", roles(r).joinToString(" + ") { t(it) })) + "</p>" +
            (if (m.n < 8) "<p class=\"isf-f\"><b>${esc(t("mtPara").replace("{n}", "$sig").replace("{x}", t("n$sig")).replace("{l}", t("l$sig").lowercase()))}:</b> " +
                m.criterios.joinToString(" · ") { (k, si) -> (if (si == false) "☐ " else "☑ ") + esc(t(k)) } + "</p>" else "")
    }
}

private val VERDE = Color(0xFF2F7D4F); private val AMARILLO = Color(0xFFC98A12); private val ROJO = Color(0xFFB3261E)

/** Los diez signos vitales del libro Cima financiera, con su semáforo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SemaforoLibro(r: Salud.Resultado) {
    val ctx = LocalContext.current
    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        r.indLibro.forEach { x ->
            Row(Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .6f)).padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(when (x.color) { "verde" -> VERDE; "amarillo" -> AMARILLO; "rojo" -> ROJO; else -> MaterialTheme.colorScheme.outline }))
                Spacer(Modifier.width(5.dp))
                Text(InformeFinanciero.mt(ctx, "i_${x.k}"), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** La meta (el inicio del verde) de un indicador del libro, en palabras. */
fun metaLibro(ctx: Context, d: IndLibro.Def): String {
    fun t(k: String) = InformeFinanciero.mt(ctx, k)
    if (d.fmt == "pat") return t("metaPat")
    val v = when (d.fmt) { "pct" -> "${(d.v * 100).roundToInt()} %"; "ea" -> "${d.v.roundToInt()} % E.A."; else -> t("v_meses").replace("{n}", "${d.v.roundToInt()}") }
    return t(if (d.mayor) "metaMas" else "metaHasta").replace("{v}", v)
}

/** Los diez signos vitales en gráfica: cada barra es qué tan cerca está ese indicador del verde (0 a 100 %), con su
 *  semáforo escrito, la marca del inicio del amarillo (50 %), su valor y su meta. Igual que la web (graficaIndicadores). */
@Composable
fun SignosVitales(r: Salud.Resultado) {
    val ctx = LocalContext.current
    fun t(k: String) = InformeFinanciero.mt(ctx, k)
    val cs = MaterialTheme.colorScheme
    RutaCard {
        Text(t("signos"), style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif))
        Text(t("grafD"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        r.indLibro.forEachIndexed { i, x ->
            val col = when (x.color) { "verde" -> VERDE; "amarillo" -> AMARILLO; "rojo" -> ROJO; else -> cs.outline }
            val pct = (x.cont * 100).roundToInt()
            Column(Modifier.padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("i_${x.k}"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Row(Modifier.clip(RoundedCornerShape(50)).background(cs.surfaceVariant.copy(alpha = .6f)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(col)); Spacer(Modifier.width(4.dp))
                        Text(if (x.color != null) t("sem_${x.color}") else t("sinDatos"), style = MaterialTheme.typography.labelSmall)
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(14.dp), contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(cs.surfaceVariant))
                    if (x.color != null) Box(Modifier.fillMaxWidth((x.cont.coerceIn(0.02, 1.0)).toFloat()).height(10.dp).clip(RoundedCornerShape(5.dp)).background(col))
                    Box(Modifier.offset(x = maxWidth / 2 - 1.dp).width(2.dp).height(14.dp).background(cs.onSurfaceVariant))
                }
                val partes = listOfNotNull(if (x.color != null) valorLibro(ctx, x) else null, metaLibro(ctx, IndLibro.DEFS[i]), if (x.color != null) t("camino").replace("{n}", "$pct") else null)
                Text(partes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

/** La tarjeta «Tu lugar en la montaña» (Salud financiera, últimos 12 meses). */
@Composable
fun MontanaCard(r: Salud.Resultado, libro: Libro) {
    val ctx = LocalContext.current
    val vm = rutaViewModel { CuentasViewModel(it) }
    val registro = libro.dias.keys.any { it.startsWith(java.time.YearMonth.now().toString()) }
    val m = MontanaFin.calcular(r, libro.respuestas, registro) ?: return
    // Guarda el nivel de este trimestre (para la regla de los dos trimestres)
    LaunchedEffect(m.calc) {
        val h = MontanaFin.historia(libro.respuestas); val t = MontanaFin.trimestre()
        if (h[t] != m.calc) vm.ponerFin(MontanaFin.CLAVE, MontanaFin.escribirHistoria(h + (t to m.calc)))
    }
    fun t(k: String) = InformeFinanciero.mt(ctx, k)
    RutaCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(t("mtTit"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(t("mtNivel").replace("{n}", "${m.n}").replace("{x}", t("n${m.n}")), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 2.dp))
                Text(t("mtDesc").replace("{l}", t("l${m.n}")).replace("{s}", t("s${m.n}")).replace("{r}", t("r${m.n}").lowercase()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(t(if (m.elegido != null) "mtElegido" else if (m.confirmado) "mtConf" else "mtProv"), Modifier.clip(RoundedCornerShape(50)).background(if (m.confirmado) Color(0xFFE3F2E9) else MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (m.confirmado) Color(0xFF1E7B4A) else MaterialTheme.colorScheme.onSecondaryContainer)
        }
        // Los ocho niveles: escalón tipo «stepper» de Material, con el lugar en la montaña y, debajo, el rol con que el libro ilustra cada nivel
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState())) {
            (1..8).forEach { k ->
                val aqui = k == m.n; val hecho = k < m.n
                // Cada nivel se toca para decir «aquí estoy yo»: el que elija la persona manda
                Column(Modifier.width(88.dp).clip(RoundedCornerShape(12.dp)).clickable { vm.ponerFin(MontanaFin.ELEGIDO, "$k") }
                    .semantics(mergeDescendants = true) { contentDescription = "${t("n$k")} · ${t("l$k")} · ${t("r$k")}"; selected = aqui }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) {
                        // La línea que une los pasos
                        Row(Modifier.fillMaxWidth()) {
                            Box(Modifier.weight(1f).height(2.dp).background(if (k == 1) Color.Transparent else if (hecho || aqui) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant))
                            Box(Modifier.weight(1f).height(2.dp).background(if (k == 8) Color.Transparent else if (hecho) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant))
                        }
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (aqui) MaterialTheme.colorScheme.primary else if (hecho) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface)
                            .border(2.dp, if (aqui) MaterialTheme.colorScheme.primary else if (hecho) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                            if (hecho) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            else Text("$k", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (aqui) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(t("l$k"), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2,
                        fontWeight = if (aqui) FontWeight.SemiBold else FontWeight.Normal, color = if (aqui) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp))
                    Text(t("r$k"), Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).background(if (aqui) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall, maxLines = 1, fontWeight = if (aqui) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (aqui) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(t("mtRoles").replace("{x}", MontanaFin.roles(r).joinToString(" + ") { t(it) }), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
        if (m.elegido != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("mtEligio").replace("{n}", "${m.n}").replace("{m}", "${m.sugerido}").replace("{x}", t("n${m.sugerido}")), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = { vm.ponerFin(MontanaFin.ELEGIDO, "") }) { Text(t("mtUsarDatos")) }
        } else Text(t("mtToca"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        if (m.elegido != null) Unit
        else if (m.calc > m.n) Text(t("mtNotaSube").replace("{n}", "${m.calc}").replace("{x}", t("n${m.calc}")), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        else if (!m.confirmado) Text(t("mtNotaProv"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        if (m.n < 8) {
            Text(t("mtPara").replace("{n}", "${m.sig}").replace("{x}", t("n${m.sig}")).replace("{l}", t("l${m.sig}").lowercase()), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
            m.criterios.forEach { (k, si) ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                    if (si == false) Box(Modifier.padding(top = 2.dp).size(14.dp).border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
                    else Icon(Icons.Filled.Check, null, tint = VERDE, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t(k), style = MaterialTheme.typography.bodySmall, color = if (si == false) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else Text(t("mtCordillera"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
        if (m.n >= 6) listOf("fuentes3" to "mtDecl1", "legado" to "mtDecl2").forEach { (k, tx) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(MontanaFin.declarado(libro.respuestas, k), { v -> vm.ponerFin(MontanaFin.DECL, MontanaFin.escribirDecl(libro.respuestas, k, v)) })
                Text(t(tx), style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(t("mtRef"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
    }
}

/** El valor de un indicador del libro, como se muestra en el informe. */
fun valorLibro(ctx: Context, x: IndLibro.Ind, plataPct: (Double) -> String = { "${Math.round(it * 1000) / 10.0} %" }): String {
    val v = x.v ?: return "—"
    if (v.isInfinite()) return InformeFinanciero.mt(ctx, "v_sinActivos")
    return when (x.fmt) {
        "pct" -> plataPct(v)
        "ea" -> if (v == 0.0) InformeFinanciero.mt(ctx, "v_sinDeudas") else "${Math.round(v * 100) / 100.0} % E.A."
        "meses" -> InformeFinanciero.mt(ctx, "v_meses").replace("{n}", "${Math.round(v * 10) / 10.0}")
        else -> InformeFinanciero.mt(ctx, if (v >= 2) "v_patV" else if (v >= 1) "v_patA" else "v_patR")
    }
}
