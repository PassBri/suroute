import SwiftUI

/// La montaña del desarrollo financiero (libro Ascenso financiero): los 8 niveles, ¿dónde estás? Igual que la web
/// (77-montana-fin.js) y Android (MontanaFin.kt). Reglas fijas, sin IA:
///  · El nivel se mide con el Índice de Salud Financiera SuRoute y los 10 indicadores del libro Cima financiera.
///  · Se sostiene dos trimestres: "fin#niveles" { "2026-T4": 3, … }. Bajar es inmediato; subir se confirma con el trimestre anterior.
///  · Los niveles 7 y 8 piden algo que las cifras no ven: la persona lo marca en "fin#montana" { fuentes3, legado }.
@MainActor
enum MontanaFin {
    static let clave = "fin#niveles", decl = "fin#montana"
    private static func json(_ k: String) -> [String: Any] {
        guard let d = Fin.shared.valor(k).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return [:] }
        return o
    }
    static func historia() -> [String: Int] { json(clave).compactMapValues { ($0 as? NSNumber)?.intValue } }
    static func declarado(_ k: String) -> Bool { (json(decl)[k] as? Bool) ?? false }
    static func guardar(_ k: String, _ o: [String: Any]) {
        if let d = try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(k, s) }
    }
    static func trimestre(_ d: Date = Date()) -> String { let c = Fecha.cal.dateComponents([.year, .month], from: d); return "\(c.year!)-T\((c.month! - 1) / 3 + 1)" }
    static func anterior(_ t: String) -> String { let p = t.components(separatedBy: "-T").compactMap { Int($0) }; return p[1] > 1 ? "\(p[0])-T\(p[1] - 1)" : "\(p[0] - 1)-T4" }

    /// Los criterios de entrada de los niveles 2 a 8: (clave del texto, se cumple; nil = solo informativo).
    static func criterios(_ r: SaludFin.Resultado) -> [Int: [(String, Bool?)]] {
        func ind(_ k: String) -> IndLibro.Ind? { r.indLibro.first { $0.k == k } }
        func v(_ k: String) -> Double { ind(k)?.v ?? 0 }
        func col(_ k: String) -> String? { ind(k)?.color }
        func noRojo(_ k: String) -> Bool { col(k) != nil && col(k) != "rojo" }
        let isf = r.isf ?? 0, cob = v("cobertura"), carga = v("carga"), aut = v("autonomia")
        let patSin = r.neto - r.bienesUso, m12 = r.gastosMin * 12
        let registro = Movs.dias("").contains { $0.hasPrefix(String(Fecha.iso().prefix(7))) }
        return [
            2: [("c2a", isf >= 40), ("c2b", noRojo("margen")), ("c2c", noRojo("ahorro")), ("c2d", noRojo("carga")), ("c2e", noRojo("costo") || v("costo") == 0)],
            3: [("c3a", isf >= 55 && r.alarmas.isEmpty), ("c3b", cob >= 1), ("c3c", col("costo") == "verde"), ("c3d", r.neto >= 0), ("c3e", registro)],
            4: [("c4a", isf >= 70 && r.banda == "verde"), ("c4b", cob >= 3), ("c4c", carga <= 0.2), ("c4d", col("patrimonio") == "verde"), ("c4e", col("ahorro") == "verde"), ("c4f", aut > 0)],
            5: [("c5a", isf >= 80), ("c5b", cob >= 6), ("c5c", carga <= 0.2), ("c5d", m12 > 0 && patSin >= m12), ("c5e", aut >= 0.25), ("c5f", col("productivos") == "verde")],
            6: [("c6a", isf >= 90), ("c6b", cob >= 6), ("c6c", carga <= 0.1), ("c6d", m12 > 0 && patSin >= m12), ("c6e", aut >= 1)],
            7: [("c7a", nil), ("c7b", r.gastoMes > 0 && r.ingPasivoMes >= r.gastoMes), ("c7c", declarado("fuentes3"))],
            8: [("c8a", isf >= 90), ("c8b", cob >= 6), ("c8c", aut >= 1), ("c8d", declarado("legado"))],
        ]
    }
    struct Nivel { let n, calc: Int; let confirmado: Bool; let sig: Int; let criterios: [(String, Bool?)] }
    static func calcular(_ r: SaludFin.Resultado) -> Nivel? {
        guard r.isf != nil, !r.indLibro.isEmpty else { return nil }
        let c = criterios(r); func ok(_ n: Int) -> Bool { (c[n] ?? []).allSatisfy { $0.1 != false } }
        var calc = 1
        for k in 2...6 { if ok(k) { calc = k } else { break } }
        if calc == 6 && ok(7) { calc = 7 }
        if calc >= 6 && ok(8) {
            // Trascendencia: Índice de 90 sostenido ocho trimestres
            let h = historia(); var t = trimestre(), seguidos = 0
            for _ in 0..<8 { t = anterior(t); if (h[t] ?? 0) >= 6 { seguidos += 1 } else { break } }
            if seguidos >= 7 { calc = 8 }
        }
        let prev = historia()[anterior(trimestre())]
        let n = prev.map { min(calc, $0) } ?? calc, sig = min(8, n + 1)
        return Nivel(n: n, calc: calc, confirmado: calc == 1 || (prev.map { $0 >= calc } ?? false), sig: sig, criterios: n < 8 ? (c[sig] ?? []) : [])
    }
    /// Guarda el nivel de este trimestre (para la regla de los dos trimestres).
    static func registrar(_ calc: Int) {
        var h: [String: Any] = json(clave); let t = trimestre()
        if (h[t] as? NSNumber)?.intValue != calc { h[t] = calc; guardar(clave, h) }
    }
    /// Los roles económicos: cómo entran tus ingresos (la segunda dimensión del mapa).
    static func roles(_ r: SaludFin.Resultado) -> [String] {
        guard r.ing > 0, let c = r.det?.cats else { return ["rolSin"] }
        func p(_ k: String) -> Double { (c["ing:\(k)"] ?? 0) / r.ing }
        var out: [String] = []
        if p("trabajo") >= 0.1 { out.append("rolEmp") }
        if p("honorarios") >= 0.1 { out.append("rolInd") }
        if p("negocio") + p("ventas") >= 0.1 { out.append("rolEmpr") }
        if p("pasivo") >= 0.1 { out.append("rolInv") }
        return out.isEmpty ? ["rolMixto"] : out
    }
    /// El nivel en el informe PDF.
    static func informe(_ r: SaludFin.Resultado) -> String {
        guard let m = calcular(r) else { return "" }
        let t = IndLibro.t, esc = TapasInforme.esc
        var h = "<h3 class=\"sub-h\">\(esc(t("mtInfT").replacingOccurrences(of: "{n}", with: "\(m.n)").replacingOccurrences(of: "{x}", with: t("n\(m.n)"))))</h3>"
        h += "<p class=\"isf-f\">\(esc(t("l\(m.n)"))) · \(esc(t("s\(m.n)"))). \(esc(t(m.confirmado ? "mtInfConf" : "mtInfProv"))) "
        h += esc(t("mtRoles").replacingOccurrences(of: "{x}", with: roles(r).map { t($0) }.joined(separator: " + "))) + "</p>"
        if m.n < 8 {
            h += "<p class=\"isf-f\"><b>\(esc(t("mtPara").replacingOccurrences(of: "{n}", with: "\(m.sig)").replacingOccurrences(of: "{x}", with: t("n\(m.sig)")).replacingOccurrences(of: "{l}", with: t("l\(m.sig)").lowercased()))):</b> "
            h += m.criterios.map { ($0.1 == false ? "☐ " : "☑ ") + esc(t($0.0)) }.joined(separator: " · ") + "</p>"
        }
        return h
    }
}

private let verdeS = Color(red: 0.18, green: 0.49, blue: 0.31), amarilloS = Color(red: 0.79, green: 0.54, blue: 0.07), rojoS = Color(red: 0.70, green: 0.15, blue: 0.12)

/// Los diez signos vitales del libro Cima financiera, con su semáforo.
struct SemaforoLibro: View {
    let r: SaludFin.Resultado
    var body: some View {
        let cols = [GridItem(.adaptive(minimum: 130), spacing: 4, alignment: .leading)]
        LazyVGrid(columns: cols, alignment: .leading, spacing: 4) {
            ForEach(r.indLibro, id: \.k) { x in
                HStack(spacing: 5) {
                    Circle().fill(x.color == "verde" ? verdeS : x.color == "amarillo" ? amarilloS : x.color == "rojo" ? rojoS : Tema.linea).frame(width: 8, height: 8)
                    Text(IndLibro.t("i_\(x.k)")).font(.caption2).lineLimit(1)
                }
                .padding(.horizontal, 8).padding(.vertical, 3)
                .background(Tema.hoja2, in: Capsule())
                .accessibilityElement(children: .combine)
                .accessibilityValue(Text(IndLibro.valor(x)))
            }
        }
        .padding(.top, 4)
    }
}

/// La tarjeta «Tu lugar en la montaña» (Salud financiera, últimos 12 meses).
struct MontanaVista: View {
    @Environment(Almacen.self) private var a
    let r: SaludFin.Resultado
    var body: some View {
        let _ = a.version
        if let m = MontanaFin.calcular(r) {
            let t = IndLibro.t
            VStack(alignment: .leading, spacing: 10) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(t("mtTit")).font(.caption).foregroundStyle(Tema.tintaSuave)
                        Text(t("mtNivel").replacingOccurrences(of: "{n}", with: "\(m.n)").replacingOccurrences(of: "{x}", with: t("n\(m.n)"))).font(Tema.serif(.title3, .semibold)).foregroundStyle(Tema.burdeos)
                        Text(t("mtDesc").replacingOccurrences(of: "{l}", with: t("l\(m.n)")).replacingOccurrences(of: "{s}", with: t("s\(m.n)")).replacingOccurrences(of: "{r}", with: t("r\(m.n)").lowercased()))
                            .font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    Spacer()
                    Text(t(m.confirmado ? "mtConf" : "mtProv")).font(.caption.weight(.semibold)).padding(.horizontal, 10).padding(.vertical, 4)
                        .background(m.confirmado ? verdeS.opacity(0.15) : Tema.oroSuave, in: Capsule()).foregroundStyle(m.confirmado ? verdeS : Tema.tinta)
                }
                HStack(spacing: 2) {
                    ForEach(1...8, id: \.self) { k in
                        VStack(spacing: 3) {
                            Text("\(k)").font(.caption.weight(.bold)).frame(width: 26, height: 26)
                                .background(k == m.n ? Tema.burdeos : k < m.n ? Tema.oroSuave : Tema.hoja2, in: Circle())
                                .foregroundStyle(k == m.n ? Tema.sobreColor : Tema.tintaSuave)
                            Text(t("l\(k)")).font(.system(size: 9)).multilineTextAlignment(.center).lineLimit(2).foregroundStyle(k == m.n ? Tema.tinta : Tema.tintaSuave)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
                Text(t("mtRoles").replacingOccurrences(of: "{x}", with: MontanaFin.roles(r).map { t($0) }.joined(separator: " + "))).font(.subheadline)
                if m.calc > m.n { Text(t("mtNotaSube").replacingOccurrences(of: "{n}", with: "\(m.calc)").replacingOccurrences(of: "{x}", with: t("n\(m.calc)"))).font(.caption).foregroundStyle(Tema.tintaSuave) }
                else if !m.confirmado { Text(t("mtNotaProv")).font(.caption).foregroundStyle(Tema.tintaSuave) }
                if m.n < 8 {
                    Text(t("mtPara").replacingOccurrences(of: "{n}", with: "\(m.sig)").replacingOccurrences(of: "{x}", with: t("n\(m.sig)")).replacingOccurrences(of: "{l}", with: t("l\(m.sig)").lowercased()))
                        .font(.subheadline.weight(.semibold))
                    ForEach(Array(m.criterios.enumerated()), id: \.offset) { _, c in
                        Label { Text(t(c.0)).font(.caption).foregroundStyle(c.1 == false ? Tema.tinta : Tema.tintaSuave) }
                            icon: { Image(systemName: c.1 == false ? "circle" : "checkmark").foregroundStyle(c.1 == false ? Tema.tintaSuave : verdeS) }
                    }
                } else { Text(t("mtCordillera")).font(.subheadline) }
                if m.n >= 6 {
                    ForEach(["fuentes3", "legado"], id: \.self) { k in
                        Toggle(t(k == "fuentes3" ? "mtDecl1" : "mtDecl2"), isOn: Binding(get: { MontanaFin.declarado(k) }, set: { v in
                            var o: [String: Any] = ["fuentes3": MontanaFin.declarado("fuentes3"), "legado": MontanaFin.declarado("legado")]; o[k] = v
                            MontanaFin.guardar(MontanaFin.decl, o) })).font(.caption)
                    }
                }
                Text(t("mtRef")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            }
            .padding(.vertical, 4)
            .onAppear { MontanaFin.registrar(m.calc) }
        }
    }
}
