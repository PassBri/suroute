import SwiftUI

/// El mapa de orientación (curvas de nivel, campo abierto, vegetación y lago), el mismo de la web y Android:
/// se calcula una vez con marching squares y se dibuja en un Canvas, cubriendo su caja (como «slice»).
enum MapaOrientacion {
    static let W: CGFloat = 1200, H: CGFloat = 800
    private static let paso = 10
    private static let cerros: [(CGFloat, CGFloat, Double, Double)] = [(820, 330, 1, 250), (300, 560, 0.62, 170), (500, 170, 0.42, 130), (1060, 660, 0.38, 140), (110, 160, 0.3, 120)]
    private static func altura(_ x: Double, _ y: Double) -> Double {
        var h = 0.0
        for c in cerros { let dx = x - Double(c.0), dy = y - Double(c.1); h += c.2 * exp(-(dx * dx + dy * dy) / (2 * c.3 * c.3)) }
        return h + 0.045 * sin(x * 0.012 + 1.3) * cos(y * 0.015 + 0.4) + 0.03 * sin((x + y) * 0.02 + 2.1) + 0.02 * cos(x * 0.031 - y * 0.011)
    }
    static let curvas: (Path, Path) = {
        let cols = Int(W) / paso + 1, filas = Int(H) / paso + 1, P = CGFloat(paso)
        var g = [Double](repeating: 0, count: cols * filas)
        for j in 0..<filas { for i in 0..<cols { g[j * cols + i] = altura(Double(i * paso), Double(j * paso)) } }
        var normal = Path(), indice = Path()
        for k in 1...22 {
            let lv = 0.03 + Double(k) * 0.045, esIndice = (k + 1) % 5 == 0
            for j in 0..<(filas - 1) { for i in 0..<(cols - 1) {
                let a = g[j * cols + i], b = g[j * cols + i + 1], c = g[(j + 1) * cols + i + 1], d = g[(j + 1) * cols + i]
                let caso = (a > lv ? 8 : 0) | (b > lv ? 4 : 0) | (c > lv ? 2 : 0) | (d > lv ? 1 : 0)
                if caso == 0 || caso == 15 { continue }
                let x = CGFloat(i) * P, y = CGFloat(j) * P
                func t(_ p: Double, _ q: Double) -> CGFloat { CGFloat((lv - p) / (q - p)) }
                let arr = CGPoint(x: x + P * t(a, b), y: y), der = CGPoint(x: x + P, y: y + P * t(b, c))
                let abj = CGPoint(x: x + P * t(d, c), y: y + P), izq = CGPoint(x: x, y: y + P * t(a, d))
                var tramos: [(CGPoint, CGPoint)] = []
                switch caso {
                case 1, 14: tramos = [(izq, abj)]
                case 2, 13: tramos = [(abj, der)]
                case 3, 12: tramos = [(izq, der)]
                case 4, 11: tramos = [(arr, der)]
                case 5: tramos = [(izq, arr), (abj, der)]
                case 6, 9: tramos = [(arr, abj)]
                case 7, 8: tramos = [(izq, arr)]
                case 10: tramos = [(izq, abj), (arr, der)]
                default: break
                }
                for (u, v) in tramos { if esIndice { indice.move(to: u); indice.addLine(to: v) } else { normal.move(to: u); normal.addLine(to: v) } }
            } }
        }
        return (normal, indice)
    }()
    static func mancha(_ cx: CGFloat, _ cy: CGFloat, _ r: CGFloat, _ f: Double) -> Path {
        let pts = (0..<28).map { k -> CGPoint in
            let a = Double(k) / 28 * .pi * 2, rr = Double(r) * (1 + 0.2 * sin(3 * a + f) + 0.1 * sin(5 * a + f * 2.3))
            return CGPoint(x: Double(cx) + rr * cos(a), y: Double(cy) + rr * 0.8 * sin(a))
        }
        func m(_ p: CGPoint, _ q: CGPoint) -> CGPoint { CGPoint(x: (p.x + q.x) / 2, y: (p.y + q.y) / 2) }
        var p = Path(); p.move(to: m(pts[27], pts[0]))
        for (k, q) in pts.enumerated() { p.addQuadCurve(to: m(q, pts[(k + 1) % 28]), control: q) }
        p.closeSubpath(); return p
    }
    static let abierto = [mancha(360, 380, 120, 0.7), mancha(960, 180, 95, 2.1), mancha(150, 520, 70, 4.2)]
    static let veg = [mancha(640, 640, 110, 1.4), mancha(1050, 420, 80, 3.3), mancha(260, 120, 85, 5.1)]
    static let agua = mancha(560, 740, 70, 2.7)
    /// La escala y el desplazamiento que cubren [tam] con el mapa de 1200×800.
    static func ajuste(_ tam: CGSize) -> (CGFloat, CGPoint) {
        let e = max(tam.width / W, tam.height / H)
        return (e, CGPoint(x: (tam.width - W * e) / 2, y: (tam.height - H * e) / 2))
    }
    static func dibujar(_ ctx: inout GraphicsContext, _ tam: CGSize, oscuro: Bool) {
        let (e, o) = ajuste(tam)
        ctx.translateBy(x: o.x, y: o.y); ctx.scaleBy(x: e, y: e)
        ctx.fill(Path(CGRect(x: 0, y: 0, width: W, height: H)), with: .color(oscuro ? Color(red: 0.08, green: 0.1, blue: 0.11) : Color(red: 0.984, green: 0.973, blue: 0.937)))
        for p in abierto { ctx.fill(p, with: .color(oscuro ? Color(red: 0.29, green: 0.25, blue: 0.13).opacity(0.5) : Color(red: 0.965, green: 0.87, blue: 0.61).opacity(0.75))) }
        for p in veg { ctx.fill(p, with: .color(oscuro ? Color(red: 0.14, green: 0.25, blue: 0.16).opacity(0.6) : Color(red: 0.79, green: 0.89, blue: 0.71).opacity(0.85))) }
        ctx.fill(agua, with: .color(oscuro ? Color(red: 0.09, green: 0.23, blue: 0.31) : Color(red: 0.66, green: 0.84, blue: 0.94)))
        ctx.stroke(agua, with: .color(oscuro ? Color(red: 0.31, green: 0.62, blue: 0.8) : Color(red: 0.18, green: 0.5, blue: 0.72)), lineWidth: 2.4)
        let cafe = oscuro ? Color(red: 0.73, green: 0.47, blue: 0.25).opacity(0.5) : Color(red: 0.75, green: 0.45, blue: 0.18).opacity(0.75)
        ctx.stroke(curvas.0, with: .color(cafe), style: StrokeStyle(lineWidth: 1.3, lineCap: .round))
        ctx.stroke(curvas.1, with: .color(cafe), style: StrokeStyle(lineWidth: 2.6, lineCap: .round))
    }
}

/// Las 365 frases financieras (assets/frases-fin, las mismas de la web y Android). Abiertas: respuesta «frasefin#<año>».
@MainActor
enum FrasesFin {
    private static var cache: (String, [FraseLibro])?
    static func todas() -> [FraseLibro] {
        let idiomas = ["es", "en", "pt", "fr", "de", "it", "zh", "ja", "ko", "ar", "hi", "ru"]
        let i = Locale.current.language.languageCode?.identifier ?? "es", idioma = idiomas.contains(i) ? i : "es"
        if let c = cache, c.0 == idioma { return c.1 }
        guard let u = Bundle.main.url(forResource: idioma, withExtension: "json", subdirectory: "frases-fin"),
              let d = try? Data(contentsOf: u), let l = try? JSONDecoder().decode([FraseLibro].self, from: d) else { return [] }
        cache = (idioma, l); return l
    }
    static func abiertas(_ a: Almacen, anio: Int) -> Set<Int> {
        Set(a.respuesta("frasefin#\(anio)").split(separator: ",").compactMap { Int($0.trimmingCharacters(in: .whitespaces)) }.filter { (0...364).contains($0) })
    }
    static func abrir(_ a: Almacen, _ f: Date) {
        let anio = Fecha.cal.component(.year, from: f)
        a.responder("frases", "frasefin#\(anio)", abiertas(a, anio: anio).union([Frases.indice(f)]).sorted().map(String.init).joined(separator: ","))
    }
}

extension Frases {
    static func abiertas(_ a: Almacen, en f: Date) -> Set<Int> { abiertas(a, anio: Fecha.cal.component(.year, from: f)) }
    /// Abre la frase del camino de cualquier día (sin candado: basta abrir el sobre).
    static func abrir(_ a: Almacen, _ f: Date) {
        let anio = Fecha.cal.component(.year, from: f)
        let s = abiertas(a, anio: anio).union([indice(f)])
        a.guardar("frases", String(anio), ["dias": .lista(s.sorted().map { .entero(Int64($0)) })])
    }
}

/// Mis frases: una bitácora con estilo de mapa de orientación (igual que la web y Android). «Del camino» se abre con su
/// sobre; «Financieras», lanzando la moneda. Cada mes es un recorrido: salida, un control por día y meta.
struct MisFrasesVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.colorScheme) private var esquema
    @State private var fin: Bool
    @State private var mes = Fecha.cal.date(from: Fecha.cal.dateComponents([.year, .month], from: Date()))!
    @State private var dia: Date?
    init(financieras: Bool = false) { _fin = State(initialValue: financieras) }

    private var magenta: Color { esquema == .dark ? Color(red: 0.88, green: 0.48, blue: 0.72) : Color(red: 0.71, green: 0.19, blue: 0.49) }
    var body: some View {
        let _ = a.version
        let hoy = Fecha.cal.startOfDay(for: Date())
        let dias = Fecha.cal.range(of: .day, in: .month, for: mes)?.count ?? 30
        let fechas = (0..<dias).map { Fecha.cal.date(byAdding: .day, value: $0, to: mes)! }
        let anio = Fecha.cal.component(.year, from: mes)
        let ab = fin ? FrasesFin.abiertas(a, anio: anio) : Frases.abiertas(a, anio: anio)
        let lista = fin ? FrasesFin.todas() : Frases.todas()
        let leidas = fechas.filter { ab.contains(Frases.indice($0)) }
        let esMesHoy = Fecha.cal.isDate(mes, equalTo: hoy, toGranularity: .month)
        List {
            Section { AltoInvitacion() }.listRowBackground(Color.clear).listRowInsets(EdgeInsets())
            Section {
                Picker("", selection: $fin) { Text(L("fr_camino")).tag(false); Text(L("fr_fin")).tag(true) }.pickerStyle(.segmented)
                HStack {
                    Button { mover(-1) } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }.accessibilityLabel(L("fr_mes_ant"))
                    VStack(spacing: 2) {
                        Text(Fecha.nombreMes(Fecha.cal.component(.month, from: mes)) + " \(anio)").font(Tema.serif(.headline, .semibold))
                        Text(L(fin ? "fr_bit_fin" : "fr_bit_camino", leidas.count, dias)).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    .frame(maxWidth: .infinity)
                    Button { mover(1) } label: { Image(systemName: "chevron.right").frame(width: 44, height: 44) }.disabled(esMesHoy).accessibilityLabel(L("fr_mes_sig"))
                }
                .buttonStyle(.borderless)
                // Avance del mes
                ProgressView(value: Double(leidas.count), total: Double(max(1, dias))).tint(magenta)
                mapa(fechas, ab, hoy)
                // La montaña del mes (un mapa del mundo distinto cada mes)
                if let m = MapasMundo.de(Fecha.cal.component(.month, from: mes) - 1) {
                    Label(L("fr_lugar", L("mm_" + m.c), m.alt.formatted()), systemImage: "safari").font(.caption).foregroundStyle(Tema.tintaSuave)
                }
                Text(L(fin ? "fr_ayuda_fin" : "fr_ayuda_camino")).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
            ForEach(leidas.reversed(), id: \.self) { d in
                let i = Frases.indice(d)
                if i < lista.count {
                    Button { dia = d } label: {
                        HStack(alignment: .top, spacing: 12) {
                            Text("\(Fecha.cal.component(.day, from: d))").font(.callout.bold()).foregroundStyle(.white).frame(width: 34, height: 34)
                                .background(fin ? Color(red: 0.11, green: 0.27, blue: 0.21) : Tema.burdeos, in: Circle())
                            VStack(alignment: .leading, spacing: 4) {
                                Text(d.formatted(date: .long, time: .omitted)).font(.caption).foregroundStyle(Tema.oro)
                                Text("“" + lista[i].t + "”").font(Tema.serif(.body)).foregroundStyle(Tema.tinta)
                                Text("— " + lista[i].libro).font(.caption).foregroundStyle(Tema.tintaSuave)
                            }
                        }
                        .padding(.vertical, 4)
                    }
                    .buttonStyle(.plain)
                }
            }
            // Las cumbres del año: cada mes es una montaña; con un toque se va a ese mes
            Section(L("fr_cumbres_t", anio)) {
                let hasta = anio == Fecha.cal.component(.year, from: hoy) ? Fecha.cal.component(.month, from: hoy) : 12
                ForEach(Array((1...hasta).reversed()), id: \.self) { m in
                    let ini = Fecha.cal.date(from: DateComponents(year: anio, month: m, day: 1))!
                    let total = Fecha.cal.range(of: .day, in: .month, for: ini)?.count ?? 30
                    let n = (0..<total).filter { ab.contains(Frases.indice(Fecha.cal.date(byAdding: .day, value: $0, to: ini)!)) }.count
                    let nombre = MapasMundo.de(m - 1).map { L("mm_" + $0.c) } ?? ""
                    Button { mes = ini } label: {
                        HStack(spacing: 12) {
                            Image(systemName: n == total ? "flag.fill" : "mountain.2.fill").font(.callout).foregroundStyle(n == total ? .white : magenta)
                                .frame(width: 40, height: 40).background(n == total ? magenta : Tema.linea.opacity(0.5), in: Circle())
                            VStack(alignment: .leading, spacing: 2) {
                                Text(Fecha.nombreMes(m) + (nombre.isEmpty ? "" : " · " + (nombre.components(separatedBy: " · ").first ?? ""))).foregroundStyle(Tema.tinta)
                                Text(nombre.components(separatedBy: " · ").dropFirst().joined(separator: " · ")).font(.caption).foregroundStyle(Tema.tintaSuave).lineLimit(1)
                            }
                            Spacer()
                            Text("\(n)/\(total)").font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                        }
                        .frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .listRowBackground(Fecha.cal.isDate(ini, equalTo: mes, toGranularity: .month) ? Tema.oro.opacity(0.18) : nil)
                }
            }
        }
        .scrollContentBackground(.hidden)
        .fondoPapel()
        .navigationTitle(L("mis_frases"))
        .sheet(item: Binding(get: { dia.map(DiaFrase.init) }, set: { dia = $0?.fecha })) { x in
            HojaFrase(fin: fin, fecha: x.fecha).presentationDetents([.medium, .large])
        }
    }

    @ViewBuilder private func mapa(_ fechas: [Date], _ ab: Set<Int>, _ hoy: Date) -> some View {
        let mapaMes = MapasMundo.de(Fecha.cal.component(.month, from: mes) - 1)
        let rec = mapaMes.map { MapasMundo.recorrido($0, mes: Fecha.cal.component(.month, from: mes) - 1, n: fechas.count) }
        let pts = rec?.pts ?: [], mag = magenta, oscuro = esquema == .dark
        GeometryReader { geo in
            Canvas { ctx, tam in
                var fondo = ctx; MapasMundo.dibujar(&fondo, tam, mapa: mapaMes, oscuro: oscuro)
                guard pts.count == fechas.count else { return }
                let (e, o) = MapasMundo.ajuste(tam)
                ctx.translateBy(x: o.x, y: o.y); ctx.scaleBy(x: e, y: e)
                for k in 0..<max(0, pts.count - 1) {
                    let a = pts[k], b = pts[k + 1], l = max(1, hypot(b.x - a.x, b.y - a.y)), ux = (b.x - a.x) / l, uy = (b.y - a.y) / l
                    if l > 80 { var p = Path(); p.move(to: CGPoint(x: a.x + ux * 40, y: a.y + uy * 40)); p.addLine(to: CGPoint(x: b.x - ux * 40, y: b.y - uy * 40))
                        ctx.stroke(p, with: .color(mag.opacity(0.85)), lineWidth: 5) }
                }
                for (k, d) in fechas.enumerated() {
                    let p = pts[k], leida = ab.contains(Frases.indice(d)), futuro = d > hoy, esHoy = Fecha.cal.isDate(d, inSameDayAs: hoy)
                    let c = futuro ? mag.opacity(0.5) : mag
                    let trazo = StrokeStyle(lineWidth: esHoy ? 10 : 6, dash: futuro ? [10, 9] : [])
                    let relleno: GraphicsContext.Shading = leida ? .color(c) : .color(oscuro ? Color.black.opacity(0.45) : Color.white.opacity(0.6))
                    var forma = Path()
                    if k == 0 { forma.move(to: CGPoint(x: p.x, y: p.y - 40)); forma.addLine(to: CGPoint(x: p.x + 35, y: p.y + 20)); forma.addLine(to: CGPoint(x: p.x - 35, y: p.y + 20)); forma.closeSubpath() }
                    else { let r: CGFloat = k == fechas.count - 1 ? 26 : 32; forma.addEllipse(in: CGRect(x: p.x - r, y: p.y - r, width: 2 * r, height: 2 * r)) }
                    ctx.fill(forma, with: relleno); ctx.stroke(forma, with: .color(c), style: trazo)
                    if k == fechas.count - 1 { ctx.stroke(Path(ellipseIn: CGRect(x: p.x - 38, y: p.y - 38, width: 76, height: 76)), with: .color(c), style: trazo) }
                    ctx.draw(Text("\(k + 1)").font(.system(size: 36, weight: .bold)).foregroundColor(c), at: (rec?.etq.indices.contains(k) ?? false) ? CGPoint(x: rec!.etq[k].x, y: rec!.etq[k].y - 12) : CGPoint(x: p.x, y: p.y - 58))
                }
            }
            .contentShape(Rectangle())
            .gesture(SpatialTapGesture().onEnded { v in
                let (e, o) = MapasMundo.ajuste(geo.size)
                let q = CGPoint(x: (v.location.x - o.x) / e, y: (v.location.y - o.y) / e)
                if let k = pts.indices.min(by: { hypot(pts[$0].x - q.x, pts[$0].y - q.y) < hypot(pts[$1].x - q.x, pts[$1].y - q.y) }),
                   hypot(pts[k].x - q.x, pts[k].y - q.y) < 70, fechas[k] <= hoy { dia = fechas[k] }
            })
        }
        .aspectRatio(1.5, contentMode: .fit)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Tema.linea))
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(L(fin ? "fr_bit_fin" : "fr_bit_camino", fechas.filter { ab.contains(Frases.indice($0)) }.count, fechas.count))
    }

    private func mover(_ n: Int) {
        guard let d = Fecha.cal.date(byAdding: .month, value: n, to: mes) else { return }
        mes = d > Date() ? Fecha.cal.date(from: Fecha.cal.dateComponents([.year, .month], from: Date()))! : d
    }
}

private struct DiaFrase: Identifiable { let fecha: Date; var id: Date { fecha } }

/// La hoja de un día: el sobre (del camino) o la moneda (financiera); al abrirlo, la frase.
struct HojaFrase: View {
    @Environment(Almacen.self) private var a
    @Environment(\.accessibilityReduceMotion) private var sinMovimiento
    let fin: Bool, fecha: Date
    @State private var p: CGFloat = 0
    var body: some View {
        let _ = a.version
        let i = Frases.indice(fecha), lista = fin ? FrasesFin.todas() : Frases.todas()
        let leida = (fin ? FrasesFin.abiertas(a, anio: Fecha.cal.component(.year, from: fecha)) : Frases.abiertas(a, en: fecha)).contains(i)
        VStack(spacing: 14) {
            Text(L(fin ? "fr_frase_fin" : "fr_frase_dia")).font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
            Text(fecha.formatted(date: .complete, time: .omitted)).font(.headline)
            if fin { MonedaFrase(p: leida ? max(p, 1) : p) } else { SobreFrase(p: leida ? max(p, 1) : p) }
            if leida, i < lista.count {
                Text("“" + lista[i].t + "”").font(Tema.serif(.title3)).multilineTextAlignment(.center).foregroundStyle(Tema.tinta)
                Text("— " + lista[i].libro).font(.footnote).foregroundStyle(Tema.tintaSuave)
            } else {
                Text(L(fin ? "fr_moneda_txt" : "fr_sobre_txt")).font(.subheadline).multilineTextAlignment(.center).foregroundStyle(Tema.tintaSuave)
                Button {
                    withAnimation(sinMovimiento ? nil : .easeOut(duration: 0.7)) { p = 1 }
                    if fin { FrasesFin.abrir(a, fecha) } else { Frases.abrir(a, fecha) }
                } label: { Text(L(fin ? "fr_lanzar" : "fr_abrir_sobre")).frame(minWidth: 180) }
                .buttonStyle(.borderedProminent).tint(fin ? Color(red: 0.11, green: 0.27, blue: 0.21) : Tema.burdeos)
            }
            Spacer(minLength: 0)
        }
        .padding(24)
        .sensoryFeedback(.impact(weight: .medium), trigger: leida)
    }
}

/// El sobre color papel con su lacre; la solapa se levanta al abrirlo (p: 0 → 1).
struct SobreFrase: View, Animatable {
    var p: CGFloat
    var animatableData: CGFloat { get { p } set { p = newValue } }
    var body: some View {
        Canvas { ctx, s in
            let w = s.width, h = s.height
            ctx.fill(Path(roundedRect: CGRect(origin: .zero, size: s), cornerRadius: 10), with: .linearGradient(Gradient(colors: [Color(red: 0.97, green: 0.94, blue: 0.87), Color(red: 0.92, green: 0.86, blue: 0.74)]), startPoint: .zero, endPoint: CGPoint(x: w, y: h)))
            var base = Path(); base.move(to: CGPoint(x: 0, y: h * 0.36)); base.addLine(to: CGPoint(x: w / 2, y: h * 0.78)); base.addLine(to: CGPoint(x: w, y: h * 0.36)); base.addLine(to: CGPoint(x: w, y: h)); base.addLine(to: CGPoint(x: 0, y: h)); base.closeSubpath()
            ctx.fill(base, with: .color(Color(red: 0.9, green: 0.83, blue: 0.69)))
            let pico = h * 0.62 * (1 - 2 * min(1, p))
            var solapa = Path(); solapa.move(to: .zero); solapa.addLine(to: CGPoint(x: w, y: 0)); solapa.addLine(to: CGPoint(x: w / 2, y: pico)); solapa.closeSubpath()
            ctx.fill(solapa.offsetBy(dx: 0, dy: 3), with: .color(Color(red: 0.31, green: 0.22, blue: 0.07).opacity(0.2)))
            ctx.fill(solapa, with: .color(p < 0.5 ? Color(red: 0.89, green: 0.81, blue: 0.66) : Color(red: 0.85, green: 0.76, blue: 0.59)))
        }
        .frame(width: 168, height: 108)
        // El sello de lacre de SuRoute en la punta de la solapa (igual que la web y Android); al abrirlo se parte y cae
        .overlay(alignment: .top) {
            Image("Sello").resizable().scaledToFit().frame(width: 56, height: 56)
                .shadow(color: Color(red: 0.24, green: 0.06, blue: 0.03).opacity(0.45), radius: 4, y: 3)
                .scaleEffect(1 - 0.3 * min(1, p)).rotationEffect(.degrees(-14 * Double(min(1, p))))
                .offset(y: 34 + 14 * min(1, p)).opacity(Double(1 - min(1, p * 1.6)))
        }
        .shadow(color: .black.opacity(0.18), radius: 8, y: 6)
        .accessibilityHidden(true)
    }
}

/// La moneda de SuRoute (igual que la web y Android): oro viejo con canto estriado, corona de puntos y la cordillera
/// con su sendero hasta la cumbre, donde ondea la bandera burdeos. Gira sobre sí misma al lanzarla (p: 0 → 1).
struct MonedaFrase: View {
    var p: CGFloat
    var lado: CGFloat = 125
    var body: some View {
        MonedaSuRoute()
            .frame(width: lado, height: lado)
            .rotation3DEffect(.degrees(Double(min(1, p)) * 1080), axis: (x: 0, y: 1, z: 0))
            .offset(y: -46 * 4 * min(1, p) * (1 - min(1, p)))
            .shadow(color: .black.opacity(0.22), radius: 8, y: 6)
            .accessibilityHidden(true)
    }
}

/// Dibuja la moneda en un espacio de 100 × 100 (como el SVG de la web), escalado al tamaño que tenga.
struct MonedaSuRoute: View {
    private static func c(_ h: UInt32, _ a: Double = 1) -> Color { Color(red: Double(h >> 16 & 255) / 255, green: Double(h >> 8 & 255) / 255, blue: Double(h & 255) / 255).opacity(a) }
    var body: some View {
        Canvas { ctx, s in
            let k = min(s.width, s.height) / 100
            func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * k, y: y * k) }
            func circulo(_ r: CGFloat, _ cx: CGFloat = 50, _ cy: CGFloat = 50) -> Path { Path(ellipseIn: CGRect(x: (cx - r) * k, y: (cy - r) * k, width: 2 * r * k, height: 2 * r * k)) }
            func ruta(_ xy: [CGFloat], dx: CGFloat = 0, dy: CGFloat = 0) -> Path { var p = Path(); p.move(to: pt(xy[0] + dx, xy[1] + dy)); var i = 2; while i < xy.count { p.addLine(to: pt(xy[i] + dx, xy[i + 1] + dy)); i += 2 }; p.closeSubpath(); return p }
            func C(_ h: UInt32, _ a: Double = 1) -> Color { MonedaSuRoute.c(h, a) }
            ctx.fill(circulo(49), with: .radialGradient(Gradient(colors: [C(0xF6E3B4), C(0xD2A24A), C(0x8F6A27)]), center: pt(36, 30), startRadius: 0, endRadius: 80 * k))
            ctx.stroke(circulo(46.4), with: .color(C(0x7A5719, 0.55)), style: StrokeStyle(lineWidth: 3 * k, dash: [0.9 * k, 1.5 * k]))
            ctx.fill(circulo(42), with: .radialGradient(Gradient(colors: [C(0xEBCB86), C(0xC08F38), C(0xA27629)]), center: pt(40, 32), startRadius: 0, endRadius: 75 * k))
            ctx.stroke(circulo(42), with: .color(C(0xFFF3D1, 0.55)), lineWidth: 0.8 * k)
            ctx.stroke(circulo(42.8), with: .color(C(0x6E4E16, 0.45)), lineWidth: 0.8 * k)
            ctx.stroke(circulo(37.5), with: .color(C(0x7A5719, 0.6)), style: StrokeStyle(lineWidth: 1.6 * k, lineCap: .round, dash: [0, 4.2 * k]))
            let monte: [CGFloat] = [20, 68, 36, 47, 43, 54, 55, 33, 80, 68]
            ctx.fill(ruta(monte, dx: 0.8, dy: 1.2), with: .color(C(0x6E4E16, 0.35)))
            ctx.fill(ruta(monte), with: .linearGradient(Gradient(colors: [C(0xF3DDA6), C(0xB98632), C(0x7A5719)]), startPoint: pt(20, 33), endPoint: pt(80, 68)))
            ctx.fill(ruta([55, 33, 49.5, 42.5, 53, 41, 55, 44, 57.5, 40.5, 61, 43]), with: .color(C(0xFFF3D1, 0.75)))
            var senda = Path(); senda.move(to: pt(30, 66)); senda.addQuadCurve(to: pt(40, 58), control: pt(42, 63))
            senda.addQuadCurve(to: pt(50, 51), control: pt(38, 53)); senda.addQuadCurve(to: pt(54, 41), control: pt(62, 49))
            ctx.stroke(senda, with: .color(C(0xFFF3D1, 0.8)), style: StrokeStyle(lineWidth: 1.3 * k, lineCap: .round, dash: [1.6 * k, 2.2 * k]))
            var asta = Path(); asta.move(to: pt(55, 33)); asta.addLine(to: pt(55, 21.5))
            ctx.stroke(asta, with: .color(C(0x5A3F12)), style: StrokeStyle(lineWidth: 1.3 * k, lineCap: .round))
            ctx.fill(ruta([55.6, 21.6, 64.5, 24.6, 55.6, 27.8]), with: .color(C(0x8A2E1D)))
            var base = Path(); base.move(to: pt(20, 68)); base.addLine(to: pt(80, 68))
            ctx.stroke(base, with: .color(C(0x6E4E16, 0.5)), lineWidth: 0.9 * k)
            ctx.draw(Text("$").font(.system(size: 11 * k, weight: .bold, design: .serif)).foregroundColor(C(0x5A3F12)), at: pt(50, 75.8))
        }
        .accessibilityHidden(true)
    }
}
