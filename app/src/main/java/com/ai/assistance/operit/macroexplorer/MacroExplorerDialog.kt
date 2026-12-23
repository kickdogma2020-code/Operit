package com.ai.assistance.operit.macroexplorer

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ai.assistance.operit.core.tools.agent.AvaLearningMemoryManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray

private val MxBg = Color(0xFF070C18)
private val MxCard = Color(0xCC11192B)
private val MxCyan = Color(0xFF4EE2EC)
private val MxGold = Color(0xFFF6C270)

@Composable
fun MacroExplorerDialog(
    onDismiss: () -> Unit,
    initialMacroIdToEdit: Long? = null,
    initialFailedStepIndex: Int? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apps by MacroExplorerStore.apps.collectAsState()
    val appAliases by MacroExplorerStore.appAliases.collectAsState()
    val macros by MacroExplorerStore.macros.collectAsState()
    val allNodes by MacroExplorerStore.nodes.collectAsState()
    val allEdges by MacroExplorerStore.edges.collectAsState()

    val scanner = remember { MacroAppScanner(context) }
    val overlay = remember { MacroOverlayController(context) }
    val crawler = remember { MacroSafeCrawler(context, overlay) }
    val runner = remember { MacroStepRunner(context, overlay) }
    val draftGenerator = remember { MacroDraftGenerator(context) }

    var selectedTab by remember { mutableIntStateOf(if (initialMacroIdToEdit != null) 1 else 0) }
    var search by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var isCrawling by remember { mutableStateOf(false) }
    var generatingPackage by remember { mutableStateOf<String?>(null) }
    var editingMacro by remember { mutableStateOf<SavedMacroRecord?>(null) }
    var editingHighlightStepIndex by remember { mutableStateOf<Int?>(initialFailedStepIndex) }
    var didAutoOpenEditor by remember(initialMacroIdToEdit) { mutableStateOf(false) }
    var failedMacroContext by remember { mutableStateOf<Pair<String, MacroExecutionResult>?>(null) }
    var deepLinksApp by remember { mutableStateOf<ScannedAppRecord?>(null) }
    var editingAliasPackage by remember { mutableStateOf<String?>(null) }
    var aliasDraft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        MacroExplorerStore.ensureLoaded(context)
    }

    LaunchedEffect(macros, initialMacroIdToEdit) {
        if (!didAutoOpenEditor && initialMacroIdToEdit != null) {
            val match = macros.firstOrNull { it.id == initialMacroIdToEdit }
            if (match != null) {
                selectedTab = 1
                editingMacro = match
                editingHighlightStepIndex = initialFailedStepIndex
                didAutoOpenEditor = true
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            color = MxBg,
            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(MxGold.copy(0.6f), MxCyan.copy(0.6f))))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Сканер и макросы",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFF5F7FA),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Macro Explorer внутри AVA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MxCyan
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color(0xFFB6C2D9))
                    }
                }

                Spacer(Modifier.height(8.dp))

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = MxGold
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Приложения (${apps.size})", maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Макросы (${macros.size})", maxLines = 1) }
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (selectedTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Поиск приложения…", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = !isScanning,
                            onClick = {
                                scope.launch {
                                    isScanning = true
                                    val found = scanner.scanInstalledApps()
                                    MacroExplorerStore.replaceAppsPreserveExclusion(context, found)
                                    isScanning = false
                                    Toast.makeText(context, "Найдено приложений: ${found.size}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MxGold, contentColor = MxBg)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MxBg)
                            } else {
                                Text("Скан", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val filtered = remember(apps, appAliases, search) {
                        val q = search.trim().lowercase()
                        if (q.isEmpty()) apps else apps.filter {
                            it.appName.lowercase().contains(q) ||
                                it.packageName.lowercase().contains(q) ||
                                appAliases[it.packageName].orEmpty().any { alias -> alias.contains(q) }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MxCard,
                                border = BorderStroke(1.dp, Color(0xFF25344E))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    val nodesCount = remember(allNodes, app.packageName) {
                                        allNodes.count { it.packageName == app.packageName }
                                    }
                                    val edgesCount = remember(allEdges, app.packageName) {
                                        allEdges.count { it.packageName == app.packageName }
                                    }
                                    val canGenerateDrafts =
                                        app.deepLinks.isNotEmpty() || nodesCount > 0 || edgesCount > 0
                                    val isGeneratingThisApp = generatingPackage == app.packageName

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appName,
                                                color = Color(0xFFF5F7FA),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.packageName,
                                                color = Color(0xFF94A3B8),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Deep links: ${app.deepLinks.size}",
                                                    color = MxCyan,
                                                    fontSize = 11.sp,
                                                    textDecoration = TextDecoration.Underline,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier
                                                        .clickable { deepLinksApp = app }
                                                        .padding(vertical = 2.dp)
                                                )
                                                Text(
                                                    text = "· Граф: ${nodesCount} экр. / ${edgesCount} пер.",
                                                    color = MxCyan.copy(alpha = 0.85f),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = !app.isExcluded,
                                            onCheckedChange = { enabled ->
                                                scope.launch {
                                                    MacroExplorerStore.setAppExcluded(context, app.packageName, !enabled)
                                                }
                                            }
                                        )
                                    }
                                    val aliases = appAliases[app.packageName].orEmpty()
                                    val isEditingThisAlias = editingAliasPackage == app.packageName
                                    Spacer(Modifier.height(4.dp))
                                    if (!isEditingThisAlias) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (aliases.isEmpty()) {
                                                    "Синонимы: не заданы"
                                                } else {
                                                    "Синонимы: ${aliases.joinToString(", ")}"
                                                },
                                                color = if (aliases.isEmpty()) Color(0xFF8EA1BE) else MxGold,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Синонимы",
                                                color = MxCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .clickable {
                                                        editingAliasPackage = app.packageName
                                                        aliasDraft = aliases.joinToString(", ")
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = aliasDraft,
                                                onValueChange = { aliasDraft = it },
                                                label = { Text("Синонимы через запятую", fontSize = 11.sp, color = Color(0xFFB6C2D9)) },
                                                placeholder = { Text("телега, тг, чат", fontSize = 12.sp, color = Color(0xFF64748B)) },
                                                textStyle = TextStyle(color = Color(0xFFF5F7FA), fontSize = 12.sp),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        editingAliasPackage = null
                                                        aliasDraft = ""
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Отмена", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                                                }
                                                Button(
                                                    onClick = {
                                                        val pkg = app.packageName
                                                        val raw = aliasDraft
                                                        scope.launch {
                                                            MacroExplorerStore.setAliasesFromCsv(context, pkg, raw)
                                                            editingAliasPackage = null
                                                            aliasDraft = ""
                                                            Toast.makeText(
                                                                context,
                                                                "Синонимы сохранены",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MxCyan,
                                                        contentColor = MxBg
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Сохранить", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = !app.isExcluded && !isCrawling && generatingPackage == null,
                                            onClick = {
                                                scope.launch {
                                                    isCrawling = true
                                                    val res = crawler.crawl(app.packageName, app.appName)
                                                    isCrawling = false
                                                    Toast.makeText(
                                                        context,
                                                        "${res.stopReason}: +${res.newScreensSaved} экр., +${res.newEdgesSaved} пер.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Изучить UI", maxLines = 1, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            enabled = generatingPackage == null,
                                            onClick = {
                                                scope.launch {
                                                    val sample = SavedMacroRecord(
                                                        id = 0L,
                                                        title = "Открыть ${app.appName}",
                                                        voiceTrigger = "открой ${app.appName.lowercase()}",
                                                        targetPackage = app.packageName,
                                                        stepsJson = MacroStepJson.encode(
                                                            MacroStepJson.sampleFor(app.packageName)
                                                        )
                                                    )
                                                    MacroExplorerStore.saveMacro(context, sample)
                                                    selectedTab = 1
                                                    Toast.makeText(context, "Шаблон макроса добавлен", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+ Макрос", maxLines = 1, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        enabled = !app.isExcluded && canGenerateDrafts && !isCrawling && generatingPackage == null,
                                        onClick = {
                                            scope.launch {
                                                generatingPackage = app.packageName
                                                val result = draftGenerator.generateDraftsForApp(app)
                                                generatingPackage = null
                                                result.onSuccess { drafts ->
                                                    selectedTab = 1
                                                    Toast.makeText(
                                                        context,
                                                        "Сгенерировано черновиков: ${drafts.size}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Ошибка генерации черновиков",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MxGold,
                                            contentColor = MxBg,
                                            disabledContainerColor = Color(0xFF1E293B),
                                            disabledContentColor = Color(0xFF64748B)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isGeneratingThisApp) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MxBg
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Генерация…", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        } else {
                                            Text("Сгенерировать", maxLines = 1, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (macros.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Пока нет сохранённых макросов.\nНажмите «+ Макрос» на вкладке «Приложения».",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(macros, key = { it.id }) { m ->
                                val stepCount = remember(m.stepsJson) {
                                    MacroStepJson.decode(m.stepsJson).getOrNull()?.size ?: 0
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MxCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (m.isDraft) MxGold.copy(alpha = 0.55f) else Color(0xFF25344E)
                                    )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = m.title,
                                                        color = Color(0xFFF5F7FA),
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (m.isDraft) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MxGold.copy(alpha = 0.16f),
                                                            border = BorderStroke(1.dp, MxGold.copy(alpha = 0.65f))
                                                        ) {
                                                            Text(
                                                                text = "Черновик",
                                                                color = MxGold,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (m.voiceTrigger.isNotBlank()) {
                                                    Text(
                                                        text = "Триггер: «${m.voiceTrigger}»",
                                                        color = MxGold,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                Text(
                                                    text = "${m.targetPackage} · $stepCount шаг.",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = {
                                                scope.launch {
                                                    val res = try {
                                                        runner.run(
                                                            title = m.title,
                                                            stepsJson = m.stepsJson,
                                                            targetPackage = m.targetPackage
                                                        )
                                                    } catch (ce: CancellationException) {
                                                        throw ce
                                                    } catch (e: Exception) {
                                                        MacroExecutionResult(
                                                            succeeded = false,
                                                            message = "Ошибка выполнения: ${e.message ?: "неизвестный сбой"}",
                                                            failedStepDescription = "Запуск макроса «${m.title}»",
                                                            targetPackage = m.targetPackage
                                                        )
                                                    }
                                                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                                    if (!res.succeeded) {
                                                        failedMacroContext = m.title to res
                                                    }
                                                }
                                            }) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Запустить", tint = MxCyan)
                                            }
                                            IconButton(onClick = { editingMacro = m }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Редактировать", tint = MxGold)
                                            }
                                            IconButton(onClick = {
                                                scope.launch { MacroExplorerStore.deleteMacro(context, m.id) }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color(0xFFEF4444))
                                            }
                                        }
                                        if (m.isDraft) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Не активен для голоса до утверждения",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            if (MacroExplorerStore.approveMacro(context, m.id)) {
                                                                Toast.makeText(
                                                                    context,
                                                                    "Макрос утверждён и готов к голосу",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MxCyan,
                                                        contentColor = MxBg
                                                    )
                                                ) {
                                                    Text(
                                                        text = "Утвердить",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deepLinksApp?.let { app ->
        AppDeepLinksDialog(
            app = app,
            onDismiss = { deepLinksApp = null },
            onTestLink = { link ->
                val opened = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.displayUri))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }.isSuccess
                if (!opened) {
                    Toast.makeText(
                        context,
                        "Не удалось открыть ссылку: ${link.displayUri}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onAddToMacro = { link ->
                scope.launch {
                    val suffix = link.host.ifBlank { link.path }.trim('/')
                    val shortTitle = if (suffix.isNotEmpty()) {
                        "${app.appName}: $suffix"
                    } else {
                        "Ссылка ${app.appName}"
                    }
                    val record = SavedMacroRecord(
                        id = 0L,
                        title = shortTitle.take(60),
                        voiceTrigger = "открой ${app.appName.lowercase()}",
                        targetPackage = app.packageName,
                        stepsJson = MacroStepJson.encode(
                            listOf(MacroStepItem.OpenDeepLink(link.displayUri))
                        )
                    )
                    MacroExplorerStore.saveMacro(context, record)
                    deepLinksApp = null
                    selectedTab = 1
                    Toast.makeText(context, "Ссылка добавлена в новый макрос", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingMacro?.let { macro ->
        MacroEditorDialog(
            macro = macro,
            highlightStepIndex = editingHighlightStepIndex,
            onDismiss = {
                editingMacro = null
                editingHighlightStepIndex = null
            },
            onSave = { updated ->
                scope.launch {
                    MacroExplorerStore.saveMacro(context, updated)
                    editingMacro = null
                    editingHighlightStepIndex = null
                    Toast.makeText(context, "Макрос сохранён", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    failedMacroContext?.let { (macroTitle, result) ->
        MacroCorrectionDialog(
            macroTitle = macroTitle,
            result = result,
            onDismiss = { failedMacroContext = null },
            onRemember = { correctAction ->
                scope.launch {
                    AvaLearningMemoryManager.saveCorrectionRule(
                        context = context,
                        situation = buildMacroFailureSituation(macroTitle, result),
                        correctAction = correctAction
                    )
                    failedMacroContext = null
                    Toast.makeText(context, "Правило сохранено в память AVA", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun MacroCorrectionDialog(
    macroTitle: String,
    result: MacroExecutionResult,
    onDismiss: () -> Unit,
    onRemember: (String) -> Unit
) {
    var correctAction by remember(macroTitle, result) { mutableStateOf("") }
    var errorText by remember(macroTitle, result) { mutableStateOf<String?>(null) }
    val wasStopped = result.message.contains("Остановлено", ignoreCase = true)

    val dialogColors = remember {
        darkColorScheme(
            primary = MxCyan,
            onPrimary = MxBg,
            secondary = MxGold,
            onSecondary = MxBg,
            background = MxBg,
            surface = Color(0xFF11192B),
            onSurface = Color(0xFFF5F7FA),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF2B3B58),
            error = Color(0xFFEF4444)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MaterialTheme(colorScheme = dialogColors) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.92f),
                shape = RoundedCornerShape(22.dp),
                color = MxBg,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(MxGold.copy(0.75f), MxCyan.copy(0.5f)))
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (wasStopped) "Макрос остановлен" else "Сбой выполнения макроса",
                                style = MaterialTheme.typography.titleMedium,
                                color = MxGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = macroTitle + if (!result.targetPackage.isNullOrBlank()) " · ${result.targetPackage}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MxCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color(0xFFB6C2D9))
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!result.failedStepDescription.isNullOrBlank()) {
                                Text(
                                    text = result.failedStepDescription,
                                    color = Color(0xFFFDE68A),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = result.message,
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = correctAction,
                        onValueChange = {
                            correctAction = it
                            if (errorText != null) errorText = null
                        },
                        label = { Text("Как сделать правильно?") },
                        placeholder = { Text("Например: нажать «Далее» или подождать 2 сек") },
                        isError = errorText != null,
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorText != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = errorText.orEmpty(),
                            color = Color(0xFFFCA5A5),
                            fontSize = 11.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Пропустить",
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                val cleaned = correctAction.trim()
                                if (cleaned.isEmpty()) {
                                    errorText = "Опишите, как выполнить действие правильно."
                                    return@Button
                                }
                                onRemember(cleaned)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MxGold,
                                contentColor = MxBg
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Запомнить",
                                maxLines = 1,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class EditableMacroStep(
    val uid: Long,
    val item: MacroStepItem
)

private enum class MacroStepKind(val label: String) {
    OPEN_APP("Открыть приложение"),
    OPEN_DEEP_LINK("Открыть ссылку"),
    CLICK_TEXT("Нажать кнопку"),
    CLICK_ID("Нажать по ID"),
    INPUT_TEXT("Ввести текст"),
    SCROLL("Прокрутить"),
    BACK("Назад"),
    WAIT("Подождать")
}

private fun MacroStepItem.humanTitle(): String = when (this) {
    is MacroStepItem.OpenApp -> MacroStepKind.OPEN_APP.label
    is MacroStepItem.OpenDeepLink -> MacroStepKind.OPEN_DEEP_LINK.label
    is MacroStepItem.ClickText -> MacroStepKind.CLICK_TEXT.label
    is MacroStepItem.ClickId -> MacroStepKind.CLICK_ID.label
    is MacroStepItem.InputText -> MacroStepKind.INPUT_TEXT.label
    is MacroStepItem.Scroll -> MacroStepKind.SCROLL.label
    MacroStepItem.Back -> MacroStepKind.BACK.label
    is MacroStepItem.Wait -> MacroStepKind.WAIT.label
}

private fun MacroStepKind.createDefault(targetPackage: String): MacroStepItem = when (this) {
    MacroStepKind.OPEN_APP -> MacroStepItem.OpenApp(targetPackage)
    MacroStepKind.OPEN_DEEP_LINK -> MacroStepItem.OpenDeepLink("")
    MacroStepKind.CLICK_TEXT -> MacroStepItem.ClickText("")
    MacroStepKind.CLICK_ID -> MacroStepItem.ClickId("")
    MacroStepKind.INPUT_TEXT -> MacroStepItem.InputText("", "")
    MacroStepKind.SCROLL -> MacroStepItem.Scroll("down")
    MacroStepKind.BACK -> MacroStepItem.Back
    MacroStepKind.WAIT -> MacroStepItem.Wait(1000L)
}

@Composable
private fun AppDeepLinksDialog(
    app: ScannedAppRecord,
    onDismiss: () -> Unit,
    onTestLink: (MacroDeepLinkInfo) -> Unit,
    onAddToMacro: (MacroDeepLinkInfo) -> Unit
) {
    val dialogColors = remember {
        darkColorScheme(
            primary = MxCyan,
            onPrimary = MxBg,
            secondary = MxGold,
            onSecondary = MxBg,
            background = MxBg,
            surface = Color(0xFF11192B),
            onSurface = Color(0xFFF5F7FA),
            onSurfaceVariant = Color(0xFFB6C2D9),
            outline = Color(0xFF2B3B58),
            error = Color(0xFFEF4444)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MaterialTheme(colorScheme = dialogColors) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.93f)
                    .fillMaxHeight(0.72f),
                shape = RoundedCornerShape(22.dp),
                color = MxBg,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(MxCyan.copy(0.65f), MxGold.copy(0.55f)))
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deep links: ${app.deepLinks.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFF5F7FA),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${app.appName} · ${app.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MxCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color(0xFFB6C2D9))
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (app.deepLinks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Для этого приложения deep links не найдены.",
                                color = Color(0xFFB6C2D9),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        val uniqueLinks = remember(app.deepLinks) {
                            app.deepLinks.distinctBy { "${it.displayUri}|${it.activityName}" }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uniqueLinks,
                                key = { "${it.displayUri}|${it.activityName}" }
                            ) { link ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MxCard,
                                    border = BorderStroke(1.dp, Color(0xFF25344E))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = link.displayUri,
                                            color = MxCyan,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (link.activityName.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = link.activityName.substringAfterLast('.'),
                                                color = Color(0xFFB6C2D9),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onTestLink(link) },
                                                border = BorderStroke(1.dp, MxCyan.copy(alpha = 0.7f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "Проверить",
                                                    color = MxCyan,
                                                    fontSize = 12.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            Button(
                                                onClick = { onAddToMacro(link) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MxGold,
                                                    contentColor = MxBg
                                                ),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = "+ В макрос",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroEditorDialog(
    macro: SavedMacroRecord,
    highlightStepIndex: Int? = null,
    onDismiss: () -> Unit,
    onSave: (SavedMacroRecord) -> Unit
) {
    val initialDecode = remember(macro.id) { MacroStepJson.decode(macro.stepsJson) }
    var title by remember(macro.id) { mutableStateOf(macro.title) }
    var voiceTrigger by remember(macro.id) { mutableStateOf(macro.voiceTrigger) }
    var stepsJson by remember(macro.id) { mutableStateOf(macro.stepsJson) }
    var editorTab by remember(macro.id) { mutableIntStateOf(if (initialDecode.isSuccess) 0 else 1) }
    var nextStepUid by remember(macro.id) {
        mutableLongStateOf((initialDecode.getOrNull()?.size ?: 0).toLong() + 1L)
    }
    var editableSteps by remember(macro.id) {
        mutableStateOf(
            initialDecode.getOrNull().orEmpty().mapIndexed { index, item ->
                EditableMacroStep(uid = index.toLong() + 1L, item = item)
            }
        )
    }
    var showAddStepMenu by remember(macro.id) { mutableStateOf(false) }
    var errorText by remember(macro.id) {
        mutableStateOf(
            initialDecode.exceptionOrNull()?.let {
                "Не удалось разобрать JSON шагов: ${it.message ?: "проверьте синтаксис"}"
            }
        )
    }

    val editorColors = remember {
        darkColorScheme(
            primary = MxCyan,
            onPrimary = MxBg,
            secondary = MxGold,
            onSecondary = MxBg,
            background = MxBg,
            surface = Color(0xFF11192B),
            onSurface = Color(0xFFF5F7FA),
            onSurfaceVariant = Color(0xFFB6C2D9),
            outline = Color(0xFF2B3B58),
            error = Color(0xFFEF4444)
        )
    }

    fun switchTab(target: Int) {
        if (target == editorTab) return
        if (target == 1) {
            stepsJson = MacroStepJson.encode(editableSteps.map { it.item })
            errorText = null
            editorTab = 1
        } else {
            val raw = stepsJson.trim()
            if (raw.isEmpty()) {
                editableSteps = emptyList()
                errorText = null
                editorTab = 0
                return
            }
            MacroStepJson.decode(raw).onSuccess { decoded ->
                var uid = nextStepUid
                editableSteps = decoded.map { item ->
                    EditableMacroStep(uid = uid++, item = item)
                }
                nextStepUid = uid
                errorText = null
                editorTab = 0
            }.onFailure { err ->
                errorText = "Невалидный JSON шагов: ${err.message ?: "проверьте синтаксис"}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MaterialTheme(colorScheme = editorColors) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.86f),
                shape = RoundedCornerShape(24.dp),
                color = MxBg,
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(MxGold.copy(0.65f), MxCyan.copy(0.65f)))
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Редактор макроса",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFF5F7FA),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = macro.targetPackage + if (macro.isDraft) " · Черновик" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (macro.isDraft) MxGold else MxCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color(0xFFB6C2D9))
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    TabRow(
                        selectedTabIndex = editorTab,
                        containerColor = Color.Transparent,
                        contentColor = MxGold
                    ) {
                        Tab(
                            selected = editorTab == 0,
                            onClick = { switchTab(0) },
                            text = {
                                Text(
                                    text = "Шаги (${editableSteps.size})",
                                    color = if (editorTab == 0) MxGold else Color(0xFFB6C2D9),
                                    maxLines = 1
                                )
                            }
                        )
                        Tab(
                            selected = editorTab == 1,
                            onClick = { switchTab(1) },
                            text = {
                                Text(
                                    text = "JSON",
                                    color = if (editorTab == 1) MxGold else Color(0xFFB6C2D9),
                                    maxLines = 1
                                )
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (errorText != null) errorText = null
                            },
                            label = { Text("Название") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = voiceTrigger,
                            onValueChange = { voiceTrigger = it },
                            label = { Text("Голосовой триггер") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (editorTab == 0) {
                            if (editableSteps.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MxCard,
                                    border = BorderStroke(1.dp, Color(0xFF25344E)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Шагов пока нет. Нажмите «+ Добавить шаг», чтобы собрать макрос.",
                                        color = Color(0xFFB6C2D9),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                editableSteps.forEachIndexed { idx, entry ->
                                    androidx.compose.runtime.key(entry.uid) {
                                        VisualMacroStepCard(
                                            index = idx,
                                            total = editableSteps.size,
                                            step = entry.item,
                                            isHighlighted = highlightStepIndex == idx + 1,
                                            onStepChange = { updatedItem ->
                                                editableSteps = editableSteps.toMutableList().also { list ->
                                                    list[idx] = entry.copy(item = updatedItem)
                                                }
                                                if (errorText != null) errorText = null
                                            },
                                            onMoveUp = {
                                                if (idx > 0) {
                                                    editableSteps = editableSteps.toMutableList().also { list ->
                                                        val tmp = list[idx - 1]
                                                        list[idx - 1] = list[idx]
                                                        list[idx] = tmp
                                                    }
                                                }
                                            },
                                            onMoveDown = {
                                                if (idx < editableSteps.lastIndex) {
                                                    editableSteps = editableSteps.toMutableList().also { list ->
                                                        val tmp = list[idx + 1]
                                                        list[idx + 1] = list[idx]
                                                        list[idx] = tmp
                                                    }
                                                }
                                            },
                                            onDelete = {
                                                editableSteps = editableSteps.filterNot { it.uid == entry.uid }
                                            }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showAddStepMenu = true },
                                    border = BorderStroke(1.dp, MxCyan.copy(alpha = 0.75f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MxCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Добавить шаг",
                                        color = MxCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                DropdownMenu(
                                    expanded = showAddStepMenu,
                                    onDismissRequest = { showAddStepMenu = false },
                                    modifier = Modifier.background(Color(0xFF11192B))
                                ) {
                                    MacroStepKind.values().forEach { kind ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = kind.label,
                                                    color = Color(0xFFF5F7FA),
                                                    fontSize = 13.sp
                                                )
                                            },
                                            onClick = {
                                                val newStep = EditableMacroStep(
                                                    uid = nextStepUid,
                                                    item = kind.createDefault(macro.targetPackage)
                                                )
                                                nextStepUid += 1L
                                                editableSteps = editableSteps + newStep
                                                showAddStepMenu = false
                                                errorText = null
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = stepsJson,
                                onValueChange = {
                                    stepsJson = it
                                    if (errorText != null) errorText = null
                                },
                                label = { Text("Шаги (JSON)") },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = Color(0xFFE2E8F0)
                                ),
                                isError = errorText != null,
                                minLines = 8,
                                maxLines = 16,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (errorText != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorText.orEmpty(),
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (editorTab == 1) {
                            OutlinedButton(
                                onClick = {
                                    val raw = stepsJson.trim()
                                    if (raw.isEmpty()) {
                                        errorText = "JSON шагов пуст."
                                        return@OutlinedButton
                                    }
                                    try {
                                        stepsJson = JSONArray(raw).toString(2)
                                        errorText = null
                                    } catch (e: Exception) {
                                        errorText = "Ошибка JSON: ${e.message ?: "неверный формат массива"}"
                                    }
                                },
                                border = BorderStroke(1.dp, MxCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Форматировать",
                                    color = MxCyan,
                                    maxLines = 1,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color(0xFF334155)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Отмена",
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val cleanTitle = title.trim()
                                if (cleanTitle.isEmpty()) {
                                    errorText = "Укажите название макроса."
                                    return@Button
                                }
                                val rawSteps = if (editorTab == 0) {
                                    if (editableSteps.isEmpty()) {
                                        errorText = "Добавьте хотя бы один шаг."
                                        return@Button
                                    }
                                    MacroStepJson.encode(editableSteps.map { it.item }).also {
                                        stepsJson = it
                                    }
                                } else {
                                    stepsJson.trim()
                                }
                                val decoded = MacroStepJson.decode(rawSteps)
                                decoded.onSuccess { steps ->
                                    if (steps.isEmpty()) {
                                        errorText = "Список шагов не должен быть пустым."
                                        return@onSuccess
                                    }
                                    errorText = null
                                    onSave(
                                        macro.copy(
                                            title = cleanTitle,
                                            voiceTrigger = voiceTrigger.trim(),
                                            stepsJson = rawSteps
                                        )
                                    )
                                }.onFailure { err ->
                                    errorText = "Невалидный JSON шагов: ${err.message ?: "проверьте синтаксис"}"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MxGold,
                                contentColor = MxBg
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Сохранить",
                                maxLines = 1,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualMacroStepCard(
    index: Int,
    total: Int,
    step: MacroStepItem,
    isHighlighted: Boolean = false,
    onStepChange: (MacroStepItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val errorColor = Color(0xFFEF4444)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isHighlighted) Color(0xFF23131A) else MxCard,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) errorColor.copy(alpha = 0.9f) else Color(0xFF25344E)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isHighlighted) errorColor.copy(alpha = 0.22f) else MxGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (isHighlighted) errorColor.copy(alpha = 0.85f) else MxGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${index + 1}",
                        color = if (isHighlighted) Color(0xFFFCA5A5) else MxGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = step.humanTitle(),
                    color = Color(0xFFF5F7FA),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isHighlighted) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = errorColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, errorColor.copy(alpha = 0.7f)),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Text(
                            text = "Сбой",
                            color = Color(0xFFFCA5A5),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Выше",
                        tint = if (index > 0) MxCyan else Color(0xFF475569),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = index < total - 1,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Ниже",
                        tint = if (index < total - 1) MxCyan else Color(0xFF475569),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Удалить шаг",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            when (step) {
                is MacroStepItem.OpenApp -> {
                    OutlinedTextField(
                        value = step.packageName,
                        onValueChange = { onStepChange(step.copy(packageName = it)) },
                        label = { Text("Пакет приложения", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is MacroStepItem.OpenDeepLink -> {
                    OutlinedTextField(
                        value = step.uri,
                        onValueChange = { onStepChange(step.copy(uri = it)) },
                        label = { Text("Ссылка (URI)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is MacroStepItem.ClickText -> {
                    OutlinedTextField(
                        value = step.text,
                        onValueChange = { onStepChange(step.copy(text = it)) },
                        label = { Text("Текст кнопки", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is MacroStepItem.ClickId -> {
                    OutlinedTextField(
                        value = step.viewId,
                        onValueChange = { onStepChange(step.copy(viewId = it)) },
                        label = { Text("ID элемента", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is MacroStepItem.InputText -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = step.viewIdOrHint,
                            onValueChange = { onStepChange(step.copy(viewIdOrHint = it)) },
                            label = { Text("Поле (ID или подсказка)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = step.value,
                            onValueChange = { onStepChange(step.copy(value = it)) },
                            label = { Text("Текст для ввода", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is MacroStepItem.Scroll -> {
                    val isDown = !step.direction.equals("up", ignoreCase = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onStepChange(step.copy(direction = "down")) },
                            border = BorderStroke(1.dp, if (isDown) MxCyan else Color(0xFF334155)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Вниз",
                                color = if (isDown) MxCyan else Color(0xFFB6C2D9),
                                fontSize = 12.sp,
                                fontWeight = if (isDown) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        OutlinedButton(
                            onClick = { onStepChange(step.copy(direction = "up")) },
                            border = BorderStroke(1.dp, if (!isDown) MxCyan else Color(0xFF334155)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Вверх",
                                color = if (!isDown) MxCyan else Color(0xFFB6C2D9),
                                fontSize = 12.sp,
                                fontWeight = if (!isDown) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                MacroStepItem.Back -> {
                    Text(
                        text = "Возврат на предыдущий экран",
                        color = Color(0xFFB6C2D9),
                        fontSize = 12.sp
                    )
                }
                is MacroStepItem.Wait -> {
                    OutlinedTextField(
                        value = if (step.ms == 0L) "" else step.ms.toString(),
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }
                            val ms = digits.toLongOrNull()?.coerceIn(0L, 60_000L) ?: 0L
                            onStepChange(step.copy(ms = ms))
                        },
                        label = { Text("Пауза (мс)", fontSize = 11.sp) },
                        placeholder = { Text("1000", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
