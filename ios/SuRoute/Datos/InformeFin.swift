import SwiftUI
import WebKit

/// Análisis financiero en PDF (igual que la web y Android): se elige el periodo (últimos 12 meses o un año) y las
/// secciones; se arma como página HTML con el mismo estilo (informe/estilo.css) y se convierte en PDF paginado A4.
/// Los textos están en informe/<idioma>.json (los mismos archivos de Android).
@MainActor
enum InformeFin {
    /// Las partes del informe y sus capítulos, en el orden en que se leen (igual que la web y Android).
    static let partes = [["resumen", "balance", "meses", "grafica", "recortes", "dias", "montana"], ["salud", "indicadores", "diagnostico"], ["patrimonio", "deudas", "fijos", "negocio"], ["habitos", "plan", "metas", "hitos"]]
    /// El resumen ejecutivo va antes de las partes; el plan sale del análisis (se elige con «diagnostico»).
    static let secciones = partes.flatMap { $0 }.filter { $0 != "plan" && $0 != "indicadores" }   // el resumen ejecutivo es un PDF aparte
    private static let claveSecs = "informe_fin_secs", claveVistas = "informe_fin_vistas"
    static var elegidas: Set<String> {
        get { let v = (UserDefaults.standard.string(forKey: claveSecs) ?? "").split(separator: ",").map(String.init).filter { secciones.contains($0) }
            if v.isEmpty { return Set(secciones) }
            // Una sección nueva (que la persona aún no ha visto en la lista) llega marcada, igual que la web
            let vistas = UserDefaults.standard.string(forKey: claveVistas).map { Set($0.split(separator: ",").map(String.init)) } ?? Set(secciones)
            return Set(v).union(secciones.filter { !vistas.contains($0) }) }
        set { UserDefaults.standard.set(newValue.sorted().joined(separator: ","), forKey: claveSecs); UserDefaults.standard.set(secciones.joined(separator: ","), forKey: claveVistas) }
    }

    // MARK: Textos
    static let textos: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "informe"), let d = try? Data(contentsOf: u),
               let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] { return o }
        }
        return [:]
    }()
    static func t(_ k: String, _ v: [String: Any] = [:]) -> String {
        var s = textos[k] as? String ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
    /// Textos del resumen ejecutivo, el dinero a la mano, la fórmula del ISF y las recomendaciones con cifras.
    static func ej(_ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (textos["ej"] as? [String: Any])?[k] as? String ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
    /// La frase del nivel con su razón real (igual que la web y Android): nunca dice «sale más de lo que entra» si el flujo es positivo.
    static func nivelDesc(_ r: SaludFin.Resultado) -> String? {
        guard let isf = r.isf else { return nil }
        let v = Dictionary(uniqueKeysWithValues: r.indicadores.map { ($0.clave, $0.valor) }), flujo = v["flujo"] ?? 0
        func razon() -> String {
            if flujo < 0 { return L("cu_nv_def") }
            if (v["dti"] ?? 0) > 0.4 || ((v["endeuda"].flatMap { $0.isFinite ? $0 : nil }) ?? 0) > 0.5 { return L("cu_nv_deuda") }
            return (v["fondo"] ?? 0) < 1 ? L("cu_nv_sinfondo") : L("cu_nv_margen")
        }
        if isf >= 80 { return L("cu_nivel_excelente_d") }
        if isf >= 60 { return L("cu_nivel_buena_d") }
        if isf >= 40 { return flujo < 0 ? razon() + " " + L("cu_nv_imprevisto") : LB("cu_nivel_moderada_d") }
        return razon() + " " + L("cu_nv_empieza")
    }
    /// Qué hacer con un indicador por mejorar, con las cifras de la persona y según su estado (no un consejo general).
    static func recomienda(_ x: SaludFin.Indicador, _ r: SaludFin.Resultado, _ nomCat: (String, String) -> String) -> String {
        guard let d = r.det else { return esc(L("cu_ind_\(x.clave)_d")) }
        let n = max(1, d.meses), ing = r.ing / n
        func pl(_ v: Double) -> String { Plata.texto(v.rounded()) }
        func pc(_ v: Double) -> String { "\(Int((v * 100).rounded())) %" }
        let v = Dictionary(uniqueKeysWithValues: r.indicadores.map { ($0.clave, $0.valor) })
        let gas = d.cats.filter { $0.key.hasPrefix("gas:") }
        let amar = gas.filter { Mochilas.de(String($0.key.dropFirst(4))) != "verde" }.max { $0.value < $1.value }
        let verde = gas.filter { Mochilas.de(String($0.key.dropFirst(4))) == "verde" }.max { $0.value < $1.value }
        let a = amar.map { ej("amarTop", ["c": esc(nomCat("gas", String($0.key.dropFirst(4)))), "v": pl($0.value / n)]) } ?? ej("amarNada")
        let flujo = v["flujo"] ?? 0, libre = ing * flujo, construye = (d.aho + d.inv) / n
        switch x.clave {
        case "flujo": return flujo < 0 ? ej("flujoNeg", ["v": pl(-libre), "a": a]) : ej("flujoPos", ["v": pl(libre), "f": pl(max(0, 0.2 * ing - libre)), "a": a])
        case "liquidez": let l = v["liquidez"] ?? 0
            return l < 1 ? ej("liqNeg", ["x": String(format: "%.2f", locale: .current, l), "v": pl(-libre), "a": a]) : ej("liqPos", ["x": String(format: "%.2f", locale: .current, l), "v": pl(max(0, ing - ing / 1.2 - libre)), "a": a])
        case "ahorro": return ej("ahorro", ["v": pl(d.aho / n), "d": pl(ing * 0.1)])
        case "construye": return ej("construye", ["v": pl(construye), "m": pl(ing * 0.2), "p": pl(ing * 0.01)])
        case "dti": return ej("dti", ["p": pc(v["dti"] ?? 0), "v": pl(d.deudaMes)])
        case "gasto": return ej("gasto", ["v": pl(d.gas / n), "p": pc(v["gasto"] ?? 0), "f": verde.map { ej("gastoFijo", ["c": esc(nomCat("gas", String($0.key.dropFirst(4)))), "v": pl($0.value / n)]) } ?? "", "a": a])
        case "fondo": let fx = d.fijos / n, f3 = max(0, 3 * fx - r.fondoReal)
            return ej("fondoR", ["v": pl(r.fondoReal), "m": pl(3 * fx), "f": pl(f3)]) + (r.libreCaja > 0
                ? ej("fondoCaja", ["v": pl(r.libreCaja), "p": "\(min(100, Int(((r.libreCaja + r.fondoReal) / max(1, 3 * fx) * 100).rounded()))) %"]) : ej("fondoMes", ["v": pl(f3 / 12)]))
        case "endeuda": return ej("endeuda", ["p": v["endeuda"].flatMap { $0.isFinite ? pc($0) : nil } ?? "100 %+", "v": pl(r.pasivos)])
        case "pasivos": return ej("pasivos", ["v": pl(ing * 0.05)])
        case "libertad": return ej("libertad", ["p": pc(v["libertad"] ?? 0)])
        case "buenas": return ej("buenas")
        case "netoing": return ej("netoing", ["n": String(format: "%.1f", locale: .current, v["netoing"] ?? 0), "v": pl(construye)])
        case "liqcorr": return ej("liqcorr", ["n": String(format: "%.2f", locale: .current, v["liqcorr"] ?? 0)])
        default: return esc(L("cu_ind_\(x.clave)_d"))
        }
    }
    static func sec(_ k: String) -> (String, String) {
        let a = (textos["secs"] as? [String: Any])?[k] as? [String] ?? []
        return (a.first ?? k, a.count > 1 ? a[1] : "")
    }

    // MARK: Formatos
    private static func esc(_ s: String) -> String {
        s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;").replacingOccurrences(of: "\"", with: "&quot;")
    }
    private static func pct(_ v: Double) -> String { "\(Int((v * 100).rounded())) %" }
    private static func n1(_ v: Double) -> String { String(format: "%.1f", locale: .current, v) }
    private static func f1(_ v: Double) -> String { String(format: "%.1f", locale: Locale(identifier: "en_US_POSIX"), v) }
    private static func fecha(_ d: Date, _ plantilla: String) -> String { let f = DateFormatter(); f.locale = .current; f.setLocalizedDateFormatFromTemplate(plantilla); return f.string(from: d) }
    private static func mayus(_ s: String) -> String { s.prefix(1).uppercased() + s.dropFirst() }
    private static func ymDate(_ ym: String) -> Date? { let p = ym.split(separator: "-").compactMap { Int($0) }; return p.count >= 2 ? Fecha.cal.date(from: DateComponents(year: p[0], month: p[1], day: 1)) : nil }
    private static func nomMes(_ ym: String) -> String { ymDate(ym).map { mayus(fecha($0, "MMMM yyyy")) } ?? ym }
    private static func mesCorto(_ ym: String) -> String { ymDate(ym).map { mayus(fecha($0, "MMM").replacingOccurrences(of: ".", with: "")) } ?? ym }
    private static func mesesDespues(_ k: Int) -> String { fecha(Fecha.cal.date(byAdding: .month, value: k, to: Date()) ?? Date(), "MMMM yyyy") }
    private static func corto(_ v: Double) -> String {
        let a = abs(v); func nf(_ x: Double, _ d: Int) -> String { let f = NumberFormatter(); f.maximumFractionDigits = d; f.numberStyle = .decimal; return f.string(from: x as NSNumber) ?? "\(x)" }
        return (v < 0 ? "−" : "") + (a >= 1e6 ? nf(a / 1e6, 1) + " M" : a >= 1e3 ? nf(a / 1e3, 0) + " k" : nf(a, 0))
    }
    private static func meta(_ k: String) -> String {
        switch k {
        case "flujo", "construye", "pasivos": return "20 %"; case "ahorro": return "10 %"; case "dti", "endeuda": return "30 %"; case "gasto": return "70 %"; case "buenas": return "50 %"; case "rendact": return "4 %"
        case "liquidez": return n1(1.2); case "libertad", "liqcorr": return "1"; case "fondo": return "3–6 " + L("ios_meses"); case "netoing": return L("cu_meta_anio"); default: return ""
        }
    }
    static func calc(_ k: String, _ r: SaludFin.Resultado) -> String? {
        guard let d = r.det else { return nil }
        func m(_ v: Double) -> String { Plata.texto(v / max(1, d.meses)) }
        let fondo = r.indicadores.first { $0.clave == "fondo" }?.valor
        switch k {
        case "flujo": return "(\(m(r.ing)) − \(m(r.egresos))) ÷ \(m(r.ing))"
        case "liquidez": return "\(m(r.ing)) ÷ \(m(r.egresos))"
        case "ahorro": return "\(m(d.aho)) ÷ \(m(r.ing))"
        case "construye": return "(\(m(d.aho)) + \(m(d.inv))) ÷ \(m(r.ing))"
        case "gasto": return "\(m(d.gas)) ÷ \(m(r.ing))"
        case "dti": return "\(Plata.texto(d.deudaMes)) ÷ \(m(r.ing))"
        case "fondo": return fondo.map { "\(Plata.texto($0 * d.fijos / max(1, d.meses))) ÷ \(m(d.fijos))" }
        case "endeuda": return r.activos > 0 ? "\(Plata.texto(r.pasivos)) ÷ \(Plata.texto(r.activos))" : nil
        case "pasivos": return "\(m(d.pasivoIng)) ÷ \(m(r.ing))"
        case "libertad": return "\(m(d.pasivoIng)) ÷ \(m(d.gas))"
        case "netoing": return "(\(Plata.texto(r.activos)) − \(Plata.texto(r.pasivos))) ÷ (\(m(r.ing)) × 12)"
        default: return nil
        }
    }

    // MARK: HTML
    /// La versión esencial (unas 8 páginas): lo que se lee y se usa, sin repetir lo mismo en varias secciones (igual que la web y Android).
    static let secEsencial: Set<String> = ["resumen", "meses", "recortes", "indicadores", "patrimonio", "deudas", "plan"]
    /// La versión elegida la última vez: la esencial por defecto.
    static var esencialElegida: Bool {
        get { UserDefaults.standard.string(forKey: "informe_fin_ver") != "completo" }
        set { UserDefaults.standard.set(newValue ? "esencial" : "completo", forKey: "informe_fin_ver") }
    }
    static func html(anio: Int?, secs: Set<String>, meses elegidos: [String]? = nil, resumen: Bool = false, esencial: Bool = false) -> String {
        let sel = elegidos.flatMap { $0.isEmpty ? nil : Array(Set($0)).sorted() }   // los meses que la persona eligió
        func si(_ k: String) -> Bool { esencial ? secEsencial.contains(k) : secs.contains(k) }
        let r = SaludFin.de(Almacen.shared, anio: anio, meses: sel.map(Set.init)), det = r.det
        let todos = Libro.todos(), lista = Deudas.hoy(todos), vivas = lista.filter { $0.actual > 0 }
        let plan = Deudas.planFin(lista, metodo: Deudas.metodo, extra: Deudas.extra)
        let hoy = Fecha.iso(), ymHoy = String(hoy.prefix(7))
        let conMovs = Movs.dias("").filter { $0 <= hoy }
        let meses: [String] = sel ?? anio.map { a in (1...12).map { String(format: "%d-%02d", a, $0) }.filter { $0 <= ymHoy } } ?? Array(Array(Set(conMovs.map { String($0.prefix(7)) })).sorted().suffix(12))
        let periodo = sel.map { s in s.count == 1 ? nomMes(s[0]) : s.count <= 3 ? s.map(nomMes).joined(separator: " · ") : "\(nomMes(s.first!)) – \(nomMes(s.last!)) · " + t("mesesN", ["n": s.count]) } ?? anio.map { t("anio", ["a": $0]) } ?? (meses.isEmpty ? t("sinMovs") : "\(nomMes(meses.first!)) – \(nomMes(meses.last!)) · " + (meses.count == 1 ? t("mes1") : t("mesesN", ["n": meses.count])))
        let est: [SaludFin.Estado: (String, String, String)] = [.ok: (L("cu_est_ok"), "#1E7B4A", "#E3F2E9"), .medio: (L("cu_est_medio"), "#8A5A00", "#FBEFD8"), .bajo: (L("cu_est_bajo"), "#B3261E", "#FBE4E2"), .na: ("—", "#5A666B", "#EEF1F2")]
        func pill(_ e: SaludFin.Estado, _ txt: String? = nil) -> String { let x = est[e]!; return "<span class=\"pill\" style=\"color:\(x.1);background:\(x.2)\">\(esc(txt ?? x.0))</span>" }
        let nivelColor = r.isf.map { $0 >= 80 ? "#1E7B4A" : $0 >= 60 ? "#2E7D52" : $0 >= 40 ? "#B7791F" : "#B3261E" } ?? "#5A666B"
        let nivel = r.isf.map { $0 >= 80 ? "cu_nivel_excelente" : $0 >= 60 ? "cu_nivel_buena" : $0 >= 40 ? "cu_nivel_moderada" : "cu_nivel_riesgo" }
        func nomInd(_ k: String) -> String { L("cu_ind_" + k) }
        let buenos = r.indicadores.filter { $0.estado == .ok }
        let malos = r.indicadores.filter { $0.estado == .bajo || $0.estado == .medio }.sorted { ($0.estado == .bajo ? 0 : 1) < ($1.estado == .bajo ? 0 : 1) }
        func nomCat(_ t: String, _ c: String) -> String {
            if c.hasPrefix("u_"), let tm = TipoMov(rawValue: t), let p = Propias.de(tm).first(where: { $0.c == c }) { return p.n }
            return DiagnosticoFin.nombreCat(t, c)
        }
        func h2(_ s: String) -> String { "<h2><span>§N§</span>\(esc(s))</h2>" }   // se numera al final, en el orden de las partes
        func tabla(_ cab: [String], _ filas: [String], _ cls: String = "") -> String {
            "<table class=\"\(cls)\"><thead><tr>" + cab.enumerated().map { "<th\($0.offset > 0 ? " class=\"n\"" : "")>\(esc($0.element))</th>" }.joined() + "</tr></thead><tbody>" + filas.joined() + "</tbody></table>"
        }
        func tr(_ c: [String], _ cls: String = "") -> String { "<tr class=\"\(cls)\">" + c.enumerated().map { $0.offset > 0 ? "<td class=\"n\">\($0.element)</td>" : "<th>\($0.element)</th>" }.joined() + "</tr>" }
        func neg(_ v: Double) -> String { "<span class=\"\(v < 0 ? "neg" : "")\">\(Plata.texto(v))</span>" }

        var s = ""
        let css = Bundle.main.url(forResource: "estilo", withExtension: "css", subdirectory: "informe").flatMap { try? String(contentsOf: $0, encoding: .utf8) } ?? ""
        let idioma = Locale.current.language.languageCode?.identifier ?? "es"
        s += "<!doctype html><html lang=\"\(idioma)\"\(idioma == "ar" ? " dir=\"rtl\"" : "")><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><style>\(css)</style></head><body><div class=\"doc\">"
        s += "<div class=\"cuerpo\">"
        // Cada capítulo se arma aparte y luego va en su parte
        let doc = s; s = ""; var trozos: [String: String] = [:]; var clave = ""
        func siguiente(_ k: String) { if !clave.isEmpty { trozos[clave] = s }; s = ""; clave = k }

        siguiente("resumen")
        if si("resumen") {
            let Lg = 2 * Double.pi * 52
            s += "<div class=\"resumen\"><svg viewBox=\"0 0 120 120\" class=\"anillo\"><circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"#EEF1F2\" stroke-width=\"12\"/>"
            s += "<circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"\(nivelColor)\" stroke-width=\"12\" stroke-linecap=\"round\" stroke-dasharray=\"\(f1(Lg * Double(r.isf ?? 0) / 100)) \(f1(Lg))\" transform=\"rotate(-90 60 60)\"/>"
            s += "<text x=\"60\" y=\"62\" text-anchor=\"middle\" class=\"anillo-n\">\(r.isf.map(String.init) ?? "—")</text><text x=\"60\" y=\"82\" text-anchor=\"middle\" class=\"anillo-t\">ISF %</text></svg><div>"
            if let nivel { s += "<span class=\"nivel\" style=\"background:\(nivelColor)\">\(esc(LB(nivel)))</span><p style=\"margin:8px 0 0\">\(esc(nivelDesc(r) ?? LB(nivel + "_d")))</p>" } else { s += "<p class=\"sub\">\(esc(t("anota")))</p>" }
            s += "<div class=\"kpis\"><div class=\"kpi\"><span>\(esc(t("ingresos")))</span><b>\(Plata.texto(r.ing))</b></div><div class=\"kpi\"><span>\(esc(t("egresos")))</span><b>\(Plata.texto(r.egresos))</b></div>"
            s += "<div class=\"kpi\"><span>\(esc(t("flujo")))</span><b>\(neg(r.ing - r.egresos))</b></div><div class=\"kpi\"><span>\(esc(t("neto")))</span><b>\(neg(r.neto))</b></div></div></div></div>"
            var claves: [String] = []
            if !buenos.isEmpty { claves.append("<b>\(esc(t("fortaleza")))</b> " + buenos.prefix(2).map { "\(esc(nomInd($0.clave).lowercased())) (\(esc(SaludFin.valor($0))))" }.joined(separator: t("y")) + ".") }
            if let m = malos.first { claves.append("<b>\(esc(t("prioridad")))</b> \(esc(nomInd(m.clave).lowercased())) (\(esc(SaludFin.valor(m))), \(esc(t("metaDe", ["m": meta(m.clave)]))).") }
            else { claves.append("<b>\(esc(t("todoMeta")))</b> \(esc(t("todoMetaTxt")))") }
            claves.append("<b>\(esc(t("deudasLbl")))</b> " + esc(vivas.isEmpty ? t("deudasSin") : plan.meses.map { t("deudasLibre", ["v": Plata.texto(r.pasivos), "f": mesesDespues($0)]) } ?? t("deudasNoBaja")))
            s += "<div class=\"claves\">" + claves.map { "<p>\($0)</p>" }.joined() + "</div>"
            if !esencial { s += TvtInforme.fin(Almacen.shared) }
        }

        siguiente("balance")
        if si("balance"), let d = det {
            let m = max(1, d.meses), nm = Int(d.meses)
            s += h2(anio.map { t("balanceDe", ["a": $0]) } ?? t("balance"))
            let filas: [(String, Double, Bool)] = [(L("cu_c_ing_act"), r.ing - d.pasivoIng, false), (L("cu_c_ing_pas"), d.pasivoIng, false), (L("cu_c_ing_tot"), r.ing, true),
                (L("cu_c_fijos"), d.fijos, false), (L("cu_c_variables"), d.gas - d.fijos, false), (L("cu_aho"), d.aho, false), (L("cu_inv"), d.inv, false),
                (L("cu_c_egresos"), r.egresos, true), (L("cu_c_flujo"), r.ing - r.egresos, true)]
            s += tabla([t("concepto"), t("promMes"), t("totalN", ["n": nm == 1 ? t("mes1") : t("mesesN", ["n": nm])])],
                       filas.map { tr([esc($0.0), Plata.texto(($0.1 / m).rounded()), Plata.texto($0.1)], $0.2 ? "total" : "") } + [tr([esc(t("cuotasMes")), Plata.texto(d.deudaMes.rounded()), ""])])
            let gastos = d.cats.filter { $0.key.hasPrefix("gas:") }.sorted { $0.value > $1.value }, totGas = max(1, gastos.reduce(0) { $0 + $1.value })
            if !gastos.isEmpty {
                s += h2(t("enQue"))
                s += tabla([t("categoria"), t("total"), t("pctGasto"), ""], gastos.prefix(12).map { kv in let c = String(kv.key.dropFirst(4)), p = kv.value / totGas * 100
                    return tr([esc(nomCat("gas", c)), Plata.texto(kv.value), "\(Int(p.rounded())) %", "<div class=\"barra\"><i style=\"width:\(f1(max(2, p)))%\"></i></div>"]) })
            }
        }

        struct MM { let ym: String; let ing, gas, aho, inv, gen, disp, saldo: Double; var egr: Double { gas + aho + inv + gen } }
        var saldo = 0.0
        if let p = meses.first { for f in conMovs where f < p + "-01" { for m in Movs.del(f) { saldo += m.t == "ing" ? m.m : -m.m } } }
        let mm: [MM] = meses.map { ym in let x = Movs.totales(ym + "-"); saldo += x.disp; return MM(ym: ym, ing: x.ing, gas: x.gas, aho: x.aho, inv: x.inv, gen: x.gen, disp: x.disp, saldo: saldo) }
        let unMes = (sel?.count ?? 0) == 1 && si("dias")   // en un solo mes, el día a día reemplaza «Mes a mes» y su gráfica
        siguiente("meses")
        if si("meses"), !mm.isEmpty, !unMes {
            s += h2(t("mesAMes"))
            func sum(_ f: (MM) -> Double) -> String { Plata.texto(mm.reduce(0) { $0 + f($1) }) }
            s += tabla([t("cMes"), t("ingresos"), t("cGastos"), t("cAhorro"), t("cInversion"), t("cDar"), t("cLibre"), t("cSaldo")],
                       mm.map { tr([esc(nomMes($0.ym)), Plata.texto($0.ing), Plata.texto($0.gas), Plata.texto($0.aho), Plata.texto($0.inv), Plata.texto($0.gen), neg($0.disp), neg($0.saldo)]) } +
                       [tr([esc(t("total")), sum(\.ing), sum(\.gas), sum(\.aho), sum(\.inv), sum(\.gen), sum(\.disp), ""], "total")], "meses")
        }
        siguiente("grafica")
        if si("grafica"), !mm.isEmpty, !unMes {
            s += h2(t("grafica"))
            let tope = max(1, mm.map { max($0.ing, $0.egr) }.max() ?? 1), W = 680.0, H = 150.0, T = 30.0
            let bw = min(20, (W - 60) / Double(mm.count) / 2.6)
            func colX(_ i: Int) -> Double { 40 + (Double(i) + 0.5) * (W - 60) / Double(mm.count) }
            let sLo = min(0, mm.map(\.saldo).min() ?? 0), sHi = max(1, mm.map(\.saldo).max() ?? 1), SH = 70.0
            func sy(_ v: Double) -> Double { T + H + 40 + (sHi - v) / (sHi - sLo == 0 ? 1 : sHi - sLo) * SH }
            var g = "<svg viewBox=\"0 0 \(f1(W)) \(f1(T + H + 40 + SH + 26))\" class=\"graf\">"
            for k in [0.0, 0.5, 1.0] { g += "<line x1=\"40\" x2=\"\(f1(W - 20))\" y1=\"\(f1(T + (1 - k) * H))\" y2=\"\(f1(T + (1 - k) * H))\" stroke=\"#EEF1F2\"/><text x=\"34\" y=\"\(f1(T + (1 - k) * H + 4))\" text-anchor=\"end\" class=\"eje\">\(corto(tope * k))</text>" }
            for (i, x) in mm.enumerated() {
                let cx = colX(i), h1 = x.ing / tope * H, h2v = x.egr / tope * H
                g += "<rect x=\"\(f1(cx - bw - 1))\" y=\"\(f1(T + H - h1))\" width=\"\(f1(bw))\" height=\"\(f1(h1))\" rx=\"3\" fill=\"#3E5868\"/><rect x=\"\(f1(cx + 1))\" y=\"\(f1(T + H - h2v))\" width=\"\(f1(bw))\" height=\"\(f1(h2v))\" rx=\"3\" fill=\"#C9AE84\"/>"
                if mm.count <= 12 && (x.ing != 0 || x.egr != 0) { g += "<text x=\"\(f1(cx))\" y=\"\(f1(T + H - max(h1, h2v) - 16))\" text-anchor=\"middle\" class=\"val\">\(corto(x.ing))</text><text x=\"\(f1(cx))\" y=\"\(f1(T + H - max(h1, h2v) - 5))\" text-anchor=\"middle\" class=\"val sal\">\(corto(x.egr))</text>" }
                g += "<text x=\"\(f1(cx))\" y=\"\(f1(T + H + 16))\" text-anchor=\"middle\" class=\"eje\">\(esc(mesCorto(x.ym)))</text>"
            }
            g += "<text x=\"40\" y=\"\(f1(T + H + 34))\" class=\"eje\" style=\"font-weight:600\">\(esc(t("saldoAcum")))</text>"
            if sLo < 0 { g += "<line x1=\"40\" x2=\"\(f1(W - 20))\" y1=\"\(f1(sy(0)))\" y2=\"\(f1(sy(0)))\" stroke=\"#DCE2E4\" stroke-dasharray=\"3 3\"/>" }
            g += "<polyline fill=\"none\" stroke=\"#6B2A1A\" stroke-width=\"2.2\" stroke-linejoin=\"round\" points=\"" + mm.indices.map { "\(f1(colX($0))),\(f1(sy(mm[$0].saldo)))" }.joined(separator: " ") + "\"/>"
            for (i, x) in mm.enumerated() {
                g += "<circle cx=\"\(f1(colX(i)))\" cy=\"\(f1(sy(x.saldo)))\" r=\"3\" fill=\"#6B2A1A\"/>"
                if mm.count <= 12 { g += "<text x=\"\(f1(colX(i)))\" y=\"\(f1(sy(x.saldo) - 7))\" text-anchor=\"middle\" class=\"val\">\(corto(x.saldo))</text>" }
            }
            g += "</svg><div class=\"leyenda\"><span><i style=\"background:#3E5868\"></i>\(esc(t("legEntro")))</span><span><i style=\"background:#C9AE84\"></i>\(esc(t("legSalio")))</span><span><i style=\"background:#6B2A1A\"></i>\(esc(t("saldoAcum")))</span></div>"
            s += g
        }

        // ¿Dónde recortar? (igual que recortesInforme en la web y en Android)
        siguiente("recortes")
        if si("recortes") { let x = recortesHtml(meses, nomCat); if !x.isEmpty { s += h2(rc("titulo")) + x } }

        // Día a día (al elegir meses): el presupuesto, cada día con sus sumas y cada movimiento (igual que la web)
        siguiente("dias")
        if si("dias"), let sel, sel.count <= 3 {
            for ym in sel {
                let nom = nomMes(ym), ds = conMovs.filter { $0.hasPrefix(ym) }
                s += h2(t("diaDe", ["m": nom]))
                if ds.isEmpty { s += "<p class=\"vacio\">\(esc(t("sinMovsDe", ["m": nom])))</p>"; continue }
                let tm = Movs.totales(ym + "-"), pres = abs(Plata.leer(Almacen.shared.respuesta("fin#\(ym)#presupuesto")))
                if pres > 0 { s += "<p>\(esc(t("presTxt", ["p": Plata.texto(pres), "g": Plata.texto(tm.gas), "pc": Int((tm.gas / pres * 100).rounded())])))</p>" }
                var filas: [String] = []
                for f in ds { var x = Movs.Totales(); for m in Movs.del(f) { switch m.t { case "ing": x.ing += m.m; case "gas": x.gas += m.m; case "aho": x.aho += m.m; case "inv": x.inv += m.m; case "gen": x.gen += m.m; default: break } }
                    filas.append(tr(["\(Int(f.suffix(2)) ?? 0) · \(Fecha.de(f).map { fecha($0, "EEE") } ?? "")", Plata.texto(x.ing), Plata.texto(x.gas), Plata.texto(x.aho), Plata.texto(x.inv), Plata.texto(x.gen), neg(x.disp)])) }
                filas.append(tr([esc(t("total")), Plata.texto(tm.ing), Plata.texto(tm.gas), Plata.texto(tm.aho), Plata.texto(tm.inv), Plata.texto(tm.gen), Plata.texto(tm.disp)], "total"))
                s += tabla([t("cDia"), t("ingresos"), t("cGastos"), t("cAhorro"), t("cInversion"), t("cDar"), t("cDisp")], filas, "meses")
                s += "<h3 class=\"sub-h\">\(esc(t("cadaMov")))</h3><table class=\"movs-dia\"><thead><tr><th>\(esc(t("cDia")))</th><th>\(esc(t("cTipo")))</th><th>\(esc(t("cBolsillo")))</th><th>\(esc(t("concepto")))</th><th class=\"n\">\(esc(t("cMonto")))</th></tr></thead><tbody>"
                for f in ds { for m in Movs.del(f) { let tt = TipoMov(rawValue: m.t) ?? .gas
                    s += "<tr><th>\(Int(f.suffix(2)) ?? 0)</th><td>\(esc(tt.nombre))</td><td>\(esc(tt.nombreCat(m.c)))</td><td>\(esc(m.n))\(m.d.t("fx").isEmpty ? "" : " <small class=\"sub\">· \(esc(t("fijoTag")))</small>")\(Ambito.personas().isEmpty ? "" : " <small class=\"sub\">· \(esc(Ambito.nombre(m.q)))</small>")</td><td class=\"n\">\(tt == .ing ? "+ " : "− ")\(Plata.texto(m.m))</td></tr>" } }
                s += "</tbody></table>"
            }
        }
        siguiente("montana")
        if si("montana") { s += h2(t("montana")) + Bolsos.informeHtml(meses) }
        siguiente("habitos")
        if si("habitos") { s += h2(t("habitos")) + HabitosFin.html(meses) }

        // El análisis (rúbrica y plan) se calcula una vez: lo usan el resumen ejecutivo y la fórmula del ISF
        let dx0 = resumen || si("salud") ? DiagnosticoFin.de(r) : nil
        func n2(_ v: Double) -> String { let f = NumberFormatter(); f.locale = .current; f.numberStyle = .decimal; f.maximumFractionDigits = 2; return f.string(from: NSNumber(value: v)) ?? "\(v)" }
        let fondoMeses = r.indicadores.first { $0.clave == "fondo" }?.valor
        // Tu dinero a la mano: tres cosas distintas que antes se sumaban (igual que la web)
        let caja = (det?.fijos ?? 0) > 0 || r.efectivo > 0 ? "<div class=\"kpis caja3\"><div class=\"kpi\"><span>\(esc(ej("efectivo")))</span><b>\(Plata.texto(r.efectivo.rounded()))</b><small>\(esc(ej("efectivoD")))</small></div>"
            + "<div class=\"kpi\"><span>\(esc(ej("comp")))</span><b>\(Plata.texto(r.comprometido.rounded()))</b><small>\(esc(ej("compD")))</small></div>"
            + "<div class=\"kpi\"><span>\(esc(ej("fondo")))</span><b class=\"\((fondoMeses ?? 0) < 1 ? "neg" : "")\">\(Plata.texto(r.fondoReal.rounded()))</b><small>\(fondoMeses.map { esc(ej("fondoD", ["n": n2($0)])) } ?? "—")</small></div></div>" : ""
        // La fórmula del ISF publicada: el promedio de las cuatro dimensiones, y debajo los indicadores que ubican cada una
        // Los índices publicados (igual que la web y Android): el Índice SuRoute del libro Cima financiera, el de Ascenso, la rúbrica y la montaña
        func formulaIsf() -> String {
            guard let isf = r.isf else { return "" }
            let m = IndLibro.t
            func sem(_ c: String?) -> String { c.map { "<span class=\"sem sem-\($0)\">\(esc(m("sem_\($0)")))</span>" } ?? "—" }
            let banda = LB(SaludFin.bandaClave(r)), validos = r.indLibro.filter { $0.color != nil }
            var x = "<h3 class=\"sub-h\">\(esc(m("isfLibT").replacingOccurrences(of: "{n}", with: "\(isf)").replacingOccurrences(of: "{b}", with: banda)))</h3>"
            x += "<p class=\"isf-f\">\(esc(Ambito.txt(m("isfLibF")).replacingOccurrences(of: "{p}", with: Plata.texto(r.ingPrudente.rounded()))))"
            if validos.count < 10 { x += " " + esc(m("isfLibParcial").replacingOccurrences(of: "{n}", with: "\(validos.count)")) }
            x += "</p>"
            x += tabla([ej("colInd"), m("colFormula"), m("colValor"), m("colSem"), ej("colPts")],
                       r.indLibro.map { i in tr([esc(m("i_\(i.k)")), "<small class=\"fx\">\(esc(m("f_\(i.k)")))<br>\(esc(m("c_\(i.k)").replacingOccurrences(of: "{u}", with: n2(IndLibro.usuraEA))))</small>",
                                                 esc(IndLibro.valor(i)), sem(i.color), i.color != nil ? "\(i.pts)" : "—"]) }
                        + [tr([esc(ej("tuIndice")), "", "", esc(banda), "\(isf)"], "total")])
            // Los diez signos vitales en gráfica (como en la pantalla): cada barra es el camino al verde; la línea, el inicio del amarillo
            x += "<!--isf-fin-->"
            x += "<h3 class=\"sub-h\">\(esc(m("grafInfT")))</h3><p class=\"isf-f\">\(esc(m("grafD")))</p><div class=\"ind-graf\">"
            for (n, i) in r.indLibro.enumerated() {
                let camino = Int((i.cont * 100).rounded())
                let txt = [i.color != nil ? IndLibro.valor(i) : nil, n < IndLibro.defs.count ? IndLibro.meta(IndLibro.defs[n]) : nil,
                           i.color != nil ? m("camino").replacingOccurrences(of: "{n}", with: "\(camino)") : nil].compactMap { $0 }.joined(separator: " · ")
                x += "<div class=\"ind-f\"><div class=\"ind-t\"><b>\(esc(m("i_\(i.k)")))</b>\(i.color != nil ? sem(i.color) : esc(m("sinDatos")))</div>"
                x += "<div class=\"ind-riel\"><i class=\"ind-\(i.color ?? "na")\" style=\"width:\(i.color != nil ? max(2, camino) : 0)%\"></i><em></em></div><small>\(esc(txt))</small></div>"
            }
            x += "</div>"
            if let asc = r.ascenso {
                x += "<h3 class=\"sub-h\">\(esc(ej("ascT", ["n": asc])))</h3><p class=\"isf-f\">\(esc(m("ascF")))</p>"
                x += tabla([ej("colInd"), m("colSem"), m("colCamino")], validos.map { i in tr([esc(m("i_\(i.k)")), sem(i.color), "\(Int((i.cont * 100).rounded())) %"]) }
                            + [tr([esc(ej("ascNom")), "", "\(asc) %"], "total")])
            }
            if let ds = dx0?.dims, !ds.isEmpty, let rub = r.rubrica {
                let nr = rub >= 80 ? 0 : rub >= 60 ? 1 : rub >= 40 ? 2 : 3
                x += "<h3 class=\"sub-h\">\(esc(m("rubT").replacingOccurrences(of: "{n}", with: "\(rub)").replacingOccurrences(of: "{b}", with: ej("nv\(nr)"))))</h3><p class=\"isf-f\">\(esc(m("rubF")))</p>"
                x += tabla([ej("colDim"), ej("colNivel"), ej("colPts")],
                           ds.map { d in tr([esc(d.t), esc(ej("nv\(d.idx)")), "\(d.p)"]) } + [tr([esc(m("tuRubrica")), esc(ej("nv\(nr)")), "\(rub)"], "total")])
            }
            if anio == nil && sel == nil { x += MontanaFin.informe(r) }
            return x
        }
        siguiente("salud")
        if si("salud") {
            s += h2(t("salud")) + caja
            let col: [SaludFin.Estado: String] = [.ok: "#1E7B4A", .medio: "#B7791F", .bajo: "#B3261E", .na: "#5A666B"]
            let ind = Dictionary(uniqueKeysWithValues: r.indicadores.map { ($0.clave, $0) })
            for (g, ks) in [("cu_g_flujo", ["flujo", "liquidez", "gasto"]), ("cu_g_futuro", ["ahorro", "construye", "fondo"]), ("cu_g_deudas", ["dti", "endeuda", "liqcorr", "buenas"]), ("cu_g_libertad", ["pasivos", "libertad", "rendact", "netoing"])] {
                let xs = ks.compactMap { ind[$0] }; if xs.isEmpty { continue }
                s += "<div class=\"grupo\">\(esc(L(g)))</div><div class=\"tarjetas\">"
                for x in xs {
                    let v = SaludFin.valor(x)
                    s += "<div class=\"tj\"><header><b>\(esc(nomInd(x.clave)))</b>\(x.estado != .na ? pill(x.estado) : "")</header><div class=\"v\" style=\"color:\(col[x.estado]!)\">\(esc(v))</div><p>\(esc(L("cu_ind_\(x.clave)_d")))</p>"
                    let mt = meta(x.clave); if !mt.isEmpty { s += "<small><b>\(esc(t("meta")))</b> \(esc(mt))</small>" }
                    if let c = calc(x.clave, r) { s += "<p><small>\(esc(c)) = \(esc(v))</small></p>" }
                    s += "</div>"
                }
                s += "</div>"
            }
            s += Ambito.informeHtml { meses.contains(String($0.prefix(7))) }   // en pareja o en familia: de quién es cada parte
            s += formulaIsf()
            s += h2(t("queHacer"))
            if malos.isEmpty { s += "<p>\(esc(t("todosMeta")))</p>" }
            else { s += "<ol class=\"acciones-lista\">" + malos.map { x in
                "<li><div><b>\(esc(nomInd(x.clave)))</b> · \(esc(SaludFin.valor(x))) \(pill(x.estado))<br>\(recomienda(x, r, nomCat))</div></li>" }.joined() + "</ol>" }
        }

        siguiente("fijos")
        if si("fijos") {
            s += h2(t("fijos"))
            let fx = Fijos.lista().filter { $0.hasta.isEmpty || $0.hasta >= ymHoy }
            if fx.isEmpty { s = "" }   // sin cuentas fijas, el capítulo no sale
            else {
                func nT(_ x: String) -> String { L("cu_\(x)1").hasPrefix("cu_") ? L("cu_" + x) : L("cu_\(x)1") }
                let filas = fx.sorted { ($0.t, $0.dia) < ($1.t, $1.dia) }.map { x in let cat = nomCat(x.t, x.c)
                    return tr(["\(esc(x.n.isEmpty ? cat : x.n))<br><small>\(esc(cat))</small>", esc(nT(x.t)), esc(t("diaN", ["n": x.dia])), esc(nomMes(x.desde)), Plata.texto(x.m)]) }
                let tots = Array(Set(fx.map(\.t))).sorted().map { tp in tr([esc(t("totalFijos", ["t": nT(tp).lowercased()])), "", "", "", Plata.texto(fx.filter { $0.t == tp }.reduce(0) { $0 + $1.m })], "total") }
                s += tabla([t("cCuenta"), t("cTipo"), t("cDia"), t("cDesde"), t("cMontoMes")], filas + tots)
            }
        }

        let metas = MetasFin.hoy(todos)
        siguiente("metas")
        if si("metas"), !metas.isEmpty {
            let me = DiagnosticoFin.textos["metasEstado"] as? [String: String] ?? [:]
            func eM(_ e: MetasFin.Estado) -> SaludFin.Estado { switch e { case .lograda, .aTiempo: return .ok; case .atrasada: return .medio; case .vencida: return .bajo; case .sinFecha: return .na } }
            s += h2(t("metas"))
            s += tabla([t("cMeta"), t("cLlevas"), t("cMeta"), t("cParaCuando"), t("cAporta"), t("cEstado")], metas.map { x in
                tr(["\(esc(x.meta.nombre))<div class=\"barra\" style=\"margin-top:6px\"><i style=\"width:\(f1(max(2, x.pct * 100)))%;background:#1E7B4A\"></i></div>", "\(Plata.texto(x.ahorrado))<br><small>\(Int((x.pct * 100).rounded())) %</small>",
                    Plata.texto(x.meta.objetivo), x.meta.fecha.count >= 7 ? esc(nomMes(String(x.meta.fecha.prefix(7)))) : "—", x.aporteMes > 0 ? Plata.texto(x.aporteMes.rounded(.up)) : "—",
                    pill(eM(x.estado), me[DiagnosticoFin.claveEstado(x.estado)] ?? x.estado.texto)]) })
        }

        siguiente("hitos")
        if si("hitos") {
            s += h2(t("hitos"))
            // Los hitos financieros aún se llevan en Android y la web: aquí se muestran si están en el libro
            let hs = (Fin.shared.json("fin#hitos", [Doc].self) ?? []).compactMap { d -> (String, String, Bool, Double?, String)? in
                let f = d.t("f"), tt = d.t("t"); guard !f.isEmpty, !tt.isEmpty else { return nil }
                let ok: Bool = { if case .bool(let b)? = d["ok"] { return b }; return true }()
                return (f, tt, ok, d["m"]?.numero, d.t("n")) }
                .filter { h in anio.map { h.0.hasPrefix("\($0)") } ?? (h.0 >= (meses.first ?? "0000") + "-01" || !h.2) }.sorted { $0.0 < $1.0 }
            if hs.isEmpty { s = "" }   // sin hitos en el periodo, el capítulo no sale
            for h in hs {
                let fl = Fecha.de(h.0).map { $0.formatted(date: .long, time: .omitted) } ?? h.0
                s += "<div class=\"hit\"><i style=\"background:\(h.2 ? "#1E7B4A" : "#86683A")\">\(h.2 ? "✓" : "◷")</i><div><b>\(esc(h.1))</b><br><small>\(esc(t(h.2 ? "logrado" : "planeado", ["f": fl])))\(h.4.isEmpty ? "" : " · " + esc(h.4))</small></div><span class=\"n\">\(h.3.map { Plata.texto($0) } ?? "")</span></div>"
            }
        }

        siguiente("deudas")
        if si("deudas") {
            s += h2(t("deudas"))
            if lista.isEmpty { s += "<p>\(esc(t("sinDeudasReg")))</p>" }
            else {
                let metodo = (DiagnosticoFin.textos["metodos"] as? [String: String])?[Deudas.metodo] ?? Deudas.metodo
                s += "<p>\(esc(t("metodo", ["m": metodo])))\(Deudas.extra > 0 ? esc(t("conExtra", ["v": Plata.texto(Deudas.extra)])) : ""). "
                s += esc(vivas.isEmpty ? t("sinDeudas") : plan.meses.map { t("planLibre", ["f": mesesDespues($0), "v": Plata.texto(plan.interes.rounded())]) } ?? t("noBaja")) + "</p>"
                for h in lista {
                    let x = h.deuda
                    s += "<div class=\"deuda\"><header><b>\(esc(x.nombre))</b><small>\(esc(t(x.buena ? "buena" : "mala"))) · \(esc(t("interes", ["t": n1(x.tasa)])))</small></header><div class=\"mini\">"
                    s += "<div><span>\(esc(t("debesHoy")))</span><b>\(Plata.texto(h.actual))</b></div><div><span>\(esc(t("cuota")))</span><b>\(Plata.texto(x.minimo))</b></div><div><span>\(esc(t("cuotas")))</span><b>—</b></div>"
                    s += "<div><span>\(esc(t(h.actual > 0 ? "libreEn" : "estado")))</span><b>\(esc(h.actual > 0 ? (plan.fin[x.id].map { mesesDespues($0) } ?? t("sinFecha")) : t("pagada")))</b></div></div></div>"
                }
            }
        }

        siguiente("patrimonio")
        if si("patrimonio") {
            let act = Patrimonio.lista()
            s += h2(t("patrimonio"))
            s += "<div class=\"kpis\" style=\"margin:0 0 12px\"><div class=\"kpi\"><span>\(esc(t("activos")))</span><b>\(Plata.texto(r.activos))</b></div><div class=\"kpi\"><span>\(esc(t("pasivos")))</span><b>\(Plata.texto(r.pasivos))</b></div>"
            s += "<div class=\"kpi\"><span>\(esc(t("neto")))</span><b>\(neg(r.neto))</b></div><div class=\"kpi\"><span>\(esc(t("debesDe")))</span><b>\(r.activos > 0 ? "\(Int((r.pasivos / r.activos * 100).rounded())) %" : "—")</b></div></div><div class=\"dos\"><div>"
            s += tabla([t("loTienes"), t("valorHoy")], act.map { tr(["\(esc($0.nombre))<br><small>\(esc(L("cu_act_" + $0.tipo)))</small>", Plata.texto($0.valor)]) } +
                       [tr(["\(esc(t("libro")))<br><small>\(esc(t(Patrimonio.libroSuma(Patrimonio.lista()) ? "seSuma" : "noSeSuma")))</small>", Plata.texto(Movs.construido())]), tr([esc(t("activosTot")), Plata.texto(r.activos)], "total")])
            s += "</div><div>"
            s += tabla([t("loDebes"), t("saldoHoy")], (lista.isEmpty ? [tr([esc(t("sinDeudasFila")), ""])] : lista.map { tr(["\(esc($0.deuda.nombre))<br><small>\(esc(t($0.deuda.buena ? "buena" : "mala")))</small>", Plata.texto($0.actual)]) }) +
                       [tr([esc(t("pasivosTot")), Plata.texto(r.pasivos)], "total"), tr([esc(t("neto")), neg(r.neto)], "total")])
            s += "</div></div>"
        }

        siguiente("negocio")
        if si("negocio") {
            s += h2(t("negocio"))
            let ns = Negocios.lista()
            if ns.isEmpty { s = "" }   // sin negocio, el capítulo no sale
            for n in ns {
                let c = Negocios.cifras(meses.flatMap { Negocios.movs(n.id, $0) }), margen: Double? = c.ven > 0 ? c.util / c.ven : nil
                if c.ven == 0 && c.cos == 0 && c.gas == 0 && c.inv == 0 && c.pag == 0 {   // sin movimientos: una línea, no una tabla en ceros
                    s += "<div class=\"neg-c\"><h3>\(esc(n.n))</h3>\((n.g ?? "").isEmpty ? "" : "<small>\(esc(n.g!))</small>")<p class=\"rc-ayuda\" style=\"margin:6px 0 0\">\(esc(t("negSinMovs")))</p></div>"; continue
                }
                s += "<div class=\"neg-c\"><h3>\(esc(n.n))</h3>\((n.g ?? "").isEmpty ? "" : "<small>\(esc(n.g!))</small>")<div class=\"kpis\">"
                s += "<div class=\"kpi\"><span>\(esc(t("ventas")))</span><b>\(Plata.texto(c.ven))</b></div><div class=\"kpi\"><span>\(esc(t("utilBruta")))</span><b>\(Plata.texto(c.bruta))</b></div>"
                s += "<div class=\"kpi\"><span>\(esc(t("utilOper")))</span><b>\(neg(c.util))</b></div><div class=\"kpi\"><span>\(esc(t("margen")))</span><b>\(margen.map { "\(Int(($0 * 100).rounded())) %" } ?? "—")</b></div></div>"
                s += tabla([t("concepto"), t("cPeriodo")], [tr([esc(t("ventas")), Plata.texto(c.ven)]), tr([esc(t("costos")), Plata.texto(c.cos)]), tr([esc(t("gastosOp")), Plata.texto(c.gas)]),
                                                            tr([esc(t("inversion")), Plata.texto(c.inv)]), tr([esc(t("pagoTi")), Plata.texto(c.pag)]), tr([esc(t("caja")), neg(c.caja)], "total")])
                s += "</div>"
            }
        }

        siguiente("diagnostico")
        var anexo = ""
        if si("diagnostico"), let d = DiagnosticoFin.de(r) {
            // La lectura va aquí; lo que cuestan las deudas, el plan con los compromisos y el glosario van a sus capítulos
            s += "<div class=\"dx-salto\"></div>" + h2(t("analisis")) + diagnosticoHtml(d, r, ["salud", "rubrica", "saludB", "salud2"])
            if let dz = trozos["deudas"], !dz.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { trozos["deudas"] = dz + diagnosticoHtml(d, r, ["deudas"]) }
            let pl = diagnosticoHtml(d, r, ["plan", "compromisos"]); if !pl.isEmpty { trozos["plan"] = h2(t("planComp")) + pl }
            let gl = diagnosticoHtml(d, r, ["glosario"]); if !gl.isEmpty { anexo = h2(t("anexo")) + gl }
        }
        siguiente("")
        // Esencial: los diez indicadores en una tabla y la rúbrica de las cinco dimensiones (sin repetirlos en gráficas y tarjetas)
        if esencial {
            var ind = formulaIsf().components(separatedBy: "<!--isf-fin-->").first ?? ""
            if let d = DiagnosticoFin.de(r) { ind += diagnosticoHtml(d, r, ["rubrica"]) }
            if !ind.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { trozos["indicadores"] = h2(t("indTit")) + ind }
        }
        // Esencial: un solo plan. Las tres prioridades, en orden, y los compromisos para firmar
        if esencial {
            var pl = h2(t("planCorto"))
            if malos.isEmpty { pl += "<p>\(esc(t("todosMeta")))</p>" }
            else {
                pl += "<p class=\"dx-ayuda\">\(esc(t("planIntro")))</p><ol class=\"acciones-lista\">"
                for x in malos.prefix(3) { pl += "<li><div><b>\(esc(nomInd(x.clave)))</b> · \(esc(SaludFin.valor(x))) \(pill(x.estado))<br>\(recomienda(x, r, nomCat))</div></li>" }
                pl += "</ol>"
            }
            if let d = DiagnosticoFin.de(r) { pl += diagnosticoHtml(d, r, ["compromisos"]) }
            trozos["plan"] = pl
        }
        // Resumen ejecutivo: una página para ver en menos de un minuto dónde estás y tus tres prioridades (igual que la web y Android)
        var ejecutivo = ""
        if resumen, let isf = r.isf, let nivel {
            var prios: [(String, String, String, String, String)] = []
            let niv = DiagnosticoFin.lista("niveles"), estrategias = (dx0?.plan ?? []).flatMap { $0.1 }
            for g in dx0?.escGrupos ?? [] where prios.count < 3 {
                guard let x = g.pasos.first?.1.first(where: { !$0.ok }) else { continue }
                let e = estrategias.first { $0.k == g.k }
                prios.append((g.t, g.idx < niv.count ? niv[g.idx] : "", x.t, [x.mes, x.cap].filter { !$0.isEmpty }.joined(separator: " · "), e.map { $0.compromiso.isEmpty ? $0.titulo : $0.compromiso } ?? ""))
            }
            for x in malos where prios.count < 3 { prios.append((nomInd(x.clave), est[x.estado]!.0, "\(nomInd(x.clave)): \(SaludFin.valor(x))", t("metaDe", ["m": meta(x.clave)]), "\u{1}" + recomienda(x, r, nomCat))) }
            let Lg = 2 * Double.pi * 52, m = max(1, det?.meses ?? 1)
            ejecutivo += "<section class=\"ej\"><h2 class=\"ej-tit\">\(esc(ej("tit")))<small>\(esc(ej("sub")))</small></h2><div class=\"ej-cab\"><div><svg viewBox=\"0 0 120 120\" class=\"anillo\"><circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"#EEF1F2\" stroke-width=\"12\"/>"
            ejecutivo += "<circle cx=\"60\" cy=\"60\" r=\"52\" fill=\"none\" stroke=\"\(nivelColor)\" stroke-width=\"12\" stroke-linecap=\"round\" stroke-dasharray=\"\(f1(Lg * Double(isf) / 100)) \(f1(Lg))\" transform=\"rotate(-90 60 60)\"/>"
            ejecutivo += "<text x=\"60\" y=\"62\" text-anchor=\"middle\" class=\"anillo-n\">\(isf)</text><text x=\"60\" y=\"82\" text-anchor=\"middle\" class=\"anillo-t\">ISF %</text></svg></div><div>"
            ejecutivo += "<span class=\"nivel\" style=\"background:\(nivelColor)\">\(esc(LB(nivel)))</span><p>\(esc(nivelDesc(r) ?? ""))</p><div class=\"kpis ej-neto\">"
            let nm = Int(m)
            ejecutivo += "<div class=\"kpi\"><span>\(esc(ej("neto")))</span><b>\(neg(r.neto.rounded()))</b></div><div class=\"kpi\"><span>\(esc(ej("periodo")))</span><b>\(esc(nm == 1 ? ej("unMes") : ej("nMeses", ["n": nm])))</b></div>"
            ejecutivo += "</div></div></div>"
            // Tus indicadores: valor, meta y estado de cada uno (las cifras mes a mes van en la página 2)
            ejecutivo += TvtInforme.fin(Almacen.shared)
            ejecutivo += "<h3 class=\"ej-h\">\(esc(ej("inds"))) <small>\(esc(ej("indsSub")))</small></h3><div class=\"ej-inds\">"
            for x in r.indicadores {
                let mt = meta(x.clave), cls = x.estado == .ok ? "ok" : x.estado == .medio ? "medio" : x.estado == .bajo ? "bajo" : "na"
                ejecutivo += "<div class=\"ej-ind ej-\(cls)\"><span>\(esc(nomInd(x.clave)))</span><b>\(esc(SaludFin.valor(x)))</b><small>\(mt.isEmpty ? "&nbsp;" : esc(t("metaDe", ["m": mt])))</small>\(x.estado != .na ? pill(x.estado) : "")</div>"
            }
            ejecutivo += "</div>" + caja + "<h3 class=\"ej-h\">\(esc(ej("prio")))</h3>"
            if prios.isEmpty { ejecutivo += "<p>\(esc(ej("todo")))</p>" }
            else { ejecutivo += "<ol class=\"ej-prio\">" + prios.map { p in
                let como = p.4.hasPrefix("\u{1}") ? String(p.4.dropFirst()) : esc(p.4)
                return "<li><div><small>\(esc(p.0)) · \(esc(p.1))</small><b>\(esc(p.2))</b>\(p.3.isEmpty ? "" : "<span>\(esc(p.3))</span>")\(como.isEmpty ? "" : "<em>\(como)</em>")</div></li>" }.joined() + "</ol>" }
            if let rv = dx0?.revision, !rv.isEmpty { ejecutivo += "<p class=\"ej-bien\"><b>\(esc(ej("rev")))</b> \(esc(rv)). \(esc(ej("revSig")))</p>" }
            ejecutivo += "</section><div class=\"ej-fin\"></div>"
        }
        // Las cuatro partes, en orden lógico: dónde estás, qué tan sano estás, lo que tienes y debes, hacia dónde vas
        var cuerpo = "", nParte = 0
        for (i, ks) in partes.enumerated() { let hay = ks.compactMap { trozos[$0] }.filter { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
            if hay.isEmpty { continue }; nParte += 1
            cuerpo += "<div class=\"parte\"><span>\(esc(L("inf_parte", nParte)))</span><b>\(esc(L("inf_parte_\(i + 1)")))</b></div>" + hay.joined() }
        cuerpo += anexo   // el anexo (glosario y cómo se calcula), después de las cuatro partes
        var nH = 0, numerado = ""
        for (j, pz) in cuerpo.components(separatedBy: "§N§").enumerated() { if j > 0 { nH += 1; numerado += String(format: "%02d", nH) }; numerado += pz }
        // El resumen ejecutivo es un PDF aparte (dos páginas): el resumen y las finanzas del periodo mes a mes
        if resumen {
            let mm = det?.porMes ?? []
            func tot(_ f: (SaludFin.MesSuma) -> Double) -> Double { mm.reduce(0) { $0 + f($1) } }
            let ti = tot { $0.ing }, lib = tot { $0.disp }, nm = Double(max(1, mm.count))
            func pcI(_ v: Double) -> String { "\(Int((v / max(1, ti) * 100).rounded())) %" }
            var tablaMeses = ""
            if !mm.isEmpty {
                let cols: [(SaludFin.MesSuma) -> Double] = [{ $0.gas }, { $0.aho }, { $0.inv }, { $0.gen }]
                tablaMeses = "<h2 class=\"ej-tit\">\(esc(ej("mesTit")))<small>\(esc(periodo)) · \(esc(ej("mesSub")))</small></h2>" + tabla([ej("colMes"), ej("cIng"), ej("cGas"), ej("cAho"), ej("cInv"), ej("cGen"), ej("cLib")],
                    mm.map { x in tr([esc(nomMes(x.ym)), Plata.texto(x.ing), Plata.texto(x.gas), Plata.texto(x.aho), Plata.texto(x.inv), Plata.texto(x.gen), neg(x.disp)]) }
                    + [tr([esc(ej("total")), Plata.texto(ti)] + cols.map { Plata.texto(tot($0)) } + [neg(lib)], "total"),
                       tr([esc(ej("promedio")), Plata.texto((ti / nm).rounded())] + cols.map { Plata.texto((tot($0) / nm).rounded()) } + [neg((lib / nm).rounded())]),
                       tr([esc(ej("pctIng")), "100 %"] + cols.map { pcI(tot($0)) } + [pcI(lib)])], "meses")
            }
            return doc + ejecutivo + tablaMeses + "<p class=\"nota\">\(esc(ej("pieFin", ["n": Perfil(Almacen.shared).nombre.isEmpty ? "—" : Perfil(Almacen.shared).nombre, "p": periodo, "f": TapasInforme.hoyLargo])))</p></div></div></body></html>"
        }
        s = doc + numerado
        s += "<p class=\"nota\">\(esc(t("pie")))</p></div></div></body></html>"
        return s
    }

    /// El diagnóstico en HTML (las mismas clases dx-* de la web).
    private static func diagnosticoHtml(_ d: DiagnosticoFin.Resultado, _ r: SaludFin.Resultado, _ tramos: [String]) -> String {
        let niv = ["solida", "estable", "fragil", "vulnerable"], niveles = DiagnosticoFin.lista("niveles")
        func u(_ k: String) -> String { esc(DiagnosticoFin.ui(k)) }
        func nv(_ i: Int) -> String { i < niveles.count ? niveles[i] : "" }
        func sem(_ e: SaludFin.Estado) -> String { e == .ok ? "<span class=\"dx-sem dx-s-ok\">✓</span>" : e == .medio ? "<span class=\"dx-sem dx-s-medio\">!</span>" : "<span class=\"dx-sem dx-s-bajo\">✕</span>" }
        let h = "h3"; var s = "⟦salud⟧"   // por tramos, como la web: cada uno va a su capítulo del informe
        // Un solo número grande (el Índice SuRoute, en la portada); aquí se nombra y se explica por qué la rúbrica es otro
        s += "<div class=\"dx-resumen dx-resumen-sola\"><p>\(esc(SaludFin.fraseIsf(r) + d.resumen))</p>" + SaludFin.dosNumerosHtml(r) + "</div>"
        s += "⟦rubrica⟧<\(h)>\(u("hDims"))</\(h)><div class=\"dx-dims\">"
        for x in d.dims { s += "<div class=\"dx-dim\"><div><b>\(esc(x.t))</b><span class=\"dx-nv dx-\(niv[x.idx])\">\(esc(nv(x.idx)))</span></div><div class=\"dx-riel\"><i class=\"dx-\(niv[x.idx])\" style=\"width:\(x.p)%\"></i></div><small>\(x.p) / 100</small></div>" }
        s += "</div><\(h)>\(u("hRubrica"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaRubrica"))</p><div class=\"dx-rub\"><div class=\"dx-rub-f dx-rub-cab\"><span></span>"
        for (i, rg) in ["80–100", "60–79", "40–59", "0–39"].enumerated() { s += "<span>\(esc(nv(i)))<small>\(rg)</small></span>" }
        s += "</div>"
        for x in d.dims {
            s += "<div class=\"dx-rub-f\"><span><b>\(esc(x.t))</b><small>\(esc(x.q))</small><em>\(x.p) / 100</em></span>"
            for (i, tx) in x.desc.enumerated() { s += "<span class=\"\(i == x.idx ? "aqui dx-\(niv[i])" : "")\">\(esc(tx))\(i == x.idx ? "<i>\(u("estasAqui"))</i>" : "")</span>" }
            s += "</div>"
        }
        s += "</div>⟦saludB⟧<\(h)>\(u("hEtapa"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaEtapa"))</p><ol class=\"dx-etapas\">"
        for (i, e) in d.etapas.enumerated() { s += "<li class=\"\(e.hecha ? "hecha" : "")\(e.ahora ? " ahora" : "")\"><span>\(e.hecha ? "✓" : "\(i + 1)")</span><div><b>\(esc(e.t))</b><small>\(esc(e.a))</small></div>\(e.ahora ? "<em>\(u("estasAqui"))</em>" : "")</li>" }
        s += "</ol><\(h)>\(u("hPorDim"))</\(h)>"
        for (t, x) in d.porDim { s += "<div class=\"dx-par\"><b>\(esc(t)).</b> \(esc(x))</div>" }
        let ind = Dictionary(uniqueKeysWithValues: r.indicadores.map { ($0.clave, $0) })
        let fort = d.fortalezas.compactMap { k in ind[k].map { "\(esc(L("cu_ind_" + k))): \(esc(SaludFin.valor($0)))" } }
        s += "<div class=\"dx-dos\">"
        if !fort.isEmpty { s += "<div class=\"dx-lista ok\"><h5>\(u("hBien"))</h5><ul>" + fort.map { "<li>\($0)</li>" }.joined() + "</ul></div>" }
        if !d.alertas.isEmpty { s += "<div class=\"dx-lista bajo\"><h5>\(u("hAlertas"))</h5><ul>" + d.alertas.map { "<li>\(esc($0))</li>" }.joined() + "</ul></div>" }
        s += "</div><\(h)>\(u("hMochilas"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaMochilas"))</p><div class=\"dx-moch\">"
        for m in d.mochilas { s += "<div class=\"dx-m\"><div><b>\(esc(m.nombre))</b>\(sem(m.ok ? .ok : .medio))</div><div class=\"dx-m-riel\"><i class=\"m-\(m.k)\" style=\"width:\(f1(min(100, m.v * 100)))%\"></i><em style=\"left:\(f1(m.ideal * 100))%\"></em></div><small>\(esc(m.txt))</small></div>" }
        s += "</div>"
        s += "⟦dinero⟧"
        if !d.cats.isEmpty {
            s += "<\(h)>\(u("hCats"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaCats"))</p><div class=\"dx-tabla\"><table><thead><tr><th>\(u("colCategoria"))</th><th class=\"n\">\(u("colMes"))</th><th class=\"n\">\(u("colPctIng"))</th><th>\(u("colLectura"))</th></tr></thead><tbody>"
            for c in d.cats { s += "<tr class=\"\(c.alto ? "alto" : "")\"><th>\(esc(c.nombre))</th><td class=\"n\">\(Plata.texto(c.mes.rounded()))</td><td class=\"n\">\(pct(c.pctIng))\(c.tope.map { "<small>\(esc(DiagnosticoFin.ui("tope").replacingOccurrences(of: "{v}", with: pct($0))))</small>" } ?? "")</td><td>\(sem(c.alto ? .medio : .ok)) \(esc(c.txt))</td></tr>" }
            s += "</tbody></table></div>"
        }
        s += "⟦salud2⟧<\(h)>\(u("hTendencia"))</\(h)>"
        if let tend = d.tendencia {
            s += "<div class=\"dx-kpis\">"
            for x in tend { let cls = x.v.map { ($0 >= 0) == x.subeBien ? "dx-up" : "dx-down" } ?? ""
                s += "<div><span>\(esc(x.nombre))</span><b class=\"\(cls)\">\(x.v.map { ($0 >= 0 ? "+" : "−") + pct(abs($0)) } ?? "—")</b><small>\(u("tendSub"))</small></div>" }
            s += "</div>"
        } else { s += "<p class=\"dx-ayuda\">\(u("tendFalta"))</p>" }
        if !d.estabilidad.isEmpty { s += "<div class=\"dx-par\">\(esc(d.estabilidad))</div>" }
        s += "<\(h)>\(u("hEstres"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaEstres"))</p><div class=\"dx-estres\">"
        for e in d.estres { s += "<div>\(sem(e.estado))<span><b>\(esc(e.titulo))</b><small>\(esc(e.txt))</small></span></div>" }
        s += "</div>"
        s += "⟦deudas⟧"
        if let di = d.deudas {
            s += "<\(h)>\(u("hDeudas"))</\(h)><div class=\"dx-kpis\"><div><span>\(u("deudaTotal"))</span><b>\(Plata.texto(di.total.rounded()))</b></div><div><span>\(u("deudaInt"))</span><b>\(Plata.texto(di.intMes.rounded()))</b></div></div>"
            s += "<div class=\"dx-tabla\"><table><thead><tr><th>\(u("colDeuda"))</th><th>\(u("colTipo"))</th><th class=\"n\">\(u("colDebes"))</th><th class=\"n\">\(u("colTasa"))</th><th class=\"n\">\(u("colCuota"))</th><th class=\"n\">\(u("colIntMes"))</th><th class=\"n\">\(u("colLibre"))</th></tr></thead><tbody>"
            for x in di.filas { s += "<tr><th>\(esc(x.nombre))</th><td>\(u(x.buena ? "buena" : "consumo"))</td><td class=\"n\">\(Plata.texto(x.saldo.rounded()))</td><td class=\"n\">\(x.tasa > 0 ? n1(x.tasa) + " %" : u("sinDato"))</td><td class=\"n\">\(x.cuota > 0 ? Plata.texto(x.cuota.rounded()) : "—")</td><td class=\"n\">\(x.tasa > 0 ? Plata.texto(x.intMes.rounded()) : "—")</td><td class=\"n\">\(esc(x.libreEn ?? "—"))</td></tr>" }
            s += "</tbody></table></div><p class=\"dx-ayuda\">\(esc(di.nota))</p>"
        }
        s += "⟦metas⟧"
        if !d.metas.isEmpty {
            s += "<\(h)>\(u("hMetas"))</\(h)><div class=\"dx-tabla\"><table><thead><tr><th>\(u("colMeta"))</th><th class=\"n\">\(u("colAvance"))</th><th class=\"n\">\(u("colAporte"))</th><th>\(u("colEstado"))</th></tr></thead><tbody>"
            for m in d.metas { s += "<tr><th>\(esc(m.nombre))</th><td class=\"n\">\(pct(m.avance))</td><td class=\"n\">\(esc(m.aporte))</td><td>\(esc(m.estado))</td></tr>" }
            s += "</tbody></table></div>"; if !d.metasNota.isEmpty { s += "<p class=\"dx-ayuda\">\(esc(d.metasNota))</p>" }
        }
        // Escalones de la rúbrica (igual que la web): por dimensión, el nivel siguiente; en el PDF no van los de después
        let NV = ["solida", "estable", "fragil", "vulnerable"], NT = DiagnosticoFin.lista("niveles")
        func nt(_ i: Int) -> String { i >= 0 && i < NT.count ? NT[i] : "" }
        let primero = (d.escGrupos.flatMap { $0.pasos.flatMap { $0.1 } } + d.cumbre).first { !$0.ok }?.t
        func item(_ x: DiagnosticoFin.Escalon, _ i: Int) -> String {
            let ah = !x.ok && x.t == primero
            return "<li class=\"\(x.ok ? "ok" : ah ? "ahora" : "")\"><span class=\"dx-n\">\(x.ok ? "✓" : "\(i + 1)")</span><div><b>\(esc(x.t))</b><span>\(esc(x.mes))</span>"
                + (x.cap.isEmpty ? "" : "<small>\(esc(x.cap))</small>") + (x.ritmo.isEmpty ? "" : "<small class=\"dx-t\">\(esc(x.ritmo))</small>") + (x.plan.isEmpty ? "" : "<small class=\"dx-t\">\(esc(x.plan))</small>") + (x.nota.isEmpty ? "" : "<small>\(esc(x.nota))</small>")
                + "</div>\(x.ok ? "<em>✓ \(u("cumplido"))</em>" : ah ? "<em>\(u("eAhora"))</em>" : "")</li>"
        }
        s += "⟦plan⟧<\(h)>\(u("hRubEsc"))</\(h)><p class=\"dx-ayuda\">\(esc(d.rubAyuda))</p><div class=\"dx-res\">"
        for g in d.escGrupos {
            s += "<section class=\"dx-re\"><header><b>\(esc(g.t))</b><span class=\"dx-nv dx-\(g.idx < NV.count ? NV[g.idx] : "na")\">\(esc(nt(g.idx)))</span><small>\(g.p) / 100</small></header>"
            if let p = g.pasos.first { s += "<h6>\(esc(u("paraLlegar").replacingOccurrences(of: "{n}", with: nt(p.0))))</h6><ol class=\"dx-escalera\">" + p.1.enumerated().map { item($1, $0) }.joined() + "</ol>" }
            else { s += "<p class=\"dx-ayuda\">✓ \(u("yaSolida"))</p>" }
            s += "</section>"
        }
        if !d.cumbre.isEmpty { s += "<section class=\"dx-re\"><header><b>\(u("cumbreT"))</b></header><p class=\"dx-ayuda\">\(esc(d.cumbreAyuda))</p><ol class=\"dx-escalera\">" + d.cumbre.enumerated().map { item($1, $0) }.joined() + "</ol></section>" }
        s += "</div><\(h)>\(u("hPlan"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaPlan2"))</p>"
        for (hz, xs) in d.plan {
            s += "<div class=\"dx-hz\"><h5>\(esc(hz))</h5>"
            for x in xs { s += "<article class=\"dx-est\"><header><b>\(esc(x.titulo))</b><span class=\"dx-dimchip\">\(esc(x.rub.isEmpty ? x.dim : x.rub))</span></header><p class=\"dx-por\">\(esc(x.por))</p><ol class=\"dx-pasos\">" + x.pasos.map { "<li><span class=\"dx-caja\"></span>\(esc($0))</li>" }.joined() + "</ol><p class=\"dx-mide\"><b>\(u("funciona"))</b> \(esc(x.mide))</p>" + (x.compromiso.isEmpty ? "" : "<p class=\"dx-mide\"><b>\(u("tuCompromiso"))</b> \(esc(x.compromiso))</p>") + "<p class=\"dx-fuente\">\(u("fuente")) \(esc(x.fuente))</p></article>" }
            s += "</div>"
        }
        s += "<h5 class=\"dx-sub\">\(u("hEscenarios"))</h5><div class=\"dx-tabla\"><table><thead><tr><th>\(u("colDentro"))</th><th class=\"n\">\(u("colIgual"))</th><th class=\"n\">\(u("colPlan"))</th><th class=\"n\">\(u("colDif"))</th></tr></thead><tbody>"
        s += "<tr><th>\(u("hoy"))</th><td class=\"n\">\(Plata.texto(d.netoHoy.rounded()))</td><td class=\"n\">\(Plata.texto(d.netoHoy.rounded()))</td><td class=\"n\">—</td></tr>"
        for x in d.escenarios { s += "<tr><th>\(esc(x.nombre))</th><td class=\"n\">\(Plata.texto(x.igual.rounded()))</td><td class=\"n\"><b>\(Plata.texto(x.plan.rounded()))</b></td><td class=\"n dx-up\">+ \(Plata.texto((x.plan - x.igual).rounded()))</td></tr>" }
        s += "</tbody></table></div><p class=\"dx-ayuda\">\(u("ayudaEscenarios"))</p>"
        s += "⟦compromisos⟧<\(h)>\(u("hComp"))</\(h)><p class=\"dx-ayuda\">\(u("ayudaComp"))</p><div class=\"dx-tabla\"><table><thead><tr><th>#</th><th>\(u("colComp"))</th><th>\(u("colFrec"))</th><th>\(u("colMetaC"))</th><th>\(u("colOk"))</th></tr></thead><tbody>"
        for (i, c) in d.compromisos.enumerated() { s += "<tr><td>\(i + 1)</td><td>\(esc(c.texto))</td><td>\(esc(c.frec))</td><td>\(esc(c.meta))</td><td><span class=\"dx-caja\"></span></td></tr>" }
        s += "</tbody></table></div><div class=\"dx-firmas\"><div><span></span><small>\(u("firma"))</small></div><div><span></span><small>\(u("fecha"))</small></div><div><span>\(esc(d.revision))</span><small>\(u("revision"))</small></div></div>"
        s += "⟦glosario⟧<div class=\"dx-conf\">\(esc(d.confianza))</div><\(h)>\(u("hGlosario"))</\(h)><dl class=\"dx-glos\">" + d.glosario.map { "<div><dt>\(esc($0.0))</dt><dd>\(esc($0.1))</dd></div>" }.joined() + "</dl>"
        s += "<p class=\"dx-metodo\">\(esc(d.metodo))</p>"
        var seg: [String: String] = [:], clave = ""
        for (i, pz) in s.components(separatedBy: "⟦").enumerated() where i > 0 || !pz.isEmpty {
            if i == 0 { continue }
            guard let fin = pz.range(of: "⟧") else { seg[clave, default: ""] += "⟦" + pz; continue }
            clave = String(pz[..<fin.lowerBound]); seg[clave, default: ""] += String(pz[fin.upperBound...]) }
        let html = tramos.map { seg[$0] ?? "" }.joined()
        return html.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "" : "<div class=\"dx dx-pdf\">\(html)</div>"
    }

    // MARK: PDF
    /// Convierte el HTML en un PDF A4 paginado (WebKit + UIPrintPageRenderer).
    static func pdf(anio: Int?, secs: Set<String>, meses: [String]? = nil, resumen: Bool = false, esencial: Bool = false) async -> URL? {
        if resumen {   // dos páginas, sin portada: el resumen y las finanzas mes a mes
            let per = meses.flatMap { $0.isEmpty ? nil : $0.sorted() }.map { s in s.count == 1 ? nomMes(s[0]) : "\(nomMes(s.first!)) – \(nomMes(s.last!))" } ?? anio.map { t("anio", ["a": $0]) } ?? t("ultimos12")
            return await PdfDeHtml().crear(partes: [PdfDeHtml.Parte(html: html(anio: anio, secs: [], meses: meses, resumen: true), cab: ("SuRoute · \(TapasInforme.t("ascenso")) · \(per)", ej("tit")), acento: TapasInforme.Tema.verde.acento)],
                                           nombre: "SuRoute-resumen-financiero.pdf")
        }
        let r = SaludFin.de(Almacen.shared, anio: anio, meses: meses.flatMap { $0.isEmpty ? nil : Set($0) }), pf = Perfil(Almacen.shared)
        let nivel = r.isf.map { $0 >= 80 ? "cu_nivel_excelente" : $0 >= 60 ? "cu_nivel_buena" : $0 >= 40 ? "cu_nivel_moderada" : "cu_nivel_riesgo" }
        let periodo = meses.flatMap { $0.isEmpty ? nil : $0.sorted() }.map { s in s.count == 1 ? nomMes(s[0]) : "\(nomMes(s.first!)) – \(nomMes(s.last!)) · " + t("mesesN", ["n": s.count]) } ?? anio.map { t("anio", ["a": $0]) } ?? t("ultimos12")
        let T = TapasInforme.self
        let p = TapasInforme.Portada(lado: T.t("ascenso"), sobre: T.t("infFin"), titulo: T.t("tituloFin"), anio: periodo,
            citaTit: nivel.map { T.t("tuNivel", ["n": LB($0)]) } ?? T.t("partida"), cita: esc(nivelDesc(r) ?? nivel.map { LB($0 + "_d") } ?? T.t("partidaTxt")),
            ficha: [(T.t("titular"), pf.nombre.isEmpty ? "—" : pf.nombre), (T.t("emitido"), T.hoyLargo), (T.t("isf"), r.isf.map { "\($0) %" } ?? "—"), (T.t("patrimonio"), Plata.texto(r.neto))])
        return await T.pdf(T.conFirmas(html(anio: anio, secs: secs, meses: meses, esencial: esencial), sec: "fin", doc: "\(t("titulo")) · \(periodo)", acento: "#1D4535"), nombre: "SuRoute-analisis-financiero.pdf", tema: .verde,
                           cab: ("SuRoute · \(T.t("ascenso")) · \(periodo)", t("titulo")), portada: p, contra: T.contraFin("msjFin"))
    }
}

/// La tarjeta para descargar el análisis: periodo, secciones y el PDF listo para guardar o compartir.
struct InformeVista: View {
    @Environment(Almacen.self) private var a
    @State private var anio: Int? = nil
    // «Elegir meses»: uno, varios o los que quiera
    @State private var porMeses = false
    @State private var elegidos: Set<String> = []
    @State private var secs: Set<String> = InformeFin.elegidas
    @State private var esencial = InformeFin.esencialElegida
    @State private var url: URL?
    @State private var armando = false
    @State private var firmas = false
    var body: some View {
        let _ = a.version
        List {
            Section { Text(InformeFin.t("dlgAyuda")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            Section {
                Picker(InformeFin.t("verTit"), selection: $esencial) {
                    Text(InformeFin.t("verEsencial")).tag(true)
                    Text(InformeFin.t("verCompleto")).tag(false)
                }
                .pickerStyle(.inline).labelsHidden()
                .onChange(of: esencial) { _, v in InformeFin.esencialElegida = v; url = nil }
            } header: { Text(InformeFin.t("verTit")) } footer: { if esencial { Text(InformeFin.t("verNota")) } }
            Section {
                Button { firmas = true } label: { Label(TapasInforme.grupo("fir", "boton"), systemImage: "signature") }
            }
            .sheet(isPresented: $firmas) { FirmasVista(sec: "fin") }
            Section(InformeFin.t("periodo")) {
                Picker(InformeFin.t("periodo"), selection: $anio) {
                    Text(InformeFin.t("ultimos12")).tag(Int?.none)
                    ForEach((Fecha.anio - 4...Fecha.anio).reversed(), id: \.self) { y in Text(InformeFin.t("anio", ["a": y])).tag(Int?.some(y)) }
                }
                .pickerStyle(.menu)
                .disabled(porMeses)
                Toggle(isOn: $porMeses.animation()) { Label(L("inf_elegir_meses"), systemImage: "calendar") }
                    .onChange(of: porMeses) { _, v in url = nil; if v && elegidos.isEmpty { elegidos = [String(Fecha.iso().prefix(7))] } }
            }
            if porMeses {
                Section {
                    ForEach((Fecha.anio - 2...Fecha.anio).reversed(), id: \.self) { y in
                        Text(String(y)).font(.subheadline.weight(.semibold))
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: 4), spacing: 6) {
                            ForEach(1...12, id: \.self) { m in
                                let ym = String(format: "%d-%02d", y, m), on = elegidos.contains(ym), futuro = ym > String(Fecha.iso().prefix(7))
                                Button { if on { elegidos.remove(ym) } else { elegidos.insert(ym) }; url = nil } label: {
                                    Text(String(Fecha.nombreMes(m).prefix(3)) + (Movs.dias(ym).isEmpty ? "" : " •")).font(.subheadline).frame(maxWidth: .infinity, minHeight: 44)
                                        .background(on ? Tema.burdeos : Color.clear, in: .rect(cornerRadius: 12))
                                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(Tema.tintaSuave.opacity(0.3)))
                                        .foregroundStyle(on ? Color.white : Tema.tinta)
                                }.buttonStyle(.plain).disabled(futuro).opacity(futuro ? 0.35 : 1)
                                .accessibilityAddTraits(on ? .isSelected : [])
                            }
                        }
                    }
                } header: {
                    HStack { Text(L("inf_meses")); Spacer()
                        Button(L("inf_este_mes")) { elegidos = [String(Fecha.iso().prefix(7))]; url = nil }.font(.caption) }
                } footer: { Text(L("inf_meses_nota")) }
            }
            if !esencial {
            Section {
                // Agrupadas por las cuatro partes del informe, en el orden en que se imprimen
                ForEach(Array(InformeFin.partes.enumerated()), id: \.offset) { i, ks in
                    Text(L("inf_parte", i + 1) + " · " + L("inf_parte_\(i + 1)")).font(.footnote.weight(.semibold)).foregroundStyle(Tema.burdeos)
                    ForEach(ks.filter { InformeFin.secciones.contains($0) }, id: \.self) { k in
                        let (t, ay) = InformeFin.sec(k)
                        Toggle(isOn: Binding(get: { secs.contains(k) }, set: { if $0 { secs.insert(k) } else { secs.remove(k) }; url = nil })) {
                            VStack(alignment: .leading, spacing: 2) { Text(t).font(.subheadline.weight(.medium)); Text(ay).font(.caption).foregroundStyle(Tema.tintaSuave) }
                        }
                    }
                }
            } header: {
                HStack { Text(InformeFin.t("contenido")); Spacer()
                    Button(InformeFin.t("todo")) { secs = Set(InformeFin.secciones); url = nil }.font(.caption)
                    Text("·").foregroundStyle(Tema.tintaSuave)
                    Button(InformeFin.t("nada")) { secs = []; url = nil }.font(.caption) }
            } footer: { if secs.isEmpty { if porMeses && !elegidos.isEmpty { Text(L("inf_solo_mes")) } else { Text(InformeFin.t("eligeUna")).foregroundStyle(.red) } } }
            }
            Section {
                if let url {
                    ShareLink(item: url) { Label(L("lb_pdf_ok"), systemImage: "square.and.arrow.up").frame(maxWidth: .infinity) }
                        .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor)
                } else {
                    Button {
                        // Con meses elegidos y nada marcado, se descarga lo esencial del mes: resumen, balance y el día a día
                        let efectivas: Set<String> = secs.isEmpty && porMeses && !elegidos.isEmpty ? ["resumen", "balance", "dias"] : secs
                        armando = true; if !esencial && !secs.isEmpty { InformeFin.elegidas = secs }
                        Task { url = await InformeFin.pdf(anio: anio, secs: efectivas, meses: porMeses ? elegidos.sorted() : nil, esencial: esencial); armando = false }
                    } label: {
                        HStack { if armando { ProgressView() } else { Image(systemName: "arrow.down.circle") }
                            Text(InformeFin.t("descargar") + (esencial ? "" : " (" + InformeFin.t("nDeM", ["n": secs.count, "m": InformeFin.secciones.count]) + ")")) }
                        .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent).disabled((!esencial && secs.isEmpty && !(porMeses && !elegidos.isEmpty)) || (porMeses && elegidos.isEmpty) || armando)
                    // El resumen ejecutivo es un PDF aparte de dos páginas: el resumen y las finanzas mes a mes
                    Button {
                        armando = true
                        Task { url = await InformeFin.pdf(anio: anio, secs: [], meses: porMeses ? elegidos.sorted() : nil, resumen: true); armando = false }
                    } label: { Label(InformeFin.ej("resumen2"), systemImage: "arrow.down.circle").frame(maxWidth: .infinity) }
                    .buttonStyle(.bordered).disabled((porMeses && elegidos.isEmpty) || armando)
                }
            }
        }
        .onChange(of: anio) { url = nil }
        .fondoPapel()
        .navigationTitle(InformeFin.t("dlgTitulo")).navigationBarTitleDisplayMode(.inline)
    }
}

// MARK: - ¿Dónde recortar? (el mismo HTML que recortesInforme en la web y recortesHtml en Android)
@MainActor extension InformeFin {
    static func rc(_ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (textos["rc"] as? [String: Any])?[k] as? String ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
    private static let rcColores = ["#7A2E1F", "#2F5D7C", "#B07D2B", "#3E7A5A", "#6A4A7E", "#C0663A", "#4F6D7A", "#9AA0A6"]
    private struct RcCat { let k: String, n: String, v: Double, este: Double, prom: Double?, serie: [Double]; var dif: Double? { prom.map { este - $0 } } }
    private static func ymMenos(_ ym: String, _ n: Int) -> String {
        let a = Int(ym.prefix(4)) ?? 2000, m = Int(ym.suffix(2)) ?? 1, t = a * 12 + (m - 1) - n
        return String(format: "%04d-%02d", t / 12, t % 12 + 1)
    }
    private static func rcCambio(_ c: RcCat) -> String {
        guard let d = c.dif else { return "—" }
        let p = c.prom ?? 0
        if abs(d) < max(1, p * 0.05) { return "<small>\(esc(rc("igual")))</small>" }
        let pct = p > 0 ? " (\(d > 0 ? "+" : "−")\(Int((abs(d) / p * 100).rounded())) %)" : ""
        return "<span class=\"\(d > 0 ? "rc-sube" : "rc-baja")\">\(d > 0 ? "▲" : "▼") \(Plata.texto(abs(d)))\(pct)</span>"
    }
    private static func rcMini(_ c: RcCat, _ yms: [String], _ foco: String) -> String {
        let mx = max(1, c.serie.max() ?? 0)
        var h = "<span class=\"rc-mini\">"
        for (i, v) in c.serie.enumerated() {
            let alto = v > 0 ? Int(max(8, v / mx * 100).rounded()) : 0
            h += "<i class=\"\(yms[i] == foco ? "f" : "")\" style=\"height:\(alto)%\"></i>"
        }
        return h + "</span>"
    }
    static func recortesHtml(_ meses: [String], _ nomCat: (String, String) -> String) -> String {
        let gastos = meses.map { Recortes.gastos($0) }
        let totales = gastos.map { $0.values.reduce(0, +) }
        guard let fi = totales.lastIndex(where: { $0 > 0 }) else { return "" }
        let foco = meses[fi], fc = gastos[fi]
        var previos: [[String: Double]] = []
        for i in 1...12 where previos.count < 3 { let c = Recortes.gastos(ymMenos(foco, i)); if !c.isEmpty { previos.append(c) } }
        var tot: [String: Double] = [:]
        for c in gastos { for (k, v) in c { tot[k, default: 0] += v } }
        let cats: [RcCat] = tot.sorted { $0.value > $1.value }.map { kv in
            let prom: Double? = previos.isEmpty ? nil : previos.reduce(0) { $0 + ($1[kv.key] ?? 0) } / Double(previos.count)
            return RcCat(k: kv.key, n: nomCat("gas", kv.key), v: kv.value, este: fc[kv.key] ?? 0, prom: prom, serie: gastos.map { $0[kv.key] ?? 0 })
        }
        let sub = Array(cats.filter { c in guard let d = c.dif else { return false }; return d > 0 && d >= max(1, (c.prom ?? 0) * 0.1) }.sorted { ($0.dif ?? 0) > ($1.dif ?? 0) }.prefix(3))
        let m = nomMes(foco)
        let nombres = sub.map(\.n)
        let unidos = nombres.count <= 1 ? nombres.joined() : rc("y", ["a": nombres.dropLast().joined(separator: ", "), "b": nombres.last ?? ""])
        let intro: String
        switch previos.count {
        case 0: intro = rc("intro0", ["m": m])
        case 1: intro = rc("intro1", ["m": m])
        default: intro = rc("introN", ["m": m, "n": previos.count])
        }
        var h = "<p class=\"rc-i\">\(esc(intro + " " + rc("barras")))</p>"
        if !previos.isEmpty && !sub.isEmpty {
            let ahorro = sub.reduce(0) { $0 + ($1.dif ?? 0) }.rounded()
            h += "<div class=\"rc-c\"><p><b>\(esc(rc("mas", ["m": m, "c": unidos])))</b></p><p>\(esc(rc(sub.count > 1 ? "vuelve" : "vuelve1", ["v": Plata.texto(ahorro)])))</p></div>"
        } else {
            h += "<p class=\"rc-n\">\(esc(previos.isEmpty ? rc("sinPrev", ["m": m]) : rc("bien", ["m": m])))</p>"
        }
        h += "<table class=\"rc-t\"><thead><tr><th>\(esc(rc("cCat")))</th><th class=\"n\">\(esc(m))</th><th class=\"n\">\(esc(rc("cProm")))</th><th class=\"n\">\(esc(rc("cCambio")))</th><th class=\"rc-mm\">\(esc(rc("cMeses")))</th></tr></thead><tbody>"
        for c in cats.prefix(12) {
            let prom = c.prom.map { Plata.texto($0.rounded()) } ?? "—"
            h += "<tr><th>\(esc(c.n))<br><small>\(esc(rc("periodo", ["v": Plata.texto(c.v)])))</small></th><td class=\"n\">\(Plata.texto(c.este))</td><td class=\"n\">\(prom)</td><td class=\"n\">\(rcCambio(c))</td><td class=\"rc-mm\">\(rcMini(c, meses, foco))</td></tr>"
        }
        h += "</tbody></table>"
        if cats.count > 12 { h += "<p class=\"rc-ayuda\">\(esc(rc("masCats", ["n": cats.count - 12])))</p>" }
        let top = cats.prefix(7).map(\.k)
        func idx(_ k: String) -> Int { top.firstIndex(of: k) ?? 7 }
        let maxMes = max(1, totales.max() ?? 0), variosAnios = Set(meses.map { $0.prefix(4) }).count > 1
        h += "<div class=\"rc-anio\"><h3 class=\"sub-h\">\(esc(rc("franja")))</h3><p class=\"rc-ayuda\">\(esc(rc("franjaAyuda")))</p><div class=\"rc-fr\">"
        for (i, ym) in meses.enumerated() {
            let t = totales[i], etiqueta = mesCorto(ym) + (variosAnios ? " " + String(ym.dropFirst(2).prefix(2)) : "")
            h += "<div class=\"rc-m\(ym == foco ? " f" : "")\"><span>\(esc(etiqueta))</span><span class=\"rc-b\">"
            if t > 0 {
                let ancho = String(format: "%.1f", locale: Locale(identifier: "en_US_POSIX"), max(4, t / maxMes * 100))
                h += "<span style=\"width:\(ancho)%\">"
                for (k, v) in gastos[i].sorted(by: { idx($0.key) < idx($1.key) }) { h += "<i style=\"flex:\(Int(v.rounded()));background:\(rcColores[idx(k)])\"></i>" }
                h += "</span>"
            }
            h += "</span><b>\(t > 0 ? corto(t) : "—")</b></div>"
        }
        h += "</div><div class=\"leyenda rc-ley\">"
        for (i, c) in cats.prefix(7).enumerated() { h += "<span><i style=\"background:\(rcColores[i])\"></i>\(esc(c.n))</span>" }
        if cats.count > 7 { h += "<span><i style=\"background:\(rcColores[7])\"></i>\(esc(rc("otras")))</span>" }
        return h + "</div></div>"
    }
}
