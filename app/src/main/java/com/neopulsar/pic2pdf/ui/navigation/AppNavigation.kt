package com.neopulsar.pic2pdf.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.neopulsar.pic2pdf.features.home.HomeScreen
import com.neopulsar.pic2pdf.features.image_editor.ImageEditorScreen
import com.neopulsar.pic2pdf.features.pdfbuilder.PdfBuilderScreen
import com.neopulsar.pic2pdf.features.settings.SettingsScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(route = Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(route = Screen.PdfBuilder.route) {
            PdfBuilderScreen(navController = navController)
        }

        composable(
            route = Screen.ImageEditor.route,
            arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val imageUri = backStackEntry.arguments?.getString("imageUri")
            if (imageUri != null) {
                ImageEditorScreen(
                    navController = navController,
                    imageUriString = imageUri
                )
            }
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(navController = navController)
        }
    }
}