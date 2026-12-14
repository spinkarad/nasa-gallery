package app.nasagallery.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NasaGalleryColors = darkColorScheme(
    primary = Color(0xFFB6A1FF),
    onPrimary = Color(0xFF23164D),
    primaryContainer = Color(0xFF392B61),
    onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = Color(0xFFAEB7C6),
    onSecondary = Color(0xFF19202B),
    tertiary = Color(0xFF80D9E7),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF141820),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF232A36),
    onSurfaceVariant = Color(0xFFAEB7C6),
    surfaceDim = Color(0xFF0B0D12),
    surfaceBright = Color(0xFF303742),
    surfaceContainerLowest = Color(0xFF080B10),
    surfaceContainerLow = Color(0xFF10141B),
    surfaceContainer = Color(0xFF181D26),
    surfaceContainerHigh = Color(0xFF202632),
    surfaceContainerHighest = Color(0xFF2A303C),
    outline = Color(0xFF7C8798),
    outlineVariant = Color(0xFF343C49),
)

@Composable
fun NasaGalleryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NasaGalleryColors, content = content)
}
