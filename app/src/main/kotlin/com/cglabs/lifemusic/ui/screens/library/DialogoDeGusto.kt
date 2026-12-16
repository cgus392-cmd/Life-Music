package com.cglabs.lifemusic.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.contenido.MotorDeGusto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 13-12 · El cuadro que Echo muestra al crear desde el gusto. Textos en español. */
@Composable
fun DialogoDeGusto(
    onCerrar: () -> Unit,
    onLista: (String) -> Unit,
) {
    val base = LocalDatabase.current
    var fallo by remember { mutableStateOf<String?>(null) }
    val vacio = stringResource(R.string.gusto_vacio)
    LaunchedEffect(Unit) {
        val id = withContext(Dispatchers.IO) { MotorDeGusto.armar(base) }
        if (id == null) fallo = vacio else onLista(id)
    }
    Dialog(onDismissRequest = { if (fallo != null) onCerrar() }) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (fallo == null) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                }
                Text(
                    text = fallo ?: stringResource(R.string.gusto_analizando),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
