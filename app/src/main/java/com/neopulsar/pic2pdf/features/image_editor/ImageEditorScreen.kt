package com.neopulsar.pic2pdf.features.image_editor

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.FilterType
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    navController: NavController,
    viewModel: ImageEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(key1 = true) {
        viewModel.events.collectLatest { event ->
            if (event == ImageEditorEvent.OnSaveComplete) {
                navController.popBackStack()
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
                    // This button now just sends an event to the ViewModel.
                    IconButton(onClick = { viewModel.onEvent(ImageEditorEvent.OnCropClicked) }) {
                        Icon(Icons.Default.AspectRatio, contentDescription = stringResource(R.string.cd_perspective_crop))
                    }
                    IconButton(onClick = { viewModel.onEvent(ImageEditorEvent.OnSaveChangesClicked) }) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_save_changes))
                    }
                }
            )
        },
        bottomBar = {
            FilterSelectionBar(
                selectedFilter = state.appliedFilter,
                onFilterSelected = { filter ->
                    viewModel.onEvent(ImageEditorEvent.OnFilterSelected(filter))
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    // Factory creates the view instance.
                    CropImageView(context).apply {
                        guidelines = CropImageView.Guidelines.ON_TOUCH
                        setFixedAspectRatio(false)
                        setOnCropImageCompleteListener { _, result ->
                            if (result.isSuccessful && result.uriContent != null) {
                                viewModel.onEvent(ImageEditorEvent.OnCropResult(result.uriContent!!))
                            }
                        }
                    }
                },
                update = { view ->
                    // Update is called on recomposition. This is where we react to state changes.

                    // If the URI has changed (e.g., after a filter), load the new image.
                    // We check if the view's current URI is different to avoid reloading unnecessarily.
                    if (view.imageUri != state.displayUri) {
                        view.setImageUriAsync(state.displayUri)
                    }

                    // If the crop trigger is activated, call the crop method and consume the trigger.
                    if (state.triggerCrop) {
                        view.croppedImageAsync(
                            saveCompressFormat = Bitmap.CompressFormat.JPEG,
                            saveCompressQuality = 95
                        )
                    }
                }
            )
            if (state.isProcessing) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun FilterSelectionBar(
    selectedFilter: FilterType,
    onFilterSelected: (FilterType) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FilterChip(FilterType.NONE, selectedFilter, onFilterSelected)
            FilterChip(FilterType.GRAYSCALE, selectedFilter, onFilterSelected)
            FilterChip(FilterType.BLACK_AND_WHITE, selectedFilter, onFilterSelected)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChip(
    filter: FilterType,
    selectedFilter: FilterType,
    onFilterSelected: (FilterType) -> Unit
) {
    val isSelected = filter == selectedFilter
    val label = filter.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

    InputChip(
        selected = isSelected,
        onClick = { onFilterSelected(filter) },
        label = { Text(label) }
    )
}