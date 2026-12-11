package com.rt334.anyopen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rt334.anyopen.BuildConfig
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.SystemEntryAlias
import com.rt334.anyopen.ui.HistoryClearPrompt
import com.rt334.anyopen.ui.HistoryDateFilter
import com.rt334.anyopen.ui.HistoryDateFiltering
import com.rt334.anyopen.ui.HistoryDateGrouping
import com.rt334.anyopen.ui.HistoryEntryActions
import com.rt334.anyopen.ui.HistoryFoldState
import com.rt334.anyopen.ui.HistoryQueryFilter
import com.rt334.anyopen.ui.HistoryRuleDraftBuilder
import com.rt334.anyopen.ui.HistoryRuleResolver
import com.rt334.anyopen.ui.components.AppIconView
import com.rt334.anyopen.ui.components.MonoBadge
import com.rt334.anyopen.ui.theme.MonoTagStyle
import com.rt334.anyopen.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemAndHistoryScreen(
    aliasStates: Map<SystemEntryAlias, Boolean>,
    history: List<OpenHistoryEntity>,
    appScanner: InstalledAppScanner,
    resolveRuleId: (OpenHistoryEntity) -> Long?,
    ruleNamesById: Map<Long, String> = emptyMap(),
    onToggleAlias: (SystemEntryAlias, Boolean) -> Unit,
    onPickFileToTest: () -> Unit,
    onTestUrl: (String) -> Unit,
    onTestShareText: (String) -> Unit,
    onCopyHistoryEntry: (OpenHistoryEntity) -> Unit,
    onReopenHistoryEntry: (OpenHistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onDeleteHistoryEntry: (OpenHistoryEntity) -> Unit,
    onDeleteHistoryEntries: (List<Long>) -> Unit,
    onCreateRuleFromHistory: (OpenHistoryEntity) -> Unit,
    onOpenRuleById: (Long) -> Unit,
    onExportRules: () -> Unit,
    onImportRules: () -> Unit,
    onRestorePresets: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var testUrl by rememberSaveable { mutableStateOf("https://github.com") }
    var testShareText by rememberSaveable { mutableStateOf("测试通过任意打开转发文本内容") }
    var showRestorePresetsConfirm by rememberSaveable { mutableStateOf(false) }
    var showClearHistoryConfirm by rememberSaveable { mutableStateOf(false) }
    var historyDetailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyQuery by rememberSaveable { mutableStateOf("") }
    var historyDateFilter by rememberSaveable { mutableStateOf(HistoryDateFilter.ALL) }
    val historyDetail = remember(history, historyDetailId) {
        historyDetailId?.let { id -> history.firstOrNull { it.id == id } }
    }
    var historyClock by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            historyClock = System.currentTimeMillis()
        }
    }
    val timeFormatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val dateFilteredHistory = remember(history, historyDateFilter, historyClock) {
        HistoryDateFiltering.filter(history, historyDateFilter, historyClock)
    }
    val filteredHistory = remember(dateFilteredHistory, historyQuery, ruleNamesById) {
        HistoryQueryFilter.filter(dateFilteredHistory, historyQuery, ruleNamesById)
    }
    val groupedHistory = remember(filteredHistory, historyClock) {
        HistoryDateGrouping.group(filteredHistory, historyClock)
    }
    var collapsedDays by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val isSearchingHistory = historyQuery.isNotBlank()
    val isFilteringHistory = isSearchingHistory || historyDateFilter != HistoryDateFilter.ALL

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_history_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // How-to Banner
        item(key = "guide_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "如何将任意应用加入系统「打开方式」",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "1. 保持下方需要的系统入口开启；\n2. 在文件管理器、微信或浏览器中点击文件/链接时选择「任意打开」；\n3. 即可从你自定义的应用列表中自由打开，甚至强行用任意 App 打开未知后缀。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // System Entry Point Switches
        item(key = "alias_header") {
            Text(
                text = "系统打开方式接管入口",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(SystemEntryAlias.entries, key = { it.name }) { alias ->
            val enabled = aliasStates[alias] ?: alias.defaultEnabled
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = alias.titleZh,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        MonoBadge(
                            text = alias.badge,
                            containerColor = if (enabled) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (enabled) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = alias.subtitleZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggleAlias(alias, it) },
                        modifier = Modifier.testTag("alias_switch_${alias.name.lowercase()}")
                    )
                }
            }
        }

        // Interactive Playground / Tester
        item(key = "tester_section") {
            Surface(
                shape = RoundedCornerShape(18.dp),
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
                    Text(
                        text = "实时打开方式测试台",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Button(
                        onClick = onPickFileToTest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tester_pick_file_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("选择任意本地文件测试打开方式")
                    }

                    OutlinedTextField(
                        value = testUrl,
                        onValueChange = { testUrl = it },
                        label = { Text("测试网址 / 协议") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { if (testUrl.isNotBlank()) onTestUrl(testUrl.trim()) },
                                modifier = Modifier.testTag("tester_launch_url_button")
                            ) {
                                Icon(Icons.Filled.Language, contentDescription = "测试链接")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tester_url_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = testShareText,
                        onValueChange = { testShareText = it },
                        label = { Text("测试系统分享文本") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (testShareText.isNotBlank()) onTestShareText(testShareText)
                                },
                                modifier = Modifier.testTag("tester_launch_share_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "测试分享")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tester_share_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        // Rules backup / restore
        item(key = "backup_section") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "规则备份与迁移",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "导出包含全部打开方式、目标应用配置与接管入口开关的 JSON；导入会作为自定义规则追加，完全相同的规则自动跳过，并恢复备份中的接管入口开关，不会覆盖现有规则。删除过内置预设时，可在下方一键补回。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportRules,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("export_rules_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("导出备份")
                        }
                        OutlinedButton(
                            onClick = onImportRules,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("import_rules_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("导入备份")
                        }
                    }
                    TextButton(
                        onClick = { showRestorePresetsConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_presets_button")
                    ) {
                        Text("恢复被删除的内置预设")
                    }
                }
            }
        }

        // Appearance mode
        item(key = "appearance_section") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "外观",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "「跟随系统」会随手机的深色模式自动切换；选择浅色或深色后保持固定，重启应用仍然生效。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Open History Header
        item(key = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isFilteringHistory) {
                            "最近转发记录 (${filteredHistory.size}/${history.size})"
                        } else {
                            "最近转发记录 (${history.size})"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearHistoryConfirm = true },
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("清空")
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item(key = "history_search") {
                OutlinedTextField(
                    value = historyQuery,
                    onValueChange = { historyQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    singleLine = true,
                    placeholder = { Text("搜索名称、URI、应用或规则") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (historyQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { historyQuery = "" },
                                modifier = Modifier.testTag("history_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "清空搜索"
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item(key = "history_date_filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryDateFilter.entries.forEach { option ->
                        FilterChip(
                            selected = historyDateFilter == option,
                            onClick = { historyDateFilter = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("history_date_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "暂无转发记录。点击上方测试台或从外部应用通过「任意打开」转发文件后，将在此记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else if (filteredHistory.isEmpty()) {
            item(key = "empty_history_filter") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = HistoryDateFiltering.emptyMessage(historyDateFilter, historyQuery),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                historyQuery = ""
                                historyDateFilter = HistoryDateFilter.ALL
                            },
                            modifier = Modifier.testTag("history_reset_filter")
                        ) {
                            Text("清空筛选")
                        }
                    }
                }
            }
        } else {
            item(key = "history_fold_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp)
                        .testTag("history_fold_summary"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isSearchingHistory -> "搜索命中 ${filteredHistory.size} 条 · 分组已临时展开"
                            historyDateFilter != HistoryDateFilter.ALL ->
                                "${historyDateFilter.label} · 筛选后 ${filteredHistory.size} 条 · 分组已临时展开"
                            else -> "共 ${groupedHistory.size} 天记录"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isFilteringHistory && groupedHistory.size > 1) {
                        TextButton(
                            onClick = {
                                collapsedDays = HistoryFoldState.bulkToggle(
                                    groups = groupedHistory,
                                    collapsedDays = collapsedDays
                                )
                            },
                            modifier = Modifier.testTag("history_fold_all_button")
                        ) {
                            Text(
                                if (
                                    HistoryFoldState.allCollapsed(groupedHistory, collapsedDays)
                                ) {
                                    "全部展开"
                                } else {
                                    "全部折叠"
                                }
                            )
                        }
                    }
                }
            }
            groupedHistory.forEachIndexed { groupIndex, group ->
                val collapsed = HistoryFoldState.isCollapsed(
                    collapsedDays = collapsedDays,
                    dayKey = group.dayKey,
                    isFiltering = isFilteringHistory
                )
                item(key = "history_day_$groupIndex") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isFilteringHistory) {
                                collapsedDays = HistoryFoldState.toggle(collapsedDays, group.dayKey)
                            }
                            .padding(start = 4.dp, top = 2.dp, end = 4.dp)
                            .testTag("history_day_toggle_$groupIndex"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = HistoryDateGrouping.headerLabel(group),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isFilteringHistory) {
                            Icon(
                                imageVector = if (collapsed) {
                                    Icons.Filled.ExpandMore
                                } else {
                                    Icons.Filled.ExpandLess
                                },
                                contentDescription = if (collapsed) {
                                    "展开 ${group.label}"
                                } else {
                                    "折叠 ${group.label}"
                                },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (!collapsed) {
                    items(group.entries, key = { it.id }) { entry ->
                val copyableUri = remember(entry.uriString, entry.sourceAction) {
                    HistoryEntryActions.copyText(entry)
                }
                val reopenableUri = remember(entry.uriString, entry.sourceAction) {
                    HistoryEntryActions.reopenUri(entry)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { historyDetailId = entry.id }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconView(
                            packageName = entry.targetPackageName,
                            appLabel = entry.targetAppName,
                            appScanner = appScanner,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "已交由 ${entry.targetAppName} 打开 · " +
                                    HistoryRuleResolver.displayName(entry, ruleNamesById),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MonoBadge(text = entry.sourceAction)
                                MonoBadge(text = entry.overrideMimeUsed.ifBlank { entry.mimeType })
                                Text(
                                    text = timeFormatter.format(Date(entry.timestamp)),
                                    style = MonoTagStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (copyableUri != null) {
                            IconButton(
                                onClick = { onCopyHistoryEntry(entry) },
                                modifier = Modifier.testTag("history_copy_${entry.id}")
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
                                onClick = { onReopenHistoryEntry(entry) },
                                modifier = Modifier.testTag("history_reopen_${entry.id}")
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
                }
            }
        }

        item(key = "version_footer") {
            Text(
                text = "任意打开 v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("app_version_footer")
            )
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("清空历史记录") },
            text = {
                Text(
                    HistoryClearPrompt.summary(
                        totalCount = history.size,
                        filteredCount = filteredHistory.size,
                        hasFilter = isFilteringHistory
                    )
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (
                        HistoryClearPrompt.canDeleteFiltered(
                            totalCount = history.size,
                            filteredCount = filteredHistory.size,
                            hasFilter = isFilteringHistory
                        )
                    ) {
                        TextButton(
                            onClick = {
                                showClearHistoryConfirm = false
                                val ids = filteredHistory.map { it.id }
                                historyQuery = ""
                                historyDateFilter = HistoryDateFilter.ALL
                                onDeleteHistoryEntries(ids)
                            },
                            modifier = Modifier.testTag("confirm_delete_filtered_history_button")
                        ) {
                            Text(HistoryClearPrompt.deleteFilteredLabel(filteredHistory.size))
                        }
                    }
                    TextButton(
                        onClick = {
                            showClearHistoryConfirm = false
                            historyQuery = ""
                            historyDateFilter = HistoryDateFilter.ALL
                            onClearHistory()
                        },
                        modifier = Modifier.testTag("confirm_clear_history_button")
                    ) {
                        Text("全部清空")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearHistoryConfirm = false },
                    modifier = Modifier.testTag("cancel_clear_history_button")
                ) {
                    Text("取消")
                }
            }
        )
    }

    if (showRestorePresetsConfirm) {
        AlertDialog(
            onDismissRequest = { showRestorePresetsConfirm = false },
            title = { Text("恢复内置预设") },
            text = {
                Text(
                    "将补回被删除的内置预设规则。现有规则、已绑定应用与停用状态都不会被覆盖。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestorePresetsConfirm = false
                        onRestorePresets()
                    },
                    modifier = Modifier.testTag("confirm_restore_presets_button")
                ) {
                    Text("恢复")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestorePresetsConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    historyDetail?.let { entry ->
        AlertDialog(
            onDismissRequest = { historyDetailId = null },
            title = {
                Text(
                    text = entry.displayName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = entry.uriString,
                            style = MonoTagStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "来源动作：${entry.sourceAction} · ${timeFormatter.format(Date(entry.timestamp))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "MIME：${entry.overrideMimeUsed.ifBlank { entry.mimeType }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "目标应用：${entry.targetAppName}（${entry.targetPackageName}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "命中规则：${HistoryRuleResolver.displayName(entry, ruleNamesById)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val draft = HistoryRuleDraftBuilder.from(entry)
                    val matchedRuleId = resolveRuleId(entry)
                    if (draft != null || matchedRuleId != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (matchedRuleId != null) {
                                OutlinedButton(
                                    onClick = {
                                        historyDetailId = null
                                        onOpenRuleById(matchedRuleId)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_open_rule")
                                ) {
                                    Text("查看命中规则")
                                }
                            }
                            if (draft != null) {
                                OutlinedButton(
                                    onClick = {
                                        historyDetailId = null
                                        onCreateRuleFromHistory(entry)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_create_rule")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("以此记录新建规则")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        historyDetailId = null
                        onDeleteHistoryEntry(entry)
                    },
                    modifier = Modifier.testTag("history_delete_confirm")
                ) {
                    Text("删除记录", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { historyDetailId = null }) {
                    Text("关闭")
                }
            }
        )
    }
}
