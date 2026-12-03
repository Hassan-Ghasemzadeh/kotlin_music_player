package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerBand
import kotlin.math.ln

/**
 * Interpolates target mB gain for a hardware band center frequency (in Hz)
 * using piecewise log-frequency interpolation across reference points or custom band lists.
 */
object EqGainInterpolator {

    fun interpolateEqGainMb(centerHz: Int, refGains: DoubleArray): Double {
        val refFreqs = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
        val hz = centerHz.toDouble()

        if (hz <= refFreqs[0]) return refGains[0]
        if (hz >= refFreqs[refFreqs.lastIndex]) return refGains[refGains.lastIndex]

        for (i in 0 until refFreqs.lastIndex) {
            val f0 = refFreqs[i]
            val f1 = refFreqs[i + 1]
            if (hz in f0..f1) {
                val g0 = refGains[i]
                val g1 = refGains[i + 1]
                val logF0 = ln(f0)
                val logF1 = ln(f1)
                val logHz = ln(hz)
                val ratio = if (logF1 != logF0) (logHz - logF0) / (logF1 - logF0) else 0.0
                return g0 + ratio * (g1 - g0)
            }
        }
        return 0.0
    }

    /**
     * Interpolates the gain in millibels for a target frequency `centerHz`
     * given an active list of [EqualizerBand] instances (5, 10, 16, or 24 bands).
     */
    fun interpolateBandGainMb(centerHz: Int, bands: List<EqualizerBand>): Short {
        if (bands.isEmpty()) return 0
        val sorted = bands.sortedBy { it.centerFreqHz }
        val hz = centerHz.toDouble()

        if (hz <= sorted.first().centerFreqHz) return sorted.first().currentLevelMb
        if (hz >= sorted.last().centerFreqHz) return sorted.last().currentLevelMb

        for (i in 0 until sorted.lastIndex) {
            val b0 = sorted[i]
            val b1 = sorted[i + 1]
            val f0 = b0.centerFreqHz.toDouble()
            val f1 = b1.centerFreqHz.toDouble()
            if (hz in f0..f1) {
                val g0 = b0.currentLevelMb.toDouble()
                val g1 = b1.currentLevelMb.toDouble()
                val logF0 = ln(f0)
                val logF1 = ln(f1)
                val logHz = ln(hz)
                val ratio = if (logF1 != logF0) (logHz - logF0) / (logF1 - logF0) else 0.0
                val interpolated = g0 + ratio * (g1 - g0)
                return interpolated.toInt().coerceIn(-1500, 1500).toShort()
            }
        }
        return 0
    }
}
