package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Album
import com.sftwr.cleandevelopment.musicplayer.domain.model.Artist
import com.sftwr.cleandevelopment.musicplayer.domain.model.GenreItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchMediaResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.util.normalizeForSearch
import javax.inject.Inject

/**
 * Domain use case encapsulating multi-category search filtering across Songs, Albums, Artists, Genres, and Playlists.
 * Features Persian/Arabic and case/diacritic text normalization.
 */
class SearchMediaUseCase @Inject constructor() {
    operator fun invoke(
        query: String,
        songs: List<Song>,
        albums: List<Album>,
        artists: List<Artist>,
        genres: List<GenreItem>,
        playlists: List<Playlist>,
        category: SearchCategory = SearchCategory.ALL
    ): SearchMediaResult {
        if (query.isBlank()) return SearchMediaResult()

        val normalizedQuery = query.normalizeForSearch()
        if (normalizedQuery.isBlank()) return SearchMediaResult()

        val matchingSongs = if (category == SearchCategory.ALL || category == SearchCategory.SONGS) {
            songs.filter { song ->
                song.title.normalizeForSearch().contains(normalizedQuery) ||
                        song.artist.normalizeForSearch().contains(normalizedQuery) ||
                        song.album.normalizeForSearch().contains(normalizedQuery) ||
                        song.genre.normalizeForSearch().contains(normalizedQuery)
            }
        } else emptyList()

        val matchingAlbums = if (category == SearchCategory.ALL || category == SearchCategory.ALBUMS) {
            albums.filter { album ->
                album.title.normalizeForSearch().contains(normalizedQuery) ||
                        album.artist.normalizeForSearch().contains(normalizedQuery)
            }
        } else emptyList()

        val matchingArtists = if (category == SearchCategory.ALL || category == SearchCategory.ARTISTS) {
            artists.filter { artist ->
                artist.name.normalizeForSearch().contains(normalizedQuery)
            }
        } else emptyList()

        val matchingGenres = if (category == SearchCategory.ALL || category == SearchCategory.GENRES) {
            genres.filter { genre ->
                genre.name.normalizeForSearch().contains(normalizedQuery)
            }
        } else emptyList()

        val matchingPlaylists = if (category == SearchCategory.ALL || category == SearchCategory.PLAYLISTS) {
            playlists.filter { playlist ->
                playlist.name.normalizeForSearch().contains(normalizedQuery)
            }
        } else emptyList()

        return SearchMediaResult(
            songs = matchingSongs,
            albums = matchingAlbums,
            artists = matchingArtists,
            genres = matchingGenres,
            playlists = matchingPlaylists
        )
    }
}
