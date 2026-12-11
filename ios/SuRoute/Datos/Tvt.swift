import Foundation

/// Motor transversal de fases: la Teoría del Viaje Transformativo en Brújula, Mi ruta y Mi día
/// (igual que la web, web/js/74-tvt.js, y Android, Tvt.kt; ver docs/ARQUITECTURA_TRANSVERSAL_TVT.md).
/// El sistema SUGIERE la primera fase sin evidencia; la persona la confirma, la cambia o vuelve a una anterior.
/// Se guarda en la respuesta "tvt#<ámbito>" del libro "metas": { f, h: [{f, d}], a, mt, o, x }.
enum Tvt {
    static let wb = "metas"
    static func clave(_ amb: String) -> String { "tvt#" + amb }
    static func ambMeta(_ id: Int) -> String { "meta:\(id)" }
    static func ambAnio(_ anio: Int?) -> String { "anio:" + (anio.map(String.init) ?? "general") }

    struct Paso: Codable, Equatable { var f: Int; var d: String }
    struct Datos: Codable, Equatable {
        var f: Int?
        var h: [Paso] = []
        var a = "", mt = "", o = "", x = ""
        var confirmada: Int? { f.flatMap { (0...6).contains($0) ? $0 : nil } }
        init() {}
        init(from dec: Decoder) throws {
            let c = try dec.container(keyedBy: CodingKeys.self)
            f = try? c.decodeIfPresent(Int.self, forKey: .f)
            h = (try? c.decodeIfPresent([Paso].self, forKey: .h)) ?? []
            a = (try? c.decodeIfPresent(String.self, forKey: .a)) ?? ""
            mt = (try? c.decodeIfPresent(String.self, forKey: .mt)) ?? ""
            o = (try? c.decodeIfPresent(String.self, forKey: .o)) ?? ""
            x = (try? c.decodeIfPresent(String.self, forKey: .x)) ?? ""
        }
        func encode(to enc: Encoder) throws {
            var c = enc.container(keyedBy: CodingKeys.self)
            try c.encodeIfPresent(f, forKey: .f)
            if !h.isEmpty { try c.encode(h, forKey: .h) }
            for (k, v) in [(CodingKeys.a, a), (.mt, mt), (.o, o), (.x, x)] where !v.isEmpty { try c.encode(v, forKey: k) }
        }
        enum CodingKeys: String, CodingKey { case f, h, a, mt, o, x }
    }

    static func leer(_ v: String) -> Datos {
        guard let d = v.data(using: .utf8), !v.isEmpty else { return Datos() }
        return (try? JSONDecoder().decode(Datos.self, from: d)) ?? Datos()
    }
    static func escribir(_ d: Datos) -> String {
        if d == Datos() { return "" }
        let e = JSONEncoder(); e.outputFormatting = .sortedKeys
        return (try? e.encode(d)).flatMap { String(data: $0, encoding: .utf8) } ?? ""
    }
    /// Confirmar una fase (o nil para volver a la sugerida); el historial guarda cada entrada con su fecha.
    static func poner(_ d: Datos, _ f: Int?, hoy: String) -> Datos {
        var n = d
        n.f = f
        if let f, n.h.last?.f != f { n.h = Array((n.h + [Paso(f: f, d: hoy)]).suffix(40)) }
        return n
    }

    struct Ev { let ok: Bool; let t: String; var n = 0 }
    struct Estado { let ev: [Ev]; let sugerida: Int; let actual: Int; let confirmada: Bool; let d: Datos }
    static func estado(_ ev: [Ev], _ d: Datos) -> Estado {
        let sug = ev.firstIndex { !$0.ok } ?? 6
        return Estado(ev: ev, sugerida: sug, actual: d.confirmada ?? sug, confirmada: d.confirmada != nil, d: d)
    }

    /// Una meta del año en Mi ruta (el proyecto).
    static func evMeta(titulo: String, preparado: Bool, estado: String, pct: Int, planTotal: Int, planHechos: Int, proximaAccion: String, hijos: Int, _ d: Datos) -> [Ev] {
        let tituloOk = !titulo.trimmingCharacters(in: .whitespaces).isEmpty && titulo != "Nueva meta"
        let inicio = (!estado.isEmpty && estado != "NO_INICIADA") || hijos > 0 || planHechos > 0
        let hayPlan = planTotal > 0 || !proximaAccion.trimmingCharacters(in: .whitespaces).isEmpty
        let avance = pct > 0 || planHechos > 0, cumplida = estado == "CUMPLIDA" || pct >= 100
        return [
            Ev(ok: tituloOk, t: tituloOk ? "m1_ok" : "m1_no"),
            Ev(ok: preparado, t: preparado ? "m2_ok" : "m2_no"),
            Ev(ok: hayPlan && inicio, t: !hayPlan ? "m3_no" : inicio ? "m3_ok" : "m3_med"),
            Ev(ok: avance, t: avance ? "m4_ok" : "m4_no", n: pct),
            Ev(ok: cumplida, t: cumplida ? "m5_ok" : "m5_no"),
            Ev(ok: !d.a.isEmpty, t: d.a.isEmpty ? "a_no" : "a_ok"),
            Ev(ok: !d.mt.isEmpty, t: d.mt.isEmpty ? "mt_no" : "mt_ok"),
        ]
    }
    /// La expedición del año: la Brújula completa.
    static func evAnio(cumbre: Bool, nombrados: Int, escritos: Int, hechos: Int, conquistados: Int, _ d: Datos) -> [Ev] {
        [
            Ev(ok: cumbre, t: cumbre ? "y1_ok" : "y1_no"),
            Ev(ok: nombrados >= 6, t: "y2", n: nombrados),
            Ev(ok: escritos >= 16, t: escritos >= 16 ? "y3" : "y3_no", n: escritos),
            Ev(ok: hechos >= 1, t: hechos >= 1 ? "y4_ok" : "y4_no", n: hechos),
            Ev(ok: conquistados >= 1, t: conquistados >= 1 ? "y5_ok" : "y5_no", n: conquistados),
            Ev(ok: !d.a.isEmpty, t: d.a.isEmpty ? "y6_no" : "y6_ok"),
            Ev(ok: !d.mt.isEmpty, t: d.mt.isEmpty ? "y7_no" : "y7_ok"),
        ]
    }
    /// La jornada en Mi día: sale de lo que ya se escribe en el día; no se guarda nada aparte.
    static func evDia(intencion: String, topEscrita: Bool, actividades: Int, actHechas: Int, habitos: Int, topHechas: Int,
                      victorias: String, reflexion: String, mananaEscrita: Bool) -> [Ev] {
        let vacio: (String) -> Bool = { $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
        return [
            Ev(ok: !vacio(intencion), t: "qd1"),
            Ev(ok: topEscrita, t: "qd2"),
            Ev(ok: actividades > 0 || habitos > 0 || topHechas > 0, t: "qd3"),
            Ev(ok: actHechas > 0 || habitos > 0 || topHechas > 0, t: "qd4"),
            Ev(ok: !vacio(victorias) || topHechas >= 3, t: "qd5"),
            Ev(ok: !vacio(reflexion), t: "qd6"),
            Ev(ok: mananaEscrita, t: "qd7"),
        ]
    }
    /// Los tres momentos de la jornada: Apertura (1–2), Ejecución (3–5) y Cierre (6–7).
    static let momentos = [[0, 1], [2, 3, 4], [5, 6]]
    static func momento(_ f: Int) -> Int { momentos.firstIndex { $0.contains(f) } ?? 0 }
}
