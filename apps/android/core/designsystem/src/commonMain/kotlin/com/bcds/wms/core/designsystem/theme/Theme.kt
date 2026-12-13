package com.bcds.wms.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Smallest touch target allowed on any control. */
val MinTouchTarget = 48.dp

private val StandardColors: ColorScheme = lightColorScheme(
    primary = BcdsColors.Navy,
    onPrimary = Color.White,
    primaryContainer = BcdsColors.NavyLight,
    onPrimaryContainer = BcdsColors.NavyDark,
    secondary = BcdsColors.Steel,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EAF2),
    onSecondaryContainer = BcdsColors.NavyDark,
    tertiary = Color(0xFF0F6E6E),
    onTertiary = Color.White,
    background = BcdsColors.Background,
    onBackground = BcdsColors.TextPrimary,
    surface = BcdsColors.Surface,
    onSurface = BcdsColors.TextPrimary,
    surfaceVariant = Color(0xFFEDF1F5),
    onSurfaceVariant = BcdsColors.TextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = BcdsColors.SurfaceMuted,
    surfaceContainer = Color(0xFFF1F4F7),
    surfaceContainerHigh = Color(0xFFEBEFF3),
    surfaceContainerHighest = Color(0xFFE5EAEF),
    outline = BcdsColors.BorderStrong,
    outlineVariant = BcdsColors.Border,
    error = BcdsColors.Under,
    errorContainer = BcdsColors.UnderTint,
    onErrorContainer = Color(0xFF5F120D),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9FC1E6),
    onPrimary = Color(0xFF0A2240),
    primaryContainer = Color(0xFF1D4470),
    onPrimaryContainer = Color(0xFFDCE6F2),
    secondary = Color(0xFFAFC3D8),
    onSecondary = Color(0xFF102033),
    secondaryContainer = Color(0xFF2A3A4C),
    onSecondaryContainer = Color(0xFFDCE6F2),
    background = Color(0xFF0E151D),
    onBackground = Color(0xFFE6ECF2),
    surface = Color(0xFF151E28),
    onSurface = Color(0xFFE6ECF2),
    surfaceVariant = Color(0xFF223040),
    onSurfaceVariant = Color(0xFFB3C1CF),
    surfaceContainerLowest = Color(0xFF0B1118),
    surfaceContainerLow = Color(0xFF131C25),
    surfaceContainer = Color(0xFF18222D),
    surfaceContainerHigh = Color(0xFF1E2935),
    surfaceContainerHighest = Color(0xFF25313E),
    outline = Color(0xFF51606F),
    outlineVariant = Color(0xFF2E3B49),
    error = Color(0xFFFF8A80),
)

private val HighContrastColors: ColorScheme = lightColorScheme(
    primary = BcdsColors.NavyDark,
    onPrimary = Color.White,
    primaryContainer = BcdsColors.NavyDark,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF1F1F1F),
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF1F1F1F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF5F5F5),
    surfaceContainerHighest = Color(0xFFF0F0F0),
    outline = Color.Black,
    outlineVariant = Color(0xFF3A3A3A),
    error = BcdsColors.UnderHighContrast,
)

private val BaseTypography = Typography()

/** Restrained, business-style type: semi-bold titles, steady body text. */
private val BcdsTypography = Typography(
    headlineMedium = BaseTypography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = BaseTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseTypography.bodyLarge,
    bodyMedium = BaseTypography.bodyMedium,
    bodySmall = BaseTypography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    labelMedium = BaseTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
)

private val BcdsShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp),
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
            typography = BcdsTypography,
            shapes = BcdsShapes,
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
