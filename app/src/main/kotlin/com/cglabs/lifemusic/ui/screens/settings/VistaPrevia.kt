/*
 * Life Music — la vista previa de la personalizacion.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.screens.settings

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.PureBlackKey
import com.cglabs.lifemusic.ui.component.LocalAppBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.emptyBackdrop
import com.cglabs.lifemusic.ui.guia.LocalSinGuia
import com.cglabs.lifemusic.ui.component.expandedAnchor
import com.cglabs.lifemusic.ui.component.rememberBottomSheetState
import com.cglabs.lifemusic.ui.player.BottomSheetPlayer
import com.cglabs.lifemusic.utils.rememberPreference

/** Alto de la vista previa: deja a la vista buena parte de la lista de opciones debajo. */
private val ALTO_VISTA = 300.dp

/**
 * Vista previa en vivo (pedido de probadores y usuarios, 24-11; parte 1 el 30-11): arriba y fija, con el reproductor
 * de verdad en pequeno y a su lado las [opciones] que mas lo cambian. Lo demas de la lista tambien se ve aqui al tocarlo.
 *
 * En Ajustes el reproductor de la app no esta compuesto (MainActivity lo quita en las rutas «settings»), asi que este
 * no duplica nada. No se toca: los dedos y el «atras» no le llegan, y no cambia la barra de estado.
 *
 * El cristal no puede copiar el fondo de la app: la vista previa vive dentro de ese fondo y se copiaria a si misma sin
 * fin (S25, 30-11: cierre en el hilo de dibujo por desborde de pila). Gota trae su propio fondo y lo sigue usando.
 */
@Composable
fun VistaPreviaDelReproductor(
    navController: NavController,
    modifier: Modifier = Modifier,
    opciones: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(ALTO_VISTA),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PantallaEnPequeno(navController)
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            content = opciones,
        )
    }
}

/** Una opcion al lado de la vista previa: la elegida queda en una capsula, como el resto de los ajustes. */
@Composable
fun OpcionDeVistaPrevia(texto: String, elegida: Boolean, alElegir: () -> Unit) {
    val forma = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(forma)
            .then(if (elegida) Modifier.background(MaterialTheme.colorScheme.secondaryContainer, forma) else Modifier)
            .clickable(onClick = alElegir)
            .semantics { selected = elegida }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = texto,
            fontSize = 13.sp,
            fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Normal,
            color = if (elegida) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** El telefono en pequeno: el reproductor se compone a tamano de pantalla y se encoge, asi se ve igual que el de verdad. */
@Composable
private fun PantallaEnPequeno(navController: NavController) {
    val densidad = LocalDensity.current
    val ventana = LocalWindowInfo.current.containerSize
    val altoPantalla = ventana.height.coerceAtLeast(1)
    val anchoPantalla = ventana.width.coerceAtLeast(1)
    val ancho = ALTO_VISTA * (anchoPantalla.toFloat() / altoPantalla)
    val forma = RoundedCornerShape(20.dp)
    val descripcion = stringResource(R.string.vista_previa_reproductor)

    Box(
        modifier = Modifier
            .width(ancho)
            .height(ALTO_VISTA)
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma)
            .clearAndSetSemantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        val cancion = LocalPlayerConnection.current?.mediaMetadata?.collectAsState()?.value
        if (cancion == null) {
            Text(
                text = stringResource(R.string.vista_previa_sin_cancion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp),
            )
        } else {
            SinAtras {
                val estado = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    expandedBound = with(densidad) { altoPantalla.toDp() },
                    collapsedBound = 64.dp,
                    initialAnchor = expandedAnchor,
                )
                val negroPuro by rememberPreference(PureBlackKey, defaultValue = false)
                val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Box(
                    Modifier.layout { medible, _ ->
                        val escala = ALTO_VISTA.toPx() / altoPantalla
                        val pantalla = medible.measure(Constraints.fixed(anchoPantalla, altoPantalla))
                        layout((anchoPantalla * escala).toInt(), ALTO_VISTA.roundToPx()) {
                            pantalla.placeWithLayer(0, 0) {
                                scaleX = escala
                                scaleY = escala
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                        }
                    }
                ) {
                    BottomSheetPlayer(
                        state = estado,
                        navController = navController,
                        pureBlack = negroPuro && oscuro,
                        vistaPrevia = true,
                    )
                }
            }
            // Encima de todo: se mira, no se toca.
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
            )
        }
    }
}

/**
 * El «atras» del telefono es de Ajustes: el reproductor en pequeno no lo atiende aunque este abierto. Y su cristal no
 * muestrea el fondo de la app, que lo contiene (ver arriba).
 */
@Composable
private fun SinAtras(contenido: @Composable () -> Unit) {
    val ciclo = LocalLifecycleOwner.current
    val sordo = remember(ciclo) {
        object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = ciclo.lifecycle
        }
    }
    CompositionLocalProvider(
        LocalOnBackPressedDispatcherOwner provides sordo,
        LocalAppBackdrop provides emptyBackdrop(),
        // Sus avisos de «Nuevo en Life Music» saldrian encima de Ajustes: son del reproductor de verdad.
        LocalSinGuia provides true,
        content = contenido,
    )
}
