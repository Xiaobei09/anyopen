package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleHistoryHitsTest {

    private fun entry(
        id: Long,
        matchedRuleName: String,
        timestamp: Long,
        matchedRuleId: Long = 0L,
        displayName: String = "记录 $id"
    ) = OpenHistoryEntity(
        id = id,
        displayName = displayName,
        uriString = "https://example.com/$id",
        mimeType = "text/uri-list",
        sourceAction = "VIEW",
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = matchedRuleName,
        matchedRuleId = matchedRuleId,
        timestamp = timestamp
    )

    @Test
    fun `legacy entries are matched by a unique rule name`() {
        val history = listOf(
            entry(1, "网页链接", 100),
            entry(2, "其他规则", 200),
            entry(3, "网页链接", 300)
        )

        val hits = RuleHistoryHits.recentFor(0L, "网页链接", history)

        assertEquals(listOf(3L, 1L), hits.map { it.id })
    }

    @Test
    fun `hits are ordered newest first`() {
        val history = listOf(
            entry(1, "网页链接", 100, matchedRuleId = 7),
            entry(2, "网页链接", 300, matchedRuleId = 7),
            entry(3, "网页链接", 200, matchedRuleId = 7)
        )

        val hits = RuleHistoryHits.recentFor(7L, "网页链接", history)

        assertEquals(listOf(2L, 3L, 1L), hits.map { it.id })
    }

    @Test
    fun `hit list respects the limit`() {
        val history = (1L..5L).map { entry(it, "网页链接", it * 100, matchedRuleId = 7) }

        val hits = RuleHistoryHits.recentFor(7L, "网页链接", history, limit = 3)

        assertEquals(listOf(5L, 4L, 3L), hits.map { it.id })
    }

    @Test
    fun `blank id and name plus non positive limit return nothing`() {
        val history = listOf(entry(1, "网页链接", 100))

        assertTrue(RuleHistoryHits.recentFor(0L, "", history).isEmpty())
        assertTrue(RuleHistoryHits.recentFor(7L, "网页链接", history, limit = 0).isEmpty())
    }

    @Test
    fun `rules sharing a name only see entries recorded under their own id`() {
        val history = listOf(
            entry(1, "网页链接", 100, matchedRuleId = 7),
            entry(2, "网页链接", 200, matchedRuleId = 8),
            entry(3, "网页链接", 300, matchedRuleId = 7)
        )

        assertEquals(
            listOf(3L, 1L),
            RuleHistoryHits.recentFor(7L, "网页链接", history).map { it.id }
        )
        assertEquals(
            listOf(2L),
            RuleHistoryHits.recentFor(8L, "网页链接", history).map { it.id }
        )
    }

    @Test
    fun `all hits return every match newest first`() {
        val history = (1L..5L).map { entry(it, "网页链接", it * 100, matchedRuleId = 7) }

        assertEquals(
            listOf(5L, 4L, 3L, 2L, 1L),
            RuleHistoryHits.allFor(7L, "网页链接", history).map { it.id }
        )
    }

    @Test
    fun `all hits keep id attribution and legacy name fallback`() {
        val history = listOf(
            entry(1, "网页链接", 100, matchedRuleId = 7),
            entry(2, "网页链接", 200, matchedRuleId = 8),
            entry(3, "网页链接", 300),
            entry(4, "其他规则", 400)
        )

        assertEquals(
            listOf(3L, 1L),
            RuleHistoryHits.allFor(7L, "网页链接", history).map { it.id }
        )
        assertEquals(
            listOf(3L),
            RuleHistoryHits.allFor(0L, "网页链接", history).map { it.id }
        )
    }

    @Test
    fun `all hits are empty for an unknown rule`() {
        val history = listOf(entry(1, "网页链接", 100, matchedRuleId = 7))

        assertTrue(RuleHistoryHits.allFor(8L, "网页链接", history).isEmpty())
        assertTrue(RuleHistoryHits.allFor(0L, "不存在", history).isEmpty())
    }

    @Test
    fun `legacy rows still appear in the matching rule's recent hits`() {
        val history = listOf(
            entry(1, "网页链接", 100),
            entry(2, "网页链接", 200, matchedRuleId = 7),
            entry(3, "其他规则", 300)
        )

        assertEquals(
            listOf(2L, 1L),
            RuleHistoryHits.recentFor(7L, "网页链接", history).map { it.id }
        )
        assertEquals(
            listOf(1L),
            RuleHistoryHits.recentFor(0L, "网页链接", history).map { it.id }
        )
    }
}
