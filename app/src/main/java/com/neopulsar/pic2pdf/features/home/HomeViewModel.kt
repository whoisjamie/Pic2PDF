package com.neopulsar.pic2pdf.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.billing.BillingClientWrapper
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class HomeViewModel(
    pdfRepository: PdfRepository,
    billingClientWrapper: BillingClientWrapper,
    creditRepository: CreditRepository
) : ViewModel() {

    // Expose the pro status directly to the UI
    val isProUser: StateFlow<Boolean> = billingClientWrapper.isProUser

    // Expose the credit balance directly to the UI
    val creditBalance: StateFlow<Int> = creditRepository.creditBalance
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val state: StateFlow<HomeState> = pdfRepository.getRecentPdfsStream()
        .map { entities -> // This map can be heavy
            HomeState(recentPdfs = entities.map { it.toRecentPdfItem() })
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HomeState()
        )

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
        thumbnailPath = this.thumbnailPath,
        creationTimestamp = this.creationTimestamp,
        fileSizeInBytes = this.fileSizeInBytes
    )
}