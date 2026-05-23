package com.neopulsar.pic2pdf.core.pdf

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class PdfMerger {

    suspend fun merge(
            context: Context,
            sourceUris: List<Uri>,
            outputFileName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val merger = PDFMergerUtility()
            val streams = mutableListOf<java.io.InputStream>()
            try {
                for (uri in sourceUris) {
                    val stream = context.contentResolver.openInputStream(uri)
                            ?: error("Cannot open PDF: $uri")
                    streams.add(stream)
                    merger.addSource(stream)
                }

                val outputStream = ByteArrayOutputStream()
                merger.destinationStream = outputStream
                merger.mergeDocuments(null)

                val bytes = outputStream.toByteArray()
                saveBytes(context, bytes, outputFileName)
            } finally {
                streams.forEach { runCatching { it.close() } }
            }
        }
    }

    private fun saveBytes(context: Context, bytes: ByteArray, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBytesAndroidQPlus(context, bytes, name)
        } else {
            saveBytesLegacy(bytes, name)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBytesAndroidQPlus(context: Context, bytes: ByteArray, name: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Cannot create MediaStore entry for merged PDF")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Could not open output stream")
        return uri
    }

    private fun saveBytesLegacy(bytes: ByteArray, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        FileOutputStream(file).use { it.write(bytes) }
        return Uri.fromFile(file)
    }
}
