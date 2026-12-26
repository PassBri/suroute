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
    @State private var pdf: URL?
    @State private var preparando = false
    @State private var brujula = false
    @State private var anioBrujula: Int?
    @State private var posts: [Post] = []
    @State private var recorte: Recorte?
    private struct Recorte: Identifiable { let r: Recuerdo, k: Int, alc: String; var id: String { "\(r.id)-\(k)" } }
    /// «Hojear» el Álbum de un año abre el cuaderno directo en su Álbum
    let albumDe: String
    /// «Ver mi agenda» desde «Tu día» abre el cuaderno en ese día
    let dia: String
    init(albumDe: String = "", dia: String = "") { self.albumDe = albumDe; self.dia = dia }
    /// Un recuerdo o una publicación propia, para cambiar sus páginas o sus fotos desde el libro
    private func fuente(_ alc: String, _ id: String) -> Recuerdo? {
        if id.hasPrefix("post:") { return posts.first { "post:\($0.id)" == id }.map { Album.recuerdoPost(a, alc, $0) } }
        return Album.todos(a).first { $0.id == id }
    }
    private func guardarFuente(_ alc: String, _ r: Recuerdo, antes: Recuerdo) {
        if r.id.hasPrefix("post:") { if let p = posts.first(where: { "post:\($0.id)" == r.id }) { Album.guardarPost(a, alc, p, r) } } else { Album.guardar(a, r, antes: antes) }
    }
    var body: some View {
        let _ = a.version
        ZStack {
            (esquema == .dark ? Color(red: 0.078, green: 0.098, blue: 0.114) : Color(red: 0.827, green: 0.851, blue: 0.851)).ignoresSafeArea()
            MiCuadernoWeb(datos: MiCuaderno.datos(a, posts: posts), noche: esquema == .dark, letra: a.respuesta("cuaderno#letra"), tapas: a.respuesta("cuaderno#tapas"), hoja: a.respuesta("cuaderno#hoja"), nombre: a.respuesta("cuaderno#nombre"), albumDe: albumDe, dia: dia, ajustes: MiCuaderno.ajustes(a),
                         album: { await Album.datos(a, $0, posts: posts, nombre: Perfil(a).nombre) }) { o in
                func s(_ k: String) -> String { o[k] as? String ?? "" }
                switch s("que") {
                case "guardar":
                    guard Fecha.de(s("f")) != nil else { return }
                    a.cambiar("agenda", s("f"), base: ["fecha": .texto(s("f")), "horario": .texto("{}")],
                              ["victorias": .texto(s("v")), "aprendizaje": .texto(s("a")), "gratitud": .texto(s("g"))])
                // Una respuesta («cuaderno#letra»), así la letra es la misma en la web y en los teléfonos
                case "letra": a.responder("cuaderno", "cuaderno#letra", s("v"))
                // El color de la tapa de cada año («2026:azul,2025:verde»)
                case "tapas": a.responder("cuaderno", "cuaderno#tapas", s("v"))
                // El tipo de hoja y el nombre de la tapa
                case "hoja", "nombre": a.responder("cuaderno", "cuaderno#" + s("que"), s("v"))
                // Lo que se edita en la página: un recuerdo cambia de verdad; de una publicación, solo su texto en el Álbum
                case "cambiar":
                    if s("id").hasPrefix("post:") {
                        var x = Album.cfg(a, s("a"))["txt"] as? [String: [String: String]] ?? [:]
                        x[s("id")] = ["t": s("t"), "n": s("n")]; Album.poner(a, s("a"), "txt", x)
                    } else if let antes = Album.todos(a).first(where: { $0.id == s("id") }) {
                        var r = antes; r.t = s("t"); r.n = s("n"); r.f = s("f"); Album.guardar(a, r, antes: antes)
                    }
                case "sacar": if ["ex", "exf"].contains(s("k")) { Album.alternar(a, s("a"), s("k"), s("v")) }
                case "crear": var r = Recuerdo.nuevo(s("f")); r.n = s("n"); Album.guardar(a, r, antes: nil)
                case "nueva": nuevo = .nuevo(s("f").isEmpty ? Fecha.iso() : s("f"))
                case "imprimir":
                    preparando = true
                    Task { pdf = await PdfCuaderno.crear(s("h"), nombre: s("n")); preparando = false }
                // Lo propio de cada página: su letra y su nota
                case "ajuste": a.responder("cuaderno", "cuaderno#" + s("k"), s("v"))
                // La agenda cambiada desde el cuaderno (el lápiz): lo mismo que se escribe en «Tu día» (igual que la web y Android)
                case "agenda":
                    let f = s("f"); guard Fecha.de(f) != nil, let x = o["o"] as? [String: Any] else { return }
                    MiCuaderno.guardarAgenda(a, f, x)
                // El balance del mes y del año, el mismo que se escribe en Mi ruta
                case "mes":
                    let p = s("f").split(separator: "-").compactMap { Int64($0) }, x = o["o"] as? [String: String] ?? [:]
                    guard p.count == 2 else { return }
                    a.cambiar("mes", s("f"), base: ["clave": .texto(s("f")), "anio": .entero(p[0]), "mes": .entero(p[1])], x.mapValues { .texto($0) })
                case "anio":
                    let x = o["o"] as? [String: String] ?? [:]
                    guard let n = Int64(s("f")) else { return }
                    for (k, clave) in [("mejor", "loMejor"), ("sigue", "objetivosProximo")] { if let v = x[k] { a.cambiar("balance", s("f"), base: ["anio": .entero(n)], [clave: .texto(v)]) } }
                // La portada del Álbum es la misma de «Armar mi álbum»: título, subtítulo y foto
                case "portada":
                    let x = o["o"] as? [String: Any] ?? [:]
                    for k in ["d", "ti", "su", "tapa", "ct", "fr", "ca", "fi", "mano", "lema", "exp", "res", "lug"] { if let v = x[k] as? String { Album.poner(a, s("f"), k, v) } }
                // El informe de la Brújula de ese año (o de la general), el mismo que se descarga desde la Brújula
                case "informe":
                    preparando = true
                    Task { pdf = await InformeBrujula.pdf(a, anio: Int(s("f")), resumen: !s("r").isEmpty); preparando = false }
                case "album": if albumDe.isEmpty { armar = s("f") } else { cerrar() }
                case "editar":
                    if let r = fuente(s("a"), s("id")), let k = r.fotos.firstIndex(where: { $0.r == s("k") }) { recorte = Recorte(r: r, k: k, alc: s("a")) }
                case "datos": if let r = Album.todos(a).first(where: { $0.id == s("id") }) { nuevo = r }
                // Cómo van las fotos de una página: sus páginas (pg) y su diseño propio (dz)
                case "acomodar":
                    guard let antes = fuente(s("f"), s("id")), let x = o["o"] as? [String: Any] else { return }
                    var r = antes
                    if let pg = x["pg"] { r.pg = PagAlb.de(pg); r.ly = "" }
                    if let dz = x["dz"] as? String { r.dz = dz }
                    guardarFuente(s("f"), r, antes: antes)
                case "brujula": anioBrujula = Int(s("f")); brujula = true
                case "cerrar": cerrar()
                default: break
                }
            }
            if preparando { ProgressView().controlSize(.large).padding(28).background(.regularMaterial, in: RoundedRectangle(cornerRadius: 20)) }
        }
        .sheet(item: $pdf) { HojaCompartir(url: $0) }
        .toolbar(.hidden, for: .navigationBar).toolbar(.hidden, for: .tabBar)
        .task { if let yo = Red.yo { posts = (try? await Red.postsDe(yo)) ?? [] } }
        // Recortar y ajustar una foto, encima del libro: la de un recuerdo o la de una publicación (solo en su Álbum)
        .sheet(item: $recorte) { x in
            HojaEncuadre(foto: x.r.fotos[x.k]) { nueva in var r = x.r; r.fotos[x.k] = nueva; guardarFuente(x.alc, r, antes: x.r) }
        }
        .sheet(isPresented: $brujula) { BrujulaVista(anio: anioBrujula) }
        .sheet(item: $nuevo) { HojaRecuerdo($0) }
        .navigationDestination(isPresented: Binding(get: { armar != nil }, set: { if !$0 { armar = nil } })) {
            ArmarAlbumVista(alc: armar ?? String(Fecha.anio), posts: [])
        }
    }
}

@MainActor
enum MiCuaderno {
    /// Guarda en «Tu día» lo que se cambió en la agenda del cuaderno: intención, las 3 cumbres y las actividades con su ✓.
    static func guardarAgenda(_ a: Almacen, _ f: String, _ x: [String: Any]) {
        if let i = x["i"] as? String { Plan.campo(a, f, "intencion", .texto(String(i.prefix(200)))) }
        if let act = x["act"] as? [String: Any] {
            var nuevo: [Int: (String, Bool)] = [:]
            for (k, v) in act { if let h = Int(k), let l = v as? [Any] { nuevo[h] = (String(((l.first as? String) ?? "").prefix(200)), (l.count > 1 ? l[1] as? Bool : nil) ?? false) } }
            for h in Set(Plan.horario(a, f).keys).union(nuevo.keys) { Plan.hora(a, f, h, nuevo[h]?.0 ?? "") }
            for h in 0..<24 { let si = nuevo[h]?.1 ?? false; if si != Plan.hecha(a, f, h) { a.responder("dia", "dia#\(f)#\(h)#hecho", si ? "1" : "") } }
        }
        if let top = x["top"] as? [[String: Any]] {
            let antes = Plan.tops(a, f)
            let l: [Plan.Top] = top.enumerated().map { i, q in
                let t = ((q["t"] as? String) ?? "").trimmingCharacters(in: .whitespaces)
                return Plan.Top(t: t, meta: i < antes.count && antes[i].t == t ? antes[i].meta : "", hecho: (q["h"] as? Bool) ?? false)
            }
            Plan.guardarTops(a, f, l)
        }
    }

    /// La agenda de cada día: intención, las 3 cumbres, actividades por hora, hábitos, energía y clima.
    static func agendaDeCadaDia(_ a: Almacen) -> [String: [String: Any]] {
        var fechas = Set((a.docs["agenda"] ?? [:]).keys).union((a.docs["checklist"] ?? [:]).keys)
        for k in (a.docs["respuesta"] ?? [:]).keys {
            if k.hasPrefix("bien#") { fechas.insert(String(k.dropFirst(5))) }
            else if k.hasPrefix("dia#") && k.hasSuffix("#top") { fechas.insert(String(k.dropFirst(4).dropLast(4))) }
        }
        let total = Habitos.lista(a).count
        let colores = ["sol": "#E8A317", "tormenta": "#E0662A", "niebla": "#7A8896", "valle": "#3E8A5A"]
        var out: [String: [String: Any]] = [:]
        for f in fechas where f.range(of: #"^\d{4}-\d{2}-\d{2}$"#, options: .regularExpression) != nil {
            let ag = Plan.agenda(a, f)
            let tops: [[String: Any]] = Plan.tops(a, f).filter { !$0.t.trimmingCharacters(in: .whitespaces).isEmpty }.prefix(3).map { ["t": $0.t, "h": $0.hecho] }
            let horas = Plan.horario(a, f).filter { !$0.value.trimmingCharacters(in: .whitespaces).isEmpty }.sorted { ($0.key + 20) % 24 < ($1.key + 20) % 24 }
            let acts: [[Any]] = horas.map { [String(format: "%02d:00", $0.key), $0.value.trimmingCharacters(in: .whitespaces), Plan.hecha(a, f, $0.key)] }
            let clima = Bienestar.leer(a, f).clima ?? ""
            let n = Habitos.marcados(a, f).count, en = ag.i("energia") ?? 0, int = ag.t("intencion").trimmingCharacters(in: .whitespaces)
            if int.isEmpty && tops.isEmpty && acts.isEmpty && n == 0 && en == 0 && clima.isEmpty { continue }
            out[f] = ["i": int, "top": tops, "act": acts, "hab": ["n": n, "de": total], "en": en,
                      "cl": clima.isEmpty ? "" : L("bi_clima_\(clima)"), "cc": colores[clima] ?? ""]
        }
        return out
    }

    /// Los datos del cuaderno, con las mismas claves de la web
    static func datos(_ a: Almacen, posts: [Post]) -> [String: Any] {
        var dias: [String: Any] = [:], meses: [String: [String: Any]] = [:], anios: [String: Any] = [:]
        for d in a.lista("agenda") where !(d.t("victorias") + d.t("aprendizaje") + d.t("gratitud")).isEmpty {
            dias[d.t("fecha")] = ["v": d.t("victorias"), "a": d.t("aprendizaje"), "g": d.t("gratitud")]
        }
        // La agenda de cada día (igual que la web y Android): lo anotado en «Tu día»
        for (f, ag) in agendaDeCadaDia(a) {
            var x = dias[f] as? [String: Any] ?? ["v": "", "a": "", "g": ""]
            x["ag"] = ag; dias[f] = x
        }
        for m in a.lista("mes") { meses[m.t("clave")] = ["logros": m.t("logros"), "agradecido": m.t("agradecido")] }
        let metas = (a.docs["meta_mes"] ?? [:]).map { MetaMes(d: $0.value, clave: $0.key) }.sorted { ($0.orden, $0.clave) < ($1.orden, $1.clave) }
        for m in metas {
            let k = String(format: "%04d-%02d", m.anio, m.mes)
            var x = meses[k] ?? [:], l = x["metas"] as? [[String: Any]] ?? []
            l.append(["t": m.texto, "p": m.avance, "m": m.metaAnualId ?? "", "d": m.dias.sorted()]); x["metas"] = l; meses[k] = x
        }
        for b in a.lista("balance") { if let n = b.i("anio") { anios[String(n)] = ["mejor": b.t("loMejor"), "sigue": b.t("objetivosProximo")] } }
        let recuerdos: [[String: Any]] = (Album.todos(a) + publicaciones(a, posts)).map { r in
            let fotos: [[String: Any]] = r.fotos.map { f in var x: [String: Any] = ["r": f.r, "w": f.w, "h": f.h]; f.edicion(&x); return x }
            return ["id": r.id, "f": r.f, "t": r.t, "n": r.n, "o": r.o, "fotos": fotos]
        }
        // Las metas del año con la cumbre a la que aportan: así cada mes y cada día saben hacia dónde suben
        let cas = Cascada(a)
        let anuales: [[String: Any]] = cas.anuales.map { m in
            let c = cas.propositos.first { $0.clave == m.propositoId }?.titulo ?? ""
            return ["id": m.clave, "a": m.anio, "t": m.titulo, "av": Double(m.d.i("avance") ?? 0) / 100, "c": c]
        }
        // Una firma de lo que cambia en el Álbum (recuerdos, diseño y páginas), para volver a pintarlo después de editar
        let alb = (a.docs["respuesta"] ?? [:]).filter { $0.key.hasPrefix("alb#") || $0.key.hasPrefix("albcfg#") }.sorted { $0.key < $1.key }.map { $0.key + $0.value.t("valor") }.joined().hashValue
        return ["alb": alb, "metas": anuales, "hoy": Fecha.iso(), "dias": dias, "meses": meses, "anios": anios, "recuerdos": recuerdos, "brujulas": brujulas(a, posts), "nombre": Perfil(a).nombre]
    }
    /// Las publicaciones propias con foto, igual que entran en el Álbum del año (respetan lo que allí se sacó y sus textos)
    private static func publicaciones(_ a: Almacen, _ posts: [Post]) -> [Recuerdo] {
        posts.compactMap { p -> Recuerdo? in
            let alc = String(p.anio ?? Fecha.cal.component(.year, from: p.fecha)), c = Album.cfg(a, alc)
            var r = Album.recuerdoPost(a, alc, p)
            guard (c["pub"] as? Bool) != false, !Album.lista(c, "ex").contains(r.id) else { return nil }
            let fuera = Album.lista(c, "exf"); r.fotos = r.fotos.filter { !fuera.contains($0.r) }
            guard !r.fotos.isEmpty else { return nil }
            if let t = (c["txt"] as? [String: [String: String]])?[r.id] { r.t = t["t"] ?? r.t; r.n = t["n"] ?? r.n }
            if !r.f.hasPrefix(alc) { r.f = "\(alc)-01-01" }
            return r
        }
    }
    /// La Brújula de 9 cuadros de cada año que la tenga, y la general («»)
    private static func brujulas(_ a: Almacen, _ posts: [Post]) -> [String: Any] {
        var r: [String: Any] = ["": brujula(a, nil, posts)]
        for y in Brujula.anios(a) { r[String(y)] = brujula(a, y, posts) }
        return r
    }
    private static func brujula(_ a: Almacen, _ anio: Int?, _ posts: [Post]) -> [String: Any] {
        let b = Brujula(a, anio: anio)
        func frase(_ c: Casilla?) -> String { guard let c else { return "" }; return (c.afirmacion.isEmpty ? c.titulo : c.afirmacion).trimmingCharacters(in: .whitespacesAndNewlines) }
        let cumbre = frase(b.cumbre)
        let camps: [[String: Any]] = Campamento.fijos.enumerated().map { i, cod in
            ["n": Campamento.nombre(cod), "t": frase(b.campamentos[i]), "p": b.campamentos[i].map { b.pct(a, $0) } ?? 0]
        }
        let pub = b.cumbre?.d["publicacionId"]?.texto ?? ""
        let foto = pub.isEmpty ? "" : posts.first { $0.id == pub }?.image_url ?? ""
        return ["foto": foto, "anio": b.anio ?? 0, "cumbre": cumbre.isEmpty ? Perfil(a).cumbre : cumbre, "camps": camps]
    }
    /// Lo propio de cada página (su letra y su nota): todas las respuestas «cuaderno#…», sin el prefijo
    static func ajustes(_ a: Almacen) -> [String: String] {
        var r: [String: String] = [:]
        for (k, d) in a.docs["respuesta"] ?? [:] where k.hasPrefix("cuaderno#") { r[String(k.dropFirst(9))] = d.t("valor") }
        return r
    }
    private static var listos = false
    /// El cuero, el papel y las letras del cuaderno, que el Álbum también usa (una vez por apertura de la app)
    static func materiales() { if !listos { _ = preparar() } }
    /// El motor se copia junto a las fotos, así WebKit puede leer las dos cosas (igual que el del álbum)
    static func preparar() -> URL? {
        guard let origen = Bundle.main.url(forResource: "index", withExtension: "html", subdirectory: "cuaderno")?.deletingLastPathComponent() else { return nil }
        let fm = FileManager.default, destino = fm.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("cuaderno", isDirectory: true)
        try? fm.removeItem(at: destino)
        do { try fm.copyItem(at: origen, to: destino) } catch { return nil }
        listos = true
        // El motor del álbum, para que las fotos se vean con su edición (encuadre, filtro y luz)
        if let js = Bundle.main.url(forResource: "album", withExtension: "js", subdirectory: "album") {
            let alb = destino.deletingLastPathComponent().appendingPathComponent("album", isDirectory: true)
            try? fm.createDirectory(at: alb, withIntermediateDirectories: true)
            try? fm.removeItem(at: alb.appendingPathComponent("album.js")); try? fm.copyItem(at: js, to: alb.appendingPathComponent("album.js"))
        }
        return destino.appendingPathComponent("index.html")
    }
}

/// El cuaderno en PDF (A5, una página por hoja): el documento lo arma el motor. Desde la hoja de compartir se imprime o se guarda.
@MainActor
private final class PdfCuaderno: NSObject, WKNavigationDelegate {
    private static var vivos: [PdfCuaderno] = []
    private var carga: CheckedContinuation<Bool, Never>?
    static func crear(_ html: String, nombre: String) async -> URL? {
        let m = PdfCuaderno(); vivos.append(m); defer { vivos.removeAll { $0 === m } }
        let doc = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("cuaderno/imprimir.html")
        guard (try? html.write(to: doc, atomically: true, encoding: .utf8)) != nil else { return nil }
        defer { try? FileManager.default.removeItem(at: doc) }
        let papel = CGRect(x: 0, y: 0, width: 419.53, height: 595.28)
        let w = WKWebView(frame: papel); w.navigationDelegate = m
        let ok = await withCheckedContinuation { (c: CheckedContinuation<Bool, Never>) in m.carga = c; w.loadFileURL(doc, allowingReadAccessTo: Album.biblioteca) }
        guard ok else { return nil }
        for _ in 0..<100 {
            if (try? await w.evaluateJavaScript("window.LISTO===true")) as? Bool == true { break }
            try? await Task.sleep(nanoseconds: 300_000_000)
        }
        let r = UIPrintPageRenderer(); r.addPrintFormatter(w.viewPrintFormatter(), startingAtPageAt: 0)
        r.setValue(NSValue(cgRect: papel), forKey: "paperRect"); r.setValue(NSValue(cgRect: papel), forKey: "printableRect")
        let datos = NSMutableData()
        UIGraphicsBeginPDFContextToData(datos, papel, nil)
        for i in 0..<r.numberOfPages { UIGraphicsBeginPDFPage(); r.drawPage(at: i, in: UIGraphicsGetPDFContextBounds()) }
        UIGraphicsEndPDFContext()
        let u = FileManager.default.temporaryDirectory.appendingPathComponent(nombre.replacingOccurrences(of: "/", with: "-") + ".pdf")
        return (try? (datos as Data).write(to: u)) != nil ? u : nil
    }
    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) { carga?.resume(returning: true); carga = nil }
    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) { carga?.resume(returning: false); carga = nil }
    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) { carga?.resume(returning: false); carga = nil }
}

private struct MiCuadernoWeb: UIViewRepresentable {
    let datos: [String: Any]
    let noche: Bool
    let letra: String
    let tapas: String
    let hoja: String
    let nombre: String
    let albumDe: String
    let dia: String
    let ajustes: [String: String]
    let album: (String) async -> String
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
            (d["recuerdos"] as? [[String: Any]] ?? []).map { r in "\(r["id"] ?? "")\(r["f"] ?? "")\(r["t"] ?? "")\(r["n"] ?? "")\((r["fotos"] as? [Any])?.count ?? 0)" }.joined(separator: "|") + "\(d["brujulas"] ?? "")\(d["nombre"] ?? "")\(d["alb"] ?? "")"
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
            var d: [String: Any] = ["album": true, "datos": padre.datos, "idioma": Locale.current.language.languageCode?.identifier ?? "es", "noche": padre.noche, "letra": padre.letra, "tapas": padre.tapas, "hoja": padre.hoja, "nombre": padre.nombre]
            d["ajustes"] = padre.ajustes
            if !padre.dia.isEmpty { d["dia"] = padre.dia }
            if !padre.albumDe.isEmpty { d["vista"] = "album"; d[Album.esAnio(padre.albumDe) ? "anio" : "suelto"] = padre.albumDe }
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
            } else if o["que"] as? String == "albumDatos", let f = o["f"] as? String {
                // Las páginas del Álbum de ese año, tal como se diseñaron: el cuaderno las hojea como suyas
                let w = m.webView, pedir = padre.album
                Task { @MainActor in
                    let d = await pedir(f)
                    w?.callAsyncJavaScript("window.CUADERNO&&CUADERNO.albumDatos(a,JSON.parse(d))", arguments: ["a": f, "d": d], in: nil, in: .page, completionHandler: nil)
                }
            } else { padre.alMensaje(o) }
        }
    }
}
