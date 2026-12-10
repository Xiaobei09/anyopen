package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Calendar
import java.util.TimeZone

/** A labelled run of history rows, for example 今天 / 昨天 / 更早. */
data class HistoryDateGroup(val label: String, val entries: List<OpenHistoryEntity>)

/**
 * Splits newest-first history rows into calendar-day runs using the supplied
 * clock and time zone.
 *
 * `java.util.Calendar` is used instead of `java.time` so the grouping also runs
 * on the minSdk 24 devices supported by the app without core-library desugaring.
 */
object HistoryDateGrouping {

    const val LABEL_TODAY = "今天"
    const val LABEL_YESTERDAY = "昨天"
    const val LABEL_EARLIER = "更早"

    fun group(
        entries: List<OpenHistoryEntity>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<HistoryDateGroup> {
        if (entries.isEmpty()) return emptyList()

        val today = dayKey(nowMillis, timeZone)
        val yesterday = dayKey(nowMillis, timeZone, dayOffset = -1)

        val groups = LinkedHashMap<String, MutableList<OpenHistoryEntity>>()
        entries.forEach { entry ->
            val label = when (dayKey(entry.timestamp, timeZone)) {
                today -> LABEL_TODAY
                yesterday -> LABEL_YESTERDAY
                else -> LABEL_EARLIER
            }
            groups.getOrPut(label) { mutableListOf() }.add(entry)
        }
        return groups.map { (label, rows) -> HistoryDateGroup(label, rows) }
    }

    /** Section title with the row count, for example `今天 (3)`. */
    fun headerLabel(group: HistoryDateGroup): String = "${group.label} (${group.entries.size})"

    private fun dayKey(millis: Long, timeZone: TimeZone, dayOffset: Int = 0): Pair<Int, Int> {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            if (dayOffset != 0) add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        return calendar.get(Calendar.YEAR) to calendar.get(Calendar.DAY_OF_YEAR)
    }
}
