package com.rutaalacima.app.ui.workbook

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.rutaalacima.app.R
import com.rutaalacima.app.RutaApp
import com.rutaalacima.app.data.content.Workbook
import com.rutaalacima.app.ui.theme.AvisoGlobal
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Lo de la biblioteca en la portada de una obra (igual que la web, 84-biblioteca.js):
 * descargar el PDF, el candado de la muestra gratis y, en los planificadores, la ficha para imprimir.
 */
@Composable
fun BibliotecaFicha(wb: Workbook) {
    val ctx = LocalContext.current
    val c = (ctx.applicationContext as RutaApp).container
    val x = c.contenido.resumen(wb.id)
    val imprimible = x?.kind == "imprimible"
    val puede = c.contenido.puede(wb.id) && c.contenido.conCuenta
    val alcance = rememberCoroutineScope()
    var bajando by remember(wb.id) { mutableStateOf(false) }
    val error = stringResource(R.string.bib_error_pdf)
    val cs = MaterialTheme.colorScheme
    val precio = x?.precio?.let { NumberFormat.getCurrencyInstance(Locale("es", "CO")).apply { maximumFractionDigits = 0 }.format(it) }

    fun descargar() = alcance.launch {
        bajando = true
        runCatching {
            val f = c.contenido.pdf(wb.id)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.archivos", f)
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), f.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { AvisoGlobal.mostrar(error) }
        bajando = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
        if (imprimible) {
            Text(x?.descripcion?.takeIf { it.isNotBlank() } ?: stringResource(R.string.bib_imprimir_d), style = MaterialTheme.typography.bodyMedium)
            Text(listOfNotNull(if (x?.pdf == true) "PDF" + (x.mb?.let { " · ${String.format(Locale.getDefault(), "%.1f", it)} MB" } ?: "") else stringResource(R.string.bib_pdf_preparando), precio).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        }
        if (wb.muestra && !imprimible) {
            Row(Modifier.clip(RoundedCornerShape(16.dp)).background(cs.secondaryContainer.copy(alpha = .55f)).padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Lock, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(stringResource(R.string.bib_muestra_t), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.bib_muestra_d, wb.sections.size, maxOf(wb.total, wb.sections.size)), style = MaterialTheme.typography.bodySmall)
                    if (precio != null) Text(stringResource(R.string.bib_precio, precio), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(if (!c.contenido.conCuenta) R.string.bib_sesion else R.string.bib_pronto), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
        if (x?.pdf == true) {
            if (puede) {
                val texto = stringResource(if (bajando) R.string.bib_descargando else if (imprimible) R.string.bib_descargar_imprimir else R.string.bib_descargar)
                if (imprimible) Button(onClick = { descargar() }, enabled = !bajando) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(texto) }
                else OutlinedButton(onClick = { descargar() }, enabled = !bajando) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(texto) }
            } else if (imprimible) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant); Spacer(Modifier.width(6.dp))
                Text(stringResource(if (!c.contenido.conCuenta) R.string.bib_sesion else R.string.bib_pronto), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}
