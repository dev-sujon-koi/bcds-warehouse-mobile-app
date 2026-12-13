package com.bcds.wms.scanner

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** How a code was captured. */
enum class ScanType {
    /** An RFID tag read. The code is the tag EPC in upper-case hex. */
    RFID,

    /** A 1D/2D barcode from DataWedge or the camera. */
    BARCODE,

    /** A code the user typed and saved. */
    TEXT,
}

/**
 * One captured code, whatever hardware produced it. Build instances with
 * [ScanEvent.of] so codes are normalised the same way everywhere.
 */
data class ScanEvent(
    /** Product code, barcode or EPC. */
    val code: String,
    val type: ScanType,
    /** Signal strength in dBm (RFID only). Closer tags read nearer to 0. */
    val rssi: Int? = null,
    val timestampMillis: Long = nowMillis(),
) {
    companion object {
        fun of(
            code: String,
            type: ScanType,
            rssi: Int? = null,
            timestampMillis: Long = nowMillis(),
        ) = ScanEvent(normalise(code, type), type, rssi, timestampMillis)

        @OptIn(ExperimentalTime::class)
        private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

        /** Trims whitespace and upper-cases EPCs so the same tag always compares equal. */
        fun normalise(raw: String, type: ScanType): String {
            val trimmed = raw.trim()
            return if (type == ScanType.RFID) trimmed.uppercase() else trimmed
        }
    }
}
