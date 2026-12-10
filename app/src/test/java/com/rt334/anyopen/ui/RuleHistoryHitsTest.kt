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
        timestamp = timestamp
    )

    @Test
    fun `only entries handled by the rule are returned`() {
        val history = listOf(
            entry(1, "网页链接", 100),
            entry(2, "其他规则", 200),
            entry(3, "网页链接", 300)
        )

        val hits = RuleHistoryHits.recentFor("网页链接", history)

        assertEquals(listOf(3L, 1L), hits.map { it.id })
    }

    @Test
    fun `hits are ordered newest first`() {
        val history = listOf(
            entry(1, "网页链接", 100),
            entry(2, "网页链接", 300),
            entry(3, "网页链接", 200)
        )

        val hits = RuleHistoryHits.recentFor("网页链接", history)

        assertEquals(listOf(2L, 3L, 1L), hits.map { it.id })
    }

    @Test
    fun `hit list respects the limit`() {
        val history = (1L..5L).map { entry(it, "网页链接", it * 100) }

        val hits = RuleHistoryHits.recentFor("网页链接", history, limit = 3)

        assertEquals(listOf(5L, 4L, 3L), hits.map { it.id })
    }

    @Test
    fun `blank rule name and non positive limit return nothing`() {
        val history = listOf(entry(1, "网页链接", 100))

        assertTrue(RuleHistoryHits.recentFor("", history).isEmpty())
        assertTrue(RuleHistoryHits.recentFor("网页链接", history, limit = 0).isEmpty())
    }
}
