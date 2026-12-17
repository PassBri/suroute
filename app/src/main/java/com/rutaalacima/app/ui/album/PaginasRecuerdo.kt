package com.rutaalacima.app.ui.album

import androidx.compose.foundation.BorderStroke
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
    fun guardar(cambio: (MutableList<MutableList<String>>, MutableList<String>, MutableList<Int>) -> Unit) {
        val fs = ps.map { it.f.toMutableList() }.toMutableList(); val ls = ps.map { it.ly }.toMutableList(); val ts = ps.map { it.t }.toMutableList()
        cambio(fs, ls, ts)
        val nuevas = fs.indices.map { i -> PagAlb(ls[i].let { ly -> if (fs[i].size > PagAlb.cupo(ly)) PagAlb.paraN(fs[i].size) else ly }, fs[i], ts[i]) }
            .filterIndexed { i, p -> p.f.isNotEmpty() || i == fs.size - 1 }
        onGuardar(r.copy(pg = nuevas)); onCambio()
    }
    val puestas = ps.flatMap { it.f }.toSet()
    val sueltas = r.fotos.filter { it.r !in exf && it.r !in puestas }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.alb_pg_titulo), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.alb_pg_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ps.forEachIndexed { pi, p ->
            val cupo = PagAlb.cupo(p.ly)
            OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                border = BorderStroke(if (pagSel == pi) 2.dp else 1.dp, if (pagSel == pi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.alb_ed_pagina, pi + 1), style = MaterialTheme.typography.titleSmall)
                        Text("  ${p.f.size}/$cupo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconButton(onClick = { guardar { f, l, t -> f.add(pi - 1, f.removeAt(pi)); l.add(pi - 1, l.removeAt(pi)); t.add(pi - 1, t.removeAt(pi)) } }, enabled = pi > 0) { Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.alb_pg_subir)) }
                        IconButton(onClick = { guardar { f, l, t -> f.add(pi + 1, f.removeAt(pi)); l.add(pi + 1, l.removeAt(pi)); t.add(pi + 1, t.removeAt(pi)) } }, enabled = pi < ps.size - 1) { Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.alb_pg_bajar)) }
                        IconButton(onClick = { guardar { f, l, t -> f.removeAt(pi); l.removeAt(pi); t.removeAt(pi); if (f.isEmpty()) { f.add(mutableListOf()); l.add("UNA"); t.add(100) } } }) { Icon(Icons.Filled.Delete, stringResource(R.string.alb_pg_quitar)) }
                    }
                    // El diseño de la página
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PagAlb.CUPO.keys.forEach { ly -> FilterChip(p.ly == ly, { guardar { _, l, _ -> l[pi] = ly } }, { Text(stringResource(NOMBRES.getValue(ly))) }) }
                    }
                    // Sus fotos: mover dentro de la página o a otra, recortar y quitar
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        p.f.forEachIndexed { j, ruta ->
                            Column(Modifier.width(132.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))) {
                                FotoAlbum(vm, ruta, Modifier.fillMaxWidth().size(132.dp, 96.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Mini(Icons.AutoMirrored.Filled.ArrowBack, R.string.alb_pg_antes, j > 0) { guardar { f, _, _ -> f[pi].add(j - 1, f[pi].removeAt(j)) } }
                                    Mini(Icons.AutoMirrored.Filled.ArrowForward, R.string.alb_pg_despues, j < p.f.size - 1) { guardar { f, _, _ -> f[pi].add(j + 1, f[pi].removeAt(j)) } }
                                    Mini(Icons.Filled.KeyboardArrowUp, R.string.alb_pg_a_anterior, pi > 0) { guardar { f, _, _ -> f[pi - 1].add(f[pi].removeAt(j)) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Mini(Icons.Filled.KeyboardArrowDown, R.string.alb_pg_a_siguiente, true) { guardar { f, l, t -> val x = f[pi].removeAt(j); if (pi + 1 >= f.size) { f.add(mutableListOf()); l.add("UNA"); t.add(100) }; f[pi + 1].add(0, x) } }
                                    Mini(Icons.Filled.Crop, R.string.alb_pg_recortar, true) { editar = r.fotos.firstOrNull { it.r == ruta } }
                                    Mini(Icons.Filled.Close, R.string.alb_pg_sacar, true) { guardar { f, _, _ -> f[pi].removeAt(j) } }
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
                    if (p.f.size > cupo) Text(stringResource(R.string.alb_pg_sobran, cupo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    // El tamaño de las fotos (se guarda al soltar)
                    if (p.f.isNotEmpty()) {
                        var t by remember(r, pi) { mutableFloatStateOf(p.t.toFloat()) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.alb_pg_tamano), style = MaterialTheme.typography.labelMedium)
                            Slider(t, { t = it }, Modifier.weight(1f).padding(horizontal = 8.dp), valueRange = 60f..100f, steps = 7,
                                onValueChangeFinished = { guardar { _, _, ts -> ts[pi] = t.toInt() } })
                            Text("${t.toInt()} %", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { guardar { f, l, t -> f.add(mutableListOf()); l.add("UNA"); t.add(100) } }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.alb_pg_nueva), Modifier.padding(start = 6.dp)) }
            if (r.pg.isNotEmpty()) OutlinedButton(onClick = { onGuardar(r.copy(pg = emptyList())); onCambio() }) { Text(stringResource(R.string.alb_pg_auto)) }
        }
        // Las fotos que quedaron sin página: tocarlas las pone en la página elegida (o en la última)
        if (sueltas.isNotEmpty()) {
            val destino = (pagSel ?: ps.size - 1).coerceIn(0, ps.size - 1)
            Text(stringResource(R.string.alb_pg_sueltas, destino + 1), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sueltas.forEach { f -> Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).clickable { guardar { fs, _, _ -> fs[destino].add(f.r) } }) { FotoAlbum(vm, f.r, Modifier.size(72.dp)) } }
            }
        }
    }
    editar?.let { f ->
        DialogoEncuadre(vm, f, onListo = { x -> onGuardar(r.copy(fotos = r.fotos.map { if (it.r == f.r) x else it })); editar = null; onCambio() }, onCancelar = { editar = null })
    }
}

@Composable
private fun Mini(icono: androidx.compose.ui.graphics.vector.ImageVector, desc: Int, activo: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = activo, modifier = Modifier.size(40.dp)) { Icon(icono, stringResource(desc), Modifier.size(18.dp)) }
}
