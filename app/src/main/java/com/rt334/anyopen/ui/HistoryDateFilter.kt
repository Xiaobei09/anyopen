package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import java.util.Calendar
import java.util.TimeZone

/** Quick date windows for the open-history list. */
enum class HistoryDateFilter(val label: String) {
    ALL("全部"),
    TODAY("今天"),
    WEEK("近 7 天"),
    MONTH("近 30 天")
}

/**
 * Limits history rows to the selected rolling calendar-day window.
 *
 * `今天` starts at local midnight and `近 7 天` / `近 30 天` include today plus
 * the previous six / twenty-nine days. Every window ends at the next local
 * midnight, so records dated in the future cannot leak into a past window.
 * The screen passes its minute clock in, so crossing midnight moves the window
 * without a restart. `Calendar` keeps the module compatible with minSdk 24
 * without core-library desugaring.
 */
object HistoryDateFiltering {

    fun filter(
        entries: List<OpenHistoryEntity>,
        filter: HistoryDateFilter,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<OpenHistoryEntity> {
        if (filter == HistoryDateFilter.ALL || entries.isEmpty()) return entries
        val windowStart = windowStart(filter, nowMillis, timeZone)
        val windowEnd = windowEnd(nowMillis, timeZone)
        return entries.filter { it.timestamp >= windowStart && it.timestamp < windowEnd }
    }

    /** Copy shown when the current query / date window has no rows. */
    fun emptyMessage(filter: HistoryDateFilter, query: String): String {
        val trimmed = query.trim()
        return when {
            trimmed.isNotEmpty() && filter != HistoryDateFilter.ALL ->
                "「${filter.label}」没有匹配「$trimmed」的历史记录"
            trimmed.isNotEmpty() -> "没有匹配「$trimmed」的历史记录"
            filter != HistoryDateFilter.ALL -> "「${filter.label}」没有历史记录"
            else -> "暂无转发记录"
        }
    }

    private fun windowStart(
        filter: HistoryDateFilter,
        nowMillis: Long,
        timeZone: TimeZone
    ): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (filter) {
            HistoryDateFilter.TODAY -> Unit
            HistoryDateFilter.WEEK -> calendar.add(Calendar.DAY_OF_YEAR, -6)
            HistoryDateFilter.MONTH -> calendar.add(Calendar.DAY_OF_YEAR, -29)
            HistoryDateFilter.ALL -> return Long.MIN_VALUE
        }
        return calendar.timeInMillis
    }

    private fun windowEnd(nowMillis: Long, timeZone: TimeZone): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }
}
