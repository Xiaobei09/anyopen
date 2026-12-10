package com.rt334.anyopen.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RulePatternValidationTest {

    @Test
    fun `bare mime type is reported as unmatchable`() {
        assertEquals(listOf("image"), RulePatternValidation.unmatchableMimeTokens("image"))
    }

    @Test
    fun `valid mime types and wildcards are accepted`() {
        assertTrue(
            RulePatternValidation.unmatchableMimeTokens(
                "image/*, text/plain, */*, *"
            ).isEmpty()
        )
    }

    @Test
    fun `mixed lists only report the invalid tokens`() {
        assertEquals(
            listOf("video"),
            RulePatternValidation.unmatchableMimeTokens("video, image/png")
        )
    }

    @Test
    fun `tokens are lowercased before reporting`() {
        assertEquals(
            listOf("image"),
            RulePatternValidation.unmatchableMimeTokens("IMAGE")
        )
    }

    @Test
    fun `blank patterns report nothing`() {
        assertTrue(RulePatternValidation.unmatchableMimeTokens(" , ; ").isEmpty())
    }
}
