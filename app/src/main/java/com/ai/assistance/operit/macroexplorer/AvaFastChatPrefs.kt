package com.ai.assistance.operit.macroexplorer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class AvaMemoryItem(
    val id: String,
    val text: String,
    val createdAt: Long
)

enum class AvaPersonality(
    val id: String,
    val label: String,
    val summary: String,
    val instruction: String
) {
    CONCISE(
        id = "concise",
        label = "Кратко",
        summary = "1–2 предложения, без лишней воды",
        instruction = "Отвечай кратко и живо (1–2 предложения, без длинных списков)."
    ),
    FRIEND(
        id = "friend",
        label = "Друг",
        summary = "Живой и тёплый дружеский тон",
        instruction = "Отвечай в живом, тёплом и дружеском тоне, без сухого канцелярита."
    ),
    JARVIS(
        id = "jarvis",
        label = "Джарвис",
        summary = "Сдержанный стиль с обращением «сэр»",
        instruction = "Отвечай сдержанно, вежливо и собранно в стиле Джарвиса, уместно обращаясь «сэр»."
    ),
    ENGINEER(
        id = "engineer",
        label = "Инженер",
        summary = "Технически точно и по делу",
        instruction = "Отвечай технически точно, чётко и по делу, без лишней воды."
    );

    companion object {
        fun fromId(id: String?): AvaPersonality =
            entries.firstOrNull { it.id == id } ?: CONCISE
    }
}

enum class AvaResponseMode(
    val id: String,
    val label: String,
    val summary: String,
    val instruction: String
) {
    FAST(
        id = "fast",
        label = "Быстро",
        summary = "Без тяжёлых инструментов, локальный роутер + быстрый поиск",
        instruction = "Режим ответа: Быстро — избегай тяжёлых инструментов, отвечай сразу и по сути."
    ),
    BALANCED(
        id = "balanced",
        label = "Баланс",
        summary = "Автоопределение глубины и инструментов",
        instruction = "Режим ответа: Баланс — автоматически выбирай оптимальную глубину ответа."
    ),
    ACCURATE(
        id = "accurate",
        label = "Точно",
        summary = "Полный контекст и максимально точный ответ",
        instruction = "Режим ответа: Точно — опирайся на полный контекст и проверяй формулировки."
    );

    companion object {
        fun fromId(id: String?): AvaResponseMode =
            entries.firstOrNull { it.id == id } ?: FAST
    }
}

/**
 * Лёгкое хранилище настроек быстрого ответа, характера, присутствия, памяти и рутин AVA на SharedPreferences.
 * Не затрагивает Room-схему AppDatabase и не требует новых зависимостей Gradle.
 */
object AvaFastChatPrefs {
    private const val PREFS_NAME = "ava_fast_chat_prefs"
    private const val KEY_FAST_RESPONSE = "fast_response_enabled"
    private const val KEY_COMPACT_CONTEXT = "compact_context_enabled"
    private const val KEY_CONTINUE_CONVERSATION = "continue_conversation_enabled"
    private const val KEY_PERSONALITY = "ava_personality"
    private const val KEY_RESPONSE_MODE = "ava_response_mode"
    private const val KEY_ROUTINE_LEAVE_MACRO_ID = "routine_leave_home_macro_id"
    private const val KEY_ROUTINE_HOME_MACRO_ID = "routine_arrive_home_macro_id"
    private const val KEY_WEATHER_CITY = "ava_weather_city"
    private const val KEY_QUIET_HOURS_ENABLED = "ava_quiet_hours_enabled"
    private const val KEY_MEMORY_FACTS = "ava_memory_facts_json"
    private const val KEY_MEMORY_DEFERRED = "ava_memory_deferred_json"

    const val DEFAULT_FAST_RESPONSE = true
    const val DEFAULT_COMPACT_CONTEXT = true
    const val DEFAULT_CONTINUE_CONVERSATION = false
    const val DEFAULT_WEATHER_CITY = "Москва"
    const val DEFAULT_QUIET_HOURS = false

    const val FAST_VOICE_SYSTEM_PROMPT =
        "Тебя зовут AVA (Ава). Ты личный голосовой ассистент на Android. Отвечай по-русски, кратко и живо (1–2 предложения, без длинных списков и без вопросов 'что такое ава')."

    fun wrapWithFastVoicePrompt(userText: String): String {
        val clean = userText.trim()
        if (clean.isEmpty()) return clean
        if (clean.contains("Тебя зовут AVA (Ава)")) return clean
        return "[Системная инструкция: $FAST_VOICE_SYSTEM_PROMPT]\n\n$clean"
    }

    private val _fastResponseEnabled = MutableStateFlow(DEFAULT_FAST_RESPONSE)
    val fastResponseEnabled: StateFlow<Boolean> = _fastResponseEnabled.asStateFlow()

    private val _compactContextEnabled = MutableStateFlow(DEFAULT_COMPACT_CONTEXT)
    val compactContextEnabled: StateFlow<Boolean> = _compactContextEnabled.asStateFlow()

    private val _continueConversationEnabled = MutableStateFlow(DEFAULT_CONTINUE_CONVERSATION)
    val continueConversationEnabled: StateFlow<Boolean> = _continueConversationEnabled.asStateFlow()

    private val _personality = MutableStateFlow(AvaPersonality.CONCISE)
    val personality: StateFlow<AvaPersonality> = _personality.asStateFlow()

    private val _responseMode = MutableStateFlow(AvaResponseMode.FAST)
    val responseMode: StateFlow<AvaResponseMode> = _responseMode.asStateFlow()

    private val _leaveHomeMacroId = MutableStateFlow(-1L)
    val leaveHomeMacroId: StateFlow<Long> = _leaveHomeMacroId.asStateFlow()

    private val _arriveHomeMacroId = MutableStateFlow(-1L)
    val arriveHomeMacroId: StateFlow<Long> = _arriveHomeMacroId.asStateFlow()

    private val _weatherCity = MutableStateFlow(DEFAULT_WEATHER_CITY)
    val weatherCity: StateFlow<String> = _weatherCity.asStateFlow()

    private val _quietHoursEnabled = MutableStateFlow(DEFAULT_QUIET_HOURS)
    val quietHoursEnabled: StateFlow<Boolean> = _quietHoursEnabled.asStateFlow()

    private val _facts = MutableStateFlow<List<AvaMemoryItem>>(emptyList())
    val facts: StateFlow<List<AvaMemoryItem>> = _facts.asStateFlow()

    private val _deferredNotes = MutableStateFlow<List<AvaMemoryItem>>(emptyList())
    val deferredNotes: StateFlow<List<AvaMemoryItem>> = _deferredNotes.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _fastResponseEnabled.value = prefs.getBoolean(KEY_FAST_RESPONSE, DEFAULT_FAST_RESPONSE)
            _compactContextEnabled.value = prefs.getBoolean(KEY_COMPACT_CONTEXT, DEFAULT_COMPACT_CONTEXT)
            _continueConversationEnabled.value = prefs.getBoolean(KEY_CONTINUE_CONVERSATION, DEFAULT_CONTINUE_CONVERSATION)
            _personality.value = AvaPersonality.fromId(prefs.getString(KEY_PERSONALITY, AvaPersonality.CONCISE.id))
            _responseMode.value = AvaResponseMode.fromId(
                prefs.getString(
                    KEY_RESPONSE_MODE,
                    if (_fastResponseEnabled.value) AvaResponseMode.FAST.id else AvaResponseMode.BALANCED.id
                )
            )
            _leaveHomeMacroId.value = prefs.getLong(KEY_ROUTINE_LEAVE_MACRO_ID, -1L)
            _arriveHomeMacroId.value = prefs.getLong(KEY_ROUTINE_HOME_MACRO_ID, -1L)
            _weatherCity.value = prefs.getString(KEY_WEATHER_CITY, DEFAULT_WEATHER_CITY)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_WEATHER_CITY
            _quietHoursEnabled.value = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, DEFAULT_QUIET_HOURS)
            _facts.value = decodeMemoryItems(prefs.getString(KEY_MEMORY_FACTS, "[]"))
            _deferredNotes.value = decodeMemoryItems(prefs.getString(KEY_MEMORY_DEFERRED, "[]"))
            loaded = true
        }
    }

    fun getWeatherCity(context: Context): String {
        ensureLoaded(context)
        return _weatherCity.value.ifBlank { DEFAULT_WEATHER_CITY }
    }

    fun setWeatherCity(context: Context, city: String) {
        ensureLoaded(context)
        val clean = city.trim().ifBlank { DEFAULT_WEATHER_CITY }
        _weatherCity.value = clean
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WEATHER_CITY, clean)
            .apply()
    }

    fun setQuietHoursEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _quietHoursEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_QUIET_HOURS_ENABLED, enabled)
            .apply()
    }

    /** Тихие часы: 23:00–07:00 по локальному времени устройства */
    fun isInQuietHoursNow(context: Context): Boolean {
        ensureLoaded(context)
        if (!_quietHoursEnabled.value) return false
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= 23 || hour < 7
    }

    fun addFact(context: Context, text: String): AvaMemoryItem? {
        ensureLoaded(context)
        val clean = text.trim().take(280)
        if (clean.isEmpty()) return null
        val item = AvaMemoryItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            createdAt = System.currentTimeMillis()
        )
        val updated = (listOf(item) + _facts.value.filterNot { it.text.equals(clean, ignoreCase = true) }).take(100)
        _facts.value = updated
        saveMemoryItems(context, KEY_MEMORY_FACTS, updated)
        return item
    }

    fun deleteFact(context: Context, id: String) {
        ensureLoaded(context)
        val updated = _facts.value.filterNot { it.id == id }
        _facts.value = updated
        saveMemoryItems(context, KEY_MEMORY_FACTS, updated)
    }

    fun addDeferredNote(context: Context, text: String): AvaMemoryItem? {
        ensureLoaded(context)
        val clean = text.trim().take(400)
        if (clean.isEmpty()) return null
        val item = AvaMemoryItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            createdAt = System.currentTimeMillis()
        )
        val updated = (listOf(item) + _deferredNotes.value.filterNot { it.text.equals(clean, ignoreCase = true) }).take(100)
        _deferredNotes.value = updated
        saveMemoryItems(context, KEY_MEMORY_DEFERRED, updated)
        return item
    }

    fun deleteDeferredNote(context: Context, id: String) {
        ensureLoaded(context)
        val updated = _deferredNotes.value.filterNot { it.id == id }
        _deferredNotes.value = updated
        saveMemoryItems(context, KEY_MEMORY_DEFERRED, updated)
    }

    private fun saveMemoryItems(context: Context, key: String, items: List<AvaMemoryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("createdAt", item.createdAt)
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, arr.toString())
            .apply()
    }

    private fun decodeMemoryItems(raw: String?): List<AvaMemoryItem> = runCatching {
        val arr = JSONArray(raw.orEmpty().ifBlank { "[]" })
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "").trim()
                if (text.isEmpty()) continue
                add(
                    AvaMemoryItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        text = text,
                        createdAt = obj.optLong("createdAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun buildSystemPrompt(context: Context): String {
        ensureLoaded(context)
        val p = _personality.value
        val m = _responseMode.value
        return "Тебя зовут AVA (Ава). Ты личный голосовой ассистент на Android. Отвечай по-русски, без вопросов 'что такое ава'. ${p.instruction} ${m.instruction}"
    }

    fun isFastResponseEnabled(context: Context): Boolean {
        ensureLoaded(context)
        return _fastResponseEnabled.value
    }

    fun isCompactContextEnabled(context: Context): Boolean {
        ensureLoaded(context)
        return _compactContextEnabled.value
    }

    fun setFastResponseEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _fastResponseEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FAST_RESPONSE, enabled)
            .apply()
    }

    fun setCompactContextEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _compactContextEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPACT_CONTEXT, enabled)
            .apply()
    }

    fun isContinueConversationEnabled(context: Context): Boolean {
        ensureLoaded(context)
        return _continueConversationEnabled.value
    }

    fun setContinueConversationEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _continueConversationEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONTINUE_CONVERSATION, enabled)
            .apply()
    }

    fun getPersonality(context: Context): AvaPersonality {
        ensureLoaded(context)
        return _personality.value
    }

    fun setPersonality(context: Context, value: AvaPersonality) {
        ensureLoaded(context)
        _personality.value = value
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PERSONALITY, value.id)
            .apply()
    }

    fun getResponseMode(context: Context): AvaResponseMode {
        ensureLoaded(context)
        return _responseMode.value
    }

    fun setResponseMode(context: Context, value: AvaResponseMode) {
        ensureLoaded(context)
        _responseMode.value = value
        val fast = value == AvaResponseMode.FAST
        val compact = value != AvaResponseMode.ACCURATE
        _fastResponseEnabled.value = fast
        _compactContextEnabled.value = compact
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RESPONSE_MODE, value.id)
            .putBoolean(KEY_FAST_RESPONSE, fast)
            .putBoolean(KEY_COMPACT_CONTEXT, compact)
            .apply()
    }

    fun setLeaveHomeMacroId(context: Context, macroId: Long) {
        ensureLoaded(context)
        _leaveHomeMacroId.value = macroId
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ROUTINE_LEAVE_MACRO_ID, macroId)
            .apply()
    }

    fun setArriveHomeMacroId(context: Context, macroId: Long) {
        ensureLoaded(context)
        _arriveHomeMacroId.value = macroId
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ROUTINE_HOME_MACRO_ID, macroId)
            .apply()
    }
}
