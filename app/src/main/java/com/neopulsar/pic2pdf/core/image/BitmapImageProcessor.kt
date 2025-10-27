package com.neopulsar.pic2pdf.core.image

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.core.content.FileProvider
import com.neopulsar.pic2pdf.core.model.FilterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import androidx.core.graphics.createBitmap

@Singleton
class BitmapImageProcessor @Inject constructor() : ImageProcessor {

    override suspend fun applyFilter(context: Context, inputUri: Uri, filter: FilterType): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            if (filter == FilterType.NONE) return@withContext Result.success(inputUri)

            // 1. Decode the original bitmap from the input URI.
            val originalBitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(inputUri))

            // 2. Create a new bitmap to draw the filtered version onto.
            val resultBitmap = createBitmap(originalBitmap.width, originalBitmap.height)
            val canvas = Canvas(resultBitmap)
            val paint = Paint()

            // 3. Select the correct ColorMatrix for the desired filter.
            paint.colorFilter = ColorMatrixColorFilter(getColorMatrixFor(filter))

            // 4. Draw the original bitmap onto the canvas using the filtered paint.
            canvas.drawBitmap(originalBitmap, 0f, 0f, paint)
            originalBitmap.recycle() // Free up memory immediately

            // 5. Save the new bitmap to a temporary file in the cache.
            val outputFile = File(context.cacheDir, "filtered_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outputFile).use { out ->
                resultBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            resultBitmap.recycle()

            // 6. Return a content URI for the new file.
            val newUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", outputFile)
            Result.success(newUri)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Provides the specific ColorMatrix needed for each filter type.
     */
    private fun getColorMatrixFor(filter: FilterType): ColorMatrix {
        return when (filter) {
            FilterType.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
            FilterType.BLACK_AND_WHITE -> ColorMatrix(
                floatArrayOf(
                    8f, 8f, 8f, 0f, -255 * 8f, // Increase contrast significantly and crush shadows
                    8f, 8f, 8f, 0f, -255 * 8f,
                    8f, 8f, 8f, 0f, -255 * 8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            FilterType.NONE -> ColorMatrix()
        }
    }
}