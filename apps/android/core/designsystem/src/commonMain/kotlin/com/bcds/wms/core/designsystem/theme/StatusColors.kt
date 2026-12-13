package com.bcds.wms.core.designsystem.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.bcds.wms.core.model.VarianceStatus

/** Colours for under / match / over, read through [BcdsTheme.statusColors]. */
@Immutable
data class StatusColors(
    val under: Color,
    val match: Color,
    val over: Color,
) {
    fun forStatus(status: VarianceStatus): Color = when (status) {
        VarianceStatus.UNDER -> under
        VarianceStatus.MATCH -> match
        VarianceStatus.OVER -> over
    }

    companion object {
        val Standard = StatusColors(BcdsColors.Under, BcdsColors.Match, BcdsColors.Over)
        val HighContrast = StatusColors(
            BcdsColors.UnderHighContrast,
            BcdsColors.MatchHighContrast,
            BcdsColors.OverHighContrast,
        )
    }
}

/** Icon shown next to each status, so colour is never the only signal. */
val VarianceStatus.icon: ImageVector
    get() = when (this) {
        VarianceStatus.UNDER -> Icons.Filled.ArrowDropDown
        VarianceStatus.MATCH -> Icons.Filled.Check
        VarianceStatus.OVER -> Icons.Filled.ArrowDropUp
    }

internal val LocalStatusColors = staticCompositionLocalOf { StatusColors.Standard }
