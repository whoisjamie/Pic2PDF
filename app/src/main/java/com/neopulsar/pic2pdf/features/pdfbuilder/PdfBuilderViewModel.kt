package com.neopulsar.pic2pdf.features.pdfbuilder

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PdfBuilderViewModel @Inject constructor(
    private val creationRepository: CreationRepository,
    private val application: Application // Hilt provides the Application context
) : ViewModel() {

    private val _state = MutableStateFlow(PdfBuilderState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<PdfBuilderUiEvent>()
    val events = _events.asSharedFlow()

    init {
        // This logic remains the same: observe the shared repository for selected images
        creationRepository.selectedImageUris
            .onEach { uris ->
                if (uris.isNotEmpty()) {
                    val imageItems = uris.map { ImageItem(it) }
                    _state.update { it.copy(images = imageItems) }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onEvent(event: PdfBuilderEvent) {
        when (event) {
            is PdfBuilderEvent.OnPageSizeChanged -> {
                _state.update { it.copy(pageSize = event.pageSize) }
            }
            is PdfBuilderEvent.OnScaleModeChanged -> {
                _state.update { it.copy(scaleMode = event.scaleMode) }
            }
            is PdfBuilderEvent.OnShowPageNumbersChanged -> {
                _state.update { it.copy(showPageNumbers = event.show) }
            }
            // The main action is now to enqueue the background work
            PdfBuilderEvent.OnGeneratePdfClicked -> enqueuePdfGeneration()
            is PdfBuilderEvent.OnImagesSelected -> {
                val imageItems = event.uris.map { ImageItem(it) }
                _state.update { it.copy(images = imageItems) }
            }
        }
    }

    /**
     * Packages up the current state into a Data object and enqueues a
     * background job with WorkManager to generate the PDF.
     */
    private fun enqueuePdfGeneration() {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState.images.isEmpty()) {
                _events.emit(PdfBuilderUiEvent.ShowError("No images to convert."))
                return@launch
            }

            // 1. Convert the list of URIs to a String array, as WorkManager's Data object
            //    doesn't handle complex objects like Uris well.
            val imageUriStrings: Array<String?> = currentState.images.map { it.uri.toString() }.toTypedArray()

            // 2. Build the input data package for the worker.
            val inputData = Data.Builder()
                .putStringArray(PdfGenerationWorker.KEY_IMAGE_URIS, imageUriStrings)
                .putString(PdfGenerationWorker.KEY_PAGE_SIZE, currentState.pageSize.name)
                .putString(PdfGenerationWorker.KEY_SCALE_MODE, currentState.scaleMode.name)
                .putBoolean(PdfGenerationWorker.KEY_SHOW_PAGE_NUMBERS, currentState.showPageNumbers)
                .putString(PdfGenerationWorker.KEY_OUTPUT_FILENAME, "Pic2PDF_${System.currentTimeMillis()}")
                .build()

            // 3. Create the WorkRequest, specifying our custom worker.
            val pdfWorkRequest = OneTimeWorkRequestBuilder<PdfGenerationWorker>()
                .setInputData(inputData)
                .addTag("pdf-generation") // A tag to potentially observe or cancel the work later.
                .build()

            // 4. Enqueue the work with the system's WorkManager.
            WorkManager.getInstance(application).enqueue(pdfWorkRequest)

            // 5. Inform the UI that the job has been successfully handed off.
            _events.emit(PdfBuilderUiEvent.PdfGenerationStarted("PDF creation started in background."))

            // 6. Clear the images from the session repository.
            creationRepository.clear()
        }
    }
}

/**
 * Updated one-time event class. We no longer need the success event with a URI,
 * as the process is now handled in the background.
 */
sealed class PdfBuilderUiEvent {
    data class ShowError(val message: String) : PdfBuilderUiEvent()
    data class PdfGenerationStarted(val message: String) : PdfBuilderUiEvent()
}