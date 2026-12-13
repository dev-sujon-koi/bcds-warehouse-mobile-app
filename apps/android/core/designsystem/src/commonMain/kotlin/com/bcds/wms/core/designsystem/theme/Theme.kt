package com.bcds.wms.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Smallest touch target allowed on any control. */
val MinTouchTarget = 48.dp

private val StandardColors: ColorScheme = lightColorScheme(
    primary = BcdsColors.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF545F71),
    onSecondary = Color.White,
    error = BcdsColors.Under,
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF0D47A1),
    primaryContainer = Color(0xFF1565C0),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFB0BEC5),
    onSecondary = Color(0xFF102033),
    background = Color(0xFF101820),
    onBackground = Color(0xFFE8EEF6),
    surface = Color(0xFF18222E),
    onSurface = Color(0xFFE8EEF6),
    surfaceVariant = Color(0xFF243140),
    onSurfaceVariant = Color(0xFFB7C5D6),
    error = Color(0xFFFF8A80),
)

private val HighContrastColors: ColorScheme = lightColorScheme(
    primary = BcdsColors.PrimaryBlueDark,
    onPrimary = Color.White,
    primaryContainer = BcdsColors.PrimaryBlueDark,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF1F1F1F),
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    onSurfaceVariant = Color(0xFF1F1F1F),
    outline = Color.Black,
    error = BcdsColors.UnderHighContrast,
)

/**
 * App theme for every screen. [highContrast] switches to darker colours and
 * stronger outlines (Settings toggle). Text follows the system font scale.
 */
@Composable
fun BcdsTheme(
    darkTheme: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val statusColors = if (highContrast) StatusColors.HighContrast else StatusColors.Standard
    val colors = when {
        highContrast -> HighContrastColors
        darkTheme -> DarkColors
        else -> StandardColors
    }
    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colors,
            content = content,
        )
    }
}

/** Accessors for BCDS-specific theme values. */
object BcdsTheme {
    val statusColors: StatusColors
        @Composable @ReadOnlyComposable
        get() = LocalStatusColors.current
}
