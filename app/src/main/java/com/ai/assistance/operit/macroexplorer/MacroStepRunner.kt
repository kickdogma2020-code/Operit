package com.ai.assistance.operit.macroexplorer

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ai.assistance.operit.services.AvaAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class MacroExecutionResult(
    val succeeded: Boolean,
    val message: String,
    val failedStepDescription: String? = null,
    val targetPackage: String? = null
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

            try {
                for ((idx, step) in steps.withIndex()) {
                    val num = idx + 1
                    val stepLabel = "Шаг $num/${steps.size}: ${step.describe()}"

                    if (isCancelled) {
                        val msg = "Остановлено пользователем"
                        overlay.updateText(msg)
                        notifyStep(onStepStatus, num, steps.size, msg)
                        return@withContext MacroExecutionResult(
                            succeeded = false,
                            message = msg,
                            failedStepDescription = stepLabel,
                            targetPackage = currentPackage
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
                                    overlay.updateText(msg)
                                    notifyStep(onStepStatus, num, steps.size, msg)
                                    return@withContext MacroExecutionResult(
                                        succeeded = false,
                                        message = msg,
                                        failedStepDescription = stepLabel,
                                        targetPackage = currentPackage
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
                                    overlay.updateText(msg)
                                    notifyStep(onStepStatus, num, steps.size, msg)
                                    return@withContext MacroExecutionResult(
                                        succeeded = false,
                                        message = msg,
                                        failedStepDescription = stepLabel,
                                        targetPackage = currentPackage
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
                                val msg = "Сервис Accessibility не подключён"
                                overlay.updateText(msg)
                                notifyStep(onStepStatus, num, steps.size, msg)
                                return@withContext MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = "$stepLabel (Accessibility выключен)",
                                    targetPackage = currentPackage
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
                        val result = when {
                            isCancelled -> {
                                val msg = "Остановлено пользователем на шаге $num: ${step.describe()}"
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = stepLabel,
                                    targetPackage = currentPackage
                                )
                            }
                            isAccessibilityStep(step) && !isAccessibilityReady() -> {
                                val msg = "Сервис Accessibility не подключён (шаг $num: ${step.describe()})"
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = "$stepLabel (Accessibility выключен)",
                                    targetPackage = currentPackage
                                )
                            }
                            else -> {
                                val msg = "Сбой на шаге $num: ${step.describe()}"
                                MacroExecutionResult(
                                    succeeded = false,
                                    message = msg,
                                    failedStepDescription = stepLabel,
                                    targetPackage = currentPackage
                                )
                            }
                        }
                        overlay.updateText(result.message)
                        notifyStep(onStepStatus, num, steps.size, result.message)
                        if (!isCancelled) delay(700L)
                        return@withContext result
                    }
                }
                val doneText = "Готово: $title"
                overlay.updateText(doneText)
                notifyStep(onStepStatus, steps.size, steps.size, doneText)
                delay(500L)
                MacroExecutionResult(
                    succeeded = true,
                    message = "Выполнено: $title",
                    failedStepDescription = null,
                    targetPackage = currentPackage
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
