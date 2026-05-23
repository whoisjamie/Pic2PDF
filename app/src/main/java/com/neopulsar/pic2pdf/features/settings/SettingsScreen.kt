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
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
        val currentLanguage by viewModel.currentLanguage.collectAsState()
        val snackbarHostState = remember { SnackbarHostState() }
        val restoreMessage = stringResource(R.string.msg_restore_initiated)

        LaunchedEffect(state.showRestoreMessage) {
            if (state.showRestoreMessage) {
                snackbarHostState.showSnackbar(restoreMessage)
                viewModel.onRestoreMessageDismissed()
            }
        }

        if (state.showClearDataDialog) {
                AlertDialog(
                        onDismissRequest = viewModel::onClearDataDismissed,
                        title = { Text(stringResource(R.string.dialog_title_clear_data)) },
                        text = { Text(stringResource(R.string.dialog_msg_clear_data)) },
                        confirmButton = {
                                Button(
                                        onClick = viewModel::onClearDataConfirmed,
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor =
                                                                MaterialTheme.colorScheme.error
                                                )
                                ) { Text(stringResource(R.string.btn_clear_data)) }
                        },
                        dismissButton = {
                                TextButton(onClick = viewModel::onClearDataDismissed) {
                                        Text(stringResource(R.string.btn_cancel))
                                }
                        }
                )
        }

        Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                        CenterAlignedTopAppBar(
                                title = {
                                        Text(
                                                stringResource(R.string.screen_title_settings),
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
                                                                stringResource(
                                                                        id =
                                                                                R.string
                                                                                        .cd_navigate_back
                                                                )
                                                )
                                        }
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
                                Modifier.padding(paddingValues)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // Theme Section
                        SettingsSection(title = stringResource(R.string.section_appearance)) {
                                ThemeSelector(
                                        selectedTheme = currentTheme,
                                        onThemeSelected = viewModel::onThemeChanged
                                )
                                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                                LanguageSelector(
                                        selectedLanguage = currentLanguage,
                                        onLanguageSelected = viewModel::onLanguageChanged
                                )
                        }

                        // Support Section
                        SettingsSection(title = stringResource(R.string.section_support)) {
                                SettingsItem(
                                        text = stringResource(R.string.action_upgrade_to_pro),
                                        icon = Icons.Default.WorkspacePremium,
                                        iconTint = AppSecondary,
                                        onClick = { navController.navigate(Screen.GoPro.route) }
                                )
                                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                                SettingsItem(
                                        text = stringResource(R.string.action_restore_purchases),
                                        icon = Icons.Default.Restore,
                                        onClick = viewModel::onRestorePurchases,
                                        trailingIcon = null
                                )
                        }

                        // About Section
                        SettingsSection(title = stringResource(R.string.section_about)) {
                                SettingsItem(
                                        text = stringResource(R.string.action_help_feedback),
                                        icon = Icons.AutoMirrored.Filled.Help,
                                        onClick = { navController.navigate(Screen.Help.route) }
                                )
                                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                                SettingsItem(
                                        text = stringResource(R.string.action_privacy_policy),
                                        icon = Icons.Default.PrivacyTip,
                                        onClick = viewModel::onPrivacyPolicyClicked
                                )
                                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                                SettingsItem(
                                        text = stringResource(R.string.action_rate_us),
                                        icon = Icons.Default.StarRate,
                                        onClick = viewModel::onRateUsClicked,
                                        trailingIcon = Icons.AutoMirrored.Filled.OpenInNew
                                )
                        }

                        // Storage Section
                        SettingsSection(title = stringResource(R.string.section_storage)) {
                                SettingsItem(
                                        text = stringResource(R.string.action_clear_cache_history),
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
                                        text =
                                                stringResource(R.string.app_name) +
                                                        " v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                        text = stringResource(R.string.made_with_love),
                                        style = MaterialTheme.typography.bodySmall,
                                        color =
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                        alpha = 0.7f
                                                )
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
                                        containerColor =
                                                MaterialTheme.colorScheme.surfaceContainerLow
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
                        title = stringResource(R.string.theme_system),
                        icon = Icons.Default.SettingsBrightness,
                        selected = selectedTheme == Theme.SYSTEM,
                        onClick = { onThemeSelected(Theme.SYSTEM) }
                )
                ThemeOption(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.theme_light),
                        icon = Icons.Default.LightMode,
                        selected = selectedTheme == Theme.LIGHT,
                        onClick = { onThemeSelected(Theme.LIGHT) }
                )
                ThemeOption(
                        modifier = Modifier.weight(1f),
                        title = stringResource(R.string.theme_dark),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelector(selectedLanguage: String, onLanguageSelected: (String) -> Unit) {
        var expanded by
                androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

        val languages =
                listOf(
                        "" to stringResource(R.string.lang_system),
                        "en" to stringResource(R.string.lang_english),
                        "uz" to stringResource(R.string.lang_uzbek)
                )

        val currentSelectionDisplay =
                languages.find { it.first == selectedLanguage }?.second
                        ?: stringResource(R.string.lang_system)

        Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
                Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                        text = stringResource(R.string.label_language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                )
                Box {
                        Text(
                                text = currentSelectionDisplay,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                languages.forEach { (languageCode, displayName) ->
                                        DropdownMenuItem(
                                                text = {
                                                        Text(
                                                                text = displayName,
                                                                fontWeight =
                                                                        if (languageCode ==
                                                                                        selectedLanguage
                                                                        )
                                                                                FontWeight.Bold
                                                                        else FontWeight.Normal,
                                                                color =
                                                                        if (languageCode ==
                                                                                        selectedLanguage
                                                                        )
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .primary
                                                                        else
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .onSurface
                                                        )
                                                },
                                                onClick = {
                                                        onLanguageSelected(languageCode)
                                                        expanded = false
                                                }
                                        )
                                }
                        }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                        Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
        }
}
