package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Payload containing shareable audio content URIs for a playlist without leaking Android Context.
 */
data class PlaylistSharePayload(
    val title: String,
    val uris: List<String>,
    val skippedCount: Int = 0,
    val totalCount: Int = 0
)

class SharePlaylistUseCase @Inject constructor(
    private val playlistRepository: PlaylistRepository
) {
    suspend operator fun invoke(
        playlistId: Long,
        playlistName: String,
        playlistType: PlaylistType,
        trackCount: Int
    ): Result<PlaylistSharePayload> {
        if (playlistType == PlaylistType.RECENTLY_ADDED ||
            playlistType == PlaylistType.RECENTLY_PLAYED ||
            playlistType == PlaylistType.MOST_PLAYED
        ) {
            return Result.failure(IllegalArgumentException("Cannot share dynamic system playlists"))
        }
        if (trackCount <= 0) {
            return Result.failure(IllegalStateException("Cannot share an empty playlist"))
        }
        return try {
            val songs = playlistRepository.getPlaylistSongs(playlistId, playlistType).first()
            if (songs.isEmpty()) {
                return Result.failure(IllegalStateException("Cannot share an empty playlist"))
            }

            // Resolve shareable content URIs (filtering out missing/unreadable URIs)
            val shareableUris = songs.mapNotNull { song ->
                val uriStr = song.contentUri.ifBlank {
                    if (song.id > 0) "content://media/external/audio/media/${song.id}" else ""
                }
                if (uriStr.isNotBlank()) uriStr else null
            }.distinct()

            val skippedCount = songs.size - shareableUris.size
            if (shareableUris.isEmpty()) {
                return Result.failure(IllegalStateException("No valid shareable audio files found"))
            }

            Result.success(
                PlaylistSharePayload(
                    title = playlistName,
                    uris = shareableUris,
                    skippedCount = skippedCount,
                    totalCount = songs.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend operator fun invoke(playlist: Playlist): Result<PlaylistSharePayload> {
        return invoke(playlist.id, playlist.name, playlist.type, playlist.trackCount)
    }
}
