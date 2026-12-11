import SwiftUI

/// Las vistas del motor transversal de fases (Tvt.swift), igual que la web y Android: el panel de fase de un ámbito
/// (proyecto de Mi ruta o expedición del año) y la jornada del senderista en Mi día.
@MainActor
func nombreFaseTvt(_ i: Int) -> String { L("ff_n_" + FasesFin.codigos[min(6, max(0, i))]) }

/// Qué significa cada fase en cada nivel ("brujula", "ruta" o "dia").
func queTvt(_ nivel: String, _ i: Int) -> String {
    L("tvt_q" + (nivel == "brujula" ? "b" : nivel == "ruta" ? "r" : "d") + String(min(6, max(0, i)) + 1))
}

private func textoEv(_ e: Tvt.Ev) -> String {
    ["m4_ok", "y2", "y3", "y3_no", "y4_ok", "y5_ok"].contains(e.t) ? L("tvt_" + e.t, e.n) : L("tvt_" + e.t)
}

/// Las 7 fases en una línea: hechas, la de ahora (más larga) y el resto.
struct LineaTvt: View {
    let e: Tvt.Estado
    var body: some View {
        HStack(spacing: 3) {
            ForEach(0..<7, id: \.self) { i in
                let c = Tema.fase(i)
                Capsule().fill(e.ev[i].ok || i == e.actual ? c : .clear)
                    .overlay(Capsule().stroke(c, lineWidth: 1))
                    .frame(width: i == e.actual ? 18 : 8, height: 8)
            }
        }
        .accessibilityHidden(true)
    }
}

/// El panel de fase: la fase de ahora, las 7 con su evidencia, confirmar o elegir otra (también volver atrás),
/// aprendizajes y mantenimiento (y obstáculos y próxima acción en la expedición) y el historial.
struct PanelTvt: View {
    @Environment(Almacen.self) private var a
    let amb: String
    let ev: @MainActor (Tvt.Datos) -> [Tvt.Ev]
    let nivel: String
    let titulo: String
    var extra = false
    @State private var abierto = false
    var body: some View {
        let d = Tvt.leer(a.respuesta(Tvt.clave(amb))), e = Tvt.estado(ev(d), d), color = Tema.fase(e.actual)
        VStack(alignment: .leading, spacing: 10) {
            Button { withAnimation(.easeOut(duration: 0.2)) { abierto.toggle() } } label: {
                HStack(alignment: .center) {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(titulo).font(.caption).foregroundStyle(Tema.tintaSuave)
                        Text(L("tvt_fase_de", e.actual + 1, nombreFaseTvt(e.actual))).font(.subheadline.bold()).foregroundStyle(color)
                        Text(queTvt(nivel, e.actual)).font(.caption).foregroundStyle(Tema.tinta)
                        LineaTvt(e: e).padding(.top, 3)
                    }
                    Spacer()
                    Image(systemName: abierto ? "chevron.up" : "chevron.down").foregroundStyle(color)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if abierto {
                ForEach(0..<7, id: \.self) { i in
                    let c = Tema.fase(i), ok = e.ev[i].ok
                    HStack(alignment: .top, spacing: 10) {
                        ZStack {
                            Circle().fill(ok ? c : .clear).overlay(Circle().stroke(c, lineWidth: 1.5))
                            if ok { Image(systemName: "checkmark").font(.caption2.bold()).foregroundStyle(Tema.hoja) }
                            else { Text("\(i + 1)").font(.caption2.bold()).foregroundStyle(c) }
                        }
                        .frame(width: 24, height: 24)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(nombreFaseTvt(i)).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tinta)
                            Text(queTvt(nivel, i)).font(.caption).foregroundStyle(Tema.tintaSuave)
                            Text(textoEv(e.ev[i])).font(.caption).foregroundStyle(ok ? c : Tema.tintaSuave)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(6)
                    .background(i == e.actual ? c.opacity(0.10) : .clear, in: RoundedRectangle(cornerRadius: 10))
                }
                Text(!e.confirmada ? L("tvt_sugerida") : e.sugerida == e.actual ? L("tvt_confirmada") : L("tvt_elegida", nombreFaseTvt(e.sugerida)))
                    .font(.caption).foregroundStyle(Tema.tintaSuave)
                Picker(L("tvt_mi_fase"), selection: Binding(get: { e.actual }, set: { poner(d, $0) })) {
                    ForEach(0..<7, id: \.self) { i in Text("\(i + 1). " + nombreFaseTvt(i)).tag(i) }
                }
                .pickerStyle(.menu).tint(color)
                if !e.confirmada {
                    Button(L("tvt_confirmar", nombreFaseTvt(e.sugerida))) { poner(d, e.sugerida) }.buttonStyle(.borderedProminent).tint(color)
                } else if e.sugerida != e.actual {
                    Button(L("tvt_usar_sug")) { poner(d, nil) }.buttonStyle(.bordered)
                }
                if extra {
                    campo(L("tvt_obst"), d.o) { var n = d; n.o = $0; guardar(n) }
                    campo(L("tvt_prox"), d.x) { var n = d; n.x = $0; guardar(n) }
                }
                campo(L("tvt_apr"), d.a) { var n = d; n.a = $0; guardar(n) }
                campo(L("tvt_mant"), d.mt) { var n = d; n.mt = $0; guardar(n) }
                if !d.h.isEmpty {
                    Text(L("tvt_recorrido", d.h.map { "\(nombreFaseTvt($0.f)) (\(corta($0.d)))" }.joined(separator: " → ")))
                        .font(.caption2).foregroundStyle(Tema.tintaSuave)
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(color.opacity(0.07), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(color.opacity(0.35), lineWidth: 1))
    }
    private func campo(_ t: String, _ v: String, _ g: @escaping (String) -> Void) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(t).font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
            CampoGuardado(titulo: t, valor: v, lineas: 2...6) { g($0.trimmingCharacters(in: .whitespacesAndNewlines)) }
                .padding(8).background(Tema.hoja, in: RoundedRectangle(cornerRadius: 10))
        }
    }
    private func guardar(_ d: Tvt.Datos) { a.responder(Tvt.wb, Tvt.clave(amb), Tvt.escribir(d)) }
    private func poner(_ d: Tvt.Datos, _ f: Int?) { guardar(Tvt.poner(d, f, hoy: Fecha.iso())) }
    private func corta(_ iso: String) -> String {
        let p = DateFormatter(); p.dateFormat = "yyyy-MM-dd"; p.locale = Locale(identifier: "en_US_POSIX")
        guard let f = p.date(from: iso) else { return iso }
        let s = DateFormatter(); s.setLocalizedDateFormatFromTemplate("dMMM"); return s.string(from: f)
    }
}

/// Mi día: la jornada del senderista en tres momentos (Apertura, Ejecución y Cierre) con sus 7 fases.
struct JornadaTvt: View {
    let e: Tvt.Estado
    var body: some View {
        let ahora = Tvt.momento(e.actual), nombres = [L("tvt_apertura"), L("tvt_ejecucion"), L("tvt_cierre")]
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 8) {
                ForEach(0..<3, id: \.self) { k in
                    let fs = Tvt.momentos[k], c = Tema.fase(k == ahora ? e.actual : fs[0])
                    VStack(spacing: 4) {
                        Text(nombres[k]).font(.caption.weight(k == ahora ? .bold : .regular)).foregroundStyle(Tema.tinta)
                        HStack(spacing: 3) {
                            ForEach(fs, id: \.self) { i in
                                let ci = Tema.fase(i)
                                Capsule().fill(e.ev[i].ok || i == e.actual ? ci : .clear).overlay(Capsule().stroke(ci, lineWidth: 1))
                                    .frame(width: i == e.actual ? 16 : 8, height: 8)
                            }
                        }
                    }
                    .padding(8).frame(maxWidth: .infinity)
                    .background(k == ahora ? c.opacity(0.12) : .clear, in: RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(k == ahora ? c : Tema.linea, lineWidth: 1))
                }
            }
            Text(nombreFaseTvt(e.actual) + ": " + queTvt("dia", e.actual)).font(.caption).foregroundStyle(Tema.tintaSuave)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(L("tvt_jornada") + ": " + L("tvt_fase_de", e.actual + 1, nombreFaseTvt(e.actual)))
    }
}
