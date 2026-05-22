package com.neopulsar.pic2pdf.features.pdf_config

import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.PdfMargin
import com.neopulsar.pic2pdf.core.model.ScaleMode

/**
 * Represents the state of all user-configurable options on the PDF Configuration screen.
 *
 * @param pageSize The selected paper size (A4, Letter).
 * @param orientation The page orientation (Portrait, Landscape).
 * @param scaleMode How the image should be scaled on the page (Fit, Stretch, Crop).
 * @param margin The margin size around the image (None, Small, Standard).
 * @param imageQuality A float from 0.0 to 1.0 representing the JPEG compression quality.
 * @param showPageNumbers Whether to draw page numbers on the document.
 * @param removeWatermark The user's choice to remove the watermark (only enabled for Pro users).
 */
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
        val outputFilename: String = ""
)
