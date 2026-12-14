import SwiftUI
import UIKit

/// Informes que se descargan en PDF (igual que la web y Android):
///  · el día de Mi ruta con el formato completo del planificador (aunque esté vacío; también días futuros);
///  · el Registro del Ascenso financiero de un periodo (resumen, en qué se fue y cada movimiento).
/// Los textos están en informe/<idioma>.json ("dia" y "reg").
@MainActor
enum InformesPdf {
    private static func tx(_ g: String, _ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (InformeFin.textos[g] as? [String: String])?[k] ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
    private static func esc(_ s: String) -> String {
        s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;").replacingOccurrences(of: "\"", with: "&quot;")
    }
    private static func mayus(_ s: String) -> String { s.prefix(1).uppercased() + s.dropFirst() }

    // MARK: El día
    static func diaHtml(_ a: Almacen, _ f: String, h24: Bool) -> String {
        let ag = Plan.agenda(a, f), hor = Plan.horario(a, f), marc = Habitos.marcados(a, f), hs = Habitos.lista(a), b = Bienestar.leer(a, f)
        let fecha = Fecha.de(f) ?? Date(), man = Fecha.iso(Fecha.cal.date(byAdding: .day, value: 1, to: fecha) ?? fecha)
        func nombreMeta(_ v: String) -> String {
            let p = v.split(separator: "|").map(String.init); guard let id = p.first, !id.isEmpty, let d = a.get("meta_mes", id) else { return "" }
            return MetaMes(d: d, clave: id).texto + (p.count > 1 ? " · " + tx("dia", "subMeta", ["n": (Int(p[1]) ?? 0) + 1]) : "")
        }
        func ck(_ si: Bool) -> String { "<span class=\"ck\(si ? " si" : "")\"></span>" }
        func oc(_ si: Bool, _ c: String? = nil) -> String { "<span class=\"oc\(si ? " si" : "")\"\(c.map { " style=\"--c:\($0)\"" } ?? "")></span>" }
        func lin(_ et: String, _ t: String, _ md: String = "") -> String { "<div class=\"lin\">\(et.isEmpty ? "" : "<span class=\"et\">\(esc(et))</span>")<span class=\"tx\">\(esc(t))</span>\(md.isEmpty ? "" : "<span class=\"md\">\(md)</span>")</div>" }
        func renglones(_ et: String, _ v: String, _ n: Int) -> String {
            let ls = v.split(whereSeparator: \.isNewline).map(String.init).filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
            return "<h3>\(esc(et))</h3>" + (ls + Array(repeating: "", count: max(0, n - ls.count))).map { lin("", $0) }.joined()
        }
        func hora(_ h: Int) -> String { h24 ? String(format: "%02d:00", h) : "\(h % 12 == 0 ? 12 : h % 12) \(h < 12 ? "a. m." : "p. m.")" }
        func tops(_ xs: [Plan.Top], _ conMeta: Bool) -> String {
            (0..<3).map { i in let x = i < xs.count ? xs[i] : nil
                return "<div class=\"lin\"><span class=\"num\">\(i + 1)</span>\(ck(x?.hecho ?? false))<span class=\"tx\">\(esc(x?.t ?? ""))</span>\(conMeta && !(x?.meta ?? "").isEmpty ? "<span class=\"md\">\(esc(nombreMeta(x!.meta)))</span>" : "")</div>" }.joined()
        }
        let horas = (0..<24).map { ($0 + 4) % 24 }
        func tabla(_ xs: [Int]) -> String {
            "<table class=\"fd-act\">" + xs.map { h in let t = hor[h] ?? ""
                return "<tr><td class=\"h\">\(hora(h))</td><td class=\"c\">\(ck(Plan.hecha(a, f, h)))</td><td>\(esc(t))</td><td class=\"m\">\(t.isEmpty ? "" : esc(nombreMeta(Plan.metaDeHora(a, f, h))))</td></tr>" }.joined() + "</table>"
        }
        let colEje = ["VOL": "#6B2A1A", "MAE": "#2F5D7C", "VOZ": "#86683A", "VAL": "#2F6B4A", "EVO": "#6A4A7E", "TRA": "#A0522D"]
        let ejes = Eje.allCases.map { e -> String in let xs = hs.filter { $0.eje == e }; if xs.isEmpty { return "" }
            return "<div class=\"fd-eje\"><b><i style=\"background:\(colEje[e.rawValue] ?? "#6B2A1A")\"></i>\(esc(e.nombre))<small>\(xs.filter { marc.contains($0.id) }.count) / \(xs.count)</small></b>" +
                xs.map { "<div class=\"lin\">\(ck(marc.contains($0.id)))<span class=\"tx\">\(esc($0.texto))</span></div>" }.joined() + "</div>" }.joined()
        let climaCol = ["sol": "#E8A317", "tormenta": "#E0662A", "niebla": "#7A8896", "valle": "#3E8A5A"], cl = b.clima.flatMap { climaCol[$0] }
        let agua = ag.i("agua") ?? 0, en = ag.i("energia") ?? 0
        func valor(_ v: Any?, _ suf: String) -> String { v.map { "\($0) \(suf)" } ?? "" }
        var bien = "<div class=\"fd-cl\"><span class=\"fd-p\">\(esc(tx("dia", "climaInt")))</span>" + Bienestar.climas.map { "<span>\(oc(b.clima == $0, climaCol[$0]))\(esc(Bienestar.texto("bi_clima_\($0)", $0)))</span>" }.joined() + "</div>"
        bien += lin(tx("dia", "emocion"), b.emo.map(Bienestar.nombreEmocion) ?? "", esc(tx("dia", "intensidad")) + " " + (1...5).map { oc((b.int ?? 0) >= $0, cl) }.joined())
        bien += "<div class=\"fd-2\">" + lin(tx("dia", "sueno"), valor(b.sueno, "h"), esc(tx("dia", "metaSueno"))) + lin(tx("dia", "actividad"), valor(b.mov, "min"), esc(tx("dia", "metaAct")))
        bien += lin(tx("dia", "aire"), valor(b.aire, "min"), esc(tx("dia", "metaAire"))) + "<div class=\"lin\"><span class=\"et\">\(esc(tx("dia", "pantallas")))</span><span class=\"tx\"></span>\(ck(b.pant == true))</div>"
        bien += "<div class=\"lin\"><span class=\"et\">\(esc(tx("dia", "fyv")))</span><span class=\"tx\">\((1...5).map { oc((b.fyv ?? 0) >= $0, "#3E8A5A") }.joined())</span><span class=\"md\">\(esc(tx("dia", "porciones")))</span></div>"
        bien += "<div class=\"lin\"><span class=\"et\">\(esc(tx("dia", "agua")))</span><span class=\"tx\">\((0..<8).map { oc(agua > $0, "#2F5D7C") }.joined())</span><span class=\"md\">\(esc(tx("dia", "cantimploras")))</span></div></div>"
        bien += "<div class=\"lin\"><span class=\"et\">\(esc(tx("dia", "energia")))</span><span class=\"tx\">\((1...5).map { "<span style=\"display:inline-flex;align-items:center;gap:3px;margin-right:10px\">\(oc(en == $0))\($0)</span>" }.joined())</span></div>"
        let fl = mayus(fecha.formatted(date: .complete, time: .omitted))
        let cierre = [(L("victorias_dia"), ag.t("victorias")), (L("aprendizaje"), ag.t("aprendizaje")), (L("gratitud"), ag.t("gratitud")), (L("notas"), ag.t("notas"))]
        let css = "<style>*{box-sizing:border-box}body{font:13px/1.45 -apple-system,sans-serif;color:#2B2522;margin:0}h2{font:600 19px/1.2 Georgia,serif;color:#6B2A1A;margin:0}" +
            ".fd-cab{display:flex;justify-content:space-between;align-items:baseline;border-bottom:2px solid #6B2A1A;padding-bottom:6px;margin-bottom:4px}.fd-cab span{color:#7A6E66;font-size:12px}" +
            ".fd h3{font:600 12.5px/1.2 Georgia,serif;color:#6B2A1A;margin:9px 0 3px;letter-spacing:.02em;text-transform:uppercase}.fd-2{display:grid;grid-template-columns:1fr 1fr;gap:0 22px}" +
            ".lin{display:flex;align-items:flex-end;gap:8px;min-height:19px;border-bottom:.6px solid #CDBFB2;padding:2px 0;font-size:12.5px;break-inside:avoid}.lin .et{color:#7A6E66;font-size:11px;white-space:nowrap}.lin .tx{flex:1;min-width:0}.lin .md{color:#7A6E66;font-size:10.5px;white-space:nowrap}" +
            ".ck{display:inline-block;width:12px;height:12px;border:1px solid #8C7F75;border-radius:3px;flex:none;font-size:10px;line-height:11px;text-align:center;color:#fff;margin-bottom:3px}.ck.si{background:#2F6B4A;border-color:#2F6B4A}.ck.si::after{content:'✓'}" +
            ".oc{display:inline-block;width:11px;height:11px;border:1px solid #8C7F75;border-radius:50%;flex:none;margin:0 1px 3px}.oc.si{background:var(--c,#6B2A1A);border-color:var(--c,#6B2A1A)}" +
            ".num{display:inline-block;width:16px;height:16px;border-radius:50%;background:#6B2A1A;color:#fff;font-size:10px;font-weight:700;flex:none;margin-bottom:2px;text-align:center;line-height:16px}" +
            "table.fd-act{width:100%;border-collapse:collapse;font-size:11.5px}table.fd-act td{padding:2px 6px;border-bottom:.6px solid #E0D5CA;height:17px}table.fd-act td.h{width:58px;color:#7A6E66;white-space:nowrap}table.fd-act td.c{width:18px}table.fd-act td.m{width:30%;color:#7A6E66;font-size:10.5px}" +
            ".fd-ejes{columns:2;column-gap:22px}.fd-eje{break-inside:avoid;margin-bottom:4px}.fd-eje b{display:flex;gap:6px;align-items:center;font-size:11.5px;margin-bottom:1px}.fd-eje b i{width:8px;height:8px;border-radius:50%}.fd-eje b small{margin-left:auto;color:#7A6E66;font-weight:400}" +
            ".fd-eje .lin{min-height:18px;font-size:11.5px;align-items:flex-start}.fd-cl{display:flex;flex-wrap:wrap;gap:4px 14px;font-size:12px;margin:2px 0 4px}.fd-cl span{display:inline-flex;align-items:center;gap:4px}.fd-p{font-size:11px;color:#7A6E66}" +
            ".fd-dorso{page-break-before:always;break-before:page}.fd-dorso .lin{min-height:24px}</style>"
        var s = "<section class=\"fd\"><div class=\"fd-cab\"><h2>\(esc(fl))</h2><span>\(esc(tx("dia", "miDia")))</span></div>"
        s += TvtInforme.jornada(TvtInforme.estadoDia(a, f))
        s += "<h3>\(esc(tx("dia", "planDia")))</h3>\(lin(tx("dia", "intencion"), ag.t("intencion")))\(SiEntonces.informe(a, SiEntonces.dia(f), L("sie_inf_dia")))<p class=\"fd-p\" style=\"margin:6px 0 0\">\(esc(tx("dia", "tresCumbres")))</p>\(tops(Plan.tops(a, f), true))"
        s += "<h3>\(esc(L("actividades_dia")))</h3><div class=\"fd-2\">\(tabla(Array(horas.prefix(12))))\(tabla(Array(horas.suffix(12))))</div>"
        s += "<h3>\(esc(tx("dia", "checklist", ["n": hs.filter { marc.contains($0.id) }.count, "m": hs.count])))</h3><div class=\"fd-ejes\">\(ejes)</div>"
        s += "<div class=\"fd-dorso\"><div class=\"fd-cab\"><h2>\(esc(fl))</h2><span>\(esc(tx("dia", "bienCierre")))</span></div><h3>\(esc(tx("dia", "bienestar")))</h3>\(bien)"
        s += "<h3>\(esc(tx("dia", "cierre")))</h3><div class=\"fd-2\">" + cierre.map { "<div>\(renglones($0.0, $0.1, 4))</div>" }.joined() + "</div>"
        s += "<h3>\(esc(tx("dia", "manana")))</h3>\(tops(Plan.tops(a, man), false))</div></section>"
        return "<!doctype html><html><head><meta charset=\"utf-8\">\(css)</head><body>\(s)</body></html>"
    }

    // MARK: El Registro del Ascenso financiero
    static func registroHtml(_ e: EscalaReg, _ f: Date, cat: String?) -> String {
        let (ini, fin) = RegistroFin.rango(e, f), iniS = Fecha.iso(ini), finS = Fecha.iso(fin)
        let porDia: [(String, [Mov])] = Movs.dias(e == .anio ? String(iniS.prefix(4)) : "").filter { $0 >= iniS && $0 <= finS }
            .map { d in (d, Movs.del(d).filter { m in cat.map { "\(m.t):\(m.c)" == $0 } ?? true }) }.filter { !$0.1.isEmpty }
        let todos = porDia.flatMap(\.1), hoy = Fecha.iso()
        let reales = porDia.filter { $0.0 <= hoy }.flatMap(\.1)
        func suma(_ t: String, _ xs: [Mov]) -> Double { xs.filter { $0.t == t }.reduce(0) { $0 + $1.m } }
        func disp(_ xs: [Mov]) -> Double { suma("ing", xs) - suma("gas", xs) - suma("aho", xs) - suma("inv", xs) - suma("gen", xs) }
        let col = ["ing": "#2F6B4A", "gas": "#6B2A1A", "aho": "#2F5D7C", "inv": "#6A4A7E", "gen": "#A0522D"]
        let tipos = TipoMov.allCases.filter { $0 != .gen || suma("gen", reales) > 0 }
        var s = "<h2>\(esc(tx("reg", "resumen")))</h2><div class=\"sumas\">"
        for t in tipos { s += "<div style=\"--c:\(col[t.rawValue]!)\"><i></i><span>\(esc(t.nombre))</span><b>\(Plata.texto(suma(t.rawValue, reales)))</b></div>" }
        s += "<div class=\"total\"><span>\(esc(tx("reg", "totalDisp")))</span><b>\(Plata.texto(disp(reales)))</b></div></div>"
        let porCat = tipos.compactMap { t -> String? in
            var m: [String: Double] = [:]; for x in reales where x.t == t.rawValue { m[t.nombreCat(x.c), default: 0] += x.m }
            guard !m.isEmpty else { return nil }; let tot = suma(t.rawValue, reales)
            return "<div class=\"cat\" style=\"--c:\(col[t.rawValue]!)\"><h3><i></i>\(esc(t.nombre)) <span>\(Plata.texto(tot))</span></h3><table>" + m.sorted { $0.value > $1.value }.map { c, v in let p = tot > 0 ? Int((v / tot * 100).rounded()) : 0
                return "<tr><td>\(esc(c))</td><td class=\"b\"><span class=\"bar\"><i style=\"width:\(p)%\"></i></span></td><td class=\"n\">\(Plata.texto(v))</td><td class=\"n p\">\(p) %</td></tr>" }.joined() + "</table></div>"
        }
        if !porCat.isEmpty { s += "<h2>\(esc(tx("reg", "enQue")))</h2><div class=\"cats\">\(porCat.joined())</div>" }
        func filaMov(_ y: Mov) -> String {
            let t = TipoMov(rawValue: y.t) ?? .gas, catN = t.nombreCat(y.c), nota = y.n.trimmingCharacters(in: .whitespaces), tit = nota.isEmpty ? catN : nota
            let signo = t == .ing ? "+ " : (t == .gas || t == .gen) ? "− " : ""
            return "<tr class=\"\(y.virtual ? "prog" : "")\"><td class=\"t\"><i style=\"background:\(col[t.rawValue]!)\"></i>\(esc(t.nombre))</td><td>\(esc(tit))\(tit != catN ? "<small>\(esc(catN))</small>" : "")\(y.virtual ? "<small>\(esc(tx("reg", "cadaMes")))</small>" : "")</td><td class=\"n\" style=\"color:\(t == .gas || t == .gen ? "#1D2427" : col[t.rawValue]!)\">\(signo)\(Plata.texto(y.m))</td></tr>"
        }
        func bloqueDia(_ d: String, _ xs: [Mov]) -> String {
            let v = disp(xs), fd = Fecha.de(d).map { mayus($0.formatted(.dateTime.weekday(.wide).day().month(.wide))) } ?? d
            return "<section class=\"dia\"><h3>\(esc(fd))<span class=\"\(v < 0 ? "neg" : "")\">\(v >= 0 ? "+ " : "− ")\(Plata.texto(abs(v)))</span></h3><table>\(xs.map(filaMov).joined())</table></section>"
        }
        s += "<h2>\(esc(tx("reg", "movXmov")))</h2>"
        if porDia.isEmpty { s += "<p class=\"vacio\">\(esc(tx("reg", "vacio")))</p>" }
        else if e == .anio || e == .todo {
            var orden: [String] = []; for (d, _) in porDia where !orden.contains(String(d.prefix(7))) { orden.append(String(d.prefix(7))) }
            for ym in orden {
                let ds = porDia.filter { $0.0.hasPrefix(ym) }, xs = ds.flatMap(\.1)
                let nm = (Int(ym.suffix(2)).map(Fecha.nombreMes) ?? ym) + " " + ym.prefix(4)
                s += "<h2 class=\"mes\">\(esc(nm))<span>\(esc(tx("reg", "entroSalio", ["i": Plata.texto(suma("ing", xs)), "s": Plata.texto(suma("gas", xs) + suma("aho", xs) + suma("inv", xs) + suma("gen", xs)), "q": Plata.texto(disp(xs))])))</span></h2>"
                s += ds.map { bloqueDia($0.0, $0.1) }.joined()
            }
        } else { s += porDia.map { bloqueDia($0.0, $0.1) }.joined() }
        s += "<p class=\"pie\">\(esc(tx("reg", "generado", ["f": Date().formatted(date: .long, time: .omitted)])))</p>"
        let css = "*{box-sizing:border-box}body{font:13px/1.5 -apple-system,sans-serif;color:#1D2427;margin:0}.banda{background:#1D4535;color:#EEF5F0;padding:16px 24px;display:flex;justify-content:space-between;align-items:center}.banda b{font:600 20px Georgia,serif}.banda span{font-size:11px;letter-spacing:.06em;text-transform:uppercase;opacity:.85;text-align:right}" +
            ".cuerpo{padding:0}h1{font:600 26px Georgia,serif;margin:0 0 2px;color:#1D4535}.sub{color:#5A666B;margin:0 0 12px}h2{font:600 18px/1.3 Georgia,serif;color:#1D4535;margin:22px 0 10px;padding-bottom:6px;border-bottom:.5px solid #CFE0D6;display:flex;align-items:baseline;gap:12px}h2 span{margin-left:auto;font:400 12px sans-serif;color:#5A666B}" +
            ".sumas{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}.sumas div{border:.5px solid #D9E3DD;border-radius:12px;padding:10px 12px;display:grid;grid-template-columns:auto 1fr;column-gap:8px;align-items:center}.sumas i{grid-row:span 2;width:10px;height:10px;border-radius:50%;background:var(--c)}.sumas span{font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:#5A666B}.sumas b{font:600 16px Georgia,serif}" +
            ".sumas .total{grid-column:1/-1;background:#EEF5F0;border-color:#BFD7C8;grid-template-columns:1fr auto}.sumas .total span{font-size:12px;color:#1D4535;font-weight:600}.sumas .total b{font-size:20px;color:#1D4535;grid-row:1}" +
            ".cats{display:grid;grid-template-columns:1fr 1fr;gap:6px 24px}.cat{break-inside:avoid}.cat h3{display:flex;align-items:center;gap:8px;font:600 14px sans-serif;margin:10px 0 4px}.cat h3 i{width:9px;height:9px;border-radius:50%;background:var(--c)}.cat h3 span{margin-left:auto}" +
            "table{width:100%;border-collapse:collapse}td{padding:5px 6px;border-bottom:.5px solid #EEF1F0;vertical-align:top;font-size:12.5px}td.n{text-align:right;white-space:nowrap;font-weight:600}td.p{color:#5A666B;font-weight:400;width:44px}td.b{width:34%}.bar{display:block;height:5px;border-radius:3px;background:#EEF1F0;overflow:hidden;margin-top:6px}.bar i{display:block;height:100%;background:var(--c)}" +
            "td small{display:block;color:#5A666B;font-size:11px}td.t{width:96px;color:#5A666B;font-size:11.5px;white-space:nowrap}td.t i{display:inline-block;width:8px;height:8px;border-radius:50%;margin-right:6px}tr.prog td{opacity:.55}" +
            ".dia{break-inside:avoid;margin:0 0 12px}.dia h3{display:flex;justify-content:space-between;font:600 13.5px sans-serif;margin:0 0 4px;padding:6px 8px;background:#F4F8F5;border-radius:8px}.dia h3 span{color:#1D4535}.dia h3 span.neg{color:#B3261E}.vacio{color:#5A666B;font-style:italic}.pie{margin-top:28px;color:#5A666B;font-size:11.5px}"
        let tituloTapa = tx("reg", e == .anio ? "anio" : e == .mes ? "mes" : e == .semana ? "semana" : e == .dia ? "dia" : "todo")
        let titulo = (e == .todo ? tx("reg", "todo") : RegistroFin.titulo(e, f)) + (cat.map { c in let p = c.split(separator: ":", maxSplits: 1).map(String.init); return " · " + (TipoMov(rawValue: p[0]) ?? .gas).nombreCat(p.count > 1 ? p[1] : "otro") } ?? "")
        return "<!doctype html><html><head><meta charset=\"utf-8\"><style>\(css)</style></head><body>" +
            "<div class=\"cuerpo\"><h1>\(esc(tituloTapa))</h1><p class=\"sub\">\(esc(titulo)) · \(esc(tx("reg", "nMovs", ["n": todos.count])))</p>\(s)</div></body></html>"
    }

    /// El día con las portadas de Mi ruta.
    static func diaPdf(_ a: Almacen, _ f: String, h24: Bool) async -> URL? {
        let fl = Fecha.de(f).map { mayus($0.formatted(date: .complete, time: .omitted)) } ?? f
        return await TapasInforme.ruta(diaHtml(a, f, h24: h24), nombre: "SuRoute-\(f)", titulo: TapasInforme.t("miDia"), periodo: fl)
    }
    /// El Registro con las portadas de Ascenso financiero.
    static func registroPdf(_ e: EscalaReg, _ f: Date, cat: String?) async -> URL? {
        let (ini, fin) = RegistroFin.rango(e, f), iniS = Fecha.iso(ini), finS = Fecha.iso(fin), hoy = Fecha.iso()
        let xs = Movs.dias(e == .anio ? String(iniS.prefix(4)) : "").filter { $0 >= iniS && $0 <= finS && $0 <= hoy }
            .flatMap { Movs.del($0).filter { m in cat.map { "\(m.t):\(m.c)" == $0 } ?? true } }
        func suma(_ t: String) -> Double { xs.filter { $0.t == t }.reduce(0) { $0 + $1.m } }
        let disp = suma("ing") - suma("gas") - suma("aho") - suma("inv") - suma("gen")
        let T = TapasInforme.self, pf = Perfil(Almacen.shared)
        let titulo = e == .todo ? tx("reg", "todo") : RegistroFin.titulo(e, f)
        let tt = T.t(e == .todo ? "regTodo" : e == .anio ? "regAnio" : e == .mes ? "regMes" : e == .semana ? "regSemana" : "regDia")
        let p = TapasInforme.Portada(lado: T.t("ascenso"), sobre: T.t("regMov"), titulo: tt, anio: titulo, citaTit: T.t("dispPeriodo"),
            cita: esc("\(Plata.texto(disp)) · \(tx("reg", "nMovs", ["n": xs.count]))"),
            ficha: [(T.t("titular"), pf.nombre.isEmpty ? "—" : pf.nombre), (T.t("periodo"), titulo), (T.t("ingresos"), Plata.texto(suma("ing"))), (T.t("gastos"), Plata.texto(suma("gas"))), (T.t("ahoInv"), Plata.texto(suma("aho") + suma("inv")))])
        return await T.pdf(T.conFirmas(registroHtml(e, f, cat: cat), sec: "fin", doc: "\(T.t("regMov")) · \(titulo)", acento: "#1D4535"), nombre: "SuRoute-registro-\(Fecha.iso(f))", tema: .verde,
                           cab: ("SuRoute · \(T.t("ascenso")) · \(titulo)", T.t("regMov")), portada: p, contra: T.contraFin("msjReg"))
    }
}

/// La hoja del sistema para guardar o compartir un archivo (el PDF recién hecho).
struct HojaCompartir: UIViewControllerRepresentable {
    let url: URL
    func makeUIViewController(context: Context) -> UIActivityViewController { UIActivityViewController(activityItems: [url], applicationActivities: nil) }
    func updateUIViewController(_ c: UIActivityViewController, context: Context) {}
}
extension URL: @retroactive Identifiable { public var id: String { absoluteString } }
