package com.neopulsar.pic2pdf.features.image_preview

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagePreviewScreen(
    navController: NavController,
    viewModel: ImagePreviewViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to ->
            viewModel.onEvent(ImagePreviewEvent.OnImageReordered(from.index, to.index))
        }
    )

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
        LazyColumn(
            state = reorderState.listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .reorderable(reorderState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            itemsIndexed(state.images, key = { _, item -> item.id }) { _, imageItem ->
                ReorderableItem(reorderState, key = imageItem.id) { isDragging ->
                    ImageItemRow(
                        item = imageItem,
                        isDragging = isDragging,
                        modifier = Modifier.detectReorder(reorderState),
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val elevation = if (isDragging) 8.dp else 2.dp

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
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "Drag to reorder",
                modifier = modifier.padding(horizontal = 8.dp)
            )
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