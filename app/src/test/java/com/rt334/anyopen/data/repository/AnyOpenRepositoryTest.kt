package com.rt334.anyopen.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rt334.anyopen.data.backup.BackupRule
import com.rt334.anyopen.data.backup.BackupTarget
import com.rt334.anyopen.data.local.AnyOpenDatabase
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.testing.FakePresetSeedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnyOpenRepositoryTest {

    private lateinit var db: AnyOpenDatabase
    private lateinit var presetSeedStore: FakePresetSeedStore
    private lateinit var repository: AnyOpenRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AnyOpenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        presetSeedStore = FakePresetSeedStore()
        repository = AnyOpenRepository(db.anyOpenDao(), presetSeedStore)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seeding twice keeps one fixed preset set`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        repository.ensureDefaultPresetsSeeded()

        val rules = repository.getAllRulesOnce()

        assertEquals(9, rules.size)
        assertEquals(
            listOf(
                "文本与代码文件",
                "所有图片文件",
                "所有视频文件",
                "所有音频文件",
                "PDF 与办公文档",
                "网页链接 (HTTP/HTTPS)",
                "压缩包与归档",
                "系统分享菜单 (文本/文件)",
                "任意未知文件 (万能兜底)"
            ),
            rules.map { it.rule.name }
        )
    }

    @Test
    fun `deleting every rule does not resurrect presets`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        repository.getAllRulesOnce().forEach { repository.deleteRule(it.rule.id) }
        assertTrue(repository.getAllRulesOnce().isEmpty())

        // A new repository instance models the next app launch; it shares the
        // persisted seed marker with the first one.
        val restarted = AnyOpenRepository(db.anyOpenDao(), presetSeedStore)
        restarted.ensureDefaultPresetsSeeded()

        assertTrue(restarted.getAllRulesOnce().isEmpty())
    }

    @Test
    fun `concurrent seeding still inserts a single preset set`() = runTest {
        (1..4)
            .map { async(Dispatchers.IO) { repository.ensureDefaultPresetsSeeded() } }
            .awaitAll()

        assertEquals(9, repository.getAllRulesOnce().size)
    }

    @Test
    fun `restoring presets refills only the deleted ones in canonical order`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        val seeded = repository.getAllRulesOnce()
        repository.deleteRule(seeded.first { it.rule.name == "所有视频文件" }.rule.id)
        repository.deleteRule(seeded.first { it.rule.name == "压缩包与归档" }.rule.id)

        assertEquals(2, repository.restoreMissingPresets())

        assertEquals(
            listOf(
                "文本与代码文件",
                "所有图片文件",
                "所有视频文件",
                "所有音频文件",
                "PDF 与办公文档",
                "网页链接 (HTTP/HTTPS)",
                "压缩包与归档",
                "系统分享菜单 (文本/文件)",
                "任意未知文件 (万能兜底)"
            ),
            repository.getAllRulesOnce().map { it.rule.name }
        )
    }

    @Test
    fun `restoring presets keeps targets and disabled state`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        val textRule = repository.getAllRulesOnce()
            .first { it.rule.name == "文本与代码文件" }
            .rule
        repository.addAppToRule(textRule.id, "com.example.editor")
        repository.updateRule(textRule.copy(enabled = false))
        val videos = repository.getAllRulesOnce()
            .first { it.rule.name == "所有视频文件" }
            .rule
        repository.deleteRule(videos.id)

        assertEquals(1, repository.restoreMissingPresets())

        val restored = repository.getAllRulesOnce()
            .first { it.rule.name == "文本与代码文件" }
        assertFalse(restored.rule.enabled)
        assertEquals(
            listOf("com.example.editor"),
            restored.targets.map { it.packageName }
        )
    }

    @Test
    fun `restoring presets twice is idempotent`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        val videos = repository.getAllRulesOnce()
            .first { it.rule.name == "所有视频文件" }
            .rule
        repository.deleteRule(videos.id)

        assertEquals(1, repository.restoreMissingPresets())
        assertEquals(0, repository.restoreMissingPresets())
        assertEquals(9, repository.getAllRulesOnce().size)
    }

    @Test
    fun `restoring presets does not touch custom rules`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        val customId = repository.createRule(customRule("我的规则"))
        val pdf = repository.getAllRulesOnce()
            .first { it.rule.name == "PDF 与办公文档" }
            .rule
        repository.deleteRule(pdf.id)

        assertEquals(1, repository.restoreMissingPresets())

        val rules = repository.getAllRulesOnce()
        assertEquals(10, rules.size)
        assertEquals("我的规则", rules.first { it.rule.id == customId }.rule.name)
        assertTrue(rules.first { it.rule.id == customId }.targets.isEmpty())
    }

    @Test
    fun `custom rules are newest first and stay before presets`() = runTest {
        repository.ensureDefaultPresetsSeeded()
        repository.createRule(customRule("older", createdAt = 1_000))
        repository.createRule(customRule("newer", createdAt = 2_000))

        val rules = repository.getAllRulesOnce()

        assertEquals(11, rules.size)
        assertEquals(listOf("newer", "older"), rules.take(2).map { it.rule.name })
        assertTrue(rules.drop(2).all { it.rule.isPreset })
    }

    @Test
    fun `target mime override distinguishes inherit and keep original`() {
        assertEquals(
            "text/plain",
            target(id = 1, customOverrideMime = "").effectiveOverrideMime("text/plain")
        )
        assertEquals(
            "",
            target(
                id = 2,
                customOverrideMime = RuleTargetAppEntity.MIME_KEEP_ORIGINAL
            ).effectiveOverrideMime("text/plain")
        )
        assertEquals(
            "image/*",
            target(id = 3, customOverrideMime = "image/*").effectiveOverrideMime("text/plain")
        )
    }

    @Test
    fun `target forward mode can explicitly keep original`() {
        assertEquals(
            ForwardActionMode.KEEP_ORIGINAL,
            target(id = 1, customForwardMode = ForwardActionMode.KEEP_ORIGINAL.name)
                .effectiveForwardMode(ForwardActionMode.FORCE_SEND)
        )
        assertEquals(
            ForwardActionMode.FORCE_SEND,
            target(id = 2, customForwardMode = "")
                .effectiveForwardMode(ForwardActionMode.FORCE_SEND)
        )
    }

    @Test
    fun `history keeps only the newest entries`() = runTest {
        val dao = db.anyOpenDao()
        repeat(5) { index -> dao.insertHistoryAndTrim(historyEntry(index), keep = 3) }

        val names = mutableListOf<String>()
        db.query("SELECT displayName FROM open_history ORDER BY timestamp ASC", null).use { cursor ->
            while (cursor.moveToNext()) names += cursor.getString(0)
        }

        assertEquals(listOf("entry-2", "entry-3", "entry-4"), names)
    }

    @Test
    fun `deleting one history entry keeps the rest`() = runTest {
        val dao = db.anyOpenDao()
        dao.insertHistory(historyEntry(0))
        val deletedId = dao.insertHistory(historyEntry(1))
        dao.insertHistory(historyEntry(2))

        repository.deleteHistoryEntry(deletedId)

        val remaining = repository.openHistory.first().map { it.displayName }
        assertEquals(listOf("entry-2", "entry-0"), remaining)
    }

    @Test
    fun `deleting selected history entries keeps the rest`() = runTest {
        val dao = db.anyOpenDao()
        dao.insertHistory(historyEntry(0))
        val first = dao.insertHistory(historyEntry(1))
        dao.insertHistory(historyEntry(2))
        val second = dao.insertHistory(historyEntry(3))

        repository.deleteHistoryEntries(listOf(first, second))

        val remaining = repository.openHistory.first().map { it.displayName }
        assertEquals(listOf("entry-2", "entry-0"), remaining)
    }

    @Test
    fun `deleting no history entries changes nothing`() = runTest {
        val dao = db.anyOpenDao()
        dao.insertHistory(historyEntry(0))

        repository.deleteHistoryEntries(emptyList())

        assertEquals(1, repository.openHistory.first().size)
    }

    @Test
    fun `default target toggle leaves exactly one default`() = runTest {
        val ruleId = repository.createRule(customRule("defaults"))
        val first = repository.addAppToRule(ruleId, "com.example.one", setAsDefault = true)
        val second = repository.addAppToRule(ruleId, "com.example.two", setAsDefault = true)

        repository.toggleDefaultTarget(ruleId, first, true)
        var targets = repository.observeRuleById(ruleId).first()!!.targets
        assertEquals(listOf(first), targets.filter { it.isDefault }.map { it.id })

        repository.toggleDefaultTarget(ruleId, second, true)
        targets = repository.observeRuleById(ruleId).first()!!.targets
        assertEquals(listOf(second), targets.filter { it.isDefault }.map { it.id })
    }

    @Test
    fun `moving a target reorders it and normalizes sort order`() = runTest {
        val ruleId = repository.createRule(customRule("reorder"))
        val first = repository.addAppToRule(ruleId, "com.example.one")
        val second = repository.addAppToRule(ruleId, "com.example.two")
        val third = repository.addAppToRule(ruleId, "com.example.three")

        assertTrue(repository.moveTarget(ruleId, third, -1))
        var targets = repository.observeRuleById(ruleId).first()!!.sortedTargets
        assertEquals(listOf(first, third, second), targets.map { it.id })
        assertEquals(listOf(0, 1, 2), targets.map { it.sortOrder })

        assertTrue(repository.moveTarget(ruleId, third, -1))
        targets = repository.observeRuleById(ruleId).first()!!.sortedTargets
        assertEquals(listOf(third, first, second), targets.map { it.id })
    }

    @Test
    fun `default target cannot be moved and stays pinned`() = runTest {
        val ruleId = repository.createRule(customRule("pinned"))
        val first = repository.addAppToRule(ruleId, "com.example.one", setAsDefault = true)
        val second = repository.addAppToRule(ruleId, "com.example.two")
        val third = repository.addAppToRule(ruleId, "com.example.three")

        assertFalse(repository.moveTarget(ruleId, first, 1))
        // A non-default target cannot jump over the pinned default either.
        assertFalse(repository.moveTarget(ruleId, second, -1))
        assertTrue(repository.moveTarget(ruleId, third, -1))

        val targets = repository.observeRuleById(ruleId).first()!!.sortedTargets
        assertEquals(listOf(first, third, second), targets.map { it.id })
    }

    @Test
    fun `targets added after a reorder append to the end`() = runTest {
        val ruleId = repository.createRule(customRule("append"))
        val first = repository.addAppToRule(ruleId, "com.example.one")
        val second = repository.addAppToRule(ruleId, "com.example.two")
        assertTrue(repository.moveTarget(ruleId, second, -1))

        val third = repository.addAppToRule(ruleId, "com.example.three")
        val targets = repository.observeRuleById(ruleId).first()!!.sortedTargets
        assertEquals(listOf(second, first, third), targets.map { it.id })
    }

    @Test
    fun `targets sort default first then sort order`() {
        val rule = RuleWithTargets(
            rule = customRule("targets"),
            targets = listOf(
                target(id = 1, sortOrder = 2, addedAt = 100),
                target(id = 2, sortOrder = 1, addedAt = 200),
                target(id = 3, sortOrder = 9, addedAt = 300, isDefault = true)
            )
        )

        assertEquals(listOf(3L, 2L, 1L), rule.sortedTargets.map { it.id })
    }

    @Test
    fun `imported rules are custom and keep target ordering`() = runTest {
        repository.ensureDefaultPresetsSeeded()

        val imported = repository.importRules(
            listOf(
                BackupRule(
                    name = "导入笔记",
                    category = MatchCategory.EXTENSION.name,
                    pattern = "md",
                    targets = listOf(
                        BackupTarget(packageName = "com.example.editor", isDefault = true, sortOrder = 4),
                        BackupTarget(
                            packageName = "com.example.browser",
                            activityName = "com.example.browser.ViewActivity",
                            customOverrideMime = "text/plain",
                            customForwardMode = ForwardActionMode.FORCE_SEND.name,
                            sortOrder = 9
                        )
                    )
                ),
                BackupRule(
                    name = "导入链接",
                    category = MatchCategory.URL_SCHEME.name,
                    pattern = "magnet"
                )
            )
        )

        assertEquals(2, imported)
        val all = repository.getAllRulesOnce()
        assertEquals(11, all.size)
        assertEquals(9, all.count { it.rule.isPreset })

        val notes = all.single { it.rule.name == "导入笔记" }
        assertFalse(notes.rule.isPreset)
        assertEquals(MatchCategory.EXTENSION.name, notes.rule.matchCategory)
        assertEquals(
            listOf("com.example.editor", "com.example.browser"),
            notes.sortedTargets.map { it.packageName }
        )
        assertTrue(notes.sortedTargets.first().isDefault)
        assertEquals(listOf(0, 1), notes.sortedTargets.map { it.sortOrder })
        assertEquals(
            ForwardActionMode.FORCE_SEND.name,
            notes.sortedTargets.last().customForwardMode
        )

        val link = all.single { it.rule.name == "导入链接" }
        assertEquals(MatchCategory.URL_SCHEME.name, link.rule.matchCategory)
        assertTrue(link.targets.isEmpty())
    }

    @Test
    fun `importing the same backup twice skips identical rules`() = runTest {
        val backup = listOf(
            BackupRule(
                name = "重复导入",
                category = MatchCategory.SHARE_ACTION.name,
                pattern = "text/plain"
            )
        )

        assertEquals(1, repository.importRules(backup))
        assertEquals(0, repository.importRules(backup))

        val all = repository.getAllRulesOnce()
        assertEquals(1, all.size)
        assertTrue(all.single().rule.name == "重复导入" && !all.single().rule.isPreset)
    }

    @Test
    fun `import preview counts existing and repeated duplicates without writing`() = runTest {
        val existing = BackupRule(
            name = "已存在规则",
            category = MatchCategory.EXTENSION.name,
            pattern = "md"
        )
        val fresh = BackupRule(
            name = "新规则",
            category = MatchCategory.URL_SCHEME.name,
            pattern = "magnet"
        )

        assertEquals(1, repository.importRules(listOf(existing)))

        val plan = repository.planImport(listOf(existing, fresh, fresh))

        assertEquals(1, plan.uniqueRules.size)
        assertEquals("新规则", plan.uniqueRules.single().name)
        assertEquals(2, plan.duplicates)
        assertEquals(1, repository.getAllRulesOnce().size)
    }

    @Test
    fun `importing the same backup after disabling a rule is still skipped`() = runTest {
        val backup = listOf(
            BackupRule(
                name = "停用后重复导入",
                category = MatchCategory.SHARE_ACTION.name,
                pattern = "text/plain"
            )
        )

        assertEquals(1, repository.importRules(backup))
        val importedRule = repository.getAllRulesOnce().single().rule
        repository.updateRule(importedRule.copy(enabled = false))

        assertEquals(0, repository.importRules(backup))

        val all = repository.getAllRulesOnce()
        assertEquals(1, all.size)
        assertFalse(all.single().rule.enabled)
    }

    @Test
    fun `a disabled backup does not duplicate an enabled existing rule`() = runTest {
        val backup = BackupRule(
            name = "启用状态不同",
            category = MatchCategory.EXTENSION.name,
            pattern = "md",
            enabled = true
        )

        assertEquals(1, repository.importRules(listOf(backup)))
        assertEquals(
            0,
            repository.importRules(listOf(backup.copy(enabled = false)))
        )

        val all = repository.getAllRulesOnce()
        assertEquals(1, all.size)
        assertTrue(all.single().rule.enabled)
    }

    @Test
    fun `importing a rule identical to an existing rule is skipped`() = runTest {
        repository.createRule(
            OpenRuleEntity(
                name = "已有规则",
                matchCategory = MatchCategory.EXTENSION.name,
                matchPattern = "md",
                createdAt = 10_000
            )
        )

        val imported = repository.importRules(
            listOf(
                BackupRule(
                    name = "已有规则",
                    category = MatchCategory.EXTENSION.name,
                    pattern = "md"
                )
            )
        )

        assertEquals(0, imported)
        assertEquals(1, repository.getAllRulesOnce().size)
    }

    @Test
    fun `importing a rule with different content or targets still appends`() = runTest {
        val base = BackupRule(
            name = "可变规则",
            category = MatchCategory.EXTENSION.name,
            pattern = "md",
            targets = listOf(BackupTarget(packageName = "com.example.one"))
        )

        assertEquals(1, repository.importRules(listOf(base)))
        assertEquals(1, repository.importRules(listOf(base.copy(pattern = "txt"))))
        assertEquals(
            1,
            repository.importRules(
                listOf(
                    base.copy(
                        targets = listOf(BackupTarget(packageName = "com.example.two"))
                    )
                )
            )
        )
        assertEquals(3, repository.getAllRulesOnce().size)
    }

    @Test
    fun `rule enabled state persists through updates`() = runTest {
        val ruleId = repository.createRule(customRule("toggle"))
        val rule = repository.observeRuleById(ruleId).first()!!.rule
        assertTrue(rule.enabled)

        repository.updateRule(rule.copy(enabled = false))
        assertFalse(repository.observeRuleById(ruleId).first()!!.rule.enabled)

        repository.updateRule(rule.copy(enabled = true))
        assertTrue(repository.observeRuleById(ruleId).first()!!.rule.enabled)
    }

    @Test
    fun `imported rules keep the disabled state`() = runTest {
        repository.importRules(
            listOf(
                BackupRule(
                    name = "停用规则",
                    category = MatchCategory.SHARE_ACTION.name,
                    pattern = "text/plain",
                    enabled = false
                )
            )
        )

        assertFalse(repository.getAllRulesOnce().single().rule.enabled)
    }

    @Test
    fun `duplicating a rule copies targets overrides and default state`() = runTest {
        val ruleId = repository.createRule(customRule("图片"))
        repository.addAppToRule(
            ruleId,
            "com.example.default",
            activityName = "com.example.default.Open",
            customOverrideMime = "image/png",
            customForwardMode = ForwardActionMode.FORCE_VIEW.name,
            setAsDefault = true
        )
        repository.addAppToRule(ruleId, "com.example.other")
        repository.updateRule(
            repository.observeRuleById(ruleId).first()!!.rule.copy(autoLaunch = true)
        )

        val copyId = repository.duplicateRule(ruleId)!!
        val copy = db.anyOpenDao().getRuleByIdOnce(copyId)!!

        assertEquals("图片 副本", copy.rule.name)
        assertFalse(copy.rule.enabled)
        assertFalse(copy.rule.isPreset)
        assertTrue(copy.rule.autoLaunch)
        assertEquals(
            listOf("com.example.default", "com.example.other"),
            copy.sortedTargets.map { it.packageName }
        )
        val defaultTarget = copy.sortedTargets.first()
        assertTrue(defaultTarget.isDefault)
        assertEquals("com.example.default.Open", defaultTarget.activityName)
        assertEquals("image/png", defaultTarget.customOverrideMime)
        assertEquals(ForwardActionMode.FORCE_VIEW.name, defaultTarget.customForwardMode)
        assertEquals(listOf(0, 1), copy.sortedTargets.map { it.sortOrder })
    }

    @Test
    fun `duplicating twice numbers the copy names`() = runTest {
        val ruleId = repository.createRule(customRule("图片"))

        repository.duplicateRule(ruleId)
        val secondCopyId = repository.duplicateRule(ruleId)!!

        assertEquals(
            "图片 副本 2",
            repository.observeRuleById(secondCopyId).first()!!.rule.name
        )
        assertEquals(3, repository.getAllRulesOnce().size)
    }

    private fun historyEntry(index: Int) = OpenHistoryEntity(
        displayName = "entry-$index",
        uriString = "content://docs/$index",
        mimeType = "text/plain",
        sourceAction = "VIEW",
        targetPackageName = "com.rt334.anyopen.target",
        targetAppName = "Target",
        matchedRuleName = "rule",
        timestamp = index.toLong()
    )

    private fun customRule(name: String, createdAt: Long = 10_000) = OpenRuleEntity(
        name = name,
        matchCategory = MatchCategory.EXTENSION.name,
        matchPattern = "txt",
        createdAt = createdAt
    )

    private fun target(
        id: Long,
        sortOrder: Int = 0,
        addedAt: Long = 0,
        isDefault: Boolean = false,
        customOverrideMime: String = "",
        customForwardMode: String = ""
    ) = RuleTargetAppEntity(
        id = id,
        ruleId = 99,
        packageName = "com.rt334.anyopen.target$id",
        sortOrder = sortOrder,
        addedAt = addedAt,
        isDefault = isDefault,
        customOverrideMime = customOverrideMime,
        customForwardMode = customForwardMode
    )
}
