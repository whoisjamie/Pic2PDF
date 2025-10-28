package com.neopulsar.pic2pdf.core.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import com.neopulsar.pic2pdf.features.pdfbuilder.PageSize
import com.neopulsar.pic2pdf.features.pdfbuilder.ScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidPdfCreator : PdfCreator {

    override suspend fun createPdf(
        context: Context,
        imageUris: List<Uri>,
        pageSize: PageSize,
        scaleMode: ScaleMode,
        outputFileName: String,
        showPageNumbers: Boolean,
        applyWatermark: Boolean
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val pageHeight = if (pageSize == PageSize.A4) 1123 else 1008
            val pageWidth = if (pageSize == PageSize.A4) 794 else 792
            val pdfDocument = PdfDocument()
            val totalPages = imageUris.size

            for ((index, uri) in imageUris.withIndex()) {
                // Step 1: Decode the bitmap with memory-safe sampling.
                val originalBitmap = decodeSampledBitmapFromUri(context, uri, pageWidth, pageHeight)
                    ?: continue

                // Step 2: NEW! Rotate the bitmap according to its EXIF metadata.
                val rotatedBitmap = rotateBitmapIfRequired(context, uri, originalBitmap)

                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                // Step 3: Draw the *rotated* bitmap onto the canvas.
                drawBitmapOnCanvas(canvas, rotatedBitmap, scaleMode)
                if (showPageNumbers) {
                    drawPageNumber(canvas, index + 1, totalPages)
                }

                if (applyWatermark) {
                    drawWatermark(canvas)
                }
                pdfDocument.finishPage(page)

                // Step 4: CRITICAL! Recycle both bitmaps to free up memory.
                // If the bitmap was rotated, `rotatedBitmap` is a new object. The original
                // must be recycled to prevent memory leaks.
                if (originalBitmap != rotatedBitmap) {
                    originalBitmap.recycle()
                }
                rotatedBitmap.recycle()
            }

            val fileUri = savePdfToFile(context, pdfDocument, outputFileName)
            pdfDocument.close()
            Result.success(fileUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Draws a semi-transparent watermark text at the bottom-right of the canvas.
     */
    private fun drawWatermark(canvas: Canvas) {
        val text = "Made with Pic2PDF"
        val textPaint = TextPaint().apply {
            color = Color.BLACK
            alpha = 60 // Semi-transparent (0-255)
            textSize = 20f // Size in points
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.RIGHT
        }

        // Position the text at the bottom right with a margin
        val x = (canvas.width - 20).toFloat()
        val y = (canvas.height - 20).toFloat()

        canvas.drawText(text, x, y, textPaint)
    }

    /**
     * Draws the page number text (e.g., "Page 1 of 5") at the bottom center of the canvas.
     */
    private fun drawPageNumber(canvas: Canvas, currentPage: Int, totalPages: Int) {
        val text = "Page $currentPage of $totalPages"
        val textPaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 24f // Size in points
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        // Position the text at the bottom center with a margin
        val x = (canvas.width / 2).toFloat()
        val y = (canvas.height - 30).toFloat() // 30 points from the bottom

        canvas.drawText(text, x, y, textPaint)
    }

    /**
     * Reads the EXIF orientation tag from an image URI and rotates the given bitmap accordingly.
     * If no rotation is necessary, it returns the original bitmap.
     *
     * @param context The application context, needed to open an InputStream.
     * @param uri The URI of the image to check for EXIF data.
     * @param bitmap The bitmap to potentially rotate.
     * @return A new, rotated bitmap if rotation was needed, or the original bitmap otherwise.
     */
    private fun rotateBitmapIfRequired(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return bitmap
        val exifInterface = ExifInterface(inputStream)
        val orientation = exifInterface.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap // No rotation needed, return the original bitmap.
        }

        // If we reach here, rotation is needed.
        // Create a new bitmap by applying the rotation matrix to the original.
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun drawBitmapOnCanvas(canvas: Canvas, bitmap: Bitmap, scaleMode: ScaleMode) {
        val canvasWidth = canvas.width
        val canvasHeight = canvas.height
        val bitmapWidth = bitmap.width
        val bitmapHeight = bitmap.height

        val destRect = if (scaleMode == ScaleMode.FIT) {
            // FIT mode: Scale the image to fit within the page, maintaining aspect ratio
            val aspectRatio = bitmapWidth.toFloat() / bitmapHeight.toFloat()
            val scaledWidth: Int
            val scaledHeight: Int
            if (canvasWidth / aspectRatio <= canvasHeight) {
                scaledWidth = canvasWidth
                scaledHeight = (scaledWidth / aspectRatio).toInt()
            } else {
                scaledHeight = canvasHeight
                scaledWidth = (scaledHeight * aspectRatio).toInt()
            }
            val left = (canvasWidth - scaledWidth) / 2
            val top = (canvasHeight - scaledHeight) / 2
            Rect(left, top, left + scaledWidth, top + scaledHeight)
        } else {
            // FILL mode: Fill the entire page, cropping the image if necessary
            Rect(0, 0, canvasWidth, canvasHeight)
        }
        canvas.drawBitmap(bitmap, null, destRect, null)
    }

    /**
     * Saves the generated PdfDocument to the public Downloads directory using MediaStore.
     * This is the modern, recommended way to save public files on Android 10+.
     *
     * @param context The application context.
     * @param document The PdfDocument instance to save.
     * @param fileName The name of the file to save.
     * @return The content URI of the newly created file, which can be used for opening or sharing.
     */
    private fun savePdfToFile(context: Context, document: PdfDocument, fileName: String): Uri {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileName.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Failed to create new MediaStore entry.")
        } else {
            TODO("VERSION.SDK_INT < Q")
        }

        resolver.openOutputStream(uri).use { outputStream ->
            if (outputStream != null) {
                document.writeTo(outputStream)
            } else {
                throw IllegalStateException("Failed to get output stream.")
            }
        }
        return uri
    }

    /**
     * Decodes a bitmap from a URI to a size that fits within the requested width and height,
     * without loading the full-sized image into memory. This is key to preventing OOM errors.
     */
    private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { inputStream ->
            // First, decode with inJustDecodeBounds=true to check dimensions
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)

            // Calculate inSampleSize
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)

            // Decode bitmap with inSampleSize set
            options.inJustDecodeBounds = false

            // We need a new input stream because the first one was consumed.
            context.contentResolver.openInputStream(uri)?.use { finalInputStream ->
                BitmapFactory.decodeStream(finalInputStream, null, options)
            }
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.run { outHeight to outWidth }
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}