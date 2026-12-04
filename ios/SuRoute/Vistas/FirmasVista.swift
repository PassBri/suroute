import SwiftUI
import PhotosUI

/// «Firmas y nombre» de los informes (igual que la web y Android): el nombre completo que va en las portadas y en el
/// Control de firmas (uno para todos los informes), quién revisa y acompaña en la sección, y las dos firmas.
/// Respuestas del cuaderno «informe»: informe#nombre, informe#reviso#<sec>, informe#firma#<sec>#<rol>.
/// sec: ruta (Mi ruta), brujula (Brújula 1·9·81) o fin (Ascenso financiero).
struct FirmasVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let sec: String
    @State private var nombre = ""
    @State private var reviso = ""
    @State private var foto: PhotosPickerItem?
    @State private var rol = "elaboro"
    @State private var aviso: String?

    private func f(_ k: String, _ v: [String: Any] = [:]) -> String { TapasInforme.grupo("fir", k, v) }
    private var nomSec: String { f(sec == "brujula" ? "secBru" : sec == "fin" ? "secFin" : "secRuta") }

    var body: some View {
        let _ = a.version
        NavigationStack {
            Form {
                Section { Text(f("ayuda", ["s": nomSec])).font(.footnote).foregroundStyle(Tema.tintaSuave) }
                Section(f("nombre")) {
                    TextField(f("nombrePh"), text: $nombre).textContentType(.name).autocorrectionDisabled()
                }
                Section {
                    ranura("elaboro")
                } header: { Text(TapasInforme.grupo("bru", "elaboro")) } footer: { Text(f(sec == "brujula" ? "elaboroBru" : sec == "fin" ? "elaboroFin" : "elaboroRuta")) }
                Section(f("reviso")) {
                    TextField(f("revisoPh"), text: $reviso)
                }
                Section(f("firmaReviso")) { ranura("reviso") }
            }
            .scrollContentBackground(.hidden)
            .fondoPapel()
            .navigationTitle(f("boton"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(f("listo")) { guardar(); cerrar() } } }
            .onAppear {
                nombre = a.respuesta("informe#nombre").isEmpty ? Perfil(a).nombre : a.respuesta("informe#nombre")
                reviso = a.respuesta("informe#reviso#\(sec)")
            }
            .onDisappear { guardar() }
            .onChange(of: foto) { _, item in
                guard let item else { return }
                Task {
                    if let d = try? await item.loadTransferable(type: Data.self), let v = FirmasVista.preparar(d) {
                        a.responder("informe", "informe#firma#\(sec)#\(rol)", v); aviso = f("guardada")
                    } else { aviso = f("error") }
                    foto = nil
                }
            }
            .overlay(alignment: .bottom) {
                if let aviso { Text(aviso).font(.footnote).padding(.horizontal, 14).padding(.vertical, 8).background(.thinMaterial, in: Capsule()).padding(.bottom, 20)
                    .task { try? await Task.sleep(nanoseconds: 1_800_000_000); self.aviso = nil } }
            }
        }
    }

    private func guardar() {
        a.responder("informe", "informe#nombre", nombre.trimmingCharacters(in: .whitespacesAndNewlines))
        a.responder("informe", "informe#reviso#\(sec)", reviso.trimmingCharacters(in: .whitespacesAndNewlines))
    }

    @ViewBuilder private func ranura(_ r: String) -> some View {
        let v = a.respuesta("informe#firma#\(sec)#\(r)")
        HStack(spacing: 10) {
            if let img = FirmasVista.imagen(v) { Image(uiImage: img).resizable().scaledToFit().frame(maxHeight: 54).frame(maxWidth: .infinity, alignment: .leading) }
            else { Text(f("sinFirma")).font(.footnote).foregroundStyle(Tema.tintaSuave).frame(maxWidth: .infinity, alignment: .leading) }
            PhotosPicker(selection: Binding(get: { foto }, set: { rol = r; foto = $0 }), matching: .images) {
                Label(f(v.isEmpty ? "subir" : "cambiar"), systemImage: "signature").font(.subheadline)
            }
            if !v.isEmpty { Button(f("quitar"), role: .destructive) { a.responder("informe", "informe#firma#\(sec)#\(r)", "") }.font(.subheadline) }
        }
        .frame(minHeight: 56)
        .buttonStyle(.borderless)
    }

    /// Una foto de la firma: se reduce, el papel blanco se vuelve transparente y queda como PNG en una data URL.
    static func preparar(_ datos: Data) -> String? {
        guard let im = UIImage(data: datos), let cg = im.cgImage else { return nil }
        let k = min(1, 600 / CGFloat(cg.width), 220 / CGFloat(cg.height))
        let w = max(1, Int(CGFloat(cg.width) * k)), h = max(1, Int(CGFloat(cg.height) * k))
        guard let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4, space: CGColorSpaceCreateDeviceRGB(),
                                  bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return nil }
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
        guard let p = ctx.data?.bindMemory(to: UInt8.self, capacity: w * h * 4) else { return nil }
        for i in stride(from: 0, to: w * h * 4, by: 4) {
            let l = (Int(p[i]) * 299 + Int(p[i + 1]) * 587 + Int(p[i + 2]) * 114) / 1000
            if l > 200 { p[i] = 0; p[i + 1] = 0; p[i + 2] = 0; p[i + 3] = 0 }
            else if l > 150 { let f = Double(200 - l) / 50; p[i] = UInt8(Double(p[i]) * f); p[i + 1] = UInt8(Double(p[i + 1]) * f); p[i + 2] = UInt8(Double(p[i + 2]) * f); p[i + 3] = UInt8(Double(p[i + 3]) * f) }
        }
        guard let salida = ctx.makeImage(), let png = UIImage(cgImage: salida).pngData() else { return nil }
        return "data:image/png;base64," + png.base64EncodedString()
    }
    static func imagen(_ v: String) -> UIImage? {
        guard v.hasPrefix("data:image/"), let i = v.range(of: "base64,") else { return nil }
        return Data(base64Encoded: String(v[i.upperBound...])).flatMap(UIImage.init(data:))
    }
}
