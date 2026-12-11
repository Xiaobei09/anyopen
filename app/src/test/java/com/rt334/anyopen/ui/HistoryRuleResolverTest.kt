package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryRuleResolverTest {

    private fun entry(
        matchedRuleName: String = "网页链接",
        matchedRuleId: Long = 0L
    ) = OpenHistoryEntity(
        displayName = "示例",
        uriString = "https://example.com",
        mimeType = "text/uri-list",
        sourceAction = "VIEW",
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = matchedRuleName,
        matchedRuleId = matchedRuleId
    )

    private fun rule(id: Long, name: String) =
        rule(id = id, category = MatchCategory.URL_SCHEME, pattern = "https", name = name)

    @Test
    fun `rule id wins when two rules share a name`() {
        val rules = listOf(rule(1, "网页链接"), rule(2, "网页链接"))

        assertEquals(2L, HistoryRuleResolver.resolve(entry(matchedRuleId = 2), rules))
    }

    @Test
    fun `rule id resolves after the rule is renamed`() {
        val rules = listOf(rule(3, "新的名称"))

        assertEquals(3L, HistoryRuleResolver.resolve(entry(matchedRuleId = 3), rules))
    }

    @Test
    fun `legacy entry resolves when its name is unique`() {
        val rules = listOf(rule(1, "网页链接"), rule(2, "图片"))

        assertEquals(1L, HistoryRuleResolver.resolve(entry(), rules))
    }

    @Test
    fun `legacy entry with a duplicated name is ambiguous`() {
        val rules = listOf(rule(1, "网页链接"), rule(2, "网页链接"))

        assertNull(HistoryRuleResolver.resolve(entry(), rules))
    }

    @Test
    fun `deleted rule id does not fall back to a same named rule`() {
        val rules = listOf(rule(5, "网页链接"))

        assertNull(HistoryRuleResolver.resolve(entry(matchedRuleId = 4), rules))
    }

    @Test
    fun `blank names and empty rule lists resolve to nothing`() {
        assertNull(HistoryRuleResolver.resolve(entry(matchedRuleName = ""), listOf(rule(1, "网页链接"))))
        assertNull(HistoryRuleResolver.resolve(entry(), emptyList()))
    }

    @Test
    fun `display name follows the linked rule after a rename`() {
        val displayName = HistoryRuleResolver.displayName(
            entry(matchedRuleName = "旧名称", matchedRuleId = 3),
            mapOf(3L to "新的名称")
        )

        assertEquals("新的名称", displayName)
    }

    @Test
    fun `display name keeps the stored name when the linked rule is gone`() {
        val displayName = HistoryRuleResolver.displayName(
            entry(matchedRuleName = "旧名称", matchedRuleId = 4),
            mapOf(3L to "新的名称")
        )

        assertEquals("旧名称", displayName)
    }

    @Test
    fun `legacy entry keeps its stored display name`() {
        val displayName = HistoryRuleResolver.displayName(
            entry(),
            mapOf(1L to "新的名称")
        )

        assertEquals("网页链接", displayName)
    }
}
