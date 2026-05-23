package com.neopulsar.pic2pdf.core.data

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class InMemoryCreationRepository : CreationRepository {

    private val _selectedImageUris = MutableStateFlow<List<Uri>>(emptyList())
    override val selectedImageUris = _selectedImageUris.asStateFlow()

    private var pendingSharedImages: List<Uri> = emptyList()

    override fun setPendingSharedImages(uris: List<Uri>) {
        pendingSharedImages = uris
    }

    override fun consumePendingSharedImages(): List<Uri> {
        val images = pendingSharedImages
        pendingSharedImages = emptyList()
        return images
    }

    override fun setSelectedUris(uris: List<Uri>) {
        _selectedImageUris.value = uris
    }

    /**
     * Finds an image by its old URI and replaces it with the new URI.
     * This is how the editor will update the list that the builder screen is observing.
     */
    override fun updateImageUri(oldUri: Uri, newUri: Uri) {
        _selectedImageUris.update { currentList ->
            currentList.map { uri ->
                if (uri == oldUri) newUri else uri
            }
        }
    }

    override fun clear() {
        _selectedImageUris.value = emptyList()
    }
}