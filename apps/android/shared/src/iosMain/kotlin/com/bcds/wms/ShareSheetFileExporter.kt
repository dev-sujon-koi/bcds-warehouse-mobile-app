package com.bcds.wms

import com.bcds.wms.core.common.ExportResult
import com.bcds.wms.core.common.FileExporter
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

/** Writes the report to a temporary file and opens the iOS share sheet for it. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class ShareSheetFileExporter : FileExporter {

    override suspend fun exportPdf(fileName: String, bytes: ByteArray): ExportResult = withContext(Dispatchers.Main) {
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + fileName)
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        var screen = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (screen?.presentedViewController != null) screen = screen.presentedViewController
        if (!data.writeToURL(url, atomically = true) || screen == null) {
            return@withContext ExportResult("Could not create the PDF.", success = false)
        }
        val share = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
        // iPad shows the share sheet as a popover, which needs an anchor view.
        share.popoverPresentationController?.sourceView = screen.view
        screen.presentViewController(share, animated = true, completion = null)
        ExportResult("Choose where to save or send $fileName.", success = true)
    }
}
