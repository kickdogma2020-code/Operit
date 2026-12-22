package com.ai.assistance.operit.ui.features.toolbox.screens.speechtotext

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import com.ai.assistance.operit.R
import com.ai.assistance.operit.api.speech.SpeechService
import com.ai.assistance.operit.api.speech.SpeechServiceFactory
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val AvaSttBackground = Color(0xFF070C18)
private val AvaSttSurface = Color(0xFF0B1222)
private val AvaSttCard = Color(0xFF11192B)
private val AvaSttGold = Color(0xFFF6C270)
private val AvaSttCyan = Color(0xFF4EE2EC)
private val AvaSttTextPrimary = Color(0xFFF5F7FA)
private val AvaSttTextSecondary = Color(0xFFB6C2D9)
private val AvaSttOutline = Color(0xFF263653)
private val AvaSttError = Color(0xFFFF6B6B)
private val AvaSttSuccess = Color(0xFF4EE2A0)

/** Экран распознавания речи с системным SpeechRecognizer (ru-RU) и безопасным жизненным циклом корутин */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeechToTextScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    // Состояние разрешения на микрофон
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission = isGranted
    }

    fun requestMicrophonePermission() {
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    if (!hasAudioPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AvaSttBackground)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = AvaSttCyan
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.microphone_permission_required),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = AvaSttTextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.microphone_permission_description),
                style = MaterialTheme.typography.bodyLarge,
                color = AvaSttTextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { requestMicrophonePermission() },
                modifier = Modifier.fillMaxWidth(0.85f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AvaSttGold,
                    contentColor = AvaSttBackground
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MicNone,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.request_microphone_permission))
            }
        }
        return
    }

    // Состояние экрана
    var recognizedText by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf("ru-RU") }
    var error by remember { mutableStateOf<String?>(null) }
    var availableLanguages by remember { mutableStateOf<List<String>>(listOf("ru-RU", "en-US")) }

    // По умолчанию используем надёжный системный SpeechRecognizer Android (работает с ru-RU без моделей)
    var useSystemRecognizer by remember { mutableStateOf(true) }
    var recognitionMode by remember { mutableStateOf(SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN) }

    val systemAvailable = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    var systemRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var isSystemListening by remember { mutableStateOf(false) }

    // Экземпляр движка создаётся строго при выборе несистемного режима и корректно освобождается
    val speechService = remember(recognitionMode, useSystemRecognizer) {
        if (useSystemRecognizer) null
        else SpeechServiceFactory.createSpeechService(context, recognitionMode)
    }

    var externalInitialized by remember(speechService) { mutableStateOf(false) }
    var externalState by remember(speechService) {
        mutableStateOf(SpeechService.RecognitionState.UNINITIALIZED)
    }

    // Освобождение системного SpeechRecognizer при уходе с экрана или смене режима
    DisposableEffect(useSystemRecognizer) {
        onDispose {
            mainHandler.post {
                runCatching { systemRecognizer?.cancel() }
                runCatching { systemRecognizer?.destroy() }
                systemRecognizer = null
                isSystemListening = false
            }
        }
    }

    // Инициализация, подписка на потоки и безопасное завершение внешнего SpeechService
    DisposableEffect(speechService) {
        val service = speechService ?: return@DisposableEffect onDispose {}
        val initJob = lifecycleOwner.lifecycleScope.launch {
            error = null
            externalInitialized = false
            val success = runCatching { service.initialize() }.getOrElse { e ->
                if (isActive) {
                    error = context.getString(R.string.engine_init_failed, "${recognitionMode.name}: ${e.message ?: ""}")
                }
                false
            }
            if (!isActive) return@launch
            if (success) {
                externalInitialized = true
                val supported = runCatching { service.getSupportedLanguages() }.getOrDefault(emptyList())
                availableLanguages = (listOf("ru-RU", "en-US") + supported).distinct()
            } else if (error == null) {
                error = context.getString(R.string.engine_init_failed, recognitionMode.name)
            }
        }
        val stateJob = lifecycleOwner.lifecycleScope.launch {
            service.recognitionStateFlow.collect { st ->
                externalState = st
            }
        }
        val initStateJob = lifecycleOwner.lifecycleScope.launch {
            service.isInitialized.collect { init ->
                externalInitialized = init
            }
        }
        val resultJob = lifecycleOwner.lifecycleScope.launch {
            service.recognitionResultFlow.collect { result ->
                recognizedText = result.text
            }
        }
        val errorJob = lifecycleOwner.lifecycleScope.launch {
            service.recognitionErrorFlow.collect { recognitionError ->
                if (recognitionError.message.isNotBlank()) {
                    error = context.getString(R.string.recognition_error, recognitionError.message)
                }
            }
        }

        onDispose {
            initJob.cancel()
            stateJob.cancel()
            initStateJob.cancel()
            resultJob.cancel()
            errorJob.cancel()
            runCatching { service.shutdown() }
        }
    }

    val isInitialized = if (useSystemRecognizer) systemAvailable else externalInitialized
    val isListening = if (useSystemRecognizer) {
        isSystemListening
    } else {
        externalState == SpeechService.RecognitionState.RECOGNIZING ||
            externalState == SpeechService.RecognitionState.PROCESSING
    }

    // Всегда гарантируем ru-RU первым в списке языков
    val languageOptions = remember(availableLanguages) {
        (listOf("ru-RU", "en-US") + availableLanguages).distinct()
    }

    fun startSystemRecognition() {
        if (!systemAvailable) {
            error = "Системное распознавание речи недоступно на этом устройстве"
            return
        }
        error = null
        mainHandler.post {
            try {
                runCatching { systemRecognizer?.cancel() }
                runCatching { systemRecognizer?.destroy() }
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isSystemListening = true
                    }

                    override fun onBeginningOfSpeech() {
                        isSystemListening = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isSystemListening = false
                    }

                    override fun onError(errorCode: Int) {
                        isSystemListening = false
                        error = when (errorCode) {
                            SpeechRecognizer.ERROR_AUDIO -> "Ошибка записи аудио"
                            SpeechRecognizer.ERROR_NO_MATCH -> "Речь не распознана, попробуйте ещё раз"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Время ожидания речи истекло"
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Ошибка сети при распознавании"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Нет разрешения на микрофон"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Распознаватель занят, подождите секунду"
                            else -> context.getString(R.string.recognition_error, "код $errorCode")
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isSystemListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty()
                        if (text.isNotBlank()) {
                            recognizedText = text
                            error = null
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull().orEmpty()
                        if (partial.isNotBlank()) {
                            recognizedText = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLanguage)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                systemRecognizer = recognizer
                isSystemListening = true
                recognizer.startListening(intent)
            } catch (e: Exception) {
                isSystemListening = false
                error = context.getString(R.string.start_recognition_error, e.message ?: "")
            }
        }
    }

    fun stopSystemRecognition() {
        mainHandler.post {
            runCatching { systemRecognizer?.stopListening() }
            isSystemListening = false
        }
    }

    fun startRecognition() {
        error = null
        if (useSystemRecognizer) {
            startSystemRecognition()
            return
        }
        val service = speechService ?: return
        lifecycleOwner.lifecycleScope.launch {
            try {
                val continuousMode = recognitionMode == SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN
                val partialResults = recognitionMode == SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN
                service.startRecognition(selectedLanguage, continuousMode, partialResults)
            } catch (e: Exception) {
                if (isActive) {
                    error = context.getString(R.string.start_recognition_error, e.message ?: "")
                }
            }
        }
    }

    fun stopRecognition() {
        if (useSystemRecognizer) {
            stopSystemRecognition()
            return
        }
        val service = speechService ?: return
        lifecycleOwner.lifecycleScope.launch {
            try {
                service.stopRecognition()
            } catch (e: Exception) {
                if (isActive) {
                    error = context.getString(R.string.stop_recognition_error, e.message ?: "")
                }
            }
        }
    }

    fun switchRecognitionMode() {
        error = null
        if (useSystemRecognizer) {
            useSystemRecognizer = false
            recognitionMode = SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN
        } else {
            when (recognitionMode) {
                SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN ->
                    recognitionMode = SpeechServiceFactory.SpeechServiceType.OPENAI_STT
                SpeechServiceFactory.SpeechServiceType.OPENAI_STT ->
                    recognitionMode = SpeechServiceFactory.SpeechServiceType.DEEPGRAM_STT
                SpeechServiceFactory.SpeechServiceType.DEEPGRAM_STT -> {
                    useSystemRecognizer = true
                }
            }
        }
    }

    fun getCurrentEngineName(): String {
        if (useSystemRecognizer) return "Системный SpeechRecognizer (Android)"
        return when (recognitionMode) {
            SpeechServiceFactory.SpeechServiceType.SHERPA_NCNN -> context.getString(R.string.sherpa_ncnn_best)
            SpeechServiceFactory.SpeechServiceType.OPENAI_STT -> context.getString(R.string.speech_services_stt_type_openai)
            SpeechServiceFactory.SpeechServiceType.DEEPGRAM_STT -> context.getString(R.string.speech_services_stt_type_deepgram)
        }
    }

    fun copyToClipboard(text: String) {
        if (text.isBlank()) {
            Toast.makeText(context, context.getString(R.string.no_text_to_copy), Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("recognized_text", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AvaSttBackground)
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.speech_recognition_demo),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = AvaSttGold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Карточка результата
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = AvaSttCard),
            border = BorderStroke(1.dp, AvaSttOutline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recognition_result),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AvaSttTextPrimary
                    )

                    IconButton(
                        onClick = { copyToClipboard(recognizedText) },
                        enabled = recognizedText.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.copy_text),
                            tint = if (recognizedText.isNotBlank()) AvaSttCyan else AvaSttTextSecondary.copy(alpha = 0.4f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    color = AvaSttSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AvaSttOutline)
                ) {
                    Box(
                        modifier = Modifier.padding(16.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (recognizedText.isBlank()) {
                            Text(
                                text = stringResource(R.string.speech_recognition_result_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AvaSttTextSecondary.copy(alpha = 0.7f)
                            )
                        } else {
                            Text(
                                text = recognizedText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = AvaSttTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Карточка настроек распознавания
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = AvaSttCard),
            border = BorderStroke(1.dp, AvaSttOutline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    text = stringResource(R.string.recognition_settings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AvaSttTextPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.recognition_engine) + ": ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AvaSttTextSecondary
                    )
                    Text(
                        text = getCurrentEngineName(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = AvaSttCyan
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { switchRecognitionMode() },
                    enabled = !isListening,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AvaSttSurface,
                        contentColor = AvaSttGold
                    ),
                    border = BorderStroke(1.dp, AvaSttOutline),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.switch_engine))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.recognition_language) + ":",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AvaSttTextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                var expanded by remember { mutableStateOf(false) }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedLanguage,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                            focusedTextColor = AvaSttTextPrimary,
                            unfocusedTextColor = AvaSttTextPrimary,
                            focusedBorderColor = AvaSttCyan,
                            unfocusedBorderColor = AvaSttOutline,
                            focusedTrailingIconColor = AvaSttCyan,
                            unfocusedTrailingIconColor = AvaSttTextSecondary,
                            focusedContainerColor = AvaSttSurface,
                            unfocusedContainerColor = AvaSttSurface
                        )
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(AvaSttCard)
                    ) {
                        languageOptions.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language, color = AvaSttTextPrimary) },
                                onClick = {
                                    selectedLanguage = language
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Кнопки управления
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { startRecognition() },
                modifier = Modifier.weight(1f).height(54.dp),
                enabled = isInitialized && !isListening,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AvaSttGold,
                    contentColor = AvaSttBackground,
                    disabledContainerColor = AvaSttCard,
                    disabledContentColor = AvaSttTextSecondary.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = stringResource(R.string.start_recording),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.start_recognition), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { stopRecognition() },
                modifier = Modifier.weight(1f).height(54.dp),
                enabled = isListening,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AvaSttError,
                    contentColor = AvaSttBackground,
                    disabledContainerColor = AvaSttCard,
                    disabledContentColor = AvaSttTextSecondary.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = stringResource(R.string.stop_recording),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.stop_recognition), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Индикатор состояния
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AvaSttCard),
            border = BorderStroke(1.dp, AvaSttOutline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isInitialized) Icons.Default.CheckCircle else Icons.Default.Error,
                        contentDescription = null,
                        tint = if (isInitialized) AvaSttSuccess else AvaSttError
                    )
                    Text(
                        text = if (isInitialized)
                            stringResource(R.string.speech_engine_initialized)
                        else
                            stringResource(R.string.speech_engine_not_initialized),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AvaSttTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = if (isListening) AvaSttCyan else AvaSttTextSecondary
                    )
                    Text(
                        text = if (isListening)
                            stringResource(R.string.recognizing)
                        else
                            stringResource(R.string.not_recognizing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isListening) AvaSttCyan else AvaSttTextSecondary
                    )
                }
            }
        }

        // Ошибка
        if (error != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF2B131A),
                border = BorderStroke(1.dp, AvaSttError.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = AvaSttError,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = error ?: "",
                        color = Color(0xFFFFB3B3),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AvaSttSurface),
            border = BorderStroke(1.dp, AvaSttOutline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.usage_instructions),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AvaSttTextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.speech_usage_steps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AvaSttTextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.speech_engine_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = AvaSttGold
                )
            }
        }
    }
}