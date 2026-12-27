package com.sftwr.cleandevelopment.musicplayer.library.core.visualizer

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Pure helper utility for FFT signal processing, magnitude normalization,
 * dynamic gain scaling, spatial neighbor smoothing, dynamic bar-count calculation,
 * spectrum resampling, temporal attack/decay interpolation, and pause decay convergence.
 */
object AudioVisualizerHelper {

    private var peakAmplitude: Float = 0.5f

    /**
     * Resets adaptive AGC peak state (useful on track change or visualizer re-init).
     */
    fun resetPeakAmplitude(initialPeak: Float = 0.5f) {
        peakAmplitude = sanitize(initialPeak).coerceIn(0.2f, 1.0f)
    }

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
        val computed = floor(circumference / stepPx).toInt()
        return computed.coerceIn(minBars, maxBars)
    }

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
     * log-spaced frequency spectrum array of size [bandsCount] without double power-shaping.
     */
    fun processFft(
        bytes: ByteArray?,
        bandsCount: Int = 64,
        outArray: FloatArray,
    ) {
        val safeBands = minOf(bandsCount, outArray.size)
        if (safeBands <= 0) return

        if ((bytes == null) || (bytes.size < 4)) {
            for (i in 0 until safeBands) {
                outArray[i] = 0f
            }
            peakAmplitude = (peakAmplitude * 0.92f).coerceAtLeast(0.40f)
            return
        }

        val totalBytes = bytes.size
        val numComplexBins = (totalBytes / 2) - 1
        if (numComplexBins <= 1) {
            for (i in 0 until safeBands) {
                outArray[i] = 0f
            }
            return
        }

        val alpha = 2.8f
        val expAlphaMinusOne = exp(alpha) - 1f

        var currentMaxRaw = 0f

        for (i in 0 until safeBands) {
            val fStart = i.toFloat() / safeBands
            val fEnd = (i + 1).toFloat() / safeBands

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

            val rawMag = sanitize(if (binCount > 0) magSum / binCount else 0f)
            outArray[i] = rawMag

            if (rawMag > currentMaxRaw) {
                currentMaxRaw = rawMag
            }
        }

        if (currentMaxRaw > peakAmplitude) {
            peakAmplitude += (currentMaxRaw - peakAmplitude) * 0.35f
        } else {
            val decayRate = if (currentMaxRaw < 0.02f) 0.94f else 0.988f
            peakAmplitude = (peakAmplitude * decayRate).coerceAtLeast(0.40f)
        }

        val gain = 0.85f / peakAmplitude.coerceAtLeast(0.15f)

        for (i in 0 until safeBands) {
            outArray[i] = sanitize(outArray[i] * gain).coerceIn(0f, 1f)
        }
    }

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
            val smoothed = (prev * 0.15f) + (curr * 0.70f) + (next * 0.15f)
            outArray[i] = sanitize(smoothed).coerceIn(0f, 1f)
        }
    }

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
            val step = if (delta > 0f) attackFactor.coerceIn(0f, 1f) else decayFactor.coerceIn(0f, 1f)
            outArray[i] = sanitize(currVal + (delta * step)).coerceIn(0f, 1f)
        }
    }

    fun interpolateSpectrum(
        current: FloatArray,
        target: FloatArray,
        outArray: FloatArray,
        dtSec: Float,
        attackRatePerSec: Float = 18f,
        decayRatePerSec: Float = 7f,
    ) {
        val safeDt = dtSec.coerceIn(0.001f, 0.05f)
        val attackAlpha = 1f - exp(-attackRatePerSec * safeDt)
        val decayAlpha = 1f - exp(-decayRatePerSec * safeDt)
        interpolateSpectrum(current, target, outArray, attackAlpha, decayAlpha)
    }

    fun decayToZero(
        current: FloatArray,
        outArray: FloatArray,
        decayFactor: Float = 0.25f,
    ) {
        val count = minOf(current.size, outArray.size)
        val safeDecay = decayFactor.coerceIn(0f, 1f)
        for (i in 0 until count) {
            val currVal = sanitize(current[i])
            val newVal = currVal * (1f - safeDecay)
            val finalVal = if (newVal < 0.001f) 0f else newVal
            outArray[i] = sanitize(finalVal).coerceIn(0f, 1f)
        }
    }

    fun decayToZero(
        current: FloatArray,
        outArray: FloatArray,
        dtSec: Float,
        decayRatePerSec: Float = 8f,
    ) {
        val safeDt = dtSec.coerceIn(0.001f, 0.05f)
        val alpha = 1f - exp(-decayRatePerSec * safeDt)
        decayToZero(current, outArray, alpha)
    }

    fun sanitize(value: Float): Float {
        return if (value.isNaN() || value.isInfinite()) 0f else value
    }
}
