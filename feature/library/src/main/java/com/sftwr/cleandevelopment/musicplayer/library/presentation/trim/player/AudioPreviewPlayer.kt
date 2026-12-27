package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Isolated preview player contract to audition trim selections without modifying the user's playback queue.
 */
interface AudioPreviewPlayer {
    val isPlaying: StateFlow<Boolean>
    val currentPosition: StateFlow<Long>
    val isLooping: StateFlow<Boolean>

    fun prepare(uriString: String, startMs: Long, endMs: Long)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun updateTrimRange(startMs: Long, endMs: Long)
    fun setLooping(enabled: Boolean)
    fun release()
}

class AudioTrimPreviewPlayerImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : AudioPreviewPlayer {

    private var exoPlayer: ExoPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var tickerJob: Job? = null

    private var trimStartMs: Long = 0L
    private var trimEndMs: Long = 0L

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    override val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _isLooping = MutableStateFlow(true)
    override val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    override fun prepare(uriString: String, startMs: Long, endMs: Long) {
        release()
        trimStartMs = startMs
        trimEndMs = endMs

        val player = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            prepare()
            seekTo(startMs)
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                    if (playing) {
                        startTicker()
                    } else {
                        stopTicker()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        onTrimBoundaryReached()
                    }
                }
            })
        }
        exoPlayer = player
        _currentPosition.value = startMs
    }

    override fun play() {
        val player = exoPlayer ?: return
        val current = player.currentPosition
        if (current < trimStartMs || current >= trimEndMs) {
            player.seekTo(trimStartMs)
        }
        player.play()
    }

    override fun pause() {
        exoPlayer?.pause()
        stopTicker()
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(trimStartMs, trimEndMs)
        _currentPosition.value = clamped
        exoPlayer?.seekTo(clamped)
    }

    override fun updateTrimRange(startMs: Long, endMs: Long) {
        trimStartMs = startMs
        trimEndMs = endMs
        val player = exoPlayer ?: return
        val current = player.currentPosition
        if (current < startMs) {
            seekTo(startMs)
        } else if (current > endMs) {
            seekTo(endMs)
        }
    }

    override fun setLooping(enabled: Boolean) {
        _isLooping.value = enabled
    }

    override fun release() {
        stopTicker()
        exoPlayer?.stop()
        exoPlayer?.release()
        exoPlayer = null
        _isPlaying.value = false
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                val player = exoPlayer ?: break
                val pos = player.currentPosition
                _currentPosition.value = pos

                if (pos >= trimEndMs) {
                    onTrimBoundaryReached()
                }
                delay(30L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun onTrimBoundaryReached() {
        if (_isLooping.value) {
            exoPlayer?.seekTo(trimStartMs)
            _currentPosition.value = trimStartMs
            exoPlayer?.play()
        } else {
            exoPlayer?.pause()
            exoPlayer?.seekTo(trimStartMs)
            _currentPosition.value = trimStartMs
            stopTicker()
        }
    }
}
