package com.rt334.anyopen.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserManager
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class ExportedActivityEntry(
    val className: String,
    val label: String,
    val supportedActions: Set<String>
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val launcherActivity: String,
    val exportedActivities: List<ExportedActivityEntry>
)

open class InstalledAppScanner(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, Drawable>()
    private val labelCache = ConcurrentHashMap<String, String>()

    /**
     * Bumped on every cache invalidation. The ViewModel compares this with the
     * generation it last scanned so a package rename/update forces a fresh scan
     * even while the normal scan TTL is still open.
     */
    private val cacheGeneration = AtomicLong(0L)
    val cacheVersion: Long get() = cacheGeneration.get()

    open suspend fun scanAllVisibleApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val packageMap = LinkedHashMap<String, MutablePackageAccumulator>()

        fun getOrCreateAcc(pkg: String, appInfo: ApplicationInfo?): MutablePackageAccumulator {
            return packageMap.getOrPut(pkg) {
                val resolvedAppInfo = appInfo ?: runCatching { getAppInfoCompat(pm, pkg) }.getOrNull()
                val appLabel = resolvedAppInfo?.let {
                    runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
                }?.takeIf { it.isNotBlank() } ?: pkg
                val isSystem = if (resolvedAppInfo != null) {
                    (resolvedAppInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (resolvedAppInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                } else {
                    false
                }
                labelCache[pkg] = appLabel
                MutablePackageAccumulator(
                    packageName = pkg,
                    label = appLabel,
                    isSystemApp = isSystem
                )
            }
        }

        // 1. Scan LauncherApps across all user profiles (reliably finds every app in app drawer)
        runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val profiles = userManager?.userProfiles?.ifEmpty { listOf(Process.myUserHandle()) }
                ?: listOf(Process.myUserHandle())
            if (launcherApps != null) {
                for (profile in profiles) {
                    val activities = runCatching {
                        launcherApps.getActivityList(null, profile)
                    }.getOrElse { emptyList() }
                    for (lai in activities) {
                        val pkg = lai.componentName.packageName
                        if (pkg == selfPackage) continue
                        val acc = getOrCreateAcc(pkg, lai.applicationInfo)
                        val actClass = lai.componentName.className
                        if (acc.launcherActivity.isEmpty()) {
                            acc.launcherActivity = actClass
                        }
                        val actLabel = lai.label?.toString().orEmpty()
                            .ifBlank { actClass.substringAfterLast('.') }
                        acc.activities.getOrPut(actClass) {
                            MutableActivityAccumulator(actClass, actLabel)
                        }.actions.add("LAUNCHER")
                    }
                }
            }
        }

        // 2. Scan with MATCH_ALL (NOT MATCH_DEFAULT_ONLY, which previously filtered out launcher apps!)
        val probeIntents = listOf(
            "LAUNCHER" to Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            "INFO" to Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_INFO),
            "TV" to Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            "VIEW" to Intent(Intent.ACTION_VIEW).setType("*/*"),
            "TEXT" to Intent(Intent.ACTION_VIEW).setType("text/plain"),
            "IMAGE" to Intent(Intent.ACTION_VIEW).setType("image/*"),
            "VIDEO" to Intent(Intent.ACTION_VIEW).setType("video/*"),
            "AUDIO" to Intent(Intent.ACTION_VIEW).setType("audio/*"),
            "PDF" to Intent(Intent.ACTION_VIEW).setType("application/pdf"),
            "LINK" to Intent(Intent.ACTION_VIEW, "https://example.com".toUri()),
            "SEND" to Intent(Intent.ACTION_SEND).setType("*/*"),
            "SEND_TEXT" to Intent(Intent.ACTION_SEND).setType("text/plain"),
            "SEND_IMAGE" to Intent(Intent.ACTION_SEND).setType("image/*"),
            "SEND_MULTI" to Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*"),
            "EDIT" to Intent(Intent.ACTION_EDIT).setType("*/*"),
            "PICK" to Intent(Intent.ACTION_GET_CONTENT).setType("*/*"),
            "PROCESS_TEXT" to Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
        )

        for ((tag, intent) in probeIntents) {
            val resolved = queryActivitiesCompat(pm, intent, matchDefaultOnly = false)
            for (info in resolved) {
                val actInfo = info.activityInfo ?: continue
                val pkg = actInfo.packageName ?: continue
                if (pkg == selfPackage) continue

                val acc = getOrCreateAcc(pkg, actInfo.applicationInfo)
                if (tag == "LAUNCHER" && acc.launcherActivity.isEmpty()) {
                    acc.launcherActivity = actInfo.name
                }
                val actLabel = runCatching { info.loadLabel(pm).toString() }
                    .getOrDefault(actInfo.name.substringAfterLast('.'))
                acc.activities.getOrPut(actInfo.name) {
                    MutableActivityAccumulator(actInfo.name, actLabel)
                }.actions.add(tag)
            }
        }

        // 3. Merge all visible installed applications (catches apps visible via <queries> even with custom MIME/schemes).
        // 这里必须用 0（而不是 MATCH_ALL）：MATCH_ALL 只适用于 queryIntentActivities 等查询 API，
        // 传给 getInstalledApplications 会被 Lint 判为 WrongConstant，且 0 本来就返回全部可见应用。
        val installedApps = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
        }.getOrElse { emptyList() }

        for (appInfo in installedApps) {
            val pkg = appInfo.packageName ?: continue
            if (pkg == selfPackage || !appInfo.enabled) continue
            val existing = packageMap[pkg]
            if (existing == null) {
                val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: continue
                val acc = getOrCreateAcc(pkg, appInfo)
                if (acc.launcherActivity.isEmpty()) {
                    acc.launcherActivity = launchIntent.component?.className.orEmpty()
                }
            } else if (existing.launcherActivity.isEmpty()) {
                pm.getLaunchIntentForPackage(pkg)?.component?.className?.let {
                    existing.launcherActivity = it
                }
            }
        }

        // 4. Enrich exported activities from PackageInfo so users can pick any exported Activity inside an app.
        // Load every visible package in one IPC instead of calling getPackageInfo once per app.
        val packageInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PackageManager.GET_ACTIVITIES)
            }
        }.getOrElse { emptyList() }
        val packageInfoByPackage = packageInfos.associateBy { it.packageName }

        for ((pkg, acc) in packageMap) {
            packageInfoByPackage[pkg]?.activities?.forEach { actInfo ->
                if (actInfo.exported && actInfo.enabled) {
                    val existing = acc.activities[actInfo.name]
                    if (existing == null) {
                        val actLabel = runCatching { actInfo.loadLabel(pm).toString() }
                            .getOrDefault(actInfo.name.substringAfterLast('.'))
                        acc.activities[actInfo.name] = MutableActivityAccumulator(
                            className = actInfo.name,
                            label = actLabel,
                            actions = linkedSetOf("EXPORTED")
                        )
                    }
                }
            }
        }

        val activityLabelOrder = AppLabelOrder.comparator()
        packageMap.values
            .map { acc ->
                InstalledAppInfo(
                    packageName = acc.packageName,
                    label = acc.label,
                    isSystemApp = acc.isSystemApp,
                    launcherActivity = acc.launcherActivity,
                    exportedActivities = acc.activities.values
                        .map { ExportedActivityEntry(it.className, it.label, it.actions.toSet()) }
                        .sortedWith(compareBy(activityLabelOrder) { it.label })
                )
            }
            .let { AppLabelOrder.sortApps(it) }
    }

    /**
     * Drops cached icons/labels after an install, update, uninstall or locale
     * change. Without this, a renamed app keeps its old label until the process
     * is restarted.
     */
    fun invalidateCache(packageName: String? = null) {
        cacheGeneration.incrementAndGet()
        if (packageName == null) {
            iconCache.clear()
            labelCache.clear()
        } else {
            iconCache.remove(packageName)
            labelCache.remove(packageName)
        }
    }

    fun getAppIcon(packageName: String): Drawable? {
        iconCache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            iconCache[packageName] = drawable
            drawable
        }.getOrNull()
    }

    fun getAppLabel(packageName: String): String {
        labelCache[packageName]?.let { return it }
        val label = runCatching {
            val pm = context.packageManager
            val appInfo = getAppInfoCompat(pm, packageName)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrNull()
        if (label != null) {
            labelCache[packageName] = label
        }
        return label ?: packageName
    }

    private fun getAppInfoCompat(pm: PackageManager, packageName: String): ApplicationInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
    }

    suspend fun queryNativeHandlersFor(info: IncomingIntentInfo): List<NativeHandlerInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val selfPackage = context.packageName
            val probe = Intent(info.action).apply {
                when (info.action) {
                    Intent.ACTION_SEND -> {
                        type = info.mimeType.ifBlank { "*/*" }
                        info.primaryUri?.let { putExtra(Intent.EXTRA_STREAM, it) }
                        info.sharedText?.let { putExtra(Intent.EXTRA_TEXT, it) }
                    }
                    Intent.ACTION_SEND_MULTIPLE -> {
                        type = info.mimeType.ifBlank { "*/*" }
                    }
                    else -> {
                        if (info.primaryUri != null) {
                            if (info.scheme == "http" || info.scheme == "https") {
                                data = info.primaryUri
                            } else {
                                setDataAndType(info.primaryUri, info.mimeType.ifBlank { "*/*" })
                            }
                        } else {
                            type = info.mimeType.ifBlank { "*/*" }
                        }
                    }
                }
            }

            queryActivitiesCompat(pm, probe, matchDefaultOnly = true)
                .mapNotNull { resolveInfo ->
                    val act = resolveInfo.activityInfo ?: return@mapNotNull null
                    if (act.packageName == selfPackage) return@mapNotNull null
                    val appLabel = runCatching { pm.getApplicationLabel(act.applicationInfo).toString() }
                        .getOrDefault(act.packageName)
                    val actLabel = runCatching { resolveInfo.loadLabel(pm).toString() }
                        .getOrDefault(appLabel)
                    NativeHandlerInfo(
                        packageName = act.packageName,
                        activityName = act.name,
                        appLabel = appLabel,
                        activityLabel = actLabel
                    )
                }
                .distinctBy { "${it.packageName}/${it.activityName}" }
        }

    fun queryActivitiesCompat(
        pm: PackageManager,
        intent: Intent,
        matchDefaultOnly: Boolean = false
    ): List<ResolveInfo> {
        val flag = if (matchDefaultOnly) {
            PackageManager.MATCH_DEFAULT_ONLY
        } else {
            PackageManager.MATCH_ALL
        }
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(flag.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, flag)
            }
        }.getOrElse { emptyList() }
    }

    private class MutablePackageAccumulator(
        val packageName: String,
        val label: String,
        val isSystemApp: Boolean,
        var launcherActivity: String = "",
        val activities: LinkedHashMap<String, MutableActivityAccumulator> = LinkedHashMap()
    )

    private class MutableActivityAccumulator(
        val className: String,
        val label: String,
        val actions: LinkedHashSet<String> = LinkedHashSet()
    )
}

data class NativeHandlerInfo(
    val packageName: String,
    val activityName: String,
    val appLabel: String,
    val activityLabel: String
)
