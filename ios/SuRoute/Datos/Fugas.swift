import Foundation

/// Detector de fugas: dónde se escapa el dinero con lo que la persona ya anotó en los últimos 3 meses.
/// Las mismas reglas que la web (web/js/69-fugas.js) y Android (Fugas.kt). Solo es fuga lo que se puede recortar: nada de
/// la mochila verde ni lo que por su nombre es esencial u obligatorio (arriendo, mercado, servicios, impuestos y retenciones,
/// aportes, seguros, cuotas de créditos…). Topes, intereses y estilo de vida van aparte y no suman al total.
@MainActor
enum Fugas {
    enum Tipo: String { case comision, hormiga, suscripcion, recurrente, duplicado, tope, alza, interes, estilo }

    /// nombre: el concepto anotado (vacío si no hay); cat: el bolsillo; veces: hormiga al mes, meses de un recurrente o
    /// repeticiones de un duplicado; ref y ahora: el tope o el promedio y lo que va del mes; tasa: la E.A. de una deuda.
    struct Hallazgo: Identifiable {
        let id = UUID()
        var tipo: Tipo, nombre = "", cat = "", mensual: Double, confianza: String
        var unaVez = false, fecha = "", veces = 0, ref = 0.0, ahora = 0.0, tasa = 0.0, deuda = ""
        var prioridad = "baja"
        /// Un pago que se repite pero que por su nombre o su bolsillo es esencial u obligatorio (arriendo, mercado…).
        var excluido = false
        /// Si cuenta como fuga: lo que la persona marcó o, si no marcó nada, la regla. Lo que no es fuga va aparte.
        var esFuga = true
        var anual: Double { unaVez ? mensual : mensual * 12 }
        var aparte: Bool { !esFuga }
        /// La llave con que se guarda lo que la persona marcó (igual en la web y Android).
        var clave: String {
            let n = Fugas.norm(nombre), nc = n.isEmpty ? cat : n
            switch tipo {
            case .suscripcion, .recurrente: return "r:" + nc
            case .tope: return "t:" + cat
            case .alza: return "a:" + cat
            case .interes: return "i:" + (deuda.isEmpty ? n : deuda)
            case .hormiga: return "h"
            case .comision: return "c"
            case .estilo: return "e"
            case .duplicado: return "d:\(fecha):" + nc
            }
        }
    }
    struct Resultado { let hallazgos: [Hallazgo]; let mensual: Double; let ingMes: Double; let meses: Int; var anual: Double { mensual * 12 } }

    private struct G { let x: Mov; let f: String; var ym: String { String(f.prefix(7)) }; var llave: String { x.id + f }; var fx: Bool { x.virtual || !x.d.t("fx").isEmpty } }
    private static let noFuga: Set<String> = ["salud", "educacion", "deudas"]
    /// Lo que por su nombre es esencial u obligatorio: nunca es fuga (aunque esté en un bolsillo variable).
    private static let esencialRx = try! NSRegularExpression(pattern: "arriendo|alquiler|\\bapto\\b|apartamento|vivienda|hipoteca|administraci|mercado|supermercado|\\bmama\\b|\\bpapa\\b|mensualidad|aporte|fondo|pension|\\beps\\b|salud|medic|seguro|poliza|funera|exequi|previsi|impuesto|retefuente|retencion|predial|\\bdian\\b|colegio|universidad|matricula|credito|prestamo|libranza|financiera|cuota|\\bagua\\b|\\bluz\\b|energia|\\bgas\\b|internet|telefon|acueducto|servicio")
    static func esencial(_ ts: String...) -> Bool { ts.contains { let n = norm($0); return esencialRx.firstMatch(in: n, range: NSRange(n.startIndex..., in: n)) != nil } }
    private static let comision = try! NSRegularExpression(pattern: "comisi|cuota de manejo|4 ?x ?1000|gmf|gravamen|manejo de tarjeta", options: .caseInsensitive)
    nonisolated static func norm(_ s: String) -> String {
        s.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: Locale(identifier: "es")).lowercased()
            .components(separatedBy: .whitespacesAndNewlines).filter { !$0.isEmpty }.joined(separator: " ")
    }
    private static func prom(_ xs: [Double]) -> Double { xs.isEmpty ? 0 : xs.reduce(0, +) / Double(xs.count) }

    static func de(hoy: Date = Date()) -> Resultado {
        let inicio = Fecha.cal.date(from: Fecha.cal.dateComponents([.year, .month], from: hoy)) ?? hoy
        let meses = [2, 1, 0].map { String(Fecha.iso(Fecha.cal.date(byAdding: .month, value: -$0, to: inicio) ?? inicio).prefix(7)) }
        let mesHoy = meses[2], hoyS = Fecha.iso(hoy)
        let movs = meses.flatMap { Movs.dias($0) }.filter { $0 <= hoyS }.flatMap { f in Movs.del(f).map { G(x: $0, f: f) } }
        let gastos = movs.filter { $0.x.t == "gas" && $0.x.m > 0 && !noFuga.contains($0.x.c) }
        let ingMes = prom(meses.map { m in movs.filter { $0.x.t == "ing" && $0.ym == m }.reduce(0) { $0 + $1.x.m } }.filter { $0 > 0 })
        let verde = { (c: String) in Mochilas.de(c) == "verde" }
        // Lo que se puede recortar: fuera de la mochila verde y sin nombre de algo esencial u obligatorio
        let recortable = { (g: G) in !verde(g.x.c) && !esencial(g.x.n, TipoMov.gas.nombreCat(g.x.c)) }
        var out: [Hallazgo] = []
        var usados = Set<String>()
        let umbral = ingMes > 0 ? ingMes * 0.01 : 20000

        // 1. Comisiones bancarias (cuota de manejo, 4×1000)
        let com = gastos.filter { comision.firstMatch(in: $0.x.n, range: NSRange($0.x.n.startIndex..., in: $0.x.n)) != nil }
        if !com.isEmpty {
            com.forEach { usados.insert($0.llave) }
            out.append(Hallazgo(tipo: .comision, mensual: com.reduce(0) { $0 + $1.x.m } / Double(Set(com.map(\.ym)).count), confianza: "alta"))
        }

        // 2. Hormiga: lo anotado como «hormiga» siempre cuenta; si no, 4 o más gastos pequeños en un mes (un hábito semanal), fuera de lo esencial
        let hormiga = gastos.filter { !usados.contains($0.llave) && !$0.fx && ($0.x.c == "hormiga" || $0.x.m <= umbral) && recortable($0) }
        let conHormiga = meses.map { m in hormiga.filter { $0.ym == m } }.filter { xs in xs.count >= 4 || xs.contains { $0.x.c == "hormiga" } }
        if !conHormiga.isEmpty {
            conHormiga.joined().forEach { usados.insert($0.llave) }
            out.append(Hallazgo(tipo: .hormiga, cat: "hormiga", mensual: prom(conHormiga.map { $0.reduce(0) { $0 + $1.x.m } }), confianza: conHormiga.count >= 2 ? "alta" : "media",
                                veces: Int(prom(conHormiga.map { Double($0.count) }).rounded()), ref: umbral))
        }

        // 3. Recurrentes y suscripciones: el mismo gasto 1 o 2 veces al mes, en 2 o más meses, con monto parecido (±20 %)
        var orden: [String] = [], grupos: [String: [G]] = [:]
        // (también lo esencial, como excluido: la persona decide en la lista si es fuga)
        for g in gastos where !usados.contains(g.llave) {
            let n = norm(g.x.n)
            guard let k = !n.isEmpty ? "n:" + n : g.x.c == "suscripciones" ? "cat:suscripciones" : nil else { continue }
            if grupos[k] == nil { orden.append(k) }
            grupos[k, default: []].append(g)
        }
        for k in orden {
            let xs = grupos[k] ?? []
            let conMes = meses.map { m in xs.filter { $0.ym == m } }.filter { !$0.isEmpty }
            if conMes.count < 2 || conMes.contains(where: { $0.count > 2 }) { continue }
            // Un posible duplicado del mismo día no cambia el monto del mes
            let porMes = conMes.map { v in Dictionary(v.map { ("\($0.f)|\($0.x.m)", $0.x.m) }, uniquingKeysWith: { a, _ in a }).values.reduce(0, +) }
            let p = prom(porMes)
            if !porMes.allSatisfy({ abs($0 - p) <= p * 0.2 }) { continue }
            xs.forEach { usados.insert($0.llave) }
            let sus = xs.contains { $0.x.c == "suscripciones" || $0.fx }
            out.append(Hallazgo(tipo: sus ? .suscripcion : .recurrente, nombre: xs[0].x.n.trimmingCharacters(in: .whitespaces), cat: xs[0].x.c, mensual: p,
                                confianza: porMes.count == 3 ? "alta" : "media", veces: porMes.count, excluido: !xs.contains(where: recortable)))
        }

        // 4. Posibles duplicados: mismo día, mismo monto y mismo nombre o bolsillo (se recupera una sola vez)
        var ordenV: [String] = [], vistos: [String: [G]] = [:]
        for g in movs where g.x.t == "gas" && !g.fx {
            let n = norm(g.x.n), k = "\(g.f)|\(g.x.m)|\(n.isEmpty ? g.x.c : n)"
            if vistos[k] == nil { ordenV.append(k) }
            vistos[k, default: []].append(g)
        }
        for k in ordenV { if let xs = vistos[k], xs.count > 1 {
            out.append(Hallazgo(tipo: .duplicado, nombre: xs[0].x.n.trimmingCharacters(in: .whitespaces), cat: xs[0].x.c, mensual: xs[0].x.m * Double(xs.count - 1), confianza: "baja",
                                unaVez: true, fecha: xs[0].f, veces: xs.count, ref: xs[0].x.m))
        } }

        // 5. Topes superados este mes y 6. alzas frente a los 2 meses anteriores (sin lo ya contado)
        let libres = gastos.filter { !usados.contains($0.llave) }
        func porCat(_ c: String, _ m: String, _ xs: [G]) -> Double { xs.filter { $0.x.c == c && $0.ym == m }.reduce(0) { $0 + $1.x.m } }
        var conTope = Set<String>()
        for (k, tope) in Bolsos.topes().sorted(by: { $0.key < $1.key }) where k.hasPrefix("gas:") {
            let c = String(k.dropFirst(4)), ahora = porCat(c, mesHoy, gastos)
            if tope > 0 && ahora > tope { conTope.insert(c); out.append(Hallazgo(tipo: .tope, cat: c, mensual: ahora - tope, confianza: "alta", ref: tope, ahora: ahora)) }
        }
        var cats: [String] = []; for g in libres where !cats.contains(g.x.c) { cats.append(g.x.c) }
        for c in cats where !conTope.contains(c) && !verde(c) && !esencial(TipoMov.gas.nombreCat(c)) {
            let ahora = porCat(c, mesHoy, libres), antes = [porCat(c, meses[0], libres), porCat(c, meses[1], libres)].filter { $0 > 0 }
            if antes.isEmpty { continue }
            let p = prom(antes), dif = ahora - p
            if ahora > p * 1.3 && dif >= max(umbral * 2, 30000) { out.append(Hallazgo(tipo: .alza, cat: c, mensual: dif, confianza: antes.count == 2 ? "media" : "baja", ref: p, ahora: ahora)) }
        }

        // 7. Estilo de vida: el gasto del último mes completo creció mucho más que el ingreso frente al mes anterior
        let gMes = { (m: String) in gastos.filter { $0.ym == m }.reduce(0) { $0 + $1.x.m } }
        let iMes = { (m: String) in movs.filter { $0.x.t == "ing" && $0.ym == m }.reduce(0) { $0 + $1.x.m } }
        let g0 = gMes(meses[0]), g1 = gMes(meses[1]), i0 = iMes(meses[0]), i1 = iMes(meses[1])
        if g0 > 0 && g1 > g0 * 1.15 && i0 > 0 && (g1 / g0 - 1) > (i1 / i0 - 1) + 0.1 && g1 - g0 >= max(umbral * 3, 50000) {
            out.append(Hallazgo(tipo: .estilo, mensual: g1 - g0, confianza: "baja", veces: Int(((g1 / g0 - 1) * 100).rounded()), ahora: g1))
        }

        // Intereses de las deudas (la tasa E.A. convertida a mensual)
        for d in Deudas.hoy(Libro.todos()) where d.actual > 0 && d.deuda.tasa > 0 {
            let i = d.actual * tasaMes(d.deuda.tasa)
            if i >= 1000 { out.append(Hallazgo(tipo: .interes, nombre: d.deuda.nombre, mensual: i, confianza: "alta", tasa: d.deuda.tasa, deuda: d.deuda.id)) }
        }

        // Qué cuenta como fuga: lo que la persona marcó en la lista manda sobre la regla
        let marcas = Fin.shared.json("fin#fugasmarca", [String: Bool].self) ?? [:]
        for k in out.indices { out[k].esFuga = marcas[out[k].clave] ?? (!out[k].excluido && out[k].tipo != .tope && out[k].tipo != .interes && out[k].tipo != .estilo) }

        // Prioridad: el peso al año frente al ingreso del año
        let base = ingMes * 12 > 0 ? ingMes * 12 : 1
        for i in out.indices { let p = out[i].anual / base; out[i].prioridad = out[i].tipo == .duplicado ? "media" : p >= 0.03 ? "alta" : p >= 0.01 ? "media" : "baja" }
        let rango = ["alta": 0, "media": 1, "baja": 2]
        let lista = out.enumerated().sorted { a, b in
            let ra = rango[a.element.prioridad] ?? 2, rb = rango[b.element.prioridad] ?? 2
            return ra != rb ? ra < rb : a.element.anual != b.element.anual ? a.element.anual > b.element.anual : a.offset < b.offset
        }.map(\.element)
        return Resultado(hallazgos: lista, mensual: lista.filter { !$0.unaVez && !$0.aparte }.reduce(0) { $0 + $1.mensual }, ingMes: ingMes, meses: Set(movs.map(\.ym)).count)
    }

    /// Plan de 30 días: las tres fugas que más pesan, una por semana; la semana siguiente, medir.
    static func plan30(_ h: [Hallazgo]) -> [Hallazgo] { Array(h.filter { !$0.unaVez && !$0.aparte }.prefix(3)) }
    /// La lista de chequeo: la persona marca qué es fuga y qué no (fin#fugasmarca), y eso manda sobre la regla.
    static func marcar(_ clave: String, _ esFuga: Bool) {
        var m = Fin.shared.json("fin#fugasmarca", [String: Bool].self) ?? [:]; m[clave] = esFuga
        Fin.shared.guardarJSON("fin#fugasmarca", m)
    }
}
