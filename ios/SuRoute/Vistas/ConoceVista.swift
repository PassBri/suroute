import SwiftUI

/// «¿Primera vez en SuRoute?»: una senda que se traza hasta la cumbre (el símbolo) y lleva a «Conoce SuRoute»
/// en la web. Igual que la tarjeta del acceso de SuRoute Web y la de Android.
struct ConoceSuRouteTarjeta: View {
    @Environment(\.accessibilityReduceMotion) private var sinMovimiento
    @State private var trazo: CGFloat = 0
    private let url = Config.sitio.appendingPathComponent("conoce.html")
    var body: some View {
        VStack(spacing: 12) {
            HStack(spacing: 14) {
                Senda(trazo: trazo)
                    .frame(width: 84, height: 52)
                    .background(Tema.oro.opacity(0.12), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(L("conoce_primera")).font(Tema.serif(.headline)).foregroundStyle(Tema.tinta)
                    Text(L("marca_frase") + " " + L("conoce_txt")).font(.subheadline).foregroundStyle(Tema.tintaSuave)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            Link(destination: url) {
                Label(L("conoce_boton"), systemImage: "arrow.right").labelStyle(TituloYIconoDerecha())
                    .font(.subheadline.weight(.semibold)).frame(maxWidth: .infinity, minHeight: 44)
            }
            .buttonStyle(.bordered).tint(Tema.burdeos)
        }
        .onAppear {
            if sinMovimiento { trazo = 1 } else { withAnimation(.timingCurve(0.2, 0, 0, 1, duration: 1.6).delay(0.4)) { trazo = 1 } }
        }
    }
}

/// El texto y, a su derecha, el ícono (la flecha va después de «Conoce SuRoute»).
private struct TituloYIconoDerecha: LabelStyle {
    func makeBody(configuration: Configuration) -> some View { HStack(spacing: 6) { configuration.title; configuration.icon } }
}

/// La misma senda de la web, en un lienzo de 132×80: la cresta, el tramo recorrido y el símbolo en la cumbre.
private struct Senda: View, Animatable {
    var trazo: CGFloat
    var animatableData: CGFloat { get { trazo } set { trazo = newValue } }
    var body: some View {
        Canvas { ctx, s in
            let sx = (s.width - 12) / 132, sy = (s.height - 8) / 80
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: 6 + x * sx, y: 4 + (y + 8) * sy) }
            let pts = [p(4, 66), p(26, 50), p(40, 57), p(64, 30), p(78, 41), p(104, 18)]
            var cresta = Path(); cresta.addLines(pts + [p(128, 66)])
            ctx.stroke(cresta, with: .color(Tema.tinta.opacity(0.18)), style: StrokeStyle(lineWidth: 2, lineCap: .round, lineJoin: .round))
            var senda = Path(); senda.addLines(pts)
            ctx.stroke(senda.trimmedPath(from: 0, to: trazo), with: .color(Tema.burdeos), style: StrokeStyle(lineWidth: 2.6, lineCap: .round, lineJoin: .round))
            if trazo > 0.98 {
                let c = p(104, 4.6), r = 7.4 * sx
                var aro = Path()
                aro.addArc(center: c, radius: r, startAngle: .degrees(117), endAngle: .degrees(117 + 306), clockwise: false)
                ctx.stroke(aro, with: .color(Tema.burdeos), style: StrokeStyle(lineWidth: 1.6, lineCap: .round))
                let d = p(104, 11.6), rd = 1.6 * sx
                ctx.fill(Path(ellipseIn: CGRect(x: d.x - rd, y: d.y - rd, width: 2 * rd, height: 2 * rd)), with: .color(Tema.burdeos))
            }
        }
    }
}
