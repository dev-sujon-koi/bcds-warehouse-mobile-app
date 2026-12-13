package com.bcds.wms.scanner

import kotlinx.coroutines.flow.Flow

/** Which scanner implementation is running. */
enum class ScannerKind { ZEBRA, CAMERA, MOCK }

/** What the current device can do, so screens can hide unsupported modes. */
data class ScannerCapabilities(
    val kind: ScannerKind,
    val hasRfid: Boolean,
    /** True when barcodes arrive without a camera preview (DataWedge or mock). */
    val hasHardwareBarcode: Boolean,
    val hasHardwareTrigger: Boolean,
) {
    /** The camera scanner needs a preview on screen to read barcodes. */
    val needsCameraPreview: Boolean get() = kind == ScannerKind.CAMERA
}

/**
 * RFID transmit power levels supported by the reader, in the reader's own
 * units (Zebra RFID API3: an index into its power table, 0.1 dBm steps).
 */
data class RfidPowerRange(val min: Int, val max: Int) {
    init {
        require(min <= max) { "min ($min) must not exceed max ($max)" }
    }

    fun clamp(level: Int): Int = level.coerceIn(min, max)
}

/**
 * The single entry point the app uses for every kind of scanning.
 *
 * Implementations: `ZebraScannerService` (Zebra RFID API3 + DataWedge),
 * `CameraScannerService` (ML Kit camera fallback) and `MockScannerService`
 * (emulator, tests and demos).
 */
interface ScannerService {
    /**
     * Every captured code: RFID reads, barcodes and saved text. RFID reads are
     * raw and repeat; pass them through [RfidTagAggregator] to de-duplicate.
     */
    val scans: Flow<ScanEvent>

    /** Hardware trigger state: `true` when pressed, `false` when released. */
    val triggerPressed: Flow<Boolean>

    val capabilities: ScannerCapabilities

    /** Starts a continuous RFID inventory until [stopRfid] is called. */
    suspend fun startRfid()

    suspend fun stopRfid()

    /** Sets the RFID transmit power; [level] is clamped to [getRfidPowerRange]. */
    suspend fun setRfidPower(level: Int)

    suspend fun getRfidPower(): Int

    suspend fun getRfidPowerRange(): RfidPowerRange

    /**
     * Locates one tag (full EPC or EPC prefix) and emits proximity from
     * 0 (far) to 100 (near). Cancelling collection stops the locate.
     */
    fun locateTag(epcOrProductCode: String): Flow<Int>

    /** Publishes a typed code so it flows through the same pipeline as scans. */
    fun submitText(code: String)

    /** Releases the hardware. The service cannot be used afterwards. */
    fun close()
}
