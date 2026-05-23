package com.neopulsar.pic2pdf.core.data

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

interface CreationRepository {
    val selectedImageUris: StateFlow<List<Uri>>
    fun setSelectedUris(uris: List<Uri>)
    fun updateImageUri(oldUri: Uri, newUri: Uri)
    fun clear()
    fun setPendingSharedImages(uris: List<Uri>)
    fun consumePendingSharedImages(): List<Uri>
}