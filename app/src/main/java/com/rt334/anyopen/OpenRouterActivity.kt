package com.rt334.anyopen

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.engine.AutoLaunchPolicy
import com.rt334.anyopen.engine.IncomingIntentInfo
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.IntentEngine
import com.rt334.anyopen.engine.MatchedRuleResult
import com.rt334.anyopen.engine.NativeHandlerInfo
import com.rt334.anyopen.engine.RouterRequestIdentity
import com.rt334.anyopen.ui.components.AppIconView
import com.rt334.anyopen.ui.components.AppPickerBottomSheet
import com.rt334.anyopen.ui.RuleSourceAction
import com.rt334.anyopen.ui.components.MonoBadge
import com.rt334.anyopen.ui.theme.AnyOpenTheme
import com.rt334.anyopen.ui.theme.MonoTagStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OpenRouterActivity : ComponentActivity() {

    companion object {
        const val EXTRA_BYPASS_AUTO_LAUNCH = "com.rt334.anyopen.EXTRA_BYPASS_AUTO_LAUNCH"
    }

    // Hoisted state so a second open request delivered via onNewIntent refreshes the
    // chooser instead of leaving the previous file on screen.
    private val incomingState = mutableStateOf<IncomingIntentInfo?>(null)
    private val bypassAutoLaunchState = mutableStateOf(false)
    private val requestIdState = mutableStateOf(0L)

    // A recreated Activity (rotation, process restore) replays the same Intent. Never
    // auto-launch again in that case: the first instance may already have dispatched,
    // and a second launch would open the target app twice.
    private val autoLaunchAllowedState = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        autoLaunchAllowedState.value = savedInstanceState == null
        handleIntent(intent)

        val app = application as AnyOpenApplication
        val themeMode = app.themeModeStore.load()

        setContent {
            AnyOpenTheme(darkTheme = themeMode.resolveDark(isSystemInDarkTheme())) {
                val incoming = incomingState.value
                if (incoming != null) {
                    OpenRouterOverlay(
                        incoming = incoming,
                        requestId = requestIdState.value,
                        app = app,
                        bypassAutoLaunch = bypassAutoLaunchState.value,
                        allowAutoLaunch = autoLaunchAllowedState.value,
                        onDispatchAndFinish = { pkg, act, appLabel, ruleName, ruleId, overrideMime, forwardMode ->
                            dispatchAndClose(
                                incoming = incoming,
                                targetPackage = pkg,
                                targetActivity = act,
                                targetAppLabel = appLabel,
                                matchedRuleName = ruleName,
                                matchedRuleId = ruleId,
                                overrideMime = overrideMime,
                                forwardMode = forwardMode
                            )
                        },
                        onOpenManager = {
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                            finish()
                        },
                        onDismiss = { finish() }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A fresh open/share request is allowed to auto-launch even if this instance
        // was originally restored from saved state.
        autoLaunchAllowedState.value = true
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val requestId = requestIdState.value + 1
        requestIdState.value = requestId
        bypassAutoLaunchState.value =
            intent.getBooleanExtra(EXTRA_BYPASS_AUTO_LAUNCH, false)
        // Hide the previous request while the new one is parsed off the main thread:
        // resolving a DISPLAY_NAME from a content provider can block on a remote app.
        incomingState.value = null

        val intentCopy = Intent(intent)
        lifecycleScope.launch {
            val parsed = try {
                withContext(Dispatchers.IO) {
                    IntentEngine.parseIncomingIntent(this@OpenRouterActivity, intentCopy)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (requestIdState.value != requestId) return@launch
            if (parsed != null) {
                incomingState.value = parsed
            } else {
                Toast.makeText(
                    this@OpenRouterActivity,
                    "无法读取此内容",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }

    private fun dispatchAndClose(
        incoming: IncomingIntentInfo,
        targetPackage: String,
        targetActivity: String,
        targetAppLabel: String,
        matchedRuleName: String,
        matchedRuleId: Long,
        overrideMime: String,
        forwardMode: ForwardActionMode
    ): Boolean {
        val app = application as AnyOpenApplication
        val result = IntentEngine.dispatchToApp(
            context = this,
            incoming = incoming,
            targetPackage = targetPackage,
            targetActivity = targetActivity,
            overrideMime = overrideMime,
            forwardMode = forwardMode
        )

        if (result.success) {
            // Use the process-lifetime scope: this Activity finishes immediately after a
            // successful dispatch, which would cancel lifecycleScope before the insert.
            app.applicationScope.launch {
                app.repository.recordOpenHistory(
                    OpenHistoryEntity(
                        displayName = incoming.displayName,
                        uriString = incoming.uriPreview,
                        mimeType = incoming.mimeType,
                        sourceAction = incoming.actionShortLabel,
                        targetPackageName = targetPackage,
                        targetAppName = targetAppLabel,
                        matchedRuleName = matchedRuleName,
                        matchedRuleId = matchedRuleId,
                        overrideMimeUsed = if (overrideMime.isNotBlank()) overrideMime else result.effectiveMime
                    )
                )
            }
        }

        if (!result.success || result.message.contains("兼容") || result.message.contains("直接启动")) {
            Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
        }
        if (result.success) {
            finish()
        }
        return result.success
    }
}

private data class PinnedCandidate(
    val target: RuleTargetAppEntity,
    val ruleId: Long,
    val ruleName: String,
    val matchReason: String,
    val effectiveOverrideMime: String,
    val effectiveForwardMode: ForwardActionMode
)

@Composable
private fun OpenRouterOverlay(
    incoming: IncomingIntentInfo,
    requestId: Long,
    app: AnyOpenApplication,
    bypassAutoLaunch: Boolean,
    allowAutoLaunch: Boolean,
    onDispatchAndFinish: (
        pkg: String,
        act: String,
        appLabel: String,
        ruleName: String,
        ruleId: Long,
        overrideMime: String,
        forwardMode: ForwardActionMode
    ) -> Boolean,
    onOpenManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var matchedRules by remember { mutableStateOf<List<MatchedRuleResult>>(emptyList()) }
    var nativeHandlers by remember { mutableStateOf<List<NativeHandlerInfo>>(emptyList()) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }
    // Labels for pinned candidates are prefetched off the main thread so composing the
    // chooser rows never performs a PackageManager IPC.
    var pinnedAppLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    // Keep the user's chooser choices across rotation/process recreation. The request
    // key distinguishes restored choices from a genuinely new open/share request.
    // null = follow the matched rule/target defaults; "" = explicitly keep the original type.
    var selectedOverrideMime by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedForwardMode by rememberSaveable { mutableStateOf<ForwardActionMode?>(null) }
    var showAddAnyAppSheet by rememberSaveable { mutableStateOf(false) }
    var rememberWhenAdding by rememberSaveable { mutableStateOf(true) }
    var handledRequestKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(requestId, incoming) {
        isLoading = true
        val requestKey = RouterRequestIdentity.keyOf(incoming)
        if (handledRequestKey != requestKey) {
            selectedOverrideMime = null
            selectedForwardMode = null
            handledRequestKey = requestKey
        }
        app.repository.ensureDefaultPresetsSeeded()
        val allRules = app.repository.getAllRulesOnce()
        val matches = IntentEngine.matchRules(incoming, allRules)
        matchedRules = matches

        // Resolve every pinned target label before the rows render; the scanner caches
        // results, so later chooser openings are cheap.
        val pinnedPackages = matches
            .flatMap { it.ruleWithTargets.targets }
            .map { it.packageName }
            .distinct()
        pinnedAppLabels = withContext(Dispatchers.IO) {
            pinnedPackages.associateWith { app.appScanner.getAppLabel(it) }
        }

        val topRule = matches.firstOrNull()?.ruleWithTargets
        if (topRule != null) {
            // Check Auto-Launch
            if (
                AutoLaunchPolicy.shouldAutoLaunch(
                    allowAutoLaunch = allowAutoLaunch,
                    bypassAutoLaunch = bypassAutoLaunch,
                    ruleAutoLaunch = topRule.rule.autoLaunch,
                    hasTargets = topRule.sortedTargets.isNotEmpty()
                )
            ) {
                val chosen = topRule.sortedTargets.firstOrNull { it.isDefault }
                    ?: topRule.sortedTargets.first()
                val label = pinnedAppLabels[chosen.packageName] ?: chosen.packageName
                val effMime = chosen.effectiveOverrideMime(topRule.rule.overrideMimeType)
                val effMode = chosen.effectiveForwardMode(topRule.rule.forwardModeEnum())

                val handled = onDispatchAndFinish(
                    chosen.packageName,
                    chosen.activityName,
                    label,
                    topRule.rule.name,
                    topRule.rule.id,
                    effMime,
                    effMode
                )
                // If auto-launch failed, fall through and show the chooser instead of
                // leaving the loading spinner running forever.
                if (handled) return@LaunchedEffect
            }
        }

        nativeHandlers = app.appScanner.queryNativeHandlersFor(incoming)
        isLoading = false
    }

    // The full installed-app list is only needed by the "pick any app" sheet, so keep
    // it off the chooser's critical path and scan lazily when that sheet is opened.
    LaunchedEffect(showAddAnyAppSheet) {
        if (showAddAnyAppSheet && installedApps.isEmpty()) {
            isLoadingApps = true
            installedApps = runCatching { app.appScanner.scanAllVisibleApps() }
                .getOrDefault(installedApps)
            isLoadingApps = false
        }
    }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    val pinnedCandidates = remember(matchedRules) {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<PinnedCandidate>()
        matchedRules.forEach { matched ->
            val r = matched.ruleWithTargets.rule
            matched.ruleWithTargets.sortedTargets.forEach { target ->
                val key = "${target.packageName}/${target.activityName}"
                if (seen.add(key)) {
                    val effMime = target.effectiveOverrideMime(r.overrideMimeType)
                    val effMode = target.effectiveForwardMode(r.forwardModeEnum())
                    result.add(PinnedCandidate(target, r.id, r.name, matched.matchReason, effMime, effMode))
                }
            }
        }
        result
    }

    val topMatch = matchedRules.firstOrNull()
    val defaultOverrideMime = topMatch?.ruleWithTargets?.rule?.overrideMimeType.orEmpty()
    val defaultForwardMode = topMatch?.ruleWithTargets?.rule?.forwardModeEnum()
        ?: ForwardActionMode.KEEP_ORIGINAL
    val effectiveOverrideMime = selectedOverrideMime ?: defaultOverrideMime
    val effectiveForwardMode = selectedForwardMode ?: defaultForwardMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "任意打开 · 选择目标应用",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = incoming.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onOpenManager) {
                        Icon(Icons.Filled.Settings, contentDescription = "管理所有规则")
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("chooser_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Intent Inspector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MonoBadge(
                        text = incoming.actionShortLabel,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    MonoBadge(text = incoming.mimeType)
                    if (incoming.extension.isNotEmpty()) {
                        MonoBadge(
                            text = ".${incoming.extension}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (topMatch != null) {
                        MonoBadge(
                            text = "命中: ${topMatch.ruleWithTargets.rule.name} · ${topMatch.matchReason}",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick MIME override & action override chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "强转:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        "" to "原类型",
                        "text/plain" to "文本",
                        "image/*" to "图片",
                        "video/*" to "视频",
                        "audio/*" to "音频",
                        "*/*" to "*/*"
                    ).forEach { (mimeVal, label) ->
                        FilterChip(
                            selected = effectiveOverrideMime == mimeVal,
                            onClick = { selectedOverrideMime = mimeVal },
                            label = { Text(label) }
                        )
                    }
                    FilterChip(
                        selected = effectiveForwardMode == ForwardActionMode.FORCE_SEND,
                        onClick = {
                            selectedForwardMode =
                                if (effectiveForwardMode == ForwardActionMode.FORCE_SEND) {
                                    ForwardActionMode.KEEP_ORIGINAL
                                } else {
                                    ForwardActionMode.FORCE_SEND
                                }
                        },
                        label = { Text("以分享模式发送") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 10.dp)
                    ) {
                        if (pinnedCandidates.isNotEmpty()) {
                            item(key = "pinned_header") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "已添加到此打开方式的应用",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            items(
                                pinnedCandidates,
                                key = { "pinned_${it.target.id}" }
                            ) { candidate ->
                                val label = appLabelMap[candidate.target.packageName]
                                    ?: pinnedAppLabels[candidate.target.packageName]
                                    ?: candidate.target.packageName
                                val finalMime = selectedOverrideMime ?: candidate.effectiveOverrideMime
                                val finalMode = selectedForwardMode ?: candidate.effectiveForwardMode

                                ChooserAppRow(
                                    packageName = candidate.target.packageName,
                                    appLabel = label,
                                    subtitle = buildString {
                                        append(candidate.ruleName)
                                        if (candidate.target.activityName.isNotBlank()) {
                                            append(" · ")
                                            append(candidate.target.activityName.substringAfterLast('.'))
                                        }
                                        if (finalMime.isNotBlank()) {
                                            append(" · ")
                                            append(finalMime)
                                        }
                                    },
                                    reason = candidate.matchReason,
                                    badgeText = if (candidate.target.isDefault) "首选" else "自定义",
                                    highlighted = true,
                                    appScanner = app.appScanner,
                                    onClick = {
                                        onDispatchAndFinish(
                                            candidate.target.packageName,
                                            candidate.target.activityName,
                                            label,
                                            candidate.ruleName,
                                            candidate.ruleId,
                                            finalMime,
                                            finalMode
                                        )
                                    }
                                )
                            }
                        }

                        if (nativeHandlers.isNotEmpty()) {
                            item(key = "native_header") {
                                Text(
                                    text = "系统原生可处理的应用 (${nativeHandlers.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }

                            items(
                                nativeHandlers,
                                key = { "native_${it.packageName}_${it.activityName}" }
                            ) { native ->
                                ChooserAppRow(
                                    packageName = native.packageName,
                                    appLabel = native.appLabel,
                                    subtitle = native.packageName,
                                    badgeText = "系统默认支持",
                                    highlighted = false,
                                    appScanner = app.appScanner,
                                    onClick = {
                                        onDispatchAndFinish(
                                            native.packageName,
                                            native.activityName,
                                            native.appLabel,
                                            topMatch?.ruleWithTargets?.rule?.name ?: "原生打开",
                                            topMatch?.ruleWithTargets?.rule?.id ?: 0L,
                                            effectiveOverrideMime,
                                            effectiveForwardMode
                                        )
                                    }
                                )
                            }
                        }

                        if (pinnedCandidates.isEmpty() && nativeHandlers.isEmpty()) {
                            item(key = "no_handlers") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "系统未找到原生支持此格式的应用，点击下方按钮立即添加任意应用强行打开！",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rememberWhenAdding,
                            onCheckedChange = { rememberWhenAdding = it }
                        )
                        Text(
                            text = "添加并打开时，永久记住到此打开方式",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { rememberWhenAdding = !rememberWhenAdding }
                        )
                    }

                    Button(
                        onClick = {
                            if (installedApps.isEmpty()) isLoadingApps = true
                            showAddAnyAppSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("chooser_add_any_app_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("从全部本机应用中选择任意应用打开")
                    }
                }
            }
        }
    }

    if (showAddAnyAppSheet) {
        AppPickerBottomSheet(
            title = "选择任意应用打开此内容",
            subtitle = "即使该应用未声明支持 ${incoming.mimeType}，也会智能兼容转发",
            installedApps = installedApps,
            isLoadingApps = isLoadingApps,
            alreadyAddedPackages = pinnedCandidates.map { it.target.packageName }.toSet(),
            appScanner = app.appScanner,
            onDismiss = { showAddAnyAppSheet = false },
            onSelectApp = { pkg, act ->
                showAddAnyAppSheet = false
                val label = appLabelMap[pkg]
                    ?: pinnedAppLabels[pkg]
                    ?: pkg
                scope.launch {
                    var ruleLabel = topMatch?.ruleWithTargets?.rule?.name ?: "自定义规则"
                    var matchedRuleId = topMatch?.ruleWithTargets?.rule?.id ?: 0L
                    if (rememberWhenAdding) {
                        val existingBest = topMatch?.takeIf { it.score >= 45 }?.ruleWithTargets?.rule
                        val targetRuleId = if (existingBest != null) {
                            ruleLabel = existingBest.name
                            matchedRuleId = existingBest.id
                            existingBest.id
                        } else {
                            // Create a dedicated rule for this extension/scheme/MIME.
                            // Remember it for the action the content arrived with, so the
                            // next share/open hits this rule instead of creating a duplicate.
                            val ruleSourceAction = RuleSourceAction.forIncomingAction(incoming.action)
                            val newRule = when {
                                incoming.extension.isNotEmpty() -> OpenRuleEntity(
                                    name = ".${incoming.extension.uppercase()} 文件",
                                    matchCategory = MatchCategory.EXTENSION.name,
                                    matchPattern = incoming.extension,
                                    sourceAction = ruleSourceAction,
                                    overrideMimeType = effectiveOverrideMime,
                                    forwardActionMode = effectiveForwardMode.name,
                                    iconKey = "file"
                                )
                                incoming.host.isNotEmpty() -> OpenRuleEntity(
                                    name = "${incoming.host} 链接",
                                    matchCategory = MatchCategory.URL_SCHEME.name,
                                    matchPattern = incoming.host,
                                    sourceAction = ruleSourceAction,
                                    overrideMimeType = effectiveOverrideMime,
                                    forwardActionMode = effectiveForwardMode.name,
                                    iconKey = "link"
                                )
                                else -> OpenRuleEntity(
                                    name = "${incoming.mimeType} 打开方式",
                                    matchCategory = MatchCategory.MIME_TYPE.name,
                                    matchPattern = incoming.mimeType,
                                    sourceAction = ruleSourceAction,
                                    overrideMimeType = effectiveOverrideMime,
                                    forwardActionMode = effectiveForwardMode.name,
                                    iconKey = "file"
                                )
                            }
                            ruleLabel = newRule.name
                            val newId = app.repository.createRule(newRule)
                            matchedRuleId = newId
                            newId
                        }

                        app.repository.addAppToRule(
                            ruleId = targetRuleId,
                            packageName = pkg,
                            activityName = act,
                            // Persist only choices the user made in the chooser; when nothing
                            // was selected the target keeps inheriting the rule defaults.
                            customOverrideMime = when (val mime = selectedOverrideMime) {
                                null -> ""
                                "" -> RuleTargetAppEntity.MIME_KEEP_ORIGINAL
                                else -> mime
                            },
                            customForwardMode = selectedForwardMode?.name.orEmpty()
                        )
                    }

                    onDispatchAndFinish(
                        pkg,
                        act,
                        label,
                        ruleLabel,
                        matchedRuleId,
                        effectiveOverrideMime,
                        effectiveForwardMode
                    )
                }
            }
        )
    }
}

@Composable
private fun ChooserAppRow(
    packageName: String,
    appLabel: String,
    subtitle: String,
    reason: String? = null,
    badgeText: String,
    highlighted: Boolean,
    appScanner: com.rt334.anyopen.engine.InstalledAppScanner,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconView(
                packageName = packageName,
                appLabel = appLabel,
                appScanner = appScanner,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    MonoBadge(
                        text = badgeText,
                        containerColor = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = subtitle,
                    style = MonoTagStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reason != null) {
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "使用 $appLabel 打开",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
