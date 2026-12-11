package com.rt334.anyopen.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleUsageLabelTest {

    private val now = 1_000_000_000_000L

    @Test
    fun `missing or zero timestamps read as never used`() {
        assertEquals("从未使用", RuleUsageLabel.relative(null, now))
        assertEquals("从未使用", RuleUsageLabel.relative(0L, now))
    }

    @Test
    fun `future timestamps are treated as just now`() {
        assertEquals("刚刚", RuleUsageLabel.relative(now + 60_000L, now))
    }

    @Test
    fun `minutes are shown below one hour`() {
        assertEquals("刚刚", RuleUsageLabel.relative(now - 59_000L, now))
        assertEquals("1 分钟前", RuleUsageLabel.relative(now - 60_000L, now))
        assertEquals("59 分钟前", RuleUsageLabel.relative(now - 59 * 60_000L, now))
    }

    @Test
    fun `hours are shown below one day`() {
        assertEquals("1 小时前", RuleUsageLabel.relative(now - 60 * 60_000L, now))
        assertEquals("23 小时前", RuleUsageLabel.relative(now - 23 * 3_600_000L, now))
    }

    @Test
    fun `days are shown below one month`() {
        assertEquals("1 天前", RuleUsageLabel.relative(now - 24 * 3_600_000L, now))
        assertEquals("29 天前", RuleUsageLabel.relative(now - 29 * 86_400_000L, now))
    }

    @Test
    fun `months and years round down`() {
        assertEquals("1 个月前", RuleUsageLabel.relative(now - 30 * 86_400_000L, now))
        assertEquals("12 个月前", RuleUsageLabel.relative(now - 364 * 86_400_000L, now))
        assertEquals("1 年前", RuleUsageLabel.relative(now - 365 * 86_400_000L, now))
        assertEquals("2 年前", RuleUsageLabel.relative(now - 730 * 86_400_000L, now))
    }
}
