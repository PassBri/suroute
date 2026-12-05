package com.rutaalacima.app.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.data.local.PerfilEntity
import com.rutaalacima.app.domain.model.FraseLibro
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.rutaalacima.app.ui.finanzas.InformeFinanciero

/**
 * Portada y contraportada de los informes impresos (igual que docConTapas en la web): hoja completa en el color del
 * informe (burdeos para Mi ruta y la Brújula, verde para Ascenso financiero) con el mapa de orientación dorado, y en
 * cada hoja del cuerpo un encabezado y un pie finos. El mapa y el logo están en assets/informe (también los usa el iPhone).
 */
object TapasInforme {
    enum class Tema(val tf: String, val ta: String, val tv: String, val tg: String, val trgb: String) {
        BURDEOS("#6B2A1A", "#7C3725", "#5C2215", "#5A2620", "107 42 26"),
        VERDE("#1D4535", "#275843", "#163728", "#173F3B", "29 69 53"),
    }
    class Portada(val lado: String, val sobre: String, val titulo: String, val anio: String, val citaTit: String, val cita: String, val ficha: List<Pair<String, String>>)
    class Contra(val sobre: String, val lema: String, val msj: String, val firma: String)

    private fun asset(ctx: Context, n: String) = runCatching { ctx.assets.open("informe/$n").bufferedReader().use { it.readText() } }.getOrDefault("")
    private fun esc(t: String) = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun css(t: Tema) = """.tapa{--tf:${t.tf};--ta:${t.ta};--tv:${t.tv};--tg:${t.tg};--trgb:${t.trgb};position:relative;overflow:hidden;background:var(--tf);color:#F3EDE0;display:flex;-webkit-print-color-adjust:exact;print-color-adjust:exact}
        .tapa-mapa{position:absolute;inset:0}.tapa-mapa svg{width:100%;height:100%;display:block}
        .tapa-mapa::after{content:"";position:absolute;inset:0;background:radial-gradient(ellipse 70% 55% at 50% 48%,rgba(${t.trgb.replace(" ", ",")},.88) 0,rgba(${t.trgb.replace(" ", ",")},.55) 55%,rgba(${t.trgb.replace(" ", ",")},.15) 100%)}
        .tapa .om-fondo{fill:var(--tf)}.tapa .om-abierto{fill:var(--ta);opacity:.9}.tapa .om-veg{fill:var(--tv);opacity:.9}.tapa .om-agua{fill:var(--tg);stroke:#C9973B;stroke-width:1.6;stroke-opacity:.5}
        .tapa .om-curva{fill:none;stroke:#C9973B;stroke-width:1.3;opacity:.42;stroke-linecap:round}.tapa .om-indice{stroke-width:2.4;opacity:.6}
        .tapa .om-ruta{fill:none;stroke:#F0D9A6;stroke-width:3;opacity:.55}.tapa .om-ruta text{fill:#F0D9A6;stroke:none;font:600 26px/1 sans-serif}
        .tapa-in{position:relative;z-index:1;flex:1;display:flex;flex-direction:column;padding:22mm 20mm 20mm}
        .tapa header{display:flex;align-items:center;justify-content:space-between;gap:16px;padding-bottom:16px;border-bottom:.75px solid rgb(201 151 59/.6)}
        .tapa header img{height:42px}.tapa header span{font:500 10.5px sans-serif;letter-spacing:.2em;text-transform:uppercase;color:#E8C98A}
        .tapa-centro{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:40px 0}
        .tapa-sobre{margin:0 0 14px;font:600 11px sans-serif;letter-spacing:.32em;text-transform:uppercase;color:#E8C98A}
        .tapa h1{margin:0;padding:0;border:0;font:600 58px/1.04 Georgia,serif;color:#FBF4E6;letter-spacing:-.015em}
        .tapa-anio{margin:16px 0 0;font:500 22px Georgia,serif;color:#E8C98A;letter-spacing:.12em}
        .tapa-regla{display:block;width:72px;height:2px;background:#C9973B;margin:30px auto}
        .tapa blockquote{margin:0;max-width:520px;font:italic 500 18px/1.5 Georgia,serif;color:#FBF4E6}
        .tapa blockquote small{display:block;margin-bottom:10px;font:600 10px sans-serif;font-style:normal;letter-spacing:.24em;text-transform:uppercase;color:#E8C98A}
        .tapa-ficha{display:grid;grid-template-columns:repeat(4,1fr);margin:0;border-top:.75px solid rgb(201 151 59/.6)}
        .tapa-ficha div{padding:14px 14px 0;border-left:.75px solid rgb(201 151 59/.35)}.tapa-ficha div:first-child{border-left:0;padding-left:0}
        .tapa-ficha dt{font:500 9.5px sans-serif;letter-spacing:.16em;text-transform:uppercase;color:#E8C98A}.tapa-ficha dd{margin:4px 0 0;font:600 14px Georgia,serif;color:#FBF4E6}
        .contra-sello{width:64px;height:64px;margin-bottom:22px}
        .contra-lema{margin:0;font:600 32px/1.3 Georgia,serif;color:#FBF4E6}
        .contra-msj{margin:0;max-width:500px;font:400 15px/1.7 Georgia,serif;color:#F3EDE0}
        .contra-firma{margin:26px 0 0;font:italic 600 19px Georgia,serif;color:#E8C98A}
        .contra-pie{display:flex;align-items:center;justify-content:space-between;gap:16px;padding-top:16px;border-top:.75px solid rgb(201 151 59/.6)}
        .contra-pie img{height:30px}.contra-pie span{font:500 10px sans-serif;letter-spacing:.18em;text-transform:uppercase;color:#E8C98A}
        .tapa-dueno{margin:0 0 18px;text-align:center}.tapa-dueno small{display:block;font:600 9.5px sans-serif;letter-spacing:.3em;text-transform:uppercase;color:#E8C98A}
        .tapa-dueno b{display:block;margin-top:6px;font:italic 500 26px/1.2 Georgia,serif;color:#FBF4E6}.tapa-dueno i{display:block;width:40px;height:1px;background:#C9973B;margin:12px auto 0}
        .contra-frase{margin:0;max-width:520px}.contra-frase small{display:block;margin-bottom:10px;font:600 10px sans-serif;letter-spacing:.26em;text-transform:uppercase;color:#E8C98A}
        .contra-frase p{margin:0;font:italic 500 19px/1.55 Georgia,serif;color:#FBF4E6}.contra-frase cite{display:block;margin-top:10px;font:500 12px sans-serif;font-style:normal;color:#E8C98A}
        .control{border:1px solid var(--ac,#6B2A1A);border-radius:12px;overflow:hidden;break-inside:avoid;margin-top:8px}
        .control-cab{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap;padding:10px 16px;background:#FBF8F2;color:var(--ac,#6B2A1A);border-bottom:1px solid var(--ac,#6B2A1A);font:500 11px sans-serif;letter-spacing:.06em;text-transform:uppercase}.control-cab span:first-child{font-weight:700}
        .control table{width:100%;border-collapse:collapse;table-layout:fixed;margin:0}.control th,.control td{border-bottom:1px solid #E8DCC4;border-right:1px solid #E8DCC4;padding:8px 12px;text-align:left;vertical-align:middle}
        .control th:last-child,.control td:last-child{border-right:0}.control tbody tr:last-child th,.control tbody tr:last-child td{border-bottom:0}
        .control thead th{background:#FBF8F2;font:500 11px sans-serif;color:#86683A;text-transform:uppercase;letter-spacing:.08em}.control thead th:first-child{width:28%}.control thead th.fe{width:18%}
        .control tbody th{background:#FBF8F2;font-weight:400}.control tbody th b{display:block;font:600 14px Georgia,serif;color:var(--ac,#6B2A1A)}.control tbody th small{display:block;margin-top:2px;font-size:11px;color:#5A666B;text-transform:none;letter-spacing:0}
        .control tbody td{height:74px;font:500 13px Georgia,serif;color:#1D2427}.control td.fi img{display:block;max-height:58px;max-width:100%;margin:0 auto}
        .firmas-sec{break-inside:avoid;margin-top:26px}.firmas-sec h2{margin-top:0}"""

    /** La hoja: carta (Letter) en los países que la usan (Colombia, México, Estados Unidos…), A4 en los demás (igual que la web). */
    val carta: Boolean get() = java.util.Locale.getDefault().country in setOf("US", "CO", "MX", "CA", "CL", "VE", "PH", "GT", "CR", "PA", "DO", "SV", "HN", "NI", "PR", "BO", "PE", "EC", "UY", "PY", "AR", "419")
    /** Encabezado y pie de cada hoja (cajas de margen de @page) y las tapas sin márgenes. */
    private fun pagina(izq: String, der: String, acento: String): String {
        fun q(x: String) = x.replace("\"", "").replace("\\", "")
        return """@page{size:${if (carta) "letter" else "A4"};margin:18mm 16mm 18mm;
            @top-left{content:"${q(izq)}";font:500 8pt sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#86683A;vertical-align:bottom;padding-bottom:3mm;border-bottom:.5pt solid #E8DCC4}
            @top-right{content:"${q(der)}";font:italic 500 8.5pt Georgia,serif;color:$acento;vertical-align:bottom;padding-bottom:3mm;border-bottom:.5pt solid #E8DCC4}
            @bottom-left{content:"Método Ruta a la Cima";font:400 7.5pt sans-serif;color:#5A666B;vertical-align:top;padding-top:3mm;border-top:.5pt solid #E8DCC4}
            @bottom-right{content:counter(page) " / " counter(pages);font:600 8pt sans-serif;color:$acento;vertical-align:top;padding-top:3mm;border-top:.5pt solid #E8DCC4}}
            @page tapa{margin:0;@top-left{content:none;border:0}@top-right{content:none;border:0}@bottom-left{content:none;border:0}@bottom-right{content:none;border:0}}
            .tapa{page:tapa;width:100%;height:${if (carta) "279.2mm" else "296.8mm"};break-after:page}.tapa.contra{break-after:auto;break-before:page}"""
    }

    private fun logo(ctx: Context) = "data:image/svg+xml;base64," + Base64.encodeToString(asset(ctx, "logo-crema.svg").toByteArray(), Base64.NO_WRAP)

    /** [titulo], [lema] y [cita] pueden llevar <br>; lo demás se escapa. */
    fun portada(ctx: Context, p: Portada): String {
        val mapa = asset(ctx, "mapa.svg"); val tx = InformeFinanciero.textos(ctx)
        // El nombre completo del titular va en su propia línea, elegante, sobre la ficha (no como una celda más)
        val dueno = p.ficha.firstOrNull { it.first == tx.tapa("titular") }?.second?.takeIf { it != "—" }.orEmpty()
        val ficha = p.ficha.filter { it.first != tx.tapa("titular") }
        return "<section class=\"tapa\"><div class=\"tapa-mapa\">$mapa</div><div class=\"tapa-in\">" +
            "<header><img src=\"${logo(ctx)}\" alt=\"SuRoute\"><span>${esc(p.lado)}</span></header>" +
            "<div class=\"tapa-centro\"><p class=\"tapa-sobre\">${esc(p.sobre)}</p><h1>${p.titulo}</h1>" +
            (if (p.anio.isNotBlank()) "<p class=\"tapa-anio\">${esc(p.anio)}</p>" else "") + "<i class=\"tapa-regla\"></i>" +
            (if (p.cita.isNotBlank()) "<blockquote><small>${esc(p.citaTit)}</small>${p.cita}</blockquote>" else "") + "</div>" +
            (if (dueno.isNotBlank()) "<div class=\"tapa-dueno\"><small>${esc(tx.fir("titularInforme"))}</small><b>${esc(dueno)}</b><i></i></div>" else "") +
            "<dl class=\"tapa-ficha\" style=\"grid-template-columns:repeat(${ficha.size.coerceAtLeast(1)},1fr)\">" + ficha.joinToString("") { (a, b) -> "<div><dt>${esc(a)}</dt><dd>${esc(b)}</dd></div>" } + "</dl></div></section>"
    }
    fun contra(ctx: Context, c: Contra): String = "<section class=\"tapa contra\"><div class=\"tapa-mapa\">${asset(ctx, "mapa.svg")}</div><div class=\"tapa-in\"><div class=\"tapa-centro\">" +
        "<svg class=\"contra-sello\" viewBox=\"0 0 64 64\" aria-hidden=\"true\"><circle cx=\"32\" cy=\"30\" r=\"24\" fill=\"none\" stroke=\"#F0D9A6\" stroke-width=\"2.4\" stroke-dasharray=\"140 12\" transform=\"rotate(100 32 30)\"/><circle cx=\"32\" cy=\"57\" r=\"3.2\" fill=\"#C9973B\"/></svg>" +
        "<p class=\"tapa-sobre\">${esc(c.sobre)}</p><p class=\"contra-lema\">${c.lema}</p><i class=\"tapa-regla\"></i>${fraseHtml(ctx) ?: "<p class=\"contra-msj\">${esc(c.msj)}</p>"}<p class=\"contra-firma\">${esc(c.firma)}</p></div>" +
        "<footer class=\"contra-pie\"><img src=\"${logo(ctx)}\" alt=\"SuRoute\"><span>suroute.com · Método Ruta a la Cima</span></footer></div></section>"

    /** El mensaje del día (la frase de hoy) para la contraportada. */
    private fun fraseHtml(ctx: Context): String? {
        val f = frase ?: return null
        val tx = InformeFinanciero.textos(ctx)
        val dia = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM"))
        return "<div class=\"contra-frase\"><small>${esc(tx.fir("mensajeDia"))} · ${esc(dia)}</small><p>«${esc(f.t)}»</p>" +
            (if (f.libro.isNotBlank()) "<cite>— ${esc(f.libro)}</cite>" else "") + "</div>"
    }

    /** El cuadro «Control de firmas» de una sección (ruta, brujula o fin): nombre completo, firmas subidas y la fecha
     *  de emisión cuando hay firma. Las firmas y el nombre se ponen en «Firmas y nombre» (FirmasInforme). */
    fun controlFirmas(ctx: Context, sec: String, doc: String, fecha: String, acento: String): String {
        val tx = InformeFinanciero.textos(ctx)
        val det = tx.fir(when (sec) { "brujula" -> "elaboroBru"; "fin" -> "elaboroFin"; else -> "elaboroRuta" })
        fun img(rol: String) = informe["informe#firma#$sec#$rol"].orEmpty().takeIf { it.startsWith("data:image/") }?.let { "<img src=\"$it\" alt=\"\">" }.orEmpty()
        fun fila(rol: String, d: String, n: String, f: String) = "<tr><th><b>${esc(rol)}</b><small>${esc(d)}</small></th><td>${esc(n)}</td><td class=\"fi\">$f</td><td>${if (f.isNotEmpty()) esc(fecha) else ""}</td></tr>"
        return "<div class=\"control\" style=\"--ac:$acento\"><div class=\"control-cab\"><span>${esc(tx.bru("control"))}</span><span>${esc(doc)} · ${esc(tx.bru("emitidoEl", "f" to fecha))}</span></div>" +
            "<table><thead><tr><th>${esc(tx.bru("rol"))}</th><th>${esc(tx.bru("nombre"))}</th><th>${esc(tx.bru("firmaCol"))}</th><th class=\"fe\">${esc(tx.bru("fecha"))}</th></tr></thead><tbody>" +
            fila(tx.bru("elaboro"), det, nombreActual, img("elaboro")) + fila(tx.bru("reviso"), tx.bru("revisoD"), informe["informe#reviso#$sec"].orEmpty().trim(), img("reviso")) + "</tbody></table></div>"
    }
    /** La sección «Mis firmas» lista para poner al final del cuerpo. */
    fun seccionFirmas(ctx: Context, sec: String, doc: String, fecha: String, acento: String) =
        "<section class=\"firmas-sec\"><h2>${esc(InformeFinanciero.textos(ctx).fir("misFirmas"))}</h2>${controlFirmas(ctx, sec, doc, fecha, acento)}</section>"

    /** Pone la portada al comienzo del documento, la contraportada al final, y el encabezado y pie en cada hoja. */
    fun envolver(ctx: Context, html0: String, tema: Tema, cabIzq: String, cabDer: String, p: Portada, c: Contra?, firmas: String? = null): String {
        val html = if (firmas == null) html0 else html0.replace("</body>", "$firmas</body>").let { if (it == html0) it + firmas else it }
        val estilo = "<style>${css(tema)}@media print{${pagina(cabIzq, cabDer, tema.tf)}body{margin:0!important;background:#fff!important}}</style>"
        val conEstilo = if (html.contains("</head>")) html.replaceFirst("</head>", "$estilo</head>") else estilo + html
        val i = conEstilo.indexOf("<body").let { b -> if (b < 0) -1 else conEstilo.indexOf('>', b) + 1 }
        val conPortada = if (i > 0) conEstilo.substring(0, i) + portada(ctx, p) + conEstilo.substring(i) else portada(ctx, p) + conEstilo
        return if (c == null) conPortada else conPortada.replace("</body>", contra(ctx, c) + "</body>").let { if (it == conPortada) it + contra(ctx, c) else it }
    }

    /** La contraportada de siempre para Mi ruta y la Brújula. */
    fun contraRuta(tx: InformeFinanciero.Tx, msj: String) = Contra(tx.tapa("sigue"), tx.tapa("lemaRuta"), msj, tx.tapa("firma"))
    /** La contraportada de Ascenso financiero. */
    fun contraFin(tx: InformeFinanciero.Tx, msj: String) = Contra(tx.tapa("sigue"), tx.tapa("lemaFin"), msj, tx.tapa("firma"))

    fun hoyLargo(): String = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

    private var vista: WebView? = null   // se guarda mientras imprime
    private var informe: Map<String, String> = emptyMap()
    private var frase: FraseLibro? = null
    private var nombreActual = ""
    /** Lee el perfil (el titular y su cumbre), arma el HTML y abre el diálogo de impresión («Guardar como PDF»). */
    /** El plan de acción en el informe de la Brújula: tarjetas por campamento con casillas, la siguiente tarea y renglones a mano (igual que la web y el iPhone). */
    const val CSS_PLAN = """.pa-intro{margin:0 0 12px;color:#5A666B;font-size:12.5px;max-width:64ch}.pa-res{display:grid;grid-template-columns:repeat(3,1fr);border-top:.5px solid #D9CBB0;border-bottom:.5px solid #D9CBB0;margin:0 0 14px}.pa-res div{padding:8px 14px;border-left:.5px solid #E8DCC4}.pa-res div:first-child{border-left:0;padding-left:0}.pa-res span{display:block;font-size:9.5px;letter-spacing:.12em;text-transform:uppercase;color:#86683A}.pa-res b{display:block;margin-top:2px;font:600 20px "Roboto Serif",Georgia,serif;color:#1D2427;font-variant-numeric:tabular-nums}.pa-grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:start}.pa{border:1px solid #E8DCC4;border-top:3px solid var(--c);border-radius:10px;padding:12px 14px 8px;break-inside:avoid;page-break-inside:avoid;background:#fff}.pa header{display:grid;grid-template-columns:auto 1fr auto;gap:10px;align-items:center}.pa header div small{display:block;font-size:9.5px;letter-spacing:.1em;text-transform:uppercase;color:var(--c);font-weight:700}.pa header div b{display:block;font:600 14px/1.3 "Roboto Serif",Georgia,serif;color:#1D2427}.pa .rumbo{min-width:28px;height:28px;font-size:11px;border-radius:8px}.pa-cuenta{font-size:11px;color:#5A666B;white-space:nowrap;font-variant-numeric:tabular-nums}.pa-cuenta b{font:600 18px "Roboto Serif",Georgia,serif;color:var(--c)}.pa-bar{height:3px;border-radius:3px;background:#EEF1F2;overflow:hidden;margin:10px 0 2px}.pa-bar i{display:block;height:100%;background:var(--c)}.pa-vacio{margin:10px 0 0;font-size:11.5px;color:#5A666B;font-style:italic}.pa-lista{list-style:none;margin:4px 0 0;padding:0}.pa-lista li{display:flex;align-items:flex-start;gap:10px;padding:6px 0;border-bottom:1px solid #F0EBE1;font-size:12.5px;line-height:1.4;break-inside:avoid}.pa-lista li:last-child{border-bottom:0}.pa-lista li span{flex:1;min-width:0}.pa-caja{position:relative;flex:none;width:14px;height:14px;margin-top:2px;border:1.5px solid var(--c);border-radius:3px;background:#fff}.pa-lista li.hecha .pa-caja{background:var(--c)}.pa-lista li.hecha .pa-caja::after{content:"";position:absolute;left:3.5px;top:.5px;width:3.5px;height:7.5px;border:solid #fff;border-width:0 1.8px 1.8px 0;transform:rotate(45deg)}.pa-lista li.hecha span{color:#5A666B}.pa-lista li.sig span{font-weight:600;color:#1D2427}.pa-lista em{flex:none;font-style:normal;font-size:9px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:#86683A;background:#FBEFD8;border-radius:999px;padding:2px 8px;margin-top:1px}.pa-lista li.mano{min-height:30px;border-bottom:1px dotted #CDBF9F}.pa-lista li.mano:last-child{border-bottom:1px dotted #CDBF9F}.pa-lista li.mano .pa-caja{margin-top:10px;border-color:#D9CBB0}"""

    fun imprimir(ctx: Context, nombre: String, armar: suspend (PerfilEntity) -> String) {
        CoroutineScope(Dispatchers.Main).launch {
            val c = (ctx.applicationContext as RutaApp).container
            val p0 = runCatching { c.perfil.perfil.first() }.getOrNull() ?: PerfilEntity()
            informe = runCatching { c.respuestas.cargar("informe") }.getOrDefault(emptyMap())
            frase = runCatching { c.frases.delDia() }.getOrNull()
            // El nombre completo de «Firmas y nombre» manda sobre el nombre del perfil en todos los informes
            nombreActual = informe["informe#nombre"]?.trim()?.takeIf { it.isNotEmpty() } ?: p0.nombre.trim()
            val p = p0.copy(nombre = nombreActual)
            val html = armar(p)
            val w = WebView(ctx); vista = w
            w.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    pm.print(nombre, view.createPrintDocumentAdapter(nombre), PrintAttributes.Builder().setMediaSize(if (carta) PrintAttributes.MediaSize.NA_LETTER else PrintAttributes.MediaSize.ISO_A4).build())
                }
            }
            w.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
        }
    }

    /** Un informe de Mi ruta (año, mes o día) con las portadas en burdeos. */
    fun ruta(ctx: Context, html: String, p: PerfilEntity, titulo: String, periodo: String): String {
        val tx = InformeFinanciero.textos(ctx)
        val por = Portada(tx.tapa("metodo"), tx.tapa("infRuta"), esc(titulo), periodo, tx.tapa("miCumbre"), esc(p.cumbreFrase),
            listOf(tx.tapa("titular") to p.nombre.ifBlank { "—" }, tx.tapa("periodo") to titulo, tx.tapa("emitido") to hoyLargo(), tx.tapa("documento") to tx.tapa("infRuta")))
        return envolver(ctx, html, Tema.BURDEOS, "SuRoute · ${tx.tapa("infRuta")} · $periodo", titulo, por, contraRuta(tx, tx.tapa("msjRuta")),
            seccionFirmas(ctx, "ruta", "${tx.fir("secRuta")} · $titulo", hoyLargo(), Tema.BURDEOS.tf))
    }
}
