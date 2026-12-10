package com.rt334.anyopen.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryClearPromptTest {

    @Test
    fun `without a query the prompt only mentions the total`() {
        assertEquals(
            "将删除全部 5 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 5, filteredCount = 5, hasQuery = false)
        )
    }

    @Test
    fun `active query reports both filtered and total counts`() {
        assertEquals(
            "将删除全部 5 条历史记录（当前搜索显示 2 条），且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 5, filteredCount = 2, hasQuery = true)
        )
    }

    @Test
    fun `query matching every entry falls back to the total only`() {
        assertEquals(
            "将删除全部 3 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 3, filteredCount = 3, hasQuery = true)
        )
    }

    @Test
    fun `single entry keeps the same wording`() {
        assertEquals(
            "将删除全部 1 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 1, filteredCount = 1, hasQuery = false)
        )
    }

    @Test
    fun `stale filtered count without a query is ignored`() {
        assertEquals(
            "将删除全部 4 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 4, filteredCount = 1, hasQuery = false)
        )
    }
}
