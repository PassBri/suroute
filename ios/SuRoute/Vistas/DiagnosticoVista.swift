import SwiftUI

/// Las fichas de los indicadores y el diagnóstico de salud financiera (igual que Android y la web).
/// Se ponen dentro de la lista de Salud financiera (SaludFinVista).
private typealias D = DiagnosticoFin

private func colorNivel(_ i: Int) -> Color { [Tema.ok, Color(red: 0.37, green: 0.61, blue: 0.43), Color(red: 0.72, green: 0.47, blue: 0.12), Tema.burdeos][min(max(i, 0), 3)] }
private func colorEst(_ e: SaludFin.Estado) -> Color { e == .ok ? Tema.ok : e == .medio ? Tema.oro : e == .bajo ? Tema.burdeos : Tema.tintaSuave }

/// Un indicador que se abre para mostrar qué es, para qué sirve, su fórmula con tus cifras y su rúbrica.
struct IndicadorFichaVista: View {
    let i: SaludFin.Indicador; let r: SaludFin.Resultado
    var body: some View {
        DisclosureGroup {
            if let f = D.ficha(i.clave) {
                VStack(alignment: .leading, spacing: 8) {
                    (Text(D.ui("fQue") + " ").bold() + Text(f["que"] as? String ?? "")).font(.subheadline)
                    (Text(D.ui("fPara") + " ").bold() + Text(f["para"] as? String ?? "")).font(.subheadline)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(D.ui("fFormula").uppercased()).font(.caption2).foregroundStyle(Tema.tintaSuave)
                        Text(f["formula"] as? String ?? "").font(.subheadline)
                        if let c = calc() {
                            Text(D.ui("fCifras").uppercased()).font(.caption2).foregroundStyle(Tema.tintaSuave).padding(.top, 4)
                            Text("\(c) = \(SaludFin.valor(i))").font(.subheadline.weight(.medium))
                        }
                    }
                    .padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 12))
                    let rub = f["rub"] as? [[String]] ?? []
                    if !rub.isEmpty { Text(D.ui("fRubrica").uppercased()).font(.caption2).foregroundStyle(Tema.tintaSuave) }
                    ForEach(rub, id: \.self) { fila in
                        let e: SaludFin.Estado = fila.first == "ok" ? .ok : fila.first == "medio" ? .medio : .bajo, aqui = e == i.estado
                        VStack(alignment: .leading, spacing: 3) {
                            HStack {
                                Text(D.s("estados", fila.first ?? "")).font(.caption.weight(.semibold)).foregroundStyle(colorEst(e))
                                Text(fila.count > 1 ? fila[1] : "").font(.caption.weight(.semibold))
                                Spacer()
                                if aqui { Text(D.ui("estasAqui")).font(.caption2.weight(.semibold)).padding(.horizontal, 8).padding(.vertical, 2).background(Tema.burdeos, in: Capsule()).foregroundStyle(Tema.sobreColor) }
                            }
                            Text(fila.last ?? "").font(.caption).foregroundStyle(aqui ? Tema.tinta : Tema.tintaSuave)
                        }
                        .padding(8).frame(maxWidth: .infinity, alignment: .leading)
                        .background(aqui ? Tema.oroSuave : .clear, in: RoundedRectangle(cornerRadius: 10))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(aqui ? Tema.oro : Tema.linea))
                    }
                    if let n = f["nota"] as? String { Text(n).font(.caption).foregroundStyle(Tema.tintaSuave) }
                }
                .padding(.vertical, 4)
            }
        } label: {
            HStack {
                Image(systemName: i.estado == .ok ? "checkmark.circle.fill" : i.estado == .medio ? "exclamationmark.circle.fill" : "xmark.circle.fill").foregroundStyle(colorEst(i.estado))
                Text(L("cu_ind_" + i.clave)).font(.subheadline)
                Spacer()
                Text(SaludFin.valor(i)).font(.subheadline.monospacedDigit().weight(.semibold))
            }
            .accessibilityElement(children: .combine)
        }
    }
    private func calc() -> String? {
        guard let d = r.det else { return nil }
        func m(_ v: Double) -> String { Plata.texto(v / max(1, d.meses)) }
        let fondo = r.indicadores.first { $0.clave == "fondo" }?.valor
        switch i.clave {
        case "flujo": return "(\(m(r.ing)) − \(m(r.egresos))) ÷ \(m(r.ing))"
        case "liquidez": return "\(m(r.ing)) ÷ \(m(r.egresos))"
        case "ahorro": return "\(m(d.aho)) ÷ \(m(r.ing))"
        case "construye": return "(\(m(d.aho)) + \(m(d.inv))) ÷ \(m(r.ing))"
        case "gasto": return "\(m(d.gas)) ÷ \(m(r.ing))"
        case "dti": return "\(Plata.texto(d.deudaMes)) ÷ \(m(r.ing))"
        case "fondo": return fondo.map { "\(Plata.texto($0 * d.fijos / max(1, d.meses))) ÷ \(m(d.fijos))" }
        case "endeuda": return r.activos > 0 ? "\(Plata.texto(r.pasivos)) ÷ \(Plata.texto(r.activos))" : nil
        case "pasivos": return "\(m(d.pasivoIng)) ÷ \(m(r.ing))"
        case "libertad": return "\(m(d.pasivoIng)) ÷ \(m(d.gas))"
        case "netoing": return "(\(Plata.texto(r.activos)) − \(Plata.texto(r.pasivos))) ÷ (\(m(r.ing)) × 12)"
        default: return nil
        }
    }
}

/// El diagnóstico completo, en secciones de la lista.
struct DiagnosticoSecciones: View {
    @Environment(Almacen.self) private var almacen
    let d: DiagnosticoFin.Resultado; let r: SaludFin.Resultado
    @State private var abiertas: Set<String> = []
    private var niveles: [String] { D.lista("niveles") }
    private func nivel(_ i: Int) -> String { niveles.indices.contains(i) ? niveles[i] : "" }

    var body: some View {
        Section {
            // Un solo número grande en la pantalla (el Índice SuRoute, arriba); aquí se nombra y se explica por qué la rúbrica es otro
            VStack(alignment: .leading, spacing: 8) {
                Text(SaludFin.fraseIsf(r) + d.resumen).font(.subheadline)
                if let dos = SaludFin.dosNumeros(r) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(IndLibro.t("dosNumT")).font(.caption.weight(.semibold))
                        Text(dos).font(.caption).foregroundStyle(Tema.tintaSuave)
                    }.padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 10))
                }
            }
            .padding(.vertical, 4)
        } header: { Text(D.ui("titulo")) } footer: { Text(D.ui("subtitulo")) }

        Section(D.ui("hDims")) {
            ForEach(d.dims) { x in
                VStack(alignment: .leading, spacing: 4) {
                    HStack { Text(x.t).font(.subheadline.weight(.medium)); Spacer(); Text(nivel(x.idx)).font(.caption.weight(.semibold)).foregroundStyle(colorNivel(x.idx)) }
                    ProgressView(value: Double(x.p), total: 100).tint(colorNivel(x.idx))
                    Text("\(x.p) / 100").font(.caption2).foregroundStyle(Tema.tintaSuave)
                }
            }
        }
        Section { ForEach(d.dims) { x in
            DisclosureGroup(isExpanded: Binding(get: { abiertas.contains(x.k) }, set: { if $0 { abiertas.insert(x.k) } else { abiertas.remove(x.k) } })) {
                ForEach(Array(x.desc.enumerated()), id: \.offset) { i, t in
                    if i != x.idx { VStack(alignment: .leading, spacing: 2) { Text(nivel(i)).font(.caption.weight(.semibold)).foregroundStyle(colorNivel(i)); Text(t).font(.caption).foregroundStyle(Tema.tintaSuave) } }
                }
            } label: {
                VStack(alignment: .leading, spacing: 4) {
                    Text(x.t).font(.subheadline.weight(.semibold)); Text(x.q).font(.caption).foregroundStyle(Tema.tintaSuave)
                    VStack(alignment: .leading, spacing: 2) {
                        HStack { Text(nivel(x.idx)).font(.caption.weight(.semibold)).foregroundStyle(colorNivel(x.idx)); Spacer()
                            Text(D.ui("estasAqui")).font(.caption2.weight(.semibold)).padding(.horizontal, 8).padding(.vertical, 2).background(Tema.burdeos, in: Capsule()).foregroundStyle(Tema.sobreColor) }
                        Text(x.desc.indices.contains(x.idx) ? x.desc[x.idx] : "").font(.caption)
                    }
                    .padding(8).background(Tema.oroSuave, in: RoundedRectangle(cornerRadius: 10))
                }
            }
        } } header: { Text(D.ui("hRubrica")) } footer: { Text(D.ui("ayudaRubrica")) }

        Section { ForEach(d.etapas) { e in
            HStack(spacing: 10) {
                ZStack { Circle().fill(e.hecha ? Tema.ok : e.ahora ? Tema.burdeos : Tema.linea)
                    if e.hecha { Image(systemName: "checkmark").font(.caption.bold()).foregroundStyle(.white) } else { Text("\(e.n + 1)").font(.caption.bold()).foregroundStyle(e.ahora ? Tema.sobreColor : Tema.tintaSuave) } }
                    .frame(width: 26, height: 26)
                VStack(alignment: .leading) { Text(e.t).font(.subheadline.weight(.medium)); Text(e.a).font(.caption).foregroundStyle(Tema.tintaSuave) }
                Spacer()
                if e.ahora { Text(D.ui("estasAqui")).font(.caption2.weight(.semibold)).foregroundStyle(Tema.burdeos) }
                else if e.sugerida { Text(D.ui("etapaSegun")).font(.caption2).foregroundStyle(Tema.tintaSuave) }
            }
            .contentShape(Rectangle())
            // Cada campamento se toca para decir «aquí voy yo»: la que elija la persona manda
            .onTapGesture { Fin.shared.guardar(DiagnosticoFin.claveEtapa, String(e.n)) }
            .accessibilityAddTraits(e.ahora ? [.isButton, .isSelected] : .isButton)
            .listRowBackground(e.ahora ? Tema.oroSuave : nil)
        }
            if let el = DiagnosticoFin.etapaElegida() {
                let sug = d.etapas.first(where: \.sugerida)?.n ?? el
                HStack {
                    Text(D.ui("etapaEligio").replacingOccurrences(of: "{n}", with: "\(el + 1)").replacingOccurrences(of: "{x}", with: D.ui("etapaCampN").replacingOccurrences(of: "{n}", with: "\(sug + 1)")))
                        .font(.caption).foregroundStyle(Tema.tintaSuave)
                    Spacer(minLength: 4)
                    Button(D.ui("etapaUsar")) { Fin.shared.guardar(DiagnosticoFin.claveEtapa, "") }.font(.caption.weight(.semibold)).buttonStyle(.bordered)
                }
            }
        } header: { Text(D.ui("hEtapa")) } footer: { Text(D.ui("ayudaEtapa") + " " + D.ui("etapaToca")) }

        Section(D.ui("hPorDim")) {
            ForEach(Array(d.porDim.enumerated()), id: \.offset) { _, x in (Text(x.0 + " ").bold() + Text(x.1)).font(.subheadline) }
            if !d.fortalezas.isEmpty { VStack(alignment: .leading, spacing: 3) { Text(D.ui("hBien")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.ok)
                ForEach(d.fortalezas, id: \.self) { k in if let i = r.indicadores.first(where: { $0.clave == k }) { Text("• " + L("cu_ind_" + k) + ": " + SaludFin.valor(i)).font(.caption) } } } }
            if !d.alertas.isEmpty { VStack(alignment: .leading, spacing: 3) { Text(D.ui("hAlertas")).font(.subheadline.weight(.semibold)).foregroundStyle(Tema.burdeos)
                ForEach(d.alertas, id: \.self) { Text("• " + $0).font(.caption) } } }
        }

        Section { ForEach(d.mochilas) { m in
            VStack(alignment: .leading, spacing: 4) {
                HStack { Text(m.nombre).font(.subheadline); Spacer(); Image(systemName: m.ok ? "checkmark.circle.fill" : "exclamationmark.circle.fill").foregroundStyle(m.ok ? Tema.ok : Tema.oro) }
                ProgressView(value: min(1, m.v)).tint(m.k == "verde" ? Tema.ok : m.k == "amarilla" ? Tema.oro : Tema.burdeos)
                Text(m.txt).font(.caption).foregroundStyle(Tema.tintaSuave)
            }
        } } header: { Text(D.ui("hMochilas")) } footer: { Text(D.ui("ayudaMochilas")) }

        if !d.cats.isEmpty { Section { ForEach(d.cats) { c in
            VStack(alignment: .leading, spacing: 3) {
                HStack { Text(c.nombre).font(.subheadline.weight(.medium)); Spacer(); Text("\(Plata.texto(c.mes)) · \(D.P(c.pctIng))").font(.caption.monospacedDigit()) }
                Text(c.txt + (c.tope.map { "  (" + D.llenar(D.ui("tope"), ["v": D.P($0)]) + ")" } ?? "")).font(.caption).foregroundStyle(c.alto ? Tema.burdeos : Tema.tintaSuave)
            }
        } } header: { Text(D.ui("hCats")) } footer: { Text(D.ui("ayudaCats")) } }

        Section(D.ui("hTendencia")) {
            if let t = d.tendencia {
                HStack { ForEach(t) { x in VStack(alignment: .leading, spacing: 2) { Text(x.nombre).font(.caption2).foregroundStyle(Tema.tintaSuave)
                    Text(x.v.map { ($0 >= 0 ? "+" : "−") + D.P(abs($0)) } ?? "—").font(.headline).foregroundStyle(x.v.map { ($0 >= 0) == x.subeBien ? Tema.ok : Tema.burdeos } ?? Tema.tinta) }.frame(maxWidth: .infinity, alignment: .leading) } }
                Text(D.ui("tendSub")).font(.caption2).foregroundStyle(Tema.tintaSuave)
            } else { Text(D.ui("tendFalta")).font(.caption).foregroundStyle(Tema.tintaSuave) }
            if !d.estabilidad.isEmpty { Text(d.estabilidad).font(.subheadline) }
        }

        Section { ForEach(d.estres) { e in
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: e.estado == .ok ? "checkmark.circle.fill" : e.estado == .medio ? "exclamationmark.circle.fill" : "xmark.circle.fill").foregroundStyle(colorEst(e.estado))
                VStack(alignment: .leading, spacing: 2) { Text(e.titulo).font(.subheadline.weight(.medium)); Text(e.txt).font(.caption).foregroundStyle(Tema.tintaSuave) }
            }
        } } header: { Text(D.ui("hEstres")) } footer: { Text(D.ui("ayudaEstres")) }

        if let di = d.deudas { Section {
            HStack { VStack(alignment: .leading) { Text(D.ui("deudaTotal")).font(.caption2).foregroundStyle(Tema.tintaSuave); Text(Plata.texto(di.total)).font(.headline) }; Spacer()
                VStack(alignment: .trailing) { Text(D.ui("deudaInt")).font(.caption2).foregroundStyle(Tema.tintaSuave); Text(Plata.texto(di.intMes)).font(.headline) } }
            ForEach(di.filas) { f in VStack(alignment: .leading, spacing: 2) {
                HStack { Text(f.nombre).font(.subheadline.weight(.medium)); Spacer(); Text(D.ui(f.buena ? "buena" : "consumo")).font(.caption2).foregroundStyle(Tema.tintaSuave) }
                Text("\(D.ui("colDebes")): \(Plata.texto(f.saldo)) · \(D.ui("colTasa")): \(f.tasa > 0 ? D.N1(f.tasa) + " %" : D.ui("sinDato"))").font(.caption)
                Text("\(D.ui("colCuota")): \(f.cuota > 0 ? Plata.texto(f.cuota) : "—") · \(D.ui("colIntMes")): \(f.tasa > 0 ? Plata.texto(f.intMes) : "—") · \(D.ui("colLibre")): \(f.libreEn ?? "—")").font(.caption).foregroundStyle(Tema.tintaSuave)
            } }
        } header: { Text(D.ui("hDeudas")) } footer: { Text(di.nota) } }

        if !d.metas.isEmpty { Section { ForEach(d.metas) { m in
            HStack { VStack(alignment: .leading) { Text(m.nombre).font(.subheadline.weight(.medium)); Text(m.estado).font(.caption).foregroundStyle(Tema.tintaSuave) }; Spacer()
                VStack(alignment: .trailing) { Text(D.P(m.avance)).font(.subheadline.monospacedDigit()); Text(m.aporte).font(.caption2).foregroundStyle(Tema.tintaSuave) } }
        } } header: { Text(D.ui("hMetas")) } footer: { Text(d.metasNota) } }

        // Los escalones salen de la rúbrica: por dimensión, de la más débil a la más fuerte (igual que la web y Android)
        let niveles = D.lista("niveles")
        ForEach(Array(d.escGrupos.enumerated()), id: \.offset) { n, g in
            Section { if g.pasos.isEmpty { Text(D.ui("yaSolida")).font(.caption).foregroundStyle(Tema.ok) }
                ForEach(Array(g.pasos.enumerated()), id: \.offset) { j, paso in
                    if j == 0 { Text(D.ui("paraLlegar").replacingOccurrences(of: "{n}", with: paso.0 < niveles.count ? niveles[paso.0] : "")).font(.caption.weight(.semibold)).foregroundStyle(Tema.burdeos)
                        ForEach(paso.1) { EscalonFila(e: $0) } }
                    else { DisclosureGroup(D.ui("despues").replacingOccurrences(of: "{n}", with: paso.0 < niveles.count ? niveles[paso.0] : "")) { ForEach(paso.1) { EscalonFila(e: $0) } }.font(.caption) }
                }
            } header: { VStack(alignment: .leading, spacing: 2) { if n == 0 { Text(D.ui("hRubEsc")) }
                HStack { Text(g.t); Spacer(); Text("\(g.idx < niveles.count ? niveles[g.idx] : "") · \(g.p)").monospacedDigit() } } }
              footer: { if n == 0 { Text(d.rubAyuda) } }
        }
        if !d.cumbre.isEmpty { Section { ForEach(d.cumbre) { EscalonFila(e: $0) } } header: { Text(D.ui("cumbreT")) } footer: { Text(d.cumbreAyuda) } }

        // Plan de acción interactivo y ordenado como la rúbrica (igual que la web y Android): por dimensión, de la más débil a la más fuerte;
        // cada paso se marca al hacerlo y el compromiso se acepta con un toque (fin#planpasos)
        let _ = almacen.version
        let pp = PlanPasos.leer()
        let conHz = d.plan.flatMap { hz in hz.1.map { (hz.0, $0) } }
        let ordenDims = d.escGrupos.map(\.k) + conHz.map { $0.1.k }.reduce(into: [String]()) { a, k in if !a.contains(k) && !d.escGrupos.contains(where: { $0.k == k }) { a.append(k) } }
        let nPasos = conHz.reduce(0) { $0 + $1.1.pasos.count }, nHechos = conHz.reduce(0) { a, x in a + x.1.pasos.indices.filter { pp.pasos(x.1.eid).contains($0) }.count }
        if nPasos > 0 { Section {
            HStack { Text(L("plan_hechos", nHechos, nPasos)).font(.subheadline.weight(.semibold)); ProgressView(value: Double(nHechos), total: Double(nPasos)).tint(Tema.ok) }
        } header: { Text(D.ui("hPlan")) } footer: { Text(L("plan_ayuda")) } }
        ForEach(ordenDims, id: \.self) { k in
            let xs = conHz.filter { $0.1.k == k }
            if !xs.isEmpty {
                let g = d.escGrupos.first { $0.k == k }
                Section { ForEach(Array(xs.enumerated()), id: \.offset) { _, x in TarjetaEstrategia(e: x.1, hz: x.0) } }
                    header: { HStack { Text(g?.t ?? xs[0].1.dim); Spacer(); if let g { Text("\(nivel(g.idx)) · \(g.p) / 100").monospacedDigit() } } }
            }
        }

        Section { Grid(alignment: .leading, horizontalSpacing: 10, verticalSpacing: 6) {
            GridRow { Text(D.ui("colDentro")); Text(D.ui("colIgual")); Text(D.ui("colPlan")) }.font(.caption2).foregroundStyle(Tema.tintaSuave)
            GridRow { Text(D.ui("hoy")).bold(); Text(Plata.texto(d.netoHoy)); Text(Plata.texto(d.netoHoy)) }.font(.caption)
            ForEach(d.escenarios) { e in GridRow { Text(e.nombre).bold(); Text(Plata.texto(e.igual)); Text(Plata.texto(e.plan)).bold().foregroundStyle(Tema.ok) }.font(.caption) }
        } } header: { Text(D.ui("hEscenarios")) } footer: { Text(D.ui("ayudaEscenarios")) }

        Section { ForEach(Array(d.compromisos.enumerated()), id: \.offset) { i, c in
            VStack(alignment: .leading, spacing: 3) {
                HStack(alignment: .top) { Text("\(i + 1).").bold(); Text(c.texto); Spacer(); Image(systemName: "square").foregroundStyle(Tema.tintaSuave) }.font(.subheadline)
                Text("\(D.ui("colFrec")): \(c.frec) · \(D.ui("colMetaC")): \(c.meta)").font(.caption2).foregroundStyle(Tema.tintaSuave)
            }
        }
            Text("\(D.ui("revision")): \(d.revision)").font(.subheadline.weight(.medium))
        } header: { Text(D.ui("hComp")) } footer: { Text(D.ui("ayudaComp")) }

        Section { Text(d.confianza).font(.caption)
            ForEach(Array(d.glosario.enumerated()), id: \.offset) { _, g in (Text(g.0 + ". ").bold() + Text(g.1)).font(.caption) }
        } header: { Text(D.ui("hGlosario")) } footer: { Text(d.metodo) }
    }
}

/** Un escalón de la rúbrica: qué pide, cómo vas y, si falta, en cuánto llegas. */
private struct EscalonFila: View {
    let e: DiagnosticoFin.Escalon
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text((e.ok ? "✓  " : "") + e.t + (e.ok ? " · " + DiagnosticoFin.ui("cumplido") : "")).font(.subheadline.weight(.semibold)).foregroundStyle(e.ok ? Tema.ok : Tema.tinta)
            Text(e.mes).font(.caption)
            if !e.cap.isEmpty { Text(e.cap).font(.caption2).foregroundStyle(Tema.tintaSuave) }
            if !e.ritmo.isEmpty { Text(e.ritmo).font(.caption2) }
            if !e.plan.isEmpty { Text(e.plan).font(.caption2).foregroundStyle(Tema.ok) }
            if !e.nota.isEmpty { Text(e.nota).font(.caption2).foregroundStyle(Tema.tintaSuave) }
        }
    }
}

/// Pasos hechos y compromisos aceptados del plan de acción: {"<estrategia>": [pasos], "c:<estrategia>": "aaaa-mm-dd"} (igual que la web y Android).
@MainActor
struct PlanPasos {
    static let clave = "fin#planpasos"
    var o: [String: Any]
    static func leer() -> PlanPasos {
        PlanPasos(o: (try? JSONSerialization.jsonObject(with: Data(Fin.shared.valor(clave).utf8))) as? [String: Any] ?? [:])
    }
    func pasos(_ id: String) -> Set<Int> { Set((o[id] as? [Any] ?? []).compactMap { ($0 as? NSNumber)?.intValue }) }
    func comp(_ id: String) -> String? { o["c:" + id] as? String }
    private static func guardar(_ o: [String: Any]) {
        let t = o.isEmpty ? "" : ((try? JSONSerialization.data(withJSONObject: o, options: [.sortedKeys])).flatMap { String(data: $0, encoding: .utf8) } ?? "")
        Fin.shared.guardar(clave, t)
    }
    func conPaso(_ id: String, _ i: Int, _ si: Bool) {
        var xs = pasos(id); if si { xs.insert(i) } else { xs.remove(i) }
        var m = o; if xs.isEmpty { m.removeValue(forKey: id) } else { m[id] = xs.sorted() }; PlanPasos.guardar(m)
    }
    func conComp(_ id: String, _ fecha: String?) { var m = o; m["c:" + id] = fecha; if fecha == nil { m.removeValue(forKey: "c:" + id) }; PlanPasos.guardar(m) }
}

/// Una estrategia del plan: sus pasos con casillas de verdad, el avance, el compromiso y el atajo a su herramienta
private struct TarjetaEstrategia: View {
    @Environment(Almacen.self) private var a
    let e: DiagnosticoFin.Estrategia
    let hz: String
    var body: some View {
        let _ = a.version
        let pp = PlanPasos.leer()
        let hechos = pp.pasos(e.eid), n = e.pasos.indices.filter { hechos.contains($0) }.count, lista = n > 0 && n == e.pasos.count
        VStack(alignment: .leading, spacing: 8) {
            HStack(alignment: .firstTextBaseline) {
                Text(e.titulo).font(.subheadline.weight(.semibold))
                Spacer()
                Text(hz).font(.caption2.weight(.semibold)).padding(.horizontal, 8).padding(.vertical, 2).background(Tema.burdeosSuave, in: Capsule())
            }
            Text(e.por).font(.subheadline)
            if !e.eid.isEmpty && !e.pasos.isEmpty {
                HStack { ProgressView(value: Double(n), total: Double(e.pasos.count)).tint(Tema.ok); Text(lista ? L("plan_hecha") : L("plan_pasos_de", n, e.pasos.count)).font(.caption2).foregroundStyle(lista ? Tema.ok : Tema.tintaSuave) }
            }
            ForEach(Array(e.pasos.enumerated()), id: \.offset) { i, p in
                let si = hechos.contains(i)
                Button { if !e.eid.isEmpty { pp.conPaso(e.eid, i, !si) } } label: {
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: si ? "checkmark.square.fill" : "square").font(.body).foregroundStyle(si ? Tema.ok : Tema.tintaSuave)
                        Text(p).font(.subheadline).strikethrough(si).foregroundStyle(si ? Tema.tintaSuave : Tema.tinta).multilineTextAlignment(.leading)
                    }
                    .frame(maxWidth: .infinity, minHeight: 32, alignment: .leading).contentShape(Rectangle())
                }
                .buttonStyle(.plain).accessibilityAddTraits(si ? .isSelected : [])
            }
            (Text(D.ui("funciona") + " ").bold() + Text(e.mide)).font(.caption)
            if !e.compromiso.isEmpty {
                (Text(D.ui("tuCompromiso") + " ").bold() + Text(e.compromiso)).font(.caption)
                if let f = pp.comp(e.eid) { Label(L("plan_comp_ok", Fecha.de(f)?.formatted(.dateTime.day().month(.abbreviated)) ?? f), systemImage: "checkmark").font(.caption.weight(.semibold)).foregroundStyle(Tema.ok) }
            }
            if !e.eid.isEmpty {
                HStack(spacing: 8) {
                    if !e.compromiso.isEmpty {
                        if pp.comp(e.eid) != nil { Button(L("plan_quitar_comp")) { pp.conComp(e.eid, nil) }.buttonStyle(.bordered) }
                        else { Button(L("plan_comprometo")) { pp.conComp(e.eid, Fecha.iso()) }.buttonStyle(.borderedProminent).tint(Tema.burdeos).foregroundStyle(Tema.sobreColor) }
                    }
                    NavigationLink {
                        switch e.k { case "gastar": TopesPlanVista(); case "deber": DeudasVista(); default: MetasFinVista() }
                    } label: { Text(L(e.k == "gastar" ? "plan_ir_topes" : e.k == "deber" ? "plan_ir_deudas" : "plan_ir_metas")) }
                    .buttonStyle(.bordered)
                }
                .font(.subheadline)
            }
            Text(D.ui("fuente") + " " + e.fuente).font(.caption2).foregroundStyle(Tema.tintaSuave)
        }
        .padding(.vertical, 4)
    }
}
