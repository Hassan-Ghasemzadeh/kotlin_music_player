package com.sftwr.cleandevelopment.musicplayer.library.presentation.player.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.NoLyricPromptView
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lyrics.ui.SynchronizedLyricView
import com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.components.NeonCircularVisualizer
import com.sftwr.cleandevelopment.musicplayer.model.Lyric
import com.sftwr.cleandevelopment.musicplayer.model.VisualizerStyle
import kotlinx.coroutines.launch

@Composable
fun PlayerArtworkView(
    sheetProgress: Float,
    swipeArtworkToSkip: Boolean,
    isLyricOverlayActive: Boolean,
    currentLyric: Lyric?,
    currentPositionMs: Long,
    visualizerStyle: VisualizerStyle,
    fftData: FloatArray,
    songUri: String?,
    isPlaying: Boolean,
    isExiting: Boolean,
    isResumed: Boolean,
    onToggleLyricOverlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onEditLyricClick: () -> Unit,
    onCloseLyricOverlay: () -> Unit,
    onOpenLyricSourceDialog: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val screenWidthPx = with(density) { 350.dp.toPx() }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()

    val artworkModifier = if (swipeArtworkToSkip) {
        Modifier
            .graphicsLayer { translationX = animatedOffset.value }
            .pointerInput(swipeArtworkToSkip) {
                detectHorizontalDragGestures(
                    onDragCancel = {
                        scope.launch {
                            animatedOffset.animateTo(
                                0f,
                                animationSpec = androidx.compose.animation.core.spring()
                            )
                            dragOffset = 0f
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            if (dragOffset < -80f) {
                                animatedOffset.animateTo(
                                    -screenWidthPx,
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                )
                                onSkipNext()
                                animatedOffset.snapTo(screenWidthPx)
                                animatedOffset.animateTo(
                                    0f,
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                )
                            } else if (dragOffset > 80f) {
                                animatedOffset.animateTo(
                                    screenWidthPx,
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                )
                                onSkipPrevious()
                                animatedOffset.snapTo(-screenWidthPx)
                                animatedOffset.animateTo(
                                    0f,
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                )
                            } else {
                                animatedOffset.animateTo(
                                    0f,
                                    animationSpec = androidx.compose.animation.core.spring()
                                )
                            }
                            dragOffset = 0f
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                        scope.launch {
                            animatedOffset.snapTo(animatedOffset.value + dragAmount)
                        }
                    }
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val scale = 0.6f + 0.4f * sheetProgress
                scaleX = scale
                scaleY = scale
                alpha = ((sheetProgress - 0.05f) / 0.95f).coerceIn(0f, 1f)
            }
            .then(artworkModifier)
            .clickable {
                onToggleLyricOverlay()
            },
        contentAlignment = Alignment.Center
    ) {
        if (isLyricOverlayActive) {
            val activeLyric = currentLyric
            val hasLyrics = activeLyric != null && activeLyric.content.isNotBlank()
            if (hasLyrics) {
                SynchronizedLyricView(
                    lyric = activeLyric,
                    currentPositionMs = currentPositionMs,
                    onSeekTo = onSeekTo,
                    onEditClick = onEditLyricClick,
                    onCloseClick = onCloseLyricOverlay
                )
            } else {
                NoLyricPromptView(
                    onClick = onOpenLyricSourceDialog,
                    onCloseClick = onCloseLyricOverlay
                )
            }
        } else {
            NeonCircularVisualizer(
                type = visualizerStyle.type,
                fftData = fftData,
                albumArtUrl = songUri,
                isPlaying = isPlaying && !isExiting && isResumed,
                modifier = Modifier.fillMaxSize(),
                size = Dp.Unspecified,
                discRatio = 0.86f
            )
        }
    }
}
