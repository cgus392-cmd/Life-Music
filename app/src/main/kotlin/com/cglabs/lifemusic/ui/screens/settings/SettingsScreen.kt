

package com.cglabs.lifemusic.ui.screens.settings

import com.cglabs.lifemusic.R
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerAwareWindowInsets
import com.cglabs.lifemusic.constants.AccountNameKey
import com.cglabs.lifemusic.constants.InnerTubeCookieKey
import com.cglabs.lifemusic.ui.component.IconButton
import com.cglabs.lifemusic.ui.component.Material3SettingsGroup
import com.cglabs.lifemusic.ui.component.Material3SettingsItem
import com.cglabs.lifemusic.ui.screens.Screens
import com.cglabs.lifemusic.ui.utils.backToMain
import com.cglabs.lifemusic.appcore.updater.getUpdateAvailableState
import com.cglabs.lifemusic.utils.rememberPreference
import com.music.innertube.utils.parseCookieString

/** Una entrada de la portada: lo que se busca (título y detalle) y cómo se dibuja. */
private class EntradaDeAjustes(val titulo: String, val detalle: String, val item: Material3SettingsItem) {
    fun coincide(busqueda: String) = titulo.lowercase().contains(busqueda) || detalle.lowercase().contains(busqueda)
}

/**
 * 15-12 · Ajustes B, «La portada por grupos» (ver PortadaDeAjustes.kt). Sin búsqueda: la cuenta con el tema, y los
 * grupos «Cómo se ve», «Cómo suena», «Lo que escuchas», «Tu teléfono» y «La app». Con búsqueda: la lista de siempre,
 * con las categorías y las partes de adentro que coinciden.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    highlightKey: String? = null,
    nombreDeLaCuenta: String? = null,
    fotoDeLaCuenta: String? = null,
) {
    val context = LocalContext.current
    val isUpdateAvailable = getUpdateAvailableState(context) && com.cglabs.lifemusic.appcore.updater.getAutoUpdateCheckSetting(context)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchLower = searchQuery.trim().lowercase()

    val (innerTubeCookie, _) = rememberPreference(InnerTubeCookieKey, "")
    val (nombreGuardado, _) = rememberPreference(AccountNameKey, "")
    val conSesion = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
    // El HomeViewModel empieza en «Guest» hasta que trae la cuenta; mientras tanto vale el nombre guardado.
    val nombre = nombreDeLaCuenta?.takeIf { it.isNotBlank() && it != "Guest" } ?: nombreGuardado

    val accountText = stringResource(R.string.account)
    val appearanceText = stringResource(R.string.appearance)
    val playerText = stringResource(R.string.player_and_audio)
    val listenTogetherText = stringResource(R.string.listen_together)
    val contentText = stringResource(R.string.content)
    val aiLyricsText = stringResource(R.string.ai_lyrics_translation)
    val privacyText = stringResource(R.string.privacy)
    val storageText = stringResource(R.string.storage)
    val backupText = stringResource(R.string.backup_restore)
    val systemUpdateText = stringResource(R.string.system_update)
    val aboutText = stringResource(R.string.about)
    val enlacesText = stringResource(R.string.ajustes_enlaces)

    val accountDesc = stringResource(R.string.setting_desc_account)
    val appearanceDesc = stringResource(R.string.setting_desc_appearance)
    val playerDesc = stringResource(R.string.setting_desc_player)
    val listenTogetherDesc = stringResource(R.string.setting_desc_listen_together)
    val contentDesc = stringResource(R.string.setting_desc_content)
    val aiLyricsDesc = stringResource(R.string.setting_desc_ai)
    val privacyDesc = stringResource(R.string.setting_desc_privacy)
    val storageDesc = stringResource(R.string.setting_desc_storage)
    val backupDesc = stringResource(R.string.setting_desc_backup)
    val systemUpdateDesc = stringResource(R.string.setting_desc_update)
    val aboutDesc = stringResource(R.string.setting_desc_about)
    val enlacesDesc = stringResource(R.string.ajustes_enlaces_desc)
    val errorEnlaces = stringResource(R.string.ajustes_enlaces_error)

    @Composable
    fun entrada(titulo: String, detalle: String, item: @Composable (Boolean) -> Material3SettingsItem) =
        EntradaDeAjustes(titulo, detalle, item(highlightKey == titulo))

    val cuenta = entrada(accountText, accountDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.account),
            title = { Text(accountText) },
            description = { Text(accountDesc) },
            onClick = { navController.navigate("settings/account") },
        )
    }
    val apariencia = entrada(appearanceText, appearanceDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.palette),
            title = { Text(appearanceText) },
            description = { Text(appearanceDesc) },
            onClick = { navController.navigate("settings/appearance") },
        )
    }
    val reproductor = entrada(playerText, playerDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.graphic_eq),
            title = { Text(playerText) },
            description = { Text(playerDesc) },
            onClick = { navController.navigate("settings/player") },
        )
    }
    val contenido = entrada(contentText, contentDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.language),
            title = { Text(contentText) },
            description = { Text(contentDesc) },
            onClick = { navController.navigate("settings/content") },
        )
    }
    val traduccion = entrada(aiLyricsText, aiLyricsDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            customIcon = {
                Text(
                    text = "Ai",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (it) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                )
            },
            title = { Text(aiLyricsText) },
            description = { Text(aiLyricsDesc) },
            onClick = { navController.navigate("settings/ai") },
        )
    }
    val juntos = entrada(listenTogetherText, listenTogetherDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.group),
            title = { Text(listenTogetherText) },
            description = { Text(listenTogetherDesc) },
            onClick = { navController.navigate(Screens.ListenTogether.route) },
        )
    }
    val privacidad = entrada(privacyText, privacyDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.security),
            title = { Text(privacyText) },
            description = { Text(privacyDesc) },
            onClick = { navController.navigate("settings/privacy") },
        )
    }
    val almacenamiento = entrada(storageText, storageDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.storage),
            title = { Text(storageText) },
            description = { Text(storageDesc) },
            onClick = { navController.navigate("settings/storage") },
        )
    }
    val copias = entrada(backupText, backupDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.restore),
            title = { Text(backupText) },
            description = { Text(backupDesc) },
            onClick = { navController.navigate("settings/backup_restore") },
        )
    }
    val enlaces = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        entrada(enlacesText, enlacesDesc) {
            Material3SettingsItem(
                isHighlighted = it,
                icon = painterResource(R.drawable.link),
                title = { Text(enlacesText) },
                description = { Text(enlacesDesc) },
                onClick = { abrirEnlacesCompatibles(context, errorEnlaces) },
            )
        }
    } else null
    val actualizacion = entrada(systemUpdateText, systemUpdateDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(if (isUpdateAvailable) R.drawable.ic_launcher_nobg else R.drawable.update),
            title = { Text(systemUpdateText) },
            description = if (isUpdateAvailable) {
                { Text(stringResource(R.string.update_available), color = MaterialTheme.colorScheme.error) }
            } else {
                { Text(systemUpdateDesc) }
            },
            onClick = { navController.navigate("settings/update") },
        )
    }
    val acercaDe = entrada(aboutText, aboutDesc) {
        Material3SettingsItem(
            isHighlighted = it,
            icon = painterResource(R.drawable.info),
            title = { Text(aboutText) },
            description = { Text(aboutDesc) },
            onClick = { navController.navigate("settings/about") },
        )
    }

    val scrollState = rememberScrollState()
    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )
        Text(
            text = stringResource(R.string.settings),
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 16.dp)
        )

        // Arriba siempre, también al buscar: así el buscador no salta al escribir.
        TarjetaDeCuentaYTema(
            conSesion = conSesion,
            nombre = nombre,
            foto = fotoDeLaCuenta,
            alAbrirLaCuenta = { navController.navigate("settings/account") },
        )

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.ajustes_buscar)) },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.ajustes_borrar_busqueda)
                        )
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 12.dp)
        )

        if (searchLower.isEmpty()) {
            Column(Modifier.padding(horizontal = 8.dp)) {
                TituloDeGrupo(stringResource(R.string.ajustes_como_se_ve))
                CategoriaConPartes(
                    titulo = appearanceText,
                    detalle = detalleDePartes(R.plurals.ajustes_partes_de_la_app, SECCIONES_APARIENCIA.size),
                    icono = R.drawable.palette,
                    secciones = SECCIONES_APARIENCIA,
                    resaltada = highlightKey == appearanceText,
                    alAbrir = { navController.navigate("settings/appearance") },
                    alElegirParte = { navController.navigate("settings/appearance?seccion=$it") },
                )

                TituloDeGrupo(stringResource(R.string.ajustes_como_suena))
                CategoriaConPartes(
                    titulo = playerText,
                    detalle = detalleDePartes(R.plurals.ajustes_partes_del_sonido, SECCIONES_REPRODUCTOR.size),
                    icono = R.drawable.graphic_eq,
                    secciones = SECCIONES_REPRODUCTOR,
                    resaltada = highlightKey == playerText,
                    alAbrir = { navController.navigate("settings/player") },
                    alElegirParte = { navController.navigate("settings/player?seccion=$it") },
                )

                TituloDeGrupo(stringResource(R.string.ajustes_lo_que_escuchas))
                Material3SettingsGroup(scrollState = scrollState, items = listOf(contenido, traduccion, juntos).map { it.item })

                TituloDeGrupo(stringResource(R.string.ajustes_tu_telefono))
                Material3SettingsGroup(
                    scrollState = scrollState,
                    items = listOfNotNull(privacidad, almacenamiento, copias, enlaces).map { it.item },
                )

                TituloDeGrupo(stringResource(R.string.ajustes_la_app))
                Material3SettingsGroup(scrollState = scrollState, items = listOf(actualizacion, acercaDe).map { it.item })
            }
        } else {
            val categorias = listOfNotNull(
                cuenta, traduccion, apariencia, reproductor, juntos, contenido,
                privacidad, almacenamiento, copias, actualizacion, enlaces, acercaDe,
            ).filter { it.coincide(searchLower) }.map { it.item }

            val partes = getAllSearchableSettings()
                .filter {
                    it.title.lowercase().contains(searchLower) ||
                        (it.description?.lowercase()?.contains(searchLower) == true)
                }
                .map { setting ->
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.search),
                        title = { Text(setting.title) },
                        description = {
                            if (setting.description != null) {
                                Text("${setting.category} • ${setting.description}")
                            } else {
                                Text(setting.category)
                            }
                        },
                        onClick = {
                            val encodedTitle = Uri.encode(setting.title)
                            val finalRoute = if (setting.route.contains("?")) "${setting.route}&highlightKey=$encodedTitle" else "${setting.route}?highlightKey=$encodedTitle"
                            navController.navigate(finalRoute)
                        }
                    )
                }

            val resultados = categorias + partes
            if (resultados.isEmpty()) {
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = stringResource(R.string.ajustes_sin_resultados, searchQuery.trim()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Material3SettingsGroup(scrollState = scrollState, items = resultados)
            }
        }

        Spacer(modifier = Modifier.height(50.dp))
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
            )
        )
    }

    TopAppBar(
        title = {
            androidx.compose.animation.AnimatedVisibility(
                visible = scrollState.value > 100,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut()
            ) {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )
}

/** Los enlaces que abre Life Music, en los ajustes del teléfono (Android 12 en adelante). */
private fun abrirEnlacesCompatibles(context: Context, error: String) {
    try {
        val intent = Intent(
            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
    }
}
