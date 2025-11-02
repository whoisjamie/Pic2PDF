package com.neopulsar.pic2pdf.features.home

data class RecentPdfItem(
    val id: Long,
    val name: String,

    // This is now the formatted string for display
    val creationDate: String,
    val fileSize: String,
    val uriString: String,
    val thumbnailPath: String?,
    val creationTimestamp: Long,
    val fileSizeInBytes: Long
)

data class HomeState(
    val recentPdfs: List<RecentPdfItem> = emptyList()
)