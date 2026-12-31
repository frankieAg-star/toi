package app.toi.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.toi.model.Session
import app.toi.ui.theme.ToiTextDim
import kotlin.math.abs

@Composable
fun HistoryScreen(
    sessions: List<Session>,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    if (sessions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Text("No rides yet", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Start a recording on the Ride tab. Each ride keeps its maximum " +
                        "lean to both sides.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${sessions.size} ride" + if (sessions.size == 1) "" else "s",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onClearAll) { Text("Clear all") }
            }
        }
        items(items = sessions, key = { it.id }) { session ->
            SessionCard(session = session, onDelete = { onDelete(session.id) })
        }
    }
}

@Composable
private fun SessionCard(session: Session, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        formatDate(session.startedAt),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        buildString {
                            append(formatDuration(session.durationMs))
                            if (!session.complete) append(" · in progress")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ToiTextDim
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete ride",
                        tint = ToiTextDim
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Sparkline(
                trace = session.trace,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .height(48.dp)
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                MiniMetric("◀ LEFT", formatAngle(session.maxLeft))
                MiniMetric("RIGHT ▶", formatAngle(session.maxRight))
                MiniMetric("AVG", formatAngle(session.avgAbs))
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, letterSpacing = 1.1.sp, color = ToiTextDim)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Lean angle over the ride, with the upright line drawn across the middle. */
@Composable
private fun Sparkline(trace: List<Float>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Canvas(modifier) {
        val midY = size.height / 2f
        drawLine(
            color = gridColor,
            start = androidx.compose.ui.geometry.Offset(0f, midY),
            end = androidx.compose.ui.geometry.Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )
        if (trace.size < 2) return@Canvas

        val peak = trace.maxOf { abs(it) }.coerceAtLeast(15f)
        val path = Path()
        trace.forEachIndexed { index, value ->
            val x = size.width * index / (trace.size - 1).toFloat()
            val y = midY - (value / peak) * (size.height / 2f) * 0.92f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
