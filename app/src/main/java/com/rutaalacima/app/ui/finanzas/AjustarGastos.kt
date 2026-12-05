package com.rutaalacima.app.ui.finanzas

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Mochila
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.domain.model.Fijos
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.min

/* «Ajustar mis gastos» (igual que la web, 63-bolsos.js, y el iPhone, AjustarGastos.swift): la división del informe
 * («Cómo dividir tus gastos») convertida en topes del mes. Con los últimos 12 meses: lo esencial hasta el 50 % de lo que
 * entra y lo variable hasta el 30 %; las cuentas fijas y los bolsillos con pin no se recortan, y ningún bolsillo baja más
 * de la mitad. Lo fijo se toma de las cuentas fijas de este mes; lo variable, del promedio recortado. */

/** Un bolsillo con su tope sugerido. */
data class TopeSugerido(val c: String, val nom: String, val verde: Boolean, val fija: Boolean, val prom: Double, val sug: Double, val act: Double)
/** Los topes sugeridos, por mochila, y cuánto cabe en cada una al mes. */
data class AjusteGastos(val n: Int, val filas: List<TopeSugerido>, val limVerde: Double, val limAmarilla: Double)

fun ajusteGastos(ctx: Context, libro: Libro): AjusteGastos? {
    val ymH = YearMonth.now(); val hoy = LocalDate.now()
    val meses = (11 downTo 0).map { ymH.minusMonths(it.toLong()).toString() }
    val dias = libro.dias.filterKeys { f -> f <= hoy.toString() && meses.any { f.startsWith(it) } }.filterValues { it.isNotEmpty() }
    val n = max(1, dias.keys.map { it.take(7) }.distinct().size)
    val s = Cuentas.sumar(dias.values.flatten(), libro.propias); val ingT = s.ing
    if (ingT <= 0) return null
    fun nom(c: String) = if (c.startsWith("u_")) libro.propias["gas"]?.firstOrNull { it.c == c }?.n ?: c
        else ctx.resources.getIdentifier("cu_cat_gas_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }
    fun mil(v: Double) = Math.round(v / 1000) * 1000.0
    val fxB = Fijos.porBolsillo(libro.fijos, meses, hoy)
    class F(val c: String, val real: Double, val verde: Boolean, var fija: Boolean, val fijoP: Double) { var tope = 0.0 }
    val base = Cuentas.categorias(Tipo.GAS, libro.propias, conQuitados = true).map { (c, mo) -> val r = Math.round(s.categorias[Tipo.GAS to c] ?: 0.0).toDouble()
        F(c, r, mo == Mochila.VERDE, "gas:$c" in libro.fijosBol, min(r, Math.round(fxB[c] ?: 0.0).toDouble())) }.filter { it.real > 0 }
    listOf(true to .5, false to .3).forEach { (v, cuota) ->
        val xs = base.filter { it.verde == v }; val real = xs.sumOf { it.real }; val limite = cuota * ingT; val fijo = xs.sumOf { if (it.fija) it.real else it.fijoP }
        val f = if (real > limite) max(0.0, limite - fijo) / max(1.0, real - fijo) else 1.0
        xs.forEach { if (it.fijoP >= it.real) it.fija = true; it.tope = if (it.fija) it.real else it.fijoP + mil((it.real - it.fijoP) * max(f, .5)) }
    }
    val ymS = ymH.toString()
    fun fijoMes(c: String) = libro.fijos.filter { it.t == "gas" && it.c == c }.sumOf { Fijos.enMeses(it, listOf(ymS), hoy, hastaHoy = false) }
    val filas = base.sortedWith(compareByDescending<F> { it.verde }.thenByDescending { it.real }).map { x ->
        val fm = fijoMes(x.c); val prom = Math.round(x.real / n).toDouble(); val variable = max(0.0, x.tope - x.fijoP) / n
        val sug = if (x.fija && x.fijoP == 0.0) max(prom, fm) else fm + variable
        TopeSugerido(x.c, nom(x.c), x.verde, x.fija, prom, max(1000.0, mil(sug)), libro.topes["gas:${x.c}"] ?: 0.0)
    }
    return AjusteGastos(n, filas, mil(.5 * ingT / n), mil(.3 * ingT / n))
}

@Composable
fun AjustarGastosDialogo(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val aj = remember(libro) { ajusteGastos(ctx, libro) }
    // Se marcan los bolsillos sin tope; un tope que ya puso la persona solo cambia si lo marca
    var marcados by remember(aj) { mutableStateOf(aj?.filas?.filter { it.act == 0.0 }?.map { it.c }?.toSet() ?: emptySet()) }
    // Cada tope sugerido se puede cambiar: el texto que escribe la persona, y su valor para las sumas
    var textos by remember(aj) { mutableStateOf<Map<String, String>>(aj?.filas?.associate { it.c to Math.round(it.sug).toString() } ?: emptyMap()) }
    fun valor(c: String) = textos[c]?.filter { it.isDigit() }?.toDoubleOrNull() ?: 0.0
    AlertDialog(onDismissRequest = onCerrar, title = { Text(stringResource(R.string.aj_t)) },
        text = {
            if (aj == null) Text(stringResource(R.string.aj_vacio))
            else LazyColumn(Modifier.heightIn(max = 460.dp)) {
                item { Text(stringResource(R.string.aj_d, aj.n), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                listOf(true, false).forEach { verde ->
                    val xs = aj.filas.filter { it.verde == verde }
                    if (xs.isNotEmpty()) {
                        val suma = xs.sumOf { valor(it.c) }; val lim = if (verde) aj.limVerde else aj.limAmarilla
                        item {
                            Column(Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                                Text(stringResource(if (verde) R.string.hb_g_verde else R.string.hb_g_amarilla), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.aj_suma, plata(xs.sumOf { it.prom }), plata(suma), plata(lim)), style = MaterialTheme.typography.bodySmall,
                                    color = if (suma > lim + 1000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                if (suma > lim + 1000) Text(stringResource(R.string.hb_g_nota, if (verde) 50 else 30), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        items(xs, key = { it.c }) { x -> val on = x.c in marcados
                            Row(Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { marcados = if (on) marcados - x.c else marcados + x.c }.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Checkbox(on, null)
                                Column(Modifier.weight(1f)) {
                                    Text(x.nom + if (x.fija) " · " + stringResource(R.string.hb_cuota_fija) else "", style = MaterialTheme.typography.bodyMedium)
                                    Text(stringResource(R.string.aj_fila, plata(x.prom), if (x.act > 0) plata(x.act) else stringResource(R.string.aj_sin)),
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val etiqueta = stringResource(R.string.aj_campo, x.nom)
                                OutlinedTextField(textos[x.c] ?: "", { t -> val limpio = t.filter { it.isDigit() }.take(12)
                                        textos = textos + (x.c to limpio); marcados = marcados + x.c },
                                    Modifier.width(124.dp).semantics { contentDescription = etiqueta }, singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), supportingText = null)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
                        }
                    }
                }
                // Lo que gasta hoy frente a lo sugerido, y la diferencia
                item { val p = aj.filas.sumOf { it.prom }; val sg = aj.filas.sumOf { valor(it.c) }; val dif = p - sg
                    Column(Modifier.padding(top = 12.dp)) {
                        Text(stringResource(R.string.aj_total, plata(p), plata(sg)), style = MaterialTheme.typography.titleSmall)
                        Text(if (kotlin.math.abs(dif) < 1000) stringResource(R.string.aj_dif_igual) else if (dif > 0) stringResource(R.string.aj_dif_menos, plata(dif)) else stringResource(R.string.aj_dif_mas, plata(-dif)),
                            style = MaterialTheme.typography.bodyMedium)
                    } }
                item { Text(stringResource(R.string.aj_nota), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        confirmButton = {
            val listos = aj?.filas?.filter { it.c in marcados && valor(it.c) > 0 }.orEmpty()
            if (aj != null) Button(enabled = listos.isNotEmpty(), onClick = {
                vm.ponerTopes(listos.associate { it.c to valor(it.c) })
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.aj_listo, listos.size)); onCerrar()
            }) { Text(stringResource(R.string.aj_aplicar, listos.size)) }
            else TextButton(onCerrar) { Text(stringResource(R.string.aj_entendido)) }
        },
        dismissButton = { if (aj != null) TextButton(onCerrar) { Text(stringResource(android.R.string.cancel)) } })
}
