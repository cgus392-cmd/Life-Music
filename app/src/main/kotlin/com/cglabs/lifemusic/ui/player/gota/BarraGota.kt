/*
 * Life Music — la barra de progreso del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.cglabs.lifemusic.utils.makeTimeString
import kotlinx.coroutines.delay

/**
 * Abierta es una capsula de vidrio con los dos tiempos. A los segundos de no tocarla se adelgaza a una linea translucida
 * y el tiempo queda metido en ella (CG, 24-11: como en el video). Un toque la abre; abierta, un toque salta y arrastrar adelanta.
 */
@Composable
internal fun BarraGota(
    estado: EstadoGota,
    cancion: String,
    posicion: () -> Long,
    duracion: Long,
    etiqueta: String?,
    habilitada: Boolean,
    alBuscar: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptico = LocalHapticFeedback.current
    var abierta by remember { mutableStateOf(true) }
    var dedo by remember { mutableStateOf<Float?>(null) }
    var toques by remember { mutableIntStateOf(0) }
    val total = duracion.coerceAtLeast(0L)
    val totalAhora by rememberUpdatedState(total)
    val buscar by rememberUpdatedState(alBuscar)

    LaunchedEffect(cancion) { abierta = true; toques++ }
    LaunchedEffect(toques, dedo == null) {
        if (dedo == null) {
            delay(3_000)
            abierta = false
        }
    }
    val apertura = animateFloatAsState(
        targetValue = if (abierta || dedo != null) 1f else 0f,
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
                progressBarRangeInfo = ProgressBarRangeInfo(if (total > 0L) (segundos * 1000f / total).coerceIn(0f, 1f) else 0f, 0f..1f)
                stateDescription = "$lleva, $falta"
                if (habilitada) setProgress { buscar((it * totalAhora).toLong()); true }
            }
            .pointerInput(habilitada) {
                if (!habilitada) return@pointerInput
                awaitEachGesture {
                    val baja = awaitFirstDown()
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

        camino.rewind()
        camino.addRoundRect(RoundRect(izq, cy - alto / 2f, izq + ancho, cy + alto / 2f, r))
        // Abierta: sobre el cristal, lo que va corrido con su frente de agua.
        if (a1 > 0.02f) {
            clipPath(camino) {
                drawRect(Color.White.copy(alpha = 0.17f * a1), Offset(izq, cy - alto / 2f), Size(ancho * f, alto))
                if (a1 > 0.5f) {
                    val x = izq + ancho * f
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, luz.copy(alpha = 0.42f * (a1 - 0.5f) * 2f)), startX = x - 34.dp.toPx(), endX = x),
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
        drawText(textoLleva, color = Color.White.copy(alpha = 0.95f), topLeft = Offset(xLleva, cy - textoLleva.size.height / 2f))
        val t = ((a1 - 0.55f) / 0.45f).coerceIn(0f, 1f)
        if (t > 0f) {
            val borde = 21.dp.toPx()
            drawText(textoFalta, color = Color.White.copy(alpha = 0.72f * t), topLeft = Offset(izq + ancho - borde - textoFalta.size.width, cy - textoFalta.size.height / 2f))
            textoEtiqueta?.let {
                drawText(it, color = Color.White.copy(alpha = 0.50f * t), topLeft = Offset(size.width / 2f - it.size.width / 2f, cy - it.size.height / 2f))
            }
        }
    }
    }
}
