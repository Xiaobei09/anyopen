package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleEditorSeedTest {

    private fun entry(
        uri: String,
        sourceAction: String = "VIEW",
        mimeType: String = "text/uri-list",
        displayName: String = "示例内容",
        targetPackageName: String = "com.example.app"
    ) = OpenHistoryEntity(
        displayName = displayName,
        uriString = uri,
        mimeType = mimeType,
        sourceAction = sourceAction,
        targetPackageName = targetPackageName,
        targetAppName = "示例应用",
        matchedRuleName = "原生打开"
    )

    @Test
    fun `app seed prefills a dedicated rule name and target`() {
        val seed = RuleEditorSeed.forApp("示例应用", "com.example.app")

        assertEquals("示例应用 专属打开方式", seed.name)
        assertEquals(MatchCategory.EXTENSION, seed.category)
        assertEquals("", seed.pattern)
        assertEquals("com.example.app", seed.targetPackage)
    }

    @Test
    fun `app seed drops a blank package`() {
        assertNull(RuleEditorSeed.forApp("示例应用", "").targetPackage)
    }

    @Test
    fun `web history seed keeps the host and target app`() {
        val seed = RuleEditorSeed.forHistory(
            entry("https://github.com/rt334/anyopen")
        )

        assertEquals("打开 github.com 链接", seed.name)
        assertEquals(MatchCategory.URL_SCHEME, seed.category)
        assertEquals("github.com", seed.pattern)
        assertEquals("com.example.app", seed.targetPackage)
    }

    @Test
    fun `share history seed keeps the mime type`() {
        val seed = RuleEditorSeed.forHistory(
            entry(
                uri = "无附加 URI",
                sourceAction = "SEND",
                mimeType = "image/png",
                displayName = "image.png"
            )
        )

        assertEquals("分享 image/png 内容", seed.name)
        assertEquals(MatchCategory.SHARE_ACTION, seed.category)
        assertEquals("image/png", seed.pattern)
    }

    @Test
    fun `history seed without a usable pattern keeps the editor defaults`() {
        val seed = RuleEditorSeed.forHistory(
            entry(
                uri = "无附加 URI",
                sourceAction = "SEND",
                mimeType = "text/uri-list",
                displayName = ""
            )
        )

        assertEquals("", seed.name)
        assertEquals(MatchCategory.EXTENSION, seed.category)
        assertEquals("", seed.pattern)
        assertEquals("com.example.app", seed.targetPackage)
    }
}
