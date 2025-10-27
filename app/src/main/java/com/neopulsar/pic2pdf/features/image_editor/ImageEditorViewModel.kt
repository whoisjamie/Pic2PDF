package com.neopulsar.pic2pdf.features.image_editor

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.net.toUri
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.image.ImageProcessor
import com.neopulsar.pic2pdf.core.model.FilterType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// Add new events for filters and saving
sealed class ImageEditorEvent {
    data class OnCropResult(val uri: Uri) : ImageEditorEvent()
    data class OnFilterSelected(val filter: FilterType) : ImageEditorEvent()
    data object OnSaveChangesClicked : ImageEditorEvent()
    data object OnCropClicked : ImageEditorEvent()
    data object OnSaveComplete : ImageEditorEvent()
}

@HiltViewModel
class ImageEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val creationRepository: CreationRepository,
    private val imageProcessor: ImageProcessor
) : ViewModel() {

    private val originalUri: Uri = Uri.decode(savedStateHandle["imageUri"]!!).toUri()

    private val _state = MutableStateFlow(
        ImageEditorState(
            originalUri = originalUri,
            displayUri = originalUri
        )
    )
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<ImageEditorEvent>()
    val events = _events.asSharedFlow()

    fun onEvent(event: ImageEditorEvent) {
        when (event) {
            is ImageEditorEvent.OnCropResult -> {
                _state.update { it.copy(displayUri = event.uri, appliedFilter = FilterType.NONE) }
            }
            ImageEditorEvent.OnCropClicked -> {
                _state.update { it.copy(triggerCrop = true) }
            }
            is ImageEditorEvent.OnFilterSelected -> applyFilter(event.filter)
            ImageEditorEvent.OnSaveChangesClicked -> saveChangesAndExit()
            else -> {}
        }
    }

    private fun applyFilter(filter: FilterType) {
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true) }
            val currentUri = _state.value.displayUri

            imageProcessor.applyFilter(context, currentUri, filter)
                .onSuccess { newUri ->
                    _state.update { it.copy(displayUri = newUri, appliedFilter = filter) }
                }
                .onFailure { /* TODO: Show error */ }

            _state.update { it.copy(isProcessing = false) }
        }
    }

    private fun saveChangesAndExit() {
        viewModelScope.launch {
            creationRepository.updateImageUri(_state.value.originalUri, _state.value.displayUri)
            _events.emit(ImageEditorEvent.OnSaveComplete)
        }
    }
}