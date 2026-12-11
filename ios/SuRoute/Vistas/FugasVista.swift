import SwiftUI

/// Detector de fugas (igual que la web, web/js/69-fugas.js, y Android): dónde se escapa el dinero, cuánto pesa al mes
/// y al año, y un plan de 30 días con las tres fugas que más pesan.
struct FugasVista: View {
    @Environment(Almacen.self) private var a
    var body: some View {
        let _ = a.version
        let r = Fugas.de()
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Hoja { CintaFasesVista(fase: 1) }
                if r.meses == 0 || r.hallazgos.isEmpty {
                    Hoja { Text(r.meses == 0 ? L("fuga_vacio") : L("fuga_nada", r.meses)).font(.subheadline) }
                } else {
                    let fugas = r.hallazgos.filter { !$0.aparte }, aparte = r.hallazgos.filter(\.aparte), top = Fugas.plan30(r.hallazgos)
                    Hoja {
                        if r.mensual > 0 {
                            HStack(alignment: .top, spacing: 12) {
                                cifra(r.mensual, L("fuga_al_mes"))
                                cifra(r.anual, L("fuga_al_anio"))
                            }
                        } else { Text(L("fuga_sin")).font(.subheadline.weight(.semibold)) }
                        Text(L("fuga_nota", r.meses)).font(.footnote).foregroundStyle(Tema.tintaSuave).padding(.top, 4)
                    }
                    if !fugas.isEmpty {
                        Hoja {
                            Text(L("fuga_encontre")).font(.headline)
                            Text(L("fuga_encontre_ayuda")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                            ForEach(Array(fugas.enumerated()), id: \.element.id) { i, h in
                                if i > 0 { Divider() }
                                fila(h)
                            }
                        }
                    }
                    if !aparte.isEmpty {
                        Hoja {
                            Text(L("fuga_aparte")).font(.headline)
                            Text(L("fuga_aparte_ayuda")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                            ForEach(Array(aparte.enumerated()), id: \.element.id) { i, h in
                                if i > 0 { Divider() }
                                fila(h)
                            }
                            if aparte.contains(where: { $0.tipo == .tope }) {
                                NavigationLink { TopesPlanVista() } label: { Label(L("tpl_programar"), systemImage: "scalemass") }.buttonStyle(.bordered).tint(Tema.burdeos)
                            }
                        }
                    }
                    if !top.isEmpty {
                        Hoja {
                            Text(L("fuga_plan")).font(.headline)
                            ForEach(0...top.count, id: \.self) { i in
                                HStack(alignment: .top, spacing: 12) {
                                    Text(L("fuga_semana", i + 1)).font(.subheadline.bold()).foregroundStyle(Tema.burdeos).frame(width: 84, alignment: .leading)
                                    VStack(alignment: .leading, spacing: 2) {
                                        if i < top.count {
                                            Text(accion(top[i])).font(.subheadline)
                                            Text(L("fuga_recuperas", Plata.texto(top[i].mensual.rounded()))).font(.footnote).foregroundStyle(Tema.tintaSuave)
                                        } else { Text(L("fuga_medir")).font(.subheadline) }
                                    }
                                }.padding(.top, 6)
                            }
                        }
                    }
                }
            }
            .padding(16)
        }
        .fondoPapel()
        .navigationTitle(L("fuga_titulo"))
    }

    private func cifra(_ v: Double, _ et: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(Plata.texto(v.rounded())).font(.title2.weight(.semibold)).foregroundStyle(Tema.burdeos).monospacedDigit()
            Text(et).font(.footnote).foregroundStyle(Tema.tintaSuave)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }

    private func fila(_ h: Fugas.Hallazgo) -> some View {
        HStack(alignment: .top, spacing: 12) {
            // La lista de chequeo: la persona decide qué es fuga (manda sobre la regla)
            Button { Fugas.marcar(h.clave, !h.esFuga) } label: {
                Image(systemName: h.esFuga ? "checkmark.square.fill" : "square").font(.title3).foregroundStyle(h.esFuga ? Tema.burdeos : Tema.tintaSuave).frame(width: 44, height: 44)
            }
            .buttonStyle(.plain).padding(.top, -10).padding(.leading, -10)
            .accessibilityLabel(L("fuga_es")).accessibilityAddTraits(h.esFuga ? .isSelected : [])
            VStack(alignment: .leading, spacing: 2) {
                Text(titulo(h)).font(.subheadline.bold())
                Text(detalle(h)).font(.footnote)
                if !h.aparte { Text([L("fuga_k_" + h.tipo.rawValue), L("fuga_p_" + h.prioridad), L("fuga_c_" + h.confianza)].joined(separator: " · ")).font(.caption).foregroundStyle(Tema.tintaSuave) }
            }
            Spacer(minLength: 8)
            VStack(alignment: .trailing, spacing: 2) {
                Text(Plata.texto(h.mensual.rounded())).font(.subheadline.bold()).monospacedDigit()
                Text(h.unaVez ? L("fuga_una_vez") : L("fuga_x_anio", Plata.texto(h.anual.rounded()))).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        }
        .padding(.vertical, 6)
        .accessibilityElement(children: .combine)
    }

    private func icono(_ t: Fugas.Tipo) -> String {
        switch t {
        case .suscripcion, .recurrente: return "repeat"
        case .hormiga: return "bag"
        case .duplicado: return "doc.on.doc"
        case .alza: return "chart.line.uptrend.xyaxis"
        case .tope: return "gauge.with.needle"
        case .comision: return "doc.text"
        case .interes: return "creditcard"
        case .estilo: return "chart.line.uptrend.xyaxis"
        }
    }
    private func cat(_ c: String) -> String { TipoMov.gas.nombreCat(c) }
    private func nombre(_ h: Fugas.Hallazgo) -> String { h.nombre.isEmpty ? cat(h.cat) : h.nombre }
    private func titulo(_ h: Fugas.Hallazgo) -> String {
        switch h.tipo {
        case .comision: return L("fuga_t_comision")
        case .hormiga: return L("fuga_t_hormiga")
        case .suscripcion, .recurrente: return nombre(h)
        case .duplicado: return L("fuga_t_duplicado", nombre(h))
        case .tope: return L("fuga_t_tope", cat(h.cat))
        case .alza: return L("fuga_t_alza", cat(h.cat))
        case .interes: return L("fuga_t_interes", h.nombre)
        case .estilo: return L("fuga_t_estilo")
        }
    }
    private func detalle(_ h: Fugas.Hallazgo) -> String {
        switch h.tipo {
        case .comision: return L("fuga_d_comision")
        case .hormiga: return L("fuga_d_hormiga", h.veces, Plata.texto(h.ref.rounded()))
        case .suscripcion: return L("fuga_d_suscripcion", h.veces)
        case .recurrente: return L("fuga_d_recurrente", h.veces)
        case .duplicado: return L("fuga_d_duplicado", Fecha.de(h.fecha)?.formatted(date: .long, time: .omitted) ?? h.fecha, h.veces, Plata.texto(h.ref))
        case .tope: return L("fuga_d_tope", Plata.texto(h.ref), Plata.texto(h.ahora.rounded()))
        case .alza: return L("fuga_d_alza", Plata.texto(h.ahora.rounded()), Plata.texto(h.ref.rounded()))
        case .interes: return L("fuga_d_interes", h.tasa.formatted(.number.precision(.fractionLength(0...2))), Plata.texto(h.mensual.rounded()))
        case .estilo: return L("fuga_d_estilo", Plata.texto(h.ahora.rounded()), h.veces)
        }
    }
    private func accion(_ h: Fugas.Hallazgo) -> String {
        switch h.tipo {
        case .suscripcion: return L("fuga_a_suscripcion", nombre(h))
        case .recurrente: return L("fuga_a_recurrente", nombre(h))
        case .hormiga: return L("fuga_a_hormiga")
        case .alza: return L("fuga_a_alza", cat(h.cat))
        case .tope: return L("fuga_a_tope", cat(h.cat))
        case .comision: return L("fuga_a_comision")
        case .interes: return L("fuga_a_interes", h.nombre)
        case .duplicado: return L("fuga_t_duplicado", nombre(h))
        case .estilo: return L("fuga_a_estilo")
        }
    }
}
