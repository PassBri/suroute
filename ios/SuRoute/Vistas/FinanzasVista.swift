import SwiftUI

/// Ascenso financiero: año › mes › día, con lo que se anota en la misma pantalla del día.
/// Si las finanzas tienen PIN (o cifrado), primero se abren con el PIN o con Face ID.
struct FinanzasVista: View {
    @Environment(Almacen.self) private var a
    @State private var fin = Fin.shared
    @Environment(\.scenePhase) private var fase
    @State private var anio = Fecha.anio
    @State private var ruta: [RutaFin] = []
    @State private var atajo = AtajoWidget.shared

    /// Desde el widget: abrir el día de hoy para anotar (cuando las finanzas ya están abiertas).
    private func abrirAnotar() {
        if atajo.anotar != nil && !fin.cerrado { ruta = [.dia(Fecha.iso())] }
    }

    var body: some View {
        let _ = a.version
        NavigationStack(path: $ruta) {
            Group {
                if fin.cerrado { BloqueoFin() }
                else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 16) {
                            ResumenMes(ym: String(Fecha.iso().prefix(7)))
                            // Registro: todo lo anotado, por año, mes, semana o día
                            NavigationLink(value: RutaFin.registro(.mes, Fecha.iso())) {
                                Hoja {
                                    HStack(spacing: 12) {
                                        Image(systemName: "list.bullet.rectangle").font(.title2).foregroundStyle(Tema.burdeos)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(L("reg_titulo")).font(.headline).foregroundStyle(Tema.tinta)
                                            Text(L("reg_mes_btn_d")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                                        }
                                        Spacer()
                                        Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                            Hoja {
                                HStack {
                                    Text(L("cu_mes_a_mes")).font(.headline)
                                    Spacer()
                                    Picker("", selection: $anio) { ForEach((Fecha.anio - 5)...Fecha.anio, id: \.self) { Text(String($0)).tag($0) } }
                                        .pickerStyle(.menu)
                                }
                                ForEach((1...12).reversed().filter { anio < Fecha.anio || $0 <= Fecha.mes }, id: \.self) { m in
                                    let ym = String(format: "%04d-%02d", anio, m), t = Movs.totales(ym)
                                    NavigationLink(value: RutaFin.mes(ym)) {
                                        FilaPeriodo(titulo: Fecha.nombreMes(m), entro: t.ing, salio: t.gas + t.aho + t.inv + t.gen, disp: t.disp)
                                    }
                                    .buttonStyle(.plain)
                                    if m > 1 { Divider() }
                                }
                            }
                            TopesMesHoja(meses: (1...12).map { String(format: "%04d-%02d", anio, $0) })
                            MontanaFinancieraHoja(ym: String(anio), meses: anio < Fecha.anio ? 12 : Fecha.mes, anual: true)
                            NavigationLink(value: RutaFin.negocios) {
                                Hoja {
                                    HStack(spacing: 12) {
                                        Image(systemName: "bag").font(.title2).foregroundStyle(Tema.burdeos)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(L("ng_titulo")).font(.headline).foregroundStyle(Tema.tinta)
                                            Text(L("ng_bienvenida_t")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                                        }
                                        Spacer()
                                        Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                            // Las tres mochilas y a dónde fue el dinero, de todo el libro (igual que el balance de la web y Android)
                            MochilasHoja(prefijo: "")
                            CategoriasHoja(prefijo: "", escala: .todo, fecha: Fecha.iso())
                            RecortesHoja(anio: Calendar.current.component(.year, from: Date()))
                            EntradasFinanzas()
                        }
                        .padding(.horizontal, 16).padding(.bottom, 24)
                    }
                    .refreshable { await a.traerDeLaNube() }
                }
            }
            .fondoPapel()
            .navigationTitle(L("cu_titulo"))
            .toolbar {
                if !fin.cerrado && (fin.conBloqueo || fin.cifrado) {
                    ToolbarItem(placement: .topBarLeading) { Button { fin.cerrar() } label: { Image(systemName: "lock").accessibilityLabel(L("cu_bloquear_salir")) } }
                }
                ToolbarItem(placement: .topBarTrailing) { BotonPerfil() }
            }
            .navigationDestination(for: RutaFin.self) { r in
                switch r {
                case .mes(let ym): MesFin(ym: ym)
                case .dia(let f): DiaFin(fecha: f)
                case .negocios: NegociosVista()
                case .negocio(let n, let lugar): NegocioVista(neg: n, lugar: lugar)
                case .registro(let e, let f): RegistroFinVista(escala: e, fecha: Fecha.de(f) ?? Date())
                case .registroCat(let e, let f, let c): RegistroFinVista(escala: e, fecha: Fecha.de(f) ?? Date(), cat: c)
                }
            }
            .onChange(of: fase) { _, f in if f == .active { fin.revisarCierre() } else { fin.ultimoUso = min(fin.ultimoUso, Date()) } }
            .onChange(of: atajo.anotar, initial: true) { _, _ in abrirAnotar() }
            .onChange(of: fin.cerrado) { _, _ in abrirAnotar() }
        }
    }
}

enum RutaFin: Hashable { case mes(String), dia(String), negocios, negocio(NegocioItem, String), registro(EscalaReg, String), registroCat(EscalaReg, String, String) }

/// El mes actual en una hoja: lo disponible, lo que entró y salió, y «Registrar hoy».
private struct ResumenMes: View {
    let ym: String
    var body: some View {
        let t = Movs.totales(ym)
        Hoja {
            Text(L("cu_asi_va", Fecha.nombreMes(Fecha.mes))).font(.subheadline).foregroundStyle(Tema.tintaSuave)
            Text(Plata.texto(t.disp)).font(Tema.serif(.largeTitle, .semibold)).foregroundStyle(t.disp < 0 ? Tema.burdeos : Tema.tinta)
                .minimumScaleFactor(0.6).lineLimit(1)
            Text(L("cu_mes_resumen", Plata.texto(t.ing), Plata.texto(t.gas + t.aho + t.inv + t.gen))).font(.footnote).foregroundStyle(Tema.tintaSuave)
            NavigationLink(value: RutaFin.dia(Fecha.iso())) {
                Label(L("cu_registrar_hoy"), systemImage: "plus").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor).controlSize(.large).padding(.top, 4)
        }
    }
}

struct FilaPeriodo: View {
    let titulo: String, entro: Double, salio: Double, disp: Double
    var body: some View {
        HStack {
            Text(titulo).font(.body).foregroundStyle(entro == 0 && salio == 0 ? Tema.tintaSuave : Tema.tinta)
            Spacer()
            if entro != 0 || salio != 0 {
                VStack(alignment: .trailing, spacing: 1) {
                    Text(Plata.texto(disp)).font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(disp < 0 ? Tema.burdeos : Tema.tinta)
                    Text("↓ \(Plata.texto(entro))  ↑ \(Plata.texto(salio))").font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                }
            } else { Text("—").foregroundStyle(Tema.tintaSuave) }
            Image(systemName: "chevron.right").font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
        }
        .frame(minHeight: 44).contentShape(Rectangle())
    }
}

/// Un mes: sus cifras y sus días.
private struct MesFin: View {
    @Environment(Almacen.self) private var a
    let ym: String
    var body: some View {
        let _ = a.version
        let t = Movs.totales(ym)
        let hoy = Fecha.iso()
        let dias = Array(Set(Movs.dias(ym) + (hoy.hasPrefix(ym) ? [hoy] : []))).sorted(by: >)
        List {
            Section { CintaFasesVista(fase: 1) }
            Section {
                Fila(L("cu_ing"), t.ing); Fila(L("cu_gas"), t.gas); Fila(L("cu_aho"), t.aho); Fila(L("cu_inv"), t.inv); Fila(L("cu_gen"), t.gen)
                Fila(L("cu_disp"), t.disp, fuerte: true)
            }
            Section {
                NavigationLink(value: RutaFin.registro(.mes, ym + "-01")) {
                    Label(L("reg_mes_btn", Fecha.nombreMes(Int(ym.suffix(2)) ?? 1).lowercased()), systemImage: "list.bullet.rectangle")
                }
            } footer: { Text(L("reg_mes_btn_d")) }
            Section { MontanaFinancieraHoja(ym: ym).listRowInsets(EdgeInsets()).listRowBackground(Color.clear) }
            Section { MochilasHoja(prefijo: ym).listRowInsets(EdgeInsets()).listRowBackground(Color.clear) }
            Section { CategoriasHoja(prefijo: ym, escala: .mes, fecha: ym + "-01").listRowInsets(EdgeInsets()).listRowBackground(Color.clear) }
            Section { RecortesHoja(anio: Int(ym.prefix(4)) ?? 2026, foco: Int(ym.suffix(2))).listRowInsets(EdgeInsets()).listRowBackground(Color.clear) }
            Section(L("cu_dia_a_dia")) {
                ForEach(dias, id: \.self) { f in
                    let x = Movs.totales(f)
                    NavigationLink(value: RutaFin.dia(f)) {
                        FilaPeriodo(titulo: Fecha.de(f).map { $0.formatted(.dateTime.weekday(.wide).day()) } ?? f, entro: x.ing, salio: x.gas + x.aho + x.inv + x.gen, disp: x.disp)
                    }
                }
                if dias.isEmpty { Text(L("cu_sin_movs_mes")).foregroundStyle(Tema.tintaSuave) }
            }
        }
        .fondoPapel()
        .navigationTitle(Fecha.nombreMes(Int(ym.suffix(2)) ?? 1) + " " + ym.prefix(4))
    }
    @ViewBuilder private func Fila(_ n: String, _ v: Double, fuerte: Bool = false) -> some View {
        HStack { Text(n).fontWeight(fuerte ? .semibold : .regular); Spacer(); Text(Plata.texto(v)).monospacedDigit().fontWeight(fuerte ? .bold : .regular).foregroundStyle(fuerte && v < 0 ? Tema.burdeos : Tema.tinta) }
    }
}

/// El día: anotar aquí mismo (como en la web y Android) y la lista del día, con deslizar para quitar.
struct DiaFin: View {
    @Environment(Almacen.self) private var a
    let fecha: String
    @State private var tipo: TipoMov = .gas
    @State private var monto = ""
    @State private var cat = "alimentacion"
    @State private var concepto = ""
    @State private var anotado = 0
    @State private var repite = false
    @State private var meta = ""
    @State private var nuevoPv = ""
    @State private var editandoPv: Bolsos.Anual?   // un gasto común de la Reserva del año por prever ("categoría|n")
    @State private var deuda = ""
    @State private var creandoCat = false
    @State private var nuevaCat = ""
    @State private var esencial = true
    @State private var alcance: String?
    @State private var quien = ""   // en pareja o en familia: de quién es
    @State private var pagate: Double = 0   // el ingreso recién anotado: Págate primero
    @FocusState private var enMonto: Bool

    var body: some View {
        let _ = a.version
        let movs = Movs.del(fecha), t = Movs.totales(fecha)
        List {
            Section { CintaFasesVista(fase: 2) }
            if pagate > 0 {
                // Págate primero: el día que entra la plata, antes de gastar, se ofrece apartar tu parte (igual que la web y Android)
                Section { PagateAhoraVista(fecha: fecha, ingreso: pagate) { pagate = 0 } }
            }
            Section {
                Picker("", selection: $tipo) { ForEach(TipoMov.allCases) { Text($0.nombre).tag($0) } }
                    .pickerStyle(.segmented)
                    .onChange(of: tipo) { _, n in cat = n.todasCategorias.first ?? "otro" }
                TextField(L("cu_monto"), text: $monto).keyboardType(.decimalPad).font(.title2.monospacedDigit()).focused($enMonto)
                    .onAppear {
                        // Desde el widget: el tipo ya elegido y el teclado en el monto
                        guard let t = AtajoWidget.shared.anotar, let x = TipoMov(rawValue: t) else { return }
                        AtajoWidget.shared.anotar = nil
                        tipo = x; cat = x.todasCategorias.first ?? "otro"
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { enMonto = true }
                    }
                Picker(L("cu_categoria"), selection: $cat) {
                    if tipo == .gas {
                        // Los gastos, agrupados por mochila: lo esencial y lo variable
                        let l = tipo.todasCategorias.filter { $0 != "otro" }
                        Section(L("grp_esencial")) { ForEach(l.filter { Mochilas.de($0) == "verde" }, id: \.self) { Label(tipo.nombreCat($0), systemImage: EstiloBol.simbolo(EstiloBol.de(tipo, $0).ic)).tag($0) } }
                        Section(L("grp_variable")) { ForEach(l.filter { Mochilas.de($0) != "verde" } + ["otro"], id: \.self) { Label(tipo.nombreCat($0), systemImage: EstiloBol.simbolo(EstiloBol.de(tipo, $0).ic)).tag($0) } }
                    } else { ForEach(tipo.todasCategorias, id: \.self) { Label(tipo.nombreCat($0), systemImage: EstiloBol.simbolo(EstiloBol.de(tipo, $0).ic)).tag($0) } }
                    Text("+ " + L("cu_nueva_categoria")).tag("__nueva")
                    // Todo en un solo lugar: dentro de la Reserva del año, cada categoría con sus gastos (los que ya tienes y los más
                    // comunes para preverlos). "pv:<id>" o "pvn:<categoría>|<n>", igual que la web y Android.
                    if tipo == .aho { ReservaOpciones() }
                }
                .onChange(of: cat) { o, n in
                    if n == "__nueva" { cat = o; nuevaCat = "" ; creandoCat = true }
                    else if n.hasPrefix("pvn:") { cat = o; nuevoPv = String(n.dropFirst(4)) }
                    else if n.hasPrefix("pv:"), let x = Bolsos.anuales().first(where: { $0.id == n.dropFirst(3) }) { llenarReserva(x) }
                }
                if tipo == .aho, cat.hasPrefix("pv:"), let x = Bolsos.anuales().first(where: { $0.id == cat.dropFirst(3) }) {
                    InfoReservaVista(x: x) { editandoPv = x }
                }
                // Los conceptos que ya se usaron en este bolsillo, en un menú junto al campo (sin botones que carguen la pantalla)
                let sug = Bolsos.conceptos(tipo, cat)
                HStack {
                    TextField(L("cu_concepto"), text: $concepto)
                    if !sug.isEmpty {
                        Menu { ForEach(sug, id: \.self) { n in Button(n) { concepto = n } } } label: { Image(systemName: "clock.arrow.circlepath").frame(width: 44, height: 44) }
                            .accessibilityLabel(L("sug_usados"))
                    }
                }
                // Las metas a las que puede ir este movimiento: ahorro → ahorrar, inversión → invertir, Dar → dar, gasto en Deudas → pagar una deuda
                let claseMov = tipo == .aho ? "aho" : tipo == .inv ? "inv" : tipo == .gen ? "gen" : tipo == .ing ? "gan" : (tipo == .gas && cat == "deudas" ? "deu" : "")
                let metasMov = MetasFin.lista().filter { $0.clase == claseMov }
                if !metasMov.isEmpty {
                    Picker(L("mf_titulo"), selection: $meta) {
                        Text("—").tag("")
                        ForEach(metasMov) { m in Text(m.nombre).tag(m.id) }
                    }
                }
                if tipo == .gas, cat == "deudas", !Deudas.lista().isEmpty {
                    Picker(L("cu_deuda"), selection: $deuda) {
                        Text("—").tag("")
                        ForEach(Deudas.lista()) { x in Text(x.nombre).tag(x.id) }
                    }
                }
                let personas = Ambito.personas()
                if !personas.isEmpty { QuienPicker(q: $quien, personas: personas) }
                Toggle(L("cu_repite_dia", Int(fecha.suffix(2)) ?? 1), isOn: $repite).tint(Tema.ok)
                Button {
                    let m = Plata.leer(monto); guard m > 0 else { return }
                    let n = concepto.trimmingCharacters(in: .whitespaces)
                    if repite {
                        Fijos.nuevo(t: tipo.rawValue, m: m, c: cat.hasPrefix("pv") ? "reserva" : cat, n: n, fecha: fecha, q: Ambito.personas().isEmpty ? "" : quien)
                    } else {
                        var extra: Doc = [:]
                        if !meta.isEmpty, let mm = MetasFin.lista().first(where: { $0.id == meta }), mm.clase == claseMov { extra["meta"] = .texto(meta); if mm.clase == "deu" && deuda.isEmpty && !mm.deuda.isEmpty { extra["d"] = .texto(mm.deuda) } }
                        if tipo == .gas && cat == "deudas" && !deuda.isEmpty { extra["d"] = .texto(deuda) }
                        if !quien.isEmpty && !Ambito.personas().isEmpty { extra["q"] = .texto(quien) }
                        let pvOk = tipo == .aho && cat.hasPrefix("pv:") ? String(cat.dropFirst(3)) : ""
                        if !pvOk.isEmpty { extra["pv"] = .texto(pvOk) }
                        Movs.agregar(fecha, t: tipo, m: m, c: cat.hasPrefix("pv") ? "reserva" : cat, n: n, extra: extra)
                        if tipo == .ing { withAnimation(.easeOut(duration: 0.25)) { pagate = m } }
                        if !pvOk.isEmpty { Reserva.abono(pvOk, m, fecha: fecha) }
                        alcance = tipo == .gas ? Bolsos.meAlcanza(String(fecha.prefix(7)), cat) : nil   // «¿Me alcanza?»
                    }
                    monto = ""; concepto = ""; repite = false; anotado += 1; enMonto = true
                } label: { Label(L("cu_agregar"), systemImage: "plus").frame(maxWidth: .infinity) }
                    .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor).disabled(Plata.leer(monto) <= 0)
                    .listRowInsets(EdgeInsets(top: 8, leading: 16, bottom: 8, trailing: 16))
                if let alcance { Label(alcance, systemImage: "gauge.with.dots.needle.50percent").font(.footnote).foregroundStyle(Tema.tinta) }
            }
            Section { FilaFrecuentes(fecha: fecha) { anotado += 1 } }
            Section(L("cu_movimientos")) {
                if movs.isEmpty { Text(L("cu_sin_movs_dia")).foregroundStyle(Tema.tintaSuave) }
                ForEach(movs) { m in
                    let tt = TipoMov(rawValue: m.t) ?? .gas
                    HStack(spacing: 12) {
                        Image(systemName: tt.icono).foregroundStyle(tt == .ing ? Tema.ok : Tema.tintaSuave)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(m.n.isEmpty ? tt.nombreCat(m.c) : m.n)
                            Text(Self.detalle(m, tt)).font(.caption).foregroundStyle(Tema.tintaSuave)
                        }
                        Spacer()
                        let nr = Recibos.de(m).count
                        NavigationLink { RecibosVista(fecha: fecha, mov: m) } label: {
                            Image(systemName: nr > 0 ? "paperclip.circle.fill" : "paperclip").foregroundStyle(nr > 0 ? Tema.oro : Tema.tintaSuave)
                        }
                        .buttonStyle(.borderless).fixedSize()
                        .accessibilityLabel(nr > 0 ? L("cu_recibos_n", nr) : L("cu_agregar_recibo"))
                        Text((tt == .ing ? "+" : "−") + Plata.texto(m.m)).monospacedDigit().fontWeight(.semibold).foregroundStyle(tt == .ing ? Tema.ok : Tema.tinta)
                    }
                    .swipeActions { Button(L("cu_quitar"), role: .destructive) { Movs.quitar(fecha, m.id) } }
                    .contextMenu {
                        // En pareja o en familia: cambiar de quién es (en un fijo, cambia el fijo de los meses que vienen)
                        let ps = Ambito.personas()
                        if !ps.isEmpty {
                            Picker(Ambito.s("quien"), selection: Binding(get: { m.q }, set: { Movs.ponerQuien(fecha, m, $0) })) {
                                Text(Ambito.s("hogar")).tag("")
                                ForEach(ps) { Text($0.n).tag($0.id) }
                            }
                        }
                    }
                }
                if !movs.isEmpty {
                    // Lo disponible del mes hasta este día (lo que entró en el mes menos lo que salió hasta hoy), igual que la web y Android
                    let acum = Movs.dias(String(fecha.prefix(7))).filter { $0 <= fecha }.reduce(into: Movs.Totales()) { a, d in for m in Movs.del(d) {
                        switch m.t { case "ing": a.ing += m.m; case "gas": a.gas += m.m; case "aho": a.aho += m.m; case "inv": a.inv += m.m; case "gen": a.gen += m.m; default: break } } }
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(L("cu_disp_dia")).fontWeight(.semibold)
                            Text(L("cu_disp_dia_d", Plata.texto(t.gas + t.aho + t.inv + t.gen), Plata.texto(acum.ing))).font(.caption).foregroundStyle(Tema.tintaSuave)
                        }
                        Spacer(); Text(Plata.texto(acum.disp)).monospacedDigit().bold().foregroundStyle(acum.disp < 0 ? Tema.burdeos : Tema.tinta)
                    }
                }
            }
        }
        .fondoPapel()
        .navigationTitle(Fecha.de(fecha).map { $0.formatted(.dateTime.weekday(.abbreviated).day().month(.wide)) } ?? fecha)
        .navigationBarTitleDisplayMode(.inline)
        .sensoryFeedback(.success, trigger: anotado)
        .sheet(item: $editandoPv) { x in
            EditarReservaVista(x: x) { editandoPv = nil; if let y = Bolsos.anuales().first(where: { $0.id == x.id }) { monto = ""; llenarReserva(y) } }
        }
        .sheet(isPresented: Binding(get: { !nuevoPv.isEmpty }, set: { if !$0 { nuevoPv = "" } })) {
            ReservaNuevaVista(kn: nuevoPv) { x in
                nuevoPv = ""
                if let x { cat = "pv:" + x.id; llenarReserva(x) }
            }
        }
        .alert(L("cu_crear_categoria"), isPresented: $creandoCat) {
            TextField(L("cu_cat_ej"), text: $nuevaCat)
            if tipo == .gas { Button(L("cu_es_esencial")) { crear(true) } ; Button(L("cu_crear")) { crear(false) } }
            else { Button(L("cu_crear")) { crear(false) } }
            Button(L("cancelar"), role: .cancel) {}
        } message: { Text(tipo == .gas ? L("cu_mochilas") : L("cu_nueva_categoria")) }
    }
    /// La línea pequeña de cada movimiento: tipo · bolsillo · fijo · de quién (en pareja o en familia).
    /// Un gasto previsto elegido en el selector: el monto que toca apartar este mes y el concepto.
    private func llenarReserva(_ x: Bolsos.Anual) {
        let sug = max(0, Reserva.mensual(x) - Reserva.esteMes(x)).rounded(.up)
        if sug > 0 && Plata.leer(monto) <= 0 { monto = String(Int(sug)) }
        concepto = L("pv_mov_ap", x.n); enMonto = true
    }
    static func detalle(_ m: Mov, _ tt: TipoMov) -> String {
        var partes: [String] = [tt.nombre]
        if !m.n.isEmpty { partes.append(tt.nombreCat(m.c)) }
        if m.virtual { partes.append(L("cu_fijo_marca")) }
        if !Ambito.personas().isEmpty { partes.append(Ambito.nombre(m.q)) }
        return partes.joined(separator: " · ")
    }
    private func crear(_ es: Bool) {
        let n = nuevaCat.trimmingCharacters(in: .whitespaces); guard !n.isEmpty else { return }
        cat = Propias.crear(tipo, nombre: n, esencial: es)
    }
}

/// La puerta de las finanzas: el PIN (con sus puntos exactos), Face ID, o el código de 12 palabras en un iPhone nuevo.
struct BloqueoFin: View {
    @State private var fin = Fin.shared
    @State private var pin = ""
    @State private var codigo = ""
    @State private var error = false
    @State private var intentos = 0
    var body: some View {
        VStack(spacing: 18) {
            Image(systemName: "lock.fill").font(.system(size: 34)).foregroundStyle(Tema.burdeos).padding(.top, 30)
            Text(L("cu_bloqueado_titulo")).font(Tema.serif(.title2, .semibold))
            if fin.faltaLlave {
                Text(L("ios_fin_codigo")).font(.subheadline).foregroundStyle(Tema.tintaSuave).multilineTextAlignment(.center)
                TextField(L("ios_fin_codigo_campo"), text: $codigo, axis: .vertical).lineLimit(2...4)
                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                    .padding(12).background(Tema.hoja, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                Button(L("cu_abrir")) { error = !fin.abrirConCodigo(codigo); if error { intentos += 1 } }
                    .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor).disabled(codigo.split(separator: " ").count < 12)
            } else {
                Text(L("cu_bloqueado_sub")).font(.subheadline).foregroundStyle(Tema.tintaSuave).multilineTextAlignment(.center)
                let largo = max(4, fin.largoPin)
                HStack(spacing: 14) {
                    ForEach(0..<(fin.largoPin > 0 ? largo : max(4, pin.count + 1)), id: \.self) { i in
                        Circle().fill(i < pin.count ? Tema.burdeos : Tema.linea).frame(width: 14, height: 14)
                    }
                }
                Teclado(pin: $pin) { probar() }
                if fin.conBloqueo || fin.cifrado {
                    Button { Task { if !(await fin.abrirConFaceID()) { error = true } } } label: { Label(L("cu_abrir_huella"), systemImage: "faceid") }
                }
            }
            if error { Text(L("ios_fin_no")).font(.footnote).foregroundStyle(Tema.burdeos) }
            Spacer()
        }
        .padding(.horizontal, 24)
        .onChange(of: pin) { _, p in if fin.largoPin > 0 && p.count == fin.largoPin { probar() } }
        .sensoryFeedback(.error, trigger: intentos)
    }
    private func probar() {
        guard pin.count >= 4 else { return }
        if !fin.abrirConPin(pin) { error = true; intentos += 1; pin = "" }
    }
}

private struct Teclado: View {
    @Binding var pin: String
    let listo: () -> Void
    var body: some View {
        let filas = [["1", "2", "3"], ["4", "5", "6"], ["7", "8", "9"], ["", "0", "⌫"]]
        VStack(spacing: 12) {
            ForEach(filas, id: \.self) { fila in
                HStack(spacing: 22) {
                    ForEach(fila, id: \.self) { k in
                        if k.isEmpty { Color.clear.frame(width: 72, height: 72) }
                        else {
                            Button {
                                if k == "⌫" { if !pin.isEmpty { pin.removeLast() } } else if pin.count < 6 { pin.append(k) }
                            } label: {
                                Text(k).font(.title.weight(.medium)).frame(width: 72, height: 72)
                                    .background(k == "⌫" ? Color.clear : Tema.hoja, in: Circle()).foregroundStyle(Tema.tinta)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(k == "⌫" ? L("borrar") : k)
                        }
                    }
                }
            }
        }
    }
}


/// «Págate primero» en el momento en que entra la plata (George S. Clason, «El hombre más rico de Babilonia»): de cada diez
/// monedas, una es tuya. Cuánto apartar (tu %), en qué bolsillo de ahorro, y con un toque queda anotado ese mismo día.
struct PagateAhoraVista: View {
    let fecha: String
    let ingreso: Double
    let listo: () -> Void
    @State private var dest = ""
    @State private var hecho = false
    var body: some View {
        let p = Bolsos.pctPagate, aparta = (ingreso * Double(p) / 100).rounded()
        let cats = TipoMov.aho.todasCategorias
        if hecho {
            Label(L("pa_ok", Plata.texto(aparta)), systemImage: "checkmark.circle.fill").font(.subheadline).foregroundStyle(Tema.tinta)
                .listRowBackground(Tema.oro.opacity(0.14))
                .task { try? await Task.sleep(nanoseconds: 4_000_000_000); listo() }
        } else {
        HStack(alignment: .top, spacing: 14) {
            Text("\(p) %").font(.subheadline.weight(.bold).monospacedDigit()).foregroundStyle(Color(red: 0.23, green: 0.16, blue: 0.03))
                .frame(width: 52, height: 52)
                .background(RadialGradient(colors: [Color(red: 0.96, green: 0.87, blue: 0.58), Color(red: 0.79, green: 0.59, blue: 0.23)], center: .init(x: 0.35, y: 0.3), startRadius: 2, endRadius: 34), in: Circle())
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 6) {
                Text(L("pa_mov")).font(Tema.serif(.headline, .semibold)).foregroundStyle(Tema.tinta)
                Text(L("pa_txt", Plata.texto(ingreso), Plata.texto(aparta), p)).font(.subheadline).foregroundStyle(Tema.tinta)
                Text(L("pa_anio", Plata.texto(aparta * 12))).font(.caption).foregroundStyle(Tema.tintaSuave)
                Picker(L("pa_en"), selection: $dest) { ForEach(cats, id: \.self) { Text(TipoMov.aho.nombreCat($0)).tag($0) } }.pickerStyle(.menu)
                HStack {
                    Button {
                        let d = dest.isEmpty ? (cats.first ?? "emergencia") : dest
                        Movs.agregar(fecha, t: .aho, m: aparta, c: d, n: L("pa_mov"), extra: [:])
                        Fin.shared.guardar("fin#pagate-destino", d)
                        Momentos.shared.moneda(Plata.texto(aparta))   // la moneda dorada cae al bolsillo
                        withAnimation { hecho = true }
                    } label: { Label(L("pa_apartar", Plata.texto(aparta)), systemImage: "plus") }
                        .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor)
                    Button(L("pa_no"), action: listo).buttonStyle(.borderless)
                }
            }
        }
        .padding(.vertical, 6)
        .listRowBackground(Tema.oro.opacity(0.14))
        .onAppear {
            let g = Almacen.shared.respuesta("fin#pagate-destino")
            dest = cats.contains(g) ? g : (cats.first ?? "emergencia")
        }
        }
    }
}
