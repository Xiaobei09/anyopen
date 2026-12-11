package com.rt334.anyopen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rt334.anyopen.data.backup.BackupDecodeResult
import com.rt334.anyopen.data.backup.BackupImportPreview
import com.rt334.anyopen.data.backup.BackupImportSummary
import com.rt334.anyopen.data.backup.RuleBackupCodec
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.MatchPatternTokens
import com.rt334.anyopen.engine.SystemEntryAlias
import com.rt334.anyopen.engine.TestIntentSamples
import com.rt334.anyopen.ui.HistoryEntryActions
import com.rt334.anyopen.ui.HistoryRuleResolver
import com.rt334.anyopen.ui.PendingImport
import com.rt334.anyopen.ui.PendingImportSaver
import com.rt334.anyopen.ui.RuleEditorSeed
import com.rt334.anyopen.ui.RuleEditorSeedSaver
import com.rt334.anyopen.ui.RuleUsage
import com.rt334.anyopen.ui.components.AppPickerBottomSheet
import com.rt334.anyopen.ui.components.RuleEditorSheet
import com.rt334.anyopen.ui.screens.AppsLibraryScreen
import com.rt334.anyopen.ui.screens.RoutesScreen
import com.rt334.anyopen.ui.screens.RuleDetailScreen
import com.rt334.anyopen.ui.screens.SystemAndHistoryScreen
import com.rt334.anyopen.ui.theme.AnyOpenTheme
import com.rt334.anyopen.ui.theme.ThemeMode
import com.rt334.anyopen.ui.viewmodel.AnyOpenViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_RULES = "routes"
private const val ROUTE_APPS = "apps"
private const val ROUTE_SYSTEM = "system"
private const val ROUTE_RULE_DETAIL = "rule_detail/{ruleId}"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(ROUTE_RULES, "打开方式", Icons.AutoMirrored.Filled.AltRoute, Icons.AutoMirrored.Outlined.AltRoute),
    TopLevelDestination(ROUTE_APPS, "应用库", Icons.Filled.Apps, Icons.Outlined.Apps),
    TopLevelDestination(ROUTE_SYSTEM, "接管与测试", Icons.Filled.Tune, Icons.Outlined.Tune)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AnyOpenApplication
        val factory = AnyOpenViewModel.Factory(
            repository = app.repository,
            appScanner = app.appScanner,
            aliasManager = app.aliasManager
        )

        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeMode by rememberSaveable { mutableStateOf(app.themeModeStore.load()) }
            AnyOpenTheme(darkTheme = themeMode.resolveDark(systemDark)) {
                val vm: AnyOpenViewModel = viewModel(factory = factory)
                AnyOpenMainApp(
                    viewModel = vm,
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        app.themeModeStore.save(mode)
                        themeMode = mode
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnyOpenMainApp(
    viewModel: AnyOpenViewModel,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_RULES

    val rules by viewModel.rulesWithTargets.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isScanningApps by viewModel.isScanningApps.collectAsStateWithLifecycle()
    val scanFailed by viewModel.scanError.collectAsStateWithLifecycle()
    val history by viewModel.openHistory.collectAsStateWithLifecycle()
    val recentRuleUsage = remember(rules, history) {
        RuleUsage.lastUsedByRule(rules, history)
    }
    val ruleNamesById = remember(rules) {
        rules.associate { it.rule.id to it.rule.name }
    }
    val aliasStates by viewModel.aliasStates.collectAsStateWithLifecycle()

    var showCreateRuleSheet by rememberSaveable { mutableStateOf(false) }
    var ruleEditorSeed by rememberSaveable(stateSaver = RuleEditorSeedSaver) {
        mutableStateOf(RuleEditorSeed())
    }
    var quickAddRuleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingImport by rememberSaveable(stateSaver = PendingImportSaver) {
        mutableStateOf<PendingImport?>(null)
    }
    val quickAddRuleTarget = remember(rules, quickAddRuleId) {
        quickAddRuleId?.let { id -> rules.firstOrNull { it.rule.id == id } }
    }

    fun openCreateRuleSheet(seed: RuleEditorSeed) {
        ruleEditorSeed = seed
        showCreateRuleSheet = true
    }

    fun restoreAliases(decoded: BackupDecodeResult): Int {
        var restored = 0
        SystemEntryAlias.entries.forEach { alias ->
            val enabled = decoded.aliases[alias.name] ?: return@forEach
            viewModel.toggleSystemAlias(alias, enabled)
            restored++
        }
        return restored
    }

    fun applyImport(decoded: BackupDecodeResult) {
        val restoredAliases = restoreAliases(decoded)
        viewModel.importRules(decoded.rules) { count ->
            Toast.makeText(
                context,
                BackupImportSummary.message(
                    imported = count,
                    duplicates = decoded.rules.size - count,
                    invalid = decoded.skippedEntries,
                    aliasesRestored = restoredAliases
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshInstalledApps()
        viewModel.refreshAliasStates()
        onPauseOrDispose {}
    }

    // Zero-permission SAF OpenDocument launcher for testing real files
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            val testIntent = Intent(context, OpenRouterActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(OpenRouterActivity.EXTRA_BYPASS_AUTO_LAUNCH, true)
            }
            context.startActivity(testIntent)
        }
    }

    val coroutineScope = rememberCoroutineScope()

    // SAF export: write the JSON backup to a user-chosen document.
    val exportRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val aliasBackup = aliasStates.mapKeys { it.key.name }
            val payload = RuleBackupCodec.encode(rules, aliasBackup)
            coroutineScope.launch {
                val written = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(payload)
                        } ?: error("no output stream")
                    }.isSuccess
                }
                val successMessage = if (aliasBackup.isEmpty()) {
                    "已导出 ${rules.size} 条规则"
                } else {
                    "已导出 ${rules.size} 条规则与 ${aliasBackup.size} 个接管入口"
                }
                Toast.makeText(
                    context,
                    if (written) successMessage else "导出失败，请重试",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // SAF import: append decoded backups as custom rules.
    val importRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val payload = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader()
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                val decoded = payload?.let(RuleBackupCodec::decodeWithReport)
                when {
                    decoded == null -> Toast.makeText(
                        context,
                        "无法识别备份文件",
                        Toast.LENGTH_SHORT
                    ).show()

                    decoded.rules.isEmpty() -> {
                        val restoredAliases = restoreAliases(decoded)
                        val aliasSuffix = if (restoredAliases > 0) {
                            "，已恢复 $restoredAliases 个接管入口"
                        } else {
                            ""
                        }
                        val message = if (decoded.skippedEntries > 0) {
                            "备份中没有有效规则（跳过 ${decoded.skippedEntries} 条无效条目）$aliasSuffix"
                        } else {
                            "备份中没有可导入的规则$aliasSuffix"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }

                    else -> viewModel.previewImportRules(decoded.rules) { duplicates ->
                        pendingImport = PendingImport(
                            decoded = decoded,
                            duplicates = duplicates,
                            payload = payload.orEmpty()
                        )
                    }
                }
            }
        }
    }

    fun launchUrlTest(url: String) {
        val normalized = TestIntentSamples.normalizeUrlInput(url)
        if (normalized.isEmpty()) return
        val testIntent = Intent(context, OpenRouterActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = normalized.toUri()
            putExtra(OpenRouterActivity.EXTRA_BYPASS_AUTO_LAUNCH, true)
        }
        context.startActivity(testIntent)
    }

    fun launchShareTest(text: String) {
        val testIntent = Intent(context, OpenRouterActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(OpenRouterActivity.EXTRA_BYPASS_AUTO_LAUNCH, true)
        }
        context.startActivity(testIntent)
    }

    fun copyHistoryEntry(entry: OpenHistoryEntity) {
        val text = HistoryEntryActions.copyText(entry) ?: return
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("任意打开原始 URI", text))
        Toast.makeText(context, "已复制原始 URI", Toast.LENGTH_SHORT).show()
    }

    fun ruleSampleFileUri(extension: String): Uri {
        val safeExtension = extension.lowercase()
            .filter { it.isLetterOrDigit() }
            .take(10)
            .ifBlank { "txt" }
        val directory = File(context.cacheDir, "rule-samples").apply { mkdirs() }
        val file = File(directory, "sample_test.$safeExtension")
        file.writeText("AnyOpen 规则测试样例\n")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun launchRuleSampleTest(rule: OpenRuleEntity) {
        val firstToken = MatchPatternTokens.first(rule.matchPattern)

        val testIntent = Intent(context, OpenRouterActivity::class.java).apply {
            putExtra(OpenRouterActivity.EXTRA_BYPASS_AUTO_LAUNCH, true)
            when (rule.categoryEnum()) {
                MatchCategory.URL_SCHEME -> {
                    action = Intent.ACTION_VIEW
                    data = TestIntentSamples.sampleUrlForScheme(firstToken).toUri()
                }
                MatchCategory.SHARE_ACTION -> {
                    action = Intent.ACTION_SEND
                    type = if (firstToken.contains("/")) firstToken else "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "测试规则「${rule.name}」的系统分享内容")
                }
                MatchCategory.EXTENSION -> {
                    action = Intent.ACTION_VIEW
                    val ext = firstToken.removePrefix(".").ifBlank { "txt" }
                    val sampleMime = rule.overrideMimeType.ifBlank {
                        MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                    }
                    setDataAndType(ruleSampleFileUri(ext), sampleMime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                MatchCategory.MIME_TYPE -> {
                    action = Intent.ACTION_VIEW
                    val sampleMime = firstToken.ifBlank { "*/*" }
                    setDataAndType(
                        ruleSampleFileUri(TestIntentSamples.sampleExtensionForMime(sampleMime)),
                        sampleMime
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
        context.startActivity(testIntent)
    }

    val isTopLevel = TopLevelDestinations.any { it.route == currentRoute }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && isTopLevel) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    TopLevelDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(dest.route) {
                                        popUpTo(ROUTE_RULES) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (isTopLevel) {
                        val titleText = when (currentRoute) {
                            ROUTE_APPS -> "本机应用库"
                            ROUTE_SYSTEM -> "系统接管与测试"
                            else -> "任意打开"
                        }
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = titleText,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && isTopLevel) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(dest.route) {
                                                popUpTo(ROUTE_RULES) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == ROUTE_RULES) {
                        FloatingActionButton(
                            onClick = {
                                openCreateRuleSheet(RuleEditorSeed())
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_rule")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "新建打开方式")
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_RULES,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(ROUTE_RULES) {
                            RoutesScreen(
                                rules = rules,
                                installedApps = installedApps,
                                aliasStates = aliasStates,
                                appScanner = viewModel.appScanner,
                                recentRuleUsage = recentRuleUsage,
                                onOpenRuleDetail = { ruleId ->
                                    navController.navigate("rule_detail/$ruleId")
                                },
                                onQuickAddAppToRule = { rwt ->
                                    quickAddRuleId = rwt.rule.id
                                },
                                onToggleRuleEnabled = { rwt, enabled ->
                                    viewModel.updateRule(rwt.rule.copy(enabled = enabled))
                                },
                                onCreateNewRule = {
                                    openCreateRuleSheet(RuleEditorSeed())
                                },
                                onPickFileToTest = {
                                    openDocumentLauncher.launch(arrayOf("*/*"))
                                }
                            )
                        }

                        composable(ROUTE_APPS) {
                            AppsLibraryScreen(
                                installedApps = installedApps,
                                isScanning = isScanningApps,
                                scanFailed = scanFailed,
                                rules = rules,
                                appScanner = viewModel.appScanner,
                                onRefreshApps = { viewModel.refreshInstalledApps(force = true) },
                                onToggleAppInRule = { ruleId, pkg, included ->
                                    viewModel.togglePackageInRule(ruleId, pkg, included)
                                },
                                onCreateRuleForApp = { appInfo ->
                                    openCreateRuleSheet(
                                        RuleEditorSeed.forApp(appInfo.label, appInfo.packageName)
                                    )
                                }
                            )
                        }

                        composable(ROUTE_SYSTEM) {
                            SystemAndHistoryScreen(
                                aliasStates = aliasStates,
                                history = history,
                                appScanner = viewModel.appScanner,
                                resolveRuleId = { entry ->
                                    HistoryRuleResolver.resolve(entry, rules)
                                },
                                ruleNamesById = ruleNamesById,
                                onToggleAlias = { alias, enabled ->
                                    viewModel.toggleSystemAlias(alias, enabled)
                                },
                                onPickFileToTest = {
                                    openDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                onTestUrl = { launchUrlTest(it) },
                                onTestShareText = { launchShareTest(it) },
                                onCopyHistoryEntry = { copyHistoryEntry(it) },
                                onReopenHistoryEntry = { entry ->
                                    HistoryEntryActions.reopenUri(entry)?.let(::launchUrlTest)
                                },
                                onClearHistory = { viewModel.clearHistory() },
                                onDeleteHistoryEntry = { viewModel.deleteHistoryEntry(it.id) },
                                onDeleteHistoryEntries = { ids ->
                                    viewModel.deleteHistoryEntries(ids)
                                },
                                onCreateRuleFromHistory = { entry ->
                                    openCreateRuleSheet(RuleEditorSeed.forHistory(entry))
                                },
                                onOpenRuleById = { id ->
                                    navController.navigate("rule_detail/$id")
                                },
                                onExportRules = {
                                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
                                        .format(java.util.Date())
                                    exportRulesLauncher.launch("anyopen-rules-$stamp.json")
                                },
                                onImportRules = {
                                    importRulesLauncher.launch(
                                        arrayOf(
                                            "application/json",
                                            "text/plain",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                onRestorePresets = {
                                    viewModel.restoreDefaultPresets { count ->
                                        Toast.makeText(
                                            context,
                                            if (count > 0) {
                                                "已恢复 $count 条内置预设"
                                            } else {
                                                "内置预设已完整"
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange
                            )
                        }

                        composable(
                            route = ROUTE_RULE_DETAIL,
                            arguments = listOf(navArgument("ruleId") { type = NavType.LongType })
                        ) { entry ->
                            val ruleId = entry.arguments?.getLong("ruleId") ?: -1L
                            val detailRule by remember(ruleId) {
                                viewModel.observeRuleById(ruleId)
                            }.collectAsStateWithLifecycle(initialValue = null)

                            RuleDetailScreen(
                                ruleWithTargets = detailRule,
                                allRules = rules,
                                installedApps = installedApps,
                                history = history,
                                appScanner = viewModel.appScanner,
                                onBack = { navController.popBackStack() },
                                onUpdateRule = { viewModel.updateRule(it) },
                                onDeleteRule = { id ->
                                    viewModel.deleteRule(id) {
                                        navController.popBackStack()
                                    }
                                },
                                onDuplicateRule = { id ->
                                    viewModel.duplicateRule(id) { newId ->
                                        navController.navigate("rule_detail/$newId") {
                                            popUpTo(ROUTE_RULE_DETAIL) { inclusive = true }
                                        }
                                    }
                                },
                                onAddApp = { pkg, act ->
                                    viewModel.addAppToRule(
                                        ruleId = ruleId,
                                        packageName = pkg,
                                        activityName = act
                                    )
                                },
                                onRemoveTarget = { viewModel.removeTargetById(it) },
                                onToggleDefault = { targetId, makeDefault ->
                                    viewModel.toggleDefaultTarget(ruleId, targetId, makeDefault)
                                },
                                onMoveTarget = { targetId, offset ->
                                    viewModel.moveTarget(ruleId, targetId, offset)
                                },
                                onUpdateTargetOverride = { target, mime, mode ->
                                    viewModel.updateTargetOverrides(target, mime, mode)
                                },
                                onCopyHistoryEntry = { entry -> copyHistoryEntry(entry) },
                                onReopenHistoryEntry = { entry ->
                                    HistoryEntryActions.reopenUri(entry)?.let(::launchUrlTest)
                                },
                                onTestRule = { launchRuleSampleTest(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateRuleSheet) {
        RuleEditorSheet(
            existingRule = null,
            existingRules = rules,
            initialName = ruleEditorSeed.name,
            initialCategory = ruleEditorSeed.category,
            initialPattern = ruleEditorSeed.pattern,
            onDismiss = {
                showCreateRuleSheet = false
                ruleEditorSeed = RuleEditorSeed()
            },
            onSave = { name, category, pattern, sourceAction, overrideMime, forwardMode, autoLaunch, iconKey ->
                val packageToAdd = ruleEditorSeed.targetPackage
                viewModel.createRule(
                    name = name,
                    category = category,
                    pattern = pattern,
                    sourceAction = sourceAction,
                    overrideMimeType = overrideMime,
                    forwardActionMode = forwardMode,
                    autoLaunch = autoLaunch,
                    iconKey = iconKey
                ) { newId ->
                    if (packageToAdd != null) {
                        viewModel.addAppToRule(
                            ruleId = newId,
                            packageName = packageToAdd
                        )
                    }
                }
                showCreateRuleSheet = false
                ruleEditorSeed = RuleEditorSeed()
            }
        )
    }

    quickAddRuleTarget?.let { rwt ->
        AppPickerBottomSheet(
            title = "添加应用到「${rwt.rule.name}」",
            subtitle = "选择任意本机应用，即可出现在该类型的打开方式中",
            installedApps = installedApps,
            alreadyAddedPackages = rwt.targets.map { it.packageName }.toSet(),
            appScanner = viewModel.appScanner,
            onDismiss = { quickAddRuleId = null },
            onSelectApp = { pkg, act ->
                viewModel.addAppToRule(
                    ruleId = rwt.rule.id,
                    packageName = pkg,
                    activityName = act
                )
                quickAddRuleId = null
            }
        )
    }

    pendingImport?.let { pending ->
        val aliasesToRestore = SystemEntryAlias.entries.count { alias ->
            pending.decoded.aliases.containsKey(alias.name)
        }
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("导入规则备份") },
            text = {
                Text(
                    BackupImportPreview.summary(
                        importable = pending.decoded.rules.size - pending.duplicates,
                        duplicates = pending.duplicates,
                        invalid = pending.decoded.skippedEntries,
                        aliasesToRestore = aliasesToRestore
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImport = null
                        applyImport(pending.decoded)
                    },
                    modifier = Modifier.testTag("confirm_import_rules")
                ) {
                    Text("导入")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingImport = null },
                    modifier = Modifier.testTag("cancel_import_rules")
                ) {
                    Text("取消")
                }
            }
        )
    }
}
