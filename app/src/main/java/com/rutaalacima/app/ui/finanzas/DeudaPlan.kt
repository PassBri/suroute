package com.rutaalacima.app.ui.finanzas

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.Finanzas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/* Más de cada deuda (igual que la web, 65-deudas-plan.js, y el iPhone):
 * el mejor día del mes para pagar, el saldo día a día y el plan de pagos (subir el PDF del banco o generarlo; editable). */

object PlanPagos {
    /** Amortización francesa: cuota fija, interés sobre el saldo; la tasa es efectiva anual (EA). */
    fun generar(monto: Double, ea: Double, n: Int, primera: LocalDate, seguro: Double): List<Deudas.Cuota> {
        val i = (1 + ea / 100).pow(1.0 / 12) - 1
        val cuota = if (i > 0) monto * i / (1 - (1 + i).pow(-n.toDouble())) else monto / n
        var saldo = monto
        return (1..n).map { k ->
            val int = saldo * i; val cap = if (k == n) saldo else cuota - int; saldo = (saldo - cap).coerceAtLeast(0.0)
            Deudas.Cuota(k, primera.plusMonths((k - 1).toLong()).toString(), Math.round(cap).toDouble(), Math.round(int).toDouble(), Math.round(seguro).toDouble(),
                Math.round(cap + int + seguro).toDouble(), Math.round(saldo).toDouble())
        }
    }
    /** De líneas de texto a filas del plan (igual que planDeTexto en la web): cuota, fecha, capital + interés = cuota, el saldo es el mayor. */
    fun deTexto(lineas: List<String>): List<Deudas.Cuota> {
        val fila = Regex("^(\\d{1,3})\\s+(\\d{4}-\\d{2}-\\d{2}|\\d{1,2}/\\d{1,2}/\\d{4})\\b(.*)$")
        val montos = Regex("\\d{1,3}(?:\\.\\d{3})+(?:,\\d+)?|\\d+(?:,\\d+)?")
        fun num(t: String) = t.replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
        val l = mutableListOf<Deudas.Cuota>()
        lineas.forEach { s ->
            val m = fila.find(s.trim()) ?: return@forEach
            val resto = m.groupValues[3].replace(Regex("\\d+(?:[.,]\\d+)?\\s*%"), " ")
            val nums = montos.findAll(resto).map { num(it.value) }.toList(); if (nums.size < 3) return@forEach
            val fecha = m.groupValues[2].let { f -> if ("/" in f) f.split("/").reversed().joinToString("-") { it.padStart(2, '0') } else f }
            var cap = 0.0; var int = 0.0; var cuota = 0.0
            loop@ for (a in nums.indices) for (b in a + 1 until nums.size) for (c in b + 1 until nums.size)
                if (nums[a] > 0 && nums[b] > 0 && abs(nums[a] + nums[b] - nums[c]) <= 3) { cap = nums[a]; int = nums[b]; cuota = nums[c]; break@loop }
            val saldo = nums.max(); val pago = nums.last()
            l += Deudas.Cuota(m.groupValues[1].toInt(), fecha, cap, int, if (cuota > 0 && pago > cuota) pago - cuota else 0.0, if (pago > 0) pago else cuota, if (saldo == pago) 0.0 else saldo)
        }
        return l.distinctBy { it.n }.sortedBy { it.n }
    }
    /** Lee el texto del PDF (pdfbox-android) y lo convierte en el plan. */
    fun dePdf(ctx: Context, uri: Uri): List<Deudas.Cuota> {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(ctx.applicationContext)
        val texto = ctx.contentResolver.openInputStream(uri)?.use { com.tom_roush.pdfbox.pdmodel.PDDocument.load(it).use { d ->
            com.tom_roush.pdfbox.text.PDFTextStripper().apply { sortByPosition = true }.getText(d) } } ?: ""
        return deTexto(texto.lines())
    }
    /** El día del mes en que suele llegar el ingreso: el de los ingresos fijos o el más repetido en los últimos 90 días. */
    fun diaIngreso(libro: Libro): Int? {
        val fijos = com.rutaalacima.app.domain.model.Fijos.leer(libro.respuestas[com.rutaalacima.app.domain.model.Fijos.CLAVE]).filter { it.t == "ing" }.map { it.dia }
        val dias = fijos.ifEmpty { val desde = LocalDate.now().minusDays(90).toString()
            libro.dias.filter { (f, xs) -> f >= desde && xs.any { it.t == "ing" && !it.prog } }.keys.map { it.takeLast(2).toInt() } }
        return dias.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    }
}

@Composable
fun DeudaMas(x: Deudas.Deuda, plata: (Double) -> String, vm: CuentasViewModel) {
    var tab by rememberSaveable(x.id) { mutableStateOf("") }
    Column(Modifier.padding(top = 8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("dia" to R.string.dp_tab_dia, "hist" to R.string.dp_tab_hist, "plan" to R.string.dp_tab_plan).forEach { (k, t) ->
                FilterChip(tab == k, { tab = if (tab == k) "" else k }, label = { Text(stringResource(t)) })
            }
        }
        if (tab.isNotEmpty()) Column(Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) { "dia" -> MejorDia(x, vm); "hist" -> Historial(x, plata, vm); else -> PlanDePagos(x, plata, vm) }
        }
    }
}

private fun fechaLarga(f: String) = runCatching { LocalDate.parse(f).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)) }.getOrDefault(f)

@Composable
private fun MejorDia(x: Deudas.Deuda, vm: CuentasViewModel) {
    val libro = vm.libro.value
    val tarjeta = x.producto == "tarjeta"
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(!tarjeta, { vm.deudaCambiar(x.id) { it.copy(producto = "cuota") } }, label = { Text(stringResource(R.string.dp_cuotas_t)) })
        FilterChip(tarjeta, { vm.deudaCambiar(x.id) { it.copy(producto = "tarjeta") } }, label = { Text(stringResource(R.string.dp_tarjeta)) })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (tarjeta) CampoDia(stringResource(R.string.dp_corte), x.corte, Modifier.weight(1f)) { d -> vm.deudaCambiar(x.id) { it.copy(corte = d) } }
        CampoDia(stringResource(if (tarjeta) R.string.dp_limite else R.string.dp_venc), x.pagoDia, Modifier.weight(1f)) { d -> vm.deudaCambiar(x.id) { it.copy(pagoDia = d) } }
    }
    val p = x.pagoDia
    if (p == 0) { Text(stringResource(R.string.dp_falta_dia), style = MaterialTheme.typography.bodySmall); return }
    val hoy = LocalDate.now()
    var prox = hoy.withDayOfMonth(minOf(p, hoy.lengthOfMonth())); if (prox.isBefore(hoy)) prox = hoy.plusMonths(1).let { it.withDayOfMonth(minOf(p, it.lengthOfMonth())) }
    val dias = java.time.temporal.ChronoUnit.DAYS.between(hoy, prox).toInt()
    Text(stringResource(R.string.dp_prox, fechaLarga(prox.toString()), when (dias) { 0 -> stringResource(R.string.dp_hoy); 1 -> stringResource(R.string.dp_manana); else -> stringResource(R.string.dp_en_dias, dias) }),
        style = MaterialTheme.typography.titleSmall)
    val ing = PlanPagos.diaIngreso(libro)
    val l = mutableListOf(when {
        ing == null -> stringResource(R.string.dp_sin_ing, p)
        ing <= p -> stringResource(R.string.dp_mejor, ing, p)
        else -> stringResource(R.string.dp_despues, ing, p, minOf(28, ing + 2))
    })
    if (tarjeta && x.corte > 0) l += stringResource(R.string.dp_comprar, x.corte % 31 + 1, p)
    l += stringResource(if (tarjeta) R.string.dp_total else R.string.dp_abono)
    l.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun CampoDia(etq: String, v: Int, modifier: Modifier, alCambiar: (Int) -> Unit) {
    var t by remember(v) { mutableStateOf(if (v > 0) "$v" else "") }
    OutlinedTextField(t, { t = it.filter(Char::isDigit).take(2) }, label = { Text(etq) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.onFocusChanged { if (!it.isFocused) { val d = t.toIntOrNull() ?: 0; if (d != v && d in 0..31) alCambiar(d) } })
}

@Composable
private fun Historial(x: Deudas.Deuda, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val h = x.hist.sortedBy { it.f }
    if (h.size > 1) {
        val baja = h.first().s - h.last().s
        val color = MaterialTheme.colorScheme.primary
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().heightIn(min = 70.dp)) {
            val max = h.maxOf { it.s }; val min = h.minOf { it.s }; val r = (max - min).takeIf { it > 0 } ?: 1.0
            val pts = h.mapIndexed { i, y -> androidx.compose.ui.geometry.Offset(8f + i * (size.width - 16f) / (h.size - 1), 8f + ((max - y.s) / r * (size.height - 16f)).toFloat()) }
            for (i in 1 until pts.size) drawLine(color, pts[i - 1], pts[i], 4f)
            pts.forEach { drawCircle(color, 5f, it) }
        }
        Text(if (baja >= 0) stringResource(R.string.dp_bajo, fechaLarga(h.first().f), plata(baja)) else stringResource(R.string.dp_subio, fechaLarga(h.first().f), plata(-baja)),
            style = MaterialTheme.typography.bodySmall)
    }
    if (h.isEmpty()) Text(stringResource(R.string.dp_hist_vacio), style = MaterialTheme.typography.bodySmall)
    h.reversed().take(8).forEach { y ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(fechaLarga(y.f) + if (y.n.isNotBlank()) " · ${y.n}" else "", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(plata(y.s), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { vm.deudaCambiar(x.id) { d -> d.copy(hist = d.hist - y) } }) { Icon(Icons.Filled.DeleteOutline, stringResource(R.string.bo_anu_quitar)) }
        }
    }
    var f by remember { mutableStateOf(LocalDate.now().toString()) }
    var s by remember { mutableStateOf("") }
    var n by remember { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(f, { f = it.take(10) }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(s, { s = it.take(16) }, placeholder = { Text(stringResource(R.string.dp_debes)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    OutlinedTextField(n, { n = it.take(40) }, placeholder = { Text(stringResource(R.string.dp_nota)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedButton(enabled = s.isNotBlank() && runCatching { LocalDate.parse(f) }.isSuccess, onClick = {
        val v = abs(Finanzas.monto(s)); val hoy = LocalDate.now().toString()
        vm.deudaCambiar(x.id) { d -> d.copy(hist = d.hist.filter { it.f != f } + Deudas.Hist(f, v, n.trim()),
            saldo = if (f == hoy) v else d.saldo, desde = if (f == hoy) hoy else d.desde, desdeT = if (f == hoy) System.currentTimeMillis() else d.desdeT) }
        com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_anotado, plata(v))); s = ""; n = ""
    }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.dp_anotar)) }
}

@Composable
private fun PlanDePagos(x: Deudas.Deuda, plata: (Double) -> String, vm: CuentasViewModel) {
    val ctx = LocalContext.current
    val alcance = rememberCoroutineScope()
    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) alcance.launch {
            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_leyendo))
            val pl = withContext(Dispatchers.IO) { runCatching { PlanPagos.dePdf(ctx, uri) }.getOrDefault(emptyList()) }
            if (pl.size < 2) com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_no_lei))
            else { vm.deudaCambiar(x.id) { it.copy(plan = pl) }; com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_leido, pl.size)) }
        }
    }
    val pl = x.plan; val hoy = LocalDate.now().toString()
    if (pl.isNotEmpty()) {
        val k = pl.count { it.f <= hoy }; val sig = pl.firstOrNull { it.f > hoy }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dato(stringResource(R.string.dp_cuotas_k), stringResource(R.string.dp_k_de, k, pl.size), Modifier.weight(1f))
            Dato(stringResource(R.string.dp_proxima), sig?.let { plata(it.pago) } ?: "—", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dato(stringResource(R.string.dp_saldo_plan), plata(if (k > 0) pl[k - 1].saldo else pl[0].saldo + pl[0].cap), Modifier.weight(1f))
            Dato(stringResource(R.string.dp_int_total), plata(pl.sumOf { it.int }), Modifier.weight(1f))
        }
        // La tabla editable: cada cifra se cambia tocándola
        val cols = listOf(R.string.dp_c_fecha, R.string.dp_c_cap, R.string.dp_c_int, R.string.dp_c_seg, R.string.dp_c_pago, R.string.dp_c_saldo)
        Box(Modifier.fillMaxWidth().heightIn(max = 340.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))) {
            Column(Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(6.dp)) {
                Row { Text("#", Modifier.width(32.dp), style = MaterialTheme.typography.labelSmall); cols.forEach { Text(stringResource(it), Modifier.width(104.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End) } }
                pl.forEachIndexed { i, y ->
                    val hecha = y.f <= hoy
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = if (sig?.n == y.n) Modifier.background(MaterialTheme.colorScheme.tertiary.copy(alpha = .12f)) else Modifier) {
                        Text("${y.n}", Modifier.width(32.dp), style = MaterialTheme.typography.bodySmall)
                        listOf("f", "cap", "int", "seg", "pago", "saldo").forEach { c ->
                            val inicial = when (c) { "f" -> y.f; "cap" -> Cuentas.numero(y.cap); "int" -> Cuentas.numero(y.int); "seg" -> Cuentas.numero(y.seg); "pago" -> Cuentas.numero(y.pago); else -> Cuentas.numero(y.saldo) }
                            var t by remember(x.plan, i, c) { mutableStateOf(inicial) }
                            BasicTextField(t, { t = it.take(16) }, singleLine = true, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.End, color = if (hecha) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface),
                                keyboardOptions = KeyboardOptions(keyboardType = if (c == "f") KeyboardType.Text else KeyboardType.Decimal),
                                modifier = Modifier.width(104.dp).padding(horizontal = 4.dp, vertical = 8.dp).onFocusChanged { e -> if (!e.isFocused && t != inicial) vm.deudaCambiar(x.id) { d ->
                                    val v = abs(Finanzas.monto(t))
                                    d.copy(plan = d.plan.mapIndexed { j, z -> if (j != i) z else when (c) { "f" -> if (runCatching { LocalDate.parse(t) }.isSuccess) z.copy(f = t) else z
                                        "cap" -> z.copy(cap = v); "int" -> z.copy(int = v); "seg" -> z.copy(seg = v); "pago" -> z.copy(pago = v); else -> z.copy(saldo = v) } }) } })
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val kk = pl.count { it.f <= hoy }
                vm.deudaCambiar(x.id) { d -> d.copy(cuotas = pl.size, prestado = pl[0].saldo + pl[0].cap, minimo = (pl.firstOrNull { it.f > hoy } ?: pl.last()).pago, pagadas = kk, pagadasF = hoy,
                    pagadasT = System.currentTimeMillis(), saldo = if (kk > 0) pl[kk - 1].saldo else pl[0].saldo + pl[0].cap, desde = hoy, desdeT = System.currentTimeMillis(),
                    pagoDia = if (d.pagoDia == 0) pl[0].f.takeLast(2).toInt() else d.pagoDia) }
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_usado))
            }) { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.dp_usar)) }
            TextButton(onClick = {
                val viejo = x.plan; vm.deudaCambiar(x.id) { it.copy(plan = emptyList()) }
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_quitado), ctx.getString(R.string.cu_deshacer)) { vm.deudaCambiar(x.id) { it.copy(plan = viejo) } }
            }) { Text(stringResource(R.string.dp_quitar)) }
        }
    }
    Text(stringResource(if (pl.isEmpty()) R.string.dp_tener else R.string.dp_otro), style = MaterialTheme.typography.titleSmall)
    OutlinedButton(onClick = { elegir.launch("application/pdf") }) { Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.dp_subir)) }
    Text(stringResource(R.string.dp_o_gen), style = MaterialTheme.typography.bodySmall)
    var m by remember { mutableStateOf(if (x.prestado > 0) Cuentas.numero(x.prestado) else "") }
    var ea by remember { mutableStateOf(if (x.tasa > 0) Cuentas.numero(x.tasa) else "") }
    var n by remember { mutableStateOf(if (x.cuotas > 0) "${x.cuotas}" else "") }
    var f by remember { mutableStateOf(LocalDate.now().toString()) }
    var seg by remember { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(m, { m = it.take(16) }, label = { Text(stringResource(R.string.dp_monto)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        OutlinedTextField(ea, { ea = it.take(8) }, label = { Text(stringResource(R.string.dp_ea)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(n, { n = it.filter(Char::isDigit).take(3) }, label = { Text(stringResource(R.string.dp_n)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(seg, { seg = it.take(12) }, label = { Text(stringResource(R.string.dp_seg)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    OutlinedTextField(f, { f = it.take(10) }, label = { Text(stringResource(R.string.dp_primera)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    val montoN = abs(Finanzas.monto(m)); val eaN = ea.replace(",", ".").toDoubleOrNull() ?: 0.0; val nN = n.toIntOrNull() ?: 0; val fecha = runCatching { LocalDate.parse(f) }.getOrNull()
    androidx.compose.material3.Button(enabled = montoN > 0 && nN > 0 && fecha != null, onClick = {
        vm.deudaCambiar(x.id) { it.copy(plan = PlanPagos.generar(montoN, eaN, nN.coerceAtMost(480), fecha!!, abs(Finanzas.monto(seg)))) }
        com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.dp_generado, nN))
    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.dp_generar)) }
}

@Composable
private fun Dato(t: String, v: String, modifier: Modifier) {
    Column(modifier) {
        Text(t, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}
