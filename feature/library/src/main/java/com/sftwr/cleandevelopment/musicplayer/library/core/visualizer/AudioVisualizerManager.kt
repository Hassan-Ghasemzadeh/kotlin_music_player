package com.sftwr.cleandevelopment.musicplayer.library.core.visualizer

import android.media.audiofx.Visualizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioVisualizerManager {
    private val bandsCount = 64
    private val _fftData = MutableStateFlow(FloatArray(bandsCount))
    val fftData: StateFlow<FloatArray> = _fftData.asStateFlow()

    private var visualizer: Visualizer? = null
    private val spectrumBuffer = FloatArray(bandsCount)

    /**
     * Starts listening to audio frequency data from the given audio session ID.
     * Includes safe fallback for restricted OEM audio sessions.
     * Requires RECORD_AUDIO permission.
     */
    fun startListening(audioSessionId: Int) {
        if (audioSessionId < 0) {
            Log.w("VisualizerDebug", "Skipping: Invalid audioSessionId ($audioSessionId)")
            return
        }

        stopListening()

        var initializedViz: Visualizer? = tryCreateVisualizer(audioSessionId)
        if ((initializedViz == null) && (audioSessionId != 0)) {
            Log.w("VisualizerDebug", "Attempting fallback to global audio session 0")
            initializedViz = tryCreateVisualizer(0)
        }

        if (initializedViz != null) {
            visualizer = initializedViz
            Log.d("VisualizerDebug", "Visualizer successfully started for session: $audioSessionId")
        } else {
            Log.e("VisualizerError", "Failed to initialize visualizer for session $audioSessionId and fallback 0")
        }
    }

    private fun tryCreateVisualizer(sessionId: Int): Visualizer? {
        return try {
            Visualizer(sessionId).apply {
                enabled = false
                val captureRange = Visualizer.getCaptureSizeRange()
                captureSize = if (captureRange.size >= 2) captureRange[1] else 512

                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {}

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            fft?.let { bytes ->
                                AudioVisualizerHelper.processFft(bytes, bandsCount, spectrumBuffer)

                                // Diagnostic check for non-zero amplitude capture
                                var maxAmp = 0f
                                for (i in 0 until bandsCount) {
                                    if (spectrumBuffer[i] > maxAmp) {
                                        maxAmp = spectrumBuffer[i]
                                    }
                                }

                                if (maxAmp > 0.01f) {
                                    Log.v("VisualizerDebug", "Active FFT capture maxAmplitude=$maxAmp")
                                }

                                _fftData.value = spectrumBuffer.copyOf()
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    false,
                    true
                )
                enabled = true
            }
        } catch (e: Exception) {
            Log.e("VisualizerError", "Error creating Visualizer for session $sessionId: ${e.message}")
            null
        }
    }

    /**
     * Stops the visualizer and releases its resources, resetting the FFT data state.
     */
    fun stopListening() {
        try {
            visualizer?.let {
                it.enabled = false
                it.release()
            }
        } catch (e: Exception) {
            Log.e("VisualizerError", "Error stopping visualizer: ${e.message}")
        } finally {
            visualizer = null
            _fftData.value = FloatArray(bandsCount)
        }
    }
}
