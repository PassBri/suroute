import SwiftUI

/// Lista de espera (igual que la web y Android): la regla de oro contra las compras emocionales.
struct EsperaVista: View {
    @Environment(Almacen.self) private var a
    @State private var que = ""
    @State private var cuanto = ""
    @State private var horas = 48
    @State private var cat = "compras"
    private func cuando(_ ms: Double) -> String { Date(timeIntervalSince1970: ms / 1000).formatted(date: .long, time: .shortened) }
    var body: some View {
        let _ = a.version
        let l = Espera.lista(), vivas = l.filter { !$0.decidida }.sorted { $0.desde < $1.desde }, hechas = Array(l.filter(\.decidida).suffix(8).reversed())
        List {
            Section { CintaFasesVista(fase: 2) }
            Section {
                Text(L("es_intro")).font(.subheadline)
                if Espera.evitado > 0 { Text(L("es_evitado", Plata.texto(Espera.evitado))).font(.subheadline.bold()).foregroundStyle(Tema.ok) }
                TextField(L("es_que"), text: $que)
                CampoPlata(titulo: L("es_cuanto"), texto: $cuanto)
                Picker(L("es_bolsillo"), selection: $cat) { ForEach(TipoMov.gas.categorias, id: \.self) { c in Text(TipoMov.gas.nombreCat(c)).tag(c) } }
                Picker("", selection: $horas) { Text(L("es_24")).tag(24); Text(L("es_48")).tag(48); Text(L("es_7d")).tag(168) }.pickerStyle(.segmented)
                Button(L("es_poner")) { Espera.agregar(que.trimmingCharacters(in: .whitespaces), Plata.leer(cuanto), cat, horas); que = ""; cuanto = "" }
                    .disabled(que.trimmingCharacters(in: .whitespaces).isEmpty || Plata.leer(cuanto) <= 0)
            }
            if !vivas.isEmpty {
                Section(L("es_en_espera")) {
                    ForEach(vivas) { x in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(x.n).font(.headline)
                            Text("\(Plata.texto(x.m)) · \(TipoMov.gas.nombreCat(x.bolsillo))").font(.caption).foregroundStyle(Tema.tintaSuave)
                            Text(x.lista() ? L("es_ya") : L("es_desde", cuando(x.desde))).font(.caption).foregroundStyle(x.lista() ? Tema.burdeos : Tema.tintaSuave)
                            HStack {
                                if x.lista() { Button(L("es_si")) { Espera.decidir(x, "si") }.buttonStyle(.borderedProminent).tint(Tema.burdeos) }
                                Button(L("es_no")) { Espera.decidir(x, "no") }.buttonStyle(.bordered)
                            }.controlSize(.small)
                        }.padding(.vertical, 4)
                    }
                }
            }
            if !hechas.isEmpty {
                Section(L("es_decidiste")) {
                    ForEach(hechas) { x in Text("\(x.n) · \(Plata.texto(x.m)) · \(L(x.e == "si" ? "es_compraste" : "es_no_compraste"))").font(.subheadline) }
                }
            }
        }
        .fondoPapel()
        .navigationTitle(L("es_titulo"))
    }
}
