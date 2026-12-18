package com.rutaalacima.app.ui.album

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R

/**
 * Las páginas de un recuerdo, armadas a mano (igual que la web, paginasPanel en 67-album.js, y el iPhone): el diseño de
 * cada página, qué fotos lleva y en qué orden, pasarlas a otra página, recortarlas y hacerlas más pequeñas. Se guarda en
 * el recuerdo («pg») y el motor compartido arma las páginas con eso.
 */
private val NOMBRES = mapOf("UNA" to R.string.alb_pg_una, "VERTICAL" to R.string.alb_pg_vertical, "COMPLETA" to R.string.alb_pg_completa, "MARCO" to R.string.alb_pg_marco,
    "DOS" to R.string.alb_pg_dos, "TRES" to R.string.alb_pg_tres, "CUATRO" to R.string.alb_pg_cuatro, "SEIS" to R.string.alb_pg_seis)

/** Las páginas como están: las armadas a mano o una propuesta a partir de cómo las arma el álbum solo. */
internal fun paginasDe(r: Recuerdo, exf: Set<String>): List<PagAlb> {
    val fs = r.fotos.map { it.r }.filter { it !in exf }
    if (r.pg.isNotEmpty()) return r.pg.map { p -> p.copy(f = p.f.filter { it in fs }) }
    val una = mapOf("COMPLETA" to "COMPLETA", "UNA" to "UNA", "MARCO" to "MARCO", "LADO" to "VERTICAL")[r.ly]
    if (una != null) return fs.map { PagAlb(una, listOf(it)) }
    return fs.chunked(4).map { PagAlb(PagAlb.paraN(it.size), it) }.ifEmpty { listOf(PagAlb()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PaginasRecuerdo(vm: AlbumViewModel, r: Recuerdo, exf: Set<String>, pagSel: Int?, onCambio: () -> Unit, onAgregar: (() -> Unit)?,
                             /** Cómo se guarda: el recuerdo, o la publicación en la configuración del álbum. */
                             onGuardar: (Recuerdo) -> Unit = { vm.guardar(it, r) }) {
    val ps = paginasDe(r, exf)
    var editar by remember { mutableStateOf<FotoAlb?>(null) }
    // Deshacer: cómo estaban las páginas antes de cada cambio (solo mientras el editor está abierto)
    var hist by remember(r.id) { mutableStateOf(listOf<List<PagAlb>>()) }
    var abierta by remember(r.id) { mutableStateOf<Int?>(null) }
    fun guardar(cambio: (MutableList<PM>) -> Unit) {
        val m = ps.map { PM(it.ly, it.f.toMutableList(), it.t, it) }.toMutableList()
        cambio(m)
        val nuevas = m.map { x -> x.x.copy(ly = if (x.f.size > PagAlb.cupo(x.ly)) PagAlb.paraN(x.f.size) else x.ly, f = x.f, t = x.t) }
            .filterIndexed { i, p -> p.f.isNotEmpty() || i == m.size - 1 }
        hist = (hist + listOf(r.pg)).takeLast(30)
        onGuardar(r.copy(pg = nuevas)); onCambio()
    }
    val puestas = ps.flatMap { it.f }.toSet()
    val sueltas = r.fotos.filter { it.r !in exf && it.r !in puestas }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.alb_pg_titulo), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.alb_pg_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (hist.isNotEmpty()) OutlinedButton(onClick = { val antes = hist.last(); hist = hist.dropLast(1); onGuardar(r.copy(pg = antes)); onCambio() }) {
            Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp)); Text(stringResource(R.string.alb_pg_deshacer), Modifier.padding(start = 6.dp))
        }
        ps.forEachIndexed { pi, p ->
            val cupo = PagAlb.cupo(p.ly)
            OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                border = BorderStroke(if (pagSel == pi) 2.dp else 1.dp, if (pagSel == pi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.alb_ed_pagina, pi + 1), style = MaterialTheme.typography.titleSmall)
                        Text("  ${p.f.size}/$cupo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconButton(onClick = { guardar { m -> m.add(pi - 1, m.removeAt(pi)) } }, enabled = pi > 0) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.alb_pg_subir)) }
                        IconButton(onClick = { guardar { m -> m.add(pi + 1, m.removeAt(pi)) } }, enabled = pi < ps.size - 1) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.alb_pg_bajar)) }
                        IconButton(onClick = { guardar { m -> m.removeAt(pi); if (m.isEmpty()) m.add(PM()) } }) { Icon(Icons.Filled.Delete, stringResource(R.string.alb_pg_quitar)) }
                    }
                    // El diseño de la página
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PagAlb.CUPO.keys.forEach { ly -> FilterChip(p.ly == ly, { guardar { m -> m[pi].ly = ly } }, { Text(stringResource(NOMBRES.getValue(ly))) }) }
                    }
                    // Sus fotos: mover dentro de la página o a otra, recortar y quitar
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        p.f.forEachIndexed { j, ruta ->
                            Column(Modifier.width(132.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))) {
                                FotoAlbum(vm, ruta, Modifier.fillMaxWidth().size(132.dp, 96.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Mini(Icons.AutoMirrored.Filled.ArrowBack, R.string.alb_pg_antes, j > 0) { guardar { m -> m[pi].f.add(j - 1, m[pi].f.removeAt(j)) } }
                                    Mini(Icons.AutoMirrored.Filled.ArrowForward, R.string.alb_pg_despues, j < p.f.size - 1) { guardar { m -> m[pi].f.add(j + 1, m[pi].f.removeAt(j)) } }
                                    Mini(Icons.Filled.KeyboardArrowUp, R.string.alb_pg_a_anterior, pi > 0) { guardar { m -> m[pi - 1].f.add(m[pi].f.removeAt(j)) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Mini(Icons.Filled.KeyboardArrowDown, R.string.alb_pg_a_siguiente, true) { guardar { m -> val x = m[pi].f.removeAt(j); if (pi + 1 >= m.size) m.add(PM()); m[pi + 1].f.add(0, x) } }
                                    Mini(Icons.Filled.Crop, R.string.alb_pg_recortar, true) { editar = r.fotos.firstOrNull { it.r == ruta } }
                                    Mini(Icons.Filled.Close, R.string.alb_pg_sacar, true) { guardar { m -> m[pi].f.removeAt(j) } }
                                }
                            }
                        }
                        if (p.f.size < cupo && onAgregar != null) Surface(onClick = onAgregar, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(132.dp, 156.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Filled.Add, null); Text(stringResource(R.string.alb_pg_agregar), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    ExtrasPagina(p, abierta == pi, { abierta = if (abierta == pi) null else pi }, { cambio -> guardar { m -> m[pi].x = cambio(m[pi].x) } },
                        { guardar { m -> m.forEach { q -> q.x = q.x.copy(fo = p.fo, es = p.es, inc = p.inc) } } })
                    if (p.f.size > cupo) Text(stringResource(R.string.alb_pg_sobran, cupo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    // El tamaño de las fotos (se guarda al soltar)
                    if (p.f.isNotEmpty()) {
                        var t by remember(r, pi) { mutableFloatStateOf(p.t.toFloat()) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.alb_pg_tamano), style = MaterialTheme.typography.labelMedium)
                            Slider(t, { t = it }, Modifier.weight(1f).padding(horizontal = 8.dp), valueRange = 60f..100f, steps = 7,
                                onValueChangeFinished = { guardar { m -> m[pi].t = t.toInt() } })
                            Text("${t.toInt()} %", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { guardar { m -> m.add(PM()) } }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.alb_pg_nueva), Modifier.padding(start = 6.dp)) }
            if (r.pg.isNotEmpty()) OutlinedButton(onClick = { hist = (hist + listOf(r.pg)).takeLast(30); onGuardar(r.copy(pg = emptyList())); onCambio() }) { Text(stringResource(R.string.alb_pg_auto)) }
        }
        // Las fotos que quedaron sin página: tocarlas las pone en la página elegida (o en la última)
        if (sueltas.isNotEmpty()) {
            val destino = (pagSel ?: ps.size - 1).coerceIn(0, ps.size - 1)
            Text(stringResource(R.string.alb_pg_sueltas, destino + 1), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sueltas.forEach { f -> Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).clickable { guardar { m -> m[destino].f.add(f.r) } }) { FotoAlbum(vm, f.r, Modifier.size(72.dp)) } }
            }
        }
    }
    editar?.let { f ->
        DialogoEncuadre(vm, f, onListo = { x -> onGuardar(r.copy(fotos = r.fotos.map { if (it.r == f.r) x else it })); editar = null; onCambio() }, onCancelar = { editar = null })
    }
}

/** Una página mientras se cambia: su diseño, sus fotos y su tamaño, más lo demás que lleva (x: fondo, estilo, texto, adorno). */
internal class PM(var ly: String = "UNA", val f: MutableList<String> = mutableListOf(), var t: Int = 100, var x: PagAlb = PagAlb())

private val FONDO_TXT = mapOf("" to R.string.alb_pg_del_album, "blanco" to R.string.alb_fo_blanco, "crema" to R.string.alb_fo_crema, "kraft" to R.string.alb_fo_kraft,
    "salvia" to R.string.alb_fo_salvia, "cielo" to R.string.alb_fo_cielo, "rosa" to R.string.alb_fo_rosa, "noche" to R.string.alb_fo_noche, "lacre" to R.string.alb_fo_lacre)
private val ESTILO_TXT = mapOf("" to R.string.alb_pg_del_album, "borde" to R.string.alb_es_borde, "polaroid" to R.string.alb_es_polaroid, "redonda" to R.string.alb_es_redonda,
    "sombra" to R.string.alb_es_sombra, "esquinas" to R.string.alb_es_esquinas, "cinta" to R.string.alb_es_cinta)
private val ADORNO_TXT = mapOf("" to R.string.alb_ad_ninguno, "sello" to R.string.alb_ad_sello, "montana" to R.string.alb_ad_montana, "brujula" to R.string.alb_ad_brujula,
    "ramita" to R.string.alb_ad_ramita, "sol" to R.string.alb_ad_sol, "corazon" to R.string.alb_ad_corazon)

/** Fondo, estilo de las fotos, inclinadas, texto y adorno de una página (igual que la web: extrasPanel en 67-album.js). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtrasPagina(p: PagAlb, abierta: Boolean, onAbrir: () -> Unit, onCambio: ((PagAlb) -> PagAlb) -> Unit, onTodas: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    TextButton(onClick = onAbrir) {
        Icon(Icons.Filled.Palette, null, Modifier.size(18.dp)); Text(stringResource(R.string.alb_pg_extra), Modifier.padding(start = 8.dp).weight(1f, fill = false))
        Icon(if (abierta) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, Modifier.size(18.dp))
    }
    if (!abierta) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.alb_pg_fondo), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PagAlb.FONDOS.forEach { (k, c) ->
                val sel = p.fo == k; val nombre = stringResource(FONDO_TXT.getValue(k))
                Box(Modifier.size(44.dp).clip(CircleShape).border(2.dp, if (sel) cs.primary else Color.Transparent, CircleShape).padding(5.dp).clip(CircleShape)
                    .background(Color(c)).border(1.dp, Color.Black.copy(alpha = .18f), CircleShape)
                    .clickable { onCambio { it.copy(fo = k) } }.semantics { contentDescription = nombre; selected = sel; role = Role.RadioButton },
                    contentAlignment = Alignment.Center) { if (k.isEmpty()) Text("A", style = MaterialTheme.typography.labelMedium, color = Color(0xFF6B5F52)) }
            }
        }
        Text(stringResource(R.string.alb_pg_estilo), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PagAlb.ESTILOS.forEach { k -> FilterChip(p.es == k, { onCambio { it.copy(es = k) } }, { Text(stringResource(ESTILO_TXT.getValue(k))) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onCambio { it.copy(inc = !it.inc) } }) {
            Checkbox(p.inc, { v -> onCambio { it.copy(inc = v) } }); Text(stringResource(R.string.alb_pg_inclinadas), style = MaterialTheme.typography.bodyMedium)
        }
        var tx by remember(p.tx) { mutableStateOf(p.tx) }
        OutlinedTextField(tx, { tx = it.take(160) }, Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused && tx.trim() != p.tx) onCambio { x -> x.copy(tx = tx.trim()) } },
            label = { Text(stringResource(R.string.alb_pg_texto)) }, placeholder = { Text(stringResource(R.string.alb_pg_texto_ph)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (tx.trim() != p.tx) onCambio { x -> x.copy(tx = tx.trim()) } }))
        Text(stringResource(R.string.alb_pg_adorno), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PagAlb.ADORNOS.forEach { k -> FilterChip(p.ad == k, { onCambio { it.copy(ad = k) } }, { Text(stringResource(ADORNO_TXT.getValue(k))) }) }
        }
        OutlinedButton(onClick = onTodas) { Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Text(stringResource(R.string.alb_pg_todas), Modifier.padding(start = 6.dp)) }
    }
}

@Composable
private fun Mini(icono: androidx.compose.ui.graphics.vector.ImageVector, desc: Int, activo: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = activo, modifier = Modifier.size(40.dp)) { Icon(icono, stringResource(desc), Modifier.size(18.dp)) }
}
