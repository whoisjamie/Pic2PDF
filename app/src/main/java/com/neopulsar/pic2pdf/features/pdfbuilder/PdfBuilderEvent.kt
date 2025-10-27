package com.neopulsar.pic2pdf.features.pdfbuilder

sealed class PdfBuilderEvent {
    data class OnImagesSelected(val uris: List<android.net.Uri>) : PdfBuilderEvent()
    data class OnPageSizeChanged(val pageSize: PageSize) : PdfBuilderEvent()
    data class OnScaleModeChanged(val scaleMode: ScaleMode) : PdfBuilderEvent()
    data class OnShowPageNumbersChanged(val show: Boolean) : PdfBuilderEvent()
    data object OnGeneratePdfClicked : PdfBuilderEvent()
}