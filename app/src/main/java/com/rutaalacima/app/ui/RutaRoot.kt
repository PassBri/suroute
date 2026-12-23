package com.rutaalacima.app.ui

import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material3.PlainTooltip
import androidx.compose.foundation.layout.Arrangement
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.rutaalacima.app.ui.theme.Papel
import com.rutaalacima.app.ui.theme.fondoPapel
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rutaalacima.app.AppContainer
import com.rutaalacima.app.R
import com.rutaalacima.app.ui.aprende.AprendeScreen
import com.rutaalacima.app.ui.axes.AxesScreen
import com.rutaalacima.app.ui.coach.CoachScreen
import com.rutaalacima.app.ui.comunidad.ComunidadScreen
import com.rutaalacima.app.ui.comunidad.PostDetalleScreen
import com.rutaalacima.app.ui.comunidad.PublicarScreen
import com.rutaalacima.app.ui.components.rutaViewModel
import com.rutaalacima.app.ui.hoy.HoyScreen
import com.rutaalacima.app.ui.kit.KitScreen
import com.rutaalacima.app.ui.metas.PlanificadorScreen
import com.rutaalacima.app.ui.ruta.RutaScreen
import com.rutaalacima.app.ui.metas.NivelMeta
import com.rutaalacima.app.ui.metas.NuevaMetaScreen
import com.rutaalacima.app.ui.onboarding.OnboardingScreen
import com.rutaalacima.app.ui.perfil.AjustesScreen
import com.rutaalacima.app.ui.perfil.PerfilScreen
import com.rutaalacima.app.ui.planner.PropositoScreen
import com.rutaalacima.app.ui.workbook.SectionScreen
import com.rutaalacima.app.ui.workbook.WorkbookIndexScreen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Rutas de navegación. */
object Rutas {
    const val RUTA = "ruta"
    const val HOY = "hoy"
    /** Planificador completo: pestaña inicial y fecha (ISO o "-"). */
    const val METAS = "metas/{tab}/{fecha}"
    const val COMUNIDAD = "comunidad"
    const val APRENDE = "aprende"
    const val PERFIL = "perfil"
    const val WORKBOOK = "workbook/{id}"
    const val SECCION = "seccion/{id}/{index}"
    const val PROPOSITO = "proposito/{id}"
    const val KIT = "kit"
    const val EJES = "ejes"
    /** Ascenso financiero: el libro de cuentas; nivel "b", "a:2026", "m:2026-10" o "d:2026-10-24". */
    const val BIENESTAR = "bienestar"
    const val FINANZAS = "finanzas?nivel={nivel}"
    /** Evaluación: "m:2026-10", "a:2026" o "p" (igual que la web). */
    const val EVALUACION = "evaluacion?nivel={nivel}"
    fun evaluacion(nivel: String? = null) = "evaluacion" + (nivel?.let { "?nivel=" + android.net.Uri.encode(it) } ?: "")
    fun finanzas(nivel: String? = null) = "finanzas" + (nivel?.let { "?nivel=" + android.net.Uri.encode(it) } ?: "")
    const val COACH = "coach"
    const val MOCHILA = "mochila"
    const val NUEVA_META = "nueva_meta/{nivel}?eje={eje}&anio={anio}&padre={padre}"
    const val PUBLICAR = "publicar/{tipo}?meta={meta}&texto={texto}&anio={anio}&mes={mes}"
    const val POST = "post/{id}"
    const val AVISOS = "avisos"
    const val PRIVACIDAD = "privacidad"
    const val PERSONAS = "personas"
    const val PERSONA = "persona/{id}"
    const val LISTADO = "listado/{clave}"
    fun listado(clave: String) = "listado/${android.net.Uri.encode(clave)}"
    fun persona(id: String) = "persona/${android.net.Uri.encode(id)}"
    const val AJUSTES = "ajustes"
    const val FRASES = "frases"
    const val ALTO = "alto"
    const val WEB = "web"
    const val VISION = "vision"
    const val VISION_COMPANERO = "vision/companero"
    const val VISION_COMPARTIR = "vision?compartir={compartir}"
    const val MENSAJES = "mensajes"
    const val CONTACTOS = "contactos"
    const val CHAT = "chat/{id}"
    const val COACH_VIDA = "coach_vida"
    const val ACOMPANADO = "acompanado/{id}/{nombre}"
    const val REVISION = "revision/{tipo}/{dia}"
    const val CONSTANCIA = "constancia"
    const val CORDADAS = "cordadas"
    /** Libro de cumbres: cápsulas del mes, páginas de cumbre y el libro del año. */
    const val LIBRO = "libro"
    const val CAPSULA = "capsula/{ym}"
    const val LIBRO_ANIO = "libro_anio/{anio}"
    fun capsula(ym: String) = "capsula/$ym"
    fun libroAnio(anio: Int) = "libro_anio/$anio"
    const val CORDADA = "cordada/{id}"
    const val RESUMEN = "resumen/{anio}"
    /** Diario de vida: mis álbumes por año, el álbum de un año y el diario de otra persona. */
    const val DIARIO = "diario"
    const val ALBUM = "album/{anio}"
    const val ALBUM_ARMAR = "albumarmar/{alc}"
    const val ALBUMES = "albumes"
    /** Mi cuaderno: hojear el día, el mes, el año y el álbum página por página. */
    const val CUADERNO = "cuaderno"
    const val CUADERNO_ALBUM = "cuaderno/album/{alc}"
    fun cuadernoAlbum(alc: String) = "cuaderno/album/${android.net.Uri.encode(alc)}"
    const val DIARIO_DE = "diario_de/{id}/{nombre}"
    /** Abrir la frase del día sellada desde dentro de la app. */
    const val SELLO = "sello"
    const val CARTA = "carta"
    /** Revisar reportes y sancionar (solo moderadores). */
    const val MODERACION = "moderacion"
    /** Plan Cumbre: qué incluye, precio y "Avísame". */
    const val PLAN = "plan"
    const val CIELO = "cielo"

    fun planificador(tab: Int = 0, fecha: java.time.LocalDate? = null) = "metas/$tab/${fecha ?: "-"}"
    fun workbook(id: String) = "workbook/$id"
    fun seccion(id: String, index: Int) = "seccion/$id/$index"
    fun proposito(id: Long) = "proposito/$id"
    fun nuevaMeta(nivel: NivelMeta, eje: String? = null, anio: Int? = null, padre: Long? = null): String =
        "nueva_meta/${nivel.name}" + listOfNotNull(eje?.let { "eje=$it" }, anio?.let { "anio=$it" }, padre?.let { "padre=$it" }).let { if (it.isEmpty()) "" else it.joinToString("&", "?") }
    fun publicar(tipo: String = "LOGRO", meta: String? = null, texto: String? = null, anio: Int? = null, mes: Int? = null): String {
        val q = listOfNotNull(meta?.let { "meta=" + android.net.Uri.encode(it) }, texto?.let { "texto=" + android.net.Uri.encode(it) },
            anio?.let { "anio=$it" }, mes?.let { "mes=$it" })
        return "publicar/$tipo" + if (q.isEmpty()) "" else q.joinToString("&", "?")
    }
    fun resumen(anio: Int) = "resumen/$anio"
    fun album(anio: Int) = "album/$anio"
    fun albumArmar(alc: String) = "albumarmar/${android.net.Uri.encode(alc)}"
    fun diarioDe(id: String, nombre: String) = "diario_de/$id/${android.net.Uri.encode(nombre.ifBlank { "-" })}"
    fun post(id: String) = "post/$id"
    fun chat(id: String) = "chat/$id"
    fun cordada(id: String) = "cordada/$id"
    fun revision(tipo: com.rutaalacima.app.domain.model.Revision.Tipo, dia: java.time.LocalDate) = "revision/${tipo.name}/$dia"
    fun acompanado(id: String, nombre: String) = "acompanado/$id/${android.net.Uri.encode(nombre.ifBlank { "-" })}"
}

/** Pestaña: ícono relleno cuando está activa y de contorno cuando no (Material 3).
 *  [destino] es a dónde se navega (si la ruta lleva argumentos); [enBarra] = false: es pestaña (barra de arriba
 *  y de abajo) pero no tiene ícono en la barra de abajo (Aprende y Perfil se abren desde arriba en Hoy). */
private data class Pestana(val ruta: String, val titulo: Int, val icono: ImageVector, val iconoInactivo: ImageVector = icono,
    val destino: String = ruta, val enBarra: Boolean = true)

private val PESTANAS = listOf(
    Pestana(Rutas.HOY, R.string.tab_hoy, com.rutaalacima.app.ui.components.IconosRuta.Huellas, com.rutaalacima.app.ui.components.IconosRuta.HuellasContorno),
    Pestana(Rutas.RUTA, R.string.tab_ruta, Icons.Filled.Terrain, Icons.Outlined.Terrain),
    // La Brújula 1·9·81 es una función principal: va justo después de Mi ruta
    Pestana(Rutas.VISION, R.string.ruta_brujula, Icons.Filled.Explore, Icons.Outlined.Explore),
    Pestana(Rutas.COMUNIDAD, R.string.tab_comunidad, com.rutaalacima.app.ui.components.IconosRuta.Fogata, com.rutaalacima.app.ui.components.IconosRuta.FogataContorno),
    Pestana(Rutas.MENSAJES, R.string.mensajes, com.rutaalacima.app.ui.components.IconosRuta.Radio),
    Pestana(Rutas.FINANZAS, R.string.cu_titulo, com.rutaalacima.app.ui.components.IconosRuta.Finanzas, destino = Rutas.finanzas()),
    // Aprende y Perfil se abren desde arriba en Hoy (siguen siendo pestañas, sin ícono abajo)
    Pestana(Rutas.APRENDE, R.string.tab_aprende, com.rutaalacima.app.ui.components.IconosRuta.MapaRuta, com.rutaalacima.app.ui.components.IconosRuta.MapaRutaContorno, enBarra = false),
    Pestana(Rutas.PERFIL, R.string.tab_perfil, com.rutaalacima.app.ui.components.IconosRuta.Perfil, com.rutaalacima.app.ui.components.IconosRuta.PerfilContorno, enBarra = false),
)
/** Barra de abajo: Hoy, Mi ruta, Brújula, (Publicar), Comunidad, Mensajes y Ascenso financiero. */
private val EN_BARRA by lazy { PESTANAS.filter { it.enBarra } }

/** Todas las secciones, en el mismo orden y con los mismos íconos de la barra izquierda de la web.
 *  null en la posición de Publicar (la brújula de publicar va entre Evaluación y Comunidad, igual que la web). */
private data class Seccion(val ruta: String, val titulo: Int, val icono: ImageVector)
private val SECCIONES_TODAS: List<Seccion?> by lazy { listOf(
    Seccion(Rutas.HOY, R.string.tab_hoy, com.rutaalacima.app.ui.components.IconosRuta.Huellas),
    Seccion(Rutas.RUTA, R.string.tab_ruta, Icons.Filled.Terrain),
    Seccion(Rutas.VISION, R.string.ruta_brujula, Icons.Filled.Explore),
    Seccion(Rutas.evaluacion(), R.string.ev_titulo, Icons.Filled.Insights),
    null,
    Seccion(Rutas.COMUNIDAD, R.string.tab_comunidad, com.rutaalacima.app.ui.components.IconosRuta.Fogata),
    Seccion(Rutas.COACH, R.string.coach, com.rutaalacima.app.ui.components.IconosRuta.Coach),
    Seccion(Rutas.MENSAJES, R.string.mensajes, com.rutaalacima.app.ui.components.IconosRuta.Radio),
    Seccion(Rutas.APRENDE, R.string.tab_aprende, com.rutaalacima.app.ui.components.IconosRuta.MapaRuta),
    Seccion(Rutas.MOCHILA, R.string.mochila_titulo, com.rutaalacima.app.ui.components.IconosRuta.Mosqueton),
    Seccion(Rutas.FRASES, R.string.mis_frases, Icons.Filled.FormatQuote),
    Seccion(Rutas.finanzas(), R.string.cu_titulo, com.rutaalacima.app.ui.components.IconosRuta.Finanzas),
    Seccion(Rutas.PERFIL, R.string.tab_perfil, com.rutaalacima.app.ui.components.IconosRuta.Perfil),
) }

enum class EstadoApp { CARGANDO, ONBOARDING, LISTO }

class RootViewModel(c: AppContainer) : ViewModel() {
    /** Dónde se abre la app (ver [InicioApp]); se calcula con el mismo perfil que decide el estado. */
    @Volatile var inicio: String = Rutas.RUTA
        private set
    val estado: StateFlow<EstadoApp> = c.perfil.perfil
        .map {
            inicio = InicioApp.ruta(c.contexto, c.supabase.configurado && c.supabase.sesion.value != null, it.cumbreFrase.isNotBlank())
            if (it.onboardingCompleto) EstadoApp.LISTO else EstadoApp.ONBOARDING
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoApp.CARGANDO)
}

@Composable
fun RutaRoot() {
    val vm = rutaViewModel { RootViewModel(it) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    // Ventana de inicio animada una vez por arranque
    // Si la frase de hoy ya se abrió y no hay bloqueo con clave o huella, se entra directo (la rutina diaria
    // no repite el ritual del sello cada vez que se abre la app en el mismo día).
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var inicioVisto by androidx.compose.runtime.saveable.rememberSaveable {
        val c = (ctx.applicationContext as com.rutaalacima.app.RutaApp).container
        val abiertaHoy = com.rutaalacima.app.domain.model.FrasesDelDia.indice(java.time.LocalDate.now()) in c.frases.desbloqueadas.value
        androidx.compose.runtime.mutableStateOf(abiertaHoy && com.rutaalacima.app.seguridad.Bloqueo.modo(ctx) == com.rutaalacima.app.seguridad.ModoBloqueo.TOQUE)
    }
    // Con rostro, huella o clave: al volver tras 5 minutos fuera se pide otra vez (como la web y los bancos)
    val ciclo = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(ciclo) {
        var fuera = 0L
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            when (ev) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> fuera = System.currentTimeMillis()
                androidx.lifecycle.Lifecycle.Event.ON_START -> if (fuera > 0 && System.currentTimeMillis() - fuera >= 5 * 60_000L &&
                    com.rutaalacima.app.seguridad.Bloqueo.modo(ctx) != com.rutaalacima.app.seguridad.ModoBloqueo.TOQUE) inicioVisto = false
                else -> {}
            }
        }
        ciclo.lifecycle.addObserver(obs)
        onDispose { ciclo.lifecycle.removeObserver(obs) }
    }
    // La primera vez: la carta de bienvenida sellada (después se relee desde el perfil)
    var cartaLeida by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(com.rutaalacima.app.ui.inicio.CartaBienvenida.leida(ctx)) }
    if (!cartaLeida) {
        com.rutaalacima.app.ui.inicio.CartaBienvenidaScreen(onTerminar = {
            com.rutaalacima.app.ui.inicio.CartaBienvenida.marcar(ctx); cartaLeida = true; inicioVisto = true
        })
        return
    }
    if (!inicioVisto) {
        com.rutaalacima.app.ui.inicio.InicioScreen(onTerminar = { inicioVisto = true })
        return
    }
    when (estado) {
        EstadoApp.CARGANDO -> Box(Modifier.fillMaxSize().fondoPapel())
        EstadoApp.ONBOARDING -> OnboardingScreen()
        EstadoApp.LISTO -> { val inicio = androidx.compose.runtime.remember { vm.inicio }; AppPrincipal(inicio) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPrincipal(inicio: String = Rutas.RUTA) {
    val nav = rememberNavController()
    androidx.compose.runtime.SideEffect { com.rutaalacima.app.ui.bienestar.NavBienestar.abrir = { tab -> nav.navigate("${Rutas.BIENESTAR}?tab=$tab") } }
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val pestana = PESTANAS.firstOrNull { it.ruta == rutaActual }
    // Cimas a pantalla completa (como los videos cortos): sin barra superior y con la barra inferior de noche
    val inmersivo = rutaActual == Rutas.COMUNIDAD && com.rutaalacima.app.ui.theme.Inmersivo.activo
    // Cuentas que aún no aceptan la autorización de tratamiento de datos vigente (Ley 1581)
    com.rutaalacima.app.ui.legal.AutorizacionPendiente()

    // Código QR de SuRoute Web escaneado con la cámara: abrir la pantalla para confirmarlo
    val contenedor = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rutaalacima.app.RutaApp).container
    val codigoWeb by contenedor.web.codigoPendiente.collectAsStateWithLifecycle()
    // Al tocar una notificación de mensajes: ir directo a esa conversación
    val irA by contenedor.navegacionPendiente.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(irA) {
        irA?.let { destino ->
            contenedor.navegacionPendiente.value = null
            runCatching { nav.navigate(destino) { launchSingleTop = true } }
        }
    }
    // Una sola luz para el mundo: la del sol de este momento (el papel se calienta apenas al amanecer y al atardecer)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) { com.rutaalacima.app.ui.theme.LuzDelDia.actualizar(); kotlinx.coroutines.delay(60_000) }
    }
    androidx.compose.runtime.LaunchedEffect(codigoWeb) {
        if (codigoWeb != null && rutaActual != Rutas.WEB) nav.navigate(Rutas.WEB) { launchSingleTop = true }
    }
    // QR del Ascenso financiero de la web: aprobar con la huella
    com.rutaalacima.app.ui.finanzas.AprobarFinanzasWeb(contenedor)

    // Tableta o teléfono en horizontal: las pestañas van en un riel a la izquierda
    val ancho = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    var hojaSecciones by remember { mutableStateOf(false) }
    val perfilYo by contenedor.perfil.perfil.collectAsStateWithLifecycle(com.rutaalacima.app.data.local.PerfilEntity())
    val textoCuenta = stringResource(R.string.hs_cuenta)
    val irSeccion: (String) -> Unit = { r -> if (PESTANAS.any { it.ruta == r }) nav.irAPestana(r) else nav.navigate(r) }
    val celebracion by contenedor.celebracion.collectAsStateWithLifecycle()
  Box(Modifier.fillMaxSize().fondoPapel()) {
   Row(Modifier.fillMaxSize()) {
    if (ancho && pestana != null) {
        RielLateral(actual = rutaActual, onIr = irSeccion, onPublicar = { nav.navigate(Rutas.publicar()) })
    }
    // Al ganar un paso en cualquier pantalla: compartirlo con la mini-Brújula (y celebrar campamento y cumbre)
    com.rutaalacima.app.ui.comunidad.AvisosPasoGanado { texto -> nav.navigate(Rutas.publicar("LOGRO", texto = texto)) }
    // M3: la barra superior queda fija y toma el color del papel cuando el contenido pasa por debajo
    // Se esconde al bajar y vuelve al subir un poco: más espacio para el contenido sin perder el título ni el perfil
    val desplazamiento = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.weight(1f).nestedScroll(desplazamiento.nestedScrollConnection),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { androidx.compose.material3.SnackbarHost(com.rutaalacima.app.ui.theme.AvisoGlobal.host) },
        topBar = {
            // La Brújula trae su propia barra (año, Modelo), así que no se duplica
            if (pestana != null && pestana.ruta !in setOf(Rutas.VISION, Rutas.MENSAJES, Rutas.FINANZAS) && !inmersivo) {
                TopAppBar(
                    scrollBehavior = desplazamiento,
                    // El sello firma la app; el texto dice dónde estás (Mi ruta, Hoy, Comunidad…).
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(painterResource(R.drawable.logo_suroute_grueso), stringResource(R.string.app_name), Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(pestana.titulo), style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    actions = {
                        // El ojo vive solo en Ascenso financiero (su propia barra): allí se ven las cifras de dinero
                        if (pestana.ruta == Rutas.PERFIL) {
                            IconButton(onClick = { nav.navigate(Rutas.AJUSTES) }) { Icon(Icons.Filled.Settings, stringResource(R.string.ajustes)) }
                        } else if (!ancho) {
                            // Una sola puerta: tu foto abre tu perfil, Ajustes y las secciones que no están en la barra de abajo
                            IconButton(onClick = { hojaSecciones = true }) {
                                Box(Modifier.semantics { contentDescription = textoCuenta }) {
                                    com.rutaalacima.app.ui.comunidad.Avatar(perfilYo.nombre.ifBlank { "S" }, perfilYo.fotoPerfilUrl.ifBlank { perfilYo.fotoPerfil }, tamano = 32)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )
            }
        },
        bottomBar = {
            if (pestana != null) {
                Column {
                    // Mientras suena un audiolibro: pausa o vuelve al capítulo desde cualquier pestaña
                    com.rutaalacima.app.ui.workbook.MiniReproductor(onAbrir = { wb, sec -> nav.navigate(Rutas.seccion(wb, sec)) })
                    if (!ancho) {
                        if (inmersivo) com.rutaalacima.app.ui.theme.TemaNoche {
                            BarraNavegacion(actual = rutaActual, onIr = { nav.irAPestana(it) }, onPublicar = { nav.navigate(Rutas.publicar()) }, onMas = { hojaSecciones = true })
                        } else BarraNavegacion(actual = rutaActual, onIr = { nav.irAPestana(it) }, onPublicar = { nav.navigate(Rutas.publicar()) }, onMas = { hojaSecciones = true })
                    }
                }
            }
        },
    ) { padding ->
        val abrirWorkbook: (String) -> Unit = { nav.navigate(Rutas.workbook(it)) }
        val abrirSeccion: (String, Int) -> Unit = { id, i -> nav.navigate(Rutas.seccion(id, i)) }
        // Se abre en Hoy: el botón "Dar el paso de hoy" del sello lleva justo a marcar el día.
        // Movimiento M3: entre pestañas, "fade through" (se desvanece y aparece); al entrar a una pantalla,
        // "shared axis" (desliza 30 dp y aparece) y al volver, lo mismo al revés. Curva enfatizada.
        val enfatizada = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val salida = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
        val esPestana = { r: String? -> PESTANAS.any { it.ruta == r } }
        val eje = with(androidx.compose.ui.platform.LocalDensity.current) { 30.dp.roundToPx() }
        val alcanceRed = androidx.compose.runtime.rememberCoroutineScope()
        // @menciones y #etiquetas dentro de los textos: abren el perfil o la página de la etiqueta
        val abrirEnlaceRed: (String) -> Unit = { v ->
            when {
                v.startsWith("#") -> nav.navigate(Rutas.listado(v))
                v.startsWith("@") -> alcanceRed.launch { contenedor.red.idDeUsuario(v)?.let { nav.navigate(Rutas.persona(it)) } }
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(com.rutaalacima.app.ui.comunidad.LocalAbrirEnlaceRed provides abrirEnlaceRed) {
        NavHost(
            nav, startDestination = inicio,
            enterTransition = {
                if (esPestana(initialState.destination.route) && esPestana(targetState.destination.route))
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(210, delayMillis = 90, easing = enfatizada)) +
                        androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(210, delayMillis = 90, easing = enfatizada), initialScale = 0.96f)
                else androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300, easing = enfatizada)) { eje } +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300, easing = enfatizada))
            },
            exitTransition = {
                if (esPestana(initialState.destination.route) && esPestana(targetState.destination.route))
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90, easing = salida))
                else androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(300, easing = enfatizada)) { -eje } +
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200, easing = salida))
            },
            popEnterTransition = {
                androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300, easing = enfatizada)) { -eje } +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300, easing = enfatizada))
            },
            popExitTransition = {
                androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(300, easing = enfatizada)) { eje } +
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200, easing = salida))
            },
        ) {
            composable(Rutas.RUTA) {
                RutaScreen(
                    contentPadding = padding,
                    onPlanificador = { tab, fecha -> nav.navigate(Rutas.planificador(tab, fecha)) },
                    onNuevaMeta = { nav.navigate(Rutas.nuevaMeta(it)) },
                    onProposito = { nav.navigate(Rutas.proposito(it)) },
                    onPublicar = { nav.navigate(Rutas.publicar(it)) },
                    onAbrirPost = { nav.navigate(Rutas.post(it)) },
                    onKit = { nav.navigate(Rutas.KIT) },
                    onAjustes = { nav.navigate(Rutas.AJUSTES) },
                    onAlbum = { nav.navigate(Rutas.album(it)) },
                    onCuaderno = { nav.navigate(Rutas.CUADERNO) },
                    onVision = { nav.navigate(Rutas.VISION) },
                    onCompartirVision = { nav.navigate("vision?compartir=1") },
                    onNuevaMetaCampamento = { eje, anio -> nav.navigate(Rutas.nuevaMeta(com.rutaalacima.app.ui.metas.NivelMeta.ANIO, eje, anio)) },
                    onNuevaMetaCumbre = { eje, anio, id -> nav.navigate(Rutas.nuevaMeta(com.rutaalacima.app.ui.metas.NivelMeta.ANIO, eje, anio, id)) },
                    onLibro = { nav.navigate(Rutas.LIBRO) },
                    onCapsula = { nav.navigate(Rutas.capsula(it)) },
                )
            }
            composable(Rutas.HOY) {
                HoyScreen(
                    contentPadding = padding,
                    onAbrirWorkbook = abrirWorkbook,
                    onAbrirSeccion = abrirSeccion,
                    onIrA = { ruta -> if (PESTANAS.any { it.ruta == ruta }) nav.irAPestana(ruta) else nav.navigate(ruta) },
                )
            }
            composable(
                Rutas.METAS,
                arguments = listOf(navArgument("tab") { type = NavType.IntType }, navArgument("fecha") { type = NavType.StringType }),
            ) { e ->
                PlanificadorScreen(
                    tabInicial = e.arguments?.getInt("tab") ?: 0,
                    fechaInicial = e.arguments?.getString("fecha")?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() },
                    onBack = { nav.popBackStack() },
                    onNuevaMeta = { nav.navigate(Rutas.nuevaMeta(it)) },
                    onOpenProposito = { nav.navigate(Rutas.proposito(it)) },
                    onOpenWorkbook = abrirWorkbook,
                )
            }
            composable(Rutas.COMUNIDAD) {
                ComunidadScreen(
                    contentPadding = padding,
                    onAbrirPost = { nav.navigate(Rutas.post(it)) },
                    onPublicar = { nav.navigate(Rutas.publicar(it)) },
                    onCuenta = { nav.navigate(Rutas.AJUSTES) },
                    onAutor = { id, _ -> nav.navigate(Rutas.persona(id)) },
                    onCordadas = { nav.navigate(Rutas.CORDADAS) },
                    onMensajes = { nav.navigate(Rutas.MENSAJES) },
                    onHoy = { nav.irAPestana(Rutas.HOY) },
                    onChat = { nav.navigate(Rutas.chat(it)) },
                    onAvisos = { nav.navigate(Rutas.AVISOS) },
                    onBuscar = { nav.navigate(Rutas.PERSONAS) },
                    onBrujula = { nav.irAPestana(Rutas.VISION) },
                )
            }
            composable(Rutas.APRENDE) { AprendeScreen(padding, onOpen = abrirWorkbook, onMochila = { nav.navigate(Rutas.MOCHILA) }, onCompanero = { nav.navigate(Rutas.VISION_COMPANERO) }) }
            composable(Rutas.PERFIL) {
                PerfilScreen(
                    contentPadding = padding,
                    onAbrirPost = { nav.navigate(Rutas.post(it)) },
                    onPublicar = { nav.navigate(Rutas.publicar(it)) },
                    onEvaluarEjes = { nav.navigate(Rutas.EJES) },
                    onAjustes = { nav.navigate(Rutas.AJUSTES) },
                    onFrases = { nav.navigate(Rutas.FRASES) },
                    onVision = { nav.navigate(Rutas.VISION) },
                    onIrA = { ruta -> runCatching { nav.navigate(ruta) } },
                )
            }
            composable(Rutas.WORKBOOK, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                WorkbookIndexScreen(workbookId = id, onBack = { nav.popBackStack() }, onOpenSection = { abrirSeccion(id, it) })
            }
            composable(
                Rutas.SECCION,
                arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("index") { type = NavType.IntType }),
            ) { e ->
                SectionScreen(
                    workbookId = e.arguments?.getString("id").orEmpty(),
                    startIndex = e.arguments?.getInt("index") ?: 0,
                    onBack = { nav.popBackStack() },
                )
            }
            composable(Rutas.PROPOSITO, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                PropositoScreen(propositoId = e.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() },
                    onAnio = { a -> nav.navigate(Rutas.planificador(3, java.time.LocalDate.of(a, 1, 1))) })
            }
            composable(Rutas.KIT) {
                KitScreen(onBack = { nav.popBackStack() }, onOpenSection = abrirSeccion, onOpenWorkbook = abrirWorkbook)
            }
            composable(Rutas.EJES) { AxesScreen(onBack = { nav.popBackStack() }) }
            composable(Rutas.EVALUACION, arguments = listOf(navArgument("nivel") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                com.rutaalacima.app.ui.evaluacion.EvaluacionScreen(inicial = e.arguments?.getString("nivel"), onBack = { nav.popBackStack() }, onRuta = { nav.popBackStack() })
            }
            composable(Rutas.FINANZAS, arguments = listOf(navArgument("nivel") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                com.rutaalacima.app.ui.finanzas.AscensoFinancieroScreen(
                    inicial = e.arguments?.getString("nivel"),
                    onBack = { nav.popBackStack() },
                    onAprende = { nav.popBackStack(); nav.irAPestana(Rutas.APRENDE) },
                )
            }
            composable(Rutas.MOCHILA) { com.rutaalacima.app.ui.mochila.MochilaScreen(onBack = { nav.popBackStack() }, onOpen = abrirWorkbook) }
            composable(Rutas.COACH) { CoachScreen(onBack = { nav.popBackStack() }, onCoachVida = { nav.navigate(Rutas.COACH_VIDA) }, onPlan = { nav.navigate(Rutas.PLAN) }) }
            composable(Rutas.NUEVA_META, arguments = listOf(
                navArgument("nivel") { type = NavType.StringType },
                navArgument("eje") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("anio") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("padre") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { e ->
                val nivel = runCatching { NivelMeta.valueOf(e.arguments?.getString("nivel").orEmpty()) }.getOrDefault(NivelMeta.MES)
                NuevaMetaScreen(
                    nivelInicial = nivel,
                    ejeInicial = e.arguments?.getString("eje")?.takeIf { it.isNotBlank() },
                    anioInicial = e.arguments?.getString("anio")?.toIntOrNull(),
                    padreInicial = e.arguments?.getString("padre")?.toLongOrNull(),
                    onBack = { nav.popBackStack() },
                    onCompartir = { nav.popBackStack(); nav.navigate(Rutas.publicar("META")) },
                    onAbrirWorkbook = abrirWorkbook,
                )
            }
            composable(Rutas.PUBLICAR, arguments = listOf(
                navArgument("tipo") { type = NavType.StringType },
                navArgument("meta") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("texto") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("anio") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("mes") { type = NavType.StringType; nullable = true; defaultValue = null },
            )) { e ->
                val tipo = e.arguments?.getString("tipo").orEmpty()
                val meta = e.arguments?.getString("meta")
                // Texto que llega escrito (frase del día, resumen del año) o el de un logro recién cumplido
                val texto = e.arguments?.getString("texto") ?: if (tipo == "LOGRO") meta?.let { stringResource(R.string.logro_texto_inicial, it) } else null
                PublicarScreen(tipoInicial = tipo, onBack = { nav.popBackStack() }, metaInicial = meta, textoInicial = texto,
                    anioInicial = e.arguments?.getString("anio")?.toIntOrNull(), mesInicial = e.arguments?.getString("mes")?.toIntOrNull())
            }
            composable(Rutas.RESUMEN, arguments = listOf(navArgument("anio") { type = NavType.IntType })) { e ->
                com.rutaalacima.app.ui.hoy.ResumenAnioScreen(
                    anio = e.arguments?.getInt("anio") ?: java.time.LocalDate.now().year,
                    onBack = { nav.popBackStack() },
                    onPublicar = { titulo, texto -> nav.navigate(Rutas.publicar("REFLEXION", titulo, texto)) },
                )
            }
            composable(Rutas.CIELO) { com.rutaalacima.app.ui.components.MirarCieloScreen(onCerrar = { nav.popBackStack() }) }
            composable(Rutas.PLAN) { com.rutaalacima.app.ui.plan.PlanScreen(onBack = { nav.popBackStack() }, onCuenta = { nav.navigate(Rutas.AJUSTES) }) }
            composable(Rutas.MODERACION) { com.rutaalacima.app.ui.moderacion.ModeracionScreen(onBack = { nav.popBackStack() }) }
            composable(Rutas.CARTA) { com.rutaalacima.app.ui.inicio.CartaBienvenidaScreen(onTerminar = { nav.popBackStack() }) }
            composable(Rutas.SELLO) { com.rutaalacima.app.ui.inicio.InicioScreen(onTerminar = { nav.popBackStack() }) }
            composable(Rutas.POST, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                PostDetalleScreen(
                    postId = e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onChat = { nav.navigate(Rutas.chat(it)) },
                )
            }
            composable(Rutas.AVISOS) {
                com.rutaalacima.app.ui.comunidad.AvisosScreen(onBack = { nav.popBackStack() }, onPost = { nav.navigate(Rutas.post(it)) },
                    onPersona = { if (it.isNotBlank()) nav.navigate(Rutas.persona(it)) }, onPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) })
            }
            composable(Rutas.PRIVACIDAD) { com.rutaalacima.app.ui.comunidad.PrivacidadScreen(onBack = { nav.popBackStack() }) }
            composable(Rutas.LISTADO, arguments = listOf(navArgument("clave") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.comunidad.ListadoPublicacionesScreen(clave = e.arguments?.getString("clave").orEmpty(),
                    onBack = { nav.popBackStack() }, onPost = { nav.navigate(Rutas.post(it)) })
            }
            composable(Rutas.PERSONAS) {
                com.rutaalacima.app.ui.comunidad.BuscarPersonasScreen(onBack = { nav.popBackStack() }, onPersona = { nav.navigate(Rutas.persona(it)) }, onListado = { nav.navigate(Rutas.listado(it)) })
            }
            composable(Rutas.PERSONA, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.comunidad.PersonaScreen(
                    id = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() },
                    onPost = { nav.navigate(Rutas.post(it)) }, onChat = { nav.navigate(Rutas.chat(it)) },
                    onDiario = { id, nombre -> nav.navigate(Rutas.diarioDe(id, nombre)) },
                )
            }
            composable(Rutas.AJUSTES) {
                AjustesScreen(onBack = { nav.popBackStack() }, onFrases = { nav.navigate(Rutas.FRASES) }, onWeb = { nav.navigate(Rutas.WEB) })
            }
            composable(Rutas.VISION_COMPANERO) { com.rutaalacima.app.ui.vision.VisionScreen(onBack = { nav.popBackStack() }, onGuia = { nav.navigate(Rutas.workbook(it)) }, onIrA = { nav.navigate(it) }, abrirCompanero = true) }
            composable(Rutas.VISION) { com.rutaalacima.app.ui.vision.VisionScreen(onBack = { nav.popBackStack() }, onGuia = { nav.navigate(Rutas.workbook(it)) }, onIrA = { nav.navigate(it) }) }
            composable(Rutas.VISION_COMPARTIR, arguments = listOf(navArgument("compartir") { type = NavType.StringType; nullable = true; defaultValue = null })) {
                com.rutaalacima.app.ui.vision.VisionScreen(onBack = { nav.popBackStack() }, onGuia = { nav.navigate(Rutas.workbook(it)) }, compartir = true, onIrA = { nav.navigate(it) })
            }
            composable(Rutas.WEB) {
                com.rutaalacima.app.ui.web.WebScreen(onBack = { nav.popBackStack() }, onCuenta = { nav.navigate(Rutas.AJUSTES) })
            }
            composable(Rutas.MENSAJES) {
                com.rutaalacima.app.ui.mensajes.MensajesScreen(
                    onBack = { nav.popBackStack() },
                    onAbrir = { nav.navigate(Rutas.chat(it)) },
                    onCuenta = { nav.navigate(Rutas.AJUSTES) },
                    onCoachVida = { nav.navigate(Rutas.COACH_VIDA) },
                    onContactos = { nav.navigate(Rutas.CONTACTOS) },
                    onCordadas = { nav.navigate(Rutas.CORDADAS) },
                )
            }
            composable(Rutas.CONTACTOS) {
                com.rutaalacima.app.ui.mensajes.ContactosScreen(
                    onBack = { nav.popBackStack() },
                    onChat = { nav.navigate(Rutas.chat(it)) },
                    onPersona = { nav.navigate(Rutas.persona(it)) },
                )
            }
            composable(Rutas.CHAT, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.mensajes.ChatScreen(id = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable(Rutas.COACH_VIDA) {
                com.rutaalacima.app.ui.mensajes.CoachVidaScreen(
                    onBack = { nav.popBackStack() },
                    onChat = { nav.navigate(Rutas.chat(it)) },
                    onAcompanado = { id, nombre -> nav.navigate(Rutas.acompanado(id, nombre)) },
                    onCuenta = { nav.navigate(Rutas.AJUSTES) },
                    onRevisarCoaches = { com.rutaalacima.app.ui.moderacion.ModeracionInicio.pestana = 2; nav.navigate(Rutas.MODERACION) },
                )
            }
            composable(
                Rutas.ACOMPANADO,
                arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("nombre") { type = NavType.StringType }),
            ) { e ->
                com.rutaalacima.app.ui.mensajes.AcompanadoScreen(
                    id = e.arguments?.getString("id").orEmpty(),
                    nombre = e.arguments?.getString("nombre").orEmpty().let { if (it == "-") "" else it },
                    onBack = { nav.popBackStack() },
                    onChat = { nav.navigate(Rutas.chat(it)) },
                )
            }
            composable(
                Rutas.REVISION,
                arguments = listOf(navArgument("tipo") { type = NavType.StringType }, navArgument("dia") { type = NavType.StringType }),
            ) { e ->
                val tipo = runCatching { com.rutaalacima.app.domain.model.Revision.Tipo.valueOf(e.arguments?.getString("tipo").orEmpty()) }
                    .getOrDefault(com.rutaalacima.app.domain.model.Revision.Tipo.SEMANA)
                val dia = runCatching { java.time.LocalDate.parse(e.arguments?.getString("dia")) }.getOrDefault(java.time.LocalDate.now())
                com.rutaalacima.app.ui.hoy.RevisionScreen(tipo, dia, onBack = { nav.popBackStack() })
            }
            composable(Rutas.CORDADAS) {
                com.rutaalacima.app.ui.cordadas.CordadasScreen(
                    onBack = { nav.popBackStack() }, onAbrir = { nav.navigate(Rutas.cordada(it)) }, onCuenta = { nav.navigate(Rutas.AJUSTES) },
                )
            }
            composable(Rutas.CORDADA, arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.cordadas.CordadaScreen(id = e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable(Rutas.DIARIO) {
                com.rutaalacima.app.ui.perfil.DiarioScreen(onBack = { nav.popBackStack() }, onAnio = { nav.navigate(Rutas.album(it)) },
                    onRecuerdo = { nav.navigate(Rutas.publicar("LOGRO", anio = it)) })
            }
            composable(Rutas.ALBUM, arguments = listOf(navArgument("anio") { type = NavType.IntType })) { e ->
                com.rutaalacima.app.ui.perfil.AlbumAnioScreen(
                    anio = e.arguments?.getInt("anio") ?: java.time.LocalDate.now().year, onBack = { nav.popBackStack() },
                    onAbrirPost = { nav.navigate(Rutas.post(it)) }, onRecuerdo = { nav.navigate(Rutas.publicar("LOGRO", anio = it)) },
                    onArmar = { nav.navigate(if (it.isBlank()) Rutas.ALBUMES else Rutas.albumArmar(it)) },
                )
            }
            composable(Rutas.CUADERNO) {
                com.rutaalacima.app.ui.cuaderno.CuadernoScreen(onBack = { if (nav.currentDestination?.route == Rutas.CUADERNO) nav.popBackStack() }, onArmar = { nav.navigate(Rutas.albumArmar(it)) }, onBrujula = { nav.navigate(Rutas.VISION) })
            }
            composable(Rutas.CUADERNO_ALBUM, arguments = listOf(navArgument("alc") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.cuaderno.CuadernoScreen(onBack = { if (nav.currentDestination?.route == Rutas.CUADERNO_ALBUM) nav.popBackStack() }, onArmar = { if (nav.currentDestination?.route == Rutas.CUADERNO_ALBUM) nav.popBackStack() },
                    onBrujula = { nav.navigate(Rutas.VISION) }, albumDe = e.arguments?.getString("alc").orEmpty())
            }
            composable(Rutas.ALBUMES) {
                com.rutaalacima.app.ui.album.MisAlbumesScreen(onAbrir = { nav.navigate(Rutas.albumArmar(it)) }, onBack = { nav.popBackStack() })
            }
            composable(Rutas.ALBUM_ARMAR, arguments = listOf(navArgument("alc") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.album.ArmarAlbumScreen(alc = e.arguments?.getString("alc").orEmpty().ifBlank { java.time.LocalDate.now().year.toString() }, onBack = { nav.popBackStack() }, onCuaderno = { nav.navigate(Rutas.cuadernoAlbum(it)) })
            }
            composable(Rutas.DIARIO_DE, arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("nombre") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.perfil.DiarioAjenoScreen(
                    autorId = e.arguments?.getString("id").orEmpty(), nombre = e.arguments?.getString("nombre").orEmpty().let { if (it == "-") "" else it },
                    onBack = { nav.popBackStack() }, onAbrirPost = { nav.navigate(Rutas.post(it)) },
                )
            }
            composable(Rutas.CONSTANCIA) { com.rutaalacima.app.ui.hoy.ConstanciaScreen(onBack = { nav.popBackStack() }, onResumen = { nav.navigate(Rutas.resumen(it)) }) }
            // Bienestar ya vive en cada día; esta pantalla guarda las herramientas (respirar, práctica y patrones)
            composable("${Rutas.BIENESTAR}?tab={tab}", arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })) { e ->
                com.rutaalacima.app.ui.bienestar.BienestarScreen(onBack = { nav.popBackStack() }, tabInicial = e.arguments?.getInt("tab") ?: 0)
            }
            composable(Rutas.FRASES) { com.rutaalacima.app.ui.frases.FrasesScreen(onBack = { nav.popBackStack() }, onAlto = { nav.navigate(Rutas.ALTO) }) }
            composable(Rutas.LIBRO) {
                com.rutaalacima.app.ui.ruta.LibroCumbresScreen(onBack = { nav.popBackStack() }, onCapsula = { nav.navigate(Rutas.capsula(it)) },
                    onAnio = { nav.navigate(Rutas.libroAnio(it)) }, onPost = { nav.navigate(Rutas.post(it)) },
                    onPublicar = { nav.navigate(Rutas.publicar("LOGRO", texto = it)) })
            }
            composable(Rutas.CAPSULA, arguments = listOf(navArgument("ym") { type = NavType.StringType })) { e ->
                com.rutaalacima.app.ui.ruta.CapsulaScreen(e.arguments?.getString("ym").orEmpty(), onBack = { nav.popBackStack() },
                    onPublicar = { nav.navigate(Rutas.publicar("REFLEXION", texto = it)) })
            }
            composable(Rutas.LIBRO_ANIO, arguments = listOf(navArgument("anio") { type = NavType.IntType })) { e ->
                com.rutaalacima.app.ui.ruta.LibroAnioScreen(e.arguments?.getInt("anio") ?: java.time.LocalDate.now().year, onBack = { nav.popBackStack() },
                    onPublicar = { nav.navigate(Rutas.publicar("REFLEXION", texto = it)) })
            }
            composable(Rutas.ALTO) { com.rutaalacima.app.ui.alto.AltoScreen(onBack = { nav.popBackStack() }) }
        }
        }
    }
   }
    // Meta cumplida: la bandera se clava en la cumbre
    if (hojaSecciones) HojaSecciones(actual = rutaActual, nombre = perfilYo.nombre, foto = perfilYo.fotoPerfilUrl.ifBlank { perfilYo.fotoPerfil },
        onIr = irSeccion, onAjustes = { nav.navigate(Rutas.AJUSTES) }, onCerrar = { hojaSecciones = false })
    // Momentos de la ruta: la moneda al bolsillo (Págate primero) y el sello de lacre (día completo)
    com.rutaalacima.app.ui.components.CapaMomentos()
    celebracion?.let { c ->
        com.rutaalacima.app.ui.components.CelebracionCumbre(c, onFin = { contenedor.celebracion.value = null }, onCompartir = {
            // Como en Strava: el logro se puede compartir al instante, ya con la meta vinculada
            contenedor.celebracion.value = null
            nav.navigate(Rutas.publicar("LOGRO", c.titulo))
        })
    }
  }
}

/** Riel para pantallas anchas (tableta, plegable o teléfono acostado): las mismas secciones, el mismo orden y los mismos
 *  íconos de la barra izquierda de la web. Solo íconos; el nombre aparece al dejar el dedo o el puntero encima. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RielLateral(actual: String?, onIr: (String) -> Unit, onPublicar: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxHeight().width(72.dp).background(colores.surface).verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.material3.Icon(painterResource(R.drawable.logo_suroute_grueso), stringResource(R.string.app_name), Modifier.size(34.dp), tint = colores.onSurface)
        Spacer(Modifier.height(8.dp))
        SECCIONES_TODAS.forEach { sec ->
            val nombre = sec?.let { stringResource(it.titulo) } ?: stringResource(R.string.publicar)
            val activa = sec != null && actual != null && (actual == sec.ruta || actual.substringBefore('?') == sec.ruta.substringBefore('?'))
            androidx.compose.material3.TooltipBox(
                positionProvider = androidx.compose.material3.TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text(nombre) } },
                state = androidx.compose.material3.rememberTooltipState(),
            ) {
                if (sec == null) androidx.compose.material3.FilledTonalIconButton(onClick = onPublicar, modifier = Modifier.size(48.dp)) {
                    Icon(com.rutaalacima.app.ui.components.IconoPublicar, nombre)
                } else IconButton(onClick = { onIr(sec.ruta) },
                    modifier = Modifier.size(48.dp).background(if (activa) colores.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                        .semantics { selected = activa }) {
                    Icon(sec.icono, nombre, tint = if (activa) colores.onSecondaryContainer else colores.onSurfaceVariant)
                }
            }
        }
    }
}

/** En el teléfono: todas las secciones (las de la barra izquierda de la web) en una hoja, en el mismo orden. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaSecciones(actual: String?, nombre: String, foto: String, onIr: (String) -> Unit, onAjustes: () -> Unit, onCerrar: () -> Unit) {
    // Lo que no está en la barra de abajo, en dos grupos (nada se repite)
    val grupos = listOf(
        R.string.hs_crecer to listOf(
            Seccion(Rutas.LIBRO, R.string.lb_titulo, Icons.Filled.Terrain),
            Seccion(Rutas.APRENDE, R.string.tab_aprende, com.rutaalacima.app.ui.components.IconosRuta.MapaRuta),
            Seccion(Rutas.COACH, R.string.coach, com.rutaalacima.app.ui.components.IconosRuta.Coach),
            Seccion(Rutas.evaluacion(), R.string.ev_titulo, Icons.Filled.Insights),
        ),
        R.string.hs_herramientas to listOf(
            Seccion(Rutas.MOCHILA, R.string.mochila_titulo, com.rutaalacima.app.ui.components.IconosRuta.Mosqueton),
            Seccion(Rutas.FRASES, R.string.mis_frases, Icons.Filled.FormatQuote),
        ),
    )
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Tu cuenta: foto, nombre, Ver mi perfil y Ajustes
            Row(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.rutaalacima.app.ui.comunidad.Avatar(nombre.ifBlank { "S" }, foto, tamano = 48)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nombre.ifBlank { stringResource(R.string.tab_perfil) }, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    androidx.compose.material3.TextButton(onClick = { onCerrar(); onIr(Rutas.PERFIL) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(stringResource(R.string.hs_ver_perfil))
                    }
                }
                IconButton(onClick = { onCerrar(); onAjustes() }) { Icon(Icons.Filled.Settings, stringResource(R.string.ajustes)) }
            }
            // Lo que más haces (tus atajos, editables): viven aquí, a un deslizamiento desde cualquier pantalla
            com.rutaalacima.app.ui.hoy.LoQueMasHaces(onIrA = { onCerrar(); onIr(it) })
            grupos.forEach { (titulo, secciones) ->
                Text(stringResource(titulo), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                Row(Modifier.fillMaxWidth()) {
                    secciones.forEach { sec ->
                        val activa = actual != null && actual.substringBefore('?') == sec.ruta.substringBefore('?')
                        Column(Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .clickable { onCerrar(); onIr(sec.ruta) }.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(48.dp).background(if (activa) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Icon(sec.icono, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(stringResource(sec.titulo), style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp))
                        }
                    }
                    repeat(3 - secciones.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun NavHostController.irAPestana(ruta: String) {
    navigate(ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Barra de navegación inferior (Material 3), sobria y limpia: solo íconos, sin sombra, separada del
 * contenido por una línea fina de papel. El destino activo lleva el ícono relleno dentro de una píldora
 * dorada suave; los demás, el ícono de contorno en tinta tenue. En el centro, "Publicar" con una brújula.
 *
 * Al apoyar el dedo aparece el nombre en una etiqueta discreta; si se desliza por la barra, la etiqueta
 * sigue al dedo (con un toque háptico leve en cada ícono) y al soltar se abre ese destino. Con TalkBack
 * cada ícono se anuncia con su nombre y se activa con doble toque.
 */
@Composable
private fun BarraNavegacion(actual: String?, onIr: (String) -> Unit, onPublicar: () -> Unit, onMas: () -> Unit = {}) {
    val colores = MaterialTheme.colorScheme
    var sobre by remember { mutableStateOf<Int?>(null) }
    val ir by androidx.compose.runtime.rememberUpdatedState(onIr)
    val publicar by androidx.compose.runtime.rememberUpdatedState(onPublicar)
    val mas by androidx.compose.runtime.rememberUpdatedState(onMas)
    val haptico = androidx.compose.ui.platform.LocalHapticFeedback.current
    val n = EN_BARRA.size + 1
    fun pestanaEn(k: Int): Pestana? = if (k == CENTRO) null else EN_BARRA[if (k < CENTRO) k else k - 1]
    val nombrePublicar = stringResource(R.string.publicar)
    Column(Modifier.fillMaxWidth().background(colores.surface)) {
        androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = colores.outlineVariant.copy(alpha = 0.7f))
        // El asa: deslizar hacia arriba sobre la barra abre todas las secciones (como en la web)
        Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(28.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(colores.outlineVariant))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(56.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val abajo = awaitFirstDown()
                        fun indice(x: Float) = (x / size.width * n).toInt().coerceIn(0, n - 1)
                        var i = indice(abajo.position.x)
                        sobre = i
                        haptico.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        var soltado = false; var subio = false
                        val umbral = 36.dp.toPx()
                        try {
                            while (true) {
                                val evento = awaitPointerEvent()
                                val c = evento.changes.firstOrNull { it.id == abajo.id } ?: break
                                if (!c.pressed) { soltado = true; break }
                                if (abajo.position.y - c.position.y > umbral) { subio = true; c.consume(); break }
                                val j = indice(c.position.x)
                                if (j != i) {
                                    i = j; sobre = j
                                    haptico.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                }
                                c.consume()
                            }
                        } finally { sobre = null }
                        if (subio) { haptico.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); mas() }
                        else if (soltado) pestanaEn(i)?.let { ir(it.destino) } ?: publicar()
                    }
                }
                .semantics { isTraversalGroup = true },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (k in 0 until n) {
                val p = pestanaEn(k)
                val nombre = p?.let { stringResource(it.titulo) } ?: nombrePublicar
                IconoBarra(
                    icono = p?.let { if (actual == it.ruta) it.icono else it.iconoInactivo } ?: com.rutaalacima.app.ui.components.IconoPublicar,
                    nombre = nombre,
                    elegida = p != null && actual == p.ruta,
                    esPublicar = p == null,
                    tocando = sobre == k,
                    onClick = { if (p != null) onIr(p.destino) else onPublicar() },
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.IconoBarra(
    icono: ImageVector, nombre: String, elegida: Boolean, esPublicar: Boolean, tocando: Boolean, onClick: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    // La píldora se abre desde el centro (salida suave, sin rebote); al tocar se ve tenue
    val escala by androidx.compose.animation.core.animateFloatAsState(
        if (elegida || tocando) 1f else 0.55f,
        androidx.compose.animation.core.tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "pildora",
    )
    val alfa by androidx.compose.animation.core.animateFloatAsState(
        when { elegida -> 1f; tocando -> 0.6f; else -> 0f },
        androidx.compose.animation.core.tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "alfa",
    )
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics {
                role = if (esPublicar) Role.Button else Role.Tab
                if (!esPublicar) selected = elegida
                contentDescription = nombre
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 32.dp)
                .graphicsLayer { scaleX = escala; alpha = alfa }
                .background(colores.onSurface.copy(alpha = 0.09f), CircleShape),  // píldora neutra, sin acento de color
        )
        Icon(
            icono, contentDescription = null, modifier = Modifier.size(24.dp),
            tint = when {
                elegida -> colores.onSurface          // todos iguales: Publicar no lleva acento propio
                else -> colores.onSurfaceVariant
            },
        )
        // Nombre del destino mientras el dedo está encima (etiqueta sobria, como la de Material 3)
        androidx.compose.animation.AnimatedVisibility(
            visible = tocando,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .wrapContentSize(unbounded = true)
                .offset(y = (-40).dp)
                .zIndex(1f),
        ) {
            Text(
                nombre, maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
                color = colores.inverseOnSurface,
                modifier = Modifier
                    .background(colores.inverseSurface, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** Posición de Publicar en la barra: en medio, como en otras redes. */
private const val CENTRO = 3
