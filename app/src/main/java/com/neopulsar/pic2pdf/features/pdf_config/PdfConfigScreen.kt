package com.neopulsar.pic2pdf.features.pdf_config

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.BrandingWatermark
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.ImagesPerPage
import com.neopulsar.pic2pdf.core.model.PageOrientation
import com.neopulsar.pic2pdf.core.model.PageSize
import com.neopulsar.pic2pdf.core.model.PdfDpi
import com.neopulsar.pic2pdf.ui.navigation.Screen
import com.neopulsar.pic2pdf.ui.theme.AppPrimary
import com.neopulsar.pic2pdf.ui.theme.AppSecondary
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
        val firstImageUri by viewModel.firstImageUri.collectAsState()

        var showOutOfCreditsDialog by remember { mutableStateOf(false) }
        val context = LocalContext.current
        val proFeatureOnlyMessage = stringResource(R.string.msg_pro_feature_only)

        if (showOutOfCreditsDialog) {
                OutOfCreditsDialog(
                        onDismiss = { showOutOfCreditsDialog = false },
                        onGetCredits = {
                                showOutOfCreditsDialog = false
                                navController.navigate(Screen.CreditsNav.route)
                        }
                )
        }

        LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                        when (event) {
                                is PdfConfigEvent.PdfGenerationStarted -> {
                                        navController.navigate(
                                                Screen.PdfProgress.withArgs(event.workId)
                                        )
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
                        CenterAlignedTopAppBar(
                                title = {
                                        Text(
                                                stringResource(R.string.screen_title_customize_pdf),
                                                style =
                                                        MaterialTheme.typography.titleMedium.copy(
                                                                fontWeight = FontWeight.Bold
                                                        )
                                        )
                                },
                                navigationIcon = {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                                Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription =
                                                                stringResource(R.string.cd_back)
                                                )
                                        }
                                },
                                colors =
                                        TopAppBarDefaults.topAppBarColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme.background
                                        )
                        )
                },
                bottomBar = {
                        GenerateButton(
                                onClick = { viewModel.onEvent(PdfConfigEvent.OnGeneratePdfClicked) }
                        )
                }
        ) { padding ->
                Column(
                        modifier =
                                Modifier.padding(padding)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                        // First image preview
                        firstImageUri?.let { uri ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Box(
                                                modifier = Modifier
                                                        .fillMaxWidth(0.42f)
                                                        .aspectRatio(1f / 1.414f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                                AsyncImage(
                                                        model = uri,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                )
                                        }
                                }
                        }

                        // Filename field
                        OutlinedTextField(
                                value = state.outputFilename,
                                onValueChange = {
                                        viewModel.onEvent(PdfConfigEvent.OnFilenameChanged(it))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.label_pdf_filename)) },
                                placeholder = { Text(stringResource(R.string.hint_filename)) },
                                leadingIcon = {
                                        Icon(
                                                Icons.Default.Description,
                                                contentDescription = null,
                                                tint = AppPrimary
                                        )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                        OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = AppPrimary,
                                                unfocusedBorderColor =
                                                        MaterialTheme.colorScheme.outline.copy(
                                                                alpha = 0.5f
                                                        )
                                        )
                        )

                        // Layout Section
                        ConfigSection(title = stringResource(R.string.section_layout)) {
                                PageSizeSelector(
                                        selected = state.pageSize,
                                        onSelect = {
                                                viewModel.onEvent(
                                                        PdfConfigEvent.OnPageSizeChanged(it)
                                                )
                                        }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                OrientationSelector(
                                        selected = state.orientation,
                                        onSelected = {
                                                viewModel.onEvent(
                                                        PdfConfigEvent.OnOrientationChanged(it)
                                                )
                                        }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                ScaleModeSelector(
                                        selected = state.scaleMode,
                                        onSelected = {
                                                viewModel.onEvent(
                                                        PdfConfigEvent.OnScaleModeChanged(it)
                                                )
                                        }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                MarginSelector(
                                        selected = state.margin,
                                        onSelect = {
                                                viewModel.onEvent(
                                                        PdfConfigEvent.OnMarginChanged(it)
                                                )
                                        }
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                ImagesPerPageSelector(
                                        selected = state.imagesPerPage,
                                        isProUser = isPro,
                                        onSelect = { value ->
                                                if (isPro || value == ImagesPerPage.ONE) {
                                                        viewModel.onEvent(PdfConfigEvent.OnImagesPerPageChanged(value))
                                                } else {
                                                        Toast.makeText(context, proFeatureOnlyMessage, Toast.LENGTH_SHORT).show()
                                                }
                                        }
                                )
                        }

                        // Quality Section
                        ConfigSection(title = stringResource(R.string.section_quality)) {
                                QualitySlider(
                                        quality = state.imageQuality,
                                        onValueChange = {
                                                viewModel.onEvent(
                                                        PdfConfigEvent.OnImageQualityChanged(it)
                                                )
                                        }
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                DpiSelector(
                                        selected = state.dpi,
                                        isProUser = isPro,
                                        onSelect = {
                                                viewModel.onEvent(PdfConfigEvent.OnDpiChanged(it))
                                        },
                                        onProRequired = {
                                                Toast.makeText(
                                                                context,
                                                                proFeatureOnlyMessage,
                                                                Toast.LENGTH_SHORT
                                                        )
                                                        .show()
                                        }
                                )
                        }

                        // Content Section
                        ConfigSection(title = stringResource(R.string.section_content)) {
                                ConfigOptionRow(
                                        title = stringResource(R.string.label_add_page_numbers),
                                        icon = Icons.Default.FormatListNumbered,
                                        checked = state.showPageNumbers,
                                        onCheckedChange = {
                                                viewModel.onEvent(PdfConfigEvent.OnShowPageNumbersChanged(it))
                                        }
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                ConfigOptionRow(
                                        title = stringResource(R.string.label_remove_watermark),
                                        icon = Icons.AutoMirrored.Filled.BrandingWatermark,
                                        checked = state.removeWatermark,
                                        onCheckedChange = { checked ->
                                                if (isPro) {
                                                        viewModel.onEvent(PdfConfigEvent.OnRemoveWatermarkChanged(checked))
                                                } else {
                                                        Toast.makeText(context, proFeatureOnlyMessage, Toast.LENGTH_SHORT).show()
                                                }
                                        },
                                        isProFeature = true,
                                        isProUser = isPro
                                )

                                // Custom watermark text — shown when watermark is applied (not removed)
                                if (isPro && !state.removeWatermark) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedTextField(
                                                value = state.customWatermarkText,
                                                onValueChange = {
                                                        viewModel.onEvent(PdfConfigEvent.OnCustomWatermarkChanged(it))
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                label = { Text(stringResource(R.string.label_custom_watermark)) },
                                                placeholder = { Text(stringResource(R.string.hint_custom_watermark)) },
                                                leadingIcon = {
                                                        Icon(Icons.Default.Edit, contentDescription = null, tint = AppPrimary)
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = AppPrimary,
                                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                )
                                        )
                                }
                        }

                        // Quality Enhancement Section (Pro)
                        ConfigSection(title = stringResource(R.string.section_enhancement)) {
                                ConfigOptionRow(
                                        title = stringResource(R.string.label_auto_enhance),
                                        icon = Icons.Default.AutoFixHigh,
                                        checked = state.autoEnhance,
                                        onCheckedChange = { checked ->
                                                if (isPro) {
                                                        viewModel.onEvent(PdfConfigEvent.OnAutoEnhanceChanged(checked))
                                                } else {
                                                        Toast.makeText(context, proFeatureOnlyMessage, Toast.LENGTH_SHORT).show()
                                                }
                                        },
                                        isProFeature = true,
                                        isProUser = isPro
                                )
                                if (!isPro || !state.autoEnhance) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                                text = stringResource(R.string.label_auto_enhance_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(start = 4.dp)
                                        )
                                }
                        }

                        // OCR Section (Pro)
                        ConfigSection(title = stringResource(R.string.section_ocr)) {
                                ConfigOptionRow(
                                        title = stringResource(R.string.label_ocr_searchable),
                                        icon = Icons.Default.TextFields,
                                        checked = state.ocrEnabled,
                                        onCheckedChange = { checked ->
                                                if (isPro) {
                                                        viewModel.onEvent(PdfConfigEvent.OnOcrEnabledChanged(checked))
                                                } else {
                                                        Toast.makeText(context, proFeatureOnlyMessage, Toast.LENGTH_SHORT).show()
                                                }
                                        },
                                        isProFeature = true,
                                        isProUser = isPro
                                )
                                if (!isPro || !state.ocrEnabled) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                                text = stringResource(R.string.label_ocr_searchable_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.padding(start = 4.dp)
                                        )
                                }
                        }

                        // Security Section (Pro)
                        ConfigSection(title = stringResource(R.string.section_security)) {
                                if (!isPro) {
                                        ProLockedRow(
                                                label = stringResource(R.string.label_pdf_password),
                                                onUpgradeTapped = {
                                                        Toast.makeText(context, proFeatureOnlyMessage, Toast.LENGTH_SHORT).show()
                                                }
                                        )
                                } else {
                                        var passwordVisible by remember { mutableStateOf(false) }
                                        OutlinedTextField(
                                                value = state.pdfPassword,
                                                onValueChange = {
                                                        viewModel.onEvent(PdfConfigEvent.OnPasswordChanged(it))
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                label = { Text(stringResource(R.string.label_pdf_password)) },
                                                placeholder = { Text(stringResource(R.string.hint_pdf_password)) },
                                                leadingIcon = {
                                                        Icon(Icons.Default.Lock, contentDescription = null, tint = AppPrimary)
                                                },
                                                trailingIcon = {
                                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                                Icon(
                                                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                                        contentDescription = null
                                                                )
                                                        }
                                                },
                                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = AppPrimary,
                                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                )
                                        )
                                }
                        }

                        // Add extra spacing at the bottom so content isn't hidden by the FAB
                        Spacer(modifier = Modifier.height(80.dp))
                }
        }
}

@Composable
private fun GenerateButton(onClick: () -> Unit) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Box(
                modifier =
                        Modifier.fillMaxWidth()
                                .padding(16.dp)
                                .padding(bottom = 16.dp) // Extra padding for navigation bar
        ) {
                Button(
                        onClick = {
                                haptic.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType
                                                .LongPress
                                )
                                onClick()
                        },
                        modifier =
                                Modifier.fillMaxWidth()
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                        colors =
                                ButtonDefaults.buttonColors(
                                        containerColor = AppPrimary,
                                        contentColor = Color.White
                                ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                        Text(
                                text = stringResource(R.string.generate_pdf),
                                style =
                                        MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold
                                        )
                        )
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageSizeSelector(selected: PageSize, onSelect: (PageSize) -> Unit) {
        var expanded by remember { mutableStateOf(false) }
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

        Column {
                Text(
                        text = stringResource(R.string.label_page_size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                )

                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                                modifier = Modifier.fillMaxWidth().menuAnchor(
                                        androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                ),
                                readOnly = true,
                                value = selected.name,
                                onValueChange = {},
                                trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = expanded
                                        )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                        OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = AppPrimary,
                                                unfocusedBorderColor =
                                                        MaterialTheme.colorScheme.outline.copy(
                                                                alpha = 0.5f
                                                        )
                                        )
                        )
                        ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                        ) {
                                PageSize.entries.forEach { size ->
                                        DropdownMenuItem(
                                                text = { Text(size.name) },
                                                onClick = {
                                                        haptic.performHapticFeedback(
                                                                androidx.compose.ui.hapticfeedback
                                                                        .HapticFeedbackType
                                                                        .LongPress
                                                        )
                                                        expanded = false
                                                        onSelect(size)
                                                },
                                                contentPadding =
                                                        ExposedDropdownMenuDefaults
                                                                .ItemContentPadding
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun ScaleModeSelector(
        selected: com.neopulsar.pic2pdf.core.model.ScaleMode,
        onSelected: (com.neopulsar.pic2pdf.core.model.ScaleMode) -> Unit
) {
        Column {
                Text(
                        text = stringResource(R.string.label_scale_mode),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        com.neopulsar.pic2pdf.core.model.ScaleMode.entries.forEach { mode ->
                                OptionCard(
                                        modifier = Modifier.weight(1f),
                                        title =
                                                mode.name.lowercase().replaceFirstChar {
                                                        it.uppercase()
                                                },
                                        // Use a generic icon if specific ones aren't available yet,
                                        // or map them
                                        icon =
                                                when (mode) {
                                                        com.neopulsar.pic2pdf.core.model.ScaleMode
                                                                .FIT ->
                                                                Icons.Default
                                                                        .CropLandscape // Placeholder
                                                        com.neopulsar.pic2pdf.core.model.ScaleMode
                                                                .STRETCH ->
                                                                Icons.Default
                                                                        .CropFree // Placeholder
                                                        com.neopulsar.pic2pdf.core.model.ScaleMode
                                                                .CROP ->
                                                                Icons.Default.Crop // Placeholder
                                                },
                                        selected = selected == mode,
                                        onClick = { onSelected(mode) }
                                )
                        }
                }
        }
}

@Composable
private fun MarginSelector(
        selected: com.neopulsar.pic2pdf.core.model.PdfMargin,
        onSelect: (com.neopulsar.pic2pdf.core.model.PdfMargin) -> Unit
) {
        Column {
                Text(
                        text = stringResource(R.string.label_margins),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        com.neopulsar.pic2pdf.core.model.PdfMargin.entries.forEach { margin ->
                                OptionCard(
                                        modifier = Modifier.weight(1f),
                                        title =
                                                margin.name.lowercase().replaceFirstChar {
                                                        it.uppercase()
                                                },
                                        icon =
                                                Icons.AutoMirrored.Filled
                                                        .BrandingWatermark, // Placeholder icon
                                        selected = selected == margin,
                                        onClick = { onSelect(margin) }
                                )
                        }
                }
        }
}

@Composable
private fun OrientationSelector(selected: PageOrientation, onSelected: (PageOrientation) -> Unit) {
        Column {
                Text(
                        text = stringResource(R.string.label_orientation),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                        OptionCard(
                                modifier = Modifier.weight(1f),
                                title = "Portrait",
                                icon = Icons.Default.CropPortrait,
                                selected = selected == PageOrientation.PORTRAIT,
                                onClick = { onSelected(PageOrientation.PORTRAIT) }
                        )
                        OptionCard(
                                modifier = Modifier.weight(1f),
                                title = "Landscape",
                                icon = Icons.Default.CropLandscape,
                                selected = selected == PageOrientation.LANDSCAPE,
                                onClick = { onSelected(PageOrientation.LANDSCAPE) }
                        )
                }
        }
}

@Composable
private fun OptionCard(
        modifier: Modifier = Modifier,
        title: String,
        icon: ImageVector,
        selected: Boolean,
        onClick: () -> Unit
) {
        val borderColor by
                animateColorAsState(
                        targetValue =
                                if (selected) AppPrimary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        label = "BorderColor"
                )
        val backgroundColor by
                animateColorAsState(
                        targetValue =
                                if (selected) AppPrimary.copy(alpha = 0.1f)
                                else MaterialTheme.colorScheme.surface,
                        label = "BackgroundColor"
                )

        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Surface(
                modifier =
                        modifier.height(80.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                        onClick = {
                                                haptic.performHapticFeedback(
                                                        androidx.compose.ui.hapticfeedback
                                                                .HapticFeedbackType.LongPress
                                                )
                                                onClick()
                                        }
                                )
                                .border(2.dp, borderColor, RoundedCornerShape(12.dp)),
                color = backgroundColor,
                tonalElevation = if (selected) 4.dp else 0.dp
        ) {
                Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(4.dp) // Add padding for smaller cards
                ) {
                        Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint =
                                        if (selected) AppPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                color =
                                        if (selected) AppPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1 // Ensure text doesn't wrap awkwardly
                        )
                }
        }
}

@Composable
private fun QualitySlider(quality: Float, onValueChange: (Float) -> Unit) {
        val percentage = (quality * 100).roundToInt()
        val color =
                when {
                        percentage > 80 -> Color(0xFF10B981) // Green
                        percentage > 50 -> Color(0xFFF59E0B) // Amber
                        else -> Color(0xFFEF4444) // Red
                }

        Column {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        Text(
                                text = stringResource(R.string.label_image_quality),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                                text = "$percentage%",
                                style = MaterialTheme.typography.titleMedium,
                                color = color,
                                fontWeight = FontWeight.Bold
                        )
                }
                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                Slider(
                        value = quality,
                        onValueChange = onValueChange,
                        onValueChangeFinished = {
                                haptic.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType
                                                .TextHandleMove
                                )
                        },
                        valueRange = 0.1f..1.0f, // Allowed a bit lower quality if needed
                        colors =
                                SliderDefaults.colors(
                                        thumbColor = AppPrimary,
                                        activeTrackColor = AppPrimary,
                                        inactiveTrackColor = AppPrimary.copy(alpha = 0.2f)
                                )
                )
                Text(
                        text = stringResource(R.string.quality_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
        }
}

@Composable
private fun ConfigOptionRow(
        title: String,
        icon: ImageVector,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        isProFeature: Boolean = false,
        isProUser: Boolean = false
) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Row(
                modifier =
                        Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .clickable(enabled = !isProFeature || isProUser) {
                                        haptic.performHapticFeedback(
                                                androidx.compose.ui.hapticfeedback
                                                        .HapticFeedbackType.LongPress
                                        )
                                        onCheckedChange(!checked)
                                }
                                .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
                Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint =
                                if (checked) AppPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                )
                                if (isProFeature) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                                imageVector = Icons.Default.WorkspacePremium,
                                                contentDescription =
                                                        stringResource(R.string.pro_badge),
                                                tint = AppSecondary,
                                                modifier = Modifier.size(16.dp)
                                        )
                                }
                        }
                        if (isProFeature && !isProUser) {
                                Text(
                                        text = stringResource(R.string.label_available_in_pro),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        }
                }
                Switch(
                        checked = checked,
                        onCheckedChange = null, // Handled by Row click
                        colors =
                                SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AppPrimary,
                                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                        uncheckedTrackColor =
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                )
        }
}

@Composable
private fun ImagesPerPageSelector(
        selected: ImagesPerPage,
        isProUser: Boolean,
        onSelect: (ImagesPerPage) -> Unit
) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                                text = stringResource(R.string.section_images_per_page),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = stringResource(R.string.pro_badge),
                                tint = AppSecondary,
                                modifier = Modifier.size(16.dp)
                        )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val options = listOf(
                                ImagesPerPage.ONE to stringResource(R.string.label_1_up),
                                ImagesPerPage.TWO to stringResource(R.string.label_2_up),
                                ImagesPerPage.FOUR to stringResource(R.string.label_4_up),
                                ImagesPerPage.SIX to stringResource(R.string.label_6_up)
                        )
                        options.forEach { (value, label) ->
                                OptionCard(
                                        modifier = Modifier.weight(1f),
                                        title = label,
                                        icon = Icons.Default.GridView,
                                        selected = selected == value,
                                        onClick = {
                                                haptic.performHapticFeedback(
                                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                                )
                                                onSelect(value)
                                        }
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                )
                Column(content = content)
        }
}

@Composable
fun OutOfCreditsDialog(onDismiss: () -> Unit, onGetCredits: () -> Unit) {
        AlertDialog(
                onDismissRequest = onDismiss,
                icon = { Icon(Icons.Default.WorkspacePremium, contentDescription = null) },
                title = { Text(text = stringResource(R.string.dialog_title_out_of_credits)) },
                text = { Text(text = stringResource(R.string.dialog_msg_out_of_credits)) },
                confirmButton = {
                        Button(onClick = onGetCredits) {
                                Text(stringResource(R.string.btn_get_credits))
                        }
                },
                dismissButton = {
                        TextButton(onClick = onDismiss) {
                                Text(stringResource(R.string.btn_cancel))
                        }
                }
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DpiSelector(
        selected: PdfDpi,
        isProUser: Boolean,
        onSelect: (PdfDpi) -> Unit,
        onProRequired: () -> Unit
) {
        var expanded by remember { mutableStateOf(false) }
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

        Column {
                Text(
                        text = stringResource(R.string.label_dpi),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                )

                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                                modifier = Modifier.fillMaxWidth().menuAnchor(
                                        androidx.compose.material3.ExposedDropdownMenuAnchorType
                                                .PrimaryNotEditable
                                ),
                                readOnly = true,
                                value = getDpiLabel(selected),
                                onValueChange = {},
                                trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = expanded
                                        )
                                },
                                leadingIcon = {
                                        Icon(
                                                Icons.Default.HighQuality,
                                                contentDescription = null,
                                                tint = AppPrimary,
                                                modifier = Modifier.size(24.dp)
                                        )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                        OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = AppPrimary,
                                                unfocusedBorderColor =
                                                        MaterialTheme.colorScheme.outline.copy(
                                                                alpha = 0.5f
                                                        )
                                        )
                        )
                        ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                        ) {
                                PdfDpi.entries.forEach { dpi ->
                                        val isProFeature = dpi == PdfDpi.DPI_300
                                        DropdownMenuItem(
                                                text = {
                                                        Row(
                                                                verticalAlignment =
                                                                        Alignment.CenterVertically
                                                        ) {
                                                                Text(getDpiLabel(dpi))
                                                                if (isProFeature) {
                                                                        Spacer(
                                                                                modifier =
                                                                                        Modifier.width(
                                                                                                8.dp
                                                                                        )
                                                                        )
                                                                        Icon(
                                                                                imageVector =
                                                                                        Icons.Default
                                                                                                .WorkspacePremium,
                                                                                contentDescription =
                                                                                        stringResource(
                                                                                                R.string
                                                                                                        .pro_badge
                                                                                        ),
                                                                                tint = AppSecondary,
                                                                                modifier =
                                                                                        Modifier.size(
                                                                                                16.dp
                                                                                        )
                                                                        )
                                                                }
                                                        }
                                                },
                                                onClick = {
                                                        haptic.performHapticFeedback(
                                                                androidx.compose.ui.hapticfeedback
                                                                        .HapticFeedbackType
                                                                        .LongPress
                                                        )
                                                        expanded = false
                                                        if (isProFeature && !isProUser) {
                                                                onProRequired()
                                                        } else {
                                                                onSelect(dpi)
                                                        }
                                                },
                                                contentPadding =
                                                        ExposedDropdownMenuDefaults
                                                                .ItemContentPadding
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun getDpiLabel(dpi: PdfDpi): String {
        return when (dpi) {
                PdfDpi.DPI_72 -> stringResource(R.string.dpi_72)
                PdfDpi.DPI_150 -> stringResource(R.string.dpi_150)
                PdfDpi.DPI_300 -> stringResource(R.string.dpi_300)
        }
}

@Composable
private fun ProLockedRow(label: String, onUpgradeTapped: () -> Unit) {
        Row(
                modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { onUpgradeTapped() }
                        .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null,
                                        tint = AppSecondary, modifier = Modifier.size(16.dp))
                        }
                        Text(stringResource(R.string.label_available_in_pro),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
        }
}
