package com.neopulsar.pic2pdf.features.pdf_config

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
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
        private val creditRepository: CreditRepository,
        private val application: Application
) : ViewModel() {

        private val _state = MutableStateFlow(PdfConfigState())
        val state = _state.asStateFlow()
        val isProUser = billingClientWrapper.isProUser

        private val _events = MutableSharedFlow<PdfConfigEvent>()
        val events = _events.asSharedFlow()

        init {
                Log.d("PdfConfigViewModel", "init")
                val defaultName = "Scan_${SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())}"
                _state.update { it.copy(outputFilename = defaultName) }
        }

        fun onEvent(event: PdfConfigEvent) {
                Log.d("PdfConfigViewModel", "onEvent: $event")
                when (event) {
                        is PdfConfigEvent.OnPageSizeChanged ->
                                _state.update { it.copy(pageSize = event.pageSize) }
                        is PdfConfigEvent.OnOrientationChanged ->
                                _state.update { it.copy(orientation = event.orientation) }
                        is PdfConfigEvent.OnScaleModeChanged ->
                                _state.update { it.copy(scaleMode = event.scaleMode) }
                        is PdfConfigEvent.OnImageQualityChanged ->
                                _state.update { it.copy(imageQuality = event.quality) }
                        is PdfConfigEvent.OnShowPageNumbersChanged ->
                                _state.update { it.copy(showPageNumbers = event.show) }
                        is PdfConfigEvent.OnRemoveWatermarkChanged ->
                                _state.update { it.copy(removeWatermark = event.remove) }
                        is PdfConfigEvent.OnMarginChanged ->
                                _state.update { it.copy(margin = event.margin) }
                        is PdfConfigEvent.OnDpiChanged -> _state.update { it.copy(dpi = event.dpi) }
                        is PdfConfigEvent.OnFilenameChanged ->
                                _state.update { it.copy(outputFilename = event.filename) }
                        PdfConfigEvent.OnGeneratePdfClicked -> enqueuePdfGeneration()
                        else -> {}
                }
        }

        private fun enqueuePdfGeneration() {
                Log.d("PdfConfigViewModel", "enqueuePdfGeneration")
                viewModelScope.launch {
                        if (!isProUser.first() && creditRepository.creditBalance.first() <= 0) {
                                _events.emit(PdfConfigEvent.ShowOutOfCreditsDialog)
                                return@launch
                        }

                        val imageUris = creationRepository.selectedImageUris.first()
                        if (imageUris.isEmpty()) {
                                Log.w("PdfConfigViewModel", "No image URIs to generate PDF")
                                return@launch
                        }

                        val imageUriStrings: Array<String?> =
                                imageUris.map { it.toString() }.toTypedArray()
                        val currentState = _state.value
                        val applyWatermark = !isProUser.value && !currentState.removeWatermark
                        val imageQualityInt = (currentState.imageQuality * 100).roundToInt()

                        val inputData =
                                Data.Builder()
                                        .putStringArray(
                                                PdfGenerationWorker.KEY_IMAGE_URIS,
                                                imageUriStrings
                                        )
                                        .putInt(PdfGenerationWorker.KEY_PAGE_COUNT, imageUris.size)
                                        .putString(
                                                PdfGenerationWorker.KEY_PAGE_SIZE,
                                                currentState.pageSize.name
                                        )
                                        .putString(
                                                PdfGenerationWorker.KEY_ORIENTATION,
                                                currentState.orientation.name
                                        )
                                        .putInt(
                                                PdfGenerationWorker.KEY_IMAGE_QUALITY,
                                                imageQualityInt
                                        )
                                        .putString(
                                                PdfGenerationWorker.KEY_SCALE_MODE,
                                                currentState.scaleMode.name
                                        )
                                        .putString(
                                                PdfGenerationWorker.KEY_MARGIN,
                                                currentState.margin.name
                                        )
                                        .putString(
                                                PdfGenerationWorker.KEY_DPI,
                                                currentState.dpi.name
                                        )
                                        .putBoolean(
                                                PdfGenerationWorker.KEY_SHOW_PAGE_NUMBERS,
                                                currentState.showPageNumbers
                                        )
                                        .putBoolean(
                                                PdfGenerationWorker.KEY_APPLY_WATERMARK,
                                                applyWatermark
                                        )
                                        .putString(
                                                PdfGenerationWorker.KEY_OUTPUT_FILENAME,
                                                currentState.outputFilename.ifBlank {
                                                    "Scan_${System.currentTimeMillis()}"
                                                }
                                        )
                                        .build()

                        val pdfWorkRequest =
                                OneTimeWorkRequestBuilder<PdfGenerationWorker>()
                                        .setInputData(inputData)
                                        .build()

                        WorkManager.getInstance(application).enqueue(pdfWorkRequest)
                        Log.d(
                                "PdfConfigViewModel",
                                "Enqueued PDF generation worker with ID: ${pdfWorkRequest.id}"
                        )

                        _events.emit(
                                PdfConfigEvent.PdfGenerationStarted(pdfWorkRequest.id.toString())
                        )
                        creationRepository.clear()
                }
        }
}
