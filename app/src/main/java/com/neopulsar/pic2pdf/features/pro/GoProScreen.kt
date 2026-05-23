package com.neopulsar.pic2pdf.features.pro

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.R
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoProScreen(navController: NavController, viewModel: GoProViewModel = koinViewModel()) {
    val productDetails by viewModel.proProductDetails.collectAsState()
    val isPro by viewModel.isProUser.collectAsState()
    LocalContext.current.let { context ->
        val activity = context as Activity
        val snackbarHostState = remember { SnackbarHostState() }
        val wasAlreadyPro = remember { mutableStateOf(isPro) }
        val successMessage = stringResource(R.string.msg_pro_purchase_success)

        LaunchedEffect(isPro) {
            if (isPro && !wasAlreadyPro.value) {
                snackbarHostState.showSnackbar(successMessage)
            }
            wasAlreadyPro.value = isPro
        }

        Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                            title = { Text(stringResource(R.string.screen_title_pro)) },
                            navigationIcon = {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription =
                                                    stringResource(R.string.cd_navigate_back)
                                    )
                                }
                            }
                    )
                },
                bottomBar = {
                    // The purchase button is in the bottom bar for prominence.
                    val price = productDetails?.oneTimePurchaseOfferDetails?.formattedPrice
                    val buttonText =
                            if (price != null) stringResource(R.string.btn_upgrade_for, price)
                            else stringResource(R.string.status_loading)

                    Button(
                            onClick = { viewModel.onPurchaseClicked(activity) },
                            // Disable the button if the user is already Pro, or if details are
                            // still loading.
                            enabled = !isPro && productDetails != null,
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                    ) {
                        if (isPro) {
                            Text(
                                    stringResource(R.string.msg_already_pro),
                                    style = MaterialTheme.typography.titleMedium
                            )
                        } else {
                            Text(buttonText, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
        ) { paddingValues ->
            Column(
                    modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
            ) {
                Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = stringResource(R.string.cd_premium),
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                        text = stringResource(R.string.title_unlock_pro),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                        text = stringResource(R.string.msg_support_app),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(32.dp))

                // List of pro features
                FeatureRow(text = stringResource(R.string.feature_unlimited_conversions))
                FeatureRow(text = stringResource(R.string.feature_remove_watermarks))
                FeatureRow(text = stringResource(R.string.feature_higher_quality))
                FeatureRow(text = stringResource(R.string.feature_pdf_password))
                FeatureRow(text = stringResource(R.string.feature_auto_enhance))
                FeatureRow(text = stringResource(R.string.feature_custom_watermark))
                FeatureRow(text = stringResource(R.string.feature_pdf_merge))
                FeatureRow(text = stringResource(R.string.feature_scanner_filters))
            }
        }
    }
}

@Composable
fun FeatureRow(text: String) {
    Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}
