package com.rutaalacima.app.ui.finanzas

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonArray
import androidx.compose.ui.semantics.customActions
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.viewModelScope
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Cuentas.Mochila
import com.rutaalacima.app.domain.model.Cuentas.Mov
import com.rutaalacima.app.domain.model.Cuentas.Tipo
import com.rutaalacima.app.domain.model.Finanzas
import com.rutaalacima.app.ui.components.RutaCard
import com.rutaalacima.app.ui.components.SectionTitle
import com.rutaalacima.app.ui.components.rutaViewModel
import com.rutaalacima.app.ui.planner.nombreMes
import com.rutaalacima.app.ui.theme.fondoPapel
import com.rutaalacima.app.util.hoy
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.serialization.builtins.serializer
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// ====================================================================== Datos

/** Todo el libro de cuentas: los movimientos de cada día (con los del control de antes) y la moneda. */
data class Libro(val dias: Map<String, List<Mov>> = emptyMap(), val moneda: String = Cuentas.moneda(null), val respuestas: Map<String, String> = emptyMap()) {
    val propias: Map<String, List<Cuentas.Propia>> by lazy { Cuentas.leerPropias(respuestas["fin#cats"]) + (Cuentas.MOCHILAS_PROPIAS to Cuentas.leerMochilas(respuestas["fin#mochilas"])) +
        Cuentas.leerQuitados(respuestas["fin#quitados"]).map { (t, l) -> "_q_$t" to l.map { Cuentas.Propia(it, "") } } }
    /** El tope (gastos) o la meta (los demás) de cada bolsillo cada mes: "gas:hogar" → monto. */
    val topes: Map<String, Double> by lazy { Cuentas.leerTopes(respuestas["fin#topes"]) }
    val quitados: Map<String, List<String>> by lazy { Cuentas.leerQuitados(respuestas["fin#quitados"]) }
    /** «Págate primero»: el porcentaje de lo que entra que va primero a ahorro e inversión (fin#pagate; 10 si no se eligió). */
    /** El color y el ícono que la persona eligió para cada bolsillo (fin#estilos). */
    val estilos: Map<String, Map<String, String>> by lazy { EstiloBol.leer(respuestas["fin#estilos"]) }
    /** Los conceptos que ya se usaron en un bolsillo (los más repetidos primero), para sugerirlos al anotar. */
    fun conceptos(t: Tipo, c: String): List<String> = dias.entries.sortedByDescending { it.key }.take(400).flatMap { it.value }
        .filter { it.t == t.codigo && it.c == c && it.n.isNotBlank() && it.agenda == null }.groupingBy { it.n.trim() }.eachCount().entries.sortedByDescending { it.value }.take(8).map { it.key }
    /** Bolsillos de gasto «fijo cada mes» (fin#fijosbol); sin elegir, las deudas. En el plan del informe no se recortan. */
    val fijosBol: Set<String> by lazy { respuestas["fin#fijosbol"]?.let { v -> runCatching { kotlinx.serialization.json.Json.decodeFromString(kotlinx.serialization.serializer<List<String>>(), v).toSet() }.getOrNull() } ?: setOf("gas:deudas") }
    val pctPagate: Int by lazy { respuestas["fin#pagate"]?.toIntOrNull()?.takeIf { it in 1..50 } ?: 10 }
    val anuales: List<Cuentas.Anual> by lazy { Cuentas.leerAnuales(respuestas["fin#anuales"]) }
    /** Lo que hay que apartar cada mes para los gastos del año: la meta sugerida de la Reserva del año. */
    val cuotaReserva: Double by lazy { com.rutaalacima.app.domain.model.Reserva.cuota(anuales) }
    val deudasDatos: com.rutaalacima.app.domain.model.Deudas.Datos by lazy { com.rutaalacima.app.domain.model.Deudas.leer(respuestas[com.rutaalacima.app.domain.model.Deudas.CLAVE]) }
    val deudas: List<com.rutaalacima.app.domain.model.Deudas.Hoy> by lazy { com.rutaalacima.app.domain.model.Deudas.hoy(deudasDatos, dias, hoy().toString()) }
    val metasDatos: List<com.rutaalacima.app.domain.model.MetasFin.Meta> by lazy { com.rutaalacima.app.domain.model.MetasFin.leer(respuestas[com.rutaalacima.app.domain.model.MetasFin.CLAVE]) }
    val metas: List<com.rutaalacima.app.domain.model.MetasFin.Hoy> by lazy { com.rutaalacima.app.domain.model.MetasFin.hoy(metasDatos, dias, hoy()) }
    val activos: List<com.rutaalacima.app.domain.model.Patrimonio.Activo> by lazy { com.rutaalacima.app.domain.model.Patrimonio.leer(respuestas[com.rutaalacima.app.domain.model.Patrimonio.CLAVE]) }
    /** Los hitos del ascenso (planeados y logrados). */
    val hitos: List<com.rutaalacima.app.domain.model.Hitos.Hito> by lazy { com.rutaalacima.app.domain.model.Hitos.leer(respuestas[com.rutaalacima.app.domain.model.Hitos.CLAVE]) }
    /** El orden de las tarjetas del balance que eligió la persona (vacío: el de siempre). */
    val ordenBalance: List<String> by lazy { runCatching { kotlinx.serialization.json.Json.decodeFromString(kotlinx.serialization.serializer<List<String>>(), respuestas["fin#orden-balance"].orEmpty()) }.getOrDefault(emptyList()) }
    val fijos: List<com.rutaalacima.app.domain.model.Fijos.Fijo> by lazy { com.rutaalacima.app.domain.model.Fijos.leer(respuestas[com.rutaalacima.app.domain.model.Fijos.CLAVE]) }
    val publica get() = respuestas["fin#visibilidad"] == "publica"
    val bloqueo get() = respuestas["fin#bloqueo"] == "1"
    val ocultarFuera get() = !publica && respuestas["fin#ocultar"] == "1"
    /** Minutos sin uso tras los que el módulo se vuelve a cerrar (1, 5 o 15; igual que la web). */
    val minutosCierre get() = respuestas["fin#cierre"]?.toIntOrNull()?.takeIf { it in listOf(1, 5, 15) } ?: 5
    /** Cifrado de extremo a extremo activo (fin#llave guarda la llave envuelta con el código). */
    val cifrado get() = respuestas["fin#cifrado"] == "1" && !respuestas["fin#llave"].isNullOrBlank()
    fun salud(anio: Int?, meses: Set<String>? = null) = com.rutaalacima.app.domain.model.Salud.de(dias, anio, deudas, activos, propias, soloMeses = meses, metas = metas)
    /** La misma salud financiera sin deudas: para ver cuántos puntos le quitan. */
    val saludSinDeudas by lazy { com.rutaalacima.app.domain.model.Salud.de(dias, null, deudas, activos, propias, sinDeudas = true, metas = metas) }
    /** Fijos programados de los días que aún no llegan (hasta diciembre): se ven y se cambian, no suman. */
    val programados: Map<String, List<Mov>> by lazy { com.rutaalacima.app.domain.model.Fijos.programados(dias, fijos, hoy()) }
    fun movs(fecha: String): List<Mov> = ordenar(fecha, programados[fecha].orEmpty() + dias[fecha].orEmpty())
    /** El orden que eligió la persona para las filas del día (igual que la web: "fin#orden#fecha"). */
    private fun ordenar(fecha: String, xs: List<Mov>): List<Mov> {
        val o = runCatching { kotlinx.serialization.json.Json.parseToJsonElement(respuestas["fin#orden#$fecha"] ?: return xs).jsonArray.map { it.jsonPrimitive.content } }.getOrNull() ?: return xs
        val pos = o.withIndex().associate { it.value to it.index }
        return xs.withIndex().sortedBy { (i, x) -> pos[llaveOrden(x)] ?: (1_000_000 + i) }.map { it.value }
    }
    fun suma(prefijo: String): Cuentas.Suma = Cuentas.sumar(dias.filterKeys { it.startsWith(prefijo) }.values.flatten(), propias)
    val total: Cuentas.Suma by lazy { Cuentas.sumar(dias.values.flatten(), propias) }
    val anios: List<Int> get() = (dias.keys.mapNotNull { it.take(4).toIntOrNull() } + hoy().year).distinct().sorted()
    fun presupuesto(ym: YearMonth): String = respuestas[Finanzas.clavePresupuesto(ym.year, ym.monthValue)].orEmpty()
}

/** Llave de una fila para su orden: los fijos se ubican por su fijo (igual que la web). */
fun llaveOrden(x: Mov) = x.fx?.let { "fx:$it" } ?: x.id

class CuentasViewModel(private val c: AppContainer) : ViewModel() {
    /** Año de nacimiento y años de vida: para ver todos tus años en miniatura en la barra (igual que Mi ruta). */
    val perfil = c.perfil.perfil
    val libro: StateFlow<Libro> = combine(c.respuestas.observar(Cuentas.WB), c.agenda.conFinanzas) { r, agendas ->
        val dias = mutableMapOf<String, MutableList<Mov>>()
        agendas.forEach { a -> Cuentas.deAgenda(a.ingresos, a.gastos, a.ahorro, a.inversion).takeIf { it.isNotEmpty() }?.let { dias.getOrPut(a.fecha) { mutableListOf() } += it } }
        r.forEach { (k, v) -> if (k.startsWith(Cuentas.PREFIJO)) Cuentas.leer(v).takeIf { it.isNotEmpty() }?.let { dias.getOrPut(k.removePrefix(Cuentas.PREFIJO)) { mutableListOf() } += it } }
        val validos = dias.filterKeys { runCatching { LocalDate.parse(it) }.isSuccess }
        val hoyS = hoy().toString()
        validos.forEach { (f, xs) -> if (f > hoyS) xs.forEach { it.prog = true } }   // lo de un día que aún no llega (un fijo o algo anotado por adelantado): cuenta cuando llegue
        Ambito.actual = Ambito.leer(r)   // solo yo, en pareja o en familia: cambia «hogar sano» por «finanzas sanas» en las bandas
        Libro(com.rutaalacima.app.domain.model.Fijos.unir(validos, com.rutaalacima.app.domain.model.Fijos.leer(r[com.rutaalacima.app.domain.model.Fijos.CLAVE]), hoy()), Cuentas.moneda(r[Cuentas.CLAVE_MONEDA]), r)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Libro())

    // ---------------------------------------------------------------- Deshacer y rehacer
    /** Cada cambio del libro guarda cómo estaba antes; los hechos casi a la vez (un mismo toque) son un solo paso. */
    private class Paso(val cambios: MutableMap<String, String>)
    private val atras = ArrayDeque<Paso>(); private val adelante = ArrayDeque<Paso>()
    private var ultimo = 0L; private var aplicando = false
    var puedeDeshacer by mutableStateOf(false); private set
    var puedeRehacer by mutableStateOf(false); private set
    private fun actualizarHist() { puedeDeshacer = atras.isNotEmpty(); puedeRehacer = adelante.isNotEmpty() }
    private suspend fun escribir(clave: String, v: String) {
        if (!aplicando && clave.startsWith("fin#") && clave != "fin#bloqueo") {
            val antes = libro.value.respuestas[clave].orEmpty()
            if (antes != v) {
                val ahora = System.currentTimeMillis()
                val paso = atras.lastOrNull()
                if (paso != null && ahora - ultimo < 600) paso.cambios.putIfAbsent(clave, antes)
                else { atras.addLast(Paso(mutableMapOf(clave to antes))); if (atras.size > 60) atras.removeFirst() }
                ultimo = ahora; adelante.clear(); actualizarHist()
            }
        }
        c.respuestas.guardar(Cuentas.WB, clave, v); alCuaderno(clave, v)
    }
    /** Los hitos que la persona quiso ver en Mi cuaderno: su copia sin montos se pone al día con cada cambio, también al deshacer. */
    private suspend fun alCuaderno(clave: String, v: String) {
        val h = com.rutaalacima.app.domain.model.Hitos
        if (clave == h.CLAVE) c.respuestas.guardar("cuaderno", h.CORONADOS, h.coronados(h.leer(v)) { c.contexto.getString(tipoHitoTexto(it)) })
    }
    private suspend fun aplicar(desde: ArrayDeque<Paso>, hacia: ArrayDeque<Paso>): Boolean {
        val paso = desde.removeLastOrNull() ?: return false
        val inverso = Paso(paso.cambios.keys.associateWith { libro.value.respuestas[it].orEmpty() }.toMutableMap())
        aplicando = true
        try { paso.cambios.forEach { (k, v) -> c.respuestas.guardar(Cuentas.WB, k, v); alCuaderno(k, v) } } finally { aplicando = false }
        hacia.addLast(inverso); actualizarHist(); return true
    }
    fun deshacer(listo: (Boolean) -> Unit) = viewModelScope.launch { listo(aplicar(atras, adelante)) }
    fun rehacer(listo: (Boolean) -> Unit) = viewModelScope.launch { listo(aplicar(adelante, atras)) }

    private suspend fun guardados(f: String) = Cuentas.leer(c.respuestas.cargar(Cuentas.WB)[Cuentas.claveDia(f)])
    private suspend fun guardar(f: String, xs: List<Mov>) = escribir(Cuentas.claveDia(f), Cuentas.escribir(xs))

    fun agregar(f: String, t: Tipo, monto: Double, cat: String, nota: String, repite: Boolean = false, q: String? = null, pv: String = "") = viewModelScope.launch {
        if (repite) fijos { it + com.rutaalacima.app.domain.model.Fijos.Fijo("f" + System.currentTimeMillis(), t.codigo, monto, cat, nota.trim(), f.takeLast(2).toInt(), f.take(7), q = q?.ifEmpty { null }) }
        else {
            val pvOk = pv.takeIf { t == Tipo.AHO && cat == "reserva" && it.isNotEmpty() }
            guardar(f, guardados(f) + Mov("m" + System.currentTimeMillis(), t.codigo, monto, cat, nota.trim(), q = q?.ifEmpty { null }, pv = pvOk))
            // Un ahorro para un gasto previsto de la Reserva del año suma a lo apartado (igual que reservaAbono en la web)
            libro.value.anuales.firstOrNull { it.id == pvOk }?.let { x ->
                val R_ = com.rutaalacima.app.domain.model.Reserva
                val y = if (f.take(7) == R_.ym()) R_.mover(x, monto, pagar = false) else x.copy(ah = x.ah + monto)
                poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales.map { if (it.id == x.id) y else it }))
            }
        }
    }

    /** Anota un movimiento frecuente en el día [f] con su mismo monto (y la deuda o meta que paga). Devuelve su id para deshacer. */
    fun anotarFrecuente(f: String, x: Frecuente): String {
        val id = "m" + System.currentTimeMillis()
        viewModelScope.launch { guardar(f, guardados(f) + Mov(id, x.t, x.m, x.c, x.n, d = x.d, meta = x.meta)) }
        return id
    }
    fun quitarMov(f: String, id: String) = viewModelScope.launch { guardar(f, guardados(f).filter { it.id != id }) }

    /** El mismo día del mes siguiente (o su último día, si ese mes es más corto). */
    private fun mesSiguiente(f: String): String {
        val d = LocalDate.parse(f); val ym = YearMonth.from(d).plusMonths(1)
        return ym.atDay(minOf(d.dayOfMonth, ym.lengthOfMonth())).toString()
    }
    /** Copia un movimiento al mismo día del mes siguiente (sin recibos). Un fijo no se duplica: su fila del mes
     *  siguiente queda igual a la de este mes. Devuelve la fecha de la copia y si ya estaba igual. */
    private suspend fun duplicarUno(f: String, x: Mov, masivo: Boolean = false): Pair<String, Boolean> {
        val igual = { a: Mov, b: Mov -> a.t == b.t && a.m == b.m && a.c == b.c && a.n == b.n }
        val ym2 = YearMonth.from(LocalDate.parse(f)).plusMonths(1); val ym2s = ym2.toString()
        val fijo = x.fx?.let { id -> libro.value.fijos.firstOrNull { it.id == id } }
        if (masivo) {
            // Al copiar un mes entero: un fijo que ya terminó no revive como movimiento suelto, y no se copia
            // algo que el mes siguiente ya tiene con el mismo concepto (por ejemplo, el sueldo de su fijo nuevo)
            if (x.fx != null && !(fijo != null && ym2s >= fijo.desde && (fijo.hasta.isEmpty() || ym2s <= fijo.hasta))) return mesSiguiente(f) to true
            val concepto = x.n.trim().lowercase()
            if (x.fx == null && concepto.isNotEmpty() && (1..ym2.lengthOfMonth()).any { d ->
                    libro.value.movs(ym2.atDay(d).toString()).any { it.t == x.t && it.n.trim().lowercase() == concepto } }) return mesSiguiente(f) to true
        }
        if (fijo != null && ym2s >= fijo.desde && (fijo.hasta.isEmpty() || ym2s <= fijo.hasta)) {
            val g = com.rutaalacima.app.domain.model.Fijos.fecha(fijo, ym2).toString()
            val ya = libro.value.movs(g).firstOrNull { it.fx == fijo.id }
            if (ya != null && igual(ya, x)) return g to true
            if (ym2s in fijo.saltar) escribir(com.rutaalacima.app.domain.model.Fijos.CLAVE,
                com.rutaalacima.app.domain.model.Fijos.escribir(com.rutaalacima.app.domain.model.Fijos.saltar(libro.value.fijos, fijo.id, ym2s, false)))   // si ese mes se había quitado, vuelve
            val otros = guardados(g).filter { it.fx != fijo.id }
            val comoElFijo = x.m == fijo.m && x.c == fijo.c && x.n == fijo.n
            guardar(g, if (comoElFijo) otros else otros + Mov("m" + System.nanoTime(), x.t, x.m, x.c, x.n, fx = fijo.id))
            return g to false
        }
        val g = mesSiguiente(f); val ya = guardados(g)
        if (ya.any { igual(it, x) }) return g to true
        guardar(g, ya + Mov("m" + System.nanoTime(), x.t, x.m, x.c, x.n))
        return g to false
    }
    fun duplicar(f: String, x: Mov, listo: (String, Boolean) -> Unit) = viewModelScope.launch { val (g, ya) = duplicarUno(f, x); listo(g, ya) }
    /** Copia todo el mes al siguiente, cada movimiento en su mismo día; los fijos quedan iguales a los de este mes.
     *  Lo que ya está igual en el mes siguiente no se copia otra vez. */
    fun duplicarMes(ym: YearMonth, listo: (Int) -> Unit) = viewModelScope.launch {
        var n = 0
        (1..ym.lengthOfMonth()).forEach { d -> val f = ym.atDay(d).toString(); libro.value.movs(f).forEach { x -> if (!duplicarUno(f, x, masivo = true).second) n++ } }
        listo(n)
    }

    // ---------------------------------------------------------------- Fijos de cada mes
    private fun fijos(cambio: (List<com.rutaalacima.app.domain.model.Fijos.Fijo>) -> List<com.rutaalacima.app.domain.model.Fijos.Fijo>) =
        poner(com.rutaalacima.app.domain.model.Fijos.CLAVE, com.rutaalacima.app.domain.model.Fijos.escribir(cambio(libro.value.fijos)))
    fun fijoCambiar(id: String, cambio: (com.rutaalacima.app.domain.model.Fijos.Fijo) -> com.rutaalacima.app.domain.model.Fijos.Fijo) = fijos { l -> l.map { if (it.id == id) cambio(it) else it } }
    /** El monto nuevo rige desde este mes; si este mes ya se cambió a mano, sigue enlazado al fijo nuevo. */
    fun fijoEditar(id: String, n: String, dia: Int, v: Double) = viewModelScope.launch {
        val nuevoId = "f" + System.currentTimeMillis()
        val antes = libro.value.fijos.map { if (it.id == id) it.copy(n = n, dia = dia) else it }
        val cambia = antes.firstOrNull { it.id == id }?.m != v
        val despues = if (cambia) com.rutaalacima.app.domain.model.Fijos.cambiarMonto(antes, id, v, hoy(), nuevoId) else antes
        escribir(com.rutaalacima.app.domain.model.Fijos.CLAVE, com.rutaalacima.app.domain.model.Fijos.escribir(despues))
        if (despues.any { it.id == nuevoId }) antes.firstOrNull { it.id == id }?.let { x ->
            val f = com.rutaalacima.app.domain.model.Fijos.fecha(x, YearMonth.from(hoy())).toString()
            val g = guardados(f); if (g.any { it.fx == id }) guardar(f, g.map { if (it.fx == id) it.copy(fx = nuevoId) else it })
        }
    }
    /** Sube o baja una fila del día; guarda el orden para la web y el teléfono. */
    fun mover(f: String, x: Mov, paso: Int) = viewModelScope.launch {
        val ids = libro.value.movs(f).map(::llaveOrden).toMutableList()
        val i = ids.indexOf(llaveOrden(x)); val j = i + paso
        if (i < 0 || j !in ids.indices) return@launch
        ids[i] = ids[j].also { ids[j] = ids[i] }
        escribir("fin#orden#$f", kotlinx.serialization.json.JsonArray(ids.map { kotlinx.serialization.json.JsonPrimitive(it) }).toString())
    }

    /** La casilla «se repite cada mes» de un movimiento ya anotado. */
    fun repetir(f: String, x: Mov, si: Boolean) = viewModelScope.launch {
        val dia = LocalDate.parse(f)
        val l = libro.value.fijos
        if (si) {
            val nuevo = com.rutaalacima.app.domain.model.Fijos.desdeMovimiento(x, dia, "f" + System.currentTimeMillis())
            escribir(com.rutaalacima.app.domain.model.Fijos.CLAVE, com.rutaalacima.app.domain.model.Fijos.escribir(l + nuevo))
            if (!x.virtual && x.agenda == null) guardar(f, guardados(f).filter { it.id != x.id })   // este mes lo pone el fijo
        } else {
            val fx = x.fx ?: return@launch
            // Este mes queda como movimiento propio y deja de repetirse desde el mes siguiente
            if (x.virtual) guardar(f, guardados(f) + x.copy(id = "m" + System.currentTimeMillis(), fx = null))
            else guardar(f, guardados(f).map { if (it.id == x.id) it.copy(fx = null) else it })
            escribir(com.rutaalacima.app.domain.model.Fijos.CLAVE,
                com.rutaalacima.app.domain.model.Fijos.escribir(com.rutaalacima.app.domain.model.Fijos.dejarDesde(l, fx, YearMonth.from(dia))))
        }
    }
    /** Trae a [ym] los fijos que no aparecían ese mes (empezaban después o se habían saltado). */
    fun fijosTraer(ym: YearMonth) = fijos { com.rutaalacima.app.domain.model.Fijos.traerA(it, ym) }
    fun fijoQuitarDesde(id: String, ym: YearMonth) = fijos { com.rutaalacima.app.domain.model.Fijos.quitarDesde(it, id, ym) }
    fun fijoParar(id: String) = fijos { com.rutaalacima.app.domain.model.Fijos.parar(it, id, hoy()) }
    fun fijoRestaurar(x: com.rutaalacima.app.domain.model.Fijos.Fijo) = fijos { l -> l.filter { it.id != x.id } + x }

    /** Cambia un movimiento; si venía del control de antes, pasa al libro de cuentas y se borra de la agenda. */
    fun editar(f: String, x: Mov, nuevo: Mov) = viewModelScope.launch {
        val campo = x.agenda
        // Un fijo al que solo se le cambió de quién es: cambia el fijo (los meses que vienen), igual que la web
        if (x.virtual && nuevo.q != x.q) { fijos { l -> l.map { if (it.id == x.fx) it.copy(q = nuevo.q) else it } }
            if (nuevo.m == x.m && nuevo.c == x.c && nuevo.n == x.n) return@launch }
        if (x.virtual) guardar(f, guardados(f) + nuevo.copy(id = "m" + System.currentTimeMillis(), fx = x.fx))   // un fijo cambiado solo este mes
        else if (campo != null) {
            limpiarAgenda(f, campo)
            guardar(f, guardados(f) + nuevo.copy(id = "m" + System.currentTimeMillis()))
        } else guardar(f, guardados(f).map { if (it.id == x.id) nuevo.copy(id = x.id) else it })
    }

    fun borrar(f: String, x: Mov) = viewModelScope.launch {
        val campo = x.agenda
        x.fx?.let { fx -> fijos { com.rutaalacima.app.domain.model.Fijos.saltar(it, fx, f.take(7), true) } }   // un fijo quitado: solo este mes
        if (campo != null) limpiarAgenda(f, campo) else if (!x.virtual) guardar(f, guardados(f).filter { it.id != x.id })
    }

    fun deshacerBorrado(f: String, x: Mov) = viewModelScope.launch {
        x.fx?.let { fx -> fijos { com.rutaalacima.app.domain.model.Fijos.saltar(it, fx, f.take(7), false) } }
        if (x.virtual) return@launch
        val campo = x.agenda
        if (campo != null) c.agenda.dia(LocalDate.parse(f)).let { d ->
            val v = Cuentas.numero(x.m)
            c.agenda.guardar(when (campo) { "ingresos" -> d.copy(ingresos = v); "gastos" -> d.copy(gastos = v); "ahorro" -> d.copy(ahorro = v); else -> d.copy(inversion = v) })
        } else guardar(f, guardados(f) + x)
    }

    private suspend fun limpiarAgenda(f: String, campo: String) {
        val d = c.agenda.dia(LocalDate.parse(f))
        c.agenda.guardar(when (campo) { "ingresos" -> d.copy(ingresos = ""); "gastos" -> d.copy(gastos = ""); "ahorro" -> d.copy(ahorro = ""); else -> d.copy(inversion = "") })
    }

    fun elegirMoneda(m: String) = viewModelScope.launch { escribir(Cuentas.CLAVE_MONEDA, m) }
    private fun poner(clave: String, v: String) = viewModelScope.launch { escribir(clave, v) }
    /** Guardar una respuesta de finanzas (la montaña de 8 niveles: fin#niveles y fin#montana). */
    fun ponerFin(clave: String, v: String) = poner(clave, v)
    /** Las siete fases: guardar lo aprendido o cerrar el ciclo. */
    fun ponerFases(d: com.rutaalacima.app.domain.model.FasesFin.Datos) = poner(com.rutaalacima.app.domain.model.FasesFin.CLAVE, com.rutaalacima.app.domain.model.FasesFin.escribir(d))
    /** Lista de espera: poner algo en espera y decidir (si lo compra, se anota como gasto de hoy en su bolsillo). */
    fun esperaAgregar(n: String, m: Double, c: String, h: Int) = poner(com.rutaalacima.app.domain.model.Espera.CLAVE, com.rutaalacima.app.domain.model.Espera.escribir(
        com.rutaalacima.app.domain.model.Espera.leer(libro.value.respuestas[com.rutaalacima.app.domain.model.Espera.CLAVE]) +
            com.rutaalacima.app.domain.model.Espera.Item("e" + System.currentTimeMillis(), n.take(80), m, c, System.currentTimeMillis(), h)))
    fun esperaDecidir(x: com.rutaalacima.app.domain.model.Espera.Item, e: String) {
        val l = com.rutaalacima.app.domain.model.Espera.leer(libro.value.respuestas[com.rutaalacima.app.domain.model.Espera.CLAVE])
        poner(com.rutaalacima.app.domain.model.Espera.CLAVE, com.rutaalacima.app.domain.model.Espera.escribir(com.rutaalacima.app.domain.model.Espera.decidir(l, x.id, e, System.currentTimeMillis())))
        if (e == "si") agregar(LocalDate.now().toString(), Tipo.GAS, x.m, x.c, x.n)
    }
    /** Plan de 90 días: guardar la foto del plan (o empezarlo de nuevo). */
    fun ponerPlan90(d: com.rutaalacima.app.domain.model.Plan90.Datos?) = poner(com.rutaalacima.app.domain.model.Plan90.CLAVE, com.rutaalacima.app.domain.model.Plan90.escribir(d))
    /** Marca una acción y, si el plan ya está en Mi ruta, su paso del plan de la meta (igual que la web). */
    fun plan90Hecho(d: com.rutaalacima.app.domain.model.Plan90.Datos, id: String, titulos: List<String>) = viewModelScope.launch {
        val n = com.rutaalacima.app.domain.model.Plan90.alternar(d, id)
        escribir(com.rutaalacima.app.domain.model.Plan90.CLAVE, com.rutaalacima.app.domain.model.Plan90.escribir(n))
        n.ruta?.meta?.let { m -> c.respuestas.guardar("metas", "plan:a:$m", planMeta(n, titulos)) }
    }
    private fun planMeta(d: com.rutaalacima.app.domain.model.Plan90.Datos, titulos: List<String>) = org.json.JSONArray().apply {
        titulos.forEachIndexed { i, t -> put(org.json.JSONObject().put("t", t).put("h", d.h[d.acciones.getOrNull(i)?.id] == true)) }
    }.toString()
    /**
     * Mi ruta y Brújula (solo cuando la persona lo confirma): una meta del año en el eje Valor con las acciones como
     * sub-metas (las 8 primeras llenan los pasos del campamento Valor si está libre) y como plan, y una meta por mes.
     */
    fun plan90Ruta(d: com.rutaalacima.app.domain.model.Plan90.Datos, titulo: String, indicador: String, titulos: List<String>, meses: List<String>) = viewModelScope.launch {
        val hoyF = LocalDate.now(); val id = System.currentTimeMillis()
        c.planificador.guardarMeta(com.rutaalacima.app.data.local.MetaAnualEntity(id = id, anio = hoyF.year, titulo = titulo, subMetas = titulos.take(8).joinToString("\n"),
            prioridad = "A", estado = "INICIADA", proximaAccion = titulos.firstOrNull().orEmpty(), eje = "VAL", indicador = indicador))
        c.respuestas.guardar("metas", "plan:a:$id", planMeta(d, titulos))
        meses.forEachIndexed { i, t ->
            val f = hoyF.withDayOfMonth(1).plusMonths(i.toLong())
            c.planAnual.guardarMetaMes(com.rutaalacima.app.data.local.MetaMensualEntity(id = id + 1 + i, anio = f.year, mes = f.monthValue, orden = 99, texto = t, metaAnualId = id, eje = "VAL", objetivoDias = 20))
        }
        escribir(com.rutaalacima.app.domain.model.Plan90.CLAVE, com.rutaalacima.app.domain.model.Plan90.escribir(d.copy(ruta = com.rutaalacima.app.domain.model.Plan90.Ruta(id))))
    }
    /** Hitos: crear o editar, borrar y marcar como logrado (hoy). */
    fun hitoGuardar(h: com.rutaalacima.app.domain.model.Hitos.Hito) = poner(com.rutaalacima.app.domain.model.Hitos.CLAVE,
        com.rutaalacima.app.domain.model.Hitos.escribir(com.rutaalacima.app.domain.model.Hitos.guardar(libro.value.hitos, h)))
    fun hitoBorrar(id: String) = poner(com.rutaalacima.app.domain.model.Hitos.CLAVE, com.rutaalacima.app.domain.model.Hitos.escribir(libro.value.hitos.filter { it.id != id }))
    fun hitoLogrado(id: String) = libro.value.hitos.firstOrNull { it.id == id }?.let { hitoGuardar(it.copy(ok = true, f = hoy().toString())) }
    /* Mi negocio (domain/model/Negocio.kt). Un «Pago a ti» escribe también un ingreso personal con id "ng-<id>". */
    fun negLista(l: List<com.rutaalacima.app.domain.model.Negocio.Neg>) = poner(com.rutaalacima.app.domain.model.Negocio.LISTA, com.rutaalacima.app.domain.model.Negocio.escribirLista(l))
    fun negBal(id: String, b: com.rutaalacima.app.domain.model.Negocio.Bal) = poner(com.rutaalacima.app.domain.model.Negocio.claveBal(id), com.rutaalacima.app.domain.model.Negocio.escribirBal(b))
    private suspend fun negPuente(x: com.rutaalacima.app.domain.model.Negocio.Mov, nota: String?) {
        val id = "ng-" + x.id; val l = guardados(x.f).filter { it.id != id }
        guardar(x.f, if (nota != null && x.t == "pag") l + Mov(id, "ing", x.m, "negocio", nota) else l)
    }
    /** Guarda [x] (si [viejo] existe, lo reemplaza); [nota] es el texto del ingreso personal de un pago al dueño. */
    fun negMov(neg: String, viejo: com.rutaalacima.app.domain.model.Negocio.Mov?, x: com.rutaalacima.app.domain.model.Negocio.Mov?, nota: String) = viewModelScope.launch {
        val N = com.rutaalacima.app.domain.model.Negocio
        if (viejo != null) { val ym = viejo.f.take(7); escribir(N.claveMes(neg, ym), N.escribirMovs(N.movs(libro.value.respuestas, neg, ym).filter { it.id != viejo.id })); negPuente(viejo, null) }
        if (x != null) { val ym = x.f.take(7); val r = c.respuestas.cargar(Cuentas.WB)
            escribir(N.claveMes(neg, ym), N.escribirMovs(N.movs(r, neg, ym).filter { it.id != x.id } + x)); negPuente(x, nota) }
    }
    fun negBorrar(id: String) = viewModelScope.launch {
        val N = com.rutaalacima.app.domain.model.Negocio; val r = libro.value.respuestas
        N.meses(r, id).forEach { escribir(N.claveMes(id, it), "") }; escribir(N.claveBal(id), "")
        escribir(N.LISTA, N.escribirLista(N.lista(r).filter { it.id != id }))
    }
    /** Guarda el orden de las tarjetas del balance (lista vacía: vuelve al de siempre). */
    fun ordenBalance(l: List<String>) = poner("fin#orden-balance", if (l.isEmpty()) "" else kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.serializer<List<String>>(), l))

    /** Pasa una categoría de gasto a la mochila verde o amarilla (fin#mochilas, igual que la web). */
    fun ponerMochila(cat: String, mo: String) {
        val actual = libro.value.propias[Cuentas.MOCHILAS_PROPIAS].orEmpty().associate { it.c to (it.mo ?: "amarilla") }.toMutableMap()
        val base = Cuentas.categorias(Tipo.GAS).firstOrNull { it.first == cat }?.second
        val propia = libro.value.propias[Tipo.GAS.codigo]?.firstOrNull { it.c == cat }?.let { if (it.mo == "verde") Mochila.VERDE else Mochila.AMARILLA }
        val porDefecto = (propia ?: base ?: Mochila.AMARILLA).let { if (it == Mochila.VERDE) "verde" else "amarilla" }
        if (mo == porDefecto) actual.remove(cat) else actual[cat] = mo
        poner("fin#mochilas", if (actual.isEmpty()) "" else kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.MapSerializer(String.serializer(), String.serializer()), actual))
    }

    // ---------------------------------------------------------------- Categorías propias
    fun crearCategoria(t: Tipo, nombre: String, verde: Boolean): String? {
        val n = nombre.trim().take(40); if (n.isEmpty()) return null
        val cod = Cuentas.codigoPropia(n)
        if (cod in libro.value.quitados[t.codigo].orEmpty()) recuperarBolsillos(t, cod)   // volver a crear uno eliminado lo recupera
        val todas = libro.value.propias.toMutableMap()
        if (Cuentas.categorias(t, todas, conQuitados = true).none { it.first == cod })
            todas[t.codigo] = todas[t.codigo].orEmpty() + Cuentas.Propia(cod, n, if (t == Tipo.GAS) (if (verde) "verde" else "amarilla") else null)
        poner("fin#cats", Cuentas.escribirPropias(todas.filterKeys { !it.startsWith("_") }))
        return cod
    }

    // ---------------------------------------------------------------- La montaña: topes, duplicar, eliminar y recuperar bolsillos
    fun ponerTope(t: Tipo, c: String, v: Double) {
        val m = libro.value.topes.toMutableMap(); val k = "${t.codigo}:$c"
        if (v > 0) m[k] = Math.round(v * 100) / 100.0 else m.remove(k)
        poner("fin#topes", Cuentas.escribirTopes(m))
    }
    /** Detector de fugas: la persona marca en la lista qué es fuga y qué no (manda sobre la regla). */
    /** El plan de acción interactivo (fin#planpasos, igual que la web): pasos hechos y compromisos aceptados. */
    fun planPasos(v: String) = poner("fin#planpasos", v)
    /** Tu sistema de reparto (fin#sistema): rescate, arranque, equilibrio, acelerador o libertad. */
    fun sistema(k: String) = poner(com.rutaalacima.app.domain.model.SistemaReparto.CLAVE, k)
    /** El frasco de 66 días (fin#frasco, igual que la web): la moneda diaria y echarla hoy como ahorro con la marca del frasco. */
    fun frascoMonto(m: Double) = poner(com.rutaalacima.app.domain.model.Habito66.FRASCO_CLAVE,
        com.rutaalacima.app.domain.model.Habito66.frascoEscribir(m, libro.value.respuestas[com.rutaalacima.app.domain.model.Habito66.FRASCO_CLAVE]))
    fun frascoEchar(m: Double, nota: String) = viewModelScope.launch {
        if (m <= 0) return@launch
        val f = hoy().toString()
        guardar(f, guardados(f) + Mov("m" + System.currentTimeMillis(), "aho", m, "otro", nota, meta = com.rutaalacima.app.domain.model.Habito66.FRASCO_META))
    }
    fun marcarFuga(clave: String, esFuga: Boolean) {
        val m = com.rutaalacima.app.domain.model.Fugas.leerMarcas(libro.value.respuestas["fin#fugasmarca"]).toMutableMap(); m[clave] = esFuga
        poner("fin#fugasmarca", com.rutaalacima.app.domain.model.Fugas.escribirMarcas(m))
    }
    /** Varios topes de gasto de una vez («Ajustar mis gastos»): bolsillo → tope del mes. */
    fun ponerTopes(nuevos: Map<String, Double>) {
        val m = libro.value.topes.toMutableMap(); nuevos.forEach { (c, v) -> if (v > 0) m["gas:$c"] = Math.round(v).toDouble() }
        poner("fin#topes", Cuentas.escribirTopes(m))
    }
    /** Crea una copia del bolsillo con su misma mochila y su mismo tope; devuelve su nombre. */
    fun duplicarBolsillo(t: Tipo, c: String, nombre: String, copia: (Int) -> String): String? {
        val l = libro.value; val usados = Cuentas.categorias(t, l.propias, conQuitados = true).map { it.first }.toSet()
        val propiosN = l.propias[t.codigo].orEmpty().map { it.n }.toSet()
        var i = 1; var n = "$nombre ${copia(i)}"; while (n in propiosN || Cuentas.codigoPropia(n) in usados) n = "$nombre ${copia(++i)}"
        val verde = Cuentas.categorias(t, l.propias, conQuitados = true).firstOrNull { it.first == c }?.second == Mochila.VERDE
        val cod = crearCategoria(t, n, verde) ?: return null
        l.topes["${t.codigo}:$c"]?.let { tope -> val m = l.topes.toMutableMap(); m["${t.codigo}:$cod"] = tope; poner("fin#topes", Cuentas.escribirTopes(m)) }
        return n
    }
    fun eliminarBolsillo(t: Tipo, c: String) {
        if (c == "otro") return
        val m = libro.value.quitados.toMutableMap(); m[t.codigo] = (m[t.codigo].orEmpty() + c).distinct()
        poner("fin#quitados", Cuentas.escribirQuitados(m))
    }
    fun ponerPagate(p: Int) = poner("fin#pagate", p.toString())
    /** El bolsillo de ahorro donde va «Págate primero» al entrar la plata (el mismo que la web y el iPhone). */
    fun ponerPagateDestino(c: String) = poner("fin#pagate-destino", c)
    fun alternarFijo(k: String, fijo: Boolean) { val l = libro.value.fijosBol; poner("fin#fijosbol", kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.serializer<List<String>>(), (if (fijo) l + k else l - k).toList())) }
    private fun guardarEstilos(m: Map<String, Map<String, String>>) = poner("fin#estilos", if (m.isEmpty()) "" else
        kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.serializer<Map<String, Map<String, String>>>(), m))
    fun ponerEstilo(k: String, ic: String?, co: String?) {
        val m = libro.value.estilos.toMutableMap(); val e = m[k].orEmpty().toMutableMap()
        ic?.let { e["ic"] = it }; co?.let { e["co"] = it }; m[k] = e; guardarEstilos(m)
    }
    fun quitarEstilo(k: String) = guardarEstilos(libro.value.estilos - k)
    fun agregarAnual(n: String, m: Double, mes: Int, ca: String = "imprevistos", cada: Int = 12, ah: Double = 0.0, ap: Double = 0.0): Cuentas.Anual {
        val x = Cuentas.Anual("a" + System.currentTimeMillis(), n.trim().take(40), Math.round(m * 100) / 100.0, mes.coerceIn(1, 12), ca, cada, minOf(m, maxOf(0.0, ah)), maxOf(0.0, ap))
        poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales + x)); return x
    }
    /** Apartar para un gasto de la reserva (ahorro de hoy) o anotar que ya se pagó (gasto de hoy en su bolsillo, sale de lo apartado). */
    fun moverReserva(x: Cuentas.Anual, monto: Double, pagar: Boolean, nota: String) = viewModelScope.launch {
        val f = hoy().toString(); val c = com.rutaalacima.app.domain.model.Reserva.cat(x.ca)
        guardar(f, guardados(f) + Mov("m" + System.currentTimeMillis(), if (pagar) "gas" else "aho", monto, if (pagar) c.gasto else "reserva", nota, pv = x.id))
        val y = com.rutaalacima.app.domain.model.Reserva.mover(x, monto, pagar)
        poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales.map { if (it.id == x.id) y else it }))
    }
    fun editarAnual(x: Cuentas.Anual) = poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales.map { if (it.id == x.id) x else it }))
    fun quitarAnual(id: String) = poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales.filter { it.id != id }))
    fun volverAnual(x: Cuentas.Anual) = poner("fin#anuales", Cuentas.escribirAnuales(libro.value.anuales + x))
    fun recuperarBolsillos(t: Tipo, solo: String? = null) {
        val m = libro.value.quitados.toMutableMap(); m[t.codigo] = if (solo == null) emptyList() else m[t.codigo].orEmpty() - solo
        poner("fin#quitados", Cuentas.escribirQuitados(m))
    }

    // ---------------------------------------------------------------- Deudas
    private fun deudas(cambio: (com.rutaalacima.app.domain.model.Deudas.Datos) -> com.rutaalacima.app.domain.model.Deudas.Datos) =
        poner(com.rutaalacima.app.domain.model.Deudas.CLAVE, com.rutaalacima.app.domain.model.Deudas.escribir(cambio(libro.value.deudasDatos)))
    fun deudaAgregar(nombre: String, saldo: Double, tasa: Double, minimo: Double, buena: Boolean) =
        deudas { it.copy(lista = it.lista + com.rutaalacima.app.domain.model.Deudas.Deuda("d" + System.currentTimeMillis(), nombre.trim().take(60), saldo, tasa, minimo, if (buena) "buena" else "mala",
            desde = hoy().toString(), desdeT = System.currentTimeMillis())) }
    fun deudaCambiar(id: String, cambio: (com.rutaalacima.app.domain.model.Deudas.Deuda) -> com.rutaalacima.app.domain.model.Deudas.Deuda) =
        deudas { d -> d.copy(lista = d.lista.map { if (it.id == id) cambio(it) else it }) }
    /** El saldo de hoy pasa a ser el punto de partida: los pagos de antes ya no lo vuelven a bajar. */
    fun deudaSaldo(id: String, v: Double) = deudaCambiar(id) { it.copy(saldo = v, desde = hoy().toString(), desdeT = System.currentTimeMillis()) }
    /** Dice a qué deuda va un grupo de pagos ("fx:<fijo>" o "n:<concepto>"): a todos sus movimientos y al fijo (los meses que vienen). */
    fun vincularPagos(k: String, idDeuda: String?, listo: (Int) -> Unit = {}) = viewModelScope.launch {
        val l0 = libro.value
        l0.deudas.firstOrNull { it.deuda.id == idDeuda }?.let { h -> if (h.deuda.desde.isEmpty()) deudaSaldo(h.deuda.id, h.actual) }
        if (k.startsWith("fx:")) { val fx = k.removePrefix("fx:"); fijos { l -> l.map { if (it.id == fx) it.copy(d = idDeuda) else it } } }
        var n = 0
        (l0.dias.keys + l0.programados.keys).forEach { f ->
            val xs = guardados(f); var cambio = false
            val nuevos = xs.map { x ->
                val es = if (k.startsWith("fx:")) x.fx == k.removePrefix("fx:") else (x.c == "deudas" || x.d != null) && "n:" + normPago(x.n) == k
                if (es) { cambio = true; n++; x.copy(d = idDeuda) } else x
            }
            if (cambio) guardar(f, nuevos)
        }
        listo(n)
    }
    fun deudaQuitar(id: String) = deudas { d -> d.copy(lista = d.lista.filter { it.id != id }) }
    fun deudaRestaurar(x: com.rutaalacima.app.domain.model.Deudas.Deuda) = deudas { it.copy(lista = it.lista + x) }
    fun deudaMetodo(m: String) = deudas { it.copy(metodo = m) }
    fun deudaExtra(v: Double) = deudas { it.copy(extra = v) }
    /** Mi orden: sube o baja una deuda en la lista. */
    fun deudaMover(id: String, paso: Int) = deudas { d ->
        val l = d.lista.toMutableList(); val k = l.indexOfFirst { it.id == id }; val j = k + paso
        if (k < 0 || j !in l.indices) d else { java.util.Collections.swap(l, k, j); d.copy(lista = l) }
    }
    /** Un pago: gasto de hoy en "Pago de deudas" que nombra la deuda (así baja su saldo). */
    fun deudaPagar(x: com.rutaalacima.app.domain.model.Deudas.Deuda, monto: Double, nota: String, cap: Double? = null, ab: String? = null,
                   cambio: ((com.rutaalacima.app.domain.model.Deudas.Deuda) -> com.rutaalacima.app.domain.model.Deudas.Deuda)? = null) = viewModelScope.launch {
        val f = hoy().toString()
        guardar(f, guardados(f) + Mov("m" + System.currentTimeMillis(), "gas", monto, "deudas", nota, d = x.id, cap = cap, ab = ab))
        if (cambio != null) deudaCambiar(x.id, cambio)   // abono a capital: la cuota nueva o el número de cuotas
    }

    // ---------------------------------------------------------------- Activos
    private fun activos(cambio: (List<com.rutaalacima.app.domain.model.Patrimonio.Activo>) -> List<com.rutaalacima.app.domain.model.Patrimonio.Activo>) =
        poner(com.rutaalacima.app.domain.model.Patrimonio.CLAVE, com.rutaalacima.app.domain.model.Patrimonio.escribir(cambio(libro.value.activos)))
    fun activoAgregar(nombre: String, tipo: String, valor: Double) = activos { it + com.rutaalacima.app.domain.model.Patrimonio.Activo("a" + System.currentTimeMillis(), nombre.trim().take(60), tipo, valor) }
    fun activoCambiar(x: com.rutaalacima.app.domain.model.Patrimonio.Activo) = activos { l -> l.map { if (it.id == x.id) x else it } }
    fun activoQuitar(id: String) = activos { l -> l.filter { it.id != id } }

    // ---------------------------------------------------------------- Metas financieras
    private fun metas(cambio: (List<com.rutaalacima.app.domain.model.MetasFin.Meta>) -> List<com.rutaalacima.app.domain.model.MetasFin.Meta>) =
        poner(com.rutaalacima.app.domain.model.MetasFin.CLAVE, com.rutaalacima.app.domain.model.MetasFin.escribir(cambio(libro.value.metasDatos)))
    fun metaAgregar(tipo: String, nombre: String, objetivo: Double, fecha: String, inicial: Double, deuda: String? = null) = metas {
        it + com.rutaalacima.app.domain.model.MetasFin.Meta("g" + System.currentTimeMillis(), tipo, nombre.trim().take(60), objetivo, fecha, inicial, YearMonth.from(hoy()).toString(), deuda)
    }
    fun metaCambiar(id: String, cambio: (com.rutaalacima.app.domain.model.MetasFin.Meta) -> com.rutaalacima.app.domain.model.MetasFin.Meta) = metas { l -> l.map { if (it.id == id) cambio(it) else it } }
    fun metaQuitar(id: String) = metas { l -> l.filter { it.id != id } }
    fun metaRestaurar(x: com.rutaalacima.app.domain.model.MetasFin.Meta) = metas { it + x }
    /** Aportar (ahorro de hoy para la meta) o retirar (ahorro negativo: vuelve al disponible). */
    fun metaMover(x: com.rutaalacima.app.domain.model.MetasFin.Meta, monto: Double, retirar: Boolean, nota: String) = viewModelScope.launch {
        val f = hoy().toString()
        val mf = com.rutaalacima.app.domain.model.MetasFin
        val deuda = mf.clase(x.tipo) == "deu"
        guardar(f, guardados(f) + Mov("m" + System.currentTimeMillis(), mf.tipoMov(x.tipo), if (retirar) -monto else monto, mf.categoria(x.tipo), nota,
            d = if (deuda) x.deuda else null, ab = if (deuda) "plazo" else null, meta = x.id))
    }

    // ---------------------------------------------------------------- Privacidad
    fun visibilidad(publica: Boolean) = poner("fin#visibilidad", if (publica) "publica" else "")
    fun bloqueo(si: Boolean) = poner("fin#bloqueo", if (si) "1" else "")
    fun ocultar(si: Boolean) = poner("fin#ocultar", if (si) "1" else "")
    fun cierre(min: Int) = poner("fin#cierre", "$min")
    fun activarCifrado(ctx: android.content.Context, codigo: String, listo: () -> Unit) = viewModelScope.launch {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.respuestas.activarCifrado(ctx, codigo) }; abiertoHasta = System.currentTimeMillis() + libro.value.minutosCierre * 60_000L; listo()
    }
    fun quitarCifrado(ctx: android.content.Context, listo: () -> Unit) = viewModelScope.launch {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.respuestas.quitarCifrado(ctx) }; listo()
    }
    /** Hasta cuándo queda abierto el módulo tras la huella (5 minutos o hasta salir de la app). */
    var abiertoHasta by mutableStateOf(0L)
    /** Registro: el tipo por el que se filtra la lista (null = todo) y si va primero lo más antiguo. */
    var filtroRegistro by mutableStateOf<String?>(null)
    var registroViejos by mutableStateOf(false)
    val abierto get() = System.currentTimeMillis() < abiertoHasta
    /** El ojo: es el mismo de toda la app (Discreto) y se recuerda en este teléfono. */
    var oculto: Boolean
        get() = com.rutaalacima.app.seguridad.Discreto.activo
        set(v) { com.rutaalacima.app.seguridad.Discreto.activo = v }

    // ---------------------------------------------------------------- Recibos
    private val dirRecibos get() = java.io.File(c.contexto.filesDir, "recibos").apply { mkdirs() }
    /** Guarda el recibo: en el depósito privado de la cuenta si hay sesión; si no, en el teléfono. */
    /** Sube una foto o PDF a la carpeta privada (o lo guarda en el teléfono sin cuenta) y devuelve su ficha. */
    private suspend fun subirArchivo(uri: android.net.Uri): Cuentas.Recibo {
            val cr = c.contexto.contentResolver
            val tipo = cr.getType(uri) ?: "image/jpeg"
            require(tipo.startsWith("image/") || tipo == "application/pdf")
            val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { cr.openInputStream(uri)!!.use { it.readBytes() } }
            require(bytes.size <= 15_000_000)
            val nom = cr.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "recibo"
            val id = "r" + System.currentTimeMillis()
            val ext = if (tipo == "application/pdf") "pdf" else tipo.substringAfter("/").replace("jpeg", "jpg")
            val sesion = c.supabase.sesion.value
            val ruta = if (sesion != null && c.supabase.configurado) "${sesion.userId}/$id.$ext".also { c.supabase.subirPrivado("recibos", it, bytes, tipo) }
                else "local:$id.$ext".also { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { java.io.File(dirRecibos, it.removePrefix("local:")).writeBytes(bytes) } }
            return Cuentas.Recibo(id, nom.take(80), tipo, ruta)
    }
    fun agregarRecibo(f: String, x: Mov, uri: android.net.Uri, alTerminar: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val recibo = subirArchivo(uri)
            if (x.virtual) guardar(f, guardados(f) + x.copy(id = "m" + System.currentTimeMillis(), fx = x.fx, r = listOf(recibo)))   // el fijo de este mes queda propio, con su recibo
            else guardar(f, guardados(f).map { if (it.id == x.id) it.copy(r = it.r + recibo) else it })
        }.isSuccess
        alTerminar(ok)
    }
    fun quitarRecibo(f: String, x: Mov, r: Cuentas.Recibo) = viewModelScope.launch {
        guardar(f, guardados(f).map { if (it.id == x.id) it.copy(r = it.r.filter { y -> y.id != r.id }) else it })
        if (r.ruta.startsWith("local:")) java.io.File(dirRecibos, r.ruta.removePrefix("local:")).delete() else c.supabase.borrarArchivo("recibos", r.ruta)
    }
    private fun borrarArchivo(r: Cuentas.Recibo) { if (r.ruta.startsWith("local:")) java.io.File(dirRecibos, r.ruta.removePrefix("local:")).delete() else viewModelScope.launch { runCatching { c.supabase.borrarArchivo("recibos", r.ruta) } } }
    /** Documentos de un activo o de un pasivo (escritura, extracto, contrato). */
    fun adjuntarActivo(id: String, uri: android.net.Uri, alTerminar: (Boolean) -> Unit) = viewModelScope.launch {
        val r = runCatching { subirArchivo(uri) }.getOrNull()
        if (r != null) activos { l -> l.map { if (it.id == id) it.copy(r = it.r + r) else it } }
        alTerminar(r != null)
    }
    fun adjuntarDeuda(id: String, uri: android.net.Uri, alTerminar: (Boolean) -> Unit) = viewModelScope.launch {
        val r = runCatching { subirArchivo(uri) }.getOrNull()
        if (r != null) deudaCambiar(id) { it.copy(r = it.r + r) }
        alTerminar(r != null)
    }
    fun quitarDocActivo(id: String, r: Cuentas.Recibo) { activos { l -> l.map { if (it.id == id) it.copy(r = it.r.filter { y -> y.id != r.id }) else it } }; borrarArchivo(r) }
    fun quitarDocDeuda(id: String, r: Cuentas.Recibo) { deudaCambiar(id) { it.copy(r = it.r.filter { y -> y.id != r.id }) }; borrarArchivo(r) }
    /** Sube o baja un activo en la lista (el asa para ordenar). */
    fun activoMover(id: String, paso: Int) = activos { l0 ->
        val l = l0.toMutableList(); val k = l.indexOfFirst { it.id == id }; val j = k + paso
        if (k < 0 || j !in l.indices) l0 else { java.util.Collections.swap(l, k, j); l }
    }
    fun activoRestaurar(x: com.rutaalacima.app.domain.model.Patrimonio.Activo) = activos { it + x }

    /** El archivo del recibo en el teléfono (lo descarga si está en la nube). */
    suspend fun archivoRecibo(r: Cuentas.Recibo): java.io.File? = runCatching {
        if (r.ruta.startsWith("local:")) java.io.File(dirRecibos, r.ruta.removePrefix("local:")).takeIf { it.exists() }
        else java.io.File(c.contexto.cacheDir, "recibo-" + r.ruta.substringAfterLast('/')).also { f ->
            if (!f.exists()) { val b = c.supabase.descargarPrivado("recibos", r.ruta); kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { f.writeBytes(b) } }
        }
    }.getOrNull()

    private var guardadoPres: kotlinx.coroutines.Job? = null
    fun presupuesto(ym: YearMonth, v: String) {
        guardadoPres?.cancel()
        guardadoPres = c.appScope.launch { kotlinx.coroutines.delay(500); c.respuestas.guardar(Finanzas.WB, Finanzas.clavePresupuesto(ym.year, ym.monthValue), v.trim()) }
    }
}

/** Un concepto de pago normalizado (sin tildes ni mayúsculas) para agrupar las cuotas iguales, como en la web. */
fun normPago(t: String): String = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace(Regex("\\s+"), " ").trim()

// ====================================================================== Niveles

/** Dónde estás en el libro: el balance de todos los años, un año, un mes o un día. */
sealed interface NivelCuentas {
    data object Balance : NivelCuentas
    data class Anio(val a: Int) : NivelCuentas
    data class Mes(val ym: YearMonth) : NivelCuentas
    data class Dia(val f: LocalDate) : NivelCuentas
    data object DeudasN : NivelCuentas
    data object PatrimonioN : NivelCuentas
    data class SaludN(val a: Int?) : NivelCuentas
    data object GraficaN : NivelCuentas
    data object MetasN : NivelCuentas
    /** Mis cuentas fijas (arriendo, salario, internet…): a un toque desde la barra. */
    data object FijosN : NivelCuentas
    /** Mis hitos: las cumbres que el dinero hace posibles (planeadas y logradas). */
    data object HitosN : NivelCuentas
    /** Mi negocio: las cuentas de cada negocio, aparte de las finanzas personales. */
    data object NegocioN : NivelCuentas
    /** Tu expedición financiera: las siete fases del Viaje Transformativo. */
    data object FasesN : NivelCuentas
    /** Detector de fugas: dónde se escapa el dinero. */
    data object FugasN : NivelCuentas
    data object TopesN : NivelCuentas
    /** Plan de recuperación de 90 días. */
    data object Plan90N : NivelCuentas
    /** Lista de espera: la regla de oro contra las compras por impulso. */
    data object EsperaN : NivelCuentas
    /** Inteligencia financiera: la prueba de Base financiera, las calculadoras y la ruta de lectura. */
    data object IntelN : NivelCuentas
    /** Escudo de protección: seguros, riesgos, estafas, plan B y primeros auxilios. */
    data object EscudoN : NivelCuentas
    /** Tu camino de ingresos: el valor de tu hora, habilidades, micronegocio y plan para ganar más. */
    data object IngresosN : NivelCuentas
    /** Inversiones accesibles: ¿listo?, presupuesto, perfil de riesgo y plan de seis meses. */
    data object InvertirN : NivelCuentas
    /** ¿De quién son estas finanzas?: solo yo, en pareja o en familia. */
    data object AmbitoN : NivelCuentas
    /** Registro: todo lo anotado, por año, mes, semana o día (escala: anio|mes|semana|dia). */
    data class RegistroN(val escala: String, val f: LocalDate, val cat: String? = null) : NivelCuentas

    fun codigo(): String = when (this) { Balance -> "b"; is Anio -> "a:$a"; is Mes -> "m:$ym"; is Dia -> "d:$f"; DeudasN -> "deudas"; PatrimonioN -> "patrimonio"; is SaludN -> if (a == null) "salud" else "salud:$a"; GraficaN -> "grafica"; MetasN -> "metasfin"; FijosN -> "fijos"; HitosN -> "hitos"; NegocioN -> "negocio"; FasesN -> "fases"; FugasN -> "fugas"; TopesN -> "topes"; Plan90N -> "plan90"; EsperaN -> "espera"; IntelN -> "intel"; EscudoN -> "escudo"; IngresosN -> "ingresos"; InvertirN -> "invertir"; AmbitoN -> "ambito"; is RegistroN -> "r:$escala,$f" + (cat?.let { ",$it" } ?: "") }
    fun arriba(): NivelCuentas? = when (this) { Balance -> null; is Anio -> Balance; is Mes -> Anio(ym.year); is Dia -> Mes(YearMonth.from(f)); DeudasN, PatrimonioN, is SaludN, GraficaN, MetasN, FijosN, HitosN, NegocioN, FasesN, FugasN, TopesN, Plan90N, EsperaN, IntelN, EscudoN, IngresosN, InvertirN, AmbitoN, is RegistroN -> Balance }

    companion object {
        fun de(c: String?): NivelCuentas = runCatching {
            val (t, v) = (c ?: "b").split(":", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            when (t) { "a" -> Anio(v.toInt()); "m" -> Mes(YearMonth.parse(v)); "d" -> Dia(LocalDate.parse(v)); "deudas" -> DeudasN; "patrimonio" -> PatrimonioN; "salud" -> SaludN(v.toIntOrNull()); "grafica" -> GraficaN; "fases" -> FasesN; "fugas" -> FugasN; "topes" -> TopesN; "plan90" -> Plan90N; "espera" -> EsperaN; "intel" -> IntelN; "escudo" -> EscudoN; "ingresos" -> IngresosN; "invertir" -> InvertirN; "ambito" -> AmbitoN; "metasfin" -> MetasN; "fijos" -> FijosN; "hitos" -> HitosN; "negocio" -> NegocioN; "r" -> v.split(",").let { RegistroN(EscalaReg.de(it[0]).codigo, LocalDate.parse(it[1]), it.getOrNull(2)) }; else -> Balance }
        }.getOrDefault(Balance)
    }
}

// ====================================================================== Colores y textos

/** Un color por tipo de movimiento y por mochila (iguales a los de la web). */
@Composable
fun colorTipo(t: Tipo): Color {
    val oscuro = MaterialTheme.colorScheme.background.luminanciaBaja()
    return when (t) {
        Tipo.ING -> if (oscuro) Color(0xFF8CC796) else Color(0xFF2F6B4A)
        Tipo.GAS -> MaterialTheme.colorScheme.primary
        Tipo.AHO -> if (oscuro) Color(0xFF9CC3E0) else Color(0xFF2F5D7C)
        Tipo.INV -> if (oscuro) Color(0xFFC9AEDB) else Color(0xFF6A4A7E)
        Tipo.GEN -> if (oscuro) Color(0xFFE8B08A) else Color(0xFFA0522D)
    }
}

@Composable
fun colorMochila(m: Mochila): Color {
    val oscuro = MaterialTheme.colorScheme.background.luminanciaBaja()
    return when (m) {
        Mochila.VERDE -> if (oscuro) Color(0xFF86BC93) else Color(0xFF4C7A5A)
        Mochila.AMARILLA -> if (oscuro) Color(0xFFD9B871) else Color(0xFFB08A3E)
        Mochila.ROJA -> MaterialTheme.colorScheme.primary
    }
}

internal fun Color.luminanciaBaja() = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

@Composable fun nombreTipo(t: Tipo, plural: Boolean = true): String = stringResource(
    when (t) { Tipo.ING -> if (plural) R.string.cu_ing else R.string.cu_ing1; Tipo.GAS -> if (plural) R.string.cu_gas else R.string.cu_gas1
        Tipo.AHO -> if (plural) R.string.cu_aho else R.string.cu_aho1; Tipo.INV -> if (plural) R.string.cu_inv else R.string.cu_inv1; Tipo.GEN -> R.string.cu_gen })

/** Nombre de una categoría en el idioma de la app. */
/** Las categorías creadas por la persona (para sus nombres) y el ViewModel del libro (para crear más). */
val LocalPropias = androidx.compose.runtime.staticCompositionLocalOf<Map<String, List<Cuentas.Propia>>> { emptyMap() }
val LocalCuentas = androidx.compose.runtime.staticCompositionLocalOf<CuentasViewModel?> { null }

@Composable
fun nombreCategoria(t: Tipo, c: String): String {
    // Un gasto previsto de la Reserva del año elegido al anotar (pv:<id>): su nombre
    if (c.startsWith("pv:")) LocalCuentas.current?.libro?.value?.anuales?.firstOrNull { it.id == c.removePrefix("pv:") }?.let { return it.n }
    if (c.startsWith("u_")) LocalPropias.current[t.codigo]?.firstOrNull { it.c == c }?.let { return it.n }
    val ctx = LocalContext.current
    val id = ctx.resources.getIdentifier("cu_cat_${t.codigo}_$c", "string", ctx.packageName)
    return if (id != 0) stringResource(id) else c
}

@Composable private fun nombreMochila(m: Mochila) = stringResource(when (m) { Mochila.VERDE -> R.string.cu_m_verde; Mochila.AMARILLA -> R.string.cu_m_amarilla; Mochila.ROJA -> R.string.cu_m_roja })
@Composable private fun descMochila(m: Mochila) = stringResource(when (m) { Mochila.VERDE -> R.string.cu_m_verde_d; Mochila.AMARILLA -> R.string.cu_m_amarilla_d; Mochila.ROJA -> R.string.cu_m_roja_d })

/** Mes en una frase: en minúscula en los idiomas que así lo escriben. */
private fun mesFrase(m: Int) = com.rutaalacima.app.ui.ruta.mesEnFrase(m)

// ====================================================================== Pantalla

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AscensoFinancieroScreen(inicial: String?, onBack: () -> Unit, onAprende: () -> Unit) {
    val vm = rutaViewModel { CuentasViewModel(it) }
    val libro by vm.libro.collectAsStateWithLifecycle()
    var codigo by rememberSaveable { mutableStateOf(inicial ?: "b") }
    // Desde el widget: «+ Gasto», «+ Ingreso»… abren el día de hoy para anotar
    val contenedorW = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rutaalacima.app.RutaApp).container
    val anotarW by contenedorW.anotarPendiente.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(anotarW) { if (anotarW != null) codigo = "d:" + hoy() }
    val nivel = NivelCuentas.de(codigo)
    val ir: (NivelCuentas) -> Unit = { codigo = it.codigo() }
    val avisos = remember { SnackbarHostState() }
    BackHandler { nivel.arriba()?.let(ir) ?: onBack() }
    val plata: (Double) -> String = { if (vm.oculto) "•••••" else Cuentas.formato(it, libro.moneda) }
    // Se vuelve a cerrar al salir de la app
    val ciclo = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(ciclo) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) { vm.abiertoHasta = 0L; com.rutaalacima.app.seguridad.FinCifrado.cerrar() } }
        ciclo.lifecycle.addObserver(o); onDispose { ciclo.lifecycle.removeObserver(o) }
    }
    // Se cierra solo tras unos minutos sin uso: un reloj revisa cada 10 s y cada toque cuenta como uso
    var reloj by remember { mutableStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(10_000); reloj = System.currentTimeMillis()
            // Al vencer el tiempo sin uso, la llave del cifrado también se olvida
            if (libro.bloqueo && !vm.abierto && com.rutaalacima.app.seguridad.FinCifrado.abierta()) com.rutaalacima.app.seguridad.FinCifrado.cerrar()
        }
    }
    val bloqueado = reloj >= 0 && ((libro.cifrado && !com.rutaalacima.app.seguridad.FinCifrado.abierta()) || (libro.bloqueo && !vm.abierto))
    var pideCodigo by remember { mutableStateOf(false) }
    val ctxBloqueo = androidx.compose.ui.platform.LocalContext.current
    val alUsar = Modifier.pointerInput(libro.minutosCierre) {
        awaitPointerEventScope { while (true) { awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (vm.abierto) vm.abiertoHasta = System.currentTimeMillis() + libro.minutosCierre * 60_000L } }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalPropias provides libro.propias, LocalCuentas provides vm) {
    Scaffold(
        modifier = Modifier.fondoPapel().then(alUsar),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(avisos) },
        topBar = {
            // Las herramientas viven en el riel de la barra: arriba solo queda el título
            androidx.compose.material3.TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(stringResource(R.string.cu_titulo), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = { nivel.arriba()?.let(ir) ?: onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.volver)) } },
            )
        },
    ) { padding ->
        if (bloqueado) {
            val abrir = { vm.abiertoHasta = System.currentTimeMillis() + libro.minutosCierre * 60_000L }
            if (pideCodigo) PantallaCodigoCifrado(Modifier.padding(padding), libro.respuestas["fin#llave"].orEmpty()) { pideCodigo = false; abrir() }
            else PantallaBloqueo(Modifier.padding(padding)) {
                // Con cifrado, la huella abre también la llave guardada en el teléfono; si no la tiene, se pide el código
                if (libro.cifrado && !com.rutaalacima.app.seguridad.FinCifrado.abrirConTelefono(ctxBloqueo)) pideCodigo = true else abrir()
            }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            // La barra del Ascenso (igual que Mi ruta y la web): año, meses, días, atajos y «así va el mes», plegable
            val ctxB = androidx.compose.ui.platform.LocalContext.current; val listoB = stringResource(R.string.cu_informe_pdf)
            val perfilB by vm.perfil.collectAsStateWithLifecycle(initialValue = com.rutaalacima.app.data.local.PerfilEntity())
            var dlgInforme by remember { mutableStateOf(false) }
            if (dlgInforme) DialogoInforme(libro, onCerrar = { dlgInforme = false }, mesInicial = (nivel as? NivelCuentas.Mes)?.ym?.toString(), onListo = { com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(listoB) })
            BarraFinanzas(nivel, libro, plata, ir, nacimiento = perfilB.anioNacimiento, vida = perfilB.esperanzaVida ?: 100, onInforme = { dlgInforme = true }) { verdeR ->
                // Herramientas (antes en la barra de arriba): deshacer, rehacer, ocultar montos, candado y descargar el análisis
                BotonRiel(ICONO_REGISTRO, stringResource(R.string.reg_abrir), nivel is NivelCuentas.RegistroN, verdeR) { ir(registroDesde(nivel)) }
                val deshecho = stringResource(R.string.cu_deshecho); val rehecho = stringResource(R.string.cu_rehecho)
                BotonRiel(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.cu_deshacer_ultimo), false, verdeR, enabled = vm.puedeDeshacer) {
                    vm.deshacer { if (it) com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(deshecho) } }
                BotonRiel(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.cu_rehacer), false, verdeR, enabled = vm.puedeRehacer) {
                    vm.rehacer { if (it) com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(rehecho) } }
                BotonRiel(if (vm.oculto) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    stringResource(if (vm.oculto) R.string.cu_mostrar_montos else R.string.cu_ocultar_montos), vm.oculto, verdeR) { vm.oculto = !vm.oculto }
                // Candado: con bloqueo activo, cierra el módulo y sale; sin él, ofrece activarlo (igual que la web)
                var proteger by remember { mutableStateOf(false) }
                val sinBloqueoTel = stringResource(R.string.cu_sin_bloqueo_tel); val cerrado = stringResource(R.string.cu_bloqueado_aviso)
                BotonRiel(Icons.Filled.Lock, stringResource(if (libro.bloqueo) R.string.cu_bloquear_salir else R.string.cu_capa_bloqueo), false, verdeR) {
                    if (libro.bloqueo) { vm.abiertoHasta = 0L; com.rutaalacima.app.seguridad.FinCifrado.cerrar(); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(cerrado); onBack() }
                    else proteger = true
                }
                if (proteger) androidx.compose.material3.AlertDialog(onDismissRequest = { proteger = false },
                    icon = { Icon(Icons.Filled.Lock, null) },
                    title = { Text(stringResource(R.string.cu_capa_bloqueo)) },
                    text = { Text(stringResource(R.string.cu_capa_bloqueo_d)) },
                    confirmButton = { androidx.compose.material3.TextButton(onClick = {
                        proteger = false
                        if (!com.rutaalacima.app.seguridad.Bloqueo.biometriaDisponible(ctxB) && !com.rutaalacima.app.seguridad.Bloqueo.tieneClave(ctxB)) com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(sinBloqueoTel)
                        else { vm.bloqueo(true); vm.abiertoHasta = System.currentTimeMillis() + libro.minutosCierre * 60_000L }
                    }) { Text(stringResource(R.string.cu_activar_bloqueo)) } },
                    dismissButton = { androidx.compose.material3.TextButton(onClick = { proteger = false }) { Text(stringResource(R.string.cancelar)) } })
                // En «Mis hitos» la barra imprime los hitos (ícono de impresora); en lo demás, descarga el análisis
                val imprimirHitos = rememberImprimirHitos(libro, plata)
                if (nivel == NivelCuentas.HitosN && libro.hitos.isNotEmpty())
                    BotonRiel(Icons.Filled.Download, stringResource(R.string.hi_imprimir), false, verdeR) { imprimirHitos() }
                else BotonRiel(Icons.Filled.Download, stringResource(R.string.cu_informe), false, verdeR) { dlgInforme = true }
                // En el año, el mes y el día: descargar el Registro de ese periodo (resumen, en qué se fue y cada movimiento)
                if (nivel is NivelCuentas.Anio || nivel is NivelCuentas.Mes || nivel is NivelCuentas.Dia) {
                    val r0 = registroDesde(nivel); val txB = InformeFinanciero.textos(ctxB)
                    BotonRiel(Icons.AutoMirrored.Filled.ReceiptLong, txB.reg("descargar"), false, verdeR) {
                        InformeFinanciero.imprimirRegistro(ctxB, libro, EscalaReg.de(r0.escala), r0.f); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(txB.t("listo")) }
                }
            }
            Migas(nivel, ir)
            AnimatedContent(nivel, label = "nivel", transitionSpec = { fadeIn() togetherWith fadeOut() }) { n ->
                LazyColumn(
                    Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = padding.calculateBottomPadding() + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Las siete fases a la vista en cada herramienta: en qué fase va la persona y de cuál es esta
                    faseDe(n)?.let { fase -> item(key = "cinta-fases") { CintaFases(libro, fase) { ir(NivelCuentas.FasesN) } } }
                    when (n) {
                        NivelCuentas.Balance -> balance(libro, plata, ir, vm, onAprende)
                        is NivelCuentas.Anio -> anio(n.a, libro, plata, ir, vm)
                        is NivelCuentas.Mes -> mes(n.ym, libro, plata, ir, vm)
                        is NivelCuentas.Dia -> dia(n.f, libro, plata, ir, vm, avisos)
                        NivelCuentas.DeudasN -> deudasNivel(libro, plata, vm, avisos)
                        NivelCuentas.PatrimonioN -> patrimonioNivel(libro, plata, ir, vm)
                        NivelCuentas.MetasN -> metasFinNivel(libro, plata, vm)
                        NivelCuentas.FijosN -> item(key = "fijos-solo") { FijosCard(libro, null, plata, vm) }
                        NivelCuentas.HitosN -> item(key = "hitos-solo") { HitosBalance(libro, plata, vm) }
                        NivelCuentas.NegocioN -> item(key = "negocio-solo") { NegocioPantalla(libro, plata, vm) }
                        NivelCuentas.FasesN -> item(key = "fases-solo") { FasesFinPantalla(libro, plata, vm, ir) }
                        NivelCuentas.FugasN -> item(key = "fugas-solo") { FugasPantalla(libro, plata, vm::marcarFuga) { ir(NivelCuentas.TopesN) } }
                        NivelCuentas.TopesN -> item(key = "topes-solo") { TopesPlanPantalla(libro, plata, vm) }
                        NivelCuentas.Plan90N -> item(key = "plan90-solo") { Plan90Pantalla(libro, plata, vm) }
                        NivelCuentas.EsperaN -> item(key = "espera-solo") { EsperaPantalla(libro, plata, vm) }
                        NivelCuentas.IntelN -> item(key = "intel-solo") { IntelPantalla(libro, plata, vm) }
                        NivelCuentas.EscudoN -> item(key = "escudo-solo") { EscudoPantalla(libro, plata, vm) }
                        NivelCuentas.IngresosN -> item(key = "ingresos-solo") { IngresosPantalla(libro, plata, vm) }
                        NivelCuentas.InvertirN -> item(key = "invertir-solo") { InvertirPantalla(libro, plata, vm) }
                        NivelCuentas.AmbitoN -> item(key = "ambito-solo") { AmbitoPantalla(libro, plata, vm) }
                        is NivelCuentas.SaludN -> saludNivel(n.a, libro, plata, ir) { vm.planPasos(it) }
                        is NivelCuentas.RegistroN -> registro(n, libro, plata, ir)
                        NivelCuentas.GraficaN -> item(key = "grafica-sola") { if (libro.dias.isEmpty()) RutaCard { Text(stringResource(R.string.gr_vacia), style = MaterialTheme.typography.bodyMedium) } else GraficaAscensoCard(libro, plata) }
                    }
                }
            }
        }
    }
    }
}

/** Migas de pan: Balance general › 2026 › Octubre › 24. Cada una sube a su nivel. */
@Composable
private fun Migas(n: NivelCuentas, ir: (NivelCuentas) -> Unit) {
    val partes = buildList {
        add(stringResource(R.string.cu_balance) to NivelCuentas.Balance)
        when (n) {
            is NivelCuentas.Anio -> add("${n.a}" to n)
            is NivelCuentas.Mes -> { add("${n.ym.year}" to NivelCuentas.Anio(n.ym.year)); add(nombreMes(n.ym.monthValue) to n) }
            is NivelCuentas.Dia -> { add("${n.f.year}" to NivelCuentas.Anio(n.f.year)); add(nombreMes(n.f.monthValue) to NivelCuentas.Mes(YearMonth.from(n.f))); add("${n.f.dayOfMonth}" to n) }
            NivelCuentas.DeudasN -> add(stringResource(R.string.cu_deudas) to n)
            NivelCuentas.PatrimonioN -> add(stringResource(R.string.cu_patrimonio_titulo) to n)
            NivelCuentas.MetasN -> add(stringResource(R.string.mf_titulo) to n)
            NivelCuentas.FijosN -> add(stringResource(R.string.fb_fijos) to n)
            NivelCuentas.HitosN -> add(stringResource(R.string.hi_mis) to n)
            NivelCuentas.NegocioN -> add(stringResource(R.string.ng_titulo) to n)
            NivelCuentas.FasesN -> add(stringResource(R.string.ff_titulo) to n)
            NivelCuentas.FugasN -> add(stringResource(R.string.fuga_titulo) to n)
            NivelCuentas.TopesN -> add(stringResource(R.string.tpl_titulo) to n)
            NivelCuentas.Plan90N -> add(stringResource(R.string.p9_titulo) to n)
            NivelCuentas.EsperaN -> add(stringResource(R.string.es_titulo) to n)
            NivelCuentas.IntelN -> add(stringResource(R.string.intel_titulo) to n)
            NivelCuentas.EscudoN -> add(stringResource(R.string.escudo_titulo) to n)
            NivelCuentas.IngresosN -> add(stringResource(R.string.ing_titulo) to n)
            NivelCuentas.InvertirN -> add(stringResource(R.string.inv_titulo) to n)
            NivelCuentas.AmbitoN -> add(stringResource(R.string.amb_titulo) to n)
            is NivelCuentas.SaludN -> add(stringResource(R.string.cu_salud) to n)
            NivelCuentas.GraficaN -> add(stringResource(R.string.gr_titulo) to n)
            is NivelCuentas.RegistroN -> add(stringResource(R.string.reg_titulo) to n)
            else -> {}
        }
    }
    // ‹ › del periodo al final de las migas: ya no gastan una fila entera
    val vecinos: Pair<NivelCuentas, NivelCuentas>? = when (n) {
        is NivelCuentas.Anio -> NivelCuentas.Anio(n.a - 1) to NivelCuentas.Anio(n.a + 1)
        is NivelCuentas.Mes -> NivelCuentas.Mes(n.ym.minusMonths(1)) to NivelCuentas.Mes(n.ym.plusMonths(1))
        is NivelCuentas.Dia -> NivelCuentas.Dia(n.f.minusDays(1)) to NivelCuentas.Dia(n.f.plusDays(1))
        is NivelCuentas.RegistroN -> EscalaReg.de(n.escala).let { e -> if (e == EscalaReg.TODO) null else (NivelCuentas.RegistroN(n.escala, moverReg(e, n.f, -1), n.cat) to NivelCuentas.RegistroN(n.escala, moverReg(e, n.f, 1), n.cat)) }
        else -> null
    }
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            partes.forEachIndexed { i, (t, destino) ->
                if (i < partes.lastIndex) {
                    TextButton(onClick = { ir(destino) }) { Text(t) }
                    Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Text(t, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp).semantics { heading() })
            }
        }
        if (vecinos != null) {
            IconButton(onClick = { ir(vecinos.first) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cu_anterior)) }
            IconButton(onClick = { ir(vecinos.second) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.siguiente)) }
        }
    }
}

/** ‹ 2026 › para moverse entre periodos del mismo nivel. */
@Composable
private fun NavPeriodo(titulo: String, onAntes: () -> Unit, onDespues: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onAntes) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cu_anterior)) }
        Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).semantics { heading() })
        IconButton(onClick = onDespues) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.siguiente)) }
    }
}

// ---------------------------------------------------------------- Piezas

/** Las cuatro cifras y lo disponible. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CifrasCuentas(s: Cuentas.Suma, plata: (Double) -> String) {
    val items = Tipo.entries.map { Triple(nombreTipo(it), s.de(it), colorTipo(it)) } + Triple(stringResource(R.string.cu_disp), s.disponible, null)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2) {
        items.forEachIndexed { i, (t, v, color) ->
            val disp = color == null
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                .background(if (disp) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(color ?: MaterialTheme.colorScheme.onSurfaceVariant))
                    Spacer(Modifier.width(6.dp))
                    Text(t, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(plata(v), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (v < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
            if (i == items.lastIndex && items.size % 2 == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Un periodo de la tabla: su etiqueta, su suma y a dónde lleva al tocarlo. */
data class FilaPeriodo(val etiqueta: String, val corta: String, val suma: Cuentas.Suma, val destino: NivelCuentas, val actual: Boolean = false)

private val ANCHO_ETQ = 88.dp
private val ANCHO_NUM = 116.dp

/**
 * Tabla tipo hoja de cálculo: la primera columna queda fija y las cifras se deslizan de lado juntas;
 * cada fila baja a su periodo y la columna Acumulado suma de arriba hacia abajo.
 */
@Composable
fun TablaPeriodos(filas: List<FilaPeriodo>, columna: String, total: Cuentas.Suma, plata: (Double) -> String, onFila: (NivelCuentas) -> Unit) {
    val desliza = rememberScrollState()
    val cols = Tipo.entries.map { nombreTipo(it) } + stringResource(R.string.cu_disp) + stringResource(R.string.cu_acum)
    val linea = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        FilaTabla(columna, cols, desliza, cabecera = true)
        HorizontalDivider(color = linea)
        var acum = 0.0
        filas.forEach { f ->
            acum += f.suma.disponible
            val valores = Tipo.entries.map { f.suma.de(it) } + f.suma.disponible + acum
            FilaTabla(f.etiqueta, valores.mapIndexed { i, v -> if (v == 0.0 && (i < 5 || f.suma.n == 0)) "—" else plata(v) }, desliza,
                negativos = valores.map { it < 0 }, actual = f.actual, vacia = f.suma.n == 0, onClick = { onFila(f.destino) })
            HorizontalDivider(color = linea.copy(alpha = 0.6f))
        }
        val tv = Tipo.entries.map { total.de(it) } + total.disponible
        FilaTabla(stringResource(R.string.cu_total), tv.map { if (it == 0.0) "—" else plata(it) } + "", desliza, negativos = tv.map { it < 0 } + false, total = true)
    }
}

@Composable
private fun FilaTabla(etq: String, valores: List<String>, desliza: ScrollState, cabecera: Boolean = false, total: Boolean = false, actual: Boolean = false,
                      vacia: Boolean = false, negativos: List<Boolean> = emptyList(), onClick: (() -> Unit)? = null) {
    val estilo = if (cabecera) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    val peso = if (total) FontWeight.SemiBold else FontWeight.Normal
    val fondo = if (cabecera || total) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
    Row(
        Modifier.fillMaxWidth().background(fondo).heightIn(min = 44.dp)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = etq, onClick = onClick).semantics { role = Role.Button } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(etq, Modifier.width(ANCHO_ETQ).padding(horizontal = 12.dp), style = estilo, fontWeight = if (actual) FontWeight.Bold else peso, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = when { cabecera -> MaterialTheme.colorScheme.onSurfaceVariant; actual -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurface })
        Row(Modifier.weight(1f).horizontalScroll(desliza)) {
            valores.forEachIndexed { i, v ->
                Text(v, Modifier.width(ANCHO_NUM).padding(horizontal = 10.dp), style = estilo, fontWeight = peso, textAlign = TextAlign.End, maxLines = 1,
                    color = when {
                        cabecera -> MaterialTheme.colorScheme.onSurfaceVariant
                        negativos.getOrElse(i) { false } -> MaterialTheme.colorScheme.error
                        vacia || v == "—" || i == 5 -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    })
            }
        }
    }
}

/** Barras de lo que entró y lo que salió por periodo, a escala; toca una para bajar. */
@Composable
fun GraficaPeriodos(filas: List<FilaPeriodo>, plata: (Double) -> String, onFila: (NivelCuentas) -> Unit) {
    if (filas.none { it.suma.n > 0 }) return
    val ing = colorTipo(Tipo.ING); val sal = colorTipo(Tipo.GAS); val guia = MaterialTheme.colorScheme.outlineVariant
    val max = filas.maxOf { maxOf(it.suma.ing, it.suma.gas + it.suma.aho + it.suma.inv + it.suma.gen) }.coerceAtLeast(1.0)
    val desc = filas.filter { it.suma.n > 0 }.joinToString { "${it.etiqueta}: ${plata(it.suma.ing)} / ${plata(it.suma.gas + it.suma.aho + it.suma.inv + it.suma.gen)}" }
    Column {
        Canvas(Modifier.fillMaxWidth().height(130.dp).semantics { contentDescription = desc }.pointerInput(filas) {
            detectTapGestures { p -> val i = (p.x / size.width * filas.size).toInt().coerceIn(0, filas.lastIndex); onFila(filas[i].destino) }
        }) {
            val w = size.width / filas.size
            val bw = (w * 0.32f).coerceAtMost(18.dp.toPx())
            filas.forEachIndexed { i, f ->
                val cx = w * i + w / 2
                val hi = (f.suma.ing / max * size.height).toFloat()
                val hs = ((f.suma.gas + f.suma.aho + f.suma.inv + f.suma.gen) / max * size.height).toFloat()
                if (hi > 0) drawRoundRect(ing, Offset(cx - bw - 1, size.height - hi), Size(bw, hi), CornerRadius(3f, 3f))
                if (hs > 0) drawRoundRect(sal, Offset(cx + 1, size.height - hs), Size(bw, hs), CornerRadius(3f, 3f))
            }
            drawLine(guia, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        }
        Row(Modifier.fillMaxWidth()) {
            filas.forEach { Text(it.corta, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Leyenda(ing, stringResource(R.string.cu_entro)); Leyenda(sal, stringResource(R.string.cu_salio))
        }
    }
}

@Composable
private fun Leyenda(c: Color, t: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c)); Spacer(Modifier.width(6.dp))
    Text(t, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Las tres mochilas del libro Cima financiera frente a lo que entró (igual que la web): cada mochila se abre con
 *  sus categorías y montos, y un gasto se puede pasar de la verde a la amarilla (o al revés); arriba, qué es cada una. */
@Composable
fun MochilasCard(s: Cuentas.Suma, plata: (Double) -> String) {
    val vm = LocalCuentas.current
    val propias = LocalPropias.current
    val tx = InformeFinanciero.textos(LocalContext.current)
    val base = (if (s.ing > 0) s.ing else s.mochilas.values.sum()).coerceAtLeast(1.0)
    var info by rememberSaveable { mutableStateOf(false) }
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }
    // Las categorías de cada mochila con lo que suman en el periodo (las de gasto con su mochila; ahorro e inversión en la roja)
    val gasCats = Cuentas.categorias(Tipo.GAS, propias, conQuitados = true)
    fun cats(m: Mochila): List<Triple<Tipo, String, Double>> = if (m == Mochila.ROJA)
        listOf(Tipo.AHO, Tipo.INV).flatMap { t -> Cuentas.categorias(t, propias, conQuitados = true).map { (c, _) -> Triple(t, c, s.categorias[t to c] ?: 0.0) } }.filter { it.third > 0 }.sortedByDescending { it.third }
        else gasCats.filter { (it.second ?: Mochila.AMARILLA) == m }.map { (c, _) -> Triple(Tipo.GAS, c, s.categorias[Tipo.GAS to c] ?: 0.0) }.sortedByDescending { it.third }
    RutaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.cu_mochilas), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { info = !info }) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(tx.asc("mochQue"), style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(stringResource(R.string.cu_mochilas_ayuda, 50, 30, 20), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.animation.AnimatedVisibility(info) {
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Mochila.entries.forEach { m ->
                    val (ex, co) = when (m) { Mochila.VERDE -> "explVerde" to "consejoVerde"; Mochila.AMARILLA -> "explAmarilla" to "consejoAmarilla"; Mochila.ROJA -> "explRoja" to "consejoRoja" }
                    Row {
                        Box(Modifier.padding(top = 4.dp).size(12.dp).clip(RoundedCornerShape(3.dp)).background(colorMochila(m))); Spacer(Modifier.width(10.dp))
                        Column {
                            Text(nombreMochila(m) + " · " + descMochila(m), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(tx.asc(ex), style = MaterialTheme.typography.bodySmall)
                            Text("ⓘ " + tx.asc(co), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                            val va = cats(m).filter { it.third > 0 }.map { "${nombreCategoria(it.first, it.second)} ${plata(it.third)}" }
                            if (va.isNotEmpty()) Text(tx.asc("vaAqui") + " " + va.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                Text(tx.asc("mochNota"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        val libre = (s.ing - s.gas - s.construido).coerceAtLeast(0.0)
        Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Mochila.entries.forEach { m -> val v = s.mochilas[m] ?: 0.0; if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(colorMochila(m))) }
            if (libre > 0) Spacer(Modifier.weight(libre.toFloat()))
            if (s.mochilas.values.sum() == 0.0 && libre == 0.0) Spacer(Modifier.weight(1f))
        }
        Mochila.entries.forEach { m ->
            val v = s.mochilas[m] ?: 0.0; val p = v / base
            val bien = if (m == Mochila.ROJA) p >= m.ideal else p <= m.ideal + 0.05
            val abre = abierta == m.name
            Row(Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { abierta = if (abre) null else m.name }
                .heightIn(min = 48.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(colorMochila(m)))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(nombreMochila(m), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(descMochila(m) + " · " + stringResource(if (m == Mochila.ROJA) R.string.cu_ideal_min else R.string.cu_ideal, (m.ideal * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(plata(v), style = MaterialTheme.typography.bodyMedium)
                Text(if (s.ing > 0) "${Math.round(p * 100)} %" else "—", Modifier.width(52.dp), textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold,
                    color = when { s.ing <= 0 -> MaterialTheme.colorScheme.onSurfaceVariant; bien -> colorTipo(Tipo.ING); else -> MaterialTheme.colorScheme.error })
                Icon(if (abre) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.padding(start = 4.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.animation.AnimatedVisibility(abre) {
                Column(Modifier.padding(start = 22.dp, bottom = 6.dp)) {
                    val cs = cats(m)
                    if (cs.isEmpty()) Text(tx.asc("mochVacia"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    cs.forEach { (t, c, monto) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                            val nom = nombreCategoria(t, c)
                            Column(Modifier.weight(1f)) {
                                Text(nom, style = MaterialTheme.typography.bodyMedium, color = if (monto > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Box(Modifier.padding(top = 3.dp).fillMaxWidth(0.9f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                                    if (v > 0 && monto > 0) Box(Modifier.fillMaxWidth((monto / v).toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().background(colorMochila(m)))
                                }
                            }
                            Text(plata(monto), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(if (v > 0) "${Math.round(monto / v * 100)} %" else "0 %", Modifier.width(44.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (m != Mochila.ROJA && vm != null) {
                                var menu by remember { mutableStateOf(false) }
                                Box {
                                    TextButton(onClick = { menu = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                                        Text(tx.asc(if (m == Mochila.VERDE) "verde" else "amarilla"), style = MaterialTheme.typography.labelMedium); Icon(Icons.Filled.ArrowDropDown, tx.asc("pasarA"))
                                    }
                                    androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                                        listOf("verde", "amarilla").forEach { mo ->
                                            androidx.compose.material3.DropdownMenuItem(text = { Text(tx.asc(mo)) }, onClick = {
                                                menu = false; vm.ponerMochila(c, mo)
                                                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(tx.asc("movidaA", "c" to nom, "m" to tx.asc(mo).lowercase()))
                                            }, leadingIcon = { Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(colorMochila(if (mo == "verde") Mochila.VERDE else Mochila.AMARILLA))) })
                                        }
                                    }
                                }
                            } else Text(tx.asc("fija"), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(tx.asc(if (m == Mochila.ROJA) "tipRoja" else "tipOtra"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** ¿A dónde fue tu dinero? Todas las categorías de mayor a menor (igual que la web): las 7 mayores con color propio en
 *  la dona y el resto dentro de «Otras», que se abre; cada fila abre sus movimientos en el Registro. Las categorías
 *  que creaste y aún no tienen movimientos se nombran al final. */
@Composable
fun CategoriasCard(s: Cuentas.Suma, plata: (Double) -> String, escala: EscalaReg = EscalaReg.TODO, fecha: LocalDate = hoy(), ir: ((NivelCuentas) -> Unit)? = null) {
    val tx = InformeFinanciero.textos(LocalContext.current)
    val propias = LocalPropias.current
    val todas = s.categorias.filterKeys { it.first != Tipo.ING }.entries.filter { it.value > 0 }.sortedByDescending { it.value }
    val usadas = todas.map { it.key }.toSet()
    val sinMovs = listOf(Tipo.GAS, Tipo.AHO, Tipo.INV, Tipo.GEN).flatMap { t -> propias[t.codigo].orEmpty().map { (t to it.c) to it.n } }.filter { it.first !in usadas }
    @Composable fun pieVacias() { if (sinMovs.isNotEmpty()) Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Info, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(8.dp))
        Text(tx.asc("catVacias", "l" to sinMovs.joinToString(", ") { it.second }), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        if (ir != null) TextButton(onClick = { ir(NivelCuentas.Dia(hoy())) }) { Text(tx.asc("anotarHoy")) }
    } }
    if (todas.isEmpty()) {
        RutaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.cu_a_donde), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                BotonCrearCategoria()
            }
            Text(stringResource(R.string.cu_cats_vacio), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            pieVacias()
        }
        return
    }
    val colores = coloresCategorias()
    val top = if (todas.size > 8) todas.take(7) else todas; val resto = if (todas.size > 8) todas.drop(7) else emptyList()
    val partes = top.mapIndexed { i, (k, v) -> Triple(nombreCategoria(k.first, k.second), v, colores[i]) } +
        (if (resto.isNotEmpty()) listOf(Triple(stringResource(R.string.cat_otras, resto.size), resto.sumOf { it.value }, colores[7])) else emptyList())
    val total = partes.sumOf { it.second }
    var otras by rememberSaveable { mutableStateOf(false) }
    @Composable fun fila(k: Pair<Tipo, String>?, n: String, v: Double, c: Color, sub: Boolean = false, onClick: (() -> Unit)? = null, extra: @Composable () -> Unit = {}) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).let { if (onClick != null) it.clickable(role = Role.Button, onClickLabel = tx.asc("verMovs", "c" to n), onClick = onClick) else it }
            .heightIn(min = 44.dp).padding(start = if (sub) 18.dp else 0.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
            Spacer(Modifier.width(10.dp))
            Text(n, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val t = k?.first
            if (t != null && t != Tipo.GAS) Text(nombreTipo(t, plural = false), Modifier.padding(start = 6.dp).clip(RoundedCornerShape(50)).background(colorTipo(t).copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall, color = colorTipo(t))
            extra()
            Spacer(Modifier.weight(1f).widthIn(min = 8.dp))
            Text(plata(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("${Math.round(v / total * 100)} %", Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
        }
    }
    fun abrir(k: Pair<Tipo, String>): (() -> Unit)? = ir?.let { f -> { f(NivelCuentas.RegistroN(escala.codigo, fecha, "${k.first.codigo}:${k.second}")) } }
    RutaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.cu_a_donde), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            BotonCrearCategoria()
        }
        Text(if (ir != null) tx.asc("salieron", "v" to plata(total)) else stringResource(R.string.cat_salieron, plata(total)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DonaGrafica(partes, total, partes.joinToString(", ") { "${it.first} ${Math.round(it.second / total * 100)} %" }, plata(total), stringResource(R.string.cat_salio))
        top.forEachIndexed { i, (k, v) ->
            if (i > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            fila(k, nombreCategoria(k.first, k.second), v, colores[i], onClick = abrir(k))
        }
        if (resto.isNotEmpty()) {
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            fila(null, stringResource(R.string.cat_otras, resto.size), resto.sumOf { it.value }, colores[7], onClick = { otras = !otras }) {
                Icon(if (otras) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.padding(start = 4.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (otras) resto.forEach { (k, v) -> fila(k, nombreCategoria(k.first, k.second), v, colores[7].copy(alpha = 0.55f), sub = true, onClick = abrir(k)) }
        }
        pieVacias()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonedaCard(actual: String, onElegir: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val loc = Locale.getDefault()
    fun nombre(c: String) = runCatching { java.util.Currency.getInstance(c).getDisplayName(loc) }.getOrDefault(c)
    RutaCard {
        Text(stringResource(R.string.cu_moneda), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.cu_moneda_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
            OutlinedTextField("$actual · ${nombre(actual)}", {}, readOnly = true, singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
            ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                (listOf(actual) + Cuentas.MONEDAS).distinct().forEach { c ->
                    DropdownMenuItem(text = { Text("$c · ${nombre(c)}") }, onClick = { onElegir(c); abierto = false })
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Niveles

private fun LazyListScope.balance(libro: Libro, plata: (Double) -> String, ir: (NivelCuentas) -> Unit, vm: CuentasViewModel, onAprende: () -> Unit) {
    val t = libro.total
    val filas = libro.anios.map { a -> FilaPeriodo("$a", "$a", libro.suma("$a-"), NivelCuentas.Anio(a), a == hoy().year) }
    if (t.n == 0) item(key = "vacio") {
        RutaCard {
            Text(stringResource(R.string.cu_vacio), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Button(onClick = { ir(NivelCuentas.Dia(hoy())) }) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.cu_registrar_hoy)) }
        }
    }
    item(key = "atajos") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { ir(NivelCuentas.Dia(hoy())) }, Modifier.weight(1f)) { Text(stringResource(R.string.cu_hoy), maxLines = 1) }
            FilledTonalButton(onClick = { ir(NivelCuentas.Mes(YearMonth.from(hoy()))) }, Modifier.weight(1f)) { Text(nombreMes(hoy().monthValue), maxLines = 1) }
            FilledTonalButton(onClick = { ir(NivelCuentas.RegistroN(EscalaReg.MES.codigo, hoy())) }, Modifier.weight(1f)) { Text(stringResource(R.string.reg_titulo), maxLines = 1) }
        }
    }
    // Las tarjetas del balance, en el orden que eligió la persona (igual que la web: "fin#orden-balance")
    val secciones = mutableListOf<Pair<String, @Composable () -> Unit>>()
    fun sec(k: String, c: @Composable () -> Unit) { secciones += k to c }
    sec("fases") { FasesFinResumen(libro) { ir(NivelCuentas.FasesN) } }
    sec("espera") { EsperaResumen(libro) { ir(NivelCuentas.EsperaN) } }
    if (t.n > 0) sec("plan90") { Plan90Resumen(libro) { ir(NivelCuentas.Plan90N) } }
    if (t.n > 0) sec("fugas") { FugasResumen(libro, plata) { ir(NivelCuentas.FugasN) } }
    sec("salud") { SaludAcceso(libro.salud(null), null) { ir(NivelCuentas.SaludN(null)) } }
    sec("cifras") { CifrasCuentas(t, plata) }
    sec("dona") { DonaDestino(t, plata) }
    if (t.n > 0) sec("meses") {
        val hoyYm = YearMonth.from(hoy())
        val filas12 = (11 downTo 0).map { k -> val ym = hoyYm.minusMonths(k.toLong())
            FilaPeriodo("${nombreMes(ym.monthValue)} ${ym.year}", nombreMes(ym.monthValue).take(3), libro.suma("$ym-"), NivelCuentas.Mes(ym), ym == hoyYm) }
        RutaCard {
            Text(stringResource(R.string.ult12_titulo), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.ult12_toca), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            GraficaPeriodos(filas12, plata, ir)
        }
    }
    if (libro.dias.isNotEmpty()) sec("grafica") { GraficaAcceso { ir(NivelCuentas.GraficaN) } }
    sec("anios") {
        RutaCard {
            Text(stringResource(R.string.cu_anio_por_anio), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.cu_toca_anio), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            if (filas.size > 1) { GraficaPeriodos(filas, plata, ir); Spacer(Modifier.height(10.dp)) }
            TablaPeriodos(filas, stringResource(R.string.cu_col_anio), t, plata, ir)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.cu_patrimonio, plata(t.construido)) + (t.tasa?.let { stringResource(R.string.cu_patrimonio_tasa, Math.round(it * 100).toInt()) } ?: ""),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    sec("metasfin") { MetasFinResumen(libro, plata) { ir(NivelCuentas.MetasN) } }
    sec("endeuda") { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        EndeudamientoCard(libro.salud(null), plata) { ir(NivelCuentas.SaludN(null)) } } }
    sec("deudas") { DeudasResumen(libro, plata) { ir(NivelCuentas.DeudasN) } }
    if (hitosRecuerdos(libro).isNotEmpty()) sec("hitos") { HitosRecuerdo(libro) { ir(NivelCuentas.HitosN) } }
    sec("fijos") { FijosResumen(libro, plata) { ir(NivelCuentas.FijosN) } }
    sec("mochilas") { MochilasCard(t, plata) }
    sec("categorias") { CategoriasCard(t, plata, EscalaReg.TODO, hoy(), ir) }
    sec("recortes") { RecortesCard(libro, hoy().year, null, plata, ir) }
    sec("privacidad") { PrivacidadCard(libro, vm) }
    sec("moneda") { MonedaCard(libro.moneda) { vm.elegirMoneda(it) } }
    val orden = libro.ordenBalance
    val pos = { k: String -> orden.indexOf(k).let { if (it < 0) 1000 + secciones.indexOfFirst { s -> s.first == k } else it } }
    secciones.sortedBy { pos(it.first) }.forEach { (k, c) -> item(key = "bal-$k") { c() } }
    item(key = "organizar") { OrganizarBalance(secciones.map { it.first }.sortedBy(pos), orden.isNotEmpty()) { vm.ordenBalance(it) } }
    item(key = "aprende") {
        RutaCard(onClick = onAprende) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.cu_aprende), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.cu_aprende_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
    }
}

private fun LazyListScope.anio(a: Int, libro: Libro, plata: (Double) -> String, ir: (NivelCuentas) -> Unit, vm: CuentasViewModel) {
    val actual = YearMonth.from(hoy())
    val filas = (1..12).map { m -> val ym = YearMonth.of(a, m)
        FilaPeriodo(nombreMes(m), nombreMes(m).take(3), libro.suma("$ym-"), NivelCuentas.Mes(ym), ym == actual) }
    val t = libro.suma("$a-")
    item(key = "cifras") { CifrasCuentas(t, plata) }
    item(key = "tabla") {
        RutaCard {
            Text(stringResource(R.string.cu_mes_a_mes), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.cu_toca_mes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            GraficaPeriodos(filas, plata, ir)
            Spacer(Modifier.height(10.dp))
            TablaPeriodos(filas, stringResource(R.string.cu_col_mes), t, plata, ir)
        }
    }
    item(key = "topes-mes-$a") { TopesMesCard(libro, (1..12).map { YearMonth.of(a, it).toString() }, plata, vm) }
    if (libro.hitos.any { it.f.startsWith("$a") }) item(key = "hitos-$a") { HitosCard(libro, "$a", stringResource(R.string.hi_de, "$a"), plata, vm) }
    item(key = "salud-$a") { SaludAcceso(libro.salud(a), a) { ir(NivelCuentas.SaludN(a)) } }
    item(key = "bolsos-anio") { val h = hoy(); MontanaFinancieraCard(t, libro, plata, vm, meses = if (a == h.year) h.monthValue else 12, anual = true) }
    item(key = "mochilas") { MochilasCard(t, plata) }
    item(key = "cats") { CategoriasCard(t, plata, EscalaReg.ANIO, LocalDate.of(a, 1, 1), ir) }
    item(key = "recortes-$a") { RecortesCard(libro, a, null, plata, ir) }
}

private fun LazyListScope.mes(ym: YearMonth, libro: Libro, plata: (Double) -> String, ir: (NivelCuentas) -> Unit, vm: CuentasViewModel) {
    val hoyF = hoy()
    val fechas = ((libro.dias.keys + libro.programados.keys).filter { it.startsWith("$ym-") } + if (YearMonth.from(hoyF) == ym) listOf(hoyF.toString()) else emptyList()).distinct().sorted()
    val filas = fechas.map { f -> val d = LocalDate.parse(f)
        FilaPeriodo("${d.dayOfMonth} · ${d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())}", "${d.dayOfMonth}", Cuentas.sumar(libro.movs(f)), NivelCuentas.Dia(d), d == hoyF) }
    val t = libro.suma("$ym-")
    item(key = "cifras") { CifrasCuentas(t, plata) }
    item(key = "pres") {
        val guardado = libro.presupuesto(ym)
        var texto by remember(ym) { mutableStateOf(guardado) }
        val pres = kotlin.math.abs(Finanzas.monto(texto))
        RutaCard {
            Text(stringResource(R.string.cu_presupuesto), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(texto, { texto = it; vm.presupuesto(ym, it) }, label = { Text(stringResource(R.string.cu_presupuesto_campo)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                placeholder = { Text(plata(1_500_000.0)) })
            if (pres > 0) {
                val uso = t.gas / pres
                com.rutaalacima.app.ui.components.ProgressLine(uso.toFloat().coerceAtMost(1f), Modifier.padding(top = 10.dp),
                    color = if (uso > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.fin_gastaste, plata(t.gas), plata(pres)) + " · " +
                    if (uso > 1) stringResource(R.string.fin_te_pasaste, plata(t.gas - pres)) else stringResource(R.string.cu_te_quedan, plata(pres - t.gas)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (!ym.isAfter(YearMonth.from(hoyF)) && com.rutaalacima.app.domain.model.Fijos.ausentes(libro.fijos, ym.toString()).isNotEmpty())
        item(key = "fijos-antes") { AvisoFijosAntes(ym, libro, vm) }
    item(key = "reg-entrada") {
        androidx.compose.material3.OutlinedCard(onClick = { ir(NivelCuentas.RegistroN(EscalaReg.MES.codigo, ym.atDay(1))) }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ICONO_REGISTRO, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.reg_mes_btn, nombreMes(ym.monthValue).lowercase()), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.reg_mes_btn_d), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
    }
    item(key = "tabla") {
        RutaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.cu_dia_a_dia), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.cu_toca_dia), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = { ir(NivelCuentas.Dia(if (YearMonth.from(hoyF) == ym) hoyF else ym.atDay(1))) }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.cu_registrar))
                }
            }
            // Traer el mes anterior: sus movimientos, cada uno en su mismo día de este mes
            val ant = ym.minusMonths(1)
            if ((libro.dias.keys + libro.programados.keys).any { it.startsWith(ant.toString()) }) {
                val ctxT = androidx.compose.ui.platform.LocalContext.current
                val este = mesFrase(ym.monthValue); val anterior = mesFrase(ant.monthValue)
                TextButton(onClick = { vm.duplicarMes(ant) { n ->
                    com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(if (n > 0) ctxT.getString(R.string.cu_duplicados_mes, n, este) else ctxT.getString(R.string.cu_duplicar_nada, este))
                } }, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.cu_traer_mes, anterior))
                }
            }
            // Duplicar el mes al siguiente: los movimientos que no son fijos, cada uno en su mismo día
            val propios = (libro.dias.keys + libro.programados.keys).count { it.startsWith(ym.toString()) }
            if (propios > 0) {
                val ctxM = androidx.compose.ui.platform.LocalContext.current
                val siguiente = mesFrase(ym.plusMonths(1).monthValue)
                TextButton(onClick = { vm.duplicarMes(ym) { n ->
                    com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(if (n > 0) ctxM.getString(R.string.cu_duplicados_mes, n, siguiente) else ctxM.getString(R.string.cu_duplicar_nada, siguiente))
                } }, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.cu_duplicar_mes))
                }
            }
            Spacer(Modifier.height(10.dp))
            if (filas.isEmpty()) Text(stringResource(R.string.cu_sin_movs_mes, mesFrase(ym.monthValue)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else {
                GraficaPeriodos(filas, plata, ir)
                Spacer(Modifier.height(10.dp))
                TablaPeriodos(filas, stringResource(R.string.cu_col_dia), t, plata, ir)
            }
        }
    }
    if (libro.hitos.any { it.f.startsWith("$ym") }) item(key = "hitos-$ym") { HitosCard(libro, "$ym", stringResource(R.string.hi_de, mesFrase(ym.monthValue)), plata, vm) }
    item(key = "fijos") { FijosCard(libro, ym, plata, vm) }
    item(key = "bolsos") { MontanaFinancieraCard(t, libro, plata, vm) }
    item(key = "mochilas") { MochilasCard(t, plata) }
    item(key = "cats") { CategoriasCard(t, plata, EscalaReg.MES, ym.atDay(1), ir) }
    item(key = "recortes-$ym") { RecortesCard(libro, ym.year, ym.monthValue, plata, ir) }
}

/** Una línea que explica la cuota del gasto de la reserva elegido, con «Editar» a la mano (igual que la web). */
@Composable
private fun InfoReserva(x: Cuentas.Anual, plata: (Double) -> String, onEditar: () -> Unit) {
    val R_ = com.rutaalacima.app.domain.model.Reserva; val f = R_.falta(x)
    val nm = R_.mesPago(x)?.let { java.time.Month.of(it).getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, java.util.Locale.getDefault()) } ?: ""
    val t = when (f) { null -> stringResource(R.string.pv_info_sin, x.n, plata(x.m), plata(x.ah)); 0 -> stringResource(R.string.pv_info_mes, x.n, plata(x.m), plata(x.ah))
        else -> stringResource(R.string.pv_info, x.n, plata(x.m), plata(x.ah), nm, plata(kotlin.math.ceil(R_.mensual(x))), f + 1) }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(t, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        TextButton(onClick = onEditar) { Icon(Icons.Filled.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.pv_editar)) }
    }
}

/**
 * «Págate primero» en el momento en que entra la plata (George S. Clason, «El hombre más rico de Babilonia»): de cada diez
 * monedas, una es tuya. Cuánto apartar (tu %), en qué bolsillo de ahorro, y con un toque queda anotado ese mismo día.
 */
@Composable
private fun PagateAhora(ingreso: Double, libro: Libro, plata: (Double) -> String, onApartar: (Double, String) -> Unit, onNo: () -> Unit) {
    val p = libro.pctPagate; val aparta = Math.round(ingreso * p / 100.0).toDouble(); if (aparta <= 0) return
    val cats = Cuentas.categorias(Tipo.AHO).map { it.first }.ifEmpty { listOf("emergencia") }
    val guardado = libro.respuestas["fin#pagate-destino"]
    var dest by rememberSaveable { mutableStateOf(guardado?.takeIf { it in cats } ?: cats.first()) }
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(cs.tertiaryContainer).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(androidx.compose.ui.graphics.Color(0xFFF6DE93), androidx.compose.ui.graphics.Color(0xFFC9973B)))),
            contentAlignment = Alignment.Center) { Text("$p %", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color(0xFF3A2A08)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.pa_mov), style = MaterialTheme.typography.titleMedium, color = cs.onTertiaryContainer)
            Text(stringResource(R.string.pa_txt, plata(ingreso), plata(aparta), p), style = MaterialTheme.typography.bodyMedium, color = cs.onTertiaryContainer)
            Text(stringResource(R.string.pa_anio, plata(aparta * 12)), style = MaterialTheme.typography.bodySmall, color = cs.onTertiaryContainer.copy(alpha = .8f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.pa_en), style = MaterialTheme.typography.labelMedium, color = cs.onTertiaryContainer)
                SelectorCategoria(Tipo.AHO, dest, Modifier.padding(start = 8.dp).weight(1f)) { dest = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onApartar(aparta, dest) }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.pa_apartar, plata(aparta))) }
                TextButton(onClick = onNo) { Text(stringResource(R.string.pa_no)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun LazyListScope.dia(f: LocalDate, libro: Libro, plata: (Double) -> String, ir: (NivelCuentas) -> Unit, vm: CuentasViewModel, avisos: SnackbarHostState) {
    val fs = f.toString(); val movs = libro.movs(fs); val s = Cuentas.sumar(movs); val ym = YearMonth.from(f); val mesS = libro.suma("$ym-")
    item(key = "nuevo") {
        val ctx = LocalContext.current; val alcance = androidx.compose.runtime.rememberCoroutineScope()
        val personas = Ambito.personas(ctx, libro.respuestas)
        var quien by rememberSaveable { mutableStateOf("") }
        // Págate primero: el día que entra la plata, antes de gastar, se ofrece apartar tu parte (igual que la web e iPhone)
        var pagate by rememberSaveable(fs) { mutableStateOf(0.0) }
        if (pagate > 0) PagateAhora(pagate, libro, plata, onApartar = { v, dest ->
            vm.agregar(fs, Tipo.AHO, v, dest, ctx.getString(R.string.pa_mov)); vm.ponerPagateDestino(dest); pagate = 0.0
            // La moneda dorada cae al bolsillo; el aviso llega después
            com.rutaalacima.app.ui.components.Momentos.moneda(plata(v))
            alcance.launch { delay(1600); avisos.currentSnackbarData?.dismiss(); avisos.showSnackbar(ctx.getString(R.string.pa_ok, plata(v)), withDismissAction = true) }
        }, onNo = { pagate = 0.0 })
        NuevoMovimiento(plata, f.dayOfMonth, sugerir = { t, c -> libro.conceptos(t, c) },
            extra = { if (personas.isNotEmpty()) QuienChips(personas, quien, Modifier.padding(top = 8.dp)) { quien = it } },
            reserva = { kn, listo -> ReservaNuevaDialogo(kn, plata, vm, listo) }) { t, m, c, n, rep, pv ->
            // «¿Me alcanza?»: si el bolsillo tiene tope, el aviso dice cuánto queda (igual que la web)
            val aviso = if (t == Tipo.GAS && !rep) meAlcanza(ctx, libro, fs.take(7), c, m, libro.propias[t.codigo]?.firstOrNull { it.c == c }?.n
                ?: ctx.resources.getIdentifier("cu_cat_gas_$c", "string", ctx.packageName).let { if (it != 0) ctx.getString(it) else c }, plata) else null
            vm.agregar(fs, t, m, c, n, rep, quien.takeIf { personas.isNotEmpty() }, pv)
            if (t == Tipo.ING && !rep) pagate = m
            if (aviso != null) alcance.launch { avisos.currentSnackbarData?.dismiss(); avisos.showSnackbar(aviso, withDismissAction = true) }
        }
    }
    // Frecuentes: lo que más anotas, a un toque (como los «Pagos rápidos» de la banca)
    item(key = "frecuentes") {
        val xs = androidx.compose.runtime.remember(libro) { frecuentesDe(libro, hoy()) }
        val alcance = androidx.compose.runtime.rememberCoroutineScope()
        val deshacer = stringResource(R.string.cu_deshacer)
        val ctx = LocalContext.current
        FrecuentesFila(xs, plata) { x, nombre ->
            val id = vm.anotarFrecuente(fs, x)
            alcance.launch {
                avisos.currentSnackbarData?.dismiss()
                val r = avisos.showSnackbar(ctx.getString(R.string.fr_anotado, nombre, plata(x.m)), deshacer, withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Short)
                if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) vm.quitarMov(fs, id)
            }
        }
    }
    item(key = "movs-tit") { SectionTitle(stringResource(R.string.cu_movimientos, movs.size)) }
    if (movs.isEmpty()) item(key = "movs-vacio") {
        Text(stringResource(R.string.cu_sin_movs_dia), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (movs.isEmpty() && !ym.isAfter(YearMonth.from(hoy())) && com.rutaalacima.app.domain.model.Fijos.ausentes(libro.fijos, ym.toString()).isNotEmpty())
        item(key = "fijos-antes") { AvisoFijosAntes(ym, libro, vm) }
    items(movs, key = { "mov-${it.id}" }) { x -> FilaMovimiento(x, fs, plata, vm, avisos) }
    item(key = "hitos-dia") {
        if (libro.hitos.any { it.f == fs }) HitosCard(libro, fs, stringResource(R.string.hi_dia), plata, vm)
        else MarcarHito(fs, vm)
    }
    if (movs.isNotEmpty()) item(key = "disp") {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp)) {
            // Lo disponible del mes hasta este día (lo que entró en el mes menos lo que salió hasta hoy), igual que la web
            val acum = Cuentas.sumar(libro.dias.filterKeys { it.startsWith("$ym-") && it <= fs }.values.flatten())
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.cu_disp_dia), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.cu_disp_dia_d, plata(s.gas + s.aho + s.inv + s.gen), plata(acum.ing)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(plata(acum.disponible), fontWeight = FontWeight.SemiBold, color = if (acum.disponible < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
    }
    item(key = "cifras") { CifrasCuentas(s, plata) }
    item(key = "sube") {
        RutaCard(onClick = { ir(NivelCuentas.Mes(ym)) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.cu_asi_va, mesFrase(f.monthValue)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.cu_disponible_x, plata(mesS.disponible)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        color = if (mesS.disponible < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.cu_mes_resumen, plata(mesS.ing), plata(mesS.gas + mesS.aho + mesS.inv + mesS.gen)), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
    }
}

/** «Tus fijos no aparecen en octubre»: un toque los trae a ese mes, para registrarlo con la misma base. */
@Composable
private fun AvisoFijosAntes(ym: YearMonth, libro: Libro, vm: CuentasViewModel) {
    val l = com.rutaalacima.app.domain.model.Fijos.ausentes(libro.fijos, ym.toString())
    val ctx = LocalContext.current
    val nombres = l.take(3).map { it.n.ifBlank { nombreCategoria(Tipo.de(it.t), it.c) } }.joinToString(", ") + if (l.size > 3) "…" else ""
    val mes = mesFrase(ym.monthValue)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Repeat, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(androidx.compose.ui.res.pluralStringResource(R.plurals.cu_fijos_ausentes, l.size, l.size, nombres, mes),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Button(onClick = {
                vm.fijosTraer(ym)
                com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctx.getString(R.string.cu_fijos_traidos, mes))
            }, modifier = Modifier.padding(top = 6.dp)) { Text(stringResource(R.string.cu_fijos_traer, mes)) }
        }
    }
}

/** Anotar un movimiento: tipo, monto, categoría y concepto. El monto y la categoría bastan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuevoMovimiento(plata: (Double) -> String, dia: Int, sugerir: (Tipo, String) -> List<String> = { _, _ -> emptyList() }, extra: @Composable () -> Unit = {},
                            /** Prever en la Reserva del año un gasto común ("categoría|n") elegido en el selector; devuelve el id del gasto nuevo. */
                            reserva: @Composable (String, (String?) -> Unit) -> Unit = { _, _ -> },
                            onAgregar: (Tipo, Double, String, String, Boolean, String) -> Unit) {
    var repite by rememberSaveable { mutableStateOf(false) }
    var tipo by rememberSaveable { mutableStateOf(Tipo.GAS) }
    var monto by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable(tipo) { mutableStateOf(Cuentas.CATEGORIAS.getValue(tipo).first().first) }
    var nota by rememberSaveable { mutableStateOf("") }
    var nuevoPv by rememberSaveable { mutableStateOf("") }
    var pendientePv by remember { mutableStateOf("") }
    var editandoPv by remember { mutableStateOf<Cuentas.Anual?>(null) }   // el gasto recién previsto: se elige cuando ya está en el libro
    var error by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    // Desde el widget: el tipo ya elegido y el teclado en el monto
    val contW = (ctx.applicationContext as com.rutaalacima.app.RutaApp).container
    val anotarW by contW.anotarPendiente.collectAsStateWithLifecycle()
    val focoMonto = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(anotarW) {
        val t = anotarW ?: return@LaunchedEffect
        tipo = Tipo.de(t); contW.anotarPendiente.value = null
        kotlinx.coroutines.delay(350); runCatching { focoMonto.requestFocus() }
    }
    val agregar = {
        val v = kotlin.math.abs(Finanzas.monto(monto))
        if (v == 0.0) error = true
        else {
            // Un gasto de la Reserva del año elegido en el selector: el bolsillo es la Reserva y el ahorro suma a lo apartado
            val pv = if (tipo == Tipo.AHO && cat.startsWith("pv:")) cat.removePrefix("pv:") else ""
            onAgregar(tipo, v, if (cat.startsWith("pv")) "reserva" else cat, nota, repite, pv)
            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(if (repite) ctx.getString(R.string.cu_fijo_quedo, plata(v), dia) else ctx.getString(R.string.cu_anotado, ctx.getString(when (tipo) {
                Tipo.ING -> R.string.cu_ing1; Tipo.GAS -> R.string.cu_gas1; Tipo.AHO -> R.string.cu_aho1; Tipo.INV -> R.string.cu_inv1; Tipo.GEN -> R.string.cu_gen }), plata(v)))
            monto = ""; nota = ""; error = false; repite = false
        }
    }
    RutaCard {
        // Tipo: chips con su punto de color, en una fila que se desliza si no cabe
        Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tipo.entries.forEach { t ->
                androidx.compose.material3.FilterChip(
                    selected = tipo == t, onClick = { tipo = t },
                    label = { Text(nombreTipo(t, plural = false), maxLines = 1) },
                    leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(colorTipo(t))) },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorTipo(t).copy(alpha = 0.16f), selectedLabelColor = colorTipo(t), selectedLeadingIconColor = colorTipo(t)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(monto, { monto = it; error = false }, label = { Text(stringResource(R.string.cu_monto)) }, singleLine = true, isError = error,
                supportingText = if (error) { { Text(stringResource(R.string.cu_escribe_monto)) } } else null,
                placeholder = { Text(plata(0.0)) }, textStyle = MaterialTheme.typography.titleMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { agregar() }),
                modifier = Modifier.weight(1f).focusRequester(focoMonto))
            val libroN = LocalCuentas.current?.libro?.value
            fun elegirPv(id: String) {
                val x = libroN?.anuales?.firstOrNull { it.id == id }; cat = "pv:$id"
                if (x != null) { val R_ = com.rutaalacima.app.domain.model.Reserva
                    val sug = kotlin.math.ceil(maxOf(0.0, R_.mensual(x) - R_.esteMes(x)))
                    if (sug > 0 && Finanzas.monto(monto) == 0.0) monto = sug.toLong().toString()
                    nota = ctx.getString(R.string.pv_mov_ap, x.n) }
            }
            SelectorCategoria(tipo, cat, Modifier.weight(1.2f), conReserva = tipo == Tipo.AHO) { c ->
                when { c.startsWith("pvn:") -> nuevoPv = c.removePrefix("pvn:"); c.startsWith("pv:") -> elegirPv(c.removePrefix("pv:")); else -> cat = c }
            }
            if (nuevoPv.isNotEmpty()) reserva(nuevoPv) { id -> nuevoPv = ""; if (id != null) { cat = "pv:$id"; pendientePv = id } }
        }
        // Concepto · Cada mes · Agregar, en una sola fila
        val repiteDesc = stringResource(R.string.cu_repite_dia, dia)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // Los conceptos que ya se usaron en este bolsillo, en una lista dentro del campo (sin botones que carguen la pantalla)
            val sug = remember(tipo, cat) { sugerir(tipo, cat) }
            var verSug by remember { mutableStateOf(false) }
            Box(Modifier.weight(1f)) {
                OutlinedTextField(nota, { nota = it.take(120) }, label = { Text(stringResource(R.string.cu_concepto)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { agregar() }),
                    trailingIcon = if (sug.isEmpty()) null else ({ IconButton({ verSug = true }) { Icon(Icons.Filled.History, stringResource(R.string.sug_usados)) } }),
                    modifier = Modifier.fillMaxWidth())
                DropdownMenu(verSug, { verSug = false }) {
                    sug.forEach { n -> DropdownMenuItem(text = { Text(n, maxLines = 1) }, onClick = { nota = n; verSug = false }) }
                }
            }
            androidx.compose.material3.FilledTonalIconToggleButton(checked = repite, onCheckedChange = { repite = it },
                modifier = Modifier.padding(top = 6.dp).size(48.dp).semantics { contentDescription = repiteDesc }) {
                Icon(Icons.Filled.Repeat, null)
            }
            androidx.compose.material3.FilledIconButton(onClick = agregar, modifier = Modifier.padding(top = 6.dp).size(52.dp)) {
                Icon(Icons.Filled.Add, stringResource(R.string.cu_agregar))
            }
        }
        if (repite) Text(stringResource(R.string.cu_repite_dia, dia) + " · " + stringResource(R.string.cu_repite_ej),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
        val vmN = LocalCuentas.current
        if (tipo == Tipo.AHO && cat.startsWith("pv:") && vmN != null) {
            val libroI by vmN.libro.collectAsState()
            libroI.anuales.firstOrNull { it.id == cat.removePrefix("pv:") }?.let { x -> InfoReserva(x, plata) { editandoPv = x } }
        }
        editandoPv?.let { x -> if (vmN != null) EditarReservaDialogo(x, plata, vmN) { editandoPv = null } }
        androidx.compose.runtime.LaunchedEffect(pendientePv) {
            if (pendientePv.isEmpty() || vmN == null) return@LaunchedEffect
            // Espera a que el gasto recién previsto esté en el libro y llena el monto que toca este mes
            val x = kotlinx.coroutines.withTimeoutOrNull(3000) { vmN.libro.first { l -> l.anuales.any { it.id == pendientePv } } }?.anuales?.firstOrNull { it.id == pendientePv } ?: return@LaunchedEffect
            val R_ = com.rutaalacima.app.domain.model.Reserva; val sug = kotlin.math.ceil(maxOf(0.0, R_.mensual(x) - R_.esteMes(x)))
            if (sug > 0 && Finanzas.monto(monto) == 0.0) monto = sug.toLong().toString()
            nota = ctx.getString(R.string.pv_mov_ap, x.n); pendientePv = ""; runCatching { focoMonto.requestFocus() }
        }
        extra()   // en pareja o en familia: ¿de quién es?
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorCategoria(tipo: Tipo, actual: String, modifier: Modifier = Modifier, conReserva: Boolean = false, onElegir: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    var creando by remember { mutableStateOf(false) }
    if (creando) NuevaCategoriaDialogo(tipo, onCerrar = { creando = false }) { onElegir(it); creando = false }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(nombreCategoria(tipo, actual), {}, readOnly = true, singleLine = true, label = { Text(stringResource(R.string.cu_categoria)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(abierto) }, modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            val libroC = LocalCuentas.current?.libro?.value
            val cats = Cuentas.categorias(tipo, LocalPropias.current)
            // Los gastos, agrupados por mochila: lo esencial y lo variable
            val grupos = if (tipo == Tipo.GAS) listOf(R.string.grp_esencial to cats.filter { it.second == Mochila.VERDE && it.first != "otro" },
                R.string.grp_variable to (cats.filter { it.second != Mochila.VERDE && it.first != "otro" } + cats.filter { it.first == "otro" })) else listOf(null to cats)
            grupos.forEach { (titulo, l) ->
                if (titulo != null) Text(stringResource(titulo), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
                l.forEach { (c, _) ->
                    DropdownMenuItem(text = { Text(nombreCategoria(tipo, c)) }, onClick = { onElegir(c); abierto = false },
                        leadingIcon = if (libroC != null) { { ChipBolsillo(libroC, tipo, c, 28) } } else null)
                }
            }
            val vmC = LocalCuentas.current
            if (vmC != null) DropdownMenuItem(text = { Text(stringResource(R.string.cu_nueva_categoria)) }, onClick = { abierto = false; creando = true },
                leadingIcon = { Icon(Icons.Filled.Add, null) })
            // Todo en un solo lugar: dentro de la Reserva del año, cada categoría con sus gastos (los que ya tienes, con lo que toca
            // apartar este mes, y los más comunes para preverlos). "pv:<id>" o "pvn:<categoría>|<n>", igual que la web y el iPhone.
            if (conReserva && libroC != null) {
                val ctx = LocalContext.current; val R_ = com.rutaalacima.app.domain.model.Reserva
                fun txt(n: String) = ctx.resources.getIdentifier(n, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) } ?: n
                R_.CATS.forEach { c ->
                    Text(nombreCategoria(Tipo.AHO, "reserva") + " · " + txt("pv_cat_${c.k}"), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
                    libroC.anuales.filter { it.ca == c.k }.forEach { x -> val sug = kotlin.math.ceil(maxOf(0.0, R_.mensual(x) - R_.esteMes(x)))
                        DropdownMenuItem(text = { Text(x.n + if (sug > 0) " · " + Cuentas.formato(sug, libroC.moneda) else "") },
                            onClick = { onElegir("pv:${x.id}"); abierto = false },
                            leadingIcon = { Icon(EstiloBol.ICONOS[c.icono] ?: Icons.Filled.Add, null, Modifier.size(20.dp)) })
                    }
                    c.cadas.indices.forEach { i -> val n = txt("pv_c_${c.k}_$i")
                        if (libroC.anuales.none { it.n.equals(n, ignoreCase = true) }) DropdownMenuItem(text = { Text(n) }, onClick = { onElegir("pvn:${c.k}|$i"); abierto = false },
                            leadingIcon = { Icon(Icons.Filled.Add, null, Modifier.size(20.dp)) })
                    }
                    // Otro de la misma categoría (por ejemplo, el SOAT de un segundo carro o de la moto)
                    DropdownMenuItem(text = { Text(stringResource(R.string.pv_otro, txt("pv_cat_${c.k}").lowercase())) }, onClick = { onElegir("pvn:${c.k}|-1"); abierto = false },
                        leadingIcon = { Icon(Icons.Filled.Add, null, Modifier.size(20.dp)) })
                }
            }
        }
    }
}

/** Un movimiento: tipo, categoría, concepto y monto; tocarlo lo edita, el bote lo quita (con deshacer). */
@Composable
private fun FilaMovimiento(x: Mov, fecha: String, plata: (Double) -> String, vm: CuentasViewModel, avisos: SnackbarHostState) {
    val t = Tipo.de(x.t)
    var editar by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val quitado = stringResource(if (x.fx != null) R.string.cu_fijo_saltado else R.string.cu_quitado); val deshacer = stringResource(R.string.cu_deshacer)
    val nota = x.n.ifBlank { if (x.agenda != null) stringResource(R.string.cu_registro_dia) else "" }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClickLabel = stringResource(R.string.cu_editar_mov)) { editar = true }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Asa para ordenar: se arrastra arriba o abajo; con lector de pantalla, acciones Subir y Bajar
        val subir = stringResource(R.string.cu_subir); val bajar = stringResource(R.string.cu_bajar); val ordenar = stringResource(R.string.cu_ordenar)
        val paso = with(androidx.compose.ui.platform.LocalDensity.current) { 52.dp.toPx() }
        var acumulado by remember { mutableStateOf(0f) }
        Icon(Icons.Filled.DragIndicator, ordenar,
            Modifier.padding(end = 6.dp).size(24.dp)
                .pointerInput(x.id) {
                    detectVerticalDragGestures(onDragEnd = { acumulado = 0f }, onDragCancel = { acumulado = 0f }) { cambio, d ->
                        cambio.consume(); acumulado += d
                        if (acumulado > paso) { acumulado -= paso; vm.mover(fecha, x, 1) }
                        if (acumulado < -paso) { acumulado += paso; vm.mover(fecha, x, -1) }
                    }
                }
                .semantics { customActions = listOf(
                    androidx.compose.ui.semantics.CustomAccessibilityAction(subir) { vm.mover(fecha, x, -1); true },
                    androidx.compose.ui.semantics.CustomAccessibilityAction(bajar) { vm.mover(fecha, x, 1); true }) },
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(nombreTipo(t, plural = false), Modifier.clip(RoundedCornerShape(50)).background(colorTipo(t).copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium, color = colorTipo(t))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(nombreCategoria(t, x.c), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (nota.isNotBlank()) Text(nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // En pareja o en familia: de quién es
            if (!Ambito.actual.personal) Text(Ambito.nombre(LocalContext.current, x.q), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
        if (x.r.isNotEmpty()) Icon(Icons.Filled.AttachFile, stringResource(R.string.cu_recibos_n, x.r.size), Modifier.size(18.dp).padding(end = 2.dp), tint = MaterialTheme.colorScheme.primary)
        Text(plata(x.m), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
            color = if (x.prog) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        // Se repite cada mes: marcarlo lo vuelve fijo desde este mes; desmarcarlo lo deja solo hasta este mes
        if (x.agenda == null) {
            val dia = fecha.takeLast(2).toInt()
            val etiqueta = stringResource(R.string.cu_repite_dia, dia) + if (x.prog) " · " + stringResource(R.string.cu_fijo_programado) else ""
            androidx.compose.material3.IconToggleButton(x.fx != null, { vm.repetir(fecha, x, it) }, Modifier.size(40.dp).semantics { contentDescription = etiqueta }) {
                Icon(Icons.Filled.Repeat, null, Modifier.size(20.dp),
                    tint = if (x.fx != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }
        }
        IconButton(onClick = {
            vm.borrar(fecha, x)
            alcance.launch { if (avisos.showSnackbar(quitado, deshacer, withDismissAction = true) == SnackbarResult.ActionPerformed) vm.deshacerBorrado(fecha, x) }
        }) { Icon(Icons.Filled.Delete, stringResource(R.string.cu_quitar), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (editar) EditarMovimiento(x, fecha, plata, vm, onCerrar = { editar = false }) { nuevo -> vm.editar(fecha, x, nuevo); editar = false }
}

@Composable
private fun EditarMovimiento(x: Mov, fecha: String, plata: (Double) -> String, vm: CuentasViewModel, onCerrar: () -> Unit, onGuardar: (Mov) -> Unit) {
    val t = Tipo.de(x.t)
    var monto by remember { mutableStateOf(Cuentas.numero(x.m)) }
    var cat by remember { mutableStateOf(x.c) }
    var nota by remember { mutableStateOf(x.n) }
    var quien by remember { mutableStateOf(x.q.orEmpty()) }
    val v = kotlin.math.abs(Finanzas.monto(monto))
    val ctxE = LocalContext.current
    val personas = if (x.agenda == null) Ambito.personas(ctxE, vm.libro.value.respuestas) else emptyList()
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.cu_editar_mov)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(monto, { monto = it }, label = { Text(stringResource(R.string.cu_monto)) }, singleLine = true, isError = v == 0.0,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), supportingText = { Text(plata(v)) }, modifier = Modifier.fillMaxWidth())
                SelectorCategoria(t, cat, Modifier.fillMaxWidth()) { cat = it }
                OutlinedTextField(nota, { nota = it.take(120) }, label = { Text(stringResource(R.string.cu_concepto)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (personas.isNotEmpty()) QuienChips(personas, quien) { quien = it }
                if (x.agenda == null) RecibosMovimiento(x, fecha, vm)
                run {
                    val ctxD = androidx.compose.ui.platform.LocalContext.current
                    TextButton(onClick = {
                        vm.duplicar(fecha, x.copy(m = v.takeIf { it > 0 } ?: x.m, c = cat, n = nota.trim())) { g, ya ->
                            val d = LocalDate.parse(g)
                            com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(ctxD.getString(if (ya) R.string.cu_duplicado_igual else R.string.cu_duplicado, d.dayOfMonth, mesFrase(d.monthValue)))
                        }
                        onCerrar()
                    }) { Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.cu_duplicar)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onGuardar(x.copy(m = v, c = cat, n = nota.trim(), q = quien.ifEmpty { null })) }, enabled = v > 0) { Text(stringResource(R.string.guardar)) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancelar)) } },
    )
}

// ====================================================================== Para otras pantallas

/** Abre Ascenso financiero en un nivel ("d:2026-10-24", "m:2026-10"…) desde cualquier pantalla. */
@Composable
fun irACuentas(): (String) -> Unit {
    val app = LocalContext.current.applicationContext as com.rutaalacima.app.RutaApp
    return { nivel -> app.container.navegacionPendiente.value = com.rutaalacima.app.ui.Rutas.finanzas(nivel) }
}

/** Resumen del día para el planificador: sus movimientos y lo disponible, y el botón para anotar. */
@Composable
fun ResumenCuentasDia(fecha: LocalDate) {
    val vm = rutaViewModel { CuentasViewModel(it) }
    val libro by vm.libro.collectAsStateWithLifecycle()
    val abrir = irACuentas()
    val movs = libro.movs(fecha.toString()); val s = Cuentas.sumar(movs, libro.propias)
    val plata: (Double) -> String = { if (libro.ocultarFuera || com.rutaalacima.app.seguridad.Discreto.activo) "•••••" else Cuentas.formato(it, libro.moneda) }
    RutaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.control_financiero), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = { abrir("d:$fecha") }) { Text(stringResource(if (movs.isEmpty()) R.string.cu_anotar else R.string.cu_ver_anotar)) }
        }
        if (movs.isEmpty()) Text(stringResource(R.string.cu_control_ayuda), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        movs.take(5).forEach { x ->
            val t = Tipo.de(x.t)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(colorTipo(t))); Spacer(Modifier.width(8.dp))
                Text(x.n.ifBlank { nombreCategoria(t, x.c) }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(plata(x.m), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (movs.isNotEmpty()) Row(Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.fin_disponible_hoy) + " ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(plata(s.disponible), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                color = if (s.disponible < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Finanzas del mes (balance del mes y Mi ruta): las cifras del libro de cuentas y el botón para abrirlo. */
@Composable
fun ResumenCuentasMes(ym: YearMonth, modifier: Modifier = Modifier) {
    val vm = rutaViewModel { CuentasViewModel(it) }
    val libro by vm.libro.collectAsStateWithLifecycle()
    val abrir = irACuentas()
    val t = libro.suma("$ym-")
    val plata: (Double) -> String = { if (libro.ocultarFuera || com.rutaalacima.app.seguridad.Discreto.activo) "•••••" else Cuentas.formato(it, libro.moneda) }
    RutaCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.fin_mes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = { abrir("m:$ym") }) { Text(stringResource(R.string.cu_abrir)) }
        }
        Spacer(Modifier.height(8.dp))
        if (t.n == 0) Text(stringResource(R.string.cu_sin_movs_mes, mesFrase(ym.monthValue)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            CifrasCuentas(t, plata)
            t.tasa?.let { Text(stringResource(R.string.fin_tasa, Math.round(it * 100).toInt()), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
}
