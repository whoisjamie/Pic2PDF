package com.neopulsar.pic2pdf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.neopulsar.pic2pdf.ui.navigation.AppNavigation
import com.neopulsar.pic2pdf.ui.theme.Pic2PDFTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Pic2PDFTheme {
                AppNavigation()
            }
        }
    }
}