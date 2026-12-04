package com.rutaalacima.app.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.data.local.PerfilEntity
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
        .tapa-mapa::after{content:"";position:absolute;inset:0;background:radial-gradient(ellipse 70% 55% at 50% 48%,rgb(var(--trgb)/.88) 0,rgb(var(--trgb)/.55) 55%,rgb(var(--trgb)/.15) 100%)}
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
        .contra-pie img{height:30px}.contra-pie span{font:500 10px sans-serif;letter-spacing:.18em;text-transform:uppercase;color:#E8C98A}"""

    /** Encabezado y pie de cada hoja (cajas de margen de @page) y las tapas sin márgenes. */
    private fun pagina(izq: String, der: String, acento: String): String {
        fun q(x: String) = x.replace("\"", "").replace("\\", "")
        return """@page{size:A4;margin:18mm 16mm 18mm;
            @top-left{content:"${q(izq)}";font:500 8pt sans-serif;letter-spacing:.08em;text-transform:uppercase;color:#86683A;vertical-align:bottom;padding-bottom:3mm;border-bottom:.5pt solid #E8DCC4}
            @top-right{content:"${q(der)}";font:italic 500 8.5pt Georgia,serif;color:$acento;vertical-align:bottom;padding-bottom:3mm;border-bottom:.5pt solid #E8DCC4}
            @bottom-left{content:"Método Ruta a la Cima";font:400 7.5pt sans-serif;color:#5A666B;vertical-align:top;padding-top:3mm;border-top:.5pt solid #E8DCC4}
            @bottom-right{content:counter(page) " / " counter(pages);font:600 8pt sans-serif;color:$acento;vertical-align:top;padding-top:3mm;border-top:.5pt solid #E8DCC4}}
            @page tapa{margin:0;@top-left{content:none;border:0}@top-right{content:none;border:0}@bottom-left{content:none;border:0}@bottom-right{content:none;border:0}}
            .tapa{page:tapa;width:210mm;height:296.5mm;break-after:page}.tapa.contra{break-after:auto;break-before:page}"""
    }

    private fun logo(ctx: Context) = "data:image/svg+xml;base64," + Base64.encodeToString(asset(ctx, "logo-crema.svg").toByteArray(), Base64.NO_WRAP)

    /** [titulo], [lema] y [cita] pueden llevar <br>; lo demás se escapa. */
    fun portada(ctx: Context, p: Portada): String {
        val mapa = asset(ctx, "mapa.svg")
        return "<section class=\"tapa\"><div class=\"tapa-mapa\">$mapa</div><div class=\"tapa-in\">" +
            "<header><img src=\"${logo(ctx)}\" alt=\"SuRoute\"><span>${esc(p.lado)}</span></header>" +
            "<div class=\"tapa-centro\"><p class=\"tapa-sobre\">${esc(p.sobre)}</p><h1>${p.titulo}</h1>" +
            (if (p.anio.isNotBlank()) "<p class=\"tapa-anio\">${esc(p.anio)}</p>" else "") + "<i class=\"tapa-regla\"></i>" +
            (if (p.cita.isNotBlank()) "<blockquote><small>${esc(p.citaTit)}</small>${p.cita}</blockquote>" else "") + "</div>" +
            "<dl class=\"tapa-ficha\">" + p.ficha.joinToString("") { (a, b) -> "<div><dt>${esc(a)}</dt><dd>${esc(b)}</dd></div>" } + "</dl></div></section>"
    }
    fun contra(ctx: Context, c: Contra): String = "<section class=\"tapa contra\"><div class=\"tapa-mapa\">${asset(ctx, "mapa.svg")}</div><div class=\"tapa-in\"><div class=\"tapa-centro\">" +
        "<svg class=\"contra-sello\" viewBox=\"0 0 64 64\" aria-hidden=\"true\"><circle cx=\"32\" cy=\"30\" r=\"24\" fill=\"none\" stroke=\"#F0D9A6\" stroke-width=\"2.4\" stroke-dasharray=\"140 12\" transform=\"rotate(100 32 30)\"/><circle cx=\"32\" cy=\"57\" r=\"3.2\" fill=\"#C9973B\"/></svg>" +
        "<p class=\"tapa-sobre\">${esc(c.sobre)}</p><p class=\"contra-lema\">${c.lema}</p><i class=\"tapa-regla\"></i><p class=\"contra-msj\">${esc(c.msj)}</p><p class=\"contra-firma\">${esc(c.firma)}</p></div>" +
        "<footer class=\"contra-pie\"><img src=\"${logo(ctx)}\" alt=\"SuRoute\"><span>suroute.com · Método Ruta a la Cima</span></footer></div></section>"

    /** Pone la portada al comienzo del documento, la contraportada al final, y el encabezado y pie en cada hoja. */
    fun envolver(ctx: Context, html: String, tema: Tema, cabIzq: String, cabDer: String, p: Portada, c: Contra?): String {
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
    /** Lee el perfil (el titular y su cumbre), arma el HTML y abre el diálogo de impresión («Guardar como PDF»). */
    fun imprimir(ctx: Context, nombre: String, armar: suspend (PerfilEntity) -> String) {
        CoroutineScope(Dispatchers.Main).launch {
            val p = runCatching { (ctx.applicationContext as RutaApp).container.perfil.perfil.first() }.getOrNull() ?: PerfilEntity()
            val html = armar(p)
            val w = WebView(ctx); vista = w
            w.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                    pm.print(nombre, view.createPrintDocumentAdapter(nombre), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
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
        return envolver(ctx, html, Tema.BURDEOS, "SuRoute · ${tx.tapa("infRuta")} · $periodo", titulo, por, contraRuta(tx, tx.tapa("msjRuta")))
    }
}
