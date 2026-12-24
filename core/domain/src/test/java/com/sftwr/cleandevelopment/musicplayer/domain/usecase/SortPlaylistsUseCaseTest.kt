package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SortPlaylistsUseCaseTest {

    private lateinit var sortPlaylistsUseCase: SortPlaylistsUseCase

    private val samplePlaylists = listOf(
        Playlist.Custom(id = 1L, name = "Workout", trackCount = 15, createdAt = 1000L),
        Playlist.Custom(id = 2L, name = "Chill", trackCount = 5, createdAt = 3000L),
        Playlist.Custom(id = 3L, name = "Party", trackCount = 25, createdAt = 2000L),
    )

    @Before
    fun setUp() {
        sortPlaylistsUseCase = SortPlaylistsUseCase()
    }

    @Test
    fun `sort by ALPHABETICAL ascending default behavior`() {
        val option = PlaylistSortOption(PlaylistSortOption.Field.ALPHABETICAL, SortDirection.ASCENDING)
        val sorted = sortPlaylistsUseCase(samplePlaylists, option)
        assertEquals(listOf("Chill", "Party", "Workout"), sorted.map { it.name })
    }

    @Test
    fun `sort by ALPHABETICAL descending`() {
        val option = PlaylistSortOption(PlaylistSortOption.Field.ALPHABETICAL, SortDirection.DESCENDING)
        val sorted = sortPlaylistsUseCase(samplePlaylists, option)
        assertEquals(listOf("Workout", "Party", "Chill"), sorted.map { it.name })
    }

    @Test
    fun `null option falls back safely to ALPHABETICAL ascending`() {
        val sorted = sortPlaylistsUseCase(samplePlaylists, null)
        assertEquals(listOf("Chill", "Party", "Workout"), sorted.map { it.name })
    }

    @Test
    fun `sort by DATE_ADDED ascending`() {
        val option = PlaylistSortOption(PlaylistSortOption.Field.DATE_ADDED, SortDirection.ASCENDING)
        val sorted = sortPlaylistsUseCase(samplePlaylists, option)
        assertEquals(listOf("Workout", "Party", "Chill"), sorted.map { it.name })
    }

    @Test
    fun `sort by TRACK_COUNT ascending`() {
        val option = PlaylistSortOption(PlaylistSortOption.Field.TRACK_COUNT, SortDirection.ASCENDING)
        val sorted = sortPlaylistsUseCase(samplePlaylists, option)
        assertEquals(listOf("Chill", "Workout", "Party"), sorted.map { it.name })
    }

    @Test
    fun `verify absence of Default in PlaylistSortOption fields`() {
        val fieldNames = PlaylistSortOption.Field.entries.map { it.name }
        assertFalse("DEFAULT must not exist in PlaylistSortOption", fieldNames.contains("DEFAULT"))
        assertTrue("ALPHABETICAL must be present", fieldNames.contains("ALPHABETICAL"))
        assertEquals("ALPHABETICAL", PlaylistSortOption.Field.ALPHABETICAL.name)
    }

    @Test
    fun `systemPlaylistsStayPinnedWhileCustomPlaylistsAreSorted`() {
        val mixedPlaylists = listOf(
            Playlist.Default(id = -1L, name = "Recently Added", trackCount = 10, type = com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType.RECENTLY_ADDED),
            Playlist.Default(id = -4L, name = "Favorites", trackCount = 5, type = com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType.FAVORITES),
            Playlist.Custom(id = 1L, name = "Workout", trackCount = 15, createdAt = 1000L),
            Playlist.Custom(id = 2L, name = "Chill", trackCount = 5, createdAt = 3000L),
            Playlist.Custom(id = 3L, name = "Party", trackCount = 25, createdAt = 2000L)
        )

        val option = PlaylistSortOption(PlaylistSortOption.Field.ALPHABETICAL, SortDirection.ASCENDING)
        val sorted = sortPlaylistsUseCase(mixedPlaylists, option)

        // Built-in system playlists stay pinned at top in original order
        assertEquals("Recently Added", sorted[0].name)
        assertEquals("Favorites", sorted[1].name)

        // Custom playlists below are sorted alphabetically (A-Z)
        assertEquals("Chill", sorted[2].name)
        assertEquals("Party", sorted[3].name)
        assertEquals("Workout", sorted[4].name)
    }
}
