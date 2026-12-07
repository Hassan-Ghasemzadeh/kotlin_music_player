package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetGenresUseCaseTest {

    private val genresFlow = MutableStateFlow<List<GenreItem>>(emptyList())

    private val fakeMusicRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = error("Not implemented")
        override fun getAlbums(): Flow<List<Album>> = error("Not implemented")
        override fun getAlbumSongs(albumId: Long): Flow<List<Song>> = error("Not implemented")
        override fun getArtists(): Flow<List<Artist>> = error("Not implemented")
        override fun getArtistSongs(artistName: String): Flow<List<Song>> = error("Not implemented")
        override fun getArtistAlbums(artistName: String): Flow<List<Album>> = error("Not implemented")
        override fun getGenres(): Flow<List<GenreItem>> = genresFlow
        override fun getGenreSongs(genreName: String): Flow<List<Song>> = error("Not implemented")
        override fun getFolders(): Flow<List<FolderItem>> = error("Not implemented")
        override fun getFolderSongs(folderPath: String): Flow<List<Song>> = error("Not implemented")
        override suspend fun searchSongs(query: String): List<Song> = emptyList()
        override suspend fun deleteSong(songId: Long): DeleteResult = DeleteResult.Success
        override suspend fun updateSongTags(songId: Long, title: String, artist: String, album: String, year: String, genre: String): UpdateTagResult = UpdateTagResult.Success
        override suspend fun syncWithDevice() {}
    }

    private val useCase = GetGenresUseCase(fakeMusicRepository)

    @Test
    fun invoke_returnsGenresFromRepository() = runTest {
        val sampleGenres = listOf(
            GenreItem(name = "Pop", trackCount = 10),
            GenreItem(name = "Rock", trackCount = 5)
        )
        genresFlow.value = sampleGenres

        val result = useCase().first()
        assertEquals(2, result.size)
        assertEquals("Pop", result[0].name)
        assertEquals(10, result[0].trackCount)
        assertEquals("Rock", result[1].name)
        assertEquals(5, result[1].trackCount)
    }

    @Test
    fun invoke_returnsEmptyList_whenNoGenresExist() = runTest {
        genresFlow.value = emptyList()

        val result = useCase().first()
        assertTrue(result.isEmpty())
    }
}
