package com.rt334.anyopen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rt334.anyopen.R
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.AutoLaunchPolicy
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.RulePatternValidation
import com.rt334.anyopen.engine.SystemEntryAlias
import com.rt334.anyopen.ui.RuleQueryFilter
import com.rt334.anyopen.ui.RuleSort
import com.rt334.anyopen.ui.RuleSorting
import com.rt334.anyopen.ui.RuleUsageLabel
import com.rt334.anyopen.ui.RuleVisibilityFilter
import com.rt334.anyopen.ui.components.AppIconView
import com.rt334.anyopen.ui.components.MonoBadge
import com.rt334.anyopen.ui.components.RuleIconBadge
import com.rt334.anyopen.ui.theme.MonoTagStyle
import kotlinx.coroutines.delay

private enum class RouteFilter(val label: String) {
    ALL("全部"),
    CONFIGURED("已绑定应用"),
    EXTENSION("扩展名"),
    MIME("MIME 类型"),
    LINK("网页协议"),
    SHARE("系统分享")
}

@Composable
fun RoutesScreen(
    rules: List<RuleWithTargets>,
    installedApps: List<InstalledAppInfo>,
    aliasStates: Map<SystemEntryAlias, Boolean>,
    appScanner: InstalledAppScanner,
    recentRuleUsage: Map<Long, Long> = emptyMap(),
    onOpenRuleDetail: (Long) -> Unit,
    onQuickAddAppToRule: (RuleWithTargets) -> Unit,
    onToggleRuleEnabled: (RuleWithTargets, Boolean) -> Unit,
    onCreateNewRule: () -> Unit,
    onPickFileToTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(RouteFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var onlyDisabled by rememberSaveable { mutableStateOf(false) }
    var onlyUnbound by rememberSaveable { mutableStateOf(false) }
    var sortOrder by rememberSaveable { mutableStateOf(RuleSort.DEFAULT) }
    var sortMenuOpen by rememberSaveable { mutableStateOf(false) }
    var usageClock by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            usageClock = System.currentTimeMillis()
        }
    }

    val hasDisabledRules = remember(rules) { rules.any { !it.rule.enabled } }
    val hasUnboundRules = remember(rules) { rules.any { it.targets.isEmpty() } }

    val appLabelMap = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    val filteredRules = remember(
        rules,
        selectedFilter,
        searchQuery,
        onlyDisabled,
        onlyUnbound,
        sortOrder,
        appLabelMap,
        recentRuleUsage
    ) {
        val byCategory = when (selectedFilter) {
            RouteFilter.ALL -> rules
            RouteFilter.CONFIGURED -> rules.filter { it.targets.isNotEmpty() }
            RouteFilter.EXTENSION -> rules.filter { it.rule.categoryEnum() == MatchCategory.EXTENSION }
            RouteFilter.MIME -> rules.filter { it.rule.categoryEnum() == MatchCategory.MIME_TYPE }
            RouteFilter.LINK -> rules.filter { it.rule.categoryEnum() == MatchCategory.URL_SCHEME }
            RouteFilter.SHARE -> rules.filter { it.rule.categoryEnum() == MatchCategory.SHARE_ACTION }
        }
        val byQuery = RuleQueryFilter.filter(byCategory, searchQuery, appLabelMap)
        val byEnabled = RuleVisibilityFilter.filter(byQuery, onlyDisabled)
        RuleSorting.sort(
            RuleVisibilityFilter.filterUnbound(byEnabled, onlyUnbound),
            sortOrder,
            lastUsed = recentRuleUsage
        )
    }

    val enabledAliasCount = aliasStates.values.count { it }
    val totalLinkedApps = rules.sumOf { it.targets.size }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Dashboard Card
        item(key = "hero_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF111624))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_router_hero_1796875305900),
                    contentDescription = "任意打开路由引擎背景",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    alpha = 0.55f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xCC0D1321),
                                    Color(0xE80D1321)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF10B981).copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "系统接管 $enabledAliasCount/4 运行中",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${installedApps.size} 个本机应用",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "让任何应用，接管任何打开方式",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (totalLinkedApps == 0) {
                            "点击下方任意文件类型或新建规则，自由添加本机应用并支持 MIME 强转。"
                        } else {
                            "已为 ${rules.count { it.targets.isNotEmpty() }} 类打开方式绑定 $totalLinkedApps 个自定义应用入口。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateNewRule,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_new_rule_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("新建打开方式")
                        }
                        OutlinedButton(
                            onClick = onPickFileToTest,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_test_file_button")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("选文件测试")
                        }
                    }
                }
            }
        }

        // Filter Chips Row
        item(key = "filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RouteFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("route_filter_${filter.name.lowercase()}")
                    )
                }
                // Keep the chip while the filter is on: re-enabling the last
                // disabled rule must not leave an invisible, stuck filter.
                if (hasDisabledRules || onlyDisabled) {
                    FilterChip(
                        selected = onlyDisabled,
                        onClick = { onlyDisabled = !onlyDisabled },
                        label = { Text("只看已停用") },
                        modifier = Modifier.testTag("route_filter_disabled")
                    )
                }
                // Same rule as above: binding the last app must not hide an
                // active filter.
                if (hasUnboundRules || onlyUnbound) {
                    FilterChip(
                        selected = onlyUnbound,
                        onClick = { onlyUnbound = !onlyUnbound },
                        label = { Text("未绑定应用") },
                        modifier = Modifier.testTag("route_filter_unbound")
                    )
                }
            }
        }

        // Search Field
        item(key = "search_field") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("route_search_field"),
                placeholder = { Text("搜索规则、匹配内容或应用") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("route_search_clear")
                        ) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Sort Control
        item(key = "sort_control") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filteredRules.isEmpty()) "暂无规则" else "${filteredRules.size} 条规则",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    TextButton(
                        onClick = { sortMenuOpen = true },
                        modifier = Modifier.testTag("route_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("排序：${sortOrder.label}")
                    }
                    DropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false }
                    ) {
                        RuleSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortOrder = option
                                    sortMenuOpen = false
                                },
                                modifier = Modifier.testTag("route_sort_${option.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (filteredRules.isEmpty()) {
            item(key = "empty_routes") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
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
                            text = when {
                                searchQuery.isNotBlank() -> "没有匹配「${searchQuery.trim()}」的规则"
                                onlyUnbound && onlyDisabled -> "当前筛选下没有既停用又未绑定的规则"
                                onlyUnbound -> "当前筛选下没有未绑定应用的规则"
                                onlyDisabled -> "当前筛选下没有已停用的规则"
                                else -> "当前筛选下暂无打开方式规则"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "换个关键词，或清空搜索查看全部规则。"
                                onlyUnbound && onlyDisabled -> "停用且未绑定应用的规则会出现在这里。"
                                onlyUnbound -> "所有规则都已绑定应用，或换个筛选看看。"
                                onlyDisabled -> "在规则列表或详情中停用规则后，可在这里快速找到它们。"
                                else -> "你可以切换到「全部」为预设分类绑定应用，或新建专属规则。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (sortOrder == RuleSort.CATEGORY) {
            RuleSorting.groupByCategory(filteredRules).forEach { group ->
                item(key = "category_header_${group.category.name}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = group.category.labelZh,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${group.rules.size} 条",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(group.rules, key = { it.rule.id }) { item ->
                    RouteRuleCard(
                        ruleWithTargets = item,
                        appLabelMap = appLabelMap,
                        appScanner = appScanner,
                        lastUsedAt = recentRuleUsage[item.rule.id],
                        now = usageClock,
                        onClick = { onOpenRuleDetail(item.rule.id) },
                        onQuickAddApp = { onQuickAddAppToRule(item) },
                        onToggleEnabled = { enabled -> onToggleRuleEnabled(item, enabled) }
                    )
                }
            }
        } else {
            items(filteredRules, key = { it.rule.id }) { item ->
                RouteRuleCard(
                    ruleWithTargets = item,
                    appLabelMap = appLabelMap,
                    appScanner = appScanner,
                    lastUsedAt = recentRuleUsage[item.rule.id],
                    now = usageClock,
                    onClick = { onOpenRuleDetail(item.rule.id) },
                    onQuickAddApp = { onQuickAddAppToRule(item) },
                    onToggleEnabled = { enabled -> onToggleRuleEnabled(item, enabled) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun RouteRuleCard(
    ruleWithTargets: RuleWithTargets,
    appLabelMap: Map<String, String>,
    appScanner: InstalledAppScanner,
    lastUsedAt: Long?,
    now: Long,
    onClick: () -> Unit,
    onQuickAddApp: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val rule = ruleWithTargets.rule
    val targets = ruleWithTargets.sortedTargets
    val patternWarning = RulePatternValidation.isPatternUnmatchable(
        rule.categoryEnum(),
        rule.matchPattern
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("rule_card_${rule.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RuleIconBadge(iconKey = rule.iconKey, size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rule.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!rule.enabled) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "已停用",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (rule.autoLaunch && targets.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = "自动直达",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "直达",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        if (AutoLaunchPolicy.isWaitingForTarget(rule.autoLaunch, targets.size)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.testTag("rule_auto_launch_pending_${rule.id}")
                            ) {
                                Text(
                                    text = "直达待绑定",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoBadge(
                            text = rule.matchPattern.take(28).let {
                                if (rule.matchPattern.length > 28) "$it…" else it
                            }
                        )
                        if (rule.overrideMimeType.isNotBlank()) {
                            MonoBadge(
                                text = "→ ${rule.overrideMimeType}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (patternWarning) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.testTag("rule_pattern_warning_${rule.id}")
                        ) {
                            Text(
                                text = "匹配模式可能无效",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (lastUsedAt != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "最近使用 · ${RuleUsageLabel.relative(lastUsedAt, now)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("rule_last_used_${rule.id}")
                        )
                    }
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier
                        .semantics {
                            contentDescription =
                                if (rule.enabled) "停用「${rule.name}」" else "启用「${rule.name}」"
                        }
                        .testTag("rule_enabled_switch_${rule.id}")
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "进入规则详情",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (targets.isEmpty()) {
                    Text(
                        text = "尚未添加自定义应用 · 点右侧快速添加",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        targets.take(5).forEach { target ->
                            val label = appLabelMap[target.packageName] ?: target.packageName
                            AppIconView(
                                packageName = target.packageName,
                                appLabel = label,
                                appScanner = appScanner,
                                size = 30.dp
                            )
                        }
                        if (targets.size > 5) {
                            Text(
                                text = "+${targets.size - 5}",
                                style = MonoTagStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${targets.size} 个应用",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onQuickAddApp)
                        .testTag("quick_add_app_rule_${rule.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "添加应用到此规则",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "添加应用",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
