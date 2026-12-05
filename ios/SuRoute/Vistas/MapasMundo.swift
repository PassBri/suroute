import SwiftUI

/// Un mapa del mundo por mes (igual que la web, 62-bitacora-frases.js, y Android, MapasMundo.kt): cada mes se sube una
/// montaña distinta (assets/mapas-mundo/mapas.json). El recorrido serpentea desde abajo y la meta, el último día, queda
/// en la cumbre. Son mapas de orientación inspirados en cada montaña, no cartografía real.
enum MapasMundo {
    static let W: CGFloat = 1200, H: CGFloat = 800
    private static let paso = 10

    struct Mapa {
        let c: String, alt: Int
        let abierto: [Path], veg: [Path], agua: [Path], glaciar: [Path], mar: Path?, rio: Path?, curvas: Path, indice: Path
        let linea: [CGPoint]
    }
    private struct Dato: Decodable {
        let c: String, alt: Int, cerros: [[Double]], abierto: [[Double]], veg: [[Double]], agua: [[Double]]
        let glaciar: [[Double]]?, rio: [[Double]]?, mar: [Dato.Valor]?
        enum Valor: Decodable { case t(String), n(Double)
            init(from d: Decoder) throws { let c = try d.singleValueContainer(); if let s = try? c.decode(String.self) { self = .t(s) } else { self = .n(try c.decode(Double.self)) } }
            var texto: String { if case .t(let s) = self { return s }; return "" }
            var numero: Double { if case .n(let v) = self { return v }; return 0 }
        }
    }
    private struct Archivo: Decodable { let mapas: [Dato] }
    private static let datos: [Dato] = {
        guard let u = Bundle.main.url(forResource: "mapas", withExtension: "json", subdirectory: "mapas-mundo"),
              let d = try? Data(contentsOf: u), let a = try? JSONDecoder().decode(Archivo.self, from: d) else { return [] }
        return a.mapas
    }()
    @MainActor private static var cache: [Int: Mapa] = [:]

    private static func mancha(_ m: [Double]) -> Path {
        let cx = m[0], cy = m[1], r = m[2], f = m[3]
        let pts = (0..<28).map { k -> CGPoint in
            let a = Double(k) / 28 * .pi * 2, rr = r * (1 + 0.2 * sin(3 * a + f) + 0.1 * sin(5 * a + f * 2.3))
            return CGPoint(x: cx + rr * cos(a), y: cy + rr * 0.8 * sin(a))
        }
        func md(_ p: CGPoint, _ q: CGPoint) -> CGPoint { CGPoint(x: (p.x + q.x) / 2, y: (p.y + q.y) / 2) }
        var p = Path(); p.move(to: md(pts[27], pts[0]))
        for (k, q) in pts.enumerated() { p.addQuadCurve(to: md(q, pts[(k + 1) % 28]), control: q) }
        p.closeSubpath(); return p
    }

    /// El mapa del mes [mes] (0 = enero), o nil si no hay datos.
    @MainActor static func de(_ mes: Int) -> Mapa? {
        if let m = cache[mes] { return m }
        guard mes >= 0, mes < datos.count else { return nil }
        let m = datos[mes], i = Double(mes), cerros = m.cerros
        guard !cerros.isEmpty else { return nil }
        func altura(_ x: Double, _ y: Double) -> Double {
            var h = 0.0
            for c in cerros { h += c[2] * exp(-((x - c[0]) * (x - c[0]) + (y - c[1]) * (y - c[1])) / (2 * c[3] * c[3])) }
            return h + 0.045 * sin(x * 0.012 + 1.3 + i) * cos(y * 0.015 + 0.4 + i * 0.7) + 0.03 * sin((x + y) * 0.02 + 2.1 + i * 1.3) + 0.02 * cos(x * 0.031 - y * 0.011 + i)
        }
        let cols = Int(W) / paso + 1, filas = Int(H) / paso + 1, P = CGFloat(paso)
        var g = [Double](repeating: 0, count: cols * filas)
        for j in 0..<filas { for q in 0..<cols { g[j * cols + q] = altura(Double(q * paso), Double(j * paso)) } }
        var normal = Path(), indice = Path()
        for k in 1...22 {
            let lv = 0.03 + Double(k) * 0.045, esIndice = (k + 1) % 5 == 0
            for j in 0..<(filas - 1) { for q in 0..<(cols - 1) {
                let a = g[j * cols + q], b = g[j * cols + q + 1], c = g[(j + 1) * cols + q + 1], d = g[(j + 1) * cols + q]
                let caso = (a > lv ? 8 : 0) | (b > lv ? 4 : 0) | (c > lv ? 2 : 0) | (d > lv ? 1 : 0)
                if caso == 0 || caso == 15 { continue }
                let x = CGFloat(q) * P, y = CGFloat(j) * P
                func t(_ u: Double, _ v: Double) -> CGFloat { CGFloat((lv - u) / (v - u)) }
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
        // El mar a un lado (norte u oeste), con la costa ondulada
        var mar: Path? = nil, izqM: CGFloat = 110
        if let mj = m.mar, mj.count == 2 {
            let lado = mj[0].texto, an = mj[1].numero; var p = Path(); p.move(to: .zero)
            if lado == "n" { p.addLine(to: CGPoint(x: W, y: 0)); var x = Double(W); while x >= 0 { p.addLine(to: CGPoint(x: x, y: an + 14 * sin(x * 0.012 + i))); x -= 40 } }
            else { var y = 0.0; while y <= Double(H) { p.addLine(to: CGPoint(x: an + 14 * sin(y * 0.015 + i), y: y)); y += 40 }; p.addLine(to: CGPoint(x: 0, y: H)); izqM = CGFloat(an) + 80 }
            p.closeSubpath(); mar = p
        }
        var rio: Path? = nil
        if let r = m.rio, r.count > 1 {
            var p = Path(); p.move(to: CGPoint(x: r[0][0], y: r[0][1]))
            for k in 1..<r.count { if k == r.count - 1 { p.addLine(to: CGPoint(x: r[k][0], y: r[k][1])) }
                else { p.addQuadCurve(to: CGPoint(x: (r[k][0] + r[k + 1][0]) / 2, y: (r[k][1] + r[k + 1][1]) / 2), control: CGPoint(x: r[k][0], y: r[k][1])) } }
            rio = p
        }
        // El sendero: serpentea en filas desde abajo y la última fila termina en la cumbre
        let sx = CGFloat(cerros[0][0]), sy = CGFloat(cerros[0][1]), derM: CGFloat = 1090, y0: CGFloat = 720
        let R = max(3, Int((y0 - sy) / 125) + 1)
        let ys = (0..<R).map { y0 - CGFloat($0) * (y0 - sy) / CGFloat(R - 1) }
        let ultimo = sx > (izqM + derM) / 2 ? izqM : derM
        let lados = ys.indices.map { k -> CGFloat in (R - 1 - k) % 2 == 0 ? ultimo : (ultimo == izqM ? derM : izqM) }
        var linea: [CGPoint] = []
        for (k, y) in ys.enumerated() {
            if k < R - 1 { linea += [CGPoint(x: lados[k], y: y), CGPoint(x: lados[k] == izqM ? derM : izqM, y: y)] }
            else { linea += [CGPoint(x: lados[k], y: y), CGPoint(x: sx, y: sy)] }
        }
        let mapa = Mapa(c: m.c, alt: m.alt, abierto: m.abierto.map(mancha), veg: m.veg.map(mancha), agua: m.agua.map(mancha), glaciar: (m.glaciar ?? []).map(mancha),
                        mar: mar, rio: rio, curvas: normal, indice: indice, linea: linea)
        cache[mes] = mapa
        return mapa
    }

    /// Los puntos de control: [n] puntos repartidos a lo largo del sendero, de la salida a la cumbre.
    static func puntos(_ n: Int, _ linea: [CGPoint]) -> [CGPoint] {
        guard linea.count > 1 else { return [] }
        let seg = (0..<(linea.count - 1)).map { hypot(linea[$0 + 1].x - linea[$0].x, linea[$0 + 1].y - linea[$0].y) }, total = seg.reduce(0, +)
        return (0..<n).map { i in
            var s = n == 1 ? total : CGFloat(i) / CGFloat(n - 1) * total, k = 0
            while k < seg.count - 1 && s > seg[k] { s -= seg[k]; k += 1 }
            let t = seg[k] > 0 ? min(1, s / seg[k]) : 0, a = linea[k], b = linea[k + 1], extremo = i == 0 || i == n - 1
            return CGPoint(x: (a.x + (b.x - a.x) * t).rounded(), y: (a.y + (b.y - a.y) * t + (extremo ? 0 : 10 * sin(CGFloat(i) * 1.7))).rounded())
        }
    }

    /// La escala y el desplazamiento que cubren [tam] con el mapa de 1200×800.
    static func ajuste(_ tam: CGSize) -> (CGFloat, CGPoint) {
        let e = max(tam.width / W, tam.height / H)
        return (e, CGPoint(x: (tam.width - W * e) / 2, y: (tam.height - H * e) / 2))
    }
    /// El fondo: papel, campo abierto, vegetación, mar, río, lagos, glaciares y curvas de nivel.
    static func dibujar(_ ctx: inout GraphicsContext, _ tam: CGSize, mapa: Mapa?, oscuro: Bool) {
        let (e, o) = ajuste(tam)
        ctx.translateBy(x: o.x, y: o.y); ctx.scaleBy(x: e, y: e)
        ctx.fill(Path(CGRect(x: 0, y: 0, width: W, height: H)), with: .color(oscuro ? Color(red: 0.08, green: 0.1, blue: 0.11) : Color(red: 0.984, green: 0.973, blue: 0.937)))
        guard let m = mapa else { return }
        let aguaC = oscuro ? Color(red: 0.09, green: 0.23, blue: 0.31) : Color(red: 0.66, green: 0.84, blue: 0.94)
        let aguaT = oscuro ? Color(red: 0.31, green: 0.62, blue: 0.8) : Color(red: 0.18, green: 0.5, blue: 0.72)
        for p in m.abierto { ctx.fill(p, with: .color(oscuro ? Color(red: 0.29, green: 0.25, blue: 0.13).opacity(0.5) : Color(red: 0.965, green: 0.87, blue: 0.61).opacity(0.75))) }
        for p in m.veg { ctx.fill(p, with: .color(oscuro ? Color(red: 0.14, green: 0.25, blue: 0.16).opacity(0.6) : Color(red: 0.79, green: 0.89, blue: 0.71).opacity(0.85))) }
        if let mar = m.mar { ctx.fill(mar, with: .color(aguaC)); ctx.stroke(mar, with: .color(aguaT), lineWidth: 3) }
        if let rio = m.rio { ctx.stroke(rio, with: .color(aguaT.opacity(0.8)), style: StrokeStyle(lineWidth: 6, lineCap: .round, lineJoin: .round)) }
        for p in m.agua { ctx.fill(p, with: .color(aguaC)); ctx.stroke(p, with: .color(aguaT), lineWidth: 2.4) }
        for p in m.glaciar {
            ctx.fill(p, with: .color(oscuro ? Color(red: 0.16, green: 0.2, blue: 0.23).opacity(0.9) : Color(red: 0.92, green: 0.96, blue: 0.98).opacity(0.95)))
            ctx.stroke(p, with: .color(oscuro ? Color(red: 0.43, green: 0.61, blue: 0.71) : Color(red: 0.44, green: 0.65, blue: 0.78)), style: StrokeStyle(lineWidth: 2, dash: [6, 5]))
        }
        let cafe = oscuro ? Color(red: 0.73, green: 0.47, blue: 0.25).opacity(0.5) : Color(red: 0.75, green: 0.45, blue: 0.18).opacity(0.75)
        ctx.stroke(m.curvas, with: .color(cafe), style: StrokeStyle(lineWidth: 1.3, lineCap: .round))
        ctx.stroke(m.indice, with: .color(cafe), style: StrokeStyle(lineWidth: 2.6, lineCap: .round))
    }
}
