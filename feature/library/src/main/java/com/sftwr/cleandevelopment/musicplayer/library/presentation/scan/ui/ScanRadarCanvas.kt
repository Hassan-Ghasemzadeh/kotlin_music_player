package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas composable rendering a multi-state circular radar visualization.
 *
 * @param isScanning Controls whether the radar beam rotates continuously or remains static.
 * @param modifier Modifier driving radar size and layout constraints.
 * @param accentColor Vibrant accent color used for the leading edge of the radar sweep beam.
 */
@Composable
fun ScanRadarCanvas(
    isScanning: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFFFFD54F)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweepAnimation")
    val animatedRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing)
        ),
        label = "SweepRotation"
    )

    val currentRotation = if (isScanning) animatedRotation else 270f

    Canvas(modifier = modifier) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (this.size.minDimension / 2f) * 0.92f

        // 1. Grid: 4 Concentric Circles
        val circleCount = 4
        val gridLineColor = Color.White.copy(alpha = 0.15f)
        val gridStrokeWidth = 1.5.dp.toPx()

        for (i in 1..circleCount) {
            val r = radius * (i.toFloat() / circleCount)
            drawCircle(
                color = gridLineColor,
                radius = r,
                center = center,
                style = Stroke(width = gridStrokeWidth)
            )
        }

        // Outer glow border circle
        drawCircle(
            color = accentColor.copy(alpha = 0.35f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // 2. Grid: 8 Radial Spokes (every 45 degrees)
        for (i in 0 until 8) {
            val angleRad = Math.toRadians((i * 45).toDouble())
            val endX = center.x + radius * cos(angleRad).toFloat()
            val endY = center.y + radius * sin(angleRad).toFloat()
            drawLine(
                color = gridLineColor,
                start = center,
                end = Offset(endX, endY),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        // 3. Sweep Beam Sector (~65 degrees)
        rotate(degrees = currentRotation, pivot = center) {
            val sweepAngle = 65f
            val startAngle = -sweepAngle

            val sweepGradient = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    (sweepAngle / 360f) * 0.5f to accentColor.copy(alpha = 0.25f),
                    (sweepAngle / 360f) to accentColor.copy(alpha = 0.85f),
                    1.0f to Color.Transparent
                ),
                center = center
            )

            // Draw sweep arc sector
            drawArc(
                brush = sweepGradient,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )

            // Leading edge ray line
            drawLine(
                color = accentColor,
                start = center,
                end = Offset(center.x + radius, center.y),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        // Center dot
        drawCircle(
            color = accentColor,
            radius = 5.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = 2.5.dp.toPx(),
            center = center
        )
    }
}
