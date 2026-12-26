package com.sftwr.cleandevelopment.musicplayer.library.core.visualizer

import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow

/**
 * Pure helper utility for FFT signal processing, magnitude normalization,
 * dynamic gain scaling, non-linear power curve shaping, spatial neighbor smoothing,
 * dynamic bar-count calculation, spectrum resampling, fast attack / controlled decay interpolation,
 * and pause decay convergence.
 */
object AudioVisualizerHelper {

    private var peakAmplitude: Float = 0.5f

    /**
     * Dynamically computes the target bar count for a circular radial visualizer ring
     * based on ring circumference, bar thickness, and minimum arc gap.
     *
     * @param ringRadiusPx Radius of the base ring in pixels.
     * @param barThicknessPx Stroke thickness of each radial bar in pixels.
     * @param minGapPx Minimum desired gap between adjacent radial bars in pixels.
     * @param minBars Minimum allowable bar count constraint (default 24).
     * @param maxBars Maximum allowable bar count constraint (default 96).
     * @return Computed bar count clamped to [minBars, maxBars].
     */
    fun calculateBarCount(
        ringRadiusPx: Float,
        barThicknessPx: Float,
        minGapPx: Float = 5f,
        minBars: Int = 24,
        maxBars: Int = 96,
    ): Int {
        if ((ringRadiusPx <= 0f) || (barThicknessPx <= 0f)) return minBars
        val circumference = (2.0 * Math.PI * ringRadiusPx.toDouble()).toFloat()
        val safeGap = minGapPx.coerceAtLeast(0.5f)
        val stepPx = barThicknessPx + safeGap
        if (stepPx <= 0f) return minBars
        val computed = kotlin.math.floor(circumference / stepPx).toInt()
        return computed.coerceIn(minBars, maxBars)
    }

    /**
     * Resamples an input spectrum array of size [inputCount] to an output spectrum array
     * of size [outputCount] using linear interpolation.
     * Reuses [output] buffer to avoid per-frame allocations.
     */
    fun resampleSpectrum(
        input: FloatArray,
        inputCount: Int,
        output: FloatArray,
        outputCount: Int,
    ) {
        val safeInCount = minOf(inputCount, input.size)
        val safeOutCount = minOf(outputCount, output.size)
        if ((safeInCount <= 0) || (safeOutCount <= 0)) return

        if (safeInCount == safeOutCount) {
            for (i in 0 until safeOutCount) {
                output[i] = sanitize(input[i]).coerceIn(0f, 1f)
            }
            return
        }

        val maxInIdx = (safeInCount - 1).toFloat()
        val maxOutIdx = (safeOutCount - 1).coerceAtLeast(1).toFloat()

        for (i in 0 until safeOutCount) {
            val srcPos = (i.toFloat() * maxInIdx) / maxOutIdx
            val idx0 = srcPos.toInt().coerceIn(0, safeInCount - 1)
            val idx1 = (idx0 + 1).coerceIn(0, safeInCount - 1)
            val frac = srcPos - idx0
            val val0 = sanitize(input[idx0])
            val val1 = sanitize(input[idx1])
            val interpolated = val0 + frac * (val1 - val0)
            output[i] = sanitize(interpolated).coerceIn(0f, 1f)
        }
    }

    /**
     * Processes raw FFT bytes from [android.media.audiofx.Visualizer] into a normalized,
     * power-curved frequency spectrum array of size [bandsCount].
     * Reuses [outArray] to eliminate per-frame allocations.
     */
    fun processFft(
        bytes: ByteArray?,
        bandsCount: Int = 64,
        outArray: FloatArray,
    ) {
        if ((bytes == null) || (bytes.size < 4)) {
            for (i in 0 until minOf(bandsCount, outArray.size)) {
                outArray[i] = 0f
            }
            return
        }

        val totalBytes = bytes.size
        val numComplexBins = (totalBytes / 2) - 1

        val alpha = 2.8f
        val expAlphaMinusOne = exp(alpha) - 1f

        var currentMaxRaw = 0f

        for (i in 0 until bandsCount) {
            if (i >= outArray.size) break

            val fStart = i.toFloat() / bandsCount
            val fEnd = (i + 1).toFloat() / bandsCount

            val kStart = (1 + (numComplexBins - 1) * (exp(alpha * fStart) - 1f) / expAlphaMinusOne)
                .toInt().coerceIn(1, numComplexBins)
            val kEnd = (1 + (numComplexBins - 1) * (exp(alpha * fEnd) - 1f) / expAlphaMinusOne)
                .toInt().coerceIn(kStart, numComplexBins)

            var magSum = 0f
            var binCount = 0

            for (k in kStart..kEnd) {
                val realIdx = k * 2
                val imagIdx = k * 2 + 1
                if (imagIdx < totalBytes) {
                    val r = bytes[realIdx].toFloat()
                    val im = bytes[imagIdx].toFloat()
                    val mag = hypot(r, im) / 128f
                    magSum += mag
                    binCount++
                }
            }

            val rawMag = if (binCount > 0) magSum / binCount else 0f
            val shapedMag = sanitize(rawMag.toDouble().pow(0.55).toFloat())
            outArray[i] = shapedMag

            if (shapedMag > currentMaxRaw) {
                currentMaxRaw = shapedMag
            }
        }

        if (currentMaxRaw > peakAmplitude) {
            peakAmplitude += (currentMaxRaw - peakAmplitude) * 0.4f
        } else {
            peakAmplitude = (peakAmplitude * 0.985f).coerceAtLeast(0.4f)
        }

        val gain = 0.85f / peakAmplitude.coerceAtLeast(0.1f)

        for (i in 0 until bandsCount) {
            if (i >= outArray.size) break
            val scaled = outArray[i] * gain
            outArray[i] = sanitize(scaled).coerceIn(0f, 1f)
        }
    }

    /**
     * Applies spatial neighbor smoothing across circular radial frequency bins.
     * Reuses [outArray] to store smoothed targets.
     */
    fun applySpatialSmoothing(
        input: FloatArray,
        outArray: FloatArray,
        bandsCount: Int = 64,
    ) {
        val count = minOf(bandsCount, minOf(input.size, outArray.size))
        if (count == 0) return

        for (i in 0 until count) {
            val prevIdx = (i - 1 + count) % count
            val nextIdx = (i + 1) % count
            val prev = sanitize(input[prevIdx])
            val curr = sanitize(input[i])
            val next = sanitize(input[nextIdx])
            val smoothed = (prev * 0.22f) + (curr * 0.56f) + (next * 0.22f)
            outArray[i] = sanitize(smoothed).coerceIn(0f, 1f)
        }
    }

    /**
     * Interpolates [current] spectrum towards [target] spectrum with fast attack and controlled decay.
     */
    fun interpolateSpectrum(
        current: FloatArray,
        target: FloatArray,
        outArray: FloatArray,
        attackFactor: Float = 0.65f,
        decayFactor: Float = 0.25f,
    ) {
        val count = minOf(current.size, minOf(target.size, outArray.size))
        for (i in 0 until count) {
            val currVal = sanitize(current[i])
            val targetVal = sanitize(target[i])
            val delta = targetVal - currVal
            val step = if (delta > 0f) attackFactor else decayFactor
            val newVal = currVal + (delta * step)
            outArray[i] = sanitize(newVal).coerceIn(0f, 1f)
        }
    }

    /**
     * Smoothly decays all values in [current] towards 0 (resting state) over ~180-250ms.
     * Reuses [outArray].
     */
    fun decayToZero(
        current: FloatArray,
        outArray: FloatArray,
        decayFactor: Float = 0.25f,
    ) {
        val count = minOf(current.size, outArray.size)
        for (i in 0 until count) {
            val currVal = sanitize(current[i])
            val newVal = currVal * (1f - decayFactor)
            val finalVal = if (newVal < 0.001f) 0f else newVal
            outArray[i] = sanitize(finalVal).coerceIn(0f, 1f)
        }
    }

    /**
     * Sanitizes Float value against NaN or Infinite values.
     */
    fun sanitize(value: Float): Float {
        return if (value.isNaN() || value.isInfinite()) 0f else value
    }
}
