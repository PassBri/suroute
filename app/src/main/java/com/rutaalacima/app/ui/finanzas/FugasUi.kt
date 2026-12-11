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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Fugas
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.util.hoy
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/*
 * Detector de fugas (igual que la web, web/js/69-fugas.js, y el iPhone): dónde se escapa el dinero con lo que
 * la persona ya anotó, cuánto pesa al mes y al año, y un plan de 30 días con las tres fugas que más pesan.
 */

fun Libro.fugas(): Fugas.Resultado = Fugas.de(dias, propias, topes, deudas, hoy(), Fugas.leerMarcas(respuestas["fin#fugasmarca"]))

/** En el balance: cuánto podría recuperar. Lleva a la pantalla completa. */
@Composable
fun FugasResumen(libro: Libro, plata: (Double) -> String, onAbrir: () -> Unit) {
    val r = remember(libro) { libro.fugas() }
    RutaCard(onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.fuga_titulo), style = MaterialTheme.typography.titleSmall)
                Text(if (r.mensual > 0) stringResource(R.string.fuga_recuperar, plata(Math.round(r.mensual).toDouble())) else stringResource(R.string.fuga_sub),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun icono(t: Fugas.Tipo): ImageVector = when (t) {
    Fugas.Tipo.SUSCRIPCION, Fugas.Tipo.RECURRENTE -> Icons.Filled.Repeat
    Fugas.Tipo.HORMIGA -> Icons.Filled.Savings
    Fugas.Tipo.DUPLICADO -> Icons.Filled.ContentCopy
    Fugas.Tipo.ALZA -> Icons.Filled.TrendingUp
    Fugas.Tipo.TOPE -> Icons.Filled.Speed
    Fugas.Tipo.COMISION -> Icons.Filled.Receipt
    Fugas.Tipo.INTERES -> Icons.Filled.CreditCard
    Fugas.Tipo.ESTILO -> Icons.Filled.TrendingUp
}

@Composable
private fun etiqueta(t: Fugas.Tipo): String = stringResource(when (t) {
    Fugas.Tipo.SUSCRIPCION -> R.string.fuga_k_suscripcion; Fugas.Tipo.RECURRENTE -> R.string.fuga_k_recurrente; Fugas.Tipo.HORMIGA -> R.string.fuga_k_hormiga
    Fugas.Tipo.DUPLICADO -> R.string.fuga_k_duplicado; Fugas.Tipo.ALZA -> R.string.fuga_k_alza; Fugas.Tipo.TOPE -> R.string.fuga_k_tope
    Fugas.Tipo.COMISION -> R.string.fuga_k_comision; Fugas.Tipo.INTERES -> R.string.fuga_k_interes; Fugas.Tipo.ESTILO -> R.string.fuga_k_estilo })

/** El nombre de lo que se repite: el concepto anotado o, si no hay, el bolsillo. */
@Composable
private fun nombre(h: Fugas.Hallazgo): String = h.nombre.ifBlank { nombreCategoria(Cuentas.Tipo.GAS, h.cat) }

@Composable
private fun titulo(h: Fugas.Hallazgo): String = when (h.tipo) {
    Fugas.Tipo.COMISION -> stringResource(R.string.fuga_t_comision)
    Fugas.Tipo.HORMIGA -> stringResource(R.string.fuga_t_hormiga)
    Fugas.Tipo.SUSCRIPCION, Fugas.Tipo.RECURRENTE -> nombre(h)
    Fugas.Tipo.DUPLICADO -> stringResource(R.string.fuga_t_duplicado, nombre(h))
    Fugas.Tipo.TOPE -> stringResource(R.string.fuga_t_tope, nombreCategoria(Cuentas.Tipo.GAS, h.cat))
    Fugas.Tipo.ALZA -> stringResource(R.string.fuga_t_alza, nombreCategoria(Cuentas.Tipo.GAS, h.cat))
    Fugas.Tipo.INTERES -> stringResource(R.string.fuga_t_interes, h.nombre)
    Fugas.Tipo.ESTILO -> stringResource(R.string.fuga_t_estilo)
}

@Composable
private fun detalle(h: Fugas.Hallazgo, plata: (Double) -> String): String = when (h.tipo) {
    Fugas.Tipo.COMISION -> stringResource(R.string.fuga_d_comision)
    Fugas.Tipo.HORMIGA -> stringResource(R.string.fuga_d_hormiga, h.veces, plata(Math.round(h.ref).toDouble()))
    Fugas.Tipo.SUSCRIPCION -> stringResource(R.string.fuga_d_suscripcion, h.veces)
    Fugas.Tipo.RECURRENTE -> stringResource(R.string.fuga_d_recurrente, h.veces)
    Fugas.Tipo.DUPLICADO -> stringResource(R.string.fuga_d_duplicado,
        runCatching { LocalDate.parse(h.fecha).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }.getOrDefault(h.fecha.orEmpty()), h.veces, plata(h.ref))
    Fugas.Tipo.TOPE -> stringResource(R.string.fuga_d_tope, plata(h.ref), plata(Math.round(h.ahora).toDouble()))
    Fugas.Tipo.ALZA -> stringResource(R.string.fuga_d_alza, plata(Math.round(h.ahora).toDouble()), plata(Math.round(h.ref).toDouble()))
    Fugas.Tipo.INTERES -> stringResource(R.string.fuga_d_interes, Cuentas.numero(h.tasa), plata(Math.round(h.mensual).toDouble()))
    Fugas.Tipo.ESTILO -> stringResource(R.string.fuga_d_estilo, plata(Math.round(h.ahora).toDouble()), h.veces)
}

@Composable
private fun accion(h: Fugas.Hallazgo): String = when (h.tipo) {
    Fugas.Tipo.SUSCRIPCION -> stringResource(R.string.fuga_a_suscripcion, nombre(h))
    Fugas.Tipo.RECURRENTE -> stringResource(R.string.fuga_a_recurrente, nombre(h))
    Fugas.Tipo.HORMIGA -> stringResource(R.string.fuga_a_hormiga)
    Fugas.Tipo.ALZA -> stringResource(R.string.fuga_a_alza, nombreCategoria(Cuentas.Tipo.GAS, h.cat))
    Fugas.Tipo.TOPE -> stringResource(R.string.fuga_a_tope, nombreCategoria(Cuentas.Tipo.GAS, h.cat))
    Fugas.Tipo.COMISION -> stringResource(R.string.fuga_a_comision)
    Fugas.Tipo.INTERES -> stringResource(R.string.fuga_a_interes, h.nombre)
    Fugas.Tipo.DUPLICADO -> stringResource(R.string.fuga_t_duplicado, nombre(h))
    Fugas.Tipo.ESTILO -> stringResource(R.string.fuga_a_estilo)
}

/** La pantalla completa: el total, lo que encontró y el plan de 30 días. */
@Composable
fun FugasPantalla(libro: Libro, plata: (Double) -> String, onMarcar: (String, Boolean) -> Unit = { _, _ -> }, onTopes: (() -> Unit)? = null) {
    val r = remember(libro) { libro.fugas() }
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (r.meses == 0 || r.hallazgos.isEmpty()) {
            RutaCard { Text(if (r.meses == 0) stringResource(R.string.fuga_vacio) else stringResource(R.string.fuga_nada, r.meses), style = MaterialTheme.typography.bodyMedium) }
            return@Column
        }
        val fugas = r.hallazgos.filter { !it.aparte }; val aparte = r.hallazgos.filter { it.aparte }
        RutaCard {
            if (r.mensual > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(r.mensual to R.string.fuga_al_mes, r.anual to R.string.fuga_al_anio).forEach { (v, et) ->
                    Column(Modifier.weight(1f)) {
                        Text(plata(Math.round(v).toDouble()), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = cs.primary)
                        Text(stringResource(et), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            } else Text(stringResource(R.string.fuga_sin), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.fuga_nota, r.meses), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        if (fugas.isNotEmpty()) ListaFugas(stringResource(R.string.fuga_encontre), stringResource(R.string.fuga_encontre_ayuda), fugas, plata, onMarcar)
        if (aparte.isNotEmpty()) ListaFugas(stringResource(R.string.fuga_aparte), stringResource(R.string.fuga_aparte_ayuda), aparte, plata, onMarcar,
            if (onTopes != null && aparte.any { it.tipo == Fugas.Tipo.TOPE }) onTopes else null)
        val top = Fugas.plan30(r.hallazgos)
        if (top.isNotEmpty()) RutaCard {
            Text(stringResource(R.string.fuga_plan), style = MaterialTheme.typography.titleMedium)
            (top.map { it as Fugas.Hallazgo? } + null).forEachIndexed { i, h ->
                Spacer(Modifier.height(10.dp))
                Row {
                    Text(stringResource(R.string.fuga_semana, i + 1), style = MaterialTheme.typography.labelLarge, color = cs.primary, modifier = Modifier.width(84.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (h != null) accion(h) else stringResource(R.string.fuga_medir), style = MaterialTheme.typography.bodyMedium)
                        if (h != null) Text(stringResource(R.string.fuga_recuperas, plata(Math.round(h.mensual).toDouble())), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Una lista de hallazgos con su cifra al mes y al año (las fugas, o lo que va aparte). */
@Composable
private fun ListaFugas(tituloLista: String, ayuda: String?, lista: List<Fugas.Hallazgo>, plata: (Double) -> String, onMarcar: (String, Boolean) -> Unit, onTopes: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
        RutaCard {
            Text(tituloLista, style = MaterialTheme.typography.titleMedium)
            if (ayuda != null) Text(ayuda, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            lista.forEachIndexed { i, h ->
                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = cs.outlineVariant) else Spacer(Modifier.height(10.dp))
                Row {
                    // La lista de chequeo: la persona decide qué es fuga (manda sobre la regla)
                    val es = stringResource(R.string.fuga_es)
                    androidx.compose.material3.Checkbox(checked = h.esFuga, onCheckedChange = { onMarcar(h.clave, it) },
                        modifier = Modifier.semantics { contentDescription = es })
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(titulo(h), style = MaterialTheme.typography.titleSmall)
                        Text(detalle(h, plata), style = MaterialTheme.typography.bodySmall)
                        if (!h.aparte) Text(listOf(etiqueta(h.tipo),
                            stringResource(when (h.prioridad) { "alta" -> R.string.fuga_p_alta; "media" -> R.string.fuga_p_media; else -> R.string.fuga_p_baja }),
                            stringResource(when (h.confianza) { "alta" -> R.string.fuga_c_alta; "media" -> R.string.fuga_c_media; else -> R.string.fuga_c_baja })).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(plata(Math.round(h.mensual).toDouble()), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
                        Text(if (h.unaVez) stringResource(R.string.fuga_una_vez) else stringResource(R.string.fuga_x_anio, plata(Math.round(h.anual).toDouble())),
                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, textAlign = TextAlign.End)
                    }
                }
            }
            if (onTopes != null) androidx.compose.material3.OutlinedButton(onClick = onTopes, modifier = Modifier.padding(top = 10.dp)) { Text(stringResource(R.string.tpl_programar)) }
        }
}
