import SwiftUI

/// Topes del mes (fase 2, Preparación), igual que la web (71b-topes.js) y Android: lo que recibes, la proyección de
/// cada bolsillo y su tope, que se escribe aquí mismo; arriba, lo que queda por asignar y cómo cerraría el mes.
struct TopesPlanVista: View {
    @Environment(Almacen.self) private var a
    @State private var ajustar = false
    var body: some View {
        let _ = a.version
        let r = TopesPlan.de()
        let sinTope = r.filas.filter { $0.tope <= 0 }.count, pasan = r.filas.filter(\.pasa).count
        let cuadra = abs(r.queda) < max(1000, r.recibes * 0.005)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Hoja { CintaFasesVista(fase: 1) }
                Hoja {
                    LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible())], spacing: 8) {
                        caja(L("tpl_recibes"), r.recibes, r.metaIng > 0 ? L("tpl_recibes_meta") : r.promIng > 0 ? L("tpl_recibes_prom", r.meses) : L("tpl_recibes_va"))
                        caja(L("tpl_topes"), r.topes, L("tpl_con_tope", r.filas.count - sinTope) + (sinTope > 0 ? " · " + L("tpl_sin_tope", sinTope) : ""))
                        caja(L("tpl_metas"), r.metas, L("tpl_metas_sub"))
                        caja(L("tpl_queda"), r.queda, L(cuadra ? "tpl_cuadra" : r.queda < 0 ? "tpl_pasado" : "tpl_destino"), rojo: r.queda < 0)
                    }
                    Text(L("tpl_proy", r.dia, r.diasMes, Plata.texto(r.proyGastos.rounded()), Plata.texto(r.libre.rounded()))).font(.subheadline)
                    if pasan > 0 { Text(L("tpl_pasan", pasan)).font(.subheadline).foregroundStyle(Tema.burdeos) }
                    if r.exceso > 0 {
                        aviso(L("tpl_aviso", Plata.texto(r.exceso.rounded()), r.pesados.map { (x: TopesPlan.Fila) -> String in "\(TipoMov.gas.nombreCat(x.c)) (\(Plata.texto(x.tope)))" }.joined(separator: ", ")))
                    }
                    Button { ajustar = true } label: { Label(L("tpl_sugerir"), systemImage: "scalemass") }.buttonStyle(.bordered).tint(Tema.burdeos)
                }
                // Las primas y demás ingresos extraordinarios: aparte del sueldo, con una idea de reparto
                if r.extraMes > 0 {
                    Hoja {
                        Text(L("tpl_extra_t")).font(.headline)
                        Text(L("tpl_extra_d", Plata.texto(r.extraMes))).font(.subheadline)
                        Text(L("tpl_extra_sug", Plata.texto((r.extraMes * 0.5).rounded()), Plata.texto((r.extraMes * 0.3).rounded()), Plata.texto((r.extraMes * 0.2).rounded())))
                            .font(.footnote).foregroundStyle(Tema.tintaSuave)
                    }
                } else if r.posibleExtra > 0 {
                    Hoja { aviso(L("tpl_extra_hint", Plata.texto(r.posibleExtra))) }
                }
                SistemaRepartoHoja(r: r)
                let ing = r.ingresos.filter { $0.meta > 0 || $0.prom > 0 || $0.va > 0 }
                if !ing.isEmpty {
                    Hoja {
                        Text(L("tpl_lo_recibes")).font(.headline)
                        ForEach(Array(ing.enumerated()), id: \.element.c) { i, x in
                            if i > 0 { Divider() }
                            Text(TipoMov.ing.nombreCat(x.c)).font(.subheadline.weight(.semibold))
                            HStack(alignment: .bottom, spacing: 8) {
                                dato(L("tpl_promedio"), x.prom); dato(L("tpl_este_mes"), x.va)
                                CampoTopePlan(titulo: L("tpl_esperas"), valor: x.meta, sugerido: x.prom) { Bolsos.ponerTope("ing:" + x.c, $0) }
                            }
                        }
                    }
                }
                Hoja {
                    Text(L("tpl_bolsillos")).font(.headline)
                    Text(L("tpl_ayuda")).font(.footnote).foregroundStyle(Tema.tintaSuave)
                    if r.filas.isEmpty { Text(L("tpl_vacio")).font(.subheadline) }
                    ForEach(Array(r.filas.enumerated()), id: \.element.id) { i, x in
                        if i > 0 { Divider() }
                        Text(TipoMov.gas.nombreCat(x.c)).font(.subheadline.weight(.semibold))
                        HStack(alignment: .top, spacing: 8) {
                            dato(L("tpl_promedio"), x.prom); dato(L("tpl_llevas"), x.va); dato(L("tpl_proyeccion"), x.proy, pasa: x.pasa)
                        }
                        CampoTopePlan(titulo: L("tpl_tope"), valor: x.tope, sugerido: x.proy) { Bolsos.ponerTope("gas:" + x.c, $0) }
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo)
        .navigationTitle(L("tpl_titulo"))
        .sheet(isPresented: $ajustar) { AjustarGastosHoja() }
    }
    private func aviso(_ t: String) -> some View {
        HStack(alignment: .top, spacing: 8) {
            Image(systemName: "info.circle").foregroundStyle(Tema.burdeos)
            Text(t).font(.subheadline).fixedSize(horizontal: false, vertical: true)
        }
        .padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.oroSuave.opacity(0.35), in: RoundedRectangle(cornerRadius: 12))
    }
    private func caja(_ t: String, _ v: Double, _ s: String, rojo: Bool = false) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(t).font(.caption).foregroundStyle(Tema.tintaSuave)
            Text(Plata.texto(v.rounded())).font(.headline.monospacedDigit()).foregroundStyle(rojo ? Tema.burdeos : Tema.tinta)
            Text(s).font(.caption2).foregroundStyle(Tema.tintaSuave)
        }
        .frame(maxWidth: .infinity, alignment: .leading).padding(10).background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 12))
    }
    private func dato(_ t: String, _ v: Double, pasa: Bool = false) -> some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(t).font(.caption2).foregroundStyle(Tema.tintaSuave)
            Text((pasa ? "▲ " : "") + Plata.texto(v.rounded())).font(.subheadline.monospacedDigit().weight(pasa ? .bold : .regular)).foregroundStyle(pasa ? Tema.burdeos : Tema.tinta)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Un monto que se guarda al salir del campo (el tope de un bolsillo o lo que se espera recibir).
private struct CampoTopePlan: View {
    let titulo: String, valor: Double, sugerido: Double, guardar: (Double) -> Void
    @State private var texto = ""
    @FocusState private var editando: Bool
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(titulo).font(.caption2).foregroundStyle(Tema.tintaSuave)
            TextField(sugerido > 0 ? Bolsos.numero(sugerido) : titulo, text: $texto).keyboardType(.decimalPad).font(.body.monospacedDigit())
                .padding(.horizontal, 10).frame(minHeight: 40)
                .background(Tema.hoja2, in: RoundedRectangle(cornerRadius: 10)).overlay(RoundedRectangle(cornerRadius: 10).stroke(Tema.linea))
                .focused($editando)
                .onChange(of: editando) { _, e in if !e { let n = Plata.leer(texto); if n != valor { guardar(n) } } }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onAppear { texto = valor > 0 ? Bolsos.numero(valor) : "" }
        .onChange(of: valor) { _, v in if !editando { texto = v > 0 ? Bolsos.numero(v) : "" } }
    }
}


/// Tu sistema de reparto: los cinco sistemas, el sugerido según tu situación, lo que va a cada mochila y tus dos números (colchón y libertad)
struct SistemaRepartoHoja: View {
    @Environment(Almacen.self) private var a
    let r: TopesPlan.Resultado
    @State private var aviso: String?
    var body: some View {
        let _ = a.version
        let verdes = r.filas.filter { Mochilas.de($0.c) == "verde" }, amarillas = r.filas.filter { Mochilas.de($0.c) != "verde" }
        let verde = verdes.reduce(0.0) { $0 + $1.proy }, amarilla = amarillas.reduce(0.0) { $0 + $1.proy }
        let salud = SaludFin.de(a, anio: nil)
        // El colchón que de verdad tienes: tu fondo de emergencia y el efectivo de tus cuentas, en meses de gastos necesarios (igual que la web)
        let fijosMes = (salud.det?.fijos ?? 0) / max(1, salud.det?.meses ?? 1)
        let fondo = fijosMes > 0 ? (salud.fondoReal + salud.efectivo) / fijosMes : 0
        let malas = Deudas.hoy(Libro.todos()).filter { $0.actual > 0 && !$0.deuda.buena }
        let sug = SistemaReparto.sugerido(recibes: r.recibes, proyGastos: r.proyGastos, verde: verde, fondoMeses: fondo.isFinite ? fondo : 0, deudasMalas: malas.count, deudaCara: malas.contains { $0.deuda.tasa >= 20 })
        let elegido = SistemaReparto.de(Fin.shared.valor(SistemaReparto.clave)) ?? SistemaReparto.de(sug.0)!
        let ym = String(Fecha.iso().prefix(7))
        let futuro = max(r.metas, Libro.todos().filter { $0.0.hasPrefix(ym) && ["aho", "inv", "gen"].contains($0.1.t) && !$0.1.virtual }.reduce(0.0) { $0 + $1.1.m })
        let porque: String = {
            switch sug.1 { case "deficit": return L("sr_porque_deficit"); case "cara": return L("sr_porque_cara"); case "fondo": return L("sr_porque_fondo", String(format: "%.1f", sug.2))
            case "fijos": return L("sr_porque_fijos"); case "deudas": return L("sr_porque_deudas"); case "libre": return L("sr_porque_libre"); default: return L("sr_porque_acel") }
        }()
        Hoja {
            HStack { Text(L("sr_t")).font(.headline); Spacer(); if r.recibes > 0 { Text(L("sr_de", Plata.texto(r.recibes.rounded()))).font(.caption).foregroundStyle(Tema.tintaSuave) } }
            Text(L("sr_sugiero", L("sr_" + sug.0) + " " + SistemaReparto.de(sug.0)!.reparto, porque)).font(.footnote).foregroundStyle(Tema.tintaSuave)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(SistemaReparto.todos) { x in
                        let sel = x.k == elegido.k
                        Button { Fin.shared.guardar(SistemaReparto.clave, x.k) } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                GeometryReader { g in HStack(spacing: 2) {
                                    Tema.ok.frame(width: max(0, g.size.width - 4) * x.verde); Tema.oro.frame(width: max(0, g.size.width - 4) * x.amarilla); Tema.burdeos.frame(width: max(0, g.size.width - 4) * x.roja) } }
                                    .frame(height: 8).clipShape(RoundedRectangle(cornerRadius: 4))
                                Text(L("sr_" + x.k)).font(.subheadline.weight(.semibold))
                                Text(x.reparto).font(.caption2.monospacedDigit()).foregroundStyle(Tema.tintaSuave)
                                if x.k == sug.0 { Text(L("sr_sugerido")).font(.caption2.weight(.semibold)).padding(.horizontal, 6).padding(.vertical, 1).background(Tema.oroSuave, in: Capsule()) }
                            }
                            .padding(10).frame(width: 110, alignment: .leading)
                            .background(sel ? Tema.burdeosSuave : Tema.hoja, in: RoundedRectangle(cornerRadius: 14))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(sel ? Tema.burdeos : Tema.linea, lineWidth: sel ? 2 : 1))
                        }
                        .buttonStyle(.plain).accessibilityAddTraits(sel ? .isSelected : [])
                    }
                }
            }
            Text(L("sr_" + elegido.k + "_d")).font(.subheadline)
            if r.recibes > 0 {
                fila(L("sr_verde"), Tema.ok, elegido.verde, verde, roja: false)
                fila(L("sr_amarilla"), Tema.oro, elegido.amarilla, amarilla, roja: false)
                fila(L("sr_roja"), Tema.burdeos, elegido.roja, futuro, roja: true)
            }
            let gastoMes = max(r.proyGastos, verde + amarilla)
            if gastoMes > 0 {
                HStack(spacing: 8) {
                    numero(L("sr_colchon"), verde * 6, L("sr_colchon_d")); numero(L("sr_numero"), gastoMes * 300, L("sr_numero_d"))
                }
            }
            if r.recibes > 0 {
                Button {
                    var t = SistemaReparto.repartir(r.recibes * elegido.verde, verdes.map { ($0.c, max($0.proy, $0.prom)) })
                    t.merge(SistemaReparto.repartir(r.recibes * elegido.amarilla, amarillas.map { ($0.c, max($0.proy, $0.prom)) })) { a, _ in a }
                    Bolsos.ponerTopes(t); aviso = L("sr_repartidos", L("sr_" + elegido.k) + " " + elegido.reparto)
                } label: { Label(L("sr_repartir"), systemImage: "scalemass") }.buttonStyle(.borderedProminent).tint(Tema.burdeos).foregroundStyle(Tema.sobreColor)
                if let aviso { Text(aviso).font(.caption).foregroundStyle(Tema.ok) }
            }
        }
    }
    private func fila(_ t: String, _ c: Color, _ ideal: Double, _ va: Double, roja: Bool) -> some View {
        let mal = roja ? va < ideal * r.recibes - 1000 : va > ideal * r.recibes + 1000
        return HStack(spacing: 10) {
            VStack(alignment: .leading, spacing: 3) {
                Text(t).font(.caption)
                ProgressView(value: min(1, max(0, va / r.recibes))).tint(c)
            }
            VStack(alignment: .trailing, spacing: 1) {
                Text(Plata.texto((ideal * r.recibes).rounded())).font(.subheadline.weight(.semibold).monospacedDigit())
                Text(L(roja ? "sr_llevas" : "sr_proyectas", Plata.texto(va.rounded()))).font(.caption2).foregroundStyle(mal ? Tema.burdeos : Tema.ok)
            }
        }
    }
    private func numero(_ t: String, _ v: Double, _ d: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(t).font(.caption2).foregroundStyle(Tema.tintaSuave)
            Text(Plata.texto(v.rounded())).font(.subheadline.weight(.semibold).monospacedDigit())
            Text(d).font(.caption2).foregroundStyle(Tema.tintaSuave)
        }
        .padding(10).frame(maxWidth: .infinity, alignment: .leading).background(Tema.linea.opacity(0.3), in: RoundedRectangle(cornerRadius: 12))
    }
}
