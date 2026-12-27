package com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalAlbumArtworkEnabled
import com.sftwr.cleandevelopment.musicplayer.library.core.util.extractAlbumArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jetpack Compose wrapper for [RadialVisualizerView].
 * Renders 112 discrete radial frequency bars in an 8-sector continuous terraced wave crown
 * surrounding a central circular album art disc.
 *
 * Visualizer canvas is generously sized relative to [discRatio] so tall peak bars
 * step outward without window or surface clipping.
 */
@Composable
fun DynamicScaleVisualizer(
    fftData: FloatArray,
    albumArtUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = Dp.Unspecified,
    discRatio: Float = 0.86f,
    discSize: Dp = Dp.Unspecified,
) {
    val context = LocalContext.current

    val albumArtBytes by produceState<Bitmap?>(initialValue = null, key1 = albumArtUrl) {
        value = if (!albumArtUrl.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                albumArtUrl.toUri().extractAlbumArt(context)
            }
        } else {
            null
        }
    }

    val visualizerView = remember {
        RadialVisualizerView(context).apply {
            this.discRatio = discRatio
            this.isPlaying = isPlaying
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    visualizerView.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isPlaying) {
                        visualizerView.resume()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            visualizerView.pause()
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val maxAvailable = minOf(this.maxWidth, this.maxHeight)
        val containerSize = if ((size != Dp.Unspecified) && (size < maxAvailable)) size else maxAvailable
        val actualDiscSize = if (discSize != Dp.Unspecified) discSize else containerSize * discRatio

        Box(
            modifier = Modifier.size(containerSize),
            contentAlignment = Alignment.Center,
        ) {
            // Layer 1: Canvas-backed Audio-Reactive Radial Visualizer View
            AndroidView(
                factory = { visualizerView },
                modifier = Modifier.fillMaxSize(),
            ) { view ->
                view.updateFft(fftData)
                view.discRatio = discRatio
                view.isPlaying = isPlaying
            }

            // Layer 2: Central Circular Album Art Disc
            Box(
                modifier = Modifier
                    .size(actualDiscSize)
                    .clip(CircleShape)
                    .background(Color(0xFF1D1838))
                    .border(
                        width = 3.dp,
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFFFB300), // Golden Yellow
                                Color(0xFFFF5722), // Deep Warm Orange
                                Color(0xFFFF2D55), // Vibrant Coral Pink
                                Color(0xFFFFB300), // Golden Yellow
                            ),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val isAlbumArtworkEnabled = LocalAlbumArtworkEnabled.current
                if (isAlbumArtworkEnabled && (albumArtBytes != null)) {
                    AsyncImage(
                        model = albumArtBytes,
                        contentDescription = "Album Cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                } else {
                    Image(
                        painter = painterResource(id = com.sftwr.cleandevelopment.musicplayer.home.R.drawable.ic_default_album_art),
                        contentDescription = null,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }
}
