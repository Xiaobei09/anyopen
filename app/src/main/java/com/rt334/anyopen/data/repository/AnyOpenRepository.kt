package com.rt334.anyopen.data.repository

import com.rt334.anyopen.data.backup.BackupRule
import com.rt334.anyopen.data.backup.BackupTarget
import com.rt334.anyopen.data.local.AnyOpenDao
import com.rt334.anyopen.data.local.PresetSeedStore
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.RuleCopyNaming
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class BackupImportPlan(
    val uniqueRules: List<BackupRule>,
    val duplicates: Int
)

class AnyOpenRepository(
    private val dao: AnyOpenDao,
    private val presetSeedStore: PresetSeedStore
) {

    val rulesWithTargets: Flow<List<RuleWithTargets>> = dao.observeRulesWithTargets()
        .map { it.sortedForDisplay() }

    val openHistory: Flow<List<OpenHistoryEntity>> = dao.observeHistory()

    fun observeRuleById(ruleId: Long): Flow<RuleWithTargets?> = dao.observeRuleById(ruleId)

    suspend fun getAllRulesOnce(): List<RuleWithTargets> =
        dao.getAllRulesWithTargetsOnce().sortedForDisplay()

    suspend fun ensureDefaultPresetsSeeded() {
        if (presetSeedStore.hasSeededPresets()) return
        dao.insertPresetsIfEmpty(defaultPresets())
        presetSeedStore.markPresetsSeeded()
    }

    /**
     * Re-inserts built-in presets the user deleted. Existing rules are matched by
     * preset name and keep their targets, overrides and enable state; only their
     * canonical display position is normalized. Custom rules are never touched.
     *
     * @return how many presets were restored.
     */
    suspend fun restoreMissingPresets(): Int =
        dao.restoreMissingPresets(defaultPresets())

    suspend fun createRule(rule: OpenRuleEntity): Long = dao.insertRule(rule)

    suspend fun updateRule(rule: OpenRuleEntity) = dao.updateRule(rule)

    suspend fun deleteRule(ruleId: Long) = dao.deleteRuleById(ruleId)

    /**
     * Copies a rule together with every target, per-target override and default
     * marker. The copy is always a custom, disabled rule so it cannot compete
     * with the original until the user edits and enables it. Names stay unique
     * by suffixing `副本` (and a counter when needed).
     *
     * @return the new rule id, or null when [ruleId] no longer exists.
     */
    suspend fun duplicateRule(ruleId: Long): Long? {
        val original = dao.getRuleByIdOnce(ruleId) ?: return null
        val existingNames = dao.getAllRulesWithTargetsOnce().map { it.rule.name }
        val copy = original.rule.copy(
            id = 0,
            name = RuleCopyNaming.nextCopyName(original.rule.name, existingNames),
            isPreset = false,
            enabled = false,
            createdAt = System.currentTimeMillis()
        )
        return dao.insertRuleWithTargets(copy, original.sortedTargets)
    }

    suspend fun addAppToRule(
        ruleId: Long,
        packageName: String,
        activityName: String = "",
        customOverrideMime: String = "",
        customForwardMode: String = "",
        setAsDefault: Boolean = false
    ): Long {
        val existing = dao.findTarget(ruleId, packageName, activityName)
        if (existing != null) {
            val updated = existing.copy(
                customOverrideMime = customOverrideMime.ifBlank { existing.customOverrideMime },
                customForwardMode = customForwardMode.ifBlank { existing.customForwardMode }
            )
            dao.updateTarget(updated)
            if (setAsDefault) {
                dao.clearDefaultForRule(ruleId)
                dao.setTargetDefault(existing.id, true)
            }
            return existing.id
        }
        if (setAsDefault) {
            dao.clearDefaultForRule(ruleId)
        }
        // Append after every existing target, including ones whose sortOrder was
        // normalized by a previous reorder (which may be greater than zero).
        val nextSortOrder = (dao.maxTargetSortOrder(ruleId) ?: -1) + 1
        return dao.insertTarget(
            RuleTargetAppEntity(
                ruleId = ruleId,
                packageName = packageName,
                activityName = activityName,
                customOverrideMime = customOverrideMime,
                customForwardMode = customForwardMode,
                isDefault = setAsDefault,
                sortOrder = nextSortOrder
            )
        )
    }

    suspend fun removeTargetById(targetId: Long) = dao.deleteTargetById(targetId)

    suspend fun removePackageFromRule(ruleId: Long, packageName: String) =
        dao.deleteTargetsByRuleAndPackage(ruleId, packageName)

    suspend fun toggleDefaultTarget(ruleId: Long, targetId: Long, makeDefault: Boolean) =
        dao.moveDefaultTarget(ruleId, targetId, makeDefault)

    suspend fun moveTarget(ruleId: Long, targetId: Long, offset: Int): Boolean =
        dao.moveTargetOrder(ruleId, targetId, offset)

    /**
     * Splits a decoded backup into rules that would be inserted and rules that
     * already exist with identical content (including ordered targets) or repeat
     * an earlier entry in the same backup file. Both the preview dialog and the
     * real import use this policy, so the counts cannot drift.
     */
    suspend fun planImport(rules: List<BackupRule>): BackupImportPlan {
        val fingerprints = dao.getAllRulesWithTargetsOnce()
            .map { it.fingerprint() }
            .toMutableSet()
        val uniqueRules = ArrayList<BackupRule>(rules.size)
        var duplicates = 0
        rules.forEach { backup ->
            if (fingerprints.add(backup.fingerprint())) {
                uniqueRules += backup
            } else {
                duplicates++
            }
        }
        return BackupImportPlan(uniqueRules = uniqueRules, duplicates = duplicates)
    }

    /**
     * Appends every backup rule as a custom rule. Imported rules never become
     * presets, so deleting them cannot resurrect the built-in set. Rules that
     * already exist with identical content (including ordered targets) are
     * skipped, which makes importing the same backup twice idempotent. The
     * local enable toggle is ignored for identity, so disabling an imported
     * rule never turns a re-import into an enabled duplicate.
     *
     * @return how many rules were inserted.
     */
    suspend fun importRules(rules: List<BackupRule>): Int {
        val plan = planImport(rules)
        plan.uniqueRules.forEach { backup ->
            val rule = OpenRuleEntity(
                name = backup.name,
                matchCategory = backup.category,
                matchPattern = backup.pattern,
                sourceAction = backup.sourceAction,
                overrideMimeType = backup.overrideMime,
                forwardActionMode = backup.forwardMode,
                autoLaunch = backup.autoLaunch,
                iconKey = backup.iconKey,
                isPreset = false,
                enabled = backup.enabled
            )
            val targets = backup.targets.map { target ->
                RuleTargetAppEntity(
                    ruleId = 0,
                    packageName = target.packageName,
                    activityName = target.activityName,
                    customOverrideMime = target.customOverrideMime,
                    customForwardMode = target.customForwardMode,
                    isDefault = target.isDefault,
                    sortOrder = target.sortOrder
                )
            }
            dao.insertRuleWithTargets(rule, targets)
        }
        return plan.uniqueRules.size
    }

    suspend fun updateTargetOverrides(
        target: RuleTargetAppEntity,
        customOverrideMime: String,
        customForwardMode: String
    ) {
        dao.updateTarget(
            target.copy(
                customOverrideMime = customOverrideMime.trim(),
                customForwardMode = customForwardMode
            )
        )
    }

    suspend fun recordOpenHistory(entry: OpenHistoryEntity) =
        dao.insertHistoryAndTrim(entry, HISTORY_LIMIT)

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun deleteHistoryEntry(id: Long) = dao.deleteHistoryById(id)

    suspend fun deleteHistoryEntries(ids: List<Long>) {
        if (ids.isEmpty()) return
        dao.deleteHistoryByIds(ids)
    }

    /**
     * Custom rules are shown newest-first, while presets keep the fixed order they
     * were seeded in (text, image, video, ... , catch-all).
     */
    private companion object {
        /** The UI shows 100 rows; keep a small buffer without growing forever. */
        const val HISTORY_LIMIT = 200
    }

    private fun List<RuleWithTargets>.sortedForDisplay(): List<RuleWithTargets> =
        sortedWith(
            Comparator { a, b ->
                when {
                    a.rule.isPreset != b.rule.isPreset -> if (a.rule.isPreset) 1 else -1
                    a.rule.isPreset -> a.rule.createdAt.compareTo(b.rule.createdAt)
                    else -> b.rule.createdAt.compareTo(a.rule.createdAt)
                }
            }
        )
}

/**
 * Canonical built-in presets, in display order. The fixed timestamps double as
 * the sort key, so seeded and later-restored presets always line up in the
 * same order instead of depending on when each batch was inserted.
 */
private fun defaultPresets(): List<OpenRuleEntity> = listOf(
    OpenRuleEntity(
        name = "文本与代码文件",
        matchCategory = MatchCategory.EXTENSION.name,
        matchPattern = "txt,md,markdown,json,xml,yaml,yml,log,conf,ini,csv",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "text/plain",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "code",
        isPreset = true,
        createdAt = 0
    ),
    OpenRuleEntity(
        name = "所有图片文件",
        matchCategory = MatchCategory.MIME_TYPE.name,
        matchPattern = "image/*",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "image",
        isPreset = true,
        createdAt = 1
    ),
    OpenRuleEntity(
        name = "所有视频文件",
        matchCategory = MatchCategory.MIME_TYPE.name,
        matchPattern = "video/*",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "video",
        isPreset = true,
        createdAt = 2
    ),
    OpenRuleEntity(
        name = "所有音频文件",
        matchCategory = MatchCategory.MIME_TYPE.name,
        matchPattern = "audio/*",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "audio",
        isPreset = true,
        createdAt = 3
    ),
    OpenRuleEntity(
        name = "PDF 与办公文档",
        matchCategory = MatchCategory.EXTENSION.name,
        matchPattern = "pdf,doc,docx,xls,xlsx,ppt,pptx,epub",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "pdf",
        isPreset = true,
        createdAt = 4
    ),
    OpenRuleEntity(
        name = "网页链接 (HTTP/HTTPS)",
        matchCategory = MatchCategory.URL_SCHEME.name,
        matchPattern = "http,https",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.FORCE_VIEW.name,
        iconKey = "link",
        isPreset = true,
        createdAt = 5
    ),
    OpenRuleEntity(
        name = "压缩包与归档",
        matchCategory = MatchCategory.EXTENSION.name,
        matchPattern = "zip,rar,7z,tar,gz",
        sourceAction = "ACTION_VIEW",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "archive",
        isPreset = true,
        createdAt = 6
    ),
    OpenRuleEntity(
        name = "系统分享菜单 (文本/文件)",
        matchCategory = MatchCategory.SHARE_ACTION.name,
        matchPattern = "*/*",
        sourceAction = "ACTION_SEND",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.FORCE_SEND.name,
        iconKey = "share",
        isPreset = true,
        createdAt = 7
    ),
    OpenRuleEntity(
        name = "任意未知文件 (万能兜底)",
        matchCategory = MatchCategory.MIME_TYPE.name,
        matchPattern = "*/*",
        sourceAction = "ANY",
        overrideMimeType = "",
        forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
        iconKey = "file",
        isPreset = true,
        createdAt = 8
    )
)

/**
 * Content identity used to make repeated imports idempotent.
 *
 * The local enable toggle is deliberately excluded: disabling a rule must not
 * make a later re-import of the same backup append an enabled duplicate.
 */
private data class RuleFingerprint(
    val name: String,
    val category: String,
    val pattern: String,
    val sourceAction: String,
    val overrideMime: String,
    val forwardMode: String,
    val autoLaunch: Boolean,
    val iconKey: String,
    val targets: List<TargetFingerprint>
)

private data class TargetFingerprint(
    val packageName: String,
    val activityName: String,
    val overrideMime: String,
    val forwardMode: String,
    val isDefault: Boolean
)

private fun RuleWithTargets.fingerprint() = RuleFingerprint(
    name = rule.name,
    category = rule.matchCategory,
    pattern = rule.matchPattern,
    sourceAction = rule.sourceAction,
    overrideMime = rule.overrideMimeType,
    forwardMode = rule.forwardActionMode,
    autoLaunch = rule.autoLaunch,
    iconKey = rule.iconKey,
    targets = sortedTargets.map { it.fingerprint() }
)

private fun RuleTargetAppEntity.fingerprint() = TargetFingerprint(
    packageName = packageName,
    activityName = activityName,
    overrideMime = customOverrideMime,
    forwardMode = customForwardMode,
    isDefault = isDefault
)

private fun BackupRule.fingerprint() = RuleFingerprint(
    name = name,
    category = category,
    pattern = pattern,
    sourceAction = sourceAction,
    overrideMime = overrideMime,
    forwardMode = forwardMode,
    autoLaunch = autoLaunch,
    iconKey = iconKey,
    // The importer normalizes target order to default-first, matching
    // [RuleWithTargets.sortedTargets]; compare against that same order.
    targets = targets.withIndex()
        .sortedWith(
            compareByDescending<IndexedValue<BackupTarget>> { it.value.isDefault }
                .thenBy { it.index }
        )
        .map { it.value.fingerprint() }
)

private fun BackupTarget.fingerprint() = TargetFingerprint(
    packageName = packageName,
    activityName = activityName,
    overrideMime = customOverrideMime,
    forwardMode = customForwardMode,
    isDefault = isDefault
)
