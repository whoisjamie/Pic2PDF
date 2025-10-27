package com.neopulsar.pic2pdf.features.pdfbuilder

import android.net.Uri

// A wrapper for the image URI to easily add more properties later (like edits)
data class ImageItem(
    val uri: Uri,
    val id: Long = System.nanoTime() // A unique ID for drag-and-drop
)

// Enums for PDF settings for type safety
enum class PageSize { A4, LETTER }
enum class ScaleMode { FIT, FILL }

data class PdfBuilderState(
    val images: List<ImageItem> = emptyList(),
    val pageSize: PageSize = PageSize.A4,
    val scaleMode: ScaleMode = ScaleMode.FIT,
    val isGenerating: Boolean = false,
    val showPageNumbers: Boolean = true
)