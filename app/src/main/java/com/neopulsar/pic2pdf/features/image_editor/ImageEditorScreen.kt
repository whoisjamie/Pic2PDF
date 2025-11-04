@file:Suppress("ComposableExpectedInUiComposable", "COMPOSE_APPLIER_CALL_MISMATCH")

package com.neopulsar.pic2pdf.features.image_editor

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.FilterType
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    navController: NavController,
    viewModel: ImageEditorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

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
                    IconButton(onClick = { viewModel.onEvent(ImageEditorEvent.OnCropClicked, context) }) {
                        Icon(Icons.Default.AspectRatio, contentDescription = stringResource(R.string.cd_perspective_crop))
                    }
                    IconButton(onClick = { viewModel.onEvent(ImageEditorEvent.OnSaveChangesClicked, context) }) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_save_changes))
                    }
                }
            )
        },
        bottomBar = {
            FilterSelectionBar(
                selectedFilter = state.appliedFilter,
                onFilterSelected = { filter ->
                    viewModel.onEvent(ImageEditorEvent.OnFilterSelected(filter), context)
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
                factory = { ctx ->
                    // Factory is called ONCE. Create the view and set listeners.
                    CropImageView(ctx).apply {
                        guidelines = CropImageView.Guidelines.ON_TOUCH
                        setFixedAspectRatio(false)
                        setOnCropImageCompleteListener { _, result ->
                            if (result.isSuccessful && result.uriContent != null) {
                                viewModel.onEvent(ImageEditorEvent.OnCropResult(result.uriContent!!), ctx)
                            }
                        }
                    }
                },
                update = { view ->
                    // Update is called on RECOMPOSITION.
                    // The library's `setImageUriAsync` is non-blocking. The key is to
                    // only call it when the URI in our state *actually changes*.
                    if (view.imageUri != state.displayUri) {
                        view.setImageUriAsync(state.displayUri)
                    }

                    // If the crop trigger in our state is true, we tell the view to crop.
                    if (state.triggerCrop) {
                        view.croppedImageAsync(
                            saveCompressFormat = Bitmap.CompressFormat.JPEG,
                            saveCompressQuality = 95
                        )
                    }
                }
            )
            // Show a scrim and progress bar when a filter is being applied.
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
    val label = filter.name
        .replace('_', ' ')
        .lowercase()
        .replaceFirstChar { it.uppercase() }

    InputChip(
        selected = isSelected,
        onClick = { onFilterSelected(filter) },
        label = { Text(label) }
    )
}
