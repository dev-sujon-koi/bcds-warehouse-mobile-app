package com.bcds.wms.navigation

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.AppGraph
import com.bcds.wms.core.common.AppConfig
import com.bcds.wms.core.data.settings.InMemorySettingsStore
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.TimeSource

@RunWith(AndroidJUnit4::class)
class BcdsNavHostTest {

    @get:Rule
    val compose = createComposeRule()

    private val graph = AppGraph(AppConfig(), InMemorySettingsStore(), TimeSource.Monotonic, showDebugTools = false)

    @Test
    fun `app starts on Home`() {
        compose.setContent { BcdsTheme { BcdsNavHost(graph, showDebugTools = false) } }

        compose.onNodeWithText("BCDS WMS").assertExists()
        compose.onNodeWithText("Inbound").assertExists()
    }

    @Test
    fun `release builds hide the scanner test panel`() {
        compose.setContent { BcdsTheme { BcdsNavHost(graph, showDebugTools = false) } }

        compose.onNodeWithText("Scanner test panel").assertDoesNotExist()
    }

    @Test
    fun `debug builds show the scanner test panel`() {
        compose.setContent { BcdsTheme { BcdsNavHost(graph, showDebugTools = true) } }
        // The Home grid is lazy: tiles below the fold exist only once scrolled to.
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Scanner test panel"))

        compose.onNodeWithText("Scanner test panel").assertExists()
    }
}
