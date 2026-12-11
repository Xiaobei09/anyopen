package com.rt334.anyopen.engine

import com.rt334.anyopen.data.model.MatchCategory
import java.util.Locale

/**
 * Common match tokens offered as one-tap chips in the rule editor.
 *
 * Tapping a chip appends the token to the comma-separated pattern instead of
 * replacing it, so users can build up a list without retyping. Dedup uses the
 * same normalization as the matcher, which means `MD`, `.md` and `md` are the
 * same extension token and are never added twice.
 */
object RulePatternPresets {

    fun suggestions(category: MatchCategory): List<String> = when (category) {
        MatchCategory.EXTENSION -> listOf("md", "txt", "json", "log", "pdf", "zip")
        MatchCategory.MIME_TYPE ->
            listOf("image/*", "video/*", "audio/*", "application/pdf", "*/*")
        MatchCategory.URL_SCHEME -> listOf("https", "http", "magnet", "tel")
        MatchCategory.SHARE_ACTION -> listOf("text/plain", "image/*", "*/*")
    }

    fun appendToken(current: String, token: String): String {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return current

        val normalized = trimmed.lowercase(Locale.ROOT).removePrefix(".")
        if (MatchPatternTokens.parse(current).any { it == normalized }) return current

        val base = current.trim().trimEnd(',', ';').trim()
        return if (base.isEmpty()) trimmed else "$base, $trimmed"
    }
}
