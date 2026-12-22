package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.sftwr.cleandevelopment.musicplayer.library.core.equalizer.EqualizerAudioFxManager
import com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect.SoundEffectAudioFxManager
import javax.inject.Inject

/**
 * Controller responsible for managing attaching audio session IDs to audio effect engines
 * (Equalizer and SoundEffect AudioFx managers) and releasing them cleanly.
 */
@OptIn(UnstableApi::class)
internal class AudioFxController @Inject constructor(
    private val equalizerAudioFxManager: EqualizerAudioFxManager,
    private val soundEffectAudioFxManager: SoundEffectAudioFxManager,
) {
    fun attachAudioFxSession(sessionId: Int) {
        if (sessionId > 0) {
            equalizerAudioFxManager.attachAudioSession(sessionId)
            soundEffectAudioFxManager.attachAudioSession(sessionId)
        }
    }

    fun attachCurrentPlayerAudioFxSession(player: ExoPlayer) {
        val sessionId = try {
            player.audioSessionId
        } catch (_: Exception) {
            0
        }
        attachAudioFxSession(sessionId)
    }

    fun releaseEffects() {
        equalizerAudioFxManager.releaseEffects()
        soundEffectAudioFxManager.releaseEffects()
    }
}
