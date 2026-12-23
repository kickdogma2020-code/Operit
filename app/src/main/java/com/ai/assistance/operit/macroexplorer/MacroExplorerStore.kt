package com.ai.assistance.operit.macroexplorer

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Лёгкое локальное JSON-хранилище Macro Explorer внутри filesDir.
 * Не затрагивает миграции основной базы данных Room в Operit.
 */
object MacroExplorerStore {
    private const val DIR_NAME = "macro_explorer"
    private const val APPS_FILE = "apps.json"
    private const val MACROS_FILE = "macros.json"
    private const val GRAPH_FILE = "graph.json"
    private const val ALIASES_FILE = "aliases.json"

    private val DEFAULT_APP_ALIASES: Map<String, List<String>> = mapOf(
        "org.telegram.messenger" to listOf("телега", "тг"),
        "ru.dublgis.dgismobile" to listOf("карты", "2гис")
    )

    private val _apps = MutableStateFlow<List<ScannedAppRecord>>(emptyList())
    val apps: StateFlow<List<ScannedAppRecord>> = _apps.asStateFlow()

    private val _appAliases = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val appAliases: StateFlow<Map<String, List<String>>> = _appAliases.asStateFlow()

    private val _macros = MutableStateFlow<List<SavedMacroRecord>>(emptyList())
    val macros: StateFlow<List<SavedMacroRecord>> = _macros.asStateFlow()

    private val _nodes = MutableStateFlow<List<ScreenNodeRecord>>(emptyList())
    val nodes: StateFlow<List<ScreenNodeRecord>> = _nodes.asStateFlow()

    private val _edges = MutableStateFlow<List<UiEdgeRecord>>(emptyList())
    val edges: StateFlow<List<UiEdgeRecord>> = _edges.asStateFlow()

    @Volatile
    private var loaded = false

    private fun storeDir(context: Context): File {
        return File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
    }

    suspend fun ensureLoaded(context: Context) = withContext(Dispatchers.IO) {
        if (loaded) return@withContext
        val dir = storeDir(context)
        _apps.value = readApps(File(dir, APPS_FILE))
        _macros.value = readMacros(File(dir, MACROS_FILE))
        val aliasesFile = File(dir, ALIASES_FILE)
        _appAliases.value = if (aliasesFile.exists()) {
            readAliases(aliasesFile)
        } else {
            writeAliases(aliasesFile, DEFAULT_APP_ALIASES)
            DEFAULT_APP_ALIASES
        }
        val (n, e) = readGraph(File(dir, GRAPH_FILE))
        _nodes.value = n
        _edges.value = e
        loaded = true
    }

    suspend fun replaceAppsPreserveExclusion(context: Context, scanned: List<ScannedAppRecord>) =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val excludedMap = _apps.value.associate { it.packageName to it.isExcluded }
            val merged = scanned.map { app ->
                app.copy(isExcluded = excludedMap[app.packageName] ?: app.isExcluded)
            }
            _apps.value = merged
            writeApps(File(storeDir(context), APPS_FILE), merged)
        }

    suspend fun setAppExcluded(context: Context, packageName: String, excluded: Boolean) =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val updated = _apps.value.map {
                if (it.packageName == packageName) it.copy(isExcluded = excluded) else it
            }
            _apps.value = updated
            writeApps(File(storeDir(context), APPS_FILE), updated)
        }

    fun getAliasesFor(packageName: String): List<String> =
        _appAliases.value[packageName].orEmpty()

    fun findPackageByExactAlias(query: String): String? {
        val needle = query.trim().lowercase().replace(Regex("\\s+"), " ")
        if (needle.isEmpty()) return null
        return _appAliases.value.entries.firstOrNull { (_, words) ->
            words.any { it.trim().lowercase().replace(Regex("\\s+"), " ") == needle }
        }?.key
    }

    suspend fun setAliasesFor(context: Context, packageName: String, aliases: List<String>) =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val cleaned = aliases
                .map { it.trim().lowercase().replace(Regex("\\s+"), " ") }
                .filter { it.isNotEmpty() }
                .distinct()
            val updated = _appAliases.value.toMutableMap()
            if (cleaned.isEmpty()) {
                updated.remove(packageName)
            } else {
                updated[packageName] = cleaned
            }
            _appAliases.value = updated
            writeAliases(File(storeDir(context), ALIASES_FILE), updated)
        }

    suspend fun setAliasesFromCsv(context: Context, packageName: String, rawInput: String) {
        val parsed = rawInput.split(',', ';', '\n')
        setAliasesFor(context, packageName, parsed)
    }

    suspend fun saveMacro(context: Context, record: SavedMacroRecord): SavedMacroRecord =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val current = _macros.value.toMutableList()
            val finalRecord = if (record.id == 0L) {
                val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
                record.copy(id = nextId)
            } else {
                record
            }
            val idx = current.indexOfFirst { it.id == finalRecord.id }
            if (idx >= 0) current[idx] = finalRecord else current.add(0, finalRecord)
            _macros.value = current
            writeMacros(File(storeDir(context), MACROS_FILE), current)
            finalRecord
        }

    suspend fun deleteMacro(context: Context, id: Long) = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val updated = _macros.value.filterNot { it.id == id }
        _macros.value = updated
        writeMacros(File(storeDir(context), MACROS_FILE), updated)
    }

    suspend fun approveMacro(context: Context, id: Long): Boolean = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        var changed = false
        val updated = _macros.value.map { macro ->
            if (macro.id == id && macro.isDraft) {
                changed = true
                macro.copy(isDraft = false)
            } else {
                macro
            }
        }
        if (changed) {
            _macros.value = updated
            writeMacros(File(storeDir(context), MACROS_FILE), updated)
        }
        changed
    }

    suspend fun findByVoiceTrigger(context: Context, spokenText: String): SavedMacroRecord? {
        ensureLoaded(context)
        val needle = spokenText.trim().lowercase()
        if (needle.length < 3) return null
        return _macros.value.firstOrNull { macro ->
            val trigger = macro.voiceTrigger.trim().lowercase()
            trigger.isNotEmpty() && !macro.isDraft &&
                (needle == trigger || needle.contains(trigger) || trigger.contains(needle))
        }
    }

    suspend fun saveScreenNodeIfNew(context: Context, node: ScreenNodeRecord): Boolean =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val exists = _nodes.value.any {
                it.packageName == node.packageName && it.screenHash == node.screenHash
            }
            if (exists) return@withContext false
            val updated = _nodes.value + node
            _nodes.value = updated
            writeGraph(File(storeDir(context), GRAPH_FILE), updated, _edges.value)
            true
        }

    suspend fun saveEdgeIfNew(context: Context, edge: UiEdgeRecord): Boolean =
        withContext(Dispatchers.IO) {
            ensureLoaded(context)
            val exists = _edges.value.any {
                it.packageName == edge.packageName &&
                    it.fromScreenHash == edge.fromScreenHash &&
                    it.actionType == edge.actionType &&
                    it.targetText == edge.targetText &&
                    it.targetViewId == edge.targetViewId &&
                    it.toScreenHash == edge.toScreenHash
            }
            if (exists) return@withContext false
            val updated = _edges.value + edge
            _edges.value = updated
            writeGraph(File(storeDir(context), GRAPH_FILE), _nodes.value, updated)
            true
        }

    fun getNodesFor(packageName: String): List<ScreenNodeRecord> =
        _nodes.value.filter { it.packageName == packageName }

    fun getEdgesFor(packageName: String): List<UiEdgeRecord> =
        _edges.value.filter { it.packageName == packageName }

    fun countNodesFor(packageName: String): Int =
        _nodes.value.count { it.packageName == packageName }

    fun countEdgesFor(packageName: String): Int =
        _edges.value.count { it.packageName == packageName }

    private fun readApps(file: File): List<ScannedAppRecord> = runCatching {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val linksArr = o.optJSONArray("deepLinks") ?: JSONArray()
                val links = buildList {
                    for (j in 0 until linksArr.length()) {
                        val l = linksArr.getJSONObject(j)
                        add(
                            MacroDeepLinkInfo(
                                scheme = l.optString("scheme"),
                                host = l.optString("host"),
                                path = l.optString("path"),
                                activityName = l.optString("activityName")
                            )
                        )
                    }
                }
                add(
                    ScannedAppRecord(
                        packageName = o.optString("packageName"),
                        appName = o.optString("appName"),
                        isExcluded = o.optBoolean("isExcluded", false),
                        deepLinks = links,
                        lastScannedAt = o.optLong("lastScannedAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeApps(file: File, apps: List<ScannedAppRecord>) {
        val arr = JSONArray()
        for (a in apps) {
            val linksArr = JSONArray()
            for (l in a.deepLinks) {
                linksArr.put(
                    JSONObject()
                        .put("scheme", l.scheme)
                        .put("host", l.host)
                        .put("path", l.path)
                        .put("activityName", l.activityName)
                )
            }
            arr.put(
                JSONObject()
                    .put("packageName", a.packageName)
                    .put("appName", a.appName)
                    .put("isExcluded", a.isExcluded)
                    .put("deepLinks", linksArr)
                    .put("lastScannedAt", a.lastScannedAt)
            )
        }
        runCatching { file.writeText(arr.toString()) }
    }

    private fun readMacros(file: File): List<SavedMacroRecord> = runCatching {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SavedMacroRecord(
                        id = o.optLong("id"),
                        title = o.optString("title"),
                        voiceTrigger = o.optString("voiceTrigger"),
                        targetPackage = o.optString("targetPackage"),
                        stepsJson = o.optString("stepsJson"),
                        isDraft = o.optBoolean("isDraft", false),
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeMacros(file: File, macros: List<SavedMacroRecord>) {
        val arr = JSONArray()
        for (m in macros) {
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("title", m.title)
                    .put("voiceTrigger", m.voiceTrigger)
                    .put("targetPackage", m.targetPackage)
                    .put("stepsJson", m.stepsJson)
                    .put("isDraft", m.isDraft)
                    .put("createdAt", m.createdAt)
            )
        }
        runCatching { file.writeText(arr.toString()) }
    }

    private fun readGraph(file: File): Pair<List<ScreenNodeRecord>, List<UiEdgeRecord>> = runCatching {
        if (!file.exists()) return emptyList<ScreenNodeRecord>() to emptyList()
        val root = JSONObject(file.readText())
        val nArr = root.optJSONArray("nodes") ?: JSONArray()
        val eArr = root.optJSONArray("edges") ?: JSONArray()
        val nodes = buildList {
            for (i in 0 until nArr.length()) {
                val o = nArr.getJSONObject(i)
                add(
                    ScreenNodeRecord(
                        packageName = o.optString("packageName"),
                        screenHash = o.optString("screenHash"),
                        summaryText = o.optString("summaryText"),
                        snapshotJson = o.optString("snapshotJson"),
                        visitedAt = o.optLong("visitedAt", 0L)
                    )
                )
            }
        }
        val edges = buildList {
            for (i in 0 until eArr.length()) {
                val o = eArr.getJSONObject(i)
                add(
                    UiEdgeRecord(
                        packageName = o.optString("packageName"),
                        fromScreenHash = o.optString("fromScreenHash"),
                        actionType = o.optString("actionType"),
                        targetText = o.optString("targetText"),
                        targetViewId = o.optString("targetViewId"),
                        toScreenHash = o.optString("toScreenHash")
                    )
                )
            }
        }
        nodes to edges
    }.getOrDefault(emptyList<ScreenNodeRecord>() to emptyList())

    private fun writeGraph(file: File, nodes: List<ScreenNodeRecord>, edges: List<UiEdgeRecord>) {
        val nArr = JSONArray()
        for (n in nodes) {
            nArr.put(
                JSONObject()
                    .put("packageName", n.packageName)
                    .put("screenHash", n.screenHash)
                    .put("summaryText", n.summaryText)
                    .put("snapshotJson", n.snapshotJson)
                    .put("visitedAt", n.visitedAt)
            )
        }
        val eArr = JSONArray()
        for (e in edges) {
            eArr.put(
                JSONObject()
                    .put("packageName", e.packageName)
                    .put("fromScreenHash", e.fromScreenHash)
                    .put("actionType", e.actionType)
                    .put("targetText", e.targetText)
                    .put("targetViewId", e.targetViewId)
                    .put("toScreenHash", e.toScreenHash)
            )
        }
        runCatching {
            file.writeText(JSONObject().put("nodes", nArr).put("edges", eArr).toString())
        }
    }

    private fun readAliases(file: File): Map<String, List<String>> = runCatching {
        if (!file.exists()) return emptyMap()
        val obj = JSONObject(file.readText())
        val map = LinkedHashMap<String, List<String>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val pkg = keys.next().trim()
            if (pkg.isEmpty()) continue
            val arr = obj.optJSONArray(pkg)
            if (arr != null) {
                val words = buildList {
                    for (i in 0 until arr.length()) {
                        val word = arr.optString(i).trim().lowercase().replace(Regex("\\s+"), " ")
                        if (word.isNotEmpty()) add(word)
                    }
                }.distinct()
                if (words.isNotEmpty()) map[pkg] = words
            } else {
                val singlePkg = obj.optString(pkg).trim()
                if (singlePkg.isNotEmpty()) {
                    val existing = map[singlePkg].orEmpty()
                    map[singlePkg] = (existing + pkg.lowercase()).distinct()
                }
            }
        }
        map
    }.getOrDefault(emptyMap())

    private fun writeAliases(file: File, aliases: Map<String, List<String>>) {
        val obj = JSONObject()
        for ((pkg, words) in aliases) {
            if (pkg.isBlank() || words.isEmpty()) continue
            val arr = JSONArray()
            words.forEach { arr.put(it) }
            obj.put(pkg, arr)
        }
        runCatching { file.writeText(obj.toString()) }
    }
}
