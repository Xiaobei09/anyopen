package com.rt334.anyopen.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFoldStateTest {

    private fun group(key: String, label: String = key) =
        HistoryDateGroup(label = label, entries = emptyList(), dayKey = key)

    private val today = group("2026-344", "今天")
    private val yesterday = group("2026-343", "昨天")
    private val older = group("2026-341", "12月8日")

    @Test
    fun `toggle folds an open day`() {
        assertEquals(listOf("2026-344"), HistoryFoldState.toggle(emptyList(), "2026-344"))
    }

    @Test
    fun `toggle expands a folded day`() {
        assertEquals(
            emptyList<String>(),
            HistoryFoldState.toggle(listOf("2026-344"), "2026-344")
        )
    }

    @Test
    fun `toggle leaves other days untouched`() {
        assertEquals(
            listOf("2026-343", "2026-344"),
            HistoryFoldState.toggle(listOf("2026-343"), "2026-344")
        )
    }

    @Test
    fun `stored folds apply while browsing`() {
        assertTrue(
            HistoryFoldState.isCollapsed(
                collapsedDays = listOf("2026-344"),
                dayKey = "2026-344",
                isFiltering = false
            )
        )
        assertFalse(
            HistoryFoldState.isCollapsed(
                collapsedDays = listOf("2026-344"),
                dayKey = "2026-344",
                isFiltering = true
            )
        )
    }

    @Test
    fun `filtering expands days even when every day was folded`() {
        val folded = HistoryFoldState.collapseAll(listOf(today, yesterday, older))

        listOf(today, yesterday, older).forEach { group ->
            assertFalse(
                HistoryFoldState.isCollapsed(folded, group.dayKey, isFiltering = true)
            )
        }
    }

    @Test
    fun `filtering does not erase the stored folds`() {
        val folded = listOf("2026-344", "2026-341")
        HistoryFoldState.isCollapsed(folded, "2026-344", isFiltering = true)
        assertEquals(listOf("2026-344", "2026-341"), folded)
        assertTrue(HistoryFoldState.isCollapsed(folded, "2026-344", isFiltering = false))
    }

    @Test
    fun `collapse all stores every visible day`() {
        assertEquals(
            listOf("2026-344", "2026-343", "2026-341"),
            HistoryFoldState.collapseAll(listOf(today, yesterday, older))
        )
    }

    @Test
    fun `collapse all ignores repeated day keys`() {
        assertEquals(
            listOf("2026-344", "2026-343"),
            HistoryFoldState.collapseAll(listOf(today, today, yesterday))
        )
    }

    @Test
    fun `all collapsed needs at least one visible group`() {
        assertFalse(HistoryFoldState.allCollapsed(emptyList(), emptyList()))
        assertFalse(HistoryFoldState.allCollapsed(emptyList(), listOf("2026-344")))
    }

    @Test
    fun `all collapsed is false while one day stays open`() {
        assertTrue(
            HistoryFoldState.allCollapsed(
                listOf(today, yesterday),
                listOf("2026-344", "2026-343")
            )
        )
        assertFalse(
            HistoryFoldState.allCollapsed(
                listOf(today, yesterday),
                listOf("2026-344")
            )
        )
    }

    @Test
    fun `bulk toggle folds a list with any open day`() {
        assertEquals(
            listOf("2026-344", "2026-343", "2026-341"),
            HistoryFoldState.bulkToggle(
                groups = listOf(today, yesterday, older),
                collapsedDays = listOf("2026-343")
            )
        )
    }

    @Test
    fun `bulk toggle expands when everything is collapsed`() {
        assertEquals(
            emptyList<String>(),
            HistoryFoldState.bulkToggle(
                groups = listOf(today, yesterday, older),
                collapsedDays = listOf("2026-344", "2026-343", "2026-341")
            )
        )
    }

    @Test
    fun `bulk toggle ignores folds from days outside the visible filter`() {
        assertEquals(
            emptyList<String>(),
            HistoryFoldState.bulkToggle(
                groups = listOf(today),
                collapsedDays = listOf("2026-344", "2025-100")
            )
        )
    }
}
