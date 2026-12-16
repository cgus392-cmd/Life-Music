/*
 * Life Music — el Mixed Editor dentro del reproductor «Gota».
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.player.gota

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.ui.player.tocadiscos.EstadoTocadiscos
import com.cglabs.lifemusic.ui.screens.mixed.VistaDeMezcla
import kotlinx.coroutines.delay

/** El verde del Mixed Editor, el mismo de los demas reproductores. */
internal val VERDE_MIX = Color(0xFF7CE495)

/**
 * 2.3.0 · Pedido de CG (15-12): al prender «Mezclar», Gota se iba y entraba el reproductor de Apple Music. Ahora la mezcla
 * vive aqui adentro: el tocadiscos ocupa el lugar de la caratula, las dos ondas el de los botones mientras dura el cambio,
 * y «MIX» queda en la fila de abajo.
 */
class MezclaGota(
    /** La sesion esta mezclando (boton «Mezclar»). */
    val activa: Boolean,
    val tocadiscos: EstadoTocadiscos?,
)

/**
 * Los botones, con el mismo alto de siempre para que nada brinque. Mientras se acerca y dura una mezcla se ven las dos
 * ondas; un toque devuelve los botones cinco segundos, como en los demas reproductores.
 */
@Composable
internal fun ControlesOMezcla(mezcla: MezclaGota, controles: @Composable () -> Unit) {
    var verControles by remember { mutableStateOf(false) }
    LaunchedEffect(verControles) {
        if (verControles) {
            delay(5_000)
            verControles = false
        }
    }
    val tocadiscos = mezcla.tocadiscos
    val conOndas = mezcla.activa && tocadiscos?.activo == true && !verControles
    Crossfade(conOndas, animationSpec = tween(260), label = "ondasGota") { ondas ->
        Box(Modifier.fillMaxWidth().height(ALTO_CONTROLES), contentAlignment = Alignment.Center) {
            if (ondas && tocadiscos != null) {
                VistaDeMezcla(
                    estado = tocadiscos,
                    colorSale = Color.White,
                    colorEntra = VERDE_MIX,
                    colorTexto = Color.White,
                    onTocar = { verControles = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                controles()
            }
        }
    }
}

/** El boton grande (88) y el aire de siempre, 30 arriba y 30 abajo. */
private val ALTO_CONTROLES = 148.dp
