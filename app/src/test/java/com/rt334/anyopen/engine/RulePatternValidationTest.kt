package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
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

    @Test
    fun `compound extension is reported as unmatchable`() {
        assertEquals(
            listOf("tar.gz"),
            RulePatternValidation.unmatchableExtensionTokens("tar.gz")
        )
    }

    @Test
    fun `simple extensions and wildcard are accepted`() {
        assertTrue(
            RulePatternValidation.unmatchableExtensionTokens(
                "md, 7z, .png, *"
            ).isEmpty()
        )
    }

    @Test
    fun `punctuation and overlong extensions are reported`() {
        assertEquals(
            listOf("foo/bar", "my_ext", "colon:name", "abcdefghijk"),
            RulePatternValidation.unmatchableExtensionTokens(
                "foo/bar, my_ext, colon:name, abcdefghijk"
            )
        )
    }

    @Test
    fun `extension lists only report the invalid tokens`() {
        assertEquals(
            listOf("tar.gz"),
            RulePatternValidation.unmatchableExtensionTokens("md, tar.gz, zip")
        )
    }

    @Test
    fun `blank extension patterns report nothing`() {
        assertTrue(RulePatternValidation.unmatchableExtensionTokens(" , ; ").isEmpty())
    }

    @Test
    fun `category helper flags mime and share rules only for bad tokens`() {
        assertTrue(
            RulePatternValidation.isPatternUnmatchable(MatchCategory.MIME_TYPE, "image")
        )
        assertTrue(
            RulePatternValidation.isPatternUnmatchable(MatchCategory.MIME_TYPE, "image/png, video")
        )
        assertTrue(
            RulePatternValidation.isPatternUnmatchable(MatchCategory.SHARE_ACTION, "text")
        )
        assertTrue(
            !RulePatternValidation.isPatternUnmatchable(MatchCategory.MIME_TYPE, "image/png, */*")
        )
        assertTrue(
            !RulePatternValidation.isPatternUnmatchable(MatchCategory.SHARE_ACTION, "text/plain")
        )
    }

    @Test
    fun `category helper flags unmatchable extensions only`() {
        assertTrue(
            RulePatternValidation.isPatternUnmatchable(MatchCategory.EXTENSION, "md, tar.gz")
        )
        assertTrue(
            !RulePatternValidation.isPatternUnmatchable(MatchCategory.EXTENSION, "md, .PNG, 7z")
        )
        assertTrue(
            !RulePatternValidation.isPatternUnmatchable(MatchCategory.EXTENSION, "*")
        )
    }

    @Test
    fun `url scheme rules are never flagged`() {
        assertTrue(
            !RulePatternValidation.isPatternUnmatchable(
                MatchCategory.URL_SCHEME,
                "image, tar.gz, whatever@host:8080"
            )
        )
    }
}
