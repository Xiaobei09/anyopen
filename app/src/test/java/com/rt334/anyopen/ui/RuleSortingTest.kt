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
    }
}
