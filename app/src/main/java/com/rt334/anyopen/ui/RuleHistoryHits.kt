package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity

/**
 * Read-only view over the open history for one rule.
 *
 * History rows written since schema v3 store the rule id, so duplicate names
 * and renames still resolve to the rule that handled the request. Legacy rows
 * with id 0 are matched by name; if two rules share that name, the row can
 * appear under both, which is the best attribution the old data allows.
 */
object RuleHistoryHits {

    /** Every entry attributed to the rule, newest first, without a size cap. */
    fun allFor(
        ruleId: Long,
        ruleName: String,
        history: List<OpenHistoryEntity>
    ): List<OpenHistoryEntity> {
        if (ruleId <= 0 && ruleName.isBlank()) return emptyList()
        return history
            .filter { entry ->
                val sameRule = ruleId > 0 && entry.matchedRuleId == ruleId
                val legacyNameMatch = entry.matchedRuleId == 0L &&
                    ruleName.isNotBlank() &&
                    entry.matchedRuleName == ruleName
                sameRule || legacyNameMatch
            }
            .sortedByDescending { it.timestamp }
    }

    fun recentFor(
        ruleId: Long,
        ruleName: String,
        history: List<OpenHistoryEntity>,
        limit: Int = 3
    ): List<OpenHistoryEntity> {
        if (limit <= 0) return emptyList()
        return allFor(ruleId, ruleName, history).take(limit)
    }
}
