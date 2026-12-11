package com.rt334.anyopen.ui

import android.content.Intent
import com.rt334.anyopen.data.model.MatchCategory

/**
 * Keeps the rule's hidden source-action filter consistent with what the user sees.
 *
 * A rule is only matched when its `sourceAction` accepts the incoming action, but
 * the editor never exposes that field. Custom rules default to [ANY]; the
 * system-share category is the one place that needs [SEND]. The chooser's
 * "remember" path also has to answer the action the content arrived with,
 * otherwise a shared file is remembered for VIEW and never matches the next
 * share (which also creates a duplicate rule on every retry).
 */
object RuleSourceAction {

    const val ANY = "ANY"
    const val VIEW = "ACTION_VIEW"
    const val SEND = "ACTION_SEND"
    const val EDIT = "ACTION_EDIT"

    /** Starting action for a brand-new rule on the given category. */
    fun forCategory(category: MatchCategory): String =
        if (category == MatchCategory.SHARE_ACTION) SEND else ANY

    /**
     * Action after the user taps a category chip. Share rules must accept
     * SEND; leaving the share category must not leave a SEND-only filter
     * behind in the hidden field.
     */
    fun afterCategoryChange(next: MatchCategory, currentAction: String): String = when {
        next == MatchCategory.SHARE_ACTION -> SEND
        currentAction == SEND -> ANY
        else -> currentAction
    }

    /**
     * Final value written on save. Also repairs rules stored by older
     * versions where [SEND] leaked into a non-share category and the rule
     * could no longer match a normal open.
     */
    fun forSave(category: MatchCategory, currentAction: String): String =
        afterCategoryChange(category, currentAction)

    /** Scope for a rule created by "remember" from the current incoming intent. */
    fun forIncomingAction(action: String?): String = when (action) {
        Intent.ACTION_VIEW -> VIEW
        Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> SEND
        Intent.ACTION_EDIT -> EDIT
        else -> ANY
    }
}
