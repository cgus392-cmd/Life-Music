/*
 * Life Music — como se pinta el reproductor «Gota»: el fondo, el agua y el vidrio.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.ui.component.LocalGlassEffectConfig
import com.cglabs.lifemusic.ui.component.isGlassSupported
import com.cglabs.lifemusic.ui.component.liquidGlass
import kotlin.math.roundToInt

/** El radio de las esquinas de la caratula, como parte de su lado. */
internal const val RADIO_GOTA = 0.085f

// ─── El fondo ──────────────────────────────────────────────────────────────

/** Los colores de la caratula, muy borrosos. Al cambiar de cancion, uno se funde con el otro. */
@Composable
fun FondoGota(estado: EstadoGota) {
    val actual = estado.fondo
    var visible by remember { mutableStateOf(actual) }
    var anterior by remember { mutableStateOf<PortadaGota?>(null) }
    val cruce = remember { Animatable(1f) }
    LaunchedEffect(actual) {
        if (actual === visible) return@LaunchedEffect
        anterior = visible
        visible = actual
        cruce.snapTo(0f)
        cruce.animateTo(1f, tween(1_100))
        anterior = null
    }
    val pincelA = rememberPincelDeFondo(anterior)
    val pincelB = rememberPincelDeFondo(visible)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind {
                pincelA?.invoke(this, 1f)
                pincelB?.invoke(this, if (pincelA == null) 1f else cruce.value)
            },
    )
}

@Composable
private fun rememberPincelDeFondo(p: PortadaGota?): (DrawScope.(Float) -> Unit)? = remember(p) {
    when {
        p == null -> null
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val shader = RuntimeShader(SHADER_FONDO)
            val paint = Paint().apply { this.shader = shader }
            var puesto = Size.Zero
            val pinta: DrawScope.(Float) -> Unit = { alfa ->
                if (puesto != size) {
                    puesto = size
                    shader.setInputShader("uFondo", PintorDeAgua.pincelDeFondo(p, size.width, size.height))
                    shader.setFloatUniform("uTam", size.width, size.height)
                }
                shader.setFloatUniform("uAlfa", alfa)
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint) }
            }
            pinta
        }
        else -> {
            val imagen = p.fondo.asImageBitmap()
            val pinta: DrawScope.(Float) -> Unit = { alfa ->
                drawImage(imagen, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alfa)
                drawRect(Brush.verticalGradient(0.30f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f)), alpha = alfa)
            }
            pinta
        }
    }
}

// ─── El agua ───────────────────────────────────────────────────────────────

/** Pinta la gota, la caratula y los aros. Va en la caja que ocupa todo el reproductor. */
@Composable
internal fun Modifier.agua(estado: EstadoGota): Modifier {
    val pintor = remember {
        if (!estado.sencillo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) PintorDeAgua() else null
    }
    val paint = remember { Paint() }
    var imagen by remember { mutableStateOf<Pair<PortadaGota, ImageBitmap>?>(null) }
    return drawBehind {
        estado.cuadro
        val portada = estado.portada ?: return@drawBehind
        val lado = estado.lado
        if (lado <= 0f) return@drawBehind
        val cx = estado.centro.x + estado.arrastre
        val cy = estado.centro.y
        val q = estado.q
        if (pintor != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pintor.entradas(portada, size.width, size.height)
            pintor.numeros(q, cx, cy, lado, lado * RADIO_GOTA, 1f)
            paint.shader = pintor.shader
            // Con aros o con la gota en el aire hace falta toda la parte de arriba; en reposo, solo la caratula.
            val amplio = !q.hay || q.aro[1] > 0.004f || q.aro[4] > 0.004f
            val arriba = if (amplio) 0f else (cy - lado * 0.92f).coerceAtLeast(0f)
            val abajo = if (amplio) minOf(size.height, cy + lado * 1.36f) else minOf(size.height, cy + lado * 0.92f)
            drawIntoCanvas { it.nativeCanvas.drawRect(0f, arriba, size.width, abajo, paint) }
        } else {
            val img = imagen?.takeIf { it.first === portada }?.second
                ?: portada.nitida.asImageBitmap().also { imagen = portada to it }
            aguaSencilla(q, img, Offset(cx, cy), lado)
        }
    }
}

/** Sin shader (antes de Android 13 o en gama baja): la misma coreografia, sin refraccion. */
private fun DrawScope.aguaSencilla(q: CuadroGota, img: ImageBitmap, c: Offset, lado: Float) {
    for (i in 0..1) {
        val r = q.aro[i * 3]
        val f = q.aro[i * 3 + 1]
        if (f < 0.02f) continue
        val forma = CaidaGota.suave(lado * 0.38f, lado * 0.85f, r)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f * f),
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2f, r * 2f),
            cornerRadius = CornerRadius(CaidaGota.mezcla(r, r * 0.45f, forma)),
            style = Stroke(1.4.dp.toPx()),
        )
    }
    fun imagenEn(x: Float, y: Float, mitad: Float, radio: Float, deCabeza: Boolean) {
        if (mitad < 1f) return
        val caja = RoundRect(x - mitad, y - mitad, x + mitad, y + mitad, CornerRadius(radio))
        val camino = Path().apply { addRoundRect(caja) }
        clipPath(camino) {
            rotate(if (deCabeza) 180f else 0f, Offset(x, y)) {
                drawImage(
                    img,
                    dstOffset = IntOffset((x - mitad).roundToInt(), (y - mitad).roundToInt()),
                    dstSize = IntSize((mitad * 2f).roundToInt(), (mitad * 2f).roundToInt()),
                    alpha = q.vida,
                )
            }
        }
        drawPath(camino, Color.White.copy(alpha = 0.28f * q.luz), style = Stroke(1.2.dp.toPx()))
    }
    if (q.hay) {
        val mitad = lado * 0.5f * q.esc
        imagenEn(c.x, c.y, mitad, CaidaGota.mezcla(mitad, lado * RADIO_GOTA, q.forma), q.foco < 0f)
    } else if (q.gota[2] > 0.5f) {
        imagenEn(c.x + q.gota[0], c.y + q.gota[1], q.gota[2], q.gota[2], true)
    }
}

// ─── El cristal ────────────────────────────────────────────────────────────

/**
 * El cristal liquido de la app, el mismo del mini reproductor y de la barra: [liquidGlass], con los ajustes de la
 * persona. Muestrea lo que se graba con layerBackdrop en ReproductorGota (el fondo y el agua), asi que el aro se dobla
 * de verdad al pasarle por debajo. Lo unico propio es el tinte: sobre el color de la caratula el material va claro y
 * casi transparente, en vez del 40 % del tema; si la persona eligio un color, manda el suyo.
 */
@Composable
internal fun Modifier.cristal(shape: CornerBasedShape = RoundedCornerShape(percent = 50)): Modifier {
    val config = LocalGlassEffectConfig.current
    if (!isGlassSupported()) return background(Color.White.copy(alpha = 0.12f), shape)
    val propio = remember(config) {
        if (config.surfaceTintColor.isSpecified) config else config.copy(surfaceTintColor = Color.White, surfaceOpacity = 0.10f)
    }
    return liquidGlass(config = propio, shape = shape)
}
