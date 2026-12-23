package com.ai.assistance.operit.ui.features.chat.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ai.assistance.operit.R
import com.ai.assistance.operit.core.tools.agent.AvaAutopilotStateHolder
import com.ai.assistance.operit.core.tools.agent.AvaLearningMemoryManager
import com.ai.assistance.operit.core.tools.agent.AvaMacroRecorder
import com.ai.assistance.operit.data.model.ChatMessage
import com.ai.assistance.operit.data.model.PromptFunctionType
import com.ai.assistance.operit.macroexplorer.AvaFastChatPrefs
import com.ai.assistance.operit.macroexplorer.MacroExecutionResult
import com.ai.assistance.operit.macroexplorer.MacroExplorerDialog
import com.ai.assistance.operit.macroexplorer.MacroExplorerStore
import com.ai.assistance.operit.macroexplorer.MacroOverlayController
import com.ai.assistance.operit.macroexplorer.MacroStepOutcome
import com.ai.assistance.operit.macroexplorer.MacroStepRunner
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import com.ai.assistance.operit.macroexplorer.SavedMacroRecord
import com.ai.assistance.operit.macroexplorer.ScannedAppRecord
import com.ai.assistance.operit.macroexplorer.buildMacroFailureSituation
import android.provider.Settings
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.AvaAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import android.app.ActivityManager
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// Премиум-палитра AVA (Edge-to-Edge Glassmorphism)
private val AvaBgDeepBlue = Color(0xFF070C18)
private val AvaGlassFill = Color(0xCC11192B)
private val AvaCyanGlow = Color(0xFF4EE2EC)
private val AvaGoldGlow = Color(0xFFF6C270)
private val AvaPurpleAccent = Color(0xFF8B6CEF)
private val AvaStopRed = Color(0xFFEF4444)

private val AvaClosedThinkRegex = Regex("<think>[\\s\\S]*?</think>")
private val AvaUnclosedThinkRegex = Regex("<think>[\\s\\S]*$")
private val AvaHtmlTagRegex = Regex("<[^>]+>")
private val AvaWhitespaceRegex = Regex("\\s+")

@Composable
fun AvaJarvisHomeView(
    modifier: Modifier = Modifier,
    chatHistory: List<ChatMessage>,
    isLoading: Boolean,
    isSpeaking: Boolean,
    isAutopilotMode: Boolean,
    onToggleAutopilotMode: (Boolean) -> Unit,
    userMessage: TextFieldValue,
    onUserMessageChange: (TextFieldValue) -> Unit,
    onSendMessage: (PromptFunctionType) -> Unit,
    onCancelMessage: () -> Unit,
    onVoiceButtonClick: () -> Unit,
    onSwitchToFullChat: () -> Unit,
    onSettingsClick: (() -> Unit)? = null,
    onPipClick: (() -> Unit)? = null,
    onSendTextMessage: ((String, PromptFunctionType) -> Unit)? = null,
    errorMessage: String? = null,
    onSpeakText: ((String) -> Unit)? = null,
    onEnqueueSpeech: ((text: String, interrupt: Boolean) -> Unit)? = null,
    onStopSpeaking: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val autopilotState by AvaAutopilotStateHolder.state.collectAsState()
    val macroList by MacroExplorerStore.macros.collectAsState()
    val isFastResponseEnabled by AvaFastChatPrefs.fastResponseEnabled.collectAsState()
    val continueConversationEnabled by AvaFastChatPrefs.continueConversationEnabled.collectAsState()

    var isTextInputVisible by remember { mutableStateOf(false) }
    var showSkillsDialog by remember { mutableStateOf(false) }
    var isVoiceListening by remember { mutableStateOf(false) }
    var liveTranscript by remember { mutableStateOf("") }
    var pendingVoicePrompt by remember { mutableStateOf("") }
    var awaitingResponse by remember { mutableStateOf(false) }
    var requestErrorText by remember { mutableStateOf<String?>(null) }
    var hadStartedLoading by remember { mutableStateOf(false) }
    var sentAssistantCount by remember { mutableIntStateOf(0) }
    var sentAssistantRaw by remember { mutableStateOf("") }
    var activeRequestToken by remember { mutableIntStateOf(0) }
    var elapsedThinkingSeconds by remember { mutableIntStateOf(0) }
    var wasSpeaking by remember { mutableStateOf(false) }
    var activeMacroRunner by remember { mutableStateOf<MacroStepRunner?>(null) }
    var isMacroRunning by remember { mutableStateOf(false) }
    var macroStepIndex by remember { mutableIntStateOf(0) }
    var macroTotalSteps by remember { mutableIntStateOf(0) }
    var macroStatusText by remember { mutableStateOf("") }
    var lastExecutedMacro by remember { mutableStateOf<SavedMacroRecord?>(null) }
    var lastLocalCommandText by remember { mutableStateOf("") }
    var lastScenarioText by remember { mutableStateOf("") }
    var lastScenarioDismissed by remember { mutableStateOf(false) }
    var showAutopilotCorrectionCard by remember { mutableStateOf(false) }
    var macroFailurePair by remember { mutableStateOf<Pair<String, MacroExecutionResult>?>(null) }
    var lastFailedMacroId by remember { mutableStateOf<Long?>(null) }
    var lastFailedMacroResult by remember { mutableStateOf<MacroExecutionResult?>(null) }
    var editMacroTarget by remember { mutableStateOf<Pair<Long, Int?>?>(null) }
    var macroCorrectionDraft by remember { mutableStateOf("") }
    var localAssistantReply by remember { mutableStateOf<String?>(null) }
    var localAssistantHint by remember { mutableStateOf<String?>(null) }
    var isCheckingWeather by remember { mutableStateOf(false) }
    var isSearchingWeb by remember { mutableStateOf(false) }
    var isStandbyMode by remember { mutableStateOf(false) }
    var lastStopPhraseAtMs by remember { mutableStateOf(0L) }
    var lastLoggedAssistantRaw by remember { mutableStateOf("") }
    var recentEvents by remember { mutableStateOf<List<AvaDashboardEvent>>(emptyList()) }
    var dashboardTelemetry by remember { mutableStateOf(readAvaDashboardTelemetry(context)) }
    var streamingSpeechActive by remember { mutableStateOf(false) }
    var streamedSentenceCount by remember { mutableIntStateOf(0) }
    var hasQueuedFirstSentence by remember { mutableStateOf(false) }

    val currentOnSendTextMessage by rememberUpdatedState(onSendTextMessage)
    val currentOnUserMessageChange by rememberUpdatedState(onUserMessageChange)
    val currentOnSendMessage by rememberUpdatedState(onSendMessage)
    val currentOnCancelMessage by rememberUpdatedState(onCancelMessage)
    val currentOnSpeakText by rememberUpdatedState(onSpeakText)
    val currentOnEnqueueSpeech by rememberUpdatedState(onEnqueueSpeech)
    val currentOnStopSpeaking by rememberUpdatedState(onStopSpeaking)
    val currentUserMessage by rememberUpdatedState(userMessage)
    val currentChatHistory by rememberUpdatedState(chatHistory)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentErrorMessage by rememberUpdatedState(errorMessage)
    val currentIsSpeaking by rememberUpdatedState(isSpeaking)
    val currentIsAutopilotMode by rememberUpdatedState(isAutopilotMode)
    val currentContinueConversation by rememberUpdatedState(continueConversationEnabled)
    val currentAutopilotRunning by rememberUpdatedState(autopilotState.isRunning)

    val hasFalseAutopilotAccessibilityError = remember(autopilotState.statusText, autopilotState.lastStoppedContext) {
        (isFalseAccessibilityErrorText(autopilotState.statusText, context) ||
            isFalseAccessibilityErrorText(autopilotState.lastStoppedContext, context))
    }
    LaunchedEffect(hasFalseAutopilotAccessibilityError) {
        if (hasFalseAutopilotAccessibilityError) {
            runCatching { AvaAutopilotStateHolder.clearStoppedPrompt() }
        }
    }
    val effectiveAutopilotStatusText =
        if (isFalseAccessibilityErrorText(autopilotState.statusText, context)) "" else autopilotState.statusText
    val effectiveAutopilotStoppedContext =
        if (isFalseAccessibilityErrorText(autopilotState.lastStoppedContext, context)) "" else autopilotState.lastStoppedContext

    fun recordDashboardEvent(kind: String, detail: String) {
        val cleanDetail = detail.replace(AvaWhitespaceRegex, " ").trim().take(54)
        val entry = AvaDashboardEvent(
            time = SimpleDateFormat("HH:mm", Locale("ru", "RU")).format(Date()),
            kind = kind,
            detail = cleanDetail
        )
        recentEvents = (listOf(entry) + recentEvents).take(3)
    }

    fun triggerStandbyFromStopPhrase(phrase: String) {
        val now = System.currentTimeMillis()
        val isDuplicate = (now - lastStopPhraseAtMs) < 1200L
        lastStopPhraseAtMs = now
        activeRequestToken += 1
        isSearchingWeb = false
        isCheckingWeather = false
        awaitingResponse = false
        hadStartedLoading = false
        pendingVoicePrompt = ""
        requestErrorText = null
        localAssistantReply = null
        localAssistantHint = null
        streamingSpeechActive = false
        streamedSentenceCount = 0
        hasQueuedFirstSentence = false
        isStandbyMode = true
        isVoiceListening = false
        runCatching { speechRecognizer?.stopListening() }
        runCatching { currentOnStopSpeaking?.invoke() }
        if (currentIsLoading) {
            runCatching { currentOnCancelMessage() }
        }
        if (isMacroRunning) {
            activeMacroRunner?.cancel()
            runCatching { AvaAutopilotStateHolder.requestStop() }
        }
        if (!isDuplicate) {
            recordDashboardEvent("Ответ", "Стоп · «$phrase» → STANDBY")
        }
    }

    fun runVoiceMacro(macro: SavedMacroRecord) {
        isStandbyMode = false
        recordDashboardEvent("Макрос", macro.title)
        scope.launch {
            val runner = MacroStepRunner(context, MacroOverlayController(context))
            activeMacroRunner = runner
            lastExecutedMacro = macro
            lastScenarioDismissed = false
            isMacroRunning = true
            macroStepIndex = 0
            macroTotalSteps = 0
            macroStatusText = "Старт: ${macro.title}"
            lastScenarioText = macroStatusText
            macroFailurePair = null
            lastFailedMacroId = null
            lastFailedMacroResult = null
            showAutopilotCorrectionCard = false
            tryMirrorMacroStatusToAutopilot(
                isRunning = true,
                stepIndex = 0,
                statusText = macroStatusText,
                wasStopped = false,
                stoppedContext = ""
            )

            val res = try {
                runner.run(
                    title = macro.title,
                    stepsJson = macro.stepsJson,
                    targetPackage = macro.targetPackage,
                    onStepStatus = { stepIdx, total, text ->
                        scope.launch {
                            macroStepIndex = stepIdx
                            macroTotalSteps = total
                            macroStatusText = text
                            tryMirrorMacroStatusToAutopilot(
                                isRunning = true,
                                stepIndex = stepIdx,
                                statusText = text,
                                wasStopped = false,
                                stoppedContext = ""
                            )
                        }
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                MacroExecutionResult(
                    succeeded = false,
                    message = "Ошибка выполнения: ${e.message ?: "неизвестный сбой"}",
                    failedStepDescription = "Запуск макроса «${macro.title}»",
                    targetPackage = macro.targetPackage
                )
            } finally {
                activeMacroRunner = null
                isMacroRunning = false
            }

            macroStatusText = res.message
            lastScenarioText = res.message
            lastScenarioDismissed = false
            tryMirrorMacroStatusToAutopilot(
                isRunning = false,
                stepIndex = macroStepIndex,
                statusText = res.message,
                wasStopped = !res.succeeded,
                stoppedContext = if (!res.succeeded) {
                    buildMacroFailureSituation(macro.title, res)
                } else {
                    ""
                }
            )
            Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
            if (!res.succeeded) {
                macroCorrectionDraft = ""
                macroFailurePair = macro.title to res
                lastFailedMacroId = macro.id
                lastFailedMacroResult = res
            } else {
                lastFailedMacroId = null
                lastFailedMacroResult = null
            }
        }
    }

    suspend fun tryHandleLocalCommand(
        rawText: String,
        clearFieldAfterDirectSend: Boolean = false
    ): Boolean {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return false

        // 0. Мгновенный перехват стоп-фраз: немедленно глушим TTS и переводим сферу в STANDBY
        if (isAvaStopPhrase(cleaned)) {
            if (clearFieldAfterDirectSend) {
                currentOnUserMessageChange(TextFieldValue(""))
            }
            triggerStandbyFromStopPhrase(cleaned)
            return true
        }

        isStandbyMode = false

        // 0b. Быстрое сохранение заметок «запомни на потом …» / «отложи …» и фактов «запомни …»
        val deferredMatch = Regex("^(?:ава[,\\s]+)?(?:запомни\\s+на\\s+потом|отложи(?:\\s+на\\s+потом)?)[\\s:,-]+(.+)$", RegexOption.IGNORE_CASE)
            .find(cleaned)
        if (deferredMatch != null) {
            val noteText = deferredMatch.groupValues[1].trim()
            if (noteText.isNotEmpty()) {
                AvaFastChatPrefs.addDeferredNote(context, noteText)
                if (clearFieldAfterDirectSend) {
                    currentOnUserMessageChange(TextFieldValue(""))
                }
                val reply = "Отложила в память: $noteText."
                lastLocalCommandText = cleaned
                lastFailedMacroId = null
                lastFailedMacroResult = null
                localAssistantHint = "Отложено • Память AVA"
                localAssistantReply = reply
                requestErrorText = null
                awaitingResponse = false
                pendingVoicePrompt = ""
                isCheckingWeather = false
                isSearchingWeb = false
                recordDashboardEvent("Запрос", cleaned)
                recordDashboardEvent("Ответ", reply)
                currentOnSpeakText?.invoke(sanitizeAvaTextForTts(reply))
                return true
            }
        }
        val factMatch = Regex("^(?:ава[,\\s]+)?запомни(?:\\s+что|\\s+факт)?[\\s:,-]+(.+)$", RegexOption.IGNORE_CASE)
            .find(cleaned)
        if (factMatch != null && !cleaned.lowercase().contains("на потом")) {
            val factText = factMatch.groupValues[1].trim()
            if (factText.isNotEmpty() && !factText.equals("это", ignoreCase = true)) {
                AvaFastChatPrefs.addFact(context, factText)
                if (clearFieldAfterDirectSend) {
                    currentOnUserMessageChange(TextFieldValue(""))
                }
                val reply = "Запомнила: $factText."
                lastLocalCommandText = cleaned
                lastFailedMacroId = null
                lastFailedMacroResult = null
                localAssistantHint = "Факт • Память AVA"
                localAssistantReply = reply
                requestErrorText = null
                awaitingResponse = false
                pendingVoicePrompt = ""
                isCheckingWeather = false
                isSearchingWeb = false
                recordDashboardEvent("Запрос", cleaned)
                recordDashboardEvent("Ответ", reply)
                currentOnSpeakText?.invoke(sanitizeAvaTextForTts(reply))
                return true
            }
        }

        // 1. Мгновенный локальный ответ о времени, дате и дне недели (0 мс, без LLM)
        val dateTimeReply = buildLocalDateTimeReply(cleaned)
        if (dateTimeReply != null) {
            if (clearFieldAfterDirectSend) {
                currentOnUserMessageChange(TextFieldValue(""))
            }
            lastLocalCommandText = cleaned
            lastFailedMacroId = null
            lastFailedMacroResult = null
            localAssistantHint = "Локальный ответ • 0 мс"
            localAssistantReply = dateTimeReply
            requestErrorText = null
            awaitingResponse = false
            pendingVoicePrompt = ""
            isCheckingWeather = false
            isSearchingWeb = false
            streamingSpeechActive = false
            streamedSentenceCount = 0
            hasQueuedFirstSentence = false
            recordDashboardEvent("Запрос", cleaned)
            recordDashboardEvent("Ответ", dateTimeReply)
            currentOnSpeakText?.invoke(sanitizeAvaTextForTts(dateTimeReply))
            return true
        }

        // 2. Быстрый локальный запрос погоды без ключа (wttr.in, таймаут 4 сек, город из настроек)
        val defaultCity = AvaFastChatPrefs.getWeatherCity(context)
        val weatherCity = extractWeatherCityQuery(cleaned, defaultCity)
        if (weatherCity != null) {
            if (clearFieldAfterDirectSend) {
                currentOnUserMessageChange(TextFieldValue(""))
            }
            lastLocalCommandText = cleaned
            lastFailedMacroId = null
            lastFailedMacroResult = null
            requestErrorText = null
            awaitingResponse = false
            pendingVoicePrompt = ""
            streamingSpeechActive = false
            streamedSentenceCount = 0
            hasQueuedFirstSentence = false
            isSearchingWeb = false
            isCheckingWeather = true
            localAssistantHint = "Погода онлайн"
            localAssistantReply = "Проверяю погоду…"
            recordDashboardEvent("Запрос", cleaned)

            val weatherReply = fetchQuickWeatherReply(context, weatherCity)
            dashboardTelemetry = readAvaDashboardTelemetry(context)
            isCheckingWeather = false
            localAssistantHint = "Погода • ${weatherCity.displayName}"
            localAssistantReply = weatherReply
            recordDashboardEvent("Ответ", weatherReply)
            currentOnSpeakText?.invoke(sanitizeAvaTextForTts(weatherReply))
            return true
        }

        MacroExplorerStore.ensureLoaded(context)

        // 3. Быстрый локальный запуск утверждённого макроса (isDraft == false) по voiceTrigger
        val matchedMacro = matchApprovedMacroLocal(MacroExplorerStore.macros.value, cleaned)
        if (matchedMacro != null) {
            if (clearFieldAfterDirectSend) {
                currentOnUserMessageChange(TextFieldValue(""))
            }
            lastLocalCommandText = cleaned
            localAssistantReply = null
            localAssistantHint = null
            requestErrorText = null
            awaitingResponse = false
            pendingVoicePrompt = ""
            runVoiceMacro(matchedMacro)
            return true
        }

        // 4. Простая локальная команда «открой <слово>»: сначала точное совпадение в синонимах, затем по названию
        val appQuery = extractOpenAppQuery(cleaned)
        if (appQuery != null) {
            val aliasesMap = MacroExplorerStore.appAliases.value
            val matchedApp = matchInstalledAppLocal(MacroExplorerStore.apps.value, aliasesMap, appQuery)
            val targetPackage = matchedApp?.packageName
                ?: MacroExplorerStore.findPackageByExactAlias(appQuery)
            if (!targetPackage.isNullOrBlank()) {
                val displayName = matchedApp?.appName ?: appQuery.replaceFirstChar {
                    it.titlecase(Locale("ru", "RU"))
                }
                val launchIntent = runCatching {
                    context.packageManager.getLaunchIntentForPackage(targetPackage)
                }.getOrNull()
                if (launchIntent != null) {
                    val launched = runCatching {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                    }.isSuccess
                    if (launched) {
                        if (clearFieldAfterDirectSend) {
                            currentOnUserMessageChange(TextFieldValue(""))
                        }
                        lastExecutedMacro = null
                        lastLocalCommandText = cleaned
                        localAssistantReply = null
                        localAssistantHint = null
                        lastScenarioText = "Открыл «$displayName» (локально, 0 токенов)"
                        lastScenarioDismissed = false
                        macroStatusText = lastScenarioText
                        recordDashboardEvent("Макрос", "Открыл «$displayName»")
                        requestErrorText = null
                        awaitingResponse = false
                        pendingVoicePrompt = ""
                        Toast.makeText(
                            context,
                            "Открываю $displayName…",
                            Toast.LENGTH_SHORT
                        ).show()
                        return true
                    }
                }
            }
        }
        return false
    }

    fun submitPromptToChat(
        rawText: String,
        clearFieldAfterDirectSend: Boolean = false,
        skipLocalRouter: Boolean = false
    ) {
        val prompt = rawText.trim()
        if (prompt.isEmpty()) return

        scope.launch {
            // Сначала проверяем локальный роутер (время/дата/погода/макросы/приложения)
            if (!skipLocalRouter && tryHandleLocalCommand(prompt, clearFieldAfterDirectSend)) {
                return@launch
            }

            val assistantSnapshot = currentChatHistory.filter { it.sender != "user" }
            sentAssistantCount = assistantSnapshot.size
            sentAssistantRaw = assistantSnapshot.lastOrNull()?.content.orEmpty()
            hadStartedLoading = false
            localAssistantReply = null
            localAssistantHint = null
            isCheckingWeather = false
            isSearchingWeb = false
            requestErrorText = null
            pendingVoicePrompt = prompt
            awaitingResponse = true
            isStandbyMode = false
            recordDashboardEvent("Запрос", prompt)
            streamingSpeechActive = !currentIsAutopilotMode
            streamedSentenceCount = 0
            hasQueuedFirstSentence = false
            activeRequestToken += 1
            val token = activeRequestToken

            // Если вопрос требует актуальных данных из сети — делаем лёгкий поиск (до 5 сек) даже в быстром режиме
            var promptToSend = prompt
            if (!currentIsAutopilotMode && needsQuickWebSearch(prompt)) {
                if (clearFieldAfterDirectSend) {
                    currentOnUserMessageChange(TextFieldValue(""))
                }
                isSearchingWeb = true
                val snippets = try {
                    fetchQuickWebSearchSnippets(prompt)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    emptyList()
                }
                if (activeRequestToken != token || !awaitingResponse) {
                    isSearchingWeb = false
                    return@launch
                }
                isSearchingWeb = false
                if (snippets.isNotEmpty()) {
                    promptToSend = buildWebAugmentedPrompt(prompt, snippets)
                }
            }

            val directSend = currentOnSendTextMessage
            if (directSend != null) {
                try {
                    directSend(promptToSend, PromptFunctionType.CHAT)
                    if (clearFieldAfterDirectSend) {
                        currentOnUserMessageChange(TextFieldValue(""))
                    }
                } catch (e: Exception) {
                    if (activeRequestToken == token) {
                        awaitingResponse = false
                        isSearchingWeb = false
                        requestErrorText = e.message?.takeIf { it.isNotBlank() }
                            ?: "Не удалось отправить запрос в API. Попробуйте ещё раз."
                    }
                }
                return@launch
            }

            // Сначала обновляем userMessage State и дожидаемся применения перед вызовом onSendMessage
            currentOnUserMessageChange(TextFieldValue(promptToSend))
            val stateUpdated = withTimeoutOrNull(1200L) {
                snapshotFlow { currentUserMessage.text.trim() }
                    .first { it == promptToSend }
            } != null
            if (!stateUpdated) {
                withFrameNanos { }
            }
            val finalText = currentUserMessage.text.trim()
            if (finalText.isEmpty() && !stateUpdated) {
                if (activeRequestToken == token) {
                    awaitingResponse = false
                    isSearchingWeb = false
                    requestErrorText = "Не удалось передать текст запроса в чат. Повторите попытку."
                }
                return@launch
            }
            try {
                currentOnSendMessage(PromptFunctionType.CHAT)
            } catch (e: Exception) {
                if (activeRequestToken == token) {
                    awaitingResponse = false
                    isSearchingWeb = false
                    requestErrorText = e.message?.takeIf { it.isNotBlank() }
                        ?: "Ошибка отправки запроса в API."
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        AvaFastChatPrefs.ensureLoaded(context)
        MacroExplorerStore.ensureLoaded(context)
        while (true) {
            dashboardTelemetry = readAvaDashboardTelemetry(context)
            delay(30_000L)
        }
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    fun startRussianVoiceInput() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            Toast.makeText(
                context,
                "Распознавание речи Google недоступно на устройстве",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Уменьшаем паузу тишины после конца фразы для быстрого отклика
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 400L)
        }
        isStandbyMode = false
        requestErrorText = null
        liveTranscript = ""
        isVoiceListening = true
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isVoiceListening = false
            Toast.makeText(context, "Ошибка микрофона: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRussianVoiceInput()
        } else {
            Toast.makeText(context, "Нужен доступ к микрофону", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isVoiceListening = true
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isVoiceListening = false
            }
            override fun onError(error: Int) {
                isVoiceListening = false
                liveTranscript = ""
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_CLIENT) {
                    Toast.makeText(context, "Не удалось распознать речь (код $error)", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onResults(results: Bundle?) {
                isVoiceListening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                liveTranscript = ""
                if (spoken.isNotEmpty()) {
                    scope.launch {
                        if (!tryHandleLocalCommand(spoken)) {
                            // Гарантированно отправляем запрос после обновления State (без преждевременного сброса)
                            submitPromptToChat(spoken, skipLocalRouter = true)
                        }
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    liveTranscript = partial
                    if (currentIsSpeaking && isAvaStopPhrase(partial)) {
                        triggerStandbyFromStopPhrase(partial)
                    }
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
        }
    }
    var correctionDraft by remember { mutableStateOf("") }
    var attachedFiles by remember { mutableStateOf<List<AvaAttachedFile>>(emptyList()) }
    val supportedMimeTypes = remember {
        arrayOf(
            "application/zip",
            "application/x-zip-compressed",
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "image/*",
            "text/*",
            "*/*"
        )
    }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val newFiles = uris.map { uri -> resolveAvaAttachedFile(context, uri) }
            val existing = attachedFiles.map { it.uri }.toSet()
            attachedFiles = attachedFiles + newFiles.filterNot { it.uri in existing }
        }
    }

    val assistantMessages = chatHistory.filter { it.sender != "user" }
    val assistantCount = assistantMessages.size
    val lastMessage = chatHistory.lastOrNull()
    val lastAssistantRaw = assistantMessages.lastOrNull()?.content.orEmpty()
    val hasNewAssistantReply =
        assistantCount > sentAssistantCount ||
            (assistantCount > 0 && lastAssistantRaw != sentAssistantRaw)
    val activeErrorText = requestErrorText?.takeIf { it.isNotBlank() }

    val isStreamingAssistantReply =
        isLoading && lastMessage != null && lastMessage.sender != "user" && lastAssistantRaw.isNotBlank()
    val isWaitingForFirstToken =
        (isLoading || awaitingResponse) && !isStreamingAssistantReply && activeErrorText == null
    val isModelThinking =
        isStreamingAssistantReply &&
            lastAssistantRaw.contains("<think>") &&
            !lastAssistantRaw.contains("</think>")

    LaunchedEffect(errorMessage) {
        val err = errorMessage?.trim().orEmpty()
        if (err.isNotEmpty() && isFalseAccessibilityErrorText(err, context)) {
            return@LaunchedEffect
        }
        if (err.isNotEmpty() && (awaitingResponse || isLoading || hadStartedLoading || pendingVoicePrompt.isNotBlank())) {
            requestErrorText = err
            awaitingResponse = false
            isSearchingWeb = false
            pendingVoicePrompt = ""
            streamingSpeechActive = false
            streamedSentenceCount = 0
            hasQueuedFirstSentence = false
        }
    }

    // Потоковое озвучивание по мере прихода первых законченных предложений (., !, ?)
    LaunchedEffect(lastAssistantRaw, isLoading, streamingSpeechActive, hasNewAssistantReply) {
        if (!streamingSpeechActive || !hasNewAssistantReply || lastAssistantRaw.isBlank()) {
            return@LaunchedEffect
        }
        val enqueueSpeech = currentOnEnqueueSpeech ?: return@LaunchedEffect
        val cleaned = sanitizeAvaTextForTts(lastAssistantRaw)
        if (cleaned.isBlank()) return@LaunchedEffect

        val sentences = extractSentencesForTts(cleaned, flushTail = !isLoading)
        while (streamedSentenceCount < sentences.size) {
            val nextSentence = sentences[streamedSentenceCount].trim()
            streamedSentenceCount += 1
            if (nextSentence.isNotBlank()) {
                val interrupt = !hasQueuedFirstSentence
                hasQueuedFirstSentence = true
                enqueueSpeech(nextSentence, interrupt)
            }
        }
        if (!isLoading) {
            streamingSpeechActive = false
        }
    }

    LaunchedEffect(assistantCount, lastAssistantRaw, isLoading) {
        if (isLoading) {
            hadStartedLoading = true
            if (isStreamingAssistantReply) {
                requestErrorText = null
            }
        } else if (hadStartedLoading) {
            hadStartedLoading = false
            if (!awaitingResponse && pendingVoicePrompt.isBlank()) {
                return@LaunchedEffect
            }
            if (hasNewAssistantReply && lastAssistantRaw.isNotBlank()) {
                awaitingResponse = false
                pendingVoicePrompt = ""
                requestErrorText = null
                if (lastAssistantRaw != lastLoggedAssistantRaw) {
                    lastLoggedAssistantRaw = lastAssistantRaw
                    val shortReply = sanitizeAvaTextForTts(lastAssistantRaw).ifBlank { lastAssistantRaw }
                    recordDashboardEvent("Ответ", shortReply)
                }
            } else {
                // Короткая пауза на случай, если последнее сообщение допишется на следующем кадре
                delay(250L)
                val latestAssistant = currentChatHistory.filter { it.sender != "user" }
                val latestRaw = latestAssistant.lastOrNull()?.content.orEmpty()
                val gotNewReply =
                    latestAssistant.size > sentAssistantCount ||
                        (latestAssistant.isNotEmpty() && latestRaw != sentAssistantRaw)
                if (gotNewReply && latestRaw.isNotBlank()) {
                    awaitingResponse = false
                    pendingVoicePrompt = ""
                    requestErrorText = null
                } else {
                    awaitingResponse = false
                    requestErrorText = currentErrorMessage?.trim()?.takeIf { it.isNotEmpty() }
                        ?: "Не удалось получить ответ от API. Проверьте сеть, ключ и адрес прокси."
                }
            }
        } else if (awaitingResponse && hasNewAssistantReply && lastAssistantRaw.isNotBlank()) {
            awaitingResponse = false
            pendingVoicePrompt = ""
            requestErrorText = null
        } else if (activeErrorText != null && hasNewAssistantReply && lastAssistantRaw.isNotBlank()) {
            requestErrorText = null
        }
    }

    LaunchedEffect(activeRequestToken, awaitingResponse, isSearchingWeb, isStreamingAssistantReply, isAutopilotMode) {
        if (activeRequestToken > 0 && awaitingResponse && !isSearchingWeb && !isStreamingAssistantReply) {
            val timeoutMs = if (isAutopilotMode) 30_000L else 12_000L
            val timeoutSec = (timeoutMs / 1000L).toInt()
            delay(timeoutMs)
            if (awaitingResponse) {
                val latestAssistant = currentChatHistory.filter { it.sender != "user" }
                val latestRaw = latestAssistant.lastOrNull()?.content.orEmpty()
                val gotNewReply =
                    latestAssistant.size > sentAssistantCount ||
                        (latestAssistant.isNotEmpty() && latestRaw != sentAssistantRaw)
                if (!gotNewReply || latestRaw.isBlank()) {
                    awaitingResponse = false
                    pendingVoicePrompt = ""
                    hadStartedLoading = false
                    if (!currentIsAutopilotMode && currentIsLoading) {
                        runCatching { currentOnCancelMessage() }
                    }
                    val rawErr = currentErrorMessage?.trim().orEmpty()
                    requestErrorText = if (rawErr.isNotEmpty() && !isFalseAccessibilityErrorText(rawErr, context)) {
                        rawErr
                    } else {
                        "Сервер не ответил за ${timeoutSec} сек. Проверьте интернет, ключ API или адрес прокси — и попробуйте ещё раз."
                    }
                }
            }
        }
    }

    LaunchedEffect(isSpeaking) {
        if (isSpeaking) {
            wasSpeaking = true
        } else if (wasSpeaking) {
            wasSpeaking = false
            if (continueConversationEnabled &&
                !AvaFastChatPrefs.isInQuietHoursNow(context) &&
                !isLoading &&
                !awaitingResponse &&
                !isVoiceListening &&
                !isTextInputVisible &&
                !isMacroRunning &&
                !autopilotState.isRunning &&
                macroFailurePair == null &&
                !autopilotState.wasStoppedByUser &&
                !showAutopilotCorrectionCard
            ) {
                delay(450L)
                if (currentContinueConversation &&
                    !AvaFastChatPrefs.isInQuietHoursNow(context) &&
                    !currentIsSpeaking &&
                    !currentIsLoading &&
                    !awaitingResponse &&
                    !isVoiceListening &&
                    !isTextInputVisible &&
                    !isMacroRunning &&
                    !currentAutopilotRunning &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    startRussianVoiceInput()
                }
            }
        }
    }

    val isWaitingOrGenerating = (isLoading || awaitingResponse) && activeErrorText == null
    LaunchedEffect(isWaitingOrGenerating) {
        if (isWaitingOrGenerating) {
            elapsedThinkingSeconds = 0
            while (true) {
                delay(1000L)
                elapsedThinkingSeconds += 1
            }
        } else {
            elapsedThinkingSeconds = 0
            if (activeErrorText != null) {
                pendingVoicePrompt = ""
            }
        }
    }

    val timerSuffix = if (elapsedThinkingSeconds > 0) " ${elapsedThinkingSeconds}с" else ""

    val statusText =
        when {
            autopilotState.isRunning || isMacroRunning -> stringResource(R.string.ava_mode_autopilot)
            autopilotState.isRecordingMacro -> "Запись"
            isVoiceListening -> "Слушаю..."
            isCheckingWeather -> "Погода…"
            isSearchingWeb -> "Ищу в сети..."
            isStandbyMode -> "STANDBY"
            activeErrorText != null -> "Ошибка"
            isModelThinking -> "Думаю…$timerSuffix"
            isWaitingForFirstToken -> "Думаю…$timerSuffix"
            isStreamingAssistantReply -> "Отвечаю…$timerSuffix"
            isSpeaking -> stringResource(R.string.ava_status_speaking)
            isLoading -> stringResource(R.string.ava_status_thinking)
            isAutopilotMode -> stringResource(R.string.ava_status_autopilot)
            else -> stringResource(R.string.ava_status_idle)
        }

    val isActive =
        !isStandbyMode && (
            isVoiceListening ||
                isCheckingWeather ||
                isSearchingWeb ||
                isSpeaking ||
                isWaitingOrGenerating ||
                isMacroRunning ||
                autopilotState.isRunning ||
                autopilotState.isRecordingMacro
            )

    // Ключом является сам текст последнего ответа — карточка перерисовывается на каждом чанке стрима
    val lastAssistantText =
        remember(lastAssistantRaw) {
            lastAssistantRaw
                .replace(AvaClosedThinkRegex, "")
                .replace(AvaUnclosedThinkRegex, "")
                .replace(AvaHtmlTagRegex, " ")
                .replace(AvaWhitespaceRegex, " ")
                .trim()
        }

    val cardHint =
        when {
            isMacroRunning && macroTotalSteps > 0 -> "Макрос • шаг $macroStepIndex/$macroTotalSteps"
            isMacroRunning -> "Макрос • выполнение"
            autopilotState.isRunning -> "Автопилот • шаг ${autopilotState.currentStepIndex}"
            isVoiceListening -> "Слушаю русскую речь..."
            isCheckingWeather -> "Получаю прогноз погоды…"
            isSearchingWeb -> "Поиск в интернете…$timerSuffix"
            autopilotState.isRecordingMacro -> "Запоминаю алгоритм..."
            activeErrorText != null -> "Ошибка запроса"
            isModelThinking -> "Размышляю…$timerSuffix"
            isWaitingForFirstToken -> "Думаю…$timerSuffix"
            isStreamingAssistantReply && isFastResponseEnabled -> "Отвечаю…$timerSuffix"
            isStreamingAssistantReply -> "AVA отвечает…$timerSuffix"
            localAssistantReply != null && !localAssistantHint.isNullOrBlank() -> localAssistantHint!!
            isSpeaking -> "AVA отвечает..."
            isAutopilotMode -> "Режим Автопилота"
            isFastResponseEnabled -> "В сети • Быстрый режим"
            else -> "В сети • Готова помочь"
        }

    val cardMessage =
        when {
            isVoiceListening && liveTranscript.isNotBlank() -> liveTranscript
            isVoiceListening -> "Говорите..."
            isMacroRunning -> macroStatusText.ifBlank { "Выполняю макрос..." }
            autopilotState.isRunning || autopilotState.isRecordingMacro ->
                effectiveAutopilotStatusText.ifBlank { "Выполняю..." }
            activeErrorText != null -> activeErrorText
            isCheckingWeather -> localAssistantReply ?: "Проверяю погоду…"
            isSearchingWeb && pendingVoicePrompt.isNotBlank() ->
                "«$pendingVoicePrompt»\nИщу в сети…"
            isSearchingWeb -> "Ищу в сети…"
            isWaitingForFirstToken && pendingVoicePrompt.isNotBlank() ->
                "«$pendingVoicePrompt»\nФормирую ответ…"
            isWaitingForFirstToken -> "Формирую ответ…"
            isModelThinking && lastAssistantText.isBlank() -> "Подбираю ответ…"
            !localAssistantReply.isNullOrBlank() -> localAssistantReply!!
            lastAssistantText.isNotBlank() -> lastAssistantText
            else -> "Чем я могу помочь?"
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A2942), Color(0xFF0C1426), AvaBgDeepBlue),
                        radius = 1200f
                    )
                )
    ) {
        // 1. Лёгкая анимированная сфера Jarvis (вместо MP4/3D-аватара)
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AvaJarvisCoreOrb(
                isActive = isActive,
                isSpeaking = isSpeaking,
                isListening = isVoiceListening,
                modifier = Modifier.size(230.dp)
            )
        }

        // Мягкая виньетка сверху и снизу для читаемости стеклянных виджетов
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xAA050914),
                            0.24f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1.0f to Color(0xF2050914)
                        )
                    )
        )

        // 2. Плавающий интерфейс поверх аватара
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Верхняя плавающая капсула
            AvaTopStatusHeader(
                statusText = statusText,
                isActive = isActive,
                isLiveMode = continueConversationEnabled,
                onSettingsClick = onSettingsClick ?: onSwitchToFullChat,
                onPipClick = onPipClick ?: onVoiceButtonClick
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Компактная шапка живого дашборда: приветствие + телеметрия Android и кэшированная погода
            AvaDashboardTelemetryHeader(
                greeting = dashboardTelemetry.greeting,
                batteryPercent = dashboardTelemetry.batteryPercent,
                isCharging = dashboardTelemetry.isCharging,
                networkType = dashboardTelemetry.networkType,
                freeStorage = dashboardTelemetry.freeStorage,
                ramPercent = dashboardTelemetry.ramPercent,
                cachedWeather = dashboardTelemetry.cachedWeather
            )

            // Свободная центральная зона для сферы AVA
            Spacer(modifier = Modifier.weight(1f))

            // Компактный мини-лог последних 3 событий под сферой
            AvaMiniEventLogCard(
                events = recentEvents,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )

            // Карточка обучения при сбое или остановке голосового макроса (Этап 4)
            AnimatedVisibility(visible = macroFailurePair != null) {
                macroFailurePair?.let { (macroTitle, result) ->
                    Column {
                        AvaMacroFailureCorrectionCard(
                            macroTitle = macroTitle,
                            result = result,
                            value = macroCorrectionDraft,
                            onValueChange = { macroCorrectionDraft = it },
                            onDismiss = {
                                macroCorrectionDraft = ""
                                macroFailurePair = null
                                runCatching { AvaAutopilotStateHolder.clearStoppedPrompt() }
                            },
                            onSave = {
                                val text = macroCorrectionDraft.trim()
                                if (text.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        "Опишите, как сделать правильно",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    scope.launch {
                                        AvaLearningMemoryManager.saveCorrectionRule(
                                            context = context,
                                            situation = buildMacroFailureSituation(macroTitle, result),
                                            correctAction = text
                                        )
                                        macroCorrectionDraft = ""
                                        macroFailurePair = null
                                        runCatching { AvaAutopilotStateHolder.clearStoppedPrompt() }
                                        Toast.makeText(
                                            context,
                                            "Правило сохранено в память AVA",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // Карточка обучения после нажатия «Стоп» или «Исправить» (Этап 4)
            AnimatedVisibility(visible = (autopilotState.wasStoppedByUser || showAutopilotCorrectionCard) && macroFailurePair == null) {
                Column {
                    AvaCorrectionGlassCard(
                        value = correctionDraft,
                        onValueChange = { correctionDraft = it },
                        onSave = {
                            val text = correctionDraft.trim()
                            scope.launch {
                                if (text.isNotEmpty()) {
                                    val situation = autopilotState.lastStoppedContext.ifBlank {
                                        lastScenarioText.ifBlank { "Последний сценарий AVA" }
                                    }
                                    AvaLearningMemoryManager.saveCorrectionRule(
                                        context = context,
                                        situation = situation,
                                        correctAction = text
                                    )
                                    Toast.makeText(
                                        context,
                                        "Правило сохранено в память AVA",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                correctionDraft = ""
                                showAutopilotCorrectionCard = false
                                AvaAutopilotStateHolder.clearStoppedPrompt()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Компактная карточка статуса последнего сценария (в стиле Jarvis)
            val hasLastScenario =
                effectiveAutopilotStoppedContext.isNotBlank() ||
                    (lastScenarioText.isNotBlank() && !lastScenarioDismissed)
            AnimatedVisibility(
                visible = hasLastScenario &&
                    !autopilotState.isRunning &&
                    !isMacroRunning &&
                    !autopilotState.wasStoppedByUser &&
                    !showAutopilotCorrectionCard &&
                    macroFailurePair == null
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC0E1A2E),
                    border = BorderStroke(1.dp, AvaCyanGlow.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Последний сценарий",
                                style = MaterialTheme.typography.labelSmall,
                                color = AvaGoldGlow,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = lastScenarioText.ifBlank {
                                    effectiveAutopilotStatusText.ifBlank { effectiveAutopilotStoppedContext }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0),
                                maxLines = 2
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AvaCyanGlow.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AvaCyanGlow.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable {
                                    val macro = lastExecutedMacro
                                    if (macro != null) {
                                        runVoiceMacro(macro)
                                    } else {
                                        val repeatText = lastLocalCommandText
                                            .ifBlank { effectiveAutopilotStoppedContext }
                                            .ifBlank { effectiveAutopilotStatusText }
                                        if (repeatText.isNotBlank()) {
                                            submitPromptToChat(repeatText)
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = "Повторить",
                                    color = AvaCyanGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AvaGoldGlow.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AvaGoldGlow.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable {
                                    val macro = lastExecutedMacro
                                    if (macro != null) {
                                        macroCorrectionDraft = ""
                                        macroFailurePair = macro.title to MacroExecutionResult(
                                            succeeded = false,
                                            message = lastScenarioText.ifBlank {
                                                effectiveAutopilotStatusText.ifBlank { "Поправка к последнему сценарию" }
                                            },
                                            failedStepDescription = effectiveAutopilotStoppedContext.ifBlank { null },
                                            targetPackage = macro.targetPackage
                                        )
                                    } else {
                                        correctionDraft = ""
                                        showAutopilotCorrectionCard = true
                                    }
                                }
                            ) {
                                Text(
                                    text = "Исправить",
                                    color = AvaGoldGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "Ок",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFB6C2D9),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
                                        lastScenarioDismissed = true
                                        showAutopilotCorrectionCard = false
                                        AvaAutopilotStateHolder.clearStoppedPrompt()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Плавающая стеклянная карточка диалога / статуса шага
            AvaGlassDialogCard(
                hint = cardHint,
                message = cardMessage,
                isBusy = isWaitingForFirstToken || isStreamingAssistantReply || isModelThinking,
                isRunningAutopilot = autopilotState.isRunning || isMacroRunning,
                failedMacroResult = lastFailedMacroResult,
                onFixStepClick = if (lastFailedMacroId != null && lastFailedMacroResult != null) {
                    {
                        editMacroTarget = lastFailedMacroId!! to lastFailedMacroResult?.failedStepIndex
                    }
                } else {
                    null
                },
                onStopClick = {
                    if (isMacroRunning) {
                        activeMacroRunner?.cancel()
                    }
                    AvaAutopilotStateHolder.requestStop()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Быстрые команды-чипсы, когда AVA свободна и клавиатура закрыта
            val showQuickCommandChips =
                !isActive &&
                    !isTextInputVisible &&
                    macroFailurePair == null &&
                    !autopilotState.wasStoppedByUser &&
                    !showAutopilotCorrectionCard
            AnimatedVisibility(
                visible = showQuickCommandChips,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                val quickCommands = remember {
                    listOf(
                        "Что на экране?",
                        "Найди в сети",
                        "Какие макросы?",
                        "Помоги с текстом"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    quickCommands.forEach { command ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC11192B),
                            border = BorderStroke(1.dp, AvaCyanGlow.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { submitPromptToChat(command) }
                        ) {
                            Text(
                                text = command,
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Тонкая светящаяся голосовая волна (Cyan + Purple + Gold)
            AvaVoiceWaveVisualizer(
                isAnimating = isActive,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Ряд быстрых действий (Pills)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                AvaQuickActionPill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Навыки",
                    selected = showSkillsDialog,
                    onClick = { showSkillsDialog = true }
                )
                AvaQuickActionPill(
                    icon = Icons.Outlined.DesktopWindows,
                    label = if (isAutopilotMode) "Автопилот ✓" else "Экран",
                    selected = isAutopilotMode,
                    onClick = { onToggleAutopilotMode(!isAutopilotMode) }
                )
                AvaQuickActionPill(
                    icon = Icons.Outlined.Repeat,
                    label = if (autopilotState.isRecordingMacro) "Стоп запись" else "Запись",
                    selected = autopilotState.isRecordingMacro,
                    onClick = {
                        if (autopilotState.isRecordingMacro) {
                            scope.launch {
                                AvaMacroRecorder.stopAndSave(context, "Сценарий AVA", "")
                            }
                        } else {
                            AvaMacroRecorder.startRecording(context)
                        }
                    }
                )
                AvaQuickActionPill(
                    icon = Icons.Outlined.PhotoCamera,
                    label = "Чат",
                    selected = false,
                    onClick = onSwitchToFullChat
                )
                AvaQuickActionPill(
                    icon = Icons.Rounded.AttachFile,
                    label = "Файл",
                    selected = attachedFiles.isNotEmpty(),
                    onClick = { filePickerLauncher.launch(supportedMimeTypes) }
                )
            }

            if (showSkillsDialog) {
                val approvedMacros = remember(macroList) {
                    macroList.filterNot { it.isDraft }
                }
                AvaSkillsGridDialog(
                    approvedMacros = approvedMacros,
                    onDismiss = { showSkillsDialog = false },
                    onRunCommand = { cmd ->
                        showSkillsDialog = false
                        if (cmd.endsWith("...")) {
                            isTextInputVisible = true
                            currentOnUserMessageChange(TextFieldValue(cmd.removeSuffix("...") + " "))
                        } else {
                            submitPromptToChat(cmd)
                        }
                    },
                    onRunMacro = { macro ->
                        showSkillsDialog = false
                        runVoiceMacro(macro)
                    }
                )
            }

            editMacroTarget?.let { (macroId, failedStepIdx) ->
                MacroExplorerDialog(
                    onDismiss = { editMacroTarget = null },
                    initialMacroIdToEdit = macroId,
                    initialFailedStepIndex = failedStepIdx
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedVisibility(
                visible = attachedFiles.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Column {
                    AvaAttachedFilesStrip(
                        files = attachedFiles,
                        onRemoveFile = { file -> attachedFiles = attachedFiles.filterNot { it.uri == file.uri } }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Выезжающая стеклянная строка ввода текста
            AnimatedVisibility(
                visible = isTextInputVisible,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Column {
                    AvaGlassTextInputBar(
                        value = userMessage,
                        onValueChange = onUserMessageChange,
                        isAutopilotMode = isAutopilotMode,
                        onSend = {
                            if (userMessage.text.isNotBlank() && !isLoading) {
                                submitPromptToChat(
                                    rawText = userMessage.text,
                                    clearFieldAfterDirectSend = true
                                )
                                isTextInputVisible = false
                            }
                        },
                        onClose = { isTextInputVisible = false }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Нижний стеклянный док управления
            AvaBottomGlassDock(
                isListening = isActive,
                isKeyboardOpen = isTextInputVisible,
                isLoading = isLoading || isSearchingWeb || autopilotState.isRunning || isMacroRunning,
                attachedCount = attachedFiles.size,
                onAttachClick = { filePickerLauncher.launch(supportedMimeTypes) },
                onMicClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    isTextInputVisible = false
                    if (isMacroRunning) {
                        activeMacroRunner?.cancel()
                        AvaAutopilotStateHolder.requestStop()
                    } else if (autopilotState.isRunning) {
                        AvaAutopilotStateHolder.requestStop()
                    } else if (isLoading || isSearchingWeb) {
                        activeRequestToken += 1
                        isSearchingWeb = false
                        awaitingResponse = false
                        hadStartedLoading = false
                        pendingVoicePrompt = ""
                        requestErrorText = null
                        streamingSpeechActive = false
                        streamedSentenceCount = 0
                        hasQueuedFirstSentence = false
                        if (isLoading) {
                            onCancelMessage()
                        }
                    } else if (isVoiceListening) {
                        speechRecognizer?.stopListening()
                        isVoiceListening = false
                    } else {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            startRussianVoiceInput()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                onKeyboardClick = { isTextInputVisible = !isTextInputVisible }
            )
        }
    }
}

@Composable
private fun AvaTopStatusHeader(
    statusText: String,
    isActive: Boolean,
    isLiveMode: Boolean = false,
    onSettingsClick: () -> Unit,
    onPipClick: () -> Unit
) {
    val borderBrush =
        Brush.horizontalGradient(
            listOf(AvaGoldGlow.copy(alpha = 0.7f), AvaCyanGlow.copy(alpha = 0.7f))
        )

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .shadow(12.dp, CircleShape, ambientColor = AvaCyanGlow, spotColor = AvaGoldGlow),
            shape = CircleShape,
            color = AvaGlassFill,
            border = BorderStroke(1.dp, borderBrush)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isActive) AvaCyanGlow else AvaGoldGlow)
                )
                Text(
                    text = "AVA • $statusText",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                if (isLiveMode) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AvaStopRed.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, AvaStopRed.copy(alpha = 0.75f))
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color(0xFFFCA5A5),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvaGlassCircleButton(icon = Icons.Rounded.Tune, onClick = onSettingsClick)
            AvaGlassCircleButton(icon = Icons.Rounded.PictureInPictureAlt, onClick = onPipClick)
        }
    }
}

@Composable
private fun AvaGlassCircleButton(icon: ImageVector, onClick: () -> Unit) {
    Surface(
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
        shape = CircleShape,
        color = AvaGlassFill,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AvaGlassDialogCard(
    hint: String,
    message: String,
    isBusy: Boolean = false,
    isRunningAutopilot: Boolean,
    failedMacroResult: MacroExecutionResult? = null,
    onFixStepClick: (() -> Unit)? = null,
    onStopClick: () -> Unit
) {
    val borderBrush =
        Brush.linearGradient(
            listOf(
                AvaGoldGlow.copy(alpha = 0.5f),
                Color.White.copy(alpha = 0.12f),
                AvaCyanGlow.copy(alpha = 0.5f)
            )
        )

    Surface(
        modifier = Modifier.fillMaxWidth(0.9f),
        shape = RoundedCornerShape(18.dp),
        color = AvaGlassFill,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isBusy) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(AvaCyanGlow)
                            )
                        }
                        Text(
                            text = hint,
                            color = if (isBusy) AvaCyanGlow else Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            fontWeight = if (isBusy) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                    Text(
                        text = message,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isRunningAutopilot) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AvaStopRed,
                        modifier = Modifier.clickable(onClick = onStopClick)
                    ) {
                        Text(
                            text = "Стоп",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (failedMacroResult != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    failedMacroResult.stepOutcomes.forEach { outcome: MacroStepOutcome ->
                        val mark = if (outcome.succeeded) "✅" else "❌"
                        val textColor = if (outcome.succeeded) Color(0xFF94A3B8) else Color(0xFFFCA5A5)
                        Text(
                            text = "$mark Шаг ${outcome.stepIndex}: ${outcome.description}",
                            color = textColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onFixStepClick != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AvaGoldGlow.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, AvaGoldGlow.copy(alpha = 0.75f)),
                            modifier = Modifier.clickable(onClick = onFixStepClick)
                        ) {
                            Text(
                                text = "Исправить шаг",
                                color = AvaGoldGlow,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvaCorrectionGlassCard(
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(0.92f),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xD91A160B),
        border = BorderStroke(1.dp, AvaGoldGlow.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = "Поправка для обучения AVA...",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(AvaGoldGlow),
                    maxLines = 2
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AvaGoldGlow,
                modifier = Modifier.clickable(onClick = onSave)
            ) {
                Text(
                    text = "Запомнить",
                    color = AvaBgDeepBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AvaMacroFailureCorrectionCard(
    macroTitle: String,
    result: MacroExecutionResult,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val wasStopped = result.message.contains("Остановлено", ignoreCase = true)
    Surface(
        modifier = Modifier.fillMaxWidth(0.95f),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE611192B),
        border = BorderStroke(1.dp, AvaGoldGlow.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (wasStopped) "Макрос остановлен" else "Сбой макроса",
                        color = AvaGoldGlow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = macroTitle + if (!result.targetPackage.isNullOrBlank()) " · ${result.targetPackage}" else "",
                        color = AvaCyanGlow,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (!result.failedStepDescription.isNullOrBlank()) {
                Text(
                    text = result.failedStepDescription,
                    color = Color(0xFFFDE68A),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = result.message,
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(AvaBgDeepBlue.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF2B3B58), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Как сделать правильно?",
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 12.sp
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(AvaGoldGlow),
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AvaGoldGlow,
                    modifier = Modifier.clickable(onClick = onSave)
                ) {
                    Text(
                        text = "Запомнить",
                        color = AvaBgDeepBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Безопасное дублирование статуса шага/ошибки макроса в AvaAutopilotStateHolder.
 * Поскольку исходник AvaAutopilotStateHolder не был передан в контекст, вызов
 * известных методов выполняется безопасно через reflection без риска падения,
 * если сервис Accessibility выключен или сигнатуры отличаются.
 */
private fun tryMirrorMacroStatusToAutopilot(
    isRunning: Boolean,
    stepIndex: Int,
    statusText: String,
    wasStopped: Boolean,
    stoppedContext: String
) {
    runCatching {
        val methods = AvaAutopilotStateHolder.javaClass.methods
        if (isRunning) {
            methods.firstOrNull {
                it.name in setOf("updateProgress", "updateStep", "setStepStatus") &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    it.parameterTypes[1] == String::class.java
            }?.invoke(AvaAutopilotStateHolder, stepIndex, statusText)
                ?: methods.firstOrNull {
                    it.name in setOf("updateStatus", "setStatusText", "setStatus") &&
                        it.parameterTypes.size == 1 &&
                        it.parameterTypes[0] == String::class.java
                }?.invoke(AvaAutopilotStateHolder, statusText)
        } else if (wasStopped) {
            methods.firstOrNull {
                it.name in setOf("markStopped", "onStopped", "setStopped", "reportStopped", "fail", "finishWithError") &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0] == String::class.java &&
                    it.parameterTypes[1] == String::class.java
            }?.invoke(AvaAutopilotStateHolder, statusText, stoppedContext)
                ?: methods.firstOrNull {
                    it.name in setOf("markStopped", "onStopped", "setStopped", "updateStatus", "setStatus") &&
                        it.parameterTypes.size == 1 &&
                        it.parameterTypes[0] == String::class.java
                }?.invoke(AvaAutopilotStateHolder, statusText)
        } else {
            methods.firstOrNull {
                it.name in setOf("finish", "markCompleted", "onCompleted", "complete", "updateStatus", "setStatus") &&
                    it.parameterTypes.size == 1 &&
                    it.parameterTypes[0] == String::class.java
            }?.invoke(AvaAutopilotStateHolder, statusText)
        }
    }
}

@Composable
private fun AvaVoiceWaveVisualizer(
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avaWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec =
            infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
        label = "avaWavePhase"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val activePhase = if (isAnimating) phase else 0f

        val waves =
            listOf(
                Triple(AvaCyanGlow, 1.0f, 0f),
                Triple(AvaPurpleAccent, 0.75f, 1.8f),
                Triple(AvaGoldGlow, 0.6f, 3.4f)
            )

        waves.forEach { (color, ampScale, phaseOffset) ->
            val path = Path()
            val step = 4f
            var x = 0f
            while (x <= width) {
                val normX = (x / width) * 2f - 1f
                val envelope = (1f - normX * normX).coerceIn(0f, 1f)
                val amplitude =
                    (height * 0.42f) * ampScale * envelope * (if (isAnimating) 1f else 0.16f)
                val y = centerY + sin(normX * 4.5f + activePhase + phaseOffset) * amplitude
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }

            drawPath(
                path = path,
                brush =
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, color.copy(alpha = 0.85f), color, Color.Transparent)
                    ),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun AvaQuickActionPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) AvaCyanGlow else Color.White.copy(alpha = 0.18f)
    Surface(
        modifier =
            Modifier
                .clip(CircleShape)
                .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) Color(0xCC112A3A) else AvaGlassFill,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) AvaCyanGlow else Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (selected) AvaCyanGlow else Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AvaGlassTextInputBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isAutopilotMode: Boolean,
    onSend: () -> Unit,
    onClose: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val borderBrush =
        Brush.horizontalGradient(
            listOf(AvaCyanGlow.copy(alpha = 0.65f), AvaGoldGlow.copy(alpha = 0.65f))
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = AvaGlassFill,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.text.isEmpty()) {
                    Text(
                        text = if (isAutopilotMode) "Цель для автопилота..." else "Написать AVA...",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(AvaCyanGlow),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions =
                        KeyboardActions(
                            onSend = {
                                keyboardController?.hide()
                                onSend()
                            }
                        )
                )
            }

            IconButton(
                onClick = {
                    keyboardController?.hide()
                    onSend()
                },
                enabled = value.text.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = "Отправить",
                    tint = if (value.text.isNotBlank()) AvaCyanGlow else Color.White.copy(alpha = 0.3f)
                )
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Закрыть",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AvaBottomGlassDock(
    isListening: Boolean,
    isKeyboardOpen: Boolean,
    isLoading: Boolean,
    attachedCount: Int,
    onAttachClick: () -> Unit,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit
) {
    val micRingBrush = Brush.sweepGradient(listOf(AvaCyanGlow, AvaGoldGlow, AvaCyanGlow))

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(84.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            shape = CircleShape,
            color = AvaGlassFill,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onAttachClick) {
                    BadgedBox(
                        badge = {
                            if (attachedCount > 0) {
                                Badge(
                                    containerColor = AvaGoldGlow,
                                    contentColor = AvaBgDeepBlue
                                ) {
                                    Text(
                                        text = attachedCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "Прикрепить файлы",
                            tint = if (attachedCount > 0) AvaGoldGlow else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(onClick = onKeyboardClick) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Ввод текста",
                        tint = if (isKeyboardOpen) AvaCyanGlow else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Центральная светящаяся кнопка микрофона / стопа
        Box(
            modifier =
                Modifier
                    .size(76.dp)
                    .shadow(
                        elevation = if (isListening) 20.dp else 8.dp,
                        shape = CircleShape,
                        ambientColor = AvaGoldGlow,
                        spotColor = AvaCyanGlow
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (isLoading) {
                                listOf(AvaStopRed.copy(alpha = 0.55f), Color(0xFF2B1116))
                            } else {
                                listOf(
                                    AvaGoldGlow.copy(alpha = 0.35f),
                                    AvaCyanGlow.copy(alpha = 0.25f),
                                    Color(0xFF142136)
                                )
                            }
                        )
                    )
                    .border(2.dp, micRingBrush, CircleShape)
                    .clickable(onClick = onMicClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLoading) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isLoading) "Стоп" else "Микрофон",
                tint = if (isLoading) Color.White else AvaGoldGlow,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

data class AvaAttachedFile(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long
)

private fun resolveAvaAttachedFile(context: Context, uri: Uri): AvaAttachedFile {
    var displayName = "document"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIndex != -1) displayName = cursor.getString(nameIndex) ?: displayName
            if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
        }
    }
    val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return AvaAttachedFile(uri = uri, name = displayName, mimeType = mimeType, sizeBytes = size)
}

private fun formatAvaFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format("%.1f МБ", bytes / (1024f * 1024f))
        bytes >= 1024 -> "${bytes / 1024} КБ"
        else -> "$bytes Б"
    }
}

@Composable
private fun AvaAttachedFilesStrip(
    files: List<AvaAttachedFile>,
    onRemoveFile: (AvaAttachedFile) -> Unit
) {
    val borderBrush = Brush.horizontalGradient(
        listOf(AvaGoldGlow.copy(alpha = 0.55f), AvaCyanGlow.copy(alpha = 0.55f))
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        files.forEach { file ->
            val fileIcon = remember(file.name, file.mimeType) {
                val lower = file.name.lowercase()
                when {
                    lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z") ||
                        file.mimeType.contains("zip") -> Icons.Rounded.FolderZip
                    lower.endsWith(".pdf") || file.mimeType.contains("pdf") -> Icons.Rounded.PictureAsPdf
                    file.mimeType.startsWith("image/") || lower.endsWith(".jpg") ||
                        lower.endsWith(".jpeg") || lower.endsWith(".png") -> Icons.Rounded.Image
                    else -> Icons.Rounded.Description
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AvaGlassFill,
                border = BorderStroke(1.dp, borderBrush)
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(fileIcon, contentDescription = null, tint = AvaGoldGlow, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.widthIn(max = 150.dp)) {
                        Text(
                            text = file.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (file.sizeBytes > 0) {
                            Text(
                                text = formatAvaFileSize(file.sizeBytes),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 10.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).clickable { onRemoveFile(file) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Удалить файл",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun AvaJarvisCoreOrb(
    isActive: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "jarvisOrb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 4500 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvisOrbAngle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = if (isSpeaking || isListening) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 900 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jarvisOrbPulse"
    )

    val coreColor = when {
        isListening -> AvaGoldGlow
        isSpeaking -> AvaCyanGlow
        isActive -> AvaPurpleAccent
        else -> AvaCyanGlow.copy(alpha = 0.72f)
    }

    Canvas(modifier = modifier) {
        val r = (size.minDimension / 2f) * pulse
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coreColor.copy(alpha = 0.36f), coreColor.copy(alpha = 0.08f), Color.Transparent),
                center = center,
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = center
        )

        drawArc(
            color = AvaCyanGlow.copy(alpha = if (isActive) 0.85f else 0.45f),
            startAngle = angle,
            sweepAngle = 220f,
            useCenter = false,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - r * 0.78f, center.y - r * 0.78f),
            size = androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f)
        )

        drawArc(
            color = AvaGoldGlow.copy(alpha = if (isActive) 0.9f else 0.5f),
            startAngle = -angle * 1.25f,
            sweepAngle = 150f,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - r * 0.58f, center.y - r * 0.58f),
            size = androidx.compose.ui.geometry.Size(r * 1.16f, r * 1.16f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), coreColor, Color(0xFF0A1426)),
                center = center,
                radius = r * 0.34f
            ),
            radius = r * 0.34f,
            center = center
        )
    }
}

private fun normalizeLocalCommand(raw: String): String =
    raw.trim()
        .lowercase()
        .replace(Regex("[«»\"'.,!?;:()]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun matchApprovedMacroLocal(
    macros: List<SavedMacroRecord>,
    rawText: String
): SavedMacroRecord? {
    val needle = normalizeLocalCommand(rawText)
    if (needle.length < 2) return null
    val approved = macros.filter { !it.isDraft && it.voiceTrigger.isNotBlank() }
    // 1. Точное совпадение триггера
    approved.firstOrNull { normalizeLocalCommand(it.voiceTrigger) == needle }?.let { return it }
    // 2. Произнесённая фраза содержит триггер (предпочитаем самый длинный триггер)
    approved
        .map { it to normalizeLocalCommand(it.voiceTrigger) }
        .filter { (_, trig) -> trig.length >= 3 && needle.contains(trig) }
        .maxByOrNull { (_, trig) -> trig.length }
        ?.let { return it.first }
    // 3. Триггер содержит фразу (только для достаточно длинных фраз, чтобы избежать ложных срабатываний)
    if (needle.length >= 5) {
        approved
            .firstOrNull { normalizeLocalCommand(it.voiceTrigger).contains(needle) }
            ?.let { return it }
    }
    return null
}

private val OPEN_APP_PREFIX_REGEX = Regex(
    "^(?:(?:ава|ava|эй|привет|пожалуйста)\\s+)*(?:открой|открыть|запусти|запустить|включи|перейди в|open|launch)\\s+(.+)$",
    RegexOption.IGNORE_CASE
)

private fun extractOpenAppQuery(rawText: String): String? {
    val lower = rawText.trim().lowercase()
    // Не перехватываем составные команды для автопилота/LLM
    if (lower.contains(",") || lower.contains(";") || lower.contains(" и ")) return null
    val normalized = normalizeLocalCommand(rawText)
    val match = OPEN_APP_PREFIX_REGEX.matchEntire(normalized) ?: return null
    val target = match.groupValues[1]
        .replace(Regex("\\s+(?:пожалуйста|приложение|программу|апп)$"), "")
        .replace(Regex("^(?:приложение|программу|апп)\\s+"), "")
        .trim()
    if (target.length < 2 || target.split(" ").size > 4) return null
    return target
}

private fun matchInstalledAppLocal(
    apps: List<ScannedAppRecord>,
    aliases: Map<String, List<String>>,
    query: String
): ScannedAppRecord? {
    val q = normalizeLocalCommand(query)
    if (q.length < 2) return null
    val active = apps.filterNot { it.isExcluded || it.packageName.isBlank() }
    if (active.isEmpty()) return null

    // 0. Сначала точное совпадение в синонимах (например, «телега» -> org.telegram.messenger)
    val aliasPackage = aliases.entries.firstOrNull { (pkg, words) ->
        active.any { it.packageName == pkg } &&
            words.any { normalizeLocalCommand(it) == q }
    }?.key
    if (aliasPackage != null) {
        active.firstOrNull { it.packageName == aliasPackage }?.let { return it }
    }

    // 1. Точное совпадение названия приложения
    active.firstOrNull { normalizeLocalCommand(it.appName) == q }?.let { return it }
    // 2. Точное совпадение последнего сегмента packageName (например, telegram, chrome)
    active.firstOrNull {
        normalizeLocalCommand(it.packageName.substringAfterLast('.')) == q
    }?.let { return it }
    // 3. Название начинается с запроса
    active
        .filter { normalizeLocalCommand(it.appName).startsWith(q) }
        .minByOrNull { it.appName.length }
        ?.let { return it }
    // 4. Подстрока в названии приложения
    active
        .filter { normalizeLocalCommand(it.appName).contains(q) }
        .minByOrNull { it.appName.length }
        ?.let { return it }
    // 5. Запрос содержит название приложения (>= 3 символов)
    active
        .filter {
            val name = normalizeLocalCommand(it.appName)
            name.length >= 3 && q.contains(name)
        }
        .maxByOrNull { it.appName.length }
        ?.let { return it }
    return null
}

private data class AvaWeatherCityQuery(
    val apiCity: String,
    val displayName: String,
    val prepositional: String
)

private val AVA_KNOWN_CITIES = listOf(
    Triple("москв", "Moscow", "Москве"),
    Triple("санкт петербург", "Saint Petersburg", "Санкт-Петербурге"),
    Triple("петербург", "Saint Petersburg", "Санкт-Петербурге"),
    Triple("питер", "Saint Petersburg", "Санкт-Петербурге"),
    Triple("спб", "Saint Petersburg", "Санкт-Петербурге"),
    Triple("казан", "Kazan", "Казани"),
    Triple("новосибирск", "Novosibirsk", "Новосибирске"),
    Triple("екатеринбург", "Yekaterinburg", "Екатеринбурге"),
    Triple("нижн новгород", "Nizhny Novgorod", "Нижнем Новгороде"),
    Triple("нижнем новгород", "Nizhny Novgorod", "Нижнем Новгороде"),
    Triple("краснодар", "Krasnodar", "Краснодаре"),
    Triple("сочи", "Sochi", "Сочи"),
    Triple("самар", "Samara", "Самаре"),
    Triple("ростов", "Rostov-on-Don", "Ростове"),
    Triple("уф", "Ufa", "Уфе"),
    Triple("красноярск", "Krasnoyarsk", "Красноярске"),
    Triple("воронеж", "Voronezh", "Воронеже"),
    Triple("перм", "Perm", "Перми"),
    Triple("волгоград", "Volgograd", "Волгограде"),
    Triple("челябинск", "Chelyabinsk", "Челябинске"),
    Triple("омск", "Omsk", "Омске"),
    Triple("владивосток", "Vladivostok", "Владивостоке"),
    Triple("калининград", "Kaliningrad", "Калининграде"),
    Triple("минск", "Minsk", "Минске"),
    Triple("алмат", "Almaty", "Алматы"),
    Triple("астан", "Astana", "Астане"),
    Triple("ташкент", "Tashkent", "Ташкенте"),
    Triple("киев", "Kyiv", "Киеве"),
    Triple("дуба", "Dubai", "Дубае"),
    Triple("стамбул", "Istanbul", "Стамбуле"),
    Triple("лондон", "London", "Лондоне")
)

private val AVA_TIME_DATE_NOISE_REGEX = Regex(
    "(?:код|напиши|создай|переведи|функци|алгоритм|почему|сколько\\s+времени\\s+(?:ехать|лететь|идти|займ|нужно|будет|до))"
)

private fun buildLocalDateTimeReply(rawText: String): String? {
    val normalized = normalizeLocalCommand(rawText)
    if (normalized.isEmpty() || normalized.split(" ").size > 8) return null
    if (rawText.contains(",") || rawText.contains(";")) return null
    if (AVA_TIME_DATE_NOISE_REGEX.containsMatchIn(normalized)) return null

    val ruLocale = Locale("ru", "RU")
    val now = Date()

    val asksTime =
        normalized == "время" ||
            normalized.contains("сколько времени") ||
            normalized.contains("который час") ||
            normalized.contains("текущее время") ||
            normalized.contains("подскажи время") ||
            normalized.contains("скажи время") ||
            normalized.contains("какое время") ||
            normalized.endsWith(" время")

    val asksWeekday =
        normalized.contains("день недели") ||
            normalized.contains("какой сегодня день")

    val asksDate =
        normalized.contains("какое число") ||
            normalized.contains("какое сегодня число") ||
            normalized.contains("какая дата") ||
            normalized.contains("какая сегодня дата") ||
            normalized.contains("сегодняшняя дата") ||
            normalized == "дата" ||
            normalized == "число"

    return when {
        asksTime && (asksDate || asksWeekday) -> {
            val timeStr = SimpleDateFormat("HH:mm", ruLocale).format(now)
            val dateStr = SimpleDateFormat("d MMMM, EEEE", ruLocale).format(now)
            "Сейчас $timeStr, сегодня $dateStr."
        }
        asksTime -> {
            val timeStr = SimpleDateFormat("HH:mm", ruLocale).format(now)
            "Сейчас $timeStr."
        }
        asksDate -> {
            val dateStr = SimpleDateFormat("d MMMM yyyy 'года', EEEE", ruLocale).format(now)
            "Сегодня $dateStr."
        }
        asksWeekday -> {
            val dayStr = SimpleDateFormat("EEEE, d MMMM", ruLocale).format(now)
            "Сегодня $dayStr."
        }
        else -> null
    }
}

private val AVA_WEATHER_TRIGGER_REGEX = Regex(
    "(?:погод[ауеы]?|погодк[ауе]|сколько\\s+градусов|какая\\s+температура|температура\\s+на\\s+улице)"
)
private val AVA_WEATHER_CITY_IN_REGEX = Regex(
    "\\b(?:в|во|для)\\s+([а-яёa-z\\-]+(?:\\s+[а-яёa-z\\-]+)?)",
    RegexOption.IGNORE_CASE
)
private val AVA_WEATHER_NOISE_REGEX = Regex(
    "(?:код|напиши|создай|переведи|функци|приложени|макрос)"
)

private fun extractWeatherCityQuery(
    rawText: String,
    defaultCity: String = AvaFastChatPrefs.DEFAULT_WEATHER_CITY
): AvaWeatherCityQuery? {
    val normalized = normalizeLocalCommand(rawText)
    if (normalized.isEmpty() || normalized.split(" ").size > 8) return null
    if (rawText.contains(",") || rawText.contains(";")) return null
    if (AVA_WEATHER_NOISE_REGEX.containsMatchIn(normalized)) return null
    if (!AVA_WEATHER_TRIGGER_REGEX.containsMatchIn(normalized)) return null

    val inMatch = AVA_WEATHER_CITY_IN_REGEX.find(normalized)
    if (inMatch != null) {
        val candidate = inMatch.groupValues[1]
            .replace(Regex("\\s+(?:сейчас|сегодня|на\\s+улице|пожалуйста)$"), "")
            .trim()
        if (candidate.isNotEmpty() && candidate != "городе" && candidate != "этом городе" && candidate != "улице") {
            AVA_KNOWN_CITIES.firstOrNull { (stem, _, _) ->
                candidate.startsWith(stem)
            }?.let { (_, apiCity, prepositional) ->
                return AvaWeatherCityQuery(
                    apiCity = apiCity,
                    displayName = prepositional,
                    prepositional = prepositional
                )
            }
            val pretty = candidate.replaceFirstChar { it.titlecase(Locale("ru", "RU")) }
            return AvaWeatherCityQuery(
                apiCity = pretty,
                displayName = pretty,
                prepositional = pretty
            )
        }
    }

    val cleanDefault = defaultCity.trim().ifBlank { AvaFastChatPrefs.DEFAULT_WEATHER_CITY }
    val normalizedDefault = cleanDefault.lowercase(Locale("ru", "RU"))
    AVA_KNOWN_CITIES.firstOrNull { (stem, apiCity, _) ->
        normalizedDefault.startsWith(stem) || apiCity.equals(cleanDefault, ignoreCase = true)
    }?.let { (_, apiCity, prepositional) ->
        return AvaWeatherCityQuery(
            apiCity = apiCity,
            displayName = prepositional,
            prepositional = prepositional
        )
    }

    val prettyDefault = cleanDefault.replaceFirstChar { it.titlecase(Locale("ru", "RU")) }
    return AvaWeatherCityQuery(
        apiCity = prettyDefault,
        displayName = prettyDefault,
        prepositional = prettyDefault
    )
}

private suspend fun fetchQuickWeatherReply(
    context: Context,
    query: AvaWeatherCityQuery
): String =
    withContext(Dispatchers.IO) {
        val result = withTimeoutOrNull(4500L) {
            runCatching {
                val encodedCity = URLEncoder.encode(query.apiCity, "UTF-8")
                val url = URL("https://wttr.in/$encodedCity?format=j1&lang=ru")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "AVA-Android/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@runCatching null
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val current = json.optJSONArray("current_condition")?.optJSONObject(0)
                        ?: return@runCatching null
                    val tempRaw = current.optString("temp_C", "").trim()
                    val tempInt = tempRaw.toIntOrNull()
                    val tempFormatted = when {
                        tempInt != null && tempInt > 0 -> "+$tempInt°"
                        tempInt != null -> "$tempInt°"
                        tempRaw.isNotEmpty() -> "$tempRaw°"
                        else -> return@runCatching null
                    }
                    val desc = current.optJSONArray("lang_ru")?.optJSONObject(0)?.optString("value")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: current.optJSONArray("weatherDesc")?.optJSONObject(0)?.optString("value")
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                    val windKmph = current.optString("windspeedKmph", "").toDoubleOrNull()
                    val windMs = windKmph?.let { (it / 3.6).roundToInt() }

                    val shortCached = if (!desc.isNullOrBlank()) {
                        "$tempFormatted ${desc.lowercase(Locale("ru", "RU")).take(16)}"
                    } else {
                        tempFormatted
                    }
                    saveAvaCachedWeather(context, shortCached)

                    buildString {
                        append("В ").append(query.prepositional).append(" сейчас ").append(tempFormatted)
                        if (!desc.isNullOrBlank()) {
                            append(", ").append(desc.lowercase(Locale("ru", "RU")))
                        }
                        if (windMs != null && windMs > 0) {
                            append(", ветер ").append(windMs).append(" м/с")
                        }
                        append(".")
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        result ?: "Не удалось быстро получить погоду за 4 секунды. Проверьте интернет и попробуйте снова."
    }

private const val AVA_DASHBOARD_PREFS = "ava_dashboard_cache"
private const val AVA_KEY_CACHED_WEATHER = "cached_weather_short"

private val AVA_STOP_PHRASES = setOf(
    "помолчи", "молчи", "замолчи", "стоп", "тихо", "тише",
    "хватит", "отбой", "перестань", "пауза"
)

private fun isAvaStopPhrase(rawText: String): Boolean {
    val normalized = normalizeLocalCommand(rawText)
        .replace(Regex("[,.;:!?…]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .removePrefix("ава ")
        .removePrefix("ava ")
        .removeSuffix(" ава")
        .removeSuffix(" ava")
        .trim()
    if (normalized.isEmpty()) return false
    return normalized in AVA_STOP_PHRASES
}

private data class AvaDashboardEvent(
    val time: String,
    val kind: String,
    val detail: String
)

private data class AvaDashboardTelemetry(
    val greeting: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkType: String,
    val freeStorage: String,
    val ramPercent: Int,
    val cachedWeather: String
)

private fun saveAvaCachedWeather(context: Context, shortWeather: String) {
    runCatching {
        context.getSharedPreferences(AVA_DASHBOARD_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(AVA_KEY_CACHED_WEATHER, shortWeather.trim())
            .apply()
    }
}

private fun readAvaCachedWeather(context: Context): String {
    return runCatching {
        context.getSharedPreferences(AVA_DASHBOARD_PREFS, Context.MODE_PRIVATE)
            .getString(AVA_KEY_CACHED_WEATHER, "")
            .orEmpty()
            .trim()
    }.getOrDefault("")
}

private fun buildAvaTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Доброе утро"
        in 12..17 -> "Добрый день"
        in 18..22 -> "Добрый вечер"
        else -> "Доброй ночи"
    }
}

private fun readAvaDashboardTelemetry(context: Context): AvaDashboardTelemetry {
    var batteryPct = -1
    var charging = false
    runCatching {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent != null) {
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                batteryPct = ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
            }
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }
    }

    val networkLabel = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        when {
            caps == null -> "Офлайн"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Моб. сеть"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Сеть"
        }
    }.getOrDefault("Сеть")

    val freeStorageLabel = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val availBytes = stat.availableBytes
        val availGb = availBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        if (availGb >= 1.0) {
            String.format(Locale("ru", "RU"), "%.1f ГБ", availGb)
        } else {
            val availMb = (availBytes / (1024L * 1024L)).coerceAtLeast(0L)
            "$availMb МБ"
        }
    }.getOrDefault("—")

    val ramPct = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(info)
            if (info.totalMem > 0L) {
                (((info.totalMem - info.availMem).toDouble() / info.totalMem) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
            } else {
                -1
            }
        } else {
            -1
        }
    }.getOrDefault(-1)

    return AvaDashboardTelemetry(
        greeting = buildAvaTimeGreeting(),
        batteryPercent = batteryPct,
        isCharging = charging,
        networkType = networkLabel,
        freeStorage = freeStorageLabel,
        ramPercent = ramPct,
        cachedWeather = readAvaCachedWeather(context)
    )
}

@Composable
private fun AvaDashboardTelemetryHeader(
    greeting: String,
    batteryPercent: Int,
    isCharging: Boolean,
    networkType: String,
    freeStorage: String,
    ramPercent: Int,
    cachedWeather: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xB80B1222),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(AvaGoldGlow.copy(alpha = 0.42f), AvaCyanGlow.copy(alpha = 0.42f))
            )
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = greeting,
                color = AvaGoldGlow,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            val batteryText = if (batteryPercent >= 0) {
                if (isCharging) "⚡$batteryPercent%" else "Заряд $batteryPercent%"
            } else {
                "Заряд —"
            }
            val ramText = if (ramPercent >= 0) "RAM $ramPercent%" else "RAM —"
            val weatherText = if (cachedWeather.isNotBlank()) cachedWeather else "Погода —"
            Text(
                text = "$batteryText · $networkType · $freeStorage · $ramText · $weatherText",
                color = Color(0xFFD5E1F5),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AvaMiniEventLogCard(
    events: List<AvaDashboardEvent>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xAD0B1222),
        border = BorderStroke(1.dp, AvaCyanGlow.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (events.isEmpty()) {
                Text(
                    text = "Журнал событий · ожидание",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                events.take(3).forEach { event ->
                    val badgeColor = when (event.kind) {
                        "Запрос" -> AvaCyanGlow
                        "Ответ" -> AvaGoldGlow
                        "Макрос" -> AvaPurpleAccent
                        else -> Color(0xFF94A3B8)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.time,
                            color = Color(0xFF8EA1BE),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                        Text(
                            text = event.kind,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = event.detail,
                            color = Color(0xFFD5E1F5),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private val AVA_WEB_SEARCH_KEYWORDS = listOf(
    "курс",
    "доллар",
    "евро",
    "новости",
    "найди",
    "кто сейчас",
    "цена",
    "когда выходит",
    "сколько стоит"
)

private val AvaDdgHtmlSnippetRegex = Regex(
    "<a[^>]*class=\"[^\"]*result__snippet[^\"]*\"[^>]*>([\\s\\S]*?)</a>|<div[^>]*class=\"[^\"]*result__snippet[^\"]*\"[^>]*>([\\s\\S]*?)</div>",
    RegexOption.IGNORE_CASE
)
private val AvaDdgNumericEntityRegex = Regex("&#(\\d+);")
private val AvaDdgHexEntityRegex = Regex("&#x([0-9a-fA-F]+);")

private fun needsQuickWebSearch(rawText: String): Boolean {
    val lower = rawText.lowercase(Locale("ru", "RU")).trim()
    if (lower.isEmpty()) return false
    return AVA_WEB_SEARCH_KEYWORDS.any { keyword -> lower.contains(keyword) }
}

private fun decodeBasicHtmlEntities(raw: String): String {
    if (!raw.contains('&')) return raw
    var s = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
    s = AvaDdgNumericEntityRegex.replace(s) { m ->
        m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
    }
    s = AvaDdgHexEntityRegex.replace(s) { m ->
        m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
    }
    return s
}

private fun cleanWebSnippet(raw: String, maxLen: Int = 220): String {
    val stripped = decodeBasicHtmlEntities(raw)
        .replace(AvaHtmlTagRegex, " ")
        .replace(AvaWhitespaceRegex, " ")
        .trim()
    return if (stripped.length > maxLen) {
        stripped.substring(0, maxLen).trimEnd() + "…"
    } else {
        stripped
    }
}

private fun buildWebAugmentedPrompt(originalPrompt: String, snippets: List<String>): String {
    return buildString {
        append("Вопрос пользователя: ").append(originalPrompt).append("\n\n")
        append("Актуальные сниппеты из поиска в интернете (DuckDuckGo):\n")
        snippets.take(5).forEachIndexed { index, snippet ->
            append(index + 1).append(". ").append(snippet).append("\n")
        }
        append("\nНа основе этих данных ответь по-русски кратко и живо (строго 1–2 предложения, без списков и ссылок).")
    }
}

private suspend fun fetchQuickWebSearchSnippets(query: String): List<String> =
    withContext(Dispatchers.IO) {
        val cleanedQuery = query.trim()
        if (cleanedQuery.isEmpty()) return@withContext emptyList()
        val deadlineMs = System.currentTimeMillis() + 5000L

        withTimeoutOrNull(5000L) {
            val collected = LinkedHashSet<String>()
            val encodedQuery = URLEncoder.encode(cleanedQuery, "UTF-8")

            // 1. DuckDuckGo Instant Answer API (быстрый JSON-ответ, часто срабатывает для курсов/фактов)
            val instantRemaining = (deadlineMs - System.currentTimeMillis()).toInt().coerceIn(500, 4000)
            runCatching {
                val apiUrl = URL("https://api.duckduckgo.com/?q=$encodedQuery&format=json&no_html=1&skip_disambig=1&kl=ru-ru")
                val conn = (apiUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = instantRemaining
                    readTimeout = instantRemaining
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "AVA-Android/1.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        val answer = cleanWebSnippet(json.optString("Answer", ""))
                        if (answer.isNotEmpty()) collected.add(answer)

                        val abstractText = cleanWebSnippet(json.optString("AbstractText", ""))
                        if (abstractText.isNotEmpty()) collected.add(abstractText)

                        val related = json.optJSONArray("RelatedTopics")
                        if (related != null) {
                            for (i in 0 until related.length()) {
                                if (collected.size >= 5) break
                                val item = related.optJSONObject(i) ?: continue
                                val text = cleanWebSnippet(item.optString("Text", ""))
                                if (text.isNotEmpty()) {
                                    collected.add(text)
                                } else {
                                    val subTopics = item.optJSONArray("Topics")
                                    if (subTopics != null) {
                                        for (j in 0 until subTopics.length()) {
                                            if (collected.size >= 5) break
                                            val subText = cleanWebSnippet(
                                                subTopics.optJSONObject(j)?.optString("Text", "").orEmpty()
                                            )
                                            if (subText.isNotEmpty()) collected.add(subText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }

            // 2. Fallback на HTML-сниппеты DuckDuckGo, если Instant Answer дал меньше 2 результатов
            val htmlRemaining = (deadlineMs - System.currentTimeMillis()).toInt()
            if (collected.size < 2 && htmlRemaining >= 600) {
                val timeoutMs = htmlRemaining.coerceAtMost(4500)
                runCatching {
                    val htmlUrl = URL("https://html.duckduckgo.com/html/?q=$encodedQuery&kl=ru-ru")
                    val conn = (htmlUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = timeoutMs
                        readTimeout = timeoutMs
                        instanceFollowRedirects = true
                        setRequestProperty("Accept", "text/html")
                        setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.5")
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            val html = conn.inputStream.bufferedReader().use { it.readText() }
                            for (match in AvaDdgHtmlSnippetRegex.findAll(html)) {
                                if (collected.size >= 5) break
                                val rawSnippet = match.groupValues[1].ifBlank { match.groupValues[2] }
                                val cleaned = cleanWebSnippet(rawSnippet)
                                if (cleaned.length >= 20) {
                                    collected.add(cleaned)
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            }

            collected.take(5)
        }.orEmpty()
    }

private fun isAvaAccessibilityEnabledInSystem(context: Context): Boolean {
    if (runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false)) {
        return true
    }
    return runCatching {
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
}

private fun isFalseAccessibilityErrorText(text: String, context: Context): Boolean {
    if (text.isBlank()) return false
    val lower = text.lowercase(Locale("ru", "RU"))
    val mentionsAccessibility =
        lower.contains("специальных возможностей") ||
            lower.contains("accessibility")
    if (!mentionsAccessibility) return false
    val looksLikeError =
        lower.contains("ошиб") ||
            lower.contains("не включ") ||
            lower.contains("не подключ") ||
            lower.contains("выключ") ||
            lower.contains("отключ") ||
            lower.contains("требует") ||
            lower.contains("не актив")
    return looksLikeError && isAvaAccessibilityEnabledInSystem(context)
}

private val AvaTtsMarkdownLinkRegex = Regex("\\[([^\\]]+)]\\((?:https?://|www\\.)[^\\s)]+\\)")
private val AvaTtsUrlRegex = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
private val AvaTtsWwwRegex = Regex("\\bwww\\.\\S+", RegexOption.IGNORE_CASE)
private val AvaTtsGismeteoRegex = Regex("(?i)gismeteo(?:\\.ru|\\.com)?")
private val AvaTtsHeaderHashRegex = Regex("(?m)^\\s*#{1,6}\\s+")
private val AvaTtsMarkdownCharsRegex = Regex("[*_`~]+")
private val AvaTtsLineBreaksRegex = Regex("[\\r\\n]+")
private val AvaTtsMultiSpaceRegex = Regex("[ \\t\\u00A0]{2,}")
private val AvaTtsSpaceBeforePunctRegex = Regex("\\s+([,.!?;:])")

private fun sanitizeAvaTextForTts(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace(AvaClosedThinkRegex, " ")
        .replace(AvaUnclosedThinkRegex, " ")
        .replace(AvaHtmlTagRegex, " ")
        .replace(AvaTtsMarkdownLinkRegex, "$1")
        .replace(AvaTtsUrlRegex, " ")
        .replace(AvaTtsWwwRegex, " ")
        .replace(AvaTtsGismeteoRegex, "Гисметео")
        .replace(AvaTtsHeaderHashRegex, "")
        .replace(AvaTtsMarkdownCharsRegex, "")
        .replace(AvaTtsLineBreaksRegex, " ")
        .replace(AvaTtsMultiSpaceRegex, " ")
        .replace(AvaTtsSpaceBeforePunctRegex, "$1")
        .trim()
}

private fun extractSentencesForTts(
    cleanedText: String,
    flushTail: Boolean
): List<String> {
    if (cleanedText.isBlank()) return emptyList()
    val result = mutableListOf<String>()
    val n = cleanedText.length
    var start = 0
    var i = 0
    while (i < n) {
        val ch = cleanedText[i]
        if (ch == '.' || ch == '!' || ch == '?') {
            var end = i + 1
            while (end < n && (cleanedText[end] == '.' || cleanedText[end] == '!' || cleanedText[end] == '?')) {
                end += 1
            }
            val prevChar = if (i > 0) cleanedText[i - 1] else '\u0000'
            val nextChar = if (end < n) cleanedText[end] else '\u0000'

            // Не режем десятичные числа и время (например, 3.5, 12.30) и незавершённые токены
            val isDecimalDot = ch == '.' && prevChar.isDigit() && (nextChar.isDigit() || (!flushTail && nextChar == '\u0000'))
            val attachedToWord = nextChar != '\u0000' && !nextChar.isWhitespace() && nextChar != '»' && nextChar != '"' && nextChar != ')'
            val segmentSoFar = cleanedText.substring(start, end).trim()
            val lastWord = segmentSoFar.substringAfterLast(' ').trimEnd('.', '!', '?')
            val isShortAbbrev = ch == '.' && (
                lastWord.length <= 1 ||
                    lastWord.equals("ул", ignoreCase = true) ||
                    lastWord.equals("см", ignoreCase = true) ||
                    lastWord.equals("пр", ignoreCase = true) ||
                    lastWord.equals("д", ignoreCase = true) ||
                    lastWord.equals("т", ignoreCase = true) ||
                    lastWord.equals("г", ignoreCase = true)
                )

            if (!isDecimalDot && !attachedToWord && !isShortAbbrev && segmentSoFar.length >= 2) {
                var sliceEnd = end
                while (sliceEnd < n && (cleanedText[sliceEnd] == '»' || cleanedText[sliceEnd] == '"' || cleanedText[sliceEnd] == ')')) {
                    sliceEnd += 1
                }
                val sentence = cleanedText.substring(start, sliceEnd).trim()
                if (sentence.isNotEmpty()) {
                    result.add(sentence)
                }
                start = sliceEnd
                while (start < n && cleanedText[start].isWhitespace()) {
                    start += 1
                }
                i = start
                continue
            }
            i = end
            continue
        }
        i += 1
    }
    if (flushTail && start < n) {
        val tail = cleanedText.substring(start).trim()
        if (tail.isNotEmpty()) {
            result.add(tail)
        }
    }
    return result
}

private data class AvaSkillCategory(
    val title: String,
    val accent: Color,
    val commands: List<String>,
    val macros: List<SavedMacroRecord> = emptyList()
)

@Composable
private fun AvaSkillsGridDialog(
    approvedMacros: List<SavedMacroRecord>,
    onDismiss: () -> Unit,
    onRunCommand: (String) -> Unit,
    onRunMacro: (SavedMacroRecord) -> Unit
) {
    val categories = remember(approvedMacros) {
        listOf(
            AvaSkillCategory(
                title = "Информация",
                accent = AvaCyanGlow,
                commands = listOf("какая погода в Москве", "курс доллара", "который час")
            ),
            AvaSkillCategory(
                title = "Приложения",
                accent = AvaGoldGlow,
                commands = listOf("открой 2ГИС", "открой Telegram")
            ),
            AvaSkillCategory(
                title = "Сценарии",
                accent = AvaPurpleAccent,
                commands = listOf("какие макросы"),
                macros = approvedMacros.take(3)
            ),
            AvaSkillCategory(
                title = "Память",
                accent = AvaGoldGlow,
                commands = listOf("запомни...", "забудь это")
            ),
            AvaSkillCategory(
                title = "Устройство",
                accent = AvaCyanGlow,
                commands = listOf("включи фонарик", "прибавь громкость", "Wi-Fi", "Bluetooth")
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = AvaBgDeepBlue,
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(AvaGoldGlow.copy(alpha = 0.65f), AvaCyanGlow.copy(alpha = 0.65f)))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Навыки AVA",
                            color = Color(0xFFF5F7FA),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Нажмите на команду, чтобы выполнить её",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = Color(0xFFB6C2D9)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categories.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { category ->
                                AvaSkillCategoryCard(
                                    category = category,
                                    onRunCommand = onRunCommand,
                                    onRunMacro = onRunMacro,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvaSkillCategoryCard(
    category: AvaSkillCategory,
    onRunCommand: (String) -> Unit,
    onRunMacro: (SavedMacroRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xCC11192B),
        border = BorderStroke(1.dp, category.accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = category.title,
                color = category.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            category.commands.forEach { cmd ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x99070C18),
                    border = BorderStroke(1.dp, Color(0xFF25344E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRunCommand(cmd) }
                ) {
                    Text(
                        text = cmd,
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
            category.macros.forEach { macro ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = category.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, category.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRunMacro(macro) }
                ) {
                    Text(
                        text = "▶ ${macro.title}",
                        color = Color(0xFFF5F7FA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}


