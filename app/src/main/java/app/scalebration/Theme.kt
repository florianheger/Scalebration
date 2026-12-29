package app.scalebration

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Petrol = Color(0xFF0B5A55)
private val PetrolDark = Color(0xFF073F3B)
private val PetrolLight = Color(0xFFD5E9E6)
private val Ink = Color(0xFF13201E)
private val InkMuted = Color(0xFF51615E)
private val Ground = Color(0xFFF3F6F5)
private val GroundRaised = Color(0xFFE6ECEA)
private val Copper = Color(0xFFB4470A)

private val Colors = lightColorScheme(
    primary = Petrol,
    onPrimary = Color.White,
    primaryContainer = PetrolLight,
    onPrimaryContainer = PetrolDark,
    secondary = Petrol,
    onSecondary = Color.White,
    secondaryContainer = PetrolLight,
    onSecondaryContainer = PetrolDark,
    tertiary = Copper,
    onTertiary = Color.White,
    background = Ground,
    onBackground = Ink,
    surface = Ground,
    onSurface = Ink,
    surfaceVariant = GroundRaised,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = GroundRaised,
    surfaceContainerHighest = GroundRaised,
    outline = Color(0xFF74827F),
    outlineVariant = Color(0xFFD3DCDA),
    error = Color(0xFFA8251B),
)

/** The app's colours; there is no dark version yet. */
@Composable
fun ScalebrationTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
