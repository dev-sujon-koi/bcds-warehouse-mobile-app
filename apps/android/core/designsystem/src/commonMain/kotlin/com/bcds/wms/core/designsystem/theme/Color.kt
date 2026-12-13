package com.bcds.wms.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Brand, neutral and status colours: a formal navy-and-slate palette.
 * Change a value here and every screen follows.
 */
object BcdsColors {
    // Brand
    val Navy = Color(0xFF12355B)
    val NavyDark = Color(0xFF0A2240)
    val NavyLight = Color(0xFFDCE6F2)
    val Steel = Color(0xFF3E6A96)

    // Kept for code that still names the old primary.
    val PrimaryBlue = Navy
    val PrimaryBlueDark = NavyDark

    // Neutrals (slate)
    val Background = Color(0xFFF3F5F8)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFF7F9FB)
    val Border = Color(0xFFDDE3EA)
    val BorderStrong = Color(0xFFC3CCD6)
    val TextPrimary = Color(0xFF15202B)
    val TextSecondary = Color(0xFF56636F)

    // Status
    val Under = Color(0xFFB3261E)
    val Match = Color(0xFF1E6B3A)
    val Over = Color(0xFF5B2A86)
    val Warning = Color(0xFF8A5300)

    // Tinted backgrounds for status pills.
    val UnderTint = Color(0xFFFBE9E7)
    val MatchTint = Color(0xFFE6F2EA)
    val OverTint = Color(0xFFF0E8F7)
    val WarningTint = Color(0xFFFFF3DC)
    val InfoTint = Color(0xFFE5EDF6)

    // Darker variants for the high-contrast theme (large margin over WCAG AA on white).
    val UnderHighContrast = Color(0xFF8E0000)
    val MatchHighContrast = Color(0xFF003300)
    val OverHighContrast = Color(0xFF38006B)
}
