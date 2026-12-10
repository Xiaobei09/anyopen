package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets
import java.util.Locale

/**
 * Detects rules that already match the same pattern in the same category.
 *
 * Patterns are compared as case-insensitive token sets split on commas,
 * semicolons and whitespace, so `md, markdown` conflicts with `markdown,md`
 * while an extension rule and a MIME rule with the same text do not.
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
        pattern.split(TOKEN_SEPARATOR)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .sorted()
            .joinToString(",")

    private val TOKEN_SEPARATOR = Regex("[,;\\s]+")
}
