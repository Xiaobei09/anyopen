package com.rt334.anyopen.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.ui.components.AppIconView
import com.rt334.anyopen.ui.components.AppPickerBottomSheet
import com.rt334.anyopen.ui.components.MonoBadge
import com.rt334.anyopen.ui.components.RuleEditorSheet
import com.rt334.anyopen.ui.components.RuleIconBadge
import com.rt334.anyopen.ui.HistoryEntryActions
import com.rt334.anyopen.ui.RuleHistoryHits
import com.rt334.anyopen.ui.TargetRemovalPrompt
import com.rt334.anyopen.ui.theme.MonoTagStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuleDetailScreen(
    ruleWithTargets: RuleWithTargets?,
    allRules: List<RuleWithTargets>,
    installedApps: List<InstalledAppInfo>,
    history: List<OpenHistoryEntity>,
    appScanner: InstalledAppScanner,
    onBack: () -> Unit,
    onUpdateRule: (OpenRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onDuplicateRule: (Long) -> Unit,
    onAddApp: (packageName: String, activityName: String) -> Unit,
    onRemoveTarget: (Long) -> Unit,
    onToggleDefault: (targetId: Long, makeDefault: Boolean) -> Unit,
    onMoveTarget: (targetId: Long, offset: Int) -> Unit,
    onUpdateTargetOverride: (RuleTargetAppEntity, String, String) -> Unit,
    onCopyHistoryEntry: (OpenHistoryEntity) -> Unit,
    onReopenHistoryEntry: (OpenHistoryEntity) -> Unit,
    onTestRule: (OpenRuleEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var showRuleEditor by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showAllHits by rememberSaveable { mutableStateOf(false) }
    var pendingTargetRemovalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingTargetId by rememberSaveable { mutableStateOf<Long?>(null) }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }
    val allHits = remember(history, ruleWithTargets?.rule?.id, ruleWithTargets?.rule?.name) {
        ruleWithTargets?.let {
            RuleHistoryHits.allFor(it.rule.id, it.rule.name, history)
        }.orEmpty()
    }
    val recentHits = allHits.take(3)
    val historyTimeFormatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    if (ruleWithTargets == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("规则详情") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("未找到该打开方式规则", style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    val rule = ruleWithTargets.rule
    val targets = ruleWithTargets.sortedTargets
    val reorderableTargetIds = targets.filterNot { it.isDefault }.map { it.id }
    val pendingTargetRemoval = remember(targets, pendingTargetRemovalId) {
        pendingTargetRemovalId?.let { id -> targets.firstOrNull { it.id == id } }
    }
    val editingTarget = remember(targets, editingTargetId) {
        editingTargetId?.let { id -> targets.firstOrNull { it.id == id } }
    }

    // Target packages normally come from the shared installed-app scan; resolve any
    // leftovers off the main thread so composition never performs a PackageManager IPC.
    var fallbackAppLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(targets, appLabelMap) {
        val missing = targets
            .map { it.packageName }
            .distinct()
            .filter { it !in appLabelMap && it !in fallbackAppLabels }
        if (missing.isNotEmpty()) {
            fallbackAppLabels = fallbackAppLabels + withContext(Dispatchers.IO) {
                missing.associateWith { appScanner.getAppLabel(it) }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = rule.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("rule_detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showRuleEditor = true },
                        modifier = Modifier.testTag("rule_detail_edit_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "编辑规则")
                    }
                    IconButton(
                        onClick = { onDuplicateRule(rule.id) },
                        modifier = Modifier.testTag("rule_detail_duplicate_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "复制规则")
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("rule_detail_delete_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "删除规则")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rule configuration summary
            item(key = "rule_summary") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RuleIconBadge(iconKey = rule.iconKey, size = 48.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.categoryEnum().labelZh,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = rule.matchPattern,
                                    style = MonoTagStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MonoBadge(text = "来源: ${rule.sourceAction}")
                            MonoBadge(text = "转发: ${rule.forwardModeEnum().shortLabel}")
                            if (rule.overrideMimeType.isNotBlank()) {
                                MonoBadge(
                                    text = "伪装 MIME: ${rule.overrideMimeType}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = if (rule.enabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (rule.enabled) "规则已启用" else "规则已停用",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "停用后不再参与匹配，可随时恢复",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onUpdateRule(rule.copy(enabled = it)) },
                                modifier = Modifier.testTag("detail_rule_enabled_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "自动直达首选应用",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "命中此打开方式时自动跳过弹窗",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = rule.autoLaunch,
                                onCheckedChange = { onUpdateRule(rule.copy(autoLaunch = it)) },
                                modifier = Modifier.testTag("detail_auto_launch_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showAppPicker = true },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("detail_add_app_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("添加任意应用")
                            }
                            OutlinedButton(
                                onClick = { onTestRule(rule) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_test_rule_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("测试弹窗")
                            }
                        }
                    }
                }
            }

            item(key = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已添加的打开方式应用 (${targets.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "星标设为首选直达",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (targets.isEmpty()) {
                item(key = "empty_targets") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "尚未为此打开方式添加应用",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "点击上方「添加任意应用」，可将手机里任何应用（即使它原本不支持此格式）加入打开列表。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(targets, key = { it.id }) { target ->
                    val label = appLabelMap[target.packageName]
                        ?: fallbackAppLabels[target.packageName]
                        ?: target.packageName
                    val reorderIndex = reorderableTargetIds.indexOf(target.id)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (target.isDefault) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_app_card_${target.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconView(
                                packageName = target.packageName,
                                appLabel = label,
                                appScanner = appScanner,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (target.isDefault) {
                                        MonoBadge(
                                            text = "首选",
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = if (target.activityName.isNotBlank()) {
                                        "${target.packageName} · ${target.activityName.substringAfterLast('.')}"
                                    } else {
                                        target.packageName
                                    },
                                    style = MonoTagStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (target.customOverrideMime.isNotBlank() || target.customForwardMode.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (target.customOverrideMime.isNotBlank()) {
                                            val mimeLabel = if (
                                                target.customOverrideMime == RuleTargetAppEntity.MIME_KEEP_ORIGINAL
                                            ) {
                                                "原始类型"
                                            } else {
                                                target.customOverrideMime
                                            }
                                            MonoBadge(
                                                text = "MIME: $mimeLabel",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        if (target.customForwardMode.isNotBlank()) {
                                            val m = ForwardActionMode.entries.firstOrNull {
                                                it.name == target.customForwardMode
                                            }
                                            if (m != null) {
                                                MonoBadge(text = m.shortLabel)
                                            }
                                        }
                                    }
                                }
                            }

                            if (reorderIndex >= 0) {
                                Column {
                                    IconButton(
                                        onClick = { onMoveTarget(target.id, -1) },
                                        enabled = reorderIndex > 0,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("target_move_up_${target.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = "上移 $label",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveTarget(target.id, 1) },
                                        enabled = reorderIndex < reorderableTargetIds.lastIndex,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("target_move_down_${target.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "下移 $label",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onToggleDefault(target.id, !target.isDefault) }
                            ) {
                                Icon(
                                    imageVector = if (target.isDefault) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (target.isDefault) "取消首选" else "设为首选",
                                    tint = if (target.isDefault) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingTargetId = target.id }) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "单独配置转发参数",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { pendingTargetRemovalId = target.id }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "移除 $label",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
            if (recentHits.isNotEmpty()) {
                item(key = "recent_hits_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "最近命中",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (allHits.size > recentHits.size) {
                                    "共 ${allHits.size} 条 · 显示最近 ${recentHits.size} 条"
                                } else {
                                    "共 ${allHits.size} 条"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (allHits.size > recentHits.size) {
                            TextButton(
                                onClick = { showAllHits = true },
                                modifier = Modifier.testTag("rule_recent_hits_view_all")
                            ) {
                                Text("查看全部")
                            }
                        }
                    }
                }
                items(recentHits, key = { "recent_hit_${it.id}" }) { hit ->
                    HistoryHitRow(
                        hit = hit,
                        timeText = historyTimeFormatter.format(Date(hit.timestamp)),
                        tagPrefix = "rule_recent_hit",
                        onCopy = { onCopyHistoryEntry(hit) },
                        onReopen = { onReopenHistoryEntry(hit) }
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerBottomSheet(
            title = "添加应用到「${rule.name}」",
            subtitle = "可点选整个应用，或展开选择其内部指定 Activity 入口",
            installedApps = installedApps,
            alreadyAddedPackages = targets.map { it.packageName }.toSet(),
            appScanner = appScanner,
            onDismiss = { showAppPicker = false },
            onSelectApp = { pkg, act ->
                onAddApp(pkg, act)
                showAppPicker = false
            }
        )
    }

    if (showRuleEditor) {
        RuleEditorSheet(
            existingRule = rule,
            existingRules = allRules,
            existingTargetCount = targets.size,
            onDismiss = { showRuleEditor = false },
            onSave = { name, category, pattern, sourceAction, overrideMime, forwardMode, autoLaunch, iconKey ->
                onUpdateRule(
                    rule.copy(
                        name = name.trim(),
                        matchCategory = category.name,
                        matchPattern = pattern.trim(),
                        sourceAction = sourceAction,
                        overrideMimeType = overrideMime.trim(),
                        forwardActionMode = forwardMode.name,
                        autoLaunch = autoLaunch,
                        iconKey = iconKey
                    )
                )
                showRuleEditor = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除此打开方式规则？") },
            text = { Text("删除「${rule.name}」后，该规则及其已绑定的应用映射将被移除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteRule(rule.id)
                    }
                ) {
                    Text("确认删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    pendingTargetRemoval?.let { target ->
        val label = appLabelMap[target.packageName]
            ?: fallbackAppLabels[target.packageName]
            ?: target.packageName
        AlertDialog(
            onDismissRequest = { pendingTargetRemovalId = null },
            title = { Text("移除目标应用？") },
            text = { Text(TargetRemovalPrompt.message(label, target)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingTargetRemovalId = null
                        onRemoveTarget(target.id)
                    },
                    modifier = Modifier.testTag("confirm_remove_target")
                ) {
                    Text("移除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingTargetRemovalId = null },
                    modifier = Modifier.testTag("cancel_remove_target")
                ) {
                    Text("取消")
                }
            }
        )
    }

    editingTarget?.let { target ->
        TargetOverrideSheet(
            target = target,
            appLabel = appLabelMap[target.packageName]
                ?: fallbackAppLabels[target.packageName]
                ?: target.packageName,
            onDismiss = { editingTargetId = null },
            onSave = { mime, mode ->
                onUpdateTargetOverride(target, mime, mode)
                editingTargetId = null
            }
        )
    }

    if (showAllHits) {
        ModalBottomSheet(onDismissRequest = { showAllHits = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "全部命中记录（${allHits.size}）",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "「${rule.name}」最近成功打开的记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allHits, key = { it.id }) { hit ->
                        HistoryHitRow(
                            hit = hit,
                            timeText = historyTimeFormatter.format(Date(hit.timestamp)),
                            tagPrefix = "rule_all_hit",
                            onCopy = { onCopyHistoryEntry(hit) },
                            onReopen = { onReopenHistoryEntry(hit) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun HistoryHitRow(
    hit: OpenHistoryEntity,
    timeText: String,
    tagPrefix: String,
    onCopy: () -> Unit,
    onReopen: () -> Unit
) {
    val copyableUri = remember(hit.uriString, hit.sourceAction) {
        HistoryEntryActions.copyText(hit)
    }
    val reopenableUri = remember(hit.uriString, hit.sourceAction) {
        HistoryEntryActions.reopenUri(hit)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_${hit.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hit.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "已交由 ${hit.targetAppName} 打开",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = timeText,
                style = MonoTagStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (copyableUri != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("${tagPrefix}_copy_${hit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "复制原始 URI",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (reopenableUri != null) {
                IconButton(
                    onClick = onReopen,
                    modifier = Modifier.testTag("${tagPrefix}_reopen_${hit.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "再次选择应用打开",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TargetOverrideSheet(
    target: RuleTargetAppEntity,
    appLabel: String,
    onDismiss: () -> Unit,
    onSave: (overrideMime: String, forwardMode: String) -> Unit
) {
    val storedMime = target.customOverrideMime
    var keepOriginalMime by rememberSaveable(target.id) {
        mutableStateOf(storedMime == RuleTargetAppEntity.MIME_KEEP_ORIGINAL)
    }
    var mime by rememberSaveable(target.id) {
        mutableStateOf(if (storedMime == RuleTargetAppEntity.MIME_KEEP_ORIGINAL) "" else storedMime)
    }
    var mode by rememberSaveable(target.id) { mutableStateOf(target.customForwardMode) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "为「$appLabel」单独设置打开参数",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "若某应用不识别当前文件后缀，可单独伪装成 text/plain、video/* 或改用 SEND 分享模式传入。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(text = "专属 MIME", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !keepOriginalMime && mime.isBlank(),
                    onClick = {
                        keepOriginalMime = false
                        mime = ""
                    },
                    label = { Text("继承规则") }
                )
                FilterChip(
                    selected = keepOriginalMime,
                    onClick = {
                        keepOriginalMime = true
                        mime = ""
                    },
                    label = { Text("保持原类型") }
                )
            }

            OutlinedTextField(
                value = mime,
                onValueChange = {
                    mime = it
                    if (it.isNotBlank()) keepOriginalMime = false
                },
                label = {
                    Text(
                        if (keepOriginalMime) {
                            "当前：保持原始 MIME"
                        } else {
                            "专属 MIME 伪装（留空继承规则）"
                        }
                    )
                },
                placeholder = { Text("例如 text/plain、image/*、*/*") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Text(text = "专属转发动作", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = mode.isBlank(),
                    onClick = { mode = "" },
                    label = { Text("继承规则") }
                )
                ForwardActionMode.entries.forEach { entry ->
                    FilterChip(
                        selected = mode == entry.name,
                        onClick = { mode = entry.name },
                        label = { Text(entry.labelZh) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("取消")
                }
                Button(
                    onClick = {
                        onSave(
                            if (keepOriginalMime) {
                                RuleTargetAppEntity.MIME_KEEP_ORIGINAL
                            } else {
                                mime
                            },
                            mode
                        )
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                ) {
                    Text("保存参数")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
