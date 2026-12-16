package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Salir de deudas (libro 3, Cargas financieras) y salud financiera (libros 4 a 7), igual que la web
 * (web/js/19-cuentas-mas.js). Se guardan como respuestas del workbook "finanzas":
 * "fin#deudas", "fin#activos", "fin#visibilidad", "fin#bloqueo", "fin#ocultar", "fin#cats".
 */
object Deudas {
    const val CLAVE = "fin#deudas"
    /** Avalancha, bola de nieve, flujo de caja, híbrido y mi orden (igual que METODOS_DEUDA en la web). */
    val METODOS = listOf("avalancha", "bola", "flujo", "hibrido", "propio")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** La tasa que escribe la persona es efectiva anual (E.A., como la informan los bancos en Colombia): su equivalente mensual. Igual que la web. */
    fun tasaMes(ea: Double): Double = if (ea > 0) Math.pow(1 + ea / 100, 1.0 / 12) - 1 else 0.0

    @Serializable
    data class Deuda(val id: String, val nombre: String, val saldo: Double, val tasa: Double = 0.0, val minimo: Double = 0.0, val tipo: String = "mala",
                     val r: List<Cuentas.Recibo> = emptyList(),   // r: documentos (extracto, contrato)
                     /** El saldo es el de esta fecha (y hora): solo los pagos posteriores lo bajan. Vacío: cuentan todos. */
                     val desde: String = "", val desdeT: Long = 0,
                     /** Crédito por cuotas: cuántas tiene, cuántas llevaba en [pagadasF] y el monto prestado (0: se estima). */
                     val cuotas: Int = 0, val pagadas: Int = 0, val pagadasF: String = "", val pagadasT: Long = 0, val prestado: Double = 0.0,
                     /** «tarjeta» o «cuota» (vacío: cuota), el día de corte y el día de pago o vencimiento (0: sin escribir). */
                     val producto: String = "", val corte: Int = 0, val pagoDia: Int = 0,
                     /** El saldo día a día (lo que la persona ve en su extracto) y el plan de pagos (subido o generado), igual que la web. */
                     val hist: List<Hist> = emptyList(), val plan: List<Cuota> = emptyList())
    @Serializable data class Hist(val f: String, val s: Double, val n: String = "")
    @Serializable data class Cuota(val n: Int, val f: String, val cap: Double = 0.0, val int: Double = 0.0, val seg: Double = 0.0, val pago: Double = 0.0, val saldo: Double = 0.0)

    @Serializable
    data class Datos(val metodo: String = "avalancha", val extra: Double = 0.0, val lista: List<Deuda> = emptyList())

    fun leer(v: String?): Datos = if (v.isNullOrBlank()) Datos() else runCatching { json.decodeFromString(Datos.serializer(), v) }.getOrDefault(Datos())
        .let { it.copy(metodo = if (it.metodo in METODOS) it.metodo else "avalancha") }
    fun escribir(d: Datos): String = if (d.lista.isEmpty() && d.extra == 0.0) "" else json.encodeToString(Datos.serializer(), d)

    /** Una deuda con lo pagado (movimientos del libro que la nombran) y lo que se debe hoy. [deuda].minimo es su cuota:
     *  la escrita o, si no hay, lo que se le pagó el último mes con pagos anotados ([cuotaAuto]). */
    data class Hoy(val deuda: Deuda, val pagado: Double, val cuotaAuto: Boolean = false, val nPagos: Int = 0, val minimoPropio: Double = deuda.minimo,
                   val avance: Avance? = null) {
        val actual get() = (deuda.saldo - pagado).coerceAtLeast(0.0)
    }
    /** Cuota [k] de [n]: lo pagado y cuánto fue a capital y a intereses (igual que avanceCredito en la web). */
    data class Avance(val n: Int, val k: Int, val pagadoTotal: Double, val capital: Double, val intereses: Double, val prestado: Double, val estimado: Boolean) {
        val faltan get() = n - k
    }
    /** Cuántas cuotas faltan con este saldo y esta cuota (null si la cuota no alcanza ni para los intereses). */
    fun cuotasRestantes(saldo: Double, cuota: Double, tasaAnual: Double): Int? {
        val r = tasaMes(tasaAnual)
        if (cuota <= 0) return null
        return if (r > 0) { if (cuota <= saldo * r) null else Math.ceil(-Math.log(1 - saldo * r / cuota) / Math.log(1 + r)).toInt() } else Math.ceil(saldo / cuota).toInt()
    }
    /** La cuota para pagar este saldo en n cuotas. */
    fun cuotaPara(saldo: Double, n: Int, tasaAnual: Double): Double? {
        val r = tasaMes(tasaAnual)
        if (n <= 0) return null
        return if (r > 0) saldo * r / (1 - Math.pow(1 + r, -n.toDouble())) else saldo / n
    }
    fun avance(x: Deuda, actual: Double, mesesPagados: Int): Avance? {
        if (x.cuotas <= 0) return null
        val n = x.cuotas; val k = minOf(n, x.pagadas + mesesPagados); val c = x.minimo; val r = tasaMes(x.tasa)
        val prestado = if (x.prestado > 0) x.prestado else if (c <= 0) 0.0 else if (r > 0) c * (1 - Math.pow(1 + r, -n.toDouble())) / r else c * n
        // Capital pagado: con el monto prestado escrito, lo prestado menos lo que se debe hoy; si es estimado, la tabla de amortización
        val saldoK = if (r > 0) prestado * Math.pow(1 + r, k.toDouble()) - c * (Math.pow(1 + r, k.toDouble()) - 1) / r else prestado - c * k
        val pagado = k * c
        val capital = if (prestado > 0) (prestado - if (x.prestado > 0) actual else saldoK).coerceIn(0.0, pagado) else 0.0
        return Avance(n, k, pagado, capital, (pagado - capital).coerceAtLeast(0.0), prestado, x.prestado <= 0)
    }
    private fun ts(id: String) = id.filter { it.isDigit() }.take(15).toLongOrNull() ?: 0L

    /** Igual que la web: un pago baja el saldo si es posterior a la fecha del saldo ([Deuda.desde]). */
    fun hoy(d: Datos, dias: Map<String, List<Cuentas.Mov>>, hoy: String): List<Hoy> {
        val pagos = dias.filterKeys { it <= hoy }.flatMap { (f, xs) -> xs.filter { it.d != null && !it.prog }.map { f to it } }
        return d.lista.map { x ->
            val mios = pagos.filter { it.second.d == x.id }
            val pagado = mios.filter { (f, m) -> x.desde.isEmpty() || f > x.desde || (f == x.desde && ts(m.id) > x.desdeT) }.sumOf { it.second.cap ?: it.second.m }   // lo que fue a capital
            val cuota = if (x.minimo > 0) 0.0 else mios.groupBy { it.first.take(7) }.maxByOrNull { it.key }?.value?.sumOf { it.second.m } ?: 0.0
            val efectiva = if (x.minimo > 0) x else x.copy(minimo = cuota)
            val actual = (x.saldo - pagado).coerceAtLeast(0.0)
            val mesesDespues = mios.filter { (f, m) -> m.ab == null && (x.pagadasF.isEmpty() || f > x.pagadasF || (f == x.pagadasF && ts(m.id) > x.pagadasT)) }.map { it.first.take(7) }.toSet().size
            Hoy(efectiva, pagado, x.minimo <= 0 && cuota > 0, mios.size, x.minimo, avance(efectiva, actual, mesesDespues))
        }
    }

    /** [serie]: lo que se debe al empezar y al final de cada mes. */
    data class Plan(val meses: Int?, val interes: Double, val fin: Map<String, Int?>, val serie: List<Double> = emptyList(),
                    val pagoMes: Map<String, Double> = emptyMap(), val interesDe: Map<String, Double> = emptyMap(),
                    /** Lo que recibe cada deuda mes a mes (hasta 120 meses) y lo que se debe al final de cada mes. */
                    val pagos: List<Pair<Map<String, Double>, Double>> = emptyList(),
                    /** El interés que suma cada deuda cada mes (para separar capital e intereses en el mes a mes). */
                    val interesMes: List<Map<String, Double>> = emptyList(),
                    /** Lo que se debe de cada deuda al empezar y al final de cada mes (para la gráfica apilada). */
                    val serieDe: Map<String, List<Double>> = emptyMap())

    /**
     * Mes a mes: cada deuda suma su interés, se pagan los mínimos y lo que sobra (el extra y los mínimos de las ya
     * pagadas) va a la deuda que elige el método. "minimos" paga solo la cuota de cada una, para comparar.
     */
    fun plan(lista: List<Hoy>, metodo: String, extra: Double): Plan {
        class D(val id: String, var b: Double, val r: Double, val min: Double, val k: Int, var fin: Int? = null)
        val ds = lista.filter { it.actual > 0.005 }.mapIndexed { k, h -> D(h.deuda.id, h.actual, tasaMes(h.deuda.tasa), h.deuda.minimo, k) }
        val minimos = metodo == "minimos"
        val extraPos = extra.coerceAtLeast(0.0)
        fun rapida(d: D) = d.b <= 3 * (d.min + extraPos)
        val orden: Comparator<D> = when (metodo) {
            "bola" -> compareBy { it.b }
            "flujo" -> compareBy<D> { if (it.min > 0) it.b / it.min else Double.MAX_VALUE }.thenByDescending { it.r }
            "hibrido" -> Comparator { a, b ->
                val qa = rapida(a); val qb = rapida(b)
                when { qa && !qb -> -1; qb && !qa -> 1; qa -> a.b.compareTo(b.b); else -> b.r.compareTo(a.r).takeIf { it != 0 } ?: a.b.compareTo(b.b) }
            }
            "propio" -> compareBy { it.k }
            else -> compareByDescending<D> { it.r }.thenBy { it.b }
        }
        var mes = 0; var interes = 0.0
        val serie = mutableListOf(ds.sumOf { it.b })
        val serieDe = ds.associate { it.id to mutableListOf(it.b) }
        val pago1 = mutableMapOf<String, Double>(); val intDe = mutableMapOf<String, Double>()
        val pagos = mutableListOf<Pair<Map<String, Double>, Double>>(); val interesMes = mutableListOf<Map<String, Double>>()
        while (ds.any { it.b > 0.005 } && mes < 600) {
            mes++
            val intMes = mutableMapOf<String, Double>()
            ds.forEach { if (it.b > 0.005) { val i = it.b * it.r; it.b += i; interes += i; intDe[it.id] = (intDe[it.id] ?: 0.0) + i; intMes[it.id] = i } }
            val antes = if (mes == 1) ds.associate { it.id to it.b } else null
            val previo = ds.associate { it.id to it.b }
            var bolsa = if (minimos) 0.0 else extraPos
            ds.forEach { if (it.b > 0.005) { val p = minOf(it.min, it.b); it.b -= p; if (!minimos) bolsa += it.min - p } else if (!minimos) bolsa += it.min }
            for (d in ds.filter { it.b > 0.005 }.sortedWith(orden)) { if (bolsa <= 0.005) break; val p = minOf(bolsa, d.b); d.b -= p; bolsa -= p }
            antes?.let { a -> ds.forEach { pago1[it.id] = (a[it.id] ?: 0.0) - it.b } }
            if (mes <= 120) { pagos += ds.associate { it.id to ((previo[it.id] ?: 0.0) - it.b).coerceAtLeast(0.0) } to ds.sumOf { it.b.coerceAtLeast(0.0) }; interesMes += intMes }
            ds.forEach { if (it.b <= 0.005 && it.fin == null) it.fin = mes }
            serie += ds.sumOf { it.b.coerceAtLeast(0.0) }
            ds.forEach { serieDe.getValue(it.id) += it.b.coerceAtLeast(0.0) }
        }
        return Plan(if (ds.none { it.b > 0.005 }) mes else null, interes, ds.associate { it.id to it.fin }, serie, pago1, intDe, pagos, interesMes, serieDe)
    }
}

object Patrimonio {
    const val CLAVE = "fin#activos"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val TIPOS = listOf("liquidez", "inversion", "bienes", "negocio", "otro")

    @Serializable
    data class Activo(val id: String, val nombre: String, val tipo: String = "otro", val valor: Double = 0.0, val r: List<Cuentas.Recibo> = emptyList())   // r: documentos (escritura, extracto)

    private val ser = ListSerializer(Activo.serializer())
    /** El ahorro y la inversión anotados cuentan como activo solo si la persona no escribió ya el saldo de sus cuentas e
     *  inversiones (si lo escribió, manda ese saldo y no se cuenta dos veces). Igual que la web. */
    fun libroSuma(l: List<Activo>) = l.none { (it.tipo == "liquidez" || it.tipo == "inversion") && it.valor > 0 }
    fun leer(v: String?): List<Activo> = if (v.isNullOrBlank()) emptyList() else runCatching { json.decodeFromString(ser, v) }.getOrDefault(emptyList())
    fun escribir(l: List<Activo>): String = if (l.isEmpty()) "" else json.encodeToString(ser, l)
}

/**
 * Salud financiera de un periodo (promedio mensual de los meses con movimientos), con el Índice de
 * Salud Financiera SuRoute del libro Cima financiera (10 indicadores con semáforo; bandas verde 70-100, amarillo 40-65, rojo 0-35).
 */
object Salud {
    enum class Estado { OK, MEDIO, BAJO, NA }
    enum class Nivel { EXCELENTE, BUENA, MODERADA, RIESGO }
    /** Indicadores de tu negocio: se muestran aparte de lo personal y no cuentan en el ISF. */
    val NEGOCIO = setOf("rotneg", "pesoneg")

    data class Indicador(val clave: String, val valor: Double, val estado: Estado)
    /** Una parte del ISF: el indicador (su clave), cómo puntúa (malo → 0, bueno → 100), sus puntos, su peso y lo que aporta al total. */
    data class ParteIsf(val clave: String, val malo: Double, val bueno: Double, val pts: Int, val peso: Double, val aporte: Double)

    data class Resultado(
        val meses: Int, val suma: Cuentas.Suma, val ingActivos: Double, val ingPasivos: Double, val fijos: Double, val variables: Double,
        val egresos: Double, val flujoNeto: Double, val deudaMes: Double, val activos: Double, val pasivos: Double, val actual: Boolean,
        val indicadores: List<Indicador>, val isf: Int?,
        /** Tres cosas distintas (igual que la web): el fondo de emergencia real, el efectivo de tus cuentas y lo comprometido de ese efectivo. */
        val fondoReal: Double = 0.0, val efectivo: Double = 0.0, val comprometido: Double = 0.0,
        /** La fórmula del ISF publicada: cada indicador con sus puntos (0 a 100), su peso y lo que aporta. */
        val partesIsf: List<ParteIsf> = emptyList(),
        /** Las cuatro dimensiones de la rúbrica (puntos, nivel); el ISF es su promedio. isfIndicadores: el promedio ponderado de los indicadores (detalle). */
        val dimsP: List<Pair<Int, Int>>? = null, val isfIndicadores: Int? = null,
        /** Los 10 indicadores del libro Cima financiera con su semáforo; banda del Índice ("verde", "amarillo", "rojo"); las alarmas en rojo. */
        val indLibro: List<IndLibro.Ind> = emptyList(), val banda: String? = null, val alarmas: List<String> = emptyList(),
        /** El Índice de Ascenso (los mismos 10, continuos) y el puntaje de la rúbrica de 5 dimensiones. */
        val ascenso: Int? = null, val rubrica: Int? = null,
        val ingPrudente: Double = 0.0, val gastosMin: Double = 0.0, val bienesUso: Double = 0.0, val productivos: Double = 0.0,
    ) {
        val libreCaja get() = maxOf(0.0, efectivo - comprometido)
        val neto get() = activos - pasivos
        /** La banda del Índice SuRoute (los nombres del enum son históricos): verde = hogar sano, amarillo = alerta, rojo = alarma. */
        val nivel: Nivel? get() = isf?.let { when (banda) { "verde" -> Nivel.EXCELENTE; "amarillo" -> Nivel.MODERADA; else -> Nivel.RIESGO } }
        val topeAlarma get() = (isf ?: 0) >= 70 && alarmas.isNotEmpty()
        fun mensual(v: Double) = v / meses
    }

    /**
     * @param dias movimientos por fecha ISO; @param anio null = últimos 12 meses con movimientos.
     * Las deudas y los activos declarados solo cuentan en el año actual y en el balance general.
     */
    fun de(dias: Map<String, List<Cuentas.Mov>>, anio: Int?, deudas: List<Deudas.Hoy>, activos: List<Patrimonio.Activo>,
           propias: Map<String, List<Cuentas.Propia>> = emptyMap(), anioActual: Int = java.time.LocalDate.now().year,
           sinDeudas: Boolean = false, soloMeses: Set<String>? = null, metas: List<MetasFin.Hoy> = emptyList()): Resultado {
        val fechas = dias.keys.sorted()
        // soloMeses: los meses que la persona eligió al descargar el informe ("aaaa-mm")
        val sel = soloMeses?.takeIf { anio == null && it.isNotEmpty() }
        val rango = if (sel != null) fechas.filter { it.take(7) in sel } else if (anio != null) fechas.filter { it.startsWith("$anio-") }
            else {
                // Los últimos 12 meses, con el mes en curso (igual que la web): lo que ya entró este mes, como una prima, cuenta.
                // El piso de ingresos (ingreso prudente) sí se mide solo con los meses cerrados.
                val todos = fechas.map { it.take(7) }.distinct().sorted(); val ymHoy = java.time.YearMonth.now().toString()
                val ms = todos.filter { it <= ymHoy }.takeLast(12).toSet(); fechas.filter { it.take(7) in ms } }
        val s = Cuentas.sumar(rango.flatMap { dias[it].orEmpty() }, propias)
        val meses = rango.map { it.take(7) }.distinct().size.coerceAtLeast(1)
        val corte = if (sel != null) sel.max() + "-31" else if (anio != null) "$anio-12-31" else "9999-12-31"
        val hasta = Cuentas.sumar(fechas.filter { it <= corte }.flatMap { dias[it].orEmpty() }, propias)
        val actual = if (sel != null) sel.any { it.startsWith("$anioActual-") } else anio == null || anio == anioActual
        val pasivoIng = s.categorias[Cuentas.Tipo.ING to "pasivo"] ?: 0.0
        val fijos = s.mochilas[Cuentas.Mochila.VERDE] ?: 0.0
        val variables = s.mochilas[Cuentas.Mochila.AMARILLA] ?: 0.0
        // Sin deudas: no hay saldo ni cuotas, y lo que hoy se va en pagos de deuda queda libre
        val pagosDeuda = if (sinDeudas) s.categorias[Cuentas.Tipo.GAS to "deudas"] ?: 0.0 else 0.0
        val gas = s.gas - pagosDeuda
        val egresos = gas + s.aho + s.inv + s.gen
        val ds = if (actual && !sinDeudas) deudas else emptyList()
        val pasivos = ds.sumOf { it.actual }
        val buenas = ds.filter { it.deuda.tipo == "buena" }.sumOf { it.actual }
        val deudaMes = if (sinDeudas) 0.0 else maxOf(ds.filter { it.actual > 0 }.sumOf { it.deuda.minimo }, (s.categorias[Cuentas.Tipo.GAS to "deudas"] ?: 0.0) / meses)   // lo pagado de verdad, o las cuotas mínimas si son más
        val totalActivos = (if (actual) activos.sumOf { it.valor } else 0.0) + (if (!actual || Patrimonio.libroSuma(activos)) hasta.construido.coerceAtLeast(0.0) else 0.0)
        // Fondo de emergencia: el ahorro de «Emergencia» más el efectivo y las cuentas que la persona declara en Activos
        // Tres cosas distintas (antes se sumaban y el fondo parecía lleno aunque la meta estuviera en cero):
        //  · Fondo real: el ahorro de «Emergencia» más lo que llevas en tus metas de tipo «Fondo de emergencia».
        //  · Efectivo: el efectivo y las cuentas declarados en Activos.
        //  · Comprometido: lo de ese efectivo que ya tiene destino (otras metas, y los fijos y las cuotas del próximo mes).
        val ms = if (actual) metas else emptyList()
        val idsEmerg = ms.filter { it.meta.tipo == "emergencia" }.map { it.meta.id }.toSet()
        val aportesEmerg = dias.values.flatten().filter { it.meta in idsEmerg && !it.virtual && !(it.t == Cuentas.Tipo.AHO.codigo && it.c == "emergencia") }.sumOf { it.m }
        val fondoReal = maxOf(0.0, (hasta.categorias[Cuentas.Tipo.AHO to "emergencia"] ?: 0.0) + ms.filter { it.meta.tipo == "emergencia" }.sumOf { it.meta.inicial } + aportesEmerg)
        val efectivo = if (actual) activos.filter { it.tipo == "liquidez" }.sumOf { it.valor } else 0.0
        val enOtras = ms.filter { it.meta.tipo != "emergencia" && it.estado != MetasFin.Estado.LOGRADA }.sumOf { it.ahorrado }
        val comprometido = minOf(efectivo, enOtras + fijos / meses + ds.filter { it.actual > 0 }.sumOf { it.deuda.minimo })
        val emergencia = fondoReal + efectivo
        val ing = s.ing
        fun r(a: Double, b: Double) = if (b > 0) a / b else null
        val flujo = r(ing - egresos, ing)   // como la hoja de Brian: lo que queda sin asignar después de todo, también del ahorro
        val liquidez = r(ing, egresos)
        val tasaAhorro = r(s.aho, ing)
        val tasaConstruye = r(s.construido, ing)
        val dti = if (ing > 0) deudaMes / (ing / meses) else null
        val gastoIng = r(gas, ing)
        val fondo = if (fijos > 0) fondoReal / (fijos / meses) else null
        val endeuda = if (!actual) null else if (pasivos == 0.0) 0.0 else if (totalActivos > 0) pasivos / totalActivos else Double.POSITIVE_INFINITY
        val pasivosRatio = r(pasivoIng, ing)
        val libertad = r(pasivoIng, gas)
        val buenasRatio = r(buenas, pasivos)
        val netoIng = if (actual && ing > 0) (totalActivos - pasivos) / (ing / meses * 12) else null
        // Liquidez corriente (personal): lo que tienes a mano ÷ lo que debes pagar en los próximos 12 meses
        val pasCorr = ds.filter { it.actual > 0 }.sumOf { minOf(it.actual, it.deuda.minimo * 12) }
        val liqCorr = if (actual && pasCorr > 0) emergencia / pasCorr else null
        // Rendimiento de tus activos (el ROA personal): ingresos pasivos del año ÷ todo lo que tienes
        val rendAct = if (actual && totalActivos > 0) pasivoIng / meses * 12 / totalActivos else null
        // Tu negocio: ventas (ingresos «Negocio» y «Ventas») y lo que vale (Activos de tipo «Negocio»)
        val ventas = (s.categorias[Cuentas.Tipo.ING to "negocio"] ?: 0.0) + (s.categorias[Cuentas.Tipo.ING to "ventas"] ?: 0.0)
        val actNeg = if (actual) activos.filter { it.tipo == "negocio" }.sumOf { it.valor } else 0.0
        val rotNeg = if (actNeg > 0 && ventas > 0) ventas / meses * 12 / actNeg else null
        val pesoNeg = if (ing > 0 && ventas > 0) ventas / ing else null

        fun mayor(v: Double?, ok: Double, medio: Double) = when { v == null -> Estado.NA; v >= ok -> Estado.OK; v >= medio -> Estado.MEDIO; else -> Estado.BAJO }
        fun menor(v: Double?, ok: Double, medio: Double) = when { v == null -> Estado.NA; v <= ok -> Estado.OK; v <= medio -> Estado.MEDIO; else -> Estado.BAJO }
        val ind = listOfNotNull(
            flujo?.let { Indicador("flujo", it, mayor(it, 0.2, 0.0)) },
            liquidez?.let { Indicador("liquidez", it, mayor(it, 1.2, 1.0)) },
            tasaAhorro?.let { Indicador("ahorro", it, mayor(it, 0.1, 0.05)) },
            tasaConstruye?.let { Indicador("construye", it, mayor(it, 0.2, 0.1)) },
            dti?.let { Indicador("dti", it, menor(it, 0.3, 0.4)) },
            gastoIng?.let { Indicador("gasto", it, menor(it, 0.7, 0.9)) },
            fondo?.let { Indicador("fondo", it, mayor(it, 3.0, 1.0)) },
            endeuda?.let { Indicador("endeuda", it, menor(it, 0.3, 0.5)) },
            pasivosRatio?.let { Indicador("pasivos", it, mayor(it, 0.2, 0.05)) },
            libertad?.let { Indicador("libertad", it, mayor(it, 1.0, 0.25)) },
            buenasRatio?.let { Indicador("buenas", it, mayor(it, 0.5, 0.25)) },
            netoIng?.let { Indicador("netoing", it, mayor(it, 1.0, 0.3)) },
            liqCorr?.let { Indicador("liqcorr", it, mayor(it, 1.0, 0.5)) },
            rendAct?.let { Indicador("rendact", it, mayor(it, 0.04, 0.02)) },
            rotNeg?.let { Indicador("rotneg", it, mayor(it, 1.0, 0.5)) },
            pesoNeg?.let { Indicador("pesoneg", it, Estado.NA) },
        )
        fun lin(v: Double?, malo: Double, bueno: Double): Double? = when {
            v == null -> null
            v.isInfinite() -> if (bueno > malo) 1.0 else 0.0
            else -> ((v - malo) / (bueno - malo)).coerceIn(0.0, 1.0)
        }
        // Cada parte: (clave, valor, malo, bueno, peso). Se publica en el informe para que se vea de dónde sale el número.
        val crudas = listOf(Triple("flujo", flujo, 0.0 to 0.2) to 2.0, Triple("construye", tasaConstruye, 0.0 to 0.2) to 2.0, Triple("dti", dti, 0.5 to 0.2) to 1.5,
            Triple("gasto", gastoIng, 1.0 to 0.7) to 1.5, Triple("liquidez", liquidez, 1.0 to 1.2) to 1.0, Triple("fondo", fondo, 0.0 to 6.0) to 1.5,
            Triple("endeuda", endeuda, 1.0 to 0.3) to 1.5, Triple("netopos", if (actual) (if (totalActivos - pasivos >= 0) 1.0 else 0.0) else null, 0.0 to 1.0) to 1.0,
            Triple("libertad", libertad, 0.0 to 1.0) to 0.5, Triple("liqcorr", liqCorr, 0.5 to 1.0) to 1.0, Triple("rendact", rendAct, 0.0 to 0.04) to 0.5)
            .mapNotNull { (x, w) -> lin(x.second, x.third.first, x.third.second)?.let { v -> Triple(x, v, w) } }
        val pesoT = crudas.sumOf { it.third }
        val partesIsf = crudas.map { (x, v, w) -> ParteIsf(x.first, x.third.first, x.third.second, Math.round(v * 100).toInt(), w, if (pesoT > 0) v * w / pesoT * 100 else 0.0) }
        val isf = if (crudas.isNotEmpty() && ing > 0) Math.round(crudas.sumOf { it.second * it.third } / pesoT * 100).toInt() else null
        /* ---------- Los 10 indicadores del libro Cima financiera (capítulos 7 y 8), igual que la web ----------
         * Ingreso prudente: el piso de lo que entra (el peor mes con ingresos; con menos de 3 meses, el promedio).
         * Gastos mínimos: los fijos (mochila verde) con las cuotas de deuda completas. */
        val porMes = rango.groupBy { it.take(7) }.mapValues { (_, fs) -> fs.flatMap { dias[it].orEmpty() }.filter { it.t == Cuentas.Tipo.ING.codigo && !it.prog }.sumOf { it.m } }
        val ymHoyP = java.time.YearMonth.now().toString()
        val ingPos = porMes.filter { (m, v) -> v > 0 && m < ymHoyP }.values; val ingM = ing / meses
        val ingP = if (ingPos.size >= 3) minOf(ingM, ingPos.min()) else ingM
        val vivas = ds.filter { it.actual > 0 }; val cuotasMin = vivas.sumOf { it.deuda.minimo }
        val gastosMin = maxOf(fijos / meses, fijos / meses - (s.categorias[Cuentas.Tipo.GAS to "deudas"] ?: 0.0) / meses + cuotasMin)
        val bienesUso = if (actual) activos.filter { it.tipo == "bienes" }.sumOf { it.valor } else 0.0
        val productivos = if (actual) activos.filter { it.tipo == "inversion" || it.tipo == "negocio" }.sumOf { it.valor } + (if (Patrimonio.libroSuma(activos)) maxOf(0.0, hasta.inv) else 0.0) else 0.0
        val tasaMax = vivas.maxOfOrNull { it.deuda.tasa } ?: 0.0
        val disponible = fondoReal + maxOf(0.0, efectivo - comprometido); val neto = totalActivos - pasivos
        val indLibro = IndLibro.calcular(mapOf(
            "margen" to (if (ingP > 0) (ingP - egresos / meses) / ingP else null),
            "ahorro" to (if (ingP > 0) (s.aho + s.inv) / meses / ingP else null),
            "carga" to (if (ingP > 0) deudaMes / ingP else null),
            "costo" to (if (actual) tasaMax else null),
            "endeuda" to (if (!actual) null else if (pasivos == 0.0) 0.0 else if (totalActivos > 0) pasivos / totalActivos else Double.POSITIVE_INFINITY),
            "patrimonio" to (if (actual) (if (neto - bienesUso > 0) 2.0 else if (neto > 0) 1.0 else 0.0) else null),
            "cobertura" to (if (gastosMin > 0) disponible / gastosMin else null),
            "vivienda" to (if (ingP > 0) (s.categorias[Cuentas.Tipo.GAS to "hogar"] ?: 0.0) / meses / ingP else null),
            "productivos" to (if (actual) (if (totalActivos > 0) productivos / totalActivos else 0.0) else null),
            "autonomia" to (if (gastosMin > 0) pasivoIng / meses / gastosMin else null),
        ))
        val validos = indLibro.filter { it.color != null }
        // Índice de Salud Financiera SuRoute: verde 10, amarillo 5, rojo 0; con menos de 10 medibles se lleva a 100
        val isfLibro = if (validos.isNotEmpty() && ing > 0) Math.round(validos.sumOf { it.pts }.toDouble() / (validos.size * 10) * 100 / 5).toInt() * 5 else null
        val ascenso = if (validos.isNotEmpty() && ing > 0) Math.round(validos.sumOf { it.cont } / validos.size * 100).toInt() else null
        // La regla de las tres alarmas: margen, costo de la deuda o cobertura en rojo no dejan leer el Índice en verde
        val alarmas = validos.filter { it.k in setOf("margen", "costo", "cobertura") && it.color == "rojo" }.map { it.k }
        val banda = isfLibro?.let { if (it >= 70 && alarmas.isEmpty()) "verde" else if (it >= 40) "amarillo" else "rojo" }
        val base = Resultado(meses, s, ing - pasivoIng, pasivoIng, fijos, variables, egresos, ing - egresos, deudaMes, totalActivos, pasivos, actual, ind, isfLibro,
            fondoReal, efectivo, comprometido, partesIsf, null, ascenso, indLibro, banda, alarmas, ascenso, null, ingP, gastosMin, bienesUso, productivos)
        /* La rúbrica de cinco dimensiones (gastar, ahorrar, deber, crecer y dar) es el diagnóstico que arma el plan: su promedio es
         * el puntaje de la rúbrica, y su nivel coincide con cada «Estás aquí». */
        if (ing <= 0) return base
        val dp = DiagnosticoFin.dimsP(base, ds, if (actual) metas else emptyList()).takeIf { it.size == 5 } ?: return base
        return base.copy(dimsP = dp, rubrica = Math.round(dp.sumOf { it.first }.toDouble() / dp.size).toInt())
    }
}

/** Los 10 indicadores del libro Cima financiera, con sus cortes de semáforo (igual que la web, IND_LIBRO en 19-cuentas-mas.js). */
object IndLibro {
    /** La tasa de usura de referencia para créditos de consumo (efectivo anual), la del libro: diciembre de 2026. */
    const val USURA_EA = 29.27
    /** clave, mayor es mejor, inicio del amarillo, inicio del verde, cómo se muestra */
    data class Def(val k: String, val mayor: Boolean, val a: Double, val v: Double, val fmt: String)
    val DEFS = listOf(Def("margen", true, 0.0, 0.05, "pct"), Def("ahorro", true, 0.01, 0.10, "pct"), Def("carga", false, 0.35, 0.20, "pct"),
        Def("costo", false, USURA_EA, 20.0, "ea"), Def("endeuda", false, 0.50, 0.30, "pct"), Def("patrimonio", true, 1.0, 2.0, "pat"),
        Def("cobertura", true, 1.0, 3.0, "meses"), Def("vivienda", false, 0.40, 0.30, "pct"), Def("productivos", true, 0.05, 0.20, "pct"), Def("autonomia", true, 0.0, 0.10, "pct"))
    /** color: "verde", "amarillo", "rojo" o null si no se pudo medir; pts 10/5/0; cont de 0 a 1 (qué tan cerca está del verde). */
    data class Ind(val k: String, val v: Double?, val color: String?, val pts: Int, val cont: Double, val fmt: String)
    fun calcular(valores: Map<String, Double?>): List<Ind> = DEFS.map { d ->
        val v = valores[d.k] ?: return@map Ind(d.k, null, null, 0, 0.0, d.fmt)
        val x = if (v.isInfinite()) 1e9 else v
        val color = if (d.mayor) (if (x >= d.v) "verde" else if (x >= d.a) "amarillo" else "rojo") else (if (x <= d.v) "verde" else if (x <= d.a) "amarillo" else "rojo")
        val span = kotlin.math.abs(d.v - d.a).takeIf { it > 0 } ?: 1.0; val dd = if (d.mayor) x - d.a else d.a - x
        val cont = when (color) { "verde" -> 1.0; "amarillo" -> 0.5 + 0.5 * minOf(1.0, dd / span); else -> if (x == 1e9) 0.0 else maxOf(0.0, 0.5 * (1 + dd / span)) }
        Ind(d.k, v, color, when (color) { "verde" -> 10; "amarillo" -> 5; else -> 0 }, cont, d.fmt)
    }
}
