package com.neopulsar.pic2pdf.ui.navigation

sealed class Screen(val route: String) {
    // Main navigation graph destinations
    data object HomeNav : Screen("home_nav_graph")
    data object MyPdfsNav : Screen("my_pdfs_nav_graph")
    data object CreditsNav : Screen("credits_nav_graph")
    data object SettingsNav : Screen("settings_nav_graph")

    // Screens within the graphs
    data object Home : Screen("home_screen")
    data object MyPdfs : Screen("my_pdfs_screen")
    data object Credits : Screen("credits_screen")
    data object Settings : Screen("settings_screen")

    // Creation and editing flow screens
    data object ImageImport : Screen("image_import_screen")
    data object PdfBuilder : Screen("pdf_builder_screen")
    data object PdfConfig : Screen("pdf_config_screen")
    data object PdfResult : Screen("pdf_result_screen/{pdfId}") {
        fun withArgs(pdfId: Long): String = "pdf_result_screen/$pdfId"
    }

    // Corrected route definition and withArgs helper function
    data object ImageEditor : Screen("image_editor_screen/{imageUri}?originalUri={originalUri}") {
        fun withArgs(safeImageUri: String, originalUri: String): String {
            // The route is constructed by replacing the path part and adding the query part.
            return "image_editor_screen/$safeImageUri?originalUri=$originalUri"
        }
    }

    data object PdfProgress : Screen("pdf_progress_screen/{workId}") {
        fun withArgs(workId: String): String = "pdf_progress_screen/$workId"
    }

    // Other screens
    data object GoPro : Screen("go_pro_screen")
    data object Help : Screen("help_screen")
    data object FeedbackSuccess : Screen("feedback_success_screen")
}