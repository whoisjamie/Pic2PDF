package com.neopulsar.pic2pdf.features.image_preview

sealed class ImagePreviewEvent {
    data class OnImageReordered(val fromIndex: Int, val toIndex: Int) : ImagePreviewEvent()
}