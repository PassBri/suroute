import SwiftUI
import WebKit

/// Mi cuaderno (igual que la web, web/js/87-cuaderno.js, y Android, ui/cuaderno/Cuaderno.kt): hojear página por página
/// el día a día, el mes, el año y el Álbum. El libro lo dibuja el motor compartido (assets/cuaderno/cuaderno.js); aquí se
/// le pasan los datos que ya existen y se guarda lo que se escribe en el mismo lugar de siempre (el cierre del día).
struct MiCuadernoVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    @Environment(\.colorScheme) private var esquema
    @State private var nuevo: Recuerdo?
    @State private var armar: String?
    var body: some View {
        let _ = a.version
        ZStack {
            (esquema == .dark ? Color(red: 0.078, green: 0.098, blue: 0.114) : Color(red: 0.827, green: 0.851, blue: 0.851)).ignoresSafeArea()
            MiCuadernoWeb(datos: MiCuaderno.datos(a), noche: esquema == .dark) { o in
                func s(_ k: String) -> String { o[k] as? String ?? "" }
                switch s("que") {
                case "guardar":
                    guard Fecha.de(s("f")) != nil else { return }
                    a.cambiar("agenda", s("f"), base: ["fecha": .texto(s("f")), "horario": .texto("{}")],
                              ["victorias": .texto(s("v")), "aprendizaje": .texto(s("a")), "gratitud": .texto(s("g"))])
                case "nueva": nuevo = .nuevo(s("f").isEmpty ? Fecha.iso() : s("f"))
                case "album": armar = s("f")
                case "cerrar": cerrar()
                default: break
                }
            }
        }
        .toolbar(.hidden, for: .navigationBar).toolbar(.hidden, for: .tabBar)
        .sheet(item: $nuevo) { HojaRecuerdo($0) }
        .navigationDestination(isPresented: Binding(get: { armar != nil }, set: { if !$0 { armar = nil } })) {
            ArmarAlbumVista(alc: armar ?? String(Fecha.anio), posts: [])
        }
    }
}

@MainActor
enum MiCuaderno {
    /// Los datos del cuaderno, con las mismas claves de la web
    static func datos(_ a: Almacen) -> [String: Any] {
        var dias: [String: Any] = [:], meses: [String: [String: Any]] = [:], anios: [String: Any] = [:]
        for d in a.lista("agenda") where !(d.t("victorias") + d.t("aprendizaje") + d.t("gratitud")).isEmpty {
            dias[d.t("fecha")] = ["v": d.t("victorias"), "a": d.t("aprendizaje"), "g": d.t("gratitud")]
        }
        for m in a.lista("mes") { meses[m.t("clave")] = ["logros": m.t("logros"), "agradecido": m.t("agradecido")] }
        let metas = (a.docs["meta_mes"] ?? [:]).map { MetaMes(d: $0.value, clave: $0.key) }.sorted { ($0.orden, $0.clave) < ($1.orden, $1.clave) }
        for m in metas {
            let k = String(format: "%04d-%02d", m.anio, m.mes)
            var x = meses[k] ?? [:], l = x["metas"] as? [[String: Any]] ?? []
            l.append(["t": m.texto, "p": m.avance]); x["metas"] = l; meses[k] = x
        }
        for b in a.lista("balance") { if let n = b.i("anio") { anios[String(n)] = ["mejor": b.t("loMejor"), "sigue": b.t("objetivosProximo")] } }
        let recuerdos: [[String: Any]] = Album.todos(a).map { r in
            ["id": r.id, "f": r.f, "t": r.t, "n": r.n, "o": r.o, "fotos": r.fotos.map { ["r": $0.r, "w": $0.w, "h": $0.h] as [String: Any] }]
        }
        return ["hoy": Fecha.iso(), "dias": dias, "meses": meses, "anios": anios, "recuerdos": recuerdos]
    }
    /// El motor se copia junto a las fotos, así WebKit puede leer las dos cosas (igual que el del álbum)
    static func preparar() -> URL? {
        guard let origen = Bundle.main.url(forResource: "index", withExtension: "html", subdirectory: "cuaderno")?.deletingLastPathComponent() else { return nil }
        let fm = FileManager.default, destino = fm.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("cuaderno", isDirectory: true)
        try? fm.removeItem(at: destino)
        do { try fm.copyItem(at: origen, to: destino) } catch { return nil }
        return destino.appendingPathComponent("index.html")
    }
}

private struct MiCuadernoWeb: UIViewRepresentable {
    let datos: [String: Any]
    let noche: Bool
    let alMensaje: ([String: Any]) -> Void
    func makeCoordinator() -> Coord { Coord(self) }
    func makeUIView(context: Context) -> WKWebView {
        let cfg = WKWebViewConfiguration(); cfg.userContentController.add(context.coordinator, name: "suroute")
        let w = WKWebView(frame: .zero, configuration: cfg); w.isOpaque = false; w.backgroundColor = .clear
        w.scrollView.isScrollEnabled = false; w.navigationDelegate = context.coordinator
        if let u = MiCuaderno.preparar() { w.loadFileURL(u, allowingReadAccessTo: Album.biblioteca) }
        return w
    }
    func updateUIView(_ w: WKWebView, context: Context) {
        context.coordinator.padre = self
        context.coordinator.recuerdos(w)
    }
    static func dismantleUIView(_ w: WKWebView, coordinator: Coord) { w.configuration.userContentController.removeScriptMessageHandler(forName: "suroute") }

    @MainActor
    final class Coord: NSObject, WKScriptMessageHandler, WKNavigationDelegate {
        var padre: MiCuadernoWeb
        private var firma: String?
        init(_ p: MiCuadernoWeb) { padre = p }
        private func firmaDe(_ d: [String: Any]) -> String {
            (d["recuerdos"] as? [[String: Any]] ?? []).map { r in "\(r["id"] ?? "")\(r["f"] ?? "")\(r["t"] ?? "")\(r["n"] ?? "")\((r["fotos"] as? [Any])?.count ?? 0)" }.joined(separator: "|")
        }
        /// Solo si cambió un recuerdo: vuelve a pintar sin perder la página (lo escrito ya lo muestra el propio cuaderno)
        func recuerdos(_ w: WKWebView) {
            guard let antes = firma else { return }
            let f = firmaDe(padre.datos); guard f != antes else { return }
            firma = f
            w.callAsyncJavaScript("window.CUADERNO&&CUADERNO.datos(d)", arguments: ["d": padre.datos], in: nil, in: .page, completionHandler: nil)
        }
        func webView(_ w: WKWebView, didFinish navigation: WKNavigation!) {
            firma = firmaDe(padre.datos)
            let d: [String: Any] = ["datos": padre.datos, "idioma": Locale.current.language.languageCode?.identifier ?? "es", "noche": padre.noche]
            w.callAsyncJavaScript("CuadernoSR.app(d)", arguments: ["d": d], in: nil, in: .page, completionHandler: nil)
        }
        func userContentController(_ u: WKUserContentController, didReceive m: WKScriptMessage) {
            guard let s = m.body as? String, let o = try? JSONSerialization.jsonObject(with: Data(s.utf8)) as? [String: Any] else { return }
            if o["que"] as? String == "foto", let r = o["r"] as? String {
                let w = m.webView
                Task { @MainActor in
                    let url = await Album.asegurar(r)?.absoluteString ?? ""
                    w?.callAsyncJavaScript("window.CUADERNO&&CUADERNO.foto(r,u)", arguments: ["r": r, "u": url], in: nil, in: .page, completionHandler: nil)
                }
            } else { padre.alMensaje(o) }
        }
    }
}
