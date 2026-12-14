import SwiftUI

/// Escudo de protección financiera. Igual que la web (79-escudo.js) y Android (Escudo.kt). Reglas fijas, sin IA.
/// Libros: Ascenso financiero («Protección financiera», «Prevención de estafas») y Cima financiera («Primeros auxilios»).
///  · 14 protecciones en 5 capas; tres se miden con las cifras (fondo ≥ 3 meses, cuotas ≤ 30 %, nada sobre la usura).
///  · Mapa de riesgos, continuidad de ingresos con plan B, detector de estafas y primeros auxilios (plan de 4 semanas).
///  · "fin#escudo" { items: { clave: "si" | "no" | "na" }, planB } y "fin#auxilios" [índices hechos].
@MainActor
enum Escudo {
    static let clave = "fin#escudo", aux = "fin#auxilios"
    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "escudo"), let d = try? Data(contentsOf: u),
               let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] { return o }
        }
        return [:]
    }()
    static func s(_ k: String, _ v: [String: Any] = [:]) -> String {
        var r = tx[k] as? String ?? k
        for (a, b) in v { r = r.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return r
    }
    static func l(_ k: String) -> [String] { tx[k] as? [String] ?? [] }
    static func par(_ g: String, _ k: String) -> (String, String) { let a = (tx[g] as? [String: [String]])?[k] ?? [k, ""]; return (a[0], a.count > 1 ? a[1] : "") }
    static func capa(_ k: String) -> String { (tx["capas"] as? [String: String])?[k] ?? k }
    struct Def { let k, capa: String; let auto, puedeNa: Bool }
    static var lista: [Def] { (tx["lista"] as? [[Any]] ?? []).compactMap { a in
        guard a.count == 4, let k = a[0] as? String, let c = a[1] as? String else { return nil }
        return Def(k: k, capa: c, auto: (a[2] as? Bool) ?? false, puedeNa: (a[3] as? Bool) ?? false) } }

    private static func json() -> [String: Any] {
        guard let d = Fin.shared.valor(clave).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return [:] }
        return o
    }
    static var marcas: [String: String] { json()["items"] as? [String: String] ?? [:] }
    static var planB: String { json()["planB"] as? String ?? "" }
    static func guardar(_ items: [String: String], _ planB: String) {
        if let d = try? JSONSerialization.data(withJSONObject: ["items": items, "planB": planB], options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(clave, s) }
    }
    static var auxilios: [Int] {
        guard let d = Fin.shared.valor(aux).data(using: .utf8), let a = try? JSONSerialization.jsonObject(with: d) as? [NSNumber] else { return [] }
        return a.map(\.intValue)
    }
    static func guardarAux(_ l: [Int]) { Fin.shared.guardar(aux, "[" + l.sorted().map(String.init).joined(separator: ",") + "]") }

    struct Item: Identifiable { let k, capa: String; let auto, puedeNa: Bool; let v: String?; var id: String { k } }
    struct Estado { let items: [Item]; let pct, cuentan: Int; let riesgos: [(String, String)]; let hay: Bool; let cob: Double?; let gastosMin: Double; let crisis: Bool }

    static func estado(_ a: Almacen) -> Estado {
        let r = SaludFin.de(a, anio: nil), hay = r.ing > 0
        func ind(_ k: String) -> IndLibro.Ind? { r.indLibro.first { $0.k == k } }
        let cob = ind("cobertura")?.v, carga = ind("carga")?.v, costo = ind("costo")?.color, margen = ind("margen")?.color
        var auto: [String: String?] = [:]
        auto["fondo"] = (!hay || cob == nil) ? nil : cob! >= 3 ? "si" : cob! >= 1 ? "parcial" : "no"
        auto["carga"] = (!hay || carga == nil) ? nil : carga! <= 0.3 ? "si" : "no"
        auto["usura"] = (!hay || costo == nil) ? nil : costo != "rojo" ? "si" : "no"
        let m = marcas
        let items = lista.map { d in Item(k: d.k, capa: d.capa, auto: d.auto, puedeNa: d.puedeNa, v: d.auto ? (auto[d.k] ?? nil) : (m[d.k] ?? "")) }
        let cuentan = items.filter { $0.v != "na" && !($0.auto && $0.v == nil) }
        let pts = cuentan.reduce(0.0) { $0 + ($1.v == "si" ? 1 : $1.v == "parcial" ? 0.5 : 0) }
        let pct = cuentan.isEmpty ? 0 : Int((pts / Double(cuentan.count) * 100).rounded())
        func v(_ k: String) -> String? { items.first { $0.k == k }?.v }
        let ings = (r.det?.cats ?? [:]).filter { $0.key.hasPrefix("ing:") }.map(\.value)
        let mayor = hay && !ings.isEmpty ? (ings.max() ?? 0) / r.ing : 0
        var R: [(String, String)] = []
        if hay, let c = cob, c < 1 { R.append(("sinfondo", "alto")) }
        if margen == "rojo" { R.append(("deficit", "alto")) }
        if costo == "rojo" { R.append(("usura", "alto")) }
        if let c = carga { if c > 0.35 { R.append(("carga", "alto")) } else if c > 0.3 { R.append(("carga", "medio")) } }
        if mayor >= 0.9 { R.append(("unafuente", "medio")) }
        if v("salud") == "no" { R.append(("salud", "alto")) }
        if v("vida") == "no" { R.append(("vida", "medio")) }
        if v("bienes") == "no" { R.append(("bienes", "medio")) }
        if ["dospasos", "alertas", "claves"].contains(where: { v($0) == "no" }) { R.append(("digital", "medio")) }
        let riesgos = R.filter { $0.1 == "alto" } + R.filter { $0.1 == "medio" }
        return Estado(items: items, pct: pct, cuentan: cuentan.count, riesgos: riesgos, hay: hay, cob: cob, gastosMin: r.gastosMin,
                      crisis: riesgos.contains { $0.0 == "deficit" || $0.0 == "sinfondo" })
    }
}

struct EscudoVista: View {
    @Environment(Almacen.self) private var a
    @State private var plan: String? = nil
    @State private var senales: Set<Int> = []
    @State private var auxAbierto: Bool? = nil
    private let verde = Color(red: 0.18, green: 0.49, blue: 0.31), ambar = Color(red: 0.60, green: 0.42, blue: 0.05), rojo = Color(red: 0.70, green: 0.15, blue: 0.12)

    var body: some View {
        let _ = a.version
        let e = Escudo.estado(a), marcas = Escudo.marcas
        List {
            Section { CintaFasesVista(fase: 1) }
            Section { Text(Escudo.s("d")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            Section {
                HStack(spacing: 14) {
                    ZStack {
                        Circle().stroke(Tema.tintaSuave.opacity(0.2), lineWidth: 7)
                        Circle().trim(from: 0, to: CGFloat(e.pct) / 100).stroke(Tema.oro, style: StrokeStyle(lineWidth: 7, lineCap: .round)).rotationEffect(.degrees(-90))
                        Text("\(e.pct) %").font(.headline.bold()).foregroundStyle(Tema.burdeos).monospacedDigit()
                    }.frame(width: 76, height: 76)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(Escudo.s(e.pct < 40 ? "b0" : e.pct < 75 ? "b1" : "b2")).font(.subheadline.weight(.semibold))
                        Text(Escudo.s("escD")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                }.padding(.vertical, 4)
            } header: { Text(Escudo.s("escT")) }
            ForEach(Escudo.l("orden"), id: \.self) { capa in
                Section(Escudo.capa(capa)) {
                    ForEach(e.items.filter { $0.capa == capa }) { x in fila(x, marcas) }
                }
            }
            Section { Text(Escudo.s("ref")).font(.caption2).foregroundStyle(Tema.tintaSuave) }
            Section(Escudo.s("mapaT")) {
                Text(Escudo.s("mapaD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                if e.riesgos.isEmpty { Text(Escudo.s("sinRiesgos")).font(.subheadline) }
                ForEach(e.riesgos, id: \.0) { k, n in
                    let (tit, acc) = Escudo.par("riesgos", k)
                    HStack(alignment: .top, spacing: 8) {
                        HStack(spacing: 4) { Circle().fill(n == "alto" ? rojo : Color(red: 0.79, green: 0.54, blue: 0.07)).frame(width: 8, height: 8); Text(Escudo.s(n)).font(.caption2) }
                            .padding(.horizontal, 8).padding(.vertical, 3).background(Capsule().fill(Tema.tintaSuave.opacity(0.12)))
                        VStack(alignment: .leading, spacing: 2) { Text(tit).font(.subheadline.weight(.semibold)); Text(acc).font(.caption).foregroundStyle(Tema.tintaSuave) }
                    }
                }
            }
            Section(Escudo.s("contT")) {
                let meses = e.cob.map { $0 < 1 ? Escudo.s("menosMes") : Escudo.s("meses", ["n": $0.formatted(.number.precision(.fractionLength(0...1)))]) }
                Text(e.hay && meses != nil ? Escudo.s("contD", ["m": meses!, "g": Plata.texto(e.gastosMin.rounded())]) : Escudo.s("contSin")).font(.subheadline)
                VStack(alignment: .leading, spacing: 6) {
                    Text(Escudo.s("planB")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    TextField(Escudo.s("planBPh"), text: Binding(get: { plan ?? Escudo.planB }, set: { plan = String($0.prefix(400)) }), axis: .vertical).lineLimit(2...5)
                }
                Button(Escudo.s("guardar")) { Escudo.guardar(marcas, (plan ?? Escudo.planB).trimmingCharacters(in: .whitespacesAndNewlines)); plan = nil }
                    .disabled((plan ?? Escudo.planB) == Escudo.planB)
            }
            Section(Escudo.s("estT")) {
                Text(Escudo.s("estD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                ForEach(Array(Escudo.l("senales").enumerated()), id: \.offset) { i, s in
                    Toggle(isOn: Binding(get: { senales.contains(i) }, set: { if $0 { senales.insert(i) } else { senales.remove(i) } })) { Text(s).font(.subheadline) }
                        .toggleStyle(CasillaEstilo())
                }
                let n = senales.count
                Text(n == 0 ? Escudo.s("estOk") : n == 1 ? Escudo.s("estUna") : Escudo.s("estAlerta", ["n": n])).font(.subheadline.weight(.semibold)).foregroundStyle(n > 0 ? Tema.burdeos : .primary)
            }
            Section {
                let hechos = Escudo.auxilios, aux = Escudo.l("aux")
                DisclosureGroup(isExpanded: Binding(get: { auxAbierto ?? e.crisis }, set: { auxAbierto = $0 })) {
                    Text(Escudo.s("auxD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    ForEach(Array(Escudo.l("semanas").enumerated()), id: \.offset) { s, nombre in
                        Text(nombre).font(.subheadline.weight(.semibold)).padding(.top, 6)
                        ForEach(s * 4 ..< s * 4 + 4, id: \.self) { i in
                            Toggle(isOn: Binding(get: { hechos.contains(i) }, set: { si in Escudo.guardarAux(hechos.filter { $0 != i } + (si ? [i] : [])) })) {
                                Text(i < aux.count ? aux[i] : "").font(.subheadline)
                            }.toggleStyle(CasillaEstilo())
                        }
                    }
                    Text(Escudo.s("auxNota") + " " + Escudo.s("auxRef")).font(.caption2).foregroundStyle(Tema.tintaSuave)
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(Escudo.s("auxT")).font(.headline)
                        Text(Escudo.s("auxHechos", ["n": hechos.count])).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                }
            }
        }
        .fondoPapel()
        .navigationTitle(L("escudo_titulo"))
    }

    @ViewBuilder private func fila(_ x: Escudo.Item, _ marcas: [String: String]) -> some View {
        let (tit, por) = Escudo.par("items", x.k)
        VStack(alignment: .leading, spacing: 6) {
            Text(tit).font(.subheadline.weight(.semibold))
            Text(por).font(.caption).foregroundStyle(Tema.tintaSuave)
            if x.auto {
                let (txt, col): (String, Color) = x.v == nil ? (Escudo.s("sinDatos"), Tema.tintaSuave)
                    : x.v == "si" ? (Escudo.s("si") + " · " + Escudo.s("auto"), verde)
                    : x.v == "parcial" ? (Escudo.s("parcial") + " · " + Escudo.s("auto"), ambar) : (Escudo.s("no") + " · " + Escudo.s("auto"), rojo)
                Text(txt).font(.caption.weight(.semibold)).foregroundStyle(col)
            } else {
                Picker(tit, selection: Binding(get: { x.v ?? "" }, set: { nuevo in
                    var m = marcas; if nuevo.isEmpty { m.removeValue(forKey: x.k) } else { m[x.k] = nuevo }
                    Escudo.guardar(m, Escudo.planB)
                })) {
                    Text(Escudo.s("si")).tag("si"); Text(Escudo.s("no")).tag("no")
                    if x.puedeNa { Text(Escudo.s("na")).tag("na") }
                }.pickerStyle(.segmented).labelsHidden()
            }
        }.padding(.vertical, 4)
    }
}

/// Una casilla de verificación (como en Android y la web), para listas que se marcan.
struct CasillaEstilo: ToggleStyle {
    func makeBody(configuration: Configuration) -> some View {
        Button { configuration.isOn.toggle() } label: {
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: configuration.isOn ? "checkmark.square.fill" : "square").foregroundStyle(configuration.isOn ? Tema.burdeos : Tema.tintaSuave)
                configuration.label.foregroundStyle(.primary).multilineTextAlignment(.leading)
                Spacer(minLength: 0)
            }.contentShape(Rectangle())
        }.buttonStyle(.plain)
        .accessibilityAddTraits(configuration.isOn ? [.isSelected] : [])
    }
}
