/*
 * Life Music — la vista previa de la personalizacion.
 * Copyright (C) 2026 CG LABS. GPL-3.0, como el resto del proyecto.
 */
package com.cglabs.lifemusic.ui.screens.settings

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.FloatingToolbarBottomPadding
import com.cglabs.lifemusic.constants.FloatingToolbarHorizontalPadding
import com.cglabs.lifemusic.constants.ListenTogetherInTopBarKey
import com.cglabs.lifemusic.constants.MiniPlayerBottomSpacing
import com.cglabs.lifemusic.constants.MiniPlayerHeight
import com.cglabs.lifemusic.constants.NavigationBarHeight
import com.cglabs.lifemusic.constants.PureBlackKey
import com.cglabs.lifemusic.constants.UseFloatingNavBarKey
import com.cglabs.lifemusic.constants.UseNewMiniPlayerDesignKey
import com.cglabs.lifemusic.ui.component.AppFloatingNavBar
import com.cglabs.lifemusic.ui.component.FloatingNavigationToolbar
import com.cglabs.lifemusic.ui.component.collapsedAnchor
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.layerBackdrop
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.cglabs.lifemusic.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.cglabs.lifemusic.ui.component.LocalAppBackdrop
import com.cglabs.lifemusic.ui.component.LocalSinAtras
import com.cglabs.lifemusic.ui.component.backdrop.backdrops.emptyBackdrop
import com.cglabs.lifemusic.ui.guia.LocalSinGuia
import com.cglabs.lifemusic.ui.component.expandedAnchor
import com.cglabs.lifemusic.ui.component.rememberBottomSheetState
import com.cglabs.lifemusic.ui.component.TituloDeInicio
import com.cglabs.lifemusic.ui.player.BottomSheetPlayer
import com.cglabs.lifemusic.ui.screens.HomeScreen
import com.cglabs.lifemusic.clip.actividad
import com.cglabs.lifemusic.ui.screens.Screens
import com.cglabs.lifemusic.ui.screens.ambient.AmbientModeScreen
import com.cglabs.lifemusic.viewmodels.HomeViewModel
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
    /** Parte 4: con la letra abierta (Letras) o cerrada, para ver la linea de Life Line. */
    letraAbierta: Boolean? = null,
    opciones: @Composable ColumnScope.() -> Unit,
) {
    val cancion = LocalPlayerConnection.current?.mediaMetadata?.collectAsState()?.value
    FilaDeVistaPrevia(modifier, opciones) {
        PantallaEnPequeno(
            descripcion = stringResource(R.string.vista_previa_reproductor),
            vacia = if (cancion == null) stringResource(R.string.vista_previa_sin_cancion) else null,
        ) { altoPantalla ->
            val densidad = LocalDensity.current
            val estado = rememberBottomSheetState(
                dismissedBound = 0.dp,
                expandedBound = with(densidad) { altoPantalla.toDp() },
                collapsedBound = 64.dp,
                initialAnchor = expandedAnchor,
            )
            val negroPuro by rememberPreference(PureBlackKey, defaultValue = false)
            val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
            BottomSheetPlayer(
                state = estado,
                navController = navController,
                pureBlack = negroPuro && oscuro,
                vistaPrevia = true,
                letraAbierta = letraAbierta,
            )
        }
    }
}

/**
 * Parte 2 (30-11): el Inicio de verdad en pequeno, con el saludo de arriba, para ver el tema y los colores sin salir.
 * Usa el mismo HomeViewModel del Inicio que quedo atras (asi no vuelve a pedir nada a internet); si Inicio no esta en
 * la pila, crea uno.
 *
 * Parte 3: abajo lleva el mini reproductor y la barra de navegacion de verdad, como los pone MainActivity (que en Ajustes
 * no los compone). Su cristal muestrea el Inicio en pequeno, grabado aparte, nunca el fondo de la app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaPreviaDeInicio(
    navController: NavController,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    opciones: @Composable ColumnScope.() -> Unit,
) {
    FilaDeVistaPrevia(modifier, opciones) {
        PantallaEnPequeno(descripcion = stringResource(R.string.vista_previa_inicio), vacia = null) { altoPantalla ->
            // 15-12 · El Inicio usa el modelo de la actividad; aquí el mismo, para no cargarlo otra vez.
            val actividad = LocalContext.current.actividad() as? ComponentActivity
            val modelo: HomeViewModel = if (actividad != null) hiltViewModel(actividad) else hiltViewModel()
            val fondo = rememberLayerBackdrop()
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().layerBackdrop(fondo).background(MaterialTheme.colorScheme.background)) {
                    HomeScreen(navController = navController, snackbarHostState = snackbarHostState, viewModel = modelo)
                    TopAppBar(
                        title = { TituloDeInicio(recogido = 0f) },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
                    )
                }
                CompositionLocalProvider(LocalAppBackdrop provides fondo) {
                    AbajoDeLaApp(navController, altoPantalla)
                }
            }
        }
    }
}

/** El mini reproductor y la barra de navegacion, con las mismas medidas que MainActivity, y la pestana Inicio elegida. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AbajoDeLaApp(navController: NavController, altoPantalla: Int) {
    val densidad = LocalDensity.current
    val abajo = with(densidad) { WindowInsets.systemBars.getBottom(densidad).toDp() }
    val flotante by rememberPreference(UseFloatingNavBarKey, defaultValue = false)
    val miniNuevo by rememberPreference(UseNewMiniPlayerDesignKey, defaultValue = true)
    val juntosArriba by rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
    val negroPuroElegido by rememberPreference(PureBlackKey, defaultValue = false)
    val negroPuro = negroPuroElegido && MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pestanas = remember(juntosArriba) {
        if (juntosArriba) Screens.MainScreens.filter { it != Screens.ListenTogether } else Screens.MainScreens
    }
    val conCancion = LocalPlayerConnection.current?.mediaMetadata?.collectAsState()?.value != null
    val estado = rememberBottomSheetState(
        dismissedBound = 0.dp,
        expandedBound = with(densidad) { altoPantalla.toDp() },
        collapsedBound = if (flotante) 0.dp else
            abajo + NavigationBarHeight + FloatingToolbarBottomPadding + (if (miniNuevo) MiniPlayerBottomSpacing else 0.dp) + MiniPlayerHeight,
        initialAnchor = collapsedAnchor,
    )
    Box(Modifier.fillMaxSize()) {
        if (conCancion) {
            BottomSheetPlayer(state = estado, navController = navController, pureBlack = negroPuro, vistaPrevia = true)
        }
        if (flotante) {
            AppFloatingNavBar(
                navigationItems = pestanas,
                currentRoute = Screens.Home.route,
                onItemClick = { _, _ -> },
                scrollConnection = rememberFloatingTabBarScrollConnection(),
                pureBlack = negroPuro,
                showPlayerAccessory = conCancion,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = abajo + 8.dp),
            )
        } else {
            Box(Modifier.align(Alignment.BottomCenter).height(abajo + FloatingToolbarBottomPadding + NavigationBarHeight)) {
                FloatingNavigationToolbar(
                    items = pestanas,
                    pureBlack = negroPuro,
                    onShuffleClick = {},
                    shuffleIconRes = R.drawable.shuffle,
                    shuffleContentDescription = stringResource(R.string.shuffle),
                    onMusicRecognitionClick = {},
                    musicRecognitionContentDescription = stringResource(R.string.recognition),
                    onAiHubClick = {},
                    aiHubIconRes = R.drawable.sparks,
                    aiHubContentDescription = stringResource(R.string.ai_lyrics_translation),
                    isSelected = { it.route == Screens.Home.route },
                    onItemClick = { _, _ -> },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = FloatingToolbarHorizontalPadding,
                            end = FloatingToolbarHorizontalPadding,
                            bottom = abajo + FloatingToolbarBottomPadding,
                        )
                        .height(NavigationBarHeight),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(abajo)
                    .background(if (negroPuro) Color.Black else MaterialTheme.colorScheme.surfaceContainer)
            )
        }
    }
}

/** Un rotulo pequeno sobre un grupo de opciones, cuando al lado de la vista previa van dos grupos. */
@Composable
fun EncabezadoDeOpciones(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 2.dp),
    )
}

/**
 * Parte 4 (30-11): el modo ambiente de verdad, con el telefono acostado como se ve al usarlo, y debajo las opciones en
 * dos columnas. Las teclas de volumen mueven su indicador, como en la pantalla de verdad.
 */
@Composable
fun VistaPreviaDelAmbiente(
    navController: NavController,
    modifier: Modifier = Modifier,
    opciones: @Composable RowScope.() -> Unit,
) {
    val cancion = LocalPlayerConnection.current?.mediaMetadata?.collectAsState()?.value
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val anchoMarco = maxWidth
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PantallaEnPequeno(
                descripcion = stringResource(R.string.vista_previa_ambiente),
                vacia = if (cancion == null) stringResource(R.string.vista_previa_sin_cancion) else null,
                horizontal = true,
                anchoMarco = anchoMarco,
            ) {
                AmbientModeScreen(navController = navController, vistaPrevia = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = opciones)
        }
    }
}

/** El telefono a la izquierda y las opciones a la derecha, a la misma altura. */
@Composable
private fun FilaDeVistaPrevia(
    modifier: Modifier,
    opciones: @Composable ColumnScope.() -> Unit,
    pantalla: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(ALTO_VISTA),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pantalla()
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

/**
 * El telefono en pequeno: [contenido] se compone a tamano de pantalla (recibe su alto en px) y se encoge, asi se ve
 * igual que el de verdad. Con [vacia] muestra ese texto en lugar del contenido. [horizontal]: acostado, del ancho
 * [anchoMarco]; si no, de pie y del alto de la vista previa.
 */
@Composable
private fun PantallaEnPequeno(
    descripcion: String,
    vacia: String?,
    horizontal: Boolean = false,
    anchoMarco: Dp? = null,
    contenido: @Composable (altoPantalla: Int) -> Unit,
) {
    val ventana = LocalWindowInfo.current.containerSize
    val corto = minOf(ventana.width, ventana.height).coerceAtLeast(1)
    val largo = maxOf(ventana.width, ventana.height).coerceAtLeast(1)
    val anchoPantalla = if (horizontal) largo else corto
    val altoPantalla = if (horizontal) corto else largo
    val ancho = anchoMarco ?: (ALTO_VISTA * (anchoPantalla.toFloat() / altoPantalla))
    val alto = if (anchoMarco != null) anchoMarco * (altoPantalla.toFloat() / anchoPantalla) else ALTO_VISTA
    val forma = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .width(ancho)
            .height(alto)
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma)
            .clearAndSetSemantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        if (vacia != null) {
            Text(
                text = vacia,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp),
            )
        } else {
            SinAtras {
                Box(
                    Modifier.layout { medible, _ ->
                        val escala = alto.toPx() / altoPantalla
                        val pantalla = medible.measure(Constraints.fixed(anchoPantalla, altoPantalla))
                        layout((anchoPantalla * escala).toInt(), alto.roundToPx()) {
                            pantalla.placeWithLayer(0, 0) {
                                scaleX = escala
                                scaleY = escala
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                        }
                    }
                ) { contenido(altoPantalla) }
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
 * El «atras» del telefono es de Ajustes: lo de adentro no lo atiende aunque este abierto. Y su cristal no muestrea el
 * fondo de la app, que lo contiene (ver arriba).
 */
@Composable
private fun SinAtras(contenido: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalSinAtras provides true,
        LocalAppBackdrop provides emptyBackdrop(),
        // Sus avisos de «Nuevo en Life Music» saldrian encima de Ajustes: son de la pantalla de verdad.
        LocalSinGuia provides true,
        content = contenido,
    )
}
