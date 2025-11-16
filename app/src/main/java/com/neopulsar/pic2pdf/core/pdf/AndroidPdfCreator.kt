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
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class AndroidPdfCreator : PdfCreator {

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
        Log.d("AndroidPdfCreator", "Starting PDF creation")
        try {
            val pdfDocument = PdfDocument()
            val totalPages = imageUris.size

            val a4Height = 1123
            val a4Width = 794
            val letterHeight = 1008
            val letterWidth = 792

            val baseHeight = if (pageSize == PageSize.A4) a4Height else letterHeight
            val baseWidth = if (pageSize == PageSize.A4) a4Width else letterWidth

            val pageHeight = if (orientation == PageOrientation.PORTRAIT) baseHeight else baseWidth
            val pageWidth = if (orientation == PageOrientation.PORTRAIT) baseWidth else baseHeight

            for ((index, uri) in imageUris.withIndex()) {
                onProgress(index + 1, totalPages)
                Log.d("AndroidPdfCreator", "Processing page ${index + 1} of $totalPages")

                val decodedBitmap = decodeSampledBitmapFromUri(context, uri, pageWidth, pageHeight)
                    ?: continue

                // 1. Re-compress the decoded bitmap to a byte array using the desired quality.
                val stream = ByteArrayOutputStream()
                decodedBitmap.compress(Bitmap.CompressFormat.JPEG, imageQuality, stream)
                val byteArray = stream.toByteArray()
                decodedBitmap.recycle() // Recycle the large decoded bitmap immediately.

                // 2. Decode the compressed byte array into the final bitmap to be drawn.
                val finalBitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)


                val rotatedBitmap = rotateBitmapIfRequired(context, uri, finalBitmap)
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                drawBitmapOnCanvas(canvas, rotatedBitmap, scaleMode)
                if (showPageNumbers) drawPageNumber(canvas, index + 1, totalPages)
                if (applyWatermark) drawWatermark(context, canvas)

                pdfDocument.finishPage(page)

                // Clean up the bitmaps for this page
                if (finalBitmap != rotatedBitmap) finalBitmap.recycle()
                rotatedBitmap.recycle()
            }

            val fileUri = savePdfToFile(context, pdfDocument, outputFileName)
            pdfDocument.close()
            Log.d("AndroidPdfCreator", "PDF creation successful: $fileUri")
            Result.success(fileUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("AndroidPdfCreator", "PDF creation failed", e)
            Result.failure(e)
        }
    }

    private fun drawWatermark(context: Context, canvas: Canvas) {
        val text = context.getString(R.string.pdf_watermark)
        val textPaint = TextPaint().apply {
            color = Color.BLACK
            alpha = 60
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.RIGHT
        }

        val x = (canvas.width - 20).toFloat()
        val y = (canvas.height - 20).toFloat()
        canvas.drawText(text, x, y, textPaint)
    }

    private fun drawPageNumber(canvas: Canvas, currentPage: Int, totalPages: Int) {
        val text = "Page $currentPage of $totalPages"
        val textPaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val x = (canvas.width / 2).toFloat()
        val y = (canvas.height - 30).toFloat()
        canvas.drawText(text, x, y, textPaint)
    }

    private fun rotateBitmapIfRequired(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
        val exif = ExifInterface(inputStream)
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        inputStream.close() // Close the stream after reading EXIF data

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun drawBitmapOnCanvas(canvas: Canvas, bitmap: Bitmap, scaleMode: ScaleMode) {
        val cw = canvas.width
        val ch = canvas.height
        val bw = bitmap.width
        val bh = bitmap.height

        val destRect = if (scaleMode == ScaleMode.FIT) {
            val aspect = bw.toFloat() / bh
            val scaledW: Int
            val scaledH: Int
            if (cw / aspect <= ch) {
                scaledW = cw
                scaledH = (scaledW / aspect).toInt()
            } else {
                scaledH = ch
                scaledW = (scaledH * aspect).toInt()
            }
            val left = (cw - scaledW) / 2
            val top = (ch - scaledH) / 2
            Rect(left, top, left + scaledW, top + scaledH)
        } else {
            Rect(0, 0, cw, ch)
        }
        canvas.drawBitmap(bitmap, null, destRect, null)
    }

    private fun savePdfToFile(context: Context, document: PdfDocument, fileName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileName.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Failed to create new MediaStore entry.")
        } else {
            throw UnsupportedOperationException("Saving PDFs below Android Q is not supported.")
        }

        resolver.openOutputStream(uri)?.use { output ->
            document.writeTo(output)
        } ?: throw IllegalStateException("Failed to get output stream.")

        return uri
    }

    private fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, options)

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false

            context.contentResolver.openInputStream(uri)?.use { finalInput ->
                BitmapFactory.decodeStream(finalInput, null, options)
            }
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height, width) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}