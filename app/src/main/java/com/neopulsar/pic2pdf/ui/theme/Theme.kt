@file:Suppress("DEPRECATION")

package com.neopulsar.pic2pdf.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.neopulsar.pic2pdf.core.model.Theme

private val DarkColorScheme =
        darkColorScheme(
                primary = AppPrimary,
                onPrimary = Color.White,
                secondary = AppSecondary,
                onSecondary = Color.Black,
                tertiary = AppSecondary,
                onTertiary = Color.Black,
                background = BackgroundDark,
                onBackground = TextPrimaryDark,
                surface = CardDark,
                onSurface = TextPrimaryDark,
                surfaceVariant = ChipDark,
                onSurfaceVariant = TextSecondaryDark,
                outline = OutlineDark,
                error = Destructive,
                onError = Color.White
        )

private val LightColorScheme =
        lightColorScheme(
                primary = AppPrimary,
                onPrimary = Color.White,
                secondary = AppSecondary,
                onSecondary = Color.Black,
                tertiary = AppSecondary,
                onTertiary = Color.Black,
                background = BackgroundLight,
                onBackground = TextPrimaryLight,
                surface = CardLight,
                onSurface = TextPrimaryLight,
                surfaceVariant = ChipLight,
                onSurfaceVariant = TextSecondaryLight,
                outline = OutlineLight,
                error = Destructive,
                onError = Color.White
        )

@Composable
fun Pic2PDFTheme(
        userTheme: Theme = Theme.SYSTEM,
        dynamicColor: Boolean = true,
        content: @Composable () -> Unit
) {

    val darkTheme =
            when (userTheme) {
                Theme.LIGHT -> false
                Theme.DARK -> true
                Theme.SYSTEM -> isSystemInDarkTheme()
            }

    val colorScheme =
            when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    val context = LocalContext.current
                    if (darkTheme) dynamicDarkColorScheme(context)
                    else dynamicLightColorScheme(context)
                }
                darkTheme -> DarkColorScheme
                else -> LightColorScheme
            }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window

            // Use the modern controller API
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme

            // 👇 Best-practice color handling
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }

            // 👇 Safe fallback for color (deprecated, but wrapped)
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.primary.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.background.toArgb()
        }
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
