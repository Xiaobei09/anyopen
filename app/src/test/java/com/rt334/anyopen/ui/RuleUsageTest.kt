package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleUsageTest {

    private fun entry(
        timestamp: Long,
        matchedRuleId: Long = 0L,
        matchedRuleName: String = ""
    ) = OpenHistoryEntity(
        displayName = "记录",
        uriString = "https://example.com",
        mimeType = "text/uri-list",
        sourceAction = "VIEW",
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = matchedRuleName,
        matchedRuleId = matchedRuleId,
        timestamp = timestamp
    )

    private fun rule(id: Long, name: String) =
        rule(id = id, category = MatchCategory.URL_SCHEME, pattern = "https", name = name)

    @Test
    fun `newest hit wins per rule id`() {
        val rules = listOf(rule(1, "网页"), rule(2, "图片"))
        val history = listOf(
            entry(200, matchedRuleId = 1),
            entry(500, matchedRuleId = 1),
            entry(300, matchedRuleId = 2)
        )

        assertEquals(
            mapOf(1L to 500L, 2L to 300L),
            RuleUsage.lastUsedByRule(rules, history)
        )
    }

    @Test
    fun `legacy rows are attributed by a unique rule name`() {
        val rules = listOf(rule(1, "网页"), rule(2, "图片"))
        val history = listOf(
            entry(200, matchedRuleName = "网页"),
            entry(400, matchedRuleName = "网页"),
            entry(300, matchedRuleName = "图片")
        )

        assertEquals(
            mapOf(1L to 400L, 2L to 300L),
            RuleUsage.lastUsedByRule(rules, history)
        )
    }

    @Test
    fun `legacy rows with duplicate names are ambiguous and skipped`() {
        val rules = listOf(rule(1, "网页"), rule(2, "网页"))
        val history = listOf(entry(200, matchedRuleName = "网页"))

        assertTrue(RuleUsage.lastUsedByRule(rules, history).isEmpty())
    }

    @Test
    fun `rule id keeps counting after a rename`() {
        val rules = listOf(rule(7, "新名称"))
        val history = listOf(entry(200, matchedRuleId = 7, matchedRuleName = "旧名称"))

        assertEquals(mapOf(7L to 200L), RuleUsage.lastUsedByRule(rules, history))
    }

    @Test
    fun `deleted rule ids do not fall back to the stored name`() {
        val rules = listOf(rule(8, "网页"))
        val history = listOf(entry(200, matchedRuleId = 7, matchedRuleName = "网页"))

        assertTrue(RuleUsage.lastUsedByRule(rules, history).isEmpty())
    }

    @Test
    fun `blank, zero and empty inputs are ignored`() {
        val rules = listOf(rule(1, "网页"))
        val history = listOf(
            entry(0, matchedRuleId = 1),
            entry(200),
            entry(300, matchedRuleName = "  ")
        )

        assertTrue(RuleUsage.lastUsedByRule(rules, history).isEmpty())
        assertTrue(RuleUsage.lastUsedByRule(emptyList(), history).isEmpty())
        assertTrue(RuleUsage.lastUsedByRule(rules, emptyList()).isEmpty())
    }
}
