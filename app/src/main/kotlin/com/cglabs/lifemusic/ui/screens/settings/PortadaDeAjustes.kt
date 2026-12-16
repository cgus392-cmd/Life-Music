package com.cglabs.lifemusic.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.DarkModeKey
import com.cglabs.lifemusic.utils.rememberEnumPreference

/*
 * 15-12 · Ajustes B, «La portada por grupos» (elegida por CG el 13-12; maqueta en
 * Brand/maquetas/2026-12-10-biblioteca/ajustes-b-*.png). Arriba la cuenta y el tema, que es lo que más se cambia;
 * debajo, grupos con nombre propio y sus partes a la vista. Todo con el esquema de Material You de la app.
 */

/** Cuántos botoncitos se ven antes del «+N». La maqueta enseña cinco. */
private const val PARTES_A_LA_VISTA = 5

private val ESQUINA_DE_LA_TARJETA = RoundedCornerShape(24.dp)

/** La cuenta y, debajo, el tema: Sistema, Claro u Oscuro, que se cambia ahí mismo. */
@Composable
internal fun TarjetaDeCuentaYTema(
    conSesion: Boolean,
    nombre: String,
    foto: String?,
    alAbrirLaCuenta: () -> Unit,
) {
    val (modo, alCambiarModo) = rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        shape = ESQUINA_DE_LA_TARJETA,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = alAbrirLaCuenta)
                .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FotoDeLaCuenta(conSesion, nombre, foto)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (conSesion) nombre else stringResource(R.string.login),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(if (conSesion) R.string.ajustes_cuenta_youtube else R.string.ajustes_sin_sesion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.ajustes_tema_corto),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(12.dp))
            val opciones = listOf(
                DarkMode.AUTO to R.string.ajustes_tema_sistema,
                DarkMode.OFF to R.string.ajustes_tema_claro,
                DarkMode.ON to R.string.ajustes_tema_oscuro,
            )
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                opciones.forEachIndexed { i, (valor, texto) ->
                    SegmentedButton(
                        selected = modo == valor,
                        onClick = { alCambiarModo(valor) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = opciones.size),
                        // Sin la palomita: con tres opciones cortas no cabría en un teléfono angosto.
                        icon = {},
                    ) { Text(stringResource(texto), maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun FotoDeLaCuenta(conSesion: Boolean, nombre: String, foto: String?) {
    val tamano = Modifier.size(48.dp).clip(CircleShape)
    when {
        conSesion && !foto.isNullOrBlank() -> AsyncImage(
            model = foto,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = tamano,
        )
        else -> Box(
            modifier = tamano.background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            val inicial = nombre.trim().firstOrNull()?.uppercaseChar()
            if (conSesion && inicial != null) {
                Text(
                    text = inicial.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Icon(
                    painterResource(R.drawable.login),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** El nombre de un grupo: «Cómo se ve», «Cómo suena»… */
@Composable
internal fun TituloDeGrupo(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(start = 12.dp, top = 24.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

/**
 * Una categoría con sus partes como botoncitos a la vista. Tocar la cabecera (o el «+N») abre la categoría con su
 * índice; tocar una parte va directo a ella.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoriaConPartes(
    titulo: String,
    detalle: String,
    icono: Int,
    secciones: List<SeccionDeAjustes>,
    resaltada: Boolean,
    alAbrir: () -> Unit,
    alElegirParte: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = ESQUINA_DE_LA_TARJETA,
        colors = CardDefaults.cardColors(
            containerColor = if (resaltada) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = alAbrir)
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icono),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        val aLaVista = secciones.take(PARTES_A_LA_VISTA)
        val quedan = secciones.size - aLaVista.size
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            aLaVista.forEach { s ->
                BotoncitoDeParte(stringResource(s.titulo)) { alElegirParte(s.clave) }
            }
            if (quedan > 0) {
                val verTodas = stringResource(R.string.ajustes_ver_todas, titulo)
                BotoncitoDeParte("+$quedan", descripcion = verTodas, alTocar = alAbrir)
            }
        }
    }
}

@Composable
private fun BotoncitoDeParte(texto: String, descripcion: String? = null, alTocar: () -> Unit) {
    SuggestionChip(
        onClick = alTocar,
        label = {
            Text(
                texto,
                modifier = if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier,
            )
        },
        shape = CircleShape,
        colors = SuggestionChipDefaults.suggestionChipColors(labelColor = MaterialTheme.colorScheme.onSurface),
    )
}

/** «7 partes de la app», «5 partes del sonido». */
@Composable
internal fun detalleDePartes(plural: Int, cuantas: Int): String = pluralStringResource(plural, cuantas, cuantas)
