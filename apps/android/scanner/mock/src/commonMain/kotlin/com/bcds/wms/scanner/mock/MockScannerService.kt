package com.bcds.wms.scanner.mock

import com.bcds.wms.scanner.RfidPowerRange
import com.bcds.wms.scanner.ScanEvent
import com.bcds.wms.scanner.ScanType
import com.bcds.wms.scanner.ScannerCapabilities
import com.bcds.wms.scanner.ScannerKind
import com.bcds.wms.scanner.ScannerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A scanner with no hardware, for the emulator, tests and demos.
 *
 * Put tags "in range" with [placeTag]; while RFID is running each one is
 * re-read every [readInterval], like a real reader that sees the same tag
 * many times a second. Barcodes and the trigger are simulated with
 * [emitBarcode], [pressTrigger] and [releaseTrigger].
 */
class MockScannerService(
    private val scope: CoroutineScope,
    private val readInterval: Duration = 50.milliseconds,
    private val powerRange: RfidPowerRange = RfidPowerRange(min = 0, max = 300),
) : ScannerService {

    private val scanFlow = MutableSharedFlow<ScanEvent>(extraBufferCapacity = 1024)
    private val triggerFlow = MutableSharedFlow<Boolean>(extraBufferCapacity = 16)
    private val lock = SynchronizedObject()
    private val inRange = LinkedHashMap<String, Int>()
    private var inventoryJob: Job? = null
    private var power = powerRange.max
    private var proximityOverride: Int? = null
    private var closed = false

    override val scans: SharedFlow<ScanEvent> = scanFlow.asSharedFlow()
    override val triggerPressed: SharedFlow<Boolean> = triggerFlow.asSharedFlow()

    override val capabilities = ScannerCapabilities(
        kind = ScannerKind.MOCK,
        hasRfid = true,
        hasHardwareBarcode = true,
        hasHardwareTrigger = true,
    )

    val isRfidRunning: Boolean get() = synchronized(lock) { inventoryJob?.isActive == true }

    /** EPCs currently in range, with their RSSI. */
    val tagsInRange: Map<String, Int> get() = synchronized(lock) { inRange.toMap() }

    // ---- Simulation controls ----------------------------------------------

    /** Puts a tag in range. Placing it again updates its RSSI. */
    fun placeTag(epc: String, rssi: Int = DEFAULT_RSSI) = synchronized(lock) {
        inRange[ScanEvent.normalise(epc, ScanType.RFID)] = rssi
    }

    fun removeTag(epc: String) = synchronized(lock) {
        inRange.remove(ScanEvent.normalise(epc, ScanType.RFID))
    }

    fun clearTags() = synchronized(lock) { inRange.clear() }

    /** Emits one raw RFID read, whether or not RFID is running. */
    fun emitRfid(epc: String, rssi: Int = DEFAULT_RSSI) {
        emit(ScanEvent.of(epc, ScanType.RFID, rssi))
    }

    fun emitBarcode(code: String) = emit(ScanEvent.of(code, ScanType.BARCODE))

    fun pressTrigger() {
        if (!closed) triggerFlow.tryEmit(true)
    }

    fun releaseTrigger() {
        if (!closed) triggerFlow.tryEmit(false)
    }

    /** Forces locate proximity (0-100); `null` derives it from RSSI again. */
    fun setSimulatedProximity(percent: Int?) = synchronized(lock) {
        proximityOverride = percent?.coerceIn(0, 100)
    }

    // ---- ScannerService ---------------------------------------------------

    override suspend fun startRfid() {
        synchronized(lock) {
            ensureOpen()
            if (inventoryJob?.isActive == true) return
            inventoryJob = scope.launch {
                while (isActive) {
                    delay(readInterval)
                    tagsInRange.forEach { (epc, rssi) -> emitRfid(epc, rssi) }
                }
            }
        }
    }

    override suspend fun stopRfid() {
        synchronized(lock) {
            inventoryJob?.cancel()
            inventoryJob = null
        }
    }

    override suspend fun setRfidPower(level: Int) = synchronized(lock) {
        ensureOpen()
        power = powerRange.clamp(level)
    }

    override suspend fun getRfidPower(): Int = synchronized(lock) { power }

    override suspend fun getRfidPowerRange(): RfidPowerRange = powerRange

    override fun locateTag(epcOrProductCode: String): Flow<Int> {
        ensureOpen()
        val target = ScanEvent.normalise(epcOrProductCode, ScanType.RFID)
        return flow {
            while (true) {
                delay(readInterval)
                emit(proximityFor(target))
            }
        }
    }

    override fun submitText(code: String) {
        if (code.isBlank()) return
        emit(ScanEvent.of(code, ScanType.TEXT))
    }

    override fun close() = synchronized(lock) {
        closed = true
        inventoryJob?.cancel()
        inventoryJob = null
    }

    // ---- Internals ----------------------------------------------------------

    /** Matches a full EPC or an EPC prefix: the first matching tag wins. */
    private fun proximityFor(target: String): Int = synchronized(lock) {
        proximityOverride ?: inRange.entries
            .firstOrNull { it.key.startsWith(target) }
            ?.let { proximityFromRssi(it.value) }
        ?: 0
    }

    private fun emit(event: ScanEvent) {
        if (!closed) scanFlow.tryEmit(event)
    }

    private fun ensureOpen() = check(!closed) { "MockScannerService has been closed" }

    companion object {
        const val DEFAULT_RSSI = -55

        /** RSSI that maps to 100 % proximity (tag touching the antenna). */
        const val NEAR_RSSI = -30

        /** RSSI that maps to 0 % proximity (edge of read range). */
        const val FAR_RSSI = -80

        /** Converts RSSI (dBm) into a 0-100 proximity score. */
        fun proximityFromRssi(rssi: Int): Int {
            val ratio = (rssi - FAR_RSSI).toDouble() / (NEAR_RSSI - FAR_RSSI)
            return (ratio * 100).roundToInt().coerceIn(0, 100)
        }
    }
}
