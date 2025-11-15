package com.neopulsar.pic2pdf.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.neopulsar.pic2pdf.features.credits.CreditsScreen
import com.neopulsar.pic2pdf.features.help.FeedbackSuccessScreen
import com.neopulsar.pic2pdf.features.help.HelpScreen
import com.neopulsar.pic2pdf.features.home.HomeScreen
import com.neopulsar.pic2pdf.features.image_editor.ImageEditorScreen
import com.neopulsar.pic2pdf.features.image_import.ImageImportScreen
import com.neopulsar.pic2pdf.features.image_preview.ImagePreviewScreen
import com.neopulsar.pic2pdf.features.my_pdfs.MyPdfsScreen
import com.neopulsar.pic2pdf.features.pdf_config.PdfConfigurationScreen
import com.neopulsar.pic2pdf.features.pdf_progress.PdfProgressScreen
import com.neopulsar.pic2pdf.features.pdf_result.PdfResultScreen
import com.neopulsar.pic2pdf.features.pro.GoProScreen
import com.neopulsar.pic2pdf.features.settings.SettingsScreen

// Data class to represent a bottom navigation item
data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // List of our main navigation destinations for the bottom bar
    val bottomNavItems = listOf(
        BottomNavItem("Home", Icons.Default.Home, Screen.HomeNav.route),
        BottomNavItem("My PDFs", Icons.Default.Folder, Screen.MyPdfsNav.route),
        BottomNavItem("Credits", Icons.Default.CreditCard, Screen.CreditsNav.route),
        BottomNavItem("Settings", Icons.Default.Settings, Screen.SettingsNav.route)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.HomeNav.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            navigation(startDestination = Screen.Home.route, route = Screen.HomeNav.route) {
                composable(Screen.Home.route) { HomeScreen(navController) }
                composable(Screen.ImageImport.route) { ImageImportScreen(navController) }
                composable(Screen.PdfBuilder.route) { ImagePreviewScreen(navController) }
                composable(Screen.PdfConfig.route) { PdfConfigurationScreen(navController) }
                composable(
                    route = Screen.PdfProgress.route,
                    arguments = listOf(navArgument("workId") { type = NavType.StringType })
                ) {
                    PdfProgressScreen(navController = navController)
                }
                composable(
                    route = Screen.PdfResult.route,
                    arguments = listOf(navArgument("pdfId") { type = NavType.LongType })
                ) {
                    PdfResultScreen(navController = navController)
                }
            }

            navigation(startDestination = Screen.MyPdfs.route, route = Screen.MyPdfsNav.route) {
                composable(Screen.MyPdfs.route) { MyPdfsScreen(navController) }
            }

            navigation(startDestination = Screen.Credits.route, route = Screen.CreditsNav.route) {
                composable(Screen.Credits.route) { CreditsScreen(navController) }
                composable(Screen.GoPro.route) { GoProScreen(navController) }
            }

            navigation(startDestination = Screen.Settings.route, route = Screen.SettingsNav.route) {
                composable(Screen.Settings.route) { SettingsScreen(navController) }
                composable(Screen.Help.route) { HelpScreen(navController) }
                composable(Screen.FeedbackSuccess.route) { FeedbackSuccessScreen(navController) }
            }

            composable(Screen.GoPro.route) { GoProScreen(navController) }

            // Updated route to handle the originalUri as a query parameter
            composable(
                route = Screen.ImageEditor.route,
                arguments = listOf(
                    navArgument("imageUri") { type = NavType.StringType },
                    navArgument("originalUri") {
                        type = NavType.StringType
                        nullable = true
                    }
                )
            ) {
                ImageEditorScreen(navController = navController)
            }
        }
    }
}