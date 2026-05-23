package com.neopulsar.pic2pdf.features.image_preview

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.CreationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ImagePreviewViewModel(
        private val creationRepository: CreationRepository,
        private val application: Application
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
                    val reorderedList =
                            currentState.images.toMutableList().apply {
                                add(event.toIndex, removeAt(event.fromIndex))
                            }
                    currentState.copy(images = reorderedList)
                }
            }
            is ImagePreviewEvent.OnImageClicked -> {
                _state.update {
                    it.copy(selectedImageForEdit = event.item, isBottomSheetVisible = true)
                }
            }
            is ImagePreviewEvent.OnDismissBottomSheet -> {
                _state.update { it.copy(selectedImageForEdit = null, isBottomSheetVisible = false) }
            }
            is ImagePreviewEvent.OnRotateClicked -> {
                processImage(event.item) { bitmap ->
                    val matrix = Matrix().apply { postRotate(90f) }
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                }
            }
            is ImagePreviewEvent.OnFilterClicked -> {
                processImage(event.item) { bitmap ->
                    val bmpMonochrome =
                            Bitmap.createBitmap(
                                    bitmap.width,
                                    bitmap.height,
                                    Bitmap.Config.ARGB_8888
                            )
                    val canvas = Canvas(bmpMonochrome)
                    val colorMatrix = ColorMatrix().apply { setSaturation(0f) }
                    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(colorMatrix) }
                    canvas.drawBitmap(bitmap, 0f, 0f, paint)
                    bmpMonochrome
                }
            }
            is ImagePreviewEvent.OnCropResult -> {
                val selectedId = _state.value.selectedImageForEdit?.id
                _state.update { currentState ->
                    val updatedImages = currentState.images.map {
                        if (it.id == selectedId) it.copy(uri = event.croppedUri) else it
                    }
                    currentState.copy(
                            images = updatedImages,
                            selectedImageForEdit = null,
                            isBottomSheetVisible = false
                    )
                }
            }
        }
    }

    private fun processImage(item: ImageItem, transform: (Bitmap) -> Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val inputStream = application.contentResolver.openInputStream(item.uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (originalBitmap != null) {
                    val modifiedBitmap = transform(originalBitmap)

                    // Save to cache directory to abstract temporary physical blob
                    val tempFile =
                            java.io.File(
                                    application.cacheDir,
                                    "edited_${System.currentTimeMillis()}.jpg"
                            )
                    val outStream = java.io.FileOutputStream(tempFile)
                    modifiedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, outStream)
                    outStream.close()

                    val newUri = tempFile.toUri()

                    _state.update { currentState ->
                        val updatedImages =
                                currentState.images.map {
                                    if (it.id == item.id) it.copy(uri = newUri) else it
                                }
                        currentState.copy(
                                images = updatedImages,
                                selectedImageForEdit = null,
                                isBottomSheetVisible = false
                        )
                    }
                    originalBitmap.recycle()
                    modifiedBitmap.recycle()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun onNextClicked() {
        viewModelScope.launch {
            creationRepository.setSelectedUris(state.value.images.map { it.uri })
        }
    }

    override fun onCleared() {
        super.onCleared()
        application.cacheDir
                .listFiles { file -> file.name.startsWith("edited_") && file.name.endsWith(".jpg") }
                ?.forEach { it.delete() }
    }
}
