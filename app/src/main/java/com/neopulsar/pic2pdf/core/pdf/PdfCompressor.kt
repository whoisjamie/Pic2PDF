package com.neopulsar.pic2pdf.core.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PdfCompressor {

    suspend fun compress(
            context: Context,
            sourceUri: Uri,
            quality: Int,
            baseName: String
    ): Result<Pair<Uri, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val fd = context.contentResolver.openFileDescriptor(sourceUri, "r")
                    ?: error("Cannot open PDF for compression")
            val renderer = PdfRenderer(fd)
            val pageCount = renderer.pageCount

            if (pageCount == 0) {
                renderer.close()
                fd.close()
                error("PDF has no pages")
            }

            val pdfDoc = PdfDocument()
            try {
                try {
                    for (i in 0 until pageCount) {
                        val page = renderer.openPage(i)
                        val pageW = page.width
                        val pageH = page.height

                        val bmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        page.close()

                        val compressed = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, quality, compressed)
                        bmp.recycle()

                        val reloaded = BitmapFactory.decodeByteArray(compressed.toByteArray(), 0, compressed.size())

                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create()
                        val pdfPage = pdfDoc.startPage(pageInfo)
                        if (reloaded != null) {
                            pdfPage.canvas.drawBitmap(reloaded, null, Rect(0, 0, pageW, pageH), Paint(Paint.FILTER_BITMAP_FLAG))
                            reloaded.recycle()
                        }
                        pdfDoc.finishPage(pdfPage)
                    }
                } finally {
                    renderer.close()
                    fd.close()
                }

                val bytes = ByteArrayOutputStream().also { pdfDoc.writeTo(it) }.toByteArray()
                val savedUri = saveBytes(context, bytes, baseName)
                savedUri to pageCount
            } finally {
                pdfDoc.close()
            }
        }
    }

    private fun saveBytes(context: Context, bytes: ByteArray, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBytesQ(context, bytes, name)
        } else {
            saveBytesLegacy(bytes, name)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBytesQ(context: Context, bytes: ByteArray, name: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Cannot create MediaStore entry for compressed PDF")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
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
