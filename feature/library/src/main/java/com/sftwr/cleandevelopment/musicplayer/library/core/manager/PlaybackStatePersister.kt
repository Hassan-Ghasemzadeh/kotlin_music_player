package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import com.sftwr.cleandevelopment.musicplayer.domain.di.IoDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.model.LastPlayedSongState
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.WidgetMusicRepository
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Manages persisting playback state to preferences and synchronizing with AppWidget repository
 * with debouncing to prevent main-thread event loops and Glance IPC storms during rapid playback actions.
 */
internal class PlaybackStatePersister @Inject constructor(
    private val songPreferencesRepository: SongPreferencesRepository,
    private val widgetMusicRepository: WidgetMusicRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope: CoroutineScope = CoroutineScope(ioDispatcher + SupervisorJob())
    private var syncJob: Job? = null

    fun saveCurrentPlaybackState(
        song: SongUiModel?,
        positionMs: Long,
        isPlayingState: Boolean,
        isShuffleState: Boolean,
        hasNextState: Boolean,
        hasPreviousState: Boolean,
    ) {
        if (song == null) return
        val songIdLong = song.id.toLongOrNull() ?: -1L
        val durMs = if (song.durationInMs > 0L) song.durationInMs else 0L

        val lastPlayedState = LastPlayedSongState(
            songId = song.id,
            title = song.title,
            artist = song.artist,
            uri = song.uri,
            duration = song.duration,
            durationInMs = song.durationInMs,
            positionMs = positionMs,
            album = song.album,
            albumId = song.albumId,
            albumArtUri = song.albumArtUri.orEmpty(),
            year = song.year,
            genre = song.genre,
        )

        syncJob?.cancel()
        syncJob = scope.launch(ioDispatcher) {
            // 80ms debounce to conflate rapid listener events
            delay(80L)
            songPreferencesRepository.saveLastPlayedSong(lastPlayedState)

            runCatching {
                widgetMusicRepository.syncPlaybackState(
                    songId = songIdLong,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    albumArtUri = song.albumArtUri,
                    isPlaying = isPlayingState,
                    positionMs = positionMs,
                    durationMs = if (durMs > 1L) durMs else 0L,
                    isShuffle = isShuffleState,
                    isFavorite = song.isFavorite,
                    hasNext = hasNextState,
                    hasPrevious = hasPreviousState,
                )
            }
        }
    }

    suspend fun getLastPlayedSong(): LastPlayedSongState? {
        return withContext(ioDispatcher) {
            songPreferencesRepository.getLastPlayedSong()
        }
    }

    suspend fun getLastPlayedSongId(): String? {
        return songPreferencesRepository.getLastPlayedSongId()
    }

    suspend fun clearLastPlayedSongId() {
        songPreferencesRepository.clearLastPlayedSongId()
    }
}
