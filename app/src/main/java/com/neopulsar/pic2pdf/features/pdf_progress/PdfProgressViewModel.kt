package com.neopulsar.pic2pdf.features.pdf_progress

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.neopulsar.pic2pdf.core.worker.PdfGenerationWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import java.util.UUID

class PdfProgressViewModel(
    savedStateHandle: SavedStateHandle,
    application: Application
) : ViewModel() {

    // Get the WorkManager job ID passed as a navigation argument
    private val workId: String = savedStateHandle["workId"]!!
    private val workManager = WorkManager.getInstance(application)

    private val _state = MutableStateFlow(PdfProgressState())
    val state = _state.asStateFlow()

    init {
        observeWorkProgress()
    }

    private fun observeWorkProgress() {
        if (workId.isNotEmpty()) {
            workManager.getWorkInfoByIdFlow(UUID.fromString(workId))
                .onEach { workInfo ->
                    when (workInfo?.state) {
                        WorkInfo.State.RUNNING -> {
                            val progress = workInfo.progress
                            val current = progress.getInt(PdfGenerationWorker.KEY_PROGRESS_CURRENT, 0)
                            val total = progress.getInt(PdfGenerationWorker.KEY_PROGRESS_TOTAL, 1)
                            _state.update { it.copy(currentProgress = current, total = total, isComplete = false) }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            // Get the ID from the worker's output data
                            val resultId = workInfo.outputData.getLong(PdfGenerationWorker.KEY_RESULT_PDF_ID, -1L)
                            _state.update {
                                it.copy(
                                    currentProgress = it.total,
                                    isComplete = true,
                                    resultPdfId = if (resultId != -1L) resultId else null
                                )
                            }
                        }
                        WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                            // TODO: Handle failure/cancellation state in the UI
                        }
                        else -> {
                            // ENQUEUED, BLOCKED, etc.
                        }
                    }
                }
                .launchIn(viewModelScope)
        }
    }

    fun onCancelClicked() {
        workManager.cancelWorkById(UUID.fromString(workId))
    }
}