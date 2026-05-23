package com.neopulsar.pic2pdf.features.my_pdfs

import android.app.Application
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.SortOrderPreferences
import com.neopulsar.pic2pdf.core.image.ThumbnailGenerator
import com.neopulsar.pic2pdf.core.pdf.PdfCompressor
import com.neopulsar.pic2pdf.core.pdf.PdfMerger
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOrder {
    DATE_DESC,
    NAME_ASC,
    SIZE_DESC
}

data class MyPdfItem(
        val id: Long,
        val name: String,
        val formattedSize: String,
        val formattedDate: String,
        val uriString: String,
        val thumbnailPath: String?,
        val creationTimestamp: Long,
        val fileSizeInBytes: Long,
        val pageCount: Int,
        val isFavorite: Boolean = false
) {
    fun toEntity() =
            GeneratedPdfEntity(
                    id = this.id,
                    fileName = this.name,
                    fileUri = this.uriString,
                    thumbnailPath = this.thumbnailPath,
                    creationTimestamp = this.creationTimestamp,
                    fileSizeInBytes = this.fileSizeInBytes,
                    pageCount = this.pageCount,
                    isFavorite = this.isFavorite
            )
}

data class MyPdfsState(
        val allPdfs: List<MyPdfItem> = emptyList(),
        val searchQuery: String = "",
        val sortOrder: SortOrder = SortOrder.DATE_DESC,
        val isSortSheetVisible: Boolean = false,
        val renameTarget: MyPdfItem? = null,
        // Multi-select
        val selectedIds: Set<Long> = emptySet(),
        val isSelectionMode: Boolean = false,
        // Merge state
        val isMergeDialogVisible: Boolean = false,
        val isBatchRenameDialogVisible: Boolean = false,
        val isBatchDeleteDialogVisible: Boolean = false,
        val isMerging: Boolean = false,
        val mergedPdfId: Long? = null,
        val mergeError: Boolean = false,
        // Compress state
        val isCompressDialogVisible: Boolean = false,
        val compressTarget: MyPdfItem? = null,
        val isCompressing: Boolean = false,
        val compressError: Boolean = false,
        val compressedPdfId: Long? = null
) {
    val selectedCount get() = selectedIds.size
}

class MyPdfsViewModel(
        private val pdfRepository: PdfRepository,
        private val sortOrderPreferences: SortOrderPreferences,
        private val thumbnailGenerator: ThumbnailGenerator,
        private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(MyPdfsState())
    val state = _state.asStateFlow()

    private var recentlyDeletedPdf: MyPdfItem? = null
    private val pdfMerger = PdfMerger()

    init {
        viewModelScope.launch {
            sortOrderPreferences.sortOrder.collect { saved ->
                val order = runCatching { SortOrder.valueOf(saved) }.getOrDefault(SortOrder.DATE_DESC)
                _state.update { it.copy(sortOrder = order) }
            }
        }

        pdfRepository
                .getRecentPdfsStream()
                .combine(_state.map { it.sortOrder }.distinctUntilChanged()) { pdfs, sortOrder ->
                    val mappedPdfs = pdfs.map { it.toMyPdfItem() }
                    val sorted = when (sortOrder) {
                        SortOrder.DATE_DESC -> mappedPdfs.sortedByDescending { it.creationTimestamp }
                        SortOrder.NAME_ASC -> mappedPdfs.sortedBy { it.name }
                        SortOrder.SIZE_DESC -> mappedPdfs.sortedByDescending { it.fileSizeInBytes }
                    }
                    // Favorites always float to the top within their group
                    sorted.sortedByDescending { it.isFavorite }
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
        viewModelScope.launch { sortOrderPreferences.setSortOrder(sortOrder.name) }
    }

    fun onRenameClicked(item: MyPdfItem) {
        _state.update { it.copy(renameTarget = item) }
    }

    fun onRenameDismissed() {
        _state.update { it.copy(renameTarget = null) }
    }

    fun onRenameConfirmed(newName: String) {
        val target = _state.value.renameTarget ?: return
        _state.update { it.copy(renameTarget = null) }
        viewModelScope.launch { pdfRepository.renamePdf(target.toEntity(), newName) }
    }

    // ────────────────── Multi-select ────────────────────────────────────

    fun onEnterSelectionMode(item: MyPdfItem) {
        _state.update { it.copy(isSelectionMode = true, selectedIds = setOf(item.id)) }
    }

    fun onToggleSelection(item: MyPdfItem) {
        _state.update { s ->
            val newIds = if (item.id in s.selectedIds) s.selectedIds - item.id
                         else s.selectedIds + item.id
            val stillInSelection = newIds.isNotEmpty()
            s.copy(selectedIds = newIds, isSelectionMode = stillInSelection)
        }
    }

    fun onExitSelectionMode() {
        _state.update { it.copy(isSelectionMode = false, selectedIds = emptySet()) }
    }

    // ────────────────── Batch delete ───────────────────────────────────

    fun onBatchDeleteClicked() {
        _state.update { it.copy(isBatchDeleteDialogVisible = true) }
    }

    fun onBatchDeleteDismissed() {
        _state.update { it.copy(isBatchDeleteDialogVisible = false) }
    }

    fun onBatchDeleteConfirmed() {
        val selected = _state.value.allPdfs.filter { it.id in _state.value.selectedIds }
        _state.update { it.copy(isBatchDeleteDialogVisible = false, isSelectionMode = false, selectedIds = emptySet()) }
        viewModelScope.launch {
            selected.forEach { item ->
                pdfRepository.deletePdf(item.toEntity())
                pdfRepository.deletePdfFiles(item.toEntity())
            }
        }
    }

    // ────────────────── Batch rename ───────────────────────────────────

    fun onBatchRenameClicked() {
        _state.update { it.copy(isBatchRenameDialogVisible = true) }
    }

    fun onBatchRenameDismissed() {
        _state.update { it.copy(isBatchRenameDialogVisible = false) }
    }

    fun onBatchRenameConfirmed(baseName: String) {
        val selected = _state.value.allPdfs.filter { it.id in _state.value.selectedIds }
        _state.update { it.copy(isBatchRenameDialogVisible = false, isSelectionMode = false, selectedIds = emptySet()) }
        viewModelScope.launch {
            selected.forEachIndexed { index, item ->
                val newName = "${baseName}_${index + 1}"
                pdfRepository.renamePdf(item.toEntity(), newName)
            }
        }
    }

    // ────────────────── Merge PDFs ──────────────────────────────────────

    fun onMergeClicked() {
        _state.update { it.copy(isMergeDialogVisible = true) }
    }

    fun onMergeDismissed() {
        _state.update { it.copy(isMergeDialogVisible = false) }
    }

    fun onMergeError() {
        _state.update { it.copy(mergeError = false) }
    }

    fun onMergeConfirmed(outputName: String) {
        val selected = _state.value.allPdfs.filter { it.id in _state.value.selectedIds }
        if (selected.size < 2) return
        _state.update { it.copy(isMergeDialogVisible = false, isMerging = true, mergedPdfId = null, mergeError = false) }

        viewModelScope.launch {
            val sourceUris = selected.map { it.uriString.toUri() }
            val ctx = application.applicationContext

            pdfMerger.merge(ctx, sourceUris, outputName)
                    .onSuccess { mergedUri ->
                        val thumbnailPath = runCatching { thumbnailGenerator.createThumbnail(ctx, mergedUri) }.getOrNull()
                        val fileSize = runCatching {
                            ctx.contentResolver.openFileDescriptor(mergedUri, "r")?.use { it.statSize } ?: 0L
                        }.getOrDefault(0L)
                        val pageCount = selected.sumOf { it.pageCount }

                        val entity = GeneratedPdfEntity(
                                fileName = "$outputName.pdf",
                                fileUri = mergedUri.toString(),
                                thumbnailPath = thumbnailPath,
                                creationTimestamp = System.currentTimeMillis(),
                                fileSizeInBytes = fileSize,
                                pageCount = pageCount
                        )
                        val newId = pdfRepository.insertPdf(entity)
                        _state.update { it.copy(isMerging = false, mergedPdfId = newId, isSelectionMode = false, selectedIds = emptySet()) }
                    }
                    .onFailure { error ->
                        error.printStackTrace()
                        _state.update { it.copy(isMerging = false, mergeError = true) }
                    }
        }
    }

    fun onMergedPdfConsumed() {
        _state.update { it.copy(mergedPdfId = null) }
    }

    // ────────────────── Favorites ──────────────────────────────────────

    fun onFavoriteToggled(item: MyPdfItem) {
        viewModelScope.launch {
            pdfRepository.setFavorite(item.id, !item.isFavorite)
        }
    }

    // ────────────────── Compress PDF ────────────────────────────────────

    fun onCompressClicked(item: MyPdfItem) {
        _state.update { it.copy(isCompressDialogVisible = true, compressTarget = item) }
    }

    fun onCompressDismissed() {
        _state.update { it.copy(isCompressDialogVisible = false, compressTarget = null) }
    }

    fun onCompressError() {
        _state.update { it.copy(compressError = false) }
    }

    fun onCompressedPdfConsumed() {
        _state.update { it.copy(compressedPdfId = null) }
    }

    fun onCompressConfirmed(quality: Int) {
        val target = _state.value.compressTarget ?: return
        _state.update { it.copy(isCompressDialogVisible = false, isCompressing = true, compressTarget = null) }
        viewModelScope.launch {
            val ctx = application.applicationContext
            val baseName = target.name.removeSuffix(".pdf") + "_compressed"
            PdfCompressor().compress(ctx, target.uriString.toUri(), quality, baseName)
                    .onSuccess { (newUri, pageCount) ->
                        val thumbnailPath = runCatching { thumbnailGenerator.createThumbnail(ctx, newUri) }.getOrNull()
                        val fileSize = runCatching {
                            ctx.contentResolver.openFileDescriptor(newUri, "r")?.use { it.statSize } ?: 0L
                        }.getOrDefault(0L)
                        val entity = GeneratedPdfEntity(
                                fileName = "$baseName.pdf",
                                fileUri = newUri.toString(),
                                thumbnailPath = thumbnailPath,
                                creationTimestamp = System.currentTimeMillis(),
                                fileSizeInBytes = fileSize,
                                pageCount = pageCount
                        )
                        val newId = pdfRepository.insertPdf(entity)
                        _state.update { it.copy(isCompressing = false, compressedPdfId = newId) }
                    }
                    .onFailure { e ->
                        e.printStackTrace()
                        _state.update { it.copy(isCompressing = false, compressError = true) }
                    }
        }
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
            fileSizeInBytes = this.fileSizeInBytes,
            pageCount = this.pageCount,
            isFavorite = this.isFavorite
    )
}
