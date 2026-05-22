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
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.PdfMargin
import com.neopulsar.pic2pdf.core.model.ScaleMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class AndroidPdfCreator : PdfCreator {

    // Optimized: Re-usable paint objects to avoid recreation on every page
    private val watermarkPaint =
            TextPaint().apply {
                color = Color.LTGRAY // Lighter color for watermark
                alpha = 80
                textSize = 40f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
                textAlign = Paint.Align.CENTER
            }

    private val pageNumberPaint =
            TextPaint().apply {
                color = Color.BLACK
                textSize = 24f
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.CENTER
            }

    // Optimized: Use FILTER_BITMAP_FLAG to enforce high-quality bilinear interpolation for scaling
    private val filterPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    override suspend fun createPdf(
            context: Context,
            imageUris: List<Uri>,
            pageSize: PageSize,
            dpi: com.neopulsar.pic2pdf.core.model.PdfDpi,
            orientation: PageOrientation,
            scaleMode: ScaleMode,
            margin: PdfMargin,
            imageQuality: Int,
            outputFileName: String,
            showPageNumbers: Boolean,
            applyWatermark: Boolean,
            onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri> =
            withContext(Dispatchers.IO) {
                // Robust: Catch any exception during the complex PDF creation process.
                runCatching {
                    Log.d(
                            "AndroidPdfCreator",
                            "Starting PDF creation with margin: $margin, scale: $scaleMode"
                    )

                    val totalPages = imageUris.size
                    val (pageW, pageH) = resolvePdfPageSize(pageSize, orientation, dpi)

                    val pdfDocument = PdfDocument()

                    try {
                        imageUris.forEachIndexed { index, uri ->

                            // Support for cancellation from the worker
                            if (!isActive) return@forEachIndexed

                            // Step 1: Decode a sampled (not full-res) bitmap to start with.
                            // Pass the requested image quality so we can pick ARGB_8888 vs RGB_565
                            var sourceBitmap =
                                    decodeSampledBitmap(context, uri, pageW, pageH, imageQuality)
                                            ?: return@forEachIndexed // Skip if bitmap can't be
                            // decoded

                            // Step 2 (Quality Optimization): Only re-compress if quality < 100.
                            // If quality is 100, we skip the compression step to preserve original
                            // sharpness,
                            // unless the bitmap is huge and we want to ensure it fits memory/PDF
                            // safely.
                            // For consistency, we'll skipped re-compression logic if quality is 100
                            // to avoid artifacts.
                            if (imageQuality < 100) {
                                val stream = ByteArrayOutputStream()
                                sourceBitmap.compress(
                                        Bitmap.CompressFormat.JPEG,
                                        imageQuality,
                                        stream
                                )
                                val compressedByteArray = stream.toByteArray()
                                sourceBitmap
                                        .recycle() // Recycle the initial large bitmap immediately.
                                sourceBitmap =
                                        BitmapFactory.decodeByteArray(
                                                compressedByteArray,
                                                0,
                                                compressedByteArray.size
                                        )
                            }

                            // Step 4: Rotate if needed.
                            val finalBitmap = rotateIfNeeded(context, uri, sourceBitmap)

                            // Step 5: Draw onto the PDF page.
                            val pageInfo =
                                    PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                            val page = pdfDocument.startPage(pageInfo)

                            val marginPx = resolveMargin(margin, pageW, pageH)
                            val drawRect =
                                    Rect(marginPx, marginPx, pageW - marginPx, pageH - marginPx)

                            drawBitmapOnCanvas(page.canvas, finalBitmap, scaleMode, drawRect)

                            if (showPageNumbers) {
                                val pageNumY =
                                        if (margin == PdfMargin.NONE) pageH - 30f
                                        else pageH - (marginPx / 2f)
                                drawPageNumber(
                                        context,
                                        page.canvas,
                                        index + 1,
                                        totalPages,
                                        pageW,
                                        pageNumY
                                )
                            }

                            if (applyWatermark) {
                                // Draw watermark in center or bottom corner
                                drawWatermark(context, page.canvas, pageW, pageH)
                            }

                            pdfDocument.finishPage(page)

                            // Step 6: Clean up the final bitmap for this page.
                            if (!finalBitmap.isRecycled) {
                                finalBitmap.recycle()
                            }

                            onProgress(index + 1, totalPages)
                        }

                        savePdf(context, pdfDocument, outputFileName)
                    } finally {
                        // Robust: Ensure the document is always closed, even if errors occur.
                        pdfDocument.close()
                    }
                }
            }

    private fun resolvePdfPageSize(
            size: PageSize,
            orientation: PageOrientation,
            dpi: com.neopulsar.pic2pdf.core.model.PdfDpi
    ): Pair<Int, Int> {
        // Standard points at 72 DPI
        val dims =
                when (size) {
                    PageSize.A4 -> 595.0 to 842.0 // Standard A4 dimensions in points
                    PageSize.LETTER -> 612.0 to 792.0 // Standard Letter dimensions
                }

        // Calculate exact pixel dimensions based on chosen DPI
        // Width Px = (Width Points / 72.0) * DPI
        val actualDpi = dpi.value

        val widthPx = ((dims.first / 72.0) * actualDpi).toInt()
        val heightPx = ((dims.second / 72.0) * actualDpi).toInt()

        val scaledDims = widthPx to heightPx

        return if (orientation == PageOrientation.PORTRAIT) scaledDims
        else scaledDims.second to scaledDims.first
    }

    private fun resolveMargin(margin: PdfMargin, pageW: Int, pageH: Int): Int {
        // Defined as percentage of the smaller dimension to be responsive
        val minDim = minOf(pageW, pageH)
        return when (margin) {
            PdfMargin.NONE -> 0
            PdfMargin.SMALL -> (minDim * 0.05f).toInt() // 5%
            PdfMargin.STANDARD -> (minDim * 0.10f).toInt() // 10%
        }
    }

    private fun decodeSampledBitmap(
            context: Context,
            uri: Uri,
            reqW: Int,
            reqH: Int,
            quality: Int
    ): Bitmap? {
        // Read all bytes once so we never open the ContentResolver stream twice.
        // Some MediaStore URIs do not support a second open() after the first is closed.
        val bytes =
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)

        opts.inJustDecodeBounds = false
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inPreferredConfig =
                if (quality == 100) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565

        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun rotateIfNeeded(context: Context, uri: Uri, bmp: Bitmap): Bitmap {
        val input = context.contentResolver.openInputStream(uri) ?: return bmp
        val exif = ExifInterface(input)
        input.close()

        val rotation =
                when (exif.getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                        )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> return bmp // No rotation needed, return the original bitmap.
                }

        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)

        // If a new bitmap was created, recycle the old one.
        if (rotated != bmp) {
            bmp.recycle()
        }
        return rotated
    }

    private fun drawBitmapOnCanvas(canvas: Canvas, bmp: Bitmap, mode: ScaleMode, drawBounds: Rect) {
        val bw = bmp.width
        val bh = bmp.height
        val rw = drawBounds.width()
        val rh = drawBounds.height()

        val destRect: Rect =
                when (mode) {
                    ScaleMode.STRETCH -> {
                        // Fill the bounds completely (potentially distorting)
                        drawBounds
                    }
                    ScaleMode.FIT -> {
                        // Fit whole image inside bounds, maintaining aspect ratio (letterboxing)
                        val aspectBmp = bw.toFloat() / bh
                        val aspectBounds = rw.toFloat() / rh

                        val (w, h) =
                                if (aspectBmp > aspectBounds) {
                                    // Bitmap is wider than bounds: fit to width
                                    rw to (rw / aspectBmp).toInt()
                                } else {
                                    // Bitmap is taller than bounds: fit to height
                                    (rh * aspectBmp).toInt() to rh
                                }

                        val left = drawBounds.left + (rw - w) / 2
                        val top = drawBounds.top + (rh - h) / 2
                        Rect(left, top, left + w, top + h)
                    }
                    ScaleMode.CROP -> {
                        // Fill bounds completely, maintaining aspect ratio (cropping excess)
                        // This is "Center Crop"
                        val aspectBmp = bw.toFloat() / bh
                        val aspectBounds = rw.toFloat() / rh

                        val scale: Float
                        var dx = 0f
                        var dy = 0f

                        if (aspectBmp > aspectBounds) {
                            // Bitmap is wider: scale by height, crop width
                            scale = rh.toFloat() / bh
                            dx = (rw - bw * scale) * 0.5f
                        } else {
                            // Bitmap is taller: scale by width, crop height
                            scale = rw.toFloat() / bw
                            dy = (rh - bh * scale) * 0.5f
                        }

                        // We use a matrix for crop scaling to avoid complex Rect calculations
                        val matrix = Matrix()
                        matrix.setScale(scale, scale)
                        matrix.postTranslate(dx + drawBounds.left, dy + drawBounds.top)

                        canvas.save()
                        canvas.clipRect(drawBounds) // Clip to the drawing bounds
                        // Optimized: High quality scaling using Paint.FILTER_BITMAP_FLAG
                        canvas.drawBitmap(bmp, matrix, filterPaint)
                        canvas.restore()
                        return // we drew with matrix, so return
                    }
                }

        // Optimized: Pass filterPaint to ensure high-quality edges during Canvas rect mapping
        canvas.drawBitmap(bmp, null, destRect, filterPaint)
    }

    private fun drawWatermark(context: Context, canvas: Canvas, pageW: Int, pageH: Int) {
        val text = context.getString(R.string.pdf_watermark)
        // Center of page, rotated 45 degrees
        canvas.save()
        canvas.rotate(-45f, pageW / 2f, pageH / 2f)
        canvas.drawText(text, pageW / 2f, pageH / 2f, watermarkPaint)
        canvas.restore()
    }

    private fun drawPageNumber(
            context: Context,
            canvas: Canvas,
            page: Int,
            total: Int,
            pageW: Int,
            yPos: Float
    ) {
        val text = context.getString(R.string.page_number_format, page, total)
        canvas.drawText(text, (pageW / 2).toFloat(), yPos, pageNumberPaint)
    }

    private fun savePdf(context: Context, doc: PdfDocument, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            savePdfAndroidQPlus(context, doc, name)
        } else {
            savePdfLegacy(context, doc, name)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun savePdfAndroidQPlus(context: Context, doc: PdfDocument, name: String): Uri {
        val resolver = context.contentResolver
        val values =
                ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

        val uri =
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Cannot create MediaStore entry for PDF")

        resolver.openOutputStream(uri)?.use { outputStream -> doc.writeTo(outputStream) }
                ?: error("Could not open output stream for URI: $uri")

        return uri
    }

    private fun savePdfLegacy(context: Context, doc: PdfDocument, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "$name.pdf")

        FileOutputStream(file).use { output -> doc.writeTo(output) }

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
