import SwiftUI

/// Inventario de cimas conquistadas (Brújula), igual que la web y Android: los logros personales, profesionales,
/// relacionales o espirituales con su evidencia, obstáculos, lo aprendido, quién contribuyó, qué conservar y las
/// capacidades y estrategias. «Lo que me sirve de nuevo» compara las experiencias para volver a ellas ante una dificultad.
/// Cada cima es una respuesta del cuaderno «conquistas»: clave conq#<id>, valor JSON {t, a, an, ev, ob, ap, qu, co, es, c}.
struct CimaConquistada: Identifiable, Equatable {
    let id: String
    var campos: [String: String]
    var creada: Int64
    subscript(_ k: String) -> String { campos[k] ?? "" }

    static let wb = "conquistas"
    static let ambitos = [("PERSONAL", "cq_amb_personal"), ("PROFESIONAL", "cq_amb_profesional"), ("RELACIONAL", "cq_amb_relacional"), ("ESPIRITUAL", "cq_amb_espiritual")]
    static let detalles = [("ev", "cq_ev", "cq_ev_ph"), ("ob", "cq_ob", "cq_ob_ph"), ("ap", "cq_ap", "cq_ap_ph"),
                           ("qu", "cq_qu", "cq_qu_ph"), ("co", "cq_co", "cq_co_ph"), ("es", "cq_es", "cq_es_ph")]

    /// Todas las cimas, de la más reciente a la más antigua.
    @MainActor static func todas(_ a: Almacen) -> [CimaConquistada] {
        a.lista("respuesta").compactMap { d -> CimaConquistada? in
            let clave = d.t("clave")
            guard clave.hasPrefix("conq#"), let data = d.t("valor").data(using: .utf8),
                  let o = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
            var campos: [String: String] = [:]
            for (k, x) in o where k != "c" { if let s = x as? String { campos[k] = s } else if let n = x as? NSNumber { campos[k] = n.stringValue } }
            guard !(campos["t"] ?? "").trimmingCharacters(in: .whitespaces).isEmpty else { return nil }
            return CimaConquistada(id: String(clave.dropFirst(5)), campos: campos, creada: (o["c"] as? NSNumber)?.int64Value ?? 0)
        }.sorted { (Int($0["an"]) ?? 0, $0.creada) > (Int($1["an"]) ?? 0, $1.creada) }
    }
    @MainActor static func guardar(_ a: Almacen, id: String?, campos: [String: String], creada: Int64?) {
        var o: [String: Any] = [:]
        for (k, v) in campos { let t = v.trimmingCharacters(in: .whitespacesAndNewlines); if !t.isEmpty || ["t", "a", "an"].contains(k) { o[k] = t } }
        o["c"] = creada ?? Int64(Date().timeIntervalSince1970 * 1000)
        guard let data = try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys]), let s = String(data: data, encoding: .utf8) else { return }
        a.responder(wb, "conq#\(id ?? String(Int64(Date().timeIntervalSince1970 * 1000)))", s)
    }
    @MainActor static func borrar(_ a: Almacen, _ id: String) { a.responder(wb, "conq#\(id)", "") }

    /// Separa una lista escrita a mano ("constancia, pedir ayuda; madrugar") en sus partes.
    static func partes(_ t: String) -> [String] { t.components(separatedBy: CharacterSet(charactersIn: ",;\n")).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty } }
    static func norma(_ s: String) -> String { s.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil).split(whereSeparator: \.isWhitespace).joined(separator: " ") }
    /// Cuántas cimas comparten cada capacidad (o cada apoyo), de la más repetida a la menos.
    static func contar(_ cimas: [CimaConquistada], _ campo: String) -> [(texto: String, cimas: [String])] {
        var orden: [String] = []; var m: [String: (String, [String])] = [:]
        for c in cimas {
            var vistas = Set<String>()
            for p in partes(c[campo]) where vistas.insert(norma(p)).inserted {
                let k = norma(p); if m[k] == nil { orden.append(k); m[k] = (p.prefix(1).uppercased() + p.dropFirst(), []) }
                m[k]!.1.append(c["t"])
            }
        }
        return orden.compactMap { m[$0] }.map { (texto: $0.0, cimas: $0.1) }
            .sorted { $0.cimas.count != $1.cimas.count ? $0.cimas.count > $1.cimas.count : $0.texto.localizedCompare($1.texto) == .orderedAscending }
    }
}

struct CimasConquistadasVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    @State private var vista = 0
    @State private var filtro = ""
    @State private var editando: CimaEditable?
    @State private var borrar: CimaConquistada?

    var body: some View {
        let _ = a.version
        let cimas = CimaConquistada.todas(a)
        NavigationStack {
            List {
                Section {
                    Text(L("cq_intro")).font(Tema.serif(.subheadline).italic()).foregroundStyle(Tema.tintaSuave)
                    if cimas.isEmpty {
                        HStack(alignment: .top, spacing: 14) {
                            Image(systemName: "flag").font(.title3).foregroundStyle(Tema.burdeos)
                                .frame(width: 44, height: 44).background(Tema.oroSuave, in: Circle())
                            VStack(alignment: .leading, spacing: 4) {
                                Text(L("cq_vacio_t")).font(.subheadline.weight(.semibold))
                                Text(L("cq_vacio_d")).font(.subheadline)
                            }
                        }
                        .padding(.vertical, 4)
                    } else {
                        Picker(L("cq_titulo"), selection: $vista) {
                            Text(L("cq_tab_lista_n", cimas.count)).tag(0)
                            Text(L("cq_tab_comparar")).tag(1)
                        }
                        .pickerStyle(.segmented)
                    }
                }
                if !cimas.isEmpty && vista == 1 { comparar(cimas) } else { lista(cimas) }
            }
            .scrollContentBackground(.hidden)
            .fondoPapel()
            .navigationTitle(L("cq_titulo"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button(L("listo")) { cerrar() } }
            }
            .sheet(item: $editando) { e in FormCimaVista(cima: e.cima) { campos in
                CimaConquistada.guardar(a, id: e.cima?.id, campos: campos, creada: e.cima?.creada); vista = 0
            } }
            .confirmationDialog(L("cq_borrar_seguro"), isPresented: Binding(get: { borrar != nil }, set: { if !$0 { borrar = nil } }), titleVisibility: .visible) {
                Button(L("cq_si_borrar"), role: .destructive) { if let c = borrar { CimaConquistada.borrar(a, c.id) }; borrar = nil }
                Button(L("cancelar"), role: .cancel) { borrar = nil }
            } message: { Text(borrar?["t"] ?? "") }
        }
    }

    @ViewBuilder private func lista(_ cimas: [CimaConquistada]) -> some View {
        if !cimas.isEmpty {
            Section {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        chip("", L("cq_todas"))
                        ForEach(CimaConquistada.ambitos, id: \.0) { a0, n in
                            let k = cimas.filter { $0["a"] == a0 }.count
                            if k > 0 { chip(a0, "\(L(n)) · \(k)") }
                        }
                    }
                }
                .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                ForEach(cimas.filter { filtro.isEmpty || $0["a"] == filtro }) { c in
                    DisclosureGroup {
                        let llenos = CimaConquistada.detalles.filter { !c[$0.0].isEmpty }
                        if llenos.isEmpty { Text(L("cq_sin_detalles")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                        ForEach(llenos, id: \.0) { k, n, _ in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L(n)).font(.caption).foregroundStyle(Tema.tintaSuave)
                                Text(c[k]).font(.subheadline)
                            }
                        }
                        HStack(spacing: 12) {
                            Button { editando = CimaEditable(cima: c) } label: { Label(L("editar"), systemImage: "pencil") }
                            Button(role: .destructive) { borrar = c } label: { Label(L("borrar"), systemImage: "trash") }
                        }
                        .buttonStyle(.bordered).font(.subheadline)
                    } label: {
                        HStack(spacing: 12) {
                            Image(systemName: "flag").font(.subheadline).foregroundStyle(Tema.burdeos)
                                .frame(width: 36, height: 36).background(Tema.oroSuave, in: Circle())
                            VStack(alignment: .leading, spacing: 2) {
                                Text(c["t"]).font(Tema.serif(.subheadline, .semibold))
                                let sub = [CimaConquistada.ambitos.first { $0.0 == c["a"] }.map { L($0.1) } ?? "", c["an"]].filter { !$0.isEmpty }
                                if !sub.isEmpty { Text(sub.joined(separator: " · ")).font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave) }
                            }
                        }
                        .frame(minHeight: 44)
                    }
                    .tint(Tema.tintaSuave)
                }
            }
        }
        Section {
            Button { editando = CimaEditable(cima: nil) } label: { Label(L("cq_nueva"), systemImage: "plus") }
                .font(.body.weight(.semibold)).foregroundStyle(Tema.burdeos)
        }
    }

    private func chip(_ valor: String, _ texto: String) -> some View {
        let sel = filtro == valor
        return Button { filtro = valor } label: {
            Text(texto).font(.subheadline.weight(sel ? .semibold : .regular))
                .padding(.horizontal, 12).frame(minHeight: 34)
                .foregroundStyle(sel ? Tema.burdeos : Tema.tintaSuave)
                .background(sel ? Tema.oroSuave : Color.clear, in: Capsule())
                .overlay(Capsule().stroke(sel ? Color.clear : Tema.tintaSuave.opacity(0.3)))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(sel ? .isSelected : [])
    }

    @ViewBuilder private func comparar(_ cimas: [CimaConquistada]) -> some View {
        if cimas.count < 2 { Section { Text(L("cq_aviso_dos")).font(.footnote).foregroundStyle(Tema.tintaSuave) } }
        cuenta(L("cq_caps_t"), L("cq_caps_d"), CimaConquistada.contar(cimas, "es"), L("cq_caps_vacio"))
        cuenta(L("cq_apoyos_t"), L("cq_apoyos_d"), CimaConquistada.contar(cimas, "qu"), L("cq_apoyos_vacio"))
        Section {
            VStack(alignment: .leading, spacing: 6) {
                ForEach(Array(["cq_dif_1", "cq_dif_2", "cq_dif_3"].enumerated()), id: \.offset) { i, p in Text("\(i + 1). \(L(p))").font(Tema.serif(.body)) }
                Text(L("cq_dif_nota")).font(.footnote).foregroundStyle(Tema.tintaSuave).padding(.top, 4)
            }
            .padding(.vertical, 4)
            ForEach(cimas.filter { !$0["ob"].isEmpty || !$0["ap"].isEmpty || !$0["es"].isEmpty || !$0["qu"].isEmpty }) { c in
                VStack(alignment: .leading, spacing: 6) {
                    Text([c["t"], c["an"]].filter { !$0.isEmpty }.joined(separator: " · ")).font(.subheadline.weight(.semibold))
                    ForEach([("ob", "cq_r_dificil"), ("es", "cq_r_como"), ("qu", "cq_r_apoyo"), ("ap", "cq_r_aprendiste")].filter { !c[$0.0].isEmpty }, id: \.0) { k, n in
                        VStack(alignment: .leading, spacing: 1) { Text(L(n)).font(.caption).foregroundStyle(Tema.tintaSuave); Text(c[k]).font(.subheadline) }
                    }
                }
                .padding(.vertical, 2)
            }
        } header: { Text(L("cq_dif_t")) }
    }

    private func cuenta(_ t: String, _ sub: String, _ lista: [(texto: String, cimas: [String])], _ vacio: String) -> some View {
        Section {
            if lista.isEmpty { Text(vacio).font(.footnote).foregroundStyle(Tema.tintaSuave) }
            ForEach(Array(lista.prefix(12).enumerated()), id: \.offset) { _, e in
                let repite = e.cimas.count > 1
                HStack {
                    Text(e.texto).font(.subheadline.weight(repite ? .semibold : .regular))
                    Spacer()
                    Text(e.cimas.count == 1 ? L("cq_una_cima") : L("cq_n_cimas", e.cimas.count))
                        .font(.caption.monospacedDigit().weight(repite ? .semibold : .regular)).foregroundStyle(repite ? Tema.burdeos : Tema.tintaSuave)
                }
                .accessibilityElement(children: .combine)
            }
        } header: { Text(t) } footer: { Text(sub) }
    }
}

struct CimaEditable: Identifiable { let cima: CimaConquistada?; var id: String { cima?.id ?? "nueva" } }

/// El formulario de una cima: qué lograste, el ámbito, el año y los seis detalles.
private struct FormCimaVista: View {
    @Environment(\.dismiss) private var cerrar
    let cima: CimaConquistada?
    let alGuardar: ([String: String]) -> Void
    @State private var v: [String: String] = [:]
    @State private var error: String?

    private func b(_ k: String) -> Binding<String> { Binding(get: { v[k] ?? "" }, set: { v[k] = $0; error = nil }) }

    var body: some View {
        NavigationStack {
            Form {
                Section(L("cq_que")) {
                    TextField(L("cq_que_ph"), text: b("t"), axis: .vertical)
                }
                Section(L("cq_ambito")) {
                    Picker(L("cq_ambito"), selection: b("a")) {
                        Text("—").tag("")
                        ForEach(CimaConquistada.ambitos, id: \.0) { a0, n in Text(L(n)).tag(a0) }
                    }
                    .pickerStyle(.menu)
                    TextField(L("cq_anio"), text: Binding(get: { v["an"] ?? "" }, set: { v["an"] = String($0.filter(\.isNumber).prefix(4)); error = nil }))
                        .keyboardType(.numberPad).monospacedDigit()
                }
                ForEach(CimaConquistada.detalles, id: \.0) { k, n, ph in
                    Section(L(n)) { TextField(L(ph), text: b(k), axis: .vertical).lineLimit(2...6) }
                }
                if let error { Section { Text(error).foregroundStyle(Tema.burdeos).font(.footnote) } }
            }
            .scrollContentBackground(.hidden)
            .fondoPapel()
            .navigationTitle(L(cima == nil ? "cq_nueva_t" : "cq_editar_t"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("cq_guardar")) {
                        let an = v["an"] ?? ""
                        if (v["t"] ?? "").trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { error = L("cq_falta_titulo") }
                        else if !an.isEmpty && an.count != 4 { error = L("cq_falta_anio") }
                        else { alGuardar(v); cerrar() }
                    }
                }
            }
            .onAppear { if v.isEmpty { v = cima?.campos ?? [:] } }
        }
    }
}
