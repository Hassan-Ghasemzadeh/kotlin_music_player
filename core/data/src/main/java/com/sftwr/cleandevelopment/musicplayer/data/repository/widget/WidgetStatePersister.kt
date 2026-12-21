package com.sftwr.cleandevelopment.musicplayer.data.repository.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.sftwr.cleandevelopment.musicplayer.data.repository.WidgetPreferencesKeys
import com.sftwr.cleandevelopment.musicplayer.domain.model.Song
import com.sftwr.cleandevelopment.musicplayer.domain.model.WidgetPlaybackState
import com.sftwr.cleandevelopment.musicplayer.domain.widget.WidgetStateNotifier
import kotlinx.coroutines.flow.first

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "music_player_widget_prefs")

/**
 * Collaborator managing DataStore persistence and widget update notifications for [WidgetMusicRepositoryImpl].
 */
internal class WidgetStatePersister(
    private val context: Context,
    private val widgetStateNotifierProvider: () -> WidgetStateNotifier?
) {
    suspend fun restoreState(): WidgetPlaybackState? {
        return runCatching {
            val prefs = context.widgetDataStore.data.first()
            val songId = prefs[WidgetPreferencesKeys.KEY_SONG_ID]
            val title = prefs[WidgetPreferencesKeys.KEY_TRACK_TITLE]
            if (songId != null && title != null) {
                val artist = prefs[WidgetPreferencesKeys.KEY_ARTIST_NAME] ?: "Unknown Artist"
                val album = prefs[WidgetPreferencesKeys.KEY_ALBUM_NAME] ?: "Unknown Album"
                val artUri = prefs[WidgetPreferencesKeys.KEY_ALBUM_ART_URI]
                val isPlaying = prefs[WidgetPreferencesKeys.KEY_IS_PLAYING] ?: false
                val position = prefs[WidgetPreferencesKeys.KEY_CURRENT_POSITION] ?: 0L
                val duration = prefs[WidgetPreferencesKeys.KEY_DURATION] ?: 233000L
                val isShuffle = prefs[WidgetPreferencesKeys.KEY_IS_SHUFFLE] ?: false
                val isFavorite = prefs[WidgetPreferencesKeys.KEY_IS_FAVORITE] ?: false
                val hasNext = prefs[WidgetPreferencesKeys.KEY_HAS_NEXT] ?: true
                val hasPrevious = prefs[WidgetPreferencesKeys.KEY_HAS_PREVIOUS] ?: false
                val revision = prefs[WidgetPreferencesKeys.KEY_REVISION] ?: System.currentTimeMillis()

                val song = Song(
                    id = songId,
                    title = title,
                    artist = artist,
                    album = album,
                    albumId = -1L,
                    contentUri = "",
                    albumArtUri = if (artUri.isNullOrEmpty()) null else artUri,
                    duration = duration,
                    isFavorite = isFavorite
                )

                WidgetPlaybackState(
                    currentSong = song,
                    isPlaying = isPlaying,
                    currentPositionMs = position,
                    durationMs = duration,
                    isShuffleEnabled = isShuffle,
                    isFavorite = isFavorite,
                    hasNext = hasNext,
                    hasPrevious = hasPrevious,
                    lastUpdatedTimestamp = revision
                )
            } else null
        }.getOrNull()
    }

    suspend fun persistStateToDataStore(state: WidgetPlaybackState) {
        runCatching {
            context.widgetDataStore.edit { prefs ->
                state.currentSong?.let { song ->
                    prefs[WidgetPreferencesKeys.KEY_SONG_ID] = song.id
                    prefs[WidgetPreferencesKeys.KEY_TRACK_TITLE] = song.title
                    prefs[WidgetPreferencesKeys.KEY_ARTIST_NAME] = song.artist
                    prefs[WidgetPreferencesKeys.KEY_ALBUM_NAME] = song.album
                    prefs[WidgetPreferencesKeys.KEY_ALBUM_ART_URI] = song.albumArtUri ?: ""
                }
                prefs[WidgetPreferencesKeys.KEY_IS_PLAYING] = state.isPlaying
                prefs[WidgetPreferencesKeys.KEY_CURRENT_POSITION] = state.currentPositionMs
                prefs[WidgetPreferencesKeys.KEY_DURATION] = state.durationMs
                prefs[WidgetPreferencesKeys.KEY_IS_SHUFFLE] = state.isShuffleEnabled
                prefs[WidgetPreferencesKeys.KEY_IS_FAVORITE] = state.isFavorite
                prefs[WidgetPreferencesKeys.KEY_HAS_NEXT] = state.hasNext
                prefs[WidgetPreferencesKeys.KEY_HAS_PREVIOUS] = state.hasPrevious
                prefs[WidgetPreferencesKeys.KEY_REVISION] = state.lastUpdatedTimestamp
                prefs[WidgetPreferencesKeys.KEY_ACTIVE_LYRIC_INDEX] = state.currentLyricIndex
            }

            widgetStateNotifierProvider()?.updateAllWidgets(state)
        }
    }
}
