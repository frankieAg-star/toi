package app.toi.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import app.toi.ui.theme.ToiAmber
import app.toi.ui.theme.ToiGreen
import app.toi.ui.theme.ToiRed
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Colour bands: calm under 15°, watch it under 35°, red beyond. */
fun gaugeColor(absLean: Float): Color = when {
    absLean < 15f -> ToiGreen
    absLean < 35f -> ToiAmber
    else -> ToiRed
}

private const val MAX_SCALE = 60f
private const val START_ANGLE = 150f
private const val TOTAL_SWEEP = 240f

/**
 * 240° arc gauge. The arc grows out from the top centre, so left lean draws
 * counter-clockwise and right lean clockwise, just like a lean indicator.
 */
@Composable
fun LeanGauge(lean: Float, modifier: Modifier = Modifier) {
    val target = lean.coerceIn(-MAX_SCALE, MAX_SCALE)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 140, easing = LinearEasing),
        label = "leanGauge"
    )
    val accent = gaugeColor(abs(animated))
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickMajor = MaterialTheme.colorScheme.outline
    val tickMinor = Color(0xFF2A353E)

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val minSide = size.minDimension
            val strokeWidth = minSide * 0.05f
            val radius = minSide / 2f - strokeWidth
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            drawArc(
                color = trackColor,
                startAngle = START_ANGLE,
                sweepAngle = TOTAL_SWEEP,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            val sweep = (animated / MAX_SCALE) * (TOTAL_SWEEP / 2f)
            if (abs(sweep) > 0.6f) {
                val zeroAngle = START_ANGLE + TOTAL_SWEEP / 2f
                drawArc(
                    color = accent,
                    startAngle = if (sweep >= 0f) zeroAngle else zeroAngle + sweep,
                    sweepAngle = abs(sweep),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Tick marks every 10° of lean, longer every 30°.
            val tickOuter = radius - strokeWidth * 1.35f
            for (i in -6..6) {
                val deg = START_ANGLE + TOTAL_SWEEP / 2f + (i / 6f) * (TOTAL_SWEEP / 2f)
                val rad = Math.toRadians(deg.toDouble())
                val dir = Offset(cos(rad).toFloat(), sin(rad).toFloat())
                val major = i % 3 == 0
                val length = if (major) minSide * 0.05f else minSide * 0.028f
                drawLine(
                    color = if (major) tickMajor else tickMinor,
                    start = Offset(
                        center.x + dir.x * tickOuter,
                        center.y + dir.y * tickOuter
                    ),
                    end = Offset(
                        center.x + dir.x * (tickOuter - length),
                        center.y + dir.y * (tickOuter - length)
                    ),
                    strokeWidth = if (major) minSide * 0.008f else minSide * 0.005f,
                    cap = StrokeCap.Round
                )
            }

            // Marker on the arc at the current lean.
            val markerDeg = START_ANGLE + TOTAL_SWEEP / 2f + (animated / MAX_SCALE) * (TOTAL_SWEEP / 2f)
            val markerRad = Math.toRadians(markerDeg.toDouble())
            drawCircle(
                color = accent,
                radius = strokeWidth * 0.85f,
                center = Offset(
                    center.x + cos(markerRad).toFloat() * radius,
                    center.y + sin(markerRad).toFloat() * radius
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = String.format(Locale.US, "%.1f°", abs(animated)),
                color = accent,
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = leanDirection(animated),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp
            )
        }
    }
}
