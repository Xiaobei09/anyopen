package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryEntryActionsTest {

    private fun entry(
        uri: String,
        sourceAction: String = "VIEW"
    ) = OpenHistoryEntity(
        displayName = "示例内容",
        uriString = uri,
        mimeType = "text/plain",
        sourceAction = sourceAction,
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = "文本与代码文件"
    )

    @Test
    fun `document uri is copyable`() {
        val uri = "content://com.example.provider/document/42"
        assertEquals(uri, HistoryEntryActions.copyText(entry(uri)))
    }

    @Test
    fun `web link with query is copyable`() {
        val uri = "https://github.com/rt334/anyopen/pull/1?tab=files#diff"
        assertEquals(uri, HistoryEntryActions.copyText(entry(uri)))
    }

    @Test
    fun `custom scheme is copyable`() {
        val uri = "magnet:?xt=urn:btih:0123456789abcdef"
        assertEquals(uri, HistoryEntryActions.copyText(entry(uri)))
    }

    @Test
    fun `text share preview is not copyable`() {
        assertNull(HistoryEntryActions.copyText(entry("这是一段分享正文，包含空格", "SEND")))
    }

    @Test
    fun `empty placeholder is not copyable`() {
        assertNull(HistoryEntryActions.copyText(entry("无附加 URI", "SEND")))
    }

    @Test
    fun `blank uri is not copyable`() {
        assertNull(HistoryEntryActions.copyText(entry("   ")))
    }

    @Test
    fun `web link can be reopened`() {
        val uri = "https://example.com/article?id=1"
        assertEquals(uri, HistoryEntryActions.reopenUri(entry(uri)))
    }

    @Test
    fun `custom scheme can be reopened`() {
        val uri = "magnet:?xt=urn:btih:0123456789abcdef"
        assertEquals(uri, HistoryEntryActions.reopenUri(entry(uri)))
    }

    @Test
    fun `content uri is copyable but not reopened`() {
        val uri = "content://com.example.provider/document/42"
        assertEquals(uri, HistoryEntryActions.copyText(entry(uri)))
        assertNull(HistoryEntryActions.reopenUri(entry(uri)))
    }

    @Test
    fun `share entry is never reopened`() {
        assertNull(HistoryEntryActions.reopenUri(entry("https://example.com", "SEND")))
    }
}
