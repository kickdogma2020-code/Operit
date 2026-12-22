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
    val message: String
)

class MacroStepRunner(
    private val context: Context,
    private val overlay: MacroOverlayController
) {
    @Volatile var isCancelled: Boolean = false
        private set

    fun cancel() { isCancelled = true }

    suspend fun run(title: String, stepsJson: String): MacroExecutionResult =
        withContext(Dispatchers.IO) {
            isCancelled = false
            val steps = MacroStepJson.decode(stepsJson).getOrElse {
                return@withContext MacroExecutionResult(false, "Ошибка JSON: ${it.message}")
            }
            if (steps.isEmpty()) {
                return@withContext MacroExecutionResult(false, "Список шагов пуст")
            }

            overlay.show("Старт: $title") { cancel() }
            try {
                for ((idx, step) in steps.withIndex()) {
                    if (isCancelled) return@withContext MacroExecutionResult(false, "Остановлено пользователем")
                    val num = idx + 1
                    overlay.updateText("Шаг $num/${steps.size}: ${step.describe()}")

                    val ok = when (step) {
                        is MacroStepItem.OpenApp -> {
                            val intent = context.packageManager.getLaunchIntentForPackage(step.packageName)
                                ?: return@withContext MacroExecutionResult(false, "Приложение ${step.packageName} не найдено")
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            val started = runCatching { context.startActivity(intent) }.isSuccess
                            if (started) delay(800L)
                            started
                        }
                        is MacroStepItem.OpenDeepLink -> {
                            val uri = runCatching { Uri.parse(step.uri) }.getOrNull()
                                ?: return@withContext MacroExecutionResult(false, "Неверный URI: ${step.uri}")
                            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            val started = runCatching { context.startActivity(intent) }.isSuccess
                            if (started) delay(800L)
                            started
                        }
                        is MacroStepItem.Wait -> {
                            cancellableDelay(step.ms.coerceIn(0L, 60_000L))
                        }
                        MacroStepItem.Back -> {
                            if (!AvaAccessibilityService.isEnabled()) {
                                return@withContext MacroExecutionResult(false, "Сервис Accessibility не подключён")
                            }
                            val res = AvaAccessibilityService.performBackAction()
                            if (res) delay(450L)
                            res
                        }
                        is MacroStepItem.ClickText -> retry { AvaAccessibilityService.clickByText(step.text) }
                        is MacroStepItem.ClickId -> retry { AvaAccessibilityService.clickByViewId(step.viewId) }
                        is MacroStepItem.InputText -> retry { AvaAccessibilityService.inputText(step.viewIdOrHint, step.value) }
                        is MacroStepItem.Scroll -> retry { AvaAccessibilityService.scroll(step.direction) }
                    }

                    if (!ok) {
                        val msg = "Сбой на шаге $num: ${step.describe()}"
                        overlay.updateText(msg)
                        delay(800L)
                        return@withContext MacroExecutionResult(false, msg)
                    }
                }
                overlay.updateText("Готово: $title")
                delay(500L)
                MacroExecutionResult(true, "Выполнено: $title")
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                overlay.hide()
            }
        }

    private suspend fun retry(block: () -> Boolean): Boolean {
        if (!AvaAccessibilityService.isEnabled()) return false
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
