package com.neopulsar.pic2pdf

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.neopulsar.pic2pdf.core.data.CreationRepository
import com.neopulsar.pic2pdf.features.onboarding.OnboardingScreen
import com.neopulsar.pic2pdf.ui.navigation.AppNavigation
import com.neopulsar.pic2pdf.ui.theme.Pic2PDFTheme
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModel()
    private val creationRepository: CreationRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate")
        enableEdgeToEdge()

        splashScreen.setKeepOnScreenCondition { viewModel.onboardingState.value == null }

        val shortcutAction = intent?.getStringExtra("shortcut_action")
        val hasSharedImages = handleSharedIntent(intent)

        setContent {
            val theme by viewModel.theme.collectAsState()
            val onboardingState by viewModel.onboardingState.collectAsState()

            Pic2PDFTheme(userTheme = theme) {
                when (onboardingState) {
                    null -> {} // splash is still visible
                    false -> OnboardingScreen(onComplete = { viewModel.completeOnboarding() })
                    true -> AppNavigation(
                            shortcutAction = shortcutAction,
                            navigateToImageImport = hasSharedImages
                    )
                }
            }
        }
    }

    private fun handleSharedIntent(intent: Intent?): Boolean {
        return when (intent?.action) {
            Intent.ACTION_SEND -> {
                val uri = getSharedUri(intent)
                if (uri != null) {
                    creationRepository.setPendingSharedImages(listOf(uri))
                    true
                } else false
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = getSharedUris(intent)
                if (!uris.isNullOrEmpty()) {
                    creationRepository.setPendingSharedImages(uris)
                    true
                } else false
            }
            else -> false
        }
    }

    @Suppress("DEPRECATION")
    private fun getSharedUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

    @Suppress("DEPRECATION")
    private fun getSharedUris(intent: Intent): List<Uri>? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
        }
}
