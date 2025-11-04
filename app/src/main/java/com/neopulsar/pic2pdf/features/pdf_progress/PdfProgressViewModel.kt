package com.neopulsar.pic2pdf.features.pdf_progress

import android.app.Application
import android.util.Log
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

    private val workId: String = savedStateHandle["workId"]!!
    private val workManager = WorkManager.getInstance(application)

    private val _state = MutableStateFlow(PdfProgressState())
    val state = _state.asStateFlow()

    init {
        Log.d("PdfProgressViewModel", "init with workId: $workId")
        observeWorkProgress()
    }

    private fun observeWorkProgress() {
        if (workId.isNotEmpty()) {
            workManager.getWorkInfoByIdFlow(UUID.fromString(workId))
                .onEach { workInfo ->
                    Log.d("PdfProgressViewModel", "WorkInfo updated: $workInfo")
                    when (workInfo?.state) {
                        WorkInfo.State.RUNNING -> {
                            val progress = workInfo.progress
                            val current = progress.getInt(PdfGenerationWorker.KEY_PROGRESS_CURRENT, 0)
                            val total = progress.getInt(PdfGenerationWorker.KEY_PROGRESS_TOTAL, 1)
                            Log.d("PdfProgressViewModel", "Progress: $current / $total")
                            _state.update { it.copy(currentProgress = current, total = total, isComplete = false) }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            val resultId = workInfo.outputData.getLong(PdfGenerationWorker.KEY_RESULT_PDF_ID, -1L)
                            Log.d("PdfProgressViewModel", "Work succeeded, result PDF ID: $resultId")
                            _state.update {
                                it.copy(
                                    currentProgress = it.total,
                                    isComplete = true,
                                    resultPdfId = if (resultId != -1L) resultId else null
                                )
                            }
                        }
                        WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                            Log.e("PdfProgressViewModel", "Work failed or was cancelled")
                        }
                        else -> {
                            Log.d("PdfProgressViewModel", "Work in state: ${workInfo?.state}")
                        }
                    }
                }
                .launchIn(viewModelScope)
        }
    }

    fun onCancelClicked() {
        Log.d("PdfProgressViewModel", "Cancel clicked for workId: $workId")
        workManager.cancelWorkById(UUID.fromString(workId))
    }
}