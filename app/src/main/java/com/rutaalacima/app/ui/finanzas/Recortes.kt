package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.ui.planner.nombreMes
import com.rutaalacima.app.util.hoy
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * «¿Dónde recortar?» (igual que recortesHoja en web/js/18-ascenso.js y RecortesHoja en iPhone):
 * cada categoría de gasto con sus 12 meses, el mes elegido frente al promedio de los 3 meses anteriores con datos,
 * cuánto queda libre si el próximo mes vuelve a ese promedio, y el año en una franja (una barra apilada por mes).
 * Solo reglas, sin IA.
 */
object Recortes {
    data class Mes(val m: Int, val c: Map<String, Double>) { val total: Double = c.values.sum() }
    data class Cat(val k: String, val serie: List<Double>, val anual: Double, val este: Double, val prom: Double?) {
        val dif: Double? get() = prom?.let { este - it }
    }
    data class Datos(val a: Int, val foco: Int, val ultimo: Int, val meses: List<Mes>, val previos: Int, val cats: List<Cat>) {
        /** Las 3 que más subieron (10 % o más sobre su promedio). */
        val subieron: List<Cat> get() = cats.filter { c -> val d = c.dif; d != null && d > 0 && d >= max(1.0, (c.prom ?: 0.0) * 0.1) }.sortedByDescending { it.dif }.take(3)
        val ahorro: Double get() = subieron.sumOf { it.dif ?: 0.0 }
    }

    /** [porMes] da los gastos por categoría del mes 1..12 del año [a]. Sin gastos hasta hoy: null. */
    fun de(a: Int, hoy: LocalDate, mFoco: Int? = null, porMes: (Int) -> Map<String, Double>): Datos? {
        val ultimo = if (a < hoy.year) 12 else if (a > hoy.year) 0 else hoy.monthValue
        val meses = (1..12).map { m -> Mes(m, porMes(m).filterValues { it > 0 }) }
        val conDatos = meses.filter { it.total > 0 && it.m <= max(ultimo, 1) }
        if (conDatos.isEmpty()) return null
        val foco = mFoco ?: conDatos.last().m
        val previos = meses.filter { it.m < foco && it.total > 0 }.takeLast(3)
        val anual = mutableMapOf<String, Double>()
        meses.forEach { x -> x.c.forEach { (k, v) -> anual[k] = (anual[k] ?: 0.0) + v } }
        val cats = anual.entries.sortedByDescending { it.value }.map { (k, v) ->
            val prom = if (previos.isEmpty()) null else previos.sumOf { it.c[k] ?: 0.0 } / previos.size
            Cat(k, meses.map { it.c[k] ?: 0.0 }, v, meses[foco - 1].c[k] ?: 0.0, prom)
        }
        return Datos(a, foco, ultimo, meses, previos.size, cats)
    }
}

private fun mesCortoR(m: Int) = java.time.Month.of(m).getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault()).trimEnd('.').replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** Une nombres como en una frase: «A, B y C». */
@Composable
private fun unirY(xs: List<String>): String = if (xs.size <= 1) xs.joinToString() else stringResource(R.string.rc_lista_y, xs.dropLast(1).joinToString(", "), xs.last())

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecortesCard(libro: Libro, a: Int, mFoco: Int?, plata: (Double) -> String, ir: ((NivelCuentas) -> Unit)?) {
    val d = remember(libro, a, mFoco) {
        Recortes.de(a, hoy(), mFoco) { m ->
            libro.suma("${YearMonth.of(a, m)}-").categorias.filterKeys { it.first == Tipo.GAS }.mapKeys { it.key.second }
        }
    }
    RutaCard {
        Text(stringResource(R.string.rc_titulo), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.rc_sub, a.toString()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (d == null) {
            Text(stringResource(R.string.rc_vacio), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@RutaCard
        }
        val nm = mesEnFraseR(d.foco); val nmT = nombreMes(d.foco)
        Text((when (d.previos) { 0 -> stringResource(R.string.rc_solo, nm); 1 -> stringResource(R.string.rc_frente_1, nmT); else -> stringResource(R.string.rc_frente_n, nmT, d.previos) }) +
            " " + stringResource(R.string.rc_toca), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        // El consejo: dónde se pasó y cuánto queda libre volviendo al promedio
        val sub = d.subieron
        if (d.previos == 0 || sub.isEmpty()) {
            val bien = d.previos > 0
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (bien) Icons.Outlined.CheckCircle else Icons.Outlined.Info, null, Modifier.size(18.dp), tint = if (bien) colorTipo(Tipo.ING) else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(if (bien) stringResource(R.string.rc_bien, nm) else stringResource(R.string.rc_sin_previos, nm), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.rc_mas, nm, unirY(sub.map { nombreCategoria(Tipo.GAS, it.k) })), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(stringResource(if (sub.size > 1) R.string.rc_vuelve else R.string.rc_vuelve_1, plata(d.ahorro.roundToInt().toDouble())), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.height(6.dp))
        val oscuro = MaterialTheme.colorScheme.background.let { 0.299f * it.red + 0.587f * it.green + 0.114f * it.blue } < 0.5f
        val rojo = if (oscuro) Color(0xFFE58B73) else Color(0xFFA3361F); val verde = colorTipo(Tipo.ING)
        val gris = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f); val burdeos = MaterialTheme.colorScheme.primary
        val igual = stringResource(R.string.rc_igual)
        d.cats.take(12).forEachIndexed { i, c ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val n = nombreCategoria(Tipo.GAS, c.k)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .let { m -> if (ir != null) m.clickable(role = Role.Button) { ir(NivelCuentas.RegistroN(EscalaReg.MES.codigo, YearMonth.of(d.a, d.foco).atDay(1), "gas:${c.k}")) } else m }
                .padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(n, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.rc_anio, plata(c.anual)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(plata(c.este), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        val dif = c.dif; val prom = c.prom ?: 0.0
                        when {
                            dif == null -> Text("—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            abs(dif) < max(1.0, prom * 0.05) -> Text(igual, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> Text((if (dif > 0) "▲ " else "▼ ") + plata(abs(dif)) + (if (prom > 0) " (${if (dif > 0) "+" else "−"}${(abs(dif) / prom * 100).roundToInt()} %)" else ""),
                                style = MaterialTheme.typography.bodySmall, fontWeight = if (dif > 0) FontWeight.SemiBold else FontWeight.Normal, color = if (dif > 0) rojo else verde)
                        }
                    }
                }
                // Los 12 meses de la categoría en su propia escala: se ve si sube o baja aunque sea pequeña
                val mx = max(c.serie.max(), 1.0)
                Row(Modifier.fillMaxWidth().height(26.dp).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                    c.serie.forEachIndexed { j, v ->
                        val m = j + 1
                        Box(Modifier.weight(1f).fillMaxHeight(if (v > 0) max(0.08f, (v / mx).toFloat()) else 0f)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (m == d.foco) burdeos else if (m > max(d.ultimo, d.foco)) Color.Transparent else gris))
                    }
                }
            }
        }
        if (d.cats.size > 12) Text(stringResource(R.string.rc_mas_cats, d.cats.size - 12), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // El año en una franja: los mismos colores por categoría en todos los meses (7 con color, el resto en «Otras»)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.rc_franja), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.rc_franja_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        val colores = coloresCategorias()
        val top = d.cats.take(7).map { it.k }
        fun idx(k: String) = top.indexOf(k).let { if (it < 0) 7 else it }
        val maxMes = max(d.meses.maxOf { it.total }, 1.0)
        val sinGastos = stringResource(R.string.rc_sin_gastos)
        d.meses.forEach { x ->
            val act = x.m == d.foco
            val partes = x.c.entries.sortedBy { idx(it.key) }
            val desc = nombreMes(x.m) + ": " + if (x.total > 0) partes.map { "${nombreCategoria(Tipo.GAS, it.key)} ${(it.value / x.total * 100).roundToInt()} %" }.joinToString(", ") else sinGastos
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (act) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .let { m -> if (ir != null && x.total > 0) m.clickable(role = Role.Button) { ir(NivelCuentas.Mes(YearMonth.of(d.a, x.m))) } else m }
                .heightIn(min = 40.dp).padding(horizontal = 6.dp).semantics(mergeDescendants = true) { contentDescription = desc },
                verticalAlignment = Alignment.CenterVertically) {
                Text(mesCortoR(x.m), Modifier.width(40.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = if (act) FontWeight.Bold else FontWeight.Normal,
                    color = if (act) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                BoxWithConstraints(Modifier.weight(1f).height(16.dp)) {
                    if (x.total > 0) Row(Modifier.width(maxWidth * max(0.04, x.total / maxMes).toFloat()).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        partes.forEachIndexed { j, (k, v) ->
                            val forma = RoundedCornerShape(topStart = if (j == 0) 4.dp else 0.dp, bottomStart = if (j == 0) 4.dp else 0.dp,
                                topEnd = if (j == partes.lastIndex) 4.dp else 0.dp, bottomEnd = if (j == partes.lastIndex) 4.dp else 0.dp)
                            Box(Modifier.weight(v.toFloat()).fillMaxHeight().clip(forma).background(colores[idx(k)]))
                        }
                    }
                }
                Text(if (x.total > 0) plataCorta(x.total) else "—", Modifier.width(64.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
            }
        }
        Spacer(Modifier.height(8.dp))
        val otras = stringResource(R.string.rc_otras)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (d.cats.take(7).mapIndexed { i, c -> nombreCategoria(Tipo.GAS, c.k) to colores[i] } + if (d.cats.size > 7) listOf(otras to colores[7]) else emptyList()).forEach { (n, col) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(col)); Spacer(Modifier.width(6.dp))
                    Text(n, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun mesEnFraseR(m: Int) = com.rutaalacima.app.ui.ruta.mesEnFrase(m)
