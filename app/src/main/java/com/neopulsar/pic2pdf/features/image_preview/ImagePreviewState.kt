package com.neopulsar.pic2pdf.features.image_preview

import android.net.Uri

data class ImageItem(val uri: Uri, val id: String = java.util.UUID.randomUUID().toString())

data class ImagePreviewState(
        val images: List<ImageItem> = emptyList(),
        val selectedImageForEdit: ImageItem? = null,
        val isBottomSheetVisible: Boolean = false,
        val isEditError: Boolean = false
)
