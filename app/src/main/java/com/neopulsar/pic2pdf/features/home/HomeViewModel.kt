package com.neopulsar.pic2pdf.features.home

import androidx.lifecycle.ViewModel
import com.neopulsar.pic2pdf.core.data.CreationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    // Inject the repository
    private val creationRepository: CreationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state = _state.asStateFlow()

    fun onImagesSelected(uris: List<android.net.Uri>) {
        // Use the repository to set the URIs
        creationRepository.setSelectedUris(uris)
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.CreatePdfClicked -> {
                // This event is now just a signal, handled in the UI
            }
        }
    }
}