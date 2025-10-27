package com.neopulsar.pic2pdf.core.data

import android.net.Uri
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

// This annotation makes the repository live as long as the Activity.
// Perfect for a "session" that spans multiple screens.
@ActivityRetainedScoped
class InMemoryCreationRepository @Inject constructor() : CreationRepository {

    private val _selectedImageUris = MutableStateFlow<List<Uri>>(emptyList())
    override val selectedImageUris = _selectedImageUris.asStateFlow()

    override fun setSelectedUris(uris: List<Uri>) {
        _selectedImageUris.value = uris
    }

    override fun clear() {
        _selectedImageUris.value = emptyList()
    }
}