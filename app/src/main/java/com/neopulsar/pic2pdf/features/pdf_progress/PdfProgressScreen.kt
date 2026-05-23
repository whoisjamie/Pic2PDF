package com.neopulsar.pic2pdf.features.pdf_progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfProgressScreen(
        navController: NavController,
        viewModel: PdfProgressViewModel = koinViewModel()
) {
        val state by viewModel.state.collectAsState()
        val context = LocalContext.current

        LaunchedEffect(state.shouldShowReview) {
            if (state.shouldShowReview) {
                try {
                    val reviewManager = com.google.android.play.core.review.ReviewManagerFactory.create(context)
                    reviewManager.requestReviewFlow().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            reviewManager.launchReviewFlow(context as android.app.Activity, task.result)
                        }
                    }
                } catch (_: Exception) {}
                viewModel.onReviewShown()
            }
        }

        val animatedProgress by
                animateFloatAsState(
                        targetValue = state.progressFraction,
                        animationSpec = tween(durationMillis = 500),
                        label = "ProgressAnimation"
                )

        state.generatedPdf?.let { pdf ->
                if (state.isRenameDialogVisible) {
                        RenameDialog(
                                currentName = pdf.fileName,
                                onDismiss = viewModel::onRenameDialogDismiss,
                                onConfirm = viewModel::onRenameConfirmed
                        )
                }
        }

        // Using Scaffold to easily place the TopAppBar
        Scaffold(
                topBar = {
                        TopAppBar(
                                title = {
                                        // AnimatedContent will crossfade between the two titles
                                        AnimatedContent(
                                                targetState = state.isComplete,
                                                label = "TitleAnimation"
                                        ) { isComplete ->
                                                Text(
                                                        if (isComplete)
                                                                stringResource(
                                                                        R.string.status_pdf_ready
                                                                )
                                                        else
                                                                stringResource(
                                                                        R.string.status_creating_pdf
                                                                ),
                                                        fontWeight = FontWeight.Bold
                                                )
                                        }
                                },
                                navigationIcon = {},
                                actions = {
                                        if (state.isComplete) {
                                                IconButton(
                                                        onClick = {
                                                                navController.popBackStack(
                                                                        Screen.Home.route,
                                                                        false
                                                                )
                                                        }
                                                ) {
                                                        Icon(
                                                                imageVector = Icons.Default.Home,
                                                                contentDescription =
                                                                        stringResource(
                                                                                R.string.cd_home
                                                                        )
                                                        )
                                                }
                                        }
                                }
                        )
                }
        ) { paddingValues ->
                Box(
                        modifier = Modifier.fillMaxSize().padding(paddingValues),
                        contentAlignment = Alignment.Center
                ) {
                        if (state.isFailed) {
                                Column(
                                        modifier =
                                                Modifier.fillMaxSize().padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                ) {
                                        Icon(
                                                imageVector = Icons.Default.Error,
                                                contentDescription = null,
                                                modifier = Modifier.size(72.dp),
                                                tint = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                                text =
                                                        stringResource(
                                                                R.string.error_pdf_generation_failed
                                                        ),
                                                style = MaterialTheme.typography.titleMedium,
                                                textAlign =
                                                        androidx.compose.ui.text.style.TextAlign
                                                                .Center
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Button(
                                                onClick = {
                                                        navController.popBackStack(
                                                                Screen.Home.route,
                                                                false
                                                        )
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                        ) {
                                                Icon(Icons.Default.Home, null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.cd_home))
                                        }
                                }
                        } else AnimatedContent(
                                targetState = state.isComplete,
                                label = "MainContentAnimation",
                                modifier = Modifier.fillMaxSize()
                        ) { isComplete ->
                                if (isComplete) {
                                        // SUCCESS VIEW
                                        Column(
                                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                        ) {
                                                Spacer(modifier = Modifier.weight(0.5f))

                                                // Thumbnail
                                                state.generatedPdf?.let { pdf ->
                                                        androidx.compose.foundation.Image(
                                                                painter =
                                                                        coil.compose
                                                                                .rememberAsyncImagePainter(
                                                                                        model =
                                                                                                pdf.thumbnailPath
                                                                                                        ?: R.drawable
                                                                                                                .ic_launcher_background
                                                                                ),
                                                                contentDescription =
                                                                        stringResource(
                                                                                R.string.cd_pdf_thumbnail,
                                                                                pdf.fileName
                                                                        ),
                                                                modifier =
                                                                        Modifier.fillMaxWidth(0.6f)
                                                                                .aspectRatio(
                                                                                        1f / 1.414f
                                                                                ) // A4 ratio approx
                                                                                .clip(
                                                                                        androidx.compose
                                                                                                .foundation
                                                                                                .shape
                                                                                                .RoundedCornerShape(
                                                                                                        16.dp
                                                                                                )
                                                                                )
                                                                                .background(
                                                                                        MaterialTheme
                                                                                                .colorScheme
                                                                                                .surfaceVariant
                                                                                ),
                                                                contentScale =
                                                                        androidx.compose.ui.layout
                                                                                .ContentScale.Crop
                                                        )
                                                        Spacer(modifier = Modifier.height(24.dp))

                                                        // Filename
                                                        Text(
                                                                text = pdf.fileName,
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .titleLarge,
                                                                fontWeight = FontWeight.Bold,
                                                                textAlign =
                                                                        androidx.compose.ui.text
                                                                                .style.TextAlign
                                                                                .Center
                                                        )
                                                        Spacer(modifier = Modifier.height(8.dp))

                                                        // Simple metadata
                                                        val sizeKb = pdf.fileSizeInBytes / 1024
                                                        val mbSuffix =
                                                                stringResource(R.string.label_mb)
                                                        val kbSuffix =
                                                                stringResource(R.string.label_kb)
                                                        val sizeStr =
                                                                if (sizeKb > 1024)
                                                                        String.format(
                                                                                java.util.Locale.US,
                                                                                "%.1f %s",
                                                                                sizeKb / 1024f,
                                                                                mbSuffix
                                                                        )
                                                                else "$sizeKb $kbSuffix"
                                                        val dotBullet =
                                                                stringResource(
                                                                        R.string.label_dot_bullet
                                                                )
                                                        val pagesRes =
                                                                stringResource(R.string.label_pages)
                                                                        .replace(" • ", "")
                                                        Text(
                                                                text =
                                                                        "$sizeStr$dotBullet${pdf.pageCount} $pagesRes",
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .bodyMedium,
                                                                color =
                                                                        MaterialTheme.colorScheme
                                                                                .onSurfaceVariant
                                                        )
                                                }

                                                Spacer(modifier = Modifier.weight(1f))

                                                // Actions
                                                Column(
                                                        verticalArrangement =
                                                                Arrangement.spacedBy(16.dp)
                                                ) {
                                                        Button(
                                                                onClick = viewModel::onOpen,
                                                                modifier =
                                                                        Modifier.fillMaxWidth()
                                                                                .height(56.dp)
                                                        ) {
                                                                Icon(
                                                                        Icons.AutoMirrored.Filled
                                                                                .OpenInNew,
                                                                        null
                                                                )
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                        stringResource(
                                                                                R.string
                                                                                        .btn_open_pdf
                                                                        )
                                                                )
                                                        }

                                                        OutlinedButton(
                                                                onClick = viewModel::onShare,
                                                                modifier =
                                                                        Modifier.fillMaxWidth()
                                                                                .height(56.dp)
                                                        ) {
                                                                Icon(Icons.Default.Share, null)
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                        stringResource(
                                                                                R.string
                                                                                        .btn_share_pdf
                                                                        )
                                                                )
                                                        }

                                                        // Rename, Print and Delete Actions
                                                        androidx.compose.foundation.layout.Row(
                                                                modifier =
                                                                        Modifier.fillMaxWidth()
                                                                                .padding(
                                                                                        top = 8.dp
                                                                                ),
                                                                horizontalArrangement =
                                                                        Arrangement.SpaceAround
                                                        ) {
                                                                ActionButton(
                                                                        text =
                                                                                stringResource(
                                                                                        R.string
                                                                                                .action_rename
                                                                                ),
                                                                        icon = Icons.Default.Edit,
                                                                        onClick =
                                                                                viewModel::onRenameClicked
                                                                )
                                                                ActionButton(
                                                                        text =
                                                                                stringResource(
                                                                                        R.string
                                                                                                .action_print
                                                                                ),
                                                                        icon = Icons.Default.Print,
                                                                        onClick = {
                                                                                viewModel.onPrint(context)
                                                                        }
                                                                )
                                                                ActionButton(
                                                                        text =
                                                                                stringResource(
                                                                                        R.string
                                                                                                .action_delete
                                                                                ),
                                                                        icon = Icons.Default.Delete,
                                                                        isDestructive = true,
                                                                        onClick = {
                                                                                viewModel.onDelete {
                                                                                        navController
                                                                                                .popBackStack(
                                                                                                        Screen.Home
                                                                                                                .route,
                                                                                                        false
                                                                                                )
                                                                                }
                                                                        }
                                                                )
                                                        }
                                                }
                                                Spacer(modifier = Modifier.height(24.dp))
                                        }
                                } else {
                                        // PROGRESS VIEW
                                        Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.fillMaxHeight()
                                        ) {
                                                Spacer(modifier = Modifier.weight(1f))

                                                Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                        val percent = (state.progressFraction * 100).roundToInt()

                                                        Box(
                                                                modifier = Modifier.size(180.dp),
                                                                contentAlignment = Alignment.Center
                                                        ) {
                                                                if (state.currentProgress == 0) {
                                                                        CircularProgressIndicator(
                                                                                modifier = Modifier.size(180.dp),
                                                                                strokeWidth = 12.dp,
                                                                                strokeCap = StrokeCap.Round
                                                                        )
                                                                } else {
                                                                        CircularProgressIndicator(
                                                                                progress = { animatedProgress },
                                                                                modifier = Modifier.size(180.dp),
                                                                                strokeWidth = 12.dp,
                                                                                strokeCap = StrokeCap.Round,
                                                                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                                                                        )
                                                                }
                                                                Text(
                                                                        text = "$percent%",
                                                                        style = MaterialTheme.typography.headlineMedium,
                                                                        fontWeight = FontWeight.Bold
                                                                )
                                                        }
                                                }
                                                Spacer(modifier = Modifier.height(24.dp))

                                                Column(
                                                        horizontalAlignment =
                                                                Alignment.CenterHorizontally
                                                ) {
                                                        Text(
                                                                text =
                                                                        stringResource(
                                                                                R.string
                                                                                        .status_processing_format,
                                                                                state.currentProgress,
                                                                                state.total
                                                                        ),
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .titleMedium
                                                        )
                                                        Text(
                                                                text =
                                                                        stringResource(
                                                                                R.string
                                                                                        .status_wait_msg
                                                                        ),
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .bodyMedium,
                                                                color =
                                                                        MaterialTheme.colorScheme
                                                                                .onSurfaceVariant
                                                        )
                                                }

                                                Spacer(modifier = Modifier.weight(1f))

                                                OutlinedButton(
                                                        onClick = viewModel::onCancelClicked,
                                                        modifier =
                                                                Modifier.fillMaxWidth()
                                                                        .padding(16.dp)
                                                                        .height(56.dp)
                                                ) { Text(stringResource(R.string.btn_cancel)) }
                                        }
                                }
                        }
                }
        }
}

@Composable
fun ActionButton(
        text: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        onClick: () -> Unit,
        isDestructive: Boolean = false
) {
        val contentColor =
                if (isDestructive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
        androidx.compose.material3.TextButton(onClick = onClick) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = icon, contentDescription = text, tint = contentColor)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text, color = contentColor)
                }
        }
}

@Composable
private fun RenameDialog(currentName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
        var text by
                androidx.compose.runtime.remember {
                        androidx.compose.runtime.mutableStateOf(currentName.removeSuffix(".pdf"))
                }

        androidx.compose.material3.AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.dialog_title_rename_pdf)) },
                text = {
                        androidx.compose.material3.OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text(stringResource(R.string.label_file_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                        )
                },
                confirmButton = {
                        Button(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                                Text(stringResource(R.string.action_rename))
                        }
                },
                dismissButton = {
                        androidx.compose.material3.TextButton(onClick = onDismiss) {
                                Text(stringResource(R.string.btn_cancel))
                        }
                }
        )
}
