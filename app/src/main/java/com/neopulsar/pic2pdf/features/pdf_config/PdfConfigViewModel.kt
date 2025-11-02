package com.neopulsar.pic2pdf.features.pdf_config

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class PdfConfigViewModel(
    private val creationRepository: CreationRepository,
    billingClientWrapper: BillingClientWrapper,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(PdfConfigState())
    val state = _state.asStateFlow()

    val isProUser = billingClientWrapper.isProUser

    private val _events = MutableSharedFlow<PdfConfigEvent>()
    val events = _events.asSharedFlow()

    fun onEvent(event: PdfConfigEvent) {
        when (event) {
            is PdfConfigEvent.OnPageSizeChanged -> _state.update { it.copy(pageSize = event.pageSize) }
            is PdfConfigEvent.OnOrientationChanged -> _state.update { it.copy(orientation = event.orientation) }
            is PdfConfigEvent.OnImageQualityChanged -> _state.update { it.copy(imageQuality = event.quality) }
            is PdfConfigEvent.OnShowPageNumbersChanged -> _state.update { it.copy(showPageNumbers = event.show) }
            is PdfConfigEvent.OnRemoveWatermarkChanged -> _state.update { it.copy(removeWatermark = event.remove) }
            PdfConfigEvent.OnGeneratePdfClicked -> enqueuePdfGeneration()
            else -> {} // Ignore other event types
        }
    }

    private fun enqueuePdfGeneration() {
        viewModelScope.launch {
            val imageUris = creationRepository.selectedImageUris.first()
            if (imageUris.isEmpty()) {
                // TODO: Emit a "ShowError" event
                return@launch
            }

            val imageUriStrings: Array<String?> = imageUris.map { it.toString() }.toTypedArray()
            val currentState = _state.value
            val applyWatermark = !isProUser.value && !currentState.removeWatermark
            val imageQualityInt = (currentState.imageQuality * 100).roundToInt()

            val inputData = Data.Builder()
                .putStringArray(PdfGenerationWorker.KEY_IMAGE_URIS, imageUriStrings)
                .putString(PdfGenerationWorker.KEY_PAGE_SIZE, currentState.pageSize.name)
                .putString(PdfGenerationWorker.KEY_ORIENTATION, currentState.orientation.name)
                .putInt(PdfGenerationWorker.KEY_IMAGE_QUALITY, imageQualityInt)

                // --- THIS IS THE MISSING LINE ---
                .putString(PdfGenerationWorker.KEY_SCALE_MODE, currentState.scaleMode.name)

                .putBoolean(PdfGenerationWorker.KEY_SHOW_PAGE_NUMBERS, currentState.showPageNumbers)
                .putBoolean(PdfGenerationWorker.KEY_APPLY_WATERMARK, applyWatermark)
                .putString(PdfGenerationWorker.KEY_OUTPUT_FILENAME, "Pic2PDF_${System.currentTimeMillis()}")
                .build()

            val pdfWorkRequest = OneTimeWorkRequestBuilder<PdfGenerationWorker>()
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(application).enqueue(pdfWorkRequest)

            _events.emit(PdfConfigEvent.PdfGenerationStarted(pdfWorkRequest.id.toString()))
            creationRepository.clear()
        }
    }
}