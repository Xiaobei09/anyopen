package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleVisibilityFilterTest {

    private val markdown = rule(
        id = 1,
        category = MatchCategory.EXTENSION,
        pattern = "md",
        name = "Markdown"
    )
    private val disabledImage = rule(
        id = 2,
        category = MatchCategory.MIME_TYPE,
        pattern = "image/*",
        name = "图片",
        enabled = false
    )
    private val disabledArchive = rule(
        id = 3,
        category = MatchCategory.EXTENSION,
        pattern = "zip",
        name = "压缩包",
        enabled = false
    )

    @Test
    fun `toggle off keeps every rule unchanged`() {
        val rules = listOf(markdown, disabledImage, disabledArchive)
        assertEquals(rules, RuleVisibilityFilter.filter(rules, onlyDisabled = false))
    }

    @Test
    fun `toggle on keeps only disabled rules`() {
        val rules = listOf(markdown, disabledImage, disabledArchive)
        assertEquals(
            listOf(disabledImage, disabledArchive),
            RuleVisibilityFilter.filter(rules, onlyDisabled = true)
        )
    }

    @Test
    fun `disabled filter preserves the incoming order`() {
        val rules = listOf(disabledImage, markdown, disabledArchive)
        assertEquals(
            listOf(disabledImage, disabledArchive),
            RuleVisibilityFilter.filter(rules, onlyDisabled = true)
        )
    }

    @Test
    fun `enabled-only lists become empty when filtering disabled`() {
        val rules = listOf(markdown)
        assertTrue(RuleVisibilityFilter.filter(rules, onlyDisabled = true).isEmpty())
    }

    @Test
    fun `empty input stays empty for both toggle states`() {
        val rules = emptyList<com.rt334.anyopen.data.model.RuleWithTargets>()
        assertTrue(RuleVisibilityFilter.filter(rules, onlyDisabled = true).isEmpty())
        assertTrue(RuleVisibilityFilter.filter(rules, onlyDisabled = false).isEmpty())
    }
}
