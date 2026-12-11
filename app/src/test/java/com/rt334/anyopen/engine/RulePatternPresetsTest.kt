package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePatternPresetsTest {

    @Test
    fun `every category offers usable examples`() {
        MatchCategory.entries.forEach { category ->
            assertTrue(
                "${category.name} has no preset",
                RulePatternPresets.suggestions(category).isNotEmpty()
            )
        }
        assertEquals(
            listOf("md", "txt", "json", "log", "pdf", "zip"),
            RulePatternPresets.suggestions(MatchCategory.EXTENSION)
        )
    }

    @Test
    fun `blank pattern becomes the tapped token`() {
        assertEquals(
            "md",
            RulePatternPresets.appendToken("", " md ")
        )
    }

    @Test
    fun `existing tokens are kept and the new one is appended`() {
        assertEquals(
            "md, txt, json",
            RulePatternPresets.appendToken("md, txt", "json")
        )
    }

    @Test
    fun `duplicate tokens are not appended again`() {
        assertEquals(
            "MD, txt",
            RulePatternPresets.appendToken("MD, txt", "md")
        )
        assertEquals(
            ".md; txt",
            RulePatternPresets.appendToken(".md; txt", "md")
        )
    }

    @Test
    fun `blank tokens leave the pattern untouched`() {
        assertEquals("md, txt", RulePatternPresets.appendToken("md, txt", "  "))
    }
}
