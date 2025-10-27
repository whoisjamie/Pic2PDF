package com.neopulsar.pic2pdf.features.home

sealed class HomeEvent {
    data object CreatePdfClicked : HomeEvent()
}