package com.rutaalacima.app.ui.finanzas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Mochila
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.ui.components.RutaCard

/* La montaña financiera (igual que la web, 63-bolsos.js, y el iPhone, Bolsos.swift):
 * cinco bolsos de la base a la cumbre (Ingresos, Gastos, Ahorro, Inversión y Dar), cada uno con sus bolsillos.
 * Los de gastos llevan tope y los demás meta (fin#topes); se pueden agregar, duplicar, eliminar y recuperar (fin#quitados). */

/** De la cumbre a la base, como se ve la montaña. */
private val ORDEN = listOf(Tipo.GEN, Tipo.INV, Tipo.AHO, Tipo.GAS, Tipo.ING)

@Composable
private fun papel(t: Tipo) = stringResource(when (t) {
    Tipo.ING -> R.string.bo_papel_ing; Tipo.GAS -> R.string.bo_papel_gas; Tipo.AHO -> R.string.bo_papel_aho
    Tipo.INV -> R.string.bo_papel_inv; Tipo.GEN -> R.string.bo_papel_gen })

@Composable
fun MontanaFinancieraCard(s: Cuentas.Suma, libro: Libro, plata: (Double) -> String, vm: CuentasViewModel, meses: Int = 1, anual: Boolean = false) {
    var info by rememberSaveable { mutableStateOf(false) }
    var abierto by rememberSaveable { mutableStateOf("gas") }
    RutaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.bo_titulo), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { info = !info }) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.bo_porque), style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(if (anual) stringResource(R.string.bo_intro_anio, meses) else stringResource(R.string.bo_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AnimatedVisibility(info) {
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.bo_expl), style = MaterialTheme.typography.bodyMedium)
                listOf(R.string.bo_paso_ing, R.string.bo_paso_gas, R.string.bo_paso_aho, R.string.bo_paso_inv, R.string.bo_paso_gen).forEachIndexed { i, id ->
                    Row { Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(22.dp))
                        Text(stringResource(id), style = MaterialTheme.typography.bodyMedium) }
                }
                Text(stringResource(R.string.bo_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Más angostos hacia arriba, como la montaña; el bolso abierto ocupa todo el ancho
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ORDEN.forEachIndexed { i, t ->
                val esAbierto = abierto == t.codigo
                val margen by animateFloatAsState(if (esAbierto) 0f else (4 - i).coerceAtLeast(0) * 6f, label = "margen")
                Bolso(t, esAbierto, s, libro, plata, vm, Modifier.padding(horizontal = margen.dp), meses, anual) { abierto = if (esAbierto) "" else t.codigo }
            }
        }
    }
}

@Composable
private fun Bolso(t: Tipo, abierto: Boolean, s: Cuentas.Suma, libro: Libro, plata: (Double) -> String, vm: CuentasViewModel, modifier: Modifier, meses: Int, anual: Boolean, alTocar: () -> Unit) {
    val ctxB = LocalContext.current
    val cats = Cuentas.categorias(t, libro.propias)
    val total = when (t) { Tipo.ING -> s.ing; Tipo.GAS -> s.gas; Tipo.AHO -> s.aho; Tipo.INV -> s.inv; Tipo.GEN -> s.gen }
    fun topeDe(c: String) = meses * (libro.topes["${t.codigo}:$c"] ?: if (t == Tipo.AHO && c == "reserva" && libro.cuotaReserva > 0) libro.cuotaReserva else 0.0)
    val suma = cats.sumOf { topeDe(it.first) }
    val forma = RoundedCornerShape(14.dp)
    Column(modifier.fillMaxWidth().clip(forma).border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma).background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = alTocar).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(colorTipo(t))); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(nombreTipo(t), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(papel(t), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(plata(total), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (suma > 0) Text(stringResource(if (t == Tipo.GAS) R.string.bo_tope_tot else R.string.bo_meta_tot, plata(suma)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (abierto) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, Modifier.padding(start = 6.dp))
        }
        AnimatedVisibility(abierto) {
            Column(Modifier.padding(horizontal = 14.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                cats.forEachIndexed { i, (c, mo) ->
                    Bolsillo(t, c, mo, s.categorias[t to c] ?: 0.0, topeDe(c), plata, vm, manual = libro.topes["${t.codigo}:$c"] ?: 0.0, anual = anual)
                    if (i < cats.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
                }
                if (t == Tipo.AHO && !anual) GastosDelAnio(libro, plata, vm)
                var nuevo by remember { mutableStateOf(false) }
                if (!anual) Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { nuevo = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.bo_agregar)) }
                    val q = libro.quitados[t.codigo].orEmpty()
                    if (q.isNotEmpty()) TextButton(onClick = { vm.recuperarBolsillos(t); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctxB.getString(R.string.bo_recuperados)) }) {
                        Icon(Icons.Filled.Restore, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.bo_recuperar, q.size)) }
                }
                if (nuevo) NuevaCategoriaDialogo(t, onCerrar = { nuevo = false }) { nuevo = false }
            }
        }
    }
}

@Composable
private fun Bolsillo(t: Tipo, c: String, mo: Mochila?, v: Double, tope: Double, plata: (Double) -> String, vm: CuentasViewModel, manual: Double = tope, anual: Boolean = false) {
    val ctx = LocalContext.current
    val nombre = nombreCategoria(t, c)
    val esGasto = t == Tipo.GAS
    val p = if (tope > 0) v / tope else 0.0
    val color = when {
        tope <= 0 -> MaterialTheme.colorScheme.outlineVariant
        !esGasto -> MaterialTheme.colorScheme.tertiary
        p > 1 -> MaterialTheme.colorScheme.primary
        p >= .8 -> colorMochila(Mochila.AMARILLA)
        else -> colorMochila(Mochila.VERDE)
    }
    var texto by remember(manual) { mutableStateOf(if (manual > 0) Cuentas.numero(manual) else "") }
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (mo != null) { Box(Modifier.size(8.dp).clip(CircleShape).background(colorMochila(mo))); Spacer(Modifier.width(8.dp)) }
            Text(nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(plata(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = if (esGasto && p > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                if (tope > 0) Text(stringResource(R.string.bo_de, plata(tope)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!anual) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            OutlinedTextField(texto, { texto = it.take(16) }, singleLine = true, placeholder = { Text(if (manual <= 0 && tope > 0) Cuentas.numero(tope) else stringResource(if (esGasto) R.string.bo_tope else R.string.bo_meta), Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.End), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).onFocusChanged { f -> if (!f.isFocused) { val n = kotlin.math.abs(Finanzas.monto(texto)); if (n != manual) vm.ponerTope(t, c, n) } })
            IconButton(onClick = { vm.duplicarBolsillo(t, c, nombre) { i -> if (i == 1) ctx.getString(R.string.bo_copia) else ctx.getString(R.string.bo_copia_n, i) }
                ?.let { com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.bo_creado, it)) } }) {
                Icon(Icons.Filled.ContentCopy, stringResource(R.string.bo_duplicar)) }
            if (c != "otro") IconButton(onClick = {
                vm.eliminarBolsillo(t, c)
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.bo_eliminado, nombre), ctx.getString(R.string.cu_deshacer)) { vm.recuperarBolsillos(t, c) }
            }) { Icon(Icons.Filled.DeleteOutline, stringResource(R.string.bo_eliminar)) }
        }
        if (tope > 0) Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(p.coerceIn(0.0, 1.0).toFloat()).fillMaxHeight().background(color))
        }
    }
}

/** «¿Me alcanza?»: el aviso después de anotar un gasto en un bolsillo con tope (null si no tiene tope). */
fun meAlcanza(ctx: android.content.Context, libro: Libro, ym: String, c: String, monto: Double, nombre: String, plata: (Double) -> String): String? {
    val tope = libro.topes["gas:$c"] ?: return null
    val v = (libro.suma(ym).categorias[Tipo.GAS to c] ?: 0.0) + monto
    val queda = tope - v
    return when {
        queda < 0 -> ctx.getString(R.string.bo_alc_pasado, nombre, plata(-queda))
        queda <= tope * .2 -> ctx.getString(R.string.bo_alc_ojo, nombre, plata(queda), plata(tope))
        else -> ctx.getString(R.string.bo_alc_ok, nombre, plata(queda), plata(tope))
    }
}

/** Gastos de una vez al año (SOAT, matrícula, predial…): divididos en 12, dicen cuánto apartar cada mes en la Reserva del año. */
@Composable
private fun GastosDelAnio(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val mesHoy = java.time.LocalDate.now().monthValue
    fun falta(mes: Int) = (mes - mesHoy + 12) % 12
    fun nombreMes(mes: Int) = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault())
    var nombre by rememberSaveable { mutableStateOf("") }
    var valor by rememberSaveable { mutableStateOf("") }
    var mes by rememberSaveable { mutableStateOf(mesHoy) }
    var menuMes by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(12.dp)
    Column(Modifier.padding(top = 4.dp).fillMaxWidth().clip(forma).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.bo_anu_tit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.bo_anu_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        libro.anuales.sortedBy { falta(it.mes) }.forEach { x ->
            val f = falta(x.mes)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(x.n, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(when (f) { 0 -> stringResource(R.string.bo_anu_este_mes); 1 -> stringResource(R.string.bo_anu_falta1, nombreMes(x.mes)); else -> stringResource(R.string.bo_anu_falta, nombreMes(x.mes), f) },
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(plata(x.m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.bo_anu_cuota, plata(x.m / 12)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {
                    vm.quitarAnual(x.id)
                    com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.bo_anu_quitado, x.n), ctx.getString(R.string.cu_deshacer)) { vm.volverAnual(x) }
                }) { Icon(Icons.Filled.DeleteOutline, stringResource(R.string.bo_anu_quitar)) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
        }
        if (libro.anuales.isNotEmpty()) {
            val total = libro.anuales.sumOf { it.m }
            Text(stringResource(R.string.bo_anu_total, plata(total), plata(total / 12)), style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(nombre, { nombre = it.take(40) }, singleLine = true, placeholder = { Text(stringResource(R.string.bo_anu_nombre)) }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(valor, { valor = it.take(16) }, singleLine = true, placeholder = { Text(stringResource(R.string.bo_anu_valor)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            Box {
                androidx.compose.material3.OutlinedButton(onClick = { menuMes = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text(nombreMes(mes), maxLines = 1) }
                androidx.compose.material3.DropdownMenu(menuMes, { menuMes = false }) {
                    (1..12).forEach { m -> androidx.compose.material3.DropdownMenuItem(text = { Text(nombreMes(m)) }, onClick = { mes = m; menuMes = false }) }
                }
            }
        }
        val monto = kotlin.math.abs(Finanzas.monto(valor))
        androidx.compose.material3.Button(enabled = nombre.isNotBlank() && monto > 0, onClick = {
            vm.agregarAnual(nombre, monto, mes)
            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.bo_anu_listo, nombre.trim(), plata(monto / 12)))
            nombre = ""; valor = ""
        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.bo_anu_agregar)) }
    }
}
