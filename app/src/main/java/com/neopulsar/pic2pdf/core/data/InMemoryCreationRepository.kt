package com.neopulsar.pic2pdf.core.data

import android.net.Uri
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    /**
     * Finds an image by its old URI and replaces it with the new URI.
     * This is how the editor will update the list that the builder screen is observing.
     */
    override fun updateImageUri(oldUri: Uri, newUri: Uri) {
        _selectedImageUris.update { currentList ->
            currentList.map { uri ->
                if (uri == oldUri) newUri else uri
            }
        }
    }

    override fun clear() {
        _selectedImageUris.value = emptyList()
    }
}