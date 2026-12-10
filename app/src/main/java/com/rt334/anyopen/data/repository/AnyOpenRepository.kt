package com.rt334.anyopen.data.repository

import com.rt334.anyopen.data.backup.BackupRule
import com.rt334.anyopen.data.local.AnyOpenDao
import com.rt334.anyopen.data.local.PresetSeedStore
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
        val now = System.currentTimeMillis()
        val presets = listOf(
            OpenRuleEntity(
                name = "文本与代码文件",
                matchCategory = MatchCategory.EXTENSION.name,
                matchPattern = "txt,md,markdown,json,xml,yaml,yml,log,conf,ini,csv",
                sourceAction = "ACTION_VIEW",
                overrideMimeType = "text/plain",
                forwardActionMode = ForwardActionMode.KEEP_ORIGINAL.name,
                iconKey = "code",
                isPreset = true,
                createdAt = now - 9000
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
                createdAt = now - 8000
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
                createdAt = now - 7000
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
                createdAt = now - 6000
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
                createdAt = now - 5000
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
                createdAt = now - 4000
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
                createdAt = now - 3000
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
                createdAt = now - 2000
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
                createdAt = now - 1000
            )
        )
        dao.insertPresetsIfEmpty(presets)
        presetSeedStore.markPresetsSeeded()
    }

    suspend fun createRule(rule: OpenRuleEntity): Long = dao.insertRule(rule)

    suspend fun updateRule(rule: OpenRuleEntity) = dao.updateRule(rule)

    suspend fun deleteRule(ruleId: Long) = dao.deleteRuleById(ruleId)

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
     * Appends every backup rule as a custom rule. Imported rules never become
     * presets, so deleting them cannot resurrect the built-in set.
     */
    suspend fun importRules(rules: List<BackupRule>): Int {
        var imported = 0
        rules.forEach { backup ->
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
            imported++
        }
        return imported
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
