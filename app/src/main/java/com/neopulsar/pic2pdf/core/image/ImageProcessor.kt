package com.neopulsar.pic2pdf.core.image

import android.content.Context
import android.net.Uri
import com.neopulsar.pic2pdf.core.model.FilterType

interface ImageProcessor {
    /**
     * Applies a specified filter to an image from a given URI.
     * @return A Result containing the URI of the new, filtered image file on success.
     */
    suspend fun applyFilter(context: Context, inputUri: Uri, filter: FilterType): Result<Uri>
}