import SwiftUI
import PDFKit
import UniformTypeIdentifiers

/// Más de cada deuda (igual que la web, 65-deudas-plan.js, y Android, DeudaPlan.kt): el mejor día del mes para pagar,
/// el saldo día a día y el plan de pagos (leer el PDF del banco con PDFKit o generarlo; editable).
/// Todo vive dentro de la deuda en "fin#deudas": producto, corte, pagoDia, hist [{f, s, n}], plan [{n, f, cap, int, seg, pago, saldo}].
struct CuotaPlan: Hashable { var n: Int; var f: String; var cap, int, seg, pago, saldo: Double }

@MainActor
enum PlanPagos {
    static func cambiar(_ id: String, _ f: (inout Doc) -> Void) {
        var l = Deudas.lista(); guard let i = l.firstIndex(where: { $0.id == id }) else { return }
        f(&l[i].d); Deudas.guardar(lista: l)
    }
    static func plan(_ d: Doc) -> [CuotaPlan] {
        (d["plan"]?.lista ?? []).compactMap { v -> CuotaPlan? in
            guard case .objeto(let o) = v else { return nil }
            return CuotaPlan(n: o.i("n") ?? 0, f: o.t("f"), cap: o["cap"]?.numero ?? 0, int: o["int"]?.numero ?? 0, seg: o["seg"]?.numero ?? 0, pago: o["pago"]?.numero ?? 0, saldo: o["saldo"]?.numero ?? 0)
        }
    }
    static func valor(_ l: [CuotaPlan]) -> Valor {
        .lista(l.map { .objeto(["n": .entero(Int64($0.n)), "f": .texto($0.f), "cap": .numero($0.cap), "int": .numero($0.int), "seg": .numero($0.seg), "pago": .numero($0.pago), "saldo": .numero($0.saldo)]) })
    }
    /// Amortización francesa: cuota fija, interés sobre el saldo; la tasa es efectiva anual (EA).
    static func generar(monto: Double, ea: Double, n: Int, primera: Date, seguro: Double) -> [CuotaPlan] {
        let i = pow(1 + ea / 100, 1.0 / 12) - 1, cuota = i > 0 ? monto * i / (1 - pow(1 + i, -Double(n))) : monto / Double(n)
        var saldo = monto
        return (1...n).map { k in
            let int = saldo * i, cap = k == n ? saldo : cuota - int; saldo = max(0, saldo - cap)
            let f = Fecha.iso(Fecha.cal.date(byAdding: .month, value: k - 1, to: primera) ?? primera)
            return CuotaPlan(n: k, f: f, cap: cap.rounded(), int: int.rounded(), seg: seguro.rounded(), pago: (cap + int + seguro).rounded(), saldo: saldo.rounded())
        }
    }
    /// De líneas de texto a filas del plan: cuota, fecha, capital + interés = cuota; el saldo es el mayor.
    static func deTexto(_ lineas: [String]) -> [CuotaPlan] {
        let fila = try! NSRegularExpression(pattern: #"^(\d{1,3})\s+(\d{4}-\d{2}-\d{2}|\d{1,2}/\d{1,2}/\d{4})\b(.*)$"#)
        let monto = try! NSRegularExpression(pattern: #"\d{1,3}(?:\.\d{3})+(?:,\d+)?|\d+(?:,\d+)?"#)
        let pct = try! NSRegularExpression(pattern: #"\d+(?:[.,]\d+)?\s*%"#)
        func num(_ t: String) -> Double { Double(t.replacingOccurrences(of: ".", with: "").replacingOccurrences(of: ",", with: ".")) ?? 0 }
        var l: [CuotaPlan] = []
        for s0 in lineas {
            let s = s0.trimmingCharacters(in: .whitespaces), ns = s as NSString
            guard let m = fila.firstMatch(in: s, range: NSRange(location: 0, length: ns.length)) else { continue }
            var resto = ns.substring(with: m.range(at: 3))
            resto = pct.stringByReplacingMatches(in: resto, range: NSRange(location: 0, length: (resto as NSString).length), withTemplate: " ")
            let nums = monto.matches(in: resto, range: NSRange(location: 0, length: (resto as NSString).length)).map { num((resto as NSString).substring(with: $0.range)) }
            guard nums.count >= 3 else { continue }
            var fecha = ns.substring(with: m.range(at: 2))
            if fecha.contains("/") { fecha = fecha.split(separator: "/").reversed().map { $0.count < 2 ? "0" + $0 : String($0) }.joined(separator: "-") }
            var cap = 0.0, int = 0.0, cuota = 0.0
            busca: for a in nums.indices { for b in (a + 1)..<nums.count { for c in (b + 1)..<max(b + 1, nums.count) where nums[a] > 0 && nums[b] > 0 && abs(nums[a] + nums[b] - nums[c]) <= 3 { cap = nums[a]; int = nums[b]; cuota = nums[c]; break busca } } }
            let saldo = nums.max() ?? 0, pago = nums.last ?? 0
            l.append(CuotaPlan(n: Int(ns.substring(with: m.range(at: 1))) ?? 0, f: fecha, cap: cap, int: int, seg: cuota > 0 && pago > cuota ? pago - cuota : 0, pago: pago > 0 ? pago : cuota, saldo: saldo == pago ? 0 : saldo))
        }
        var vistos = Set<Int>(); return l.filter { vistos.insert($0.n).inserted }.sorted { $0.n < $1.n }
    }
    /// El día del mes en que suele llegar el ingreso: el de los ingresos fijos o el más repetido en los últimos 90 días.
    static func diaIngreso() -> Int? {
        let desde = Fecha.iso(Date().addingTimeInterval(-90 * 86400)), hoy = Fecha.iso()
        var cuenta: [Int: Int] = [:]
        for f in Movs.dias("") where f >= desde && f <= hoy { if Movs.del(f).contains(where: { $0.t == "ing" }) { cuenta[Int(f.suffix(2)) ?? 1, default: 0] += 1 } }
        return cuenta.max { $0.value < $1.value }?.key
    }
}

struct DeudaPlanVista: View {
    @Environment(Almacen.self) private var a
    @Environment(\.dismiss) private var cerrar
    let id: String
    @State private var tab = "dia"
    var body: some View {
        let _ = a.version
        NavigationStack {
            Group {
                if let x = Deudas.lista().first(where: { $0.id == id }) {
                    List {
                        Picker("", selection: $tab) { Text(L("dp_tab_dia")).tag("dia"); Text(L("dp_tab_hist")).tag("hist"); Text(L("dp_tab_plan")).tag("plan") }.pickerStyle(.segmented)
                            .listRowBackground(Color.clear)
                        switch tab { case "dia": MejorDiaSeccion(x: x); case "hist": HistorialSeccion(x: x); default: PlanSeccion(x: x) }
                    }
                    .navigationTitle(x.nombre)
                } else { Text("—") }
            }
            .scrollContentBackground(.hidden).fondoPapel()
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("listo")) { cerrar() } } }
        }
    }
}

private struct MejorDiaSeccion: View {
    let x: Deuda
    @State private var corte = ""
    @State private var pago = ""
    var body: some View {
        let tarjeta = x.d.t("producto") == "tarjeta", p = x.d.i("pagoDia") ?? 0, c = x.d.i("corte") ?? 0
        Section {
            Picker(L("dp_tipo"), selection: Binding(get: { tarjeta ? "tarjeta" : "cuota" }, set: { v in PlanPagos.cambiar(x.id) { $0["producto"] = .texto(v) } })) {
                Text(L("dp_cuotas_t")).tag("cuota"); Text(L("dp_tarjeta")).tag("tarjeta")
            }
            if tarjeta { campo(L("dp_corte"), $corte, "corte") }
            campo(L(tarjeta ? "dp_limite" : "dp_venc"), $pago, "pagoDia")
        }
        .onAppear { corte = c > 0 ? "\(c)" : ""; pago = p > 0 ? "\(p)" : "" }
        Section {
            if p == 0 { Text(L("dp_falta_dia")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            else {
                let hoy = Fecha.cal.startOfDay(for: Date()), prox = proximo(p, hoy), dias = Fecha.cal.dateComponents([.day], from: hoy, to: prox).day ?? 0
                Text(L("dp_prox", prox.formatted(.dateTime.day().month(.wide)), dias == 0 ? L("dp_hoy") : dias == 1 ? L("dp_manana") : L("dp_en_dias", dias))).font(.headline)
                let ing = PlanPagos.diaIngreso()
                Text(ing == nil ? L("dp_sin_ing", p) : ing! <= p ? L("dp_mejor", ing!, p) : L("dp_despues", ing!, p, min(28, ing! + 2)))
                if tarjeta && c > 0 { Text(L("dp_comprar", c % 31 + 1, p)) }
                Text(L(tarjeta ? "dp_total" : "dp_abono")).foregroundStyle(Tema.tintaSuave)
            }
        }
    }
    private func campo(_ t: String, _ b: Binding<String>, _ k: String) -> some View {
        HStack { Text(t); Spacer(); TextField("—", text: b).keyboardType(.numberPad).multilineTextAlignment(.trailing).frame(maxWidth: 80)
            .onChange(of: b.wrappedValue) { _, v in let d = Int(v) ?? 0; PlanPagos.cambiar(x.id) { if (1...31).contains(d) { $0[k] = .entero(Int64(d)) } else { $0.removeValue(forKey: k) } } } }
    }
    private func proximo(_ dia: Int, _ hoy: Date) -> Date {
        func en(_ m: Date) -> Date { let r = Fecha.cal.range(of: .day, in: .month, for: m)!.count; var c = Fecha.cal.dateComponents([.year, .month], from: m); c.day = min(dia, r); return Fecha.cal.date(from: c)! }
        let d = en(hoy); return d < hoy ? en(Fecha.cal.date(byAdding: .month, value: 1, to: hoy)!) : d
    }
}

private struct HistorialSeccion: View {
    let x: Deuda
    @State private var fecha = Date()
    @State private var saldo = ""
    @State private var nota = ""
    var body: some View {
        let h: [(f: String, s: Double, n: String)] = (x.d["hist"]?.lista ?? []).compactMap { v in if case .objeto(let o) = v { return (o.t("f"), o["s"]?.numero ?? 0, o.t("n")) }; return nil }.sorted { $0.f < $1.f }
        Section {
            if h.count > 1 {
                let mx = h.map(\.s).max()!, mn = h.map(\.s).min()!, r = max(1, mx - mn)
                Canvas { ctx, sz in
                    var p = Path()
                    for (i, y) in h.enumerated() { let pt = CGPoint(x: 8 + CGFloat(i) * (sz.width - 16) / CGFloat(h.count - 1), y: 8 + CGFloat((mx - y.s) / r) * (sz.height - 16)); i == 0 ? p.move(to: pt) : p.addLine(to: pt) }
                    ctx.stroke(p, with: .color(Tema.burdeos), lineWidth: 2)
                }.frame(height: 70)
                let baja = h.first!.s - h.last!.s, desde = Fecha.de(h.first!.f)?.formatted(.dateTime.day().month(.wide)) ?? h.first!.f
                Text(baja >= 0 ? L("dp_bajo", desde, Plata.texto(baja)) : L("dp_subio", desde, Plata.texto(-baja))).font(.footnote)
            }
            if h.isEmpty { Text(L("dp_hist_vacio")).font(.subheadline).foregroundStyle(Tema.tintaSuave) }
            ForEach(Array(h.reversed().prefix(8).enumerated()), id: \.offset) { _, y in
                HStack { Text((Fecha.de(y.f)?.formatted(.dateTime.day().month(.wide)) ?? y.f) + (y.n.isEmpty ? "" : " · \(y.n)")); Spacer(); Text(Plata.texto(y.s)).monospacedDigit().fontWeight(.semibold) }
                    .swipeActions { Button(role: .destructive) { PlanPagos.cambiar(x.id) { d in d["hist"] = .lista((d["hist"]?.lista ?? []).filter { v in if case .objeto(let o) = v { return !(o.t("f") == y.f && (o["s"]?.numero ?? 0) == y.s) }; return true }) } } label: { Image(systemName: "trash") } }
            }
        }
        Section {
            DatePicker(L("dp_c_fecha"), selection: $fecha, displayedComponents: .date)
            CampoPlata(titulo: L("dp_debes"), texto: $saldo)
            TextField(L("dp_nota"), text: $nota)
            Button { let f = Fecha.iso(fecha), s = Plata.leer(saldo), hoy = Fecha.iso()
                PlanPagos.cambiar(x.id) { d in
                    var l = (d["hist"]?.lista ?? []).filter { v in if case .objeto(let o) = v { return o.t("f") != f }; return true }
                    var o: Doc = ["f": .texto(f), "s": .numero(s)]; if !nota.isEmpty { o["n"] = .texto(String(nota.prefix(40))) }
                    l.append(.objeto(o)); d["hist"] = .lista(l)
                    if f == hoy { d["saldo"] = .numero(s); d["desde"] = .texto(hoy); d["desdeT"] = .entero(Int64(Date().timeIntervalSince1970 * 1000)) }
                }
                saldo = ""; nota = ""
            } label: { Label(L("dp_anotar"), systemImage: "plus") }.disabled(Plata.leer(saldo) <= 0)
        }
    }
}

private struct PlanSeccion: View {
    let x: Deuda
    @State private var importar = false
    @State private var aviso: String?
    @State private var monto = ""
    @State private var ea = ""
    @State private var n = ""
    @State private var primera = Date()
    @State private var seguro = ""
    var body: some View {
        let pl = PlanPagos.plan(x.d), hoy = Fecha.iso()
        if !pl.isEmpty {
            let k = pl.filter { $0.f <= hoy }.count, sig = pl.first { $0.f > hoy }
            Section {
                fila(L("dp_cuotas_k"), L("dp_k_de", k, pl.count)); fila(L("dp_proxima"), sig.map { Plata.texto($0.pago) + " · " + $0.f } ?? "—")
                fila(L("dp_saldo_plan"), Plata.texto(k > 0 ? pl[k - 1].saldo : pl[0].saldo + pl[0].cap)); fila(L("dp_int_total"), Plata.texto(pl.reduce(0) { $0 + $1.int }))
                Button { usar(pl) } label: { Label(L("dp_usar"), systemImage: "checkmark") }
                Button(role: .destructive) { PlanPagos.cambiar(x.id) { $0.removeValue(forKey: "plan") } } label: { Label(L("dp_quitar"), systemImage: "trash") }
            }
            Section(L("dp_tab_plan")) {
                ForEach(Array(pl.enumerated()), id: \.offset) { i, y in FilaCuota(id: x.id, i: i, y: y, hecha: y.f <= hoy) }
            }
        }
        Section(L(pl.isEmpty ? "dp_tener" : "dp_otro")) {
            Button { importar = true } label: { Label(L("dp_subir"), systemImage: "doc.richtext") }
            if let aviso { Text(aviso).font(.footnote).foregroundStyle(Tema.tintaSuave) }
        }
        .fileImporter(isPresented: $importar, allowedContentTypes: [.pdf]) { r in
            guard case .success(let url) = r else { return }
            let acceso = url.startAccessingSecurityScopedResource(); defer { if acceso { url.stopAccessingSecurityScopedResource() } }
            let texto = PDFDocument(url: url)?.string ?? ""
            let l = PlanPagos.deTexto(texto.components(separatedBy: .newlines))
            if l.count < 2 { aviso = L("dp_no_lei") } else { PlanPagos.cambiar(x.id) { $0["plan"] = PlanPagos.valor(l) }; aviso = L("dp_leido", l.count) }
        }
        Section(L("dp_o_gen")) {
            CampoPlata(titulo: L("dp_monto"), texto: $monto)
            TextField(L("dp_ea"), text: $ea).keyboardType(.decimalPad)
            TextField(L("dp_n"), text: $n).keyboardType(.numberPad)
            DatePicker(L("dp_primera"), selection: $primera, displayedComponents: .date)
            CampoPlata(titulo: L("dp_seg"), texto: $seguro)
            Button { let m = Plata.leer(monto), t = Double(ea.replacingOccurrences(of: ",", with: ".")) ?? 0, c = min(480, Int(n) ?? 0); guard m > 0, c > 0 else { aviso = L("dp_faltan_datos"); return }
                PlanPagos.cambiar(x.id) { $0["plan"] = PlanPagos.valor(PlanPagos.generar(monto: m, ea: t, n: c, primera: primera, seguro: Plata.leer(seguro))) }; aviso = L("dp_generado", c)
            } label: { Label(L("dp_generar"), systemImage: "plus") }
        }
        .onAppear { if monto.isEmpty, let p = x.d["prestado"]?.numero, p > 0 { monto = String(Int(p)) }; if ea.isEmpty, x.tasa > 0 { ea = String(x.tasa) }; if n.isEmpty, let c = x.d.i("cuotas"), c > 0 { n = "\(c)" } }
    }
    private func fila(_ t: String, _ v: String) -> some View { HStack { Text(t).foregroundStyle(Tema.tintaSuave); Spacer(); Text(v).monospacedDigit().fontWeight(.semibold) } }
    private func usar(_ pl: [CuotaPlan]) {
        let hoy = Fecha.iso(), k = pl.filter { $0.f <= hoy }.count, ahora = Int64(Date().timeIntervalSince1970 * 1000)
        PlanPagos.cambiar(x.id) { d in
            d["cuotas"] = .entero(Int64(pl.count)); d["prestado"] = .numero(pl[0].saldo + pl[0].cap); d["minimo"] = .numero((pl.first { $0.f > hoy } ?? pl.last!).pago)
            d["pagadas"] = .entero(Int64(k)); d["pagadasF"] = .texto(hoy); d["pagadasT"] = .entero(ahora)
            d["saldo"] = .numero(k > 0 ? pl[k - 1].saldo : pl[0].saldo + pl[0].cap); d["desde"] = .texto(hoy); d["desdeT"] = .entero(ahora)
            if d.i("pagoDia") == nil { d["pagoDia"] = .entero(Int64(Int(pl[0].f.suffix(2)) ?? 1)) }
        }
        aviso = L("dp_usado")
    }
}

/// Una cuota del plan: cada cifra se puede corregir.
private struct FilaCuota: View {
    let id: String, i: Int, y: CuotaPlan, hecha: Bool
    @State private var pago = ""
    @State private var saldo = ""
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack { Text("#\(y.n) · \(y.f)").font(.subheadline.weight(.semibold)); Spacer(); Text("\(L("dp_c_int")) \(Plata.texto(y.int))").font(.caption).foregroundStyle(Tema.tintaSuave) }
            HStack {
                Text(L("dp_c_pago")).font(.caption); TextField("", text: $pago).keyboardType(.decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                    .onSubmit { guardar("pago", pago) }.onChange(of: pago) { _, v in guardar("pago", v) }
                Text(L("dp_c_saldo")).font(.caption); TextField("", text: $saldo).keyboardType(.decimalPad).multilineTextAlignment(.trailing).monospacedDigit()
                    .onChange(of: saldo) { _, v in guardar("saldo", v) }
            }
        }
        .foregroundStyle(hecha ? Tema.tintaSuave : Tema.tinta)
        .onAppear { pago = Bolsos.numero(y.pago); saldo = Bolsos.numero(y.saldo) }
    }
    private func guardar(_ k: String, _ v: String) {
        let n = Plata.leer(v); guard n != (k == "pago" ? y.pago : y.saldo) else { return }
        PlanPagos.cambiar(id) { d in var l = PlanPagos.plan(d); guard l.indices.contains(i) else { return }; if k == "pago" { l[i].pago = n } else { l[i].saldo = n }; d["plan"] = PlanPagos.valor(l) }
    }
}
