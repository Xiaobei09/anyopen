package com.rt334.anyopen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.ui.AppLibrarySummary
import com.rt334.anyopen.ui.RuleAssignmentFilter
import com.rt334.anyopen.ui.components.AppIconView
import com.rt334.anyopen.ui.components.MonoBadge
import com.rt334.anyopen.ui.components.RuleIconBadge
import com.rt334.anyopen.ui.theme.MonoTagStyle

private enum class AppLibraryFilter(val label: String) {
    ALL("全部应用"),
    USER("用户安装"),
    SYSTEM("系统应用"),
    ASSIGNED("已绑定打开方式")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsLibraryScreen(
    installedApps: List<InstalledAppInfo>,
    isScanning: Boolean,
    scanFailed: Boolean,
    rules: List<RuleWithTargets>,
    appScanner: InstalledAppScanner,
    onRefreshApps: () -> Unit,
    onToggleAppInRule: (ruleId: Long, packageName: String, currentlyIncluded: Boolean) -> Unit,
    onCreateRuleForApp: (InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(AppLibraryFilter.ALL) }
    var selectedAppPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedAppForAssignment = remember(installedApps, selectedAppPackage) {
        selectedAppPackage?.let { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
    }

    val packageRuleCount = remember(rules) {
        val counts = mutableMapOf<String, Int>()
        rules.forEach { rwt ->
            rwt.targets.map { it.packageName }.distinct().forEach { pkg ->
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
        }
        counts
    }

    val filteredApps = remember(installedApps, searchQuery, filter, packageRuleCount) {
        val q = searchQuery.trim().lowercase()
        installedApps.filter { app ->
            val matchesFilter = when (filter) {
                AppLibraryFilter.ALL -> true
                AppLibraryFilter.USER -> !app.isSystemApp
                AppLibraryFilter.SYSTEM -> app.isSystemApp
                AppLibraryFilter.ASSIGNED -> (packageRuleCount[app.packageName] ?: 0) > 0
            }
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("apps_library_search_input"),
                placeholder = { Text("搜索应用，将其加入任意打开方式...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("apps_library_search_clear")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("refresh_apps_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "重新扫描应用")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppLibraryFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                    modifier = Modifier.testTag("apps_filter_${f.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (scanFailed && !isScanning) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_scan_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (installedApps.isEmpty()) {
                            "应用扫描失败，列表可能为空。"
                        } else {
                            "应用扫描失败，当前列表可能不是最新。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRefreshApps) {
                        Text("重试")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (installedApps.isNotEmpty()) {
            Text(
                text = AppLibrarySummary.describe(
                    totalCount = installedApps.size,
                    visibleCount = filteredApps.size,
                    assignedCount = filteredApps.count { (packageRuleCount[it.packageName] ?: 0) > 0 }
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("apps_library_summary")
            )
        }

        if (isScanning && installedApps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("正在扫描本机应用...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = AppLibrarySummary.emptyMessage(
                            query = searchQuery,
                            filterLabel = filter.takeIf { it != AppLibraryFilter.ALL }?.label
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (searchQuery.isNotBlank()) {
                            TextButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("apps_library_clear_query")
                            ) {
                                Text("清空搜索")
                            }
                        }
                        if (filter != AppLibraryFilter.ALL) {
                            TextButton(
                                onClick = { filter = AppLibraryFilter.ALL },
                                modifier = Modifier.testTag("apps_library_reset_filter")
                            ) {
                                Text("查看全部应用")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val assignedCount = packageRuleCount[app.packageName] ?: 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (assignedCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedAppPackage = app.packageName }
                            .testTag("app_library_item_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconView(
                                packageName = app.packageName,
                                appLabel = app.label,
                                appScanner = appScanner,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MonoTagStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (assignedCount > 0) {
                                        MonoBadge(
                                            text = "已加入 $assignedCount 个打开方式",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    } else {
                                        MonoBadge(text = "点击配置打开方式")
                                    }
                                    if (app.exportedActivities.size > 1) {
                                        MonoBadge(text = "${app.exportedActivities.size} 入口")
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "为 ${app.label} 配置打开方式",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAppForAssignment?.let { app ->
        var assignmentQuery by rememberSaveable(app.packageName) { mutableStateOf("") }
        var onlyAssigned by rememberSaveable(app.packageName) { mutableStateOf(false) }
        val assignmentRules = remember(rules, app.packageName, assignmentQuery, onlyAssigned) {
            RuleAssignmentFilter.filter(
                rules = rules,
                appPackage = app.packageName,
                query = assignmentQuery,
                onlyAssigned = onlyAssigned
            )
        }
        val assignedRuleCount = remember(rules, app.packageName) {
            RuleAssignmentFilter.assignedCount(rules, app.packageName)
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedAppPackage = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(
                        packageName = app.packageName,
                        appLabel = app.label,
                        appScanner = appScanner,
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "将「${app.label}」添加到打开方式",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "勾选任意文件格式、链接或分享类型即可绑定；停用规则需先启用",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "已加入 $assignedRuleCount 个打开方式 · 显示 ${assignmentRules.size} / ${rules.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("assignment_rule_summary")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = assignmentQuery,
                    onValueChange = { assignmentQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assignment_rule_search_input"),
                    placeholder = { Text("搜索打开方式、匹配内容或分类") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (assignmentQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { assignmentQuery = "" },
                                modifier = Modifier.testTag("assignment_rule_search_clear")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = onlyAssigned,
                        onClick = { onlyAssigned = !onlyAssigned },
                        label = { Text("只看已加入") },
                        modifier = Modifier.testTag("assignment_only_assigned")
                    )
                    if (assignmentQuery.isNotBlank() || onlyAssigned) {
                        TextButton(
                            onClick = {
                                assignmentQuery = ""
                                onlyAssigned = false
                            },
                            modifier = Modifier.testTag("assignment_reset_filters")
                        ) {
                            Text("重置筛选")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (assignmentRules.isEmpty()) {
                        item(key = "assignment_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "没有匹配的打开方式",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (onlyAssigned) {
                                        "该应用还未加入匹配的规则，关闭「只看已加入」查看全部。"
                                    } else {
                                        "换个关键词，或清空搜索查看全部规则。"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(assignmentRules, key = { it.rule.id }) { rwt ->
                            val isIncluded = rwt.targets.any { it.packageName == app.packageName }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isIncluded) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isIncluded) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onToggleAppInRule(rwt.rule.id, app.packageName, isIncluded)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RuleIconBadge(iconKey = rwt.rule.iconKey, size = 36.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = rwt.rule.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (!rwt.rule.enabled) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Text(
                                                        text = "已停用",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(
                                                            horizontal = 6.dp,
                                                            vertical = 2.dp
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = rwt.rule.matchPattern,
                                            style = MonoTagStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Checkbox(
                                        checked = isIncluded,
                                        onCheckedChange = {
                                            onToggleAppInRule(rwt.rule.id, app.packageName, isIncluded)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val targetApp = app
                        selectedAppPackage = null
                        onCreateRuleForApp(targetApp)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("为「${app.label}」新建专属打开方式")
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
