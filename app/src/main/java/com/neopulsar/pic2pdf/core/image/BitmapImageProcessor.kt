package com.neopulsar.pic2pdf.core.image

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.neopulsar.pic2pdf.core.model.FilterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * A stable, crash-proof image processor that safely applies color filters to large images.
 * Uses Coil for efficient decoding and caching, so no ANR or OOM on big photos.
 */
class BitmapImageProcessor : ImageProcessor {

    override suspend fun applyFilter(
        context: Context,
        inputUri: Uri,
        filter: FilterType
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            // No filter? Just return the original.
            if (filter == FilterType.NONE) return@withContext Result.success(inputUri)

            // 1️⃣ Safely decode image using Coil (handles Photo Picker, EXIF, scaling)
            val originalBitmap = decodeBitmapWithCoil(context, inputUri, maxSize = 2048)
                ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode bitmap"))

            // 2️⃣ Prepare filtered result
            val resultBitmap = Bitmap.createBitmap(
                originalBitmap.width,
                originalBitmap.height,
                Bitmap.Config.RGB_565
            )
            val canvas = Canvas(resultBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFilterBitmap = true
                colorFilter = ColorMatrixColorFilter(getColorMatrixFor(filter))
            }

            // 3️⃣ Apply color filter
            canvas.drawBitmap(originalBitmap, 0f, 0f, paint)

            // 4️⃣ Save to temporary cache file
            val outputFile = File(context.cacheDir, "filtered_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                resultBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }

            // 5️⃣ Cleanup memory
            originalBitmap.recycle()
            resultBitmap.recycle()

            // 6️⃣ Return a valid content URI
            val newUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", outputFile)
            Result.success(newUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Decode an image efficiently via Coil, respecting max size and avoiding OOM.
     */
    private suspend fun decodeBitmapWithCoil(
        context: Context,
        uri: Uri,
        maxSize: Int = 2048
    ): Bitmap? {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(maxSize)             // downsample before loading
            .allowHardware(false)      // software bitmap for editing
            .build()

        return when (val result = loader.execute(request)) {
            is SuccessResult -> result.drawable.toBitmap()
            else -> null
        }
    }

    /**
     * Define simple filter effects.
     */
    private fun getColorMatrixFor(filter: FilterType): ColorMatrix {
        return when (filter) {
            FilterType.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
            FilterType.BLACK_AND_WHITE -> ColorMatrix(
                floatArrayOf(
                    8f, 8f, 8f, 0f, -255 * 8f,
                    8f, 8f, 8f, 0f, -255 * 8f,
                    8f, 8f, 8f, 0f, -255 * 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            FilterType.NONE -> ColorMatrix()
        }
    }
}
