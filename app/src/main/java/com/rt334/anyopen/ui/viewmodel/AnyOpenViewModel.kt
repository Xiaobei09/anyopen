package com.rt334.anyopen.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rt334.anyopen.data.backup.BackupRule
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.data.repository.AnyOpenRepository
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.SystemAliasManager
import com.rt334.anyopen.engine.SystemEntryAlias
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AnyOpenViewModel(
    private val repository: AnyOpenRepository,
    val appScanner: InstalledAppScanner,
    private val aliasManager: SystemAliasManager
) : ViewModel() {

    val rulesWithTargets: StateFlow<List<RuleWithTargets>> = repository.rulesWithTargets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val openHistory: StateFlow<List<OpenHistoryEntity>> = repository.openHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isScanningApps = MutableStateFlow(true)
    val isScanningApps: StateFlow<Boolean> = _isScanningApps.asStateFlow()

    private val _scanError = MutableStateFlow(false)
    val scanError: StateFlow<Boolean> = _scanError.asStateFlow()

    private val _aliasStates = MutableStateFlow(aliasManager.getAllStates())
    val aliasStates: StateFlow<Map<SystemEntryAlias, Boolean>> = _aliasStates.asStateFlow()

    private var scanJob: Job? = null
    private var lastScanAt = 0L
    private var lastScannedVersion = -1L

    init {
        refreshInstalledApps(force = true)
    }

    fun observeRuleById(ruleId: Long): Flow<RuleWithTargets?> = repository.observeRuleById(ruleId)

    /**
     * Scans installed apps at most once per [SCAN_CACHE_TTL_MS]. The Activity calls this
     * on every resume; the explicit refresh button passes [force] = true.
     */
    fun refreshInstalledApps(force: Boolean = false) {
        if (scanJob?.isActive == true) return
        val scannedVersion = appScanner.cacheVersion
        val cacheChanged = scannedVersion != lastScannedVersion
        if (!force && !cacheChanged && lastScanAt != 0L &&
            System.currentTimeMillis() - lastScanAt < SCAN_CACHE_TTL_MS
        ) {
            return
        }
        scanJob = viewModelScope.launch {
            _isScanningApps.value = true
            try {
                val scanned = runCatching { appScanner.scanAllVisibleApps() }.getOrNull()
                if (scanned != null) {
                    _installedApps.value = scanned
                    lastScanAt = System.currentTimeMillis()
                    lastScannedVersion = scannedVersion
                    _scanError.value = false
                } else {
                    _scanError.value = true
                }
            } finally {
                _isScanningApps.value = false
            }
        }
    }

    fun refreshAliasStates() {
        _aliasStates.value = aliasManager.getAllStates()
    }

    fun toggleSystemAlias(alias: SystemEntryAlias, enabled: Boolean) {
        aliasManager.setAliasEnabled(alias, enabled)
        _aliasStates.value = aliasManager.getAllStates()
    }

    fun createRule(
        name: String,
        category: MatchCategory,
        pattern: String,
        sourceAction: String,
        overrideMimeType: String,
        forwardActionMode: ForwardActionMode,
        autoLaunch: Boolean,
        iconKey: String,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.createRule(
                OpenRuleEntity(
                    name = name.trim(),
                    matchCategory = category.name,
                    matchPattern = pattern.trim(),
                    sourceAction = sourceAction,
                    overrideMimeType = overrideMimeType.trim(),
                    forwardActionMode = forwardActionMode.name,
                    autoLaunch = autoLaunch,
                    iconKey = iconKey,
                    isPreset = false
                )
            )
            onCreated(id)
        }
    }

    fun updateRule(rule: OpenRuleEntity) {
        viewModelScope.launch {
            repository.updateRule(rule)
        }
    }

    fun deleteRule(ruleId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRule(ruleId)
            onDeleted()
        }
    }

    fun duplicateRule(ruleId: Long, onDuplicated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            repository.duplicateRule(ruleId)?.let(onDuplicated)
        }
    }

    fun addAppToRule(
        ruleId: Long,
        packageName: String,
        activityName: String = "",
        customOverrideMime: String = "",
        customForwardMode: String = "",
        setAsDefault: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addAppToRule(
                ruleId = ruleId,
                packageName = packageName,
                activityName = activityName,
                customOverrideMime = customOverrideMime,
                customForwardMode = customForwardMode,
                setAsDefault = setAsDefault
            )
        }
    }

    fun removeTargetById(targetId: Long) {
        viewModelScope.launch {
            repository.removeTargetById(targetId)
        }
    }

    fun togglePackageInRule(ruleId: Long, packageName: String, currentlyIncluded: Boolean) {
        viewModelScope.launch {
            if (currentlyIncluded) {
                repository.removePackageFromRule(ruleId, packageName)
            } else {
                repository.addAppToRule(ruleId = ruleId, packageName = packageName)
            }
        }
    }

    fun toggleDefaultTarget(ruleId: Long, targetId: Long, makeDefault: Boolean) {
        viewModelScope.launch {
            repository.toggleDefaultTarget(ruleId, targetId, makeDefault)
        }
    }

    fun moveTarget(ruleId: Long, targetId: Long, offset: Int) {
        viewModelScope.launch {
            repository.moveTarget(ruleId, targetId, offset)
        }
    }

    fun importRules(rules: List<BackupRule>, onImported: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val imported = repository.importRules(rules)
            onImported(imported)
        }
    }

    fun previewImportRules(rules: List<BackupRule>, onDuplicates: (Int) -> Unit) {
        viewModelScope.launch {
            onDuplicates(repository.planImport(rules).duplicates)
        }
    }

    fun restoreDefaultPresets(onRestored: (Int) -> Unit = {}) {
        viewModelScope.launch {
            onRestored(repository.restoreMissingPresets())
        }
    }

    fun updateTargetOverrides(
        target: RuleTargetAppEntity,
        customOverrideMime: String,
        customForwardMode: String
    ) {
        viewModelScope.launch {
            repository.updateTargetOverrides(target, customOverrideMime, customForwardMode)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryEntry(id)
        }
    }

    fun deleteHistoryEntries(ids: List<Long>) {
        viewModelScope.launch {
            repository.deleteHistoryEntries(ids)
        }
    }

    class Factory(
        private val repository: AnyOpenRepository,
        private val appScanner: InstalledAppScanner,
        private val aliasManager: SystemAliasManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnyOpenViewModel(repository, appScanner, aliasManager) as T
        }
    }

    companion object {
        private const val SCAN_CACHE_TTL_MS = 30_000L
    }
}
