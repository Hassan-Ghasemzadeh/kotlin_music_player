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
import com.sftwr.cleandevelopment.musicplayer.model.TrimResult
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
    fun `adjustStartMs and adjustEndMs update trim range`() = runTest {
        viewModel.loadTrackDetails(1L)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.adjustStartMs(5000L)
        assertEquals(5000L, viewModel.uiState.value.trimRange.startMs)

        viewModel.adjustEndMs(-10000L)
        assertEquals(170000L, viewModel.uiState.value.trimRange.endMs)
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
    override val isPlaying: StateFlow<Boolean> = MutableStateFlow(false)
    override val currentPosition: StateFlow<Long> = MutableStateFlow(0L)
    override val isLooping: StateFlow<Boolean> = MutableStateFlow(true)
    override fun prepare(uriString: String, startMs: Long, endMs: Long) {}
    override fun play() {}
    override fun pause() {}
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
