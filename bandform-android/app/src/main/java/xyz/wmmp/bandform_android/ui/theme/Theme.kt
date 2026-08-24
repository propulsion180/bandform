package xyz.wmmp.bandform_android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Success/warning have no Material 3 role, so they ride alongside via a
// CompositionLocal (used by request-status / badge accents).
data class BandformExtraColors(
    val success: Color,
    val successMuted: Color,
    val warning: Color,
    val warningMuted: Color,
)

private val LocalExtraColors = staticCompositionLocalOf {
    BandformExtraColors(Dark_Success, Dark_SuccessMuted, Dark_Warning, Dark_WarningMuted)
}

object BandformTheme {
    val extraColors: BandformExtraColors
        @Composable get() = LocalExtraColors.current
}

private val DarkColors = darkColorScheme(
    primary = Dark_Accent,
    onPrimary = Dark_AccentContrast,
    primaryContainer = Dark_AccentMuted,
    onPrimaryContainer = Dark_Text,
    secondary = Dark_Accent2,
    onSecondary = Dark_Accent2Contrast,
    secondaryContainer = Dark_Accent2Muted,
    onSecondaryContainer = Dark_Text,
    tertiary = Dark_Accent2,
    onTertiary = Dark_Accent2Contrast,
    background = Dark_Bg,
    onBackground = Dark_Text,
    surface = Dark_Surface,
    onSurface = Dark_Text,
    surfaceVariant = Dark_SurfaceAlt,
    onSurfaceVariant = Dark_TextMuted,
    surfaceContainerLowest = Dark_Bg,
    surfaceContainerLow = Dark_Surface,
    surfaceContainer = Dark_Surface,
    surfaceContainerHigh = Dark_SurfaceAlt,
    surfaceContainerHighest = Dark_SurfaceAlt,
    outline = Dark_Border,
    outlineVariant = Dark_Border,
    error = Dark_Danger,
    onError = Dark_Bg,
    errorContainer = Dark_DangerMuted,
    onErrorContainer = Dark_Text,
    inverseSurface = Light_SurfaceAlt,
    inverseOnSurface = Light_Text,
    inversePrimary = Light_Accent,
    scrim = Color.Black,
)

private val LightColors = lightColorScheme(
    primary = Light_Accent,
    onPrimary = Light_AccentContrast,
    primaryContainer = Light_AccentMuted,
    onPrimaryContainer = Light_Text,
    secondary = Light_Accent2,
    onSecondary = Light_Accent2Contrast,
    secondaryContainer = Light_Accent2Muted,
    onSecondaryContainer = Light_Text,
    tertiary = Light_Accent2,
    onTertiary = Light_Accent2Contrast,
    background = Light_Bg,
    onBackground = Light_Text,
    surface = Light_Surface,
    onSurface = Light_Text,
    surfaceVariant = Light_SurfaceAlt,
    onSurfaceVariant = Light_TextMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Light_Surface,
    surfaceContainer = Light_Surface,
    surfaceContainerHigh = Light_SurfaceAlt,
    surfaceContainerHighest = Light_SurfaceAlt,
    outline = Light_Border,
    outlineVariant = Light_Border,
    error = Light_Danger,
    onError = Light_AccentContrast,
    errorContainer = Light_DangerMuted,
    onErrorContainer = Light_Text,
    inverseSurface = Dark_SurfaceAlt,
    inverseOnSurface = Dark_Text,
    inversePrimary = Dark_Accent,
    scrim = Color.Black,
)

@Composable
fun BandformandroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extraColors = if (darkTheme) {
        BandformExtraColors(Dark_Success, Dark_SuccessMuted, Dark_Warning, Dark_WarningMuted)
    } else {
        BandformExtraColors(Light_Success, Light_SuccessMuted, Light_Warning, Light_WarningMuted)
    }

    CompositionLocalProvider(LocalExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BandformTypography,
            shapes = BandformShapes,
            content = content,
        )
    }
}
