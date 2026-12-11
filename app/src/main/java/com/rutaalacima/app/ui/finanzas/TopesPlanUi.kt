package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.domain.model.TopesPlan
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.util.hoy

/*
 * Topes del mes (fase 2, Preparación), igual que la web (71b-topes.js) y el iPhone: lo que recibes, la proyección de cada
 * bolsillo de gastos y su tope, que se escribe aquí mismo; al pie, lo que queda por asignar y cómo cerraría el mes.
 */

fun Libro.topesPlan(): TopesPlan.Resultado = TopesPlan.de(dias, Cuentas.categorias(Tipo.ING, propias).map { it.first },
    Cuentas.categorias(Tipo.GAS, propias).map { it.first }, topes, hoy())

@Composable
fun TopesPlanPantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val r = remember(libro) { libro.topesPlan() }
    val cs = MaterialTheme.colorScheme
    var ajustar by rememberSaveable { mutableStateOf(false) }
    fun p(v: Double) = plata(Math.round(v).toDouble())
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            val sinTope = r.filas.count { it.tope <= 0 }
            val cuadra = kotlin.math.abs(r.queda) < maxOf(1000.0, r.recibes * 0.005)
            val cajas = listOf(
                Triple(R.string.tpl_recibes, r.recibes, if (r.metaIng > 0) stringResource(R.string.tpl_recibes_meta) else if (r.promIng > 0) stringResource(R.string.tpl_recibes_prom, r.meses) else stringResource(R.string.tpl_recibes_va)),
                Triple(R.string.tpl_topes, r.topes, stringResource(R.string.tpl_con_tope, r.filas.size - sinTope) + (if (sinTope > 0) " · " + stringResource(R.string.tpl_sin_tope, sinTope) else "")),
                Triple(R.string.tpl_metas, r.metas, stringResource(R.string.tpl_metas_sub)),
                Triple(R.string.tpl_queda, r.queda, stringResource(if (cuadra) R.string.tpl_cuadra else if (r.queda < 0) R.string.tpl_pasado else R.string.tpl_destino)),
            )
            cajas.chunked(2).forEach { par ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    par.forEach { (t, v, s) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh).padding(10.dp)) {
                            Text(stringResource(t), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Text(p(v), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                color = if (t == R.string.tpl_queda && v < 0) cs.primary else cs.onSurface)
                            Text(s, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            Text(stringResource(R.string.tpl_proy, r.dia, r.diasMes, p(r.proyGastos), p(r.libre)), style = MaterialTheme.typography.bodyMedium)
            val pasan = r.filas.count { it.pasa }
            if (pasan > 0) Text(stringResource(R.string.tpl_pasan, pasan), style = MaterialTheme.typography.bodyMedium, color = cs.primary)
            if (r.exceso > 0) Aviso(stringResource(R.string.tpl_aviso, p(r.exceso), r.pesados.map { "${nombreCategoria(Tipo.GAS, it.c)} (${p(it.tope)})" }.joinToString(", ")))
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = { ajustar = true }) {
                Icon(Icons.Filled.Balance, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.tpl_sugerir))
            }
        }
        // Las primas y demás ingresos extraordinarios: aparte del sueldo, con una idea de reparto
        if (r.extraMes > 0) RutaCard {
            Text(stringResource(R.string.tpl_extra_t), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.tpl_extra_d, p(r.extraMes)), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.tpl_extra_sug, p(r.extraMes * 0.5), p(r.extraMes * 0.3), p(r.extraMes * 0.2)),
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        } else if (r.posibleExtra > 0) RutaCard { Aviso(stringResource(R.string.tpl_extra_hint, p(r.posibleExtra))) }
        SistemaRepartoCard(libro, r, plata, vm)
        val ing = r.ingresos.filter { it.meta > 0 || it.prom > 0 || it.va > 0 }
        if (ing.isNotEmpty()) RutaCard {
            Text(stringResource(R.string.tpl_lo_recibes), style = MaterialTheme.typography.titleMedium)
            ing.forEachIndexed { i, x ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant) else Spacer(Modifier.height(8.dp))
                Text(nombreCategoria(Tipo.ING, x.c), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dato(stringResource(R.string.tpl_promedio), p(x.prom), Modifier.weight(1f))
                    Dato(stringResource(R.string.tpl_este_mes), p(x.va), Modifier.weight(1f))
                    CampoPlan(stringResource(R.string.tpl_esperas), x.meta, x.prom, Modifier.weight(1.3f)) { vm.ponerTope(Tipo.ING, x.c, it) }
                }
            }
        }
        RutaCard {
            Text(stringResource(R.string.tpl_bolsillos), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.tpl_ayuda), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            if (r.filas.isEmpty()) Text(stringResource(R.string.tpl_vacio), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            val mochilas = remember(libro) { Cuentas.categorias(Tipo.GAS, libro.propias).toMap() }
            r.filas.forEachIndexed { i, x ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant) else Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nombreCategoria(Tipo.GAS, x.c), style = MaterialTheme.typography.titleSmall)
                    mochilas[x.c]?.let { Spacer(Modifier.width(6.dp)); androidx.compose.foundation.layout.Box(Modifier.size(7.dp).clip(CircleShape).background(colorMochila(it))) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dato(stringResource(R.string.tpl_promedio), p(x.prom), Modifier.weight(1f))
                    Dato(stringResource(R.string.tpl_llevas), p(x.va), Modifier.weight(1f))
                    Dato(stringResource(R.string.tpl_proyeccion), (if (x.pasa) "▲ " else "") + p(x.proy), Modifier.weight(1f), resaltar = x.pasa)
                }
                CampoPlan(stringResource(R.string.tpl_tope), x.tope, x.proy, Modifier.fillMaxWidth().padding(top = 4.dp)) { vm.ponerTope(Tipo.GAS, x.c, it) }
            }
        }
    }
    if (ajustar) AjustarGastosDialogo(libro, plata, vm) { ajustar = false }
}

/** Un aviso con su ícono, sobre un fondo dorado suave. */
@Composable
private fun Aviso(texto: String) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Dato(et: String, v: String, modifier: Modifier, resaltar: Boolean = false) {
    Column(modifier) {
        Text(et, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = if (resaltar) FontWeight.Bold else FontWeight.Normal,
            color = if (resaltar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

/** Un monto que se guarda al salir del campo (el tope de un bolsillo o lo que se espera recibir). */
@Composable
private fun CampoPlan(et: String, valor: Double, sugerido: Double, modifier: Modifier, onGuardar: (Double) -> Unit) {
    var texto by remember(valor) { mutableStateOf(if (valor > 0) Cuentas.numero(valor) else "") }
    OutlinedTextField(texto, { texto = it.take(16) }, singleLine = true, label = { Text(et) },
        placeholder = { if (sugerido > 0) Text(Cuentas.numero(sugerido)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.onFocusChanged { f -> if (!f.isFocused) { val n = kotlin.math.abs(Finanzas.monto(texto)); if (n != valor) onGuardar(n) } })
}


/** Tu sistema de reparto (igual que la web): cinco formas de repartir lo que recibes, la sugerida según tu situación (reglas fijas, sin IA). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SistemaRepartoCard(libro: Libro, r: com.rutaalacima.app.domain.model.TopesPlan.Resultado, plata: (Double) -> String, vm: CuentasViewModel) {
    val SR = com.rutaalacima.app.domain.model.SistemaReparto
    val cs = MaterialTheme.colorScheme
    fun p(v: Double) = plata(Math.round(v).toDouble())
    val mochilas = remember(libro) { Cuentas.categorias(Tipo.GAS, libro.propias).toMap() }
    val verdes = r.filas.filter { mochilas[it.c] == Cuentas.Mochila.VERDE }; val amarillas = r.filas.filter { mochilas[it.c] != Cuentas.Mochila.VERDE }
    val verde = verdes.sumOf { it.proy }; val amarilla = amarillas.sumOf { it.proy }
    // El colchón que de verdad tienes: tu fondo de emergencia y el efectivo de tus cuentas, en meses de gastos necesarios (igual que la web)
    val fondo = remember(libro) { val s = libro.salud(null); val fm = s.fijos / s.meses.coerceAtLeast(1); if (fm > 0) (s.fondoReal + s.efectivo) / fm else 0.0 }
    val malas = libro.deudas.filter { it.actual > 0 && it.deuda.tipo != "buena" }
    val sug = SR.sugerido(r.recibes, r.proyGastos, verde, fondo, malas.size, malas.any { it.deuda.tasa >= 20 })
    val elegido = SR.de(libro.respuestas[SR.CLAVE]) ?: SR.de(sug.k)!!
    val ym = r.ym
    val futuro = maxOf(r.metas, libro.dias.filterKeys { it.startsWith(ym) }.values.flatten().filter { (it.t == "aho" || it.t == "inv" || it.t == "gen") && !it.virtual }.sumOf { it.m })
    @Composable fun nombre(k: String) = stringResource(when (k) { "rescate" -> R.string.sr_rescate; "arranque" -> R.string.sr_arranque; "equilibrio" -> R.string.sr_equilibrio; "acelerador" -> R.string.sr_acelerador; else -> R.string.sr_libertad })
    @Composable fun desc(k: String) = stringResource(when (k) { "rescate" -> R.string.sr_rescate_d; "arranque" -> R.string.sr_arranque_d; "equilibrio" -> R.string.sr_equilibrio_d; "acelerador" -> R.string.sr_acelerador_d; else -> R.string.sr_libertad_d })
    val porque = when (sug.porque) {
        "deficit" -> stringResource(R.string.sr_porque_deficit); "cara" -> stringResource(R.string.sr_porque_cara)
        "fondo" -> stringResource(R.string.sr_porque_fondo, String.format(java.util.Locale.getDefault(), "%.1f", sug.meses)); "fijos" -> stringResource(R.string.sr_porque_fijos)
        "deudas" -> stringResource(R.string.sr_porque_deudas); "libre" -> stringResource(R.string.sr_porque_libre); else -> stringResource(R.string.sr_porque_acel)
    }
    val repartidos = stringResource(R.string.sr_repartidos, nombre(elegido.k) + " " + elegido.reparto)
    RutaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.sr_t), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (r.recibes > 0) Text(stringResource(R.string.sr_de, p(r.recibes)), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        }
        Text(stringResource(R.string.sr_sugiero, nombre(sug.k) + " " + SR.de(sug.k)!!.reparto, porque), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SR.TODOS.forEach { x ->
                val sel = x.k == elegido.k
                Column(Modifier.width(104.dp).clip(RoundedCornerShape(14.dp))
                    .border(if (sel) 2.dp else 1.dp, if (sel) cs.primary else cs.outlineVariant, RoundedCornerShape(14.dp))
                    .background(if (sel) cs.primaryContainer.copy(alpha = 0.35f) else cs.surface)
                    .selectable(sel, role = androidx.compose.ui.semantics.Role.RadioButton) { vm.sistema(x.k) }.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        androidx.compose.foundation.layout.Box(Modifier.weight(x.verde.toFloat()).fillMaxHeight().background(colorMochila(Cuentas.Mochila.VERDE)))
                        androidx.compose.foundation.layout.Box(Modifier.weight(x.amarilla.toFloat()).fillMaxHeight().background(colorMochila(Cuentas.Mochila.AMARILLA)))
                        androidx.compose.foundation.layout.Box(Modifier.weight(x.roja.toFloat()).fillMaxHeight().background(colorMochila(Cuentas.Mochila.ROJA)))
                    }
                    Text(nombre(x.k), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(x.reparto, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    if (x.k == sug.k) Text(stringResource(R.string.sr_sugerido), style = MaterialTheme.typography.labelSmall, color = cs.onTertiaryContainer,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(cs.tertiaryContainer).padding(horizontal = 6.dp, vertical = 1.dp))
                }
            }
        }
        Text(desc(elegido.k), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 10.dp))
        if (r.recibes > 0) {
            listOf(Triple(R.string.sr_verde, elegido.verde, verde) to Cuentas.Mochila.VERDE, Triple(R.string.sr_amarilla, elegido.amarilla, amarilla) to Cuentas.Mochila.AMARILLA,
                Triple(R.string.sr_roja, elegido.roja, futuro) to Cuentas.Mochila.ROJA).forEach { (t, mo) ->
                val (et, ideal, va) = t; val roja = mo == Cuentas.Mochila.ROJA
                val mal = if (roja) va < ideal * r.recibes - 1000 else va > ideal * r.recibes + 1000
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colorMochila(mo))); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(et), style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { (va / r.recibes).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 3.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = colorMochila(mo), trackColor = cs.surfaceContainerHighest, drawStopIndicator = {}, gapSize = 0.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(p(ideal * r.recibes), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(if (roja) R.string.sr_llevas else R.string.sr_proyectas, p(va)), style = MaterialTheme.typography.labelSmall, color = if (mal) cs.primary else colorMochila(Cuentas.Mochila.VERDE))
                    }
                }
            }
        }
        val gastoMes = maxOf(r.proyGastos, verde + amarilla)
        if (gastoMes > 0) Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple(R.string.sr_colchon, verde * 6, R.string.sr_colchon_d), Triple(R.string.sr_numero, gastoMes * 300, R.string.sr_numero_d)).forEach { (t, v, d) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(cs.surfaceContainer).padding(12.dp)) {
                    Text(stringResource(t), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(p(v), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(d), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        }
        if (r.recibes > 0) FilledTonalButton(onClick = {
            vm.ponerTopes(SR.repartir(r.recibes * elegido.verde, verdes.associate { it.c to maxOf(it.proy, it.prom) }) + SR.repartir(r.recibes * elegido.amarilla, amarillas.associate { it.c to maxOf(it.proy, it.prom) }))
            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(repartidos)
        }, modifier = Modifier.padding(top = 10.dp)) { Icon(Icons.Filled.Balance, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.sr_repartir)) }
    }
}
