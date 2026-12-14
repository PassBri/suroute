import SwiftUI

/// Inteligencia financiera (colección Ruta a la Cima Financiera). Igual que la web (78-inteligencia.js) y Android
/// (Inteligencia.kt). Reglas fijas, sin IA. Textos: intel/<idioma>.json (los mismos de Android; tools/intel_textos.py).
///  · La prueba de Base financiera: 9 preguntas de lo que sabes y 3 de lo que haces. Cada intento va en "fin#prueba":
///    [{ f, k ("inicial" | "final"), p, sabes, haces, resp: [9 índices (-1 = «No sé»), 3 hábitos (1 sí, 0 no)] }].
///  · Calculadoras para decidir y la ruta de lectura de los libros.
@MainActor
enum Intel {
    static let clave = "fin#prueba"
    struct Intento { let f, k: String; let p, sabes, haces: Int; let resp: [Int] }

    static let tx: [String: Any] = {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let id = Locale.current.language.languageCode?.identifier ?? "es"
        for i in [idiomas.contains(id) ? id : "es", "es"] {
            if let u = Bundle.main.url(forResource: i, withExtension: "json", subdirectory: "intel"), let d = try? Data(contentsOf: u),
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
    static var opciones: [[String]] { tx["o"] as? [[String]] ?? [] }
    static var ok: [Int] { (tx["ok"] as? [NSNumber])?.map(\.intValue) ?? [] }
    static var ref: [(String, String)] { (tx["ref"] as? [[String]] ?? []).map { ($0[0], $0[1]) } }
    static func ruta(_ k: String) -> [(String, String)] { ((tx["ruta"] as? [String: [[String]]])?[k] ?? []).map { ($0[0], $0[1]) } }

    static func leer() -> [Intento] {
        guard let d = Fin.shared.valor(clave).data(using: .utf8), let a = try? JSONSerialization.jsonObject(with: d) as? [[String: Any]] else { return [] }
        return a.compactMap { o in
            guard let f = o["f"] as? String, let p = (o["p"] as? NSNumber)?.intValue else { return nil }
            return Intento(f: f, k: o["k"] as? String ?? "", p: p, sabes: (o["sabes"] as? NSNumber)?.intValue ?? 0, haces: (o["haces"] as? NSNumber)?.intValue ?? 0,
                           resp: (o["resp"] as? [NSNumber])?.map(\.intValue) ?? [])
        }
    }
    static func guardar(_ l: [Intento]) {
        let a: [[String: Any]] = l.suffix(24).map { ["f": $0.f, "k": $0.k, "p": $0.p, "sabes": $0.sabes, "haces": $0.haces, "resp": $0.resp] }
        if let d = try? JSONSerialization.data(withJSONObject: a, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { Fin.shared.guardar(clave, s) }
    }
    /// Califica: 9 de conocimiento (índice o -1) y 3 hábitos (1 sí, 0 no).
    static func calificar(_ resp: [Int]) -> (sabes: Int, haces: Int, p: Int) {
        let ok = ok, sabes = ok.indices.filter { $0 < resp.count && resp[$0] == ok[$0] }.count
        let haces = (9...11).filter { $0 < resp.count && resp[$0] == 1 }.count
        return (sabes, haces, sabes + haces)
    }
    /// La tasa mensual que hace que `cuota` durante `n` meses pague `monto` (bisección).
    static func tasaMensual(_ monto: Double, _ cuota: Double, _ n: Int) -> Double {
        guard monto > 0, cuota > 0, n > 0, cuota * Double(n) > monto else { return 0 }
        func vp(_ i: Double) -> Double { cuota * (1 - pow(1 + i, -Double(n))) / i }
        var lo = 1e-9, hi = 1.0
        while vp(hi) > monto && hi < 100 { hi *= 2 }
        for _ in 0..<200 { let m = (lo + hi) / 2; if vp(m) > monto { lo = m } else { hi = m } }
        return (lo + hi) / 2
    }
    static func ea(_ m: Double) -> Double { pow(1 + m, 12) - 1 }

    struct Lectura: Identifiable { let libro, sec, por: String; var id: String { sec } }
    /// La ruta de lectura: por la dimensión más débil, el nivel en la montaña y la última prueba (sin repetir secciones).
    static func rutaLectura(_ a: Almacen) -> [Lectura] {
        var out: [Lectura] = [], vistos = Set<String>()
        func add(_ refs: [(String, String)], _ por: String) { for (l, s) in refs where !vistos.contains(s) { vistos.insert(s); out.append(Lectura(libro: l, sec: s, por: por)) } }
        let r = SaludFin.de(a, anio: nil)
        if r.ing > 0, let dp = r.dimsP ?? DiagnosticoFin.dimsP(r), !dp.isEmpty {
            let claves = ["gastar", "ahorrar", "deber", "crecer", "dar"]
            if let i = dp.indices.min(by: { dp[$0].0 < dp[$1].0 }), i < claves.count {
                add(ruta(claves[i]), s("rDim", ["d": nombreDim(claves[i])]))
            }
        }
        if let m = MontanaFin.calcular(r) {
            add(ruta(m.n >= 6 ? "n6" : m.n >= 4 ? "n4" : "n\(m.n)"), s("rNivel", ["n": "\(m.n) · " + TapasInforme.grupo("mt", "n\(m.n)")]))
        }
        if let u = leer().last {
            for (i, c) in ok.enumerated() where i >= u.resp.count || u.resp[i] != c { if i < ref.count { add([ref[i]], s("rPrueba", ["n": i + 1])) } }
            let h = l("h")
            for j in 0..<3 where 9 + j < u.resp.count && u.resp[9 + j] == 0 && j < h.count { add(ruta("h\(j)"), s("rHab", ["h": h[j]])) }
        }
        return out
    }
    private static func nombreDim(_ k: String) -> String { ((DiagnosticoFin.textos["dims"] as? [String: [String: Any]])?[k]?["t"] as? String) ?? k }
}

struct InteligenciaVista: View {
    @Environment(Almacen.self) private var a
    @State private var haciendo = false
    @State private var resp: [Int: Int] = [:]
    @State private var abierta = "hT"
    @State private var valores: [String: String] = [:]

    var body: some View {
        let _ = a.version
        let l = Intel.leer(), u = l.last
        List {
            Section { CintaFasesVista(fase: 0) }
            Section {
                Text(Intel.s("d")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
            }
            Section(Intel.s("pt")) {
                Text(Intel.s("pd")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                if haciendo || u == nil { prueba(l, u) } else if let u { resultado(l, u) }
                Text(Intel.s("nota")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            }
            Section(Intel.s("ct")) {
                Text(Intel.s("cd")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                calculadoras
            }
            Section(Intel.s("rT")) {
                Text(Intel.s("rD")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                let ruta = Intel.rutaLectura(a)
                if ruta.isEmpty { Text(Intel.s("rVacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
                ForEach(Array(ruta.enumerated()), id: \.element.id) { i, x in
                    HStack(alignment: .top, spacing: 8) {
                        Text("\(i + 1).").font(.subheadline).foregroundStyle(Tema.tintaSuave).frame(width: 22, alignment: .leading)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("«\(x.sec)»").font(.subheadline.weight(.semibold))
                            Text(x.libro).font(.caption).foregroundStyle(Tema.burdeos)
                            Text(x.por).font(.caption).foregroundStyle(Tema.tintaSuave)
                        }
                    }.padding(.vertical, 2)
                }
            }
        }
        .fondoPapel()
        .navigationTitle(L("intel_titulo"))
    }

    @ViewBuilder private func pregunta(_ i: Int, _ q: String, _ ops: [(Int, String)]) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("\(i + 1). \(q)").font(.subheadline.weight(.semibold))
            ForEach(ops, id: \.0) { v, txt in
                Button { resp[i] = v } label: {
                    HStack(alignment: .top, spacing: 8) {
                        Image(systemName: resp[i] == v ? "largecircle.fill.circle" : "circle").foregroundStyle(resp[i] == v ? Tema.burdeos : Tema.tintaSuave)
                        Text(txt).font(.subheadline).foregroundStyle(.primary).multilineTextAlignment(.leading)
                        Spacer(minLength: 0)
                    }.frame(minHeight: 36).contentShape(Rectangle())
                }.buttonStyle(.plain)
                .accessibilityAddTraits(resp[i] == v ? [.isSelected] : [])
            }
        }.padding(.vertical, 4)
    }

    @ViewBuilder private func prueba(_ l: [Intel.Intento], _ u: Intel.Intento?) -> some View {
        let q = Intel.l("q"), o = Intel.opciones, h = Intel.l("h")
        Text(Intel.s("p1")).font(.headline)
        ForEach(Array(q.enumerated()), id: \.offset) { i, t in
            pregunta(i, t, (i < o.count ? o[i].enumerated().map { ($0.offset, $0.element) } : []) + [(-1, Intel.s("nose"))])
        }
        Text(Intel.s("p2")).font(.headline)
        ForEach(Array(h.enumerated()), id: \.offset) { j, t in pregunta(9 + j, t, [(1, Intel.s("si")), (0, Intel.s("no"))]) }
        HStack {
            if u != nil { Button(L("cancelar")) { haciendo = false; resp = [:] }.buttonStyle(.bordered) }
            Button(Intel.s("calificar")) {
                let lista = (0..<12).map { resp[$0] ?? -1 }, c = Intel.calificar(lista)
                Intel.guardar(l + [Intel.Intento(f: Fecha.iso(), k: l.isEmpty ? "inicial" : "final", p: c.p, sabes: c.sabes, haces: c.haces, resp: lista)])
                haciendo = false; resp = [:]
            }.buttonStyle(.borderedProminent).tint(Tema.burdeos).disabled(resp.count < 12)
        }
    }

    @ViewBuilder private func resultado(_ l: [Intel.Intento], _ u: Intel.Intento) -> some View {
        HStack(spacing: 14) {
            ZStack {
                Circle().stroke(Tema.tintaSuave.opacity(0.2), lineWidth: 7)
                Circle().trim(from: 0, to: CGFloat(u.p) / 12).stroke(Tema.oro, style: StrokeStyle(lineWidth: 7, lineCap: .round)).rotationEffect(.degrees(-90))
                VStack(spacing: 0) { Text("\(u.p)").font(.title2.bold()).foregroundStyle(Tema.burdeos).monospacedDigit(); Text("/ 12").font(.caption2).foregroundStyle(Tema.tintaSuave) }
            }.frame(width: 80, height: 80)
            VStack(alignment: .leading, spacing: 3) {
                Text(Intel.s(u.p <= 5 ? "b0" : u.p <= 9 ? "b1" : "b2")).font(.subheadline.weight(.semibold))
                Text(Intel.s("sabes", ["n": u.sabes]) + " · " + Intel.s("haces", ["n": u.haces])).font(.caption).foregroundStyle(Tema.tintaSuave)
                if l.count > 1, let p0 = l.first {
                    let d = u.p - p0.p
                    Text(d > 0 ? Intel.s("avance", ["n": d]) : d < 0 ? Intel.s("bajo", ["n": -d]) : Intel.s("igual")).font(.caption).foregroundStyle(Tema.tintaSuave)
                }
                Text(Intel.s(u.k == "inicial" ? "inicial" : "final") + " · " + fechaLarga(u.f)).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        }.padding(.vertical, 4)
        let q = Intel.l("q"), o = Intel.opciones, x = Intel.l("x"), ref = Intel.ref
        ForEach(Array(Intel.ok.enumerated()).filter { $0.offset >= u.resp.count || u.resp[$0.offset] != $0.element }, id: \.offset) { i, c in
            VStack(alignment: .leading, spacing: 3) {
                Text("\(i + 1). \(i < q.count ? q[i] : "")").font(.subheadline.weight(.semibold))
                Text(Intel.s("incorrecta", ["r": i < o.count && c < o[i].count ? o[i][c] : ""])).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos)
                Text((i < x.count ? x[i] : "") + (i < ref.count ? " — \(ref[i].0): «\(ref[i].1)»" : "")).font(.caption).foregroundStyle(Tema.tintaSuave)
            }.padding(.vertical, 2)
        }
        Button(Intel.s("repetir")) { haciendo = true }.buttonStyle(.bordered)
    }
    private func fechaLarga(_ iso: String) -> String {
        let f = DateFormatter(); f.dateFormat = "yyyy-MM-dd"; f.locale = Locale(identifier: "en_US_POSIX")
        guard let d = f.date(from: iso) else { return iso }
        return d.formatted(date: .long, time: .omitted)
    }

    // MARK: Calculadoras

    private struct Campo { let k: String; let plata: Bool; let ej: String }
    private static let calcs: [(String, [Campo])] = [
        ("hT", [Campo(k: "hPrecio", plata: true, ej: "350000"), Campo(k: "hIng", plata: true, ej: "2000000"), Campo(k: "hHoras", plata: false, ej: "48")]),
        ("cT", [Campo(k: "cMonto", plata: true, ej: "1000000"), Campo(k: "cCuota", plata: true, ej: "105000"), Campo(k: "cN", plata: false, ej: "12")]),
        ("iT", [Campo(k: "iInicial", plata: true, ej: "500000"), Campo(k: "iMensual", plata: true, ej: "200000"), Campo(k: "iTasa", plata: false, ej: "10"), Campo(k: "iAnios", plata: false, ej: "10")]),
        ("fT", [Campo(k: "fMonto", plata: true, ej: "1000000"), Campo(k: "fInfl", plata: false, ej: "5"), Campo(k: "fAnios", plata: false, ej: "10")]),
        ("kT", [Campo(k: "kPrecio", plata: true, ej: "1200000"), Campo(k: "kCuota", plata: true, ej: "120000"), Campo(k: "kN", plata: false, ej: "12")]),
    ]
    private func num(_ c: Campo) -> Double {
        let s = valores[c.k] ?? c.ej
        return c.plata ? abs(Plata.leer(s)) : Double(s.replacingOccurrences(of: ",", with: ".")) ?? 0
    }
    private func nf(_ v: Double, _ d: Int = 1) -> String { v.formatted(.number.precision(.fractionLength(0...d))) }
    private func pct(_ v: Double, _ d: Int = 1) -> String { nf(v * 100, d) }
    private func p(_ v: Double) -> String { Plata.texto(v.rounded()) }

    /// El resultado de una calculadora: (texto, nota con color opcional).
    private func resultado(_ k: String, _ v: [Double]) -> (String, (String, Color?)?)? {
        switch k {
        case "hT":
            let vh = v[1] / (v[2] * 52 / 12); guard vh > 0, v[0] > 0, vh.isFinite else { return nil }
            let h = v[0] / vh
            return (Intel.s("hRes", ["h": nf(h), "d": nf(h / 8)]), (Intel.s("hNota", ["v": p(vh)]), nil))
        case "cT":
            guard v[0] > 0, v[1] > 0, v[2] > 0 else { return nil }
            let n = Int(v[2]), m = Intel.tasaMensual(v[0], v[1], n), e = Intel.ea(m), tot = v[1] * Double(n)
            let u = IndLibro.usuraEA
            let juicio: (String, Color?) = e * 100 > u ? (Intel.s("cUsura", ["u": nf(u, 2)]), Color(red: 0.70, green: 0.15, blue: 0.12))
                : e > 0.2 ? (Intel.s("cCaro"), Color(red: 0.79, green: 0.54, blue: 0.07)) : (Intel.s("cOk"), Color(red: 0.18, green: 0.49, blue: 0.31))
            return (Intel.s("cRes", ["m": pct(m, 2), "ea": pct(e), "tot": p(tot), "int": p(tot - v[0])]), juicio)
        case "iT":
            let n = Int(v[3] * 12); guard n > 0, v[0] + v[1] > 0 else { return nil }
            let r = pow(1 + v[2] / 100, 1.0 / 12) - 1, g = pow(1 + r, Double(n))
            let f = v[0] * g + (r != 0 ? v[1] * (g - 1) / r : v[1] * Double(n)), aportado = v[0] + v[1] * Double(n)
            return (Intel.s("iRes", ["f": p(f), "a": p(aportado), "i": p(f - aportado)]), nil)
        case "fT":
            guard v[0] > 0, v[2] > 0 else { return nil }
            let g = pow(1 + v[1] / 100, v[2])
            return (Intel.s("fRes", ["n": nf(v[2], 0), "m": p(v[0]), "r": p(v[0] / g), "x": p(v[0] * g)]), nil)
        default:
            guard v[0] > 0, v[1] > 0, v[2] > 0 else { return nil }
            let n = Int(v[2]), tot = v[1] * Double(n), s = tot - v[0]
            if s <= 0.5 { return (Intel.s("kIgual"), nil) }
            return (Intel.s("kRes", ["tot": p(tot), "s": p(s), "p": pct(s / v[0], 0), "ea": pct(Intel.ea(Intel.tasaMensual(v[0], v[1], n)))]), nil)
        }
    }

    @ViewBuilder private var calculadoras: some View {
        ForEach(Self.calcs, id: \.0) { k, campos in
            DisclosureGroup(isExpanded: Binding(get: { abierta == k }, set: { abierta = $0 ? k : "" })) {
                ForEach(campos, id: \.k) { c in
                    LabeledContent(Intel.s(c.k)) {
                        TextField(Intel.s(c.k), text: Binding(get: { valores[c.k] ?? c.ej }, set: { valores[c.k] = $0 }))
                            .keyboardType(c.plata ? .numberPad : .decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                    }
                }
                if let res = resultado(k, campos.map(num)) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(res.0).font(.subheadline.weight(.semibold))
                        if let nota = res.1 {
                            HStack(spacing: 6) {
                                if let col = nota.1 { Circle().fill(col).frame(width: 8, height: 8) }
                                Text(nota.0).font(.caption).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                    }.padding(.vertical, 4)
                }
            } label: { Text(Intel.s(k)).font(.subheadline.weight(.semibold)) }
        }
    }
}
