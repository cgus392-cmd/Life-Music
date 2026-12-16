package com.cglabs.lifemusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.cglabs.lifemusic.R

/**
 * 2.3.0 · Un solo menú de la cuenta (maqueta de la tanda 2, propuesta A, elegida el 13-12).
 *
 * Antes eran dos pasos: el menú de la foto y, al tocar Ajustes, una hoja vieja en inglés. Ahora es uno solo, en
 * español y con los colores de Material You de la app:
 * - la cuenta arriba (abre Ajustes → Cuenta, o el inicio de sesión si no hay sesión);
 * - [tarjetaDelPulso], la tarjeta «Tu pulso del año está listo» cuando toca (el aro);
 * - Tu actividad, Bandas o Escuchar juntos, Estudio, Traducción de letras con IA y Ajustes, que va directo;
 * - al pie, la versión, Privacidad y Términos.
 *
 * Los interruptores «Usar la cuenta para explorar» y «Sincronizar con YouTube Music» de la hoja vieja siguen en
 * Ajustes → Cuenta (`AccountSettingsScreen`).
 */
@Composable
fun MenuDeLaCuenta(
    abierto: Boolean,
    alCerrar: () -> Unit,
    conSesion: Boolean,
    nombreCuenta: String?,
    fotoCuenta: String?,
    version: String,
    mostrarHistorial: Boolean,
    mostrarJuntos: Boolean,
    mostrarEstudio: Boolean,
    mostrarBandas: Boolean,
    alCuenta: () -> Unit,
    alHistorial: () -> Unit,
    alEstadisticas: () -> Unit,
    alJuntos: () -> Unit,
    alEstudio: () -> Unit,
    alBandas: () -> Unit,
    alTraduccion: () -> Unit,
    alAjustes: () -> Unit,
    alPrivacidad: () -> Unit,
    alTerminos: () -> Unit,
    tarjetaDelPulso: (@Composable () -> Unit)? = null,
) {
    var actividadAbierta by remember(abierto) { mutableStateOf(false) }
    DropdownMenu(
        expanded = abierto,
        onDismissRequest = alCerrar,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.width(304.dp),
    ) {
        CabeceraDeCuenta(
            conSesion = conSesion,
            nombre = nombreCuenta,
            foto = fotoCuenta,
            alTocar = { alCerrar(); alCuenta() },
        )
        if (tarjetaDelPulso != null) {
            Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { tarjetaDelPulso() }
        }
        Spacer(Modifier.size(4.dp))

        OpcionDeCuenta(
            icono = R.drawable.stats,
            titulo = stringResource(R.string.menu_foto_actividad),
            detalle = stringResource(if (mostrarHistorial) R.string.menu_foto_actividad_desc else R.string.stats),
            giro = if (actividadAbierta) 90f else 0f,
        ) {
            if (mostrarHistorial) actividadAbierta = !actividadAbierta else { alCerrar(); alEstadisticas() }
        }
        if (actividadAbierta) {
            SubopcionDeCuenta(R.drawable.music_history, stringResource(R.string.history)) { alCerrar(); alHistorial() }
            SubopcionDeCuenta(R.drawable.stats, stringResource(R.string.stats)) { alCerrar(); alEstadisticas() }
        }
        // Bandas toma el lugar de Escuchar juntos cuando está prendida (maqueta del 28-10).
        if (mostrarBandas) {
            OpcionDeCuenta(
                icono = R.drawable.bandas_acorde,
                titulo = stringResource(R.string.bandas_titulo),
                detalle = stringResource(R.string.bandas_menu_desc),
                etiqueta = stringResource(R.string.estudio_nuevo),
            ) { alCerrar(); alBandas() }
        } else if (mostrarJuntos) {
            OpcionDeCuenta(
                icono = R.drawable.group_outlined,
                titulo = stringResource(R.string.menu_foto_juntos),
                detalle = stringResource(R.string.menu_foto_juntos_desc),
            ) { alCerrar(); alJuntos() }
        }
        if (mostrarEstudio) {
            OpcionDeCuenta(
                icono = R.drawable.estudio_deslizadores,
                titulo = stringResource(R.string.estudio_titulo),
                detalle = stringResource(R.string.estudio_menu_desc),
                etiqueta = stringResource(R.string.estudio_nuevo),
            ) { alCerrar(); alEstudio() }
        }
        OpcionDeCuenta(
            icono = R.drawable.translate,
            titulo = stringResource(R.string.ai_lyrics_translation),
            detalle = stringResource(R.string.menu_traduccion_desc),
        ) { alCerrar(); alTraduccion() }
        OpcionDeCuenta(
            icono = R.drawable.settings,
            titulo = stringResource(R.string.settings),
            detalle = stringResource(R.string.menu_ajustes_desc),
        ) { alCerrar(); alAjustes() }

        PieDeCuenta(
            version = version,
            alPrivacidad = { alCerrar(); alPrivacidad() },
            alTerminos = { alCerrar(); alTerminos() },
        )
    }
}

@Composable
private fun CabeceraDeCuenta(
    conSesion: Boolean,
    nombre: String?,
    foto: String?,
    alTocar: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = alTocar)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (conSesion && !foto.isNullOrBlank()) {
            AsyncImage(
                model = foto,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(CircleShape),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Icon(
                    painter = painterResource(R.drawable.person),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(
                text = if (conSesion && !nombre.isNullOrBlank()) nombre else stringResource(R.string.menu_cuenta_sin_sesion),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(if (conSesion) R.string.menu_cuenta_youtube else R.string.menu_cuenta_iniciar),
                style = MaterialTheme.typography.bodySmall,
                color = if (conSesion) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OpcionDeCuenta(
    icono: Int,
    titulo: String,
    detalle: String?,
    giro: Float = 0f,
    etiqueta: String? = null,
    alTocar: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column(Modifier.padding(start = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        titulo,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (etiqueta != null) {
                        Text(
                            etiqueta,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                if (detalle != null) {
                    Text(
                        detalle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        leadingIcon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Icon(
                    painterResource(icono),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        },
        trailingIcon = {
            Icon(
                painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp).rotate(giro),
            )
        },
        onClick = alTocar,
        modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(18.dp)),
        contentPadding = PaddingValues(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
    )
}

@Composable
private fun SubopcionDeCuenta(icono: Int, titulo: String, alTocar: () -> Unit) {
    DropdownMenuItem(
        text = { Text(titulo, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = {
            Icon(
                painterResource(icono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
        onClick = alTocar,
        modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(14.dp)),
        contentPadding = PaddingValues(start = 64.dp, end = 10.dp),
    )
}

@Composable
private fun PieDeCuenta(version: String, alPrivacidad: () -> Unit, alTerminos: () -> Unit) {
    // La versión va en su propia línea: con nombres de prueba largos («2.3.0-prueba.2») «Términos» se partía.
    val estilo = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        "Life Music $version",
        style = estilo,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 16.dp, end = 16.dp),
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    ) {
        Text(
            stringResource(R.string.menu_privacidad),
            style = estilo,
            color = color,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = alPrivacidad).padding(8.dp),
        )
        Text(
            stringResource(R.string.menu_terminos),
            style = estilo,
            color = color,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = alTerminos).padding(8.dp),
        )
    }
}
