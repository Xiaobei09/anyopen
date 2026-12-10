package com.rt334.anyopen.engine

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLabelOrderTest {

    @Test
    fun `chinese labels follow pinyin order`() {
        val labels = listOf("微信", "支付宝", "淘宝", "高德地图", "百度")

        assertEquals(
            listOf("百度", "高德地图", "淘宝", "微信", "支付宝"),
            labels.sortedWith(AppLabelOrder.comparator(Locale.CHINA))
        )
    }

    @Test
    fun `latin labels ignore case`() {
        val labels = listOf("banana", "Apple", "cherry", "apricot")

        assertEquals(
            listOf("Apple", "apricot", "banana", "cherry"),
            labels.sortedWith(AppLabelOrder.comparator(Locale.US))
        )
    }

    @Test
    fun `case variants compare as equal`() {
        assertEquals(
            0,
            AppLabelOrder.comparator(Locale.US).compare("AnyOpen", "anyopen")
        )
    }

    @Test
    fun `user apps stay ahead of system apps`() {
        val apps = listOf(
            app("设置", system = true),
            app("支付宝", system = false),
            app("相机", system = true),
            app("淘宝", system = false)
        )

        assertEquals(
            listOf("淘宝", "支付宝", "设置", "相机"),
            AppLabelOrder.sortApps(apps, Locale.CHINA).map { it.label }
        )
    }

    private fun app(label: String, system: Boolean) = InstalledAppInfo(
        packageName = "pkg.$label",
        label = label,
        isSystemApp = system,
        launcherActivity = "",
        exportedActivities = emptyList()
    )
}
