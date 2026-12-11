package com.rt334.anyopen.ui

/**
 * Builds the confirmation copy shown before clearing the whole open history.
 *
 * The visible list may be filtered, but clearing always removes every stored
 * entry, so the prompt spells out both totals to avoid accidental data loss.
 */
object HistoryClearPrompt {

    /**
     * The filtered bulk delete is only offered when the active search or date
     * window actually narrows the list: deleting every visible entry is the
     * same as clearing all, and an empty hit set has nothing to delete.
     */
    fun canDeleteFiltered(totalCount: Int, filteredCount: Int, hasFilter: Boolean): Boolean =
        hasFilter && filteredCount in 1 until totalCount

    fun deleteFilteredLabel(count: Int): String = "只删当前显示 $count 条"

    fun summary(totalCount: Int, filteredCount: Int, hasFilter: Boolean): String {
        val tail = "且无法恢复。"
        return if (hasFilter && filteredCount < totalCount) {
            "将删除全部 $totalCount 条历史记录（当前筛选显示 $filteredCount 条），$tail"
        } else {
            "将删除全部 $totalCount 条历史记录，$tail"
        }
    }
}
