package com.sftwr.cleandevelopment.musicplayer.library.presentation.home

import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.FolderItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.DeleteResult
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.UpdateTagResult
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val songsFlow = MutableStateFlow<List<Song>>(emptyList())
    private val genresFlow = MutableStateFlow<List<GenreItem>>(emptyList())

    private val fakeRepository = object : MusicRepository {
        override fun getDeviceSongs(): Flow<List<Song>> = songsFlow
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
        override suspend fun updateSongTags(
            songId: Long,
            title: String,
            artist: String,
            album: String,
            year: String,
            genre: String
        ): UpdateTagResult = UpdateTagResult.Success

        override suspend fun syncWithDevice() {}
    }

    private val fakeAdManager = object : AdManager {
        override val isAdFree: StateFlow<Boolean> = MutableStateFlow(false)
        override val isInitialized: StateFlow<Boolean> = MutableStateFlow(true)
        override fun initialize() {}
        override fun setUserConsent(activity: android.app.Activity, userConsent: Boolean) {}
        override fun setAdFree(isAdFree: Boolean) {}
        override fun requestBannerAd(
            zoneId: String,
            activity: android.app.Activity?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun requestNativeAd(
            zoneId: String,
            activity: android.app.Activity?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun requestRewardedAd(
            zoneId: String,
            activity: android.app.Activity?,
            onSuccess: (adId: String) -> Unit,
            onFailure: (error: String) -> Unit
        ) {}
        override fun showRewardedAd(
            adId: String,
            activity: android.app.Activity,
            onRewarded: () -> Unit,
            onError: (error: String) -> Unit,
            onClosed: () -> Unit
        ) {}
        override fun destroyBannerAd(zoneId: String) {}
        override fun destroyNativeAd(zoneId: String) {}
    }

    private val getDeviceSongsUseCase = GetDeviceSongsUseCase(fakeRepository)
    private val getGenresUseCase = GetGenresUseCase(fakeRepository)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun genreCount_matchesGenresFromGetGenresUseCase() = runTest {
        val sampleGenres = (1..13).map { index ->
            GenreItem(name = "Genre $index", trackCount = index)
        }
        genresFlow.value = sampleGenres
        songsFlow.value = emptyList()

        val viewModel = HomeViewModel(
            getDeviceSongsUseCase = getDeviceSongsUseCase,
            getGenresUseCase = getGenresUseCase,
            musicRepository = fakeRepository,
            adManager = fakeAdManager
        )

        backgroundScope.launch { viewModel.genreCount.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(13, viewModel.genreCount.value)
    }
}
