package com.rutaalacima.app.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.rutaalacima.app.R
import com.rutaalacima.app.data.vision.SincroBrujula
import com.rutaalacima.app.domain.model.Mandala

/**
 * Sub-metas una por una (igual que la web): cada una con su número de paso en la Brújula, su casilla de ganado y quitar;
 * abajo, agregar. Con Brújula, las 8 primeras son los pasos 1 a 8; desde la 9 se quedan solo en Metas.
 */
@Composable
internal fun SubMetasEditor(
    valor: String,
    onCambio: (String) -> Unit,
    casillaId: Long?,
    mandala: Map<String, String>,
    onGanado: (Int) -> Unit,
    /** Una sub-meta salió de la lista (y las de abajo subieron un número): su plan de acción se acomoda. */
    onQuitada: (Int) -> Unit = {},
    /** Fechas de inicio y fin de cada sub-meta (por su línea); null = sin ícono de fechas (por ejemplo, una meta aún sin guardar). */
    fechas: Map<Int, FechasSub.Rango>? = null,
    sugerido: FechasSub.Rango = FechasSub.Rango(null, null),
    onFecha: (Int, FechasSub.Rango) -> Unit = { _, _ -> },
    /** Lo que va debajo de cada sub-meta en su tarjeta (los pasos de su plan, cuando está abierto). */
    debajo: (@Composable (Int) -> Unit)? = null,
    /** Lo que va en la misma fila, antes de las fechas (el chip «Plan 1/3»). */
    enFila: (@Composable (Int) -> Unit)? = null,
    /** Las ganadas que no son pasos de la Brújula (desde la 9, o sin Brújula), para que todas se marquen igual. */
    ganadasExtra: Set<Int>? = null,
    onGanadaExtra: (Int) -> Unit = {},
    /** Sin el título de arriba (cuando ya va dentro de su propia tarjeta). */
    conTitulo: Boolean = true,
) {
    val ls = SincroBrujula.lineas(valor)
    val enBrujula = casillaId != null
    var nueva by remember { mutableStateOf("") }
    fun poner(i: Int, t: String) {
        val x = ls.toMutableList(); while (x.size <= i) x.add("")
        x[i] = t
        val sale = t.isBlank() && (!enBrujula || i >= SincroBrujula.PASOS)
        if (sale) x.removeAt(i)
        onCambio(SincroBrujula.unir(x))
        if (sale) onQuitada(i)
    }
    fun agregar() {
        val t = nueva.trim(); if (t.isEmpty()) return
        var i = if (enBrujula) ls.take(SincroBrujula.PASOS).indexOfFirst { it.isBlank() } else -1
        if (enBrujula && i < 0 && ls.size < SincroBrujula.PASOS) i = ls.size
        if (i < 0) i = maxOf(ls.size, if (enBrujula) SincroBrujula.PASOS else 0)
        poner(i, t); nueva = ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (conTitulo) Text(stringResource(R.string.submetas_titulo), style = MaterialTheme.typography.labelLarge)
        ls.forEachIndexed { i, t ->
            if (t.isBlank()) return@forEachIndexed
            val paso = enBrujula && i < SincroBrujula.PASOS
            val ganado = if (paso) casillaId != null && !mandala[Mandala.claveHecho(casillaId, i)].isNullOrBlank() else ganadasExtra?.contains(i) == true
            Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = if (ganado) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface) {
                val rango = fechas?.get(i) ?: FechasSub.Rango(null, null)
                Column {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Todas iguales: su número, que se vuelve ✓ al ganarla (las 8 primeras son los pasos de la Brújula)
                    val puede = paso || ganadasExtra != null
                    Box(Modifier.padding(4.dp).size(40.dp).clip(CircleShape).then(if (puede) Modifier.clickable { if (paso) onGanado(i) else onGanadaExtra(i) } else Modifier)
                        .semantics { contentDescription = "${i + 1}. $t"; selected = ganado }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (ganado) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .border(1.5.dp, if (ganado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                            if (ganado) Icon(Icons.Filled.Check, stringResource(R.string.submeta_ganado), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
                            else Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextField(t, { poner(i, it) }, Modifier.weight(1f), singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDecoration = if (ganado) androidx.compose.ui.text.style.TextDecoration.LineThrough else null),
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent))
                    enFila?.invoke(i)
                    if (fechas != null) BotonFechaSub(t, rango, sugerido) { onFecha(i, it) }
                    IconButton(onClick = { poner(i, "") }) { Icon(Icons.Filled.Close, stringResource(R.string.submeta_quitar), Modifier.size(18.dp)) }
                }
                FechasSub.texto(rango)?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = if (paso) 52.dp else 16.dp, bottom = 8.dp))
                }
                debajo?.invoke(i)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(nueva, { nueva = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(stringResource(R.string.submeta_nueva)) },
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { agregar() }),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done))
            FilledTonalButton(onClick = { agregar() }, enabled = nueva.isNotBlank()) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.submeta_agregar), Modifier.padding(start = 4.dp))
            }
        }
        if (enBrujula) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Explore, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.submeta_sincro), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Un paso del plan de acción de una meta: texto, si ya se hizo y [s], la sub-meta a la que pertenece (su línea); null = toda la meta. */
internal data class PasoPlan(val t: String, val h: Boolean, val s: Int? = null)

/** Plan de acción de cada meta del año (igual que la web): respuesta "plan:a:<id>" del libro "metas", con [{t, h}]. */
internal object PlanMeta {
    const val WB = "metas"
    fun clave(id: Long) = "plan:a:$id"
    fun leer(v: String?): List<PasoPlan> = runCatching {
        val a = org.json.JSONArray(v.orEmpty().ifBlank { "[]" })
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { o -> o.optString("t").takeIf { it.isNotBlank() }?.let {
            PasoPlan(it, o.optBoolean("h"), if (o.has("s") && !o.isNull("s")) o.optInt("s") else null) } } }
    }.getOrDefault(emptyList())
    fun escribir(ps: List<PasoPlan>): String = if (ps.isEmpty()) "" else org.json.JSONArray().apply {
        ps.forEach { put(org.json.JSONObject().put("t", it.t).put("h", it.h).apply { it.s?.let { s -> put("s", s) } }) }
    }.toString()
    /** Al quitar la sub-meta [i]: sus pasos quedan para toda la meta y los de las de abajo suben un número (igual que la web). */
    fun quitarSub(ps: List<PasoPlan>, i: Int): List<PasoPlan> = ps.map { p -> when { p.s == null -> p; p.s == i -> p.copy(s = null); p.s > i -> p.copy(s = p.s - 1); else -> p } }
}

/** El plan de acción de una meta: un plan por cada sub-meta (y aparte los pasos de toda la meta), cada paso con su casilla,
 *  editar, cambiar de sub-meta y quitar. Igual que planMetaHtml en la web. [subMetas]: las líneas de las sub-metas (con vacías). */
@Composable
internal fun PlanMetaEditor(pasos: List<PasoPlan>, onCambio: (List<PasoPlan>) -> Unit, subMetas: List<String> = emptyList()) {
    val hechos = pasos.count { it.h }
    val subs = subMetas.withIndex().filter { it.value.isNotBlank() }
    fun valido(s: Int?) = s != null && subs.any { it.index == s }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.plan_accion) + if (pasos.isNotEmpty()) " · " + stringResource(R.string.plan_hechos, hechos, pasos.size) else "",
            style = MaterialTheme.typography.labelLarge)
        if (pasos.isNotEmpty()) androidx.compose.material3.LinearProgressIndicator(progress = { hechos.toFloat() / pasos.size }, modifier = Modifier.fillMaxWidth())
        else Text(stringResource(R.string.plan_vacio), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val conIndice = pasos.withIndex().toList()
        if (subs.isEmpty()) {
            conIndice.forEach { (i, p) -> FilaPaso(pasos, i, p, subs, onCambio) }
            NuevoPaso(stringResource(R.string.nuevo_paso)) { t -> onCambio(pasos + PasoPlan(t, false)) }
        } else {
            Text(stringResource(R.string.plan_por_submeta), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            subs.forEach { (i, t) ->
                val lista = conIndice.filter { it.value.s == i }
                GrupoPlan("${i + 1}", t, lista.count { it.value.h }, lista.size)
                lista.forEach { (k, p) -> FilaPaso(pasos, k, p, subs, onCambio) }
                NuevoPaso(stringResource(R.string.nuevo_paso)) { x -> onCambio(pasos + PasoPlan(x, false, i)) }
            }
            val generales = conIndice.filter { !valido(it.value.s) }
            if (generales.isNotEmpty()) {
                GrupoPlan("·", stringResource(R.string.plan_toda_meta), generales.count { it.value.h }, generales.size)
                generales.forEach { (k, p) -> FilaPaso(pasos, k, p, subs, onCambio) }
                NuevoPaso(stringResource(R.string.nuevo_paso)) { x -> onCambio(pasos + PasoPlan(x, false)) }
            }
        }
    }
}

@Composable
private fun GrupoPlan(num: String, titulo: String, hechos: Int, total: Int) {
    Column(Modifier.padding(top = 10.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = androidx.compose.foundation.shape.CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(26.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(num, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
            }
            Text(titulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Text(if (total > 0) stringResource(R.string.plan_hechos, hechos, total) else stringResource(R.string.plan_sin_pasos),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (total > 0) androidx.compose.material3.LinearProgressIndicator(progress = { hechos.toFloat() / total }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FilaPaso(pasos: List<PasoPlan>, i: Int, p: PasoPlan, subs: List<IndexedValue<String>>, onCambio: (List<PasoPlan>) -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = if (p.h) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledIconToggleButton(checked = p.h, onCheckedChange = { si -> onCambio(pasos.toMutableList().also { it[i] = p.copy(h = si) }) }) {
                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                }
                // El texto se edita aquí y se guarda al salir del campo (o con Listo), sin saltos del cursor
                var t by remember(i, p.t) { mutableStateOf(p.t) }
                fun guardarTexto() { if (t.trim() != p.t) onCambio(pasos.toMutableList().also { l -> if (t.isBlank()) l.removeAt(i) else l[i] = p.copy(t = t.trim()) }) }
                TextField(t, { t = it }, Modifier.weight(1f).onFocusChanged { if (!it.isFocused) guardarTexto() }, singleLine = true,
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { guardarTexto() }),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent))
                IconButton(onClick = { onCambio(pasos.toMutableList().also { it.removeAt(i) }) }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.eliminar_paso), Modifier.size(18.dp))
                }
            }
            // ¿De qué sub-meta es este paso?
            if (subs.isNotEmpty()) {
                var abierto by remember { mutableStateOf(false) }
                val actual = subs.firstOrNull { it.index == p.s }
                Box(Modifier.padding(start = 52.dp, bottom = 6.dp)) {
                    androidx.compose.material3.AssistChip(onClick = { abierto = true },
                        label = { Text(actual?.let { "${it.index + 1}. ${it.value}" } ?: stringResource(R.string.plan_toda_meta), maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp)) })
                    androidx.compose.material3.DropdownMenu(abierto, { abierto = false }) {
                        androidx.compose.material3.DropdownMenuItem(text = { Text(stringResource(R.string.plan_toda_meta)) },
                            onClick = { abierto = false; onCambio(pasos.toMutableList().also { it[i] = p.copy(s = null) }) })
                        subs.forEach { (k, x) ->
                            androidx.compose.material3.DropdownMenuItem(text = { Text("${k + 1}. $x", maxLines = 2) },
                                onClick = { abierto = false; onCambio(pasos.toMutableList().also { it[i] = p.copy(s = k) }) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NuevoPaso(placeholder: String, onAgregar: (String) -> Unit) {
    var nuevo by remember { mutableStateOf("") }
    fun agregar() { val t = nuevo.trim(); if (t.isNotEmpty()) { onAgregar(t.take(200)); nuevo = "" } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(nuevo, { nuevo = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(placeholder) },
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { agregar() }),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done))
        FilledTonalButton(onClick = { agregar() }, enabled = nuevo.isNotBlank()) {
            Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Text(stringResource(R.string.submeta_agregar), Modifier.padding(start = 4.dp))
        }
    }
}


/** El chip del plan en la fila de la sub-meta: «Plan 1/3 ▾»; al tocarlo se abren sus pasos debajo. [sub] null = toda la meta. */
@Composable
internal fun ChipPlan(pasos: List<PasoPlan>, sub: Int?, subMetas: List<String>, abierto: Boolean, onAbrir: () -> Unit) {
    val lista = pasosDe(pasos, sub, subMetas); val h = lista.count { it.value.h }
    androidx.compose.material3.FilterChip(selected = abierto, onClick = onAbrir,
        label = { Text(if (lista.isEmpty()) stringResource(R.string.plan_corto) else "${stringResource(R.string.plan_corto)} $h/${lista.size}", maxLines = 1) },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(16.dp)) },
        trailingIcon = { Icon(if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(16.dp)) })
}

private fun pasosDe(pasos: List<PasoPlan>, sub: Int?, subMetas: List<String>): List<IndexedValue<PasoPlan>> {
    val subs = subMetas.withIndex().filter { it.value.isNotBlank() }
    fun valido(s: Int?) = s != null && subs.any { it.index == s }
    return pasos.withIndex().filter { if (sub == null) !valido(it.value.s) else it.value.s == sub }
}

/** Los pasos del plan de una sub-meta (abiertos debajo de su fila): marcar, editar, quitar y agregar ahí mismo. */
@Composable
internal fun PasosDeSubMeta(pasos: List<PasoPlan>, sub: Int?, subMetas: List<String>, onCambio: (List<PasoPlan>) -> Unit) {
    val subs = subMetas.withIndex().filter { it.value.isNotBlank() }
    Column(Modifier.padding(start = 12.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        pasosDe(pasos, sub, subMetas).forEach { (k, p) -> FilaPaso(pasos, k, p, if (sub == null) subs else emptyList(), onCambio) }
        NuevoPaso(stringResource(R.string.nuevo_paso)) { x -> onCambio(pasos + PasoPlan(x, false, sub)) }
    }
}
