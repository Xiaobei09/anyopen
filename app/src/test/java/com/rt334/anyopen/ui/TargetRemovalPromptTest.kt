package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetRemovalPromptTest {

    private fun target(
        packageName: String = "com.example.editor",
        customOverrideMime: String = "",
        customForwardMode: String = "",
        isDefault: Boolean = false
    ) = RuleTargetAppEntity(
        id = 1,
        ruleId = 1,
        packageName = packageName,
        customOverrideMime = customOverrideMime,
        customForwardMode = customForwardMode,
        isDefault = isDefault
    )

    @Test
    fun `plain target only mentions removal and the untouched rule`() {
        assertEquals(
            "将移除「普通应用」，规则本身不会删除。",
            TargetRemovalPrompt.message("普通应用", target())
        )
    }

    @Test
    fun `custom mime override is called out`() {
        assertEquals(
            "将移除「普通应用」及其单独配置的转发参数，规则本身不会删除。",
            TargetRemovalPrompt.message("普通应用", target(customOverrideMime = "text/plain"))
        )
    }

    @Test
    fun `custom forward mode is called out`() {
        assertEquals(
            "将移除「普通应用」及其单独配置的转发参数，规则本身不会删除。",
            TargetRemovalPrompt.message(
                "普通应用",
                target(customForwardMode = ForwardActionMode.FORCE_SEND.name)
            )
        )
    }

    @Test
    fun `default target warns that another target takes over`() {
        assertEquals(
            "「普通应用」当前是首选应用，移除后由剩余目标接管，规则本身不会删除。",
            TargetRemovalPrompt.message("普通应用", target(isDefault = true))
        )
    }

    @Test
    fun `default target with custom overrides mentions both`() {
        assertEquals(
            "将移除首选应用「普通应用」及其单独配置的转发参数，规则本身不会删除。",
            TargetRemovalPrompt.message(
                "普通应用",
                target(customOverrideMime = "image/png", isDefault = true)
            )
        )
    }

    @Test
    fun `blank label falls back to the package name`() {
        assertEquals(
            "将移除「com.example.editor」，规则本身不会删除。",
            TargetRemovalPrompt.message("  ", target())
        )
    }
}
