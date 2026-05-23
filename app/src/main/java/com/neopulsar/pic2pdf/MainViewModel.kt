package com.neopulsar.pic2pdf

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.repository.CreditRepository
import com.neopulsar.pic2pdf.core.data.repository.UserPreferencesRepository
import com.neopulsar.pic2pdf.core.model.Theme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
        private val preferencesRepository: UserPreferencesRepository,
        private val creditRepository: CreditRepository
) : ViewModel() {

    val theme: StateFlow<Theme> =
            preferencesRepository.userTheme.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = Theme.SYSTEM
            )

    // null = still loading; false = show onboarding; true = onboarding done
    val onboardingState: StateFlow<Boolean?> =
            preferencesRepository.isOnboardingCompleted.map { it as Boolean? }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = null
            )

    init {
        Log.d("MainViewModel", "init")
        viewModelScope.launch {
            creditRepository.resetIfNewDay()
        }
        viewModelScope.launch {
            preferencesRepository.userLanguage.collect { language ->
                val localeList =
                        if (language.isEmpty()) {
                            androidx.core.os.LocaleListCompat.getEmptyLocaleList()
                        } else {
                            androidx.core.os.LocaleListCompat.forLanguageTags(language)
                        }
                androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(localeList)
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted()
        }
    }
}
