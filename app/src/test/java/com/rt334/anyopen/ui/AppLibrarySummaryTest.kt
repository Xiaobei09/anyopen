package com.rt334.anyopen.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLibrarySummaryTest {

    @Test
    fun `unfiltered list reports total and assigned counts`() {
        assertEquals(
            "共 120 个应用 · 8 个已绑定打开方式",
            AppLibrarySummary.describe(totalCount = 120, visibleCount = 120, assignedCount = 8)
        )
    }

    @Test
    fun `unfiltered list without bindings omits the assigned suffix`() {
        assertEquals(
            "共 120 个应用",
            AppLibrarySummary.describe(totalCount = 120, visibleCount = 120, assignedCount = 0)
        )
    }

    @Test
    fun `active filter shows visible over total`() {
        assertEquals(
            "已显示 30 / 120 个应用 · 4 个已绑定打开方式",
            AppLibrarySummary.describe(totalCount = 120, visibleCount = 30, assignedCount = 4)
        )
    }

    @Test
    fun `filtered list without bindings still shows the ratio`() {
        assertEquals(
            "已显示 30 / 120 个应用",
            AppLibrarySummary.describe(totalCount = 120, visibleCount = 30, assignedCount = 0)
        )
    }

    @Test
    fun `empty result keeps the filtered ratio`() {
        assertEquals(
            "已显示 0 / 120 个应用",
            AppLibrarySummary.describe(totalCount = 120, visibleCount = 0, assignedCount = 0)
        )
    }

    @Test
    fun `search only names the trimmed query`() {
        assertEquals(
            "没有匹配「reader」的应用",
            AppLibrarySummary.emptyMessage(query = "  reader ", filterLabel = null)
        )
    }

    @Test
    fun `filter only names the filter`() {
        assertEquals(
            "「系统应用」下暂无可显示的应用",
            AppLibrarySummary.emptyMessage(query = "", filterLabel = "系统应用")
        )
    }

    @Test
    fun `search inside a filter names both`() {
        assertEquals(
            "「用户安装」里没有匹配「微信」的应用",
            AppLibrarySummary.emptyMessage(query = "微信", filterLabel = "用户安装")
        )
    }

    @Test
    fun `blank filter label is ignored`() {
        assertEquals(
            "没有匹配「reader」的应用",
            AppLibrarySummary.emptyMessage(query = "reader", filterLabel = "   ")
        )
    }
}
