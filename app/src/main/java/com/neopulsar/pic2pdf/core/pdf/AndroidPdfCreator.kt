package com.neopulsar.pic2pdf.core.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class AndroidPdfCreator : PdfCreator {

    // Optimized: Re-usable paint objects to avoid recreation on every page
    private val watermarkPaint = TextPaint().apply {
        color = Color.BLACK
        alpha = 60
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        textAlign = Paint.Align.RIGHT
    }

    private val pageNumberPaint = TextPaint().apply {
        color = Color.BLACK
        textSize = 24f
        typeface = Typeface.DEFAULT
        textAlign = Paint.Align.CENTER
    }

    override suspend fun createPdf(
        context: Context,
        imageUris: List<Uri>,
        pageSize: PageSize,
        orientation: PageOrientation,
        scaleMode: ScaleMode,
        imageQuality: Int,
        outputFileName: String,
        showPageNumbers: Boolean,
        applyWatermark: Boolean,
        onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        // Robust: Catch any exception during the complex PDF creation process.
        runCatching {
            Log.d("AndroidPdfCreator", "Starting PDF creation")

            val totalPages = imageUris.size
            val (pageW, pageH) = resolvePdfPageSize(pageSize, orientation)

            val pdfDocument = PdfDocument()

            try {
                imageUris.forEachIndexed { index, uri ->

                    // Support for cancellation from the worker
                    if (!isActive) return@forEachIndexed

                    // Step 1: Decode a sampled (not full-res) bitmap to start with.
                    val sourceBitmap = decodeSampledBitmap(context, uri, pageW, pageH)
                        ?: return@forEachIndexed // Skip if bitmap can't be decoded

                    // Step 2 (FIX): Apply user-defined image quality by re-compressing.
                    val stream = ByteArrayOutputStream()
                    sourceBitmap.compress(Bitmap.CompressFormat.JPEG, imageQuality, stream)
                    val compressedByteArray = stream.toByteArray()
                    sourceBitmap.recycle() // Recycle the initial large bitmap immediately.

                    // Step 3: Decode the compressed byte array into the final bitmap to be processed.
                    val bitmapToProcess = BitmapFactory.decodeByteArray(compressedByteArray, 0, compressedByteArray.size)

                    // Step 4: Rotate if needed. This handles recycling of bitmapToProcess correctly.
                    val finalBitmap = rotateIfNeeded(context, uri, bitmapToProcess)

                    // Step 5: Draw onto the PDF page.
                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                    val page = pdfDocument.startPage(pageInfo)

                    drawBitmapOnCanvas(page.canvas, finalBitmap, scaleMode)
                    if (showPageNumbers) drawPageNumber(page.canvas, index + 1, totalPages)
                    if (applyWatermark) drawWatermark(context, page.canvas)

                    pdfDocument.finishPage(page)

                    // Step 6: Clean up the final bitmap for this page.
                    finalBitmap.recycle()

                    onProgress(index + 1, totalPages)
                }

                savePdf(context, pdfDocument, outputFileName)
            } finally {
                // Robust: Ensure the document is always closed, even if errors occur.
                pdfDocument.close()
            }
        }
    }

    private fun resolvePdfPageSize(size: PageSize, orientation: PageOrientation): Pair<Int, Int> {
        val dims = when (size) {
            PageSize.A4 -> 794 to 1123    // Standard A4 dimensions in points (at 72 dpi)
            PageSize.LETTER -> 792 to 1008  // Standard Letter dimensions
        }

        return if (orientation == PageOrientation.PORTRAIT) dims else dims.second to dims.first
    }

    private fun decodeSampledBitmap(
        context: Context,
        uri: Uri,
        reqW: Int,
        reqH: Int
    ): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, opts)

            opts.inJustDecodeBounds = false
            opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
            // Memory Optimization: Use RGB_565 as it uses half the memory of ARGB_8888 and we don't need alpha.
            opts.inPreferredConfig = Bitmap.Config.RGB_565

            context.contentResolver.openInputStream(uri)?.use { final ->
                BitmapFactory.decodeStream(final, null, opts)
            }
        }
    }

    private fun rotateIfNeeded(context: Context, uri: Uri, bmp: Bitmap): Bitmap {
        val input = context.contentResolver.openInputStream(uri) ?: return bmp
        val exif = ExifInterface(input)
        input.close()

        val rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bmp // No rotation needed, return the original bitmap.
        }

        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)

        // If a new bitmap was created, recycle the old one.
        bmp.recycle()
        return rotated
    }

    private fun drawBitmapOnCanvas(canvas: Canvas, bmp: Bitmap, mode: ScaleMode) {
        val cw = canvas.width
        val ch = canvas.height
        val bw = bmp.width
        val bh = bmp.height

        val dest = if (mode == ScaleMode.FIT) {
            val aspect = bw.toFloat() / bh
            val scaledW: Int
            val scaledH: Int

            if (cw / aspect <= ch) {
                scaledW = cw
                scaledH = (cw / aspect).toInt()
            } else {
                scaledH = ch
                scaledW = (ch * aspect).toInt()
            }

            val left = (cw - scaledW) / 2
            val top = (ch - scaledH) / 2
            Rect(left, top, left + scaledW, top + scaledH)
        } else {
            Rect(0, 0, cw, ch)
        }

        canvas.drawBitmap(bmp, null, dest, null)
    }

    private fun drawWatermark(context: Context, canvas: Canvas) {
        val text = context.getString(R.string.pdf_watermark)
        canvas.drawText(text, canvas.width - 20f, canvas.height - 20f, watermarkPaint)
    }

    private fun drawPageNumber(canvas: Canvas, page: Int, total: Int) {
        canvas.drawText(
            "Page $page of $total",
            (canvas.width / 2).toFloat(),
            (canvas.height - 30).toFloat(),
            pageNumberPaint
        )
    }

    private fun savePdf(context: Context, doc: PdfDocument, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            savePdfAndroidQPlus(context, doc, name)
        } else {
            savePdfLegacy(context, doc, name)
        }
    }

    private fun savePdfAndroidQPlus(context: Context, doc: PdfDocument, name: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            values
        ) ?: error("Cannot create MediaStore entry for PDF")

        resolver.openOutputStream(uri)?.use { outputStream ->
            doc.writeTo(outputStream)
        } ?: error("Could not open output stream for URI: $uri")

        return uri
    }

    private fun savePdfLegacy(context: Context, doc: PdfDocument, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "$name.pdf")

        FileOutputStream(file).use { output ->
            doc.writeTo(output)
        }

        return Uri.fromFile(file)
    }

    private fun calculateInSampleSize(opts: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        val (h, w) = opts.outHeight to opts.outWidth
        var inSampleSize = 1
        if (h > reqH || w > reqW) {
            val halfH = h / 2
            val halfW = w / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}