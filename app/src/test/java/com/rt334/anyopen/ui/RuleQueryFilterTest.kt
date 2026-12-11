package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import com.rt334.anyopen.testing.testTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleQueryFilterTest {

    private val markdown = rule(
        id = 1,
        category = MatchCategory.EXTENSION,
        pattern = "md,markdown",
        name = "Markdown 笔记"
    )

    private val github = rule(
        id = 2,
        category = MatchCategory.URL_SCHEME,
        pattern = "github.com"
    )

    private val browserRule = rule(
        id = 3,
        category = MatchCategory.MIME_TYPE,
        pattern = "image/*",
        name = "图片查看",
        targets = listOf(
            testTarget(id = 1, ruleId = 3, packageName = "com.example.browser"),
            testTarget(id = 2, ruleId = 3, packageName = "com.example.gallery")
        )
    )

    private val rules = listOf(markdown, github, browserRule)

    @Test
    fun `blank query keeps every rule`() {
        assertEquals(rules, RuleQueryFilter.filter(rules, ""))
        assertEquals(rules, RuleQueryFilter.filter(rules, "   "))
    }

    @Test
    fun `matches rule name case insensitively`() {
        assertEquals(listOf(markdown), RuleQueryFilter.filter(rules, "MARKDOWN"))
    }

    @Test
    fun `matches match pattern and category label`() {
        assertEquals(listOf(github), RuleQueryFilter.filter(rules, "github.com"))
        assertEquals(listOf(github), RuleQueryFilter.filter(rules, "网页与协议"))
        assertEquals(listOf(markdown), RuleQueryFilter.filter(rules, "文件扩展名"))
    }

    @Test
    fun `matches target package name`() {
        assertEquals(listOf(browserRule), RuleQueryFilter.filter(rules, "com.example.browser"))
    }

    @Test
    fun `matches localized app label from the provided map`() {
        val labels = mapOf("com.example.gallery" to "相册")
        assertEquals(listOf(browserRule), RuleQueryFilter.filter(rules, "相册", labels))
    }

    @Test
    fun `every token must match the same rule`() {
        // "markdown" hits the rule name, "browser" only exists on the image rule,
        // so the AND semantics must drop both single-token-only matches.
        assertTrue(RuleQueryFilter.filter(rules, "markdown browser").isEmpty())

        val labels = mapOf("com.example.browser" to "浏览器")
        assertEquals(
            listOf(browserRule),
            RuleQueryFilter.filter(rules, "图片 浏览器", labels)
        )
    }

    @Test
    fun `target fields can be excluded for rule-only pickers`() {
        assertTrue(
            RuleQueryFilter.filter(rules, "com.example.browser", includeTargets = false).isEmpty()
        )
        assertEquals(
            listOf(markdown),
            RuleQueryFilter.filter(rules, "Markdown", includeTargets = false)
        )
    }

    @Test
    fun `no match returns an empty list`() {
        assertTrue(RuleQueryFilter.filter(rules, "no-such-rule").isEmpty())
    }
}
