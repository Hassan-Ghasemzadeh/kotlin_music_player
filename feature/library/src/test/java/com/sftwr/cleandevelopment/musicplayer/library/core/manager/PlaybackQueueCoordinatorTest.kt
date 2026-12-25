package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.media3.common.Player
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaybackQueueCoordinatorTest {

    private lateinit var coordinator: PlaybackQueueCoordinator

    @Before
    fun setUp() {
        coordinator = PlaybackQueueCoordinator()
    }

    private fun createSong(id: String) = SongUiModel(
        id = id,
        title = "Song $id",
        artist = "Artist",
        album = "Album",
        duration = "3:30",
        uri = "content://media/external/audio/media/$id",
        year = "2023",
        genre = "Pop"
    )

    @Test
    fun `empty queue has no next and previous`() {
        val emptyList = emptyList<SongUiModel>()
        val current = null

        val hasNext = coordinator.hasNextTrack(emptyList, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)
        val hasPrev = coordinator.hasPreviousTrack(emptyList, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)

        assertFalse(hasNext)
        assertFalse(hasPrev)
    }

    @Test
    fun `single item queue has no next and previous`() {
        val songs = listOf(createSong("1"))
        val current = createSong("1")

        val hasNext = coordinator.hasNextTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)
        val hasPrev = coordinator.hasPreviousTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)

        assertFalse(hasNext)
        assertFalse(hasPrev)
    }

    @Test
    fun `first item in multi-item queue has next but no previous`() {
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        val current = createSong("1")

        val hasNext = coordinator.hasNextTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)
        val hasPrev = coordinator.hasPreviousTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)

        assertTrue(hasNext)
        assertFalse(hasPrev)
    }

    @Test
    fun `middle item in multi-item queue has both next and previous`() {
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        val current = createSong("2")

        val hasNext = coordinator.hasNextTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)
        val hasPrev = coordinator.hasPreviousTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)

        assertTrue(hasNext)
        assertTrue(hasPrev)
    }

    @Test
    fun `last item in multi-item queue has previous but no next`() {
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        val current = createSong("3")

        val hasNext = coordinator.hasNextTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)
        val hasPrev = coordinator.hasPreviousTrack(songs, emptyList(), current, Player.REPEAT_MODE_OFF, false, false, true)

        assertFalse(hasNext)
        assertTrue(hasPrev)
    }
}
