import SwiftUI

/// El plan de acción de una meta (o de un propósito, en la Brújula general): sus tareas con su casilla, agregar y quitar.
/// Igual que PlanMetaEditor en Android y planMetaHtml en la web.
struct PlanAccionLista: View {
    @Environment(Almacen.self) private var a
    let ref: PlanRef
    var color: Color = Tema.burdeos
    @State private var nuevo = ""
    @State private var nuevos: [Int: String] = [:]   // lo que se escribe para agregar, por grupo (sub-meta o -1)
    @FocusState private var escribiendo: Bool
    var body: some View {
        let _ = a.version
        let ps = PlanAccion.pasos(a, ref), hechos = ps.filter(\.h).count
        List {
            Section {
                Text(ref.titulo).font(Tema.serif(.headline)).foregroundStyle(Tema.tinta)
                if ps.isEmpty {
                    Text(L("plan_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                } else {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L("plan_hechos", hechos, ps.count)).font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                        Avance(valor: Double(hechos) / Double(ps.count), color: color, alto: 4)
                    }
                }
            }
            let subs = PlanAccion.subMetas(a, ref), validos = Set(subs.map(\.0))
            let conIndice = Array(ps.enumerated())
            if subs.isEmpty {
                Section(L("plan_accion")) { filas(conIndice, subs); campo(-1, nil) }
            } else {
                Section { Text(L("plan_por_submeta")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                ForEach(subs, id: \.0) { (i, t) in
                    let lista = conIndice.filter { $0.element.s == i }
                    Section { filas(lista, subs); campo(i, i) } header: {
                        HStack { Text("\(i + 1). \(t)"); Spacer(); Text(lista.isEmpty ? L("plan_sin_pasos") : L("plan_hechos", lista.filter(\.element.h).count, lista.count)).monospacedDigit() }
                    }
                }
                let generales = conIndice.filter { !validos.contains($0.element.s ?? -1) }
                if !generales.isEmpty {
                    Section(L("plan_toda_meta")) { filas(generales, subs); campo(-1, nil) }
                }
            }
        }
        .scrollContentBackground(.hidden)
        .fondoPapel()
        .navigationTitle(L("plan_accion"))
        .navigationBarTitleDisplayMode(.inline)
        .sensoryFeedback(.selection, trigger: hechos)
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

/// La línea discreta del plan al pie de un campamento: «Plan de acción · 2 de 5» y la tarea que sigue (igual que la web y Android).
struct LineaPlanCamp: View {
    @Environment(Almacen.self) private var a
    let ref: PlanRef, color: Color, nombre: String
    let abrir: () -> Void
    var body: some View {
        let ps = PlanAccion.pasos(a, ref), n = ps.count, h = ps.filter(\.h).count, listo = n > 0 && h == n
        Button(action: abrir) {
            HStack(alignment: .center, spacing: 10) {
                Image(systemName: listo ? "checkmark" : "list.bullet").font(.subheadline.weight(.semibold)).foregroundStyle(color).frame(width: 20)
                VStack(alignment: .leading, spacing: 3) {
                    Text(n == 0 ? L("plan_accion") : L("bja_plan", h, n)).font(.caption.weight(.bold).monospacedDigit()).foregroundStyle(color)
                    Text(n == 0 ? L("bja_plan_vacio") : listo ? L("bja_plan_listo") : L("bja_plan_sig", ps.first { !$0.h }?.t ?? ""))
                        .font(.subheadline).foregroundStyle(listo ? Tema.tintaSuave : Tema.tinta).lineLimit(2).multilineTextAlignment(.leading)
                    if n > 0 { Avance(valor: Double(h) / Double(n), color: color, alto: 3).padding(.top, 2) }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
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
