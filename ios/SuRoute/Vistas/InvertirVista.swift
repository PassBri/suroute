import SwiftUI

/// Inversiones accesibles (libro Cima financiera, «Plan de acción para inversiones accesibles»). Igual que la web
/// (82-invertir.js) y Android (Invertir.kt). Reglas fijas, sin IA; educación, no asesoría (sin marcas):
///  · ¿listo para invertir? (fondo ≥ 3 meses, costo de la deuda en verde, margen sin rojo);
///  · presupuesto (% del ingreso prudente, 20 % por defecto) y proyección de ejemplo a 5 años;
///  · perfil de riesgo con 4 preguntas (suma ≤ 2 conservador, ≤ 5 moderado, si no arriesgado; menos de un año → conservador);
///  · plan de seis meses (3 fases, 12 pasos). "fin#invertir" { pct, tasa, perfil: [4], plan: [] }.
@MainActor
enum Invertir {
    static let clave = "fin#invertir"
    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "invertir"), let d = try? Data(contentsOf: u),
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
    static var opciones: [(String, Int)] { (tx["opciones"] as? [[Any]] ?? []).compactMap { a in
        guard a.count == 2, let n = a[0] as? String, let r = (a[1] as? NSNumber)?.intValue else { return nil }; return (n, r) } }

    struct Datos { var pct = 20.0, tasa = 8.0; var perfil = [-1, -1, -1, -1]; var plan: [Int] = [] }
    static func leer() -> Datos {
        guard let d = Fin.shared.valor(clave).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return Datos() }
        var x = Datos()
        if let p = (o["pct"] as? NSNumber)?.doubleValue, p > 0 { x.pct = p }
        if let t = (o["tasa"] as? NSNumber)?.doubleValue { x.tasa = t }
        if let p = (o["perfil"] as? [NSNumber])?.map(\.intValue) { x.perfil = Array((p + [-1, -1, -1, -1]).prefix(4)) }
        x.plan = (o["plan"] as? [NSNumber])?.map(\.intValue) ?? []
        return x
    }
    static func guardar(_ x: Datos) {
        let o: [String: Any] = ["pct": x.pct, "tasa": x.tasa, "perfil": x.perfil, "plan": x.plan.sorted()]
        if let d = try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(clave, s) }
    }
    /// 0 conservador, 1 moderado, 2 arriesgado; nil si falta una respuesta.
    static func perfil(_ p: [Int]) -> Int? {
        guard p.count >= 4, !p.contains(where: { $0 < 0 }) else { return nil }
        if p[0] == 0 { return 0 }
        let s = p.reduce(0, +); return s <= 2 ? 0 : s <= 5 ? 1 : 2
    }
}

struct InvertirVista: View {
    @Environment(Almacen.self) private var a
    @State private var pct = ""
    @State private var tasa = ""
    @State private var cargado = false
    private let colores = [Color(red: 0.18, green: 0.49, blue: 0.31), Color(red: 0.79, green: 0.54, blue: 0.07), Color(red: 0.70, green: 0.15, blue: 0.12)]
    private func cambiar(_ f: (inout Invertir.Datos) -> Void) { var d = Invertir.leer(); f(&d); Invertir.guardar(d) }

    var body: some View {
        let _ = a.version
        let d = Invertir.leer(), r = SaludFin.de(a, anio: nil), hay = r.ing > 0
        let ind: (String) -> IndLibro.Ind? = { k in r.indLibro.first { $0.k == k } }
        List {
            Section { CintaFasesVista(fase: 3) }
            Section {
                Text(Invertir.s("d")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                Text(Invertir.s("aviso")).font(.footnote.weight(.semibold))
            }
            Section(Invertir.s("listoT")) {
                Text(Invertir.s("listoD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                if !hay { Text(Invertir.s("sinDatos")).font(.subheadline).foregroundStyle(Tema.tintaSuave) } else {
                    let m = ind("margen")?.color
                    let listo = [(ind("cobertura")?.v ?? 0) >= 3, ind("costo")?.color == "verde", m != nil && m != "rojo"]
                    ForEach(Array(Invertir.l("chk").enumerated()), id: \.offset) { i, c in
                        Label { Text(c).font(.subheadline) } icon: {
                            Image(systemName: i < listo.count && listo[i] ? "checkmark.circle.fill" : "circle").foregroundStyle(i < listo.count && listo[i] ? colores[0] : Tema.tintaSuave)
                        }
                    }
                    Text(Invertir.s(listo.allSatisfy { $0 } ? "listoSi" : "listoNo")).font(.subheadline.weight(.semibold)).foregroundStyle(listo.allSatisfy { $0 } ? .primary : Tema.burdeos)
                }
            }
            Section(Invertir.s("presT")) {
                Text(Invertir.s("presD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                LabeledContent(Invertir.s("pct")) {
                    TextField("20", text: $pct).keyboardType(.decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                        .onChange(of: pct) { _, v in if let x = Double(v.replacingOccurrences(of: ",", with: ".")) { cambiar { $0.pct = min(100, max(1, x)) } } }
                }
                LabeledContent(Invertir.s("tasa")) {
                    TextField("8", text: $tasa).keyboardType(.decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                        .onChange(of: tasa) { _, v in if let x = Double(v.replacingOccurrences(of: ",", with: ".")) { cambiar { $0.tasa = min(100, max(0, x)) } } }
                }
                if r.ingPrudente > 0 {
                    let monto = r.ingPrudente * d.pct / 100, rm = pow(1 + d.tasa / 100, 1.0 / 12) - 1
                    let f5 = rm > 0 ? monto * (pow(1 + rm, 60) - 1) / rm : monto * 60
                    Text(Invertir.s("presRes", ["m": Plata.texto(monto.rounded())])).font(.title3.weight(.semibold)).foregroundStyle(Tema.burdeos)
                    if let ah = ind("ahorro")?.v { Text(Invertir.s("presHoy", ["p": Int((ah * 100).rounded())])).font(.caption).foregroundStyle(Tema.tintaSuave) }
                    if f5 > 0 { Text(Invertir.s("proy", ["f": Plata.texto(f5.rounded()), "a": Plata.texto((monto * 60).rounded())])).font(.subheadline) }
                } else { Text(Invertir.s("sinDatos")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            }
            Section(Invertir.s("perfT")) {
                Text(Invertir.s("perfD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                let ops = Invertir.ll("ops")
                ForEach(Array(Invertir.l("preg").enumerated()), id: \.offset) { i, q in
                    Picker("\(i + 1). \(q)", selection: Binding(get: { i < d.perfil.count ? d.perfil[i] : -1 }, set: { v in cambiar { $0.perfil[i] = v } })) {
                        if (i < d.perfil.count ? d.perfil[i] : -1) < 0 { Text("—").tag(-1) }
                        ForEach(Array((i < ops.count ? ops[i] : []).enumerated()), id: \.offset) { j, o in Text(o).tag(j) }
                    }.pickerStyle(.navigationLink)
                }
                if let pf = Invertir.perfil(d.perfil) {
                    let nombres = Invertir.l("perfiles"), desc = Invertir.l("perfilD")
                    VStack(alignment: .leading, spacing: 4) {
                        Text(pf < nombres.count ? nombres[pf] : "").font(.title3.weight(.semibold)).foregroundStyle(Tema.burdeos)
                        Text(pf < desc.count ? desc[pf] : "").font(.subheadline)
                        if d.perfil[0] == 0 && d.perfil.reduce(0, +) > 2 { Text(Invertir.s("corto")).font(.caption).foregroundStyle(Tema.tintaSuave) }
                    }.padding(.vertical, 4)
                    Text(Invertir.s("opcT")).font(.subheadline.weight(.semibold))
                    let riesgo = Invertir.l("riesgo")
                    ForEach(Array(Invertir.opciones.filter { $0.1 <= pf }.enumerated()), id: \.offset) { _, o in
                        HStack(alignment: .top, spacing: 8) {
                            HStack(spacing: 4) { Circle().fill(colores[min(2, o.1)]).frame(width: 8, height: 8); Text(o.1 < riesgo.count ? riesgo[o.1] : "").font(.caption2) }
                                .padding(.horizontal, 8).padding(.vertical, 3).background(Capsule().fill(Tema.tintaSuave.opacity(0.12)))
                            Text(o.0).font(.subheadline)
                        }
                    }
                }
            }
            Section {
                Text(Invertir.s("hechos", ["n": d.plan.count]) + " · " + Invertir.s("planD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                let pasos = Invertir.l("pasos")
                ForEach(Array(Invertir.l("fases").enumerated()), id: \.offset) { f, nombre in
                    Text(nombre).font(.subheadline.weight(.semibold)).padding(.top, 4)
                    ForEach(f * 4 ..< f * 4 + 4, id: \.self) { k in
                        Toggle(isOn: Binding(get: { d.plan.contains(k) }, set: { si in cambiar { $0.plan = $0.plan.filter { $0 != k } + (si ? [k] : []) } })) {
                            Text(k < pasos.count ? pasos[k] : "").font(.subheadline)
                        }.toggleStyle(CasillaEstilo())
                    }
                }
            } header: { Text(Invertir.s("planT")) } footer: { Text(Invertir.s("ref")) }
        }
        .fondoPapel()
        .navigationTitle(L("inv_titulo"))
        .onAppear {
            guard !cargado else { return }
            let d = Invertir.leer(); cargado = true
            pct = d.pct == d.pct.rounded() ? String(Int(d.pct)) : String(d.pct)
            tasa = d.tasa == d.tasa.rounded() ? String(Int(d.tasa)) : String(d.tasa)
        }
    }
}
