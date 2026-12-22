package com.ai.assistance.operit.macroexplorer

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

private val MxBg = Color(0xFF070C18)
private val MxCard = Color(0xCC11192B)
private val MxCyan = Color(0xFF4EE2EC)
private val MxGold = Color(0xFFF6C270)

@Composable
fun MacroExplorerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apps by MacroExplorerStore.apps.collectAsState()
    val macros by MacroExplorerStore.macros.collectAsState()

    val scanner = remember { MacroAppScanner(context) }
    val overlay = remember { MacroOverlayController(context) }
    val crawler = remember { MacroSafeCrawler(context, overlay) }
    val runner = remember { MacroStepRunner(context, overlay) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var isCrawling by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MacroExplorerStore.ensureLoaded(context)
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

                    val filtered = remember(apps, search) {
                        val q = search.trim().lowercase()
                        if (q.isEmpty()) apps else apps.filter {
                            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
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
                                            val nodesCount = MacroExplorerStore.countNodesFor(app.packageName)
                                            val edgesCount = MacroExplorerStore.countEdgesFor(app.packageName)
                                            Text(
                                                text = "Deep links: ${app.deepLinks.size} · Граф: ${nodesCount} экр. / ${edgesCount} пер.",
                                                color = MxCyan,
                                                fontSize = 11.sp
                                            )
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
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            enabled = !app.isExcluded && !isCrawling,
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
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MxCard,
                                    border = BorderStroke(1.dp, Color(0xFF25344E))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = m.title,
                                                color = Color(0xFFF5F7FA),
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (m.voiceTrigger.isNotBlank()) {
                                                Text(
                                                    text = "Триггер: «${m.voiceTrigger}»",
                                                    color = MxGold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Text(
                                                text = m.targetPackage,
                                                color = Color(0xFF94A3B8),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                val res = runner.run(m.title, m.stepsJson)
                                                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                            }
                                        }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Запустить", tint = MxCyan)
                                        }
                                        IconButton(onClick = {
                                            scope.launch { MacroExplorerStore.deleteMacro(context, m.id) }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color(0xFFEF4444))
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
