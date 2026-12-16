package com.cglabs.lifemusic.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.contenido.EditorDeCancionLocal
import com.cglabs.lifemusic.db.entities.LyricsEntity
import com.cglabs.lifemusic.db.entities.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** 2.3.0 · Hoja para corregir una canción local. Material You, sin paleta fija. */
@Composable
fun EditorLocalHoja(song: Song, onCerrar: () -> Unit) {
    if (!EditorDeCancionLocal.sePuede(song.song.isLocal)) {
        Text(
            stringResource(R.string.editor_local_solo),
            modifier = Modifier.padding(24.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        return
    }
    val database = LocalDatabase.current
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var titulo by remember { mutableStateOf(song.song.title) }
    var artista by remember { mutableStateOf(song.artists.firstOrNull()?.name.orEmpty()) }
    var letra by remember { mutableStateOf("") }
    var portada by remember { mutableStateOf(song.song.thumbnailUrl) }
    val elegirPortada = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            portada = uri.toString()
        }
    }
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(stringResource(R.string.editor_local), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(stringResource(R.string.editor_local_desc), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
        OutlinedTextField(titulo, { titulo = it }, label = { Text(stringResource(R.string.editor_local_titulo)) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(artista, { artista = it }, label = { Text(stringResource(R.string.editor_local_artista)) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(letra, { letra = it }, label = { Text(stringResource(R.string.editor_local_letra)) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), minLines = 4)
        TextButton(onClick = { elegirPortada.launch(arrayOf("image/*")) }, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.editor_local_portada))
        }
        Button(
            onClick = {
                if (!EditorDeCancionLocal.tituloValido(titulo)) return@Button
                val limpia = EditorDeCancionLocal.leerLrc(letra)
                alcance.launch(Dispatchers.IO) {
                    database.transaction {
                        update(song.song.copy(title = titulo.trim(), thumbnailUrl = portada, dateModified = LocalDateTime.now()))
                        if (artista.isNotBlank()) {
                            song.artists.firstOrNull { it.isLocal }?.let { update(it.copy(name = artista.trim())) }
                        }
                        if (limpia.isNotBlank()) {
                            upsert(LyricsEntity(id = song.id, lyrics = limpia, provider = "editor-local"))
                        }
                    }
                }
                onCerrar()
            },
            modifier = Modifier.padding(top = 16.dp),
        ) { Text(stringResource(R.string.editor_local_guardar)) }
    }
}
