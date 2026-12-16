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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AvaMacroRunner {
    private const val TAG = "AvaMacroRunner"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun findMatchingMacro(context: Context, commandText: String): AvaMacroEntity? {
        val normalizedQuery = normalizePhrase(commandText)
        if (normalizedQuery.isBlank()) return null

        val macros = AppDatabase.getInstance(context).avaMacroDao().getAllMacrosOnce()
        if (macros.isEmpty()) return null

        // 1. Exact or substring match on trigger or name
        macros.firstOrNull { macro ->
            val trig = normalizePhrase(macro.voiceTrigger)
            val name = normalizePhrase(macro.name)
            (trig.isNotBlank() && (normalizedQuery == trig || normalizedQuery.contains(trig) || trig.contains(normalizedQuery))) ||
                (name.isNotBlank() && (normalizedQuery == name || normalizedQuery.contains(name)))
        }?.let { return it }

        // 2. Token overlap >= 60%
        val queryTokens = normalizedQuery.split(" ").filter { it.length > 2 }.toSet()
        if (queryTokens.isEmpty()) return null

        return macros.maxByOrNull { macro ->
            val trigTokens =
                normalizePhrase("${macro.voiceTrigger} ${macro.name}")
                    .split(" ")
                    .filter { it.length > 2 }
                    .toSet()
            if (trigTokens.isEmpty()) 0.0
            else queryTokens.intersect(trigTokens).size.toDouble() / trigTokens.size.toDouble()
        }?.takeIf { best ->
            val trigTokens =
                normalizePhrase("${best.voiceTrigger} ${best.name}")
                    .split(" ")
                    .filter { it.length > 2 }
                    .toSet()
            trigTokens.isNotEmpty() &&
                (queryTokens.intersect(trigTokens).size.toDouble() / trigTokens.size.toDouble()) >= 0.6
        }
    }

    fun launchMacro(
        context: Context,
        macro: AvaMacroEntity,
        extraSystemRules: String = "",
        onComplete: ((String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        if (AvaAutopilotStateHolder.state.value.isRunning) {
            AvaAutopilotStateHolder.requestStop()
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(appContext)) {
            runCatching {
                appContext.startService(Intent(appContext, AvaAutopilotOverlayService::class.java))
            }
        }

        val job =
            scope.launch {
                val summary = executeMacroWithRecovery(appContext, macro, extraSystemRules)
                onComplete?.invoke(summary)
            }
        AvaAutopilotStateHolder.attachJob(job)
    }

    suspend fun executeMacroWithRecovery(
        context: Context,
        macro: AvaMacroEntity,
        extraSystemRules: String = ""
    ): String {
        val steps = AvaMacroRecorder.parseSteps(macro.stepsJson)
        if (steps.isEmpty()) {
            return "Алгоритм «${macro.name}» не содержит шагов"
        }

        AvaAutopilotStateHolder.start("Алгоритм: ${macro.name}")
        AppDatabase.getInstance(context).avaMacroDao().incrementUsage(macro.id)

        return try {
            for ((index, step) in steps.withIndex()) {
                if (!AvaAutopilotStateHolder.state.value.isRunning) {
                    return "Остановлено пользователем"
                }

                val stepNum = index + 1
                AvaAutopilotStateHolder.updateStep(
                    stepNum,
                    "Макрос (${stepNum}/${steps.size}): ${step.action} ${step.value}",
                    "Локальный шаг $stepNum: ${step.action} ${step.value}"
                )

                val xml = UIHierarchyManager.getUIHierarchy(context)
                val nodes = AvaAutopilotEngine.parseCompactNodes(xml)

                val cmd =
                    AutopilotCommand(
                        action = step.action,
                        value = step.value,
                        target = step.target,
                        direction = step.direction
                    )

                val needsUiCheck = step.action in setOf("click_text", "click_id", "input_text")
                val elementExists =
                    if (!needsUiCheck) {
                        true
                    } else {
                        hasTargetOnScreen(cmd, nodes)
                    }

                if (!elementExists) {
                    // Adaptive recovery via LLM!
                    AvaAutopilotStateHolder.updateStep(
                        stepNum,
                        "Элемент не найден — адаптивное восстановление…",
                        "Элемент «${step.value}» не найден, подключаю LLM"
                    )
                    val remainingDesc =
                        steps.drop(index).joinToString(" -> ") { "${it.action}(${it.value})" }
                    val recoveryGoal =
                        "Выполни сценарий «${macro.name}». Локальный шаг $stepNum не нашёл элемент на экране. " +
                            "Адаптивно выполни оставшиеся шаги: $remainingDesc"
                    return AvaAutopilotEngine.runLoop(context, recoveryGoal, extraSystemRules)
                }

                val res = AvaAutopilotEngine.executeCommand(context, cmd, nodes)
                if (res.contains("not found", ignoreCase = true) || res.contains("failed", ignoreCase = true)) {
                    val remainingDesc =
                        steps.drop(index).joinToString(" -> ") { "${it.action}(${it.value})" }
                    val recoveryGoal =
                        "Выполни сценарий «${macro.name}». Ошибка на шаге $stepNum ($res). " +
                            "Адаптивно заверши шаги: $remainingDesc"
                    return AvaAutopilotEngine.runLoop(context, recoveryGoal, extraSystemRules)
                }

                delay(if (step.action == "open_app") 1400L else 800L)
            }

            val summary = "Алгоритм «${macro.name}» выполнен локально"
            AvaAutopilotStateHolder.finish(summary)
            summary
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppLogger.e(TAG, "Macro execution error", e)
            val err = e.message ?: "Ошибка выполнения алгоритма"
            AvaAutopilotStateHolder.fail(err)
            err
        }
    }

    private fun hasTargetOnScreen(cmd: AutopilotCommand, nodes: List<CompactUiNode>): Boolean {
        return when (cmd.action.lowercase()) {
            "click_text" ->
                nodes.any {
                    it.text.contains(cmd.value, ignoreCase = true) ||
                        it.desc.contains(cmd.value, ignoreCase = true)
                }
            "click_id" ->
                nodes.any {
                    it.resourceId.contains(cmd.value, ignoreCase = true)
                }
            "input_text" ->
                if (cmd.target.isNotBlank()) {
                    nodes.any {
                        it.resourceId.contains(cmd.target, ignoreCase = true) ||
                            it.text.contains(cmd.target, ignoreCase = true) ||
                            it.editable
                    }
                } else {
                    nodes.any { it.editable }
                }
            else -> true
        }
    }

    private fun normalizePhrase(text: String): String {
        return text.lowercase()
            .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
