package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets

/**
 * Detects rules that already match the same pattern in the same category.
 *
 * Patterns are compared through [MatchPatternTokens], so case differences,
 * separators, token order and a leading dot on extensions are ignored (`md,
 * markdown` conflicts with `.Markdown; md`) while an extension rule and a MIME
 * rule with the same text do not.
 */
object RuleConflictDetector {

    fun findConflict(
        category: MatchCategory,
        pattern: String,
        rules: List<RuleWithTargets>,
        excludingRuleId: Long? = null
    ): RuleWithTargets? {
        val normalized = normalize(pattern)
        if (normalized.isEmpty()) return null
        return rules.firstOrNull { item ->
            item.rule.id != excludingRuleId &&
                item.rule.categoryEnum() == category &&
                normalize(item.rule.matchPattern) == normalized
        }
    }

    fun normalize(pattern: String): String =
        MatchPatternTokens.parse(pattern).sorted().joinToString(",")
}
