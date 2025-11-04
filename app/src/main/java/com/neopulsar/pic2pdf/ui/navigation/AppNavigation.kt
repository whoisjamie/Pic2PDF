package com.neopulsar.pic2pdf.ui.navigation

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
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
import com.neopulsar.pic2pdf.features.settings.SettingsScreen

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun AppNavigation() {
    Log.d("AppNavigation", "AppNavigation Composed")
    val navController = rememberNavController()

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
                            Log.d("AppNavigation", "Navigating to ${item.route}")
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
                composable(
                    route = Screen.ImageEditor.route,
                    arguments = listOf(navArgument("imageUri") { type = NavType.StringType })
                ) {
                    ImageEditorScreen(navController = navController)
                }
            }

            navigation(startDestination = Screen.MyPdfs.route, route = Screen.MyPdfsNav.route) {
                composable(Screen.MyPdfs.route) { MyPdfsScreen(navController) }
            }

            navigation(startDestination = Screen.Credits.route, route = Screen.CreditsNav.route) {
                composable(Screen.Credits.route) { CreditsScreen(navController) }
            }

            navigation(startDestination = Screen.Settings.route, route = Screen.SettingsNav.route) {
                composable(Screen.Settings.route) { SettingsScreen(navController) }

                composable(Screen.Help.route) { HelpScreen(navController) }
                composable(Screen.FeedbackSuccess.route) { FeedbackSuccessScreen(navController) }
            }
        }
    }
}