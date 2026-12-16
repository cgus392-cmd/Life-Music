/*
 * Life Music — el reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.cglabs.lifemusic.constants.NoVaConmigoArtistasKey
import com.cglabs.lifemusic.constants.NoVaConmigoCancionesKey
import com.cglabs.lifemusic.contenido.NoVaConmigo
import com.cglabs.lifemusic.utils.rememberPreference
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.canvas.CanvasArtwork
import com.cglabs.lifemusic.models.MediaMetadata
import com.cglabs.lifemusic.playback.MusicService
import com.cglabs.lifemusic.ui.component.LocalAppBackdrop
import com.cglabs.lifemusic.ui.component.LocalGlassEffectConfig
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.emptyBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.layerBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.cglabs.lifemusic.ui.player.CanvasArtworkPlayer
import com.cglabs.lifemusic.ui.guia.Guia
import com.cglabs.lifemusic.ui.guia.objetivoDeGuia
import com.cglabs.lifemusic.ui.player.PlaybackError
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Lo que suena, para pintar. */
class DatosGota(
    val gusta: Boolean,
    val sonando: Boolean,
    val cargando: Boolean,
    val puedeAnterior: Boolean,
    val puedeSiguiente: Boolean,
    /** Invitado de «Escuchar juntos»: sigue al anfitrion y solo puede silenciar. */
    val invitado: Boolean,
    val silenciado: Boolean,
    val duracion: Long,
    /** El televisor o parlante donde suena, si se esta transmitiendo. */
    val salida: String?,
    val etiqueta: String?,
    val error: PlaybackException?,
    val transmitiendo: Boolean,
)

class AccionesGota(
    val play: () -> Unit,
    val anterior: () -> Unit,
    val siguiente: () -> Unit,
    /** Al pasar con el dedo: siempre la cancion anterior, sin volver al comienzo de esta. */
    val anteriorSinVolver: () -> Unit,
    val meGusta: () -> Unit,
    val meGustaLargo: () -> Unit,
    val dondeEstaElCorazon: (Offset) -> Unit,
    val menu: () -> Unit,
    val artista: (String) -> Unit,
    val buscar: (Long) -> Unit,
    val reintentar: () -> Unit,
    val abrirLetra: () -> Unit,
)

/** El estado del agua. Vive con el reproductor, tambien recogido; la caratula se prepara apenas cambia la cancion. */
@Composable
fun rememberEstadoGota(activo: Boolean, id: String?, url: String?): EstadoGota {
    val contexto = LocalContext.current
    val estado = remember {
        EstadoGota(
            nivelInicial = NivelGota.de(contexto),
            quieto = runCatching {
                Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            }.getOrDefault(false),
        )
    }
    // 2.3.0 · El nivel en vivo: lo que aguanta el telefono, lo medido con Gota abierta, y el calor o el ahorro de bateria.
    val deLaApp by com.cglabs.lifemusic.ui.component.MedidaTelefono.nivel.collectAsState()
    var deGota by remember { mutableStateOf(estado.nivel) }
    LaunchedEffect(deLaApp, deGota) {
        if (NivelGota.forzado() == null) estado.nivel = deGota.oMasLiviano(NivelGota.deLaApp(deLaApp))
    }
    DisposableEffect(estado) {
        estado.alAtrasarse = {
            if (NivelGota.forzado() == null) {
                deGota = estado.nivel.bajar()
                NivelGota.recordar(contexto, deGota)
            }
        }
        onDispose { estado.alAtrasarse = null }
    }
    // Al pasar a sin shader la caratula se vuelve a preparar: su fondo trae la sombra ya puesta.
    LaunchedEffect(activo, id, url, estado.sencillo) {
        if (activo && id != null) {
            estado.anunciar(id)
            estado.poner(PortadaGota.cargar(contexto, id, url, estado.sencillo))
        }
    }
    return estado
}

@Composable
fun ReproductorGota(
    estado: EstadoGota,
    meta: MediaMetadata,
    datos: DatosGota,
    acciones: AccionesGota,
    servicio: MusicService,
    expandido: Boolean,
    posicion: () -> Long,
    verLetra: Boolean,
    letra: @Composable () -> Unit,
    canvas: CanvasArtwork?,
    mezcla: MezclaGota,
    abajo: Dp,
    modifier: Modifier = Modifier,
) {
    val densidad = LocalDensity.current
    val alcance = rememberCoroutineScope()
    val accion by rememberUpdatedState(acciones)
    val dato by rememberUpdatedState(datos)

    // 14-12 · «Esto no va conmigo» desde la carátula (idea 5 aprobada el 13-12: un gesto que la apaga con el vidrio).
    val haptica = LocalHapticFeedback.current
    val metaAhora by rememberUpdatedState(meta)
    val textoNoVaConmigo = stringResource(R.string.no_va_conmigo)
    val (apartadasCanciones, setApartadasCanciones) = rememberPreference(NoVaConmigoCancionesKey, emptySet())
    val (apartadosArtistas, setApartadosArtistas) = rememberPreference(NoVaConmigoArtistasKey, emptySet())
    var apartandoId by remember { mutableStateOf<String?>(null) }
    val verApartar by animateFloatAsState(
        targetValue = if (apartandoId != null && apartandoId == meta.id) 1f else 0f,
        animationSpec = tween(if (apartandoId != null) 260 else 180),
        label = "apartarGota",
    )
    // Si la canción cambia sola mientras el velo está abierto, el velo se va.
    LaunchedEffect(meta.id) { if (apartandoId != meta.id) apartandoId = null }

    // El reloj: corre solo mientras algo se mueve.
    LaunchedEffect(estado) {
        while (true) {
            var sigue = true
            while (sigue) withFrameNanos { sigue = estado.paso(it) }
            estado.esperar()
        }
    }
    LaunchedEffect(expandido) {
        estado.aLaVista = expandido
        if (expandido) estado.emerger()
    }
    DisposableEffect(estado) { onDispose { estado.aLaVista = false; estado.tapada = false } }
    // Mientras el tocadiscos tapa la caratula, el agua y el canvas descansan; al acabar, la cancion nueva ya esta puesta.
    val conTocadiscos = mezcla.tocadiscos?.tapaLaCaratula == true && !verLetra && datos.error == null
    LaunchedEffect(conTocadiscos) { estado.tapada = conTocadiscos; estado.despertar() }
    LaunchedEffect(datos.sonando) { estado.calmar(!datos.sonando) }
    LaunchedEffect(verLetra) { estado.hundir(verLetra) }
    // Con Gota abierto, los botones de volumen mueven su barra; en el TV, el volumen sigue siendo del sistema.
    val volumen = rememberVolumenGota(teclas = expandido && !datos.transmitiendo)

    // El canvas, como en los demas reproductores. Encima de la caratula ya asentada; con el a la vista el agua descansa.
    val conCanvas = canvas != null && expandido && estado.asentada && !verLetra && !conTocadiscos && datos.error == null
    val verCanvas by animateFloatAsState(if (conCanvas) 1f else 0f, tween(if (conCanvas) 620 else 110), label = "canvasGota")
    var canvasALaVista by remember(canvas) { mutableStateOf(false) }
    val aguaQuieta = canvasALaVista && conCanvas
    LaunchedEffect(aguaQuieta) { estado.hayCanvas = aguaQuieta; estado.despertar() }

    // El compas de lo que suena, solo con el reproductor abierto, sonando aqui y sin canvas.
    val oir = expandido && datos.sonando && !estado.sencillo && !datos.transmitiendo && !verLetra && !aguaQuieta
    LaunchedEffect(meta.id, oir) { if (oir) servicio.sugerirTempoDe(meta.id) }
    DisposableEffect(oir) {
        if (oir) servicio.oirGolpes(true)
        onDispose { if (oir) servicio.oirGolpes(false) }
    }
    LaunchedEffect(oir) {
        // Al pausar o salir, los golpes que faltaban por oirse ya no caen.
        if (oir) servicio.golpes.collect { estado.golpe(it.cuandoNs, it.fuerza) } else estado.golpe(0L, -1f)
    }

    // Lo que el cristal liquido muestrea: el fondo y el agua, grabados en una capa (como la app graba su contenido para
    // el mini reproductor). Va en una caja hermana de los controles: el cristal no puede muestrearse a si mismo.
    // Con el agua adentro, las cinco piezas de cristal se vuelven a calcular en cada cuadro de la caida (A04s, 24-11: 25
    // cuadros por segundo). Por eso solo el nivel completo la graba; el medio graba solo el fondo. En el ligero no se
    // graba nada: sin desenfoque ni lente, la copia seria identica al fondo que ya se ve debajo, que pone la hoja.
    val detras = rememberLayerBackdrop()
    val cristalDeLaPersona = LocalGlassEffectConfig.current
    val cristalDeAqui = remember(cristalDeLaPersona, estado.sencillo) {
        // Un fondo ya borroso no gana nada con mas desenfoque ni con lente: quedan el tinte, el filo y la sombra.
        if (estado.sencillo) cristalDeLaPersona.copy(vibrancy = 0f, blurRadius = 0f, lensHeight = 0f, lensAmount = 0f) else cristalDeLaPersona
    }
    // 14-12 · Opción A de CG, «la gota que cuelga». El canvas es vertical y la carátula cuadrada: dentro de ella el
    // video se salía del cuadro. Ahora cuelga de arriba, de borde a borde, y solo se redondea abajo, un poco más abajo
    // de la cápsula del título. Lo de debajo toma el color del pie del video (oscurecido), no el de la carátula; va
    // dentro de lo que muestrea el cristal, para que los botones de cristal tomen ese mismo color.
    var fondoDelVideo by remember(canvas) { mutableStateOf<Color?>(null) }
    val colorDeAbajo by androidx.compose.animation.animateColorAsState(
        androidx.compose.ui.graphics.lerp(fondoDelVideo ?: Color.Black, Color.Black, 0.45f),
        tween(500),
        label = "pieDelCanvas",
    )
    var bajoDeLaCapsula by remember { mutableStateOf(0f) }
    val hayGotaQueCuelga = canvas != null && verCanvas > 0.01f
    val veloDelCanvas: @Composable () -> Unit = {
        if (hayGotaQueCuelga) Box(Modifier.fillMaxSize().graphicsLayer { alpha = verCanvas }.background(colorDeAbajo))
    }
    Box(modifier.fillMaxSize()) {
        if (estado.sencillo) {
            Box(Modifier.fillMaxSize().graphicsLayer {}.agua(estado))
            veloDelCanvas()
        } else if (estado.nivel == NivelGota.MEDIO) {
            Box(Modifier.fillMaxSize().layerBackdrop(detras)) { FondoGota(estado); veloDelCanvas() }
            Box(Modifier.fillMaxSize().graphicsLayer {}.agua(estado))
        } else {
            Box(Modifier.fillMaxSize().layerBackdrop(detras)) {
                FondoGota(estado)
                Box(Modifier.fillMaxSize().agua(estado))
                veloDelCanvas()
            }
        }
        if (hayGotaQueCuelga && canvas != null) {
            val radio = with(densidad) { (estado.lado * RADIO_GOTA).toDp() }.coerceAtLeast(24.dp)
            val alto = if (bajoDeLaCapsula > 0f) with(densidad) { bajoDeLaCapsula.toDp() } + 18.dp else 520.dp
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(alto)
                    .graphicsLayer { alpha = verCanvas; translationX = estado.arrastre }
                    .clip(RoundedCornerShape(bottomStart = radio, bottomEnd = radio)),
            ) {
                CanvasArtworkPlayer(
                    primaryUrl = canvas.animated,
                    fallbackUrl = canvas.videoUrl,
                    isPlaying = datos.sonando && expandido,
                    alVerse = { canvasALaVista = it },
                    alColorDeAbajo = { fondoDelVideo = Color(it) },
                    modifier = Modifier.fillMaxSize(),
                )
                // Un velo suave arriba (la hora y la batería) y abajo (la letra y el título), para que se lean; el de
                // abajo deja el pie del video del mismo tono que el color de debajo, y así no se nota la unión.
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.30f),
                            0.12f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.45f),
                        ),
                    ),
                )
            }
        }
        CompositionLocalProvider(
            LocalAppBackdrop provides if (estado.sencillo) emptyBackdrop() else detras,
            LocalGlassEffectConfig provides cristalDeAqui,
        ) {
        var raizY by remember { mutableStateOf(0f) }
        var manijaY by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { raizY = it.positionInRoot().y }
                .statusBarsPadding()
                .padding(bottom = abajo)
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // La manija: de aqui cae la gota.
            Box(
                Modifier
                    .padding(top = 8.dp, bottom = 4.dp)
                    .onGloballyPositioned { manijaY = it.positionInRoot().y - raizY + it.size.height / 2f }
                    .size(38.dp, 4.6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.34f)),
            )

            // La zona de la caratula y la letra. Lo que sobra de alto va arriba y entre los controles, no alrededor de la letra.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                val reserva = 78.dp
                val ladoDp = minOf(maxWidth, (maxHeight - reserva).coerceAtLeast(120.dp))
                val lado = with(densidad) { ladoDp.toPx() }
                androidx.compose.runtime.SideEffect { if (estado.lado != lado) { estado.lado = lado; estado.despertar() } }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(ladoDp)
                            .onGloballyPositioned {
                                val c = it.positionInRoot()
                                estado.centro = Offset(c.x + it.size.width / 2f, c.y - raizY + it.size.height / 2f)
                                estado.alturaDeCaida = (estado.centro.y - manijaY).coerceAtLeast(1f)
                                estado.despertar()
                            }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = { estado.tocar(it.x - size.width / 2f, it.y - size.height / 2f) },
                                onDoubleTap = {
                                    val salto = if (it.x < size.width / 2f) -10_000L else 10_000L
                                    if (!dato.invitado) accion.buscar((posicion() + salto).coerceIn(0L, dato.duracion.coerceAtLeast(0L)))
                                },
                                // 14-12 · «Esto no va conmigo»: mantener presionada la carátula la apaga con el vidrio.
                                onLongPress = {
                                    if (!dato.invitado) {
                                        haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                                        apartandoId = metaAhora.id
                                    }
                                },
                            )
                        }
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction(textoNoVaConmigo) {
                                    apartandoId = metaAhora.id
                                    true
                                },
                            )
                        }
                        .pointerInput(Unit) {
                            fun soltar(conVelocidad: Float) {
                                alcance.launch {
                                    Animatable(estado.arrastre).animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 260f), conVelocidad) {
                                        estado.arrastre = value
                                        estado.despertar()
                                    }
                                }
                            }
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { cambio, dx ->
                                    cambio.consume()
                                    val puede = if (estado.arrastre + dx < 0f) dato.puedeSiguiente else dato.puedeAnterior
                                    estado.arrastre += dx * (if (puede && !dato.invitado) 0.86f else 0.22f)
                                    estado.despertar()
                                },
                                onDragCancel = { soltar(0f) },
                                onDragEnd = {
                                    val umbral = estado.lado * 0.20f
                                    when {
                                        dato.invitado -> soltar(0f)
                                        estado.arrastre < -umbral && dato.puedeSiguiente -> {
                                            estado.proximaEntrada = Entrada.DERECHA
                                            accion.siguiente()
                                            alcance.launch { delay(450); soltar(0f) }
                                        }
                                        estado.arrastre > umbral && dato.puedeAnterior -> {
                                            estado.proximaEntrada = Entrada.IZQUIERDA
                                            accion.anteriorSinVolver()
                                            alcance.launch { delay(450); soltar(0f) }
                                        }
                                        else -> soltar(0f)
                                    }
                                },
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        // 14-12 · El canvas ya no va aquí: cuelga detrás, de borde a borde (ver «la gota que cuelga»).
                        if (conTocadiscos && mezcla.tocadiscos != null) {
                            com.cglabs.lifemusic.ui.player.tocadiscos.TocadiscosEnTarjeta(
                                estado = mezcla.tocadiscos,
                                lado = ladoDp,
                                esquina = ladoDp * RADIO_GOTA,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        if (verApartar > 0.01f) {
                            val artista = meta.artists.firstOrNull { !it.id.isNullOrBlank() }
                            VeloDeApartar(
                                avance = verApartar,
                                radio = with(densidad) { (estado.lado * RADIO_GOTA).toDp() }.coerceAtLeast(24.dp),
                                artista = artista?.name,
                                alApartarCancion = {
                                    setApartadasCanciones(NoVaConmigo.agregar(apartadasCanciones, meta.id, meta.title))
                                    apartandoId = null
                                    if (dato.puedeSiguiente) {
                                        estado.proximaEntrada = Entrada.DERECHA
                                        accion.siguiente()
                                    }
                                },
                                alApartarArtista = {
                                    val id = artista?.id
                                    if (id != null) setApartadosArtistas(NoVaConmigo.agregar(apartadosArtistas, id, artista.name))
                                    apartandoId = null
                                    if (dato.puedeSiguiente) {
                                        estado.proximaEntrada = Entrada.DERECHA
                                        accion.siguiente()
                                    }
                                },
                                alCancelar = { apartandoId = null },
                            )
                        }
                    }
                    LetraGota(
                        estado = estado,
                        cancion = meta.id,
                        posicion = posicion,
                        visible = !verLetra && datos.error == null,
                        alAbrir = acciones.abrirLetra,
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = verLetra && datos.error == null,
                    enter = fadeIn(tween(360, delayMillis = 170)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.fillMaxSize(),
                ) { letra() }
                datos.error?.let { PlaybackError(error = it, retry = acciones.reintentar) }
            }

            // Dónde acaba la cápsula: hasta un poco más abajo de ella cuelga el canvas.
            Box(Modifier.fillMaxWidth().onGloballyPositioned { bajoDeLaCapsula = it.positionInRoot().y - raizY + it.size.height }) {
                CapsulaDelTitulo(meta, datos, acciones)
            }
            Spacer(Modifier.height(12.dp))
            BarraGota(
                estado = estado,
                cancion = meta.id,
                posicion = posicion,
                duracion = datos.duracion,
                etiqueta = datos.etiqueta,
                habilitada = !datos.invitado,
                volumen = volumen,
                alBuscar = acciones.buscar,
            )
            ControlesOMezcla(mezcla) { Controles(estado, datos, acciones) }
        }
        }
    }
}

// ─── Esto no va conmigo ────────────────────────────────────────────────────

/**
 * 14-12 · La carátula se apaga (un velo oscuro con su misma forma) y encima quedan dos botones de cristal: apartar la
 * canción o al artista. Las dos pasan a la siguiente. Se deshace en Ajustes → Contenido. Tocar fuera cancela.
 */
@Composable
private fun VeloDeApartar(
    avance: Float,
    radio: Dp,
    artista: String?,
    alApartarCancion: () -> Unit,
    alApartarArtista: () -> Unit,
    alCancelar: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = avance }
            .clip(RoundedCornerShape(radio))
            .background(Color.Black.copy(alpha = 0.60f))
            .pointerInput(Unit) { detectTapGestures { alCancelar() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .graphicsLayer {
                    val s = 0.94f + 0.06f * avance
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.no_va_conmigo),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Text(
                stringResource(R.string.no_va_conmigo_gesto_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
            )
            BotonDeVidrio(stringResource(R.string.no_va_conmigo_cancion), alApartarCancion)
            if (artista != null) {
                Spacer(Modifier.height(10.dp))
                BotonDeVidrio(stringResource(R.string.no_va_conmigo_artista, artista), alApartarArtista)
            }
            Spacer(Modifier.height(6.dp))
            androidx.compose.material3.TextButton(onClick = alCancelar) {
                Text(stringResource(android.R.string.cancel), color = Color.White.copy(alpha = 0.86f))
            }
        }
    }
}

@Composable
private fun BotonDeVidrio(texto: String, alTocar: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .cristal()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ─── El titulo ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CapsulaDelTitulo(meta: MediaMetadata, datos: DatosGota, acciones: AccionesGota) {
    val corazon by animateFloatAsState(
        targetValue = if (datos.gusta) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f),
        label = "corazonGota",
    )
    Row(
        Modifier.fillMaxWidth().height(66.dp).cristal().padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val describe = stringResource(if (datos.gusta) R.string.action_remove_like else R.string.action_like)
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .onGloballyPositioned { acciones.dondeEstaElCorazon(it.boundsInRoot().center) }
                .combinedClickable(onClick = acciones.meGusta, onLongClick = acciones.meGustaLargo, role = Role.Button)
                .semantics { contentDescription = describe },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (datos.gusta) R.drawable.favorite else R.drawable.favorite_border),
                contentDescription = null,
                tint = if (datos.gusta) Color(0xFFFF5A6E) else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(23.dp).graphicsLayer {
                    val s = 1f + 0.14f * corazon
                    scaleX = s
                    scaleY = s
                },
            )
        }
        // El titulo nuevo llega cuando la gota toca el agua.
        AnimatedContent(
            targetState = meta,
            contentKey = { it.id },
            transitionSpec = {
                (fadeIn(tween(320, delayMillis = 470)) + slideInVertically(tween(420, delayMillis = 470)) { it / 3 }) togetherWith fadeOut(tween(160))
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f),
            label = "tituloGota",
        ) { m ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    m.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.bordesSuaves().basicMarquee(iterations = 1, initialDelayMillis = 3_000, velocity = 30.dp),
                )
                val quien = datos.salida?.let { stringResource(R.string.cast_sonando_en, it) } ?: m.artists.joinToString(", ") { it.name }
                val idArtista = m.artists.firstOrNull { !it.id.isNullOrBlank() }?.id
                Text(
                    (if (m.explicit) "E  " else "") + quien,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = idArtista != null) { idArtista?.let(acciones.artista) }
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                )
            }
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).clickable(role = Role.Button, onClick = acciones.menu),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.more_vert),
                contentDescription = stringResource(R.string.more_options),
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

/** El titulo largo entra y sale desvanecido, no cortado a tijera. */
private fun Modifier.bordesSuaves(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = (14.dp.toPx() / size.width).coerceAtMost(0.5f)
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, f to Color.Black, 1f - f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }
    .padding(horizontal = 4.dp)

// ─── Los controles ─────────────────────────────────────────────────────────

@Composable
private fun Controles(estado: EstadoGota, datos: DatosGota, acciones: AccionesGota) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        BotonDeVidrio(
            62.dp, habilitado = datos.puedeAnterior && !datos.invitado, describe = stringResource(R.string.previous),
            onClick = { estado.proximaEntrada = Entrada.IZQUIERDA; acciones.anterior() },
        ) { alfa -> Saltar(haciaAtras = true, alfa = alfa, modifier = Modifier.size(25.dp)) }
        Spacer(Modifier.width(26.dp))
        Box(contentAlignment = Alignment.Center) {
            BotonDeVidrio(
                88.dp, habilitado = true,
                describe = stringResource(
                    when {
                        datos.invitado -> if (datos.silenciado) R.string.unmute else R.string.mute
                        datos.sonando -> R.string.pause
                        else -> R.string.play
                    },
                ),
                onClick = acciones.play,
            ) { alfa ->
                if (datos.invitado) {
                    Icon(
                        painterResource(if (datos.silenciado) R.drawable.volume_off else R.drawable.volume_up),
                        contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp),
                    )
                } else {
                    PlayPausa(datos.sonando, alfa, Modifier.size(37.dp))
                }
            }
            androidx.compose.animation.AnimatedVisibility(datos.cargando, enter = fadeIn(tween(250, delayMillis = 350)), exit = fadeOut(tween(200))) {
                CircularProgressIndicator(color = Color.White.copy(alpha = 0.75f), strokeWidth = 1.6.dp, modifier = Modifier.size(88.dp))
            }
        }
        Spacer(Modifier.width(26.dp))
        BotonDeVidrio(
            62.dp, habilitado = datos.puedeSiguiente && !datos.invitado, describe = stringResource(R.string.next),
            onClick = { estado.proximaEntrada = Entrada.DERECHA; acciones.siguiente() },
        ) { alfa -> Saltar(haciaAtras = false, alfa = alfa, modifier = Modifier.size(25.dp)) }
    }
}

@Composable
private fun BotonDeVidrio(
    lado: Dp,
    habilitado: Boolean,
    describe: String,
    onClick: () -> Unit,
    dentro: @Composable (Float) -> Unit,
) {
    val toque = remember { MutableInteractionSource() }
    val presionado by toque.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.90f else 1f, spring(dampingRatio = 0.46f, stiffness = 520f), label = "botonGota")
    val alfa by animateFloatAsState(if (habilitado) 1f else 0.34f, tween(220), label = "alfaGota")
    Box(
        Modifier
            .size(lado)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .cristal(CircleShape)
            .clip(CircleShape)
            .clickable(interactionSource = toque, indication = null, enabled = habilitado, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = describe },
        contentAlignment = Alignment.Center,
    ) { dentro(alfa) }
}

/** El triangulo se parte en las dos barras, y al reves: una sola pieza que cambia de forma. */
@Composable
private fun PlayPausa(sonando: Boolean, alfa: Float, modifier: Modifier) {
    val m by animateFloatAsState(if (sonando) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 330f), label = "playPausa")
    val camino = remember { Path() }
    Canvas(modifier) {
        val s = size.minDimension
        fun punto(a: Float, b: Float) = CaidaGota.mezcla(a, b, m) * s
        fun pieza(play: FloatArray, pausa: FloatArray) {
            camino.rewind()
            for (i in 0 until 4) {
                val x = punto(play[i * 2], pausa[i * 2])
                val y = punto(play[i * 2 + 1], pausa[i * 2 + 1])
                if (i == 0) camino.moveTo(x, y) else camino.lineTo(x, y)
            }
            camino.close()
            drawPath(camino, Color.White.copy(alpha = alfa))
            drawPath(camino, Color.White.copy(alpha = alfa), style = Stroke(s * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        pieza(PLAY_IZQ, PAUSA_IZQ)
        pieza(PLAY_DER, PAUSA_DER)
    }
}

@Composable
private fun Saltar(haciaAtras: Boolean, alfa: Float, modifier: Modifier) {
    val camino = remember { Path() }
    Canvas(modifier.graphicsLayer { scaleX = if (haciaAtras) -1f else 1f; this.alpha = alfa }) {
        val s = size.minDimension
        camino.rewind()
        camino.moveTo(s * 0.14f, s * 0.20f)
        camino.lineTo(s * 0.62f, s * 0.50f)
        camino.lineTo(s * 0.14f, s * 0.80f)
        camino.close()
        drawPath(camino, Color.White)
        drawPath(camino, Color.White, style = Stroke(s * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(Color.White, Offset(s * 0.87f, s * 0.19f), Offset(s * 0.87f, s * 0.81f), strokeWidth = s * 0.15f, cap = StrokeCap.Round)
    }
}

private val PLAY_IZQ = floatArrayOf(0.26f, 0.17f, 0.54f, 0.335f, 0.54f, 0.665f, 0.26f, 0.83f)
private val PLAY_DER = floatArrayOf(0.54f, 0.335f, 0.82f, 0.50f, 0.82f, 0.50f, 0.54f, 0.665f)
private val PAUSA_IZQ = floatArrayOf(0.25f, 0.18f, 0.37f, 0.18f, 0.37f, 0.82f, 0.25f, 0.82f)
private val PAUSA_DER = floatArrayOf(0.63f, 0.18f, 0.75f, 0.18f, 0.75f, 0.82f, 0.63f, 0.82f)

// ─── La fila de abajo ──────────────────────────────────────────────────────

/**
 * Cinco iconos sueltos sobre el agua, sin pastillas. Va en la barra de la cola: arrastrarla hacia arriba la abre.
 * Con la mezcla prendida entra uno mas, en verde: abre el estilo y el largo de la transicion, y con un toque largo hace
 * una pasada del tocadiscos (lo mismo que la etiqueta verde de los demas reproductores).
 */
@Composable
fun FilaGota(
    letraAbierta: Boolean,
    audifonos: Boolean,
    temporizador: String?,
    alLetra: () -> Unit,
    alSalida: () -> Unit,
    alTemporizador: () -> Unit,
    alKaraoke: () -> Unit,
    alCola: () -> Unit,
    mezclando: Boolean = false,
    alMezcla: () -> Unit = {},
    alEnsayarMezcla: () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoDeFila(R.drawable.apple_music_me, stringResource(R.string.lyrics), letraAbierta, alLetra, lado = 32.dp)
        IconoDeFila(if (audifonos) R.drawable.headset_applemusic else R.drawable.speaker_apple, null, false, alSalida)
        IconoDeFila(R.drawable.sleep_timer, stringResource(R.string.sleep_timer), temporizador != null, alTemporizador, temporizador)
        if (mezclando) {
            IconoDeFila(
                R.drawable.mezclar, stringResource(R.string.mixed_titulo), true, alMezcla,
                texto = stringResource(R.string.mixed_etiqueta), color = VERDE_MIX, alMantener = alEnsayarMezcla,
                modifier = Modifier.objetivoDeGuia(Guia.ETIQUETA_MIX),
            )
        }
        IconoDeFila(R.drawable.mic, stringResource(R.string.karaoke_mode), false, alKaraoke)
        IconoDeFila(R.drawable.queue_music, stringResource(R.string.queue), false, alCola)
    }
}

@Composable
private fun RowScope.IconoDeFila(
    icono: Int,
    describe: String?,
    encendido: Boolean,
    onClick: () -> Unit,
    texto: String? = null,
    lado: Dp = 25.dp,
    color: Color = Color.White,
    alMantener: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val alfa by animateFloatAsState(if (encendido) 1f else 0.66f, tween(220), label = "filaGota")
    Column(
        // Hasta 54 de ancho; con seis iconos en una pantalla angosta ceden un poco entre todos.
        modifier
            .weight(1f, fill = false)
            .widthIn(max = 54.dp)
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = alMantener),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icono), contentDescription = describe, tint = color.copy(alpha = alfa), modifier = Modifier.size(lado))
        if (texto != null) {
            Text(texto, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = color.copy(alpha = 0.86f), maxLines = 1)
        }
    }
}
