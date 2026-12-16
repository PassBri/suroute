import SwiftUI

/// Salud financiera (igual que Android y la web): los indicadores de los libros 4 a 7 y el Índice de Salud
/// Financiera SuRoute del libro Cima financiera (10 indicadores con semáforo; verde 70-100, amarillo 40-65, rojo 0-35). Promedio mensual de
/// los meses con movimientos de un año (o de los últimos 12 meses).
@MainActor
enum SaludFin {
    enum Estado { case ok, medio, bajo, na }
    struct Indicador: Identifiable { let clave: String; let valor: Double; let estado: Estado; var id: String { clave } }
    /// Lo que necesita el diagnóstico (DiagnosticoFin.swift): las sumas del periodo, por categoría y por mes.
    struct MesSuma { let ym: String; var ing = 0.0, gas = 0.0, aho = 0.0, inv = 0.0, gen = 0.0; var disp: Double { ing - gas - aho - inv - gen } }
    struct Detalle { let meses: Double; let gas, aho, inv, gen, fijos, pasivoIng, deudaMes: Double; let actual: Bool; let cats: [String: Double]
        let porMes: [MesSuma]; let diasConAlgo, diasPeriodo: Int; let deudas: [Deudas.Hoy] }
    /// Una parte del ISF: el indicador, cómo puntúa (malo → 0, bueno → 100), sus puntos, su peso y lo que aporta.
    struct ParteIsf { let clave: String; let malo, bueno: Double; let pts: Int; let peso, aporte: Double }
    struct Resultado { let indicadores: [Indicador]; var isf: Int?; let ing: Double; let egresos: Double; let activos: Double; let pasivos: Double; var det: Detalle? = nil
        /// Tres cosas distintas (igual que la web y Android): el fondo de emergencia real, el efectivo de las cuentas y lo comprometido de ese efectivo.
        var fondoReal = 0.0, efectivo = 0.0, comprometido = 0.0
        var partesIsf: [ParteIsf] = []
        /// Las cinco dimensiones de la rúbrica (puntos, nivel); el ISF es su promedio. isfIndicadores: el promedio ponderado de los indicadores (detalle).
        var dimsP: [(Int, Int)]? = nil, isfIndicadores: Int? = nil
        /// Los 10 indicadores del libro Cima financiera con su semáforo, la banda del Índice y las alarmas en rojo.
        var indLibro: [IndLibro.Ind] = [], banda: String? = nil, alarmas: [String] = []
        /// El Índice de Ascenso (los mismos 10, continuos) y el puntaje de la rúbrica de 5 dimensiones.
        var ascenso: Int? = nil, rubrica: Int? = nil
        var ingPrudente = 0.0, gastosMin = 0.0, bienesUso = 0.0, productivos = 0.0, ingPasivoMes = 0.0, gastoMes = 0.0
        var topeAlarma: Bool { (isf ?? 0) >= 70 && !alarmas.isEmpty }
        var neto: Double { activos - pasivos }
        var libreCaja: Double { max(0, efectivo - comprometido) } }
    static let fijas = ["hogar", "alimentacion", "transporte", "salud", "educacion", "familia", "deudas"]
    /// La banda del Índice SuRoute como clave de texto (los nombres de las claves son históricos).
    static func bandaClave(_ r: Resultado) -> String { r.banda == "verde" ? "cu_nivel_excelente" : r.banda == "amarillo" ? "cu_nivel_moderada" : "cu_nivel_riesgo" }

    static func de(_ a: Almacen, anio: Int?, meses elegidos: Set<String>? = nil) -> Resultado {
        let todas = Movs.dias("").filter { $0 <= Fecha.iso() }
        // elegidos: los meses que la persona eligió al descargar el informe ("aaaa-mm")
        let sel = anio == nil ? elegidos.flatMap { $0.isEmpty ? nil : $0 } : nil
        let rango: [String] = sel.map { s in todas.filter { s.contains(String($0.prefix(7))) } } ?? anio.map { y in todas.filter { $0.hasPrefix("\(y)-") } } ?? {
            // Los últimos 12 meses, con el mes en curso (igual que la web y Android): lo que ya entró este mes, como una prima,
            // cuenta. El piso de ingresos (ingreso prudente) sí se mide solo con los meses cerrados.
            let todos = Array(Set(todas.map { String($0.prefix(7)) })).sorted(), ymHoy = String(Fecha.iso().prefix(7))
            let ms = todos.filter { $0 <= ymHoy }.suffix(12)
            return todas.filter { ms.contains(String($0.prefix(7))) }
        }()
        var ing = 0.0, gas = 0.0, aho = 0.0, inv = 0.0, gen = 0.0, fijos = 0.0, pasivoIng = 0.0, deudasPag = 0.0
        var cats: [String: Double] = [:], porMes: [String: MesSuma] = [:], diasConAlgo = 0
        for f in rango { let movs = Movs.del(f); if !movs.isEmpty { diasConAlgo += 1 }
            for m in movs {
            cats["\(m.t):\(m.c)", default: 0] += m.m
            let ym = String(f.prefix(7)); var ms = porMes[ym] ?? MesSuma(ym: ym)
            switch m.t { case "ing": ms.ing += m.m; case "gas": ms.gas += m.m; case "aho": ms.aho += m.m; case "inv": ms.inv += m.m; case "gen": ms.gen += m.m; default: break }
            porMes[ym] = ms
            switch m.t {
            case "ing": ing += m.m; if m.c == "pasivo" { pasivoIng += m.m }
            case "gas": gas += m.m; if Mochilas.de(m.c) == "verde" { fijos += m.m }; if m.c == "deudas" { deudasPag += m.m }
            case "aho": aho += m.m
            case "inv": inv += m.m
            case "gen": gen += m.m
            default: break
            }
        } }
        let meses = Double(max(1, Set(rango.map { $0.prefix(7) }).count))
        let actual = sel.map { s in s.contains { $0.hasPrefix("\(Fecha.anio)-") } } ?? (anio == nil || anio == Fecha.anio)
        let egresos = gas + aho + inv + gen
        let ds = actual ? Deudas.hoy(Libro.todos()).filter { $0.actual > 0 } : []
        let pasivos = ds.reduce(0) { $0 + $1.actual }, buenas = ds.filter { $0.deuda.buena }.reduce(0) { $0 + $1.actual }
        let deudaMes = max(ds.reduce(0) { $0 + $1.deuda.minimo }, deudasPag / meses)
        let act = actual ? Patrimonio.lista() : []
        let totalActivos = act.reduce(0) { $0 + $1.valor } + (!actual || Patrimonio.libroSuma(act) ? max(0, Movs.construido()) : 0)
        // Tres cosas distintas (antes se sumaban y el fondo parecía lleno aunque la meta estuviera en cero):
        //  · Fondo real: el ahorro de «Emergencia» más lo que llevas en tus metas de tipo «Fondo de emergencia».
        //  · Efectivo: el efectivo y las cuentas de Activos. · Comprometido: lo de ese efectivo que ya tiene destino.
        let efectivo = act.filter { $0.tipo == "liquidez" }.reduce(0) { $0 + $1.valor }
        let metasH = actual ? MetasFin.hoy(Libro.todos()) : []
        let idsEmerg = Set(metasH.filter { $0.meta.tipo == "emergencia" }.map(\.meta.id))
        var fondoReal = metasH.filter { $0.meta.tipo == "emergencia" }.reduce(0) { $0 + $1.meta.inicial }
        for f in todas { for m in Movs.del(f) where !m.virtual {
            if m.t == "aho" && m.c == "emergencia" { fondoReal += m.m } else if idsEmerg.contains(m.d.t("meta")) { fondoReal += m.m } } }
        fondoReal = max(0, fondoReal)
        let enOtras = metasH.filter { $0.meta.tipo != "emergencia" && $0.estado != .lograda }.reduce(0) { $0 + $1.ahorrado }
        let comprometido = min(efectivo, enOtras + fijos / meses + ds.reduce(0) { $0 + $1.deuda.minimo })
        let emergencia = fondoReal + efectivo
        func r(_ x: Double, _ y: Double) -> Double? { y > 0 ? x / y : nil }
        let flujo = r(ing - egresos, ing), liquidez = r(ing, egresos), tasaAhorro = r(aho, ing), construye = r(aho + inv, ing)
        let dti = ing > 0 ? deudaMes / (ing / meses) : nil, gastoIng = r(gas, ing)
        let fondo = fijos > 0 ? fondoReal / (fijos / meses) : nil
        let endeuda: Double? = !actual ? nil : pasivos == 0 ? 0 : totalActivos > 0 ? pasivos / totalActivos : .infinity
        let pasivosR = r(pasivoIng, ing), libertad = r(pasivoIng, gas), buenasR = r(buenas, pasivos)
        let netoIng = actual && ing > 0 ? (totalActivos - pasivos) / (ing / meses * 12) : nil
        let pasCorr = ds.reduce(0) { $0 + min($1.actual, $1.deuda.minimo * 12) }
        let liqCorr = actual && pasCorr > 0 ? emergencia / pasCorr : nil
        let rendAct = actual && totalActivos > 0 ? pasivoIng / meses * 12 / totalActivos : nil
        func mayor(_ v: Double, _ ok: Double, _ m: Double) -> Estado { v >= ok ? .ok : v >= m ? .medio : .bajo }
        func menor(_ v: Double, _ ok: Double, _ m: Double) -> Estado { v <= ok ? .ok : v <= m ? .medio : .bajo }
        var ind: [Indicador] = []
        func pon(_ k: String, _ v: Double?, _ e: (Double) -> Estado) { if let v { ind.append(Indicador(clave: k, valor: v, estado: e(v))) } }
        pon("flujo", flujo) { mayor($0, 0.2, 0) }; pon("liquidez", liquidez) { mayor($0, 1.2, 1) }
        pon("ahorro", tasaAhorro) { mayor($0, 0.1, 0.05) }; pon("construye", construye) { mayor($0, 0.2, 0.1) }
        pon("dti", dti) { menor($0, 0.3, 0.4) }; pon("gasto", gastoIng) { menor($0, 0.7, 0.9) }
        pon("fondo", fondo) { mayor($0, 3, 1) }; pon("endeuda", endeuda) { menor($0, 0.3, 0.5) }
        pon("pasivos", pasivosR) { mayor($0, 0.2, 0.05) }; pon("libertad", libertad) { mayor($0, 1, 0.25) }
        pon("buenas", buenasR) { mayor($0, 0.5, 0.25) }; pon("netoing", netoIng) { mayor($0, 1, 0.3) }
        pon("liqcorr", liqCorr) { mayor($0, 1, 0.5) }; pon("rendact", rendAct) { mayor($0, 0.04, 0.02) }
        func lin(_ v: Double?, _ malo: Double, _ bueno: Double) -> Double? {
            guard let v else { return nil }
            if v.isInfinite { return bueno > malo ? 1 : 0 }
            return min(1, max(0, (v - malo) / (bueno - malo)))
        }
        // Cada parte: (clave, valor, malo, bueno, peso). Se publica en el informe para que se vea de dónde sale el número.
        let crudas: [(String, Double?, Double, Double, Double)] = [("flujo", flujo, 0, 0.2, 2), ("construye", construye, 0, 0.2, 2), ("dti", dti, 0.5, 0.2, 1.5), ("gasto", gastoIng, 1, 0.7, 1.5),
            ("liquidez", liquidez, 1, 1.2, 1), ("fondo", fondo, 0, 6, 1.5), ("endeuda", endeuda, 1, 0.3, 1.5),
            ("netopos", actual ? (totalActivos - pasivos >= 0 ? 1 : 0) : nil, 0, 1, 1), ("libertad", libertad, 0, 1, 0.5), ("liqcorr", liqCorr, 0.5, 1, 1), ("rendact", rendAct, 0, 0.04, 0.5)]
        let validas = crudas.compactMap { c in lin(c.1, c.2, c.3).map { (c, $0) } }
        let pesoT = validas.reduce(0) { $0 + $1.0.4 }
        let isf = !validas.isEmpty && ing > 0 ? Int((validas.reduce(0) { $0 + $1.1 * $1.0.4 } / pesoT * 100).rounded()) : nil
        let partesIsf = validas.map { (c, v) in ParteIsf(clave: c.0, malo: c.2, bueno: c.3, pts: Int((v * 100).rounded()), peso: c.4, aporte: pesoT > 0 ? v * c.4 / pesoT * 100 : 0) }
        let diasPeriodo = porMes.keys.reduce(0) { t, ym in let p = ym.split(separator: "-").compactMap { Int($0) }
            guard p.count == 2, let d = Fecha.cal.date(from: DateComponents(year: p[0], month: p[1])) else { return t + 30 }; return t + (Fecha.cal.range(of: .day, in: .month, for: d)?.count ?? 30) }
        let det = Detalle(meses: meses, gas: gas, aho: aho, inv: inv, gen: gen, fijos: fijos, pasivoIng: pasivoIng, deudaMes: deudaMes, actual: actual, cats: cats,
                          porMes: porMes.values.sorted { $0.ym < $1.ym }, diasConAlgo: diasConAlgo, diasPeriodo: diasPeriodo, deudas: ds)
        _ = isf
        // ---------- Los 10 indicadores del libro Cima financiera (capítulos 7 y 8), igual que la web y Android ----------
        // Ingreso prudente: el piso de lo que entra (el peor mes con ingresos; con menos de 3 meses, el promedio).
        // Gastos mínimos: los fijos (mochila verde) con las cuotas de deuda completas.
        let ymHoyP = String(Fecha.iso().prefix(7))
        let ingPos = porMes.filter { $0.key < ymHoyP }.values.map(\.ing).filter { $0 > 0 }, ingM = ing / meses
        let ingP = ingPos.count >= 3 ? min(ingM, ingPos.min() ?? ingM) : ingM
        let cuotasMin = ds.reduce(0) { $0 + $1.deuda.minimo }
        let gastosMin = max(fijos / meses, fijos / meses - deudasPag / meses + cuotasMin)
        let bienesUso = act.filter { $0.tipo == "bienes" }.reduce(0) { $0 + $1.valor }
        var invLibro = 0.0
        if actual && Patrimonio.libroSuma(act) { for f in todas { for m in Movs.del(f) where !m.virtual && m.t == "inv" { invLibro += m.m } } }
        let productivos = act.filter { $0.tipo == "inversion" || $0.tipo == "negocio" }.reduce(0) { $0 + $1.valor } + max(0, invLibro)
        let tasaMax = ds.map(\.deuda.tasa).max() ?? 0
        let disponible = fondoReal + max(0, efectivo - comprometido), neto = totalActivos - pasivos
        let vMargen: Double? = ingP > 0 ? (ingP - egresos / meses) / ingP : nil
        let vAhorro: Double? = ingP > 0 ? (aho + inv) / meses / ingP : nil
        let vCarga: Double? = ingP > 0 ? deudaMes / ingP : nil
        let vCosto: Double? = actual ? tasaMax : nil
        var vEndeuda: Double? = nil
        if actual { vEndeuda = pasivos == 0 ? 0.0 : (totalActivos > 0 ? pasivos / totalActivos : Double.infinity) }
        var vPatrimonio: Double? = nil
        if actual { vPatrimonio = neto - bienesUso > 0 ? 2.0 : (neto > 0 ? 1.0 : 0.0) }
        let vCobertura: Double? = gastosMin > 0 ? disponible / gastosMin : nil
        let vVivienda: Double? = ingP > 0 ? (cats["gas:hogar"] ?? 0) / meses / ingP : nil
        var vProductivos: Double? = nil
        if actual { vProductivos = totalActivos > 0 ? productivos / totalActivos : 0.0 }
        let vAutonomia: Double? = gastosMin > 0 ? pasivoIng / meses / gastosMin : nil
        let valores: [String: Double?] = ["margen": vMargen, "ahorro": vAhorro, "carga": vCarga, "costo": vCosto, "endeuda": vEndeuda,
                                           "patrimonio": vPatrimonio, "cobertura": vCobertura, "vivienda": vVivienda, "productivos": vProductivos, "autonomia": vAutonomia]
        let indLibro = IndLibro.calcular(valores)
        let validos = indLibro.filter { $0.color != nil }
        // Índice de Salud Financiera SuRoute: verde 10, amarillo 5, rojo 0; con menos de 10 medibles se lleva a 100
        let isfLibro: Int? = !validos.isEmpty && ing > 0 ? Int((Double(validos.reduce(0) { $0 + $1.pts }) / Double(validos.count * 10) * 100 / 5).rounded()) * 5 : nil
        let ascenso: Int? = !validos.isEmpty && ing > 0 ? Int((validos.reduce(0) { $0 + $1.cont } / Double(validos.count) * 100).rounded()) : nil
        // La regla de las tres alarmas: margen, costo de la deuda o cobertura en rojo no dejan leer el Índice en verde
        let alarmas = validos.filter { ["margen", "costo", "cobertura"].contains($0.k) && $0.color == "rojo" }.map(\.k)
        var res = Resultado(indicadores: ind, isf: isfLibro, ing: ing, egresos: egresos, activos: totalActivos, pasivos: pasivos, det: det,
                         fondoReal: fondoReal, efectivo: efectivo, comprometido: comprometido, partesIsf: partesIsf)
        res.indLibro = indLibro; res.alarmas = alarmas; res.ascenso = ascenso; res.isfIndicadores = ascenso
        res.banda = isfLibro.map { $0 >= 70 && alarmas.isEmpty ? "verde" : $0 >= 40 ? "amarillo" : "rojo" }
        res.ingPrudente = ingP; res.gastosMin = gastosMin; res.bienesUso = bienesUso; res.productivos = productivos
        res.ingPasivoMes = pasivoIng / meses; res.gastoMes = gas / meses
        // La rúbrica de cinco dimensiones es el diagnóstico que arma el plan: su promedio es el puntaje de la rúbrica
        if ing > 0, let dp = DiagnosticoFin.dimsP(res), dp.count == 5 {
            res.dimsP = dp
            res.rubrica = Int((Double(dp.reduce(0) { $0 + $1.0 }) / 5).rounded())
        }
        return res
    }
    static func valor(_ i: Indicador) -> String {
        switch i.clave {
        case "liquidez", "libertad", "liqcorr": return String(format: "%.2f×", i.valor)
        case "fondo": return String(format: "%.1f ", i.valor) + L("ios_meses")
        case "netoing": return String(format: "%.1f", i.valor)
        default: return i.valor.isInfinite ? "∞" : "\(Int((i.valor * 100).rounded())) %"
        }
    }
}

struct SaludFinVista: View {
    @Environment(Almacen.self) private var a
    @State private var anio: Int? = nil
    var body: some View {
        let _ = a.version
        let r = SaludFin.de(a, anio: anio)
        List {
            Section { CintaFasesVista(fase: 0) }
            Picker(L("gr_periodo"), selection: $anio) {
                Text("12 " + L("ios_meses")).tag(Int?.none)
                ForEach((Fecha.anio - 4...Fecha.anio).reversed(), id: \.self) { Text(String($0)).tag(Int?.some($0)) }
            }
            if r.ing <= 0 { Text(L("cu_salud_vacia")).foregroundStyle(Tema.tintaSuave) }
            else {
                Section {
                    HStack(spacing: 16) {
                        ZStack {
                            Circle().stroke(Tema.linea, lineWidth: 8)
                            Circle().trim(from: 0, to: Double(r.isf ?? 0) / 100).stroke(color(r), style: StrokeStyle(lineWidth: 8, lineCap: .round)).rotationEffect(.degrees(-90))
                            Text(r.isf.map(String.init) ?? "—").font(.title.weight(.bold).monospacedDigit())
                        }
                        .frame(width: 86, height: 86)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(L("cu_salud")).font(.headline)
                            // La banda del Índice SuRoute (libro Cima financiera): hogar sano, alerta o alarma
                            if r.isf != nil { Text(LB(SaludFin.bandaClave(r))).font(.subheadline.weight(.semibold)).foregroundStyle(color(r)) }
                            if r.topeAlarma { Text(IndLibro.t("bt_tope").replacingOccurrences(of: "{n}", with: "\(r.isf ?? 0)").replacingOccurrences(of: "{x}", with: r.alarmas.map { IndLibro.t("i_\($0)").lowercased() }.joined(separator: " · "))).font(.caption).foregroundStyle(Tema.tintaSuave) }
                            Text(L("cu_salud_sub", r.indicadores.filter { $0.estado == .ok }.count, r.indicadores.count)).font(.caption).foregroundStyle(Tema.tintaSuave)
                        }
                    }
                    .padding(.vertical, 6)
                    // El Índice de Ascenso: qué tan cerca están los indicadores de sus metas ideales (sin nivel, para no competir con el de salud)
                    if let asc = r.isfIndicadores {
                        VStack(alignment: .leading, spacing: 4) {
                            HStack(spacing: 10) {
                                Text(L("asc_nom")).font(.subheadline.weight(.semibold))
                                ProgressView(value: Double(asc), total: 100).tint(Tema.oro)
                                Text("\(asc) %").font(.subheadline.weight(.semibold).monospacedDigit())
                            }
                            Text(L("asc_barra", asc)).font(.caption).foregroundStyle(Tema.tintaSuave)
                        }
                        .accessibilityElement(children: .combine)
                        .accessibilityHint(L("asc_ayuda"))
                    }
                } footer: { Text(LB("cu_isf_escala")) }
                // Tu lugar en la montaña (libro Ascenso financiero): solo con los últimos 12 meses, la medición de cada trimestre
                if r.isf != nil, !r.indLibro.isEmpty { Section(IndLibro.t("signos")) { SignosVitalesVista(r: r) } }
                if anio == nil, r.isf != nil { Section { MontanaVista(r: r) } }
                Section {
                    // Cada indicador se abre: qué es, para qué sirve, la fórmula con tus cifras y la rúbrica
                    ForEach(r.indicadores) { i in IndicadorFichaVista(i: i, r: r) }
                }
                // El diagnóstico automático (rúbrica, etapa, plan de acción, ruta en el tiempo y compromisos)
                if let d = DiagnosticoFin.de(r) { DiagnosticoSecciones(d: d, r: r) }
            }
        }
        .fondoPapel()
        .navigationTitle(L("cu_salud"))
    }
    private func color(_ r: SaludFin.Resultado) -> Color { guard r.isf != nil else { return Tema.linea }; return r.banda == "verde" ? Tema.ok : r.banda == "amarillo" ? Tema.oro : Tema.burdeos }
}

/// Los 10 indicadores del libro Cima financiera, con sus cortes de semáforo (igual que la web y Android).
enum IndLibro {
    /// La tasa de usura de referencia para créditos de consumo (efectivo anual), la del libro: diciembre de 2026.
    static let usuraEA = 29.27
    struct Def { let k: String; let mayor: Bool; let a, v: Double; let fmt: String }
    static let defs = [Def(k: "margen", mayor: true, a: 0, v: 0.05, fmt: "pct"), Def(k: "ahorro", mayor: true, a: 0.01, v: 0.10, fmt: "pct"), Def(k: "carga", mayor: false, a: 0.35, v: 0.20, fmt: "pct"),
        Def(k: "costo", mayor: false, a: usuraEA, v: 20, fmt: "ea"), Def(k: "endeuda", mayor: false, a: 0.50, v: 0.30, fmt: "pct"), Def(k: "patrimonio", mayor: true, a: 1, v: 2, fmt: "pat"),
        Def(k: "cobertura", mayor: true, a: 1, v: 3, fmt: "meses"), Def(k: "vivienda", mayor: false, a: 0.40, v: 0.30, fmt: "pct"), Def(k: "productivos", mayor: true, a: 0.05, v: 0.20, fmt: "pct"), Def(k: "autonomia", mayor: true, a: 0, v: 0.10, fmt: "pct")]
    /// color: "verde", "amarillo", "rojo" o nil si no se pudo medir; pts 10/5/0; cont de 0 a 1 (qué tan cerca está del verde).
    struct Ind { let k: String; let v: Double?; let color: String?; let pts: Int; let cont: Double; let fmt: String }
    static func calcular(_ valores: [String: Double?]) -> [Ind] {
        defs.map { d in
            guard let vv = valores[d.k], let v = vv else { return Ind(k: d.k, v: nil, color: nil, pts: 0, cont: 0, fmt: d.fmt) }
            let x = v.isInfinite ? 1e9 : v
            let color = d.mayor ? (x >= d.v ? "verde" : x >= d.a ? "amarillo" : "rojo") : (x <= d.v ? "verde" : x <= d.a ? "amarillo" : "rojo")
            let span = abs(d.v - d.a) > 0 ? abs(d.v - d.a) : 1, dd = d.mayor ? x - d.a : d.a - x
            let cont = color == "verde" ? 1 : color == "amarillo" ? 0.5 + 0.5 * min(1, dd / span) : (x == 1e9 ? 0 : max(0, 0.5 * (1 + dd / span)))
            return Ind(k: d.k, v: v, color: color, pts: color == "verde" ? 10 : color == "amarillo" ? 5 : 0, cont: cont, fmt: d.fmt)
        }
    }
    /// Un texto del grupo «mt» del informe (Índice SuRoute del libro y montaña de 8 niveles).
    @MainActor static func t(_ k: String) -> String { TapasInforme.grupo("mt", k) }
    @MainActor static func valor(_ x: Ind) -> String {
        guard let v = x.v else { return "—" }
        if v.isInfinite { return t("v_sinActivos") }
        switch x.fmt {
        case "pct": return String(format: "%.1f %%", v * 100)
        case "ea": return v == 0 ? t("v_sinDeudas") : String(format: "%.2f %% E.A.", v)
        case "meses": return t("v_meses").replacingOccurrences(of: "{n}", with: String(format: "%.1f", v))
        default: return t(v >= 2 ? "v_patV" : v >= 1 ? "v_patA" : "v_patR")
        }
    }
}
