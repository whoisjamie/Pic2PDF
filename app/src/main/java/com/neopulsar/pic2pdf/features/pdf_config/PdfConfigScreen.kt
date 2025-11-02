package com.neopulsar.pic2pdf.features.pdf_config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.navigation.Screen
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfConfigurationScreen(
    navController: NavController,
    viewModel: PdfConfigViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val isPro by viewModel.isProUser.collectAsState()

    // Listen for the "Generate" event to navigate to the progress screen
    LaunchedEffect(key1 = true) {
        viewModel.events.collectLatest { event ->
            if (event == PdfConfigEvent.OnGeneratePdfClicked) {
                // TODO: Navigate to the new PdfProgressScreen
                navController.popBackStack(Screen.Home.route, false)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customize PDF") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.cd_navigate_back))
                    }
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = { viewModel.onEvent(PdfConfigEvent.OnGeneratePdfClicked) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp)
                ) {
                    Text("Generate PDF", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Layout Section
            ConfigSection(title = "Layout") {
                // TODO: Add Page Size and Orientation selectors from the design
            }

            // Quality Section
            ConfigSection(title = "Quality") {
                val qualityPercent = (state.imageQuality * 100).roundToInt()
                Text("Image Quality: $qualityPercent%", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = state.imageQuality,
                    onValueChange = { viewModel.onEvent(PdfConfigEvent.OnImageQualityChanged(it)) },
                    valueRange = 0.4f..1.0f
                )
                Text(
                    "Higher = better quality, larger file size",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Content Section
            ConfigSection(title = "Content") {
                SwitchRow(
                    text = "Add page numbers",
                    checked = state.showPageNumbers,
                    onCheckedChange = { viewModel.onEvent(PdfConfigEvent.OnShowPageNumbersChanged(it)) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SwitchRow(
                    text = "Remove watermark",
                    checked = state.removeWatermark,
                    onCheckedChange = {
                        if (isPro) {
                            viewModel.onEvent(PdfConfigEvent.OnRemoveWatermarkChanged(it))
                        } else {
                            navController.navigate(Screen.GoPro.route)
                        }
                    },
                    isProFeature = true,
                    isProUser = isPro
                )
            }
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            content = { Column(modifier = Modifier.padding(16.dp), content = content) }
        )
    }
}

@Composable
private fun SwitchRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isProFeature: Boolean = false,
    isProUser: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            if (isProFeature) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    Icons.Default.WorkspacePremium,
                    contentDescription = "Pro Feature",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = if (isProFeature) isProUser else true
        )
    }
    if (isProFeature && !isProUser) {
        Text(
            "Available in Pro plan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}