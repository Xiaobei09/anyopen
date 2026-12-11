package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import com.rt334.anyopen.testing.testTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleAssignmentFilterTest {

    private val browser = "com.example.browser"
    private val gallery = "com.example.gallery"

    private val markdown = rule(
        id = 1,
        category = MatchCategory.EXTENSION,
        pattern = "md,markdown",
        name = "Markdown 笔记",
        targets = listOf(testTarget(id = 1, ruleId = 1, packageName = browser))
    )

    private val github = rule(
        id = 2,
        category = MatchCategory.URL_SCHEME,
        pattern = "github.com",
        name = "GitHub 链接"
    )

    private val images = rule(
        id = 3,
        category = MatchCategory.MIME_TYPE,
        pattern = "image/*",
        name = "图片查看",
        targets = listOf(
            testTarget(id = 2, ruleId = 3, packageName = browser),
            testTarget(id = 3, ruleId = 3, packageName = gallery),
            testTarget(id = 4, ruleId = 3, packageName = browser, activityName = ".Viewer")
        )
    )

    private val sharing = rule(
        id = 4,
        category = MatchCategory.SHARE_ACTION,
        pattern = "text/plain",
        name = "分享纯文本",
        enabled = false,
        targets = listOf(testTarget(id = 5, ruleId = 4, packageName = browser))
    )

    private val rules = listOf(markdown, github, images, sharing)

    @Test
    fun `blank query keeps every rule in order`() {
        assertEquals(rules, RuleAssignmentFilter.filter(rules, browser, "", onlyAssigned = false))
        assertEquals(rules, RuleAssignmentFilter.filter(rules, browser, "   ", onlyAssigned = false))
    }

    @Test
    fun `assigned filter keeps only rules containing the app`() {
        assertEquals(
            listOf(markdown, images, sharing),
            RuleAssignmentFilter.filter(rules, browser, "", onlyAssigned = true)
        )
    }

    @Test
    fun `assigned filter is empty when the app is not bound`() {
        assertTrue(
            RuleAssignmentFilter.filter(rules, "com.example.reader", "", onlyAssigned = true)
                .isEmpty()
        )
    }

    @Test
    fun `assigned filter matches the package exactly`() {
        assertTrue(
            RuleAssignmentFilter.filter(
                rules,
                "com.example.browser.pro",
                "",
                onlyAssigned = true
            ).isEmpty()
        )
    }

    @Test
    fun `search matches rule name and category label`() {
        assertEquals(
            listOf(markdown),
            RuleAssignmentFilter.filter(rules, browser, "MARKDOWN", onlyAssigned = false)
        )
        assertEquals(
            listOf(sharing),
            RuleAssignmentFilter.filter(rules, browser, "系统分享", onlyAssigned = false)
        )
    }

    @Test
    fun `search matches the match pattern`() {
        assertEquals(
            listOf(github),
            RuleAssignmentFilter.filter(rules, browser, "github.com", onlyAssigned = false)
        )
    }

    @Test
    fun `search ignores apps already bound to a rule`() {
        assertTrue(
            RuleAssignmentFilter.filter(rules, browser, browser, onlyAssigned = false)
                .isEmpty()
        )
    }

    @Test
    fun `search and assigned filter compose`() {
        assertEquals(
            listOf(images),
            RuleAssignmentFilter.filter(rules, browser, "图片", onlyAssigned = true)
        )
        assertTrue(
            RuleAssignmentFilter.filter(rules, gallery, "图片 Markdown", onlyAssigned = true)
                .isEmpty()
        )
    }

    @Test
    fun `assigned count counts each rule once`() {
        assertEquals(3, RuleAssignmentFilter.assignedCount(rules, browser))
        assertEquals(1, RuleAssignmentFilter.assignedCount(rules, gallery))
        assertEquals(0, RuleAssignmentFilter.assignedCount(rules, "com.example.reader"))
    }
}
