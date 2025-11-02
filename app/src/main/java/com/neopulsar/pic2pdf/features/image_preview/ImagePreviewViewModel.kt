package com.neopulsar.pic2pdf.features.image_preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ImagePreviewViewModel(
    private val creationRepository: CreationRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ImagePreviewState())
    val state = _state.asStateFlow()

    init {
        creationRepository.selectedImageUris
            .onEach { uris ->
                _state.update {
                    it.copy(images = uris.map { uri -> ImageItem(uri) })
                }
            }
            .launchIn(viewModelScope)
    }

    fun onEvent(event: ImagePreviewEvent) {
        when (event) {
            is ImagePreviewEvent.OnImageReordered -> {
                _state.update { currentState ->
                    val reorderedImages = currentState.images.toMutableList().apply {
                        add(event.toIndex, removeAt(event.fromIndex))
                    }
                    currentState.copy(images = reorderedImages)
                }
            }
        }
    }

    fun onNextClicked() {
        viewModelScope.launch {
            creationRepository.setSelectedUris(state.value.images.map { it.uri })
        }
    }
}