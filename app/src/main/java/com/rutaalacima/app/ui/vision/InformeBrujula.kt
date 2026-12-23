package com.rutaalacima.app.ui.vision

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.domain.model.Mandala
import com.rutaalacima.app.domain.model.MetodoCima
import com.rutaalacima.app.domain.model.Travesia
import com.rutaalacima.app.ui.components.TapasInforme
import com.rutaalacima.app.ui.finanzas.InformeFinanciero
import com.rutaalacima.app.ui.planner.PasoPlan
import com.rutaalacima.app.ui.planner.PlanMeta
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.first

/**
 * Informe de la Brújula 1·9·81 (igual que informeBrujula en la web): portada en burdeos con el mapa de orientación,
 * cómo voy, Mis 9, el 9×9, cada campamento con sus 8 sub-metas (estado y avance), la carta del año, el control de
 * firmas y la contraportada. Los textos están en assets/informe/<idioma>.json («bru» y «tapa»), los mismos del iPhone.
 */
object InformeBrujula {
    private fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** [nombres]: nombre de cada campamento; [porcentajes]: avance por campamento; [metas]: títulos de metas del año por código;
     *  [mano]: el % puesto a mano de cada campamento (null = manda el de sus sub-metas). */
    @Suppress("UNUSED_PARAMETER")
    fun imprimir(
        ctx: Context, datos: DatosMandala, anio: Int?, nombre: String, porcentajeCumbre: Int,
        nombres: List<String>, ejes: List<String>, fases: List<String>, porcentajes: List<Int>, metas: Map<String, List<String>>,
        textos: MandalaImagen.Textos, mano: List<Int?> = emptyList(), resumen: Boolean = false,
    ) {
        TapasInforme.imprimir(ctx, if (resumen) "SuRoute-resumen-brujula-${LocalDate.now()}" else "SuRoute-brujula-${LocalDate.now()}") { p ->
            val a = anio ?: LocalDate.now().year
            val vida = runCatching { (ctx.applicationContext as RutaApp).container.respuestas.cargar("vida") }.getOrDefault(emptyMap())
            val planes = runCatching { planes(ctx, anio, datos) }.getOrDefault(emptyList())
            val tvt = runCatching { (ctx.applicationContext as RutaApp).container.respuestas.cargar(com.rutaalacima.app.domain.model.Tvt.WB) }.getOrDefault(emptyMap())
            val mandalaR = runCatching { (ctx.applicationContext as RutaApp).container.respuestas.cargar(Mandala.WORKBOOK) }.getOrDefault(emptyMap())
            val sieR = runCatching { (ctx.applicationContext as RutaApp).container.respuestas.cargar(com.rutaalacima.app.ui.sie.SiEntonces.WB) }.getOrDefault(emptyMap())
            html(ctx, datos, anio, p.nombre.ifBlank { nombre }, porcentajeCumbre, nombres, ejes, porcentajes, metas, mano,
                vida["vida#$a#carta"].orEmpty(), vida["vida#$a#palabra"].orEmpty(), vida["vida#$a#anhelos"].orEmpty(), planes, resumen,
                tvt[com.rutaalacima.app.domain.model.Tvt.clave(com.rutaalacima.app.domain.model.Tvt.ambAnio(anio))].orEmpty(), mandalaR, sieR)
        }
    }

    /** El informe de una Brújula sin tener abierta su pantalla (la de [anio], o la general): lo pide «Descargar» en Mi cuaderno.
     *  [ejes]: el nombre de los ocho campamentos en el idioma de la app. */
    suspend fun descargar(ctx: Context, anio: Int?, resumen: Boolean, ejes: List<String>) {
        val c = (ctx.applicationContext as RutaApp).container
        val fotos = c.social.misPublicaciones.first().associate { it.id to it.foto }
        val casillas = c.db.visionDao().todas().filter { Mandala.anioDeOrigen(it.origen) == anio }.sortedWith(compareBy({ it.orden }, { it.id }))
            .map { v -> CasillaVista(v, v.publicacionId?.let { fotos[it] }?.takeIf { it.isNotBlank() }) }
        val (cumbre, camps) = Mandala.repartir(casillas, { it.casilla.origen }, { it.casilla.eje })
        val perfil = c.perfil.perfil.first(); val estados = c.respuestas.cargar("vision"); val cascada = c.cascada.cascada.first(); val hoy = LocalDate.now()
        val datos = DatosMandala(cumbre, perfil.cumbreFrase, camps, c.respuestas.cargar(Mandala.WORKBOOK))
        val pcts = porcentajesVision(datos, estados, calcularMetasVision(cumbre, camps, cascada, hoy).avancePorCodigo)
        val metas = (cascada.propositos.flatMap { p -> p.anios.map { it.meta to (it.meta.eje ?: p.proposito.eje) } } + cascada.aniosSueltos.map { it.meta to it.meta.eje })
            .filter { it.first.anio == (anio ?: hoy.year) }.groupBy({ it.second?.takeIf(String::isNotBlank) ?: "CON" }, { it.first.titulo })
        val n = 0 until Mandala.CAMPAMENTOS
        imprimir(ctx, datos, anio, perfil.nombre, cumbre?.let { pcts[it.casilla.id] } ?: 0, n.map { i -> camps.getOrNull(i)?.let { nombreCampamento(it) } ?: ejes[i] }, ejes, emptyList(),
            n.map { i -> camps.getOrNull(i)?.let { pcts[it.casilla.id] } ?: 0 }, metas, MandalaImagen.Textos("", "", "", ""),
            n.map { i -> camps.getOrNull(i)?.let { com.rutaalacima.app.ui.ruta.manoCamp(it.casilla.id, estados) } }, resumen)
    }

    /** El plan de acción de cada campamento (igual que planDeCampamento en la web): el de su meta del año o, en la Brújula
     *  general, las acciones de su propósito. null = campamento libre; título vacío = el campamento aún no tiene meta. */
    private suspend fun planes(ctx: Context, anio: Int?, d: DatosMandala): List<Pair<String, List<PasoPlan>>?> {
        val c = (ctx.applicationContext as RutaApp).container
        val dao = c.db.sincroniaDao()
        val res = c.respuestas.cargar(PlanMeta.WB)
        val metas = if (anio != null) dao.metasAnuales().filter { it.anio == anio } else emptyList()
        val props = if (anio == null) dao.propositos() else emptyList()
        val acciones = if (anio == null) dao.acciones() else emptyList()
        return (0 until Mandala.CAMPAMENTOS).map { i ->
            if (d.casilla(i) == null) return@map null
            val eje = d.codigo(i).takeIf { it != "CON" }
            if (anio != null) metas.filter { it.eje == eje }.minByOrNull { it.id }?.let { it.titulo to PlanMeta.leer(res[PlanMeta.clave(it.id)]) } ?: ("" to emptyList())
            else props.filter { it.eje == eje }.minByOrNull { it.id }?.let { p ->
                p.titulo to acciones.filter { it.propositoId == p.id }.sortedWith(compareBy({ it.orden }, { it.id })).filter { it.texto.isNotBlank() }.map { PasoPlan(it.texto, it.hecha) }
            } ?: ("" to emptyList())
        }
    }

    /** El 9×9 en texto: 9 bloques de 3×3 con casillas cuadradas y una línea más gruesa entre bloques. */
    private fun grilla(d: DatosMandala, nombres: List<String>): String = "<div class=\"g9\">" + (0 until 9).joinToString("") { bq ->
        "<div class=\"g9b\">" + (0 until 9).joinToString("") { k ->
            val f = bq / 3 * 3 + k / 3; val c = bq % 3 * 3 + k % 3; val cel = Mandala.celda(f, c)
            val t = when (cel.tipo) {
                Mandala.Tipo.CUMBRE -> "<b>${esc(d.tituloCumbre)}</b>"
                Mandala.Tipo.CAMPAMENTO -> "<b>${esc(nombres[cel.campamento])}</b>"
                else -> d.paso(cel.campamento, cel.paso).trim().let { if (it.isEmpty()) "" else esc(it) + if (d.estado(cel.campamento, cel.paso) == Mandala.EstadoPaso.HECHO) " ✓" else "" }
            }
            val cls = when (cel.tipo) { Mandala.Tipo.CUMBRE -> " cum"; Mandala.Tipo.CAMPAMENTO -> " cab"; else -> "" }
            "<div class=\"g9c$cls\"><span>$t</span></div>"
        } + "</div>"
    } + "</div>"

    private fun col(d: DatosMandala, i: Int) = String.format("#%06X", 0xFFFFFF and d.color(i).toArgb())

    internal fun html(
        ctx: Context, d: DatosMandala, anio: Int?, nombre: String, pctC: Int, nombres: List<String>, ejes: List<String>,
        pcts: List<Int>, metas: Map<String, List<String>>, mano: List<Int?>, carta: String, palabra: String, anhelos: String,
        planes: List<Pair<String, List<PasoPlan>>?> = emptyList(), resumen: Boolean = false, tvt: String = "",
        mandalaR: Map<String, String> = emptyMap(), sieR: Map<String, String> = emptyMap(),
    ): String {
        val tx = InformeFinanciero.textos(ctx)
        fun b(k: String, vararg v: Pair<String, Any>) = esc(tx.bru(k, *v))
        val nf = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
        val fecha = TapasInforme.hoyLargo()
        val r = d.ritmo; val pr = d.progreso
        val anioMetas = anio ?: LocalDate.now().year
        val periodo = if (anio != null) tx.bru("anio", "a" to anio) else tx.bru("general")
        var sec = 0
        fun h2(t: String) = "<h2><span>${"%02d".format(++sec)}</span>$t</h2>"
        fun barra(v: Int, c: String) = "<span class=\"bar\"><i style=\"width:${v.coerceIn(0, 100)}%;background:$c\"></i></span>"
        val est = mapOf(
            "VACIO" to Triple(b("porEscribir"), "#5A666B", "#EEF1F2"), "INICIO" to Triple(b("porEmpezar"), "#5A666B", "#EEF1F2"),
            "ESCRITO" to Triple(b("enCamino"), "#8A5A00", "#FBEFD8"), "HECHO" to Triple(b("ganado"), "#1E7B4A", "#E3F2E9"),
        )
        // Mis 9: la cumbre al centro y los 8 campamentos con su color y su avance
        val vista9 = "<div class=\"v9\">" + (0 until 9).joinToString("") { k ->
            val cel = Mandala.celda(3 + k / 3, 3 + k % 3); val cum = cel.tipo == Mandala.Tipo.CUMBRE
            val i = cel.campamento; val c = if (cum) "#6B2A1A" else col(d, i)
            val nom = if (cum) d.tituloCumbre else nombres[i]; val pc = if (cum) pctC else pcts.getOrElse(i) { 0 }
            "<div class=\"t9${if (cum) " cum" else ""}\" style=\"--c:$c\">" + (if (cum) "<span class=\"t9-chip\">${b("chip")}</span>" else "<span class=\"t9-rumbo\">${Mandala.RUMBOS[i]}</span>") +
                "<span class=\"t9-pct\">$pc %</span><div class=\"t9-pie\"><b>${esc(nom)}</b>${if (cum) "" else "<small>${esc(ejes[i])}</small>"}<span class=\"t9-bar\"><i style=\"width:$pc%\"></i></span></div></div>"
        } + "</div>"
        val camps = (0 until Mandala.CAMPAMENTOS).joinToString("") { i ->
            val cv = d.casilla(i); val c = col(d, i); val pc = pcts.getOrElse(i) { 0 }
            val ganadas = if (cv == null) 0 else (0 until Mandala.PASOS).count { d.pasoCima(i, it).cumplido }
            val sub = Math.round((0 until Mandala.PASOS).sumOf { MetodoCima.avance(d.pasoCima(i, it), r.dificultad).toDouble() } / Mandala.PASOS * 100).toInt()
            val cab = "<header><span class=\"rumbo\" style=\"background:$c\">${Mandala.RUMBOS[i]}</span><div><b>${if (cv != null) esc(nombres[i]) else b("libreN")}</b><small>${esc(ejes[i])}" +
                (if (cv != null) " · ${b("ganadas", "n" to ganadas)}" else "") + "</small></div><span class=\"pct\">$pc %</span></header>" +
                (if (cv != null) "<div class=\"camp-bar\">${barra(pc, c)}${if (mano.getOrNull(i) != null) "<small>${b("mano", "n" to sub)}</small>" else ""}</div>" else "")
            if (cv == null) return@joinToString "<section class=\"camp\">$cab<p class=\"vacio\">${b("libre")}</p></section>"
            val filas = (0 until Mandala.PASOS).joinToString("") { p ->
                val t = d.paso(i, p).trim(); val x = d.pasoCima(i, p)
                val v = if (x.cumplido) 100 else Math.round(MetodoCima.avance(x, r.dificultad) * 100)
                val e = when { t.isEmpty() -> "VACIO"; x.cumplido -> "HECHO"; v > 0 -> "ESCRITO"; else -> "INICIO" }
                val (et, fg, bg) = est.getValue(e)
                val nota = when {
                    x.cumplido && x.cumplidoEn != null -> "<small class=\"cuando\">${b("ganadoEl", "f" to x.cumplidoEn.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)))}</small>"
                    x.jornadas.isNotEmpty() -> "<small class=\"cuando\">${b("jornadas", "n" to x.jornadas.size, "m" to (x.requeridas ?: r.dificultad))}</small>"
                    else -> ""
                }
                val sieL = if (t.isNotEmpty() && !x.cumplido) com.rutaalacima.app.ui.sie.SiEntonces.linea(ctx, mandalaR, com.rutaalacima.app.ui.sie.SiEntonces.paso(cv.casilla.id, p)) else ""
                "<tr><td class=\"num\">${p + 1}</td><td>${if (t.isNotEmpty()) esc(t) else "<span class=\"suave\">—</span>"}$nota$sieL</td>" +
                    "<td class=\"n\"><span class=\"pill\" style=\"color:$fg;background:$bg\">$et</span></td><td class=\"av\">${if (t.isNotEmpty()) "${barra(v, c)}<b>$v %</b>" else ""}</td></tr>"
            }
            val ms = if (d.codigo(i) == "CAM") emptyList() else metas[d.codigo(i)].orEmpty()
            "<section class=\"camp\">$cab<table><thead><tr><th>#</th><th>${b("subMeta")}</th><th class=\"n\">${b("estado")}</th><th class=\"av\">${b("avanceCol")}</th></tr></thead><tbody>$filas</tbody></table>" +
                (if (ms.isNotEmpty()) "<p class=\"metas\"><b>${b("metas", "a" to anioMetas)}</b> ${ms.joinToString(" · ") { esc(it) }}</p>" else "") + "</section>"
        }
        // El plan de acción de cada campamento (el «cómo»): sus tareas con casilla, la siguiente resaltada y renglones para anotar a mano
        val conPlan = planes.withIndex().filter { it.value != null }
        val paTot = conPlan.sumOf { it.value!!.second.size }; val paHechas = conPlan.sumOf { it.value!!.second.count { x -> x.h } }
        val planHtml = if (conPlan.isEmpty()) "" else "<p class=\"pa-intro\">${b("planIntro")}</p>" +
            "<div class=\"pa-res\"><div><span>${b("planTareas")}</span><b>$paTot</b></div><div><span>${b("planHechas")}</span><b>$paHechas</b></div><div><span>${b("planPorHacer")}</span><b>${paTot - paHechas}</b></div></div>" +
            "<div class=\"pa-grid\">" + conPlan.joinToString("") { (i, pl) ->
                val (titulo, ps) = pl!!; val c = col(d, i); val n = ps.size; val h = ps.count { it.h }; val sig = ps.indexOfFirst { !it.h }
                val items = ps.withIndex().joinToString("") { (k, x) ->
                    "<li class=\"${if (x.h) "hecha" else if (k == sig) "sig" else ""}\"><i class=\"pa-caja\"></i><span>${esc(x.t)}</span>${if (k == sig) "<em>${b("planSig")}</em>" else ""}</li>"
                }
                "<article class=\"pa\" style=\"--c:$c\"><header><span class=\"rumbo\" style=\"background:$c\">${Mandala.RUMBOS[i]}</span>" +
                    "<div><small>${esc(ejes[i])}</small><b>${esc(titulo.ifBlank { nombres[i] })}</b></div><span class=\"pa-cuenta\">${if (n > 0) "<b>$h</b> ${b("planDe", "n" to n)}" else ""}</span></header>" +
                    (if (n > 0) "<div class=\"pa-bar\"><i style=\"width:${Math.round(h * 100f / n)}%\"></i></div>" else "<p class=\"pa-vacio\">${b("planVacio")}</p>") +
                    "<ol class=\"pa-lista\">$items${"<li class=\"mano\"><i class=\"pa-caja\"></i><span></span></li>".repeat(if (n > 0) 2 else 3)}</ol></article>"
            } + "</div>"
        // Resumen ejecutivo: una página para ver en menos de un minuto la cumbre, cómo va cada campamento y los tres próximos pasos (igual que la web)
        data class CampEj(val i: Int, val pc: Int, val ganadas: Int, val sigSub: String, val vacias: Int, val sigTarea: String)
        val cs = (0 until Mandala.CAMPAMENTOS).mapNotNull { i -> d.casilla(i) ?: return@mapNotNull null
            val ps = (0 until Mandala.PASOS).map { p -> d.paso(i, p).trim() to d.pasoCima(i, p).cumplido }
            CampEj(i, pcts.getOrElse(i) { 0 }, ps.count { it.second }, ps.firstOrNull { it.first.isNotEmpty() && !it.second }?.first.orEmpty(), ps.count { it.first.isEmpty() },
                planes.getOrNull(i)?.second?.firstOrNull { !it.h }?.t.orEmpty()) }
        val prox = cs.sortedBy { it.pc }.take(3); val fuerte = cs.maxByOrNull { it.pc }
        // La fase de la expedición (Teoría del Viaje Transformativo), igual que la web
        val expedicion = run {
            val dt = com.rutaalacima.app.domain.model.Tvt.leer(tvt)
            val camps = (0 until Mandala.CAMPAMENTOS).filter { d.casilla(it) != null }
            if (camps.isEmpty() && d.tituloCumbre.isBlank()) return@run ""
            val escritos = camps.sumOf { i -> (0 until Mandala.PASOS).count { d.paso(i, it).isNotBlank() } }
            val hechos = camps.sumOf { i -> (0 until Mandala.PASOS).count { d.pasoCima(i, it).cumplido } }
            val conquistados = camps.count { i -> (0 until Mandala.PASOS).all { d.pasoCima(i, it).cumplido } }
            val e = com.rutaalacima.app.domain.model.Tvt.estado(com.rutaalacima.app.domain.model.Tvt.evAnio(d.tituloCumbre.isNotBlank(), camps.size, escritos, hechos, conquistados, dt), dt)
            com.rutaalacima.app.ui.ruta.TvtInforme.bloque(ctx, if (anio != null) ctx.getString(com.rutaalacima.app.R.string.tvt_expedicion, anio) else periodo, "brujula", e)
        }
        val resumenEj = "<section class=\"ej\"><h2 class=\"ej-tit\">${b("ejTit")}<small>${b("ejSub")}</small></h2><p class=\"cumbre\">${esc(d.tituloCumbre)}</p>" +
            "<div class=\"kpis\"><div class=\"kpi\"><span>${b("avance")}</span><b>$pctC %</b></div><div class=\"kpi\"><span>${b("escritos")}</span><b>${b("de64", "n" to pr.escritos)}</b></div>" +
            "<div class=\"kpi\"><span>${b("ganados")}</span><b>${b("de64", "n" to pr.hechos)}</b></div><div class=\"kpi\"><span>${b("ejTareas")}</span><b>$paHechas / $paTot</b></div></div>" + expedicion +
            (if (cs.isEmpty()) "<p class=\"ej-bien\">${b("ejSinCamps")}</p>" else
                "<h3 class=\"ej-h\">${b("ejCamps")}</h3><div class=\"ej-camps\">" + cs.joinToString("") { x -> val c = col(d, x.i)
                    "<div class=\"ej-c\"><span class=\"rumbo\" style=\"background:$c\">${Mandala.RUMBOS[x.i]}</span><b>${esc(nombres[x.i])}</b><span class=\"bar\"><i style=\"width:${x.pc}%;background:$c\"></i></span><em>${x.pc} %</em></div>" } + "</div>" +
                "<h3 class=\"ej-h\">${b("ejPasos")}</h3><ol class=\"ej-prio\">" + prox.joinToString("") { x ->
                    "<li><div><small>${esc(ejes[x.i])} · ${b("ejCampInfo", "p" to x.pc, "g" to x.ganadas)}</small><b>${esc(nombres[x.i])}</b><span>" +
                        (if (x.sigSub.isNotEmpty()) "<b class=\"ej-l\">${b("ejSigSub")}</b> ${esc(x.sigSub)}" else if (x.vacias > 0) b("ejEscribe") else "") + "</span>" +
                        (if (x.sigTarea.isNotEmpty()) "<em><b class=\"ej-l\">${b("ejSigTarea")}</b> ${esc(x.sigTarea)}</em>" else "") + "</div></li>" } + "</ol>" +
                (fuerte?.takeIf { it.pc > 0 }?.let { "<p class=\"ej-bien\"><b>${b("ejFuerte")}</b> ${esc(nombres[it.i])} (${it.pc} %).</p>" } ?: "")) +
            "<p class=\"ej-bien\"><b>${b("ejRitmo")}</b> ${b("ritmo", "t" to r.tramo + 1, "d" to r.dificultad)}.</p></section><div class=\"salto\"></div>"
        val parrafos = carta.split(Regex("\n+")).map { it.trim() }.filter { it.isNotEmpty() }.joinToString("") { "<p>${esc(it)}</p>" }
        val listaAnhelos = anhelos.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val cartaHtml = "<section class=\"carta\">" + (if (palabra.isNotBlank()) "<p class=\"palabra\"><small>${b("palabra", "a" to anioMetas)}</small>${esc(palabra.trim())}</p>" else "") +
            (if (listaAnhelos.isNotEmpty()) "<div class=\"anhelos\"><small>${b("anhelos")}</small><ul>${listaAnhelos.joinToString("") { "<li>${esc(it)}</li>" }}</ul></div>" else "") +
            com.rutaalacima.app.ui.sie.SiEntonces.informe(ctx, sieR, com.rutaalacima.app.ui.sie.SiEntonces.anio(anioMetas), ctx.getString(com.rutaalacima.app.R.string.sie_inf_anio, anioMetas)) +
            "<div class=\"carta-papel\"><small>${b("carta", "a" to anioMetas)}</small>" +
            (if (parrafos.isNotEmpty()) parrafos else "<p class=\"suave\">${b("sinCarta", "a" to anioMetas)}</p><div class=\"renglones\">${"<i></i>".repeat(6)}</div>") + "</div></section>"
        val firma = "<section class=\"firma\"><p class=\"compromiso\">${b("compromiso")} <b>${esc(d.tituloCumbre)}</b></p>" +
            TapasInforme.controlFirmas(ctx, "brujula", "Brújula 1·9·81 · $periodo", fecha, "#6B2A1A") + "</section>"
        val ritmoTxt = if (r.adelanto >= 0) b("adelante", "n" to nf.format(r.adelanto)) else b("atras", "n" to nf.format(-r.adelanto))
        val css = """*{box-sizing:border-box}body{font:13.5px/1.55 sans-serif;color:#1D2427;margin:0;background:#fff;-webkit-print-color-adjust:exact;print-color-adjust:exact}
            .cuerpo{padding:0}h2{display:flex;align-items:center;gap:12px;font:600 17px Georgia,serif;color:#6B2A1A;margin:16px 0 8px;break-after:avoid}
            h2 span{font:500 12px sans-serif;color:#86683A;letter-spacing:.1em}h2::after{content:"";flex:1;border-top:.5px solid #D9CBB0;margin-left:6px}
            .kpis{display:grid;grid-template-columns:repeat(4,1fr);border-top:.5px solid #D9CBB0;border-bottom:.5px solid #D9CBB0}
            .kpi{padding:6px 10px;border-left:.5px solid #E8DCC4}.kpi:first-child{border-left:0;padding-left:0}
            .kpi span{display:block;font-size:9.5px;letter-spacing:.12em;text-transform:uppercase;color:#86683A}.kpi b{display:block;margin-top:2px;font:600 18px Georgia,serif;color:#1D2427}
            .barra{height:4px;border-radius:4px;background:#EEF1F2;overflow:hidden;margin:8px 0 4px}.barra i{display:block;height:100%;background:#C9973B}
            .ritmo{margin:8px 0 0;padding:6px 12px;border:.5px solid #E8DCC4;border-radius:8px;background:#FDFBF7;font-size:11.5px}.ritmo p{margin:1px 0}
            .g9{display:grid;grid-template-columns:repeat(3,1fr);gap:2.5px;background:#1D2427;border:2.5px solid #1D2427;break-inside:avoid;margin:0 auto}
            .g9b{display:grid;grid-template-columns:repeat(3,1fr);gap:1px;background:#9AA3A7}
            .g9c{aspect-ratio:1;background:#fff;display:flex;align-items:center;justify-content:center;padding:4px;overflow:hidden;text-align:center}
            .g9c span{font-size:8.5px;line-height:1.2;word-break:break-word;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:6;overflow:hidden}
            .g9c.cab{background:#FBF8F2}.g9c.cum{background:#F4E9DC}.g9c.cum span{font-size:7.5px;-webkit-line-clamp:9}
            .v9{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;break-inside:avoid;max-width:150mm;margin:0 auto}
            .t9{position:relative;aspect-ratio:1;border-radius:14px;overflow:hidden;background:color-mix(in srgb,var(--c) 12%,#fff);border:1px solid color-mix(in srgb,var(--c) 30%,#DCE2E4)}
            .t9.cum{box-shadow:0 0 0 3px #C9973B;border-color:#C9973B}
            .t9-rumbo,.t9-chip{position:absolute;top:8px;left:8px;min-width:26px;height:22px;padding:0 7px;border-radius:11px;background:var(--c);color:#fff;font:700 10.5px/22px sans-serif;text-align:center}
            .t9-chip{background:#6B2A1A;letter-spacing:.06em;text-transform:uppercase}
            .t9-pct{position:absolute;top:8px;right:8px;height:22px;padding:0 8px;border-radius:11px;background:#fff;color:#1D2427;font:700 11px/22px sans-serif;box-shadow:0 1px 3px rgb(0 0 0/.2)}
            .t9-pie{position:absolute;left:0;right:0;bottom:0;padding:26px 10px 9px;display:grid;gap:2px}
            .t9-pie b{font:600 11px/1.25 Georgia,serif;color:var(--c);display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:3;overflow:hidden}.t9.cum .t9-pie b{font-size:9.5px;-webkit-line-clamp:5}
            .t9-pie small{font-size:10px;color:#5A666B}.t9-bar{display:block;height:4px;border-radius:2px;background:color-mix(in srgb,var(--c) 18%,#fff);overflow:hidden;margin-top:4px}.t9-bar i{display:block;height:100%;background:var(--c)}
            .camp{border:1px solid #E8DCC4;border-radius:10px;padding:12px 14px;margin:10px 0;break-inside:avoid}
            .camp header{display:grid;grid-template-columns:auto 1fr auto;gap:12px;align-items:center;margin-bottom:8px}.camp header b{display:block;font:600 15px Georgia,serif}.camp header small{display:block;color:#5A666B;font-size:11.5px}
            .rumbo{min-width:34px;height:34px;padding:0 6px;border-radius:10px;color:#fff;display:grid;place-items:center;font-weight:700;font-size:12px}.pct{font:600 18px Georgia,serif}
            .camp-bar{margin:-2px 0 10px}.camp-bar small{display:block;margin-top:4px;font-size:11.5px;color:#5A666B}
            table{width:100%;border-collapse:collapse}th,td{padding:5px 7px;border-bottom:1px solid #EEF1F2;text-align:left;vertical-align:top}thead th{font:500 10.5px sans-serif;color:#5A666B;text-transform:uppercase;letter-spacing:.05em}
            tr{break-inside:avoid}.num{width:24px;color:#5A666B}.n{text-align:right;white-space:nowrap}.pill{display:inline-block;padding:2px 10px;border-radius:999px;font-size:11px;font-weight:600}
            .cuando{display:block;font-size:10.5px;color:#5A666B}.suave,.vacio{color:#5A666B}.metas{margin:8px 0 0;font-size:12px}
            .bar{display:inline-block;width:100%;height:6px;border-radius:3px;background:#EEF1F2;overflow:hidden;vertical-align:middle}.bar i{display:block;height:100%;border-radius:3px}
            td.av,th.av{width:140px;white-space:nowrap}td.av .bar{width:86px;margin-right:8px}td.av b{font-size:12px;display:inline-block;min-width:36px;text-align:right}
            .carta{break-inside:avoid}.carta small{display:block;font:500 11px sans-serif;letter-spacing:.1em;text-transform:uppercase;color:#86683A;margin-bottom:6px}
            .palabra{margin:0 0 14px;font:600 22px Georgia,serif;color:#6B2A1A}.anhelos{margin:0 0 14px}.anhelos ul{margin:0;padding-left:18px}
            .carta-papel{padding:20px 24px;border-radius:12px;background:#FBF8F2;border:1px solid #E8DCC4;font:400 14px/1.7 Georgia,serif}.carta-papel p{margin:0 0 10px}
            .renglones i{display:block;height:30px;border-bottom:1px solid #D9CBB0}
            .firma{margin-top:18px;break-inside:avoid}.compromiso{margin:0 0 18px;font-size:14px}.compromiso b{font-family:Georgia,serif;color:#6B2A1A}
            .control{border:1px solid #6B2A1A;border-radius:12px;overflow:hidden}
            .control-cab{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap;padding:10px 16px;background:#FBF8F2;color:#6B2A1A;border-bottom:1px solid #6B2A1A;font-size:11px;letter-spacing:.06em;text-transform:uppercase}.control-cab span:first-child{font-weight:700}
            .control table{table-layout:fixed}.control th,.control td{border-bottom:1px solid #E8DCC4;border-right:1px solid #E8DCC4;padding:8px 12px}
            .control th:last-child,.control td:last-child{border-right:0}.control tbody tr:last-child th,.control tbody tr:last-child td{border-bottom:0}
            .control thead th{background:#FBF8F2;color:#86683A}.control thead th:first-child{width:28%}.control thead th.fe{width:18%}
            .control tbody th{background:#FBF8F2;font-weight:400}.control tbody th b{display:block;font:600 14px Georgia,serif;color:#6B2A1A}.control tbody th small{display:block;margin-top:2px;font-size:11px;color:#5A666B}
            .control tbody td{height:70px}.nota{margin-top:16px;padding-top:10px;border-top:1px solid #DCE2E4;font-size:11px;color:#5A666B}
            .salto{break-before:page}
            .ej-tit{font:600 24px Georgia,serif;color:#6B2A1A;margin:0 0 12px;display:block}.ej-tit small{display:block;font:400 12.5px sans-serif;color:#5A666B;margin-top:2px}.ej .cumbre{margin:0 0 12px;padding:2px 0 2px 14px;border-left:3px solid #B08A3E;font:italic 600 17px/1.4 Georgia,serif;color:#6B2A1A}
            .ej-h{font:600 16px Georgia,serif;color:#6B2A1A;margin:16px 0 8px}.ej-camps{display:grid;grid-template-columns:1fr 1fr;gap:6px 18px}
            .ej-c{display:grid;grid-template-columns:22px 1fr 90px 38px;gap:8px;align-items:center;font-size:12px}.ej-c b{font-weight:500;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.ej-c em{font-style:normal;font-weight:700;text-align:right}
            .ej-c .rumbo{min-width:22px;width:22px;height:22px;padding:0;font-size:9px;border-radius:6px}
            .ej-prio{list-style:none;counter-reset:p;margin:0;padding:0;display:grid;gap:8px}.ej-prio li{counter-increment:p;display:grid;grid-template-columns:30px 1fr;gap:10px;padding:10px 12px;border:1px solid #E8DCC4;border-radius:12px;break-inside:avoid}
            .ej-prio li:before{content:counter(p);width:28px;height:28px;border-radius:50%;display:grid;place-items:center;background:#6B2A1A;color:#fff;font:600 14px Georgia,serif}
            .ej-prio small{display:block;font-size:10.5px;text-transform:uppercase;letter-spacing:.05em;color:#5A666B}.ej-prio li>div>b{display:block;font-size:14px;margin:1px 0}.ej-prio span{display:block;font-size:12.5px}.ej-prio em{display:block;font-style:normal;font-size:12px;color:#1D4535;margin-top:3px}.ej-l{font-weight:600}
            .ej-bien{font-size:12.5px;margin:10px 0 0}""" + TapasInforme.CSS_PLAN
        val rtl = Locale.getDefault().language == "ar"
        // El resumen ejecutivo es un PDF aparte (dos páginas): el resumen y la Brújula 9×9. El informe completo no lo repite («Cómo voy» ya lo cuenta).
        if (resumen) {
            val pie = esc(InformeFinanciero.textos(ctx).ej("pieBru", "p" to periodo, "f" to fecha))
            return "<!doctype html><html lang=\"${Locale.getDefault().language}\"${if (Locale.getDefault().language == "ar") " dir=\"rtl\"" else ""}><head><meta charset=\"utf-8\"><style>$css</style></head><body>" +
                "<div class=\"cuerpo\">$resumenEj${h2(b("imagen"))}${grilla(d, nombres)}<div class=\"nota\">$pie</div></div></body></html>"
        }
        val cuerpo = "<div class=\"cuerpo\">" + h2(b("comoVoy")) +
            "<div class=\"kpis\"><div class=\"kpi\"><span>${b("avance")}</span><b>$pctC %</b></div><div class=\"kpi\"><span>${b("escritos")}</span><b>${b("de64", "n" to pr.escritos)}</b></div>" +
            "<div class=\"kpi\"><span>${b("ganados")}</span><b>${b("de64", "n" to pr.hechos)}</b></div><div class=\"kpi\"><span>${b("evidencias")}</span><b>${d.evidencias}</b></div></div>" +
            "<div class=\"barra\"><i style=\"width:$pctC%\"></i></div>" +
            "<div class=\"ritmo\"><p><b>${b("altura", "mm" to NumberFormat.getNumberInstance().format(r.mm))}</b></p><p>${b("ritmo", "t" to r.tramo + 1, "d" to r.dificultad)} · $ritmoTxt</p>" +
            (if (d.confluencias > 0) "<p>${b("confluencias", "n" to d.confluencias)}</p>" else "") +
            (if (d.enNiebla > 0) "<p>${b("niebla", "n" to d.enNiebla, "d" to Travesia.NIEBLA_DIAS)}</p>" else "") + "</div>" +
            expedicion + "<section>${h2(b("mis9"))}$vista9</section>" +
            "<div class=\"salto\"></div>${h2(b("imagen"))}${grilla(d, nombres)}" +
            "<div class=\"salto\"></div>${h2(b("campamentos"))}$camps" +
            (if (planHtml.isNotEmpty()) "<div class=\"salto\"></div>${h2(b("planTit"))}$planHtml" else "") +
            "<div class=\"salto\"></div>${h2(b("carta", "a" to anioMetas))}$cartaHtml${h2(b("miFirma"))}$firma<div class=\"nota\">${b("nota")}</div></div>"
        val html = "<!doctype html><html lang=\"${Locale.getDefault().language}\"${if (rtl) " dir=\"rtl\"" else ""}><head><meta charset=\"utf-8\"><style>$css</style></head><body>$cuerpo</body></html>"
        val por = TapasInforme.Portada(tx.tapa("metodo"), tx.bru("sobre"), "${esc(tx.bru("titulo"))}<br>1·9·81", if (anio != null) "$anio" else tx.bru("general"),
            tx.tapa("miCumbre"), esc(d.tituloCumbre),
            listOf(tx.tapa("titular") to nombre.ifBlank { "—" }, tx.tapa("periodo") to periodo, tx.tapa("emitido") to fecha, tx.bru("pctGeneral") to "$pctC %"))
        return TapasInforme.envolver(ctx, html, TapasInforme.Tema.BURDEOS, "SuRoute · Brújula 1·9·81 · $periodo", tx.bru("titulo"), por,
            TapasInforme.contraRuta(tx, tx.tapa("msjBrujula")))
    }
}
