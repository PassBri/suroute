import Foundation

/// Diagnóstico de salud financiera automático (igual que Android DiagnosticoFin.kt y la web 59-diagnostico.js).
/// Los textos están en diagnostico/<idioma>.json (los mismos archivos de Android); las {variables} se llenan aquí.
@MainActor
enum DiagnosticoFin {
    /// Los textos en el idioma del teléfono (español si no hay).
    static let textos: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "diagnostico"), let d = try? Data(contentsOf: u),
               let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] { return o }
        }
        return [:]
    }()
    static func ui(_ k: String) -> String { ((textos["ui"] as? [String: Any])?[k] as? String) ?? k }
    static func s(_ a: String, _ b: String) -> String { ((textos[a] as? [String: Any])?[b] as? String) ?? b }
    static func lista(_ k: String) -> [String] { textos[k] as? [String] ?? [] }
    static func llenar(_ t: String, _ v: [String: String]) -> String {
        var r = t; for (k, x) in v { r = r.replacingOccurrences(of: "{\(k)}", with: x) }; return r
    }
    static func ficha(_ clave: String) -> [String: Any]? { (textos["fichas"] as? [String: Any])?[clave] as? [String: Any] }

    struct Dim: Identifiable { let k, t, q: String; let desc: [String]; let p, idx: Int; var id: String { k } }
    struct Etapa: Identifiable { let t, a: String; let hecha, ahora: Bool; let n: Int; var sugerida = false; var id: Int { n } }
    /// La etapa que eligió la persona (0 a 7): manda sobre la calculada (igual que la web y Android).
    static let claveEtapa = "fin#etapa-elegida"
    @MainActor static func etapaElegida() -> Int? { Int(Fin.shared.valor(claveEtapa).trimmingCharacters(in: .whitespaces)).flatMap { (0...7).contains($0) ? $0 : nil } }
    struct Moch: Identifiable { let k, nombre: String; let v, ideal: Double; let ok: Bool; let txt: String; var id: String { k } }
    struct Cat: Identifiable { let nombre: String; let mes, pctIng: Double; let tope: Double?; let alto: Bool; let txt: String; var id: String { nombre } }
    struct Tend: Identifiable { let nombre: String; let v: Double?; let subeBien: Bool; var id: String { nombre } }
    struct Estres: Identifiable { let titulo, txt: String; let estado: SaludFin.Estado; var id: String { titulo } }
    struct FilaDeuda: Identifiable { let nombre: String; let buena: Bool; let saldo, tasa, cuota, intMes: Double; let libreEn: String?; var id: String { nombre } }
    struct InfoDeudas { let total, intMes: Double; let filas: [FilaDeuda]; let nota: String }
    struct FilaMeta: Identifiable { let nombre: String; let avance: Double; let aporte, estado: String; var id: String { nombre } }
    struct Estrategia: Identifiable { let titulo, dim, por: String; let pasos: [String]; let mide, fuente: String; var rub = "", compromiso = "", k = "", eid = ""; var id: String { titulo } }
    /** Los escalones de una dimensión de la rúbrica: su nivel hoy y los criterios de cada nivel que le falta. */
    struct GrupoEsc: Identifiable { let t: String; let idx, p: Int; let pasos: [(Int, [Escalon])]; var k = ""; var id: String { t } }
    struct Hito: Identifiable { let fecha, txt, cuando: String; var id: String { fecha + txt } }
    struct Escenario: Identifiable { let nombre: String; let igual, plan: Double; var id: String { nombre } }
    struct Escalon: Identifiable { let t, mes, cap: String; let ok: Bool; var ritmo = "", plan = "", nota = ""; var id: String { t } }
    struct Compromiso: Identifiable { let texto, frec, meta: String; var id: String { texto } }
    struct Resultado {
        let isf, nivel: Int; let resumen: String; let dims: [Dim]; let etapas: [Etapa]; let porDim: [(String, String)]
        let fortalezas: [String]; let alertas: [String]; let mochilas: [Moch]; let cats: [Cat]; let tendencia: [Tend]?; let estabilidad: String
        let estres: [Estres]; let deudas: InfoDeudas?; let metas: [FilaMeta]; let metasNota: String; let plan: [(String, [Estrategia])]
        let hitos: [Hito]; let netoHoy: Double; let escenarios: [Escenario]; let escalonesAyuda: String; let escalones: [Escalon]
        let compromisos: [Compromiso]; let revision, confianza: String; let glosario: [(String, String)]; let metodo: String
        var escGrupos: [GrupoEsc] = []; var cumbre: [Escalon] = []; var rubAyuda = "", cumbreAyuda = ""
    }

    private static func lin(_ v: Double?, _ malo: Double, _ bueno: Double) -> Double? {
        guard let v, !v.isNaN else { return nil }; if v.isInfinite { return bueno > malo ? 1 : 0 }
        return min(1, max(0, (v - malo) / (bueno - malo)))
    }
    private static func prom(_ xs: [Double?]) -> Double? { let l = xs.compactMap { $0 }; return l.isEmpty ? nil : l.reduce(0, +) / Double(l.count) }
    /// Bajo el 1 % se muestra un decimal (0,2 %): así «das el 0 %» no contradice el monto que sí das.
    static func P(_ v: Double?) -> String {
        let x = (v ?? 0) * 100
        if x != 0 && abs(x) < 1 { let f = NumberFormatter(); f.numberStyle = .decimal; f.maximumFractionDigits = 1; return (f.string(from: NSNumber(value: x)) ?? "0") + " %" }
        return "\(Int(x.rounded())) %"
    }
    static func N1(_ v: Double) -> String { abs(v - v.rounded()) < 0.05 ? "\(Int(v.rounded()))" : String(format: "%.1f", locale: .current, v) }
    static func mes(_ k: Int) -> String {
        let f = DateFormatter(); f.locale = .current; f.setLocalizedDateFormatFromTemplate("MMMM yyyy")
        return f.string(from: Fecha.cal.date(byAdding: .month, value: k, to: Date()) ?? Date())
    }
    static func dia(_ n: Int) -> String {
        let f = DateFormatter(); f.locale = .current; f.dateStyle = .long
        return f.string(from: Fecha.cal.date(byAdding: .day, value: n, to: Date()) ?? Date())
    }
    static func claveEstado(_ e: MetasFin.Estado) -> String {
        switch e { case .lograda: return "lograda"; case .aTiempo: return "atiempo"; case .atrasada: return "atrasada"; case .vencida: return "vencida"; case .sinFecha: return "sinfecha" }
    }
    static func nombreCat(_ t: String, _ c: String) -> String { let n = L("cu_cat_\(t)_\(c)"); return n.hasPrefix("cu_cat_") ? c : n }

    /// La deuda que recibe el dinero extra: la primera según el método, entre todas (igual que el plan de pagos).
    static func objetivo(_ vivas: [Deudas.Hoy]) -> Deudas.Hoy? {
        let ex = max(0, Deudas.extra), m = Deudas.metodo
        func rapida(_ x: Deudas.Hoy) -> Bool { x.actual <= 3 * (x.deuda.minimo + ex) }
        return vivas.enumerated().sorted { a, b in let x = a.element, y = b.element
            switch m {
            case "bola": return x.actual < y.actual
            case "flujo": let p = x.deuda.minimo > 0 ? x.actual / x.deuda.minimo : .greatestFiniteMagnitude, q = y.deuda.minimo > 0 ? y.actual / y.deuda.minimo : .greatestFiniteMagnitude; return p != q ? p < q : x.deuda.tasa > y.deuda.tasa
            case "hibrido": let qa = rapida(x), qb = rapida(y); if qa != qb { return qa }; return qa ? x.actual < y.actual : (x.deuda.tasa != y.deuda.tasa ? x.deuda.tasa > y.deuda.tasa : x.actual < y.actual)
            case "propio": return a.offset < b.offset
            default: return x.deuda.tasa != y.deuda.tasa ? x.deuda.tasa > y.deuda.tasa : x.actual < y.actual
            }
        }.first?.element
    }

    static func aplica(_ k: String, _ c: [String: Double]) -> Bool {
        func v(_ x: String) -> Double { c[x] ?? 0 }
        switch k {
        case "siempre": return true
        case "deficit": return v("deficitM") > 0
        case "gastar_fragil": return v("nivGastar") >= 2
        case "gastar_no_solida": return v("nivGastar") >= 1
        case "gastar_bien": return v("nivGastar") <= 1
        case "amarilla_alta": return v("excesoAm") > 0
        case "hormiga": return v("hormiga") > 0.03 || v("suscM") > 0
        case "fijos_altos": return v("excesoVe") > 0 || v("vivienda") > 0.35
        case "ahorro_bajo": return v("cons") < 0.2
        case "ahorro_en_camino": return v("cons") > 0 && v("cons") < 0.2
        case "fondo_bajo": return v("fondo") < 3
        case "fondo_sobra": return v("fondo") > 6
        case "ahorrar_fragil": return v("nivAhorrar") >= 2
        case "ahorrar_o_gastar": return v("nivAhorrar") >= 1 || v("nivGastar") >= 1
        case "deudas_consumo": return v("malas") > 0
        case "deber_fragil": return v("nivDeber") >= 2 || v("malas") > 0
        case "deuda_cara": return v("dti") > 0.3 || v("tasaCara") > 20
        case "tiene_deudas": return v("nDeudas") > 0
        case "deuda_liberada": return v("primeraLibre") > 0
        case "deuda_grande": return v("deudaTotal") > v("ingM") * 12
        case "metas_revisar": return v("nMetas") == 0 || v("metasMal") > 0 || v("metasIrreales") > 0
        case "sin_pasivos": return v("pasivos") < 0.05
        case "listo_invertir": return v("fondo") >= 3 && v("cons") >= 0.1
        case "una_fuente": return v("nFuentes") <= 1 || v("cvIng") > 0.25
        default: return false
        }
    }

    /// Las cinco dimensiones de la rúbrica como (puntos, nivel 0 Sólida … 3 Vulnerable), en orden gastar, ahorrar, deber, crecer y dar.
    /// El Índice de Salud Financiera es su promedio (SaludFin.de lo usa), así el número, el nivel y cada «Estás aquí» dicen lo mismo.
    @MainActor static func dimsP(_ r: SaludFin.Resultado) -> [(Int, Int)]? {
        guard let det = r.det, r.ing > 0 else { return nil }
        func ind(_ k: String) -> Double? { r.indicadores.first { $0.clave == k }?.valor }
        let verde = det.fijos / r.ing, amarilla = (det.gas - det.fijos) / r.ing, roja = (det.aho + det.inv) / r.ing
        let fondo = ind("fondo"), flujo = ind("flujo"), liquidez = ind("liquidez"), gastoIng = ind("gasto"), tasaAhorro = ind("ahorro"), cons = ind("construye") ?? 0
        let dti = ind("dti") ?? 0, endeuda = ind("endeuda"), liqCorr = ind("liqcorr"), buenas = ind("buenas"), pasivos = ind("pasivos") ?? 0
        let libertad = ind("libertad"), netoIng = ind("netoing")
        let vivas = det.deudas.filter { $0.actual > 0 }, malas = vivas.filter { !$0.deuda.buena }
        let metas = det.actual ? MetasFin.hoy(Libro.todos()) : []
        let metasBien = metas.filter { $0.estado == .lograda || $0.estado == .aTiempo }.count
        let genR = det.gen / r.ing, metaDar = metas.contains { $0.meta.clase == "gen" }
        let penal = max(0, verde - 0.5) + max(0, amarilla - 0.3) + max(0, 0.2 - roja)
        let pMetas: Double? = metas.isEmpty ? nil : Double(metasBien) / Double(metas.count)
        let pts: [String: Double?] = [
            "gastar": prom([lin(flujo, 0, 0.2), lin(liquidez, 1, 1.2), lin(gastoIng, 1, 0.7), lin(penal, 0.3, 0)]),
            "ahorrar": prom([lin(tasaAhorro, 0, 0.1), lin(cons, 0, 0.2), lin(fondo ?? 0, 0, 3)]),
            "deber": prom([vivas.isEmpty ? 1 : lin(dti, 0.5, 0.2), endeuda.flatMap { lin($0, 1, 0.3) }, liqCorr.flatMap { lin($0, 0.5, 1) }, buenas.flatMap { lin($0, 0, 0.5) }]),
            "crecer": prom([lin(pasivos, 0, 0.2), lin(libertad, 0, 1), netoIng.flatMap { lin($0, 0, 1) }, pMetas]),
            // Dar: qué parte de lo que entra compartes (meta 10 %) y si tienes una meta de «Dar»
            "dar": prom([lin(genR, 0, 0.1), metaDar ? 1 : 0]),
        ]
        let fl = flujo ?? 0, gi = gastoIng ?? 1, fo = fondo ?? 0
        let en: Double = endeuda.map { $0.isFinite ? $0 : 2 } ?? 0
        let nivelK: [String: Int] = [
            "gastar": fl < 0 ? 3 : (gi > 0.85 || fl < 0.05) ? 2 : (gi <= 0.7 && fl >= 0.1 && penal <= 0.05) ? 0 : 1,
            "ahorrar": cons >= 0.2 && fo >= 3 ? 0 : cons >= 0.1 && fo >= 1 ? 1 : (cons > 0.005 || fo >= 1) ? 2 : 3,
            "deber": vivas.isEmpty ? 0 : (dti > 0.4 || en > 1) ? 3 : (dti > 0.3 || en > 0.5) ? 2 : (!malas.isEmpty || en > 0.3) ? 1 : 0,
            "crecer": netoIng == nil ? (r.neto > 0 ? 2 : 3) : (netoIng! >= 1 && pasivos >= 0.1) ? 0 : (netoIng! >= 0.5 && (pasivos > 0 || (!metas.isEmpty && metasBien * 2 >= metas.count))) ? 1 : (r.neto > 0 || !metas.isEmpty) ? 2 : 3,
            // Dar con déficit no es sostenible; no dar no es vulnerabilidad, es que aún no hay espacio
            "dar": genR > 0.0005 && fl < 0 ? 3 : genR >= 0.05 ? 0 : genR >= 0.01 ? 1 : 2,
        ]
        let banda = [(80, 100), (60, 79), (40, 59), (0, 39)]
        return ["gastar", "ahorrar", "deber", "crecer", "dar"].map { k in
            let idx = nivelK[k]!, (lo, hi) = banda[idx], f = min(1, max(0, (pts[k] ?? nil) ?? 0.5))
            return (Int((Double(lo) + f * Double(hi - lo)).rounded()), idx)
        }
    }

    static func de(_ r: SaludFin.Resultado) -> Resultado? {
        // El anillo del diagnóstico es el de la rúbrica (coincide con cada «Estás aquí»); el Índice SuRoute va aparte
        guard let isf = r.rubrica ?? r.isf, let det = r.det, r.ing > 0 else { return nil }
        let n = max(1, det.meses); func M(_ v: Double) -> Double { v / n }
        func ind(_ k: String) -> Double? { r.indicadores.first { $0.clave == k }?.valor }
        func cat(_ k: String) -> Double { det.cats[k] ?? 0 }
        let ingM = M(r.ing), gasM = M(det.gas), ahoM = M(det.aho), invM = M(det.inv), genM = M(det.gen), construyeM = ahoM + invM
        let verde = det.fijos / r.ing, amarilla = (det.gas - det.fijos) / r.ing, roja = (det.aho + det.inv) / r.ing
        let fijosM = M(det.fijos), fondo = ind("fondo"), emergencia = (fondo ?? 0) * fijosM
        let flujo = ind("flujo"), liquidez = ind("liquidez"), gastoIng = ind("gasto"), tasaAhorro = ind("ahorro"), cons = ind("construye") ?? 0
        let dti = ind("dti") ?? 0, endeuda = ind("endeuda"), liqCorr = ind("liqcorr"), buenas = ind("buenas"), pasivos = ind("pasivos") ?? 0
        let libertad = ind("libertad"), netoIng = ind("netoing")
        let vivas = det.deudas.filter { $0.actual > 0 }, malas = vivas.filter { !$0.deuda.buena }
        let metas = det.actual ? MetasFin.hoy(Libro.todos()) : []
        let metasBien = metas.filter { $0.estado == .lograda || $0.estado == .aTiempo }.count
        let penal = max(0, verde - 0.5) + max(0, amarilla - 0.3) + max(0, 0.2 - roja)
        let pMetas: Double? = metas.isEmpty ? nil : Double(metasBien) / Double(metas.count)
        // Las cuatro dimensiones: las mismas que dan el Índice de Salud Financiera (su promedio), calculadas en SaludFin.de
        let dp = r.dimsP ?? dimsP(r) ?? []
        let dimsTx = textos["dims"] as? [String: [String: Any]] ?? [:]
        let dims = ["gastar", "ahorrar", "deber", "crecer", "dar"].enumerated().map { n, k -> Dim in
            let (p, idx) = n < dp.count ? dp[n] : (0, 3), d = dimsTx[k] ?? [:]
            return Dim(k: k, t: d["t"] as? String ?? k, q: d["q"] as? String ?? "", desc: d["desc"] as? [String] ?? [], p: p, idx: idx)
        }
        let nivelK = Dictionary(uniqueKeysWithValues: dims.map { ($0.k, $0.idx) })
        let fl = flujo ?? 0, gi = gastoIng ?? 1, fo = fondo ?? 0
        let en: Double = endeuda.map { $0.isFinite ? $0 : 2 } ?? 0
        let cumple = [flujo != nil && fl >= 0, fo >= 1, malas.isEmpty, fo >= 3, cons >= 0.2, (netoIng ?? 0) >= 1 && en <= 0.3, pasivos >= 0.2, (libertad ?? 0) >= 1]
        let etapaSug = cumple.firstIndex(of: false) ?? -1, eleg = etapaElegida()
        let etapa = eleg ?? etapaSug
        let etapasTx = textos["etapas"] as? [[String]] ?? []
        let etapas = etapasTx.enumerated().map { Etapa(t: $1.first ?? "", a: $1.last ?? "", hecha: cumple[$0], ahora: $0 == etapa, n: $0, sugerida: eleg != nil && $0 == etapaSug && $0 != etapa) }

        let faltaConstr = max(0, 0.2 * ingM - construyeM), deficitM = max(0, -(ingM - gasM - ahoM - invM - genM))
        let falta1 = max(0, fijosM - emergencia), falta3 = max(0, 3 * fijosM - emergencia)
        let excesoAm = max(0, amarilla - 0.3) * ingM, excesoVe = max(0, verde - 0.5) * ingM
        let hormiga = cat("gas:hormiga") / max(det.gas, 1)
        let gastosCat = det.cats.filter { $0.key.hasPrefix("gas:") && $0.value > 0 }.sorted { $0.value > $1.value }
        let mesesDef = det.porMes.filter { $0.disp < 0 }.count
        let plan = vivas.isEmpty ? nil : Deudas.planFin(vivas, metodo: Deudas.metodo, extra: Deudas.extra)
        let metodoTx = s("metodos", Deudas.metodo)

        var alertas: [String] = []
        if deficitM > 0 { alertas.append(llenar(ui("alDeficit"), ["v": Plata.texto(deficitM)])) }
        if mesesDef > 1 { alertas.append(llenar(ui("alMesesRojo"), ["n": "\(mesesDef)", "total": "\(det.porMes.count)"])) }
        if fo < 1 { alertas.append(ui("alFondo")) }
        if dti > 0.4 { alertas.append(llenar(ui("alDti"), ["v": P(dti)])) }
        if !malas.isEmpty { alertas.append(llenar(ui("alConsumo"), ["n": "\(malas.count)", "v": Plata.texto(malas.reduce(0) { $0 + $1.actual })])) }
        if amarilla > 0.35 { alertas.append(llenar(ui("alAmarilla"), ["v": P(amarilla)])) }
        if hormiga > 0.08 { alertas.append(llenar(ui("alHormiga"), ["v": P(hormiga)])) }
        if let e = endeuda, e > 0.5 { alertas.append(llenar(ui("alEndeuda"), ["v": e.isFinite ? P(e) : "100 %"])) }

        var gastarTx = deficitM > 0 ? llenar(ui("gastarDeficit"), ["v": Plata.texto(deficitM)]) : llenar(ui("gastarLibre"), ["v": P(max(0, fl))])
        gastarTx += " " + llenar(ui("gastar"), ["gasto": P(gastoIng), "verde": P(verde), "amarilla": P(amarilla), "roja": P(roja)])
        if let top = gastosCat.first { gastarTx += " " + llenar(ui("gastarTop"), ["cat": nombreCat("gas", String(top.key.dropFirst(4))), "v": P(top.value / det.gas)]) }
        let txt: [String: String] = [
            "gastar": gastarTx,
            "ahorrar": llenar(ui("ahorrar"), ["ahorro": P(tasaAhorro), "construye": P(cons)]) + " " + (fondo.map { llenar(ui("ahorrarFondo"), ["v": N1($0)]) } ?? ui("ahorrarSinFondo")),
            "deber": vivas.isEmpty ? ui("deberSin") : llenar(ui("deber"), ["total": Plata.texto(r.pasivos), "n": "\(vivas.count)", "consumo": malas.isEmpty ? "" : llenar(ui("deberConsumo"), ["n": "\(malas.count)"]),
                "dti": P(dti), "endeuda": (endeuda?.isFinite ?? false) ? P(endeuda) : "100 %"]) + " " + (plan?.meses.map { llenar(ui("deberPlan"), ["metodo": metodoTx, "fecha": mes($0)]) } ?? ui("deberNoPlan")),
            "crecer": llenar(ui("crecer"), ["neto": Plata.texto(r.neto), "anios": N1(netoIng ?? 0), "pasivos": P(pasivos), "libertad": P(min(1, libertad ?? 0))]) + " " +
                (metas.isEmpty ? ui("crecerSinMetas") : llenar(ui("crecerMetas"), ["n": "\(metas.count)", "ok": "\(metasBien)"])),
            "dar": det.gen > 0 ? llenar(ui("dar"), ["p": P(det.gen / r.ing), "m": Plata.texto(genM.rounded())]) + " " + ui((flujo ?? 0) < 0 ? "darDeficit" : det.gen / r.ing < 0.01 ? "darPoco" : "darBien") : ui("darNo"),
        ]
        let niveles = lista("niveles"), plural = lista("nivelesPlural")
        let nivelG = isf >= 80 ? 0 : isf >= 60 ? 1 : isf >= 40 ? 2 : 3
        let fuerte = dims.max { $0.p < $1.p }!, debil = dims.min { $0.p < $1.p }!
        let resumen = llenar(ui("resumen"), ["isf": "\(isf)", "nivel": plural.indices.contains(nivelG) ? plural[nivelG] : "", "texto": lista("resumenNivel").indices.contains(nivelG) ? lista("resumenNivel")[nivelG] : "",
            "fuerte": fuerte.t, "debil": debil.t, "etapa": etapa < 0 ? ui("cumbreTxt") : llenar(ui("etapaTxt"), ["n": "\(etapa + 1)", "nombre": etapas[etapa].t.lowercased()])])
        let porDim = dims.map { ("\($0.t) · \(niveles.indices.contains($0.idx) ? niveles[$0.idx] : "").", txt[$0.k] ?? "") }

        // Tendencia, estabilidad y fuentes
        // El mes en curso aún no termina: la tendencia, el mejor y el peor mes y la estabilidad se miden con los meses cerrados (igual que la web)
        let ymHoyDx = String(Fecha.iso().prefix(7))
        let lm = det.porMes.count > 1 && det.porMes.last?.ym == ymHoyDx ? Array(det.porMes.dropLast()) : det.porMes
        func tramo(_ xs: ArraySlice<SaludFin.MesSuma>) -> (Double, Double, Double)? { xs.isEmpty ? nil : (xs.reduce(0) { $0 + $1.ing } / Double(xs.count), xs.reduce(0) { $0 + $1.gas } / Double(xs.count), xs.reduce(0) { $0 + $1.aho + $1.inv } / Double(xs.count)) }
        let rec = tramo(lm.suffix(3)), ant = lm.count >= 6 ? tramo(lm.dropLast(3).suffix(3)) : nil
        func cambio(_ a: Double, _ b: Double) -> Double? { b != 0 ? (a - b) / b : nil }
        let tendencia: [Tend]? = (rec != nil && ant != nil) ? [Tend(nombre: ui("tendIng"), v: cambio(rec!.0, ant!.0), subeBien: true), Tend(nombre: ui("tendGas"), v: cambio(rec!.1, ant!.1), subeBien: false), Tend(nombre: ui("tendCon"), v: cambio(rec!.2, ant!.2), subeBien: true)] : nil
        func cv(_ vs: [Double]) -> Double? { guard vs.count >= 2 else { return nil }; let m = vs.reduce(0, +) / Double(vs.count); return m != 0 ? sqrt(vs.reduce(0) { $0 + ($1 - m) * ($1 - m) } / Double(vs.count)) / m : nil }
        let cvIng = cv(lm.map(\.ing)), cvGas = cv(lm.map(\.gas))
        let fuentes = det.cats.filter { $0.key.hasPrefix("ing:") && $0.value > 0 }.sorted { $0.value > $1.value }.map { (nombreCat("ing", String($0.key.dropFirst(4))), $0.value / r.ing) }
        func nomMes(_ ym: String) -> String { let p = ym.split(separator: "-").compactMap { Int($0) }; guard p.count == 2, let d = Fecha.cal.date(from: DateComponents(year: p[0], month: p[1])) else { return ym }
            let f = DateFormatter(); f.locale = .current; f.setLocalizedDateFormatFromTemplate("MMMM yyyy"); return f.string(from: d) }
        var est: [String] = []
        if let mj = lm.max(by: { $0.disp < $1.disp }), let pe = lm.min(by: { $0.disp < $1.disp }), mj.ym != pe.ym {
            est.append(llenar(ui("mejorPeor"), ["mejor": nomMes(mj.ym), "v1": Plata.texto(mj.disp), "peor": nomMes(pe.ym), "v2": pe.disp < 0 ? llenar(ui("faltaron"), ["v": Plata.texto(-pe.disp)]) : llenar(ui("quedaron"), ["v": Plata.texto(pe.disp)])]))
        }
        if let c = cvIng { est.append(llenar(ui("ingTxt"), ["e": ui(c < 0.1 ? "ingMuyEstables" : c < 0.25 ? "ingAlgoVariables" : "ingMuyVariables"), "v": P(c)]) + (c >= 0.25 ? " " + ui("ingConsejo") : "")) }
        if let c = cvGas { est.append(llenar(ui("gasTxt"), ["e": ui(c < 0.1 ? "gasParejos" : c < 0.25 ? "gasPoco" : "gasMucho"), "v": P(c)])) }
        if fuentes.count == 1 { est.append(llenar(ui("fuenteUna"), ["f": fuentes[0].0])) }
        else if fuentes.count > 1 { est.append(llenar(ui("fuenteVarias"), ["n": "\(fuentes.count)", "f": fuentes[0].0, "v": P(fuentes[0].1)]) + (fuentes[0].1 > 0.8 ? " " + ui("fuenteDepende") : "")) }
        // Mochilas y categorías
        let mochilas = [("verde", verde, 0.5), ("amarilla", amarilla, 0.3), ("roja", roja, 0.2)].map { k, v, ideal -> Moch in
            let tope = k != "roja", ok = tope ? v <= ideal + 0.02 : v >= ideal - 0.02, ajuste = (tope ? max(0, v - ideal) : max(0, ideal - v)) * ingM
            return Moch(k: k, nombre: ui(k == "verde" ? "mochVerde" : k == "amarilla" ? "mochAmarilla" : "mochRoja"), v: v, ideal: ideal, ok: ok,
                        txt: llenar(ui(tope ? "mochTxtHasta" : "mochTxtDesde"), ["v": P(v), "ideal": P(ideal)]) + (!ok && ajuste > 1 ? llenar(ui(tope ? "mochBaja" : "mochSube"), ["v": Plata.texto(ajuste)]) : ""))
        }
        let topes: [String: Double] = ["hogar": 0.35, "alimentacion": 0.15, "transporte": 0.15, "salud": 0.1, "educacion": 0.15, "familia": 0.1, "deudas": 0.3, "diversion": 0.1, "compras": 0.05, "suscripciones": 0.03, "hormiga": 0.03, "otro": 0.1]
        let cats = gastosCat.prefix(8).map { kv -> Cat in let c = String(kv.key.dropFirst(4)), pi = kv.value / r.ing, tp = topes[c]
            return Cat(nombre: nombreCat("gas", c), mes: M(kv.value), pctIng: pi, tope: tp, alto: tp.map { pi > $0 } ?? false, txt: (tp.map { pi > $0 } ?? false) ? s("topes", c) : ui("sano")) }
        // Deudas
        let intMes = vivas.reduce(0) { $0 + $1.actual * tasaMes($1.deuda.tasa) }, cara = vivas.filter { $0.deuda.tasa > 0 }.max { $0.deuda.tasa < $1.deuda.tasa }
        let filas = vivas.map { FilaDeuda(nombre: $0.deuda.nombre, buena: $0.deuda.buena, saldo: $0.actual, tasa: $0.deuda.tasa, cuota: $0.deuda.minimo, intMes: $0.actual * tasaMes($0.deuda.tasa), libreEn: plan?.fin[$0.deuda.id].map(mes)) }
            .sorted { $0.tasa != $1.tasa ? $0.tasa > $1.tasa : $0.saldo > $1.saldo }
        let sinTasa = filas.filter { $0.tasa == 0 }.map { "«\($0.nombre)»" }
        let infoDeudas: InfoDeudas? = vivas.isEmpty ? nil : InfoDeudas(total: r.pasivos, intMes: intMes, filas: filas, nota: [llenar(ui("deudaTxt"), ["v": Plata.texto(intMes)]),
            cara.map { llenar(ui("deudaCaraTxt"), ["d": $0.deuda.nombre, "t": N1($0.deuda.tasa)]) }, sinTasa.isEmpty ? nil : llenar(ui("deudaSinTasa"), ["d": sinTasa.joined(separator: ", ")])].compactMap { $0 }.joined(separator: " "))
        // Metas
        let margen = max(0, ingM - gasM - genM - ahoM - invM) + ahoM
        func irreal(_ m: MetasFin.Hoy) -> Bool { m.estado != .lograda && (m.estado == .vencida || m.aporteMes > max(margen, ingM * 0.3)) }
        let aporteMetas = metas.filter { $0.estado != .lograda && !irreal($0) }.reduce(0) { $0 + $1.aporteMes }
        let filasMeta = metas.map { m -> FilaMeta in
            let e = irreal(m) ? "irreal" : claveEstado(m.estado)
            return FilaMeta(nombre: m.meta.nombre, avance: m.pct, aporte: irreal(m) || m.aporteMes <= 0 ? "—" : llenar(ui("porMes"), ["v": Plata.texto(m.aporteMes.rounded(.up))]), estado: s("metasEstado", e)) }
        let metasNota = [metas.contains(where: irreal) ? ui("metasIrreal") : nil, aporteMetas > 0 ? llenar(ui(aporteMetas <= margen ? "metasCaben" : "metasNoCaben"), ["a": Plata.texto(aporteMetas), "m": Plata.texto(margen)]) : nil].compactMap { $0 }.joined(separator: " ")

        // Biblioteca: estrategias, compromisos y pruebas de resistencia
        let ordenPlan = vivas.filter { plan?.fin[$0.deuda.id] != nil }.sorted { plan!.fin[$0.deuda.id]! < plan!.fin[$1.deuda.id]! }
        let obj = objetivo(vivas), vidaM = gasM + genM
        let metasMal = metas.filter { $0.estado == .atrasada || $0.estado == .vencida }.count
        let c: [String: Double] = ["ingM": ingM, "gastoIng": gastoIng ?? 0, "deficitM": deficitM, "amarilla": amarilla, "excesoAm": excesoAm, "excesoVe": excesoVe,
            "vivienda": cat("gas:hogar") / r.ing, "hormiga": hormiga, "hormigaM": M(cat("gas:hormiga")), "suscM": M(cat("gas:suscripciones")), "cons": cons, "construyeM": construyeM,
            "fondo": fo, "fijosM": fijosM, "emergencia": emergencia, "falta1": falta1, "falta3": falta3, "malas": Double(malas.count), "nDeudas": Double(vivas.count), "deudaTotal": r.pasivos,
            "extra": Deudas.extra, "dti": dti, "endeuda": endeuda.map { $0.isFinite ? $0 : 1 } ?? 0, "tasaCara": cara?.deuda.tasa ?? 0, "cuotaLibre": ordenPlan.first?.deuda.minimo ?? 0,
            "nMetas": Double(metas.count), "metasMal": Double(metasMal), "metasIrreales": metas.contains(where: irreal) ? 1 : 0, "aporteMetas": aporteMetas, "margen": margen,
            "pasivos": pasivos, "vidaM": vidaM, "nFuentes": Double(fuentes.count), "cvIng": cvIng ?? 0, "nivGastar": Double(nivelK["gastar"]!), "nivAhorrar": Double(nivelK["ahorrar"]!),
            "nivDeber": Double(nivelK["deber"]!), "primeraLibre": ordenPlan.isEmpty ? 0 : 1]
        func v(_ x: String) -> Double { c[x] ?? 0 }
        let revision = dia(30)
        let vars: [String: String] = ["ingreso": Plata.texto(ingM), "gasto_pct": P(v("gastoIng")), "deficit": Plata.texto(deficitM), "verde_ideal": Plata.texto(ingM * 0.5), "amarilla_ideal": Plata.texto(ingM * 0.3),
            "roja_ideal": Plata.texto(ingM * 0.2), "amarilla_pct": P(amarilla), "exceso_amarilla": Plata.texto(excesoAm), "tope_semanal": Plata.texto(ingM * 0.3 / 4.3), "exceso_verde": Plata.texto(excesoVe),
            "vivienda_pct": P(v("vivienda")), "hormiga_mes": Plata.texto(v("hormigaM")), "suscripciones_mes": Plata.texto(v("suscM")), "tope_hormiga": Plata.texto(ingM * 0.03), "valor_hora": Plata.texto(ingM / 192),
            "ahorro_pct": P(cons), "aporte_inicial": Plata.texto(max(construyeM, ingM * 0.1)), "aporte_10": Plata.texto(ingM * 0.1), "meses_al_20": "\(max(0, Int(((0.2 - cons) * 100).rounded(.up))))",
            "fondo_meses": N1(fo), "gasto_fijo_mes": Plata.texto(fijosM), "fondo_3": Plata.texto(fijosM * 3), "fondo_6": Plata.texto(fijosM * 6), "falta_1mes": Plata.texto(falta1), "falta_3meses": Plata.texto(falta3),
            "aporte_fondo": Plata.texto(max(falta3 / 12, ingM * 0.05)), "excedente_fondo": Plata.texto(emergencia - fijosM * 6), "deudas_consumo": "\(malas.count)", "deuda_total": Plata.texto(r.pasivos),
            "libre_en": plan?.meses.map(mes) ?? "—", "metodo": s("metodosLargo", Deudas.metodo), "deuda_objetivo": obj?.deuda.nombre ?? "—", "abono_extra": Plata.texto(Deudas.extra > 0 ? Deudas.extra : ingM * 0.05),
            "dti_pct": P(dti), "endeuda_pct": P(v("endeuda")), "deuda_cara": cara?.deuda.nombre ?? "—", "tasa_cara": "\(N1(v("tasaCara"))) %", "deuda_liberada": ordenPlan.first?.deuda.nombre ?? "—",
            "cuota_liberada": Plata.texto(v("cuotaLibre")), "metas_atrasadas": "\(metasMal)", "aporte_metas": Plata.texto(aporteMetas), "margen": Plata.texto(margen), "pasivo_10": Plata.texto(vidaM * 0.1),
            "revision": revision, "fecha_15": dia(15)]
        func activo(_ o: [String: Any]) -> Bool { (o["activo"] as? Bool) != false }
        func num(_ o: [String: Any], _ k: String) -> Double { (o[k] as? NSNumber)?.doubleValue ?? 0 }
        // Estrategias elegidas por la rúbrica (igual que la web): sirven al nivel en que está su dimensión, de la dimensión más débil a la más fuerte
        let pDim = Dictionary(uniqueKeysWithValues: dims.map { ($0.k, $0.p) })
        func dimDe(_ e: [String: Any]) -> String { e["dim"] as? String ?? "" }
        func sirve(_ e: [String: Any]) -> Bool { let ns = (e["niveles"] as? [NSNumber] ?? []).map(\.intValue)
            return activo(e) && aplica(e["cuando"] as? String ?? "", c) && (ns.isEmpty || ns.contains(nivelK[dimDe(e)] ?? -1)) }
        let todas = textos["estrategias"] as? [[String: Any]] ?? []
        let ests = todas.filter(sirve).sorted { a, b in
            let na = nivelK[dimDe(a)] ?? 0, nb = nivelK[dimDe(b)] ?? 0; if na != nb { return na > nb }
            let pa = pDim[dimDe(a)] ?? 0, pb = pDim[dimDe(b)] ?? 0; if pa != pb { return pa < pb }
            return num(a, "prio") > num(b, "prio") }
        func rub(_ e: [String: Any]) -> String { guard let n = nivelK[dimDe(e)] else { return "" }; let d = s("dimsCorto", dimDe(e))
            return n == 0 ? llenar(ui("rubMant"), ["d": d]) : llenar(ui("rubDe"), ["d": d, "a": n < niveles.count ? niveles[n] : "", "b": n - 1 < niveles.count ? niveles[n - 1] : ""]) }
        func comp(_ e: [String: Any]) -> String { llenar((e["compromiso"] as? [String: Any])?["texto"] as? String ?? "", vars) }
        let elegidas = [1, 3, 12].map { h in Array(ests.filter { Int(num($0, "h")) == h }.prefix(3)) }
        let planAccion = zip([1, 3, 12], ["hz1", "hz3", "hz12"]).enumerated().map { i, hk in (ui(hk.1), elegidas[i].map { e in
            Estrategia(titulo: e["titulo"] as? String ?? "", dim: s("dimsCorto", dimDe(e)), por: llenar(e["por"] as? String ?? "", vars),
                       pasos: (e["pasos"] as? [String] ?? []).map { llenar($0, vars) }, mide: llenar(e["mide"] as? String ?? "", vars), fuente: e["fuente"] as? String ?? "", rub: rub(e), compromiso: comp(e), k: dimDe(e), eid: e["id"] as? String ?? "") }) }.filter { !$0.1.isEmpty }
        // Los compromisos salen de las estrategias elegidas (cada una trae el suyo); siempre cierra la revisión
        let vistas = Set(elegidas.flatMap { $0 }.compactMap { $0["id"] as? String })
        var conComp = ests.filter { vistas.contains($0["id"] as? String ?? "") && $0["compromiso"] is [String: Any] }.prefix(5).map { $0 }
        if let rv = todas.first(where: { ($0["id"] as? String) == "revision" && $0["compromiso"] is [String: Any] }), !conComp.contains(where: { ($0["id"] as? String) == "revision" }) { conComp.append(rv) }
        let compromisos = conComp.map { e -> Compromiso in let k = e["compromiso"] as? [String: Any] ?? [:]
            return Compromiso(texto: llenar(k["texto"] as? String ?? "", vars), frec: k["frec"] as? String ?? "", meta: llenar(k["meta"] as? String ?? "", vars)) }
        let estres = (textos["estres"] as? [[String: Any]] ?? []).filter { activo($0) && (($0["tipo"] as? String) != "sube_tasa" || !vivas.isEmpty) }.map { e -> Estres in
            let x = num(e, "valor"), t = e["titulo"] as? String ?? ""
            switch e["tipo"] as? String ?? "" {
            case "sin_ingreso": let m = vidaM > 0 ? emergencia / vidaM : 0; let caja = r.libreCaja > 0 && vidaM > 0 ? " " + llenar(ui("esSinCaja"), ["v": Plata.texto(r.libreCaja), "m": N1((emergencia + r.libreCaja) / vidaM)]) : ""; return Estres(titulo: t, txt: llenar(ui("esSin"), ["v": Plata.texto(emergencia), "m": N1(m)]) + caja, estado: m >= 3 ? .ok : m >= 1 ? .medio : .bajo)
            case "baja_ingreso": let f = (1 - x / 100) * ingM - vidaM - construyeM
                return Estres(titulo: t, txt: f >= 0 ? llenar(ui("esBajaOk"), ["v": Plata.texto(f)]) : llenar(ui("esBajaMal"), ["v": Plata.texto(-f)]), estado: f >= 0 ? .ok : (1 - x / 100) * ingM - vidaM >= 0 ? .medio : .bajo)
            case "sube_gasto": let f = ingM - vidaM * (1 + x / 100) - construyeM
                return Estres(titulo: t, txt: f >= 0 ? llenar(ui("esSubeOk"), ["v": Plata.texto(f)]) : llenar(ui("esSubeMal"), ["v": Plata.texto(-f)]), estado: f >= 0 ? .ok : .bajo)
            case "sube_tasa": let m = r.pasivos * x / 1200; return Estres(titulo: t, txt: llenar(ui("esTasa"), ["v": Plata.texto(m), "p": P(m / ingM)]), estado: m / ingM < 0.03 ? .ok : .medio)
            default: let g = fijosM * (x > 0 ? x : 1)
                return Estres(titulo: t, txt: emergencia >= g ? llenar(ui("esImpreOk"), ["v": Plata.texto(g)]) : llenar(ui("esImpreMal"), ["v": Plata.texto(g - emergencia)]), estado: emergencia >= g ? .ok : .bajo)
            }
        }
        // Ruta en el tiempo
        func cuando(_ k: Int) -> String { k <= 1 ? ui("enEsteMes") : k < 24 ? llenar(ui("enMeses"), ["n": "\(k)"]) : llenar(ui("enAnios"), ["n": N1(Double(k) / 12)]) }
        var hs: [(Int, String)] = []
        if falta1 > 0 && ahoM > 0 { hs.append((Int((falta1 / ahoM).rounded(.up)), ui("hitoColchon"))) }
        if falta3 > 0 && ahoM > 0 { hs.append((Int((falta3 / ahoM).rounded(.up)), ui("hitoFondo3"))) }
        for x in ordenPlan { hs.append((plan!.fin[x.deuda.id]!, llenar(ui("hitoDeuda"), ["d": x.deuda.nombre]) + (x.deuda.minimo > 0 ? llenar(ui("hitoLibera"), ["v": Plata.texto(x.deuda.minimo)]) : ""))) }
        if let m = plan?.meses, vivas.count > 1 { hs.append((m, ui("hitoLibre"))) }
        for m in metas where m.estado != .lograda { if let k = m.llegaEn { hs.append((k, llenar(ui("hitoMeta"), ["m": m.meta.nombre]))) } }
        if cons < 0.2 { hs.append((Int(((0.2 - cons) * 100).rounded(.up)), ui("hito20"))) }
        let hitos = hs.sorted { $0.0 < $1.0 }.prefix(10).map { Hito(fecha: mes($0.0), txt: $0.1, cuando: cuando($0.0)) }
        func amort(_ a: Int) -> Double { vivas.reduce(0) { t, x in let cap = max(0, x.deuda.minimo - x.actual * tasaMes(x.deuda.tasa)); return t + min(x.actual, cap * 12 * Double(a)) } }
        func igual(_ a: Int) -> Double { r.neto + construyeM * 12 * Double(a) + amort(a) }
        func conPlan(_ a: Int) -> Double { var ex = 0.0; for m in 1...(12 * a) { ex += min(faltaConstr, ingM * 0.01 * Double(m)) }
            let lib = ordenPlan.reduce(0.0) { $0 + $1.deuda.minimo * Double(max(0, 12 * a - plan!.fin[$1.deuda.id]!)) }; return igual(a) + ex + lib }
        let escenarios = [1, 3, 5].map { a in Escenario(nombre: a == 1 ? ui("unAnio") : llenar(ui("nAnios"), ["n": "\(a)"]), igual: igual(a), plan: conPlan(a)) }
        let pasivoM = M(cat("ing:pasivo"))
        // Escalones hacia la libertad (igual que la web y Android): primero lo que se logra en meses (colchón, salir de deudas, un primer
        // ingreso pasivo) y luego los porcentajes de tu vida. El costo de vida no cuenta las cuotas de deuda (se acaban). Cada escalón dice
        // en cuánto se llega a tu ritmo y con el 20 %, suponiendo que lo invertido rinde un 4 % al año por encima de la inflación.
        let cuotasM = M(cat("gas:deudas")), vidaLib = max(0, vidaM - cuotasM) > 0 ? vidaM - cuotasM : vidaM
        let capHoy = pasivoM * 12 / 0.04, aPlan = max(construyeM, 0.2 * ingM)
        func mesesA(_ obj: Double, _ aporte: Double) -> Int? { if capHoy >= obj { return 0 }; if aporte <= 0 { return nil }
            var c = capHoy, k = 0; while c < obj && k < 600 { c = c * (1 + 0.04 / 12) + aporte; k += 1 }; return c >= obj ? k : nil }
        func cuandoE(_ k: Int?) -> String { guard let k else { return ui("eLejos") }
            return k == 0 ? ui("eYa") : k == 1 ? ui("eMes1") : k < 24 ? llenar(ui("eMeses"), ["n": "\(k)"]) : llenar(ui("eAnios"), ["n": "\(Int((Double(k) / 12).rounded()))"]) }
        func mil(_ v: Double) -> Double { max(10000, (v / 10000).rounded() * 10000) }
        func pasivo(_ t: String, _ mes: Double, _ extra: String = "") -> Escalon {
            let cap = mes * 12 / 0.04, ok = pasivoM >= mes
            return Escalon(t: t, mes: llenar(ui("escMes"), ["v": Plata.texto(mes)]) + extra, cap: llenar(ui("escCap"), ["v": Plata.texto(cap)]), ok: vidaLib > 0 && ok,
                           ritmo: ok ? "" : construyeM > 0 ? llenar(ui("eRitmo"), ["a": Plata.texto(construyeM), "t": cuandoE(mesesA(cap, construyeM))]) : ui("eSinInv"),
                           plan: ok || aPlan <= construyeM ? "" : llenar(ui("ePlan"), ["a": Plata.texto(aPlan), "t": cuandoE(mesesA(cap, aPlan))]))
        }
        // El catálogo de escalones (assets/diagnostico, el mismo de la web y Android): solo los que corresponden a tu puntaje de salud financiera
        func deudasE(_ t: String, _ xs: [Deudas.Hoy], _ no: String) -> Escalon {
            xs.isEmpty ? Escalon(t: t, mes: ui(no), cap: "", ok: true)
                : Escalon(t: t, mes: llenar(ui("eDeuMes"), ["v": Plata.texto(xs.reduce(0) { $0 + $1.deuda.minimo })]), cap: llenar(ui("eDeuDebes"), ["v": Plata.texto(xs.reduce(0) { $0 + $1.actual })]), ok: false,
                          ritmo: plan?.meses.map { llenar(ui("eDeuPlan"), ["t": cuandoE($0)]) } ?? ui("eDeuSinPlan"))
        }
        let catalogo = (textos["escalones"] as? [[String: Any]] ?? []).filter { activo($0) && !(($0["dim"] as? String) ?? "").isEmpty }
        func escalon(_ x: [String: Any]) -> Escalon? {
            let v = num(x, "valor"), t = x["titulo"] as? String ?? ""
            let sinD = Escalon(t: t, mes: ui("eTodNo"), cap: "", ok: true)
            var e: Escalon?
            switch x["tipo"] as? String ?? "" {
            case "gasto_max": let ok = gi <= v / 100
                e = Escalon(t: t, mes: llenar(ui("eGasMes"), ["p": P(gi)]), cap: llenar(ui("eMetaMenos"), ["m": N1(v)]) + (ok ? "" : " · " + llenar(ui("eBaja"), ["v": Plata.texto((gi - v / 100) * ingM)])), ok: ok)
            case "flujo_min": let ok = fl >= v / 100
                e = Escalon(t: t, mes: llenar(ui("eFluMes"), ["p": P(max(0, fl))]), cap: llenar(ui("eMetaMas"), ["m": N1(v)]) + (ok ? "" : " · " + llenar(ui("eFalta"), ["v": Plata.texto((v / 100 - fl) * ingM)])), ok: ok)
            case "mochilas": e = Escalon(t: t, mes: llenar(ui("eMochMes"), ["a": P(verde), "b": P(amarilla), "c": P(roja)]), cap: ui("eMochCap"), ok: penal <= 0.05)
            case "ahorro_o_fondo": e = Escalon(t: t, mes: llenar(ui("eAoFMes"), ["p": P(cons), "n": N1(fo)]), cap: ui("eAoFCap"), ok: cons > 0.005 || fo >= 1)
            case "cuotas_max": e = vivas.isEmpty ? sinD : Escalon(t: t, mes: llenar(ui("eCuoMes"), ["p": P(dti)]), cap: llenar(ui("eMetaMenos"), ["m": N1(v)]), ok: dti <= v / 100)
            case "endeuda_max": e = vivas.isEmpty ? sinD : Escalon(t: t, mes: (endeuda?.isFinite ?? false) ? llenar(ui("eEndMes"), ["p": P(en)]) : ui("eEndMas"), cap: llenar(ui("eMetaMenos"), ["m": N1(v)]), ok: en <= v / 100)
            case "neto_pos": e = Escalon(t: t, mes: llenar(ui("eNetoMes"), ["v": Plata.texto(r.neto)]), cap: ui("eNetoCap"), ok: r.neto > 0)
            case "patrimonio_anios": let ni = netoIng ?? 0, ok = ni >= v, falta = v * ingM * 12 - r.neto, sube = construyeM + amort(1) / 12
                e = Escalon(t: t, mes: llenar(ui("ePatMes"), ["n": N1(ni)]), cap: llenar(ui("ePatCap"), ["n": N1(v), "v": Plata.texto(v * ingM * 12)]), ok: ok,
                            ritmo: ok ? "" : sube > 0 ? llenar(ui("ePatRitmo"), ["t": cuandoE(Int((falta / sube).rounded(.up)))]) : ui("ePatQuieto"))
            case "pasivo_o_metas": e = Escalon(t: t, mes: llenar(ui("ePasMetMes"), ["p": P(pasivos), "a": "\(metasBien)", "b": "\(metas.count)"]), cap: ui("ePasMetCap"), ok: pasivos > 0 || (!metas.isEmpty && metasBien * 2 >= metas.count))
            case "pasivos_pct": if v > 0 && ingM > 0 { e = pasivo(t, ingM * v / 100) }
            case "sin_deficit": e = Escalon(t: t, mes: deficitM > 0 ? llenar(ui("eDefMes"), ["v": Plata.texto(deficitM)]) : ui("eDefOk"), cap: "", ok: deficitM <= 0, ritmo: deficitM > 0 ? ui("eDefRitmo") : "")
            case "fondo":
                if fijosM > 0 && v > 0 { let obj = v * fijosM, falta = max(0, obj - emergencia)
                    e = Escalon(t: t, mes: v == 1 ? llenar(ui("eFonMes1"), ["v": Plata.texto(obj)]) : llenar(ui("eFonMes"), ["n": N1(v), "v": Plata.texto(obj)]),
                                cap: emergencia > 0 ? llenar(ui("eColHoy"), ["v": Plata.texto(emergencia)]) : ui("eColNada"), ok: falta <= 0,
                                ritmo: falta <= 0 ? "" : ahoM > 0 ? llenar(ui("eColRitmo"), ["a": Plata.texto(ahoM), "t": cuandoE(Int((falta / ahoM).rounded(.up)))]) : ui("eSinAhorro")) }
            case "ahorro": e = Escalon(t: t, mes: llenar(ui("eAhoMes"), ["v": Plata.texto(ingM * v / 100)]), cap: llenar(ui("eAhoHoy"), ["p": P(cons), "v": Plata.texto(construyeM)]), ok: cons * 100 >= v - 0.01,
                                       ritmo: cons * 100 >= v ? "" : llenar(ui("eAhoRitmo"), ["t": cuandoE(Int((v - cons * 100).rounded(.up)))]))
            case "deudas_consumo": e = deudasE(t, malas, "eDeuNo")
            case "deudas_todas": e = deudasE(t, vivas, "eTodNo")
            case "pasivo_vida": if vidaLib > 0 && v > 0 { e = pasivo(t, v < 5 ? mil(vidaLib * v / 100) : vidaLib * v / 100) }
            case "pasivo_monto": if v > 0 { e = pasivo(t, v) }
            default: break
            }
            if let n = x["nota"] as? String, !n.trimmingCharacters(in: .whitespaces).isEmpty { e?.nota = n }
            return e
        }
        func nivelDe(_ x: [String: Any]) -> Int { Int(num(x, "nivel")) }
        let escGrupos = dims.sorted { $0.idx != $1.idx ? $0.idx > $1.idx : $0.p < $1.p }.map { d in
            GrupoEsc(t: d.t, idx: d.idx, p: d.p, pasos: d.idx == 0 ? [] : stride(from: d.idx - 1, through: 0, by: -1).map { n in
                (n, catalogo.filter { ($0["dim"] as? String) == d.k && nivelDe($0) == n }.compactMap(escalon)) }.filter { !$0.1.isEmpty }, k: d.k)
        }
        let cumbre = catalogo.filter { ($0["dim"] as? String) == "libertad" }.compactMap(escalon)
        let escalones = cumbre
        let rubAyuda = llenar(ui("ayudaRubEsc"), ["isf": "\(isf)", "nivel": nivelG < niveles.count ? niveles[nivelG] : ""])
        let cumbreAyuda = llenar(ui("cumbreAyuda"), ["v": Plata.texto(pasivoM), "p": P(vidaLib > 0 ? min(1, pasivoM / vidaLib) : 0)])
        let escAyuda = llenar(ui("ayudaEscalones2"), ["v": Plata.texto(pasivoM), "p": P(vidaLib > 0 ? min(1, pasivoM / vidaLib) : 0), "c": Plata.texto(vidaLib)]) + "\n\n"
            + llenar(ui("ayudaPuntaje"), ["isf": "\(isf)", "nivel": nivelG < niveles.count ? niveles[nivelG] : ""])
        let pct = Double(det.diasConAlgo) / Double(max(1, det.diasPeriodo))
        let conf = det.porMes.count >= 6 && pct >= 0.3 ? "confAlta" : det.porMes.count >= 3 ? "confMedia" : "confBaja"
        let confianza = llenar(ui("conf"), ["n": ui(conf)]) + " " + llenar(ui("confTxt"), ["m": "\(det.porMes.count)", "d": "\(det.diasConAlgo)", "p": P(pct)]) + " " + ui(conf == "confAlta" ? "confBien" : "confMas")
        let glosario = (textos["glosario"] as? [[String]] ?? []).map { ($0.first ?? "", $0.last ?? "") }
        let fortalezas = r.indicadores.filter { $0.estado == .ok && !["rotneg", "pesoneg"].contains($0.clave) }.map(\.clave)
        return Resultado(isf: isf, nivel: nivelG, resumen: resumen, dims: dims, etapas: etapas, porDim: porDim, fortalezas: fortalezas, alertas: alertas, mochilas: mochilas, cats: Array(cats),
                         tendencia: tendencia, estabilidad: est.joined(separator: " "), estres: estres, deudas: infoDeudas, metas: filasMeta, metasNota: metasNota, plan: planAccion,
                         hitos: Array(hitos), netoHoy: r.neto, escenarios: escenarios, escalonesAyuda: escAyuda, escalones: escalones, compromisos: Array(compromisos), revision: revision,
                         confianza: confianza, glosario: glosario, metodo: ui("metodo"), escGrupos: escGrupos, cumbre: cumbre, rubAyuda: rubAyuda, cumbreAyuda: cumbreAyuda)
    }
}
