package com.neopulsar.pic2pdf.features.credits

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.data.repository.DEFAULT_DAILY_CREDITS
import com.neopulsar.pic2pdf.ui.navigation.Screen
import com.neopulsar.pic2pdf.ui.theme.AppPrimary
import com.neopulsar.pic2pdf.ui.theme.AppSecondary
import com.neopulsar.pic2pdf.ui.theme.BackgroundDark
import com.neopulsar.pic2pdf.ui.theme.CardDark
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditsScreen(navController: NavController, viewModel: CreditsViewModel = koinViewModel()) {
        val state by viewModel.state.collectAsState()
        val activity = LocalActivity.current

        Scaffold(
                topBar = {
                        CenterAlignedTopAppBar(
                                title = {
                                        Text(
                                                stringResource(R.string.screen_title_credits_pro),
                                                style =
                                                        MaterialTheme.typography.titleMedium.copy(
                                                                fontWeight = FontWeight.Bold
                                                        )
                                        )
                                },
                                colors =
                                        TopAppBarDefaults.topAppBarColors(
                                                containerColor =
                                                        MaterialTheme.colorScheme.background
                                        )
                        )
                }
        ) { paddingValues ->
                Column(
                        modifier =
                                Modifier.fillMaxSize()
                                        .padding(paddingValues)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                        DailyCreditsCard(currentCredits = state.currentCredits, resetCountdown = state.resetCountdown)

                        WatchAdCard(onClick = { activity?.let { viewModel.onWatchAdClicked(it) } })

                        UnlockProCard(onClick = { navController.navigate(Screen.GoPro.route) })

                        // Temporary Placeholder for History
                        Spacer(modifier = Modifier.height(16.dp))
                }
        }
}

@Composable
private fun DailyCreditsCard(currentCredits: Int, resetCountdown: String) {
        val progressFraction = currentCredits.toFloat() / DEFAULT_DAILY_CREDITS
        val animatedProgress by
                animateFloatAsState(
                        targetValue = progressFraction,
                        animationSpec = tween(1000),
                        label = "CreditsProgress"
                )

        Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors =
                        CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                elevation = CardDefaults.cardElevation(2.dp)
        ) {
                Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                ) {
                        Text(
                                stringResource(R.string.title_daily_credits),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                                // Background Track
                                CircularProgressIndicator(
                                        progress = { 1f },
                                        modifier = Modifier.fillMaxSize(),
                                        strokeWidth = 12.dp,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                )
                                // Active Progress
                                CircularProgressIndicator(
                                        progress = { animatedProgress },
                                        modifier = Modifier.fillMaxSize(),
                                        strokeWidth = 12.dp,
                                        color = AppPrimary,
                                        strokeCap = StrokeCap.Round
                                )

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                                text = "$currentCredits",
                                                style = MaterialTheme.typography.displayLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = AppPrimary
                                        )
                                        Text(
                                                text = "/$DEFAULT_DAILY_CREDITS",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                }
                        }
                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                                modifier =
                                        Modifier.background(
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                        RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                                Icon(
                                        Icons.Default.History,
                                        contentDescription =
                                                stringResource(R.string.cd_reset_timer),
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                        text =
                                                stringResource(
                                                        R.string.msg_resets_in,
                                                        resetCountdown
                                                ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        }
                }
        }
}

@Composable
private fun WatchAdCard(onClick: () -> Unit) {
        Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors =
                        ButtonDefaults.buttonColors(
                                containerColor = AppPrimary, // Use AppPrimary for main action
                                contentColor = Color.White
                        ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                                Icons.Default.SmartDisplay,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                                Text(
                                        stringResource(R.string.btn_watch_ad),
                                        style =
                                                MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold
                                                )
                                )
                                Text(
                                        stringResource(R.string.msg_video_ads_require_internet),
                                        style =
                                                MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Normal
                                                ),
                                        color = Color.White.copy(alpha = 0.8f)
                                )
                        }
                }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnlockProCard(onClick: () -> Unit) {
        val proGradient =
                Brush.linearGradient(colors = listOf(CardDark, BackgroundDark))

        Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                onClick = onClick,
                elevation = CardDefaults.cardElevation(4.dp)
        ) {
                Box(modifier = Modifier.background(proGradient)) {
                        Column(modifier = Modifier.padding(24.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                                Icons.Default.WorkspacePremium,
                                                contentDescription = null,
                                                tint = AppSecondary, // Amber
                                                modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                                stringResource(R.string.label_pic2pdf_pro),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AppSecondary,
                                                fontWeight = FontWeight.Bold
                                        )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                        stringResource(R.string.title_unlock_unlimited),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ProFeatureRow(
                                                stringResource(
                                                        R.string.feature_unlimited_conversions
                                                )
                                        )
                                        ProFeatureRow(stringResource(R.string.feature_no_watermark))
                                        ProFeatureRow(
                                                stringResource(R.string.feature_highest_quality)
                                        )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                Button(
                                        onClick = onClick,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor = AppSecondary,
                                                        contentColor = Color.Black
                                                )
                                ) {
                                        Text(
                                                stringResource(R.string.btn_upgrade_now),
                                                fontWeight = FontWeight.Bold
                                        )
                                }
                        }
                }
        }
}

@Composable
fun ProFeatureRow(text: String) {
        Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                        modifier =
                                Modifier.size(20.dp)
                                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                        .padding(2.dp),
                        contentAlignment = Alignment.Center
                ) {
                        Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = AppSecondary,
                                modifier = Modifier.size(12.dp)
                        )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                )
        }
}
