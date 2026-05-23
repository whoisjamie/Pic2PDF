package com.neopulsar.pic2pdf.features.image_preview

sealed class ImagePreviewEvent {
    data class OnImageReordered(val fromIndex: Int, val toIndex: Int) : ImagePreviewEvent()
    data class OnImageClicked(val item: ImageItem) : ImagePreviewEvent()
    data class OnRotateClicked(val item: ImageItem) : ImagePreviewEvent()
    data class OnFilterClicked(val item: ImageItem) : ImagePreviewEvent()
    data class OnCropResult(val croppedUri: android.net.Uri) : ImagePreviewEvent()
    object OnDismissBottomSheet : ImagePreviewEvent()
}
