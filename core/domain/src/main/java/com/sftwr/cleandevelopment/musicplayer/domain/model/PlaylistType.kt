package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Categorizes a playlist as SMART/System vs user-created CUSTOM.
 */
enum class PlaylistKind {
    SMART,
    CUSTOM
}

/**
 * Represents the type of playlist:
 * - Default smart playlists (RECENTLY_ADDED, RECENTLY_PLAYED, MOST_PLAYED, FAVORITES)
 * - User-created custom playlists (CUSTOM)
 */
enum class PlaylistType(val kind: PlaylistKind) {
    RECENTLY_ADDED(PlaylistKind.SMART),
    RECENTLY_PLAYED(PlaylistKind.SMART),
    MOST_PLAYED(PlaylistKind.SMART),
    FAVORITES(PlaylistKind.SMART),
    CUSTOM(PlaylistKind.CUSTOM);

    val isSmart: Boolean get() = kind == PlaylistKind.SMART
    val isCustom: Boolean get() = kind == PlaylistKind.CUSTOM
}
