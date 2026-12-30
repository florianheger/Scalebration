package app.scalebration

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/** Petrol, with copper for everything about the weight. */
private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5A55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E9E6),
    onPrimaryContainer = Color(0xFF073F3B),
    inversePrimary = Color(0xFF84D5CB),
    secondary = Color(0xFF0B5A55),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E9E6),
    onSecondaryContainer = Color(0xFF073F3B),
    tertiary = Color(0xFFB4470A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCB),
    onTertiaryContainer = Color(0xFF5C2000),
    background = Color(0xFFF3F6F5),
    onBackground = Color(0xFF13201E),
    surface = Color(0xFFF3F6F5),
    onSurface = Color(0xFF13201E),
    surfaceVariant = Color(0xFFE6ECEA),
    onSurfaceVariant = Color(0xFF51615E),
    surfaceTint = Color(0xFF0B5A55),
    inverseSurface = Color(0xFF283533),
    inverseOnSurface = Color(0xFFEAF1EF),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFD6DDDB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE6ECEA),
    surfaceContainerHighest = Color(0xFFE6ECEA),
    outline = Color(0xFF74827F),
    outlineVariant = Color(0xFFD3DCDA),
    error = Color(0xFFA8251B),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF6B0F09),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF84D5CB),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF00504B),
    onPrimaryContainer = Color(0xFFB5F0E8),
    inversePrimary = Color(0xFF0B5A55),
    secondary = Color(0xFF84D5CB),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF00504B),
    onSecondaryContainer = Color(0xFFB5F0E8),
    tertiary = Color(0xFFFFB68F),
    onTertiary = Color(0xFF552000),
    tertiaryContainer = Color(0xFF743000),
    onTertiaryContainer = Color(0xFFFFDBCB),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF28312F),
    onSurfaceVariant = Color(0xFFB4C2BE),
    surfaceTint = Color(0xFF84D5CB),
    inverseSurface = Color(0xFFDDE4E1),
    inverseOnSurface = Color(0xFF283533),
    surfaceBright = Color(0xFF343B39),
    surfaceDim = Color(0xFF0E1513),
    surfaceContainerLowest = Color(0xFF090F0E),
    surfaceContainerLow = Color(0xFF151D1B),
    surfaceContainer = Color(0xFF19211F),
    surfaceContainerHigh = Color(0xFF28312F),
    surfaceContainerHighest = Color(0xFF323B39),
    outline = Color(0xFF8A9895),
    outlineVariant = Color(0xFF3F4946),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Bolder than Material's own, which hardly differs from normal text at these sizes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val AppTypography = Typography().run {
    copy(
        displayLargeEmphasized = displayLargeEmphasized.copy(fontWeight = FontWeight.Bold),
        headlineLargeEmphasized = headlineLargeEmphasized.copy(fontWeight = FontWeight.Bold),
        headlineMediumEmphasized = headlineMediumEmphasized.copy(fontWeight = FontWeight.Bold),
        headlineSmallEmphasized = headlineSmallEmphasized.copy(fontWeight = FontWeight.Bold),
        titleLargeEmphasized = titleLargeEmphasized.copy(fontWeight = FontWeight.Bold),
    )
}

/** The flow rate in the diagram; Material has no role for a fourth colour. */
val FlowColor: Color
    @Composable get() = if (isSystemInDarkTheme()) Color(0xFF9DBEFF) else Color(0xFF2563C9)

/** Light or dark, as set on the phone. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScalebrationTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
        content = content,
    )
}
