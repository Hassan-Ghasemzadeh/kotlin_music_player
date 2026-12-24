package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.Genre
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SearchMediaUseCaseTest {

    private lateinit var useCase: SearchMediaUseCase

    private val sampleSongs = listOf(
        Song(id = 1L, title = "Shape of You", artist = "Ed Sheeran", album = "Divide", albumId = 10L, duration = 200000L),
        Song(id = 2L, title = "Café Music", artist = "Latin Band", album = "Acoustic", albumId = 11L, duration = 180000L),
        Song(id = 3L, title = "آهنگ سنتی", artist = "محمدرضا شجریان", album = "ربنا", albumId = 12L, duration = 300000L)
    )

    private val sampleAlbums = listOf(
        Album(albumId = 10L, title = "Divide", artist = "Ed Sheeran", trackCount = 12),
        Album(albumId = 11L, title = "Acoustic Café", artist = "Latin Band", trackCount = 8)
    )

    private val sampleArtists = listOf(
        Artist(name = "Ed Sheeran", trackCount = 10, albumCount = 2),
        Artist(name = "محمدرضا شجریان", trackCount = 15, albumCount = 5)
    )

    private val sampleGenres = listOf(
        Genre(name = "Pop", trackCount = 20),
        Genre(name = "Traditional Persian", trackCount = 15)
    )

    private val samplePlaylists = listOf(
        Playlist.Custom(id = 100L, name = "My Workout Mix", trackCount = 5),
        Playlist.Default(id = 101L, name = "Favorites", trackCount = 12, type = com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType.FAVORITES)
    )

    @Before
    fun setUp() {
        useCase = SearchMediaUseCase()
    }

    @Test
    fun invoke_blankQuery_returnsEmptyResults() {
        val result = useCase(
            query = "   ",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists
        )

        assertTrue(result.isEmpty)
        assertEquals(0, result.totalCount)
    }

    @Test
    fun invoke_searchAllCategories_returnsMatchingItemsAcrossEntities() {
        val result = useCase(
            query = "Sheeran",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists,
            category = SearchCategory.ALL
        )

        assertEquals(1, result.songs.size)
        assertEquals("Shape of You", result.songs.first().title)
        assertEquals(1, result.albums.size)
        assertEquals("Divide", result.albums.first().title)
        assertEquals(1, result.artists.size)
        assertEquals("Ed Sheeran", result.artists.first().name)
        assertEquals(0, result.genres.size)
        assertEquals(0, result.playlists.size)
    }

    @Test
    fun invoke_persianDiacriticQuery_normalizesAndMatchesCorrectly() {
        // Query with Arabic Ya (شجريان) should match Persian Ya artist (محمدرضا شجریان)
        val result = useCase(
            query = "شجريان",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists,
            category = SearchCategory.ALL
        )

        assertEquals(1, result.songs.size)
        assertEquals(1, result.artists.size)
    }

    @Test
    fun invoke_categoryFilter_restrictsToSelectedCategoryOnly() {
        val songResult = useCase(
            query = "Cafe",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists,
            category = SearchCategory.SONGS
        )

        assertEquals(1, songResult.songs.size)
        assertEquals(0, songResult.albums.size) // Album matches query "Cafe", but ALBUMS category wasn't selected

        val albumResult = useCase(
            query = "Cafe",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists,
            category = SearchCategory.ALBUMS
        )

        assertEquals(0, albumResult.songs.size)
        assertEquals(1, albumResult.albums.size)
    }

    @Test
    fun invoke_playlistCategory_findsCustomAndDefaultPlaylists() {
        val result = useCase(
            query = "Workout",
            songs = sampleSongs,
            albums = sampleAlbums,
            artists = sampleArtists,
            genres = sampleGenres,
            playlists = samplePlaylists,
            category = SearchCategory.PLAYLISTS
        )

        assertEquals(1, result.playlists.size)
        assertEquals("My Workout Mix", result.playlists.first().name)
    }
}
