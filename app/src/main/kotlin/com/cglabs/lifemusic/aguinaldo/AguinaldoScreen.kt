package com.cglabs.lifemusic.aguinaldo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cglabs.lifemusic.LocalDatabase
import com.cglabs.lifemusic.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

internal val NOMBRE_ETAPA = mapOf("inscripcion" to "Inscripción", "ronda1" to "Ronda 1", "semifinal" to "Semifinal", "final" to "Final")
private val MISIONES = listOf(
    Triple(Aguinaldo.MISION_MEZCLA, "Mezcla una lista con el Mixed Editor", 15),
    Triple(Aguinaldo.MISION_BANDA, "Escucha juntos en una Banda", 15),
    Triple(Aguinaldo.MISION_LETRA, "Comparte una letra en tu estado", 10),
    Triple(Aguinaldo.MISION_NAVIDENA, "Escucha ${Aguinaldo.NAVIDENAS_PARA_MISION} canciones de las playlists navideñas en un día", 10),
    Triple(Aguinaldo.MISION_CALIFICAR, "Califica Life Music", 10),
)

internal fun miles(n: Int): String = NumberFormat.getIntegerInstance(Locale("es", "CO")).format(n)

/** «2 d 5 h 12 min», sin segundos (maqueta). */
internal fun cuentaRegresiva(hasta: Long, ahora: Long = System.currentTimeMillis()): String {
    val min = ((hasta - ahora) / 60_000L).coerceAtLeast(0)
    val d = min / 1440
    val h = (min % 1440) / 60
    val m = min % 60
    return listOfNotNull(if (d > 0) "$d d" else null, if (d > 0 || h > 0) "$h h" else null, "$m min").joinToString(" ")
}

/**
 * 2.1.1 · «El Aguinaldo de Life Music»: portada, inscripcion, «Mi aguinaldo» y el arbol. Maqueta aprobada por CG
 * (Brand/maquetas/2026-11-14-aguinaldo), con Material You en todo menos las luces, como pidio CG el 14-11.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AguinaldoScreen(navController: NavController) {
    val contexto = LocalContext.current
    val database = LocalDatabase.current
    val alcance = rememberCoroutineScope()
    val codigo by Aguinaldo.codigo(contexto).collectAsState(initial = null)
    var estado by remember { mutableStateOf<EstadoAguinaldo?>(null) }
    var mio by remember { mutableStateOf<MiAguinaldo?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var verQr by remember { mutableStateOf(false) }
    var inscribiendo by remember { mutableStateOf(false) }

    // «La plaza de las luces» (03-12): si la vuelta en 3D ya esta guardada o se puede bajar, el Aguinaldo es la plaza.
    val oscuro = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val plaza by Plaza.estado.collectAsState()
    LaunchedEffect(oscuro) { Plaza.preparar(contexto, oscuro) }

    LaunchedEffect(codigo) {
        while (true) {
            if (codigo != null) Aguinaldo.sincronizar(contexto, database)
            estado = Aguinaldo.estado() ?: estado
            if (codigo != null) mio = Aguinaldo.miEstado(contexto) ?: mio
            cargando = false
            delay(30_000)
        }
    }

    val e = estado
    val abierta = e?.actual == "inscripcion" || e?.actual == "ronda1"
    val sinInscribir: @Composable ColumnScope.() -> Unit = {
        if (inscribiendo) {
            Inscripcion(onListo = { inscribiendo = false })
        } else if (abierta) {
            Button(onClick = { inscribiendo = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(26.dp)) {
                Icon(painterResource(R.drawable.lightbulb), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Prender mi luz", fontWeight = FontWeight.SemiBold)
            }
        } else if (e != null && e.actual == "antes") {
            // 2.1.2: antes de abrir decia «ya cerró» (CG, 01-12: los usuarios lo vieron la víspera).
            val abre = e.etapas.firstOrNull()?.desde
            Text(
                if (abre != null) "La inscripción abre en " + cuentaRegresiva(abre) + ". ¡Vuelve a esa hora!" else "La inscripción todavía no abre.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (e != null && e.actual != "terminado") {
            Text("La inscripción ya cerró. ¡Mira cómo va el árbol!", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val aPlaylist: (String) -> Unit = { id -> navController.navigate("online_playlist/$id") }

    val lista = plaza as? Plaza.Estado.Lista
    if (lista != null) {
        PlazaAguinaldo(
            lista = lista,
            e = e,
            mio = mio.takeIf { codigo != null },
            onAtras = { navController.navigateUp() },
            saludo = { saludoDe(estado, mio.takeIf { codigo != null }) },
            resumen = {
                if (e == null && cargando) Text("Prendiendo las luces…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (codigo == null) sinInscribir() else mio?.let { ResumenHoja(it, onQr = { verQr = true }) }
            },
            contenido = {
                if (codigo != null) mio?.let { m -> MiAguinaldoCard(m, onQr = { verQr = true }, onPlaylist = aPlaylist, conResumen = false) }
                Premios()
                e?.let { Arbol(it, mio = mio) }
            },
        )
    } else Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("El Aguinaldo de Life Music") },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) { Icon(painterResource(R.drawable.arrow_back), contentDescription = null) }
                },
            )
        },
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Portada(e)
            (plaza as? Plaza.Estado.Bajando)?.let { b ->
                Text(
                    "Armando la plaza en 3D… ${100 * b.hechos / b.total.coerceAtLeast(1)} %",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            if (e == null && cargando) {
                Text("Prendiendo las luces…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (codigo == null) sinInscribir() else mio?.let { m -> MiAguinaldoCard(m, onQr = { verQr = true }, onPlaylist = aPlaylist) }
            Premios()
            e?.let { Arbol(it, mio = mio) }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (verQr) {
        val link = mio?.link ?: (Aguinaldo.LINK + (codigo ?: ""))
        ModalBottomSheet(onDismissRequest = { verQr = false }, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Escanea y prende una luz", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                    com.cglabs.lifemusic.ui.screens.bandas.CodigoQr(link, 196.dp)
                }
                Spacer(Modifier.height(12.dp))
                Text(link, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Dentro de la hoja de cristal de la plaza, las tarjetas dejan ver un poco la noche. */
internal val LocalTarjetaDeCristal = staticCompositionLocalOf { false }

@Composable
private fun Tarjeta(contenido: @Composable ColumnScope.() -> Unit) {
    val fondo = MaterialTheme.colorScheme.surfaceContainerHigh
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (LocalTarjetaDeCristal.current) fondo.copy(alpha = 0.55f) else fondo),
        modifier = Modifier.fillMaxWidth(),
    ) { Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) { contenido() } }
}

@Composable
private fun Portada(e: EstadoAguinaldo?) {
    val meta = e?.metaLuces ?: 10_000
    val luces = e?.luces ?: 0
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Guirnalda(total = 20, prendidos = ((20f * luces / meta).toInt()).coerceIn(0, 20), modifier = Modifier.fillMaxWidth().height(118.dp))
        Text(
            miles(luces),
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.9).sp),
        )
        Text("de ${miles(meta)} luces prendidas", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Cada amigo que invitas prende una luz", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
    }
    if (e != null && e.etapas.isNotEmpty()) {
        Tarjeta {
            val colores = coloresDeLuces()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                e.etapas.forEachIndexed { i, etapa ->
                    val ahora = System.currentTimeMillis()
                    val pasada = ahora >= etapa.desde
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Bombillo(colores[i % 3], if (pasada) EstadoBombillo.PRENDIDO else EstadoBombillo.APAGADO, alto = 26.dp * (64f / 40f) * 0.62f, fase = i)
                        Text(NOMBRE_ETAPA[etapa.id] ?: etapa.id, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val actual = e.etapas.firstOrNull { it.id == e.actual }
            val texto = when {
                e.actual == "antes" -> e.etapas.firstOrNull()?.let { "Empieza en " + cuentaRegresiva(it.desde) }
                e.actual == "terminado" -> "¡Terminó! Estos son los ganadores"
                actual != null -> "${NOMBRE_ETAPA[actual.id]}: faltan " + cuentaRegresiva(actual.hasta)
                else -> null
            }
            if (texto != null) {
                Spacer(Modifier.height(8.dp))
                Text(texto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun Inscripcion(onListo: () -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var apodo by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var mayor by remember { mutableStateOf(false) }
    var acepta by remember { mutableStateOf(false) }
    var enviando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Tarjeta {
        Text("Prende tu luz", style = MaterialTheme.typography.titleMedium)
        Text("Tu apodo es lo único que sale en el árbol.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(apodo, { apodo = it.take(20) }, label = { Text("Apodo público") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nombre, { nombre = it.take(60) }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(correo, { correo = it.take(120) }, label = { Text("Correo (para entregarte el premio)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(mayor, { mayor = it })
            Text("Soy mayor de edad")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(acepta, { acepta = it })
            Text("Acepto las bases del Aguinaldo")
            TextButton(onClick = {
                contexto.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://lifemusic.app/aguinaldo")))
            }) { Text("Leer") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !enviando && apodo.trim().length >= 2 && nombre.trim().length >= 2 && correo.contains("@") && mayor && acepta,
            onClick = {
                enviando = true
                error = null
                alcance.launch {
                    val r = Aguinaldo.inscribirse(contexto, apodo, nombre, correo)
                    enviando = false
                    when {
                        r == null -> error = "No hay conexión. Inténtalo de nuevo."
                        r.ok -> onListo()
                        else -> error = when (r.error) {
                            "apodo-tomado" -> "Ese apodo ya lo tiene alguien. Prueba otro."
                            "apodo" -> "El apodo va de 2 a 20 letras o números."
                            "aparato-inscrito" -> "Este teléfono ya tiene una luz prendida."
                            "cerrado" -> "La inscripción ya cerró."
                            "correo" -> "Revisa el correo."
                            else -> "No se pudo. Inténtalo de nuevo."
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) { Text(if (enviando) "Prendiendo…" else "Prender mi luz", fontWeight = FontWeight.SemiBold) }
    }
}

private fun copiar(contexto: Context, texto: String) {
    (contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Life Music", texto))
    Toast.makeText(contexto, "Link copiado", Toast.LENGTH_SHORT).show()
}

private fun compartir(contexto: Context, link: String) {
    val texto = "¡Prende una luz conmigo en El Aguinaldo de Life Music! 🎄 Baja la app con mi link: $link"
    contexto.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto), null))
}

@Composable
private fun MiAguinaldoCard(m: MiAguinaldo, onQr: () -> Unit, onPlaylist: (String) -> Unit, conResumen: Boolean = true) {
    val contexto = LocalContext.current
    val colores = coloresDeLuces()
    if (!conResumen) {
        if (!m.descalificado) {
            Tarjeta {
                Text("Tu saldo · $" + miles(Aguinaldo.saldo(m.activos)) + " de $" + miles(Aguinaldo.SALDO_TOPE), style = MaterialTheme.typography.titleMedium)
                Text(textoSaldo(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else Tarjeta {
        Text("Mi aguinaldo · ${NOMBRE_ETAPA[m.etapa] ?: m.etapa}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(miles(m.luces), style = MaterialTheme.typography.displaySmall.copy(fontSize = 52.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(8.dp))
            Text("luces", modifier = Modifier.padding(bottom = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val estadoTexto = when {
            m.descalificado -> "Quedaste fuera del Aguinaldo"
            !m.sigue -> "Quedaste fuera de esta ronda. ¡Gracias por prender tus luces!"
            m.puesto != null -> "Vas de ${m.puesto} · sigues en carrera"
            else -> "Sigues en carrera"
        }
        Text(estadoTexto, color = if (m.sigue && !m.descalificado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        // 2.1.2 · El saldo: cuanto va llevando cada quien con sus amigos (CG, 01-12).
        if (!m.descalificado) {
            val saldo = Aguinaldo.saldo(m.activos)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text("Tu saldo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp))
                Spacer(Modifier.width(8.dp))
                Text("$" + miles(saldo), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.width(6.dp))
                Text("de $" + miles(Aguinaldo.SALDO_TOPE), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
            Text(textoSaldo(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Tarjeta {
        Text("Mi link", style = MaterialTheme.typography.titleMedium)
        Text(m.link, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text("Cada amigo que baja la app con tu link y confirma tu código te da 50 luces y 6.000 de saldo.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { compartir(contexto, m.link) }) { Text("Compartir") }
            FilledTonalButton(onClick = { copiar(contexto, m.link) }) { Text("Copiar") }
            FilledTonalButton(onClick = onQr) { Text("QR") }
        }
    }
    Tarjeta {
        Text("Mis invitados · ${m.activos} prendidos", style = MaterialTheme.typography.titleMedium)
        if (m.invitados.isEmpty()) {
            Text("Todavía no has prendido ninguna. ¡Comparte tu link!", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                m.invitados.take(8).forEachIndexed { i, inv ->
                    val progreso = (inv.minutos.coerceAtMost(30) / 30f + inv.dias.coerceAtMost(2) / 2f) / 2f
                    val desc = if (inv.activo) "Invitado ${i + 1}, luz prendida" else "Invitado ${i + 1}, en camino"
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { contentDescription = desc }) {
                        Bombillo(colores[i % 3], if (inv.activo) EstadoBombillo.PRENDIDO else EstadoBombillo.EN_CAMINO, alto = 51.dp, progreso = progreso, fase = i)
                        if (!inv.activo) Text("${inv.minutos}/30 · ${inv.dias}/2", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (m.invitados.size > 8) Text("y ${m.invitados.size - 8} más", style = MaterialTheme.typography.bodySmall)
        }
    }
    Tarjeta {
        Text("Misiones de la ronda", style = MaterialTheme.typography.titleMedium)
        Text(com.cglabs.lifemusic.comunidad.AvisosApp.textoRemoto("aguinaldo-escucha", "Escuchar también suma: 1 luz cada 10 minutos, hasta 30 al día."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        MISIONES.chunked(2).forEachIndexed { fila, par ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                par.forEachIndexed { j, (tipo, texto, luces) ->
                    val hecha = tipo in m.misiones
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                        modifier = Modifier.weight(1f).semantics { contentDescription = "$texto, $luces luces, " + if (hecha) "cumplida" else "pendiente" },
                    ) {
                        Box(Modifier.fillMaxWidth().padding(12.dp)) {
                            Column {
                                Regalo(coloresDeLuces()[(fila * 2 + j) % 3], abierto = hecha)
                                Text(texto, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                            }
                            Text("+$luces", color = coloresDeLuces()[0], fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd))
                        }
                    }
                }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    // La mision navideña (01-12): sus playlists, para abrirlas y ponerlas a sonar.
    Tarjeta {
        Text("Playlists navideñas", style = MaterialTheme.typography.titleMedium)
        Text(
            "Escucha ${Aguinaldo.NAVIDENAS_PARA_MISION} canciones de estas en un día y cumples la misión navideña.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Aguinaldo.PLAYLISTS_NAVIDENAS.forEach { lista ->
            TextButton(onClick = { onPlaylist(lista.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text(lista.nombre, fontWeight = FontWeight.SemiBold)
                    Text(lista.estilo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun textoSaldo(m: MiAguinaldo): String {
    val faltan = Aguinaldo.SALDO_MINIMO_AMIGOS - m.activos
    // 2.2.0 · Texto remoto: CG lo cambia desde la Sala (Avisos → Textos de la app); si no hay, el de siempre.
    return if (faltan <= 0) com.cglabs.lifemusic.comunidad.AvisosApp.texto("aguinaldo-ya-cobras", "¡Ya lo cobras! Te lo entregamos al terminar el concurso, llegues o no a la final. Sigue sumando hasta 200.000.")
    else "Te " + (if (faltan == 1) "falta 1 amigo" else "faltan $faltan amigos") +
        " para cobrarlo. Desde 5 amigos lo cobras al terminar, llegues o no a la final."
}

/** Lo que se ve de la hoja de cristal cuando esta abajo (maqueta de la plaza, lamina 1): luces, puesto, saldo y el link. */
@Composable
private fun ResumenHoja(m: MiAguinaldo, onQr: () -> Unit) {
    val contexto = LocalContext.current
    val ambar = coloresDeLuces()[0]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Mi aguinaldo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
        val (estado, enCarrera) = when {
            m.descalificado -> "Fuera del Aguinaldo" to false
            !m.sigue -> "Fuera de esta ronda" to false
            else -> "En carrera" to true
        }
        Text(
            estado,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (enCarrera) ambar else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Dato(miles(m.luces), "luces", Modifier.weight(1f))
        Dato(m.puesto?.let { "$it.º" } ?: "—", "puesto", Modifier.weight(1f))
        if (!m.descalificado) Dato("$" + miles(Aguinaldo.saldo(m.activos)), "saldo", Modifier.weight(1.3f))
    }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { compartir(contexto, m.link) },
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ambar, contentColor = Color(0xFF2B1A00)),
        ) { Text("Compartir mi link", fontWeight = FontWeight.SemiBold) }
        FilledTonalButton(onClick = onQr, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(24.dp)) { Text("QR") }
    }
}

@Composable
private fun Premios() {
    Tarjeta {
        Text("Los premios", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        listOf(
            "1.º" to "AirPods Pro 3",
            "2.º" to "Tarjeta de regalo de 150.000 pesos",
            "3.º" to "100.000 pesos",
        ).forEach { (puesto, premio) ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Text(puesto, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp))
                Text(premio)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            com.cglabs.lifemusic.comunidad.AvisosApp.textoRemoto(
                "aguinaldo-saldo",
                "Y aparte, tu saldo: 6.000 por cada amigo que prende su luz, hasta 200.000. Lo cobra todo el que junte 5 amigos o más.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * La tabla como un arbol de un solo trazo (la linea del logo): cada esquina es un puesto, con apodo y luces.
 * Anonimato (CG, 30-11): el servidor manda solo la inicial de cada quien; la fila propia se reconoce por el puesto y
 * ahi si va el apodo completo, que la persona ya conoce. Con el concurso terminado no se marca ninguna.
 */
@Composable
private fun Arbol(e: EstadoAguinaldo, mio: MiAguinaldo?) {
    val filas = if (e.actual == "terminado") e.ganadores else e.tabla
    val esMia: (FilaAguinaldo) -> Boolean = { f -> e.actual != "terminado" && mio?.puesto != null && f.puesto == mio.puesto }
    val nombre: (FilaAguinaldo) -> String = { f -> if (esMia(f) && mio != null) mio.apodo else f.apodo }
    if (filas.isEmpty()) return
    val medidor = rememberTextMeasurer()
    val trazo = MaterialTheme.colorScheme.onSurfaceVariant
    val texto = MaterialTheme.colorScheme.onSurface
    val resalte = MaterialTheme.colorScheme.primary
    val colores = coloresDeLuces()
    val enArbol = filas.take(8)
    Tarjeta {
        Text(if (e.actual == "terminado") "Los ganadores" else "El árbol", style = MaterialTheme.typography.titleMedium)
        Text("${e.participantes} luces en carrera", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(Modifier.fillMaxWidth().height((80 + enArbol.size * 46).dp)) {
            val esquinas = trazoDeArbol(enArbol.size, trazo.copy(alpha = 0.7f), androidx.compose.ui.graphics.Color(0xFFFF6B3D))
            enArbol.forEachIndexed { i, f ->
                val p = esquinas[i]
                drawCircle(colores[i % 3], 7.dp.toPx(), p)
                val estilo = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (esMia(f)) resalte else texto)
                val etiqueta = "${f.puesto}. ${nombre(f)} · ${f.luces}"
                val medida = medidor.measure(etiqueta, estilo)
                val x = if (p.x < size.width / 2) (p.x - medida.size.width - 12.dp.toPx()).coerceAtLeast(0f) else (p.x + 12.dp.toPx()).coerceAtMost(size.width - medida.size.width)
                drawText(medida, topLeft = Offset(x, p.y - medida.size.height / 2f))
            }
        }
        filas.drop(8).forEach { f ->
            Text("${f.puesto}. ${nombre(f)} · ${f.luces} luces", color = if (esMia(f)) resalte else MaterialTheme.colorScheme.onSurface)
        }
    }
}
