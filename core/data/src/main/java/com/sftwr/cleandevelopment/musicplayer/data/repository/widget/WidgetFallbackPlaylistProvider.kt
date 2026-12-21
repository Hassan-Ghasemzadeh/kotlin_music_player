package com.sftwr.cleandevelopment.musicplayer.data.repository.widget

import com.sftwr.cleandevelopment.musicplayer.data.repository.WidgetSampleDataProvider
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song

/**
 * Isolated provider and fallback playlist navigator for initial widget previews.
 */
internal class WidgetFallbackPlaylistProvider {
    val samplePlaylist: List<Song> get() = WidgetSampleDataProvider.samplePlaylist
    private var currentPlaylistIndex = 0

    val initialSong: Song get() = samplePlaylist.firstOrNull() ?: WidgetSampleDataProvider.samplePlaylist[0]

    fun hasNext(isShuffleEnabled: Boolean): Boolean {
        if (isShuffleEnabled && samplePlaylist.size > 1) return true
        return currentPlaylistIndex < samplePlaylist.size - 1
    }

    fun hasPrevious(isShuffleEnabled: Boolean): Boolean {
        if (isShuffleEnabled && samplePlaylist.size > 1) return true
        return currentPlaylistIndex > 0
    }

    fun getNextSong(isShuffleEnabled: Boolean): Song {
        if (currentPlaylistIndex < samplePlaylist.size - 1) {
            currentPlaylistIndex++
        } else if (isShuffleEnabled && samplePlaylist.size > 1) {
            currentPlaylistIndex = (currentPlaylistIndex + 1) % samplePlaylist.size
        }
        return samplePlaylist[currentPlaylistIndex]
    }

    fun getPreviousSong(isShuffleEnabled: Boolean): Song {
        if (currentPlaylistIndex > 0) {
            currentPlaylistIndex--
        } else if (isShuffleEnabled && samplePlaylist.size > 1) {
            currentPlaylistIndex = if (currentPlaylistIndex - 1 < 0) samplePlaylist.size - 1 else currentPlaylistIndex - 1
        }
        return samplePlaylist[currentPlaylistIndex]
    }
}
