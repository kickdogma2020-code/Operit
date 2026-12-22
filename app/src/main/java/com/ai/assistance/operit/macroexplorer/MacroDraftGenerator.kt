package com.ai.assistance.operit.macroexplorer

import android.content.Context
import com.ai.assistance.operit.data.model.FunctionType
import com.ai.assistance.operit.data.preferences.FunctionalConfigManager
import com.ai.assistance.operit.data.preferences.ModelConfigManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Автогенерация безопасных черновиков макросов через уже настроенный LLM-прокси AVA.
 * Не хранит отдельные API-ключи, не использует kotlinx.serialization и не меняет Room-схему.
 */
class MacroDraftGenerator(private val context: Context) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun generateDraftsForApp(app: ScannedAppRecord): Result<List<SavedMacroRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                MacroExplorerStore.ensureLoaded(context)
                val nodes = MacroExplorerStore.getNodesFor(app.packageName)
                val edges = MacroExplorerStore.getEdgesFor(app.packageName)

                require(app.deepLinks.isNotEmpty() || nodes.isNotEmpty() || edges.isNotEmpty()) {
                    "Нет deep links или собранного графа экранов. Сначала нажмите «Изучить UI»."
                }

                val functionalConfigManager = FunctionalConfigManager(context)
                val modelConfigManager = ModelConfigManager(context)
                val configId = functionalConfigManager.getConfigIdForFunction(FunctionType.CHAT)
                val config = modelConfigManager.getModelConfig(configId)
                    ?: error("Не найдена конфигурация модели для чата")

                val endpointUrl = buildChatCompletionsUrl(config.apiEndpoint)
                val apiKey = config.apiKey.trim()
                val modelName = config.modelName.trim()
                require(modelName.isNotBlank()) { "Не указано имя модели в настройках «Мозг (API)»" }

                val contextJson = buildCompactContextJson(app, nodes, edges)
                val requestBodyJson = buildRequestBodyJson(modelName, contextJson)

                val requestBuilder = Request.Builder()
                    .url(endpointUrl)
                    .post(requestBodyJson.toRequestBody(JSON_MEDIA_TYPE))
                    .header("Content-Type", "application/json")
                if (apiKey.isNotBlank()) {
                    requestBuilder.header("Authorization", "Bearer $apiKey")
                }

                val rawContent = httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val preview = bodyText.take(240).replace('\n', ' ')
                        error("Ошибка LLM (${response.code}): ${preview.ifBlank { response.message }}")
                    }
                    extractAssistantText(bodyText)
                }

                val parsedDrafts = parseAndSanitizeDrafts(rawContent, app)
                require(parsedDrafts.isNotEmpty()) {
                    "Модель не вернула ни одного корректного безопасного черновика"
                }

                val saved = mutableListOf<SavedMacroRecord>()
                for (draft in parsedDrafts) {
                    saved.add(MacroExplorerStore.saveMacro(context, draft))
                }
                saved
            }
        }

    private fun buildChatCompletionsUrl(rawEndpoint: String): String {
        val trimmed = rawEndpoint.trim().trimEnd('/')
        require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            "Некорректный URL прокси в настройках «Мозг (API)»"
        }
        return when {
            trimmed.endsWith("/chat/completions", ignoreCase = true) -> trimmed
            VERSION_SUFFIX_REGEX.containsMatchIn(trimmed) -> "$trimmed/chat/completions"
            trimmed.endsWith("/openai", ignoreCase = true) -> "$trimmed/v1/chat/completions"
            else -> "$trimmed/v1/chat/completions"
        }
    }

    private fun buildCompactContextJson(
        app: ScannedAppRecord,
        nodes: List<ScreenNodeRecord>,
        edges: List<UiEdgeRecord>
    ): String {
        val root = JSONObject()
            .put("packageName", app.packageName)
            .put("appName", app.appName)

        val deepLinksArr = JSONArray()
        app.deepLinks
            .map { it.displayUri to it.activityName }
            .distinctBy { it.first }
            .take(MAX_DEEP_LINKS)
            .forEach { (uri, activity) ->
                val obj = JSONObject().put("uri", uri)
                if (activity.isNotBlank()) {
                    obj.put("activity", activity.substringAfterLast('.'))
                }
                deepLinksArr.put(obj)
            }
        root.put("deepLinks", deepLinksArr)

        val screensArr = JSONArray()
        nodes.take(MAX_SCREENS).forEach { node ->
            val screenObj = JSONObject()
                .put("hash", node.screenHash)
                .put("summary", node.summaryText.take(120))
            val elementsArr = extractCompactElements(node.snapshotJson)
            if (elementsArr.length() > 0) {
                screenObj.put("elements", elementsArr)
            }
            screensArr.put(screenObj)
        }
        root.put("screens", screensArr)

        val edgesArr = JSONArray()
        edges.take(MAX_EDGES).forEach { edge ->
            edgesArr.put(
                JSONObject()
                    .put("from", edge.fromScreenHash)
                    .put("to", edge.toScreenHash)
                    .put("action", edge.actionType)
                    .put("text", edge.targetText.take(60))
                    .put("viewId", edge.targetViewId.take(60))
            )
        }
        root.put("transitions", edgesArr)

        return root.toString()
    }

    private fun extractCompactElements(snapshotJson: String): JSONArray {
        val out = JSONArray()
        if (snapshotJson.isBlank()) return out
        runCatching {
            val root = JSONObject(snapshotJson)
            val arr = root.optJSONArray("nodes") ?: return out
            var added = 0
            for (i in 0 until arr.length()) {
                if (added >= MAX_ELEMENTS_PER_SCREEN) break
                val n = arr.optJSONObject(i) ?: continue
                if (n.optBoolean("isPassword", false)) continue
                val clickable = n.optBoolean("isClickable", false)
                val editable = n.optBoolean("isEditable", false)
                val text = n.optString("text").trim()
                val desc = n.optString("contentDescription").trim()
                val viewId = n.optString("viewId").trim()
                if (!clickable && !editable && viewId.isEmpty()) continue
                if (text.isEmpty() && desc.isEmpty() && viewId.isEmpty()) continue

                val el = JSONObject()
                if (text.isNotEmpty()) el.put("text", text.take(40))
                if (desc.isNotEmpty() && desc != text) el.put("desc", desc.take(40))
                if (viewId.isNotEmpty()) el.put("id", viewId.take(60))
                if (clickable) el.put("click", true)
                if (editable) el.put("edit", true)
                out.put(el)
                added++
            }
        }
        return out
    }

    private fun buildRequestBodyJson(modelName: String, contextJson: String): String {
        val messages = JSONArray()
            .put(
                JSONObject()
                    .put("role", "system")
                    .put("content", SYSTEM_PROMPT)
            )
            .put(
                JSONObject()
                    .put("role", "user")
                    .put(
                        "content",
                        "Сформируй 3–5 безопасных черновиков макросов по данным приложения (строго JSON-массив):\n$contextJson"
                    )
            )

        return JSONObject()
            .put("model", modelName)
            .put("temperature", 0.2)
            .put("messages", messages)
            .toString()
    }

    private fun extractAssistantText(responseBody: String): String {
        val root = JSONObject(responseBody)
        val choices = root.optJSONArray("choices") ?: error("Ответ LLM не содержит choices")
        require(choices.length() > 0) { "Ответ LLM пустой (choices = [])" }
        val message = choices.getJSONObject(0).optJSONObject("message")
            ?: error("Ответ LLM не содержит message")

        val rawContent = message.opt("content")
        return when (rawContent) {
            is String -> rawContent
            is JSONArray -> buildString {
                for (i in 0 until rawContent.length()) {
                    val part = rawContent.optJSONObject(i) ?: continue
                    val text = part.optString("text")
                    if (text.isNotEmpty()) append(text)
                }
            }
            else -> message.optString("content")
        }.trim()
    }

    private fun parseAndSanitizeDrafts(
        rawModelOutput: String,
        app: ScannedAppRecord
    ): List<SavedMacroRecord> {
        val array = extractJsonArray(rawModelOutput)
        val out = mutableListOf<SavedMacroRecord>()
        val seenTitles = mutableSetOf<String>()

        for (i in 0 until array.length()) {
            if (out.size >= MAX_DRAFTS) break
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim().take(80)
            if (title.isEmpty() || containsUnsafeWord(title)) continue
            val voiceTrigger = obj.optString("voiceTrigger").trim().lowercase().take(80)
                .ifBlank { title.lowercase() }
            val stepsArr = obj.optJSONArray("steps") ?: continue
            val validSteps = parseSafeSteps(stepsArr, app.packageName)
            if (validSteps.isEmpty()) continue

            val titleKey = title.lowercase()
            if (!seenTitles.add(titleKey)) continue

            out.add(
                SavedMacroRecord(
                    id = 0L,
                    title = title,
                    voiceTrigger = voiceTrigger,
                    targetPackage = app.packageName,
                    stepsJson = MacroStepJson.encode(validSteps),
                    isDraft = true,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
        return out
    }

    private fun extractJsonArray(raw: String): JSONArray {
        val cleaned = raw
            .replace(THINK_CLOSED_REGEX, "")
            .replace(THINK_UNCLOSED_REGEX, "")
            .replace(CODE_FENCE_START_REGEX, "")
            .replace(CODE_FENCE_END_REGEX, "")
            .trim()

        // 1. Прямая попытка как JSON-массив
        runCatching { return JSONArray(cleaned) }

        // 2. Объект с полем drafts / macros / items
        runCatching {
            val obj = JSONObject(cleaned)
            val nested = obj.optJSONArray("drafts")
                ?: obj.optJSONArray("macros")
                ?: obj.optJSONArray("items")
            if (nested != null) return nested
        }

        // 3. Вырезаем фрагмент от первого '[' до последнего ']'
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        if (start >= 0 && end > start) {
            return JSONArray(cleaned.substring(start, end + 1))
        }

        error("Модель вернула невалидный JSON (ожидался JSON-массив)")
    }

    private fun parseSafeSteps(stepsArr: JSONArray, fallbackPackage: String): List<MacroStepItem> {
        val result = mutableListOf<MacroStepItem>()
        for (i in 0 until stepsArr.length()) {
            val o = stepsArr.optJSONObject(i) ?: continue
            when (o.optString("type").trim().lowercase()) {
                "open_app" -> {
                    val pkg = o.optString("packageName").trim().ifBlank { fallbackPackage }
                    if (pkg.isNotEmpty()) result.add(MacroStepItem.OpenApp(pkg))
                }
                "open_deep_link" -> {
                    val uri = o.optString("uri").trim()
                    if (uri.contains("://") && !containsUnsafeWord(uri)) {
                        result.add(MacroStepItem.OpenDeepLink(uri))
                    }
                }
                "click_text" -> {
                    val text = o.optString("text").trim()
                    if (text.isNotEmpty() && !containsUnsafeWord(text)) {
                        result.add(MacroStepItem.ClickText(text))
                    }
                }
                "click_id" -> {
                    val viewId = o.optString("viewId").trim()
                    if (viewId.isNotEmpty() && !containsUnsafeWord(viewId)) {
                        result.add(MacroStepItem.ClickId(viewId))
                    }
                }
                "input_text" -> {
                    val target = o.optString("viewIdOrHint").trim()
                    val value = o.optString("value").trim()
                    if (target.isNotEmpty() && value.isNotEmpty() && !containsUnsafeWord(target)) {
                        result.add(MacroStepItem.InputText(target, value))
                    }
                }
                "scroll" -> {
                    val dir = o.optString("direction", "down").trim().lowercase()
                    val normalizedDir = if (dir == "up") "up" else "down"
                    result.add(MacroStepItem.Scroll(normalizedDir))
                }
                "back" -> result.add(MacroStepItem.Back)
                "wait" -> {
                    val ms = o.optLong("ms", 700L).coerceIn(100L, 15_000L)
                    result.add(MacroStepItem.Wait(ms))
                }
            }
        }
        return result
    }

    private fun containsUnsafeWord(value: String): Boolean {
        val lower = value.lowercase()
        return UNSAFE_WORDS.any { lower.contains(it) }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val VERSION_SUFFIX_REGEX = Regex("/v\\d+$", RegexOption.IGNORE_CASE)
        private val THINK_CLOSED_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)
        private val THINK_UNCLOSED_REGEX = Regex("<think>[\\s\\S]*$", RegexOption.IGNORE_CASE)
        private val CODE_FENCE_START_REGEX = Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE)
        private val CODE_FENCE_END_REGEX = Regex("\\s*```$")

        private const val MAX_DEEP_LINKS = 25
        private const val MAX_SCREENS = 12
        private const val MAX_EDGES = 25
        private const val MAX_ELEMENTS_PER_SCREEN = 12
        private const val MAX_DRAFTS = 5

        private val UNSAFE_WORDS = listOf(
            "оплат", "перевести", "перевод", "отправ", "удал", "выйти", "выход",
            "подтверд", "купить", "заказ", "позвон", "сброс",
            "pay", "send", "transfer", "delete", "remove", "logout",
            "confirm", "buy", "order", "call", "reset"
        )

        private val SYSTEM_PROMPT = """
            Ты генератор безопасных Android-макросов для голосового ассистента AVA.
            Верни СТРОГО валидный JSON-массив из 3–5 объектов БЕЗ markdown, БЕЗ ```json и БЕЗ пояснений.
            Формат каждого объекта:
            {
              "title": "Короткое русское название действия",
              "voiceTrigger": "короткая русская голосовая команда в нижнем регистре",
              "steps": [ ... ]
            }
            Допустимые типы шагов в steps:
            - {"type":"open_deep_link","uri":"..."}
            - {"type":"open_app","packageName":"..."}
            - {"type":"click_text","text":"..."}
            - {"type":"click_id","viewId":"..."}
            - {"type":"input_text","viewIdOrHint":"...","value":"..."}
            - {"type":"scroll","direction":"down"|"up"}
            - {"type":"back"}
            - {"type":"wait","ms":800}
            Правила:
            1. Всегда отдавай приоритет open_deep_link, если подходящий URI есть в deepLinks.
            2. Используй ТОЛЬКО реальные uri, text и viewId из переданного JSON. Не выдумывай несуществующие элементы.
            3. После open_deep_link или open_app добавляй короткую паузу {"type":"wait","ms":800}.
            4. СТРОГО ЗАПРЕЩЕНЫ опасные действия: оплата, перевод, удаление, выход из аккаунта, подтверждение заказа, покупка, звонок, отправка.
            5. Ответ должен начинаться с '[' и заканчиваться ']'.
        """.trimIndent()
    }
}
