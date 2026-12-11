package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.AppLabelOrder
import java.util.Locale

enum class RuleSort(val label: String) {
    DEFAULT("默认顺序"),
    NAME("按名称"),
    CATEGORY("按分类")
}

object RuleSorting {

    fun sort(
        rules: List<RuleWithTargets>,
        sort: RuleSort,
        locale: Locale = Locale.getDefault()
    ): List<RuleWithTargets> {
        if (sort == RuleSort.DEFAULT) return rules
        val nameOrder = AppLabelOrder.comparator(locale)
        return when (sort) {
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
}
