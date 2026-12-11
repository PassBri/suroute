import Foundation

/// Salir de deudas: comparador de métodos y simulador «¿Y si…?» (igual que la web, web/js/70-deudas-sim.js, y Android).
/// Simular no guarda nada. Lo que la persona paga cada mes no baja: si una deuda se cierra o la cuota nueva es menor,
/// la diferencia pasa a las demás deudas.
@MainActor
enum SimDeudas {
    /// La cuota fija para pagar un saldo en n meses a una tasa E.A.
    static func cuotaPara(_ saldo: Double, _ n: Int, _ ea: Double) -> Double {
        let r = tasaMes(ea); guard n > 0 else { return 0 }
        return r > 0 ? saldo * r / (1 - pow(1 + r, -Double(n))) : saldo / Double(n)
    }
    /// La cuota que se libera en los primeros 12 meses: los mínimos de las deudas que ya terminaste.
    static func libera12(_ fin: [String: Int], _ l: [Deudas.Hoy]) -> Double {
        l.filter { $0.actual > 0 && (fin[$0.deuda.id] ?? .max) <= 12 }.reduce(0) { $0 + $1.deuda.minimo }
    }
    /// Un abono único hoy a una deuda (prima, cesantías…).
    static func abono(_ l: [Deudas.Hoy], metodo: String, extra: Double, id: String, monto: Double) -> (meses: Int?, interes: Double) {
        guard let x = l.first(where: { $0.deuda.id == id }) else { return Deudas.plan(l, metodo: metodo, extra: extra) }
        let abona = min(max(0, monto), x.actual), queda = x.actual - abona
        let nueva = l.map { $0.deuda.id == id ? Deudas.Hoy(deuda: $0.deuda, pagado: $0.pagado + abona) : $0 }
        return Deudas.plan(nueva, metodo: metodo, extra: extra + (queda <= 0.005 ? x.deuda.minimo : 0))
    }
    struct Cartera { let meses: Int?; let interes, cuota, antes, saldo: Double }
    /// Compra de cartera o refinanciación: unir varias deudas en una nueva con otra tasa E.A., plazo y costo de entrada.
    static func cartera(_ l: [Deudas.Hoy], metodo: String, extra: Double, ids: Set<String>, tasa: Double, plazo: Int, costo: Double) -> Cartera {
        let unir = l.filter { ids.contains($0.deuda.id) && $0.actual > 0 }
        let saldo = unir.reduce(0) { $0 + $1.actual } + costo, cuota = cuotaPara(saldo, plazo, tasa), antes = unir.reduce(0) { $0 + $1.deuda.minimo }
        let nueva = Deudas.Hoy(deuda: Deuda(d: ["id": .texto("_cartera"), "saldo": .numero(saldo), "tasa": .numero(tasa), "minimo": .numero(cuota)]), pagado: 0)
        let p = Deudas.plan(l.filter { !ids.contains($0.deuda.id) } + [nueva], metodo: metodo, extra: max(0, extra + antes - cuota))
        return Cartera(meses: p.meses, interes: p.interes, cuota: cuota, antes: antes, saldo: saldo)
    }
}
