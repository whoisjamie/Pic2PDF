package com.neopulsar.pic2pdf.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import coil.compose.rememberAsyncImagePainter
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.ads.BannerAd
import com.neopulsar.pic2pdf.core.data.repository.DEFAULT_DAILY_CREDITS
import com.neopulsar.pic2pdf.core.utils.PdfActions
import com.neopulsar.pic2pdf.ui.navigation.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(navController: NavController, viewModel: HomeViewModel = koinViewModel()) {
        val state by viewModel.state.collectAsState()
        val isPro by viewModel.isProUser.collectAsState()
        val credits by viewModel.creditBalance.collectAsState()
        val context = LocalContext.current

        var adReady by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(350)
            adReady = true
        }

        Scaffold(
                topBar = {
                        HomeTopBar(
                                isPro = isPro,
                                onProClicked = { navController.navigate(Screen.GoPro.route) }
                        )
                }
        ) { paddingValues ->
                Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                                Spacer(modifier = Modifier.height(16.dp))
                                if (isPro) {
                                        ProStatusChip()
                                } else {
                                        CreditsBar(
                                                currentCredits = credits,
                                                onGetMoreClicked = {
                                                        navController.navigate(
                                                                Screen.CreditsNav.route
                                                        ) {
                                                                popUpTo(
                                                                        navController.graph
                                                                                .findStartDestination()
                                                                                .id
                                                                ) { saveState = true }
                                                                launchSingleTop = true
                                                                restoreState = true
                                                        }
                                                }
                                        )
                                }
                                Spacer(modifier = Modifier.height(32.dp))
                                CreateNewPdfButton(
                                        onClick = {
                                                navController.navigate(Screen.ImageImport.route)
                                        }
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                RecentFilesSection(
                                        recentPdfs = state.recentPdfs,
                                        onPdfClicked = { pdfItem ->
                                                PdfActions.openPdf(context, pdfItem.uriString)
                                        },
                                        onCreateFirstPdfClicked = {
                                                navController.navigate(Screen.ImageImport.route)
                                        }
                                )
                        }
                        BannerAd(showAd = !isPro && adReady)
                }
        }
}

@Composable
private fun HomeTopBar(isPro: Boolean, onProClicked: () -> Unit) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
        ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = stringResource(R.string.app_logo_desc),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                        )
                }

                if (isPro) {
                        Surface(
                                color =
                                        com.neopulsar.pic2pdf.ui.theme.AppSecondary.copy(
                                                alpha = 0.1f
                                        ),
                                shape = CircleShape,
                                border =
                                        androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                com.neopulsar.pic2pdf.ui.theme.AppSecondary.copy(
                                                        alpha = 0.5f
                                                )
                                        )
                        ) {
                                Row(
                                        modifier =
                                                Modifier.padding(
                                                        horizontal = 12.dp,
                                                        vertical = 6.dp
                                                ),
                                        verticalAlignment = Alignment.CenterVertically
                                ) {
                                        Text(
                                                text = stringResource(R.string.pro_badge_text),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Black,
                                                color = com.neopulsar.pic2pdf.ui.theme.AppSecondary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                                text = "✨",
                                                style = MaterialTheme.typography.labelMedium
                                        )
                                }
                        }
                } else {
                        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                        Button(
                                onClick = {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                        onProClicked()
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors =
                                        ButtonDefaults.buttonColors(
                                                containerColor =
                                                        com.neopulsar.pic2pdf.ui.theme.AppSecondary,
                                                contentColor = Color.White
                                        ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                                Text(
                                        stringResource(R.string.pro_badge),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                )
                        }
                }
        }
}

@Composable
private fun ProStatusChip() {
        Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = com.neopulsar.pic2pdf.ui.theme.AppSecondary.copy(alpha = 0.12f)
        ) {
                Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        Text(
                                text = "✨",
                                style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                                text = stringResource(R.string.label_pro_unlimited),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.neopulsar.pic2pdf.ui.theme.AppSecondary
                        )
                }
        }
}

@Composable
private fun CreditsBar(currentCredits: Int, onGetMoreClicked: () -> Unit) {
        val isLow = currentCredits <= 2
        val warningColor =
                if (isLow) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceContainer
        val creditCountColor =
                if (isLow) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface

        Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = warningColor)
        ) {
                Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                                Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                ) {
                                        Text(
                                                text =
                                                        if (isLow)
                                                                stringResource(
                                                                        R.string.label_credits_low
                                                                )
                                                        else stringResource(R.string.label_credits),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color =
                                                        if (isLow) MaterialTheme.colorScheme.error
                                                        else
                                                                MaterialTheme.colorScheme
                                                                        .onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                                text = "$currentCredits/${DEFAULT_DAILY_CREDITS}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = creditCountColor
                                        )
                                }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                        Button(
                                onClick = {
                                        haptic.performHapticFeedback(
                                                androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                        )
                                        onGetMoreClicked()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                        ButtonDefaults.buttonColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme
                                                                .surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                                Text(
                                        text = stringResource(R.string.get_more_credits),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                )
                        }
                }
        }
}

@Composable
private fun CreateNewPdfButton(onClick: () -> Unit) {
        val gradientBrush =
                Brush.horizontalGradient(
                        colors =
                                listOf(
                                        com.neopulsar.pic2pdf.ui.theme.AppPrimary,
                                        com.neopulsar.pic2pdf.ui.theme.AppPrimaryLight
                                )
                )

        Card(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(160.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
                Box(modifier = Modifier.fillMaxSize().background(gradientBrush)) {
                        // Decorative circles
                        Box(
                                modifier =
                                        Modifier.size(200.dp)
                                                .offset(x = (-80).dp, y = (-80).dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.1f))
                        )
                        Box(
                                modifier =
                                        Modifier.size(150.dp)
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 50.dp, y = 50.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.1f))
                        )

                        Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                        ) {
                                Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.2f),
                                        modifier = Modifier.size(72.dp)
                                ) {
                                        Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                        imageVector =
                                                                Icons.Default.AddPhotoAlternate,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(36.dp),
                                                        tint = Color.White
                                                )
                                        }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                        stringResource(R.string.create_new_pdf),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                )
                                Text(
                                        stringResource(R.string.create_new_pdf_desc),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                )
                        }
                }
        }
}

@Composable
private fun RecentFilesSection(
        recentPdfs: List<RecentPdfItem>,
        onPdfClicked: (RecentPdfItem) -> Unit,
        onCreateFirstPdfClicked: () -> Unit
) {
        Column {
                Text(
                        text = stringResource(R.string.recent_files_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                )
                if (recentPdfs.isEmpty()) {
                        EmptyRecentsState(
                                onCreatePdfClicked = onCreateFirstPdfClicked
                        )
                } else {
                        LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                                items(recentPdfs) { pdf ->
                                        RecentPdfCard(pdf, onClick = { onPdfClicked(pdf) })
                                }
                        }
                }
        }
}

@Composable
private fun RecentPdfCard(item: RecentPdfItem, onClick: () -> Unit) {
        Card(
                modifier = Modifier.width(160.dp),
                shape = RoundedCornerShape(16.dp),
                colors =
                        CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                onClick = onClick
        ) {
                Column {
                        Box(
                                modifier =
                                        Modifier.fillMaxWidth()
                                                .aspectRatio(3f / 4f)
                                                .background(
                                                        MaterialTheme.colorScheme.surfaceVariant
                                                )
                        ) {
                                Image(
                                        painter =
                                                rememberAsyncImagePainter(
                                                        model = item.thumbnailPath
                                                                        ?: R.drawable
                                                                                .ic_launcher_background
                                                ),
                                        contentDescription =
                                                stringResource(
                                                        R.string.thumbnail_desc_format,
                                                        item.name
                                                ),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                )
                                // Gradient overlay at bottom of image for readability if needed,
                                // but let's keep it clean since text is below.
                        }

                        Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                                text = formatRelativeDate(item.creationTimestamp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                                text = item.fileSize,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun EmptyRecentsState(onCreatePdfClicked: () -> Unit) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        val gradientBrush = Brush.radialGradient(
                colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        Color.Transparent
                )
        )

        Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
        ) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                        Box(
                                modifier = Modifier
                                        .size(120.dp)
                                        .background(gradientBrush),
                                contentAlignment = Alignment.Center
                        ) {
                                Icon(
                                        imageVector = Icons.Default.FileCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                                text = stringResource(R.string.empty_recent_pdfs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                                text = stringResource(R.string.empty_msg_no_pdfs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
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

@Composable
fun formatRelativeDate(timestamp: Long): String {
        val creationDate = Date(timestamp)
        val now = Date()
        val diff = now.time - creationDate.time
        return when {
                TimeUnit.MILLISECONDS.toDays(diff) == 0L -> stringResource(R.string.date_today)
                TimeUnit.MILLISECONDS.toDays(diff) == 1L -> stringResource(R.string.date_yesterday)
                else -> {
                        val dateFormat = remember {
                                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                        }
                        remember(timestamp) { dateFormat.format(creationDate) }
                }
        }
}
