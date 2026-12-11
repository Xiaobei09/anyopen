package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Calendar
import java.util.TimeZone

/** A labelled run of history rows, for example 今天 / 昨天 / 12月8日. */
data class HistoryDateGroup(
    val label: String,
    val entries: List<OpenHistoryEntity>,
    /** Stable identity for collapse state; unlike the label it survives midnight. */
    val dayKey: String
)

/**
 * Splits newest-first history rows into calendar-day runs using the supplied
 * clock and time zone. Today and yesterday get dedicated labels; older days
 * keep their own date label instead of being folded into a single bucket.
 *
 * `java.util.Calendar` is used instead of `java.time` so the grouping also runs
 * on the minSdk 24 devices supported by the app without core-library desugaring.
 */
object HistoryDateGrouping {

    const val LABEL_TODAY = "今天"
    const val LABEL_YESTERDAY = "昨天"

    fun group(
        entries: List<OpenHistoryEntity>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<HistoryDateGroup> {
        if (entries.isEmpty()) return emptyList()

        val today = dayStamp(nowMillis, timeZone)
        val yesterday = dayStamp(nowMillis, timeZone, dayOffset = -1)

        val rowsByDay = LinkedHashMap<Pair<Int, Int>, MutableList<OpenHistoryEntity>>()
        val stampByDay = HashMap<Pair<Int, Int>, DayStamp>()
        entries.forEach { entry ->
            val stamp = dayStamp(entry.timestamp, timeZone)
            val key = stamp.year to stamp.dayOfYear
            stampByDay[key] = stamp
            rowsByDay.getOrPut(key) { mutableListOf() }.add(entry)
        }
        return rowsByDay.map { (key, rows) ->
            val stamp = stampByDay.getValue(key)
            HistoryDateGroup(
                label = labelFor(stamp, today, yesterday),
                entries = rows,
                dayKey = "${stamp.year}-${stamp.dayOfYear}"
            )
        }
    }

    /** Section title with the row count, for example `今天 (3)`. */
    fun headerLabel(group: HistoryDateGroup): String = "${group.label} (${group.entries.size})"

    private fun labelFor(stamp: DayStamp, today: DayStamp, yesterday: DayStamp): String = when {
        stamp.sameDayAs(today) -> LABEL_TODAY
        stamp.sameDayAs(yesterday) -> LABEL_YESTERDAY
        stamp.year == today.year -> "${stamp.month}月${stamp.dayOfMonth}日"
        else -> "${stamp.year}年${stamp.month}月${stamp.dayOfMonth}日"
    }

    private data class DayStamp(
        val year: Int,
        val month: Int,
        val dayOfMonth: Int,
        val dayOfYear: Int
    ) {
        fun sameDayAs(other: DayStamp): Boolean =
            year == other.year && dayOfYear == other.dayOfYear
    }

    private fun dayStamp(millis: Long, timeZone: TimeZone, dayOffset: Int = 0): DayStamp {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        return DayStamp(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
            dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        )
    }
}
