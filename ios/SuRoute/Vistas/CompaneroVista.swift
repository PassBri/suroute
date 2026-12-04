import SwiftUI

/// Compañero de Ascenso (igual que la web y Android): vive en la Brújula, en el Campamento Base (No subo solo).
/// ¿Estás listo/a?, las 3 compatibilidades, red y green flags y la revisión mensual de pareja (un mes a la vez).
/// Mismas claves que la web y Android: respuestas «comp#…» del cuaderno «companero».
struct CompaneroVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let cumbre: String
    @State private var abierta = 0
    @State private var mesVer = Fecha.iso().prefix(7).description

    private static let WB = "companero"
    private static let listo: [(String, [String])] = [("cp_l1", ["cp_si", "cp_no", "cp_aveces"]), ("cp_l2", ["cp_si", "cp_no", "cp_aveces"]),
        ("cp_l3", ["cp_si", "cp_no", "cp_mas_menos"]), ("cp_l4", ["cp_si", "cp_no", "cp_depende"]), ("cp_l5", ["cp_si", "cp_no", "cp_no_seguro"])]
    private static let cumbres = [("paralela", "cp_paralela", "cp_paralela_d"), ("convergente", "cp_convergente", "cp_convergente_d"), ("conflicto", "cp_conflicto", "cp_conflicto_d")]
    private static let ritmos = ["cp_rapido", "cp_moderado", "cp_lento"]
    private static let mes = [("fase", "cp_m1"), ("necesito", "cp_m2"), ("ofrezco", "cp_m3")]

    private func v(_ k: String) -> String { a.respuesta("comp#" + k) }
    private func poner(_ k: String, _ x: String) { a.responder(Self.WB, "comp#" + k, x) }
    private func alternar(_ k: String, _ x: String) { poner(k, v(k) == x ? "" : x) }
    private func texto(_ k: String) -> Binding<String> { Binding(get: { v(k) }, set: { poner(k, $0) }) }

    var body: some View {
        let _ = a.version
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(L("cp_intro")).font(.subheadline.italic()).foregroundStyle(Tema.tintaSuave)
                    seccion(0, L("cp_s1")) { listoVista }
                    seccion(1, L("cp_s2")) { compat }
                    seccion(2, L("cp_s3")) { flags }
                    seccion(3, L("cp_s4")) { revision }
                }
                .padding(16)
            }
            .fondoPapel()
            .navigationTitle(L("cp_titulo"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("listo")) { cerrar() } } }
        }
    }

    @ViewBuilder private func seccion<C: View>(_ n: Int, _ t: String, @ViewBuilder _ c: () -> C) -> some View {
        Divider()
        Button { withAnimation(.snappy) { abierta = abierta == n ? -1 : n } } label: {
            HStack(spacing: 12) {
                Text("\(n + 1)").font(.caption.bold()).frame(width: 28, height: 28).background(Tema.burdeos.opacity(0.1), in: Circle()).foregroundStyle(Tema.burdeos)
                Text(t).font(.headline).foregroundStyle(Tema.tinta)
                Spacer()
                Image(systemName: abierta == n ? "chevron.up" : "chevron.down").foregroundStyle(Tema.tintaSuave)
            }
            .frame(minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        if abierta == n { VStack(alignment: .leading, spacing: 12) { c() }.padding(.bottom, 12) }
    }
    private func opcion(_ k: String, _ x: String, _ t: String) -> some View {
        let sel = v(k) == x
        return Button { alternar(k, x) } label: {
            Text(t).font(.subheadline).padding(.horizontal, 12).padding(.vertical, 7)
                .background(sel ? Tema.burdeos.opacity(0.14) : Color.clear, in: Capsule())
                .overlay(Capsule().stroke(sel ? Tema.burdeos : Tema.linea))
                .foregroundStyle(sel ? Tema.burdeos : Tema.tinta)
        }
        .buttonStyle(.plain)
    }
    private func nota(_ t: String, fuerte: Bool = false) -> some View {
        Text(t).font(.subheadline).foregroundStyle(fuerte ? Tema.tinta : Tema.tintaSuave)
            .padding(fuerte ? 12 : 0).frame(maxWidth: .infinity, alignment: .leading)
            .background(fuerte ? Tema.oroSuave : Color.clear, in: RoundedRectangle(cornerRadius: 14))
    }
    private func campo(_ k: String, _ etq: String, _ ph: String = "") -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(etq).font(.caption).foregroundStyle(Tema.tintaSuave)
            TextField(ph, text: texto(k), axis: .vertical).lineLimit(2...6).padding(10)
                .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 12)).overlay(RoundedRectangle(cornerRadius: 12).stroke(Tema.linea))
        }
    }
    private func fila<C: View>(@ViewBuilder _ c: () -> C) -> some View { ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 6) { c() } } }

    @ViewBuilder private var listoVista: some View {
        ForEach(Array(Self.listo.enumerated()), id: \.offset) { i, x in
            Text(L(x.0)).font(.subheadline)
            fila { ForEach(Array(x.1.enumerated()), id: \.offset) { j, o in opcion("listo#\(i)", "\(j)", L(o)) } }
        }
        let r = Self.listo.indices.map { v("listo#\($0)") }
        if r.allSatisfy({ !$0.isEmpty }) {
            let noListo = r[0] == "0" || r[1] == "0" || r[2] == "1" || r[3] == "0" || r[4] == "1"
            nota(L(noListo ? "cp_listo_aun" : "cp_listo_si"), fuerte: true)
        } else { nota(L("cp_listo_falta")) }
    }

    @ViewBuilder private var compat: some View {
        Text(L("cp_c_cumbres")).font(.subheadline.bold())
        Text(L("cp_mi_cumbre")).font(.caption).foregroundStyle(Tema.tintaSuave)
        Text(cumbre.isEmpty ? "—" : cumbre).font(.subheadline.weight(.semibold))
        campo("su_cumbre", L("cp_su_cumbre"), L("cp_su_cumbre_ph"))
        fila { ForEach(Self.cumbres, id: \.0) { k, n, _ in opcion("compat_cumbre", k, L(n)) } }
        if let c = Self.cumbres.first(where: { $0.0 == v("compat_cumbre") }) { nota(L(c.2)) }
        Text(L("cp_c_fase")).font(.subheadline.bold()).padding(.top, 6)
        ForEach([("fase_yo", "cp_mi_fase"), ("fase_pareja", "cp_su_fase")], id: \.0) { k, etq in
            Picker(L(etq), selection: Binding(get: { v(k) }, set: { poner(k, $0) })) {
                Text(L("cp_elige_fase")).tag("")
                ForEach(1...7, id: \.self) { f in Text(L("cp_f\(f)")).tag("\(f - 1)") }
            }
            if let f = Int(v(k)) {
                Text("\(L("cp_mejor")): \(L("cp_f\(f + 1)_m")) · \(L("cp_riesgo")): \(L("cp_f\(f + 1)_r"))").font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        }
        Text(L("cp_c_ritmo")).font(.subheadline.bold()).padding(.top, 6)
        ForEach([("ritmo_yo", "cp_mi_ritmo"), ("ritmo_pareja", "cp_su_ritmo")], id: \.0) { k, etq in
            Text(L(etq)).font(.caption).foregroundStyle(Tema.tintaSuave)
            fila { ForEach(Array(Self.ritmos.enumerated()), id: \.offset) { i, n in opcion(k, "\(i)", L(n)) } }
        }
        if let x = Int(v("ritmo_yo")), let y = Int(v("ritmo_pareja")) {
            nota(L(abs(x - y) == 2 ? "cp_ritmo_opuesto" : x == y ? "cp_ritmo_igual" : "cp_ritmo_cerca"))
        }
    }

    @ViewBuilder private var flags: some View {
        let rojas = (1...6).filter { !v("red#\($0 - 1)").isEmpty }.count, verdes = (1...6).filter { !v("green#\($0 - 1)").isEmpty }.count
        Text(L("cp_red", rojas)).font(.subheadline.bold()).foregroundStyle(Tema.burdeos)
        ForEach(0..<6, id: \.self) { i in Toggle(L("cp_r\(i + 1)"), isOn: Binding(get: { !v("red#\(i)").isEmpty }, set: { poner("red#\(i)", $0 ? "1" : "") })).toggleStyle(.switch).font(.subheadline) }
        Text(L("cp_green", verdes)).font(.subheadline.bold()).foregroundStyle(Tema.ok)
        ForEach(0..<6, id: \.self) { i in Toggle(L("cp_g\(i + 1)"), isOn: Binding(get: { !v("green#\(i)").isEmpty }, set: { poner("green#\(i)", $0 ? "1" : "") })).toggleStyle(.switch).font(.subheadline) }
        campo("crucial", L("cp_crucial"))
        if rojas >= 3 { nota(L("cp_rojas_aviso", rojas), fuerte: true) }
    }

    /// La revisión mensual: un mes a la vez (‹ mes ›) y los meses que ya tienen revisión.
    @ViewBuilder private var revision: some View {
        let hoy = String(Fecha.iso().prefix(7))
        HStack {
            Button { mover(-1) } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }.accessibilityLabel(L("cp_mes_ant"))
            Text(nombre(mesVer)).font(Tema.serif(.headline, .semibold)).foregroundStyle(Tema.burdeos).frame(maxWidth: .infinity)
            Button { mover(1) } label: { Image(systemName: "chevron.right").frame(width: 44, height: 44) }.disabled(mesVer >= hoy).accessibilityLabel(L("cp_mes_sig"))
        }
        nota(mesVer == hoy ? L("cp_mes_nota", nombre(hoy).lowercased()) : L("cp_mes_viendo", nombre(mesVer).lowercased()))
        ForEach(Self.mes, id: \.0) { k, p in campo("mes#\(mesVer)#\(k)", L(p)).id("\(mesVer)\(k)") }
        let hechas = Array(Set((a.docs["respuesta"] ?? [:]).keys.filter { $0.hasPrefix("comp#mes#") && $0.count > 16 && !a.respuesta($0).trimmingCharacters(in: .whitespaces).isEmpty }
            .map { String($0.dropFirst(9).prefix(7)) })).sorted(by: >)
        if !hechas.isEmpty {
            Text(L("cp_mis_revisiones")).font(.caption).foregroundStyle(Tema.tintaSuave)
            fila { ForEach(hechas, id: \.self) { ym in
                Button { mesVer = ym } label: {
                    Text(nombre(ym)).font(.subheadline).padding(.horizontal, 12).padding(.vertical, 7)
                        .background(ym == mesVer ? Tema.burdeos.opacity(0.14) : Color.clear, in: Capsule()).overlay(Capsule().stroke(ym == mesVer ? Tema.burdeos : Tema.linea))
                }
                .buttonStyle(.plain)
            } }
        }
    }
    private func nombre(_ ym: String) -> String {
        let p = ym.split(separator: "-").compactMap { Int($0) }
        guard p.count == 2 else { return ym }
        return Fecha.nombreMes(p[1]) + " \(p[0])"
    }
    private func mover(_ n: Int) {
        let p = mesVer.split(separator: "-").compactMap { Int($0) }
        guard p.count == 2, let d = Fecha.cal.date(from: DateComponents(year: p[0], month: p[1] + n, day: 1)) else { return }
        let ym = String(Fecha.iso(d).prefix(7)), hoy = String(Fecha.iso().prefix(7))
        mesVer = ym > hoy ? hoy : ym
    }
}
