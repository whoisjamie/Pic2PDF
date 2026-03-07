package com.neopulsar.pic2pdf.features.my_pdfs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOrder {
    DATE_DESC, // Newest first
    NAME_ASC, // A-Z
    SIZE_DESC // Largest first
}

data class MyPdfItem(
        val id: Long,
        val name: String,
        val formattedSize: String,
        val formattedDate: String,
        val uriString: String,
        val thumbnailPath: String?,
        val creationTimestamp: Long,
        val fileSizeInBytes: Long
) {
    fun toEntity() =
            GeneratedPdfEntity(
                    id = this.id,
                    fileName = this.name,
                    fileUri = this.uriString,
                    thumbnailPath = this.thumbnailPath,
                    creationTimestamp = this.creationTimestamp,
                    fileSizeInBytes = this.fileSizeInBytes
            )
}

data class MyPdfsState(
        val allPdfs: List<MyPdfItem> = emptyList(),
        val searchQuery: String = "",
        val sortOrder: SortOrder = SortOrder.DATE_DESC,
        val isSortSheetVisible: Boolean = false
)

class MyPdfsViewModel(private val pdfRepository: PdfRepository) : ViewModel() {

    private val _state = MutableStateFlow(MyPdfsState())
    val state = _state.asStateFlow()

    // --- Temporarily holds the last deleted item for the Undo action ---
    private var recentlyDeletedPdf: MyPdfItem? = null

    init {
        pdfRepository
                .getRecentPdfsStream()
                .combine(_state) { pdfs, currentState ->
                    val mappedPdfs = pdfs.map { it.toMyPdfItem() }
                    when (currentState.sortOrder) {
                        SortOrder.DATE_DESC ->
                                mappedPdfs.sortedByDescending { it.creationTimestamp }
                        SortOrder.NAME_ASC -> mappedPdfs.sortedBy { it.name }
                        SortOrder.SIZE_DESC -> mappedPdfs.sortedByDescending { it.fileSizeInBytes }
                    }
                }
                .onEach { sortedPdfs -> _state.update { it.copy(allPdfs = sortedPdfs) } }
                .launchIn(viewModelScope)
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun onDelete(item: MyPdfItem) {
        viewModelScope.launch { pdfRepository.deletePdf(item.toEntity()) }
    }

    fun onUndoDelete(item: MyPdfItem) {
        viewModelScope.launch { pdfRepository.insertPdf(item.toEntity()) }
    }

    fun onDeleteConfirmed(item: MyPdfItem) {
        viewModelScope.launch { pdfRepository.deletePdfFiles(item.toEntity()) }
    }

    fun onSortClicked() {
        _state.update { it.copy(isSortSheetVisible = true) }
    }

    fun onDismissSortSheet() {
        _state.update { it.copy(isSortSheetVisible = false) }
    }

    fun onSortOrderChanged(sortOrder: SortOrder) {
        _state.update { it.copy(sortOrder = sortOrder, isSortSheetVisible = false) }
    }
}

private fun GeneratedPdfEntity.toMyPdfItem(): MyPdfItem {
    val date = Date(this.creationTimestamp)
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val sizeKb = this.fileSizeInBytes / 1024
    val sizeStr = if (sizeKb > 1024) "${sizeKb / 1024} MB" else "$sizeKb KB"

    return MyPdfItem(
            id = this.id,
            name = this.fileName,
            formattedSize = sizeStr,
            formattedDate = "Created: ${dateFormat.format(date)}",
            uriString = this.fileUri,
            thumbnailPath = this.thumbnailPath,
            creationTimestamp = this.creationTimestamp,
            fileSizeInBytes = this.fileSizeInBytes
    )
}
