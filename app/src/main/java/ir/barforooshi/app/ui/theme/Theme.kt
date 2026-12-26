package ir.barforooshi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BarforooshiColors = lightColorScheme(
    primary = Color(0xFF176B5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8EEE7),
    onPrimaryContainer = Color(0xFF073B32),
    secondary = Color(0xFFB7791F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE9C2),
    onSecondaryContainer = Color(0xFF4A2D00),
    background = Color(0xFFF5F7F6),
    onBackground = Color(0xFF172321),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172321),
    surfaceVariant = Color(0xFFE8EFEC),
    onSurfaceVariant = Color(0xFF52625D),
    outline = Color(0xFFB8C7C1)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BarforooshiColors,
        content = content
    )
}
