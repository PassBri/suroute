import SwiftUI

/// Color e ícono de cada bolsillo ("fin#estilos": {"gas:hogar": {ic, co}}), igual que la web (Material Symbols) y Android:
/// los mismos nombres de Material, dibujados con su equivalente en SF Symbols.
@MainActor
enum EstiloBol {
    static let iconos: [(String, String)] = [("account_balance", "building.columns.fill"), ("bolt", "bolt.fill"), ("build", "wrench.and.screwdriver.fill"), ("celebration", "party.popper.fill"),
        ("child_care", "figure.and.child.holdinghands"), ("church", "sparkles"), ("coffee", "cup.and.saucer.fill"), ("credit_card", "creditcard.fill"), ("directions_bus", "bus.fill"),
        ("directions_car", "car.fill"), ("family_restroom", "figure.2.and.child.holdinghands"), ("favorite", "heart.fill"), ("fitness_center", "dumbbell.fill"), ("flight", "airplane"),
        ("home", "house.fill"), ("local_gas_station", "fuelpump.fill"), ("medical_services", "cross.case.fill"), ("more_horiz", "ellipsis"), ("payments", "banknote.fill"), ("pets", "pawprint.fill"),
        ("phone_iphone", "iphone"), ("receipt_long", "doc.text.fill"), ("restaurant", "fork.knife"), ("savings", "dollarsign.circle.fill"), ("school", "graduationcap.fill"),
        ("shopping_bag", "bag.fill"), ("shopping_cart", "cart.fill"), ("sports_esports", "gamecontroller.fill"), ("store", "storefront.fill"), ("subscriptions", "play.rectangle.fill"),
        ("trending_up", "chart.line.uptrend.xyaxis"), ("volunteer_activism", "hands.sparkles.fill"), ("water_drop", "drop.fill"), ("wifi", "wifi"), ("work", "briefcase.fill")]
    static let colores: [UInt32] = [0x6B2A1A, 0xA0522D, 0x86683A, 0x6B7A2F, 0x4C7A5A, 0x2F6B4A, 0x2F5D7C, 0x3E5868, 0x6A4A7E, 0x9C4A6B]
    static let base: [String: String] = ["ing:trabajo": "work", "ing:negocio": "store", "ing:ventas": "payments", "ing:honorarios": "receipt_long", "ing:pasivo": "trending_up", "ing:extra": "celebration",
        "gas:hogar": "home", "gas:alimentacion": "shopping_cart", "gas:transporte": "directions_car", "gas:salud": "medical_services", "gas:educacion": "school", "gas:familia": "family_restroom",
        "gas:deudas": "credit_card", "gas:diversion": "celebration", "gas:compras": "shopping_bag", "gas:suscripciones": "subscriptions", "gas:hormiga": "coffee",
        "aho:emergencia": "savings", "aho:reserva": "receipt_long", "aho:meta": "flight", "aho:retiro": "account_balance", "inv:educacion": "school", "inv:negocio": "store",
        "inv:herramientas": "build", "inv:fondos": "trending_up", "inv:inmuebles": "home", "gen:familia": "family_restroom", "gen:persona": "volunteer_activism", "gen:causa": "favorite",
        "gen:fe": "church", "gen:comunidad": "volunteer_activism"]
    static let colorTipo: [String: UInt32] = ["ing": 0x2F6B4A, "gas": 0x6B2A1A, "aho": 0x2F5D7C, "inv": 0x6A4A7E, "gen": 0xA0522D]
    static func hex(_ v: UInt32) -> String { String(format: "#%06X", v) }
    static func todos() -> [String: [String: String]] { Fin.shared.json("fin#estilos", [String: [String: String]].self) ?? [:] }
    static func de(_ t: TipoMov, _ c: String) -> (ic: String, co: UInt32) {
        let e = todos()["\(t.rawValue):\(c)"] ?? [:]
        let ic = e["ic"].flatMap { n in iconos.contains { $0.0 == n } ? n : nil } ?? base["\(t.rawValue):\(c)"] ?? "more_horiz"
        let co = e["co"].flatMap { h in colores.first { hex($0) == h.uppercased() } } ?? colorTipo[t.rawValue] ?? 0x5A666B
        return (ic, co)
    }
    static func simbolo(_ ic: String) -> String { iconos.first { $0.0 == ic }?.1 ?? "ellipsis" }
    static func poner(_ k: String, ic: String? = nil, co: UInt32? = nil) {
        var x = todos(), e = x[k] ?? [:]
        if let ic { e["ic"] = ic }; if let co { e["co"] = hex(co) }
        x[k] = e; Fin.shared.guardarJSON("fin#estilos", x)
    }
    static func quitar(_ k: String) { var x = todos(); x.removeValue(forKey: k); Fin.shared.guardarJSON("fin#estilos", x.isEmpty ? nil : x) }
}

/// El ícono del bolsillo en su cuadrito de color.
struct ChipBolsillo: View {
    let t: TipoMov, c: String
    var tam: CGFloat = 32
    var body: some View {
        let e = EstiloBol.de(t, c), color = Color(rgb: e.co)
        Image(systemName: EstiloBol.simbolo(e.ic)).font(.system(size: tam * 0.48, weight: .semibold)).foregroundStyle(color)
            .frame(width: tam, height: tam).background(color.opacity(0.16), in: RoundedRectangle(cornerRadius: tam / 3)).accessibilityHidden(true)
    }
}

/// La hoja para elegir el color y el ícono de un bolsillo.
struct EstiloBolsilloHoja: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let t: TipoMov, c: String
    var body: some View {
        let _ = a.version
        let e = EstiloBol.de(t, c), k = "\(t.rawValue):\(c)"
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 12) { ChipBolsillo(t: t, c: c, tam: 48); Text(t.nombreCat(c)).font(Tema.serif(.title3, .semibold)) }
                    Text(L("es_color")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 10) {
                        ForEach(EstiloBol.colores, id: \.self) { co in
                            Button { EstiloBol.poner(k, co: co) } label: { Circle().fill(Color(rgb: co)).frame(width: 40, height: 40).overlay(Circle().stroke(Tema.tinta, lineWidth: co == e.co ? 3 : 0)) }
                                .accessibilityAddTraits(co == e.co ? .isSelected : [])
                        }
                    }
                    Text(L("es_icono")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 6), spacing: 8) {
                        ForEach(EstiloBol.iconos, id: \.0) { nombre, sf in
                            let sel = nombre == e.ic, color = Color(rgb: e.co)
                            Button { EstiloBol.poner(k, ic: nombre) } label: {
                                Image(systemName: sf).font(.title3).foregroundStyle(sel ? color : Tema.tintaSuave).frame(width: 46, height: 46)
                                    .background(sel ? color.opacity(0.16) : Tema.hoja2, in: RoundedRectangle(cornerRadius: 12))
                                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(sel ? color : Tema.linea))
                            }
                            .accessibilityLabel(nombre.replacingOccurrences(of: "_", with: " ")).accessibilityAddTraits(sel ? .isSelected : [])
                        }
                    }
                }
                .padding(16)
            }
            .fondoPapel()
            .navigationTitle(L("es_titulo")).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("es_base")) { EstiloBol.quitar(k) } }
                ToolbarItem(placement: .confirmationAction) { Button(L("listo")) { cerrar() } }
            }
        }
    }
}

extension Color {
    /// Un color de la paleta de bolsillos; en oscuro se aclara para que se lea sobre el papel oscuro.
    init(rgb v: UInt32) {
        let r = (v >> 16) & 255, g = (v >> 8) & 255, b = v & 255
        func claro(_ x: UInt32) -> UInt32 { x + (255 - x) * 55 / 100 }
        self = Color.dinamico(v, (claro(r) << 16) | (claro(g) << 8) | claro(b))
    }
}
