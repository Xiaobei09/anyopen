package com.rt334.anyopen.engine

import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.incoming
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntentEngineTest {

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

    @Test
    fun `force send keeps every attachment of a multi share`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val first = Uri.parse("content://docs/a.png")
        val second = Uri.parse("content://docs/b.png")
        val third = Uri.parse("content://docs/c.png")
        val shared = incoming(
            action = Intent.ACTION_SEND_MULTIPLE,
            uri = first,
            extension = "png",
            mimeType = "image/png",
            displayName = "a.png",
            sharedText = "周末照片",
            sharedSubject = "旅行",
            extraUris = listOf(first, second, third)
        )

        val result = IntentEngine.dispatchToApp(
            context = context,
            incoming = shared,
            targetPackage = "com.rt334.anyopen.receiver",
            forwardMode = ForwardActionMode.FORCE_SEND
        )

        assertTrue(result.success)
        val started = requireNotNull(shadowOf(context).nextStartedActivity)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, started.action)
        assertEquals(listOf(first, second, third), started.streamUris())
        assertEquals(listOf(first, second, third), started.clipUris())
        assertEquals("周末照片", started.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("旅行", started.getStringExtra(Intent.EXTRA_SUBJECT))
    }

    @Test
    fun `send with several uris upgrades to send multiple`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val first = Uri.parse("content://docs/a.png")
        val second = Uri.parse("content://docs/b.png")
        val shared = incoming(
            action = Intent.ACTION_SEND,
            uri = first,
            extension = "png",
            mimeType = "image/png",
            displayName = "a.png",
            extraUris = listOf(first, second)
        )

        val result = IntentEngine.dispatchToApp(context, shared, "com.rt334.anyopen.receiver")

        assertTrue(result.success)
        val started = requireNotNull(shadowOf(context).nextStartedActivity)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, started.action)
        assertEquals(listOf(first, second), started.streamUris())
        assertEquals(listOf(first, second), started.clipUris())
    }

    @Test
    fun `send without text does not put the uri into extra text`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val photo = Uri.parse("content://docs/photo.png")
        val shared = incoming(
            action = Intent.ACTION_SEND,
            uri = photo,
            extension = "png",
            mimeType = "image/png",
            displayName = "photo.png"
        )

        val result = IntentEngine.dispatchToApp(context, shared, "com.rt334.anyopen.receiver")

        assertTrue(result.success)
        val started = requireNotNull(shadowOf(context).nextStartedActivity)
        assertEquals(Intent.ACTION_SEND, started.action)
        assertNull(started.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(photo, started.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(listOf(photo), started.clipUris())
    }

    @Test
    fun `disabled rules never match and enabled ones still do`() {
        val enabled = rule(1, MatchCategory.EXTENSION, "md")
        val disabled = rule(2, MatchCategory.EXTENSION, "md", enabled = false)

        val matches = IntentEngine.matchRules(incoming(), listOf(disabled, enabled))

        assertEquals(listOf(1L), matches.map { it.ruleWithTargets.rule.id })
        assertTrue(IntentEngine.matchRules(incoming(), listOf(disabled)).isEmpty())
    }

    @Test
    fun `match reasons describe why each category matched`() {
        val web = incoming(
            uri = Uri.parse("https://github.com/rt334"),
            extension = "",
            mimeType = "text/uri-list",
            scheme = "https",
            host = "github.com",
            displayName = "github.com/rt334"
        )
        assertEquals(
            "匹配域名 github.com",
            IntentEngine.matchRules(
                web,
                listOf(rule(1, MatchCategory.URL_SCHEME, "github.com", "ACTION_VIEW"))
            ).single().matchReason
        )

        assertEquals(
            "匹配扩展名 .md",
            IntentEngine.matchRules(
                incoming(),
                listOf(rule(2, MatchCategory.EXTENSION, "md"))
            ).single().matchReason
        )

        val document = incoming(
            uri = Uri.parse("content://docs/a.pdf"),
            extension = "pdf",
            mimeType = "application/pdf",
            displayName = "a.pdf"
        )
        assertEquals(
            "匹配类型 application/pdf",
            IntentEngine.matchRules(
                document,
                listOf(rule(3, MatchCategory.MIME_TYPE, "application/pdf"))
            ).single().matchReason
        )

        val shared = incoming(
            action = Intent.ACTION_SEND,
            uri = Uri.parse("content://docs/pic.png"),
            extension = "png",
            mimeType = "image/png",
            displayName = "pic.png"
        )
        assertEquals(
            "匹配系统分享 (image/png)",
            IntentEngine.matchRules(
                shared,
                listOf(rule(4, MatchCategory.SHARE_ACTION, "image/*", "ACTION_SEND"))
            ).single().matchReason
        )
    }

    private fun Intent.streamUris(): List<Uri> =
        getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()

    private fun Intent.clipUris(): List<Uri> {
        val clip = clipData ?: return emptyList()
        return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    }
}
