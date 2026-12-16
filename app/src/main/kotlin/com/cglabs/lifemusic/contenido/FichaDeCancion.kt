package com.cglabs.lifemusic.contenido

import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * 2.3.0 · La ficha de la canción (el «Song DNA» de Echo, a nuestra manera; diseño A «La hoja», elegido por CG el 14-12).
 *
 * Los créditos salen de la descripción oficial de la canción en YouTube Music. El lector de créditos es el de Echo
 * (`SongDnaBottomSheet.parseCreditsFromDescription`, upstream/main), con una diferencia a propósito: si no hay autores,
 * Echo pone a los artistas como autores; nosotros no inventamos y lo decimos.
 */
object FichaDeCancion {
    data class Creditos(
        val interpreta: List<String> = emptyList(),
        val compuso: List<String> = emptyList(),
        val produjo: List<String> = emptyList(),
        val sello: String? = null,
        val salio: String? = null,
    )

    fun leerCreditos(descripcion: String?, artistas: List<String>): Creditos {
        val compuso = linkedSetOf<String>()
        val produjo = linkedSetOf<String>()
        val acompanan = linkedSetOf<String>()
        var sello: String? = null
        var salio: String? = null
        descripcion.orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { linea ->
            when {
                linea.startsWith("Provided to YouTube by", ignoreCase = true) ->
                    sello = linea.substring("Provided to YouTube by".length).trim().trimEnd('.')
                linea.startsWith("Released on:", ignoreCase = true) ->
                    salio = linea.substringAfter(":").trim()
                linea.empiezaPor("Composer:", "Composer, Producer:", "Composer, Lyricist:", "Lyricist:", "Author:", "Songwriter:", "Music Director:") -> {
                    val nombres = nombresDe(linea)
                    compuso += nombres
                    if (linea.startsWith("Composer, Producer:", ignoreCase = true)) produjo += nombres
                }
                linea.empiezaPor("Producer:", "Produced by:", "Arranger:") -> produjo += nombresDe(linea)
                linea.empiezaPor("Associated Performer:", "Vocals:") -> acompanan += nombresDe(linea)
                linea.startsWith("℗") -> if (sello == null) sello = linea.removePrefix("℗").trim().quitarAnio()
            }
        }
        val interpreta = (artistas.map { it.trim() }.filter { it.isNotEmpty() } + acompanan)
            .distinctBy { normalizar(it) }
        return Creditos(
            interpreta = interpreta,
            compuso = compuso.toList(),
            produjo = produjo.toList(),
            sello = sello?.ifBlank { null },
            salio = salio?.ifBlank { null },
        )
    }

    /** Hay créditos de verdad: no cuenta el nombre del artista, que ya se sabe. */
    fun tieneCreditos(creditos: Creditos): Boolean =
        creditos.compuso.isNotEmpty() || creditos.produjo.isNotEmpty() ||
            !creditos.sello.isNullOrBlank() || !creditos.salio.isNullOrBlank()

    /** «2024-03-14» → «14 de marzo de 2024» (o «March 14, 2024»). Si no es una fecha, sale tal cual. */
    fun fechaBonita(salio: String?, idioma: Locale): String? {
        val texto = salio?.trim()?.ifEmpty { null } ?: return null
        return runCatching {
            LocalDate.parse(texto).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(idioma))
        }.getOrDefault(texto)
    }

    /** El título sin «(Official Video)», «[Remastered]», «(Video Oficial)», «(Letra)»… para buscarlo en Wikipedia. */
    fun tituloLimpio(titulo: String): String =
        titulo
            // El «]» va escapado: Android usa ICU y sin escapar se cae (lección del 12-11).
            .replace(Regex("""(?i)\s*\(From.*?\)|\s*\[.*?\]|\s*\((Official|Lyric|Video|Audio|Letra|Visualizer|En Vivo|Live).*?\)"""), "")
            .replace(Regex("""(?i)\s*-\s*(Official|Video|Audio|Letra).*$"""), "")
            .trim()

    /** «Bad Bunny - Topic» → «Bad Bunny»; quita también lo que va entre paréntesis. */
    fun artistaLimpio(nombre: String): String =
        nombre.replace(Regex("""(?i)\s*-\s*Topic|\s*\(.*?\)"""), "").trim()

    private val PALABRAS_DE_MUSICA = listOf(
        "music", "singer", "composer", "artist", "band", "song", "rapper", "producer",
        "música", "musica", "cantante", "compositor", "compositora", "artista", "banda", "canción", "cancion",
        "agrupación", "agrupacion", "grupo musical", "rapero", "productor", "orquesta", "dúo", "duo",
    )

    /** El artículo habla de música (para no confundir a «Silvestre» con el pintor, por ejemplo). */
    fun hablaDeMusica(vararg textos: String?): Boolean {
        val juntos = normalizar(textos.filterNotNull().joinToString(" "))
        return PALABRAS_DE_MUSICA.any { juntos.contains(normalizar(it)) }
    }

    /** `texto` nombra a `nombre`, sin mirar tildes ni mayúsculas. */
    fun nombra(texto: String?, nombre: String?): Boolean {
        val n = normalizar(nombre.orEmpty())
        if (n.length < 2) return false
        return normalizar(texto.orEmpty()).contains(n)
    }

    fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun nombresDe(linea: String): List<String> =
        linea.substringAfter(":").split("·", ",", "/", ";").map { it.trim() }.filter { it.isNotEmpty() }

    /** «2024 Rimas Entertainment LLC» → «Rimas Entertainment LLC». */
    private fun String.quitarAnio(): String = replace(Regex("""^\d{4}\s+"""), "").trim()

    private fun String.empiezaPor(vararg prefijos: String): Boolean =
        prefijos.any { startsWith(it, ignoreCase = true) }
}
