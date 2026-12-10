package com.rt334.anyopen.data.backup

import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import com.rt334.anyopen.testing.testTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RuleBackupTest {

    @Test
    fun `encode and decode round trip preserves rules and targets`() {
        val rules = listOf(
            rule(
                id = 1,
                category = MatchCategory.EXTENSION,
                pattern = "md,markdown",
                name = "Markdown 笔记",
                enabled = false,
                targets = listOf(
                    testTarget(id = 1, ruleId = 1, packageName = "com.example.editor", isDefault = true),
                    testTarget(
                        id = 2,
                        ruleId = 1,
                        packageName = "com.example.browser",
                        activityName = "com.example.browser.ViewActivity",
                        customOverrideMime = "text/plain",
                        customForwardMode = ForwardActionMode.FORCE_SEND.name,
                        sortOrder = 1
                    )
                )
            )
        )

        val decoded = RuleBackupCodec.decode(RuleBackupCodec.encode(rules))

        assertEquals(1, decoded!!.size)
        val backup = decoded.single()
        assertEquals("Markdown 笔记", backup.name)
        assertEquals(MatchCategory.EXTENSION.name, backup.category)
        assertEquals("md,markdown", backup.pattern)
        assertFalse(backup.enabled)
        assertEquals(2, backup.targets.size)
        assertTrue(backup.targets[0].isDefault)
        assertEquals("com.example.editor", backup.targets[0].packageName)
        assertEquals("text/plain", backup.targets[1].customOverrideMime)
        assertEquals(ForwardActionMode.FORCE_SEND.name, backup.targets[1].customForwardMode)
    }

    @Test
    fun `decode rejects malformed or unsupported payloads`() {
        assertNull(RuleBackupCodec.decode("not json"))
        assertNull(RuleBackupCodec.decode("""{"version":99,"rules":[]}"""))
        assertNull(RuleBackupCodec.decode("""{"version":1}"""))
    }

    @Test
    fun `decode falls back on unknown enums and skips invalid entries`() {
        val payload = """
            {
              "version": 1,
              "rules": [
                {"name": "", "pattern": "md", "targets": []},
                {"name": "broken", "pattern": "", "targets": []},
                {
                  "name": "custom",
                  "category": "UNKNOWN",
                  "pattern": "magnet",
                  "forwardMode": "UNKNOWN",
                  "targets": [
                    {"packageName": ""},
                    {"packageName": "com.example.one", "isDefault": true},
                    {"packageName": "com.example.two", "isDefault": true}
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = RuleBackupCodec.decode(payload)

        assertEquals(1, decoded!!.size)
        val backup = decoded.single()
        assertEquals(MatchCategory.MIME_TYPE.name, backup.category)
        assertEquals(ForwardActionMode.KEEP_ORIGINAL.name, backup.forwardMode)
        assertEquals(2, backup.targets.size)
        assertTrue(backup.targets[0].isDefault)
        assertFalse(backup.targets[1].isDefault)
        assertTrue(backup.enabled)
    }

    @Test
    fun `decodeWithReport counts malformed entries`() {
        val payload = """
            {
              "version": 1,
              "rules": [
                "not-an-object",
                {"name": "", "pattern": "md", "targets": []},
                {"name": "broken", "pattern": "", "targets": []},
                {"name": "valid", "category": "EXTENSION", "pattern": "md", "targets": []}
              ]
            }
        """.trimIndent()

        val decoded = RuleBackupCodec.decodeWithReport(payload)

        assertEquals(1, decoded!!.rules.size)
        assertEquals("valid", decoded.rules.single().name)
        assertEquals(3, decoded.skippedEntries)
    }

    @Test
    fun `decodeWithReport reports no skipped entries for a clean backup`() {
        val rules = listOf(rule(id = 1, category = MatchCategory.EXTENSION, pattern = "md"))

        val decoded = RuleBackupCodec.decodeWithReport(RuleBackupCodec.encode(rules))

        assertEquals(1, decoded!!.rules.size)
        assertEquals(0, decoded.skippedEntries)
    }

    @Test
    fun `decodeWithReport rejects unsupported payloads`() {
        assertNull(RuleBackupCodec.decodeWithReport("not json"))
        assertNull(RuleBackupCodec.decodeWithReport("""{"version":99,"rules":[]}"""))
    }

    @Test
    fun `encode and decode round trip preserves alias states`() {
        val rules = listOf(rule(id = 1, category = MatchCategory.EXTENSION, pattern = "md"))

        val decoded = RuleBackupCodec.decodeWithReport(
            RuleBackupCodec.encode(
                rules,
                aliases = mapOf("FILE_VIEW" to true, "FILE_EDIT" to false)
            )
        )

        assertEquals(1, decoded!!.rules.size)
        assertEquals(mapOf("FILE_VIEW" to true, "FILE_EDIT" to false), decoded.aliases)
    }

    @Test
    fun `legacy payloads decode with an empty alias map`() {
        val payload = """
            {
              "version": 1,
              "rules": [{"name": "md", "pattern": "md", "targets": []}]
            }
        """.trimIndent()

        val decoded = RuleBackupCodec.decodeWithReport(payload)

        assertTrue(decoded!!.aliases.isEmpty())
    }

    @Test
    fun `non boolean alias entries are ignored`() {
        val payload = """
            {
              "version": 1,
              "rules": [{"name": "md", "pattern": "md", "targets": []}],
              "aliases": {"FILE_VIEW": true, "WEB_LINK": "yes", "FILE_EDIT": false}
            }
        """.trimIndent()

        val decoded = RuleBackupCodec.decodeWithReport(payload)

        assertEquals(mapOf("FILE_VIEW" to true, "FILE_EDIT" to false), decoded!!.aliases)
    }

    @Test
    fun `encode omits aliases when none are provided`() {
        val payload = RuleBackupCodec.encode(
            listOf(rule(id = 1, category = MatchCategory.EXTENSION, pattern = "md"))
        )

        assertFalse(payload.contains("\"aliases\""))
    }
}
