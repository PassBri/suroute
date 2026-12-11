package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Espera
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.ui.components.RutaCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/*
 * Lista de espera (igual que la web, web/js/73-espera.js, e iPhone): la regla de oro contra las compras emocionales.
 */

private fun Libro.espera() = Espera.leer(respuestas[Espera.CLAVE])
private fun cuando(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))

@Composable
fun EsperaResumen(libro: Libro, onAbrir: () -> Unit) {
    val l = libro.espera(); val ahora = System.currentTimeMillis(); val n = Espera.listas(l, ahora); val v = Espera.vivas(l).size
    RutaCard(onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.HourglassTop, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.es_titulo), style = MaterialTheme.typography.titleSmall)
                Text(when { n > 0 -> stringResource(R.string.es_listas, n); v > 0 -> stringResource(R.string.es_en_espera_n, v); else -> stringResource(R.string.es_sub) },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun EsperaPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val l = libro.espera(); val ahora = System.currentTimeMillis(); val cs = MaterialTheme.colorScheme
    var que by remember { mutableStateOf("") }; var cuanto by remember { mutableStateOf("") }; var horas by remember { mutableStateOf(48) }
    var cat by remember { mutableStateOf("compras") }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            Text(stringResource(R.string.es_intro), style = MaterialTheme.typography.bodyMedium)
            val ev = Espera.evitado(l)
            if (ev > 0) Text(stringResource(R.string.es_evitado, plata(ev)), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                color = colorTipo(Cuentas.Tipo.ING), modifier = Modifier.padding(top = 8.dp))
            OutlinedTextField(que, { que = it.take(80) }, label = { Text(stringResource(R.string.es_que)) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            OutlinedTextField(cuanto, { cuanto = it }, label = { Text(stringResource(R.string.es_cuanto)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            SelectorBolsillo(cat) { cat = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Espera.HORAS.forEach { h -> FilterChip(horas == h, { horas = h }, label = { Text(stringResource(when (h) { 24 -> R.string.es_24; 48 -> R.string.es_48; else -> R.string.es_7d })) }) }
            }
            val m = kotlin.math.abs(Finanzas.monto(cuanto))
            Button(onClick = { vm.esperaAgregar(que.trim(), m, cat, horas); que = ""; cuanto = "" }, enabled = que.isNotBlank() && m > 0, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.es_poner))
            }
        }
        val vivas = Espera.vivas(l).sortedBy { it.desde }
        if (vivas.isNotEmpty()) RutaCard {
            Text(stringResource(R.string.es_en_espera), style = MaterialTheme.typography.titleMedium)
            vivas.forEachIndexed { i, x ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant) else Spacer(Modifier.height(8.dp))
                Text(x.n, style = MaterialTheme.typography.titleSmall)
                Text("${plata(x.m)} · ${nombreCategoria(Cuentas.Tipo.GAS, x.c)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Text(if (x.lista(ahora)) stringResource(R.string.es_ya) else stringResource(R.string.es_desde, cuando(x.desde)), style = MaterialTheme.typography.bodySmall,
                    color = if (x.lista(ahora)) cs.primary else cs.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    if (x.lista(ahora)) Button(onClick = { vm.esperaDecidir(x, "si") }) { Text(stringResource(R.string.es_si)) }
                    OutlinedButton(onClick = { vm.esperaDecidir(x, "no") }) { Text(stringResource(R.string.es_no)) }
                }
            }
        }
        val hechas = l.filter { it.e.isNotEmpty() }.takeLast(8).reversed()
        if (hechas.isNotEmpty()) RutaCard {
            Text(stringResource(R.string.es_decidiste), style = MaterialTheme.typography.titleMedium)
            hechas.forEach { x ->
                Spacer(Modifier.height(6.dp))
                Text("${x.n} · ${plata(x.m)} · " + stringResource(if (x.e == "si") R.string.es_compraste else R.string.es_no_compraste), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Elegir el bolsillo de gasto (las categorías de la persona). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SelectorBolsillo(actual: String, onElegir: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val cats = Cuentas.categorias(Cuentas.Tipo.GAS, LocalPropias.current).map { it.first }
    androidx.compose.material3.ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = Modifier.padding(top = 8.dp)) {
        OutlinedTextField(nombreCategoria(Cuentas.Tipo.GAS, actual), {}, readOnly = true, singleLine = true, label = { Text(stringResource(R.string.es_bolsillo)) },
            trailingIcon = { androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(abierto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable))
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            cats.forEach { c -> androidx.compose.material3.DropdownMenuItem(text = { Text(nombreCategoria(Cuentas.Tipo.GAS, c)) }, onClick = { onElegir(c); abierto = false }) }
        }
    }
}
