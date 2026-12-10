package com.rt334.anyopen.engine

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets

data class IncomingIntentInfo(
    val action: String,
    val primaryUri: Uri?,
    val extraUris: List<Uri>,
    val sharedText: String?,
    val sharedSubject: String?,
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val scheme: String,
    val host: String
) {
    val actionShortLabel: String
        get() = when (action) {
            Intent.ACTION_VIEW -> "VIEW"
            Intent.ACTION_SEND -> "SEND"
            Intent.ACTION_SEND_MULTIPLE -> "SEND_MULTI"
            Intent.ACTION_EDIT -> "EDIT"
            else -> action.substringAfterLast('.')
        }

    val uriPreview: String
        get() = primaryUri?.toString()
            ?: sharedText?.take(120)
            ?: "无附加 URI"
}

data class MatchedRuleResult(
    val ruleWithTargets: RuleWithTargets,
    val score: Int,
    val matchReason: String
)

data class DispatchResult(
    val success: Boolean,
    val message: String,
    val effectiveMime: String
)

object IntentEngine {

    fun parseIncomingIntent(context: Context, intent: Intent): IncomingIntentInfo {
        val action = intent.action ?: Intent.ACTION_VIEW
        val extraStream: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

        val extraStreams: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) ?: emptyList()
        }

        // Some share sheets publish files only through ClipData (no EXTRA_STREAM),
        // so collect every item instead of looking at the first one.
        val clipUris = buildList {
            intent.clipData?.let { clip ->
                for (index in 0 until clip.itemCount) {
                    clip.getItemAt(index).uri?.let(::add)
                }
            }
        }
        val clipText = intent.clipData?.let { clip ->
            (0 until clip.itemCount)
                .firstNotNullOfOrNull { clip.getItemAt(it).text }
                ?.toString()
        }

        val primaryUri = intent.data ?: extraStream ?: extraStreams.firstOrNull()
            ?: clipUris.firstOrNull()
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: clipText
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)

        val scheme = primaryUri?.scheme?.lowercase().orEmpty()
        val host = primaryUri?.host?.lowercase().orEmpty()

        val displayName = resolveDisplayName(context, primaryUri, sharedText, sharedSubject)
        val extension = extractExtension(displayName, primaryUri)

        val rawMime = intent.type
            ?: primaryUri?.let { runCatching { context.contentResolver.getType(it) }.getOrNull() }
            ?: extension.takeIf { it.isNotEmpty() }?.let {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(it)
            }
            ?: when {
                scheme == "http" || scheme == "https" -> "text/uri-list"
                !sharedText.isNullOrBlank() -> "text/plain"
                else -> "*/*"
            }

        val allUris = (
            listOfNotNull(primaryUri) + extraStreams + listOfNotNull(extraStream) + clipUris
            ).distinct()

        return IncomingIntentInfo(
            action = action,
            primaryUri = primaryUri,
            extraUris = allUris,
            sharedText = sharedText,
            sharedSubject = sharedSubject,
            displayName = displayName,
            extension = extension,
            mimeType = rawMime.lowercase(),
            scheme = scheme,
            host = host
        )
    }

    private fun resolveDisplayName(
        context: Context,
        uri: Uri?,
        sharedText: String?,
        sharedSubject: String?
    ): String {
        if (uri != null) {
            if (uri.scheme == "content") {
                runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val name = cursor.getString(idx)
                                if (!name.isNullOrBlank()) return name
                            }
                        }
                    }
                }
            }
            if (uri.scheme == "http" || uri.scheme == "https") {
                val hostPart = uri.host.orEmpty()
                val pathPart = uri.path?.takeIf { it != "/" }.orEmpty()
                return (hostPart + pathPart).ifBlank { uri.toString() }
            }
            val lastSeg = uri.lastPathSegment
            if (!lastSeg.isNullOrBlank()) {
                return lastSeg.substringAfterLast('/')
            }
            return uri.toString()
        }
        if (!sharedSubject.isNullOrBlank()) return sharedSubject
        if (!sharedText.isNullOrBlank()) return sharedText.lineSequence().firstOrNull()?.take(48) ?: "分享文本"
        return "未知内容"
    }

    private fun extractExtension(displayName: String, uri: Uri?): String {
        val candidate = displayName.substringBefore('?').substringBefore('#')
        val dotIdx = candidate.lastIndexOf('.')
        if (dotIdx in 1 until candidate.lastIndex) {
            val ext = candidate.substring(dotIdx + 1).lowercase()
            if (ext.length in 1..10 && ext.all { it.isLetterOrDigit() }) {
                return ext
            }
        }
        val path = uri?.lastPathSegment?.substringBefore('?') ?: return ""
        val pDot = path.lastIndexOf('.')
        if (pDot in 1 until path.lastIndex) {
            val ext = path.substring(pDot + 1).lowercase()
            if (ext.length in 1..10 && ext.all { it.isLetterOrDigit() }) {
                return ext
            }
        }
        return ""
    }

    fun matchRules(
        incoming: IncomingIntentInfo,
        allRules: List<RuleWithTargets>
    ): List<MatchedRuleResult> {
        val matches = mutableListOf<MatchedRuleResult>()

        for (rwt in allRules) {
            val rule = rwt.rule
            if (!rule.enabled) continue

            // Check source action compatibility
            val actionMatches = when (rule.sourceAction) {
                "ANY", "" -> true
                "ACTION_VIEW" -> incoming.action == Intent.ACTION_VIEW
                "ACTION_SEND" -> incoming.action == Intent.ACTION_SEND || incoming.action == Intent.ACTION_SEND_MULTIPLE
                "ACTION_EDIT" -> incoming.action == Intent.ACTION_EDIT
                else -> incoming.action == rule.sourceAction
            }
            if (!actionMatches) continue

            val tokens = rule.matchPattern
                .split(",", ";", " ", "\n")
                .map { it.trim().lowercase().removePrefix(".") }
                .filter { it.isNotEmpty() }

            if (tokens.isEmpty()) continue

            var bestScore = 0
            var reason = ""

            when (rule.categoryEnum()) {
                MatchCategory.EXTENSION -> {
                    if (incoming.extension.isNotEmpty() && tokens.any { it == incoming.extension || it == "*" }) {
                        bestScore = if (tokens.contains(incoming.extension)) 92 else 15
                        reason = "匹配扩展名 .${incoming.extension}"
                    }
                }
                MatchCategory.URL_SCHEME -> {
                    val fullUrl = incoming.primaryUri?.toString()?.lowercase().orEmpty()
                    val textUrl = incoming.sharedText?.lowercase().orEmpty()
                    for (token in tokens) {
                        val cleaned = token.removePrefix("https://").removePrefix("http://").removeSuffix(":")
                        when {
                            incoming.host.isNotEmpty() && (incoming.host == cleaned || incoming.host.endsWith(".$cleaned")) -> {
                                if (100 > bestScore) {
                                    bestScore = 100
                                    reason = "匹配域名 $cleaned"
                                }
                            }
                            incoming.scheme.isNotEmpty() && incoming.scheme == cleaned -> {
                                if (58 > bestScore) {
                                    bestScore = 58
                                    reason = "匹配协议 $cleaned://"
                                }
                            }
                            fullUrl.contains(cleaned) || textUrl.contains(cleaned) -> {
                                if (48 > bestScore) {
                                    bestScore = 48
                                    reason = "匹配链接关键词 $cleaned"
                                }
                            }
                        }
                    }
                }
                MatchCategory.SHARE_ACTION -> {
                    if (incoming.action == Intent.ACTION_SEND || incoming.action == Intent.ACTION_SEND_MULTIPLE) {
                        val score = scoreMimeTokens(incoming.mimeType, tokens)
                        if (score > 0) {
                            bestScore = score + 10
                            reason = "匹配系统分享 (${incoming.mimeType})"
                        }
                    }
                }
                MatchCategory.MIME_TYPE -> {
                    val score = scoreMimeTokens(incoming.mimeType, tokens)
                    if (score > 0) {
                        bestScore = score
                        reason = if (score <= 15) "万能兜底匹配 (*/*)" else "匹配类型 ${incoming.mimeType}"
                    }
                }
            }

            if (bestScore > 0) {
                matches.add(MatchedRuleResult(rwt, bestScore, reason))
            }
        }

        return matches.sortedWith(
            compareByDescending<MatchedRuleResult> { it.score }
                .thenByDescending { it.ruleWithTargets.targets.isNotEmpty() }
                .thenBy { it.ruleWithTargets.rule.isPreset }
        )
    }

    private fun scoreMimeTokens(actualMime: String, tokens: List<String>): Int {
        var best = 0
        val actualType = actualMime.substringBefore('/')
        for (token in tokens) {
            val score = when {
                token == "*" || token == "*/*" -> 12
                token == actualMime -> 85
                token.endsWith("/*") && token.substringBefore('/') == actualType -> 65
                else -> 0
            }
            if (score > best) best = score
        }
        return best
    }

    fun dispatchToApp(
        context: Context,
        incoming: IncomingIntentInfo,
        targetPackage: String,
        targetActivity: String = "",
        overrideMime: String = "",
        forwardMode: ForwardActionMode = ForwardActionMode.KEEP_ORIGINAL
    ): DispatchResult {
        val effectiveMime = overrideMime.trim().ifBlank { incoming.mimeType.ifBlank { "*/*" } }
        val pm = context.packageManager
        val targetUris = incoming.allTargetUris()
        val hasMultipleUris = targetUris.size > 1

        // Direct launch only mode
        if (forwardMode == ForwardActionMode.LAUNCH_ONLY) {
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                return runCatching {
                    context.startActivity(launchIntent)
                    DispatchResult(true, "已直接启动应用", effectiveMime)
                }.getOrElse {
                    DispatchResult(false, "启动失败：${it.localizedMessage}", effectiveMime)
                }
            }
            return DispatchResult(false, "未找到该应用的启动入口", effectiveMime)
        }

        val targetAction = when (forwardMode) {
            ForwardActionMode.FORCE_VIEW -> Intent.ACTION_VIEW
            ForwardActionMode.FORCE_SEND ->
                if (hasMultipleUris) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
            ForwardActionMode.FORCE_EDIT -> Intent.ACTION_EDIT
            else -> if (incoming.action == Intent.ACTION_SEND && hasMultipleUris) {
                // A share sheet may publish several files under ACTION_SEND. Keep them
                // all by using the multi-share contract instead of sending the first one.
                Intent.ACTION_SEND_MULTIPLE
            } else {
                incoming.action
            }
        }

        // Stage 1: Primary intent with exact requested action & MIME
        val primaryIntent = buildForwardIntent(
            action = targetAction,
            incoming = incoming,
            targetPackage = targetPackage,
            targetActivity = targetActivity,
            effectiveMime = effectiveMime
        )
        if (tryStartActivity(context, primaryIntent)) {
            return DispatchResult(true, "已成功跳转打开", effectiveMime)
        }

        // Stage 2: If explicit activity was empty or failed, try matching any exported handler inside targetPackage
        val fallbackCandidates = mutableListOf<Intent>()

        if (targetActivity.isNotEmpty()) {
            // Try letting package resolve without hardcoded activity
            fallbackCandidates.add(
                buildForwardIntent(targetAction, incoming, targetPackage, "", effectiveMime)
            )
        }

        // With several attachments, try the multi-share contract before any
        // single-attachment downgrade so no URI is silently dropped.
        if (hasMultipleUris) {
            if (targetAction != Intent.ACTION_SEND_MULTIPLE) {
                fallbackCandidates.add(
                    buildForwardIntent(
                        Intent.ACTION_SEND_MULTIPLE, incoming, targetPackage, "", effectiveMime
                    )
                )
                if (effectiveMime != "*/*") {
                    fallbackCandidates.add(
                        buildForwardIntent(
                            Intent.ACTION_SEND_MULTIPLE, incoming, targetPackage, "", "*/*"
                        )
                    )
                }
            }
            if (targetAction != Intent.ACTION_SEND) {
                fallbackCandidates.add(
                    buildForwardIntent(Intent.ACTION_SEND, incoming, targetPackage, "", effectiveMime)
                )
                if (effectiveMime != "*/*") {
                    fallbackCandidates.add(
                        buildForwardIntent(Intent.ACTION_SEND, incoming, targetPackage, "", "*/*")
                    )
                }
            }
        } else if (targetAction != Intent.ACTION_SEND) {
            // Try converting VIEW -> SEND (great for chat/notes apps that don't handle VIEW)
            fallbackCandidates.add(
                buildForwardIntent(Intent.ACTION_SEND, incoming, targetPackage, "", effectiveMime)
            )
            fallbackCandidates.add(
                buildForwardIntent(Intent.ACTION_SEND, incoming, targetPackage, "", "*/*")
            )
        }

        // Try VIEW with wildcard MIME */* or text/plain
        if (targetAction != Intent.ACTION_VIEW || effectiveMime != "*/*") {
            fallbackCandidates.add(
                buildForwardIntent(Intent.ACTION_VIEW, incoming, targetPackage, "", "*/*")
            )
        }

        for (candidate in fallbackCandidates) {
            if (tryStartActivity(context, candidate)) {
                return DispatchResult(
                    true,
                    "已通过智能兼容模式 (${candidate.action?.substringAfterLast('.')}) 打开",
                    candidate.type ?: effectiveMime
                )
            }
        }

        // Stage 3: Final fallback — launch target app's main launcher activity with data/extras attached
        val launcherIntent = pm.getLaunchIntentForPackage(targetPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetUris.isNotEmpty()) {
                clipData = buildUriClipData(incoming.displayName, targetUris)
                if (targetUris.size == 1) {
                    putExtra(Intent.EXTRA_STREAM, targetUris.first())
                } else {
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(targetUris))
                }
            }
            incoming.sharedText?.takeIf { it.isNotBlank() }?.let {
                putExtra(Intent.EXTRA_TEXT, it)
            }
        }
        if (launcherIntent != null && tryStartActivity(context, launcherIntent)) {
            return DispatchResult(
                true,
                "目标应用未声明此类型入口，已携带参数直接启动应用",
                effectiveMime
            )
        }

        return DispatchResult(
            false,
            "无法调起该应用（可能已卸载或拒绝外部访问）",
            effectiveMime
        )
    }

    private fun buildForwardIntent(
        action: String,
        incoming: IncomingIntentInfo,
        targetPackage: String,
        targetActivity: String,
        effectiveMime: String
    ): Intent {
        val uris = incoming.allTargetUris()
        return Intent(action).apply {
            if (targetActivity.isNotBlank()) {
                component = ComponentName(targetPackage, targetActivity)
            } else {
                setPackage(targetPackage)
            }

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (ForwardPermissions.grantsWritePermission(action)) {
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }

            when (action) {
                Intent.ACTION_SEND -> {
                    type = effectiveMime
                    if (uris.isNotEmpty()) {
                        // ACTION_SEND only takes one stream, but every attachment still
                        // travels in ClipData so receivers that read the clip do not lose files.
                        putExtra(Intent.EXTRA_STREAM, uris.first())
                        clipData = buildUriClipData(incoming.displayName, uris)
                    }
                    incoming.sharedText?.takeIf { it.isNotBlank() }?.let {
                        putExtra(Intent.EXTRA_TEXT, it)
                    }
                    incoming.sharedSubject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    type = effectiveMime
                    if (uris.isNotEmpty()) {
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                        clipData = buildUriClipData(incoming.displayName, uris)
                    }
                    incoming.sharedText?.takeIf { it.isNotBlank() }?.let {
                        putExtra(Intent.EXTRA_TEXT, it)
                    }
                    incoming.sharedSubject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
                }
                else -> {
                    val uri = incoming.primaryUri
                    if (uri != null) {
                        if (incoming.scheme == "http" || incoming.scheme == "https") {
                            data = uri
                        } else {
                            setDataAndType(uri, effectiveMime)
                            clipData = ClipData.newRawUri(incoming.displayName, uri)
                        }
                    } else {
                        type = effectiveMime
                        incoming.sharedText?.let { putExtra(Intent.EXTRA_TEXT, it) }
                    }
                }
            }
        }
    }

    private fun IncomingIntentInfo.allTargetUris(): List<Uri> =
        (listOfNotNull(primaryUri) + extraUris).distinct()

    private fun buildUriClipData(label: String, uris: List<Uri>): ClipData? {
        val first = uris.firstOrNull() ?: return null
        return ClipData.newRawUri(label, first).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
