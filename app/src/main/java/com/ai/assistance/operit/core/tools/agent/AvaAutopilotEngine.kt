package com.ai.assistance.operit.core.tools.agent

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.ai.assistance.operit.api.chat.llmprovider.AIServiceFactory
import com.ai.assistance.operit.core.chat.hooks.PromptTurn
import com.ai.assistance.operit.core.chat.hooks.PromptTurnKind
import com.ai.assistance.operit.data.model.FunctionType
import com.ai.assistance.operit.data.preferences.FunctionalConfigManager
import com.ai.assistance.operit.data.preferences.ModelConfigManager
import com.ai.assistance.operit.data.repository.UIHierarchyManager
import com.ai.assistance.operit.services.AvaAccessibilityService
import com.ai.assistance.operit.services.floating.AvaAutopilotOverlayService
import com.ai.assistance.operit.util.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

data class CompactUiNode(
    val index: Int,
    val text: String,
    val desc: String,
    val resourceId: String,
    val className: String,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val cx: Int,
    val cy: Int
)

data class AutopilotCommand(
    val action: String,
    val value: String = "",
    val target: String = "",
    val direction: String = "down",
    val reason: String = ""
)

object AvaAutopilotEngine {
    private const val TAG = "AvaAutopilotEngine"
    private const val MAX_STEPS = 20
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun launchGoal(
        context: Context,
        goal: String,
        extraSystemRules: String = "",
        onComplete: ((String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val trimmedGoal = goal.trim()
        if (trimmedGoal.isEmpty()) return

        if (AvaAutopilotStateHolder.state.value.isRunning) {
            AvaAutopilotStateHolder.requestStop()
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(appContext)) {
            runCatching {
                appContext.startService(Intent(appContext, AvaAutopilotOverlayService::class.java))
            }.onFailure { AppLogger.e(TAG, "Failed to start overlay service", it) }
        }

        val job =
            scope.launch {
                val summary = runLoop(appContext, trimmedGoal, extraSystemRules)
                onComplete?.invoke(summary)
            }
        AvaAutopilotStateHolder.attachJob(job)
    }

    suspend fun runLoop(
        context: Context,
        goal: String,
        extraSystemRules: String = ""
    ): String {
        AvaAutopilotStateHolder.start(goal)
        val history = mutableListOf<String>()
        val memoryPrompt = AvaLearningMemoryManager.buildAutopilotMemoryPrompt(context, goal)
        val combinedSystemRules =
            listOf(memoryPrompt, extraSystemRules.trim())
                .filter { it.isNotBlank() }
                .joinToString("\n\n")

        return try {
            if (!isAccessibilityEnabledAnywhere(context)) {
                val msg = "Служба специальных возможностей (Accessibility) не включена"
                AvaAutopilotStateHolder.fail(msg)
                return msg
            }

            for (step in 1..MAX_STEPS) {
                if (!AvaAutopilotStateHolder.state.value.isRunning) {
                    return "Остановлено пользователем"
                }

                // 1. OBSERVE
                AvaAutopilotStateHolder.updateStep(step, "Шаг $step: Анализ экрана…")
                var xml = UIHierarchyManager.getUIHierarchy(context)
                if (xml.isBlank()) {
                    delay(300)
                    xml = UIHierarchyManager.getUIHierarchy(context)
                }
                val (pkgName, activityName) = UIHierarchyManager.extractWindowInfo(xml)
                val nodes = parseCompactNodes(xml)
                val compactTree = formatCompactTree(pkgName, activityName, nodes)

                // 2. THINK
                AvaAutopilotStateHolder.updateStep(step, "Шаг $step: Принимаю решение…")
                val cmd = thinkNextAction(context, goal, history, compactTree, combinedSystemRules)
                val stepDesc = describeCommand(cmd)
                AvaAutopilotStateHolder.updateStep(step, "Шаг $step: $stepDesc", "Шаг $step: $stepDesc")

                if (cmd.action == "done") {
                    val doneText = cmd.reason.ifBlank { cmd.value.ifBlank { "Задача выполнена" } }
                    if (history.isNotEmpty()) {
                        AvaLearningMemoryManager.saveSuccessfulRoute(
                            context = context,
                            goal = goal,
                            stepsSummary = history.takeLast(6).joinToString(" -> ")
                        )
                    }
                    AvaAutopilotStateHolder.finish(doneText)
                    return doneText
                }

                // 3. ACT
                val result = executeCommand(context, cmd, nodes)
                history.add("Step $step [${cmd.action} ${cmd.value}]: $result")
                delay(900)
            }

            val limitMsg = "Достигнут лимит шагов ($MAX_STEPS)"
            AvaAutopilotStateHolder.finish(limitMsg)
            limitMsg
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppLogger.e(TAG, "Autopilot loop error", e)
            val errMsg = e.message ?: "Неизвестная ошибка автопилота"
            AvaAutopilotStateHolder.fail(errMsg)
            errMsg
        }
    }

    private suspend fun thinkNextAction(
        context: Context,
        goal: String,
        history: List<String>,
        compactTree: String,
        extraSystemRules: String
    ): AutopilotCommand {
        val functionalConfigManager = FunctionalConfigManager(context)
        val modelConfigManager = ModelConfigManager(context)

        val uiConfigId = functionalConfigManager.getConfigIdForFunction(FunctionType.UI_CONTROLLER)
        val chatConfigId = functionalConfigManager.getConfigIdForFunction(FunctionType.CHAT)
        val config =
            modelConfigManager.getModelConfig(uiConfigId)?.takeIf { it.apiKey.isNotBlank() || it.apiEndpoint.isNotBlank() }
                ?: modelConfigManager.getModelConfig(chatConfigId)
                ?: throw IllegalStateException("Не настроена модель в разделе «Мозг (API)»")

        val aiService = AIServiceFactory.createService(config, modelConfigManager, context)
        val systemPrompt = buildString {
            appendLine("Ты — автономный модуль управления Android-устройством AVA (цикл Observe -> Think -> Act).")
            appendLine("Отвечай СТРОГО одним JSON-объектом без пояснений и markdown.")
            appendLine("Доступные команды:")
            appendLine("""{"action":"click_text","value":"текст или описание элемента","reason":"зачем"}""")
            appendLine("""{"action":"click_id","value":"resource-id элемента","reason":"зачем"}""")
            appendLine("""{"action":"input_text","target":"id или текст поля (опционально)","value":"вводимый текст","reason":"зачем"}""")
            appendLine("""{"action":"scroll","direction":"down|up|left|right","reason":"зачем"}""")
            appendLine("""{"action":"back","reason":"зачем"}""")
            appendLine("""{"action":"open_app","value":"packageName или название приложения","reason":"зачем"}""")
            appendLine("""{"action":"done","reason":"краткий итог для пользователя на русском"}""")
            if (extraSystemRules.isNotBlank()) {
                appendLine()
                appendLine(extraSystemRules)
            }
        }

        val userPrompt = buildString {
            appendLine("ЦЕЛЬ: $goal")
            if (history.isNotEmpty()) {
                appendLine("ИСТОРИЯ ШАГОВ:")
                history.takeLast(8).forEach { appendLine("- $it") }
            }
            appendLine("ТЕКУЩИЙ ЭКРАН:")
            appendLine(compactTree)
        }

        val turns =
            listOf(
                PromptTurn(kind = PromptTurnKind.SYSTEM, content = systemPrompt),
                PromptTurn(kind = PromptTurnKind.USER, content = userPrompt)
            )

        val responseBuilder = StringBuilder()
        val stream =
            aiService.sendMessage(
                context = context,
                chatHistory = turns,
                enableThinking = false,
                stream = false,
                recordTokenUsage = false
            )
        stream.collect { chunk -> responseBuilder.append(chunk) }

        return parseCommandJson(responseBuilder.toString())
    }

    suspend fun executeCommand(
        context: Context,
        cmd: AutopilotCommand,
        nodes: List<CompactUiNode>
    ): String {
        return when (cmd.action.lowercase()) {
            "click_text" -> {
                val query = cmd.value.trim()
                val match =
                    nodes.firstOrNull {
                        it.text.equals(query, ignoreCase = true) || it.desc.equals(query, ignoreCase = true)
                    } ?: nodes.firstOrNull {
                        it.text.contains(query, ignoreCase = true) || it.desc.contains(query, ignoreCase = true)
                    }
                if (match != null && match.cx > 0 && match.cy > 0) {
                    val ok = UIHierarchyManager.performClick(context, match.cx, match.cy)
                    if (ok) "clicked '${cmd.value}' at (${match.cx},${match.cy})" else "click failed"
                } else {
                    "element with text '${cmd.value}' not found"
                }
            }

            "click_id" -> {
                val query = cmd.value.trim()
                val match =
                    nodes.firstOrNull {
                        it.resourceId.equals(query, ignoreCase = true) ||
                            it.resourceId.endsWith(":id/$query", ignoreCase = true) ||
                            it.resourceId.contains(query, ignoreCase = true)
                    }
                if (match != null && match.cx > 0 && match.cy > 0) {
                    val ok = UIHierarchyManager.performClick(context, match.cx, match.cy)
                    if (ok) "clicked id '${cmd.value}' at (${match.cx},${match.cy})" else "click id failed"
                } else {
                    "element with id '${cmd.value}' not found"
                }
            }

            "input_text" -> {
                val targetQuery = cmd.target.trim()
                if (targetQuery.isNotEmpty()) {
                    val targetNode =
                        nodes.firstOrNull {
                            it.resourceId.contains(targetQuery, ignoreCase = true) ||
                                it.text.contains(targetQuery, ignoreCase = true) ||
                                it.desc.contains(targetQuery, ignoreCase = true)
                        }
                    if (targetNode != null && targetNode.cx > 0 && targetNode.cy > 0) {
                        UIHierarchyManager.performClick(context, targetNode.cx, targetNode.cy)
                        delay(300)
                    }
                } else {
                    val editableNode = nodes.firstOrNull { it.editable && it.cx > 0 && it.cy > 0 }
                    if (editableNode != null) {
                        UIHierarchyManager.performClick(context, editableNode.cx, editableNode.cy)
                        delay(250)
                    }
                }

                val focusedId = UIHierarchyManager.findFocusedNodeId(context)
                if (!focusedId.isNullOrBlank()) {
                    val ok = UIHierarchyManager.setTextOnNode(context, focusedId, cmd.value)
                    if (ok) "entered text into focused field" else "failed to set text"
                } else {
                    val fallbackId = nodes.firstOrNull { it.editable && it.resourceId.isNotBlank() }?.resourceId
                    if (fallbackId != null && UIHierarchyManager.setTextOnNode(context, fallbackId, cmd.value)) {
                        "entered text into $fallbackId"
                    } else {
                        "no focused input field found"
                    }
                }
            }

            "scroll" -> {
                val dm = context.resources.displayMetrics
                val w = dm.widthPixels
                val h = dm.heightPixels
                val ok =
                    when (cmd.direction.lowercase()) {
                        "up" -> UIHierarchyManager.performSwipe(context, w / 2, (h * 0.30).toInt(), w / 2, (h * 0.78).toInt(), 380L)
                        "left" -> UIHierarchyManager.performSwipe(context, (w * 0.80).toInt(), h / 2, (w * 0.20).toInt(), h / 2, 350L)
                        "right" -> UIHierarchyManager.performSwipe(context, (w * 0.20).toInt(), h / 2, (w * 0.80).toInt(), h / 2, 350L)
                        else -> UIHierarchyManager.performSwipe(context, w / 2, (h * 0.75).toInt(), w / 2, (h * 0.28).toInt(), 380L)
                    }
                if (ok) "scrolled ${cmd.direction}" else "scroll failed"
            }

            "back" -> {
                val ok = UIHierarchyManager.performGlobalAction(context, AccessibilityService.GLOBAL_ACTION_BACK)
                if (ok) "pressed back" else "back failed"
            }

            "open_app" -> {
                val query = cmd.value.trim()
                val pm = context.packageManager
                val directIntent = pm.getLaunchIntentForPackage(query)
                val targetIntent =
                    directIntent ?: run {
                        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
                        val matched =
                            resolveInfos.firstOrNull { info ->
                                val label = info.loadLabel(pm).toString()
                                label.equals(query, ignoreCase = true) ||
                                    label.contains(query, ignoreCase = true) ||
                                    info.activityInfo.packageName.contains(query, ignoreCase = true)
                            }
                        matched?.let { pm.getLaunchIntentForPackage(it.activityInfo.packageName) }
                    }
                if (targetIntent != null) {
                    targetIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(targetIntent)
                    "opened app '$query'"
                } else {
                    "app '$query' not found"
                }
            }

            else -> "unknown action '${cmd.action}'"
        }
    }

    fun parseCompactNodes(xmlHierarchy: String): List<CompactUiNode> {
        if (xmlHierarchy.isBlank()) return emptyList()
        val result = mutableListOf<CompactUiNode>()
        var index = 0
        runCatching {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xmlHierarchy))
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "node") {
                    val text = parser.getAttributeValue(null, "text").orEmpty().trim()
                    val desc = parser.getAttributeValue(null, "content-desc").orEmpty().trim()
                    val resId = parser.getAttributeValue(null, "resource-id").orEmpty().trim()
                    val cls = parser.getAttributeValue(null, "class").orEmpty().substringAfterLast('.')
                    val clickable = parser.getAttributeValue(null, "clickable") == "true"
                    val editable = parser.getAttributeValue(null, "editable") == "true" || cls.contains("EditText", ignoreCase = true)
                    val scrollable = parser.getAttributeValue(null, "scrollable") == "true"
                    val boundsStr = parser.getAttributeValue(null, "bounds").orEmpty()

                    val (cx, cy) = parseBoundsCenter(boundsStr)
                    if (clickable || editable || scrollable || text.isNotEmpty() || desc.isNotEmpty()) {
                        result.add(
                            CompactUiNode(
                                index = index++,
                                text = text.take(60),
                                desc = desc.take(60),
                                resourceId = resId.substringAfterLast('/'),
                                className = cls,
                                clickable = clickable,
                                editable = editable,
                                scrollable = scrollable,
                                cx = cx,
                                cy = cy
                            )
                        )
                        if (result.size >= 85) break
                    }
                }
                eventType = parser.next()
            }
        }
        return result
    }

    private fun parseBoundsCenter(bounds: String): Pair<Int, Int> {
        val match = Regex("\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]").find(bounds) ?: return 0 to 0
        val (l, t, r, b) = match.destructured
        val cx = (l.toInt() + r.toInt()) / 2
        val cy = (t.toInt() + b.toInt()) / 2
        return cx to cy
    }

    private fun formatCompactTree(
        pkgName: String?,
        activityName: String?,
        nodes: List<CompactUiNode>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("App: ${pkgName ?: "unknown"} | Screen: ${activityName ?: "unknown"}")
        nodes.forEach { n ->
            val flags = buildList {
                if (n.clickable) add("click")
                if (n.editable) add("input")
                if (n.scrollable) add("scroll")
            }.joinToString(",")
            sb.append("[${n.index}] ${n.className}")
            if (flags.isNotEmpty()) sb.append("($flags)")
            if (n.text.isNotEmpty()) sb.append(" text=\"${n.text}\"")
            if (n.desc.isNotEmpty()) sb.append(" desc=\"${n.desc}\"")
            if (n.resourceId.isNotEmpty()) sb.append(" id=\"${n.resourceId}\"")
            sb.appendLine(" @(${n.cx},${n.cy})")
        }
        return sb.toString()
    }

    private fun parseCommandJson(raw: String): AutopilotCommand {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start == -1 || end <= start) {
            return AutopilotCommand(action = "done", reason = raw.trim().take(200))
        }
        return runCatching {
            val obj = JSONObject(raw.substring(start, end + 1))
            AutopilotCommand(
                action = obj.optString("action", "done"),
                value = obj.optString("value", ""),
                target = obj.optString("target", ""),
                direction = obj.optString("direction", "down"),
                reason = obj.optString("reason", "")
            )
        }.getOrElse {
            AutopilotCommand(action = "done", reason = "Не удалось разобрать команду модели")
        }
    }

    private fun describeCommand(cmd: AutopilotCommand): String {
        if (cmd.reason.isNotBlank()) return cmd.reason
        return when (cmd.action.lowercase()) {
            "click_text" -> "Нажимаю «${cmd.value}»"
            "click_id" -> "Нажимаю элемент ${cmd.value}"
            "input_text" -> "Ввожу текст «${cmd.value.take(24)}»"
            "scroll" -> "Прокручиваю экран (${cmd.direction})"
            "back" -> "Нажимаю «Назад»"
            "open_app" -> "Открываю ${cmd.value}"
            "done" -> "Готово"
            else -> cmd.action
        }
    }

    private fun isAccessibilityEnabledAnywhere(context: Context): Boolean {
        if (runCatching { AvaAccessibilityService.isEnabled() }.getOrDefault(false)) {
            return true
        }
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
}
