package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Hitos del ascenso financiero, igual que la web (web/js/56-hitos.js): las cumbres que el dinero hace posibles
 * (comprar la casa, un viaje, pagar la última cuota). Se planean con fecha y se marcan «¡Lo logré!».
 * Se guardan en "fin#hitos" del workbook "finanzas".
 */
object Hitos {
    const val CLAVE = "fin#hitos"
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Serializable
    data class Hito(val id: String, val t: String, val k: String = "otro", val f: String, val ok: Boolean = true, val m: Double? = null, val n: String? = null,
        /** Ícono de Material elegido por la persona (clave como "beach_access"); sin él, el del tipo. */
        val i: String? = null,
        /** 1: al lograrlo sale también en «Lo que ya coronaste» de Mi cuaderno (solo su nombre y su fecha). */
        val cu: Int? = null)

    /** Tipos de hito (el ícono se elige en la interfaz). */
    val TIPOS = listOf("casa", "viaje", "carro", "estudio", "deuda", "negocio", "ahorro", "familia", "otro")

    private val ser = ListSerializer(Hito.serializer())
    fun leer(v: String?): List<Hito> = if (v.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString(ser, v) }.getOrDefault(emptyList()).filter { it.t.isNotBlank() && Regex("\\d{4}-\\d{2}-\\d{2}").matches(it.f) }
    fun escribir(l: List<Hito>): String = if (l.isEmpty()) "" else json.encodeToString(ser, l)
    /* ---------- En Mi cuaderno, sin montos ----------
     * El cuaderno se abre sin el PIN de las finanzas: por eso lo que la persona quiso mostrar se guarda aparte, solo con nombre y fecha. */
    const val CORONADOS = "cuaderno#coronados"
    private const val FIN = "(?![a-záéíóúñ])"
    private const val MILES = "(?:\\s*(?:mil|millones|millón|millon)$FIN)"
    private const val MONEDA = "(?:pesos|dólares|dolares|euros|cop|usd|eur)$FIN"
    private val MONTOS = listOf("(?:us\\$|cop|usd|eur|\\$|€)\\s*\\d[\\d.,]*$MILES*(?:\\s*(?:de\\s+)?$MONEDA)?", "\\d[\\d.,]*$MILES+(?:\\s*(?:de\\s+)?$MONEDA)?",
        "\\d[\\d.,]*\\s*(?:de\\s+)?$MONEDA", "\\d{1,3}(?:[.,]\\d{3})+|\\d{5,}").map { Regex(it, RegexOption.IGNORE_CASE) }
    /** El nombre de un hito sin cantidades de dinero («Ahorré $5.000.000» → «Ahorré»), igual que sinMontos en la web. */
    fun sinMontos(t: String): String = MONTOS.fold(t) { s, r -> r.replace(s, " ") }.replace(Regex("\\s+"), " ")
        .replace(Regex("(?:\\s+(?:de|por|con|en|a|los|unos))+\\s*$", RegexOption.IGNORE_CASE), "").replace(Regex("^[\\s.,;:·-]+|[\\s,;:·-]+$"), "")
    @Serializable private data class Coronado(val id: String, val t: String, val f: String)
    /** Lo que ve el cuaderno. [nombre]: cómo se llama cada tipo, por si al quitar el monto no queda nada. */
    fun coronados(l: List<Hito>, nombre: (String) -> String): String = l.filter { it.ok && it.cu == 1 }.map { Coronado(it.id, sinMontos(it.t).ifBlank { nombre(it.k) }, it.f) }
        .let { if (it.isEmpty()) "" else json.encodeToString(ListSerializer(Coronado.serializer()), it) }
    fun guardar(l: List<Hito>, h: Hito) = if (l.any { it.id == h.id }) l.map { if (it.id == h.id) h else it } else l + h
}
