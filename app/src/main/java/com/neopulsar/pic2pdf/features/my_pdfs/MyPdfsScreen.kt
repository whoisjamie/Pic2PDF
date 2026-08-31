package com.neopulsar.pic2pdf.features.my_pdfs

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.utils.PdfActions
import com.neopulsar.pic2pdf.ui.navigation.Screen
import com.neopulsar.pic2pdf.ui.theme.AppPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPdfsScreen(navController: NavController, viewModel: MyPdfsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val pdfDeletedMessage = stringResource(R.string.msg_pdf_deleted)
    val undoActionLabel = stringResource(R.string.action_undo)
    val mergeSuccessMessage = stringResource(R.string.msg_merge_success)
    val mergeFailedMessage = stringResource(R.string.msg_merge_failed)
    val compressSuccessMessage = stringResource(R.string.msg_compress_success)
    val compressFailedMessage = stringResource(R.string.msg_compress_failed)
    val viewLabel = stringResource(R.string.action_view)

    // Navigate to merged PDF result when merge completes
    LaunchedEffect(state.mergedPdfId) {
        state.mergedPdfId?.let { newId ->
            viewModel.onMergedPdfConsumed()
            val result = snackbarHostState.showSnackbar(
                    message = mergeSuccessMessage,
                    actionLabel = viewLabel,
                    duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                navController.navigate(Screen.PdfResult.withArgs(newId))
            }
        }
    }

    LaunchedEffect(state.mergeError) {
        if (state.mergeError) {
            viewModel.onMergeError()
            snackbarHostState.showSnackbar(mergeFailedMessage)
        }
    }

    LaunchedEffect(state.compressedPdfId) {
        state.compressedPdfId?.let { newId ->
            viewModel.onCompressedPdfConsumed()
            val result = snackbarHostState.showSnackbar(
                    message = compressSuccessMessage,
                    actionLabel = viewLabel,
                    duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                navController.navigate(Screen.PdfResult.withArgs(newId))
            }
        }
    }

    LaunchedEffect(state.compressError) {
        if (state.compressError) {
            viewModel.onCompressError()
            snackbarHostState.showSnackbar(compressFailedMessage)
        }
    }

    if (state.isCompressDialogVisible) {
        CompressDialog(
                onDismiss = viewModel::onCompressDismissed,
                onConfirm = viewModel::onCompressConfirmed
        )
    }

    if (state.isSortSheetVisible) {
        ModalBottomSheet(onDismissRequest = viewModel::onDismissSortSheet, sheetState = sheetState) {
            SortBottomSheetContent(currentSortOrder = state.sortOrder, onSortOrderSelected = viewModel::onSortOrderChanged)
        }
    }

    state.renameTarget?.let { target ->
        RenameDialog(
                currentName = target.name.removeSuffix(".pdf"),
                onConfirm = viewModel::onRenameConfirmed,
                onDismiss = viewModel::onRenameDismissed
        )
    }

    if (state.isMergeDialogVisible) {
        MergeDialog(
                onDismiss = viewModel::onMergeDismissed,
                onConfirm = viewModel::onMergeConfirmed
        )
    }

    if (state.isBatchRenameDialogVisible) {
        BatchRenameDialog(
                selectedCount = state.selectedCount,
                onDismiss = viewModel::onBatchRenameDismissed,
                onConfirm = viewModel::onBatchRenameConfirmed
        )
    }

    if (state.isBatchDeleteDialogVisible) {
        BatchDeleteDialog(
                selectedCount = state.selectedCount,
                onDismiss = viewModel::onBatchDeleteDismissed,
                onConfirm = viewModel::onBatchDeleteConfirmed
        )
    }

    val filteredPdfs = state.allPdfs.filter { it.name.contains(state.searchQuery, ignoreCase = true) }

    Scaffold(
            topBar = {
                if (state.isSelectionMode) {
                    SelectionTopBar(
                            selectedCount = state.selectedCount,
                            onExitSelection = viewModel::onExitSelectionMode,
                            onMerge = viewModel::onMergeClicked,
                            onBatchRename = viewModel::onBatchRenameClicked,
                            onBatchDelete = viewModel::onBatchDeleteClicked,
                            canMerge = state.selectedCount >= 2
                    )
                } else {
                    CenterAlignedTopAppBar(
                            title = {
                                Text(stringResource(R.string.screen_title_my_pdfs),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            },
                            actions = {
                                IconButton(onClick = viewModel::onSortClicked) {
                                    Icon(Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = stringResource(R.string.cd_sort_pdfs), tint = AppPrimary)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                    )
                }
            },
            floatingActionButton = {
                if (!state.isSelectionMode) {
                    FloatingActionButton(
                            onClick = { navController.navigate(Screen.ImageImport.route) },
                            containerColor = AppPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_create_new_pdf))
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp)) {
            if (!state.isSelectionMode) {
                TextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        placeholder = { Text(stringResource(R.string.search_placeholder)) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        singleLine = true
                )
            }

            if (state.isMerging) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.msg_merging_pdfs), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (state.isCompressing) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.msg_compressing), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredPdfs.isEmpty()) {
                EmptyState(searchQuery = state.searchQuery, onCreatePdfClicked = { navController.navigate(Screen.ImageImport.route) })
            } else {
                val favoritePdfs = filteredPdfs.filter { it.isFavorite }
                val otherPdfs = filteredPdfs.filter { !it.isFavorite }
                val hasFavorites = favoritePdfs.isNotEmpty()

                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)) {
                    if (hasFavorites && !state.isSelectionMode) {
                        stickyHeader {
                            SectionHeader(stringResource(R.string.label_pinned))
                        }
                        items(favoritePdfs, key = { it.id }) { item ->
                            PdfSwipeItem(
                                    item = item,
                                    onDelete = {
                                        viewModel.onDelete(item)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                    message = pdfDeletedMessage,
                                                    actionLabel = undoActionLabel,
                                                    duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete(item)
                                            else if (result == SnackbarResult.Dismissed) viewModel.onDeleteConfirmed(item)
                                        }
                                    },
                                    onOpen = {
                                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(item.uriString.toUri(), "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(Intent.createChooser(openIntent, context.getString(R.string.action_open_pdf_with)))
                                    },
                                    onRename = { viewModel.onRenameClicked(item) },
                                    onShare = { PdfActions.sharePdf(context, item.uriString) },
                                    onLongClick = { viewModel.onEnterSelectionMode(item) },
                                    onAnnotate = { navController.navigate(Screen.PdfAnnotation.withArgs(item.id)) },
                                    onCompress = { viewModel.onCompressClicked(item) },
                                    onFavorite = { viewModel.onFavoriteToggled(item) }
                            )
                        }
                        if (otherPdfs.isNotEmpty()) {
                            stickyHeader {
                                SectionHeader(stringResource(R.string.label_all_pdfs))
                            }
                        }
                    }

                    items(if (hasFavorites && !state.isSelectionMode) otherPdfs else filteredPdfs, key = { it.id }) { item ->
                        val isSelected = item.id in state.selectedIds
                        if (state.isSelectionMode) {
                            SelectablePdfItem(
                                    item = item,
                                    isSelected = isSelected,
                                    onClick = { viewModel.onToggleSelection(item) }
                            )
                        } else {
                            PdfSwipeItem(
                                    item = item,
                                    onDelete = {
                                        viewModel.onDelete(item)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                    message = pdfDeletedMessage,
                                                    actionLabel = undoActionLabel,
                                                    duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete(item)
                                            else if (result == SnackbarResult.Dismissed) viewModel.onDeleteConfirmed(item)
                                        }
                                    },
                                    onOpen = {
                                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(item.uriString.toUri(), "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(Intent.createChooser(openIntent, context.getString(R.string.action_open_pdf_with)))
                                    },
                                    onRename = { viewModel.onRenameClicked(item) },
                                    onShare = { PdfActions.sharePdf(context, item.uriString) },
                                    onLongClick = { viewModel.onEnterSelectionMode(item) },
                                    onAnnotate = { navController.navigate(Screen.PdfAnnotation.withArgs(item.id)) },
                                    onCompress = { viewModel.onCompressClicked(item) },
                                    onFavorite = { viewModel.onFavoriteToggled(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
        selectedCount: Int,
        onExitSelection: () -> Unit,
        onMerge: () -> Unit,
        onBatchRename: () -> Unit,
        onBatchDelete: () -> Unit,
        canMerge: Boolean
) {
    TopAppBar(
            navigationIcon = {
                IconButton(onClick = onExitSelection) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_exit_selection))
                }
            },
            title = {
                Text(stringResource(R.string.title_n_selected, selectedCount), fontWeight = FontWeight.Bold)
            },
            actions = {
                IconButton(onClick = onBatchRename, enabled = selectedCount > 0) {
                    Icon(Icons.Default.DriveFileRenameOutline, contentDescription = stringResource(R.string.action_batch_rename))
                }
                IconButton(onClick = onMerge, enabled = canMerge) {
                    Icon(Icons.AutoMirrored.Filled.MergeType, contentDescription = stringResource(R.string.action_merge_pdfs))
                }
                IconButton(onClick = onBatchDelete, enabled = selectedCount > 0) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_batch_delete),
                            tint = if (selectedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectablePdfItem(item: MyPdfItem, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = if (isSelected) 4.dp else 2.dp
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                } else {
                    Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(AppPrimary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                        if (item.thumbnailPath != null) {
                            AsyncImage(model = item.thumbnailPath, contentDescription = null,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.formattedSize, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PdfSwipeItem(
        item: MyPdfItem,
        onDelete: () -> Unit,
        onOpen: () -> Unit,
        onRename: () -> Unit,
        onShare: () -> Unit,
        onLongClick: () -> Unit,
        onAnnotate: () -> Unit,
        onCompress: () -> Unit,
        onFavorite: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            backgroundContent = { DismissBackground(dismissState) },
            content = {
                PdfListItem(
                        item = item,
                        onClick = onOpen,
                        onLongClick = onLongClick,
                        onRename = onRename,
                        onShare = onShare,
                        onFavorite = onFavorite,
                        onAnnotate = onAnnotate,
                        onCompress = onCompress,
                        onDelete = onDelete
                )
            }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissBackground(dismissState: SwipeToDismissBoxState) {
    val color by animateColorAsState(
            targetValue = when (dismissState.targetValue) {
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                else -> Color.Transparent
            },
            animationSpec = tween(300),
            label = "DismissColor"
    )
    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(color).padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterEnd) {
        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfListItem(
        item: MyPdfItem,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
        onRename: () -> Unit,
        onShare: () -> Unit,
        onFavorite: () -> Unit,
        onAnnotate: () -> Unit,
        onCompress: () -> Unit,
        onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val dateStr = remember(item.creationTimestamp) { dateFormat.format(Date(item.creationTimestamp)) }

    ElevatedCard(
            modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        showMenu = false
                        onLongClick()
                    }
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {

            // Document-proportioned thumbnail
            Box(
                    modifier = Modifier
                            .size(width = 54.dp, height = 68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppPrimary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
            ) {
                if (item.thumbnailPath != null) {
                    AsyncImage(
                            model = item.thumbnailPath,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.height(2.dp))
                        Text("PDF", style = MaterialTheme.typography.labelSmall, color = AppPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Name + star
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                            text = item.name.removeSuffix(".pdf"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isFavorite) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.tertiary)
                    }
                }

                Spacer(Modifier.height(3.dp))

                // Date
                Text(text = dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(Modifier.height(7.dp))

                // Metadata chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (item.pageCount > 0) {
                        MetaChip(icon = Icons.Default.Description, label = stringResource(R.string.label_pages_count, item.pageCount))
                    }
                    MetaChip(label = item.formattedSize)
                }
            }

            // Menu anchored to the button
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                            text = { Text(if (item.isFavorite) stringResource(R.string.action_unfavorite) else stringResource(R.string.action_favorite)) },
                            leadingIcon = {
                                Icon(
                                        if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = if (item.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = { showMenu = false; onFavorite() }
                    )
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_rename)) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { showMenu = false; onRename() }
                    )
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_share)) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { showMenu = false; onShare() }
                    )
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_annotate)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null) },
                            onClick = { showMenu = false; onAnnotate() }
                    )
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_compress)) },
                            leadingIcon = { Icon(Icons.Default.Compress, contentDescription = null) },
                            onClick = { showMenu = false; onCompress() }
                    )
                    DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaChip(icon: ImageVector? = null, label: String) {
    Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(10.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MergeDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("Merged_PDF") }
    AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.AutoMirrored.Filled.MergeType, contentDescription = null) },
            title = { Text(stringResource(R.string.dialog_title_merge_pdfs)) },
            text = {
                Column {
                    Text(stringResource(R.string.dialog_msg_merge_pdfs), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.hint_merged_filename)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }, enabled = name.isNotBlank()) {
                    Text(stringResource(R.string.btn_merge))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
    )
}

@Composable
private fun BatchRenameDialog(selectedCount: Int, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var baseName by remember { mutableStateOf("Scan") }
    AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
            title = { Text(stringResource(R.string.dialog_title_batch_rename)) },
            text = {
                Column {
                    Text(stringResource(R.string.dialog_msg_batch_rename, selectedCount), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                            value = baseName,
                            onValueChange = { baseName = it },
                            label = { Text(stringResource(R.string.hint_batch_base_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                    )
                    if (baseName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${baseName}_1.pdf, ${baseName}_2.pdf...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { if (baseName.isNotBlank()) onConfirm(baseName.trim()) }, enabled = baseName.isNotBlank()) {
                    Text(stringResource(R.string.action_batch_rename))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
    )
}

@Composable
private fun BatchDeleteDialog(selectedCount: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.dialog_title_batch_delete)) },
            text = { Text(stringResource(R.string.dialog_msg_batch_delete, selectedCount)) },
            confirmButton = {
                Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
    )
}

@Composable
private fun RenameDialog(currentName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.dialog_title_rename_pdf)) },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it },
                        label = { Text(stringResource(R.string.label_file_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) {
                    Text(stringResource(R.string.action_rename))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
    )
}

@Composable
private fun SectionHeader(title: String) {
    Box(
            modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(vertical = 4.dp)
    ) {
        Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyState(searchQuery: String, onCreatePdfClicked: () -> Unit) {
    val isSearching = searchQuery.isNotBlank()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val title = if (isSearching) stringResource(R.string.empty_title_no_results) else stringResource(R.string.empty_title_no_pdfs)
    val message = if (isSearching) stringResource(R.string.empty_msg_no_results) else stringResource(R.string.empty_msg_no_pdfs)
    val icon = if (isSearching) Icons.Default.SearchOff else Icons.AutoMirrored.Filled.NoteAdd

    val gradientBrush = androidx.compose.ui.graphics.Brush.radialGradient(
            colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), Color.Transparent)
    )

    Box(modifier = Modifier.fillMaxSize().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 32.dp)) {
            Box(modifier = Modifier.size(120.dp).background(gradientBrush), contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (!isSearching) {
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(
                        onClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onCreatePdfClicked() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Text(stringResource(R.string.btn_create_first_pdf), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SortBottomSheetContent(currentSortOrder: SortOrder, onSortOrderSelected: (SortOrder) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 32.dp)) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)))
        }
        Text(stringResource(R.string.sheet_title_sort_by), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
        SortOptionItem(stringResource(R.string.sort_date), Icons.Default.CalendarToday, selected = currentSortOrder == SortOrder.DATE_DESC) { onSortOrderSelected(SortOrder.DATE_DESC) }
        SortOptionItem(stringResource(R.string.sort_name), Icons.Default.Title, selected = currentSortOrder == SortOrder.NAME_ASC) { onSortOrderSelected(SortOrder.NAME_ASC) }
        SortOptionItem(stringResource(R.string.sort_size), Icons.Default.Save, selected = currentSortOrder == SortOrder.SIZE_DESC) { onSortOrderSelected(SortOrder.SIZE_DESC) }
    }
}

@Composable
private fun SortOptionItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = if (selected) AppPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) AppPrimary else MaterialTheme.colorScheme.onSurface)
        if (selected) {
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_selected), tint = AppPrimary)
        }
    }
}

@Composable
private fun CompressDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.Compress, contentDescription = null) },
            title = { Text(stringResource(R.string.dialog_title_compress)) },
            text = {
                Column {
                    Text(stringResource(R.string.dialog_msg_compress), style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(modifier = Modifier.fillMaxWidth(), onClick = { onConfirm(40) }) {
                            Text(stringResource(R.string.label_compress_quality_low))
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = { onConfirm(65) }) {
                            Text(stringResource(R.string.label_compress_quality_medium))
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = { onConfirm(85) }) {
                            Text(stringResource(R.string.label_compress_quality_high))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
            }
    )
}
