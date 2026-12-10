package com.rt334.anyopen.engine

import java.text.Collator
import java.util.Locale

/**
 * Orders app and activity labels the way the system launcher does.
 *
 * Plain string comparison puts Han labels in code-point order, which reads as
 * random for Chinese app names. A primary-strength [Collator] follows the
 * device locale (pinyin for zh_CN) and treats Latin labels case-insensitively,
 * so the in-app library and pickers match the launcher's app drawer.
 */
object AppLabelOrder {

    fun comparator(locale: Locale = Locale.getDefault()): Comparator<String> {
        val collator = Collator.getInstance(locale).apply {
            strength = Collator.PRIMARY
        }
        return Comparator { left, right -> collator.compare(left, right) }
    }

    fun sortApps(
        apps: List<InstalledAppInfo>,
        locale: Locale = Locale.getDefault()
    ): List<InstalledAppInfo> {
        val labelOrder = comparator(locale)
        return apps.sortedWith(
            compareBy<InstalledAppInfo> { it.isSystemApp }.thenBy(labelOrder) { it.label }
        )
    }
}
