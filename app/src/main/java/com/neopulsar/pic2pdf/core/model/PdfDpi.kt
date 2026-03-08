package com.neopulsar.pic2pdf.core.model

/**
 * Represents the target DPI (Dots Per Inch) for PDF generation. Higher DPI results in crisper
 * documents but larger file sizes and memory usage.
 */
enum class PdfDpi(val value: Int) {
    DPI_72(72), // Standard web resolution, fastest, lowest memory
    DPI_150(150), // Standard quality, good balance
    DPI_300(300) // High quality/Print ready, requires Pro, uses more memory
}
