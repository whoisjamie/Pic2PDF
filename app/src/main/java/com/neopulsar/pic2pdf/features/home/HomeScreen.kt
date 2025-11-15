package com.neopulsar.pic2pdf.features.home

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val isPro by viewModel.isProUser.collectAsState()
    val credits by viewModel.creditBalance.collectAsState() // Collect credits
    val context = LocalContext.current

    Scaffold(
        topBar = {
            HomeTopBar(
                isPro = isPro,
                onProClicked = { navController.navigate(Screen.GoPro.route) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                CreditsBar(
                    currentCredits = credits, // Pass dynamic credits
                    onGetMoreClicked = { navController.navigate(Screen.CreditsNav.route) }
                )
                Spacer(modifier = Modifier.height(32.dp))
                CreateNewPdfButton(onClick = { navController.navigate(Screen.ImageImport.route) })
                Spacer(modifier = Modifier.height(32.dp))
                RecentFilesSection(
                    recentPdfs = state.recentPdfs,
                    onPdfClicked = { pdfItem ->
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(pdfItem.uriString.toUri(), "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(openIntent, "Open PDF with..."))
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            imageVector = Icons.Default.PictureAsPdf,
            contentDescription = "App Logo",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = "Pic2PDF",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (isPro) {
            Text("✨", modifier = Modifier.size(32.dp))
        } else {
            Button(
                onClick = onProClicked,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text("Pro ✨", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CreditsBar(currentCredits: Int, onGetMoreClicked: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Credits: $currentCredits/$DEFAULT_DAILY_CREDITS",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        VerticalDivider()
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onGetMoreClicked)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Get more",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("➕", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CreateNewPdfButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp),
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
            Text("Create New PDF", style = MaterialTheme.typography.titleMedium)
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
            text = "Recent Files",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        if (recentPdfs.isEmpty()) {
            // Optional: Empty state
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
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column {
            // --- NEW IMAGE THUMBNAIL IMPLEMENTATION ---
            Image(
                painter = rememberAsyncImagePainter(
                    model = item.thumbnailPath ?: R.drawable.ic_launcher_background
                ),
                contentDescription = "Thumbnail for ${item.name}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f),
                contentScale = ContentScale.Crop
            )
            // --- END OF UPDATE ---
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