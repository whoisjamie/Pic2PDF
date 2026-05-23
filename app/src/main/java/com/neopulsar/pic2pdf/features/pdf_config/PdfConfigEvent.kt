package com.neopulsar.pic2pdf.features.pdf_config

import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.ScaleMode

sealed class PdfConfigEvent {
    data class OnPageSizeChanged(val pageSize: PageSize) : PdfConfigEvent()
    data class OnOrientationChanged(val orientation: PageOrientation) : PdfConfigEvent()
    data class OnScaleModeChanged(val scaleMode: ScaleMode) : PdfConfigEvent()
    data class OnImageQualityChanged(val quality: Float) : PdfConfigEvent()
    data class OnShowPageNumbersChanged(val show: Boolean) : PdfConfigEvent()
    data class OnRemoveWatermarkChanged(val remove: Boolean) : PdfConfigEvent()
    data class OnMarginChanged(val margin: com.neopulsar.pic2pdf.core.model.PdfMargin) :
            PdfConfigEvent()
    data class OnDpiChanged(val dpi: com.neopulsar.pic2pdf.core.model.PdfDpi) : PdfConfigEvent()
    data class OnFilenameChanged(val filename: String) : PdfConfigEvent()
    data class OnAutoEnhanceChanged(val enable: Boolean) : PdfConfigEvent()
    data class OnCustomWatermarkChanged(val text: String) : PdfConfigEvent()
    data class OnPasswordChanged(val password: String) : PdfConfigEvent()
    data class OnImagesPerPageChanged(val value: com.neopulsar.pic2pdf.core.model.ImagesPerPage) : PdfConfigEvent()
    data class OnOcrEnabledChanged(val enabled: Boolean) : PdfConfigEvent()
    data object OnGeneratePdfClicked : PdfConfigEvent()
    data class PdfGenerationStarted(val workId: String) : PdfConfigEvent()
    data object ShowOutOfCreditsDialog : PdfConfigEvent()
}
