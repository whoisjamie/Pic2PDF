package com.neopulsar.pic2pdf.features.home

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.ads.BannerAd
import com.neopulsar.pic2pdf.core.data.repository.DEFAULT_DAILY_CREDITS
import com.neopulsar.pic2pdf.ui.navigation.Screen
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(navController: NavController, viewModel: HomeViewModel = koinViewModel()) {
        val state by viewModel.state.collectAsState()
        val isPro by viewModel.isProUser.collectAsState()
        val credits by viewModel.creditBalance.collectAsState()
        val context = LocalContext.current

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
                                CreditsBar(
                                        currentCredits = credits,
                                        onGetMoreClicked = {
                                                navController.navigate(Screen.CreditsNav.route)
                                        }
                                )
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
                                                val openIntent =
                                                        Intent(Intent.ACTION_VIEW).apply {
                                                                setDataAndType(
                                                                        pdfItem.uriString.toUri(),
                                                                        "application/pdf"
                                                                )
                                                                addFlags(
                                                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                                )
                                                        }
                                                context.startActivity(
                                                        Intent.createChooser(
                                                                openIntent,
                                                                "Open PDF with..."
                                                        )
                                                )
                                        }
                                )
                        }
                        BannerAd(showAd = !isPro)
                }
        }
}

@Composable
private fun HomeTopBar(isPro: Boolean, onProClicked: () -> Unit) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
        ) {
                Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = stringResource(R.string.app_logo_desc),
                        tint = MaterialTheme.colorScheme.primary, // Tint logo with primary color
                        modifier = Modifier.size(32.dp)
                )
                Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                )
                if (isPro) {
                        Text("✨", modifier = Modifier.size(32.dp))
                } else {
                        Button(
                                onClick = onProClicked,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors =
                                        ButtonDefaults.buttonColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme
                                                                .secondary, // Amber
                                                contentColor =
                                                        MaterialTheme.colorScheme
                                                                .onSecondary // Black
                                        )
                        ) {
                                Text(
                                        stringResource(R.string.pro_badge),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                )
                        }
                }
        }
}

@Composable
private fun CreditsBar(currentCredits: Int, onGetMoreClicked: () -> Unit) {
        Row(
                modifier =
                        Modifier.fillMaxWidth()
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
                Text(
                        text =
                                stringResource(
                                        R.string.credits_format,
                                        currentCredits,
                                        DEFAULT_DAILY_CREDITS
                                ),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                )
                VerticalDivider()
                Row(
                        modifier =
                                Modifier.weight(1f)
                                        .clickable(onClick = onGetMoreClicked)
                                        .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                ) {
                        Text(
                                text = stringResource(R.string.get_more_credits),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                                stringResource(R.string.plus_icon),
                                color = MaterialTheme.colorScheme.primary
                        )
                }
        }
}

@Composable
private fun CreateNewPdfButton(onClick: () -> Unit) {
        Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(144.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
        ) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                        Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                                stringResource(R.string.create_new_pdf),
                                style = MaterialTheme.typography.titleMedium
                        )
                }
        }
}

@Composable
private fun RecentFilesSection(
        recentPdfs: List<RecentPdfItem>,
        onPdfClicked: (RecentPdfItem) -> Unit
) {
        Column {
                Text(
                        text = stringResource(R.string.recent_files_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                )
                if (recentPdfs.isEmpty()) {
                        EmptyRecentsState()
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
                modifier = Modifier.width(160.dp).clickable(onClick = onClick),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
                Column {
                        Image(
                                painter =
                                        rememberAsyncImagePainter(
                                                model = item.thumbnailPath
                                                                ?: R.drawable.ic_launcher_background
                                        ),
                                contentDescription =
                                        stringResource(R.string.thumbnail_desc_format, item.name),
                                modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f),
                                contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                        text = item.creationDate,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        }
                }
        }
}

@Composable
private fun EmptyRecentsState() {
        Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), // Increased padding
                contentAlignment = Alignment.Center
        ) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                        // Icon with circular background
                        Box(
                                modifier =
                                        Modifier.size(80.dp)
                                                .clip(CircleShape)
                                                .background(
                                                        MaterialTheme.colorScheme.primaryContainer
                                                                .copy(alpha = 0.5f)
                                                ),
                                contentAlignment = Alignment.Center
                        ) {
                                Icon(
                                        imageVector = Icons.Default.FileCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                                text = stringResource(R.string.empty_recent_pdfs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                        )
                }
        }
}
