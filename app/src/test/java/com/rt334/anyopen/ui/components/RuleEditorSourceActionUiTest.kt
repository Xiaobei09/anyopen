package com.rt334.anyopen.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RuleEditorSourceActionUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun editor(
        initialCategory: MatchCategory,
        onSaveAction: (String) -> Unit
    ) {
        composeRule.setContent {
            MaterialTheme {
                RuleEditorSheet(
                    existingRule = null,
                    initialCategory = initialCategory,
                    onDismiss = {},
                    onSave = { _, _, _, sourceAction, _, _, _, _ ->
                        onSaveAction(sourceAction)
                    }
                )
            }
        }
    }

    @Test
    fun `leaving the share category saves an action that matches normal opens`() {
        var savedAction: String? = null
        editor(MatchCategory.EXTENSION) { savedAction = it }

        composeRule.onNodeWithText("系统分享").performClick()
        composeRule.onNodeWithText("文件扩展名").performClick()
        composeRule.onNodeWithTag("rule_name_input").performTextInput("测试规则")
        composeRule.onNodeWithTag("rule_pattern_input").performTextInput("md")
        composeRule.onNodeWithTag("save_rule_button").performScrollTo().performClick()

        composeRule.runOnIdle { assertEquals("ANY", savedAction) }
    }

    @Test
    fun `a rule seeded as a share keeps the send action`() {
        var savedAction: String? = null
        editor(MatchCategory.SHARE_ACTION) { savedAction = it }

        composeRule.onNodeWithTag("rule_name_input").performTextInput("分享规则")
        composeRule.onNodeWithTag("rule_pattern_input").performTextInput("image/*")
        composeRule.onNodeWithTag("save_rule_button").performScrollTo().performClick()

        composeRule.runOnIdle { assertEquals("ACTION_SEND", savedAction) }
    }

    @Test
    fun `editing a legacy rule with a stale send action repairs it on save`() {
        var savedAction: String? = null
        val legacy = rule(
            id = 7,
            category = MatchCategory.EXTENSION,
            pattern = "md",
            sourceAction = "ACTION_SEND",
            name = "旧规则"
        ).rule

        composeRule.setContent {
            MaterialTheme {
                RuleEditorSheet(
                    existingRule = legacy,
                    existingRules = listOf(rule(7, MatchCategory.EXTENSION, "md")),
                    onDismiss = {},
                    onSave = { _, _, _, sourceAction, _, _, _, _ ->
                        savedAction = sourceAction
                    }
                )
            }
        }

        composeRule.onNodeWithTag("save_rule_button").performScrollTo().performClick()

        composeRule.runOnIdle { assertEquals("ANY", savedAction) }
    }
}
