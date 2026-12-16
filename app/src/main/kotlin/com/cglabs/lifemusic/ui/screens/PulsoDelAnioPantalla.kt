package com.cglabs.lifemusic.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.contenido.PulsoDelAnio
import com.cglabs.lifemusic.db.entities.Artist
import com.cglabs.lifemusic.db.entities.SongWithStats
import com.cglabs.lifemusic.extensions.toMediaItem
import com.cglabs.lifemusic.models.toMediaMetadata
import com.cglabs.lifemusic.playback.queues.ListQueue
import com.cglabs.lifemusic.playback.queues.YouTubeQueue
import com.cglabs.lifemusic.ui.utils.resize
import com.cglabs.lifemusic.utils.isLocalMediaId
import com.music.innertube.models.WatchEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * 14-12 · Bloque 2c-1: la pantalla del pulso del año, la que abre «Ver mi pulso».
 *
 * Estructura aprobada por CG el 14-12 (ficha técnica 2.3.0, §5b): una sola pantalla que se baja con el dedo, en
 * Material You, y no las 18 diapositivas del Wrapped de Echo. Todo sale del historial del teléfono.
 *  1. Las horas del año.  2. La línea del pulso, mes a mes.  3. La canción del año.
 *  4. Los 5 artistas y las 5 canciones.  5. Un dato tuyo («Eres de noche»).
 * La imagen para compartir es el bloque 2c-2.
 */
@Composable
fun PulsoDelAnioPantalla(navController: NavController, anio: Int = LocalDate.now().year) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val contexto = LocalContext.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val reducir = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val hoy = remember { LocalDate.now() }
    val (desde, hasta) = remember(anio) { PulsoDelAnio.rango(anio) }

    val escuchas by remember(desde, hasta) { database.escuchasEntre(desde, hasta) }.collectAsState(initial = null)
    val resumen by produceState<PulsoDelAnio.Resumen?>(initialValue = null, escuchas) {
        val lista = escuchas ?: return@produceState
        value = withContext(Dispatchers.Default) {
            PulsoDelAnio.resumir(
                lista.map { PulsoDelAnio.Escucha(it.instante, it.milis, it.cancionId, it.titulo) },
                anio,
                hoy,
            )
        }
    }
    val canciones by remember(desde, hasta) {
        database.mostPlayedSongsStats(fromTimeStamp = desde, limit = 5, toTimeStamp = hasta)
    }.collectAsState(initial = emptyList())
    val artistas by remember(desde, hasta) {
        database.mostPlayedArtists(fromTimeStamp = desde, limit = 5, toTimeStamp = hasta)
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var compartir by remember { mutableStateOf(false) }
    val poner: (String) -> Unit = { id ->
        scope.launch {
            val cancion = database.song(id).first()
            val metadata = cancion?.toMediaMetadata()
            val conexion = playerConnection ?: return@launch
            if ((cancion?.song?.isLocal == true || id.isLocalMediaId()) && metadata != null) {
                conexion.playQueue(ListQueue(items = listOf(metadata.toMediaItem())))
            } else {
                conexion.playQueue(YouTubeQueue(WatchEndpoint(id), preloadItem = metadata))
            }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val datos = resumen
        if (datos == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            LazyColumn(
                contentPadding = LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    .asPaddingValues(),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "horas") { Encabezado(anio, datos, locale, reducir) }
                if (datos.totalMs < 60_000L) {
                    item(key = "vacio") { Vacio(Modifier.aparecer(reducir, 200)) }
                } else {
                    item(key = "linea") { MesAMes(datos, locale, reducir, poner, Modifier.aparecer(reducir, 250)) }
                    canciones.firstOrNull()?.let { top ->
                        item(key = "cancion") { CancionDelAnio(top, locale, poner, Modifier.aparecer(reducir, 120)) }
                    }
                    if (artistas.isNotEmpty()) {
                        item(key = "artistas") {
                            TusArtistas(
                                artistas,
                                locale,
                                alAbrir = { id -> navController.navigate("artist/$id") },
                                modifier = Modifier.aparecer(reducir, 120),
                            )
                        }
                    }
                    if (canciones.isNotEmpty()) {
                        item(key = "canciones") { TusCanciones(canciones, poner, Modifier.aparecer(reducir, 120)) }
                    }
                    if (datos.franjaFuerte != null) {
                        item(key = "dato") { UnDatoTuyo(datos, reducir, Modifier.aparecer(reducir, 120)) }
                    }
                    item(key = "compartir") {
                        Button(
                            onClick = { compartir = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 32.dp)
                                .height(56.dp),
                        ) {
                            Icon(painterResource(R.drawable.share), contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.pulso_compartir_mi_pulso), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                item(key = "pie") {
                    Text(
                        stringResource(R.string.pulso_solo_en_tu_telefono),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp),
                    )
                }
            }
        }

        FilledTonalIconButton(
            onClick = { navController.navigateUp() },
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 12.dp, top = 8.dp),
        ) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.back_button_desc))
        }

        val listos = resumen
        if (listos != null && listos.totalMs >= 60_000L) {
            FilledTonalIconButton(
                onClick = { compartir = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(end = 12.dp, top = 8.dp),
            ) {
                Icon(painterResource(R.drawable.share), contentDescription = stringResource(R.string.pulso_compartir_mi_pulso))
            }
            if (compartir) {
                HojaParaCompartirElPulso(
                    anio = anio,
                    datos = listos,
                    canciones = canciones,
                    artistas = artistas,
                    locale = locale,
                    alCerrar = { compartir = false },
                )
            }
        }
    }
}

/** Entra suave al aparecer: sube un poco y se aclara. Con «reducir movimiento», ya está ahí. */
@Composable
private fun Modifier.aparecer(reducir: Boolean, retrasoMs: Int): Modifier {
    val avance = remember { Animatable(if (reducir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducir) {
            delay(retrasoMs.toLong())
            avance.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = avance.value
        translationY = (1f - avance.value) * 28.dp.toPx()
    }
}

@Composable
private fun duracion(ms: Long): String {
    val minutos = (ms / 60_000L).toInt()
    val horas = minutos / 60
    return when {
        horas == 0 -> stringResource(R.string.pulso_duracion_min, minutos)
        else -> stringResource(R.string.pulso_duracion_h_min, horas, minutos % 60)
    }
}

@Composable
private fun Seccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto.uppercase(LocalConfiguration.current.locales[0] ?: Locale.getDefault()),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        letterSpacing = 1.2.sp,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 36.dp, bottom = 14.dp),
    )
}

// ── 1 · Las horas del año ────────────────────────────────────────────────────────────────────────────────

@Composable
private fun Encabezado(anio: Int, datos: PulsoDelAnio.Resumen, locale: Locale, reducir: Boolean) {
    val horas = datos.totalMs / 3_600_000L
    val enHoras = horas >= 1
    val objetivo = (if (enHoras) horas else datos.totalMs / 60_000L).toInt()
    val contado = remember { Animatable(if (reducir) objetivo.toFloat() else 0f) }
    LaunchedEffect(objetivo) {
        if (reducir) contado.snapTo(objetivo.toFloat())
        else contado.animateTo(objetivo.toFloat(), tween(durationMillis = 1400, easing = FastOutSlowInEasing))
    }
    val numeros = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val colores = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(colores.primaryContainer, colores.surface)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 24.dp, end = 24.dp, top = 76.dp, bottom = 8.dp),
    ) {
        Text(
            stringResource(R.string.pulso_pantalla_titulo, anio).uppercase(locale),
            style = MaterialTheme.typography.labelLarge,
            color = colores.primary,
            letterSpacing = 1.2.sp,
        )
        Text(
            numeros.format(contado.value.toInt()),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 104.sp,
                lineHeight = 108.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-3).sp,
            ),
            color = colores.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            if (enHoras) pluralStringResource(R.plurals.pulso_horas_de_musica, objetivo, objetivo)
            else stringResource(R.string.pulso_minutos_de_musica),
            style = MaterialTheme.typography.headlineSmall,
            color = colores.onSurface,
        )
        if (datos.totalMs >= 60_000L) {
            Text(
                stringResource(
                    R.string.pulso_al_dia,
                    duracion(datos.promedioDiarioMs),
                    numeros.format(datos.cancionesDistintas),
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = colores.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun Vacio(modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(stringResource(R.string.pulso_vacio_t), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.pulso_vacio_d),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

// ── 2 · La línea del pulso ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun MesAMes(
    datos: PulsoDelAnio.Resumen,
    locale: Locale,
    reducir: Boolean,
    poner: (String) -> Unit,
    modifier: Modifier,
) {
    val ultimo = (datos.mesesVividos - 1).coerceAtLeast(0)
    var elegido by remember(datos) { mutableIntStateOf(((datos.mesMasFuerte ?: 1) - 1).coerceIn(0, ultimo)) }
    Column(modifier.fillMaxWidth()) {
        Seccion(stringResource(R.string.pulso_mes_a_mes))
        datos.mesMasFuerte?.let { mes ->
            Text(
                stringResource(R.string.pulso_mes_fuerte, Month.of(mes).getDisplayName(TextStyle.FULL, locale)),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        Text(
            stringResource(R.string.pulso_toca_un_mes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
        )
        LineaDelPulso(
            latidos = datos.latidos,
            mesesVividos = datos.mesesVividos,
            elegido = elegido,
            alElegir = { elegido = it },
            reducir = reducir,
            locale = locale,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        AnimatedContent(
            targetState = elegido,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "mes elegido",
        ) { indice ->
            MesElegido(datos.latidos[indice], locale, poner)
        }
    }
}

@Composable
private fun LineaDelPulso(
    latidos: List<PulsoDelAnio.Latido>,
    mesesVividos: Int,
    elegido: Int,
    alElegir: (Int) -> Unit,
    reducir: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val colorLinea = MaterialTheme.colorScheme.primary
    val colorApagado = MaterialTheme.colorScheme.outlineVariant
    val colorFondo = MaterialTheme.colorScheme.surface
    val haptica = LocalHapticFeedback.current
    val elegidoAhora by rememberUpdatedState(elegido)
    val alElegirAhora by rememberUpdatedState(alElegir)
    // Se dibuja una vez, de enero a hoy, y se queda quieta.
    val avance = remember { Animatable(if (reducir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducir) {
            delay(380)
            avance.animateTo(1f, tween(durationMillis = 1500, easing = FastOutSlowInEasing))
        }
    }
    val tope = latidos.maxOf { it.milis }.coerceAtLeast(1L)
    val ultimo = (mesesVividos - 1).coerceAtLeast(0)
    val conTiempo = latidos.map { duracion(it.milis) }

    Column(modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(mesesVividos) {
                    fun indice(x: Float) = (x / (size.width / 12f)).toInt().coerceIn(0, ultimo)
                    detectTapGestures { alElegirAhora(indice(it.x)) }
                }
                .pointerInput(mesesVividos) {
                    fun indice(x: Float) = (x / (size.width / 12f)).toInt().coerceIn(0, ultimo)
                    detectHorizontalDragGestures { cambio, _ ->
                        val nuevo = indice(cambio.position.x)
                        if (nuevo != elegidoAhora) {
                            haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            alElegirAhora(nuevo)
                        }
                    }
                },
        ) {
            val ancho = size.width / 12f
            val base = size.height * 0.80f
            val altoUtil = size.height * 0.70f
            fun alto(i: Int): Float =
                if (latidos[i].milis <= 0) 0f else max(altoUtil * latidos[i].milis / tope, 6.dp.toPx())

            // El mes elegido, como una franja suave detrás de la línea.
            drawRoundRect(
                color = colorLinea.copy(alpha = 0.10f),
                topLeft = Offset(elegido * ancho + 2.dp.toPx(), 0f),
                size = Size(ancho - 4.dp.toPx(), size.height),
                cornerRadius = CornerRadius(14.dp.toPx()),
            )
            // Lo que falta del año, punteado.
            if (mesesVividos < 12) {
                drawLine(
                    color = colorApagado,
                    start = Offset(mesesVividos * ancho, base),
                    end = Offset(size.width, base),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())),
                )
            }
            val camino = caminoDelLatido(mesesVividos, ancho, base, caidaMaxima = 9.dp.toPx(), alto = ::alto)
            val medida = PathMeasure().apply { setPath(camino, false) }
            val trazo = Path()
            medida.getSegment(0f, medida.length * avance.value, trazo, true)
            drawPath(
                trazo,
                color = colorLinea,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.cornerPathEffect(3.dp.toPx()),
                ),
            )
            if (avance.value >= 0.999f && elegido < mesesVividos) {
                val punta = Offset(elegido * ancho + ancho / 2f, base - alto(elegido))
                drawCircle(colorFondo, radius = 7.dp.toPx(), center = punta)
                drawCircle(colorLinea, radius = 5.dp.toPx(), center = punta)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            latidos.forEachIndexed { i, latido ->
                val vivido = i < mesesVividos
                val nombre = Month.of(latido.mes).getDisplayName(TextStyle.FULL, locale)
                val descripcion = stringResource(R.string.pulso_mes_cd, nombre, conTiempo[i])
                Text(
                    Month.of(latido.mes).getDisplayName(TextStyle.NARROW, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (i == elegido) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        i == elegido -> MaterialTheme.colorScheme.primary
                        vivido -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = vivido) { alElegir(i) }
                        .semantics { contentDescription = descripcion }
                        .padding(vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * El latido: plano entre meses y un pico por mes, tan alto como lo que se escuchó.
 * Lo usan la pantalla y la imagen para compartir, para que las dos dibujen el mismo pulso.
 */
internal fun caminoDelLatido(
    mesesVividos: Int,
    ancho: Float,
    base: Float,
    caidaMaxima: Float,
    alto: (Int) -> Float,
): Path = Path().apply {
    moveTo(0f, base)
    for (i in 0 until mesesVividos) {
        val h = alto(i)
        val centro = i * ancho + ancho / 2f
        val caida = min(h * 0.14f, caidaMaxima)
        lineTo(centro - ancho * 0.30f, base)
        lineTo(centro - ancho * 0.15f, base + caida)
        lineTo(centro, base - h)
        lineTo(centro + ancho * 0.15f, base + caida * 1.6f)
        lineTo(centro + ancho * 0.30f, base)
        lineTo((i + 1) * ancho, base)
    }
}

@Composable
private fun MesElegido(latido: PulsoDelAnio.Latido, locale: Locale, poner: (String) -> Unit) {
    val database = LocalDatabase.current
    val nombreMes = Month.of(latido.mes).getDisplayName(TextStyle.FULL, locale)
    val cancion by remember(latido.cancionId) { database.song(latido.cancionId) }.collectAsState(initial = null)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
    ) {
        if (latido.cancionId == null || latido.titulo.isNullOrBlank()) {
            Text(
                stringResource(R.string.pulso_mes_vacio, nombreMes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
        } else {
            Row(
                Modifier
                    .clickable { poner(latido.cancionId) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Portada(cancion?.song?.thumbnailUrl, 64, RoundedCornerShape(14.dp))
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(
                        stringResource(R.string.pulso_lo_que_mas_sono, nombreMes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        latido.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.pulso_mes_de_musica, duracion(latido.milis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(onClick = { poner(latido.cancionId) }) {
                    Icon(painterResource(R.drawable.play), contentDescription = stringResource(R.string.pulso_ponerla))
                }
            }
        }
    }
}

// ── 3 · La canción del año ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun CancionDelAnio(top: SongWithStats, locale: Locale, poner: (String) -> Unit, modifier: Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Seccion(stringResource(R.string.pulso_cancion_del_anio))
        Surface(
            color = colores.primaryContainer,
            contentColor = colores.onPrimaryContainer,
            shape = RoundedCornerShape(32.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                AsyncImage(
                    model = top.thumbnailUrl.resize(1200, 1200),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colores.surfaceVariant),
                )
                Text(
                    top.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 18.dp),
                )
                top.artistName?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        pluralStringResource(R.plurals.pulso_sono_veces, top.songCountListened, top.songCountListened) +
                            (top.timeListened?.let { " · " + duracion(it) } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = { poner(top.id) }) {
                        Icon(painterResource(R.drawable.play), contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pulso_ponerla))
                    }
                }
            }
        }
    }
}

// ── 4 · Tus artistas y tus canciones ────────────────────────────────────────────────────────────────────

@Composable
private fun TusArtistas(artistas: List<Artist>, locale: Locale, alAbrir: (String) -> Unit, modifier: Modifier) {
    val primero = artistas.first()
    Column(modifier.fillMaxWidth()) {
        Seccion(stringResource(R.string.pulso_tus_artistas))
        // El primero, grande y con la forma de galleta de Material Expressive.
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { alAbrir(primero.id) }
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Portada(primero.artist.thumbnailUrl, 112, MaterialShapes.Cookie9Sided.toShape(), redonda = true)
            Column(Modifier.weight(1f).padding(start = 20.dp)) {
                Text(
                    "1",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    primero.artist.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                tiempoDelArtista(primero)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        artistas.drop(1).forEachIndexed { i, artista ->
            FilaDelPodio(
                puesto = i + 2,
                portada = artista.artist.thumbnailUrl,
                forma = CircleShape,
                titulo = artista.artist.name,
                detalle = tiempoDelArtista(artista),
                alTocar = { alAbrir(artista.id) },
            )
        }
    }
}

/** El tiempo del artista viene como Int desde Room: si se desborda (más de ~596 horas), no se muestra. */
@Composable
private fun tiempoDelArtista(artista: Artist): String? =
    artista.timeListened?.takeIf { it > 0 }?.let { duracion(it.toLong()) }

@Composable
private fun TusCanciones(canciones: List<SongWithStats>, poner: (String) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth()) {
        Seccion(stringResource(R.string.pulso_tus_canciones))
        canciones.forEachIndexed { i, cancion ->
            FilaDelPodio(
                puesto = i + 1,
                portada = cancion.thumbnailUrl,
                forma = RoundedCornerShape(12.dp),
                titulo = cancion.title,
                detalle = listOfNotNull(
                    cancion.artistName,
                    pluralStringResource(R.plurals.pulso_sono_veces, cancion.songCountListened, cancion.songCountListened),
                ).joinToString(" · "),
                alTocar = { poner(cancion.id) },
            )
        }
    }
}

@Composable
private fun FilaDelPodio(
    puesto: Int,
    portada: String?,
    forma: androidx.compose.ui.graphics.Shape,
    titulo: String,
    detalle: String?,
    alTocar: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alTocar)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            puesto.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(28.dp),
        )
        Portada(portada, 52, forma, redonda = forma == CircleShape)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                titulo,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            detalle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Portada(url: String?, lado: Int, forma: androidx.compose.ui.graphics.Shape, redonda: Boolean = false) {
    val colores = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(lado.dp)
            .clip(forma)
            .background(if (redonda) colores.secondaryContainer else colores.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (redonda) R.drawable.person else R.drawable.music_note),
            contentDescription = null,
            tint = colores.onSecondaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size((lado / 2.6f).dp),
        )
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url.resize(lado * 4, lado * 4),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ── 5 · Un dato tuyo ────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun UnDatoTuyo(datos: PulsoDelAnio.Resumen, reducir: Boolean, modifier: Modifier) {
    val fuerte = datos.franjaFuerte ?: return
    val colores = MaterialTheme.colorScheme
    val titulo = when (fuerte) {
        PulsoDelAnio.Franja.MADRUGADA -> R.string.pulso_eres_madrugada
        PulsoDelAnio.Franja.MANANA -> R.string.pulso_eres_manana
        PulsoDelAnio.Franja.TARDE -> R.string.pulso_eres_tarde
        PulsoDelAnio.Franja.NOCHE -> R.string.pulso_eres_noche
    }
    val rango = when (fuerte) {
        PulsoDelAnio.Franja.MADRUGADA -> R.string.pulso_rango_madrugada
        PulsoDelAnio.Franja.MANANA -> R.string.pulso_rango_manana
        PulsoDelAnio.Franja.TARDE -> R.string.pulso_rango_tarde
        PulsoDelAnio.Franja.NOCHE -> R.string.pulso_rango_noche
    }
    val llenado = remember { Animatable(if (reducir) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducir) {
            delay(420)
            llenado.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }
    val tope = datos.franjas.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column(modifier.fillMaxWidth()) {
        Seccion(stringResource(R.string.pulso_un_dato))
        Surface(
            color = colores.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(titulo), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.pulso_franja_desc, datos.porcentajeFranja, stringResource(rango)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colores.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
                )
                datos.franjas.forEach { (franja, milis) ->
                    val nombre = when (franja) {
                        PulsoDelAnio.Franja.MADRUGADA -> R.string.pulso_madrugada
                        PulsoDelAnio.Franja.MANANA -> R.string.pulso_manana
                        PulsoDelAnio.Franja.TARDE -> R.string.pulso_tarde
                        PulsoDelAnio.Franja.NOCHE -> R.string.pulso_noche
                    }
                    val porcentaje = if (datos.totalMs > 0) Math.round(milis * 100.0 / datos.totalMs).toInt() else 0
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            stringResource(nombre),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (franja == fuerte) colores.onSurface else colores.onSurfaceVariant,
                            fontWeight = if (franja == fuerte) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.width(92.dp),
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colores.surfaceVariant),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth((milis.toFloat() / tope) * llenado.value)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (franja == fuerte) colores.primary else colores.primary.copy(alpha = 0.40f)),
                            )
                        }
                        Text(
                            "$porcentaje %",
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp),
                        )
                    }
                }
            }
        }
    }
}
