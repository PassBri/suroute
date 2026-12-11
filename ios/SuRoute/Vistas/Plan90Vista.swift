import SwiftUI

/// Plan de recuperación de 90 días (igual que la web y Android): estabilizar, fortalecer y crecer, con objetivo, indicador,
/// fecha e impacto de cada acción. Pasa a Mi ruta y a la Brújula solo si la persona lo confirma.
struct Plan90Vista: View {
    @Environment(Almacen.self) private var a
    @State private var nuevo = false
    @State private var ruta = false

    private func fecha(_ d: Date) -> String { d.formatted(date: .long, time: .omitted) }
    private func cat(_ c: String) -> String { TipoMov.gas.nombreCat(c) }

    /// Título, objetivo e indicador de una acción.
    private func textos(_ x: Plan90.Accion) -> (String, String, String) {
        let P = { (v: Double) in Plata.texto(v) }, nc = x.cc.isEmpty ? "" : cat(x.cc), n = x.nn.isEmpty ? nc : x.nn
        let rec = L("p9_o_rec", P(x.mm))
        switch x.k {
        case "f_suscripcion": return (L("fuga_a_suscripcion", n), rec, L("p9_i_nombre", n))
        case "f_recurrente": return (L("fuga_a_recurrente", n), rec, L("p9_i_nombre", n))
        case "f_hormiga": return (L("fuga_a_hormiga"), rec, L("p9_i_hormiga", P(x.mm)))
        case "f_alza": return (L("fuga_a_alza", nc), rec, L("p9_i_alza", nc))
        case "f_tope": return (L("fuga_a_tope", nc), rec, L("p9_i_tope", nc, P(x.xx)))
        case "f_comision": return (L("fuga_a_comision"), rec, L("p9_i_comision"))
        case "f_estilo": return (L("fuga_a_estilo"), rec, L("p9_i_estilo"))
        case "f_interes": return (L("fuga_a_interes", x.nn), L("p9_o_int", P(x.mm)), L("p9_i_interes", x.nn))
        case "dup": return (L("p9_t_dup"), L("p9_o_una", P(x.mm)), L("p9_i_dup", Int(x.xx)))
        case "topes": return (L("p9_t_topes"), L("p9_o_topes"), L("p9_i_topes"))
        case "fondo1": return (L("p9_t_fondo1", P(x.mm)), L("p9_o_fondo1"), x.xx > 0 ? L("p9_i_fondo1x", P(x.xx)) : L("p9_i_fondo1"))
        case "reneg": return (L("p9_t_reneg"), L("p9_o_reneg"), L("p9_i_reneg"))
        case "abono": return (L("p9_t_abono", P(x.mm), x.nn), x.xx > 0 ? L("p9_o_abono", L("cu_meses_x", "\(Int(x.xx))")) : L("p9_o_abono0"),
                              x.yy > 0 ? L("p9_i_abono", P(x.yy)) : L("p9_i_abono0"))
        case "pagate": return (L("p9_t_pagate", Int(x.xx)), L("p9_o_pagate", P(x.mm)), L("p9_i_pagate", Int(x.xx)))
        case "fondo3": return (L("p9_t_fondo3"), L("p9_o_fondo3"), L("p9_i_fondo3", P(x.xx)))
        case "invertir": return (L("p9_t_invertir", P(x.mm)), L("p9_o_invertir"), L("p9_i_invertir"))
        case "medir": return (L("p9_t_medir"), x.xx > 0 ? L("p9_o_medir", Int(x.xx)) : L("p9_o_medir0"), L("p9_i_medir"))
        default: return (x.k, "", "")
        }
    }

    var body: some View {
        let _ = a.version
        let d = Plan90.datos(), vista = d?.acciones ?? Plan90.armar(a), inicio = d?.inicio ?? Fecha.iso()
        let imp = Plan90.impacto(vista), titulos = vista.map { textos($0).0 }
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Hoja { CintaFasesVista(fase: 3) }
                Hoja {
                    if let d {
                        Text(L("p9_empezo", fecha(Fecha.de(d.inicio) ?? Date()))).font(.caption).foregroundStyle(Tema.tintaSuave)
                        HStack(alignment: .top) {
                            VStack(alignment: .leading) { Text(L("p9_dia", Plan90.dia(d))).font(.title2.bold()); Text(L("p9_hechas", Plan90.hechas(d), d.acciones.count)).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                                .frame(maxWidth: .infinity, alignment: .leading)
                            VStack(alignment: .leading) { Text(Plata.texto(imp)).font(.title2.bold().monospacedDigit()); Text(L("p9_todo")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        ProgressView(value: d.acciones.isEmpty ? 0 : Double(Plan90.hechas(d)) / Double(d.acciones.count)).tint(Tema.burdeos)
                        HStack {
                            if d.ruta?.meta == nil { Button(L("p9_ruta")) { ruta = true }.buttonStyle(.borderedProminent).tint(Tema.burdeos) }
                            else { Text(L("p9_ruta_ok")).font(.footnote).foregroundStyle(Tema.burdeos) }
                            Button(L("p9_nuevo")) { nuevo = true }.buttonStyle(.bordered).tint(Tema.tinta)
                        }.controlSize(.small)
                    } else {
                        Text(imp > 0 ? L("p9_intro", Plata.texto(imp)) : L("p9_intro0")).font(.body)
                        Text(L("p9_intro_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        Button(L("p9_empezar")) { Plan90.guardar(Plan90.Datos(inicio: Fecha.iso(), acciones: vista, h: [:], ruta: nil)) }
                            .buttonStyle(.borderedProminent).tint(Tema.burdeos).padding(.top, 4)
                    }
                }
                ForEach(1...3, id: \.self) { e in
                    let xs = vista.filter { $0.e == e }
                    if !xs.isEmpty {
                        Hoja {
                            Text("\(e). " + L("p9_e\(e)")).font(.headline)
                            Text(L("p9_cuando", 30 * (e - 1) + 1, 30 * e, fecha(Plan90.fecha(inicio, e))) + " " + L("p9_e\(e)_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                            ForEach(xs) { x in fila(x, d, titulos) }
                        }
                    }
                }
            }
            .padding(16)
        }
        .fondoPapel()
        .navigationTitle(L("p9_titulo"))
        .alert(L("p9_nuevo"), isPresented: $nuevo) {
            Button(L("cancelar"), role: .cancel) {}
            Button(L("p9_nuevo")) { Plan90.guardar(Plan90.Datos(inicio: Fecha.iso(), acciones: Plan90.armar(a), h: [:], ruta: d?.ruta)) }
        } message: { Text(L("p9_nuevo_conf")) }
        .alert(L("p9_ruta"), isPresented: $ruta) {
            Button(L("cancelar"), role: .cancel) {}
            Button(L("p9_ruta")) { if let d { Plan90.llevarARuta(a, d, titulo: L("p9_meta"), indicador: L("p9_meta_ind", Plata.texto(imp)), titulos: titulos, meses: (1...3).map { L("p9_mm\($0)") }) } }
        } message: { Text(L("p9_ruta_conf", L("p9_meta"), d?.acciones.count ?? 0)) }
    }

    @ViewBuilder private func fila(_ x: Plan90.Accion, _ d: Plan90.Datos?, _ titulos: [String]) -> some View {
        let (t, o, ind) = textos(x), hecha = d?.h?[x.id] == true
        HStack(alignment: .top, spacing: 12) {
            if let d {
                Button { Plan90.alternar(a, d, x.id, titulos: titulos) } label: {
                    Image(systemName: hecha ? "checkmark.circle.fill" : "circle").font(.title3).foregroundStyle(Tema.burdeos)
                }.buttonStyle(.plain).accessibilityLabel(t)
            } else { Circle().strokeBorder(Tema.oro, lineWidth: 2).frame(width: 10, height: 10).padding(.top, 6) }
            VStack(alignment: .leading, spacing: 2) {
                Text(t).font(.subheadline.bold()).strikethrough(hecha).foregroundStyle(hecha ? Tema.tintaSuave : Tema.tinta)
                Text(L("p9_objetivo", o)).font(.caption).foregroundStyle(Tema.tintaSuave)
                Text(L("p9_indicador", ind)).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
            Spacer(minLength: 6)
            if x.mm > 0 && x.k != "medir" && x.k != "fondo3" {
                VStack(alignment: .trailing) {
                    Text(Plata.texto(x.mm)).font(.subheadline.bold().monospacedDigit())
                    Text(L(x.k == "dup" ? "fuga_una_vez" : "fuga_al_mes")).font(.caption2).foregroundStyle(Tema.tintaSuave)
                }
            }
        }.padding(.vertical, 6)
    }
}
