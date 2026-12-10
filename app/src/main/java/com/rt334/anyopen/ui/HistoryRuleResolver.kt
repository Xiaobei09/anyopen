package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.RuleWithTargets

/**
 * Finds the rule that produced a history entry.
 *
 * New rows carry the rule id, so duplicate names and later renames both keep
 * pointing at the right rule. Rows written before schema v3 have id 0 and can
 * only be linked when their stored name uniquely identifies one rule.
 */
object HistoryRuleResolver {

    fun resolve(
        entry: OpenHistoryEntity,
        rules: List<RuleWithTargets>
    ): Long? {
        if (entry.matchedRuleId > 0) {
            return rules.firstOrNull { it.rule.id == entry.matchedRuleId }?.rule?.id
        }
        if (entry.matchedRuleName.isBlank()) return null
        return rules
            .filter { it.rule.name == entry.matchedRuleName }
            .singleOrNull()
            ?.rule
            ?.id
    }
}
