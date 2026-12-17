package com.rutaalacima.app.ui.album

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rutaalacima.app.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Ver y editar páginas (igual que la web, ACC.albEditor en 67-album.js, e iPhone, EditorPaginasVista):
 * todas las páginas del álbum a la vista con el motor compartido (modo «editor»); tocar una abre abajo sus textos,
 * la ubicación, cómo van las fotos y su diseño. Cada cambio se guarda y la página se vuelve a armar.
 */
private data class PaginaSel(val i: Int, val r: String, val tipo: String, val k: Int = 0)

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun EditorPaginas(vm: AlbumViewModel, alc: String, onHojear: (String) -> Unit, onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val recuerdos by vm.recuerdos.collectAsState()
    var version by remember { mutableIntStateOf(0) }
    var html by remember { mutableStateOf<String?>(null) }
    var paginas by remember { mutableIntStateOf(0) }
    var sel by remember { mutableStateOf<PaginaSel?>(null) }
    var masDe by remember { mutableStateOf<Recuerdo?>(null) }
    LaunchedEffect(version) { if (version > 0) kotlinx.coroutines.delay(250); MotorAlbum.armar(ctx, vm.datos(ctx, alc), "editor")?.let { html = it.html; paginas = it.paginas } }
    fun cambio() { version++ }
    val cf = vm.cfg(alc)
    fun c(k: String) = cf[k]?.jsonPrimitive?.contentOrNull.orEmpty()
    val dis = c("d").ifBlank { if (alc.startsWith("v:")) "EXPEDICION" else "ANTIGUO" }
    val alto = LocalConfiguration.current.screenHeightDp
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                // Arriba: cerrar, nombre y páginas, formato, diseño del álbum y hojear
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, stringResource(R.string.alb_cerrar)) }
                    Column(Modifier.weight(1f)) {
                        Text(vm.nombre(ctx, alc), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (paginas > 0) Text(stringResource(R.string.alb_ed_paginas, paginas), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { html?.let { _ -> onHojear(alc) } }) { Icon(Icons.Outlined.AutoStories, stringResource(R.string.alb_ed_hojear)) }
                }
                FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CUADRADO" to R.string.alb_fo_cuadrado, "VERTICAL" to R.string.alb_fo_vertical).forEach { (k, n) ->
                        FilterChip(c("fo").ifBlank { "CUADRADO" } == k, { vm.ponerCfg(alc, "fo", JsonPrimitive(k)); cambio() }, { Text(stringResource(n)) })
                    }
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(true, { menu = true }, { Text(stringResource(R.string.alb_ed_diseno_alb) + ": " + (DISENOS.firstOrNull { it.first == dis }?.let { stringResource(it.second) } ?: dis)) })
                        DropdownMenu(menu, { menu = false }) {
                            DISENOS.forEach { (k, n, _) -> DropdownMenuItem({ Text(stringResource(n)) }, { menu = false; vm.ponerCfg(alc, "d", JsonPrimitive(k)); cambio() }) }
                        }
                    }
                }
                // Las páginas
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFE7E1D6))) {
                    val h = html
                    if (h == null) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    else AndroidView({ cx ->
                        WebView(cx).apply {
                            settings.javaScriptEnabled = true; settings.allowFileAccess = true
                            addJavascriptInterface(object {
                                @JavascriptInterface fun pagina(json: String) {
                                    val o = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return
                                    post { sel = PaginaSel(o["i"]?.jsonPrimitive?.intOrNull ?: 0, o["r"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["tipo"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["k"]?.jsonPrimitive?.intOrNull ?: 0) }
                                }
                            }, "AlbumApp")
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView, url: String?) { sel?.let { view.evaluateJavascript("window.elegirPagina&&elegirPagina(${it.i})", null) } }
                            }
                        }
                    }, Modifier.fillMaxSize(), update = { w -> if (w.tag != h) { w.tag = h; w.loadDataWithBaseURL("file:///android_asset/album/", h, "text/html", "utf-8", null) } }, onRelease = { it.destroy() })
                }
                HorizontalDivider()
                // Abajo: lo que se edita de la página tocada
                Column(Modifier.fillMaxWidth().heightIn(max = (alto * 0.46f).dp).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val s = sel
                    if (s == null) { Text(stringResource(R.string.alb_ed_toca), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); return@Column }
                    Text(stringResource(R.string.alb_ed_pagina, s.i + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    @Composable fun campoCfg(k: String, et: Int, lineas: Int = 1) {
                        var v by remember(s, k) { mutableStateOf(c(k)) }
                        OutlinedTextField(v, { v = it }, label = { Text(stringResource(et)) }, singleLine = lineas == 1, minLines = lineas, modifier = Modifier.fillMaxWidth())
                        if (v != c(k)) TextButton(onClick = { vm.ponerCfg(alc, k, JsonPrimitive(v.trim())); cambio() }) { Text(stringResource(R.string.guardar)) }
                    }
                    when {
                        s.tipo == "portada" || s.tipo == "apertura" -> {
                            Text(stringResource(R.string.alb_ed_portada), style = MaterialTheme.typography.titleMedium)
                            campoCfg("ti", R.string.alb_titulo); campoCfg("su", R.string.alb_subtitulo); campoCfg("fr", if (alc.startsWith("v:")) R.string.alb_frase_viaje else R.string.alb_frase_anio)
                        }
                        s.tipo == "carta" || s.tipo == "blanca" -> { Text(stringResource(R.string.alb_carta), style = MaterialTheme.typography.titleMedium); campoCfg("ca", R.string.alb_carta, 5); campoCfg("fi", R.string.alb_firma); campoCfg("mano", R.string.alb_mano) }
                        s.tipo == "contra" -> campoCfg("lema", R.string.alb_lema)
                        else -> {
                            val r = recuerdos.firstOrNull { it.id == s.r }
                            val post = if (s.r.startsWith("post:")) vm.postsDe(alc).firstOrNull { "post:${it.id}" == s.r } else null
                            val exfP = (cf["exf"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }?.toSet().orEmpty()
                            // Una publicación: sus páginas se arman igual (quedan solo en este álbum; la publicación no cambia)
                            if (post != null) PaginasRecuerdo(vm, vm.recuerdoPost(alc, post), exfP, s.k, onCambio = { cambio() }, onAgregar = null) { x -> vm.guardarPost(alc, post, x) }
                            else if (r == null) Text(stringResource(R.string.alb_ed_otro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else {
                                var t by remember(r) { mutableStateOf(r.t) }; var l by remember(r) { mutableStateOf(r.l) }; var n by remember(r) { mutableStateOf(r.n) }
                                OutlinedTextField(t, { t = it.take(120) }, label = { Text(stringResource(R.string.alb_titulo)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(l, { l = it.take(120) }, label = { Text(stringResource(R.string.alb_ed_ubicacion)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(n, { n = it.take(1500) }, label = { Text(stringResource(R.string.alb_nota)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                if (t != r.t || l != r.l || n != r.n) Button(onClick = { vm.guardar(r.copy(t = t.trim(), l = l.trim(), n = n.trim()), r); cambio() }) { Text(stringResource(R.string.guardar)) }
                                if (r.pg.isEmpty()) {
                                    Text(stringResource(R.string.alb_combinacion), style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { LAYOUTS.forEach { (k, nn) -> FilterChip(r.ly.ifBlank { "AUTO" } == k, { vm.guardar(r.copy(ly = k), r); cambio() }, { Text(stringResource(nn)) }) } }
                                }
                                // Cada página a mano: su diseño, qué fotos lleva, en qué orden y de qué tamaño (igual que la web)
                                val exf = (cf["exf"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }?.toSet().orEmpty()
                                PaginasRecuerdo(vm, r, exf, s.k, onCambio = { cambio() }, onAgregar = { masDe = r })
                                Text(stringResource(R.string.alb_dz), style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(r.dz.isBlank(), { vm.guardar(r.copy(dz = ""), r); cambio() }, { Text(stringResource(R.string.alb_ed_igual)) })
                                    DISENOS.forEach { (k, nn, _) -> FilterChip(r.dz == k, { vm.guardar(r.copy(dz = k), r); cambio() }, { Text(stringResource(nn)) }) }
                                }
                                Row { OutlinedButton(onClick = { masDe = r }) { Text(stringResource(R.string.alb_ed_mas)) } }
                            }
                        }
                    }
                    Spacer(Modifier.width(1.dp))
                    Text(stringResource(R.string.alb_ed_guardado), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
    masDe?.let { HojaRecuerdo(vm, it) { masDe = null; cambio() } }
}
