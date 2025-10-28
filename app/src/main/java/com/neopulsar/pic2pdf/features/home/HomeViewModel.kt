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

class HomeViewModel(
    private val creationRepository: CreationRepository,
    private val pdfRepository: PdfRepository,
    billingClientWrapper: BillingClientWrapper
) : ViewModel() {

    val isProUser = billingClientWrapper.isProUser

    // This is a more advanced and efficient way to convert a Flow to a StateFlow.
    // It maps the database entities to our UI state model and only stays active
    // when the UI is visible.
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
                    // We need a way to convert our UI model back to an entity to delete it.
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
 * An extension function to map our database entity to the UI state model.
 * This keeps the mapping logic clean and reusable.
 */
private fun GeneratedPdfEntity.toRecentPdfItem(): RecentPdfItem {
    val date = Date(this.creationTimestamp)
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    val sizeKb = this.fileSizeInBytes / 1024
    val sizeStr = if (sizeKb > 1024) {
        "${sizeKb / 1024} MB"
    } else {
        "$sizeKb KB"
    }

    return RecentPdfItem(
        id = this.id,
        name = this.fileName,
        creationDate = dateFormat.format(date),
        fileSize = sizeStr,
        uriString = this.fileUri,
        // Store these for the delete operation
        creationTimestamp = this.creationTimestamp,
        fileSizeInBytes = this.fileSizeInBytes
    )
}