package com.cglabs.lifemusic.comunidad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.aguinaldo.Aguinaldo
import com.cglabs.lifemusic.utils.dataStore
import kotlinx.coroutines.launch

/**
 * 2.2.0 · La pantalla de permiso (ficha docs/versiones/2.2.0/ficha-tecnica.md §2): una sola vez tras actualizar, con
 * los tres interruptores prendidos de entrada (decision de CG, 10-12). Lo que la persona deje al cerrar es lo que
 * vale; se cambia cuando quiera en Ajustes → Privacidad. Hasta que la ve, la app no manda nada.
 *
 * El diseño final es de «Diseño y marca»: esta usa el molde de la hoja de calificacion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaDePermisoDatos(apodo: String?, nombreEscrito: String?, onCerrar: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fallas by remember { mutableStateOf(DatosApp.permisos.fallas) }
    var estadisticas by remember { mutableStateOf(DatosApp.permisos.estadisticas) }
    var conNombre by remember { mutableStateOf(DatosApp.permisos.nombre) }
    // Quien participo en el Aguinaldo sale con su apodo, sin preguntarle; a los demas se les pregunta el nombre.
    var nombre by remember { mutableStateOf(nombreEscrito.orEmpty()) }

    val guardarYCerrar: () -> Unit = {
        scope.launch {
            DatosApp.guardarPermisos(context, fallas, estadisticas, conNombre, nombre.takeIf { apodo == null && it.isNotBlank() })
            onCerrar()
        }
    }

    // Cerrar deslizando tambien cuenta: la persona la vio, y vale lo que dejo en los interruptores.
    ModalBottomSheet(onDismissRequest = guardarYCerrar, sheetState = estadoHoja) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                stringResource(R.string.permiso_titulo),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.permiso_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            FilaPermiso(stringResource(R.string.permiso_fallas), stringResource(R.string.permiso_fallas_sub), fallas) { fallas = it }
            FilaPermiso(stringResource(R.string.permiso_estadisticas), stringResource(R.string.permiso_estadisticas_sub), estadisticas) { estadisticas = it }
            if (apodo != null) {
                FilaPermiso(stringResource(R.string.permiso_nombre), stringResource(R.string.permiso_con_apodo, apodo), conNombre) { conNombre = it }
            } else {
                FilaPermiso(stringResource(R.string.permiso_nombre), stringResource(R.string.permiso_nombre_sub), conNombre) { conNombre = it }
            }
            if (conNombre && apodo == null) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it.take(40) },
                    label = { Text(stringResource(R.string.permiso_nombre_campo)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.permiso_donde_cambiar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = guardarYCerrar, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.permiso_listo))
            }
        }
    }
}

/**
 * La hoja, solo si falta el permiso. MainActivity la llama cuando ya no hay otra presentacion (bienvenida,
 * recorrido, novedades, saludo); tampoco sale mientras espera la invitacion del Aguinaldo.
 */
@Composable
fun PermisoDatosSiFalta() {
    val context = LocalContext.current
    val prefs by context.dataStore.data.collectAsState(initial = null)
    val invitacion by Aguinaldo.debePreguntar(context).collectAsState(initial = true)
    var cerrada by remember { mutableStateOf(false) }
    val p = prefs ?: return
    if (cerrada || invitacion || !DatosApp.faltaPermiso(p)) return
    HojaDePermisoDatos(
        apodo = DatosApp.apodoDe(p),
        nombreEscrito = p[com.cglabs.lifemusic.constants.NombreRegistroKey],
        onCerrar = { cerrada = true },
    )
}

/** Un interruptor con su explicacion; toda la fila se toca (no solo el interruptor). */
@Composable
fun FilaPermiso(titulo: String, sub: String, prendido: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = prendido, role = Role.Switch, onValueChange = onCambio)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // El interruptor solo muestra: el toque lo recibe la fila entera.
        Switch(checked = prendido, onCheckedChange = null)
    }
}
