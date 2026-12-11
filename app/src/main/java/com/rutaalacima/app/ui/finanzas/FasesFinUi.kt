package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.FasesFin
import com.rutaalacima.app.domain.model.Salud
import com.rutaalacima.app.ui.components.RutaCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/*
 * Ascenso financiero en las siete fases del Viaje Transformativo (Método Ruta a la Cima), igual que la web
 * (web/js/68-fases-fin.js) e iPhone. Cada fase lleva a la herramienta que ya existe.
 */

internal fun Libro.fases(): FasesFin.Estado = FasesFin.de(FasesFin.leer(respuestas[FasesFin.CLAVE]), salud(null), metas, topes, deudas,
    dias.filter { it.value.isNotEmpty() }.keys.map { it.take(7) }.toSet())

@Composable
internal fun nombreFase(i: Int): String = stringResource(when (i) {
    0 -> R.string.ff_n_ORIENTACION; 1 -> R.string.ff_n_PREPARACION; 2 -> R.string.ff_n_TRAVESIA; 3 -> R.string.ff_n_ASCENSO
    4 -> R.string.ff_n_CULMINACION; 5 -> R.string.ff_n_CONTEMPLACION; else -> R.string.ff_n_DESCENSO })

@Composable
private fun queFase(i: Int): String = stringResource(when (i) {
    0 -> R.string.ff_d_ORIENTACION; 1 -> R.string.ff_d_PREPARACION; 2 -> R.string.ff_d_TRAVESIA; 3 -> R.string.ff_d_ASCENSO
    4 -> R.string.ff_d_CULMINACION; 5 -> R.string.ff_d_CONTEMPLACION; else -> R.string.ff_d_DESCENSO })

/** En el balance: la fase en la que va la persona. Lleva a la pantalla completa. */
@Composable
fun FasesFinResumen(libro: Libro, onAbrir: () -> Unit) {
    val f = libro.fases()
    RutaCard(onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Flag, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ff_titulo), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.ff_resumen, f.ciclo, f.actual + 1, nombreFase(f.actual)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Las siete fases como una ruta: hechas, la de ahora y las que vienen
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(7) { i ->
                val c = when { i == f.actual -> colorFase(i); f.ev[i].ok -> colorFase(i).copy(alpha = 0.5f); else -> MaterialTheme.colorScheme.outlineVariant }
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(c))
            }
        }
    }
}

/** La pantalla completa: las siete fases con su evidencia y el botón a su herramienta. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun FasesFinPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel, ir: (NivelCuentas) -> Unit) {
    val f = libro.fases()
    val datos = FasesFin.leer(libro.respuestas[FasesFin.CLAVE])
    var contemplar by remember { mutableStateOf(false) }
    var cerrar by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(stringResource(R.string.ff_resumen, f.ciclo, f.actual + 1, nombreFase(f.actual)), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.ff_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            repeat(7) { i ->
                val e = f.ev[i]; val ahora = i == f.actual
                val anillo = if (e.ok || ahora) colorFase(i) else colorFase(i).copy(alpha = 0.45f)
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).semantics { stateDescription = if (e.ok) "✓" else if (ahora) "→" else "" }) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (e.ok) anillo else Color.Transparent).border(2.dp, anillo, CircleShape), contentAlignment = Alignment.Center) {
                        if (e.ok) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(18.dp))
                        else Text("${i + 1}", fontWeight = FontWeight.SemiBold, color = anillo)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(nombreFase(i), style = MaterialTheme.typography.titleSmall, color = if (e.ok || ahora) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(queFase(i), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(evidencia(i, e, plata, f.ciclo > 1), style = MaterialTheme.typography.bodyMedium)
                        val accion: (() -> Unit)? = when (i) {
                            0 -> { { ir(NivelCuentas.SaludN(null)) } }
                            1, 4 -> { { ir(NivelCuentas.MetasN) } }
                            2 -> { { ir(NivelCuentas.Dia(LocalDate.now())) } }
                            3 -> { { ir(NivelCuentas.DeudasN) } }
                            5 -> { { contemplar = true } }
                            else -> if (ahora) { { cerrar = true } } else null
                        }
                        val texto = when (i) {
                            0 -> stringResource(R.string.ff_b_diag); 1, 4 -> stringResource(R.string.ff_b_metas); 2 -> stringResource(R.string.ff_b_hoy)
                            3 -> stringResource(R.string.ff_b_deudas); 5 -> stringResource(if (e.ok) R.string.ff_b_cont_editar else R.string.ff_b_cont)
                            else -> stringResource(R.string.ff_b_desc, f.ciclo)
                        }
                        if (accion != null) {
                            Spacer(Modifier.height(6.dp))
                            if (ahora) Button(onClick = accion) { Text(texto) } else OutlinedButton(onClick = accion) { Text(texto) }
                        }
                        // Las herramientas de Ascenso financiero que trabajan esta fase (igual que la web)
                        val hs = herramientas(i)
                        if (hs.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            hs.forEach { (n, destino) -> androidx.compose.material3.AssistChip(onClick = { ir(destino) }, label = { Text(stringResource(n)) }) }
                        }
                    }
                }
            }
        }
        if (f.historia.isNotEmpty()) RutaCard {
            Text(stringResource(R.string.ff_historia), style = MaterialTheme.typography.titleMedium)
            f.historia.reversed().forEach { h ->
                Spacer(Modifier.height(8.dp))
                val fecha = runCatching { LocalDate.parse(h.desc.f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }.getOrDefault(h.desc.f)
                Text(stringResource(R.string.ff_ciclo_cerrado, h.ciclo, fecha), style = MaterialTheme.typography.titleSmall)
                h.cont?.t?.takeIf { it.isNotBlank() }?.let { Text("«$it»", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
    if (contemplar) {
        var t by remember { mutableStateOf(datos.cont?.t.orEmpty()) }
        AlertDialog(onDismissRequest = { contemplar = false }, title = { Text(stringResource(R.string.ff_n_CONTEMPLACION)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ff_cont_d), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(t, { t = it.take(500) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.ff_cont_campo)) }, minLines = 3)
            } },
            confirmButton = { TextButton(onClick = { vm.ponerFases(FasesFin.contemplar(datos, t)); contemplar = false }, enabled = t.isNotBlank()) { Text(stringResource(R.string.ff_guardar)) } },
            dismissButton = { TextButton(onClick = { contemplar = false }) { Text(stringResource(R.string.cancelar)) } })
    }
    if (cerrar) AlertDialog(onDismissRequest = { cerrar = false }, title = { Text(stringResource(R.string.ff_n_DESCENSO)) },
        text = { Text(stringResource(R.string.ff_desc_conf, f.ciclo, f.ciclo + 1)) },
        confirmButton = { TextButton(onClick = { vm.ponerFases(FasesFin.descender(datos, f.foto)); cerrar = false }) { Text(stringResource(R.string.ff_b_desc, f.ciclo)) } },
        dismissButton = { TextButton(onClick = { cerrar = false }) { Text(stringResource(R.string.cancelar)) } })
}

/** Las herramientas de cada fase (igual que la web, 68-fases-fin.js). */
private fun herramientas(i: Int): List<Pair<Int, NivelCuentas>> = when (i) {
    0 -> listOf(R.string.cu_salud to NivelCuentas.SaludN(null))
    1 -> listOf(R.string.tpl_titulo to NivelCuentas.TopesN, R.string.ff_h_presupuesto to NivelCuentas.Mes(java.time.YearMonth.now()), R.string.fb_fijos to NivelCuentas.FijosN, R.string.fuga_titulo to NivelCuentas.FugasN, R.string.mf_titulo to NivelCuentas.MetasN)
    2 -> listOf(R.string.cu_hoy to NivelCuentas.Dia(LocalDate.now()), R.string.es_titulo to NivelCuentas.EsperaN)
    3 -> listOf(R.string.cu_deudas to NivelCuentas.DeudasN, R.string.p9_titulo to NivelCuentas.Plan90N, R.string.cu_patrimonio_titulo to NivelCuentas.PatrimonioN)
    4 -> listOf(R.string.ff_h_logradas to NivelCuentas.MetasN, R.string.hi_mis to NivelCuentas.HitosN)
    5 -> listOf(R.string.gr_titulo to NivelCuentas.GraficaN, R.string.ff_h_diag to NivelCuentas.SaludN(null))
    else -> listOf(R.string.ff_h_proximo to NivelCuentas.Plan90N)
}

@Composable
private fun evidencia(i: Int, e: FasesFin.Evidencia, plata: (Double) -> String, cicloNuevo: Boolean): String = when (i) {
    0 -> if (e.isf != null && e.nivel != null) stringResource(R.string.ff_e_isf, e.isf, stringResource(when (e.nivel) {
        Salud.Nivel.EXCELENTE -> R.string.cu_nivel_excelente; Salud.Nivel.BUENA -> R.string.cu_nivel_buena
        Salud.Nivel.MODERADA -> R.string.cu_nivel_moderada; Salud.Nivel.RIESGO -> R.string.cu_nivel_riesgo })) else stringResource(R.string.ff_e_isf_no)
    1 -> if (e.ok) stringResource(R.string.ff_e_prep, e.topes, e.metas) else stringResource(if (cicloNuevo) R.string.ff_e_prep_ciclo else R.string.ff_e_prep_no)
    2 -> if (e.ok) stringResource(R.string.ff_e_trav, e.meses) else stringResource(R.string.ff_e_trav, e.meses) + " " + stringResource(R.string.ff_e_trav_no)
    3 -> if (e.ok) listOfNotNull(
            e.bajo.takeIf { it > 0 }?.let { stringResource(R.string.ff_e_asc_deuda, plata(it)) },
            e.construye?.takeIf { it >= 0.1 }?.let { stringResource(R.string.ff_e_asc_aho, Math.round(it * 100).toInt()) }).joinToString(" ")
        else listOfNotNull(e.construye?.let { stringResource(R.string.ff_e_asc_aho, Math.round(it * 100).toInt()) }, stringResource(R.string.ff_e_asc_no, 10)).joinToString(" ")
    4 -> if (e.ok) stringResource(R.string.ff_e_cul, e.logros.joinToString(", ")) else stringResource(R.string.ff_e_cul_no)
    5 -> if (e.ok) "«${e.texto}»" else stringResource(R.string.ff_e_cont_no)
    else -> stringResource(R.string.ff_e_desc_no)
}

/** La fase de cada herramienta (igual que la web, 72-cinta-fases.js). */
fun faseDe(n: NivelCuentas): Int? = when (n) {
    is NivelCuentas.SaludN -> 0
    NivelCuentas.FugasN, NivelCuentas.TopesN, NivelCuentas.MetasN, NivelCuentas.FijosN, is NivelCuentas.Mes -> 1
    NivelCuentas.EsperaN, is NivelCuentas.Dia -> 2
    NivelCuentas.DeudasN, NivelCuentas.Plan90N, NivelCuentas.PatrimonioN -> 3
    NivelCuentas.HitosN -> 4
    NivelCuentas.GraficaN -> 5
    else -> null
}

/** Arriba de cada herramienta: las 7 fases (cumplidas, la de ahora y la de esta herramienta). Abre la expedición. */
@Composable
fun CintaFases(libro: Libro, fase: Int, onAbrir: () -> Unit) {
    val f = libro.fases(); val cs = MaterialTheme.colorScheme
    RutaCard(onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { i ->
                    val c = when { i == f.actual -> colorFase(i); f.ev[i].ok -> colorFase(i).copy(alpha = 0.5f); else -> cs.outlineVariant }
                    Box(Modifier.width(12.dp).height(6.dp).clip(CircleShape).background(c).then(if (i == fase) Modifier.border(1.5.dp, cs.secondary, CircleShape) else Modifier))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ff_cinta_t, f.actual + 1, nombreFase(f.actual)), style = MaterialTheme.typography.titleSmall)
                Text(if (fase == f.actual) stringResource(R.string.ff_cinta_aqui) else stringResource(R.string.ff_cinta_de, fase + 1, nombreFase(fase)),
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

/** El color de cada fase (igual que la web, --fase-1…7): con él se reconocen en el riel, la expedición y las cintas. */
@Composable
fun colorFase(i: Int): Color {
    val oscuro = MaterialTheme.colorScheme.background.let { 0.299f * it.red + 0.587f * it.green + 0.114f * it.blue } < 0.5f
    val claros = listOf(0xFF2F6F7A, 0xFF4A5E7A, 0xFF3E7A5A, 0xFF8F6214, 0xFF8E3B26, 0xFF6A4A7E, 0xFF5A666B)
    val oscuros = listOf(0xFF7FC1CB, 0xFF9EB2CF, 0xFF8CC7A2, 0xFFE2B66A, 0xFFE8A493, 0xFFC9AEDB, 0xFFA9B4B9)
    return Color((if (oscuro) oscuros else claros)[i.coerceIn(0, 6)])
}
