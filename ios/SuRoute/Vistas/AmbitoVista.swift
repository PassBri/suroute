import SwiftUI

/// ¿De quién son estas finanzas? Solo yo, en pareja o en familia. Igual que la web (83-ambito.js) y Android (Ambito.kt).
/// Una persona anota por todos y marca de quién es cada movimiento (campo «q» del movimiento y del fijo: "yo", el id de
/// una persona o vacío = de todos). Los indicadores, el diagnóstico y el informe se calculan sobre el total, como siempre.
/// "fin#ambito" { modo: "personal" | "pareja" | "familia", miembros: [{ id, n }] }. Las personas no se borran al volver a
/// «Solo yo»: solo se ocultan. Con cuentas de una sola persona, las bandas dicen «finanzas sanas» en vez de «hogar sano».
@MainActor
enum Ambito {
    static let clave = "fin#ambito"
    static let modos = ["personal", "pareja", "familia"]
    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "ambito"), let d = try? Data(contentsOf: u),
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
    static var pares: [(String, String)] { (tx["pares"] as? [[String]] ?? []).compactMap { $0.count == 2 ? ($0[0], $0[1]) : nil } }

    struct Miembro: Identifiable, Hashable { var id: String; var n: String }
    struct Datos {
        var modo = "personal"; var miembros: [Miembro] = []
        /// Solo de una persona (también si eligió pareja o familia y aún no agregó a nadie).
        var personal: Bool { modo == "personal" || miembros.isEmpty }
        /// Las agregadas que se ven: en pareja, solo una.
        var visibles: [Miembro] { modo == "pareja" ? Array(miembros.prefix(1)) : miembros }
    }
    static func leer() -> Datos {
        guard let d = Fin.shared.valor(clave).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return Datos() }
        var x = Datos()
        if let m = o["modo"] as? String, modos.contains(m) { x.modo = m }
        x.miembros = (o["miembros"] as? [[String: Any]] ?? []).compactMap { m in
            guard let id = m["id"] as? String, let n = m["n"] as? String, !id.isEmpty, !n.isEmpty else { return nil }; return Miembro(id: id, n: String(n.prefix(40))) }
        return x
    }
    static func guardar(_ x: Datos) {
        let o: [String: Any] = ["modo": x.modo, "miembros": x.miembros.map { ["id": $0.id, "n": $0.n] }]
        if let d = try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(clave, s) }
    }
    /// «Yo» y las personas visibles (vacío si las cuentas son solo de una persona).
    static func personas() -> [Miembro] { let d = leer(); return d.personal ? [] : [Miembro(id: "yo", n: s("yo"))] + d.visibles }
    /// El nombre de quien es un movimiento (vacío = de todos).
    static func nombre(_ q: String) -> String {
        if q.isEmpty { return s("hogar") }
        if q == "yo" { return s("yo") }
        return leer().visibles.first { $0.id == q }?.n ?? s("hogar")
    }
    /// Los textos de las bandas: «hogar sano» con cuentas de varios; «finanzas sanas» con cuentas de una persona.
    static func txt(_ t: String) -> String { leer().personal ? pares.reduce(t) { $0.replacingOccurrences(of: $1.0, with: $1.1) } : t }
    /// Lo que entró y salió a nombre de cada uno en los días que cumplen [dia]: (nombre, entró, salió).
    static func reparto(_ dia: (String) -> Bool) -> [(String, Double, Double)] {
        let d = leer(); guard !d.personal else { return [] }
        let ids = ["", "yo"] + d.visibles.map(\.id)
        var ing = Array(repeating: 0.0, count: ids.count), sal = ing
        for f in Movs.dias("") where dia(f) && f <= Fecha.iso() {
            for m in Movs.del(f) { let i = ids.firstIndex(of: m.q) ?? 0; if m.t == "ing" { ing[i] += m.m } else { sal[i] += m.m } }
        }
        return ids.indices.filter { $0 > 0 || ing[$0] != 0 || sal[$0] != 0 }.map { (nombre(ids[$0]), ing[$0], sal[$0]) }
    }
    /// Para el informe en PDF: de quién son las cuentas y el reparto del periodo.
    static func informeHtml(_ dia: (String) -> Bool) -> String {
        let d = leer(); guard !d.personal, let i = modos.firstIndex(of: d.modo) else { return "" }
        let inf = l("informe"), nombres = ([s("yo")] + d.visibles.map(\.n)).joined(separator: ", ")
        let filas = reparto(dia).filter { $0.1 != 0 || $0.2 != 0 }
        var h = "<div class=\"amb-inf\"><p>\(TapasInforme.esc((i < inf.count ? inf[i] : "").replacingOccurrences(of: "{n}", with: nombres)))</p>"
        if !filas.isEmpty {
            h += "<table class=\"amb-rep\"><thead><tr><th>\(TapasInforme.esc(s("quien")))</th><th class=\"num\">\(TapasInforme.esc(s("entro")))</th><th class=\"num\">\(TapasInforme.esc(s("salio")))</th></tr></thead><tbody>"
            h += filas.map { "<tr><td>\(TapasInforme.esc($0.0))</td><td class=\"num\">\(Plata.texto($0.1.rounded()))</td><td class=\"num\">\(Plata.texto($0.2.rounded()))</td></tr>" }.joined() + "</tbody></table>"
        }
        return h + "</div>"
    }
    static func resumen() -> String {
        let d = leer(), r = l("resumen")
        if d.personal { return r.first ?? "" }
        let i = modos.firstIndex(of: d.modo) ?? 0
        return (i < r.count ? r[i] : "").replacingOccurrences(of: "{n}", with: ([s("yo")] + d.visibles.map(\.n)).joined(separator: ", "))
    }
}

/// Las bandas del Índice SuRoute con «finanzas sanas» o «hogar sano» según de quién sean las cuentas.
@MainActor func LB(_ clave: String) -> String { Ambito.txt(L(clave)) }

/// «¿De quién?» en el formulario y al cambiar un movimiento: De todos, Yo y cada persona.
struct QuienPicker: View {
    @Binding var q: String
    let personas: [Ambito.Miembro]
    var body: some View {
        Picker(Ambito.s("quien"), selection: $q) {
            Text(Ambito.s("hogar")).tag("")
            ForEach(personas) { Text($0.n).tag($0.id) }
        }
    }
}

struct AmbitoVista: View {
    @Environment(Almacen.self) private var a
    @State private var nombre = ""
    private func cambiar(_ f: (inout Ambito.Datos) -> Void) { var d = Ambito.leer(); f(&d); Ambito.guardar(d) }

    var body: some View {
        let _ = a.version
        let d = Ambito.leer(), modos = Ambito.l("modos"), desc = Ambito.l("modosD")
        List {
            Section { CintaFasesVista(fase: 0) }
            Section {
                Text(Ambito.s("d")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                ForEach(Array(Ambito.modos.enumerated()), id: \.offset) { i, k in
                    Button { cambiar { $0.modo = k } } label: {
                        HStack(alignment: .top, spacing: 12) {
                            Image(systemName: d.modo == k ? "largecircle.fill.circle" : "circle").foregroundStyle(d.modo == k ? Tema.burdeos : Tema.tintaSuave).font(.title3)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(i < modos.count ? modos[i] : k).font(.body.weight(.semibold)).foregroundStyle(Tema.tinta)
                                Text(i < desc.count ? desc[i] : "").font(.footnote).foregroundStyle(Tema.tintaSuave)
                            }
                        }.frame(maxWidth: .infinity, alignment: .leading).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(d.modo == k ? [.isSelected] : [])
                }
            }
            if d.modo != "personal" {
                Section {
                    ForEach([Ambito.Miembro(id: "yo", n: Ambito.s("yo"))] + d.visibles) { m in
                        HStack(spacing: 10) {
                            Text(String(m.n.prefix(1)).uppercased()).font(Tema.serif(.subheadline, .semibold)).foregroundStyle(Tema.burdeos)
                                .frame(width: 32, height: 32).background(Circle().fill(Tema.tintaSuave.opacity(0.12)))
                            Text(m.n)
                        }
                        .swipeActions { if m.id != "yo" { Button(Ambito.s("quitar", ["n": m.n]), role: .destructive) { cambiar { $0.miembros.removeAll { $0.id == m.id } } } } }
                        .contextMenu { if m.id != "yo" { Button(Ambito.s("quitar", ["n": m.n]), role: .destructive) { cambiar { $0.miembros.removeAll { $0.id == m.id } } } } }
                    }
                    if d.modo == "pareja" && !d.miembros.isEmpty {
                        Text(Ambito.s("pareja1")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    } else {
                        HStack {
                            TextField(Ambito.s("nombre"), text: $nombre).submitLabel(.done).onSubmit(agregar)
                            Button(Ambito.s("agregar"), systemImage: "plus.circle.fill", action: agregar).labelStyle(.iconOnly).font(.title2)
                                .disabled(nombre.trimmingCharacters(in: .whitespaces).isEmpty)
                        }
                    }
                } header: { Text(Ambito.s("miembrosT")) } footer: { Text(Ambito.s("miembrosD") + " " + Ambito.s("nota")) }
                if !d.miembros.isEmpty {
                    Section {
                        let ym = String(Fecha.iso().prefix(7)), l = Ambito.reparto { $0.hasPrefix(ym) }
                        if l.allSatisfy({ $0.1 == 0 && $0.2 == 0 }) { Text(Ambito.s("sinMovs")).foregroundStyle(Tema.tintaSuave) }
                        else {
                            ForEach(Array(l.enumerated()), id: \.offset) { _, x in
                                HStack {
                                    Text(x.0).fontWeight(.semibold); Spacer()
                                    VStack(alignment: .trailing, spacing: 2) {
                                        Text(Ambito.s("entro") + " " + Plata.texto(x.1.rounded())).monospacedDigit().foregroundStyle(Tema.ok)
                                        Text(Ambito.s("salio") + " " + Plata.texto(x.2.rounded())).monospacedDigit().font(.footnote).foregroundStyle(Tema.tintaSuave)
                                    }
                                }
                            }
                        }
                    } header: { Text(Ambito.s("repartoT")) } footer: { Text(Ambito.s("repartoD")) }
                }
            }
        }
        .fondoPapel()
        .navigationTitle(Ambito.s("t"))
        .navigationBarTitleDisplayMode(.inline)
    }
    private func agregar() {
        let n = String(nombre.trimmingCharacters(in: .whitespaces).prefix(40)); guard !n.isEmpty else { return }
        cambiar { d in if !(d.modo == "pareja" && !d.miembros.isEmpty) { d.miembros.append(Ambito.Miembro(id: "p" + String(Int(Date().timeIntervalSince1970 * 1000), radix: 36), n: n)) } }
        nombre = ""
    }
}
