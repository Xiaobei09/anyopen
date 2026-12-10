package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity

/**
 * Read-only view over the open history for one rule.
 *
 * History stores the rule name that handled the request, so the lookup is a
 * name match. Renaming a rule intentionally stops new hits from being linked
 * here instead of silently attributing old opens to a different rule.
 */
object RuleHistoryHits {

    fun recentFor(
        ruleName: String,
        history: List<OpenHistoryEntity>,
        limit: Int = 3
    ): List<OpenHistoryEntity> {
        if (ruleName.isBlank() || limit <= 0) return emptyList()
        return history
            .filter { it.matchedRuleName == ruleName }
            .sortedByDescending { it.timestamp }
            .take(limit)
    }
}
