package com.neopulsar.pic2pdf.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class HomeViewModel(
    private val creationRepository: CreationRepository,
    private val pdfRepository: PdfRepository,
    billingClientWrapper: BillingClientWrapper
) : ViewModel() {

    // Expose the pro status directly to the UI
    val isProUser: StateFlow<Boolean> = billingClientWrapper.isProUser

    val state: StateFlow<HomeState> = pdfRepository.getRecentPdfsStream()
        .map { entities ->
            HomeState(recentPdfs = entities.map { it.toRecentPdfItem() })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HomeState()
        )

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.CreatePdfClicked -> {
                // This is now just a signal handled by the UI
            }
            is HomeEvent.DeletePdfClicked -> {
                viewModelScope.launch {
                    val entityToDelete = GeneratedPdfEntity(
                        id = event.item.id,
                        fileName = event.item.name,
                        fileUri = event.item.uriString,
                        creationTimestamp = event.item.creationTimestamp,
                        fileSizeInBytes = event.item.fileSizeInBytes
                    )
                    pdfRepository.deletePdf(entityToDelete)
                }
            }
        }
    }

    fun onImagesSelected(uris: List<android.net.Uri>) {
        creationRepository.setSelectedUris(uris)
    }
}


/**
 * Updated mapping function to provide more human-readable relative dates.
 */
private fun GeneratedPdfEntity.toRecentPdfItem(): RecentPdfItem {
    val creationDate = Date(this.creationTimestamp)
    val now = Date()
    val diff = now.time - creationDate.time

    val relativeDate = when {
        TimeUnit.MILLISECONDS.toDays(diff) == 0L -> "Today"
        TimeUnit.MILLISECONDS.toDays(diff) == 1L -> "Yesterday"
        else -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(creationDate)
    }

    val sizeKb = this.fileSizeInBytes / 1024
    val sizeStr = if (sizeKb > 1024) {
        "${sizeKb / 1024} MB"
    } else {
        "$sizeKb KB"
    }

    return RecentPdfItem(
        id = this.id,
        name = this.fileName,
        creationDate = relativeDate,
        fileSize = sizeStr,
        uriString = this.fileUri,
        creationTimestamp = this.creationTimestamp,
        fileSizeInBytes = this.fileSizeInBytes
    )
}