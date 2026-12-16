package com.cglabs.lifemusic.ui.component

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.R

/**
 * 2.3.0 · El aro de tu pulso del año (maqueta de la tanda 2, propuesta A).
 *
 * Reglas de la maqueta:
 * - sale todo diciembre cuando el pulso del año está listo (CG, 14-12: ya no se va al verlo);
 * - se dibuja cada vez que se abre la app, en 650 ms, y se queda quieto: no gira, no respira, no titila;
 * - con «reducir movimiento» (animaciones en 0) aparece ya dibujado.
 *
 * El color es el `primary` de Material You de la app, no el coral fijo de la maqueta (regla de CG del 13-12).
 */
@Composable
fun rememberAvanceDelAro(listo: Boolean): Float {
    val contexto = LocalContext.current
    val reducir = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val avance = remember { Animatable(0f) }
    LaunchedEffect(listo) {
        when {
            !listo -> avance.snapTo(0f)
            reducir -> avance.snapTo(1f)
            else -> {
                // Un respiro para que la app termine de abrir y el dibujo se alcance a ver.
                kotlinx.coroutines.delay(450)
                avance.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
            }
        }
    }
    return avance.value
}

/**
 * Dibuja el borde de la foto de la cuenta. Sin pulso es el borde fino de siempre ([colorBase]); con pulso, encima,
 * el aro de [colorPulso] que se completa según [avance] (0 a 1), empezando arriba y en el sentido del reloj.
 */
fun Modifier.aroDelPulso(avance: Float, colorBase: Color, colorPulso: Color): Modifier = drawWithContent {
    drawContent()
    val fino = 2.dp.toPx()
    drawCircle(colorBase, radius = size.minDimension / 2f - fino / 2f, style = Stroke(fino))
    if (avance > 0f) {
        val grueso = 3.dp.toPx()
        drawArc(
            color = colorPulso,
            startAngle = -90f,
            sweepAngle = 360f * avance.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(grueso / 2f, grueso / 2f),
            size = Size(size.width - grueso, size.height - grueso),
            style = Stroke(width = grueso, cap = StrokeCap.Round),
        )
    }
}

/**
 * La tarjeta «Tu pulso de [anio] está listo» que va dentro del menú de la cuenta mientras el aro está puesto.
 * «Ver mi pulso» abre el pulso; «Ahora no» solo cierra el menú. La tarjeta sale todo diciembre, como el aro.
 */
@Composable
fun TarjetaDelPulso(
    anio: Int,
    alVer: () -> Unit,
    alAhoraNo: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_stat_lifemusic),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        stringResource(R.string.pulso_listo_titulo, anio),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(R.string.pulso_listo_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = alVer, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.pulso_ver))
                }
                TextButton(onClick = alAhoraNo) {
                    Text(stringResource(R.string.pulso_ahora_no))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(14.dp)
                        .aroDelPulso(
                            avance = 1f,
                            colorBase = Color.Transparent,
                            colorPulso = MaterialTheme.colorScheme.primary,
                        ),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.pulso_aro_porque),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Para el lector de pantalla: el botón de la cuenta dice si el pulso está listo. */
@Composable
fun descripcionDeLaCuenta(listo: Boolean, anio: Int): String =
    if (listo) stringResource(R.string.cuenta_pulso_listo, anio) else stringResource(R.string.account)
