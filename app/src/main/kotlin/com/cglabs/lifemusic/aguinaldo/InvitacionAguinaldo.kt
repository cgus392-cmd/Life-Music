package com.cglabs.lifemusic.aguinaldo

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * 2.1.1 · El Aguinaldo: en una instalacion nueva, «¿Te invito alguien?». El codigo viene del enlace
 * (lifemusic.app/i/CODIGO) o del portapapeles, que la pagina de invitacion deja copiado. Con «No, gracias» no vuelve
 * a salir. Al confirmar, la luz de quien invito se prende de una (CG, 30-11: ya no hace falta escuchar 30 minutos).
 */
@Composable
fun InvitacionAguinaldo() {
    val contexto = LocalContext.current
    val preguntar by Aguinaldo.debePreguntar(contexto).collectAsState(initial = false)
    if (!preguntar) return
    val pendiente by Aguinaldo.codigoPendiente.collectAsState()
    val alcance = rememberCoroutineScope()
    var codigo by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    var listo by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendiente) {
        val delPortapapeles = runCatching {
            val cm = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.primaryClip?.getItemAt(0)?.coerceToText(contexto)?.toString()
        }.getOrNull()
        (pendiente ?: Aguinaldo.codigoDeTexto(delPortapapeles))?.let { if (codigo.isEmpty()) codigo = it }
    }

    AlertDialog(
        onDismissRequest = {},
        icon = { Regalo(coloresDeLuces()[0], abierto = listo) },
        title = { Text(if (listo) "¡Listo!" else "¿Te invitó alguien?") },
        text = {
            Column {
                if (listo) {
                    Text("Listo: ya se prendió la luz de tu amigo en El Aguinaldo de Life Music. 🎄")
                } else {
                    Text("Si llegaste por el link de un amigo, confirma su código y le prendes una luz en El Aguinaldo.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = codigo,
                        onValueChange = { codigo = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                        label = { Text("Código") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            if (listo) {
                Button(onClick = { listo = false; Aguinaldo.codigoPendiente.value = null }) { Text("Genial") }
            } else {
                Button(
                    enabled = !enviando && codigo.length == 6,
                    onClick = {
                        enviando = true
                        error = null
                        alcance.launch {
                            val r = Aguinaldo.confirmarInvitacion(contexto, codigo)
                            enviando = false
                            // Al confirmar, la pregunta se cierra sola (ya quedo decidida): el «listo» va en un aviso.
                            if (r == null) {
                                Aguinaldo.codigoPendiente.value = null
                                android.widget.Toast.makeText(
                                    contexto,
                                    "¡Listo! Ya se prendió la luz de tu amigo. 🎄",
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            } else error = when (r) {
                                "codigo" -> "Ese código no existe. Revísalo con tu amigo."
                                "propio" -> "Ese es tu propio código."
                                "no-nuevo", "ya-participa" -> "Este teléfono ya tenía Life Music: no puede prender una luz nueva."
                                "cerrado" -> "El Aguinaldo no está en curso."
                                "red" -> "No hay conexión. Inténtalo de nuevo."
                                // 2.2.0 · El tope de amigos de la ronda: CG pone la frase desde la Sala (Textos de la app).
                                "tope" -> com.cglabs.lifemusic.comunidad.AvisosApp.texto("aguinaldo-tope-amigos", "No se pudo. Inténtalo de nuevo.")
                                else -> "No se pudo. Inténtalo de nuevo."
                            }
                        }
                    },
                ) { Text(if (enviando) "Confirmando…" else "Confirmar", fontWeight = FontWeight.SemiBold) }
            }
        },
        dismissButton = {
            if (!listo) TextButton(onClick = { alcance.launch { Aguinaldo.rechazarInvitacion(contexto) } }) { Text("No, gracias") }
        },
    )
}
