package com.rt334.anyopen.ui

/**
 * Copy for the app library's result summary and its actionable empty state.
 *
 * The library can hold every app on the device, so the count line follows the
 * active search/filter instead of repeating the raw scan size. Wording lives
 * here so the summary and empty state stay consistent as filters are added.
 */
object AppLibrarySummary {

    fun describe(totalCount: Int, visibleCount: Int, assignedCount: Int): String {
        val scope = if (visibleCount == totalCount) {
            "共 $totalCount 个应用"
        } else {
            "已显示 $visibleCount / $totalCount 个应用"
        }
        return if (assignedCount > 0) {
            "$scope · $assignedCount 个已绑定打开方式"
        } else {
            scope
        }
    }

    fun emptyMessage(query: String, filterLabel: String?): String {
        val trimmedQuery = query.trim()
        val trimmedFilter = filterLabel?.trim()?.takeIf { it.isNotEmpty() }
        return when {
            trimmedQuery.isNotEmpty() && trimmedFilter != null ->
                "「$trimmedFilter」里没有匹配「$trimmedQuery」的应用"
            trimmedQuery.isNotEmpty() -> "没有匹配「$trimmedQuery」的应用"
            trimmedFilter != null -> "「$trimmedFilter」下暂无可显示的应用"
            else -> "暂无可显示的应用"
        }
    }
}
