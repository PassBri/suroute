import SwiftUI

/// Tu camino de ingresos (libro Camino financiero). Igual que la web (81-ingresos.js) y Android (Ingresos.kt).
/// Reglas fijas, sin IA: el valor de tu hora (ingreso de trabajo al mes ÷ horas al mes), el inventario de habilidades,
/// el mapa de ingresos, los tres caminos para un micronegocio y el plan de 90 días para aumentar los ingresos.
/// "fin#ingresos" { horas, meta, inv: [[3], [3], [3]], tipo (0–2 o -1), idea, plan: [índices] }.
@MainActor
enum Ingresos {
    static let clave = "fin#ingresos"
    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "ingresos"), let d = try? Data(contentsOf: u),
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
    static func ll(_ k: String) -> [[String]] { tx[k] as? [[String]] ?? [] }

    struct Datos { var horas = 48.0, meta = 0.0; var inv: [[String]] = []; var tipo = -1; var idea = ""; var plan: [Int] = [] }
    static func leer() -> Datos {
        guard let d = Fin.shared.valor(clave).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return Datos() }
        var x = Datos()
        if let h = (o["horas"] as? NSNumber)?.doubleValue, h > 0 { x.horas = h }
        x.meta = (o["meta"] as? NSNumber)?.doubleValue ?? 0
        x.inv = o["inv"] as? [[String]] ?? []
        x.tipo = (o["tipo"] as? NSNumber)?.intValue ?? -1
        x.idea = o["idea"] as? String ?? ""
        x.plan = (o["plan"] as? [NSNumber])?.map(\.intValue) ?? []
        return x
    }
    static func guardar(_ x: Datos) {
        let o: [String: Any] = ["horas": x.horas, "meta": x.meta, "inv": x.inv, "tipo": x.tipo, "idea": x.idea, "plan": x.plan.sorted()]
        if let d = try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(clave, s) }
    }
    struct Fuente: Identifiable { let c: String; let m: Double; var id: String { c } }
    struct Estado { let d: Datos; let cats: [Fuente]; let total, trabajo, horasMes, vh: Double }
    static func estado(_ a: Almacen) -> Estado {
        let d = leer(), r = SaludFin.de(a, anio: nil), n = max(1, r.det?.meses ?? 1)
        let cats = (r.det?.cats ?? [:]).filter { $0.key.hasPrefix("ing:") && $0.value > 0 }.map { Fuente(c: String($0.key.dropFirst(4)), m: $0.value / n) }.sorted { $0.m > $1.m }
        let total = cats.reduce(0) { $0 + $1.m }, trabajo = cats.filter { $0.c != "pasivo" }.reduce(0) { $0 + $1.m }
        let horasMes = d.horas * 52 / 12
        return Estado(d: d, cats: cats, total: total, trabajo: trabajo, horasMes: horasMes, vh: horasMes > 0 && trabajo > 0 ? trabajo / horasMes : 0)
    }
}

struct IngresosVista: View {
    @Environment(Almacen.self) private var a
    @State private var horas = ""
    @State private var meta = ""
    @State private var inv: [[String]] = Array(repeating: Array(repeating: "", count: 3), count: 3)
    @State private var idea = ""
    @State private var cargado = false

    private func cambiar(_ f: (inout Ingresos.Datos) -> Void) { var d = Ingresos.leer(); f(&d); Ingresos.guardar(d) }

    var body: some View {
        let _ = a.version
        let e = Ingresos.estado(a), d = e.d
        List {
            Section { CintaFasesVista(fase: 3) }
            Section { Text(Ingresos.s("d")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            Section(Ingresos.s("vhT")) {
                Text(Ingresos.s("vhD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                LabeledContent(Ingresos.s("vhHoras")) {
                    TextField("48", text: $horas).keyboardType(.decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                        .onChange(of: horas) { _, v in if let h = Double(v.replacingOccurrences(of: ",", with: ".")), (1...120).contains(h) { cambiar { $0.horas = h } } }
                }
                LabeledContent(Ingresos.s("vhMeta")) {
                    CampoPlata(titulo: Plata.texto(25000), texto: $meta).multilineTextAlignment(.trailing)
                        .onChange(of: meta) { _, v in cambiar { $0.meta = abs(Plata.leer(v)) } }
                }
                if e.trabajo > 0 {
                    Text(Ingresos.s("vhIng", ["x": Plata.texto(e.trabajo.rounded())])).font(.caption).foregroundStyle(Tema.tintaSuave)
                    Text(Ingresos.s("vhRes", ["v": Plata.texto(e.vh.rounded())])).font(.title3.weight(.semibold)).foregroundStyle(Tema.burdeos)
                    if d.meta > 0 && e.horasMes > 0 {
                        let m = d.meta * e.horasMes
                        Text(Ingresos.s("vhMetaRes", ["v": Plata.texto(d.meta.rounded()), "m": Plata.texto(m.rounded()), "d": Plata.texto(max(0, m - e.trabajo).rounded())])).font(.subheadline.weight(.semibold))
                        Text(Ingresos.s("vhPor")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                } else { Text(Ingresos.s("vhSin")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            }
            Section(Ingresos.s("mapaT")) {
                Text(Ingresos.s("mapaD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                if e.cats.isEmpty { Text(Ingresos.s("mapaSin")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
                ForEach(e.cats) { x in
                    let pct = x.m / e.total
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            VStack(alignment: .leading, spacing: 1) {
                                Text(TipoMov.ing.nombreCat(x.c)).font(.subheadline.weight(.semibold))
                                Text(Ingresos.s(x.c == "pasivo" ? "pasivo" : "activo")).font(.caption2).foregroundStyle(Tema.tintaSuave)
                            }
                            Spacer()
                            VStack(alignment: .trailing, spacing: 1) {
                                Text(Plata.texto(x.m.rounded())).font(.subheadline.weight(.semibold).monospacedDigit())
                                Text("\(Int((pct * 100).rounded())) %").font(.caption2).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                        Avance(valor: pct, color: x.c == "pasivo" ? Tema.ok : Tema.oro)
                    }
                }
                if let f = e.cats.first, f.m / e.total >= 0.9 { Text(Ingresos.s("mapaUna")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos) }
            }
            Section(Ingresos.s("invT")) {
                Text(Ingresos.s("invD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                let pre = Ingresos.ll("preguntas")
                ForEach(Array(Ingresos.l("grupos").enumerated()), id: \.offset) { i, g in
                    Text(g).font(.subheadline.weight(.semibold)).padding(.top, 4)
                    ForEach(Array((i < pre.count ? pre[i] : []).enumerated()), id: \.offset) { j, q in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(q).font(.caption).foregroundStyle(Tema.tintaSuave)
                            TextField("", text: Binding(get: { inv[i][j] }, set: { v in inv[i][j] = String(v.prefix(300)); let copia = inv; cambiar { $0.inv = copia } }), axis: .vertical).lineLimit(1...4)
                        }
                    }
                }
            }
            Section(Ingresos.s("negT")) {
                Text(Ingresos.s("negD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                ForEach(Array(Ingresos.ll("neg").enumerated()), id: \.offset) { i, n in
                    Button { cambiar { $0.tipo = $0.tipo == i ? -1 : i } } label: {
                        HStack(alignment: .top, spacing: 10) {
                            Image(systemName: d.tipo == i ? "largecircle.fill.circle" : "circle").foregroundStyle(d.tipo == i ? Tema.burdeos : Tema.tintaSuave)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(n.count > 0 ? n[0] : "").font(.subheadline.weight(.semibold)).foregroundStyle(.primary)
                                Text(n.count > 1 ? n[1] : "").font(.caption).foregroundStyle(.primary)
                                Text(n.count > 2 ? n[2] : "").font(.caption).foregroundStyle(Tema.tintaSuave)
                            }
                            Spacer(minLength: 0)
                        }.contentShape(Rectangle())
                    }.buttonStyle(.plain).accessibilityAddTraits(d.tipo == i ? [.isSelected] : [])
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(Ingresos.s("idea")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    TextField(Ingresos.s("ideaPh"), text: $idea, axis: .vertical).lineLimit(2...5)
                }
                Button(Ingresos.s("guardar")) { let v = idea.trimmingCharacters(in: .whitespacesAndNewlines); cambiar { $0.idea = String(v.prefix(300)) } }
                    .disabled(idea.trimmingCharacters(in: .whitespacesAndNewlines) == d.idea)
            }
            Section {
                Text(Ingresos.s("hechos", ["n": d.plan.count]) + " · " + Ingresos.s("planD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                let pasos = Ingresos.l("pasos")
                ForEach(Array(Ingresos.l("fases").enumerated()), id: \.offset) { f, nombre in
                    Text(nombre).font(.subheadline.weight(.semibold)).padding(.top, 4)
                    ForEach(f * 3 ..< f * 3 + 3, id: \.self) { k in
                        Toggle(isOn: Binding(get: { d.plan.contains(k) }, set: { si in cambiar { $0.plan = $0.plan.filter { $0 != k } + (si ? [k] : []) } })) {
                            Text(k < pasos.count ? pasos[k] : "").font(.subheadline)
                        }.toggleStyle(CasillaEstilo())
                    }
                }
            } header: { Text(Ingresos.s("planT")) } footer: { Text(Ingresos.s("ref")) }
        }
        .fondoPapel()
        .navigationTitle(L("ing_titulo"))
        .onAppear {
            guard !cargado else { return }
            let d = Ingresos.leer(); cargado = true
            horas = d.horas == d.horas.rounded() ? String(Int(d.horas)) : String(d.horas)
            meta = d.meta > 0 ? String(Int(d.meta)) : ""
            idea = d.idea
            for i in 0..<3 { for j in 0..<3 { inv[i][j] = i < d.inv.count && j < d.inv[i].count ? d.inv[i][j] : "" } }
        }
    }
}
