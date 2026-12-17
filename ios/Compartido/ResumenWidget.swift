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
