import SwiftUI
import PhotosUI
import WebKit
import Supabase
import CoreLocation
import ImageIO
import UserNotifications

/// Álbum (igual que la web, web/js/67-album.js, y Android, ui/album/Album.kt): recuerdos privados por fecha y viaje,
/// armar el álbum del año o de un viaje (formato, diseño, portada, textos y qué entra, foto por foto), vista previa tipo
/// revista, PDF a tamaño real y pedido impreso. Las páginas las arma el mismo motor de la web (assets/album/album.js).
/// Datos: respuestas del cuaderno "album" (alb#<id> y albcfg#<alcance>, JSON); fotos en el depósito privado "album"
/// (<cuenta>/alb-…jpg) o, sin cuenta, en el teléfono ("local:alb-…jpg").
/// Una foto del álbum; fx y fy (0–100) son el punto que queda a la vista al recortarla (el encuadre)
/// Su edición, igual que la web y Android: z, acercar (100–300 %); vo, volteada; fl, el filtro; br, ct, sa y ca, brillo,
/// contraste, saturación y calidez (−50 a 50). La foto original no cambia: el motor del álbum aplica la edición.
struct FotoAlb: Hashable {
    var r: String; var w: Int; var h: Int; var fx: Int? = nil; var fy: Int? = nil
    var z = 100; var vo = false; var fl = ""; var br = 0; var ct = 0; var sa = 0; var ca = 0
    var editada: Bool { z > 100 || vo || !fl.isEmpty || br != 0 || ct != 0 || sa != 0 || ca != 0 }
    /// Los campos de la edición que no están en su valor de siempre
    func edicion(_ o: inout [String: Any]) {
        if let fx { o["fx"] = fx }; if let fy { o["fy"] = fy }
        if z > 100 { o["z"] = z }; if vo { o["vo"] = true }; if !fl.isEmpty { o["fl"] = fl }
        for (k, v) in [("br", br), ("ct", ct), ("sa", sa), ("ca", ca)] where v != 0 { o[k] = v }
    }
    static func de(_ x: [String: Any], r: String) -> FotoAlb {
        func i(_ k: String) -> Int? { (x[k] as? NSNumber)?.intValue }
        return FotoAlb(r: r, w: i("w") ?? 0, h: i("h") ?? 0, fx: i("fx"), fy: i("fy"), z: min(300, max(100, i("z") ?? 100)), vo: (x["vo"] as? Bool) ?? false,
                       fl: (x["fl"] as? String) ?? "", br: min(50, max(-50, i("br") ?? 0)), ct: min(50, max(-50, i("ct") ?? 0)), sa: min(50, max(-50, i("sa") ?? 0)), ca: min(50, max(-50, i("ca") ?? 0)))
    }
    var sinEdicion: FotoAlb { FotoAlb(r: r, w: w, h: h) }
    /// Lo que entiende el motor del álbum
    func motor(_ src: String) -> [String: Any] { var o: [String: Any] = ["src": src, "w": w, "h": h]; edicion(&o); return o }
}
/// Una página armada a mano: su diseño (UNA, VERTICAL, COMPLETA, MARCO, DOS, TRES, CUATRO, SEIS), sus fotos y su tamaño (60–100 %).
struct PagAlb: Hashable {
    var ly = "UNA"; var f: [String] = []; var t = 100
    /// Fondo, estilo de las fotos, inclinadas, texto y adorno de la página (las mismas claves que la web y Android: fo, es, in, tx, ad).
    var fo = ""; var es = ""; var inc = false; var tx = ""; var ad = ""
    static let fondos: [(String, UInt32)] = [("", 0xF5EFE3), ("blanco", 0xFFFFFF), ("crema", 0xF6EEDC), ("kraft", 0xCDB38E), ("salvia", 0xDCE3D3),
                                             ("cielo", 0xDCE7EE), ("rosa", 0xF4E1DC), ("noche", 0x22201E), ("lacre", 0x7A2A1C)]
    static let estilos = ["", "borde", "polaroid", "redonda", "sombra", "esquinas", "cinta"]
    static let adornos = ["", "sello", "montana", "brujula", "ramita", "sol", "corazon"]
    static let disenos: [(String, Int)] = [("UNA", 1), ("VERTICAL", 1), ("COMPLETA", 1), ("MARCO", 1), ("DOS", 2), ("TRES", 3), ("CUATRO", 4), ("SEIS", 6)]
    static func cupo(_ ly: String) -> Int { disenos.first { $0.0 == ly }?.1 ?? 1 }
    static func paraN(_ n: Int) -> String { n <= 1 ? "UNA" : n == 2 ? "DOS" : n == 3 ? "TRES" : n == 4 ? "CUATRO" : "SEIS" }
    static func de(_ x: Any?) -> [PagAlb] {
        (x as? [[String: Any]] ?? []).map { o in
            PagAlb(ly: o["ly"] as? String ?? "UNA", f: o["f"] as? [String] ?? [], t: (o["t"] as? NSNumber)?.intValue ?? 100,
                   fo: o["fo"] as? String ?? "", es: o["es"] as? String ?? "", inc: ((o["in"] as? NSNumber)?.intValue ?? 0) != 0,
                   tx: o["tx"] as? String ?? "", ad: o["ad"] as? String ?? "")
        }
    }
    static func json(_ l: [PagAlb]) -> [[String: Any]] {
        l.map { p in
            var o: [String: Any] = ["ly": p.ly, "f": p.f]; if p.t < 100 { o["t"] = p.t }
            if !p.fo.isEmpty { o["fo"] = p.fo }; if !p.es.isEmpty { o["es"] = p.es }; if p.inc { o["in"] = 1 }
            if !p.tx.isEmpty { o["tx"] = p.tx }; if !p.ad.isEmpty { o["ad"] = p.ad }
            return o
        }
    }
}
struct Recuerdo: Identifiable, Hashable {
    var id: String; var f: String; var h = ""; var o = ""; var t = ""; var l = ""; var v = ""; var p = ""; var n = ""; var ly = ""; var m = ""; var dz = ""; var c: Int64 = 0
    var fotos: [FotoAlb] = []
    /// Páginas armadas a mano (igual que la web y Android): diseño, fotos (sus rutas, en orden) y tamaño. Vacío: el álbum las arma.
    var pg: [PagAlb] = []
    var personas: [String] { p.split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty } }
    func json() -> String {
        var o: [String: Any] = ["f": f, "c": c]
        for (k, x) in [("h", h), ("o", self.o), ("t", t), ("l", l), ("v", v), ("p", p), ("n", n), ("ly", ly), ("m", m), ("dz", dz)] where !x.isEmpty && !(k == "ly" && x == "AUTO") { o[k] = x.trimmingCharacters(in: .whitespacesAndNewlines) }
        o["fotos"] = fotos.map { f -> [String: Any] in var x: [String: Any] = ["r": f.r, "w": f.w, "h": f.h]; f.edicion(&x); return x }
        if !pg.isEmpty { o["pg"] = PagAlb.json(pg) }
        return (try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys])).flatMap { String(data: $0, encoding: .utf8) } ?? "{}"
    }
    static func de(_ id: String, _ valor: String) -> Recuerdo? {
        guard let d = valor.data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any], let f = o["f"] as? String, !f.isEmpty else { return nil }
        func s(_ k: String) -> String { o[k] as? String ?? "" }
        let fotos = (o["fotos"] as? [[String: Any]] ?? []).compactMap { x -> FotoAlb? in
            guard let r = x["r"] as? String else { return nil }
            return FotoAlb.de(x, r: r)
        }
        return Recuerdo(id: id, f: f, h: s("h"), o: s("o"), t: s("t"), l: s("l"), v: s("v"), p: s("p"), n: s("n"), ly: s("ly"), m: s("m"), dz: s("dz"), c: (o["c"] as? NSNumber)?.int64Value ?? 0, fotos: fotos, pg: PagAlb.de(o["pg"]))
    }
    static func nuevo(_ fecha: String) -> Recuerdo { Recuerdo(id: String(Int64(Date().timeIntervalSince1970 * 1000)), f: fecha) }
}

@MainActor
enum Album {
    static let wb = "album", minFotos = 5
    static let ocasiones = [("", "alb_oc_ninguna"), ("CUMPLE", "alb_oc_cumple"), ("COLEGIO", "alb_oc_colegio"), ("PRIMERA", "alb_oc_primera"), ("LOGRO", "alb_oc_logro"),
                            ("FAMILIA", "alb_oc_familia"), ("CELEBRACION", "alb_oc_celebracion"), ("VIAJE", "alb_oc_viaje"),
                            ("PROPOSITO", "alb_oc_proposito"), ("META", "alb_oc_meta"), ("CUMBRE", "alb_oc_cumbre"), ("IDEA", "alb_oc_idea"), ("LUGAR", "alb_oc_lugar"), ("OTRO", "alb_oc_otro")]
    static let layouts = [("AUTO", "alb_ly_auto"), ("COMPLETA", "alb_ly_completa"), ("UNA", "alb_ly_una"), ("LADO", "alb_ly_lado"), ("MARCO", "alb_ly_marco"), ("MOSAICO", "alb_ly_mosaico")]
    static let disenos = [("ANTIGUO", "alb_d_antiguo", "alb_d_antiguo_d", 0xEFE6D3), ("BLANCO", "alb_d_blanco", "alb_d_blanco_d", 0xFFFFFF),
                          ("PASTEL", "alb_d_pastel", "alb_d_pastel_d", 0xF4E4E1), ("EXPEDICION", "alb_d_expedicion", "alb_d_expedicion_d", 0xC9A97C),
                          ("NAVIDAD", "alb_d_navidad", "alb_d_navidad_d", 0x2F5A44), ("GRADO", "alb_d_grado", "alb_d_grado_d", 0x1C2541),
                          ("BEBE", "alb_d_bebe", "alb_d_bebe_d", 0xDDEBE7), ("SANTANDER", "alb_d_santander", "alb_d_santander_d", 0xD9A47F)]
    static let ediciones = [("ESENCIAL", "alb_ed_esencial", "alb_ed_esencial_d", ["MATE"]), ("CUMBRE", "alb_ed_cumbre", "alb_ed_cumbre_d", ["MATE", "BRILLANTE"]),
                            ("LEGADO", "alb_ed_legado", "alb_ed_legado_d", ["FOTOGRAFICO", "ALGODON"])]
    static let papeles = ["MATE": "alb_pa_mate", "BRILLANTE": "alb_pa_brillante", "FOTOGRAFICO": "alb_pa_foto", "ALGODON": "alb_pa_algodon"]

    static func todos(_ a: Almacen) -> [Recuerdo] {
        a.lista("respuesta").compactMap { d -> Recuerdo? in
            let k = d.t("clave"); guard k.hasPrefix("alb#") else { return nil }
            let v = d.t("valor"); return v.isEmpty ? nil : Recuerdo.de(String(k.dropFirst(4)), v)
        }.sorted { $0.f > $1.f }
    }
    /// Un álbum es de un año ("2026"), de un viaje ("v:Nombre") o de un tema ("t:<id>", con sus filtros: tema, persona, viaje y años)
    static func delAlcance(_ a: Almacen, _ alc: String) -> [Recuerdo] {
        if alc.hasPrefix("v:") { return todos(a).filter { $0.v == String(alc.dropFirst(2)) } }
        if alc.hasPrefix("t:") {
            let c = cfg(a, alc), oc = texto(c, "oc"), vi = texto(c, "vi"), ad = texto(c, "ad"), ah = texto(c, "ah"), per = texto(c, "per")
            return todos(a).filter { r in (oc.isEmpty || r.o == oc) && (vi.isEmpty || r.v == vi) && (ad.isEmpty || String(r.f.prefix(4)) >= ad) && (ah.isEmpty || String(r.f.prefix(4)) <= ah) && (per.isEmpty || r.personas.contains(per)) }
        }
        return todos(a).filter { $0.f.hasPrefix(alc) }
    }
    static func esAnio(_ alc: String) -> Bool { alc.count == 4 && alc.allSatisfy(\.isNumber) }
    static func nombre(_ a: Almacen, _ alc: String) -> String {
        if alc.hasPrefix("v:") { return String(alc.dropFirst(2)) }
        if alc.hasPrefix("t:") { let n = texto(cfg(a, alc), "nombre"); return n.isEmpty ? L("alb_mis") : n }
        return L("alb_armar_t", alc)
    }
    static func temas(_ a: Almacen) -> [String] {
        a.lista("respuesta").compactMap { d -> String? in let k = d.t("clave"); guard k.hasPrefix("albcfg#t:"), !d.t("valor").isEmpty else { return nil }; return String(k.dropFirst(7)) }
            .filter { !texto(cfg(a, $0), "nombre").isEmpty }.sorted()
    }
    static func rangoAnios(_ rs: [Recuerdo]) -> String { let x = rs.map { String($0.f.prefix(4)) }.sorted(); guard let p = x.first, let u = x.last else { return "" }; return p == u ? p : "\(p) – \(u)" }
    static func cfg(_ a: Almacen, _ alc: String) -> [String: Any] {
        guard let d = a.respuesta("albcfg#\(alc)").data(using: .utf8), let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any] else { return [:] }
        return o
    }
    static func texto(_ c: [String: Any], _ k: String) -> String { c[k] as? String ?? "" }
    /// Por fecha y, si la persona los acomodó a mano, en su orden; lo nuevo entra junto a lo de su misma fecha (igual que el motor)
    static func ordenar<T>(_ items: [T], _ orden: [String], id: (T) -> String, fecha: (T) -> String) -> [T] {
        let base = items.sorted { fecha($0) < fecha($1) }
        guard !orden.isEmpty else { return base }
        var pos: [String: Int] = [:]; for (i, x) in orden.enumerated() where pos[x] == nil { pos[x] = i }
        var dentro = base.filter { pos[id($0)] != nil }.sorted { pos[id($0)]! < pos[id($1)]! }
        for x in base where pos[id(x)] == nil {
            let i = (dentro.lastIndex { fecha($0) <= fecha(x) } ?? -1) + 1
            dentro.insert(x, at: i)
        }
        return dentro
    }
    static func lista(_ c: [String: Any], _ k: String) -> Set<String> { Set(c[k] as? [String] ?? []) }
    /// Una publicación como si fuera un recuerdo, para armar sus páginas (igual que la web y Android): sus páginas (pgp), la
    /// edición de sus fotos (edp) y las fotos agregadas solo en el álbum (pfa) viven en la configuración del álbum.
    static func recuerdoPost(_ a: Almacen, _ alc: String, _ p: Post) -> Recuerdo {
        let c = cfg(a, alc), id = "post:\(p.id)", edp = c["edp"] as? [String: [String: Any]] ?? [:]
        var base: [[String: Any]] = p.imagen.map { [["r": $0.absoluteString]] } ?? []
        base += ((c["pfa"] as? [String: [[String: Any]]])?[id] ?? [])
        let fotos = base.compactMap { x -> FotoAlb? in
            guard let r = x["r"] as? String else { return nil }
            return FotoAlb.de((edp[r] ?? [:]).merging(x) { _, b in b }, r: r)
        }
        var r = Recuerdo(id: id, f: Fecha.iso(p.fecha), t: p.meta_titulo ?? "", n: p.texto, fotos: fotos)
        r.pg = PagAlb.de((c["pgp"] as? [String: Any])?[id])
        return r
    }
    static func guardarPost(_ a: Almacen, _ alc: String, _ p: Post, _ r: Recuerdo) {
        var c = cfg(a, alc); let url = p.imagen?.absoluteString
        var pgp = c["pgp"] as? [String: Any] ?? [:]; pgp[r.id] = r.pg.isEmpty ? nil : PagAlb.json(r.pg); c["pgp"] = pgp
        var edp = c["edp"] as? [String: Any] ?? [:]
        for f in r.fotos { var e: [String: Any] = [:]; f.edicion(&e); edp[f.r] = e.isEmpty ? nil : e }
        c["edp"] = edp
        var pfa = c["pfa"] as? [String: Any] ?? [:]
        pfa[r.id] = r.fotos.filter { $0.r != url }.map { ["r": $0.r, "w": $0.w, "h": $0.h] as [String: Any] }
        c["pfa"] = pfa
        if let d = try? JSONSerialization.data(withJSONObject: c, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { a.responder(wb, "albcfg#\(alc)", s) }
    }
    static func poner(_ a: Almacen, _ alc: String, _ k: String, _ v: Any) {
        var c = cfg(a, alc); c[k] = v
        if let d = try? JSONSerialization.data(withJSONObject: c, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { a.responder(wb, "albcfg#\(alc)", s) }
    }
    static func alternar(_ a: Almacen, _ alc: String, _ k: String, _ valor: String) {
        var xs = Array(lista(cfg(a, alc), k)); if let i = xs.firstIndex(of: valor) { xs.remove(at: i) } else { xs.append(valor) }
        poner(a, alc, k, xs)
    }
    static func guardar(_ a: Almacen, _ r: Recuerdo, antes: Recuerdo?) {
        a.responder(wb, "alb#\(r.id)", r.json())
        antes?.fotos.filter { f in !r.fotos.contains { $0.r == f.r } }.forEach { quitar($0.r) }
    }
    static func borrar(_ a: Almacen, _ r: Recuerdo) { a.responder(wb, "alb#\(r.id)", ""); r.fotos.forEach { quitar($0.r) } }

    /* ---------- Fotos ---------- */
    static var biblioteca: URL { FileManager.default.urls(for: .libraryDirectory, in: .userDomainMask)[0] }
    private static func dir(_ n: String) -> URL {
        let base = n == "local" ? FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0] : FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0]
        let u = base.appendingPathComponent("album", isDirectory: true); try? FileManager.default.createDirectory(at: u, withIntermediateDirectories: true); return u
    }
    static func archivo(_ ruta: String) -> URL {
        ruta.hasPrefix("local:") ? dir("local").appendingPathComponent(String(ruta.dropFirst(6))) : dir("cache").appendingPathComponent((ruta as NSString).lastPathComponent)
    }
    /// El archivo de la foto en el teléfono (si es de la nube, se baja una vez y queda guardado)
    static func asegurar(_ ruta: String) async -> URL? {
        let u = archivo(ruta)
        if FileManager.default.fileExists(atPath: u.path) { return u }
        guard !ruta.hasPrefix("local:"), let sb = Red.sb, let d = try? await sb.storage.from("album").download(path: ruta) else { return nil }
        try? d.write(to: u); return u
    }
    /// Reduce la foto a 2400 px por el lado largo (21 cm a 290 ppp) y la guarda en JPG
    static func subir(_ img: UIImage, carpeta: String? = nil) async -> FotoAlb? {
        let k = min(1, 2400 / max(img.size.width * img.scale, img.size.height * img.scale))
        let tam = CGSize(width: (img.size.width * img.scale * k).rounded(), height: (img.size.height * img.scale * k).rounded())
        let f = UIGraphicsImageRendererFormat(); f.scale = 1
        let lista = UIGraphicsImageRenderer(size: tam, format: f).image { _ in img.draw(in: CGRect(origin: .zero, size: tam)) }
        guard let datos = lista.jpegData(compressionQuality: 0.86) else { return nil }
        let id = "alb-\(Int64(Date().timeIntervalSince1970 * 1000))"
        var ruta = "local:\(id).jpg"
        if let sb = Red.sb, let yo = Red.yo {
            let r = "\(carpeta ?? yo)/\(id).jpg"
            if (try? await sb.storage.from("album").upload(r, data: datos, options: FileOptions(contentType: "image/jpeg"))) != nil { ruta = r }
        }
        if carpeta != nil && ruta.hasPrefix("local:") { return nil }
        try? datos.write(to: archivo(ruta))
        return FotoAlb(r: ruta, w: Int(tam.width), h: Int(tam.height))
    }
    static func quitar(_ ruta: String) {
        try? FileManager.default.removeItem(at: archivo(ruta))
        if !ruta.hasPrefix("local:") { Task { _ = try? await Red.sb?.storage.from("album").remove(paths: [ruta]) } }
    }

    /* ---------- Los datos para el motor ---------- */
    static func datos(_ a: Almacen, _ alc: String, posts: [Post], nombre: String) async -> String {
        let c = cfg(a, alc), esViaje = alc.hasPrefix("v:")
        let ex = lista(c, "ex"), exf = lista(c, "exf"), de = texto(c, "de"), hasta = texto(c, "a"), per = texto(c, "per")
        func enRango(_ f: String) -> Bool { (de.isEmpty || f >= de) && (hasta.isEmpty || f <= hasta) }
        let rs = delAlcance(a, alc).filter { !ex.contains($0.id) && enRango($0.f) && (per.isEmpty || $0.personas.contains(per)) }
        var lista: [[String: Any]] = []
        for r in rs {
            var fotos: [[String: Any]] = []
            for f in r.fotos where !exf.contains(f.r) { if let u = await asegurar(f.r) { var x = f.motor(u.absoluteString); x["k"] = f.r; fotos.append(x) } }
            var o: [String: Any] = ["id": r.id, "fecha": r.f, "ocasion": r.o, "titulo": r.t, "nota": r.n, "lugar": r.l, "fotos": fotos]
            if !r.h.isEmpty { o["fin"] = r.h }; if !esViaje && !r.v.isEmpty { o["viaje"] = r.v }; if !r.ly.isEmpty { o["ly"] = r.ly }; if !r.m.isEmpty { o["media"] = r.m }; if !r.dz.isEmpty { o["diseno"] = r.dz }
            if !r.pg.isEmpty { o["pg"] = PagAlb.json(r.pg) }
            lista.append(o)
        }
        for r in await AlbumNube.shared.aportes(alc) where !ex.contains(r.id) && enRango(r.f) {
            var fotos: [[String: Any]] = []
            for f in r.fotos where !exf.contains(f.r) { if let u = await asegurar(f.r) { fotos.append(f.motor(u.absoluteString)) } }
            lista.append(["id": r.id, "fecha": r.f, "titulo": r.t, "nota": r.n, "lugar": r.l, "fotos": fotos])
        }
        if esAnio(alc) && (c["pub"] as? Bool) != false {
            let propios = c["txt"] as? [String: [String: String]] ?? [:]
            for p in posts where (p.anio ?? Fecha.cal.component(.year, from: p.fecha)) == Int(alc) {
                let f = Fecha.iso(p.fecha)
                let rp = recuerdoPost(a, alc, p)
                if ex.contains("post:\(p.id)") || !enRango(f) || (rp.fotos.isEmpty && p.texto.isEmpty) { continue }
                var fotos: [[String: Any]] = []
                for x in rp.fotos where !exf.contains(x.r) {
                    let src: String
                    if x.r == p.imagen?.absoluteString { src = x.r } else if let u = await asegurar(x.r) { src = u.absoluteString } else { continue }
                    var o = x.motor(src); o["k"] = x.r
                    if x.w == 0 { o["w"] = nil; o["h"] = nil }
                    fotos.append(o)
                }
                let pr = propios["post:\(p.id)"]
                var po: [String: Any] = ["id": "post:\(p.id)", "fecha": f, "titulo": pr?["t"] ?? p.meta_titulo ?? "", "nota": pr?["n"] ?? p.texto, "fotos": fotos]
                if !rp.pg.isEmpty { po["pg"] = PagAlb.json(rp.pg) }
                lista.append(po)
            }
        }
        var tapa: Any = NSNull()
        let rt = texto(c, "tapa")
        if !rt.isEmpty, let f = rs.flatMap(\.fotos).first(where: { $0.r == rt }), let u = await asegurar(rt) { tapa = f.motor(u.absoluteString) }
        // o una foto de una publicación propia
        else if !rt.isEmpty, let f = lista.flatMap({ $0["fotos"] as? [[String: Any]] ?? [] }).first(where: { $0["k"] as? String == rt }) { tapa = f }
        let nom = (per.isEmpty ? nombre : per).split(separator: " ").first.map(String.init) ?? ""
        var tx: [String: Any] = ["ocasiones": Dictionary(uniqueKeysWithValues: ocasiones.filter { !$0.0.isEmpty }.map { ($0.0, L($0.1)) })]
        for (k, l) in [("expedicion", "alb_tx_expedicion"), ("resumen", "alb_tx_resumen"), ("dias", "alb_tx_dias"), ("lugares", "alb_tx_lugares"), ("fotos", "alb_fotos_n"), ("recuerdos", "alb_tx_recuerdos"),
                       ("viaje", "alb_tx_viaje"), ("viajes", "alb_tx_viajes"), ("aMano", "alb_tx_mano"), ("lema", "alb_tx_lema"), ("metodo", "alb_tx_metodo"), ("pagina", "alb_tx_pagina"),
                       ("paginas", "alb_tx_paginas"), ("de", "alb_tx_de"), ("anterior", "alb_tx_anterior"), ("siguiente", "alb_tx_siguiente"), ("qr", "alb_tx_qr")] { tx[k] = L(l) }
        tx["anioLugares"] = !texto(c, "lug").isEmpty ? texto(c, "lug") : !esAnio(alc) ? Album.nombre(a, alc) : L("alb_tx_lugares_anio", alc)
        for (k, ck) in [("lema", "lema"), ("aMano", "mano"), ("expedicion", "exp"), ("resumen", "res")] where !texto(c, ck).isEmpty { tx[k] = texto(c, ck) }
        let logo = Bundle.main.url(forResource: "logo", withExtension: "svg", subdirectory: "album").flatMap { try? Data(contentsOf: $0) }.map { "data:image/svg+xml;base64," + $0.base64EncodedString() } ?? ""
        let d: [String: Any] = [
            "diseno": texto(c, "d").isEmpty ? (esViaje ? "EXPEDICION" : "ANTIGUO") : texto(c, "d"), "formato": texto(c, "fo").isEmpty ? "CUADRADO" : texto(c, "fo"), "logo": logo,
            "idioma": Locale.current.identifier.replacingOccurrences(of: "_", with: "-"), "soloViaje": esViaje, "portadaFoto": tapa,
            "titulo": texto(c, "ti").isEmpty ? (!esAnio(alc) ? Album.nombre(a, alc) : nom.isEmpty ? L("alb_titulo_mio", alc) : L("alb_titulo_def", nom)) : texto(c, "ti"),
            // Los mismos materiales de «Mi cuaderno»: su cuero (con el color de tapa de ese año), su papel y su letra
            "alc": alc, "tapas": a.respuesta("cuaderno#tapas"), "letra": a.respuesta("cuaderno#letra"),
            "subtitulo": texto(c, "su").isEmpty ? (!esAnio(alc) ? rangoAnios(rs) : alc) : texto(c, "su"),
            "frase": texto(c, "fr"), "carta": texto(c, "ca"), "firma": texto(c, "fi"), "tx": tx, "recuerdos": lista, "orden": c["ord"] as? [String] ?? [],
        ]
        return (try? JSONSerialization.data(withJSONObject: d)).flatMap { String(data: $0, encoding: .utf8) } ?? "{}"
    }
}

/* ======================================================================== El motor (assets/album/album.js) */
@MainActor
final class MotorAlbum: NSObject, WKNavigationDelegate {
    struct Resultado { let html: URL; let paginas: Int; let avisos: Int }
    private static var vivos: [MotorAlbum] = []
    private var web: WKWebView?
    private var carga: CheckedContinuation<Bool, Never>?
    /// Arma el documento con el motor compartido y lo deja en un archivo junto a las fotos (así WebKit puede leerlas)
    static func armar(_ datos: String, modo: String) async -> Resultado? {
        let m = MotorAlbum(); vivos.append(m); defer { vivos.removeAll { $0 === m } }
        guard let js = Bundle.main.url(forResource: "album", withExtension: "js", subdirectory: "album") else { return nil }
        let carpeta = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0].appendingPathComponent("album", isDirectory: true)
        try? FileManager.default.createDirectory(at: carpeta, withIntermediateDirectories: true)
        let motor = carpeta.appendingPathComponent("album.js"); try? FileManager.default.removeItem(at: motor); try? FileManager.default.copyItem(at: js, to: motor)
        MiCuaderno.materiales()
        let shell = carpeta.appendingPathComponent("motor.html")
        try? "<!doctype html><html><head><meta charset=\"utf-8\"><script src=\"album.js\"></script></head><body><script>var d=\(datos);</script></body></html>".write(to: shell, atomically: true, encoding: .utf8)
        let w = WKWebView(frame: CGRect(x: 0, y: 0, width: 400, height: 400)); w.navigationDelegate = m; m.web = w
        let ok = await withCheckedContinuation { (c: CheckedContinuation<Bool, Never>) in m.carga = c; w.loadFileURL(shell, allowingReadAccessTo: Album.biblioteca) }
        guard ok, let r = try? await w.callAsyncJavaScript("await AlbumSR.medir(d);return JSON.stringify({h:AlbumSR.documento(d,'\(modo)'),p:AlbumSR.paginas(d).length,a:AlbumSR.calidad(d).length})", arguments: [:], in: nil, contentWorld: .page) as? String,
              let o = try? JSONSerialization.jsonObject(with: Data(r.utf8)) as? [String: Any], let html = o["h"] as? String else { return nil }
        let doc = carpeta.appendingPathComponent("album-\(modo).html")
        try? html.write(to: doc, atomically: true, encoding: .utf8)
        return Resultado(html: doc, paginas: (o["p"] as? NSNumber)?.intValue ?? 0, avisos: (o["a"] as? NSNumber)?.intValue ?? 0)
    }
    /// El PDF a tamaño real (21 × 21 o 21 × 28 cm), una página del álbum por hoja
    static func pdf(_ doc: URL, nombre: String, vertical: Bool) async -> URL? {
        let m = MotorAlbum(); vivos.append(m); defer { vivos.removeAll { $0 === m } }
        let papel = CGRect(x: 0, y: 0, width: 595.28, height: vertical ? 793.7 : 595.28)
        let w = WKWebView(frame: papel); w.navigationDelegate = m; m.web = w
        let ok = await withCheckedContinuation { (c: CheckedContinuation<Bool, Never>) in m.carga = c; w.loadFileURL(doc, allowingReadAccessTo: Album.biblioteca) }
        guard ok else { return nil }
        try? await Task.sleep(nanoseconds: 900_000_000)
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

/// La vista previa tipo revista: el documento del motor a pantalla completa
struct VisorRevista: UIViewRepresentable {
    let doc: URL
    func makeUIView(context: Context) -> WKWebView {
        let w = WKWebView(); w.isOpaque = false; w.backgroundColor = UIColor(red: 42 / 255, green: 38 / 255, blue: 35 / 255, alpha: 1); w.scrollView.isScrollEnabled = false
        w.loadFileURL(doc, allowingReadAccessTo: Album.biblioteca); return w
    }
    func updateUIView(_ w: WKWebView, context: Context) {}
}

/// La cámara del sistema para tomar la foto de un recuerdo
struct CamaraAlbum: UIViewControllerRepresentable {
    let alTomar: (UIImage) -> Void
    @Environment(\.dismiss) private var cerrar
    func makeCoordinator() -> Coord { Coord(self) }
    func makeUIViewController(context: Context) -> UIImagePickerController {
        let c = UIImagePickerController(); c.sourceType = .camera; c.delegate = context.coordinator; return c
    }
    func updateUIViewController(_ c: UIImagePickerController, context: Context) {}
    final class Coord: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let p: CamaraAlbum
        init(_ p: CamaraAlbum) { self.p = p }
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let i = info[.originalImage] as? UIImage { p.alTomar(i) }
            p.cerrar()
        }
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { p.cerrar() }
    }
}

/// Una foto del álbum (se baja de la nube una vez y queda en el teléfono)
struct FotoAlbum: View {
    let ruta: String
    @State private var url: URL?
    var body: some View {
        ZStack {
            Tema.oroSuave
            if let url, let i = UIImage(contentsOfFile: url.path) { Image(uiImage: i).resizable().scaledToFill() }
        }
        .clipped()
        .task(id: ruta) { url = await Album.asegurar(ruta) }
    }
}

/* ======================================================================== Agregar o editar un recuerdo */
struct HojaRecuerdo: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let inicial: Recuerdo
    @State private var r: Recuerdo
    @State private var subidas: [String] = []
    @State private var elegidas: [PhotosPickerItem] = []
    @State private var camara = false
    @State private var cargando = false
    @State private var error: String?
    @State private var borrarSeguro = false
    @State private var encuadrar: Int?
    init(_ r: Recuerdo) { inicial = r; _r = State(initialValue: r) }

    private func fecha(_ s: String) -> Date { Fecha.de(s) ?? Date() }
    var body: some View {
        let nuevo = !Album.todos(a).contains { $0.id == inicial.id }
        NavigationStack {
            Form {
                Section { Text(L("alb_privado")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                Section(L("alb_que")) { TextField(L("alb_que_ph"), text: $r.t, axis: .vertical) }
                Section {
                    DatePicker(L("alb_fecha"), selection: Binding(get: { fecha(r.f) }, set: { r.f = Fecha.iso($0) }), displayedComponents: .date)
                    Toggle(L("alb_hasta"), isOn: Binding(get: { !r.h.isEmpty }, set: { r.h = $0 ? r.f : "" }))
                    if !r.h.isEmpty { DatePicker(L("alb_hasta_f"), selection: Binding(get: { fecha(r.h) }, set: { r.h = Fecha.iso($0) }), displayedComponents: .date) }
                    Picker(L("alb_ocasion"), selection: $r.o) { ForEach(Album.ocasiones, id: \.0) { k, n in Text(L(n)).tag(k) } }
                }
                Section {
                    TextField(L("alb_lugar"), text: $r.l, prompt: Text(L("alb_lugar_ph")))
                    TextField(L("alb_viaje"), text: $r.v, prompt: Text(L("alb_viaje_ph")))
                    let viajes = Array(Set(Album.todos(a).map(\.v).filter { !$0.isEmpty && $0 != r.v })).sorted()
                    if !viajes.isEmpty { ScrollView(.horizontal, showsIndicators: false) { HStack { ForEach(viajes, id: \.self) { v in Button { r.v = v } label: { Label(v, systemImage: "airplane") }.buttonStyle(.bordered).font(.caption) } } } }
                    TextField(L("alb_quien"), text: $r.p, prompt: Text(L("alb_quien_ph")))
                }
                Section(L("alb_nota")) { TextField(L("alb_nota_ph"), text: $r.n, axis: .vertical).lineLimit(3...8) }
                Section {
                    TextField("https://youtu.be/…", text: $r.m).keyboardType(.URL).textInputAutocapitalization(.never).autocorrectionDisabled()
                } header: { Text(L("alb_media")) } footer: { Text(L("alb_media_d")) }
                Section {
                    if !r.fotos.isEmpty {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(Array(r.fotos.enumerated()), id: \.element.r) { i, f in
                                    ZStack(alignment: .topTrailing) {
                                        FotoAlbum(ruta: f.r).frame(width: 88, height: 88).clipShape(RoundedRectangle(cornerRadius: 10))
                                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(i == 0 ? Tema.oro : .clear, lineWidth: 2))
                                            .onTapGesture { if i > 0 { let x = r.fotos.remove(at: i); r.fotos.insert(x, at: 0) } }
                                        Button { let x = r.fotos.remove(at: i); if subidas.contains(x.r) { Album.quitar(x.r) } } label: {
                                            Image(systemName: "xmark").font(.caption.bold()).foregroundStyle(.white).frame(width: 28, height: 28).background(.black.opacity(0.55), in: Circle())
                                        }.padding(4).accessibilityLabel(L("borrar"))
                                        Button { encuadrar = i } label: {
                                            Image(systemName: "viewfinder").font(.caption.bold()).foregroundStyle(.white).frame(width: 28, height: 28).background(.black.opacity(0.55), in: Circle())
                                        }.padding(4).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading).accessibilityLabel(L("alb_encuadre"))
                                        if max(f.w, f.h) < 1200 { Text(L("alb_baja")).font(.caption2).padding(.horizontal, 6).background(Tema.burdeos, in: RoundedRectangle(cornerRadius: 6)).foregroundStyle(Tema.sobreColor).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading).padding(4) }
                                    }
                                    .frame(width: 88, height: 88)
                                }
                            }
                        }
                    }
                    HStack {
                        PhotosPicker(selection: $elegidas, maxSelectionCount: 20, matching: .images) { Label(L("alb_galeria"), systemImage: "photo.on.rectangle") }
                        Spacer()
                        if UIImagePickerController.isSourceTypeAvailable(.camera) { Button { camara = true } label: { Label(L("alb_camara"), systemImage: "camera") } }
                        if cargando { ProgressView() }
                    }
                    .buttonStyle(.borderless)
                    Picker(L("alb_combinacion"), selection: Binding(get: { r.ly.isEmpty ? "AUTO" : r.ly }, set: { r.ly = $0 })) { ForEach(Album.layouts, id: \.0) { k, n in Text(L(n)).tag(k) } }
                    Picker(L("alb_dz"), selection: $r.dz) {
                        Text(L("alb_dz_igual")).tag("")
                        ForEach(Album.disenos, id: \.0) { k, n, _, _ in Text(L(n)).tag(k) }
                    }
                } header: { Text(L("alb_fotos")) } footer: { Text(L("alb_fotos_ayuda")) }
                if let error { Section { Text(error).foregroundStyle(Tema.burdeos).font(.footnote) } }
                if !nuevo { Section { Button(L("alb_borrar"), role: .destructive) { borrarSeguro = true } } }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationTitle(L(nuevo ? "alb_nuevo_t" : "alb_editar_t")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { subidas.filter { s in !inicial.fotos.contains { $0.r == s } }.forEach(Album.quitar); cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("alb_guardar")) {
                        if r.t.trimmingCharacters(in: .whitespaces).isEmpty && r.n.trimmingCharacters(in: .whitespaces).isEmpty && r.fotos.isEmpty { error = L("alb_falta"); return }
                        var x = r; if x.c == 0 { x.c = Int64(Date().timeIntervalSince1970 * 1000) }
                        if !x.h.isEmpty && x.h < x.f { (x.f, x.h) = (x.h, x.f) }
                        if x.h == x.f { x.h = "" }
                        x.m = x.m.trimmingCharacters(in: .whitespaces); if !x.m.isEmpty && !x.m.lowercased().hasPrefix("http") { x.m = "https://" + x.m }
                        Album.guardar(a, x, antes: nuevo ? nil : inicial); cerrar()
                    }.disabled(cargando)
                }
            }
            .onChange(of: elegidas) { _, items in
                guard !items.isEmpty else { return }
                cargando = true; error = nil
                Task {
                    for it in items {
                        if let d = try? await it.loadTransferable(type: Data.self), let i = UIImage(data: d), let f = await Album.subir(i) { r.fotos.append(f); subidas.append(f.r) } else { error = L("alb_foto_error") }
                    }
                    elegidas = []; cargando = false
                }
            }
            .sheet(isPresented: Binding(get: { encuadrar != nil }, set: { if !$0 { encuadrar = nil } })) {
                if let i = encuadrar, i < r.fotos.count {
                    HojaEncuadre(foto: r.fotos[i]) { x in if i < r.fotos.count { r.fotos[i] = x } }
                }
            }
            .fullScreenCover(isPresented: $camara) {
                CamaraAlbum { i in cargando = true; Task { if let f = await Album.subir(i) { r.fotos.append(f); subidas.append(f.r) } else { error = L("alb_foto_error") }; cargando = false } }.ignoresSafeArea()
            }
            .confirmationDialog(L("alb_borrar"), isPresented: $borrarSeguro, titleVisibility: .visible) {
                Button(L("borrar"), role: .destructive) { Album.borrar(a, inicial); cerrar() }
                Button(L("cancelar"), role: .cancel) {}
            }
        }
    }
}

/// El botón «Recuerdo» de cada día: abre un recuerdo nuevo con la fecha de ese día
struct BotonRecuerdoDia: View {
    @Environment(Almacen.self) private var a
    let fecha: String
    @State private var editar: Recuerdo?
    var body: some View {
        let _ = a.version
        let delDia = Album.todos(a).filter { $0.f == fecha }
        HStack(spacing: 8) {
            Button { editar = .nuevo(fecha) } label: { Label(L("alb_nuevo"), systemImage: "camera") }.buttonStyle(.borderless)
            Spacer()
            ForEach(delDia) { r in if let f = r.fotos.first { FotoAlbum(ruta: f.r).frame(width: 40, height: 40).clipShape(RoundedRectangle(cornerRadius: 8)).onTapGesture { editar = r } } }
        }
        .sheet(item: $editar) { HojaRecuerdo($0) }
    }
}

/// Lo que el álbum del año agrega: agregar recuerdo, armar el álbum, sus viajes y los recuerdos privados.
struct AccionesAlbumAnio: View {
    @Environment(Almacen.self) private var a
    let anio: Int
    let posts: [Post]
    @State private var editar: Recuerdo?
    var body: some View {
        let _ = a.version
        let rs = Album.delAlcance(a, String(anio))
        Hoja {
            if anio == Fecha.cal.component(.year, from: Date()) { AvisosAlbumTarjetas { editar = .nuevo(Fecha.iso()) } }
            Button { editar = .nuevo(anio == Fecha.cal.component(.year, from: Date()) ? Fecha.iso(Date()) : "\(anio)-01-01") } label: { Label(L("alb_nuevo"), systemImage: "plus") }
                .buttonStyle(.borderedProminent).tint(Tema.burdeos).foregroundStyle(Tema.sobreColor)
            BotonImportar(alc: String(anio)).buttonStyle(.bordered)
            NavigationLink { ArmarAlbumVista(alc: String(anio), posts: posts) } label: { Label(L("alb_armar", anio), systemImage: "book") }.buttonStyle(.bordered)
            NavigationLink { MisAlbumesVista(posts: posts) } label: { Label(L("alb_mis"), systemImage: "books.vertical") }.buttonStyle(.bordered)
            ForEach(Array(Set(rs.map(\.v).filter { !$0.isEmpty })).sorted(), id: \.self) { v in
                NavigationLink { ArmarAlbumVista(alc: "v:\(v)", posts: []) } label: { Label(v, systemImage: "airplane") }.buttonStyle(.bordered)
            }
            if !rs.isEmpty {
                Label(L("alb_privados"), systemImage: "lock").font(.caption).foregroundStyle(Tema.tintaSuave).padding(.top, 4)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(rs) { r in
                            Button { editar = r } label: {
                                VStack(alignment: .leading, spacing: 4) {
                                    Group { if let f = r.fotos.first { FotoAlbum(ruta: f.r) } else { Tema.oroSuave } }.frame(width: 120, height: 150).clipShape(RoundedRectangle(cornerRadius: 12))
                                    Text(r.t.isEmpty ? L(Album.ocasiones.first { $0.0 == r.o }?.1 ?? "alb_oc_otro") : r.t).font(.subheadline.weight(.medium)).lineLimit(2)
                                    Text(Fecha.de(r.f)?.formatted(date: .abbreviated, time: .omitted) ?? r.f).font(.caption).foregroundStyle(Tema.tintaSuave)
                                }.frame(width: 120, alignment: .leading)
                            }.buttonStyle(.plain)
                        }
                    }
                }
            }
        }
        .sheet(item: $editar) { HojaRecuerdo($0) }
    }
}

/* ======================================================================== Armar el álbum */
struct ArmarAlbumVista: View {
    @Environment(Almacen.self) private var a
    let alc: String
    let posts: [Post]
    @State private var resumen: MotorAlbum.Resultado?
    @State private var nFotos = 0
    @State private var visor: URL?
    /// El Álbum de un año se hojea dentro de «Mi cuaderno», con todas sus funciones; el de un viaje o un tema, en su visor
    @State private var enCuaderno = false
    @State private var editorPaginas = false
    @State private var pdf: URL?
    @State private var pedir = false
    @State private var editar: Recuerdo?
    /// El editor de fotos directo desde Contenido (recuerdo y número de foto), igual que la web y Android.
    @State private var editarFoto: FotoAEditar?
    @State private var preparando = false
    @State private var aviso: String?
    @State private var cambiarTema = false
    @State private var textosPost: Post?
    @State private var nube = AlbumNube.shared

    private var esViaje: Bool { alc.hasPrefix("v:") }
    private var nombre: String { Perfil(a).nombre }
    private func armar(_ modo: String) async -> MotorAlbum.Resultado? { await MotorAlbum.armar(await Album.datos(a, alc, posts: posts, nombre: nombre), modo: modo) }

    var body: some View {
        let _ = a.version
        let c = Album.cfg(a, alc), rs = Album.delAlcance(a, alc)
        let formato = Album.texto(c, "fo").isEmpty ? "CUADRADO" : Album.texto(c, "fo")
        let diseno = Album.texto(c, "d").isEmpty ? (esViaje ? "EXPEDICION" : "ANTIGUO") : Album.texto(c, "d")
        let anio = Album.esAnio(alc) ? alc : String(rs.last?.f.prefix(4) ?? "")
        List {
            Section {
                HStack {
                    cifra(resumen.map { String($0.paginas) } ?? "…", L("alb_paginas")); cifra(String(nFotos), L("alb_fotos_n")); cifra(formato == "VERTICAL" ? "21 × 28" : "21 × 21", "cm")
                }
                if nFotos < Album.minFotos { Label(L("alb_min_fotos", Album.minFotos, nFotos), systemImage: "info.circle").font(.footnote).foregroundStyle(Tema.burdeos) }
                if let r = resumen { if r.avisos > 0 { Label(L("alb_calidad_mal", r.avisos), systemImage: "exclamationmark.circle").font(.footnote).foregroundStyle(Tema.burdeos); Text(L("alb_calidad_ayuda")).font(.caption) } else { Label(L("alb_calidad_ok"), systemImage: "checkmark").font(.footnote) } }
                Button { editorPaginas = true } label: { Label(L("alb_ed_btn"), systemImage: "square.and.pencil").frame(maxWidth: .infinity) }
                    .buttonStyle(.borderedProminent).tint(Tema.burdeos).foregroundStyle(Tema.sobreColor)
                Button { if Album.esAnio(alc) { enCuaderno = true } else { Task { preparando = true; visor = await armar("revista")?.html; preparando = false } } } label: { Label(L(preparando ? "alb_preparando" : "alb_vista"), systemImage: "book").frame(maxWidth: .infinity) }
                    .buttonStyle(.bordered).tint(Tema.burdeos).disabled(preparando)
            } header: { Text(L("alb_tu_album")) }
            Section {
                Text(L("alb_tu_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                Button { Task { preparando = true; if let d = await armar("imprimir") { pdf = await MotorAlbum.pdf(d.html, nombre: Album.nombre(a, alc), vertical: formato == "VERTICAL") }; preparando = false } } label: { Label(L("alb_pdf"), systemImage: "arrow.down.circle") }
            } header: { Text(L("alb_tu_t")) }
            Section {
                Text(L("alb_pide_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                Button { if nFotos < Album.minFotos { aviso = L("alb_min_fotos", Album.minFotos, nFotos) } else if Red.yo == nil || Red.sb == nil { aviso = L("alb_pedido_cuenta") } else { pedir = true } } label: { Label(L("alb_pedir"), systemImage: "printer") }
            } header: { Text(L("alb_pide_t")) }
            Section(L("alb_formato")) {
                Picker(L("alb_formato"), selection: Binding(get: { formato }, set: { Album.poner(a, alc, "fo", $0) })) {
                    Text(L("alb_fo_cuadrado")).tag("CUADRADO"); Text(L("alb_fo_vertical")).tag("VERTICAL")
                }.pickerStyle(.segmented)
                Text(L(formato == "VERTICAL" ? "alb_fo_vertical_d" : "alb_fo_cuadrado_d")).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
            Section(L("alb_diseno")) {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                    ForEach(Album.disenos, id: \.0) { k, n, d, color in
                        Button { Album.poner(a, alc, "d", k) } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                RoundedRectangle(cornerRadius: 4).fill(Color(red: Double((color >> 16) & 0xFF) / 255, green: Double((color >> 8) & 0xFF) / 255, blue: Double(color & 0xFF) / 255))
                                    .frame(height: 60).overlay(Image(systemName: "mountain.2").foregroundStyle(Color(red: 0.48, green: 0.54, blue: 0.48)))
                                Text(L(n)).font(.subheadline.weight(.semibold)); Text(L(d)).font(.caption2).foregroundStyle(Tema.tintaSuave).lineLimit(2)
                            }
                            .padding(8).background(RoundedRectangle(cornerRadius: 12).stroke(diseno == k ? Tema.burdeos : Tema.linea, lineWidth: diseno == k ? 2 : 1))
                        }.buttonStyle(.plain).accessibilityAddTraits(diseno == k ? .isSelected : [])
                    }
                }
            }
            Section(L("alb_portada")) {
                CampoCfg(alc: alc, k: "ti", etiqueta: L("alb_titulo"), ejemplo: !Album.esAnio(alc) ? Album.nombre(a, alc) : L("alb_titulo_def", "Tomás"))
                CampoCfg(alc: alc, k: "su", etiqueta: L("alb_subtitulo"), ejemplo: Album.esAnio(alc) ? alc : Album.rangoAnios(rs))
                CampoCfg(alc: alc, k: "fr", etiqueta: L(esViaje ? "alb_frase_viaje" : "alb_frase_anio"), ejemplo: "")
                CampoCfg(alc: alc, k: "ca", etiqueta: L("alb_carta"), ejemplo: L("alb_carta_ph"), largo: true)
                CampoCfg(alc: alc, k: "fi", etiqueta: L("alb_firma"), ejemplo: L("alb_firma_ph"))
                DisclosureGroup(L("alb_mas_textos")) {
                    CampoCfg(alc: alc, k: "lema", etiqueta: L("alb_lema"), ejemplo: L("alb_tx_lema"))
                    CampoCfg(alc: alc, k: "mano", etiqueta: L("alb_mano"), ejemplo: L("alb_tx_mano"))
                    CampoCfg(alc: alc, k: "exp", etiqueta: L("alb_enc_viaje"), ejemplo: L("alb_tx_expedicion"))
                    CampoCfg(alc: alc, k: "res", etiqueta: L("alb_enc_resumen"), ejemplo: L("alb_tx_resumen"))
                    CampoCfg(alc: alc, k: "lug", etiqueta: L("alb_tit_resumen"), ejemplo: Album.esAnio(alc) ? L("alb_tx_lugares_anio", alc) : Album.nombre(a, alc))
                    Text(L("alb_mas_textos_d")).font(.caption).foregroundStyle(Tema.tintaSuave)
                }.tint(Tema.burdeos)
                let fotos = Array(rs.flatMap(\.fotos).prefix(24))
                if !fotos.isEmpty {
                    Text(L("alb_foto_portada")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            Button { Album.poner(a, alc, "tapa", "") } label: { VStack { Image(systemName: "mountain.2"); Text(L("alb_montana")).font(.caption2) }.frame(width: 64, height: 64) }
                                .buttonStyle(.plain).overlay(RoundedRectangle(cornerRadius: 10).stroke(Album.texto(c, "tapa").isEmpty ? Tema.burdeos : Tema.linea, lineWidth: 2))
                            ForEach(fotos, id: \.r) { f in
                                Button { Album.poner(a, alc, "tapa", f.r) } label: { FotoAlbum(ruta: f.r).frame(width: 64, height: 64).clipShape(RoundedRectangle(cornerRadius: 10)) }
                                    .buttonStyle(.plain).overlay(RoundedRectangle(cornerRadius: 10).stroke(Album.texto(c, "tapa") == f.r ? Tema.burdeos : .clear, lineWidth: 2))
                            }
                        }
                    }
                }
            }
            Section(L("alb_entra")) {
                if Album.esAnio(alc) { Toggle(L("alb_incluir_pub", alc), isOn: Binding(get: { (c["pub"] as? Bool) != false }, set: { Album.poner(a, alc, "pub", $0) })) }
                let pers = Array(Set(Album.todos(a).flatMap(\.personas))).sorted()
                if !pers.isEmpty {
                    Picker(L("alb_solo_de"), selection: Binding(get: { Album.texto(c, "per") }, set: { Album.poner(a, alc, "per", $0) })) {
                        Text(L("alb_todos")).tag(""); ForEach(pers, id: \.self) { Text($0).tag($0) }
                    }
                }
                Toggle(L("alb_fechas"), isOn: Binding(get: { !Album.texto(c, "de").isEmpty || !Album.texto(c, "a").isEmpty }, set: { si in
                    Album.poner(a, alc, "de", si ? (rs.last?.f ?? "\(anio)-01-01") : ""); Album.poner(a, alc, "a", si ? (rs.first?.f ?? "\(anio)-12-31") : "")
                }))
                if !Album.texto(c, "de").isEmpty || !Album.texto(c, "a").isEmpty {
                    DatePicker(L("alb_desde"), selection: Binding(get: { Fecha.de(Album.texto(c, "de")) ?? Date() }, set: { Album.poner(a, alc, "de", Fecha.iso($0)) }), displayedComponents: .date)
                    DatePicker(L("alb_hasta_f"), selection: Binding(get: { Fecha.de(Album.texto(c, "a")) ?? Date() }, set: { Album.poner(a, alc, "a", Fecha.iso($0)) }), displayedComponents: .date)
                }
                Text(L("alb_cuenta", rs.count, rs.reduce(0) { $0 + $1.fotos.count })).font(.caption).foregroundStyle(Tema.tintaSuave)
                Button { var r = Recuerdo.nuevo(rs.first?.f ?? "\(anio)-01-01"); if esViaje { r.v = String(alc.dropFirst(2)) }; editar = r } label: { Label(L("alb_nuevo"), systemImage: "plus") }
                BotonImportar(alc: alc)
            }
            contenido(c, rs)
            SeccionCompartido(alc: alc)
            SeccionPedidos()
        }
        .scrollContentBackground(.hidden).fondoPapel()
        .navigationTitle(Album.nombre(a, alc))
        .toolbar { if alc.hasPrefix("t:") { Button { cambiarTema = true } label: { Image(systemName: "pencil") }.accessibilityLabel(L("alb_tema_editar")) } }
        .sheet(isPresented: $cambiarTema) { HojaTema(alc: alc) }
        .sheet(item: $textosPost) { p in TextosPost(alc: alc, post: p) }
        .task { await nube.cargar(alc); await nube.cargarPrecios(); await nube.cargarPedidos() }
        .task(id: "\(a.version)-\(nube.version)") {
            try? await Task.sleep(nanoseconds: 400_000_000)
            let d = await Album.datos(a, alc, posts: posts, nombre: nombre)
            if let o = try? JSONSerialization.jsonObject(with: Data(d.utf8)) as? [String: Any], let xs = o["recuerdos"] as? [[String: Any]] { nFotos = xs.reduce(0) { $0 + (($1["fotos"] as? [Any])?.count ?? 0) } }
            resumen = await MotorAlbum.armar(d, modo: "revista")
        }
        .fullScreenCover(isPresented: $enCuaderno) { NavigationStack { MiCuadernoVista(albumDe: alc) } }
        .fullScreenCover(item: $visor) { u in
            ZStack(alignment: .topTrailing) {
                VisorRevista(doc: u).ignoresSafeArea()
                Button { visor = nil } label: { Image(systemName: "xmark").font(.title3).foregroundStyle(Color(red: 0.94, green: 0.9, blue: 0.83)).frame(width: 48, height: 48).background(.black.opacity(0.4), in: Circle()) }
                    .padding(12).accessibilityLabel(L("alb_cerrar"))
            }
            .background(Color(red: 42 / 255, green: 38 / 255, blue: 35 / 255))
        }
        .fullScreenCover(isPresented: $editorPaginas) {
            EditorPaginasVista(alc: alc, posts: posts, nombre: nombre) { Task { try? await Task.sleep(nanoseconds: 500_000_000); if Album.esAnio(alc) { enCuaderno = true; return }; preparando = true; visor = await armar("revista")?.html; preparando = false } }
        }
        .sheet(item: $pdf) { HojaCompartir(url: $0) }
        .sheet(isPresented: $pedir) { HojaPedido(alc: alc, paginas: resumen?.paginas ?? 2, formato: formato) }
        .sheet(item: $editar) { HojaRecuerdo($0) }
        .sheet(item: $editarFoto) { x in
            if x.k < x.r.fotos.count {
                HojaEncuadre(foto: x.r.fotos[x.k]) { nueva in var r = x.r; r.fotos[x.k] = nueva; Album.guardar(a, r, antes: x.r) }
            }
        }
        .alert(aviso ?? "", isPresented: Binding(get: { aviso != nil }, set: { if !$0 { aviso = nil } })) { Button("OK") { aviso = nil } }
    }

    private func cifra(_ v: String, _ e: String) -> some View {
        VStack(alignment: .leading) { Text(v).font(Tema.serif(.title3)).foregroundStyle(Tema.burdeos).monospacedDigit(); Text(e).font(.caption).foregroundStyle(Tema.tintaSuave) }.frame(maxWidth: .infinity, alignment: .leading)
    }

    /// El contenido: cada recuerdo (y publicación) con su casilla; tocar una foto la saca o la vuelve a meter
    @ViewBuilder private func contenido(_ c: [String: Any], _ rs: [Recuerdo]) -> some View {
        let ex = Album.lista(c, "ex"), exf = Album.lista(c, "exf")
        let pubs = !Album.esAnio(alc) || (c["pub"] as? Bool) == false ? [] : posts.filter { ($0.anio ?? Fecha.cal.component(.year, from: $0.fecha)) == Int(alc) }
        if !rs.isEmpty || !pubs.isEmpty || !nube.aportesYa(alc).isEmpty {
            // Recuerdos y publicaciones juntos, en el orden de las páginas
            let orden = c["ord"] as? [String] ?? []
            let aps = nube.aportesYa(alc)
            let entradas = (rs + aps).map { ($0.id, $0.f) } + pubs.map { ("post:\($0.id)", Fecha.iso($0.fecha)) }
            let ids = Album.ordenar(entradas, orden, id: { $0.0 }, fecha: { $0.1 }).map(\.0)
            Section {
                if !orden.isEmpty { Button { Album.poner(a, alc, "ord", [String]()) } label: { Label(L("alb_orden_fecha"), systemImage: "calendar") } }
                ForEach(Array(ids.enumerated()), id: \.element) { i, id in
                    let subir: (() -> Void)? = i > 0 ? { mover(ids, i, -1) } : nil
                    let bajar: (() -> Void)? = i < ids.count - 1 ? { mover(ids, i, 1) } : nil
                    if let r = aps.first(where: { $0.id == id }) {
                        item(fuera: ex.contains(r.id), titulo: r.t.isEmpty ? L("alb_aporte") : r.t,
                             sub: [Fecha.de(r.f)?.formatted(date: .abbreviated, time: .omitted) ?? r.f, r.p.isEmpty ? L("alb_tu_aporte") : L("alb_aporte_de", r.p)].joined(separator: " · "),
                             alternar: { Album.alternar(a, alc, "ex", r.id) }, editar: nil, subir: subir, bajar: bajar) {
                            ForEach(r.fotos, id: \.r) { f in mini(fuera: exf.contains(f.r), { Album.alternar(a, alc, "exf", f.r) }) { FotoAlbum(ruta: f.r) } }
                        }
                    } else if let r = rs.first(where: { $0.id == id }) {
                        item(fuera: ex.contains(r.id), titulo: r.t.isEmpty ? L(Album.ocasiones.first { $0.0 == r.o }?.1 ?? "alb_oc_otro") : r.t,
                             sub: [Fecha.de(r.f)?.formatted(date: .abbreviated, time: .omitted) ?? r.f, r.l, r.v].filter { !$0.isEmpty }.joined(separator: " · "),
                             alternar: { Album.alternar(a, alc, "ex", r.id) }, editar: { editar = r }, subir: subir, bajar: bajar) {
                            ForEach(Array(r.fotos.enumerated()), id: \.element.r) { k, f in
                                VStack(spacing: 2) {
                                    mini(fuera: exf.contains(f.r), { Album.alternar(a, alc, "exf", f.r) }) { FotoAlbum(ruta: f.r) }
                                    if !exf.contains(f.r) {
                                        Button { editarFoto = FotoAEditar(r: r, k: k) } label: { Label(L("ef_editar"), systemImage: "pencil").font(.caption2.weight(.semibold)) }
                                            .buttonStyle(.borderless).tint(Tema.burdeos)
                                    }
                                }
                            }
                        }
                    } else if let p = pubs.first(where: { "post:\($0.id)" == id }) {
                        let propio = (c["txt"] as? [String: [String: String]])?["post:\(p.id)"]?["t"] ?? (p.meta_titulo ?? "")
                        item(fuera: ex.contains("post:\(p.id)"), titulo: propio.isEmpty ? (p.texto.isEmpty ? L("alb_publicacion") : String(p.texto.prefix(60))) : propio,
                             sub: L("alb_publicacion"), alternar: { Album.alternar(a, alc, "ex", "post:\(p.id)") }, editar: { textosPost = p }, subir: subir, bajar: bajar) {
                            if let u = p.imagen { mini(fuera: exf.contains(u.absoluteString), { Album.alternar(a, alc, "exf", u.absoluteString) }) { AsyncImage(url: u) { $0.resizable().scaledToFill() } placeholder: { Tema.oroSuave } } }
                        }
                    }
                }
            } header: { Text(L("alb_contenido")) } footer: { Text(L("alb_contenido_d") + " " + L("alb_orden_d")) }
        }
    }
    private func mover(_ ids: [String], _ i: Int, _ d: Int) { var l = ids; l.swapAt(i, i + d); Album.poner(a, alc, "ord", l) }
    private func item<F: View>(fuera: Bool, titulo: String, sub: String, alternar: @escaping () -> Void, editar: (() -> Void)?,
                               subir: (() -> Void)? = nil, bajar: (() -> Void)? = nil, @ViewBuilder fotos: () -> F) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                // Flechas para cambiar el orden de las páginas
                VStack(spacing: 2) {
                    Button { subir?() } label: { Image(systemName: "chevron.up").frame(width: 30, height: 22) }.disabled(subir == nil).accessibilityLabel(L("alb_subir"))
                    Button { bajar?() } label: { Image(systemName: "chevron.down").frame(width: 30, height: 22) }.disabled(bajar == nil).accessibilityLabel(L("alb_bajar"))
                }.buttonStyle(.borderless).font(.caption.bold())
                Button(action: alternar) { Image(systemName: fuera ? "square" : "checkmark.square.fill").font(.title3).foregroundStyle(fuera ? Tema.tintaSuave : Tema.burdeos) }.buttonStyle(.plain)
                VStack(alignment: .leading) { Text(titulo).strikethrough(fuera).foregroundStyle(fuera ? Tema.tintaSuave : Tema.tinta); Text(sub).font(.caption).foregroundStyle(Tema.tintaSuave) }
                Spacer()
                if let editar { Button(action: editar) { Image(systemName: "pencil") }.buttonStyle(.borderless).accessibilityLabel(L("alb_editar")) }
            }
            if !fuera { ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 6) { fotos() } }.padding(.leading, 34) }
        }
    }
    private func mini<C: View>(fuera: Bool, _ alternar: @escaping () -> Void, @ViewBuilder _ c: () -> C) -> some View {
        Button(action: alternar) {
            ZStack { c().frame(width: 56, height: 56).clipShape(RoundedRectangle(cornerRadius: 8)).opacity(fuera ? 0.3 : 1); if fuera { Image(systemName: "eye.slash").foregroundStyle(Tema.tinta) } }
        }.buttonStyle(.plain)
    }
}

/// Un campo de la portada que se guarda solo, un momento después de dejar de escribir
private struct CampoCfg: View {
    @Environment(Almacen.self) private var a
    let alc: String, k: String, etiqueta: String, ejemplo: String
    var largo = false
    @State private var texto = ""
    @State private var listo = false
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(etiqueta).font(.caption).foregroundStyle(Tema.tintaSuave)
            TextField(ejemplo, text: $texto, axis: .vertical).lineLimit(largo ? 3...8 : 1...2)
        }
        .onAppear { if !listo { texto = Album.texto(Album.cfg(a, alc), k); listo = true } }
        .task(id: texto) { guard listo else { return }; try? await Task.sleep(nanoseconds: 700_000_000); if texto != Album.texto(Album.cfg(a, alc), k) { Album.poner(a, alc, k, texto.trimmingCharacters(in: .whitespacesAndNewlines)) } }
    }
}

/* ======================================================================== Pedir impreso */
private struct HojaPedido: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let alc: String, paginas: Int, formato: String
    @State private var edicion = "CUMBRE"
    @State private var papel = "MATE"
    @State private var copias = 1
    @State private var nombre = ""
    @State private var tel = ""
    @State private var ciudad = ""
    @State private var notas = ""
    @State private var acepto = false
    @State private var error: String?
    @State private var enviando = false
    @State private var nube = AlbumNube.shared
    var body: some View {
        NavigationStack {
            Form {
                Section { Text("\(paginas) \(L("alb_paginas")) · \(formato == "VERTICAL" ? "21 × 28" : "21 × 21") cm. " + L("alb_pedir_d")).font(.footnote) }
                Section {
                    ForEach(Album.ediciones, id: \.0) { k, n, d, pps in
                        Button { edicion = k; if !pps.contains(papel) { papel = pps[0] } } label: {
                            HStack(alignment: .top) {
                                Image(systemName: edicion == k ? "largecircle.fill.circle" : "circle").foregroundStyle(Tema.burdeos)
                                VStack(alignment: .leading) { Text(L(n)).font(.headline); Text(L(d)).font(.caption).foregroundStyle(Tema.tintaSuave) }
                            }
                        }.buttonStyle(.plain)
                    }
                    Picker(L("alb_papel"), selection: $papel) { ForEach(Album.ediciones.first { $0.0 == edicion }?.3 ?? ["MATE"], id: \.self) { Text(L(Album.papeles[$0] ?? "alb_pa_mate")).tag($0) } }
                    Stepper("\(L("alb_copias")): \(copias)", value: $copias, in: 1...20)
                } footer: { Text(L("alb_descuento")) }
                // El precio estimado (o «por confirmar» mientras no haya cotización)
                Section {
                    let pr = nube.precio(edicion, formato, max(2, paginas), copias)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(pr.map { pesos($0.0) } ?? L("alb_precio_confirmar")).font(.title3.bold()).monospacedDigit()
                        Text(pr == nil ? L("alb_precio_confirmar_d") : L("alb_precio_estimado", copias) + ((pr?.1 ?? 0) > 0 ? " " + L("alb_precio_envio", pesos(pr!.1)) : "")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                }
                Section {
                    TextField(L("alb_nombre"), text: $nombre).textContentType(.name)
                    TextField(L("alb_whatsapp"), text: $tel).keyboardType(.phonePad).textContentType(.telephoneNumber)
                    TextField(L("alb_ciudad"), text: $ciudad).textContentType(.addressCity)
                    TextField(L("alb_notas"), text: $notas, axis: .vertical)
                    Toggle(L("alb_acepto"), isOn: $acepto)
                }
                if let error { Section { Text(error).foregroundStyle(Tema.burdeos).font(.footnote) } }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationTitle(L("alb_pedir_t")).navigationBarTitleDisplayMode(.inline)
            .onAppear { if nombre.isEmpty { nombre = Perfil(a).nombre } }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("alb_enviar")) { Task { await enviar() } }.disabled(!acepto || enviando || nombre.trimmingCharacters(in: .whitespaces).isEmpty || ciudad.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
    private func enviar() async {
        guard tel.filter(\.isNumber).count >= 7 else { error = L("alb_tel_error"); return }
        guard let sb = Red.sb, let yo = Red.yo else { error = L("alb_pedido_cuenta"); return }
        enviando = true; defer { enviando = false }
        let c = Album.cfg(a, alc), esViaje = alc.hasPrefix("v:")
        struct Fila: Encodable { let user_id, titulo, alcance, diseno, formato, edicion, papel: String; let paginas, copias: Int; let nombre, telefono, ciudad: String; let notas: String? }
        let ti = Album.texto(c, "ti"), d = Album.texto(c, "d")
        let fila = Fila(user_id: yo, titulo: String((ti.isEmpty ? (esViaje ? String(alc.dropFirst(2)) : "Álbum \(alc)") : ti).prefix(140)), alcance: String(alc.prefix(140)),
                        diseno: d.isEmpty ? (esViaje ? "EXPEDICION" : "ANTIGUO") : d, formato: formato, edicion: edicion, papel: papel, paginas: max(2, paginas), copias: copias,
                        nombre: nombre.trimmingCharacters(in: .whitespaces), telefono: tel.trimmingCharacters(in: .whitespaces), ciudad: ciudad.trimmingCharacters(in: .whitespaces),
                        notas: notas.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : notas)
        do { try await sb.from("pedidos_album").insert(fila).execute(); await nube.cargarPedidos(); cerrar() } catch { self.error = L("alb_pedido_error") }
    }
}

/// El título y el texto con que entra una publicación en este álbum (la publicación no cambia)
private struct TextosPost: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let alc: String, post: Post
    @State private var t = ""
    @State private var n = ""
    var body: some View {
        NavigationStack {
            Form {
                Section { Text(L("alb_txt_post_d")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                Section(L("alb_titulo")) { TextField("", text: $t, axis: .vertical) }
                Section(L("alb_texto")) { TextField("", text: $n, axis: .vertical).lineLimit(3...8) }
                Section { Button(L("alb_original")) { var x = Album.cfg(a, alc)["txt"] as? [String: [String: String]] ?? [:]; x["post:\(post.id)"] = nil; Album.poner(a, alc, "txt", x); cerrar() } }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationTitle(L("alb_txt_post_t")).navigationBarTitleDisplayMode(.inline)
            .onAppear {
                let pr = (Album.cfg(a, alc)["txt"] as? [String: [String: String]])?["post:\(post.id)"]
                t = pr?["t"] ?? post.meta_titulo ?? ""; n = pr?["n"] ?? post.texto
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) { Button(L("alb_guardar")) {
                    var x = Album.cfg(a, alc)["txt"] as? [String: [String: String]] ?? [:]
                    x["post:\(post.id)"] = ["t": t.trimmingCharacters(in: .whitespacesAndNewlines), "n": n.trimmingCharacters(in: .whitespacesAndNewlines)]
                    Album.poner(a, alc, "txt", x); cerrar()
                } }
            }
        }
    }
}

/* ======================================================================== Mis álbumes */
struct MisAlbumesVista: View {
    @Environment(Almacen.self) private var a
    let posts: [Post]
    @State private var crear = false
    @State private var nuevo: Recuerdo?
    @State private var nube = AlbumNube.shared
    @State private var enlace = ""
    @State private var unirse = false
    @State private var errorEnlace = false
    var body: some View {
        let _ = a.version
        let todos = Album.todos(a)
        List {
            if !AvisosAlbum.calcular(a).isEmpty { Section { AvisosAlbumTarjetas { nuevo = .nuevo(Fecha.iso()) } }.listRowBackground(Color.clear).listRowInsets(EdgeInsets()) }
            if Red.yo != nil {
                Section(L("alb_compartidos_conmigo")) {
                    let ms = nube.mios ?? []
                    if ms.isEmpty { Text(L("alb_compartidos_vacio")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                    ForEach(ms) { x in NavigationLink { AportesVista(alb: x) } label: { fila("person.2", x.nombre, L("alb_album_de", x.dueno)) } }
                    Button { enlace = ""; unirse = true } label: { Label(L("alb_unirme"), systemImage: "link") }
                }
            }
            Section {
                ForEach(Album.temas(a), id: \.self) { alc in
                    NavigationLink { ArmarAlbumVista(alc: alc, posts: []) } label: { fila("books.vertical", Album.nombre(a, alc), cuenta(Album.delAlcance(a, alc))) }
                }
                if Album.temas(a).isEmpty { Text(L("alb_sin_temas")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                Button { crear = true } label: { Label(L("alb_crear"), systemImage: "plus") }
            } header: { Text(L("alb_por_tema")) } footer: { Text(L("alb_por_tema_d")) }
            Section(L("alb_viajes")) {
                let vs = Array(Set(todos.map(\.v).filter { !$0.isEmpty })).sorted()
                if vs.isEmpty { Text(L("alb_sin_viajes")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                ForEach(vs, id: \.self) { v in
                    let rs = Album.delAlcance(a, "v:\(v)")
                    NavigationLink { ArmarAlbumVista(alc: "v:\(v)", posts: []) } label: { fila("airplane", v, "\(Album.rangoAnios(rs)) · \(cuenta(rs))") }
                }
            }
            Section(L("alb_por_anio")) {
                ForEach(Array(Set(todos.map { String($0.f.prefix(4)) })).sorted(by: >), id: \.self) { an in
                    NavigationLink { ArmarAlbumVista(alc: an, posts: posts.filter { ($0.anio ?? Fecha.cal.component(.year, from: $0.fecha)) == Int(an) }) } label: { fila("photo", L("alb_armar_t", an), cuenta(Album.delAlcance(a, an))) }
                }
                Button { nuevo = .nuevo(Fecha.iso()) } label: { Label(L("alb_nuevo"), systemImage: "plus") }
                BotonImportar(alc: "")
            }
            Section {
                Toggle(isOn: Binding(get: { !AvisosAlbum.apagados(a) }, set: { a.responder(Album.wb, "alb-avisos", $0 ? "" : "no"); Task { await AvisosAlbum.programar(a) } })) {
                    VStack(alignment: .leading) { Text(L("alb_avisos")); Text(L("alb_avisos_d")).font(.caption).foregroundStyle(Tema.tintaSuave) }
                }.tint(Tema.burdeos)
            }
        }
        .scrollContentBackground(.hidden).fondoPapel()
        .navigationTitle(L("alb_mis"))
        .task { await nube.cargarMios() }
        .alert(L("alb_unirme"), isPresented: $unirse) {
            TextField("https://suroute.com/?album=…", text: $enlace).textInputAutocapitalization(.never).autocorrectionDisabled()
            Button(L("cancelar"), role: .cancel) {}
            Button(L("alb_listo")) { Task { errorEnlace = !(await nube.unirse(enlace)) } }
        } message: { Text(L("alb_unirme_d")) }
        .alert(L("alb_unirme_error"), isPresented: $errorEnlace) { Button("OK") {} }
        .sheet(isPresented: $crear) { HojaTema(alc: nil) }
        .sheet(item: $nuevo) { HojaRecuerdo($0) }
    }
    private func cuenta(_ rs: [Recuerdo]) -> String { L("alb_cuenta", rs.count, rs.reduce(0) { $0 + $1.fotos.count }) }
    private func fila(_ icono: String, _ titulo: String, _ sub: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icono).foregroundStyle(Tema.burdeos).frame(width: 40, height: 40).background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 12))
            VStack(alignment: .leading, spacing: 2) { Text(titulo).font(.subheadline.weight(.semibold)); Text(sub).font(.caption).foregroundStyle(Tema.tintaSuave) }
        }
    }
}

/// Crear (o cambiar) un álbum por tema: su nombre y qué recuerdos reúne
struct HojaTema: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let alc: String?
    @State private var nombre = ""
    @State private var oc = ""
    @State private var per = ""
    @State private var vi = ""
    @State private var ad = ""
    @State private var ah = ""
    var body: some View {
        NavigationStack {
            Form {
                Section { Text(L("alb_tema_ayuda")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                Section(L("alb_tema_nombre")) { TextField(L("alb_tema_nombre_ph"), text: $nombre) }
                Section {
                    Picker(L("alb_ocasion"), selection: $oc) { Text(L("alb_todos")).tag(""); ForEach(Album.ocasiones.filter { !$0.0.isEmpty }, id: \.0) { k, n in Text(L(n)).tag(k) } }
                    TextField(L("alb_quien"), text: $per, prompt: Text(L("alb_quien_ph")))
                    TextField(L("alb_viaje"), text: $vi, prompt: Text(L("alb_viaje_ph")))
                    TextField(L("alb_anio_desde"), text: $ad).keyboardType(.numberPad)
                    TextField(L("alb_anio_hasta"), text: $ah).keyboardType(.numberPad)
                }
                if let alc { Section { Button(L("alb_quitar"), role: .destructive) { a.responder(Album.wb, "albcfg#\(alc)", ""); cerrar() } } }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationTitle(L(alc == nil ? "alb_tema_nuevo" : "alb_tema_editar")).navigationBarTitleDisplayMode(.inline)
            .onAppear {
                guard let alc else { return }
                let c = Album.cfg(a, alc)
                nombre = Album.texto(c, "nombre"); oc = Album.texto(c, "oc"); per = Album.texto(c, "per"); vi = Album.texto(c, "vi"); ad = Album.texto(c, "ad"); ah = Album.texto(c, "ah")
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L(alc == nil ? "alb_crear" : "alb_guardar")) {
                        let id = alc ?? "t:\(Int64(Date().timeIntervalSince1970 * 1000))"
                        var c = Album.cfg(a, id)
                        for (k, v) in [("nombre", nombre), ("oc", oc), ("per", per), ("vi", vi), ("ad", String(ad.filter(\.isNumber).prefix(4))), ("ah", String(ah.filter(\.isNumber).prefix(4)))] { c[k] = v.trimmingCharacters(in: .whitespaces) }
                        if let d = try? JSONSerialization.data(withJSONObject: c, options: [.sortedKeys]), let s = String(data: d, encoding: .utf8) { a.responder(Album.wb, "albcfg#\(id)", s) }
                        cerrar()
                    }.disabled(nombre.trimmingCharacters(in: .whitespaces).isEmpty)
                }
            }
        }
    }
}

// MARK: - Editor de fotos
/// Los filtros del editor (los mismos nombres que el motor del álbum, assets/album/album.js).
let FILTROS_ALB = ["", "pelicula", "calido", "fresco", "suave", "vivo", "byn", "sepia", "noche"]

extension View {
    /// La edición de color de una foto, para verla como saldrá en el álbum (el motor usa los mismos filtros de CSS).
    func edicionAlb(_ f: FotoAlb) -> some View {
        var sat = 1.0, con = 1.0, bri = 0.0, gris = 0.0, tinte = Color.white
        switch f.fl {
        case "pelicula": con = 1.06; sat = 0.82; bri = 0.02; tinte = Color(red: 1, green: 0.97, blue: 0.9)
        case "byn": gris = 1; con = 1.12
        case "calido": sat = 1.12; bri = 0.02; tinte = Color(red: 1, green: 0.94, blue: 0.84)
        case "fresco": sat = 0.9; bri = 0.04; tinte = Color(red: 0.93, green: 0.97, blue: 1)
        case "suave": con = 0.88; bri = 0.06; sat = 0.88
        case "vivo": sat = 1.3; con = 1.08
        case "sepia": gris = 1; con = 0.95; tinte = Color(red: 1, green: 0.88, blue: 0.7)
        case "noche": sat = 0.65; con = 1.15; bri = -0.06
        default: break
        }
        sat *= 1 + Double(f.sa) / 100; con *= 1 + Double(f.ct) / 100; bri += Double(f.br) / 200
        if f.ca > 0 { tinte = Color(red: 1, green: 1 - Double(f.ca) / 400, blue: 1 - Double(f.ca) / 180) }
        if f.ca < 0 { tinte = Color(red: 1 + Double(f.ca) / 250, green: 1, blue: 1) }
        return self.grayscale(gris).saturation(sat).contrast(con).brightness(bri).colorMultiply(tinte)
    }
}

/// Una foto recortada como en el álbum: el encuadre, acercar alrededor del punto importante y voltear.
struct FotoEditadaAlb: View {
    let imagen: UIImage; let f: FotoAlb; let ancho: Double; let alto: Double
    var body: some View {
        let fx = Double(f.fx ?? 50) / 100, fy = Double(f.fy ?? 50) / 100
        let esc = max(ancho / max(1, imagen.size.width), alto / max(1, imagen.size.height))
        let w = imagen.size.width * esc, h = imagen.size.height * esc
        Color.clear.frame(width: ancho, height: alto)
            .overlay(Image(uiImage: imagen).resizable().scaledToFill().frame(width: w, height: h)
                .offset(x: (ancho - w) * (fx - 0.5), y: (alto - h) * (fy - 0.5))
                .edicionAlb(f)
                .scaleEffect(x: Double(f.z) / 100 * (f.vo ? -1 : 1), y: Double(f.z) / 100, anchor: UnitPoint(x: f.vo ? 1 - fx : fx, y: fy)))
            .clipShape(RoundedRectangle(cornerRadius: 6))
    }
}

/// El editor de cada foto (igual que la web y Android): tocar o arrastrar la parte más importante, acercar, voltear,
/// un filtro y los ajustes de brillo, contraste, saturación y calidez. Las vistas muestran cómo se recorta en el álbum.
struct HojaEncuadre: View {
    @Environment(\.dismiss) private var cerrar
    let foto: FotoAlb
    let listo: (FotoAlb) -> Void
    @State private var e = FotoAlb(r: "", w: 0, h: 0)
    @State private var imagen: UIImage?
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    if let imagen {
                        Image(uiImage: imagen).resizable().scaledToFit().edicionAlb(e).scaleEffect(x: e.vo ? -1 : 1, y: 1)
                            .overlay(GeometryReader { g in
                                ZStack(alignment: .topLeading) {
                                    Color.clear.contentShape(Rectangle())
                                        .gesture(DragGesture(minimumDistance: 0).onChanged { v in
                                            var x = min(1, max(0, v.location.x / g.size.width)); if e.vo { x = 1 - x }
                                            e.fx = Int((x * 100).rounded()); e.fy = Int(min(100, max(0, (v.location.y / g.size.height * 100).rounded())))
                                        })
                                    let px = Double(e.fx ?? 50) / 100
                                    Circle().strokeBorder(.white, lineWidth: 3).background(Circle().stroke(Tema.burdeos.opacity(0.6), lineWidth: 5))
                                        .frame(width: 32, height: 32)
                                        .position(x: g.size.width * (e.vo ? 1 - px : px), y: g.size.height * Double(e.fy ?? 50) / 100).allowsHitTesting(false)
                                }
                            })
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                            .frame(maxHeight: 320)
                            .frame(maxWidth: .infinity)
                        Text(L("alb_ed_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        HStack(alignment: .bottom, spacing: 10) {
                            ForEach([1.0, 1.5, 0.75], id: \.self) { r in FotoEditadaAlb(imagen: imagen, f: e, ancho: 60 * r, alto: 60) }
                        }
                        HStack {
                            Text(L("alb_ed_acercar") + " \(e.z) %").font(.subheadline).frame(width: 120, alignment: .leading)
                            Slider(value: Binding(get: { Double(e.z) }, set: { e.z = Int(($0 / 5).rounded() * 5) }), in: 100...300)
                        }
                        HStack {
                            Toggle(isOn: $e.vo) { Label(L("alb_ed_voltear"), systemImage: "arrow.left.and.right.righttriangle.left.righttriangle.right") }.toggleStyle(.button).tint(Tema.burdeos)
                            // Mejorar: el mismo ajuste que la web y Android (un poco más de luz, contraste, color y calidez)
                            Button { e.br = 6; e.ct = 12; e.sa = 14; e.ca = 4 } label: { Label(L("alb_ed_mejorar"), systemImage: "wand.and.stars") }.buttonStyle(.bordered).tint(Tema.burdeos)
                        }
                        Text(L("alb_ed_filtro")).font(.headline)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 10) {
                                ForEach(FILTROS_ALB, id: \.self) { k in
                                    Button { e.fl = k } label: {
                                        VStack(spacing: 4) {
                                            FotoEditadaAlb(imagen: imagen, f: FotoAlb(r: e.r, w: e.w, h: e.h, fx: e.fx, fy: e.fy, fl: k), ancho: 64, alto: 64)
                                                .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(e.fl == k ? Tema.burdeos : .clear, lineWidth: 2))
                                            Text(L("alb_fl_" + k)).font(.caption2).fontWeight(e.fl == k ? .semibold : .regular).foregroundStyle(Tema.tinta)
                                        }
                                    }.buttonStyle(.plain).accessibilityAddTraits(e.fl == k ? .isSelected : [])
                                }
                            }
                        }
                        Text(L("alb_ed_ajustes")).font(.headline)
                        ajuste("alb_ed_brillo", \.br); ajuste("alb_ed_contraste", \.ct); ajuste("alb_ed_saturacion", \.sa); ajuste("alb_ed_calidez", \.ca)
                    } else { ProgressView().frame(maxWidth: .infinity, minHeight: 200) }
                }
                .padding()
            }
            .navigationTitle(L("alb_ed_t")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) { Button(L("alb_listo")) { var f = e; if f.fx == 50 && f.fy == 50 { f.fx = nil; f.fy = nil }; listo(f); cerrar() } }
                ToolbarItem(placement: .bottomBar) { Button(L("alb_ed_original")) { listo(foto.sinEdicion); cerrar() } }
            }
        }
        .task {
            e = foto; if e.fx == nil { e.fx = 50 }; if e.fy == nil { e.fy = 50 }
            if let u = await Album.asegurar(foto.r) { imagen = UIImage(contentsOfFile: u.path) }
        }
    }
    private func ajuste(_ t: String, _ k: WritableKeyPath<FotoAlb, Int>) -> some View {
        HStack {
            Text(L(t) + " " + (e[keyPath: k] > 0 ? "+\(e[keyPath: k])" : "\(e[keyPath: k])")).font(.subheadline).frame(width: 120, alignment: .leading)
            Slider(value: Binding(get: { Double(e[keyPath: k]) }, set: { e[keyPath: k] = Int($0.rounded()) }), in: -50...50)
        }
    }
}

// MARK: - Importar varias fotos
/// Abre la fototeca, agrupa las fotos por día (fecha de la foto) y crea un recuerdo por día
struct BotonImportar: View {
    let alc: String
    @State private var elegidas: [PhotosPickerItem] = []
    @State private var hoja = false
    var body: some View {
        PhotosPicker(selection: $elegidas, maxSelectionCount: 100, matching: .images) { Label(L("alb_importar"), systemImage: "photo.stack") }
            .onChange(of: elegidas) { _, xs in if !xs.isEmpty { hoja = true } }
            .sheet(isPresented: $hoja, onDismiss: { elegidas = [] }) { HojaImportar(items: elegidas, alc: alc) }
    }
}

private struct FotoImp: Identifiable { let id = UUID(); let item: PhotosPickerItem; let f: String; let gps: CLLocation?; let deArchivo: Bool; let mini: UIImage? }
private struct GrupoImp: Identifiable { var id: String { f }; let f: String; let fotos: [FotoImp]; var si = true; var t = ""; var l = "" }

private struct HojaImportar: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let items: [PhotosPickerItem]
    let alc: String
    @State private var grupos: [GrupoImp]?
    @State private var v = ""
    @State private var o = ""
    @State private var progreso: (Int, Int)?
    @State private var aviso: String?
    var body: some View {
        NavigationStack {
            Form {
                if let gs = grupos {
                    let sinFecha = gs.reduce(0) { $0 + $1.fotos.filter(\.deArchivo).count }
                    Section {
                        Text(L("alb_importar_d", items.count, gs.count) + (sinFecha > 0 ? " " + L("alb_importar_sin_fecha", sinFecha) : "")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        TextField(L("alb_importar_viaje"), text: $v, prompt: Text(L("alb_viaje_ph")))
                        Picker(L("alb_importar_tema"), selection: $o) { ForEach(Album.ocasiones, id: \.0) { k, n in Text(L(n)).tag(k) } }
                    }
                    ForEach(Array(gs.indices), id: \.self) { i in
                        Section {
                            Toggle(isOn: Binding(get: { grupos?[i].si ?? false }, set: { grupos?[i].si = $0 })) {
                                VStack(alignment: .leading) {
                                    Text(Fecha.de(gs[i].f)?.formatted(date: .complete, time: .omitted) ?? gs[i].f).font(.subheadline.bold())
                                    Text(L("alb_importar_n", gs[i].fotos.count)).font(.caption).foregroundStyle(Tema.tintaSuave)
                                }
                            }.tint(Tema.burdeos)
                            if gs[i].si {
                                TextField(L("alb_que"), text: Binding(get: { grupos?[i].t ?? "" }, set: { grupos?[i].t = String($0.prefix(120)) }))
                                TextField(L("alb_lugar"), text: Binding(get: { grupos?[i].l ?? "" }, set: { grupos?[i].l = String($0.prefix(60)) }), prompt: Text(L("alb_lugar_ph")))
                                ScrollView(.horizontal, showsIndicators: false) {
                                    HStack(spacing: 6) {
                                        ForEach(gs[i].fotos) { x in
                                            Group { if let m = x.mini { Image(uiImage: m).resizable().scaledToFill() } else { Tema.oroSuave } }
                                                .frame(width: 56, height: 56).clipShape(RoundedRectangle(cornerRadius: 8))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if gs.contains(where: { $0.fotos.contains { $0.gps != nil } }) { Section { Text(L("alb_importar_gps")).font(.footnote).foregroundStyle(Tema.tintaSuave) } }
                    if let pr = progreso { Section { ProgressView(value: Double(pr.0), total: Double(max(pr.1, 1))); Text(L("alb_importar_subiendo", pr.0, pr.1)).font(.footnote) } }
                } else {
                    Section { HStack { ProgressView(); Text(L("alb_importar_leyendo", items.count)) } }
                }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationTitle(L("alb_importar_t")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() }.disabled(progreso != nil) }
                ToolbarItem(placement: .confirmationAction) {
                    let n = grupos?.filter(\.si).count ?? 0
                    Button(L("alb_importar_crear", n)) { Task { await crear() } }.disabled(progreso != nil || n == 0)
                }
            }
            .interactiveDismissDisabled(progreso != nil)
            .alert(aviso ?? "", isPresented: Binding(get: { aviso != nil }, set: { if !$0 { aviso = nil; cerrar() } })) { Button("OK") { aviso = nil; cerrar() } }
        }
        .task { await leer() }
    }

    private func leer() async {
        if alc.hasPrefix("v:") { v = String(alc.dropFirst(2)) }
        if alc.hasPrefix("t:") { let c = Album.cfg(a, alc); v = Album.texto(c, "vi"); o = Album.texto(c, "oc") }
        var fotos: [FotoImp] = []
        for it in items {
            guard let d = try? await it.loadTransferable(type: Data.self) else { continue }
            fotos.append(Self.datos(it, d))
        }
        var gs = Dictionary(grouping: fotos, by: \.f).sorted { $0.key < $1.key }.map { GrupoImp(f: $0.key, fotos: $0.value) }
        grupos = gs
        // El lugar de cada día, de a uno (el servicio de mapas pide no saturarlo)
        for i in gs.indices {
            guard let g = gs[i].fotos.first(where: { $0.gps != nil })?.gps,
                  let p = try? await CLGeocoder().reverseGeocodeLocation(g).first else { continue }
            let n = p.locality ?? p.subAdministrativeArea ?? p.administrativeArea ?? ""
            if grupos?[i].l.isEmpty == true { grupos?[i].l = n }
            gs[i].l = n
        }
    }
    /// La fecha en que se tomó la foto y su GPS (si la cámara los guardó), y una miniatura liviana
    private static func datos(_ it: PhotosPickerItem, _ d: Data) -> FotoImp {
        guard let src = CGImageSourceCreateWithData(d as CFData, nil) else { return FotoImp(item: it, f: Fecha.iso(Date()), gps: nil, deArchivo: true, mini: nil) }
        let pr = CGImageSourceCopyPropertiesAtIndex(src, 0, nil) as? [CFString: Any] ?? [:]
        let exif = pr[kCGImagePropertyExifDictionary] as? [CFString: Any], tiff = pr[kCGImagePropertyTIFFDictionary] as? [CFString: Any]
        let texto = exif?[kCGImagePropertyExifDateTimeOriginal] as? String ?? tiff?[kCGImagePropertyTIFFDateTime] as? String
        var f: String?
        if let t = texto, t.count >= 10 { let x = String(t.prefix(10)).replacingOccurrences(of: ":", with: "-"); if x > "1900" { f = x } }
        var gps: CLLocation?
        if let g = pr[kCGImagePropertyGPSDictionary] as? [CFString: Any], var lat = g[kCGImagePropertyGPSLatitude] as? Double, var lon = g[kCGImagePropertyGPSLongitude] as? Double {
            if (g[kCGImagePropertyGPSLatitudeRef] as? String) == "S" { lat = -lat }
            if (g[kCGImagePropertyGPSLongitudeRef] as? String) == "W" { lon = -lon }
            gps = CLLocation(latitude: lat, longitude: lon)
        }
        let op: [CFString: Any] = [kCGImageSourceCreateThumbnailFromImageAlways: true, kCGImageSourceThumbnailMaxPixelSize: 160, kCGImageSourceCreateThumbnailWithTransform: true]
        let mini = CGImageSourceCreateThumbnailAtIndex(src, 0, op as CFDictionary).map { UIImage(cgImage: $0) }
        return FotoImp(item: it, f: f ?? Fecha.iso(Date()), gps: gps, deArchivo: f == nil, mini: mini)
    }
    private func crear() async {
        guard let gs = grupos?.filter(\.si), !gs.isEmpty else { return }
        let total = gs.reduce(0) { $0 + $1.fotos.count }
        var hechas = 0, fallidas = 0
        progreso = (0, total)
        for (n, g) in gs.enumerated() {
            var fotos: [FotoAlb] = []
            for x in g.fotos {
                if let d = try? await x.item.loadTransferable(type: Data.self), let i = UIImage(data: d), let f = await Album.subir(i) { fotos.append(f) } else { fallidas += 1 }
                hechas += 1; progreso = (hechas, total)
            }
            guard !fotos.isEmpty else { continue }
            var r = Recuerdo.nuevo(g.f); r.id += String(n)
            r.t = g.t.trimmingCharacters(in: .whitespaces); r.l = g.l.trimmingCharacters(in: .whitespaces)
            r.v = v.trimmingCharacters(in: .whitespaces); r.o = o; r.fotos = fotos; r.c = Int64(Date().timeIntervalSince1970 * 1000)
            Album.guardar(a, r, antes: nil)
        }
        progreso = nil
        aviso = L("alb_importar_listo", gs.count, total - fallidas)
    }
}

// MARK: - Álbum compartido (la familia aporta fotos con un enlace privado)
struct FotoJ: Codable, Hashable { var r: String; var w: Int?; var h: Int? }
struct AlbComp: Codable { let id: String; let nombre: String; let token: String; let activo: Bool }
struct Aportante: Codable, Identifiable { let user_id: String; let nombre: String; var id: String { user_id } }
struct Aporte: Codable, Identifiable { let id: String; let album_id: String; let autor: String; let fecha: String; let titulo: String?; let nota: String?; let lugar: String?; let fotos: [FotoJ] }
struct MiAlbComp: Codable, Identifiable, Hashable { let id: String; let nombre: String; let dueno: String; let activo: Bool }

@MainActor @Observable final class AlbumNube {
    static let shared = AlbumNube()
    struct Datos { var fila: AlbComp?; var gente: [Aportante]; var aportes: [Aporte] }
    var porAlc: [String: Datos] = [:]
    var mios: [MiAlbComp]?
    var misAportes: [String: [Aporte]] = [:]
    var version = 0

    /* El precio del álbum impreso (la tabla la llena la moderación) y mis pedidos con su enlace de pago */
    struct Precio: Codable { let edicion: String; let formato: String; let paginas_base: Int; let precio_base: Int?; let precio_pagina: Int; let envio: Int }
    struct Pedido: Codable, Identifiable { let titulo: String; let edicion: String; let copias: Int; let estado: String; let creado: String; let precio: Int?; let pago_url: String?; var id: String { creado + titulo } }
    var precios: [Precio] = []
    var pedidos: [Pedido] = []
    func cargarPrecios() async {
        guard let sb = Red.sb, precios.isEmpty else { return }
        precios = (try? await sb.from("precios_album").select().execute().value) ?? []
    }
    /// Total estimado (con descuento por copias y envío) y el envío, o nil si aún no hay precio. Igual que la web.
    func precio(_ edicion: String, _ formato: String, _ paginas: Int, _ copias: Int) -> (Int, Int)? {
        guard let x = precios.first(where: { $0.edicion == edicion && $0.formato == formato }), let base = x.precio_base else { return nil }
        let una = Double(base + max(0, paginas - x.paginas_base) * x.precio_pagina)
        let desc = copias >= 3 ? 0.15 : copias == 2 ? 0.10 : 0
        return (Int((una + una * Double(copias - 1) * (1 - desc) + Double(x.envio)).rounded()), x.envio)
    }
    func cargarPedidos() async {
        guard let sb = Red.sb, let yo = Red.yo else { return }
        pedidos = (try? await sb.from("pedidos_album").select("titulo,edicion,copias,estado,creado,precio,pago_url").eq("user_id", value: yo).order("creado", ascending: false).limit(20).execute().value) ?? []
    }

    func cargar(_ alc: String) async {
        guard let sb = Red.sb, let yo = Red.yo else { return }
        let filas: [AlbComp] = (try? await sb.from("albumes_compartidos").select("id,nombre,token,activo").eq("dueno", value: yo).eq("alcance", value: alc).limit(1).execute().value) ?? []
        var d = Datos(fila: filas.first, gente: [], aportes: [])
        if let f = filas.first {
            d.gente = (try? await sb.rpc("aportantes_album", params: ["p": f.id]).execute().value) ?? []
            d.aportes = (try? await sb.from("album_aportes").select().eq("album_id", value: f.id).order("fecha").execute().value) ?? []
        }
        porAlc[alc] = d; version += 1
    }
    /// Los aportes de la familia, como recuerdos (id "ap:…"; en p, quién lo aportó)
    func aportesYa(_ alc: String) -> [Recuerdo] {
        guard let d = porAlc[alc] else { return [] }
        let nombres = Dictionary(d.gente.map { ($0.user_id, $0.nombre) }, uniquingKeysWith: { x, _ in x })
        return d.aportes.map { x in
            var r = Recuerdo(id: "ap:\(x.id)", f: x.fecha)
            r.t = x.titulo ?? ""; r.n = x.nota ?? ""; r.l = x.lugar ?? ""; r.p = x.autor == Red.yo ? "" : (nombres[x.autor] ?? "")
            r.fotos = x.fotos.map { FotoAlb(r: $0.r, w: $0.w ?? 0, h: $0.h ?? 0) }
            return r
        }
    }
    func aportes(_ alc: String) -> [Recuerdo] { aportesYa(alc) }
    func crear(_ alc: String, nombre: String) async {
        guard let sb = Red.sb, let yo = Red.yo else { return }
        struct F: Encodable { let dueno, alcance, nombre: String }
        _ = try? await sb.from("albumes_compartidos").insert(F(dueno: yo, alcance: alc, nombre: String(nombre.prefix(120)))).execute()
        await cargar(alc)
    }
    func activo(_ alc: String, _ si: Bool) async {
        guard let sb = Red.sb, let id = porAlc[alc]?.fila?.id else { return }
        _ = try? await sb.from("albumes_compartidos").update(["activo": si]).eq("id", value: id).execute()
        await cargar(alc)
    }
    func quitar(_ alc: String, _ uid: String) async {
        guard let sb = Red.sb, let id = porAlc[alc]?.fila?.id else { return }
        _ = try? await sb.from("album_aportantes").delete().eq("album_id", value: id).eq("user_id", value: uid).execute()
        await cargar(alc)
    }
    func cargarMios() async {
        guard let sb = Red.sb, Red.yo != nil else { mios = []; return }
        mios = (try? await sb.rpc("mis_albumes_compartidos").execute().value) ?? []
    }
    /// Pegar el enlace que te mandaron: quedas como aportante
    func unirse(_ enlace: String) async -> Bool {
        guard let sb = Red.sb else { return false }
        let t = enlace.trimmingCharacters(in: .whitespacesAndNewlines)
        let tk = t.range(of: "album=([a-fA-F0-9]{20,80})", options: .regularExpression).map { String(t[$0].dropFirst(6)) } ?? (t.range(of: "^[a-fA-F0-9]{20,80}$", options: .regularExpression) != nil ? t : "")
        guard !tk.isEmpty else { return false }
        struct R: Decodable { let id: String }
        let r: R? = try? await sb.rpc("unirse_album", params: ["p_token": tk]).execute().value
        guard r != nil else { return false }
        await cargarMios(); return true
    }
    func cargarMisAportes(_ id: String) async {
        guard let sb = Red.sb, let yo = Red.yo else { return }
        misAportes[id] = (try? await sb.from("album_aportes").select().eq("album_id", value: id).eq("autor", value: yo).order("fecha").execute().value) ?? []
    }
    func aportar(_ id: String, fecha: String, titulo: String, lugar: String, nota: String, imagenes: [UIImage]) async -> Bool {
        guard let sb = Red.sb, let yo = Red.yo else { return false }
        var fotos: [FotoJ] = []
        for i in imagenes { if let f = await Album.subir(i, carpeta: "compartido/\(id)/\(yo)") { fotos.append(FotoJ(r: f.r, w: f.w, h: f.h)) } }
        guard !fotos.isEmpty else { return false }
        struct F: Encodable { let album_id, autor, fecha: String; let titulo, lugar, nota: String?; let fotos: [FotoJ] }
        let ok = (try? await sb.from("album_aportes").insert(F(album_id: id, autor: yo, fecha: fecha, titulo: titulo.isEmpty ? nil : titulo, lugar: lugar.isEmpty ? nil : lugar, nota: nota.isEmpty ? nil : nota, fotos: fotos)).execute()) != nil
        await cargarMisAportes(id); return ok
    }
    func borrar(_ id: String, _ x: Aporte) async {
        guard let sb = Red.sb else { return }
        _ = try? await sb.from("album_aportes").delete().eq("id", value: x.id).execute()
        if !x.fotos.isEmpty { _ = try? await sb.storage.from("album").remove(paths: x.fotos.map(\.r)) }
        await cargarMisAportes(id)
    }
    func salir(_ id: String) async {
        guard let sb = Red.sb, let yo = Red.yo else { return }
        _ = try? await sb.from("album_aportantes").delete().eq("album_id", value: id).eq("user_id", value: yo).execute()
        await cargarMios()
    }
}

/// En el armador: crear el enlace privado para la familia, compartirlo, apagarlo y ver quién aporta
private struct SeccionCompartido: View {
    @Environment(Almacen.self) private var a
    let alc: String
    @State private var nube = AlbumNube.shared
    var body: some View {
        Section {
            if Red.yo == nil { Text(L("alb_compartido_cuenta")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
            else if let d = nube.porAlc[alc] {
                if let f = d.fila {
                    let url = "https://suroute.com/?album=\(f.token)"
                    if f.activo {
                        Text(L("alb_compartido_activo")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        ShareLink(item: URL(string: url)!, message: Text(L("alb_compartido_msj", f.nombre, url))) { Label(L("alb_compartido_enviar"), systemImage: "square.and.arrow.up") }
                        Button { Task { await nube.activo(alc, false) } } label: { Label(L("alb_compartido_apagar"), systemImage: "lock") }
                    } else {
                        Text(L("alb_compartido_apagado")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        Button { Task { await nube.activo(alc, true) } } label: { Label(L("alb_compartido_encender"), systemImage: "link") }
                    }
                    Text(d.gente.isEmpty ? L("alb_compartido_nadie") : L("alb_compartido_aportan", d.gente.count)).font(.subheadline.bold())
                    ForEach(d.gente) { g in
                        HStack {
                            Text(g.nombre); Spacer()
                            Text(L("alb_n_aportes", d.aportes.filter { $0.autor == g.user_id }.count)).font(.caption).foregroundStyle(Tema.tintaSuave)
                            Button(L("alb_quitar")) { Task { await nube.quitar(alc, g.user_id) } }.buttonStyle(.borderless)
                        }
                    }
                } else {
                    Text(L("alb_compartido_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    Button { Task { let ti = Album.texto(Album.cfg(a, alc), "ti"); await nube.crear(alc, nombre: ti.isEmpty ? Album.nombre(a, alc) : ti) } } label: { Label(L("alb_compartido_crear"), systemImage: "person.2") }
                }
            } else { HStack { ProgressView(); Text(L("alb_cargando")).font(.footnote) } }
        } header: { Text(L("alb_compartido")) }
    }
}

/// Lo que aporto a un álbum ajeno: mis aportes y el botón para sumar uno
struct AportesVista: View {
    @Environment(\.dismiss) private var cerrar
    let alb: MiAlbComp
    @State private var nube = AlbumNube.shared
    @State private var nuevo = false
    var body: some View {
        List {
            Section { Text(L("alb_aportes_d", alb.dueno)).font(.footnote).foregroundStyle(Tema.tintaSuave) }
            Section {
                if let mis = nube.misAportes[alb.id] {
                    if mis.isEmpty { Text(L("alb_aportes_vacio")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                    ForEach(mis) { x in
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(x.titulo?.isEmpty == false ? x.titulo! : L("alb_aporte")).font(.subheadline.bold())
                                    Text([Fecha.de(x.fecha)?.formatted(date: .abbreviated, time: .omitted) ?? x.fecha, x.lugar ?? ""].filter { !$0.isEmpty }.joined(separator: " · ")).font(.caption).foregroundStyle(Tema.tintaSuave)
                                }
                                Spacer()
                                Button(L("alb_quitar")) { Task { await nube.borrar(alb.id, x) } }.buttonStyle(.borderless)
                            }
                            ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 6) { ForEach(x.fotos, id: \.r) { f in FotoAlbum(ruta: f.r).frame(width: 56, height: 56).clipShape(RoundedRectangle(cornerRadius: 8)) } } }
                        }
                    }
                } else { ProgressView() }
                if alb.activo { Button { nuevo = true } label: { Label(L("alb_aportar"), systemImage: "plus") } }
                else { Text(L("alb_aportes_apagado", alb.dueno)).font(.footnote).foregroundStyle(Tema.burdeos) }
            }
            Section { Button(L("alb_salir"), role: .destructive) { Task { await nube.salir(alb.id); cerrar() } } }
        }
        .scrollContentBackground(.hidden).fondoPapel()
        .navigationTitle(alb.nombre)
        .task { await nube.cargarMisAportes(alb.id) }
        .sheet(isPresented: $nuevo) { HojaAporte(id: alb.id) }
    }
}

private struct HojaAporte: View {
    @Environment(\.dismiss) private var cerrar
    let id: String
    @State private var t = ""
    @State private var l = ""
    @State private var n = ""
    @State private var fecha = Date()
    @State private var elegidas: [PhotosPickerItem] = []
    @State private var imagenes: [UIImage] = []
    @State private var enviando = false
    @State private var error: String?
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField(L("alb_que"), text: $t)
                    DatePicker(L("alb_fecha"), selection: $fecha, displayedComponents: .date)
                    TextField(L("alb_lugar"), text: $l, prompt: Text(L("alb_lugar_ph")))
                    TextField(L("alb_nota"), text: $n, axis: .vertical).lineLimit(2...6)
                }
                Section {
                    if !imagenes.isEmpty {
                        ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 6) { ForEach(imagenes.indices, id: \.self) { i in Image(uiImage: imagenes[i]).resizable().scaledToFill().frame(width: 64, height: 64).clipShape(RoundedRectangle(cornerRadius: 8)) } } }
                    }
                    PhotosPicker(selection: $elegidas, maxSelectionCount: 20, matching: .images) { Label(L("alb_galeria"), systemImage: "photo.on.rectangle") }
                }
                if let error { Section { Text(error).foregroundStyle(Tema.burdeos).font(.footnote) } }
                if enviando { Section { ProgressView() } }
            }
            .navigationTitle(L("alb_aportar")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() }.disabled(enviando) }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("alb_enviar")) {
                        enviando = true
                        Task {
                            let ok = await AlbumNube.shared.aportar(id, fecha: Fecha.iso(fecha), titulo: t.trimmingCharacters(in: .whitespaces), lugar: l.trimmingCharacters(in: .whitespaces), nota: n.trimmingCharacters(in: .whitespacesAndNewlines), imagenes: imagenes)
                            enviando = false
                            if ok { cerrar() } else { error = L("alb_aporte_error") }
                        }
                    }.disabled(enviando || imagenes.isEmpty)
                }
            }
            .onChange(of: elegidas) { _, items in
                Task {
                    var xs: [UIImage] = []
                    for it in items { if let d = try? await it.loadTransferable(type: Data.self), let i = UIImage(data: d) { xs.append(i) } }
                    imagenes = xs
                }
            }
        }
    }
}

// MARK: - Avisos a tiempo (las mismas reglas que la web y Android)
/// En diciembre, cuando el álbum del año ya tiene fotos; una semana antes de un cumpleaños con recuerdos; de 2 a 10 días
/// después del último recuerdo de un viaje. iOS no corre código a diario: se dejan programados los de los próximos 30 días.
@MainActor
enum AvisosAlbum {
    struct Aviso: Identifiable { let k: String; let titulo: String; let texto: String; var id: String { k } }
    static func apagados(_ a: Almacen) -> Bool { a.respuesta("alb-avisos") == "no" }
    static func calcular(_ a: Almacen, hoy: Date = Date()) -> [Aviso] {
        if apagados(a) { return [] }
        let rs = Album.todos(a), y = Fecha.cal.component(.year, from: hoy), hoyIso = Fecha.iso(hoy)
        func dias(_ x: String, _ z: String) -> Int { guard let p = Fecha.de(x), let q = Fecha.de(z) else { return -1 }; return Fecha.cal.dateComponents([.day], from: Fecha.cal.startOfDay(for: p), to: Fecha.cal.startOfDay(for: q)).day ?? -1 }
        var out: [Aviso] = []
        let delAnio = rs.filter { $0.f.hasPrefix("\(y)") }, fotos = delAnio.reduce(0) { $0 + $1.fotos.count }
        if Fecha.cal.component(.month, from: hoy) == 12 && fotos >= Album.minFotos { out.append(Aviso(k: "dic-\(y)", titulo: L("alb_av_dic", String(y)), texto: L("alb_av_dic_d", delAnio.count, fotos))) }
        var cumple: [String: String] = [:]
        for r in rs where r.o == "CUMPLE" { for p in r.personas where (cumple[p] ?? "") < r.f { cumple[p] = r.f } }
        for (p, f) in cumple.sorted(by: { $0.key < $1.key }) {
            let md = String(f.dropFirst(4)); var prox = "\(y)\(md)"; if prox < hoyIso { prox = "\(y + 1)\(md)" }
            let n = dias(hoyIso, prox)
            if (0...7).contains(n) { out.append(Aviso(k: "cum-\(p)-\(prox.prefix(4))", titulo: n == 0 ? L("alb_av_cum_hoy", p) : L("alb_av_cum", p, n), texto: L("alb_av_cum_d"))) }
        }
        for v in Array(Set(rs.map(\.v).filter { !$0.isEmpty })).sorted() {
            let xs = rs.filter { $0.v == v }, fs = xs.reduce(0) { $0 + $1.fotos.count }
            guard let fin = xs.map({ $0.h.isEmpty ? $0.f : $0.h }).max() else { continue }
            let n = dias(fin, hoyIso)
            if (2...10).contains(n) && fs > 0 { out.append(Aviso(k: "via-\(v)", titulo: L("alb_av_via", v), texto: L("alb_av_via_d", fs))) }
        }
        return out.filter { a.respuesta("alb-visto#\($0.k)") != "1" }
    }
    /// Deja programado cada aviso el primer día que corresponde (a las 7 de la noche), en los próximos 30 días
    static func programar(_ a: Almacen) async {
        let c = UNUserNotificationCenter.current()
        let viejos = await c.pendingNotificationRequests().map(\.identifier).filter { $0.hasPrefix("alb-") }
        c.removePendingNotificationRequests(withIdentifiers: viejos)
        guard !Config.demo, await c.notificationSettings().authorizationStatus == .authorized else { return }
        let ya = Set(UserDefaults.standard.stringArray(forKey: "alb_avisados") ?? [])
        var puestos = Set<String>(); let ahora = Date()
        for i in 0..<30 {
            guard let dia = Fecha.cal.date(byAdding: .day, value: i, to: ahora), let cuando = Fecha.cal.date(bySettingHour: 19, minute: 0, second: 0, of: dia), cuando > ahora else { continue }
            for x in calcular(a, hoy: dia) where !puestos.contains(x.k) && !ya.contains(x.k) {
                puestos.insert(x.k)
                let n = UNMutableNotificationContent(); n.title = x.titulo; n.body = x.texto; n.sound = .default
                try? await c.add(UNNotificationRequest(identifier: "alb-\(x.k)", content: n, trigger: UNCalendarNotificationTrigger(dateMatching: Fecha.cal.dateComponents([.year, .month, .day, .hour, .minute], from: cuando), repeats: false)))
            }
        }
        // Lo que ya llegó no se repite
        let entregados = await c.deliveredNotifications().map(\.request.identifier).filter { $0.hasPrefix("alb-") }.map { String($0.dropFirst(4)) }
        if !entregados.isEmpty { UserDefaults.standard.set(Array(ya.union(entregados)), forKey: "alb_avisados") }
    }
}

/// Los avisos dentro de la app, con «Ahora no»
struct AvisosAlbumTarjetas: View {
    @Environment(Almacen.self) private var a
    var nuevo: () -> Void
    var body: some View {
        let _ = a.version
        ForEach(AvisosAlbum.calcular(a)) { x in
            VStack(alignment: .leading, spacing: 6) {
                Text(x.titulo).font(.subheadline.bold())
                Text(x.texto).font(.footnote).foregroundStyle(Tema.tintaSuave)
                HStack {
                    if x.k.hasPrefix("dic-") { NavigationLink { ArmarAlbumVista(alc: String(x.k.dropFirst(4)), posts: []) } label: { Text(L("alb_av_armar")) }.buttonStyle(.borderedProminent).tint(Tema.burdeos) }
                    else if x.k.hasPrefix("via-") { NavigationLink { ArmarAlbumVista(alc: "v:" + String(x.k.dropFirst(4)), posts: []) } label: { Text(L("alb_av_armar")) }.buttonStyle(.borderedProminent).tint(Tema.burdeos) }
                    else { Button(L("alb_nuevo"), action: nuevo).buttonStyle(.borderedProminent).tint(Tema.burdeos) }
                    Button(L("alb_av_ahora_no")) { a.responder(Album.wb, "alb-visto#\(x.k)", "1") }.buttonStyle(.bordered)
                }
            }
            .padding(12).frame(maxWidth: .infinity, alignment: .leading)
            .background(Tema.oroSuave.opacity(0.45), in: RoundedRectangle(cornerRadius: 14))
        }
    }
}

/// Pesos colombianos sin decimales: $213.000
func pesos(_ n: Int) -> String { let f = NumberFormatter(); f.numberStyle = .decimal; f.locale = Locale(identifier: "es_CO"); return "$" + (f.string(from: n as NSNumber) ?? "\(n)") }

/// Mis pedidos del álbum impreso, con el botón para pagar cuando ya están cotizados
private struct SeccionPedidos: View {
    @State private var nube = AlbumNube.shared
    var body: some View {
        if !nube.pedidos.isEmpty {
            Section(L("alb_mis_pedidos")) {
                ForEach(nube.pedidos) { p in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(p.titulo).font(.subheadline.bold())
                        Text("\(L(Album.ediciones.first { $0.0 == p.edicion }?.1 ?? p.edicion)) · \(p.copias) · \(L("alb_est_" + p.estado))" + (p.precio.map { " · " + pesos($0) } ?? "")).font(.caption).foregroundStyle(Tema.tintaSuave)
                        if p.estado == "COTIZADO", let u = p.pago_url, u.hasPrefix("https://"), let url = URL(string: u) {
                            Link(destination: url) { Label(L("alb_pagar") + (p.precio.map { " " + pesos($0) } ?? ""), systemImage: "lock") }.buttonStyle(.borderedProminent).tint(Tema.burdeos)
                        }
                    }
                }
            }
        }
    }
}

/// La foto que se abre en el editor desde Contenido.
struct FotoAEditar: Identifiable { let r: Recuerdo; let k: Int; var id: String { r.id + "#\(k)" } }
