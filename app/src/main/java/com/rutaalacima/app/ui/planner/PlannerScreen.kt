package com.rutaalacima.app.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rutaalacima.app.data.local.BalanceAnualEntity
import com.rutaalacima.app.data.local.MetaAnualEntity
import com.rutaalacima.app.data.local.PropositoEntity
import com.rutaalacima.app.domain.model.Decision
import com.rutaalacima.app.domain.model.Eje
import com.rutaalacima.app.domain.model.EstadoMeta
import com.rutaalacima.app.domain.model.Prioridad
import com.rutaalacima.app.domain.model.aniosDelPlan
import com.rutaalacima.app.ui.components.ChipSelector
import com.rutaalacima.app.ui.components.EjeChip
import com.rutaalacima.app.ui.components.EmptyState
import com.rutaalacima.app.ui.components.FechaField
import com.rutaalacima.app.ui.components.ProgressLine
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.ui.components.formatoFechaUtc
import com.rutaalacima.app.ui.components.rutaViewModel
import com.rutaalacima.app.ui.theme.asColor
import com.rutaalacima.app.R
import com.rutaalacima.app.data.vision.SincroBrujula
import com.rutaalacima.app.ui.i18n.Textos
import com.rutaalacima.app.ui.i18n.texto

// ---------------------------------------------------------------- Propósitos

@Composable
internal fun PropositosTab(vm: PlannerViewModel, bottom: androidx.compose.ui.unit.Dp, onOpen: (Long) -> Unit, onNuevo: () -> Unit) {
    val propositos by vm.propositos.collectAsStateWithLifecycle()
    var leyenda by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottom + 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.propositos_intro, propositos.size),
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { leyenda = true }) { Icon(Icons.Outlined.Info, stringResource(R.string.prioridad_abcd)) }
                }
            }
            if (propositos.isEmpty()) {
                item {
                    EmptyState(stringResource(R.string.propositos_vacio_titulo), stringResource(R.string.propositos_vacio_texto))
                }
            }
            items(propositos, key = { it.id }) { p -> PropositoCard(p) { onOpen(p.id) } }
        }
        ExtendedFloatingActionButton(
            onClick = onNuevo,
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text(stringResource(R.string.nuevo_proposito)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottom + 16.dp),
        )
    }
    if (leyenda) {
        AlertDialog(
            onDismissRequest = { leyenda = false },
            confirmButton = { TextButton(onClick = { leyenda = false }) { Text(stringResource(R.string.entendido)) } },
            title = { Text(stringResource(R.string.prioridad_abcd)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Prioridad.entries.forEach { Text("${it.clave} · " + stringResource(Textos.nivel(it)) + ": " + stringResource(Textos.descripcion(it)), style = MaterialTheme.typography.bodyMedium) }
                }
            },
        )
    }
}

@Composable
private fun PropositoCard(p: PropositoEntity, onClick: () -> Unit) {
    val prioridad = Prioridad.from(p.prioridad)
    RutaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.orden.toString().padStart(2, '0'), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.titulo, style = MaterialTheme.typography.titleMedium)
                com.rutaalacima.app.ui.components.ApodoLista("p", p.id)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrioridadBadge(prioridad)
                    Text(stringResource(R.string.n_anios, p.horizonte), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Eje.fromCodigo(p.eje)?.let { EjeChip(it) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ProgressLine(p.progreso / 100f)
        Text("${p.progreso}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PrioridadBadge(p: Prioridad) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp)).background(p.color.asColor()).padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(p.clave, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Metas anuales

@Composable
private fun SelectorAnio(anios: List<Int>, actual: Int, onSelect: (Int) -> Unit) {
    ChipSelector(
        titulo = null,
        opciones = anios,
        seleccionado = actual,
        etiqueta = { a -> stringResource(R.string.anio_n, anios.indexOf(a) + 1) + " · $a" },
        onSelect = onSelect,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MetasTab(vm: PlannerViewModel, bottom: androidx.compose.ui.unit.Dp, onAbrirMes: (Int, Int) -> Unit, onNueva: () -> Unit, anioInicial: Int? = null) {
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val todas by vm.metas.collectAsStateWithLifecycle()
    val propositos by vm.propositos.collectAsStateWithLifecycle()
    val anios = aniosDelPlan(perfil.anioInicioPlan, propositos.maxOfOrNull { it.horizonte } ?: 5)
    var anio by rememberSaveable(anioInicial) { mutableIntStateOf(anioInicial ?: -1) }
    val anioSel = if (anio in anios) anio else anios.first()
    var editando by remember { mutableStateOf<MetaAnualEntity?>(null) }
    var leyenda by remember { mutableStateOf(false) }
    val metas = todas.filter { it.anio == anioSel }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottom + 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SelectorAnio(anios, anioSel) { anio = it }
                val conBalance by remember(anioSel) { vm.mesesConBalance(anioSel) }.collectAsState(initial = emptySet())
                Text(stringResource(R.string.meses_del_anio_ayuda), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    (1..12).map { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, java.util.Locale.getDefault()) }.forEachIndexed { i, ini ->
                        val hecho = (i + 1) in conBalance
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onAbrirMes(anioSel, i + 1) }.padding(2.dp)) {
                            Text(ini, style = MaterialTheme.typography.labelSmall)
                            Box(Modifier.size(16.dp).clip(RoundedCornerShape(8.dp))
                                .background(if (hecho) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.metas_anio_intro), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { leyenda = true }) { Icon(Icons.Outlined.Info, stringResource(R.string.matriz_semaforo)) }
                }
            }
            if (metas.isEmpty()) {
                item { EmptyState(stringResource(R.string.metas_anio_vacio_titulo, anioSel), stringResource(R.string.metas_anio_vacio_texto)) }
            }
            items(metas, key = { it.id }) { m -> MetaCard(m, propositos) { editando = m } }
        }
        ExtendedFloatingActionButton(
            onClick = onNueva,
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text(stringResource(R.string.nueva_meta)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottom + 16.dp),
        )
    }

    editando?.let { meta ->
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editando = null }, sheetState = sheet,
            // Encima del teclado: el campo que se edita nunca queda tapado
            contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets.ime.union(androidx.compose.foundation.layout.WindowInsets.navigationBars) },
        ) {
            androidx.compose.runtime.LaunchedEffect(meta.id) { vm.cargarVinculo(meta) }
            val mandala by vm.mandala.collectAsState()
            val planes by vm.planes.collectAsState()
            val metasMes by vm.metasMes.collectAsState()
            // La fase del proyecto (Teoría del Viaje Transformativo), arriba de todo, igual que la web
            val fase: @Composable () -> Unit = { if (meta.id != 0L) {
                val amb = com.rutaalacima.app.domain.model.Tvt.ambMeta(meta.id)
                val dt = com.rutaalacima.app.domain.model.Tvt.leer(planes[com.rutaalacima.app.domain.model.Tvt.clave(amb)])
                val plan = PlanMeta.leer(planes[PlanMeta.clave(meta.id)])
                val ev = com.rutaalacima.app.domain.model.Tvt.evMeta(meta.titulo,
                    listOf(meta.indicador, meta.observable, meta.obstaculo, meta.subMetas).any { it.isNotBlank() }, meta.estado,
                    maxOf(meta.avance, EstadoMeta.from(meta.estado).porcentaje ?: 0), plan.size, plan.count { it.h }, meta.proximaAccion, 0, dt)
                com.rutaalacima.app.ui.ruta.PanelTvt(com.rutaalacima.app.domain.model.Tvt.estado(ev, dt), "ruta", stringResource(R.string.tvt_proyecto),
                    onPoner = { f -> vm.guardarTvt(amb, com.rutaalacima.app.domain.model.Tvt.poner(dt, f, java.time.LocalDate.now().toString())) },
                    onTexto = { k, v -> vm.guardarTvt(amb, if (k == "a") dt.copy(a = v) else dt.copy(mt = v)) })
            } }
            MetaEditor(
                plan = PlanMeta.leer(planes[PlanMeta.clave(meta.id)]), onPlan = { vm.guardarPlan(meta.id, it) },
                fechasSub = FechasSub.leer(planes[FechasSub.clave("a", meta.id)]), onFechasSub = { vm.guardarFechasSub("a", meta.id, it) },
                meses = metasMes,
                ganadas = planes["ganadas:a:${meta.id}"].orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toSet(),
                onGanadas = { vm.guardarGanadas(meta.id, it) },
                inicial = meta, fase = fase,
                propositos = propositos,
                vinculo = vm.vinculo, mandala = mandala, onGanado = { cid, i -> vm.alternarGanado(cid, i) },
                onGuardar = { vm.guardarMeta(it); editando = null },
                onEliminar = if (meta.id != 0L) ({ vm.eliminarMeta(meta); editando = null }) else null,
            )
        }
    }
    if (leyenda) {
        AlertDialog(
            onDismissRequest = { leyenda = false },
            confirmButton = { TextButton(onClick = { leyenda = false }) { Text(stringResource(R.string.entendido)) } },
            title = { Text(stringResource(R.string.matriz_semaforo)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Decision.entries.forEach { Text(stringResource(Textos.nombre(it)) + ": " + stringResource(Textos.descripcion(it)), style = MaterialTheme.typography.bodyMedium) }
                    Spacer(Modifier.height(8.dp))
                    EstadoMeta.entries.forEach {
                        Text((it.porcentaje?.let { p -> "$p%" } ?: "—") + " " + stringResource(Textos.nombre(it)) + ": " + stringResource(Textos.significado(it)), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
        )
    }
}

@Composable
private fun MetaCard(m: MetaAnualEntity, propositos: List<PropositoEntity>, onClick: () -> Unit) {
    val estado = EstadoMeta.from(m.estado)
    RutaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrioridadBadge(Prioridad.from(m.prioridad))
            Spacer(Modifier.width(8.dp))
            Text(m.titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        com.rutaalacima.app.ui.components.ApodoLista("a", m.id)
        propositos.firstOrNull { it.id == m.propositoId }?.let {
            Text(stringResource(R.string.proposito_x, it.titulo), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (m.subMetas.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            m.subMetas.lines().filter { it.isNotBlank() }.forEachIndexed { i, s ->
                Text("${'a' + i}. $s", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(estado.color.asColor()))
            Spacer(Modifier.width(6.dp))
            Text(estado.texto() + " · ${m.avance}% · " + Decision.from(m.decision).texto(), style = MaterialTheme.typography.labelLarge)
        }
        ProgressLine(m.avance / 100f, Modifier.padding(top = 6.dp), color = estado.color.asColor())
        if (m.obstaculo.isNotBlank()) Text(stringResource(R.string.obstaculo_x, m.obstaculo), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        if (m.proximaAccion.isNotBlank()) Text(stringResource(R.string.proxima_accion_x, m.proximaAccion), style = MaterialTheme.typography.bodyMedium)
        if (m.fechaInicio != null || m.fechaFin != null) {
            Text("${m.fechaInicio?.let { formatoFechaUtc(it) } ?: "—"}  →  ${m.fechaFin?.let { formatoFechaUtc(it) } ?: "—"}",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        m.fechaRevision?.let { Text(stringResource(R.string.revision_x, formatoFechaUtc(it)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MetaEditor(
    inicial: MetaAnualEntity,
    propositos: List<PropositoEntity>,
    onGuardar: (MetaAnualEntity) -> Unit,
    onEliminar: (() -> Unit)?,
    vinculo: com.rutaalacima.app.data.local.VisionCasillaEntity? = null,
    mandala: Map<String, String> = emptyMap(),
    fase: @Composable () -> Unit = {},
    onGanado: (Long, Int) -> Unit = { _, _ -> },
    plan: List<PasoPlan> = emptyList(),
    onPlan: (List<PasoPlan>) -> Unit = {},
    fechasSub: Map<Int, FechasSub.Rango> = emptyMap(),
    onFechasSub: (Map<Int, FechasSub.Rango>) -> Unit = {},
    meses: List<com.rutaalacima.app.data.local.MetaMensualEntity> = emptyList(),
    ganadas: Set<Int> = emptySet(),
    onGanadas: (Set<Int>) -> Unit = {},
) {
    var m by remember(inicial.id) { mutableStateOf(inicial) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(if (inicial.id == 0L) R.string.nueva_meta else R.string.editar_meta) + " · ${inicial.anio}", style = MaterialTheme.typography.titleLarge)
        fase()
        // Todo en tarjetas, una debajo de otra (igual que la web): la meta, sus sub-metas con su plan, el seguimiento y los meses
        TarjetaMeta(Icons.Outlined.Flag, stringResource(R.string.mc_la_meta)) {
            OutlinedTextField(m.titulo, { m = m.copy(titulo = it) }, label = { Text(stringResource(R.string.actividad_meta)) }, modifier = Modifier.fillMaxWidth())
            if (m.id != 0L) com.rutaalacima.app.ui.components.ApodoField("a", m.id)
            ChipFechas(FechasSub.Rango(m.fechaInicio, m.fechaFin), FechasSub.anios(m.anio, m.anio)) { r -> m = m.copy(fechaInicio = r.i, fechaFin = r.f) }
            Text(stringResource(R.string.avance_pct, m.avance), style = MaterialTheme.typography.labelLarge)
            Slider(
                value = m.avance.toFloat(),
                onValueChange = {
                    val v = (it / 5).toInt() * 5
                    val estado = EstadoMeta.from(m.estado)
                    m = m.copy(avance = v, estado = if (estado == EstadoMeta.EN_PAUSA) estado.name else EstadoMeta.desdePorcentaje(v).name)
                },
                valueRange = 0f..100f,
            )
            var mas by remember(inicial.id) { mutableStateOf(false) }
            TextButton(onClick = { mas = !mas }) {
                Icon(if (mas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(18.dp))
                Text(stringResource(if (mas) R.string.mc_menos_datos else R.string.mc_mas_datos), Modifier.padding(start = 6.dp))
            }
            if (mas) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (propositos.isNotEmpty()) {
                    ChipSelector(
                        stringResource(R.string.proposito_aporta),
                        listOf<PropositoEntity?>(null) + propositos,
                        propositos.firstOrNull { it.id == m.propositoId },
                        { it?.titulo?.take(28) ?: stringResource(R.string.ninguno) },
                        { m = m.copy(propositoId = it?.id) },
                    )
                }
                ChipSelector(stringResource(R.string.estado_semaforo), EstadoMeta.entries, EstadoMeta.from(m.estado), { it.texto() },
                    { m = m.copy(estado = it.name, avance = it.porcentaje ?: m.avance) }, color = { it.color.asColor() })
                ChipSelector(stringResource(R.string.prioridad), Prioridad.entries, Prioridad.from(m.prioridad), { "${it.clave} · " + it.texto() },
                    { m = m.copy(prioridad = it.name) }, color = { it.color.asColor() })
                ChipSelector(stringResource(R.string.matriz_decision), Decision.entries, Decision.from(m.decision), { it.texto() }, { m = m.copy(decision = it.name) })
            }
        }
        // Las sub-metas: cada una en su tarjeta, con su plan de acción adentro
        val lineas = SincroBrujula.lineas(m.subMetas)
        var abierta by remember(inicial.id) { mutableStateOf<Int?>(null) }
        TarjetaMeta(Icons.Outlined.Explore, stringResource(R.string.mc_tab_sub)) {
            SubMetasEditor(m.subMetas, { m = m.copy(subMetas = it) }, casillaId = vinculo?.id, mandala = mandala, onGanado = { i -> vinculo?.let { onGanado(it.id, i) } },
                onQuitada = { i -> if (inicial.id != 0L) { onPlan(PlanMeta.quitarSub(plan, i)); onFechasSub(FechasSub.quitarSub(fechasSub, i))
                    if (ganadas.isNotEmpty()) onGanadas(ganadas.filter { it != i }.map { if (it > i) it - 1 else it }.toSet()) } },
                fechas = if (inicial.id != 0L) fechasSub else null,
                sugerido = if (m.fechaInicio != null || m.fechaFin != null) FechasSub.Rango(m.fechaInicio, m.fechaFin) else FechasSub.anios(m.anio, m.anio),
                onFecha = { i, r -> onFechasSub(fechasSub + (i to r)) },
                conTitulo = false,
                enFila = if (inicial.id == 0L) null else ({ i -> ChipPlan(plan, i, lineas, abierta == i) { abierta = if (abierta == i) null else i } }),
                debajo = if (inicial.id == 0L) null else ({ i -> if (abierta == i) PasosDeSubMeta(plan, i, lineas, onPlan) }),
                ganadasExtra = if (inicial.id == 0L) null else ganadas,
                onGanadaExtra = { i -> onGanadas(if (i in ganadas) ganadas - i else ganadas + i) })
            // Los pasos que aún no tienen sub-meta (o todos, si la meta no tiene sub-metas)
            if (inicial.id != 0L) {
                val sinSub = plan.any { p -> p.s == null || lineas.getOrNull(p.s).isNullOrBlank() }
                if (sinSub || lineas.none { it.isNotBlank() }) Surface(shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.plan_toda_meta), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            ChipPlan(plan, null, lineas, abierta == -1) { abierta = if (abierta == -1) null else -1 }
                        }
                        if (abierta == -1) PasosDeSubMeta(plan, null, lineas, onPlan)
                    }
                }
            } else Text(stringResource(R.string.plan_guarda_meta), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TarjetaMeta(Icons.Outlined.Insights, stringResource(R.string.mc_tab_seg)) {
            OutlinedTextField(m.indicador, { m = m.copy(indicador = it) }, label = { Text(stringResource(R.string.mc_indicador)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(m.proximaAccion, { m = m.copy(proximaAccion = it) }, label = { Text(stringResource(R.string.proxima_accion)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(m.observable, { m = m.copy(observable = it) }, label = { Text(stringResource(R.string.mc_evidencia)) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(m.obstaculo, { m = m.copy(obstaculo = it) }, label = { Text(stringResource(R.string.obstaculo_principal)) }, modifier = Modifier.fillMaxWidth())
            FechaField(stringResource(R.string.fecha_revision), m.fechaRevision, { m = m.copy(fechaRevision = it) })
        }
        if (inicial.id != 0L) TarjetaMeta(Icons.Outlined.CalendarMonth, stringResource(R.string.mc_meses)) {
            val delaMeta = meses.filter { it.metaAnualId == inicial.id }.sortedWith(compareBy({ it.anio }, { it.mes }))
            if (delaMeta.isEmpty()) Text(stringResource(R.string.mc_meses_vacio), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            delaMeta.forEach { x ->
                val nombre = java.time.Month.of(x.mes).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault()).replaceFirstChar { it.titlecase() }
                val dias = x.dias.split(',').count { it.isNotBlank() }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$nombre ${x.anio}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.mc_mes_dias, dias, x.objetivoDias), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            onEliminar?.let { OutlinedButton(onClick = it) { Text(stringResource(R.string.eliminar)) } }
            Spacer(Modifier.weight(1f))
            Button(onClick = { onGuardar(m.copy(titulo = m.titulo.trim())) }, enabled = m.titulo.isNotBlank()) { Text(stringResource(R.string.guardar)) }
        }
    }
}

/** Una tarjeta de la meta: su ícono, su título y lo que se registra en ella. */
@Composable
private fun TarjetaMeta(icono: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 10.dp))
            }
            contenido()
        }
    }
}

// ---------------------------------------------------------------- Balance anual

@Composable
internal fun BalanceTab(vm: PlannerViewModel, bottom: androidx.compose.ui.unit.Dp, onOpenWorkbook: (String) -> Unit) {
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val propositosBalance by vm.propositos.collectAsStateWithLifecycle()
    val anios = aniosDelPlan(perfil.anioInicioPlan, propositosBalance.maxOfOrNull { it.horizonte } ?: 5)
    var anio by rememberSaveable { mutableIntStateOf(-1) }
    val anioSel = if (anio in anios) anio else anios.first()
    val guardado by remember(anioSel) { vm.balance(anioSel) }.collectAsState(initial = null)
    var b by remember(anioSel, guardado) { mutableStateOf(guardado ?: BalanceAnualEntity(anio = anioSel)) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.anio_inicio_plan, perfil.anioInicioPlan), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.cambiarAnioInicio(perfil.anioInicioPlan - 1) }) { Icon(Icons.Outlined.Remove, stringResource(R.string.anio_anterior)) }
                IconButton(onClick = { vm.cambiarAnioInicio(perfil.anioInicioPlan + 1) }) { Icon(Icons.Filled.Add, stringResource(R.string.anio_siguiente)) }
            }
            SelectorAnio(anios, anioSel) { anio = it }
        }
        item {
            Text(stringResource(R.string.balance_anual_x, anioSel), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.balance_intro),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { CampoBalance(stringResource(R.string.bal_como_me_senti), b.comoMeSenti) { b = b.copy(comoMeSenti = it) } }
        item { CampoBalance(stringResource(R.string.bal_positivo), b.positivo) { b = b.copy(positivo = it) } }
        item { CampoBalance(stringResource(R.string.bal_negativo), b.negativo) { b = b.copy(negativo = it) } }
        item { CampoBalance(stringResource(R.string.bal_lo_mejor), b.loMejor) { b = b.copy(loMejor = it) } }
        item { CampoBalance(stringResource(R.string.bal_objetivos), b.objetivosProximo) { b = b.copy(objetivosProximo = it) } }
        item {
            Button(onClick = { vm.guardarBalance(b.copy(anio = anioSel)) }, modifier = Modifier.fillMaxWidth(), enabled = b != guardado) {
                Text(stringResource(if (b == guardado) R.string.balance_guardado else R.string.guardar_balance))
            }
        }
        item {
            RutaCard(onClick = { onOpenWorkbook("planificador_cierre") }) {
                Text(stringResource(R.string.cierre_5_anios), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.cierre_5_anios_sub), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CampoBalance(titulo: String, valor: String, onChange: (String) -> Unit) {
    OutlinedTextField(valor, onChange, label = { Text(titulo) }, modifier = Modifier.fillMaxWidth(), minLines = 3)
}
