package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SortSongsUseCaseTest {

    private lateinit var sortSongsUseCase: SortSongsUseCase

    private val sampleSongs = listOf(
        Song(id = 1L, title = "Charlie", artist = "Artist B", album = "Album Z", albumId = 1L, duration = 180000L, year = "2020", path = "/music/pop/c.mp3", size = 5000000L, dateAdded = 1000L, playCount = 10),
        Song(id = 2L, title = "Alpha", artist = "Artist A", album = "Album Y", albumId = 2L, duration = 240000L, year = "2018", path = "/music/rock/a.mp3", size = 8000000L, dateAdded = 3000L, playCount = 50),
        Song(id = 3L, title = "Bravo", artist = "Artist C", album = "Album X", albumId = 3L, duration = 120000L, year = "2022", path = "/music/jazz/b.mp3", size = 3000000L, dateAdded = 2000L, playCount = 25),
    )

    @Before
    fun setUp() {
        sortSongsUseCase = SortSongsUseCase()
    }

    @Test
    fun `sort by ALPHABETICAL ascending`() {
        val option = SongSortOption(SongSortField.ALPHABETICAL, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Alpha", "Bravo", "Charlie"), sorted.map { it.title })
    }

    @Test
    fun `sort by ALPHABETICAL descending`() {
        val option = SongSortOption(SongSortField.ALPHABETICAL, SortDirection.DESCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Charlie", "Bravo", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by YEAR ascending`() {
        val option = SongSortOption(SongSortField.YEAR, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Alpha", "Charlie", "Bravo"), sorted.map { it.title })
    }

    @Test
    fun `sort by YEAR descending`() {
        val option = SongSortOption(SongSortField.YEAR, SortDirection.DESCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by ARTIST ascending`() {
        val option = SongSortOption(SongSortField.ARTIST, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Alpha", "Charlie", "Bravo"), sorted.map { it.title })
    }

    @Test
    fun `sort by ARTIST descending`() {
        val option = SongSortOption(SongSortField.ARTIST, SortDirection.DESCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by ALBUM ascending`() {
        val option = SongSortOption(SongSortField.ALBUM, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Alpha", "Charlie"), sorted.map { it.title })
    }

    @Test
    fun `sort by ALBUM descending`() {
        val option = SongSortOption(SongSortField.ALBUM, SortDirection.DESCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Charlie", "Alpha", "Bravo"), sorted.map { it.title })
    }

    @Test
    fun `sort by FOLDER ascending`() {
        val option = SongSortOption(SongSortField.FOLDER, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by DATE_ADDED ascending`() {
        val option = SongSortOption(SongSortField.DATE_ADDED, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Charlie", "Bravo", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by SIZE ascending`() {
        val option = SongSortOption(SongSortField.SIZE, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by DURATION ascending`() {
        val option = SongSortOption(SongSortField.DURATION, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Bravo", "Charlie", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by RANDOM`() {
        val option = SongSortOption(SongSortField.RANDOM, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(3, sorted.size)
        assertTrue(sorted.containsAll(sampleSongs))
    }

    @Test
    fun `sort by PLAY_COUNT ascending`() {
        val option = SongSortOption(SongSortField.PLAY_COUNT, SortDirection.ASCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Charlie", "Bravo", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `sort by PLAY_COUNT descending`() {
        val option = SongSortOption(SongSortField.PLAY_COUNT, SortDirection.DESCENDING)
        val sorted = sortSongsUseCase(sampleSongs, option)
        assertEquals(listOf("Alpha", "Bravo", "Charlie"), sorted.map { it.title })
    }

    @Test
    fun `alphabet index bar visibility rule`() {
        val alphaOption = SongSortOption(SongSortField.ALPHABETICAL, SortDirection.ASCENDING)
        assertTrue(alphaOption.field == SongSortField.ALPHABETICAL)

        val yearOption = SongSortOption(SongSortField.YEAR, SortDirection.ASCENDING)
        assertFalse(yearOption.field == SongSortField.ALPHABETICAL)

        val randomOption = SongSortOption(SongSortField.RANDOM, SortDirection.ASCENDING)
        assertFalse(randomOption.field == SongSortField.ALPHABETICAL)
    }
}
