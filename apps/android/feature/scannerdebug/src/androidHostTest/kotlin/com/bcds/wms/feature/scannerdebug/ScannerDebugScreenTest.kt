package com.bcds.wms.feature.scannerdebug

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.bcds.wms.scanner.ScannerKind
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScannerDebugScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val submitted = mutableListOf<String>()
    private val readingChanges = mutableListOf<Boolean>()
    private var placedTags = false

    private fun show(state: ScannerDebugUiState) {
        compose.setContent {
            BcdsTheme {
                ScannerDebugScreen(
                    state = state,
                    onBack = {},
                    onPlaceDemoTags = { placedTags = true },
                    onRemoveTags = {},
                    onReadingChange = { readingChanges += it },
                    onScanDemoBarcode = {},
                    onSubmitText = { submitted += it },
                    onClear = {},
                )
            }
        }
    }

    @Test
    fun `shows counts and the scan log`() {
        show(
            ScannerDebugUiState(
                scannerKind = ScannerKind.MOCK,
                log = listOf(ScanEvent.of("9300601000017", ScanType.BARCODE)),
                uniqueTags = 5,
                rawReads = 50,
            ),
        )

        compose.onNodeWithTag(RFID_COUNTS_TAG).assertTextEquals("Unique tags: 5   Raw reads: 50")
        // The log is below the controls in a lazy list; scroll it into existence.
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("9300601000017"))
        compose.onNodeWithText("9300601000017").assertExists()
    }

    @Test
    fun `typed code is submitted with Save`() {
        show(ScannerDebugUiState(scannerKind = ScannerKind.MOCK))

        compose.onNodeWithText("Product code").performTextInput("SKU-00042")
        compose.onNodeWithText("Save").performClick()

        assertThat(submitted).containsExactly("SKU-00042")
    }

    @Test
    fun `place demo tags button calls back`() {
        show(ScannerDebugUiState(scannerKind = ScannerKind.MOCK))
        compose.onNodeWithText("Place demo tags").performClick()
        assertThat(placedTags).isTrue()
    }

    @Test
    fun `screen readers can toggle reading without holding`() {
        show(ScannerDebugUiState(scannerKind = ScannerKind.MOCK))

        compose.onNodeWithContentDescription("Hold to read RFID tags")
            .performSemanticsAction(SemanticsActions.OnClick)

        assertThat(readingChanges).containsExactly(true)
    }

    @Test
    fun `real scanners hide the simulation controls`() {
        show(ScannerDebugUiState(scannerKind = ScannerKind.ZEBRA))

        compose.onNodeWithText("Place demo tags").assertDoesNotExist()
        compose.onNodeWithText("Using the zebra scanner. Scan with the device hardware.").assertExists()
    }
}
