package com.neopulsar.pic2pdf.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home_screen")
    data object PdfBuilder : Screen("pdf_builder_screen")

    // Define the route with a placeholder for the image URI argument
    data object ImageEditor : Screen("image_editor_screen/{imageUri}") {
        // Helper function to build the route with the actual URI
        fun withArgs(imageUri: String): String {
            return "image_editor_screen/$imageUri"
        }
    }

    data object Settings : Screen("settings_screen")
    data object GoPro : Screen("go_pro_screen")
}