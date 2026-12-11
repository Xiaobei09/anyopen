package com.rt334.anyopen.ui

/**
 * Collapse bookkeeping for the dated history list.
 *
 * Folding is only a browsing preference: while a search query is active every
 * group is shown expanded so no matching row can hide behind a collapsed
 * header. Clearing the query restores the user's saved folds.
 */
object HistoryFoldState {

    fun toggle(collapsedDays: List<String>, dayKey: String): List<String> =
        if (dayKey in collapsedDays) {
            collapsedDays - dayKey
        } else {
            collapsedDays + dayKey
        }

    /**
     * Search results always win over stored folds. The stored list is left
     * untouched so clearing the query brings the previous layout back.
     */
    fun isCollapsed(
        collapsedDays: List<String>,
        dayKey: String,
        isSearching: Boolean
    ): Boolean = !isSearching && dayKey in collapsedDays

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
