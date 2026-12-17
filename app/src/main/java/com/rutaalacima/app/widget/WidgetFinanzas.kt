package com.rutaalacima.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.notificaciones.AvisosMensajes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle as EstiloFecha
import java.util.Locale

/**
 * «Ascenso financiero»: lo que va del mes en ingresos, gastos, ahorro, inversión y Dar, y un toque para anotar cada uno
 * (abre el día de hoy con ese tipo listo y el teclado en el monto). Las cifras van ocultas: el ojo las muestra 30 segundos.
 * Si las finanzas tienen PIN o cifrado, nunca salen aquí. Igual que el widget del iPhone.
 */
class WidgetFinanzas : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val c = (context.applicationContext as RutaApp).container
        val fin = runCatching { DatosWidget.finanzas(c) }.getOrNull() ?: DatosWidget.Fin(null, false)
        val hasta = DatosWidget.prefs(context).getLong("ver_plata_hasta", 0L)
        val ver = fin.mes != null && System.currentTimeMillis() < hasta
        val mes = LocalDate.now().month.getDisplayName(EstiloFecha.FULL_STANDALONE, Locale.getDefault()).replaceFirstChar { it.titlecase() }
        val nombres = listOf(R.string.cu_ing, R.string.cu_gas, R.string.cu_aho, R.string.cu_inv, R.string.cu_gen).map { context.getString(it) }
        val tx = Textos(
            titulo = context.getString(R.string.cu_titulo) + " · " + mes,
            nombres = nombres,
            libre = context.getString(R.string.widget_fin_libre),
            ver = context.getString(R.string.widget_fin_ver),
            ocultar = context.getString(R.string.widget_fin_ocultar),
            protegido = context.getString(R.string.widget_fin_protegido),
            anotar = context.getString(R.string.widget_fin_anotar),
        )
        val m = fin.mes
        val montos = if (m == null) null else listOf(m.ing, m.gas, m.aho, m.inv, m.gen, m.disponible).map { Cuentas.formato(it, m.moneda) }
        provideContent { ContenidoFinanzas(tx, montos, ver, fin.protegido) }
    }

    internal data class Textos(val titulo: String, val nombres: List<String>, val libre: String, val ver: String, val ocultar: String, val protegido: String, val anotar: String)

    companion object {
        suspend fun actualizar(context: Context) = runCatching { WidgetFinanzas().updateAll(context) }
        /** Los tipos en el orden del Ascenso (los mismos códigos de la web y el iPhone). */
        val TIPOS = listOf("ing", "gas", "aho", "inv", "gen")
        /** Pide a la app abrir el día de hoy para anotar [tipo]. */
        const val EXTRA_ANOTAR = "anotar"
    }
}

private val Papel = Color(0xFFFFFFFF)
private val Tinta = Color(0xFF1D2427)
private val Suave = Color(0xFF5A666B)
private val Oro = Color(0xFF86683A)
private val OroSuave = Color(0xFFF3EAD8)
private val Burdeos = Color(0xFF6B2A1A)
/** Los colores de cada tipo (los del Ascenso). */
private val COLORES = listOf(Color(0xFF2F7D4F), Color(0xFFB3261E), Color(0xFF1F6F8B), Color(0xFF6B4FA0), Color(0xFFC98A12))

private fun anotar(ctx: Context, tipo: String) = Intent(ctx, MainActivity::class.java)
    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    .setData(android.net.Uri.parse("rutacima://anotar/$tipo"))   // un Intent distinto por tipo (si no, Android reusa el primero)
    .putExtra(AvisosMensajes.EXTRA_IR_A, "finanzas?nivel=" + android.net.Uri.encode("d:" + LocalDate.now()))
    .putExtra(WidgetFinanzas.EXTRA_ANOTAR, tipo)

@Composable
private fun ContenidoFinanzas(tx: WidgetFinanzas.Textos, montos: List<String>?, ver: Boolean, protegido: Boolean) {
    val ctx = androidx.glance.LocalContext.current
    val alto = LocalSize.current.height
    Column(GlanceModifier.fillMaxSize().cornerRadius(22.dp).background(ColorProvider(Papel)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tx.titulo, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = ColorProvider(Oro), fontWeight = FontWeight.Bold, fontSize = 12.sp))
            // El ojo: muestra las cifras 30 segundos (con PIN o cifrado, abre el Ascenso para entrar con la huella)
            val accionOjo = if (protegido || montos == null) actionStartActivity(Intent(ctx, MainActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(AvisosMensajes.EXTRA_IR_A, "finanzas"))
                else actionRunCallback<VerPlataAccion>()
            Box(GlanceModifier.height(36.dp).cornerRadius(18.dp).background(ColorProvider(OroSuave)).padding(horizontal = 12.dp).clickable(accionOjo),
                contentAlignment = Alignment.Center) {
                Text(if (protegido) "🔒" else if (ver) tx.ocultar else tx.ver, style = TextStyle(color = ColorProvider(Burdeos), fontWeight = FontWeight.Bold, fontSize = 12.sp))
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        if (protegido) Text(tx.protegido, maxLines = 2, style = TextStyle(color = ColorProvider(Suave), fontSize = 12.sp))
        // Una fila por tipo: su punto de color, su nombre, lo del mes (u oculto) y + para anotar
        val filas = if (alto >= 200.dp) 5 else if (alto >= 150.dp) 3 else 2
        WidgetFinanzas.TIPOS.take(filas).forEachIndexed { i, t ->
            Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp).clickable(actionStartActivity(anotar(ctx, t))), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(10.dp).cornerRadius(5.dp).background(ColorProvider(COLORES[i]))) {}
                Spacer(GlanceModifier.width(8.dp))
                Text(tx.nombres[i], maxLines = 1, modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(Tinta), fontSize = 13.sp))
                if (!protegido) Text(if (ver && montos != null) montos[i] else "•••••", maxLines = 1,
                    style = TextStyle(color = ColorProvider(Tinta), fontWeight = FontWeight.Medium, fontSize = 13.sp))
                Spacer(GlanceModifier.width(8.dp))
                Box(GlanceModifier.size(30.dp).cornerRadius(15.dp).background(ColorProvider(OroSuave)), contentAlignment = Alignment.Center) {
                    Text("+", style = TextStyle(color = ColorProvider(Burdeos), fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center))
                }
            }
        }
        // Si hay espacio de sobra: lo que queda libre del mes
        if (filas == 5 && alto >= 250.dp && !protegido) {
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tx.libre, modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(Suave), fontSize = 12.sp))
                Text(if (ver && montos != null) montos[5] else "•••••", style = TextStyle(color = ColorProvider(Burdeos), fontWeight = FontWeight.Bold, fontSize = 14.sp))
            }
        }
    }
}

/** El ojo: muestra las cifras 30 segundos y las vuelve a ocultar solo. */
class VerPlataAccion : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val p = DatosWidget.prefs(context)
        val ahora = System.currentTimeMillis()
        val viendo = ahora < p.getLong("ver_plata_hasta", 0L)
        p.edit().putLong("ver_plata_hasta", if (viendo) 0L else ahora + DatosWidget.SEG_VER_PLATA * 1000).apply()
        WidgetFinanzas().update(context, glanceId)
        if (!viendo) (context.applicationContext as RutaApp).container.appScope.launch {
            delay(DatosWidget.SEG_VER_PLATA * 1000 + 500)
            WidgetFinanzas().update(context, glanceId)
        }
    }
}

class WidgetFinanzasReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetFinanzas()
}
