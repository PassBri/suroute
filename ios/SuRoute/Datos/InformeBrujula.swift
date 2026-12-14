import UIKit

/// Informe de la Brújula 1·9·81 en PDF (igual que Android y la web): portada en burdeos con el mapa de orientación,
/// cómo voy, Mis 9, el 9×9, cada campamento con sus 8 sub-metas, la carta del año, el control de firmas y la
/// contraportada. Los textos están en informe/<idioma>.json («bru» y «tapa»).
@MainActor
enum InformeBrujula {
    private static func b(_ k: String, _ v: [String: Any] = [:]) -> String { TapasInforme.esc(TapasInforme.grupo("bru", k, v)) }
    private static func esc(_ s: String) -> String { TapasInforme.esc(s) }
    private static let colores = ["VOL": "#8E3B26", "MAE": "#5C4A8A", "VOZ": "#2F6F7A", "VAL": "#6B5530", "EVO": "#3F7A4A", "TRA": "#6B2A1A", "CON": "#7A4A6B", "CAM": "#4A5E7A"]
    private static let anillo = [0, 1, 2, 3, 5, 6, 7, 8], reloj = [0, 1, 2, 5, 8, 7, 6, 3]

    static func pdf(_ a: Almacen, anio: Int?, resumen: Bool = false) async -> URL? {
        let br = Brujula(a, anio: anio), pf = Perfil(a)
        let cumbre = br.cumbre.map { $0.afirmacion.isEmpty ? $0.titulo : $0.afirmacion }.flatMap { $0.isEmpty ? nil : $0 } ?? pf.cumbre
        let nombres = (0..<8).map { i in br.campamentos[i].map { $0.titulo.isEmpty ? Campamento.nombre(Campamento.fijos[i]) : $0.titulo } ?? Campamento.nombre(Campamento.fijos[i]) }
        let pcts = (0..<8).map { i in br.campamentos[i].map { br.pct(a, $0) } ?? 0 }
        let pctC = Int((Double(pcts.reduce(0, +)) / 8).rounded())
        let (escritos, hechos) = br.cuenta(a)
        let anioMetas = anio ?? Fecha.anio
        let periodo = anio.map { TapasInforme.grupo("bru", "anio", ["a": $0]) } ?? TapasInforme.grupo("bru", "general")
        func barra(_ v: Int, _ c: String) -> String { "<span class=\"bar\"><i style=\"width:\(min(100, max(0, v)))%;background:\(c)\"></i></span>" }
        var sec = 0
        func h2(_ t: String) -> String { sec += 1; return "<h2><span>\(String(format: "%02d", sec))</span>\(t)</h2>" }

        // Mis 9: la cumbre al centro y los 8 campamentos con su color y su avance
        let v9 = "<div class=\"v9\">" + (0..<9).map { k -> String in
            if k == 4 {
                return "<div class=\"t9 cum\" style=\"--c:#6B2A1A\"><span class=\"t9-chip\">\(b("chip"))</span><span class=\"t9-pct\">\(pctC) %</span><div class=\"t9-pie\"><b>\(esc(cumbre))</b><span class=\"t9-bar\"><i style=\"width:\(pctC)%\"></i></span></div></div>"
            }
            let i = anillo.firstIndex(of: k)!, cod = Campamento.fijos[i], c = colores[cod] ?? "#6B2A1A"
            return "<div class=\"t9\" style=\"--c:\(c)\"><span class=\"t9-rumbo\">\(Campamento.rumbos[i])</span><span class=\"t9-pct\">\(pcts[i]) %</span><div class=\"t9-pie\"><b>\(esc(nombres[i]))</b><small>\(esc(Campamento.nombre(cod)))</small><span class=\"t9-bar\"><i style=\"width:\(pcts[i])%\"></i></span></div></div>"
        }.joined() + "</div>"
        // El 9×9: 9 bloques de 3×3
        let g9 = "<div class=\"g9\">" + (0..<9).map { bq -> String in
            "<div class=\"g9b\">" + (0..<9).map { k -> String in
                var t = "", cls = ""
                if bq == 4 && k == 4 { t = "<b>\(esc(cumbre))</b>"; cls = " cum" }
                else if bq == 4 { t = "<b>\(esc(nombres[anillo.firstIndex(of: k)!]))</b>"; cls = " cab" }
                else if k == 4 { t = "<b>\(esc(nombres[anillo.firstIndex(of: bq)!]))</b>"; cls = " cab" }
                else if let c = br.campamentos[anillo.firstIndex(of: bq)!] {
                    let p = reloj.firstIndex(of: k)!, x = br.paso(a, c, p).trimmingCharacters(in: .whitespacesAndNewlines)
                    if !x.isEmpty { t = esc(x) + (br.hecho(a, c, p) ? " ✓" : "") }
                }
                return "<div class=\"g9c\(cls)\"><span>\(t)</span></div>"
            }.joined() + "</div>"
        }.joined() + "</div>"
        // Campamentos y sub-metas
        let est = ["VACIO": (b("porEscribir"), "#5A666B", "#EEF1F2"), "INICIO": (b("porEmpezar"), "#5A666B", "#EEF1F2"),
                   "ESCRITO": (b("enCamino"), "#8A5A00", "#FBEFD8"), "HECHO": (b("ganado"), "#1E7B4A", "#E3F2E9")]
        let camps = (0..<8).map { i -> String in
            let cod = Campamento.fijos[i], col = colores[cod] ?? "#6B2A1A"
            guard let c = br.campamentos[i] else {
                return "<section class=\"camp\"><header><span class=\"rumbo\" style=\"background:\(col)\">\(Campamento.rumbos[i])</span><div><b>\(b("libreN"))</b><small>\(esc(Campamento.nombre(cod)))</small></div><span class=\"pct\">0 %</span></header><p class=\"vacio\">\(b("libre"))</p></section>"
            }
            let ganadas = (0..<8).filter { br.hecho(a, c, $0) }.count
            let mano = !a.respuesta("vision:mano:\(c.clave)").trimmingCharacters(in: .whitespaces).isEmpty
            let sub = Int((Double((0..<8).map { br.pct(a, c, $0) }.reduce(0, +)) / 8).rounded())
            let filas = (0..<8).map { p -> String in
                let t = br.paso(a, c, p).trimmingCharacters(in: .whitespacesAndNewlines), v = br.pct(a, c, p), h = br.hecho(a, c, p)
                let e = t.isEmpty ? "VACIO" : h ? "HECHO" : v > 0 ? "ESCRITO" : "INICIO", x = est[e]!
                let cuando = a.respuesta(Brujula.claveHecho(c.clave, p)).trimmingCharacters(in: .whitespaces)
                let nota = h ? (Fecha.de(cuando).map { "<small class=\"cuando\">\(b("ganadoEl", ["f": $0.formatted(date: .abbreviated, time: .omitted)]))</small>" } ?? "") : ""
                let texto: String = t.isEmpty ? "<span class=\"suave\">—</span>" : esc(t)
                let av: String = t.isEmpty ? "" : barra(v, col) + "<b>\(v) %</b>"
                let sieL = !t.isEmpty && !h ? SiEntonces.linea(a, SiEntonces.paso(c.clave, p)) : ""
                return "<tr><td class=\"num\">\(p + 1)</td><td>\(texto)\(nota)\(sieL)</td><td class=\"n\"><span class=\"pill\" style=\"color:\(x.1);background:\(x.2)\">\(x.0)</span></td><td class=\"av\">\(av)</td></tr>"
            }.joined()
            let notaMano = mano ? "<small>\(b("mano", ["n": sub]))</small>" : ""
            var h = "<section class=\"camp\"><header><span class=\"rumbo\" style=\"background:\(col)\">\(Campamento.rumbos[i])</span>"
            h += "<div><b>\(esc(nombres[i]))</b><small>\(esc(Campamento.nombre(cod))) · \(b("ganadas", ["n": ganadas]))</small></div><span class=\"pct\">\(pcts[i]) %</span></header>"
            h += "<div class=\"camp-bar\">\(barra(pcts[i], col))\(notaMano)</div>"
            h += "<table><thead><tr><th>#</th><th>\(b("subMeta"))</th><th class=\"n\">\(b("estado"))</th><th class=\"av\">\(b("avanceCol"))</th></tr></thead><tbody>\(filas)</tbody></table></section>"
            return h
        }.joined()
        // El plan de acción de cada campamento (el «cómo»): sus tareas con casilla, la siguiente resaltada y renglones para anotar a mano
        let planes: [(Int, String, [PasoPlan])] = (0..<8).compactMap { i in
            guard br.campamentos[i] != nil else { return nil }
            guard let r = PlanAccion.ref(a, anio: anio, cod: Campamento.fijos[i]) else { return (i, nombres[i], []) }
            return (i, r.titulo.isEmpty ? nombres[i] : r.titulo, PlanAccion.pasos(a, r))
        }
        let paTot = planes.reduce(0) { $0 + $1.2.count }, paHechas = planes.reduce(0) { $0 + $1.2.filter(\.h).count }
        var planH = ""
        if !planes.isEmpty {
            planH = "<p class=\"pa-intro\">\(b("planIntro"))</p><div class=\"pa-res\"><div><span>\(b("planTareas"))</span><b>\(paTot)</b></div>"
            planH += "<div><span>\(b("planHechas"))</span><b>\(paHechas)</b></div><div><span>\(b("planPorHacer"))</span><b>\(paTot - paHechas)</b></div></div><div class=\"pa-grid\">"
            for (i, titulo, ps) in planes {
                let cod = Campamento.fijos[i], col = colores[cod] ?? "#6B2A1A", n = ps.count, h = ps.filter(\.h).count
                let sig = ps.firstIndex { !$0.h }
                let items = ps.enumerated().map { k, x -> String in
                    let cls = x.h ? "hecha" : (k == sig ? "sig" : "")
                    return "<li class=\"\(cls)\"><i class=\"pa-caja\"></i><span>\(esc(x.t))</span>" + (k == sig ? "<em>\(b("planSig"))</em>" : "") + "</li>"
                }.joined()
                planH += "<article class=\"pa\" style=\"--c:\(col)\"><header><span class=\"rumbo\" style=\"background:\(col)\">\(Campamento.rumbos[i])</span>"
                planH += "<div><small>\(esc(Campamento.nombre(cod)))</small><b>\(esc(titulo))</b></div><span class=\"pa-cuenta\">" + (n > 0 ? "<b>\(h)</b> \(b("planDe", ["n": n]))" : "") + "</span></header>"
                planH += n > 0 ? "<div class=\"pa-bar\"><i style=\"width:\(Int((Double(h) / Double(n) * 100).rounded()))%\"></i></div>" : "<p class=\"pa-vacio\">\(b("planVacio"))</p>"
                planH += "<ol class=\"pa-lista\">\(items)" + String(repeating: "<li class=\"mano\"><i class=\"pa-caja\"></i><span></span></li>", count: n > 0 ? 2 : 3) + "</ol></article>"
            }
            planH += "</div>"
        }
        // La carta del año, su palabra y sus anhelos (Mi vida en años)
        let carta = a.respuesta("vida#\(anioMetas)#carta"), palabra = a.respuesta("vida#\(anioMetas)#palabra").trimmingCharacters(in: .whitespacesAndNewlines)
        let anhelos = a.respuesta("vida#\(anioMetas)#anhelos").split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
        let parrafos = carta.split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }.map { "<p>\(esc($0))</p>" }.joined()
        var cartaH = "<section class=\"carta\">"
        if !palabra.isEmpty { cartaH += "<p class=\"palabra\"><small>\(b("palabra", ["a": anioMetas]))</small>\(esc(palabra))</p>" }
        if !anhelos.isEmpty { cartaH += "<div class=\"anhelos\"><small>\(b("anhelos"))</small><ul>" + anhelos.map { "<li>\(esc($0))</li>" }.joined() + "</ul></div>" }
        cartaH += SiEntonces.informe(a, SiEntonces.anio(anioMetas), L("sie_inf_anio", anioMetas))
        cartaH += "<div class=\"carta-papel\"><small>\(b("carta", ["a": anioMetas]))</small>"
        if parrafos.isEmpty { cartaH += "<p class=\"suave\">\(b("sinCarta", ["a": anioMetas]))</p><div class=\"renglones\">" + String(repeating: "<i></i>", count: 6) + "</div>" } else { cartaH += parrafos }
        cartaH += "</div></section>"
        var firma = "<section class=\"firma\"><p class=\"compromiso\">\(b("compromiso")) <b>\(esc(cumbre))</b></p>"
        firma += TapasInforme.controlFirmas("brujula", doc: "Brújula 1·9·81 · \(periodo)", fecha: TapasInforme.hoyLargo, acento: "#6B2A1A") + "</section>"

        // Resumen ejecutivo: una página para ver en menos de un minuto la cumbre, cómo va cada campamento y los tres próximos pasos (igual que la web y Android)
        struct CampEj { let i, pc, ganadas, vacias: Int; let sigSub, sigTarea: String }
        let cs: [CampEj] = (0..<8).compactMap { i in
            guard let c = br.campamentos[i] else { return nil }
            let ps = (0..<8).map { p in (br.paso(a, c, p).trimmingCharacters(in: .whitespacesAndNewlines), br.hecho(a, c, p)) }
            return CampEj(i: i, pc: pcts[i], ganadas: ps.filter { $0.1 }.count, vacias: ps.filter { $0.0.isEmpty }.count,
                          sigSub: ps.first { !$0.0.isEmpty && !$0.1 }?.0 ?? "", sigTarea: planes.first { $0.0 == i }?.2.first { !$0.h }?.t ?? "")
        }
        let prox = cs.sorted { $0.pc < $1.pc }.prefix(3), fuerte = cs.max { $0.pc < $1.pc }
        var ej = "<section class=\"ej\"><h2 class=\"ej-tit\">\(b("ejTit"))<small>\(b("ejSub"))</small></h2><p class=\"ej-cumbre\">\(esc(cumbre))</p>"
        ej += "<div class=\"kpis\"><div class=\"kpi\"><span>\(b("avance"))</span><b>\(pctC) %</b></div><div class=\"kpi\"><span>\(b("escritos"))</span><b>\(b("de64", ["n": escritos]))</b></div>"
        ej += "<div class=\"kpi\"><span>\(b("ganados"))</span><b>\(b("de64", ["n": hechos]))</b></div><div class=\"kpi\"><span>\(b("ejTareas"))</span><b>\(paHechas) / \(paTot)</b></div></div>"
        let expedicion = TvtInforme.estadoAnio(a, anio).map { TvtInforme.bloque(anio.map { L("tvt_expedicion", $0) } ?? periodo, nivel: "brujula", $0) } ?? ""
        ej += expedicion
        if cs.isEmpty { ej += "<p class=\"ej-bien\">\(b("ejSinCamps"))</p>" } else {
            ej += "<h3 class=\"ej-h\">\(b("ejCamps"))</h3><div class=\"ej-camps\">" + cs.map { x in let col = colores[Campamento.fijos[x.i]] ?? "#6B2A1A"
                return "<div class=\"ej-c\"><span class=\"rumbo\" style=\"background:\(col)\">\(Campamento.rumbos[x.i])</span><b>\(esc(nombres[x.i]))</b>\(barra(x.pc, col))<em>\(x.pc) %</em></div>" }.joined() + "</div>"
            ej += "<h3 class=\"ej-h\">\(b("ejPasos"))</h3><ol class=\"ej-prio\">" + prox.map { x in
                let sub = !x.sigSub.isEmpty ? "<b class=\"ej-l\">\(b("ejSigSub"))</b> \(esc(x.sigSub))" : x.vacias > 0 ? b("ejEscribe") : ""
                let tarea = x.sigTarea.isEmpty ? "" : "<em><b class=\"ej-l\">\(b("ejSigTarea"))</b> \(esc(x.sigTarea))</em>"
                return "<li><div><small>\(esc(Campamento.nombre(Campamento.fijos[x.i]))) · \(b("ejCampInfo", ["p": x.pc, "g": x.ganadas]))</small><b>\(esc(nombres[x.i]))</b><span>\(sub)</span>\(tarea)</div></li>" }.joined() + "</ol>"
            if let f = fuerte, f.pc > 0 { ej += "<p class=\"ej-bien\"><b>\(b("ejFuerte"))</b> \(esc(nombres[f.i])) (\(f.pc) %).</p>" }
        }
        ej += "</section><div class=\"salto\"></div>"

        // El resumen ejecutivo es un PDF aparte (dos páginas): el resumen y la Brújula 9×9. El informe completo no lo repite («Cómo voy» ya lo cuenta).
        if resumen {
            let idiomaR = Locale.current.language.languageCode?.identifier ?? "es"
            let pie = esc(InformeFin.ej("pieBru", ["p": periodo, "f": TapasInforme.hoyLargo]))
            let htmlR = "<!doctype html><html lang=\"\(idiomaR)\"\(idiomaR == "ar" ? " dir=\"rtl\"" : "")><head><meta charset=\"utf-8\"><style>\(css)</style></head><body>\(ej)\(h2(b("imagen")))\(g9)<div class=\"nota\">\(pie)</div></body></html>"
            return await PdfDeHtml().crear(partes: [PdfDeHtml.Parte(html: htmlR, cab: ("SuRoute · Brújula 1·9·81 · \(periodo)", TapasInforme.grupo("bru", "ejTit")), acento: TapasInforme.Tema.burdeos.acento)],
                                           nombre: "SuRoute-resumen-brujula-\(Fecha.iso())")
        }
        var cuerpo = h2(b("comoVoy"))
        cuerpo += "<div class=\"kpis\"><div class=\"kpi\"><span>\(b("avance"))</span><b>\(pctC) %</b></div>"
        cuerpo += "<div class=\"kpi\"><span>\(b("escritos"))</span><b>\(b("de64", ["n": escritos]))</b></div>"
        cuerpo += "<div class=\"kpi\"><span>\(b("ganados"))</span><b>\(b("de64", ["n": hechos]))</b></div></div>"
        cuerpo += "<div class=\"barra\"><i style=\"width:\(pctC)%\"></i></div>"
        cuerpo += expedicion
        cuerpo += "<section>" + h2(b("mis9")) + v9 + "</section><div class=\"salto\"></div>" + h2(b("imagen")) + g9
        cuerpo += "<div class=\"salto\"></div>" + h2(b("campamentos")) + camps
        if !planH.isEmpty { cuerpo += "<div class=\"salto\"></div>" + h2(b("planTit")) + planH }
        cuerpo += "<div class=\"salto\"></div>" + h2(b("carta", ["a": anioMetas])) + cartaH
        cuerpo += h2(b("miFirma")) + firma + "<div class=\"nota\">\(b("nota"))</div>"
        let idioma = Locale.current.language.languageCode?.identifier ?? "es"
        let html = "<!doctype html><html lang=\"\(idioma)\"\(idioma == "ar" ? " dir=\"rtl\"" : "")><head><meta charset=\"utf-8\"><style>\(css)</style></head><body>\(cuerpo)</body></html>"
        let T = TapasInforme.self
        let p = TapasInforme.Portada(lado: T.t("metodo"), sobre: TapasInforme.grupo("bru", "sobre"), titulo: "\(b("titulo"))<br>1·9·81", anio: anio.map { String($0) } ?? TapasInforme.grupo("bru", "general"),
            citaTit: T.t("miCumbre"), cita: esc(cumbre),
            ficha: [(T.t("titular"), pf.nombre.isEmpty ? "—" : pf.nombre), (T.t("periodo"), periodo), (T.t("emitido"), T.hoyLargo), (TapasInforme.grupo("bru", "pctGeneral"), "\(pctC) %")])
        return await T.pdf(html, nombre: "SuRoute-brujula-\(Fecha.iso())", tema: .burdeos, cab: ("SuRoute · Brújula 1·9·81 · \(periodo)", TapasInforme.grupo("bru", "titulo")),
                           portada: p, contra: T.contraRuta("msjBrujula"))
    }

    private static let css = """
    *{box-sizing:border-box}body{font:11.5px/1.5 -apple-system,sans-serif;color:#1D2427;margin:0;-webkit-print-color-adjust:exact}
    h2{display:flex;align-items:center;gap:10px;font:600 15px Georgia,serif;color:#6B2A1A;margin:14px 0 8px}
    h2 span{font:500 10px sans-serif;color:#86683A;letter-spacing:.1em}h2::after{content:"";flex:1;border-top:.5px solid #D9CBB0;margin-left:6px}
    .kpis{display:flex;border-top:.5px solid #D9CBB0;border-bottom:.5px solid #D9CBB0}.kpi{flex:1;padding:6px 10px;border-left:.5px solid #E8DCC4}.kpi:first-child{border-left:0;padding-left:0}
    .kpi span{display:block;font-size:8px;letter-spacing:.12em;text-transform:uppercase;color:#86683A}.kpi b{display:block;margin-top:2px;font:600 16px Georgia,serif}
    .barra{height:4px;border-radius:4px;background:#EEF1F2;overflow:hidden;margin:8px 0 4px}.barra i{display:block;height:100%;background:#C9973B}
    .g9{display:grid;grid-template-columns:repeat(3,1fr);gap:2px;background:#1D2427;border:2px solid #1D2427;page-break-inside:avoid}
    .g9b{display:grid;grid-template-columns:repeat(3,1fr);gap:1px;background:#9AA3A7}
    .g9c{height:52px;background:#fff;display:flex;align-items:center;justify-content:center;padding:3px;overflow:hidden;text-align:center}
    .g9c span{font-size:7px;line-height:1.2;word-break:break-word;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:6;overflow:hidden}
    .g9c.cab{background:#FBF8F2}.g9c.cum{background:#F4E9DC}
    .v9{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;page-break-inside:avoid;width:380px;margin:0 auto}
    .t9{position:relative;height:124px;border-radius:12px;overflow:hidden;background:color-mix(in srgb,var(--c) 12%,#fff);border:1px solid color-mix(in srgb,var(--c) 30%,#DCE2E4)}
    .t9.cum{box-shadow:0 0 0 2.5px #C9973B}
    .t9-rumbo,.t9-chip{position:absolute;top:7px;left:7px;min-width:24px;height:19px;padding:0 6px;border-radius:10px;background:var(--c);color:#fff;font:700 9px/19px sans-serif;text-align:center}
    .t9-chip{letter-spacing:.06em;text-transform:uppercase}
    .t9-pct{position:absolute;top:7px;right:7px;height:19px;padding:0 7px;border-radius:10px;background:#fff;font:700 9.5px/19px sans-serif;box-shadow:0 1px 3px rgb(0 0 0/.2)}
    .t9-pie{position:absolute;left:0;right:0;bottom:0;padding:8px 9px}.t9-pie b{display:block;font:600 10px/1.25 Georgia,serif;color:var(--c);max-height:38px;overflow:hidden}
    .t9.cum .t9-pie b{font-size:8.5px;max-height:54px}.t9-pie small{display:block;font-size:8.5px;color:#5A666B}
    .t9-bar{display:block;height:3px;border-radius:2px;background:color-mix(in srgb,var(--c) 18%,#fff);overflow:hidden;margin-top:4px}.t9-bar i{display:block;height:100%;background:var(--c)}
    .camp{border:1px solid #E8DCC4;border-radius:10px;padding:10px 12px;margin:8px 0;page-break-inside:avoid}
    .camp header{display:flex;gap:10px;align-items:center;margin-bottom:6px}.camp header div{flex:1}.camp header b{display:block;font:600 13px Georgia,serif}.camp header small{display:block;color:#5A666B;font-size:10px}
    .rumbo{min-width:30px;height:30px;padding:0 5px;border-radius:9px;color:#fff;display:inline-flex;align-items:center;justify-content:center;font-weight:700;font-size:10.5px}.pct{font:600 15px Georgia,serif}
    .camp-bar{margin:0 0 8px}.camp-bar small{display:block;margin-top:3px;font-size:10px;color:#5A666B}
    table{width:100%;border-collapse:collapse}th,td{padding:4px 6px;border-bottom:1px solid #EEF1F2;text-align:left;vertical-align:top}thead th{font:500 9px sans-serif;color:#5A666B;text-transform:uppercase}
    tr{page-break-inside:avoid}.num{width:20px;color:#5A666B}.n{text-align:right;white-space:nowrap}.pill{display:inline-block;padding:1px 8px;border-radius:999px;font-size:9.5px;font-weight:600}
    .cuando{display:block;font-size:9px;color:#5A666B}.suave,.vacio{color:#5A666B}
    .bar{display:inline-block;width:100%;height:5px;border-radius:3px;background:#EEF1F2;overflow:hidden;vertical-align:middle}.bar i{display:block;height:100%}
    td.av,th.av{width:118px;white-space:nowrap}td.av .bar{width:70px;margin-right:6px}td.av b{font-size:10px}
    .carta{page-break-inside:avoid}.carta small{display:block;font:500 9px sans-serif;letter-spacing:.1em;text-transform:uppercase;color:#86683A;margin-bottom:5px}
    .palabra{margin:0 0 12px;font:600 19px Georgia,serif;color:#6B2A1A}.anhelos{margin:0 0 12px}.anhelos ul{margin:0;padding-left:16px}
    .carta-papel{padding:16px 20px;border-radius:12px;background:#FBF8F2;border:1px solid #E8DCC4;font:400 12.5px/1.7 Georgia,serif}.carta-papel p{margin:0 0 8px}
    .renglones i{display:block;height:26px;border-bottom:1px solid #D9CBB0}
    .firma{margin-top:14px;page-break-inside:avoid}.compromiso{margin:0 0 14px;font-size:12.5px}.compromiso b{font-family:Georgia,serif;color:#6B2A1A}
    .control{border:1px solid #6B2A1A;border-radius:10px;overflow:hidden}
    .control-cab{display:flex;justify-content:space-between;gap:10px;flex-wrap:wrap;padding:8px 12px;background:#FBF8F2;color:#6B2A1A;border-bottom:1px solid #6B2A1A;font-size:9px;letter-spacing:.06em;text-transform:uppercase}.control-cab span:first-child{font-weight:700}
    .control table{table-layout:fixed}.control th,.control td{border-bottom:1px solid #E8DCC4;border-right:1px solid #E8DCC4;padding:7px 10px}
    .control th:last-child,.control td:last-child{border-right:0}.control thead th{background:#FBF8F2;color:#86683A}.control thead th:first-child{width:30%}.control thead th.fe{width:18%}
    .control tbody th{background:#FBF8F2;font-weight:400}.control tbody th b{display:block;font:600 12px Georgia,serif;color:#6B2A1A}.control tbody th small{display:block;font-size:9.5px;color:#5A666B}
    .control tbody td{height:58px}.nota{margin-top:14px;padding-top:8px;border-top:1px solid #DCE2E4;font-size:9.5px;color:#5A666B}
    .salto{page-break-before:always}
    .ej-tit{font:600 24px Georgia,serif;color:#6B2A1A;margin:0 0 12px;display:block}.ej-tit small{display:block;font:400 12.5px -apple-system,sans-serif;color:#5A666B;margin-top:2px}
    .ej-cumbre{margin:0 0 12px;padding:2px 0 2px 14px;border-left:3px solid #B08A3E;font:italic 600 17px/1.4 Georgia,serif;color:#6B2A1A}
    .ej-h{font:600 16px Georgia,serif;color:#6B2A1A;margin:16px 0 8px}.ej-camps{display:grid;grid-template-columns:1fr 1fr;gap:6px 18px}
    .ej-c{display:grid;grid-template-columns:22px 1fr 90px 38px;gap:8px;align-items:center;font-size:12px}.ej-c b{font-weight:500;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.ej-c em{font-style:normal;font-weight:700;text-align:right}
    .ej-c .rumbo{min-width:22px;width:22px;height:22px;padding:0;font-size:9px;border-radius:6px;display:grid;place-items:center}
    .ej-prio{list-style:none;counter-reset:p;margin:0;padding:0;display:grid;gap:8px}.ej-prio li{counter-increment:p;display:grid;grid-template-columns:30px 1fr;gap:10px;padding:10px 12px;border:1px solid #E8DCC4;border-radius:12px;page-break-inside:avoid}
    .ej-prio li:before{content:counter(p);width:28px;height:28px;border-radius:50%;display:grid;place-items:center;background:#6B2A1A;color:#fff;font:600 14px Georgia,serif}
    .ej-prio small{display:block;font-size:10.5px;text-transform:uppercase;letter-spacing:.05em;color:#5A666B}.ej-prio li>div>b{display:block;font-size:14px;margin:1px 0}.ej-prio span{display:block;font-size:12.5px}.ej-prio em{display:block;font-style:normal;font-size:12px;color:#1D4535;margin-top:3px}.ej-l{font-weight:600}
    .ej-bien{font-size:12.5px;margin:10px 0 0}
    """ + TapasInforme.cssFirmas + TapasInforme.cssPlan
}
