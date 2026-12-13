package com.sftwr.cleandevelopment.musicplayer.library.presentation.home.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.repository.SettingsRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetDeviceSongsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenPermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeCounts(
    val tracks: Int = 0,
    val albums: Int = 0,
    val artists: Int = 0,
    val favorites: Int = 0,
    val folders: Int = 0,
    val genres: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    getDeviceSongsUseCase: GetDeviceSongsUseCase,
    getGenresUseCase: GetGenresUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val settingsRepository: SettingsRepository,
    private val musicRepository: MusicRepository,
    val adManager: AdManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<HomeUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private val isBatteryPromptDismissedInSettings: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.batteryOptimizationPromptDismissed }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        loadInitialData()
        syncDeviceSongs()
    }

    fun syncDeviceSongs() {
        viewModelScope.launch {
            try {
                musicRepository.syncWithDevice()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Checks if Battery Optimization exemption ("No restrictions") is needed and hasn't been dismissed by the user.
     * Triggered exclusively on Home screen entry.
     */
    fun checkBatteryOptimization(context: Context) {
        val isIgnored = LockScreenPermissionHelper.isBatteryOptimizationIgnored(context)
        val dismissed = isBatteryPromptDismissedInSettings.value
        if (!isIgnored && !dismissed) {
            _uiState.update { it.copy(showBatteryOptimizationPrompt = true) }
        }
    }

    /**
     * Dismisses the Home screen Battery Optimization prompt and persists dismissal choice.
     */
    fun dismissBatteryOptimizationPrompt(doNotAskAgain: Boolean = true) {
        _uiState.update { it.copy(showBatteryOptimizationPrompt = false) }
        if (doNotAskAgain) {
            viewModelScope.launch {
                settingsRepository.updateBatteryOptimizationPromptDismissed(true)
            }
        }
    }

    fun onBatteryOptimizationConfigured() {
        dismissBatteryOptimizationPrompt(doNotAskAgain = true)
    }

    // Observe the list of songs reactively from the repository
    val songsState: StateFlow<List<Song>> = getDeviceSongsUseCase.invoke()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Consolidated reactive StateFlow calculating all home section counts safely
    val homeCounts: StateFlow<HomeCounts> = combine(
        songsState,
        getGenresUseCase.invoke()
    ) { songs, genres ->
        val albums = songs.map { it.albumId }.distinct().size
        val artists = songs.map { it.artist.ifBlank { "Unknown Artist" } }.distinct().size
        val favorites = songs.count { it.isFavorite }
        val folders = songs.mapNotNull { song ->
            if (song.path.isNotBlank()) java.io.File(song.path).parent else null
        }.distinct().size
        HomeCounts(
            tracks = songs.size,
            albums = albums,
            artists = artists,
            favorites = favorites,
            folders = folders,
            genres = genres.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeCounts()
    )

    val trackCount: StateFlow<Int> = homeCounts
        .map { it.tracks }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    val albumCount: StateFlow<Int> = homeCounts
        .map { it.albums }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    val artistCount: StateFlow<Int> = homeCounts
        .map { it.artists }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    val favoriteCount: StateFlow<Int> = homeCounts
        .map { it.favorites }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    val folderCount: StateFlow<Int> = homeCounts
        .map { it.folders }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    val genreCount: StateFlow<Int> = homeCounts
        .map { it.genres }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = 0)

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = false
            )
        }
    }

    fun onPlaylistClicked(playlistTitle: String) {
        viewModelScope.launch {
            _uiEvent.send(HomeUiEvent.OpenPlaylist(playlistTitle))
        }
    }

    fun onSearchClicked() {
        viewModelScope.launch {
            _uiEvent.send(HomeUiEvent.NavigateToSearch)
        }
    }

    fun onSongPlayClicked(songId: String) {
        viewModelScope.launch {
            _uiEvent.send(HomeUiEvent.NavigateToPlayer(songId))
        }
    }
}
