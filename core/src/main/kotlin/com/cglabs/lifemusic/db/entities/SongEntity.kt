

package com.cglabs.lifemusic.db.entities

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.music.innertube.YouTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

@Immutable
@Entity(
    tableName = "song",
    indices = [
        Index(
            value = ["albumId"]
        )
    ]
)
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val duration: Int = -1, 
    val thumbnailUrl: String? = null,
    val albumId: String? = null,
    val albumName: String? = null,
    @ColumnInfo(defaultValue = "0")
    val explicit: Boolean = false,
    val year: Int? = null,
    val date: LocalDateTime? = null, 
    val dateModified: LocalDateTime? = null, 
    val liked: Boolean = false,
    val likedDate: LocalDateTime? = null,
    val totalPlayTime: Long = 0, 
    val inLibrary: LocalDateTime? = null,
    val dateDownload: LocalDateTime? = null,
    @ColumnInfo(name = "isLocal", defaultValue = false.toString())
    val isLocal: Boolean = false,
    val libraryAddToken: String? = null,
    val libraryRemoveToken: String? = null,
    @ColumnInfo(defaultValue = "0")
    val lyricsOffset: Int = 0,
    @ColumnInfo(defaultValue = true.toString())
    val romanizeLyrics: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val isDownloaded: Boolean = false,
    @ColumnInfo(name = "isUploaded", defaultValue = false.toString())
    val isUploaded: Boolean = false,
    @ColumnInfo(name = "isVideo", defaultValue = false.toString())
    val isVideo: Boolean = false
) {
    fun localToggleLike() = copy(
        liked = !liked,
        likedDate = if (!liked) LocalDateTime.now() else null,
    )

    fun toggleLike() = copy(
        liked = !liked,
        likedDate = if (!liked) LocalDateTime.now() else null,
        inLibrary = if (!liked) inLibrary ?: LocalDateTime.now() else inLibrary
    ).also {
        CoroutineScope(Dispatchers.IO).launch {
            // 2.1.1 · Tanda 0 (14-11): este es el segundo envio, suelto, de cada «me gusta». Se rastrea para medirlo.
            val que = if (!liked) "me gusta" else "quitar me gusta"
            YouTube.likeVideo(id, !liked)
                .onSuccess { android.util.Log.i("LifeMusicSync", "envio suelto $que $id «$title»: OK") }
                .onFailure { e ->
                    android.util.Log.i(
                        "LifeMusicSync",
                        "envio suelto $que $id «$title»: FALLO ${e.javaClass.simpleName}: ${e.message?.replace('\n', ' ')?.take(220)}",
                    )
                }
        }
    }

    fun toggleLibrary(syncToYouTube: Boolean = true) = copy(
        liked = if (inLibrary == null) liked else false,
        inLibrary = if (inLibrary == null) LocalDateTime.now() else null,
        likedDate = if (inLibrary == null) likedDate else null
    ).also {
        if (syncToYouTube) {
            CoroutineScope(Dispatchers.IO).launch {
                
                val addToLibrary = inLibrary == null
                YouTube.toggleSongLibrary(id, addToLibrary)
            }
        }
    }

    fun toggleUploaded() = copy(
        isUploaded = !isUploaded
    )
}
