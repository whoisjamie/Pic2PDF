package com.neopulsar.pic2pdf.features.image_preview

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.canhub.cropper.CropImageView
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

// 👇 unified state holder
data class CropperState(val show: Boolean, val imageItem: ImageItem? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewScreen(
    navController: NavController,
    viewModel: ImagePreviewViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val haptic = LocalHapticFeedback.current
    val lazyListState = rememberLazyListState()

    // Single state instead of two separate vars
    var cropperState by remember { mutableStateOf(CropperState(show = false, imageItem = null)) }

    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        viewModel.onEvent(ImagePreviewEvent.OnImageReordered(from.index, to.index))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title_reorder_edit)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.action_next)) },
                icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                onClick = {
                    viewModel.onNextClicked()
                    navController.navigate(Screen.PdfConfig.route)
                }
            )
        }
    ) { paddingValues ->

        // When in crop mode, show cropper instead of list
        if (cropperState.show && cropperState.imageItem != null) {
            CropperScreen(
                imageItem = cropperState.imageItem!!,
                onCropped = { newUri ->
                    cropperState.imageItem?.let { viewModel.onImageEdited(it.uri, newUri) }
                    CropperState(show = false)
                },
                onCancel = { CropperState(show = false) }
            )
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(state.images, key = { it.id }) { imageItem ->
                    ReorderableItem(reorderableState, key = imageItem.id) { isDragging ->
                        ImageItemRow(
                            item = imageItem,
                            isDragging = isDragging,
                            reorderableScope = this,
                            onClick = {
                                CropperState(show = true, imageItem = imageItem)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fullscreen embedded CropImageView — no deprecated contract.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CropperScreen(
    imageItem: ImageItem,
    onCropped: (Uri) -> Unit,
    onCancel: () -> Unit
) {
    var cropView: CropImageView? by remember { mutableStateOf(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title_edit_image)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        cropView?.croppedImageAsync(
                            saveCompressFormat = Bitmap.CompressFormat.JPEG,
                            saveCompressQuality = 95
                        )
                    }) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = stringResource(R.string.cd_save_changes)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            factory = { ctx ->
                CropImageView(ctx).apply {
                    setImageUriAsync(imageItem.uri)
                    guidelines = CropImageView.Guidelines.ON_TOUCH
                    setFixedAspectRatio(false)
                    setMultiTouchEnabled(true)

                    setOnCropImageCompleteListener { _, result ->
                        if (result.isSuccessful && result.uriContent != null) {
                            onCropped(result.uriContent!!)
                        }
                    }
                    cropView = this
                }
            }
        )
    }
}

/**
 * Reorderable image row with preview + drag handle.
 */
@Composable
private fun ImageItemRow(
    item: ImageItem,
    isDragging: Boolean,
    reorderableScope: ReorderableCollectionItemScope,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 2.dp,
        label = "elevation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            with(reorderableScope) {
                IconButton(
                    modifier = Modifier.draggableHandle(
                        onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onDragStopped = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    ),
                    onClick = {}
                ) {
                    Icon(Icons.Default.DragHandle, contentDescription = stringResource(R.string.cd_reorder_image))
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Image(
                painter = rememberAsyncImagePainter(model = item.uri),
                contentDescription = stringResource(R.string.cd_selected_image),
                modifier = Modifier.size(64.dp),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = item.uri.lastPathSegment ?: stringResource(R.string.label_image),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
