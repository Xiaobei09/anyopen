package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleConflictDetectorTest {

    private val markdown = rule(
        id = 1,
        category = MatchCategory.EXTENSION,
        pattern = "md,markdown",
        name = "Markdown 笔记"
    )

    private val image = rule(
        id = 2,
        category = MatchCategory.MIME_TYPE,
        pattern = "image/*",
        name = "图片查看"
    )

    private val rules = listOf(markdown, image)

    @Test
    fun `identical category and pattern conflicts`() {
        assertEquals(
            markdown,
            RuleConflictDetector.findConflict(MatchCategory.EXTENSION, "md,markdown", rules)
        )
    }

    @Test
    fun `token order spacing and case are ignored`() {
        assertEquals(
            markdown,
            RuleConflictDetector.findConflict(MatchCategory.EXTENSION, " MARKDOWN ; md ", rules)
        )
    }

    @Test
    fun `same pattern in another category does not conflict`() {
        assertNull(RuleConflictDetector.findConflict(MatchCategory.MIME_TYPE, "md,markdown", rules))
        assertNull(RuleConflictDetector.findConflict(MatchCategory.EXTENSION, "image/*", rules))
    }

    @Test
    fun `the rule being edited is excluded`() {
        assertNull(
            RuleConflictDetector.findConflict(
                category = MatchCategory.EXTENSION,
                pattern = "md,markdown",
                rules = rules,
                excludingRuleId = markdown.rule.id
            )
        )
    }

    @Test
    fun `blank or empty pattern never conflicts`() {
        assertNull(RuleConflictDetector.findConflict(MatchCategory.EXTENSION, "  , ; ", rules))
        assertNull(RuleConflictDetector.findConflict(MatchCategory.EXTENSION, "", rules))
    }

    @Test
    fun `leading dot extension conflicts with the plain extension`() {
        val plain = rule(id = 3, category = MatchCategory.EXTENSION, pattern = "txt")
        assertEquals(
            plain,
            RuleConflictDetector.findConflict(MatchCategory.EXTENSION, ".TXT", listOf(plain))
        )
    }

    @Test
    fun `different pattern does not conflict`() {
        assertNull(RuleConflictDetector.findConflict(MatchCategory.EXTENSION, "md", rules))
    }
}
