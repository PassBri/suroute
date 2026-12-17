import SwiftUI
import WebKit

/// Ver y editar páginas (igual que la web, ACC.albEditor en 67-album.js, y Android, EditorPaginas.kt):
/// todas las páginas del álbum a la vista con el motor compartido (modo «editor»); tocar una abre abajo sus textos,
/// la ubicación, cómo van las fotos y su diseño. Cada cambio se guarda y la página se vuelve a armar.
struct PaginaElegida: Equatable { let i: Int; let r: String; let tipo: String; var k = 0 }

struct EditorPaginasVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let alc: String
    let posts: [Post]
    let nombre: String
    var onHojear: () -> Void = {}
    @State private var doc: URL?
    @State private var paginas = 0
    @State private var sel: PaginaElegida?
    @State private var version = 0
    @State private var masDe: Recuerdo?

    var body: some View {
        let c = Album.cfg(a, alc)
        let formato = Album.texto(c, "fo").isEmpty ? "CUADRADO" : Album.texto(c, "fo")
        let diseno = Album.texto(c, "d").isEmpty ? (alc.hasPrefix("v:") ? "EXPEDICION" : "ANTIGUO") : Album.texto(c, "d")
        NavigationStack {
            VStack(spacing: 0) {
                HStack(spacing: 8) {
                    Picker(L("alb_formato"), selection: Binding(get: { formato }, set: { Album.poner(a, alc, "fo", $0); version += 1 })) {
                        Text(L("alb_fo_cuadrado")).tag("CUADRADO"); Text(L("alb_fo_vertical")).tag("VERTICAL")
                    }.pickerStyle(.segmented).frame(maxWidth: 220)
                    Menu {
                        ForEach(Album.disenos, id: \.0) { k, n, _, _ in Button { Album.poner(a, alc, "d", k); version += 1 } label: { if k == diseno { Label(L(n), systemImage: "checkmark") } else { Text(L(n)) } } }
                    } label: { Label(L(Album.disenos.first { $0.0 == diseno }?.1 ?? "alb_d_antiguo"), systemImage: "paintpalette").font(.subheadline) }
                    .accessibilityLabel(L("alb_ed_diseno_alb"))
                    Spacer()
                }
                .padding(.horizontal, 12).padding(.vertical, 8)
                ZStack {
                    Color(red: 0.906, green: 0.882, blue: 0.839)
                    if let doc { PaginasWeb(doc: doc, sel: sel) { sel = $0 } } else { ProgressView() }
                }
                Divider()
                ScrollView { panel.padding(16).frame(maxWidth: .infinity, alignment: .leading) }
                    .frame(maxHeight: sel == nil ? 90 : 360)
                    .background(Tema.hoja)
            }
            .navigationTitle(Album.nombre(a, alc)).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button { cerrar() } label: { Image(systemName: "xmark") }.accessibilityLabel(L("alb_cerrar")) }
                ToolbarItem(placement: .primaryAction) { Button { cerrar(); onHojear() } label: { Image(systemName: "book") }.accessibilityLabel(L("alb_ed_hojear")) }
            }
            .task(id: version) {
                if version > 0 { try? await Task.sleep(nanoseconds: 250_000_000) }
                if let r = await MotorAlbum.armar(await Album.datos(a, alc, posts: posts, nombre: nombre), modo: "editor") {
                    // Un archivo nuevo cada vez: así el visor sabe que cambió
                    let u = r.html.deletingLastPathComponent().appendingPathComponent("album-editor-\(version).html")
                    try? FileManager.default.removeItem(at: u); try? FileManager.default.copyItem(at: r.html, to: u)
                    doc = u; paginas = r.paginas
                }
            }
            .sheet(item: $masDe) { HojaRecuerdo($0).onDisappear { version += 1 } }
        }
    }

    @ViewBuilder private var panel: some View {
        let c = Album.cfg(a, alc)
        if let s = sel {
            VStack(alignment: .leading, spacing: 10) {
                Text(L("alb_ed_pagina", s.i + 1)).font(.caption).foregroundStyle(Tema.tintaSuave)
                switch s.tipo {
                case "portada", "apertura":
                    Text(L("alb_ed_portada")).font(.headline)
                    CampoCfg(alc: alc, k: "ti", titulo: L("alb_titulo"), valor: Album.texto(c, "ti")) { version += 1 }
                    CampoCfg(alc: alc, k: "su", titulo: L("alb_subtitulo"), valor: Album.texto(c, "su")) { version += 1 }
                    CampoCfg(alc: alc, k: "fr", titulo: L(alc.hasPrefix("v:") ? "alb_frase_viaje" : "alb_frase_anio"), valor: Album.texto(c, "fr")) { version += 1 }
                case "carta", "blanca":
                    Text(L("alb_carta")).font(.headline)
                    CampoCfg(alc: alc, k: "ca", titulo: L("alb_carta"), valor: Album.texto(c, "ca"), lineas: 5) { version += 1 }
                    CampoCfg(alc: alc, k: "fi", titulo: L("alb_firma"), valor: Album.texto(c, "fi")) { version += 1 }
                    CampoCfg(alc: alc, k: "mano", titulo: L("alb_mano"), valor: Album.texto(c, "mano")) { version += 1 }
                case "contra":
                    CampoCfg(alc: alc, k: "lema", titulo: L("alb_lema"), valor: Album.texto(c, "lema")) { version += 1 }
                default:
                    if s.r.hasPrefix("post:"), let p = posts.first(where: { "post:\($0.id)" == s.r }) {
                        // Una publicación: sus páginas se arman igual (quedan solo en este álbum; la publicación no cambia)
                        PaginasRecuerdoVista(r: Album.recuerdoPost(a, alc, p), exf: Album.lista(c, "exf"), pagSel: s.k, listo: { version += 1 }, onAgregar: nil,
                                             guardarCon: { x in Album.guardarPost(a, alc, p, x) })
                    } else if let r = Album.todos(a).first(where: { $0.id == s.r }) {
                        EditarRecuerdoPagina(r: r) { version += 1 } onMas: { masDe = r }
                        // Cada página a mano: su diseño, qué fotos lleva, en qué orden y de qué tamaño (igual que la web y Android)
                        PaginasRecuerdoVista(r: r, exf: Album.lista(c, "exf"), pagSel: s.k, listo: { version += 1 }, onAgregar: { masDe = r })
                    } else {
                        Text(L("alb_ed_otro")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                    }
                }
                Text(L("alb_ed_guardado")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            }
        } else {
            Text(L("alb_ed_toca")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
        }
    }
}

/// Un texto del álbum (portada, carta, lema): se guarda al terminar de escribir
private struct CampoCfg: View {
    @Environment(Almacen.self) private var a
    let alc: String, k: String, titulo: String, valor: String
    var lineas = 1
    let listo: () -> Void
    @State private var v = ""
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(titulo).font(.caption).foregroundStyle(Tema.tintaSuave)
            TextField(titulo, text: $v, axis: .vertical).lineLimit(lineas...max(lineas, 8)).textFieldStyle(.roundedBorder)
                .onSubmit(guardar)
            if v != valor { Button(L("guardar"), action: guardar).font(.subheadline) }
        }
        .onAppear { v = valor }
        .onChange(of: valor) { _, n in v = n }
    }
    private func guardar() { Album.poner(a, alc, k, v.trimmingCharacters(in: .whitespacesAndNewlines)); listo() }
}

/// Título, ubicación, texto, cómo van las fotos y diseño de las páginas de un recuerdo
private struct EditarRecuerdoPagina: View {
    @Environment(Almacen.self) private var a
    let r: Recuerdo
    let listo: () -> Void
    let onMas: () -> Void
    @State private var t = ""; @State private var l = ""; @State private var n = ""
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            TextField(L("alb_titulo"), text: $t).textFieldStyle(.roundedBorder)
            TextField(L("alb_ed_ubicacion"), text: $l).textFieldStyle(.roundedBorder).textContentType(.addressCity)
            TextField(L("alb_nota"), text: $n, axis: .vertical).lineLimit(2...6).textFieldStyle(.roundedBorder)
            if t != r.t || l != r.l || n != r.n {
                Button(L("guardar")) { var x = r; x.t = t.trimmingCharacters(in: .whitespaces); x.l = l.trimmingCharacters(in: .whitespaces); x.n = n.trimmingCharacters(in: .whitespacesAndNewlines); Album.guardar(a, x, antes: r); listo() }
                    .buttonStyle(.borderedProminent).tint(Tema.burdeos).foregroundStyle(Tema.sobreColor)
            }
            if r.pg.isEmpty {
                Picker(L("alb_combinacion"), selection: Binding(get: { r.ly.isEmpty ? "AUTO" : r.ly }, set: { v in var x = r; x.ly = v; Album.guardar(a, x, antes: r); listo() })) {
                    ForEach(Album.layouts, id: \.0) { k, nn in Text(L(nn)).tag(k) }
                }
            }
            Text(L("alb_dz")).font(.caption).foregroundStyle(Tema.tintaSuave)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    chip(L("alb_ed_igual"), sel: r.dz.isEmpty, color: nil) { var x = r; x.dz = ""; Album.guardar(a, x, antes: r); listo() }
                    ForEach(Album.disenos, id: \.0) { k, nn, _, color in chip(L(nn), sel: r.dz == k, color: Color(rgb: UInt32(color))) { var x = r; x.dz = k; Album.guardar(a, x, antes: r); listo() } }
                }
            }
            Button(L("alb_ed_mas"), action: onMas).font(.subheadline)
        }
        .onAppear { t = r.t; l = r.l; n = r.n }
        .onChange(of: r) { _, x in t = x.t; l = x.l; n = x.n }
    }
    private func chip(_ s: String, sel: Bool, color: Color?, _ hacer: @escaping () -> Void) -> some View {
        Button(action: hacer) {
            HStack(spacing: 6) {
                if let color { RoundedRectangle(cornerRadius: 4).fill(color).frame(width: 14, height: 14).overlay(RoundedRectangle(cornerRadius: 4).stroke(Tema.linea)) }
                Text(s).font(.subheadline.weight(sel ? .semibold : .regular))
            }
            .padding(.horizontal, 12).padding(.vertical, 7)
            .background(sel ? Tema.burdeosSuave : Color.clear, in: Capsule())
            .overlay(Capsule().stroke(sel ? Tema.burdeos : Tema.linea, lineWidth: sel ? 1.5 : 1))
        }
        .buttonStyle(.plain).accessibilityAddTraits(sel ? .isSelected : [])
    }
}

/// Las páginas en miniatura (WKWebView); cada toque llega por el mensaje «album»
private struct PaginasWeb: UIViewRepresentable {
    let doc: URL
    let sel: PaginaElegida?
    let alElegir: (PaginaElegida) -> Void
    func makeCoordinator() -> Coord { Coord(self) }
    func makeUIView(context: Context) -> WKWebView {
        let cfg = WKWebViewConfiguration(); cfg.userContentController.add(context.coordinator, name: "album")
        let w = WKWebView(frame: .zero, configuration: cfg); w.isOpaque = false; w.backgroundColor = .clear; w.navigationDelegate = context.coordinator
        return w
    }
    func updateUIView(_ w: WKWebView, context: Context) {
        context.coordinator.padre = self
        if context.coordinator.cargado != doc { context.coordinator.cargado = doc; w.loadFileURL(doc, allowingReadAccessTo: Album.biblioteca) }
    }
    static func dismantleUIView(_ w: WKWebView, coordinator: Coord) { w.configuration.userContentController.removeScriptMessageHandler(forName: "album") }
    final class Coord: NSObject, WKScriptMessageHandler, WKNavigationDelegate {
        var padre: PaginasWeb; var cargado: URL?
        init(_ p: PaginasWeb) { padre = p }
        func userContentController(_ u: WKUserContentController, didReceive m: WKScriptMessage) {
            guard let o = m.body as? [String: Any] else { return }
            let p = PaginaElegida(i: (o["i"] as? NSNumber)?.intValue ?? 0, r: o["r"] as? String ?? "", tipo: o["tipo"] as? String ?? "", k: (o["k"] as? NSNumber)?.intValue ?? 0)
            Task { @MainActor in self.padre.alElegir(p) }
        }
        func webView(_ w: WKWebView, didFinish navigation: WKNavigation!) {
            if let s = padre.sel { w.evaluateJavaScript("window.elegirPagina&&elegirPagina(\(s.i))") }
        }
    }
}

/// Las páginas de un recuerdo, armadas a mano (igual que la web y Android): el diseño de cada página, sus fotos y su orden,
/// pasarlas a otra página, recortarlas y hacerlas más pequeñas. Se guarda en el recuerdo («pg»).
private struct PaginasRecuerdoVista: View {
    @Environment(Almacen.self) private var a
    let r: Recuerdo
    let exf: Set<String>
    let pagSel: Int?
    let listo: () -> Void
    let onAgregar: (() -> Void)?
    /// Cómo se guarda: el recuerdo (por omisión) o la publicación en la configuración del álbum.
    var guardarCon: ((Recuerdo) -> Void)? = nil
    @State private var editar: FotoSel?
    private func grabar(_ x: Recuerdo) { if let guardarCon { guardarCon(x) } else { Album.guardar(a, x, antes: r) } }
    private struct FotoSel: Identifiable { let f: FotoAlb; var id: String { f.r } }
    private static let nombres = ["UNA": "alb_pg_una", "VERTICAL": "alb_pg_vertical", "COMPLETA": "alb_pg_completa", "MARCO": "alb_pg_marco",
                                  "DOS": "alb_pg_dos", "TRES": "alb_pg_tres", "CUATRO": "alb_pg_cuatro", "SEIS": "alb_pg_seis"]

    /// Las páginas como están: las armadas a mano o una propuesta a partir de cómo las arma el álbum solo.
    private var paginas: [PagAlb] {
        let fs = r.fotos.map(\.r).filter { !exf.contains($0) }
        if !r.pg.isEmpty { return r.pg.map { p in var x = p; x.f = p.f.filter { fs.contains($0) }; return x } }
        if let una = ["COMPLETA": "COMPLETA", "UNA": "UNA", "MARCO": "MARCO", "LADO": "VERTICAL"][r.ly] { return fs.map { PagAlb(ly: una, f: [$0]) } }
        let grupos = stride(from: 0, to: fs.count, by: 4).map { Array(fs[$0..<min($0 + 4, fs.count)]) }
        return grupos.isEmpty ? [PagAlb()] : grupos.map { PagAlb(ly: PagAlb.paraN($0.count), f: $0) }
    }
    private func guardar(_ cambio: (inout [PagAlb]) -> Void) {
        var ps = paginas
        cambio(&ps)
        for i in ps.indices where ps[i].f.count > PagAlb.cupo(ps[i].ly) { ps[i].ly = PagAlb.paraN(ps[i].f.count) }
        let ultima = ps.count - 1
        var x = r; x.pg = ps.enumerated().filter { !$0.element.f.isEmpty || $0.offset == ultima }.map(\.element)
        grabar(x); listo()
    }

    var body: some View {
        let ps = paginas, puestas = Set(ps.flatMap(\.f))
        let sueltas = r.fotos.filter { !exf.contains($0.r) && !puestas.contains($0.r) }
        VStack(alignment: .leading, spacing: 10) {
            Text(L("alb_pg_titulo")).font(.headline)
            Text(L("alb_pg_ayuda")).font(.caption).foregroundStyle(Tema.tintaSuave)
            ForEach(Array(ps.enumerated()), id: \.offset) { pi, p in pagina(pi, p, total: ps.count) }
            HStack {
                Button { guardar { $0.append(PagAlb()) } } label: { Label(L("alb_pg_nueva"), systemImage: "plus") }.buttonStyle(.bordered)
                if !r.pg.isEmpty { Button(L("alb_pg_auto")) { var x = r; x.pg = []; grabar(x); listo() }.buttonStyle(.bordered) }
            }
            if !sueltas.isEmpty {
                let destino = min(max(pagSel ?? ps.count - 1, 0), ps.count - 1)
                Text(L("alb_pg_sueltas", destino + 1)).font(.caption).foregroundStyle(Tema.tintaSuave)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(sueltas, id: \.r) { f in
                            Button { guardar { $0[destino].f.append(f.r) } } label: { FotoAlbum(ruta: f.r).frame(width: 64, height: 64).clipShape(RoundedRectangle(cornerRadius: 10)) }
                                .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
        .sheet(item: $editar) { sel in
            let f = sel.f
            HojaEncuadre(foto: f) { x in var n = r; n.fotos = r.fotos.map { $0.r == f.r ? x : $0 }; grabar(n); listo() }
        }
    }

    @ViewBuilder private func pagina(_ pi: Int, _ p: PagAlb, total: Int) -> some View {
        let cupo = PagAlb.cupo(p.ly), sel = pagSel == pi
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(L("alb_ed_pagina", pi + 1)).font(.subheadline.weight(.semibold))
                Text("\(p.f.count)/\(cupo)").font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                Spacer()
                boton("chevron.up", L("alb_pg_subir"), pi > 0) { guardar { $0.swapAt(pi, pi - 1) } }
                boton("chevron.down", L("alb_pg_bajar"), pi < total - 1) { guardar { $0.swapAt(pi, pi + 1) } }
                boton("trash", L("alb_pg_quitar"), true) { guardar { ps in ps.remove(at: pi); if ps.isEmpty { ps.append(PagAlb()) } } }
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(PagAlb.disenos, id: \.0) { ly, _ in
                        Button { guardar { $0[pi].ly = ly } } label: {
                            Text(L(Self.nombres[ly] ?? "alb_pg_una")).font(.caption.weight(p.ly == ly ? .semibold : .regular))
                                .padding(.horizontal, 10).frame(height: 32)
                                .background(p.ly == ly ? Tema.burdeosSuave : Color.clear, in: Capsule())
                                .overlay(Capsule().stroke(p.ly == ly ? Tema.burdeos : Tema.linea, lineWidth: 1))
                        }
                        .buttonStyle(.plain).accessibilityAddTraits(p.ly == ly ? .isSelected : [])
                    }
                }
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(p.f.enumerated()), id: \.offset) { j, ruta in
                        VStack(spacing: 0) {
                            FotoAlbum(ruta: ruta).frame(width: 132, height: 96).clipped()
                            HStack(spacing: 0) {
                                boton("arrow.left", L("alb_pg_antes"), j > 0) { guardar { $0[pi].f.swapAt(j, j - 1) } }
                                boton("arrow.right", L("alb_pg_despues"), j < p.f.count - 1) { guardar { $0[pi].f.swapAt(j, j + 1) } }
                                boton("arrow.up", L("alb_pg_a_anterior"), pi > 0) { guardar { ps in let x = ps[pi].f.remove(at: j); ps[pi - 1].f.append(x) } }
                            }
                            HStack(spacing: 0) {
                                boton("arrow.down", L("alb_pg_a_siguiente"), true) { guardar { ps in let x = ps[pi].f.remove(at: j); if pi + 1 >= ps.count { ps.append(PagAlb()) }; ps[pi + 1].f.insert(x, at: 0) } }
                                boton("crop", L("alb_pg_recortar"), true) { editar = r.fotos.first { $0.r == ruta }.map { FotoSel(f: $0) } }
                                boton("xmark", L("alb_pg_sacar"), true) { guardar { $0[pi].f.remove(at: j) } }
                            }
                        }
                        .frame(width: 132)
                        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 10))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Tema.linea))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                    }
                    if p.f.count < cupo, let onAgregar {
                        Button(action: onAgregar) {
                            VStack(spacing: 4) { Image(systemName: "plus"); Text(L("alb_pg_agregar")).font(.caption) }
                                .frame(width: 132, height: 156)
                                .overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Tema.linea, style: StrokeStyle(lineWidth: 1.5, dash: [5])))
                        }
                        .buttonStyle(.plain).foregroundStyle(Tema.tintaSuave)
                    }
                }
            }
            if p.f.count > cupo { Text(L("alb_pg_sobran", cupo)).font(.caption).foregroundStyle(Tema.burdeos) }
            if !p.f.isEmpty { TamanoPagina(t: p.t) { v in guardar { $0[pi].t = v } } }
        }
        .padding(10)
        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(sel ? Tema.burdeos : Tema.linea, lineWidth: sel ? 2 : 1))
    }

    private func boton(_ icono: String, _ nombre: String, _ activo: Bool, _ hacer: @escaping () -> Void) -> some View {
        Button(action: hacer) { Image(systemName: icono).font(.footnote.weight(.semibold)).frame(width: 44, height: 36) }
            .buttonStyle(.plain).foregroundStyle(activo ? Tema.tinta : Tema.tintaSuave.opacity(0.4)).disabled(!activo)
            .accessibilityLabel(nombre)
    }
}

/// El tamaño de las fotos de una página (60–100 %); se guarda al soltar.
private struct TamanoPagina: View {
    let t: Int
    let guardar: (Int) -> Void
    @State private var v = 100.0
    var body: some View {
        HStack {
            Text(L("alb_pg_tamano")).font(.caption)
            Slider(value: $v, in: 60...100, step: 5) { editando in if !editando { guardar(Int(v)) } }.tint(Tema.burdeos)
            Text("\(Int(v)) %").font(.caption.monospacedDigit()).frame(width: 44, alignment: .trailing)
        }
        .onAppear { v = Double(t) }
        .onChange(of: t) { _, n in v = Double(n) }
    }
}
