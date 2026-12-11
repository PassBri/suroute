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
        /// Las primas del mes (bolsillo «extra») y, si no se marcaron, lo que el sueldo pasó de su promedio.
        var extraMes = 0.0, posibleExtra = 0.0
        var queda: Double { recibes - topes - metas }
        var libre: Double { recibes - proyGastos - metas }
        /// Lo que los topes pasan de lo que se recibe en un mes normal (0 si no lo pasan).
        var exceso: Double { recibes > 0 && topes > recibes ? topes - recibes : 0 }
        var pesados: [Fila] { Array(filas.filter { $0.tope > 0 }.sorted { $0.tope > $1.tope }.prefix(3)) }
    }

    static func de(hoy: Date = Date()) -> Resultado {
        let cal = Calendar.current, hoyS = Fecha.iso(hoy), ym = String(hoyS.prefix(7))
        let inicio = cal.date(from: cal.dateComponents([.year, .month], from: hoy)) ?? hoy
        let previos = [3, 2, 1].compactMap { cal.date(byAdding: .month, value: -$0, to: inicio) }.map { String(Fecha.iso($0).prefix(7)) }
        func del(_ pref: String, _ filtro: (String) -> Bool = { _ in true }) -> [Mov] { Movs.dias(pref).filter(filtro).flatMap { Movs.del($0) } }
        func suma(_ xs: [Mov], _ t: String, _ c: String? = nil) -> Double {
            var x = 0.0; for m in xs where m.t == t && (c == nil || m.c == c) { x += m.m }; return x
        }
        let llevas = del(ym) { $0 <= hoyS }, vienen = del(ym) { $0 > hoyS }
        let ant = previos.map { del($0) }.filter { !$0.isEmpty }
        func prom(_ t: String, _ c: String) -> Double {
            if ant.isEmpty { return 0 }
            var x = 0.0; for xs in ant { x += suma(xs, t, c) }; return x / Double(ant.count)
        }
        let tp = Bolsos.topes()
        var ingresos: [Ing] = []
        var metaIng = 0.0, promIng = 0.0
        for c in TipoMov.ing.todasCategorias where c != "extra" {
            let meta: Double = tp["ing:" + c] ?? 0, pr: Double = prom("ing", c).rounded()
            ingresos.append(Ing(c: c, meta: meta, prom: pr, va: suma(llevas, "ing", c))); metaIng += meta; promIng += pr
        }
        let extraMes: Double = suma(llevas, "ing", "extra")
        var vaNormal = 0.0
        for x in ingresos { vaNormal += x.va }
        let recibes: Double = metaIng > 0 ? metaIng : (promIng > 0 ? promIng : vaNormal)
        let posibleExtra: Double = extraMes == 0 && promIng > 0 && vaNormal > promIng * 1.3 ? (vaNormal - promIng).rounded() : 0
        var filas: [Fila] = []
        for c in TipoMov.gas.todasCategorias {
            let va: Double = suma(llevas, "gas", c), prog: Double = suma(vienen, "gas", c), p: Double = prom("gas", c)
            let proy: Double = max(va + prog, p).rounded(), tope: Double = tp["gas:" + c] ?? 0
            let f = Fila(c: c, va: va.rounded(), programado: prog.rounded(), prom: p.rounded(), proy: proy, tope: tope)
            if f.va > 0 || f.prom > 0 || f.tope > 0 || f.programado > 0 { filas.append(f) }
        }
        var metas = 0.0
        for (k, v) in tp where k.hasPrefix("aho:") || k.hasPrefix("inv:") || k.hasPrefix("gen:") { metas += v }
        let diasMes = cal.range(of: .day, in: .month, for: hoy)?.count ?? 30
        var topes = 0.0, proyGastos = 0.0
        for f in filas { topes += f.tope; proyGastos += f.proy }
        return Resultado(dia: cal.component(.day, from: hoy), diasMes: diasMes, ingresos: ingresos, metaIng: metaIng, promIng: promIng, recibes: recibes, filas: filas,
                         topes: topes, metas: metas, proyGastos: proyGastos, meses: ant.count, extraMes: extraMes.rounded(), posibleExtra: posibleExtra)
    }
}

/// Tu sistema de reparto (igual que la web, 71b-topes.js, y Android, SistemaReparto.kt): cinco formas de repartir lo que
/// recibes entre las tres mochilas, la sugerida según tu situación con reglas fijas (sin IA). Se guarda en fin#sistema.
enum SistemaReparto {
    static let clave = "fin#sistema"
    struct Sistema: Identifiable { let k: String; let verde, amarilla, roja: Double; var id: String { k }
        var reparto: String { "\(Int((verde * 100).rounded()))/\(Int((amarilla * 100).rounded()))/\(Int((roja * 100).rounded()))" } }
    static let todos = [Sistema(k: "rescate", verde: 0.8, amarilla: 0.05, roja: 0.15), Sistema(k: "arranque", verde: 0.7, amarilla: 0.2, roja: 0.1),
                        Sistema(k: "equilibrio", verde: 0.5, amarilla: 0.3, roja: 0.2), Sistema(k: "acelerador", verde: 0.5, amarilla: 0.2, roja: 0.3),
                        Sistema(k: "libertad", verde: 0.4, amarilla: 0.1, roja: 0.5)]
    static func de(_ k: String) -> Sistema? { todos.first { $0.k == k } }
    /// [clave sugerida, motivo, meses de fondo]
    static func sugerido(recibes: Double, proyGastos: Double, verde: Double, fondoMeses: Double, deudasMalas: Int, deudaCara: Bool) -> (String, String, Double) {
        if recibes > 0 && (proyGastos > recibes || deudaCara) { return ("rescate", proyGastos > recibes ? "deficit" : "cara", 0) }
        if fondoMeses < 3 || (recibes > 0 && verde / recibes > 0.6) { return ("arranque", fondoMeses < 3 ? "fondo" : "fijos", fondoMeses) }
        if deudasMalas > 0 { return ("equilibrio", "deudas", 0) }
        if fondoMeses >= 6 && recibes > 0 && verde / recibes < 0.4 { return ("libertad", "libre", 0) }
        return ("acelerador", "acel", 0)
    }
    /// El tope de cada bolsillo: el total de su mochila repartido según su peso, en miles.
    static func repartir(_ total: Double, _ pesos: [(String, Double)]) -> [String: Double] {
        let base = pesos.reduce(0.0) { $0 + max($1.1, 1) }
        var r: [String: Double] = [:]; for (c, p) in pesos { r[c] = (total * max(p, 1) / base / 1000).rounded() * 1000 }; return r
    }
}
