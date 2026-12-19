import SwiftUI
import WidgetKit

@main
struct SuRouteApp: App {
    @State private var almacen = Almacen.shared
    var body: some Scene {
        WindowGroup {
            Raiz()
                .overlay { CapaMomentos() }   // bandera, moneda y sello de lacre
                .environment(almacen)
                .tint(Tema.burdeos)
                .task { await almacen.arrancar() }
                .onChange(of: almacen.version) { _, _ in PuenteWidget.actualizar() }
                .onChange(of: almacen.sincronizado) { _, _ in PuenteWidget.actualizar() }
        }
    }
}

/// La entrada: sin sesión, la pantalla para entrar o crear la cuenta; con sesión, las pestañas.
struct Raiz: View {
    @Environment(Almacen.self) private var a
    @Environment(\.scenePhase) private var fase
    @State private var vinculo: String?
    struct AnioCodigo: Identifiable { let id: String }
    @State private var carta = CartaBienvenidaVista.leida || (Config.demo && Config.pestanaInicial != "carta")
    /// Cuenta nueva: sin nombre ni primer uso hecho (en Android o la web ya lo habría marcado).
    private var faltaPrimerUso: Bool {
        if Config.pestanaInicial == "inicio" { return true }
        guard a.sincronizado, !Config.demo else { return false }
        let p = Perfil(a)
        return p.d["onboardingCompleto"]?.bool != true && p.nombre.isEmpty && p.cumbre.isEmpty
    }
    var body: some View {
        Group {
            if !carta { CartaBienvenidaVista { withAnimation { carta = true } } }
            else if a.uid == nil { Entrar() }
            else if faltaPrimerUso { OnboardingVista() }
            else { Pestanas() }
        }
        .task(id: a.sincronizado) { if a.sincronizado { await Recordatorios.programar(); await AvisosAlbum.programar(a) } }
        .onChange(of: fase) { _, f in if f == .active { PuenteWidget.actualizar(); Task { await a.traerDeLaNube() } } }
        .onOpenURL { u in
            guard u.scheme == "rutacima" else { return }
            // Desde los widgets: rutacima://anotar/gas (anotar en el día de hoy) y rutacima://brujula
            if u.host == "anotar" { AtajoWidget.shared.anotar = u.lastPathComponent; AtajoWidget.shared.pestana = "finanzas"; return }
            if u.host == "brujula" { AtajoWidget.shared.pestana = "brujula"; return }
            if u.host == "ascenso" { AtajoWidget.shared.pestana = "finanzas"; return }
            if let c = Vinculo.codigo(u.absoluteString) { vinculo = c }
        }
        .sheet(item: Binding(get: { vinculo.map(AnioCodigo.init) }, set: { vinculo = $0?.id })) { x in NavigationStack { WebVista(codigoEntrante: x.id) } }
    }
}

/// Las pestañas al estilo iPhone: ícono con su nombre. Publicar es una acción (botón de redactar en
/// Comunidad, como en Mail), no una pestaña; el perfil va en el botón de arriba a la derecha.
/// A dónde ir cuando se abre la app desde un widget.
@MainActor @Observable
final class AtajoWidget {
    static let shared = AtajoWidget()
    var pestana: String?
    /// El tipo para anotar en el día de hoy (ing, gas, aho, inv, gen).
    var anotar: String?
}

struct Pestanas: View {
    enum P: String { case hoy, ruta, brujula, comunidad, finanzas }
    @State private var atajo = AtajoWidget.shared
    @State private var sel: P = P(rawValue: (Config.pestanaInicial ?? Pestanas.abrirEn).replacingOccurrences(of: "81", with: "").replacingOccurrences(of: "publicar", with: "comunidad")) ?? .hoy
    /// Dónde se abre la app (Ajustes). Automático, igual que Android: Comunidad con cuenta y cumbre escrita; si no, Mi ruta.
    @MainActor static var abrirEn: String {
        let e = UserDefaults.standard.string(forKey: "abrir_en") ?? "auto"
        if e != "auto" { return e }
        return Perfil(Almacen.shared).cumbre.isEmpty ? "ruta" : "comunidad"
    }
    var body: some View {
        TabView(selection: $sel) {
            HoyVista().tabItem { Label(L("tab_hoy"), systemImage: "sun.horizon") }.tag(P.hoy)
            MiRutaVista().tabItem { Label(L("tab_ruta"), systemImage: "mountain.2") }.tag(P.ruta)
            BrujulaVista(abrir81: Config.pestanaInicial == "brujula81").tabItem { Label(L("ios_tab_brujula"), systemImage: "safari") }.tag(P.brujula)
            ComunidadVista(abrirPublicar: Config.pestanaInicial == "publicar").tabItem { Label(L("tab_comunidad"), systemImage: "flame") }.tag(P.comunidad)
            FinanzasVista().tabItem { Label(L("ios_tab_finanzas"), systemImage: "dollarsign.circle") }.tag(P.finanzas)
        }
        .onChange(of: atajo.pestana, initial: true) { _, p in if let p, let x = P(rawValue: p) { sel = x; atajo.pestana = nil } }
        .sheet(isPresented: .constant(Config.pestanaInicial == "cuenta")) { CuentaVista() }
        .fullScreenCover(isPresented: .constant(["bienestar", "ajustes", "agenda", "mes", "deudas", "metasfin"].contains(Config.pestanaInicial ?? ""))) {
            NavigationStack {
                switch Config.pestanaInicial {
                case "ajustes": AjustesVista()
                case "agenda": AgendaVista()
                case "mes": MesVista()
                case "deudas": DeudasVista()
                case "metasfin": MetasFinVista()
                default: BienestarVista()
                }
            }
        }
    }
}

/// El botón del perfil (arriba a la derecha en cada pestaña): abre tu cuenta.
struct BotonPerfil: View {
    @Environment(Almacen.self) private var a
    @State private var abierto = false
    var body: some View {
        Button { abierto = true } label: { Avatar(url: nil, nombre: Perfil(a).nombre.isEmpty ? "?" : Perfil(a).nombre, tam: 32) }
            .accessibilityLabel(L("tab_perfil"))
            .sheet(isPresented: $abierto) { CuentaVista() }
    }
}

/// Le deja a los widgets («Tu paso de hoy» y «Marcar el día») los hábitos de hoy, el siguiente que falta y lo que vence
/// más pronto; y aplica lo que se marcó desde el widget con la app cerrada.
@MainActor
enum PuenteWidget {
    private static var ultimo = ""
    static func actualizar() {
        let a = Almacen.shared
        aplicarPendientes(a)
        let h = Habitos.lista(a), m = Habitos.marcados(a)
        let lista = h.map { HabitoWidget(id: $0.id, t: $0.texto, h: m.contains($0.id)) }
        let v = proximoVencimiento(a)
        var r = ResumenWidget(hechos: lista.filter(\.h).count, total: h.count, cumbre: Perfil(a).cumbre,
                              siguiente: lista.first { !$0.h }?.t ?? "", fecha: Fecha.iso(),
                              habitos: lista, vence: v?.0, venceFecha: v?.1)
        // «Mi Brújula»: la de este año si existe; si no, la general
        let b = Brujula(a, anio: Fecha.anio).vacia ? Brujula(a, anio: nil) : Brujula(a, anio: Fecha.anio)
        let hoy = Fecha.iso()
        r.cumbreBrujula = b.cumbre?.titulo
        r.metasBrujula = b.campamentos.compactMap { $0 }.compactMap { c -> MetaWidget? in
            let subs: [SubMetaWidget] = (0..<8).compactMap { p in
                let t = b.paso(a, c, p).trimmingCharacters(in: .whitespacesAndNewlines)
                guard !t.isEmpty else { return nil }
                let base = Brujula.clavePaso(c.clave, p)
                let js = a.respuesta(base + "#jornadas").split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
                return SubMetaWidget(p: p, t: t, j: js.count, req: Int(a.respuesta(base + "#req")) ?? 3, hoy: js.contains(hoy), g: b.hecho(a, c, p))
            }
            return subs.isEmpty ? nil : MetaWidget(clave: c.clave, t: c.titulo, subs: subs)
        }
        // «Ascenso financiero»: con PIN o cifrado, las cifras no salen de la app
        let fin = Fin.shared
        r.finProtegido = fin.conBloqueo || fin.cifrado
        if r.finProtegido != true {
            let t = Movs.totales(String(hoy.prefix(7)))
            r.finMes = FinWidget(ing: t.ing, gas: t.gas, aho: t.aho, inv: t.inv, gen: t.gen, moneda: Plata.moneda)
        }
        let firma = (try? JSONEncoder().encode(r)).map { $0.base64EncodedString() } ?? ""
        guard firma != ultimo else { return }
        ultimo = firma; r.guardar(); WidgetCenter.shared.reloadAllTimelines()
    }

    /// Lo marcado en el widget con la app cerrada queda como en el widget (y de ahí viaja a la web y Android).
    private static func aplicarPendientes(_ a: Almacen) {
        guard a.uid != nil, a.sincronizado || Config.demo else { return }
        let p = PendientesWidget.leer(); guard !p.isEmpty else { return }
        PendientesWidget.limpiar()
        for (k, marcado) in p {
            // La jornada de una sub-meta: «j|fecha|casilla|paso»
            if k.hasPrefix("j|") {
                let x = k.split(separator: "|").map(String.init)
                if x.count == 4, let paso = Int(x[3]) { jornada(a, casilla: x[2], paso: paso, fecha: x[1], si: marcado) }
                continue
            }
            let partes = k.split(separator: "|", maxSplits: 1).map(String.init); guard partes.count == 2 else { continue }
            if Habitos.marcados(a, partes[0]).contains(partes[1]) != marcado { Habitos.alternar(a, partes[1], partes[0]) }
        }
    }

    /// La jornada de [fecha] en una sub-meta (igual que Android y la web): al juntar las que pide, queda ganada; al quitar
    /// la del día en que se ganó, deja de estarlo.
    static func jornada(_ a: Almacen, casilla: String, paso: Int, fecha: String, si: Bool) {
        let base = Brujula.clavePaso(casilla, paso)
        var js = Set(a.respuesta(base + "#jornadas").split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty })
        let req = Int(a.respuesta(base + "#req")) ?? 3
        let hecho = a.respuesta(base + "#hecho").trimmingCharacters(in: .whitespaces)
        if si {
            guard hecho.isEmpty, !js.contains(fecha) else { return }
            js.insert(fecha)
            a.responder("mandala", base + "#jornadas", js.sorted().joined(separator: ","))
            a.responder("mandala", base + "#req", String(req))
            if js.count >= req { a.responder("mandala", base + "#hecho", fecha) }
        } else {
            guard js.contains(fecha) else { return }
            js.remove(fecha)
            a.responder("mandala", base + "#jornadas", js.sorted().joined(separator: ","))
            if hecho == fecha && js.count < req { a.responder("mandala", base + "#hecho", "") }
        }
    }

    /// Lo que vence más pronto desde hoy: la cumbre, una meta del año o una sub-meta (nombre y aaaa-mm-dd), igual que Android.
    static func proximoVencimiento(_ a: Almacen) -> (String, String)? {
        let hoy = Fecha.iso()
        var mejor: (String, String)?
        func ver(_ nombre: String, _ fin: Date?) {
            guard let fin, !nombre.isEmpty else { return }
            let f = FechasSub.iso(fin)
            if f >= hoy, mejor == nil || f < mejor!.1 { mejor = (nombre, f) }
        }
        func lineas(_ t: String) -> [(Int, String)] {
            t.components(separatedBy: "\n").map { $0.trimmingCharacters(in: .whitespaces) }.enumerated().filter { !$0.element.isEmpty }.map { ($0.offset, $0.element) }
        }
        for (letra, tipo, campo) in [("p", "proposito", "metasEspecificas"), ("a", "meta_anio", "subMetas")] {
            for d in (a.docs[tipo] ?? [:]).values {
                ver(d.t("titulo"), FechasSub.deMs(d.i("fechaFin")))
                guard let id = d.i("id") else { continue }
                let fx = FechasSub.leer(a, letra, Int64(id))
                for (n, t) in lineas(d.t(campo)) { ver(t, fx[n]?.f) }
            }
        }
        return mejor
    }
}
