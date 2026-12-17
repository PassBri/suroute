package com.rutaalacima.app.ui.planner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Fechas de inicio y fin de la cumbre, de la meta del año y de cada sub-meta (igual que la web y el iPhone).
 * Cumbre y meta: sus campos fechaInicio / fechaFin (milisegundos UTC). Sub-metas: respuesta "fechas:<p|a>:<id>" del libro
 * "metas" con {"<línea>": {"i": "AAAA-MM-DD", "f": "AAAA-MM-DD"}}.
 */
internal object FechasSub {
    const val WB = "metas"
    fun clave(letra: String, id: Long) = "fechas:$letra:$id"
    data class Rango(val i: Long?, val f: Long?) { val vacio get() = i == null && f == null }

    fun aMillis(iso: String?): Long? = iso?.takeIf { it.length == 10 }?.let { runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() }
    fun aIso(ms: Long?): String? = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString() }

    fun leer(v: String?): Map<Int, Rango> = runCatching {
        val o = org.json.JSONObject(v.orEmpty().ifBlank { "{}" })
        o.keys().asSequence().mapNotNull { k -> k.toIntOrNull()?.let { n -> o.optJSONObject(k)?.let { x ->
            n to Rango(aMillis(x.optString("i").ifBlank { null }), aMillis(x.optString("f").ifBlank { null })) } } }
            .filter { !it.second.vacio }.toMap()
    }.getOrDefault(emptyMap())

    fun escribir(m: Map<Int, Rango>): String {
        val llenos = m.filterValues { !it.vacio }
        if (llenos.isEmpty()) return ""
        return org.json.JSONObject().apply {
            llenos.toSortedMap().forEach { (n, r) -> put(n.toString(), org.json.JSONObject().apply { aIso(r.i)?.let { put("i", it) }; aIso(r.f)?.let { put("f", it) } }) }
        }.toString()
    }

    /** Al quitar la sub-meta [i] (y subir las de abajo): sus fechas se van y las de abajo suben un número (igual que la web). */
    fun quitarSub(m: Map<Int, Rango>, i: Int): Map<Int, Rango> = m.mapNotNull { (n, r) -> when { n < i -> n to r; n > i -> (n - 1) to r; else -> null } }.toMap()

    /** Las fechas que se proponen al abrir sin fechas: el año de la meta o los años de la cumbre. */
    fun anios(desde: Int, hasta: Int) = Rango(aMillis("$desde-01-01"), aMillis("$hasta-12-31"))

    private fun corto(ms: Long, conAnio: Boolean): String =
        Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().format(DateTimeFormatter.ofPattern(if (conAnio) "d MMM yyyy" else "d MMM", Locale.getDefault()))

    /** "3 feb – 30 abr 2027" (el año del inicio solo si cambia). */
    fun texto(r: Rango): String? {
        val (i, f) = r
        if (i == null && f == null) return null
        if (i != null && f != null) {
            val mismo = Instant.ofEpochMilli(i).atZone(ZoneOffset.UTC).year == Instant.ofEpochMilli(f).atZone(ZoneOffset.UTC).year
            return corto(i, !mismo) + " – " + corto(f, true)
        }
        return if (i != null) corto(i, true) + " →" else "→ " + corto(f!!, true)
    }
}

/** El selector de inicio y fin de Material 3 (rango), con «Quitar fechas». Sin fechas, abre con las sugeridas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DialogoFechas(actual: FechasSub.Rango, sugerido: FechasSub.Rango, onListo: (FechasSub.Rango) -> Unit, onCerrar: () -> Unit) {
    val base = if (actual.vacio) sugerido else actual
    val st = rememberDateRangePickerState(initialSelectedStartDateMillis = base.i, initialSelectedEndDateMillis = base.f, initialDisplayedMonthMillis = base.i)
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = { onListo(FechasSub.Rango(st.selectedStartDateMillis, st.selectedEndDateMillis)); onCerrar() }) { Text(stringResource(R.string.aceptar)) }
        },
        dismissButton = {
            Row {
                if (!actual.vacio) TextButton(onClick = { onListo(FechasSub.Rango(null, null)); onCerrar() }) { Text(stringResource(R.string.fechas_quitar)) }
                TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancelar)) }
            }
        },
    ) {
        DateRangePicker(state = st, modifier = Modifier.weight(1f),
            title = { Text(stringResource(R.string.fechas_inicio_fin), Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) })
    }
}

/** El ícono de fechas de la cumbre o de la meta, con su rango: al tocarlo se elige inicio y fin. */
@Composable
internal fun ChipFechas(actual: FechasSub.Rango, sugerido: FechasSub.Rango, onCambio: (FechasSub.Rango) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val txt = FechasSub.texto(actual)
    AssistChip(
        onClick = { abierto = true },
        label = { Text(txt ?: stringResource(R.string.fechas_inicio_fin)) },
        leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(AssistChipDefaults.IconSize)) },
        colors = if (txt != null) AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.primary) else AssistChipDefaults.assistChipColors(),
    )
    if (abierto) DialogoFechas(actual, sugerido, onCambio) { abierto = false }
}

/** El ícono de fechas de una sub-meta (va en su fila); con fechas, en el color de la marca. */
@Composable
internal fun BotonFechaSub(nombre: String, actual: FechasSub.Rango, sugerido: FechasSub.Rango, onCambio: (FechasSub.Rango) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val txt = FechasSub.texto(actual)
    IconButton(onClick = { abierto = true }) {
        Icon(Icons.Outlined.CalendarMonth, stringResource(R.string.fechas_de, nombre) + (txt?.let { " ($it)" } ?: ""), Modifier.size(20.dp),
            tint = if (txt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (abierto) DialogoFechas(actual, sugerido, onCambio) { abierto = false }
}

