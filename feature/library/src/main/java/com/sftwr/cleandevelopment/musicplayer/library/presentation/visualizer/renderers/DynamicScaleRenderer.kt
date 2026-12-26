package com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer.renderers

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.util.Log
import com.sftwr.cleandevelopment.musicplayer.library.core.visualizer.AudioVisualizerHelper
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI

class DynamicScaleRenderer : GLSurfaceView.Renderer {

    @Volatile
    var discRatio: Float = 0.86f

    @Volatile
    var isPlaying: Boolean = true

    @Volatile
    var barThicknessPx: Float = 5.2f

    private var computedBarCount: Int = 112
    private val maxSupportedBars = 128

    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)

    private var programId = 0
    private var positionHandle = -1
    private var colorHandle = -1
    private var angleHandle = -1
    private var quadCornerHandle = -1
    private var elementTypeHandle = -1
    private var discRatioHandle = -1
    private var barCountHandle = -1

    private var mvpMatrixHandle = -1
    private var timeHandle = -1
    private var fftValuesHandle = -1
    private var bassHandle = -1
    private var midHighHandle = -1
    private var averageFftHandle = -1
    private var isPlayingHandle = -1
    private var capRadiusWorldHandle = -1
    private var extraPaddingWorldHandle = -1
    private var aaMarginWorldHandle = -1
    private var currentMinDim: Float = 350f

    private var vertexBuffer: FloatBuffer? = null
    private var totalVertexCount = 0

    private val rawFftData = FloatArray(64)
    private val resampledFftData = FloatArray(maxSupportedBars)
    private val spatialFftData = FloatArray(maxSupportedBars)
    private val smoothedFftData = FloatArray(maxSupportedBars)
    private val fftLock = Any()

    private var startTime = SystemClock.elapsedRealtime()

    fun updateFft(newFft: FloatArray) {
        synchronized(fftLock) {
            val count = minOf(newFft.size, rawFftData.size)
            System.arraycopy(newFft, 0, rawFftData, 0, count)
            for (i in count until rawFftData.size) {
                rawFftData[i] = 0f
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vertexShaderCode = """
            attribute vec4 vPosition;
            attribute vec4 vColor;
            attribute float vAngle;
            attribute vec2 vQuadCorner;
            attribute float vElementType;

            uniform mat4 uMVPMatrix;
            uniform float u_time;
            uniform float u_bassValue;
            uniform float u_midHighValue;
            uniform float u_averageFft;
            uniform float u_isPlaying;
            uniform float u_fftValues[128];
            uniform float u_discRatio;
            uniform float u_barCount;
            uniform float u_capRadiusWorld;
            uniform float u_extraPaddingWorld;
            uniform float u_aaMarginWorld;

            varying vec4 fragColor;
            varying vec2 vLocalPos;
            varying float vSegmentHeight;
            varying float vCapRadius;
            varying float vAaMargin;
            varying float vType;

            float sampleSmoothFft(int centerIdx, int barMax) {
                float sum = 0.0;
                float weightSum = 0.0;
                for (int offset = -3; offset <= 3; offset++) {
                    int idx = centerIdx + offset;
                    if (idx < 0) idx += barMax;
                    if (idx >= barMax) idx -= barMax;
                    float fOffset = float(offset);
                    float w = exp(-(fOffset * fOffset) / 5.2);
                    sum += clamp(u_fftValues[idx], 0.0, 1.0) * w;
                    weightSum += w;
                }
                return weightSum > 0.0 ? sum / weightSum : 0.0;
            }

            void main() {
                vType = vElementType;
                fragColor = vColor;

                float twoPi = 6.28318530718;
                float normAngle = fract(vAngle / twoPi);
                if (normAngle < 0.0) normAngle += 1.0;

                float safeBarCount = max(1.0, u_barCount);
                int barMax = int(safeBarCount);
                int fftIdx = int(floor(normAngle * safeBarCount));
                if (fftIdx < 0) fftIdx = 0;
                if (fftIdx >= barMax) fftIdx = barMax - 1;

                float smoothFreq = sampleSmoothFft(fftIdx, barMax);

                float baseRadius = (u_discRatio + 0.025) * 1.2;
                float maxBarHeight = 0.145;

                // Unified audio energy across bass, mids/highs, and average FFT
                float bassEnergy = clamp(u_bassValue * 1.5, 0.0, 1.0);
                float midEnergy = clamp(u_midHighValue * 1.4, 0.0, 1.0);
                float avgEnergy = clamp(u_averageFft * 1.6, 0.0, 1.0);
                float globalEnergy = clamp(max(avgEnergy, bassEnergy * 0.65 + midEnergy * 0.45), 0.0, 1.0);

                // Traveling Mexican wave (single smooth crest around 360°)
                float waveSpeed = 0.9 + globalEnergy * 2.4;
                float phase = u_time * waveSpeed;
                float waveCos = 0.5 + 0.5 * cos(vAngle - phase);
                float mexicanCrest = smoothstep(0.06, 0.97, waveCos);
                float mexicanWave = mix(0.24, 1.0, pow(mexicanCrest, 1.15));

                // Combine global frequency energy with local spectral variation so every band waves
                float localMod = mix(0.75, 1.25, smoothFreq);
                float activeDrive = clamp(globalEnergy * (0.45 + 0.55 * mexicanWave) * localMod, 0.0, 1.0);
                float playFactor = clamp(u_isPlaying, 0.0, 1.0);
                float effectiveDrive = mix(globalEnergy * 0.15, activeDrive, playFactor);

                float barHeight = 0.015 + maxBarHeight * effectiveDrive;

                vec4 pos = vec4(0.0, 0.0, 0.0, 1.0);

                if (vElementType < 0.5) {
                    float capR = max(0.0062, u_capRadiusWorld * 1.38);
                    float rInner = baseRadius + capR;
                    float rOuter = max(rInner + capR * 0.35, baseRadius + barHeight - capR);
                    float segLen = max(0.0, rOuter - rInner);

                    float aa = max(0.0020, u_aaMarginWorld);
                    float pad = capR + aa + max(0.0045, u_extraPaddingWorld);
                    float rMin = rInner - pad;
                    float rMax = rOuter + pad;

                    float r = mix(rMin, rMax, vQuadCorner.y);
                    float w = vQuadCorner.x * pad;

                    vec2 dir = vec2(cos(vAngle), sin(vAngle));
                    vec2 perp = vec2(-sin(vAngle), cos(vAngle));

                    pos = vec4((dir * r) + (perp * w), 0.0, 1.0);

                    vLocalPos = vec2(w, r - rInner);
                    vSegmentHeight = segLen;
                    vCapRadius = capR;
                    vAaMargin = aa;
                } else if (vElementType < 1.5) {
                    float ringWidth = max(0.0008, u_capRadiusWorld * 0.14);
                    float r = baseRadius + (vQuadCorner.y - 0.5) * ringWidth;
                    float ang = vAngle + (vQuadCorner.x * 0.003);
                    pos = vec4(r * cos(ang), r * sin(ang), 0.0, 1.0);
                } else {
                    float tickR = baseRadius + barHeight + 0.016;
                    float dotR = max(0.0014, u_capRadiusWorld * 0.28);
                    float r = tickR + (vQuadCorner.y - 0.5) * dotR * 1.2;
                    float ang = vAngle + (vQuadCorner.x * 0.004);
                    pos = vec4(r * cos(ang), r * sin(ang), 0.0, 1.0);
                }

                gl_Position = uMVPMatrix * pos;

                float brightness = clamp(0.84 + effectiveDrive * 0.30, 0.80, 1.25);
                fragColor.rgb = clamp(fragColor.rgb * brightness, 0.0, 1.0);
            }
        """.trimIndent()

        val fragmentShaderCode = """
            precision mediump float;

            varying vec4 fragColor;
            varying vec2 vLocalPos;
            varying float vSegmentHeight;
            varying float vCapRadius;
            varying float vAaMargin;
            varying float vType;

            float sdSegment(vec2 p, vec2 a, vec2 b) {
                vec2 pa = p - a;
                vec2 ba = b - a;
                float denom = dot(ba, ba);
                float h = denom > 1e-6 ? clamp(dot(pa, ba) / denom, 0.0, 1.0) : 0.0;
                return length(pa - ba * h);
            }

            void main() {
                if (vType < 0.5) {
                    vec2 a = vec2(0.0, 0.0);
                    vec2 b = vec2(0.0, vSegmentHeight);
                    float dist = sdSegment(vLocalPos, a, b) - vCapRadius;

                    if (dist > vAaMargin) {
                        discard;
                    }

                    float alpha = 1.0 - smoothstep(-vAaMargin, vAaMargin, dist);
                    gl_FragColor = vec4(fragColor.rgb, fragColor.a * clamp(alpha, 0.0, 1.0));
                } else if (vType > 1.5) {
                    gl_FragColor = vec4(fragColor.rgb, fragColor.a * 0.08);
                } else {
                    gl_FragColor = vec4(fragColor.rgb, fragColor.a * 0.16);
                }
            }
        """.trimIndent()

        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)

        if (vertexShader == 0 || fragmentShader == 0) {
            programId = 0
            return
        }

        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vertexShader)
            GLES20.glAttachShader(prog, fragmentShader)
            GLES20.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                val infoLog = GLES20.glGetProgramInfoLog(prog)
                Log.e("DynamicScaleRenderer", "Program link error:\n$infoLog")
                GLES20.glDeleteProgram(prog)
                programId = 0
            } else {
                cacheLocations(prog)
            }
        }

        setupBarsGeometry(computedBarCount)
    }

    private fun cacheLocations(prog: Int) {
        positionHandle = GLES20.glGetAttribLocation(prog, "vPosition")
        colorHandle = GLES20.glGetAttribLocation(prog, "vColor")
        angleHandle = GLES20.glGetAttribLocation(prog, "vAngle")
        quadCornerHandle = GLES20.glGetAttribLocation(prog, "vQuadCorner")
        elementTypeHandle = GLES20.glGetAttribLocation(prog, "vElementType")

        discRatioHandle = GLES20.glGetUniformLocation(prog, "u_discRatio")
        barCountHandle = GLES20.glGetUniformLocation(prog, "u_barCount")
        mvpMatrixHandle = GLES20.glGetUniformLocation(prog, "uMVPMatrix")
        timeHandle = GLES20.glGetUniformLocation(prog, "u_time")
        fftValuesHandle = GLES20.glGetUniformLocation(prog, "u_fftValues")
        bassHandle = GLES20.glGetUniformLocation(prog, "u_bassValue")
        midHighHandle = GLES20.glGetUniformLocation(prog, "u_midHighValue")
        averageFftHandle = GLES20.glGetUniformLocation(prog, "u_averageFft")
        isPlayingHandle = GLES20.glGetUniformLocation(prog, "u_isPlaying")
        capRadiusWorldHandle = GLES20.glGetUniformLocation(prog, "u_capRadiusWorld")
        extraPaddingWorldHandle = GLES20.glGetUniformLocation(prog, "u_extraPaddingWorld")
        aaMarginWorldHandle = GLES20.glGetUniformLocation(prog, "u_aaMarginWorld")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        Matrix.setIdentityM(projectionMatrix, 0)

        val minDim = minOf(width, height).toFloat().coerceAtLeast(1f)
        currentMinDim = minDim
        val baseSpan = 1.2f
        val xSpan = baseSpan * (width.toFloat() / minDim)
        val ySpan = baseSpan * (height.toFloat() / minDim)

        Matrix.orthoM(projectionMatrix, 0, -xSpan, xSpan, -ySpan, ySpan, -1f, 10f)

        val ringRadiusPx = (minDim / 2f) * (discRatio + 0.025f)
        val scaledThickness = ((minDim / 350f) * 5.2f).coerceIn(4.6f, 7.2f)
        barThicknessPx = scaledThickness
        val minGapPx = (scaledThickness * 0.46f).coerceIn(2.0f, 3.6f)

        computedBarCount = AudioVisualizerHelper.calculateBarCount(
            ringRadiusPx = ringRadiusPx,
            barThicknessPx = barThicknessPx,
            minGapPx = minGapPx,
            minBars = 72,
            maxBars = maxSupportedBars,
        )

        setupBarsGeometry(computedBarCount)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (programId == 0 || totalVertexCount == 0) return

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, 3f, 0f, 0f, 0f, 0f, 1f, 0f)

        val currentTime = SystemClock.elapsedRealtime()
        val timeSec = (currentTime - startTime) / 1000f
        val count = computedBarCount

        synchronized(fftLock) {
            AudioVisualizerHelper.resampleSpectrum(
                input = rawFftData,
                inputCount = rawFftData.size,
                output = resampledFftData,
                outputCount = count,
            )

            if (isPlaying) {
                AudioVisualizerHelper.applySpatialSmoothing(resampledFftData, spatialFftData, count)
                AudioVisualizerHelper.interpolateSpectrum(
                    current = smoothedFftData,
                    target = spatialFftData,
                    outArray = smoothedFftData,
                    attackFactor = 0.70f,
                    decayFactor = 0.24f,
                )
            } else {
                AudioVisualizerHelper.decayToZero(
                    current = smoothedFftData,
                    outArray = smoothedFftData,
                    decayFactor = 0.20f,
                )
            }
        }

        var bassSum = 0f
        val bassBins = minOf(8, count)
        for (i in 0 until bassBins) {
            bassSum += smoothedFftData[i]
        }
        val bassValue = bassSum / bassBins.toFloat().coerceAtLeast(1f)

        var midHighSum = 0f
        val midStart = bassBins
        val midEnd = count.coerceAtLeast(midStart + 1)
        for (i in midStart until midEnd) {
            midHighSum += smoothedFftData[i]
        }
        val midHighValue = midHighSum / (midEnd - midStart).toFloat().coerceAtLeast(1f)
        val averageFft = smoothedFftData.average().toFloat()

        GLES20.glUseProgram(programId)

        val worldScale = 2.4f / currentMinDim
        val capRadiusWorld = (barThicknessPx / 2f) * worldScale
        val extraPaddingWorld = 4.2f * worldScale
        val aaMarginWorld = 1.9f * worldScale

        if (timeHandle >= 0) GLES20.glUniform1f(timeHandle, timeSec)
        if (discRatioHandle >= 0) GLES20.glUniform1f(discRatioHandle, discRatio)
        if (barCountHandle >= 0) GLES20.glUniform1f(barCountHandle, count.toFloat())
        if (bassHandle >= 0) GLES20.glUniform1f(bassHandle, bassValue)
        if (midHighHandle >= 0) GLES20.glUniform1f(midHighHandle, midHighValue)
        if (averageFftHandle >= 0) GLES20.glUniform1f(averageFftHandle, averageFft)
        if (isPlayingHandle >= 0) GLES20.glUniform1f(isPlayingHandle, if (isPlaying) 1f else 0f)
        if (fftValuesHandle >= 0) GLES20.glUniform1fv(fftValuesHandle, count, smoothedFftData, 0)
        if (capRadiusWorldHandle >= 0) GLES20.glUniform1f(capRadiusWorldHandle, capRadiusWorld)
        if (extraPaddingWorldHandle >= 0) GLES20.glUniform1f(extraPaddingWorldHandle, extraPaddingWorld)
        if (aaMarginWorldHandle >= 0) GLES20.glUniform1f(aaMarginWorldHandle, aaMarginWorld)

        val stride = 11 * 4

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, timeSec * 3.0f, 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, mvpMatrix, 0, modelMatrix, 0)
        if (mvpMatrixHandle >= 0) {
            GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        }

        vertexBuffer?.let { buffer ->
            if (positionHandle >= 0) {
                buffer.position(0)
                GLES20.glEnableVertexAttribArray(positionHandle)
                GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)
            }

            if (colorHandle >= 0) {
                buffer.position(3)
                GLES20.glEnableVertexAttribArray(colorHandle)
                GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, stride, buffer)
            }

            if (angleHandle >= 0) {
                buffer.position(7)
                GLES20.glEnableVertexAttribArray(angleHandle)
                GLES20.glVertexAttribPointer(angleHandle, 1, GLES20.GL_FLOAT, false, stride, buffer)
            }

            if (quadCornerHandle >= 0) {
                buffer.position(8)
                GLES20.glEnableVertexAttribArray(quadCornerHandle)
                GLES20.glVertexAttribPointer(quadCornerHandle, 2, GLES20.GL_FLOAT, false, stride, buffer)
            }

            if (elementTypeHandle >= 0) {
                buffer.position(10)
                GLES20.glEnableVertexAttribArray(elementTypeHandle)
                GLES20.glVertexAttribPointer(elementTypeHandle, 1, GLES20.GL_FLOAT, false, stride, buffer)
            }

            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, totalVertexCount)

            if (positionHandle >= 0) GLES20.glDisableVertexAttribArray(positionHandle)
            if (colorHandle >= 0) GLES20.glDisableVertexAttribArray(colorHandle)
            if (angleHandle >= 0) GLES20.glDisableVertexAttribArray(angleHandle)
            if (quadCornerHandle >= 0) GLES20.glDisableVertexAttribArray(quadCornerHandle)
            if (elementTypeHandle >= 0) GLES20.glDisableVertexAttribArray(elementTypeHandle)
        }
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, shaderCode)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val infoLog = GLES20.glGetShaderInfoLog(shader)
            Log.e("DynamicScaleRenderer", "Shader compile error (type=$type):\n$infoLog")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun setupBarsGeometry(barsCount: Int) {
        val ringSegments = maxOf(96, barsCount)
        val totalVertices = (barsCount * 6) + (ringSegments * 6) + (barsCount * 6)
        val coords = FloatArray(totalVertices * 11)
        var index = 0

        fun addVertex(
            angle: Float,
            red: Float,
            green: Float,
            blue: Float,
            alpha: Float,
            cornerX: Float,
            cornerY: Float,
            elementType: Float,
        ) {
            coords[index++] = 0f; coords[index++] = 0f; coords[index++] = 0f
            coords[index++] = red; coords[index++] = green; coords[index++] = blue; coords[index++] = alpha
            coords[index++] = angle
            coords[index++] = cornerX
            coords[index++] = cornerY
            coords[index++] = elementType
        }

        for (i in 0 until barsCount) {
            val angle = ((2.0 * PI * i.toDouble()) / barsCount.toDouble()).toFloat()
            val t = i.toFloat() / barsCount
            val (r, g, b) = getGradientColor(t)

            addVertex(angle, r, g, b, 0.95f, -1.0f, 0.0f, 0.0f)
            addVertex(angle, r, g, b, 0.95f, 1.0f, 0.0f, 0.0f)
            addVertex(angle, r, g, b, 0.95f, -1.0f, 1.0f, 0.0f)

            addVertex(angle, r, g, b, 0.95f, -1.0f, 1.0f, 0.0f)
            addVertex(angle, r, g, b, 0.95f, 1.0f, 0.0f, 0.0f)
            addVertex(angle, r, g, b, 0.95f, 1.0f, 1.0f, 0.0f)
        }

        for (i in 0 until ringSegments) {
            val angle1 = ((2.0 * PI * i.toDouble()) / ringSegments.toDouble()).toFloat()
            val angle2 = ((2.0 * PI * (i + 1).toDouble()) / ringSegments.toDouble()).toFloat()

            val t1 = i.toFloat() / ringSegments
            val (r1, g1, b1) = getGradientColor(t1)
            val t2 = (i + 1).toFloat() / ringSegments
            val (r2, g2, b2) = getGradientColor(t2)

            addVertex(angle1, r1, g1, b1, 0.65f, -1.0f, 0.0f, 1.0f)
            addVertex(angle2, r2, g2, b2, 0.65f, 1.0f, 0.0f, 1.0f)
            addVertex(angle1, r1, g1, b1, 0.65f, -1.0f, 1.0f, 1.0f)

            addVertex(angle1, r1, g1, b1, 0.65f, -1.0f, 1.0f, 1.0f)
            addVertex(angle2, r2, g2, b2, 0.65f, 1.0f, 0.0f, 1.0f)
            addVertex(angle2, r2, g2, b2, 0.65f, 1.0f, 1.0f, 1.0f)
        }

        for (i in 0 until barsCount) {
            val angle = ((2.0 * PI * i.toDouble()) / barsCount.toDouble()).toFloat()
            val t = i.toFloat() / barsCount
            val (r, g, b) = getGradientColor(t)

            addVertex(angle, r, g, b, 0.80f, -1.0f, 0.0f, 2.0f)
            addVertex(angle, r, g, b, 0.80f, 1.0f, 0.0f, 2.0f)
            addVertex(angle, r, g, b, 0.80f, -1.0f, 1.0f, 2.0f)

            addVertex(angle, r, g, b, 0.80f, -1.0f, 1.0f, 2.0f)
            addVertex(angle, r, g, b, 0.80f, 1.0f, 0.0f, 2.0f)
            addVertex(angle, r, g, b, 0.80f, 1.0f, 1.0f, 2.0f)
        }

        totalVertexCount = index / 11

        vertexBuffer = ByteBuffer.allocateDirect(index * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(coords, 0, index)
            position(0)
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
