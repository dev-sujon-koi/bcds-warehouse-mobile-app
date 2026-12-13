package com.bcds.wms.feature.scannerdebug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bcds.wms.scanner.RfidTagAggregator
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.bcds.wms.scanner.ScannerKind
import com.bcds.wms.scanner.ScannerService
import com.bcds.wms.scanner.mock.MockScannerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the scanner test panel shows. */
data class ScannerDebugUiState(
    val scannerKind: ScannerKind,
    val log: List<ScanEvent> = emptyList(),
    val uniqueTags: Int = 0,
    val rawReads: Int = 0,
    val tagsInRange: Int = 0,
    val reading: Boolean = false,
) {
    /** Simulation controls only work with the mock scanner. */
    val canSimulate: Boolean get() = scannerKind == ScannerKind.MOCK
}

/**
 * Drives the scanner test panel: shows raw scans, the de-duplicated RFID tag
 * count and, when the mock scanner is active, lets you simulate hardware.
 */
class ScannerDebugViewModel(
    private val scanner: ScannerService,
) : ViewModel() {

    private val aggregator = RfidTagAggregator(viewModelScope)
    private val mock: MockScannerService? = scanner as? MockScannerService

    private val state = MutableStateFlow(
        ScannerDebugUiState(scannerKind = scanner.capabilities.kind, tagsInRange = mock?.tagsInRange?.size ?: 0),
    )
    val uiState: StateFlow<ScannerDebugUiState> = state.asStateFlow()

    init {
        viewModelScope.launch { scanner.scans.collect(::onScan) }
        viewModelScope.launch { aggregator.newTags.collect { refreshCounts() } }
    }

    fun placeDemoTags() {
        DEMO_EPCS.forEach { mock?.placeTag(it) }
        state.update { it.copy(tagsInRange = mock?.tagsInRange?.size ?: 0) }
    }

    fun removeTags() {
        mock?.clearTags()
        state.update { it.copy(tagsInRange = 0) }
    }

    /** Hold-to-read: `true` on press, `false` on release. */
    fun setReading(reading: Boolean) {
        if (reading == state.value.reading) return
        state.update { it.copy(reading = reading) }
        viewModelScope.launch {
            if (reading) {
                mock?.pressTrigger()
                scanner.startRfid()
            } else {
                mock?.releaseTrigger()
                scanner.stopRfid()
                aggregator.flush()
                refreshCounts()
            }
        }
    }

    fun scanDemoBarcode() {
        mock?.emitBarcode(DEMO_BARCODE)
    }

    fun submitText(code: String) = scanner.submitText(code)

    fun clear() {
        aggregator.reset()
        state.update { it.copy(log = emptyList(), uniqueTags = 0, rawReads = 0) }
    }

    private fun onScan(event: ScanEvent) {
        aggregator.add(event)
        // A tag is re-read many times a second; log only its first read.
        val repeatTag = event.type == ScanType.RFID &&
            state.value.log.any { it.type == ScanType.RFID && it.code == event.code }
        if (repeatTag) return
        state.update { it.copy(log = (listOf(event) + it.log).take(MAX_LOG_LINES)) }
    }

    private fun refreshCounts() {
        state.update { it.copy(uniqueTags = aggregator.uniqueCount, rawReads = aggregator.totalReads) }
    }

    companion object {
        const val MAX_LOG_LINES = 50
        const val DEMO_BARCODE = "9300601000017"

        /** EPCs placed in range by "Place demo tags". */
        val DEMO_EPCS = listOf(
            "3034F87E6C0001A000000001",
            "3034F87E6C0001A000000002",
            "3034F87E6C0002B000000001",
            "3034F87E6C0003C000000001",
            "3034F87E6C0003C000000002",
        )
    }
}
