package com.rutaalacima.app.ui.ruta

import android.content.Context
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Tvt

/**
 * Las fases del Viaje Transformativo en los informes PDF (igual que la web, TVT.informe en 74-tvt.js, e iPhone):
 * el bloque de fase de un ámbito, el chip de una tabla y la jornada de un día. Estilos en línea para que sirvan en cualquier informe.
 */
internal object TvtInforme {
    val COLORES = listOf("#2F6F7A", "#4A5E7A", "#3E7A5A", "#8F6214", "#8E3B26", "#6A4A7E", "#5A666B")
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun nombre(ctx: Context, i: Int): String = ctx.getString(when (i.coerceIn(0, 6)) {
        0 -> R.string.ff_n_ORIENTACION; 1 -> R.string.ff_n_PREPARACION; 2 -> R.string.ff_n_TRAVESIA; 3 -> R.string.ff_n_ASCENSO
        4 -> R.string.ff_n_CULMINACION; 5 -> R.string.ff_n_CONTEMPLACION; else -> R.string.ff_n_DESCENSO })
    fun que(ctx: Context, nivel: String): List<String> = if (nivel == "fin") listOf(R.string.ff_d_ORIENTACION, R.string.ff_d_PREPARACION, R.string.ff_d_TRAVESIA,
        R.string.ff_d_ASCENSO, R.string.ff_d_CULMINACION, R.string.ff_d_CONTEMPLACION, R.string.ff_d_DESCENSO).map(ctx::getString) else queIds(nivel).map(ctx::getString)

    /** El chip de fase: número y nombre con su color. */
    fun chip(ctx: Context, actual: Int): String = "<span style=\"display:inline-block;white-space:nowrap;font:700 11px/1.6 Roboto,sans-serif;color:${COLORES[actual]};" +
        "border:1px solid ${COLORES[actual]};border-radius:999px;padding:0 8px;background:#fff\">${actual + 1} · ${esc(nombre(ctx, actual))}</span>"

    private fun fila(ctx: Context, ok: List<Boolean>, actual: Int) = "<div style=\"display:grid;grid-template-columns:repeat(7,1fr);gap:4px;margin:8px 0 4px\">" +
        (0..6).joinToString("") { i ->
            val c = COLORES[i]; val ahora = i == actual
            "<div style=\"text-align:center;min-width:0\"><i style=\"display:block;height:${if (ahora) 10 else 7}px;border-radius:5px;border:1.5px solid $c;" +
                "background:${if (ok[i] || ahora) c else "#fff"};${if (ahora) "box-shadow:0 0 0 2px #fff,0 0 0 3.5px $c" else ""}\"></i>" +
                "<small style=\"display:block;margin-top:4px;font:${if (ahora) 700 else 400} 9.5px/1.2 Roboto,sans-serif;color:${if (ahora) c else "#5A666B"};overflow-wrap:anywhere\">${i + 1}. ${esc(nombre(ctx, i))}</small></div>"
        } + "</div>"

    /**
     * El bloque de fase: la fase de ahora y qué significa, las 7 fases, la evidencia de cada una y lo que la persona escribió.
     * ev: (cumplida, texto) por fase; textoEv vacío = solo el nombre de la fase.
     */
    fun bloque(ctx: Context, titulo: String, que: List<String>, ev: List<Pair<Boolean, String>>, actual: Int, sugerida: Boolean, d: Tvt.Datos = Tvt.Datos()): String {
        val c = COLORES[actual]
        fun txt(id: Int, v: String) = if (v.isBlank()) "" else "<p style=\"margin:6px 0 0;font-size:12px\"><b style=\"color:#5A666B\">${esc(ctx.getString(id))}:</b> ${esc(v)}</p>"
        val fecha = java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
        val recorrido = d.h.joinToString(" → ") { "${nombre(ctx, it.f)} (${runCatching { java.time.LocalDate.parse(it.d).format(fecha) }.getOrDefault(it.d)})" }
        return "<section style=\"break-inside:avoid;margin:14px 0;padding:14px 16px;border:1px solid ${c}55;border-left:4px solid $c;border-radius:12px;background:${c}0D;-webkit-print-color-adjust:exact;print-color-adjust:exact\">" +
            "<div style=\"display:flex;justify-content:space-between;align-items:baseline;gap:12px;flex-wrap:wrap\"><b style=\"font:600 15px/1.3 'Roboto Serif',Georgia,serif;color:#1D2427\">${esc(titulo)}</b>" +
            "<span style=\"font:700 13px Roboto,sans-serif;color:$c\">${esc(ctx.getString(R.string.tvt_fase_de, actual + 1, nombre(ctx, actual)))}${if (sugerida) " (" + esc(ctx.getString(R.string.tvt_inf_sugerida)) + ")" else ""}</span></div>" +
            "<p style=\"margin:3px 0 0;font-size:12.5px;color:#3A4448\">${esc(que.getOrElse(actual) { "" })}</p>" +
            fila(ctx, ev.map { it.first }, actual) +
            "<ul style=\"list-style:none;margin:8px 0 0;padding:0;columns:2;column-gap:18px;font-size:11.5px\">" + ev.mapIndexed { i, (ok, t) ->
                "<li style=\"break-inside:avoid;margin:0 0 3px;color:${if (ok) "#1D2427" else "#5A666B"}\"><b style=\"color:${COLORES[i]}\">${if (ok) "✓" else "○"} ${esc(nombre(ctx, i))}${if (t.isNotBlank()) ":" else ""}</b> ${esc(t)}</li>"
            }.joinToString("") + "</ul>" +
            txt(R.string.tvt_obst, d.o) + txt(R.string.tvt_prox, d.x) + txt(R.string.tvt_apr, d.a) + txt(R.string.tvt_mant, d.mt) +
            (if (recorrido.isNotEmpty()) "<p style=\"margin:6px 0 0;font-size:11px;color:#5A666B\">${esc(ctx.getString(R.string.tvt_recorrido, recorrido))}</p>" else "") + "</section>"
    }

    /** El bloque a partir del estado del motor (proyecto o expedición). */
    fun bloque(ctx: Context, titulo: String, nivel: String, e: Tvt.Estado): String =
        bloque(ctx, titulo, que(ctx, nivel), e.ev.map { it.ok to textoEv(ctx, it) }, e.actual, !e.confirmada, e.d)

    /** La jornada del senderista en el informe del día: una fila compacta con los tres momentos. */
    fun jornada(ctx: Context, e: Tvt.Estado): String {
        val momentos = listOf(R.string.tvt_apertura, R.string.tvt_ejecucion, R.string.tvt_cierre)
        return "<div style=\"display:flex;align-items:center;flex-wrap:wrap;gap:4px 10px;margin:6px 0 2px;font:11px Roboto,sans-serif;color:#5A666B;-webkit-print-color-adjust:exact;print-color-adjust:exact\">" +
            "<b style=\"color:${COLORES[e.actual]};white-space:nowrap\">${esc(ctx.getString(R.string.tvt_jornada))} · ${e.actual + 1}. ${esc(nombre(ctx, e.actual))}</b>" +
            Tvt.MOMENTOS.mapIndexed { k, fs ->
                "<span style=\"display:inline-flex;align-items:center;gap:3px;white-space:nowrap\">${esc(ctx.getString(momentos[k]))} " + fs.joinToString("") { i ->
                    "<i style=\"display:inline-block;width:${if (i == e.actual) 14 else 8}px;height:8px;border-radius:4px;border:1px solid ${COLORES[i]};background:${if (e.ev[i].ok || i == e.actual) COLORES[i] else "#fff"}\"></i>"
                } + "</span>"
            }.joinToString("") +
            "<span style=\"flex:1;text-align:right\">${esc(que(ctx, "dia")[e.actual])}</span></div>"
    }

    /** La fase de una meta del año (el proyecto), con su plan de acción y sus metas del mes. */
    fun estadoMeta(m: com.rutaalacima.app.data.local.MetaAnualEntity, metas: Map<String, String>, hijos: Int): Tvt.Estado {
        val dt = Tvt.leer(metas[Tvt.clave(Tvt.ambMeta(m.id))])
        val plan = com.rutaalacima.app.ui.planner.PlanMeta.leer(metas[com.rutaalacima.app.ui.planner.PlanMeta.clave(m.id)])
        return Tvt.estado(Tvt.evMeta(m.titulo, listOf(m.indicador, m.observable, m.obstaculo, m.subMetas).any { it.isNotBlank() }, m.estado,
            maxOf(m.avance, com.rutaalacima.app.domain.model.EstadoMeta.from(m.estado).porcentaje ?: 0), plan.size, plan.count { it.h }, m.proximaAccion, hijos, dt), dt)
    }

    /** La fase de la expedición del año a partir de su Brújula (null si el año no tiene Brújula). */
    fun estadoAnio(anio: Int, casillas: List<com.rutaalacima.app.data.local.VisionCasillaEntity>, mandala: Map<String, String>, metas: Map<String, String>): Tvt.Estado? {
        val delAnio = casillas.filter { com.rutaalacima.app.domain.model.Mandala.anioDeOrigen(it.origen) == anio }
        if (delAnio.isEmpty()) return null
        val M = com.rutaalacima.app.domain.model.Mandala; val MC = com.rutaalacima.app.domain.model.MetodoCima
        val (cumbre, camps) = M.repartir(delAnio, { it.origen }, { it.eje })
        val cs = camps.filterNotNull()
        val escritos = cs.sumOf { c -> (0 until M.PASOS).count { mandala[M.clave(c.id, it)].orEmpty().isNotBlank() } }
        val hechos = cs.sumOf { c -> (0 until M.PASOS).count { MC.leer(c.id, it, mandala).cumplido } }
        val conquistados = cs.count { c -> (0 until M.PASOS).all { MC.leer(c.id, it, mandala).cumplido } }
        val dt = Tvt.leer(metas[Tvt.clave(Tvt.ambAnio(anio))])
        return Tvt.estado(Tvt.evAnio(!cumbre?.afirmacion.isNullOrBlank() || !cumbre?.titulo.isNullOrBlank(), cs.size, escritos, hechos, conquistados, dt), dt)
    }

    /** «Fases del viaje» del informe del año: la expedición y la fase de cada proyecto con lo que sigue. */
    fun fasesAnio(ctx: Context, anio: Int, anuales: List<com.rutaalacima.app.data.local.MetaAnualEntity>, mensuales: List<com.rutaalacima.app.data.local.MetaMensualEntity>,
                  casillas: List<com.rutaalacima.app.data.local.VisionCasillaEntity>, mandala: Map<String, String>, metas: Map<String, String>): String {
        val exp = estadoAnio(anio, casillas, mandala, metas)
        val ms = anuales.filter { it.anio == anio }
        if (exp == null && ms.isEmpty()) return ""
        val filas = ms.joinToString("") { m ->
            val e = estadoMeta(m, metas, mensuales.count { it.metaAnualId == m.id }); val sig = e.ev.firstOrNull { !it.ok }
            "<tr><td>${esc(m.titulo)}</td><td>${chip(ctx, e.actual)}${if (!e.confirmada) " <small style=\"color:#5A666B\">${esc(ctx.getString(R.string.tvt_inf_sugerida))}</small>" else ""}</td>" +
                "<td style=\"font-size:12px;color:#5A666B\">${esc(sig?.let { textoEv(ctx, it) } ?: ctx.getString(R.string.tvt_inf_completo))}</td></tr>"
        }
        return "<h2>${esc(ctx.getString(R.string.tvt_inf_fases))}</h2><p style=\"margin:0 0 6px;font-size:12.5px;color:#5A666B\">${esc(ctx.getString(R.string.tvt_inf_nota))}</p>" +
            (exp?.let { bloque(ctx, ctx.getString(R.string.tvt_expedicion, anio), "brujula", it) } ?: "") +
            (if (ms.isNotEmpty()) "<table><tr><th>${esc(ctx.getString(R.string.tvt_inf_proyecto))}</th><th>${esc(ctx.getString(R.string.tvt_inf_fase))}</th><th>${esc(ctx.getString(R.string.tvt_inf_sigue))}</th></tr>$filas</table>" else "")
    }
}
