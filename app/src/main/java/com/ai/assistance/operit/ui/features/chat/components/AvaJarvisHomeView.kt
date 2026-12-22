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
import com.ai.assistance.operit.macroexplorer.MacroExplorerStore
import com.ai.assistance.operit.macroexplorer.MacroOverlayController
import com.ai.assistance.operit.macroexplorer.MacroStepRunner
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import com.ai.assistance.operit.macroexplorer.SavedMacroRecord
import com.ai.assistance.operit.macroexplorer.ScannedAppRecord
import com.ai.assistance.operit.macroexplorer.buildMacroFailureSituation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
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
    errorMessage: String? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val autopilotState by AvaAutopilotStateHolder.state.collectAsState()
    val isFastResponseEnabled by AvaFastChatPrefs.fastResponseEnabled.collectAsState()
    val continueConversationEnabled by AvaFastChatPrefs.continueConversationEnabled.collectAsState()

    var isTextInputVisible by remember { mutableStateOf(false) }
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
    var macroCorrectionDraft by remember { mutableStateOf("") }

    val currentOnSendTextMessage by rememberUpdatedState(onSendTextMessage)
    val currentOnUserMessageChange by rememberUpdatedState(onUserMessageChange)
    val currentOnSendMessage by rememberUpdatedState(onSendMessage)
    val currentUserMessage by rememberUpdatedState(userMessage)
    val currentChatHistory by rememberUpdatedState(chatHistory)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentErrorMessage by rememberUpdatedState(errorMessage)
    val currentIsSpeaking by rememberUpdatedState(isSpeaking)
    val currentContinueConversation by rememberUpdatedState(continueConversationEnabled)
    val currentAutopilotRunning by rememberUpdatedState(autopilotState.isRunning)

    fun runVoiceMacro(macro: SavedMacroRecord) {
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
            }
        }
    }

    suspend fun tryHandleLocalCommand(
        rawText: String,
        clearFieldAfterDirectSend: Boolean = false
    ): Boolean {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return false

        MacroExplorerStore.ensureLoaded(context)

        // 1. Быстрый локальный запуск утверждённого макроса (isDraft == false) по voiceTrigger
        val matchedMacro = matchApprovedMacroLocal(MacroExplorerStore.macros.value, cleaned)
        if (matchedMacro != null) {
            if (clearFieldAfterDirectSend) {
                currentOnUserMessageChange(TextFieldValue(""))
            }
            lastLocalCommandText = cleaned
            requestErrorText = null
            awaitingResponse = false
            pendingVoicePrompt = ""
            runVoiceMacro(matchedMacro)
            return true
        }

        // 2. Простая локальная команда «открой <название приложения>» через MacroExplorerStore.apps (0 токенов)
        val appQuery = extractOpenAppQuery(cleaned)
        if (appQuery != null) {
            val matchedApp = matchInstalledAppLocal(MacroExplorerStore.apps.value, appQuery)
            if (matchedApp != null) {
                val launchIntent = runCatching {
                    context.packageManager.getLaunchIntentForPackage(matchedApp.packageName)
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
                        lastScenarioText = "Открыл «${matchedApp.appName}» (локально, 0 токенов)"
                        lastScenarioDismissed = false
                        macroStatusText = lastScenarioText
                        requestErrorText = null
                        awaitingResponse = false
                        pendingVoicePrompt = ""
                        Toast.makeText(
                            context,
                            "Открываю ${matchedApp.appName}…",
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
            // Сначала проверяем локальный роутер (0 токенов, без мигания индикатора загрузки)
            if (!skipLocalRouter && tryHandleLocalCommand(prompt, clearFieldAfterDirectSend)) {
                return@launch
            }

            val assistantSnapshot = currentChatHistory.filter { it.sender != "user" }
            sentAssistantCount = assistantSnapshot.size
            sentAssistantRaw = assistantSnapshot.lastOrNull()?.content.orEmpty()
            hadStartedLoading = false
            requestErrorText = null
            pendingVoicePrompt = prompt
            awaitingResponse = true
            activeRequestToken += 1
            val token = activeRequestToken

            val directSend = currentOnSendTextMessage
            if (directSend != null) {
                try {
                    directSend(prompt, PromptFunctionType.CHAT)
                    if (clearFieldAfterDirectSend) {
                        currentOnUserMessageChange(TextFieldValue(""))
                    }
                } catch (e: Exception) {
                    if (activeRequestToken == token) {
                        awaitingResponse = false
                        requestErrorText = e.message?.takeIf { it.isNotBlank() }
                            ?: "Не удалось отправить запрос в API. Попробуйте ещё раз."
                    }
                }
                return@launch
            }

            // Сначала обновляем userMessage State и дожидаемся применения перед вызовом onSendMessage
            currentOnUserMessageChange(TextFieldValue(prompt))
            val stateUpdated = withTimeoutOrNull(1200L) {
                snapshotFlow { currentUserMessage.text.trim() }
                    .first { it == prompt }
            } != null
            if (!stateUpdated) {
                withFrameNanos { }
            }
            val finalText = currentUserMessage.text.trim()
            if (finalText.isEmpty() && !stateUpdated) {
                if (activeRequestToken == token) {
                    awaitingResponse = false
                    requestErrorText = "Не удалось передать текст запроса в чат. Повторите попытку."
                }
                return@launch
            }
            try {
                currentOnSendMessage(PromptFunctionType.CHAT)
            } catch (e: Exception) {
                if (activeRequestToken == token) {
                    awaitingResponse = false
                    requestErrorText = e.message?.takeIf { it.isNotBlank() }
                        ?: "Ошибка отправки запроса в API."
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        AvaFastChatPrefs.ensureLoaded(context)
        MacroExplorerStore.ensureLoaded(context)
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
        if (err.isNotEmpty() && (awaitingResponse || isLoading || hadStartedLoading || pendingVoicePrompt.isNotBlank())) {
            requestErrorText = err
            awaitingResponse = false
            pendingVoicePrompt = ""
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

    LaunchedEffect(activeRequestToken, awaitingResponse, isLoading) {
        if (activeRequestToken > 0 && awaitingResponse && !isLoading && !hadStartedLoading) {
            delay(30_000L)
            if (awaitingResponse && !currentIsLoading && !hadStartedLoading) {
                val latestAssistant = currentChatHistory.filter { it.sender != "user" }
                val latestRaw = latestAssistant.lastOrNull()?.content.orEmpty()
                val gotNewReply =
                    latestAssistant.size > sentAssistantCount ||
                        (latestAssistant.isNotEmpty() && latestRaw != sentAssistantRaw)
                awaitingResponse = false
                if (!gotNewReply || latestRaw.isBlank()) {
                    requestErrorText = currentErrorMessage?.trim()?.takeIf { it.isNotEmpty() }
                        ?: "Сервер не ответил за 30с. Проверьте сеть, ключ и адрес прокси в настройках."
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
        isVoiceListening ||
            isSpeaking ||
            isWaitingOrGenerating ||
            isMacroRunning ||
            autopilotState.isRunning ||
            autopilotState.isRecordingMacro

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
            autopilotState.isRecordingMacro -> "Запоминаю алгоритм..."
            activeErrorText != null -> "Ошибка запроса"
            isModelThinking -> "Размышляю…$timerSuffix"
            isWaitingForFirstToken -> "Думаю…$timerSuffix"
            isStreamingAssistantReply && isFastResponseEnabled -> "Отвечаю…$timerSuffix"
            isStreamingAssistantReply -> "AVA отвечает…$timerSuffix"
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
                autopilotState.statusText.ifBlank { "Выполняю..." }
            activeErrorText != null -> activeErrorText
            isWaitingForFirstToken && pendingVoicePrompt.isNotBlank() ->
                "«$pendingVoicePrompt»\nФормирую ответ…"
            isWaitingForFirstToken -> "Формирую ответ…"
            isModelThinking && lastAssistantText.isBlank() -> "Подбираю ответ…"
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

            // Свободная центральная зона для контакта «глаза в глаза»
            Spacer(modifier = Modifier.weight(1f))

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
                autopilotState.lastStoppedContext.isNotBlank() ||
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
                                    autopilotState.statusText.ifBlank { autopilotState.lastStoppedContext }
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
                                            .ifBlank { autopilotState.lastStoppedContext }
                                            .ifBlank { autopilotState.statusText }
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
                                                autopilotState.statusText.ifBlank { "Поправка к последнему сценарию" }
                                            },
                                            failedStepDescription = autopilotState.lastStoppedContext.ifBlank { null },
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
                isLoading = isLoading || autopilotState.isRunning || isMacroRunning,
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
                    } else if (isLoading) {
                        awaitingResponse = false
                        hadStartedLoading = false
                        pendingVoicePrompt = ""
                        requestErrorText = null
                        onCancelMessage()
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
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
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
    query: String
): ScannedAppRecord? {
    val q = normalizeLocalCommand(query)
    if (q.length < 2) return null
    val active = apps.filterNot { it.isExcluded || it.packageName.isBlank() }
    if (active.isEmpty()) return null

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

