import SwiftUI

/// Registro (igual que la web y Android): todo lo anotado, movimiento por movimiento, por año, mes, semana o día.
/// Cada tipo con su ícono y un color suave; arriba las sumas de cada tipo y el total disponible.
/// Tocar una suma filtra la lista; tocar un movimiento abre su día para corregirlo.
enum EscalaReg: String, CaseIterable, Identifiable, Hashable {
    case todo, anio, mes, semana, dia
    var id: String { rawValue }
    @MainActor var nombre: String { self == .todo ? Mochilas.asc("todoReg") : L("reg_" + rawValue) }
}

extension TipoMov {
    /// El color suave de cada tipo (los mismos de la web y Android).
    var color: Color {
        switch self {
        case .ing: return Color.dinamico(0x2F6B4A, 0x8CC796)
        case .gas: return Tema.burdeos
        case .aho: return Color.dinamico(0x2F5D7C, 0x9CC3E0)
        case .inv: return Color.dinamico(0x6A4A7E, 0xC9AEDB)
        case .gen: return Color.dinamico(0xA0522D, 0xE8B08A)
        }
    }
    var iconoRegistro: String {
        switch self { case .ing: return "dollarsign"; case .gas: return "bag.fill"; case .aho: return "banknote.fill"; case .inv: return "chart.line.uptrend.xyaxis"; case .gen: return "hand.raised.fill" }
    }
}

@MainActor
enum RegistroFin {
    static var cal: Calendar { var c = Calendar(identifier: .gregorian); c.firstWeekday = 2; return c }
    static func rango(_ e: EscalaReg, _ f: Date) -> (Date, Date) {
        let c = cal, d = c.startOfDay(for: f)
        switch e {
        case .todo: return (Date(timeIntervalSince1970: -2_208_988_800), Date(timeIntervalSince1970: 32_503_680_000))
        case .dia: return (d, d)
        case .semana: let ini = c.dateInterval(of: .weekOfYear, for: d)!.start; return (ini, c.date(byAdding: .day, value: 6, to: ini)!)
        case .mes: let i = c.dateInterval(of: .month, for: d)!; return (i.start, c.date(byAdding: .day, value: -1, to: i.end)!)
        case .anio: let i = c.dateInterval(of: .year, for: d)!; return (i.start, c.date(byAdding: .day, value: -1, to: i.end)!)
        }
    }
    static func mover(_ e: EscalaReg, _ f: Date, _ n: Int) -> Date {
        if e == .todo { return f }
        let comp: Calendar.Component = e == .dia ? .day : e == .semana ? .weekOfYear : e == .mes ? .month : .year
        return cal.date(byAdding: comp, value: n, to: f) ?? f
    }
    static func titulo(_ e: EscalaReg, _ f: Date) -> String {
        let (a, b) = rango(e, f)
        switch e {
        case .todo: return Mochilas.asc("tituloTodo")
        case .anio: return String(cal.component(.year, from: f))
        case .mes: return Fecha.nombreMes(cal.component(.month, from: f)) + " " + String(cal.component(.year, from: f))
        case .dia: return f.formatted(.dateTime.weekday(.wide).day().month(.wide).year()).capitalizedPrimeraLetra
        case .semana: return L("reg_semana_de", a.formatted(.dateTime.day().month(.abbreviated)), b.formatted(.dateTime.day().month(.abbreviated)))
        }
    }
}

struct RegistroFinVista: View {
    @Environment(Almacen.self) private var a
    @State var escala: EscalaReg
    @State var fecha: Date
    /// Filtro por categoría (viene de «¿A dónde fue tu dinero?»): "tipo:categoría".
    @State var cat: String? = nil
    @State private var filtro: TipoMov?
    @State private var viejos = false
    @State private var pdf: URL?

    var body: some View {
        let _ = a.version
        let (ini, fin) = RegistroFin.rango(escala, fecha)
        let iniS = Fecha.iso(ini), finS = Fecha.iso(fin)
        let porDia: [(String, [Mov])] = Movs.dias(escala == .anio ? String(iniS.prefix(4)) : "").filter { $0 >= iniS && $0 <= finS }
            .map { f in (f, Movs.del(f).filter { m in cat.map { "\(m.t):\(m.c)" == $0 } ?? true }) }.filter { !$0.1.isEmpty }
        let todos = porDia.flatMap(\.1)
        let suma: (TipoMov) -> Double = { t in todos.filter { $0.t == t.rawValue }.reduce(0) { $0 + $1.m } }
        let disp = suma(.ing) - suma(.gas) - suma(.aho) - suma(.inv) - suma(.gen)
        let tipos = TipoMov.allCases.filter { $0 != .gen || suma(.gen) > 0 }
        let filtrados = porDia.map { d in (d.0, filtro.map { f in d.1.filter { $0.t == f.rawValue } } ?? d.1) }.filter { !$0.1.isEmpty }
        let visibles: [(String, [Mov])] = viejos ? filtrados : filtrados.reversed()
        let n = visibles.reduce(0) { $0 + $1.1.count }
        let hoy = Fecha.iso()

        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Picker(L("reg_titulo"), selection: $escala) { ForEach(EscalaReg.allCases) { Text($0.nombre).tag($0) } }.pickerStyle(.segmented)
                HStack {
                    Button { fecha = RegistroFin.mover(escala, fecha, -1) } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }.accessibilityLabel(L("cu_anterior"))
                    Text(RegistroFin.titulo(escala, fecha)).font(Tema.serif(.headline)).frame(maxWidth: .infinity).multilineTextAlignment(.center)
                    Button { fecha = RegistroFin.mover(escala, fecha, 1) } label: { Image(systemName: "chevron.right").frame(width: 44, height: 44) }.accessibilityLabel(L("siguiente"))
                }
                .foregroundStyle(Tema.burdeos)
                if hoy < iniS || hoy > finS { Button(L("hoy")) { fecha = Date() }.font(.subheadline).frame(maxWidth: .infinity) }
                if let c = cat {
                    let p = c.split(separator: ":", maxSplits: 1).map(String.init)
                    Button { cat = nil } label: {
                        Label(Mochilas.asc("soloCat", ["c": (TipoMov(rawValue: p[0]) ?? .gas).nombreCat(p.count > 1 ? p[1] : "otro")]), systemImage: "xmark.circle.fill")
                            .font(.subheadline.weight(.medium)).padding(.horizontal, 12).padding(.vertical, 8).background(Tema.burdeos.opacity(0.12), in: Capsule())
                    }
                    .buttonStyle(.plain).accessibilityHint(Mochilas.asc("quitarFiltro"))
                }

                // Las sumas: una por tipo (toca para filtrar) y el total disponible
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                    ForEach(tipos) { t in
                        Button { filtro = filtro == t ? nil : t } label: {
                            HStack(spacing: 8) {
                                IconoTipoReg(t: t, tam: 28)
                                VStack(alignment: .leading, spacing: 1) {
                                    Text(t.nombre).font(.caption).foregroundStyle(Tema.tintaSuave)
                                    Text(Plata.texto(suma(t))).font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(Tema.tinta).lineLimit(1).minimumScaleFactor(0.7)
                                }
                                Spacer(minLength: 0)
                            }
                            .padding(10).frame(minHeight: 52)
                            .background(filtro == t ? t.color.opacity(0.10) : Tema.hoja, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(filtro == t ? t.color : Tema.linea))
                        }
                        .buttonStyle(.plain)
                        .accessibilityAddTraits(filtro == t ? .isSelected : [])
                    }
                }
                HStack {
                    Image(systemName: "scalemass").foregroundStyle(Tema.tintaSuave)
                    Text(L("reg_total")).font(.subheadline.weight(.medium))
                    Spacer()
                    Text(Plata.texto(disp)).font(Tema.serif(.title3, .semibold).monospacedDigit()).foregroundStyle(disp < 0 ? Tema.burdeos : Tema.tinta)
                }
                .padding(12).background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 14, style: .continuous))

                HStack {
                    if let f = filtro {
                        Text(L("reg_solo", f.nombre.lowercased())).font(.footnote).foregroundStyle(Tema.tintaSuave)
                        Button(L("reg_ver_todo")) { filtro = nil }.font(.footnote)
                    } else { Text("\(n)").font(.footnote.monospacedDigit()).foregroundStyle(Tema.tintaSuave) }
                    Spacer()
                    Button(L(viejos ? "reg_antiguo" : "reg_reciente")) { viejos.toggle() }.font(.footnote)
                }

                if visibles.isEmpty {
                    VStack(spacing: 10) {
                        Image(systemName: "list.bullet.rectangle").font(.title2).foregroundStyle(Tema.tintaSuave)
                        Text(filtro.map { L("reg_vacio_tipo", $0.nombre.lowercased()) } ?? L("reg_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave).multilineTextAlignment(.center)
                        if escala == .dia || (hoy >= iniS && hoy <= finS) {
                            NavigationLink(value: RutaFin.dia(escala == .dia ? iniS : hoy)) { Label(L("reg_anotar"), systemImage: "plus") }.buttonStyle(.bordered)
                        }
                    }
                    .frame(maxWidth: .infinity).padding(24)
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(Tema.linea, style: StrokeStyle(lineWidth: 1, dash: [4])))
                } else if escala == .anio {
                    let meses = Array(Set(visibles.map { String($0.0.prefix(7)) })).sorted(by: viejos ? (<) : (>))
                    ForEach(meses, id: \.self) { ym in
                        let ds = visibles.filter { $0.0.hasPrefix(ym) }
                        DisclosureGroup {
                            VStack(spacing: 8) { ForEach(ds, id: \.0) { d in DiaReg(fecha: d.0, movs: d.1, filtro: filtro, conMes: true) } }.padding(.top, 8)
                        } label: {
                            HStack {
                                Text(Fecha.nombreMes(Int(ym.suffix(2)) ?? 1)).font(Tema.serif(.headline))
                                Spacer()
                                Text("\(ds.reduce(0) { $0 + $1.1.count })").font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                        .padding(12).background(Tema.hoja.opacity(0.6), in: RoundedRectangle(cornerRadius: 16)).overlay(RoundedRectangle(cornerRadius: 16).stroke(Tema.linea))
                    }
                } else {
                    ForEach(visibles, id: \.0) { d in DiaReg(fecha: d.0, movs: d.1, filtro: filtro, conMes: escala == .semana) }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 24)
            .frame(maxWidth: 720).frame(maxWidth: .infinity)
        }
        .fondoPapel()
        .navigationTitle(L("reg_titulo"))
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    Task { pdf = await InformesPdf.pdf(InformesPdf.registroHtml(escala, fecha, cat: cat), "SuRoute-registro-\(Fecha.iso(fecha))") }
                } label: { Image(systemName: "arrow.down.circle") }.accessibilityLabel((InformeFin.textos["reg"] as? [String: String])?["descargar"] ?? InformeFin.t("descargar"))
            }
        }
        .sheet(item: $pdf) { HojaCompartir(url: $0) }
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct IconoTipoReg: View {
    let t: TipoMov, tam: CGFloat
    var body: some View {
        Image(systemName: t.iconoRegistro).font(.system(size: tam * 0.45, weight: .semibold)).foregroundStyle(t.color)
            .frame(width: tam, height: tam).background(t.color.opacity(0.13), in: Circle())
    }
}

/// Un día del registro: su encabezado con el resultado del día y sus movimientos.
private struct DiaReg: View {
    let fecha: String, movs: [Mov], filtro: TipoMov?, conMes: Bool
    var body: some View {
        let d = Fecha.de(fecha) ?? Date(), esHoy = fecha == Fecha.iso()
        let v: Double = filtro.map { f in movs.filter { $0.t == f.rawValue }.reduce(0) { $0 + $1.m } }
            ?? movs.reduce(0) { $0 + ($1.t == "ing" ? $1.m : -$1.m) }
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .firstTextBaseline) {
                Text(d.formatted(conMes ? .dateTime.weekday(.wide).day().month(.abbreviated) : .dateTime.weekday(.wide).day()).capitalizedPrimeraLetra).font(.subheadline.weight(.semibold))
                if esHoy { Text(L("hoy")).font(.caption2.weight(.semibold)).padding(.horizontal, 7).padding(.vertical, 1).background(Tema.oroSuave, in: Capsule()) }
                Spacer()
                Text((filtro == nil ? (v >= 0 ? "+ " : "− ") : "") + Plata.texto(abs(v))).font(.caption.monospacedDigit())
                    .foregroundStyle(filtro == nil && v < 0 ? Tema.burdeos : Tema.tintaSuave)
            }
            .padding(.horizontal, 12).padding(.top, 10).padding(.bottom, 4)
            ForEach(movs) { x in FilaReg(x: x, fecha: fecha) }
        }
        .padding(.bottom, 4)
        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(esHoy ? Tema.oro.opacity(0.5) : Tema.linea))
    }
}

private struct FilaReg: View {
    let x: Mov, fecha: String
    var body: some View {
        let t = TipoMov(rawValue: x.t) ?? .gas
        let cat = t.nombreCat(x.c), nota = x.n.trimmingCharacters(in: .whitespaces)
        let titulo = nota.isEmpty ? cat : nota
        let extra = [nota.isEmpty ? nil : cat, x.virtual ? L("reg_cada_mes") : nil].compactMap { $0 }.joined(separator: " · ")
        let signo = t == .ing ? "+ " : (t == .gas || t == .gen) ? "− " : ""   // ahorro e inversión no se pierden: van a tu patrimonio
        NavigationLink(value: RutaFin.dia(fecha)) {
            HStack(spacing: 12) {
                IconoTipoReg(t: t, tam: 32)
                VStack(alignment: .leading, spacing: 1) {
                    Text(titulo).font(.subheadline).foregroundStyle(Tema.tinta).lineLimit(1)
                    if !extra.isEmpty { Text(extra).font(.caption).foregroundStyle(Tema.tintaSuave).lineLimit(1) }
                }
                Spacer(minLength: 8)
                Text(signo + Plata.texto(x.m)).font(.subheadline.monospacedDigit().weight(.semibold))
                    .foregroundStyle(t == .gas || t == .gen ? Tema.tinta : t.color).lineLimit(1)
            }
            .padding(.horizontal, 10).frame(minHeight: 52).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
