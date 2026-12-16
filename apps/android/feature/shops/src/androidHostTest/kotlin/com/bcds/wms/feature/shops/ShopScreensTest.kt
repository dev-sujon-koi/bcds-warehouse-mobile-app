package com.bcds.wms.feature.shops

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bcds.wms.core.common.ExportResult
import com.bcds.wms.core.common.FileExporter
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShopScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val thursday = Day.of(2026, 12, 10)
    private val repository = WarehouseRepository(today = { thursday }, initial = testWarehouse(thursday))

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))
    }

    @Test
    fun `shops screen shows the warehouse overview and every shop`() {
        var opened: String? = null
        compose.setContent {
            BcdsTheme { ShopsRoute(repository, onBack = {}, onOpenShop = { opened = it }, onOpenReports = {}) }
        }

        compose.onNodeWithText("Warehouse overview").assertExists()
        compose.onNodeWithText("5 shops in the warehouse").assertExists()
        compose.onNodeWithText("Orders done: 2 today · 12 this week · 5 open").assertExists()
        listOf("Northside Apparel", "Harbour Homewares", "City Sports", "Corner Pantry", "Metro Stationery").forEach {
            scrollTo(it)
            compose.onNodeWithText(it).assertExists()
        }

        compose.onNodeWithText("Metro Stationery").performClick()
        assertThat(opened).isEqualTo("metro")
    }

    @Test
    fun `shop details show its products, and plus Scan counts one`() {
        compose.setContent { BcdsTheme { ShopDetailRoute(repository, "northside", onBack = {}) } }

        compose.onNodeWithText("Northside Apparel").assertExists()
        scrollTo("Denim jacket, medium")
        compose.onNodeWithText("Expected 12 · scanned 0 · left 12").assertExists()

        compose.onNodeWithContentDescription("Scan one Denim jacket, medium").performClick()
        compose.onNodeWithText("Expected 12 · scanned 1 · left 11").assertExists()
    }

    @Test
    fun `typing a barcode counts it and says so`() {
        val jacket = repository.state.value.products.single { it.sku == "JKT-DEN-M" }
        compose.setContent { BcdsTheme { ShopDetailRoute(repository, "northside", onBack = {}) } }

        compose.onNodeWithText("Barcode, SKU or tag").performTextInput(jacket.barcode)
        compose.onNodeWithText("Add").performClick()

        compose.onNodeWithText("Counted Denim jacket, medium: 1 of 12").assertExists()
    }

    @Test
    fun `hardware scans count against the open shop`() {
        val scans = MutableSharedFlow<ScanEvent>(extraBufferCapacity = 4)
        val mug = repository.state.value.products.single { it.sku == "MUG-WHT" }
        compose.setContent { BcdsTheme { ShopDetailRoute(repository, "northside", onBack = {}, scans = scans) } }
        compose.waitForIdle()

        scans.tryEmit(ScanEvent.of(mug.barcode, ScanType.BARCODE))
        compose.waitForIdle()

        compose.onNodeWithText("White mug 350ml belongs to Harbour Homewares. Not counted here.").assertExists()
    }

    @Test
    fun `marking an order done moves it into this week's count`() {
        compose.setContent { BcdsTheme { ShopDetailRoute(repository, "harbour", onBack = {}) } }

        scrollTo("ORDERS")
        compose.onNodeWithText("2 done this week · 2 open").assertExists()
        scrollTo("Mark done")
        compose.onAllNodesWithText("Mark done").onFirst().performClick()
        scrollTo("ORDERS")
        compose.onNodeWithText("3 done this week · 1 open").assertExists()
    }

    @Test
    fun `summary report shows orders day by day and every shop`() {
        compose.setContent { BcdsTheme { ReportsRoute(repository, onBack = {}) } }

        compose.onNodeWithText("Week Mon 7 Dec – Sun 13 Dec").assertExists()
        scrollTo("Orders done this week")
        compose.onNodeWithContentDescription("Wed 9 Dec: 4 orders done").assertExists()
        compose.onNodeWithContentDescription("Thu 10 Dec (today): 2 orders done").assertExists()
        compose.onNodeWithContentDescription("Fri 11 Dec: not yet").assertExists()
        scrollTo("All shops")
        compose.onNodeWithText("Total").assertExists()
        compose.onNodeWithText("371/543").assertExists()
    }

    @Test
    fun `products tab lists each shop's products`() {
        compose.setContent { BcdsTheme { ReportsRoute(repository, onBack = {}) } }

        compose.onNodeWithText("Products by shop").performClick()
        scrollTo("LBL-50 · Shelf label roll")
        compose.onNodeWithText("LBL-50 · Shelf label roll").assertExists()
        compose.onNodeWithText("Bin E-18 · expected 6 · scanned 0 · left 6").assertExists()
    }

    @Test
    fun `last week's orders can be shown`() {
        compose.setContent { BcdsTheme { ReportsRoute(repository, onBack = {}) } }

        scrollTo("Last week")
        compose.onNodeWithText("Last week").performClick()
        scrollTo("Orders done last week")
        compose.onNodeWithContentDescription("Fri 4 Dec: 5 orders done").assertExists()
    }

    @Test
    fun `export hands a PDF of the open report to the device`() {
        val exported = mutableListOf<String>()
        val exporter = FileExporter { name, bytes ->
            exported += name
            assertThat(bytes.size).isGreaterThan(1_000)
            ExportResult("Saved $name", success = true)
        }
        compose.setContent { BcdsTheme { ReportsRoute(repository, onBack = {}, exporter = exporter) } }

        scrollTo("Export as PDF")
        compose.onNodeWithText("Export as PDF").performClick()
        // The PDF is built off the main thread.
        compose.waitUntil(10_000) { exported.size == 1 }
        compose.onNodeWithText("Saved BCDS_Summary_Report_2026-12-10.pdf").assertExists()

        compose.onNodeWithText("Products by shop").performClick()
        scrollTo("Export as PDF")
        compose.onNodeWithText("Export as PDF").performClick()
        compose.waitUntil(10_000) { exported.size == 2 }
        assertThat(exported.last()).isEqualTo("BCDS_Product_Report_2026-12-10.pdf")
    }
}
