import Foundation

/// Costo de vida y hábitos para el PDF del análisis (igual que la web, 64-habitos.js, y Android, HabitosFin.kt):
/// costo de vida, cómo dividir los gastos, en qué se gasta de más, plan de 4 semanas, hábitos y consejos.
@MainActor
enum HabitosFin {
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
        // Cómo dividir (igual que la web): lo esencial cabe en el 50 % de lo que entra y lo variable en el 30 %. Si una mochila se pasa,
        // el tope baja a cada bolsillo en la misma proporción; las cuotas de deudas quedan fijas.
        func mil(_ v: Double) -> Double { (v / 1000).rounded() * 1000 }
        let ingT = tot["ing"] ?? 0   // cifras reales del periodo, no promedios: el ingreso cambia cada mes y cada tope es una parte de lo que entra
        struct Fila { let c: String, nom: String, real: Double, verde: Bool; var fija: Bool; let fijoP: Double; var tope = 0.0; var exceso: Double { max(0, real - tope) } }
        struct Grupo { let verde: Bool, cuota: Double, real: Double, limite: Double, filas: [Fila]; var topes: Double { filas.reduce(0) { $0 + $1.tope } } }
        // La parte de cada bolsillo que viene de las cuentas fijas (lo que se anotó solo cada mes) no se recorta
        let fxB = Fijos.porBolsillo(Array(Set(meses)))
        let base = gasCats.map { c -> Fila in let r = (cat["gas:\(c)"] ?? 0).rounded()
            return Fila(c: c, nom: TipoMov.gas.nombreCat(c), real: r, verde: Mochilas.de(c) == "verde", fija: Bolsos.fijos().contains("gas:\(c)"), fijoP: min(r, (fxB[c] ?? 0).rounded())) }.filter { $0.real > 0 }
        let grupos: [Grupo] = [(true, 0.5), (false, 0.3)].map { v, cuota in
            var xs = base.filter { $0.verde == v }; let real = xs.reduce(0) { $0 + $1.real }, limite = cuota * ingT, fijo = xs.reduce(0) { $0 + ($1.fija ? $1.real : $1.fijoP) }
            let f = ingT > 0 && real > limite ? max(0, limite - fijo) / max(1, real - fijo) : 1
            for i in xs.indices { if xs[i].fijoP >= xs[i].real { xs[i].fija = true }; xs[i].tope = ingT == 0 || xs[i].fija ? xs[i].real : xs[i].fijoP + mil((xs[i].real - xs[i].fijoP) * max(f, 0.5)) }   // no se recorta más de la mitad de un bolsillo
            return Grupo(verde: v, cuota: cuota, real: real, limite: limite, filas: xs.sorted { $0.real > $1.real })
        }
        let filas = grupos.flatMap { $0.filas }
        var h = "<h3 class=\"hb-h\">\(g("hb_costo_t"))</h3><p class=\"hb-nota\">\(g("hb_costo_base", Int(n)))</p><div class=\"hb-kpis\">"
        for (k, v) in [("hb_basico", basico), ("hb_completo", completo), ("hb_anual", reserva)] { h += "<div><span>\(g(k))</span><b>\(esc(P(v.rounded())))</b>\(k == "hb_anual" ? "<small>\(g("hb_anual_d"))</small>" : "")</div>" }
        h += "<div class=\"real\"><span>\(g("hb_real"))</span><b>\(esc(P(real.rounded())))</b>\(ing > 0 ? "<small>\(g("hb_pct", pct(real / ing)))</small>" : "")</div></div>"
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
        if ingT > 0 {
            h += "<h3 class=\"hb-h\">\(g("hb_div_t"))</h3><p class=\"hb-nota\">\(g("hb_div_base", Int(n))) \(g("hb_div_d"))</p><table class=\"hb-t\"><thead><tr><th>\(g("hb_c_bolsillo"))</th>"
                + ["hb_c_real", "hb_c_pct", "hb_c_tope", "hb_c_ajuste"].map { "<th class=\"n\">\(g($0))</th>" }.joined() + "</tr></thead>"
            for gr in grupos where !gr.filas.isEmpty { let pasa = gr.real > gr.limite
                h += "<tbody><tr class=\"hb-g\"><th>\(g(gr.verde ? "hb_g_verde" : "hb_g_amarilla")) <small>\(g("hb_ideal", pct(gr.cuota)))</small></th><td class=\"n\">\(esc(P(gr.real)))</td><td class=\"n \(pasa ? "mal" : "")\">\(pct(gr.real / ingT)) %</td>"
                    + "<td class=\"n\">\(esc(P(gr.topes)))</td><td class=\"n \(pasa ? "mal" : "bien")\">\(pasa ? g("hb_baja", P(gr.real - gr.topes)) : g("hb_va_bien"))</td></tr>"
                    + (pasa && gr.topes > gr.limite + 1000 ? "<tr class=\"hb-nota-f\"><td colspan=\"5\">\(g("hb_g_nota", pct(gr.cuota)))</td></tr>" : "")
                for x in gr.filas {
                    h += "<tr><td>\(esc(x.nom))\(x.fijoP > 0 && !x.fija ? "<small class=\"suave\"> · \(g("hb_fijos_p", P(x.fijoP)))</small>" : "")</td><td class=\"n\">\(esc(P(x.real)))</td><td class=\"n\">\(pct(x.real / ingT)) %</td><td class=\"n\"><b>\(esc(P(x.tope)))</b> <small class=\"suave\">\(pct(x.tope / ingT)) %</small></td>"
                        + "<td class=\"n \(x.exceso >= 1000 ? "mal" : "suave")\">\(x.fija ? g("hb_cuota_fija") : x.exceso >= 1000 ? g("hb_baja", P(x.exceso)) : "—")</td></tr>"
                }
                h += "</tbody>"
            }
            h += "</table>"
            h += TopesMes.html(meses)   // tus topes mes a mes (igual que la web)
            let demas = filas.filter { $0.exceso >= 1000 }.sorted { $0.exceso > $1.exceso }
            h += "<h3 class=\"hb-h\">\(g("hb_demas_t"))</h3>"
            h += demas.isEmpty ? "<p>\(g("hb_demas_no"))</p>" : "<ul class=\"hb-l\">" + demas.map { "<li>\(g("hb_demas_item", $0.nom, pct($0.real / ingT), P($0.real), pct($0.tope / ingT), P($0.tope), P($0.exceso)))</li>" }.joined() + "</ul>"
            // Plan de 4 semanas: solo gastos variables (mochila amarilla) que se pasan; lo esencial se ajusta renegociando
            let variables = demas.filter { !$0.verde }
            if !variables.isEmpty {
                func sem(_ v: Double) -> Double { red(v / n / 4.33) }   // semanas del promedio de los meses con datos
                h += "<h3 class=\"hb-h\">\(g("hb_plan_t"))</h3><p class=\"hb-nota\">\(g("hb_plan_d", Int(n)))</p><div class=\"hb-planes\">"
                for x in variables.prefix(3) { let meta = x.tope
                    h += "<div class=\"hb-plan\"><h4>\(esc(x.nom))</h4><ol><li>\(g("hb_sem1", P(sem(x.real))))</li><li>\(g("hb_sem2", P(red(sem(x.real) * 0.9))))</li><li>\(g("hb_sem3", P(red(sem(x.real) * 0.8))))</li><li>\(g("hb_sem4", P(sem(meta)), P(red(meta / n))))</li></ol></div>"
                }
                h += "</div>"
            }
        }
        h += "<h3 class=\"hb-h\">\(g("hb_habitos_t"))</h3><ul class=\"hb-l\"><li>\(g("hb_h_pagate", P(red(ing * Double(Bolsos.pctPagate) / 100))))</li><li>\(g("hb_h_72"))</li><li>\(g("hb_h_revision"))</li><li>\(Bolsos.anuales().isEmpty ? g("hb_h_sin_anuales") : g("hb_h_anuales", P(reserva)))</li></ul>"
        return h
    }
}
