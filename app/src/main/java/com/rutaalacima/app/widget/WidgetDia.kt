package com.rutaalacima.app.widget

import android.content.Context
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
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.MainActivity
import com.rutaalacima.app.R
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.domain.model.ChecklistDiario
import com.rutaalacima.app.ui.i18n.Textos
import com.rutaalacima.app.ui.planner.FechasSub
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * «Marcar el día»: los hábitos que faltan hoy, para marcarlos con un toque sin abrir la app, y lo que vence más pronto
 * (la cumbre, una meta del año o una sub-meta, con sus fechas de inicio y fin). Igual que el widget del iPhone.
 */
class WidgetDia : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val c = (context.applicationContext as RutaApp).container
        val hoy = LocalDate.now()
        val marcados = c.checklist.dia(hoy).first()
        // La lista propia de la persona (se lee aquí: el widget puede despertar la app sin pasar por la pantalla)
        val lista = ChecklistDiario.desdeJson(c.respuestas.observar(ChecklistDiario.WORKBOOK).first()[ChecklistDiario.CLAVE]) ?: ChecklistDiario.base
        val habitos = lista.map { h -> Hab(h.id, h.texto.ifBlank { context.getString(Textos.habito(h.id)) }, h.id in marcados) }
        val vence = runCatching { proximoVencimiento(c, hoy) }.getOrNull()
        val venceTxt = vence?.let { (nombre, dias) ->
            nombre to when (dias) {
                0L -> context.getString(R.string.widget_vence_hoy)
                1L -> context.getString(R.string.widget_vence_manana)
                else -> context.getString(R.string.widget_vence_en, dias.toInt())
            }
        }
        val titulo = context.getString(R.string.checklist_hoy)
        val completo = context.getString(R.string.widget_dia_completo, habitos.size)
        provideContent { ContenidoDia(titulo, habitos, venceTxt, vence?.second ?: 99, completo) }
    }

    companion object {
        /** Se llama cuando cambian los hábitos (desde la app o desde el widget). */
        suspend fun actualizar(context: Context) = runCatching { WidgetDia().updateAll(context) }

        /** Lo que vence más pronto desde hoy (nombre y días que faltan), igual que el iPhone. */
        internal suspend fun proximoVencimiento(c: AppContainer, hoy: LocalDate): Pair<String, Long>? {
            val libro = c.respuestas.observar(FechasSub.WB).first()
            fun dia(ms: Long?) = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
            fun lineas(t: String) = t.split("\n").map { it.trim() }.withIndex().filter { it.value.isNotEmpty() }
            val candidatos = mutableListOf<Pair<String, LocalDate>>()
            fun ver(nombre: String, fin: LocalDate?) { if (fin != null && nombre.isNotBlank() && !fin.isBefore(hoy)) candidatos += nombre.trim() to fin }
            c.planificador.propositos.first().forEach { p ->
                ver(p.titulo, dia(p.fechaFin))
                val fx = FechasSub.leer(libro[FechasSub.clave("p", p.id)])
                lineas(p.metasEspecificas).forEach { (n, t) -> ver(t, dia(fx[n]?.f)) }
            }
            c.planificador.todasLasMetas.first().forEach { m ->
                ver(m.titulo, dia(m.fechaFin))
                val fx = FechasSub.leer(libro[FechasSub.clave("a", m.id)])
                lineas(m.subMetas).forEach { (n, t) -> ver(t, dia(fx[n]?.f)) }
            }
            return candidatos.minByOrNull { it.second }?.let { it.first to ChronoUnit.DAYS.between(hoy, it.second) }
        }
    }
}

internal data class Hab(val id: String, val t: String, val h: Boolean)

private val Papel = Color(0xFFFFFFFF)
private val Tinta = Color(0xFF1D2427)
private val Suave = Color(0xFF5A666B)
private val Oro = Color(0xFF86683A)
private val Burdeos = Color(0xFF6B2A1A)
private val Linea = Color(0xFFE6DED2)

private val CLAVE_HABITO = ActionParameters.Key<String>("habito")

@Composable
private fun ContenidoDia(titulo: String, habitos: List<Hab>, vence: Pair<String, String>?, dias: Long, completo: String) {
    val alto = LocalSize.current.height
    val cupo = when { alto >= 300.dp -> 7; alto >= 220.dp -> 5; alto >= 160.dp -> 3; else -> 2 }
    val hechos = habitos.count { it.h }
    val faltan = habitos.filterNot { it.h }.take(cupo)
    Column(GlanceModifier.fillMaxSize().cornerRadius(22.dp).background(ColorProvider(Papel)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.logo_suroute_grueso), contentDescription = null, modifier = GlanceModifier.size(22.dp),
                colorFilter = androidx.glance.ColorFilter.tint(ColorProvider(Tinta)))
            Spacer(GlanceModifier.width(8.dp))
            Text(titulo, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = ColorProvider(Oro), fontWeight = FontWeight.Bold, fontSize = 12.sp))
            Text("$hechos/${habitos.size}", style = TextStyle(color = ColorProvider(Tinta), fontWeight = FontWeight.Bold, fontSize = 13.sp))
        }
        Spacer(GlanceModifier.height(6.dp))
        LinearProgressIndicator(progress = if (habitos.isEmpty()) 0f else hechos.toFloat() / habitos.size, modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            color = ColorProvider(Burdeos), backgroundColor = ColorProvider(Linea))
        Spacer(GlanceModifier.height(4.dp))
        if (faltan.isEmpty()) {
            Spacer(GlanceModifier.defaultWeight())
            Text("✓ $completo", style = TextStyle(color = ColorProvider(Burdeos), fontWeight = FontWeight.Bold, fontSize = 14.sp))
        } else {
            faltan.forEach { h ->
                CheckBox(
                    checked = false,
                    onCheckedChange = actionRunCallback<MarcarHabitoAccion>(actionParametersOf(CLAVE_HABITO to h.id)),
                    text = h.t, maxLines = 1,
                    style = TextStyle(color = ColorProvider(Tinta), fontSize = 14.sp),
                    colors = CheckboxDefaults.colors(checkedColor = ColorProvider(Burdeos), uncheckedColor = ColorProvider(Burdeos)),
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        if (vence != null && alto >= 140.dp) Row(GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()), verticalAlignment = Alignment.CenterVertically) {
            Text("⚑ " + vence.first, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = ColorProvider(Tinta), fontSize = 12.sp, fontWeight = FontWeight.Medium))
            Spacer(GlanceModifier.width(6.dp))
            Text(vence.second, maxLines = 1, style = TextStyle(color = ColorProvider(if (dias <= 7) Burdeos else Suave), fontSize = 12.sp))
        }
    }
}

/** Marca el hábito de hoy desde el widget (queda en la app y se sincroniza con la web y el iPhone). */
class MarcarHabitoAccion : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[CLAVE_HABITO] ?: return
        val c = (context.applicationContext as RutaApp).container
        c.checklist.alternar(LocalDate.now(), id)
        WidgetDia().update(context, glanceId)
        WidgetRuta.actualizar(context)
    }
}

class WidgetDiaReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetDia()
}
