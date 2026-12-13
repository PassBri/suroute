import SwiftUI

/// El camino de 66 días (igual que la web, 75-habito66.js, y Android, Habito66.kt).
/// Base: Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W. y Wardle, J. (2010). How are habits formed: Modelling habit
/// formation in the real world. European Journal of Social Psychology, 40(6), 998–1009. Mediana de 66 días (entre 18 y 254);
/// fallar un día no cambió el resultado. Se cuentan los días cumplidos, sin rachas que se rompan. Reglas fijas, sin IA.
enum Habito66 {
    static let dias = 66
    static let etapas = [0, 21, 44, 66]
    struct Camino { let n: Int; let etapa: Int; let falta: Int; let pct: Double }

    static func camino(_ ds: [String]) -> Camino {
        let n = Set(ds).count
        let e = etapas.lastIndex { n >= $0 } ?? 0
        return Camino(n: n, etapa: e, falta: max(0, dias - n), pct: min(1, Double(n) / Double(dias)))
    }

    /// Los días (del último año) en que cada hábito se cumplió del todo.
    @MainActor static func cumplidosBien(_ a: Almacen) -> [String: Camino] {
        let todos = Bienestar.todos(a)
        var r = Dictionary(uniqueKeysWithValues: Bienestar.pilares.map { ($0, [String]()) })
        for i in 0..<366 {
            let f = Fecha.iso(Fecha.cal.date(byAdding: .day, value: -i, to: Date())!)
            let d = todos[f], ag = Bienestar.agua(a, f)
            if d == nil && ag == 0 { continue }
            let p = Bienestar.pilaresDe(d ?? Bienestar.Dia(), agua: ag)
            for k in r.keys { if let v = p[k] ?? nil, v >= 0.99 { r[k]!.append(f) } }
        }
        return r.mapValues { camino($0) }
    }

    // MARK: El frasco
    static let frascoMeta = "frasco66", frascoClave = "fin#frasco"
    static let frascoMontos: [Double] = [1000, 2000, 5000, 10000, 20000]

    @MainActor static func frascoMonto() -> Double {
        guard let d = Fin.shared.valor(frascoClave).data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return 0 }
        return (o["m"] as? NSNumber)?.doubleValue ?? 0
    }
    @MainActor static func ponerMonto(_ m: Double) {
        var o: [String: Any] = [:]
        if let d = Fin.shared.valor(frascoClave).data(using: .utf8), let x = try? JSONSerialization.jsonObject(with: d) as? [String: Any] { o = x }
        o["m"] = Int(m); if o["inicio"] == nil { o["inicio"] = Fecha.iso() }
        if let d = try? JSONSerialization.data(withJSONObject: o), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(frascoClave, s) }
    }
    @MainActor static func echar(_ m: Double) {
        guard m > 0 else { return }
        Movs.agregar(Fecha.iso(), t: .aho, m: m, c: "otro", n: L("fr_nota"), extra: ["meta": .texto(frascoMeta)])
    }
    struct Frasco { let camino: Camino; let total: Double; let hoy: Bool; let ultimos: [Bool] }
    @MainActor static func frasco() -> Frasco {
        let hoyI = Fecha.iso(); var porDia: [String: Double] = [:]
        for f in Movs.dias("") where f <= hoyI {
            let m = Movs.guardados(f).filter { $0.d.t("meta") == frascoMeta && $0.t == "aho" }.reduce(0) { $0 + $1.m }
            if m > 0 { porDia[f] = m }
        }
        let ult = (0..<14).reversed().map { porDia[Fecha.iso(Fecha.cal.date(byAdding: .day, value: -$0, to: Date())!)] != nil }
        return Frasco(camino: camino(Array(porDia.keys)), total: porDia.values.reduce(0, +), hoy: porDia[hoyI] != nil, ultimos: ult)
    }

    static func colorEtapa(_ e: Int) -> Color { e == 1 ? Tema.oro : e == 2 ? Tema.burdeos : e == 3 ? Tema.ok : Tema.tintaSuave }
}

/// La barra del camino con las marcas de las etapas (día 21 y 44).
struct Barra66: View {
    let c: Habito66.Camino; var color: Color = Tema.ok
    var body: some View {
        GeometryReader { g in
            ZStack(alignment: .leading) {
                Capsule().fill(Tema.linea)
                Capsule().fill(color).frame(width: max(0, g.size.width * c.pct))
                ForEach([21, 44], id: \.self) { d in
                    Rectangle().fill(c.n >= d ? Color.white.opacity(0.85) : Tema.tintaSuave.opacity(0.5)).frame(width: 2, height: 8)
                        .offset(x: g.size.width * Double(d) / 66 - 1)
                }
            }
        }
        .frame(height: 10)
        .accessibilityLabel(Text(L("h66_de", min(c.n, 66))))
    }
}

struct NotaLally: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L("h66_porque")).font(.subheadline.weight(.semibold))
            Text(L("h66_lally")).font(.caption)
            Text(L("h66_ref")).font(.caption2).foregroundStyle(Tema.tintaSuave)
        }
        .padding(12).frame(maxWidth: .infinity, alignment: .leading)
        .background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 12))
    }
}

/// Vida saludable: el camino de 66 días de cada hábito.
struct Camino66Vista: View {
    @Environment(Almacen.self) private var a
    var body: some View {
        let _ = a.version
        let cs = Habito66.cumplidosBien(a)
        Hoja {
            Text(L("h66_t")).font(.headline)
            Text(L("h66_d")).font(.caption).foregroundStyle(Tema.tintaSuave)
            ForEach(Bienestar.pilares, id: \.self) { k in
                let c = cs[k] ?? Habito66.camino([])
                VStack(alignment: .leading, spacing: 5) {
                    HStack {
                        Text(L("bi_pil_\(k)")).font(.subheadline)
                        Spacer()
                        Text(L("h66_de", min(c.n, 66))).font(.subheadline.weight(.semibold).monospacedDigit())
                        Text(L("h66_e\(c.etapa)")).font(.caption.weight(.semibold)).foregroundStyle(Habito66.colorEtapa(c.etapa))
                    }
                    Barra66(c: c)
                }
                .padding(.top, 4)
            }
            VStack(spacing: 6) {
                ForEach(0..<4, id: \.self) { i in
                    HStack(alignment: .top, spacing: 10) {
                        VStack(alignment: .leading, spacing: 1) {
                            Text(L("h66_e\(i)")).font(.subheadline.weight(.semibold)).foregroundStyle(Habito66.colorEtapa(i))
                            Text(i == 3 ? L("h66_dia66") : L("h66_rango", max(Habito66.etapas[i], 1), Habito66.etapas[i + 1] - 1)).font(.caption2).foregroundStyle(Tema.tintaSuave)
                        }
                        .frame(width: 92, alignment: .leading)
                        Text(L("h66_e\(i)_d")).font(.caption)
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, 12).padding(.vertical, 8)
                    .background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 12))
                }
            }
            .padding(.top, 6)
            NotaLally()
        }
    }
}

/// El frasco dibujado: se llena de oro con los días cumplidos.
private struct FrascoDibujo: View {
    let pct: Double
    var body: some View {
        Canvas { cx, s in
            let sx = s.width / 100, sy = s.height / 124
            cx.fill(Path(roundedRect: CGRect(x: 30 * sx, y: 8 * sy, width: 40 * sx, height: 14 * sy), cornerRadius: 4 * sx), with: .color(Tema.tintaSuave))
            let cuerpo = Path(roundedRect: CGRect(x: 18 * sx, y: 26 * sy, width: 64 * sx, height: 92 * sy), cornerRadius: 8 * sx)
            var c2 = cx; c2.clip(to: cuerpo)
            let alto = 92 * sy * min(1, max(0, pct))
            c2.fill(Path(CGRect(x: 0, y: 118 * sy - alto, width: s.width, height: alto)), with: .color(Color(red: 0.85, green: 0.66, blue: 0.25)))
            if alto > 6 * sy { for i in 0..<min(9, Int((alto / sy / 12).rounded(.up))) {
                let x = Double(30 + (i * 17) % 42 - 9), y = 116 - Double(i) * 10 - 3.4
                c2.fill(Path(ellipseIn: CGRect(x: x * sx, y: y * sy, width: 18 * sx, height: 6.8 * sy)), with: .color(Color(red: 0.72, green: 0.53, blue: 0.17)))
            } }
            cx.stroke(cuerpo, with: .color(Tema.tintaSuave), lineWidth: 2)
        }
        .accessibilityHidden(true)
    }
}

/// Metas financieras: el frasco, 66 días echando una moneda pequeña.
struct FrascoVista: View {
    @Environment(Almacen.self) private var a
    @State private var cambiar = false
    private let oro = Color(red: 0.79, green: 0.59, blue: 0.18)
    var body: some View {
        let _ = a.version
        let fr = Habito66.frasco(), c = fr.camino, monto = Habito66.frascoMonto(), vacio = monto <= 0 && c.n == 0
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top, spacing: 14) {
                FrascoDibujo(pct: c.pct).frame(width: 70, height: 88)
                VStack(alignment: .leading, spacing: 3) {
                    HStack {
                        Text(L("fr_t")).font(.headline)
                        Spacer()
                        if !vacio { Text(L("h66_e\(c.etapa)")).font(.caption.weight(.semibold)).foregroundStyle(Habito66.colorEtapa(c.etapa)) }
                    }
                    if vacio { Text(L("fr_d")).font(.caption).foregroundStyle(Tema.tintaSuave) }
                    else {
                        Text(L("h66_de", min(c.n, 66))).font(.title3.weight(.semibold).monospacedDigit())
                        Text(c.n >= 66 ? L("fr_logrado", Plata.texto(fr.total)) : L("h66_e\(c.etapa)_d") + " " + L("fr_faltan", c.falta))
                            .font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                }
            }
            if vacio {
                Text(L("fr_cuanto")).font(.subheadline.weight(.semibold))
                montos(monto)
            } else {
                Barra66(c: c, color: oro)
                HStack {
                    cifra(Plata.texto(fr.total), L("fr_en"))
                    cifra(Plata.texto(monto), L("fr_cada"))
                    cifra(Plata.texto(monto * Double(max(0, 66 - c.n)) + fr.total), L("fr_al66"))
                }
                HStack(spacing: 4) { ForEach(Array(fr.ultimos.enumerated()), id: \.offset) { _, si in Circle().fill(si ? oro : Tema.linea).frame(width: 12, height: 12) } }
                if fr.hoy { Label(L("fr_hoy_ok"), systemImage: "checkmark").font(.subheadline).foregroundStyle(Tema.ok) }
                else if monto > 0 {
                    Button { Habito66.echar(monto) } label: { Label(L("fr_echar", Plata.texto(monto)), systemImage: "banknote") }
                        .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor)
                }
                Button(L("fr_cambiar")) { cambiar.toggle() }.buttonStyle(.borderless).font(.subheadline)
                if cambiar { montos(monto) }
            }
            NotaLally()
        }
        .padding(.vertical, 4)
    }
    private func cifra(_ v: String, _ t: String) -> some View {
        VStack(alignment: .leading, spacing: 1) { Text(v).font(.subheadline.weight(.semibold).monospacedDigit()); Text(t).font(.caption2).foregroundStyle(Tema.tintaSuave) }
            .frame(maxWidth: .infinity, alignment: .leading)
    }
    private func montos(_ actual: Double) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Habito66.frascoMontos, id: \.self) { v in
                    Button(Plata.texto(v)) { Habito66.ponerMonto(v); cambiar = false }
                        .buttonStyle(.bordered).tint(v == actual ? Tema.oro : Tema.tintaSuave)
                }
            }
        }
    }
}
