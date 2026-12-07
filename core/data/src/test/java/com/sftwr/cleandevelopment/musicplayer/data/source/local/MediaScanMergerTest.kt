package com.sftwr.cleandevelopment.musicplayer.data.source.local

import com.sftwr.cleandevelopment.musicplayer.data.model.AlbumQueryResult
import com.sftwr.cleandevelopment.musicplayer.data.model.ArtistQueryResult
import com.sftwr.cleandevelopment.musicplayer.data.model.GenreWithCount
import com.sftwr.cleandevelopment.musicplayer.data.model.SongEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MediaScanMergerTest {

    private val dbCache = mutableMapOf<Long, SongEntity>()
    private val deletedIds = mutableListOf<Long>()

    private val fakeSongDao = object : SongDao {
        override fun getAllSongsFlow(): Flow<List<SongEntity>> = emptyFlow()

        override suspend fun getAllSongsOnce(): List<SongEntity> {
            return dbCache.values.toList()
        }

        override fun getAlbumsFlow(): Flow<List<AlbumQueryResult>> = emptyFlow()
        override fun getArtistsFlow(): Flow<List<ArtistQueryResult>> = emptyFlow()
        override fun getGenresWithCountFlow(): Flow<List<GenreWithCount>> = emptyFlow()
        override fun getAlbumSongsFlow(albumId: Long): Flow<List<SongEntity>> = emptyFlow()
        override fun getArtistSongsFlow(artistName: String): Flow<List<SongEntity>> = emptyFlow()
        override fun getGenreSongsFlow(genreName: String): Flow<List<SongEntity>> = emptyFlow()
        override fun getSongsByPathPatternFlow(pathPattern: String): Flow<List<SongEntity>> = emptyFlow()

        override suspend fun upsertSongs(songs: List<SongEntity>) {
            songs.forEach { song ->
                dbCache[song.id] = song
            }
        }

        override suspend fun deleteStaleSongs(activePaths: List<String>) {}

        override suspend fun deleteSongsByIds(songIds: List<Long>) {
            deletedIds.addAll(songIds)
            songIds.forEach { dbCache.remove(it) }
        }
    }

    private val scannerMerger = MediaScanMerger(fakeSongDao)

    @Test
    fun mergeAndSyncWithDatabase_freshInstall_populatesGenresFromMediaStore() = runTest {
        val mediaStoreSongs = listOf(
            SongEntity(id = 1L, title = "Song A", artist = "Artist A", album = "Album A", albumId = 10, duration = 180000, size = 5000000, path = "/path/songA.mp3", genre = "Rock"),
            SongEntity(id = 2L, title = "Song B", artist = "Artist B", album = "Album B", albumId = 20, duration = 200000, size = 6000000, path = "/path/songB.mp3", genre = "Pop")
        )

        scannerMerger.mergeAndSyncWithDatabase(mediaStoreSongs)

        assertEquals(2, dbCache.size)
        assertEquals("Rock", dbCache[1L]?.genre)
        assertEquals("Pop", dbCache[2L]?.genre)
    }

    @Test
    fun mergeAndSyncWithDatabase_updatesStaleCachedBlankGenre() = runTest {
        // Pre-populate DB with a cached song having an empty genre (e.g. from previous bug/initial empty scan)
        dbCache[1L] = SongEntity(id = 1L, title = "Song A", artist = "Artist A", album = "Album A", albumId = 10, duration = 180000, size = 5000000, path = "/path/songA.mp3", genre = "")

        val mediaStoreSongs = listOf(
            SongEntity(id = 1L, title = "Song A", artist = "Artist A", album = "Album A", albumId = 10, duration = 180000, size = 5000000, path = "/path/songA.mp3", genre = "Jazz")
        )

        scannerMerger.mergeAndSyncWithDatabase(mediaStoreSongs)

        assertEquals(1, dbCache.size)
        assertEquals("Jazz", dbCache[1L]?.genre)
    }

    @Test
    fun mergeAndSyncWithDatabase_preservesUserEditedCachedGenre() = runTest {
        // Cached song edited by user to "Alternative Rock"
        dbCache[1L] = SongEntity(id = 1L, title = "Song A", artist = "Artist A", album = "Album A", albumId = 10, duration = 180000, size = 5000000, path = "/path/songA.mp3", genre = "Alternative Rock", isFavorite = true)

        // MediaStore scanner re-scans with raw "Rock"
        val mediaStoreSongs = listOf(
            SongEntity(id = 1L, title = "Song A", artist = "Artist A", album = "Album A", albumId = 10, duration = 180000, size = 5000000, path = "/path/songA.mp3", genre = "Rock")
        )

        scannerMerger.mergeAndSyncWithDatabase(mediaStoreSongs)

        assertEquals(1, dbCache.size)
        assertEquals("Alternative Rock", dbCache[1L]?.genre)
        assertTrue(dbCache[1L]?.isFavorite == true)
    }
}
