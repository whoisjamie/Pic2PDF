package com.neopulsar.pic2pdf.features.image_import

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.launch

data class ImageItem(val uri: Uri, val id: Long = System.nanoTime())

class ImageImportViewModel(
    private val creationRepository: CreationRepository
) : ViewModel() {

    var images = mutableStateListOf<ImageItem>()
        private set

    init {
        Log.d("ImageImportViewModel", "init")
    }

    fun onImagesAdded(uris: List<Uri>) {
        Log.d("ImageImportViewModel", "Adding ${uris.size} images")
        images.addAll(uris.map { ImageItem(it) })
    }

    fun onImageRemoved(item: ImageItem) {
        Log.d("ImageImportViewModel", "Removing image: ${item.uri}")
        images.remove(item)
    }

    fun onClearAll() {
        Log.d("ImageImportViewModel", "Clearing all images")
        images.clear()
    }

    fun onReorder(fromIndex: Int, toIndex: Int) {
        Log.d("ImageImportViewModel", "Reordering images from $fromIndex to $toIndex")
        images.add(toIndex, images.removeAt(fromIndex))
    }

    fun onNextClicked() {
        Log.d("ImageImportViewModel", "Next clicked, updating repository with ${images.size} images")
        viewModelScope.launch {
            creationRepository.setSelectedUris(images.map { it.uri })
        }
    }
}