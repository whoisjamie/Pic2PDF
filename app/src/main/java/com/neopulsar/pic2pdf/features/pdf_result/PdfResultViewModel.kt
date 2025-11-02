package com.neopulsar.pic2pdf.features.pdf_result

import android.app.Application
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update // <-- added import

/**
 * Represents the UI state of the PDF Result screen.
 */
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

    // Internal mutable state for dialog visibility, etc.
    private val _state = MutableStateFlow(PdfResultState())
    val state: StateFlow<PdfResultState> = _state.asStateFlow()

    init {
        // Observe changes to this specific PDF in the database
        viewModelScope.launch {
            pdfRepository.getPdfStream(pdfId)
                .collect { pdf ->
                    _state.update { it.copy(pdfDetails = pdf) }
                }
        }
    }

    // --- RENAME HANDLING ---

    fun onRenameClicked() {
        _state.update { it.copy(isRenameDialogVisible = true) }
    }

    fun onRenameDialogDismiss() {
        _state.update { it.copy(isRenameDialogVisible = false) }
    }

    fun onRenameConfirmed(newName: String) {
        viewModelScope.launch {
            state.value.pdfDetails?.let { currentPdf ->
                val sanitizedNewName = newName.removeSuffix(".pdf").trim()
                if (sanitizedNewName.isNotBlank()) {
                    pdfRepository.renamePdf(currentPdf, sanitizedNewName)
                }
            }
            // Close the dialog regardless of result
            _state.update { it.copy(isRenameDialogVisible = false) }
        }
    }

    // --- EXISTING FUNCTIONS ---

    fun onOpen() {
        state.value.pdfDetails?.let { pdf ->
            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(pdf.fileUri.toUri(), "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            application.startActivity(
                Intent.createChooser(openIntent, "Open PDF with...")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun onShare() {
        state.value.pdfDetails?.let { pdf ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdf.fileUri.toUri())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            application.startActivity(
                Intent.createChooser(shareIntent, "Share PDF...")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun onDelete(onComplete: () -> Unit) {
        viewModelScope.launch {
            state.value.pdfDetails?.let { pdfToDelete ->
                pdfRepository.deletePdf(pdfToDelete)
                onComplete()
            }
        }
    }
}
