package com.neopulsar.pic2pdf

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.neopulsar.pic2pdf.ui.navigation.AppNavigation
import com.neopulsar.pic2pdf.ui.theme.Pic2PDFTheme
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate")
        enableEdgeToEdge()
        val shortcutAction = intent?.getStringExtra("shortcut_action")
        setContent {
            val theme by viewModel.theme.collectAsState()
            Pic2PDFTheme(userTheme = theme) { AppNavigation(shortcutAction = shortcutAction) }
        }
    }
}
