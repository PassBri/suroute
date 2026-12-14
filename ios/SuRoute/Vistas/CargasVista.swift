import SwiftUI

/// Semáforo de crédito (libro Cargas financieras), dentro de «Salir de deudas». Igual que la web (80-cargas.js) y
/// Android (Cargas.kt). Reglas fijas, sin IA; completa el plan de deudas sin cambiarlo:
///  · el color de cada deuda por su tasa E.A. (verde hasta 20 %, amarillo hasta la usura, rojo sobre la usura), su tipo y
///    sus meses de cuota (saldo ÷ mínimo, el índice del método Cash Flow);
///  · la regla del 30 % aplicada a deudas con el ingreso prudente (cuánto extra cabe) y las 5 señales de sobreendeudamiento.
@MainActor
enum Cargas {
    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "cargas"), let d = try? Data(contentsOf: u),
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
    /// El color de una deuda por su tasa efectiva anual ("" si no tiene tasa).
    static func color(_ tasa: Double) -> String { tasa <= 0 ? "" : tasa <= 20 ? "verde" : tasa <= IndLibro.usuraEA ? "amarillo" : "rojo" }
}

struct SemaforoCreditoSeccion: View {
    @Environment(Almacen.self) private var a
    let l: [Deudas.Hoy]
    let usarExtra: (Double) -> Void
    @State private var senales: Set<Int> = []
    private func col(_ c: String) -> Color {
        switch c { case "verde": return Color(red: 0.18, green: 0.49, blue: 0.31); case "amarillo": return Color(red: 0.79, green: 0.54, blue: 0.07)
        case "rojo": return Color(red: 0.70, green: 0.15, blue: 0.12); default: return Tema.tintaSuave }
    }
    private func n1(_ v: Double) -> String { v.formatted(.number.precision(.fractionLength(0...1))) }
    var body: some View {
        let vivas = l.filter { $0.actual > 0.005 }.sorted { $0.deuda.tasa > $1.deuda.tasa }
        let ing = SaludFin.de(a, anio: nil).ingPrudente, tope = ing * 0.3
        let minimos = vivas.reduce(0) { $0 + $1.deuda.minimo }, extra = max(0, tope - minimos).rounded()
        Section {
            Text(Cargas.s("d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
            ForEach(vivas, id: \.deuda.id) { h in
                let c = Cargas.color(h.deuda.tasa), mn = h.deuda.minimo
                HStack(alignment: .top, spacing: 8) {
                    HStack(spacing: 4) { Circle().fill(col(c)).frame(width: 8, height: 8); Text(c.isEmpty ? Cargas.s("sinTasa") : Cargas.s(c)).font(.caption2) }
                        .padding(.horizontal, 8).padding(.vertical, 3).background(Capsule().fill(Tema.tintaSuave.opacity(0.12)))
                    VStack(alignment: .leading, spacing: 2) {
                        Text(h.deuda.nombre).font(.subheadline.weight(.semibold))
                        Text([h.deuda.tasa > 0 ? "\(n1(h.deuda.tasa)) % E.A." : nil, Cargas.s(h.deuda.buena ? "buena" : "mala"),
                              mn > 0 ? Cargas.s("cfi", ["n": n1(h.actual / mn)]) : nil].compactMap { $0 }.joined(separator: " · "))
                            .font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                }
            }
            Text(Cargas.s("cfiNota")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            Text(Cargas.s("reglaT")).font(.subheadline.weight(.semibold))
            if ing <= 0 { Text(Cargas.s("reglaSin")).font(.subheadline).foregroundStyle(Tema.tintaSuave) } else {
                Text(Cargas.s("reglaD", ["x": Plata.texto(tope.rounded())])).font(.subheadline)
                if minimos > tope { Text(Cargas.s("reglaPasa", ["m": Plata.texto(minimos.rounded())])).font(.subheadline).foregroundStyle(Tema.burdeos) } else {
                    Text(Cargas.s("reglaOk", ["m": Plata.texto(minimos.rounded()), "e": Plata.texto(extra)])).font(.subheadline)
                    if extra >= 1000 && abs(Deudas.extra - extra) > 1 {
                        Button(Cargas.s("reglaUsar", ["e": Plata.texto(extra)])) { usarExtra(extra) }.buttonStyle(.bordered)
                    }
                }
            }
            Text(Cargas.s("senT")).font(.subheadline.weight(.semibold))
            Text(Cargas.s("senD")).font(.caption).foregroundStyle(Tema.tintaSuave)
            ForEach(Array(Cargas.l("senales").enumerated()), id: \.offset) { i, s in
                Toggle(isOn: Binding(get: { senales.contains(i) }, set: { if $0 { senales.insert(i) } else { senales.remove(i) } })) { Text(s).font(.subheadline) }
                    .toggleStyle(CasillaEstilo())
            }
            Text(senales.isEmpty ? Cargas.s("senOk") : Cargas.s("senAlerta", ["n": senales.count])).font(.subheadline.weight(.semibold))
                .foregroundStyle(senales.isEmpty ? .primary : Tema.burdeos)
        } header: { Text(Cargas.s("t")) } footer: { Text(Cargas.s("ref")) }
    }
}
