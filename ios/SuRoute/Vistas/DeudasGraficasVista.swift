import SwiftUI
import Charts

/// Salir de deudas: las gráficas (igual que la web, 70b-deudas-graf.js, y Android, DeudasGraficas.kt).
/// El color de cada deuda sigue a la deuda (su lugar en la lista), nunca a su orden de pago.
@MainActor
enum DeudaColor {
    static func de(_ l: [Deudas.Hoy], _ id: String) -> Color {
        let i = max(0, l.firstIndex { $0.deuda.id == id } ?? 0)
        return Tema.fase([4, 0, 3, 5, 2, 1][i % 6])
    }
    static func mes(_ k: Int) -> String {
        let f = Fecha.cal.date(byAdding: .month, value: k, to: Date()) ?? Date()
        return f.formatted(.dateTime.month(.wide).year())
    }
}

/// Tu salida: la dona con lo que debes de cada deuda y cuatro cifras.
struct HeroDeudasVista: View {
    let l: [Deudas.Hoy]
    let plan: Deudas.PlanSerie, base: Deudas.PlanSerie
    var body: some View {
        let vivas = l.filter { $0.actual > 0 }.sorted { $0.actual > $1.actual }
        let total = vivas.reduce(0) { $0 + $1.actual }, pagado = l.reduce(0) { $0 + $1.pagado }
        let camino = pagado + total > 0 ? pagado / (pagado + total) : 0
        let alMes = vivas.reduce(0) { $0 + (plan.pago1[$1.deuda.id] ?? 0) }, minimos = vivas.reduce(0) { $0 + $1.deuda.minimo }
        let ahorro: Double? = plan.meses != nil && base.meses != nil ? max(0, base.interes - plan.interes) : nil
        VStack(alignment: .leading, spacing: 14) {
            Text(L("dh_salida")).font(.headline)
            HStack(spacing: 16) {
                Chart(vivas, id: \.deuda.id) { x in
                    SectorMark(angle: .value(x.deuda.nombre, x.actual), innerRadius: .ratio(0.72), angularInset: vivas.count > 1 ? 1.5 : 0)
                        .foregroundStyle(DeudaColor.de(l, x.deuda.id))
                }
                .chartLegend(.hidden)
                .frame(width: 128, height: 128)
                .overlay {
                    VStack(spacing: 1) {
                        Text(L("cu_debes_hoy")).font(.caption2).foregroundStyle(Tema.tintaSuave)
                        Text(TopesMes.corta(total)).font(.title3.weight(.semibold).monospacedDigit())
                        Text(L("dh_n_deudas", vivas.count)).font(.caption2).foregroundStyle(Tema.tintaSuave)
                    }
                }
                .accessibilityElement(children: .ignore).accessibilityLabel(L("cu_debes_hoy") + " " + Plata.texto(total))
                VStack(alignment: .leading, spacing: 7) {
                    ForEach(vivas, id: \.deuda.id) { x in
                        HStack(alignment: .firstTextBaseline, spacing: 8) {
                            RoundedRectangle(cornerRadius: 3).fill(DeudaColor.de(l, x.deuda.id)).frame(width: 10, height: 10)
                            VStack(alignment: .leading, spacing: 0) {
                                Text(x.deuda.nombre).font(.footnote).lineLimit(1)
                                Text("\(Plata.texto(x.actual)) · \(Int((x.actual / total * 100).rounded())) %").font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                    }
                }
            }
            Grid(horizontalSpacing: 8, verticalSpacing: 8) {
                GridRow {
                    kpi("checkmark.circle.fill", L("cu_ya_pagaste"), Plata.texto(pagado), L("dh_camino", "\(Int((camino * 100).rounded())) %"), progreso: camino)
                    kpi("flag.fill", L("cu_libre_de_deudas"), plan.meses.map { DeudaColor.mes($0) } ?? "—", plan.meses.map { L("dh_en", L("cu_meses_x", "\($0)")) } ?? L("cu_no_baja_corto"))
                }
                GridRow {
                    kpi("dollarsign.circle.fill", L("dh_pagas_mes"), Plata.texto(alMes.rounded()), alMes - minimos > 0.5 ? L("dh_min_extra", TopesMes.corta(minimos), TopesMes.corta(alMes - minimos)) : L("dh_solo_min"))
                    kpi("chart.line.uptrend.xyaxis", L("dh_ahorras"), ahorro.map { Plata.texto($0.rounded()) } ?? "—",
                        ahorro != nil ? L("dh_ahorras_d", L("cu_meses_x", "\((base.meses ?? 0) - (plan.meses ?? 0))")) : L("dh_nunca"))
                }
            }
        }
        .padding(.vertical, 4)
    }
    private func kpi(_ ic: String, _ t: String, _ v: String, _ sub: String, progreso: Double? = nil) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Label(t, systemImage: ic).font(.caption).foregroundStyle(Tema.tintaSuave).lineLimit(1)
            Text(v).font(.headline.monospacedDigit()).lineLimit(1).minimumScaleFactor(0.7)
            if let progreso { ProgressView(value: progreso).tint(Tema.ok) }
            Text(sub).font(.caption2).foregroundStyle(Tema.tintaSuave).fixedSize(horizontal: false, vertical: true)
        }
        .padding(12).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Tema.linea.opacity(0.35), in: RoundedRectangle(cornerRadius: 16))
    }
}

/// Así baja tu deuda: cada deuda apilada con su color frente a solo mínimos (punteada).
/// Al tocar o deslizar sobre la gráfica se ve cuánto debes de cada deuda ese mes.
struct GraficaDeudasApiladaVista: View {
    let l: [Deudas.Hoy]
    let plan: Deudas.PlanSerie, base: Deudas.PlanSerie
    @State private var sel: Int?
    private struct Punto: Identifiable { let id: String; let k: Int; let v: Double; let nombre: String }
    var body: some View {
        let vivas = l.filter { $0.actual > 0 }
        let nP = plan.serie.count, n = max(nP, min(base.serie.count, Int(Double(nP) * 2.2), 120))
        let capas = vivas.sorted { (plan.fin[$0.deuda.id] ?? .max) > (plan.fin[$1.deuda.id] ?? .max) }
        let puntos: [Punto] = capas.flatMap { d in (plan.serieDe[d.deuda.id] ?? []).enumerated().map { Punto(id: d.deuda.id + "-\($0.offset)", k: $0.offset, v: $0.element, nombre: d.deuda.nombre) } }
        let nombres = capas.map(\.deuda.nombre), colores = capas.map { DeudaColor.de(l, $0.deuda.id) }
        VStack(alignment: .leading, spacing: 8) {
            Text(L("cu_asi_baja")).font(.subheadline.weight(.semibold))
            Text(L("dh_de_a_cero", Plata.texto((plan.serie.first ?? 0).rounded()), plan.meses.map { DeudaColor.mes($0) } ?? "—")).font(.caption).foregroundStyle(Tema.tintaSuave)
            Chart {
                ForEach(puntos) { p in
                    AreaMark(x: .value("mes", p.k), y: .value("debe", p.v), stacking: .standard)
                        .foregroundStyle(by: .value("deuda", p.nombre))
                        .interpolationMethod(.monotone)
                }
                ForEach(Array(base.serie.prefix(n).enumerated()), id: \.offset) { k, v in
                    LineMark(x: .value("mes", k), y: .value("debe", v), series: .value("s", "min"))
                        .foregroundStyle(Tema.tintaSuave)
                        .lineStyle(StrokeStyle(lineWidth: 1.5, dash: [5, 5]))
                }
                if let k = sel {
                    RuleMark(x: .value("mes", k)).foregroundStyle(Tema.tinta.opacity(0.6)).lineStyle(StrokeStyle(lineWidth: 1))
                }
            }
            .chartForegroundStyleScale(domain: nombres, range: colores)
            .chartLegend(position: .bottom, alignment: .leading)
            .chartXScale(domain: 0...max(1, n - 1))
            .chartXAxis {
                AxisMarks(values: .stride(by: n > 24 ? 12 : 3)) { v in
                    AxisGridLine().foregroundStyle(Tema.linea.opacity(0.5))
                    AxisValueLabel { if let k = v.as(Int.self) { Text(k == 0 ? L("dh_hoy") : n > 24 ? String(Fecha.cal.component(.year, from: Fecha.cal.date(byAdding: .month, value: k, to: Date()) ?? Date())) : DeudaColor.mes(k)) } }
                }
            }
            .chartYAxis { AxisMarks(position: .leading) { v in AxisGridLine().foregroundStyle(Tema.linea.opacity(0.5)); AxisValueLabel { if let d = v.as(Double.self) { Text(d > 0 ? TopesMes.corta(d) : "0") } } } }
            .chartXSelection(value: $sel)
            .frame(height: 220)
            .accessibilityLabel(L("dh_de_a_cero", Plata.texto((plan.serie.first ?? 0).rounded()), plan.meses.map { DeudaColor.mes($0) } ?? "—"))
            detalle(capas: capas, n: n)
        }
        .padding(.vertical, 4)
    }
    @ViewBuilder private func detalle(capas: [Deudas.Hoy], n: Int) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            if let k = sel.map({ min(max(0, $0), n - 1) }) {
                Text(k == 0 ? L("dh_hoy") : DeudaColor.mes(k)).font(.footnote.weight(.semibold))
                let filas = capas.compactMap { d -> (Deudas.Hoy, Double)? in let v = plan.serieDe[d.deuda.id]?[safe: k] ?? 0; return v > 0.5 ? (d, v) : nil }
                ForEach(filas, id: \.0.deuda.id) { d, v in
                    HStack { RoundedRectangle(cornerRadius: 2).fill(DeudaColor.de(l, d.deuda.id)).frame(width: 8, height: 8); Text(d.deuda.nombre).font(.caption).lineLimit(1); Spacer(); Text(Plata.texto(v.rounded())).font(.caption.monospacedDigit().weight(.semibold)) }
                }
                let tot = filas.reduce(0) { $0 + $1.1 }
                HStack { Text(tot > 0.5 ? L("dh_debes") : L("cu_libre_de_deudas")).font(.caption.weight(.semibold)); Spacer(); if tot > 0.5 { Text(Plata.texto(tot.rounded())).font(.caption.monospacedDigit().weight(.semibold)) } }
                if let b = base.serie[safe: k] { HStack { Text(L("cu_ley_minimos")).font(.caption2).foregroundStyle(Tema.tintaSuave); Spacer(); Text(Plata.texto(b.rounded())).font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave) } }
            } else {
                Text(L("dh_toca")).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        }
        .padding(10).frame(maxWidth: .infinity, alignment: .leading)
        .background(Tema.linea.opacity(0.3), in: RoundedRectangle(cornerRadius: 12))
    }
}

private extension Array {
    subscript(safe i: Int) -> Element? { indices.contains(i) ? self[i] : nil }
}
