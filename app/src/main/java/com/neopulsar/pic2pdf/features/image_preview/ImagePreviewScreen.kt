package com.neopulsar.pic2pdf.features.image_preview

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import kotlinx.coroutines.flow.collectLatest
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

    // Listen for one-time navigation events from the ViewModel
    LaunchedEffect(Unit) {
        viewModel.navigationEvent.collectLatest { event ->
            when (event) {
                is ImagePreviewNavigationEvent.NavigateToEditor -> {
                    // Navigate using the safe withArgs helper
                    val route = Screen.ImageEditor.withArgs(
                        safeImageUri = Uri.encode(event.safeImageUri.toString()),
                        originalUri = Uri.encode(event.originalUri.toString())
                    )
                    navController.navigate(route)
                }
            }
        }
    }

    // This is the callback that ImageEditorScreen will use to return its result.
    // It finds the current screen's SavedStateHandle and sets the result.
    val onImageEdited: (originalUri: Uri, newUri: Uri) -> Unit = { originalUri, newUri ->
        viewModel.applyEditorResult(originalUri, newUri)
    }

    // Now, let's check for the result when we come back to this screen.
    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    LaunchedEffect(savedStateHandle) {
        if (savedStateHandle?.contains("edited_image_uri") == true) {
            val originalUri = savedStateHandle.get<String>("original_image_uri")?.let { Uri.parse(it) }
            val newUri = savedStateHandle.get<String>("edited_image_uri")?.let { Uri.parse(it) }

            if (originalUri != null && newUri != null) {
                onImageEdited(originalUri, newUri)
                // Clean up the handle
                savedStateHandle.remove<String>("original_image_uri")
                savedStateHandle.remove<String>("edited_image_uri")
            }
        }
    }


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
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 4.dp)
            ) {
                items(state.images, key = { it.id }) { imageItem ->
                    ReorderableItem(reorderableState, key = imageItem.id) { isDragging ->
                        ImageItemRow(
                            item = imageItem,
                            isDragging = isDragging,
                            reorderableScope = this,
                            onClick = {
                                viewModel.onEditImageClicked(imageItem.uri)
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.isPreparingImage,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(enabled = false, onClick = {}),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Preparing image...", color = Color.White)
                    }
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
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.small),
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