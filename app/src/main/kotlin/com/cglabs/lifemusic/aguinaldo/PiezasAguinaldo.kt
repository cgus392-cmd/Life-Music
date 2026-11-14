package com.cglabs.lifemusic.aguinaldo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/*
 * 2.1.1 · Las piezas de «El Aguinaldo» (maqueta Brand/maquetas/2026-11-14-aguinaldo, aprobada por CG el 14-11).
 * Pedido de CG: todo con Material You, como siempre; lo unico de color fijo son las luces (ambar, rojo y verde),
 * porque son la instalacion navidena. Nada titila: las luces prendidas «respiran» muy lento (85 % a 100 %, 4 s) y en
 * gama baja o sin animaciones quedan quietas.
 */

enum class EstadoBombillo { PRENDIDO, APAGADO, EN_CAMINO }

/** Ambar, rojo y verde, siempre en ese orden. Mas encendidos en oscuro, mas profundos en claro (LEEME de la maqueta). */
@Composable
fun coloresDeLuces(): List<Color> = if (isSystemInDarkTheme()) {
    listOf(Color(0xFFFFB547), Color(0xFFF0505A), Color(0xFF41C985))
} else {
    listOf(Color(0xFFE8961A), Color(0xFFD63A44), Color(0xFF22A061))
}

/** Luz calida, la que sale de los regalos abiertos. */
@Composable
fun luzCalida(): Color = if (isSystemInDarkTheme()) Color(0xFFFFE3A8) else Color(0xFFF2C46B)

/** Gama baja o «Quitar animaciones»: sin respirar, sin nieve y sin entradas. */
@Composable
fun aguinaldoQuieto(): Boolean {
    val contexto = LocalContext.current
    return remember {
        com.cglabs.lifemusic.utils.ModoLigero.esGamaBaja(contexto) || runCatching {
            android.provider.Settings.Global.getFloat(contexto.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Un bombillo C9 (cuadro 40 x 64): vidrio en cono redondeado con degradado radial, reflejo, casquillo con dos estrias y
 * halo. Apagado: vidrio del tema y filamento a la vista. En camino: apagado con un anillo de avance en su color.
 */
@Composable
fun Bombillo(
    color: Color,
    estado: EstadoBombillo,
    modifier: Modifier = Modifier,
    alto: Dp = 64.dp,
    progreso: Float = 0f,
    fase: Int = 0,
) {
    val quieto = aguinaldoQuieto()
    val encendido by animateFloatAsState(
        targetValue = if (estado == EstadoBombillo.PRENDIDO) 1f else 0f,
        animationSpec = tween(if (quieto) 150 else 600, easing = FastOutSlowInEasing),
        label = "encendido",
    )
    val avance by animateFloatAsState(progreso.coerceIn(0f, 1f), tween(400), label = "avance")
    val respiro = if (quieto || estado != EstadoBombillo.PRENDIDO) null else {
        val t = rememberInfiniteTransition(label = "respiro")
        t.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000 + (fase % 5) * 310, easing = LinearEasing), RepeatMode.Restart),
            label = "fase",
        )
    }
    val vidrioApagado = MaterialTheme.colorScheme.surfaceContainerHighest
    val borde = MaterialTheme.colorScheme.outline
    val casquillo = MaterialTheme.colorScheme.onSurfaceVariant
    val pista = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f)

    Canvas(modifier.size(width = alto * (40f / 64f), height = alto)) {
        val e = size.height / 64f // escala: el cuadro de la maqueta es 40 x 64
        val cx = size.width / 2f
        val luz = respiro?.value?.let { 0.925f + 0.075f * sin(it * 2f * PI.toFloat() + fase) } ?: 1f

        // Halo (solo prendido): radio 30, el color al 55 %, luego 18 % y 0.
        if (encendido > 0.01f) {
            val r = 30f * e * encendido
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color.copy(alpha = 0.55f * luz * encendido),
                    0.45f to color.copy(alpha = 0.18f * luz * encendido),
                    1f to Color.Transparent,
                    center = Offset(cx, 40f * e), radius = r.coerceAtLeast(1f),
                ),
                radius = r, center = Offset(cx, 40f * e),
            )
        }

        // Anillo de «en camino»: pista al 13 % y el avance en su color.
        if (estado == EstadoBombillo.EN_CAMINO) {
            val r = 27f * e
            val tl = Offset(cx - r, 40f * e - r)
            drawArc(pista, 0f, 360f, false, tl, Size(2 * r, 2 * r), style = Stroke(3f * e))
            drawArc(color, -90f, 360f * avance, false, tl, Size(2 * r, 2 * r), style = Stroke(3f * e, cap = StrokeCap.Round))
        }

        // Casquillo de 16 x 14 con dos estrias.
        val cw = 16f * e
        val ch = 14f * e
        drawRoundRect(casquillo, Offset(cx - cw / 2, 6f * e), Size(cw, ch), CornerRadius(2.5f * e))
        for (k in 1..2) {
            val y = 6f * e + ch * k / 3f
            drawLine(vidrioApagado.copy(alpha = 0.6f), Offset(cx - cw / 2 + 2 * e, y), Offset(cx + cw / 2 - 2 * e, y), 1.2f * e)
        }

        // Vidrio C9: un cono redondeado que se abre hacia abajo.
        val vidrio = Path().apply {
            moveTo(cx - 7f * e, 20f * e)
            cubicTo(cx - 9f * e, 30f * e, cx - 17f * e, 38f * e, cx - 16f * e, 49f * e)
            cubicTo(cx - 15f * e, 59f * e, cx - 7f * e, 63f * e, cx, 63f * e)
            cubicTo(cx + 7f * e, 63f * e, cx + 15f * e, 59f * e, cx + 16f * e, 49f * e)
            cubicTo(cx + 17f * e, 38f * e, cx + 9f * e, 30f * e, cx + 7f * e, 20f * e)
            close()
        }
        drawPath(vidrio, vidrioApagado)
        drawPath(vidrio, borde.copy(alpha = 0.45f), style = Stroke(1.2f * e))
        if (encendido > 0.01f) {
            drawPath(
                vidrio,
                Brush.radialGradient(
                    0f to Color(0xFFFFFBF0), 0.55f to color, 1f to color,
                    center = Offset(cx - 3f * e, 44f * e), radius = 20f * e,
                ),
                alpha = encendido * luz,
            )
            // Reflejo blanco al 55 %.
            drawOval(Color.White.copy(alpha = 0.55f * encendido), Offset(cx - 9f * e, 36f * e), Size(4f * e, 10f * e))
        } else {
            // Filamento a la vista: dos patas finas.
            drawLine(casquillo, Offset(cx - 3f * e, 21f * e), Offset(cx - 2f * e, 38f * e), 1.1f * e)
            drawLine(casquillo, Offset(cx + 3f * e, 21f * e), Offset(cx + 2f * e, 38f * e), 1.1f * e)
        }
    }
}

/**
 * La guirnalda de la portada: un cable que cae en ondas entre ganchos y [total] bombillos colgados. Se prenden los
 * primeros [prendidos], de izquierda a derecha (40 ms entre uno y otro al entrar; de una vez en gama baja).
 */
@Composable
fun Guirnalda(total: Int, prendidos: Int, modifier: Modifier = Modifier, ondas: Int = 2) {
    val quieto = aguinaldoQuieto()
    val colores = coloresDeLuces()
    val cable = MaterialTheme.colorScheme.outline
    val entrada = remember { Animatable(if (quieto) total.toFloat() else 0f) }
    LaunchedEffect(prendidos) {
        if (!quieto) entrada.animateTo(prendidos.toFloat(), tween((prendidos * 40).coerceAtMost(1200), easing = LinearEasing))
        else entrada.snapTo(prendidos.toFloat())
    }
    BoxWithConstraints(modifier) {
        val ancho = maxWidth
        val caida = 30.dp
        Canvas(Modifier.size(ancho, 20.dp + caida)) {
            // El cable: parabolas entre ganchos.
            val y0 = 6.dp.toPx()
            val c = caida.toPx()
            val tramo = size.width / ondas
            val trazo = Path().apply {
                moveTo(0f, y0)
                for (o in 0 until ondas) {
                    val x0 = o * tramo
                    quadraticTo(x0 + tramo / 2, y0 + 2 * c, x0 + tramo, y0)
                }
            }
            drawPath(trazo, cable, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        }
        // Los bombillos sobre el cable (posicion de la parabola).
        val altoBombillo = 64.dp * 0.56f
        for (i in 0 until total) {
            val f = (i + 0.5f) / total
            val enOnda = (f * ondas) % 1f
            val dy = caida * (4f * enOnda * (1f - enOnda))
            val x = ancho * f - altoBombillo * (40f / 64f) / 2
            Bombillo(
                color = colores[i % 3],
                estado = if (i < entrada.value) EstadoBombillo.PRENDIDO else EstadoBombillo.APAGADO,
                alto = altoBombillo,
                fase = i,
                modifier = Modifier
                    .offset(x = x, y = 6.dp + dy - 4.dp)
                    .rotate(if (i % 2 == 0) 6f else -6f),
            )
        }
    }
}

/**
 * Un regalo (caja 52 x 36, tapa 60 x 12, cinta de 8). Cerrado: caja del tema con cinta y mono de color. Abierto: la
 * caja toma su color, la tapa sube ladeada -24 grados y sale la luz calida con tres rayos.
 */
@Composable
fun Regalo(color: Color, abierto: Boolean, modifier: Modifier = Modifier, tam: Dp = 46.dp) {
    val quieto = aguinaldoQuieto()
    val a by animateFloatAsState(if (abierto) 1f else 0f, tween(if (quieto) 0 else 800, easing = FastOutSlowInEasing), label = "abre")
    val caja = MaterialTheme.colorScheme.surfaceContainerHighest
    val calida = luzCalida()
    Canvas(modifier.size(tam)) {
        val e = size.width / 64f
        val cx = size.width / 2f
        val base = 60f * e
        // Rayos de luz (abierto).
        if (a > 0.01f) {
            for (k in -1..1) {
                drawLine(calida.copy(alpha = 0.7f * a), Offset(cx + k * 6f * e, base - 36f * e), Offset(cx + k * 16f * e, base - 56f * e), 3f * e, cap = StrokeCap.Round)
            }
        }
        // Caja.
        val cajaColor = androidx.compose.ui.graphics.lerp(caja, color, a)
        drawRoundRect(cajaColor, Offset(cx - 26f * e, base - 36f * e), Size(52f * e, 36f * e), CornerRadius(3f * e))
        drawRect(androidx.compose.ui.graphics.lerp(color, calida, a), Offset(cx - 4f * e, base - 36f * e), Size(8f * e, 36f * e))
        // Tapa (sube ladeada al abrir).
        translate(top = -14f * e * a) {
            rotate(-24f * a, Offset(cx - 30f * e, base - 42f * e)) {
                drawRoundRect(cajaColor, Offset(cx - 30f * e, base - 48f * e), Size(60f * e, 12f * e), CornerRadius(3f * e))
                drawRect(androidx.compose.ui.graphics.lerp(color, calida, a), Offset(cx - 4f * e, base - 48f * e), Size(8f * e, 12f * e))
                // El mono.
                drawOval(color, Offset(cx - 12f * e, base - 56f * e), Size(11f * e, 8f * e))
                drawOval(color, Offset(cx + 1f * e, base - 56f * e), Size(11f * e, 8f * e))
            }
        }
    }
}

/** Dibuja un trazo de arbol en zigzag (como la linea del logo) y devuelve las esquinas donde van los puestos. */
fun DrawScope.trazoDeArbol(puestos: Int, color: Color, estrella: Color): List<Offset> {
    val cx = size.width / 2f
    val arriba = 34.dp.toPx()
    val paso = (size.height - arriba - 20.dp.toPx()) / (puestos + 1).coerceAtLeast(1)
    val esquinas = (0 until puestos).map { i ->
        val ancho = 24.dp.toPx() + (74.dp.toPx() - 24.dp.toPx()) * (i + 1) / puestos.coerceAtLeast(1)
        Offset(if (i % 2 == 0) cx - ancho else cx + ancho, arriba + paso * (i + 1))
    }
    val trazo = Path().apply {
        moveTo(cx, arriba)
        esquinas.forEach { lineTo(it.x, it.y) }
    }
    drawPath(trazo, color, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    // La estrella: la cabeza de la nota (elipse de 30 x 22 a -22 grados) en coral, con su halo.
    rotate(-22f, Offset(cx, arriba - 6.dp.toPx())) {
        drawCircle(Brush.radialGradient(listOf(estrella.copy(alpha = 0.35f), Color.Transparent), Offset(cx, arriba - 6.dp.toPx()), 28.dp.toPx()), 28.dp.toPx(), Offset(cx, arriba - 6.dp.toPx()))
        drawOval(estrella, Offset(cx - 15.dp.toPx(), arriba - 17.dp.toPx()), Size(30.dp.toPx(), 22.dp.toPx()))
    }
    return esquinas
}
