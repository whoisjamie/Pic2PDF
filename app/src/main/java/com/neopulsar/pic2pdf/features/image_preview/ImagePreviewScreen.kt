package com.neopulsar.pic2pdf.features.image_preview

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewScreen(
        navController: NavController,
        viewModel: ImagePreviewViewModel = koinViewModel()
) {
        val state by viewModel.state.collectAsState()
        val haptic = LocalHapticFeedback.current
        val lazyListState = rememberLazyListState()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(state.isEditError) {
            if (state.isEditError) {
                snackbarHostState.showSnackbar("Could not process image. Please try again.")
                viewModel.onEditErrorDismissed()
            }
        }

        val cropLauncher = rememberLauncherForActivityResult(CropImageContract()) { result ->
            if (result.isSuccessful) {
                result.uriContent?.let { croppedUri ->
                    viewModel.onEvent(ImagePreviewEvent.OnCropResult(croppedUri))
                }
            }
        }

        val reorderableState =
                rememberReorderableLazyListState(lazyListState) { from, to ->
                        viewModel.onEvent(ImagePreviewEvent.OnImageReordered(from.index, to.index))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        if (state.isBottomSheetVisible && state.selectedImageForEdit != null) {
                ModalBottomSheet(
                        onDismissRequest = {
                                viewModel.onEvent(ImagePreviewEvent.OnDismissBottomSheet)
                        },
                        sheetState = sheetState
                ) {
                        Column(
                                modifier =
                                        Modifier.fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                                Image(
                                        painter =
                                                rememberAsyncImagePainter(
                                                        model = state.selectedImageForEdit!!.uri
                                                ),
                                        contentDescription = stringResource(R.string.cd_edit_image),
                                        modifier =
                                                Modifier.fillMaxWidth()
                                                        .height(300.dp)
                                                        .clip(MaterialTheme.shapes.medium),
                                        contentScale = ContentScale.Fit
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                        Button(
                                                onClick = {
                                                        viewModel.onEvent(
                                                                ImagePreviewEvent.OnRotateClicked(
                                                                        state.selectedImageForEdit!!
                                                                )
                                                        )
                                                }
                                        ) {
                                                Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                                        contentDescription = null
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(R.string.action_rotate_90))
                                        }

                                        Button(
                                                onClick = {
                                                        viewModel.onEvent(
                                                                ImagePreviewEvent.OnFilterClicked(
                                                                        state.selectedImageForEdit!!
                                                                )
                                                        )
                                                }
                                        ) {
                                                Icon(
                                                        imageVector = Icons.Default.FilterBAndW,
                                                        contentDescription = null
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(R.string.action_bw_filter))
                                        }

                                        Button(
                                                onClick = {
                                                        cropLauncher.launch(
                                                                CropImageContractOptions(
                                                                        uri = state.selectedImageForEdit!!.uri,
                                                                        cropImageOptions = CropImageOptions(
                                                                                guidelines = CropImageView.Guidelines.ON
                                                                        )
                                                                )
                                                        )
                                                }
                                        ) {
                                                Icon(
                                                        imageVector = Icons.Default.Crop,
                                                        contentDescription = null
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(stringResource(R.string.action_crop))
                                        }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                        }
                }
        }

        Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                        TopAppBar(
                                title = {
                                        Text(stringResource(R.string.screen_title_reorder_images))
                                },
                                navigationIcon = {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                                Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription =
                                                                stringResource(
                                                                        R.string.cd_navigate_back
                                                                )
                                                )
                                        }
                                }
                        )
                },
                floatingActionButton = {
                        ExtendedFloatingActionButton(
                                text = { Text(stringResource(R.string.action_next)) },
                                icon = {
                                        Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null
                                        )
                                },
                                onClick = {
                                        viewModel.onNextClicked()
                                        navController.navigate(Screen.PdfConfig.route)
                                }
                        )
                }
        ) { paddingValues ->
                LazyColumn(
                        state = lazyListState,
                        modifier =
                                Modifier.fillMaxSize()
                                        .padding(paddingValues)
                                        .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                        items(state.images, key = { it.id }) { imageItem ->
                                ReorderableItem(reorderableState, key = imageItem.id) { isDragging
                                        ->
                                        ImageItemRow(
                                                item = imageItem,
                                                isDragging = isDragging,
                                                reorderableScope = this,
                                                onClick = {
                                                        viewModel.onEvent(
                                                                ImagePreviewEvent.OnImageClicked(
                                                                        imageItem
                                                                )
                                                        )
                                                }
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun ImageItemRow(
        item: ImageItem,
        isDragging: Boolean,
        reorderableScope: ReorderableCollectionItemScope,
        onClick: () -> Unit
) {
        val haptic = LocalHapticFeedback.current
        val elevation by
                animateDpAsState(targetValue = if (isDragging) 8.dp else 2.dp, label = "elevation")
        // Animate background color for better visual feedback
        val backgroundColor by
                animateColorAsState(
                        targetValue =
                                if (isDragging) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.surface,
                        label = "backgroundColor"
                )

        Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                onClick = onClick,
                colors =
                        CardDefaults.cardColors(
                                containerColor = backgroundColor
                        ) // Apply animated color
        ) {
                Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        with(reorderableScope) {
                                IconButton(
                                        modifier =
                                                Modifier.draggableHandle(
                                                        onDragStarted = {
                                                                haptic.performHapticFeedback(
                                                                        HapticFeedbackType.LongPress
                                                                )
                                                        },
                                                        onDragStopped = {
                                                                haptic.performHapticFeedback(
                                                                        HapticFeedbackType.LongPress
                                                                )
                                                        }
                                                ),
                                        onClick = {}
                                ) {
                                        Icon(
                                                Icons.Default.DragHandle,
                                                contentDescription =
                                                        stringResource(R.string.cd_reorder_image)
                                        )
                                }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Image(
                                painter = rememberAsyncImagePainter(model = item.uri),
                                contentDescription = stringResource(R.string.cd_selected_image),
                                modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small),
                                contentScale = ContentScale.Crop
                        )

                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(
                                        text = item.uri.lastPathSegment
                                                        ?: stringResource(R.string.label_image),
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                )
                        }
                }
        }
}
