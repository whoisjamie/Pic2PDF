package com.neopulsar.pic2pdf.features.settings

import android.app.Application
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.repository.PdfRepository
import com.neopulsar.pic2pdf.core.data.repository.UserPreferencesRepository
import com.neopulsar.pic2pdf.core.model.Theme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// New state for showing the confirmation dialog
data class SettingsState(
        val showClearDataDialog: Boolean = false,
)

class SettingsViewModel(
        private val preferencesRepository: UserPreferencesRepository,
        private val pdfRepository: PdfRepository,
        private val application: Application,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    val currentTheme: StateFlow<Theme> =
            preferencesRepository.userTheme.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = Theme.SYSTEM
            )

    val currentLanguage: StateFlow<String> =
            preferencesRepository.userLanguage.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = ""
            )

    init {
        // Apply the saved language when ViewModel is created
        viewModelScope.launch {
            preferencesRepository.userLanguage.collect { language ->
                val localeList =
                        if (language.isEmpty()) {
                            LocaleListCompat.getEmptyLocaleList()
                        } else {
                            LocaleListCompat.forLanguageTags(language)
                        }
                AppCompatDelegate.setApplicationLocales(localeList)
            }
        }
    }

    fun onThemeChanged(theme: Theme) {
        viewModelScope.launch { preferencesRepository.setTheme(theme) }
    }

    fun onLanguageChanged(language: String) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            val localeList =
                    if (language.isEmpty()) {
                        LocaleListCompat.getEmptyLocaleList()
                    } else {
                        LocaleListCompat.forLanguageTags(language)
                    }
            AppCompatDelegate.setApplicationLocales(localeList)
        }
    }

    fun onClearDataClicked() {
        _state.update { it.copy(showClearDataDialog = true) }
    }

    fun onClearDataConfirmed() {
        viewModelScope.launch {
            pdfRepository.clearHistory()
            _state.update { it.copy(showClearDataDialog = false) }
        }
    }

    fun onClearDataDismissed() {
        _state.update { it.copy(showClearDataDialog = false) }
    }

    fun onPrivacyPolicyClicked() {
        val intent =
                Intent(
                        Intent.ACTION_VIEW,
                        "https://doc-hosting.flycricket.io/pic2pdf-privacy-policy/85abf473-c168-4716-be14-d5db52de9388/privacy".toUri()
                )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        application.startActivity(intent)
    }

    fun onRateUsClicked() {
        val intent =
                Intent(Intent.ACTION_VIEW, "market://details?id=${application.packageName}".toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            application.startActivity(intent)
        } catch (_: Exception) {
            // Fallback to web browser if Play Store is not installed
            val webIntent =
                    Intent(
                            Intent.ACTION_VIEW,
                            "https://play.google.com/store/apps/details?id=${application.packageName}".toUri()
                    )
            webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            application.startActivity(webIntent)
        }
    }
}
