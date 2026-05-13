package com.neopulsar.pic2pdf.core.pdf

import android.content.Context
import android.net.Uri
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode

interface PdfCreator {
    /**
     * Creates a PDF from a list of image URIs.
     * @param onProgress A callback lambda that will be invoked for each page processed,
     * ```
     *                   providing the current page number and the total number of pages.
     * @return
     * ```
     * A Result containing the content URI of the saved PDF file on success, or an exception on
     * failure.
     */
    suspend fun createPdf(
            context: Context,
            imageUris: List<Uri>,
            pageSize: PageSize,
            dpi: com.neopulsar.pic2pdf.core.model.PdfDpi,
            orientation: PageOrientation,
            scaleMode: ScaleMode,
            margin: com.neopulsar.pic2pdf.core.model.PdfMargin,
            imageQuality: Int,
            outputFileName: String,
            showPageNumbers: Boolean,
            applyWatermark: Boolean,
            onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri>
}
