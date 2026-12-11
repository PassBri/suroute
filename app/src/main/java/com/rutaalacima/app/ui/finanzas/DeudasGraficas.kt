package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Deudas
import com.rutaalacima.app.domain.model.Salud
import com.rutaalacima.app.ui.components.RutaCard
import java.time.YearMonth

/*
 * Salir de deudas: las gráficas (igual que la web, 70b-deudas-graf.js, e iPhone, DeudasGraficasVista.swift).
 * El color de cada deuda sigue a la deuda (su lugar en la lista), nunca a su orden de pago.
 */
@Composable
fun colorDeuda(lista: List<Deudas.Hoy>, id: String): Color {
    val i = lista.indexOfFirst { it.deuda.id == id }.coerceAtLeast(0)
    return colorFase(listOf(4, 0, 3, 5, 2, 1)[i % 6])
}

private fun mesDespues(n: Int): String { val ym = YearMonth.now().plusMonths(n.toLong()); return com.rutaalacima.app.ui.ruta.mesEnFrase(ym.monthValue) + " " + ym.year }

/** Tu salida: la dona con lo que debes de cada deuda y cuatro cifras. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroDeudas(l: List<Deudas.Hoy>, plan: Deudas.Plan, base: Deudas.Plan, plata: (Double) -> String) {
    val vivas = l.filter { it.actual > 0 }.sortedByDescending { it.actual }
    val total = vivas.sumOf { it.actual }; val pagado = l.sumOf { it.pagado }
    val camino = if (pagado + total > 0) pagado / (pagado + total) else 0.0
    val alMes = vivas.sumOf { plan.pagoMes[it.deuda.id] ?: 0.0 }; val minimos = vivas.sumOf { it.deuda.minimo }
    val ahorro = if (plan.meses != null && base.meses != null) (base.interes - plan.interes).coerceAtLeast(0.0) else null
    val pista = MaterialTheme.colorScheme.surfaceContainerHighest
    val colores = vivas.map { colorDeuda(l, it.deuda.id) }
    RutaCard {
        Text(stringResource(R.string.dh_salida), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(132.dp)) {
                    val g = 14.dp.toPx(); val r = (size.minDimension - g) / 2; val tl = Offset(center.x - r, center.y - r)
                    val sz = androidx.compose.ui.geometry.Size(r * 2, r * 2)
                    drawArc(pista, 0f, 360f, false, tl, sz, style = Stroke(g))
                    val hueco = if (vivas.size > 1) 2.5f else 0f; var ini = -90f
                    vivas.forEachIndexed { i, x -> val barrido = (x.actual / total * 360).toFloat()
                        drawArc(colores[i], ini, (barrido - hueco).coerceAtLeast(0.5f), false, tl, sz, style = Stroke(g, cap = StrokeCap.Butt)); ini += barrido }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.cu_debes_hoy), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(plataCorta(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.dh_n_deudas, vivas.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                vivas.forEachIndexed { i, x ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colores[i])); Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(x.deuda.nombre, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${plata(x.actual)} · ${Math.round(x.actual / total * 100)} %", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi(Icons.Filled.CheckCircle, stringResource(R.string.cu_ya_pagaste), plata(pagado), stringResource(R.string.dh_camino, "${Math.round(camino * 100)} %"), Modifier.weight(1f), progreso = camino.toFloat())
                Kpi(Icons.Filled.Flag, stringResource(R.string.cu_libre_de_deudas), plan.meses?.let { mesDespues(it) } ?: "—",
                    plan.meses?.let { stringResource(R.string.dh_en, stringResource(R.string.cu_meses_x, "$it")) } ?: stringResource(R.string.cu_no_baja_corto), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi(Icons.Filled.AttachMoney, stringResource(R.string.dh_pagas_mes), plata(Math.round(alMes).toDouble()),
                    if (alMes - minimos > 0.5) stringResource(R.string.dh_min_extra, plataCorta(minimos), plataCorta(alMes - minimos)) else stringResource(R.string.dh_solo_min), Modifier.weight(1f))
                Kpi(Icons.AutoMirrored.Filled.TrendingUp, stringResource(R.string.dh_ahorras), ahorro?.let { plata(Math.round(it).toDouble()) } ?: "—",
                    if (ahorro != null) stringResource(R.string.dh_ahorras_d, stringResource(R.string.cu_meses_x, "${base.meses!! - plan.meses!!}")) else stringResource(R.string.dh_nunca), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Kpi(ic: ImageVector, t: String, v: String, sub: String, modifier: Modifier, progreso: Float? = null) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ic, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(6.dp))
            Text(t, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(v, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        progreso?.let { LinearProgressIndicator(progress = { it }, Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = colorTipo(com.rutaalacima.app.domain.model.Cuentas.Tipo.ING), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, drawStopIndicator = {}) }
        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Cada indicador hoy (con deudas) y libre de deudas, en dos barras. */
@Composable
fun SaludBarrasDeudas(hoyS: Salud.Resultado, sinS: Salud.Resultado, plata: (Double) -> String) {
    fun ind(clave: String, r: Salud.Resultado) = r.indicadores.firstOrNull { it.clave == clave }?.valor?.takeIf { !it.isInfinite() && !it.isNaN() }
    val pct = { v: Double -> "${Math.round(v * 100)} %" }
    val filas = listOf(
        Triple(R.string.cu_ind_dti, ind("dti", hoyS) to (ind("dti", sinS) ?: 0.0), pct to R.string.dh_sano),
        Triple(R.string.cu_ind_endeuda, ind("endeuda", hoyS) to (ind("endeuda", sinS) ?: 0.0), pct to (if (ind("endeuda", hoyS) == null) R.string.dh_activos else null)),
        Triple(R.string.cu_c_cuotas, hoyS.deudaMes to 0.0, plata to null),
        Triple(R.string.cu_c_neto, hoyS.neto to sinS.neto, plata to null),
    )
    val rojo = MaterialTheme.colorScheme.primary; val verde = colorTipo(com.rutaalacima.app.domain.model.Cuentas.Tipo.ING)
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        filas.forEach { (t, v, f) ->
            val (a, b) = v; val (fmt, nota) = f; val m = maxOf(kotlin.math.abs(a ?: 0.0), kotlin.math.abs(b), 1e-9)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stringResource(t), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                nota?.let { Text(stringResource(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                listOf(Triple(R.string.dh_hoy, a, rojo), Triple(R.string.dh_libre, b, verde)).forEach { (et, x, c) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(et), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(52.dp))
                        Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                            if (x != null && x != 0.0) Box(Modifier.fillMaxWidth((kotlin.math.abs(x) / m).toFloat().coerceIn(0.02f, 1f)).height(10.dp).clip(RoundedCornerShape(5.dp)).background(if (x < 0) c.copy(alpha = 0.55f) else c))
                        }
                        Text(x?.let { fmt(it) } ?: "—", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (et == R.string.dh_libre) verde else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End, modifier = Modifier.width(104.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Así baja tu deuda: cada deuda apilada con su color frente a solo mínimos; al tocar o deslizar, cuánto debes de cada una ese mes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraficaDeudasApilada(l: List<Deudas.Hoy>, plan: Deudas.Plan, base: Deudas.Plan, plata: (Double) -> String) {
    val vivas = l.filter { it.actual > 0 }
    val nP = plan.serie.size; val n = maxOf(nP, minOf(base.serie.size, (nP * 2.2).toInt(), 120))
    val maxV = (plan.serie + base.serie.take(n)).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val paso = run { val p = Math.pow(10.0, Math.floor(Math.log10(maxV / 4))); val r = maxV / 4 / p; (if (r <= 1) 1.0 else if (r <= 2) 2.0 else if (r <= 2.5) 2.5 else if (r <= 5) 5.0 else 10.0) * p }
    val alto = Math.ceil(maxV / paso) * paso
    val capas = vivas.sortedByDescending { plan.fin[it.deuda.id] ?: Int.MAX_VALUE }
    val colores = capas.map { colorDeuda(l, it.deuda.id) }
    val gris = MaterialTheme.colorScheme.onSurfaceVariant; val rej = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val papel = MaterialTheme.colorScheme.surface; val tinta = MaterialTheme.colorScheme.onSurface
    var sel by remember(plan) { mutableStateOf<Int?>(null) }
    val desc = stringResource(R.string.dh_de_a_cero, plata(Math.round(plan.serie.firstOrNull() ?: 0.0).toDouble()), plan.meses?.let { mesDespues(it) } ?: "—")
    Column(Modifier.padding(top = 14.dp)) {
        Text(stringResource(R.string.cu_asi_baja), style = MaterialTheme.typography.titleSmall)
        Text(desc, style = MaterialTheme.typography.labelSmall, color = gris)
        Row(Modifier.padding(top = 8.dp)) {
            // Eje y con cifras cortas
            Column(Modifier.width(40.dp).height(190.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.End) {
                val marcas = (0..(alto / paso).toInt()).map { it * paso }.reversed()
                marcas.forEach { Text(if (it > 0) plataCorta(it) else "0", style = MaterialTheme.typography.labelSmall, color = gris, maxLines = 1) }
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(190.dp).semantics { contentDescription = desc }
                    .pointerInput(n) { detectTapGestures { o -> sel = (o.x / size.width * (n - 1)).toInt().coerceIn(0, n - 1) } }
                    .pointerInput(n) { detectDragGestures(onDragEnd = { }, onDragCancel = { }) { ch, _ -> sel = (ch.position.x / size.width * (n - 1)).toInt().coerceIn(0, n - 1) } }) {
                    val pad = 6.dp.toPx(); val h = size.height - pad * 2
                    fun x(k: Int) = k / (n - 1).coerceAtLeast(1).toFloat() * size.width
                    fun y(v: Double) = (pad + (1 - v / alto) * h).toFloat()
                    (0..(alto / paso).toInt()).forEach { i -> val yy = y(i * paso); drawLine(rej, Offset(0f, yy), Offset(size.width, yy), 1.dp.toPx()) }
                    val acum = DoubleArray(nP)
                    capas.forEachIndexed { ci, d ->
                        val s = plan.serieDe[d.deuda.id].orEmpty(); val abajo = acum.copyOf()
                        for (k in 0 until nP) acum[k] += s.getOrElse(k) { 0.0 }
                        val p = Path().apply {
                            for (k in 0 until nP) if (k == 0) moveTo(x(k), y(acum[k])) else lineTo(x(k), y(acum[k]))
                            for (k in nP - 1 downTo 0) lineTo(x(k), y(abajo[k]))
                            close()
                        }
                        drawPath(p, colores[ci].copy(alpha = 0.88f)); drawPath(p, papel, style = Stroke(1.2.dp.toPx()))
                    }
                    val pb = Path().apply { base.serie.take(n).forEachIndexed { k, v -> if (k == 0) moveTo(x(k), y(v)) else lineTo(x(k), y(v)) } }
                    drawPath(pb, gris.copy(alpha = 0.7f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
                    capas.forEachIndexed { ci, d -> plan.fin[d.deuda.id]?.let { k -> val c = Offset(x(k), y(plan.serie.getOrElse(k) { 0.0 })); drawCircle(papel, 6.5.dp.toPx(), c); drawCircle(colores[ci], 4.5.dp.toPx(), c) } }
                    sel?.let { k -> drawLine(tinta, Offset(x(k), 0f), Offset(x(k), size.height), 1.dp.toPx()) }
                }
            }
        }
        // Eje x: hoy, cada año y el último mes
        Row(Modifier.fillMaxWidth().padding(start = 46.dp)) {
            val anios = (n - 1) / 12
            Text(stringResource(R.string.dh_hoy), style = MaterialTheme.typography.labelSmall, color = gris, modifier = Modifier.weight(1f))
            if (anios >= 2) Text("${YearMonth.now().plusMonths(((n - 1) / 2).toLong()).year}", style = MaterialTheme.typography.labelSmall, color = gris, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("${YearMonth.now().plusMonths((n - 1).toLong()).year}", style = MaterialTheme.typography.labelSmall, color = gris, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        // El mes elegido: lo que debes de cada deuda
        val k = sel
        Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (k == null) Text(stringResource(R.string.dh_toca), style = MaterialTheme.typography.labelMedium, color = gris)
            else {
                Text(if (k == 0) stringResource(R.string.dh_hoy) else mesDespues(k), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                var tot = 0.0
                capas.forEachIndexed { ci, d -> val v = plan.serieDe[d.deuda.id]?.getOrNull(k) ?: 0.0
                    if (v > 0.5) { tot += v
                        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(colores[ci])); Spacer(Modifier.width(8.dp))
                            Text(d.deuda.nombre, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(plata(Math.round(v).toDouble()), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) } } }
                Row { Text(if (tot > 0.5) stringResource(R.string.dh_debes) else stringResource(R.string.cu_libre_de_deudas), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (tot > 0.5) Text(plata(Math.round(tot).toDouble()), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                base.serie.getOrNull(k)?.let { Row { Text(stringResource(R.string.cu_ley_minimos), style = MaterialTheme.typography.labelSmall, color = gris, modifier = Modifier.weight(1f)); Text(plata(Math.round(it).toDouble()), style = MaterialTheme.typography.labelSmall, color = gris) } }
            }
        }
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            capas.forEachIndexed { ci, d -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colores[ci])); Spacer(Modifier.width(6.dp))
                Text(d.deuda.nombre, style = MaterialTheme.typography.labelSmall) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(14.dp).height(2.dp).background(gris.copy(alpha = 0.7f))); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cu_ley_minimos), style = MaterialTheme.typography.labelSmall, color = gris) }
        }
    }
}
