package com.cglabs.lifemusic.contenido

/**
 * 2.3.0 · Arreglar una canción que ya está en el teléfono: título, artista,
 * portada propia y letra. No toca lo que viene de YouTube.
 */
object EditorDeCancionLocal {
    /**
     * Una marca de tiempo de .lrc: `[1:05]`, `[01:05.3]`, `[01:05.30]`, `[01:05.300]` o `[01:05:30]`.
     * Con `\]` escapado: el regex de Android (ICU) no acepta un `]` suelto (lección del 12-11).
     */
    private val marcaDeTiempo = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?\]""")

    /** Las etiquetas del .lrc que no son letra: `[ar:…]`, `[ti:…]`, `[length:…]`, `[offset:…]`. */
    private val etiqueta = Regex("""^\[[A-Za-z#]+:[^\]]*\]$""")

    fun sePuede(esLocal: Boolean): Boolean = esLocal

    fun tituloValido(titulo: String): Boolean = titulo.trim().isNotEmpty()

    /** ¿El texto pegado trae marcas de tiempo? Entonces es un .lrc y la letra sale sincronizada. */
    fun esLrc(texto: String): Boolean =
        texto.lineSequence().any { linea -> marcaDeTiempo.find(linea.trim())?.range?.first == 0 }

    /**
     * 14-12 · Antes se borraban las marcas de tiempo y la letra quedaba quieta. Ahora:
     * - con un .lrc, cada línea conserva su tiempo, escrito como lo lee la app (`[mm:ss.cc]`, ver LyricsUtils.LINE_REGEX),
     *   y se van las etiquetas, las líneas sin tiempo y las que no traen texto;
     * - con letra normal, quedan las líneas con texto, como antes.
     */
    fun leerLrc(texto: String): String {
        if (!esLrc(texto)) {
            return texto.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        }
        return texto.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !etiqueta.matches(it) }
            .mapNotNull { linea ->
                var resto = linea
                val tiempos = mutableListOf<String>()
                while (true) {
                    val marca = marcaDeTiempo.find(resto) ?: break
                    if (marca.range.first != 0) break
                    tiempos += normalizar(marca)
                    resto = resto.substring(marca.range.last + 1).trimStart()
                }
                if (tiempos.isEmpty() || resto.isEmpty()) null else tiempos.joinToString("") + " " + resto
            }
            .joinToString("\n")
    }

    private fun normalizar(marca: MatchResult): String {
        val (min, seg, fraccion) = marca.destructured
        val centesimas = when (fraccion.length) {
            0 -> "00"
            1 -> fraccion + "0"
            else -> fraccion
        }
        return "[" + min.padStart(2, '0') + ":" + seg.padStart(2, '0') + "." + centesimas + "]"
    }
}
