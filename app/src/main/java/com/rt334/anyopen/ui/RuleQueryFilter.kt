package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.RuleWithTargets
import java.util.Locale

/**
 * Pure search filter for the routes list.
 *
 * The query is split on whitespace and every token must match at least one
 * searchable field: rule name, match pattern, category/forward-mode label,
 * override MIME, or a bound target (package name, activity name, app label).
 * A blank query returns the input untouched, so the category chips and the
 * search box compose without extra branching.
 */
object RuleQueryFilter {

    fun filter(
        rules: List<RuleWithTargets>,
        query: String,
        appLabels: Map<String, String> = emptyMap()
    ): List<RuleWithTargets> {
        val tokens = query.trim()
            .lowercase(Locale.ROOT)
            .split(WHITESPACE)
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return rules

        return rules.filter { item ->
            val haystacks = buildList {
                val rule = item.rule
                add(rule.name)
                add(rule.matchPattern)
                add(rule.categoryEnum().labelZh)
                add(rule.forwardModeEnum().labelZh)
                add(rule.overrideMimeType)
                item.targets.forEach { target ->
                    add(target.packageName)
                    add(target.activityName)
                    appLabels[target.packageName]?.let(::add)
                }
            }.map { it.lowercase(Locale.ROOT) }

            tokens.all { token -> haystacks.any { it.contains(token) } }
        }
    }

    private val WHITESPACE = Regex("\\s+")
}
