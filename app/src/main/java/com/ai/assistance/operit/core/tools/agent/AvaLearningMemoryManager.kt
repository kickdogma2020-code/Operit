package com.ai.assistance.operit.core.tools.agent

import android.content.Context
import com.ai.assistance.operit.data.db.AppDatabase
import com.ai.assistance.operit.data.model.AvaLearningRuleEntity
import com.ai.assistance.operit.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object AvaLearningMemoryManager {
    private const val TAG = "AvaLearningMemory"

    suspend fun saveCorrectionRule(
        context: Context,
        situation: String,
        correctAction: String,
        ruleType: String = "correction"
    ): AvaLearningRuleEntity? {
        val cleanSituation = situation.trim().take(180)
        val cleanAction = correctAction.trim().take(240)
        if (cleanSituation.isEmpty() || cleanAction.isEmpty()) return null

        val dao = AppDatabase.getDatabase(context).avaLearningRuleDao()
        val existing = dao.getTopRules(50).firstOrNull {
            it.situation.equals(cleanSituation, ignoreCase = true) &&
                it.correctAction.equals(cleanAction, ignoreCase = true)
        }

        val entity =
            if (existing != null) {
                existing.copy(
                    hitCount = existing.hitCount + 1,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                AvaLearningRuleEntity(
                    id = UUID.randomUUID().toString(),
                    situation = cleanSituation,
                    correctAction = cleanAction,
                    ruleType = ruleType
                )
            }

        runCatching { dao.upsertRule(entity) }
            .onFailure { AppLogger.e(TAG, "Failed to save learning rule", it) }

        return entity
    }

    suspend fun saveSuccessfulRoute(
        context: Context,
        goal: String,
        stepsSummary: String
    ) {
        if (goal.isBlank() || stepsSummary.isBlank()) return
        saveCorrectionRule(
            context = context,
            situation = "Задача: ${goal.trim().take(100)}",
            correctAction = "Проверенный маршрут: ${stepsSummary.trim().take(200)}",
            ruleType = "route"
        )
    }

    suspend fun buildAutopilotMemoryPrompt(
        context: Context,
        goal: String,
        maxRules: Int = 6,
        maxMacros: Int = 8
    ): String {
        val db = AppDatabase.getDatabase(context)
        val allRules = runCatching { db.avaLearningRuleDao().getTopRules(40) }.getOrDefault(emptyList())
        val allMacros = runCatching { db.avaMacroDao().getAllMacrosOnce() }.getOrDefault(emptyList())

        val goalTokens =
            goal.lowercase()
                .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
                .split(" ")
                .filter { it.length > 2 }
                .toSet()

        val rankedRules =
            allRules
                .sortedByDescending { rule ->
                    val ruleText = "${rule.situation} ${rule.correctAction}".lowercase()
                    val overlap = goalTokens.count { token -> ruleText.contains(token) }
                    overlap * 100 + rule.hitCount * 5
                }
                .take(maxRules)

        val sb = StringBuilder()
        if (rankedRules.isNotEmpty()) {
            sb.appendLine("ПРАВИЛА И ПРЕДПОЧТЕНИЯ ПОЛЬЗОВАТЕЛЯ ИЗ ПАМЯТИ:")
            rankedRules.forEach { rule ->
                sb.appendLine("- Если [${rule.situation}] -> делать [${rule.correctAction}]")
            }
        }

        if (allMacros.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.appendLine()
            sb.appendLine("ДОСТУПНЫЕ СОХРАНЁННЫЕ МАКРОСЫ (можешь учитывать при планировании):")
            allMacros.take(maxMacros).forEach { macro ->
                sb.appendLine("- ${macro.name} (триггер: «${macro.voiceTrigger}»)")
            }
        }

        return sb.toString().trim()
    }

    suspend fun getRules(
        context: Context,
        limit: Int = 50
    ): List<AvaLearningRuleEntity> = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.getDatabase(context).avaLearningRuleDao().getTopRules(limit)
        }.onFailure {
            AppLogger.e(TAG, "Failed to load learning rules", it)
        }.getOrDefault(emptyList())
    }

    suspend fun deleteRule(
        context: Context,
        rule: AvaLearningRuleEntity
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            AppDatabase.getDatabase(context).avaLearningRuleDao().deleteRule(rule.id)
            true
        }.onFailure {
            AppLogger.e(TAG, "Failed to delete learning rule id=${rule.id}", it)
        }.getOrDefault(false)
    }
}
