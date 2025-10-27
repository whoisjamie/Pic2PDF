package com.neopulsar.pic2pdf.features.image_editor

import android.net.Uri
import com.neopulsar.pic2pdf.core.model.FilterType

data class ImageEditorState(
    val originalUri: Uri, // The URI we started with
    val displayUri: Uri,  // The URI of the image to show (could be cropped or filtered)
    val appliedFilter: FilterType = FilterType.NONE,
    val isProcessing: Boolean = false,
    val triggerCrop: Boolean = false
)