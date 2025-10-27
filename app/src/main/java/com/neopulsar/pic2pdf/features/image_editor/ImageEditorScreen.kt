package com.neopulsar.pic2pdf.features.image_editor

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    navController: NavController,
    imageUriString: String,
    viewModel: ImageEditorViewModel = hiltViewModel()
) {
    val originalUri = remember { imageUriString.toUri() }
    var cropImageView: CropImageView? by remember { mutableStateOf(null) }
    var croppedUri by remember { mutableStateOf(originalUri) }

    LaunchedEffect(Unit) {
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
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    // Crop action button
                    IconButton(onClick = {
                        cropImageView?.croppedImageAsync(
                            saveCompressFormat = Bitmap.CompressFormat.JPEG
                        )
                    }) {
                        Icon(
                            Icons.Default.Crop,
                            contentDescription = stringResource(R.string.cd_crop_image)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AndroidView(
                factory = { context ->
                    CropImageView(context).apply {
                        setImageUriAsync(originalUri)
                        guidelines = CropImageView.Guidelines.ON
                        setOnCropImageCompleteListener { _, result ->
                            result.uriContent?.let { resultUri ->
                                croppedUri = resultUri
                                viewModel.onEvent(
                                    ImageEditorEvent.OnImageCropped(originalUri, resultUri)
                                )
                            }
                        }
                        cropImageView = this
                    }
                },
                update = { view ->
                    // update crop view if image changes
                    view.setImageUriAsync(croppedUri)
                },
                modifier = Modifier.fillMaxSize()
            )

            // Optional background preview if crop view not ready
            if (cropImageView == null) {
                Image(
                    painter = rememberAsyncImagePainter(model = originalUri),
                    contentDescription = "Image Preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
