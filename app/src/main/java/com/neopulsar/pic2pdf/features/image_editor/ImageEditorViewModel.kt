package com.neopulsar.pic2pdf.features.image_editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Defines the events (user actions) and one-time UI events for the ImageEditorScreen.
 */
sealed class ImageEditorEvent {
    // User action: triggered when the cropping library returns a successful result.
    data class OnImageCropped(val oldUri: Uri, val newUri: Uri) : ImageEditorEvent()
    // One-time event: sent to the UI to signal that it should navigate back.
    data object SaveComplete : ImageEditorEvent()
}

@HiltViewModel
class ImageEditorViewModel @Inject constructor(
    private val creationRepository: CreationRepository
) : ViewModel() {

    // A Channel is used for one-time events that should be consumed only once (like navigation).
    private val _events = Channel<ImageEditorEvent>()
    val events = _events.receiveAsFlow()

    fun onEvent(event: ImageEditorEvent) {
        when (event) {
            is ImageEditorEvent.OnImageCropped -> {
                viewModelScope.launch {
                    // Tell the shared repository to replace the old URI with the new one.
                    creationRepository.updateImageUri(event.oldUri, event.newUri)
                    // Signal the UI that the operation is complete and it can navigate back.
                    _events.send(ImageEditorEvent.SaveComplete)
                }
            }
            // Other events like Rotate can be handled here in the future
            else -> {}
        }
    }
}