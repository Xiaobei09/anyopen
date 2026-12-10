package com.rt334.anyopen.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleCopyNamingTest {

    @Test
    fun `first copy appends the copy suffix`() {
        assertEquals(
            "图片 副本",
            RuleCopyNaming.nextCopyName("图片", listOf("图片", "视频"))
        )
    }

    @Test
    fun `repeated copies use increasing numeric suffixes`() {
        val existing = listOf("图片", "图片 副本", "图片 副本 2")

        assertEquals("图片 副本 3", RuleCopyNaming.nextCopyName("图片", existing))
    }

    @Test
    fun `first free numeric suffix is reused after a gap`() {
        val existing = listOf("图片", "图片 副本", "图片 副本 3")

        assertEquals("图片 副本 2", RuleCopyNaming.nextCopyName("图片", existing))
    }

    @Test
    fun `blank names fall back to a readable base`() {
        assertEquals(
            "未命名规则 副本",
            RuleCopyNaming.nextCopyName("   ", emptyList())
        )
    }
}
