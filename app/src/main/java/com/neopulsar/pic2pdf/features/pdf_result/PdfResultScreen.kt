package com.neopulsar.pic2pdf.features.pdf_result

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.data.database.entity.GeneratedPdfEntity
import com.neopulsar.pic2pdf.ui.navigation.Screen
import com.neopulsar.pic2pdf.ui.theme.Pic2PDFTheme
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfResultScreen(
    navController: NavController,
    viewModel: PdfResultViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val pdf = state.pdfDetails

    if (state.isRenameDialogVisible && pdf != null) {
        RenameDialog(
            currentName = pdf.fileName,
            onDismiss = viewModel::onRenameDialogDismiss,
            onConfirm = viewModel::onRenameConfirmed
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PDF Ready", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_navigate_back))
                    }
                }
            )
        },
        bottomBar = {
            if (pdf != null) {
                Surface(shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        ActionButton(
                            text = "Rename",
                            icon = Icons.Default.DriveFileRenameOutline,
                            onClick = viewModel::onRenameClicked
                        )
                        ActionButton(
                            text = "Delete",
                            icon = Icons.Default.DeleteOutline,
                            isDestructive = true,
                            onClick = {
                                viewModel.onDelete {
                                    navController.popBackStack(Screen.Home.route, false)
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (pdf == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            PdfResultContent(
                paddingValues = paddingValues,
                pdf = pdf,
                onOpen = viewModel::onOpen,
                onShare = viewModel::onShare
            )
        }
    }
}

@Composable
private fun PdfResultContent(
    paddingValues: PaddingValues,
    pdf: GeneratedPdfEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(0.5f))

        Image(
            painter = rememberAsyncImagePainter(
                model = pdf.thumbnailPath ?: R.drawable.ic_launcher_background
            ),
            contentDescription = "PDF Preview",
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = pdf.fileName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatPdfMetadata(pdf),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open PDF", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share", style = MaterialTheme.typography.titleSmall)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}


@Composable
fun ActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    val contentColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    TextButton(onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = text, tint = contentColor)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text, color = contentColor)
        }
    }
}


@Composable
private fun RenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentName.removeSuffix(".pdf")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename PDF") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("File name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank()
            ) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun formatPdfMetadata(pdf: GeneratedPdfEntity): String {
    val date = Date(pdf.creationTimestamp)
    val formattedDate = SimpleDateFormat("MMM dd, HH:mm a", Locale.getDefault()).format(date)

    val sizeKb = pdf.fileSizeInBytes / 1024
    val sizeStr = if (sizeKb > 1024) {
        // --- LOCALE FIX: Use Locale.US for consistent decimal formatting ---
        String.format(Locale.US, "%.1f MB", sizeKb / 1024f)
    } else {
        "$sizeKb KB"
    }

    val pageStr = if (pdf.pageCount > 0) "${pdf.pageCount} Pages • " else ""

    return "$pageStr$sizeStr • Created $formattedDate"
}

// --- PREVIEW COMPOSABLE ADDED ---
@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun PdfResultScreenPreview() {
    Pic2PDFTheme {
        val navController = rememberNavController()
        val mockPdf = GeneratedPdfEntity(
            id = 1,
            fileName = "My_Awesome_Scan_2023.pdf",
            fileUri = "",
            thumbnailPath = null,
            creationTimestamp = System.currentTimeMillis(),
            fileSizeInBytes = 2_345_678, // ~2.3 MB
            pageCount = 12
        )

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("PDF Ready", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = {}) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        ActionButton(
                            text = "Rename",
                            icon = Icons.Default.DriveFileRenameOutline,
                            onClick = {}
                        )
                        ActionButton(
                            text = "Delete",
                            icon = Icons.Default.DeleteOutline,
                            isDestructive = true,
                            onClick = {}
                        )
                    }
                }
            }
        ) { paddingValues ->
            PdfResultContent(
                paddingValues = paddingValues,
                pdf = mockPdf,
                onOpen = {},
                onShare = {}
            )
        }
    }
}