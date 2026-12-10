package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.RuleWithTargets

/**
 * Pure filter behind the rules list's "only disabled" toggle.
 *
 * Disabled rules stay visible by default because they keep their targets and
 * can be re-enabled later; the toggle exists purely to find the ones that are
 * currently inactive.
 */
object RuleVisibilityFilter {

    fun filter(rules: List<RuleWithTargets>, onlyDisabled: Boolean): List<RuleWithTargets> =
        if (onlyDisabled) rules.filter { !it.rule.enabled } else rules
}
