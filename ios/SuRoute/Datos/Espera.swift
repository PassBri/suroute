import Foundation

/// Lista de espera (regla de oro contra las compras emocionales; igual que la web, web/js/73-espera.js, y Android).
/// Respuesta "fin#espera": t, cuándo se anotó (ms); h, horas de espera; e: "" (esperando), "si" o "no"; d, cuándo se decidió.
@MainActor
enum Espera {
    static let clave = "fin#espera"
    static let horas = [24, 48, 168]
    struct Item: Codable, Hashable, Identifiable {
        var id: String; var n: String; var m: Double; var c: String?; var t: Int64; var h: Int?; var e: String?; var d: Int64?
        var bolsillo: String { c ?? "compras" }
        var desde: Double { Double(t) + Double(h ?? 48) * 3_600_000 }
        var decidida: Bool { !(e ?? "").isEmpty }
        func lista(_ ahora: Double = Date().timeIntervalSince1970 * 1000) -> Bool { ahora >= desde }
    }
    static func lista() -> [Item] { (Fin.shared.json(clave, [Item].self) ?? []).filter { !$0.id.isEmpty && !$0.n.isEmpty } }
    static func guardar(_ l: [Item]) { Fin.shared.guardarJSON(clave, l.isEmpty ? nil : Array(l.suffix(200))) }
    static var vivas: [Item] { lista().filter { !$0.decidida } }
    static var listas: Int { vivas.filter { $0.lista() }.count }
    static var evitado: Double { lista().filter { $0.e == "no" }.reduce(0) { $0 + $1.m } }
    static func agregar(_ n: String, _ m: Double, _ c: String, _ h: Int) {
        let ahora = Int64(Date().timeIntervalSince1970 * 1000)
        guardar(lista() + [Item(id: "e" + String(ahora), n: String(n.prefix(80)), m: m, c: c, t: ahora, h: h, e: "", d: nil)])
    }
    /// Si lo compra, se anota como gasto de hoy en su bolsillo.
    static func decidir(_ x: Item, _ e: String) {
        guardar(lista().map { var y = $0; if y.id == x.id { y.e = e; y.d = Int64(Date().timeIntervalSince1970 * 1000) }; return y })
        if e == "si" { Movs.agregar(Fecha.iso(), t: .gas, m: x.m, c: x.bolsillo, n: x.n) }
    }
}
