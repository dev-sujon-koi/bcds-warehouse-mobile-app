package com.bcds.wms.core.designsystem

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.core.designsystem.component.VarianceBadge
import com.bcds.wms.core.designsystem.theme.BcdsColors
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.core.designsystem.theme.MinTouchTarget
import com.bcds.wms.core.designsystem.theme.StatusColors
import com.bcds.wms.core.model.VarianceStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VarianceBadgeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `badge is announced with its status label`() {
        compose.setContent { BcdsTheme { VarianceBadge(VarianceStatus.OVER) } }

        compose.onNodeWithContentDescription("Status: Over").assertExists()
    }

    @Test
    fun `compact badge keeps the spoken label`() {
        compose.setContent { BcdsTheme { VarianceBadge(VarianceStatus.UNDER, compact = true) } }

        compose.onNodeWithContentDescription("Status: Under").assertExists()
    }

    @Test
    fun `buttons meet the 48 dp touch target in high contrast`() {
        compose.setContent {
            BcdsTheme(highContrast = true) { Button(onClick = {}) { Text("OK") } }
        }

        compose.onNodeWithText("OK", useUnmergedTree = false)
            .assertHeightIsAtLeast(MinTouchTarget)
            .assertWidthIsAtLeast(MinTouchTarget)
    }

    @Test
    fun `status colours are red, green and purple, darker in high contrast`() {
        assertThat(StatusColors.Standard.forStatus(VarianceStatus.UNDER)).isEqualTo(BcdsColors.Under)
        assertThat(StatusColors.Standard.forStatus(VarianceStatus.MATCH)).isEqualTo(BcdsColors.Match)
        assertThat(StatusColors.Standard.forStatus(VarianceStatus.OVER)).isEqualTo(BcdsColors.Over)
        assertThat(StatusColors.HighContrast.under).isEqualTo(BcdsColors.UnderHighContrast)
    }
}
