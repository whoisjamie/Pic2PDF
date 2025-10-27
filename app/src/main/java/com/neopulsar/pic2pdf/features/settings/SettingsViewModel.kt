package com.neopulsar.pic2pdf.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neopulsar.pic2pdf.core.data.repository.UserPreferencesRepository
import com.neopulsar.pic2pdf.core.model.Theme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val currentTheme: StateFlow<Theme> = preferencesRepository.userTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = Theme.SYSTEM
        )

    fun onThemeChanged(theme: Theme) {
        viewModelScope.launch {
            preferencesRepository.setTheme(theme)
        }
    }
}