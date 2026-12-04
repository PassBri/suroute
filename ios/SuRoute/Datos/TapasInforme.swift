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
        .tapa{--tf:\(c.tf);--ta:\(c.ta);--tv:\(c.tv);--tg:\(c.tg);--trgb:\(c.trgb);position:relative;overflow:hidden;background:var(--tf);color:#F3EDE0;display:flex;width:595px;height:841px;font-family:-apple-system,sans-serif}
        .tapa-mapa{position:absolute;inset:0}.tapa-mapa svg{width:100%;height:100%;display:block}
        .tapa-mapa::after{content:"";position:absolute;inset:0;background:radial-gradient(ellipse 70% 55% at 50% 48%,rgb(var(--trgb)/.88) 0,rgb(var(--trgb)/.55) 55%,rgb(var(--trgb)/.15) 100%)}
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
        """
    }
    private static func doc(_ t: Tema, _ cuerpo: String) -> String {
        let idioma = Locale.current.language.languageCode?.identifier ?? "es"
        return "<!doctype html><html lang=\"\(idioma)\"\(idioma == "ar" ? " dir=\"rtl\"" : "")><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=595\"><style>\(css(t))</style></head><body>\(cuerpo)</body></html>"
    }
    /// [titulo], [cita] y [lema] pueden llevar <br>; lo demás se escapa.
    static func portada(_ t: Tema, _ p: Portada) -> String {
        var h = "<section class=\"tapa\"><div class=\"tapa-mapa\">" + archivo("mapa", "svg") + "</div><div class=\"tapa-in\">"
        h += "<header><img src=\"\(logo)\" alt=\"SuRoute\"><span>\(esc(p.lado))</span></header>"
        h += "<div class=\"tapa-centro\"><p class=\"tapa-sobre\">\(esc(p.sobre))</p><h1>\(p.titulo)</h1>"
        if !p.anio.isEmpty { h += "<p class=\"tapa-anio\">\(esc(p.anio))</p>" }
        h += "<i class=\"tapa-regla\"></i>"
        if !p.cita.isEmpty { h += "<blockquote><small>\(esc(p.citaTit))</small>\(p.cita)</blockquote>" }
        h += "</div><dl class=\"tapa-ficha\">"
        for (a, b) in p.ficha { h += "<div><dt>\(esc(a))</dt><dd>\(esc(b))</dd></div>" }
        h += "</dl></div></section>"
        return doc(t, h)
    }
    static func contra(_ t: Tema, _ c: Contra) -> String {
        var h = "<section class=\"tapa contra\"><div class=\"tapa-mapa\">" + archivo("mapa", "svg") + "</div><div class=\"tapa-in\"><div class=\"tapa-centro\">"
        h += "<svg class=\"contra-sello\" viewBox=\"0 0 64 64\"><circle cx=\"32\" cy=\"30\" r=\"24\" fill=\"none\" stroke=\"#F0D9A6\" stroke-width=\"2.4\" stroke-dasharray=\"140 12\" transform=\"rotate(100 32 30)\"/><circle cx=\"32\" cy=\"57\" r=\"3.2\" fill=\"#C9973B\"/></svg>"
        h += "<p class=\"tapa-sobre\">\(esc(c.sobre))</p><p class=\"contra-lema\">\(c.lema)</p><i class=\"tapa-regla\"></i>"
        h += "<p class=\"contra-msj\">\(esc(c.msj))</p><p class=\"contra-firma\">\(esc(c.firma))</p></div>"
        h += "<footer class=\"contra-pie\"><img src=\"\(logo)\" alt=\"SuRoute\"><span>suroute.com · Método Ruta a la Cima</span></footer></div></section>"
        return doc(t, h)
    }
    static func contraRuta(_ msj: String) -> Contra { Contra(sobre: t("sigue"), lema: t("lemaRuta"), msj: t(msj), firma: t("firma")) }
    static func contraFin(_ msj: String) -> Contra { Contra(sobre: t("sigue"), lema: t("lemaFin"), msj: t(msj), firma: t("firma")) }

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
        return await pdf(cuerpo, nombre: nombre, tema: .burdeos, cab: ("SuRoute · \(t("infRuta")) · \(periodo)", titulo), portada: p, contra: contraRuta("msjRuta"))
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
            let w = WKWebView(frame: CGRect(x: 0, y: 0, width: 595, height: 842)); w.navigationDelegate = self; web = w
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
        let papel = CGRect(x: 0, y: 0, width: 595.2, height: 841.8)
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
