package com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.util.Log
import android.view.Choreographer
import android.view.View
import com.sftwr.cleandevelopment.musicplayer.library.core.visualizer.AudioVisualizerHelper
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Custom Canvas-backed Radial Audio Visualizer View.
 *
 * Visual & Motion Characteristics:
 * - 8 sectors (45° each) forming a continuous terraced wave ring while playing.
 * - Smooth ~200-300 ms retraction to a uniform resting circle when paused or stopped.
 * - Zero GLSurfaceView window clipping, zero per-frame allocations in [onDraw].
 * - Frame-rate clamped Choreographer invalidation loop that automatically suspends when settled at rest.
 */
class RadialVisualizerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr), Choreographer.FrameCallback {

    @Volatile
    var discRatio: Float = 0.86f
        set(value) {
            field = value
            invalidate()
        }

    @Volatile
    var isPlaying: Boolean = true
        set(value) {
            val changed = field != value
            field = value
            if (changed) {
                if (value) {
                    AudioVisualizerHelper.resetPeakAmplitude()
                    resume()
                } else {
                    synchronized(fftLock) {
                        rawFftData.fill(0f)
                    }
                    for (k in 0 until 8) {
                        sectorTargets[k] = 0f
                    }
                    scheduleNextFrame()
                }
            }
        }

    @Volatile
    var barThicknessPx: Float = 5.8f
        set(value) {
            field = value
            invalidate()
        }

    @Volatile
    var enableInstrumentationLogging: Boolean = false

    private var isAttachedToWindow: Boolean = false
    private var isFrameCallbackScheduled: Boolean = false

    private val maxSupportedBars = 128
    private var computedBarCount: Int = 112

    // Raw FFT Ingest & Interpolated Bar Buffers
    private val rawFftData = FloatArray(64)
    private val localRawFft = FloatArray(64)
    private val barsFftData = FloatArray(maxSupportedBars)
    private val fftLock = Any()

    // --- 8-Sector Engine States & Physics ---
    private val sectorTargets = FloatArray(8)
    private val sectorHeights = FloatArray(8)
    private val sectorVelocities = FloatArray(8)
    private val sectorWeights = FloatArray(8) { 1.0f }

    private var avgBassEnergy: Float = 0.05f
    private var lastBeatTimeMs: Long = 0L
    private var beatCounter: Long = 0L

    private val bandRanges = arrayOf(
        0..2,   // Sector 0: Sub-bass
        3..5,   // Sector 1: Bass
        6..10,  // Sector 2: Low-mids
        11..17, // Sector 3: Mids
        18..26, // Sector 4: High-mids
        27..36, // Sector 5: Presence
        37..48, // Sector 6: Brilliance
        49..63, // Sector 7: High treble
    )

    private var lastFrameTimeNs: Long = System.nanoTime()
    private var frameCounter: Long = 0L

    // --- Pre-Allocated Drawing Objects (Zero allocation in onDraw) ---
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.argb(165, 255, 180, 50)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(200, 255, 160, 80)
    }

    // Gradient Color Cache per Bar Index (128 entries max)
    private val cachedBarColors = IntArray(maxSupportedBars)

    init {
        precomputeBarColors(maxSupportedBars)
    }

    fun updateFft(newFft: FloatArray) {
        synchronized(fftLock) {
            if (isPlaying) {
                val count = minOf(newFft.size, rawFftData.size)
                System.arraycopy(newFft, 0, rawFftData, 0, count)
                for (i in count until rawFftData.size) {
                    rawFftData[i] = 0f
                }
            } else {
                rawFftData.fill(0f)
            }
        }
        if (isPlaying || hasActiveBarHeight()) {
            scheduleNextFrame()
        }
    }

    private fun hasActiveBarHeight(): Boolean {
        for (k in 0 until 8) {
            if (sectorHeights[k] > 0.001f) return true
        }
        return false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isAttachedToWindow = true
        resume()
    }

    override fun onDetachedFromWindow() {
        isAttachedToWindow = false
        pause()
        super.onDetachedFromWindow()
    }

    fun resume() {
        if (isAttachedToWindow && !isFrameCallbackScheduled) {
            if (isPlaying || hasActiveBarHeight()) {
                isFrameCallbackScheduled = true
                lastFrameTimeNs = System.nanoTime()
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    fun pause() {
        if (isFrameCallbackScheduled) {
            Choreographer.getInstance().removeFrameCallback(this)
            isFrameCallbackScheduled = false
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        isFrameCallbackScheduled = false
        if (!isAttachedToWindow) return

        val activeHeight = hasActiveBarHeight()
        val shouldAnimate = isPlaying || activeHeight

        if (shouldAnimate) {
            invalidate()
            scheduleNextFrame()
        } else {
            // Render one final resting frame and suspend Choreographer loop until resumed/played
            invalidate()
        }
    }

    private fun scheduleNextFrame() {
        if (isAttachedToWindow && !isFrameCallbackScheduled) {
            if (isPlaying || hasActiveBarHeight()) {
                isFrameCallbackScheduled = true
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val minDim = minOf(w, h).toFloat().coerceAtLeast(1f)
        val ringRadiusPx = (minDim / 2f) * (discRatio + 0.008f)
        val scaledThickness = ((minDim / 350f) * 5.8f).coerceIn(4.8f, 7.5f)
        barThicknessPx = scaledThickness
        val minGapPx = (scaledThickness * 0.42f).coerceIn(2.2f, 3.8f)

        computedBarCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = ringRadiusPx,
            barThicknessPx = barThicknessPx,
            minGapPx = minGapPx,
            minBars = 72,
            maxBars = maxSupportedBars,
        )

        precomputeBarColors(computedBarCount)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width
        val h = height
        if ((w <= 0) || (h <= 0)) return

        val centerX = w / 2f
        val centerY = h / 2f
        val minDim = minOf(w, h).toFloat().coerceAtLeast(1f)

        val currentTimeNs = System.nanoTime()
        val dtSec = ((currentTimeNs - lastFrameTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameTimeNs = currentTimeNs

        synchronized(fftLock) {
            System.arraycopy(rawFftData, 0, localRawFft, 0, 64)
        }

        var isBeatTriggered = false
        if (isPlaying) {
            var currentBassEnergy = (localRawFft[0] + localRawFft[1] + localRawFft[2]) / 3f
            currentBassEnergy = AudioVisualizerHelper.sanitize(currentBassEnergy)

            avgBassEnergy = (avgBassEnergy * 0.96f) + (currentBassEnergy * 0.04f)

            val nowMs = SystemClock.elapsedRealtime()
            val timeSinceLastBeat = nowMs - lastBeatTimeMs
            if ((currentBassEnergy > ((avgBassEnergy * 1.35f) + 0.04f)) && (timeSinceLastBeat > 180L)) {
                isBeatTriggered = true
                lastBeatTimeMs = nowMs
                beatCounter++

                for (k in 0 until 8) {
                    val seed = (beatCounter * 1.618033f) + (k * 2.71828f)
                    val variation = 0.55f + (0.85f * sin(seed))
                    sectorWeights[k] = variation.coerceIn(0.35f, 1.45f)
                }
            }

            var totalTrackEnergy = 0f
            for (b in 0 until 64) {
                totalTrackEnergy += AudioVisualizerHelper.sanitize(localRawFft[b])
            }
            val avgTrackEnergy = (totalTrackEnergy / 64f).coerceIn(0f, 1f)
            val inputGain = (1.0f / ((avgTrackEnergy * 0.8f) + 0.08f)).coerceIn(2.5f, 7.5f)

            for (k in 0 until 8) {
                var bandSum = 0f
                val range = bandRanges[k]
                for (binIdx in range) {
                    bandSum += AudioVisualizerHelper.sanitize(localRawFft[binIdx])
                }
                val bandAvg = bandSum / range.count().toFloat()
                val boosted = (bandAvg * inputGain).coerceIn(0f, 1f)
                val shaped = boosted.toDouble().pow(0.50).toFloat()
                val target = (shaped * sectorWeights[k]).coerceIn(0f, 1f)
                sectorTargets[k] = target
            }
        } else {
            for (k in 0 until 8) {
                sectorTargets[k] = 0f
                sectorWeights[k] = 1.0f
            }
        }

        // --- Temporal Physics Integration (Smooth Rise & Retraction Decay) ---
        val riseRate = 32.0f
        val gravityAccel = 3.2f
        val deadzone = 0.0012f

        for (k in 0 until 8) {
            val target = if (isPlaying) sectorTargets[k] else 0f
            var curr = sectorHeights[k]
            var vel = sectorVelocities[k]

            val delta = target - curr
            if (delta > deadzone) {
                val attackFactor = 1.0f - exp(-riseRate * dtSec)
                val step = delta * attackFactor
                curr += step
                vel = 0f
            } else if (curr > target) {
                vel += gravityAccel * dtSec
                val fallStep = vel * dtSec
                curr -= fallStep
                if (curr < target) {
                    curr = target
                    vel = 0f
                }
            } else {
                curr = target
                vel = 0f
            }

            // Snap tiny residual height when paused to settle cleanly into 0f
            if (!isPlaying && (curr < 0.0015f)) {
                curr = 0f
                vel = 0f
            }

            sectorHeights[k] = curr.coerceIn(0f, 1f)
            sectorVelocities[k] = vel
        }

        // --- Construct High-Contrast 8-Sector Terraced Crown Ring ---
        val barCount = computedBarCount
        val twoPi = 2.0f * PI.toFloat()
        val sectorWidth = twoPi / 8.0f
        val halfSector = sectorWidth / 2.0f

        var totalTrackEnergy = 0f
        if (isPlaying) {
            for (b in 0 until 64) {
                totalTrackEnergy += AudioVisualizerHelper.sanitize(localRawFft[b])
            }
        }
        val avgTrackEnergy = (totalTrackEnergy / 64f).coerceIn(0f, 1f)
        val baseBridgeFloor = if (isPlaying) (0.02f + (0.06f * avgTrackEnergy)) else 0f

        for (i in 0 until barCount) {
            val angle = (i.toFloat() / barCount.toFloat()) * twoPi
            var combinedHeight = baseBridgeFloor

            for (k in 0 until 8) {
                val centerAngle = k.toFloat() * sectorWidth
                val dAngle = abs(atan2(sin(angle - centerAngle), cos(angle - centerAngle)))

                val maxInfluence = halfSector * 1.35f
                if (dAngle <= maxInfluence) {
                    val u = (dAngle / halfSector).coerceIn(0f, 1.35f)
                    val terraceFactor = softTerrace(u.coerceAtMost(1.0f))
                    val bridgeKernel = if (u <= 1.0f) 1.0f else (0.5f + (0.5f * cos(((u - 1.0f) / 0.35f) * PI.toFloat())))
                    val sectorContribution = sectorHeights[k] * terraceFactor * bridgeKernel
                    combinedHeight = smax(combinedHeight, sectorContribution)
                }
            }

            barsFftData[i] = combinedHeight.coerceIn(0f, 1f)
        }

        frameCounter++
        if (enableInstrumentationLogging && ((frameCounter % 60L) == 0L)) {
            val dtMs = (dtSec * 1000f).toInt()
            val targetsStr = sectorTargets.joinToString(", ") { "%.2f".format(it) }
            val heightsStr = sectorHeights.joinToString(", ") { "%.2f".format(it) }
            Log.d(
                "RadialVisualizerView",
                "Canvas Telemetry [dt=${dtMs}ms, playing=$isPlaying, beat=$isBeatTriggered]: targets=[$targetsStr], heights=[$heightsStr]",
            )
        }

        // --- Canvas Geometry Drawing ---
        val innerRadiusPx = (minDim / 2f) * (discRatio + 0.008f)
        val maxBarExtensionPx = (minDim / 2f) * 0.125f
        val minBarExtensionPx = (minDim / 2f) * 0.005f

        barPaint.strokeWidth = barThicknessPx

        for (i in 0 until barCount) {
            val angle = (i.toFloat() / barCount.toFloat()) * twoPi
            val dirX = cos(angle)
            val dirY = sin(angle)

            val barVal = barsFftData[i]
            val barLenPx = minBarExtensionPx + (maxBarExtensionPx * barVal)

            val startX = centerX + (dirX * innerRadiusPx)
            val startY = centerY + (dirY * innerRadiusPx)
            val endX = centerX + (dirX * (innerRadiusPx + barLenPx))
            val endY = centerY + (dirY * (innerRadiusPx + barLenPx))

            barPaint.color = cachedBarColors[i]
            canvas.drawLine(startX, startY, endX, endY, barPaint)

            // Outer Tick Dot
            val tickRadiusPx = (barThicknessPx * 0.22f).coerceIn(1.2f, 2.5f)
            val tickDistPx = innerRadiusPx + barLenPx + (barThicknessPx * 0.85f)
            val tickX = centerX + (dirX * tickDistPx)
            val tickY = centerY + (dirY * tickDistPx)
            canvas.drawCircle(tickX, tickY, tickRadiusPx, dotPaint)
        }

        // Base Ring Stroke
        ringPaint.strokeWidth = (barThicknessPx * 0.16f).coerceIn(1.0f, 2.2f)
        canvas.drawCircle(centerX, centerY, innerRadiusPx, ringPaint)
    }

    private fun softTerrace(u: Float): Float {
        val clampedU = u.coerceIn(0f, 1.0f)
        val q = clampedU * 3.0f
        val idx = q.toInt().coerceIn(0, 2)
        val frac = q - idx
        val bevel = smoothStep(frac)
        val levels = floatArrayOf(1.00f, 0.72f, 0.44f, 0.20f)
        return (levels[idx] * (1.0f - bevel)) + (levels[idx + 1] * bevel)
    }

    private fun smoothStep(x: Float): Float {
        val t = ((x - 0.65f) / 0.30f).coerceIn(0f, 1f)
        return t * t * (3f - (2f * t))
    }

    private fun smax(a: Float, b: Float): Float {
        val diff = a - b
        val k = 0.035f
        return (a + b + sqrt((diff * diff) + (k * k))) * 0.5f
    }

    private fun precomputeBarColors(count: Int) {
        val safeCount = count.coerceIn(1, maxSupportedBars)
        for (i in 0 until safeCount) {
            val t = i.toFloat() / safeCount.toFloat()
            val (r, g, b) = getGradientColor(t)
            cachedBarColors[i] = Color.argb(
                240,
                (r * 255f).toInt().coerceIn(0, 255),
                (g * 255f).toInt().coerceIn(0, 255),
                (b * 255f).toInt().coerceIn(0, 255),
            )
        }
    }

    private fun getGradientColor(t: Float): Triple<Float, Float, Float> {
        val normalizedT = ((t % 1.0f) + 1.0f) % 1.0f
        return when {
            normalizedT < 0.33f -> {
                val factor = normalizedT / 0.33f
                Triple(1.0f, 0.75f - (factor * 0.40f), 0.15f)
            }
            normalizedT < 0.66f -> {
                val factor = (normalizedT - 0.33f) / 0.33f
                Triple(1.0f - (factor * 0.35f), 0.35f - (factor * 0.15f), 0.15f + (factor * 0.65f))
            }
            else -> {
                val factor = (normalizedT - 0.66f) / 0.34f
                Triple(0.65f + (factor * 0.35f), 0.20f + (factor * 0.55f), 0.80f - (factor * 0.65f))
            }
        }
    }
}
