package ir.barforooshi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// Palette sampled from the supplied visual reference: soft grey, near-black and deep crimson.
private val BarforooshiColors = lightColorScheme(
    primary = Color(0xFFA01020),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4DADD),
    onPrimaryContainer = Color(0xFF510811),
    secondary = Color(0xFFE88791),
    onSecondary = Color(0xFF241014),
    secondaryContainer = Color(0xFFF9E3E5),
    onSecondaryContainer = Color(0xFF51151D),
    tertiary = Color(0xFFF2A72F),
    onTertiary = Color(0xFF241700),
    background = Color(0xFFF0F0F0),
    onBackground = Color(0xFF101010),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF101010),
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF626262),
    outline = Color(0xFFC8C8C8),
    error = Color(0xFFB3261E)
)

private val BarforooshiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BarforooshiColors, shapes = BarforooshiShapes, content = content)
}
