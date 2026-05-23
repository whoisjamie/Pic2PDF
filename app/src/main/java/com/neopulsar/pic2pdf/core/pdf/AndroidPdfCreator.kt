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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.ImagesPerPage
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.PdfMargin
import com.neopulsar.pic2pdf.core.model.ScaleMode
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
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

    private val textRecognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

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
            imagesPerPage: ImagesPerPage,
            ocrEnabled: Boolean,
            onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri> =
            withContext(Dispatchers.IO) {
                runCatching {
                    Log.d("AndroidPdfCreator", "Starting PDF creation — enhance=$autoEnhance, password=${password.isNotEmpty()}, imagesPerPage=${imagesPerPage.name}, ocr=$ocrEnabled")

                    val (pageW, pageH) = resolvePdfPageSize(pageSize, orientation, dpi)
                    val pdfDocument = PdfDocument()
                    val textPerPage = mutableListOf<String>()

                    val chunkedUris = imageUris.chunked(imagesPerPage.count)
                    val totalPages = chunkedUris.size

                    try {
                        for ((pageIdx, urisForPage) in chunkedUris.withIndex()) {
                            if (!isActive) break

                            val marginPx = resolveMargin(margin, pageW, pageH)
                            val cols = imagesPerPage.cols
                            val rows = imagesPerPage.rows
                            val cellW = (pageW - marginPx * 2) / cols
                            val cellH = (pageH - marginPx * 2) / rows

                            val preparedBitmaps = urisForPage.map { uri ->
                                prepareSingleBitmap(context, uri, cellW, cellH, imageQuality, autoEnhance)
                            }

                            val pageText = if (ocrEnabled) {
                                val ocrTexts = mutableListOf<String>()
                                for (bmp in preparedBitmaps.filterNotNull()) {
                                    ocrTexts.add(runCatching { recognizeText(bmp) }.getOrDefault(""))
                                }
                                ocrTexts.joinToString("\n")
                            } else ""
                            textPerPage.add(pageText)

                            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
                            val page = pdfDocument.startPage(pageInfo)

                            for ((i, bmp) in preparedBitmaps.withIndex()) {
                                if (bmp == null || !isActive) continue
                                val col = i % cols
                                val row = i / cols
                                val cellLeft = marginPx + col * cellW
                                val cellTop = marginPx + row * cellH
                                val cellRect = Rect(cellLeft, cellTop, cellLeft + cellW, cellTop + cellH)
                                drawBitmapOnCanvas(page.canvas, bmp, scaleMode, cellRect)
                                if (!bmp.isRecycled) bmp.recycle()
                            }

                            if (showPageNumbers) {
                                val pageNumY = if (margin == PdfMargin.NONE) pageH - 30f else pageH - (marginPx / 2f)
                                drawPageNumber(context, page.canvas, pageIdx + 1, totalPages, pageW, pageNumY)
                            }

                            if (applyWatermark) {
                                val wmText = customWatermarkText.ifBlank {
                                    context.getString(R.string.pdf_watermark)
                                }
                                drawWatermark(page.canvas, wmText, pageW, pageH)
                            }

                            pdfDocument.finishPage(page)
                            onProgress(pageIdx + 1, totalPages)
                        }

                        var pdfBytes = ByteArrayOutputStream().also { pdfDocument.writeTo(it) }.toByteArray()

                        if (ocrEnabled && textPerPage.any { it.isNotBlank() }) {
                            runCatching { pdfBytes = addOcrTextLayer(pdfBytes, textPerPage) }
                        }

                        if (password.isNotBlank()) {
                            pdfBytes = addPasswordProtection(pdfBytes, password)
                        }

                        saveBytes(context, pdfBytes, outputFileName)
                    } finally {
                        pdfDocument.close()
                    }
                }
            }

    // ───────────────────── Single bitmap preparation ────────────────────

    private fun prepareSingleBitmap(
            context: Context,
            uri: Uri,
            maxW: Int,
            maxH: Int,
            imageQuality: Int,
            autoEnhance: Boolean
    ): Bitmap? {
        var sourceBitmap = decodeSampledBitmap(context, uri, maxW, maxH, imageQuality) ?: return null

        if (imageQuality < 100) {
            val stream = ByteArrayOutputStream()
            sourceBitmap.compress(Bitmap.CompressFormat.JPEG, imageQuality, stream)
            val bytes = stream.toByteArray()
            sourceBitmap.recycle()
            sourceBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        }

        val rotated = rotateIfNeeded(context, uri, sourceBitmap)
        return if (autoEnhance) applyAutoLevels(rotated) else rotated
    }

    // ───────────────────── OCR text layer ──────────────────────────────

    private suspend fun recognizeText(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        textRecognizer.process(inputImage)
                .addOnSuccessListener { if (cont.isActive) cont.resumeWith(Result.success(it.text)) }
                .addOnFailureListener { if (cont.isActive) cont.resumeWith(Result.success("")) }
    }

    private fun addOcrTextLayer(pdfBytes: ByteArray, textPerPage: List<String>): ByteArray {
        val pdDoc = PDDocument.load(ByteArrayInputStream(pdfBytes))
        try {
            for (pageIdx in 0 until pdDoc.numberOfPages) {
                val text = textPerPage.getOrElse(pageIdx) { "" }
                if (text.isBlank()) continue
                val safeText = text.filter { it.code in 32..126 }.take(3000)
                if (safeText.isBlank()) continue

                val page = pdDoc.getPage(pageIdx)
                val contentStream = PDPageContentStream(
                        pdDoc, page, PDPageContentStream.AppendMode.APPEND, true, true
                )
                try {
                    contentStream.beginText()
                    contentStream.setRenderingMode(RenderingMode.NEITHER)
                    contentStream.setFont(PDType1Font.HELVETICA, 6f)
                    contentStream.newLineAtOffset(0f, page.mediaBox.height / 2f)
                    // Emit text in ≤100-char chunks to avoid PDFBox token-length issues
                    safeText.chunked(100).forEachIndexed { i, chunk ->
                        if (i > 0) contentStream.newLineAtOffset(0f, -8f)
                        contentStream.showText(chunk)
                    }
                    contentStream.endText()
                } catch (e: Exception) {
                    Log.w("AndroidPdfCreator", "OCR text layer failed for page $pageIdx: ${e.message}")
                } finally {
                    contentStream.close()
                }
            }
            val output = ByteArrayOutputStream()
            pdDoc.save(output)
            return output.toByteArray()
        } finally {
            pdDoc.close()
        }
    }

    // ───────────────────── Auto-levels enhancement ─────────────────────

    private fun applyAutoLevels(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        var rMin = 255; var rMax = 0
        var gMin = 255; var gMax = 0
        var bMin = 255; var bMax = 0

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
        if (rRange < 16 && gRange < 16 && bRange < 16) return bitmap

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

    private fun addPasswordProtection(pdfBytes: ByteArray, password: String): ByteArray {
        val pdDoc = PDDocument.load(ByteArrayInputStream(pdfBytes))
        try {
            val ap = AccessPermission()
            val policy = StandardProtectionPolicy(password, password, ap)
            policy.encryptionKeyLength = 128
            pdDoc.protect(policy)
            val output = ByteArrayOutputStream()
            pdDoc.save(output)
            return output.toByteArray()
        } finally {
            pdDoc.close()
        }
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

    // ───────────────────── PDF byte save ───────────────────────────────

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
}
