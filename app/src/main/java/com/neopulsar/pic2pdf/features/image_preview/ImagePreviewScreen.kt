package com.neopulsar.pic2pdf.features.image_preview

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
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    val reorderableState =
            rememberReorderableLazyListState(lazyListState) { from, to ->
                viewModel.onEvent(ImagePreviewEvent.OnImageReordered(from.index, to.index))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

    Scaffold(
            topBar = {
                TopAppBar(
                        title = { Text(stringResource(R.string.screen_title_reorder_images)) },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription =
                                                stringResource(R.string.cd_navigate_back)
                                )
                            }
                        }
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                        text = { Text(stringResource(R.string.action_next)) },
                        icon = {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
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
                        Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(state.images, key = { it.id }) { imageItem ->
                ReorderableItem(reorderableState, key = imageItem.id) { isDragging ->
                    ImageItemRow(item = imageItem, isDragging = isDragging, reorderableScope = this)
                }
            }
        }
    }
}

@Composable
private fun ImageItemRow(
        item: ImageItem,
        isDragging: Boolean,
        reorderableScope: ReorderableCollectionItemScope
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
                            contentDescription = stringResource(R.string.cd_reorder_image)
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
                        text = item.uri.lastPathSegment ?: stringResource(R.string.label_image),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
