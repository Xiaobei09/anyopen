package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.RuleWithTargets

/**
 * Builds the newest successful-open timestamp per rule.
 *
 * New history rows carry the rule id, so renames and duplicate names are safe.
 * Legacy rows (id 0) are attributed only when their stored rule name still
 * matches exactly one existing rule; deleted or ambiguous rules are skipped.
 */
object RuleUsage {

    fun lastUsedByRule(
        rules: List<RuleWithTargets>,
        history: List<OpenHistoryEntity>
    ): Map<Long, Long> {
        if (rules.isEmpty() || history.isEmpty()) return emptyMap()
        val ruleIds = rules.mapTo(mutableSetOf()) { it.rule.id }
        val uniqueIdsByName = rules
            .groupBy { it.rule.name }
            .mapNotNull { (name, matches) ->
                matches.singleOrNull()?.let { name to it.rule.id }
            }
            .toMap()

        val lastUsed = mutableMapOf<Long, Long>()
        history.forEach { entry ->
            if (entry.timestamp <= 0L) return@forEach
            val ruleId = when {
                entry.matchedRuleId > 0L ->
                    entry.matchedRuleId.takeIf { it in ruleIds }
                entry.matchedRuleName.isNotBlank() ->
                    uniqueIdsByName[entry.matchedRuleName]
                else -> null
            } ?: return@forEach
            val previous = lastUsed[ruleId]
            if (previous == null || entry.timestamp > previous) {
                lastUsed[ruleId] = entry.timestamp
            }
        }
        return lastUsed
    }
}
