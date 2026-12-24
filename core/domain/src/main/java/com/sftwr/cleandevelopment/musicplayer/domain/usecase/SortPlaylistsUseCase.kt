package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.model.PlaylistSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection
import javax.inject.Inject

/**
 * Use case responsible for sorting domain [Playlist] items using defined criteria.
 * Applies sorting ONLY to custom/user-created playlists. System/smart default playlists
 * (e.g., Recently Added, Favorites) remain pinned at top in their original order.
 * Guarantees ALPHABETICAL (A-Z) default fallback and NO Default option.
 */
class SortPlaylistsUseCase @Inject constructor() {

    operator fun invoke(playlists: List<Playlist>, option: PlaylistSortOption?): List<Playlist> {
        if (playlists.isEmpty()) return playlists
        val (systemPlaylists, customPlaylists) = playlists.partition { it.isSmart || !it.isCustom }
        if (customPlaylists.isEmpty()) return playlists

        val safeOption = option ?: PlaylistSortOption(PlaylistSortOption.Field.ALPHABETICAL, SortDirection.ASCENDING)
        val comparator = when (safeOption.field) {
            PlaylistSortOption.Field.ALPHABETICAL -> Comparator<Playlist> { p1, p2 ->
                val titleComp = p1.name.compareTo(p2.name, ignoreCase = true)
                if (titleComp != 0) titleComp else p1.id.compareTo(p2.id)
            }
            PlaylistSortOption.Field.DATE_ADDED -> Comparator<Playlist> { p1, p2 ->
                val dateComp = p1.createdAt.compareTo(p2.createdAt)
                if (dateComp != 0) dateComp else p1.name.compareTo(p2.name, ignoreCase = true)
            }
            PlaylistSortOption.Field.TRACK_COUNT -> Comparator<Playlist> { p1, p2 ->
                val trackComp = p1.trackCount.compareTo(p2.trackCount)
                if (trackComp != 0) trackComp else p1.name.compareTo(p2.name, ignoreCase = true)
            }
        }
        val sortedCustom = customPlaylists.sortedWith(comparator)
        val finalCustom = if (safeOption.direction == SortDirection.ASCENDING) sortedCustom else sortedCustom.reversed()

        return systemPlaylists + finalCustom
    }
}
