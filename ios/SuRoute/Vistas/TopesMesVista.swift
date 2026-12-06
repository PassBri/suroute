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

/// En la vista del año: la tabla con desplazamiento lateral y el nombre del bolsillo fijo a la izquierda.
struct TopesMesHoja: View {
    let meses: [String]
    @State private var ajustar = false
    private let alto: CGFloat = 40
    var body: some View {
        if let d = TopesMes.datos(meses) {
            let todos = d.conTope.count == d.filas.count
            Hoja {
                HStack {
                    Text(L("tm_t")).font(.headline)
                    Spacer()
                    Button { ajustar = true } label: { Label(L("aj_btn"), systemImage: "slider.horizontal.3").font(.subheadline) }.buttonStyle(.bordered).tint(Tema.burdeos)
                }
                Text(L("tm_que")).font(.footnote).padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.linea.opacity(0.35), in: RoundedRectangle(cornerRadius: 12))
                HStack(alignment: .top, spacing: 0) {
                    VStack(alignment: .leading, spacing: 0) {
                        celda(L("hb_c_bolsillo"), 112, color: Tema.tintaSuave, fin: false)
                        ForEach(d.filas) { x in Divider(); celda(x.nom, 112, fin: false) }
                        Divider(); celda(L("cu_total"), 112, negrita: true, fin: false)
                    }
                    ScrollView(.horizontal, showsIndicators: true) {
                        VStack(alignment: .leading, spacing: 0) {
                            HStack(spacing: 0) {
                                celda(L("tm_c_tope"), 100, color: Tema.tintaSuave)
                                ForEach(d.ms, id: \.self) { celda(TopesMes.mes($0, d.varios), 70, color: Tema.tintaSuave) }
                                celda(L("cu_total"), 100, color: Tema.tintaSuave); celda(L("tm_c_tope_t"), 116, color: Tema.tintaSuave); celda(L("tm_c_dif"), 150, color: Tema.tintaSuave)
                            }
                            ForEach(d.filas) { x in
                                Divider()
                                HStack(spacing: 0) {
                                    celda(x.tope > 0 ? Plata.texto(x.tope) : "—", 100, color: x.tope > 0 ? Tema.tinta : Tema.tintaSuave)
                                    ForEach(Array(x.v.enumerated()), id: \.offset) { mes($0.element, x.tope) }
                                    celda(Plata.texto(x.tot), 100, negrita: true)
                                    celda(x.tope > 0 ? Plata.texto(x.tope * Double(d.n)) : "—", 116, color: x.tope > 0 ? Tema.tinta : Tema.tintaSuave)
                                    dif(x.tope, x.tot)
                                }
                            }
                            Divider()
                            HStack(spacing: 0) {
                                celda(d.topeMes > 0 ? Plata.texto(d.topeMes) : "—", 100, negrita: true)
                                ForEach(Array(d.porMes.enumerated()), id: \.offset) { mes($0.element, todos ? d.topeMes : 0) }
                                celda(Plata.texto(d.tot), 100, negrita: true)
                                celda(d.topeT > 0 ? Plata.texto(d.topeT) : "—", 116, negrita: true)
                                if d.conTope.isEmpty { Spacer().frame(width: 150) } else { dif(d.topeT, d.totConTope) }
                            }
                        }
                    }
                }
                Text(TopesMes.nota(d)).font(.footnote).foregroundStyle(Tema.tintaSuave)
            }
            .sheet(isPresented: $ajustar) { AjustarGastosHoja() }
        }
    }
    private func celda(_ t: String, _ w: CGFloat, color: Color = Tema.tinta, negrita: Bool = false, fin: Bool = true) -> some View {
        Text(t).font(.caption.monospacedDigit().weight(negrita ? .semibold : .regular)).foregroundStyle(color).lineLimit(1).truncationMode(.tail)
            .frame(width: w, height: alto, alignment: fin ? .trailing : .leading).padding(.horizontal, 4)
    }
    private func mes(_ v: Double, _ tope: Double) -> some View {
        let pasa = tope > 0 && v > tope
        return celda(v > 0 ? TopesMes.corta(v) + (pasa ? " ▲" : "") : "—", 70, color: pasa ? .red : v > 0 ? Tema.tinta : Tema.tintaSuave, negrita: pasa)
            .accessibilityLabel(pasa ? L("tm_pasa", Plata.texto(v - tope)) : (v > 0 ? Plata.texto(v) : "—"))
    }
    private func dif(_ tope: Double, _ tot: Double) -> some View {
        let (t, k) = TopesMes.dif(tope, tot, Plata.texto)
        return celda(t, 150, color: k == -1 ? .red : k == 1 ? Tema.ok : Tema.tintaSuave, negrita: k == -1)
    }
}
