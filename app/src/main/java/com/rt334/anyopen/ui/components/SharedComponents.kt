package com.rt334.anyopen.ui.components

import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.AutoLaunchPolicy
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.RuleConflictDetector
import com.rt334.anyopen.engine.RulePatternPresets
import com.rt334.anyopen.engine.RulePatternValidation
import com.rt334.anyopen.ui.RuleSourceAction
import com.rt334.anyopen.ui.theme.MonoTagStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIconView(
    packageName: String,
    appLabel: String,
    appScanner: InstalledAppScanner,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
        value = withContext(Dispatchers.IO) {
            renderAppIcon(appScanner.getAppIcon(packageName), sizePx = 128)
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = "$appLabel 图标",
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appLabel.take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private const val ADAPTIVE_ICON_VIEWPORT_DP = 108f
private const val ADAPTIVE_ICON_VISIBLE_DP = 72f

private fun renderAppIcon(drawable: Drawable?, sizePx: Int): ImageBitmap? {
    drawable ?: return null
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            val bitmap = createBitmap(sizePx, sizePx)
            val canvas = Canvas(bitmap)
            // Launchers show only the central 72dp of the 108dp adaptive layer; drawing the
            // whole layer makes the same icon look smaller inside the app than on the desktop.
            val scale = sizePx / ADAPTIVE_ICON_VISIBLE_DP
            val inset = (ADAPTIVE_ICON_VIEWPORT_DP - ADAPTIVE_ICON_VISIBLE_DP) / 2f * scale
            drawable.setBounds(
                -inset.toInt(),
                -inset.toInt(),
                (ADAPTIVE_ICON_VIEWPORT_DP * scale - inset).toInt(),
                (ADAPTIVE_ICON_VIEWPORT_DP * scale - inset).toInt()
            )
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } else {
            drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
        }
    }.getOrNull()
}

fun ruleIconVector(iconKey: String): ImageVector = when (iconKey) {
    "code" -> Icons.Filled.Code
    "image" -> Icons.Filled.Image
    "video" -> Icons.Filled.VideoFile
    "audio" -> Icons.Filled.AudioFile
    "pdf" -> Icons.Filled.Description
    "link" -> Icons.Filled.Language
    "archive" -> Icons.Filled.FolderZip
    "share" -> Icons.Filled.Share
    else -> Icons.AutoMirrored.Filled.InsertDriveFile
}

@Composable
fun RuleIconBadge(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val (bg, fg) = when (iconKey) {
        "code" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        "image" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "video" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "link" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        "share" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ruleIconVector(iconKey),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun MonoBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MonoTagStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerBottomSheet(
    title: String,
    subtitle: String,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean = false,
    alreadyAddedPackages: Set<String>,
    appScanner: InstalledAppScanner,
    onDismiss: () -> Unit,
    onSelectApp: (packageName: String, activityName: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    var showSystemApps by rememberSaveable { mutableStateOf(true) }
    var expandedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var showManualInput by rememberSaveable { mutableStateOf(false) }
    var manualPackage by rememberSaveable { mutableStateOf("") }
    var manualActivity by rememberSaveable { mutableStateOf("") }

    val filteredApps = remember(installedApps, query, showSystemApps) {
        val q = query.trim().lowercase()
        installedApps.filter { app ->
            (showSystemApps || !app.isSystemApp) &&
                (q.isEmpty() || app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_app_picker_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "关闭")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_picker_search_input"),
                placeholder = { Text("搜索任意应用名称或包名...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLoadingApps) {
                        "正在扫描应用..."
                    } else {
                        "共 ${filteredApps.size} 个可用应用"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showManualInput,
                        onClick = { showManualInput = !showManualInput },
                        label = { Text("手动包名") },
                        modifier = Modifier.testTag("toggle_manual_package_chip")
                    )
                    FilterChip(
                        selected = showSystemApps,
                        onClick = { showSystemApps = !showSystemApps },
                        label = { Text("含系统应用") },
                        leadingIcon = if (showSystemApps) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("toggle_system_apps_chip")
                    )
                }
            }

            AnimatedVisibility(visible = showManualInput) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "手动添加指定包名（适用于无桌面图标的隐藏组件）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = manualPackage,
                            onValueChange = { manualPackage = it },
                            label = { Text("应用包名 (必填)") },
                            placeholder = { Text("例如 com.tencent.mm") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_package_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = manualActivity,
                            onValueChange = { manualActivity = it },
                            label = { Text("Activity 完整类名 (可选)") },
                            placeholder = { Text("留空则自动匹配入口") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Button(
                            onClick = {
                                val pkg = manualPackage.trim()
                                if (pkg.isNotEmpty()) {
                                    onSelectApp(pkg, manualActivity.trim())
                                }
                            },
                            enabled = manualPackage.trim().contains("."),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("confirm_manual_package_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("添加此包名")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (isLoadingApps) {
                    item(key = "loading_apps") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "正在扫描本机应用...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(filteredApps, key = { it.packageName }) { app ->
                    val isAdded = app.packageName in alreadyAddedPackages
                    val isExpanded = expandedPkg == app.packageName

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAdded) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectApp(app.packageName, "") }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconView(
                                    packageName = app.packageName,
                                    appLabel = app.label,
                                    appScanner = appScanner,
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isAdded) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            MonoBadge(
                                                text = "已添加",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                    Text(
                                        text = app.packageName,
                                        style = MonoTagStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (app.exportedActivities.size > 1) {
                                    IconButton(
                                        onClick = {
                                            expandedPkg = if (isExpanded) null else app.packageName
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = "展开指定 Activity 入口"
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "添加 ${app.label}",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "或指定该应用内部特定 Activity 入口：",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    app.exportedActivities.forEach { act ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onSelectApp(app.packageName, act.className) }
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = act.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = act.className.substringAfterLast('.'),
                                                    style = MonoTagStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            MonoBadge(text = act.supportedActions.joinToString("/"))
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuleEditorSheet(
    existingRule: OpenRuleEntity?,
    existingRules: List<RuleWithTargets> = emptyList(),
    existingTargetCount: Int = 0,
    initialName: String = "",
    initialCategory: MatchCategory = MatchCategory.EXTENSION,
    initialPattern: String = "",
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: MatchCategory,
        pattern: String,
        sourceAction: String,
        overrideMimeType: String,
        forwardActionMode: ForwardActionMode,
        autoLaunch: Boolean,
        iconKey: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf(existingRule?.name ?: initialName) }
    var category by rememberSaveable { mutableStateOf(existingRule?.categoryEnum() ?: initialCategory) }
    var pattern by rememberSaveable { mutableStateOf(existingRule?.matchPattern ?: initialPattern) }
    var sourceAction by rememberSaveable {
        mutableStateOf(existingRule?.sourceAction ?: RuleSourceAction.forCategory(initialCategory))
    }
    var overrideMime by rememberSaveable { mutableStateOf(existingRule?.overrideMimeType ?: "") }
    var forwardMode by rememberSaveable { mutableStateOf(existingRule?.forwardModeEnum() ?: ForwardActionMode.KEEP_ORIGINAL) }
    var autoLaunch by rememberSaveable { mutableStateOf(existingRule?.autoLaunch ?: false) }
    var iconKey by rememberSaveable { mutableStateOf(existingRule?.iconKey ?: "file") }

    val iconOptions = listOf("file", "code", "image", "video", "audio", "pdf", "link", "archive", "share")
    val mimePresets = listOf("" to "不修改", "text/plain" to "text/plain", "image/*" to "image/*", "video/*" to "video/*", "audio/*" to "audio/*", "*/*" to "*/*")

    val canSave = name.isNotBlank() && pattern.isNotBlank()
    val conflictingRule = remember(category, pattern, existingRules, existingRule?.id) {
        RuleConflictDetector.findConflict(
            category = category,
            pattern = pattern,
            rules = existingRules,
            excludingRuleId = existingRule?.id
        )
    }
    val invalidMimeTokens = remember(category, pattern) {
        if (category == MatchCategory.MIME_TYPE || category == MatchCategory.SHARE_ACTION) {
            RulePatternValidation.unmatchableMimeTokens(pattern)
        } else {
            emptyList()
        }
    }
    val invalidExtensionTokens = remember(category, pattern) {
        if (category == MatchCategory.EXTENSION) {
            RulePatternValidation.unmatchableExtensionTokens(pattern)
        } else {
            emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (existingRule == null) "新建打开方式规则" else "编辑打开方式规则",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("规则名称") },
                placeholder = { Text("如：Markdown 文档、GitHub 链接、日志文件") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "匹配维度",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MatchCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            sourceAction = RuleSourceAction.afterCategoryChange(cat, sourceAction)
                            if (cat == MatchCategory.SHARE_ACTION) {
                                if (pattern.isBlank()) pattern = "*/*"
                            } else if (cat == MatchCategory.URL_SCHEME && pattern.isBlank()) {
                                pattern = "https"
                            }
                        },
                        label = { Text(cat.labelZh) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = pattern,
                onValueChange = { pattern = it },
                label = { Text("匹配规则 (${category.labelZh})") },
                placeholder = { Text(category.hintZh) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_pattern_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "常用示例（点击追加）",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.testTag("rule_pattern_presets"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RulePatternPresets.suggestions(category).forEach { token ->
                    AssistChip(
                        onClick = { pattern = RulePatternPresets.appendToken(pattern, token) },
                        label = { Text(token) },
                        modifier = Modifier.testTag("rule_pattern_preset_$token")
                    )
                }
            }

            if (conflictingRule != null) {
                Text(
                    text = "已有相同匹配的规则「${conflictingRule.rule.name}」，保存后将同时生效",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("rule_conflict_hint")
                )
            }

            if (invalidMimeTokens.isNotEmpty()) {
                Text(
                    text = "MIME 类型建议使用 type/subtype 形式（如 image/*），当前无法匹配：${invalidMimeTokens.joinToString("、")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("rule_mime_hint")
                )
            }

            if (invalidExtensionTokens.isNotEmpty()) {
                Text(
                    text = "扩展名只匹配文件最后一个「.」后的 1–10 位字母或数字，当前无法命中：${invalidExtensionTokens.joinToString("、")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("rule_extension_hint")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "图标样式",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                iconOptions.forEach { key ->
                    val selected = iconKey == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { iconKey = key }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ruleIconVector(key),
                                contentDescription = key,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "高级转发参数（让任何应用强行支持此类型）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = overrideMime,
                onValueChange = { overrideMime = it },
                label = { Text("强制伪装 MIME 类型（可选）") },
                placeholder = { Text("留空则保持原类型，例如 text/plain") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_override_mime_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mimePresets.forEach { (mimeVal, label) ->
                    FilterChip(
                        selected = overrideMime.trim() == mimeVal,
                        onClick = { overrideMime = mimeVal },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "转发动作模式",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ForwardActionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = forwardMode == mode,
                        onClick = { forwardMode = mode },
                        label = { Text(mode.labelZh) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "自动直达首选应用",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "命中该规则且已设首选应用时跳过弹窗直接打开",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoLaunch,
                    onCheckedChange = { autoLaunch = it },
                    modifier = Modifier.testTag("rule_auto_launch_switch")
                )
            }
            if (AutoLaunchPolicy.isWaitingForTarget(autoLaunch, existingTargetCount)) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "尚未绑定应用，自动直达会在添加首选应用后生效",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.testTag("rule_auto_launch_hint")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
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
                            name,
                            category,
                            pattern,
                            RuleSourceAction.forSave(category, sourceAction),
                            overrideMime,
                            forwardMode,
                            autoLaunch,
                            iconKey
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_rule_button")
                ) {
                    Text(if (existingRule == null) "创建规则" else "保存修改")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
