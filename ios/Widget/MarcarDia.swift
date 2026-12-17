import WidgetKit
import SwiftUI
import AppIntents

/// Los widgets de SuRoute: «Tu paso de hoy» y «Marcar el día».
@main
struct WidgetsSuRoute: WidgetBundle {
    var body: some Widget {
        PasoDeHoy()
        MarcarDia()
        MiBrujula()
        AscensoFin()
    }
}

/// «Marcar el día»: los hábitos que faltan hoy, para marcarlos con un toque sin abrir la app, y lo que vence más pronto
/// (la cumbre, una meta o una sub-meta). Igual que el widget de Android.
struct MarcarDia: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "MarcarDia", provider: Proveedor()) { e in
            VistaMarcar(e: e).containerBackground(for: .widget) { Color(UIColor.systemBackground) }
        }
        .configurationDisplayName(String(localized: "widget_dia_nombre"))
        .description(String(localized: "widget_dia_desc"))
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}

struct VistaMarcar: View {
    @Environment(\.widgetFamily) private var familia
    let e: Entrada
    private let burdeos = Color(red: 0.42, green: 0.16, blue: 0.10)
    private let oro = Color(red: 0.53, green: 0.41, blue: 0.23)

    private var cupo: Int { familia == .systemLarge ? 7 : familia == .systemMedium ? 3 : 2 }

    var body: some View {
        let todos = e.r?.habitosDeHoy ?? []
        let hechos = todos.filter(\.h).count, total = max(1, todos.count)
        let faltan = Array(todos.filter { !$0.h }.prefix(cupo))
        VStack(alignment: .leading, spacing: familia == .systemSmall ? 4 : 6) {
            HStack(spacing: 6) {
                Image(systemName: "mountain.2.fill").foregroundStyle(burdeos)
                Text(String(localized: "checklist_hoy")).font(.caption.weight(.semibold)).foregroundStyle(oro).lineLimit(1)
                Spacer(minLength: 4)
                Text("\(hechos)/\(todos.count)").font(.caption.weight(.bold).monospacedDigit())
            }
            ProgressView(value: Double(hechos), total: Double(total)).tint(burdeos)
            if todos.isEmpty {
                Spacer(minLength: 0)
                Text(String(localized: "widget_abrir")).font(.caption).foregroundStyle(.secondary)
            } else if faltan.isEmpty {
                Spacer(minLength: 0)
                Label(String(format: String(localized: "widget_dia_completo"), todos.count), systemImage: "checkmark.seal.fill")
                    .font(.subheadline.weight(.semibold)).foregroundStyle(burdeos)
            } else {
                ForEach(faltan, id: \.id) { h in
                    Button(intent: MarcarHabitoIntent(id: h.id)) {
                        HStack(alignment: .firstTextBaseline, spacing: 8) {
                            Image(systemName: "square").foregroundStyle(burdeos)
                            Text(h.t).font(familia == .systemSmall ? .caption : .subheadline).lineLimit(familia == .systemLarge ? 2 : 1)
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
            Spacer(minLength: 0)
            if familia != .systemSmall, let v = e.r?.vence, let n = e.r?.diasParaVencer {
                HStack(spacing: 6) {
                    Image(systemName: "flag.fill").font(.caption2).foregroundStyle(oro)
                    Text(v).font(.caption.weight(.medium)).lineLimit(1)
                    Spacer(minLength: 4)
                    Text(cuando(n)).font(.caption.monospacedDigit()).foregroundStyle(n <= 7 ? burdeos : .secondary).lineLimit(1)
                }
            }
        }
    }

    private func cuando(_ n: Int) -> String {
        if n == 0 { return String(localized: "widget_vence_hoy") }
        if n == 1 { return String(localized: "widget_vence_manana") }
        return String(format: String(localized: "widget_vence_en"), n)
    }
}
