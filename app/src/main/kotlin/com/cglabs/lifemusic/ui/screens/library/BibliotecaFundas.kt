package com.cglabs.lifemusic.ui.screens.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.ui.component.AutoPlaylistButton

/**
 * El interruptor «Tu biblioteca | Spotify», portado de `LibrarySourceTabs` de Echo:
 * una pastilla de 44 dp con un indicador que se corre junto con el dedo.
 *
 * [fraccion] va de 0 (Tu biblioteca) a 1 (Spotify). Se lee del pager
 * (`currentPage + currentPageOffsetFraction`), así el indicador acompaña el gesto
 * en vez de saltar al soltar.
 */
@Composable
fun InterruptorBiblioteca(
    fraccion: Float,
    onCambio: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val avance = fraccion.coerceIn(0f, 1f)
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
            .height(44.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val mitad = maxWidth / 2
            Box(
                modifier = Modifier
                    .offset(x = mitad * avance)
                    .width(mitad)
                    .fillMaxHeight()
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                LadoInterruptor(
                    texto = stringResource(R.string.biblioteca_tu_biblioteca),
                    icono = R.drawable.library_music,
                    cuanto = 1f - avance,
                    onClick = { onCambio(false) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                LadoInterruptor(
                    texto = stringResource(R.string.biblioteca_spotify),
                    icono = R.drawable.ic_spotify,
                    cuanto = avance,
                    onClick = { onCambio(true) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun LadoInterruptor(
    texto: String,
    icono: Int,
    cuanto: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val elegido = cuanto > 0.5f
    val tinta = lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.onPrimaryContainer,
        cuanto.coerceIn(0f, 1f),
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(painter = painterResource(icono), contentDescription = null, tint = tinta, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (elegido) FontWeight.SemiBold else FontWeight.Medium,
                color = tinta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TarjetaConectarSpotify(
    onConectar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_spotify),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.spotify_live_library),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.spotify_live_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onConectar,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    text = stringResource(R.string.spotify_connect_account),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onConectar)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.cached),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.spotify_already_connected_refresh),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
fun BibliotecaFundas(
    mostrarMeGusta: Boolean,
    mostrarDescargadas: Boolean,
    mostrarExportadas: Boolean,
    mostrarCache: Boolean,
    mostrarTop: Boolean,
    top: String,
    onAbrir: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fundas = buildList {
        if (mostrarMeGusta) {
            add(Funda(stringResource(R.string.liked), R.drawable.favorite, "auto_playlist/liked"))
        }
        if (mostrarDescargadas) {
            add(Funda(stringResource(R.string.offline), R.drawable.offline, "auto_playlist/downloaded"))
        }
        if (mostrarExportadas) {
            add(Funda(stringResource(R.string.action_exported), R.drawable.download, "auto_playlist/exported"))
        }
        if (mostrarCache) {
            add(Funda(stringResource(R.string.cached_playlist), R.drawable.cached, "cache_playlist/cached"))
        }
        if (mostrarTop) {
            add(Funda(stringResource(R.string.my_top) + " $top", R.drawable.trending_up, "top_playlist/$top"))
        }
        add(Funda(stringResource(R.string.filter_local), R.drawable.snippet_folder, "local_songs"))
    }
    FlowRow(
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        fundas.forEach { funda ->
            // La píldora es la de siempre (AutoPlaylistButton), no una copia.
            AutoPlaylistButton(
                title = funda.titulo,
                icon = funda.icono,
                iconTint = MaterialTheme.colorScheme.onSurface,
                onClick = { onAbrir(funda.ruta) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private data class Funda(
    val titulo: String,
    val icono: Int,
    val ruta: String,
)
