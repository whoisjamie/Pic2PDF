package com.neopulsar.pic2pdf.features.pdf_result

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PdfResultState(
        val pdfDetails: GeneratedPdfEntity? = null,
        val isRenameDialogVisible: Boolean = false
)

class PdfResultViewModel(
        savedStateHandle: SavedStateHandle,
        private val pdfRepository: PdfRepository,
        private val application: Application
) : ViewModel() {

    private val pdfId: Long = checkNotNull(savedStateHandle["pdfId"])

    private val _state = MutableStateFlow(PdfResultState())
    val state: StateFlow<PdfResultState> = _state.asStateFlow()

    init {
        Log.d("PdfResultViewModel", "init with pdfId: $pdfId")
        viewModelScope.launch {
            pdfRepository.getPdfStream(pdfId).collect { pdf ->
                Log.d("PdfResultViewModel", "PDF details updated: $pdf")
                _state.update { it.copy(pdfDetails = pdf) }
            }
        }
    }

    fun onRenameClicked() {
        Log.d("PdfResultViewModel", "Rename clicked")
        _state.update { it.copy(isRenameDialogVisible = true) }
    }

    fun onRenameDialogDismiss() {
        Log.d("PdfResultViewModel", "Rename dialog dismissed")
        _state.update { it.copy(isRenameDialogVisible = false) }
    }

    fun onRenameConfirmed(newName: String) {
        Log.d("PdfResultViewModel", "Rename confirmed with new name: $newName")
        viewModelScope.launch {
            state.value.pdfDetails?.let { currentPdf ->
                val sanitizedNewName = newName.removeSuffix(".pdf").trim()
                if (sanitizedNewName.isNotBlank()) {
                    pdfRepository.renamePdf(currentPdf, sanitizedNewName)
                }
            }
            _state.update { it.copy(isRenameDialogVisible = false) }
        }
    }

    fun onOpen() {
        Log.d("PdfResultViewModel", "Open clicked")
        state.value.pdfDetails?.let { pdf ->
            val openIntent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(pdf.fileUri.toUri(), "application/pdf")
                        addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                        Intent.FLAG_ACTIVITY_NEW_TASK
                        )
                    }
            application.startActivity(
                    Intent.createChooser(
                                    openIntent,
                                    application.getString(R.string.action_open_pdf_with)
                            )
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun onShare() {
        Log.d("PdfResultViewModel", "Share clicked")
        state.value.pdfDetails?.let { pdf ->
            val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, pdf.fileUri.toUri())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
            application.startActivity(
                    Intent.createChooser(shareIntent, application.getString(R.string.btn_share_pdf))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun onDelete(onComplete: () -> Unit) {
        Log.d("PdfResultViewModel", "Delete clicked")
        viewModelScope.launch {
            state.value.pdfDetails?.let { pdfToDelete ->
                pdfRepository.deletePdf(pdfToDelete)
                onComplete()
            }
        }
    }
}
