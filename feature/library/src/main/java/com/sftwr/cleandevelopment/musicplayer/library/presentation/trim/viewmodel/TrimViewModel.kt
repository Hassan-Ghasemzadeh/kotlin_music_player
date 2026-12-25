package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ExtractWaveformUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetTrackAudioInfoUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.TrimAudioUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.TrimValidationResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ValidateTrimRangeUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.player.AudioPreviewPlayer
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.TimeFormatter
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.WaveformScrollHelper
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption
import com.sftwr.cleandevelopment.musicplayer.model.Screen
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class TrimViewModel @Inject constructor(
    private val getTrackAudioInfoUseCase: GetTrackAudioInfoUseCase,
    private val extractWaveformUseCase: ExtractWaveformUseCase,
    private val validateTrimRangeUseCase: ValidateTrimRangeUseCase,
    private val trimAudioUseCase: TrimAudioUseCase,
    private val previewPlayer: AudioPreviewPlayer,
    private val playerController: PlayerController,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(AudioTrimmerUiState())
    val uiState: StateFlow<AudioTrimmerUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<TrimUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentSongId: Long = -1L
    private var isScrubbing = false
    private var pendingSeekTargetMs: Long? = null
    private var scrubResetJob: Job? = null

    private var pendingRingtoneUri: String? = null
    private var lastSavedOutputUri: String? = null
    private var prevPlaybackPositionMs = 0L

    init {
        val songIdArg = savedStateHandle.get<Long>("songId")
        val navArgsSongId = try {
            savedStateHandle.toRoute<Screen.TrimScreen>().songId
        } catch (e: Exception) {
            songIdArg ?: -1L
        }
        currentSongId = if (navArgsSongId != -1L) navArgsSongId else (songIdArg ?: -1L)
        if (currentSongId != -1L) {
            loadTrackDetails(currentSongId)
        }

        observePreviewPlayer()
    }

    fun loadTrackDetails(songId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            playerController.pause()

            val info = getTrackAudioInfoUseCase(songId)
            if (info == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Track not found or unreadable"
                    )
                }
                return@launch
            }

            val defaultEnd = info.durationMs.coerceAtLeast(1000L)
            val initialRange = TrimRange(startMs = 0L, endMs = defaultEnd)
            val defaultFileName = "${info.title}_trimmed"

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isExtractingWaveform = true,
                    trackInfo = info,
                    trimRange = initialRange,
                    customFileName = defaultFileName,
                    playbackPositionMs = 0L
                )
            }

            previewPlayer.prepare(info.uri, initialRange.startMs, initialRange.endMs)

            val waveform = extractWaveformUseCase(info.uri)
            _uiState.update {
                it.copy(
                    isExtractingWaveform = false,
                    waveformData = waveform
                )
            }
        }
    }

    private fun observePreviewPlayer() {
        viewModelScope.launch {
            previewPlayer.isPlaying.collect { playing ->
                _uiState.update { it.copy(isPlayingPreview = playing) }
            }
        }

        viewModelScope.launch {
            previewPlayer.currentPosition.collect { pos ->
                if (!isScrubbing) {
                    val target = pendingSeekTargetMs
                    if (target == null || abs(pos - target) < 150L) {
                        pendingSeekTargetMs = null
                        val state = _uiState.value
                        val duration = state.trackInfo?.durationMs ?: 0L
                        val endMs = state.trimRange.endMs
                        val startMs = state.trimRange.startMs
                        val isLooping = state.isLooping
                        val zoom = state.zoomLevel

                        val isRestart = (prevPlaybackPositionMs >= endMs - 500L || (duration > 0L && prevPlaybackPositionMs >= duration - 500L)) &&
                                (pos <= startMs + 200L || pos < 200L)

                        val newScrollFraction = if (isRestart && zoom > 1.0f) {
                            WaveformScrollHelper.calculateRestartScrollFraction(
                                isLooping = isLooping,
                                trimRange = state.trimRange,
                                totalDurationMs = duration,
                                zoomLevel = zoom,
                                viewportWidthPx = 1000f
                            )
                        } else {
                            state.scrollOffsetFraction
                        }

                        prevPlaybackPositionMs = pos
                        _uiState.update {
                            it.copy(
                                playbackPositionMs = pos,
                                scrollOffsetFraction = if (isRestart) newScrollFraction else it.scrollOffsetFraction
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            previewPlayer.isLooping.collect { looping ->
                _uiState.update { it.copy(isLooping = looping) }
            }
        }
    }

    fun onStartMsChanged(newStartMs: Long) {
        val totalMs = _uiState.value.trackInfo?.durationMs ?: 0L
        val currentEnd = _uiState.value.trimRange.endMs
        val clampedStart = newStartMs.coerceIn(0L, max(0L, currentEnd - 1000L))
        val newRange = TrimRange(startMs = clampedStart, endMs = currentEnd)

        _uiState.update { it.copy(trimRange = newRange, inlineHintMessage = null) }
        previewPlayer.updateTrimRange(newRange.startMs, newRange.endMs)
    }

    fun onEndMsChanged(newEndMs: Long) {
        val totalMs = _uiState.value.trackInfo?.durationMs ?: 0L
        val currentStart = _uiState.value.trimRange.startMs
        val maxEnd = totalMs.coerceAtLeast(currentStart + 1000L)
        val clampedEnd = newEndMs.coerceIn(currentStart + 1000L, maxEnd)
        val newRange = TrimRange(startMs = currentStart, endMs = clampedEnd)

        _uiState.update { it.copy(trimRange = newRange, inlineHintMessage = null) }
        previewPlayer.updateTrimRange(newRange.startMs, newRange.endMs)
    }

    fun adjustStartMs(deltaMs: Long) {
        val currentStart = _uiState.value.trimRange.startMs
        onStartMsChanged(currentStart + deltaMs)
    }

    fun adjustEndMs(deltaMs: Long) {
        val currentEnd = _uiState.value.trimRange.endMs
        onEndMsChanged(currentEnd + deltaMs)
    }

    fun setStartToCurrentPosition() {
        val currentPos = _uiState.value.playbackPositionMs
        val currentEnd = _uiState.value.trimRange.endMs
        if (currentPos >= currentEnd - 1000L) {
            _uiState.update {
                it.copy(inlineHintMessage = "Start position must be before end position")
            }
            return
        }
        onStartMsChanged(currentPos)
        val formatted = TimeFormatter.formatMsToTimestamp(currentPos)
        _uiState.update {
            it.copy(inlineHintMessage = "Start time set to $formatted")
        }
    }

    fun setEndToCurrentPosition() {
        val currentPos = _uiState.value.playbackPositionMs
        val currentStart = _uiState.value.trimRange.startMs
        if (currentPos <= currentStart + 1000L) {
            _uiState.update {
                it.copy(inlineHintMessage = "End position must be after start position")
            }
            return
        }
        onEndMsChanged(currentPos)
        val formatted = TimeFormatter.formatMsToTimestamp(currentPos)
        _uiState.update {
            it.copy(inlineHintMessage = "End time set to $formatted")
        }
    }

    fun playSelection() {
        val startMs = _uiState.value.trimRange.startMs
        seekPreviewTo(startMs)
        if (!_uiState.value.isPlayingPreview) {
            previewPlayer.play()
        }
        _uiState.update { it.copy(inlineHintMessage = "Playing selection range") }
    }

    fun resetTrimRange() {
        val duration = _uiState.value.trackInfo?.durationMs ?: 0L
        val resetRange = TrimRange(startMs = 0L, endMs = duration.coerceAtLeast(1000L))
        previewPlayer.pause()
        previewPlayer.updateTrimRange(resetRange.startMs, resetRange.endMs)
        previewPlayer.seekTo(0L)
        _uiState.update {
            it.copy(
                trimRange = resetRange,
                zoomLevel = 1.0f,
                scrollOffsetFraction = 0.0f,
                playbackPositionMs = 0L,
                isPlayingPreview = false,
                inlineHintMessage = null,
                errorMessage = null
            )
        }
    }

    fun onReset() {
        resetTrimRange()
    }

    fun togglePlayPausePreview() {
        if (_uiState.value.isPlayingPreview) {
            previewPlayer.pause()
        } else {
            previewPlayer.play()
        }
    }

    fun stepBack1s() {
        val currentPos = _uiState.value.playbackPositionMs
        val newPos = (currentPos - 1000L).coerceAtLeast(0L)
        seekPreviewTo(newPos)
    }

    fun stepForward1s() {
        val currentPos = _uiState.value.playbackPositionMs
        val duration = _uiState.value.trackInfo?.durationMs ?: 0L
        val newPos = (currentPos + 1000L).coerceAtMost(duration)
        seekPreviewTo(newPos)
    }

    fun seekPreviewTo(positionMs: Long) {
        val duration = _uiState.value.trackInfo?.durationMs ?: 0L
        val clamped = positionMs.coerceIn(0L, duration)

        isScrubbing = true
        pendingSeekTargetMs = clamped
        _uiState.update { it.copy(playbackPositionMs = clamped) }

        previewPlayer.seekTo(clamped)

        scrubResetJob?.cancel()
        scrubResetJob = viewModelScope.launch {
            delay(250L.milliseconds)
            pendingSeekTargetMs = null
            isScrubbing = false
        }
    }

    fun toggleLooping() {
        val nextLooping = !_uiState.value.isLooping
        previewPlayer.setLooping(nextLooping)
    }

    fun zoomIn(focalFraction: Float = 0.5f) {
        val currentZoom = _uiState.value.zoomLevel
        val newZoom = (currentZoom + 0.5f).coerceAtMost(5.0f)
        applyZoomAndScroll(newZoom, focalFraction)
    }

    fun zoomOut(focalFraction: Float = 0.5f) {
        val currentZoom = _uiState.value.zoomLevel
        val newZoom = (currentZoom - 0.5f).coerceAtLeast(1.0f)
        applyZoomAndScroll(newZoom, focalFraction)
    }

    fun applyZoomAndScroll(newZoom: Float, focalFraction: Float = 0.5f) {
        val oldZoom = _uiState.value.zoomLevel
        val oldScroll = _uiState.value.scrollOffsetFraction

        val duration = _uiState.value.trackInfo?.durationMs ?: 1L
        val oldContentWidth = 1000f * oldZoom
        val oldViewportWidth = 1000f
        val oldMaxScroll = maxOf(0f, oldContentWidth - oldViewportWidth)
        val oldScrollPx = oldScroll * oldMaxScroll
        val focalX = (focalFraction * oldViewportWidth) + oldScrollPx
        val focalTime = (focalX / oldContentWidth * duration).toLong()

        val newContentWidth = 1000f * newZoom
        val newMaxScroll = maxOf(0f, newContentWidth - oldViewportWidth)
        val desiredScrollPx = (focalTime.toFloat() / duration * newContentWidth) - (focalFraction * oldViewportWidth)
        val newScroll = if (newMaxScroll <= 0f) 0f else (desiredScrollPx / newMaxScroll).coerceIn(0f, 1f)

        _uiState.update {
            it.copy(
                zoomLevel = newZoom,
                scrollOffsetFraction = newScroll
            )
        }
    }

    fun updateScrollOffset(newScroll: Float) {
        val clamped = if (_uiState.value.zoomLevel <= 1.0f) {
            0f
        } else {
            newScroll.coerceIn(0f, 1f)
        }
        _uiState.update {
            it.copy(scrollOffsetFraction = clamped)
        }
    }

    fun toggleAutoFollow() {
        _uiState.update { it.copy(autoFollowEnabled = !it.autoFollowEnabled) }
    }

    fun setAutoFollowEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoFollowEnabled = enabled) }
    }

    fun onOpenSaveDialog() {
        previewPlayer.pause()
        _uiState.update { it.copy(isSaveDialogOpen = true) }
    }

    fun onCloseSaveDialog() {
        _uiState.update { it.copy(isSaveDialogOpen = false) }
    }

    fun onSaveOptionSelected(option: SaveOption) {
        _uiState.update { it.copy(saveOption = option) }
    }

    fun onCustomFileNameChanged(name: String) {
        _uiState.update { it.copy(customFileName = name) }
    }

    fun saveTrimmedAudio() {
        val state = _uiState.value
        val info = state.trackInfo ?: return
        val range = state.trimRange

        val validation = validateTrimRangeUseCase(range, info.durationMs)
        if (validation is TrimValidationResult.Invalid) {
            viewModelScope.launch {
                _uiEvent.send(TrimUiEvent.ShowToast(validation.reason))
            }
            return
        }

        val isRingtone = (state.saveOption == SaveOption.RINGTONE)
        val fileName = state.customFileName.ifBlank { "${info.title}_trimmed" }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveProgress = 0.0f) }

            trimAudioUseCase(
                info = info,
                trimRange = range,
                outputFileName = fileName,
                setAsRingtone = isRingtone
            ).collect { result ->
                when (result) {
                    is TrimResult.InProgress -> {
                        _uiState.update { it.copy(saveProgress = result.progress) }
                    }
                    is TrimResult.Success -> {
                        _uiState.update { it.copy(isSaving = false, isSaveDialogOpen = false) }
                        lastSavedOutputUri = result.outputUri
                        if (state.saveOption == SaveOption.SHARE) {
                            _uiEvent.send(TrimUiEvent.ShareAudio(result.outputUri, fileName))
                        } else {
                            val msg = if (isRingtone) "Trimmed audio saved and set as ringtone!" else "Trimmed track saved successfully!"
                            _uiEvent.send(TrimUiEvent.ShowToast(msg))
                        }
                    }
                    is TrimResult.Error -> {
                        _uiState.update { it.copy(isSaving = false) }
                        if (isRingtone && (result.message.contains("permission", ignoreCase = true) || result.cause is SecurityException)) {
                            pendingRingtoneUri = lastSavedOutputUri
                            viewModelScope.launch {
                                _uiEvent.send(TrimUiEvent.RequestWriteSettingsPermission)
                            }
                        }
                        viewModelScope.launch {
                            _uiEvent.send(TrimUiEvent.ShowToast("Failed: ${result.message}"))
                        }
                    }
                }
            }
        }
    }

    fun checkPendingRingtoneOnResume(context: Context) {
        val uriStr = pendingRingtoneUri ?: return
        if (android.provider.Settings.System.canWrite(context)) {
            try {
                val uri = android.net.Uri.parse(uriStr)
                android.media.RingtoneManager.setActualDefaultRingtoneUri(context, android.media.RingtoneManager.TYPE_RINGTONE, uri)
                pendingRingtoneUri = null
                viewModelScope.launch {
                    _uiEvent.send(TrimUiEvent.ShowToast("Ring-tone set successfully!"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scrubResetJob?.cancel()
        previewPlayer.release()
    }
}

typealias AudioTrimmerViewModel = TrimViewModel
