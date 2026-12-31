package app.toi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ToiBackground = Color(0xFF0D1114)
val ToiSurface = Color(0xFF151B20)
val ToiSurfaceHigh = Color(0xFF1E262D)
val ToiOrange = Color(0xFFFF6B3D)
val ToiGreen = Color(0xFF4CD97B)
val ToiAmber = Color(0xFFFFC24B)
val ToiRed = Color(0xFFFF5252)
val ToiText = Color(0xFFE6EDF3)
val ToiTextDim = Color(0xFF9FB0BD)

private val ToiColorScheme = darkColorScheme(
    primary = ToiOrange,
    onPrimary = Color(0xFF1A0E07),
    secondary = Color(0xFF7CD6C7),
    onSecondary = Color(0xFF06201C),
    background = ToiBackground,
    onBackground = ToiText,
    surface = ToiSurface,
    onSurface = ToiText,
    surfaceVariant = ToiSurfaceHigh,
    onSurfaceVariant = ToiTextDim,
    outline = Color(0xFF2E3A44),
    error = ToiRed,
    onError = Color(0xFF2B0606)
)

@Composable
fun ToiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ToiColorScheme,
        typography = Typography(),
        content = content
    )
}
