package com.neopulsar.pic2pdf.features.image_preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ImagePreviewViewModel(
    private val creationRepository: CreationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ImagePreviewState())
    val state: StateFlow<ImagePreviewState> = _state.asStateFlow()

    init {
        // Load the initial list from the repository into our ViewModel's state.
        viewModelScope.launch {
            val initialUris = creationRepository.selectedImageUris.first()
            _state.update { it.copy(images = initialUris.map { uri -> ImageItem(uri) }) }
        }
    }

    fun onEvent(event: ImagePreviewEvent) {
        when (event) {
            is ImagePreviewEvent.OnImageReordered -> {
                // Directly update the state. This makes the UI update correctly.
                _state.update { currentState ->
                    val reorderedList = currentState.images.toMutableList().apply {
                        add(event.toIndex, removeAt(event.fromIndex))
                    }
                    currentState.copy(images = reorderedList)
                }
            }
        }
    }

    fun onNextClicked() {
        // Save the final, reordered list to the repository before navigating.
        viewModelScope.launch {
            creationRepository.setSelectedUris(state.value.images.map { it.uri })
        }
    }
}