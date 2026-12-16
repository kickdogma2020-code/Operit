package com.ai.assistance.operit.core.tools.agent

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AvaAutopilotUiState(
    val isRunning: Boolean = false,
    val goal: String = "",
    val currentStepIndex: Int = 0,
    val statusText: String = "",
    val stepLogs: List<String> = emptyList(),
    val lastError: String? = null,
    val isRecordingMacro: Boolean = false,
    val wasStoppedByUser: Boolean = false,
    val lastStoppedContext: String = ""
)

object AvaAutopilotStateHolder {
    private val _state = MutableStateFlow(AvaAutopilotUiState())
    val state: StateFlow<AvaAutopilotUiState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    fun attachJob(job: Job) {
        activeJob = job
    }

    fun start(goal: String) {
        _state.update {
            it.copy(
                isRunning = true,
                goal = goal,
                currentStepIndex = 0,
                statusText = "Анализ экрана…",
                stepLogs = listOf("Цель: $goal"),
                lastError = null,
                wasStoppedByUser = false,
                lastStoppedContext = ""
            )
        }
    }

    fun updateStep(stepIndex: Int, statusText: String, logLine: String? = null) {
        _state.update { current ->
            val nextLogs =
                if (logLine.isNullOrBlank()) current.stepLogs
                else (current.stepLogs + logLine).takeLast(30)
            current.copy(
                currentStepIndex = stepIndex,
                statusText = statusText,
                stepLogs = nextLogs
            )
        }
    }

    fun finish(summary: String) {
        activeJob = null
        _state.update { current ->
            current.copy(
                isRunning = false,
                statusText = summary,
                stepLogs = (current.stepLogs + "Готово: $summary").takeLast(30)
            )
        }
    }

    fun fail(error: String) {
        activeJob = null
        _state.update { current ->
            current.copy(
                isRunning = false,
                statusText = "Ошибка: $error",
                lastError = error,
                stepLogs = (current.stepLogs + "Ошибка: $error").takeLast(30)
            )
        }
    }

    fun requestStop() {
        val job = activeJob
        activeJob = null
        job?.cancel()
        _state.update { current ->
            val stoppedCtx =
                if (current.goal.isNotBlank()) {
                    "${current.goal} (${current.statusText})"
                } else {
                    current.statusText
                }
            current.copy(
                isRunning = false,
                statusText = "Остановлено пользователем",
                wasStoppedByUser = current.goal.isNotBlank(),
                lastStoppedContext = stoppedCtx,
                stepLogs = (current.stepLogs + "Автопилот остановлен").takeLast(30)
            )
        }
    }

    fun clearStoppedPrompt() {
        _state.update { it.copy(wasStoppedByUser = false, lastStoppedContext = "") }
    }

    fun setRecordingMacro(recording: Boolean) {
        _state.update { it.copy(isRecordingMacro = recording) }
    }
}
