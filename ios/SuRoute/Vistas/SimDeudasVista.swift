import SwiftUI

/// Salir de deudas: comparador de métodos y simulador «¿Y si…?» (abono extra y compra de cartera), igual que la web
/// (web/js/70-deudas-sim.js) y Android. Va dentro de la lista de deudas. Simular no guarda nada.
struct SimDeudasSecciones: View {
    let l: [Deudas.Hoy]
    let metodo: String
    let extra: Double
    @State private var tipo = 0
    @State private var id = ""
    @State private var monto = ""
    @State private var ids: Set<String> = []
    @State private var tasa = ""
    @State private var plazo = ""
    @State private var costo = ""

    private func mes(_ n: Int) -> String { (Fecha.cal.date(byAdding: .month, value: n, to: Date()) ?? Date()).formatted(.dateTime.month(.abbreviated).year()) }
    private func nombre(_ m: String) -> String { m == "minimos" ? L("sd_minimos") : L("cu_" + m) }

    var body: some View {
        let vivas = l.filter { $0.actual > 0 }
        if !vivas.isEmpty {
            let metodos = Deudas.metodos + ["minimos"]
            let planes = Dictionary(uniqueKeysWithValues: metodos.map { m in (m, Deudas.planFin(l, metodo: m, extra: m == "minimos" ? 0 : extra)) })
            let base = planes["minimos"]!, actual = Deudas.plan(l, metodo: metodo, extra: extra)
            Section {
                ForEach(metodos, id: \.self) { m in
                    let p = planes[m]!, sel = m == metodo
                    VStack(alignment: .leading, spacing: 6) {
                        HStack(spacing: 4) {
                            Text(nombre(m)).font(.subheadline.bold()).foregroundStyle(sel ? Tema.burdeos : Tema.tinta)
                            if sel { Image(systemName: "checkmark").font(.caption.bold()).foregroundStyle(Tema.burdeos) }
                        }
                        let ahorro = m == "minimos" || p.meses == nil ? "—" : base.meses == nil ? L("sd_si_terminas") : Plata.texto(max(0, base.interes - p.interes).rounded())
                        HStack(alignment: .top, spacing: 8) {
                            dato(L("sd_col_libre"), p.meses.map { mes($0) } ?? L("sd_sin_fecha"))
                            dato(L("sd_col_interes"), p.meses != nil ? Plata.texto(p.interes.rounded()) : "—")
                            dato(L("sd_col_ahorro"), ahorro)
                            dato(L("sd_col_libera"), p.meses != nil ? Plata.texto(SimDeudas.libera12(p.fin, l).rounded()) : "—")
                        }
                    }
                    .padding(.vertical, 2)
                    .accessibilityElement(children: .combine)
                }
            } header: { Text(L("sd_comparar")) } footer: { Text(extra > 0 ? L("sd_comparar_d", Plata.texto(extra)) : L("sd_comparar_d0")) }

            Section {
                Picker("", selection: $tipo) { Text(L("sd_abono")).tag(0); Text(L("sd_cartera")).tag(1) }.pickerStyle(.segmented).labelsHidden()
                if tipo == 0 {
                    let sel = vivas.contains { $0.deuda.id == id } ? id : (vivas.max { $0.deuda.tasa < $1.deuda.tasa }?.deuda.id ?? "")
                    Picker(L("sd_a_que"), selection: Binding(get: { sel }, set: { id = $0 })) {
                        ForEach(vivas, id: \.deuda.id) { y in Text("\(y.deuda.nombre) · \(Plata.texto(y.actual))").tag(y.deuda.id) }
                    }
                    HStack { Text(L("sd_abono_monto")).font(.subheadline); CampoPlata(titulo: "0", texto: $monto).multilineTextAlignment(.trailing).frame(maxWidth: 160) }
                    let m = Plata.leer(monto)
                    if m > 0 {
                        let r = SimDeudas.abono(l, metodo: metodo, extra: extra, id: sel, monto: m)
                        resultado(r.meses, r.interes, actual)
                        Text(L("sd_abono_nota")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    } else { Text(L("sd_abono_vacio")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                } else {
                    Text(L("sd_unir")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    ForEach(vivas, id: \.deuda.id) { y in
                        Toggle(isOn: Binding(get: { ids.contains(y.deuda.id) }, set: { if $0 { ids.insert(y.deuda.id) } else { ids.remove(y.deuda.id) } })) {
                            VStack(alignment: .leading) {
                                Text(y.deuda.nombre).font(.subheadline)
                                Text("\(Plata.texto(y.actual)) · \(y.deuda.tasa.formatted(.number.precision(.fractionLength(0...2)))) %").font(.caption).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                    }
                    HStack { Text(L("sd_tasa")).font(.subheadline); TextField("18", text: $tasa).keyboardType(.decimalPad).multilineTextAlignment(.trailing) }
                    HStack { Text(L("sd_plazo")).font(.subheadline); TextField("36", text: $plazo).keyboardType(.numberPad).multilineTextAlignment(.trailing) }
                    HStack { Text(L("sd_costo")).font(.subheadline); CampoPlata(titulo: "0", texto: $costo).multilineTextAlignment(.trailing).frame(maxWidth: 160) }
                    let t = Plata.leer(tasa), n = Int(plazo.filter(\.isNumber)) ?? 0, c = Plata.leer(costo)
                    let unir = ids.intersection(vivas.map(\.deuda.id))
                    if !unir.isEmpty && t > 0 && n > 0 {
                        let r = SimDeudas.cartera(l, metodo: metodo, extra: extra, ids: unir, tasa: t, plazo: n, costo: c)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(L("sd_cartera_res", Plata.texto(r.saldo.rounded()), Plata.texto(r.cuota.rounded()))).font(.subheadline)
                            let dc = r.antes - r.cuota
                            if r.antes > 0 && abs(dc) > 0.5 { Text(L(dc > 0 ? "sd_cartera_menos" : "sd_cartera_mas", Plata.texto(r.antes.rounded()), Plata.texto(abs(dc).rounded()))).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                        }
                        resultado(r.meses, r.interes, actual)
                        Text(L("sd_cartera_nota")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    } else { Text(L("sd_cartera_vacio")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                }
            } header: { Text(L("sd_ysi")) } footer: { Text(L("sd_ysi_d")) }
        }
    }

    private func dato(_ t: String, _ v: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(t).font(.caption2).foregroundStyle(Tema.tintaSuave).lineLimit(2)
            Text(v).font(.caption.monospacedDigit())
        }.frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder private func resultado(_ meses: Int?, _ interes: Double, _ actual: (meses: Int?, interes: Double)) -> some View {
        if let pm = meses {
            if let am = actual.meses {
                let dm = am - pm, di = actual.interes - interes
                HStack(alignment: .top, spacing: 12) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(L("sd_libre")).font(.caption).foregroundStyle(Tema.tintaSuave)
                        Text(mes(pm)).font(.headline)
                        Text(dm > 0 ? L("sd_antes", L("cu_meses_x", "\(dm)")) : dm < 0 ? L("sd_despues", L("cu_meses_x", "\(-dm)")) : L("sd_mismo_mes"))
                            .font(.caption).foregroundStyle(dm > 0 ? Tema.ok : dm < 0 ? Tema.burdeos : Tema.tintaSuave)
                    }.frame(maxWidth: .infinity, alignment: .leading)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(L("sd_intereses")).font(.caption).foregroundStyle(Tema.tintaSuave)
                        Text(Plata.texto(interes.rounded())).font(.headline.monospacedDigit())
                        Text(di > 0.5 ? L("sd_ahorras", Plata.texto(di.rounded())) : di < -0.5 ? L("sd_pagas_mas", Plata.texto((-di).rounded())) : L("sd_lo_mismo"))
                            .font(.caption).foregroundStyle(di > 0.5 ? Tema.ok : di < -0.5 ? Tema.burdeos : Tema.tintaSuave)
                    }.frame(maxWidth: .infinity, alignment: .leading)
                }
            } else { Text(L("sd_hoy_no_baja", mes(pm), Plata.texto(interes.rounded()))).font(.subheadline) }
        } else { Text(L("sd_no_baja")).font(.subheadline).foregroundStyle(Tema.burdeos) }
    }
}
