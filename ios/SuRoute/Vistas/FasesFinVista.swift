import SwiftUI

/// Ascenso financiero en las siete fases del Viaje Transformativo (Método Ruta a la Cima), igual que la web
/// (web/js/68-fases-fin.js) y Android (FasesFin.kt): Orientación → Preparación → Travesía → Ascenso → Culminación →
/// Contemplación → Descenso. Las cinco primeras se cumplen con lo que la persona ya anotó; las dos últimas las cierra ella.
/// Desde el segundo ciclo, cada fase pide avance nuevo frente a la foto tomada al cerrar el anterior. Se guarda en "fin#fases".
@MainActor
enum FasesFin {
    static let clave = "fin#fases"
    static let codigos = ["ORIENTACION", "PREPARACION", "TRAVESIA", "ASCENSO", "CULMINACION", "CONTEMPLACION", "DESCENSO"]
    struct Cont: Codable { var f = ""; var t = "" }
    struct Desc: Codable { var f = "" }
    struct Foto: Codable { var deuda = 0.0; var logradas: [String] = []; var pagadas: [String] = []; var metas: [String]? }
    struct Hecho: Codable { var ciclo = 1; var cont: Cont?; var desc = Desc() }
    struct Datos: Codable { var ciclo = 1; var desde = ""; var base: Foto?; var cont: Cont?; var historia: [Hecho] = [] }
    struct Ev { var ok: Bool; var texto: String }
    struct Estado { let ciclo: Int; let ev: [Ev]; let actual: Int; let historia: [Hecho]; let foto: Foto }

    static func datos() -> Datos { Fin.shared.json(clave, Datos.self) ?? Datos() }
    static func guardar(_ d: Datos) { Fin.shared.guardarJSON(clave, d) }

    static func estado(_ a: Almacen) -> Estado {
        let d = datos(), ymDesde = String(d.desde.prefix(7)), nuevo = !d.desde.isEmpty
        let todos = Libro.todos(), metas = MetasFin.hoy(todos), deudas = Deudas.hoy(todos), s = SaludFin.de(a, anio: nil)
        // Las metas de este ciclo: las que no existían al cerrar el anterior
        let delCiclo = !nuevo ? metas : d.base?.metas.map { ya in metas.filter { !ya.contains($0.meta.id) } } ?? metas.filter { $0.meta.creada > ymDesde }
        let nTopes = Bolsos.topes().values.filter { $0 > 0 }.count
        let meses = Set(Movs.dias("").map { String($0.prefix(7)) })
        let hoy = Date(), ultimos = (0..<3).compactMap { Fecha.cal.date(byAdding: .month, value: -$0, to: hoy) }.map { String(Fecha.iso($0).prefix(7)) }
        let activos = ultimos.filter { meses.contains($0) && $0 >= ymDesde }.count
        let debe = deudas.reduce(0) { $0 + $1.actual }
        let bajo = nuevo ? max(0, (d.base?.deuda ?? 0) - debe) : deudas.reduce(0) { $0 + max(0, $1.deuda.saldo - $1.actual) }
        let construye = s.indicadores.first { $0.clave == "construye" }?.valor
        let yaL = Set(d.base?.logradas ?? []), yaP = Set(d.base?.pagadas ?? [])
        let logros = metas.filter { $0.estado == .lograda && !yaL.contains($0.meta.id) }.map(\.meta.nombre)
            + deudas.filter { $0.deuda.saldo > 0 && $0.actual <= 0.5 && !yaP.contains($0.deuda.id) }.map(\.deuda.nombre)
        let P = { (v: Double) in Int((v * 100).rounded()) }
        var ev: [Ev] = []
        if let isf = s.isf {
            let n = SaludFin.bandaClave(s)
            ev.append(Ev(ok: true, texto: L("ff_e_isf", isf, LB(n))))
        } else { ev.append(Ev(ok: false, texto: L("ff_e_isf_no"))) }
        let prep = nuevo ? !delCiclo.isEmpty : nTopes > 0 || !metas.isEmpty
        ev.append(Ev(ok: prep, texto: prep ? L("ff_e_prep", nTopes, delCiclo.count) : L(nuevo ? "ff_e_prep_ciclo" : "ff_e_prep_no")))
        ev.append(Ev(ok: activos >= 2, texto: L("ff_e_trav", activos) + (activos >= 2 ? "" : " " + L("ff_e_trav_no"))))
        let ascOk = bajo > 0 || (construye ?? 0) >= 0.1
        let asc = ascOk ? [bajo > 0 ? L("ff_e_asc_deuda", Plata.texto(bajo)) : nil, (construye ?? 0) >= 0.1 ? L("ff_e_asc_aho", P(construye ?? 0)) : nil].compactMap { $0 }
                        : [construye.map { L("ff_e_asc_aho", P($0)) }, L("ff_e_asc_no", 10)].compactMap { $0 }
        ev.append(Ev(ok: ascOk, texto: asc.joined(separator: " ")))
        ev.append(Ev(ok: !logros.isEmpty, texto: logros.isEmpty ? L("ff_e_cul_no") : L("ff_e_cul", logros.joined(separator: ", "))))
        let cont = d.cont?.f.isEmpty == false
        ev.append(Ev(ok: cont, texto: cont ? "«\(d.cont?.t ?? "")»" : L("ff_e_cont_no")))
        ev.append(Ev(ok: false, texto: L("ff_e_desc_no")))
        let actual = ev.firstIndex { !$0.ok } ?? 6
        let foto = Foto(deuda: debe, logradas: metas.filter { $0.estado == .lograda }.map(\.meta.id), pagadas: deudas.filter { $0.actual <= 0.5 }.map(\.deuda.id), metas: metas.map(\.meta.id))
        return Estado(ciclo: d.ciclo, ev: ev, actual: actual, historia: d.historia, foto: foto)
    }
    static func contemplar(_ t: String) { var d = datos(); d.cont = Cont(f: Fecha.iso(), t: String(t.trimmingCharacters(in: .whitespacesAndNewlines).prefix(500))); guardar(d) }
    static func descender(_ foto: Foto) {
        let d = datos(), hoy = Fecha.iso()
        guardar(Datos(ciclo: d.ciclo + 1, desde: hoy, base: foto, cont: nil, historia: d.historia + [Hecho(ciclo: d.ciclo, cont: d.cont, desc: Desc(f: hoy))]))
    }
}

/// La pantalla: las siete fases con su evidencia y el botón a la herramienta de cada una.
struct FasesFinVista: View {
    @Environment(Almacen.self) private var a
    @State private var contemplar = false
    @State private var cerrar = false
    @State private var texto = ""
    var body: some View {
        let _ = a.version
        let f = FasesFin.estado(a)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Hoja {
                    Text(L("ff_resumen", f.ciclo, f.actual + 1, L("ff_n_" + FasesFin.codigos[f.actual]))).font(.headline)
                    Text(L("ff_intro")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    ForEach(0..<7, id: \.self) { i in fila(i, f) }.padding(.top, 6)
                }
                if !f.historia.isEmpty {
                    Hoja {
                        Text(L("ff_historia")).font(.headline)
                        ForEach(f.historia.reversed(), id: \.ciclo) { h in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L("ff_ciclo_cerrado", h.ciclo, Fecha.de(h.desc.f)?.formatted(date: .long, time: .omitted) ?? h.desc.f)).font(.subheadline.bold())
                                if let t = h.cont?.t, !t.isEmpty { Text("«\(t)»").font(.footnote).italic().foregroundStyle(Tema.tintaSuave) }
                            }.padding(.top, 6)
                        }
                    }
                }
            }
            .padding(16)
        }
        .fondoPapel()
        .navigationTitle(L("ff_titulo"))
        .alert(L("ff_n_CONTEMPLACION"), isPresented: $contemplar) {
            TextField(L("ff_cont_campo"), text: $texto, axis: .vertical)
            Button(L("cancelar"), role: .cancel) {}
            Button(L("ff_guardar")) { if !texto.trimmingCharacters(in: .whitespaces).isEmpty { FasesFin.contemplar(texto) } }
        } message: { Text(L("ff_cont_d")) }
        .alert(L("ff_n_DESCENSO"), isPresented: $cerrar) {
            Button(L("cancelar"), role: .cancel) {}
            Button(L("ff_b_desc", f.ciclo)) { FasesFin.descender(f.foto) }
        } message: { Text(L("ff_desc_conf", f.ciclo, f.ciclo + 1)) }
    }

    @ViewBuilder private func fila(_ i: Int, _ f: FasesFin.Estado) -> some View {
        let e = f.ev[i], ahora = i == f.actual
        let color: Color = e.ok || ahora ? Tema.fase(i) : Tema.fase(i).opacity(0.45)
        HStack(alignment: .top, spacing: 14) {
            ZStack {
                Circle().strokeBorder(color, lineWidth: 2).background(Circle().fill(e.ok ? color : .clear))
                if e.ok { Image(systemName: "checkmark").font(.caption.bold()).foregroundStyle(Tema.sobreColor) } else { Text("\(i + 1)").font(.subheadline.bold()).foregroundStyle(color) }
            }
            .frame(width: 34, height: 34)
            .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 3) {
                Text(L("ff_n_" + FasesFin.codigos[i])).font(.headline).foregroundStyle(e.ok || ahora ? Tema.tinta : Tema.tintaSuave)
                Text(L("ff_d_" + FasesFin.codigos[i])).font(.footnote).foregroundStyle(Tema.tintaSuave)
                Text(e.texto).font(.subheadline).padding(.top, 2)
                herramientas(i, ahora, e.ok, f.ciclo).padding(.top, 6)
            }
        }
        .padding(.bottom, 10)
        .accessibilityElement(children: .combine)
    }

    /// Una sola fila por fase (igual que la web y Android): la acción principal resaltada (en la fase de ahora, llena con el
    /// color de la fase) y las herramientas de Ascenso financiero que trabajan esa fase, con ícono y sin repetir.
    @ViewBuilder private func herramientas(_ i: Int, _ ahora: Bool, _ ok: Bool, _ ciclo: Int) -> some View {
        let c = Tema.fase(i)
        Fluir(espacio: 8) {
            switch i {
            case 0:
                enlace("ff_b_diag", "waveform.path.ecg", c, ahora, principal: true) { SaludFinVista() }
                enlace("intel_titulo", "graduationcap", c, ahora) { InteligenciaVista() }
                enlace("amb_titulo", "person.2", c, ahora) { AmbitoVista() }
            case 1:
                enlace("tpl_titulo", "scalemass", c, ahora, principal: true) { TopesPlanVista() }
                enlace("mf_titulo", "banknote", c, ahora) { MetasFinVista() }
                enlaceRuta("ff_h_presupuesto", "calendar", .mes(String(Fecha.iso().prefix(7))), c, ahora)
                enlace("fb_fijos", "repeat", c, ahora) { FijosVista() }
                enlace("fuga_titulo", "magnifyingglass", c, ahora) { FugasVista() }
                enlace("escudo_titulo", "shield", c, ahora) { EscudoVista() }
            case 2:
                enlaceRuta("ff_b_hoy", "plus", .dia(Fecha.iso()), c, ahora, principal: true)
                enlace("es_titulo", "clock", c, ahora) { EsperaVista() }
            case 3:
                enlace("ff_b_deudas", "creditcard", c, ahora, principal: true) { DeudasVista() }
                enlace("p9_titulo", "point.topleft.down.curvedto.point.bottomright.up", c, ahora) { Plan90Vista() }
                enlace("cu_patrimonio_titulo", "arrow.up.arrow.down", c, ahora) { PatrimonioVista() }
                enlace("ing_titulo", "briefcase", c, ahora) { IngresosVista() }
                enlace("inv_titulo", "chart.bar.xaxis", c, ahora) { InvertirVista() }
            case 4:
                enlace("ff_h_logradas", "banknote", c, ahora, principal: true) { MetasFinVista() }
            case 5:
                accion(L(ok ? "ff_b_cont_editar" : "ff_b_cont"), "pencil", c, ahora) { texto = FasesFin.datos().cont?.t ?? ""; contemplar = true }
                enlace("gr_titulo", "chart.xyaxis.line", c, ahora) { GraficaVista() }
                enlace("ff_h_diag", "waveform.path.ecg", c, ahora) { SaludFinVista() }
            default:
                if ahora { accion(L("ff_b_desc", ciclo), "flag", c, ahora) { cerrar = true } }
                enlace("ff_h_proximo", "point.topleft.down.curvedto.point.bottomright.up", c, ahora, principal: !ahora) { Plan90Vista() }
            }
        }
    }
    private func etiqueta(_ t: String, _ icono: String, _ c: Color, _ ahora: Bool, _ principal: Bool) -> some View {
        Label(t, systemImage: icono).font(.footnote.weight(principal ? .semibold : .regular))
            .foregroundStyle(principal && ahora ? Tema.hoja : Tema.tinta)
            .padding(.horizontal, 12).frame(minHeight: 36)
            .background(Capsule().fill(principal ? (ahora ? c : c.opacity(0.14)) : Color.clear))
            .overlay(Capsule().stroke(principal ? Color.clear : c.opacity(0.45), lineWidth: 1))
            .contentShape(Capsule())
    }
    private func enlace<V: View>(_ k: String, _ icono: String, _ c: Color, _ ahora: Bool, principal: Bool = false, @ViewBuilder _ destino: @escaping () -> V) -> some View {
        NavigationLink { destino() } label: { etiqueta(L(k), icono, c, ahora, principal) }.buttonStyle(.plain)
    }
    private func enlaceRuta(_ k: String, _ icono: String, _ r: RutaFin, _ c: Color, _ ahora: Bool, principal: Bool = false) -> some View {
        NavigationLink(value: r) { etiqueta(L(k), icono, c, ahora, principal) }.buttonStyle(.plain)
    }
    private func accion(_ t: String, _ icono: String, _ c: Color, _ ahora: Bool, _ hacer: @escaping () -> Void) -> some View {
        Button(action: hacer) { etiqueta(t, icono, c, ahora, true) }.buttonStyle(.plain)
    }
}

/// Arriba de cada herramienta financiera: las 7 fases (cumplidas, la de ahora y la de esta herramienta). Abre la expedición.
/// Igual que la web (72-cinta-fases.js) y Android (CintaFases).
struct CintaFasesVista: View {
    @Environment(Almacen.self) private var a
    let fase: Int
    var body: some View {
        let _ = a.version
        let f = FasesFin.estado(a)
        NavigationLink { FasesFinVista() } label: {
            HStack(spacing: 12) {
                HStack(spacing: 4) {
                    ForEach(0..<7, id: \.self) { i in
                        Capsule().fill(i == f.actual ? Tema.fase(i) : f.ev[i].ok ? Tema.fase(i).opacity(0.5) : Tema.linea).frame(width: 12, height: 6)
                            .overlay(Capsule().strokeBorder(i == fase ? Tema.oro : .clear, lineWidth: 1.5))
                    }
                }.accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 1) {
                    Text(L("ff_cinta_t", f.actual + 1, L("ff_n_" + FasesFin.codigos[f.actual]))).font(.subheadline.bold()).foregroundStyle(Tema.tinta)
                    Text(fase == f.actual ? L("ff_cinta_aqui") : L("ff_cinta_de", fase + 1, L("ff_n_" + FasesFin.codigos[fase]))).font(.caption).foregroundStyle(Tema.tintaSuave)
                }
                Spacer(minLength: 0)
            }
        }
    }
}

extension Tema {
    /// El color de cada fase (igual que la web, --fase-1…7, y Android): con él se reconocen en todo el módulo.
    static func fase(_ i: Int) -> Color {
        let claros: [UInt32] = [0x2F6F7A, 0x4A5E7A, 0x3E7A5A, 0x8F6214, 0x8E3B26, 0x6A4A7E, 0x5A666B]
        let oscuros: [UInt32] = [0x7FC1CB, 0x9EB2CF, 0x8CC7A2, 0xE2B66A, 0xE8A493, 0xC9AEDB, 0xA9B4B9]
        let k = min(6, max(0, i))
        return Color.dinamico(claros[k], oscuros[k])
    }
}
