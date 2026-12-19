import SwiftUI

/// La montaña financiera (igual que la web, 63-bolsos.js, y Android, MontanaFinanciera.kt):
/// cinco bolsos de la base a la cumbre (Ingresos, Gastos, Ahorro, Inversión y Dar), cada uno con sus bolsillos.
/// Los de gastos llevan tope y los demás meta ("fin#topes": {"gas:hogar": 1500000}); se pueden agregar,
/// duplicar, eliminar y recuperar ("fin#quitados": {gas: ["suscripciones"]}).
@MainActor
enum Bolsos {
    static func topes() -> [String: Double] { Fin.shared.json("fin#topes", [String: Double].self) ?? [:] }
    /// Bolsillos de gasto «fijo cada mes» (fin#fijosbol); sin elegir, las deudas. En el plan del informe no se recortan.
    static func fijos() -> [String] { Fin.shared.json("fin#fijosbol", [String].self) ?? ["gas:deudas"] }
    /// Varios topes de gasto de una vez («Ajustar mis gastos»): bolsillo → tope del mes.
    static func ponerTopes(_ nuevos: [String: Double]) {
        var x = topes(); for (c, v) in nuevos where v > 0 { x["gas:\(c)"] = v.rounded() }
        Fin.shared.guardarJSON("fin#topes", x.isEmpty ? nil : x)
    }
    static func ponerTope(_ k: String, _ v: Double) {
        var x = topes(); if v > 0 { x[k] = (v * 100).rounded() / 100 } else { x.removeValue(forKey: k) }
        Fin.shared.guardarJSON("fin#topes", x.isEmpty ? nil : x)
    }
    static func todosQuitados() -> [String: [String]] { Fin.shared.json("fin#quitados", [String: [String]].self) ?? [:] }
    static func quitados(_ t: TipoMov) -> [String] { todosQuitados()[t.rawValue] ?? [] }
    static func guardarQuitados(_ t: TipoMov, _ l: [String]) {
        var x = todosQuitados(); if l.isEmpty { x.removeValue(forKey: t.rawValue) } else { x[t.rawValue] = l }
        Fin.shared.guardarJSON("fin#quitados", x.isEmpty ? nil : x)
    }
    static func eliminar(_ t: TipoMov, _ c: String) { guard c != "otro" else { return }; guardarQuitados(t, Array(Set(quitados(t) + [c])).sorted()) }
    static func recuperar(_ t: TipoMov, _ c: String? = nil) { guardarQuitados(t, c.map { x in quitados(t).filter { $0 != x } } ?? []) }
    /// Una copia del bolsillo con su misma mochila y su mismo tope; devuelve su nombre.
    @discardableResult static func duplicar(_ t: TipoMov, _ c: String) -> String {
        let base = t.nombreCat(c), nombres = Set(t.conQuitadas.map { t.nombreCat($0) })
        var n = "\(base) \(L("bo_copia"))", i = 2
        while nombres.contains(n) { n = "\(base) \(L("bo_copia_n", i))"; i += 1 }
        let nuevo = Propias.crear(t, nombre: n, esencial: t == .gas && Mochilas.de(c) == "verde")
        if let tope = topes()["\(t.rawValue):\(c)"] { ponerTope("\(t.rawValue):\(nuevo)", tope) }
        return n
    }
    /// Reserva del año ("fin#anuales", igual que la web y Android): qué es, cuánto cuesta cada vez, el mes de un pago, la categoría,
    /// cada cuántos meses se paga (12, 6, 3, 1; 0 = sin fecha), lo apartado, el aporte fijo, el último pago y lo apartado este mes.
    struct Anual: Codable, Hashable, Identifiable {
        var id: String; var n: String; var m: Double; var mes: Int
        var ca: String? = nil; var cada: Int? = nil; var ah: Double? = nil; var ap: Double? = nil; var pg: String? = nil; var mm: String? = nil; var mv: Double? = nil
        var cadaM: Int { [12, 6, 3, 1, 0].contains(cada ?? 12) ? (cada ?? 12) : 12 }
        var apartado: Double { max(0, ah ?? 0) }
    }
    static func anuales() -> [Anual] {
        (Fin.shared.json("fin#anuales", [Anual].self) ?? []).filter { !$0.n.isEmpty && $0.m > 0 }.map { x in
            var y = x; y.mes = min(12, max(1, x.mes)); y.cada = x.cadaM
            if !Reserva.cats.contains(where: { $0.k == x.ca }) { y.ca = Reserva.catPorNombre(x.n) }
            return y
        }
    }
    static func guardarAnuales(_ l: [Anual]) {
        Fin.shared.guardarJSON("fin#anuales", l.isEmpty ? nil : l.map { x in
            var y = x; if (y.ah ?? 0) <= 0 { y.ah = nil }; if (y.ap ?? 0) <= 0 { y.ap = nil }; if y.pg?.isEmpty == true { y.pg = nil }
            if (y.mv ?? 0) <= 0 || y.mm?.isEmpty != false { y.mm = nil; y.mv = nil }; return y })
    }
    static var cuotaReserva: Double { Reserva.cuota(anuales()) }
    /// El tope o la meta de un bolsillo: el que puso la persona o, en la Reserva del año, la cuota de los gastos del año.
    static func topeDe(_ t: TipoMov, _ c: String) -> Double { topes()["\(t.rawValue):\(c)"] ?? (t == .aho && c == "reserva" ? cuotaReserva : 0) }
    /// «Págate primero»: el porcentaje de lo que entra que va primero a ahorro e inversión ("fin#pagate"; 10 si no se eligió).
    static var pctPagate: Int { let v = Int(Almacen.shared.respuesta("fin#pagate")) ?? 0; return (1...50).contains(v) ? v : 10 }
    static func ponerPagate(_ p: Int) { Fin.shared.guardar("fin#pagate", String(p)) }
    static func alternarFijo(_ k: String) { let l = fijos(); Fin.shared.guardarJSON("fin#fijosbol", l.contains(k) ? l.filter { $0 != k } : l + [k]) }
    /// Los conceptos que ya se usaron en un bolsillo (los más repetidos primero), para sugerirlos al anotar.
    static func conceptos(_ t: TipoMov, _ c: String) -> [String] {
        var cuenta: [String: Int] = [:]
        for f in Movs.dias("").suffix(400) { for x in Movs.guardados(f) where x.t == t.rawValue && x.c == c { let n = x.n.trimmingCharacters(in: .whitespaces); if !n.isEmpty { cuenta[n, default: 0] += 1 } } }
        return cuenta.sorted { $0.value > $1.value }.prefix(8).map(\.key)
    }
    /// El número sin símbolo, con los separadores del idioma (para editar el tope).
    static func numero(_ v: Double) -> String { v.formatted(.number.precision(.fractionLength(0...2))) }
    /// Lo que suma un bolsillo en un periodo ("2026-11").
    static func suma(_ prefijo: String, _ t: TipoMov, _ c: String) -> Double {
        Movs.dias(prefijo).reduce(0) { a, f in a + Movs.del(f).filter { $0.t == t.rawValue && $0.c == c }.reduce(0) { $0 + $1.m } }
    }
    /// «¿Me alcanza?»: el aviso después de anotar un gasto en un bolsillo con tope (nil si no tiene tope).
    static func meAlcanza(_ ym: String, _ c: String) -> String? {
        guard let tope = topes()["gas:\(c)"] else { return nil }
        let n = TipoMov.gas.nombreCat(c), queda = tope - suma(ym, .gas, c)
        if queda < 0 { return L("bo_alc_pasado", n, Plata.texto(-queda)) }
        if queda <= tope * 0.2 { return L("bo_alc_ojo", n, Plata.texto(queda), Plata.texto(tope)) }
        return L("bo_alc_ok", n, Plata.texto(queda), Plata.texto(tope))
    }
}

/// La hoja del mes: la montaña con sus cinco bolsos, de la cumbre a la base.
struct MontanaFinancieraHoja: View {
    @Environment(Almacen.self) private var a
    let ym: String
    /// En el año: los topes y metas del mes por los meses que van, sin editar (se cambian en cada mes).
    var meses = 1
    var anual = false
    @State private var abierto: TipoMov? = .gas
    @State private var info = false
    private let orden: [TipoMov] = [.gen, .inv, .aho, .gas, .ing]
    var body: some View {
        let _ = a.version
        Hoja {
            HStack {
                Text(L("bo_titulo")).font(.headline)
                Spacer()
                Button { withAnimation { info.toggle() } } label: { Label(L("bo_porque"), systemImage: "questionmark.circle").font(.caption.weight(.semibold)) }
            }
            Text(L(anual ? "bo_intro_anio" : "bo_intro", meses)).font(.footnote).foregroundStyle(Tema.tintaSuave)
            if info {
                VStack(alignment: .leading, spacing: 6) {
                    Text(L("bo_expl")).font(.subheadline)
                    ForEach(Array(["bo_paso_ing", "bo_paso_gas", "bo_paso_aho", "bo_paso_inv", "bo_paso_gen"].enumerated()), id: \.offset) { i, k in
                        HStack(alignment: .firstTextBaseline, spacing: 6) { Text("\(i + 1).").font(.subheadline.weight(.semibold)).frame(width: 20, alignment: .leading); Text(L(k)).font(.subheadline) }
                    }
                    Text(L("bo_nota")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                }
                .padding(12).frame(maxWidth: .infinity, alignment: .leading)
                .background(Tema.burdeos.opacity(0.05), in: RoundedRectangle(cornerRadius: 14))
            }
            PagatePrimero(ym: ym, anual: anual).padding(.top, 4)
            if !anual { BaseCeroVista(ym: ym) }
            VStack(spacing: 8) {
                ForEach(Array(orden.enumerated()), id: \.element) { i, t in
                    let esAbierto = abierto == t
                    BolsoFila(t: t, ym: ym, abierto: esAbierto, meses: meses, anual: anual) { withAnimation(.snappy) { abierto = esAbierto ? nil : t } }
                        .padding(.horizontal, esAbierto ? 0 : CGFloat(max(0, 4 - i)) * 6)
                }
            }
            .padding(.top, 6)
        }
    }
}

private func papel(_ t: TipoMov) -> String { L("bo_papel_" + t.rawValue) }
private func colorTipo(_ t: TipoMov) -> Color {
    switch t {
    case .ing: return Color.dinamico(0x2F6B4A, 0x8CC796); case .gas: return Tema.burdeos; case .aho: return Color.dinamico(0x2F5D7C, 0x9CC3E0)
    case .inv: return Color.dinamico(0x6A4A7E, 0xC9AEDB); case .gen: return Color.dinamico(0xA0522D, 0xE8B08A)
    }
}

private struct BolsoFila: View {
    let t: TipoMov, ym: String, abierto: Bool, meses: Int, anual: Bool
    let tocar: () -> Void
    @State private var nuevo = false
    @State private var ajustar = false
    @State private var nombreNuevo = ""
    @State private var esencial = false
    var body: some View {
        let cats = t.todasCategorias, tp = Bolsos.topes()
        let total = cats.reduce(0) { $0 + Bolsos.suma(ym, t, $1) }
        let suma = cats.reduce(0) { $0 + Bolsos.topeDe(t, $1) } * Double(meses)
        VStack(spacing: 0) {
            Button(action: tocar) {
                HStack(spacing: 10) {
                    Circle().fill(colorTipo(t)).frame(width: 12, height: 12)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(t.nombre).font(Tema.serif(.headline)).foregroundStyle(Tema.tinta)
                        Text(papel(t)).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }
                    Spacer()
                    VStack(alignment: .trailing, spacing: 1) {
                        Text(Plata.texto(total)).font(.subheadline.weight(.semibold).monospacedDigit()).foregroundStyle(Tema.tinta)
                        if suma > 0 { Text(L(t == .gas ? "bo_tope_tot" : "bo_meta_tot", Plata.texto(suma))).font(.caption).foregroundStyle(Tema.tintaSuave) }
                    }
                    Image(systemName: abierto ? "chevron.up" : "chevron.down").font(.caption.weight(.semibold)).foregroundStyle(Tema.tintaSuave)
                }
                .padding(.horizontal, 14).frame(minHeight: 56).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if abierto {
                Divider()
                VStack(spacing: 0) {
                    ForEach(cats, id: \.self) { c in
                        BolsilloFila(t: t, c: c, v: Bolsos.suma(ym, t, c), tope: Bolsos.topeDe(t, c) * Double(meses), manual: tp["\(t.rawValue):\(c)"] ?? 0, anual: anual)
                        if c != cats.last { Divider() }
                    }
                    if t == .aho && !anual { GastosDelAnio().padding(.top, 4) }
                    // Ajustar mis gastos: los topes sugeridos del informe, para aplicarlos de un toque
                    if t == .gas && !anual { Button { ajustar = true } label: { Label(L("aj_btn"), systemImage: "slider.horizontal.3") }
                        .buttonStyle(.borderedProminent).tint(Tema.burdeos).frame(maxWidth: .infinity, alignment: .leading).padding(.top, 10) }
                    if !anual { HStack {
                        Button { nuevo = true } label: { Label(L("bo_agregar"), systemImage: "plus") }
                        let q = Bolsos.quitados(t)
                        if !q.isEmpty { Button { Bolsos.recuperar(t) } label: { Label(L("bo_recuperar", q.count), systemImage: "arrow.uturn.backward") } }
                        Spacer()
                    }
                    .font(.subheadline.weight(.semibold)).padding(.vertical, 10) }
                }
                .padding(.horizontal, 14)
            }
        }
        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Tema.linea, lineWidth: 1))
        .sheet(isPresented: $ajustar) { AjustarGastosHoja() }
        .alert(L("bo_agregar"), isPresented: $nuevo) {
            TextField(L("cu_nombre"), text: $nombreNuevo)
            Button(L("cu_crear")) { let n = nombreNuevo.trimmingCharacters(in: .whitespaces); if !n.isEmpty { _ = Propias.crear(t, nombre: n, esencial: false) }; nombreNuevo = "" }
            Button(L("cancelar"), role: .cancel) { nombreNuevo = "" }
        }
    }
}

private struct BolsilloFila: View {
    let t: TipoMov, c: String, v: Double, tope: Double, manual: Double
    var anual = false
    @State private var estilo = false
    @State private var texto = ""
    @FocusState private var editando: Bool
    var body: some View {
        let esGasto = t == .gas, p = tope > 0 ? v / tope : 0
        let color: Color = tope <= 0 ? Tema.linea : !esGasto ? Tema.oro : p > 1 ? Tema.burdeos : p >= 0.8 ? Color.dinamico(0xC9A24A, 0xE3C77A) : Color.dinamico(0x5E9C6E, 0x8CC796)
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 8) {
                if anual { ChipBolsillo(t: t, c: c, tam: 34) }
                else { Button { estilo = true } label: { ChipBolsillo(t: t, c: c, tam: 34) }.buttonStyle(.plain).accessibilityLabel(L("es_cambiar", t.nombreCat(c))) }
                Text(t.nombreCat(c)).font(.subheadline).foregroundStyle(Tema.tinta).lineLimit(1)
                if esGasto { Circle().fill(Mochilas.de(c) == "verde" ? Color.dinamico(0x5E9C6E, 0x8CC796) : Color.dinamico(0xC9A24A, 0xE3C77A)).frame(width: 6, height: 6) }
                Spacer()
                VStack(alignment: .trailing, spacing: 0) {
                    Text(Plata.texto(v)).font(.subheadline.weight(.semibold).monospacedDigit()).foregroundStyle(esGasto && p > 1 ? Tema.burdeos : Tema.tinta)
                    if tope > 0 { Text(L("bo_de", Plata.texto(tope))).font(.caption).foregroundStyle(Tema.tintaSuave) }
                }
            }
            if !anual { HStack(spacing: 4) {
                TextField(manual <= 0 && tope > 0 ? Bolsos.numero(tope) : L(esGasto ? "bo_tope" : "bo_meta"), text: $texto).keyboardType(.decimalPad).multilineTextAlignment(.trailing)
                    .font(.body.monospacedDigit()).padding(.horizontal, 10).frame(minHeight: 40)
                    .background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 10)).overlay(RoundedRectangle(cornerRadius: 10).stroke(Tema.linea))
                    .focused($editando)
                    .onChange(of: editando) { _, e in if !e { let n = Plata.leer(texto); if n != manual { Bolsos.ponerTope("\(t.rawValue):\(c)", n) } } }
                // «Fijo cada mes»: en el plan del informe este bolsillo no se recorta (por defecto, las deudas)
                if t == .gas { let fijo = Bolsos.fijos().contains("gas:\(c)")
                    Button { Bolsos.alternarFijo("gas:\(c)") } label: { Image(systemName: fijo ? "pin.fill" : "pin").foregroundStyle(fijo ? Tema.burdeos : Tema.tintaSuave).frame(width: 44, height: 44) }
                        .accessibilityLabel(L("bo_fijo")).accessibilityValue(fijo ? L("bo_fijo_d") : "").accessibilityAddTraits(fijo ? .isSelected : []) }
                Button { Bolsos.duplicar(t, c) } label: { Image(systemName: "plus.square.on.square").frame(width: 44, height: 44) }
                    .accessibilityLabel(L("bo_duplicar"))
                if c != "otro" {
                    Button { withAnimation { Bolsos.eliminar(t, c) } } label: { Image(systemName: "trash").frame(width: 44, height: 44) }
                        .accessibilityLabel(L("bo_eliminar"))
                }
            }
            .buttonStyle(.plain).foregroundStyle(Tema.tintaSuave) }
            if tope > 0 {
                GeometryReader { g in
                    ZStack(alignment: .leading) { Capsule().fill(Tema.linea); Capsule().fill(color).frame(width: g.size.width * min(1, p)) }
                }
                .frame(height: 5)
            }
        }
        .padding(.vertical, 10)
        .sheet(isPresented: $estilo) { EstiloBolsilloHoja(t: t, c: c) }
        .onAppear { texto = manual > 0 ? Bolsos.numero(manual) : "" }
        .onChange(of: manual) { _, n in if !editando { texto = n > 0 ? Bolsos.numero(n) : "" } }
    }
}

/// Reserva del año: lo que ya sabes que viene (igual que anualesHtml en la web y GastosDelAnio en Android). SOAT, predial,
/// matrícula, imprevistos…, por categoría, con lo apartado y la cuota de este mes para tenerlo completo cuando llegue.
private struct GastosDelAnio: View {
    @State private var abierta = ""
    @State private var mover: Mover?
    @State private var editando: Bolsos.Anual?
    @State private var version = 0
    struct Mover: Identifiable { let x: Bolsos.Anual; let pagar: Bool; var id: String { x.id + (pagar ? "p" : "a") } }
    private func entero(_ v: Double) -> String { Plata.texto(v.rounded(.up)) }

    var body: some View {
        let l = Bolsos.anuales()
        VStack(alignment: .leading, spacing: 10) {
            Text(L("pv_tit")).font(Tema.serif(.subheadline, .semibold)).foregroundStyle(Tema.tinta)
            Text(L("pv_intro")).font(.footnote).foregroundStyle(Tema.tintaSuave)
            ForEach(l.sorted { (Reserva.falta($0) ?? 99) < (Reserva.falta($1) ?? 99) }) { x in tarjeta(x, l) }
            if !l.isEmpty {
                let ya = l.reduce(0) { $0 + Reserva.esteMes($1) }
                let total: String = L("pv_total", entero(Bolsos.cuotaReserva)) + (ya > 0 ? " " + L("pv_total_ya", Plata.texto(ya)) : "")
                Text(total).font(.subheadline.monospacedDigit()).foregroundStyle(Tema.tinta)
            }
            Text(L("pv_por_cat")).font(.caption).foregroundStyle(Tema.tintaSuave)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Reserva.cats, id: \.k) { c in
                        Button { withAnimation(.easeOut(duration: 0.2)) { abierta = abierta == c.k ? "" : c.k } } label: {
                            Label(L("pv_cat_" + c.k), systemImage: EstiloBol.simbolo(c.icono)).font(.caption.weight(abierta == c.k ? .semibold : .regular))
                                .padding(.horizontal, 10).frame(height: 34)
                                .background(abierta == c.k ? Tema.burdeosSuave : Color.clear, in: Capsule())
                                .overlay(Capsule().stroke(abierta == c.k ? Tema.burdeos : Tema.linea, lineWidth: 1))
                        }
                        .buttonStyle(.plain).foregroundStyle(Tema.tinta).accessibilityAddTraits(abierta == c.k ? .isSelected : [])
                    }
                }
            }
            if !abierta.isEmpty {
                FormReserva(c: Reserva.cat(abierta), cancelar: { abierta = "" }) { x in
                    Bolsos.guardarAnuales(Bolsos.anuales() + [x]); abierta = ""; version += 1
                }
                .id(abierta)
            }
        }
        .id(version)
        .padding(12)
        .background(Tema.oro.opacity(0.07), in: RoundedRectangle(cornerRadius: 12))
        .sheet(item: $editando) { x in EditarReservaVista(x: x) { editando = nil; version += 1 } }
        .sheet(item: $mover) { m in
            DialogoReserva(x: m.x, pagar: m.pagar) { monto in Reserva.anotar(m.x, monto, pagar: m.pagar); mover = nil; version += 1 }
                .presentationDetents([.medium])
        }
    }

    /// «Llevas X de Y · aparta Z al mes · este mes ya apartaste W».
    private func lineaLleva(_ x: Bolsos.Anual, listo: Bool, mens: Double, ya: Double) -> String {
        var t: String = L("pv_lleva", Plata.texto(x.apartado), Plata.texto(x.m))
        if listo { t += " " + L("pv_completo") } else if mens > 0 { t += " " + L("pv_aparta", entero(mens)) }
        if !listo && ya > 0 { t += " " + L("pv_ya_mes", Plata.texto(ya)) }
        return t
    }
    /// Cuándo se paga: sin fecha, este mes o en cuántos meses.
    private func cuandoTxt(_ x: Bolsos.Anual) -> String {
        guard let f = Reserva.falta(x) else { return L("pv_sin_fecha") }
        let nm: String = Reserva.mesPago(x).map { Fecha.nombreMes($0).lowercased() } ?? ""
        if f == 0 { return L("pv_este_mes") }
        return f == 1 ? L("pv_falta1", nm) : L("pv_falta", nm, f)
    }
    @ViewBuilder private func tarjeta(_ x: Bolsos.Anual, _ l: [Bolsos.Anual]) -> some View {
        let c = Reserva.cat(x.ca ?? ""), mens = Reserva.mensual(x), listo = x.apartado >= x.m, ya = Reserva.esteMes(x)
        let cuando = cuandoTxt(x)
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: EstiloBol.simbolo(c.icono)).font(.body).foregroundStyle(Tema.burdeos)
                    .frame(width: 36, height: 36).background(Tema.burdeosSuave, in: RoundedRectangle(cornerRadius: 10))
                VStack(alignment: .leading, spacing: 2) {
                    Text(x.n).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.tinta)
                    Text(L("pv_cat_" + c.k) + " · " + cuando).font(.caption).foregroundStyle(Tema.tintaSuave)
                }
                Spacer()
                Button { editando = x } label: { Image(systemName: "pencil").frame(width: 44, height: 44) }
                    .buttonStyle(.plain).foregroundStyle(Tema.tintaSuave).accessibilityLabel(L("pv_editar_t", x.n))
                Button { withAnimation { Bolsos.guardarAnuales(l.filter { $0.id != x.id }); version += 1 } } label: { Image(systemName: "trash").frame(width: 44, height: 44) }
                    .buttonStyle(.plain).foregroundStyle(Tema.tintaSuave).accessibilityLabel(L("bo_anu_quitar"))
            }
            ProgressView(value: min(1, x.apartado / x.m)).tint(listo ? Color(red: 0.30, green: 0.48, blue: 0.35) : Tema.burdeos)
            Text(lineaLleva(x, listo: listo, mens: mens, ya: ya))
                .font(.caption.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
            HStack {
                Spacer()
                Button(L("pv_pague")) { mover = Mover(x: x, pagar: true) }.buttonStyle(.bordered)
                Button { mover = Mover(x: x, pagar: false) } label: { Label(L("pv_apartar"), systemImage: "plus") }.buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor)
            }
        }
        .padding(12)
        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 12))
        .overlay(RoundedRectangle(cornerRadius: 12).stroke(Tema.linea))
    }
}

/// Dentro del selector de Bolsillo (ahorro): la Reserva del año por categorías, con los gastos que ya tienes y los más comunes.
struct ReservaOpciones: View {
    var body: some View {
        let l = Bolsos.anuales()
        ForEach(Reserva.cats, id: \.k) { c in
            Section(TipoMov.aho.nombreCat("reserva") + " · " + L("pv_cat_" + c.k)) {
                ForEach(l.filter { $0.ca == c.k }) { x in
                    let sug = max(0, Reserva.mensual(x) - Reserva.esteMes(x)).rounded(.up)
                    Label(x.n + (sug > 0 ? " · " + Plata.texto(sug) : ""), systemImage: EstiloBol.simbolo(c.icono)).tag("pv:" + x.id)
                }
                ForEach(Array(c.cadas.indices), id: \.self) { i in
                    let n = L("pv_c_\(c.k)_\(i)")
                    if !l.contains(where: { $0.n.lowercased() == n.lowercased() }) { Label(n, systemImage: "plus").tag("pvn:\(c.k)|\(i)") }
                }
                // Otro de la misma categoría (por ejemplo, el SOAT de un segundo carro o de la moto)
                Label(L("pv_otro", L("pv_cat_" + c.k).lowercased()), systemImage: "plus").tag("pvn:\(c.k)|-1")
            }
        }
    }
}

/// Prever en la Reserva del año un gasto común elegido en el selector de Bolsillo ("categoría|n").
struct ReservaNuevaVista: View {
    let kn: String
    let listo: (Bolsos.Anual?) -> Void
    var body: some View {
        let k = String(kn.split(separator: "|").first ?? ""), i = Int(kn.split(separator: "|").last ?? "") ?? 0, c = Reserva.cat(k)
        let n = i >= 0 ? L("pv_c_\(c.k)_\(i)") : ""
        NavigationStack {
            ScrollView {
                FormReserva(c: c, cancelar: { listo(nil) }, nombre0: n, cada0: c.cadas.indices.contains(i) ? c.cadas[i] : nil) { x in
                    Bolsos.guardarAnuales(Bolsos.anuales() + [x]); listo(x)
                }
                .padding()
            }
            .navigationTitle(n.isEmpty ? L("pv_cat_" + c.k) : n).navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents([.medium, .large])
    }
}

/// Una línea que explica la cuota del gasto de la reserva elegido al anotar, con «Editar» a la mano (igual que la web y Android).
struct InfoReservaVista: View {
    let x: Bolsos.Anual
    let editar: () -> Void
    var body: some View {
        HStack(alignment: .center, spacing: 8) {
            Image(systemName: "info.circle").foregroundStyle(Tema.burdeos)
            Text(texto).font(.footnote).foregroundStyle(Tema.tinta).frame(maxWidth: .infinity, alignment: .leading)
            Button(L("pv_editar"), action: editar).buttonStyle(.borderless).font(.footnote.weight(.semibold))
        }
    }
    private var texto: String {
        let a = Plata.texto(x.m), b = Plata.texto(x.apartado)
        guard let f = Reserva.falta(x) else { return L("pv_info_sin", x.n, a, b) }
        if f == 0 { return L("pv_info_mes", x.n, a, b) }
        let nm = Fecha.nombreMes(Reserva.mesPago(x) ?? x.mes).lowercased()
        return L("pv_info", x.n, a, b, nm, Plata.texto(Reserva.mensual(x).rounded(.up)), f + 1)
    }
}

/// El formulario de un gasto previsto: los conceptos comunes de la categoría a un toque, cuánto, cada cuánto, el mes y lo que ya hay.
private struct FormReserva: View {
    let c: Reserva.Cat
    let cancelar: () -> Void
    var nombre0: String = ""
    var cada0: Int? = nil
    var x0: Bolsos.Anual? = nil   // si viene, se edita ese gasto
    let listo: (Bolsos.Anual) -> Void
    @State private var nombre = ""
    @State private var valor = ""
    @State private var cada = 12
    @State private var mes = Fecha.cal.component(.month, from: Date())
    @State private var llevo = ""
    @State private var ap = ""
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if nombre0.isEmpty && x0 == nil { ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Array(c.cadas.enumerated()), id: \.offset) { i, k in
                        let n = L("pv_c_\(c.k)_\(i)")
                        Button(n) { nombre = n; cada = k }.buttonStyle(.bordered).font(.caption)
                    }
                }
            } }
            TextField(L("pv_que"), text: $nombre, prompt: Text(L("pv_ej"))).textFieldStyle(.roundedBorder)
            TextField(L(c.k == "imprevistos" ? "pv_valor_meta" : "pv_valor"), text: $valor).keyboardType(.decimalPad).textFieldStyle(.roundedBorder)
            HStack {
                Picker(L("pv_cada"), selection: $cada) { ForEach(Reserva.cadas, id: \.self) { Text(L("pv_cada_\($0)")).tag($0) } }.pickerStyle(.menu)
                if cada != 0 {
                    Picker(L("pv_mes"), selection: $mes) { ForEach(1...12, id: \.self) { Text(Fecha.nombreMes($0)).tag($0) } }.pickerStyle(.menu)
                }
            }
            if cada != 0 { Text(L("pv_mes")).font(.caption2).foregroundStyle(Tema.tintaSuave) }
            HStack {
                TextField(L("pv_llevo"), text: $llevo).keyboardType(.decimalPad).textFieldStyle(.roundedBorder)
                TextField(L("pv_ap"), text: $ap).keyboardType(.decimalPad).textFieldStyle(.roundedBorder)
            }
            if let b = borrador {
                // Cuánto toca apartar, en vivo: si el pago es este mes toca todo; cambiando el mes queda repartido
                Text(vista(b)).font(.subheadline).foregroundStyle(Tema.tinta).padding(10).frame(maxWidth: .infinity, alignment: .leading)
                    .background(Tema.oro.opacity(0.16), in: RoundedRectangle(cornerRadius: 10))
            }
            HStack {
                Spacer()
                Button(L("pv_cancelar"), action: cancelar).buttonStyle(.bordered)
                Button {
                    guard let b = borrador, !b.n.isEmpty else { return }
                    listo(b)
                } label: { Label(L(x0 == nil ? "pv_agregar" : "pv_guardar"), systemImage: x0 == nil ? "plus" : "checkmark") }
                    .buttonStyle(.borderedProminent).foregroundStyle(Tema.sobreColor)
                    .disabled(nombre.trimmingCharacters(in: .whitespaces).isEmpty || Plata.leer(valor) <= 0)
            }
        }
        .padding(10)
        .background(Tema.hoja, in: RoundedRectangle(cornerRadius: 12))
        .onAppear {
            cada = cada0 ?? c.cadas.first ?? 12; if !nombre0.isEmpty { nombre = nombre0 }
            if let x = x0 {
                func num(_ v: Double) -> String { v <= 0 ? "" : (v.truncatingRemainder(dividingBy: 1) == 0 ? String(Int(v)) : String(v)) }
                nombre = x.n; valor = num(x.m); cada = x.cadaM; mes = x.mes; llevo = num(x.apartado); ap = num(x.ap ?? 0)
            }
        }
    }

    /// El gasto como quedaría con lo escrito (nil si falta el valor).
    private var borrador: Bolsos.Anual? {
        let m = Plata.leer(valor); guard m > 0 else { return nil }
        let ah = min(m, abs(Plata.leer(llevo)))
        var b = x0 ?? Bolsos.Anual(id: "a" + String(Int(Date().timeIntervalSince1970 * 1000)), n: "", m: 0, mes: mes)
        b.n = String(nombre.trimmingCharacters(in: .whitespaces).prefix(40)); b.m = (m * 100).rounded() / 100; b.mes = mes; b.ca = c.k; b.cada = cada
        if x0 != nil && x0?.apartado != ah { b.mm = nil; b.mv = nil }
        b.ah = ah; b.ap = abs(Plata.leer(ap))
        return b
    }
    private func vista(_ b: Bolsos.Anual) -> String {
        let mens = Plata.texto(Reserva.mensual(b).rounded(.up))
        if b.apartado >= b.m { return L("pv_v_ok") }
        guard let f = Reserva.falta(b) else { return L("pv_v_sin", mens, Plata.texto(b.m)) }
        if f == 0 { return L("pv_v_mes", Plata.texto(max(0, b.m - b.apartado))) }
        return L("pv_v_rep", mens, f + 1, Fecha.nombreMes(Reserva.mesPago(b) ?? b.mes).lowercased())
    }
}

/// Editar un gasto de la Reserva del año (valor, cada cuánto, mes del próximo pago, lo apartado y el aporte fijo), con la cuota en vivo.
struct EditarReservaVista: View {
    let x: Bolsos.Anual
    let listo: () -> Void
    var body: some View {
        NavigationStack {
            ScrollView {
                FormReserva(c: Reserva.cat(x.ca ?? ""), cancelar: listo, x0: x) { y in
                    Bolsos.guardarAnuales(Bolsos.anuales().map { $0.id == y.id ? y : $0 }); listo()
                }
                .padding()
            }
            .navigationTitle(L("pv_editar_t", x.n)).navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents([.medium, .large])
    }
}

/// Apartar para un gasto de la reserva o anotar que ya se pagó.
private struct DialogoReserva: View {
    let x: Bolsos.Anual
    let pagar: Bool
    let listo: (Double) -> Void
    @Environment(\.dismiss) private var cerrar
    @State private var valor = ""
    var body: some View {
        NavigationStack {
            Form {
                Text(L("pv_lleva", Plata.texto(x.apartado), Plata.texto(x.m)))
                TextField(L(pagar ? "pv_cuanto_pg" : "pv_cuanto_ap"), text: $valor).keyboardType(.decimalPad)
                Text(L(pagar ? "pv_nota_pg" : "pv_nota_ap")).font(.footnote).foregroundStyle(Tema.tintaSuave)
            }
            .navigationTitle(L(pagar ? "pv_dlg_pague" : "pv_dlg_apartar", x.n)).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("pv_cancelar")) { cerrar() } }
                ToolbarItem(placement: .confirmationAction) { Button(L(pagar ? "pv_pague" : "pv_apartar")) { let m = abs(Plata.leer(valor)); if m > 0 { listo(m) } }.disabled(abs(Plata.leer(valor)) <= 0) }
            }
        }
        .onAppear {
            let sug = pagar ? x.m : max(0, Reserva.mensual(x) - Reserva.esteMes(x)).rounded(.up)
            if sug > 0 { valor = sug.truncatingRemainder(dividingBy: 1) == 0 ? String(Int(sug)) : String(sug) }
        }
    }
}

extension Bolsos {
    /// La montaña en el PDF del análisis (igual que la web y Android): el dibujo con lo de cada bolso, cada bolsillo
    /// frente a su tope o su meta por los meses del informe y los gastos del año.
    static func informeHtml(_ meses: [String]) -> String {
        func esc(_ s: String) -> String { s.replacingOccurrences(of: "&", with: "&amp;").replacingOccurrences(of: "<", with: "&lt;").replacingOccurrences(of: ">", with: "&gt;").replacingOccurrences(of: "\"", with: "&quot;") }
        func f(_ v: Double) -> String { String(format: "%.1f", v) }
        let n = max(1, meses.count), hoy = Fecha.iso()
        var suma: [String: Double] = [:], tot: [String: Double] = [:]
        for m in meses { for d in Movs.dias(m) where d <= hoy { for x in Movs.del(d) { suma["\(x.t):\(x.c)", default: 0] += x.m; tot[x.t, default: 0] += x.m } } }
        let col: [TipoMov: String] = [.ing: "#2E5E47", .gas: "#7E3B2B", .aho: "#3E6680", .inv: "#6B587F", .gen: "#B07A4A"]
        // La montaña: plantilla compartida con Android (informe/montana.svg), la misma que dibuja la web
        var svg = (Bundle.main.url(forResource: "montana", withExtension: "svg", subdirectory: "informe").flatMap { try? String(contentsOf: $0, encoding: .utf8) } ?? "")
        if let r = svg.range(of: "-->") { svg = String(svg[r.upperBound...]).trimmingCharacters(in: .whitespacesAndNewlines) }
        svg = svg.replacingOccurrences(of: "{{aria}}", with: esc(L("bo_pdf_aria")))
        let ing = tot["ing"] ?? 0
        for t in [TipoMov.gen, .inv, .aho, .gas, .ing] { let k = t.rawValue, v = tot[k] ?? 0
            let p = t == .ing ? L("bo_pdf_base") : ing > 0 ? L("bo_pdf_pct", numPctCorto(v / ing)) : ""
            svg = svg.replacingOccurrences(of: "{{c_\(k)}}", with: col[t]!).replacingOccurrences(of: "{{n_\(k)}}", with: esc(t.nombre))
                .replacingOccurrences(of: "{{v_\(k)}}", with: esc(Plata.texto(v))).replacingOccurrences(of: "{{p_\(k)}}", with: esc(p)) }
        // Una sola tabla, en el orden de la montaña (de la base a la cumbre): cada bolso con su total y debajo sus bolsillos
        func deIng(_ v: Double) -> String { ing > 0 ? "\(Int((v / ing * 100).rounded())) %" : "" }
        var bloques = ""
        for t in [TipoMov.ing, .gas, .aho, .inv, .gen] {
            let filas = t.conQuitadas.map { c in (t.nombreCat(c), suma["\(t.rawValue):\(c)"] ?? 0, topeDe(t, c) * Double(n)) }.filter { $0.1 > 0 || $0.2 > 0 }.sorted { $0.1 > $1.1 }
            if filas.isEmpty { continue }
            let esG = t == .gas, totT = tot[t.rawValue] ?? 0
            bloques += "<tbody class=\"mt-grupo\"><tr class=\"mt-g\"><th><i style=\"background:\(col[t]!)\"></i>\(esc(t.nombre)) <small>\(esc(L("bo_papel_" + t.rawValue)))</small></th><td class=\"n\">\(esc(Plata.texto(totT)))</td><td class=\"n\">\(t == .ing ? "" : deIng(totT))</td><td></td><td></td></tr>"
            for (nm, v, tope) in filas {
                let p: Int? = tope > 0 ? Int((v / tope * 100).rounded()) : nil
                let mal = esG && (p ?? 0) > 100, ojo = esG && p != nil && (80...100).contains(p!)
                let c = mal ? "#B3261E" : ojo ? "#B7791F" : esG ? "#4C7A5A" : "#86683A"
                bloques += "<tr><td>\(esc(nm))</td><td class=\"n\">\(esc(Plata.texto(v)))</td><td class=\"n suave\">\(deIng(v))</td><td class=\"n suave\">\(tope > 0 ? esc(L(esG ? "bo_tope_tot" : "bo_meta_tot", Plata.texto(tope))) : "")</td><td class=\"mt-bar\">"
                    + (p.map { "<span><i style=\"width:\(min(100, $0))%;background:\(c)\"></i></span><em class=\"\(mal ? "mal" : "")\">\($0) %</em>" } ?? "") + "</td></tr>"
            }
            bloques += "</tbody>"
        }
        let tablaBolsos = bloques.isEmpty ? "" : "<table class=\"mt-tabla\"><thead><tr><th>\(esc(L("bo_pdf_c_bolso")))</th><th class=\"n\">\(esc(L("bo_pdf_c_monto")))</th><th class=\"n\">\(esc(L("bo_pdf_c_pct")))</th><th class=\"n\">\(esc(L("bo_pdf_c_tope")))</th><th>\(esc(L("bo_pdf_c_avance")))</th></tr></thead>\(bloques)</table>"
        let an = anuales()
        let anu = an.isEmpty ? "" : "<div class=\"mt-anu\"><h4>\(esc(L("pv_tit")))</h4><p>\(esc(L("bo_pdf_anu", Plata.texto(an.reduce(0) { $0 + $1.m }), Plata.texto(cuotaReserva))))</p><table class=\"mt-t\"><tbody>"
            + an.map { x in
                let cuando = Reserva.mesPago(x).map { Fecha.nombreMes($0) } ?? L("pv_sin_fecha")
                let cat: String = L("pv_cat_" + Reserva.cat(x.ca ?? "").k) + " · " + cuando
                let lleva: String = L("pv_lleva", Plata.texto(x.apartado), Plata.texto(x.m))
                let cuota: String = L("bo_anu_cuota", Plata.texto(Reserva.mensual(x).rounded(.up)))
                return "<tr><td>\(esc(x.n))</td><td class=\"suave\">\(esc(cat))</td><td class=\"n\">\(esc(lleva))</td><td class=\"n\">\(esc(cuota))</td></tr>" }.joined() + "</tbody></table></div>"
        let pp = pctPagate, ppMeta = (tot["ing"] ?? 0) * Double(pp) / 100, ppHecho = (tot["aho"] ?? 0) + (tot["inv"] ?? 0)
        let pagate = "<div class=\"bol-pagate\"><div class=\"bp-cab\"><span>\(esc(L("pp_tit")))</span><span>\(pp) %</span></div><p>\(esc(L("pp_txt")))</p>"
            + (ppMeta > 0 ? "<span class=\"bl-barra\"><i style=\"width:\(f(min(1, ppHecho / ppMeta) * 100))%\"></i></span><small>\(esc(L("pp_dato", Plata.texto((tot["ing"] ?? 0).rounded()), Plata.texto(ppHecho.rounded()), String(format: "%.1f", ppHecho / max(1, tot["ing"] ?? 1) * 100)))) \(esc(ppHecho >= ppMeta ? L("pp_meta_ok", pp, Plata.texto(ppMeta.rounded())) : L("pp_meta_falta", pp, Plata.texto(ppMeta.rounded()), Plata.texto((ppMeta - ppHecho).rounded()))))</small>" : "") + "</div>"
        return "<p>\(esc(L("bo_pdf_intro")))\(n > 1 ? " " + esc(L("bo_pdf_meses", n)) : "")</p>\(pagate)\(svg)"
            + (tablaBolsos.isEmpty ? "<p class=\"vacio\">\(esc(L("bo_pdf_vacio")))</p>" : tablaBolsos) + anu
    }
}

/// «Págate primero»: el primer bolsillo, antes de gastar (del 5 % al 30 % de lo que entra).
private struct PagatePrimero: View {
    let ym: String, anual: Bool
    var body: some View {
        let p = Bolsos.pctPagate, t = Movs.totales(ym), meta = t.ing * Double(p) / 100, hecho = t.aho + t.inv
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(L("pp_tit")).font(Tema.serif(.headline)).foregroundStyle(Tema.tinta)
                Spacer()
                if anual { Text("\(p) %").font(.subheadline.weight(.semibold)) }
                else {
                    Menu { ForEach([5, 10, 15, 20, 25, 30], id: \.self) { v in Button("\(v) %") { Bolsos.ponerPagate(v) } } }
                        label: { Text("\(p) %").font(.subheadline.weight(.semibold)).padding(.horizontal, 12).frame(minHeight: 40).background(Tema.hoja, in: RoundedRectangle(cornerRadius: 10)).overlay(RoundedRectangle(cornerRadius: 10).stroke(Tema.linea)) }
                }
            }
            Text(L("pp_txt")).font(.footnote).foregroundStyle(Tema.tintaSuave)
            if meta > 0 {
                Text(L("pp_dato", Plata.texto(t.ing.rounded()), Plata.texto(hecho.rounded()), String(format: "%.1f", hecho / t.ing * 100))).font(.subheadline).foregroundStyle(Tema.tinta)
                HStack(spacing: 6) {
                    ForEach([5, 10, 15, 20], id: \.self) { v in let m = (t.ing * Double(v) / 100).rounded(), ok = hecho >= m
                        VStack(alignment: .leading, spacing: 1) { Text("\(v) %").font(.caption.weight(.bold)); Text(Plata.texto(m)).font(.caption2.monospacedDigit()).lineLimit(1).minimumScaleFactor(0.7) }
                            .frame(maxWidth: .infinity, alignment: .leading).padding(6)
                            .background(ok ? Color.dinamico(0x5E9C6E, 0x8CC796).opacity(0.15) : Tema.hoja, in: RoundedRectangle(cornerRadius: 10))
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(v == p ? Tema.oro : Tema.linea, lineWidth: v == p ? 2 : 1))
                    }
                }
                GeometryReader { g in ZStack(alignment: .leading) { Capsule().fill(Tema.linea); Capsule().fill(hecho >= meta ? Color.dinamico(0x5E9C6E, 0x8CC796) : Tema.oro).frame(width: g.size.width * min(1, hecho / meta)) } }.frame(height: 6)
                Text(hecho >= meta ? L("pp_meta_ok", p, Plata.texto(meta.rounded())) : L("pp_meta_falta", p, Plata.texto(meta.rounded()), Plata.texto((meta - hecho).rounded()))).font(.footnote.monospacedDigit()).foregroundStyle(Tema.tinta)
            } else { Text(L("pp_sin")).font(.footnote).foregroundStyle(Tema.tintaSuave) }
        }
        .padding(12)
        .background(Tema.oro.opacity(0.07), in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Tema.oro.opacity(0.35)))
    }
}

/// Presupuesto base cero (el método de los sobres, igual que la web y Android): todo lo que entra en el mes recibe un
/// destino. Lo que entra es la meta de ingresos o, si no hay, lo que ya entró; lo asignado son los topes y las metas.
private struct BaseCeroVista: View {
    let ym: String
    var body: some View {
        let tp = Bolsos.topes()
        let metaIng = tp.filter { $0.key.hasPrefix("ing:") }.values.reduce(0, +)
        let ingreso = metaIng > 0 ? metaIng : Movs.totales(ym).ing
        let asignado = tp.filter { k, _ in ["gas:", "aho:", "inv:", "gen:"].contains { k.hasPrefix($0) } }.values.reduce(0, +) + (tp["aho:reserva"] == nil ? Bolsos.cuotaReserva : 0)
        if ingreso > 0 && asignado > 0 {
            let queda = ingreso - asignado, cero = abs(queda) < max(1000, ingreso * 0.005)
            VStack(alignment: .leading, spacing: 6) {
                Text(L("bc_titulo")).font(.caption).foregroundStyle(Tema.tintaSuave)
                Text(cero ? L("bc_queda0") : L("bc_queda", Plata.texto(queda.rounded()))).font(.headline.monospacedDigit())
                    .foregroundStyle(cero ? Tema.ok : queda < 0 ? Tema.burdeos : Tema.tinta)
                ProgressView(value: min(1, asignado / ingreso)).tint(Tema.ok)
                Text(L("bc_linea", L(metaIng > 0 ? "bc_espera" : "bc_entro"), Plata.texto(ingreso.rounded()), Plata.texto(asignado.rounded()))).font(.caption).foregroundStyle(Tema.tintaSuave)
                Text(cero ? L("bc_ok") : queda > 0 ? L("bc_falta", Plata.texto(queda.rounded())) : L("bc_pasa", Plata.texto((-queda).rounded()))).font(.subheadline)
            }
            .padding(12).frame(maxWidth: .infinity, alignment: .leading)
            .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Tema.linea))
        }
    }
}

/// El número de un porcentaje (sin el signo): bajo el 1 % con un decimal («0,2»), así un monto real no aparece como «0 %».
func numPctCorto(_ f: Double) -> String {
    let x = f * 100
    if x != 0 && abs(x) < 1 { let n = NumberFormatter(); n.numberStyle = .decimal; n.maximumFractionDigits = 1; return n.string(from: NSNumber(value: x)) ?? "0" }
    return "\(Int(x.rounded()))"
}
