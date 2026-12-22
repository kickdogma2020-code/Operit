package com.ai.assistance.operit.macroexplorer

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Лёгкое хранилище настроек быстрого ответа AVA на SharedPreferences.
 * Не затрагивает Room-схему AppDatabase и не требует новых зависимостей Gradle.
 */
object AvaFastChatPrefs {
    private const val PREFS_NAME = "ava_fast_chat_prefs"
    private const val KEY_FAST_RESPONSE = "fast_response_enabled"
    private const val KEY_COMPACT_CONTEXT = "compact_context_enabled"
    private const val KEY_CONTINUE_CONVERSATION = "continue_conversation_enabled"

    const val DEFAULT_FAST_RESPONSE = true
    const val DEFAULT_COMPACT_CONTEXT = true
    const val DEFAULT_CONTINUE_CONVERSATION = false

    private val _fastResponseEnabled = MutableStateFlow(DEFAULT_FAST_RESPONSE)
    val fastResponseEnabled: StateFlow<Boolean> = _fastResponseEnabled.asStateFlow()

    private val _compactContextEnabled = MutableStateFlow(DEFAULT_COMPACT_CONTEXT)
    val compactContextEnabled: StateFlow<Boolean> = _compactContextEnabled.asStateFlow()

    private val _continueConversationEnabled = MutableStateFlow(DEFAULT_CONTINUE_CONVERSATION)
    val continueConversationEnabled: StateFlow<Boolean> = _continueConversationEnabled.asStateFlow()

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
            loaded = true
        }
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
}
