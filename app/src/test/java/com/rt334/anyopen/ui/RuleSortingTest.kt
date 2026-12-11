package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleSortingTest {

    private val wechat = rule(1, MatchCategory.MIME_TYPE, "image/*", name = "微信")
    private val alipay = rule(2, MatchCategory.URL_SCHEME, "alipay", name = "支付宝")
    private val taobao = rule(3, MatchCategory.URL_SCHEME, "taobao", name = "淘宝")
    private val gaode = rule(4, MatchCategory.URL_SCHEME, "amap", name = "高德地图")
    private val baidu = rule(5, MatchCategory.URL_SCHEME, "baidu", name = "百度")

    @Test
    fun `default keeps the incoming order`() {
        val rules = listOf(wechat, alipay, taobao, gaode, baidu)

        assertEquals(rules, RuleSorting.sort(rules, RuleSort.DEFAULT, Locale.CHINA))
    }

    @Test
    fun `name sorts chinese by pinyin`() {
        val rules = listOf(wechat, alipay, taobao, gaode, baidu)

        assertEquals(
            listOf("百度", "高德地图", "淘宝", "微信", "支付宝"),
            RuleSorting.sort(rules, RuleSort.NAME, Locale.CHINA).map { it.rule.name }
        )
    }

    @Test
    fun `name ignores latin case`() {
        val banana = rule(10, MatchCategory.EXTENSION, "banana", name = "banana")
        val apple = rule(11, MatchCategory.EXTENSION, "apple", name = "Apple")
        val cherry = rule(12, MatchCategory.EXTENSION, "cherry", name = "cherry")

        assertEquals(
            listOf("Apple", "banana", "cherry"),
            RuleSorting.sort(listOf(banana, apple, cherry), RuleSort.NAME, Locale.US)
                .map { it.rule.name }
        )
    }

    @Test
    fun `category groups by category then name`() {
        val extensionBeta = rule(20, MatchCategory.EXTENSION, "beta", name = "Beta")
        val extensionAlpha = rule(21, MatchCategory.EXTENSION, "alpha", name = "Alpha")
        val mime = rule(22, MatchCategory.MIME_TYPE, "image/*", name = "MIME")
        val url = rule(23, MatchCategory.URL_SCHEME, "https", name = "URL")
        val share = rule(24, MatchCategory.SHARE_ACTION, "text/plain", name = "Share")

        assertEquals(
            listOf("Alpha", "Beta", "MIME", "URL", "Share"),
            RuleSorting.sort(
                listOf(share, url, mime, extensionBeta, extensionAlpha),
                RuleSort.CATEGORY,
                Locale.US
            ).map { it.rule.name }
        )
    }

    @Test
    fun `empty input stays empty`() {
        assertTrue(
            RuleSorting.sort(emptyList(), RuleSort.NAME, Locale.CHINA).isEmpty()
        )
        assertTrue(
            RuleSorting.sort(emptyList(), RuleSort.CATEGORY, Locale.CHINA).isEmpty()
        )
        assertTrue(
            RuleSorting.sort(emptyList(), RuleSort.RECENT, Locale.CHINA).isEmpty()
        )
    }

    @Test
    fun `recent puts the most recently used rule first`() {
        val rules = listOf(wechat, alipay, taobao)

        assertEquals(
            listOf("淘宝", "微信", "支付宝"),
            RuleSorting.sort(
                rules,
                RuleSort.RECENT,
                Locale.CHINA,
                lastUsed = mapOf(
                    wechat.rule.id to 1_000L,
                    taobao.rule.id to 3_000L
                )
            ).map { it.rule.name }
        )
    }

    @Test
    fun `recent keeps unused rules in their incoming order`() {
        val rules = listOf(wechat, alipay, taobao)

        assertEquals(
            rules.map { it.rule.name },
            RuleSorting.sort(rules, RuleSort.RECENT, Locale.CHINA).map { it.rule.name }
        )
        assertEquals(
            listOf("微信", "支付宝", "淘宝"),
            RuleSorting.sort(
                rules,
                RuleSort.RECENT,
                Locale.CHINA,
                lastUsed = mapOf(wechat.rule.id to 1_000L)
            ).map { it.rule.name }
        )
    }

    @Test
    fun `recent keeps tied timestamps stable`() {
        val rules = listOf(wechat, alipay, taobao)

        assertEquals(
            listOf("支付宝", "淘宝", "微信"),
            RuleSorting.sort(
                rules,
                RuleSort.RECENT,
                Locale.CHINA,
                lastUsed = mapOf(
                    alipay.rule.id to 5_000L,
                    taobao.rule.id to 5_000L
                )
            ).map { it.rule.name }
        )
    }

    @Test
    fun `category groups keep enum order and sort inside`() {
        val extensionBeta = rule(30, MatchCategory.EXTENSION, "beta", name = "Beta")
        val extensionAlpha = rule(31, MatchCategory.EXTENSION, "alpha", name = "Alpha")
        val mime = rule(32, MatchCategory.MIME_TYPE, "image/*", name = "MIME")
        val share = rule(33, MatchCategory.SHARE_ACTION, "text/plain", name = "Share")
        val url = rule(34, MatchCategory.URL_SCHEME, "https", name = "URL")

        val groups = RuleSorting.groupByCategory(
            listOf(share, url, mime, extensionBeta, extensionAlpha),
            Locale.US
        )

        assertEquals(
            listOf(
                MatchCategory.EXTENSION,
                MatchCategory.MIME_TYPE,
                MatchCategory.URL_SCHEME,
                MatchCategory.SHARE_ACTION
            ),
            groups.map { it.category }
        )
        assertEquals(listOf("Alpha", "Beta"), groups[0].rules.map { it.rule.name })
        assertEquals(listOf("MIME"), groups[1].rules.map { it.rule.name })
        assertEquals(listOf("URL"), groups[2].rules.map { it.rule.name })
        assertEquals(listOf("Share"), groups[3].rules.map { it.rule.name })
    }

    @Test
    fun `category grouping skips empty categories and empty input`() {
        assertTrue(RuleSorting.groupByCategory(emptyList(), Locale.CHINA).isEmpty())

        val onlyMime = RuleSorting.groupByCategory(
            listOf(rule(40, MatchCategory.MIME_TYPE, "image/*", name = "图片")),
            Locale.CHINA
        )
        assertEquals(1, onlyMime.size)
        assertEquals(MatchCategory.MIME_TYPE, onlyMime.single().category)
    }
}
