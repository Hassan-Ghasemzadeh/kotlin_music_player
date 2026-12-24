package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import javax.inject.Inject

/**
 * Use case to persist the active playlist sort preference into DataStore storage.
 */
class SavePlaylistSortOptionUseCase @Inject constructor(
    private val repository: SongSortPreferencesRepository
) {
    suspend operator fun invoke(option: PlaylistSortOption) {
        val songField = when (option.field) {
            PlaylistSortOption.Field.ALPHABETICAL -> SongSortField.ALPHABETICAL
            PlaylistSortOption.Field.DATE_ADDED -> SongSortField.DATE_ADDED
            PlaylistSortOption.Field.TRACK_COUNT -> SongSortField.PLAY_COUNT
        }
        repository.saveSortOption("playlists", SongSortOption(songField, option.direction))
    }
}
