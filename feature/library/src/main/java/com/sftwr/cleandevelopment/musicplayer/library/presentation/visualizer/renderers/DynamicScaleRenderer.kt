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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

class DynamicScaleRenderer : GLSurfaceView.Renderer {

    @Volatile
    var discRatio: Float = 0.86f

    @Volatile
    var isPlaying: Boolean = true

    @Volatile
    var barThicknessPx: Float = 5.2f

    @Volatile
    var enableInstrumentationLogging: Boolean = false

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
    private var fftValuesHandle = -1
    private var isPlayingHandle = -1
    private var capRadiusWorldHandle = -1
    private var extraPaddingWorldHandle = -1
    private var aaMarginWorldHandle = -1
    private var currentMinDim: Float = 350f

    private var vertexBuffer: FloatBuffer? = null
    private var totalVertexCount = 0

    private val rawFftData = FloatArray(64)
    private val barsFftData = FloatArray(maxSupportedBars)
    private val fftLock = Any()

    // --- 8-Sector Sawtooth-Terraced State ---
    private val sectorTargets = FloatArray(8)
    private val sectorHeights = FloatArray(8)
    private val sectorVelocities = FloatArray(8)
    private val sectorWeights = FloatArray(8) { 1.0f }
    private val sectorWeightTargets = FloatArray(8) { 1.0f }

    private var avgBassEnergy: Float = 0.05f
    private var lastBeatTimeMs: Long = 0L
    private var beatCounter: Long = 0L
    private var wavePhaseRad: Float = 0f

    private val bandRanges = arrayOf(
        0..2,
        3..5,
        6..10,
        11..17,
        18..26,
        27..36,
        37..48,
        49..63,
    )

    private var lastFrameTimeNs: Long = System.nanoTime()
    private var frameCounter: Long = 0L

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

            void main() {
                vType = vElementType;

                float twoPi = 6.28318530718;
                float normAngle = fract(vAngle / twoPi);
                if (normAngle < 0.0) normAngle += 1.0;

                float safeBarCount = max(1.0, u_barCount);
                int barMax = int(safeBarCount);
                int fftIdx = int(floor(normAngle * safeBarCount));
                if (fftIdx < 0) fftIdx = 0;
                if (fftIdx >= barMax) fftIdx = barMax - 1;

                float rawVal = clamp(u_fftValues[fftIdx], 0.0, 1.0);
                float playFactor = clamp(u_isPlaying, 0.0, 1.0);
                float effectiveVal = rawVal * playFactor;

                float baseRadius = (u_discRatio + 0.025) * 1.2;
                float minBarHeight = 0.015;
                float maxBarHeight = 0.165;
                float barHeight = minBarHeight + maxBarHeight * effectiveVal;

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

                float brightness = clamp(0.84 + effectiveVal * 0.30, 0.80, 1.25);
                fragColor.rgb = clamp(vColor.rgb * brightness, 0.0, 1.0);
                fragColor.a = vColor.a;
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
        fftValuesHandle = GLES20.glGetUniformLocation(prog, "u_fftValues")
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

        val currentTimeNs = System.nanoTime()
        val dtSec = ((currentTimeNs - lastFrameTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameTimeNs = currentTimeNs

        val localRawFft = FloatArray(64)
        synchronized(fftLock) {
            System.arraycopy(rawFftData, 0, localRawFft, 0, 64)
        }

        var totalTrackEnergy = 0f
        for (b in 0 until 64) {
            totalTrackEnergy += AudioVisualizerHelper.sanitize(localRawFft[b])
        }
        val avgTrackEnergy = (totalTrackEnergy / 64f).coerceIn(0f, 1f)

        var isBeatTriggered = false
        if (isPlaying) {
            val currentBassEnergy = AudioVisualizerHelper.sanitize(
                (localRawFft[0] + localRawFft[1] + localRawFft[2]) / 3f,
            )
            avgBassEnergy = (avgBassEnergy * 0.96f) + (currentBassEnergy * 0.04f)

            val nowMs = SystemClock.elapsedRealtime()
            if (currentBassEnergy > (avgBassEnergy * 1.32f + 0.035f) && (nowMs - lastBeatTimeMs) > 190L) {
                isBeatTriggered = true
                lastBeatTimeMs = nowMs
                beatCounter++

                // Asymmetric beat-seeded variation so some peaks tower over others
                for (k in 0 until 8) {
                    val seed = beatCounter * 2.39996f + k * 1.73205f
                    val wave = 0.5f + 0.5f * sin(seed)
                    sectorWeightTargets[k] = (0.42f + wave * 1.05f).coerceIn(0.40f, 1.45f)
                }
            }

            // Very slow, rhythm-coupled wave drift (never replaces frequency bands)
            wavePhaseRad = (wavePhaseRad + dtSec * (0.35f + avgTrackEnergy * 1.6f)) % (2f * PI.toFloat())

            val weightAlpha = 1f - exp(-dtSec * 11.0f)
            for (k in 0 until 8) {
                sectorWeights[k] += (sectorWeightTargets[k] - sectorWeights[k]) * weightAlpha
            }

            val inputGain = (1.0f / (avgTrackEnergy * 0.75f + 0.07f)).coerceIn(2.4f, 7.0f)

            for (k in 0 until 8) {
                var bandSum = 0f
                val range = bandRanges[k]
                for (binIdx in range) {
                    bandSum += AudioVisualizerHelper.sanitize(localRawFft[binIdx])
                }
                val bandAvg = bandSum / range.count().toFloat()
                val boosted = (bandAvg * inputGain).coerceIn(0f, 1f)
                val shaped = boosted.toDouble().pow(0.52).toFloat()

                // Subtle frequency-coupled wave modulation so peaks visibly undulate
                val waveMod = 0.88f + 0.12f * cos(wavePhaseRad + k * (PI.toFloat() * 0.5f))
                sectorTargets[k] = (shaped * sectorWeights[k] * waveMod).coerceIn(0f, 1f)
            }
        } else {
            for (k in 0 until 8) {
                sectorTargets[k] = 0f
            }
        }

        // Smooth jitter-free rise + gravity-assisted fall per sector peak
        val riseRate = 16.0f
        val gravityAccel = 2.9f
        val deadzone = 0.002f

        for (k in 0 until 8) {
            val target = if (isPlaying) sectorTargets[k] else 0f
            var curr = sectorHeights[k]
            var vel = sectorVelocities[k]

            val delta = target - curr
            if (delta > deadzone) {
                val attackFactor = 1f - exp(-riseRate * dtSec)
                curr += delta * attackFactor
                vel = 0f
            } else if (curr > target) {
                vel += gravityAccel * dtSec
                curr -= vel * dtSec
                if (curr <= target) {
                    curr = target
                    vel = 0f
                }
            } else {
                curr = target
                vel = 0f
            }

            sectorHeights[k] = curr.coerceIn(0f, 1f)
            sectorVelocities[k] = vel
        }

        // --- 8-Sector Connected Sawtooth-Terraced Crown ---
        // Peak at center of sector k -> stepped down into valley -> stepped back up to peak (k + 1)
        val barCount = computedBarCount
        val twoPi = 2.0f * PI.toFloat()
        val sectorWidth = twoPi / 8.0f
        val valleyFloor = if (isPlaying) (0.08f + 0.10f * avgTrackEnergy) else 0f

        for (i in 0 until barCount) {
            val angle = (i.toFloat() / barCount.toFloat()) * twoPi
            val sectorPos = angle / sectorWidth // e.g. [0, 8)
            val k = floor(sectorPos).toInt().coerceIn(0, 7)
            val nextK = (k + 1) % 8
            val localT = sectorPos - k // 0.0 at peak k, 0.5 at valley, 1.0 at peak (k + 1)

            val peakA = sectorHeights[k]
            val peakB = sectorHeights[nextK]
            val localValley = (valleyFloor + 0.22f * minOf(peakA, peakB)).coerceIn(0f, 0.55f)

            val height = if (localT <= 0.5f) {
                // Descending terraced stairs from peakA down to localValley
                val u = localT * 2.0f // 0 (peak) -> 1 (valley)
                val stair = steppedRamp(u)
                peakA - (peakA - localValley) * stair
            } else {
                // Ascending terraced stairs from localValley up to peakB
                val u = (localT - 0.5f) * 2.0f // 0 (valley) -> 1 (peak)
                val stair = steppedRamp(u)
                localValley + (peakB - localValley) * stair
            }

            barsFftData[i] = height.coerceIn(0f, 1f)
        }

        frameCounter++
        if (enableInstrumentationLogging && (frameCounter % 60L == 0L)) {
            val dtMs = (dtSec * 1000f).toInt()
            val heightsStr = sectorHeights.joinToString(", ") { "%.2f".format(it) }
            Log.d("DynamicScaleRenderer", "dt=${dtMs}ms beat=$isBeatTriggered heights=[$heightsStr]")
        }

        GLES20.glUseProgram(programId)

        val worldScale = 2.4f / currentMinDim
        val capRadiusWorld = (barThicknessPx / 2f) * worldScale
        val extraPaddingWorld = 4.2f * worldScale
        val aaMarginWorld = 1.9f * worldScale

        if (discRatioHandle >= 0) GLES20.glUniform1f(discRatioHandle, discRatio)
        if (barCountHandle >= 0) GLES20.glUniform1f(barCountHandle, barCount.toFloat())
        if (isPlayingHandle >= 0) GLES20.glUniform1f(isPlayingHandle, if (isPlaying) 1f else 0f)
        if (fftValuesHandle >= 0) GLES20.glUniform1fv(fftValuesHandle, barCount, barsFftData, 0)
        if (capRadiusWorldHandle >= 0) GLES20.glUniform1f(capRadiusWorldHandle, capRadiusWorld)
        if (extraPaddingWorldHandle >= 0) GLES20.glUniform1f(extraPaddingWorldHandle, extraPaddingWorld)
        if (aaMarginWorldHandle >= 0) GLES20.glUniform1f(aaMarginWorldHandle, aaMarginWorld)

        val stride = 11 * 4

        Matrix.setIdentityM(modelMatrix, 0)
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

    /**
     * Quantized 4-step ramp [0 -> 1] with soft edges to avoid harsh aliasing.
     */
    private fun steppedRamp(u: Float): Float {
        val clamped = u.coerceIn(0f, 1f)
        val steps = 4f
        val baseStep = floor(clamped * steps) / steps
        val frac = (clamped * steps) - floor(clamped * steps)
        val edge = ((frac - 0.72f) / 0.28f).coerceIn(0f, 1f)
        val smoothEdge = edge * edge * (3f - 2f * edge)
        return (baseStep + (smoothEdge / steps)).coerceIn(0f, 1f)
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
