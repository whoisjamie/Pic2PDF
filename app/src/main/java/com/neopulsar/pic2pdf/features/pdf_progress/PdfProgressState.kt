package com.neopulsar.pic2pdf.features.pdf_progress

data class PdfProgressState(
    val currentProgress: Int = 0,
    val total: Int = 1,
    val isComplete: Boolean = false,
    val resultPdfId: Long? = null
) {
    // Calculated property to get a progress float between 0.0 and 1.0
    val progressFraction: Float
        get() = if (total > 0) currentProgress.toFloat() / total.toFloat() else 0f
}