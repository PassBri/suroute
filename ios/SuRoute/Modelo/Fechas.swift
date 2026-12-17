import SwiftUI

/// Fechas de inicio y fin de la cumbre, de la meta del año y de cada sub-meta (igual que la web y Android).
/// Cumbre y meta: campos «fechaInicio» / «fechaFin» del documento (milisegundos UTC).
/// Sub-metas: respuesta «fechas:<p|a>:<id>» del libro «metas» con {"<línea>": {"i": "AAAA-MM-DD", "f": "AAAA-MM-DD"}}.
@MainActor
enum FechasSub {
    static let wb = "metas"
    static func clave(_ letra: String, _ id: Int64) -> String { "fechas:\(letra):\(id)" }

    /// Un rango; las fechas son el día en UTC (00:00 UTC), como las guardan la web y Android.
    struct Rango: Equatable {
        var i: Date?, f: Date?
        var vacio: Bool { i == nil && f == nil }
    }

    static let utc: Calendar = { var c = Calendar(identifier: .gregorian); c.timeZone = TimeZone(identifier: "UTC") ?? .gmt; return c }()

    static func deMs(_ ms: Int?) -> Date? { ms.map { Date(timeIntervalSince1970: Double($0) / 1000) } }
    static func aMs(_ d: Date?) -> Valor {
        guard let d else { return .nulo }
        return .entero(Int64((d.timeIntervalSince1970 * 1000).rounded()))
    }
    static func iso(_ d: Date) -> String {
        let c = utc.dateComponents([.year, .month, .day], from: d)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 1, c.day ?? 1)
    }
    static func deIso(_ s: String?) -> Date? {
        guard let s, s.count == 10 else { return nil }
        let p = s.split(separator: "-").compactMap { Int($0) }
        guard p.count == 3 else { return nil }
        return utc.date(from: DateComponents(year: p[0], month: p[1], day: p[2]))
    }
    /// El día elegido en el selector (hora local) → ese mismo día a las 00:00 UTC, y al revés.
    static func aUtc(_ local: Date) -> Date {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: local)
        return utc.date(from: c) ?? local
    }
    static func aLocal(_ dia: Date) -> Date {
        let c = utc.dateComponents([.year, .month, .day], from: dia)
        return Calendar.current.date(from: c) ?? dia
    }
    /// Las fechas que se proponen sin fechas: de enero del primer año a diciembre del último.
    static func anios(_ desde: Int, _ hasta: Int) -> Rango {
        Rango(i: utc.date(from: DateComponents(year: desde, month: 1, day: 1)), f: utc.date(from: DateComponents(year: hasta, month: 12, day: 31)))
    }

    static func leer(_ a: Almacen, _ letra: String, _ id: Int64) -> [Int: Rango] {
        guard let d = a.respuesta(clave(letra, id)).data(using: .utf8),
              let o = (try? JSONSerialization.jsonObject(with: d)) as? [String: Any] else { return [:] }
        var r: [Int: Rango] = [:]
        for (k, v) in o {
            guard let n = Int(k), let x = v as? [String: Any] else { continue }
            let rango = Rango(i: deIso(x["i"] as? String), f: deIso(x["f"] as? String))
            if !rango.vacio { r[n] = rango }
        }
        return r
    }
    static func poner(_ a: Almacen, _ letra: String, _ id: Int64, _ n: Int, _ rango: Rango) {
        var m = leer(a, letra, id); m[n] = rango.vacio ? nil : rango
        var o: [String: Any] = [:]
        for (k, x) in m {
            var d: [String: String] = [:]
            if let i = x.i { d["i"] = iso(i) }
            if let f = x.f { d["f"] = iso(f) }
            o[String(k)] = d
        }
        let txt = o.isEmpty ? "" : (try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys])).flatMap { String(data: $0, encoding: .utf8) } ?? ""
        a.responder(wb, clave(letra, id), txt)
    }

    private static func corto(_ d: Date, anio: Bool) -> String {
        let f = DateFormatter()
        f.timeZone = utc.timeZone
        f.setLocalizedDateFormatFromTemplate(anio ? "dMMMy" : "dMMM")
        return f.string(from: d)
    }
    /// «3 feb – 30 abr 2027» (el año del inicio solo si cambia).
    static func texto(_ r: Rango) -> String? {
        switch (r.i, r.f) {
        case let (i?, f?):
            let mismo = utc.component(.year, from: i) == utc.component(.year, from: f)
            return corto(i, anio: !mismo) + " – " + corto(f, anio: true)
        case let (i?, nil): return corto(i, anio: true) + " →"
        case let (nil, f?): return "→ " + corto(f, anio: true)
        default: return nil
        }
    }
}

/// Elegir inicio y fin (sin fechas, abre con las sugeridas). «Quitar fechas» las borra.
struct EditorFechas: View {
    let titulo: String
    let actual: FechasSub.Rango, sugerido: FechasSub.Rango
    let listo: (FechasSub.Rango) -> Void
    @Environment(\.dismiss) private var cerrar
    @State private var inicio = Date()
    @State private var fin = Date()
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    DatePicker(L("inicio"), selection: $inicio, displayedComponents: .date)
                    DatePicker(L("fin"), selection: $fin, in: inicio..., displayedComponents: .date)
                } header: { Text(titulo).lineLimit(2) }
                if !actual.vacio {
                    Section {
                        Button(L("fechas_quitar"), role: .destructive) { listo(FechasSub.Rango(i: nil, f: nil)); cerrar() }
                    }
                }
            }
            .navigationTitle(L("fechas_inicio_fin"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("aceptar")) {
                        listo(FechasSub.Rango(i: FechasSub.aUtc(inicio), f: FechasSub.aUtc(max(fin, inicio)))); cerrar()
                    }
                }
            }
            .onAppear {
                let base = actual.vacio ? sugerido : actual
                inicio = FechasSub.aLocal(base.i ?? base.f ?? Date())
                fin = FechasSub.aLocal(base.f ?? base.i ?? Date())
            }
        }
        .presentationDetents([.medium, .large])
    }
}

/// El ícono de fechas de la cumbre o de la meta, con su rango; al tocarlo se elige inicio y fin.
struct BotonFechas: View {
    let titulo: String
    let actual: FechasSub.Rango, sugerido: FechasSub.Rango
    let cambio: (FechasSub.Rango) -> Void
    @State private var abierto = false
    var body: some View {
        let txt = FechasSub.texto(actual)
        Button { abierto = true } label: {
            Label { Text(txt ?? L("fechas_inicio_fin")).monospacedDigit() } icon: { Image(systemName: "calendar") }
                .foregroundStyle(txt == nil ? Tema.tintaSuave : Tema.tinta)
                .frame(minHeight: 44, alignment: .leading)
        }
        .tint(Tema.burdeos)
        .sheet(isPresented: $abierto) { EditorFechas(titulo: titulo, actual: actual, sugerido: sugerido, listo: cambio) }
    }
}
