package com.rutaalacima.app.ui.vision

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.ui.components.rutaViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.text.Normalizer

/**
 * Inventario de cimas conquistadas (Brújula): los logros personales, profesionales, relacionales o espirituales,
 * con su evidencia, obstáculos, lo aprendido, quién contribuyó, qué conservar y las capacidades y estrategias.
 * «Lo que me sirve de nuevo» compara las experiencias. Cada cima es una respuesta del cuaderno «conquistas»
 * con clave conq#<id> y su valor en JSON ({t, a, an, ev, ob, ap, qu, co, es, c}), igual que en la web y en iPhone.
 */
data class CimaConquistada(val id: String, val campos: Map<String, String>, val creada: Long) {
    operator fun get(k: String) = campos[k].orEmpty()
}

class CimasConquistadasViewModel(private val c: AppContainer) : ViewModel() {
    val cimas: StateFlow<List<CimaConquistada>> = c.respuestas.observar(WB).map { r ->
        r.filterKeys { it.startsWith("conq#") }.mapNotNull { (k, v) ->
            runCatching {
                val o = Json.parseToJsonElement(v).jsonObject
                val campos = o.filterKeys { it != "c" }.mapValues { it.value.jsonPrimitive.contentOrNull.orEmpty() }
                CimaConquistada(k.removePrefix("conq#"), campos, o["c"]?.jsonPrimitive?.longOrNull ?: 0L)
            }.getOrNull()?.takeIf { it["t"].isNotBlank() }
        }.sortedWith(compareByDescending<CimaConquistada> { it["an"].toIntOrNull() ?: 0 }.thenByDescending { it.creada })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun guardar(id: String?, campos: Map<String, String>, creada: Long?) = viewModelScope.launch {
        val clave = id ?: System.currentTimeMillis().toString()
        val o = buildJsonObject {
            campos.forEach { (k, v) -> if (v.isNotBlank() || k in listOf("t", "a", "an")) put(k, v.trim()) }
            put("c", JsonPrimitive(creada ?: System.currentTimeMillis()))
        }
        c.respuestas.guardar(WB, "conq#$clave", o.toString())
    }
    fun borrar(id: String) = viewModelScope.launch { c.respuestas.guardar(WB, "conq#$id", "") }
    companion object { const val WB = "conquistas" }
}

private val AMBITOS = listOf("PERSONAL" to R.string.cq_amb_personal, "PROFESIONAL" to R.string.cq_amb_profesional,
    "RELACIONAL" to R.string.cq_amb_relacional, "ESPIRITUAL" to R.string.cq_amb_espiritual)
private val CAMPOS = listOf(Triple("ev", R.string.cq_ev, R.string.cq_ev_ph), Triple("ob", R.string.cq_ob, R.string.cq_ob_ph),
    Triple("ap", R.string.cq_ap, R.string.cq_ap_ph), Triple("qu", R.string.cq_qu, R.string.cq_qu_ph),
    Triple("co", R.string.cq_co, R.string.cq_co_ph), Triple("es", R.string.cq_es, R.string.cq_es_ph))
private val OroCq = Color(0xFFC9973B)

/** Separa una lista escrita a mano ("constancia, pedir ayuda; madrugar") en sus partes. */
private fun partes(t: String) = t.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }
private fun norma(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ")
/** Cuántas cimas comparten cada capacidad (o cada apoyo), de la más repetida a la menos. */
private fun contar(cimas: List<CimaConquistada>, campo: String): List<Pair<String, List<String>>> {
    val m = linkedMapOf<String, Pair<String, MutableList<String>>>()
    cimas.forEach { c -> partes(c[campo]).distinctBy(::norma).forEach { p -> m.getOrPut(norma(p)) { p to mutableListOf() }.second.add(c["t"]) } }
    return m.values.map { (t, l) -> t.replaceFirstChar { it.uppercase() } to l.toList() }
        .sortedWith(compareByDescending<Pair<String, List<String>>> { it.second.size }.thenBy { it.first.lowercase() })
}

/** Botón de la barra de la Brújula que abre el inventario. */
@Composable
internal fun CimasConquistadasAccion(onAbrir: () -> Unit) {
    val etiqueta = stringResource(R.string.cq_boton)
    IconButton(onClick = onAbrir, modifier = Modifier.semantics { contentDescription = etiqueta }) { Icon(Icons.Outlined.Flag, null) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CimasConquistadasHoja(onCerrar: () -> Unit) {
    val vm = rutaViewModel { CimasConquistadasViewModel(it) }
    val cimas by vm.cimas.collectAsStateWithLifecycle()
    val estado = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme; val ty = MaterialTheme.typography
    var vista by rememberSaveable { mutableStateOf(0) }
    var filtro by rememberSaveable { mutableStateOf("") }
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }
    var borrar by rememberSaveable { mutableStateOf<String?>(null) }
    /** null = la lista; "" = una cima nueva; un id = editar esa cima */
    var editando by rememberSaveable { mutableStateOf<String?>(null) }

    @Composable fun Bandera(tam: Int = 36) {
        Box(Modifier.size(tam.dp).clip(CircleShape).background(OroCq.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Flag, null, Modifier.size((tam / 2).dp), tint = cs.primary)
        }
    }
    @Composable fun Bloque(titulo: String, sub: String? = null, fondo: Color = Color.Transparent, contenido: @Composable () -> Unit) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(fondo)
            .border(1.dp, if (fondo == Color.Transparent) cs.outlineVariant else Color.Transparent, RoundedCornerShape(16.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = ty.titleSmall)
            if (sub != null) Text(sub, style = ty.bodySmall, color = cs.onSurfaceVariant)
            contenido()
        }
    }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = estado, containerColor = cs.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(cs.primary.copy(alpha = .1f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Flag, null, tint = cs.primary)
                }
                Column { Text(stringResource(R.string.cq_titulo), style = ty.titleLarge); Text(stringResource(R.string.cq_sub), style = ty.bodySmall, color = cs.onSurfaceVariant) }
            }
            val ed = editando
            if (ed != null) {
                FormCima(cimas.firstOrNull { it.id == ed }, onGuardar = { campos ->
                    val antes = cimas.firstOrNull { it.id == ed }
                    vm.guardar(antes?.id, campos, antes?.creada)
                    editando = null; vista = 0
                }, onCancelar = { editando = null })
                return@Column
            }
            Text(stringResource(R.string.cq_intro), style = ty.bodyMedium, fontStyle = FontStyle.Italic, color = cs.onSurfaceVariant)
            if (cimas.isEmpty()) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(OroCq.copy(alpha = .12f)).padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Bandera(44)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cq_vacio_t), style = ty.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.cq_vacio_d), style = ty.bodyMedium)
                    }
                }
            } else {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(stringResource(R.string.cq_tab_lista_n, cimas.size), stringResource(R.string.cq_tab_comparar)).forEachIndexed { i, t ->
                        SegmentedButton(selected = vista == i, onClick = { vista = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(t, maxLines = 2) }
                    }
                }
            }
            if (cimas.isNotEmpty() && vista == 1) {
                if (cimas.size < 2) Text(stringResource(R.string.cq_aviso_dos), style = ty.bodySmall, color = cs.onSurfaceVariant)
                @Composable fun Cuenta(lista: List<Pair<String, List<String>>>, vacio: String) {
                    if (lista.isEmpty()) Text(vacio, style = ty.bodySmall, color = cs.onSurfaceVariant)
                    lista.take(12).forEachIndexed { i, (t, de) ->
                        if (i > 0) HorizontalDivider(color = cs.outlineVariant)
                        val repite = de.size > 1
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(t, style = ty.bodyMedium, fontWeight = if (repite) FontWeight.SemiBold else null, modifier = Modifier.weight(1f))
                            Text(if (de.size == 1) stringResource(R.string.cq_una_cima) else stringResource(R.string.cq_n_cimas, de.size),
                                style = ty.labelMedium, color = if (repite) cs.primary else cs.onSurfaceVariant, fontWeight = if (repite) FontWeight.SemiBold else null)
                        }
                    }
                }
                Bloque(stringResource(R.string.cq_caps_t), stringResource(R.string.cq_caps_d)) { Cuenta(contar(cimas, "es"), stringResource(R.string.cq_caps_vacio)) }
                Bloque(stringResource(R.string.cq_apoyos_t), stringResource(R.string.cq_apoyos_d)) { Cuenta(contar(cimas, "qu"), stringResource(R.string.cq_apoyos_vacio)) }
                Bloque(stringResource(R.string.cq_dif_t), fondo = OroCq.copy(alpha = .10f)) {
                    listOf(R.string.cq_dif_1, R.string.cq_dif_2, R.string.cq_dif_3).forEachIndexed { i, p ->
                        Text("${i + 1}. ${stringResource(p)}", style = ty.bodyLarge)
                    }
                    Text(stringResource(R.string.cq_dif_nota), style = ty.bodySmall, color = cs.onSurfaceVariant)
                    cimas.filter { it["ob"].isNotBlank() || it["ap"].isNotBlank() || it["es"].isNotBlank() || it["qu"].isNotBlank() }.forEach { c ->
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(12.dp)).background(cs.surface).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(listOf(c["t"], c["an"]).filter { it.isNotBlank() }.joinToString(" · "), style = ty.titleSmall)
                            listOf("ob" to R.string.cq_r_dificil, "es" to R.string.cq_r_como, "qu" to R.string.cq_r_apoyo, "ap" to R.string.cq_r_aprendiste)
                                .filter { c[it.first].isNotBlank() }.forEach { (k, etq) ->
                                    Column { Text(stringResource(etq), style = ty.labelSmall, color = cs.onSurfaceVariant); Text(c[k], style = ty.bodyMedium) }
                                }
                        }
                    }
                }
            } else {
                if (cimas.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val chip = @Composable { valor: String, texto: String ->
                            FilterChip(selected = filtro == valor, onClick = { filtro = valor }, label = { Text(texto) },
                                leadingIcon = if (filtro == valor) ({ Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }) else null,
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = cs.primary.copy(alpha = .14f), selectedLabelColor = cs.primary))
                        }
                        chip("", stringResource(R.string.cq_todas))
                        AMBITOS.forEach { (a, n) -> val k = cimas.count { it["a"] == a }; if (k > 0) chip(a, "${stringResource(n)} · $k") }
                    }
                    cimas.filter { filtro.isEmpty() || it["a"] == filtro }.forEach { c ->
                        val abiertaEsta = abierta == c.id
                        Column(Modifier.fillMaxWidth().border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { abierta = if (abiertaEsta) null else c.id; borrar = null }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Bandera()
                                Column(Modifier.weight(1f)) {
                                    Text(c["t"], style = ty.titleSmall)
                                    val sub = listOf(AMBITOS.firstOrNull { it.first == c["a"] }?.let { stringResource(it.second) }.orEmpty(), c["an"]).filter { it.isNotBlank() }
                                    if (sub.isNotEmpty()) Text(sub.joinToString(" · "), style = ty.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Icon(if (abiertaEsta) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = cs.onSurfaceVariant)
                            }
                            AnimatedVisibility(abiertaEsta) {
                                Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val llenos = CAMPOS.filter { c[it.first].isNotBlank() }
                                    if (llenos.isEmpty()) Text(stringResource(R.string.cq_sin_detalles), style = ty.bodySmall, color = cs.onSurfaceVariant)
                                    llenos.forEach { (k, n, _) ->
                                        Column { Text(stringResource(n), style = ty.labelMedium, color = cs.onSurfaceVariant); Text(c[k], style = ty.bodyMedium) }
                                    }
                                    if (borrar == c.id) {
                                        Text(stringResource(R.string.cq_borrar_seguro), style = ty.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { vm.borrar(c.id); borrar = null; abierta = null }) { Text(stringResource(R.string.cq_si_borrar)) }
                                            TextButton(onClick = { borrar = null }) { Text(stringResource(R.string.cancelar)) }
                                        }
                                    } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { editando = c.id }) { Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.editar)) }
                                        OutlinedButton(onClick = { borrar = c.id }) { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.borrar)) }
                                    }
                                }
                            }
                        }
                    }
                }
                Button(onClick = { editando = "" }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.cq_nueva)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormCima(c: CimaConquistada?, onGuardar: (Map<String, String>) -> Unit, onCancelar: () -> Unit) {
    val cs = MaterialTheme.colorScheme; val ty = MaterialTheme.typography
    val claves = listOf("t", "a", "an") + CAMPOS.map { it.first }
    var v by rememberSaveable(c?.id) { mutableStateOf(claves.associateWith { c?.get(it).orEmpty() }) }
    var error by remember { mutableStateOf<Int?>(null) }
    fun poner(k: String, s: String) { v = v + (k to s); error = null }
    Text(stringResource(if (c != null) R.string.cq_editar_t else R.string.cq_nueva_t), style = ty.titleMedium)
    OutlinedTextField(v["t"].orEmpty(), { poner("t", it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cq_que)) },
        placeholder = { Text(stringResource(R.string.cq_que_ph)) }, isError = error == R.string.cq_falta_titulo,
        supportingText = if (error == R.string.cq_falta_titulo) ({ Text(stringResource(R.string.cq_falta_titulo)) }) else null)
    Text(stringResource(R.string.cq_ambito), style = ty.labelMedium, color = cs.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AMBITOS.forEach { (a, n) ->
            val sel = v["a"] == a
            FilterChip(selected = sel, onClick = { poner("a", if (sel) "" else a) }, label = { Text(stringResource(n)) },
                leadingIcon = if (sel) ({ Icon(Icons.Filled.Check, null, Modifier.size(16.dp)) }) else null,
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = cs.primary.copy(alpha = .14f), selectedLabelColor = cs.primary))
        }
    }
    OutlinedTextField(v["an"].orEmpty(), { s -> poner("an", s.filter(Char::isDigit).take(4)) }, Modifier.width(160.dp),
        label = { Text(stringResource(R.string.cq_anio)) }, placeholder = { Text("${java.time.Year.now().value}") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = error == R.string.cq_falta_anio,
        supportingText = if (error == R.string.cq_falta_anio) ({ Text(stringResource(R.string.cq_falta_anio)) }) else null)
    CAMPOS.forEach { (k, n, ph) ->
        OutlinedTextField(v[k].orEmpty(), { poner(k, it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(n)) },
            placeholder = { Text(stringResource(ph)) }, minLines = 2)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
            val an = v["an"].orEmpty()
            when {
                v["t"].orEmpty().isBlank() -> error = R.string.cq_falta_titulo
                an.isNotEmpty() && an.length != 4 -> error = R.string.cq_falta_anio
                else -> onGuardar(v)
            }
        }) { Text(stringResource(R.string.cq_guardar)) }
        TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
    }
}
