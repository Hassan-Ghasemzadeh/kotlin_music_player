package com.sftwr.cleandevelopment.musicplayer.data.util

import com.sftwr.cleandevelopment.musicplayer.domain.model.ExportedPlaylist

data class M3uPlaylist(
    val uuid: String? = null,
    val name: String,
    val tracks: List<M3uTrack>
)

data class M3uTrack(
    val path: String,
    val title: String? = null,
    val artist: String? = null,
    val durationSeconds: Long? = null
)

object M3uPlaylistParser {

    /**
     * Exports a list of [ExportedPlaylist] objects into standard Extended M3U string format.
     */
    fun exportToM3u(playlists: List<ExportedPlaylist>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")

        for (playlist in playlists) {
            sb.appendLine()
            sb.appendLine("#EXTPLAYLIST:${playlist.name}")
            if (!playlist.uuid.isNullOrBlank()) {
                sb.appendLine("#EXTPLAYLIST-UUID:${playlist.uuid}")
            }
            for (track in playlist.tracks) {
                val durationSec = if (track.duration > 0) track.duration / 1000 else -1L
                val extInfText = buildString {
                    append("#EXTINF:")
                    append(durationSec)
                    append(",")
                    if (track.artist.isNotBlank() && track.artist != "Unknown Artist") {
                        append(track.artist)
                        append(" - ")
                    }
                    append(track.title.ifBlank { "Unknown Track" })
                }
                sb.appendLine(extInfText)
                val location = track.path.ifBlank { "content://media/external/audio/media/${track.id}" }
                sb.appendLine(location)
            }
        }
        return sb.toString()
    }

    /**
     * Parses M3U/M3U8 text content into a list of [M3uPlaylist] objects.
     * Supports #EXTM3U, #EXTPLAYLIST / #PLAYLIST, #EXTPLAYLIST-UUID / #EXTPLAYLIST-ID,
     * and #EXTINF directives, as well as simple unannotated path lists.
     */
    fun parseM3u(content: String, fallbackPlaylistName: String = "Imported Playlist"): List<M3uPlaylist> {
        val lines = content.lines()
        val playlists = mutableListOf<M3uPlaylist>()

        var currentPlaylistName: String? = null
        var currentPlaylistUuid: String? = null
        val currentTracks = mutableListOf<M3uTrack>()

        var pendingDurationSec: Long? = null
        var pendingArtist: String? = null
        var pendingTitle: String? = null

        fun flushCurrentPlaylist() {
            if (currentTracks.isNotEmpty() || currentPlaylistName != null) {
                val nameToUse = currentPlaylistName?.ifBlank { null } ?: fallbackPlaylistName
                playlists.add(
                    M3uPlaylist(
                        uuid = currentPlaylistUuid,
                        name = nameToUse,
                        tracks = currentTracks.toList()
                    )
                )
                currentTracks.clear()
            }
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#")) {
                val upperLine = line.uppercase()
                when {
                    upperLine.startsWith("#EXTPLAYLIST-UUID:") || upperLine.startsWith("#EXTPLAYLIST-ID:") || upperLine.startsWith("#PLAYLIST-UUID:") -> {
                        currentPlaylistUuid = line.substringAfter(":").trim().ifBlank { null }
                    }
                    upperLine.startsWith("#EXTPLAYLIST:") || upperLine.startsWith("#PLAYLIST:") -> {
                        flushCurrentPlaylist()
                        val headerName = line.substringAfter(":").trim()
                        currentPlaylistName = headerName.ifBlank { fallbackPlaylistName }
                        currentPlaylistUuid = null
                        pendingDurationSec = null
                        pendingArtist = null
                        pendingTitle = null
                    }
                    upperLine.startsWith("#EXTINF:") -> {
                        val body = line.substringAfter(":").trim()
                        val commaIndex = body.indexOf(',')
                        if (commaIndex != -1) {
                            val durationStr = body.substring(0, commaIndex).trim()
                            pendingDurationSec = durationStr.toLongOrNull()

                            val meta = body.substring(commaIndex + 1).trim()
                            if (meta.contains(" - ")) {
                                pendingArtist = meta.substringBefore(" - ").trim().ifBlank { null }
                                pendingTitle = meta.substringAfter(" - ").trim().ifBlank { null }
                            } else {
                                pendingArtist = null
                                pendingTitle = meta.ifBlank { null }
                            }
                        } else {
                            pendingDurationSec = body.toLongOrNull()
                            pendingArtist = null
                            pendingTitle = null
                        }
                    }
                }
            } else {
                val track = M3uTrack(
                    path = line,
                    title = pendingTitle,
                    artist = pendingArtist,
                    durationSeconds = pendingDurationSec
                )
                currentTracks.add(track)

                pendingDurationSec = null
                pendingArtist = null
                pendingTitle = null
            }
        }

        flushCurrentPlaylist()

        return playlists
    }
}
