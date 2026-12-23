package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.sftwr.cleandevelopment.musicplayer.model.AudioWaveformData
import com.sftwr.cleandevelopment.musicplayer.model.TrimRange
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

private const val MIN_TRIM_DURATION_MS = 1000L
private const val AUTO_FOLLOW_COOLDOWN_MS = 1200L

@Composable
fun WaveformTimeline(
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

    // Sync state when scrollOffsetFraction or zoomLevel changes from parent
    LaunchedEffect(scrollOffsetFraction, zoomLevel) {
        if (zoomLevel <= 1.0f) {
            autoScrollJob?.cancel()
            liveScrollFraction = 0f
            scrollAnimatable.snapTo(0f)
            if (abs(lastReportedFraction - 0f) > 0.001f) {
                lastReportedFraction = 0f
                currentOnScrollChanged(0f)
            }
        } else if (!isGesturing && (autoScrollJob == null || !autoScrollJob!!.isActive) && abs(scrollOffsetFraction - liveScrollFraction) > 0.005f) {
            liveScrollFraction = scrollOffsetFraction.coerceIn(0f, 1f)
            scrollAnimatable.snapTo(liveScrollFraction)
            lastReportedFraction = liveScrollFraction
        }
    }

    // Auto-follow playhead logic
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentPlaybackPositionMs by rememberUpdatedState(playbackPositionMs)
    val currentAutoFollowEnabled by rememberUpdatedState(autoFollowEnabled)

    LaunchedEffect(
        playbackPositionMs,
        isPlaying,
        zoomLevel,
        isGesturing,
        autoFollowEnabled,
        viewportWidthPx,
        safeDuration
    ) {
        val currentMs = currentPlaybackPositionMs
        val prevMs = prevPlaybackPositionMs
        prevPlaybackPositionMs = currentMs

        val isJump = (currentMs < prevMs && currentIsPlaying) || abs(currentMs - prevMs) > 1500L

        val currentTime = System.currentTimeMillis()
        val timeSinceInteraction = currentTime - lastInteractionTimeMs

        if (currentAutoFollowEnabled && zoomLevel > 1.0f && currentIsPlaying && !isGesturing && safeDuration > 0L && viewportWidthPx > 1f) {
            val contentWidthPx = (viewportWidthPx * zoomLevel).coerceAtLeast(1f)
            val maxScrollPx = maxOf(0f, contentWidthPx - viewportWidthPx)

            if (maxScrollPx > 0f) {
                val unscrolledX = (currentMs.toFloat() / safeDuration) * contentWidthPx
                val desiredScrollPx = unscrolledX - (viewportWidthPx * 0.5f)
                val targetFraction = (desiredScrollPx / maxScrollPx).coerceIn(0f, 1f)

                if (isJump) {
                    autoScrollJob?.cancel()

                    val deltaFraction = abs(targetFraction - liveScrollFraction)
                    if (deltaFraction <= 0.05f) {
                        scrollAnimatable.snapTo(targetFraction)
                        liveScrollFraction = targetFraction
                        lastReportedFraction = targetFraction
                        currentOnScrollChanged(targetFraction)
                    } else {
                        autoScrollJob = coroutineScope.launch {
                            scrollAnimatable.animateTo(
                                targetValue = targetFraction,
                                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                            ) {
                                liveScrollFraction = value
                                if (abs(value - lastReportedFraction) > 0.01f) {
                                    lastReportedFraction = value
                                    currentOnScrollChanged(value)
                                }
                            }
                            liveScrollFraction = targetFraction
                            lastReportedFraction = targetFraction
                            currentOnScrollChanged(targetFraction)
                        }
                    }
                } else {
                    if (timeSinceInteraction < AUTO_FOLLOW_COOLDOWN_MS) {
                        delay(AUTO_FOLLOW_COOLDOWN_MS - timeSinceInteraction)
                    }

                    if (!isGesturing && (System.currentTimeMillis() - lastInteractionTimeMs >= AUTO_FOLLOW_COOLDOWN_MS)) {
                        val currentScrollOffsetPx = liveScrollFraction.coerceIn(0f, 1f) * maxScrollPx
                        val posX = (currentMs.toFloat() / safeDuration * contentWidthPx) - currentScrollOffsetPx

                        val edgeThresholdPx = max(with(density) { 48.dp.toPx() }, viewportWidthPx * 0.15f)

                        val isNearLeftEdge = posX < edgeThresholdPx
                        val isNearRightEdge = posX > (viewportWidthPx - edgeThresholdPx)

                        if (isNearLeftEdge || isNearRightEdge) {
                            val deltaFraction = abs(targetFraction - liveScrollFraction)
                            val deltaPx = deltaFraction * maxScrollPx
                            val minDeltaPx = with(density) { 2.dp.toPx() }

                            if (deltaFraction > 0.003f && deltaPx > minDeltaPx && (autoScrollJob == null || !autoScrollJob!!.isActive)) {
                                autoScrollJob = coroutineScope.launch {
                                    scrollAnimatable.animateTo(
                                        targetValue = targetFraction,
                                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                                    ) {
                                        liveScrollFraction = value
                                        if (abs(value - lastReportedFraction) > 0.01f) {
                                            lastReportedFraction = value
                                            currentOnScrollChanged(value)
                                        }
                                    }
                                    liveScrollFraction = targetFraction
                                    lastReportedFraction = targetFraction
                                    currentOnScrollChanged(targetFraction)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val contentWidthPx = (viewportWidthPx * zoomLevel).coerceAtLeast(1f)
    val maxScrollPx = maxOf(0f, contentWidthPx - viewportWidthPx)
    val effectiveFraction = if (zoomLevel <= 1.0f) 0f else liveScrollFraction.coerceIn(0f, 1f)
    val scrollOffsetPx = effectiveFraction * maxScrollPx

    fun timeToX(ms: Long): Float {
        val fraction = ms.toFloat() / safeDuration
        return (fraction * contentWidthPx) - scrollOffsetPx
    }

    val currentTrimRange by rememberUpdatedState(trimRange)
    val currentSafeDuration by rememberUpdatedState(safeDuration)
    val currentContentWidthPx by rememberUpdatedState(contentWidthPx)
    val currentScrollOffsetPx by rememberUpdatedState(scrollOffsetPx)
    val currentMaxScrollPx by rememberUpdatedState(maxScrollPx)
    val currentZoomLevel by rememberUpdatedState(zoomLevel)
    val currentOnStartMsChanged by rememberUpdatedState(onStartMsChanged)
    val currentOnEndMsChanged by rememberUpdatedState(onEndMsChanged)
    val currentOnSeekToPosition by rememberUpdatedState(onSeekToPosition)
    val currentOnZoomIn by rememberUpdatedState(onZoomIn)
    val currentOnZoomOut by rememberUpdatedState(onZoomOut)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionStateChanged)

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                                val focalFraction = (centroid.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)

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
                                    val currentPx = liveScrollFraction * currentMaxScrollPx
                                    val nextPx = (currentPx - pan.x).coerceIn(0f, currentMaxScrollPx)
                                    val nextFraction = (nextPx / currentMaxScrollPx).coerceIn(0f, 1f)
                                    liveScrollFraction = nextFraction
                                    coroutineScope.launch { scrollAnimatable.snapTo(nextFraction) }
                                    lastReportedFraction = nextFraction
                                    currentOnScrollChanged(nextFraction)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { offset ->
                                    lastInteractionTimeMs = System.currentTimeMillis()
                                    autoScrollJob?.cancel()
                                    val absoluteX = offset.x + currentScrollOffsetPx
                                    val fraction = (absoluteX / currentContentWidthPx).coerceIn(0f, 1f)
                                    val targetMs = (fraction * currentSafeDuration)
                                        .roundToLong()
                                        .coerceIn(0L, currentSafeDuration)
                                    currentOnSeekToPosition(targetMs)
                                }
                            )
                        }
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    val rulerHeight = 24.dp.toPx()
                    val waveTopY = rulerHeight + 8.dp.toPx()
                    val waveHeight = canvasHeight - waveTopY - 8.dp.toPx()
                    val waveCenterY = waveTopY + (waveHeight / 2f)

                    val posX = timeToX(playbackPositionMs)

                    // 1. Time Ruler Ticks
                    val tickCount = 6
                    val tickIntervalMs = safeDuration / (tickCount - 1)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(180, 255, 255, 255)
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
                                color = Color.White.copy(alpha = 0.35f),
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
                        color = Color.White.copy(alpha = 0.2f),
                        start = Offset(0f, rulerHeight),
                        end = Offset(canvasWidth, rulerHeight),
                        strokeWidth = 1.dp.toPx()
                    )

                    // 2. Waveform Bars across contentWidth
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

                    // 3. Dimmed Overlay Regions outside [startPx, endPx]
                    if (startPx > 0f) {
                        drawRect(
                            color = dimmedOverlayColor,
                            topLeft = Offset(0f, rulerHeight),
                            size = Size(max(0f, startPx), canvasHeight - rulerHeight)
                        )
                    }
                    if (endPx < canvasWidth) {
                        drawRect(
                            color = dimmedOverlayColor,
                            topLeft = Offset(max(0f, endPx), rulerHeight),
                            size = Size(canvasWidth - max(0f, endPx), canvasHeight - rulerHeight)
                        )
                    }

                    // 4. Highlighted Selection Range Borders
                    if (endPx > startPx) {
                        drawLine(
                            color = accentColor,
                            start = Offset(startPx, rulerHeight),
                            end = Offset(endPx, rulerHeight),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = accentColor,
                            start = Offset(startPx, canvasHeight),
                            end = Offset(endPx, canvasHeight),
                            strokeWidth = 3.dp.toPx()
                        )
                    }

                    // 5. Playback Position Line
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

                // Draggable Start Handle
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
                                    val deltaMs = ((accumulatedDx / currentContentWidthPx) * currentSafeDuration).roundToLong()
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
                            .size(30.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Start Handle",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Draggable End Handle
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
                                    val deltaMs = ((accumulatedDx / currentContentWidthPx) * currentSafeDuration).roundToLong()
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
                            .size(30.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "End Handle",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Zoom Controls Toolbar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(3f)
                        .padding(top = 4.dp, end = 8.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            lastInteractionTimeMs = System.currentTimeMillis()
                            autoScrollJob?.cancel()
                            onZoomOut(0.5f)
                        },
                        modifier = Modifier.size(28.dp),
                        enabled = zoomLevel > 1.0f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.zoom_out),
                            tint = if (zoomLevel > 1.0f) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "${(zoomLevel * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = {
                            lastInteractionTimeMs = System.currentTimeMillis()
                            autoScrollJob?.cancel()
                            onZoomIn(0.5f)
                        },
                        modifier = Modifier.size(28.dp),
                        enabled = zoomLevel < 5.0f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.zoom_in),
                            tint = if (zoomLevel < 5.0f) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
