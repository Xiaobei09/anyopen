package com.example.engine

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.MatchCategory
import com.example.data.model.OpenRuleEntity
import com.example.data.model.RuleWithTargets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntentEngineTest {

    private fun rule(
        id: Long,
        category: MatchCategory,
        pattern: String,
        sourceAction: String = "ANY",
        isPreset: Boolean = false
    ) = RuleWithTargets(
        rule = OpenRuleEntity(
            id = id,
            name = "rule-$id",
            matchCategory = category.name,
            matchPattern = pattern,
            sourceAction = sourceAction,
            isPreset = isPreset
        ),
        targets = emptyList()
    )

    private fun incoming(
        action: String = Intent.ACTION_VIEW,
        uri: Uri? = Uri.parse("content://docs/notes.md"),
        extension: String = "md",
        mimeType: String = "application/octet-stream",
        scheme: String = "content",
        host: String = "",
        sharedText: String? = null,
        displayName: String = "notes.md"
    ) = IncomingIntentInfo(
        action = action,
        primaryUri = uri,
        extraUris = emptyList(),
        sharedText = sharedText,
        sharedSubject = null,
        displayName = displayName,
        extension = extension,
        mimeType = mimeType,
        scheme = scheme,
        host = host
    )

    @Test
    fun `extension rule wins over wildcard fallback`() {
        val extensionRule = rule(1, MatchCategory.EXTENSION, "md,markdown", "ACTION_VIEW")
        val wildcardRule = rule(2, MatchCategory.MIME_TYPE, "*/*")

        val matches = IntentEngine.matchRules(incoming(), listOf(wildcardRule, extensionRule))

        assertEquals(2, matches.size)
        assertEquals(1L, matches.first().ruleWithTargets.rule.id)
        assertTrue(matches.first().score > matches.last().score)
    }

    @Test
    fun `url host rule beats scheme rule`() {
        val hostRule = rule(1, MatchCategory.URL_SCHEME, "github.com", "ACTION_VIEW")
        val schemeRule = rule(2, MatchCategory.URL_SCHEME, "https", "ACTION_VIEW")
        val https = incoming(
            uri = Uri.parse("https://github.com/openai"),
            extension = "",
            mimeType = "text/uri-list",
            scheme = "https",
            host = "github.com",
            displayName = "github.com/openai"
        )

        val matches = IntentEngine.matchRules(https, listOf(schemeRule, hostRule))

        assertEquals(2, matches.size)
        assertEquals(1L, matches.first().ruleWithTargets.rule.id)
        assertEquals(100, matches.first().score)
        assertEquals(58, matches.last().score)
    }

    @Test
    fun `share rules only match send actions`() {
        val shareRule = rule(1, MatchCategory.SHARE_ACTION, "*/*", "ACTION_SEND")
        val viewOnlyRule = rule(2, MatchCategory.EXTENSION, "png", "ACTION_VIEW")

        val viewed = incoming(
            uri = Uri.parse("content://docs/pic.png"),
            extension = "png",
            mimeType = "image/png",
            displayName = "pic.png"
        )
        assertTrue(
            IntentEngine.matchRules(viewed, listOf(shareRule, viewOnlyRule))
                .none { it.ruleWithTargets.rule.id == 1L }
        )

        val shared = incoming(
            action = Intent.ACTION_SEND,
            uri = Uri.parse("content://docs/pic.png"),
            extension = "png",
            mimeType = "image/png",
            displayName = "pic.png"
        )
        val matches = IntentEngine.matchRules(shared, listOf(shareRule, viewOnlyRule))
        assertEquals(listOf(1L), matches.map { it.ruleWithTargets.rule.id })
    }

    @Test
    fun `source action mismatch is filtered out`() {
        val editOnly = rule(1, MatchCategory.EXTENSION, "md", "ACTION_EDIT")

        assertTrue(IntentEngine.matchRules(incoming(), listOf(editOnly)).isEmpty())
    }

    @Test
    fun `parse incoming file uri extracts extension and mime`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("file:///tmp/notes.md"), "application/octet-stream")
        }

        val info = IntentEngine.parseIncomingIntent(context, intent)

        assertEquals("notes.md", info.displayName)
        assertEquals("md", info.extension)
        assertEquals("application/octet-stream", info.mimeType)
        assertEquals("file", info.scheme)
        assertEquals("VIEW", info.actionShortLabel)
    }

    @Test
    fun `parse share text uses subject as display name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "分享主题")
            putExtra(Intent.EXTRA_TEXT, "第一行内容\n第二行")
        }

        val info = IntentEngine.parseIncomingIntent(context, intent)

        assertEquals("分享主题", info.displayName)
        assertEquals("text/plain", info.mimeType)
        assertEquals("SEND", info.actionShortLabel)
    }

    @Test
    fun `parse send multiple falls back to all clip data uris`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val first = Uri.parse("content://docs/a.png")
        val second = Uri.parse("content://docs/b.png")
        val third = Uri.parse("content://docs/c.png")
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            clipData = ClipData.newRawUri("files", first).apply {
                addItem(ClipData.Item(second))
                addItem(ClipData.Item(third))
            }
        }

        val info = IntentEngine.parseIncomingIntent(context, intent)

        assertEquals(first, info.primaryUri)
        assertEquals(listOf(first, second, third), info.extraUris)
        assertEquals("SEND_MULTI", info.actionShortLabel)
    }

    @Test
    fun `parse send text falls back to clip data text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            clipData = ClipData.newPlainText("text", "来自 ClipData 的内容")
        }

        val info = IntentEngine.parseIncomingIntent(context, intent)

        assertEquals("来自 ClipData 的内容", info.sharedText)
        assertEquals("来自 ClipData 的内容", info.displayName)
    }
}
