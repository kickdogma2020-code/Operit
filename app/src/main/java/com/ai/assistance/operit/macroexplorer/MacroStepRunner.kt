package com.ai.assistance.operit.macroexplorer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.AvaAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class MacroStepOutcome(
    val stepIndex: Int,
    val description: String,
    val succeeded: Boolean
)

data class MacroExecutionResult(
    val succeeded: Boolean,
    val message: String,
    val failedStepDescription: String? = null,
    val targetPackage: String? = null,
    val failedStepIndex: Int? = null,
    val stepOutcomes: List<MacroStepOutcome> = emptyList()
)

fun buildMacroFailureSituation(
    macroTitle: String,
    result: MacroExecutionResult
): String = buildString {
    append("Макрос «").append(macroTitle.ifBlank { "Без названия" }).append("»")
    if (!result.targetPackage.isNullOrBlank()) {
        append(" [").append(result.targetPackage).append("]")
    }
    if (!result.failedStepDescription.isNullOrBlank()) {
        append(" — ").append(result.failedStepDescription)
    }
    if (result.message.isNotBlank() && result.message != result.failedStepDescription) {
        append(": ").append(result.message)
    }
}

class MacroStepRunner(
    private val context: Context,
    private val overlay: MacroOverlayController
) {
    @Volatile var isCancelled: Boolean = false
        private set

    fun cancel() { isCancelled = true }

    suspend fun run(
        title: String,
        stepsJson: String,
        targetPackage: String? = null,
        onStepStatus: ((stepIndex: Int, totalSteps: Int, statusText: String) -> Unit)? = null
    ): MacroExecutionResult =
        withContext(Dispatchers.IO) {
            isCancelled = false
            val initialPackage = targetPackage?.takeIf { it.isNotBlank() }

            val steps = MacroStepJson.decode(stepsJson).getOrElse {
                val msg = "Ошибка JSON: ${it.message}"
                notifyStep(onStepStatus, 0, 0, msg)
                return@withContext MacroExecutionResult(
                    succeeded = false,
                    message = msg,
                    failedStepDescription = "Разбор JSON шагов",
                    targetPackage = initialPackage
                )
            }
            if (steps.isEmpty()) {
                val msg = "Список шагов пуст"
                notifyStep(onStepStatus, 0, 0, msg)
                return@withContext MacroExecutionResult(
                    succeeded = false,
                    message = msg,
                    failedStepDescription = "Проверка списка шагов",
                    targetPackage = initialPackage
                )
            }

            var currentPackage: String? = initialPackage
                ?: steps.firstNotNullOfOrNull {
                    (it as? MacroStepItem.OpenApp)?.packageName?.takeIf(String::isNotBlank)
                }

            val startText = "Старт: $title"
            overlay.show(startText) { cancel() }
            notifyStep(onStepStatus, 0, steps.size, startText)

            val outcomes = mutableListOf<MacroStepOutcome>()

            try {
                for ((idx, step) in steps.withIndex()) {
                    val num = idx + 1
                    val stepDesc = step.describe()
                    val stepLabel = "Шаг $num/${steps.size}: $stepDesc"

                    if (isCancelled) {
                        val msg = "Остановлено пользователем"
                        outcomes.add(MacroStepOutcome(num, stepDesc, false))
                        overlay.updateText(msg)
                        notifyStep(onStepStatus, num, steps.size, msg)
                        return@withContext MacroExecutionResult(
                            succeeded = false,
                            message = msg,
                            failedStepDescription = stepLabel,
                            targetPackage = currentPackage,
                            failedStepIndex = num,
                            stepOutcomes = outcomes.toList()
                        )
                    }

                    overlay.updateText(stepLabel)
                    notifyStep(onStepStatus, num, steps.size, stepLabel)

                    val ok = when (step) {
                        is MacroStepItem.OpenApp -> {
                            currentPackage = step.packageName.ifBlank { currentPackage }
                            val intent = runCatching {
                                context.packageManager.getLaunchIntentForPackage(step.packageName)
                            }.getOrNull()
                                ?: run {
                                    val msg = "Приложение ${step.packageName} не найдено"
                                    outcomes.add(MacroStepOutcome(num, stepDesc, false))
                                    overlay.updateText(msg)
                                    notifyStep(onStepStatus, num, steps.size, msg)
                                    return@withContext MacroExecutionResult(
                                        succeeded = false,
                                        message = msg,
                                        failedStepDescription = stepLabel,
                                        targetPackage = currentPackage,
                                        failedStepIndex = num,
                                        stepOutcomes = outcomes.toList()
                                    )
                                }
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            val started = runCatching { context.startActivity(intent) }.isSuccess
                            if (started) delay(800L)
                            started
                        }
                        is MacroStepItem.OpenDeepLink -> {
                            val uri = runCatching { Uri.parse(step.uri) }.getOrNull()
                                ?: run {
                                    val msg = "Неверный URI: ${step.uri}"
                                    outcomes.add(MacroStepOutcome(num, stepDesc, false))
                                    overlay.updateText(msg)
                                    notifyStep(onStepStatus, num, steps.size, msg)
                                    return@withContext MacroExecutionResult(
                                        succeeded = false,
                                        message = msg,
                                        failedStepDescription = stepLabel,
                                        targetPackage = currentPackage,
                                        failedStepIndex = num,
                                        stepOutcomes = outcomes.toList()
                                    )
                                }
                            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            val started = runCatching { context.startActivity(intent) }.isSuccess
                            if (started) delay(800L)
                            started
                        }
                        is MacroStepItem.Wait -> {
                            cancellableDelay(step.ms.coerceIn(0L, 60_000L))
                        }
                        MacroStepItem.Back -> {
                            if (!isAccessibilityReady()) {
                                val enabledInSystem = isAccessibilityEnabledInSystem()
                                val msg = if (enabledInSystem) {
                                    "Служба специальных возможностей включена, но переподключается. Повторите через пару секунд."
                                } else {
                                    "Сервис Accessibility не подключён"
                                }
                                outcomes.add(MacroStepOutcome(num, stepDesc, false))
                                overlay.updateText(msg)
                                notifyStep(onStepStatus, num, steps.size, msg)
                                return@withContext MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = if (enabledInSystem) "$stepLabel (переподключение службы)" else "$stepLabel (Accessibility выключен)",
                                    targetPackage = currentPackage,
                                    failedStepIndex = num,
                                    stepOutcomes = outcomes.toList()
                                )
                            }
                            val res = runCatching { AvaAccessibilityService.performBackAction() }.getOrDefault(false)
                            if (res) delay(450L)
                            res
                        }
                        is MacroStepItem.ClickText -> retry {
                            runCatching { AvaAccessibilityService.clickByText(step.text) }.getOrDefault(false)
                        }
                        is MacroStepItem.ClickId -> retry {
                            runCatching { AvaAccessibilityService.clickByViewId(step.viewId) }.getOrDefault(false)
                        }
                        is MacroStepItem.InputText -> retry {
                            runCatching { AvaAccessibilityService.inputText(step.viewIdOrHint, step.value) }.getOrDefault(false)
                        }
                        is MacroStepItem.Scroll -> retry {
                            runCatching { AvaAccessibilityService.scroll(step.direction) }.getOrDefault(false)
                        }
                    }

                    if (!ok) {
                        outcomes.add(MacroStepOutcome(num, stepDesc, false))
                        val result = when {
                            isCancelled -> {
                                val msg = "Остановлено пользователем на шаге $num: $stepDesc"
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = stepLabel,
                                    targetPackage = currentPackage,
                                    failedStepIndex = num,
                                    stepOutcomes = outcomes.toList()
                                )
                            }
                            isAccessibilityStep(step) && !isAccessibilityReady() -> {
                                val enabledInSystem = isAccessibilityEnabledInSystem()
                                val msg = if (enabledInSystem) {
                                    "Служба специальных возможностей включена, но ещё не ответила (шаг $num: $stepDesc)"
                                } else {
                                    "Сервис Accessibility не подключён (шаг $num: $stepDesc)"
                                }
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = if (enabledInSystem) "$stepLabel (ожидание службы)" else "$stepLabel (Accessibility выключен)",
                                    targetPackage = currentPackage,
                                    failedStepIndex = num,
                                    stepOutcomes = outcomes.toList()
                                )
                            }
                            else -> {
                                val msg = "Сбой на шаге $num: $stepDesc"
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = stepLabel,
                                    targetPackage = currentPackage,
                                    failedStepIndex = num,
                                    stepOutcomes = outcomes.toList()
                                )
                            }
                        }
                        overlay.updateText(result.message)
                        notifyStep(onStepStatus, num, steps.size, result.message)
                        if (!isCancelled) delay(700L)
                        return@withContext result
                    }
                    outcomes.add(MacroStepOutcome(num, stepDesc, true))
                }
                val doneText = "Готово: $title"
                overlay.updateText(doneText)
                notifyStep(onStepStatus, steps.size, steps.size, doneText)
                delay(500L)
                MacroExecutionResult(
                    succeeded = true,
                    message = "Выполнено: $title",
                    failedStepDescription = null,
                    targetPackage = currentPackage,
                    stepOutcomes = outcomes.toList()
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val msg = "Ошибка выполнения: ${e.message ?: "неизвестный сбой"}"
                overlay.updateText(msg)
                notifyStep(onStepStatus, 0, steps.size, msg)
                MacroExecutionResult(
                    succeeded = false,
                    message = msg,
                    failedStepDescription = "Выполнение «$title»",
                    targetPackage = currentPackage
                )
            } finally {
                overlay.hide()
            }
        }

    private fun isAccessibilityReady(): Boolean =
        runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false)

    private fun isAccessibilityEnabledInSystem(): Boolean {
        if (runCatching { UIHierarchyManager.isAccessibilityServiceEnabled(context) }.getOrDefault(false)) {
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

    private fun isAccessibilityStep(step: MacroStepItem): Boolean = when (step) {
        MacroStepItem.Back,
        is MacroStepItem.ClickText,
        is MacroStepItem.ClickId,
        is MacroStepItem.InputText,
        is MacroStepItem.Scroll -> true
        is MacroStepItem.OpenApp,
        is MacroStepItem.OpenDeepLink,
        is MacroStepItem.Wait -> false
    }

    private fun notifyStep(
        callback: ((Int, Int, String) -> Unit)?,
        stepIndex: Int,
        totalSteps: Int,
        text: String
    ) {
        if (callback != null) {
            runCatching { callback(stepIndex, totalSteps, text) }
        }
    }

    private suspend fun retry(block: () -> Boolean): Boolean {
        if (!isAccessibilityReady()) return false
        repeat(3) { attempt ->
            if (isCancelled) return false
            if (block()) {
                delay(450L)
                return !isCancelled
            }
            if (attempt < 2) {
                if (!cancellableDelay(500L)) return false
            }
        }
        return false
    }

    private suspend fun cancellableDelay(ms: Long): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            if (isCancelled) return false
            delay(100L)
        }
        return !isCancelled
    }
}
