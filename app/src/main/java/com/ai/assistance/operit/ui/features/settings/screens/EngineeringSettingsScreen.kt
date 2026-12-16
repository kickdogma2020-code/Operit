package com.ai.assistance.operit.ui.features.settings.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ai.assistance.operit.R
import com.ai.assistance.operit.core.tools.defaultTool.standard.CookiePrivacyManager
import com.ai.assistance.operit.data.preferences.GitHubAuthPreferences
import com.ai.assistance.operit.ui.features.github.GitHubLoginDialog
import com.ai.assistance.operit.ui.theme.LocalThemePreferenceSnapshot
import kotlinx.coroutines.launch

@Composable
fun EngineeringSettingsScreen(
    navigateToUserPreferences: () -> Unit,
    navigateToGitHubAccount: () -> Unit,
    navigateToToolPermissions: () -> Unit,
    navigateToModelConfig: () -> Unit,
    navigateToThemeSettings: () -> Unit,
    navigateToGlobalDisplaySettings: () -> Unit,
    navigateToModelPrompts: () -> Unit,
    navigateToFunctionalConfig: () -> Unit,
    navigateToChatHistorySettings: () -> Unit,
    navigateToChatBackupSettings: () -> Unit,
    navigateToLanguageSettings: () -> Unit,
    navigateToSpeechServicesSettings: () -> Unit,
    navigateToExternalHttpChatSettings: () -> Unit,
    navigateToPersonaCardGeneration: () -> Unit,
    navigateToWaifuModeSettings: () -> Unit,
    navigateToTokenUsageStatistics: () -> Unit,
    navigateToPerformanceMonitor: () -> Unit,
    navigateToContextSummarySettings: () -> Unit,
    navigateToLayoutAdjustmentSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val githubAuth = remember { GitHubAuthPreferences.getInstance(context) }
    val isGitHubLoggedIn by githubAuth.isLoggedInFlow.collectAsState(initial = false)
    val gitHubUser by githubAuth.userInfoFlow.collectAsState(initial = null)
    var showGitHubLogin by remember { mutableStateOf(false) }
    var showClearCookieConfirm by remember { mutableStateOf(false) }

    val hasBackgroundImage = LocalThemePreferenceSnapshot.current.useBackgroundImage
    val cardContainerColor = Color(0xCC11192B)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF070C18), Color(0xFF0C1426), Color(0xFF070C18))))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.ava_engineering_settings_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.ava_engineering_settings_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        EngineeringGroupCard(
            title = stringResource(R.string.settings_group_ai_models),
            containerColor = cardContainerColor
        ) {
            EngineeringRow(
                icon = Icons.Default.Api,
                title = stringResource(R.string.model_config),
                subtitle = stringResource(R.string.model_config_desc),
                onClick = navigateToModelConfig
            )
            EngineeringRow(
                icon = Icons.Default.Psychology,
                title = stringResource(R.string.model_prompts),
                subtitle = stringResource(R.string.model_prompts_desc),
                onClick = navigateToModelPrompts
            )
            EngineeringRow(
                icon = Icons.Default.Functions,
                title = stringResource(R.string.functional_config),
                subtitle = stringResource(R.string.functional_config_desc),
                onClick = navigateToFunctionalConfig
            )
            EngineeringRow(
                icon = Icons.Default.Compress,
                title = stringResource(R.string.context_summary_settings),
                subtitle = stringResource(R.string.context_summary_settings_desc),
                onClick = navigateToContextSummarySettings
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        EngineeringGroupCard(
            title = stringResource(R.string.settings_group_appearance_personalization),
            containerColor = cardContainerColor
        ) {
            EngineeringRow(
                icon = Icons.Default.Palette,
                title = stringResource(R.string.theme_settings),
                subtitle = stringResource(R.string.theme_settings_desc),
                onClick = navigateToThemeSettings
            )
            EngineeringRow(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.global_display_settings),
                subtitle = stringResource(R.string.global_display_settings_desc),
                onClick = navigateToGlobalDisplaySettings
            )
            EngineeringRow(
                icon = Icons.Default.AccountTree,
                title = stringResource(R.string.layout_adjustment_settings),
                subtitle = stringResource(R.string.layout_adjustment_settings_desc),
                onClick = navigateToLayoutAdjustmentSettings
            )
            EngineeringRow(
                icon = Icons.Default.Person,
                title = stringResource(R.string.user_preferences),
                subtitle = stringResource(R.string.user_preferences_desc),
                onClick = navigateToUserPreferences
            )
            EngineeringRow(
                icon = Icons.Default.Face,
                title = stringResource(R.string.persona_card_generation),
                subtitle = stringResource(R.string.persona_card_generation_desc),
                onClick = navigateToPersonaCardGeneration
            )
            EngineeringRow(
                icon = Icons.Default.Favorite,
                title = stringResource(R.string.waifu_mode_settings),
                subtitle = stringResource(R.string.waifu_mode_settings_desc),
                onClick = navigateToWaifuModeSettings
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        EngineeringGroupCard(
            title = stringResource(R.string.settings_group_data_security),
            containerColor = cardContainerColor
        ) {
            EngineeringRow(
                icon = Icons.Default.Security,
                title = stringResource(R.string.tool_permissions),
                subtitle = stringResource(R.string.tool_permissions_desc),
                onClick = navigateToToolPermissions
            )
            EngineeringRow(
                icon = Icons.Default.History,
                title = stringResource(R.string.chat_history_settings),
                subtitle = stringResource(R.string.chat_history_settings_desc),
                onClick = navigateToChatHistorySettings
            )
            EngineeringRow(
                icon = Icons.Default.Backup,
                title = stringResource(R.string.chat_backup_settings),
                subtitle = stringResource(R.string.chat_backup_settings_desc),
                onClick = navigateToChatBackupSettings
            )
            EngineeringRow(
                icon = Icons.Default.DeleteSweep,
                title = stringResource(R.string.clear_webview_cookies),
                subtitle = stringResource(R.string.clear_webview_cookies_desc),
                onClick = { showClearCookieConfirm = true }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        EngineeringGroupCard(
            title = stringResource(R.string.settings_group_system_diagnostics),
            containerColor = cardContainerColor
        ) {
            EngineeringRow(
                icon = Icons.Default.Settings,
                title = stringResource(R.string.speech_services_settings),
                subtitle = stringResource(R.string.speech_services_settings_desc),
                onClick = navigateToSpeechServicesSettings
            )
            EngineeringRow(
                icon = Icons.Default.Language,
                title = stringResource(R.string.language_settings),
                subtitle = stringResource(R.string.language_settings_desc),
                onClick = navigateToLanguageSettings
            )
            EngineeringRow(
                icon = Icons.Default.Code,
                title = stringResource(R.string.external_http_chat_settings),
                subtitle = stringResource(R.string.external_http_chat_settings_desc),
                onClick = navigateToExternalHttpChatSettings
            )
            EngineeringRow(
                icon = Icons.Default.Analytics,
                title = stringResource(R.string.settings_token_usage_stats),
                subtitle = stringResource(R.string.settings_token_usage_stats_desc),
                onClick = navigateToTokenUsageStatistics
            )
            EngineeringRow(
                icon = Icons.Default.Speed,
                title = stringResource(R.string.performance_monitor),
                subtitle = stringResource(R.string.performance_monitor_desc),
                onClick = navigateToPerformanceMonitor
            )
            EngineeringRow(
                icon = Icons.Default.Code,
                title = stringResource(R.string.github_account),
                subtitle =
                    if (isGitHubLoggedIn) {
                        gitHubUser?.login ?: stringResource(R.string.github_logged_in)
                    } else {
                        stringResource(R.string.github_not_logged_in)
                    },
                onClick = {
                    if (isGitHubLoggedIn) {
                        navigateToGitHubAccount()
                    } else {
                        showGitHubLogin = true
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showGitHubLogin) {
        GitHubLoginDialog(
            onDismissRequest = { showGitHubLogin = false },
            onLoginSuccess = { showGitHubLogin = false }
        )
    }

    if (showClearCookieConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCookieConfirm = false },
            title = { Text(stringResource(R.string.clear_webview_cookies_confirm_title)) },
            text = { Text(stringResource(R.string.clear_webview_cookies_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCookieConfirm = false
                        scope.launch {
                            CookiePrivacyManager.clearAllCookies(context)
                            Toast.makeText(
                                context,
                                context.getString(R.string.clear_webview_cookies_success),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCookieConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun EngineeringGroupCard(
    title: String,
    containerColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color(0x66F6C270), Color(0x664EE2EC))))
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            content()
        }
    }
}

@Composable
private fun EngineeringRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
