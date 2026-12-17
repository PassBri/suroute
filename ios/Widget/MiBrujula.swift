import WidgetKit
import SwiftUI
import AppIntents

private let burdeos = Color(red: 0.42, green: 0.16, blue: 0.10)
private let oro = Color(red: 0.53, green: 0.41, blue: 0.23)
private let oroSuave = Color(red: 0.95, green: 0.92, blue: 0.85)

/// Proveedor de «Ascenso financiero»: si las cifras están a la vista, una segunda entrada las vuelve a ocultar a los 30 s.
struct ProveedorFin: TimelineProvider {
    func placeholder(in context: Context) -> Entrada { Entrada(date: Date(), r: nil) }
    func getSnapshot(in context: Context, completion: @escaping (Entrada) -> Void) { completion(Entrada(date: Date(), r: ResumenWidget.leer())) }
    func getTimeline(in context: Context, completion: @escaping (Timeline<Entrada>) -> Void) {
        let r = ResumenWidget.leer(), hasta = EstadoWidget.verPlataHasta
        var e = [Entrada(date: Date(), r: r)]
        if hasta > Date() { e.append(Entrada(date: hasta.addingTimeInterval(0.5), r: r)) }
        completion(Timeline(entries: e, policy: .after(Calendar.current.startOfDay(for: Date().addingTimeInterval(86400)))))
    }
}

/// «Mi Brújula»: la cumbre y, meta por meta, sus sub-metas con sus jornadas. Un toque suma la jornada de hoy
/// (al juntar las que pide, la sub-meta queda ganada); ‹ › cambian de meta. Igual que el widget de Android.
struct MiBrujula: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "MiBrujula", provider: Proveedor()) { e in
            VistaBrujula(e: e).containerBackground(for: .widget) { Color(UIColor.systemBackground) }
        }
        .configurationDisplayName(String(localized: "widget_br_nombre"))
        .description(String(localized: "widget_br_desc"))
        .supportedFamilies([.systemMedium, .systemLarge])
    }
}

struct VistaBrujula: View {
    @Environment(\.widgetFamily) private var familia
    let e: Entrada
    var body: some View {
        let r = e.r
        let metas = r?.metasBrujula ?? []
        let deHoy = r?.fecha == ResumenWidget.hoy()
        let cupo = familia == .systemLarge ? 6 : 3
        VStack(alignment: .leading, spacing: 6) {
            Link(destination: URL(string: "rutacima://brujula")!) {
                HStack(spacing: 6) {
                    Image(systemName: "safari.fill").foregroundStyle(burdeos)
                    Text(r?.cumbreBrujula?.isEmpty == false ? r!.cumbreBrujula! : String(localized: "ruta_brujula"))
                        .font(.caption.weight(.semibold)).foregroundStyle(oro).lineLimit(1)
                    Spacer(minLength: 4)
                    let total = metas.reduce(0) { $0 + $1.subs.count }
                    if total > 0 { Text("\(metas.reduce(0) { $0 + $1.ganadas })/\(total)").font(.caption.monospacedDigit()).foregroundStyle(.secondary) }
                }
            }
            if metas.isEmpty {
                Spacer(minLength: 0)
                Text(String(localized: "widget_br_vacia")).font(.footnote).foregroundStyle(.secondary)
                Spacer(minLength: 0)
            } else {
                let i = ((EstadoWidget.meta % metas.count) + metas.count) % metas.count
                let m = metas[i]
                HStack(spacing: 4) {
                    if metas.count > 1 { flecha("chevron.left", -1, String(localized: "widget_anterior")) }
                    VStack(alignment: .leading, spacing: 3) {
                        Text(m.t).font(.subheadline.weight(.bold)).lineLimit(1)
                        ProgressView(value: Double(m.ganadas), total: Double(max(1, m.subs.count))).tint(burdeos)
                    }
                    Text("\(m.ganadas)/\(m.subs.count)").font(.caption.weight(.bold).monospacedDigit())
                    if metas.count > 1 { flecha("chevron.right", 1, String(localized: "widget_siguiente")) }
                }
                let orden = m.subs.filter { !$0.g } + m.subs.filter(\.g)
                ForEach(orden.prefix(cupo), id: \.p) { s in fila(m.clave, s, deHoy) }
                Spacer(minLength: 0)
            }
        }
    }

    private func flecha(_ icono: String, _ d: Int, _ nombre: String) -> some View {
        Button(intent: MoverMetaIntent(d: d)) {
            Image(systemName: icono).font(.footnote.weight(.bold)).foregroundStyle(burdeos).frame(width: 28, height: 28)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(nombre)
    }

    @ViewBuilder private func fila(_ clave: String, _ s: SubMetaWidget, _ deHoy: Bool) -> some View {
        let hoy = deHoy && s.hoy
        let marca = s.g ? "checkmark" : hoy ? "circle.fill" : "plus"
        let detalle = s.g ? String(localized: "widget_br_ganada") : "\(min(s.j, s.req))/\(s.req)" + (hoy ? " · " + String(localized: "widget_br_hoy") : "")
        Button(intent: JornadaIntent(clave: clave, p: s.p)) {
            HStack(spacing: 8) {
                Image(systemName: marca).font(.caption2.weight(.bold))
                    .foregroundStyle(s.g ? Color.white : burdeos)
                    .frame(width: 24, height: 24)
                    .background(Circle().fill(s.g ? burdeos : oroSuave))
                Text(s.t).font(.footnote).foregroundStyle(s.g ? .secondary : .primary).lineLimit(1)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text(detalle).font(.caption2.monospacedDigit()).foregroundStyle(hoy || s.g ? burdeos : .secondary).lineLimit(1)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(s.g && !hoy)
    }
}

/// «Ascenso financiero»: lo del mes en ingresos, gastos, ahorro, inversión y Dar (oculto hasta tocar el ojo, 30 s) y un
/// toque para anotar cada uno. Con PIN o cifrado, las cifras nunca salen aquí. Igual que el widget de Android.
struct AscensoFin: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "AscensoFin", provider: ProveedorFin()) { e in
            VistaFin(e: e).containerBackground(for: .widget) { Color(UIColor.systemBackground) }
        }
        .configurationDisplayName(String(localized: "widget_fin_nombre"))
        .description(String(localized: "widget_fin_desc"))
        .supportedFamilies([.systemMedium, .systemLarge])
    }
}

struct VistaFin: View {
    @Environment(\.widgetFamily) private var familia
    let e: Entrada
    private let tipos: [(String, String, Color)] = [
        ("ing", "cu_ing", Color(red: 0.18, green: 0.49, blue: 0.31)),
        ("gas", "cu_gas", Color(red: 0.70, green: 0.15, blue: 0.12)),
        ("aho", "cu_aho", Color(red: 0.12, green: 0.44, blue: 0.55)),
        ("inv", "cu_inv", Color(red: 0.42, green: 0.31, blue: 0.63)),
        ("gen", "cu_gen", Color(red: 0.79, green: 0.54, blue: 0.07)),
    ]
    var body: some View {
        let protegido = e.r?.finProtegido == true
        let m = e.r?.finMes
        let ver = !protegido && m != nil && EstadoWidget.verPlataHasta > e.date
        VStack(alignment: .leading, spacing: familia == .systemLarge ? 8 : 4) {
            HStack {
                Text(String(localized: "cu_titulo")).font(.caption.weight(.semibold)).foregroundStyle(oro).lineLimit(1)
                Spacer()
                if protegido {
                    Link(destination: URL(string: "rutacima://ascenso")!) {
                        Image(systemName: "lock.fill").foregroundStyle(burdeos).frame(width: 32, height: 28)
                    }
                } else {
                    Button(intent: VerPlataIntent()) {
                        Label(String(localized: String.LocalizationValue(ver ? "widget_fin_ocultar" : "widget_fin_ver")), systemImage: ver ? "eye.slash" : "eye")
                            .font(.caption.weight(.semibold)).foregroundStyle(burdeos)
                            .padding(.horizontal, 10).padding(.vertical, 4)
                            .background(Capsule().fill(oroSuave))
                    }
                    .buttonStyle(.plain)
                }
            }
            if protegido { Text(String(localized: "widget_fin_protegido")).font(.caption2).foregroundStyle(.secondary).lineLimit(2) }
            let filas = familia == .systemLarge ? tipos : Array(tipos.prefix(protegido ? 2 : 3))
            ForEach(filas, id: \.0) { t in
                Link(destination: URL(string: "rutacima://anotar/\(t.0)")!) {
                    HStack(spacing: 8) {
                        Circle().fill(t.2).frame(width: 9, height: 9)
                        Text(String(localized: String.LocalizationValue(t.1))).font(.footnote).lineLimit(1)
                        Spacer(minLength: 4)
                        if !protegido { Text(ver ? (m.map { valor($0, t.0) } ?? "") : "•••••").font(.footnote.weight(.medium).monospacedDigit()).lineLimit(1) }
                        Image(systemName: "plus").font(.caption.weight(.bold)).foregroundStyle(burdeos)
                            .frame(width: 26, height: 26).background(Circle().fill(oroSuave))
                    }
                }
            }
            if familia == .systemLarge, !protegido {
                Spacer(minLength: 0)
                HStack {
                    Text(String(localized: "widget_fin_libre")).font(.caption).foregroundStyle(.secondary)
                    Spacer()
                    Text(ver ? (m.map { $0.texto($0.libre) } ?? "") : "•••••").font(.subheadline.weight(.bold).monospacedDigit()).foregroundStyle(burdeos)
                }
            }
            Spacer(minLength: 0)
        }
    }
    private func valor(_ m: FinWidget, _ t: String) -> String {
        switch t { case "ing": return m.texto(m.ing); case "gas": return m.texto(m.gas); case "aho": return m.texto(m.aho); case "inv": return m.texto(m.inv); default: return m.texto(m.gen) }
    }
}
