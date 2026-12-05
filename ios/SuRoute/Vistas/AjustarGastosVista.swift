import SwiftUI

/// «Ajustar mis gastos» (igual que la web, 63-bolsos.js, y Android, AjustarGastos.kt): la división del informe
/// («Cómo dividir tus gastos») convertida en topes del mes. Con los últimos 12 meses: lo esencial hasta el 50 % de lo que
/// entra y lo variable hasta el 30 %; las cuentas fijas y los bolsillos con pin no se recortan, y ningún bolsillo baja más
/// de la mitad. Lo fijo se toma de las cuentas fijas de este mes; lo variable, del promedio recortado.
@MainActor
enum AjusteGastos {
    struct Fila: Identifiable { let c: String, nom: String, verde: Bool, fija: Bool, prom: Double, sug: Double, act: Double; var id: String { c } }
    struct Resultado { let n: Int, filas: [Fila], limVerde: Double, limAmarilla: Double }

    static func calcular() -> Resultado? {
        let hoy = Fecha.iso(), ymH = String(hoy.prefix(7))
        let cal = Calendar(identifier: .gregorian)
        let base0 = Fecha.de(ymH + "-01") ?? Date()
        let meses: [String] = (0..<12).reversed().compactMap { i in cal.date(byAdding: .month, value: -i, to: base0).map { d in
            let c = cal.dateComponents([.year, .month], from: d); return String(format: "%d-%02d", c.year ?? 0, c.month ?? 1) } }
        var cat: [String: Double] = [:], ingT = 0.0, conDatos = Set<String>()
        for m in meses { for d in Movs.dias(m) where d <= hoy { let xs = Movs.del(d); if !xs.isEmpty { conDatos.insert(String(d.prefix(7))) }
            for x in xs { cat["\(x.t):\(x.c)", default: 0] += x.m; if x.t == "ing" { ingT += x.m } } } }
        guard ingT > 0 else { return nil }
        let n = Double(max(1, conDatos.count))
        func mil(_ v: Double) -> Double { (v / 1000).rounded() * 1000 }
        let fxB = Fijos.porBolsillo(meses), pin = Bolsos.fijos(), tp = Bolsos.topes()
        struct F { let c: String, real: Double, verde: Bool; var fija: Bool; let fijoP: Double; var tope = 0.0 }
        var base: [F] = TipoMov.gas.conQuitadas.map { c in let r = (cat["gas:\(c)"] ?? 0).rounded()
            return F(c: c, real: r, verde: Mochilas.de(c) == "verde", fija: pin.contains("gas:\(c)"), fijoP: min(r, (fxB[c] ?? 0).rounded())) }.filter { $0.real > 0 }
        for (v, cuota) in [(true, 0.5), (false, 0.3)] {
            let idx = base.indices.filter { base[$0].verde == v }
            let real = idx.reduce(0) { $0 + base[$1].real }, limite = cuota * ingT, fijo = idx.reduce(0) { $0 + (base[$1].fija ? base[$1].real : base[$1].fijoP) }
            let f = real > limite ? max(0, limite - fijo) / max(1, real - fijo) : 1
            for i in idx { if base[i].fijoP >= base[i].real { base[i].fija = true }
                base[i].tope = base[i].fija ? base[i].real : base[i].fijoP + mil((base[i].real - base[i].fijoP) * max(f, 0.5)) }
        }
        let todos = Fijos.lista()
        func fijoMes(_ c: String) -> Double { todos.filter { $0.t == "gas" && $0.c == c }.reduce(0) { $0 + Fijos.enMeses($1, [ymH], hastaHoy: false) } }
        let filas = base.sorted { ($0.verde ? 1 : 0, $0.real) > ($1.verde ? 1 : 0, $1.real) }.map { x -> Fila in
            let fm = fijoMes(x.c), prom = (x.real / n).rounded(), variable = max(0, x.tope - x.fijoP) / n
            let sug = x.fija && x.fijoP == 0 ? max(prom, fm) : fm + variable
            return Fila(c: x.c, nom: TipoMov.gas.nombreCat(x.c), verde: x.verde, fija: x.fija, prom: prom, sug: max(1000, mil(sug)), act: tp["gas:\(x.c)"] ?? 0) }
        return Resultado(n: Int(n), filas: filas, limVerde: mil(0.5 * ingT / n), limAmarilla: mil(0.3 * ingT / n))
    }
}

struct AjustarGastosHoja: View {
    @Environment(\.dismiss) private var cerrar
    @State private var aj: AjusteGastos.Resultado? = nil
    @State private var marcados: Set<String> = []
    var body: some View {
        NavigationStack {
            Group {
                if let aj {
                    List {
                        Section { Text(L("aj_d", aj.n)).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                        ForEach([true, false], id: \.self) { verde in
                            let xs = aj.filas.filter { $0.verde == verde }
                            if !xs.isEmpty {
                                let suma = xs.reduce(0) { $0 + $1.sug }, lim = verde ? aj.limVerde : aj.limAmarilla
                                Section {
                                    ForEach(xs) { x in
                                        Button { if marcados.contains(x.c) { marcados.remove(x.c) } else { marcados.insert(x.c) } } label: {
                                            HStack(spacing: 10) {
                                                Image(systemName: marcados.contains(x.c) ? "checkmark.square.fill" : "square").foregroundStyle(Tema.burdeos).font(.title3)
                                                VStack(alignment: .leading, spacing: 2) {
                                                    Text(x.nom + (x.fija ? " · " + L("hb_cuota_fija") : "")).foregroundStyle(Tema.tinta)
                                                    Text(L("aj_fila", Plata.texto(x.prom), x.act > 0 ? Plata.texto(x.act) : L("aj_sin"))).font(.caption).foregroundStyle(Tema.tintaSuave)
                                                }
                                                Spacer()
                                                Text(Plata.texto(x.sug)).font(.body.weight(.semibold).monospacedDigit()).foregroundStyle(Tema.tinta)
                                            }.frame(minHeight: 44).contentShape(Rectangle())
                                        }.buttonStyle(.plain)
                                        .accessibilityAddTraits(marcados.contains(x.c) ? .isSelected : [])
                                    }
                                } header: {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(L(verde ? "hb_g_verde" : "hb_g_amarilla"))
                                        Text(L("aj_suma", Plata.texto(xs.reduce(0) { $0 + $1.prom }), Plata.texto(suma), Plata.texto(lim))).font(.caption).textCase(nil)
                                            .foregroundStyle(suma > lim + 1000 ? Color.red : Tema.tintaSuave)
                                    }
                                } footer: { if suma > lim + 1000 { Text(L("hb_g_nota", verde ? 50 : 30)) } }
                            }
                        }
                        // Lo que gasta hoy frente a lo sugerido, y la diferencia
                        let p = aj.filas.reduce(0) { $0 + $1.prom }, sg = aj.filas.reduce(0) { $0 + $1.sug }, dif = p - sg
                        Section {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(L("aj_total", Plata.texto(p), Plata.texto(sg))).font(.subheadline.weight(.semibold))
                                Text(abs(dif) < 1000 ? L("aj_dif_igual") : dif > 0 ? L("aj_dif_menos", Plata.texto(dif)) : L("aj_dif_mas", Plata.texto(-dif))).font(.subheadline)
                            }
                        }
                        Section { Text(L("aj_nota")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                    }
                } else {
                    Text(L("aj_vacio")).foregroundStyle(Tema.tintaSuave).padding()
                }
            }
            .navigationTitle(L("aj_t")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                if let aj { ToolbarItem(placement: .confirmationAction) {
                    Button(L("aj_aplicar", marcados.count)) {
                        Bolsos.ponerTopes(Dictionary(uniqueKeysWithValues: aj.filas.filter { marcados.contains($0.c) }.map { ($0.c, $0.sug) }))
                        cerrar()
                    }.disabled(marcados.isEmpty)
                } }
            }
        }
        .onAppear {
            aj = AjusteGastos.calcular()
            // Se marcan los bolsillos sin tope; un tope que ya puso la persona solo cambia si lo marca
            marcados = Set(aj?.filas.filter { $0.act == 0 }.map(\.c) ?? [])
        }
    }
}
