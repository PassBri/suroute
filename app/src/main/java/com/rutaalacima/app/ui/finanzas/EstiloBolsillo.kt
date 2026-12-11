package com.rutaalacima.app.ui.finanzas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.R
import com.rutaalacima.app.domain.model.Cuentas.Tipo

/* Color e ícono de cada bolsillo (fin#estilos: { "gas:hogar": { ic, co } }), igual que la web (Material Symbols) y el iPhone. */
object EstiloBol {
    val ICONOS: Map<String, ImageVector> = linkedMapOf(
        "account_balance" to Icons.Filled.AccountBalance, "bolt" to Icons.Filled.Bolt, "build" to Icons.Filled.Build, "celebration" to Icons.Filled.Celebration,
        "child_care" to Icons.Filled.ChildCare, "church" to Icons.Filled.Church, "coffee" to Icons.Filled.Coffee, "credit_card" to Icons.Filled.CreditCard,
        "directions_bus" to Icons.Filled.DirectionsBus, "directions_car" to Icons.Filled.DirectionsCar, "family_restroom" to Icons.Filled.FamilyRestroom, "favorite" to Icons.Filled.Favorite,
        "fitness_center" to Icons.Filled.FitnessCenter, "flight" to Icons.Filled.Flight, "home" to Icons.Filled.Home, "local_gas_station" to Icons.Filled.LocalGasStation,
        "medical_services" to Icons.Filled.MedicalServices, "more_horiz" to Icons.Filled.MoreHoriz, "payments" to Icons.Filled.Payments, "pets" to Icons.Filled.Pets,
        "phone_iphone" to Icons.Filled.PhoneIphone, "receipt_long" to Icons.AutoMirrored.Filled.ReceiptLong, "restaurant" to Icons.Filled.Restaurant, "savings" to Icons.Filled.Savings,
        "school" to Icons.Filled.School, "shopping_bag" to Icons.Filled.ShoppingBag, "shopping_cart" to Icons.Filled.ShoppingCart, "sports_esports" to Icons.Filled.SportsEsports,
        "store" to Icons.Filled.Store, "subscriptions" to Icons.Filled.Subscriptions, "trending_up" to Icons.AutoMirrored.Filled.TrendingUp, "volunteer_activism" to Icons.Filled.VolunteerActivism,
        "water_drop" to Icons.Filled.WaterDrop, "wifi" to Icons.Filled.Wifi, "work" to Icons.Filled.Work)
    val COLORES = listOf("#6B2A1A", "#A0522D", "#86683A", "#6B7A2F", "#4C7A5A", "#2F6B4A", "#2F5D7C", "#3E5868", "#6A4A7E", "#9C4A6B")
    private val BASE = mapOf("ing:trabajo" to "work", "ing:negocio" to "store", "ing:ventas" to "payments", "ing:honorarios" to "receipt_long", "ing:pasivo" to "trending_up", "ing:extra" to "celebration",
        "gas:hogar" to "home", "gas:alimentacion" to "shopping_cart", "gas:transporte" to "directions_car", "gas:salud" to "medical_services", "gas:educacion" to "school",
        "gas:familia" to "family_restroom", "gas:deudas" to "credit_card", "gas:diversion" to "celebration", "gas:compras" to "shopping_bag", "gas:suscripciones" to "subscriptions",
        "gas:hormiga" to "coffee", "aho:emergencia" to "savings", "aho:reserva" to "receipt_long", "aho:meta" to "flight", "aho:retiro" to "account_balance",
        "inv:educacion" to "school", "inv:negocio" to "store", "inv:herramientas" to "build", "inv:fondos" to "trending_up", "inv:inmuebles" to "home",
        "gen:familia" to "family_restroom", "gen:persona" to "volunteer_activism", "gen:causa" to "favorite", "gen:fe" to "church", "gen:comunidad" to "volunteer_activism")
    private val COLOR_TIPO = mapOf("ing" to "#2F6B4A", "gas" to "#6B2A1A", "aho" to "#2F5D7C", "inv" to "#6A4A7E", "gen" to "#A0522D")
    fun color(hex: String) = Color(android.graphics.Color.parseColor(hex))
    /** El ícono y el color de un bolsillo: los que eligió la persona o los de siempre. */
    fun de(libro: Libro, t: Tipo, c: String): Pair<String, String> {
        val e = libro.estilos["${t.codigo}:$c"].orEmpty()
        return (e["ic"]?.takeIf { it in ICONOS } ?: BASE["${t.codigo}:$c"] ?: "more_horiz") to (e["co"]?.takeIf { it in COLORES } ?: COLOR_TIPO[t.codigo] ?: "#5A666B")
    }
    fun leer(v: String?): Map<String, Map<String, String>> = if (v.isNullOrBlank()) emptyMap() else runCatching {
        kotlinx.serialization.json.Json.decodeFromString<Map<String, Map<String, String>>>(v) }.getOrDefault(emptyMap())
}

/** El ícono del bolsillo en su cuadrito de color. */
@Composable
fun ChipBolsillo(libro: Libro, t: Tipo, c: String, tam: Int = 32, onClick: (() -> Unit)? = null) {
    val (ic, co) = EstiloBol.de(libro, t, c); val color = EstiloBol.color(co)
    val oscuro = MaterialTheme.colorScheme.background.luminanciaBaja()
    Box(Modifier.size(tam.dp).clip(RoundedCornerShape((tam / 3).dp)).background(color.copy(alpha = if (oscuro) .3f else .16f))
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier), contentAlignment = Alignment.Center) {
        Icon(EstiloBol.ICONOS[ic] ?: Icons.Filled.MoreHoriz, null, Modifier.size((tam * .6f).dp), tint = if (oscuro) androidx.compose.ui.graphics.lerp(color, Color.White, .55f) else color)
    }
}

/** La ventana para elegir el color y el ícono de un bolsillo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EstiloDialogo(libro: Libro, t: Tipo, c: String, vm: CuentasViewModel, onCerrar: () -> Unit) {
    val (ic, co) = EstiloBol.de(libro, t, c); val k = "${t.codigo}:$c"
    AlertDialog(onDismissRequest = onCerrar, icon = { ChipBolsillo(libro, t, c, 48) }, title = { Text(nombreCategoria(t, c)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.es_color), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EstiloBol.COLORES.forEach { h -> val sel = h == co
                    Box(Modifier.size(40.dp).clip(CircleShape).background(EstiloBol.color(h)).border(if (sel) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        .clickable(role = Role.RadioButton) { vm.ponerEstilo(k, ic = null, co = h) }.semantics { selected = sel; contentDescription = h }) }
            }
            Text(stringResource(R.string.es_icono), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EstiloBol.ICONOS.forEach { (nombre, v) -> val sel = nombre == ic; val color = EstiloBol.color(co)
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) color.copy(alpha = .18f) else MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, if (sel) color else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clickable(role = Role.RadioButton) { vm.ponerEstilo(k, ic = nombre, co = null) }.semantics { selected = sel; contentDescription = nombre.replace('_', ' ') },
                        contentAlignment = Alignment.Center) { Icon(v, null, tint = if (sel) color else MaterialTheme.colorScheme.onSurfaceVariant) } }
            }
        } },
        confirmButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.listo)) } },
        dismissButton = { TextButton(onClick = { vm.quitarEstilo(k) }) { Text(stringResource(R.string.es_base)) } })
}
