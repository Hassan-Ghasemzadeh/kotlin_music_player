package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import android.app.Application
import androidx.media3.common.Player
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.DeleteSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerTrackDeleterTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val fakeRepo = object : MusicRepository {
        val deleted = mutableListOf<Long>()
        override fun getDeviceSongs(): Flow<List<Song>> = flowOf(emptyList())
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun syncWithDevice() {}
        override fun getAlbums(): Flow<List<Album>> = flowOf(emptyList())
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtists(): Flow<List<Artist>> = flowOf(emptyList())
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = flowOf(emptyList())
        override fun getGenres(): Flow<List<GenreItem>> = flowOf(emptyList())
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = flowOf(emptyList())
        override fun getFolders(): Flow<List<FolderItem>> = flowOf(emptyList())
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = flowOf(emptyList())
        override suspend fun deleteSong(songId: Long): DeleteResult {
            deleted.add(songId)
            return DeleteResult.Success
        }
        override suspend fun deleteSongs(songIds: List<Long>): DeleteResult {
            deleted.addAll(songIds)
            return DeleteResult.Success
        }
        override suspend fun updateSongTags(songId: Long, title: String, artist: String, album: String, year: String, genre: String): UpdateTagResult = UpdateTagResult.Success
    }

    private val deleteSongUseCase = DeleteSongUseCase(fakeRepo)
    private val deleteSongsUseCase = DeleteSongsUseCase(fakeRepo)
    private val editedSongsCache = mutableMapOf<String, SongUiModel>()

    private val artworkCacheManager = ArtworkCacheManager(
        context = Application(),
        ioDispatcher = testDispatcher,
        mainDispatcher = testDispatcher
    )

    private val fakeExoPlayer = object : Player by mockPlayer() {
        override fun getMediaItemCount(): Int = 0
    }

    private val deleter = PlayerTrackDeleter(
        deleteSongUseCase = deleteSongUseCase,
        deleteSongsUseCase = deleteSongsUseCase,
        artworkCacheManager = artworkCacheManager,
        editedSongsCache = editedSongsCache
    )

    @Test
    fun `deleteSongs removes deleted items from queue and cache on Success`() = runTest {
        val song1 = SongUiModel("101", "Song 1", "Artist 1", "Album", "2024", "Pop", "3:00", "/path/1")
        val song2 = SongUiModel("102", "Song 2", "Artist 2", "Album", "2024", "Pop", "3:30", "/path/2")
        val song3 = SongUiModel("103", "Song 3", "Artist 3", "Album", "2024", "Pop", "4:00", "/path/3")
        val queue = listOf(song1, song2, song3)

        artworkCacheManager.artworkCache["101"] = byteArrayOf(1, 2, 3)
        artworkCacheManager.artworkCache["102"] = byteArrayOf(4, 5, 6)
        editedSongsCache["101"] = song1

        var updatedQueueResult: List<SongUiModel>? = null
        var updatedAllSongsResult: List<SongUiModel>? = null

        val result = deleter.deleteSongs(
            songIds = listOf(101L, 102L),
            activeQueue = queue,
            allSongs = queue,
            currentSong = song3,
            exoPlayer = fakeExoPlayer,
            onQueueUpdated = { uq, uAll ->
                updatedQueueResult = uq
                updatedAllSongsResult = uAll
            },
            onPlayNext = {},
            onStopPlaybackRequested = {},
            runOnMainThread = { action -> action() }
        )

        assertTrue(result is DeleteResult.Success)
        assertEquals(listOf(song3), updatedQueueResult)
        assertEquals(listOf(song3), updatedAllSongsResult)
        assertEquals(listOf(101L, 102L), fakeRepo.deleted)
        assertFalse(artworkCacheManager.artworkCache.containsKey("101"))
        assertFalse(artworkCacheManager.artworkCache.containsKey("102"))
        assertFalse(editedSongsCache.containsKey("101"))
    }

    @Test
    fun `deleteSongs advances playback when current playing song is in deleted list`() = runTest {
        val song1 = SongUiModel("101", "Song 1", "Artist 1", "Album", "2024", "Pop", "3:00", "/path/1")
        val song2 = SongUiModel("102", "Song 2", "Artist 2", "Album", "2024", "Pop", "3:30", "/path/2")
        val queue = listOf(song1, song2)

        var playNextCalled = false

        val result = deleter.deleteSongs(
            songIds = listOf(101L),
            activeQueue = queue,
            allSongs = queue,
            currentSong = song1,
            exoPlayer = fakeExoPlayer,
            onQueueUpdated = { _, _ -> },
            onPlayNext = { playNextCalled = true },
            onStopPlaybackRequested = {},
            runOnMainThread = { action -> action() }
        )

        assertTrue(result is DeleteResult.Success)
        assertTrue(playNextCalled)
    }
}

private fun mockPlayer(): Player {
    return java.lang.reflect.Proxy.newProxyInstance(
        Player::class.java.classLoader,
        arrayOf(Player::class.java)
    ) { _, _, _ -> null } as Player
}
