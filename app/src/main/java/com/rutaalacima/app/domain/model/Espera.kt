package com.rutaalacima.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Lista de espera (regla de oro contra las compras emocionales; igual que la web, web/js/73-espera.js, e iPhone).
 * Lo que la persona quiere comprar y no estaba en el plan, con su precio; después de la espera decide: «si» (lo compra
 * y se anota como gasto de hoy) o «no» (dinero que no se fue). Respuesta "fin#espera".
 */
object Espera {
    const val CLAVE = "fin#espera"
    val HORAS = listOf(24, 48, 168)

    /** t: cuándo se anotó (ms); h: horas de espera; e: "" (esperando), "si" o "no"; d: cuándo se decidió. */
    @Serializable
    data class Item(val id: String, val n: String, val m: Double, val c: String = "compras", val t: Long, val h: Int = 48, val e: String = "", val d: Long = 0) {
        val desde get() = t + h * 3_600_000L
        fun lista(ahora: Long) = ahora >= desde
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val ser = ListSerializer(Item.serializer())
    fun leer(v: String?): List<Item> = if (v.isNullOrBlank()) emptyList() else runCatching { json.decodeFromString(ser, v) }.getOrDefault(emptyList()).filter { it.id.isNotBlank() && it.n.isNotBlank() }
    fun escribir(l: List<Item>): String = if (l.isEmpty()) "" else json.encodeToString(ser, l.takeLast(200))

    fun vivas(l: List<Item>) = l.filter { it.e.isEmpty() }
    fun listas(l: List<Item>, ahora: Long) = vivas(l).count { it.lista(ahora) }
    /** Lo que no se compró: el dinero que no se fue en compras por impulso. */
    fun evitado(l: List<Item>) = l.filter { it.e == "no" }.sumOf { it.m }
    fun decidir(l: List<Item>, id: String, e: String, ahora: Long) = l.map { if (it.id == id) it.copy(e = e, d = ahora) else it }
}
