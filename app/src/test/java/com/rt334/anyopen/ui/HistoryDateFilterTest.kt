package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HistoryDateFilterTest {

    private val zone = TimeZone.getTimeZone("Asia/Shanghai")

    private fun entry(id: Long, millis: Long) = OpenHistoryEntity(
        id = id,
        displayName = "entry-$id",
        uriString = "content://docs/$id",
        mimeType = "text/plain",
        sourceAction = "VIEW",
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = "文本与代码文件",
        timestamp = millis
    )

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }.timeInMillis

    private fun ids(
        entries: List<OpenHistoryEntity>,
        filter: HistoryDateFilter,
        now: Long
    ): List<Long> = HistoryDateFiltering.filter(entries, filter, now, zone).map { it.id }

    @Test
    fun `all keeps every row including zero timestamps`() {
        val entries = listOf(
            entry(1, millis(2026, 12, 10, 8)),
            entry(2, millis(2025, 1, 1, 9)),
            entry(3, 0L)
        )

        assertEquals(listOf(1L, 2L, 3L), ids(entries, HistoryDateFilter.ALL, millis(2026, 12, 10, 12)))
    }

    @Test
    fun `today starts at local midnight`() {
        val entries = listOf(
            entry(1, millis(2026, 12, 10, 0)),
            entry(2, millis(2026, 12, 9, 23, 59)),
            entry(3, millis(2026, 12, 10, 11))
        )

        assertEquals(
            listOf(1L, 3L),
            ids(entries, HistoryDateFilter.TODAY, millis(2026, 12, 10, 12))
        )
    }

    @Test
    fun `week includes today and the previous six days`() {
        val entries = listOf(
            entry(1, millis(2026, 12, 10, 8)),
            entry(2, millis(2026, 12, 4, 0)),
            entry(3, millis(2026, 12, 3, 23, 59))
        )

        assertEquals(
            listOf(1L, 2L),
            ids(entries, HistoryDateFilter.WEEK, millis(2026, 12, 10, 12))
        )
    }

    @Test
    fun `month includes thirty calendar days`() {
        val entries = listOf(
            entry(1, millis(2026, 12, 10, 8)),
            entry(2, millis(2026, 11, 11, 0)),
            entry(3, millis(2026, 11, 10, 23, 59))
        )

        assertEquals(
            listOf(1L, 2L),
            ids(entries, HistoryDateFilter.MONTH, millis(2026, 12, 10, 12))
        )
    }

    @Test
    fun `later today stays in the today window`() {
        val entries = listOf(entry(1, millis(2026, 12, 10, 13)))

        assertEquals(
            listOf(1L),
            ids(entries, HistoryDateFilter.TODAY, millis(2026, 12, 10, 12))
        )
    }

    @Test
    fun `future days are excluded from every window`() {
        val entries = listOf(
            entry(1, millis(2026, 12, 10, 8)),
            entry(2, millis(2026, 12, 11, 0)),
            entry(3, millis(2026, 12, 11, 12))
        )
        val now = millis(2026, 12, 10, 12)

        listOf(HistoryDateFilter.TODAY, HistoryDateFilter.WEEK, HistoryDateFilter.MONTH)
            .forEach { filter -> assertEquals(listOf(1L), ids(entries, filter, now)) }
        assertEquals(listOf(1L, 2L, 3L), ids(entries, HistoryDateFilter.ALL, now))
    }

    @Test
    fun `zero timestamps are excluded from every window`() {
        val entries = listOf(entry(1, 0L))
        val now = millis(2026, 12, 10, 12)

        assertTrue(ids(entries, HistoryDateFilter.TODAY, now).isEmpty())
        assertTrue(ids(entries, HistoryDateFilter.WEEK, now).isEmpty())
        assertTrue(ids(entries, HistoryDateFilter.MONTH, now).isEmpty())
    }

    @Test
    fun `empty input stays empty for every window`() {
        val now = millis(2026, 12, 10, 12)

        HistoryDateFilter.entries.forEach { filter ->
            assertTrue(ids(emptyList(), filter, now).isEmpty())
        }
    }

    @Test
    fun `empty message names both the window and the query`() {
        assertEquals(
            "「今天」没有匹配「报告」的历史记录",
            HistoryDateFiltering.emptyMessage(HistoryDateFilter.TODAY, " 报告 ")
        )
        assertEquals(
            "「近 30 天」没有匹配「周报」的历史记录",
            HistoryDateFiltering.emptyMessage(HistoryDateFilter.MONTH, "周报")
        )
        assertEquals(
            "没有匹配「报告」的历史记录",
            HistoryDateFiltering.emptyMessage(HistoryDateFilter.ALL, " 报告 ")
        )
        assertEquals(
            "「近 7 天」没有历史记录",
            HistoryDateFiltering.emptyMessage(HistoryDateFilter.WEEK, "  ")
        )
        assertEquals(
            "暂无转发记录",
            HistoryDateFiltering.emptyMessage(HistoryDateFilter.ALL, "")
        )
    }
}
