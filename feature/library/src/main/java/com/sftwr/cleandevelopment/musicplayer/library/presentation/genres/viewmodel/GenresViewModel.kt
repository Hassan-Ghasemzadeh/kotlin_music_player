package com.sftwr.cleandevelopment.musicplayer.library.presentation.genres.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.repository.MusicRepository
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetGenresUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing music genres state, device sync, and search query filtering.
 */
@HiltViewModel
class GenresViewModel @Inject constructor(
    getGenresUseCase: GetGenresUseCase,
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isLoading = MutableStateFlow(true)

    val uiState: StateFlow<GenresUiState> = combine(
        getGenresUseCase(),
        _searchQuery,
        _isLoading
    ) { genres, query, isLoading ->
        val filtered = if (query.isBlank()) {
            genres
        } else {
            genres.filter {
                it.name.contains(query, ignoreCase = true)
            }
        }
        GenresUiState(
            genres = filtered,
            searchQuery = query,
            isLoading = isLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GenresUiState(isLoading = true)
    )

    init {
        loadGenres()
    }

    fun loadGenres() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                musicRepository.syncWithDevice()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }
}

