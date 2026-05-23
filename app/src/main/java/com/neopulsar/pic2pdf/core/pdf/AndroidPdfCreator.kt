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
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class AndroidPdfCreator : PdfCreator {

    private val watermarkPaint =
            TextPaint().apply {
                color = Color.LTGRAY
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
            customWatermarkText: String,
            autoEnhance: Boolean,
            password: String,
            onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri> =
            withContext(Dispatchers.IO) {
                runCatching {
                    Log.d("AndroidPdfCreator", "Starting PDF creation — enhance=$autoEnhance, password=${password.isNotEmpty()}")

                    val totalPages = imageUris.size
                    val (pageW, pageH) = resolvePdfPageSize(pageSize, orientation, dpi)
                    val pdfDocument = PdfDocument()

                    try {
                        imageUris.forEachIndexed { index, uri ->
                            if (!isActive) return@forEachIndexed

                            var sourceBitmap = decodeSampledBitmap(context, uri, pageW, pageH, imageQuality)
                                    ?: return@forEachIndexed

                            if (imageQuality < 100) {
                                val stream = ByteArrayOutputStream()
                                sourceBitmap.compress(Bitmap.CompressFormat.JPEG, imageQuality, stream)
                                val bytes = stream.toByteArray()
                                sourceBitmap.recycle()
                                sourceBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            }

                            val rotated = rotateIfNeeded(context, uri, sourceBitmap)
                            val finalBitmap = if (autoEnhance) applyAutoLevels(rotated) else rotated

                            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                            val page = pdfDocument.startPage(pageInfo)

                            val marginPx = resolveMargin(margin, pageW, pageH)
                            val drawRect = Rect(marginPx, marginPx, pageW - marginPx, pageH - marginPx)

                            drawBitmapOnCanvas(page.canvas, finalBitmap, scaleMode, drawRect)

                            if (showPageNumbers) {
                                val pageNumY = if (margin == PdfMargin.NONE) pageH - 30f else pageH - (marginPx / 2f)
                                drawPageNumber(context, page.canvas, index + 1, totalPages, pageW, pageNumY)
                            }

                            if (applyWatermark) {
                                val wmText = customWatermarkText.ifBlank {
                                    context.getString(R.string.pdf_watermark)
                                }
                                drawWatermark(page.canvas, wmText, pageW, pageH)
                            }

                            pdfDocument.finishPage(page)

                            if (!finalBitmap.isRecycled) finalBitmap.recycle()

                            onProgress(index + 1, totalPages)
                        }

                        if (password.isNotBlank()) {
                            savePdfWithPassword(context, pdfDocument, outputFileName, password)
                        } else {
                            savePdf(context, pdfDocument, outputFileName)
                        }
                    } finally {
                        pdfDocument.close()
                    }
                }
            }

    // ───────────────────── Auto-levels enhancement ─────────────────────

    private fun applyAutoLevels(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        var rMin = 255; var rMax = 0
        var gMin = 255; var gMax = 0
        var bMin = 255; var bMax = 0

        // Sample pixels using a stride for performance
        val stride = maxOf(1, minOf(width, height) / 64)
        for (x in 0 until width step stride) {
            for (y in 0 until height step stride) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel); val g = Color.green(pixel); val b = Color.blue(pixel)
                if (r < rMin) rMin = r; if (r > rMax) rMax = r
                if (g < gMin) gMin = g; if (g > gMax) gMax = g
                if (b < bMin) bMin = b; if (b > bMax) bMax = b
            }
        }

        val rRange = rMax - rMin
        val gRange = gMax - gMin
        val bRange = bMax - bMin
        if (rRange < 16 && gRange < 16 && bRange < 16) return bitmap // Image is nearly uniform, skip

        val rScale = if (rRange > 0) 255f / rRange else 1f
        val gScale = if (gRange > 0) 255f / gRange else 1f
        val bScale = if (bRange > 0) 255f / bRange else 1f

        val cm = ColorMatrix(floatArrayOf(
            rScale, 0f, 0f, 0f, -rMin * rScale,
            0f, gScale, 0f, 0f, -gMin * gScale,
            0f, 0f, bScale, 0f, -bMin * bScale,
            0f, 0f, 0f, 1f, 0f
        ))

        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(result).drawBitmap(bitmap, 0f, 0f, paint)
        if (result != bitmap) bitmap.recycle()
        return result
    }

    // ───────────────────── Password protection ─────────────────────────

    private fun savePdfWithPassword(context: Context, doc: PdfDocument, name: String, password: String): Uri {
        val rawBytes = ByteArrayOutputStream().also { doc.writeTo(it) }.toByteArray()

        val pdDoc = PDDocument.load(ByteArrayInputStream(rawBytes))
        val ap = AccessPermission()
        val policy = StandardProtectionPolicy(password, password, ap)
        policy.encryptionKeyLength = 128
        pdDoc.protect(policy)

        val encryptedBytes = ByteArrayOutputStream()
        pdDoc.save(encryptedBytes)
        pdDoc.close()

        return saveBytes(context, encryptedBytes.toByteArray(), name)
    }

    private fun saveBytes(context: Context, bytes: ByteArray, name: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBytesAndroidQPlus(context, bytes, name)
        } else {
            saveBytesLegacy(context, bytes, name)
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
                ?: error("Cannot create MediaStore entry")
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Could not open output stream")
        return uri
    }

    private fun saveBytesLegacy(context: Context, bytes: ByteArray, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        FileOutputStream(file).use { it.write(bytes) }
        return Uri.fromFile(file)
    }

    // ───────────────────── Page size / margin resolution ───────────────

    private fun resolvePdfPageSize(
            size: PageSize,
            orientation: PageOrientation,
            dpi: com.neopulsar.pic2pdf.core.model.PdfDpi
    ): Pair<Int, Int> {
        val dims = when (size) {
            PageSize.A4 -> 595.0 to 842.0
            PageSize.LETTER -> 612.0 to 792.0
        }
        val actualDpi = dpi.value
        val widthPx = ((dims.first / 72.0) * actualDpi).toInt()
        val heightPx = ((dims.second / 72.0) * actualDpi).toInt()
        return if (orientation == PageOrientation.PORTRAIT) widthPx to heightPx
        else heightPx to widthPx
    }

    private fun resolveMargin(margin: PdfMargin, pageW: Int, pageH: Int): Int {
        val minDim = minOf(pageW, pageH)
        return when (margin) {
            PdfMargin.NONE -> 0
            PdfMargin.SMALL -> (minDim * 0.05f).toInt()
            PdfMargin.STANDARD -> (minDim * 0.10f).toInt()
        }
    }

    // ───────────────────── Bitmap decoding / rotation ──────────────────

    private fun decodeSampledBitmap(context: Context, uri: Uri, reqW: Int, reqH: Int, quality: Int): Bitmap? {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        opts.inJustDecodeBounds = false
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inPreferredConfig = if (quality == 100) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun rotateIfNeeded(context: Context, uri: Uri, bmp: Bitmap): Bitmap {
        val input = context.contentResolver.openInputStream(uri) ?: return bmp
        val exif = ExifInterface(input)
        input.close()
        val rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bmp
        }
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        if (rotated != bmp) bmp.recycle()
        return rotated
    }

    private fun calculateInSampleSize(opts: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        val (h, w) = opts.outHeight to opts.outWidth
        var inSampleSize = 1
        if (h > reqH || w > reqW) {
            val halfH = h / 2
            val halfW = w / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) inSampleSize *= 2
        }
        return inSampleSize
    }

    // ───────────────────── Canvas drawing ──────────────────────────────

    private fun drawBitmapOnCanvas(canvas: Canvas, bmp: Bitmap, mode: ScaleMode, drawBounds: Rect) {
        val bw = bmp.width; val bh = bmp.height
        val rw = drawBounds.width(); val rh = drawBounds.height()

        when (mode) {
            ScaleMode.STRETCH -> canvas.drawBitmap(bmp, null, drawBounds, filterPaint)
            ScaleMode.FIT -> {
                val aspectBmp = bw.toFloat() / bh
                val aspectBounds = rw.toFloat() / rh
                val (w, h) = if (aspectBmp > aspectBounds) rw to (rw / aspectBmp).toInt()
                             else (rh * aspectBmp).toInt() to rh
                val left = drawBounds.left + (rw - w) / 2
                val top = drawBounds.top + (rh - h) / 2
                canvas.drawBitmap(bmp, null, Rect(left, top, left + w, top + h), filterPaint)
            }
            ScaleMode.CROP -> {
                val aspectBmp = bw.toFloat() / bh
                val aspectBounds = rw.toFloat() / rh
                val scale: Float
                var dx = 0f; var dy = 0f
                if (aspectBmp > aspectBounds) { scale = rh.toFloat() / bh; dx = (rw - bw * scale) * 0.5f }
                else { scale = rw.toFloat() / bw; dy = (rh - bh * scale) * 0.5f }
                val matrix = Matrix()
                matrix.setScale(scale, scale)
                matrix.postTranslate(dx + drawBounds.left, dy + drawBounds.top)
                canvas.save()
                canvas.clipRect(drawBounds)
                canvas.drawBitmap(bmp, matrix, filterPaint)
                canvas.restore()
            }
        }
    }

    private fun drawWatermark(canvas: Canvas, text: String, pageW: Int, pageH: Int) {
        canvas.save()
        canvas.rotate(-45f, pageW / 2f, pageH / 2f)
        canvas.drawText(text, pageW / 2f, pageH / 2f, watermarkPaint)
        canvas.restore()
    }

    private fun drawPageNumber(context: Context, canvas: Canvas, page: Int, total: Int, pageW: Int, yPos: Float) {
        val text = context.getString(R.string.page_number_format, page, total)
        canvas.drawText(text, (pageW / 2).toFloat(), yPos, pageNumberPaint)
    }

    // ───────────────────── Standard PDF save ───────────────────────────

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
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Cannot create MediaStore entry for PDF")
        resolver.openOutputStream(uri)?.use { doc.writeTo(it) }
                ?: error("Could not open output stream for URI: $uri")
        return uri
    }

    private fun savePdfLegacy(context: Context, doc: PdfDocument, name: String): Uri {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$name.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        return Uri.fromFile(file)
    }
}
