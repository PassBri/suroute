import SwiftUI

/// «Tus topes mes a mes» (igual que la web, topesMesTabla en 64-habitos.js, y Android, TopesMes.kt):
/// cada bolsillo de gastos en una fila, sus meses en columnas y su tope al lado. El tope es el de cada mes (Ajusta tus gastos);
/// el del periodo es ese tope por los meses que ya pasaron. Lo que pasó el tope se marca con ▲ (no solo con color).
@MainActor
enum TopesMes {
    struct Fila: Identifiable { let c: String, nom: String, v: [Double], tope: Double; var id: String { c }; var tot: Double { v.reduce(0, +) } }
    struct Datos {
        let ms: [String], filas: [Fila]
        var n: Int { ms.count }
        var conTope: [Fila] { filas.filter { $0.tope > 0 } }
        var porMes: [Double] { ms.indices.map { i in filas.reduce(0) { $0 + $1.v[i] } } }
        var topeMes: Double { conTope.reduce(0) { $0 + $1.tope } }
        var tot: Double { filas.reduce(0) { $0 + $1.tot } }
        var topeT: Double { topeMes * Double(n) }
        var totConTope: Double { conTope.reduce(0) { $0 + $1.tot } }
        var pasados: Int { filas.reduce(0) { a, f in a + (f.tope > 0 ? f.v.filter { $0 > f.tope }.count : 0) } }
        var varios: Bool { Set(ms.map { $0.prefix(4) }).count > 1 }
    }

    static func datos(_ meses: [String]) -> Datos? {
        let hoy = Fecha.iso(), hoyYm = String(hoy.prefix(7))
        let ms = Array(Array(Set(meses)).filter { $0 <= hoyYm }.sorted().suffix(12))
        guard !ms.isEmpty else { return nil }
        let porMes: [[String: Double]] = ms.map { m in var c: [String: Double] = [:]
            for d in Movs.dias(m) where d <= hoy { for x in Movs.del(d) where x.t == "gas" { c[x.c, default: 0] += x.m } }
            return c }
        let tp = Bolsos.topes()
        let filas = TipoMov.gas.conQuitadas.map { c in Fila(c: c, nom: TipoMov.gas.nombreCat(c), v: porMes.map { ($0[c] ?? 0).rounded() }, tope: tp["gas:\(c)"] ?? 0) }
            .filter { $0.tot > 0 || $0.tope > 0 }.sorted { $0.tot > $1.tot }
        return filas.isEmpty ? nil : Datos(ms: ms, filas: filas)
    }

    /// Cifra corta: «1,2 M», «548 k».
    static func corta(_ v: Double) -> String {
        let a = abs(v), f = NumberFormatter(); f.numberStyle = .decimal; f.minimumFractionDigits = 0
        func n(_ x: Double, _ d: Int) -> String { f.maximumFractionDigits = d; return f.string(from: NSNumber(value: x)) ?? "\(x)" }
        let t = a >= 1e9 ? n(a / 1e9, a >= 1e10 ? 0 : 1) + " B" : a >= 1e6 ? n(a / 1e6, a >= 1e7 ? 0 : 1) + " M" : a >= 1e3 ? n(a / 1e3, a >= 1e4 ? 0 : 1) + " k" : n(a, 0)
        return (v < 0 ? "−" : "") + t
    }
    static func mes(_ ym: String, _ varios: Bool) -> String {
        String(Fecha.nombreMes(Int(ym.suffix(2)) ?? 1).prefix(3)) + (varios ? " " + String(ym.prefix(4).suffix(2)) : "")
    }
    static func nota(_ d: Datos) -> String {
        if d.conTope.isEmpty { return L("tm_sin_topes") }
        return L("tm_nota", d.n, d.n) + " " + (d.pasados > 0 ? L("tm_pasados", d.pasados) : L("tm_ninguno")) + (d.conTope.count < d.filas.count ? " " + L("tm_parcial") : "")
    }
    /// Texto de la diferencia y su tono: -1 se pasó, 1 va bien, 0 sin tope.
    static func dif(_ tope: Double, _ tot: Double, _ f: (Double) -> String) -> (String, Int) {
        if tope <= 0 { return (L("tm_sin"), 0) }
        let x = tope - tot
        return abs(x) < 1000 ? (L("tm_justo"), 1) : x < 0 ? (L("tm_mas", f(-x)), -1) : (L("tm_menos", f(x)), 1)
    }

    /// Para el informe PDF (cifras cortas para que quepan los 12 meses).
    static func html(_ meses: [String]) -> String {
        guard let d = datos(meses) else { return "" }
        func esc(_ s: String) -> String { s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;") }
        func celda(_ v: Double, _ tope: Double) -> String { tope > 0 && v > tope ? "<td class=\"n mal\">\(esc(corta(v))) ▲</td>" : v > 0 ? "<td class=\"n\">\(esc(corta(v)))</td>" : "<td class=\"n suave\">—</td>" }
        func td(_ t: (String, Int)) -> String { "<td class=\"n \(t.1 == -1 ? "mal" : t.1 == 1 ? "bien" : "suave")\">\(esc(t.0))</td>" }
        let todos = d.conTope.count == d.filas.count
        var h = "<h3 class=\"hb-h\">\(esc(L("tm_t")))</h3><p class=\"hb-nota\">\(esc(L("tm_que")))</p><div class=\"tm-pdf\"><table class=\"tm-t\"><thead><tr><th>\(esc(L("hb_c_bolsillo")))</th><th class=\"n\">\(esc(L("tm_c_tope")))</th>"
        h += d.ms.map { "<th class=\"n\">\(esc(mes($0, d.varios)))</th>" }.joined()
        h += "<th class=\"n\">\(esc(L("cu_total")))</th><th class=\"n\">\(esc(L("tm_c_tope_t")))</th><th class=\"n\">\(esc(L("tm_c_dif")))</th></tr></thead><tbody>"
        for x in d.filas {
            h += "<tr><th scope=\"row\">\(esc(x.nom))</th><td class=\"n\">\(x.tope > 0 ? esc(corta(x.tope)) : "—")</td>" + x.v.map { celda($0, x.tope) }.joined()
                + "<td class=\"n\"><b>\(esc(corta(x.tot)))</b></td><td class=\"n\">\(x.tope > 0 ? esc(corta(x.tope * Double(d.n))) : "—")</td>\(td(dif(x.tope, x.tot, corta)))</tr>"
        }
        h += "</tbody><tfoot><tr><th scope=\"row\">\(esc(L("cu_total")))</th><td class=\"n\">\(d.topeMes > 0 ? esc(corta(d.topeMes)) : "—")</td>" + d.porMes.map { celda($0, todos ? d.topeMes : 0) }.joined()
            + "<td class=\"n\"><b>\(esc(corta(d.tot)))</b></td><td class=\"n\">\(d.topeT > 0 ? esc(corta(d.topeT)) : "—")</td>\(d.conTope.isEmpty ? "<td class=\"n\"></td>" : td(dif(d.topeT, d.totConTope, corta)))</tr></tfoot></table></div>"
        h += "<p class=\"hb-nota\">\(esc(nota(d)))</p>"
        return h
    }
}

/// En la vista del año: un mapa de calor (igual que la web, topesMesMapa). Cada bolsillo es una fila de casillas por mes,
/// coloreadas según su tope (dentro, hasta 20 % encima, más del 20 % encima, sin tope); al final, su promedio al mes y cuánto se aleja del tope.
struct TopesMesHoja: View {
    let meses: [String]
    @State private var ajustar = false
    private let wNom: CGFloat = 112, wMes: CGFloat = 54, wFin: CGFloat = 120, alto: CGFloat = 44

    private enum Nivel { case vacio, sin, ok, cerca, pasa }
    private func nivel(_ v: Double, _ tope: Double) -> Nivel { v <= 0 ? .vacio : tope <= 0 ? .sin : v <= tope ? .ok : v <= tope * 1.2 ? .cerca : .pasa }
    private func fondo(_ k: Nivel) -> Color {
        switch k { case .ok: return Tema.ok.opacity(0.22); case .cerca: return Tema.oro.opacity(0.32); case .pasa: return Tema.burdeos.opacity(0.26); case .sin: return Tema.linea.opacity(0.7); case .vacio: return .clear }
    }
    private func promDe(_ f: TopesMes.Fila, _ n: Int) -> Double { let m = f.v.filter { $0 > 0 }.count; return m > 0 ? f.tot / Double(m) : 0 }

    var body: some View {
        if let d = TopesMes.datos(meses) {
            let todos = d.conTope.count == d.filas.count
            let exceso: (TopesMes.Fila) -> Double = { $0.tope > 0 ? promDe($0, d.n) - $0.tope : -Double.infinity }
            let filas = d.filas.sorted { a, b in
                let ta = a.tope > 0, tb = b.tope > 0
                if ta != tb { return ta }
                let ea = exceso(a), eb = exceso(b)
                return ea != eb ? ea > eb : a.tot > b.tot
            }
            let seVan = d.filas.filter { $0.tope > 0 && promDe($0, d.n) > $0.tope }.count
            let siempre = d.filas.filter { f in let c = f.v.filter { $0 > 0 }; return f.tope > 0 && c.count >= 2 && c.allSatisfy { $0 > f.tope } }.map { "«\($0.nom)»" }
            let promTot = d.tot / Double(max(d.n, 1))
            Hoja {
                HStack {
                    Text(L("tm_t")).font(.headline)
                    Spacer()
                    Button { ajustar = true } label: { Label(L("aj_btn"), systemImage: "slider.horizontal.3").font(.subheadline) }.buttonStyle(.bordered).tint(Tema.burdeos)
                }
                Fluir(espacio: 8) {
                    if d.conTope.isEmpty { chip(L("tm_sin_topes")) } else {
                        chip(L("tmm_con", d.conTope.count, d.filas.count))
                        chip(L("tmm_sevan", seVan))
                        chip(L("tmm_meses", d.pasados))
                    }
                    chip(L("tmm_gastas", Plata.texto(promTot.rounded())) + (d.topeMes > 0 ? " · " + L("tmm_topes", Plata.texto(d.topeMes)) : ""))
                }
                Fluir(espacio: 12) {
                    ley(.ok, L("tmm_ok")); ley(.cerca, L("tmm_cerca")); ley(.pasa, L("tmm_pasa")); ley(.sin, L("tmm_sin"))
                }.accessibilityHidden(true)
                HStack(alignment: .top, spacing: 0) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(L("hb_c_bolsillo")).font(.caption2).foregroundStyle(Tema.tintaSuave).frame(width: wNom, height: 22, alignment: .leading)
                        ForEach(filas) { x in nombre(x.nom, x.tope > 0 ? L("tmm_tope", TopesMes.corta(x.tope)) : L("tmm_sin"), total: false) }
                        nombre(L("cu_total"), d.topeMes > 0 ? L("tmm_topes", TopesMes.corta(d.topeMes)) : L("tmm_sin"), total: true)
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        VStack(alignment: .leading, spacing: 4) {
                            HStack(spacing: 4) {
                                ForEach(d.ms, id: \.self) { Text(TopesMes.mes($0, d.varios)).font(.caption2).foregroundStyle(Tema.tintaSuave).frame(width: wMes, height: 22) }
                                Text(L("tmm_al_mes")).font(.caption2).foregroundStyle(Tema.tintaSuave).frame(width: wFin, height: 22, alignment: .trailing)
                            }
                            ForEach(filas) { x in
                                HStack(spacing: 4) {
                                    ForEach(Array(x.v.enumerated()), id: \.offset) { casilla($0.element, x.tope, x.nom, d.ms[$0.offset], d.varios) }
                                    fin(promDe(x, d.n), x.tope)
                                }
                            }
                            HStack(spacing: 4) {
                                ForEach(Array(d.porMes.enumerated()), id: \.offset) { casilla($0.element, todos ? d.topeMes : 0, L("cu_total"), d.ms[$0.offset], d.varios) }
                                fin(promTot, todos ? d.topeMes : 0, total: true)
                            }
                            .padding(.top, 4)
                        }
                    }
                }
                if !siempre.isEmpty {
                    Label { Text(L("tmm_siempre", siempre.joined(separator: ", "))).font(.footnote) } icon: { Image(systemName: "info.circle") }
                        .padding(10).frame(maxWidth: .infinity, alignment: .leading)
                        .background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 12))
                }
            }
            .sheet(isPresented: $ajustar) { AjustarGastosHoja() }
        }
    }
    private func chip(_ t: String) -> some View {
        Text(t).font(.caption).padding(.horizontal, 10).padding(.vertical, 5).background(Tema.linea.opacity(0.45), in: Capsule())
    }
    private func ley(_ k: Nivel, _ t: String) -> some View {
        HStack(spacing: 5) { RoundedRectangle(cornerRadius: 3).fill(fondo(k)).frame(width: 12, height: 12); Text(t).font(.caption2).foregroundStyle(Tema.tintaSuave) }
    }
    private func nombre(_ n: String, _ sub: String, total: Bool) -> some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(n).font(.caption.weight(total ? .bold : .semibold)).lineLimit(1)
            Text(sub).font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave).lineLimit(1)
        }
        .frame(width: wNom, height: alto, alignment: .leading)
        .padding(.top, total ? 4 : 0)
    }
    private func casilla(_ v: Double, _ tope: Double, _ nom: String, _ ym: String, _ varios: Bool) -> some View {
        let k = nivel(v, tope)
        let et = v <= 0 ? "\(nom), \(TopesMes.mes(ym, varios)): —" : "\(nom), \(TopesMes.mes(ym, varios)): \(Plata.texto(v))" + (k == .cerca || k == .pasa ? " · " + L("tm_pasa", Plata.texto(v - tope)) : "")
        return Text(v > 0 ? TopesMes.corta(v) : "")
            .font(.caption2.monospacedDigit().weight(k == .pasa ? .semibold : .regular))
            .foregroundStyle(Tema.tinta)
            .frame(width: wMes, height: alto)
            .background(fondo(k), in: RoundedRectangle(cornerRadius: 8))
            .overlay(RoundedRectangle(cornerRadius: 8).stroke(k == .vacio ? Tema.linea : .clear, style: StrokeStyle(lineWidth: 1, dash: [3, 3])))
            .accessibilityElement().accessibilityLabel(et)
    }
    private func fin(_ prom: Double, _ tope: Double, total: Bool = false) -> some View {
        let r = prom - tope
        let (t, c): (String, Color) = tope <= 0 ? (L("tmm_sin"), Tema.tintaSuave) : abs(r) < 1000 ? (L("tm_justo"), Tema.ok) : r > 0 ? ("+" + TopesMes.corta(r.rounded()), Tema.burdeos) : ("−" + TopesMes.corta((-r).rounded()), Tema.ok)
        return HStack(spacing: 6) {
            Spacer(minLength: 0)
            Text(TopesMes.corta(prom.rounded())).font(.caption.monospacedDigit().weight(total ? .bold : .semibold))
            Text(t).font(.caption2.monospacedDigit().weight(.semibold)).foregroundStyle(c)
                .padding(.horizontal, 7).padding(.vertical, 3).background(c.opacity(0.14), in: Capsule())
        }
        .frame(width: wFin, height: alto)
    }
}
