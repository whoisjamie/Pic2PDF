package com.neopulsar.pic2pdf.features.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.neopulsar.pic2pdf.BuildConfig
import com.neopulsar.pic2pdf.R
import com.neopulsar.pic2pdf.core.model.Theme
import com.neopulsar.pic2pdf.ui.navigation.Screen
import com.neopulsar.pic2pdf.ui.theme.AppPrimary
import com.neopulsar.pic2pdf.ui.theme.AppSecondary
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    val currentTheme by viewModel.currentTheme.collectAsState()

    if (state.showClearDataDialog) {
        AlertDialog(
                onDismissRequest = viewModel::onClearDataDismissed,
                title = { Text("Are you sure?") },
                text = {
                    Text(
                            "This will permanently delete app cache and conversion history. Your saved PDFs will not be affected."
                    )
                },
                confirmButton = {
                    Button(
                            onClick = viewModel::onClearDataConfirmed,
                            colors =
                                    ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error
                                    )
                    ) { Text("Clear Data") }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::onClearDataDismissed) { Text("Cancel") }
                }
        )
    }

    Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                        title = {
                            Text(
                                    "Settings",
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
                                                stringResource(id = R.string.cd_navigate_back)
                                )
                            }
                        },
                        colors =
                                TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background
                                )
                )
            }
    ) { paddingValues ->
        Column(
                modifier =
                        Modifier.padding(paddingValues)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Theme Section
            SettingsSection(title = "Appearance") {
                ThemeSelector(
                        selectedTheme = currentTheme,
                        onThemeSelected = viewModel::onThemeChanged
                )
            }

            // Support Section
            SettingsSection(title = "Support") {
                SettingsItem(
                        text = "Upgrade to Pro",
                        icon = Icons.Default.WorkspacePremium,
                        iconTint = AppSecondary,
                        onClick = { navController.navigate(Screen.GoPro.route) }
                )
            }

            // About Section
            SettingsSection(title = "About") {
                SettingsItem(
                        text = "Help & Feedback",
                        icon = Icons.AutoMirrored.Filled.Help,
                        onClick = { navController.navigate(Screen.Help.route) }
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsItem(
                        text = "Privacy Policy",
                        icon = Icons.Default.PrivacyTip,
                        onClick = viewModel::onPrivacyPolicyClicked
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                SettingsItem(
                        text = "Rate Us",
                        icon = Icons.Default.StarRate,
                        onClick = viewModel::onRateUsClicked,
                        trailingIcon = Icons.AutoMirrored.Filled.OpenInNew
                )
            }

            // Storage Section
            SettingsSection(title = "Storage") {
                SettingsItem(
                        text = "Clear Cache & History",
                        icon = Icons.Default.DeleteForever,
                        iconTint = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        onClick = viewModel::onClearDataClicked,
                        trailingIcon = null
                )
            }

            // Footer
            Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                        text = "Pic2PDF v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                        text = "Made with ❤️",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors =
                        CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
        ) { Column(content = content) }
    }
}

@Composable
fun SettingsItem(
        text: String,
        icon: ImageVector,
        onClick: () -> Unit,
        trailingIcon: ImageVector? = Icons.AutoMirrored.Filled.ArrowForwardIos,
        iconTint: Color = MaterialTheme.colorScheme.primary,
        textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                modifier = Modifier.weight(1f)
        )
        if (trailingIcon != null) {
            Icon(
                    trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun ThemeSelector(selectedTheme: Theme, onThemeSelected: (Theme) -> Unit) {
    Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeOption(
                modifier = Modifier.weight(1f),
                title = "System",
                icon = Icons.Default.SettingsBrightness,
                selected = selectedTheme == Theme.SYSTEM,
                onClick = { onThemeSelected(Theme.SYSTEM) }
        )
        ThemeOption(
                modifier = Modifier.weight(1f),
                title = "Light",
                icon = Icons.Default.LightMode,
                selected = selectedTheme == Theme.LIGHT,
                onClick = { onThemeSelected(Theme.LIGHT) }
        )
        ThemeOption(
                modifier = Modifier.weight(1f),
                title = "Dark",
                icon = Icons.Default.DarkMode,
                selected = selectedTheme == Theme.DARK,
                onClick = { onThemeSelected(Theme.DARK) }
        )
    }
}

@Composable
private fun ThemeOption(
        modifier: Modifier = Modifier,
        title: String,
        icon: ImageVector,
        selected: Boolean,
        onClick: () -> Unit
) {
    val borderColor by
            animateColorAsState(
                    targetValue = if (selected) AppPrimary else Color.Transparent,
                    label = "BorderColor"
            )
    val backgroundColor by
            animateColorAsState(
                    targetValue =
                            if (selected) AppPrimary.copy(alpha = 0.1f)
                            else MaterialTheme.colorScheme.surface,
                    label = "BackgroundColor"
            )
    val contentColor by
            animateColorAsState(
                    targetValue =
                            if (selected) AppPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "ContentColor"
            )

    Column(
            modifier =
                    modifier.clip(RoundedCornerShape(12.dp))
                            .background(backgroundColor)
                            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable(onClick = onClick)
                            .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
    ) {
        Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
