package com.sftwr.cleandevelopment.musicplayer.library.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SkipPreviousUseCaseTest {

    private lateinit var fakePlayerController: FakePlayerController
    private lateinit var skipPreviousUseCase: SkipPreviousUseCase

    @Before
    fun setUp() {
        fakePlayerController = FakePlayerController()
        skipPreviousUseCase = SkipPreviousUseCase(fakePlayerController)
    }

    @Test
    fun `invoke with default arguments delegates to playPrevious with force false`() {
        skipPreviousUseCase()
        assertTrue(fakePlayerController.playPreviousCalled)
        assertFalse(fakePlayerController.lastForceParam)
    }

    @Test
    fun `invoke with force true delegates to playPrevious with force true`() {
        skipPreviousUseCase(forceToPreviousTrack = true)
        assertTrue(fakePlayerController.playPreviousCalled)
        assertTrue(fakePlayerController.lastForceParam)
    }

    private class FakePlayerController : PlayerController {
        override val currentSong: StateFlow<SongUiModel?> = MutableStateFlow(null)
        override val isPlaying: StateFlow<Boolean> = MutableStateFlow(false)

        var playPreviousCalled = false
        var lastForceParam = false

        override fun togglePlayPause() {}
        override fun playNext() {}
        override fun playPrevious() {
            playPrevious(forceToPreviousTrack = false)
        }

        override fun playPrevious(forceToPreviousTrack: Boolean) {
            playPreviousCalled = true
            lastForceParam = forceToPreviousTrack
        }
    }
}
