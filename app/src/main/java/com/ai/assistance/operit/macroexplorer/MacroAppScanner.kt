package com.ai.assistance.operit.macroexplorer

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

class MacroAppScanner(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val ownPkg: String = context.packageName

    suspend fun scanInstalledApps(): List<ScannedAppRecord> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launchIntent, 0)
        }

        val unique = linkedMapOf<String, String>()
        for (info in infos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPkg || pkg in unique) continue
            val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault("")
            unique[pkg] = label.ifBlank { pkg }
        }

        unique.entries.map { (pkg, label) ->
            val links = extractDeepLinksFromManifest(pkg)
            ScannedAppRecord(
                packageName = pkg,
                appName = label,
                isExcluded = false,
                deepLinks = links,
                lastScannedAt = now
            )
        }.sortedBy { it.appName.lowercase() }
    }

    private fun extractDeepLinksFromManifest(packageName: String): List<MacroDeepLinkInfo> {
        val found = linkedMapOf<String, MacroDeepLinkInfo>()
        val targetContext = runCatching { context.createPackageContext(packageName, 0) }.getOrNull()
            ?: return emptyList()
        var parser: XmlResourceParser? = null
        try {
            parser = targetContext.assets.openXmlResourceParser("AndroidManifest.xml")
            var event = parser.eventType
            var inActivity = false
            var inFilter = false
            var currentActivity = ""
            var hasView = false
            var hasBrowsable = false
            val schemes = mutableListOf<String>()
            val hosts = mutableListOf<String>()
            val paths = mutableListOf<String>()

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "activity", "activity-alias" -> {
                            inActivity = true
                            val raw = parser.getAndroidAttr("name").orEmpty()
                            currentActivity = when {
                                raw.startsWith(".") -> packageName + raw
                                !raw.contains(".") && raw.isNotEmpty() -> "$packageName.$raw"
                                else -> raw
                            }
                        }
                        "intent-filter" -> if (inActivity) {
                            inFilter = true
                            hasView = false
                            hasBrowsable = false
                            schemes.clear()
                            hosts.clear()
                            paths.clear()
                        }
                        "action" -> if (inFilter && parser.getAndroidAttr("name") == Intent.ACTION_VIEW) {
                            hasView = true
                        }
                        "category" -> if (inFilter && parser.getAndroidAttr("name") == Intent.CATEGORY_BROWSABLE) {
                            hasBrowsable = true
                        }
                        "data" -> if (inFilter) {
                            parser.getAndroidAttr("scheme")?.trim()?.takeIf { it.isNotEmpty() }?.let { schemes.add(it) }
                            parser.getAndroidAttr("host")?.trim()?.takeIf { it.isNotEmpty() }?.let { hosts.add(it) }
                            val path = parser.getAndroidAttr("path")
                                ?: parser.getAndroidAttr("pathPrefix")
                                ?: parser.getAndroidAttr("pathPattern")
                            path?.trim()?.takeIf { it.isNotEmpty() }?.let { paths.add(it) }
                        }
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "intent-filter" -> {
                            if (inFilter && hasView && hasBrowsable && schemes.isNotEmpty()) {
                                for (s in schemes.distinct()) {
                                    if (hosts.isEmpty()) {
                                        val info = MacroDeepLinkInfo(s, "", "", currentActivity)
                                        found.putIfAbsent("$s||", info)
                                    } else {
                                        for (h in hosts.distinct()) {
                                            if (paths.isEmpty()) {
                                                val info = MacroDeepLinkInfo(s, h, "", currentActivity)
                                                found.putIfAbsent("$s|$h|", info)
                                            } else {
                                                for (p in paths.distinct()) {
                                                    val info = MacroDeepLinkInfo(s, h, p, currentActivity)
                                                    found.putIfAbsent("$s|$h|$p", info)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            inFilter = false
                        }
                        "activity", "activity-alias" -> {
                            inActivity = false
                            currentActivity = ""
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Throwable) {
            // Skip unreadable/protected APKs
        } finally {
            runCatching { parser?.close() }
        }
        return found.values.toList()
    }

    private fun XmlResourceParser.getAndroidAttr(name: String): String? {
        for (i in 0 until attributeCount) {
            val ns = getAttributeNamespace(i)
            if (getAttributeName(i) == name && (ns == ANDROID_NS || ns.isEmpty())) {
                return getAttributeValue(i)
            }
        }
        return null
    }

    companion object {
        private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
