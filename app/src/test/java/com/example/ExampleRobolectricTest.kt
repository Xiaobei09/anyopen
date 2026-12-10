package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.MatchCategory
import com.example.data.model.OpenRuleEntity
import com.example.data.model.RuleWithTargets
import com.example.engine.IncomingIntentInfo
import com.example.engine.IntentEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("任意打开", appName)
    }

    @Test
    fun `intent engine matches extension before wildcard fallback`() {
        val extRule = RuleWithTargets(
            rule = OpenRuleEntity(
                id = 1,
                name = "Markdown 文档",
                matchCategory = MatchCategory.EXTENSION.name,
                matchPattern = "md,markdown",
                sourceAction = "ACTION_VIEW"
            ),
            targets = emptyList()
        )
        val wildcardRule = RuleWithTargets(
            rule = OpenRuleEntity(
                id = 2,
                name = "任意文件",
                matchCategory = MatchCategory.MIME_TYPE.name,
                matchPattern = "*/*",
                sourceAction = "ANY"
            ),
            targets = emptyList()
        )

        val incoming = IncomingIntentInfo(
            action = Intent.ACTION_VIEW,
            primaryUri = Uri.parse("content://docs/notes.md"),
            extraUris = emptyList(),
            sharedText = null,
            sharedSubject = null,
            displayName = "notes.md",
            extension = "md",
            mimeType = "application/octet-stream",
            scheme = "content",
            host = ""
        )

        val matches = IntentEngine.matchRules(incoming, listOf(wildcardRule, extRule))
        assertTrue(matches.size == 2)
        assertEquals(1L, matches.first().ruleWithTargets.rule.id)
    }
}
