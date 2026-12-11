package com.rt334.anyopen.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryClearPromptTest {

    @Test
    fun `without a filter the prompt only mentions the total`() {
        assertEquals(
            "将删除全部 5 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 5, filteredCount = 5, hasFilter = false)
        )
    }

    @Test
    fun `active filter reports both filtered and total counts`() {
        assertEquals(
            "将删除全部 5 条历史记录（当前筛选显示 2 条），且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 5, filteredCount = 2, hasFilter = true)
        )
    }

    @Test
    fun `filter matching every entry falls back to the total only`() {
        assertEquals(
            "将删除全部 3 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 3, filteredCount = 3, hasFilter = true)
        )
    }

    @Test
    fun `single entry keeps the same wording`() {
        assertEquals(
            "将删除全部 1 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 1, filteredCount = 1, hasFilter = false)
        )
    }

    @Test
    fun `stale filtered count without a filter is ignored`() {
        assertEquals(
            "将删除全部 4 条历史记录，且无法恢复。",
            HistoryClearPrompt.summary(totalCount = 4, filteredCount = 1, hasFilter = false)
        )
    }

    @Test
    fun `filtered delete is offered only when the filter narrows the list`() {
        assertTrue(HistoryClearPrompt.canDeleteFiltered(5, 2, hasFilter = true))
        assertFalse(HistoryClearPrompt.canDeleteFiltered(5, 5, hasFilter = true))
        assertFalse(HistoryClearPrompt.canDeleteFiltered(5, 0, hasFilter = true))
        assertFalse(HistoryClearPrompt.canDeleteFiltered(5, 2, hasFilter = false))
    }

    @Test
    fun `filtered delete label includes the visible count`() {
        assertEquals("只删当前显示 2 条", HistoryClearPrompt.deleteFilteredLabel(2))
    }
}
