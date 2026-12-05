import UIKit
import WebKit
import PDFKit

/// Portada y contraportada de los informes (igual que Android y la web): hoja completa en el color del informe
/// (burdeos para Mi ruta y la Brújula, verde para Ascenso financiero) con el mapa de orientación dorado.
/// El mapa y el logo vienen de informe/ (los mismos archivos de Android). En el iPhone cada tapa se arma como
/// una hoja aparte sin márgenes y el cuerpo lleva encabezado y pie finos en cada hoja.
@MainActor
enum TapasInforme {
    enum Tema {
        case burdeos, verde
        var c: (tf: String, ta: String, tv: String, tg: String, trgb: String) {
            switch self {
            case .burdeos: return ("#6B2A1A", "#7C3725", "#5C2215", "#5A2620", "107 42 26")
            case .verde: return ("#1D4535", "#275843", "#163728", "#173F3B", "29 69 53")
            }
        }
        var acento: UIColor { self == .burdeos ? UIColor(red: 0x6B / 255, green: 0x2A / 255, blue: 0x1A / 255, alpha: 1) : UIColor(red: 0x1D / 255, green: 0x45 / 255, blue: 0x35 / 255, alpha: 1) }
    }
    struct Portada { var lado, sobre, titulo, anio, citaTit, cita: String; var ficha: [(String, String)] }
    struct Contra { var sobre, lema, msj, firma: String }

    static func t(_ k: String, _ v: [String: Any] = [:]) -> String { grupo("tapa", k, v) }
    static func grupo(_ g: String, _ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (InformeFin.textos[g] as? [String: String])?[k] ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
    static func esc(_ s: String) -> String {
        s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;").replacingOccurrences(of: "\"", with: "&quot;")
    }
    private static func archivo(_ n: String, _ ext: String) -> String {
        Bundle.main.url(forResource: n, withExtension: ext, subdirectory: "informe").flatMap { try? String(contentsOf: $0, encoding: .utf8) } ?? ""
    }
    private static var logo: String { "data:image/svg+xml;base64," + Data(archivo("logo-crema", "svg").utf8).base64EncodedString() }
    static var hoyLargo: String { Date().formatted(date: .long, time: .omitted) }

    private static func css(_ t: Tema) -> String {
        let c = t.c
        return """
        *{box-sizing:border-box}html,body{margin:0;padding:0;background:\(c.tf)}
        .tapa{--tf:\(c.tf);--ta:\(c.ta);--tv:\(c.tv);--tg:\(c.tg);--trgb:\(c.trgb);position:relative;overflow:hidden;background:var(--tf);color:#F3EDE0;display:flex;width:\(Int(HojaPapel.ancho))px;height:\(Int(HojaPapel.alto) - 1)px;font-family:-apple-system,sans-serif}
        .tapa-mapa{position:absolute;inset:0}.tapa-mapa svg{width:100%;height:100%;display:block}
        .tapa-mapa::after{content:"";position:absolute;inset:0;background:radial-gradient(ellipse 70% 55% at 50% 48%,rgba(\(c.trgb.replacingOccurrences(of: " ", with: ",")),.88) 0,rgba(\(c.trgb.replacingOccurrences(of: " ", with: ",")),.55) 55%,rgba(\(c.trgb.replacingOccurrences(of: " ", with: ",")),.15) 100%)}
        .tapa .om-fondo{fill:var(--tf)}.tapa .om-abierto{fill:var(--ta);opacity:.9}.tapa .om-veg{fill:var(--tv);opacity:.9}.tapa .om-agua{fill:var(--tg);stroke:#C9973B;stroke-width:1.6;stroke-opacity:.5}
        .tapa .om-curva{fill:none;stroke:#C9973B;stroke-width:1.3;opacity:.42;stroke-linecap:round}.tapa .om-indice{stroke-width:2.4;opacity:.6}
        .tapa .om-ruta{fill:none;stroke:#F0D9A6;stroke-width:3;opacity:.55}.tapa .om-ruta text{fill:#F0D9A6;stroke:none;font:600 26px/1 sans-serif}
        .tapa-in{position:relative;z-index:1;flex:1;display:flex;flex-direction:column;padding:56px 50px 48px}
        .tapa header{display:flex;align-items:center;justify-content:space-between;gap:16px;padding-bottom:14px;border-bottom:.75px solid rgb(201 151 59/.6)}
        .tapa header img{height:34px}.tapa header span{font:500 8.5px sans-serif;letter-spacing:.2em;text-transform:uppercase;color:#E8C98A}
        .tapa-centro{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:30px 0}
        .tapa-sobre{margin:0 0 12px;font:600 9px sans-serif;letter-spacing:.32em;text-transform:uppercase;color:#E8C98A}
        .tapa h1{margin:0;font:600 46px/1.04 Georgia,serif;color:#FBF4E6;letter-spacing:-.015em}
        .tapa-anio{margin:14px 0 0;font:500 17px Georgia,serif;color:#E8C98A;letter-spacing:.12em}
        .tapa-regla{display:block;width:60px;height:2px;background:#C9973B;margin:24px auto}
        .tapa blockquote{margin:0;max-width:420px;font:italic 500 15px/1.5 Georgia,serif;color:#FBF4E6}
        .tapa blockquote small{display:block;margin-bottom:8px;font:600 8px sans-serif;font-style:normal;letter-spacing:.24em;text-transform:uppercase;color:#E8C98A}
        .tapa-ficha{display:grid;grid-template-columns:repeat(4,1fr);margin:0;border-top:.75px solid rgb(201 151 59/.6)}
        .tapa-ficha div{padding:12px 10px 0;border-left:.75px solid rgb(201 151 59/.35)}.tapa-ficha div:first-child{border-left:0;padding-left:0}
        .tapa-ficha dt{font:500 7.5px sans-serif;letter-spacing:.16em;text-transform:uppercase;color:#E8C98A}.tapa-ficha dd{margin:4px 0 0;font:600 11.5px Georgia,serif;color:#FBF4E6}
        .contra-sello{width:54px;height:54px;margin-bottom:18px}
        .contra-lema{margin:0;font:600 26px/1.3 Georgia,serif;color:#FBF4E6}
        .contra-msj{margin:0;max-width:420px;font:400 12.5px/1.7 Georgia,serif;color:#F3EDE0}
        .contra-firma{margin:22px 0 0;font:italic 600 16px Georgia,serif;color:#E8C98A}
        .contra-pie{display:flex;align-items:center;justify-content:space-between;gap:16px;padding-top:14px;border-top:.75px solid rgb(201 151 59/.6)}
        .contra-pie img{height:24px}.contra-pie span{font:500 8px sans-serif;letter-spacing:.18em;text-transform:uppercase;color:#E8C98A}
        .tapa-dueno{margin:0 0 14px;text-align:center}.tapa-dueno small{display:block;font:600 7.5px sans-serif;letter-spacing:.3em;text-transform:uppercase;color:#E8C98A}
        .tapa-dueno b{display:block;margin-top:5px;font:italic 500 21px/1.2 Georgia,serif;color:#FBF4E6}.tapa-dueno i{display:block;width:34px;height:1px;background:#C9973B;margin:10px auto 0}
        .contra-frase{margin:0;max-width:420px}.contra-frase small{display:block;margin-bottom:8px;font:600 8px sans-serif;letter-spacing:.26em;text-transform:uppercase;color:#E8C98A}
        .contra-frase p{margin:0;font:italic 500 15px/1.55 Georgia,serif;color:#FBF4E6}.contra-frase cite{display:block;margin-top:8px;font:500 10px sans-serif;font-style:normal;color:#E8C98A}
        """
    }
    private static func doc(_ t: Tema, _ cuerpo: String) -> String {
        let idioma = Locale.current.language.languageCode?.identifier ?? "es"
        return "<!doctype html><html lang=\"\(idioma)\"\(idioma == "ar" ? " dir=\"rtl\"" : "")><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=\(Int(HojaPapel.ancho))\"><style>\(css(t))</style></head><body>\(cuerpo)</body></html>"
    }
    /// [titulo], [cita] y [lema] pueden llevar <br>; lo demás se escapa.
    static func portada(_ t: Tema, _ p: Portada) -> String {
        var h = "<section class=\"tapa\"><div class=\"tapa-mapa\">" + archivo("mapa", "svg") + "</div><div class=\"tapa-in\">"
        h += "<header><img src=\"\(logo)\" alt=\"SuRoute\"><span>\(esc(p.lado))</span></header>"
        h += "<div class=\"tapa-centro\"><p class=\"tapa-sobre\">\(esc(p.sobre))</p><h1>\(p.titulo)</h1>"
        if !p.anio.isEmpty { h += "<p class=\"tapa-anio\">\(esc(p.anio))</p>" }
        h += "<i class=\"tapa-regla\"></i>"
        if !p.cita.isEmpty { h += "<blockquote><small>\(esc(p.citaTit))</small>\(p.cita)</blockquote>" }
        h += "</div>"
        // El nombre completo del titular va en su propia línea, elegante, sobre la ficha
        let dueno = nombreInforme
        if !dueno.isEmpty { h += "<div class=\"tapa-dueno\"><small>\(esc(grupo("fir", "titularInforme")))</small><b>\(esc(dueno))</b><i></i></div>" }
        let ficha = p.ficha.filter { $0.0 != TapasInforme.t("titular") }
        h += "<dl class=\"tapa-ficha\" style=\"grid-template-columns:repeat(\(max(1, ficha.count)),1fr)\">"
        for (a, b) in ficha { h += "<div><dt>\(esc(a))</dt><dd>\(esc(b))</dd></div>" }
        h += "</dl></div></section>"
        return doc(t, h)
    }
    static func contra(_ t: Tema, _ c: Contra) -> String {
        var h = "<section class=\"tapa contra\"><div class=\"tapa-mapa\">" + archivo("mapa", "svg") + "</div><div class=\"tapa-in\"><div class=\"tapa-centro\">"
        h += "<svg class=\"contra-sello\" viewBox=\"0 0 64 64\"><circle cx=\"32\" cy=\"30\" r=\"24\" fill=\"none\" stroke=\"#F0D9A6\" stroke-width=\"2.4\" stroke-dasharray=\"140 12\" transform=\"rotate(100 32 30)\"/><circle cx=\"32\" cy=\"57\" r=\"3.2\" fill=\"#C9973B\"/></svg>"
        h += "<p class=\"tapa-sobre\">\(esc(c.sobre))</p><p class=\"contra-lema\">\(c.lema)</p><i class=\"tapa-regla\"></i>"
        if let f = Frases.delDia() {
            h += "<div class=\"contra-frase\"><small>\(esc(grupo("fir", "mensajeDia"))) · \(esc(Date().formatted(.dateTime.day().month(.wide))))</small><p>«\(esc(f.t))»</p>"
            if !f.libro.isEmpty { h += "<cite>— \(esc(f.libro))</cite>" }
            h += "</div>"
        } else { h += "<p class=\"contra-msj\">\(esc(c.msj))</p>" }
        h += "<p class=\"contra-firma\">\(esc(c.firma))</p></div>"
        h += "<footer class=\"contra-pie\"><img src=\"\(logo)\" alt=\"SuRoute\"><span>suroute.com · Método Ruta a la Cima</span></footer></div></section>"
        return doc(t, h)
    }
    static func contraRuta(_ msj: String) -> Contra { Contra(sobre: t("sigue"), lema: t("lemaRuta"), msj: t(msj), firma: t("firma")) }
    static func contraFin(_ msj: String) -> Contra { Contra(sobre: t("sigue"), lema: t("lemaFin"), msj: t(msj), firma: t("firma")) }

    // MARK: Firmas y nombre (respuestas del cuaderno «informe», las mismas de la web y Android)
    /// El nombre completo de «Firmas y nombre»; si no lo ha escrito, el del perfil.
    static var nombreInforme: String {
        let n = Almacen.shared.respuesta("informe#nombre").trimmingCharacters(in: .whitespacesAndNewlines)
        return n.isEmpty ? Perfil(Almacen.shared).nombre.trimmingCharacters(in: .whitespacesAndNewlines) : n
    }
    /// El plan de acción en el informe de la Brújula: tarjetas por campamento con casillas, la siguiente tarea y renglones a mano (igual que la web y Android).
    static let cssPlan = #"""
.pa-intro{margin:0 0 12px;color:#5A666B;font-size:12.5px;max-width:64ch}.pa-res{display:grid;grid-template-columns:repeat(3,1fr);border-top:.5px solid #D9CBB0;border-bottom:.5px solid #D9CBB0;margin:0 0 14px}.pa-res div{padding:8px 14px;border-left:.5px solid #E8DCC4}.pa-res div:first-child{border-left:0;padding-left:0}.pa-res span{display:block;font-size:9.5px;letter-spacing:.12em;text-transform:uppercase;color:#86683A}.pa-res b{display:block;margin-top:2px;font:600 20px "Roboto Serif",Georgia,serif;color:#1D2427;font-variant-numeric:tabular-nums}.pa-grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:start}.pa{border:1px solid #E8DCC4;border-top:3px solid var(--c);border-radius:10px;padding:12px 14px 8px;break-inside:avoid;page-break-inside:avoid;background:#fff}.pa header{display:grid;grid-template-columns:auto 1fr auto;gap:10px;align-items:center}.pa header div small{display:block;font-size:9.5px;letter-spacing:.1em;text-transform:uppercase;color:var(--c);font-weight:700}.pa header div b{display:block;font:600 14px/1.3 "Roboto Serif",Georgia,serif;color:#1D2427}.pa .rumbo{min-width:28px;height:28px;font-size:11px;border-radius:8px}.pa-cuenta{font-size:11px;color:#5A666B;white-space:nowrap;font-variant-numeric:tabular-nums}.pa-cuenta b{font:600 18px "Roboto Serif",Georgia,serif;color:var(--c)}.pa-bar{height:3px;border-radius:3px;background:#EEF1F2;overflow:hidden;margin:10px 0 2px}.pa-bar i{display:block;height:100%;background:var(--c)}.pa-vacio{margin:10px 0 0;font-size:11.5px;color:#5A666B;font-style:italic}.pa-lista{list-style:none;margin:4px 0 0;padding:0}.pa-lista li{display:flex;align-items:flex-start;gap:10px;padding:6px 0;border-bottom:1px solid #F0EBE1;font-size:12.5px;line-height:1.4;break-inside:avoid}.pa-lista li:last-child{border-bottom:0}.pa-lista li span{flex:1;min-width:0}.pa-caja{position:relative;flex:none;width:14px;height:14px;margin-top:2px;border:1.5px solid var(--c);border-radius:3px;background:#fff}.pa-lista li.hecha .pa-caja{background:var(--c)}.pa-lista li.hecha .pa-caja::after{content:"";position:absolute;left:3.5px;top:.5px;width:3.5px;height:7.5px;border:solid #fff;border-width:0 1.8px 1.8px 0;transform:rotate(45deg)}.pa-lista li.hecha span{color:#5A666B}.pa-lista li.sig span{font-weight:600;color:#1D2427}.pa-lista em{flex:none;font-style:normal;font-size:9px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:#86683A;background:#FBEFD8;border-radius:999px;padding:2px 8px;margin-top:1px}.pa-lista li.mano{min-height:30px;border-bottom:1px dotted #CDBF9F}.pa-lista li.mano:last-child{border-bottom:1px dotted #CDBF9F}.pa-lista li.mano .pa-caja{margin-top:10px;border-color:#D9CBB0}
"""#

    static let cssFirmas = """
    .control{border:1px solid var(--ac,#6B2A1A);border-radius:10px;overflow:hidden;page-break-inside:avoid;margin-top:6px}
    .control-cab{display:flex;justify-content:space-between;gap:10px;flex-wrap:wrap;padding:8px 12px;background:#FBF8F2;color:var(--ac,#6B2A1A);border-bottom:1px solid var(--ac,#6B2A1A);font:500 9px sans-serif;letter-spacing:.06em;text-transform:uppercase}.control-cab span:first-child{font-weight:700}
    .control table{width:100%;border-collapse:collapse;table-layout:fixed;margin:0}.control th,.control td{border-bottom:1px solid #E8DCC4;border-right:1px solid #E8DCC4;padding:7px 10px;text-align:left;vertical-align:middle}
    .control th:last-child,.control td:last-child{border-right:0}.control tbody tr:last-child th,.control tbody tr:last-child td{border-bottom:0}
    .control thead th{background:#FBF8F2;font:500 9px sans-serif;color:#86683A;text-transform:uppercase}.control thead th:first-child{width:30%}.control thead th.fe{width:18%}
    .control tbody th{background:#FBF8F2;font-weight:400}.control tbody th b{display:block;font:600 12px Georgia,serif;color:var(--ac,#6B2A1A)}.control tbody th small{display:block;font-size:9.5px;color:#5A666B}
    .control tbody td{height:58px;font:500 11px Georgia,serif;color:#1D2427}.control td.fi img{display:block;max-height:48px;max-width:100%;margin:0 auto}
    .firmas-sec{page-break-inside:avoid;margin-top:20px}.firmas-sec h2{margin-top:0}
    """
    /// El cuadro «Control de firmas» de una sección (ruta, brujula o fin).
    static func controlFirmas(_ sec: String, doc: String, fecha: String, acento: String) -> String {
        let a = Almacen.shared
        let det = grupo("fir", sec == "brujula" ? "elaboroBru" : sec == "fin" ? "elaboroFin" : "elaboroRuta")
        func img(_ rol: String) -> String { let v = a.respuesta("informe#firma#\(sec)#\(rol)"); return v.hasPrefix("data:image/") ? "<img src=\"\(v)\" alt=\"\">" : "" }
        func fila(_ rol: String, _ d: String, _ n: String, _ f: String) -> String {
            "<tr><th><b>\(esc(rol))</b><small>\(esc(d))</small></th><td>\(esc(n))</td><td class=\"fi\">\(f)</td><td>\(f.isEmpty ? "" : esc(fecha))</td></tr>"
        }
        let rev = a.respuesta("informe#reviso#\(sec)").trimmingCharacters(in: .whitespacesAndNewlines)
        var h = "<div class=\"control\" style=\"--ac:\(acento)\"><div class=\"control-cab\"><span>\(esc(grupo("bru", "control")))</span><span>\(esc(doc)) · \(esc(grupo("bru", "emitidoEl", ["f": fecha])))</span></div>"
        h += "<table><thead><tr><th>\(esc(grupo("bru", "rol")))</th><th>\(esc(grupo("bru", "nombre")))</th><th>\(esc(grupo("bru", "firmaCol")))</th><th class=\"fe\">\(esc(grupo("bru", "fecha")))</th></tr></thead><tbody>"
        h += fila(grupo("bru", "elaboro"), det, nombreInforme, img("elaboro"))
        h += fila(grupo("bru", "reviso"), grupo("bru", "revisoD"), rev, img("reviso"))
        return h + "</tbody></table></div>"
    }
    /// Pone la sección «Mis firmas» (con su estilo) al final de un cuerpo HTML.
    static func conFirmas(_ html: String, sec: String, doc: String, acento: String) -> String {
        let seccion = "<section class=\"firmas-sec\"><h2>\(esc(grupo("fir", "misFirmas")))</h2>\(controlFirmas(sec, doc: doc, fecha: hoyLargo, acento: acento))</section>"
        var h = html.replacingOccurrences(of: "</head>", with: "<style>\(cssFirmas)</style></head>")
        h = h.contains("</body>") ? h.replacingOccurrences(of: "</body>", with: seccion + "</body>") : h + seccion
        return h
    }

    /// El PDF completo: portada, el cuerpo con encabezado y pie en cada hoja, y la contraportada.
    static func pdf(_ cuerpo: String, nombre: String, tema: Tema, cab: (String, String), portada p: Portada, contra c: Contra?) async -> URL? {
        var partes = [PdfDeHtml.Parte(html: portada(tema, p), margen: false, soloPrimera: true),
                      PdfDeHtml.Parte(html: cuerpo, cab: cab, acento: tema.acento)]
        if let c { partes.append(PdfDeHtml.Parte(html: contra(tema, c), margen: false, soloPrimera: true)) }
        return await PdfDeHtml().crear(partes: partes, nombre: nombre)
    }

    /// Un informe de Mi ruta (el día, el mes o el año) con las portadas en burdeos.
    static func ruta(_ cuerpo: String, nombre: String, titulo: String, periodo: String) async -> URL? {
        let pf = Perfil(Almacen.shared)
        let p = Portada(lado: t("metodo"), sobre: t("infRuta"), titulo: esc(titulo), anio: periodo, citaTit: t("miCumbre"), cita: esc(pf.cumbre),
                        ficha: [(t("titular"), pf.nombre.isEmpty ? "—" : pf.nombre), (t("periodo"), titulo), (t("emitido"), hoyLargo), (t("documento"), t("infRuta"))])
        let html = conFirmas(cuerpo, sec: "ruta", doc: "\(grupo("fir", "secRuta")) · \(titulo)", acento: "#6B2A1A")
        return await pdf(html, nombre: nombre, tema: .burdeos, cab: ("SuRoute · \(t("infRuta")) · \(periodo)", titulo), portada: p, contra: contraRuta("msjRuta"))
    }
}

/// Convierte HTML en un PDF A4 (WebKit + UIPrintPageRenderer). Varias partes se unen en un solo archivo: así las tapas
/// van a hoja completa y el cuerpo con márgenes, encabezado y pie.
@MainActor
final class PdfDeHtml: NSObject, WKNavigationDelegate {
    struct Parte {
        var html: String
        var margen = true
        var soloPrimera = false
        var cab: (String, String)? = nil
        var acento: UIColor = .darkGray
    }
    private static var vivos: [PdfDeHtml] = []   // se guarda mientras carga
    private var web: WKWebView?
    private var carga: CheckedContinuation<Bool, Never>?

    func crear(_ html: String, nombre: String) async -> URL? { await crear(partes: [Parte(html: html)], nombre: nombre) }

    func crear(partes: [Parte], nombre: String) async -> URL? {
        PdfDeHtml.vivos.append(self)
        defer { PdfDeHtml.vivos.removeAll { $0 === self }; web = nil }
        let final = PDFDocument()
        for p in partes {
            let w = WKWebView(frame: CGRect(x: 0, y: 0, width: HojaPapel.ancho, height: HojaPapel.alto)); w.navigationDelegate = self; web = w
            let ok = await withCheckedContinuation { (c: CheckedContinuation<Bool, Never>) in carga = c; w.loadHTMLString(p.html, baseURL: nil) }
            guard ok else { continue }
            try? await Task.sleep(nanoseconds: 300_000_000)
            guard let datos = dibujar(w, p), let doc = PDFDocument(data: datos) else { continue }
            for i in 0..<doc.pageCount { if let pg = doc.page(at: i) { final.insert(pg, at: final.pageCount) } }
        }
        guard final.pageCount > 0 else { return nil }
        let u = FileManager.default.temporaryDirectory.appendingPathComponent(nombre.hasSuffix(".pdf") ? nombre : nombre + ".pdf")
        return final.write(to: u) ? u : nil
    }

    private func dibujar(_ w: WKWebView, _ p: Parte) -> Data? {
        let r = Renderizador(); r.cab = p.cab; r.acento = p.acento
        r.addPrintFormatter(w.viewPrintFormatter(), startingAtPageAt: 0)
        let papel = CGRect(x: 0, y: 0, width: HojaPapel.ancho, height: HojaPapel.alto)
        r.setValue(NSValue(cgRect: papel), forKey: "paperRect")
        r.setValue(NSValue(cgRect: p.margen ? papel.insetBy(dx: 42, dy: 30) : papel), forKey: "printableRect")
        if p.cab != nil { r.headerHeight = 26; r.footerHeight = 26 }
        let datos = NSMutableData()
        UIGraphicsBeginPDFContextToData(datos, papel, nil)
        let n = p.soloPrimera ? min(1, r.numberOfPages) : r.numberOfPages
        r.total = n
        for i in 0..<n { UIGraphicsBeginPDFPage(); r.drawPage(at: i, in: UIGraphicsGetPDFContextBounds()) }
        UIGraphicsEndPDFContext()
        return n > 0 ? datos as Data : nil
    }

    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) { carga?.resume(returning: true); carga = nil }
    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) { carga?.resume(returning: false); carga = nil }
    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) { carga?.resume(returning: false); carga = nil }
}

/// Dibuja el encabezado (qué informe y de qué periodo) y el pie (el método y el número de hoja) en cada hoja del cuerpo.
private final class Renderizador: UIPrintPageRenderer {
    var cab: (String, String)?
    var acento: UIColor = .darkGray
    var total = 0
    private let oro = UIColor(red: 0x86 / 255, green: 0x68 / 255, blue: 0x3A / 255, alpha: 1)
    private let linea = UIColor(red: 0xE8 / 255, green: 0xDC / 255, blue: 0xC4 / 255, alpha: 1)
    private func texto(_ s: String, _ f: UIFont, _ c: UIColor, en r: CGRect, derecha: Bool) {
        let p = NSMutableParagraphStyle(); p.alignment = derecha ? .right : .left; p.lineBreakMode = .byTruncatingTail
        (s as NSString).draw(in: r, withAttributes: [.font: f, .foregroundColor: c, .paragraphStyle: p])
    }
    override func drawHeaderForPage(at i: Int, in r: CGRect) {
        guard let cab else { return }
        let fila = CGRect(x: r.minX, y: r.maxY - 16, width: r.width, height: 12)
        texto(cab.0.uppercased(), .systemFont(ofSize: 6.5, weight: .medium), oro, en: CGRect(x: fila.minX, y: fila.minY, width: fila.width * 0.62, height: 12), derecha: false)
        texto(cab.1, .italicSystemFont(ofSize: 7.5), acento, en: CGRect(x: fila.minX + fila.width * 0.62, y: fila.minY, width: fila.width * 0.38, height: 12), derecha: true)
        linea.setFill(); UIRectFill(CGRect(x: r.minX, y: r.maxY - 3, width: r.width, height: 0.5))
    }
    override func drawFooterForPage(at i: Int, in r: CGRect) {
        guard cab != nil else { return }
        linea.setFill(); UIRectFill(CGRect(x: r.minX, y: r.minY + 2, width: r.width, height: 0.5))
        texto("Método Ruta a la Cima", .systemFont(ofSize: 6.5), .gray, en: CGRect(x: r.minX, y: r.minY + 7, width: r.width / 2, height: 12), derecha: false)
        texto("\(i + 1) / \(max(total, i + 1))", .systemFont(ofSize: 7, weight: .semibold), acento, en: CGRect(x: r.midX, y: r.minY + 7, width: r.width / 2, height: 12), derecha: true)
    }
}

/// La hoja del PDF: carta (Letter) en los países que la usan (Colombia, México, Estados Unidos…), A4 en los demás (igual que la web y Android).
enum HojaPapel {
    static let carta: Bool = ["US", "CO", "MX", "CA", "CL", "VE", "PH", "GT", "CR", "PA", "DO", "SV", "HN", "NI", "PR", "BO", "PE", "EC", "UY", "PY", "AR", "419"].contains(Locale.current.region?.identifier ?? "")
    static var ancho: CGFloat { carta ? 612 : 595.2 }
    static var alto: CGFloat { carta ? 792 : 841.8 }
}
