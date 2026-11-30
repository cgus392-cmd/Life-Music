/*
 * Life Music — la barra de progreso del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.EnableHapticsKey
import com.cglabs.lifemusic.utils.makeTimeString
import com.cglabs.lifemusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Abierta es una capsula de vidrio con los dos tiempos. A los segundos de no tocarla se adelgaza a una linea translucida
 * y el tiempo queda metido en ella (CG, 24-11: como en el video). Un toque la abre; abierta, un toque salta y arrastrar adelanta.
 *
 * Con los botones de volumen se vuelve barra de volumen (CG, 30-11): un parlante, el nivel como agua con una olita en su
 * borde y arrastrar lo ajusta. Al soltar, vuelve a la linea de tiempo desvaneciendose despacio, nunca de golpe.
 */
@Composable
internal fun BarraGota(
    estado: EstadoGota,
    cancion: String,
    posicion: () -> Long,
    duracion: Long,
    etiqueta: String?,
    habilitada: Boolean,
    volumen: VolumenGota,
    alBuscar: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptico = LocalHapticFeedback.current
    val (hapticos) = rememberPreference(EnableHapticsKey, defaultValue = false)
    var abierta by remember { mutableStateOf(true) }
    var dedo by remember { mutableStateOf<Float?>(null) }
    var toques by remember { mutableIntStateOf(0) }
    val total = duracion.coerceAtLeast(0L)
    val totalAhora by rememberUpdatedState(total)
    val buscar by rememberUpdatedState(alBuscar)

    LaunchedEffect(cancion) { abierta = true; toques++ }

    // --- El modo volumen ---
    var enVolumen by remember { mutableStateOf(false) }
    var dedoVolumen by remember { mutableStateOf(false) }
    val ola = remember { Animatable(0f) }
    val cambiosVolumen = volumen.cambios
    LaunchedEffect(cambiosVolumen) {
        if (cambiosVolumen == 0) return@LaunchedEffect
        enVolumen = true
        abierta = true
        toques++
        ola.snapTo(1f)
        ola.animateTo(0f, tween(900, easing = LinearOutSlowInEasing))
    }
    LaunchedEffect(cambiosVolumen, dedoVolumen, enVolumen) {
        if (!enVolumen || dedoVolumen) return@LaunchedEffect
        delay(1_500)
        enVolumen = false
        toques++
    }
    var nivelSentido by remember { mutableIntStateOf(volumen.nivel) }
    LaunchedEffect(volumen.nivel) {
        if (volumen.nivel == nivelSentido) return@LaunchedEffect
        nivelSentido = volumen.nivel
        if (hapticos) haptico.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    // Aparece rapido; al volver a la linea de tiempo se desvanece despacio (CG: sutil, que no se vea de golpe).
    val modoVolumen = animateFloatAsState(
        targetValue = if (enVolumen) 1f else 0f,
        animationSpec = tween(if (enVolumen) 220 else 700, easing = FastOutSlowInEasing),
        label = "modoVolumen",
    )
    val nivelVolumen = animateFloatAsState(volumen.fraccion, spring(dampingRatio = 0.8f, stiffness = 420f), label = "nivelVolumen")
    val parlanteAlto = painterResource(R.drawable.volume_up)
    val parlanteBajo = painterResource(R.drawable.volume_down)
    val parlanteMudo = painterResource(R.drawable.volume_off)
    val agua = remember { Path() }
    LaunchedEffect(toques, dedo == null) {
        if (dedo == null) {
            delay(3_000)
            abierta = false
        }
    }
    val apertura = animateFloatAsState(
        targetValue = if (abierta || dedo != null || enVolumen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 170f),
        label = "barraGota",
    )
    fun parte(): Float = dedo ?: if (totalAhora > 0L) (posicion().toFloat() / totalAhora).coerceIn(0f, 1f) else 0f

    val segundos by remember { derivedStateOf { (parte() * totalAhora / 1000f).toLong() } }
    val medidor = rememberTextMeasurer()
    val letra = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val lleva = makeTimeString(segundos * 1000L)
    val falta = if (total > 0L) "-" + makeTimeString((total - segundos * 1000L).coerceAtLeast(0L)) else ""
    val textoLleva = remember(lleva, letra) { medidor.measure(lleva, letra) }
    val textoFalta = remember(falta, letra) { medidor.measure(falta, letra) }
    val textoEtiqueta = remember(etiqueta, letra) { etiqueta?.let { medidor.measure(it, letra.copy(fontSize = 10.5.sp, letterSpacing = 1.1.sp)) } }
    val porciento = (volumen.fraccion * 100f).roundToInt()
    val textoPorciento = remember(porciento, letra) { medidor.measure("$porciento %", letra) }
    val camino = remember { Path() }

    Box(modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
    if (estado.nivel != NivelGota.COMPLETO) {
        // Cambiarle el alto rehace el vidrio en cada cuadro; fuera del nivel completo se estira ya hecho.
        val hayCapsula by remember { derivedStateOf { apertura.value > 0.02f } }
        if (hayCapsula) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .graphicsLayer {
                        alpha = apertura.value.coerceIn(0f, 1f)
                        scaleY = (5f + 53f * apertura.value.coerceAtLeast(0f)) / 58f
                    }
                    .cristal(),
            )
        }
    } else {
        val abre = apertura.value
        val abierto = abre.coerceIn(0f, 1f)
        if (abierto > 0.02f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp + 53.dp * abre.coerceAtLeast(0f))
                    .graphicsLayer { alpha = abierto }
                    .cristal(),
            )
        }
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .semantics {
                progressBarRangeInfo = if (enVolumen) {
                    ProgressBarRangeInfo(volumen.fraccion, 0f..1f)
                } else {
                    ProgressBarRangeInfo(if (total > 0L) (segundos * 1000f / total).coerceIn(0f, 1f) else 0f, 0f..1f)
                }
                stateDescription = if (enVolumen) "Volumen $porciento %" else "$lleva, $falta"
                if (habilitada) setProgress { buscar((it * totalAhora).toLong()); true }
            }
            .pointerInput(habilitada) {
                awaitEachGesture {
                    val baja = awaitFirstDown()
                    if (enVolumen) {
                        // En modo volumen: arrastrar lo ajusta desde donde estaba; un toque solo lo mantiene a la vista.
                        dedoVolumen = true
                        val desde = volumen.fraccion
                        val x0 = baja.position.x
                        val inicia = awaitHorizontalTouchSlopOrCancellation(baja.id) { cambio, _ -> cambio.consume() }
                        if (inicia != null) {
                            horizontalDrag(baja.id) { cambio ->
                                volumen.poner((desde + (cambio.position.x - x0) / size.width).coerceIn(0f, 1f))
                                cambio.consume()
                            }
                        }
                        dedoVolumen = false
                        return@awaitEachGesture
                    }
                    if (!habilitada) return@awaitEachGesture
                    val estabaAbierta = abierta
                    if (!estabaAbierta) haptico.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    abierta = true
                    toques++
                    val desde = parte()
                    val x0 = baja.position.x
                    var arrastro = false
                    val inicia = awaitHorizontalTouchSlopOrCancellation(baja.id) { cambio, _ -> cambio.consume() }
                    if (inicia != null) {
                        arrastro = true
                        // Se mueve desde donde iba, no salta al dedo.
                        fun en(x: Float) = (desde + (x - x0) / size.width).coerceIn(0f, 1f)
                        dedo = en(inicia.position.x)
                        horizontalDrag(baja.id) { cambio ->
                            dedo = en(cambio.position.x)
                            cambio.consume()
                        }
                        dedo?.let { buscar((it * totalAhora).toLong()) }
                        dedo = null
                    }
                    if (!arrastro && estabaAbierta) {
                        // Un toque sin arrastrar: solo cuenta si el dedo se levanto ahi mismo.
                        val arriba = currentEvent.changes.firstOrNull { it.id == baja.id }
                        if (arriba != null && !arriba.pressed && !arriba.isConsumed) {
                            buscar(((x0 / size.width).coerceIn(0f, 1f) * totalAhora).toLong())
                        }
                    }
                    toques++
                }
            },
    ) {
        val a = apertura.value
        val cy = size.height / 2f
        val alto = CaidaGota.mezcla(5.dp.toPx(), 58.dp.toPx(), a.coerceAtLeast(0f))
        val hueco = CaidaGota.mezcla(6.dp.toPx(), 0f, a.coerceIn(0f, 1f))
        val izq = hueco
        val ancho = size.width - hueco * 2f
        val r = CornerRadius(alto / 2f)
        val f = parte()
        val tinte = estado.portada?.tinteA
        val luz = if (tinte != null) Color(tinte[0], tinte[1], tinte[2]) else Color.White
        val a1 = a.coerceIn(0f, 1f)
        val v = modoVolumen.value
        val tiempo = 1f - v

        camino.rewind()
        camino.addRoundRect(RoundRect(izq, cy - alto / 2f, izq + ancho, cy + alto / 2f, r))
        // Abierta: sobre el cristal, lo que va corrido con su frente de agua.
        if (a1 > 0.02f && tiempo > 0.01f) {
            clipPath(camino) {
                drawRect(Color.White.copy(alpha = 0.17f * a1 * tiempo), Offset(izq, cy - alto / 2f), Size(ancho * f, alto))
                if (a1 > 0.5f) {
                    val x = izq + ancho * f
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, luz.copy(alpha = 0.42f * (a1 - 0.5f) * 2f * tiempo)), startX = x - 34.dp.toPx(), endX = x),
                        Offset(x - 34.dp.toPx(), cy - alto / 2f), Size(34.dp.toPx(), alto),
                    )
                }
            }
        }
        // Quieta: una linea translucida que se abre para dejarle sitio al tiempo y se desvanece a cada lado de el.
        val linea = ((0.75f - a1) / 0.75f).coerceIn(0f, 1f)
        val medio = textoLleva.size.width / 2f
        val margen = 24.dp.toPx() + medio
        val centroTexto = izq + margen + (ancho - margen * 2f) * f
        if (linea > 0.01f) {
            val aire = 5.dp.toPx()
            val funde = 17.dp.toPx()
            val corteIzq = centroTexto - medio - aire
            val corteDer = centroTexto + medio + aire
            clipPath(camino) {
                val lleno = Color.White.copy(alpha = 0.74f * linea)
                val resto = Color.White.copy(alpha = 0.44f * linea)
                drawRect(
                    Brush.horizontalGradient(0f to lleno, ((corteIzq - funde - izq) / (corteIzq - izq)).coerceIn(0f, 0.99f) to lleno, 1f to Color.Transparent, startX = izq, endX = corteIzq),
                    Offset(izq, cy - alto / 2f), Size((corteIzq - izq).coerceAtLeast(0f), alto),
                )
                drawRect(
                    Brush.horizontalGradient(0f to Color.Transparent, (funde / (izq + ancho - corteDer)).coerceIn(0.01f, 1f) to resto, 1f to resto, startX = corteDer, endX = izq + ancho),
                    Offset(corteDer, cy - alto / 2f), Size((izq + ancho - corteDer).coerceAtLeast(0f), alto),
                )
            }
        }
        // El tiempo es uno solo: viaja del borde de la capsula al hueco de la linea.
        val xLleva = CaidaGota.mezcla(centroTexto - medio, izq + 21.dp.toPx(), a1)
        if (tiempo > 0.01f) {
            drawText(textoLleva, color = Color.White.copy(alpha = 0.95f * tiempo), topLeft = Offset(xLleva, cy - textoLleva.size.height / 2f))
        }
        val t = ((a1 - 0.55f) / 0.45f).coerceIn(0f, 1f) * tiempo
        if (t > 0f) {
            val borde = 21.dp.toPx()
            drawText(textoFalta, color = Color.White.copy(alpha = 0.72f * t), topLeft = Offset(izq + ancho - borde - textoFalta.size.width, cy - textoFalta.size.height / 2f))
            textoEtiqueta?.let {
                drawText(it, color = Color.White.copy(alpha = 0.50f * t), topLeft = Offset(size.width / 2f - it.size.width / 2f, cy - it.size.height / 2f))
            }
        }
        // El volumen: el nivel es agua que llena la capsula, con una olita en su borde que se calma tras cada cambio.
        if (v > 0.01f) {
            val arriba = cy - alto / 2f
            val xf = izq + ancho * nivelVolumen.value.coerceIn(0f, 1f)
            val amplitud = 3.dp.toPx() * ola.value
            val fase = (1f - ola.value) * 9f
            agua.rewind()
            agua.moveTo(izq, arriba)
            for (i in 0..12) {
                val y = arriba + alto * i / 12f
                agua.lineTo(xf + amplitud * sin(fase + i * 0.9f), y)
            }
            agua.lineTo(izq, arriba + alto)
            agua.close()
            clipPath(camino) {
                drawPath(agua, Color.White.copy(alpha = 0.22f * v))
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, luz.copy(alpha = 0.42f * v)), startX = xf - 34.dp.toPx(), endX = xf),
                    Offset(xf - 34.dp.toPx(), arriba), Size(34.dp.toPx(), alto),
                )
            }
            val icono = when {
                volumen.nivel == 0 -> parlanteMudo
                volumen.fraccion < 0.5f -> parlanteBajo
                else -> parlanteAlto
            }
            val lado = 22.dp.toPx()
            translate(izq + 18.dp.toPx(), cy - lado / 2f) {
                with(icono) { draw(Size(lado, lado), alpha = 0.95f * v, colorFilter = ColorFilter.tint(Color.White)) }
            }
            drawText(
                textoPorciento,
                color = Color.White.copy(alpha = 0.72f * v),
                topLeft = Offset(izq + ancho - 21.dp.toPx() - textoPorciento.size.width, cy - textoPorciento.size.height / 2f),
            )
        }
    }
    }
}
