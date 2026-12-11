import Foundation

/// Las fases del Viaje Transformativo en los informes PDF (igual que la web, TVT.informe, y Android, TvtInforme.kt):
/// el bloque de fase de un ámbito, el chip de una tabla y la jornada de un día. Estilos en línea.
@MainActor
enum TvtInforme {
    static let colores = ["#2F6F7A", "#4A5E7A", "#3E7A5A", "#8F6214", "#8E3B26", "#6A4A7E", "#5A666B"]
    private static func esc(_ s: String) -> String { TapasInforme.esc(s) }

    static func que(_ nivel: String) -> [String] {
        nivel == "fin" ? FasesFin.codigos.map { L("ff_d_" + $0) } : (0..<7).map { queTvt(nivel, $0) }
    }
    /// El chip de fase: número y nombre con su color.
    static func chip(_ actual: Int) -> String {
        let c = colores[actual]
        return "<span style=\"display:inline-block;white-space:nowrap;font:700 11px/1.6 -apple-system,sans-serif;color:\(c);border:1px solid \(c);border-radius:999px;padding:0 8px;background:#fff\">\(actual + 1) · \(esc(nombreFaseTvt(actual)))</span>"
    }
    private static func fila(_ ok: [Bool], _ actual: Int) -> String {
        "<div style=\"display:grid;grid-template-columns:repeat(7,1fr);gap:4px;margin:8px 0 4px\">" + (0..<7).map { i in
            let c = colores[i], ahora = i == actual
            return "<div style=\"text-align:center;min-width:0\"><i style=\"display:block;height:\(ahora ? 10 : 7)px;border-radius:5px;border:1.5px solid \(c);background:\(ok[i] || ahora ? c : "#fff");\(ahora ? "box-shadow:0 0 0 2px #fff,0 0 0 3.5px \(c)" : "")\"></i>" +
                "<small style=\"display:block;margin-top:4px;font:\(ahora ? 700 : 400) 9.5px/1.2 -apple-system,sans-serif;color:\(ahora ? c : "#5A666B");overflow-wrap:anywhere\">\(i + 1). \(esc(nombreFaseTvt(i)))</small></div>"
        }.joined() + "</div>"
    }
    /// El bloque de fase: la fase de ahora y qué significa, las 7 fases, la evidencia y lo que la persona escribió.
    static func bloque(_ titulo: String, que: [String], ev: [(Bool, String)], actual: Int, sugerida: Bool, d: Tvt.Datos = Tvt.Datos()) -> String {
        let c = colores[actual]
        func txt(_ k: String, _ v: String) -> String { v.isEmpty ? "" : "<p style=\"margin:6px 0 0;font-size:12px\"><b style=\"color:#5A666B\">\(esc(L(k))):</b> \(esc(v))</p>" }
        let p = DateFormatter(); p.dateFormat = "yyyy-MM-dd"; p.locale = Locale(identifier: "en_US_POSIX")
        let s = DateFormatter(); s.dateStyle = .medium
        let recorrido = d.h.map { "\(nombreFaseTvt($0.f)) (\(p.date(from: $0.d).map(s.string(from:)) ?? $0.d))" }.joined(separator: " → ")
        var h = "<section style=\"break-inside:avoid;margin:14px 0;padding:14px 16px;border:1px solid \(c)55;border-left:4px solid \(c);border-radius:12px;background:\(c)0D;-webkit-print-color-adjust:exact\">"
        h += "<div style=\"display:flex;justify-content:space-between;align-items:baseline;gap:12px;flex-wrap:wrap\"><b style=\"font:600 15px/1.3 Georgia,serif;color:#1D2427\">\(esc(titulo))</b>"
        h += "<span style=\"font:700 13px -apple-system,sans-serif;color:\(c)\">\(esc(L("tvt_fase_de", actual + 1, nombreFaseTvt(actual))))\(sugerida ? " (" + esc(L("tvt_inf_sugerida")) + ")" : "")</span></div>"
        h += "<p style=\"margin:3px 0 0;font-size:12.5px;color:#3A4448\">\(esc(que.indices.contains(actual) ? que[actual] : ""))</p>"
        h += fila(ev.map(\.0), actual)
        h += "<ul style=\"list-style:none;margin:8px 0 0;padding:0;columns:2;column-gap:18px;font-size:11.5px\">" + ev.enumerated().map { i, x in
            "<li style=\"break-inside:avoid;margin:0 0 3px;color:\(x.0 ? "#1D2427" : "#5A666B")\"><b style=\"color:\(colores[i])\">\(x.0 ? "✓" : "○") \(esc(nombreFaseTvt(i)))\(x.1.isEmpty ? "" : ":")</b> \(esc(x.1))</li>"
        }.joined() + "</ul>"
        h += txt("tvt_obst", d.o) + txt("tvt_prox", d.x) + txt("tvt_apr", d.a) + txt("tvt_mant", d.mt)
        if !recorrido.isEmpty { h += "<p style=\"margin:6px 0 0;font-size:11px;color:#5A666B\">\(esc(L("tvt_recorrido", recorrido)))</p>" }
        return h + "</section>"
    }
    static func bloque(_ titulo: String, nivel: String, _ e: Tvt.Estado) -> String {
        bloque(titulo, que: que(nivel), ev: e.ev.map { ($0.ok, textoEvTvt($0)) }, actual: e.actual, sugerida: !e.confirmada, d: e.d)
    }
    /// La jornada del senderista en el informe del día: una fila compacta con los tres momentos.
    static func jornada(_ e: Tvt.Estado) -> String {
        let momentos = [L("tvt_apertura"), L("tvt_ejecucion"), L("tvt_cierre")]
        var h = "<div style=\"display:flex;align-items:center;flex-wrap:wrap;gap:4px 10px;margin:6px 0 2px;font:11px -apple-system,sans-serif;color:#5A666B;-webkit-print-color-adjust:exact\">"
        h += "<b style=\"color:\(colores[e.actual]);white-space:nowrap\">\(esc(L("tvt_jornada"))) · \(e.actual + 1). \(esc(nombreFaseTvt(e.actual)))</b>"
        h += Tvt.momentos.enumerated().map { k, fs in
            "<span style=\"display:inline-flex;align-items:center;gap:3px;white-space:nowrap\">\(esc(momentos[k])) " + fs.map { i in
                "<i style=\"display:inline-block;width:\(i == e.actual ? 14 : 8)px;height:8px;border-radius:4px;border:1px solid \(colores[i]);background:\(e.ev[i].ok || i == e.actual ? colores[i] : "#fff")\"></i>"
            }.joined() + "</span>"
        }.joined()
        return h + "<span style=\"flex:1;text-align:right\">\(esc(queTvt("dia", e.actual)))</span></div>"
    }
    /// La jornada de un día a partir de lo que ya está escrito en él.
    static func estadoDia(_ a: Almacen, _ f: String) -> Tvt.Estado {
        let ag = Plan.agenda(a, f), hor = Plan.horario(a, f), tops = Plan.tops(a, f)
        let escritas = hor.filter { !$0.value.trimmingCharacters(in: .whitespaces).isEmpty }.keys
        let man = Fecha.cal.date(byAdding: .day, value: 1, to: Fecha.de(f) ?? Date()).map { Fecha.iso($0) } ?? f
        return Tvt.estado(Tvt.evDia(intencion: ag.t("intencion"), topEscrita: tops.contains { !$0.t.trimmingCharacters(in: .whitespaces).isEmpty },
            actividades: escritas.count, actHechas: escritas.filter { Plan.hecha(a, f, $0) }.count, habitos: 0,
            topHechas: tops.filter { $0.hecho && !$0.t.isEmpty }.count, victorias: ag.t("victorias"),
            reflexion: ag.t("aprendizaje") + ag.t("gratitud"), mananaEscrita: Plan.tops(a, man).contains { !$0.t.trimmingCharacters(in: .whitespaces).isEmpty }), Tvt.Datos())
    }
    /// La fase de una meta del año (el proyecto).
    static func estadoMeta(_ a: Almacen, _ m: MetaAnio) -> Tvt.Estado? {
        guard let id = m.d.i("id") else { return nil }
        let d = Tvt.leer(a.respuesta(Tvt.clave(Tvt.ambMeta(id))))
        let ps = PlanAccion.ref(meta: m).map { PlanAccion.pasos(a, $0) } ?? []
        let est = m.d.t("estado"), pct = max(m.d.i("avance") ?? 0, Plan.porcentaje(est) ?? 0)
        let prep = ![m.d.t("indicador"), m.d.t("observable"), m.d.t("obstaculo"), m.d.t("subMetas")].allSatisfy { $0.trimmingCharacters(in: .whitespaces).isEmpty }
        return Tvt.estado(Tvt.evMeta(titulo: m.titulo, preparado: prep, estado: est, pct: pct, planTotal: ps.count, planHechos: ps.filter(\.h).count,
                                     proximaAccion: m.d.t("proximaAccion"), hijos: 0, d), d)
    }
    /// La fase de la expedición del año (nil si el año no tiene Brújula).
    static func estadoAnio(_ a: Almacen, _ anio: Int?) -> Tvt.Estado? {
        let bj = Brujula(a, anio: anio)
        guard !bj.vacia else { return nil }
        let n = bj.cuenta(a), camps = bj.campamentos.compactMap { $0 }
        let conquistados = camps.filter { c in (0..<8).allSatisfy { bj.hecho(a, c, $0) } }.count
        let cumbre = !((bj.cumbre?.afirmacion ?? "") + (bj.cumbre?.titulo ?? "")).trimmingCharacters(in: .whitespaces).isEmpty
        let d = Tvt.leer(a.respuesta(Tvt.clave(Tvt.ambAnio(anio))))
        return Tvt.estado(Tvt.evAnio(cumbre: cumbre, nombrados: camps.count, escritos: n.escritos, hechos: n.hechos, conquistados: conquistados, d), d)
    }
    /// «Fases del viaje» del informe del año: la expedición y cada proyecto con lo que sigue.
    static func fasesAnio(_ a: Almacen, _ anio: Int, _ metas: [MetaAnio]) -> String {
        let exp = estadoAnio(a, anio)
        if exp == nil && metas.isEmpty { return "" }
        var h = "<h2>\(esc(L("tvt_inf_fases")))</h2><p style=\"margin:0 0 6px;font-size:12px;color:#5A666B\">\(esc(L("tvt_inf_nota")))</p>"
        if let exp { h += bloque(L("tvt_expedicion", anio), nivel: "brujula", exp) }
        let filas = metas.compactMap { m -> String? in
            guard let e = estadoMeta(a, m) else { return nil }
            let sig = e.ev.first { !$0.ok }.map(textoEvTvt) ?? L("tvt_inf_completo")
            return "<tr><td>\(esc(m.titulo))</td><td style=\"width:auto\">\(chip(e.actual))\(e.confirmada ? "" : " <small style=\"color:#5A666B\">\(esc(L("tvt_inf_sugerida")))</small>")</td><td style=\"font-size:11px;color:#5A666B\">\(esc(sig))</td></tr>"
        }
        if !filas.isEmpty { h += "<table><tr><th style=\"text-align:left\">\(esc(L("tvt_inf_proyecto")))</th><th style=\"text-align:left\">\(esc(L("tvt_inf_fase")))</th><th style=\"text-align:left\">\(esc(L("tvt_inf_sigue")))</th></tr>" + filas.joined() + "</table>" }
        return h
    }
    /// La expedición financiera (las siete fases en tus finanzas).
    static func fin(_ a: Almacen) -> String {
        let f = FasesFin.estado(a)
        return bloque(L("tvt_inf_fin", f.ciclo), que: que("fin"), ev: f.ev.map { ($0.ok, "") }, actual: f.actual, sugerida: false)
    }
}
