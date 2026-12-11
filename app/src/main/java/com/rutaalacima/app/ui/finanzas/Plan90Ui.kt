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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Plan90
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.util.hoy
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/*
 * Plan de recuperación de 90 días (igual que la web, web/js/71-plan90.js, e iPhone): estabilizar, fortalecer y
 * crecer, con objetivo, indicador, fecha e impacto de cada acción. Pasa a Mi ruta solo si la persona lo confirma.
 */

fun Libro.plan90Datos(): Plan90.Datos? = Plan90.leer(respuestas[Plan90.CLAVE])
fun Libro.plan90Armar(): List<Plan90.Accion> = Plan90.armar(fugas(), salud(null), deudas, deudasDatos.metodo, deudasDatos.extra, topes, pctPagate)

private fun fechaLarga(f: LocalDate) = f.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

/** En el balance: cuántas acciones lleva o qué es. */
@Composable
fun Plan90Resumen(libro: Libro, onAbrir: () -> Unit) {
    val d = libro.plan90Datos()
    RutaCard(onClick = onAbrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.p9_titulo), style = MaterialTheme.typography.titleSmall)
                Text(if (d != null) stringResource(R.string.p9_hechas, Plan90.hechas(d), d.acciones.size) else stringResource(R.string.p9_sub),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Título, objetivo e indicador de una acción, en el idioma de la app. */
@Composable
private fun textos(a: Plan90.Accion, plata: (Double) -> String): Triple<String, String, String> {
    val nc = if (a.c.isNotEmpty()) nombreCategoria(Cuentas.Tipo.GAS, a.c) else ""
    val n = a.n.ifEmpty { nc }
    val p = { v: Double -> plata(v) }
    val rec = stringResource(R.string.p9_o_rec, p(a.m))
    return when (a.k) {
        "f_suscripcion" -> Triple(stringResource(R.string.fuga_a_suscripcion, n), rec, stringResource(R.string.p9_i_nombre, n))
        "f_recurrente" -> Triple(stringResource(R.string.fuga_a_recurrente, n), rec, stringResource(R.string.p9_i_nombre, n))
        "f_hormiga" -> Triple(stringResource(R.string.fuga_a_hormiga), rec, stringResource(R.string.p9_i_hormiga, p(a.m)))
        "f_alza" -> Triple(stringResource(R.string.fuga_a_alza, nc), rec, stringResource(R.string.p9_i_alza, nc))
        "f_tope" -> Triple(stringResource(R.string.fuga_a_tope, nc), rec, stringResource(R.string.p9_i_tope, nc, p(a.x)))
        "f_comision" -> Triple(stringResource(R.string.fuga_a_comision), rec, stringResource(R.string.p9_i_comision))
        "f_estilo" -> Triple(stringResource(R.string.fuga_a_estilo), rec, stringResource(R.string.p9_i_estilo))
        "f_interes" -> Triple(stringResource(R.string.fuga_a_interes, a.n), stringResource(R.string.p9_o_int, p(a.m)), stringResource(R.string.p9_i_interes, a.n))
        "dup" -> Triple(stringResource(R.string.p9_t_dup), stringResource(R.string.p9_o_una, p(a.m)), stringResource(R.string.p9_i_dup, a.x.toInt()))
        "topes" -> Triple(stringResource(R.string.p9_t_topes), stringResource(R.string.p9_o_topes), stringResource(R.string.p9_i_topes))
        "fondo1" -> Triple(stringResource(R.string.p9_t_fondo1, p(a.m)), stringResource(R.string.p9_o_fondo1),
            if (a.x > 0) stringResource(R.string.p9_i_fondo1x, p(a.x)) else stringResource(R.string.p9_i_fondo1))
        "reneg" -> Triple(stringResource(R.string.p9_t_reneg), stringResource(R.string.p9_o_reneg), stringResource(R.string.p9_i_reneg))
        "abono" -> Triple(stringResource(R.string.p9_t_abono, p(a.m), a.n),
            if (a.x > 0) stringResource(R.string.p9_o_abono, stringResource(R.string.cu_meses_x, "${a.x.toInt()}")) else stringResource(R.string.p9_o_abono0),
            if (a.y > 0) stringResource(R.string.p9_i_abono, p(a.y)) else stringResource(R.string.p9_i_abono0))
        "pagate" -> Triple(stringResource(R.string.p9_t_pagate, a.x.toInt()), stringResource(R.string.p9_o_pagate, p(a.m)), stringResource(R.string.p9_i_pagate, a.x.toInt()))
        "fondo3" -> Triple(stringResource(R.string.p9_t_fondo3), stringResource(R.string.p9_o_fondo3), stringResource(R.string.p9_i_fondo3, p(a.x)))
        "invertir" -> Triple(stringResource(R.string.p9_t_invertir, p(a.m)), stringResource(R.string.p9_o_invertir), stringResource(R.string.p9_i_invertir))
        "medir" -> Triple(stringResource(R.string.p9_t_medir), if (a.x > 0) stringResource(R.string.p9_o_medir, a.x.toInt()) else stringResource(R.string.p9_o_medir0), stringResource(R.string.p9_i_medir))
        else -> Triple(a.k, "", "")
    }
}

@Composable
fun Plan90Pantalla(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val d = libro.plan90Datos()
    val vista = d?.acciones ?: remember(libro) { libro.plan90Armar() }
    val inicio = d?.inicio ?: hoy().toString()
    val cs = MaterialTheme.colorScheme
    var nuevo by remember { mutableStateOf(false) }
    var ruta by remember { mutableStateOf(false) }
    val titulos = vista.map { textos(it, plata).first }
    val etapas = listOf(Triple(R.string.p9_e1, R.string.p9_e1_d, R.string.p9_mm1), Triple(R.string.p9_e2, R.string.p9_e2_d, R.string.p9_mm2), Triple(R.string.p9_e3, R.string.p9_e3_d, R.string.p9_mm3))
    val imp = Plan90.impacto(vista)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RutaCard {
            if (d == null) {
                Text(if (imp > 0) stringResource(R.string.p9_intro, plata(imp)) else stringResource(R.string.p9_intro0), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.p9_intro_d), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
                Button(onClick = { vm.ponerPlan90(Plan90.Datos(hoy().toString(), vista)) }) { Text(stringResource(R.string.p9_empezar)) }
            } else {
                Text(stringResource(R.string.p9_empezo, fechaLarga(LocalDate.parse(d.inicio))), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.p9_dia, Plan90.dia(d, hoy())), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.p9_hechas, Plan90.hechas(d), d.acciones.size), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(plata(imp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.p9_todo), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                LinearProgressIndicator(progress = { if (d.acciones.isEmpty()) 0f else Plan90.hechas(d).toFloat() / d.acciones.size }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.ruta?.meta == null) Button(onClick = { ruta = true }) { Text(stringResource(R.string.p9_ruta)) }
                    else Text(stringResource(R.string.p9_ruta_ok), style = MaterialTheme.typography.bodySmall, color = cs.primary, modifier = Modifier.align(Alignment.CenterVertically))
                    OutlinedButton(onClick = { nuevo = true }) { Text(stringResource(R.string.p9_nuevo)) }
                }
            }
        }
        etapas.forEachIndexed { i, (nombre, idea, _) ->
            val xs = vista.filter { it.e == i + 1 }
            if (xs.isNotEmpty()) RutaCard {
                Text("${i + 1}. ${stringResource(nombre)}", style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.p9_cuando, 30 * i + 1, 30 * (i + 1), fechaLarga(Plan90.fecha(inicio, i + 1))) + " " + stringResource(idea),
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                xs.forEachIndexed { j, a ->
                    val (t, o, ind) = textos(a, plata); val hecha = d?.h?.get(a.id) == true
                    if (j > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant) else Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        if (d != null) IconButton(onClick = { vm.plan90Hecho(d, a.id, titulos) }, modifier = Modifier.semantics { contentDescription = t }) {
                            Box(Modifier.size(28.dp).clip(CircleShape).background(if (hecha) cs.primary else Color.Transparent).border(2.dp, cs.primary, CircleShape), contentAlignment = Alignment.Center) {
                                if (hecha) Icon(Icons.Filled.Check, null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                            }
                        } else Box(Modifier.padding(top = 6.dp, start = 6.dp, end = 10.dp).size(10.dp).clip(CircleShape).border(2.dp, cs.tertiary, CircleShape))
                        Column(Modifier.weight(1f).padding(start = 4.dp, top = if (d != null) 10.dp else 0.dp)) {
                            Text(t, style = MaterialTheme.typography.titleSmall, textDecoration = if (hecha) TextDecoration.LineThrough else null,
                                color = if (hecha) cs.onSurfaceVariant else cs.onSurface)
                            Text(stringResource(R.string.p9_objetivo, o), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Text(stringResource(R.string.p9_indicador, ind), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (a.m > 0 && a.k != "medir" && a.k != "fondo3") Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp, top = if (d != null) 10.dp else 0.dp)) {
                            Text(plata(a.m), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
                            Text(stringResource(if (a.k == "dup") R.string.fuga_una_vez else R.string.fuga_al_mes), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    if (nuevo) AlertDialog(onDismissRequest = { nuevo = false }, text = { Text(stringResource(R.string.p9_nuevo_conf)) },
        confirmButton = { TextButton(onClick = { vm.ponerPlan90(Plan90.Datos(hoy().toString(), libro.plan90Armar(), ruta = d?.ruta)); nuevo = false }) { Text(stringResource(R.string.p9_nuevo)) } },
        dismissButton = { TextButton(onClick = { nuevo = false }) { Text(stringResource(R.string.cancelar)) } })
    if (ruta && d != null) {
        val titulo = stringResource(R.string.p9_meta); val ind = stringResource(R.string.p9_meta_ind, plata(imp))
        val meses = etapas.map { stringResource(it.third) }
        AlertDialog(onDismissRequest = { ruta = false }, title = { Text(stringResource(R.string.p9_ruta)) },
            text = { Text(stringResource(R.string.p9_ruta_conf, titulo, d.acciones.size)) },
            confirmButton = { TextButton(onClick = { vm.plan90Ruta(d, titulo, ind, titulos, meses); ruta = false }) { Text(stringResource(R.string.p9_ruta)) } },
            dismissButton = { TextButton(onClick = { ruta = false }) { Text(stringResource(R.string.cancelar)) } })
    }
}
