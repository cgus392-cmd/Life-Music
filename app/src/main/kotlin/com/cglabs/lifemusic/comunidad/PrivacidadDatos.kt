package com.cglabs.lifemusic.comunidad

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.constants.AguinaldoApodoKey
import com.cglabs.lifemusic.constants.NombreRegistroKey
import com.cglabs.lifemusic.constants.PermisoEstadisticasKey
import com.cglabs.lifemusic.constants.PermisoFallasKey
import com.cglabs.lifemusic.constants.PermisoNombreKey
import com.cglabs.lifemusic.ui.component.DefaultDialog
import com.cglabs.lifemusic.ui.component.Material3SettingsGroup
import com.cglabs.lifemusic.ui.component.Material3SettingsItem
import com.cglabs.lifemusic.utils.dataStore
import com.cglabs.lifemusic.utils.rememberPreference
import kotlinx.coroutines.launch

/**
 * 2.2.0 · Ajustes → Privacidad → «Datos para CG LABS» (ficha docs/versiones/2.2.0/ficha-tecnica.md §2 y §6): los tres
 * interruptores de la pantalla de permiso, el nombre (si no participo en el Aguinaldo; si participo, sale su apodo),
 * «Ver qué se envía» con el paquete tal cual y «Borrar mis datos». Va dentro de la pantalla de Privacidad que ya
 * existia (no es una pantalla nueva).
 */
@Composable
fun SeccionDatosCGLabs(scrollState: ScrollState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (fallas, setFallas) = rememberPreference(PermisoFallasKey, defaultValue = true)
    val (estadisticas, setEstadisticas) = rememberPreference(PermisoEstadisticasKey, defaultValue = true)
    val (conNombre, setConNombre) = rememberPreference(PermisoNombreKey, defaultValue = true)
    val (apodo) = rememberPreference(AguinaldoApodoKey, defaultValue = "")
    val (nombre) = rememberPreference(NombreRegistroKey, defaultValue = "")

    var editandoNombre by remember { mutableStateOf(false) }
    var paquete by remember { mutableStateOf<String?>(null) }
    var preguntandoBorrar by remember { mutableStateOf(false) }
    var resultadoBorrar by remember { mutableStateOf<Boolean?>(null) }
    var borrando by remember { mutableStateOf(false) }

    val descripcionNombre: @Composable () -> Unit = {
        Text(
            when {
                apodo.isNotBlank() -> stringResource(R.string.permiso_con_apodo, apodo.trim())
                nombre.isNotBlank() -> stringResource(R.string.privacidad_tu_nombre, nombre.trim())
                else -> stringResource(R.string.privacidad_sin_nombre)
            }
        )
    }

    Material3SettingsGroup(
        scrollState = scrollState,
        title = stringResource(R.string.privacidad_datos_titulo),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.bug_report),
                title = { Text(stringResource(R.string.permiso_fallas)) },
                description = { Text(stringResource(R.string.permiso_fallas_sub)) },
                trailingContent = { Interruptor(fallas, setFallas) },
                onClick = { setFallas(!fallas) },
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.stats),
                title = { Text(stringResource(R.string.permiso_estadisticas)) },
                description = { Text(stringResource(R.string.permiso_estadisticas_sub)) },
                trailingContent = { Interruptor(estadisticas, setEstadisticas) },
                onClick = { setEstadisticas(!estadisticas) },
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.person),
                title = { Text(stringResource(R.string.permiso_nombre)) },
                description = descripcionNombre,
                trailingContent = { Interruptor(conNombre, setConNombre) },
                // Sin apodo del Aguinaldo, tocar la fila deja escribir o cambiar el nombre.
                onClick = { if (apodo.isBlank()) editandoNombre = true else setConNombre(!conNombre) },
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.info),
                title = { Text(stringResource(R.string.privacidad_ver_que_se_envia)) },
                description = { Text(stringResource(R.string.privacidad_ver_que_se_envia_sub)) },
                onClick = { scope.launch { paquete = SenalDeVida.paqueteDeMuestra() } },
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.delete),
                title = { Text(stringResource(R.string.privacidad_borrar)) },
                description = { Text(stringResource(R.string.privacidad_borrar_sub)) },
                onClick = { resultadoBorrar = null; preguntandoBorrar = true },
            ),
        ),
    )

    if (editandoNombre) {
        var texto by remember { mutableStateOf(nombre) }
        DefaultDialog(
            onDismiss = { editandoNombre = false },
            title = { Text(stringResource(R.string.permiso_nombre)) },
            content = {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it.take(40) },
                    label = { Text(stringResource(R.string.permiso_nombre_campo)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                )
            },
            buttons = {
                TextButton(onClick = { editandoNombre = false }) { Text(stringResource(android.R.string.cancel)) }
                TextButton(onClick = {
                    editandoNombre = false
                    scope.launch {
                        context.dataStore.edit {
                            it[NombreRegistroKey] = texto.trim()
                            it[PermisoNombreKey] = texto.isNotBlank()
                        }
                    }
                }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }

    paquete?.let { p ->
        DefaultDialog(
            onDismiss = { paquete = null },
            title = { Text(stringResource(R.string.privacidad_ver_que_se_envia)) },
            content = {
                Text(
                    stringResource(if (estadisticas) R.string.privacidad_paquete_nota else R.string.privacidad_paquete_apagado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                Text(
                    p,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp),
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState()),
                )
            },
            buttons = {
                TextButton(onClick = { paquete = null }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }

    if (preguntandoBorrar) {
        DefaultDialog(
            onDismiss = { if (!borrando) preguntandoBorrar = false },
            title = { Text(stringResource(R.string.privacidad_borrar)) },
            content = {
                Text(
                    stringResource(
                        when (resultadoBorrar) {
                            true -> R.string.privacidad_borrado
                            false -> R.string.privacidad_borrar_sin_red
                            null -> R.string.privacidad_borrar_confirmar
                        }
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                if (resultadoBorrar == true) {
                    TextButton(onClick = { preguntandoBorrar = false }) { Text(stringResource(android.R.string.ok)) }
                } else {
                    TextButton(onClick = { preguntandoBorrar = false }, enabled = !borrando) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    TextButton(
                        enabled = !borrando,
                        onClick = {
                            borrando = true
                            scope.launch {
                                resultadoBorrar = DatosApp.borrarMisDatos(context)
                                borrando = false
                            }
                        },
                    ) { Text(stringResource(R.string.privacidad_borrar_boton)) }
                }
            },
        )
    }
}

@Composable
private fun Interruptor(prendido: Boolean, cambiar: (Boolean) -> Unit) {
    Switch(
        checked = prendido,
        onCheckedChange = cambiar,
        thumbContent = {
            Icon(
                painter = painterResource(if (prendido) R.drawable.check else R.drawable.close),
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize),
            )
        },
    )
}
