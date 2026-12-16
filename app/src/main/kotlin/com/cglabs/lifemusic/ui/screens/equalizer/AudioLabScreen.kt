package com.cglabs.lifemusic.ui.screens.equalizer

import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.EnvolventeAmplitudKey
import com.cglabs.lifemusic.constants.EnvolventeCrossfeedKey
import com.cglabs.lifemusic.constants.EnvolventeEnabledKey
import com.cglabs.lifemusic.constants.EnvolventePreset
import com.cglabs.lifemusic.constants.EnvolventePresetKey
import com.cglabs.lifemusic.constants.EnvolventeSalaKey
import com.cglabs.lifemusic.constants.EnvolventeTamano
import com.cglabs.lifemusic.constants.EnvolventeTamanoKey
import com.cglabs.lifemusic.constants.KaraokeVocalReductionKey
import com.cglabs.lifemusic.constants.Orbita8dEnabledKey
import com.cglabs.lifemusic.constants.Orbita8dProfundidadKey
import com.cglabs.lifemusic.constants.Orbita8dSegundosKey
import com.cglabs.lifemusic.eq.audio.Biquad
import com.cglabs.lifemusic.eq.data.ParametricEQ
import com.cglabs.lifemusic.ui.component.IconButton
import com.cglabs.lifemusic.ui.component.Material3SettingsGroup
import com.cglabs.lifemusic.ui.component.Material3SettingsItem
import com.cglabs.lifemusic.ui.screens.equalizer.axion.AxionEqViewModel
import com.cglabs.lifemusic.ui.utils.backToMain
import com.cglabs.lifemusic.utils.rememberEnumPreference
import com.cglabs.lifemusic.utils.rememberPreference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Audio Lab (2.3.0): todo lo que le pasa al sonido, en un solo lugar. La idea es la de Echo; lo nuestro es que el
 * camino se dibuja con la musica de verdad, que se puede oir el original mientras se mantiene presionado, y que el
 * envolvente que ya teniamos vive aqui con sus cinco espacios.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioLabScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
    ecualizador: AxionEqViewModel = hiltViewModel(),
) {
    val ecualizacion by ecualizador.ecualizacion.collectAsState()
    val eqPrendido = ecualizacion != null
    val curva = remember(ecualizacion) { curvaDe(ecualizacion) }
    val comparando by ecualizador.comparando.collectAsState()

    val (envolvente, ponerEnvolvente) = rememberPreference(EnvolventeEnabledKey, defaultValue = false)
    val (preset, ponerPreset) = rememberEnumPreference(EnvolventePresetKey, defaultValue = EnvolventePreset.SALA)
    val (amplitud, ponerAmplitud) = rememberPreference(EnvolventeAmplitudKey, defaultValue = EnvolventePreset.SALA.amplitud)
    val (crossfeed, ponerCrossfeed) = rememberPreference(EnvolventeCrossfeedKey, defaultValue = EnvolventePreset.SALA.crossfeed)
    val (sala, ponerSala) = rememberPreference(EnvolventeSalaKey, defaultValue = EnvolventePreset.SALA.sala)
    val (espacio, ponerEspacio) = rememberEnumPreference(EnvolventeTamanoKey, defaultValue = EnvolventePreset.SALA.tamano)
    val (orbita, ponerOrbita) = rememberPreference(Orbita8dEnabledKey, defaultValue = false)
    val (vuelta, ponerVuelta) = rememberPreference(Orbita8dSegundosKey, defaultValue = 7)
    val (profundidad, ponerProfundidad) = rememberPreference(Orbita8dProfundidadKey, defaultValue = 75)
    val (karaoke, _) = rememberPreference(KaraokeVocalReductionKey, defaultValue = false)

    val algoPrendido = eqPrendido || envolvente || orbita
    val scrollState = rememberScrollState()

    DisposableEffect(Unit) { onDispose { ecualizador.comparar(false) } }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))

        CaminoDelSonido(
            etapas = buildList {
                if (karaoke) add(Etapa(stringResource(R.string.lab_etapa_voz), stringResource(R.string.lab_etapa_voz_on), true))
                add(Etapa(stringResource(R.string.life_equalizer), if (eqPrendido) resumenDe(curva) else null, eqPrendido))
                add(
                    Etapa(
                        stringResource(R.string.lab_orbita),
                        if (orbita) stringResource(R.string.lab_orbita_vuelta, vuelta) else null,
                        orbita,
                    )
                )
                add(Etapa(stringResource(R.string.envolvente), if (envolvente) nombreDelEspacio(espacio) else null, envolvente))
            },
            enOriginal = comparando,
        )

        OirElOriginal(
            activo = algoPrendido || karaoke,
            comparando = comparando,
            alComparar = ecualizador::comparar,
        )

        // Ecualizador: la curva que de verdad suena. Tocarla abre las bandas.
        Surface(
            onClick = { navController.navigate("settings/equalizer") },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.life_equalizer), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.lab_eq_abrir),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Interruptor(eqPrendido, ecualizador::setEnabled)
                }
                Spacer(Modifier.height(16.dp))
                CurvaDelEcualizador(curva, eqPrendido, Modifier.fillMaxWidth().height(96.dp))
                TextButton(
                    onClick = { navController.navigate("equalizer") },
                    modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                ) { Text(stringResource(R.string.lab_eq_importar)) }
            }
        }

        // 8D.
        Material3SettingsGroup(
            scrollState = scrollState,
            title = stringResource(R.string.lab_orbita),
            items = listOfNotNull(
                Material3SettingsItem(
                    isHighlighted = highlightKey == stringResource(R.string.lab_orbita),
                    icon = painterResource(R.drawable.sync),
                    title = { Text(stringResource(R.string.lab_orbita_titulo)) },
                    description = { Text(stringResource(R.string.lab_orbita_desc)) },
                    trailingContent = { Interruptor(orbita, ponerOrbita) },
                    onClick = { ponerOrbita(!orbita) },
                ),
                if (orbita) deslizador(
                    titulo = stringResource(R.string.lab_orbita_velocidad),
                    detalle = stringResource(R.string.lab_orbita_vuelta, vuelta),
                    valor = vuelta,
                    rango = 3..20,
                    alCambiar = ponerVuelta,
                ) else null,
                if (orbita) deslizador(
                    titulo = stringResource(R.string.lab_orbita_profundidad),
                    detalle = stringResource(R.string.lab_orbita_profundidad_desc),
                    valor = profundidad,
                    rango = 20..100,
                    alCambiar = ponerProfundidad,
                ) else null,
            ),
        )

        // Envolvente: los ajustes listos escriben las cuatro cifras; mover algo lo pasa a Personalizado.
        val amano: (() -> Unit) -> Unit = { it(); ponerPreset(EnvolventePreset.PERSONALIZADO) }
        Material3SettingsGroup(
            scrollState = scrollState,
            title = stringResource(R.string.envolvente),
            items = listOfNotNull(
                Material3SettingsItem(
                    isHighlighted = highlightKey == stringResource(R.string.envolvente),
                    icon = painterResource(R.drawable.envolvente),
                    title = { Text(stringResource(R.string.envolvente)) },
                    description = { Text(stringResource(R.string.envolvente_desc)) },
                    trailingContent = { Interruptor(envolvente, ponerEnvolvente) },
                    onClick = { ponerEnvolvente(!envolvente) },
                ),
                if (envolvente) Material3SettingsItem(
                    title = { Text(stringResource(R.string.envolvente_preset)) },
                    description = {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            EnvolventePreset.entries.filter { it != EnvolventePreset.PERSONALIZADO }.forEach { p ->
                                FilterChip(
                                    selected = preset == p,
                                    onClick = {
                                        ponerAmplitud(p.amplitud)
                                        ponerCrossfeed(p.crossfeed)
                                        ponerSala(p.sala)
                                        ponerEspacio(p.tamano)
                                        ponerPreset(p)
                                    },
                                    label = { Text(nombreDelPreset(p)) },
                                )
                            }
                        }
                    },
                ) else null,
                if (envolvente) Material3SettingsItem(
                    title = { Text(stringResource(R.string.lab_espacio)) },
                    description = {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            EnvolventeTamano.entries.forEach { e ->
                                FilterChip(
                                    selected = espacio == e,
                                    onClick = { amano { ponerEspacio(e) } },
                                    label = { Text(nombreDelEspacio(e)) },
                                )
                            }
                        }
                    },
                ) else null,
                if (envolvente) deslizador(
                    stringResource(R.string.envolvente_sala), stringResource(R.string.envolvente_sala_desc), sala, 0..100,
                ) { amano { ponerSala(it) } } else null,
                if (envolvente) deslizador(
                    stringResource(R.string.envolvente_amplitud), stringResource(R.string.envolvente_amplitud_desc), amplitud, 0..100,
                ) { amano { ponerAmplitud(it) } } else null,
                if (envolvente) deslizador(
                    stringResource(R.string.envolvente_crossfeed), stringResource(R.string.envolvente_crossfeed_desc), crossfeed, 0..100,
                ) { amano { ponerCrossfeed(it) } } else null,
            ),
        )

        EfectosDelTelefono(highlightKey)

        Spacer(Modifier.height(16.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.audio_lab)) },
        navigationIcon = {
            IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.dismiss))
            }
        },
        actions = {
            if (algoPrendido) {
                TextButton(
                    onClick = {
                        if (eqPrendido) ecualizador.setEnabled(false)
                        ponerEnvolvente(false)
                        ponerOrbita(false)
                    },
                ) { Text(stringResource(R.string.lab_apagar_todo)) }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

private const val FUERZA_EN_PAUSA = 0.35f

private data class Etapa(val nombre: String, val detalle: String?, val prendida: Boolean)

/**
 * El camino: una sola linea que baja por las etapas. Donde no pasa nada va recta; en lo que esta prendido se vuelve
 * onda y crece con la musica. Asi se ve de un vistazo que esta tocando el sonido y que no.
 */
@Composable
private fun CaminoDelSonido(etapas: List<Etapa>, enOriginal: Boolean) {
    val conexion = LocalPlayerConnection.current
    val sonando by conexion?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val nivel = conexion?.nivelAudio?.collectAsState()
    DisposableEffect(conexion) {
        conexion?.service?.medirNivel(true)
        onDispose { conexion?.service?.medirNivel(false) }
    }
    // La onda solo corre con musica: en pausa no gasta bateria. Las dos cifras se leen al dibujar, asi que
    // moverse no vuelve a componer la pantalla.
    val fase = remember { mutableFloatStateOf(0f) }
    val fuerza = remember { mutableFloatStateOf(FUERZA_EN_PAUSA) }
    LaunchedEffect(sonando) {
        if (!sonando) return@LaunchedEffect
        var antes = 0L
        while (true) {
            withFrameNanos { ahora ->
                val dt = if (antes == 0L) 0f else (ahora - antes) / 1e9f
                antes = ahora
                fase.floatValue = (fase.floatValue + dt / 1.6f) % 1f
                val meta = FUERZA_EN_PAUSA + (1f - FUERZA_EN_PAUSA) * (nivel?.value?.nivel ?: 0f).coerceIn(0f, 1f)
                fuerza.floatValue += (meta - fuerza.floatValue) * (dt * 10f).coerceAtMost(1f)
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Tramo(stringResource(R.string.lab_tu_cancion), null, prendida = false, extremo = true, fase, fuerza)
            etapas.forEach { e ->
                val viva = e.prendida && !enOriginal
                Tramo(
                    nombre = e.nombre,
                    detalle = when {
                        viva -> e.detalle
                        e.prendida -> stringResource(R.string.lab_en_pausa)
                        else -> stringResource(R.string.lab_sin_cambios)
                    },
                    prendida = viva,
                    extremo = false,
                    fase = fase,
                    fuerza = fuerza,
                )
            }
            Tramo(stringResource(R.string.lab_tus_oidos), null, prendida = false, extremo = true, fase, fuerza)
        }
    }
}

@Composable
private fun Tramo(
    nombre: String,
    detalle: String?,
    prendida: Boolean,
    extremo: Boolean,
    fase: State<Float>,
    fuerza: State<Float>,
) {
    val vivo = MaterialTheme.colorScheme.primary
    val quieto = MaterialTheme.colorScheme.outlineVariant
    val onda by animateFloatAsState(if (prendida) 1f else 0f, tween(350), label = "onda")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (extremo) 40.dp else 56.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.width(40.dp).fillMaxHeight()) {
            val centro = size.width / 2
            val ancho = size.width * 0.36f * onda * fuerza.value
            val camino = Path()
            val pasos = 28
            for (i in 0..pasos) {
                val t = i / pasos.toFloat()
                // La onda nace y muere en cero en los bordes: los tramos se empalman sin escalon.
                val x = centro + sin((t * 2f - fase.value) * 2f * PI.toFloat()) * sin(t * PI.toFloat()) * ancho
                if (i == 0) camino.moveTo(x, 0f) else camino.lineTo(x, t * size.height)
            }
            drawPath(
                camino,
                color = androidx.compose.ui.graphics.lerp(quieto, vivo, onda),
                style = Stroke((2.dp + 1.5.dp * onda).toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Round),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            nombre,
            style = if (extremo) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
            fontWeight = if (prendida) FontWeight.SemiBold else null,
            color = if (extremo) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (detalle != null) {
            Text(
                detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (prendida) vivo else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Mientras el dedo esta puesto suena el original; al soltar vuelve lo tuyo. Con TalkBack es un interruptor. */
@Composable
private fun OirElOriginal(activo: Boolean, comparando: Boolean, alComparar: (Boolean) -> Unit) {
    val texto = stringResource(if (comparando) R.string.lab_oyendo_original else R.string.lab_oir_original)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = when {
            !activo -> MaterialTheme.colorScheme.surfaceContainerLow
            comparando -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = when {
            !activo -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            comparando -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (activo) onClick { alComparar(!comparando); true }
            }
            .then(
                if (!activo) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        alComparar(true)
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            alComparar(false)
                        }
                    }
                }
            ),
    ) {
        Box(Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            Text(texto, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Puntos de la curva, de 20 Hz a 20 kHz en escala de octavas. */
private const val PUNTOS = 97
private fun hzDelPunto(p: Int) = 20.0 * 1000.0.pow(p / (PUNTOS - 1.0))

/** Cuanto sube o baja cada frecuencia, en dB, con los mismos filtros que suenan. */
private fun curvaDe(eq: ParametricEQ?): FloatArray {
    val filtros = eq?.bands.orEmpty().filter { Biquad.isAudible(it) }
    val c = DoubleArray(Biquad.Stride * filtros.size)
    filtros.forEachIndexed { i, b -> Biquad.coefficients(b, 48_000, c, i * Biquad.Stride) }
    return FloatArray(PUNTOS) { p ->
        filtros.indices.sumOf { Biquad.magnitudeDb(c, it * Biquad.Stride, hzDelPunto(p), 48_000) }.toFloat()
    }
}

@Composable
private fun CurvaDelEcualizador(curva: FloatArray, prendido: Boolean, modifier: Modifier) {
    val linea = if (prendido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val eje = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val medio = size.height / 2
        drawLine(eje, Offset(0f, medio), Offset(size.width, medio), 1.dp.toPx())
        val camino = Path()
        curva.forEachIndexed { i, db ->
            val x = size.width * i / (curva.size - 1)
            val y = medio - (db / 15f).coerceIn(-1f, 1f) * (medio - 3.dp.toPx())
            if (i == 0) camino.moveTo(x, y) else camino.lineTo(x, y)
        }
        drawPath(camino, linea, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** «Graves +6 dB»: lo que mas se nota de la curva, en palabras. */
@Composable
private fun resumenDe(curva: FloatArray): String {
    fun zona(desde: Double, hasta: Double) =
        curva.filterIndexed { p, _ -> hzDelPunto(p) in desde..hasta }.maxByOrNull { abs(it) } ?: 0f
    val (nombre, db) = listOf(
        R.string.eq_label_bass to zona(20.0, 250.0),
        R.string.eq_label_mid to zona(250.0, 4_000.0),
        R.string.eq_label_treble to zona(4_000.0, 20_000.0),
    ).maxBy { abs(it.second) }
    val entero = db.roundToInt()
    return if (entero == 0) stringResource(R.string.eq_preset_flat)
    else stringResource(R.string.lab_eq_resumen, stringResource(nombre), "%+d".format(entero))
}

@Composable
private fun Interruptor(prendido: Boolean, alCambiar: (Boolean) -> Unit) {
    Switch(
        checked = prendido,
        onCheckedChange = alCambiar,
        thumbContent = {
            Icon(
                painterResource(if (prendido) R.drawable.check else R.drawable.close),
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        },
    )
}

private fun deslizador(
    titulo: String,
    detalle: String,
    valor: Int,
    rango: IntRange,
    alCambiar: (Int) -> Unit,
) = Material3SettingsItem(
    title = { Text(titulo) },
    description = {
        Column {
            Text(detalle)
            Slider(
                value = valor.toFloat(),
                onValueChange = { alCambiar(it.roundToInt()) },
                valueRange = rango.first.toFloat()..rango.last.toFloat(),
            )
        }
    },
)

/** El panel del fabricante (en Samsung, su Dolby Atmos). Si el telefono no lo tiene, la fila no existe. */
@Composable
private fun EfectosDelTelefono(highlightKey: String?) {
    val context = LocalContext.current
    val panel = remember(context) {
        Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
            .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            .takeIf { it.resolveActivity(context.packageManager) != null }
    } ?: return
    Material3SettingsGroup(
        items = listOf(
            Material3SettingsItem(
                isHighlighted = highlightKey == stringResource(R.string.envolvente_telefono),
                icon = painterResource(R.drawable.settings),
                title = { Text(stringResource(R.string.envolvente_telefono)) },
                description = { Text(stringResource(R.string.envolvente_telefono_desc)) },
                onClick = { runCatching { context.startActivity(panel) } },
            )
        ),
    )
}

@Composable
private fun nombreDelPreset(p: EnvolventePreset): String = stringResource(
    when (p) {
        EnvolventePreset.AURICULARES -> R.string.envolvente_preset_auriculares
        EnvolventePreset.ESTUDIO -> R.string.envolvente_preset_estudio
        EnvolventePreset.SALA -> R.string.envolvente_preset_sala
        EnvolventePreset.CONCIERTO -> R.string.envolvente_preset_concierto
        EnvolventePreset.PERSONALIZADO -> R.string.envolvente_preset_personalizado
    }
).substringBefore(" — ")

@Composable
private fun nombreDelEspacio(e: EnvolventeTamano): String = stringResource(
    when (e) {
        EnvolventeTamano.PEQUENA -> R.string.envolvente_tamano_pequena
        EnvolventeTamano.MEDIA -> R.string.envolvente_tamano_media
        EnvolventeTamano.GRANDE -> R.string.envolvente_tamano_grande
        EnvolventeTamano.PLACA -> R.string.envolvente_tamano_placa
        EnvolventeTamano.CATEDRAL -> R.string.envolvente_tamano_catedral
    }
)
