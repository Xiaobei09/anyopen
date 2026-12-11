package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.RuleWithTargets

/**
 * Filters the rule picker used when assigning one app to opening methods.
 *
 * The search deliberately ignores targets already bound to a rule: the user is
 * choosing a rule, not looking for the selected app inside other rules. The
 * optional assigned filter then narrows the list to the rules that already
 * contain this package, so existing bindings can be reviewed and removed.
 */
object RuleAssignmentFilter {

    fun filter(
        rules: List<RuleWithTargets>,
        appPackage: String,
        query: String,
        onlyAssigned: Boolean
    ): List<RuleWithTargets> {
        val searched = RuleQueryFilter.filter(
            rules = rules,
            query = query,
            includeTargets = false
        )
        if (!onlyAssigned) return searched
        return searched.filter { item ->
            item.targets.any { it.packageName == appPackage }
        }
    }

    /** Number of rules that already contain [appPackage], counted once per rule. */
    fun assignedCount(rules: List<RuleWithTargets>, appPackage: String): Int =
        rules.count { item ->
            item.targets.any { it.packageName == appPackage }
        }
}
