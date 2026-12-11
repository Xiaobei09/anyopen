package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryQueryFilterTest {

    private fun entry(
        id: Long,
        displayName: String,
        uri: String = "content://com.example.provider/document/$id",
        sourceAction: String = "VIEW",
        mime: String = "text/plain",
        overrideMime: String = "",
        targetPackage: String = "com.example.app",
        targetApp: String = "示例应用",
        ruleName: String = "文本与代码文件",
        matchedRuleId: Long = 0L
    ) = OpenHistoryEntity(
        id = id,
        displayName = displayName,
        uriString = uri,
        mimeType = mime,
        sourceAction = sourceAction,
        targetPackageName = targetPackage,
        targetAppName = targetApp,
        matchedRuleName = ruleName,
        matchedRuleId = matchedRuleId,
        overrideMimeUsed = overrideMime
    )

    private val report = entry(
        id = 1,
        displayName = "季度报告.pdf",
        uri = "content://com.example.provider/document/1",
        mime = "application/pdf",
        overrideMime = "application/pdf",
        targetApp = "文档阅读器",
        targetPackage = "com.example.reader",
        ruleName = "PDF 文档"
    )

    private val photo = entry(
        id = 2,
        displayName = "IMG_20261210.jpg",
        uri = "content://media/external/images/media/42",
        sourceAction = "SEND",
        mime = "image/jpeg",
        targetApp = "相册",
        targetPackage = "com.example.gallery",
        ruleName = "图片查看"
    )

    private val link = entry(
        id = 3,
        displayName = "GitHub 项目页",
        uri = "https://github.com/rt334/anyopen",
        targetApp = "浏览器",
        targetPackage = "com.example.browser",
        ruleName = "网页链接"
    )

    private val entries = listOf(report, photo, link)

    @Test
    fun `blank query keeps every entry`() {
        assertEquals(entries, HistoryQueryFilter.filter(entries, ""))
        assertEquals(entries, HistoryQueryFilter.filter(entries, "   "))
    }

    @Test
    fun `matches display name case insensitively`() {
        assertEquals(listOf(photo), HistoryQueryFilter.filter(entries, "img_2026"))
        assertEquals(listOf(report), HistoryQueryFilter.filter(entries, "季度报告"))
    }

    @Test
    fun `matches original uri`() {
        assertEquals(listOf(link), HistoryQueryFilter.filter(entries, "github.com/rt334"))
        assertEquals(listOf(photo), HistoryQueryFilter.filter(entries, "media/external"))
    }

    @Test
    fun `matches source action and mime type`() {
        assertEquals(listOf(photo), HistoryQueryFilter.filter(entries, "SEND"))
        assertEquals(listOf(report), HistoryQueryFilter.filter(entries, "application/pdf"))
    }

    @Test
    fun `matches target app label or package`() {
        assertEquals(listOf(photo), HistoryQueryFilter.filter(entries, "相册"))
        assertEquals(listOf(link), HistoryQueryFilter.filter(entries, "com.example.browser"))
    }

    @Test
    fun `matches the rule that handled the open`() {
        assertEquals(listOf(report), HistoryQueryFilter.filter(entries, "PDF 文档"))
        assertEquals(listOf(link), HistoryQueryFilter.filter(entries, "网页链接"))
    }

    @Test
    fun `matches the current rule name after a rename`() {
        val renamed = entry(
            id = 4,
            displayName = "季度报告-新版.pdf",
            matchedRuleId = 7L,
            ruleName = "旧规则名"
        )
        val names = mapOf(7L to "新规则名")

        assertEquals(
            listOf(renamed),
            HistoryQueryFilter.filter(listOf(renamed), "新规则名", names)
        )
        assertEquals(
            listOf(renamed),
            HistoryQueryFilter.filter(listOf(renamed), "旧规则名", names)
        )
    }

    @Test
    fun `current rule name does not leak to other entries`() {
        val renamed = entry(
            id = 4,
            displayName = "季度报告-新版.pdf",
            matchedRuleId = 7L,
            ruleName = "旧规则名"
        )
        val other = entry(
            id = 5,
            displayName = "另一份报告.pdf",
            matchedRuleId = 8L,
            ruleName = "别的规则"
        )
        val names = mapOf(7L to "新规则名")

        assertEquals(
            listOf(renamed),
            HistoryQueryFilter.filter(listOf(renamed, other), "新规则名", names)
        )
    }

    @Test
    fun `every token must match the same entry`() {
        assertEquals(listOf(photo), HistoryQueryFilter.filter(entries, "相册 IMG_2026"))
        assertTrue(HistoryQueryFilter.filter(entries, "相册 github").isEmpty())
    }

    @Test
    fun `unmatched query returns an empty list`() {
        assertTrue(HistoryQueryFilter.filter(entries, "不存在的记录").isEmpty())
    }
}
