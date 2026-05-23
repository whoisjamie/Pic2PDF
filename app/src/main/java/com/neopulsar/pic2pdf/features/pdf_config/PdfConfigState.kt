package com.neopulsar.pic2pdf.features.pdf_config

import com.neopulsar.pic2pdf.core.model.ImagesPerPage
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.PdfMargin
import com.neopulsar.pic2pdf.core.model.ScaleMode

data class PdfConfigState(
        val pageSize: PageSize = PageSize.A4,
        val orientation: PageOrientation = PageOrientation.PORTRAIT,
        val scaleMode: ScaleMode = ScaleMode.FIT,
        val margin: PdfMargin = PdfMargin.NONE,
        val imageQuality: Float = 0.8f,
        val showPageNumbers: Boolean = true,
        val removeWatermark: Boolean = false,
        val dpi: com.neopulsar.pic2pdf.core.model.PdfDpi =
                com.neopulsar.pic2pdf.core.model.PdfDpi.DPI_150,
        val outputFilename: String = "",
        // Premium features
        val autoEnhance: Boolean = false,
        val customWatermarkText: String = "",
        val pdfPassword: String = "",
        val imagesPerPage: ImagesPerPage = ImagesPerPage.ONE,
        val ocrEnabled: Boolean = false
)
