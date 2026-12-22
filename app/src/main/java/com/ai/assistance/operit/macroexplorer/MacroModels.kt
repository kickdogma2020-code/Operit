package com.ai.assistance.operit.macroexplorer

import org.json.JSONArray
import org.json.JSONObject

data class MacroDeepLinkInfo(
    val scheme: String,
    val host: String = "",
    val path: String = "",
    val activityName: String = ""
) {
    val displayUri: String
        get() = buildString {
            append(scheme).append("://")
            if (host.isNotEmpty()) append(host)
            if (path.isNotEmpty()) {
                if (!path.startsWith("/")) append("/")
                append(path)
            }
        }
}

data class ScannedAppRecord(
    val packageName: String,
    val appName: String,
    val isExcluded: Boolean = false,
    val deepLinks: List<MacroDeepLinkInfo> = emptyList(),
    val lastScannedAt: Long = System.currentTimeMillis()
)

data class ScreenNodeRecord(
    val packageName: String,
    val screenHash: String,
    val summaryText: String,
    val snapshotJson: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class UiEdgeRecord(
    val packageName: String,
    val fromScreenHash: String,
    val actionType: String,
    val targetText: String,
    val targetViewId: String,
    val toScreenHash: String
)

sealed class MacroStepItem {
    data class OpenApp(val packageName: String) : MacroStepItem()
    data class OpenDeepLink(val uri: String) : MacroStepItem()
    data class ClickText(val text: String) : MacroStepItem()
    data class ClickId(val viewId: String) : MacroStepItem()
    data class InputText(val viewIdOrHint: String, val value: String) : MacroStepItem()
    data class Scroll(val direction: String = "down") : MacroStepItem()
    data object Back : MacroStepItem()
    data class Wait(val ms: Long) : MacroStepItem()

    fun describe(): String = when (this) {
        is OpenApp -> "Открыть $packageName"
        is OpenDeepLink -> "Deep link: $uri"
        is ClickText -> "Нажать «$text»"
        is ClickId -> "Нажать #$viewId"
        is InputText -> "Ввод «$value» в $viewIdOrHint"
        is Scroll -> "Прокрутка ($direction)"
        Back -> "Назад"
        is Wait -> "Пауза ${ms} мс"
    }
}

data class SavedMacroRecord(
    val id: Long,
    val title: String,
    val voiceTrigger: String,
    val targetPackage: String,
    val stepsJson: String,
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

object MacroStepJson {
    fun encode(steps: List<MacroStepItem>): String {
        val arr = JSONArray()
        for (s in steps) {
            val o = JSONObject()
            when (s) {
                is MacroStepItem.OpenApp -> {
                    o.put("type", "open_app")
                    o.put("packageName", s.packageName)
                }
                is MacroStepItem.OpenDeepLink -> {
                    o.put("type", "open_deep_link")
                    o.put("uri", s.uri)
                }
                is MacroStepItem.ClickText -> {
                    o.put("type", "click_text")
                    o.put("text", s.text)
                }
                is MacroStepItem.ClickId -> {
                    o.put("type", "click_id")
                    o.put("viewId", s.viewId)
                }
                is MacroStepItem.InputText -> {
                    o.put("type", "input_text")
                    o.put("viewIdOrHint", s.viewIdOrHint)
                    o.put("value", s.value)
                }
                is MacroStepItem.Scroll -> {
                    o.put("type", "scroll")
                    o.put("direction", s.direction)
                }
                MacroStepItem.Back -> {
                    o.put("type", "back")
                }
                is MacroStepItem.Wait -> {
                    o.put("type", "wait")
                    o.put("ms", s.ms)
                }
            }
            arr.put(o)
        }
        return arr.toString(2)
    }

    fun decode(rawJson: String): Result<List<MacroStepItem>> = runCatching {
        require(rawJson.isNotBlank()) { "JSON шагов пуст" }
        val arr = JSONArray(rawJson)
        val out = mutableListOf<MacroStepItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            when (o.optString("type")) {
                "open_app" -> out.add(MacroStepItem.OpenApp(o.optString("packageName")))
                "open_deep_link" -> out.add(MacroStepItem.OpenDeepLink(o.optString("uri")))
                "click_text" -> out.add(MacroStepItem.ClickText(o.optString("text")))
                "click_id" -> out.add(MacroStepItem.ClickId(o.optString("viewId")))
                "input_text" -> out.add(
                    MacroStepItem.InputText(
                        viewIdOrHint = o.optString("viewIdOrHint"),
                        value = o.optString("value")
                    )
                )
                "scroll" -> out.add(MacroStepItem.Scroll(o.optString("direction", "down")))
                "back" -> out.add(MacroStepItem.Back)
                "wait" -> out.add(MacroStepItem.Wait(o.optLong("ms", 600L)))
            }
        }
        out
    }

    fun sampleFor(targetPackage: String): List<MacroStepItem> = listOf(
        MacroStepItem.OpenApp(targetPackage),
        MacroStepItem.Wait(1200L),
        MacroStepItem.Scroll("down"),
        MacroStepItem.Wait(700L),
        MacroStepItem.Scroll("up"),
        MacroStepItem.Back
    )
}
