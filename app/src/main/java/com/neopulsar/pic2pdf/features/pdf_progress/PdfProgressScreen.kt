package com.neopulsar.pic2pdf.features.pdf_progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    val animatedProgress by
            animateFloatAsState(
                    targetValue = state.progressFraction,
                    animationSpec = tween(durationMillis = 500),
                    label = "ProgressAnimation"
            )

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
                                        if (isComplete) stringResource(R.string.status_complete)
                                        else stringResource(R.string.status_creating_pdf)
                                )
                            }
                        },
                        // The navigation icon is intentionally left out to keep the user focused
                        navigationIcon = {}
                )
            }
    ) { paddingValues ->
        Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
        ) {
            Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxHeight()
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                    if (!state.isComplete) {
                        CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 12.dp,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                        )
                    }

                    // Show percentage while processing, checkmark on completion
                    AnimatedContent(
                            targetState = state.isComplete,
                            label = "ProgressContentAnimation"
                    ) { isComplete ->
                        if (isComplete) {
                            // Animated Checkmark
                            Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(120.dp),
                                    tint = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            val percent = (state.progressFraction * 100).roundToInt()
                            Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                // --- THIS IS THE UPDATED SECTION ---
                AnimatedContent(targetState = state.isComplete, label = "StatusTextAnimation") {
                        isComplete ->
                    if (isComplete) {
                        Text(
                                text = stringResource(R.string.status_pdf_ready),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                    text =
                                            stringResource(
                                                    R.string.status_processing_format,
                                                    state.currentProgress,
                                                    state.total
                                            ),
                                    style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                    text = stringResource(R.string.status_wait_msg),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                // --- END OF UPDATED SECTION ---

                Spacer(modifier = Modifier.weight(1f))

                if (state.isComplete) {
                    Button(
                            onClick = {
                                state.resultPdfId?.let { pdfId ->
                                    navController.navigate(Screen.PdfResult.withArgs(pdfId)) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                }
                                        ?: navController.popBackStack(Screen.Home.route, false)
                            },
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                    ) { Text(stringResource(R.string.btn_view_pdf)) }
                } else {
                    OutlinedButton(
                            onClick = viewModel::onCancelClicked,
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                    ) { Text(stringResource(R.string.btn_cancel)) }
                }
            }
        }
    }
}
