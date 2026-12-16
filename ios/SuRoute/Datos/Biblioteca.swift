import Foundation
import Supabase

/// La biblioteca: libros, guías, bonos y planificadores. Igual que la web (84-biblioteca.js) y Android (ContentRepository.kt).
///  · Catálogo: la tabla «obras» (la edita Brian desde el panel de la web); sin nube, el index.json que trae la app.
///  · Obra completa: depósito privado «biblioteca» › obras/<id>.json, si public.puede_leer() lo permite (mientras la tienda
///    esté abierta, cualquiera con cuenta). Se guarda en el teléfono para leer sin conexión.
///  · Muestra gratis: muestras/<id>.json (o la que trae la app). PDF para descargar: pdf/<id>.pdf con un enlace que vence.
///  · Transición: mientras el paquete no esté en el depósito, se lee lo que trae la app.
enum Biblioteca {
    private(set) static var catalogo: [IndiceCuaderno]?
    /// Las obras que esta cuenta lee completas; nil = la biblioteca aún no está en la nube (se usa lo que trae la app).
    private(set) static var acceso: Set<String>?
    private(set) static var conCuenta = false
    private static var de: String? = "-"
    private static var cache: [String: Cuaderno] = [:]

    private struct Fila: Decodable {
        let id: String, titulo: String
        let subtitulo: String?, coleccion: String?, orden: Int?, tipo: String?, descripcion: String?, precio_cop: Int?
        let gratis: Bool?, publicada: Bool?, version: Int?, secciones: Int?, campos: Int?, mb: Double?, pdf: Bool?
    }

    static func ficha(_ id: String) -> IndiceCuaderno? { (catalogo ?? Contenido.local).first { $0.id == id } }
    static func puede(_ id: String) -> Bool {
        guard let a = acceso else { return ficha(id)?.enApp != false }
        return a.contains(id) || ficha(id)?.gratis == true
    }

    static func nombreColeccion(_ c: String) -> String {
        switch c {
        case "lecturas": return L("etapa_lecturas")
        case "finanzas": return L("etapa_finanzas")
        case "bonos": return L("etapa_bonos")
        case "planificadores": return L("etapa_planificadores")
        case "facilitador": return L("etapa_facilitadores")
        default: return c.capitalizedPrimeraLetra
        }
    }

    /// Arma el catálogo con la nube y los permisos de la cuenta (de nuevo si cambió la cuenta).
    @MainActor static func cargar() async {
        let u = await Nube.shared?.usuario()
        if u == de && catalogo != nil { return }
        de = u; cache = [:]; conCuenta = u != nil
        guard let sb = Red.sb else { catalogo = Contenido.local; acceso = nil; return }
        var lista = Contenido.local
        if let filas: [Fila] = try? await sb.from("obras").select().execute().value, !filas.isEmpty {
            var m = Dictionary(uniqueKeysWithValues: lista.map { ($0.id, $0) })
            for f in filas {
                m[f.id] = IndiceCuaderno(id: f.id, title: f.titulo, subtitle: f.subtitulo, category: f.coleccion, order: f.orden, inputs: f.campos,
                                         kind: f.tipo, descripcion: f.descripcion, precio: f.precio_cop, gratis: f.gratis, publicada: f.publicada, version: f.version,
                                         sections: f.secciones, mb: f.mb, pdf: f.pdf, enApp: m[f.id]?.enApp ?? false)
            }
            lista = m.values.sorted { ($0.order ?? 0) < ($1.order ?? 0) }
        }
        catalogo = lista
        if u == nil { acceso = nil } else {
            let ids: [String]? = try? await sb.rpc("mis_obras").execute().value
            acceso = ids.map { Set($0) }
        }
    }

    private static func carpeta() -> URL {
        let u = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("biblioteca", isDirectory: true)
        try? FileManager.default.createDirectory(at: u, withIntermediateDirectories: true)
        return u
    }

    /// La obra: completa si se puede (guardada, del depósito o de la app); si no, la muestra gratis.
    @MainActor static func cuaderno(_ id: String) async -> Cuaderno? {
        await cargar()
        if let c = cache[id] { return c }
        let x = ficha(id), dec = JSONDecoder()
        func nombre(_ c: Cuaderno) -> Cuaderno { var c = c; if let x { c.title = x.title; c.subtitle = x.subtitle; c.category = x.category }; return c }
        var r: Cuaderno?
        if puede(id) {
            let guardada = carpeta().appendingPathComponent("\(id)-\(x?.version ?? 1).json")
            if acceso != nil, let sb = Red.sb {
                if let d = try? Data(contentsOf: guardada), let c = try? dec.decode(Cuaderno.self, from: d) { r = c }
                else if let d = try? await sb.storage.from("biblioteca").download(path: "obras/\(id).json"), let c = try? dec.decode(Cuaderno.self, from: d) {
                    try? d.write(to: guardada); r = c
                }
            }
            if r == nil { r = Contenido.cuaderno(id) }
        }
        if r == nil {
            var m: Cuaderno?
            if let sb = Red.sb, let d = try? await sb.storage.from("biblioteca").download(path: "muestras/\(id).json") { m = try? dec.decode(Cuaderno.self, from: d) }
            if m == nil, let u = Bundle.main.url(forResource: id, withExtension: "json", subdirectory: "content/muestras"), let d = try? Data(contentsOf: u) { m = try? dec.decode(Cuaderno.self, from: d) }
            var c = m ?? Cuaderno(id: id, title: x?.title ?? id, subtitle: x?.subtitle, category: x?.category, order: x?.order, sections: [], muestra: true, total: nil)
            c.muestra = true; c.total = max(c.total ?? 0, x?.sections ?? 0)
            r = c
        }
        let c = r.map(nombre)
        if let c { cache[id] = c }
        return c
    }

    /// Un enlace al PDF que vence en 10 minutos (se abre en el visor del iPhone, desde donde se guarda o imprime).
    @MainActor static func enlacePDF(_ id: String) async -> URL? {
        guard conCuenta, puede(id), let sb = Red.sb else { return nil }
        return try? await sb.storage.from("biblioteca").createSignedURL(path: "pdf/\(id).pdf", expiresIn: 600)
    }
}
