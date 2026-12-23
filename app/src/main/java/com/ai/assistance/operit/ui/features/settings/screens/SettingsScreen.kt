package com.ai.assistance.operit.ui.features.settings.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ai.assistance.operit.R
import com.ai.assistance.operit.data.model.ApiProviderType
import com.ai.assistance.operit.data.model.FunctionType
import com.ai.assistance.operit.data.preferences.FunctionalConfigManager
import com.ai.assistance.operit.data.preferences.ModelConfigManager
import com.ai.assistance.operit.data.preferences.ApiPreferences
import com.ai.assistance.operit.data.preferences.SpeechServicesPreferences
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.AvaAccessibilityService
import com.ai.assistance.operit.data.repository.WorkflowRepository
import com.ai.assistance.operit.data.db.AppDatabase
import com.ai.assistance.operit.data.model.AvaLearningRuleEntity
import com.ai.assistance.operit.core.tools.agent.AvaAutopilotStateHolder
import com.ai.assistance.operit.core.tools.agent.AvaLearningMemoryManager
import com.ai.assistance.operit.core.tools.agent.AvaMacroRecorder
import com.ai.assistance.operit.core.tools.agent.AvaMacroRunner
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChipDefaults
import com.ai.assistance.operit.macroexplorer.AvaFastChatPrefs
import com.ai.assistance.operit.macroexplorer.AvaMemoryItem
import com.ai.assistance.operit.macroexplorer.AvaPersonality
import com.ai.assistance.operit.macroexplorer.AvaResponseMode
import com.ai.assistance.operit.macroexplorer.MacroExplorerDialog
import com.ai.assistance.operit.macroexplorer.MacroExplorerStore
import com.ai.assistance.operit.macroexplorer.MacroOverlayController
import com.ai.assistance.operit.macroexplorer.MacroStepRunner
import com.ai.assistance.operit.macroexplorer.SavedMacroRecord
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayArrow
import com.ai.assistance.operit.ui.theme.LocalThemePreferenceSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val SettingsScreenScrollPosition = mutableStateOf(0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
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
    navigateToLayoutAdjustmentSettings: () -> Unit,
    navigateToWorkflow: () -> Unit = {},
    navigateToEngineeringSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState(SettingsScreenScrollPosition.value)

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value }.collect { position ->
            SettingsScreenScrollPosition.value = position
        }
    }

    val hasBackgroundImage = LocalThemePreferenceSnapshot.current.useBackgroundImage
    val cardContainerColor = Color(0xCC11192B)

    // Managers for the 4 core cards
    val functionalConfigManager = remember { FunctionalConfigManager(context) }
    val modelConfigManager = remember { ModelConfigManager(context) }
    val apiPrefs = remember { ApiPreferences.getInstance(context) }
    val speechPrefs = remember { SpeechServicesPreferences(context) }
    val workflowRepo = remember { WorkflowRepository(context) }

    var activeConfigId by remember { mutableStateOf(FunctionalConfigManager.DEFAULT_CONFIG_ID) }
    var proxyUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("") }
    var providerType by remember { mutableStateOf(ApiProviderType.OPENAI_GENERIC) }
    var showApiKey by remember { mutableStateOf(false) }
    var brainExpanded by remember { mutableStateOf(false) }
    var showMacroExplorerDialog by remember { mutableStateOf(false) }

    var workflowCount by remember { mutableIntStateOf(0) }
    val macroDao = remember { AppDatabase.getDatabase(context).avaMacroDao() }
    val recordedMacros by macroDao.getAllMacros().collectAsState(initial = emptyList())
    val autopilotState by AvaAutopilotStateHolder.state.collectAsState()
    var correctionRules by remember { mutableStateOf<List<AvaLearningRuleEntity>>(emptyList()) }
    var correctionMemoryExpanded by remember { mutableStateOf(true) }
    var memoryTabIndex by remember { mutableIntStateOf(0) }

    val ttsType by speechPrefs.ttsServiceTypeFlow.collectAsState(initial = SpeechServicesPreferences.DEFAULT_TTS_SERVICE_TYPE)
    val sttType by speechPrefs.sttServiceTypeFlow.collectAsState(initial = SpeechServicesPreferences.DEFAULT_STT_SERVICE_TYPE)
    val autoReadEnabled by apiPrefs.enableAutoReadFlow.collectAsState(initial = ApiPreferences.DEFAULT_ENABLE_AUTO_READ)
    val fastResponseEnabled by AvaFastChatPrefs.fastResponseEnabled.collectAsState()
    val continueConversationEnabled by AvaFastChatPrefs.continueConversationEnabled.collectAsState()
    val selectedPersonality by AvaFastChatPrefs.personality.collectAsState()
    val selectedResponseMode by AvaFastChatPrefs.responseMode.collectAsState()
    val leaveHomeMacroId by AvaFastChatPrefs.leaveHomeMacroId.collectAsState()
    val arriveHomeMacroId by AvaFastChatPrefs.arriveHomeMacroId.collectAsState()
    val memoryFacts by AvaFastChatPrefs.facts.collectAsState()
    val deferredNotes by AvaFastChatPrefs.deferredNotes.collectAsState()
    val weatherCityPref by AvaFastChatPrefs.weatherCity.collectAsState()
    val quietHoursEnabled by AvaFastChatPrefs.quietHoursEnabled.collectAsState()
    var weatherCityDraft by remember(weatherCityPref) { mutableStateOf(weatherCityPref) }
    val explorerMacros by MacroExplorerStore.macros.collectAsState()
    val approvedExplorerMacros = remember(explorerMacros) { explorerMacros.filterNot { it.isDraft } }
    var leaveMacroMenuExpanded by remember { mutableStateOf(false) }
    var homeMacroMenuExpanded by remember { mutableStateOf(false) }

    // Live permissions state
    var accessibilityEnabled by remember { mutableStateOf(false) }
    var overlayEnabled by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context))
    }
    var micEnabled by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            micEnabled = granted
        }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    accessibilityEnabled =
                        runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false) ||
                            runCatching { UIHierarchyManager.isAccessibilityServiceEnabled(context) }.getOrDefault(false) ||
                            isAvaAccessibilityInSecureSettings(context)
                    correctionRules = AvaLearningMemoryManager.getRules(context)
                }
                overlayEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
                micEnabled =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        AvaFastChatPrefs.ensureLoaded(context)
        MacroExplorerStore.ensureLoaded(context)
        accessibilityEnabled =
            runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false) ||
                runCatching { UIHierarchyManager.isAccessibilityServiceEnabled(context) }.getOrDefault(false) ||
                isAvaAccessibilityInSecureSettings(context)
        val cfgId = functionalConfigManager.getConfigIdForFunction(FunctionType.CHAT)
        activeConfigId = cfgId
        modelConfigManager.getModelConfig(cfgId)?.let { cfg ->
            proxyUrl = cfg.apiEndpoint
            apiKey = cfg.apiKey
            modelName = cfg.modelName
            providerType = cfg.apiProviderType
        }
        workflowCount = workflowRepo.getAllWorkflows().getOrNull()?.size ?: 0
        correctionRules = AvaLearningMemoryManager.getRules(context)
    }

    val avaDarkScheme = remember {
        darkColorScheme(
            primary = Color(0xFFF6C270),
            onPrimary = Color(0xFF070C18),
            secondary = Color(0xFF4EE2EC),
            onSecondary = Color(0xFF070C18),
            background = Color(0xFF070C18),
            onBackground = Color(0xFFF5F7FA),
            surface = Color(0xFF10192B),
            onSurface = Color(0xFFF5F7FA),
            surfaceVariant = Color(0xFF16243B),
            onSurfaceVariant = Color(0xFFB6C2D9),
            outline = Color(0xFF334766),
            outlineVariant = Color(0xFF25344E)
        )
    }

    MaterialTheme(colorScheme = avaDarkScheme) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF070C18), Color(0xFF0C1426), Color(0xFF070C18))))
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = "AVA",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5F7FA)
            )
            Text(
                text = stringResource(R.string.ava_settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Мозг (API)
        AvaCoreCard(
            icon = Icons.Default.Psychology,
            title = stringResource(R.string.ava_card_brain_title),
            subtitle =
                if (modelName.isNotBlank()) {
                    val modeTag = if (fastResponseEnabled) " • Быстрый" else " • Глубокий"
                    "$modelName • ${providerType.name}$modeTag"
                } else {
                    stringResource(R.string.ava_card_brain_desc)
                },
            containerColor = cardContainerColor,
            trailing = {
                IconButton(onClick = { brainExpanded = !brainExpanded }) {
                    Icon(
                        imageVector = if (brainExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Color(0xFFB6C2D9)
                    )
                }
            },
            onHeaderClick = { brainExpanded = !brainExpanded }
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Быстрый ответ (без долгих размышлений)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF5F7FA),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Отключает thinking/reasoning и тяжёлые инструменты в обычном чате",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB6C2D9)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = fastResponseEnabled,
                    onCheckedChange = { enabled ->
                        AvaFastChatPrefs.setFastResponseEnabled(context, enabled)
                    }
                )
            }
            AnimatedVisibility(visible = brainExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = proxyUrl,
                        onValueChange = { proxyUrl = it },
                        label = { Text(stringResource(R.string.ava_brain_proxy_url)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text(stringResource(R.string.ava_brain_api_key)) },
                        singleLine = true,
                        visualTransformation =
                            if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text(stringResource(R.string.ava_brain_model_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    modelConfigManager.updateModelConfig(
                                        configId = activeConfigId,
                                        apiKey = apiKey.trim(),
                                        apiEndpoint = proxyUrl.trim(),
                                        modelName = modelName.trim(),
                                        apiProviderType = providerType
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.ava_brain_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.ava_brain_save),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = navigateToModelConfig,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.ava_brain_full_config),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Голос
        AvaCoreCard(
            icon = Icons.Default.GraphicEq,
            title = stringResource(R.string.ava_card_voice_title),
            subtitle = "TTS: ${ttsType.name} • STT: ${sttType.name} (ru-RU)",
            containerColor = cardContainerColor,
            onHeaderClick = navigateToSpeechServicesSettings
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Озвучивать ответы (Авточтение)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF5F7FA),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "AVA сразу проговаривает каждый ответ вслух",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB6C2D9)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = autoReadEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch { apiPrefs.saveEnableAutoRead(enabled) }
                    }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Продолжать разговор",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF5F7FA),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Автоматически включать микрофон через 450 мс после ответа AVA",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB6C2D9)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = continueConversationEnabled,
                    onCheckedChange = { enabled ->
                        AvaFastChatPrefs.setContinueConversationEnabled(context, enabled)
                    }
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val currentHttp = speechPrefs.ttsHttpConfigFlow.first()
                            speechPrefs.saveTtsSettings(
                                serviceType = ttsType,
                                httpConfig = currentHttp.copy(localeTag = "ru-RU")
                            )
                            Toast.makeText(
                                context,
                                context.getString(R.string.ava_voice_ru_female_applied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.ava_voice_ru_female_preset),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = navigateToSpeechServicesSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.ava_voice_full_config),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Права ассистента
        AvaCoreCard(
            icon = Icons.Default.Security,
            title = stringResource(R.string.ava_card_permissions_title),
            subtitle = stringResource(R.string.ava_card_permissions_desc),
            containerColor = cardContainerColor
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            PermissionStatusRow(
                label = stringResource(R.string.ava_perm_accessibility),
                subtitle = "Управление экраном и автовыполнение макросов",
                granted = accessibilityEnabled,
                onAction = {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            PermissionStatusRow(
                label = stringResource(R.string.ava_perm_overlay),
                subtitle = "Плавающая кнопка «Стоп» поверх приложений",
                granted = overlayEnabled,
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        )
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            PermissionStatusRow(
                label = stringResource(R.string.ava_perm_mic),
                subtitle = "Голосовой ввод вопросов и триггеров макросов",
                granted = micEnabled,
                onAction = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )
        }

        // 4. Алгоритмы (Макросы)
        AvaCoreCard(
            icon = Icons.Default.AccountTree,
            title = stringResource(R.string.ava_card_macros_title),
            subtitle = stringResource(R.string.ava_macros_count, workflowCount + recordedMacros.size),
            containerColor = cardContainerColor,
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            onHeaderClick = navigateToWorkflow
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (autopilotState.isRecordingMacro) {
                            scope.launch {
                                val saved = AvaMacroRecorder.stopAndSave(context, "Алгоритм AVA", "")
                                val msg = if (saved != null) "Алгоритм сохранён" else "Шаги не записаны"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            AvaMacroRecorder.startRecording(context)
                            Toast.makeText(context, "Запись алгоритма запущена", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FiberManualRecord,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (autopilotState.isRecordingMacro) "Остановить и сохранить" else "Запомнить алгоритм",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showMacroExplorerDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Сканер и макросы (Macro Explorer)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = navigateToWorkflow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.ava_macros_open),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (recordedMacros.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                recordedMacros.take(4).forEach { macro ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = macro.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF5F7FA),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Триггер: «${macro.voiceTrigger}» • Запусков: ${macro.usageCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB6C2D9)
                            )
                        }
                        IconButton(onClick = { AvaMacroRunner.launchMacro(context, macro) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Запустить", tint = Color(0xFF4EE2EC))
                        }
                        IconButton(onClick = { scope.launch { macroDao.deleteMacro(macro.id) } }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }

            // Компактный блок «Память AVA» (3 вкладки: Факты / Исправления / Отложено)
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF25344E))
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0B1222),
                border = BorderStroke(1.dp, Color(0xFF263653))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { correctionMemoryExpanded = !correctionMemoryExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = Color(0xFFF6C270),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Память AVA",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF5F7FA)
                            )
                            Text(
                                text = "Факты: ${memoryFacts.size} · Исправления: ${correctionRules.size} · Отложено: ${deferredNotes.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB6C2D9)
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    correctionRules = AvaLearningMemoryManager.getRules(context)
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Обновить память",
                                tint = Color(0xFF4EE2EC),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Icon(
                            imageVector = if (correctionMemoryExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = Color(0xFFB6C2D9),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = correctionMemoryExpanded) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TabRow(
                                selectedTabIndex = memoryTabIndex,
                                containerColor = Color.Transparent,
                                contentColor = Color(0xFFF6C270)
                            ) {
                                Tab(
                                    selected = memoryTabIndex == 0,
                                    onClick = { memoryTabIndex = 0 },
                                    text = { Text("Факты", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                )
                                Tab(
                                    selected = memoryTabIndex == 1,
                                    onClick = { memoryTabIndex = 1 },
                                    text = { Text("Исправления", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                )
                                Tab(
                                    selected = memoryTabIndex == 2,
                                    onClick = { memoryTabIndex = 2 },
                                    text = { Text("Отложено", maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                                )
                            }

                            when (memoryTabIndex) {
                                0 -> {
                                    if (memoryFacts.isEmpty()) {
                                        Text(
                                            text = "Скажите или напишите AVA «запомни …» — факт появится здесь.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                    } else {
                                        memoryFacts.forEach { item: AvaMemoryItem ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF11192B),
                                                border = BorderStroke(1.dp, Color(0xFF1E293B))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = item.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFF5F7FA),
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    TextButton(
                                                        onClick = {
                                                            AvaFastChatPrefs.deleteFact(context, item.id)
                                                            Toast.makeText(context, "Факт удалён", Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) {
                                                        Text(
                                                            text = "Забыть",
                                                            color = Color(0xFFFF6B6B),
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                1 -> {
                                    if (correctionRules.isEmpty()) {
                                        Text(
                                            text = "Когда AVA ошибётся в макросе или автопилоте, нажмите «Исправить» и задайте правильное действие — правило появится здесь.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                    } else {
                                        correctionRules.forEach { rule ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF11192B),
                                                border = BorderStroke(1.dp, Color(0xFF1E293B))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        val (typeLabel, typeColor) = when (rule.ruleType) {
                                                            "route" -> "Маршрут" to Color(0xFF4EE2EC)
                                                            "preference" -> "Предпочтение" to Color(0xFF93C5FD)
                                                            else -> "Исправление" to Color(0xFFF6C270)
                                                        }
                                                        val meta = if (rule.hitCount > 1) "$typeLabel • ×${rule.hitCount}" else typeLabel
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = typeColor,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        if (rule.situation.isNotBlank()) {
                                                            Text(
                                                                text = rule.situation,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFFB6C2D9),
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Text(
                                                            text = rule.correctAction,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = Color(0xFFF5F7FA),
                                                            maxLines = 3,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    TextButton(
                                                        onClick = {
                                                            scope.launch {
                                                                val removed = AvaLearningMemoryManager.deleteRule(context, rule)
                                                                if (removed) {
                                                                    correctionRules = AvaLearningMemoryManager.getRules(context)
                                                                    Toast.makeText(
                                                                        context,
                                                                        "Правило удалено из памяти AVA",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                } else {
                                                                    Toast.makeText(
                                                                        context,
                                                                        "Не удалось удалить правило",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            }
                                                        }
                                                    ) {
                                                        Text(
                                                            text = "Забыть",
                                                            color = Color(0xFFFF6B6B),
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    if (deferredNotes.isEmpty()) {
                                        Text(
                                            text = "Скажите или напишите AVA «запомни на потом …» — заметка или ссылка сохранится здесь.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                    } else {
                                        deferredNotes.forEach { item: AvaMemoryItem ->
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF11192B),
                                                border = BorderStroke(1.dp, Color(0xFF1E293B))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = item.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFF4EE2EC),
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    TextButton(
                                                        onClick = {
                                                            AvaFastChatPrefs.deleteDeferredNote(context, item.id)
                                                            Toast.makeText(context, "Заметка удалена", Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) {
                                                        Text(
                                                            text = "Забыть",
                                                            color = Color(0xFFFF6B6B),
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.labelMedium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Характер и ответы
        AvaCoreCard(
            icon = Icons.Default.Psychology,
            title = "Характер и ответы",
            subtitle = "${selectedPersonality.label} · ${selectedResponseMode.label}",
            containerColor = cardContainerColor
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Личность",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF6C270),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AvaPersonality.entries.forEach { persona ->
                    FilterChip(
                        selected = selectedPersonality == persona,
                        onClick = { AvaFastChatPrefs.setPersonality(context, persona) },
                        label = { Text(persona.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF4EE2EC).copy(alpha = 0.22f),
                            selectedLabelColor = Color(0xFF4EE2EC),
                            labelColor = Color(0xFFB6C2D9)
                        )
                    )
                }
            }
            Text(
                text = selectedPersonality.summary,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB6C2D9)
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF25344E))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Режим ответа",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF6C270),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AvaResponseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedResponseMode == mode,
                        onClick = { AvaFastChatPrefs.setResponseMode(context, mode) },
                        label = { Text(mode.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFF6C270).copy(alpha = 0.22f),
                            selectedLabelColor = Color(0xFFF6C270),
                            labelColor = Color(0xFFB6C2D9)
                        )
                    )
                }
            }
            Text(
                text = selectedResponseMode.summary,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB6C2D9)
            )
        }

        // 5b. Присутствие (город погоды и тихие часы)
        AvaCoreCard(
            icon = Icons.Default.GraphicEq,
            title = "Присутствие",
            subtitle = if (quietHoursEnabled) {
                "Погода: $weatherCityPref · Тихие часы 23:00–07:00"
            } else {
                "Погода: $weatherCityPref · Тихие часы выкл."
            },
            containerColor = cardContainerColor
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Город погоды по умолчанию",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFF5F7FA),
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = weatherCityDraft,
                    onValueChange = { weatherCityDraft = it },
                    placeholder = { Text("Москва") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val savedCity = weatherCityDraft.trim().ifBlank { AvaFastChatPrefs.DEFAULT_WEATHER_CITY }
                        AvaFastChatPrefs.setWeatherCity(context, savedCity)
                        weatherCityDraft = savedCity
                        Toast.makeText(context, "Город погоды: $savedCity", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Сохранить", maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF25344E))
            Spacer(modifier = Modifier.height(8.dp))
            val quietNow = remember(quietHoursEnabled) { AvaFastChatPrefs.isInQuietHoursNow(context) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Тихие часы (23:00–07:00)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFF5F7FA),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (quietNow) {
                            "Сейчас активно: автопродолжение выкл., громкость TTS снижена"
                        } else {
                            "В тихие часы не запускать автопродолжение и снижать громкость TTS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (quietNow) Color(0xFFF6C270) else Color(0xFFB6C2D9)
                    )
                }
                Switch(
                    checked = quietHoursEnabled,
                    onCheckedChange = { enabled ->
                        AvaFastChatPrefs.setQuietHoursEnabled(context, enabled)
                    }
                )
            }
        }

        // 6. Рутины (быстрые режимы)
        AvaCoreCard(
            icon = Icons.Default.PlayArrow,
            title = "Рутины (быстрые режимы)",
            subtitle = "Сон, кино и привязка утверждённых макросов",
            containerColor = cardContainerColor
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvaRoutineActionRow(
                    title = "Режим сна",
                    subtitle = "Тихий режим, яркость минимум",
                    onRun = { applySleepRoutine(context) }
                )
                HorizontalDivider(color = Color(0xFF25344E))
                AvaRoutineActionRow(
                    title = "Режим кино",
                    subtitle = "Яркость 30%, без уведомлений",
                    onRun = { applyCinemaRoutine(context) }
                )
                HorizontalDivider(color = Color(0xFF25344E))
                val leaveMacro = approvedExplorerMacros.firstOrNull { it.id == leaveHomeMacroId }
                AvaMacroRoutineRow(
                    title = "Я ухожу",
                    boundMacro = leaveMacro,
                    approvedMacros = approvedExplorerMacros,
                    menuExpanded = leaveMacroMenuExpanded,
                    onMenuExpandChange = { leaveMacroMenuExpanded = it },
                    onSelectMacro = { macro ->
                        AvaFastChatPrefs.setLeaveHomeMacroId(context, macro?.id ?: -1L)
                        leaveMacroMenuExpanded = false
                    },
                    onRun = {
                        if (leaveMacro == null) {
                            Toast.makeText(context, "Сначала привяжите утверждённый макрос", Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                val runner = MacroStepRunner(context, MacroOverlayController(context))
                                val res = runner.run(leaveMacro.title, leaveMacro.stepsJson, leaveMacro.targetPackage)
                                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
                HorizontalDivider(color = Color(0xFF25344E))
                val homeMacro = approvedExplorerMacros.firstOrNull { it.id == arriveHomeMacroId }
                AvaMacroRoutineRow(
                    title = "Я дома",
                    boundMacro = homeMacro,
                    approvedMacros = approvedExplorerMacros,
                    menuExpanded = homeMacroMenuExpanded,
                    onMenuExpandChange = { homeMacroMenuExpanded = it },
                    onSelectMacro = { macro ->
                        AvaFastChatPrefs.setArriveHomeMacroId(context, macro?.id ?: -1L)
                        homeMacroMenuExpanded = false
                    },
                    onRun = {
                        if (homeMacro == null) {
                            Toast.makeText(context, "Сначала привяжите утверждённый макрос", Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                val runner = MacroStepRunner(context, MacroOverlayController(context))
                                val res = runner.run(homeMacro.title, homeMacro.stepsJson, homeMacro.targetPackage)
                                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Скрытый раздел: Инженерные настройки
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = navigateToEngineeringSettings),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xB311192B),
            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color(0x80F6C270), Color(0x804EE2EC))))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ava_engineering_settings_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.ava_engineering_settings_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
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

        Spacer(modifier = Modifier.height(20.dp))
    }
    if (showMacroExplorerDialog) {
        MacroExplorerDialog(
            onDismiss = {
                showMacroExplorerDialog = false
                scope.launch {
                    correctionRules = AvaLearningMemoryManager.getRules(context)
                }
            }
        )
    }
    }
}

@Composable
private fun AvaCoreCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    trailing: (@Composable () -> Unit)? = null,
    onHeaderClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = Color(0xFFF5F7FA)
        ),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color(0x80F6C270), Color(0x804EE2EC))))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .let { mod -> if (onHeaderClick != null) mod.clickable(onClick = onHeaderClick) else mod },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF16243B),
                    modifier = Modifier.size(42.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFFF6C270),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF5F7FA),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB6C2D9),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailing != null) {
                    trailing()
                }
            }
            if (content != null) {
                content()
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    onAction: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
            contentDescription = null,
            tint = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF5F7FA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB6C2D9),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text =
                    if (granted) {
                        stringResource(R.string.ava_perm_granted)
                    } else {
                        stringResource(R.string.ava_perm_missing)
                    },
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) Color(0xFF10B981) else Color(0xFFB6C2D9)
            )
        }
        TextButton(onClick = onAction) {
            Text(
                text = stringResource(R.string.ava_perm_open_settings),
                color = Color(0xFF4EE2EC)
            )
        }
    }
}

@Composable
private fun AvaRoutineActionRow(
    title: String,
    subtitle: String,
    onRun: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF5F7FA),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB6C2D9),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Button(onClick = onRun) {
            Text("Запустить", maxLines = 1)
        }
    }
}

@Composable
private fun AvaMacroRoutineRow(
    title: String,
    boundMacro: SavedMacroRecord?,
    approvedMacros: List<SavedMacroRecord>,
    menuExpanded: Boolean,
    onMenuExpandChange: (Boolean) -> Unit,
    onSelectMacro: (SavedMacroRecord?) -> Unit,
    onRun: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF5F7FA),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = boundMacro?.title ?: "Макрос не привязан",
                style = MaterialTheme.typography.labelSmall,
                color = if (boundMacro != null) Color(0xFF4EE2EC) else Color(0xFFB6C2D9),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { onMenuExpandChange(true) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать макрос", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text("Не привязан") },
                        onClick = { onSelectMacro(null) }
                    )
                    if (approvedMacros.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Нет утверждённых макросов") },
                            onClick = { onMenuExpandChange(false) }
                        )
                    } else {
                        approvedMacros.forEach { macro ->
                            DropdownMenuItem(
                                text = { Text(macro.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = { onSelectMacro(macro) }
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onRun,
                modifier = Modifier.weight(1f)
            ) {
                Text("Запустить", maxLines = 1)
            }
        }
    }
}

private fun applySleepRoutine(context: Context) {
    val notes = mutableListOf<String>()
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val canControlDnd = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        nm?.isNotificationPolicyAccessGranted == true
    if (canControlDnd && am != null) {
        runCatching {
            am.ringerMode = AudioManager.RINGER_MODE_SILENT
            notes.add("тихий режим")
        }.onFailure {
            runCatching { am.ringerMode = AudioManager.RINGER_MODE_VIBRATE }
            notes.add("вибрация")
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        notes.add("нужен доступ «Не беспокоить»")
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val canWriteSettings = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(context)
    if (canWriteSettings) {
        runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 15)
            notes.add("яркость минимум")
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        notes.add("нужно право изменения настроек")
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val msg = if (notes.isEmpty()) "Режим сна включён" else "Режим сна: ${notes.joinToString(", ")}"
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private fun applyCinemaRoutine(context: Context) {
    val notes = mutableListOf<String>()
    val canWriteSettings = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(context)
    if (canWriteSettings) {
        runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            // ~30% от 255 = 76
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 76)
            notes.add("яркость 30%")
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        notes.add("нужно право изменения настроек")
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val canControlDnd = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        nm?.isNotificationPolicyAccessGranted == true
    if (canControlDnd && nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        runCatching {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            notes.add("без уведомлений")
        }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        notes.add("нужен доступ «Не беспокоить»")
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val msg = if (notes.isEmpty()) "Режим кино включён" else "Режим кино: ${notes.joinToString(", ")}"
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}


private fun isAvaAccessibilityInSecureSettings(context: android.content.Context): Boolean =
    runCatching {
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        ) == 1
        if (!enabled) return@runCatching false
        val services = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        services.contains(context.packageName, ignoreCase = true)
    }.getOrDefault(false)
