import Foundation

/// Reserva del año: lo que ya sabes que viene (igual que la web, RESERVA_CATS y mensualReserva en 63-bolsos.js, y Android, Reserva.kt).
/// Cada gasto previsto tiene cuánto cuesta, cada cuánto se paga y lo que ya lleva apartado. La cuota del mes es lo que falta
/// (contado con lo que había al empezar el mes) dividido entre los meses que quedan hasta el pago, contando este. Sin IA.
@MainActor
enum Reserva {
    /// Una categoría: su clave, su ícono (Material), el bolsillo de gasto donde se anota el pago y cada cuánto se paga cada concepto común.
    struct Cat { let k: String; let icono: String; let gasto: String; let cadas: [Int] }
    static let cats: [Cat] = [
        Cat(k: "vehiculo", icono: "directions_car", gasto: "transporte", cadas: [12, 12, 12, 12, 6]),
        Cat(k: "casa", icono: "home", gasto: "hogar", cadas: [12, 12, 12, 12]),
        Cat(k: "educacion", icono: "school", gasto: "educacion", cadas: [6, 12, 12]),
        Cat(k: "salud", icono: "medical_services", gasto: "salud", cadas: [6, 12, 12, 12]),
        Cat(k: "impuestos", icono: "account_balance", gasto: "otro", cadas: [12, 12, 12, 12]),
        Cat(k: "fechas", icono: "celebration", gasto: "familia", cadas: [12, 12, 12, 12]),
        Cat(k: "vacaciones", icono: "flight", gasto: "diversion", cadas: [12, 12]),
        Cat(k: "mascotas", icono: "pets", gasto: "familia", cadas: [12, 3]),
        Cat(k: "tecnologia", icono: "phone_iphone", gasto: "compras", cadas: [12, 12, 12]),
        Cat(k: "suscripciones", icono: "subscriptions", gasto: "suscripciones", cadas: [12, 12, 12]),
        Cat(k: "imprevistos", icono: "savings", gasto: "otro", cadas: [0, 0]),
    ]
    static let cadas = [12, 6, 3, 1, 0]
    static func cat(_ k: String) -> Cat { cats.first { $0.k == k } ?? cats[cats.count - 1] }

    /// La categoría de un gasto viejo (sin categoría), por su nombre.
    static func catPorNombre(_ n: String) -> String {
        let t = n.lowercased()
        func hay(_ p: String) -> Bool { t.range(of: p, options: .regularExpression) != nil }
        if hay("soat|tecno|carro|moto|veh|llanta") { return "vehiculo" }
        if hay("predial|casa|hogar|arriendo|administra") { return "casa" }
        if hay("matr|colegio|universidad|semestre|útiles|utiles") { return "educacion" }
        if hay("salud|odonto|lentes|prepagada") { return "salud" }
        if hay("renta|impuesto|pasaporte|licencia") { return "impuestos" }
        if hay("navidad|regalo|cumple") { return "fechas" }
        if hay("vacacion|viaje") { return "vacaciones" }
        return "imprevistos"
    }
    static func ym(_ hoy: Date = Date()) -> String { let c = Fecha.cal.dateComponents([.year, .month], from: hoy); return String(format: "%04d-%02d", c.year ?? 0, c.month ?? 1) }
    private static func mesDe(_ hoy: Date) -> Int { Fecha.cal.component(.month, from: hoy) }
    /// Meses que faltan para el próximo pago (0 = este mes); nil si es sin fecha.
    static func falta(_ x: Bolsos.Anual, _ hoy: Date = Date()) -> Int? {
        if x.cadaM == 0 { return nil }
        let pagado = x.pg == ym(hoy), mesHoy = mesDe(hoy)
        for k in (pagado ? 1 : 0)...12 {
            let mm = (mesHoy - 1 + k) % 12 + 1
            if ((mm - x.mes) % x.cadaM + x.cadaM) % x.cadaM == 0 { return k }
        }
        return 12
    }
    /// El mes del próximo pago (1–12), o nil si es sin fecha.
    static func mesPago(_ x: Bolsos.Anual, _ hoy: Date = Date()) -> Int? { falta(x, hoy).map { (mesDe(hoy) - 1 + $0) % 12 + 1 } }
    /// Lo ya apartado este mes.
    static func esteMes(_ x: Bolsos.Anual, _ hoy: Date = Date()) -> Double { x.mm == ym(hoy) ? (x.mv ?? 0) : 0 }
    /// La cuota de este mes para tenerlo completo cuando llegue.
    static func mensual(_ x: Bolsos.Anual, _ hoy: Date = Date()) -> Double {
        let resta = max(0, x.m - (x.apartado - esteMes(x, hoy))); if resta <= 0 { return 0 }
        if (x.ap ?? 0) > 0 { return min(x.ap ?? 0, resta) }
        if x.cadaM == 0 { return min(resta, x.m / 12) }
        let f = falta(x, hoy) ?? 0
        return resta / Double(max(1, x.pg == ym(hoy) ? f : f + 1))
    }
    static func cuota(_ l: [Bolsos.Anual], _ hoy: Date = Date()) -> Double { (l.reduce(0) { $0 + mensual($1, hoy) } * 100).rounded() / 100 }
    /// Apartar (suma a lo apartado y a lo de este mes) o pagar (resta de lo apartado; el próximo pago se cuenta desde este mes).
    static func mover(_ x: Bolsos.Anual, _ monto: Double, pagar: Bool, _ hoy: Date = Date()) -> Bolsos.Anual {
        var y = x
        if pagar {
            y.ah = max(0, x.apartado - monto); y.pg = ym(hoy); y.mm = nil; y.mv = nil
            if x.cadaM > 0 { y.m = (monto * 100).rounded() / 100; y.mes = mesDe(hoy) }
        } else { y.ah = x.apartado + monto; y.mm = ym(hoy); y.mv = esteMes(x, hoy) + monto }
        return y
    }
    /// Un ahorro anotado en el día para un gasto previsto suma a lo apartado (igual que reservaAbono en la web).
    static func abono(_ id: String, _ m: Double, fecha: String) {
        let l = Bolsos.anuales(); guard let x = l.first(where: { $0.id == id }) else { return }
        var y = x
        if String(fecha.prefix(7)) == ym() { y = mover(x, m, pagar: false) } else { y.ah = x.apartado + m }
        Bolsos.guardarAnuales(l.map { $0.id == id ? y : $0 })
    }
    /// Anota hoy el ahorro (apartar) o el gasto (pagar) en el libro y guarda el gasto previsto.
    static func anotar(_ x: Bolsos.Anual, _ monto: Double, pagar: Bool) {
        let f = Fecha.iso(), c = cat(x.ca ?? "")
        let d: Doc = ["id": .texto("i" + String(Int(Date().timeIntervalSince1970 * 1000), radix: 36)), "t": .texto(pagar ? "gas" : "aho"), "m": .numero((monto * 100).rounded() / 100),
                      "c": .texto(pagar ? c.gasto : "reserva"), "n": .texto(L(pagar ? "pv_mov_pg" : "pv_mov_ap", x.n)), "pv": .texto(x.id)]
        Movs.guardar(f, Movs.guardados(f) + [Mov(d: d)])
        let y = mover(x, monto, pagar: pagar)
        Bolsos.guardarAnuales(Bolsos.anuales().map { $0.id == x.id ? y : $0 })
    }
}
