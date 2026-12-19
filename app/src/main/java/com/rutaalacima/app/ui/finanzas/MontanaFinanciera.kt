package com.rutaalacima.app.ui.finanzas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.IconToggleButton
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
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Edit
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
        PagatePrimero(s, libro, plata, vm, anual)
        if (!anual) BaseCero(s, libro, plata)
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
                    Bolsillo(t, c, mo, s.categorias[t to c] ?: 0.0, topeDe(c), plata, vm, manual = libro.topes["${t.codigo}:$c"] ?: 0.0, anual = anual, libro = libro)
                    if (i < cats.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
                }
                if (t == Tipo.AHO && !anual) GastosDelAnio(libro, plata, vm)
                var nuevo by remember { mutableStateOf(false) }
                if (!anual) FlowRow(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Ajustar mis gastos: los topes sugeridos del informe, para aplicarlos de un toque
                    var ajustar by remember { mutableStateOf(false) }
                    if (t == Tipo.GAS) FilledTonalButton(onClick = { ajustar = true }) { Icon(Icons.Filled.Tune, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.aj_btn)) }
                    if (ajustar) AjustarGastosDialogo(libro, plata, vm) { ajustar = false }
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
private fun Bolsillo(t: Tipo, c: String, mo: Mochila?, v: Double, tope: Double, plata: (Double) -> String, vm: CuentasViewModel, manual: Double = tope, anual: Boolean = false, libro: Libro) {
    var estilo by remember { mutableStateOf(false) }
    if (estilo) EstiloDialogo(libro, t, c, vm) { estilo = false }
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
            ChipBolsillo(libro, t, c, 36, onClick = if (anual) null else ({ estilo = true }))
            Spacer(Modifier.width(10.dp))
            Text(nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (mo != null) { Spacer(Modifier.width(6.dp)); Box(Modifier.size(6.dp).clip(CircleShape).background(colorMochila(mo))) }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(plata(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = if (esGasto && p > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                if (tope > 0) Text(stringResource(R.string.bo_de, plata(tope)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!anual) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            OutlinedTextField(texto, { texto = it.take(16) }, singleLine = true, placeholder = { Text(if (manual <= 0 && tope > 0) Cuentas.numero(tope) else stringResource(if (esGasto) R.string.bo_tope else R.string.bo_meta), Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.End), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).onFocusChanged { f -> if (!f.isFocused) { val n = kotlin.math.abs(Finanzas.monto(texto)); if (n != manual) vm.ponerTope(t, c, n) } })
            // «Fijo cada mes»: en el plan del informe este bolsillo no se recorta (por defecto, las deudas)
            if (esGasto) { val fijo = "gas:$c" in libro.fijosBol
                IconToggleButton(fijo, { vm.alternarFijo("gas:$c", it) }) {
                    Icon(Icons.Filled.PushPin, stringResource(R.string.bo_fijo) + (if (fijo) " · " + stringResource(R.string.bo_fijo_d) else ""),
                        tint = if (fijo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .5f)) } }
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

/**
 * Reserva del año: lo que ya sabes que viene (igual que anualesHtml en la web y ReservaVista en iPhone). SOAT, predial,
 * matrícula, imprevistos…, por categoría, con lo que lleva apartado y la cuota de este mes para tenerlo completo cuando llegue.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GastosDelAnio(libro: Libro, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val R_ = com.rutaalacima.app.domain.model.Reserva
    fun txt(nombre: String) = ctx.resources.getIdentifier(nombre, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } ?: nombre
    fun nombreMes(mes: Int) = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault())
    fun entero(v: Double) = plata(kotlin.math.ceil(v))
    var abierta by rememberSaveable { mutableStateOf("") }
    var mover by remember { mutableStateOf<Pair<Cuentas.Anual, Boolean>?>(null) }
    var editando by remember { mutableStateOf<Cuentas.Anual?>(null) }
    editando?.let { x -> EditarReservaDialogo(x, plata, vm) { editando = null } }
    val forma = RoundedCornerShape(12.dp)
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 4.dp).fillMaxWidth().clip(forma).background(cs.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.pv_tit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.pv_intro), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        libro.anuales.sortedBy { R_.falta(it) ?: 99 }.forEach { x ->
            val c = R_.cat(x.ca); val f = R_.falta(x); val mens = R_.mensual(x); val listo = x.ah >= x.m; val ya = R_.esteMes(x)
            androidx.compose.material3.OutlinedCard(Modifier.fillMaxWidth(), shape = forma) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                            Icon(EstiloBol.ICONOS[c.icono] ?: Icons.Filled.Add, null, Modifier.size(20.dp), tint = cs.onSecondaryContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(x.n, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            val cuando = when { f == null -> stringResource(R.string.pv_sin_fecha); f == 0 -> stringResource(R.string.pv_este_mes)
                                f == 1 -> stringResource(R.string.pv_falta1, nombreMes(R_.mesPago(x)!!)); else -> stringResource(R.string.pv_falta, nombreMes(R_.mesPago(x)!!), f) }
                            Text(txt("pv_cat_${c.k}") + " · " + cuando, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        }
                        IconButton(onClick = { editando = x }) { Icon(Icons.Filled.Edit, stringResource(R.string.pv_editar_t, x.n)) }
                        IconButton(onClick = {
                            vm.quitarAnual(x.id)
                            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.bo_anu_quitado, x.n), ctx.getString(R.string.cu_deshacer)) { vm.volverAnual(x) }
                        }) { Icon(Icons.Filled.DeleteOutline, stringResource(R.string.bo_anu_quitar)) }
                    }
                    androidx.compose.material3.LinearProgressIndicator(progress = { (x.ah / x.m).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
                        color = if (listo) androidx.compose.ui.graphics.Color(0xFF4C7A5A) else cs.primary, trackColor = cs.surfaceVariant, drawStopIndicator = {})
                    Text(buildString {
                        append(stringResource(R.string.pv_lleva, plata(x.ah), plata(x.m)))
                        if (listo) append(" " + stringResource(R.string.pv_completo)) else if (mens > 0) append(" " + stringResource(R.string.pv_aparta, entero(mens)))
                        if (!listo && ya > 0) append(" " + stringResource(R.string.pv_ya_mes, plata(ya)))
                    }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                        androidx.compose.material3.OutlinedButton(onClick = { mover = x to true }) { Text(stringResource(R.string.pv_pague)) }
                        androidx.compose.material3.Button(onClick = { mover = x to false }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.pv_apartar)) }
                    }
                }
            }
        }
        if (libro.anuales.isNotEmpty()) {
            val ya = libro.anuales.sumOf { R_.esteMes(it) }
            Text(stringResource(R.string.pv_total, entero(libro.cuotaReserva)) + (if (ya > 0) " " + stringResource(R.string.pv_total_ya, plata(ya)) else ""), style = MaterialTheme.typography.bodyMedium)
        }
        Text(stringResource(R.string.pv_por_cat), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            R_.CATS.forEach { c ->
                androidx.compose.material3.FilterChip(abierta == c.k, { abierta = if (abierta == c.k) "" else c.k }, { Text(txt("pv_cat_${c.k}")) },
                    leadingIcon = { Icon(EstiloBol.ICONOS[c.icono] ?: Icons.Filled.Add, null, Modifier.size(18.dp)) })
            }
        }
        if (abierta.isNotEmpty()) FormReserva(R_.cat(abierta), ::txt, ::nombreMes, plata, onCancelar = { abierta = "" }) { n, m, cada, mes, ah, ap ->
            val x = vm.agregarAnual(n, m, mes, abierta, cada, ah, ap); val mens = R_.mensual(x)
            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(if (mens > 0) ctx.getString(R.string.pv_nuevo, x.n, entero(mens)) else ctx.getString(R.string.pv_ok_listo, x.n))
            abierta = ""
        }
    }
    mover?.let { (x, pagar) -> DialogoReserva(x, pagar, plata, onCerrar = { mover = null }) { monto ->
        vm.moverReserva(x, monto, pagar, if (pagar) ctx.getString(R.string.pv_mov_pg, x.n) else ctx.getString(R.string.pv_mov_ap, x.n))
        com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(when { pagar -> ctx.getString(R.string.pv_ok_pg, x.n); x.ah + monto >= x.m -> ctx.getString(R.string.pv_ok_listo, x.n)
            else -> ctx.getString(R.string.pv_ok_ap, plata(monto), x.n) })
        mover = null
    } }
}

/** Editar un gasto de la Reserva del año: valor, cada cuánto, mes del próximo pago, lo apartado y el aporte fijo, con la cuota en vivo. */
@Composable
internal fun EditarReservaDialogo(x: Cuentas.Anual, plata: (Double) -> String, vm: CuentasViewModel, listo: () -> Unit) {
    val ctx = LocalContext.current
    val R_ = com.rutaalacima.app.domain.model.Reserva
    fun txt(nombre: String) = ctx.resources.getIdentifier(nombre, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } ?: nombre
    fun nombreMes(mes: Int) = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault())
    androidx.compose.material3.AlertDialog(onDismissRequest = listo, confirmButton = {}, title = { Text(stringResource(R.string.pv_editar_t, x.n)) },
        text = { Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            FormReserva(R_.cat(x.ca), ::txt, ::nombreMes, plata, onCancelar = listo, x0 = x) { n, m, cada, mes, ah, ap ->
                val y = x.copy(n = n.trim().take(40), m = Math.round(m * 100) / 100.0, cada = cada, mes = mes, ah = ah, ap = ap,
                    mm = if (ah == x.ah) x.mm else "", mv = if (ah == x.ah) x.mv else 0.0)
                vm.editarAnual(y)
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.pv_guardado, y.n, plata(kotlin.math.ceil(R_.mensual(y)))))
                listo()
            }
        } })
}

/** Prever en la Reserva del año un gasto común elegido en el selector de Bolsillo al anotar el día ("categoría|n"; n = -1 es «Otro»). */
@Composable
internal fun ReservaNuevaDialogo(kn: String, plata: (Double) -> String, vm: CuentasViewModel, listo: (String?) -> Unit) {
    val ctx = LocalContext.current
    val R_ = com.rutaalacima.app.domain.model.Reserva
    fun txt(nombre: String) = ctx.resources.getIdentifier(nombre, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } ?: nombre
    fun nombreMes(mes: Int) = java.time.Month.of(mes).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault())
    val k = kn.substringBefore('|'); val i = kn.substringAfter('|').toIntOrNull() ?: 0; val c = R_.cat(k)
    val n = if (i >= 0) txt("pv_c_${c.k}_$i") else ""
    androidx.compose.material3.AlertDialog(onDismissRequest = { listo(null) }, confirmButton = {}, title = { Text(n.ifEmpty { txt("pv_cat_${c.k}") }) },
        text = { Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            FormReserva(c, ::txt, ::nombreMes, plata, onCancelar = { listo(null) }, nombre0 = n, cada0 = c.cadas.getOrNull(i)) { nn, m, cada, mes, ah, ap ->
                val x = vm.agregarAnual(nn, m, mes, k, cada, ah, ap)
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.pv_nuevo, x.n, plata(kotlin.math.ceil(R_.mensual(x)))))
                listo(x.id)
            }
        } })
}

/** El formulario de un gasto previsto: los conceptos comunes de la categoría a un toque, cuánto, cada cuánto, el mes y lo que ya hay. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FormReserva(c: com.rutaalacima.app.domain.model.Reserva.Cat, txt: (String) -> String, nombreMes: (Int) -> String, plata: (Double) -> String,
                        onCancelar: () -> Unit, nombre0: String = "", cada0: Int? = null, x0: Cuentas.Anual? = null,
                        onListo: (String, Double, Int, Int, Double, Double) -> Unit) {
    val mesHoy = java.time.LocalDate.now().monthValue
    fun num(v: Double) = if (v <= 0) "" else if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    var nombre by rememberSaveable(c.k, nombre0, x0?.id) { mutableStateOf(x0?.n ?: nombre0) }
    var valor by rememberSaveable(c.k, x0?.id) { mutableStateOf(x0?.let { num(it.m) } ?: "") }
    var cada by rememberSaveable(c.k, nombre0, x0?.id) { mutableStateOf(x0?.cada ?: cada0 ?: c.cadas.first()) }
    var mes by rememberSaveable(c.k, x0?.id) { mutableStateOf(x0?.mes ?: mesHoy) }
    var llevo by rememberSaveable(c.k, x0?.id) { mutableStateOf(x0?.let { num(it.ah) } ?: "") }
    var ap by rememberSaveable(c.k, x0?.id) { mutableStateOf(x0?.let { num(it.ap) } ?: "") }
    var menuMes by remember { mutableStateOf(false) }
    var menuCada by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (nombre0.isEmpty() && x0 == null) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            c.cadas.forEachIndexed { i, k -> val n = txt("pv_c_${c.k}_$i")
                androidx.compose.material3.AssistChip({ nombre = n; cada = k }, { Text(n) }) }
        }
        OutlinedTextField(nombre, { nombre = it.take(40) }, singleLine = true, label = { Text(stringResource(R.string.pv_que)) },
            placeholder = { Text(stringResource(R.string.pv_ej)) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(valor, { valor = it.take(16) }, singleLine = true, label = { Text(stringResource(if (c.k == "imprevistos") R.string.pv_valor_meta else R.string.pv_valor)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                androidx.compose.material3.OutlinedButton(onClick = { menuCada = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(txt("pv_cada_$cada"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                androidx.compose.material3.DropdownMenu(menuCada, { menuCada = false }) {
                    com.rutaalacima.app.domain.model.Reserva.CADAS.forEach { k -> androidx.compose.material3.DropdownMenuItem(text = { Text(txt("pv_cada_$k")) }, onClick = { cada = k; menuCada = false }) }
                }
            }
            if (cada != 0) Box(Modifier.weight(1f)) {
                androidx.compose.material3.OutlinedButton(onClick = { menuMes = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(nombreMes(mes), maxLines = 1) }
                androidx.compose.material3.DropdownMenu(menuMes, { menuMes = false }) {
                    (1..12).forEach { m -> androidx.compose.material3.DropdownMenuItem(text = { Text(nombreMes(m)) }, onClick = { mes = m; menuMes = false }) }
                }
            }
        }
        if (cada != 0) Text(stringResource(R.string.pv_mes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(llevo, { llevo = it.take(16) }, singleLine = true, label = { Text(stringResource(R.string.pv_llevo)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(ap, { ap = it.take(16) }, singleLine = true, label = { Text(stringResource(R.string.pv_ap), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text(stringResource(R.string.pv_ap_ph)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        val monto = kotlin.math.abs(Finanzas.monto(valor))
        // Cuánto toca apartar, en vivo: así se entiende que si el pago es este mes toca todo y que cambiando el mes queda repartido
        if (monto > 0) {
            val R_ = com.rutaalacima.app.domain.model.Reserva
            val ahN = kotlin.math.abs(Finanzas.monto(llevo))
            val borrador = Cuentas.Anual(x0?.id ?: "_", nombre, monto, mes, c.k, cada, ahN, kotlin.math.abs(Finanzas.monto(ap)), x0?.pg ?: "",
                if (x0 != null && x0.ah == ahN) x0.mm else "", if (x0 != null && x0.ah == ahN) x0.mv else 0.0)
            val f = R_.falta(borrador); val mens = plata(kotlin.math.ceil(R_.mensual(borrador)))
            Text(when { ahN >= monto -> stringResource(R.string.pv_v_ok); f == null -> stringResource(R.string.pv_v_sin, mens, plata(monto))
                    f == 0 -> stringResource(R.string.pv_v_mes, plata(maxOf(0.0, monto - ahN)))
                    else -> stringResource(R.string.pv_v_rep, mens, f + 1, nombreMes(R_.mesPago(borrador) ?: mes)) },
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer).padding(10.dp), color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.pv_cancelar)) }
            androidx.compose.material3.Button(enabled = nombre.isNotBlank() && monto > 0, onClick = {
                onListo(nombre, monto, cada, mes, kotlin.math.abs(Finanzas.monto(llevo)), kotlin.math.abs(Finanzas.monto(ap)))
            }) { if (x0 == null) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                Text(stringResource(if (x0 == null) R.string.pv_agregar else R.string.pv_guardar)) }
        }
    }
}

/** Apartar para un gasto de la reserva o anotar que ya se pagó. */
@Composable
private fun DialogoReserva(x: Cuentas.Anual, pagar: Boolean, plata: (Double) -> String, onCerrar: () -> Unit, onListo: (Double) -> Unit) {
    val R_ = com.rutaalacima.app.domain.model.Reserva
    val sug = if (pagar) x.m else kotlin.math.ceil(maxOf(0.0, R_.mensual(x) - R_.esteMes(x)))
    var valor by rememberSaveable { mutableStateOf(if (sug > 0) (if (sug % 1.0 == 0.0) sug.toLong().toString() else sug.toString()) else "") }
    val monto = kotlin.math.abs(Finanzas.monto(valor))
    androidx.compose.material3.AlertDialog(onDismissRequest = onCerrar,
        title = { Text(if (pagar) stringResource(R.string.pv_dlg_pague, x.n) else stringResource(R.string.pv_dlg_apartar, x.n)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.pv_lleva, plata(x.ah), plata(x.m)), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(valor, { valor = it.take(16) }, singleLine = true, label = { Text(stringResource(if (pagar) R.string.pv_cuanto_pg else R.string.pv_cuanto_ap)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            Text(stringResource(if (pagar) R.string.pv_nota_pg else R.string.pv_nota_ap), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } },
        confirmButton = { androidx.compose.material3.Button(enabled = monto > 0, onClick = { onListo(monto) }) { Text(stringResource(if (pagar) R.string.pv_pague else R.string.pv_apartar)) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.pv_cancelar)) } })
}

/** La montaña en el PDF del análisis (igual que window.montanaInforme en la web): el dibujo de la montaña con lo de cada bolso
 *  y cada bolsillo frente a su tope o su meta por los meses del informe, más los gastos del año. */
fun montanaInformeHtml(ctx: android.content.Context, libro: Libro, meses: List<String>, plata: (Double) -> String): String {
    fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    fun nom(t: Tipo, c: String) = if (c.startsWith("u_")) libro.propias[t.codigo]?.firstOrNull { it.c == c }?.n ?: c
        else ctx.resources.getIdentifier("cu_cat_${t.codigo}_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }
    fun nombreTipoTxt(t: Tipo) = ctx.getString(when (t) { Tipo.ING -> R.string.cu_ing; Tipo.GAS -> R.string.cu_gas; Tipo.AHO -> R.string.cu_aho; Tipo.INV -> R.string.cu_inv; Tipo.GEN -> R.string.cu_gen })
    fun papelTxt(t: Tipo) = ctx.getString(when (t) { Tipo.ING -> R.string.bo_papel_ing; Tipo.GAS -> R.string.bo_papel_gas; Tipo.AHO -> R.string.bo_papel_aho; Tipo.INV -> R.string.bo_papel_inv; Tipo.GEN -> R.string.bo_papel_gen })
    val n = meses.size.coerceAtLeast(1)
    val s = Cuentas.sumar(libro.dias.filterKeys { f -> meses.any { f.startsWith(it) } && f <= java.time.LocalDate.now().toString() }.values.flatten(), libro.propias)
    fun total(t: Tipo) = when (t) { Tipo.ING -> s.ing; Tipo.GAS -> s.gas; Tipo.AHO -> s.aho; Tipo.INV -> s.inv; Tipo.GEN -> s.gen }
    fun topeDe(t: Tipo, c: String) = n * (libro.topes["${t.codigo}:$c"] ?: if (t == Tipo.AHO && c == "reserva") libro.cuotaReserva else 0.0)
    val col = mapOf(Tipo.ING to "#2E5E47", Tipo.GAS to "#7E3B2B", Tipo.AHO to "#3E6680", Tipo.INV to "#6B587F", Tipo.GEN to "#B07A4A")
    fun f(v: Double) = "%.1f".format(java.util.Locale.US, v)
    // La montaña: plantilla compartida con el iPhone (assets/informe/montana.svg), la misma que dibuja la web
    var svg = runCatching { ctx.assets.open("informe/montana.svg").bufferedReader().use { it.readText() } }.getOrDefault("").substringAfter("-->").trim()
    svg = svg.replace("{{aria}}", esc(ctx.getString(R.string.bo_pdf_aria)))
    listOf(Tipo.GEN, Tipo.INV, Tipo.AHO, Tipo.GAS, Tipo.ING).forEach { t -> val k = t.codigo
        svg = svg.replace("{{c_$k}}", col[t]!!).replace("{{n_$k}}", esc(nombreTipoTxt(t))).replace("{{v_$k}}", esc(plata(total(t))))
            .replace("{{p_$k}}", esc(if (t == Tipo.ING) ctx.getString(R.string.bo_pdf_base) else if (s.ing > 0) ctx.getString(R.string.bo_pdf_pct, numPctCorto(total(t) / s.ing)) else "")) }
    // Una sola tabla, en el orden de la montaña (de la base a la cumbre): cada bolso con su total y debajo sus bolsillos
    fun deIng(v: Double) = if (s.ing > 0) "${Math.round(v / s.ing * 100)} %" else ""
    val bloques = StringBuilder()
    listOf(Tipo.ING, Tipo.GAS, Tipo.AHO, Tipo.INV, Tipo.GEN).forEach { t ->
        val filas = Cuentas.categorias(t, libro.propias, conQuitados = true).map { (c, _) -> Triple(nom(t, c), s.categorias[t to c] ?: 0.0, topeDe(t, c)) }
            .filter { it.second > 0 || it.third > 0 }.sortedByDescending { it.second }
        if (filas.isEmpty()) return@forEach
        val esG = t == Tipo.GAS
        bloques.append("<tbody class=\"mt-grupo\"><tr class=\"mt-g\"><th><i style=\"background:${col[t]}\"></i>${esc(nombreTipoTxt(t))} <small>${esc(papelTxt(t))}</small></th><td class=\"n\">${esc(plata(total(t)))}</td><td class=\"n\">${if (t == Tipo.ING) "" else deIng(total(t))}</td><td></td><td></td></tr>")
        filas.forEach { (nm, v, tope) ->
            val p = if (tope > 0) Math.round(v / tope * 100).toInt() else null
            val mal = esG && p != null && p > 100; val ojo = esG && p != null && p in 80..100
            val color = if (mal) "#B3261E" else if (ojo) "#B7791F" else if (esG) "#4C7A5A" else "#86683A"
            bloques.append("<tr><td>${esc(nm)}</td><td class=\"n\">${esc(plata(v))}</td><td class=\"n suave\">${deIng(v)}</td><td class=\"n suave\">${if (tope > 0) esc(ctx.getString(if (esG) R.string.bo_tope_tot else R.string.bo_meta_tot, plata(tope))) else ""}</td><td class=\"mt-bar\">" +
                (if (p != null) "<span><i style=\"width:${p.coerceAtMost(100)}%;background:$color\"></i></span><em class=\"${if (mal) "mal" else ""}\">$p %</em>" else "") + "</td></tr>")
        }
        bloques.append("</tbody>")
    }
    val tablaBolsos = if (bloques.isEmpty()) "" else "<table class=\"mt-tabla\"><thead><tr><th>${esc(ctx.getString(R.string.bo_pdf_c_bolso))}</th><th class=\"n\">${esc(ctx.getString(R.string.bo_pdf_c_monto))}</th><th class=\"n\">${esc(ctx.getString(R.string.bo_pdf_c_pct))}</th><th class=\"n\">${esc(ctx.getString(R.string.bo_pdf_c_tope))}</th><th>${esc(ctx.getString(R.string.bo_pdf_c_avance))}</th></tr></thead>$bloques</table>"
    val an = libro.anuales
    val anuales = if (an.isEmpty()) "" else "<div class=\"mt-anu\"><h4>${esc(ctx.getString(R.string.pv_tit))}</h4><p>${esc(ctx.getString(R.string.bo_pdf_anu, plata(an.sumOf { it.m }), plata(libro.cuotaReserva)))}</p><table class=\"mt-t\"><tbody>" +
        an.joinToString("") { x -> val pago = com.rutaalacima.app.domain.model.Reserva.mesPago(x)
            val cat = ctx.resources.getIdentifier("pv_cat_" + com.rutaalacima.app.domain.model.Reserva.cat(x.ca).k, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } ?: ""
            val cuando = pago?.let { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault()) } ?: ctx.getString(R.string.pv_sin_fecha)
            "<tr><td>${esc(x.n)}</td><td class=\"suave\">${esc("$cat · $cuando")}</td><td class=\"n\">${esc(ctx.getString(R.string.pv_lleva, plata(x.ah), plata(x.m)))}</td><td class=\"n\">${esc(ctx.getString(R.string.bo_anu_cuota, plata(kotlin.math.ceil(com.rutaalacima.app.domain.model.Reserva.mensual(x)))))}</td></tr>" } +
        "</tbody></table></div>"
    val pp = libro.pctPagate; val ppMeta = s.ing * pp / 100; val ppHecho = s.aho + s.inv
    val pagate = "<div class=\"bol-pagate\"><div class=\"bp-cab\"><span>${esc(ctx.getString(R.string.pp_tit))}</span><span>$pp %</span></div><p>${esc(ctx.getString(R.string.pp_txt))}</p>" +
        (if (ppMeta > 0) "<span class=\"bl-barra\"><i style=\"width:${f((ppHecho / ppMeta).coerceIn(0.0, 1.0) * 100)}%\"></i></span><small>${esc(ctx.getString(R.string.pp_dato, plata(Math.round(s.ing).toDouble()), plata(Math.round(ppHecho).toDouble()), "%.1f".format(ppHecho / s.ing * 100)))} " +
            esc(if (ppHecho >= ppMeta) ctx.getString(R.string.pp_meta_ok, pp, plata(Math.round(ppMeta).toDouble())) else ctx.getString(R.string.pp_meta_falta, pp, plata(Math.round(ppMeta).toDouble()), plata(Math.round(ppMeta - ppHecho).toDouble()))) + "</small>" else "") + "</div>"
    return "<p>${esc(ctx.getString(R.string.bo_pdf_intro))}${if (n > 1) " " + esc(ctx.getString(R.string.bo_pdf_meses, n)) else ""}</p>$pagate$svg" +
        (if (tablaBolsos.isEmpty()) "<p class=\"vacio\">${esc(ctx.getString(R.string.bo_pdf_vacio))}</p>" else tablaBolsos) + anuales
}

/** «Págate primero»: el primer bolsillo, antes de gastar (del 5 % al 30 % de lo que entra). */
@Composable
private fun PagatePrimero(s: Cuentas.Suma, libro: Libro, plata: (Double) -> String, vm: CuentasViewModel, anual: Boolean) {
    val ctx = LocalContext.current
    val p = libro.pctPagate; val meta = s.ing * p / 100; val hecho = s.aho + s.inv
    var menu by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().clip(forma).border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = .4f), forma)
        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = .06f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pp_tit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (anual) Text("$p %", style = MaterialTheme.typography.titleSmall)
            else Box {
                androidx.compose.material3.OutlinedButton(onClick = { menu = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("$p %") }
                androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                    listOf(5, 10, 15, 20, 25, 30).forEach { v -> androidx.compose.material3.DropdownMenuItem(text = { Text("$v %") }, onClick = {
                        menu = false; vm.ponerPagate(v); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.pp_elegido, v)) }) }
                }
            }
        }
        Text(stringResource(R.string.pp_txt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (meta > 0) {
            val r = { v: Double -> Math.round(v).toDouble() }
            Text(stringResource(R.string.pp_dato, plata(r(s.ing)), plata(r(hecho)), "%.1f".format(hecho / s.ing * 100)), style = MaterialTheme.typography.bodyMedium)
            // Cuánto es el 5, 10, 15 y 20 %: el que eligió resaltado y los que ya cumplió en verde
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5, 10, 15, 20).forEach { v -> val m = r(s.ing * v / 100); val ok = hecho >= m; val forma2 = RoundedCornerShape(10.dp)
                    Column(Modifier.weight(1f).clip(forma2).background(if (ok) colorMochila(Mochila.VERDE).copy(alpha = .14f) else MaterialTheme.colorScheme.surface)
                        .border(if (v == p) 2.dp else 1.dp, if (v == p) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant, forma2).padding(6.dp)) {
                        Text("$v %", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(plata(m), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth((hecho / meta).coerceIn(0.0, 1.0).toFloat()).fillMaxHeight().background(if (hecho >= meta) colorMochila(Mochila.VERDE) else MaterialTheme.colorScheme.tertiary))
            }
            Text(if (hecho >= meta) stringResource(R.string.pp_meta_ok, p, plata(r(meta))) else stringResource(R.string.pp_meta_falta, p, plata(r(meta)), plata(r(meta - hecho))),
                style = MaterialTheme.typography.labelMedium)
        } else Text(stringResource(R.string.pp_sin), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Presupuesto base cero (el método de los sobres, igual que la web, 63-bolsos.js): todo lo que entra en el mes recibe un
 * destino. Lo que entra es la meta de ingresos del mes o, si no hay, lo que ya entró; lo asignado son los topes de gastos y
 * las metas de ahorro, inversión y dar. «Queda por asignar» debe llegar a cero.
 */
@Composable
private fun BaseCero(s: Cuentas.Suma, libro: Libro, plata: (Double) -> String) {
    val tp = libro.topes
    val metaIng = tp.filterKeys { it.startsWith("ing:") }.values.sum()
    val ingreso = if (metaIng > 0) metaIng else s.ing
    val asignado = tp.filterKeys { k -> listOf("gas:", "aho:", "inv:", "gen:").any { k.startsWith(it) } }.values.sum() + (if (tp["aho:reserva"] == null) libro.cuotaReserva else 0.0)
    if (ingreso <= 0 || asignado <= 0) return
    val queda = ingreso - asignado
    val cero = kotlin.math.abs(queda) < maxOf(1000.0, ingreso * 0.005)
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.bc_titulo), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Text(if (cero) stringResource(R.string.bc_queda0) else stringResource(R.string.bc_queda, plata(Math.round(queda).toDouble())), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold, color = if (cero) colorTipo(Cuentas.Tipo.ING) else if (queda < 0) cs.error else cs.onSurface)
        androidx.compose.material3.LinearProgressIndicator(progress = { (asignado / ingreso).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.bc_linea, stringResource(if (metaIng > 0) R.string.bc_espera else R.string.bc_entro), plata(Math.round(ingreso).toDouble()), plata(Math.round(asignado).toDouble())),
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Text(when { cero -> stringResource(R.string.bc_ok); queda > 0 -> stringResource(R.string.bc_falta, plata(Math.round(queda).toDouble())); else -> stringResource(R.string.bc_pasa, plata(Math.round(-queda).toDouble())) },
            style = MaterialTheme.typography.bodyMedium)
    }
}

/** El número de un porcentaje (sin el signo): bajo el 1 % con un decimal («0,2»), así un monto real no aparece como «0 %». */
internal fun numPctCorto(f: Double): String { val x = f * 100
    return if (x != 0.0 && kotlin.math.abs(x) < 1) java.text.NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(x) else "${Math.round(x)}" }
