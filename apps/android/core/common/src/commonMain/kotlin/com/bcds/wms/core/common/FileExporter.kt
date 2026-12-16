package com.bcds.wms.core.common

/** What happened when a file was exported. */
data class ExportResult(
    val message: String,
    val success: Boolean,
    /** Opens the saved file; null when the platform has nothing to open here. */
    val open: (() -> Unit)? = null,
)

/** Hands a finished document to the device. Implemented once per platform. */
fun interface FileExporter {
    suspend fun exportPdf(fileName: String, bytes: ByteArray): ExportResult

    companion object {
        /** For previews and tests that do not export anything. */
        val Unavailable = FileExporter { _, _ -> ExportResult("Export is not available on this device.", success = false) }
    }
}
