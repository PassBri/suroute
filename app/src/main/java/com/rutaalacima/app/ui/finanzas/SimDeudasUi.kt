package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.domain.model.SimDeudas
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.util.hoy
import java.time.YearMonth

/*
 * Salir de deudas: comparador de métodos lado a lado y simulador «¿Y si…?» (abono extra y compra de cartera),
 * igual que la web (web/js/70-deudas-sim.js) e iPhone. Simular no guarda nada.
 */

private fun mesLibre(n: Int): String { val ym = YearMonth.from(hoy()).plusMonths(n.toLong()); return com.rutaalacima.app.ui.ruta.mesEnFrase(ym.monthValue) + " " + ym.year }

@Composable
private fun nombreMetodo(m: String): String = stringResource(when (m) {
    "avalancha" -> R.string.cu_avalancha; "bola" -> R.string.cu_bola; "flujo" -> R.string.cu_flujo; "hibrido" -> R.string.cu_hibrido
    "propio" -> R.string.cu_propio; else -> R.string.sd_minimos })

/** Cada método con sus cifras: libre en, intereses, ahorro frente a mínimos y cuota liberada en 12 meses. */
@Composable
fun ComparadorDeudas(l: List<Deudas.Hoy>, d: Deudas.Datos, plata: (Double) -> String) {
    val planes = remember(l, d.extra) { (Deudas.METODOS + "minimos").associateWith { Deudas.plan(l, it, if (it == "minimos") 0.0 else d.extra) } }
    val base = planes.getValue("minimos")
    val cs = MaterialTheme.colorScheme
    RutaCard {
        Text(stringResource(R.string.sd_comparar), style = MaterialTheme.typography.titleMedium)
        Text(if (d.extra > 0) stringResource(R.string.sd_comparar_d, plata(d.extra)) else stringResource(R.string.sd_comparar_d0),
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        planes.forEach { (m, p) ->
            val sel = m == d.metodo
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombreMetodo(m), style = MaterialTheme.typography.titleSmall, color = if (sel) cs.primary else cs.onSurface)
                if (sel) Icon(Icons.Filled.Check, null, Modifier.padding(start = 4.dp).size(18.dp), tint = cs.primary)
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val ahorro = when { m == "minimos" || p.meses == null -> "—"; base.meses == null -> stringResource(R.string.sd_si_terminas)
                    else -> plata(Math.round((base.interes - p.interes).coerceAtLeast(0.0)).toDouble()) }
                listOf(
                    stringResource(R.string.sd_col_libre) to (p.meses?.let { mesLibre(it) } ?: stringResource(R.string.sd_sin_fecha)),
                    stringResource(R.string.sd_col_interes) to (if (p.meses != null) plata(Math.round(p.interes).toDouble()) else "—"),
                    stringResource(R.string.sd_col_ahorro) to ahorro,
                    stringResource(R.string.sd_col_libera) to (if (p.meses != null) plata(Math.round(SimDeudas.libera12(p, l)).toDouble()) else "—"),
                ).forEach { (t, v) ->
                    Column(Modifier.weight(1f)) {
                        Text(t, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 2)
                        Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

/** «¿Y si…?»: abono extra único o compra de cartera, frente a tu plan de hoy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimuladorDeudas(l: List<Deudas.Hoy>, d: Deudas.Datos, plata: (Double) -> String) {
    val vivas = l.filter { it.actual > 0 }
    if (vivas.isEmpty()) return
    val actual = remember(l, d) { Deudas.plan(l, d.metodo, d.extra) }
    val cs = MaterialTheme.colorScheme
    var tipo by rememberSaveable { mutableStateOf(0) }
    var id by rememberSaveable { mutableStateOf(vivas.maxBy { it.deuda.tasa }.deuda.id) }
    var monto by rememberSaveable { mutableStateOf("") }
    var ids by rememberSaveable { mutableStateOf(listOf<String>()) }
    var tasa by rememberSaveable { mutableStateOf("") }
    var plazo by rememberSaveable { mutableStateOf("") }
    var costo by rememberSaveable { mutableStateOf("") }
    if (vivas.none { it.deuda.id == id }) id = vivas.first().deuda.id
    val num = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    RutaCard {
        Text(stringResource(R.string.sd_ysi), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.sd_ysi_d), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(R.string.sd_abono, R.string.sd_cartera).forEachIndexed { i, t ->
                SegmentedButton(selected = tipo == i, onClick = { tipo = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(stringResource(t), maxLines = 1) }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (tipo == 0) {
            var abierto by remember { mutableStateOf(false) }
            val x = vivas.first { it.deuda.id == id }
            ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
                OutlinedTextField("${x.deuda.nombre} · ${plata(x.actual)}", {}, readOnly = true, label = { Text(stringResource(R.string.sd_a_que)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
                ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                    vivas.forEach { y -> DropdownMenuItem(text = { Text("${y.deuda.nombre} · ${plata(y.actual)}") }, onClick = { id = y.deuda.id; abierto = false }) }
                }
            }
            OutlinedTextField(monto, { monto = it }, label = { Text(stringResource(R.string.sd_abono_monto)) }, singleLine = true, keyboardOptions = num, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            val m = kotlin.math.abs(Finanzas.monto(monto))
            Spacer(Modifier.height(12.dp))
            if (m > 0) {
                Resultado(SimDeudas.abono(l, d.metodo, d.extra, id, m), actual, 0.0, plata)
                Text(stringResource(R.string.sd_abono_nota), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            } else Text(stringResource(R.string.sd_abono_vacio), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        } else {
            Text(stringResource(R.string.sd_unir), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            vivas.forEach { y ->
                val marcada = y.deuda.id in ids
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(marcada, { ids = if (it) ids + y.deuda.id else ids - y.deuda.id })
                    Text(y.deuda.nombre, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${plata(y.actual)} · ${com.rutaalacima.app.domain.model.Cuentas.numero(y.deuda.tasa)} %", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                OutlinedTextField(tasa, { tasa = it }, label = { Text(stringResource(R.string.sd_tasa)) }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                OutlinedTextField(plazo, { plazo = it.filter(Char::isDigit).take(3) }, label = { Text(stringResource(R.string.sd_plazo)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(costo, { costo = it }, label = { Text(stringResource(R.string.sd_costo)) }, singleLine = true, keyboardOptions = num, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            val t = kotlin.math.abs(Finanzas.monto(tasa)); val n = plazo.toIntOrNull() ?: 0; val c = kotlin.math.abs(Finanzas.monto(costo))
            Spacer(Modifier.height(12.dp))
            if (ids.any { i -> vivas.any { it.deuda.id == i } } && t > 0 && n > 0) {
                val r = SimDeudas.cartera(l, d.metodo, d.extra, ids.toSet(), t, n, c)
                Text(stringResource(R.string.sd_cartera_res, plata(Math.round(r.saldo).toDouble()), plata(Math.round(r.cuota).toDouble())), style = MaterialTheme.typography.bodyMedium)
                val dc = r.antes - r.cuota
                if (r.antes > 0 && kotlin.math.abs(dc) > 0.5) Text(stringResource(if (dc > 0) R.string.sd_cartera_menos else R.string.sd_cartera_mas, plata(Math.round(r.antes).toDouble()), plata(Math.round(kotlin.math.abs(dc)).toDouble())),
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Resultado(r.plan, actual, 0.0, plata)
                Text(stringResource(R.string.sd_cartera_nota), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            } else Text(stringResource(R.string.sd_cartera_vacio), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

/** La simulación frente al plan de hoy: cuándo quedas libre y cuánto pagas en intereses. */
@Composable
private fun Resultado(p: Deudas.Plan, actual: Deudas.Plan, costo: Double, plata: (Double) -> String) {
    val cs = MaterialTheme.colorScheme
    val pm = p.meses
    if (pm == null) { Text(stringResource(R.string.sd_no_baja), style = MaterialTheme.typography.bodyMedium, color = cs.error); return }
    val am = actual.meses
    if (am == null) { Text(stringResource(R.string.sd_hoy_no_baja, mesLibre(pm), plata(Math.round(p.interes).toDouble())), style = MaterialTheme.typography.bodyMedium); return }
    val dm = am - pm; val di = actual.interes - p.interes - costo
    val ok = colorTipo(com.rutaalacima.app.domain.model.Cuentas.Tipo.ING)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.sd_libre), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(mesLibre(pm), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(when { dm > 0 -> stringResource(R.string.sd_antes, stringResource(R.string.cu_meses_x, "$dm")); dm < 0 -> stringResource(R.string.sd_despues, stringResource(R.string.cu_meses_x, "${-dm}")); else -> stringResource(R.string.sd_mismo_mes) },
                style = MaterialTheme.typography.bodySmall, color = if (dm > 0) ok else if (dm < 0) cs.error else cs.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.sd_intereses), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(plata(Math.round(p.interes + costo).toDouble()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start)
            Text(when { di > 0.5 -> stringResource(R.string.sd_ahorras, plata(Math.round(di).toDouble())); di < -0.5 -> stringResource(R.string.sd_pagas_mas, plata(Math.round(-di).toDouble())); else -> stringResource(R.string.sd_lo_mismo) },
                style = MaterialTheme.typography.bodySmall, color = if (di > 0.5) ok else if (di < -0.5) cs.error else cs.onSurfaceVariant)
        }
    }
}
