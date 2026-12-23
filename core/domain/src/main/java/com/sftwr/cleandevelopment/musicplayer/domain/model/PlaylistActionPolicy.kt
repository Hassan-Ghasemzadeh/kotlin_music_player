package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Policy resolver mapping playlist metadata and state to capabilities and allowed menu actions.
 */
object PlaylistActionPolicy {

    fun getCapabilities(playlist: Playlist): PlaylistCapabilities {
        return getCapabilities(playlist.type, playlist.trackCount)
    }

    fun getCapabilities(isCustom: Boolean, trackCount: Int): PlaylistCapabilities {
        val type = if (isCustom) PlaylistType.CUSTOM else PlaylistType.RECENTLY_ADDED
        return getCapabilities(type, trackCount)
    }

    fun getCapabilities(type: PlaylistType, trackCount: Int): PlaylistCapabilities {
        val isCustom = type == PlaylistType.CUSTOM
        val hasTracks = trackCount > 0
        val isShareableType = type == PlaylistType.CUSTOM || type == PlaylistType.FAVORITES
        return PlaylistCapabilities(
            canPlay = hasTracks,
            canRename = isCustom,
            canDelete = isCustom,
            canShare = hasTracks && isShareableType
        )
    }

    fun getAvailableActions(playlist: Playlist): List<PlaylistMenuAction> {
        return getAvailableActions(playlist.type)
    }

    fun getAvailableActions(isCustom: Boolean): List<PlaylistMenuAction> {
        val type = if (isCustom) PlaylistType.CUSTOM else PlaylistType.RECENTLY_ADDED
        return getAvailableActions(type)
    }

    fun getAvailableActions(type: PlaylistType): List<PlaylistMenuAction> {
        return when (type) {
            PlaylistType.CUSTOM -> listOf(
                PlaylistMenuAction.PLAY,
                PlaylistMenuAction.RENAME,
                PlaylistMenuAction.DELETE,
                PlaylistMenuAction.SHARE
            )
            PlaylistType.FAVORITES -> listOf(
                PlaylistMenuAction.PLAY,
                PlaylistMenuAction.SHARE
            )
            PlaylistType.RECENTLY_ADDED,
            PlaylistType.RECENTLY_PLAYED,
            PlaylistType.MOST_PLAYED -> listOf(
                PlaylistMenuAction.PLAY
            )
        }
    }
}
