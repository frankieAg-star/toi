package app.toi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.toi.model.AppSettings
import app.toi.sensor.MountPlane
import app.toi.ui.theme.ToiTextDim
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    fused: Boolean,
    onDismiss: () -> Unit,
    onChange: ((AppSettings) -> AppSettings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "How the phone sits on the bike decides which axis is measured. " +
                    "If the gauge moves the wrong way, flip the direction.",
                style = MaterialTheme.typography.bodySmall,
                color = ToiTextDim
            )

            SectionTitle("Mount")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.plane == MountPlane.SCREEN_TO_RIDER,
                    onClick = { onChange { it.copy(plane = MountPlane.SCREEN_TO_RIDER) } },
                    label = { Text("Upright (screen to you)") }
                )
                FilterChip(
                    selected = settings.plane == MountPlane.SCREEN_UP,
                    onClick = { onChange { it.copy(plane = MountPlane.SCREEN_UP) } },
                    label = { Text("Flat (screen up)") }
                )
            }

            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = "Invert direction",
                subtitle = "Use when the phone is mounted screen-out or the left/right sides read swapped.",
                checked = settings.invertSign,
                onCheckedChange = { value -> onChange { it.copy(invertSign = value) } }
            )

            SectionTitle("Sensor")
            Text(
                "Smoothing  ${(settings.smoothing * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyLarge
            )
            Slider(
                value = settings.smoothing,
                onValueChange = { value -> onChange { it.copy(smoothing = value) } },
                valueRange = 0f..0.95f,
                onValueChangeFinished = {}
            )
            Text(
                "Higher smoothing ignores engine vibration better but responds " +
                    "a little slower. 70–80% suits most bikes.",
                style = MaterialTheme.typography.bodySmall,
                color = ToiTextDim
            )

            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "Auto zero on start",
                subtitle = "Sets the current angle as 0° whenever the app opens.",
                checked = settings.autoZero,
                onCheckedChange = { value -> onChange { it.copy(autoZero = value) } }
            )
            SwitchRow(
                title = "Keep screen on",
                subtitle = "Stops the display sleeping while Toi is open.",
                checked = settings.keepScreenOn,
                onCheckedChange = { value -> onChange { it.copy(keepScreenOn = value) } }
            )

            Spacer(Modifier.height(12.dp))
            Text(
                if (fused) {
                    "Sensor: rotation vector (gyroscope + accelerometer fusion). " +
                        "Absolute angle, no drift."
                } else {
                    "Sensor: accelerometer only (this device has no rotation vector). " +
                        "The angle is still absolute but reacts slower."
                },
                fontSize = 11.sp,
                color = ToiTextDim
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(18.dp))
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        letterSpacing = 1.4.sp,
        color = ToiTextDim,
        style = MaterialTheme.typography.labelMedium
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ToiTextDim)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
