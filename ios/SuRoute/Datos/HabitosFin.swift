import Foundation

/// Costo de vida y hábitos para el PDF del análisis (igual que la web, 64-habitos.js, y Android, HabitosFin.kt):
/// costo de vida, cómo dividir los gastos, en qué se gasta de más, plan de 4 semanas, hábitos y consejos.
@MainActor
enum HabitosFin {
    /// Lo sano de cada bolsillo de gasto, como parte del ingreso (los mismos del diagnóstico).
    static let sano: [String: Double] = ["hogar": 0.35, "alimentacion": 0.15, "transporte": 0.15, "salud": 0.1, "educacion": 0.15, "familia": 0.1, "deudas": 0.3,
                                         "diversion": 0.1, "compras": 0.05, "suscripciones": 0.03, "hormiga": 0.03, "otro": 0.1]
    static func html(_ meses: [String]) -> String {
        func esc(_ s: String) -> String { s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;") }
        func g(_ k: String, _ a: CVarArg...) -> String { esc(String(format: L(k), arguments: a)) }
        func red(_ v: Double) -> Double { (v / 100).rounded() * 100 }
        func pct(_ v: Double) -> Int { Int((v * 100).rounded()) }
        let P = Plata.texto
        let hoy = Fecha.iso()
        var cat: [String: Double] = [:], tot: [String: Double] = [:], conDatos = Set<String>(), fondo = 0.0
        for m in meses { for d in Movs.dias(m) where d <= hoy { let xs = Movs.del(d); if !xs.isEmpty { conDatos.insert(String(d.prefix(7))) }
            for x in xs { cat["\(x.t):\(x.c)", default: 0] += x.m; tot[x.t, default: 0] += x.m } } }
        for d in Movs.dias("") where d <= hoy { for x in Movs.del(d) where x.t == "aho" && x.c == "emergencia" { fondo += x.m } }
        let n = Double(max(1, conDatos.count))
        let ing = (tot["ing"] ?? 0) / n
        let gasCats = TipoMov.gas.conQuitadas
        let verde = gasCats.filter { Mochilas.de($0) == "verde" }.reduce(0) { $0 + (cat["gas:\($1)"] ?? 0) } / n
        let amarilla = (tot["gas"] ?? 0) / n - verde
        let reserva = Bolsos.cuotaReserva, basico = verde, completo = verde + amarilla, real = completo + reserva
        if ing == 0 && completo == 0 { return "<p class=\"vacio\">\(g("hb_vacio"))</p>" }
        let construye = ing > 0 ? ((tot["aho"] ?? 0) + (tot["inv"] ?? 0)) / n / ing : 0
        let deudas = (cat["gas:deudas"] ?? 0) / n, mesesFondo = basico > 0 ? fondo / basico : 0
        let filas: [(nom: String, real: Double, sano: Double, exceso: Double, sugerido: Double)] = gasCats.compactMap { c in
            let r = (cat["gas:\(c)"] ?? 0) / n; guard r > 0 else { return nil }
            let s = sano[c] ?? 0.1, lim = s * ing
            return (TipoMov.gas.nombreCat(c), r, s, ing > 0 ? max(0, r - lim) : 0, ing > 0 ? max(lim > 0 ? 1000 : 0, (min(r, lim) / 1000).rounded() * 1000) : 0)
        }
        var h = "<h3 class=\"hb-h\">\(g("hb_costo_t"))</h3><div class=\"hb-kpis\">"
        for (k, v) in [("hb_basico", basico), ("hb_completo", completo), ("hb_anual", reserva)] { h += "<div><span>\(g(k))</span><b>\(esc(P(v)))</b></div>" }
        h += "<div class=\"real\"><span>\(g("hb_real"))</span><b>\(esc(P(real)))</b>\(ing > 0 ? "<small>\(g("hb_pct", pct(real / ing)))</small>" : "")</div></div>"
        h += "<p class=\"hb-nota\">\(g("hb_fondo", String(format: "%.1f", mesesFondo)))</p>"
        var k: [String] = []
        if ing > 0 && real > ing { k.append(g("hb_k_deficit", P(real - ing))) }
        if ing > 0 && verde / ing > 0.5 { k.append(g("hb_k_verde", pct(verde / ing))) }
        if ing > 0 && amarilla / ing > 0.3 { k.append(g("hb_k_amarilla", pct(amarilla / ing))) }
        if ing > 0 && construye < 0.2 { k.append(g("hb_k_construye", pct(construye), P(red(max(0, 0.2 - construye) * ing)))) }
        if basico > 0 && mesesFondo < 3 { k.append(g("hb_k_fondo", P(3 * basico - fondo))) }
        if ing > 0 && deudas / ing > 0.3 { k.append(g("hb_k_deudas", pct(deudas / ing))) }
        if !Bolsos.topes().keys.contains(where: { $0.hasPrefix("gas:") }) { k.append(g("hb_k_topes")) }
        if k.isEmpty { k.append(g("hb_k_bien")) }
        h += "<h3 class=\"hb-h\">\(g("hb_consejos_t"))</h3><ul class=\"hb-l\">" + k.map { "<li>\($0)</li>" }.joined() + "</ul>"
        if ing > 0 {
            h += "<h3 class=\"hb-h\">\(g("hb_div_t"))</h3><p class=\"hb-nota\">\(g("hb_div_d"))</p><table class=\"hb-t\"><thead><tr><th>\(g("hb_c_bolsillo"))</th>"
                + ["hb_c_real", "hb_c_pct", "hb_c_sano", "hb_c_tope"].map { "<th class=\"n\">\(g($0))</th>" }.joined() + "</tr></thead><tbody>"
            for x in filas.sorted(by: { $0.real > $1.real }) {
                h += "<tr class=\"\(x.exceso > 0 ? "alto" : "")\"><td>\(esc(x.nom))</td><td class=\"n\">\(esc(P(x.real)))</td><td class=\"n\">\(pct(x.real / ing)) %</td><td class=\"n\">\(pct(x.sano)) %</td><td class=\"n\"><b>\(esc(P(x.sugerido)))</b></td></tr>"
            }
            h += "</tbody></table>"
            let demas = filas.filter { $0.exceso > 0 }.sorted { $0.exceso > $1.exceso }
            h += "<h3 class=\"hb-h\">\(g("hb_demas_t"))</h3>"
            h += demas.isEmpty ? "<p>\(g("hb_demas_no"))</p>" : "<ul class=\"hb-l\">" + demas.map { "<li>\(g("hb_demas_item", $0.nom, P($0.exceso), P($0.exceso * 12)))</li>" }.joined() + "</ul>"
            if !demas.isEmpty {
                func sem(_ v: Double) -> Double { red(v / 4.33) }
                h += "<h3 class=\"hb-h\">\(g("hb_plan_t"))</h3><div class=\"hb-planes\">"
                for x in demas.prefix(3) { let meta = max(x.sano * ing, x.real * 0.75)
                    h += "<div class=\"hb-plan\"><h4>\(esc(x.nom))</h4><ol><li>\(g("hb_sem1", P(sem(x.real))))</li><li>\(g("hb_sem2", P(red(sem(x.real) * 0.9))))</li><li>\(g("hb_sem3", P(red(sem(x.real) * 0.8))))</li><li>\(g("hb_sem4", P(sem(meta)), P(red(meta))))</li></ol></div>"
                }
                h += "</div>"
            }
        }
        h += "<h3 class=\"hb-h\">\(g("hb_habitos_t"))</h3><ul class=\"hb-l\"><li>\(g("hb_h_pagate", P(red(ing * Double(Bolsos.pctPagate) / 100))))</li><li>\(g("hb_h_72"))</li><li>\(g("hb_h_revision"))</li><li>\(Bolsos.anuales().isEmpty ? g("hb_h_sin_anuales") : g("hb_h_anuales", P(reserva)))</li></ul>"
        return h
    }
}
