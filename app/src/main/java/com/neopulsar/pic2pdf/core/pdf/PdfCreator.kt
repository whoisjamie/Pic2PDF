package com.neopulsar.pic2pdf.core.pdf

import android.content.Context
import android.net.Uri
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode

interface PdfCreator {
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