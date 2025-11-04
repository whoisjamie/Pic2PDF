package com.neopulsar.pic2pdf.features.pdf_config

import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode

/**
 * Defines all possible user interactions on the PDF Configuration screen.
 */
sealed class PdfConfigEvent {
    data class OnPageSizeChanged(val pageSize: PageSize) : PdfConfigEvent()
    data class OnOrientationChanged(val orientation: PageOrientation) : PdfConfigEvent()
    data class OnScaleModeChanged(val scaleMode: ScaleMode) : PdfConfigEvent()
    data class OnImageQualityChanged(val quality: Float) : PdfConfigEvent()
    data class OnShowPageNumbersChanged(val show: Boolean) : PdfConfigEvent()
    data class OnRemoveWatermarkChanged(val remove: Boolean) : PdfConfigEvent()
    data object OnGeneratePdfClicked : PdfConfigEvent()
    data class PdfGenerationStarted(val workId: String) : PdfConfigEvent()

}