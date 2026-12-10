package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryRuleDraftTest {

    private fun entry(
        uri: String,
        sourceAction: String = "VIEW",
        mimeType: String = "text/plain",
        displayName: String = "示例内容"
    ) = OpenHistoryEntity(
        displayName = displayName,
        uriString = uri,
        mimeType = mimeType,
        sourceAction = sourceAction,
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = "原生打开"
    )

    @Test
    fun `web link becomes a host rule`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry("https://github.com/rt334/anyopen/pull/1?tab=files#diff")
        )

        assertEquals(MatchCategory.URL_SCHEME, draft?.category)
        assertEquals("github.com", draft?.pattern)
        assertEquals("打开 github.com 链接", draft?.name)
    }

    @Test
    fun `web link strips userinfo and port from the host`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry("https://user@Example.COM:8443/path")
        )

        assertEquals("example.com", draft?.pattern)
    }

    @Test
    fun `custom scheme becomes a scheme rule`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry("magnet:?xt=urn:btih:0123456789abcdef")
        )

        assertEquals(MatchCategory.URL_SCHEME, draft?.category)
        assertEquals("magnet", draft?.pattern)
        assertEquals("打开 magnet: 链接", draft?.name)
    }

    @Test
    fun `document with an extension becomes an extension rule`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "content://com.example.provider/document/42",
                mimeType = "text/markdown",
                displayName = "notes.md"
            )
        )

        assertEquals(MatchCategory.EXTENSION, draft?.category)
        assertEquals("md", draft?.pattern)
        assertEquals("打开 .md 文件", draft?.name)
    }

    @Test
    fun `document without an extension falls back to its mime type`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "content://com.example.provider/document/42",
                mimeType = "application/pdf",
                displayName = "扫描件"
            )
        )

        assertEquals(MatchCategory.MIME_TYPE, draft?.category)
        assertEquals("application/pdf", draft?.pattern)
        assertEquals("打开 application/pdf 文件", draft?.name)
    }

    @Test
    fun `mime parameters are stripped before drafting`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "content://com.example.provider/document/42",
                mimeType = "application/pdf; charset=binary",
                displayName = "扫描件"
            )
        )

        assertEquals("application/pdf", draft?.pattern)
    }

    @Test
    fun `share uses the reported mime type`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "content://com.example.provider/image/7",
                sourceAction = "SEND",
                mimeType = "image/png",
                displayName = "screenshot.png"
            )
        )

        assertEquals(MatchCategory.SHARE_ACTION, draft?.category)
        assertEquals("image/png", draft?.pattern)
        assertEquals("分享 image/png 内容", draft?.name)
    }

    @Test
    fun `share with a wildcard mime falls back to the file extension`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "content://com.example.provider/document/42",
                sourceAction = "SEND_MULTI",
                mimeType = "*/*",
                displayName = "archive.zip"
            )
        )

        assertEquals(MatchCategory.EXTENSION, draft?.category)
        assertEquals("zip", draft?.pattern)
        assertEquals("分享 .zip 文件", draft?.name)
    }

    @Test
    fun `text share without a uri still drafts the text mime`() {
        val draft = HistoryRuleDraftBuilder.from(
            entry(
                uri = "这是一段分享正文，包含空格",
                sourceAction = "SEND",
                mimeType = "text/plain",
                displayName = "分享文本"
            )
        )

        assertEquals(MatchCategory.SHARE_ACTION, draft?.category)
        assertEquals("text/plain", draft?.pattern)
    }

    @Test
    fun `entry without uri extension or concrete mime has no draft`() {
        assertNull(
            HistoryRuleDraftBuilder.from(
                entry(
                    uri = "无附加 URI",
                    sourceAction = "SEND",
                    mimeType = "*/*",
                    displayName = "未知内容"
                )
            )
        )
    }

    @Test
    fun `uppercase web scheme is normalized`() {
        val draft = HistoryRuleDraftBuilder.from(entry("HTTPS://GitHub.com/rt334"))

        assertEquals(MatchCategory.URL_SCHEME, draft?.category)
        assertEquals("github.com", draft?.pattern)
    }
}
