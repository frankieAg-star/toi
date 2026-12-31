package app.toi.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.getDefault())

fun formatDate(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateFormatter)

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/** Magnitude with one decimal, e.g. "24.3°". */
fun formatAngle(value: Float): String =
    String.format(Locale.US, "%.1f°", abs(value))

fun leanDirection(value: Float): String = when {
    value > 1.5f -> "LEANING RIGHT"
    value < -1.5f -> "LEANING LEFT"
    else -> "UPRIGHT"
}
