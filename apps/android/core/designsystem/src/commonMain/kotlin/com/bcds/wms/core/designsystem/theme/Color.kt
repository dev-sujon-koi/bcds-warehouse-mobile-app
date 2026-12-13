package com.bcds.wms.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Brand and status colours.
 *
 * The primary blue is a stand-in until the Phase 1 Figma styles are
 * available; change it here and every screen follows.
 */
object BcdsColors {
    val PrimaryBlue = Color(0xFF1565C0)
    val PrimaryBlueDark = Color(0xFF0D47A1)

    val Under = Color(0xFFC62828)
    val Match = Color(0xFF2E7D32)
    val Over = Color(0xFF6A1B9A)

    // Darker variants for the high-contrast theme (large margin over WCAG AA on white).
    val UnderHighContrast = Color(0xFF8E0000)
    val MatchHighContrast = Color(0xFF003300)
    val OverHighContrast = Color(0xFF38006B)
}
