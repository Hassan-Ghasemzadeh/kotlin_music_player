package com.sftwr.cleandevelopment.musicplayer.domain.policy

import com.sftwr.cleandevelopment.musicplayer.domain.model.Playlist
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistActionPolicy
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistMenuAction
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistActionPolicyTest {

    @Test
    fun dynamicSystemPlaylists_recentlyAddedPlayedMostPlayed_cannotBeShared() {
        val recentlyAdded = Playlist.Default(id = -1L, name = "Recently Added", trackCount = 10, type = PlaylistType.RECENTLY_ADDED)
        val recentlyPlayed = Playlist.Default(id = -2L, name = "Recently Played", trackCount = 10, type = PlaylistType.RECENTLY_PLAYED)
        val mostPlayed = Playlist.Default(id = -3L, name = "Most Played", trackCount = 10, type = PlaylistType.MOST_PLAYED)

        listOf(recentlyAdded, recentlyPlayed, mostPlayed).forEach { playlist ->
            val capabilities = PlaylistActionPolicy.getCapabilities(playlist)
            val actions = PlaylistActionPolicy.getAvailableActions(playlist)

            assertTrue(capabilities.canPlay)
            assertFalse(capabilities.canRename)
            assertFalse(capabilities.canDelete)
            assertFalse(capabilities.canShare)

            assertEquals(listOf(PlaylistMenuAction.PLAY), actions)
        }
    }

    @Test
    fun favoritesPlaylist_canBeShared() {
        val favorites = Playlist.Default(id = -4L, name = "Favorite Tracks", trackCount = 5, type = PlaylistType.FAVORITES)

        val capabilities = PlaylistActionPolicy.getCapabilities(favorites)
        val actions = PlaylistActionPolicy.getAvailableActions(favorites)

        assertTrue(capabilities.canPlay)
        assertFalse(capabilities.canRename)
        assertFalse(capabilities.canDelete)
        assertTrue(capabilities.canShare)

        assertEquals(listOf(PlaylistMenuAction.PLAY, PlaylistMenuAction.SHARE), actions)
    }

    @Test
    fun customPlaylist_hasCorrectCapabilitiesAndActions() {
        val customPlaylist = Playlist.Custom(
            id = 100L,
            name = "My Favorites",
            trackCount = 5
        )

        val capabilities = PlaylistActionPolicy.getCapabilities(customPlaylist)
        val actions = PlaylistActionPolicy.getAvailableActions(customPlaylist)

        assertTrue(capabilities.canPlay)
        assertTrue(capabilities.canRename)
        assertTrue(capabilities.canDelete)
        assertTrue(capabilities.canShare)

        assertEquals(
            listOf(
                PlaylistMenuAction.PLAY,
                PlaylistMenuAction.RENAME,
                PlaylistMenuAction.DELETE,
                PlaylistMenuAction.SHARE
            ),
            actions
        )
    }

    @Test
    fun emptyPlaylist_disablesPlayAndShareCapabilities() {
        val emptyCustomPlaylist = Playlist.Custom(
            id = 101L,
            name = "Empty List",
            trackCount = 0
        )

        val capabilities = PlaylistActionPolicy.getCapabilities(emptyCustomPlaylist)

        assertFalse(capabilities.canPlay)
        assertTrue(capabilities.canRename)
        assertTrue(capabilities.canDelete)
        assertFalse(capabilities.canShare)
    }
}
