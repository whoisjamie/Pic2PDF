package com.neopulsar.pic2pdf.features.image_import

import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.launch

// Simple data class for the items in our grid
data class ImageItem(val uri: Uri, val id: String = java.util.UUID.randomUUID().toString())

class ImageImportViewModel(
        private val creationRepository: CreationRepository,
        private val application: android.app.Application
) : ViewModel() {

    var images = mutableStateListOf<ImageItem>()
        private set

    init {
        val pending = creationRepository.consumePendingSharedImages()
        if (pending.isNotEmpty()) {
            onImagesAdded(pending)
        }
    }

    fun onImagesAdded(uris: List<Uri>) {
        val existingUris = images.map { it.uri }.toSet()
        images.addAll(uris.filter { it !in existingUris }.map { ImageItem(it) })
    }

    fun onScannerImagesReceived(uris: List<Uri>) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val copiedUris = uris.mapNotNull { uri ->
                try {
                    val tempFile = java.io.File(
                            application.cacheDir,
                            "scanned_${java.util.UUID.randomUUID()}.jpg"
                    )
                    application.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    android.net.Uri.fromFile(tempFile)
                } catch (e: Exception) {
                    null
                }
            }
            
            launch(kotlinx.coroutines.Dispatchers.Main) {
                images.addAll(copiedUris.map { ImageItem(it) })
            }
        }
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
