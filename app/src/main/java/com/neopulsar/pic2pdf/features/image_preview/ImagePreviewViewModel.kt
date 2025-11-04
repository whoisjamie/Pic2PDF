package com.neopulsar.pic2pdf.features.image_preview

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ImagePreviewViewModel(
    private val creationRepository: CreationRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ImagePreviewState())
    val state = _state.asStateFlow()

    init {
        Log.d("ImagePreviewViewModel", "init")
        creationRepository.selectedImageUris
            .map { uris ->
                Log.d("ImagePreviewViewModel", "Received ${uris.size} image URIs from repository")
                uris.map { uri -> ImageItem(uri) }
            }
            .flowOn(Dispatchers.Default)
            .onEach { imageItems ->
                _state.update { it.copy(images = imageItems) }
            }
            .launchIn(viewModelScope)
    }

    fun onEvent(event: ImagePreviewEvent) {
        when (event) {
            is ImagePreviewEvent.OnImageReordered -> {
                Log.d("ImagePreviewViewModel", "Reordering image from ${event.fromIndex} to ${event.toIndex}")
                _state.update { currentState ->
                    val reorderedImages = currentState.images.toMutableList().apply {
                        add(event.toIndex, removeAt(event.fromIndex))
                    }
                    currentState.copy(images = reorderedImages)
                }
            }
        }
    }

    fun onImageEdited(oldUri: Uri, newUri: Uri) {
        Log.d("ImagePreviewViewModel", "Image edited, old URI: $oldUri, new URI: $newUri")
        viewModelScope.launch {
            creationRepository.updateImageUri(oldUri, newUri)
        }
    }

    fun onNextClicked() {
        Log.d("ImagePreviewViewModel", "Next clicked, updating repository with ${state.value.images.size} images")
        viewModelScope.launch {
            creationRepository.setSelectedUris(state.value.images.map { it.uri })
        }
    }
}