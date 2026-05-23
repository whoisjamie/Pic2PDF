package com.neopulsar.pic2pdf.features.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.ui.theme.AppPrimary
import com.neopulsar.pic2pdf.ui.theme.AppPrimaryLight
import kotlinx.coroutines.launch

private data class OnboardingPage(
        val titleRes: Int,
        val descRes: Int,
        val icon: ImageVector,
        val iconTint: Color
)

private val pages = listOf(
        OnboardingPage(R.string.onboarding_page1_title, R.string.onboarding_page1_desc, Icons.Default.PictureAsPdf, AppPrimary),
        OnboardingPage(R.string.onboarding_page2_title, R.string.onboarding_page2_desc, Icons.Default.Edit, AppPrimary),
        OnboardingPage(R.string.onboarding_page3_title, R.string.onboarding_page3_desc, Icons.Default.AutoAwesome, AppPrimaryLight)
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .background(
                            Brush.verticalGradient(
                                    colors = listOf(
                                            MaterialTheme.colorScheme.background,
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                            )
                    )
    ) {
        TextButton(
                onClick = onComplete,
                modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
        ) {
            Text(
                    stringResource(R.string.onboarding_btn_skip),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalPager(
                state = pagerState,
                modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 160.dp)
        ) { pageIndex ->
            OnboardingPageContent(page = pages[pageIndex])
        }

        Column(
                modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 48.dp, start = 32.dp, end = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            PageIndicator(pageCount = pages.size, currentPage = pagerState.currentPage)

            Button(
                    onClick = {
                        if (isLastPage) {
                            onComplete()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary)
            ) {
                Text(
                        text = if (isLastPage) stringResource(R.string.onboarding_btn_get_started) else stringResource(R.string.onboarding_btn_next),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    Column(
            modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
    ) {
        Box(
                modifier = Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(40.dp))
                        .background(page.iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
        ) {
            Icon(
                    imageVector = page.icon,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = page.iconTint
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Text(
                text = stringResource(page.titleRes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
                text = stringResource(page.descRes),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int) {
    Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 8.dp,
                    animationSpec = tween(300),
                    label = "indicator_width"
            )
            Box(
                    modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (isSelected) AppPrimary else MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}
