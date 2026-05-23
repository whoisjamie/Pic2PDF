package com.neopulsar.pic2pdf.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.features.credits.CreditsScreen
import com.neopulsar.pic2pdf.features.help.FeedbackSuccessScreen
import com.neopulsar.pic2pdf.features.help.HelpScreen
import com.neopulsar.pic2pdf.features.home.HomeScreen
import com.neopulsar.pic2pdf.features.image_import.ImageImportScreen
import com.neopulsar.pic2pdf.features.image_preview.ImagePreviewScreen
import com.neopulsar.pic2pdf.features.my_pdfs.MyPdfsScreen
import com.neopulsar.pic2pdf.features.pdf_annotation.PdfAnnotationScreen
import com.neopulsar.pic2pdf.features.pdf_config.PdfConfigurationScreen
import com.neopulsar.pic2pdf.features.pdf_progress.PdfProgressScreen
import com.neopulsar.pic2pdf.features.pdf_result.PdfResultScreen
import com.neopulsar.pic2pdf.features.pro.GoProScreen
import com.neopulsar.pic2pdf.features.settings.SettingsScreen

data class BottomNavItem(@param:StringRes val labelResId: Int, val icon: ImageVector, val route: String)

@Composable
fun AppNavigation(shortcutAction: String? = null, navigateToImageImport: Boolean = false) {
    val navController = rememberNavController()

    LaunchedEffect(shortcutAction) {
        if (shortcutAction == "create_pdf") {
            navController.navigate(Screen.ImageImport.route)
        }
    }

    LaunchedEffect(navigateToImageImport) {
        if (navigateToImageImport) {
            navController.navigate(Screen.ImageImport.route)
        }
    }
    val bottomNavItems =
            listOf(
                    BottomNavItem(R.string.nav_home, Icons.Default.Home, Screen.HomeNav.route),
                    BottomNavItem(
                            R.string.nav_my_pdfs,
                            Icons.Default.Folder,
                            Screen.MyPdfsNav.route
                    ),
                    BottomNavItem(
                            R.string.nav_credits,
                            Icons.Default.CreditCard,
                            Screen.CreditsNav.route
                    ),
                    BottomNavItem(
                            R.string.nav_settings,
                            Icons.Default.Settings,
                            Screen.SettingsNav.route
                    )
            )

    Scaffold(
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                                selected =
                                        currentDestination?.hierarchy?.any {
                                            it.route == item.route
                                        } == true,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                            item.icon,
                                            contentDescription = stringResource(item.labelResId)
                                    )
                                },
                                label = { Text(stringResource(item.labelResId)) }
                        )
                    }
                }
            }
    ) { innerPadding ->
        NavHost(
                navController = navController,
                startDestination = Screen.HomeNav.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }) + fadeIn() },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }) + fadeOut() },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -1000 }) + fadeIn() },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { 1000 }) + fadeOut() }
        ) {
            // Home Tab's Navigation Graph
            navigation(startDestination = Screen.Home.route, route = Screen.HomeNav.route) {
                composable(Screen.Home.route) { HomeScreen(navController) }
                composable(Screen.ImageImport.route) { ImageImportScreen(navController) }
                composable(Screen.PdfBuilder.route) { ImagePreviewScreen(navController) }
                composable(Screen.PdfConfig.route) { PdfConfigurationScreen(navController) }
                composable(
                        route = Screen.PdfProgress.route,
                        arguments = listOf(navArgument("workId") { type = NavType.StringType })
                ) { PdfProgressScreen(navController) }
                composable(
                        route = Screen.PdfResult.route,
                        arguments = listOf(navArgument("pdfId") { type = NavType.LongType })
                ) { PdfResultScreen(navController) }
            }

            // My PDFs Tab's Navigation Graph
            navigation(startDestination = Screen.MyPdfs.route, route = Screen.MyPdfsNav.route) {
                composable(Screen.MyPdfs.route) { MyPdfsScreen(navController) }
                composable(
                        route = Screen.PdfResult.route,
                        arguments = listOf(navArgument("pdfId") { type = NavType.LongType })
                ) { PdfResultScreen(navController) }
                composable(
                        route = Screen.PdfAnnotation.route,
                        arguments = listOf(navArgument("pdfId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val pdfId = backStackEntry.arguments?.getLong("pdfId") ?: return@composable
                    PdfAnnotationScreen(navController, pdfId)
                }
            }

            // Credits Tab's Navigation Graph
            navigation(startDestination = Screen.Credits.route, route = Screen.CreditsNav.route) {
                composable(Screen.Credits.route) { CreditsScreen(navController) }
                composable(Screen.GoPro.route) { GoProScreen(navController) }
            }

            // Settings Tab's Navigation Graph
            navigation(startDestination = Screen.Settings.route, route = Screen.SettingsNav.route) {
                composable(Screen.Settings.route) { SettingsScreen(navController) }
                composable(Screen.Help.route) { HelpScreen(navController) }
                composable(Screen.FeedbackSuccess.route) { FeedbackSuccessScreen(navController) }
            }
        }
    }
}
