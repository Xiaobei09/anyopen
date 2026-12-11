package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HistoryDateGroupingTest {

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

    @Test
    fun `today yesterday and older days are labelled in order`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 10, 8)),
                entry(2, millis(2026, 12, 9, 23, 30)),
                entry(3, millis(2026, 12, 8, 9))
            ),
            now,
            zone
        )

        assertEquals(listOf("今天", "昨天", "12月8日"), groups.map { it.label })
        assertEquals(listOf(1L, 2L, 3L), groups.flatMap { group -> group.entries.map { it.id } })
    }

    @Test
    fun `entries from the same older day share one dated group`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 8, 18)),
                entry(2, millis(2026, 12, 8, 7)),
                entry(3, millis(2026, 12, 7, 22))
            ),
            now,
            zone
        )

        assertEquals(listOf("12月8日", "12月7日"), groups.map { it.label })
        assertEquals(listOf(1L, 2L), groups[0].entries.map { it.id })
        assertEquals(listOf(3L), groups[1].entries.map { it.id })
    }

    @Test
    fun `dates from an earlier year include the year`() {
        val now = millis(2026, 1, 2, 12)
        val groups = HistoryDateGrouping.group(
            listOf(entry(1, millis(2025, 12, 30, 9))),
            now,
            zone
        )

        assertEquals("2025年12月30日", groups.single().label)
    }

    @Test
    fun `entries on the same day share one group`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 10, 9)),
                entry(2, millis(2026, 12, 10, 7)),
                entry(3, millis(2026, 12, 9, 22))
            ),
            now,
            zone
        )

        assertEquals(2, groups.size)
        assertEquals(listOf(1L, 2L), groups[0].entries.map { it.id })
        assertEquals(listOf(3L), groups[1].entries.map { it.id })
    }

    @Test
    fun `exact midnight still belongs to today`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(entry(1, millis(2026, 12, 10, 0))),
            now,
            zone
        )

        assertEquals("今天", groups.single().label)
    }

    @Test
    fun `year boundary labels the previous year as yesterday`() {
        val now = millis(2027, 1, 1, 0, 30)
        val groups = HistoryDateGrouping.group(
            listOf(entry(1, millis(2026, 12, 31, 23))),
            now,
            zone
        )

        assertEquals("昨天", groups.single().label)
    }

    @Test
    fun `empty history produces no groups`() {
        assertTrue(HistoryDateGrouping.group(emptyList(), millis(2026, 12, 10, 12), zone).isEmpty())
    }

    @Test
    fun `day keys are unique per calendar day`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 10, 9)),
                entry(2, millis(2026, 12, 9, 9)),
                entry(3, millis(2026, 12, 8, 9))
            ),
            now,
            zone
        )

        assertEquals(3, groups.map { it.dayKey }.distinct().size)
    }

    @Test
    fun `day key survives the midnight label rollover`() {
        val entry = entry(1, millis(2026, 12, 9, 20))
        val beforeMidnight = HistoryDateGrouping.group(
            listOf(entry),
            millis(2026, 12, 9, 23),
            zone
        ).single()
        val afterMidnight = HistoryDateGrouping.group(
            listOf(entry),
            millis(2026, 12, 10, 1),
            zone
        ).single()

        assertEquals("今天", beforeMidnight.label)
        assertEquals("昨天", afterMidnight.label)
        assertEquals(beforeMidnight.dayKey, afterMidnight.dayKey)
    }

    @Test
    fun `header label appends the number of rows`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 10, 9)),
                entry(2, millis(2026, 12, 10, 8)),
                entry(3, millis(2026, 12, 9, 22))
            ),
            now,
            zone
        )

        assertEquals(
            listOf("今天 (2)", "昨天 (1)"),
            groups.map(HistoryDateGrouping::headerLabel)
        )
    }

    @Test
    fun `header label keeps the date wording for older days`() {
        val now = millis(2026, 12, 10, 12)
        val groups = HistoryDateGrouping.group(
            listOf(
                entry(1, millis(2026, 12, 8, 9)),
                entry(2, millis(2026, 12, 7, 9))
            ),
            now,
            zone
        )

        assertEquals(
            listOf("12月8日 (1)", "12月7日 (1)"),
            groups.map(HistoryDateGrouping::headerLabel)
        )
    }
}
