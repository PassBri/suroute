import SwiftUI
import UIKit

/// Momentos de la ruta (igual que 86-momentos.js en la web y Momentos.kt en Android): la bandera que se planta en la cumbre
/// al cumplir una meta, la moneda dorada que cae al bolsillo al apartar en «Págate primero» y el sello de lacre al completar
/// el día. Duran menos de dos segundos, no se pueden tocar y con «Reducir movimiento» solo aparecen y se van.
@MainActor @Observable
final class Momentos {
    static let shared = Momentos()
    enum Tipo: Equatable { case bandera(String), moneda(String), sello }
    struct Momento: Identifiable, Equatable { let id = UUID(); let tipo: Tipo }
    var actual: Momento?
    func bandera(_ titulo: String) { mostrar(.bandera(titulo)) }
    func moneda(_ monto: String) { mostrar(.moneda(monto)) }
    func sello() { mostrar(.sello) }
    private func mostrar(_ t: Tipo) { actual = Momento(tipo: t) }
    /// Una meta del año o del mes cumplida (por estado o al llegar al 100 %).
    nonisolated static func cumplida(_ d: Doc) -> Bool { d.t("estado") == "CUMPLIDA" || (d["avance"]?.numero ?? 0) >= 100 }
}

struct CapaMomentos: View {
    @State private var m = Momentos.shared
    var body: some View {
        ZStack {
            if let x = m.actual {
                Group {
                    switch x.tipo {
                    case .bandera(let t): BanderaMomento(titulo: t)
                    case .moneda(let v): MonedaMomento(monto: v)
                    case .sello: SelloMomento()
                    }
                }
                .id(x.id)
                .transition(.opacity)
                .task(id: x.id) {
                    try? await Task.sleep(nanoseconds: 2_100_000_000)
                    if m.actual?.id == x.id { withAnimation(.easeOut(duration: 0.35)) { m.actual = nil } }
                }
            }
        }
        .allowsHitTesting(false)
        .animation(.easeOut(duration: 0.25), value: m.actual?.id)
    }
}

/// El fondo: papel casi opaco al centro que se desvanece hacia los bordes.
private struct FondoMomento<C: View>: View {
    @ViewBuilder let contenido: C
    var body: some View {
        ZStack {
            RadialGradient(stops: [.init(color: Tema.hoja.opacity(0.97), location: 0), .init(color: Tema.hoja.opacity(0.8), location: 0.45), .init(color: Tema.hoja.opacity(0), location: 1)],
                           center: .center, startRadius: 0, endRadius: 380).ignoresSafeArea()
            contenido
        }
    }
}

private struct TextoMomento: View {
    let titulo: String; let sub: String
    var body: some View {
        VStack(spacing: 2) {
            Text(titulo).font(Tema.serif(.title2, .bold)).foregroundStyle(Tema.burdeos)
            if !sub.isEmpty { Text(sub).font(.subheadline).foregroundStyle(Tema.tintaSuave).multilineTextAlignment(.center) }
        }
        .accessibilityElement(children: .combine)
    }
}

// MARK: Bandera en la cumbre

private struct BanderaMomento: View {
    let titulo: String
    @Environment(\.accessibilityReduceMotion) private var quieto
    @State private var monte = false
    @State private var senda: CGFloat = 0
    @State private var asta = false
    @State private var tela = false
    @State private var texto = false
    var body: some View {
        FondoMomento {
            VStack(spacing: 14) {
                ZStack(alignment: .top) {
                    Canvas { c, s in
                        let w = s.width, h = s.height
                        var lejos = Path(); lejos.move(to: .init(x: 0, y: h)); lejos.addLines([.init(x: w * 0.23, y: h * 0.58), .init(x: w * 0.37, y: h * 0.74), .init(x: w * 0.52, y: h * 0.5),
                            .init(x: w * 0.7, y: h * 0.8), .init(x: w * 0.85, y: h * 0.64), .init(x: w, y: h * 0.86), .init(x: w, y: h)])
                        c.fill(lejos, with: .color(Tema.tinta.opacity(0.14)))
                        var cerro = Path(); cerro.move(to: .init(x: w * 0.09, y: h)); cerro.addLine(to: .init(x: w * 0.5, y: h * 0.21)); cerro.addLine(to: .init(x: w * 0.91, y: h)); cerro.closeSubpath()
                        c.fill(cerro, with: .color(Tema.tinta.opacity(0.7)))
                        var nieve = Path(); nieve.move(to: .init(x: w * 0.5, y: h * 0.21)); nieve.addLines([.init(x: w * 0.43, y: h * 0.35), .init(x: w * 0.47, y: h * 0.34), .init(x: w * 0.5, y: h * 0.39), .init(x: w * 0.53, y: h * 0.33), .init(x: w * 0.57, y: h * 0.35)]); nieve.closeSubpath()
                        c.fill(nieve, with: .color(Tema.hoja))
                    }
                    .frame(width: 220, height: 154).offset(y: 16)
                    .opacity(monte ? 1 : 0).offset(y: monte ? 0 : 22)
                    Senda().trim(from: 0, to: senda).stroke(Tema.oro, style: StrokeStyle(lineWidth: 2.4, lineCap: .round, dash: [5, 4]))
                        .frame(width: 220, height: 154).offset(y: 16)
                    // La bandera baja y se clava en la cumbre
                    ZStack(alignment: .topLeading) {
                        Rectangle().fill(Tema.tinta).frame(width: 2.6, height: 54).offset(x: 5, y: 4)
                        BanderaTela().fill(Tema.burdeos).frame(width: 27, height: 17).offset(x: 7, y: 5)
                            .scaleEffect(x: tela ? 1 : 0.05, anchor: .leading)
                    }
                    .frame(width: 40, height: 60).offset(x: 14, y: asta ? -8 : -78).opacity(asta ? 1 : 0)
                }
                .frame(width: 220, height: 170)
                TextoMomento(titulo: L("mo_cumbre_t"), sub: titulo).opacity(texto ? 1 : 0).offset(y: texto ? 0 : 8)
            }
        }
        .task {
            UINotificationFeedbackGenerator().notificationOccurred(.success)
            if quieto { monte = true; senda = 1; asta = true; tela = true; texto = true; return }
            withAnimation(.easeOut(duration: 0.6)) { monte = true }
            try? await Task.sleep(nanoseconds: 350_000_000)
            withAnimation(.easeOut(duration: 0.7)) { senda = 1 }
            try? await Task.sleep(nanoseconds: 650_000_000)
            withAnimation(.timingCurve(0.3, 0, 0.1, 1, duration: 0.42)) { asta = true }
            try? await Task.sleep(nanoseconds: 380_000_000)
            UIImpactFeedbackGenerator(style: .rigid).impactOccurred()
            withAnimation(.easeOut(duration: 0.5)) { tela = true; texto = true }
        }
    }
}

private struct Senda: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path(); let w = r.width, h = r.height
        p.move(to: .init(x: w * 0.31, y: h)); p.addLines([.init(x: w * 0.42, y: h * 0.84), .init(x: w * 0.36, y: h * 0.71), .init(x: w * 0.48, y: h * 0.59), .init(x: w * 0.44, y: h * 0.44), .init(x: w * 0.5, y: h * 0.24)])
        return p
    }
}
private struct BanderaTela: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path(); p.move(to: .zero); p.addLine(to: .init(x: r.width, y: 0)); p.addLine(to: .init(x: r.width * 0.74, y: r.height / 2))
        p.addLine(to: .init(x: r.width, y: r.height)); p.addLine(to: .init(x: 0, y: r.height)); p.closeSubpath(); return p
    }
}

// MARK: Moneda al bolsillo

private struct MonedaMomento: View {
    let monto: String
    @Environment(\.accessibilityReduceMotion) private var quieto
    @State private var vuelo: CGFloat = 0
    @State private var bolsillo = false
    @State private var texto = false
    var body: some View {
        FondoMomento {
            VStack(spacing: 14) {
                TimelineView(.animation(paused: true)) { _ in   // el bolsillo es fijo: un solo dibujo
                    Canvas { c, s in
                        let w = s.width, h = s.height, oro = Color(red: 0.79, green: 0.59, blue: 0.23)
                        let bw = w * 0.5, bx = (w - bw) / 2, by = h * 0.5, bh = h * 0.48
                        var b = Path(); b.move(to: .init(x: bx, y: by)); b.addLine(to: .init(x: bx + bw, y: by)); b.addLine(to: .init(x: bx + bw, y: by + bh * 0.45))
                        b.addQuadCurve(to: .init(x: bx + bw / 2, y: by + bh), control: .init(x: bx + bw, y: by + bh)); b.addQuadCurve(to: .init(x: bx, y: by + bh * 0.45), control: .init(x: bx, y: by + bh)); b.closeSubpath()
                        c.fill(b, with: .color(oro.opacity(0.22))); c.stroke(b, with: .color(oro), lineWidth: 2.5)
                        var boca = Path(); boca.move(to: .init(x: bx, y: by)); boca.addLine(to: .init(x: bx + bw, y: by))
                        c.stroke(boca, with: .color(Color(red: 0.55, green: 0.42, blue: 0.2)), style: StrokeStyle(lineWidth: 5, lineCap: .round))
                    }
                }
                .frame(width: 220, height: 200)
                .opacity(bolsillo ? 1 : 0)
                .overlay {
                    // La moneda: sube desde abajo, pasa por encima y cae en la boca del bolsillo
                    GeometryReader { g in
                        Text("$").font(Tema.serif(.title3, .bold)).foregroundStyle(Color(red: 0.23, green: 0.16, blue: 0.03))
                            .frame(width: 38, height: 38)
                            .background(RadialGradient(colors: [Color(red: 0.97, green: 0.89, blue: 0.63), Color(red: 0.79, green: 0.59, blue: 0.23)], center: .init(x: 0.35, y: 0.3), startRadius: 1, endRadius: 26), in: Circle())
                            .overlay(Circle().stroke(.white.opacity(0.4), lineWidth: 2).padding(3))
                            .modifier(Vuelo(p: vuelo, tam: g.size))
                            .opacity(quieto ? 0 : 1)
                    }
                }
                TextoMomento(titulo: L("mo_moneda_t"), sub: monto.isEmpty ? "" : L("mo_moneda_s", monto)).opacity(texto ? 1 : 0).offset(y: texto ? 0 : 8)
            }
        }
        .task {
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
            withAnimation(.easeOut(duration: 0.4)) { bolsillo = true }
            if quieto { vuelo = 1; texto = true; return }
            withAnimation(.timingCurve(0.45, 0, 0.55, 1, duration: 1.05)) { vuelo = 1 }
            try? await Task.sleep(nanoseconds: 1_050_000_000)
            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
            withAnimation(.easeOut(duration: 0.4)) { texto = true }
        }
    }
}

/// El vuelo de la moneda, fotograma a fotograma: sube desde abajo, pasa por encima del bolsillo y cae en su boca.
private struct Vuelo: ViewModifier, Animatable {
    var p: CGFloat
    let tam: CGSize
    var animatableData: CGFloat { get { p } set { p = newValue } }
    func body(content: Content) -> some View {
        let u = 1 - p, w = tam.width, h = tam.height
        let a = CGPoint(x: w * 0.85, y: h * 0.95), t = CGPoint(x: w * 0.5, y: -h * 0.25), e = CGPoint(x: w * 0.5, y: h * 0.5 + 14)
        let x = u * u * a.x + 2 * u * p * t.x + p * p * e.x, y = u * u * a.y + 2 * u * p * t.y + p * p * e.y
        return content.rotationEffect(.degrees(360 * p)).scaleEffect(p > 0.85 ? max(0.01, 1 - (p - 0.85) * 3) : 1)
            .position(x: x, y: y).opacity(p >= 0.99 ? 0 : 1)
    }
}

// MARK: Sello de lacre

private struct SelloMomento: View {
    @Environment(\.accessibilityReduceMotion) private var quieto
    @State private var golpe = false
    @State private var asentado = false
    @State private var mancha = false
    @State private var texto = false
    var body: some View {
        FondoMomento {
            VStack(spacing: 14) {
                ZStack {
                    Circle().fill(RadialGradient(colors: [Color(red: 0.48, green: 0.16, blue: 0.11).opacity(0.28), .clear], center: .center, startRadius: 0, endRadius: 60))
                        .frame(width: 110, height: 110).scaleEffect(mancha ? 1.5 : 0).opacity(mancha ? 0 : 1)
                    Image("Sello").resizable().scaledToFit().frame(width: 140, height: 140)
                        .shadow(color: Color(red: 0.24, green: 0.04, blue: 0).opacity(0.3), radius: 8, y: 6)
                        .scaleEffect(golpe ? (asentado ? 1 : 0.96) : 1.9).rotationEffect(.degrees(golpe ? 0 : -14)).opacity(golpe ? 1 : 0)
                        .accessibilityHidden(true)
                }
                .frame(width: 170, height: 170)
                TextoMomento(titulo: L("mo_sello_t"), sub: L("mo_sello_s")).opacity(texto ? 1 : 0).offset(y: texto ? 0 : 8)
            }
        }
        .task {
            if quieto { golpe = true; asentado = true; texto = true; UINotificationFeedbackGenerator().notificationOccurred(.success); return }
            withAnimation(.timingCurve(0.5, 0, 0.2, 1, duration: 0.38)) { golpe = true }
            try? await Task.sleep(nanoseconds: 380_000_000)
            UIImpactFeedbackGenerator(style: .heavy).impactOccurred()
            withAnimation(.easeOut(duration: 0.14)) { asentado = true }
            withAnimation(.easeOut(duration: 0.5)) { mancha = true }
            try? await Task.sleep(nanoseconds: 150_000_000)
            withAnimation(.easeOut(duration: 0.4)) { texto = true }
        }
    }
}
