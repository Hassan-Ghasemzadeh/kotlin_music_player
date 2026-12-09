package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.util.concurrent.ConcurrentHashMap

/**
 * Manages extraction, caching, and async loading of song artwork bytes,
 * as well as data conversions to MediaItem and SongUiModel.
 */
internal class PlayerArtworkManager(
    private val context: Context,
    private val artworkScope: CoroutineScope,
) {
    val artworkCache = ConcurrentHashMap<String, ByteArray>()
    private var artworkJob: Job? = null

    fun loadArtworkBytes(song: SongUiModel): ByteArray? {
        artworkCache[song.id]?.let { return it }

        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, song.uri.toUri())
                retriever.embeddedPicture
            } finally {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    retriever.close()
                } else {
                    retriever.release()
                }
            }
        }.getOrNull()?.also { bytes ->
            artworkCache[song.id] = bytes
        }
    }

    fun loadArtworkForIndex(
        index: Int,
        activeQueue: List<SongUiModel>,
        isAlbumArtworkEnabled: Boolean,
        currentMediaItemIndexSupplier: () -> Int,
        onArtworkLoaded: (index: Int, updatedMediaItem: MediaItem) -> Unit,
    ) {
        artworkJob?.cancel()
        val song = activeQueue.getOrNull(index) ?: return
        if (artworkCache.containsKey(song.id)) return
        artworkJob = artworkScope.launch {
            val artBytes = loadArtworkBytes(song)
            if (artBytes != null) {
                val updatedMediaItem = song.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = artBytes)
                withContext(Dispatchers.Main) {
                    if ((activeQueue.getOrNull(index) == song) && (currentMediaItemIndexSupplier() == index)) {
                        onArtworkLoaded(index, updatedMediaItem)
                    }
                }
            }
        }
    }

    fun cancelArtworkLoading() {
        artworkJob?.cancel()
        artworkJob = null
    }

    fun removeCache(songId: String) {
        artworkCache.remove(songId)
    }
}

internal fun Song.toUiModel(): SongUiModel {
    return SongUiModel(
        id = id.toString(),
        title = title,
        artist = artist,
        duration = duration.formatTime(),
        uri = path,
        year = year,
        album = album,
        genre = genre,
        albumId = albumId,
        albumArtUri = albumArtUri,
        isFavorite = isFavorite,
        durationInMs = duration,
    )
}

internal fun SongUiModel.toMediaItem(
    isAlbumArtworkEnabled: Boolean = true,
    artworkBytes: ByteArray? = null,
): MediaItem {
    val artUri = if (isAlbumArtworkEnabled) uri.toUri() else null
    val effectiveArtworkBytes = if (isAlbumArtworkEnabled) artworkBytes else null

    return MediaItem.Builder()
        .setUri(uri.toUri())
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .apply {
                    if (effectiveArtworkBytes != null) {
                        setArtworkData(
                            effectiveArtworkBytes,
                            MediaMetadata.PICTURE_TYPE_FRONT_COVER,
                        )
                    } else artUri?.let { setArtworkUri(it) }
                }
                .build(),
        )
        .build()
}
