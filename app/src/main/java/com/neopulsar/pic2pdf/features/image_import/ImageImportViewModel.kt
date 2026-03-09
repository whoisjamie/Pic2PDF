package com.neopulsar.pic2pdf.features.image_import

import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.launch

// Simple data class for the items in our grid
data class ImageItem(val uri: Uri, val id: Long = System.nanoTime())

class ImageImportViewModel(private val creationRepository: CreationRepository) : ViewModel() {

    // Using a mutableStateListOf is great for lists that will be reordered in Compose
    var images = mutableStateListOf<ImageItem>()
        private set

    fun onImagesAdded(uris: List<Uri>) {
        // We filter out any potential null URIs that might come from the camera result
        images.addAll(uris.map { ImageItem(it) })
    }

    fun onImageRemoved(item: ImageItem) {
        images.remove(item)
    }

    fun onClearAll() {
        images.clear()
    }

    fun onReorder(fromIndex: Int, toIndex: Int) {
        images.add(toIndex, images.removeAt(fromIndex))
    }

    fun onNextClicked() {
        viewModelScope.launch {
            // When the user is done, we update the shared repository
            creationRepository.setSelectedUris(images.map { it.uri })
        }
    }
}
