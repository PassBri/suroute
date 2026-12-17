package com.rutaalacima.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.rutaalacima.app.MainActivity
import com.rutaalacima.app.R
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.notificaciones.AvisosMensajes

/**
 * «Mi Brújula»: la cumbre y, meta por meta (los campamentos de la Brújula del año), sus sub-metas con las jornadas que
 * llevan. Un toque suma la jornada de hoy (y al juntar las que pide, la sub-meta queda ganada); ‹ › cambian de meta.
 * Igual que el widget del iPhone.
 */
class WidgetBrujula : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val c = (context.applicationContext as RutaApp).container
        val b = runCatching { DatosWidget.brujula(c) }.getOrNull() ?: DatosWidget.Brujula(null, "", emptyList())
        val sel = if (b.camps.isEmpty()) 0 else Math.floorMod(DatosWidget.prefs(context).getInt("brujula_meta", 0), b.camps.size)
        val textos = Textos(
            titulo = b.cumbre.ifBlank { context.getString(R.string.ruta_brujula) },
            vacia = context.getString(R.string.widget_br_vacia),
            ganada = context.getString(R.string.widget_br_ganada),
            hoy = context.getString(R.string.widget_br_hoy),
            sumar = context.getString(R.string.widget_br_sumar),
            anterior = context.getString(R.string.widget_anterior),
            siguiente = context.getString(R.string.widget_siguiente),
        )
        provideContent { ContenidoBrujula(b, sel, textos) }
    }

    internal data class Textos(val titulo: String, val vacia: String, val ganada: String, val hoy: String, val sumar: String, val anterior: String, val siguiente: String)

    companion object {
        suspend fun actualizar(context: Context) = runCatching { WidgetBrujula().updateAll(context) }
    }
}

private val Papel = Color(0xFFFFFFFF)
private val Tinta = Color(0xFF1D2427)
private val Suave = Color(0xFF5A666B)
private val Oro = Color(0xFF86683A)
private val OroSuave = Color(0xFFF3EAD8)
private val Burdeos = Color(0xFF6B2A1A)
private val Linea = Color(0xFFE6DED2)

private val K_CASILLA = ActionParameters.Key<Long>("casilla")
private val K_PASO = ActionParameters.Key<Int>("paso")
private val K_MOVER = ActionParameters.Key<Int>("mover")

private fun abrirBrujula(ctx: Context) = Intent(ctx, MainActivity::class.java)
    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    .putExtra(AvisosMensajes.EXTRA_IR_A, "vision")

@Composable
private fun ContenidoBrujula(b: DatosWidget.Brujula, sel: Int, tx: WidgetBrujula.Textos) {
    val ctx = androidx.glance.LocalContext.current
    val alto = LocalSize.current.height
    val cupo = when { alto >= 300.dp -> 6; alto >= 220.dp -> 4; alto >= 160.dp -> 3; else -> 2 }
    val camp = b.camps.getOrNull(sel)
    Column(GlanceModifier.fillMaxSize().cornerRadius(22.dp).background(ColorProvider(Papel)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        // La cumbre (abre la Brújula)
        Row(GlanceModifier.fillMaxWidth().clickable(actionStartActivity(abrirBrujula(ctx))), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.logo_suroute_grueso), contentDescription = null, modifier = GlanceModifier.size(20.dp),
                colorFilter = androidx.glance.ColorFilter.tint(ColorProvider(Tinta)))
            Spacer(GlanceModifier.width(8.dp))
            Text(tx.titulo, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = ColorProvider(Oro), fontWeight = FontWeight.Bold, fontSize = 12.sp))
            val total = b.camps.sumOf { it.pasos.size }
            if (total > 0) Text("${b.camps.sumOf { it.ganados }}/$total", style = TextStyle(color = ColorProvider(Suave), fontSize = 12.sp))
        }
        Spacer(GlanceModifier.height(6.dp))
        if (camp == null) {
            Spacer(GlanceModifier.defaultWeight())
            Text(tx.vacia, modifier = GlanceModifier.clickable(actionStartActivity(abrirBrujula(ctx))),
                style = TextStyle(color = ColorProvider(Suave), fontSize = 13.sp))
            Spacer(GlanceModifier.defaultWeight())
            return@Column
        }
        // La meta: ‹ nombre 3/8 ›
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (b.camps.size > 1) Flecha("‹", tx.anterior, actionRunCallback<MoverMetaAccion>(actionParametersOf(K_MOVER to -1)))
            Column(GlanceModifier.defaultWeight().padding(horizontal = 4.dp)) {
                Text(camp.t, maxLines = 1, style = TextStyle(color = ColorProvider(Tinta), fontWeight = FontWeight.Bold, fontSize = 15.sp))
                LinearProgressIndicator(progress = camp.ganados.toFloat() / camp.pasos.size, modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                    color = ColorProvider(Burdeos), backgroundColor = ColorProvider(Linea))
            }
            Text("${camp.ganados}/${camp.pasos.size}", style = TextStyle(color = ColorProvider(Tinta), fontWeight = FontWeight.Bold, fontSize = 13.sp))
            if (b.camps.size > 1) Flecha("›", tx.siguiente, actionRunCallback<MoverMetaAccion>(actionParametersOf(K_MOVER to 1)))
        }
        Spacer(GlanceModifier.height(6.dp))
        // Sus sub-metas: primero las que faltan; un toque suma (o quita) la jornada de hoy
        val orden = camp.pasos.filterNot { it.ganado } + camp.pasos.filter { it.ganado }
        orden.take(cupo).forEach { p -> FilaPaso(camp.id, p, tx) }
        Spacer(GlanceModifier.defaultWeight())
    }
}

@Composable
private fun Flecha(t: String, desc: String, accion: androidx.glance.action.Action) {
    Box(GlanceModifier.size(36.dp).cornerRadius(18.dp).clickable(accion), contentAlignment = Alignment.Center) {
        Text(t, style = TextStyle(color = ColorProvider(Burdeos), fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center))
    }
}

@Composable
private fun FilaPaso(casilla: Long, p: DatosWidget.Paso, tx: WidgetBrujula.Textos) {
    val accion = actionRunCallback<JornadaAccion>(actionParametersOf(K_CASILLA to casilla, K_PASO to p.p))
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp).let { if (p.ganado) it else it.clickable(accion) }, verticalAlignment = Alignment.CenterVertically) {
        // La marca: ✓ ganada, ● ya tiene la de hoy, + sumar la de hoy
        val (marca, fondo, color) = when {
            p.ganado -> Triple("✓", Burdeos, Papel)
            p.hoy -> Triple("●", OroSuave, Burdeos)
            else -> Triple("+", OroSuave, Burdeos)
        }
        Box(GlanceModifier.size(28.dp).cornerRadius(14.dp).background(ColorProvider(fondo)), contentAlignment = Alignment.Center) {
            Text(marca, style = TextStyle(color = ColorProvider(color), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center))
        }
        Spacer(GlanceModifier.width(8.dp))
        Text(p.t, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = ColorProvider(if (p.ganado) Suave else Tinta), fontSize = 13.sp))
        Spacer(GlanceModifier.width(6.dp))
        Text(if (p.ganado) tx.ganada else "${minOf(p.j, p.req)}/${p.req}" + (if (p.hoy) " · " + tx.hoy else ""),
            maxLines = 1, style = TextStyle(color = ColorProvider(if (p.hoy || p.ganado) Burdeos else Suave), fontSize = 12.sp))
    }
}

/** Suma (o quita) la jornada de hoy en una sub-meta: queda en la app y se sincroniza con la web y el iPhone. */
class JornadaAccion : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val casilla = parameters[K_CASILLA] ?: return; val paso = parameters[K_PASO] ?: return
        val c = (context.applicationContext as RutaApp).container
        DatosWidget.alternarJornada(c, casilla, paso)
        WidgetBrujula().update(context, glanceId)
    }
}

/** ‹ › cambia la meta que se ve. */
class MoverMetaAccion : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val d = parameters[K_MOVER] ?: return
        val p = DatosWidget.prefs(context)
        p.edit().putInt("brujula_meta", p.getInt("brujula_meta", 0) + d).apply()
        WidgetBrujula().update(context, glanceId)
    }
}

class WidgetBrujulaReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetBrujula()
}
