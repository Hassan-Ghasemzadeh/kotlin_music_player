package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.domain.model.ReplayGainMode
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Manages dual ExoPlayer crossfading transitions, volume levels, ReplayGain multipliers,
 * and playback speed/pitch parameters.
 */
@OptIn(UnstableApi::class)
internal class PlayerCrossfadeCoordinator(
    val playerA: ExoPlayer,
    val playerB: ExoPlayer,
    private val playerScope: CoroutineScope,
    private val runOnMainThread: (() -> Unit) -> Unit,
) {
    companion object {
        private const val TAG = "PlayerCrossfadeCoordinator"
        private const val DEFAULT_REPLAY_GAIN_MULTIPLIER = 1.0f
        private const val TRACK_REPLAY_GAIN_MULTIPLIER = 0.90f
        private const val ALBUM_REPLAY_GAIN_MULTIPLIER = 0.85f
        private const val CROSSFADE_MONITOR_DELAY_MS = 100L
        private const val CROSSFADE_RAMP_INTERVAL_MS = 20L
        private const val DEFAULT_SPEED = 1.0f
        private const val MIN_SPEED = 0.25f
        private const val MAX_SPEED = 4.0f
    }

    var currentPlayer: ExoPlayer = playerA
        private set
    var nextPlayer: ExoPlayer = playerB
        private set

    val exoPlayer = CrossfadeForwardingPlayer(playerA)

    @Volatile
    var isCrossfading = false
        private set

    private var crossfadeJob: Job? = null
    private var crossfadeRampJob: Job? = null

    var currentReplayGainMode = ReplayGainMode.OFF

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var userMasterVolume = 1.0f
    private var leftChannelMultiplier = 1.0f
    private var rightChannelMultiplier = 1.0f

    @Volatile
    var crossfadeDurationSeconds = 0

    fun setVolume(vol: Float) {
        runOnMainThread {
            val clamped = vol.coerceIn(0f, 1f)
            userMasterVolume = clamped
            _volume.value = clamped
            setPlayerVolume(currentPlayer, 1.0f)
            if (isCrossfading) {
                setPlayerVolume(nextPlayer, 1.0f)
            }
        }
    }

    fun setStereoVolumeBalance(left: Float, right: Float) {
        runOnMainThread {
            leftChannelMultiplier = left.coerceIn(0f, 1f)
            rightChannelMultiplier = right.coerceIn(0f, 1f)
            setPlayerVolume(currentPlayer, 1.0f)
            if (isCrossfading) {
                setPlayerVolume(nextPlayer, 1.0f)
            }
        }
    }

    val replayGainMultiplier: Float
        get() = when (currentReplayGainMode) {
            ReplayGainMode.OFF -> DEFAULT_REPLAY_GAIN_MULTIPLIER
            ReplayGainMode.TRACK -> TRACK_REPLAY_GAIN_MULTIPLIER
            ReplayGainMode.ALBUM -> ALBUM_REPLAY_GAIN_MULTIPLIER
        }

    fun setPlayerVolume(player: ExoPlayer, volume: Float) {
        val balanceFactor = (leftChannelMultiplier + rightChannelMultiplier) / 2.0f
        player.volume = (volume * userMasterVolume * replayGainMultiplier * balanceFactor).coerceIn(0f, 1f)
    }

    fun pauseAllPlayersInternal() {
        playerA.playWhenReady = false
        playerB.playWhenReady = false
        playerA.pause()
        playerB.pause()
        if (isCrossfading) {
            nextPlayer.playWhenReady = false
            nextPlayer.pause()
        }
    }

    fun isPlayerActive(player: ExoPlayer): Boolean {
        val state = player.playbackState
        return player.playWhenReady && (state != Player.STATE_ENDED) && (state != Player.STATE_IDLE)
    }

    fun cancelCrossfade(onUpdateIsPlayingState: () -> Unit) {
        crossfadeRampJob?.cancel()
        crossfadeRampJob = null
        if (isCrossfading) {
            isCrossfading = false
            runOnMainThread {
                nextPlayer.pause()
                nextPlayer.clearMediaItems()
                setPlayerVolume(nextPlayer, 1.0f)
                setPlayerVolume(currentPlayer, 1.0f)
                onUpdateIsPlayingState()
            }
        } else {
            runOnMainThread {
                setPlayerVolume(currentPlayer, 1.0f)
                setPlayerVolume(nextPlayer, 1.0f)
                onUpdateIsPlayingState()
            }
        }
    }

    fun getNextTrackIndex(activeQueue: List<SongUiModel>): Int {
        if (activeQueue.isEmpty()) return -1
        if (currentPlayer.repeatMode == Player.REPEAT_MODE_ONE) {
            return currentPlayer.currentMediaItemIndex
        }
        val nextIdx = currentPlayer.nextMediaItemIndex
        return if ((nextIdx != C.INDEX_UNSET) && (nextIdx in activeQueue.indices)) {
            nextIdx
        } else {
            -1
        }
    }

    fun startCrossfadeVolumeMonitor(
        isPlayingSupplier: () -> Boolean,
        activeQueueSupplier: () -> List<SongUiModel>,
        artworkCacheSupplier: () -> Map<String, ByteArray>,
        isAlbumArtworkEnabledSupplier: () -> Boolean,
        requestAudioFocus: () -> Boolean,
        startPlaybackService: () -> Unit,
        onCurrentSongChanged: (SongUiModel) -> Unit,
        onUpdateIsPlayingState: () -> Unit,
        loadArtworkForIndex: (Int) -> Unit,
        attachCurrentPlayerAudioFxSession: () -> Unit,
    ) {
        crossfadeJob?.cancel()
        if (crossfadeDurationSeconds <= 0) {
            cancelCrossfade(onUpdateIsPlayingState)
            return
        }
        crossfadeJob = playerScope.launch {
            while (isPlayingSupplier() && (crossfadeDurationSeconds > 0)) {
                if (currentPlayer.isPlaying && !isCrossfading) {
                    val durationMs = currentPlayer.duration
                    val positionMs = currentPlayer.currentPosition
                    val crossfadeDurationMs = crossfadeDurationSeconds * 1000L

                    if ((durationMs > 0L) && (crossfadeDurationMs > 0L)) {
                        val remainingMs = durationMs - positionMs
                        val effectiveCrossfadeMs = minOf(crossfadeDurationMs, durationMs / 2)

                        if (remainingMs in 1..effectiveCrossfadeMs) {
                            val activeQueue = activeQueueSupplier()
                            val nextIndex = getNextTrackIndex(activeQueue)
                            if (nextIndex != -1 && nextIndex in activeQueue.indices) {
                                triggerCrossfade(
                                    nextIndex = nextIndex,
                                    fadeDurationMs = effectiveCrossfadeMs,
                                    activeQueue = activeQueue,
                                    artworkCache = artworkCacheSupplier(),
                                    isAlbumArtworkEnabled = isAlbumArtworkEnabledSupplier(),
                                    requestAudioFocus = requestAudioFocus,
                                    startPlaybackService = startPlaybackService,
                                    onCurrentSongChanged = onCurrentSongChanged,
                                    onUpdateIsPlayingState = onUpdateIsPlayingState,
                                    loadArtworkForIndex = loadArtworkForIndex,
                                    attachCurrentPlayerAudioFxSession = attachCurrentPlayerAudioFxSession,
                                )
                            }
                            delay(CROSSFADE_MONITOR_DELAY_MS.milliseconds)
                        } else if (remainingMs > effectiveCrossfadeMs + 2000L) {
                            val sleepMs = (remainingMs - effectiveCrossfadeMs - 1000L).coerceIn(200L, 1500L)
                            delay(sleepMs.milliseconds)
                        } else {
                            delay(CROSSFADE_MONITOR_DELAY_MS.milliseconds)
                        }
                    } else {
                        delay(500L.milliseconds)
                    }
                } else {
                    delay(500L.milliseconds)
                }
            }
        }
    }

    private fun triggerCrossfade(
        nextIndex: Int,
        fadeDurationMs: Long,
        activeQueue: List<SongUiModel>,
        artworkCache: Map<String, ByteArray>,
        isAlbumArtworkEnabled: Boolean,
        requestAudioFocus: () -> Boolean,
        startPlaybackService: () -> Unit,
        onCurrentSongChanged: (SongUiModel) -> Unit,
        onUpdateIsPlayingState: () -> Unit,
        loadArtworkForIndex: (Int) -> Unit,
        attachCurrentPlayerAudioFxSession: () -> Unit,
    ) {
        if (isCrossfading) return
        val nextSong = activeQueue.getOrNull(nextIndex) ?: return
        isCrossfading = true

        val mediaItems = activeQueue.map { song ->
            val artBytes = artworkCache[song.id]
            song.toMediaItem(isAlbumArtworkEnabled = isAlbumArtworkEnabled, artworkBytes = artBytes)
        }

        runOnMainThread {
            requestAudioFocus()
            setPlayerVolume(nextPlayer, 0.0f)
            nextPlayer.repeatMode = currentPlayer.repeatMode
            nextPlayer.shuffleModeEnabled = currentPlayer.shuffleModeEnabled
            nextPlayer.playbackParameters = currentPlayer.playbackParameters
            nextPlayer.skipSilenceEnabled = currentPlayer.skipSilenceEnabled
            nextPlayer.setMediaItems(mediaItems, nextIndex, 0L)
            nextPlayer.prepare()
            nextPlayer.play()
            startPlaybackService()

            val fadingOutPlayer = currentPlayer
            currentPlayer = nextPlayer
            nextPlayer = fadingOutPlayer

            exoPlayer.setDelegate(currentPlayer)

            onCurrentSongChanged(nextSong)
            onUpdateIsPlayingState()
            loadArtworkForIndex(nextIndex)

            attachCurrentPlayerAudioFxSession()

            crossfadeRampJob?.cancel()
            crossfadeRampJob = playerScope.launch {
                val startTime = System.currentTimeMillis()
                while (isCrossfading) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val progress = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)

                    runOnMainThread {
                        setPlayerVolume(fadingOutPlayer, 1.0f - progress)
                        setPlayerVolume(currentPlayer, progress)
                        onUpdateIsPlayingState()
                    }

                    if (progress >= 1.0f) break
                    delay(CROSSFADE_RAMP_INTERVAL_MS.milliseconds)
                }

                runOnMainThread {
                    if (isCrossfading) {
                        completeCrossfadeTransition(fadingOutPlayer, onUpdateIsPlayingState, attachCurrentPlayerAudioFxSession)
                    }
                }
            }
        }
    }

    private fun completeCrossfadeTransition(
        fadingOutPlayer: ExoPlayer,
        onUpdateIsPlayingState: () -> Unit,
        attachCurrentPlayerAudioFxSession: () -> Unit,
    ) {
        setPlayerVolume(fadingOutPlayer, 0.0f)
        fadingOutPlayer.pause()
        setPlayerVolume(fadingOutPlayer, 1.0f)

        setPlayerVolume(currentPlayer, 1.0f)
        isCrossfading = false

        onUpdateIsPlayingState()

        attachCurrentPlayerAudioFxSession()

        runCatching {
            val playerTag = if (currentPlayer === playerA) "PlayerA" else "PlayerB"
            Log.d(
                TAG,
                "Crossfade completion settled: activePlayer=$playerTag, index=${exoPlayer.currentMediaItemIndex}, count=${exoPlayer.mediaItemCount}, canPrev=${exoPlayer.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)}, canNext=${exoPlayer.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)}"
            )
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val safeSpeed = if (speed.isNaN() || speed <= 0f) DEFAULT_SPEED else speed.coerceIn(MIN_SPEED, MAX_SPEED)
        val safePitch = if (pitch.isNaN() || pitch <= 0f) DEFAULT_SPEED else pitch.coerceIn(MIN_SPEED, MAX_SPEED)
        runOnMainThread {
            runCatching {
                exoPlayer.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
                if (isCrossfading) {
                    nextPlayer.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
                }
                Log.d(TAG, "Successfully updated playback parameters: speed=$safeSpeed, pitch=$safePitch")
            }.onFailure { e ->
                Log.e(TAG, "Failed to update playback parameters: speed=$safeSpeed, pitch=$safePitch", e)
            }
        }
    }

    fun cancelCrossfadeMonitorOnly() {
        crossfadeJob?.cancel()
        crossfadeJob = null
    }

    fun stopCoordinator() {
        crossfadeJob?.cancel()
        crossfadeRampJob?.cancel()
        crossfadeJob = null
        crossfadeRampJob = null
        isCrossfading = false
    }
}
