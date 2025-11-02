package com.neopulsar.pic2pdf.core.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.graphics.createBitmap

@Singleton
class PdfRendererThumbnailGenerator @Inject constructor() : ThumbnailGenerator {

    override suspend fun createThumbnail(context: Context, pdfUri: Uri): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            // 1. Get a ParcelFileDescriptor from the content URI
            val pfd = context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return@withContext null

            pfd.use {
                // 2. Create a PdfRenderer instance
                val renderer = PdfRenderer(it)

                // We only need the first page
                val page = renderer.openPage(0)

                // 3. Create a bitmap to render the page onto
                // We create it with a white background to avoid transparency issues
                val bitmap = createBitmap(page.width, page.height)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)

                // 4. Render the page content
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                // 5. Close the page and renderer
                page.close()
                renderer.close()

                // 6. Save the bitmap to a file in our app's cache
                val thumbnailFile = File(context.cacheDir, "thumb_${System.currentTimeMillis()}.jpg")
                FileOutputStream(thumbnailFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
                }
                bitmap.recycle()

                // 7. Return the absolute path of the new thumbnail file
                thumbnailFile.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null // Return null on any failure
        }
    }
}