package app.toi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.toi.UiState
import app.toi.ui.theme.ToiRed
import app.toi.ui.theme.ToiTextDim

@Composable
fun LiveScreen(
    state: UiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onZero: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!state.sensorSupported) {
            SensorMissing()
            return@Column
        }

        Spacer(Modifier.height(8.dp))
        LeanGauge(
            lean = state.lean,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
        Spacer(Modifier.height(4.dp))

        SessionStats(state)
        Spacer(Modifier.height(16.dp))

        if (state.recording) {
            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ToiRed,
                    contentColor = Color(0xFF2B0606)
                )
            ) {
                Text("Stop and save", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start recording", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        TextButton(onClick = onZero, enabled = !state.recording) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(if (state.zeroed) "Set zero (hold the bike upright)" else "Set zero to start measuring")
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SessionStats(state: UiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.recording) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(ToiRed, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "RECORDING",
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ToiRed
                    )
                } else {
                    Text(
                        "SESSION",
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ToiTextDim
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    formatDuration(state.elapsedMs),
                    fontSize = 13.sp,
                    color = ToiTextDim,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Stat("MAX LEFT", formatAngle(state.maxLeft), "◀", Modifier.weight(1f))
                Stat("MAX RIGHT", formatAngle(state.maxRight), "▶", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    arrow: String,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(label, fontSize = 11.sp, letterSpacing = 1.2.sp, color = ToiTextDim)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(arrow, fontSize = 12.sp, color = ToiTextDim)
            Spacer(Modifier.width(6.dp))
            Text(
                value,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SensorMissing() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                "No motion sensor found",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Toi needs an accelerometer or rotation vector sensor to measure lean. " +
                    "This device does not report one.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
