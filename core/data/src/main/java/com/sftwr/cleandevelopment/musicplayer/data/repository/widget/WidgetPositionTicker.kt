package com.sftwr.cleandevelopment.musicplayer.data.repository.widget

import com.sftwr.cleandevelopment.musicplayer.domain.model.WidgetPlaybackState
import com.sftwr.cleandevelopment.musicplayer.domain.widget.WidgetStateNotifier
import com.sftwr.cleandevelopment.musicplayer.model.Lyric
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Collaborator managing periodic position ticker and widget lyric synchronization.
 */
internal class WidgetPositionTicker(
    private val scope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher
) {
    private var tickerJob: Job? = null

    fun start(
        isPlaying: Boolean,
        currentStateSupplier: () -> WidgetPlaybackState,
        calculateCurrentPositionMs: (WidgetPlaybackState) -> Long,
        updateBasePosition: (Long) -> Unit,
        onStateUpdated: (WidgetPlaybackState) -> Unit,
        persistStateToDataStore: suspend (WidgetPlaybackState) -> Unit,
        widgetStateNotifierProvider: () -> WidgetStateNotifier?
    ) {
        tickerJob?.cancel()
        if (!isPlaying) return

        tickerJob = scope.launch(defaultDispatcher) {
            var lastPublishedLyricIndex: Int? = null
            var lastPublishedBucket: Long? = null
            var lastPersistedSecond: Long? = null

            while (isActive) {
                val current = currentStateSupplier()
                if (!current.isPlaying) break

                val currentPos = calculateCurrentPositionMs(current)
                val newLyricIndex = calculateLyricIndex(current.lyrics, currentPos)
                val currentFiveSecondBucket = currentPos / 5000L
                val currentSecond = currentPos / 1000L

                val hasValidDuration = current.durationMs > 1L
                val hasEnded = hasValidDuration && currentPos >= current.durationMs
                val lineChanged = lastPublishedLyricIndex == null || lastPublishedLyricIndex != newLyricIndex
                val progressBucketChanged = lastPublishedBucket == null || lastPublishedBucket != currentFiveSecondBucket

                if (hasEnded) {
                    val endedState = current.copy(
                        currentPositionMs = current.durationMs,
                        isPlaying = false,
                        lastUpdatedTimestamp = System.currentTimeMillis()
                    )
                    updateBasePosition(current.durationMs)
                    onStateUpdated(endedState)
                    persistStateToDataStore(endedState)
                    break
                } else if (lineChanged) {
                    lastPublishedLyricIndex = newLyricIndex
                    lastPublishedBucket = currentFiveSecondBucket

                    val updatedState = current.copy(
                        currentPositionMs = currentPos,
                        lastUpdatedTimestamp = System.currentTimeMillis()
                    )
                    onStateUpdated(updatedState)
                    widgetStateNotifierProvider()?.updateAllWidgets(updatedState)

                    if (lastPersistedSecond == null || (currentSecond - lastPersistedSecond) >= 10) {
                        lastPersistedSecond = currentSecond
                        persistStateToDataStore(updatedState)
                    }
                } else if (progressBucketChanged) {
                    lastPublishedBucket = currentFiveSecondBucket

                    val updatedState = current.copy(
                        currentPositionMs = currentPos,
                        lastUpdatedTimestamp = System.currentTimeMillis()
                    )
                    onStateUpdated(updatedState)
                    widgetStateNotifierProvider()?.updateAllWidgets(updatedState)
                } else {
                    onStateUpdated(current.copy(currentPositionMs = currentPos))
                }

                delay(300L)
            }
        }
    }

    fun stop() {
        tickerJob?.cancel()
    }

    private fun calculateLyricIndex(lyrics: Lyric?, positionMs: Long): Int {
        val lines = lyrics?.lines ?: return -1
        if (lines.isEmpty()) return -1
        val index = lines.indexOfLast { it.timeMs <= positionMs }
        return if (index >= 0) index else 0
    }
}
