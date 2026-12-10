package com.rt334.anyopen.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchPatternTokensTest {

    @Test
    fun `splits on commas semicolons spaces and newlines`() {
        assertEquals(
            listOf("md", "markdown", "txt", "log"),
            MatchPatternTokens.parse("md, markdown;txt\n log")
        )
    }

    @Test
    fun `lowercases and strips a leading dot`() {
        assertEquals(
            listOf("md", "markdown"),
            MatchPatternTokens.parse(".MD, .Markdown")
        )
    }

    @Test
    fun `keeps urls and mime types intact apart from case`() {
        assertEquals(
            listOf("https://github.com", "image/*"),
            MatchPatternTokens.parse("https://GitHub.com, Image/*")
        )
    }

    @Test
    fun `drops empty entries`() {
        assertEquals(listOf("pdf"), MatchPatternTokens.parse(" , ; pdf ,, "))
        assertEquals(emptyList<String>(), MatchPatternTokens.parse("  "))
    }

    @Test
    fun `first returns the leading token or empty`() {
        assertEquals("magnet:?xt=1", MatchPatternTokens.first(" magnet:?xt=1 , https"))
        assertEquals("", MatchPatternTokens.first("   "))
    }
}
