package com.sftwr.cleandevelopment.musicplayer.library.core.soundeffect

/**
 * Interpolates target mB gain for a hardware band center frequency (in Hz)
 * using piecewise linear interpolation across standard reference points:
 * 60Hz, 230Hz, 910Hz, 3600Hz, 14000Hz.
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
                val ratio = (hz - f0) / (f1 - f0)
                return g0 + ratio * (g1 - g0)
            }
        }
        return 0.0
    }
}
