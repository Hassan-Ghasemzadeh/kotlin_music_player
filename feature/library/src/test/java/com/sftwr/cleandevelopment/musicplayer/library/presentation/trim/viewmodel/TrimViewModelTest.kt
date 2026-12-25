package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ExtractWaveformUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetTrackAudioInfoUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.TrimAudioUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.ValidateTrimRangeUseCase
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.player.AudioPreviewPlayer
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption
import com.sftwr.cleandevelopment.musicplayer.model.TrackAudioInfo
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.WaveformScrollHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrimViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val mockGetTrackAudioInfoUseCase = createFakeGetTrackAudioInfoUseCase()
    private val mockExtractWaveformUseCase = createFakeExtractWaveformUseCase()
    private val validateTrimRangeUseCase = ValidateTrimRangeUseCase()
    private val mockTrimAudioUseCase = createFakeTrimAudioUseCase()
    private val fakePreviewPlayer = FakeAudioPreviewPlayer()
    private val fakePlayerController = FakePlayerController()

    private lateinit var viewModel: TrimViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val savedStateHandle = SavedStateHandle(mapOf("songId" to 1L))

        viewModel = TrimViewModel(
            getTrackAudioInfoUseCase = mockGetTrackAudioInfoUseCase,
            extractWaveformUseCase = mockExtractWaveformUseCase,
            validateTrimRangeUseCase = validateTrimRangeUseCase,
            trimAudioUseCase = mockTrimAudioUseCase,
            previewPlayer = fakePreviewPlayer,
            playerController = fakePlayerController,
            savedStateHandle = savedStateHandle
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadTrackDetails initializes UI state correctly`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.trackInfo)
        assertEquals("Sample Track", state.trackInfo?.title)
        assertEquals(0L, state.trimRange.startMs)
        assertEquals(180000L, state.trimRange.endMs)
    }

    @Test
    fun `adjustStartMs and adjustEndMs update trim range with clamping`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.adjustStartMs(5000L)
        assertEquals(5000L, viewModel.uiState.value.trimRange.startMs)

        viewModel.adjustEndMs(-10000L)
        assertEquals(170000L, viewModel.uiState.value.trimRange.endMs)

        // Test minimum trim duration guard and clamping
        viewModel.onStartMsChanged(169500L)
        assertTrue(viewModel.uiState.value.trimRange.startMs < viewModel.uiState.value.trimRange.endMs)
        assertTrue(viewModel.uiState.value.trimRange.durationMs >= 1000L)
    }

    @Test
    fun `resetTrimRange resets range zoom scroll playhead and feedback messages`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.adjustStartMs(10000L)
        viewModel.adjustEndMs(-10000L)
        viewModel.zoomIn()
        viewModel.updateScrollOffset(0.5f)
        viewModel.seekPreviewTo(15000L)

        viewModel.resetTrimRange()

        val state = viewModel.uiState.value
        assertEquals(0L, state.trimRange.startMs)
        assertEquals(180000L, state.trimRange.endMs)
        assertEquals(1.0f, state.zoomLevel)
        assertEquals(0.0f, state.scrollOffsetFraction)
        assertEquals(0L, state.playbackPositionMs)
        assertFalse(state.isPlayingPreview)
        assertNull(state.inlineHintMessage)
    }

    @Test
    fun `playSelection updates state and sets hint`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.playSelection()
        assertEquals("Playing selection range", viewModel.uiState.value.inlineHintMessage)
    }

    @Test
    fun `zoomIn and zoomOut clamp zoom level within bounds`() = runTest {
        assertEquals(1.0f, viewModel.uiState.value.zoomLevel)

        viewModel.zoomOut() // should stay at min 1.0f
        assertEquals(1.0f, viewModel.uiState.value.zoomLevel)

        viewModel.zoomIn()
        assertEquals(1.5f, viewModel.uiState.value.zoomLevel)
    }

    @Test
    fun `save options and filename updates UI state`() = runTest {
        viewModel.onOpenSaveDialog()
        assertTrue(viewModel.uiState.value.isSaveDialogOpen)

        viewModel.onSaveOptionSelected(SaveOption.RINGTONE)
        assertEquals(SaveOption.RINGTONE, viewModel.uiState.value.saveOption)

        viewModel.onCustomFileNameChanged("My_Ringtone")
        assertEquals("My_Ringtone", viewModel.uiState.value.customFileName)

        viewModel.onCloseSaveDialog()
        assertFalse(viewModel.uiState.value.isSaveDialogOpen)
    }

    @Test
    fun `updateScrollOffset updates scrollOffsetFraction when zoomed in`() = runTest {
        viewModel.zoomIn() // zoomLevel 1.5f
        viewModel.updateScrollOffset(0.4f)
        assertEquals(0.4f, viewModel.uiState.value.scrollOffsetFraction)

        viewModel.zoomOut() // zoomLevel 1.0f
        viewModel.updateScrollOffset(0.4f) // should be clamped to 0f when zoomLevel <= 1.0f
        assertEquals(0.0f, viewModel.uiState.value.scrollOffsetFraction)
    }

    @Test
    fun `toggleAutoFollow toggles autoFollowEnabled state`() = runTest {
        assertTrue(viewModel.uiState.value.autoFollowEnabled)
        viewModel.toggleAutoFollow()
        assertFalse(viewModel.uiState.value.autoFollowEnabled)
        viewModel.toggleAutoFollow()
        assertTrue(viewModel.uiState.value.autoFollowEnabled)
    }

    @Test
    fun `WaveformScrollHelper calculates restart scroll fraction and playhead centering correctly`() {
        val trimRange = TrimRange(startMs = 10000L, endMs = 50000L)
        val durationMs = 180000L
        val zoom = 2.0f
        val viewportWidth = 1000f

        val restartFraction = WaveformScrollHelper.calculateRestartScrollFraction(
            isLooping = true,
            trimRange = trimRange,
            totalDurationMs = durationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            isRtl = false
        )
        assertTrue(restartFraction in 0f..1f)

        val posFraction = WaveformScrollHelper.calculateScrollFractionForPosition(
            targetMs = 30000L,
            totalDurationMs = durationMs,
            zoomLevel = zoom,
            viewportWidthPx = viewportWidth,
            targetViewportFraction = 0.5f,
            isRtl = false
        )
        assertTrue(posFraction in 0f..1f)
    }

    @Test
    fun `WaveformScrollHelper shouldAutoFollowPlayhead respects gestures and cooldown`() {
        val zoom = 2.0f
        val isPlaying = true
        val autoFollow = true

        assertFalse(WaveformScrollHelper.shouldAutoFollowPlayhead(zoom, isPlaying, autoFollow, isGesturing = true, lastInteractionTimeMs = 0L))

        val recentTime = System.currentTimeMillis() - 500L
        assertFalse(WaveformScrollHelper.shouldAutoFollowPlayhead(zoom, isPlaying, autoFollow, isGesturing = false, lastInteractionTimeMs = recentTime, cooldownMs = 1200L))

        val oldTime = System.currentTimeMillis() - 2000L
        assertTrue(WaveformScrollHelper.shouldAutoFollowPlayhead(zoom, isPlaying, autoFollow, isGesturing = false, lastInteractionTimeMs = oldTime, cooldownMs = 1200L))
    }

    @Test
    fun `WaveformScrollHelper xToTime tap-to-seek handles LTR and RTL at 1x and 2_5x zoom`() {
        val durationMs = 100000L
        val viewportWidth = 1000f

        val timeLtr1x = WaveformScrollHelper.xToTime(500f, durationMs, viewportWidth, 0f, isRtl = false)
        assertEquals(50000L, timeLtr1x)

        val contentWidth = 2500f
        val maxScroll = 1500f
        val scrollOffset = 0.4f * maxScroll
        val timeLtr25x = WaveformScrollHelper.xToTime(200f, durationMs, contentWidth, scrollOffset, isRtl = false)
        assertTrue(timeLtr25x in 0L..durationMs)

        val timeRtl25x = WaveformScrollHelper.xToTime(200f, durationMs, contentWidth, scrollOffset, isRtl = true)
        assertTrue(timeRtl25x in 0L..durationMs)

        // Test NaN / zero duration guards
        val timeNaN = WaveformScrollHelper.xToTime(Float.NaN, durationMs, contentWidth, scrollOffset, isRtl = false)
        assertEquals(0L, timeNaN)

        val timeZeroDuration = WaveformScrollHelper.xToTime(500f, 0L, contentWidth, scrollOffset, isRtl = false)
        assertEquals(0L, timeZeroDuration)
    }

    @Test
    fun `seekPreviewTo updates playback position while paused and playing`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        // Seek while paused
        assertFalse(viewModel.uiState.value.isPlayingPreview)
        viewModel.seekPreviewTo(45000L)
        assertEquals(45000L, viewModel.uiState.value.playbackPositionMs)

        // Seek while playing
        viewModel.togglePlayPausePreview()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isPlayingPreview)

        viewModel.seekPreviewTo(90000L)
        assertEquals(90000L, viewModel.uiState.value.playbackPositionMs)
    }

    @Test
    fun `WaveformScrollHelper shouldCenterOnZoomIn detects when playhead is outside visible viewport`() {
        val durationMs = 100000L
        val viewportWidth = 1000f

        val shouldCenterFar = WaveformScrollHelper.shouldCenterOnZoomIn(
            zoomLevel = 2.5f,
            isPlaying = true,
            playbackPositionMs = 90000L,
            totalDurationMs = durationMs,
            viewportWidthPx = viewportWidth,
            scrollOffsetPx = 0f,
            isRtl = false
        )
        assertTrue(shouldCenterFar)
    }
}

// Fakes for testing
private fun createFakeGetTrackAudioInfoUseCase() = GetTrackAudioInfoUseCase(
    object : com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository {
        override suspend fun getTrackAudioInfo(songId: Long): TrackAudioInfo {
            return TrackAudioInfo(
                songId = songId,
                title = "Sample Track",
                artist = "Sample Artist",
                format = "MP3",
                sampleRate = 44100,
                bitrate = 320000,
                durationMs = 180000L,
                uri = "content://media/external/audio/media/1"
            )
        }

        override fun trimAudio(
            info: TrackAudioInfo,
            trimRange: com.sftwr.cleandevelopment.musicplayer.model.TrimRange,
            outputFileName: String,
            setAsRingtone: Boolean
        ) = flowOf(TrimResult.Success("content://media/trimmed/1", "/path/to/trimmed.mp3"))
    }
)

private fun createFakeExtractWaveformUseCase() = ExtractWaveformUseCase(
    object : com.sftwr.cleandevelopment.musicplayer.domain.repository.WaveformExtractor {
        override suspend fun extractWaveform(uri: String, sampleCount: Int): AudioWaveformData {
            return AudioWaveformData(List(sampleCount) { 0.5f })
        }
    }
)

private fun createFakeTrimAudioUseCase() = TrimAudioUseCase(
    object : com.sftwr.cleandevelopment.musicplayer.domain.repository.AudioTrimmerRepository {
        override suspend fun getTrackAudioInfo(songId: Long): TrackAudioInfo? = null
        override fun trimAudio(
            info: TrackAudioInfo,
            trimRange: com.sftwr.cleandevelopment.musicplayer.model.TrimRange,
            outputFileName: String,
            setAsRingtone: Boolean
        ) = flowOf(TrimResult.Success("content://media/trimmed/1", "/path/to/trimmed.mp3"))
    }
)

private class FakeAudioPreviewPlayer : AudioPreviewPlayer {
    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying
    override val currentPosition: StateFlow<Long> = MutableStateFlow(0L)
    override val isLooping: StateFlow<Boolean> = MutableStateFlow(true)
    override fun prepare(uriString: String, startMs: Long, endMs: Long) {}
    override fun play() { _isPlaying.value = true }
    override fun pause() { _isPlaying.value = false }
    override fun seekTo(positionMs: Long) {}
    override fun updateTrimRange(startMs: Long, endMs: Long) {}
    override fun setLooping(enabled: Boolean) {}
    override fun release() {}
}

private class FakePlayerController : PlayerController {
    override val currentSong = MutableStateFlow<com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel?>(null)
    override val isPlaying = MutableStateFlow(false)
    override fun togglePlayPause() {}
    override fun playNext() {}
    override fun playPrevious() {}
}
