import Foundation

/// Un paso (tarea) del plan de acción: texto y si ya se hizo. [clave]: el documento «accion» (solo en la Brújula general).
struct PasoPlan: Hashable { var t: String; var h: Bool; var clave: String? = nil }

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
        return l.compactMap { o in (o["t"] as? String).flatMap { $0.trimmingCharacters(in: .whitespaces).isEmpty ? nil : PasoPlan(t: $0, h: (o["h"] as? Bool) ?? false) } }
    }

    private static func escribir(_ a: Almacen, _ r: PlanRef, _ ps: [PasoPlan]) {
        let l = ps.map { ["t": $0.t, "h": $0.h] as [String: Any] }
        let txt = ps.isEmpty ? "" : (try? JSONSerialization.data(withJSONObject: l)).flatMap { String(data: $0, encoding: .utf8) } ?? ""
        a.responder(wb, clave(r.num), txt)
    }
    static func alternar(_ a: Almacen, _ r: PlanRef, _ i: Int) {
        var ps = pasos(a, r); guard ps.indices.contains(i) else { return }
        if r.general, let k = ps[i].clave { a.cambiar("accion", k, ["hecha": .bool(!ps[i].h)]); return }
        ps[i].h.toggle(); escribir(a, r, ps)
    }
    static func agregar(_ a: Almacen, _ r: PlanRef, _ texto: String) {
        let t = String(texto.trimmingCharacters(in: .whitespacesAndNewlines).prefix(200)); guard !t.isEmpty else { return }
        let ps = pasos(a, r)
        if r.general {
            let id = Plan.nuevoId()
            a.guardar("accion", String(id), ["id": .entero(id), "propositoId": .entero(r.num), "orden": .entero(Int64(ps.count)), "texto": .texto(t), "hecha": .bool(false)])
            return
        }
        escribir(a, r, ps + [PasoPlan(t: t, h: false)])
    }
    static func quitar(_ a: Almacen, _ r: PlanRef, _ i: Int) {
        var ps = pasos(a, r); guard ps.indices.contains(i) else { return }
        if r.general, let k = ps[i].clave { a.borrar("accion", k); return }
        ps.remove(at: i); escribir(a, r, ps)
    }
}
