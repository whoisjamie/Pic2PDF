package com.neopulsar.pic2pdf.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home_screen")
    data object PdfBuilder : Screen("pdf_builder_screen")
    // We will add more screens like ImageEditor here later.
}