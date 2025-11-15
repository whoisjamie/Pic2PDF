package com.neopulsar.pic2pdf.features.image_preview

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class ImagePreviewNavigationEvent {
    data class NavigateToEditor(val originalUri: Uri, val safeImageUri: Uri) : ImagePreviewNavigationEvent()
}

class ImagePreviewViewModel(
    private val creationRepository: CreationRepository,
    private val applicationContext: Context
) : ViewModel() {

    private val _state = MutableStateFlow(ImagePreviewState())
    val state: StateFlow<ImagePreviewState> = _state.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<ImagePreviewNavigationEvent>()
    val navigationEvent: SharedFlow<ImagePreviewNavigationEvent> = _navigationEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            val initialUris = creationRepository.selectedImageUris.first()
            _state.update { it.copy(images = initialUris.map { uri -> ImageItem(uri) }) }
        }
    }

    fun onEvent(event: ImagePreviewEvent) {
        when (event) {
            is ImagePreviewEvent.OnImageReordered -> {
                _state.update { currentState ->
                    val reorderedList = currentState.images.toMutableList().apply {
                        add(event.toIndex, removeAt(event.fromIndex))
                    }
                    currentState.copy(images = reorderedList)
                }
            }
        }
    }

    fun applyEditorResult(originalUri: Uri, newUri: Uri) {
        _state.update { currentState ->
            val updatedList = currentState.images.map { item ->
                if (item.uri == originalUri) item.copy(uri = newUri) else item
            }
            currentState.copy(images = updatedList)
        }
    }

    fun onEditImageClicked(uri: Uri) {
        viewModelScope.launch { // Coroutine starts on Main thread
            // 1. Update state on Main thread to show spinner
            _state.update { it.copy(isPreparingImage = true) }

            try {
                // 2. Switch to IO thread for heavy work
                val safeUri = withContext(Dispatchers.IO) {
                    val loader = ImageLoader(applicationContext)
                    val request = ImageRequest.Builder(applicationContext)
                        .data(uri)
                        .size(2048)
                        .allowHardware(false)
                        .build()

                    (loader.execute(request) as? SuccessResult)?.let { result ->
                        val bitmap = result.drawable.toBitmap()
                        val outputFile = File(applicationContext.cacheDir, "edit_temp_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(outputFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                        }
                        bitmap.recycle()

                        FileProvider.getUriForFile(applicationContext, "${applicationContext.packageName}.provider", outputFile)
                    }
                }

                // 3. Back on Main thread, emit navigation event if successful
                if (safeUri != null) {
                    _navigationEvent.emit(ImagePreviewNavigationEvent.NavigateToEditor(originalUri = uri, safeImageUri = safeUri))
                }
            } finally {
                // 4. Back on Main thread, update state to hide spinner
                _state.update { it.copy(isPreparingImage = false) }
            }
        }
    }

    fun onNextClicked() {
        viewModelScope.launch {
            creationRepository.setSelectedUris(state.value.images.map { it.uri })
        }
    }
}