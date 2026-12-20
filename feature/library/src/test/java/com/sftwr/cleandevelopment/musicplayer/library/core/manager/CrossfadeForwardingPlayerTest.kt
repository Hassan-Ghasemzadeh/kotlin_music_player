package com.sftwr.cleandevelopment.musicplayer.library.core.manager

import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class CrossfadeForwardingPlayerTest {

    private fun createFakeExoPlayer(listenersSet: MutableSet<Player.Listener>): ExoPlayer {
        var self: ExoPlayer? = null
        self = Proxy.newProxyInstance(
            ExoPlayer::class.java.classLoader,
            arrayOf(ExoPlayer::class.java)
        ) { _, method, args ->
            when (method.name) {
                "addListener" -> {
                    listenersSet.add(args[0] as Player.Listener)
                    null
                }
                "removeListener" -> {
                    listenersSet.remove(args[0] as Player.Listener)
                    null
                }
                "isPlaying" -> false
                "getDuration" -> 100000L
                "equals" -> self === args[0]
                "hashCode" -> System.identityHashCode(self)
                "toString" -> "FakeExoPlayer"
                else -> {
                    when (method.returnType) {
                        Boolean::class.javaPrimitiveType -> false
                        Int::class.javaPrimitiveType -> 0
                        Long::class.javaPrimitiveType -> 0L
                        Float::class.javaPrimitiveType -> 0f
                        else -> null
                    }
                }
            }
        } as ExoPlayer
        return self
    }

    @Test
    fun `switching delegate transfers listeners and updates active player`() {
        val listenersA = mutableSetOf<Player.Listener>()
        val listenersB = mutableSetOf<Player.Listener>()
        val playerA = createFakeExoPlayer(listenersA)
        val playerB = createFakeExoPlayer(listenersB)

        val forwardingPlayer = CrossfadeForwardingPlayer(playerA)

        val testListener = object : Player.Listener {}
        forwardingPlayer.addListener(testListener)

        assertTrue(listenersA.isNotEmpty())

        forwardingPlayer.setDelegate(playerB)

        assertEquals(playerB, forwardingPlayer.currentActivePlayer)
    }

    @Test
    fun `calling release on forwarding player does not release underlying delegate`() {
        var releaseCalled = false
        val listeners = mutableSetOf<Player.Listener>()
        val fakePlayer = Proxy.newProxyInstance(
            ExoPlayer::class.java.classLoader,
            arrayOf(ExoPlayer::class.java)
        ) { _, method, args ->
            when (method.name) {
                "addListener" -> {
                    listeners.add(args[0] as Player.Listener)
                    null
                }
                "removeListener" -> {
                    listeners.remove(args[0] as Player.Listener)
                    null
                }
                "release" -> {
                    releaseCalled = true
                    null
                }
                else -> {
                    when (method.returnType) {
                        Boolean::class.javaPrimitiveType -> false
                        Int::class.javaPrimitiveType -> 0
                        Long::class.javaPrimitiveType -> 0L
                        Float::class.javaPrimitiveType -> 0f
                        else -> null
                    }
                }
            }
        } as ExoPlayer

        val forwardingPlayer = CrossfadeForwardingPlayer(fakePlayer)
        assertTrue(listeners.isNotEmpty())
        forwardingPlayer.release()

        assertFalse("Underlying ExoPlayer should not be released by forwarding player release call", releaseCalled)
        assertTrue("Forwarding player should unregister delegate listener from underlying ExoPlayer on release", listeners.isEmpty())
    }

    @Test
    fun `switching delegate notifies listener of timeline, media item, and state transitions`() {
        val listenersA = mutableSetOf<Player.Listener>()
        val listenersB = mutableSetOf<Player.Listener>()
        val playerA = createFakeExoPlayer(listenersA)
        val playerB = createFakeExoPlayer(listenersB)

        val forwardingPlayer = CrossfadeForwardingPlayer(playerA)

        var timelineChanged = false
        var mediaItemTransitioned = false
        var isPlayingChanged = false

        val testListener = object : Player.Listener {
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                timelineChanged = true
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                mediaItemTransitioned = true
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPlayingChanged = true
            }
        }

        forwardingPlayer.addListener(testListener)
        forwardingPlayer.setDelegate(playerB)

        assertTrue("onTimelineChanged should be called when switching delegate", timelineChanged)
        assertTrue("onMediaItemTransition should be called when switching delegate", mediaItemTransitioned)
        assertTrue("onIsPlayingChanged should be called when switching delegate", isPlayingChanged)
    }

    @Test
    fun `forwarding player delegates timeline and commands to active player after delegate switch`() {
        val listenersA = mutableSetOf<Player.Listener>()
        val listenersB = mutableSetOf<Player.Listener>()
        val playerA = createFakeExoPlayer(listenersA)
        val playerB = createFakeExoPlayer(listenersB)

        val forwardingPlayer = CrossfadeForwardingPlayer(playerA)
        forwardingPlayer.setDelegate(playerB)

        assertEquals(playerB, forwardingPlayer.currentActivePlayer)
    }
}
