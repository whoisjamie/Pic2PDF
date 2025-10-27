package com.neopulsar.pic2pdf.features.home

// This will eventually be a data class from our Room database
data class RecentPdfItem(
    val id: Long,
    val name: String,
    val creationDate: String,
    val path: String
)

data class HomeState(
    val recentPdfs: List<RecentPdfItem> = emptyList()
)