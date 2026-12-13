package com.bcds.wms.feature.scannerdebug

import com.bcds.wms.scanner.ScanType
import com.bcds.wms.scanner.mock.MockScannerService
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerDebugViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(): Pair<ScannerDebugViewModel, MockScannerService> {
        val scanner = MockScannerService(backgroundScope)
        val viewModel = ScannerDebugViewModel(scanner)
        runCurrent() // start collecting scans
        return viewModel to scanner
    }

    @Test
    fun `holding the trigger counts each RFID tag once`() = runTest(dispatcher) {
        val (viewModel, scanner) = newViewModel()
        viewModel.placeDemoTags()
        assertThat(viewModel.uiState.value.tagsInRange).isEqualTo(5)

        viewModel.setReading(true)
        runCurrent()
        assertThat(scanner.isRfidRunning).isTrue()
        advanceTimeBy(510) // 10 read cycles of 5 tags = 50 raw reads
        viewModel.setReading(false)
        runCurrent()

        val state = viewModel.uiState.value
        assertThat(scanner.isRfidRunning).isFalse()
        assertThat(state.reading).isFalse()
        assertThat(state.uniqueTags).isEqualTo(5)
        assertThat(state.rawReads).isEqualTo(50)
        assertThat(state.log.count { it.type == ScanType.RFID }).isEqualTo(5)
    }

    @Test
    fun `barcode and text scans appear in the log, newest first`() = runTest(dispatcher) {
        val (viewModel, _) = newViewModel()

        viewModel.scanDemoBarcode()
        runCurrent()
        viewModel.submitText("SKU-00042")
        runCurrent()

        val log = viewModel.uiState.value.log
        assertThat(log.map { it.type to it.code }).containsExactly(
            ScanType.TEXT to "SKU-00042",
            ScanType.BARCODE to ScannerDebugViewModel.DEMO_BARCODE,
        ).inOrder()
    }

    @Test
    fun `clear empties the log and counts`() = runTest(dispatcher) {
        val (viewModel, scanner) = newViewModel()
        scanner.emitRfid("E1")
        runCurrent()
        advanceTimeBy(250)

        viewModel.clear()

        val state = viewModel.uiState.value
        assertThat(state.log).isEmpty()
        assertThat(state.uniqueTags).isEqualTo(0)
    }

    @Test
    fun `mock scanner enables simulation controls`() = runTest(dispatcher) {
        val (viewModel, _) = newViewModel()
        assertThat(viewModel.uiState.value.canSimulate).isTrue()
    }
}
