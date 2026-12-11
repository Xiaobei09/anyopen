package com.rt334.anyopen.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.StateRestorationTester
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryDateFilterRestoreTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `date filter survives state restoration`() {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val history = listOf(
            OpenHistoryEntity(
                id = 1,
                displayName = "今天的记录",
                uriString = "content://docs/1",
                mimeType = "text/plain",
                sourceAction = "VIEW",
                targetPackageName = "com.example.app",
                targetAppName = "示例应用",
                matchedRuleName = "文本与代码文件",
                timestamp = now + 60_000L
            )
        )
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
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

        composeRule.onNodeWithTag("system_history_list")
            .performScrollToNode(hasTestTag("history_date_week"))
        composeRule.onNodeWithTag("history_date_week").performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithTag("system_history_list")
            .performScrollToNode(hasTestTag("history_date_week"))
        composeRule.onNodeWithTag("history_date_week").assertIsSelected()
    }
}
