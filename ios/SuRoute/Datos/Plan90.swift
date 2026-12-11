import Foundation

/// Plan de recuperación de 90 días (igual que la web, web/js/71-plan90.js, y Android, Plan90.kt). Se arma con las fugas,
/// las deudas y el fondo de emergencia en tres etapas de 30 días: estabilizar, fortalecer y crecer. Al empezar se guarda una
/// foto en "fin#plan90" con datos, no textos (cada plataforma los escribe en su idioma). Pasa a Mi ruta solo si se confirma.
@MainActor
enum Plan90 {
    static let clave = "fin#plan90"
    /// e: etapa (1 a 3); k: tipo de acción; n: nombre; c: bolsillo; m: monto al mes; x, y: cifras de apoyo.
    struct Accion: Codable, Hashable, Identifiable {
        var id: String; var e: Int; var k: String; var n: String?; var c: String?; var m: Double?; var x: Double?; var y: Double?
        var nn: String { n ?? "" }; var cc: String { c ?? "" }; var mm: Double { m ?? 0 }; var xx: Double { x ?? 0 }; var yy: Double { y ?? 0 }
    }
    struct Ruta: Codable { var meta: Int64? }
    struct Datos: Codable { var inicio: String; var acciones: [Accion]; var h: [String: Bool]? ; var ruta: Ruta? }

    static func datos() -> Datos? { Fin.shared.json(clave, Datos.self) }
    static func guardar(_ d: Datos?) { Fin.shared.guardarJSON(clave, d) }
    static func impacto(_ xs: [Accion]) -> Double { xs.filter { $0.k.hasPrefix("f_") }.reduce(0) { $0 + $1.mm } }
    static func hechas(_ d: Datos) -> Int { d.acciones.filter { d.h?[$0.id] == true }.count }
    static func dia(_ d: Datos) -> Int {
        guard let i = Fecha.de(d.inicio) else { return 1 }
        return min(90, max(1, (Fecha.cal.dateComponents([.day], from: Fecha.cal.startOfDay(for: i), to: Fecha.cal.startOfDay(for: Date())).day ?? 0) + 1))
    }
    static func fecha(_ inicio: String, _ e: Int) -> Date { Fecha.cal.date(byAdding: .day, value: 30 * e, to: Fecha.de(inicio) ?? Date()) ?? Date() }

    static func armar(_ a: Almacen) -> [Accion] {
        let f = Fugas.de(), s = SaludFin.de(a, anio: nil), todos = Libro.todos(), deudas = Deudas.hoy(todos)
        let ingMes = f.ingMes, fijos = s.det.map { $0.meses > 0 ? $0.fijos / $0.meses : 0 } ?? 0
        let fondo = s.indicadores.first { $0.clave == "fondo" }?.valor
        let vivas = deudas.filter { $0.actual > 0 }, plan = Deudas.planFin(deudas, metodo: Deudas.metodo, extra: Deudas.extra)
        var out: [Accion] = []
        func add(_ e: Int, _ k: String, n: String = "", c: String = "", m: Double = 0, x: Double = 0, y: Double = 0) {
            out.append(Accion(id: "\(e):\(k):\(n.isEmpty ? c : n)", e: e, k: k, n: n.isEmpty ? nil : n, c: c.isEmpty ? nil : c, m: m == 0 ? nil : m, x: x == 0 ? nil : x, y: y == 0 ? nil : y))
        }
        // Etapa 1: estabilizar
        for h in f.hallazgos.filter({ !$0.unaVez && !$0.aparte }).prefix(3) {
            add(1, "f_" + h.tipo.rawValue, n: [.interes, .suscripcion, .recurrente].contains(h.tipo) ? h.nombre : "", c: h.cat, m: h.mensual.rounded(), x: h.tipo == .tope ? h.ref.rounded() : 0)
        }
        let dup = f.hallazgos.filter(\.unaVez)
        if !dup.isEmpty { add(1, "dup", m: dup.reduce(0) { $0 + $1.mensual }.rounded(), x: Double(dup.count)) }
        if !Bolsos.topes().keys.contains(where: { $0.hasPrefix("gas:") }) { add(1, "topes") }
        // Etapa 2: fortalecer, con lo que se recupera
        let rec = out.filter { $0.k.hasPrefix("f_") }.reduce(0) { $0 + $1.mm }
        var paraFondo = 0.0
        if fondo == nil || fondo! < 1 {
            paraFondo = rec > 0 ? (rec / Double(vivas.isEmpty ? 1 : 2)).rounded() : (ingMes * 0.05).rounded()
            if paraFondo > 0 { add(2, "fondo1", m: paraFondo, x: fijos.rounded()) }
        }
        if !vivas.isEmpty {
            if let pm = plan.meses {
                let mas = max(0, rec - paraFondo)
                if mas > 0 {
                    let con = Deudas.planFin(deudas, metodo: Deudas.metodo, extra: Deudas.extra + mas)
                    let foco = vivas.min { (plan.fin[$0.deuda.id] ?? .max) < (plan.fin[$1.deuda.id] ?? .max) }!
                    add(2, "abono", n: foco.deuda.nombre, m: mas, x: con.meses.map { Double(max(0, pm - $0)) } ?? 0, y: max(0, plan.interes - con.interes).rounded())
                }
            } else { add(2, "reneg") }
        }
        // Etapa 3: crecer
        let pct = Bolsos.pctPagate
        if ingMes > 0 { add(3, "pagate", m: (ingMes * Double(pct) / 100).rounded(), x: Double(pct)) }
        if let fo = fondo, fo >= 3, vivas.isEmpty { add(3, "invertir", m: max(rec, ingMes * 0.05).rounded()) }
        else if fijos > 0 { add(3, "fondo3", x: (fijos * 3).rounded()) }
        add(3, "medir", x: Double(s.isf ?? 0))
        return out
    }

    /// Mi ruta y Brújula: una meta del año (eje Valor) con las acciones como sub-metas y como plan, y una meta por mes.
    static func llevarARuta(_ a: Almacen, _ d: Datos, titulo: String, indicador: String, titulos: [String], meses: [String]) {
        let id = Plan.nuevoId(), k = String(id), anio = Fecha.anio
        Plan.guardarMetaAnio(a, clave: k, campos: ["anio": .entero(Int64(anio)), "titulo": .texto(titulo), "subMetas": .texto(titulos.prefix(8).joined(separator: "\n")),
            "prioridad": .texto("A"), "estado": .texto("INICIADA"), "proximaAccion": .texto(titulos.first ?? ""), "eje": .texto("VAL"), "indicador": .texto(indicador)])
        PlanAccion.escribir(a, PlanRef(general: false, num: id, titulo: titulo), zip(titulos, d.acciones).map { PasoPlan(t: $0, h: d.h?[$1.id] == true) })
        let base = Fecha.cal.date(from: Fecha.cal.dateComponents([.year, .month], from: Date())) ?? Date()
        for (i, t) in meses.enumerated() {
            let f = Fecha.cal.date(byAdding: .month, value: i, to: base) ?? base, c = Fecha.cal.dateComponents([.year, .month], from: f)
            Plan.guardarMetaMes(a, clave: String(id + 1 + Int64(i)), anio: c.year ?? anio, mes: c.month ?? 1, texto: t, metaAnual: k, objetivo: 20)
        }
        var n = d; n.ruta = Ruta(meta: id); guardar(n)
    }
    /// Marca una acción y, si el plan ya está en Mi ruta, su paso del plan de la meta.
    static func alternar(_ a: Almacen, _ d: Datos, _ id: String, titulos: [String]) {
        var n = d, h = d.h ?? [:]
        if h[id] == true { h[id] = nil } else { h[id] = true }
        n.h = h; guardar(n)
        if let m = n.ruta?.meta { PlanAccion.escribir(a, PlanRef(general: false, num: m, titulo: ""), zip(titulos, n.acciones).map { PasoPlan(t: $0, h: h[$1.id] == true) }) }
    }
}
