package com.ai.assistance.operit.core.tools.agent

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.ai.assistance.operit.data.db.AppDatabase
import com.ai.assistance.operit.data.model.AvaMacroEntity
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.floating.AvaAutopilotOverlayService
import com.ai.assistance.operit.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class AvaMacroStep(
    val action: String,
    val value: String = "",
    val target: String = "",
    val direction: String = "down",
    val packageName: String = ""
)

object AvaMacroRecorder {
    private const val TAG = "AvaMacroRecorder"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _recordedSteps = MutableStateFlow<List<AvaMacroStep>>(emptyList())
    val recordedSteps: StateFlow<List<AvaMacroStep>> = _recordedSteps.asStateFlow()

    @Volatile
    private var recorderJob: Job? = null

    fun startRecording(context: Context) {
        val appContext = context.applicationContext
        stopJobOnly()
        _recordedSteps.value = emptyList()
        AvaAutopilotStateHolder.setRecordingMacro(true)
        AvaAutopilotStateHolder.updateStep(0, "Запись алгоритма: 0 шагов", "Начата запись алгоритма")

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(appContext)) {
            runCatching {
                appContext.startService(Intent(appContext, AvaAutopilotOverlayService::class.java))
            }
        }

        recorderJob =
            scope.launch {
                var lastPackage = ""
                var lastFocusedText = ""
                var lastScreenSignature = ""

                while (isActive && AvaAutopilotStateHolder.state.value.isRecordingMacro) {
                    runCatching {
                        val xml = UIHierarchyManager.getUIHierarchy(appContext)
                        if (xml.isNotBlank()) {
                            val (pkgName, _) = UIHierarchyManager.extractWindowInfo(xml)
                            val pkg = pkgName.orEmpty()
                            val nodes = AvaAutopilotEngine.parseCompactNodes(xml)

                            if (pkg.isNotBlank() &&
                                pkg != appContext.packageName &&
                                pkg != "com.android.systemui" &&
                                pkg != lastPackage
                            ) {
                                lastPackage = pkg
                                appendStep(
                                    AvaMacroStep(
                                        action = "open_app",
                                        value = pkg,
                                        packageName = pkg
                                    )
                                )
                            }

                            val focusedNodeId = UIHierarchyManager.findFocusedNodeId(appContext).orEmpty()
                            if (focusedNodeId.isNotBlank()) {
                                val focusedNode =
                                    nodes.firstOrNull {
                                        it.editable && (it.resourceId == focusedNodeId || focusedNodeId.endsWith(it.resourceId))
                                    }
                                val currentText = focusedNode?.text.orEmpty()
                                if (currentText.isNotBlank() && currentText != lastFocusedText) {
                                    lastFocusedText = currentText
                                    appendStep(
                                        AvaMacroStep(
                                            action = "input_text",
                                            target = focusedNodeId.substringAfterLast('/'),
                                            value = currentText,
                                            packageName = pkg
                                        )
                                    )
                                }
                            }

                            val screenSig =
                                nodes.take(12).joinToString("|") { "${it.text}:${it.resourceId}" }
                            if (screenSig.isNotBlank() && screenSig != lastScreenSignature) {
                                if (lastScreenSignature.isNotEmpty() && pkg != appContext.packageName) {
                                    val candidate =
                                        nodes.firstOrNull {
                                            it.clickable && (it.text.isNotBlank() || it.desc.isNotBlank())
                                        }
                                    if (candidate != null) {
                                        val step =
                                            if (candidate.text.isNotBlank()) {
                                                AvaMacroStep(
                                                    action = "click_text",
                                                    value = candidate.text,
                                                    packageName = pkg
                                                )
                                            } else if (candidate.resourceId.isNotBlank()) {
                                                AvaMacroStep(
                                                    action = "click_id",
                                                    value = candidate.resourceId,
                                                    packageName = pkg
                                                )
                                            } else null

                                        if (step != null && _recordedSteps.value.lastOrNull() != step) {
                                            // Keep screen transition observation lightweight
                                            AppLogger.d(TAG, "Observed transition on $pkg")
                                        }
                                    }
                                }
                                lastScreenSignature = screenSig
                            }
                        }
                    }.onFailure { AppLogger.w(TAG, "Recorder tick error: ${it.message}") }
                    delay(650)
                }
            }
    }

    fun recordManualStep(step: AvaMacroStep) {
        if (!AvaAutopilotStateHolder.state.value.isRecordingMacro) return
        appendStep(step)
    }

    private fun appendStep(step: AvaMacroStep) {
        val current = _recordedSteps.value
        val updated =
            if (step.action == "input_text" &&
                current.lastOrNull()?.action == "input_text" &&
                current.lastOrNull()?.target == step.target
            ) {
                current.dropLast(1) + step
            } else {
                current + step
            }
        _recordedSteps.value = updated
        AvaAutopilotStateHolder.updateStep(
            updated.size,
            "Запись алгоритма: ${updated.size} шаг(ов)"
        )
    }

    suspend fun stopAndSave(
        context: Context,
        name: String,
        voiceTrigger: String
    ): AvaMacroEntity? {
        stopJobOnly()
        AvaAutopilotStateHolder.setRecordingMacro(false)
        val steps = _recordedSteps.value
        if (steps.isEmpty()) {
            AvaAutopilotStateHolder.updateStep(0, "Запись остановлена (шагов нет)")
            return null
        }

        val cleanName = name.trim().ifBlank { "Сценарий ${System.currentTimeMillis() % 10000}" }
        val cleanTrigger = voiceTrigger.trim().ifBlank { cleanName.lowercase() }
        val entity =
            AvaMacroEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                voiceTrigger = cleanTrigger,
                stepsJson = serializeSteps(steps)
            )
        AppDatabase.getDatabase(context).avaMacroDao().upsertMacro(entity)
        AvaAutopilotStateHolder.updateStep(steps.size, "Алгоритм «$cleanName» сохранён")
        return entity
    }

    fun cancelRecording() {
        stopJobOnly()
        AvaAutopilotStateHolder.setRecordingMacro(false)
        _recordedSteps.value = emptyList()
    }

    private fun stopJobOnly() {
        recorderJob?.cancel()
        recorderJob = null
    }

    fun serializeSteps(steps: List<AvaMacroStep>): String {
        val arr = JSONArray()
        steps.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("action", s.action)
                    put("value", s.value)
                    put("target", s.target)
                    put("direction", s.direction)
                    put("packageName", s.packageName)
                }
            )
        }
        return arr.toString()
    }

    fun parseSteps(stepsJson: String): List<AvaMacroStep> {
        return runCatching {
            val arr = JSONArray(stepsJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AvaMacroStep(
                            action = obj.optString("action", ""),
                            value = obj.optString("value", ""),
                            target = obj.optString("target", ""),
                            direction = obj.optString("direction", "down"),
                            packageName = obj.optString("packageName", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
