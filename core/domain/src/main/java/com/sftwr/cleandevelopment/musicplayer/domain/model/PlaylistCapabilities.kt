package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Explicit capabilities model defining allowed actions for a playlist.
 */
data class PlaylistCapabilities(
    val canPlay: Boolean,
    val canRename: Boolean,
    val canDelete: Boolean,
    val canShare: Boolean,
    val isPlayable: Boolean = canPlay,
    val isShareable: Boolean = canShare
)
