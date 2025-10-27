package com.neopulsar.pic2pdf.features.image_editor

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    navController: NavController,
    imageUriString: String,
    viewModel: ImageEditorViewModel = hiltViewModel(),
) {
    val imageUri = remember { imageUriString.toUri() }
    // A state holder to get a reference to the CropImageView instance after it's created.
    var cropImageView: CropImageView? by remember { mutableStateOf(null) }

    // Listen to one-time events from the ViewModel, like navigating back.
    LaunchedEffect(key1 = true) {
        viewModel.events.collectLatest { event ->
            when (event) {
                ImageEditorEvent.SaveComplete -> navController.popBackStack()
                else -> Unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title_edit_image)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_navigate_back))
                    }
                },
                actions = {
                    // This button triggers the async cropping process on the embedded view.
                    IconButton(onClick = {
                        cropImageView?.croppedImageAsync(
                            saveCompressFormat = Bitmap.CompressFormat.JPEG,
                            saveCompressQuality = 95 // High quality for scanned docs
                        )
                    }) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_save_changes))
                    }
                }
            )
        }
    ) { paddingValues ->
        // AndroidView is a composable that can host a traditional Android View.
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            factory = { context ->
                // This block is called only once to create the View.
                CropImageView(context).apply {
                    // Set the image to be edited.
                    setImageUriAsync(imageUri)

                    // Configure the view for perspective cropping.
                    guidelines = CropImageView.Guidelines.ON_TOUCH
                    setFixedAspectRatio(false) // This is the key for freeform/perspective crop.

                    // Set up the listener for when the async crop operation is complete.
                    setOnCropImageCompleteListener { _, result ->
                        val croppedUri = result.uriContent
                        if (result.isSuccessful && croppedUri != null) {
                            viewModel.onEvent(ImageEditorEvent.OnImageCropped(imageUri, croppedUri))
                        }
                    }

                    // Store the created instance in our state holder.
                    cropImageView = this
                }
            }
        )
    }
}