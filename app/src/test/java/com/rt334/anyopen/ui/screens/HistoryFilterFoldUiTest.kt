package com.rt334.anyopen.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Regression for the date-filter fold bug: filtering must reveal matching rows
 * even when every day was folded, and clearing the filter must restore folds.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryFilterFoldUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun entry(id: Long, name: String, timestamp: Long) = OpenHistoryEntity(
        id = id,
        displayName = name,
        uriString = "content://docs/$id",
        mimeType = "text/plain",
        sourceAction = "VIEW",
        targetPackageName = "com.example.app",
        targetAppName = "示例应用",
        matchedRuleName = "文本与代码文件",
        timestamp = timestamp
    )

    @Test
    fun `date filter expands folded days and clearing restores the fold`() {
        val midnight = startOfToday()
        val history = listOf(
            entry(1, "今天的记录", midnight + 60_000L),
            entry(2, "十天前的记录", midnight - 10 * 86_400_000L + 3_600_000L)
        )
        composeRule.setContent {
            MaterialTheme {
                SystemAndHistoryScreen(
                    aliasStates = emptyMap(),
                    history = history,
                    appScanner = InstalledAppScanner(ApplicationProvider.getApplicationContext()),
                    resolveRuleId = { null },
                    onToggleAlias = { _, _ -> },
                    onPickFileToTest = {},
                    onTestUrl = {},
                    onTestShareText = {},
                    onCopyHistoryEntry = {},
                    onReopenHistoryEntry = {},
                    onClearHistory = {},
                    onDeleteHistoryEntry = {},
                    onDeleteHistoryEntries = {},
                    onCreateRuleFromHistory = {},
                    onOpenRuleById = {},
                    onExportRules = {},
                    onImportRules = {},
                    onRestorePresets = {},
                    themeMode = ThemeMode.SYSTEM,
                    onThemeModeChange = {}
                )
            }
        }

        fun scrollToTag(tag: String) {
            composeRule.onNodeWithTag("system_history_list")
                .performScrollToNode(hasTestTag(tag))
        }

        fun scrollToText(text: String) {
            composeRule.onNodeWithTag("system_history_list")
                .performScrollToNode(hasText(text))
        }

        scrollToTag("history_fold_all_button")
        composeRule.onNodeWithTag("history_fold_all_button").performClick()
        composeRule.onNodeWithText("今天的记录").assertDoesNotExist()

        scrollToTag("history_date_today")
        composeRule.onNodeWithTag("history_date_today").performClick()
        scrollToText("今天的记录")
        composeRule.onNodeWithText("今天的记录").assertExists()
        composeRule.onNodeWithText("十天前的记录").assertDoesNotExist()

        scrollToTag("history_date_all")
        composeRule.onNodeWithTag("history_date_all").performClick()
        composeRule.onNodeWithText("今天的记录").assertDoesNotExist()

        scrollToTag("history_day_toggle_0")
        composeRule.onNodeWithTag("history_day_toggle_0").performClick()
        scrollToText("今天的记录")
        composeRule.onNodeWithText("今天的记录").assertExists()
    }
}
