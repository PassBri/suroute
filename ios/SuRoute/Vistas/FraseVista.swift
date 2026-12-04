import SwiftUI

/// La frase del día (igual que Android y la web): una de 365, tomadas de los libros, guardada en su sobre.
/// Sin candado: basta abrir el sobre. Los días abiertos viajan con
/// la cuenta (documento "frases", clave del año, {"dias":[…]}), así "Mis frases" es la misma en todas partes.
struct FraseLibro: Decodable, Hashable { let t: String; let libro: String }

@MainActor
enum Frases {
    private static var cache: (String, [FraseLibro])?
    static func todas() -> [FraseLibro] {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let i = Locale.current.language.languageCode?.identifier ?? "es", idioma = idiomas.contains(i) ? i : "es"
        if let c = cache, c.0 == idioma { return c.1 }
        guard let u = Bundle.main.url(forResource: idioma, withExtension: "json", subdirectory: "frases"),
              let d = try? Data(contentsOf: u), let l = try? JSONDecoder().decode([FraseLibro].self, from: d) else { return [] }
        cache = (idioma, l); return l
    }
    static func indice(_ f: Date = Date()) -> Int { min(364, max(0, (Fecha.cal.ordinality(of: .day, in: .year, for: f) ?? 1) - 1)) }
    static func delDia() -> FraseLibro? { let l = todas(); let i = indice(); return i < l.count ? l[i] : nil }
    static func abiertas(_ a: Almacen, anio: Int = Fecha.anio) -> Set<Int> {
        Set((a.get("frases", String(anio))?["dias"]?.lista ?? []).compactMap(\.entero).filter { (0...364).contains($0) })
    }
    static func abrir(_ a: Almacen) {
        let s = abiertas(a).union([indice()])
        a.guardar("frases", String(Fecha.anio), ["dias": .lista(s.sorted().map { .entero(Int64($0)) })])
    }
}

/// En Hoy: la frase del día en su sobre; al abrirlo, la frase. Sin candado.
struct FraseDelDia: View {
    @Environment(Almacen.self) private var a
    @State private var p: CGFloat = 0
    @Environment(\.accessibilityReduceMotion) private var sinMovimiento
    var body: some View {
        let abierta = Frases.abiertas(a).contains(Frases.indice())
        Hoja {
            HStack {
                Text(L("frase_dia_n", Frases.indice() + 1)).font(.caption.weight(.semibold)).foregroundStyle(Tema.oro)
                Spacer()
                NavigationLink { MisFrasesVista() } label: { Text(L("mis_frases")).font(.caption) }
            }
            if abierta, let f = Frases.delDia() {
                Text("“" + f.t + "”").font(Tema.serif(.title3)).foregroundStyle(Tema.tinta).fixedSize(horizontal: false, vertical: true)
                    .transition(.opacity.combined(with: .scale(scale: 0.96)))
                Text("— " + f.libro).font(.footnote).foregroundStyle(Tema.tintaSuave)
            } else {
                Button(action: abrir) {
                    HStack(spacing: 14) {
                        SobreFrase(p: p).scaleEffect(0.5).frame(width: 84, height: 54)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(L("fr_sobre_txt")).font(.subheadline).foregroundStyle(Tema.tinta).multilineTextAlignment(.leading)
                            Text(L("fr_abrir_sobre")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos)
                        }
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L("fr_abrir_sobre"))
            }
        }
        .sensoryFeedback(.impact(weight: .medium), trigger: abierta)
    }
    private func abrir() {
        Task {
            withAnimation(sinMovimiento ? nil : .easeOut(duration: 0.5)) { p = 1 }
            try? await Task.sleep(for: .milliseconds(sinMovimiento ? 50 : 500))
            withAnimation(sinMovimiento ? nil : .easeOut(duration: 0.5)) { Frases.abrir(a) }
        }
    }
}
