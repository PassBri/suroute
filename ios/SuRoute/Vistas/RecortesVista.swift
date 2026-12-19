import SwiftUI

/// «¿Dónde recortar?» (igual que recortesHoja en la web y RecortesCard en Android): cada categoría de gasto con sus
/// 12 meses, el mes elegido frente al promedio de los 3 meses anteriores con datos, cuánto queda libre si el próximo
/// mes vuelve a ese promedio, y el año en una franja (una barra apilada por mes). Solo reglas, sin IA.
@MainActor enum Recortes {
    struct Mes { let m: Int; let c: [String: Double]; var total: Double { c.values.reduce(0, +) } }
    struct Cat: Identifiable {
        let k: String, serie: [Double], anual: Double, este: Double, prom: Double?
        var id: String { k }
        var dif: Double? { prom.map { este - $0 } }
    }
    struct Datos {
        let a: Int, foco: Int, ultimo: Int, meses: [Mes], previos: Int, cats: [Cat]
        var subieron: [Cat] {
            let xs = cats.filter { c in guard let d = c.dif else { return false }; return d > 0 && d >= max(1, (c.prom ?? 0) * 0.1) }
            return Array(xs.sorted { ($0.dif ?? 0) > ($1.dif ?? 0) }.prefix(3))
        }
        var ahorro: Double { subieron.reduce(0) { $0 + ($1.dif ?? 0) } }
    }

    /// Gastos por categoría de un mes "YYYY-MM" (solo días que ya pasaron).
    static func gastos(_ ym: String) -> [String: Double] {
        var c: [String: Double] = [:]
        let hoy = Fecha.iso()
        for f in Movs.dias(ym) where f <= hoy { for m in Movs.del(f) where m.t == "gas" && m.m > 0 { c[m.c, default: 0] += m.m } }
        return c
    }

    static func de(_ a: Int, foco mFoco: Int?) -> Datos? {
        let hoyA = Calendar.current.component(.year, from: Date()), hoyM = Calendar.current.component(.month, from: Date())
        let ultimo = a < hoyA ? 12 : (a > hoyA ? 0 : hoyM)
        let meses = (1...12).map { m in Mes(m: m, c: gastos(String(format: "%04d-%02d", a, m))) }
        let conDatos = meses.filter { $0.total > 0 && $0.m <= max(ultimo, 1) }
        guard let ult = conDatos.last else { return nil }
        let foco = mFoco ?? ult.m
        let previos = Array(meses.filter { $0.m < foco && $0.total > 0 }.suffix(3))
        var anual: [String: Double] = [:]
        for x in meses { for (k, v) in x.c { anual[k, default: 0] += v } }
        let orden = anual.sorted { $0.value > $1.value }
        let cats: [Cat] = orden.map { kv in
            let prom: Double? = previos.isEmpty ? nil : previos.reduce(0) { $0 + ($1.c[kv.key] ?? 0) } / Double(previos.count)
            return Cat(k: kv.key, serie: meses.map { $0.c[kv.key] ?? 0 }, anual: kv.value, este: meses[foco - 1].c[kv.key] ?? 0, prom: prom)
        }
        return Datos(a: a, foco: foco, ultimo: ultimo, meses: meses, previos: previos.count, cats: cats)
    }
}

struct RecortesHoja: View {
    @Environment(Almacen.self) private var a
    let anio: Int
    var foco: Int? = nil
    private let colores: [Color] = ([0x6B2A1A, 0x2F5D7C, 0x86683A, 0x5E9C6E, 0x6A4A7E, 0xA0522D, 0x3E5868, 0x98A6AD] as [UInt32]).map { Color.dinamico($0, $0) }
    private let rojo = Color.dinamico(0xA3361F, 0xE58B73), verde = Color.dinamico(0x3F7A55, 0x8CC796)

    private func nom(_ k: String) -> String { TipoMov.gas.nombreCat(k) }
    private func mesFrase(_ m: Int) -> String {
        let n = Fecha.nombreMes(m)
        return ["es", "pt", "fr", "it", "ru"].contains(Locale.current.language.languageCode?.identifier ?? "es") ? n.lowercased() : n
    }
    private func mesCorto(_ m: Int) -> String {
        let f = DateFormatter(); f.locale = .current
        return f.shortStandaloneMonthSymbols[max(0, min(11, m - 1))].replacingOccurrences(of: ".", with: "").capitalizedPrimeraLetra
    }
    private func unirY(_ xs: [String]) -> String { xs.count <= 1 ? xs.joined() : L("rc_lista_y", xs.dropLast().joined(separator: ", "), xs.last ?? "") }
    private func ym(_ d: Recortes.Datos, _ m: Int) -> String { String(format: "%04d-%02d", d.a, m) }

    var body: some View {
        let _ = a.version
        Hoja {
            Text(L("rc_titulo")).font(.headline)
            Text(L("rc_sub", String(anio))).font(.footnote).foregroundStyle(Tema.tintaSuave)
            if let d = Recortes.de(anio, foco: foco) { contenido(d) }
            else { Text(L("rc_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave).padding(.top, 4) }
        }
    }

    @ViewBuilder private func contenido(_ d: Recortes.Datos) -> some View {
        Text(intro(d) + " " + L("rc_toca")).font(.footnote).foregroundStyle(Tema.tintaSuave)
        consejo(d).padding(.vertical, 4)
        ForEach(Array(d.cats.prefix(12))) { c in
            if c.id != d.cats.first?.id { Divider().overlay(Tema.linea) }
            filaCat(c, d)
        }
        if d.cats.count > 12 { Text(L("rc_mas_cats", d.cats.count - 12)).font(.footnote).foregroundStyle(Tema.tintaSuave) }
        Text(L("rc_franja")).font(.subheadline.weight(.semibold)).padding(.top, 12)
        Text(L("rc_franja_ayuda")).font(.footnote).foregroundStyle(Tema.tintaSuave)
        franja(d)
        leyenda(d)
    }

    private func intro(_ d: Recortes.Datos) -> String {
        switch d.previos {
        case 0: return L("rc_solo", mesFrase(d.foco))
        case 1: return L("rc_frente_1", Fecha.nombreMes(d.foco))
        default: return L("rc_frente_n", Fecha.nombreMes(d.foco), d.previos)
        }
    }

    @ViewBuilder private func consejo(_ d: Recortes.Datos) -> some View {
        let sub = d.subieron, nm = mesFrase(d.foco)
        if d.previos == 0 || sub.isEmpty {
            let bien = d.previos > 0
            Label(bien ? L("rc_bien", nm) : L("rc_sin_previos", nm), systemImage: bien ? "checkmark.circle" : "info.circle")
                .font(.footnote).foregroundStyle(Tema.tinta)
                .padding(10).frame(maxWidth: .infinity, alignment: .leading)
                .background(Tema.linea.opacity(0.25), in: RoundedRectangle(cornerRadius: 12))
        } else {
            VStack(alignment: .leading, spacing: 4) {
                Text(L("rc_mas", nm, unirY(sub.map { nom($0.k) }))).font(.subheadline.weight(.semibold))
                Text(L(sub.count > 1 ? "rc_vuelve" : "rc_vuelve_1", Plata.texto(d.ahorro.rounded()))).font(.subheadline)
            }
            .foregroundStyle(Tema.tinta)
            .padding(14).frame(maxWidth: .infinity, alignment: .leading)
            .background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 14))
        }
    }

    @ViewBuilder private func cambio(_ c: Recortes.Cat) -> some View {
        if let dif = c.dif {
            let prom = c.prom ?? 0
            if abs(dif) < max(1, prom * 0.05) {
                Text(L("rc_igual")).font(.caption).foregroundStyle(Tema.tintaSuave)
            } else {
                let pct = prom > 0 ? " (\(dif > 0 ? "+" : "−")\(Int((abs(dif) / prom * 100).rounded())) %)" : ""
                Text((dif > 0 ? "▲ " : "▼ ") + Plata.texto(abs(dif)) + pct)
                    .font(.caption.monospacedDigit().weight(dif > 0 ? .semibold : .regular)).foregroundStyle(dif > 0 ? rojo : verde)
            }
        } else {
            Text("—").font(.caption).foregroundStyle(Tema.tintaSuave)
        }
    }

    private func barras(_ c: Recortes.Cat, _ d: Recortes.Datos) -> some View {
        let mx = max(c.serie.max() ?? 0, 1), tope = max(d.ultimo, d.foco)
        return HStack(alignment: .bottom, spacing: 2) {
            ForEach(0..<12, id: \.self) { j in
                barra(v: c.serie[j], mx: mx, color: j + 1 == d.foco ? Tema.burdeos : (j + 1 > tope ? Color.clear : Tema.tinta.opacity(0.22)))
            }
        }
        .frame(height: 22)
        .accessibilityHidden(true)
    }
    private func barra(v: Double, mx: Double, color: Color) -> some View {
        GeometryReader { g in
            VStack(spacing: 0) {
                Spacer(minLength: 0)
                UnevenRoundedRectangle(topLeadingRadius: 2, topTrailingRadius: 2).fill(color)
                    .frame(height: v > 0 ? g.size.height * max(0.08, v / mx) : 0)
            }
        }
    }

    private func filaCat(_ c: Recortes.Cat, _ d: Recortes.Datos) -> some View {
        NavigationLink(value: RutaFin.registroCat(.mes, ym(d, d.foco) + "-01", "gas:\(c.k)")) {
            VStack(alignment: .leading, spacing: 4) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 1) {
                        Text(nom(c.k)).font(.subheadline).foregroundStyle(Tema.tinta).lineLimit(1)
                        Text(L("rc_anio", Plata.texto(c.anual))).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    Spacer(minLength: 8)
                    VStack(alignment: .trailing, spacing: 1) {
                        Text(Plata.texto(c.este)).font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(Tema.tinta)
                        cambio(c)
                    }
                }
                barras(c, d)
            }
            .padding(.vertical, 6).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func idx(_ k: String, _ top: [String]) -> Int { top.firstIndex(of: k) ?? 7 }
    /// El ancho de un trozo de la barra del mes: la barra mide lo que gastó frente al mes más alto, menos los huecos de 2 pt.
    private func ancho(_ w: CGFloat, _ x: Recortes.Mes, _ v: Double, _ maxMes: Double, _ n: Int) -> CGFloat {
        let barra: CGFloat = w * CGFloat(max(0.04, x.total / maxMes))
        let huecos: CGFloat = CGFloat(2 * max(0, n - 1))
        return max(1, (barra - huecos) * CGFloat(v / max(x.total, 1)))
    }

    private func franja(_ d: Recortes.Datos) -> some View {
        let top = d.cats.prefix(7).map(\.k), maxMes = max(d.meses.map(\.total).max() ?? 0, 1)
        return VStack(spacing: 2) {
            ForEach(d.meses, id: \.m) { x in filaMes(x, d, top, maxMes) }
        }
    }

    @ViewBuilder private func filaMes(_ x: Recortes.Mes, _ d: Recortes.Datos, _ top: [String], _ maxMes: Double) -> some View {
        let act = x.m == d.foco
        let partes = x.c.sorted { idx($0.key, top) < idx($1.key, top) }
        let desc = Fecha.nombreMes(x.m) + ": " + (x.total > 0 ? partes.map { "\(nom($0.key)) \(Int(($0.value / x.total * 100).rounded())) %" }.joined(separator: ", ") : L("rc_sin_gastos"))
        let fila = HStack(spacing: 8) {
            Text(mesCorto(x.m)).font(.subheadline.weight(act ? .bold : .regular)).foregroundStyle(act ? Tema.tinta : Tema.tintaSuave).frame(width: 40, alignment: .leading)
            GeometryReader { g in
                HStack(spacing: 2) {
                    ForEach(Array(partes.enumerated()), id: \.offset) { _, p in
                        Rectangle().fill(colores[idx(p.key, top)]).frame(width: ancho(g.size.width, x, p.value, maxMes, partes.count))
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 4))
                .frame(height: 16).frame(maxHeight: .infinity)
            }
            .frame(height: 16)
            Text(x.total > 0 ? TopesMes.corta(x.total) : "—").font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(Tema.tinta).frame(width: 64, alignment: .trailing)
        }
        .padding(.horizontal, 6).frame(minHeight: 40)
        .background(act ? Tema.oroSuave : Color.clear, in: RoundedRectangle(cornerRadius: 8))
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore).accessibilityLabel(desc)
        if x.total > 0 {
            NavigationLink(value: RutaFin.mes(ym(d, x.m))) { fila }.buttonStyle(.plain)
        } else { fila }
    }

    private func leyenda(_ d: Recortes.Datos) -> some View {
        var items: [(String, Color)] = d.cats.prefix(7).enumerated().map { (nom($0.element.k), colores[$0.offset]) }
        if d.cats.count > 7 { items.append((L("rc_otras"), colores[7])) }
        return VStack(alignment: .leading, spacing: 4) {
            ForEach(Array(items.enumerated()), id: \.offset) { _, it in
                HStack(spacing: 6) {
                    RoundedRectangle(cornerRadius: 3).fill(it.1).frame(width: 10, height: 10)
                    Text(it.0).font(.caption).foregroundStyle(Tema.tintaSuave)
                }
            }
        }
        .padding(.top, 6)
    }
}
