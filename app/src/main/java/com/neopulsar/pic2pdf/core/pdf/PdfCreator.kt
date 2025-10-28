package com.neopulsar.pic2pdf.core.pdf

import android.content.Context
import android.net.Uri
import com.neopulsar.pic2pdf.features.pdfbuilder.PageSize
import com.neopulsar.pic2pdf.features.pdfbuilder.ScaleMode

interface PdfCreator {
    /**
     * Creates a PDF from a list of image URIs.
     * @return A Result containing the content URI of the saved PDF file on success,
     * or an exception on failure.
     */
    suspend fun createPdf(
        context: Context,
        imageUris: List<Uri>,
        pageSize: PageSize,
        scaleMode: ScaleMode,
        outputFileName: String,
        showPageNumbers: Boolean,
        applyWatermark: Boolean
    ): Result<Uri>
}