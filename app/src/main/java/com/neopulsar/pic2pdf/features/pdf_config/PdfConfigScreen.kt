package com.neopulsar.pic2pdf.features.pdf_config

import android.widget.Toast
import com.neopulsar.pic2pdf.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.ui.navigation.Screen
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfConfigurationScreen(
        navController: NavController,
        viewModel: PdfConfigViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val isPro by viewModel.isProUser.collectAsState()

    var showOutOfCreditsDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showOutOfCreditsDialog) {
        AlertDialog(
                onDismissRequest = { showOutOfCreditsDialog = false },
                title = { Text(stringResource(R.string.dialog_title_out_of_credits)) },
                text = { Text(stringResource(R.string.dialog_msg_out_of_credits)) },
                confirmButton = {
                    Button(
                            onClick = {
                                showOutOfCreditsDialog = false
                                navController.navigate(Screen.CreditsNav.route)
                            }
                    ) { Text(stringResource(R.string.btn_get_credits)) }
                },
                dismissButton = {
                    TextButton(onClick = { showOutOfCreditsDialog = false }) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is PdfConfigEvent.PdfGenerationStarted -> {
                    navController.navigate(Screen.PdfProgress.withArgs(event.workId))
                }
                PdfConfigEvent.ShowOutOfCreditsDialog -> {
                    showOutOfCreditsDialog = true
                }
                else -> Unit
            }
        }
    }

    Scaffold(
            topBar = {
                TopAppBar(
                        title = { Text(stringResource(R.string.screen_title_customize_pdf)) },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back)
                                )
                            }
                        }
                )
            },
            bottomBar = {
                Surface(shadowElevation = 8.dp) {
                    Button(
                            onClick = { viewModel.onEvent(PdfConfigEvent.OnGeneratePdfClicked) },
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                    ) {
                        Text(
                                stringResource(R.string.generate_pdf),
                                style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
    ) { padding ->
        Column(
                modifier =
                        Modifier.padding(padding)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ConfigSection(title = stringResource(R.string.section_layout)) {
                PageSizeSelector(
                        selected = state.pageSize,
                        onSelected = { viewModel.onEvent(PdfConfigEvent.OnPageSizeChanged(it)) }
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                        stringResource(R.string.label_orientation),
                        style = MaterialTheme.typography.bodyLarge
                )
                SegmentedButtonToggle(
                        options =
                                PageOrientation.entries.map {
                                    it.name.lowercase().replaceFirstChar(Char::titlecase)
                                },
                        selectedIndex = PageOrientation.entries.indexOf(state.orientation),
                        onSelectedIndex = { index ->
                            viewModel.onEvent(
                                    PdfConfigEvent.OnOrientationChanged(
                                            PageOrientation.entries[index]
                                    )
                            )
                        }
                )
            }

            ConfigSection(title = stringResource(R.string.section_quality)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                            stringResource(R.string.label_image_quality),
                            style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                            "${(state.imageQuality * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                        value = state.imageQuality,
                        onValueChange = {
                            viewModel.onEvent(PdfConfigEvent.OnImageQualityChanged(it))
                        },
                        valueRange = 0.4f..1.0f
                )
                Text(
                        stringResource(R.string.quality_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ConfigSection(title = stringResource(R.string.section_content)) {
                SwitchRow(
                        text = stringResource(R.string.label_add_page_numbers),
                        checked = state.showPageNumbers,
                        onCheckedChange = {
                            viewModel.onEvent(PdfConfigEvent.OnShowPageNumbersChanged(it))
                        }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                SwitchRow(
                        text = stringResource(R.string.label_remove_watermark),
                        checked = state.removeWatermark,
                        onCheckedChange = { checked ->
                            if (isPro) {
                                viewModel.onEvent(PdfConfigEvent.OnRemoveWatermarkChanged(checked))
                            } else {
                                Toast.makeText(
                                                context,
                                                context.getString(R.string.msg_pro_feature_only),
                                                Toast.LENGTH_SHORT
                                        )
                                        .show()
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
private fun SegmentedButtonToggle(
        options: List<String>,
        selectedIndex: Int,
        onSelectedIndex: (Int) -> Unit,
) {
    Row(
            modifier =
                    Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .height(IntrinsicSize.Min)
    ) {
        options.forEachIndexed { index, text ->
            val selected = index == selectedIndex
            Button(
                    onClick = { onSelectedIndex(index) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(0.dp),
                    colors =
                            ButtonDefaults.buttonColors(
                                    containerColor =
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor =
                                            if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                    elevation =
                            if (selected) ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            else ButtonDefaults.buttonElevation(0.dp)
            ) { Text(text) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageSizeSelector(selected: PageSize, onSelected: (PageSize) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Text(stringResource(R.string.label_page_size), style = MaterialTheme.typography.bodyLarge)

        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                    readOnly = true,
                    value = selected.name,
                    onValueChange = {},
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier =
                            Modifier.fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )

            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                PageSize.entries.forEach { size ->
                    DropdownMenuItem(
                            text = { Text(size.name) },
                            onClick = {
                                expanded = false
                                onSelected(size)
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
        )
        Card {
            Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
            )
        }
    }
}

@Composable
private fun SwitchRow(
        text: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        isProFeature: Boolean = false,
        isProUser: Boolean = true
) {
    Column {
        Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text, style = MaterialTheme.typography.bodyLarge)
                if (isProFeature) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                            Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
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
                    stringResource(R.string.label_available_in_pro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
