package com.cglabs.lifemusic.comunidad

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalPlayerConnection
import com.cglabs.lifemusic.R
import com.cglabs.lifemusic.ui.screens.estudio.tonoDeEstudio
import kotlinx.coroutines.launch

/**
 * 2.2.0 · El aviso del equipo arriba en Inicio: el mas nuevo de los que tocan a esta persona. Se cierra con la X y no
 * vuelve; si hay otro, sale el siguiente. Misma forma que la vista previa de la Sala (tipo, X, titulo, texto y boton)
 * y el mismo molde que la tarjeta de Bandas en vivo (tonos de Estudio). El diseño final es de «Diseño y marca».
 */
@Composable
fun TarjetaDeAviso(navController: NavController, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val conexion = LocalPlayerConnection.current
    LaunchedEffect(Unit) { AvisosApp.alVerInicio(contexto) }
    val avisos by remember(contexto) { AvisosApp.visibles(contexto) }.collectAsState(initial = emptyList())
    val aviso = avisos.firstOrNull() ?: return
    val t = tonoDeEstudio()
    val boton = AvisosApp.textoDelBoton(aviso.enlace)
    val abrir: () -> Unit = {
        val enlace = aviso.enlace
        when {
            enlace == null -> Unit
            enlace.startsWith("https://") -> AvisosApp.abrirWeb(contexto, enlace)
            else -> AvisosApp.rutaDePantalla(enlace, conexion?.isPlaying?.value == true)?.let { navController.navigate(it) }
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(t.sup)
            .then(if (boton != null) Modifier.clickable(onClick = abrir) else Modifier)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(
                    when (aviso.tipo) {
                        "evento" -> R.string.avisos_tipo_evento
                        "concurso" -> R.string.avisos_tipo_concurso
                        "actualizacion" -> R.string.avisos_tipo_actualizacion
                        else -> R.string.avisos_tipo_novedad
                    },
                ),
                color = t.acentoTxt,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(top = 8.dp),
            )
            IconButton(onClick = { alcance.launch { AvisosApp.cerrar(contexto, aviso) } }) {
                Icon(painterResource(R.drawable.close), contentDescription = stringResource(R.string.avisos_cerrar), tint = t.sec, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.padding(end = 12.dp)) {
            Text(aviso.titulo, color = t.txt, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(aviso.texto, color = t.sec, fontSize = 13.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
            if (boton != null) {
                Button(
                    onClick = abrir,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = t.acento, contentColor = Color.White),
                    modifier = Modifier.padding(top = 10.dp),
                ) { Text(boton, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
