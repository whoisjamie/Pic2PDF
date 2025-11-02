package com.neopulsar.pic2pdf.features.my_pdfs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class SortOrder {
    DATE_DESC, // Newest first
    NAME_ASC,  // A-Z
    SIZE_DESC  // Largest first
}

// We can reuse the RecentPdfItem from the home feature if we move it to a common location,
// but for now, we'll create a dedicated model for this screen.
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
    // Helper function to convert back to an entity for deletion
    fun toEntity() = GeneratedPdfEntity(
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

class MyPdfsViewModel(
    private val pdfRepository: PdfRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MyPdfsState())
    val state = _state.asStateFlow()

    init {
        // We combine the raw data with our sort order state to create a sorted list
        pdfRepository.getRecentPdfsStream()
            .combine(_state) { pdfs, currentState ->
                val mappedPdfs = pdfs.map { it.toMyPdfItem() }
                // Apply sorting
                when (currentState.sortOrder) {
                    SortOrder.DATE_DESC -> mappedPdfs.sortedByDescending { it.creationTimestamp }
                    SortOrder.NAME_ASC -> mappedPdfs.sortedBy { it.name }
                    SortOrder.SIZE_DESC -> mappedPdfs.sortedByDescending { it.fileSizeInBytes }
                }
            }
            .onEach { sortedPdfs ->
                _state.update { it.copy(allPdfs = sortedPdfs) }
            }
            .launchIn(viewModelScope)
    }
    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun onDelete(item: MyPdfItem) {
        viewModelScope.launch {
            pdfRepository.deletePdf(item.toEntity())
        }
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