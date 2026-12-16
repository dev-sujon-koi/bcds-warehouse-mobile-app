package com.bcds.wms

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.bcds.wms.core.common.ExportResult
import com.bcds.wms.core.common.FileExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Saves reports to the phone's Downloads folder through MediaStore, which
 * needs no storage permission on Android 10 and later.
 */
class DownloadsFileExporter(context: Context) : FileExporter {
    private val context = context.applicationContext

    override suspend fun exportPdf(fileName: String, bytes: ByteArray): ExportResult = withContext(Dispatchers.IO) {
        try {
            val uri = save(fileName, bytes)
            ExportResult("Saved to Downloads: $fileName", success = true, open = { open(uri) })
        } catch (e: IOException) {
            failed(e)
        } catch (e: SecurityException) {
            failed(e)
        } catch (e: IllegalArgumentException) {
            failed(e)
        }
    }

    private fun failed(e: Exception) = ExportResult("Could not save the PDF. ${e.message.orEmpty()}", success = false)

    private fun save(fileName: String, bytes: ByteArray): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, PDF)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Downloads is not available.")
        try {
            val stream = resolver.openOutputStream(uri) ?: throw IOException("Downloads is not writable.")
            stream.use { it.write(bytes) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    private fun open(uri: Uri) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, PDF)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(view)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No PDF viewer is installed. The file is in Downloads.", Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val PDF = "application/pdf"
    }
}
