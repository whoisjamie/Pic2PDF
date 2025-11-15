package com.neopulsar.pic2pdf.features.image_editor

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.image.ImageProcessor
import com.neopulsar.pic2pdf.core.model.FilterType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class ImageEditorEvent {
    data class OnCropResult(val uri: Uri) : ImageEditorEvent()
    data class OnFilterSelected(val filter: FilterType) : ImageEditorEvent()
    data object OnCropClicked : ImageEditorEvent()
    data object OnSaveChangesClicked : ImageEditorEvent()
    data object OnSaveComplete : ImageEditorEvent()
}

class ImageEditorViewModel(
    savedStateHandle: SavedStateHandle,
    private val creationRepository: CreationRepository,
    private val imageProcessor: ImageProcessor
) : ViewModel() {

    // The URI of the original image from the preview screen. This is what we'll replace.
    private val originalUriString: String = checkNotNull(savedStateHandle["originalUri"])
    private val originalUri: Uri = Uri.decode(originalUriString).toUri()

    // The safe, temporary URI of the down-sampled image to be displayed and edited.
    private val safeDisplayUriString: String = checkNotNull(savedStateHandle["imageUri"])
    private val safeDisplayUri: Uri = Uri.decode(safeDisplayUriString).toUri()


    private val _state = MutableStateFlow(
        ImageEditorState(
            originalUri = originalUri,
            displayUri = safeDisplayUri
        )
    )
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<ImageEditorEvent>()
    val events = _events.asSharedFlow()

    fun onEvent(event: ImageEditorEvent, context: Context) {
        when (event) {
            is ImageEditorEvent.OnCropResult -> {
                _state.update { it.copy(displayUri = event.uri, appliedFilter = FilterType.NONE, triggerCrop = false) }
            }
            is ImageEditorEvent.OnFilterSelected -> applyFilter(event.filter, context)
            ImageEditorEvent.OnSaveChangesClicked -> saveChangesAndExit()
            ImageEditorEvent.OnCropClicked -> {
                _state.update { it.copy(triggerCrop = true) }
            }
            else -> {}
        }
    }

    private fun applyFilter(filter: FilterType, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isProcessing = true) }
            val currentUri = _state.value.displayUri

            imageProcessor.applyFilter(context, currentUri, filter)
                .onSuccess { newUri ->
                    _state.update { it.copy(displayUri = newUri, appliedFilter = filter) }
                }
                .onFailure {
                    // TODO: Show an error message to the user
                }

            _state.update { it.copy(isProcessing = false) }
        }
    }

    private fun saveChangesAndExit() {
        viewModelScope.launch {
            val finalUri = _state.value.displayUri
            // This is where the originalUri is crucial. We are replacing the original
            // URI in the repository with the URI of the final edited image.
            creationRepository.updateImageUri(originalUri, finalUri)
            _events.emit(ImageEditorEvent.OnSaveComplete)
        }
    }
}