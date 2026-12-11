package com.rt334.anyopen.ui

/**
 * Collapse bookkeeping for the dated history list.
 *
 * Folding is only a browsing preference: while a search query or a quick date
 * filter is active every group is shown expanded so no matching row can hide
 * behind a collapsed header. Clearing the filter restores the saved folds.
 */
object HistoryFoldState {

    fun toggle(collapsedDays: List<String>, dayKey: String): List<String> =
        if (dayKey in collapsedDays) {
            collapsedDays - dayKey
        } else {
            collapsedDays + dayKey
        }

    /**
     * Filter results always win over stored folds. The stored list is left
     * untouched so clearing the filter brings the previous layout back.
     */
    fun isCollapsed(
        collapsedDays: List<String>,
        dayKey: String,
        isFiltering: Boolean
    ): Boolean = !isFiltering && dayKey in collapsedDays

    /** Day keys for every currently visible group, without duplicates. */
    fun collapseAll(groups: List<HistoryDateGroup>): List<String> =
        groups.map { it.dayKey }.distinct()

    fun allCollapsed(
        groups: List<HistoryDateGroup>,
        collapsedDays: List<String>
    ): Boolean = groups.isNotEmpty() && groups.all { it.dayKey in collapsedDays }

    /**
     * One-tap control: collapse every visible day, or expand everything when
     * the list is already fully collapsed.
     */
    fun bulkToggle(
        groups: List<HistoryDateGroup>,
        collapsedDays: List<String>
    ): List<String> = if (allCollapsed(groups, collapsedDays)) {
        emptyList()
    } else {
        collapseAll(groups)
    }
}
