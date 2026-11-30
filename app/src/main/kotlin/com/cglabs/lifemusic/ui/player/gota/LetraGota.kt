/*
 * Life Music — la linea de letra del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.lyrics.LyricsEntry
import com.cglabs.lifemusic.lyrics.LyricsUtils
import com.cglabs.lifemusic.ui.component.NovaSubtitulo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** La linea entra un poco antes de cantarse, como en la Life Line. */
private const val ANTICIPO_MS = 350L

/**
 * Una linea lista para cantarse: su texto y, si el proveedor los trae, el tramo de letras de cada palabra o silaba.
 * Los tramos se buscan dentro del texto, asi una palabra partida en silabas no gana espacios que no tiene.
 */
private class LineaCantada(entrada: LyricsEntry) {
    val inicioMs = entrada.time
    val texto: String
    private val tramos: List<LongArray>?

    init {
        val palabras = entrada.words?.filter { it.text.isNotBlank() }?.takeIf { it.isNotEmpty() }
        texto = entrada.text.trim().ifBlank { palabras.orEmpty().joinToString(" ") { it.text.trim() } }
        var desde = 0
        tramos = palabras?.map { p ->
            val t = p.text.trim()
            val en = texto.indexOf(t, desde, ignoreCase = true).takeIf { it >= 0 } ?: desde.coerceAtMost(texto.length)
            val hasta = (en + t.length).coerceAtMost(texto.length)
            desde = hasta
            longArrayOf(en.toLong(), hasta.toLong(), (p.startTime * 1000).toLong(), (p.endTime * 1000).toLong())
        }
    }

    val palabraPorPalabra get() = tramos != null

    /** Hasta que letra se ha cantado en [ms]; con decimales, para que corra y no salte. */
    fun cantado(ms: Long): Float {
        val lista = tramos ?: return texto.length.toFloat()
        var ultima = 0f
        for (t in lista) {
            if (ms < t[2]) return ultima
            if (ms < t[3]) return t[0] + (t[1] - t[0]) * ((ms - t[2]).toFloat() / (t[3] - t[2]).coerceAtLeast(1L))
            ultima = t[1].toFloat()
        }
        return texto.length.toFloat()
    }
}

/**
 * La linea que se canta, entre la caratula y la capsula del titulo. Sale del agua: sube desenfocada desde abajo, se
 * aclara, y al irse se pierde bajo la caratula. Si la letra viene palabra por palabra, se va llenando como se canta.
 *
 * Sin letra sincronizada el espacio se cierra. Si Nova habla, su subtitulo va aqui.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun LetraGota(
    estado: EstadoGota,
    cancion: String,
    posicion: () -> Long,
    visible: Boolean,
    alAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val conexion = LocalPlayerConnection.current ?: return
    val letraActual by conexion.currentLyrics.collectAsState(initial = null)
    val novaHabla by com.cglabs.lifemusic.nova.NovaSesion.hablando.collectAsState()

    // Solo la letra de ESTA cancion: al cambiar, el flujo trae la anterior un instante.
    val cruda = letraActual?.takeIf { it.id == cancion }?.lyrics?.trim()
    // Leerla toma su rato en un telefono modesto: fuera del hilo que pinta.
    var leidas by remember(cruda) { mutableStateOf<List<LineaCantada>?>(null) }
    LaunchedEffect(cruda) {
        leidas = withContext(Dispatchers.Default) {
            cruda?.takeIf { it.isNotEmpty() }
                ?.let { runCatching { LyricsUtils.parseLyrics(it) }.getOrNull() }
                ?.filterNot { it.isBackground }
                ?.takeIf { lista -> lista.any { it.time > 0L } }
                ?.map { LineaCantada(it) }
        }
    }
    val lineas = leidas
    val hay = visible && (lineas != null || novaHabla != null)
    val alto by animateDpAsState(if (hay) ALTO_LETRA else 22.dp, spring(dampingRatio = 0.86f, stiffness = 130f), label = "altoLetraGota")
    val indice by remember(lineas) {
        derivedStateOf { lineas?.indexOfLast { it.inicioMs <= posicion() + ANTICIPO_MS } ?: -1 }
    }
    // Antes de la primera linea se muestra esa misma, tenue, para que el espacio no quede mudo en la introduccion.
    val enEspera = indice < 0
    val visto = indice.coerceAtLeast(0)
    val presencia by animateFloatAsState(if (enEspera) 0.42f else 1f, tween(380), label = "presenciaLetra")

    LaunchedEffect(indice, lineas) {
        if (hay && indice >= 0 && !lineas?.getOrNull(indice)?.texto.isNullOrEmpty()) estado.salpicarLetra()
    }

    Box(modifier.fillMaxWidth().height(alto), contentAlignment = Alignment.Center) {
        val habla = novaHabla
        when {
            !hay -> Unit
            habla != null -> NovaSubtitulo(
                habla = habla,
                baseColor = Color.White,
                alTocar = { conexion.service.repetirNova() },
                tamano = 16.sp,
            )
            lineas != null -> AnimatedContent(
                targetState = visto,
                transitionSpec = {
                    (slideInVertically(spring(dampingRatio = 0.82f, stiffness = 120f)) { (it * 0.62f).toInt() } + fadeIn(tween(300, delayMillis = 60)))
                        .togetherWith(slideOutVertically(tween(300)) { -(it * 0.58f).toInt() } + fadeOut(tween(220)))
                        .using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ALTO_LETRA)
                    .then(if (estado.sencillo) Modifier else Modifier.bordesDeAgua())
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = alAbrir),
                label = "letraGota",
            ) { i ->
                val borroso by transition.animateFloat({ tween(280) }, label = "desenfoqueLetra") { s ->
                    if (s == EnterExitState.Visible) 0f else 1f
                }
                val linea = lineas.getOrNull(i)
                Box(Modifier.fillMaxWidth().height(ALTO_LETRA), contentAlignment = Alignment.Center) {
                    if (linea != null) {
                        val meta = when {
                            !linea.palabraPorPalabra || i < visto -> linea.texto.length.toFloat()
                            enEspera -> 0f
                            else -> linea.cantado(posicion())
                        }
                        // La posicion llega cada 100 ms: entre una y otra corre parejo, y hacia atras salta.
                        val hasta by animateFloatAsState(meta, if (meta < 0.5f) snap() else tween(130, easing = LinearEasing), label = "cantado")
                        var disposicion by remember(i) { mutableStateOf<TextLayoutResult?>(null) }
                        val larga = linea.texto.length > 46
                        Text(
                            linea.texto,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (larga) 17.sp else 20.sp,
                                lineHeight = if (larga) 22.sp else 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = Color.White.copy(alpha = if (linea.palabraPorPalabra) 0.36f else presencia),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { disposicion = it },
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .then(
                                    if (estado.nivel != NivelGota.COMPLETO) Modifier else Modifier.graphicsLayer {
                                        val r = borroso * 9.dp.toPx()
                                        renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) BlurEffect(r, r, TileMode.Decal) else null
                                    },
                                )
                                .drawWithContent {
                                    drawContent()
                                    if (linea.palabraPorPalabra) disposicion?.let { llenar(it, hasta) }
                                },
                        )
                    }
                }
            }
        }
    }
}

private val ALTO_LETRA = 60.dp

/** Arriba y abajo se desvanece, como entrando y saliendo del agua. */
private fun Modifier.bordesDeAgua(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.13f to Color.Black, 0.90f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

/** Pinta encima lo cantado, con el frente difuminado, en una o dos lineas. */
private fun ContentDrawScope.llenar(d: TextLayoutResult, hasta: Float) {
    if (hasta <= 0.05f) return
    val suave = 11.dp.toPx()
    for (l in 0 until d.lineCount) {
        val ini = d.getLineStart(l)
        val fin = d.getLineEnd(l, visibleEnd = true)
        if (hasta <= ini) return
        val izq = d.getLineLeft(l)
        val der = d.getLineRight(l)
        val arriba = d.getLineTop(l)
        val abajo = d.getLineBottom(l)
        if (hasta >= fin) {
            clipRect(izq - 2f, arriba, der + 2f, abajo) { drawText(d, color = Color.White) }
        } else {
            val k = hasta.toInt().coerceIn(ini, (fin - 1).coerceAtLeast(ini))
            val a = d.getHorizontalPosition(k, usePrimaryDirection = true)
            val b = if (k + 1 >= fin) der else d.getHorizontalPosition(k + 1, usePrimaryDirection = true)
            val x = a + (b - a) * (hasta - k).coerceIn(0f, 1f)
            clipRect(izq - 2f, arriba, x + suave, abajo) {
                drawText(d, brush = Brush.horizontalGradient(listOf(Color.White, Color.Transparent), startX = x - suave, endX = x + suave))
            }
        }
    }
}
