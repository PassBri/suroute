import Foundation

/// Topes del mes (fase 2, Preparación): las mismas reglas que la web (71b-topes.js) y Android (TopesPlan.kt).
/// Lo que recibes (meta de ingresos o promedio de los 3 meses anteriores), la proyección de cada bolsillo
/// (lo que llevas más lo programado o, si es mayor, tu promedio) y lo que queda por asignar.
@MainActor
enum TopesPlan {
    struct Ing { let c: String; let meta: Double; let prom: Double; let va: Double }
    struct Fila: Identifiable { let c: String; let va: Double; let programado: Double; let prom: Double; let proy: Double; let tope: Double
        var id: String { c }
        var pasa: Bool { tope > 0 && proy > tope } }
    struct Resultado {
        let dia: Int, diasMes: Int, ingresos: [Ing], metaIng: Double, promIng: Double, recibes: Double, filas: [Fila], topes: Double, metas: Double, proyGastos: Double, meses: Int
        var queda: Double { recibes - topes - metas }
        var libre: Double { recibes - proyGastos - metas }
    }

    static func de(hoy: Date = Date()) -> Resultado {
        let cal = Calendar.current, hoyS = Fecha.iso(hoy), ym = String(hoyS.prefix(7))
        let inicio = cal.date(from: cal.dateComponents([.year, .month], from: hoy)) ?? hoy
        let previos = [3, 2, 1].compactMap { cal.date(byAdding: .month, value: -$0, to: inicio) }.map { String(Fecha.iso($0).prefix(7)) }
        func del(_ pref: String, _ filtro: (String) -> Bool = { _ in true }) -> [Mov] { Movs.dias(pref).filter(filtro).flatMap { Movs.del($0) } }
        func suma(_ xs: [Mov], _ t: String, _ c: String? = nil) -> Double { xs.filter { $0.t == t && (c == nil || $0.c == c) }.reduce(0) { $0 + $1.m } }
        let llevas = del(ym) { $0 <= hoyS }, vienen = del(ym) { $0 > hoyS }
        let ant = previos.map { del($0) }.filter { !$0.isEmpty }
        func prom(_ t: String, _ c: String) -> Double { ant.isEmpty ? 0 : ant.reduce(0) { $0 + suma($1, t, c) } / Double(ant.count) }
        let tp = Bolsos.topes()
        let ingresos = TipoMov.ing.todasCategorias.map { c in Ing(c: c, meta: tp["ing:" + c] ?? 0, prom: prom("ing", c).rounded(), va: suma(llevas, "ing", c)) }
        let metaIng = ingresos.reduce(0) { $0 + $1.meta }, promIng = ingresos.reduce(0) { $0 + $1.prom }
        let recibes = metaIng > 0 ? metaIng : promIng > 0 ? promIng : suma(llevas, "ing")
        let filas = TipoMov.gas.todasCategorias.map { c -> Fila in
            let va = suma(llevas, "gas", c), prog = suma(vienen, "gas", c), p = prom("gas", c)
            return Fila(c: c, va: va.rounded(), programado: prog.rounded(), prom: p.rounded(), proy: max(va + prog, p).rounded(), tope: tp["gas:" + c] ?? 0)
        }.filter { $0.va > 0 || $0.prom > 0 || $0.tope > 0 || $0.programado > 0 }
        let metas = tp.filter { k, _ in ["aho:", "inv:", "gen:"].contains { k.hasPrefix($0) } }.values.reduce(0, +)
        let diasMes = cal.range(of: .day, in: .month, for: hoy)?.count ?? 30
        return Resultado(dia: cal.component(.day, from: hoy), diasMes: diasMes, ingresos: ingresos, metaIng: metaIng, promIng: promIng, recibes: recibes, filas: filas,
                         topes: filas.reduce(0) { $0 + $1.tope }, metas: metas, proyGastos: filas.reduce(0) { $0 + $1.proy }, meses: ant.count)
    }
}
