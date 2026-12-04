package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.ui.planner.nombreMes
import com.rutaalacima.app.util.hoy
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/* ======================================================================
 * Registro: todo lo anotado, movimiento por movimiento, por año, mes, semana o día (igual que la web).
 * Cada tipo con su ícono y un color suave; arriba las sumas de cada tipo y el total disponible.
 * Tocar una suma filtra la lista; tocar un movimiento abre su día para corregirlo.
 * ====================================================================== */

enum class EscalaReg(val codigo: String) { TODO("todo"), ANIO("anio"), MES("mes"), SEMANA("semana"), DIA("dia");
    companion object { fun de(c: String?) = entries.firstOrNull { it.codigo == c } ?: MES } }

/** El periodo [inicio, fin] que cubre la escala alrededor de la fecha. */
fun rangoReg(e: EscalaReg, f: LocalDate): Pair<LocalDate, LocalDate> = when (e) {
    EscalaReg.TODO -> LocalDate.of(1900, 1, 1) to LocalDate.of(2999, 12, 31)
    EscalaReg.DIA -> f to f
    EscalaReg.SEMANA -> f.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { it to it.plusDays(6) }
    EscalaReg.MES -> f.withDayOfMonth(1) to f.with(TemporalAdjusters.lastDayOfMonth())
    EscalaReg.ANIO -> f.withDayOfYear(1) to f.with(TemporalAdjusters.lastDayOfYear())
}
fun moverReg(e: EscalaReg, f: LocalDate, n: Long): LocalDate = when (e) {
    EscalaReg.TODO -> f; EscalaReg.DIA -> f.plusDays(n); EscalaReg.SEMANA -> f.plusWeeks(n); EscalaReg.MES -> f.withDayOfMonth(1).plusMonths(n); EscalaReg.ANIO -> f.withDayOfYear(1).plusYears(n)
}

fun iconoTipo(t: Tipo): ImageVector = when (t) {
    Tipo.ING -> Icons.Filled.AttachMoney; Tipo.GAS -> Icons.Filled.ShoppingBag; Tipo.AHO -> Icons.Filled.Savings
    Tipo.INV -> Icons.AutoMirrored.Filled.TrendingUp; Tipo.GEN -> Icons.Filled.VolunteerActivism
}
val ICONO_REGISTRO: ImageVector get() = Icons.AutoMirrored.Filled.ReceiptLong

@Composable
fun tituloReg(e: EscalaReg, f: LocalDate): String {
    val (a, b) = rangoReg(e, f)
    return when (e) {
        EscalaReg.TODO -> InformeFinanciero.textos(LocalContext.current).asc("tituloTodo")
        EscalaReg.ANIO -> "${f.year}"
        EscalaReg.MES -> "${nombreMes(f.monthValue)} ${f.year}"
        EscalaReg.DIA -> "${f.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.titlecase() }} ${f.dayOfMonth} · ${nombreMes(f.monthValue)} ${f.year}"
        EscalaReg.SEMANA -> stringResource(R.string.reg_semana_de, "${a.dayOfMonth} ${nombreMes(a.monthValue).take(3)}", "${b.dayOfMonth} ${nombreMes(b.monthValue).take(3)}")
    }
}

/** El botón de lista que abre el registro del mismo periodo que se está mirando. */
fun registroDesde(n: NivelCuentas): NivelCuentas.RegistroN = when (n) {
    is NivelCuentas.Anio -> NivelCuentas.RegistroN(EscalaReg.ANIO.codigo, LocalDate.of(n.a, 1, 1))
    is NivelCuentas.Mes -> NivelCuentas.RegistroN(EscalaReg.MES.codigo, n.ym.atDay(1))
    is NivelCuentas.Dia -> NivelCuentas.RegistroN(EscalaReg.DIA.codigo, n.f)
    is NivelCuentas.RegistroN -> n
    else -> NivelCuentas.RegistroN(EscalaReg.MES.codigo, hoy())
}

internal fun LazyListScope.registro(n: NivelCuentas.RegistroN, libro: Libro, plata: (Double) -> String, ir: (NivelCuentas) -> Unit) {
    val e = EscalaReg.de(n.escala); val f = n.f; val (ini, fin) = rangoReg(e, f); val hoyF = hoy()
    val fechas = (libro.dias.keys + libro.programados.keys).filter { it >= ini.toString() && it <= fin.toString() }.distinct().sorted()
    // Filtro por categoría (viene de «¿A dónde fue tu dinero?»): "tipo:categoría"
    val cat = n.cat?.split(":")?.takeIf { it.size == 2 }
    val porDia = fechas.map { d -> d to libro.movs(d).filter { cat == null || (it.t == cat[0] && it.c == cat[1]) } }.filter { it.second.isNotEmpty() }
    val s = Cuentas.sumar(porDia.flatMap { it.second }, libro.propias)

    item(key = "reg-cab") {
        val txR = InformeFinanciero.textos(LocalContext.current)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                EscalaReg.entries.forEachIndexed { i, x ->
                    SegmentedButton(selected = x == e, onClick = { ir(NivelCuentas.RegistroN(x.codigo, f, n.cat)) }, shape = SegmentedButtonDefaults.itemShape(i, EscalaReg.entries.size)) {
                        Text(if (x == EscalaReg.TODO) txR.asc("todoReg") else stringResource(when (x) { EscalaReg.ANIO -> R.string.reg_anio; EscalaReg.MES -> R.string.reg_mes; EscalaReg.SEMANA -> R.string.reg_semana; else -> R.string.reg_dia }), maxLines = 1)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tituloReg(e, f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })
                if (hoyF < ini || hoyF > fin) TextButton(onClick = { ir(NivelCuentas.RegistroN(e.codigo, hoyF, n.cat)) }) { Text(stringResource(R.string.hoy)) }
                val ctxR = LocalContext.current
                IconButton(onClick = { InformeFinanciero.imprimirRegistro(ctxR, libro, e, f, n.cat); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(InformeFinanciero.textos(ctxR).t("listo")) }) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Download, txR.reg("descargar"))
                }
            }
            if (cat != null) androidx.compose.material3.InputChip(selected = true, onClick = { ir(NivelCuentas.RegistroN(e.codigo, f)) },
                label = { Text(txR.asc("soloCat", "c" to nombreCategoria(Tipo.de(cat[0]), cat[1]))) },
                trailingIcon = { Icon(androidx.compose.material.icons.Icons.Filled.Clear, txR.asc("quitarFiltro"), Modifier.size(18.dp)) })
        }
    }
    item(key = "reg-sumas") { SumasRegistro(s, plata) }
    item(key = "reg-lista") { ListaRegistro(e, f, porDia, plata, ir) }
}

/** Una tarjeta por tipo (toca para filtrar) y el total disponible a lo ancho. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SumasRegistro(s: Cuentas.Suma, plata: (Double) -> String) {
    val vm = LocalCuentas.current
    val tipos = Tipo.entries.filter { it != Tipo.GEN || s.gen > 0 }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2) {
            tipos.forEach { t ->
                val c = colorTipo(t); val activa = vm?.filtroRegistro == t.codigo
                Surface(onClick = { vm?.let { it.filtroRegistro = if (activa) null else t.codigo } }, shape = RoundedCornerShape(14.dp),
                    color = if (activa) c.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (activa) c else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconoTipo(t, 28.dp); Spacer(Modifier.width(8.dp))
                        Column {
                            Text(nombreTipo(t), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(plata(s.de(t)), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
            if (tipos.size % 2 == 1) Spacer(Modifier.weight(1f))
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Balance, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.reg_total), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(plata(s.disponible), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold,
                    color = if (s.disponible < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun IconoTipo(t: Tipo, tam: androidx.compose.ui.unit.Dp) {
    val c = colorTipo(t)
    Box(Modifier.size(tam).clip(CircleShape).background(c.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
        Icon(iconoTipo(t), null, Modifier.size(tam * 0.55f), tint = c)
    }
}

@Composable
private fun ListaRegistro(e: EscalaReg, f: LocalDate, porDia: List<Pair<String, List<Mov>>>, plata: (Double) -> String, ir: (NivelCuentas) -> Unit) {
    val vm = LocalCuentas.current
    val filtro = vm?.filtroRegistro?.let { Tipo.de(it) }
    val viejos = vm?.registroViejos == true
    val visibles = porDia.map { (d, xs) -> d to (if (filtro == null) xs else xs.filter { Tipo.de(it.t) == filtro }) }.filter { it.second.isNotEmpty() }
        .let { if (viejos) it else it.reversed() }
    val total = visibles.sumOf { it.second.size }
    Column(Modifier.fillMaxWidth().widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (filtro != null) {
                Text(stringResource(R.string.reg_solo, nombreTipo(filtro).lowercase()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { vm.filtroRegistro = null }) { Text(stringResource(R.string.reg_ver_todo)) }
            } else Text(androidx.compose.ui.res.pluralStringResource(R.plurals.reg_movs, total, total), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { vm?.let { it.registroViejos = !it.registroViejos } }) { Text(stringResource(if (viejos) R.string.reg_antiguo else R.string.reg_reciente)) }
        }
        if (visibles.isEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(ICONO_REGISTRO, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (filtro != null) stringResource(R.string.reg_vacio_tipo, nombreTipo(filtro).lowercase()) else stringResource(R.string.reg_vacio),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val (ini, fin) = rangoReg(e, f); val hoyF = hoy()
                    if (e == EscalaReg.DIA || (hoyF >= ini && hoyF <= fin))
                        FilledTonalButton(onClick = { ir(NivelCuentas.Dia(if (e == EscalaReg.DIA) f else hoyF)) }) { Text(stringResource(R.string.reg_anotar)) }
                }
            }
            return@Column
        }
        if (e == EscalaReg.ANIO || e == EscalaReg.TODO) {
            // En el año (y en «Todo»), los días van dentro de su mes; el mes de hoy viene abierto
            visibles.groupBy { it.first.take(7) }.forEach { (ym, dias) ->
                var abierto by rememberSaveable(ym) { mutableStateOf(ym == YearMonth.from(hoy()).toString() || visibles.size <= 4) }
                val sm = Cuentas.sumar(dias.flatMap { it.second })
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
                    Column {
                        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { abierto = !abierto }.heightIn(min = 52.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(nombreMes(ym.takeLast(2).toInt()) + if (e == EscalaReg.TODO) " " + ym.take(4) else "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Text(androidx.compose.ui.res.pluralStringResource(R.plurals.reg_movs, dias.sumOf { it.second.size }, dias.sumOf { it.second.size }),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            TextoNeto(if (filtro != null) sm.de(filtro) else sm.disponible, filtro != null, plata)
                            Icon(if (abierto) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.padding(start = 6.dp))
                        }
                        if (abierto) Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dias.forEach { (d, xs) -> DiaRegistro(d, xs, filtro, true, plata, ir) }
                        }
                    }
                }
            }
        } else visibles.forEach { (d, xs) -> DiaRegistro(d, xs, filtro, e == EscalaReg.SEMANA, plata, ir) }
    }
}

@Composable
private fun TextoNeto(v: Double, soloTipo: Boolean, plata: (Double) -> String) {
    val txt = if (soloTipo) plata(v) else (if (v >= 0) "+ " else "− ") + plata(kotlin.math.abs(v))
    Text(txt, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        color = if (!soloTipo && v < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DiaRegistro(fecha: String, xs: List<Mov>, filtro: Tipo?, conMes: Boolean, plata: (Double) -> String, ir: (NivelCuentas) -> Unit) {
    val d = LocalDate.parse(fecha); val esHoy = d == hoy()
    val sd = Cuentas.sumar(xs)
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (esHoy) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
        Column(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.titlecase() } + " ",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (conMes) Text(" · ${nombreMes(d.monthValue).take(3)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (esHoy) Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.hoy), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)) }
                Spacer(Modifier.weight(1f))
                TextoNeto(if (filtro != null) sd.de(filtro) else sd.disponible, filtro != null, plata)
            }
            xs.forEach { x -> FilaRegistro(x, d, plata, ir) }
        }
    }
}

@Composable
private fun FilaRegistro(x: Mov, d: LocalDate, plata: (Double) -> String, ir: (NivelCuentas) -> Unit) {
    val t = Tipo.de(x.t); val c = colorTipo(t)
    val cat = nombreCategoria(t, x.c)
    val nota = x.n.trim().takeIf { it.isNotEmpty() && x.agenda == null }
    val titulo = nota ?: cat
    val extra = listOfNotNull(cat.takeIf { nota != null }, stringResource(R.string.reg_cada_mes).takeIf { x.fx != null }, stringResource(R.string.reg_programado).takeIf { x.prog })
        .joinToString(" · ")
    val signo = when (t) { Tipo.ING -> "+ "; Tipo.GAS, Tipo.GEN -> "− "; else -> "" }   // ahorro e inversión no se pierden: van a tu patrimonio
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { ir(NivelCuentas.Dia(d)) }
        .heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 6.dp).then(if (x.prog) Modifier.background(Color.Transparent) else Modifier),
        verticalAlignment = Alignment.CenterVertically) {
        IconoTipo(t, 32.dp); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (x.prog) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
            if (extra.isNotEmpty()) Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(signo + plata(x.m), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold,
            color = when (t) { Tipo.ING, Tipo.AHO, Tipo.INV -> c; else -> MaterialTheme.colorScheme.onSurface }, maxLines = 1)
    }
}
