package com.ai.assistance.operit.macroexplorer

import android.content.Context
import android.content.Intent
import com.ai.assistance.operit.services.AvaAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class MacroCrawlResult(
    val packageName: String,
    val appName: String,
    val stopReason: String,
    val stepsExecuted: Int,
    val uniqueScreensVisited: Int,
    val newScreensSaved: Int,
    val newEdgesSaved: Int
)

class MacroSafeCrawler(
    private val context: Context,
    private val overlay: MacroOverlayController
) {
    @Volatile var isCancelled: Boolean = false
        private set

    fun cancel() { isCancelled = true }

    suspend fun crawl(
        packageName: String,
        appName: String,
        maxSteps: Int = 10,
        maxDurationMs: Long = 25_000L
    ): MacroCrawlResult = withContext(Dispatchers.IO) {
        isCancelled = false
        val startMs = System.currentTimeMillis()
        var steps = 0
        var newScreens = 0
        var newEdges = 0
        val visited = linkedSetOf<String>()
        val clicked = mutableSetOf<String>()
        val backed = mutableSetOf<String>()
        var reason = "Достигнут лимит шагов"

        overlay.show("Обход: $appName") { cancel() }
        try {
            if (!AvaAccessibilityService.isEnabled()) {
                return@withContext MacroCrawlResult(
                    packageName, appName, "Сервис Accessibility не подключён", 0, 0, 0, 0
                )
            }
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return@withContext MacroCrawlResult(
                    packageName, appName, "Не удалось открыть приложение", 0, 0, 0, 0
                )
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (runCatching { context.startActivity(launchIntent) }.isFailure) {
                return@withContext MacroCrawlResult(
                    packageName, appName, "Ошибка запуска приложения", 0, 0, 0, 0
                )
            }

            val firstSnap = waitForForeground(packageName)
            if (isCancelled) {
                reason = "Остановлено пользователем"
            } else if (firstSnap == null || firstSnap.packageName != packageName) {
                reason = "Выход из целевого приложения"
            } else if (firstSnap.isSensitive) {
                reason = firstSnap.sensitiveReason ?: "Чувствительный экран"
            } else {
                var hash = computeHash(firstSnap)
                visited.add(hash)
                if (saveNode(packageName, hash, firstSnap)) newScreens++

                while (true) {
                    if (isCancelled) { reason = "Остановлено пользователем"; break }
                    if (System.currentTimeMillis() - startMs >= maxDurationMs) { reason = "Лимит времени"; break }
                    if (steps >= maxSteps) { reason = "Лимит шагов"; break }

                    val current = AvaAccessibilityService.captureScreenSnapshot()
                    if (current == null || current.isSensitive) {
                        reason = current?.sensitiveReason ?: "Чувствительный экран"; break
                    }
                    if (current.packageName != packageName) {
                        reason = "Выход из целевого приложения"; break
                    }
                    hash = computeHash(current)
                    if (visited.add(hash) && saveNode(packageName, hash, current)) newScreens++

                    val candidate = current.nodes
                        .filter {
                            it.isClickable && !it.isPassword && !it.isEditable &&
                                hasId(it) && !isBlocked(it) &&
                                sig(hash, it) !in clicked
                        }
                        .maxByOrNull { score(it) }

                    if (candidate == null) {
                        if (hash !in backed && visited.size > 1) {
                            backed.add(hash)
                            steps++
                            overlay.updateText("Обход $steps/$maxSteps: Назад")
                            if (!AvaAccessibilityService.performBackAction()) {
                                reason = "Нет безопасных действий"; break
                            }
                            delay(1100L)
                            continue
                        }
                        reason = "Нет безопасных действий"
                        break
                    }

                    clicked.add(sig(hash, candidate))
                    val targetText = candidate.text ?: candidate.contentDescription ?: ""
                    val targetId = candidate.viewId ?: ""
                    val label = targetText.ifBlank { targetId.ifBlank { candidate.className } }
                    steps++
                    overlay.updateText("Обход $steps/$maxSteps: $label")
                    if (!AvaAccessibilityService.clickBySnapshot(candidate)) continue

                    delay(1200L)
                    val after = AvaAccessibilityService.captureScreenSnapshot()
                    if (after == null || after.isSensitive) {
                        reason = after?.sensitiveReason ?: "Чувствительный экран"; break
                    }
                    if (after.packageName != packageName) {
                        reason = "Выход из целевого приложения"; break
                    }
                    val nextHash = computeHash(after)
                    if (visited.add(nextHash) && saveNode(packageName, nextHash, after)) newScreens++
                    if (MacroExplorerStore.saveEdgeIfNew(
                            context,
                            UiEdgeRecord(packageName, hash, "CLICK", targetText.take(120), targetId.take(120), nextHash)
                        )
                    ) {
                        newEdges++
                    }
                }
            }

            runCatching {
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    context.startActivity(this)
                }
            }
            MacroCrawlResult(packageName, appName, reason, steps, visited.size, newScreens, newEdges)
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            overlay.hide()
        }
    }

    private suspend fun waitForForeground(targetPkg: String): MacroScreenSnapshot? {
        val deadline = System.currentTimeMillis() + 4000L
        while (System.currentTimeMillis() < deadline && !isCancelled) {
            val s = AvaAccessibilityService.captureScreenSnapshot()
            if (s != null && s.packageName == targetPkg) {
                delay(450L)
                return AvaAccessibilityService.captureScreenSnapshot()
            }
            delay(120L)
        }
        return AvaAccessibilityService.captureScreenSnapshot()
    }

    private suspend fun saveNode(pkg: String, hash: String, snap: MacroScreenSnapshot): Boolean {
        val summary = snap.nodes.mapNotNull { it.text ?: it.contentDescription }
            .map { it.replace('\n', ' ').trim() }.filter { it.isNotEmpty() }.distinct().take(6)
            .joinToString(" · ").take(140).ifBlank { pkg }
        return MacroExplorerStore.saveScreenNodeIfNew(
            context,
            ScreenNodeRecord(pkg, hash, summary, snap.toCompactJson(0))
        )
    }

    private fun hasId(n: MacroUiNodeSnapshot) =
        !n.viewId.isNullOrBlank() || !n.text.isNullOrBlank() || !n.contentDescription.isNullOrBlank()

    private fun isBlocked(n: MacroUiNodeSnapshot): Boolean {
        val hay = listOfNotNull(n.text, n.contentDescription, n.viewId).joinToString(" ").lowercase()
        return STOP_WORDS.any { hay.contains(it) }
    }

    private fun score(n: MacroUiNodeSnapshot): Int {
        val hay = listOfNotNull(n.text, n.contentDescription, n.viewId).joinToString(" ").lowercase()
        var s = 0
        if (NAV_WORDS.any { hay.contains(it) }) s += 100
        if (!n.viewId.isNullOrBlank()) s += 20
        if (!n.text.isNullOrBlank() || !n.contentDescription.isNullOrBlank()) s += 15
        return s
    }

    private fun sig(hash: String, n: MacroUiNodeSnapshot) =
        "$hash|${n.viewId.orEmpty()}|${n.text.orEmpty()}|${n.contentDescription.orEmpty()}"

    private fun computeHash(snap: MacroScreenSnapshot): String {
        val tokens = snap.nodes.flatMap { n ->
            buildList {
                n.viewId?.takeIf { it.isNotBlank() }?.let { add("id:$it") }
                val lbl = (n.text ?: n.contentDescription)?.trim()
                if (!lbl.isNullOrBlank() && lbl.length <= 40 && lbl.any { it.isLetter() }) {
                    add("t:${lbl.lowercase()}")
                }
            }
        }.distinct().sorted().take(40)
        val raw = if (tokens.isEmpty()) "${snap.packageName}|${snap.lastEventClass.orEmpty()}"
        else "${snap.packageName}|${tokens.joinToString("|")}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private val STOP_WORDS = listOf(
            "оплат", "перевести", "перевод", "отправ", "удал", "выйти", "выход", "подтверд",
            "купить", "заказ", "pay", "send", "transfer", "delete", "remove", "logout",
            "confirm", "buy", "order", "call", "позвон"
        )
        private val NAV_WORDS = listOf(
            "вкладк", "меню", "поиск", "настройк", "главн", "профил", "каталог", "фильтр",
            "tab", "menu", "search", "setting", "home", "nav", "more", "filter", "explore", "profile"
        )
    }
}
