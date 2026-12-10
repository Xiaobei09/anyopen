package com.rt334.anyopen.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
