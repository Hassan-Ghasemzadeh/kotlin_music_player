package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.tracks.ui.SongUiModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Adapter responsible for observing player settings and applying playback parameters,
 * ReplayGain, crossfade duration, skip-silence, and album artwork toggles cleanly.
 */
@OptIn(UnstableApi::class)
internal class PlaybackSettingsAdapter(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val crossfadeCoordinator: PlayerCrossfadeCoordinator,
    private val playerA: ExoPlayer,
    private val playerB: ExoPlayer,
    private val exoPlayer: CrossfadeForwardingPlayer,
    private val artworkCacheManager: ArtworkCacheManager,
    private val playerScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val runOnMainThread: (() -> Unit) -> Unit,
) {
    var isAlbumArtworkEnabled: Boolean = true
        private set

    private var settingsJob: Job? = null

    fun startObservingSettings(
        activeQueueSupplier: () -> List<SongUiModel>,
        allSongsSupplier: () -> List<SongUiModel>,
        isPlayingSupplier: () -> Boolean,
        startCrossfadeVolumeMonitor: () -> Unit,
        onUpdateIsPlayingState: () -> Unit,
    ) {
        settingsJob?.cancel()
        settingsJob = playerScope.launch {
            getSettingsUseCase().collect { settings ->
                val prevArtworkEnabled = isAlbumArtworkEnabled
                isAlbumArtworkEnabled = settings.isAlbumArtworkEnabled

                runOnMainThread {
                    // Update MediaItems artwork if artwork setting changed
                    if (prevArtworkEnabled != isAlbumArtworkEnabled) {
                        val count = exoPlayer.mediaItemCount
                        if (count > 0) {
                            val activeQueue = activeQueueSupplier()
                            val allSongs = allSongsSupplier()
                            val currentItems = (0 until count).map { exoPlayer.getMediaItemAt(it) }
                            val newItems = currentItems.map { item ->
                                val id = item.mediaId
                                val song = activeQueue.find { it.id == id }
                                    ?: allSongs.find { it.id == id }
                                song?.toMediaItem(
                                    isAlbumArtworkEnabled = isAlbumArtworkEnabled,
                                    artworkBytes = artworkCacheManager.artworkCache[song.id]
                                ) ?: item
                            }
                            val idx = exoPlayer.currentMediaItemIndex
                            val pos = exoPlayer.currentPosition
                            exoPlayer.setMediaItems(newItems.toMutableList(), idx, pos)
                            exoPlayer.prepare()
                        }
                    }

                    // Update playback speed, pitch, skip silence, and ReplayGain
                    val params = PlaybackParameters(settings.playbackSpeed, settings.playbackPitch)
                    playerA.playbackParameters = params
                    playerB.playbackParameters = params
                    playerA.skipSilenceEnabled = settings.skipSilenceEnabled
                    playerB.skipSilenceEnabled = settings.skipSilenceEnabled
                    crossfadeCoordinator.currentReplayGainMode = settings.replayGainMode

                    val isPlaying = isPlayingSupplier()
                    crossfadeCoordinator.setPlayerVolume(
                        crossfadeCoordinator.currentPlayer,
                        if (isPlaying) 1.0f else crossfadeCoordinator.currentPlayer.volume
                    )
                    if (crossfadeCoordinator.isCrossfading) {
                        crossfadeCoordinator.setPlayerVolume(crossfadeCoordinator.nextPlayer, 1.0f)
                    }

                    val changed = crossfadeCoordinator.crossfadeDurationSeconds != settings.crossfadeDurationSeconds
                    crossfadeCoordinator.crossfadeDurationSeconds = settings.crossfadeDurationSeconds
                    if (changed) {
                        if (isPlaying && crossfadeCoordinator.crossfadeDurationSeconds > 0) {
                            startCrossfadeVolumeMonitor()
                        } else if (crossfadeCoordinator.crossfadeDurationSeconds == 0) {
                            crossfadeCoordinator.cancelCrossfade { onUpdateIsPlayingState() }
                        }
                    }
                }
            }
        }
    }

    fun stopObservingSettings() {
        settingsJob?.cancel()
        settingsJob = null
    }
}
