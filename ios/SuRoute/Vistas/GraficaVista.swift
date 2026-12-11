import SwiftUI
import Charts

/// Gráfica del ascenso (igual que Android y la web): el saldo acumulado y el patrimonio construido (ahorro + inversión),
/// por días, semanas, meses o años, en línea, área o barras; indicadores de analista (medias móviles 3 y 6, bandas de
/// Bollinger, línea de tendencia y punto de equilibrio), cifras clave del rango y botón para ampliar a pantalla completa.
struct GraficaVista: View {
    var grande = false
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    enum Periodo: String, CaseIterable { case dias, semanas, meses, anios }
    enum Forma: String, CaseIterable { case linea, area, barras }
    @State private var periodo: Periodo = .meses
    @State private var forma: Forma = .area
    @State private var tabla = false
    @State private var elegido: String?
    @State private var inds: Set<String> = []
    @State private var ampliar = false
    struct Punto: Identifiable {
        let id: String; let etiqueta: String; let saldo: Double; let patrimonio: Double
        var ing = 0.0, gas = 0.0, aho = 0.0, inv = 0.0, gen = 0.0, alto = 0.0, bajo = 0.0, abre = 0.0
        var disp: Double { ing - gas - aho - inv - gen }
    }
    private static let indicadores = ["sma3", "sma6", "boll", "tend", "equi"]
    private func gr(_ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (InformeFin.textos["gr"] as? [String: String])?[k] ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }

    var body: some View {
        let _ = a.version
        let ps = puntos()
        List {
            Section { CintaFasesVista(fase: 5) }
            Section {
                Picker(L("gr_periodo"), selection: $periodo) {
                    Text(L("gr_dias")).tag(Periodo.dias); Text(L("gr_semanas")).tag(Periodo.semanas)
                    Text(L("gr_meses")).tag(Periodo.meses); Text(L("gr_anios")).tag(Periodo.anios)
                }
                .pickerStyle(.segmented)
                Picker("", selection: $forma) {
                    Text(L("gr_linea")).tag(Forma.linea); Text(L("gr_area")).tag(Forma.area); Text(L("gr_barras")).tag(Forma.barras)
                }
                .pickerStyle(.segmented)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        Text(gr("grInd")).font(.caption).foregroundStyle(Tema.tintaSuave)
                        ForEach(Self.indicadores, id: \.self) { k in
                            let on = inds.contains(k)
                            Button { if on { inds.remove(k) } else { inds.insert(k) } } label: {
                                Label(gr(k), systemImage: on ? "checkmark" : "plus").font(.caption.weight(.medium))
                                    .padding(.horizontal, 10).padding(.vertical, 6)
                                    .background(on ? Tema.burdeos.opacity(0.14) : Color.clear, in: Capsule())
                                    .overlay(Capsule().stroke(on ? Tema.burdeos : Tema.linea))
                            }
                            .buttonStyle(.plain).accessibilityHint(gr(k + "d"))
                        }
                    }
                }
            }
            Section {
                if ps.isEmpty { Text(L("gr_vacia")).foregroundStyle(Tema.tintaSuave) }
                else {
                    HStack {
                        Spacer()
                        Button { if grande { cerrar() } else { ampliar = true } } label: {
                            Label(L(grande ? "gr_salir" : "gr_pantalla"), systemImage: grande ? "arrow.down.right.and.arrow.up.left" : "arrow.up.left.and.arrow.down.right")
                        }
                        .font(.caption.weight(.semibold))
                    }
                    grafica(ps).frame(height: grande ? 420 : 260).padding(.vertical, 8)
                    HStack(spacing: 14) {
                        Label(L("gr_saldo"), systemImage: "circle.fill").foregroundStyle(Tema.burdeos)
                        if forma != .barras { Label(L("gr_patr"), systemImage: "circle.fill").foregroundStyle(Tema.oro) }
                    }
                    .font(.caption).labelStyle(.titleAndIcon)
                    kpis(ps)
                }
            } footer: { Text(L("gr_ayuda")) }
            if !ps.isEmpty {
                Section {
                    DisclosureGroup(tabla ? L("gr_ocultar_tabla") : L("gr_ver_tabla"), isExpanded: $tabla) {
                        ForEach(ps.reversed()) { p in
                            HStack { Text(p.etiqueta).font(.caption); Spacer(); Text(Plata.texto(p.saldo)).font(.caption.monospacedDigit()) }
                        }
                    }
                }
            }
        }
        .fondoPapel()
        .navigationTitle(L("gr_titulo"))
        .fullScreenCover(isPresented: $ampliar) { NavigationStack { GraficaVista(grande: true) } }
    }

    // MARK: Indicadores
    private func sma(_ ps: [Punto], _ j: Int, _ n: Int) -> Double? { j < n - 1 ? nil : (0..<n).reduce(0) { $0 + ps[j - $1].saldo } / Double(n) }
    private func desv(_ ps: [Punto], _ j: Int, _ n: Int) -> Double? {
        guard let m = sma(ps, j, n) else { return nil }
        return ((0..<n).reduce(0) { $0 + pow(ps[j - $1].saldo - m, 2) } / Double(n)).squareRoot()
    }
    private func recta(_ vs: [Double]) -> (Double, Double) {
        let n = Double(vs.count); guard vs.count > 1 else { return (0, vs.first ?? 0) }
        var sx = 0.0, sy = 0.0, sxy = 0.0, sxx = 0.0
        for (i, v) in vs.enumerated() { let x = Double(i); sx += x; sy += v; sxy += x * v; sxx += x * x }
        let d = n * sxx - sx * sx, m = d == 0 ? 0 : (n * sxy - sx * sy) / d
        return (m, (sy - m * sx) / n)
    }
    private var porTxt: String { gr(periodo == .dias ? "porD" : periodo == .semanas ? "porS" : periodo == .meses ? "porM" : "porA") }

    @ViewBuilder private func grafica(_ ps: [Punto]) -> some View {
        let (m, c0) = recta(ps.map(\.saldo))
        Chart {
            if inds.contains("equi") {
                ForEach(ps.filter { $0.disp < 0 }) { p in RectangleMark(x: .value(L("gr_periodo"), p.etiqueta)).foregroundStyle(Color.red.opacity(0.08)) }
            }
            if inds.contains("boll") {
                ForEach(Array(ps.enumerated()), id: \.element.id) { j, p in
                    if let mu = sma(ps, j, 6), let d = desv(ps, j, 6) {
                        AreaMark(x: .value(L("gr_periodo"), p.etiqueta), yStart: .value("inf", mu - 2 * d), yEnd: .value("sup", mu + 2 * d)).foregroundStyle(Tema.ok.opacity(0.10))
                    }
                }
            }
            ForEach(ps) { p in
                switch forma {
                case .linea:
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_saldo"), p.saldo), series: .value("s", L("gr_saldo"))).foregroundStyle(Tema.burdeos)
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_patr"), p.patrimonio), series: .value("s", L("gr_patr"))).foregroundStyle(Tema.oro)
                case .area:
                    AreaMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_saldo"), p.saldo)).foregroundStyle(Tema.burdeos.opacity(0.18))
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_saldo"), p.saldo), series: .value("s", L("gr_saldo"))).foregroundStyle(Tema.burdeos)
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_patr"), p.patrimonio), series: .value("s", L("gr_patr"))).foregroundStyle(Tema.oro)
                case .barras:
                    BarMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(L("gr_saldo"), p.saldo)).foregroundStyle(p.saldo < 0 ? Tema.burdeos.opacity(0.5) : Tema.burdeos)
                        .annotation(position: p.saldo < 0 ? .bottom : .top) { if ps.count <= 12 { Text(corto(p.saldo)).font(.system(size: 8, weight: .semibold)).foregroundStyle(Tema.tintaSuave) } }
                }
            }
            ForEach(Array(ps.enumerated()), id: \.element.id) { j, p in
                if inds.contains("sma3"), let v = sma(ps, j, 3) {
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(gr("sma3"), v), series: .value("s", "sma3")).foregroundStyle(Tema.tintaSuave).lineStyle(StrokeStyle(lineWidth: 1.5, dash: [6, 4]))
                }
                if inds.contains("sma6") || inds.contains("boll"), let v = sma(ps, j, 6) {
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(gr("sma6"), v), series: .value("s", "sma6")).foregroundStyle(inds.contains("sma6") ? Tema.oro : Tema.ok).lineStyle(StrokeStyle(lineWidth: inds.contains("sma6") ? 2 : 1, dash: [10, 4]))
                }
                if inds.contains("tend"), ps.count > 1 {
                    LineMark(x: .value(L("gr_periodo"), p.etiqueta), y: .value(gr("tend"), c0 + m * Double(j)), series: .value("s", "tend")).foregroundStyle(Tema.tinta).lineStyle(StrokeStyle(lineWidth: 2, lineCap: .round, dash: [1, 4]))
                }
            }
            if let e = elegido, let j = ps.firstIndex(where: { $0.etiqueta == e }) {
                let p = ps[j]
                RuleMark(x: .value(L("gr_periodo"), e)).foregroundStyle(Tema.linea)
                    .annotation(position: .top, overflowResolution: .init(x: .fit, y: .disabled)) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(p.etiqueta).font(.caption2.weight(.semibold))
                            Text(L("gr_saldo") + " " + Plata.texto(p.saldo)).font(.caption2)
                            Text(L("gr_patr") + " " + Plata.texto(p.patrimonio)).font(.caption2)
                            if inds.contains("sma3"), let v = sma(ps, j, 3) { Text(gr("sma3") + " " + Plata.texto(v.rounded())).font(.caption2) }
                            if inds.contains("sma6") || inds.contains("boll"), let v = sma(ps, j, 6) { Text(gr("sma6") + " " + Plata.texto(v.rounded())).font(.caption2) }
                            if inds.contains("boll"), let mu = sma(ps, j, 6), let d = desv(ps, j, 6) {
                                Text(gr("bandaSup") + " " + Plata.texto((mu + 2 * d).rounded())).font(.caption2)
                                Text(gr("bandaInf") + " " + Plata.texto((mu - 2 * d).rounded())).font(.caption2)
                            }
                        }
                        .padding(6).background(Tema.hoja, in: RoundedRectangle(cornerRadius: 8))
                    }
            }
        }
        .chartXSelection(value: $elegido)
        .chartXAxis { AxisMarks(values: .automatic(desiredCount: grande ? 8 : 5)) }
        .overlay(alignment: .topLeading) {
            if inds.contains("tend"), ps.count > 1 {
                Text(gr("tendTxt", ["s": m >= 0 ? "▲ +" : "▼ −", "v": corto(abs(m)), "p": porTxt])).font(.caption2.weight(.semibold)).padding(4)
                    .background(Tema.hoja.opacity(0.85), in: RoundedRectangle(cornerRadius: 6))
            }
        }
    }

    /// Lo que mira un analista de finanzas personales, sobre lo que se ve.
    @ViewBuilder private func kpis(_ ps: [Punto]) -> some View {
        let ini = ps.first?.abre ?? 0, fin = ps.last?.saldo ?? 0, dif = fin - ini
        let cumbre = ps.max { $0.alto < $1.alto }
        let ing = ps.reduce(0) { $0 + $1.ing }, gas = ps.reduce(0) { $0 + $1.gas }, constr = ps.reduce(0) { $0 + $1.aho + $1.inv }
        let conMov = ps.filter { $0.ing != 0 || $0.gas != 0 }, gasProm = conMov.isEmpty ? 0 : conMov.reduce(0) { $0 + $1.gas } / Double(conMov.count)
        let cvG: Double? = conMov.count > 1 && gasProm > 0 ? (conMov.reduce(0) { $0 + pow($1.gas - gasProm, 2) } / Double(conMov.count)).squareRoot() / gasProm : nil
        let gasMes = gasProm * (periodo == .dias ? 30.4 : periodo == .semanas ? 4.35 : periodo == .meses ? 1 : 1 / 12)
        let colchon: Double? = gasMes > 0 ? fin / gasMes : nil
        let (caida, caidaP): (Double, Double) = {
            var pico = -Double.infinity, c = 0.0, cp = 0.0
            for b in ps { pico = max(pico, b.alto); if pico - b.bajo > c { c = pico - b.bajo; cp = pico > 0 ? min(1, c / pico) : 0 } }
            return (c, cp)
        }()
        let deficit = ps.filter { $0.disp < 0 }.count
        let items: [(String, String, String, Bool?)] = [
            (gr("kSaldo"), Plata.texto(fin), "", nil),
            (gr("kCambio"), (dif >= 0 ? "▲ " : "▼ ") + Plata.texto(abs(dif)), ini > 0 ? (dif >= 0 ? "+" : "−") + "\(Int((abs(dif / ini) * 100).rounded())) %" : "", dif >= 0),
            (gr("kCumbre"), Plata.texto(cumbre?.alto ?? 0), cumbre?.etiqueta ?? "", nil),
            (gr("kAhorro"), ing > 0 ? "\(Int((constr / ing * 100).rounded())) %" : "—", gr("kAhorroSub"), ing > 0 ? constr / ing >= 0.2 : nil),
            (gr("kGasto"), ing > 0 ? "\(Int((gas / ing * 100).rounded())) %" : "—", gr("kGastoSub"), ing > 0 && gas / ing > 0.9 ? false : nil),
            (gr("kColchon"), colchon.map { gr("kColchonV", ["n": String(format: "%.1f", locale: .current, max(0, $0))]) } ?? "—", gr("kColchonSub"), colchon.map { $0 >= 3 ? true : $0 < 1 ? false : nil } ?? nil),
            (gr("kGasProm", ["p": porTxt]), Plata.texto(gasProm), cvG.map { gr("kVar", ["v": "\(Int(($0 * 100).rounded())) %"]) + " · " + gr($0 < 0.15 ? "estable" : $0 < 0.35 ? "moderada" : "alta") } ?? "", nil),
            (gr("kCaida"), caida > 0 ? "−" + Plata.texto(caida) + (caidaP > 0 ? "  −\(Int((caidaP * 100).rounded())) %" : "") : gr("sinCaidas"), gr("deficitN", ["n": deficit]), caidaP > 0.2 ? false : nil),
        ]
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 140), spacing: 8)], spacing: 8) {
            ForEach(items, id: \.0) { it in
                VStack(alignment: .leading, spacing: 2) {
                    Text(it.0).font(.caption2).foregroundStyle(Tema.tintaSuave)
                    Text(it.1).font(.subheadline.weight(.semibold).monospacedDigit()).foregroundStyle(it.3 == true ? Tema.ok : it.3 == false ? Tema.burdeos : Tema.tinta)
                    if !it.2.isEmpty { Text(it.2).font(.caption2).foregroundStyle(Tema.tintaSuave) }
                }
                .frame(maxWidth: .infinity, alignment: .leading).padding(8)
                .background(Tema.linea.opacity(0.25), in: RoundedRectangle(cornerRadius: 10))
                .accessibilityElement(children: .combine)
            }
        }
        .padding(.top, 4)
    }

    private func corto(_ v: Double) -> String {
        let a = abs(v), f = NumberFormatter(); f.numberStyle = .decimal
        func nf(_ x: Double, _ d: Int) -> String { f.maximumFractionDigits = d; return f.string(from: x as NSNumber) ?? "\(x)" }
        return (v < 0 ? "−" : "") + (a >= 1e6 ? nf(a / 1e6, 1) + " M" : a >= 1e3 ? nf(a / 1e3, 0) + " k" : nf(a, 0))
    }

    /// El saldo acumulado y lo construido al cierre de cada periodo (con los fijos de cada mes), con sus sumas.
    private func puntos() -> [Punto] {
        let dias = Movs.dias("")
        guard !dias.isEmpty else { return [] }
        func clave(_ f: String) -> String {
            switch periodo {
            case .dias: return f
            case .meses: return String(f.prefix(7))
            case .anios: return String(f.prefix(4))
            case .semanas:
                var c = Calendar(identifier: .iso8601); c.timeZone = .current
                let d = Fecha.de(f) ?? Date()
                return String(format: "%d-W%02d", c.component(.yearForWeekOfYear, from: d), c.component(.weekOfYear, from: d))
            }
        }
        var saldo = 0.0, patr = 0.0, orden: [String] = [], acum: [String: Punto] = [:]
        for f in dias where f <= Fecha.iso() {
            let k = clave(f)
            var p = acum[k] ?? Punto(id: k, etiqueta: k, saldo: saldo, patrimonio: patr, alto: saldo, bajo: saldo, abre: saldo)
            if acum[k] == nil { orden.append(k) }
            for m in Movs.del(f) {
                switch m.t {
                case "ing": saldo += m.m; p.ing += m.m
                case "gas": saldo -= m.m; p.gas += m.m
                case "gen": saldo -= m.m; p.gen += m.m
                case "aho": saldo -= m.m; patr += m.m; p.aho += m.m
                case "inv": saldo -= m.m; patr += m.m; p.inv += m.m
                default: break
                }
            }
            p.alto = max(p.alto, saldo); p.bajo = min(p.bajo, saldo)
            acum[k] = Punto(id: k, etiqueta: k, saldo: saldo, patrimonio: patr, ing: p.ing, gas: p.gas, aho: p.aho, inv: p.inv, gen: p.gen, alto: p.alto, bajo: p.bajo, abre: p.abre)
        }
        let ultimos = orden.suffix(grande ? (periodo == .dias ? 180 : periodo == .semanas ? 104 : 60) : (periodo == .dias ? 60 : periodo == .semanas ? 26 : 24))
        return ultimos.map { k in
            let x = acum[k]!
            let et: String
            switch periodo {
            case .meses: let p = k.split(separator: "-").compactMap { Int($0) }; et = String(Fecha.nombreMes(p[1]).prefix(3)) + " " + String(String(p[0]).suffix(2))
            case .dias: et = String(k.suffix(5))
            default: et = k
            }
            return Punto(id: k, etiqueta: et, saldo: x.saldo, patrimonio: x.patrimonio, ing: x.ing, gas: x.gas, aho: x.aho, inv: x.inv, gen: x.gen, alto: x.alto, bajo: x.bajo, abre: x.abre)
        }
    }
}
