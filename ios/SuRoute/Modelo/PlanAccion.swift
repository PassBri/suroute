import Foundation

/// Un paso (tarea) del plan de acción: texto y si ya se hizo. [clave]: el documento «accion» (solo en la Brújula general).
/// [s]: la sub-meta a la que pertenece (su línea en las sub-metas de la meta); nil = toda la meta (igual que la web y Android).
struct PasoPlan: Hashable { var t: String; var h: Bool; var clave: String? = nil; var s: Int? = nil }

/// De quién es un plan: de una meta del año («plan:a:<id>», como PlanMeta en Android y la web) o, en la Brújula general,
/// de un propósito (sus documentos «accion»).
struct PlanRef: Identifiable, Hashable {
    let general: Bool, num: Int64, titulo: String
    var id: String { (general ? "p:" : "a:") + String(num) }
}

/// El plan de acción de cada campamento (igual que planDeCampamento en la web): el de su meta del año o, en la general,
/// las acciones de su propósito. Los datos viajan igual entre web, Android e iPhone.
@MainActor
enum PlanAccion {
    static let wb = "metas"
    static func clave(_ id: Int64) -> String { "plan:a:\(id)" }

    /// La meta del año (o el propósito) que va con un campamento: la más antigua con ese eje (como Sincro en la web).
    static func ref(_ a: Almacen, anio: Int?, cod: String) -> PlanRef? {
        let eje = cod == "CON" ? "" : cod, tipo = anio == nil ? "proposito" : "meta_anio"
        let cands = (a.docs[tipo] ?? [:]).values.filter { $0.t("eje") == eje && (anio == nil || $0.i("anio") == anio) }
        guard let d = cands.min(by: { ($0.i("id") ?? .max) < ($1.i("id") ?? .max) }), let id = d.i("id") else { return nil }
        return PlanRef(general: anio == nil, num: Int64(id), titulo: d.t("titulo"))
    }
    static func ref(meta m: MetaAnio) -> PlanRef? { m.d.i("id").map { PlanRef(general: false, num: Int64($0), titulo: m.titulo) } }

    static func pasos(_ a: Almacen, _ r: PlanRef) -> [PasoPlan] {
        if r.general {
            return (a.docs["accion"] ?? [:]).filter { $0.value.i("propositoId") == Int(r.num) }
                .sorted { ($0.value.i("orden") ?? 0, $0.value.i("id") ?? 0) < ($1.value.i("orden") ?? 0, $1.value.i("id") ?? 0) }
                .map { PasoPlan(t: $0.value.t("texto"), h: $0.value.b("hecha"), clave: $0.key) }
                .filter { !$0.t.trimmingCharacters(in: .whitespaces).isEmpty }
        }
        guard let d = a.respuesta(clave(r.num)).data(using: .utf8), let l = (try? JSONSerialization.jsonObject(with: d)) as? [[String: Any]] else { return [] }
        return l.compactMap { o in (o["t"] as? String).flatMap { $0.trimmingCharacters(in: .whitespaces).isEmpty ? nil : PasoPlan(t: $0, h: (o["h"] as? Bool) ?? false, s: o["s"] as? Int) } }
    }

    static func escribir(_ a: Almacen, _ r: PlanRef, _ ps: [PasoPlan]) {
        let l = ps.map { p -> [String: Any] in var d: [String: Any] = ["t": p.t, "h": p.h]; if let s = p.s { d["s"] = s }; return d }
        let txt = ps.isEmpty ? "" : (try? JSONSerialization.data(withJSONObject: l)).flatMap { String(data: $0, encoding: .utf8) } ?? ""
        a.responder(wb, clave(r.num), txt)
    }
    static func alternar(_ a: Almacen, _ r: PlanRef, _ i: Int) {
        var ps = pasos(a, r); guard ps.indices.contains(i) else { return }
        if r.general, let k = ps[i].clave { a.cambiar("accion", k, ["hecha": .bool(!ps[i].h)]); return }
        ps[i].h.toggle(); escribir(a, r, ps)
    }
    /// Las sub-metas de la meta (número de línea y texto): cada una lleva su propio plan.
    static func subMetas(_ a: Almacen, _ r: PlanRef) -> [(Int, String)] {
        guard !r.general, let d = (a.docs["meta_anio"] ?? [:]).values.first(where: { $0.i("id") == Int(r.num) }) else { return [] }
        return d.t("subMetas").components(separatedBy: "\n").map { $0.trimmingCharacters(in: .whitespaces) }.enumerated().filter { !$0.element.isEmpty }.map { ($0.offset, $0.element) }
    }
    /** Cambia de sub-meta un paso (nil = toda la meta). */
    static func mover(_ a: Almacen, _ r: PlanRef, _ i: Int, _ sub: Int?) {
        var ps = pasos(a, r); guard !r.general, ps.indices.contains(i) else { return }
        ps[i].s = sub; escribir(a, r, ps)
    }
    static func agregar(_ a: Almacen, _ r: PlanRef, _ texto: String, sub: Int? = nil) {
        let t = String(texto.trimmingCharacters(in: .whitespacesAndNewlines).prefix(200)); guard !t.isEmpty else { return }
        let ps = pasos(a, r)
        if r.general {
            let id = Plan.nuevoId()
            a.guardar("accion", String(id), ["id": .entero(id), "propositoId": .entero(r.num), "orden": .entero(Int64(ps.count)), "texto": .texto(t), "hecha": .bool(false)])
            return
        }
        escribir(a, r, ps + [PasoPlan(t: t, h: false, s: sub)])
    }
    static func quitar(_ a: Almacen, _ r: PlanRef, _ i: Int) {
        var ps = pasos(a, r); guard ps.indices.contains(i) else { return }
        if r.general, let k = ps[i].clave { a.borrar("accion", k); return }
        ps.remove(at: i); escribir(a, r, ps)
    }
}
