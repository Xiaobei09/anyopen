package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.AppLabelOrder
import java.util.Locale

enum class RuleSort(val label: String) {
    DEFAULT("默认顺序"),
    RECENT("按最近使用"),
    NAME("按名称"),
    CATEGORY("按分类")
}

data class RuleCategoryGroup(
    val category: MatchCategory,
    val rules: List<RuleWithTargets>
)

object RuleSorting {

    fun sort(
        rules: List<RuleWithTargets>,
        sort: RuleSort,
        locale: Locale = Locale.getDefault(),
        lastUsed: Map<Long, Long> = emptyMap()
    ): List<RuleWithTargets> {
        if (sort == RuleSort.DEFAULT) return rules
        val nameOrder = AppLabelOrder.comparator(locale)
        return when (sort) {
            RuleSort.RECENT -> rules.sortedWith(
                compareByDescending<RuleWithTargets> { lastUsed[it.rule.id] ?: 0L }
            )
            RuleSort.NAME -> rules.sortedWith(
                compareBy<RuleWithTargets, String>(nameOrder) { it.rule.name }
            )
            RuleSort.CATEGORY -> rules.sortedWith(
                compareBy<RuleWithTargets> { it.rule.categoryEnum().ordinal }
                    .thenBy(nameOrder) { it.rule.name }
            )
            RuleSort.DEFAULT -> rules
        }
    }

    /**
     * Splits the list into non-empty category sections in enum order, sorting
     * every section by rule name. Used for the section headers shown while the
     * list is ordered by category.
     */
    fun groupByCategory(
        rules: List<RuleWithTargets>,
        locale: Locale = Locale.getDefault()
    ): List<RuleCategoryGroup> {
        if (rules.isEmpty()) return emptyList()
        val nameOrder = AppLabelOrder.comparator(locale)
        return MatchCategory.entries.mapNotNull { category ->
            val section = rules.filter { it.rule.categoryEnum() == category }
            if (section.isEmpty()) {
                null
            } else {
                RuleCategoryGroup(
                    category = category,
                    rules = section.sortedWith(
                        compareBy<RuleWithTargets, String>(nameOrder) { it.rule.name }
                    )
                )
            }
        }
    }
}
