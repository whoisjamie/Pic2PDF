package com.neopulsar.pic2pdf.features.image_import

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageImportScreen(
        navController: NavController,
        viewModel: ImageImportViewModel = koinViewModel()
) {
    val images = viewModel.images
    var showAddMenu by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    if (showClearDialog) {
        AlertDialog(
                onDismissRequest = { showClearDialog = false },
                title = { Text(stringResource(R.string.dialog_title_clear_selection)) },
                text = { Text(stringResource(R.string.dialog_msg_clear_selection)) },
                confirmButton = {
                    Button(
                            onClick = {
                                viewModel.onClearAll()
                                showClearDialog = false
                            },
                            colors =
                                    ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error
                                    )
                    ) { Text(stringResource(R.string.action_clear_all)) }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                }
        )
    }

    val galleryLauncher =
            rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(),
                    onResult = { uris -> viewModel.onImagesAdded(uris) }
            )

    val scannerLauncher =
            rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                    scanResult?.pages?.let { pages ->
                        viewModel.onScannerImagesReceived(pages.map { it.imageUri })
                    }
                }
            }

    val filesLauncher =
            rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                    onResult = { uris -> viewModel.onImagesAdded(uris) }
            )

    Scaffold(
            topBar = {
                TopAppBar(
                        title = {
                            if (images.isNotEmpty())
                                Text(stringResource(R.string.title_images_selected, images.size))
                            else Text(stringResource(R.string.screen_title_select_images))
                        },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription =
                                                stringResource(id = R.string.cd_navigate_back)
                                )
                            }
                        },
                        actions = {
                            if (images.isNotEmpty()) {
                                IconButton(onClick = { showClearDialog = true }) {
                                    Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription =
                                                    stringResource(R.string.cd_clear_all),
                                            tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                )
            },
            floatingActionButton = {
                if (images.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                            text = { Text(stringResource(R.string.btn_next)) },
                            icon = {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = stringResource(R.string.cd_next)
                                )
                            },
                            onClick = {
                                viewModel.onNextClicked()
                                navController.navigate(Screen.PdfBuilder.route)
                            }
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        Column(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp)
        ) {
            Box {
                Button(onClick = { showAddMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.btn_add_images))
                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                }

                DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_from_gallery)) },
                            onClick = {
                                showAddMenu = false
                                galleryLauncher.launch(
                                        PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            }
                    )

                    HorizontalDivider()

                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_take_photo)) },
                            onClick = {
                                showAddMenu = false
                                val options =
                                        GmsDocumentScannerOptions.Builder()
                                                .setGalleryImportAllowed(false)
                                                .setResultFormats(
                                                        GmsDocumentScannerOptions.RESULT_FORMAT_JPEG
                                                )
                                                .build()

                                val scanner = GmsDocumentScanning.getClient(options)
                                val activity = context as? Activity
                                activity?.let {
                                    scanner.getStartScanIntent(it).addOnSuccessListener {
                                            intentSender ->
                                        scannerLauncher.launch(
                                                IntentSenderRequest.Builder(intentSender).build()
                                        )
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                            }
                    )

                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_from_files)) },
                            onClick = {
                                showAddMenu = false
                                filesLauncher.launch(arrayOf("image/*"))
                            },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (images.isEmpty()) {
                EmptyState()
            } else {
                ImageGrid(images = images, onRemoveClick = { viewModel.onImageRemoved(it) })
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                    imageVector = Icons.Default.ImageSearch,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                    text = stringResource(R.string.empty_msg_no_images),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ImageGrid(images: List<ImageItem>, onRemoveClick: (ImageItem) -> Unit) {
    LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(images, key = { it.id }) { item ->
            ImageGridItem(item = item, onRemoveClick = { onRemoveClick(item) })
        }
    }
}

@Composable
private fun ImageGridItem(item: ImageItem, onRemoveClick: () -> Unit) {
    Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).aspectRatio(1f)) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Image(
                painter = rememberAsyncImagePainter(model = item.uri),
                contentDescription = stringResource(R.string.cd_selected_image),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
        )

        IconButton(
                onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onRemoveClick()
                },
                modifier =
                        Modifier.align(Alignment.TopEnd)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                                .size(24.dp)
        ) {
            Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_remove_image),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
            )
        }
    }
}
