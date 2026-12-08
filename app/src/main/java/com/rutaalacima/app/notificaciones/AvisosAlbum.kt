package com.rutaalacima.app.notificaciones

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rutaalacima.app.MainActivity
import com.rutaalacima.app.R
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.ui.album.Recuerdo
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Avisos del álbum (las mismas reglas que la web y el iPhone), pocos y con valor:
 *  · En diciembre, cuando el álbum del año ya tiene fotos para armarse.
 *  · Una semana antes de un cumpleaños que ya tiene recuerdos (tema Cumpleaños con la persona anotada).
 *  · De 2 a 10 días después del último recuerdo de un viaje, para armar su álbum.
 * Cada aviso sale una sola vez. Se revisa cada día a las 7 de la noche; la persona los apaga en Mis álbumes.
 */
object AvisosAlbum {
    private const val CANAL = "album_avisos"
    private const val TRABAJO = "album_diario"
    private const val YA = "album_avisados"
    const val MIN_FOTOS = 5

    data class Aviso(val k: String, val titulo: String, val texto: String)

    /** Qué avisar hoy, a partir de las respuestas del cuaderno "album" */
    fun calcular(c: Context, m: Map<String, String>, hoy: LocalDate = LocalDate.now()): List<Aviso> {
        if (m["alb-avisos"] == "no") return emptyList()
        val rs = m.filterKeys { it.startsWith("alb#") }.mapNotNull { (k, v) -> if (v.isBlank()) null else Recuerdo.de(k.removePrefix("alb#"), v) }
        val out = mutableListOf<Aviso>()
        val y = hoy.year
        val delAnio = rs.filter { it.f.startsWith("$y") }
        val fotos = delAnio.sumOf { it.fotos.size }
        if (hoy.monthValue == 12 && fotos >= MIN_FOTOS)
            out += Aviso("dic-$y", c.getString(R.string.alb_av_dic, y.toString()), c.getString(R.string.alb_av_dic_d, delAnio.size, fotos))
        val cumple = mutableMapOf<String, String>()
        rs.filter { it.o == "CUMPLE" }.forEach { r -> r.personas.forEach { p -> if ((cumple[p] ?: "") < r.f) cumple[p] = r.f } }
        cumple.forEach { (p, f) ->
            val md = f.drop(4)
            var prox = runCatching { LocalDate.parse("$y$md") }.getOrNull() ?: return@forEach
            if (prox.isBefore(hoy)) prox = runCatching { LocalDate.parse("${y + 1}$md") }.getOrNull() ?: return@forEach
            val n = ChronoUnit.DAYS.between(hoy, prox).toInt()
            if (n in 0..7) out += Aviso("cum-$p-${prox.year}", if (n == 0) c.getString(R.string.alb_av_cum_hoy, p) else c.getString(R.string.alb_av_cum, p, n), c.getString(R.string.alb_av_cum_d))
        }
        rs.map { it.v }.filter { it.isNotBlank() }.distinct().forEach { v ->
            val xs = rs.filter { it.v == v }
            val fin = xs.maxOfOrNull { it.h.ifBlank { it.f } } ?: return@forEach
            val n = runCatching { ChronoUnit.DAYS.between(LocalDate.parse(fin), hoy).toInt() }.getOrDefault(-1)
            val fs = xs.sumOf { it.fotos.size }
            if (n in 2..10 && fs > 0) out += Aviso("via-$v", c.getString(R.string.alb_av_via, v), c.getString(R.string.alb_av_via_d, fs))
        }
        return out.filter { m["alb-visto#${it.k}"] != "1" }
    }

    fun crearCanal(c: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CANAL, c.getString(R.string.alb_avisos), NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** Cada día a las 7 de la noche (se mantiene si ya estaba programado). */
    fun programar(c: Context) {
        val ahora = LocalDateTime.now()
        var proxima = ahora.toLocalDate().atTime(19, 0)
        if (!proxima.isAfter(ahora)) proxima = proxima.plusDays(1)
        val pedido = PeriodicWorkRequestBuilder<AlbumWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(ahora, proxima).toMinutes(), TimeUnit.MINUTES).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(TRABAJO, ExistingPeriodicWorkPolicy.KEEP, pedido)
    }

    suspend fun avisar(c: Context) {
        if (!Recordatorios.puedeNotificar(c)) return
        crearCanal(c)
        val m = (c.applicationContext as RutaApp).container.respuestas.cargar("album")
        val prefs = c.getSharedPreferences(YA, Context.MODE_PRIVATE)
        val abrir = PendingIntent.getActivity(c, 3, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        calcular(c, m).filter { !prefs.getBoolean(it.k, false) }.take(2).forEach { a ->
            val n = NotificationCompat.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(a.titulo)
                .setContentText(a.texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(a.texto))
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build()
            try { NotificationManagerCompat.from(c).notify(("album" + a.k).hashCode(), n); prefs.edit().putBoolean(a.k, true).apply() } catch (e: SecurityException) { }
        }
    }
}

class AlbumWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        AvisosAlbum.avisar(applicationContext)
        return Result.success()
    }
}
