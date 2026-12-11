package com.rt334.anyopen.ui

/** Human-readable age for the rule card's last-used hint. */
object RuleUsageLabel {

    fun relative(lastUsedAt: Long?, now: Long): String {
        if (lastUsedAt == null || lastUsedAt <= 0L) return "从未使用"
        val elapsed = (now - lastUsedAt).coerceAtLeast(0L)
        val minutes = elapsed / 60_000L
        val hours = elapsed / 3_600_000L
        val days = elapsed / 86_400_000L
        return when {
            minutes < 1L -> "刚刚"
            hours < 1L -> "$minutes 分钟前"
            days < 1L -> "$hours 小时前"
            days < 30L -> "$days 天前"
            days < 365L -> "${days / 30L} 个月前"
            else -> "${days / 365L} 年前"
        }
    }
}
