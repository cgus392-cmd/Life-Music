/*
 * Life Music — «La plaza de las luces»: el Aguinaldo en 3D.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.aguinaldo

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Uri
import android.util.Log
import android.util.LruCache
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cglabs.lifemusic.BuildConfig
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.ui.component.GlassEffectConfig
import com.cglabs.lifemusic.ui.component.LocalAppBackdrop
import com.cglabs.lifemusic.ui.component.LocalGlassEffectConfig
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.layerBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.cglabs.lifemusic.ui.component.isGlassSupported
import com.cglabs.lifemusic.ui.component.liquidGlass
import com.cglabs.lifemusic.utils.ModoLigero
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * «La plaza de las luces» (maqueta aprobada por CG el 03-12, Brand/maquetas/2026-12-03-aguinaldo-3d).
 *
 * Parte 1: la vuelta horneada. Blender renderiza una vuelta de la camara alrededor del arbol (72 cuadros en el completo,
 * 36 en el ligero). La app la baja una vez de lifemusic.app, la guarda y la gira con el dedo. El telefono no calcula
 * nada de 3D: solo muestra imagenes, por eso se ve igual de bonito en el A04s. Mientras no haya vuelta (sin red, o
 * todavia no publicada), el Aguinaldo se ve como siempre.
 */
object Plaza {
    private const val BASE = "https://lifemusic.app/aguinaldo/plaza/v1/"

    /** Ningun cuadro de la vuelta pesa tanto; si llega algo mas grande, no es nuestro. */
    private const val MAXIMO_POR_CUADRO = 4L * 1024 * 1024

    /** La intro pesa unos 6,6 MB (7 s a 720 × 1558 con su musica). */
    private const val MAXIMO_INTRO = 16L * 1024 * 1024

    sealed interface Estado {
        data object NoHay : Estado
        data class Bajando(val hechos: Int, val total: Int) : Estado
        data class Lista(val carpeta: File, val cuadros: Int, val tema: String, val ligero: Boolean, val version: String) : Estado {
            /** Las posiciones de cada cuadro (parte 2). Fuera de la igualdad: la misma vuelta no reinicia el visor. */
            internal var mapa: MapaVuelta? = null
        }
    }

    private val estadoInterno = MutableStateFlow<Estado>(Estado.NoHay)
    val estado: StateFlow<Estado> = estadoInterno

    /** La intro cinematica (CG la aprobo el 03-12), si ya esta guardada en el telefono. */
    private val introInterna = MutableStateFlow<File?>(null)
    val intro: StateFlow<File?> = introInterna
    private val candado = Mutex()

    private val cliente by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    }

    private fun nombre(i: Int) = "%03d.webp".format(i)

    internal fun cuadro(carpeta: File, i: Int) = File(carpeta, nombre(i))

    private fun carpeta(context: Context, tema: String, nivel: String) =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "aguinaldo-plaza/$tema/$nivel")

    /**
     * Deja lista la mejor vuelta posible. Lo ya guardado se muestra de una, sin red. Luego se baja lo que falte: con
     * datos moviles solo el ligero (unos 2 MB), y el completo espera al wifi. El tema claro, si todavia no existe en
     * el servidor, usa el oscuro.
     */
    suspend fun preparar(context: Context, oscuro: Boolean) {
        if (!candado.tryLock()) return
        try {
            withContext(Dispatchers.IO) { runCatching { prepararAdentro(context.applicationContext, oscuro) } }
        } finally {
            candado.unlock()
        }
    }

    private fun prepararAdentro(context: Context, oscuro: Boolean) {
        leerIntro(context)?.let { introInterna.value = it }
        val medida = context.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered ?: true
        prepararVuelta(context, oscuro, medida)
        // La intro solo con wifi: son 6,6 MB y es un adorno, no vale gastarle los datos a nadie.
        if (!medida) bajarIntro(context)?.let { introInterna.value = it }
    }

    private fun prepararVuelta(context: Context, oscuro: Boolean, medida: Boolean) {
        val gamaBaja = ModoLigero.esGamaBaja(context)
        val temas = if (oscuro) listOf("oscuro") else listOf("claro", "oscuro")
        val niveles = if (gamaBaja) listOf("ligero") else listOf("completo", "ligero")
        val guardada = temas.firstNotNullOfOrNull { t -> niveles.firstNotNullOfOrNull { n -> leerGuardada(context, t, n) } }
        if (guardada != null) estadoInterno.value = guardada
        val nivel = if (gamaBaja || (medida && guardada?.ligero != false)) "ligero" else "completo"
        if (medida && guardada != null && !guardada.ligero) {
            // Ya hay un completo; con datos moviles solo se revisa si cambio, sin bajar uno mejor.
            bajar(context, guardada.tema, "completo", mostrar = false)?.let { estadoInterno.value = it }
            return
        }
        for (tema in temas) {
            val lista = bajar(context, tema, nivel, mostrar = guardada == null) ?: continue
            estadoInterno.value = lista
            // Con el completo bajado, el ligero sobra.
            if (!lista.ligero) carpeta(context, tema, "ligero").deleteRecursively()
            return
        }
        if (guardada == null) estadoInterno.value = Estado.NoHay
    }

    /** La vuelta guardada, si esta completa: vuelta.json se escribe al final, cuando ya bajaron todos los cuadros. */
    private fun leerGuardada(context: Context, tema: String, nivel: String): Estado.Lista? {
        val dir = carpeta(context, tema, nivel)
        val json = File(dir, "vuelta.json").takeIf { it.isFile }?.let { runCatching { JSONObject(it.readText()) }.getOrNull() } ?: return null
        val cuadros = json.optInt("cuadros")
        if (cuadros !in 8..360 || (0 until cuadros).any { cuadro(dir, it).length() == 0L }) return null
        val version = File(dir, "version.txt").takeIf { it.isFile }?.readText() ?: json.optString("version")
        return lista(dir, cuadros, tema, nivel, version)
    }

    private fun lista(dir: File, cuadros: Int, tema: String, nivel: String, version: String) =
        Estado.Lista(dir, cuadros, tema, nivel == "ligero", version).also { it.mapa = MapaVuelta.leer(File(dir, "vuelta.json")) }

    private fun bajar(context: Context, tema: String, nivel: String, mostrar: Boolean): Estado.Lista? {
        val ruta = "$BASE$tema/$nivel/"
        val texto = pedirTexto(ruta + "vuelta.json") ?: return null
        val json = runCatching { JSONObject(texto) }.getOrNull() ?: return null
        val version = json.optString("version")
        val cuadros = json.optInt("cuadros")
        if (version.isEmpty() || cuadros !in 8..360) return null
        val dir = carpeta(context, tema, nivel)
        // Otra version de la vuelta (Diseño la volvio a renderizar): se empieza de cero. Si la bajada se corto a medias
        // con la misma version, se sigue donde iba.
        val versionGuardada = File(dir, "version.txt").takeIf { it.isFile }?.readText()
        if (versionGuardada != version) {
            dir.deleteRecursively()
            dir.mkdirs()
            File(dir, "version.txt").writeText(version)
        }
        var hechos = (0 until cuadros).count { cuadro(dir, it).length() > 0L }
        if (mostrar && hechos < cuadros) estadoInterno.value = Estado.Bajando(hechos, cuadros)
        for (i in 0 until cuadros) {
            val destino = cuadro(dir, i)
            if (destino.length() > 0L) continue
            if (!bajarArchivo(ruta + nombre(i), destino)) return null
            hechos++
            if (mostrar) estadoInterno.value = Estado.Bajando(hechos, cuadros)
        }
        File(dir, "vuelta.json").writeText(texto)
        return lista(dir, cuadros, tema, nivel, version)
    }

    private fun carpetaIntro(context: Context) = File(context.getExternalFilesDir(null) ?: context.filesDir, "aguinaldo-plaza/intro")

    /** La intro guardada: version.txt se escribe despues de que intro.mp4 quedo completo. */
    private fun leerIntro(context: Context): File? {
        val dir = carpetaIntro(context)
        val video = File(dir, "intro.mp4")
        return video.takeIf { it.length() > 0L && File(dir, "version.txt").isFile }
    }

    private fun bajarIntro(context: Context): File? {
        val texto = pedirTexto(BASE + "intro.json") ?: return null
        val version = runCatching { JSONObject(texto).optString("version") }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return null
        val dir = carpetaIntro(context)
        val video = File(dir, "intro.mp4")
        val marca = File(dir, "version.txt")
        if (marca.isFile && marca.readText() == version && video.length() > 0L) return video
        // Mientras baja la nueva, el boton de repetir no debe abrir un video a medio escribir.
        introInterna.value = null
        dir.deleteRecursively()
        dir.mkdirs()
        if (!bajarArchivo(BASE + "intro.mp4", video, MAXIMO_INTRO)) return null
        marca.writeText(version)
        return video
    }

    private val preferencias = "aguinaldo_plaza"

    private fun hoy() = LocalDate.now(Aguinaldo.ZONA).toString()

    /**
     * La intro sale la primera vez de cada dia que se entra al Aguinaldo (INTRO.md): despues ya no, para no cansar.
     * Para verla siempre al probar, sin compilar: `adb shell setprop log.tag.LifeMusicIntro V` (y "" para volver).
     */
    fun tocaIntro(context: Context): Boolean =
        Log.isLoggable("LifeMusicIntro", Log.VERBOSE) ||
            context.getSharedPreferences(preferencias, Context.MODE_PRIVATE).getString("intro_dia", null) != hoy()

    fun introVista(context: Context) {
        context.getSharedPreferences(preferencias, Context.MODE_PRIVATE).edit().putString("intro_dia", hoy()).apply()
    }

    private fun pedido(url: String) = Request.Builder().url(url).header("User-Agent", "LifeMusic/${BuildConfig.VERSION_NAME}").build()

    private fun pedirTexto(url: String): String? = runCatching {
        cliente.newCall(pedido(url)).execute().use { r -> if (r.isSuccessful) r.body.string() else null }
    }.getOrNull()

    private fun bajarArchivo(url: String, destino: File, maximo: Long = MAXIMO_POR_CUADRO): Boolean = runCatching {
        cliente.newCall(pedido(url)).execute().use { r ->
            if (!r.isSuccessful || r.body.contentLength() > maximo) return@use false
            val temporal = File(destino.parentFile, destino.name + ".parte")
            val copiados = r.body.byteStream().use { entrada -> temporal.outputStream().use { salida -> entrada.copyTo(salida) } }
            if (copiados == 0L || copiados > maximo) {
                temporal.delete()
                return@use false
            }
            temporal.renameTo(destino)
        }
    }.getOrDefault(false)
}

/** Los cuadros ya abiertos, para no leer el archivo cada vez. Caben unos pocos: cada uno ocupa entre 3 y 12 MB. */
private class Cuadros(private val carpeta: File, private val anchoPantalla: Int, ligero: Boolean) {
    private val cache = object : LruCache<Int, ImageBitmap>(if (ligero) 24 * 1024 * 1024 else 72 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
    }

    // Para que el giro con el dedo vaya a 60 por segundo (CG, 03-12): el que se ve y los que vienen se abren a la vez,
    // en tres hilos, y ninguno se abre dos veces.
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(3))
    private val enCamino = ConcurrentHashMap<Int, Deferred<ImageBitmap?>>()

    private fun pedir(i: Int): Deferred<ImageBitmap?> {
        cache.get(i)?.let { return CompletableDeferred(it) }
        enCamino[i]?.let { return it }
        val nuevo = alcance.async(start = CoroutineStart.LAZY) {
            try {
                abrirArchivo(i)?.also { cache.put(i, it) }
            } finally {
                enCamino.remove(i)
            }
        }
        val previo = enCamino.putIfAbsent(i, nuevo)
        if (previo != null) return previo
        nuevo.start()
        return nuevo
    }

    suspend fun abrir(i: Int): ImageBitmap? = pedir(i).await()

    fun adelantar(i: Int) {
        pedir(i)
    }

    fun cerrar() = alcance.cancel()

    private fun abrirArchivo(i: Int): ImageBitmap? = runCatching {
        val archivo = Plaza.cuadro(carpeta, i)
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.path, medidas)
        var muestreo = 1
        while (medidas.outWidth / (muestreo * 2) >= anchoPantalla) muestreo *= 2
        BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
            // Se sube a la tarjeta grafica antes de mostrarlo: asi dibujarlo no frena el cuadro de la pantalla.
            ?.also { it.prepareToDraw() }
            ?.asImageBitmap()
    }.getOrNull()
}

/**
 * La vuelta de la plaza: quieta en su cuadro, y con el dedo se gira cuadro a cuadro, como empujar el arbol. Al soltar
 * sigue un poco con el impulso, frena rapido y se queda clavada en un cuadro. No gira sola ni funde cuadros: con uno
 * cada 5°, el giro lento se veia como fotos que se funden y no como un arbol que gira (CG, 03-12). Con el dedo los
 * cuadros pasan a 30 o 40 por segundo y ahi si se ve el giro de verdad. La vida en reposo la ponen las capas vivas.
 */
@Composable
private fun VueltaPlaza(lista: Plaza.Estado.Lista, vivo: Vivo, reinicio: Int, modifier: Modifier = Modifier) {
    val densidad = LocalDensity.current
    val anchoPx = with(densidad) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    val cuadros = remember(lista, anchoPx) { Cuadros(lista.carpeta, anchoPx, lista.ligero) }
    DisposableEffect(cuadros) { onDispose { cuadros.cerrar() } }
    val total = lista.cuadros
    val paso = 360f / total
    // Un ancho de pantalla y algo mas = media vuelta: se siente como empujar el arbol.
    val gradosPorPx = 180f / (anchoPx * 1.1f)

    var angulo by remember { mutableFloatStateOf(0f) }
    var velocidad by remember { mutableFloatStateOf(0f) }
    var tocando by remember { mutableStateOf(false) }
    var hacia by remember { mutableIntStateOf(1) }
    val base by remember(total) { derivedStateOf { (((angulo / paso).roundToInt() % total) + total) % total } }
    var imagen by remember(lista) { mutableStateOf<ImageBitmap?>(null) }
    var mostrado by remember(lista) { mutableIntStateOf(0) }

    LaunchedEffect(tocando) {
        if (tocando) return@LaunchedEffect
        var antes = 0L
        while (velocidad != 0f) {
            withFrameNanos { t ->
                val dt = if (antes == 0L) 0f else ((t - antes) / 1e9f).coerceAtMost(0.1f)
                antes = t
                velocidad *= exp(-dt * 4.5f)
                // Frena rapido: por debajo de unos 4 cuadros por segundo ya se veria a saltos.
                if (abs(velocidad) < 20f) velocidad = 0f else angulo += velocidad * dt
            }
        }
        angulo = (angulo / paso).roundToInt() * paso
    }

    LaunchedEffect(cuadros) {
        snapshotFlow { base }.conflate().collect { i ->
            // Los tres que vienen, hacia donde va girando, se abren mientras se abre este.
            for (k in 1..3) cuadros.adelantar(((i + hacia * k) % total + total) % total)
            imagen = cuadros.abrir(i) ?: return@collect
            mostrado = i
        }
    }

    // Al repetir la intro, la vuelta vuelve a su cuadro 000, que es donde acaba el video.
    LaunchedEffect(reinicio) {
        if (reinicio > 0) {
            velocidad = 0f
            angulo = 0f
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { dx ->
                    angulo -= dx * gradosPorPx
                    if (dx != 0f) hacia = if (dx < 0f) 1 else -1
                },
                onDragStarted = {
                    velocidad = 0f
                    tocando = true
                },
                onDragStopped = { v ->
                    velocidad = (-v * gradosPorPx).coerceIn(-300f, 300f)
                    tocando = false
                },
            ),
    ) {
        imagen?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        // La parte 2: los halos, la estrella, tus bolas, tus regalos y los letreros, sobre el cuadro que se ve.
        lista.mapa?.let { mapa -> if (imagen != null) CapaViva(mapa, mostrado, vivo, quieta = lista.ligero) }
    }
}

/** El cristal de la plaza: el de la persona, con mas tinte para que el texto se lea sobre la noche. */
@Composable
private fun Modifier.cristal(config: GlassEffectConfig, forma: CornerBasedShape, grande: Boolean = false): Modifier =
    if (isGlassSupported()) {
        liquidGlass(config, shape = forma, applyEdgeEffects = !grande, blurRadiusDp = if (grande) 24f else 16f)
    } else {
        background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f), forma)
    }

/**
 * La pantalla con la plaza: la vuelta de fondo, arriba las luces de la comunidad y abajo la hoja de cristal con todo
 * lo de siempre. [resumen] es lo que se ve con la hoja abajo; [contenido], lo que aparece al subirla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlazaAguinaldo(
    lista: Plaza.Estado.Lista,
    e: EstadoAguinaldo?,
    mio: MiAguinaldo?,
    onAtras: () -> Unit,
    saludo: () -> Saludo,
    resumen: @Composable ColumnScope.() -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val contexto = LocalContext.current
    // La intro sale sola la primera vez del dia; despues, con el boton de repetir junto a la ronda (CG, 03-12).
    val intro by Plaza.intro.collectAsState()
    var fase by remember { mutableStateOf(if (Plaza.intro.value != null && Plaza.tocaIntro(contexto)) FaseIntro.VIDEO else FaseIntro.PLAZA) }
    var repeticiones by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { if (fase == FaseIntro.VIDEO) Plaza.introVista(contexto) }
    // Al terminar la intro, la hoja sube y aparece la tarjeta de arriba (en la intro estorbarian al saludo).
    val escondida by animateFloatAsState(
        if (fase == FaseIntro.PLAZA) 0f else 1f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "hoja",
    )
    val vivo = remember(e, mio) { vivoDe(e, mio) }
    val detras = rememberLayerBackdrop()
    val oscuro = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cristalDeLaPersona = LocalGlassEffectConfig.current
    val cristal = remember(cristalDeLaPersona, oscuro) {
        cristalDeLaPersona.copy(surfaceOpacity = maxOf(cristalDeLaPersona.surfaceOpacity, if (oscuro) 0.45f else 0.72f))
    }
    val estadoHoja = rememberBottomSheetScaffoldState()
    val densidad = LocalDensity.current
    val abajo = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val altoPantalla = LocalConfiguration.current.screenHeightDp.dp
    // Abierta del todo, la hoja se queda debajo del boton de atras (emulador, 03-12: se metia bajo la barra de estado).
    val arriba = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var altoResumen by remember { mutableStateOf(220.dp) }
    val sobreNoche = lista.tema == "oscuro"

    Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalAppBackdrop provides detras) {
            BottomSheetScaffold(
                scaffoldState = estadoHoja,
                sheetPeekHeight = (altoResumen + abajo).coerceAtMost(altoPantalla * 0.6f),
                sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                sheetContainerColor = Color.Transparent,
                sheetContentColor = MaterialTheme.colorScheme.onSurface,
                sheetShadowElevation = 0.dp,
                sheetTonalElevation = 0.dp,
                sheetDragHandle = null,
                containerColor = Color.Transparent,
                sheetContent = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = altoPantalla - arriba - 64.dp)
                            .graphicsLayer { translationY = escondida * size.height }
                            .cristal(cristal, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), grande = true)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = abajo + 24.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().onSizeChanged { altoResumen = with(densidad) { it.height.toDp() } },
                        ) {
                            Box(
                                Modifier
                                    .padding(top = 10.dp, bottom = 12.dp)
                                    .size(36.dp, 4.dp)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                    .align(Alignment.CenterHorizontally),
                            )
                            resumen()
                            Spacer(Modifier.height(16.dp))
                        }
                        CompositionLocalProvider(LocalTarjetaDeCristal provides true) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { contenido() }
                        }
                    }
                },
            ) {
              // La vuelta va dentro del cuerpo (la Surface del cuerpo se traga los toques de lo que quede debajo), en su
              // propia caja: el cristal de arriba y el de la hoja la muestrean sin muestrearse a si mismos.
              Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().layerBackdrop(detras)) {
                    VueltaPlaza(lista, vivo, reinicio = repeticiones)
                }
                // Arriba: atras, el nombre y la ronda; debajo, las luces de toda la comunidad.
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = 1f - escondida }.statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onAtras, modifier = Modifier.size(42.dp).cristal(cristal, CircleShape)) {
                            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Atrás")
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "El Aguinaldo",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (sobreNoche) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (intro != null) {
                            IconButton(
                                onClick = {
                                    repeticiones++
                                    fase = FaseIntro.VIDEO
                                },
                                modifier = Modifier.size(38.dp).cristal(cristal, CircleShape),
                            ) {
                                Icon(painterResource(R.drawable.replay), contentDescription = "Ver la intro otra vez", modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        val etapa = e?.actual?.let { NOMBRE_ETAPA[it] }
                        if (etapa != null) {
                            Text(
                                etapa,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.cristal(cristal, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LucesDeLaComunidad(e, Modifier.cristal(cristal, RoundedCornerShape(22.dp)))
                }
              }
            }
    }
    intro?.let { archivo ->
        AnimatedVisibility(visible = fase != FaseIntro.PLAZA, enter = EnterTransition.None, exit = fadeOut(tween(500))) {
            // Cada repeticion arranca un reproductor nuevo desde el principio.
            key(repeticiones) { IntroAguinaldo(archivo, fase, saludo, onFase = { fase = it }) }
        }
    }
    }
}

/** La entrada: el video con su musica, despues el saludo un momento sobre la plaza quieta y por ultimo la plaza. */
private enum class FaseIntro { VIDEO, SALUDO, PLAZA }

/** El saludo de la intro: el apodo (solo si esta inscrito) y como va. */
internal data class Saludo(val nombre: String?, val estado: String)

/**
 * «Vas de 6.º · dentro de la rueda», «Te faltan 40 luces para entrar a la rueda» o, si no esta en carrera, «La
 * comunidad va en 8.114 de 10.000» (INTRO.md). La rueda es la zona de pase: en la ronda 1, la mitad de arriba con tope
 * de 8 (la misma cuenta que el servidor, cuantosPasan en comunidad/src/concurso.js); despues, el numero fijo.
 */
internal fun saludoDe(e: EstadoAguinaldo?, mio: MiAguinaldo?): Saludo {
    val nombre = mio?.apodo?.takeIf { it.isNotBlank() }
    val comunidad = e?.let { "La comunidad va en ${miles(it.luces)} de ${miles(it.metaLuces)}" } ?: "La plaza de las luces"
    val puesto = mio?.puesto
    if (e == null || mio == null || mio.descalificado || !mio.sigue || puesto == null) return Saludo(nombre, comunidad)
    val corte = corteDe(e)
    if (corte <= 0) return Saludo(nombre, comunidad)
    if (puesto <= corte) return Saludo(nombre, "Vas de $puesto.º · dentro de la rueda")
    // Con el mismo puntaje pasa quien llego primero: hay que pasar al ultimo de la rueda por una.
    val ultimo = e.tabla.firstOrNull { it.puesto == corte }?.luces ?: return Saludo(nombre, comunidad)
    val faltan = (ultimo - mio.luces + 1).coerceAtLeast(1)
    return Saludo(nombre, "Te " + (if (faltan == 1) "falta 1 luz" else "faltan $faltan luces") + " para entrar a la rueda")
}

/** Cuando entra cada linea del saludo: los cuadros 172, 180 y 190 del video, a 30 por segundo (Diseño, 03-12). */
private const val MS_HOLA = 172 * 1000L / 30
private const val MS_BIENVENIDO = 180 * 1000L / 30
private const val MS_ESTADO = 190 * 1000L / 30
private const val MS_FIN_VIDEO = 6_950L
private const val MS_SALUDO_SOLO = 2_200L

@Composable
private fun IntroAguinaldo(archivo: File, fase: FaseIntro, saludo: () -> Saludo, onFase: (FaseIntro) -> Unit) {
    val contexto = LocalContext.current
    val faseActual by rememberUpdatedState(fase)
    val cambiar by rememberUpdatedState(onFase)
    val jugador = remember {
        ExoPlayer.Builder(contexto).build().apply {
            // Sin pedir el foco del audio: la intro no pausa la musica de nadie. Con el telefono en silencio o con una
            // cancion sonando, sale callada (INTRO.md).
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), false)
            val audio = contexto.getSystemService(AudioManager::class.java)
            volume = if (audio != null && audio.ringerMode == AudioManager.RINGER_MODE_NORMAL && !audio.isMusicActive) 0.9f else 0f
            setMediaItem(MediaItem.fromUri(Uri.fromFile(archivo)))
            prepare()
            playWhenReady = true
        }
    }
    var tiempo by remember { mutableLongStateOf(0L) }
    DisposableEffect(jugador) {
        val oyente = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = cambiar(FaseIntro.PLAZA)
        }
        jugador.addListener(oyente)
        onDispose {
            jugador.removeListener(oyente)
            jugador.release()
        }
    }
    LaunchedEffect(jugador) {
        var antes = 0L
        while (true) {
            withFrameNanos { t ->
                val dt = if (antes == 0L) 0L else (t - antes) / 1_000_000L
                antes = t
                // El reloj del saludo es el del video; cuando el video acaba, sigue solo.
                tiempo = if (jugador.isPlaying) maxOf(tiempo, jugador.currentPosition) else if (tiempo > 0L) tiempo + dt else 0L
            }
            if (faseActual == FaseIntro.VIDEO && tiempo >= MS_FIN_VIDEO) cambiar(FaseIntro.SALUDO)
        }
    }
    LaunchedEffect(fase) {
        if (fase == FaseIntro.SALUDO) {
            delay(MS_SALUDO_SOLO)
            cambiar(FaseIntro.PLAZA)
        }
    }
    // Por si el video no arranca nunca: la plaza no se queda tapada.
    LaunchedEffect(Unit) {
        delay(12_000)
        if (faseActual != FaseIntro.PLAZA) cambiar(FaseIntro.PLAZA)
    }

    // Tocar en cualquier parte la salta. Esta capa va encima de todo y no deja pasar los toques a la plaza.
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { cambiar(FaseIntro.PLAZA) } }) {
        AnimatedVisibility(visible = fase == FaseIntro.VIDEO, enter = EnterTransition.None, exit = fadeOut(tween(450))) {
            BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(Color.Black)) {
                // Llena la pantalla sin estirarse (720 × 1558); lo que sobra se recorta por los lados o por arriba.
                val escala = maxOf(maxWidth / 720.dp, maxHeight / 1558.dp)
                AndroidView(
                    factory = { TextureView(it).also { v -> jugador.setVideoTextureView(v) } },
                    modifier = Modifier.requiredSize(720.dp * escala, 1558.dp * escala).align(Alignment.Center),
                )
            }
        }
        val s = saludo()
        val alto = LocalConfiguration.current.screenHeightDp.dp
        Column(
            Modifier.fillMaxWidth().padding(top = alto * 0.15f).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Aparece(
                if (s.nombre != null) "¡Hola, ${s.nombre}!" else "¡Hola!",
                MS_HOLA,
                tiempo,
                TextStyle(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
                Color.White,
            )
            Aparece("Bienvenido al Aguinaldo", MS_BIENVENIDO, tiempo, TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold), Color(0xFFFFB547))
            Spacer(Modifier.height(6.dp))
            Aparece(s.estado, MS_ESTADO, tiempo, TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium), Color.White.copy(alpha = 0.82f))
        }
    }
}

/** Un texto que entra letra por letra (cada una se enciende en 140 ms, 28 ms despues de la anterior). */
@Composable
private fun Aparece(texto: String, desde: Long, tiempo: Long, estilo: TextStyle, color: Color) {
    val pasado = (tiempo - desde).toFloat()
    val conLetras = buildAnnotatedString {
        texto.forEachIndexed { i, letra ->
            val a = ((pasado - i * 28f) / 140f).coerceIn(0f, 1f)
            withStyle(
                SpanStyle(
                    color = color.copy(alpha = color.alpha * a),
                    shadow = Shadow(Color.Black.copy(alpha = 0.5f * a), Offset(0f, 2f), 10f),
                ),
            ) { append(letra) }
        }
    }
    Text(conLetras, style = estilo, textAlign = TextAlign.Center)
}

@Composable
private fun LucesDeLaComunidad(e: EstadoAguinaldo?, modifier: Modifier) {
    val meta = e?.metaLuces ?: 10_000
    val luces = e?.luces ?: 0
    val ambar = coloresDeLuces()[0]
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    "LUCES DE LA COMUNIDAD",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(miles(luces), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp))
                    Text(" / " + miles(meta), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
                }
            }
            val actual = e?.etapas?.firstOrNull { it.id == e.actual }
            val (rotulo, cuanto) = when {
                e == null -> null to null
                e.actual == "antes" -> "Abre en" to e.etapas.firstOrNull()?.let { cuentaRegresiva(it.desde) }
                e.actual == "terminado" -> "Terminó" to null
                actual != null -> "Cierra en" to cuentaRegresiva(actual.hasta)
                else -> null to null
            }
            if (rotulo != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(rotulo, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ambar)
                    if (cuanto != null) Text(cuanto, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f), RoundedCornerShape(2.dp))) {
            Box(
                Modifier
                    .fillMaxWidth((luces.toFloat() / meta).coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(ambar, RoundedCornerShape(2.dp)),
            )
        }
    }
}

/** Una cifra de «Mi aguinaldo» en la hoja: luces, puesto o saldo. */
@Composable
internal fun Dato(valor: String, rotulo: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
