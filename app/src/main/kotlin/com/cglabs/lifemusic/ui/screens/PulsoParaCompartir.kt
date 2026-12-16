package com.cglabs.lifemusic.ui.screens

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.contenido.PulsoDelAnio
import com.cglabs.lifemusic.db.entities.Artist
import com.cglabs.lifemusic.db.entities.SongWithStats
import com.cglabs.lifemusic.ui.utils.resize
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

/**
 * 14-12 · Bloque 2c-2: la imagen del pulso para compartir.
 *
 * - 1080 × 1920, el tamaño de una historia. Siempre igual en cualquier teléfono: la tarjeta se arma a 360 × 640 dp con
 *   una densidad fija de 3 y la letra sin escalar.
 * - En claro y en oscuro (regla de CG: toda imagen para redes en los dos). Los colores son los de la app.
 * - Con el lockup de CG LABS, nunca solo «CG».
 * - Sale por el compartir del teléfono. Nada se sube solo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaParaCompartirElPulso(
    anio: Int,
    datos: PulsoDelAnio.Resumen,
    canciones: List<SongWithStats>,
    artistas: List<Artist>,
    locale: Locale,
    alCerrar: () -> Unit,
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    val actual = MaterialTheme.colorScheme
    val appEnOscuro = actual.surface.luminance() < 0.5f
    var oscuro by rememberSaveable { mutableStateOf(appEnOscuro) }
    // El modo en que está la app usa sus colores tal cual; el otro sale de la misma semilla.
    val otro = rememberDynamicColorScheme(
        seedColor = actual.primary,
        isDark = !appEnOscuro,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = PaletteStyle.TonalSpot,
    )
    val esquema = if (oscuro == appEnOscuro) actual else otro
    val capa = rememberGraphicsLayer()
    val portada = canciones.firstOrNull()?.thumbnailUrl
    var portadaLista by remember { mutableStateOf(portada.isNullOrBlank()) }
    var compartiendo by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.pulso_compartir_titulo), style = MaterialTheme.typography.titleLarge)
            SingleChoiceSegmentedButtonRow(Modifier.padding(top = 16.dp)) {
                SegmentedButton(
                    selected = !oscuro,
                    onClick = { oscuro = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text(stringResource(R.string.pulso_claro)) }
                SegmentedButton(
                    selected = oscuro,
                    onClick = { oscuro = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text(stringResource(R.string.pulso_oscuro)) }
            }

            // La vista previa es la imagen misma, a escala: lo que se ve es lo que se comparte.
            BoxWithConstraints(
                Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth(0.66f)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                val escala = constraints.maxWidth / ANCHO_PX
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .graphicsLayer {
                            scaleX = escala
                            scaleY = escala
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                ) {
                    CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 1f)) {
                        MaterialTheme(colorScheme = esquema, typography = MaterialTheme.typography) {
                            Box(
                                Modifier
                                    .requiredSize(360.dp, 640.dp)
                                    .drawWithContent {
                                        capa.record { this@drawWithContent.drawContent() }
                                        drawLayer(capa)
                                    },
                            ) {
                                TarjetaDelPulso(anio, datos, canciones, artistas, locale, alCargarPortada = { portadaLista = true })
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (compartiendo) return@Button
                    compartiendo = true
                    scope.launch {
                        try {
                            val bitmap = capa.toImageBitmap().asAndroidBitmap()
                            val uri = withContext(Dispatchers.IO) {
                                val carpeta = File(contexto.cacheDir, "compartir").apply { mkdirs() }
                                val fichero = File(carpeta, "pulso-$anio-${if (oscuro) "oscuro" else "claro"}.png")
                                fichero.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                                FileProvider.getUriForFile(contexto, "${contexto.packageName}.FileProvider", fichero)
                            }
                            val envio = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_TEXT, contexto.getString(R.string.pulso_compartir_texto, anio))
                                clipData = ClipData.newRawUri(null, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            contexto.startActivity(Intent.createChooser(envio, contexto.getString(R.string.pulso_compartir_mi_pulso)))
                        } catch (e: Exception) {
                            Toast.makeText(contexto, e.message ?: "Error", Toast.LENGTH_SHORT).show()
                        } finally {
                            compartiendo = false
                        }
                    }
                },
                enabled = portadaLista && !compartiendo,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(56.dp),
            ) {
                Icon(painterResource(R.drawable.share), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (portadaLista) R.string.pulso_compartir_boton else R.string.pulso_preparando),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                stringResource(R.string.pulso_compartir_nota),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

private const val ANCHO_PX = 1080f

/** La imagen: 360 × 640 dp a densidad 3, o sea 1080 × 1920. */
@Composable
private fun TarjetaDelPulso(
    anio: Int,
    datos: PulsoDelAnio.Resumen,
    canciones: List<SongWithStats>,
    artistas: List<Artist>,
    locale: Locale,
    alCargarPortada: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val contexto = LocalContext.current
    val numeros = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val horas = datos.totalMs / 3_600_000L
    val enHoras = horas >= 1
    val cifra = (if (enHoras) horas else datos.totalMs / 60_000L).toInt()
    val top = canciones.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .background(colores.surface)
            .background(Brush.verticalGradient(0f to colores.primaryContainer, 0.5f to colores.surface))
            .padding(horizontal = 28.dp, vertical = 30.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_launcher_mono_pulso),
                contentDescription = null,
                tint = colores.primary,
                modifier = Modifier.size(26.dp),
            )
            Text(
                "Life Music",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colores.onSurface,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Text(
                anio.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colores.primary,
            )
        }

        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.pulso_pantalla_titulo, anio).uppercase(locale),
            style = MaterialTheme.typography.labelLarge,
            color = colores.primary,
            letterSpacing = 1.2.sp,
        )
        Text(
            numeros.format(cifra),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 80.sp,
                lineHeight = 84.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2.5).sp,
            ),
            color = colores.onSurface,
        )
        Text(
            if (enHoras) pluralStringResource(R.plurals.pulso_horas_de_musica, cifra, cifra)
            else stringResource(R.string.pulso_minutos_de_musica),
            style = MaterialTheme.typography.titleLarge,
            color = colores.onSurface,
        )

        Spacer(Modifier.weight(1f))
        LatidoQuieto(datos)

        Spacer(Modifier.weight(1f))
        if (top != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colores.surfaceVariant),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(contexto)
                            .data(top.thumbnailUrl.resize(600, 600))
                            .allowHardware(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onSuccess = { alCargarPortada() },
                        onError = { alCargarPortada() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        stringResource(R.string.pulso_cancion_del_anio).uppercase(locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.primary,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        top.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colores.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(
                            top.artistName,
                            pluralStringResource(R.plurals.pulso_sono_veces, top.songCountListened, top.songCountListened),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth()) {
            ListaCorta(
                titulo = stringResource(R.string.pulso_tus_artistas),
                nombres = artistas.take(3).map { it.artist.name },
                locale = locale,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(16.dp))
            ListaCorta(
                titulo = stringResource(R.string.pulso_tus_canciones),
                nombres = canciones.take(3).map { it.title },
                locale = locale,
                modifier = Modifier.weight(1f),
            )
        }

        datos.franjaFuerte?.let { fuerte ->
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(
                    when (fuerte) {
                        PulsoDelAnio.Franja.MADRUGADA -> R.string.pulso_eres_madrugada
                        PulsoDelAnio.Franja.MANANA -> R.string.pulso_eres_manana
                        PulsoDelAnio.Franja.TARDE -> R.string.pulso_eres_tarde
                        PulsoDelAnio.Franja.NOCHE -> R.string.pulso_eres_noche
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colores.onSurface,
            )
            Text(
                stringResource(
                    R.string.pulso_franja_desc,
                    datos.porcentajeFranja,
                    stringResource(
                        when (fuerte) {
                            PulsoDelAnio.Franja.MADRUGADA -> R.string.pulso_rango_madrugada
                            PulsoDelAnio.Franja.MANANA -> R.string.pulso_rango_manana
                            PulsoDelAnio.Franja.TARDE -> R.string.pulso_rango_tarde
                            PulsoDelAnio.Franja.NOCHE -> R.string.pulso_rango_noche
                        },
                    ),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant,
                maxLines = 2,
            )
        }

        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.cglabs_wordmark),
                contentDescription = "CG LABS",
                colorFilter = ColorFilter.tint(colores.onSurface),
                modifier = Modifier.height(16.dp),
            )
            Spacer(Modifier.weight(1f))
            Text("lifemusic.app", style = MaterialTheme.typography.labelLarge, color = colores.onSurfaceVariant)
        }
    }
}

/** El mismo latido de la pantalla, ya dibujado y con el mes más fuerte marcado. */
@Composable
private fun LatidoQuieto(datos: PulsoDelAnio.Resumen) {
    val colores = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val fuerte = datos.mesMasFuerte?.minus(1)
    val tope = datos.latidos.maxOf { it.milis }.coerceAtLeast(1L)
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(76.dp)) {
            val ancho = size.width / 12f
            val base = size.height * 0.80f
            val altoUtil = size.height * 0.74f
            fun alto(i: Int): Float {
                val milis = datos.latidos[i].milis
                return if (milis <= 0) 0f else max(altoUtil * milis / tope, 4.dp.toPx())
            }
            if (datos.mesesVividos < 12) {
                drawLine(
                    color = colores.outlineVariant,
                    start = Offset(datos.mesesVividos * ancho, base),
                    end = Offset(size.width, base),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())),
                )
            }
            drawPath(
                caminoDelLatido(datos.mesesVividos, ancho, base, caidaMaxima = 6.dp.toPx(), alto = ::alto),
                color = colores.primary,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.cornerPathEffect(3.dp.toPx()),
                ),
            )
            if (fuerte != null) {
                val punta = Offset(fuerte * ancho + ancho / 2f, base - alto(fuerte))
                drawCircle(colores.surface, radius = 6.dp.toPx(), center = punta)
                drawCircle(colores.primary, radius = 4.dp.toPx(), center = punta)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            datos.latidos.forEachIndexed { i, latido ->
                Text(
                    Month.of(latido.mes).getDisplayName(TextStyle.NARROW, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (i == fuerte) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == fuerte) colores.primary else colores.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ListaCorta(titulo: String, nombres: List<String>, locale: Locale, modifier: Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(modifier) {
        Text(
            titulo.uppercase(locale),
            style = MaterialTheme.typography.labelMedium,
            color = colores.primary,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        nombres.forEachIndexed { i, nombre ->
            Row(Modifier.padding(vertical = 1.dp)) {
                Text(
                    "${i + 1}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colores.primary,
                    modifier = Modifier.width(16.dp),
                )
                Text(
                    nombre,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colores.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
