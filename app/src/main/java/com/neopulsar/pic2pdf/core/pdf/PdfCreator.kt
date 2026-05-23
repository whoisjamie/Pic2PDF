package com.neopulsar.pic2pdf.core.pdf

import android.content.Context
import android.net.Uri
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode

interface PdfCreator {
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
            customWatermarkText: String = "",
            autoEnhance: Boolean = false,
            password: String = "",
            imagesPerPage: com.neopulsar.pic2pdf.core.model.ImagesPerPage = com.neopulsar.pic2pdf.core.model.ImagesPerPage.ONE,
            ocrEnabled: Boolean = false,
            onProgress: (current: Int, total: Int) -> Unit
    ): Result<Uri>
}
