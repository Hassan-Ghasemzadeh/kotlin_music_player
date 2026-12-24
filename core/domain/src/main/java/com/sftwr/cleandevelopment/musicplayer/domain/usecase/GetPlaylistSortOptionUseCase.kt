package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.SongSortPreferencesRepository
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case to retrieve the persisted playlist sort preference.
 * Guarantees a default fallback of ALPHABETICAL (A-Z) ascending when unset or invalid.
 */
class GetPlaylistSortOptionUseCase @Inject constructor(
    private val repository: SongSortPreferencesRepository
) {
    operator fun invoke(): Flow<PlaylistSortOption> {
        return repository.getSortOption("playlists").map { songOption ->
            val field = when (songOption.field.name) {
                "DATE_ADDED" -> PlaylistSortOption.Field.DATE_ADDED
                "TRACK_COUNT", "PLAY_COUNT" -> PlaylistSortOption.Field.TRACK_COUNT
                else -> PlaylistSortOption.Field.ALPHABETICAL
            }
            PlaylistSortOption(field = field, direction = songOption.direction)
        }
    }
}
