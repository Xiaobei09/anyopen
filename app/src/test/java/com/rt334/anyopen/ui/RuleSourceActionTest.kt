package com.rt334.anyopen.ui

import android.content.Intent
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.engine.IntentEngine
import com.rt334.anyopen.testing.incoming
import com.rt334.anyopen.testing.rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleSourceActionTest {

    @Test
    fun `new share rules start with the send action`() {
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.forCategory(MatchCategory.SHARE_ACTION)
        )
        listOf(
            MatchCategory.EXTENSION,
            MatchCategory.MIME_TYPE,
            MatchCategory.URL_SCHEME
        ).forEach { category ->
            assertEquals(RuleSourceAction.ANY, RuleSourceAction.forCategory(category))
        }
    }

    @Test
    fun `switching to share forces the send action`() {
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.afterCategoryChange(MatchCategory.SHARE_ACTION, RuleSourceAction.ANY)
        )
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.afterCategoryChange(MatchCategory.SHARE_ACTION, RuleSourceAction.VIEW)
        )
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.afterCategoryChange(MatchCategory.SHARE_ACTION, RuleSourceAction.SEND)
        )
    }

    @Test
    fun `leaving share drops the hidden send filter`() {
        listOf(
            MatchCategory.EXTENSION,
            MatchCategory.MIME_TYPE,
            MatchCategory.URL_SCHEME
        ).forEach { category ->
            assertEquals(
                RuleSourceAction.ANY,
                RuleSourceAction.afterCategoryChange(category, RuleSourceAction.SEND)
            )
        }
    }

    @Test
    fun `switches between other categories preserve the stored action`() {
        assertEquals(
            RuleSourceAction.VIEW,
            RuleSourceAction.afterCategoryChange(MatchCategory.MIME_TYPE, RuleSourceAction.VIEW)
        )
        assertEquals(
            RuleSourceAction.ANY,
            RuleSourceAction.afterCategoryChange(MatchCategory.URL_SCHEME, RuleSourceAction.ANY)
        )
        assertEquals(
            RuleSourceAction.EDIT,
            RuleSourceAction.afterCategoryChange(MatchCategory.EXTENSION, RuleSourceAction.EDIT)
        )
    }

    @Test
    fun `incoming send requests create send scoped rules`() {
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.forIncomingAction(Intent.ACTION_SEND)
        )
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.forIncomingAction(Intent.ACTION_SEND_MULTIPLE)
        )
    }

    @Test
    fun `incoming view and edit requests keep their action`() {
        assertEquals(
            RuleSourceAction.VIEW,
            RuleSourceAction.forIncomingAction(Intent.ACTION_VIEW)
        )
        assertEquals(
            RuleSourceAction.EDIT,
            RuleSourceAction.forIncomingAction(Intent.ACTION_EDIT)
        )
    }

    @Test
    fun `unknown incoming actions fall back to matching every action`() {
        assertEquals(RuleSourceAction.ANY, RuleSourceAction.forIncomingAction(null))
        assertEquals(RuleSourceAction.ANY, RuleSourceAction.forIncomingAction(""))
        assertEquals(RuleSourceAction.ANY, RuleSourceAction.forIncomingAction(Intent.ACTION_DIAL))
    }

    @Test
    fun `saving repairs legacy rules whose send action leaked into another category`() {
        assertEquals(
            RuleSourceAction.ANY,
            RuleSourceAction.forSave(MatchCategory.EXTENSION, RuleSourceAction.SEND)
        )
        assertEquals(
            RuleSourceAction.ANY,
            RuleSourceAction.forSave(MatchCategory.MIME_TYPE, RuleSourceAction.SEND)
        )
        assertEquals(
            RuleSourceAction.SEND,
            RuleSourceAction.forSave(MatchCategory.SHARE_ACTION, RuleSourceAction.ANY)
        )
        assertEquals(
            RuleSourceAction.VIEW,
            RuleSourceAction.forSave(MatchCategory.URL_SCHEME, RuleSourceAction.VIEW)
        )
    }

    @Test
    fun `a share-remembered extension rule matches the next share`() {
        val sharedZip = incoming(
            action = Intent.ACTION_SEND,
            uri = null,
            extension = "zip",
            mimeType = "application/zip",
            displayName = "archive.zip"
        )
        val remembered = rule(
            id = 1,
            category = MatchCategory.EXTENSION,
            pattern = "zip",
            sourceAction = RuleSourceAction.forIncomingAction(Intent.ACTION_SEND)
        )

        val matches = IntentEngine.matchRules(sharedZip, listOf(remembered))

        assertEquals(listOf(1L), matches.map { it.ruleWithTargets.rule.id })
        assertTrue(matches.first().score > 45)
    }

    @Test
    fun `a view-remembered extension rule stays out of the share path`() {
        val sharedZip = incoming(
            action = Intent.ACTION_SEND,
            uri = null,
            extension = "zip",
            mimeType = "application/zip",
            displayName = "archive.zip"
        )
        val rememberedForView = rule(
            id = 1,
            category = MatchCategory.EXTENSION,
            pattern = "zip",
            sourceAction = RuleSourceAction.forIncomingAction(Intent.ACTION_VIEW)
        )

        assertTrue(IntentEngine.matchRules(sharedZip, listOf(rememberedForView)).isEmpty())
    }
}
