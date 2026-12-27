package com.sftwr.cleandevelopment.musicplayer.music_player.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.di.IoDispatcher
import com.sftwr.cleandevelopment.musicplayer.domain.model.AppSettings
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.util.LocaleApplier
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerController
import com.sftwr.cleandevelopment.musicplayer.library.core.manager.PlayerManager
import com.sftwr.cleandevelopment.musicplayer.music_player.shortcut.ShortcutController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ShortcutCommand {
    data object ResumePlayback : ShortcutCommand
    data object ShuffleAll : ShortcutCommand
    data object OpenFavorites : ShortcutCommand
    data object OpenSearch : ShortcutCommand
}

/**
 * Main ViewModel acting as the root-level state holder,
 * responsible for managing global dependencies such as [PlayerManager], shortcut intents, and initial locale restoration.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    val playerManager: PlayerManager,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val musicRepository: MusicRepository,
    private val shortcutController: ShortcutController,
    private val localeApplier: LocaleApplier,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    val playerController: PlayerController get() = playerManager

    val settingsState: StateFlow<AppSettings> = getSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = getSettingsUseCase.getInitialSettings()
        )

    private val _shortcutCommand = MutableStateFlow<ShortcutCommand?>(null)
    val shortcutCommand: StateFlow<ShortcutCommand?> = _shortcutCommand.asStateFlow()

    init {
        viewModelScope.launch {
            settingsState
                .map { it.language }
                .distinctUntilChanged()
                .collect { language ->
                    localeApplier.applyLanguage(language)
                }
        }
        viewModelScope.launch(ioDispatcher) {
            settingsState
                .map { it.colorPalette }
                .distinctUntilChanged()
                .collect { palette ->
                    shortcutController.updateAppShortcuts(palette)
                }
        }
    }

    fun syncDeviceSongs() {
        viewModelScope.launch(ioDispatcher) {
            try {
                musicRepository.syncWithDevice()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun syncAppShortcuts() {
        viewModelScope.launch(ioDispatcher) {
            val currentPalette = settingsState.value.colorPalette
            shortcutController.updateAppShortcuts(currentPalette)
        }
    }

    fun handleShortcutAction(action: String?) {
        if (action.isNullOrBlank()) return
        viewModelScope.launch {
            when (action) {
                ACTION_RESUME_PLAYBACK, "com.sftwr.cleandevelopment.musicplayer.ACTION_RESUME_PLAYBACK" -> {
                    playerManager.resumePlayback()
                    _shortcutCommand.value = ShortcutCommand.ResumePlayback
                }
                ACTION_SHUFFLE_ALL, "com.sftwr.cleandevelopment.musicplayer.ACTION_SHUFFLE_ALL" -> {
                    playerManager.shuffleAll()
                    _shortcutCommand.value = ShortcutCommand.ShuffleAll
                }
                ACTION_OPEN_FAVORITES, "com.sftwr.cleandevelopment.musicplayer.ACTION_OPEN_FAVORITES" -> {
                    _shortcutCommand.value = ShortcutCommand.OpenFavorites
                }
                ACTION_OPEN_SEARCH, "com.sftwr.cleandevelopment.musicplayer.ACTION_OPEN_SEARCH" -> {
                    _shortcutCommand.value = ShortcutCommand.OpenSearch
                }
            }
        }
    }

    fun clearShortcutCommand() {
        _shortcutCommand.value = null
    }

    companion object {
        const val ACTION_RESUME_PLAYBACK = "com.sftwr.cleandevelopment.musicplayer.RESUME_PLAYBACK"
        const val ACTION_SHUFFLE_ALL = "com.sftwr.cleandevelopment.musicplayer.SHUFFLE_ALL"
        const val ACTION_OPEN_FAVORITES = "com.sftwr.cleandevelopment.musicplayer.OPEN_FAVORITES"
        const val ACTION_OPEN_SEARCH = "com.sftwr.cleandevelopment.musicplayer.OPEN_SEARCH"
    }
}
