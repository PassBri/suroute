import SwiftUI

/// El plan de acción de una meta (o de un propósito, en la Brújula general): sus tareas con su casilla, agregar y quitar.
/// Igual que PlanMetaEditor en Android y planMetaHtml en la web.
struct PlanAccionLista: View {
    @Environment(Almacen.self) private var a
    let ref: PlanRef
    var color: Color = Tema.burdeos
    @State private var nuevo = ""
    @State private var nuevos: [Int: String] = [:]   // lo que se escribe para agregar, por grupo (sub-meta o -1)
    @State private var fechaDe: Int?                  // la sub-meta cuyas fechas se están eligiendo
    @State private var abiertas: Set<Int> = []        // las sub-metas con su plan abierto (-1: toda la meta)
    @FocusState private var escribiendo: Bool
    var body: some View {
        let _ = a.version
        let ps = PlanAccion.pasos(a, ref), hechos = ps.filter(\.h).count
        List {
            // La meta del año en tarjetas (igual que la web y Android): la meta, cada sub-meta con su plan, seguimiento y meses
            if !ref.general, let md = metaDoc() {
                let k = md.0, d = md.1
                Section {
                    Text(d.t("titulo")).font(Tema.serif(.title3)).foregroundStyle(Tema.tinta)
                    BotonFechas(titulo: d.t("titulo"), actual: FechasSub.Rango(i: FechasSub.deMs(d.i("fechaInicio")), f: FechasSub.deMs(d.i("fechaFin"))),
                                sugerido: FechasSub.anios(d.i("anio") ?? Fecha.anio, d.i("anio") ?? Fecha.anio)) { r in
                        a.cambiar("meta_anio", k, ["fechaInicio": FechasSub.aMs(r.i), "fechaFin": FechasSub.aMs(r.f)])
                    }
                    if !ps.isEmpty {
                        VStack(alignment: .leading, spacing: 6) {
                            Text(L("plan_hechos", hechos, ps.count)).font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                            Avance(valor: Double(hechos) / Double(ps.count), color: color, alto: 4)
                        }
                    }
                } header: { Label(L("mc_la_meta"), systemImage: "flag") }
            }
            if ref.general { Section {
                Text(ref.titulo).font(Tema.serif(.headline)).foregroundStyle(Tema.tinta)
                if ps.isEmpty {
                    Text(L("plan_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                } else {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L("plan_hechos", hechos, ps.count)).font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                        Avance(valor: Double(hechos) / Double(ps.count), color: color, alto: 4)
                    }
                }
            } }
            let subs = PlanAccion.subMetas(a, ref), validos = Set(subs.map(\.0))
            let conIndice = Array(ps.enumerated())
            if subs.isEmpty {
                Section(L("plan_accion")) { filas(conIndice, subs); campo(-1, nil) }
            } else {
                // Cada sub-meta es una tarjeta: su plan se abre al tocar «Plan de acción»
                // Cada sub-meta en una fila compacta (igual que la web y Android): su número (✓ al ganarla), el chip del plan y sus fechas
                Section {
                    ForEach(subs, id: \.0) { (i, t) in
                        let lista = conIndice.filter { $0.element.s == i }
                        filaSub(i, t, lista)
                        if abiertas.contains(i) { filas(lista, subs); campo(i, i) }
                    }
                } header: { Label(L("mc_tab_sub"), systemImage: "safari") }
                let generales = conIndice.filter { !validos.contains($0.element.s ?? -1) }
                if !generales.isEmpty {
                    Section(L("plan_toda_meta")) {
                        botonPlan(-1, generales)
                        if abiertas.contains(-1) { filas(generales, subs); campo(-1, nil) }
                    }
                }
            }
            if !ref.general, let md = metaDoc() {
                let k = md.0, d = md.1
                Section {
                    CampoMeta(titulo: L("mc_indicador"), valor: d.t("indicador")) { a.cambiar("meta_anio", k, ["indicador": .texto($0)]) }
                    CampoMeta(titulo: L("proxima_accion"), valor: d.t("proximaAccion")) { a.cambiar("meta_anio", k, ["proximaAccion": .texto($0)]) }
                    CampoMeta(titulo: L("mc_evidencia"), valor: d.t("observable")) { a.cambiar("meta_anio", k, ["observable": .texto($0)]) }
                    CampoMeta(titulo: L("obstaculo_principal"), valor: d.t("obstaculo")) { a.cambiar("meta_anio", k, ["obstaculo": .texto($0)]) }
                } header: { Label(L("mc_tab_seg"), systemImage: "chart.line.uptrend.xyaxis") }
                Section {
                    let meses = (a.docs["meta_mes"] ?? [:]).values.filter { $0.i("metaAnualId") == Int(ref.num) }
                        .sorted { ($0.i("anio") ?? 0, $0.i("mes") ?? 0) < ($1.i("anio") ?? 0, $1.i("mes") ?? 0) }
                    if meses.isEmpty { Text(L("mc_meses_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
                    ForEach(Array(meses.enumerated()), id: \.offset) { _, x in
                        let dias = x.t("dias").split(separator: ",").filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }.count
                        HStack {
                            Text(Fecha.nombreMes(x.i("mes") ?? 1) + " " + String(x.i("anio") ?? Fecha.anio))
                            Spacer()
                            Text(L("mc_mes_dias", dias, x.i("objetivoDias") ?? 20)).font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                        }
                    }
                } header: { Label(L("mc_meses"), systemImage: "calendar") }
            }
        }
        .scrollContentBackground(.hidden)
        .fondoPapel()
        .navigationTitle(L("plan_accion"))
        .navigationBarTitleDisplayMode(.inline)
        .sensoryFeedback(.selection, trigger: hechos)
        .sheet(item: Binding(get: { fechaDe.map { SubSel(n: $0) } }, set: { fechaDe = $0?.n })) { sel in
            let txt = PlanAccion.subMetas(a, ref).first { $0.0 == sel.n }?.1 ?? ""
            EditorFechas(titulo: txt, actual: FechasSub.leer(a, "a", ref.num)[sel.n] ?? FechasSub.Rango(i: nil, f: nil), sugerido: sugerido(),
                         listo: { FechasSub.poner(a, "a", ref.num, sel.n, $0) })
        }
    }
    private struct SubSel: Identifiable { let n: Int; var id: Int { n } }

    /// El documento de la meta del año (clave y datos).
    @MainActor private func metaDoc() -> (String, Doc)? {
        (a.docs["meta_anio"] ?? [:]).first { $0.value.i("id") == Int(ref.num) }.map { ($0.key, $0.value) }
    }

    /// La fila de una sub-meta: número que se vuelve ✓ al ganarla, su texto, el chip «Plan 1/3» y su ícono de fechas.
    @MainActor private func filaSub(_ i: Int, _ t: String, _ lista: [EnumeratedSequence<[PasoPlan]>.Element]) -> some View {
        let g = ganada(i), h = lista.filter(\.element.h).count, abierto = abiertas.contains(i)
        let rango = FechasSub.leer(a, "a", ref.num)[i], txt = rango.flatMap { FechasSub.texto($0) }
        return HStack(spacing: 8) {
            Button { withAnimation(.snappy) { alternarGanada(i) } } label: {
                ZStack {
                    Circle().fill(g ? color : Color.clear)
                    Circle().strokeBorder(g ? color : Tema.linea, lineWidth: 1.5)
                    if g { Image(systemName: "checkmark").font(.caption.weight(.bold)).foregroundStyle(Tema.sobreColor) }
                    else { Text("\(i + 1)").font(.caption.weight(.semibold).monospacedDigit()).foregroundStyle(Tema.tintaSuave) }
                }
                .frame(width: 30, height: 30).frame(width: 44, height: 44)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("\(i + 1). \(t)")
            .accessibilityAddTraits(g ? .isSelected : [])
            VStack(alignment: .leading, spacing: 1) {
                Text(t).font(.subheadline.weight(.medium)).strikethrough(g, color: Tema.tintaSuave).foregroundStyle(g ? Tema.tintaSuave : Tema.tinta).lineLimit(2)
                if let txt { Text(txt).font(.caption2.monospacedDigit()).foregroundStyle(Tema.burdeos) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button { withAnimation(.snappy) { if abierto { abiertas.remove(i) } else { abiertas.insert(i) } } } label: {
                HStack(spacing: 3) {
                    Image(systemName: "list.bullet")
                    Text(lista.isEmpty ? L("plan_corto") : "\(h)/\(lista.count)").monospacedDigit()
                    Image(systemName: abierto ? "chevron.up" : "chevron.down").font(.caption2.weight(.bold))
                }
                .font(.caption.weight(.semibold)).foregroundStyle(Tema.tinta)
                .padding(.horizontal, 8).frame(height: 30)
                .background(RoundedRectangle(cornerRadius: 8).fill(abierto ? Tema.oroSuave : Tema.hoja2))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L("plan_accion"))
            Button { fechaDe = i } label: { Image(systemName: txt == nil ? "calendar" : "calendar.badge.clock").frame(width: 36, height: 44) }
                .buttonStyle(.plain).foregroundStyle(txt == nil ? Tema.tintaSuave : Tema.burdeos)
                .accessibilityLabel(L("fechas_de", t))
        }
    }

    /// Ganada: las 8 primeras son los pasos de su campamento en la Brújula; las demás (o sin Brújula), «ganadas:a:<id>».
    @MainActor private func casilla() -> (Brujula, Casilla)? {
        guard let d = metaDoc()?.1, let k = Campamento.fijos.firstIndex(of: d.t("eje")) else { return nil }
        let b = Brujula(a, anio: d.i("anio"))
        guard let c = b.campamentos[k] else { return nil }
        return (b, c)
    }
    @MainActor private func extras() -> Set<Int> { Set(a.respuesta("ganadas:a:\(ref.num)").split(separator: ",").compactMap { Int($0.trimmingCharacters(in: .whitespaces)) }) }
    @MainActor private func ganada(_ i: Int) -> Bool {
        if i < 8, let bc = casilla() { return bc.0.hecho(a, bc.1, i) }
        return extras().contains(i)
    }
    @MainActor private func alternarGanada(_ i: Int) {
        if i < 8, let bc = casilla() { Brujula.alternarHecho(a, bc.1, i, !bc.0.hecho(a, bc.1, i)); return }
        var e = extras(); if e.contains(i) { e.remove(i) } else { e.insert(i) }
        a.responder(PlanAccion.wb, "ganadas:a:\(ref.num)", e.sorted().map(String.init).joined(separator: ","))
    }

    /// «Plan de acción · 1 de 3»: al tocarlo se abren (o cierran) los pasos de esa sub-meta.
    @MainActor private func botonPlan(_ i: Int, _ lista: [EnumeratedSequence<[PasoPlan]>.Element]) -> some View {
        let h = lista.filter(\.element.h).count, abierto = abiertas.contains(i)
        return Button {
            withAnimation(.snappy) { if abierto { abiertas.remove(i) } else { abiertas.insert(i) } }
        } label: {
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 10) {
                    Image(systemName: "list.bullet").foregroundStyle(color)
                    Text(L("plan_accion")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tinta)
                    Spacer()
                    Text(lista.isEmpty ? L("plan_sin_pasos") : L("plan_hechos", h, lista.count)).font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                    Image(systemName: abierto ? "chevron.up" : "chevron.down").font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                }
                if !lista.isEmpty { Avance(valor: Double(h) / Double(lista.count), color: color, alto: 3) }
            }
            .frame(minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(abierto ? .isSelected : [])
    }

    /// Lo que se propone para una sub-meta sin fechas: las fechas de su meta o, si no tiene, su año.
    @MainActor private func sugerido() -> FechasSub.Rango {
        let d = (a.docs["meta_anio"] ?? [:]).values.first { $0.i("id") == Int(ref.num) }
        let r = FechasSub.Rango(i: FechasSub.deMs(d?.i("fechaInicio")), f: FechasSub.deMs(d?.i("fechaFin")))
        if !r.vacio { return r }
        let anio = d?.i("anio") ?? Fecha.anio
        return FechasSub.anios(anio, anio)
    }

    /// El encabezado de una sub-meta: su número y texto, su ícono de fechas (con su rango) y cuántos pasos lleva.
    @MainActor private func cabeza(_ i: Int, _ t: String, _ lista: [EnumeratedSequence<[PasoPlan]>.Element]) -> some View {
        let rango = FechasSub.leer(a, "a", ref.num)[i]
        let txt = rango.flatMap { FechasSub.texto($0) }
        let hechos = lista.filter(\.element.h).count
        let cuenta = lista.isEmpty ? L("plan_sin_pasos") : L("plan_hechos", hechos, lista.count)
        return VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text("\(i + 1). \(t)")
                Spacer()
                Text(cuenta).monospacedDigit()
                Button { fechaDe = i } label: {
                    Image(systemName: txt == nil ? "calendar" : "calendar.badge.clock").frame(minWidth: 44, minHeight: 44)
                }
                .foregroundStyle(txt == nil ? Tema.tintaSuave : Tema.burdeos)
                .accessibilityLabel(L("fechas_de", t))
            }
            if let txt { Text(txt).font(.caption.monospacedDigit()).foregroundStyle(Tema.burdeos) }
        }
    }
    private func agregar() { PlanAccion.agregar(a, ref, nuevo); nuevo = ""; escribiendo = true }

    /// Los pasos de un grupo (con su número en el plan completo): marcar, quitar y cambiar de sub-meta.
    @MainActor @ViewBuilder private func filas(_ lista: [EnumeratedSequence<[PasoPlan]>.Element], _ subs: [(Int, String)]) -> some View {
        ForEach(lista, id: \.offset) { (i, p) in
            Button { withAnimation(.snappy) { PlanAccion.alternar(a, ref, i) } } label: {
                HStack(alignment: .firstTextBaseline, spacing: 12) {
                    Image(systemName: p.h ? "checkmark.square.fill" : "square").font(.title3).foregroundStyle(color)
                    Text(p.t).foregroundStyle(p.h ? Tema.tintaSuave : Tema.tinta).frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: 44).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(p.h ? .isSelected : [])
            .contextMenu {
                if !subs.isEmpty {
                    Button(L("plan_toda_meta")) { PlanAccion.mover(a, ref, i, nil) }
                    ForEach(subs, id: \.0) { (k, t) in Button("\(k + 1). \(t)") { PlanAccion.mover(a, ref, i, k) } }
                }
            }
        }
        .onDelete { idx in idx.map { lista[$0].offset }.sorted(by: >).forEach { PlanAccion.quitar(a, ref, $0) } }
    }
    /// El campo para agregar un paso a un grupo (clave -1: toda la meta).
    @MainActor private func campo(_ clave: Int, _ sub: Int?) -> some View {
        HStack {
            TextField(L("nuevo_paso"), text: Binding(get: { nuevos[clave] ?? "" }, set: { nuevos[clave] = $0 }), axis: .vertical).lineLimit(1...3)
                .submitLabel(.done).onSubmit { agregarA(clave, sub) }
            Button(L("submeta_agregar")) { agregarA(clave, sub) }.disabled((nuevos[clave] ?? "").trimmingCharacters(in: .whitespaces).isEmpty)
        }
    }
    @MainActor private func agregarA(_ clave: Int, _ sub: Int?) { PlanAccion.agregar(a, ref, nuevos[clave] ?? "", sub: sub); nuevos[clave] = "" }
}

/// La hoja del plan, para abrirlo desde la Brújula.
struct PlanAccionHoja: View {
    @Environment(\.dismiss) private var cerrar
    let ref: PlanRef, color: Color
    var body: some View {
        NavigationStack {
            PlanAccionLista(ref: ref, color: color)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("listo")) { cerrar() } } }
        }
    }
}

/// Al pie de un campamento solo dice «Plan de acción» (sin mostrar sus tareas); al tocarla se abre la meta en tarjetas.
struct LineaPlanCamp: View {
    let ref: PlanRef, color: Color, nombre: String
    let abrir: () -> Void
    var body: some View {
        Button(action: abrir) {
            HStack(spacing: 10) {
                Image(systemName: "list.bullet").font(.subheadline.weight(.semibold)).foregroundStyle(color).frame(width: 20)
                Text(L("plan_accion")).font(.subheadline.weight(.bold)).foregroundStyle(color).frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "chevron.right").font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
            }
            .padding(.vertical, 10).padding(.horizontal, 4)
            .frame(minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .overlay(alignment: .top) { Rectangle().fill(color.opacity(0.25)).frame(height: 1) }
        .accessibilityElement(children: .combine)
        .accessibilityHint(Text(L("bja_plan_abrir", nombre)))
    }
}

/// Un campo de texto de la meta que se guarda al terminar de escribir.
struct CampoMeta: View {
    let titulo: String
    let valor: String
    let guardar: (String) -> Void
    @State private var texto = ""
    @FocusState private var foco: Bool
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(titulo).font(.caption).foregroundStyle(Tema.tintaSuave)
            TextField(titulo, text: $texto, axis: .vertical).lineLimit(1...4).focused($foco)
                .onSubmit { if texto != valor { guardar(texto) } }
        }
        .onAppear { texto = valor }
        .onChange(of: foco) { _, f in if !f && texto != valor { guardar(texto) } }
    }
}
