package com.rutaalacima.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AColor
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.ui.finanzas.InformeFinanciero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * «Firmas y nombre» de los informes (igual que la web y el iPhone): el nombre completo que va en las portadas y en el
 * Control de firmas (uno para todos los informes), quién revisa y acompaña en la sección, y las dos firmas.
 * Se guardan como respuestas del cuaderno «informe»: informe#nombre, informe#reviso#<sec>, informe#firma#<sec>#<rol>.
 * [sec]: ruta (Mi ruta), brujula (Brújula 1·9·81) o fin (Ascenso financiero).
 */
object FirmasInforme {
    /** Una foto de la firma: se reduce, el papel blanco se vuelve transparente y queda como PNG en una data URL. */
    fun preparar(ctx: Context, uri: Uri): String? = runCatching {
        val bmp0 = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val k = minOf(1f, 600f / bmp0.width, 220f / bmp0.height)
        val bmp = Bitmap.createScaledBitmap(bmp0, (bmp0.width * k).toInt().coerceAtLeast(1), (bmp0.height * k).toInt().coerceAtLeast(1), true).copy(Bitmap.Config.ARGB_8888, true)
        val px = IntArray(bmp.width * bmp.height); bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (i in px.indices) {
            val c = px[i]; val l = (AColor.red(c) * 299 + AColor.green(c) * 587 + AColor.blue(c) * 114) / 1000
            if (l > 200) px[i] = 0 else if (l > 150) px[i] = AColor.argb(AColor.alpha(c) * (200 - l) / 50, AColor.red(c), AColor.green(c), AColor.blue(c))
        }
        bmp.setPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val out = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

    fun imagen(v: String?) = v?.takeIf { it.startsWith("data:image/") }?.substringAfter("base64,")?.let {
        runCatching { Base64.decode(it, Base64.DEFAULT).let { b -> BitmapFactory.decodeByteArray(b, 0, b.size) }?.asImageBitmap() }.getOrNull()
    }
}

@Composable
fun DialogoFirmas(sec: String, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val c = remember { (ctx.applicationContext as RutaApp).container }
    val tx = remember { InformeFinanciero.textos(ctx) }
    val r by c.respuestas.observar("informe").collectAsState(initial = emptyMap())
    val scope = rememberCoroutineScope()
    fun guardar(k: String, v: String) = scope.launch { c.respuestas.guardar("informe", k, v) }
    val nomSec = tx.fir(when (sec) { "brujula" -> "secBru"; "fin" -> "secFin"; else -> "secRuta" })
    var nombre by remember(r["informe#nombre"]) { mutableStateOf(r["informe#nombre"].orEmpty()) }
    var reviso by remember(r["informe#reviso#$sec"]) { mutableStateOf(r["informe#reviso#$sec"].orEmpty()) }
    var rolPendiente by remember { mutableStateOf("elaboro") }
    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val v = withContext(Dispatchers.IO) { FirmasInforme.preparar(ctx, uri) }
            if (v != null) { c.respuestas.guardar("informe", "informe#firma#$sec#$rolPendiente", v); com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(tx.fir("guardada")) }
            else com.rutaalacima.app.ui.theme.AvisoGlobal.mostrar(tx.fir("error"))
        }
    }
    @Composable
    fun Ranura(rol: String) {
        val v = r["informe#firma#$sec#$rol"]; val img = remember(v) { FirmasInforme.imagen(v) }
        Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (img != null) Image(img, null, Modifier.weight(1f).heightIn(max = 56.dp))
                else Text(tx.fir("sinFirma"), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { rolPendiente = rol; elegir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(tx.fir(if (img != null) "cambiar" else "subir"))
                }
                if (img != null) TextButton(onClick = { guardar("informe#firma#$sec#$rol", "") }) { Text(tx.fir("quitar")) }
            }
        }
    }
    AlertDialog(
        onDismissRequest = { guardar("informe#nombre", nombre.trim()); guardar("informe#reviso#$sec", reviso.trim()); onCerrar() },
        icon = { Icon(Icons.Filled.Draw, null) },
        title = { Text(tx.fir("titulo", "s" to nomSec)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tx.fir("ayuda", "s" to nomSec), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(nombre, { nombre = it }, label = { Text(tx.fir("nombre")) }, placeholder = { Text(tx.fir("nombrePh")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(tx.bru("elaboro"), fontWeight = FontWeight.SemiBold)
                Text(tx.fir(when (sec) { "brujula" -> "elaboroBru"; "fin" -> "elaboroFin"; else -> "elaboroRuta" }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Ranura("elaboro")
                OutlinedTextField(reviso, { reviso = it }, label = { Text(tx.fir("reviso")) }, placeholder = { Text(tx.fir("revisoPh")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(tx.fir("firmaReviso"), fontWeight = FontWeight.SemiBold)
                Ranura("reviso")
            }
        },
        confirmButton = {
            TextButton(onClick = { guardar("informe#nombre", nombre.trim()); guardar("informe#reviso#$sec", reviso.trim()); onCerrar() }) { Text(tx.fir("listo")) }
        },
    )
}

/** El botón que abre «Firmas y nombre» (para poner junto a los botones de descargar). */
@Composable
fun BotonFirmas(sec: String, conTexto: Boolean = false) {
    var abierto by remember { mutableStateOf(false) }
    val tx = InformeFinanciero.textos(LocalContext.current)
    if (conTexto) OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Draw, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(tx.fir("boton"))
    } else androidx.compose.material3.IconButton(onClick = { abierto = true }) { Icon(Icons.Filled.Draw, tx.fir("boton")) }
    if (abierto) DialogoFirmas(sec) { abierto = false }
}
