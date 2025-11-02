package com.neopulsar.pic2pdf.features.image_preview

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewScreen(
    navController: NavController,
    viewModel: ImagePreviewViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val haptic = LocalHapticFeedback.current

    // 1. Create the standard LazyListState that the LazyColumn will use.
    val lazyListState = rememberLazyListState()

    // 2. Create the reorderable state, connecting it to the LazyListState.
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // This lambda is called when a drag gesture finishes.
        viewModel.onEvent(ImagePreviewEvent.OnImageReordered(from.index, to.index))
        // Provide a subtle haptic feedback tick on move.
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reorder & Edit") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.cd_navigate_back))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Next") },
                icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                onClick = {
                    viewModel.onNextClicked()
                    navController.navigate(Screen.PdfConfig.route)
                }
            )
        }
    ) { paddingValues ->
        // 3. The LazyColumn is now much simpler. It just uses the lazyListState.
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
                // 4. Wrap each item in the library's ReorderableItem.
                // It provides `isDragging` and the necessary scope for the drag handle.
                ReorderableItem(reorderableState, key = imageItem.id) { isDragging ->
                    ImageItemRow(
                        item = imageItem,
                        isDragging = isDragging,
                        // Pass the scope so the child can use `Modifier.draggableHandle()`.
                        reorderableScope = this,
                        onClick = {
                            val encodedUri = Uri.encode(imageItem.uri.toString())
                            navController.navigate(Screen.ImageEditor.withArgs(encodedUri))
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

    // Animate the elevation to provide visual feedback during drag.
    val elevation by animateDpAsState(if (isDragging) 8.dp else 2.dp, label = "elevation")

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
            // 5. Apply the draggableHandle modifier ONLY to the drag handle icon.
            with(reorderableScope) {
                IconButton(
                    modifier = Modifier.draggableHandle(
                        // Provide haptic feedback when the drag starts and stops for a premium feel.
                        onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onDragStopped = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    ),
                    onClick = {}
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag to reorder"
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Image(
                painter = rememberAsyncImagePainter(model = item.uri),
                contentDescription = "Selected image",
                modifier = Modifier.size(64.dp),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = item.uri.lastPathSegment ?: "Image",
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}