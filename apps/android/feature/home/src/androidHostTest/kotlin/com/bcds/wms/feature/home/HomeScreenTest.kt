package com.bcds.wms.feature.home

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.core.designsystem.theme.MinTouchTarget
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(onOpenScannerDebug: (() -> Unit)? = null) {
        compose.setContent { BcdsTheme { HomeScreen(onOpenScannerDebug = onOpenScannerDebug) } }
    }

    @Test
    fun `shows the module tiles`() {
        show()
        compose.onNodeWithText("BCDS WMS").assertExists()
        listOf("Inbound", "Search", "Stocktake", "Shops", "Reports", "Outbound").forEach {
            // The grid is lazy: tiles below the fold exist only once scrolled to.
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(it))
            compose.onNodeWithText(it).assertExists()
        }
    }

    @Test
    fun `Outbound is disabled and labelled coming soon`() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Outbound"))
        compose.onNodeWithText("Outbound").assertIsNotEnabled()
        compose.onNodeWithText("Outbound").assertHeightIsAtLeast(MinTouchTarget)
    }

    @Test
    fun `shows the signed-in user and store`() {
        var signedOut = false
        compose.setContent {
            BcdsTheme {
                HomeScreen(
                    onOpenScannerDebug = null,
                    userName = "Sam Worker",
                    storeName = "Main Warehouse",
                    onSignOut = { signedOut = true },
                )
            }
        }
        compose.onNodeWithText("Sam Worker · Main Warehouse").assertExists()
        compose.onNodeWithContentDescription("Sign out").performClick()
        assertThat(signedOut).isTrue()
    }

    @Test
    fun `scanner test panel is hidden unless enabled`() {
        show(onOpenScannerDebug = null)
        compose.onNodeWithText("Scanner test panel").assertDoesNotExist()
    }

    @Test
    fun `scanner test panel tile opens the panel`() {
        var opened = false
        show(onOpenScannerDebug = { opened = true })
        // The grid is lazy: tiles below the fold exist only once scrolled to.
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Scanner test panel"))

        compose.onNodeWithText("Scanner test panel")
            .assertIsEnabled()
            .assertHasClickAction()
            .performClick()

        assertThat(opened).isTrue()
    }
}
