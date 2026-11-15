package com.music.innertube.utils

import com.music.innertube.YouTube
import com.music.innertube.pages.LibraryPage
import com.music.innertube.pages.PlaylistPage
import java.security.MessageDigest

/**
 * Junta todas las paginas de una lista. 2.1.1 · Con [estricto], si falla una pagina la lista entera falla, en vez de
 * devolverse a medias como si estuviera completa (asi se perdian «me gusta»: falla 3 del blindaje, 14-11).
 */
@JvmName("completedLibrary")
suspend fun Result<PlaylistPage>.completed(estricto: Boolean = false): Result<PlaylistPage> = runCatching {
    val page = getOrThrow()
    val songs = page.songs.toMutableList()
    var continuation = page.songsContinuation
    val seenContinuations = mutableSetOf<String>()
    var requestCount = 0
    val maxRequests = 50
    var consecutiveEmptyResponses = 0
    
    while (continuation != null && requestCount < maxRequests) {
        if (continuation in seenContinuations) {
            break
        }
        seenContinuations.add(continuation)
        requestCount++
        
        val continuationPage = YouTube.playlistContinuation(continuation).getOrElse { e ->
            // 2.1.1 · Tanda 0 (14-11): aqui la lista queda a medias y se devuelve como si estuviera completa.
            android.util.Log.i(
                "LifeMusicSync",
                "lista ${page.playlist.id}: FALLO la pagina ${requestCount + 1}, se corta con ${songs.size} canciones " +
                    "(${e.javaClass.simpleName}: ${e.message?.replace('\n', ' ')?.take(160)})",
            )
            if (estricto) throw IllegalStateException("lista ${page.playlist.id} a medias: fallo la pagina ${requestCount + 1}", e)
            null
        } ?: break

        if (continuationPage.songs.isEmpty()) {
            consecutiveEmptyResponses++
            if (consecutiveEmptyResponses >= 2) {
                android.util.Log.i("LifeMusicSync", "lista ${page.playlist.id}: dos paginas vacias seguidas, se corta con ${songs.size}")
                break
            }
        } else {
            consecutiveEmptyResponses = 0
            songs += continuationPage.songs
        }

        continuation = continuationPage.continuation
    }
    if (requestCount >= maxRequests && continuation != null) {
        android.util.Log.i("LifeMusicSync", "lista ${page.playlist.id}: tope de $maxRequests paginas, se corta con ${songs.size}")
    }
    android.util.Log.i("LifeMusicSync", "lista ${page.playlist.id}: ${songs.size} canciones en ${requestCount + 1} paginas")
    PlaylistPage(
        playlist = page.playlist,
        songs = songs,
        songsContinuation = null,
        continuation = page.continuation
    )
}

@JvmName("completedPlaylist")
suspend fun Result<LibraryPage>.completed(): Result<LibraryPage> = runCatching {
    val page = getOrThrow()
    val items = page.items.toMutableList()
    var continuation = page.continuation
    val seenContinuations = mutableSetOf<String>()
    var requestCount = 0
    val maxRequests = 50
    var consecutiveEmptyResponses = 0
    
    while (continuation != null && requestCount < maxRequests) {
        if (continuation in seenContinuations) {
            break
        }
        seenContinuations.add(continuation)
        requestCount++
        
        val continuationPage = YouTube.libraryContinuation(continuation).getOrNull() ?: break
        
        if (continuationPage.items.isEmpty()) {
            consecutiveEmptyResponses++
            if (consecutiveEmptyResponses >= 2) break
        } else {
            consecutiveEmptyResponses = 0
            items += continuationPage.items
        }
        
        continuation = continuationPage.continuation
    }
    LibraryPage(
        items = items,
        continuation = null
    )
}

fun ByteArray.toHex(): String = joinToString(separator = "") { eachByte -> "%02x".format(eachByte) }

fun sha1(str: String): String = MessageDigest.getInstance("SHA-1").digest(str.toByteArray()).toHex()

fun parseCookieString(cookie: String): Map<String, String> =
    cookie.split("; ")
        .filter { it.isNotEmpty() }
        .mapNotNull { part ->
            val splitIndex = part.indexOf('=')
            if (splitIndex == -1) null
            else part.substring(0, splitIndex) to part.substring(splitIndex + 1)
        }
        .toMap()

fun String.parseTime(): Int? {
    try {
        val parts = split(":").map { it.toInt() }
        if (parts.size == 2) {
            return parts[0] * 60 + parts[1]
        }
        if (parts.size == 3) {
            return parts[0] * 3600 + parts[1] * 60 + parts[2]
        }
    } catch (e: Exception) {
        return null
    }
    return null
}

fun isPrivateId(browseId: String): Boolean {
    return browseId.contains("privately")
}
