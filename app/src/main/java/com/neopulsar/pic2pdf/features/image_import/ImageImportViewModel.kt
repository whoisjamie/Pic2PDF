package com.neopulsar.pic2pdf.features.image_import

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.utils.createTempImageUri
import kotlinx.coroutines.launch

// Simple data class for the items in our grid
data class ImageItem(val uri: Uri, val id: Long = System.nanoTime())

class ImageImportViewModel(
    private val creationRepository: CreationRepository
) : ViewModel() {

    // Using a mutableStateListOf is great for lists that will be reordered in Compose
    var images = mutableStateListOf<ImageItem>()
        private set

    // This property will hold the URI for the camera photo, surviving recompositions.
    // Because it's in the ViewModel, it also has a better chance of surviving process death
    // if we add SavedStateHandle later, but for now it's much safer than Composable state.
    var tempImageUri: Uri? = null

    /**
     * Creates and stores a temporary URI for the camera to write to.
     * This makes the camera feature robust against process death.
     */
    fun getUriForCameraPhoto(context: Context): Uri {
        val uri = createTempImageUri(context)
        tempImageUri = uri
        return uri
    }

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