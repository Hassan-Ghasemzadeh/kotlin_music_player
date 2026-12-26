package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.TimeFormatter
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.util.WaveformScrollHelper
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

private const val MIN_TRIM_DURATION_MS = 1000L
private const val AUTO_FOLLOW_COOLDOWN_MS = 1200L

@Composable
fun WaveformTrimmerSection(
    waveformData: AudioWaveformData,
    totalDurationMs: Long,
    trimRange: TrimRange,
    playbackPositionMs: Long,
    zoomLevel: Float,
    scrollOffsetFraction: Float,
    onStartMsChanged: (Long) -> Unit,
    onEndMsChanged: (Long) -> Unit,
    onSeekToPosition: (Long) -> Unit,
    onZoomIn: (Float) -> Unit,
    onZoomOut: (Float) -> Unit,
    onScrollChanged: (Float) -> Unit,
    onInteractionStateChanged: (Boolean) -> Unit = {},
    isPlaying: Boolean = false,
    autoFollowEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalColorPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    val safeDuration = max(1L, totalDurationMs)
    val accentColor = palette.accent
    val unselectedColor = Color.White.copy(alpha = 0.22f)
    val dimmedOverlayColor = Color.Black.copy(alpha = 0.60f)
    val positionIndicatorColor = Color.White

    val spectralGradient = listOf(
        Color(0xFF00E5FF),
        Color(0xFF00FF9D),
        accentColor,
        Color(0xFFE056FD)
    )

    var viewportWidthPx by remember { mutableFloatStateOf(1f) }
    var activeHandleZIndex by remember { mutableIntStateOf(1) }
    var isGesturing by remember { mutableStateOf(false) }
    var lastInteractionTimeMs by remember { mutableLongStateOf(0L) }
    var prevPlaybackPositionMs by remember { mutableLongStateOf(playbackPositionMs) }

    var liveScrollFraction by remember { mutableFloatStateOf(scrollOffsetFraction.coerceIn(0f, 1f)) }
    var lastReportedFraction by remember { mutableFloatStateOf(scrollOffsetFraction.coerceIn(0f, 1f)) }

    val scrollAnimatable = remember { Animatable(scrollOffsetFraction.coerceIn(0f, 1f)) }
    LaunchedEffect(Unit) {
        scrollAnimatable.updateBounds(0f, 1f)
    }

    val coroutineScope = rememberCoroutineScope()
    var autoScrollJob by remember { mutableStateOf<Job?>(null) }

    val currentOnScrollChanged by rememberUpdatedState(onScrollChanged)

    val contentWidthPx = (viewportWidthPx * zoomLevel).coerceAtLeast(1f)
    val maxScrollPx = maxOf(0f, contentWidthPx - viewportWidthPx)
    val effectiveFraction = if (zoomLevel <= 1.0f) 0f else scrollAnimatable.value.coerceIn(0f, 1f)
    val scrollOffsetPx = effectiveFraction * maxScrollPx

    val currentTrimRange by rememberUpdatedState(trimRange)
    val currentSafeDuration by rememberUpdatedState(safeDuration)
    val currentContentWidthPx by rememberUpdatedState(contentWidthPx)
    val currentEffectiveFraction by rememberUpdatedState(effectiveFraction)
    val currentMaxScrollPx by rememberUpdatedState(maxScrollPx)
    val currentZoomLevel by rememberUpdatedState(zoomLevel)
    val currentViewportWidthPx by rememberUpdatedState(viewportWidthPx)
    val currentIsRtl by rememberUpdatedState(isRtl)
    val currentOnStartMsChanged by rememberUpdatedState(onStartMsChanged)
    val currentOnEndMsChanged by rememberUpdatedState(onEndMsChanged)
    val currentOnSeekToPosition by rememberUpdatedState(onSeekToPosition)
    val currentOnZoomIn by rememberUpdatedState(onZoomIn)
    val currentOnZoomOut by rememberUpdatedState(onZoomOut)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionStateChanged)

    fun timeToX(ms: Long): Float {
        return WaveformScrollHelper.timeToX(
            ms = ms,
            totalDurationMs = safeDuration,
            contentWidthPx = contentWidthPx,
            scrollOffsetPx = scrollOffsetPx,
            isRtl = isRtl,
            viewportWidthPx = viewportWidthPx
        )
    }

    fun xToTime(x: Float): Long {
        return WaveformScrollHelper.calculateTargetMsFromTap(
            tapX = x,
            totalDurationMs = currentSafeDuration,
            zoomLevel = currentZoomLevel,
            scrollOffsetFraction = currentEffectiveFraction,
            isRtl = currentIsRtl,
            contentWidth = currentViewportWidthPx
        )
    }

    // Handle manual zoom out / zoom reset, initial zoom-in centering when playing, and external scroll offset changes
    LaunchedEffect(zoomLevel, isPlaying) {
        if (zoomLevel <= 1.0f) {
            autoScrollJob?.cancel()
            liveScrollFraction = 0f
            scrollAnimatable.snapTo(0f)
            if (abs(lastReportedFraction - 0f) > 0.001f) {
                lastReportedFraction = 0f
                currentOnScrollChanged(0f)
            }
        } else if (zoomLevel > 1.0f && isPlaying && WaveformScrollHelper.shouldCenterOnZoomIn(zoomLevel, isPlaying, playbackPositionMs, safeDuration, viewportWidthPx, scrollOffsetPx, isRtl)) {
            autoScrollJob?.cancel()
            val targetFraction = WaveformScrollHelper.calculateScrollFractionForPosition(
                targetMs = playbackPositionMs,
                totalDurationMs = safeDuration,
                zoomLevel = zoomLevel,
                viewportWidthPx = viewportWidthPx,
                targetViewportFraction = 0.5f,
                isRtl = isRtl
            )
            liveScrollFraction = targetFraction
            lastReportedFraction = targetFraction
            currentOnScrollChanged(targetFraction)
            autoScrollJob = coroutineScope.launch {
                scrollAnimatable.animateTo(targetFraction, tween(durationMillis = 250, easing = FastOutSlowInEasing))
            }
        }
    }

    LaunchedEffect(scrollOffsetFraction) {
        if (zoomLevel > 1.0f && !isGesturing && (autoScrollJob == null || !autoScrollJob!!.isActive) && abs(scrollOffsetFraction - liveScrollFraction) > 0.005f) {
            liveScrollFraction = scrollOffsetFraction.coerceIn(0f, 1f)
            autoScrollJob?.cancel()
            autoScrollJob = coroutineScope.launch {
                scrollAnimatable.animateTo(liveScrollFraction, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                lastReportedFraction = liveScrollFraction
            }
        }
    }

    // Handle Restart Detection & Follow-Playhead Auto-Scroll
    LaunchedEffect(playbackPositionMs) {
        val isRestart = (prevPlaybackPositionMs >= trimRange.endMs - 500L || (safeDuration > 0L && prevPlaybackPositionMs >= safeDuration - 500L)) &&
                (playbackPositionMs <= trimRange.startMs + 200L || playbackPositionMs < 200L)

        prevPlaybackPositionMs = playbackPositionMs

        if (zoomLevel > 1.0f) {
            if (isRestart) {
                autoScrollJob?.cancel()
                val targetFraction = WaveformScrollHelper.calculateRestartScrollFraction(
                    isLooping = true,
                    trimRange = trimRange,
                    totalDurationMs = safeDuration,
                    zoomLevel = zoomLevel,
                    viewportWidthPx = viewportWidthPx,
                    isRtl = isRtl
                )
                liveScrollFraction = targetFraction
                lastReportedFraction = targetFraction
                currentOnScrollChanged(targetFraction)
                autoScrollJob = coroutineScope.launch {
                    scrollAnimatable.animateTo(targetFraction, tween(durationMillis = 300, easing = FastOutSlowInEasing))
                }
            } else if (isPlaying && autoFollowEnabled && WaveformScrollHelper.shouldAutoFollowPlayhead(zoomLevel, isPlaying, autoFollowEnabled, isGesturing, lastInteractionTimeMs, AUTO_FOLLOW_COOLDOWN_MS)) {
                val posX = timeToX(playbackPositionMs)
                val trailingEdgeThreshold = if (isRtl) viewportWidthPx * 0.15f else viewportWidthPx * 0.85f
                val shouldFollow = if (isRtl) posX <= trailingEdgeThreshold else posX >= trailingEdgeThreshold

                if (shouldFollow) {
                    val targetFraction = WaveformScrollHelper.calculateScrollFractionForPosition(
                        targetMs = playbackPositionMs,
                        totalDurationMs = safeDuration,
                        zoomLevel = zoomLevel,
                        viewportWidthPx = viewportWidthPx,
                        targetViewportFraction = 0.5f,
                        isRtl = isRtl
                    )
                    if (abs(targetFraction - liveScrollFraction) > 0.005f && (autoScrollJob == null || !autoScrollJob!!.isActive)) {
                        liveScrollFraction = targetFraction
                        lastReportedFraction = targetFraction
                        currentOnScrollChanged(targetFraction)
                        autoScrollJob = coroutineScope.launch {
                            scrollAnimatable.animateTo(targetFraction, tween(durationMillis = 250, easing = FastOutSlowInEasing))
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val totalHeight = this.maxHeight
        val hasBounded = this.constraints.hasBoundedHeight
        val cardHeight = if (hasBounded) {
            maxOf(180.dp, totalHeight - 42.dp)
        } else {
            180.dp
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Zoom Control Header Toolbar (placed OUTSIDE the waveform canvas/ruler to avoid overlapping timestamps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Zoom: ${(zoomLevel * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White.copy(alpha = 0.85f)
                )

                Row(
                    modifier = Modifier
                        .background(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            lastInteractionTimeMs = System.currentTimeMillis()
                            autoScrollJob?.cancel()
                            currentOnZoomOut(0.5f)
                        },
                        modifier = Modifier.size(32.dp),
                        enabled = zoomLevel > 1.0f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.zoom_out),
                            tint = if (zoomLevel > 1.0f) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = "${(zoomLevel * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    IconButton(
                        onClick = {
                            lastInteractionTimeMs = System.currentTimeMillis()
                            autoScrollJob?.cancel()
                            currentOnZoomIn(0.5f)
                        },
                        modifier = Modifier.size(32.dp),
                        enabled = zoomLevel < 5.0f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.zoom_in),
                            tint = if (zoomLevel < 5.0f) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportWidthPx = max(1f, it.width.toFloat()) }
                ) {
                val startPx = timeToX(trimRange.startMs)
                val endPx = timeToX(trimRange.endMs)

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(0f)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { offset ->
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    val targetMs = xToTime(offset.x)
                                    currentOnSeekToPosition(targetMs)
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val anyPressed = event.changes.any { it.pressed }
                                    if (anyPressed) {
                                        lastInteractionTimeMs = System.currentTimeMillis()
                                        autoScrollJob?.cancel()
                                    }
                                    if (anyPressed != isGesturing) {
                                        isGesturing = anyPressed
                                        currentOnInteractionChanged(anyPressed)
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            var zoomCooldown = 0f
                            detectTransformGestures(panZoomLock = true) { centroid, pan, zoom, _ ->
                                lastInteractionTimeMs = System.currentTimeMillis()
                                autoScrollJob?.cancel()
                                val focalFraction = (centroid.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

                                if (abs(zoom - 1f) > 0.08f) {
                                    zoomCooldown += (zoom - 1f)
                                    if (zoomCooldown > 0.16f) {
                                        currentOnZoomIn(focalFraction)
                                        zoomCooldown = 0f
                                    } else if (zoomCooldown < -0.16f) {
                                        currentOnZoomOut(focalFraction)
                                        zoomCooldown = 0f
                                    }
                                } else {
                                    zoomCooldown = 0f
                                }

                                if (currentZoomLevel > 1.0f && pan.x != 0f && currentMaxScrollPx > 0f) {
                                    val effectivePanX = if (currentIsRtl) -pan.x else pan.x
                                    val currentPx = liveScrollFraction * currentMaxScrollPx
                                    val nextPx = (currentPx - effectivePanX).coerceIn(0f, currentMaxScrollPx)
                                    val nextFraction = (nextPx / currentMaxScrollPx).coerceIn(0f, 1f)
                                    liveScrollFraction = nextFraction
                                    coroutineScope.launch { scrollAnimatable.snapTo(nextFraction) }
                                    lastReportedFraction = nextFraction
                                    currentOnScrollChanged(nextFraction)
                                }
                            }
                        }
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    val rulerHeight = 24.dp.toPx()
                    val waveTopY = rulerHeight + 6.dp.toPx()
                    val waveHeight = canvasHeight - waveTopY - 6.dp.toPx()
                    val waveCenterY = waveTopY + (waveHeight / 2f)

                    val posX = timeToX(playbackPositionMs)

                    // 1. Time Ruler Ticks
                    val tickCount = 6
                    val tickIntervalMs = safeDuration / (tickCount - 1)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(200, 255, 255, 255)
                        textSize = 10.dp.toPx()
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }

                    for (i in 0 until tickCount) {
                        val tickMs = i * tickIntervalMs
                        val tickX = timeToX(tickMs)
                        val tickText = TimeFormatter.formatTimeRulerTick(tickMs)

                        if (tickX in -20f..(canvasWidth + 20f)) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.4f),
                                start = Offset(tickX, rulerHeight - 6.dp.toPx()),
                                end = Offset(tickX, rulerHeight),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawText(tickText, tickX, rulerHeight - 8.dp.toPx(), paint)
                            }
                        }
                    }

                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(0f, rulerHeight),
                        end = Offset(canvasWidth, rulerHeight),
                        strokeWidth = 1.dp.toPx()
                    )

                    // 2. Waveform Bars
                    val amplitudes = waveformData.amplitudes
                    if (amplitudes.isNotEmpty()) {
                        val totalBars = amplitudes.size
                        val spacing = 2.dp.toPx()
                        val barWidth = max(2.dp.toPx(), (contentWidthPx - (spacing * (totalBars - 1))) / totalBars)
                        val maxBarHeight = waveHeight * 0.8f

                        for (i in amplitudes.indices) {
                            val barMs = (i.toFloat() / totalBars * safeDuration).toLong()
                            val barX = timeToX(barMs)

                            if (barX in -20f..(canvasWidth + 20f)) {
                                val amp = amplitudes[i]
                                val barH = max(4.dp.toPx(), amp * maxBarHeight)

                                val isSelected = barMs in trimRange.startMs..trimRange.endMs
                                val barColor = if (isSelected) {
                                    val colorProgress = (i.toFloat() / totalBars).coerceIn(0f, 1f)
                                    val colorIdx = (colorProgress * (spectralGradient.size - 1)).toInt()
                                    spectralGradient[colorIdx.coerceIn(0, spectralGradient.size - 1)]
                                } else {
                                    unselectedColor
                                }

                                drawLine(
                                    color = barColor,
                                    start = Offset(barX, waveCenterY - (barH / 2f)),
                                    end = Offset(barX, waveCenterY + (barH / 2f)),
                                    strokeWidth = barWidth,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // 3. Dimmed Overlay Regions
                    val minHandleX = minOf(startPx, endPx)
                    val maxHandleX = maxOf(startPx, endPx)
                    if (minHandleX > 0f) {
                        drawRect(
                            color = dimmedOverlayColor,
                            topLeft = Offset(0f, rulerHeight),
                            size = Size(max(0f, minHandleX), canvasHeight - rulerHeight)
                        )
                    }
                    if (maxHandleX < canvasWidth) {
                        drawRect(
                            color = dimmedOverlayColor,
                            topLeft = Offset(max(0f, maxHandleX), rulerHeight),
                            size = Size(canvasWidth - max(0f, maxHandleX), canvasHeight - rulerHeight)
                        )
                    }

                    // 4. Selection Range Borders
                    if (maxHandleX > minHandleX) {
                        drawLine(
                            color = accentColor,
                            start = Offset(minHandleX, rulerHeight),
                            end = Offset(maxHandleX, rulerHeight),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = accentColor,
                            start = Offset(minHandleX, canvasHeight),
                            end = Offset(maxHandleX, canvasHeight),
                            strokeWidth = 3.dp.toPx()
                        )
                    }

                    // 5. Playback Position Line & Head
                    if (posX in 0f..canvasWidth) {
                        drawLine(
                            color = positionIndicatorColor,
                            start = Offset(posX, rulerHeight),
                            end = Offset(posX, canvasHeight),
                            strokeWidth = 2.5.dp.toPx()
                        )
                        drawCircle(
                            color = positionIndicatorColor,
                            radius = 4.dp.toPx(),
                            center = Offset(posX, rulerHeight + 4.dp.toPx())
                        )
                    }

                    // 6. Start & End Handle Lines
                    drawLine(
                        color = accentColor,
                        start = Offset(startPx, rulerHeight),
                        end = Offset(startPx, canvasHeight),
                        strokeWidth = 4.dp.toPx()
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(endPx, rulerHeight),
                        end = Offset(endPx, canvasHeight),
                        strokeWidth = 4.dp.toPx()
                    )
                }

                // Draggable Start Handle (>= 48dp touch target)
                val hitWidthPx = with(density) { 52.dp.toPx() }
                val startOffsetDp = with(density) {
                    (startPx - hitWidthPx / 2f)
                        .coerceIn(-hitWidthPx / 2f, max(0f, viewportWidthPx - hitWidthPx / 2f))
                        .toDp()
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(52.dp)
                        .align(Alignment.CenterStart)
                        .zIndex(if (activeHandleZIndex == 1) 2f else 1f)
                        .offset(x = startOffsetDp)
                        .pointerInput(Unit) {
                            var dragAnchorStartMs = 0L
                            var accumulatedDx = 0f

                            detectDragGestures(
                                onDragStart = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    activeHandleZIndex = 1
                                    dragAnchorStartMs = currentTrimRange.startMs
                                    accumulatedDx = 0f
                                    isGesturing = true
                                    currentOnInteractionChanged(true)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    isGesturing = false
                                    currentOnInteractionChanged(false)
                                },
                                onDragCancel = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    isGesturing = false
                                    currentOnInteractionChanged(false)
                                },
                                onDrag = { change, dragAmount ->
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    change.consume()
                                    accumulatedDx += dragAmount.x
                                    val effectiveDx = if (currentIsRtl) -accumulatedDx else accumulatedDx
                                    val deltaMs = ((effectiveDx / currentContentWidthPx) * currentSafeDuration).roundToLong()
                                    val maxStart = (currentTrimRange.endMs - MIN_TRIM_DURATION_MS).coerceAtLeast(0L)
                                    val newStart = (dragAnchorStartMs + deltaMs).coerceIn(0L, maxStart)
                                    if (newStart != currentTrimRange.startMs) {
                                        currentOnStartMsChanged(newStart)
                                    }
                                }
                            )
                        }
                ) {
                    Surface(
                        color = accentColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRtl) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                                contentDescription = "Start Handle",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Draggable End Handle (>= 48dp touch target)
                val endOffsetDp = with(density) {
                    (endPx - hitWidthPx / 2f)
                        .coerceIn(-hitWidthPx / 2f, max(0f, viewportWidthPx - hitWidthPx / 2f))
                        .toDp()
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(52.dp)
                        .align(Alignment.CenterStart)
                        .zIndex(if (activeHandleZIndex == 2) 2f else 1f)
                        .offset(x = endOffsetDp)
                        .pointerInput(Unit) {
                            var dragAnchorEndMs = 0L
                            var accumulatedDx = 0f

                            detectDragGestures(
                                onDragStart = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    activeHandleZIndex = 2
                                    dragAnchorEndMs = currentTrimRange.endMs
                                    accumulatedDx = 0f
                                    isGesturing = true
                                    currentOnInteractionChanged(true)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    isGesturing = false
                                    currentOnInteractionChanged(false)
                                },
                                onDragCancel = {
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    isGesturing = false
                                    currentOnInteractionChanged(false)
                                },
                                onDrag = { change, dragAmount ->
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    change.consume()
                                    accumulatedDx += dragAmount.x
                                    val effectiveDx = if (currentIsRtl) -accumulatedDx else accumulatedDx
                                    val deltaMs = ((effectiveDx / currentContentWidthPx) * currentSafeDuration).roundToLong()
                                    val minEnd = (currentTrimRange.startMs + MIN_TRIM_DURATION_MS).coerceAtMost(currentSafeDuration)
                                    val newEnd = (dragAnchorEndMs + deltaMs).coerceIn(minEnd, currentSafeDuration)
                                    if (newEnd != currentTrimRange.endMs) {
                                        currentOnEndMsChanged(newEnd)
                                    }
                                }
                            )
                        }
                ) {
                    Surface(
                        color = accentColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRtl) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                                contentDescription = "End Handle",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
}
