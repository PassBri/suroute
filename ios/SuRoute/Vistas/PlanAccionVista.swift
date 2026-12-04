import SwiftUI

/// El plan de acción de una meta (o de un propósito, en la Brújula general): sus tareas con su casilla, agregar y quitar.
/// Igual que PlanMetaEditor en Android y planMetaHtml en la web.
struct PlanAccionLista: View {
    @Environment(Almacen.self) private var a
    let ref: PlanRef
    var color: Color = Tema.burdeos
    @State private var nuevo = ""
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
            Section(L("plan_accion")) {
                ForEach(Array(ps.enumerated()), id: \.offset) { i, p in
                    Button { withAnimation(.snappy) { PlanAccion.alternar(a, ref, i) } } label: {
                        HStack(alignment: .firstTextBaseline, spacing: 12) {
                            Image(systemName: p.h ? "checkmark.square.fill" : "square").font(.title3).foregroundStyle(color)
                            Text(p.t).foregroundStyle(p.h ? Tema.tintaSuave : Tema.tinta).frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(p.h ? .isSelected : [])
                }
                .onDelete { idx in idx.sorted(by: >).forEach { PlanAccion.quitar(a, ref, $0) } }
                HStack {
                    TextField(L("nuevo_paso"), text: $nuevo, axis: .vertical).lineLimit(1...3).focused($escribiendo)
                        .submitLabel(.done).onSubmit(agregar)
                    Button(L("submeta_agregar"), action: agregar).disabled(nuevo.trimmingCharacters(in: .whitespaces).isEmpty)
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
