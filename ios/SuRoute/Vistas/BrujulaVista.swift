import SwiftUI

/// La Brújula de la Cima en iPhone. El 9: la cumbre y los 8 campamentos como rosa de los vientos.
/// El 81: un campamento a la vez en grande, con sus 8 pasos, y se pasa al siguiente deslizando.
struct BrujulaVista: View {
    @Environment(Almacen.self) private var a
    @State private var anio: Int? = nil
    @State private var capa = 9
    @State private var campamento = 0
    @State private var editando: EditarPaso?
    @State private var pdf: URL?
    @State private var armando = false
    @State private var firmas = false
    @State private var companero = false
    @State private var conquistas = false
    /// Copiar a este año: 0 = la Brújula general; un año = la de ese año. Pide confirmar si el año ya tiene algo.
    @State private var copiarDe: Int?
    @State private var avisoCopia: String?
    init(abrir81: Bool = false, anio: Int? = nil) { _capa = State(initialValue: abrir81 ? 81 : 9); _anio = State(initialValue: anio) }

    private func pedirCopia(_ y: Int, _ de: Int) { if Brujula(a, anio: y).vacia { copiar(y, de) } else { copiarDe = de } }
    private func copiar(_ y: Int, _ de: Int) {
        let n = Brujula.copiar(a, a: y, de: de == 0 ? nil : de)
        copiarDe = nil
        avisoCopia = de == 0 ? L("bja_copiada", y, n) : L("bja_copiada_de", y, n, de)
    }

    var body: some View {
        let _ = a.version
        let b = Brujula(a, anio: anio)
        let (escritos, hechos) = b.cuenta(a)
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    Picker(L("ios_vista"), selection: $capa.animation(.snappy)) {
                        Text(L("vision_nivel_numero", 9)).tag(9)
                        Text(L("vision_nivel_numero", 81)).tag(81)
                    }
                    .pickerStyle(.segmented)
                    // Avance general (igual que la web y Android): el promedio de los 64 pasos
                    let total = Int((Double(b.campamentos.compactMap { $0 }.map { b.pct(a, $0) }.reduce(0, +)) / 8).rounded())
                    VStack(spacing: 6) {
                        HStack(alignment: .firstTextBaseline) {
                            Text(anio == nil ? L("ios_avance_paso") : L("bja_avance_anio")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                            Spacer()
                            Text("\(total) %").font(Tema.serif(.title2, .bold).monospacedDigit()).foregroundStyle(Tema.burdeos)
                        }
                        Avance(valor: Double(total) / 100, color: Tema.burdeos, alto: 4)
                        Text(L("ios_pasos_cuenta", hechos, escritos)).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    }
                    .padding(.horizontal, 14).padding(.vertical, 12)
                    .background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .accessibilityElement(children: .combine)
                    if capa == 9 {
                        Rosa(b: b) { i in withAnimation(.snappy) { campamento = i; capa = 81 } }
                    } else {
                        Campamentos(b: b, sel: $campamento) { c, p in editando = EditarPaso(casilla: c, paso: p) }
                    }
                }
                .padding(.horizontal, 16).padding(.bottom, 24)
            }
            .fondoPapel()
            .navigationTitle(anio.map { L("brujula_de_anio", $0) } ?? L("ios_tab_brujula"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Picker(L("bj_tus_brujulas"), selection: $anio) {
                            Text(L("brujula_general")).tag(Int?.none)
                            // Los años con Brújula, y este año y el siguiente para poder crearla copiando
                            let hoyA = Calendar.current.component(.year, from: Date())
                            ForEach(Array(Set(Brujula.anios(a) + [hoyA, hoyA + 1])).sorted(), id: \.self) { y in Text(String(y)).tag(Int?.some(y)) }
                        }
                        if let y = anio {
                            Section {
                                if !Brujula(a, anio: nil).vacia { Button { pedirCopia(y, 0) } label: { Label(L("bja_copiar"), systemImage: "doc.on.doc") } }
                                if !Brujula(a, anio: y - 1).vacia { Button { pedirCopia(y, y - 1) } label: { Label(L("bja_copiar_de", y - 1), systemImage: "doc.on.doc") } }
                            }
                        }
                    } label: { Label(L("bj_tus_brujulas"), systemImage: "calendar") }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    // El informe completo o el resumen ejecutivo (dos páginas: el resumen y la Brújula 9×9)
                    Menu {
                        Button { armando = true; Task { pdf = await InformeBrujula.pdf(a, anio: anio); armando = false } } label: { Label(L("ib_boton"), systemImage: "arrow.down.circle") }
                        Button { armando = true; Task { pdf = await InformeBrujula.pdf(a, anio: anio, resumen: true); armando = false } } label: { Label(L("ib_resumen"), systemImage: "arrow.down.circle") }
                    } label: { if armando { ProgressView() } else { Image(systemName: "arrow.down.circle") } }
                    .disabled(armando)
                    .accessibilityLabel(TapasInforme.grupo("bru", "descargar"))
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Button { conquistas = true } label: { Label(L("cq_boton"), systemImage: "flag") }
                        Button { companero = true } label: { Label(L("cp_titulo"), systemImage: "heart") }
                        Button { firmas = true } label: { Label(TapasInforme.grupo("fir", "boton"), systemImage: "signature") }
                    } label: { Image(systemName: "ellipsis.circle") }
                }
                ToolbarItem(placement: .topBarTrailing) { BotonPerfil() }
            }
            .sheet(item: $editando) { e in EditorPaso(b: b, e: e).presentationDetents([.medium]) }
            .confirmationDialog(L("bja_reemplazar", anio ?? 0), isPresented: Binding(get: { copiarDe != nil }, set: { if !$0 { copiarDe = nil } }), titleVisibility: .visible) {
                Button(copiarDe == 0 ? L("bja_copiar") : L("bja_copiar_de", copiarDe ?? 0)) { if let y = anio, let de = copiarDe { copiar(y, de) } }
                Button(L("cancelar"), role: .cancel) { copiarDe = nil }
            }
            .alert(avisoCopia ?? "", isPresented: Binding(get: { avisoCopia != nil }, set: { if !$0 { avisoCopia = nil } })) { Button("OK") { avisoCopia = nil } }
            .sheet(item: $pdf) { HojaCompartir(url: $0) }
            .sheet(isPresented: $firmas) { FirmasVista(sec: "brujula") }
            .sheet(isPresented: $conquistas) { CimasConquistadasVista() }
            .sheet(isPresented: $companero) { CompaneroVista(cumbre: b.cumbre.map { $0.afirmacion.isEmpty ? $0.titulo : $0.afirmacion } ?? Perfil(a).cumbre) }
        }
    }
}

struct EditarPaso: Identifiable { let casilla: Casilla; let paso: Int; var id: String { "\(casilla.clave)#\(paso)" } }

/// El 9: 3×3 con la cumbre al centro.
private struct Rosa: View {
    @Environment(Almacen.self) private var a
    let b: Brujula
    let abrir: (Int) -> Void
    var body: some View {
        // Las 8 posiciones del anillo (0,1,2,3,5,6,7,8) en el orden de los campamentos fijos
        let anillo = [0, 1, 2, 3, 5, 6, 7, 8]
        Grid(horizontalSpacing: 8, verticalSpacing: 8) {
            ForEach(0..<3, id: \.self) { f in
                GridRow {
                    ForEach(0..<3, id: \.self) { col in
                        let pos = f * 3 + col
                        if pos == 4 { TarjetaCumbre(c: b.cumbre) }
                        else if let i = anillo.firstIndex(of: pos) {
                            Button { abrir(i) } label: { TarjetaCampamento(cod: Campamento.fijos[i], c: b.campamentos[i], b: b) }
                                .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
    }
}

private struct TarjetaCumbre: View {
    let c: Casilla?
    var body: some View {
        VStack(spacing: 6) {
            Image(systemName: "flag.fill").font(.caption).foregroundStyle(Tema.sobreColor.opacity(0.8))
            Text(c?.afirmacion.isEmpty == false ? c!.afirmacion : L("mandala_cumbre"))
                .font(Tema.serif(.caption, .semibold)).foregroundStyle(Tema.sobreColor).multilineTextAlignment(.center).lineLimit(5).minimumScaleFactor(0.8)
        }
        .padding(8)
        .frame(maxWidth: .infinity, minHeight: 112)
        .aspectRatio(1, contentMode: .fit)
        .background(Tema.burdeos, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .accessibilityElement(children: .combine)
    }
}

private struct TarjetaCampamento: View {
    @Environment(Almacen.self) private var a
    let cod: String, c: Casilla?, b: Brujula
    var body: some View {
        let color = Tema.eje(cod)
        let (e, h) = c.map { b.cuenta(a, $0) } ?? (0, 0)
        VStack(alignment: .leading, spacing: 4) {
            Text(Campamento.nombre(cod)).font(.caption2.weight(.bold)).foregroundStyle(color).lineLimit(1).minimumScaleFactor(0.7)
            Text(c?.afirmacion.isEmpty == false ? c!.afirmacion : (c?.titulo ?? L("mandala_campamento_vacio")))
                .font(.caption).foregroundStyle(c == nil ? Tema.tintaSuave : Tema.tinta).lineLimit(4).minimumScaleFactor(0.85)
            Spacer(minLength: 0)
            if c != nil {
                HStack(spacing: 4) {
                    Avance(valor: Double(h) / 8, color: color, alto: 3)
                    Text("\(h)/\(max(e, h))").font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                }
            }
        }
        .padding(8)
        .frame(maxWidth: .infinity, minHeight: 112, alignment: .topLeading)
        .aspectRatio(1, contentMode: .fit)
        .background(color.opacity(0.10), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(color.opacity(0.25)))
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
        .accessibilityHint(Text(L("ios_ver_pasos")))
    }
}

/// El 81 en el teléfono: un campamento a la vez, deslizando de lado (en el orden de los rumbos).
private struct Campamentos: View {
    let b: Brujula
    @Binding var sel: Int
    let editar: (Casilla, Int) -> Void
    var body: some View {
        VStack(spacing: 10) {
            TabView(selection: $sel) {
                ForEach(0..<8, id: \.self) { i in
                    BloqueCampamento(b: b, i: i, editar: editar).tag(i).padding(.horizontal, 2)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .frame(height: 560)
            HStack(spacing: 6) {
                ForEach(0..<8, id: \.self) { i in
                    Circle().fill(i == sel ? Tema.eje(Campamento.fijos[i]) : Tema.linea).frame(width: i == sel ? 8 : 6, height: i == sel ? 8 : 6)
                }
            }
            .accessibilityHidden(true)
        }
    }
}

private struct BloqueCampamento: View {
    @Environment(Almacen.self) private var a
    let b: Brujula, i: Int
    let editar: (Casilla, Int) -> Void
    @State private var plan: PlanRef?
    var body: some View {
        let cod = Campamento.fijos[i], color = Tema.eje(cod)
        Hoja {
            HStack {
                Text(Campamento.rumbos[i]).font(.caption.monospaced().weight(.bold)).foregroundStyle(color)
                Text(Campamento.nombre(cod)).font(.headline)
                Spacer()
                if let c = b.campamentos[i] {
                    let (_, h) = b.cuenta(a, c)
                    Text("\(h)/8 · \(b.pct(a, c)) %").font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                }
            }
            if let c = b.campamentos[i] {
                Text(c.afirmacion.isEmpty ? c.titulo : c.afirmacion).font(Tema.serif(.subheadline)).foregroundStyle(Tema.tintaSuave)
                // Los 8 pasos en el sentido del reloj, con el campamento al centro (como en el 9×9)
                let reloj = [0, 1, 2, 5, 8, 7, 6, 3]
                Grid(horizontalSpacing: 6, verticalSpacing: 6) {
                    ForEach(0..<3, id: \.self) { f in
                        GridRow {
                            ForEach(0..<3, id: \.self) { col in
                                let pos = f * 3 + col
                                if pos == 4 {
                                    Text(Campamento.nombre(cod)).font(.caption.weight(.bold)).foregroundStyle(Tema.sobreColor).multilineTextAlignment(.center)
                                        .padding(4).frame(maxWidth: .infinity, minHeight: 92).background(color, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                } else if let p = reloj.firstIndex(of: pos) {
                                    Button { editar(c, p) } label: { CeldaPaso(texto: b.paso(a, c, p), hecho: b.hecho(a, c, p), pct: b.pct(a, c, p), n: p + 1, color: color) }
                                        .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                }
                // El plan de acción de su meta (el «cómo»): cuántas tareas van y cuál sigue (igual que la web y Android)
                if let r = PlanAccion.ref(a, anio: b.anio, cod: cod) {
                    LineaPlanCamp(ref: r, color: color, nombre: Campamento.nombre(cod)) { plan = r }
                }
            } else {
                Text(L("mandala_campamento_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                    .frame(maxWidth: .infinity, minHeight: 200)
            }
        }
        .sheet(item: $plan) { r in PlanAccionHoja(ref: r, color: color).presentationDetents([.medium, .large]) }
    }
}

private struct CeldaPaso: View {
    let texto: String, hecho: Bool, pct: Int, n: Int, color: Color
    var body: some View {
        let vacio = texto.trimmingCharacters(in: .whitespaces).isEmpty
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text("\(n)").font(.caption2.monospacedDigit().weight(.bold)).foregroundStyle(hecho ? Tema.sobreColor : color)
                Spacer()
                if hecho { Image(systemName: "checkmark").font(.caption2.weight(.bold)).foregroundStyle(Tema.sobreColor) }
                else if pct > 0 { Text("\(pct) %").font(.caption2.monospacedDigit().weight(.semibold)).foregroundStyle(color) }
            }
            Text(vacio ? "+" : texto).font(.caption2).foregroundStyle(hecho ? Tema.sobreColor : (vacio ? Tema.tintaSuave : Tema.tinta))
                .lineLimit(4).multilineTextAlignment(.leading)
            Spacer(minLength: 0)
            if !hecho && pct > 0 {
                Capsule().fill(color.opacity(0.18)).frame(height: 3)
                    .overlay(alignment: .leading) { GeometryReader { g in Capsule().fill(color).frame(width: g.size.width * CGFloat(pct) / 100) } }
            }
        }
        .padding(6)
        .frame(maxWidth: .infinity, minHeight: 92, alignment: .topLeading)
        .background(hecho ? color : color.opacity(0.08), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
        .accessibilityLabel(Text(L("mandala_paso", n) + ". " + (vacio ? L("ios_paso_vacio") : texto) + (hecho ? ". " + L("mandala_paso_hecho") : (pct > 0 ? ". \(pct) %" : ""))))
    }
}

/// Escribir un paso y marcarlo cumplido.
private struct EditorPaso: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let b: Brujula, e: EditarPaso
    @State private var texto = ""
    @State private var hecho = false
    @State private var pct: Double = 0
    var body: some View {
        let vacio = texto.trimmingCharacters(in: .whitespaces).isEmpty
        NavigationStack {
            Form {
                Section(Campamento.nombre(Campamento.fijos[b.campamentos.firstIndex(of: e.casilla) ?? 0])) {
                    TextField(L("ios_paso_vacio"), text: $texto, axis: .vertical).lineLimit(2...5)
                }
                // Cuándo y dónde (Gollwitzer, 1999): la cita para dar este paso, con el ejemplo de su campamento
                if !hecho {
                    Section { SiEntoncesVista.paso(e.casilla.clave, e.paso, Campamento.fijos[b.campamentos.firstIndex(of: e.casilla) ?? 0]) }
                }
                Section { Toggle(L("mandala_paso_hecho"), isOn: $hecho).disabled(vacio).onChange(of: hecho) { _, si in if si { pct = 100 } else if pct >= 100 { pct = 95 } } }
                // El porcentaje de avance (igual que Android y la web): 100 lo deja cumplido
                Section(L("ios_avance_paso")) {
                    HStack {
                        // − y + de a 1 % para llegar a cualquier número (67 %, por ejemplo)
                        Button { pct = max(0, pct - 1) } label: { Image(systemName: "minus.circle") }.buttonStyle(.borderless).accessibilityLabel(L("bja_menos_uno"))
                        Slider(value: $pct, in: 0...100, step: 1).tint(Tema.eje(Campamento.fijos[b.campamentos.firstIndex(of: e.casilla) ?? 0]))
                            .onChange(of: pct) { _, v in hecho = v >= 100 }
                        Button { pct = min(100, pct + 1) } label: { Image(systemName: "plus.circle") }.buttonStyle(.borderless).accessibilityLabel(L("bja_mas_uno"))
                        Text("\(Int(pct)) %").font(.body.monospacedDigit()).frame(minWidth: 52, alignment: .trailing)
                    }
                }
                .disabled(vacio)
            }
            .navigationTitle(L("mandala_paso", e.paso + 1))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("guardar")) {
                        Brujula.escribirPaso(a, e.casilla, e.paso, texto)
                        if !vacio && Int(pct) != b.pct(a, e.casilla, e.paso) { Brujula.ponerPct(a, e.casilla, e.paso, Int(pct)) }
                        else if b.hecho(a, e.casilla, e.paso) != hecho { Brujula.alternarHecho(a, e.casilla, e.paso, hecho && !vacio) }
                        cerrar()
                    }.bold()
                }
            }
            .onAppear { texto = b.paso(a, e.casilla, e.paso); hecho = b.hecho(a, e.casilla, e.paso); pct = Double(b.pct(a, e.casilla, e.paso)) }
        }
    }
}
