package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import com.sftwr.cleandevelopment.musicplayer.domain.di.IoDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.di.MainDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.library.core.util.formatTime
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

/**
 * Delegate managing extraction, caching, and async loading of song artwork bytes.
 */
internal class ArtworkCacheManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val artworkScope: CoroutineScope = CoroutineScope(ioDispatcher + SupervisorJob())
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
                withContext(mainDispatcher) {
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
    val effectiveUri = when {
        contentUri.isNotBlank() -> contentUri
        path.startsWith("content://") || path.startsWith("file://") || path.startsWith("http") -> path
        path.isNotBlank() -> android.net.Uri.fromFile(java.io.File(path)).toString()
        else -> ""
    }
    return SongUiModel(
        id = id.toString(),
        title = title,
        artist = artist,
        duration = duration.formatTime(),
        uri = effectiveUri,
        year = year,
        album = album,
        genre = genre,
        albumId = albumId,
        albumArtUri = albumArtUri,
        isFavorite = isFavorite,
        durationInMs = duration,
    )
}

@OptIn(UnstableApi::class)
internal fun SongUiModel.toMediaItem(
    isAlbumArtworkEnabled: Boolean = true,
    artworkBytes: ByteArray? = null,
): MediaItem {
    val artUri = if (isAlbumArtworkEnabled && !albumArtUri.isNullOrBlank()) albumArtUri.toUri() else null
    val effectiveArtworkBytes = if (isAlbumArtworkEnabled) artworkBytes else null
    val mediaUri = when {
        uri.startsWith("content://") || uri.startsWith("file://") || uri.startsWith("http") -> uri.toUri()
        uri.isNotBlank() -> android.net.Uri.fromFile(java.io.File(uri))
        else -> android.net.Uri.EMPTY
    }

    return MediaItem.Builder()
        .setUri(mediaUri)
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setIsPlayable(true)
                .apply {
                    if (durationInMs > 0) {
                        setDurationMs(durationInMs)
                    }
                    if (effectiveArtworkBytes != null) {
                        setArtworkData(
                            effectiveArtworkBytes,
                            MediaMetadata.PICTURE_TYPE_FRONT_COVER,
                        )
                    } else if (artUri != null) {
                        setArtworkUri(artUri)
                    }
                }
                .build(),
        )
        .build()
}
