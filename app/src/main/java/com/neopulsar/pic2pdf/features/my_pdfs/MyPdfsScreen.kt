package com.neopulsar.pic2pdf.features.my_pdfs

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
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

        if (state.isSortSheetVisible) {
                ModalBottomSheet(
                        onDismissRequest = viewModel::onDismissSortSheet,
                        sheetState = sheetState
                ) {
                        SortBottomSheetContent(
                                currentSortOrder = state.sortOrder,
                                onSortOrderSelected = viewModel::onSortOrderChanged
                        )
                }
        }

        val filteredPdfs =
                state.allPdfs.filter { it.name.contains(state.searchQuery, ignoreCase = true) }

        Scaffold(
                topBar = {
                        CenterAlignedTopAppBar(
                                title = {
                                        Text(
                                                stringResource(R.string.screen_title_my_pdfs),
                                                style =
                                                        MaterialTheme.typography.titleMedium.copy(
                                                                fontWeight = FontWeight.Bold
                                                        )
                                        )
                                },
                                actions = {
                                        IconButton(onClick = viewModel::onSortClicked) {
                                                Icon(
                                                        Icons.AutoMirrored.Filled.Sort,
                                                        contentDescription =
                                                                stringResource(
                                                                        R.string.cd_sort_pdfs
                                                                ),
                                                        tint = AppPrimary
                                                )
                                        }
                                },
                                colors =
                                        TopAppBarDefaults.centerAlignedTopAppBarColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme.background
                                        )
                        )
                },
                floatingActionButton = {
                        FloatingActionButton(
                                onClick = { navController.navigate(Screen.ImageImport.route) },
                                containerColor = AppPrimary,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp)
                        ) {
                                Icon(
                                        Icons.Default.Add,
                                        contentDescription =
                                                stringResource(R.string.cd_create_new_pdf)
                                )
                        }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { paddingValues ->
                Column(
                        modifier =
                                Modifier.fillMaxSize()
                                        .padding(paddingValues)
                                        .padding(horizontal = 16.dp)
                ) {
                        // Updated Search Bar
                        TextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                                leadingIcon = {
                                        Icon(
                                                Icons.Default.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                        TextFieldDefaults.colors(
                                                focusedIndicatorColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent,
                                                disabledIndicatorColor = Color.Transparent,
                                                focusedContainerColor =
                                                        MaterialTheme.colorScheme
                                                                .surfaceContainerHigh,
                                                unfocusedContainerColor =
                                                        MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                singleLine = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (filteredPdfs.isEmpty()) {
                                EmptyState(
                                        searchQuery = state.searchQuery,
                                        onCreatePdfClicked = { navController.navigate(Screen.ImageImport.route) }
                                )
                        } else {
                                LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
                                ) {
                                        items(filteredPdfs, key = { it.id }) { item ->
                                                PdfSwipeItem(
                                                        item = item,
                                                        onDelete = {
                                                                viewModel.onDelete(item)
                                                                scope.launch {
                                                                        val result =
                                                                                snackbarHostState
                                                                                        .showSnackbar(
                                                                                                message =
                                                                                                        context.getString(
                                                                                                                R.string
                                                                                                                        .msg_pdf_deleted
                                                                                                        ),
                                                                                                actionLabel =
                                                                                                        context.getString(
                                                                                                                R.string
                                                                                                                        .action_undo
                                                                                                        ),
                                                                                                duration =
                                                                                                        SnackbarDuration
                                                                                                                .Short
                                                                                        )
                                                                        if (result ==
                                                                                        SnackbarResult
                                                                                                .ActionPerformed
                                                                        ) {
                                                                                viewModel
                                                                                        .onUndoDelete(
                                                                                                item
                                                                                        )
                                                                        } else if (result ==
                                                                                        SnackbarResult
                                                                                                .Dismissed
                                                                        ) {
                                                                                viewModel
                                                                                        .onDeleteConfirmed(
                                                                                                item
                                                                                        )
                                                                        }
                                                                }
                                                        },
                                                        onOpen = {
                                                                val openIntent =
                                                                        Intent(Intent.ACTION_VIEW)
                                                                                .apply {
                                                                                        setDataAndType(
                                                                                                item.uriString
                                                                                                        .toUri(),
                                                                                                "application/pdf"
                                                                                        )
                                                                                        addFlags(
                                                                                                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                                                                                        Intent.FLAG_ACTIVITY_NEW_TASK
                                                                                        )
                                                                                }
                                                                context.startActivity(
                                                                        Intent.createChooser(
                                                                                openIntent,
                                                                                context.getString(
                                                                                        R.string
                                                                                                .action_open_pdf_with
                                                                                )
                                                                        )
                                                                )
                                                        }
                                                )
                                        }
                                }
                        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfSwipeItem(item: MyPdfItem, onDelete: () -> Unit, onOpen: () -> Unit) {
        val dismissState = rememberSwipeToDismissBoxState()

        // 🌟 NEW NON-DEPRECATED LOGIC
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
                content = { PdfListItem(item = item, onClick = onOpen) }
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissBackground(dismissState: SwipeToDismissBoxState) {
        val color by
                animateColorAsState(
                        targetValue =
                                when (dismissState.targetValue) {
                                        SwipeToDismissBoxValue.EndToStart ->
                                                MaterialTheme.colorScheme.errorContainer
                                        else -> Color.Transparent
                                },
                        animationSpec = tween(300),
                        label = "DismissColor"
                )

        Box(
                modifier =
                        Modifier.fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(color)
                                .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
        ) {
                Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                )
        }
}

@Composable
private fun PdfListItem(item: MyPdfItem, onClick: () -> Unit) {
        Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
        ) {
                Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        // PDF Icon Placeholder
                        Box(
                                modifier =
                                        Modifier.size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(AppPrimary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                        ) {
                                Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = AppPrimary,
                                        modifier = Modifier.size(32.dp)
                                )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(Modifier.weight(1f)) {
                                Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val dateFormat = remember {
                                                SimpleDateFormat(
                                                        "MMM dd, yyyy",
                                                        Locale.getDefault()
                                                )
                                        }
                                        val dateStr =
                                                remember(item.creationTimestamp) {
                                                        dateFormat.format(
                                                                Date(item.creationTimestamp)
                                                        )
                                                }
                                        Text(
                                                text =
                                                        "${stringResource(R.string.label_created)}$dateStr",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                                text = item.formattedSize,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun EmptyState(searchQuery: String, onCreatePdfClicked: () -> Unit) {
        val isSearching = searchQuery.isNotBlank()

        val title =
                if (isSearching) stringResource(R.string.empty_title_no_results)
                else stringResource(R.string.empty_title_no_pdfs)
        val message =
                if (isSearching) stringResource(R.string.empty_msg_no_results)
                else stringResource(R.string.empty_msg_no_pdfs)
        val icon = if (isSearching) Icons.Default.SearchOff else Icons.AutoMirrored.Filled.NoteAdd

        val gradientBrush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        Color.Transparent
                )
        )

        Box(
                modifier = Modifier.fillMaxSize().padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
        ) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                        Box(
                                modifier = Modifier
                                        .size(120.dp)
                                        .background(gradientBrush),
                                contentAlignment = Alignment.Center
                        ) {
                                Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                        )
                        if (!isSearching) {
                                Spacer(modifier = Modifier.height(24.dp))
                                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                                OutlinedButton(
                                        onClick = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                onCreatePdfClicked()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                ) {
                                        Text(
                                                text = stringResource(R.string.btn_create_first_pdf),
                                                fontWeight = FontWeight.Bold
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun SortBottomSheetContent(
        currentSortOrder: SortOrder,
        onSortOrderSelected: (SortOrder) -> Unit
) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
                Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                ) {
                        Box(
                                modifier =
                                        Modifier.width(40.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                        MaterialTheme.colorScheme.onSurface.copy(
                                                                alpha = 0.4f
                                                        )
                                                )
                        )
                }
                Text(
                        stringResource(R.string.sheet_title_sort_by),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(16.dp),
                        fontWeight = FontWeight.Bold
                )

                SortOptionItem(
                        stringResource(R.string.sort_date),
                        Icons.Default.CalendarToday,
                        selected = currentSortOrder == SortOrder.DATE_DESC
                ) { onSortOrderSelected(SortOrder.DATE_DESC) }

                SortOptionItem(
                        stringResource(R.string.sort_name),
                        Icons.Default.Title,
                        selected = currentSortOrder == SortOrder.NAME_ASC
                ) { onSortOrderSelected(SortOrder.NAME_ASC) }

                SortOptionItem(
                        stringResource(R.string.sort_size),
                        Icons.Default.Save,
                        selected = currentSortOrder == SortOrder.SIZE_DESC
                ) { onSortOrderSelected(SortOrder.SIZE_DESC) }
        }
}

@Composable
private fun SortOptionItem(
        label: String,
        icon: ImageVector,
        selected: Boolean,
        onClick: () -> Unit
) {
        Row(
                modifier =
                        Modifier.fillMaxWidth()
                                .clickable(onClick = onClick)
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
                Icon(
                        icon,
                        contentDescription = null,
                        tint =
                                if (selected) AppPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) AppPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (selected) {
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(R.string.cd_selected),
                                tint = AppPrimary
                        )
                }
        }
}
