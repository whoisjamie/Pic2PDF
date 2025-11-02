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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
        }
    }

    private fun enqueuePdfGeneration() {
        viewModelScope.launch {
            val imageUris = creationRepository.selectedImageUris.first()
            if (imageUris.isEmpty()) {
                return@launch
            }

            // --- THIS IS THE FIX for the array type ---
            val imageUriStrings: Array<String?> = imageUris.map { it.toString() }.toTypedArray()

            val currentState = _state.value
            val applyWatermark = !isProUser.value && !currentState.removeWatermark

            val inputData = Data.Builder()
                // The putStringArray method accepts Array<String>, which now matches.
                .putStringArray(PdfGenerationWorker.KEY_IMAGE_URIS, imageUriStrings)
                .putString(PdfGenerationWorker.KEY_PAGE_SIZE, currentState.pageSize.name)
                .putBoolean(PdfGenerationWorker.KEY_SHOW_PAGE_NUMBERS, currentState.showPageNumbers)
                .putBoolean(PdfGenerationWorker.KEY_APPLY_WATERMARK, applyWatermark) // <-- This now resolves correctly
                .putString(PdfGenerationWorker.KEY_OUTPUT_FILENAME, "Pic2PDF_${System.currentTimeMillis()}")
                // TODO: Pass other new options
                .build()

            val pdfWorkRequest = OneTimeWorkRequestBuilder<PdfGenerationWorker>().setInputData(inputData).build()
            WorkManager.getInstance(application).enqueue(pdfWorkRequest)

            _events.emit(PdfConfigEvent.OnGeneratePdfClicked)
            creationRepository.clear()
        }
    }
}