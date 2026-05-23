package com.neopulsar.pic2pdf.features.pdf_config

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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

        val firstImageUri = creationRepository.selectedImageUris
                .map { it.firstOrNull() }
                .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        private val _events = MutableSharedFlow<PdfConfigEvent>()
        val events = _events.asSharedFlow()

        init {
                val defaultName = "Scan_${SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())}"
                _state.update { it.copy(outputFilename = defaultName) }
        }

        fun onEvent(event: PdfConfigEvent) {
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
                        is PdfConfigEvent.OnDpiChanged ->
                                _state.update { it.copy(dpi = event.dpi) }
                        is PdfConfigEvent.OnFilenameChanged ->
                                _state.update { it.copy(outputFilename = event.filename) }
                        is PdfConfigEvent.OnAutoEnhanceChanged ->
                                _state.update { it.copy(autoEnhance = event.enable) }
                        is PdfConfigEvent.OnCustomWatermarkChanged ->
                                _state.update { it.copy(customWatermarkText = event.text) }
                        is PdfConfigEvent.OnPasswordChanged ->
                                _state.update { it.copy(pdfPassword = event.password) }
                        is PdfConfigEvent.OnImagesPerPageChanged ->
                                _state.update { it.copy(imagesPerPage = event.value) }
                        is PdfConfigEvent.OnOcrEnabledChanged ->
                                _state.update { it.copy(ocrEnabled = event.enabled) }
                        PdfConfigEvent.OnGeneratePdfClicked -> enqueuePdfGeneration()
                        else -> {}
                }
        }

        private fun enqueuePdfGeneration() {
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

                        val imageUriStrings: Array<String?> = imageUris.map { it.toString() }.toTypedArray()
                        val currentState = _state.value
                        val isPro = isProUser.value
                        val applyWatermark = !isPro && !currentState.removeWatermark
                        val imageQualityInt = (currentState.imageQuality * 100).roundToInt()
                        // Custom watermark only for pro; password only for pro
                        val customWatermark = if (isPro) currentState.customWatermarkText else ""
                        val password = if (isPro) currentState.pdfPassword else ""
                        val autoEnhance = isPro && currentState.autoEnhance

                        val ocrEnabled = isPro && currentState.ocrEnabled

                        val inputData = Data.Builder()
                                .putStringArray(PdfGenerationWorker.KEY_IMAGE_URIS, imageUriStrings)
                                .putInt(PdfGenerationWorker.KEY_PAGE_COUNT, imageUris.size)
                                .putString(PdfGenerationWorker.KEY_PAGE_SIZE, currentState.pageSize.name)
                                .putString(PdfGenerationWorker.KEY_ORIENTATION, currentState.orientation.name)
                                .putInt(PdfGenerationWorker.KEY_IMAGE_QUALITY, imageQualityInt)
                                .putString(PdfGenerationWorker.KEY_SCALE_MODE, currentState.scaleMode.name)
                                .putString(PdfGenerationWorker.KEY_MARGIN, currentState.margin.name)
                                .putString(PdfGenerationWorker.KEY_DPI, currentState.dpi.name)
                                .putBoolean(PdfGenerationWorker.KEY_SHOW_PAGE_NUMBERS, currentState.showPageNumbers)
                                .putBoolean(PdfGenerationWorker.KEY_APPLY_WATERMARK, applyWatermark)
                                .putBoolean(PdfGenerationWorker.KEY_AUTO_ENHANCE, autoEnhance)
                                .putString(PdfGenerationWorker.KEY_CUSTOM_WATERMARK_TEXT, customWatermark)
                                .putString(PdfGenerationWorker.KEY_PASSWORD, password)
                                .putString(PdfGenerationWorker.KEY_IMAGES_PER_PAGE, if (isPro) currentState.imagesPerPage.name else com.neopulsar.pic2pdf.core.model.ImagesPerPage.ONE.name)
                                .putBoolean(PdfGenerationWorker.KEY_OCR_ENABLED, ocrEnabled)
                                .putString(PdfGenerationWorker.KEY_OUTPUT_FILENAME,
                                        currentState.outputFilename.ifBlank { "Scan_${System.currentTimeMillis()}" })
                                .build()

                        val pdfWorkRequest = OneTimeWorkRequestBuilder<PdfGenerationWorker>()
                                .setInputData(inputData)
                                .build()

                        // Unique work: KEEP prevents duplicate workers if user taps Generate twice
                        WorkManager.getInstance(application).enqueueUniqueWork(
                                "pdf_generation",
                                ExistingWorkPolicy.KEEP,
                                pdfWorkRequest
                        )
                        Log.d("PdfConfigViewModel", "Enqueued unique PDF worker: ${pdfWorkRequest.id}")

                        _events.emit(PdfConfigEvent.PdfGenerationStarted(pdfWorkRequest.id.toString()))
                        creationRepository.clear()
                }
        }
}
