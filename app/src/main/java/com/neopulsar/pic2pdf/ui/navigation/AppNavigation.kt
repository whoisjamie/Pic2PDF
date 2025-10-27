package com.neopulsar.pic2pdf.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.neopulsar.pic2pdf.features.home.HomeScreen
import com.neopulsar.pic2pdf.features.pdfbuilder.PdfBuilderScreen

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
    }
}