import Foundation
import AppIntents
import WidgetKit

/// Un hábito tal como lo ve el widget «Marcar el día».
struct HabitoWidget: Codable, Hashable { var id: String; var t: String; var h: Bool }

/// Lo que la app le deja al widget (en el grupo compartido): sin datos privados de finanzas.
struct ResumenWidget: Codable {
    var hechos: Int
    var total: Int
    var cumbre: String
    var siguiente: String      // el próximo hábito que falta
    var fecha: String          // aaaa-mm-dd: si no es hoy, el widget muestra 0
    /// Los hábitos de hoy (para marcarlos desde el widget «Marcar el día»).
    var habitos: [HabitoWidget]? = nil
    /// Lo que vence más pronto (la cumbre, una meta o una sub-meta) y cuándo (aaaa-mm-dd).
    var vence: String? = nil
    var venceFecha: String? = nil
    /// «Mi Brújula»: la cumbre y sus metas (campamentos) con sus sub-metas escritas.
    var cumbreBrujula: String? = nil
    var metasBrujula: [MetaWidget]? = nil
    /// «Ascenso financiero»: lo del mes (nil si las finanzas tienen PIN o cifrado: nunca salen en la pantalla de inicio).
    var finMes: FinWidget? = nil
    var finProtegido: Bool? = nil

    static let grupo = "group.com.rutaalacima.app"
    static func leer() -> ResumenWidget? {
        guard let d = UserDefaults(suiteName: grupo)?.data(forKey: "resumen") else { return nil }
        return try? JSONDecoder().decode(ResumenWidget.self, from: d)
    }
    func guardar() { if let d = try? JSONEncoder().encode(self) { UserDefaults(suiteName: ResumenWidget.grupo)?.set(d, forKey: "resumen") } }

    /// Hoy en el calendario del teléfono (aaaa-mm-dd).
    static func hoy() -> String {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: Date())
        return String(format: "%04d-%02d-%02d", c.year ?? 2026, c.month ?? 1, c.day ?? 1)
    }
    /// Los hábitos de hoy (si el resumen es de otro día, todos sin marcar).
    var habitosDeHoy: [HabitoWidget] {
        let l = habitos ?? []
        return fecha == ResumenWidget.hoy() ? l : l.map { HabitoWidget(id: $0.id, t: $0.t, h: false) }
    }
    /// Días que faltan para lo que vence (nil si no hay o ya pasó).
    var diasParaVencer: Int? {
        guard let v = venceFecha, v.count == 10 else { return nil }
        let p = v.split(separator: "-").compactMap { Int($0) }
        guard p.count == 3, let fin = Calendar.current.date(from: DateComponents(year: p[0], month: p[1], day: p[2])) else { return nil }
        let n = Calendar.current.dateComponents([.day], from: Calendar.current.startOfDay(for: Date()), to: fin).day ?? -1
        return n >= 0 ? n : nil
    }
}

/// Una sub-meta en el widget: su paso (0…7), texto, jornadas que lleva y las que pide, si ya tiene la de hoy y si está ganada.
struct SubMetaWidget: Codable, Hashable { var p: Int; var t: String; var j: Int; var req: Int; var hoy: Bool; var g: Bool }
/// Una meta del año (un campamento de la Brújula) con sus sub-metas.
struct MetaWidget: Codable, Hashable {
    var clave: String; var t: String; var subs: [SubMetaWidget]
    var ganadas: Int { subs.filter(\.g).count }
}
/// Lo que va del mes en el Ascenso financiero, ya con su moneda.
struct FinWidget: Codable, Hashable {
    var ing: Double, gas: Double, aho: Double, inv: Double, gen: Double
    var moneda: String
    var libre: Double { ing - gas - aho - inv - gen }
    func texto(_ v: Double) -> String {
        let f = NumberFormatter(); f.numberStyle = .currency; f.currencyCode = moneda; f.locale = .current
        f.maximumFractionDigits = ["COP", "CLP", "PYG", "JPY", "KRW", "VES"].contains(moneda) ? 0 : 2
        return f.string(from: NSNumber(value: v)) ?? String(v)
    }
}

/// Lo que eligió la persona en los widgets: la meta que se ve y hasta cuándo se ven las cifras.
enum EstadoWidget {
    static var defaults: UserDefaults? { UserDefaults(suiteName: ResumenWidget.grupo) }
    static var meta: Int { get { defaults?.integer(forKey: "brujulaMeta") ?? 0 } set { defaults?.set(newValue, forKey: "brujulaMeta") } }
    static var verPlataHasta: Date {
        get { Date(timeIntervalSince1970: defaults?.double(forKey: "verPlataHasta") ?? 0) }
        set { defaults?.set(newValue.timeIntervalSince1970, forKey: "verPlataHasta") }
    }
    static let segundosPlata: TimeInterval = 30
}

/// Lo marcado desde el widget mientras la app está cerrada: «aaaa-mm-dd|id» → marcado. La app lo aplica al abrir
/// (y entonces se sincroniza con la web y Android).
enum PendientesWidget {
    static let clave = "marcadosWidget"
    static func leer() -> [String: Bool] { (UserDefaults(suiteName: ResumenWidget.grupo)?.dictionary(forKey: clave) as? [String: Bool]) ?? [:] }
    static func poner(_ fecha: String, _ id: String, _ marcado: Bool) {
        var m = leer(); m["\(fecha)|\(id)"] = marcado
        UserDefaults(suiteName: ResumenWidget.grupo)?.set(m, forKey: clave)
    }
    static func limpiar() { UserDefaults(suiteName: ResumenWidget.grupo)?.removeObject(forKey: clave) }
}

/// Marcar un hábito desde el widget, sin abrir la app.
struct MarcarHabitoIntent: AppIntent {
    static var title: LocalizedStringResource = "widget_dia_nombre"
    static var isDiscoverable = false
    @Parameter(title: "id") var id: String
    init() {}
    init(id: String) { self.id = id }
    func perform() async throws -> some IntentResult {
        guard var r = ResumenWidget.leer() else { return .result() }
        let hoy = ResumenWidget.hoy()
        var l = r.habitosDeHoy
        guard let i = l.firstIndex(where: { $0.id == id }) else { return .result() }
        l[i].h.toggle()
        r.habitos = l; r.fecha = hoy
        r.hechos = l.filter(\.h).count; r.total = l.count
        r.siguiente = l.first { !$0.h }?.t ?? ""
        r.guardar()
        PendientesWidget.poner(hoy, id, l[i].h)
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}

/// Sumar (o quitar) la jornada de hoy en una sub-meta, desde «Mi Brújula». La app la aplica al abrir, igual que los hábitos.
struct JornadaIntent: AppIntent {
    static var title: LocalizedStringResource = "widget_br_sumar"
    static var isDiscoverable = false
    @Parameter(title: "meta") var clave: String
    @Parameter(title: "paso") var p: Int
    init() {}
    init(clave: String, p: Int) { self.clave = clave; self.p = p }
    func perform() async throws -> some IntentResult {
        guard var r = ResumenWidget.leer(), var metas = r.metasBrujula,
              let i = metas.firstIndex(where: { $0.clave == clave }), let k = metas[i].subs.firstIndex(where: { $0.p == p }) else { return .result() }
        // Si el resumen es de otro día, ninguna sub-meta tiene aún la jornada de hoy
        if r.fecha != ResumenWidget.hoy() { for a in metas.indices { for b in metas[a].subs.indices { metas[a].subs[b].hoy = false } } }
        var x = metas[i].subs[k]
        if x.g && !x.hoy { return .result() }
        x.hoy.toggle()
        x.j = max(0, x.j + (x.hoy ? 1 : -1))
        x.g = x.j >= x.req
        metas[i].subs[k] = x
        r.metasBrujula = metas; r.guardar()
        PendientesWidget.poner("j", "\(ResumenWidget.hoy())|\(clave)|\(p)", x.hoy)
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}

/// ‹ › en «Mi Brújula»: cambiar de meta.
struct MoverMetaIntent: AppIntent {
    static var title: LocalizedStringResource = "widget_siguiente"
    static var isDiscoverable = false
    @Parameter(title: "d") var d: Int
    init() {}
    init(d: Int) { self.d = d }
    func perform() async throws -> some IntentResult {
        EstadoWidget.meta = EstadoWidget.meta + d
        WidgetCenter.shared.reloadTimelines(ofKind: "MiBrujula")
        return .result()
    }
}

/// El ojo del «Ascenso financiero»: muestra las cifras 30 segundos (o las oculta ya).
struct VerPlataIntent: AppIntent {
    static var title: LocalizedStringResource = "widget_fin_ver"
    static var isDiscoverable = false
    init() {}
    func perform() async throws -> some IntentResult {
        EstadoWidget.verPlataHasta = EstadoWidget.verPlataHasta > Date() ? .distantPast : Date().addingTimeInterval(EstadoWidget.segundosPlata)
        WidgetCenter.shared.reloadTimelines(ofKind: "AscensoFin")
        return .result()
    }
}
