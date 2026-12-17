package com.rutaalacima.app.widget

import android.content.Context
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.domain.model.Cuentas
import com.rutaalacima.app.domain.model.Fijos
import com.rutaalacima.app.domain.model.Mandala
import com.rutaalacima.app.domain.model.MetodoCima
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Lo que leen y escriben los widgets «Mi Brújula» y «Ascenso financiero» (igual que los del iPhone):
 * la Brújula del año (o la general), las jornadas de cada sub-meta y las sumas del mes.
 */
internal object DatosWidget {
    /** Preferencias propias de los widgets (qué meta se ve y hasta cuándo se ven las cifras). */
    fun prefs(ctx: Context) = ctx.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    const val SEG_VER_PLATA = 30L

    // ---------------------------------------------------------------- Brújula, metas y sub-metas

    /** Una sub-meta (paso) del campamento: su texto, las jornadas que lleva y las que pide, si ya tiene la de hoy y si está ganada. */
    data class Paso(val p: Int, val t: String, val j: Int, val req: Int, val hoy: Boolean, val ganado: Boolean)
    /** Un campamento (la meta del año en la Brújula del año) con sus sub-metas escritas. */
    data class Camp(val id: Long, val t: String, val pasos: List<Paso>) {
        val ganados get() = pasos.count { it.ganado }
    }
    data class Brujula(val anio: Int?, val cumbre: String, val camps: List<Camp>)

    /** La Brújula de este año si ya existe; si no, la general. Solo los campamentos con sub-metas escritas. */
    suspend fun brujula(c: AppContainer, hoy: LocalDate = LocalDate.now()): Brujula {
        val todas = c.db.visionDao().todas()
        val delAnio = todas.filter { Mandala.anioDeOrigen(it.origen) == hoy.year }
        val anio = if (delAnio.isNotEmpty()) hoy.year else null
        val casillas = (if (anio != null) delAnio else todas.filter { Mandala.anioDeOrigen(it.origen) == null })
            .sortedWith(compareBy({ it.orden }, { it.id }))
        val (cumbre, camps) = Mandala.repartir(casillas, { it.origen }, { it.eje })
        val r = c.respuestas.observar(Mandala.WORKBOOK).first()
        val lista = camps.filterNotNull().mapNotNull { k ->
            val pasos = (0 until Mandala.PASOS).mapNotNull { p ->
                val t = r[Mandala.clave(k.id, p)].orEmpty().trim()
                if (t.isEmpty()) null else {
                    val x = MetodoCima.leer(k.id, p, r)
                    Paso(p, t, x.jornadas.size, x.requeridas ?: MetodoCima.DIFICULTAD_INICIAL, hoy in x.jornadas, x.cumplido)
                }
            }
            if (pasos.isEmpty()) null else Camp(k.id, k.titulo.trim(), pasos)
        }
        return Brujula(anio, cumbre?.titulo?.trim().orEmpty(), lista)
    }

    /**
     * La jornada de hoy en una sub-meta, con un toque: si no la tiene, la suma (y al juntar las que pide, queda ganada);
     * si ya la tenía, la quita (y si hoy la había ganado, deja de estarlo). Igual que el iPhone.
     */
    suspend fun alternarJornada(c: AppContainer, casillaId: Long, paso: Int, hoy: LocalDate = LocalDate.now()) {
        val W = Mandala.WORKBOOK
        val x = MetodoCima.leer(casillaId, paso, c.respuestas.cargar(W))
        val req = x.requeridas ?: MetodoCima.DIFICULTAD_INICIAL
        if (hoy !in x.jornadas) {
            if (x.cumplido) return
            val js = (x.jornadas + hoy).sorted()
            c.respuestas.guardar(W, MetodoCima.claveJornadas(casillaId, paso), js.joinToString(","))
            c.respuestas.guardar(W, MetodoCima.claveRequeridas(casillaId, paso), req.toString())
            if (js.size >= req) c.respuestas.guardar(W, Mandala.claveHecho(casillaId, paso), hoy.toString())
        } else {
            val js = (x.jornadas - hoy).sorted()
            c.respuestas.guardar(W, MetodoCima.claveJornadas(casillaId, paso), js.joinToString(","))
            if (x.cumplidoEn == hoy && js.size < req) c.respuestas.guardar(W, Mandala.claveHecho(casillaId, paso), "")
        }
    }

    // ---------------------------------------------------------------- Ascenso financiero

    /** Las sumas del mes (null si las finanzas tienen PIN o cifrado: así nunca salen en la pantalla de inicio). */
    data class Mes(val ing: Double, val gas: Double, val aho: Double, val inv: Double, val gen: Double, val moneda: String) {
        val disponible get() = ing - gas - aho - inv - gen
    }
    data class Fin(val mes: Mes?, val protegido: Boolean)

    suspend fun finanzas(c: AppContainer, hoy: LocalDate = LocalDate.now()): Fin {
        val r = c.respuestas.observar(Cuentas.WB).first()
        val protegido = r["fin#bloqueo"] == "1" || (r["fin#cifrado"] == "1" && !r["fin#llave"].isNullOrBlank())
        if (protegido) return Fin(null, true)
        val ym = hoy.toString().take(7); val hoyS = hoy.toString()
        // Igual que el libro del Ascenso: los movimientos de cada día, lo del control de antes y los fijos del mes
        val dias = mutableMapOf<String, MutableList<Cuentas.Mov>>()
        c.agenda.conFinanzas.first().filter { it.fecha.startsWith(ym) }.forEach { a ->
            Cuentas.deAgenda(a.ingresos, a.gastos, a.ahorro, a.inversion).takeIf { it.isNotEmpty() }?.let { dias.getOrPut(a.fecha) { mutableListOf() } += it }
        }
        r.forEach { (k, v) ->
            if (k.startsWith(Cuentas.PREFIJO + ym)) Cuentas.leer(v).takeIf { it.isNotEmpty() }?.let { dias.getOrPut(k.removePrefix(Cuentas.PREFIJO)) { mutableListOf() } += it }
        }
        val validos = dias.filterKeys { runCatching { LocalDate.parse(it) }.isSuccess }
        val unidos = Fijos.unir(validos, Fijos.leer(r[Fijos.CLAVE]), hoy)
        val s = Cuentas.sumar(unidos.filterKeys { it.startsWith(ym) && it <= hoyS }.values.flatten())
        return Fin(Mes(s.ing, s.gas, s.aho, s.inv, s.gen, Cuentas.moneda(r[Cuentas.CLAVE_MONEDA])), false)
    }
}
