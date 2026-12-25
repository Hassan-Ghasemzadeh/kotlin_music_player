package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Listener delegate handling Media3 ExoPlayer event callbacks cleanly.
 */
@OptIn(UnstableApi::class)
internal class PlayerEventListenerDelegate(
    private val audioFxController: AudioFxController,
    private val crossfadeCoordinator: PlayerCrossfadeCoordinator,
    private val playlistRepository: PlaylistRepository,
    private val playerScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val runOnMainThread: (() -> Unit) -> Unit,
) : Player.Listener {

    companion object {
        private const val TAG = "PlayerEventListenerDelegate"
    }

    private var lastRecordedId: String? = null

    private var onPlayerErrorStateReset: (() -> Unit)? = null
    private var onAudioSessionIdUpdated: ((Int) -> Unit)? = null
    private var onUpdateIsPlayingState: (() -> Unit)? = null
    private var onSaveCurrentPlaybackState: (() -> Unit)? = null
    private var currentSongSupplier: (() -> SongUiModel?)? = null
    private var onCurrentSongChanged: ((SongUiModel) -> Unit)? = null
    private var activeQueueSupplier: (() -> List<SongUiModel>)? = null
    private var isSettingQueueSupplier: (() -> Boolean)? = null
    private var loadArtworkForIndex: ((Int) -> Unit)? = null
    private var checkAndPlayNextOrStop: (() -> Unit)? = null
    private var onSkipAvailabilityChanged: (() -> Unit)? = null

    fun initialize(
        onPlayerErrorStateReset: () -> Unit,
        onAudioSessionIdUpdated: (Int) -> Unit,
        onUpdateIsPlayingState: () -> Unit,
        onSaveCurrentPlaybackState: () -> Unit,
        currentSongSupplier: () -> SongUiModel?,
        onCurrentSongChanged: (SongUiModel) -> Unit,
        activeQueueSupplier: () -> List<SongUiModel>,
        isSettingQueueSupplier: () -> Boolean,
        loadArtworkForIndex: (Int) -> Unit,
        checkAndPlayNextOrStop: () -> Unit,
        onSkipAvailabilityChanged: (() -> Unit)? = null,
    ) {
        this.onPlayerErrorStateReset = onPlayerErrorStateReset
        this.onAudioSessionIdUpdated = onAudioSessionIdUpdated
        this.onUpdateIsPlayingState = onUpdateIsPlayingState
        this.onSaveCurrentPlaybackState = onSaveCurrentPlaybackState
        this.currentSongSupplier = currentSongSupplier
        this.onCurrentSongChanged = onCurrentSongChanged
        this.activeQueueSupplier = activeQueueSupplier
        this.isSettingQueueSupplier = isSettingQueueSupplier
        this.loadArtworkForIndex = loadArtworkForIndex
        this.checkAndPlayNextOrStop = checkAndPlayNextOrStop
        this.onSkipAvailabilityChanged = onSkipAvailabilityChanged
    }

    override fun onPlayerError(error: PlaybackException) {
        Log.e(TAG, "ExoPlayer playback error caught cleanly: ${error.message}", error)
        runOnMainThread {
            onPlayerErrorStateReset?.invoke()
            runCatching {
                crossfadeCoordinator.currentPlayer.prepare()
            }
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        if (audioSessionId > 0) {
            onAudioSessionIdUpdated?.invoke(audioSessionId)
        }
        audioFxController.attachAudioFxSession(audioSessionId)
    }

    override fun onIsPlayingChanged(isPlayingState: Boolean) {
        onUpdateIsPlayingState?.invoke()
        onSaveCurrentPlaybackState?.invoke()
        if (isPlayingState) {
            val sessionId = crossfadeCoordinator.exoPlayer.audioSessionId
            if (sessionId > 0) {
                onAudioSessionIdUpdated?.invoke(sessionId)
            }
            audioFxController.attachAudioFxSession(sessionId)
            currentSongSupplier?.invoke()?.let { song ->
                recordSongPlayedIfNeeded(song, isPlaying = true)
            }
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        onSkipAvailabilityChanged?.invoke()
        if (isSettingQueueSupplier?.invoke() == true || crossfadeCoordinator.isCrossfading) return
        val exoPlayer = crossfadeCoordinator.exoPlayer
        audioFxController.attachAudioFxSession(exoPlayer.audioSessionId)
        val activeQueue = activeQueueSupplier?.invoke() ?: emptyList()
        val currentIndex = exoPlayer.currentMediaItemIndex
        if (currentIndex in activeQueue.indices) {
            val song = activeQueue[currentIndex]
            val isSongChanged = currentSongSupplier?.invoke()?.id != song.id
            onCurrentSongChanged?.invoke(song)
            if (isSongChanged) {
                loadArtworkForIndex?.invoke(currentIndex)
                onSaveCurrentPlaybackState?.invoke()
            }
            recordSongPlayedIfNeeded(song, isPlaying = exoPlayer.isPlaying)
        }
    }

    override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
        onSkipAvailabilityChanged?.invoke()
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        onSkipAvailabilityChanged?.invoke()
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        onSkipAvailabilityChanged?.invoke()
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        onUpdateIsPlayingState?.invoke()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        onUpdateIsPlayingState?.invoke()
        if (playbackState == Player.STATE_ENDED && !crossfadeCoordinator.isCrossfading) {
            checkAndPlayNextOrStop?.invoke()
        }
    }

    private fun recordSongPlayedIfNeeded(song: SongUiModel, isPlaying: Boolean) {
        if (isPlaying && lastRecordedId != song.id) {
            lastRecordedId = song.id
            song.id.toLongOrNull()?.let { songId ->
                playerScope.launch(ioDispatcher) {
                    playlistRepository.recordSongPlayed(songId)
                }
            }
        }
    }
}
