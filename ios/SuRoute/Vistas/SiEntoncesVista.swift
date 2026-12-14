import SwiftUI

/// Cuándo y dónde: intenciones de implementación (igual que la web, 76-si-entonces.js, y Android, SiEntonces.kt).
/// Gollwitzer, P. M. (1999). Implementation intentions: Strong effects of simple plans. American Psychologist, 54(7), 493–503.
/// Claves: sie#dia#AAAA-MM-DD y sie#anio#AAAA (workbook "sie"); el paso de la Brújula en mandala#<casilla>#<paso>#sie ("mandala").
/// Cada plan: <base>#c (cuando), #d (dónde), #h (entonces), #si y #en (si algo se cruza). Ejemplos ya escritos, sin IA.
enum SiEntonces {
    static let wb = "sie"
    static let campos = ["c", "d", "h", "si", "en"]
    static func dia(_ f: String) -> String { "sie#dia#\(f)" }
    static func anio(_ a: Int) -> String { "sie#anio#\(a)" }
    static func paso(_ casilla: String, _ p: Int) -> String { "mandala#\(casilla)#\(p)#sie" }
    static let ejDia = (0...3).map { "sie_ej_dia_\($0)" }
    static let ejAnio = (0...3).map { "sie_ej_anio_\($0)" }
    static func ejPaso(_ cod: String) -> [String] { ["sie_ej_" + (cod.isEmpty ? "vol" : cod.lowercased())] + ejDia.prefix(2) }
    /// Quita la palabra que ya pone la plantilla («Cuando», «Entonces», «Si», «en») si la persona la escribió.
    private static func sin(_ t: String, _ p: String) -> String {
        let x = t.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !p.isEmpty, x.count > p.count, x.lowercased().hasPrefix(p.lowercased()) else { return x }
        let resto = x.dropFirst(p.count)
        guard let c = resto.first, !c.isLetter else { return x }
        return String(resto).trimmingCharacters(in: CharacterSet(charactersIn: " ,:"))
    }
    /// El lugar que ya trae su preposición («del SENA», «al lado de la cama») va sin «en».
    private static let prep = ["del", "de", "al", "a", "junto", "cerca", "frente", "dentro", "fuera", "afuera", "sobre", "bajo", "entre", "desde", "antes", "después", "despues", "donde", "camino"]
    static func frases(_ v0: [String: String]) -> [String] {
        let es = (Locale.preferredLanguages.first ?? "").hasPrefix("es")
        let c = sin(v0["c"] ?? "", L("sie_cuando")), d = sin(v0["d"] ?? "", es ? "en" : ""), h = sin(v0["h"] ?? "", L("sie_entonces"))
        let si = sin(v0["si"] ?? "", L("sie_si")), en = sin(v0["en"] ?? "", L("sie_entonces"))
        var r: [String] = []
        if !c.isEmpty && !h.isEmpty {
            let primera = d.split(separator: " ").first.map { String($0).lowercased() } ?? ""
            r.append(d.isEmpty ? L("sie_frase2", c, h) : es && prep.contains(primera) ? L("sie_frase2", c, d + ", " + h) : L("sie_frase", c, d, h))
        }
        if !si.isEmpty && !en.isEmpty { r.append(L("sie_frase_si", si, en)) }
        return r
    }
    @MainActor static func leer(_ a: Almacen, _ base: String) -> [String: String] {
        Dictionary(uniqueKeysWithValues: campos.map { ($0, a.respuesta("\(base)#\($0)")) })
    }
    @MainActor private static func esc(_ s: String) -> String { TapasInforme.esc(s) }
    /// El plan en los informes (PDF), con estilos en línea; vacío si no hay plan.
    @MainActor static func informe(_ a: Almacen, _ base: String, _ titulo: String) -> String {
        let fr = frases(leer(a, base)); if fr.isEmpty { return "" }
        return "<div style=\"margin:10px 0;padding:10px 12px;border-radius:8px;background:#F6EEDC;break-inside:avoid\"><div style=\"font:700 11px/1.3 sans-serif;color:#86683A;margin-bottom:4px\">\(esc(titulo))</div>" +
            fr.map { "<div style=\"font:14px/1.45 Georgia,serif;color:#2B2522\">\(esc($0))</div>" }.joined() + "</div>"
    }
    /// Una línea corta para las tablas (los pasos de la Brújula).
    @MainActor static func linea(_ a: Almacen, _ base: String) -> String {
        let fr = frases(leer(a, base)); if fr.isEmpty { return "" }
        return "<small style=\"display:block;margin-top:2px;color:#86683A;font-style:italic\">\(esc(fr.joined(separator: " ")))</small>"
    }
    /// Tu año en el informe: la palabra, los anhelos, la cita fija y la carta (igual que la web y Android).
    @MainActor static func anioVida(_ a: Almacen, _ n: Int) -> String {
        let carta = a.respuesta("vida#\(n)#carta").trimmingCharacters(in: .whitespacesAndNewlines), palabra = a.respuesta("vida#\(n)#palabra").trimmingCharacters(in: .whitespacesAndNewlines)
        let anhelos = a.respuesta("vida#\(n)#anhelos").split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
        let cita = informe(a, anio(n), L("sie_inf_anio", n))
        if carta.isEmpty && palabra.isEmpty && anhelos.isEmpty && cita.isEmpty { return "" }
        func et(_ t: String) -> String { "<small style=\"display:block;font:600 11px sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#86683A;margin:12px 0 4px\">\(esc(t))</small>" }
        var h = "<h2>\(esc(L("inf_tu_anio", n)))</h2>"
        if !palabra.isEmpty { h += et(L("inf_palabra")) + "<p style=\"font:600 20px/1.3 Georgia,serif;color:#6B2A1A;margin:0\">\(esc(palabra))</p>" }
        if !anhelos.isEmpty { h += et(L("inf_anhelos")) + "<ul style=\"margin:0;padding-left:18px\">" + anhelos.map { "<li>\(esc($0))</li>" }.joined() + "</ul>" }
        h += cita
        if !carta.isEmpty {
            h += et(L("inf_carta", n)) + "<div style=\"padding:18px 22px;border-radius:10px;background:#FBF8F2;border:1px solid #E8DCC4;font:400 14px/1.7 Georgia,serif\">" +
                carta.split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }.map { "<p style=\"margin:0 0 9px\">\(esc($0))</p>" }.joined() + "</div>"
        }
        return h
    }
}

struct SiEntoncesVista: View {
    @Environment(Almacen.self) private var a
    let wb: String, base: String, ejemplos: [String], titulo: String, descripcion: String
    var enHoja = true
    @State private var v: [String: String] = [:]
    @State private var obst = false
    @State private var porque = false
    @State private var aviso = false

    static func dia(_ f: String, enHoja: Bool = true) -> SiEntoncesVista {
        SiEntoncesVista(wb: SiEntonces.wb, base: SiEntonces.dia(f), ejemplos: SiEntonces.ejDia, titulo: L("sie_dia_t"), descripcion: L("sie_dia_d"), enHoja: enHoja)
    }
    static func anio(_ n: Int) -> SiEntoncesVista {
        SiEntoncesVista(wb: SiEntonces.wb, base: SiEntonces.anio(n), ejemplos: SiEntonces.ejAnio, titulo: L("sie_anio_t", n), descripcion: L("sie_anio_d"))
    }
    static func paso(_ casilla: String, _ p: Int, _ cod: String) -> SiEntoncesVista {
        SiEntoncesVista(wb: "mandala", base: SiEntonces.paso(casilla, p), ejemplos: SiEntonces.ejPaso(cod), titulo: L("sie_paso_t"), descripcion: L("sie_paso_d"), enHoja: false)
    }

    private func poner(_ k: String, _ x: String) {
        v[k] = x
        a.responder(wb, "\(base)#\(k)", x.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "" : x)
    }
    private func campo(_ k: String) -> Binding<String> { Binding(get: { v[k] ?? "" }, set: { poner(k, $0) }) }

    var body: some View {
        if enHoja { Hoja { contenido } } else { VStack(alignment: .leading, spacing: 10) { contenido } }
    }

    @ViewBuilder private var contenido: some View {
        let ejs = ejemplos.map { L($0).components(separatedBy: "~") }.filter { $0.count == 3 }
        let e0 = ejs.first ?? ["", "", ""]
        let obs = (0...2).map { L("sie_obs_\($0)").components(separatedBy: "~") }.filter { $0.count == 2 }
        let fr = SiEntonces.frases(v)
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: "clock").foregroundStyle(Tema.oro).font(.title3)
            VStack(alignment: .leading, spacing: 2) {
                Text(titulo).font(.headline)
                Text(descripcion).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        }
        Text(fr.isEmpty ? L("sie_vacia") : fr.joined(separator: "\n"))
            .font(fr.isEmpty ? .subheadline.italic() : Tema.serif(.body, .regular))
            .foregroundStyle(fr.isEmpty ? Tema.tintaSuave : Tema.tinta)
            .frame(maxWidth: .infinity, alignment: .leading).padding(12)
            .background(fr.isEmpty ? Color.clear : Tema.oroSuave, in: RoundedRectangle(cornerRadius: 12))
            .overlay { if fr.isEmpty { RoundedRectangle(cornerRadius: 12).strokeBorder(Tema.linea, style: StrokeStyle(lineWidth: 1, dash: [4])) } }
        fila(L("sie_cuando"), "c", e0[0])
        fila(L("sie_donde"), "d", e0[1])
        fila(L("sie_entonces"), "h", e0[2])
        Text(L("sie_toca")).font(.caption).foregroundStyle(Tema.tintaSuave)
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(ejs.enumerated()), id: \.offset) { _, e in
                    Button((e[2].first.map { String($0).uppercased() } ?? "") + e[2].dropFirst()) { poner("c", e[0]); poner("d", e[1]); poner("h", e[2]); aviso = true }
                        .buttonStyle(.bordered).tint(Tema.oro).font(.subheadline)
                }
            }
        }
        if aviso { Text(L("sie_listo")).font(.caption).foregroundStyle(Tema.ok) }
        DisclosureGroup(isExpanded: Binding(get: { obst || !(v["si"] ?? "").isEmpty }, set: { obst = $0 })) {
            VStack(alignment: .leading, spacing: 8) {
                fila(L("sie_si"), "si", obs.first?[0] ?? "")
                fila(L("sie_entonces"), "en", obs.first?[1] ?? "")
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(Array(obs.enumerated()), id: \.offset) { _, o in
                            Button(L("sie_si") + " " + o[0] + "…") { poner("si", o[0]); poner("en", o[1]) }.buttonStyle(.bordered).tint(Tema.tintaSuave).font(.subheadline)
                        }
                    }
                }
            }
            .padding(.top, 6)
        } label: { Text(L("sie_obst")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos) }
        DisclosureGroup(isExpanded: $porque) {
            VStack(alignment: .leading, spacing: 6) {
                Text(L("sie_txt")).font(.caption)
                Text(L("sie_ref")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            }
            .padding(.top, 6)
        } label: { Text(L("sie_porque")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos) }
        .onAppear { leer() }
        .onChange(of: base) { _, _ in leer() }
    }

    private func leer() { v = Dictionary(uniqueKeysWithValues: SiEntonces.campos.map { ($0, a.respuesta("\(base)#\($0)")) }) }

    private func fila(_ etq: String, _ k: String, _ ph: String) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(etq).font(.caption).foregroundStyle(Tema.tintaSuave)
            TextField(ph, text: campo(k), axis: .vertical).lineLimit(1...3)
                .padding(.horizontal, 10).padding(.vertical, 8)
                .background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 10))
        }
    }
}
