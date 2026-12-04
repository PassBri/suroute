import SwiftUI

/// La mochila de cada categoría de gasto (igual que la web y Android): la verde (lo esencial) o la amarilla (lo variable).
/// La persona puede pasar una categoría a la otra mochila; se guarda en "fin#mochilas" { categoría: "verde" | "amarilla" }.
@MainActor
enum Mochilas {
    static let clave = "fin#mochilas"
    static func cambios() -> [String: String] { Fin.shared.json(clave, [String: String].self) ?? [:] }
    static func porDefecto(_ c: String) -> String {
        if let p = Propias.de(.gas).first(where: { $0.c == c }) { return p.mo == "verde" ? "verde" : "amarilla" }
        return SaludFin.fijas.contains(c) ? "verde" : "amarilla"
    }
    static func de(_ c: String) -> String { cambios()[c] ?? porDefecto(c) }
    static func poner(_ c: String, _ mo: String) {
        var x = cambios(); if mo == porDefecto(c) { x.removeValue(forKey: c) } else { x[c] = mo }
        Fin.shared.guardarJSON(clave, x.isEmpty ? nil : x)
    }
    static func asc(_ k: String, _ v: [String: Any] = [:]) -> String {
        var s = (InformeFin.textos["asc"] as? [String: String])?[k] ?? k
        for (a, b) in v { s = s.replacingOccurrences(of: "{\(a)}", with: "\(b)") }
        return s
    }
}

/// Las sumas por categoría de un periodo ("" todo, "2026" un año, "2026-11" un mes).
@MainActor
private func sumasCat(_ prefijo: String) -> (cat: [String: Double], ing: Double, gas: Double, aho: Double, inv: Double, gen: Double) {
    var cat: [String: Double] = [:], ing = 0.0, gas = 0.0, aho = 0.0, inv = 0.0, gen = 0.0
    for f in Movs.dias(prefijo) where f <= Fecha.iso() { for m in Movs.del(f) {
        cat["\(m.t):\(m.c)", default: 0] += m.m
        switch m.t { case "ing": ing += m.m; case "gas": gas += m.m; case "aho": aho += m.m; case "inv": inv += m.m; case "gen": gen += m.m; default: break }
    } }
    return (cat, ing, gas, aho, inv, gen)
}

private func colorMochila(_ k: String) -> Color {
    k == "verde" ? Color.dinamico(0x5E9C6E, 0x8CC796) : k == "amarilla" ? Color.dinamico(0xC9A24A, 0xE3C77A) : Tema.burdeos
}

/// Las tres mochilas del libro Cima financiera: cada una se abre con sus categorías y montos; un gasto se puede pasar
/// de la verde a la amarilla (o al revés). Arriba, qué es cada mochila.
struct MochilasHoja: View {
    @Environment(Almacen.self) private var a
    let prefijo: String
    @State private var abierta: String?
    @State private var info = false
    var body: some View {
        let _ = a.version
        let s = sumasCat(prefijo)
        let gasCats = TipoMov.gas.todasCategorias
        let verdeV = gasCats.filter { Mochilas.de($0) == "verde" }.reduce(0) { $0 + (s.cat["gas:\($1)"] ?? 0) }
        let valores: [String: Double] = ["verde": verdeV, "amarilla": s.gas - verdeV, "roja": s.aho + s.inv]
        let base = max(1, s.ing > 0 ? s.ing : valores.values.reduce(0, +))
        Hoja {
            HStack {
                Text(L("cu_mochilas")).font(.headline)
                Spacer()
                Button { withAnimation { info.toggle() } } label: { Label(Mochilas.asc("mochQue"), systemImage: "questionmark.circle").font(.caption.weight(.semibold)) }
            }
            Text(L("cu_mochilas_ayuda", 50, 30, 20)).font(.footnote).foregroundStyle(Tema.tintaSuave)
            if info {
                VStack(alignment: .leading, spacing: 12) {
                    ForEach(["verde", "amarilla", "roja"], id: \.self) { k in
                        let (ex, co) = k == "verde" ? ("explVerde", "consejoVerde") : k == "amarilla" ? ("explAmarilla", "consejoAmarilla") : ("explRoja", "consejoRoja")
                        HStack(alignment: .top, spacing: 10) {
                            RoundedRectangle(cornerRadius: 3).fill(colorMochila(k)).frame(width: 12, height: 12).padding(.top, 4)
                            VStack(alignment: .leading, spacing: 4) {
                                Text(L("cu_m_" + k) + " · " + L("cu_m_\(k)_d")).font(.subheadline.weight(.semibold))
                                Text(Mochilas.asc(ex)).font(.footnote)
                                Label(Mochilas.asc(co), systemImage: "info.circle").font(.footnote).foregroundStyle(Tema.burdeos)
                            }
                        }
                    }
                    Text(Mochilas.asc("mochNota")).font(.caption).foregroundStyle(Tema.tintaSuave)
                }
                .padding(12).background(Tema.linea.opacity(0.25), in: RoundedRectangle(cornerRadius: 14))
            }
            // La barra de las tres mochilas y lo libre
            GeometryReader { g in
                let libre = max(0, s.ing - s.gas - s.aho - s.inv), tot = max(1, valores.values.reduce(0, +) + libre)
                HStack(spacing: 0) {
                    ForEach(["verde", "amarilla", "roja"], id: \.self) { k in Rectangle().fill(colorMochila(k)).frame(width: g.size.width * (valores[k] ?? 0) / tot) }
                    Spacer(minLength: 0)
                }
                .background(Tema.linea.opacity(0.4)).clipShape(Capsule())
            }
            .frame(height: 14).padding(.vertical, 6)
            ForEach(["verde", "amarilla", "roja"], id: \.self) { k in
                let v = valores[k] ?? 0, p = v / base, ideal = k == "verde" ? 0.5 : k == "amarilla" ? 0.3 : 0.2
                let bien = k == "roja" ? p >= ideal : p <= ideal + 0.05, abre = abierta == k
                Button { withAnimation { abierta = abre ? nil : k } } label: {
                    HStack(spacing: 10) {
                        RoundedRectangle(cornerRadius: 3).fill(colorMochila(k)).frame(width: 12, height: 12)
                        VStack(alignment: .leading, spacing: 1) {
                            Text(L("cu_m_" + k)).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tinta)
                            Text(L("cu_m_\(k)_d")).font(.caption2).foregroundStyle(Tema.tintaSuave)
                        }
                        Spacer()
                        Text(Plata.texto(v)).font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tinta)
                        Text(s.ing > 0 ? "\(Int((p * 100).rounded())) %" : "—").font(.subheadline.weight(.semibold).monospacedDigit()).frame(width: 52, alignment: .trailing)
                            .foregroundStyle(s.ing <= 0 ? Tema.tintaSuave : bien ? Tema.ok : Tema.burdeos)
                        Image(systemName: abre ? "chevron.up" : "chevron.down").font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    .frame(minHeight: 44).contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                if abre {
                    let cs = Self.catsDe(k, s.cat, gasCats)
                    VStack(alignment: .leading, spacing: 6) {
                        if cs.isEmpty { Text(Mochilas.asc("mochVacia")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                        ForEach(cs, id: \.1) { t, c, monto in
                            let nom = (TipoMov(rawValue: t) ?? .gas).nombreCat(c)
                            HStack(spacing: 8) {
                                VStack(alignment: .leading, spacing: 3) {
                                    Text(nom).font(.subheadline).foregroundStyle(monto > 0 ? Tema.tinta : Tema.tintaSuave).lineLimit(1)
                                    GeometryReader { g in
                                        Capsule().fill(Tema.linea.opacity(0.5)).overlay(alignment: .leading) {
                                            Capsule().fill(colorMochila(k)).frame(width: v > 0 && monto > 0 ? max(4, g.size.width * monto / v) : 0) }
                                    }
                                    .frame(height: 5)
                                }
                                Text(Plata.texto(monto)).font(.caption.monospacedDigit().weight(.medium))
                                Text(v > 0 ? "\(Int((monto / v * 100).rounded())) %" : "0 %").font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave).frame(width: 40, alignment: .trailing)
                                if k == "roja" { Text(Mochilas.asc("fija")).font(.caption2).foregroundStyle(Tema.tintaSuave) }
                                else {
                                    Menu {
                                        ForEach(["verde", "amarilla"], id: \.self) { mo in
                                            Button(Mochilas.asc(mo)) { Mochilas.poner(c, mo) }
                                        }
                                    } label: { HStack(spacing: 2) { Text(Mochilas.asc(k)); Image(systemName: "chevron.up.chevron.down") }.font(.caption.weight(.medium)) }
                                    .accessibilityLabel(Mochilas.asc("pasarA"))
                                }
                            }
                            .frame(minHeight: 40)
                        }
                        Text(Mochilas.asc(k == "roja" ? "tipRoja" : "tipOtra")).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    .padding(.leading, 22).padding(.bottom, 6)
                }
            }
        }
    }
}

extension MochilasHoja {
    /// Las categorías de una mochila con lo que salió en cada una (la roja: ahorro e inversión).
    static func catsDe(_ k: String, _ cat: [String: Double], _ gasCats: [String]) -> [(String, String, Double)] {
        var r: [(String, String, Double)] = []
        if k == "roja" {
            for t in [TipoMov.aho, TipoMov.inv] { for c in t.todasCategorias { let v = cat["\(t.rawValue):\(c)"] ?? 0; if v > 0 { r.append((t.rawValue, c, v)) } } }
        } else {
            for c in gasCats where Mochilas.de(c) == k { r.append(("gas", c, cat["gas:\(c)"] ?? 0)) }
        }
        return r.sorted { $0.2 > $1.2 }
    }
}

/// ¿A dónde fue tu dinero? Todas las categorías de mayor a menor (las 7 mayores con color propio, el resto en «Otras»,
/// que se abre); cada fila abre sus movimientos en el Registro. Las categorías propias sin movimientos se nombran al final.
struct CategoriasHoja: View {
    @Environment(Almacen.self) private var a
    let prefijo: String, escala: EscalaReg, fecha: String
    @State private var otras = false
    private func nom(_ k: String) -> String { let p = k.split(separator: ":", maxSplits: 1).map(String.init); return (TipoMov(rawValue: p[0]) ?? .gas).nombreCat(p.count > 1 ? p[1] : "otro") }
    private let colores: [Color] = ([0x6B2A1A, 0x2F5D7C, 0x86683A, 0x5E9C6E, 0x6A4A7E, 0xA0522D, 0x3E5868, 0x98A6AD] as [UInt32]).map { Color.dinamico($0, $0) }
    var body: some View {
        let _ = a.version
        let s = sumasCat(prefijo)
        let todas = s.cat.filter { !$0.key.hasPrefix("ing:") && $0.value > 0 }.sorted { $0.value > $1.value }
        let usadas = Set(todas.map(\.key))
        let sinMovs = [TipoMov.gas, .aho, .inv, .gen].flatMap { t in Propias.de(t).map { ("\(t.rawValue):\($0.c)", $0.n) } }.filter { !usadas.contains($0.0) }
        let total = todas.reduce(0) { $0 + $1.value }
        let top = todas.count > 8 ? Array(todas.prefix(7)) : todas, resto = todas.count > 8 ? Array(todas.dropFirst(7)) : []
        Hoja {
            Text(L("cu_a_donde")).font(.headline)
            if todas.isEmpty { Text(L("cu_cats_vacio")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
            else {
                Text(Mochilas.asc("salieron", ["v": Plata.texto(total)])).font(.footnote).foregroundStyle(Tema.tintaSuave)
                ForEach(Array(top.enumerated()), id: \.element.key) { i, kv in fila(kv.key, nom(kv.key), kv.value, total, colores[min(i, 7)]) }
                if !resto.isEmpty {
                    Button { withAnimation { otras.toggle() } } label: {
                        HStack(spacing: 10) {
                            RoundedRectangle(cornerRadius: 3).fill(colores[7]).frame(width: 10, height: 10)
                            Text(L("cat_otras", resto.count)).font(.subheadline).foregroundStyle(Tema.tinta)
                            Image(systemName: otras ? "chevron.up" : "chevron.down").font(.caption).foregroundStyle(Tema.tintaSuave)
                            Spacer()
                            let v = resto.reduce(0) { $0 + $1.value }
                            Text(Plata.texto(v)).font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(Tema.tinta)
                            Text("\(Int((v / total * 100).rounded())) %").font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave).frame(width: 44, alignment: .trailing)
                        }
                        .frame(minHeight: 44).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    if otras { ForEach(resto, id: \.key) { kv in fila(kv.key, nom(kv.key), kv.value, total, colores[7].opacity(0.55)).padding(.leading, 18) } }
                }
            }
            if !sinMovs.isEmpty {
                Label(Mochilas.asc("catVacias", ["l": sinMovs.map(\.1).joined(separator: ", ")]), systemImage: "info.circle").font(.footnote).foregroundStyle(Tema.tintaSuave)
                    .padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.linea.opacity(0.25), in: RoundedRectangle(cornerRadius: 12))
            }
        }
    }
    @ViewBuilder private func fila(_ k: String, _ n: String, _ v: Double, _ total: Double, _ c: Color) -> some View {
        NavigationLink(value: RutaFin.registroCat(escala, fecha, k)) {
            HStack(spacing: 10) {
                RoundedRectangle(cornerRadius: 3).fill(c).frame(width: 10, height: 10)
                Text(n).font(.subheadline).foregroundStyle(Tema.tinta).lineLimit(1)
                if !k.hasPrefix("gas:"), let t = TipoMov(rawValue: String(k.prefix { $0 != ":" })) {
                    Text(t.nombre).font(.caption2.weight(.medium)).foregroundStyle(t.color).padding(.horizontal, 6).padding(.vertical, 1).background(t.color.opacity(0.14), in: Capsule())
                }
                Spacer()
                Text(Plata.texto(v)).font(.subheadline.monospacedDigit().weight(.semibold)).foregroundStyle(Tema.tinta)
                Text("\(Int((v / max(1, total) * 100).rounded())) %").font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave).frame(width: 44, alignment: .trailing)
            }
            .frame(minHeight: 44).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityHint(Mochilas.asc("verMovs", ["c": n]))
    }
}
